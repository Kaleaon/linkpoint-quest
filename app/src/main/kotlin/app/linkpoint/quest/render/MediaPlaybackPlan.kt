package app.linkpoint.quest.render

import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.ObjectMedia
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaImplState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlaybackState
import app.linkpoint.core.scene.SimObject
import app.linkpoint.quest.xr.parcelStreamUrlOrNull
import java.util.UUID

/**
 * M6 step 404 — the object-media (MoaP)
 * playback plan (docs/M6-MEDIA-PLAYBACK.md).
 *
 * The vendored trunk state machine
 * ([ObjectMediaPlayback]) had no caller: media
 * entries never arrived (the fetch is
 * `ObjectMediaFetch`, this step's other half)
 * and no impl registry existed to hold one
 * impl per (object, face). This plan is that
 * registry's pure step: given the snapshot
 * objects (their fetched `mediaEntries` +
 * viewer-local `mediaTextureIds`) and the
 * previous impls, it answers the impls that
 * stand now, following the trunk rules whole:
 *
 * - a face gaining media gets a fresh impl
 *   ([ObjectMediaPlayback.newImpl]); an entry
 *   arriving on a standing impl syncs through
 *   [ObjectMediaPlayback.onEntryArrived]
 *   (navigate only when auto-playable on a new
 *   impl or the URL changed on a loaded one);
 * - an entry with no URL at all unloads the
 *   impl (it leaves the registry);
 * - an entry whose width/height exceed the
 *   viewer's 2048 ceiling is REJECTED, never
 *   clamped ([ObjectMediaPlayback
 *   .isValidEntrySize]): a standing impl keeps
 *   its previous entry, a new face gets no
 *   impl;
 * - auto-play is the three-way AND
 *   ([ObjectMediaPlayback.isAutoPlayable]):
 *   the entry's auto_play AND the parcel
 *   auto-play setting AND the tentative
 *   auto-play flag. This shell has no settings
 *   rows for the two flags yet, so the session
 *   carries the trunk's settings.xml defaults
 *   (both on) as named values a later settings
 *   chunk can flip — the gate itself is whole;
 * - the plugin is resolved from the URL scheme
 *   ([ObjectMediaPlayback.resolvePlugin]):
 *   data:/file:/about: are web, libvlc: is
 *   video, http/https stay UNKNOWN until the
 *   decoder's HEAD probe — never guessed.
 *
 * The face-switch rule is the trunk's
 * (`switchTexture`): a face shows its media
 * texture only once the impl is PLAYING —
 * which only a first decoded frame makes it
 * ([ObjectMediaPlayback.onFrameArrived],
 * driven by `ViewerSession.submitMediaFrame`)
 * — and shows its own diffuse/material texture
 * until then. [MediaPlaybackPlan.playingFaces]
 * is that set, keyed by object local id +
 * face index for the sync signature and the
 * scene resolver. Nothing here decodes: the
 * WebView/MediaPlayer frame source is the
 * next chunk, and until it lands no impl
 * reaches PLAYING and every media face keeps
 * its diffuse texture — resolved and ready,
 * never faked as playing.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One decoded media frame on its way to the
 * GPU registry: the viewer-local media texture
 * id it uploads into, the frame, the impl's
 * background colour (the first-frame clear),
 * and whether the texture must be recreated
 * cleared first (plugin change / first frame —
 * the trunk's `needsNewTexture`).
 */
data class MediaFrameUpload(
    val mediaTextureId: UUID,
    val frame: ObjectMediaPlayback.MediaFrame,
    val backgroundColorArgb: Int,
    val clearFirst: Boolean,
) {
    // The media texture id and decoded frame
    // never ride a toString (M6 step 517).
    override fun toString(): String =
        "MediaFrameUpload(mediaTextureId=<redacted>, " +
            "frame=<redacted>, " +
            "backgroundColorArgb=$backgroundColorArgb, " +
            "clearFirst=$clearFirst)"
}

