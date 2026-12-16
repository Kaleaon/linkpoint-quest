package app.linkpoint.quest.render

import app.linkpoint.core.xr.XrCameraRig
import app.linkpoint.viewer.world.Geometry
import app.linkpoint.quest.xr.StereoEyeFrame
import app.linkpoint.quest.xr.StereoEyeRenderer
import app.linkpoint.quest.xr.StereoFrame
import app.linkpoint.quest.xr.StereoFrameContract
import app.linkpoint.quest.xr.StereoFrustum
import app.linkpoint.quest.xr.SwapchainLayout
import app.linkpoint.quest.xr.ZeroCopyImageIndices
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.Fence
import com.google.android.filament.PixelBufferDescriptor
import com.google.android.filament.RenderTarget
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.SwapChain
import com.google.android.filament.Texture
import com.google.android.filament.View
import com.google.android.filament.Viewport
import java.nio.ByteBuffer

/**
 * The world scene the renderer draws, behind a seam.
 *
 * The flat world's scene ([WorldRenderer]'s scene in the Android
 * trunk) is app-level code the shell has not vendored yet — it owns
 * the scene store, materials, terrain, and environment sync. This
 * seam is the hook it plugs into: the renderer owns the Filament
 * engine, cameras, views, and offscreen targets, and the scene
 * implementation owns the [Scene] and its per-frame update. The
 * world sync lands behind this interface ([SyncedWorldScene] —
 * docs/M2-WORLD-SYNC.md) and the renderer does not change.
 */
interface FilamentWorldScene {
    /** The Filament scene the renderer's views draw. */
    val scene: Scene

    /**
     * Per-frame world update, before the eye's render: sync
     * objects, terrain, and environment from the session. [dtSeconds]
     * is the clamped frame delta (as the flat world computes it);
     * [nowNanos] is the frame time; [headPosition] is the LEFT eye
     * position — the camera the sync culls from, as the trunk
     * culls from its camera position. It is a `DoubleArray`
     * because the rig's lookAt triples are doubles; the sync
     * itself works in the scene types' floats.
     * [pixelAngle] is the vertical angle one viewport
     * pixel subtends for the left eye (M6 step 397,
     * derived from its projection + viewport height by
     * [waterPixelAngle]), or null when that cannot be
     * answered — the water plane then does not draw.
     */
    fun update(
        dtSeconds: Float,
        nowNanos: Long,
        headPosition: DoubleArray,
        pixelAngle: Float?,
    )

    /** Tears the scene's own resources down (not the engine). */
    fun destroy()
}

