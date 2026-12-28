package app.linkpoint.quest.render

import app.linkpoint.core.env.DynamicSH
import app.linkpoint.core.env.Env
import app.linkpoint.core.env.EnvSample
import app.linkpoint.core.env.Sky
import app.linkpoint.core.env.SkyState
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.GltfMaterial
import app.linkpoint.core.scene.MaterialOverride
import app.linkpoint.core.scene.PCode
import app.linkpoint.core.scene.PrimMesh
import app.linkpoint.core.scene.PrimParams
import app.linkpoint.core.scene.PrimVolume
import app.linkpoint.core.scene.SculptKind
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.Vec3
import app.linkpoint.viewer.world.Geometry
import java.util.UUID

/**
 * The world's light + sky + water state for one sync, from the
 * region's environment sample and water height. The fields are the
 * trunk `Lighting` values the flat world's `syncEnvironment`
 * applies (trunk `WorldRenderer`, head e5839404): the sky colour
 * paints the skybox, the light values relight the cached face
 * instances, and the water height is recorded for the water step.
 * The session feed builds this from the environment sample; the
 * harness builds it by hand.
 */
/**
 * The indirect-light sample fields (M6 step 400 —
 * docs/M6-PBR-LIT.md): the sample's pre-scaled
 * irradiance SH (27 coefficients, Filament
 * IndirectLight order, computed by the vendored
 * [DynamicSH] on every sample) and the
 * ambient-derived intensity (the trunk
 * `IndirectLightManager` rule: [DynamicSH.iblIntensity]
 * over the raw ambient, probe-weighted by the
 * sky's reflection-probe ambiance). Null on a
 * hand-built environment — no invented sky light.
 */
data class IblEnvironment(
    val shIrradiance: FloatArray,
    val intensity: Float,
    /**
     * The resolved sky + state the SH came from
     * (M6 step 403 — docs/M6-REFLECTIONS-CUBEMAP.md):
     * the reflections cubemap's generation input
     * (the vendored DynamicCubemap renders the
     * same analytic sky). Deliberately outside
     * [contentEquals] — the SH + intensity
     * fingerprint is the change gate, exactly as
     * the trunk ReflectionsManager gates
     * regeneration; a sky move too small to move
     * the quantized fingerprint does not rebuild
     * the cubemap there either. Null on a
     * hand-built environment.
     */
    val sky: Sky? = null,
    val state: SkyState? = null,
) {
    fun contentEquals(other: IblEnvironment?): Boolean =
        other != null && intensity == other.intensity &&
            shIrradiance.contentEquals(other.shIrradiance)

    override fun equals(other: Any?): Boolean =
        other is IblEnvironment && contentEquals(other)

    override fun hashCode(): Int =
        shIrradiance.contentHashCode() * 31 + intensity.hashCode()
}

