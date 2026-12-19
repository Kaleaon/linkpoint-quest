package app.linkpoint.quest.session

import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaImplState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlaybackState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlugin
import app.linkpoint.quest.render.MediaFaceKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URI

/**
 * M6 step 405 — the media HEAD probe
 * (docs/M6-MEDIA-HEAD-PROBE.md).
 *
 * Step 404 resolved object media and left every
 * http/https impl's plugin UNKNOWN: the vendored
 * [ObjectMediaPlayback.resolvePlugin] refuses to
 * guess a plugin from the URL, because the
 * viewer's `navigateInternal` HEAD-probes the
 * URL first and maps the Content-Type
 * (text/html → web, video/audio → video,
 * anything else stays unknown — image included,
 * never guessed). This file is that probe, the
 * decoder chunk's first piece: it answers which
 * decoder a LOADING impl needs, without
 * decoding anything itself. No impl reaches
 * PLAYING here and no face switches — a resolved
 * plugin only tells the future frame source
 * (WebView vs MediaPlayer) which one to start.
 *
 * Why quest-side and not over the trunk Http
 * surface: `HttpResponse` carries status + body
 * only, no headers, so a HEAD through it cannot
 * read Content-Type; extending the vendored
 * trunk interface for this shell would diverge
 * it. The probe therefore opens its own
 * [HttpURLConnection] HEAD (the same java.net
 * stack `UrlConnectionHttp` uses), quest-side,
 * and the trunk file stands untouched.
 *
 * Discipline mirrors step 404's fetch tracker:
 * [MediaHeadProbeTracker] folds the
 * every-snapshot ask to genuinely due probes —
 * LOADING impls still UNKNOWN on an http/https
 * URL, at most 8 started per snapshot, failures
 * retry after 30 s, and a URL that probed to a
 * type with no plugin (image, octet-stream, …)
 * is remembered for that URL so it is not
 * re-probed every frame; a URL change re-arms
 * it. A probe answer for a URL the impl has
 * since left is stale and dropped by the
 * session, never applied over newer media.
 * Media URLs are user content: never logged
 * (diagnostics keep step 404's
 * [redactedMediaUrl]).
 *
 * Honest limits, recorded not hidden: some
 * servers refuse HEAD (405/501) or answer it
 * with a different Content-Type than GET; a
 * refused probe is a failure here (retry, plugin
 * stays UNKNOWN) rather than a guessed GET whose
 * body would be downloaded only to be dropped.
 * [HttpURLConnection] does not follow
 * cross-protocol redirects (http → https), so
 * such a URL probes as its redirect response —
 * no Content-Type, UNKNOWN, remembered. The
 * decoder chunk can revisit both with a device
 * in hand.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One due HEAD probe: the impl's face and the URL it is loading. */
data class MediaHeadProbeRequest(
    val key: MediaFaceKey,
    /** The impl's current URL, verbatim (user content — never logged). */
    val url: String,
) {
    // The probed address never rides a toString
    // (M6 step 514).
    override fun toString(): String =
        "MediaHeadProbeRequest(key=$key, " +
            "url=<redacted>)"
}

/**
 * Which impls owe a HEAD probe, and the
 * bookkeeping that keeps the ask honest. Pure
 * state, no I/O: [due] reads the impl registry,
 * the caller marks each request started /
 * landed / failed. Per-region: the connect
 * clears it with the circuit.
 */
class MediaHeadProbeTracker {
    private val inFlight = HashSet<MediaFaceKey>()
    private val retryAfterMs = HashMap<MediaFaceKey, Long>()

    /**
     * Face → URL that probed to a Content-Type
     * with no plugin. Remembered so an
     * unplayable type is not re-probed every
     * snapshot; a different URL on the face
     * re-arms the probe.
     */
    private val unplayableUrl = HashMap<MediaFaceKey, String>()

    /** Probes currently out. */
    val inFlightCount: Int get() = inFlight.size

    /** Faces remembered as probed-but-unplayable for their current URL. */
    val unplayableCount: Int get() = unplayableUrl.size

    /**
     * The due probes among [impls] at [nowMs],
     * at most [limit]. An impl is due when it is
     * LOADING (auto-playable, navigated, no
     * frame yet — an IDLE impl nobody asked to
     * play owes no network), its plugin is
     * still UNKNOWN, its URL is http/https (the
     * schemes [ObjectMediaPlayback
     * .resolvePlugin] leaves for the probe;
     * data:/file:/libvlc: already resolved),
     * no probe for it is in flight, any failure
     * retry time has passed, and this exact URL
     * has not already probed unplayable.
     */
    fun due(
        impls: Map<MediaFaceKey, MediaImplState>,
        nowMs: Long,
        limit: Int = MAX_PROBES_PER_SNAPSHOT,
    ): List<MediaHeadProbeRequest> {
        val due = ArrayList<MediaHeadProbeRequest>()
        for ((key, impl) in impls) {
            if (due.size >= limit.coerceAtLeast(0)) break
            if (impl.state != MediaPlaybackState.LOADING) continue
            if (impl.plugin != MediaPlugin.UNKNOWN) continue
            val url = impl.currentUrl
            val scheme = url.substringBefore(':', "").lowercase()
            if (scheme != "http" && scheme != "https") continue
            if (key in inFlight) continue
            if (unplayableUrl[key] == url) continue
            val retry = retryAfterMs[key]
            if (retry != null && nowMs < retry) continue
            due += MediaHeadProbeRequest(key, url)
        }
        return due
    }