/**
 * The M2 Filament renderer: implements [StereoEyeRenderer] — one
 * Filament camera per eye from the driver's `EyeView` + projection,
 * rendering the world scene into Filament-owned offscreen render
 * targets.
 *
 * What it is: the stereo render core. The engine runs the Vulkan
 * backend (the OpenXR session is Vulkan-bound, so the flat world's
 * OpenGL engine is not reused — see docs/M2-FILAMENT.md). Each eye
 * gets its own `Camera` + `View`; the camera's `lookAt` is the
 * driver's `EyeView` triple verbatim and its projection is the
 * driver's matrix recovered through [StereoFrustum] — no
 * re-derived constants, no invented poses. The views render into
 * per-eye offscreen targets (Filament-owned colour + depth
 * textures at the swapchain size, viewports from the driver's
 * scaled viewport), driven through a headless `SwapChain` (the
 * width/height `createSwapChain` — there is no window in VR).
 * Post-processing is off, as in the flat world (its materials
 * already output display-ready colour).
 *
 * What it is NOT (yet): pixels in the headset. Filament 1.81.0
 * documents no Vulkan path for rendering into a runtime-owned
 * `VkImage` — `Texture.Builder.importTexture` documents OpenGL
 * and Metal only, and `Texture.setExternalImage` takes a platform
 * external image (`AHardwareBuffer` on Android), not a raw
 * `VkImage` — so the copy mode draws into its own targets and the
 * copy step ([EyeCopyPipeline]) lands the pixels in the acquired
 * swapchain images: each eye's target is read back with
 * `Renderer.readPixels` (which is why the colour textures carry
 * `BLIT_SRC` usage) and the copy uploads the bytes natively. The
 * zero-copy mode ([ZeroCopySession], docs/M2-ZEROCOPY-PART2.md)
 * removes the middleman: the Engine runs on the XR session's
 * Vulkan device (the native `XrVulkanPlatform`) and each eye
 * renders straight into the runtime's swapchain image — the
 * platform's `beginFrame` acquires it and `endFrame` presents /
 * releases it. The headset still shows nothing until the frame
 * loop drives this renderer per frame — the loop is the next M2 step.
 *
 * Read-back discipline: with [readbackEnabled] each eye's render
 * is followed (inside the Filament frame, after `render()` and
 * before `endFrame()`) by a `readPixels` into that eye's direct
 * ByteBuffer — the no-callback descriptor, because a [Fence]
 * waits for the read-back instead (the `readPixels` javadoc
 * blesses exactly that). [finishFrame] ends the wait and hands
 * the pixels to the copy pipeline, LEFT then RIGHT. A read-back
 * left pending by a failed frame is drained before the next
 * `readPixels` into the same buffer, so a buffer is never
 * re-read while the previous read-back still owns it.
 * `readPixels` is documented for debugging and testing and "will
 * impact performance significantly" — the copy mode is the
 * interim path; the zero-copy mode replaces it (docs/M2-COPY.md).
 *
 * Frame discipline: the driver renders LEFT then RIGHT, every
 * frame. In copy mode the LEFT eye opens the Filament frame
 * (`beginFrame` on the headless swapchain); the RIGHT eye
 * renders, then closes it (`endFrame`). In zero-copy mode each
 * eye is its own Filament frame: `beginFrame` on that eye's XR
 * swapchain, render, `endFrame` — the platform acquires in
 * `beginFrame` and presents / releases in `endFrame`. If a
 * `beginFrame` returns false (no frame — e.g. the swapchain is
 * gone) the eye is skipped and counted, never rendered into a
 * frame that never began. If an eye's render throws, the open
 * Filament frame is closed before the exception propagates, so the
 * next frame starts clean. The renderer is single-threaded: the
 * frame loop (next M2 step) calls it from one thread only.
 *
 * Lifecycle: create after the swapchains are created, destroy
 * when leaving VR (before the native detach is fine — the
 * targets are Filament-owned and never touch the runtime's
 * images; in zero-copy mode the eye SwapChains are destroyed
 * here and the Engine before the platform, which the activity
 * owns and destroys after the renderer). `destroy()` is
 * idempotent. Everything is UNVERIFIED-ON-DEVICE until a real
 * Quest runs it.
 *
 * The engine is created here in copy mode (Vulkan) and the world
 * scene is built from [worldSceneFactory] against that engine —
 * the caller never holds an engine of its own, so there is one
 * owner and one teardown order. In zero-copy mode the Engine
 * comes from [zeroCopy] (built on the XR platform — see
 * [ZeroCopySession]) and the renderer owns it the same way: the
 * scene is still built from [worldSceneFactory] against it.
 */
/**
 * The zero-copy session the renderer draws straight into: the
 * Java Engine built on the XR Vulkan platform (the native
 * `XrVulkanPlatform` — see
 * [app.linkpoint.quest.xr.NativeXrFilamentEngine]), one Filament
 * SwapChain per eye (created on that Engine for the XR swapchain
 * handles), and the acquired-index source (the platform's last
 * acquired image index per eye, for the frame loop's `xrEndFrame`
 * layer). The renderer owns the Engine and the SwapChains once
 * constructed — [FilamentStereoRenderer.destroy] tears them down —
 * and never touches the platform: the activity owns that, and
 * destroys it after the renderer (an Engine must never outlive
 * its platform). See docs/M2-ZEROCOPY-PART2.md.
 */
data class ZeroCopySession(
    val engine: Engine,
    val leftSwapChain: SwapChain,
    val rightSwapChain: SwapChain,
    /** The platform's last acquired image index for the eye, null when none. */
    val acquiredIndex: (XrCameraRig.XrEye) -> Int?,
)

