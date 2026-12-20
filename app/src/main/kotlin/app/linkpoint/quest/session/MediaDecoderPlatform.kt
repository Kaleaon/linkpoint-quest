package app.linkpoint.quest.session

import kotlin.math.roundToInt

/**
 * M6 step 410 — media decoder platform
 * decisions (docs/M6-MEDIA-DECODER-PLATFORM.md).
 *
 * Step 409 landed the pure seam
 * ([MediaDecoderManager] + [MediaFramePack]);
 * this file is the pure half of the Android
 * platform source
 * (`quest/media/AndroidMediaDecoderSource.kt`):
 * the sizing, throttling, seek/volume
 * conversion and stale-callback decisions
 * both decoder kinds share, decided here so
 * the harness can check them and the Android
 * file only obtains pixels. No Android types.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** A decoder surface size in pixels. */
data class MediaDecoderSize(
    val width: Int,
    val height: Int,
)

/**
 * The size a decoder renders at for a
 * [textureWidth] x [textureHeight] media
 * texture: the texture size itself, clamped
 * to what a headset decoder may allocate.
 * The impl's texture is already a power of
 * two at most 2048 (step 404); a degenerate
 * or oversize ask refuses (null) rather
 * than allocating blind — the platform
 * reports that as a decoder failure, never
 * a silently cropped frame (step 409's
 * packing rule).
 */
fun mediaDecoderSize(
    textureWidth: Int,
    textureHeight: Int,
): MediaDecoderSize? {
    if (textureWidth < MIN_DECODER_PX ||
        textureHeight < MIN_DECODER_PX ||
        textureWidth > MAX_DECODER_PX ||
        textureHeight > MAX_DECODER_PX
    ) {
        return null
    }
    return MediaDecoderSize(textureWidth, textureHeight)
}

/** Smallest decoder surface worth opening. */
const val MIN_DECODER_PX = 16

/** Largest decoder surface (the media texture cap, step 404). */
const val MAX_DECODER_PX = 2048

/**
 * Web capture cadence: a WebView draw to a
 * Bitmap plus a whole-frame pack/upload per
 * capture is the expensive path, and web
 * media is mostly static pages, so capture
 * at 10 fps. This shell's choice, unpinned.
 */
const val WEB_CAPTURE_INTERVAL_MS = 100L

/**
 * Video frame cadence cap: an ImageReader
 * can deliver at the stream's rate; packing
 * YUV per pixel on the main thread past
 * 30 fps buys nothing the face shows and
 * starves the activity, so frames arriving
 * sooner are dropped (closed unpaked).
 * This shell's choice, unpinned.
 */
const val VIDEO_FRAME_INTERVAL_MS = 33L

/**
 * Whether a frame/capture is due at [nowMs]
 * given the last one taken at [lastMs]
 * (null = none yet, always due) and the
 * cadence [intervalMs]. A clock that moved
 * backwards is due — a stalled face is
 * worse than one early frame.
 */
fun mediaFrameDue(
    lastMs: Long?,
    nowMs: Long,
    intervalMs: Long,
): Boolean {
    if (lastMs == null) return true
    if (nowMs < lastMs) return true
    return nowMs - lastMs >= intervalMs
}

/**
 * A wearer seek in seconds as MediaPlayer
 * milliseconds: negative, NaN and infinite
 * seeks refuse (null — the platform sends
 * nothing), a finite seek clamps at zero
 * and rounds. There is no upper clamp: the
 * duration is the player's to know, and a
 * seek past the end is its completion
 * semantics, not ours to invent. The one
 * refusal past zero (M6 step 569,
 * docs/M6-FLOAT-INT-SATURATION.md): a seek
 * whose milliseconds no Int can name —
 * `roundToInt` saturated every such seek
 * to Int.MAX_VALUE, aliasing distinct
 * commanded times to one 24.8-day seek
 * the player then acted on.
 */
fun mediaSeekMs(seconds: Float): Int? {
    if (seconds.isNaN() || seconds.isInfinite()) return null
    if (seconds <= 0f) return 0
    val ms = seconds * 1000f
    if (ms >= 2147483648f) return null
    return ms.roundToInt()
}

/**
 * M6 step 486 — a video decoder seek
 * from ended resumes (docs/M6-PARCEL-
 * VIDEO-SEEK-FROM-ENDED.md), the twin
 * step 485 closed for parcel audio.
 * A non-looping parcel video that
 * ended under a standing PLAYING
 * command, then took a TIME seek,
 * seeked a player in MediaPlayer's
 * PlaybackCompleted state, which
 * seekTo does not start; seek-complete
 * only reported the position, the
 * impl still stood PLAYING on its
 * last frame, and nothing re-applied
 * play — the commanded position stood
 * frozen until some later event. The
 * pure rule: a seek that began from
 * the ended state resumes on
 * seek-complete unless the decoder
 * stands paused (a paused seek stays
 * paused for the PLAY that follows,
 * whose resume starts it). An
 * ordinary seek needs no resume —
 * the playing player carries on
 * platform-side. Nothing is sent to
 * the sim.
 */
fun mediaDecoderSeekFromEndedResumes(
    seekFromEnded: Boolean,
    paused: Boolean,
): Boolean = seekFromEnded && !paused

/**
 * A viewer-local volume as a decoder
 * volume: clamped 0..1, NaN refuses (null
 * — the standing volume keeps), infinite
 * clamps to the nearer end.
 */
fun mediaDecoderVolume(volume: Float): Float? {
    if (volume.isNaN()) return null
    return volume.coerceIn(0f, 1f)
}

/**
 * Whether a decoder callback still belongs
 * to the face's standing decoder: every
 * Start takes a fresh [generation], Stop /
 * failure / release retire it, and a late
 * callback (a WebView error after destroy,
 * a MediaPlayer error after release, an
 * ImageReader frame after stop) carrying
 * an old generation is dropped whole — it
 * must neither submit a frame for media
 * that left nor report a failure against
 * the URL that replaced it (step 409's
 * stale-report rule, platform side).
 */
fun mediaCallbackCurrent(
    standingGeneration: Int?,
    callbackGeneration: Int,
): Boolean =
    standingGeneration != null &&
        standingGeneration == callbackGeneration
