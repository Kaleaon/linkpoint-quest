package app.linkpoint.quest.session

import app.linkpoint.core.llsd.Llsd
import app.linkpoint.core.net.Http
import app.linkpoint.core.scene.MediaEntry
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaImplState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlugin
import app.linkpoint.quest.render.MediaFaceKey
import kotlinx.coroutines.CancellationException

/**
 * M6 step 406 — outbound object-media
 * navigation (docs/M6-MEDIA-NAVIGATE.md).
 *
 * Survey: the vendored trunk model already
 * pins the whole navigation contract
 * ([ObjectMediaPlayback] docstring, viewer
 * cf58687) — navigation POSTs exactly
 * `{object_id, current_url, texture_index}`
 * to the `ObjectMediaNavigate` capability
 * (already in `Caps.WANTED`, so the seed
 * fetch asks for it), and a navigation the
 * whitelist or `perms_interact` blocks
 * bounces back to the current URL, else the
 * home URL, else fails + unloads. The
 * helpers all stood vendored
 * (`navigatePayload`, `passesWhitelist`,
 * `permitsInteract`, `isNavigationAllowed`,
 * `navigateTo`, `bounceBack`) with no
 * caller: nothing POSTed the capability and
 * the session had no user-navigation entry
 * point. This file is that caller: the pure
 * decision, the POST bookkeeping, and the
 * capability POST itself. The decoder chunk
 * (WebView/MediaPlayer frame source) reports
 * user navigations into
 * `ViewerSession.navigateMedia` since M6
 * step 418 ([mediaPageNavigation] below is
 * the pure classification its WebView
 * intercept rides); navigation only moves
 * an impl to LOADING, exactly as the
 * trunk's `navigateTo` does — only a
 * decoded frame makes PLAYING.
 *
 * Unpinned parts, recorded not invented:
 * the whitelist match rule is the trunk's
 * prefix treatment (flagged in the vendored
 * helper); a blank candidate URL is treated
 * as blocked (bounce-back) rather than an
 * unload — the viewer rule for it is not
 * pinned; the capability reply body is
 * ignored (only the HTTP status counts —
 * the reply shape is not pinned); group
 * membership has no data source in this
 * shell yet (no object group id is decoded
 * into `SimObject`), so the session passes
 * `isGroupMember = false` unless a caller
 * knows better, which can only refuse a
 * group-only navigation, never allow one
 * the perms forbid. Media URLs are user
 * content: never logged (diagnostics keep
 * step 404's [redactedMediaUrl]).
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** What one user navigation decided. */
enum class MediaNavigateOutcome {
    /** Allowed: the impl navigated and the capability POST is owed. */
    ACCEPTED,

    /** Blocked: the impl bounced back to its current (else home) URL. */
    BOUNCED,

    /** Blocked with nothing to bounce to: the impl failed and unloaded. */
    FAILED,
}

/**
 * One navigation decision: the impl state
 * that now stands, the outcome, and the URL
 * the capability POST must carry (accepted
 * only — a bounce is local, the sim never
 * hears about a navigation it would have
 * refused).
 */
data class MediaNavigateDecision(
    val impl: MediaImplState,
    val outcome: MediaNavigateOutcome,
    /** The accepted candidate URL to POST, else null. */
    val postUrl: String?,
    /** The URL bounced back to, else null. */
    val bounceUrl: String?,
) {
    // The impl and candidate addresses never ride
    // a toString (M6 step 514).
    override fun toString(): String =
        "MediaNavigateDecision(impl=<redacted>, " +
            "outcome=$outcome, " +
            "postUrl=" +
            "${if (postUrl == null) null else "<redacted>"}, " +
            "bounceUrl=" +
            "${if (bounceUrl == null) null else "<redacted>"})"
}

/**
 * Decide one user navigation of [impl] to
 * [candidateUrl] against the standing
 * [entry] (the trunk's `mediaNavigated`
 * rule): allowed when the whitelist passes
 * AND the actor may interact
 * ([ObjectMediaPlayback.isNavigationAllowed]);
 * an allowed navigation loads through
 * [ObjectMediaPlayback.navigateTo]; a
 * blocked one bounces back
 * ([ObjectMediaPlayback.bounceBack]) —
 * current URL, else home URL, else the impl
 * fails and unloads.
 *
 * Plugin handling: the scheme-resolved
 * plugin rides `navigateTo`; an http/https
 * candidate resolves UNKNOWN, and when the
 * URL actually changed the standing plugin
 * is dropped back to UNKNOWN (needs a new
 * texture) so step 405's HEAD probe re-arms
 * for the new URL instead of a stale decoder
 * choice standing over different media. A
 * same-URL reload keeps its known plugin —
 * the type cannot have changed under the
 * same URL in any way the probe would
 * answer differently. The same rule applies
 * to a bounce that lands on a different URL
 * than the impl was on.
 */
fun decideMediaNavigate(
    entry: MediaEntry,
    impl: MediaImplState,
    candidateUrl: String,
    isOwner: Boolean,
    isGroupMember: Boolean,
): MediaNavigateDecision {
    val allowed = candidateUrl.isNotBlank() &&
        ObjectMediaPlayback.isNavigationAllowed(
            entry, candidateUrl, isOwner, isGroupMember,
        )
    if (allowed) {
        val plugin = ObjectMediaPlayback.resolvePlugin(candidateUrl, null)
        var next = ObjectMediaPlayback.navigateTo(impl, candidateUrl, plugin)
        if (plugin == MediaPlugin.UNKNOWN &&
            candidateUrl != impl.currentUrl &&
            next.plugin != MediaPlugin.UNKNOWN
        ) {
            next = next.copy(
                plugin = MediaPlugin.UNKNOWN,
                needsNewTexture = true,
            )
        }
        return MediaNavigateDecision(
            next, MediaNavigateOutcome.ACCEPTED, candidateUrl, null,
        )
    }
    val (bounced, back) = ObjectMediaPlayback.bounceBack(impl)
    if (back == null) {
        // Fails + unloads (the trunk docstring):
        // bounceBack marks failed; unload clears
        // the source and URLs it left standing.
        val failed = ObjectMediaPlayback.unload(bounced)
            .copy(failed = true)
        return MediaNavigateDecision(
            failed, MediaNavigateOutcome.FAILED, null, null,
        )
    }
    var next = bounced
    val plugin = ObjectMediaPlayback.resolvePlugin(back, null)
    if (back != impl.currentUrl) {
        next = if (plugin != MediaPlugin.UNKNOWN) {
            next.copy(plugin = plugin, needsNewTexture = true)
        } else if (next.plugin != MediaPlugin.UNKNOWN) {
            next.copy(
                plugin = MediaPlugin.UNKNOWN,
                needsNewTexture = true,
            )
        } else {
            next
        }
    }
    return MediaNavigateDecision(
        next, MediaNavigateOutcome.BOUNCED, null, back,
    )
}

/** One owed ObjectMediaNavigate POST: the face and the accepted URL. */
data class MediaNavigateRequest(
    val key: MediaFaceKey,
    /** The accepted candidate URL, verbatim (user content — never logged). */
    val url: String,
) {
    // The candidate address never rides a toString
    // (M6 step 514).
    override fun toString(): String =
        "MediaNavigateRequest(key=$key, " +
            "url=<redacted>)"
}

/**
 * The POST bookkeeping, mirroring steps
 * 404/405: one POST in flight per face for
 * a given URL (a repeat navigation to the
 * same URL while its POST is out is a
 * duplicate, suppressed), a failed POST
 * retries only after [RETRY_MS] (the next
 * navigation to that URL re-asks; nothing
 * here re-fires on its own — navigation is
 * user-driven, not snapshot-driven, so
 * there is no per-snapshot bound to apply).
 * A navigation to a different URL while one
 * is in flight supersedes it: the newer
 * POST goes out and the stale completion
 * clears nothing. Per-region: the connect
 * clears it with the circuit.
 */
class MediaNavigateTracker {
    private val inFlight = HashMap<MediaFaceKey, String>()
    private val retryAfterMs = HashMap<MediaFaceKey, Pair<String, Long>>()

    /** POSTs currently out. */
    val inFlightCount: Int get() = inFlight.size

    /**
     * Whether [request] may POST at [nowMs],
     * marking it in flight when it may. The
     * same face + URL already in flight, or
     * inside its failure-retry window, is
     * suppressed; anything else starts (and
     * supersedes a different in-flight URL
     * for the face).
     */
    fun tryStart(request: MediaNavigateRequest, nowMs: Long): Boolean {
        if (inFlight[request.key] == request.url) return false
        val retry = retryAfterMs[request.key]
        if (retry != null && retry.first == request.url &&
            nowMs < retry.second
        ) {
            return false
        }
        inFlight[request.key] = request.url
        return true
    }

    /** A POST landed; clears in-flight only if it is still the standing one. */
    fun markLanded(request: MediaNavigateRequest) {
        if (inFlight[request.key] == request.url) {
            inFlight.remove(request.key)
        }
        val retry = retryAfterMs[request.key]
        if (retry != null && retry.first == request.url) {
            retryAfterMs.remove(request.key)
        }
    }

    /** A POST failed: the same face + URL may re-POST after [RETRY_MS]. */
    fun markFailed(request: MediaNavigateRequest, nowMs: Long) {
        if (inFlight[request.key] == request.url) {
            inFlight.remove(request.key)
        }
        retryAfterMs[request.key] = request.url to nowMs + RETRY_MS
    }

    /** Forget everything (disconnect / re-enter: the media was the old region's). */
    fun clear() {
        inFlight.clear()
        retryAfterMs.clear()
    }

    companion object {
        /** A failed POST's retry delay (steps 404/405 use the same 30 s). */
        const val RETRY_MS = 30_000L
    }
}

object MediaNavigatePost {
    /**
     * POST one accepted navigation to the
     * region's ObjectMediaNavigate capability
     * URL — the vendored
     * [ObjectMediaPlayback.navigatePayload]
     * shape, LLSD, the [ObjectMediaFetch]
     * idiom (false on any failure, never
     * throwing except on cancellation). The
     * reply body is not read: its shape is
     * not pinned, and the sim's answer to a
     * navigation arrives as a new media
     * version + entry, which step 404's fetch
     * already lands.
     */
    suspend fun post(
        http: Http,
        url: String,
        request: MediaNavigateRequest,
    ): Boolean {
        if (url.isBlank()) return false
        return try {
            val body = Llsd.toXml(
                ObjectMediaPlayback.navigatePayload(
                    request.key.objectId,
                    request.key.faceIndex,
                    request.url,
                ),
            )
            val r = http.post(
                url,
                body.toByteArray(Charsets.UTF_8),
                "application/llsd+xml",
                mapOf("Accept" to "application/llsd+xml"),
                30_000,
            )
            r.ok
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }
}

/**
 * M6 step 418 — what one in-page
 * navigation attempt is owed
 * (docs/M6-MEDIA-PAGE-NAVIGATE.md).
 *
 * Until this step nothing called
 * `ViewerSession.navigateMedia` in
 * production: the WebView had no
 * navigation intercept, so a clicked
 * link moved the page while the impl
 * stayed pinned to the old URL — frames
 * of the new page submitted under the
 * old URL, the whitelist and
 * `perms_interact` never consulted, the
 * sim never told. The platform source
 * now classifies every main-frame
 * navigation here, purely, and only
 * [REPORT_TO_SESSION] reaches
 * `navigateMedia` (whose step-406
 * decision — whitelist AND perms, bounce
 * or fail, POST on accept — is the whole
 * gate; this function adds no second
 * verdict on where the page may go).
 */
enum class MediaPageNavigation {
    /**
     * The page loads it itself, unreported:
     * a subframe (the main URL does not
     * move), parcel media (no entry, no
     * whitelist/perms to gate, no
     * ObjectMediaNavigate to POST — its
     * page navigation stays local, steps
     * 413/414's click path unchanged), or
     * the standing document itself (an
     * exact reload or a fragment-only
     * move — the sim already holds this
     * URL, so there is nothing to POST,
     * and letting the WebView reload is
     * the only honest reload: reporting
     * it would move the impl to LOADING
     * over a decoder the reconcile sees
     * no reason to restart).
     */
    LET_PAGE_LOAD,

    /**
     * A different http/https document:
     * stop the WebView loading it here
     * and report it to the session. The
     * session's decision moves the impl
     * (accepted: LOADING on the candidate,
     * plugin re-probed, decoder replaced
     * by the snapshot reconcile; bounced:
     * LOADING back on the current/home
     * URL, the page that never left
     * still standing; failed: unloaded,
     * decoder stopped). Redirects report
     * too — the whitelist must gate where
     * the page actually lands, not only
     * where a link pointed — and so does
     * a script/meta navigation: no focus
     * gate is added, because the initial
     * load's own redirect happens before
     * any click could focus the face, and
     * a wearer link click already implies
     * the focused live page steps
     * 411/414 delivered the touch to.
     */
    REPORT_TO_SESSION,

    /**
     * The WebView must not load it and
     * the session is not asked: a blank
     * candidate, a non-http/https scheme
     * (mailto:/tel:/intent:/file:/
     * javascript:/data: to a different
     * document — no external app is
     * opened and no such URL is POSTed
     * to the sim as the media's current
     * URL; the standing document itself
     * still loads, so a data:/about:
     * entry page is untouched), or any
     * different document while the face
     * stands paused (the page is frozen;
     * a navigation must not unpause
     * media the wearer paused — touch
     * and keys already drop paused,
     * steps 411/415).
     */
    BLOCK,
}

/**
 * Classify one navigation of a WEB
 * decoder standing on [standingUrl]
 * toward [candidateUrl]. [isMainFrame]
 * is the platform's own word;
 * [objectMedia] is false only for the
 * parcel key; [paused] is the decoder's
 * standing pause. Fragment-only and
 * exact-reload candidates compare
 * equal after the fragment is stripped
 * and scheme/authority case is folded
 * (the path stays case-sensitive).
 */
fun mediaPageNavigation(
    standingUrl: String,
    candidateUrl: String?,
    isMainFrame: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaPageNavigation {
    if (!isMainFrame) return MediaPageNavigation.LET_PAGE_LOAD
    if (!objectMedia) return MediaPageNavigation.LET_PAGE_LOAD
    val candidate = candidateUrl?.trim().orEmpty()
    if (candidate.isEmpty()) return MediaPageNavigation.BLOCK
    if (mediaDocumentKey(candidate) ==
        mediaDocumentKey(standingUrl.trim())
    ) {
        return MediaPageNavigation.LET_PAGE_LOAD
    }
    val scheme = candidate.substringBefore(':').lowercase()
    if (scheme != "http" && scheme != "https") {
        return MediaPageNavigation.BLOCK
    }
    if (paused) return MediaPageNavigation.BLOCK
    return MediaPageNavigation.REPORT_TO_SESSION
}

/**
 * A URL's document identity for the
 * reload/anchor test: fragment
 * stripped, scheme and authority
 * case-folded, everything else
 * verbatim.
 */
private fun mediaDocumentKey(url: String): String {
    val noFragment = url.substringBefore('#')
    val schemeEnd = noFragment.indexOf("://")
    if (schemeEnd < 0) return noFragment
    val authorityEnd = noFragment.indexOf('/', schemeEnd + 3)
    val head = if (authorityEnd < 0) {
        noFragment
    } else {
        noFragment.substring(0, authorityEnd)
    }
    val tail = if (authorityEnd < 0) {
        ""
    } else {
        noFragment.substring(authorityEnd)
    }
    return head.lowercase() + tail
}

/**
 * The media controls panel's status
 * line for one reported page
 * navigation (step 418): the session's
 * decision, never a success it did not
 * decide — an accepted navigation reads
 * NAVIGATING (the impl is LOADING;
 * only a decoded frame of the new page
 * makes PLAYING), a bounce reads NAV
 * BLOCKED, a fail NAV FAILED, and a
 * face gone under the page MEDIA GONE.
 * The candidate URL is user content
 * and never rides the line.
 */
fun mediaPageNavigationStatusLine(
    faceIndex: Int,
    outcome: MediaNavigateOutcome?,
): String = when (outcome) {
    MediaNavigateOutcome.ACCEPTED -> "FACE $faceIndex NAVIGATING"
    MediaNavigateOutcome.BOUNCED -> "FACE $faceIndex NAV BLOCKED"
    MediaNavigateOutcome.FAILED -> "FACE $faceIndex NAV FAILED"
    null -> "FACE $faceIndex MEDIA GONE"
}


/**
 * Why a media page's download was
 * refused (M6 step 420 —
 * docs/M6-MEDIA-DOWNLOAD.md). This
 * shell has no download surface: no
 * file is written to the headset, no
 * external app is opened, and the
 * download URL is never POSTed to
 * the sim as the media's current
 * URL. The standing page and impl
 * stay exactly as they were; the
 * refusal is reported, never silent
 * (before this step the WebView had
 * no download listener at all, so a
 * parcel page's download click — the
 * one path step 418 lets load —
 * vanished without a word).
 */
enum class MediaDownloadRefusal {
    /** A real download candidate (http/https/blob/data): refused, downloads are unsupported here. */
    UNSUPPORTED,

    /** Blank or another scheme (file:/intent:/javascript:/…): blocked whole, like step 418's navigation block. */
    INVALID,
}

/** Classify one download candidate the platform offered. */
fun mediaDownloadRefusal(
    candidateUrl: String?,
): MediaDownloadRefusal {
    val candidate = candidateUrl?.trim().orEmpty()
    if (candidate.isEmpty()) {
        return MediaDownloadRefusal.INVALID
    }
    return when (
        candidate.substringBefore(':').lowercase()
    ) {
        "http", "https", "blob", "data" ->
            MediaDownloadRefusal.UNSUPPORTED
        else -> MediaDownloadRefusal.INVALID
    }
}

/**
 * The status line for one refused
 * download. The candidate URL, file
 * name and MIME type are user
 * content and never ride the line.
 * Parcel media has no face/panel, so
 * it names itself.
 */
fun mediaDownloadStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    refusal: MediaDownloadRefusal,
): String {
    val word = when (refusal) {
        MediaDownloadRefusal.UNSUPPORTED -> "REFUSED"
        MediaDownloadRefusal.INVALID -> "BLOCKED"
    }
    return if (objectMedia) {
        "FACE $faceIndex DOWNLOAD $word"
    } else {
        "PARCEL DOWNLOAD $word"
    }
}


/**
 * What one new-window request is owed
 * (M6 step 421 — docs/M6-MEDIA-NEW-
 * WINDOW.md). This shell has exactly
 * one WebView surface per media face:
 * there is no second window to open,
 * so a `_blank` link or a gesture
 * `window.open(url)` is routed in
 * place through the same gate a plain
 * link takes (step 418), and anything
 * that cannot honestly load in place
 * is refused or blocked and reported
 * — never silently dropped (before
 * this step the WebView had no
 * multiple-window support and no
 * chrome client, so `window.open`
 * vanished and `_blank` behaviour was
 * whatever the platform default did
 * ungated by any new-window rule).
 */
enum class MediaNewWindow {
    /** Object media, different http/https document: report to the session gate (step 406), like a plain link. */
    REPORT_TO_SESSION,