data class WorldEnvironment(
    val sky: FloatArray,
    val lightDir: FloatArray,
    val lightColor: FloatArray,
    val ambient: FloatArray,
    val waterHeight: Float,
    /**
     * The water material's sample fields (M6 step
     * 397 — docs/M6-WATER-PLANE.md), filled by
     * [fromSample]; null on a hand-built environment,
     * which then plans no water plane rather than
     * inventing atmosphere/water settings.
     */
    val water: WaterPlaneEnvironment? = null,
    /**
     * The sky material's sample fields (M6 step
     * 398 — docs/M6-SKY-DOME.md), filled by
     * [fromSample]; null on a hand-built
     * environment, which then plans no sky dome
     * rather than inventing an atmosphere.
     */
    val skyDome: SkyDomeEnvironment? = null,
    /**
     * The indirect-light fields (M6 step 400),
     * filled by [fromSample]; null on a hand-built
     * environment, which then plans no scene light
     * rather than inventing one.
     */
    val ibl: IblEnvironment? = null,
) {
    companion object {
        /**
         * The trunk `Lighting` values for one environment sample —
         * the flat world's `EnvironmentRenderer.update` mapping
         * (trunk head 6d1e7a7f): the light direction is the sun /
         * moon direction, the light colour is `state.lightDiffuse`
         * (sun / moon / black when neither body is up — NOT the
         * sample's `lightColor`, which stays moon-diffuse when the
         * moon is down), the ambient is the sample's raw sky
         * ambient by day (`EnvSample.ambientColor` — NOT the
         * cloud-shadow-raised `sunAmbient`, which the trunk keeps
         * only as the water-ambient input), and the sky is the
         * tone-mapped horizon colour. [waterHeight] is the
         * region's water level from the RegionHandshake, not the
         * sample — the trunk's `syncEnvironment` takes it from
         * `session.region` the same way.
         */
        fun fromSample(sample: EnvSample, waterHeight: Float): WorldEnvironment {
            val sky = sample.sky
            val state = sample.state
            val horizon = Env.toneMapSky(
                Env.atmosphereColor(sky, state, doubleArrayOf(1.0, 0.0, 0.05)),
            )
            fun f3(a: DoubleArray) =
                FloatArray(3) { a[it].toFloat() }
            val w = sample.water
            return WorldEnvironment(
                sky = FloatArray(3) { horizon[it].toFloat() },
                lightDir = FloatArray(3) { state.lightDirection[it].toFloat() },
                lightColor = FloatArray(3) { state.lightDiffuse[it].toFloat() },
                ambient = FloatArray(3) { sample.ambientColor[it].toFloat() },
                waterHeight = waterHeight,
                // The trunk EnvironmentRenderer.update
                // mapping whole (atmosphere block +
                // water fog/fresnel + light trio).
                water = WaterPlaneEnvironment(
                    blueHorizon = f3(sky.blueHorizon),
                    blueDensity = f3(sky.blueDensity),
                    ambient = f3(sky.ambient),
                    sunlight = f3(sky.sunlightColor),
                    glow = f3(sky.glow),
                    lightNorm = f3(state.lightDirection),
                    hazeHorizon = sky.hazeHorizon.toFloat(),
                    hazeDensity = sky.hazeDensity.toFloat(),
                    densityMultiplier =
                        sky.densityMultiplier.toFloat(),
                    maxY = sky.maxY.toFloat(),
                    cloudShadow = sky.cloudShadow.toFloat(),
                    sunUp = state.sunUp,
                    sunMoonGlow =
                        state.sunMoonGlowFactor.toFloat(),
                    fogColor = f3(w.fogColor),
                    fogDensity = w.fogDensity.toFloat(),
                    fresnelScale = w.fresnelScale.toFloat(),
                    fresnelOffset = w.fresnelOffset.toFloat(),
                    lightDir = f3(state.lightDirection),
                    lightColor = f3(
                        if (state.sunUp) state.sunDiffuse
                        else state.moonDiffuse,
                    ),
                    surfaceAmbient = f3(
                        if (state.sunUp) state.sunAmbient
                        else state.moonAmbient,
                    ),
                ),
                // The trunk EnvironmentRenderer.update
                // sky mapping whole (atmosphere block
                // + sun/moon dirs, disc radii, moon
                // brightness/up).
                skyDome = SkyDomeEnvironment(
                    blueHorizon = f3(sky.blueHorizon),
                    blueDensity = f3(sky.blueDensity),
                    ambient = f3(sky.ambient),
                    sunlight = f3(sky.sunlightColor),
                    glow = f3(sky.glow),
                    lightNorm = f3(state.lightDirection),
                    hazeHorizon = sky.hazeHorizon.toFloat(),
                    hazeDensity = sky.hazeDensity.toFloat(),
                    densityMultiplier =
                        sky.densityMultiplier.toFloat(),
                    maxY = sky.maxY.toFloat(),
                    cloudShadow = sky.cloudShadow.toFloat(),
                    sunUp = state.sunUp,
                    sunMoonGlow =
                        state.sunMoonGlowFactor.toFloat(),
                    sunDir = f3(state.sunDirection),
                    moonDir = f3(state.moonDirection),
                    sunRadius = (SKY_DISC_RADIUS_SCALE *
                        sky.sunScale).toFloat(),
                    moonRadius = (SKY_DISC_RADIUS_SCALE *
                        sky.moonScale).toFloat(),
                    moonBrightness =
                        sky.moonBrightness.toFloat(),
                    moonUp = state.moonUp,
                ),
                ibl = IblEnvironment(
                    shIrradiance = sample.shIrradiance.copyOf(),
                    intensity = DynamicSH.iblIntensity(
                        FloatArray(3) {
                            sample.ambientColor[it].toFloat()
                        },
                        sky.reflectionProbeAmbiance,
                    ),
                    sky = sample.sky,
                    state = sample.state,
                ),
            )
        }
    }
}

