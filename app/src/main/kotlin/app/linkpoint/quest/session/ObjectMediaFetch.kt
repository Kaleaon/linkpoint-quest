package app.linkpoint.quest.session

import app.linkpoint.core.llsd.Llsd
import app.linkpoint.core.llsd.asLlsdMap
import app.linkpoint.core.net.Http
import app.linkpoint.core.scene.MediaEntry
import app.linkpoint.core.scene.MediaVersion
import app.linkpoint.core.scene.ObjectMedia
import app.linkpoint.core.scene.SimObject
import kotlinx.coroutines.CancellationException
import java.util.UUID

/**
 * M6 step 404 — the ObjectMedia capability fetch
 * (docs/M6-MEDIA-PLAYBACK.md).
 *
 * Survey finding: the trunk model is whole and
 * already vendored (`ObjectMedia` +
 * `ObjectMediaPlayback`, the `SceneStore
 * .applyObjectMedia` sink, the prim texture
 * feed's resident-only Media case, the
 * `GpuTextures` media registry) and the seed
 * fetch already asks for the `ObjectMedia` +
 * `ObjectMediaNavigate` capabilities
 * (`Caps.WANTED`) — but nothing in the trunk at
 * main `b985a099` or in this shell ever called
 * the capability: an ObjectUpdate's `x-mv:`
 * media-version string was decoded into
 * [SimObject.mediaVersion] and dropped, so
 * `mediaEntries` / `mediaTextureIds` stayed
 * empty forever and no media face could ever
 * resolve. This file is the missing caller,
 * following the vendored model's own contract:
 * POST `{object_id, media_version}` (the
 * [ObjectMedia.requestPayload] shape) to the
 * region's ObjectMedia capability, parse with
 * [ObjectMedia.parseResponse], apply through
 * the store. One entry per face, null where
 * the face has no media.
 *
 * The application rule is the viewer's
 * ([ObjectMedia.isNewerVersion]): a version is
 * fetched only when strictly newer than the
 * last one fetched for that object — an equal
 * version is a re-delivery, not an update.
 * [ObjectMediaFetchTracker] owns that state
 * (fetched / in-flight / retry-after), so the
 * snapshot hook can ask every frame cheaply
 * and only genuinely new versions go out.
 * A failed fetch retries after
 * [ObjectMediaFetchTracker.RETRY_MS] rather
 * than every frame (the trunk's retry rule is
 * not pinned; hammering a failing capability
 * once per frame is the one answer that is
 * certainly wrong) and a newer announcement
 * always supersedes a pending retry.
 *
 * Media URLs are user content: nothing here
 * logs them, and diagnostics use
 * [redactedMediaUrl] (scheme + host only).
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One due ObjectMedia fetch: the object and the announced version string. */
data class ObjectMediaFetchRequest(
    val objectId: UUID,
    /** The announced `x-mv:<version>/<update uuid>` string, verbatim. */
    val versionString: String,
    val version: MediaVersion,
) {
    // The media version string never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "ObjectMediaFetchRequest(objectId=$objectId, " +
            "versionString=<redacted>, " +
            "version=<redacted>)"
}

/** One landed ObjectMedia answer, ready for `SceneStore.applyObjectMedia`. */
data class ObjectMediaFetchResult(
    val objectId: UUID,
    val entries: List<MediaEntry?>,
    /** The version string the entries belong to (the reply's, else the request's). */
    val versionString: String,
    val version: MediaVersion,
) {
    // The media entries and version string never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "ObjectMediaFetchResult(objectId=$objectId, " +
            "entries=<redacted:${entries.size}>, " +
            "versionString=<redacted>, " +
            "version=<redacted>)"
}

/**
 * Which objects owe an ObjectMedia fetch, and
 * the bookkeeping that keeps the ask honest.
 * Pure state, no I/O: [due] reads the snapshot
 * objects, the caller marks each request
 * started / landed / failed. Per-region: the
 * connect clears it with the circuit, so a
 * stale region's versions never suppress the
 * new region's fetches.
 */
class ObjectMediaFetchTracker {
    private val fetched = HashMap<UUID, MediaVersion>()
    private val inFlight = HashSet<UUID>()
    private val retryAfterMs = HashMap<UUID, Long>()

    /** Objects whose media version has landed this region. */
    val fetchedCount: Int get() = fetched.size

    /** Fetches currently out. */
    val inFlightCount: Int get() = inFlight.size