    /** Load in the standing WebView: parcel http/https, or the standing document itself (exact/fragment). */
    LOAD_IN_PLACE,

    /** No document to load (blank/about:blank shell) or no user gesture (script popup): refused, reported. */
    REFUSED,

    /** Other scheme, or any move while paused: blocked whole, reported, standing page unmoved. */
    BLOCKED,
}

/**
 * Classify one new-window candidate.
 * [userGesture] is the platform's own
 * word: a script popup with no gesture
 * never replaces the standing page.
 * A blank/about:blank candidate is
 * the `window.open()` shell a page
 * means to write into — unsupported
 * here, refused rather than faked as
 * an opened window. Paused blocks
 * both object and parcel (touch and
 * keys already drop paused, steps
 * 411/415). Object media then rides
 * [mediaPageNavigation] unchanged, so
 * whitelist/perms gate a `_blank`
 * target exactly as a plain link.
 */
fun mediaNewWindow(
    standingUrl: String,
    candidateUrl: String?,
    objectMedia: Boolean,
    paused: Boolean,
    userGesture: Boolean,
): MediaNewWindow {
    if (!userGesture) return MediaNewWindow.REFUSED
    val candidate = candidateUrl?.trim().orEmpty()
    if (candidate.isEmpty() ||
        candidate.equals("about:blank", ignoreCase = true)
    ) {
        return MediaNewWindow.REFUSED
    }
    val scheme = candidate.substringBefore(':').lowercase()
    if (scheme != "http" && scheme != "https") {
        return MediaNewWindow.BLOCKED
    }
    if (paused) return MediaNewWindow.BLOCKED
    if (!objectMedia) return MediaNewWindow.LOAD_IN_PLACE
    return when (mediaPageNavigation(
        standingUrl, candidate,
        isMainFrame = true,
        objectMedia = true,
        paused = false,
    )) {
        MediaPageNavigation.REPORT_TO_SESSION ->
            MediaNewWindow.REPORT_TO_SESSION
        MediaPageNavigation.LET_PAGE_LOAD ->
            MediaNewWindow.LOAD_IN_PLACE
        MediaPageNavigation.BLOCK ->
            MediaNewWindow.BLOCKED
    }
}

/**
 * The status line for a refused or
 * blocked new window. The candidate
 * URL is user content and never rides
 * the line; parcel media names itself.
 * REPORT/LOAD outcomes report through
 * their existing navigation lines, so
 * their wording here only states the
 * one-surface truth: in place.
 */
fun mediaNewWindowStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaNewWindow,
): String {
    val word = when (decision) {
        MediaNewWindow.REFUSED -> "REFUSED"
        MediaNewWindow.BLOCKED -> "BLOCKED"
        MediaNewWindow.REPORT_TO_SESSION,
        MediaNewWindow.LOAD_IN_PLACE -> "IN PLACE"
    }
    return if (objectMedia) {
        "FACE $faceIndex NEW WINDOW $word"
    } else {
        "PARCEL NEW WINDOW $word"
    }
}


/**
 * What a page's `window.close()` gets
 * (M6 step 424 — docs/M6-MEDIA-WINDOW-
 * CLOSE.md). Step 421 recorded it doing
 * nothing silently: no chrome-client
 * close handling stood, so a page that
 * tried to close itself vanished into
 * the platform default and the wearer
 * was told nothing. The standing page
 * is the wearer's media surface, not
 * the page's to close — object and
 * parcel alike, paused or playing — so
 * the only honest answer this shell
 * gives is a refusal, reported. A
 * second-window surface whose close
 * could be honoured does not exist
 * (step 421) and whether one should
 * is Joe's call, unbuilt.
 */
enum class MediaWindowClose {
    /** The standing page stays standing; the refusal is reported, the sim is never told. */
    REFUSED,
}

/**
 * Classify one `window.close()`. No
 * input opens a close path: neither
 * kind of media, and not the paused
 * state either — a frozen page is
 * still the wearer's surface. The
 * parameters stand so the rule is
 * stated, and tested, over exactly
 * the inputs a future close surface
 * would have to re-decide.
 */
fun mediaWindowClose(
    objectMedia: Boolean,
    paused: Boolean,
): MediaWindowClose {
    // Both inputs are read by the rule
    // above: neither grants a close.
    if (objectMedia || paused) {
        return MediaWindowClose.REFUSED
    }
    return MediaWindowClose.REFUSED
}

/**
 * The status line for a refused
 * `window.close()`. No URL rides it —
 * the platform hands over none, and
 * the standing page's URL is user
 * content that never rides a line.
 * Parcel media names itself, as the
 * download / new-window lines do.
 */
fun mediaWindowCloseStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaWindowClose,
): String {
    val word = when (decision) {
        MediaWindowClose.REFUSED -> "REFUSED"
    }
    return if (objectMedia) {
        "FACE $faceIndex CLOSE $word"
    } else {
        "PARCEL CLOSE $word"
    }
}

/**
 * Which JavaScript dialog a media page
 * asked for (M6 step 425 — docs/M6-MEDIA-
 * JS-DIALOG.md). `beforeunload` is not
 * one of these: it guards a navigation
 * the wearer ordered, so its answer is a
 * separate decision, recorded unbuilt.
 */
enum class MediaJsDialogKind { ALERT, CONFIRM, PROMPT }

/**
 * What a page's JavaScript dialog gets
 * (M6 step 425). No dialog handling
 * stood on the chrome client, so the
 * platform default showed its own
 * Android dialog and suspended the
 * page's script until it was dismissed
 * — a dialog on an offscreen WebView
 * the wearer in VR cannot see or
 * answer, wedging the page. This shell
 * has no dialog surface on the face
 * yet, so the honest answer is a
 * refusal, reported, with the script
 * resumed at once: an alert is
 * acknowledged, a confirm answers no,
 * a prompt answers nothing. The dialog
 * text is page content and is never
 * read, shown or logged. Showing the
 * text on the panel for a real answer
 * is a later chunk, unbuilt.
 */
enum class MediaJsDialog {
    /** No dialog is shown; the script resumes with the refusal answer, the sim is never told. */
    REFUSED,
}

/**
 * Classify one JavaScript dialog. No
 * input opens a dialog path: neither
 * kind of media, not the paused state,
 * and not the dialog kind either. The
 * parameters stand so the rule is
 * stated, and tested, over exactly the
 * inputs a future dialog surface would
 * have to re-decide.
 */
fun mediaJsDialog(
    kind: MediaJsDialogKind,
    objectMedia: Boolean,
    paused: Boolean,
): MediaJsDialog {
    if (kind == MediaJsDialogKind.ALERT ||
        objectMedia || paused
    ) {
        return MediaJsDialog.REFUSED
    }
    return MediaJsDialog.REFUSED
}

/**
 * The status line for a refused
 * JavaScript dialog. Neither the page
 * URL nor the dialog text rides it —
 * both are user content. Parcel media
 * names itself, as the download /
 * new-window / close lines do.
 */
fun mediaJsDialogStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    kind: MediaJsDialogKind,
    decision: MediaJsDialog,
): String {
    val word = when (decision) {
        MediaJsDialog.REFUSED -> "REFUSED"
    }
    val name = when (kind) {
        MediaJsDialogKind.ALERT -> "ALERT"
        MediaJsDialogKind.CONFIRM -> "CONFIRM"
        MediaJsDialogKind.PROMPT -> "PROMPT"
    }
    return if (objectMedia) {
        "FACE $faceIndex $name $word"
    } else {
        "PARCEL $name $word"
    }
}

/**
 * What a media page asked permission
 * for (M6 step 426 — docs/M6-MEDIA-
 * PERMISSION.md), coarse only: the
 * kind may ride the status line, the
 * origin and the exact resource list
 * never do. GEOLOCATION arrives on its
 * own platform prompt, the rest as
 * permission-request resources.
 */
enum class MediaPermissionKind {
    CAMERA, MICROPHONE, GEOLOCATION,
    PROTECTED_MEDIA, MIDI, OTHER,
}

/**
 * Classify a permission request's
 * resources to one coarse kind. A
 * request may name several; the most
 * sensitive named wins, so the report
 * never understates what was asked.
 * Resource names are the platform's
 * documented strings, matched here as
 * plain text so this model stays pure.
 */
fun mediaPermissionKind(
    resources: List<String>,
): MediaPermissionKind = when {
    resources.any { it.endsWith("VIDEO_CAPTURE") } ->
        MediaPermissionKind.CAMERA
    resources.any { it.endsWith("AUDIO_CAPTURE") } ->
        MediaPermissionKind.MICROPHONE
    resources.any {
        it.endsWith("PROTECTED_MEDIA_ID")
    } -> MediaPermissionKind.PROTECTED_MEDIA
    resources.any { it.endsWith("MIDI_SYSEX") } ->
        MediaPermissionKind.MIDI
    else -> MediaPermissionKind.OTHER
}

/**
 * What a page's permission request
 * gets (M6 step 426). No permission
 * handling stood on the chrome client,
 * so requests took the platform
 * default — denied, but silently: the
 * wearer never learned a media-prim
 * page had asked for their camera,
 * microphone or location. The wearer's
 * sensors are never handed to a page
 * standing on a prim, and no grant
 * path exists in this shell; granting
 * anything is Joe's call, unbuilt. So
 * the answer stays refusal, now
 * reported. The origin is never read
 * for display or logging.
 */
enum class MediaPermission {
    /** Denied at once; nothing is granted, the sim is never told. */
    REFUSED,
}

/**
 * Classify one permission request. No
 * input opens a grant path: neither
 * kind of media, not the paused state,
 * and not what was asked for either.
 * The parameters stand so the rule is
 * stated, and tested, over exactly the
 * inputs a future grant surface would
 * have to re-decide.
 */
fun mediaPermission(
    kind: MediaPermissionKind,
    objectMedia: Boolean,
    paused: Boolean,
): MediaPermission {
    if (kind == MediaPermissionKind.CAMERA ||
        objectMedia || paused
    ) {
        return MediaPermission.REFUSED
    }
    return MediaPermission.REFUSED
}

/**
 * The status line for a refused
 * permission request. Only the coarse
 * kind rides it — never the origin,
 * the page URL, or the exact resource
 * list. Parcel media names itself, as
 * the download / new-window / close /
 * dialog lines do.
 */
fun mediaPermissionStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    kind: MediaPermissionKind,
    decision: MediaPermission,
): String {
    val word = when (decision) {
        MediaPermission.REFUSED -> "REFUSED"
    }
    val name = when (kind) {
        MediaPermissionKind.CAMERA -> "CAMERA"
        MediaPermissionKind.MICROPHONE -> "MIC"
        MediaPermissionKind.GEOLOCATION ->
            "GEOLOCATION"
        MediaPermissionKind.PROTECTED_MEDIA ->
            "PROTECTED MEDIA"
        MediaPermissionKind.MIDI -> "MIDI"
        MediaPermissionKind.OTHER -> "PERMISSION"
    }
    return if (objectMedia) {
        "FACE $faceIndex $name $word"
    } else {
        "PARCEL $name $word"
    }
}

/**
 * What a page's file-chooser ask gets
 * (M6 step 427 — docs/M6-MEDIA-FILE-
 * CHOOSER.md). No file-chooser handling
 * stood on the chrome client, so an
 * `<input type=file>` ask took the
 * platform default — refused, but
 * silently: the wearer never learned a
 * media-prim page had asked them to
 * hand over a file from the headset.
 * This shell has no file picker on the
 * face, and the wearer's files are
 * never handed to a page standing on a
 * prim, so the answer stays refusal,
 * now reported. The accepted types,
 * the capture hint and any filename
 * are page content and are never read,
 * shown or logged. A real picker is
 * Joe's call, unbuilt.
 */
enum class MediaFileChooser {
    /** No chooser is shown; no file is handed over, the sim is never told. */
    REFUSED,
}

/**
 * Classify one file-chooser ask. No
 * input opens a picker path: neither
 * kind of media, and not the paused
 * state either. The parameters stand
 * so the rule is stated, and tested,
 * over exactly the inputs a future
 * picker surface would have to
 * re-decide.
 */
fun mediaFileChooser(
    objectMedia: Boolean,
    paused: Boolean,
): MediaFileChooser {
    if (objectMedia || paused) {
        return MediaFileChooser.REFUSED
    }
    return MediaFileChooser.REFUSED
}

/**
 * The status line for a refused file
 * chooser. Neither the page URL nor
 * any filename or accepted type rides
 * it — all are user content. Parcel
 * media names itself, as the download
 * / new-window / close / dialog /
 * permission lines do.
 */
fun mediaFileChooserStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaFileChooser,
): String {
    val word = when (decision) {
        MediaFileChooser.REFUSED -> "REFUSED"
    }
    return if (objectMedia) {
        "FACE $faceIndex FILE CHOOSER $word"
    } else {
        "PARCEL FILE CHOOSER $word"
    }
}

/**
 * What a page's beforeunload guard gets
 * (M6 step 428 — docs/M6-MEDIA-
 * BEFOREUNLOAD.md). No beforeunload
 * handling stood on the chrome client,
 * so a page that set a beforeunload
 * handler took the platform default
 * when a navigation or unload was
 * attempted: Android's own dialog, or
 * the script suspended behind the
 * offscreen WebView — either way the
 * page could block a navigation the
 * wearer ordered. The media on a prim
 * is the wearer's to navigate, not the
 * page's to hold, so the guard is
 * refused: the unload is confirmed to
 * proceed and the attempt is reported.
 * The URL and the handler's message are
 * page content and are never read,
 * shown or logged. Showing the dialog
 * text and letting the wearer choose to
 * stay is Joe's call, unbuilt.
 */
enum class MediaBeforeUnload {
    /** The guard is refused; the unload proceeds, the sim is never told. */
    REFUSED,
}

/**
 * Classify one beforeunload guard. No
 * input lets the page hold the wearer:
 * neither kind of media, and not the
 * paused state either. The parameters
 * stand so the rule is stated, and
 * tested, over exactly the inputs a
 * future stay/leave surface would have
 * to re-decide.
 */
fun mediaBeforeUnload(
    objectMedia: Boolean,
    paused: Boolean,
): MediaBeforeUnload {
    if (objectMedia || paused) {
        return MediaBeforeUnload.REFUSED
    }
    return MediaBeforeUnload.REFUSED
}

/**
 * The status line for a refused
 * beforeunload guard. Neither the page
 * URL nor the handler's message rides
 * it — both are page content. Parcel
 * media names itself, as the download
 * / new-window / close / dialog /
 * permission / file-chooser lines do.
 */
fun mediaBeforeUnloadStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaBeforeUnload,
): String {
    val word = when (decision) {
        MediaBeforeUnload.REFUSED -> "REFUSED"
    }
    return if (objectMedia) {
        "FACE $faceIndex BEFOREUNLOAD $word"
    } else {
        "PARCEL BEFOREUNLOAD $word"
    }
}

/**
 * How a media page's renderer process
 * died (M6 step 429 — docs/M6-MEDIA-
 * RENDERER-GONE.md). No
 * onRenderProcessGone stood on the
 * standing WebViewClient, so a renderer
 * crash or system kill took the
 * platform default: the whole app
 * process is killed with it. One heavy
 * or hostile media-prim page could
 * therefore take the viewer down. The
 * death is now handled here: the dead
 * WebView is retired through the
 * decoder-failure path (bounded retry /
 * retire decides what stands next), the
 * app lives, and the wearer is told.
 * The page URL is page content and
 * never rides the report.
 */
enum class MediaRendererGone {
    /** The renderer crashed (didCrash). */
    CRASHED,
    /** The system killed the renderer, e.g. to reclaim memory. */
    KILLED,
}

/** Classify one renderer death from the platform's crash word. */
fun mediaRendererGone(didCrash: Boolean): MediaRendererGone =
    if (didCrash) MediaRendererGone.CRASHED
    else MediaRendererGone.KILLED

/**
 * The status line for a renderer death.
 * The page URL never rides it; parcel
 * media names itself, as the other
 * media lines do.
 */
fun mediaRendererGoneStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    gone: MediaRendererGone,
): String {
    val word = when (gone) {
        MediaRendererGone.CRASHED -> "CRASHED"
        MediaRendererGone.KILLED -> "KILLED"
    }
    return if (objectMedia) {
        "FACE $faceIndex RENDERER $word"
    } else {
        "PARCEL RENDERER $word"
    }
}