/** Supplies the latest world snapshot, or null when no region is known yet. */
fun interface WorldSnapshotProvider {
    fun snapshot(): WorldSnapshot?
}

/**
 * One world snapshot for the sync: the region's objects as the
 * simulator last described them, plus the environment. Positions
 * MUST be world positions — the feed resolves each object's world
 * transform (as the trunk's `syncObjects` does through
 * `session.scene.worldTransform`) before handing the snapshot over;
 * a parent-relative position would place the object wrong, and the
 * sync has no scene store to resolve it with. Parented objects
 * (attachments) ride along in the list and are counted, not drawn —
 * the avatar/attachment step owns them.
 */
data class WorldSnapshot(
    val objects: List<SimObject>,
    val environment: WorldEnvironment?,
    /** The scene-store version; a bump means the world changed. */
    val version: Long,
    /**
     * Per-object GLTF material overrides by local id
     * (M6 step 388): the store's `overridesFor` maps
     * for the listed objects, so the sync signature
     * rebuilds a drawn object when its overrides land
     * or clear and the scene resolves each face
     * through them. Empty when none have arrived.
     */
    val overrides: Map<Long, Map<Int, MaterialOverride>> = emptyMap(),
    /**
     * The arrived base material assets by asset id
     * (M6 step 389): the MaterialFetcher cache's
     * answers for the listed objects' material ids,
     * so the sync signature rebuilds a drawn object
     * when its base asset lands and the scene
     * resolves each face override → base → sDefault.
     * Pending/failed assets stay out of the map.
     */
    val baseMaterials: Map<UUID, GltfMaterial> = emptyMap(),
    /**
     * The media faces whose impl is PLAYING
     * (M6 step 404), object local id to face
     * index: the only faces the scene switches
     * to their media texture — resolved but
     * unplayed media keeps its diffuse texture
     * (the trunk's `switchTexture` rule). The
     * sync signature folds these in
     * ([mediaFaceSignature]), so playback
     * starting or stopping rebuilds the object.
     */
    val mediaPlayingFaces: Set<Pair<Long, Int>> = emptySet(),
    /**
     * Decoded media frames queued since the
     * last snapshot (M6 step 404), drained by
     * the session for the scene to upload
     * through `GpuTextures.updateMediaFrame`.
     * Empty until a decoder submits frames.
     */
    val mediaFrames: List<MediaFrameUpload> = emptyList(),
    /**
     * The parcel media texture id whose faces are
     * switched to decoded frames (M6 step 412), or
     * null when no parcel video frame stands: faces
     * whose TextureEntry texture is this id sample
     * the resident media texture under it, never an
     * asset fetch. [mediaPlayingFaces] already
     * names those faces; this id is what the scene
     * resolves them through, and the sync signature
     * folds it so a media-id move rebuilds.
     */
    val parcelMediaTextureId: UUID? = null,
) {
    // The objects, environment, overrides,
    // materials, media faces / frames and
    // parcel media id never ride a toString
    // (M6 step 517).
    override fun toString(): String =
        "WorldSnapshot(" +
            "objects=<redacted:${objects.size}>, " +
            "environment=" +
            "<redacted:${environment != null}>, " +
            "version=$version, " +
            "overrides=<redacted:${overrides.size}>, " +
            "baseMaterials=" +
            "<redacted:${baseMaterials.size}>, " +
            "mediaPlayingFaces=" +
            "<redacted:${mediaPlayingFaces.size}>, " +
            "mediaFrames=" +
            "<redacted:${mediaFrames.size}>, " +
            "parcelMediaTextureId=" +
            "<redacted:${parcelMediaTextureId != null}>)"
}

/** What the world sync reports, mirroring the trunk's `WorldStats`. */
data class WorldStats(
    val objectsInRegion: Int = 0,
    val drawn: Int = 0,
    val meshesPending: Int = 0,
    val meshesFailed: Int = 0,
    val sculptsSkipped: Int = 0,
    val texturesPending: Int = 0,
    val avatars: Int = 0,
    val particles: Int = 0,
    val fps: Int = 0,
    /** Objects skipped because they are parented (attachments). */
    val attachmentsSkipped: Int = 0,
    /** Objects skipped because they are past the draw distance. */
    val culled: Int = 0,
    /** Objects skipped because this session derendered them (M6 step 150). */
    val derenderedSkipped: Int = 0,
)

