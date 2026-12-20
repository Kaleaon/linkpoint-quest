package app.linkpoint.quest.xr

import app.linkpoint.core.scene.Vec3

/**
 * The M2 VR panel (quad layer) for the login form — pure Kotlin, no
 * Android imports, no native code, no Filament imports.
 *
 * What it is: the login form is a flat Android View in the
 * activity, and a headset wearer cannot see the flat activity — so
 * the form's VR presence is an OpenXR quad layer
 * (`XrCompositionLayerQuad`) submitted with the projection layer on
 * rendered frames. This file owns the panel's geometry, its
 * placement in front of the head, and the show / hide state
 * machine; the native side ([NativeXrQuad]) owns the quad
 * swapchain + the placeholder pixels, and the frame loop
 * ([FrameLoop]) hands the layer to `endFrame` on rendered frames
 * only.
 *
 * Placement: the panel sits [VrPanelGeometry.distanceM] in front of
 * the head, facing it — its orientation IS the head orientation.
 * That reads backwards until you remember the quad's front face is
 * its +Z: the head looks along -Z, so a panel oriented like the
 * head has its +Z pointing back at the wearer, its +X to the
 * wearer's right and its +Y up, and the texture reads unmirrored.
 * The panel follows the head every frame (it is not world-locked);
 * a world-locked panel is a follow-up, not this step.
 *
 * Content: this step draws a placeholder (gradient + border +
 * "LINKPOINT / LOGIN" text, rendered natively — see
 * docs/M2-VR-PANELS.md) when no live pixels are supplied; M4
 * step 4 supplies the live login form's pixels through the
 * controller's pixels provider (see LoginFormPixels.kt), and the
 * placeholder is only the fallback then. The panel must never
 * imply the placeholder is the form.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * The panel's geometry. [pixelWidth] / [pixelHeight] are the quad
 * swapchain's pixels; [widthM] / [heightM] the panel's physical
 * size in metres; [distanceM] how far in front of the head its
 * centre sits. The default is a 2:1 panel, 0.9 m wide at 1.2 m —
 * about 41° across at the wearer's eye, readable without turning
 * the head.
 */
data class VrPanelGeometry(
    val pixelWidth: Int,
    val pixelHeight: Int,
    val widthM: Float,
    val heightM: Float,
    val distanceM: Float,
) {
    init {
        require(pixelWidth > 0) { "panel pixel width must be positive, was $pixelWidth" }
        require(pixelHeight > 0) { "panel pixel height must be positive, was $pixelHeight" }
        require(widthM > 0f) { "panel width must be positive, was $widthM" }
        require(heightM > 0f) { "panel height must be positive, was $heightM" }
        require(distanceM > 0f) { "panel distance must be positive, was $distanceM" }
    }

    companion object {
        val DEFAULT = VrPanelGeometry(
            pixelWidth = 1024,
            pixelHeight = 512,
            widthM = 0.9f,
            heightM = 0.45f,
            distanceM = 1.2f,
        )
    }
}

/** One panel pose in the LOCAL reference space (position xyz + orientation xyzw). */
data class VrPanelPose(
    val position: DoubleArray,
    val orientation: DoubleArray,
) {
    // The head-locked pose never rides a
    // toString (M6 step 523).
    override fun toString(): String =
        "VrPanelPose(position=<redacted>, " +
            "orientation=<redacted>)"
}

/**
 * One panel layer for a frame: the pose + physical size the frame
 * loop hands to `endFrame`, and the quad swapchain image index the
 * native side acquired (and already filled + released — the image
 * is released before `xrEndFrame`, the same release-before-end
 * discipline as the projection layers).
 */
data class VrPanelLayer(
    val pose: VrPanelPose,
    val widthM: Double,
    val heightM: Double,
    val imageIndex: Int,
) {
    // The nested pose never rides a toString
    // (M6 step 523); size and index stay.
    override fun toString(): String =
        "VrPanelLayer(pose=<redacted>, " +
            "widthM=$widthM, heightM=$heightM, " +
            "imageIndex=$imageIndex)"
}

/**
 * Places the panel in front of the head: centre = head position +
 * head forward * distance, orientation = head orientation (the
 * quad's +Z front face then points back at the wearer — see the
 * file doc). [headPosition] is xyz, [headOrientation] xyzw, both
 * in the LOCAL reference space, as `locateViews` reports them.
 * Requires arrays of exactly 3 / 4 entries — a programming error
 * throws, because a panel placed from a malformed pose would be
 * worse than no panel. The same refusal covers a non-finite
 * entry and a degenerate head quaternion (M6 step 544,
 * docs/M6-PANEL-PLACEMENT-QUAT.md): the trunk's rotate maps a
 * zero quaternion to identity, so placing from one would invent
 * a forward-facing panel nobody reported, and the zero
 * orientation would ride to the native quad layer as-is. A
 * non-unit quaternion is normalised (the step-543 helper), so
 * the placed orientation is always the unit rotation the
 * runtime meant, whatever scale it reported.
 */