/**
 * Why a media page's TLS handshake was
 * refused (M6 step 430 — docs/M6-MEDIA-
 * SSL-AUTH.md). No onReceivedSslError
 * stood on the standing WebViewClient,
 * so a bad certificate took the platform
 * default: cancelled, but silently — the
 * wearer saw a dead face and never
 * learned the page's certificate was the
 * reason. The load is still cancelled,
 * always: proceeding past a certificate
 * error is never offered (a media-prim
 * page does not get to talk the wearer
 * past TLS), and the coarse kind is
 * reported. The URL, host and
 * certificate are page content and never
 * ride the report.
 */
enum class MediaSslErrorKind {
    /** Certificate not yet valid. */
    NOT_YET_VALID,
    /** Certificate expired. */
    EXPIRED,
    /** Certificate does not match the host. */
    HOST_MISMATCH,
    /** Certificate chain untrusted. */
    UNTRUSTED,
    /** Certificate date or form invalid, or unknown. */
    INVALID,
}

/**
 * Classify one platform SSL primary-error
 * code (android.net.http.SslError:
 * 0 not-yet-valid, 1 expired, 2 id
 * mismatch, 3 untrusted, 4 date invalid,
 * 5 invalid). Anything unrecognised
 * reads INVALID — refused either way.
 */
fun mediaSslErrorKind(primaryError: Int): MediaSslErrorKind =
    when (primaryError) {
        0 -> MediaSslErrorKind.NOT_YET_VALID
        1 -> MediaSslErrorKind.EXPIRED
        2 -> MediaSslErrorKind.HOST_MISMATCH
        3 -> MediaSslErrorKind.UNTRUSTED
        else -> MediaSslErrorKind.INVALID
    }

/** What a TLS certificate error gets: refused, always. */
enum class MediaSslError {
    /** The load is cancelled; proceed is never called. */
    REFUSED,
}

/**
 * Classify one certificate error. No
 * input lets the page past TLS: neither
 * kind of media, not the paused state,
 * not the error kind either. The
 * parameters stand so the rule is
 * stated, and tested, over exactly the
 * inputs a future proceed surface would
 * have to re-decide — that surface is
 * Joe's call, unbuilt.
 */
fun mediaSslError(
    kind: MediaSslErrorKind,
    objectMedia: Boolean,
    paused: Boolean,
): MediaSslError {
    if (kind == MediaSslErrorKind.EXPIRED ||
        objectMedia || paused
    ) {
        return MediaSslError.REFUSED
    }
    return MediaSslError.REFUSED
}

/**
 * The status line for a refused
 * certificate error. Neither the page
 * URL nor the host rides it; parcel
 * media names itself, as the other
 * media lines do.
 */
fun mediaSslErrorStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    kind: MediaSslErrorKind,
    decision: MediaSslError,
): String {
    val kindWord = when (kind) {
        MediaSslErrorKind.NOT_YET_VALID -> "NOT YET VALID"
        MediaSslErrorKind.EXPIRED -> "EXPIRED"
        MediaSslErrorKind.HOST_MISMATCH -> "HOST MISMATCH"
        MediaSslErrorKind.UNTRUSTED -> "UNTRUSTED"
        MediaSslErrorKind.INVALID -> "INVALID"
    }
    val word = when (decision) {
        MediaSslError.REFUSED -> "REFUSED"
    }
    return if (objectMedia) {
        "FACE $faceIndex SSL $kindWord $word"
    } else {
        "PARCEL SSL $kindWord $word"
    }
}

/**
 * What an HTTP authentication challenge
 * gets (M6 step 430). No
 * onReceivedHttpAuthRequest stood, so a
 * page behind HTTP basic/digest auth
 * took the platform default: cancelled,
 * silently. The challenge is still
 * cancelled, always: no credential is
 * ever supplied to a media-prim page
 * (there is no credential surface, and
 * inventing one is Joe's call), and the
 * refusal is reported. The host and
 * realm are page content and are never
 * read, shown or logged.
 */
enum class MediaHttpAuth {
    /** The challenge is cancelled; no credential is supplied. */
    REFUSED,
}

/**
 * Classify one HTTP auth challenge. No
 * input supplies a credential: neither
 * kind of media, and not the paused
 * state either.
 */
fun mediaHttpAuth(
    objectMedia: Boolean,
    paused: Boolean,
): MediaHttpAuth {
    if (objectMedia || paused) {
        return MediaHttpAuth.REFUSED
    }
    return MediaHttpAuth.REFUSED
}

/**
 * The status line for a refused HTTP
 * auth challenge. Neither the host nor
 * the realm rides it; parcel media
 * names itself.
 */
fun mediaHttpAuthStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaHttpAuth,
): String {
    val word = when (decision) {
        MediaHttpAuth.REFUSED -> "REFUSED"
    }
    return if (objectMedia) {
        "FACE $faceIndex HTTP AUTH $word"
    } else {
        "PARCEL HTTP AUTH $word"
    }
}

/**
 * What a client-certificate request gets
 * (M6 step 431 — docs/M6-MEDIA-CLIENT-
 * CERT.md). No onReceivedClientCertRequest
 * stood on the standing WebViewClient, so
 * a media page whose server asked for a
 * client certificate (mutual TLS) took
 * the platform default: cancelled, but
 * silently — the wearer saw a dead face
 * and never learned a certificate was
 * the reason. The request is still
 * cancelled, always: no certificate is
 * ever presented to a media-prim page
 * (there is no certificate-selection
 * surface, and inventing one is Joe's
 * call), and the refusal is reported.
 * The host, port, key types and issuers
 * are page content and are never read,
 * shown or logged.
 */
enum class MediaClientCert {
    /** The request is cancelled; no certificate is presented. */
    REFUSED,
}

/**
 * Classify one client-certificate
 * request. No input presents a
 * certificate: neither kind of media,
 * and not the paused state either. The
 * parameters stand so the rule is
 * stated, and tested, over exactly the
 * inputs a future selection surface
 * would have to re-decide — that surface
 * is Joe's call, unbuilt.
 */
fun mediaClientCert(
    objectMedia: Boolean,
    paused: Boolean,
): MediaClientCert {
    if (objectMedia || paused) {
        return MediaClientCert.REFUSED
    }
    return MediaClientCert.REFUSED
}

/**
 * The status line for a refused
 * client-certificate request. Neither
 * the host nor any certificate detail
 * rides it; parcel media names itself,
 * as the other media lines do.
 */
fun mediaClientCertStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaClientCert,
): String {
    val word = when (decision) {
        MediaClientCert.REFUSED -> "REFUSED"
    }
    return if (objectMedia) {
        "FACE $faceIndex CLIENT CERT $word"
    } else {
        "PARCEL CLIENT CERT $word"
    }
}

/**
 * What a form-resubmission ask gets
 * (M6 step 432 — docs/M6-MEDIA-FORM-
 * SAFEBROWSING.md). No onFormResubmission
 * stood on the standing WebViewClient,
 * so going back/forward to a POST result
 * took the platform default: the
 * dontResend message, silently — the
 * wearer saw a page that did not reload
 * and never learned resubmitting the
 * form data was the reason. The data is
 * still never resent, always: a media
 * page's POST body is page content the
 * viewer will not replay on a history
 * move (a resend-confirmation surface
 * is Joe's call, unbuilt), and the
 * refusal is reported. The URL and the
 * form data are never read, shown or
 * logged.
 */
enum class MediaFormResubmission {
    /** dontResend is sent; nothing is replayed. */
    REFUSED,
}

/**
 * Classify one form-resubmission ask.
 * No input resends: neither kind of
 * media, and not the paused state
 * either. The parameters stand so the
 * rule is stated, and tested, over
 * exactly the inputs a future
 * confirmation surface would have to
 * re-decide — that surface is Joe's
 * call, unbuilt.
 */
fun mediaFormResubmission(
    objectMedia: Boolean,
    paused: Boolean,
): MediaFormResubmission {
    if (objectMedia || paused) {
        return MediaFormResubmission.REFUSED
    }
    return MediaFormResubmission.REFUSED
}

/**
 * The status line for a refused form
 * resubmission. Neither the URL nor
 * any form data rides it; parcel media
 * names itself, as the other media
 * lines do.
 */
fun mediaFormResubmissionStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaFormResubmission,
): String {
    val word = when (decision) {
        MediaFormResubmission.REFUSED -> "REFUSED"
    }
    return if (objectMedia) {
        "FACE $faceIndex FORM RESUBMIT $word"
    } else {
        "PARCEL FORM RESUBMIT $word"
    }
}

/**
 * The Safe Browsing threat kinds, from
 * the platform's threat code (M6 step
 * 432). Codes verified against the SDK
 * android.jar WebViewClient constants:
 * SAFE_BROWSING_THREAT_UNKNOWN 0,
 * MALWARE 1, PHISHING 2,
 * UNWANTED_SOFTWARE 3, BILLING 4; any
 * other code reads UNKNOWN. The kind
 * is coarse platform classification,
 * safe to show; the URL that tripped
 * it never rides the line.
 */
enum class MediaSafeBrowsingKind {
    UNKNOWN, MALWARE, PHISHING,
    UNWANTED_SOFTWARE, BILLING,
}

fun mediaSafeBrowsingKind(
    threatType: Int,
): MediaSafeBrowsingKind = when (threatType) {
    1 -> MediaSafeBrowsingKind.MALWARE
    2 -> MediaSafeBrowsingKind.PHISHING
    3 -> MediaSafeBrowsingKind.UNWANTED_SOFTWARE
    4 -> MediaSafeBrowsingKind.BILLING
    else -> MediaSafeBrowsingKind.UNKNOWN
}

/**
 * What a Safe Browsing hit gets (M6
 * step 432). No onSafeBrowsingHit stood
 * on the standing WebViewClient, so a
 * flagged page took the platform
 * default interstitial — a full-page
 * browser surface on an offscreen media
 * face, with a proceed path the wearer
 * cannot meaningfully judge in-world.
 * The hit is refused instead, always:
 * backToSafety, never proceed and never
 * the interstitial (a proceed surface
 * is Joe's call, unbuilt), and the
 * refusal is reported with the coarse
 * threat kind. The URL is never read,
 * shown or logged.
 */
enum class MediaSafeBrowsing {
    /** backToSafety; the flagged page never loads. */
    REFUSED,
}

/**
 * Classify one Safe Browsing hit. No
 * input proceeds: no threat kind,
 * neither kind of media, and not the
 * paused state either.
 */
fun mediaSafeBrowsing(
    objectMedia: Boolean,
    paused: Boolean,
    kind: MediaSafeBrowsingKind,
): MediaSafeBrowsing {
    if (objectMedia || paused ||
        kind == MediaSafeBrowsingKind.UNKNOWN
    ) {
        return MediaSafeBrowsing.REFUSED
    }
    return MediaSafeBrowsing.REFUSED
}

/**
 * The status line for a refused Safe
 * Browsing hit. The coarse kind rides
 * it; the URL never does. Parcel media
 * names itself, as the other lines do.
 */
fun mediaSafeBrowsingStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    kind: MediaSafeBrowsingKind,
    decision: MediaSafeBrowsing,
): String {
    val kindWord = when (kind) {
        MediaSafeBrowsingKind.UNKNOWN -> "UNKNOWN"
        MediaSafeBrowsingKind.MALWARE -> "MALWARE"
        MediaSafeBrowsingKind.PHISHING -> "PHISHING"
        MediaSafeBrowsingKind.UNWANTED_SOFTWARE ->
            "UNWANTED SOFTWARE"
        MediaSafeBrowsingKind.BILLING -> "BILLING"
    }
    val word = when (decision) {
        MediaSafeBrowsing.REFUSED -> "REFUSED"
    }
    return if (objectMedia) {
        "FACE $faceIndex SAFE BROWSING $kindWord $word"
    } else {
        "PARCEL SAFE BROWSING $kindWord $word"
    }
}

/**
 * What an HTML5 fullscreen ask gets
 * (M6 step 433 — docs/M6-MEDIA-
 * FULLSCREEN.md). No onShowCustomView
 * stood on the standing WebChromeClient,
 * so a page calling requestFullscreen
 * (or a video going fullscreen) took
 * the platform default with no report.
 * The prim face IS the surface — there
 * is no window to hand a custom view
 * to — so the ask is refused, always:
 * the callback's onCustomViewHidden()
 * is invoked and the custom view is
 * never retained or shown (a real
 * fullscreen surface is Joe's call,
 * unbuilt), and the refusal is
 * reported. The URL is never read,
 * shown or logged.
 */
enum class MediaFullscreen {
    /** onCustomViewHidden; nothing is shown. */
    REFUSED,
}

/**
 * Classify one fullscreen ask. No
 * input shows: neither kind of media,
 * and not the paused state either.
 * The parameters stand so the rule is
 * stated, and tested, over exactly the
 * inputs a future fullscreen surface
 * would have to re-decide — that
 * surface is Joe's call, unbuilt.
 */
fun mediaFullscreen(
    objectMedia: Boolean,
    paused: Boolean,
): MediaFullscreen {
    if (objectMedia || paused) {
        return MediaFullscreen.REFUSED
    }
    return MediaFullscreen.REFUSED
}

/**
 * The status line for a refused
 * fullscreen ask. The URL never rides
 * it; parcel media names itself, as
 * the other media lines do.
 */
fun mediaFullscreenStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaFullscreen,
): String {
    val word = when (decision) {
        MediaFullscreen.REFUSED -> "REFUSED"
    }
    return if (objectMedia) {
        "FACE $faceIndex FULLSCREEN $word"
    } else {
        "PARCEL FULLSCREEN $word"
    }
}

/**
 * What a redirect loop gets (M6 step
 * 434 — docs/M6-MEDIA-REDIRECT-LOOP.md).
 * No onTooManyRedirects stood on the
 * standing WebViewClient, so a page
 * bouncing through redirects past the
 * platform limit took the platform
 * default: the load cancelled with no
 * report, and the wearer saw a face
 * that simply never arrived. The loop
 * is refused instead, always: the
 * cancel message is sent and the
 * continue message never is (a
 * keep-redirecting surface is Joe's
 * call, unbuilt), and the refusal is
 * reported. The URL is never read,
 * shown or logged.
 */
enum class MediaRedirectLoop {
    /** cancelMsg sent; the load stops. */
    REFUSED,
}

/**
 * Classify one redirect loop. No input
 * continues: neither kind of media,
 * and not the paused state either. The
 * parameters stand so the rule is
 * stated, and tested, over exactly the
 * inputs a future continue surface
 * would have to re-decide — that
 * surface is Joe's call, unbuilt.
 */
fun mediaRedirectLoop(
    objectMedia: Boolean,
    paused: Boolean,
): MediaRedirectLoop {
    if (objectMedia || paused) {
        return MediaRedirectLoop.REFUSED
    }
    return MediaRedirectLoop.REFUSED
}

/**
 * The status line for a refused
 * redirect loop. The URL never rides
 * it; parcel media names itself, as
 * the other media lines do.
 */
fun mediaRedirectLoopStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaRedirectLoop,
): String {
    val word = when (decision) {
        MediaRedirectLoop.REFUSED -> "REFUSED"
    }
    return if (objectMedia) {
        "FACE $faceIndex REDIRECT LOOP $word"
    } else {
        "PARCEL REDIRECT LOOP $word"
    }
}

/**
 * What an HTTP error response gets
 * (M6 step 435 — docs/M6-MEDIA-HTTP-
 * ERROR.md). No onReceivedHttpError
 * stood on the standing WebViewClient,
 * so a media page answering 404/500
 * took the platform default: the error
 * body rendered (or not) with no
 * report, and the wearer never learned
 * the server had refused the page. A
 * main-frame error status is reported
 * instead; the decoder is NOT stopped
 * — the error body renders as the
 * platform gives it, and onReceived-
 * Error remains transport death. A
 * subresource miss is the page's
 * business, the same rule onReceived-
 * Error already follows. Only the
 * numeric status code is read; the
 * URL, reason phrase, headers and
 * body never are.
 */
enum class MediaHttpError {
    /** Main-frame 4xx/5xx; reported. */
    REPORTED,

    /** Subresource or non-error code. */
    IGNORED,
}

/**
 * Classify one HTTP error response.
 * Only a main-frame status in
 * 400..599 reports: the page may
 * still render around a subresource
 * miss, and a non-error code is not
 * an error however it arrived.
 * Neither kind of media, and not the
 * paused state either, changes that;
 * those parameters stand so the rule
 * is stated, and tested, over exactly
 * the inputs a future re-decision
 * would have to revisit.
 */
fun mediaHttpError(
    statusCode: Int,
    isMainFrame: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaHttpError {
    if (!isMainFrame ||
        statusCode !in 400..599
    ) {
        return MediaHttpError.IGNORED
    }
    if (objectMedia || paused) {
        return MediaHttpError.REPORTED
    }
    return MediaHttpError.REPORTED
}

/**
 * The status line for a reported HTTP
 * error: the numeric code only — the
 * URL, reason phrase, headers and
 * body never ride it; parcel media
 * names itself, as the other media
 * lines do. IGNORED has no line: it
 * is never shown, so it formats as
 * the empty string rather than a
 * line that could mislead.
 */
fun mediaHttpErrorStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    statusCode: Int,
    decision: MediaHttpError,
): String {
    return when (decision) {
        MediaHttpError.IGNORED -> ""
        MediaHttpError.REPORTED ->
            if (objectMedia) {
                "FACE $faceIndex HTTP $statusCode"
            } else {
                "PARCEL HTTP $statusCode"
            }
    }
}