/** One object the sync wants built: its faces plus its transform. */
data class SyncCreate(
    val obj: SimObject,
    val faces: PrimMesh,
    val transform: FloatArray,
    val signature: Int,
    /** The object's cached per-face material overrides (M6 step 388); empty when none. */
    val overrides: Map<Int, MaterialOverride> = emptyMap(),
    /** The object's arrived base materials by asset id (M6 step 389); empty when none arrived. */
    val baseMaterials: Map<UUID, GltfMaterial> = emptyMap(),
    /** The object's PLAYING media face indices (M6 step 404); empty when none play. */
    val mediaPlayingFaceIndices: Set<Int> = emptySet(),
    /** The switched parcel media texture id (M6 step 412), null when none stands. */
    val parcelMediaTextureId: UUID? = null,
) {
    // The object, faces, transform, overrides,
    // materials and parcel media id never ride
    // a toString (M6 step 517).
    override fun toString(): String =
        "SyncCreate(obj=<redacted>, " +
            "faces=<redacted>, " +
            "transform=<redacted:${transform.size}>, " +
            "signature=$signature, " +
            "overrides=<redacted:${overrides.size}>, " +
            "baseMaterials=" +
            "<redacted:${baseMaterials.size}>, " +
            "mediaPlayingFaceIndices=" +
            "<redacted:${mediaPlayingFaceIndices.size}>, " +
            "parcelMediaTextureId=" +
            "<redacted:${parcelMediaTextureId != null}>)"
}

/** One object whose transform changed without a rebuild. */
data class SyncUpdate(val localId: Long, val transform: FloatArray)

/**
 * The result of one [WorldSync.sync]: what to build, what moved,
 * what to destroy, and the stats. [synced] is false when the call
 * was throttled away (same version, inside the interval) — nothing
 * in the lists is meaningful then.
 */
data class SyncPlan(
    val creates: List<SyncCreate>,
    val updates: List<SyncUpdate>,
    val destroys: List<Long>,
    val stats: WorldStats,
    val environment: WorldEnvironment?,
    val environmentChanged: Boolean,
    val synced: Boolean,
) {
    // The creates, updates, destroys and
    // environment never ride a toString
    // (M6 step 517).
    override fun toString(): String =
        "SyncPlan(" +
            "creates=<redacted:${creates.size}>, " +
            "updates=<redacted:${updates.size}>, " +
            "destroys=<redacted:${destroys.size}>, " +
            "stats=$stats, " +
            "environment=" +
            "<redacted:${environment != null}>, " +
            "environmentChanged=$environmentChanged, " +
            "synced=$synced)"
}

/** The trunk's white fallback appearance (no texture, opaque white). */
val WHITE_APPEARANCE =
    FaceAppearance(FaceAppearance.NULL_ID, floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f)

/** The trunk's avatar placeholder appearance (skin tone, opaque). */
val AVATAR_APPEARANCE =
    FaceAppearance(FaceAppearance.NULL_ID, floatArrayOf(0.85f, 0.65f, 0.45f, 1f), 1f, 1f, 0f)

/** The panel pointer's laser appearance (teal, opaque — the panel border's colour, docs/M4-TOUCH-LOCOMOTION.md step 3). */
val LASER_APPEARANCE =
    FaceAppearance(FaceAppearance.NULL_ID, floatArrayOf(0.2f, 0.8f, 0.8f, 1f), 1f, 1f, 0f)

/** The touch highlight's appearance (teal, opaque — the laser's colour, docs/M6-OBJECT-HIGHLIGHT.md): the outline reads as the beam's object. */
val HIGHLIGHT_APPEARANCE =
    FaceAppearance(FaceAppearance.NULL_ID, floatArrayOf(0.2f, 0.8f, 0.8f, 1f), 1f, 1f, 0f)

/** The touch highlight while a grab is held (amber, opaque — the face indicator's colour, docs/M6-OBJECT-HIGHLIGHT-HELD.md): hover is teal, held is amber, so the outline itself says grabbed, not only which object. */
val HIGHLIGHT_HELD_APPEARANCE =
    FaceAppearance(FaceAppearance.NULL_ID, floatArrayOf(1f, 0.65f, 0.2f, 1f), 1f, 1f, 0f)

/** The highlight appearance for one plan: amber while held, the laser's teal on hover. */
fun highlightAppearanceFor(held: Boolean): FaceAppearance =
    if (held) HIGHLIGHT_HELD_APPEARANCE else HIGHLIGHT_APPEARANCE

