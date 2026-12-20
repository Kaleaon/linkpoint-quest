package app.linkpoint.quest.xr

import app.linkpoint.core.xr.XrCameraRig
import app.linkpoint.core.xr.XrSessionState
import kotlin.math.abs
import kotlin.math.max

/**
 * M2 stereo frame driver — pure Kotlin, no Android imports, no native
 * code, no Filament imports.
 *
 * What it is: the frame contract between the OpenXR session and the
 * stereo renderer. The runtime hands us a head pose (plus per-eye
 * poses and FOVs from `xrLocateViews`); this driver turns them into
 * one [StereoFrame] — a per-eye `lookAt` triple + asymmetric
 * projection + viewport — and drives the renderer through it, one
 * frame at a time, gated on the trunk session state machine.
 *
 * What it is NOT: the session attach, the swapchain creation, or
 * the renderer. The native session (`xrCreateSession` + Vulkan
 * binding) landed with M2, and the swapchain create + acquire /
 * wait / release landed with M2 too (`quest/xr/NativeXrSwapchain`,
 * native `xr_swapchain`) — the driver takes the swapchain through
 * the [SwapchainEyeImages] hook below, so each eye's render draws
 * into its own acquired image. The Filament renderer implements
 * [StereoEyeRenderer] and plugs in here. Until then the driver is
 * verified against a recording fake in `tools/ProbeHarness.kt`.
 *
 * Rules (from docs/ARCHITECTURE.md, pinned here so the renderer
 * and the flat world agree instead of inventing a second set):
 * - Every view/projection number comes from the vendored
 *   [XrCameraRig] — this file never re-derives its constants.
 *   The live path uses the runtime's per-eye poses VERBATIM (the
 *   runtime already applies the wearer's IPD); the rig's IPD split
 *   is the fallback only, when the runtime supplies no per-eye
 *   poses. A pose with only one eye's runtime pose is malformed
 *   and the frame is skipped, never half-built.
 * - Frames render only while the session is SESSION_RUNNING. A
 *   frame that cannot be built (not running, non-finite pose, bad
 *   FOV) is SKIPPED and counted — never thrown, never faked with
 *   an invented pose. Degenerate poses name no frame either
 *   (M6 step 551, docs/M6-STEREO-FRAME-POSE.md): a head/eye
 *   quaternion under the step-543 norm floor is refused (the
 *   rig's rotate maps it to identity — an invented forward
 *   frame), a huge finite one is normalised in Double by
 *   max-component scaling before the rig can overflow its norm,
 *   positions and the built view must lie inside Float range
 *   (Filament narrows them), and each FOV must be ordered
 *   (left < right, down < up) with every angle inside
 *   (-90°, 90°) — past 90° the rig's tan() wraps, so a pair of
 *   past-90° angles used to pass its non-empty check and build
 *   a backwards frustum. The built projection must also recover
 *   through [StereoFrustum] (step 550), so planes past Float
 *   range are refused here, not in the renderer. Ordinary
 *   inputs build bit-for-bit as before.
 * - Eyes render LEFT then RIGHT, every frame, in that order.
 * - Dynamic render scale protects the frame rate: a frame over
 *   budget steps the scale down one notch; 30 consecutive
 *   comfortable frames step it back up. Scale never exceeds 1.0
 *   and never drops below the floor.
 * - UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.
 */
object StereoFrameContract {

    /** Near plane (m). 5 cm keeps hands / controllers from clipping. */
    const val NEAR_METERS: Double = 0.05

    /** Far plane (m). SL draw distance; the flat world draws to ~512 m. */
    const val FAR_METERS: Double = 512.0

    /**
     * Frame budget (ns): 1/72 s. Quest panels run 72/80/90/120 Hz;
     * 72 Hz is the slowest common mode, so it is the budget — a
     * frame that fits 72 Hz fits the slower end of every mode.
     */
    const val FRAME_BUDGET_NS: Long = 13_888_889L

