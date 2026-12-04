package app.linkpoint.quest.render

import com.google.android.filament.Engine
import com.google.android.filament.Scene
import com.google.android.filament.Skybox

/**
 * The placeholder world scene behind [FilamentWorldScene]: the
 * flat world's sky and nothing else.
 *
 * The sky colour is the trunk's `Lighting` default
 * (`app/linkpoint/viewer/world/Materials.kt` in Linkpoint-Android:
 * sky `(0.36, 0.56, 0.86)`) — the same sky the flat world's
 * `WorldRenderer` paints before any region is known, not a colour
 * invented here. There are no objects, terrain, or environment yet:
 * the world sync (the trunk `WorldRenderer`'s `syncObjects` /
 * terrain / environment) lands behind the same seam in the next
 * M2 item and replaces this scene — the renderer does not change.
 * `update()` is therefore a no-op, and the scene is honest about
 * it: a headset running this step sees the world's sky, not a
 * world.
 */
class SkyboxWorldScene(
    private val engine: Engine,
    private val skyColor: FloatArray = floatArrayOf(0.36f, 0.56f, 0.86f),
) : FilamentWorldScene {

    private val skybox: Skybox = run {
        // Checked here, not in init: property initializers run
        // before init blocks, and this one indexes the array.
        require(skyColor.size == 3) {
            "sky colour must have 3 components, was ${skyColor.size}"
        }
        Skybox.Builder()
            .color(skyColor[0], skyColor[1], skyColor[2], 1f)
            .build(engine)
    }

    override val scene: Scene = engine.createScene().also {
        it.skybox = skybox
    }

    override fun update(dtSeconds: Float, nowNanos: Long) {
        // No world sync yet — the sky never changes. The world
        // sync lands here (docs/M2-FILAMENT.md).
    }

    override fun destroy() {
        engine.destroyScene(scene)
        engine.destroySkybox(skybox)
    }
}