/** The laser appearance for one frame: the held outline's amber while a grab is held, the panel teal otherwise (docs/M6-OBJECT-LASER-HELD.md) — beam and outline say grabbed together; a panel laser never reads held, the highlight clears while a panel is up. */
fun laserAppearanceFor(held: Boolean): FaceAppearance =
    if (held) HIGHLIGHT_HELD_APPEARANCE else LASER_APPEARANCE

/** Held on the ground plane (violet, opaque — docs/M6-GROUND-DRAG-COLOUR.md): grip-engaged drags read apart from viewer-plane held amber in-world, not only on the status line. */
val HIGHLIGHT_GROUND_APPEARANCE =
    FaceAppearance(FaceAppearance.NULL_ID, floatArrayOf(0.65f, 0.35f, 1f, 1f), 1f, 1f, 0f)

/** Highlight colour by drag mode: violet only for a held ground-plane grab, else held amber / hover teal. */
fun highlightAppearanceFor(held: Boolean, groundPlane: Boolean): FaceAppearance =
    if (held && groundPlane) HIGHLIGHT_GROUND_APPEARANCE else highlightAppearanceFor(held)

/** Laser colour by drag mode: the outline's violet on a held ground-plane grab, else held amber / panel teal. */
fun laserAppearanceFor(held: Boolean, groundPlane: Boolean): FaceAppearance =
    if (held && groundPlane) HIGHLIGHT_GROUND_APPEARANCE else laserAppearanceFor(held)

/** The laser while it strikes nothing (dim grey, opaque — docs/M6-LASER-NO-HIT-COLOUR.md): a beam at max length struck no panel or object, so it reads apart from the teal of a beam ending on its target. */
val LASER_NO_HIT_APPEARANCE =
    FaceAppearance(FaceAppearance.NULL_ID, floatArrayOf(0.45f, 0.45f, 0.45f, 1f), 1f, 1f, 0f)

/** Laser colour by drag mode and strike: held colours win (a held beam ends on its grab), a striking beam is teal, a beam past everything is dim grey. */
fun laserAppearanceFor(held: Boolean, groundPlane: Boolean, hit: Boolean): FaceAppearance =
    if (held || hit) laserAppearanceFor(held, groundPlane) else LASER_NO_HIT_APPEARANCE

/** The capture indicator's eye dot (teal — the laser's colour, docs/M5-CAPTURE-INDICATOR.md). */
val INDICATOR_EYE_APPEARANCE =
    FaceAppearance(FaceAppearance.NULL_ID, floatArrayOf(0.2f, 0.8f, 0.8f, 1f), 1f, 1f, 0f)

/** The capture indicator's face dot (amber — distinct from the eye dot at a glance). */
val INDICATOR_FACE_APPEARANCE =
    FaceAppearance(FaceAppearance.NULL_ID, floatArrayOf(1f, 0.65f, 0.2f, 1f), 1f, 1f, 0f)

/** The capture indicator's hand dot (green — distinct from teal eye / amber face, docs/M6-HAND-CAPTURE-INDICATOR.md). */
val INDICATOR_HAND_APPEARANCE =
    FaceAppearance(FaceAppearance.NULL_ID, floatArrayOf(0.3f, 0.9f, 0.4f, 1f), 1f, 1f, 0f)

/** The capture indicator's body dot (violet — distinct from teal/amber/green, docs/M6-BODY-CAPTURE-OPT-IN.md). */
val INDICATOR_BODY_APPEARANCE =
    FaceAppearance(FaceAppearance.NULL_ID, floatArrayOf(0.65f, 0.4f, 1f, 1f), 1f, 1f, 0f)

/** A resident's nameplate (white, fullbright — it reads like UI, not like a lit prim, docs/M5-SOCIAL.md). */
val NAMEPLATE_APPEARANCE =
    FaceAppearance(FaceAppearance.NULL_ID, floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f, fullbright = true)

/**
 * The face appearance for one face of an object, or null when the
 * object carries no appearance for it (avatars, and objects with
 * no TextureEntry) — the caller substitutes [AVATAR_APPEARANCE]
 * for avatars and [WHITE_APPEARANCE] otherwise, exactly as the
 * trunk's `faceApp` / `instanceFor` pair does.
 */