    /** A frame under 75% of budget counts as comfortable (scale-up streak). */
    const val COMFORTABLE_FRACTION: Double = 0.75

    /** Comfortable frames in a row before the scale steps back up. */
    const val SCALE_UP_STREAK: Int = 30

    /** Render scales, high to low. The driver walks this list. */
    val RENDER_SCALES: DoubleArray = doubleArrayOf(1.0, 0.75, 0.5)
}

/** How the swapchain image is laid out across the two eyes. */
enum class SwapchainLayout {
    /** One double-wide image: left eye takes the left half. */
    SIDE_BY_SIDE,

    /** One image per eye: each eye gets the whole image. */
    PER_EYE,
}

/** One eye's pixel rectangle inside the swapchain image, after render scale. */
data class StereoViewport(val x: Int, val y: Int, val width: Int, val height: Int)

/** One eye's runtime pose from `xrLocateViews` (position + orientation). */
data class StereoEyePose(val position: DoubleArray, val orientation: DoubleArray) {
    // The eye pose never rides a toString
    // (M6 step 532) — step 518 redacted the
    // head pose whole but left this leaf
    // word generated.
    override fun toString(): String =
        "StereoEyePose(position=<redacted>, " +
            "orientation=<redacted>)"
}

/**
 * The head pose for one frame, as the runtime reports it.
 *
 * [position]/[orientation] are the head pose in SL world (z-up,
 * metres; identity orientation looks along +X, per the seam).
 * [leftFov]/[rightFov] are the per-eye FOVs from `xrLocateViews`.
 * [leftEyePose]/[rightEyePose] are the per-eye poses from
 * `xrLocateViews` — both present or both absent; one without the
 * other is malformed and the frame is skipped.
 * [predictedDisplayTimeNs] is the runtime's predicted display time
 * for this frame (0 when unknown); carried through, never computed
 * here.
 */
data class StereoHeadPose(
    val position: DoubleArray,
    val orientation: DoubleArray,
    val leftFov: XrCameraRig.XrFov,
    val rightFov: XrCameraRig.XrFov,
    val leftEyePose: StereoEyePose? = null,
    val rightEyePose: StereoEyePose? = null,
    val predictedDisplayTimeNs: Long = 0L,
) {
    // The head pose, FOV angles and eye poses
    // never ride a toString (M6 step 518).
    override fun toString(): String =
        "StereoHeadPose(position=<redacted>, " +
            "orientation=<redacted>, " +
            "leftFov=<redacted>, rightFov=<redacted>, " +
            "leftEyePose=<redacted:${leftEyePose != null}>, " +
            "rightEyePose=<redacted:${rightEyePose != null}>, " +
            "predictedDisplayTimeNs=$predictedDisplayTimeNs)"
}

/** One eye's render: `lookAt` triple + projection + viewport. */
data class StereoEyeFrame(
    val eye: XrCameraRig.XrEye,
    val view: XrCameraRig.EyeView,
    /** Row-major 4x4, OpenGL clip convention, from the rig. */
    val projection: DoubleArray,
    val viewport: StereoViewport,
) {
    // The lookAt view and projection never
    // ride a toString (M6 step 532) — they
    // carry where the wearer's head stands;
    // the eye and viewport stay.
    override fun toString(): String =
        "StereoEyeFrame(eye=$eye, " +
            "view=<redacted>, " +
            "projection=<redacted>, " +
            "viewport=$viewport)"
}

/** Both eyes of one frame, ready for the renderer. */
data class StereoFrame(
    val left: StereoEyeFrame,
    val right: StereoEyeFrame,
    val predictedDisplayTimeNs: Long,
    val renderScale: Double,
) {
    // The eye frames whole never ride a
    // toString (M6 step 532); the display
    // time and render scale stay.
    override fun toString(): String =
        "StereoFrame(left=<redacted>, " +
            "right=<redacted>, " +
            "predictedDisplayTimeNs=" +
            "$predictedDisplayTimeNs, " +
            "renderScale=$renderScale)"
}