class FilamentStereoRenderer(
    worldSceneFactory: (Engine) -> FilamentWorldScene,
    swapchainWidth: Int,
    swapchainHeight: Int,
    private val layout: SwapchainLayout = SwapchainLayout.PER_EYE,
    private val readbackEnabled: Boolean = false,
    private val zeroCopy: ZeroCopySession? = null,
) : StereoEyeRenderer, EyeReadbackSource, ZeroCopyImageIndices {

    // Validated first: every field below assumes non-empty sizes,
    // and the per-eye target size (half the width for
    // SIDE_BY_SIDE, the whole image for PER_EYE). This runs before
    // the engine is created, so a bad size fails here, never
    // inside a Filament call. Zero-copy renders straight into the
    // swapchain images, so there is nothing to read back.
    init {
        require(zeroCopy == null || !readbackEnabled) {
            "zero-copy renders straight into the swapchain images — read-back has nothing to read"
        }
    }

    private val eyeTargetSize: Pair<Int, Int> = run {
        require(swapchainWidth > 0 && swapchainHeight > 0) {
            "swapchain must be non-empty, was ${swapchainWidth}x$swapchainHeight"
        }
        if (layout == SwapchainLayout.SIDE_BY_SIDE) {
            require(swapchainWidth >= 2) {
                "side-by-side swapchain needs width >= 2, was $swapchainWidth"
            }
        }
        when (layout) {
            SwapchainLayout.SIDE_BY_SIDE -> (swapchainWidth / 2) to swapchainHeight
            SwapchainLayout.PER_EYE -> swapchainWidth to swapchainHeight
        }
    }

    private val engine: Engine =
        zeroCopy?.engine ?: Engine.create(Engine.Backend.VULKAN)
    private val worldScene: FilamentWorldScene = worldSceneFactory(engine)
    private val renderer: Renderer = engine.createRenderer()
    // Copy mode only: the headless swapchain the Filament frame
    // opens on. Zero-copy mode has no headless swapchain — each
    // eye opens its own Filament frame on its XR swapchain.
    private val headlessSwapChain: SwapChain? =
        if (zeroCopy == null) engine.createSwapChain(swapchainWidth, swapchainHeight, 0L) else null

    // One camera + view per eye. The scene is the world's; the
    // views share it (two views, one scene — the same scene the
    // flat world renders, presented twice).
    private val leftCameraEntity = utilsEntityCreate()
    private val rightCameraEntity = utilsEntityCreate()
    private val leftCamera: Camera = engine.createCamera(leftCameraEntity)
    private val rightCamera: Camera = engine.createCamera(rightCameraEntity)
    private val leftView: View = engine.createView()
    private val rightView: View = engine.createView()

    // Per-eye offscreen targets, sized at the full swapchain size
    // for the eye's region. The driver's scaled viewport clips the
    // render inside the target when the render scale drops.
    // Copy mode only: zero-copy renders straight into the XR
    // swapchain images, so there are no targets to build.
    private val leftTarget: EyeTarget? =
        if (zeroCopy == null) EyeTarget(engine, eyeTargetSize.first, eyeTargetSize.second) else null
    private val rightTarget: EyeTarget? =
        if (zeroCopy == null) EyeTarget(engine, eyeTargetSize.first, eyeTargetSize.second) else null

    // Per-eye read-back buffers, one direct ByteBuffer each (RGBA8,
    // width * height * 4 bytes), allocated once and reused across
    // frames — only when the copy step is wired in. A buffer is
    // handed to the copy pipeline by finishFrame after the Fence
    // wait, so it is free again by the next frame's readPixels.
    private val leftPixels: ByteBuffer? =
        if (readbackEnabled) ByteBuffer.allocateDirect(eyeTargetSize.first * eyeTargetSize.second * 4) else null
    private val rightPixels: ByteBuffer? =
        if (readbackEnabled) ByteBuffer.allocateDirect(eyeTargetSize.first * eyeTargetSize.second * 4) else null

    // Whether a read-back is still in flight for the eye (issued
    // by renderEye, cleared by the Fence wait in finishFrame).
    private var leftReadbackPending: Boolean = false
    private var rightReadbackPending: Boolean = false

    init {
        for ((view, camera) in listOf(leftView to leftCamera, rightView to rightCamera)) {
            view.scene = worldScene.scene
            view.camera = camera
            view.isPostProcessingEnabled = false
        }
    }

    /** Eyes fully rendered (both eyes of a frame count as two). */
    var eyesRendered: Int = 0
        private set

    /** Eyes skipped because `beginFrame` opened no Filament frame. */
    var eyesSkipped: Int = 0
        private set

    /** Eyes whose render threw. */
    var eyesFailed: Int = 0
        private set

    /** Whether the renderer has been destroyed. */
    var destroyed: Boolean = false
        private set

    /** Whether this renderer draws straight into the XR swapchain images (zero-copy mode). */
    val isZeroCopy: Boolean get() = zeroCopy != null

    private var filamentFrameOpen: Boolean = false
    private var lastFrameNanos: Long = 0L

    // Zero-copy only: the image index the platform acquired for
    // each eye's swapchain in the last renderEye (recorded right
    // after beginFrame — the acquire happens inside it). The
    // frame loop reads these for the xrEndFrame layer; null when
    // the eye has not rendered (or its beginFrame opened no
    // frame) since construction. A stale index is never served:
    // renderEye clears the eye's slot before its beginFrame, so
    // a failed beginFrame leaves null, not the previous frame's
    // index.
    private var lastAcquiredLeft: Int? = null
    private var lastAcquiredRight: Int? = null

    override fun acquiredIndex(eye: XrCameraRig.XrEye): Int? =
        if (eye == XrCameraRig.XrEye.LEFT) lastAcquiredLeft else lastAcquiredRight

    override fun renderEye(frame: StereoFrame, eyeFrame: StereoEyeFrame) {
        check(!destroyed) { "FilamentStereoRenderer is destroyed — create a new one" }
        val isLeft = eyeFrame.eye == XrCameraRig.XrEye.LEFT
        val view = if (isLeft) leftView else rightView
        val camera = if (isLeft) leftCamera else rightCamera
        if (zeroCopy != null) {
            renderEyeZeroCopy(frame, eyeFrame, isLeft, view, camera)
            return
        }
        val target = if (isLeft) leftTarget!! else rightTarget!!
        try {
            if (isLeft) {
                // A previous frame's LEFT render may have thrown
                // after opening the frame — close it before opening
                // a new one, so frames never stack.
                if (filamentFrameOpen) {
                    renderer.endFrame()
                    filamentFrameOpen = false
                }
                filamentFrameOpen = renderer.beginFrame(
                    headlessSwapChain!!, frame.predictedDisplayTimeNs,
                )
                if (!filamentFrameOpen) {
                    eyesSkipped++
                    return
                }
            } else if (!filamentFrameOpen) {
                // The LEFT eye's beginFrame failed: there is no
                // frame to render the RIGHT eye into.
                eyesSkipped++
                return
            }
            setupCamera(camera, eyeFrame)
            view.viewport = Viewport(
                eyeFrame.viewport.x, eyeFrame.viewport.y,
                eyeFrame.viewport.width, eyeFrame.viewport.height,
            )
            view.renderTarget = target.renderTarget
            // The world sync is per-frame work, so it runs once —
            // on the LEFT eye, the first eye of the frame — not
            // once per eye. The head position is the LEFT eye's:
            // the camera the sync culls from.
            if (isLeft) {
                val nowNanos = frame.predictedDisplayTimeNs
                val dt = if (nowNanos == 0L || lastFrameNanos == 0L) 0.016f
                else ((nowNanos - lastFrameNanos) / 1e9f).coerceIn(0f, 0.1f)
                if (nowNanos != 0L) lastFrameNanos = nowNanos
                worldScene.update(
                    dt, nowNanos, eyeFrame.view.eye,
                    waterPixelAngle(
                        eyeFrame.projection,
                        eyeFrame.viewport.height,
                    ),
                )
            }
            renderer.render(view)
            if (readbackEnabled) {
                issueReadback(isLeft, target)
            }
            eyesRendered++
        } catch (t: Throwable) {
            eyesFailed++
            throw t
        } finally {
            if (!isLeft && filamentFrameOpen) {
                renderer.endFrame()
                filamentFrameOpen = false
            }
        }
    }

    /**
     * One eye's render in zero-copy mode: the eye is its own
     * Filament frame on its XR swapchain. `beginFrame` acquires
     * the runtime's image through the platform (and records the
     * index, read right after so the frame loop can submit the
     * layer); the view draws straight into it — no render target
     * is set (it stays null, the Filament default for "render
     * into the swapchain") — and `endFrame` presents / releases
     * it. A `beginFrame` that opens no frame skips the eye; a
     * render throw still ends the frame (presenting / releasing
     * the acquired image, so the swapchain never wedges) before
     * the exception propagates. The world sync runs once per
     * frame, on the LEFT eye, exactly like copy mode.
     */
    private fun renderEyeZeroCopy(
        frame: StereoFrame,
        eyeFrame: StereoEyeFrame,
        isLeft: Boolean,
        view: View,
        camera: Camera,
    ) {
        val session = zeroCopy!!
        val eye = eyeFrame.eye
        val swapChain = if (isLeft) session.leftSwapChain else session.rightSwapChain
        // Clear the slot first: a failed beginFrame leaves null,
        // never the previous frame's index.
        if (isLeft) lastAcquiredLeft = null else lastAcquiredRight = null
        try {
            filamentFrameOpen = renderer.beginFrame(swapChain, frame.predictedDisplayTimeNs)
            if (!filamentFrameOpen) {
                eyesSkipped++
                return
            }
            val acquired = session.acquiredIndex(eye)
            if (isLeft) lastAcquiredLeft = acquired else lastAcquiredRight = acquired
            setupCamera(camera, eyeFrame)
            view.viewport = Viewport(
                eyeFrame.viewport.x, eyeFrame.viewport.y,
                eyeFrame.viewport.width, eyeFrame.viewport.height,
            )
            // No render target: the view draws into the swapchain
            // beginFrame opened (see the class doc).
            if (isLeft) {
                val nowNanos = frame.predictedDisplayTimeNs
                val dt = if (nowNanos == 0L || lastFrameNanos == 0L) 0.016f
                else ((nowNanos - lastFrameNanos) / 1e9f).coerceIn(0f, 0.1f)
                if (nowNanos != 0L) lastFrameNanos = nowNanos
                worldScene.update(
                    dt, nowNanos, eyeFrame.view.eye,
                    waterPixelAngle(
                        eyeFrame.projection,
                        eyeFrame.viewport.height,
                    ),
                )
            }
            renderer.render(view)
            eyesRendered++
        } catch (t: Throwable) {
            eyesFailed++
            throw t
        } finally {
            if (filamentFrameOpen) {
                renderer.endFrame()
                filamentFrameOpen = false
            }
        }
    }

    /**
     * Sets one eye's camera from the driver's frame: `lookAt` is
     * the `EyeView` triple verbatim (the rig's convention — eye,
     * target, up — is exactly what Filament's `lookAt` takes), and
     * the projection is the driver's matrix recovered through
     * [StereoFrustum] into Filament's asymmetric
     * `setProjection(PERSPECTIVE, left, right, bottom, top, near,
     * far)` — the Java overload's plane order, verified against
     * Filament 1.81.0's `Camera.java`.
     */
    private fun setupCamera(camera: Camera, eyeFrame: StereoEyeFrame) {
        val v = eyeFrame.view
        camera.lookAt(
            v.eye[0], v.eye[1], v.eye[2],
            v.target[0], v.target[1], v.target[2],
            v.up[0], v.up[1], v.up[2],
        )
        val planes = StereoFrustum.fromProjection(
            eyeFrame.projection,
            StereoFrameContract.NEAR_METERS,
            StereoFrameContract.FAR_METERS,
        )
        camera.setProjection(
            Camera.Projection.PERSPECTIVE,
            planes.left, planes.right, planes.bottom, planes.top,
            StereoFrameContract.NEAR_METERS,
            StereoFrameContract.FAR_METERS,
        )
    }

    /**
     * Issues one eye's read-back, inside the Filament frame (after
     * `render()`, before `endFrame()` — the `readPixels` contract).
     * The no-callback descriptor: the Fence in [finishFrame] waits
     * for the read-back instead of a main-thread callback (the
     * javadoc blesses exactly that). A read-back left pending by a
     * failed frame is drained first, so this eye's buffer is never
     * re-read while the previous read-back still owns it.
     */
    private fun issueReadback(isLeft: Boolean, target: EyeTarget) {
        if (if (isLeft) leftReadbackPending else rightReadbackPending) {
            waitForReadbacks()
        }
        val buffer = if (isLeft) leftPixels!! else rightPixels!!
        buffer.rewind()
        renderer.readPixels(
            target.renderTarget, 0, 0,
            eyeTargetSize.first, eyeTargetSize.second,
            // The top-level PixelBufferDescriptor, not the nested
            // Texture.PixelBufferDescriptor — the nested class is
            // deprecated in Filament 1.81.0 ("use
            // com.google.android.filament.PixelBufferDescriptor").
            PixelBufferDescriptor(buffer, Texture.Format.RGBA, Texture.Type.UBYTE),
        )
        if (isLeft) leftReadbackPending = true else rightReadbackPending = true
    }

    /**
     * Waits for every pending read-back (Fence, FLUSH, bounded at
     * [READBACK_WAIT_NS]). No-op when nothing is pending. Throws
     * on a fence timeout or error: the pixels are not ready, so
     * there is nothing honest to copy — and the pending flags stay
     * set, so the next frame drains the stale read-back before
     * issuing a new one.
     */
    private fun waitForReadbacks() {
        if (!leftReadbackPending && !rightReadbackPending) return
        val fence = engine.createFence()
        try {
            when (val status = fence.wait(Fence.Mode.FLUSH, READBACK_WAIT_NS)) {
                Fence.FenceStatus.CONDITION_SATISFIED -> Unit
                Fence.FenceStatus.TIMEOUT_EXPIRED -> throw IllegalStateException(
                    "Filament read-back fence timed out after ${READBACK_WAIT_NS / 1_000_000} ms",
                )
                Fence.FenceStatus.ERROR -> throw IllegalStateException(
                    "Filament read-back fence errored",
                )
            }
        } finally {
            engine.destroyFence(fence)
        }
        leftReadbackPending = false
        rightReadbackPending = false
    }

    /**
     * Ends the frame's read-backs and hands each eye's pixels to
     * the copy pipeline (LEFT then RIGHT). Returns true when at
     * least one eye's pixels were delivered, false when the frame
     * rendered nothing to copy. Requires [readbackEnabled].
     */
    override fun finishFrame(
        onEyePixels: (XrCameraRig.XrEye, ByteBuffer, Int, Int) -> Unit,
    ): Boolean {
        check(!destroyed) { "FilamentStereoRenderer is destroyed — create a new one" }
        check(readbackEnabled) {
            "read-back is not enabled on this renderer — construct it with readbackEnabled = true"
        }
        val leftPending = leftReadbackPending
        val rightPending = rightReadbackPending
        if (!leftPending && !rightPending) return false
        waitForReadbacks()
        var delivered = false
        if (leftPending) {
            leftPixels!!.rewind()
            onEyePixels(
                XrCameraRig.XrEye.LEFT, leftPixels,
                eyeTargetSize.first, eyeTargetSize.second,
            )
            delivered = true
        }
        if (rightPending) {
            rightPixels!!.rewind()
            onEyePixels(
                XrCameraRig.XrEye.RIGHT, rightPixels,
                eyeTargetSize.first, eyeTargetSize.second,
            )
            delivered = true
        }
        return delivered
    }

    /** Tears everything down, in reverse creation order. Idempotent. */
    fun destroy() {
        if (destroyed) return
        destroyed = true
        if (filamentFrameOpen) {
            try {
                renderer.endFrame()
            } catch (_: Throwable) {
                // Ending a half-built frame must not hide the teardown.
            }
            filamentFrameOpen = false
        }
        // A read-back still in flight owns its target's texture —
        // drain it before the targets are destroyed, so teardown
        // never pulls a texture out from under a pending read-back.
        // A wait failure here must not hide the teardown either.
        // (Zero-copy mode never issues read-backs; the wait is a
        // no-op there.)
        try {
            waitForReadbacks()
        } catch (_: Throwable) {
        }
        // Zero-copy owns no offscreen targets and no headless
        // swapchain: the eye SwapChains go first (they belong to
        // this Engine), then the views / cameras / scene /
        // renderer, then the Engine itself — which must die before
        // the platform (the activity destroys the platform after
        // the renderer).
        if (zeroCopy != null) {
            engine.destroySwapChain(zeroCopy.leftSwapChain)
            engine.destroySwapChain(zeroCopy.rightSwapChain)
        } else {
            leftTarget?.destroy(engine)
            rightTarget?.destroy(engine)
        }
        engine.destroyView(leftView)
        engine.destroyView(rightView)
        engine.destroyCameraComponent(leftCameraEntity)
        engine.destroyCameraComponent(rightCameraEntity)
        com.google.android.filament.EntityManager.get().destroy(leftCameraEntity)
        com.google.android.filament.EntityManager.get().destroy(rightCameraEntity)
        worldScene.destroy()
        engine.destroyRenderer(renderer)
        if (zeroCopy == null) {
            engine.destroySwapChain(headlessSwapChain!!)
        }
        engine.flushAndWait()
        engine.destroy()
        // No upload can run after the Engine is gone: release the
        // pooled native scratch slabs Geometry.packVertices kept
        // across mesh / skin updates (docs/M3-RENDER-CORE.md).
        Geometry.releaseScratchBuffers()
    }

    private fun utilsEntityCreate(): Int =
        com.google.android.filament.EntityManager.get().create()

    /**
     * One eye's offscreen target: a Filament-owned colour texture
     * (sRGB 8-bit RGBA — the runtime's preferred swapchain format,
     * `VK_FORMAT_R8G8B8A8_SRGB` = 43) plus a depth texture, bound
     * as a render target. The runtime's second-choice format
     * (`VK_FORMAT_B8G8R8A8_SRGB` = 50) has no Filament
     * `InternalFormat` — the native copy step converts on the way
     * into the runtime's image (docs/M2-FILAMENT.md). The colour
     * texture also carries `BLIT_SRC`: `Renderer.readPixels`
     * requires it on the texture backing a render target's colour
     * attachment (Filament 1.81.0 `Renderer.java`).
     */
    private class EyeTarget(engine: Engine, width: Int, height: Int) {
        private val color: Texture = Texture.Builder()
            .width(width).height(height).levels(1)
            .sampler(Texture.Sampler.SAMPLER_2D)
            .format(Texture.InternalFormat.SRGB8_A8)
            .usage(Texture.Usage.COLOR_ATTACHMENT or Texture.Usage.BLIT_SRC)
            .build(engine)
        private val depth: Texture = Texture.Builder()
            .width(width).height(height).levels(1)
            .sampler(Texture.Sampler.SAMPLER_2D)
            .format(Texture.InternalFormat.DEPTH24)
            .usage(Texture.Usage.DEPTH_ATTACHMENT)
            .build(engine)
        val renderTarget: RenderTarget = RenderTarget.Builder()
            .texture(RenderTarget.AttachmentPoint.COLOR, color)
            .texture(RenderTarget.AttachmentPoint.DEPTH, depth)
            .build(engine)

        fun destroy(engine: Engine) {
            engine.destroyRenderTarget(renderTarget)
            engine.destroyTexture(color)
            engine.destroyTexture(depth)
        }
    }

    companion object {
        /** The bounded Fence wait for a frame's read-backs (100 ms). */
        private const val READBACK_WAIT_NS: Long = 100_000_000L
    }
}