fun faceAppearance(obj: SimObject, faceIndex: Int): FaceAppearance? =
    if (obj.isAvatar) null else obj.textures?.face(faceIndex)

/**
 * The pure world-sync engine behind [FilamentWorldScene]: the
 * trunk `WorldRenderer.syncObjects` discipline, without the
 * Filament calls — those live in [SyncedWorldScene], which applies
 * the plan this returns. Pure Kotlin over the vendored scene
 * types, so the harness drives it with fake snapshots and asserts
 * every decision: throttle, cull, caps, signature rebuilds, and
 * the pending counts.
 *
 * What it mirrors from the trunk (head e5839404):
 * - sync when the version changes, or every 500 ms;
 * - candidates sorted by distance, nearest first;
 * - draw distance 128 m and 1000 objects max
 *   (`WorldRenderOptimization` defaults);
 * - at most 40 new builds per sync — a create-capped object stays
 *   kept (never destroyed for being unbuilt) and is built on a
 *   later sync;
 * - a changed signature rebuilds the object (destroy + create);
 *   motion alone only moves it;
 * - mesh/sculpt objects have no asset fetcher in this shell yet,
 *   so they count as pending / skipped, never as drawn — nothing
 *   is faked, and `meshesFailed` stays 0 because no failure
 *   information exists to report.
 * - derendered objects (M6 step 150, docs/M6-OBJECT-DERENDER.md)
 *   never reach the draw list: the base's `DerenderStore` rule,
 *   field for field — a listed full id is skipped and counted
 *   in `WorldStats.derenderedSkipped`, whatever its kind, and a
 *   drawn object derendered mid-session is destroyed on the
 *   next sync because it drops out of `keep` (never at once:
 *   the hide lands within one sync interval of the tap).
 *
 * What it does NOT mirror (follow-ups, recorded in
 * docs/M2-WORLD-SYNC.md): the avatar body renderer (avatars draw
 * as the trunk's placeholder prim), attachments (parented objects
 * are counted and skipped), frustum culling, mesh LOD, flexi /
 * texture-animation tracking, water prims, particles, and the
 * texture refresh (faces start untextured; the texture feed lands
 * with the session feed).
 */
class WorldSync {

    private class DrawnState(val signature: Int, var transform: FloatArray)

    private val drawn = HashMap<Long, DrawnState>()
    private val primCache = HashMap<PrimParams, PrimMesh>()
    private var lastVersion: Long = -1L
    private var lastSync: Long = 0L
    private var lastEnvironment: WorldEnvironment? = null
    private var lastStats: WorldStats = WorldStats()

    /** Objects currently drawn (by localId). */
    val drawnCount: Int get() = drawn.size

    /**
     * Forget the standing world whole (M6 step 866 —
     * docs/M6-SCENE-CACHE.md): the drawn diff, the
     * version throttle, and the environment gate all
     * belong to the login/region that produced them.
     * Local ids collide across regions and an avatar's
     * signature is constant, so a diff carried across
     * a provider switch reuses the old region's
     * entities; a carried environment gate suppresses
     * re-applying an equal environment after the
     * scene cleared its own copy. The prim geometry
     * cache stands — it is keyed by shape alone.
     */
    fun reset() {
        drawn.clear()
        lastVersion = -1L
        lastSync = 0L
        lastEnvironment = null
        lastStats = WorldStats()
    }