/**
 * M6 step 590 — the object-media entry URL
 * a decoder may open, or null
 * (docs/M6-OBJECT-MEDIA-ENTRY-URL.md). The
 * entry is object-owner content and
 * auto-play is on by default: the trunk's
 * plugin resolution maps `file:` to WEB, so
 * a `file:///sdcard/...` entry reached a
 * JavaScript-enabled WebView's `loadUrl`
 * unchecked, and `content:` / a bare path /
 * `libvlc:` reached a decoder the same way.
 * Navigation away from the entry already
 * refuses non-http(s) (step 418); the entry
 * itself now shares the rule, with the two
 * self-contained forms step 418 left
 * standing kept: a `data:` page (its own
 * opaque origin, no local access) and
 * `about:blank`. http/https ride step
 * 589's parcel gate (non-empty host,
 * dialable port, no space / control /
 * backslash); content forms stay
 * bit-for-bit. A refused entry reads like
 * an oversize one in the plan below.
 */
fun objectMediaEntryUrlOrNull(url: String): String? {
    if (parcelStreamUrlOrNull(url) != null) return url
    if (url.equals("about:blank", ignoreCase = true)) {
        return url
    }
    if (url.startsWith("data:", ignoreCase = true) &&
        url.none { it <= ' ' || it == '\u007f' }
    ) {
        return url
    }
    return null
}

/** One media impl's key: the object (full id) and the face index. */
data class MediaFaceKey(val objectId: UUID, val faceIndex: Int)

/**
 * A navigation this viewer itself made (M6
 * step 406): the impl stands on [url] while
 * the standing entry still reads [entryUrl]
 * (the sim's echo — a new media version,
 * re-fetched by step 404 — has not landed
 * yet). The plan treats that entry as
 * `updateFromSelf` so it does not navigate
 * the impl straight back to the entry's old
 * URL; once the entry moves (to [url], the
 * echo, or anywhere else, someone else's
 * navigation) the protection ends.
 */
data class MediaSelfNavigation(
    /** The URL this viewer navigated the impl to. */
    val url: String,
    /** The entry's effective URL when the navigation was made. */
    val entryUrl: String,
) {
    // The navigated and entry addresses never
    // ride a toString (M6 step 517).
    override fun toString(): String =
        "MediaSelfNavigation(url=<redacted>, " +
            "entryUrl=<redacted>)"
}

/**
 * The registry after one plan step: the impls
 * that stand, the faces whose impl is PLAYING
 * (object local id to face index — the only
 * faces the scene may switch to the media
 * texture), and the counts diagnostics read.
 */
data class MediaPlaybackPlan(
    val impls: Map<MediaFaceKey, MediaImplState>,
    val playingFaces: Set<Pair<Long, Int>>,
    /** Impls whose entry was refused this step (oversize or refused-URL entry, no standing impl). */
    val refusedEntries: Int,
) {
    /** Impls waiting on the decoder (auto-playable, navigated, no frame yet). */
    val loadingCount: Int
        get() = impls.values.count { it.state == MediaPlaybackState.LOADING }

    /** Impls actually playing (a frame has arrived). */
    val playingCount: Int
        get() = impls.values.count { it.state == MediaPlaybackState.PLAYING }

    // The impls (addresses inside) and playing
    // faces never ride a toString (M6 step 517).
    override fun toString(): String =
        "MediaPlaybackPlan(" +
            "impls=<redacted:${impls.size}>, " +
            "playingFaces=" +
            "<redacted:${playingFaces.size}>, " +
            "refusedEntries=$refusedEntries)"
}

/**
 * Step the impl registry over [objects].
 * Impls for objects/faces no longer carrying
 * media leave the registry (the object left
 * the region, or its entry unloaded). An impl
 * is only ever created for a face with both
 * an entry and a real viewer-local media
 * texture id — an entry without an id has
 * nowhere to put frames, and an id without
 * an entry is not media.
 */