fun placePanelInFrontOfHead(
    headPosition: DoubleArray,
    headOrientation: DoubleArray,
    geometry: VrPanelGeometry,
): VrPanelPose {
    require(headPosition.size == 3) {
        "head position must have 3 entries, got ${headPosition.size}"
    }
    require(headOrientation.size == 4) {
        "head orientation must have 4 entries, got ${headOrientation.size}"
    }
    require(headPosition.all { it.isFinite() }) {
        "head position must be finite"
    }
    // Normalised through the step-543 helper: a degenerate or
    // non-finite head quaternion names no facing and throws
    // (step 544); a non-unit one places as its unit form, and
    // a huge finite one cannot overflow its own norm. The
    // vendored Quat is Float-based; the located pose is Double.
    // A panel pose does not need double precision — the float
    // rounding (about 1e-7) is far below a pixel at 1.2 m.
    val headQuat = requireNotNull(normalizedPanelQuat(headOrientation)) {
        "head orientation must name a rotation"
    }
    val forward = headQuat.rotate(Vec3(0f, 0f, -1f))
    // The centre in Double: a finite head position past the
    // Float range must not overflow to infinity on its way to
    // the quad layer.
    val centre = doubleArrayOf(
        headPosition[0] + forward.x * geometry.distanceM,
        headPosition[1] + forward.y * geometry.distanceM,
        headPosition[2] + forward.z * geometry.distanceM,
    )
    require(centre.all { it.isFinite() }) {
        "panel centre must be finite"
    }
    return VrPanelPose(
        position = centre,
        // The panel orientation IS the head orientation: its +Z
        // front face points back at the wearer (see the file doc).
        orientation = doubleArrayOf(
            headQuat.x.toDouble(), headQuat.y.toDouble(),
            headQuat.z.toDouble(), headQuat.w.toDouble(),
        ),
    )
}

/**
 * The native quad image source: acquires one filled quad swapchain
 * image and returns its index, or null when no image could be
 * acquired / filled. The image is already released by the time the
 * index returns — the native call does acquire + wait + fill +
 * release in one, so the layer the frame loop submits never holds
 * an unreleased image.
 *
 * [acquireFilledImageWithPixels] fills the image with the
 * caller's RGBA8 pixels (width × height × 4, top row first — the
 * live login form's, from [renderLoginFormPixels]); a source
 * that does not know the pixel path falls back to the
 * placeholder fill, so the panel never goes dark for want of a
 * pixel source.
 */
interface QuadImageSource {
    fun acquireFilledImage(): Int?

    fun acquireFilledImageWithPixels(pixels: ByteArray): Int? = acquireFilledImage()
}

/**
 * The panel's show / hide state machine + per-frame layer
 * builder, owned by the frame loop thread. [show] / [hide] are
 * called from the activity (UI thread) — [visible] is volatile so
 * the loop thread sees the change on the next frame; the counters
 * are written by the loop thread only, like [FrameLoop]'s.
 *
 * Visibility rule (set by the activity): shown while the login
 * form is up (before login), hidden once logged in — the world is
 * the UI then. A failed acquire never fails the frame: the layer
 * is null, the frame renders without the panel, and the failure
 * is counted ([framesPanelFailed]).
 *
 * Content: [pixelsProvider] (M4 step 4) supplies the live login
 * form's RGBA8 pixels per frame — the panel shows the form, with
 * its fields, focus ring, and hover highlight. When it returns
 * null (no form snapshot yet) the placeholder fill runs instead,
 * and when the pixel fill fails the layer falls back to the
 * placeholder too — a bad pixel buffer never blanks the panel.
 */
class VrPanelController(
    val geometry: VrPanelGeometry,
    private val quad: QuadImageSource,
    private val pixelsProvider: (() -> ByteArray?)? = null,
) {
    /** Whether the panel is shown. Volatile: set from the UI thread, read by the loop thread. */
    @Volatile
    var visible: Boolean = false
        private set

    /** Frames the panel was submitted on. */
    var framesPanelShown: Int = 0
        private set

    /** Frames the panel was visible but its image could not be acquired / filled. */
    var framesPanelFailed: Int = 0
        private set

    /** Shows the panel from the next frame. Idempotent. */
    fun show() {
        visible = true
    }

    /** Hides the panel from the next frame. Idempotent. */
    fun hide() {
        visible = false
    }

    /**
     * The layer for this frame, or null when the panel is hidden
     * or its image could not be acquired. [headPosition] / [headOrientation]
     * are the located head pose for this frame (LOCAL space).
     */
    fun layerForFrame(
        headPosition: DoubleArray,
        headOrientation: DoubleArray,
    ): VrPanelLayer? {
        if (!visible) return null
        // Place first (step 544): a malformed head pose — wrong
        // size, non-finite, degenerate quaternion — submits no
        // panel this frame and acquires no image, instead of
        // throwing through the frame loop or submitting an
        // invented facing. Counted with the acquire failures:
        // the panel was visible and no layer stood.
        val pose = try {
            placePanelInFrontOfHead(headPosition, headOrientation, geometry)
        } catch (e: IllegalArgumentException) {
            framesPanelFailed++
            return null
        }
        val pixels = pixelsProvider?.invoke()
        val imageIndex = if (pixels != null) {
            // The live form's pixels; a failed pixel fill falls
            // back to the placeholder rather than blanking the
            // panel for the frame.
            quad.acquireFilledImageWithPixels(pixels)
                ?: quad.acquireFilledImage()
        } else {
            quad.acquireFilledImage()
        }
        if (imageIndex == null) {
            framesPanelFailed++
            return null
        }
        framesPanelShown++
        return VrPanelLayer(
            pose = pose,
            widthM = geometry.widthM.toDouble(),
            heightM = geometry.heightM.toDouble(),
            imageIndex = imageIndex,
        )
    }
}

/** Adapts [NativeXrQuad] to the controller's image source. */
class QuadImageSourceAdapter(
    private val nativeQuad: NativeXrQuad,
) : QuadImageSource {
    override fun acquireFilledImage(): Int? {
        val facts = nativeQuad.acquireFilledImage()
        return if (facts.ok) facts.imageIndex else null
    }

    override fun acquireFilledImageWithPixels(pixels: ByteArray): Int? {
        val facts = nativeQuad.acquireFilledImageWithPixels(pixels)
        return if (facts.ok) facts.imageIndex else null
    }
}