    /**
     * Runs one sync against [snapshot] from [headPosition] (the
     * LEFT eye position — the camera the trunk culls from).
     * [derendered] is this session's hidden full ids (M6 step
     * 150): a listed id never reaches the draw list, and one
     * drawn already is destroyed on the next sync. The caller
     * applies the returned plan; a throttled call returns
     * [SyncPlan.synced] false and empty lists.
     */
    fun sync(
        snapshot: WorldSnapshot,
        headPosition: FloatArray,
        nowNanos: Long,
        derendered: Set<UUID> = emptySet(),
    ): SyncPlan {
        require(headPosition.size == 3) {
            "head position must have 3 components, was ${headPosition.size}"
        }
        if (snapshot.version == lastVersion && lastSync != 0L &&
            nowNanos - lastSync <= SYNC_INTERVAL_NS
        ) {
            return SyncPlan(emptyList(), emptyList(), emptyList(), lastStats, null, false, synced = false)
        }
        lastVersion = snapshot.version
        lastSync = nowNanos

        // FloatArray fields compare by reference in a data class,
        // so the change check compares contents field by field.
        val prevEnv = lastEnvironment
        val env = snapshot.environment
        val environmentChanged = when {
            env == null && prevEnv == null -> false
            env == null || prevEnv == null -> true
            else -> !env.sky.contentEquals(prevEnv.sky) ||
                !env.lightDir.contentEquals(prevEnv.lightDir) ||
                !env.lightColor.contentEquals(prevEnv.lightColor) ||
                !env.ambient.contentEquals(prevEnv.ambient) ||
                env.waterHeight != prevEnv.waterHeight ||
                !(env.water?.contentEquals(prevEnv.water)
                    ?: (prevEnv.water == null)) ||
                !(env.skyDome?.contentEquals(prevEnv.skyDome)
                    ?: (prevEnv.skyDome == null)) ||
                !(env.ibl?.contentEquals(prevEnv.ibl)
                    ?: (prevEnv.ibl == null))
        }
        lastEnvironment = env

        val keep = HashSet<Long>()
        val creates = ArrayList<SyncCreate>()
        val updates = ArrayList<SyncUpdate>()
        val destroys = ArrayList<Long>()
        var avatars = 0
        var pending = 0
        var skippedSculpts = 0
        var attachmentsSkipped = 0
        var culled = 0
        var derenderedSkipped = 0
        var created = 0
        var drawnCount = 0

        val drawDistSq = DRAW_DISTANCE_METERS * DRAW_DISTANCE_METERS
        val candidates = ArrayList<Pair<SimObject, Float>>()
        for (o in snapshot.objects) {
            if (o.isAvatar) avatars++
            // M6 step 150 — the derender filter, the base's
            // `DerenderStore` rule: a listed full id never
            // reaches the draw list, whatever its kind (an
            // attachment's id counts here, not as an
            // attachment skip — the id is the rule, and the
            // draw list is what it gates). An object with no
            // full id yet can never be listed, so it draws.
            if (o.fullId != null && o.fullId in derendered) {
                derenderedSkipped++
                continue
            }
            if (o.parentId != 0L) {
                attachmentsSkipped++
                continue
            }
            val dx = o.position.x - headPosition[0]
            val dy = o.position.y - headPosition[1]
            val dz = o.position.z - headPosition[2]
            val d2 = dx * dx + dy * dy + dz * dz
            if (d2 > drawDistSq) {
                culled++
                continue
            }
            val s = o.sculpt
            if (s != null) {
                // No mesh/sculpt fetcher in this shell yet: the
                // object cannot be drawn, so it counts the way the
                // trunk counts an unready fetch — pending for a
                // mesh, skipped for a sculpt map.
                if (s.kind == SculptKind.MESH) pending++ else skippedSculpts++
                continue
            }
            if (!o.isAvatar && o.pcode != PCode.PRIM) continue
            candidates += o to d2
        }
        candidates.sortBy { it.second }

        for ((o, _) in candidates) {
            if (drawnCount >= MAX_DRAWN_OBJECTS) break
            val sig = signature(
                o, snapshot.overrides[o.localId], snapshot.baseMaterials,
                snapshot.mediaPlayingFaces,
                snapshot.parcelMediaTextureId,
            )
            var d = drawn[o.localId]
            if (d != null && d.signature != sig) {
                // Rebuild: the old entity is destroyed by the
                // caller before the new one is built.
                destroys += o.localId
                drawn.remove(o.localId)
                d = null
            }
            if (d == null) {
                if (created >= MAX_CREATE_PER_SYNC) {
                    // Kept, not destroyed: built on a later sync.
                    keep += o.localId
                    continue
                }
                val mesh = facesFor(o)
                val transform = transformFor(o)
                creates += SyncCreate(
                    o, mesh, transform, sig,
                    snapshot.overrides[o.localId] ?: emptyMap(),
                    snapshot.baseMaterials.filterKeys { it in o.materialIds },
                    snapshot.mediaPlayingFaces
                        .filter { it.first == o.localId }
                        .map { it.second }.toSet(),
                    snapshot.parcelMediaTextureId,
                )
                drawn[o.localId] = DrawnState(sig, transform)
                created++
            } else {
                val transform = transformFor(o)
                if (!transform.contentEquals(d.transform)) {
                    updates += SyncUpdate(o.localId, transform)
                    d.transform = transform
                }
            }
            keep += o.localId
            drawnCount++
        }

        val it = drawn.entries.iterator()
        while (it.hasNext()) {
            val e = it.next()
            if (e.key !in keep) {
                destroys += e.key
                it.remove()
            }
        }

        lastStats = WorldStats(
            objectsInRegion = snapshot.objects.size,
            drawn = drawn.size,
            meshesPending = pending,
            meshesFailed = 0,
            sculptsSkipped = skippedSculpts,
            texturesPending = 0,
            avatars = avatars,
            particles = 0,
            fps = 0,
            attachmentsSkipped = attachmentsSkipped,
            culled = culled,
            derenderedSkipped = derenderedSkipped,
        )
        return SyncPlan(creates, updates, destroys, lastStats, snapshot.environment, environmentChanged, synced = true)
    }