/**
 * The Filament plug point: renders one eye of a frame. The
 * implementation sets up one Filament camera per eye from
 * [StereoEyeFrame.view] (`lookAt`) and [StereoEyeFrame.projection],
 * renders into [StereoEyeFrame.viewport], and returns. It must not
 * retain the frame past the call.
 */
fun interface StereoEyeRenderer {
    fun renderEye(frame: StereoFrame, eyeFrame: StereoEyeFrame)
}

/**
 * The copy plug point: after both eyes of a frame render, copies
 * each eye's pixels into its acquired swapchain image. The
 * implementation gets the frame and the per-eye acquired images
 * ([XrSwapchainImage]: the view index is the `PRIMARY_STEREO` view
 * order — view 0 is the left eye, view 1 the right — and the image
 * index is the one `acquireEye` returned). It must not retain the
 * frame or the images past the call. It throws when a copy fails,
 * so the driver counts the frame failed instead of releasing an
 * image the headset never got; the images are still released.
 */
fun interface StereoFrameCopy {
    fun copyFrame(frame: StereoFrame, images: Map<XrCameraRig.XrEye, XrSwapchainImage>)
}

/**
 * The swapchain acquire / wait / release around one eye's render.
 * The implementation acquires the eye's swapchain image (and waits
 * for it to be available) and returns its index; the driver renders
 * that eye into it and releases it after. [acquireEye] throws on
 * failure — the driver counts the frame failed instead of rendering
 * into an image it does not own. [releaseEye] throws on failure the
 * same way; it always runs, even when the renderer throws, so an
 * acquired image is never left out. The native adapter
 * ([SwapchainEyeImagesAdapter]) maps LEFT to view 0 and RIGHT to
 * view 1, the OpenXR `PRIMARY_STEREO` view order.
 */
interface SwapchainEyeImages {
    fun acquireEye(eye: XrCameraRig.XrEye): Int
    fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int)
}

/**
 * The zero-copy renderer's acquired image indices: the platform
 * acquires each eye's swapchain image inside the Filament
 * `beginFrame` (the driver never acquires it through
 * [SwapchainEyeImages]), so the renderer reports the index the
 * platform acquired for each eye. The frame loop reads them after
 * the frame renders and hands them to `xrEndFrame` — an eye with
 * no index is a frame that cannot be submitted, never a guessed
 * index.
 */
interface ZeroCopyImageIndices {
    /** The image index the platform acquired for [eye]'s swapchain in the last renderEye, null when none. */
    fun acquiredIndex(eye: XrCameraRig.XrEye): Int?
}

/**
 * The stereo frame driver.
 *
 * [sessionState] is read at every [beginFrame] — the driver frames
 * only while the session is SESSION_RUNNING. [swapchainWidth] /
 * [swapchainHeight] are the swapchain image pixels; [layout] is how
 * the image is shared across eyes. [clockNs] supplies frame timing
 * (defaults to `System.nanoTime`; the harness injects a fake).
 *
 * Lifecycle: `beginFrame(pose)` -> `renderFrame(frame, renderer)`.
 * `renderFrame` renders LEFT then RIGHT and ends the frame (updates
 * the render scale from the measured frame time). A second
 * `beginFrame` while a frame is in flight, or `renderFrame` on a
 * frame that is not in flight, throws `IllegalStateException`. If
 * the renderer throws, the frame still ends (scale updated, failure
 * counted) and the exception propagates — the caller does not need
 * a separate `endFrame`. With a [SwapchainEyeImages] passed, each
 * eye is acquired before its render and released after (in a
 * `finally`, so a renderer throw still releases); an acquire
 * failure fails the frame the same way a renderer throw does. With
 * a [StereoFrameCopy] passed (which requires a [SwapchainEyeImages]
 * too), the releases are deferred until after the copy: both eyes
 * render first, then the copy lands both eyes' pixels into their
 * acquired images, then both images release — so a copy failure
 * still releases, and a copy never runs against a released image.
 * [renderFrameZeroCopy] is the zero-copy twin: no acquire /
 * release / copy — the renderer's Filament `beginFrame` acquires
 * and its `endFrame` presents, and the acquired indices come back
 * through [ZeroCopyImageIndices] for the caller to submit.
 */