/**
 * What a JavaScript console message
 * gets (M6 step 436 — docs/M6-MEDIA-
 * CONSOLE.md). No onConsoleMessage
 * stood on the standing
 * WebChromeClient, so a media page's
 * console output took the platform
 * default: unhandled, and left to the
 * platform's own logging of page
 * content, with no report when the
 * page's script had errored. An
 * ERROR-level message is reported
 * instead — by level only. The
 * message text, source id and line
 * number are page content and are
 * never read, shown or logged. The
 * decoder is NOT stopped: a script
 * error does not end the page, and
 * transport death stays with
 * onReceivedError. Every other level
 * is console chatter and must not
 * spam the status line.
 */
enum class MediaConsole {
    /** ERROR level; reported. */
    REPORTED,

    /** Any other or absent level. */
    IGNORED,
}

/**
 * Classify one console message by its
 * level name alone. The platform
 * passes the level as an enum
 * (TIP/LOG/WARNING/ERROR/DEBUG);
 * the shell hands this model the
 * enum's name so the model stays
 * Android-free. Only ERROR reports,
 * matched case-insensitively so the
 * rule does not hinge on the
 * platform's exact casing; every
 * other level, and no level at all,
 * is IGNORED. Neither kind of
 * media, and not the paused state
 * either, changes that; those
 * parameters stand so the rule is
 * stated, and tested, over exactly
 * the inputs a future re-decision
 * would have to revisit.
 */
fun mediaConsole(
    levelName: String?,
    objectMedia: Boolean,
    paused: Boolean,
): MediaConsole {
    if (!levelName.equals("ERROR", ignoreCase = true)) {
        return MediaConsole.IGNORED
    }
    if (objectMedia || paused) {
        return MediaConsole.REPORTED
    }
    return MediaConsole.REPORTED
}

/**
 * The status line for a reported
 * console error: the level word
 * only — the message text, source
 * id and line number never ride it;
 * parcel media names itself, as the
 * other media lines do. IGNORED has
 * no line: it is never shown, so it
 * formats as the empty string
 * rather than a line that could
 * mislead.
 */
fun mediaConsoleStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaConsole,
): String {
    return when (decision) {
        MediaConsole.IGNORED -> ""
        MediaConsole.REPORTED ->
            if (objectMedia) {
                "FACE $faceIndex CONSOLE ERROR"
            } else {
                "PARCEL CONSOLE ERROR"
            }
    }
}

/**
 * What an automatic login request
 * gets (M6 step 437 — docs/M6-MEDIA-
 * LOGIN-REQUEST.md). No
 * onReceivedLoginRequest stood on
 * the standing WebViewClient, so a
 * media page asking the platform to
 * log it in automatically took the
 * platform default, which may try
 * an auto-login through the device
 * account store when an account is
 * named — a credential act on a
 * media-prim page's say-so, with no
 * report. The request is refused,
 * always: no auto-login is ever
 * attempted and no credential is
 * ever supplied (there is no login
 * surface on the face, and
 * inventing one is Joe's call), and
 * the refusal is reported. The
 * realm, account and args are page
 * / server content and are never
 * read, shown or logged. The
 * decoder is NOT stopped: the page
 * continues unauthenticated, as it
 * stands, and transport death
 * stays with onReceivedError.
 */
enum class MediaLoginRequest {
    /** No auto-login is attempted; no credential is supplied. */
    REFUSED,
}

/**
 * Classify one automatic login
 * request. No input logs in:
 * neither kind of media, and not
 * the paused state either. The
 * parameters stand so the rule is
 * stated, and tested, over exactly
 * the inputs a future login surface
 * would have to re-decide — that
 * surface is Joe's call, unbuilt.
 */
fun mediaLoginRequest(
    objectMedia: Boolean,
    paused: Boolean,
): MediaLoginRequest {
    if (objectMedia || paused) {
        return MediaLoginRequest.REFUSED
    }
    return MediaLoginRequest.REFUSED
}

/**
 * The status line for a refused
 * automatic login request. Neither
 * the realm nor the account nor
 * the args ride it; parcel media
 * names itself, as the other media
 * lines do.
 */
fun mediaLoginRequestStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaLoginRequest,
): String {
    val word = when (decision) {
        MediaLoginRequest.REFUSED -> "REFUSED"
    }
    return if (objectMedia) {
        "FACE $faceIndex LOGIN $word"
    } else {
        "PARCEL LOGIN $word"
    }
}

/**
 * What a media page's title gets (M6
 * step 438 — docs/M6-MEDIA-TITLE.md).
 * No onReceivedTitle stood on the
 * standing WebChromeClient, so the
 * title a media page announced took
 * the platform default: silently
 * dropped, and the wearer was never
 * told what page the face stands on.
 * A non-blank title is reported
 * instead, sanitised for the status
 * line (see [mediaTitleText]); a
 * blank or absent title is IGNORED —
 * it names nothing, and an empty
 * report would only spam the line.
 * The title is page content: it is
 * shown only on the wearer's own
 * status line, never logged, never
 * reported to the grid, and retained
 * nowhere past that line. The
 * decoder is NOT stopped either way:
 * a title is information, not a
 * refusal, and transport death stays
 * with onReceivedError.
 */
enum class MediaTitle {
    /** Non-blank after sanitising; reported. */
    REPORTED,

    /** Blank or absent; never shown. */
    IGNORED,
}

/** Longest title the status line carries. */
const val MEDIA_TITLE_MAX_CHARS = 48

/**
 * The title as the status line may
 * carry it: control characters and
 * whitespace runs collapse to single
 * spaces, the ends trim, and anything
 * past [MEDIA_TITLE_MAX_CHARS] is cut
 * with an ellipsis marker inside the
 * cap, so one page cannot flood the
 * line or break its shape with
 * newlines. A blank or absent title
 * sanitises to the empty string.
 */
fun mediaTitleText(rawTitle: String?): String {
    if (rawTitle == null) return ""
    val collapsed = StringBuilder()
    var pendingSpace = false
    for (ch in rawTitle) {
        if (ch.isWhitespace() || ch.isISOControl()) {
            pendingSpace = collapsed.isNotEmpty()
        } else {
            if (pendingSpace) {
                collapsed.append(' ')
                pendingSpace = false
            }
            collapsed.append(ch)
        }
    }
    val text = collapsed.toString()
    if (text.length <= MEDIA_TITLE_MAX_CHARS) {
        return text
    }
    var cut = text.take(MEDIA_TITLE_MAX_CHARS - 1)
        .trimEnd()
    if (cut.isNotEmpty() &&
        cut.last().isHighSurrogate()
    ) {
        cut = cut.dropLast(1).trimEnd()
    }
    return cut + "…"
}

/**
 * Classify one announced page title.
 * Only a title that still names
 * something after sanitising reports;
 * blank, whitespace-only,
 * control-only and absent titles are
 * IGNORED. Neither kind of media,
 * and not the paused state either,
 * changes that; those parameters
 * stand so the rule is stated, and
 * tested, over exactly the inputs a
 * future re-decision would have to
 * revisit.
 */
fun mediaTitle(
    rawTitle: String?,
    objectMedia: Boolean,
    paused: Boolean,
): MediaTitle {
    if (mediaTitleText(rawTitle).isEmpty()) {
        return MediaTitle.IGNORED
    }
    if (objectMedia || paused) {
        return MediaTitle.REPORTED
    }
    return MediaTitle.REPORTED
}

/**
 * The status line for a reported page
 * title: the sanitised title only,
 * re-sanitised here so no caller can
 * put raw page content on the line;
 * parcel media names itself, as the
 * other media lines do. IGNORED has
 * no line: it is never shown, so it
 * formats as the empty string rather
 * than a line that could mislead —
 * and a REPORTED decision handed a
 * blank title formats empty too.
 */
fun mediaTitleStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    rawTitle: String?,
    decision: MediaTitle,
): String {
    val text = mediaTitleText(rawTitle)
    return when (decision) {
        MediaTitle.IGNORED -> ""
        MediaTitle.REPORTED ->
            if (text.isEmpty()) {
                ""
            } else if (objectMedia) {
                "FACE $faceIndex TITLE $text"
            } else {
                "PARCEL TITLE $text"
            }
    }
}

/**
 * What a media page's loading progress
 * gets (M6 step 439 — docs/M6-MEDIA-
 * PROGRESS.md). No onProgressChanged
 * stood on the standing
 * WebChromeClient, so a media page's
 * loading progress took the platform
 * default: silently dropped, and the
 * wearer watching a slow face had no
 * word on whether it was loading at
 * all. Progress is now reported, but
 * bucketed: the platform may fire for
 * every percent, and a status line
 * repainted a hundred times per load
 * would spam out every refusal the
 * wearer still needs. Only crossing
 * into a new bucket reports (see
 * [mediaProgressBucket]); repeats
 * inside a bucket stay silent, while a
 * fresh navigation dropping back to a
 * lower bucket reports again, because
 * that drop is itself the news. Only
 * the numeric progress is read — no
 * URL, title or page content. The
 * decoder is NOT stopped either way:
 * progress is information, not a
 * refusal, and transport death stays
 * with onReceivedError.
 */
enum class MediaProgress {
    /** A bucket not last reported; reported. */
    REPORTED,

    /** Same bucket as last, or invalid; never shown. */
    IGNORED,
}

/** The loading-progress buckets the status line names. */
val MEDIA_PROGRESS_BUCKETS =
    listOf(0, 25, 50, 75, 100)

/**
 * The bucket one platform progress
 * value stands in: the highest
 * threshold at or below it, with 100
 * reached only at 100 itself. A value
 * outside 0..100 has no bucket — the
 * platform's contract is a percent,
 * and anything else is not progress
 * this shell will name.
 */
fun mediaProgressBucket(progress: Int): Int? {
    if (progress < 0 || progress > 100) {
        return null
    }
    return MEDIA_PROGRESS_BUCKETS.last {
        it <= progress
    }
}

/**
 * Classify one loading-progress
 * report against the bucket last
 * reported for the decoder
 * ([lastReportedBucket], null when
 * none has reported yet). REPORTED
 * exactly when the progress stands in
 * a bucket different from the last —
 * so the first report of a load, each
 * bucket crossing upward, and a drop
 * back to a lower bucket on a fresh
 * navigation all report, while repeats
 * inside a bucket and invalid values
 * stay silent. Neither kind of media,
 * and not the paused state either,
 * changes that; those parameters
 * stand so the rule is stated, and
 * tested, over exactly the inputs a
 * future re-decision would have to
 * revisit.
 */
fun mediaProgress(
    progress: Int,
    lastReportedBucket: Int?,
    objectMedia: Boolean,
    paused: Boolean,
): MediaProgress {
    val bucket = mediaProgressBucket(progress)
        ?: return MediaProgress.IGNORED
    if (objectMedia || paused) {
        // Stated, changing nothing: the
        // bucket rule below decides.
    }
    return if (bucket != lastReportedBucket) {
        MediaProgress.REPORTED
    } else {
        MediaProgress.IGNORED
    }
}

/**
 * The status line for reported loading
 * progress: the bucket floor, never a
 * percent the load has not reached
 * (30 stands as LOADING 25%, 100 only
 * at 100); parcel media names itself,
 * as the other media lines do.
 * IGNORED has no line: it is never
 * shown, so it formats as the empty
 * string rather than a line that
 * could mislead — and a REPORTED
 * decision handed an invalid progress
 * formats empty too.
 */
fun mediaProgressStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    progress: Int,
    decision: MediaProgress,
): String {
    val bucket = mediaProgressBucket(progress)
    return when (decision) {
        MediaProgress.IGNORED -> ""
        MediaProgress.REPORTED ->
            if (bucket == null) {
                ""
            } else if (objectMedia) {
                "FACE $faceIndex LOADING $bucket%"
            } else {
                "PARCEL LOADING $bucket%"
            }
    }
}

/**
 * What a media page's icon gets (M6
 * step 440 — docs/M6-MEDIA-ICON.md).
 * No onReceivedIcon stood on the
 * standing WebChromeClient, so a media
 * page's icon took the platform
 * default: silently dropped. There is
 * no favicon surface in VR to show it
 * on, and the bitmap is page content
 * this shell will not retain, display
 * or log — so only its dimensions are
 * read, and only the first icon a
 * decoder announces reports them;
 * repeats (a page may re-announce on
 * every navigation) stay silent. An
 * absent or degenerate icon (either
 * dimension not positive) is IGNORED.
 * The decoder is NOT stopped either
 * way: an icon is information, not a
 * refusal, and transport death stays
 * with onReceivedError.
 */
enum class MediaIcon {
    /** First usable icon; dimensions reported. */
    REPORTED,

    /** Repeat, absent or degenerate; never shown. */
    IGNORED,
}

/**
 * Classify one announced page icon by
 * its dimensions against whether this
 * decoder has already reported one
 * ([alreadyReported]). REPORTED exactly
 * for the first icon with both
 * dimensions positive. Neither kind of
 * media, and not the paused state
 * either, changes that; those
 * parameters stand so the rule is
 * stated, and tested, over exactly the
 * inputs a future re-decision would
 * have to revisit.
 */
fun mediaIcon(
    width: Int,
    height: Int,
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaIcon {
    if (width <= 0 || height <= 0 ||
        alreadyReported
    ) {
        return MediaIcon.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing: the
        // first-icon rule above decides.
    }
    return MediaIcon.REPORTED
}

/**
 * The status line for a reported page
 * icon: its dimensions only, never the
 * bitmap; parcel media names itself,
 * as the other media lines do. IGNORED
 * has no line: it is never shown, so
 * it formats as the empty string
 * rather than a line that could
 * mislead — and a REPORTED decision
 * handed degenerate dimensions
 * formats empty too.
 */
fun mediaIconStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    width: Int,
    height: Int,
    decision: MediaIcon,
): String {
    return when (decision) {
        MediaIcon.IGNORED -> ""
        MediaIcon.REPORTED ->
            if (width <= 0 || height <= 0) {
                ""
            } else if (objectMedia) {
                "FACE $faceIndex ICON ${width}x$height"
            } else {
                "PARCEL ICON ${width}x$height"
            }
    }
}

/**
 * What a media page's touch-icon URL
 * announcement gets (M6 step 441 —
 * docs/M6-MEDIA-TOUCH-ICON.md). No
 * onReceivedTouchIconUrl stood on the
 * standing WebChromeClient, so the
 * announcement took the platform
 * default: silently dropped. There is
 * no favicon surface in VR, and the
 * URL is page content this shell will
 * not retain, display, log or fetch —
 * so only that a non-blank URL was
 * announced, and whether the platform
 * calls it precomposed, are read, and
 * only the first announcement a
 * decoder makes reports; repeats stay
 * silent. An absent or blank URL is
 * IGNORED. The decoder is NOT stopped
 * either way: a touch icon is
 * information, not a refusal, and
 * transport death stays with
 * onReceivedError.
 */
enum class MediaTouchIconUrl {
    /** First announced touch icon; reported. */
    REPORTED,

    /** Repeat, absent or blank; never shown. */
    IGNORED,
}

/**
 * Classify one announced touch-icon
 * URL by whether a non-blank URL was
 * announced ([hasUrl] — the URL text
 * itself never enters the model)
 * against whether this decoder has
 * already reported one
 * ([alreadyReported]). REPORTED
 * exactly for the first non-blank
 * announcement. Neither kind of
 * media, and not the paused state
 * either, changes that; those
 * parameters stand so the rule is
 * stated, and tested, over exactly
 * the inputs a future re-decision
 * would have to revisit.
 */
fun mediaTouchIconUrl(
    hasUrl: Boolean,
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaTouchIconUrl {
    if (!hasUrl || alreadyReported) {
        return MediaTouchIconUrl.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing: the
        // first-announcement rule above
        // decides.
    }
    return MediaTouchIconUrl.REPORTED
}

/**
 * The status line for a reported
 * touch-icon announcement: that one
 * was announced, and whether it is
 * precomposed, never the URL itself;
 * parcel media names itself, as the
 * other media lines do. IGNORED has
 * no line: it is never shown, so it
 * formats as the empty string rather
 * than a line that could mislead.
 */
fun mediaTouchIconUrlStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    precomposed: Boolean,
    decision: MediaTouchIconUrl,
): String {
    return when (decision) {
        MediaTouchIconUrl.IGNORED -> ""
        MediaTouchIconUrl.REPORTED -> {
            val suffix =
                if (precomposed) " PRECOMPOSED" else ""
            if (objectMedia) {
                "FACE $faceIndex TOUCH ICON$suffix"
            } else {
                "PARCEL TOUCH ICON$suffix"
            }
        }
    }
}


/**
 * What a media page's focus request
 * gets (M6 step 442 —
 * docs/M6-MEDIA-FOCUS-REQUEST.md). No
 * onRequestFocus stood on the standing
 * WebChromeClient, so a page asking
 * for focus (autofocus, a script call)
 * took the platform default: silently
 * dropped. Focus is NOT granted here:
 * the VR face has no focus surface to
 * hand over, and granting it is a
 * deliberate future decision, not a
 * default. Only the first request a
 * decoder makes reports; repeats stay
 * silent. The decoder is NOT stopped
 * either way: asking for focus is
 * information, not a refusal, and
 * transport death stays with
 * onReceivedError.
 */
enum class MediaFocusRequest {
    /** First focus request; reported. */
    REPORTED,

    /** Repeat request; never shown. */
    IGNORED,
}

/**
 * Classify one page focus request
 * against whether this decoder has
 * already reported one
 * ([alreadyReported]). REPORTED
 * exactly for the first request.
 * Neither kind of media, and not the
 * paused state either, changes that;
 * those parameters stand so the rule
 * is stated, and tested, over exactly
 * the inputs a future re-decision
 * would have to revisit.
 */