    /**
     * The due fetches among [objects] at [nowMs],
     * at most [limit] (the rest stay due for the
     * next snapshot — a region announcing media
     * on hundreds of objects must not fire
     * hundreds of POSTs in one frame). An object
     * is due when it carries a parseable
     * announced version strictly newer than the
     * last fetched one, no fetch for it is in
     * flight, and any failure retry time has
     * passed. Duplicate announcements of one
     * object (linkset copies in one snapshot)
     * fold to one request, the newest version.
     */
    fun due(
        objects: List<SimObject>,
        nowMs: Long,
        limit: Int = MAX_FETCHES_PER_SNAPSHOT,
    ): List<ObjectMediaFetchRequest> {
        val best = LinkedHashMap<UUID, ObjectMediaFetchRequest>()
        for (o in objects) {
            val id = o.fullId ?: continue
            if (id == ObjectMedia.NULL_ID) continue
            val raw = o.mediaVersion ?: continue
            val version = ObjectMedia.parseMediaVersion(raw) ?: continue
            if (!ObjectMedia.isNewerVersion(version, fetched[id])) continue
            if (id in inFlight) continue
            val retry = retryAfterMs[id]
            if (retry != null && nowMs < retry) continue
            val standing = best[id]
            if (standing == null || version.version > standing.version.version) {
                best[id] = ObjectMediaFetchRequest(id, raw, version)
            }
        }
        return best.values.take(limit.coerceAtLeast(0))
    }

    /** A due request went out; it stops being due until it lands or fails. */
    fun markStarted(request: ObjectMediaFetchRequest) {
        inFlight += request.objectId
    }

    /**
     * A fetch landed: the version stands as
     * fetched (an equal or older announcement
     * never re-fetches) and any retry clears.
     * A landed version older than one already
     * fetched (a slow fetch racing a newer
     * announcement) never moves the mark back.
     */
    fun markLanded(result: ObjectMediaFetchResult) {
        inFlight -= result.objectId
        retryAfterMs.remove(result.objectId)
        val standing = fetched[result.objectId]
        if (standing == null || result.version.version > standing.version) {
            fetched[result.objectId] = result.version
        }
    }

    /** A fetch failed: due again after [RETRY_MS], never marked fetched. */
    fun markFailed(request: ObjectMediaFetchRequest, nowMs: Long) {
        inFlight -= request.objectId
        retryAfterMs[request.objectId] = nowMs + RETRY_MS
    }

    /** Forget everything (disconnect / re-enter: the versions were the old region's). */
    fun clear() {
        fetched.clear()
        inFlight.clear()
        retryAfterMs.clear()
    }

    companion object {
        /** Due fetches started per snapshot; the rest wait for the next. */
        const val MAX_FETCHES_PER_SNAPSHOT = 8

        /** A failed fetch's retry delay. */
        const val RETRY_MS = 30_000L
    }
}

object ObjectMediaFetch {
    /**
     * Fetch one object's media entries over the
     * region's ObjectMedia capability URL — the
     * [GroupMemberData] idiom (LLSD both ways,
     * null on any failure, never throwing except
     * on cancellation). The reply's own
     * `media_version` wins when it parses and is
     * not older than the request's (a stale
     * answer to a superseded announcement is
     * dropped, never applied over newer media);
     * a reply with no version string stands as
     * the requested version.
     */
    suspend fun fetch(
        http: Http,
        url: String,
        request: ObjectMediaFetchRequest,
    ): ObjectMediaFetchResult? {
        if (url.isBlank()) return null
        return try {
            val body = Llsd.toXml(
                ObjectMedia.requestPayload(request.objectId, request.versionString),
            )
            val r = http.post(
                url,
                body.toByteArray(Charsets.UTF_8),
                "application/llsd+xml",
                mapOf("Accept" to "application/llsd+xml"),
                30_000,
            )
            if (!r.ok) return null
            val root = Llsd.parseXml(r.body).asLlsdMap() ?: return null
            val (entries, replyVersion) = ObjectMedia.parseResponse(root)
            if (replyVersion != null &&
                replyVersion.version < request.version.version
            ) {
                return null
            }
            val versionString = (root["media_version"] as? String)
                ?.takeIf { replyVersion != null }
                ?: request.versionString
            ObjectMediaFetchResult(
                objectId = request.objectId,
                entries = entries,
                versionString = versionString,
                version = replyVersion ?: request.version,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
}

/**
 * A media URL safe for diagnostics: scheme and
 * host (with port) only — never the path,
 * query or fragment, which are user content
 * and can carry tokens. Anything unparseable
 * reads as its scheme alone, or "(media)"
 * when even that is absent.
 */
fun redactedMediaUrl(url: String): String {
    val scheme = url.substringBefore(':', "").lowercase()
    if (scheme.isEmpty()) return "(media)"
    val rest = url.substringAfter("://", "")
    if (rest.isEmpty()) return "$scheme:(media)"
    val host = rest.substringBefore('/').substringBefore('?')
        .substringBefore('#').substringAfter('@')
    return if (host.isEmpty()) "$scheme:(media)" else "$scheme://$host/(media)"
}