class StereoFrameDriver(
    private val sessionState: () -> XrSessionState,
    private val swapchainWidth: Int,
    private val swapchainHeight: Int,
    private val layout: SwapchainLayout = SwapchainLayout.SIDE_BY_SIDE,
    private val clockNs: () -> Long = System::nanoTime,
) {
    init {
        require(swapchainWidth > 0 && swapchainHeight > 0) {
            "swapchain must be non-empty, was ${swapchainWidth}x$swapchainHeight"
        }
        if (layout == SwapchainLayout.SIDE_BY_SIDE) {
            require(swapchainWidth >= 2) {
                "side-by-side swapchain needs width >= 2, was $swapchainWidth"
            }
        }
    }

    /** Frames fully rendered (both eyes). */
    var framesRendered: Int = 0
        private set

    /** Frames skipped at `beginFrame` (not running or unbuildable pose). */
    var framesSkipped: Int = 0
        private set

    /** Frames where the renderer threw. */
    var framesFailed: Int = 0
        private set

    /** Current render scale (one of [StereoFrameContract.RENDER_SCALES]). */
    var renderScale: Double = StereoFrameContract.RENDER_SCALES[0]
        private set

    private var scaleIndex: Int = 0
    private var comfortableStreak: Int = 0
    private var frameInFlight: StereoFrame? = null
    private var frameStartNs: Long = 0L

    /** The per-eye viewport at the current render scale. */
    fun viewportFor(eye: XrCameraRig.XrEye): StereoViewport {
        val scale = renderScale
        return when (layout) {
            SwapchainLayout.SIDE_BY_SIDE -> {
                val eyeWidth = max(1, ((swapchainWidth / 2) * scale).toInt())
                val eyeHeight = max(1, (swapchainHeight * scale).toInt())
                val x = if (eye == XrCameraRig.XrEye.LEFT) 0 else eyeWidth
                StereoViewport(x, 0, eyeWidth, eyeHeight)
            }
            SwapchainLayout.PER_EYE -> {
                val eyeWidth = max(1, (swapchainWidth * scale).toInt())
                val eyeHeight = max(1, (swapchainHeight * scale).toInt())
                StereoViewport(0, 0, eyeWidth, eyeHeight)
            }
        }
    }

    /**
     * Builds the frame for [pose], or null when the frame is
     * skipped (session not running, or the pose cannot be built).
     * A skipped frame is counted in [framesSkipped]; the renderer
     * is never called for it.
     */
    fun beginFrame(pose: StereoHeadPose): StereoFrame? {
        check(frameInFlight == null) { "beginFrame() while a frame is in flight — render it first" }
        if (sessionState() != XrSessionState.SESSION_RUNNING) {
            framesSkipped++
            return null
        }
        val frame = try {
            buildFrame(pose)
        } catch (e: IllegalArgumentException) {
            framesSkipped++
            return null
        }
        frameInFlight = frame
        frameStartNs = clockNs()
        return frame
    }

    /**
     * Renders [frame]'s eyes LEFT then RIGHT through [renderer],
     * then ends the frame (render scale updated from the measured
     * frame time). Throws `IllegalStateException` when [frame] is
     * not the frame in flight. A renderer throw is counted in
     * [framesFailed] and rethrown; the frame still ends. With a
     * [swapchain], each eye's image is acquired before its render
     * and released after; an acquire failure counts the frame
     * failed and rethrows, and a renderer throw still releases the
     * image it acquired. With a [copy] (which requires a
     * [swapchain]), the copy runs after both eyes render and
     * before either image releases — see [renderFrameWithCopy].
     */
    fun renderFrame(
        frame: StereoFrame,
        renderer: StereoEyeRenderer,
        swapchain: SwapchainEyeImages? = null,
        copy: StereoFrameCopy? = null,
    ) {
        check(frameInFlight === frame) { "renderFrame() requires the frame in flight" }
        try {
            if (copy != null) {
                requireNotNull(swapchain) {
                    "a frame copy needs a swapchain — pass both or neither"
                }
                renderFrameWithCopy(frame, renderer, swapchain, copy)
            } else {
                renderEye(frame, frame.left, renderer, swapchain)
                renderEye(frame, frame.right, renderer, swapchain)
            }
            framesRendered++
        } catch (t: Throwable) {
            framesFailed++
            throw t
        } finally {
            updateScale(clockNs() - frameStartNs)
            frameInFlight = null
        }
    }

    /**
     * The zero-copy path: renders both eyes straight into the XR
     * swapchain images (the renderer owns the Filament Engine on
     * the platform; its `beginFrame` acquires and its `endFrame`
     * presents/releases — no [SwapchainEyeImages] acquire/release
     * and no [StereoFrameCopy] run here). Returns the acquired
     * image index per eye, read from [indices] after each eye
     * renders, for the caller to hand to `xrEndFrame`. Throws
     * `IllegalStateException` when [frame] is not the frame in
     * flight, when an eye rendered but reports no acquired index,
     * or when the renderer throws (counted in [framesFailed], the
     * frame still ends, and the exception propagates — the same
     * discipline as [renderFrame]).
     */
    fun renderFrameZeroCopy(
        frame: StereoFrame,
        renderer: StereoEyeRenderer,
        indices: ZeroCopyImageIndices,
    ): Map<XrCameraRig.XrEye, Int> {
        check(frameInFlight === frame) { "renderFrameZeroCopy() requires the frame in flight" }
        try {
            renderer.renderEye(frame, frame.left)
            val leftIndex = indices.acquiredIndex(XrCameraRig.XrEye.LEFT)
                ?: throw IllegalStateException(
                    "zero-copy LEFT eye rendered but acquired no swapchain image",
                )
            renderer.renderEye(frame, frame.right)
            val rightIndex = indices.acquiredIndex(XrCameraRig.XrEye.RIGHT)
                ?: throw IllegalStateException(
                    "zero-copy RIGHT eye rendered but acquired no swapchain image",
                )
            framesRendered++
            return mapOf(
                XrCameraRig.XrEye.LEFT to leftIndex,
                XrCameraRig.XrEye.RIGHT to rightIndex,
            )
        } catch (t: Throwable) {
            framesFailed++
            throw t
        } finally {
            updateScale(clockNs() - frameStartNs)
            frameInFlight = null
        }
    }

    /**
     * The copy path: acquire the LEFT image, render LEFT, acquire
     * the RIGHT image, render RIGHT, copy both eyes' pixels into
     * their images, then release RIGHT and LEFT (in `finally`, so
     * a render throw, a copy throw, or an acquire failure still
     * releases every image that is out). The copy runs after both
     * renders because the Filament read-back (`readPixels`) only
     * completes once the frame ends — an image released before the
     * copy would be an image the headset never got.
     */
    private fun renderFrameWithCopy(
        frame: StereoFrame,
        renderer: StereoEyeRenderer,
        swapchain: SwapchainEyeImages,
        copy: StereoFrameCopy,
    ) {
        val leftImage = swapchain.acquireEye(XrCameraRig.XrEye.LEFT)
        try {
            renderer.renderEye(frame, frame.left)
            val rightImage = swapchain.acquireEye(XrCameraRig.XrEye.RIGHT)
            try {
                renderer.renderEye(frame, frame.right)
                copy.copyFrame(
                    frame,
                    mapOf(
                        XrCameraRig.XrEye.LEFT to XrSwapchainImage(
                            viewIndexFor(XrCameraRig.XrEye.LEFT), leftImage,
                        ),
                        XrCameraRig.XrEye.RIGHT to XrSwapchainImage(
                            viewIndexFor(XrCameraRig.XrEye.RIGHT), rightImage,
                        ),
                    ),
                )
            } finally {
                swapchain.releaseEye(XrCameraRig.XrEye.RIGHT, rightImage)
            }
        } finally {
            swapchain.releaseEye(XrCameraRig.XrEye.LEFT, leftImage)
        }
    }

    /** The `PRIMARY_STEREO` view order: view 0 is the left eye, view 1 the right. */
    private fun viewIndexFor(eye: XrCameraRig.XrEye): Int = when (eye) {
        XrCameraRig.XrEye.LEFT -> 0
        XrCameraRig.XrEye.RIGHT -> 1
    }

    private fun renderEye(
        frame: StereoFrame,
        eyeFrame: StereoEyeFrame,
        renderer: StereoEyeRenderer,
        swapchain: SwapchainEyeImages?,
    ) {
        if (swapchain == null) {
            renderer.renderEye(frame, eyeFrame)
            return
        }
        val imageIndex = swapchain.acquireEye(eyeFrame.eye)
        try {
            renderer.renderEye(frame, eyeFrame)
        } finally {
            swapchain.releaseEye(eyeFrame.eye, imageIndex)
        }
    }

    private fun buildFrame(pose: StereoHeadPose): StereoFrame {
        require(pose.position.size == 3) { "head position must have 3 components" }
        require(pose.orientation.size == 4) { "head orientation must have 4 components" }
        require(pose.position.all { it.isFinite() } && pose.orientation.all { it.isFinite() }) {
            "non-finite head pose"
        }
        // Degenerate head orientation names no facing (step 551):
        // refused even when per-eye poses stand, never identity.
        val headOrientation = requireNotNull(unitOrientation(pose.orientation)) {
            "degenerate head orientation"
        }
        require(pose.position.all { abs(it) <= Float.MAX_VALUE.toDouble() }) {
            "head position past Float range"
        }
        require(pose.predictedDisplayTimeNs >= 0L) { "predicted display time must be >= 0" }
        val leftPose = pose.leftEyePose
        val rightPose = pose.rightEyePose
        require((leftPose == null) == (rightPose == null)) {
            "per-eye poses must be both present or both absent"
        }
        val left = eyeFrame(XrCameraRig.XrEye.LEFT, pose, headOrientation, leftPose)
        val right = eyeFrame(XrCameraRig.XrEye.RIGHT, pose, headOrientation, rightPose)
        return StereoFrame(left, right, pose.predictedDisplayTimeNs, renderScale)
    }

    /**
     * [orientation] (xyzw) ready for the rig, or null when it
     * names no rotation: wrong size, a non-finite entry, or a
     * norm under the step-543 floor (1e-6, the capture
     * indicator's / panel pointer's floor). The norm is taken
     * by max-component scaling in Double (the step-543
     * pattern), so a huge finite quaternion (1e200) neither
     * overflows its own norm nor the rig's — past the point
     * where the rig's `sqrt(sumOf { it * it })` could overflow,
     * the unit form is handed over instead. At ordinary scale
     * the array passes through untouched and the rig
     * normalises exactly as before, bit-for-bit.
     */
    private fun unitOrientation(orientation: DoubleArray): DoubleArray? {
        if (orientation.size != 4) return null
        if (!orientation.all { it.isFinite() }) return null
        val maxAbs = orientation.maxOf { abs(it) }
        if (maxAbs == 0.0) return null
        val scaled = DoubleArray(4) { orientation[it] / maxAbs }
        val scaledNorm = kotlin.math.sqrt(scaled.sumOf { it * it })
        val norm = maxAbs * scaledNorm
        if (norm < 1e-6) return null
        if (maxAbs <= 1e150) return orientation
        return DoubleArray(4) { scaled[it] / scaledNorm }
    }

    private fun eyeFrame(
        eye: XrCameraRig.XrEye,
        pose: StereoHeadPose,
        headOrientation: DoubleArray,
        eyePose: StereoEyePose?,
    ): StereoEyeFrame {
        val view = if (eyePose != null) {
            require(eyePose.position.size == 3) { "eye position must have 3 components" }
            require(eyePose.orientation.size == 4) { "eye orientation must have 4 components" }
            require(eyePose.position.all { it.isFinite() } && eyePose.orientation.all { it.isFinite() }) {
                "non-finite eye pose"
            }
            val eyeOrientation = requireNotNull(unitOrientation(eyePose.orientation)) {
                "degenerate eye orientation"
            }
            require(eyePose.position.all { abs(it) <= Float.MAX_VALUE.toDouble() }) {
                "eye position past Float range"
            }
            // Runtime per-eye pose, verbatim: the runtime already
            // applied the wearer's IPD. forward/up come from the
            // rig's own rotateVector — no second math here.
            val forward = XrCameraRig.rotateVector(eyeOrientation, doubleArrayOf(1.0, 0.0, 0.0))
            val up = XrCameraRig.rotateVector(eyeOrientation, doubleArrayOf(0.0, 0.0, 1.0))
            val target = DoubleArray(3) { eyePose.position[it] + forward[it] }
            XrCameraRig.EyeView(eyePose.position.copyOf(), target, up)
        } else {
            // No runtime per-eye poses: the rig's IPD fallback.
            XrCameraRig.eyeView(pose.position, headOrientation, eye)
        }
        // The built view rides Filament's Float lookAt: every
        // component finite and inside Float range (step 551).
        val floatMax = Float.MAX_VALUE.toDouble()
        require(
            view.eye.all { it.isFinite() && abs(it) <= floatMax } &&
                view.target.all { it.isFinite() && abs(it) <= floatMax } &&
                view.up.all { it.isFinite() && abs(it) <= floatMax },
        ) {
            "eye view past Float range"
        }
        val fov = if (eye == XrCameraRig.XrEye.LEFT) pose.leftFov else pose.rightFov
        // Ordered angles inside (-90°, 90°) (step 551): the
        // rig's tan() wraps past 90°, so its non-empty check
        // alone passed a pair of past-90° angles as a backwards
        // frustum, and an inverted pair only by tan's sign.
        val halfPi = Math.PI / 2.0
        require(
            fov.angleLeft.isFinite() && fov.angleRight.isFinite() &&
                fov.angleUp.isFinite() && fov.angleDown.isFinite() &&
                fov.angleLeft < fov.angleRight &&
                fov.angleDown < fov.angleUp &&
                fov.angleLeft > -halfPi && fov.angleRight < halfPi &&
                fov.angleDown > -halfPi && fov.angleUp < halfPi,
        ) {
            "invalid FOV"
        }
        val projection = XrCameraRig.fovToProjection(
            fov, StereoFrameContract.NEAR_METERS, StereoFrameContract.FAR_METERS,
        )
        // The projection must recover to Float-range planes
        // (step 550's verdict) here, at the boundary, so the
        // renderer never meets a frustum it must refuse.
        StereoFrustum.fromProjection(
            projection,
            StereoFrameContract.NEAR_METERS,
            StereoFrameContract.FAR_METERS,
        )
        return StereoEyeFrame(eye, view, projection, viewportFor(eye))
    }

    private fun updateScale(frameNs: Long) {
        val budget = StereoFrameContract.FRAME_BUDGET_NS
        val scales = StereoFrameContract.RENDER_SCALES
        if (frameNs > budget) {
            if (scaleIndex < scales.lastIndex) {
                scaleIndex++
                renderScale = scales[scaleIndex]
            }
            comfortableStreak = 0
        } else if (frameNs < (budget * StereoFrameContract.COMFORTABLE_FRACTION).toLong()) {
            comfortableStreak++
            if (comfortableStreak >= StereoFrameContract.SCALE_UP_STREAK && scaleIndex > 0) {
                scaleIndex--
                renderScale = scales[scaleIndex]
                comfortableStreak = 0
            }
        } else {
            comfortableStreak = 0
        }
    }
}
