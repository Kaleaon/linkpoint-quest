package app.linkpoint.quest.session

import app.linkpoint.quest.render.MediaFaceKey
import kotlin.math.floor

/**
 * M6 step 411 — focused-face click delivery
 * into the live WebView
 * (docs/M6-MEDIA-CLICK-DELIVERY.md).
 *
 * Step 407 decided a click (DELIVERED /
 * FOCUS_ONLY / REFUSED_PERMS) and step 410
 * landed the live WebView, but nothing
 * carried a delivered click into the page:
 * `clickMedia` had no production caller and
 * the source had no input verb. This file
 * is the pure half: where on the page a
 * delivered click lands, and the owed
 * delivery the platform source applies.
 * The Android dispatch lives in
 * `quest/media/AndroidMediaDecoderSource.kt`;
 * the caller is the object-drag grab (the
 * trigger press edge is the mouseDown).
 *
 * Mapping, recorded not faked:
 * - The hit's `st` is the face coordinate
 *   after the TE transform (`VrObjectTouch`,
 *   step 23): repeats tile the texture, so
 *   the page point is the fractional part —
 *   each tile is the whole page. Negative
 *   offsets wrap the same way.
 * - Page x runs with st-u; page y runs
 *   against st-v: `boxFaceUv` puts v = 0 at
 *   the face's low edge and the frame pack
 *   (step 409) puts page row 0 at the top,
 *   so v = 1 is the page top. The frame's
 *   V orientation on the face is still the
 *   vendored model's flagged device check
 *   (step 404); this mapping is defined
 *   against the intended orientation, so if
 *   a device run flips the frame, the click
 *   stays correct against the face.
 * - Edge st values map to edge pixels
 *   (u = 0 -> x = 0, u -> 1 -> x = width-1);
 *   the WebView is laid out at the impl's
 *   texture size (step 410), so texture
 *   pixels are page pixels.
 * - Only DELIVERED delivers: FOCUS_ONLY
 *   (the first-click rule swallowed the
 *   mouseDown) and REFUSED_PERMS (no focus,
 *   no delivery) answer null here, so no
 *   caller can forward them by accident.
 * - The delivery carries the URL the impl
 *   stood on at click time (user content,
 *   never logged) so the platform source
 *   can drop a click whose decoder was
 *   replaced before dispatch — the stale
 *   rule step 409 applies to failures,
 *   applied to input.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** One point on a media page, in texture (= page) pixels. */
data class MediaClickPoint(
    val xPx: Float,
    val yPx: Float,
) {
    // The wearer's click point never rides a
    // toString (M6 step 519).
    override fun toString(): String =
        "MediaClickPoint(xPx=<redacted>, " +
            "yPx=<redacted>)"
}

/**
 * One owed click delivery for the platform
 * source: the face, the URL it stood on
 * (never logged), and the page point. A
 * source with no live WEB decoder for the
 * face on that URL drops it whole.
 */
data class MediaClickDelivery(
    val key: MediaFaceKey,
    val url: String,
    val point: MediaClickPoint,
    /**
     * Which phase of the wearer touch this
     * is (M6 step 414): a delivered press
     * is DOWN and held, drag movement is
     * MOVE, the release is UP, a taken-away
     * hold is CANCEL. Steps 411/413
     * dispatched DOWN+UP together; the
     * pair is now the tap shape of the
     * unified gesture in `MediaDragScroll`.
     */
    val phase: MediaTouchPhase = MediaTouchPhase.DOWN,
) {
    // The page address never rides a toString
    // (M6 step 514).
    override fun toString(): String =
        "MediaClickDelivery(key=$key, " +
            "url=<redacted>, point=$point, " +
            "phase=$phase)"
}

/**
 * The page point for a face hit at
 * TE-transformed ([stU], [stV]) on a
 * [textureWidth] x [textureHeight] media
 * texture, or null when the hit cannot
 * stand (NaN/infinite st, degenerate
 * texture) — a malformed hit delivers
 * nothing, never a guessed point.
 */
fun mediaClickPoint(
    stU: Float,
    stV: Float,
    textureWidth: Int,
    textureHeight: Int,
): MediaClickPoint? {
    if (!stU.isFinite() || !stV.isFinite()) return null
    if (textureWidth <= 0 || textureHeight <= 0) return null
    val u = stU - floor(stU)
    val v = stV - floor(stV)
    return MediaClickPoint(
        xPx = u * (textureWidth - 1),
        yPx = (1f - v) * (textureHeight - 1),
    )
}

/**
 * The owed delivery for one decided click:
 * non-null only when [outcome] is
 * [MediaClickOutcome.DELIVERED] and the hit
 * point stands. FOCUS_ONLY and
 * REFUSED_PERMS deliver nothing.
 */
fun mediaClickDeliveryFor(
    outcome: MediaClickOutcome,
    key: MediaFaceKey,
    url: String,
    stU: Float,
    stV: Float,
    textureWidth: Int,
    textureHeight: Int,
): MediaClickDelivery? {
    if (outcome != MediaClickOutcome.DELIVERED) return null
    val point = mediaClickPoint(
        stU, stV, textureWidth, textureHeight,
    ) ?: return null
    return MediaClickDelivery(key, url, point)
}