    /**
     * The trunk's signature (head e5839404), minus the parts that
     * need the live session: mesh LOD and the GPU skinning flags.
     * Scene overrides fold in since M6 step 388 and the
     * arrived base material since step 389
     * ([resolvedMaterialSignature] over the object's
     * per-face map and material ids), so an override
     * landing/clearing or a base asset arriving rebuilds
     * the drawn object. Avatars keep
     * the trunk's constant signature — appearance changes update
     * in place, never reallocating.
     */
    fun signature(
        o: SimObject,
        overrides: Map<Int, MaterialOverride>? = null,
        baseMaterials: Map<UUID, GltfMaterial> = emptyMap(),
        mediaPlayingFaces: Set<Pair<Long, Int>> = emptySet(),
        parcelMediaTextureId: UUID? = null,
    ): Int {
        if (o.isAvatar) return 0x41564154
        var h = o.params.hashCode()
        h = h * 31 + 0L.hashCode()
        h = h * 31 + (o.sculpt?.assetId?.hashCode() ?: 0)
        h = h * 31 + 0
        val te = o.textures
        if (te != null) {
            h = h * 31 + te.default.hashCode()
            for (f in te.explicitFaces.sorted()) h = h * 31 + f * 7 + te.face(f).hashCode()
        }
        h = h * 31 + o.materialIds.hashCode()
        h = h * 31 + resolvedMaterialSignature(o.materialIds, overrides, baseMaterials)
        // M6 step 404: a media face starting or
        // stopping playback rebuilds the object,
        // so the face switches texture the frame
        // the impl state moves.
        h = h * 31 + mediaFaceSignature(o, mediaPlayingFaces)
        // M6 step 412: a parcel media-id move under
        // the same switched faces rebuilds too —
        // the feed's resident id changed.
        if (mediaPlayingFaces.any { it.first == o.localId }) {
            h = h * 31 + (parcelMediaTextureId?.hashCode() ?: 0)
        }
        return h
    }

    /** Geometry for an object: the avatar placeholder, or its prim. */
    fun facesFor(o: SimObject): PrimMesh {
        val params = if (o.isAvatar) AVATAR_SHAPE else o.params
        return primCache.getOrPut(params) { PrimVolume.build(params) }
    }

    /** The entity transform: the object's world pose and scale. */
    fun transformFor(o: SimObject): FloatArray {
        val scale = if (o.isAvatar) AVATAR_SCALE else o.scale
        return Geometry.transform(
            o.position.x, o.position.y, o.position.z,
            o.rotation.x, o.rotation.y, o.rotation.z, o.rotation.w,
            scale.x, scale.y, scale.z,
        )
    }

    companion object {
        /** `WorldRenderOptimization.DEFAULT_DRAW_DISTANCE_METERS`. */
        const val DRAW_DISTANCE_METERS: Float = 128f

        /** `WorldRenderOptimization.DEFAULT_DRAWN_OBJECTS`. */
        const val MAX_DRAWN_OBJECTS: Int = 1000

        /** The trunk's per-sync build cap (`WorldRenderer`). */
        const val MAX_CREATE_PER_SYNC: Int = 40

        /** The trunk's re-sync interval when the version is unchanged. */
        const val SYNC_INTERVAL_NS: Long = 500_000_000L

        /** The trunk's placeholder avatar shape (pre-avatar-renderer). */
        val AVATAR_SHAPE: PrimParams = PrimParams(profileCurve = 0)

        /** The trunk's placeholder avatar size (0.55 wide, 1.8 tall). */
        val AVATAR_SCALE: Vec3 = Vec3(0.55f, 0.55f, 1.8f)
    }
}
