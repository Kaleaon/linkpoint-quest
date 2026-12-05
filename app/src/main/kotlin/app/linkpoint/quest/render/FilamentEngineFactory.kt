package app.linkpoint.quest.render

import com.google.android.filament.Engine

/**
 * Wraps a native `filament::Engine*` (created by the native
 * Engine step on the XR Vulkan platform) into the Java
 * [Engine] the renderer and world scene run against.
 *
 * Why reflection: Filament 1.81.0's Java API offers no public
 * custom-platform path — `Engine.Builder` has `backend()`,
 * `sharedContext()`, `config()`, `featureLevel()`, `paused()`,
 * `feature()`, and `colorGrading()`, but no `platform()`, and
 * the `Platform` class itself is package-private abstract with
 * only the default `Platform.get()`. The only way to hand a
 * Java Engine an Engine built on our native `XrVulkanPlatform`
 * is the private `Engine(long nativeObject, Config config)`
 * constructor (verified against the 1.81.0 AAR, Dec 4, 2026:
 * it only stores the pointer and the config — no native call,
 * no registration). This factory is that seam, and it fails
 * loudly (never silently) if a later Filament changes the
 * constructor: Enter VR then falls back to the copy renderer.
 *
 * Reflection on app classes is unrestricted on Android (the
 * Filament classes ship in the app's own dex, not the boot
 * classpath), so `setAccessible` works wherever the AAR runs.
 * The wrapped Engine is the one the native side created through
 * libfilament-jni.so's `Builder::build` (the single-copy rule —
 * see docs/M2-ZEROCOPY-PART2.md), so its EntityManager is the
 * same singleton the Java renderer and world scene use. The
 * caller owns the lifetime: destroy through the returned Java
 * object (`engine.destroy()`), never through the native destroy
 * entry point once wrapped.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
object FilamentEngineFactory {

    /**
     * Wraps [nativeEngine] (a non-zero `filament::Engine*`
     * from [app.linkpoint.quest.xr.NativeXrFilamentEngine]) into
     * a Java [Engine]. Throws [IllegalArgumentException] for a
     * null pointer and [IllegalStateException] when the
     * constructor is gone — both before any native call, so a
     * failure here never leaks a native Engine (the caller still
     * owns the pointer and must destroy it natively).
     */
    fun wrapNativeEngine(nativeEngine: Long): Engine {
        require(nativeEngine != 0L) { "cannot wrap a null native Engine pointer" }
        try {
            val ctor = Engine::class.java.getDeclaredConstructor(
                java.lang.Long.TYPE,
                Engine.Config::class.java,
            )
            ctor.isAccessible = true
            return ctor.newInstance(nativeEngine, Engine.Config()) as Engine
        } catch (e: ReflectiveOperationException) {
            throw IllegalStateException(
                "Filament Engine(long, Config) constructor is gone — " +
                    "cannot wrap a native Engine (Filament changed its Java API)",
                e,
            )
        } catch (e: SecurityException) {
            throw IllegalStateException(
                "Cannot access the Filament Engine(long, Config) constructor",
                e,
            )
        }
    }
}