fun planMediaImpls(
    objects: List<SimObject>,
    previous: Map<MediaFaceKey, MediaImplState>,
    parcelMediaAutoPlayEnabled: Boolean,
    tentativeAutoPlay: Boolean,
    selfNavigated: Map<MediaFaceKey, MediaSelfNavigation> = emptyMap(),
): MediaPlaybackPlan {
    val impls = LinkedHashMap<MediaFaceKey, MediaImplState>()
    val playing = HashSet<Pair<Long, Int>>()
    var refused = 0
    for (o in objects) {
        val objectId = o.fullId ?: continue
        if (objectId == ObjectMedia.NULL_ID) continue
        for ((faceIndex, entry) in o.mediaEntries.withIndex()) {
            if (entry == null) continue
            val mediaId = o.mediaTextureIds.getOrNull(faceIndex) ?: continue
            if (mediaId == FaceAppearance.NULL_ID ||
                mediaId == FaceAppearance.BLANK_ID
            ) {
                continue
            }
            val key = MediaFaceKey(objectId, faceIndex)
            val standing = previous[key]
                ?.takeIf { it.mediaTextureId == mediaId }
            val entryUrl = ObjectMediaPlayback.effectiveUrl(entry)
            if (!ObjectMediaPlayback.isValidEntrySize(
                    entry.widthPx, entry.heightPx,
                ) ||
                (entryUrl.isNotEmpty() &&
                    objectMediaEntryUrlOrNull(entryUrl) == null)
            ) {
                // Rejected, never clamped (oversize,
                // or a refused entry URL, step 590):
                // the standing impl keeps its
                // previous entry; a new face gets
                // nothing.
                if (standing != null) {
                    impls[key] = standing
                    if (standing.state == MediaPlaybackState.PLAYING) {
                        playing += o.localId to faceIndex
                    }
                } else {
                    refused++
                }
                continue
            }
            val base = standing ?: ObjectMediaPlayback.newImpl(
                objectId, faceIndex, mediaId, entry,
            )
            val wasLoaded = standing != null &&
                (standing.currentUrl.isNotEmpty() || standing.hasSource)
            // Step 406: an entry that still reads
            // as it did when this viewer navigated
            // the impl elsewhere is our own
            // navigation awaiting the sim's echo,
            // not a new instruction — syncing it
            // as an update would navigate straight
            // back. The trunk's updateFromSelf
            // branch is exactly this case.
            val self = selfNavigated[key]
            val updateFromSelf = standing != null && self != null &&
                self.url == standing.currentUrl &&
                ObjectMediaPlayback.effectiveUrl(entry) == self.entryUrl &&
                ObjectMediaPlayback.effectiveUrl(entry) != standing.currentUrl
            val synced = ObjectMediaPlayback.onEntryArrived(
                base, entry, wasLoaded,
                updateFromSelf = updateFromSelf,
                parcelMediaAutoPlayEnabled = parcelMediaAutoPlayEnabled,
                tentativeAutoPlay = tentativeAutoPlay,
            ) ?: continue
            // The plugin follows the URL the impl
            // is on; http/https stay UNKNOWN for
            // the decoder's HEAD probe.
            val plugin = if (synced.currentUrl.isNotEmpty()) {
                ObjectMediaPlayback.resolvePlugin(synced.currentUrl, null)
            } else {
                synced.plugin
            }
            val impl = if (plugin != synced.plugin &&
                plugin != ObjectMediaPlayback.MediaPlugin.UNKNOWN
            ) {
                synced.copy(plugin = plugin)
            } else {
                synced
            }
            impls[key] = impl
            // A face shows its media texture once a
            // frame has landed: PLAYING, or PAUSED
            // with the texture created (pause keeps
            // the last frame — step 412; a pause
            // saved before the first frame lands
            // PAUSED through submitMediaFrame with
            // the texture created, and the face
            // switches then, not before).
            if (impl.state == MediaPlaybackState.PLAYING ||
                (impl.state == MediaPlaybackState.PAUSED &&
                    !impl.needsNewTexture)
            ) {
                playing += o.localId to faceIndex
            }
        }
    }
    return MediaPlaybackPlan(impls, playing, refused)
}

/**
 * The media fold of one object's draw
 * signature: the playing faces' indices and
 * media texture ids. A face starting or
 * stopping playback, or its media id changing
 * under it, rebuilds the drawn object; media
 * that is merely resolved (not playing) folds
 * to nothing, because the face still draws
 * its diffuse texture exactly as before.
 */
fun mediaFaceSignature(
    obj: SimObject,
    playingFaces: Set<Pair<Long, Int>>,
): Int {
    var h = 0
    for ((localId, faceIndex) in playingFaces.sortedWith(
        compareBy({ it.first }, { it.second }),
    )) {
        if (localId != obj.localId) continue
        h = h * 31 + faceIndex
        h = h * 31 + (obj.mediaTextureIds.getOrNull(faceIndex)?.hashCode() ?: 0)
    }
    return h
}
