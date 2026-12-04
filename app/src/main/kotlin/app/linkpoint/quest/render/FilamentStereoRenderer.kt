package app.linkpoint.quest.render

import app.linkpoint.core.xr.XrCameraRig
import app.linkpoint.quest.xr.StereoEyeFrame
import app.linkpoint.quest.xr.StereoEyeRenderer
import app.linkpoint.quest.xr.StereoFrame
import app.linkpoint.quest.xr.StereoFrameContract
import app.linkpoint.quest.xr.StereoFrustum
import app.linkpoint.quest.xr.SwapchainLayout
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.RenderTarget
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.SwapChain
import com.google.android.filament.Texture
import com.google.android.filament.View
import com.google.android.filament.Viewport

/**
 * The world scene the renderer draws, behind a seam.
 *
 * The flat world's scene ([WorldRenderer]'s scene in the Android
 * trunk) is app-level code the shell has not vendored yet — it owns
 * the scene store, materials, terrain, and environment sync. This
 * seam is the hook it plugs into: the renderer owns the Filament
 * engine, cameras, views, and offscreen targets, and the scene
 * implementation owns the [Scene] and its per-frame update. When
 * the world sync is vendored, it lands behind this interface and
 * the renderer does not change. Until then
 * [SkyboxWorldScene] supplies the flat world's sky and nothing
 * else — an honest placeholder, never a fake world.
 */
interface FilamentWorldScene {
    /** The Filament scene the renderer's views draw. */
    val scene: Scene

    /**
     * Per-frame world update, before the eye's render: sync
     * objects, terrain, and environment from the session. [dtSeconds]
     * is the clamped frame delta (as the flat world computes it);
     * [nowNanos] is the frame time.
     */
    fun update(dtSeconds: Float, nowNanos: Long)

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
 * `VkImage` — so the renderer draws into its own targets and a
 * native copy step (the next M2 item, using the image handles the
 * swapchain module now exposes) lands the pixels in the acquired
 * swapchain image. The renderer never claims the headset shows
 * anything until that copy lands and a Quest runs it.
 *
 * Frame discipline: the driver renders LEFT then RIGHT, every
 * frame. The LEFT eye opens the Filament frame (`beginFrame` on
 * the headless swapchain); the RIGHT eye renders, then closes it
 * (`endFrame`). If a `beginFrame` returns false (no frame — e.g.
 * the swapchain is gone) the eye is skipped and counted, never
 * rendered into a frame that never began. If an eye's render
 * throws, the open Filament frame is closed before the exception
 * propagates, so the next frame starts clean. The renderer is
 * single-threaded: the frame loop (next M2 step) calls it from
 * one thread only.
 *
 * Lifecycle: create after the swapchains are created, destroy
 * when leaving VR (before the native detach is fine — the
 * targets are Filament-owned and never touch the runtime's
 * images). `destroy()` is idempotent. Everything is
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 *
 * The engine is created here (Vulkan) and the world scene is built
 * from [worldSceneFactory] against that engine — the caller never
 * holds an engine of its own, so there is one owner and one
 * teardown order.
 */
class FilamentStereoRenderer(
    worldSceneFactory: (Engine) -> FilamentWorldScene,
    swapchainWidth: Int,
    swapchainHeight: Int,
    private val layout: SwapchainLayout = SwapchainLayout.PER_EYE,
) : StereoEyeRenderer {

    // Validated first: every field below assumes non-empty sizes,
    // and the per-eye target size (half the width for
    // SIDE_BY_SIDE, the whole image for PER_EYE). This runs before
    // the engine is created, so a bad size fails here, never
    // inside a Filament call.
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

    private val engine: Engine = Engine.create(Engine.Backend.VULKAN)
    private val worldScene: FilamentWorldScene = worldSceneFactory(engine)
    private val renderer: Renderer = engine.createRenderer()
    private val headlessSwapChain: SwapChain =
        engine.createSwapChain(swapchainWidth, swapchainHeight, 0L)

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
    private val leftTarget = EyeTarget(engine, eyeTargetSize.first, eyeTargetSize.second)
    private val rightTarget = EyeTarget(engine, eyeTargetSize.first, eyeTargetSize.second)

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

    private var filamentFrameOpen: Boolean = false
    private var lastFrameNanos: Long = 0L

    override fun renderEye(frame: StereoFrame, eyeFrame: StereoEyeFrame) {
        check(!destroyed) { "FilamentStereoRenderer is destroyed — create a new one" }
        val isLeft = eyeFrame.eye == XrCameraRig.XrEye.LEFT
        val view = if (isLeft) leftView else rightView
        val camera = if (isLeft) leftCamera else rightCamera
        val target = if (isLeft) leftTarget else rightTarget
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
                    headlessSwapChain, frame.predictedDisplayTimeNs,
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
            // once per eye.
            if (isLeft) {
                val nowNanos = frame.predictedDisplayTimeNs
                val dt = if (nowNanos == 0L || lastFrameNanos == 0L) 0.016f
                else ((nowNanos - lastFrameNanos) / 1e9f).coerceIn(0f, 0.1f)
                if (nowNanos != 0L) lastFrameNanos = nowNanos
                worldScene.update(dt, nowNanos)
            }
            renderer.render(view)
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
        leftTarget.destroy(engine)
        rightTarget.destroy(engine)
        engine.destroyView(leftView)
        engine.destroyView(rightView)
        engine.destroyCameraComponent(leftCameraEntity)
        engine.destroyCameraComponent(rightCameraEntity)
        com.google.android.filament.EntityManager.get().destroy(leftCameraEntity)
        com.google.android.filament.EntityManager.get().destroy(rightCameraEntity)
        worldScene.destroy()
        engine.destroyRenderer(renderer)
        engine.destroySwapChain(headlessSwapChain)
        engine.flushAndWait()
        engine.destroy()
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
     * into the runtime's image (docs/M2-FILAMENT.md).
     */
    private class EyeTarget(engine: Engine, width: Int, height: Int) {
        private val color: Texture = Texture.Builder()
            .width(width).height(height).levels(1)
            .sampler(Texture.Sampler.SAMPLER_2D)
            .format(Texture.InternalFormat.SRGB8_A8)
            .usage(Texture.Usage.COLOR_ATTACHMENT)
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
}