fun mediaFocusRequest(
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaFocusRequest {
    if (alreadyReported) {
        return MediaFocusRequest.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing: the
        // first-request rule above
        // decides.
    }
    return MediaFocusRequest.REPORTED
}

/**
 * The status line for a reported
 * focus request: that the page asked,
 * never that focus was granted (it
 * was not); parcel media names
 * itself, as the other media lines
 * do. IGNORED has no line: it is
 * never shown, so it formats as the
 * empty string rather than a line
 * that could mislead.
 */
fun mediaFocusRequestStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaFocusRequest,
): String {
    return when (decision) {
        MediaFocusRequest.IGNORED -> ""
        MediaFocusRequest.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex FOCUS REQUESTED"
            } else {
                "PARCEL FOCUS REQUESTED"
            }
        }
    }
}

/**
 * What a media page's first visible
 * commit gets (M6 step 443 —
 * docs/M6-MEDIA-PAGE-VISIBLE.md). No
 * onPageCommitVisible stood on the
 * standing WebViewClient, so the
 * platform's word that a navigation's
 * content first became visible took
 * the default: silently dropped, and
 * the wearer had progress and finish
 * but never the moment anything was
 * actually on the face. Only the
 * first commit a decoder makes
 * reports; repeats stay silent. That
 * is deliberate, not a throttle: the
 * platform fires once per navigation,
 * but the line carries no
 * per-navigation content — the page
 * address argument is never read,
 * retained or logged — so a repeat
 * would restate the identical line
 * over whatever stands there, the
 * same reason steps 440-442 report
 * first-per-decoder while the title
 * (step 438, content-bearing)
 * reports every retitle. A replaced
 * decoder is a new page and reports
 * afresh. The decoder is NOT stopped
 * either way: becoming visible is
 * information, not a refusal, and
 * transport death stays with
 * onReceivedError.
 */
enum class MediaPageCommitVisible {
    /** First visible commit; reported. */
    REPORTED,

    /** Repeat commit; never shown. */
    IGNORED,
}

/**
 * Classify one first-visible commit
 * against whether this decoder has
 * already reported one
 * ([alreadyReported]). REPORTED
 * exactly for the first commit.
 * Neither kind of media, and not the
 * paused state either, changes that;
 * those parameters stand so the rule
 * is stated, and tested, over exactly
 * the inputs a future re-decision
 * would have to revisit.
 */
fun mediaPageCommitVisible(
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaPageCommitVisible {
    if (alreadyReported) {
        return MediaPageCommitVisible.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing: the
        // first-commit rule above
        // decides.
    }
    return MediaPageCommitVisible.REPORTED
}

/**
 * The status line for a reported
 * first-visible commit: that the page
 * is on the face, nothing about where
 * it came from; parcel media names
 * itself, as the other media lines
 * do. IGNORED has no line: it is
 * never shown, so it formats as the
 * empty string rather than a line
 * that could mislead.
 */
fun mediaPageCommitVisibleStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaPageCommitVisible,
): String {
    return when (decision) {
        MediaPageCommitVisible.IGNORED -> ""
        MediaPageCommitVisible.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex PAGE VISIBLE"
            } else {
                "PARCEL PAGE VISIBLE"
            }
        }
    }
}

/**
 * What a media page's scale change
 * gets (M6 step 444 —
 * docs/M6-MEDIA-SCALE.md). No
 * onScaleChanged stood on the standing
 * WebViewClient, so the platform's
 * word that a page's scale moved
 * (pinch zoom, a viewport change, the
 * page rescaling itself) took the
 * default: silently dropped, and the
 * wearer had no word on the scale the
 * face actually stood at. Only the
 * numeric new scale is read — no
 * address or page content, and the
 * old scale is not read either: the
 * last percent this shell reported is
 * the honest comparison, not a value
 * the platform hands back. A change
 * reports only when its rounded
 * percent differs from the percent
 * last reported for the decoder (see
 * [mediaScalePercent]), so sub-percent
 * jitter and repeats stay silent while
 * the first valid scale and every
 * whole-percent move report. The
 * decoder is NOT stopped either way:
 * a scale change is information, not
 * a refusal, and transport death stays
 * with onReceivedError.
 */
enum class MediaScaleChange {
    /** A new rounded percent; reported. */
    REPORTED,

    /** Same percent as last, or invalid; never shown. */
    IGNORED,
}

/**
 * The rounded percent one platform
 * scale value stands at: 1.0 is 100,
 * 1.5 is 150. A scale that is not a
 * positive finite number, one so
 * small it rounds under one percent,
 * or one past a hundredfold has no
 * percent — the platform's contract
 * is a zoom factor, and anything else
 * is not a scale this shell will
 * name.
 */
fun mediaScalePercent(newScale: Float): Int? {
    if (!(newScale > 0f) || newScale > 100f) {
        return null
    }
    val percent = (newScale * 100f + 0.5f).toInt()
    return if (percent >= 1) percent else null
}

/**
 * Classify one scale change against
 * the percent last reported for the
 * decoder ([lastReportedPercent], null
 * when none has reported yet).
 * REPORTED exactly when the rounded
 * percent differs from the last — so
 * the first valid scale and each
 * whole-percent move report, while
 * repeats, sub-percent jitter and
 * invalid values stay silent. Neither
 * kind of media, and not the paused
 * state either, changes that; those
 * parameters stand so the rule is
 * stated, and tested, over exactly
 * the inputs a future re-decision
 * would have to revisit.
 */
fun mediaScaleChange(
    newScale: Float,
    lastReportedPercent: Int?,
    objectMedia: Boolean,
    paused: Boolean,
): MediaScaleChange {
    val percent = mediaScalePercent(newScale)
        ?: return MediaScaleChange.IGNORED
    if (objectMedia || paused) {
        // Stated, changing nothing: the
        // percent rule below decides.
    }
    return if (percent != lastReportedPercent) {
        MediaScaleChange.REPORTED
    } else {
        MediaScaleChange.IGNORED
    }
}

/**
 * The status line for a reported scale
 * change: the rounded percent the
 * page now stands at; parcel media
 * names itself, as the other media
 * lines do. IGNORED has no line: it
 * is never shown, so it formats as
 * the empty string rather than a line
 * that could mislead — and a REPORTED
 * decision handed an invalid scale
 * formats empty too.
 */
fun mediaScaleChangeStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    newScale: Float,
    decision: MediaScaleChange,
): String {
    val percent = mediaScalePercent(newScale)
    return when (decision) {
        MediaScaleChange.IGNORED -> ""
        MediaScaleChange.REPORTED ->
            if (percent == null) {
                ""
            } else if (objectMedia) {
                "FACE $faceIndex SCALE $percent%"
            } else {
                "PARCEL SCALE $percent%"
            }
    }
}

/**
 * What a media page's resource-load
 * announcement gets (M6 step 445 —
 * docs/M6-MEDIA-RESOURCE-LOAD.md). No
 * onLoadResource stood on the standing
 * WebViewClient, so the platform's
 * word that a page is loading a
 * subresource took the default:
 * silently dropped, and the wearer
 * had progress and finish but no word
 * that the page had begun pulling its
 * pieces in. The platform fires once
 * per subresource, so only the first
 * non-blank announcement a decoder
 * makes reports; repeats stay silent.
 * That is deliberate, not a throttle:
 * the line carries no per-resource
 * content — only the announcement's
 * non-blankness enters the model, and
 * the address text is never retained,
 * shown, logged or fetched — so a
 * repeat would flood the status line
 * with identical content-free lines
 * over whatever stands there, the
 * same reason steps 440-443 report
 * first-per-decoder. A replaced
 * decoder is a new page and reports
 * afresh. The decoder is NOT stopped
 * either way: loading a resource is
 * information, not a refusal, and
 * transport death stays with
 * onReceivedError.
 */
enum class MediaResourceLoad {
    /** First non-blank announcement; reported. */
    REPORTED,

    /** Blank, or a repeat; never shown. */
    IGNORED,
}

/**
 * Classify one resource-load
 * announcement against whether this
 * decoder has already reported one
 * ([alreadyReported]) and whether the
 * announcement named anything at all
 * ([resourcePresent] — the address's
 * non-blankness only; its text never
 * enters the model). REPORTED exactly
 * for the first non-blank
 * announcement. Neither kind of
 * media, and not the paused state
 * either, changes that; those
 * parameters stand so the rule is
 * stated, and tested, over exactly
 * the inputs a future re-decision
 * would have to revisit.
 */
fun mediaResourceLoad(
    resourcePresent: Boolean,
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaResourceLoad {
    if (!resourcePresent || alreadyReported) {
        return MediaResourceLoad.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing: the
        // first-announcement rule above
        // decides.
    }
    return MediaResourceLoad.REPORTED
}

/**
 * The status line for a reported
 * resource-load announcement: that
 * the page is loading a resource,
 * never which one; parcel media
 * names itself, as the other media
 * lines do. IGNORED has no line: it
 * is never shown, so it formats as
 * the empty string rather than a line
 * that could mislead.
 */
fun mediaResourceLoadStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaResourceLoad,
): String {
    return when (decision) {
        MediaResourceLoad.IGNORED -> ""
        MediaResourceLoad.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex LOADING RESOURCE"
            } else {
                "PARCEL LOADING RESOURCE"
            }
        }
    }
}

/**
 * What a media page's unhandled key
 * gets (M6 step 446 —
 * docs/M6-MEDIA-UNHANDLED-KEY.md). No
 * onUnhandledKeyEvent stood on the
 * standing WebViewClient, so the
 * platform's word that a key sent to
 * the page went unhandled by it took
 * the default: silently dropped, and
 * the wearer typing at a face that
 * ignored the key had no word back.
 * The platform may fire once per key
 * press, so only the first one a
 * decoder reports is shown; repeats
 * stay silent. That is deliberate,
 * not a throttle: the line carries
 * no per-key content — only the
 * event's presence enters the model,
 * and which key it was is never read,
 * retained, shown or logged — so a
 * repeat would restate the identical
 * content-free line over whatever
 * stands there, the same reason
 * steps 440-443 and 445 report
 * first-per-decoder. A replaced
 * decoder is a new page and reports
 * afresh. The decoder is NOT stopped
 * either way: an unhandled key is
 * information, not a refusal, and
 * transport death stays with
 * onReceivedError.
 */
enum class MediaUnhandledKey {
    /** First present event; reported. */
    REPORTED,

    /** Absent, or a repeat; never shown. */
    IGNORED,
}

/**
 * Classify one unhandled-key event
 * against whether this decoder has
 * already reported one
 * ([alreadyReported]) and whether an
 * event stood there at all
 * ([eventPresent] — its presence
 * only; which key it was never
 * enters the model). REPORTED
 * exactly for the first present
 * event. Neither kind of media, and
 * not the paused state either,
 * changes that; those parameters
 * stand so the rule is stated, and
 * tested, over exactly the inputs a
 * future re-decision would have to
 * revisit.
 */
fun mediaUnhandledKey(
    eventPresent: Boolean,
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaUnhandledKey {
    if (!eventPresent || alreadyReported) {
        return MediaUnhandledKey.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing: the
        // first-event rule above
        // decides.
    }
    return MediaUnhandledKey.REPORTED
}

/**
 * The status line for a reported
 * unhandled key: that the page left
 * a key unhandled, never which one;
 * parcel media names itself, as the
 * other media lines do. IGNORED has
 * no line: it is never shown, so it
 * formats as the empty string rather
 * than a line that could mislead.
 */
fun mediaUnhandledKeyStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaUnhandledKey,
): String {
    return when (decision) {
        MediaUnhandledKey.IGNORED -> ""
        MediaUnhandledKey.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex KEY UNHANDLED"
            } else {
                "PARCEL KEY UNHANDLED"
            }
        }
    }
}

/**
 * What a media page's canceled
 * permission request gets (M6 step
 * 447 — docs/M6-MEDIA-PERMISSION-
 * CANCELED.md). No
 * onPermissionRequestCanceled stood
 * on the standing WebChromeClient,
 * so the platform's word that a
 * permission request was canceled
 * (for example by a navigation)
 * took the default: silently
 * dropped, and the wearer had no
 * word back. Step 426 already
 * refuses each ask at once and
 * reports it by coarse kind; this
 * is the separate platform word
 * that a request was canceled, and
 * it changes no refusal. The
 * platform may fire once per
 * canceled request, so only the
 * first one a decoder reports is
 * shown; repeats stay silent. That
 * is deliberate, not a throttle:
 * the line carries no per-request
 * content — only the request's
 * presence enters the model, and
 * its origin and resources are
 * never read, retained, shown or
 * logged — so a repeat would
 * restate the identical
 * content-free line over whatever
 * stands there, the same reason
 * steps 440-443, 445 and 446 report
 * first-per-decoder. A replaced
 * decoder is a new page and reports
 * afresh. The decoder is NOT
 * stopped either way: a canceled
 * request is information, not a
 * refusal, and transport death
 * stays with onReceivedError.
 */
enum class MediaPermissionCanceled {
    /** First present request; reported. */
    REPORTED,

    /** Absent, or a repeat; never shown. */
    IGNORED,
}

/**
 * Classify one canceled-permission
 * event against whether this
 * decoder has already reported one
 * ([alreadyReported]) and whether a
 * request stood there at all
 * ([requestPresent] — its presence
 * only; its origin and resources
 * never enter the model). REPORTED
 * exactly for the first present
 * request. Neither kind of media,
 * and not the paused state either,
 * changes that; those parameters
 * stand so the rule is stated, and
 * tested, over exactly the inputs a
 * future re-decision would have to
 * revisit.
 */
fun mediaPermissionCanceled(
    requestPresent: Boolean,
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaPermissionCanceled {
    if (!requestPresent || alreadyReported) {
        return MediaPermissionCanceled.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing: the
        // first-request rule above
        // decides.
    }
    return MediaPermissionCanceled.REPORTED
}

/**
 * The status line for a reported
 * canceled permission request: that
 * a request was canceled, never
 * which one or what it asked for;
 * parcel media names itself, as the
 * other media lines do. IGNORED has
 * no line: it is never shown, so it
 * formats as the empty string
 * rather than a line that could
 * mislead.
 */
fun mediaPermissionCanceledStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaPermissionCanceled,
): String {
    return when (decision) {
        MediaPermissionCanceled.IGNORED -> ""
        MediaPermissionCanceled.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex PERMISSION CANCELED"
            } else {
                "PARCEL PERMISSION CANCELED"
            }
        }
    }
}

/**
 * What a media page's offered key
 * gets (M6 step 448 —
 * docs/M6-MEDIA-KEY-OVERRIDE.md). No
 * shouldOverrideKeyEvent stood on
 * the standing WebViewClient, so
 * the platform's offer of a key to
 * the host before the page took the
 * default answer silently: not
 * handled here, the page gets it.
 * This step keeps that answer
 * exactly — the override reports
 * and returns false, so what the
 * page receives does not change —
 * and only gives the wearer word
 * back. The platform may fire once
 * per key press, so only the first
 * present event a decoder reports
 * is shown; repeats stay silent.
 * That is deliberate, not a
 * throttle: the line carries no
 * per-key content — only the
 * event's presence enters the
 * model, and which key it was is
 * never read, retained, shown or
 * logged — so a repeat would
 * restate the identical
 * content-free line over whatever
 * stands there, the same reason
 * steps 440-443 and 445-447 report
 * first-per-decoder. A replaced
 * decoder is a new page and reports
 * afresh. The decoder is NOT
 * stopped either way: an offered
 * key is information, not a
 * refusal, and transport death
 * stays with onReceivedError.
 */
enum class MediaKeyOverride {
    /** First present event; reported. */
    REPORTED,

    /** Absent, or a repeat; never shown. */
    IGNORED,
}

/**
 * Classify one offered-key event
 * against whether this decoder has
 * already reported one
 * ([alreadyReported]) and whether
 * an event stood there at all
 * ([eventPresent] — its presence
 * only; which key it was never
 * enters the model). REPORTED
 * exactly for the first present
 * event. Neither kind of media,
 * and not the paused state either,
 * changes that; those parameters
 * stand so the rule is stated, and
 * tested, over exactly the inputs a
 * future re-decision would have to
 * revisit.
 */
fun mediaKeyOverride(
    eventPresent: Boolean,
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaKeyOverride {
    if (!eventPresent || alreadyReported) {
        return MediaKeyOverride.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing: the
        // first-event rule above
        // decides.
    }
    return MediaKeyOverride.REPORTED
}

/**
 * The status line for a reported
 * offered key: that the key went
 * to the page, never which key it
 * was; parcel media names itself,
 * as the other media lines do.
 * IGNORED has no line: it is never
 * shown, so it formats as the
 * empty string rather than a line
 * that could mislead.
 */
fun mediaKeyOverrideStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaKeyOverride,
): String {
    return when (decision) {
        MediaKeyOverride.IGNORED -> ""
        MediaKeyOverride.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex KEY TO PAGE"
            } else {
                "PARCEL KEY TO PAGE"
            }
        }
    }
}

/**
 * What a media page's exceeded
 * storage quota gets (M6 step 449 —
 * docs/M6-MEDIA-QUOTA-EXCEEDED.md).
 * No onExceededDatabaseQuota stood
 * on the standing WebChromeClient,
 * so the platform's word that a
 * page's database quota was
 * exceeded took the default
 * silently: nothing answered, no
 * new quota granted. This step
 * keeps that answer exactly — the
 * override reports and never calls
 * the quota updater, so storage
 * does not change — and only gives
 * the wearer word back. Granting
 * more storage would be a separate
 * deliberate step. The platform may
 * fire once per exceeded request,
 * so only the first present
 * updater a decoder reports is
 * shown; repeats stay silent. That
 * is deliberate, not a throttle:
 * the line carries no per-request
 * content — only the updater's
 * presence enters the model, and
 * the site, database and sizes are
 * never read, retained, shown or
 * logged — so a repeat would
 * restate the identical
 * content-free line over whatever
 * stands there, the same reason
 * steps 440-443 and 445-448 report
 * first-per-decoder. A replaced
 * decoder is a new page and reports
 * afresh. The decoder is NOT
 * stopped either way: an exceeded
 * quota is information, not a
 * refusal, and transport death
 * stays with onReceivedError.
 */