    /** A due probe went out; it stops being due until it lands or fails. */
    fun markStarted(request: MediaHeadProbeRequest) {
        inFlight += request.key
    }

    /**
     * A probe landed with a Content-Type (the
     * plugin mapping is the caller's, through
     * [ObjectMediaPlayback.resolvePlugin]). A
     * type with no plugin is remembered against
     * this URL; a playable type clears any
     * standing memory for the face.
     */
    fun markLanded(request: MediaHeadProbeRequest, plugin: MediaPlugin) {
        inFlight -= request.key
        retryAfterMs.remove(request.key)
        if (plugin == MediaPlugin.UNKNOWN) {
            unplayableUrl[request.key] = request.url
        } else {
            unplayableUrl.remove(request.key)
        }
    }

    /** A probe failed: due again after [RETRY_MS], never marked probed. */
    fun markFailed(request: MediaHeadProbeRequest, nowMs: Long) {
        inFlight -= request.key
        retryAfterMs[request.key] = nowMs + RETRY_MS
    }

    /** Forget everything (disconnect / re-enter: the media was the old region's). */
    fun clear() {
        inFlight.clear()
        retryAfterMs.clear()
        unplayableUrl.clear()
    }

    companion object {
        /** Due probes started per snapshot; the rest wait for the next. */
        const val MAX_PROBES_PER_SNAPSHOT = 8

        /** A failed probe's retry delay. */
        const val RETRY_MS = 30_000L
    }
}

/**
 * The probe itself: HEAD [url], answer its
 * Content-Type, or null on any failure (non-2xx,
 * no Content-Type header, network error) —
 * never throwing except on cancellation. A
 * seam so the harness fakes the network; the
 * device implementation is
 * [UrlConnectionMediaHeadProber].
 */
fun interface MediaHeadProber {
    suspend fun headContentType(url: String): String?
}

/**
 * The link-candidate disposition probe
 * (M6 step 423 — docs/M6-MEDIA-LINK-
 * PROBE.md): HEAD [url], answer what
 * its Content-Disposition says, as a
 * [MediaHeadDisposition] — attachment,
 * inline/absent, or the probe failed
 * (non-2xx, network error, timeout).
 * Blocking: the caller runs it off the
 * main thread and marshals the answer
 * back. Never throws. A seam so the
 * harness fakes the network; the
 * device implementation is
 * [UrlConnectionMediaHeadProber],
 * step 405's prober extended — the
 * same HEAD, redirects and bounds,
 * one more header read. The header's
 * parameters (a file name) are never
 * read beyond the disposition token.
 */
fun interface MediaDispositionProber {
    fun headDisposition(url: String): MediaHeadDisposition
}

/**
 * [MediaHeadProber] over [HttpURLConnection]:
 * a HEAD request, same-protocol redirects
 * followed by the platform, connect/read
 * timeouts bounded, body never read (HEAD has
 * none). Only a 2xx answer's headers count —
 * a 405 HEAD-refusal or a redirect the
 * platform would not follow (cross-protocol
 * above all) is a failure, not a guess. The
 * same HEAD answers the link disposition
 * probe (M6 step 423): only the disposition
 * token is read, never its parameters.
 */
class UrlConnectionMediaHeadProber(
    private val timeoutMs: Int = TIMEOUT_MS,
) : MediaHeadProber, MediaDispositionProber {
    override suspend fun headContentType(url: String): String? =
        withContext(Dispatchers.IO) {
            headHeader(url, "Content-Type")
                ?.takeIf { it.isNotBlank() }
        }

    override fun headDisposition(
        url: String,
    ): MediaHeadDisposition {
        val answer = headAnswer(url, "Content-Disposition")
            ?: return MediaHeadDisposition.PROBE_FAILED
        return if (mediaDispositionIsAttachment(answer)) {
            MediaHeadDisposition.ATTACHMENT
        } else {
            MediaHeadDisposition.INLINE_OR_ABSENT
        }
    }

    /** One 2xx HEAD header, or null when the probe failed or the header is absent. */
    private fun headHeader(url: String, header: String): String? =
        headAnswer(url, header)?.takeIf { it.isNotEmpty() }

    /**
     * One HEAD's [header] value: the empty
     * string when a 2xx answer carried no
     * such header, null when the probe
     * itself failed (non-http/https,
     * non-2xx, network error, timeout).
     * Blocking; body never read.
     */
    private fun headAnswer(url: String, header: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            val u = URI(url).toURL()
            if (u.protocol != "https" && u.protocol != "http") {
                return null
            }
            conn = u.openConnection() as HttpURLConnection
            conn.requestMethod = "HEAD"
            conn.connectTimeout = timeoutMs
            conn.readTimeout = timeoutMs
            conn.instanceFollowRedirects = true
            // Identify as a viewer probe, not a
            // browser; some CDNs 403 an absent UA.
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.setRequestProperty("Accept", "*/*")
            val status = conn.responseCode
            if (status !in 200..299) return null
            conn.getHeaderField(header) ?: ""
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    companion object {
        /** Connect/read bound for one probe. */
        const val TIMEOUT_MS = 10_000

        /** The probe's User-Agent. */
        const val USER_AGENT = "Linkpoint-Quest media probe"
    }
}