enum class MediaQuotaExceeded {
    /** First present updater; reported. */
    REPORTED,

    /** Absent, or a repeat; never shown. */
    IGNORED,
}

/**
 * Classify one exceeded-quota event
 * against whether this decoder has
 * already reported one
 * ([alreadyReported]) and whether
 * an updater stood there at all
 * ([updaterPresent] — its presence
 * only; the site, database and
 * sizes never enter the model).
 * REPORTED exactly for the first
 * present updater. Neither kind of
 * media, and not the paused state
 * either, changes that; those
 * parameters stand so the rule is
 * stated, and tested, over exactly
 * the inputs a future re-decision
 * would have to revisit.
 */
fun mediaQuotaExceeded(
    updaterPresent: Boolean,
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaQuotaExceeded {
    if (!updaterPresent || alreadyReported) {
        return MediaQuotaExceeded.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing: the
        // first-event rule above
        // decides.
    }
    return MediaQuotaExceeded.REPORTED
}

/**
 * The status line for a reported
 * exceeded quota: that the quota
 * was exceeded, never whose or by
 * how much; parcel media names
 * itself, as the other media lines
 * do. IGNORED has no line: it is
 * never shown, so it formats as
 * the empty string rather than a
 * line that could mislead.
 */
fun mediaQuotaExceededStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaQuotaExceeded,
): String {
    return when (decision) {
        MediaQuotaExceeded.IGNORED -> ""
        MediaQuotaExceeded.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex QUOTA EXCEEDED"
            } else {
                "PARCEL QUOTA EXCEEDED"
            }
        }
    }
}

/**
 * What a media page's request for
 * a default video poster gets
 * (M6 step 450 — docs/M6-MEDIA-
 * VIDEO-POSTER.md). No
 * getDefaultVideoPoster stood on
 * the standing WebChromeClient,
 * so when a page's video had no
 * poster of its own the platform
 * asked for a default one and
 * took the default answer
 * silently: none supplied, and
 * the wearer had no word back.
 * This step keeps that answer
 * exactly — the override reports
 * and returns null, supplying no
 * poster, so what the page shows
 * does not change — and only
 * gives the wearer word back.
 * Supplying a poster would be a
 * separate deliberate step. The
 * platform may ask once per
 * video element, so only the
 * first ask a decoder makes is
 * shown; repeats stay silent.
 * That is deliberate, not a
 * throttle: the line carries no
 * per-video content — the getter
 * takes no argument, so nothing
 * about the video ever enters
 * the model — and a repeat would
 * restate the identical
 * content-free line over whatever
 * stands there, the same reason
 * steps 440-443 and 445-449
 * report first-per-decoder. A
 * replaced decoder is a new page
 * and reports afresh. The
 * decoder is NOT stopped either
 * way: a missing poster is
 * information, not a refusal,
 * and transport death stays with
 * onReceivedError.
 */
enum class MediaVideoPoster {
    /** First ask; reported. */
    REPORTED,

    /** A repeat; never shown. */
    IGNORED,
}

/**
 * Classify one default-poster
 * ask against whether this
 * decoder has already reported
 * one ([alreadyReported]). The
 * getter takes no argument, so
 * there is no absent case: every
 * ask is an ask, and REPORTED
 * exactly for the first. Neither
 * kind of media, and not the
 * paused state either, changes
 * that; those parameters stand
 * so the rule is stated, and
 * tested, over exactly the
 * inputs a future re-decision
 * would have to revisit.
 */
fun mediaVideoPoster(
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaVideoPoster {
    if (alreadyReported) {
        return MediaVideoPoster.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing:
        // the first-ask rule above
        // decides.
    }
    return MediaVideoPoster.REPORTED
}

/**
 * The status line for a reported
 * default-poster ask: that no
 * poster stands, never which
 * video asked; parcel media
 * names itself, as the other
 * media lines do. IGNORED has no
 * line: it is never shown, so
 * it formats as the empty string
 * rather than a line that could
 * mislead.
 */
fun mediaVideoPosterStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaVideoPoster,
): String {
    return when (decision) {
        MediaVideoPoster.IGNORED -> ""
        MediaVideoPoster.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex NO POSTER"
            } else {
                "PARCEL NO POSTER"
            }
        }
    }
}

/**
 * What a media page's request for
 * a video loading progress view
 * gets (M6 step 451 — docs/M6-
 * MEDIA-VIDEO-PROGRESS.md). No
 * getVideoLoadingProgressView
 * stood on the standing
 * WebChromeClient, so when a
 * page's video was loading the
 * platform asked for a progress
 * view to show meanwhile and
 * took the default answer
 * silently: none supplied, and
 * the wearer had no word back.
 * This step keeps that answer
 * exactly — the override reports
 * and returns null, supplying no
 * view, so what the page shows
 * does not change — and only
 * gives the wearer word back.
 * Supplying a view would be a
 * separate deliberate step. The
 * platform may ask once per
 * video element, so only the
 * first ask a decoder makes is
 * shown; repeats stay silent.
 * That is deliberate, not a
 * throttle: the line carries no
 * per-video content — the getter
 * takes no argument, so nothing
 * about the video ever enters
 * the model — and a repeat would
 * restate the identical
 * content-free line over whatever
 * stands there, the same reason
 * steps 440-443 and 445-450
 * report first-per-decoder. A
 * replaced decoder is a new page
 * and reports afresh. The
 * decoder is NOT stopped either
 * way: no progress view is
 * information, not a refusal,
 * and transport death stays with
 * onReceivedError.
 */
enum class MediaVideoProgress {
    /** First ask; reported. */
    REPORTED,

    /** A repeat; never shown. */
    IGNORED,
}

/**
 * Classify one progress-view ask
 * against whether this decoder
 * has already reported one
 * ([alreadyReported]). The
 * getter takes no argument, so
 * there is no absent case: every
 * ask is an ask, and REPORTED
 * exactly for the first. Neither
 * kind of media, and not the
 * paused state either, changes
 * that; those parameters stand
 * so the rule is stated, and
 * tested, over exactly the
 * inputs a future re-decision
 * would have to revisit.
 */
fun mediaVideoProgress(
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaVideoProgress {
    if (alreadyReported) {
        return MediaVideoProgress.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing:
        // the first-ask rule above
        // decides.
    }
    return MediaVideoProgress.REPORTED
}

/**
 * The status line for a reported
 * progress-view ask: that no
 * progress view stands, never
 * which video asked; parcel
 * media names itself, as the
 * other media lines do. IGNORED
 * has no line: it is never
 * shown, so it formats as the
 * empty string rather than a
 * line that could mislead.
 */
fun mediaVideoProgressStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaVideoProgress,
): String {
    return when (decision) {
        MediaVideoProgress.IGNORED -> ""
        MediaVideoProgress.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex NO PROGRESS VIEW"
            } else {
                "PARCEL NO PROGRESS VIEW"
            }
        }
    }
}

/**
 * What a media page's request for
 * the visited history gets (M6
 * step 452 — docs/M6-MEDIA-
 * VISITED-HISTORY.md). No
 * getVisitedHistory stood on the
 * standing WebChromeClient, so
 * when the platform asked which
 * links count as visited it took
 * the default answer silently:
 * the callback was never invoked
 * with any history, and the
 * wearer had no word back. This
 * step keeps that answer exactly
 * — the override reports and
 * does not invoke the callback,
 * supplying no history, so what
 * the page shows does not change
 * — and only gives the wearer
 * word back. Supplying history
 * would be a separate deliberate
 * decision: it would mean
 * reading, retaining or handing
 * over visited URLs, none of
 * which this step does. The
 * platform may ask more than
 * once, so only the first ask a
 * decoder makes is shown;
 * repeats stay silent. That is
 * deliberate, not a throttle:
 * the line carries no per-link
 * content — only the callback's
 * presence ever enters the model
 * — and a repeat would restate
 * the identical content-free
 * line over whatever stands
 * there, the same reason steps
 * 440-443 and 445-451 report
 * first-per-decoder. A replaced
 * decoder is a new page and
 * reports afresh. The decoder is
 * NOT stopped either way: an
 * unanswered history ask is
 * information, not a refusal,
 * and transport death stays with
 * onReceivedError.
 */
enum class MediaVisitedHistory {
    /** First ask; reported. */
    REPORTED,

    /** Absent/repeat; never shown. */
    IGNORED,
}

/**
 * Classify one visited-history
 * ask against whether a callback
 * stands to answer
 * ([callbackPresent]) and
 * whether this decoder has
 * already reported one
 * ([alreadyReported]). An absent
 * callback is IGNORED and does
 * not spend the first report,
 * mirroring step 449's absent
 * quota updater: with nobody to
 * answer there is no ask to
 * report, and a later real ask
 * still reports. Neither kind of
 * media, and not the paused
 * state either, changes that;
 * those parameters stand so the
 * rule is stated, and tested,
 * over exactly the inputs a
 * future re-decision would have
 * to revisit.
 */
fun mediaVisitedHistory(
    callbackPresent: Boolean,
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaVisitedHistory {
    if (!callbackPresent || alreadyReported) {
        return MediaVisitedHistory.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing:
        // the first-ask rule above
        // decides.
    }
    return MediaVisitedHistory.REPORTED
}

/**
 * The status line for a reported
 * visited-history ask: that the
 * history was asked for, never
 * any of it; parcel media names
 * itself, as the other media
 * lines do. IGNORED has no line:
 * it is never shown, so it
 * formats as the empty string
 * rather than a line that could
 * mislead.
 */
fun mediaVisitedHistoryStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaVisitedHistory,
): String {
    return when (decision) {
        MediaVisitedHistory.IGNORED -> ""
        MediaVisitedHistory.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex HISTORY ASKED"
            } else {
                "PARCEL HISTORY ASKED"
            }
        }
    }
}

/**
 * What a media page's script
 * timeout gets (M6 step 453 —
 * docs/M6-MEDIA-JS-TIMEOUT.md).
 * No onJsTimeout stood on the
 * standing WebChromeClient, so
 * when a page's script ran past
 * the platform's limit the
 * platform took its default
 * answer silently: false, the
 * script is interrupted, and
 * the wearer had no word back.
 * This step keeps that answer
 * exactly — the override
 * reports and returns false,
 * deciding nothing new, so
 * what the page does does not
 * change — and only gives the
 * wearer word back. Letting a
 * timed-out script continue
 * (returning true) would be a
 * separate deliberate decision,
 * none of which this step
 * takes. The platform may ask
 * more than once, so only the
 * first timeout a decoder
 * reports is shown; repeats
 * stay silent, the same reason
 * steps 440-443 and 445-452
 * report first-per-decoder:
 * the line carries no script
 * content — the callback takes
 * no argument at all — and a
 * repeat would restate the
 * identical content-free line
 * over whatever stands there.
 * A replaced decoder is a new
 * page and reports afresh. The
 * decoder is NOT stopped
 * either way: a script timeout
 * is information, not a
 * refusal, and transport death
 * stays with onReceivedError.
 */
enum class MediaJsTimeout {
    /** First timeout; reported. */
    REPORTED,

    /** Repeat; never shown. */
    IGNORED,
}

/**
 * Classify one script timeout
 * against whether this decoder
 * has already reported one
 * ([alreadyReported]). The
 * callback carries no argument,
 * so there is no absent case:
 * the first timeout reports,
 * repeats are IGNORED. Neither
 * kind of media, and not the
 * paused state either, changes
 * that; those parameters stand
 * so the rule is stated, and
 * tested, over exactly the
 * inputs a future re-decision
 * would have to revisit.
 */
fun mediaJsTimeout(
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaJsTimeout {
    if (alreadyReported) {
        return MediaJsTimeout.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing:
        // the first-report rule
        // above decides.
    }
    return MediaJsTimeout.REPORTED
}

/**
 * The status line for a
 * reported script timeout:
 * that it timed out, never
 * any of the script; parcel
 * media names itself, as the
 * other media lines do.
 * IGNORED has no line: it is
 * never shown, so it formats
 * as the empty string rather
 * than a line that could
 * mislead.
 */
fun mediaJsTimeoutStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaJsTimeout,
): String {
    return when (decision) {
        MediaJsTimeout.IGNORED -> ""
        MediaJsTimeout.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex SCRIPT TIMED OUT"
            } else {
                "PARCEL SCRIPT TIMED OUT"
            }
        }
    }
}

/**
 * What a media page's load request
 * gets (M6 step 454 —
 * docs/M6-MEDIA-INTERCEPT-REQUEST.md).
 * No shouldInterceptRequest stood on
 * the standing WebViewClient, so when
 * the platform offered each load for
 * interception it took its default
 * answer silently: null, the load
 * proceeds exactly as the platform
 * would have loaded it, and the
 * wearer had no word back. This step
 * keeps that answer exactly — the
 * override reports and returns null,
 * deciding nothing new, so what the
 * page loads does not change — and
 * only gives the wearer word back.
 * Supplying a response of our own,
 * which is what interception means,
 * would be a separate deliberate
 * decision, none of which this step
 * takes. The platform asks for every
 * load a page makes, so only the
 * first request a decoder reports is
 * shown; repeats stay silent, the
 * same reason steps 440-453 report
 * first-per-decoder: the line carries
 * nothing about the request — only
 * its presence is read, never its
 * URL, method or headers — and a
 * repeat would restate the identical
 * content-free line over whatever
 * stands there, at load cadence. A
 * replaced decoder is a new page and
 * reports afresh. The decoder is NOT
 * stopped either way: a load offered
 * for interception is information,
 * not a refusal, and transport death
 * stays with onReceivedError.
 */
enum class MediaInterceptRequest {
    /** First present request; reported. */
    REPORTED,

    /** Absent or repeat; never shown. */
    IGNORED,
}

/**
 * Classify one load request against
 * whether a request is present
 * ([requestPresent]) and whether
 * this decoder has already reported
 * one ([alreadyReported]). An absent
 * request is IGNORED and does not
 * spend the first report, mirroring
 * steps 449 and 452: nobody asked
 * for an answer, so there is no ask
 * to report. Neither kind of media,
 * and not the paused state either,
 * changes that; those parameters
 * stand so the rule is stated, and
 * tested, over exactly the inputs a
 * future re-decision would have to
 * revisit.
 */
fun mediaInterceptRequest(
    requestPresent: Boolean,
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaInterceptRequest {
    if (!requestPresent || alreadyReported) {
        return MediaInterceptRequest.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing:
        // the first-report rule
        // above decides.
    }
    return MediaInterceptRequest.REPORTED
}

/**
 * The status line for a reported
 * load request: that it was not
 * intercepted, never anything about
 * the request itself; parcel media
 * names itself, as the other media
 * lines do. IGNORED has no line: it
 * is never shown, so it formats as
 * the empty string rather than a
 * line that could mislead.
 */
fun mediaInterceptRequestStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaInterceptRequest,
): String {
    return when (decision) {
        MediaInterceptRequest.IGNORED -> ""
        MediaInterceptRequest.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex LOAD NOT INTERCEPTED"
            } else {
                "PARCEL LOAD NOT INTERCEPTED"
            }
        }
    }
}

/**
 * What a media page's renderer going
 * unresponsive gets (M6 step 455 —
 * docs/M6-MEDIA-RENDER-UNRESPONSIVE.md).
 * No WebViewRenderProcessClient stood
 * on the standing page, so when the
 * platform found its renderer
 * unresponsive — a long blocking task
 * such as script — the word went
 * nowhere and the wearer had no word
 * back. The platform takes no action
 * of its own on that call; an app may
 * choose to end the renderer, which
 * would be a separate deliberate
 * decision, none of which this step
 * takes. This step only reports: the
 * renderer is not ended, not read,
 * and the decoder is NOT stopped, so
 * the page stands exactly as before,
 * free to become responsive again.
 * The platform repeats the call at
 * intervals while the renderer stays
 * unresponsive, so only the first a
 * decoder reports is shown; repeats
 * stay silent, the steps 440-454
 * reasoning: the line carries nothing
 * about the renderer, and a repeat
 * would restate the identical
 * content-free line over whatever
 * stands there. A replaced decoder is
 * a new page and reports afresh. The
 * responsive call that may follow is
 * not reported either: recovery
 * needs no word back, and reporting
 * it would spend the status line on
 * a page merely standing as it did.
 */
enum class MediaRenderUnresponsive {
    /** First unresponsive; reported. */
    REPORTED,

    /** Repeat; never shown. */
    IGNORED,
}

/**
 * Classify one unresponsive call
 * against whether this decoder has
 * already reported one
 * ([alreadyReported]). There is no
 * absent case: the renderer argument
 * may be absent in single-process
 * mode, but it is never read, so its
 * presence changes nothing and does
 * not enter the model. Neither kind
 * of media, and not the paused state
 * either, changes that; those
 * parameters stand so the rule is
 * stated, and tested, over exactly
 * the inputs a future re-decision
 * would have to revisit.
 */
fun mediaRenderUnresponsive(
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaRenderUnresponsive {
    if (alreadyReported) {
        return MediaRenderUnresponsive.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing:
        // the first-report rule
        // above decides.
    }
    return MediaRenderUnresponsive.REPORTED
}

/**
 * The status line for a reported
 * unresponsive renderer: that it is
 * unresponsive, never anything about
 * the renderer itself; parcel media
 * names itself, as the other media
 * lines do. IGNORED has no line: it
 * is never shown, so it formats as
 * the empty string rather than a
 * line that could mislead.
 */
fun mediaRenderUnresponsiveStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaRenderUnresponsive,
): String {
    return when (decision) {
        MediaRenderUnresponsive.IGNORED -> ""
        MediaRenderUnresponsive.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex RENDERER UNRESPONSIVE"
            } else {
                "PARCEL RENDERER UNRESPONSIVE"
            }
        }
    }
}

/**
 * What a VIDEO decoder's player info
 * or warning gets (M6 step 456 —
 * docs/M6-MEDIA-PLAYER-INFO.md). The
 * WebViewClient/WebChromeClient
 * defaults are closed (steps
 * 448-455), and the VIDEO decoder's
 * MediaPlayer stood with prepared,
 * error, seek-complete and completion
 * listeners but no info listener, so
 * when the platform had an info or a
 * warning about the media or its
 * playback — buffering, a lagging
 * video track, metadata — the word
 * was discarded and the wearer had
 * no word back. The platform's own
 * terms are exact: returning false,
 * or having no info listener at all,
 * discards the info. This step only
 * reports and still returns false,
 * so the info is discarded exactly
 * as before and nothing is decided
 * new; the decoder is NOT stopped,
 * and playback stands as it did.
 * The platform may repeat the call
 * for one decoder, so only the
 * first a decoder reports is shown;
 * repeats stay silent, the steps
 * 440-455 reasoning: the line
 * carries nothing about the info,
 * and a repeat would restate the
 * identical content-free line over
 * whatever stands there. A replaced
 * decoder is a new player and
 * reports afresh.
 */
enum class MediaPlayerInfo {
    /** First player info; reported. */
    REPORTED,

    /** Repeat; never shown. */
    IGNORED,
}

/**
 * Classify one player info call
 * against whether this decoder has
 * already reported one
 * ([alreadyReported]). There is no
 * absent case: the info and extra
 * codes are always present but are
 * never read, so they do not enter
 * the model. Neither kind of media,
 * and not the paused state either,
 * changes that; those parameters
 * stand so the rule is stated, and
 * tested, over exactly the inputs a
 * future re-decision would have to
 * revisit.
 */
fun mediaPlayerInfo(
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaPlayerInfo {
    if (alreadyReported) {
        return MediaPlayerInfo.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing:
        // the first-report rule
        // above decides.
    }
    return MediaPlayerInfo.REPORTED
}

/**
 * The status line for a reported
 * player info: that the player had
 * word, never anything about the
 * info itself; parcel media names
 * itself, as the other media lines
 * do. IGNORED has no line: it is
 * never shown, so it formats as
 * the empty string rather than a
 * line that could mislead.
 */
fun mediaPlayerInfoStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaPlayerInfo,
): String {
    return when (decision) {
        MediaPlayerInfo.IGNORED -> ""
        MediaPlayerInfo.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex PLAYER INFO"
            } else {
                "PARCEL PLAYER INFO"
            }
        }
    }
}

/**
 * What a VIDEO decoder's buffering
 * update gets (M6 step 457 —
 * docs/M6-MEDIA-BUFFERING.md). Step
 * 456 reported the player's info
 * calls and left this listener as a
 * separate content-bearing decision:
 * unlike an info code, the call
 * carries a measurement, the buffered
 * percent. Taken honestly, the
 * measurement itself is not read,
 * stored or shown — a percent on a
 * status line would be noise at this
 * call's cadence and content this
 * shell has never carried (steps
 * 448-456 never read codes, URLs or
 * titles). Only the fact that the
 * player is buffering is reported,
 * once per decoder; repeats, which
 * the platform sends as the percent
 * climbs, stay silent rather than
 * restating the identical
 * content-free line over whatever
 * stands there. Nothing is decided:
 * playback is not paused, seeked or
 * stopped, and stands as it did. A
 * replaced decoder is a new player
 * and reports afresh.
 */
enum class MediaBuffering {
    /** First buffering update; reported. */
    REPORTED,

    /** Repeat; never shown. */
    IGNORED,
}

/**
 * Classify one buffering update
 * against whether this decoder has
 * already reported one
 * ([alreadyReported]). There is no
 * absent case: the percent is always
 * present but is never read, so it
 * does not enter the model. Neither
 * kind of media, and not the paused
 * state either, changes that; those
 * parameters stand so the rule is
 * stated, and tested, over exactly
 * the inputs a future re-decision
 * would have to revisit.
 */
fun mediaBuffering(
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaBuffering {
    if (alreadyReported) {
        return MediaBuffering.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing:
        // the first-report rule
        // above decides.
    }
    return MediaBuffering.REPORTED
}

/**
 * The status line for a reported
 * buffering update: that the player
 * is buffering, never the percent
 * itself; parcel media names
 * itself, as the other media lines
 * do. IGNORED has no line: it is
 * never shown, so it formats as
 * the empty string rather than a
 * line that could mislead.
 */
fun mediaBufferingStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaBuffering,
): String {
    return when (decision) {
        MediaBuffering.IGNORED -> ""
        MediaBuffering.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex BUFFERING"
            } else {
                "PARCEL BUFFERING"
            }
        }
    }
}

/**
 * What a VIDEO decoder's video-size
 * change gets (M6 step 458 —
 * docs/M6-MEDIA-VIDEO-SIZE.md). Steps
 * 456/457 reported the player's info
 * calls and buffering updates and left
 * this listener as a separate
 * content-bearing decision: like the
 * buffered percent, the call carries
 * measurements, the video width and
 * height. Taken honestly, the
 * measurements themselves are not
 * read, stored or shown — dimensions
 * on a status line would be content
 * this shell has never carried (steps
 * 448-457 never read codes, percents,
 * URLs or titles), and the face
 * already shows the picture at its
 * own size. Only the fact that the
 * player reported a video size is
 * reported, once per decoder; repeats,
 * which the platform may send as the
 * size settles or changes, stay silent
 * rather than restating the identical
 * content-free line over whatever
 * stands there. Nothing is decided:
 * playback is not paused, seeked,
 * resized or stopped, and stands as
 * it did. A replaced decoder is a new
 * player and reports afresh.
 */
enum class MediaVideoSize {
    /** First video size; reported. */
    REPORTED,

    /** Repeat; never shown. */
    IGNORED,
}

/**
 * Classify one video-size change
 * against whether this decoder has
 * already reported one
 * ([alreadyReported]). There is no
 * absent case: the width and height
 * are always present but are never
 * read, so they do not enter the
 * model. Neither kind of media, and
 * not the paused state either,
 * changes that; those parameters
 * stand so the rule is stated, and
 * tested, over exactly the inputs a
 * future re-decision would have to
 * revisit.
 */
fun mediaVideoSize(
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaVideoSize {
    if (alreadyReported) {
        return MediaVideoSize.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing:
        // the first-report rule
        // above decides.
    }
    return MediaVideoSize.REPORTED
}

/**
 * The status line for a reported
 * video size: that the player
 * reported one, never the dimensions
 * themselves; parcel media names
 * itself, as the other media lines
 * do. IGNORED has no line: it is
 * never shown, so it formats as
 * the empty string rather than a
 * line that could mislead.
 */
fun mediaVideoSizeStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaVideoSize,
): String {
    return when (decision) {
        MediaVideoSize.IGNORED -> ""
        MediaVideoSize.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex VIDEO SIZE"
            } else {
                "PARCEL VIDEO SIZE"
            }
        }
    }
}

/**
 * What a VIDEO decoder's timed text
 * gets (M6 step 459 —
 * docs/M6-MEDIA-TIMED-TEXT.md). Step
 * 458 reported the player's video
 * size and left this listener as a
 * separate content-bearing decision:
 * like the dimensions, the call
 * carries content, the timed text
 * itself. Taken honestly, the text
 * itself is not read, stored or
 * shown — caption text on a status
 * line would be content this shell
 * has never carried (steps 448-458
 * never read codes, percents, URLs,
 * titles or dimensions), and showing
 * captions properly would be its own
 * deliberate surface. Only the fact
 * that the player reported timed
 * text is reported, once per
 * decoder; repeats, which the
 * platform may send as captions
 * advance, stay silent rather than
 * restating the identical
 * content-free line over whatever
 * stands there. Nothing is decided:
 * playback is not paused, seeked
 * or stopped, no track is selected
 * or deselected, and stands as
 * it did. A replaced decoder is a new
 * player and reports afresh.
 */
enum class MediaTimedText {
    /** First timed text; reported. */
    REPORTED,

    /** Repeat; never shown. */
    IGNORED,
}

/**
 * Classify one timed-text call
 * against whether this decoder has
 * already reported one
 * ([alreadyReported]). There is no
 * absent case: the timed text is
 * always delivered but is never
 * read, so it does not enter the
 * model. Neither kind of media, and
 * not the paused state either,
 * changes that; those parameters
 * stand so the rule is stated, and
 * tested, over exactly the inputs a
 * future re-decision would have to
 * revisit.
 */
fun mediaTimedText(
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaTimedText {
    if (alreadyReported) {
        return MediaTimedText.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing:
        // the first-report rule
        // above decides.
    }
    return MediaTimedText.REPORTED
}

/**
 * The status line for reported
 * timed text: that the player
 * reported some, never the text
 * itself; parcel media names
 * itself, as the other media lines
 * do. IGNORED has no line: it is
 * never shown, so it formats as
 * the empty string rather than a
 * line that could mislead.
 */
fun mediaTimedTextStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaTimedText,
): String {
    return when (decision) {
        MediaTimedText.IGNORED -> ""
        MediaTimedText.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex TIMED TEXT"
            } else {
                "PARCEL TIMED TEXT"
            }
        }
    }
}

/**
 * What a VIDEO decoder's timed
 * metadata gets (M6 step 460 —
 * docs/M6-MEDIA-TIMED-METADATA.md).
 * Step 459 reported the player's
 * timed text and left this listener
 * as a separate content-bearing
 * decision: like the text, the call
 * carries content, the timed
 * metadata itself. Taken honestly,
 * the metadata itself is not read,
 * stored or shown — metadata bytes
 * on a status line would be content
 * this shell has never carried
 * (steps 448-459 never read codes,
 * percents, URLs, titles, dimensions
 * or text), and showing metadata
 * properly would be its own
 * deliberate surface. Only the fact
 * that the player reported timed
 * metadata is reported, once per
 * decoder; repeats, which the
 * platform may send as metadata
 * advances, stay silent rather than
 * restating the identical
 * content-free line over whatever
 * stands there. Nothing is decided:
 * playback is not paused, seeked
 * or stopped, no track is selected
 * or deselected, and stands as
 * it did. A replaced decoder is a new
 * player and reports afresh.
 */
enum class MediaTimedMetadata {
    /** First timed metadata; reported. */
    REPORTED,

    /** Repeat; never shown. */
    IGNORED,
}

/**
 * Classify one timed-metadata call
 * against whether this decoder has
 * already reported one
 * ([alreadyReported]). There is no
 * absent case: the timed metadata is
 * always delivered but is never
 * read, so it does not enter the
 * model. Neither kind of media, and
 * not the paused state either,
 * changes that; those parameters
 * stand so the rule is stated, and
 * tested, over exactly the inputs a
 * future re-decision would have to
 * revisit.
 */
fun mediaTimedMetadata(
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaTimedMetadata {
    if (alreadyReported) {
        return MediaTimedMetadata.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing:
        // the first-report rule
        // above decides.
    }
    return MediaTimedMetadata.REPORTED
}

/**
 * The status line for reported
 * timed metadata: that the player
 * reported some, never the metadata
 * itself; parcel media names
 * itself, as the other media lines
 * do. IGNORED has no line: it is
 * never shown, so it formats as
 * the empty string rather than a
 * line that could mislead.
 */
fun mediaTimedMetadataStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaTimedMetadata,
): String {
    return when (decision) {
        MediaTimedMetadata.IGNORED -> ""
        MediaTimedMetadata.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex TIMED METADATA"
            } else {
                "PARCEL TIMED METADATA"
            }
        }
    }
}

/**
 * What a VIDEO decoder's ended
 * playback gets (M6 step 465 —
 * docs/M6-MEDIA-ENDED.md).
 * Steps 448-464 reported the player's
 * other listeners; survey found the
 * completion listener standing empty:
 * a non-looping stream that reached
 * its end kept its last frame
 * standing with no word back, so an
 * ended face read exactly like a
 * stalled or frozen one. The call
 * carries nothing but the player
 * itself, which is never read,
 * stored or shown. Only the fact
 * that playback ended is reported,
 * once per decoder; a repeat (seek
 * back and play to the end again)
 * stays silent rather than restating
 * the identical content-free line.
 * Nothing is decided: the last frame
 * stands, playback is not restarted,
 * seeked or stopped, and the decoder
 * is not released. A replaced
 * decoder is a new player and reports
 * afresh. A looping player never
 * completes, so it never reports.
 */
enum class MediaEnded {
    /** First completion; reported. */
    REPORTED,

    /** Repeat; never shown. */
    IGNORED,
}

/**
 * Classify one completion call
 * against whether this decoder has
 * already reported one
 * ([alreadyReported]). There is no
 * absent case: the call carries no
 * content to read, so nothing else
 * enters the model. Neither kind of
 * media, and not the paused state
 * either, changes that; those
 * parameters stand so the rule is
 * stated, and tested, over exactly
 * the inputs a future re-decision
 * would have to revisit.
 */
fun mediaEnded(
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaEnded {
    if (alreadyReported) {
        return MediaEnded.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing:
        // the first-report rule
        // above decides.
    }
    return MediaEnded.REPORTED
}

/**
 * The status line for reported ended
 * playback: that it ended, never
 * anything about the stream; parcel
 * media names itself, as the other
 * media lines do. IGNORED has no
 * line: it is never shown, so it
 * formats as the empty string rather
 * than a line that could mislead.
 */
fun mediaEndedStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaEnded,
): String {
    return when (decision) {
        MediaEnded.IGNORED -> ""
        MediaEnded.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex ENDED"
            } else {
                "PARCEL ENDED"
            }
        }
    }
}

/**
 * What a VIDEO decoder's DRM info
 * gets (M6 step 464 —
 * docs/M6-MEDIA-DRM-INFO.md).
 * Steps 448-463 reported the player's
 * other listeners; survey found the
 * DRM-info listener still absent:
 * when the platform told the player
 * the stream carried DRM info, the
 * word went nowhere. The call carries
 * the info itself; taken honestly, it
 * is not read, stored or shown —
 * which schemes it names is content
 * this shell has never carried, and
 * acting on it (preparing DRM, key
 * requests, provisioning) would be a
 * behaviour this shell has never
 * started and its own deliberate
 * surface. Only the fact that the
 * player reported DRM info is
 * reported, once per decoder; repeats
 * stay silent rather than restating
 * the identical content-free line.
 * Nothing is decided: no DRM
 * preparation is started, playback is
 * not paused, seeked or stopped and
 * stands as it did. A replaced
 * decoder is a new player and reports
 * afresh.
 */
enum class MediaDrmInfo {
    /** First DRM info; reported. */
    REPORTED,

    /** Repeat; never shown. */
    IGNORED,
}

/**
 * Classify one DRM-info call against
 * whether this decoder has already
 * reported one ([alreadyReported]).
 * There is no absent case: the info
 * is always delivered but is never
 * read, so it does not enter the
 * model. Neither kind of media, and
 * not the paused state either,
 * changes that; those parameters
 * stand so the rule is stated, and
 * tested, over exactly the inputs a
 * future re-decision would have to
 * revisit.
 */
fun mediaDrmInfo(
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaDrmInfo {
    if (alreadyReported) {
        return MediaDrmInfo.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing:
        // the first-report rule
        // above decides.
    }
    return MediaDrmInfo.REPORTED
}

/**
 * The status line for reported DRM
 * info: that the player reported it,
 * never the info itself; parcel media
 * names itself, as the other media
 * lines do. IGNORED has no line: it
 * is never shown, so it formats as
 * the empty string rather than a line
 * that could mislead.
 */
fun mediaDrmInfoStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaDrmInfo,
): String {
    return when (decision) {
        MediaDrmInfo.IGNORED -> ""
        MediaDrmInfo.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex DRM INFO"
            } else {
                "PARCEL DRM INFO"
            }
        }
    }
}

/**
 * What a VIDEO decoder's routing
 * change gets (M6 step 463 —
 * docs/M6-MEDIA-ROUTING-CHANGE.md).
 * Steps 448-462 reported the player's
 * other listeners; survey found the
 * routing listener still absent: when
 * the platform told the player its
 * audio output route had changed, the
 * word went nowhere. The call carries
 * the router; taken honestly, it is
 * not read, stored or shown — which
 * device audio goes to is an
 * audio-output surface this shell has
 * never carried, and acting on the
 * change (choosing a preferred device,
 * rerouting) would be its own
 * deliberate surface. Only the fact
 * that the player reported a routing
 * change is reported, once per
 * decoder; repeats stay silent rather
 * than restating the identical
 * content-free line. Nothing is
 * decided: playback is not paused,
 * seeked or stopped and stands as it
 * did. A replaced decoder is a new
 * player and reports afresh.
 */
enum class MediaRoutingChange {
    /** First routing change; reported. */
    REPORTED,

    /** Repeat; never shown. */
    IGNORED,
}

/**
 * Classify one routing-change call
 * against whether this decoder has
 * already reported one
 * ([alreadyReported]). There is no
 * absent case: the router is always
 * delivered but is never read, so it
 * does not enter the model. Neither
 * kind of media, and not the paused
 * state either, changes that; those
 * parameters stand so the rule is
 * stated, and tested, over exactly the
 * inputs a future re-decision would
 * have to revisit.
 */
fun mediaRoutingChange(
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaRoutingChange {
    if (alreadyReported) {
        return MediaRoutingChange.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing:
        // the first-report rule
        // above decides.
    }
    return MediaRoutingChange.REPORTED
}

/**
 * The status line for a reported
 * routing change: that the player
 * reported one, never the route
 * itself; parcel media names itself,
 * as the other media lines do.
 * IGNORED has no line: it is never
 * shown, so it formats as the empty
 * string rather than a line that
 * could mislead.
 */
fun mediaRoutingChangeStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaRoutingChange,
): String {
    return when (decision) {
        MediaRoutingChange.IGNORED -> ""
        MediaRoutingChange.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex ROUTING CHANGE"
            } else {
                "PARCEL ROUTING CHANGE"
            }
        }
    }
}

/**
 * What a VIDEO decoder's media-time
 * discontinuity gets (M6 step 462 —
 * docs/M6-MEDIA-TIME-DISCONTINUITY.md).
 * Steps 448-461 reported the player's
 * other listeners; survey found this
 * one still absent: when the platform
 * told the player its media clock had
 * jumped, the word went nowhere. The
 * call carries a timestamp; taken
 * honestly, it is not read, stored or
 * shown — clock values on a status
 * line would be content this shell has
 * never carried, and acting on the
 * jump (seeking, resyncing) would be
 * its own deliberate surface. Only the
 * fact that the player reported a
 * discontinuity is reported, once per
 * decoder; repeats stay silent rather
 * than restating the identical
 * content-free line. Nothing is
 * decided: playback is not paused,
 * seeked or stopped and stands as it
 * did. A replaced decoder is a new
 * player and reports afresh.
 */
enum class MediaTimeDiscontinuity {
    /** First discontinuity; reported. */
    REPORTED,

    /** Repeat; never shown. */
    IGNORED,
}

/**
 * Classify one discontinuity call
 * against whether this decoder has
 * already reported one
 * ([alreadyReported]). There is no
 * absent case: the timestamp is always
 * delivered but is never read, so it
 * does not enter the model. Neither
 * kind of media, and not the paused
 * state either, changes that; those
 * parameters stand so the rule is
 * stated, and tested, over exactly the
 * inputs a future re-decision would
 * have to revisit.
 */
fun mediaTimeDiscontinuity(
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaTimeDiscontinuity {
    if (alreadyReported) {
        return MediaTimeDiscontinuity.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing:
        // the first-report rule
        // above decides.
    }
    return MediaTimeDiscontinuity.REPORTED
}

/**
 * The status line for a reported
 * discontinuity: that the player
 * reported one, never the timestamp
 * itself; parcel media names itself,
 * as the other media lines do.
 * IGNORED has no line: it is never
 * shown, so it formats as the empty
 * string rather than a line that
 * could mislead.
 */
fun mediaTimeDiscontinuityStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaTimeDiscontinuity,
): String {
    return when (decision) {
        MediaTimeDiscontinuity.IGNORED -> ""
        MediaTimeDiscontinuity.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex TIME DISCONTINUITY"
            } else {
                "PARCEL TIME DISCONTINUITY"
            }
        }
    }
}

/**
 * What a VIDEO decoder's subtitle
 * data gets (M6 step 461 —
 * docs/M6-MEDIA-SUBTITLE-DATA.md).
 * Step 460 reported the player's
 * timed metadata and left this
 * listener as the remaining
 * MediaPlayer surface: like the
 * metadata, the call carries
 * content, the subtitle data
 * itself. Taken honestly, the data
 * itself is not read, stored or
 * shown — subtitle bytes on a
 * status line would be content this
 * shell has never carried (steps
 * 448-460 never read codes,
 * percents, URLs, titles, dimensions,
 * text or metadata), and showing
 * subtitles properly would be its
 * own deliberate surface. Only the
 * fact that the player reported
 * subtitle data is reported, once
 * per decoder; repeats, which the
 * platform may send as subtitles
 * advance, stay silent rather than
 * restating the identical
 * content-free line over whatever
 * stands there. Nothing is decided:
 * playback is not paused, seeked
 * or stopped, no track is selected
 * or deselected, and stands as
 * it did. A replaced decoder is a new
 * player and reports afresh.
 */
enum class MediaSubtitleData {
    /** First subtitle data; reported. */
    REPORTED,

    /** Repeat; never shown. */
    IGNORED,
}

/**
 * Classify one subtitle-data call
 * against whether this decoder has
 * already reported one
 * ([alreadyReported]). There is no
 * absent case: the subtitle data is
 * always delivered but is never
 * read, so it does not enter the
 * model. Neither kind of media, and
 * not the paused state either,
 * changes that; those parameters
 * stand so the rule is stated, and
 * tested, over exactly the inputs a
 * future re-decision would have to
 * revisit.
 */
fun mediaSubtitleData(
    alreadyReported: Boolean,
    objectMedia: Boolean,
    paused: Boolean,
): MediaSubtitleData {
    if (alreadyReported) {
        return MediaSubtitleData.IGNORED
    }
    if (objectMedia || paused) {
        // Stated, changing nothing:
        // the first-report rule
        // above decides.
    }
    return MediaSubtitleData.REPORTED
}

/**
 * The status line for reported
 * subtitle data: that the player
 * reported some, never the data
 * itself; parcel media names
 * itself, as the other media lines
 * do. IGNORED has no line: it is
 * never shown, so it formats as
 * the empty string rather than a
 * line that could mislead.
 */
fun mediaSubtitleDataStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    decision: MediaSubtitleData,
): String {
    return when (decision) {
        MediaSubtitleData.IGNORED -> ""
        MediaSubtitleData.REPORTED -> {
            if (objectMedia) {
                "FACE $faceIndex SUBTITLE DATA"
            } else {
                "PARCEL SUBTITLE DATA"
            }
        }
    }
}

/**
 * Which way one history move goes (M6
 * step 422 — docs/M6-MEDIA-HISTORY.md).
 */
enum class MediaHistoryDirection { BACK, FORWARD }

/**
 * One WEB decoder's platform-reported
 * back/forward history (M6 step 422):
 * the URL the decoder stands on, the
 * platform's own can-go words, and the
 * neighbouring entries' URLs read from
 * its back-forward list BEFORE any
 * move is ordered — `goBack` itself
 * moves the page, so the gate must
 * classify the target first or not at
 * all. A can-go word whose target the
 * list did not name stands with a null
 * target and refuses honestly
 * ([MediaHistoryMove.UNKNOWN_TARGET]);
 * nothing here is invented — a decoder
 * replaced on an accepted navigation
 * (step 418) starts a fresh list, and
 * its history is that list's alone.
 * URLs are user content: never logged,
 * never on a status line.
 */
data class MediaDecoderHistory(
    val url: String,
    val canGoBack: Boolean,
    val canGoForward: Boolean,
    /** The previous entry's URL, null when the list names none. */
    val backUrl: String?,
    /** The next entry's URL, null when the list names none. */
    val forwardUrl: String?,
) {
    // The history addresses never ride a toString
    // (M6 step 514).
    override fun toString(): String =
        "MediaDecoderHistory(url=<redacted>, " +
            "canGoBack=$canGoBack, " +
            "canGoForward=$canGoForward, " +
            "backUrl=" +
            "${if (backUrl == null) null else "<redacted>"}, " +
            "forwardUrl=" +
            "${if (forwardUrl == null) null else "<redacted>"})"

    /** Whether the platform says [direction] can move at all. */
    fun canGo(direction: MediaHistoryDirection): Boolean =
        when (direction) {
            MediaHistoryDirection.BACK -> canGoBack
            MediaHistoryDirection.FORWARD -> canGoForward
        }

    /** The entry [direction] would land on, if the list names it. */
    fun target(direction: MediaHistoryDirection): String? =
        when (direction) {
            MediaHistoryDirection.BACK -> backUrl
            MediaHistoryDirection.FORWARD -> forwardUrl
        }
}

/**
 * Sanitize one platform history report
 * (M6 step 422): a blank standing URL
 * refuses whole; blank targets read as
 * unnamed, never as empty documents.
 */
fun mediaDecoderHistory(
    url: String,
    canGoBack: Boolean,
    canGoForward: Boolean,
    backUrl: String?,
    forwardUrl: String?,
): MediaDecoderHistory? {
    val standing = url.trim()
    if (standing.isEmpty()) return null
    return MediaDecoderHistory(
        standing, canGoBack, canGoForward,
        backUrl?.trim()?.ifEmpty { null },
        forwardUrl?.trim()?.ifEmpty { null },
    )
}

/** What one history move is owed (M6 step 422). */
enum class MediaHistoryMove {
    /**
     * The platform may `goBack` /
     * `goForward` itself: the standing
     * document (exact/fragment — the sim
     * already holds the URL), or parcel
     * media to an http/https document
     * (no entry to gate, no POST — its
     * navigation stays local, step 418's
     * reading).
     */
    GO_IN_PLACE,

    /**
     * Object media to a different
     * http/https document: the page must
     * NOT move here — the target reports
     * to the session gate (whitelist /
     * `perms_interact` / bounce /
     * ObjectMediaNavigate POST, step
     * 406) exactly as a clicked link,
     * and only its decision moves the
     * impl. An accepted move replaces
     * the decoder (step 418), so the
     * rest of the list — the forward
     * stack above all — does not
     * survive it; recorded, not faked
     * as preserved.
     */
    REPORT_TO_SESSION,

    /** The platform reports no entry that way (or no history stands). */
    NO_HISTORY,

    /** The platform says it can go, but its list names no target to gate. */
    UNKNOWN_TARGET,

    /**
     * Blocked whole, page unmoved: a
     * non-http/https target document, or
     * a different document while paused
     * (the frozen page must not move —
     * steps 418/421's rule; a fragment
     * move of the standing document
     * still goes, as step 418 lets it
     * load).
     */
    BLOCKED,
}

/** One history move's answer: the move owed and its target. */
data class MediaHistoryDecision(
    /** Null when no face stands to move (MEDIA GONE). */
    val move: MediaHistoryMove?,
    /** The gated target URL, null when none was named. */
    val targetUrl: String? = null,
    /** The session outcome, set only for [MediaHistoryMove.REPORT_TO_SESSION]. */
    val outcome: MediaNavigateOutcome? = null,
) {
    // The target address never rides a toString
    // (M6 step 514).
    override fun toString(): String =
        "MediaHistoryDecision(move=$move, " +
            "targetUrl=" +
            "${if (targetUrl == null) null else "<redacted>"}, " +
            "outcome=$outcome)"
}

/**
 * Classify one history [direction] move
 * of a WEB decoder standing on
 * [standingUrl] against its reported
 * [history] — before the platform is
 * told anything, so a refused move
 * leaves the page exactly where it
 * stands. Object media rides
 * [mediaPageNavigation] unchanged;
 * parcel media loads http/https in
 * place and blocks the rest, the
 * new-window rule (step 421).
 */
fun mediaHistoryMove(
    standingUrl: String,
    history: MediaDecoderHistory?,
    direction: MediaHistoryDirection,
    objectMedia: Boolean,
    paused: Boolean,
): MediaHistoryMove {
    if (history == null || history.url != standingUrl.trim()) {
        return MediaHistoryMove.NO_HISTORY
    }
    if (!history.canGo(direction)) {
        return MediaHistoryMove.NO_HISTORY
    }
    val target = history.target(direction)
        ?: return MediaHistoryMove.UNKNOWN_TARGET
    if (objectMedia) {
        return when (mediaPageNavigation(
            standingUrl, target,
            isMainFrame = true,
            objectMedia = true,
            paused = paused,
        )) {
            MediaPageNavigation.LET_PAGE_LOAD ->
                MediaHistoryMove.GO_IN_PLACE
            MediaPageNavigation.REPORT_TO_SESSION ->
                MediaHistoryMove.REPORT_TO_SESSION
            MediaPageNavigation.BLOCK ->
                MediaHistoryMove.BLOCKED
        }
    }
    // Parcel: the standing document goes
    // even paused (fragment), a different
    // http/https document goes unpaused,
    // anything else blocks — step 421's
    // in-place rule.
    if (mediaPageNavigation(
            standingUrl, target,
            isMainFrame = true,
            objectMedia = true,
            paused = false,
        ) == MediaPageNavigation.LET_PAGE_LOAD
    ) {
        return MediaHistoryMove.GO_IN_PLACE
    }
    val scheme = target.substringBefore(':').lowercase()
    if (scheme != "http" && scheme != "https") {
        return MediaHistoryMove.BLOCKED
    }
    if (paused) return MediaHistoryMove.BLOCKED
    return MediaHistoryMove.GO_IN_PLACE
}

/**
 * The status line for one history move
 * (M6 step 422): GOING BACK / GOING
 * FWD names the move ordered, never a
 * landing claimed before the page
 * reports it; NO HISTORY, HISTORY
 * UNKNOWN and HISTORY BLOCKED refuse
 * honestly; a reported move reads
 * through [mediaPageNavigationStatusLine]
 * (NAVIGATING / NAV BLOCKED / NAV
 * FAILED) instead. The target URL
 * never rides the line; parcel media
 * names itself.
 */
fun mediaHistoryStatusLine(
    faceIndex: Int,
    objectMedia: Boolean,
    direction: MediaHistoryDirection,
    move: MediaHistoryMove?,
): String {
    val word = when (move) {
        MediaHistoryMove.GO_IN_PLACE ->
            if (direction == MediaHistoryDirection.BACK) {
                "GOING BACK"
            } else {
                "GOING FWD"
            }
        MediaHistoryMove.REPORT_TO_SESSION -> "NAVIGATING"
        MediaHistoryMove.NO_HISTORY -> "NO HISTORY"
        MediaHistoryMove.UNKNOWN_TARGET -> "HISTORY UNKNOWN"
        MediaHistoryMove.BLOCKED -> "HISTORY BLOCKED"
        null -> "MEDIA GONE"
    }
    return if (objectMedia) {
        "FACE $faceIndex $word"
    } else {
        "PARCEL $word"
    }
}


/**
 * What a HEAD probe found on a link
 * candidate's Content-Disposition
 * (M6 step 423 — docs/M6-MEDIA-LINK-
 * PROBE.md). Step 420 refused downloads
 * the WebView itself offered, but a
 * plain object-media link to a download
 * never reached that listener: step
 * 418's intercept stopped it as a
 * navigation first, the gate accepted
 * it, and the impl sat LOADING on a
 * type the plugin probe could not
 * resolve. The candidate is now HEAD-
 * probed (step 405's prober, extended)
 * before it reports to the session.
 */
enum class MediaHeadDisposition {
    /** The target answers `Content-Disposition: attachment` — a download, not a page. */
    ATTACHMENT,

    /** Inline, or no disposition header at all: an ordinary document candidate. */
    INLINE_OR_ABSENT,

    /**
     * The probe could not answer (HEAD
     * refused, non-2xx, cross-protocol
     * redirect the platform will not
     * follow, network failure, timeout).
     * Recorded choice: a failed probe
     * must not break normal links, so
     * the candidate reports exactly as
     * it did before this step — the
     * whitelist/perms gate, the plugin
     * probe and step 420's listener
     * remain the backstops.
     */
    PROBE_FAILED,
}

/**
 * Whether one Content-Disposition
 * header value names an attachment.
 * Only the disposition token before
 * the first `;` counts, case-folded —
 * parameters (a file name above all)
 * are user content and are never
 * read, shown or logged. A blank or
 * absent header is not an attachment.
 */
fun mediaDispositionIsAttachment(
    headerValue: String?,
): Boolean =
    headerValue
        ?.substringBefore(';')
        ?.trim()
        ?.equals("attachment", ignoreCase = true)
        ?: false

/** What one probed link candidate is owed (M6 step 423). */
enum class MediaProbedNavigation {
    /**
     * Refuse as a download through step
     * 420's refusal and status line: the
     * load never proceeds, the standing
     * page and impl do not move, and
     * the sim is never told it
     * navigated (no ObjectMediaNavigate
     * POST, current URL stands).
     */
    REFUSE_AS_DOWNLOAD,

    /** Report to the session gate (step 406) exactly as an unprobed link did. */
    REPORT_TO_SESSION,
}

/** Decide one probed candidate from its [MediaHeadDisposition]. */
fun mediaProbedNavigation(
    disposition: MediaHeadDisposition,
): MediaProbedNavigation =
    when (disposition) {
        MediaHeadDisposition.ATTACHMENT ->
            MediaProbedNavigation.REFUSE_AS_DOWNLOAD
        MediaHeadDisposition.INLINE_OR_ABSENT,
        MediaHeadDisposition.PROBE_FAILED ->
            MediaProbedNavigation.REPORT_TO_SESSION
    }

/**
 * Whether a link candidate owes a
 * disposition probe before it may
 * report (M6 step 423): object media
 * to an http/https document — the
 * candidates step 418 reports (a
 * plain link, and step 421's `_blank`
 * routed the same way). Parcel media
 * is not probed: its navigation
 * loads locally and unreported (step
 * 418), so an attachment target
 * reaches the WebView and step 420's
 * download listener refuses it there;
 * probing it would only delay every
 * parcel click to reach the same
 * refusal. Other schemes never reach
 * the gate to be probed.
 */
fun mediaLinkProbeOwed(
    objectMedia: Boolean,
    candidateUrl: String?,
): Boolean {
    if (!objectMedia) return false
    val candidate = candidateUrl?.trim().orEmpty()
    val scheme = candidate.substringBefore(':').lowercase()
    return scheme == "http" || scheme == "https"
}
