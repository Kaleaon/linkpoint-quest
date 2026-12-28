package app.linkpoint.quest.render

import android.content.Context
import app.linkpoint.core.env.DynamicCubemap
import app.linkpoint.core.env.DynamicSH
import app.linkpoint.core.image.TextureFetcher
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.AvatarKinematics
import app.linkpoint.core.tracking.AvatarPoseBridge
import app.linkpoint.core.tracking.AvatarTurn
import app.linkpoint.core.tracking.BridgedPose
import app.linkpoint.core.tracking.JointId
import app.linkpoint.quest.session.AttachmentFaceTextures
import app.linkpoint.quest.session.BakedTextures
import app.linkpoint.quest.session.WornMeshAttachments
import app.linkpoint.quest.session.WornMeshState
import app.linkpoint.quest.xr.CaptureIndicatorDot
import app.linkpoint.quest.xr.CaptureIndicatorKind
import app.linkpoint.quest.xr.CaptureIndicatorPlan
import app.linkpoint.quest.xr.LocalAvatarPose
import app.linkpoint.quest.xr.Nameplate
import app.linkpoint.quest.xr.ObjectHighlightPlan
import app.linkpoint.quest.xr.ownPlateFor
import app.linkpoint.quest.xr.PanelLaser
import app.linkpoint.quest.xr.RigPlacement
import app.linkpoint.quest.xr.placeLaserInRegion
import app.linkpoint.quest.xr.planLaserHitMarker
import app.linkpoint.quest.xr.planPanelLaser
import app.linkpoint.quest.xr.ResidentPresence
import app.linkpoint.quest.xr.nameplateFace
import app.linkpoint.quest.xr.presenceFromSnapshot
import app.linkpoint.quest.xr.presenceMovedEnough
import app.linkpoint.quest.xr.renderNameplatePixels
import app.linkpoint.viewer.world.Geometry
import app.linkpoint.viewer.world.GpuTexture
import app.linkpoint.viewer.world.GpuTextures
import app.linkpoint.viewer.world.GpuFace
import com.google.android.filament.Texture
import com.google.android.filament.Box
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.MaterialInstance
import com.google.android.filament.RenderableManager
import com.google.android.filament.Scene
import com.google.android.filament.Skybox
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * The world scene behind [FilamentWorldScene]: the trunk
 * `WorldRenderer`'s object + environment sync, as far as this
 * shell can drive it today.
 *
 * Each frame the renderer calls [update] once (on the LEFT eye)
 * with the head position; the scene pulls the latest snapshot
 * from its [WorldSnapshotProvider], runs the pure [WorldSync]
 * over it, and applies the plan — new objects are built from the
 * trunk's prim geometry ([PrimVolume] via [Geometry.upload]) with
 * the trunk's face appearances ([WorldMaterials.face]), moved
 * objects get a new transform, and gone objects are destroyed.
 * The environment (sky colour + light) applies when it changes.
 * With no snapshot — no session yet, or the session feed has
 * nothing from the simulator — the scene is exactly the sky the
 * placeholder painted: the trunk `Lighting` sky (0.36, 0.56,
 * 0.86), nothing else, and no fake world. The session feed (a
 * `ViewerSession` → scene snapshot provider, docs/M2-SESSION-FEED.md)
 * supplies the provider, read per frame (step 865); until a
 * session exists it reads null. Textures, mesh/sculpt fetching, and the
 * avatar body are follow-ups
 * (docs/M2-WORLD-SYNC.md) — the sync counts them as pending /
 * skipped rather than inventing them. The one exception is the
 * wearer's own avatar: the frame loop's driven pose
 * (`FrameLoop.lastDriven`, docs/M3-LOCAL-DRIVE.md) is drawn as a
 * pose proxy — forward kinematics over the driven Bento bones
 * ([AvatarKinematics], docs/M3-AVATAR-PROXY.md) rendered as
 * joint + limb boxes in the avatar placeholder appearance. The
 * proxy is the wearer's own pose made visible; it is not the
 * avatar mesh (no mesh asset is fetched yet — the skinned Bento
 * mesh is the follow-up that consumes the same kinematics).
 * Terrain landed at M6 step 395 (docs/M6-TERRAIN-RENDER.md):
 * the ground draws from the session heightfield with holes
 * where patches have not arrived. The water plane landed
 * at M6 step 397 (docs/M6-WATER-PLANE.md): the trunk quad
 * at the handshake water height under the sample's
 * atmosphere/water settings, only while a real
 * environment stands. The sky dome landed at M6
 * step 398 (docs/M6-SKY-DOME.md): the trunk
 * icosphere under the sample's atmosphere and
 * sun/moon settings, likewise only while a real
 * environment stands, the flat skybox colour
 * staying behind it as the clear colour. PBR lit
 * material faces landed at M6 step 400
 * (docs/M6-PBR-LIT.md): a face with a resolved
 * GLTF material draws through the trunk lit
 * variants, lit by the scene sun + indirect
 * light the environment sample drives.
 * That follow-up has landed for the system body
 * (docs/M3-AVATAR-MESH.md): the trunk's procedural
 * `AvatarBodyMesh`, GPU-skinned from the same driven pose, now
 * draws the wearer's body, and the proxy hides while it is up.
 * Worn mesh attachments (mesh bodies / heads / clothing) fetch
 * through the trunk's `MeshFetcher` over the region's GetMesh2
 * capability now (docs/M3-MESH-FETCH.md — the resolver ticks
 * once per frame from [updateAvatar]) and draw from the same
 * tick (docs/M3-MESH-DRAW.md — the plan's READY entries upload
 * + skin at their driven-pose anchors, and a ready mesh head
 * hides the system head face through BoM auto-hide).
 */
class SyncedWorldScene(
    private val engine: Engine,
    context: Context,
    /**
     * The standing session's snapshot provider, read once
     * per frame (M6 step 865 — docs/M6-SCENE-LANDING.md):
     * a provider lambda like every other input, never the
     * value captured when the scene was built — Enter VR
     * before login built the scene with a null provider
     * and the world never arrived, and a re-login left it
     * drawing the old session's region.
     */
    private val snapshotProvider: (() -> WorldSnapshotProvider?)? = null,
    private val avatarPoseProvider: (() -> LocalAvatarPose?)? = null,
    /**
     * The snap-turn yaw offset (M4 step 2,
     * docs/M4-TOUCH-LOCOMOTION.md): the frame loop's mirrored
     * locomotion intent (`FrameLoop.lastLocomotion`), read once
     * per frame. Null (or no intent yet) is 0 — the avatar
     * faces play-space +X, as before.
     *
     * Since the rig placement landed (M2 follow-up,
     * docs/M2-RIG-PLACEMENT.md) this is the whole frame offset
     * — snap-turn plus the pose-calibration offset — not the
     * snap-turn alone: the body is drawn in region space now,
     * so its entity rotation must carry the same rotation as
     * the camera, or the body would face a different way than
     * the wearer looks. The bone rotations themselves stay raw
     * (the entity transform carries the offset).
     */
    private val yawOffsetProvider: (() -> Float)? = null,
    /**
     * The worn-mesh resolver (null before login — the activity
     * builds it with the region connect's fetcher). Tickled once
     * per frame from [updateAvatar] with the bridged pose; the
     * draw of ready attachments is the next chunk, this one only
     * fetches.
     */
    private val wornMeshProvider: (() -> WornMeshAttachments?)? = null,
    /**
     * The baked-texture resolver (null before login — the
     * activity builds it with the region connect's texture
     * fetcher). Tickled once per frame from [updateAvatar];
     * its ids feed the [GpuTextures] upload below.
     */
    private val bakedTexturesProvider: (() -> BakedTextures?)? = null,
    /**
     * The attachment-face-texture resolver (null before login
     * — the activity builds it with the region connect's
     * texture fetcher). Tickled once per frame from
     * [updateAvatar] with the worn-mesh state; its ids feed
     * the same [GpuTextures] upload as the baked textures.
     */
    private val attachmentFaceTexturesProvider: (() -> AttachmentFaceTextures?)? = null,
    /**
     * The region's [TextureFetcher] (null before the caps
     * land — the upload is created lazily on the first
     * non-null fetcher, so a scene built before the caps
     * still gets its textures).
     */
    private val textureFetcher: (() -> TextureFetcher?)? = null,
    /**
     * The panel pointer's laser (M4 step 3,
     * docs/M4-TOUCH-LOCOMOTION.md): the frame loop's mirrored
     * pointer state (`FrameLoop.lastPanelPointer`), read once
     * per frame. Null (or no laser this frame) hides the beam —
     * the beam only draws while a panel is up and a controller
     * aims. The activity gates this on the panel's visibility,
     * so the laser vanishes with the panel.
     */
    private val panelLaserProvider: (() -> PanelLaser?)? = null,
    /**
     * The rig placement the frame loop used this frame (M2
     * follow-up, docs/M2-RIG-PLACEMENT.md): the laser is drawn
     * in the same space as the camera, so its LOCAL endpoints
     * are placed into region space when a placement stands.
     * Null (before login — no placement yet) draws the laser
     * unplaced, in LOCAL space, next to the unplaced camera —
     * consistent, as before.
     */
    private val rigPlacementProvider: (() -> RigPlacement?)? = null,
    /**
     * The capture indicator's plan (M5 step 5,
     * docs/M5-CAPTURE-INDICATOR.md): the frame loop's mirrored
     * plan (`FrameLoop.lastCaptureIndicator`), read once per
     * frame. Null (or no dots) draws nothing. The activity gates
     * this on login, so the dots only show in-world after the
     * panel hides — the panel shows the capture state while it
     * is up.
     */
    private val captureIndicatorProvider: (() -> CaptureIndicatorPlan?)? = null,
    /**
     * The touch highlight's plan (M6 step 25,
     * docs/M6-OBJECT-HIGHLIGHT.md): the frame loop's mirrored
     * plan (`FrameLoop.lastObjectHighlight`), read once per
     * frame. Null (or no edges) draws nothing. The plan is
     * already region space — the snapshot's objects live there
     * — so it draws as-is, unlike the laser, which is LOCAL
     * and placed. The activity gates this on the loop, so the
     * outline vanishes with the drag when a panel opens.
     */
    private val highlightProvider: (() -> ObjectHighlightPlan?)? = null,
    /**
     * Our own agent id (M5 social, docs/M5-SOCIAL.md): the
     * activity's session id, so the presence never plates the
     * wearer. Null (or no session yet) plates every avatar in
     * range — the provider is non-null exactly when a session
     * exists, so a plate before login cannot happen.
     */
    private val ownAgentIdProvider: (() -> UUID?)? = null,
    /**
     * Presence changes (M5 social, docs/M5-SOCIAL.md): called
     * when the plated set changes (a resident joins, leaves,
     * or their plate text resolves) — NOT on motion, so the
     * activity's status line does not repaint every frame.
     * Runs on the render thread; the activity hops to the UI
     * thread itself.
     */
    private val presenceListener: ((ResidentPresence) -> Unit)? = null,
    /**
     * Presence motion (M6 step 843,
     * docs/M6-PRESENCE-MOTION.md): called when a resident
     * has moved at least PRESENCE_MOTION_REPORT_M from the
     * last reported presence (or the resident set changed
     * past the plated subset), so the activity's copy —
     * the NEARBY radar, the follow target, give
     * recipients — tracks where residents ARE, not where
     * they stood when they joined. Separate from
     * [presenceListener] so motion never repaints the
     * status line or re-runs name resolution. Runs on the
     * render thread, like [presenceListener].
     */
    private val presenceMotionListener: ((ResidentPresence) -> Unit)? = null,
    /**
     * Resolved display names, by agent id (M5 social, part 2,
     * docs/M5-SOCIAL.md): the region connect's name cache, so
     * a plate reads the name the grid gave us instead of
     * "Resident" once the GetDisplayNames lookup answers.
     * Null (or an empty map) plates every resident
     * unresolved — the lookup fills the map, and the scene's
     * next frame picks the names up. This path does no I/O.
     */
    private val namesProvider: (() -> Map<UUID, String>)? = null,
    /**
     * The wearer's own display name, resolved or null (M6
     * step 142, docs/M6-OWN-NAMEPLATE.md): the region
     * connect's name cache read for our own id — the own
     * plate reads the name the grid gave us instead of
     * "Resident" once the lookup answers (the connect
     * resolves it once per region, when the caps land).
     * Null plates the wearer unresolved.
     */
    private val ownNameProvider: (() -> String?)? = null,
    /**
     * The wearer's active-group label for the own plate (M6
     * step 142): the selected title when the grid gave one,
     * else the group name, null while no tag stands — the
     * activity's [ownPlateGroupLabel]. Null draws the name
     * alone. Read once per frame, so a flipped tag
     * re-plates the next frame.
     */
    private val ownGroupLabelProvider: (() -> String?)? = null,
    /**
     * This session's derendered full ids (M6 step 150,
     * docs/M6-OBJECT-DERENDER.md): the activity's
     * derender set, read once per frame — the base's
     * `DerenderStore` rule, so a listed id never reaches
     * the draw list and one drawn already is destroyed
     * on the next sync. Null (or an empty set) draws
     * everything, as before.
     */
    private val derenderedProvider: (() -> Set<UUID>)? = null,
    /**
     * The session's terrain frame (M6 step 395
     * heightfield + step 396 handshake info/grid,
     * docs/M6-TERRAIN-RENDER.md +
     * docs/M6-TERRAIN-HANDSHAKE.md): read once per
     * frame, the ground rebuilds on its version
     * (throttled while patches stream) and at once
     * when the composition inputs change. Null (no
     * session) or an empty heightfield (crossing
     * clear, disconnect) removes the ground whole.
     */
    private val terrainProvider: (() -> TerrainFrame?)? = null,
) : FilamentWorldScene {

    private val materials = WorldMaterials(engine, context)
    private val lighting = Lighting()
    private val sync = WorldSync()

    private val skybox: Skybox = Skybox.Builder()
        .color(lighting.sky[0], lighting.sky[1], lighting.sky[2], 1f)
        .build(engine)

    override val scene: Scene = engine.createScene().also {
        it.skybox = skybox
    }

    /**
     * The wearer's skinned system body (docs/M3-AVATAR-MESH.md).
     * One caller-owned material instance per face (the baked
     * textures arrive after the placeholder — see
     * docs/M3-BAKED-TEXTURES.md — so the instances are
     * unshared, not the shared cache's).
     */
    private val avatarMesh = SkinnedAvatarMesh(engine, scene) { _, texture, blend ->
        // Blend is the mesh's build-time decision
        // (bakedFaceBlend, step 393): a baked texture
        // carrying alpha — an alpha layer's cut-out —
        // blends its face instead of drawing solid.
        materials.unsharedFace(AVATAR_APPEARANCE, texture, blend, lighting)
    }

    /**
     * The trunk's texture upload (docs/M3-BAKED-TEXTURES.md):
     * the baked textures' decoded pixels become Filament
     * textures here, bounded to eight uploads a frame (plus a
     * 4 MiB per-frame byte cap). Created
     * lazily on the first non-null texture fetcher — a null
     * fetcher (no GetTexture cap yet) leaves every face on
     * the placeholder, never a failure. Destroyed with the
     * scene, after the body that references its textures.
     */
    private var gpuTextures: GpuTextures? = null

    /**
     * The fetcher [gpuTextures] was built with (M6 step
     * 866 — docs/M6-SCENE-CACHE.md): the registry is
     * vendored byte-identical and binds its fetcher at
     * construction, and a fetcher belongs to its
     * login's caps — so a standing registry whose
     * fetcher is not the standing login's is retired
     * whole (its media registry with it) instead of
     * fetching through a dead login forever.
     */
    private var gpuFetcher: TextureFetcher? = null

    /**
     * The wearer's ready worn-mesh attachments (docs/M3-MESH-DRAW.md):
     * one entity per READY entry, uploaded + skinned from the
     * driven pose, one caller-owned material instance per face
     * (docs/M3-ATTACHMENT-TEXTURES.md): the face's appearance
     * from the attachment object's TextureEntry and its texture
     * from the resolver's ids, uploaded through the trunk's
     * `GpuTextures` — a face with no resolved texture yet wears
     * the avatar placeholder appearance, a hidden face is not
     * uploaded at all. A face whose texture changes (landing,
     * preview promotion, re-texture) rebuilds its entry, so no
     * frame renders a face bound to a destroyed texture.
     */
    private val wornMeshDraw = WornMeshDraw(engine, scene) { _, app, texture, blend ->
        // Blend is the draw's build-time decision
        // (attachmentFaceBlend, step 393): colour alpha
        // or a bound texture carrying alpha.
        materials.unsharedFace(app, texture, blend, lighting)
    }

    /** Attachments currently drawn by [wornMeshDraw]. */
    val wornMeshDrawn: Int get() = wornMeshDraw.drawnCount

    /** Attachment faces blending on texture alpha beyond colour (step 393). */
    val attachmentTextureAlphaBlendFaces: Int get() = wornMeshDraw.textureAlphaBlendFaces

    /** Baked body faces blending on baked texture alpha (step 393). */
    val bakedTextureAlphaBlendFaces: Int get() = avatarMesh.textureAlphaBlendFaces

    /**
     * The region's ground (M6 step 395): mesh over
     * the session heightfield, holes where patches
     * have not arrived, removed whole on clear.
     */
    private val terrainDraw = TerrainDraw(engine, scene, materials)

    /** Terrain patches in the drawn mesh; 0 while no ground draws. */
    val terrainDrawnPatchCount: Int get() = terrainDraw.drawnPatchCount

    /** Whether the drawn ground claimed complete terrain (step 394 rule). */
    val terrainDrawnComplete: Boolean get() = terrainDraw.drawnCompleteTerrain

    /** Terrain detail layers bound to real textures (step 396); the rest wear fallbacks. */
    val terrainBoundDetailCount: Int get() = terrainDraw.boundDetailCount

    /**
     * The region's water surface (M6 step 397):
     * trunk quad at the handshake height, removed
     * whole when no environment stands.
     */
    private val waterDraw = WaterDraw(engine, scene, materials)

    /**
     * The region's sky dome (M6 step 398): trunk
     * icosphere under the sample's atmosphere,
     * removed whole when no environment stands.
     */
    private val skyDraw = SkyDraw(engine, scene, materials)

    /**
     * The directional sun for the lit PBR faces
     * (M6 step 400 — docs/M6-PBR-LIT.md), built at
     * init from the trunk `Lighting` defaults and
     * following the environment sample on every
     * environment change, the trunk
     * `WorldRenderer` shape: a lit material with
     * no light in the scene is black, so the sun
     * is a real scene light, never a shader
     * parameter. Shadowless — casters are the
     * shadow chunk's.
     */
    private val sunEntity: Int = EntityManager.get().create().also { sun ->
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(
                lighting.lightColor[0],
                lighting.lightColor[1],
                lighting.lightColor[2],
            )
            .intensity(PBR_SUN_INTENSITY)
            .direction(
                -lighting.lightDir[0],
                -lighting.lightDir[1],
                -lighting.lightDir[2],
            )
            .castShadows(false)
            .build(engine, sun)
        scene.addEntity(sun)
    }

    /** The scene indirect light (step 400); null until a real environment stands. */
    private var indirectLight: IndirectLight? = null

    /** The SH fingerprint the standing [indirectLight] was built from. */
    private var indirectLightFingerprint: Long? = null

    /** The intensity last applied to [indirectLight]. */
    private var indirectLightIntensity: Float = -1f

    /** The last scene-light plan applied (step 403: an
     *  arriving cubemap rebuilds the indirect light
     *  from it without waiting for the next sample). */
    private var lastSceneLight: SceneLightPlan? = null

    // The reflections cubemap (M6 step 403 —
    // docs/M6-REFLECTIONS-CUBEMAP.md): generated
    // off-thread from the resolved sky (the trunk
    // ReflectionsManager shape), installed on this
    // thread, attached through Builder.reflections.
    // Reflections only — the sky dome (step 398)
    // already draws the sky, so no cubemap skybox.
    private var reflectionsTexture: Texture? = null

    /** The cubemap the standing indirect light was built with. */
    private var indirectLightReflections: Texture? = null
    private var reflectionsFingerprint: Long? = null
    private var reflectionsRequested: Long? = null
    private var reflectionsFormatChecked = false
    private var reflectionsFormatSupported = false
    private val reflectionsGeneration = AtomicLong(0L)
    private val reflectionsReady =
        AtomicReference<ReadyReflections?>(null)
    private val reflectionsWorker =
        Executors.newSingleThreadExecutor { r ->
            Thread(r, "linkpoint-quest-cubemap").apply {
                isDaemon = true
            }
        }

    /** One worker-packed cubemap awaiting install. */
    private class ReadyReflections(
        val generation: Long,
        val plan: ReflectionsPlan,
        val levelBuffers: Array<ByteBuffer>,
    )

    /** Cubemap installs since creation (step 403). */
    var reflectionsRebuilds: Int = 0
        private set

    /** True while a reflections cubemap is attached. */
    val reflectionsInstalled: Boolean
        get() = reflectionsTexture != null

    /** Drawn prim faces on a lit PBR material right now (step 400). */
    var pbrLitFaces: Int = 0
        private set

    /**
     * Of [pbrLitFaces], the legacy faces lit
     * through `LEGACY_PRIM_PBR` (step 402) — the
     * unmaterialled world, now lit like the trunk.
     */
    var legacyLitFaces: Int = 0
        private set

    /**
     * Lit slot samplers (normal / metallic-
     * roughness / emissive) sampling a real texture
     * right now (step 401; refreshed by the rebind
     * pass).
     */
    var pbrSlotTexturesBound: Int = 0
        private set

    /** True while the sky dome draws. */
    val skyDomeDrawn: Boolean get() = skyDraw.drawn

    /** True while the water plane draws. */
    val waterDrawn: Boolean get() = waterDraw.drawn

    /** Height of the drawn water plane; null while none draws. */
    val waterDrawnHeight: Float? get() = waterDraw.drawnWaterHeight

    /** Last applied environment; water rides it between syncs. */
    private var lastEnvironment: WorldEnvironment? = null

    /** Water shader clock anchor (first drawn frame). */
    private var waterAnchorNanos: Long = 0L

    /**
     * True once the skinned body failed to build: the failure is
     * deterministic for the login (same code, same mesh, same
     * baked textures and hidden faces), so the mesh is not
     * retried every frame — the proxy keeps drawing as the
     * fallback. The latch belongs to its login (M6 step 867,
     * docs/M6-MIRROR-LANDING.md): a snapshot-provider or
     * texture-fetcher identity switch clears it, so a failure
     * the old login's textures caused never keeps the new
     * login's body on the proxy for the rest of the VR
     * session. One retry per login switch; a deterministic
     * failure re-latches on that retry.
     */
    private var avatarMeshFailed: Boolean = false

    /** True while the skinned body entity is in the scene. */
    val avatarMeshDrawn: Boolean get() = avatarMesh.drawn

    /** The latest worn-mesh state (the fetch tick's result — the draw chunk reads it). */
    var wornMeshState: WornMeshState = WornMeshState.EMPTY
        private set

    /**
     * One drawn prim face's texture binding (M6 step
     * 390, docs/M6-PRIM-TEXTURE-FEED.md): the feed the
     * resolved appearance asks for, the caller-owned
     * material instance (unshared — the shared cache
     * keys on the texture's native object, and a face
     * whose texture lands, promotes, or evicts must
     * rebind without dragging every face that shared
     * its untextured instance along), and the texture
     * bound now (null = white fallback). Since step
     * 391 the binding also carries what the
     * texture-alpha blend switch needs: the entity +
     * primitive to swap the material instance on,
     * the appearance to configure a fresh instance
     * from, and the current blend state. Faces with
     * no feed keep the shared instance and carry no
     * binding. The instance dies with the drawn
     * object in [destroyDrawn].
     */
    private class PrimFaceBinding(
        val feed: PrimTextureFeed,
        var material: MaterialInstance,
        var bound: Texture?,
        /** The renderable entity + primitive this face draws as (for material swaps). */
        val entity: Int,
        val primitiveIndex: Int,
        /** The resolved appearance the instance is configured from. */
        val appearance: FaceAppearance,
        /** The appearance's own blend choice, before texture alpha (step 391). */
        val baseBlend: Boolean,
        /** Whether the bound texture's alpha may switch this face to blend. */
        val textureAlphaBlends: Boolean,
        /** Whether [material] is currently a blend-material instance. */
        var blend: Boolean,
        /** Alpha presence of [bound] as last known; null while unbound. */
        var boundHasAlpha: Boolean?,
        /**
         * The face's lit PBR plan (M6 step 400), null
         * on the unlit path (fullbright, or no real
         * face resolved). A material face's variant
         * is fixed by its alpha mode — texture alpha
         * never swaps it — so [blend] only records
         * whether the variant is the transparent
         * one, and the rebind pass binds the sampler
         * in place. A legacy plan (step 402) is the
         * exception: its variant follows the bound
         * texture's alpha (step 391's rule), so the
         * plan itself is replaced on a swap.
         */
        var lit: PbrLitPlan? = null,
        /**
         * The lit face's feedable slots (M6 step
         * 401) and the texture bound on each now
         * (absent/null = white fallback). Empty on
         * the unlit path.
         */
        val slots: List<PbrSlotBinding> = emptyList(),
        val slotBound: MutableMap<PbrSlot, Texture?> = HashMap(),
    )

    private class FilamentDrawn(
        val entity: Int,
        val faces: List<GpuFace>,
        val apps: List<FaceAppearance?>,
        var transform: FloatArray,
        val primFaces: List<PrimFaceBinding> = emptyList(),
    )

    /** Drawn prim faces sampling a real texture right now (M6 step 390). */
    var primTexturesBound: Int = 0
        private set

    /**
     * Decoded media frames uploaded into the
     * GPU media registry (M6 step 404); zero
     * until a decoder submits frames.
     */
    var mediaFramesUploaded: Int = 0
        private set

    /** Media textures resident in the GPU registry right now (M6 step 404). */
    val mediaTexturesResident: Int
        get() = gpuTextures?.mediaTextureCount ?: 0

    /**
     * Drawn prim faces on the blend material because
     * their bound texture carries alpha, beyond the
     * appearance's own blend choice (M6 step 391;
     * refreshed by the rebind pass).
     */
    var primTextureAlphaBlendFaces: Int = 0
        private set

    private val drawn = HashMap<Long, FilamentDrawn>()
    private val tm get() = engine.transformManager
    private val rm get() = engine.renderableManager

    /** The one uploaded unit cube every proxy part shares. */
    private var avatarCube: GpuFace? = null

    /** The proxy's entities, one per [AvatarKinematics.ProxyPart]. */
    private val avatarEntities = ArrayList<Int>()

    /** The laser beam's entity (one, sharing the unit cube) — null while no beam draws. */
    private var laserEntity: Int? = null

    /** Whether the laser beam is currently drawn. */
    val laserDrawn: Boolean get() = laserEntity != null

    /** Whether the drawn laser wears the held amber rather than the panel teal (docs/M6-OBJECT-LASER-HELD.md). */
    var laserHeld: Boolean = false
        private set

    /** Whether the drawn laser wears the ground-plane violet (docs/M6-GROUND-DRAG-COLOUR.md). */
    var laserGroundPlane: Boolean = false

    /** Whether the drawn laser strikes its target (teal) rather than passing everything (dim grey, docs/M6-LASER-NO-HIT-COLOUR.md). */
    var laserHit: Boolean = false
        private set

    /** The drawn laser beam's thickness in metres, 0 while none draws (docs/M6-LASER-THICKNESS-SCALE.md). */
    var laserThicknessM: Float = 0f
        private set

    /** The hit marker's entity (one small cube at the strike, docs/M6-LASER-HIT-MARKER.md) — null while no marker draws. */
    private var laserHitMarkerEntity: Int? = null

    /** Whether the hit marker is currently drawn. */
    val laserHitMarkerDrawn: Boolean get() = laserHitMarkerEntity != null

    /** The drawn hit marker's size in metres, 0 while none draws (docs/M6-LASER-HIT-MARKER-SCALE.md). */
    var laserHitMarkerSizeM: Float = 0f
        private set

    /** The capture indicator's eye-dot entity — null while the eye dot is not drawn. */
    private var indicatorEyeEntity: Int? = null

    /** The capture indicator's face-dot entity — null while the face dot is not drawn. */
    private var indicatorFaceEntity: Int? = null

    /** The capture indicator's hand-dot entity — null while the hand dot is not drawn (M6 step 913). */
    private var indicatorHandEntity: Int? = null

    /** The capture indicator's body-dot entity — null while the body dot is not drawn (M6 step 914). */
    private var indicatorBodyEntity: Int? = null

    /** The touch highlight's edge entities — one per plan edge, empty while nothing is outlined. */
    private val highlightEntities = ArrayList<Int>()

    /** The local id of the object the highlight outlines, null while nothing is outlined. */
    var highlightLocalId: Long? = null
        private set

    /** Whether the highlight outlines a held object (a grab) rather than a hover. */
    var highlightHeld: Boolean = false
        private set

    /** Whether the highlight outlines a held ground-plane grab (violet, docs/M6-GROUND-DRAG-COLOUR.md). */
    var highlightGroundPlane: Boolean = false
        private set

    /** Highlight edges currently drawn (0 when nothing is outlined). */
    val highlightDrawn: Int get() = highlightEntities.size

    /** The drawn outline edges' thickness in metres, 0 while nothing is outlined (docs/M6-HIGHLIGHT-THICKNESS-SCALE.md). */
    var highlightThicknessM: Float = 0f
        private set

    /** How far the drawn outline stands off the faces in metres, 0 while nothing is outlined (docs/M6-HIGHLIGHT-MARGIN-SCALE.md). */
    var highlightMarginM: Float = 0f
        private set

    /** Norm of the head quaternion behind the drawn indicator plan, 0 while no plan stands (docs/M6-CAPTURE-INDICATOR-QUAT.md). */
    var captureIndicatorHeadQuatNorm: Double = 0.0
        private set

    /** Capture-indicator dots currently drawn (0 to 4). */
    val captureIndicatorDrawn: Int
        get() = (if (indicatorEyeEntity != null) 1 else 0) +
            (if (indicatorFaceEntity != null) 1 else 0) +
            (if (indicatorHandEntity != null) 1 else 0) +
            (if (indicatorBodyEntity != null) 1 else 0)

    /**
     * One drawn nameplate (M5 social, docs/M5-SOCIAL.md): the
     * entity, its uploaded text texture, and the caller-owned
     * material instance bound to it — all three die together
     * when the resident leaves or the text resolves. The own
     * plate (M6 step 142, docs/M6-OWN-NAMEPLATE.md) rides
     * the same record, keyed by our own agent id, and its
     * [subText] is the group line — a tag change rebuilds
     * it the same way a name resolving does.
     */
    private class NameplateDrawn(
        val entity: Int,
        val texture: Texture,
        val material: MaterialInstance,
        var text: String,
        var subText: String? = null,
    )

    /** Nameplates currently drawn, by agent id. */
    private val nameplates = HashMap<UUID, NameplateDrawn>()

    /** The one uploaded nameplate quad every plate shares. */
    private var nameplateFace: GpuFace? = null

    /**
     * The wearer's own plate, planned this frame from the
     * driven pose's anchor (M6 step 142): null while no
     * driven pose stands, so no plate draws before the
     * first driven frame. Planned in [updateAvatar] and
     * merged into the plates in [updateNameplates], which
     * only runs with a snapshot — no region, no own plate.
     */
    private var ownPlate: Nameplate? = null

    /** The latest presence (the scene computes it from the snapshot each frame). */
    var lastPresence: ResidentPresence = ResidentPresence.EMPTY
        private set

    /** The (agent, text) set the listener last heard, so motion alone never re-fires it. */
    private var lastPlateSignature: Set<Pair<UUID, String>> = emptySet()

    /**
     * The presence either listener last heard (step 843):
     * the motion gate judges against this, so small steps
     * accumulate until they cross the report threshold.
     */
    private var lastNotifiedPresence: ResidentPresence = ResidentPresence.EMPTY

    /** Nameplates currently drawn (0 when nobody is in range — the own plate counts when it draws). */
    val nameplatesDrawn: Int get() = nameplates.size

    /** The largest distance scale among the drawn plates, 0 while none draw (docs/M6-NAMEPLATE-SCALE.md). */
    var nameplateMaxScale: Float = 0f
        private set

    /** True while the wearer's own plate is drawn above their avatar mesh. */
    val ownNameplateDrawn: Boolean
        get() = ownPlate != null && nameplates.containsKey(ownPlate!!.agentId)

    /** Proxy parts currently drawn (0 when no driven pose is up). */
    var avatarParts: Int = 0
        private set

    /** The last sync's stats (sky-only until a snapshot arrives). */
    var stats: WorldStats = WorldStats()
        private set

    /**
     * The snapshot provider the standing caches were
     * built under (M6 step 866 — docs/M6-SCENE-CACHE.md):
     * one provider object per login, so an identity
     * change is a login change even when no null
     * snapshot frame falls between the two.
     */
    private var standingProvider: WorldSnapshotProvider? = null

    /** True while a non-null snapshot's caches stand uncleared. */
    private var worldCacheStanding: Boolean = false

    /** Whether the scene has been destroyed. */
    var destroyed: Boolean = false
        private set

    override fun update(
        dtSeconds: Float,
        nowNanos: Long,
        headPosition: DoubleArray,
        pixelAngle: Float?,
    ) {
        if (destroyed) return
        // A finished reflections cubemap installs
        // before anything draws this frame (step
        // 403), so no frame samples a retired one.
        pollReflections()
        // The prim texture feed (M6 step 390) runs
        // first: its fetches/uploads can evict or
        // promote textures the baked/attachment faces
        // also sample, and updateAvatar below rebuilds
        // those faces on the fresh references the same
        // frame — no frame renders a face bound to a
        // destroyed texture. It also opens the upload
        // budget's frame (beginFrame, once per update).
        rebindPrimTextures()
        // The proxy does not need a region snapshot — the wearer's
        // own pose draws whenever a driven frame exists, even
        // before login, so it updates ahead of the object sync.
        updateAvatar(headPosition)
        // The ground (M6 steps 395+396) updates ahead
        // of the snapshot check so a crossing clear or
        // disconnect removes it the same frame the
        // heightfield empties, snapshot or not. The
        // handshake info/grid ride the same frame
        // read; the detail layers bind through the
        // texture upload the prim pass already opened
        // this frame (its budget frame stands).
        terrainDraw.setLight(
            lighting,
            headPosition[0].toFloat(),
            headPosition[1].toFloat(),
            headPosition[2].toFloat(),
        )
        val terrain = terrainProvider?.invoke()
        terrainDraw.update(
            terrain?.heightfield, terrain?.info,
            terrain?.gridX ?: 0, terrain?.gridY ?: 0,
            nowNanos, gpuTextures,
        )
        val provider = snapshotProvider?.invoke()
        if (provider !== standingProvider) {
            // A different login's provider (step 866):
            // the old login's caches go whole, even if
            // its replacement's first snapshot is
            // already standing and no null frame fell
            // between the two logins.
            standingProvider = provider
            // The mesh-failure latch is the old
            // login's too (step 867): the new login
            // gets its one retry next frame, when
            // updateAvatar runs again.
            avatarMeshFailed = false
            clearWorldCache()
        }
        val snapshot = provider?.snapshot()
        if (snapshot == null) {
            // No region: the standing world goes whole
            // (step 866) — drawn objects, sync diff,
            // environment, plates — and the listener
            // hears the empty presence, so the status
            // line drops the count with the world. No
            // session, no invented sea, no old region
            // left standing in the sky.
            clearWorldCache()
            return
        }
        worldCacheStanding = true
        // M6 step 404: decoded media frames upload
        // into the GPU media registry before the
        // sync, so a face switching to PLAYING this
        // snapshot already has its first frame
        // resident to bind; idle media textures
        // prune on the viewer's 30 s rule. No GPU
        // registry yet (no texture fetcher) drops
        // the frames — the next frame recreates
        // the texture cleared, per updateMediaFrame.
        if (snapshot.mediaFrames.isNotEmpty()) {
            ensureGpuTextures()?.let { gpu ->
                for (upload in snapshot.mediaFrames) {
                    if (gpu.updateMediaFrame(
                            upload.mediaTextureId, upload.frame,
                            upload.backgroundColorArgb, upload.clearFirst,
                        )
                    ) {
                        mediaFramesUploaded++
                    }
                }
            }
        }
        gpuTextures?.pruneMediaTextures(System.currentTimeMillis())
        // The rig's triples are doubles; the scene types are floats.
        val head = FloatArray(3) { headPosition[it].toFloat() }
        // The nameplates (M5 social): presence from this frame's
        // snapshot, drawn before the object sync — a resident
        // who just arrived plates this frame, not after the
        // sync's 500 ms throttle, and a plate follows motion
        // every frame.
        updateNameplates(snapshot, head)
        val derendered = derenderedProvider?.invoke() ?: emptySet()
        val plan = sync.sync(snapshot, head, nowNanos, derendered)
        stats = plan.stats
        if (plan.synced && plan.environmentChanged) {
            lastEnvironment = plan.environment
        }
        // The water plane (M6 step 397) refreshes
        // camera/time every frame over the last
        // applied environment — ahead of the sync
        // throttle return, so waves never freeze
        // between syncs; no environment (or a
        // hand-built one without sample fields)
        // removes the plane whole.
        if (waterAnchorNanos == 0L || nowNanos < waterAnchorNanos) {
            waterAnchorNanos = nowNanos
        }
        waterDraw.update(
            planWaterPlane(
                lastEnvironment, head,
                waterTimeSeconds(waterAnchorNanos, nowNanos),
                pixelAngle,
            ),
        )
        // The sky dome (M6 step 398) rides the same
        // last applied environment: built on the
        // first real sample, removed whole when
        // none stands.
        skyDraw.update(planSkyDome(lastEnvironment))
        if (!plan.synced) return
        if (plan.environmentChanged && plan.environment != null) {
            val env = plan.environment
            lighting.sky = env.sky.copyOf()
            lighting.lightDir = env.lightDir.copyOf()
            lighting.lightColor = env.lightColor.copyOf()
            lighting.ambient = env.ambient.copyOf()
            lighting.waterHeight = env.waterHeight
            skybox.setColor(lighting.sky[0], lighting.sky[1], lighting.sky[2], 1f)
            materials.relight(lighting)
            // The prim faces' caller-owned instances
            // (M6 step 390) are not in the shared cache
            // relight walks — re-apply the light to
            // them here, or textured prims would keep
            // the old environment forever. Lit faces
            // (step 400) take no light trio — their
            // fog block follows the water height, and
            // the scene sun + indirect light below
            // carry the sample itself.
            for (d in drawn.values) {
                for (binding in d.primFaces) {
                    if (binding.lit != null) {
                        materials.applyLitFog(binding.material, lighting)
                    } else {
                        materials.applyLight(binding.material, lighting)
                    }
                }
            }
            applySceneLight(
                planSceneLight(env), planReflections(env),
            )
        }
        for (localId in plan.destroys) destroyDrawn(localId)
        for (create in plan.creates) buildDrawn(create)
        for (update in plan.updates) {
            val d = drawn[update.localId] ?: continue
            tm.setTransform(tm.getInstance(d.entity), update.transform)
            d.transform = update.transform
        }
    }

    /**
     * Builds one object's renderable, mirroring the trunk's
     * `buildDrawn`: one entity, one primitive per face, the
     * face's appearance (or the white / avatar fallback), the
     * union bounding box, culling on, no shadows — and the
     * plan's transform applied at once, so the object never
     * renders a frame at the origin.
     */
    private fun buildDrawn(create: SyncCreate) {
        val obj = create.obj
        val faces = create.faces.faces.map { Geometry.upload(engine, it) }
        if (faces.isEmpty()) return
        val entity = EntityManager.get().create()
        tm.create(entity)
        val b = RenderableManager.Builder(faces.size)
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var minZ = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var maxZ = -Float.MAX_VALUE
        val apps = ArrayList<FaceAppearance?>()
        val primFaces = ArrayList<PrimFaceBinding>()
        for ((i, f) in faces.withIndex()) {
            // M6 steps 388+389: the face resolves
            // through its cached GLTF material
            // override and its arrived base material
            // asset (override → base → sDefault; the
            // colour multiply and blend choice land
            // there). M6 step 390: the resolved
            // texture id now feeds the face — a
            // resident texture binds at build, a
            // pending one binds on the rebind pass
            // when it lands (peekResident here, never
            // get: an upload/eviction inside buildDrawn
            // could destroy a texture the avatar faces
            // bound earlier this frame; the rebind
            // pass runs before them next frame).
            // M6 step 404: only a PLAYING media
            // face resolves to its media texture;
            // resolved-but-unplayed media keeps
            // the diffuse/material texture.
            val mediaPlaying = f.faceIndex in create.mediaPlayingFaceIndices
            val resolved = resolvedFaceAppearance(
                obj, f.faceIndex, create.overrides,
                mediaPlaying = mediaPlaying,
                parcelMediaTextureId =
                    create.parcelMediaTextureId,
            ) { create.baseMaterials[it] }
            apps += resolved.appearance
            val app = resolved.appearance ?: if (obj.isAvatar) AVATAR_APPEARANCE else WHITE_APPEARANCE
            b.geometry(i, RenderableManager.PrimitiveType.TRIANGLES, f.vb, f.ib, 0, f.indexCount)
            val feed = primTextureFeed(
                resolved.appearance,
                if (mediaPlaying) {
                    obj.mediaTextureIds.getOrNull(f.faceIndex)
                        // Step 412: parcel faces feed
                        // resident-only under the
                        // parcel media id.
                        ?: create.parcelMediaTextureId
                } else {
                    null
                },
            )
            // Step 400: a face with a resolved GLTF
            // material takes the trunk lit variant;
            // step 402: a legacy face lights through
            // LEGACY_PRIM_PBR the same way (only
            // fullbright and no-real-face fallbacks
            // stay unlit). A lit face owns its
            // instance even with no texture feed, so
            // it rides the same binding record and
            // dies with the object.
            var lit = planPbrLit(
                app, resolved.rawColor, resolved.pbr,
                resolved.blend, resolved.baseTextureFromMaterial,
            )
            if (feed is PrimTextureFeed.None && lit == null) {
                b.material(i, materials.face(app, null, resolved.blend, lighting))
            } else {
                val resident = when (feed) {
                    is PrimTextureFeed.Asset ->
                        gpuTextures?.peekResident(feed.textureId)
                    is PrimTextureFeed.Media ->
                        gpuTextures?.peekResident(feed.textureId)
                    is PrimTextureFeed.None -> null
                }
                val texture = resident?.texture
                // Step 391: a resident texture that
                // carries alpha blends a legacy face
                // from the first frame; a pending
                // one switches on the rebind pass
                // when it lands. A material face's
                // variant is its alpha mode's, never
                // the texture's; a legacy lit face
                // (step 402) takes the blend lit
                // variant under the same rule.
                val blend = if (lit != null && !lit.legacy) {
                    lit.variant == PbrLitVariant.BLEND
                } else {
                    primFaceBlend(
                        resolved.blend, resolved.textureAlphaBlends,
                        feed, resident?.hasAlpha,
                    )
                }
                if (lit != null && lit.legacy) {
                    lit = lit.forTextureAlphaBlend(blend)
                }
                // Step 401: a lit face's slot textures
                // feed like its base — resident binds
                // at build (peekResident, never get,
                // for the same reason as the base),
                // the rest land on the rebind pass.
                val slots = lit?.let { pbrSlotBindings(it) }
                    ?: emptyList()
                val slotBound = HashMap<PbrSlot, Texture?>()
                for (slot in slots) {
                    slotBound[slot.slot] =
                        gpuTextures?.peekResident(slot.textureId)?.texture
                }
                val material = if (lit != null) {
                    materials.unsharedLitFace(
                        lit, app, texture, lighting, slotBound,
                    )
                } else {
                    materials.unsharedFace(app, texture, blend, lighting)
                }
                primFaces += PrimFaceBinding(
                    feed, material, texture,
                    entity, i, app,
                    resolved.blend, resolved.textureAlphaBlends,
                    blend, resident?.hasAlpha,
                    lit, slots, slotBound,
                )
                b.material(i, material)
            }
            val bx = f.bounds
            val ctr = bx.center
            val h = bx.halfExtent
            minX = minOf(minX, ctr[0] - h[0])
            minY = minOf(minY, ctr[1] - h[1])
            minZ = minOf(minZ, ctr[2] - h[2])
            maxX = maxOf(maxX, ctr[0] + h[0])
            maxY = maxOf(maxY, ctr[1] + h[1])
            maxZ = maxOf(maxZ, ctr[2] + h[2])
        }
        b.boundingBox(
            Box(
                (minX + maxX) / 2, (minY + maxY) / 2, (minZ + maxZ) / 2,
                (maxX - minX) / 2, (maxY - minY) / 2, (maxZ - minZ) / 2,
            ),
        )
        b.culling(true).castShadows(false).receiveShadows(false)
        b.build(engine, entity)
        scene.addEntity(entity)
        tm.setTransform(tm.getInstance(entity), create.transform)
        drawn[obj.localId] = FilamentDrawn(entity, faces, apps, create.transform, primFaces)
        pbrLitFaces += primFaces.count { it.lit != null }
        legacyLitFaces += primFaces.count { it.lit?.legacy == true }
    }

    /**
     * Apply one environment's scene light (M6
     * step 400): the sun follows the sample's
     * direction and colour; the indirect light
     * rebuilds only when the SH fingerprint moves
     * (the trunk `IndirectLightManager` rule —
     * intensity alone updates in place). A null
     * plan (no real environment) removes the
     * indirect light whole; the sun stands at its
     * last sample, invisible without lit faces.
     */
    private fun applySceneLight(
        plan: SceneLightPlan?,
        reflections: ReflectionsPlan? = null,
    ) {
        if (plan == null) {
            clearIndirectLight()
            return
        }
        lastSceneLight = plan
        requestReflections(reflections)
        val lm = engine.lightManager
        val sun = lm.getInstance(sunEntity)
        if (sun != 0) {
            lm.setDirection(
                sun,
                plan.sunDirection[0],
                plan.sunDirection[1],
                plan.sunDirection[2],
            )
            lm.setColor(
                sun, plan.sunColor[0], plan.sunColor[1], plan.sunColor[2],
            )
        }
        val fingerprint = DynamicSH.fingerprint(plan.shIrradiance, 0f)
        val existing = indirectLight
        if (existing != null &&
            fingerprint == indirectLightFingerprint &&
            reflectionsTexture === indirectLightReflections
        ) {
            if (kotlin.math.abs(
                    plan.iblIntensity - indirectLightIntensity,
                ) >= 1e-3f
            ) {
                existing.intensity = plan.iblIntensity
                indirectLightIntensity = plan.iblIntensity
            }
            return
        }
        val builder = IndirectLight.Builder()
            .irradiance(3, plan.shIrradiance)
            .intensity(plan.iblIntensity)
        // Builder.reflections is build-time only
        // (no post-hoc attach) — the trunk
        // IndirectLightManager rule, step 403.
        reflectionsTexture?.let { builder.reflections(it) }
        val built = builder.build(engine)
        indirectLightReflections = reflectionsTexture
        indirectLight = built
        scene.indirectLight = built
        if (existing != null) engine.destroyIndirectLight(existing)
        indirectLightFingerprint = fingerprint
        indirectLightIntensity = plan.iblIntensity
    }

    /** Remove the indirect light whole (no environment stands). */
    private fun clearIndirectLight() {
        // The cubemap goes with it (step 403): no
        // environment, no invented sky reflections;
        // in-flight generation is invalidated.
        reflectionsGeneration.incrementAndGet()
        reflectionsReady.set(null)
        reflectionsRequested = null
        reflectionsFingerprint = null
        lastSceneLight = null
        val existing = indirectLight
        if (existing != null) {
            scene.indirectLight = null
            engine.destroyIndirectLight(existing)
            indirectLight = null
            indirectLightFingerprint = null
            indirectLightIntensity = -1f
        }
        indirectLightReflections = null
        reflectionsTexture?.let { engine.destroyTexture(it) }
        reflectionsTexture = null
    }

    /**
     * Dispatch cubemap generation when the sky
     * fingerprint moved (step 403, the trunk
     * ReflectionsManager gate). Never blocks this
     * thread on [DynamicCubemap.generate]; an
     * unsupported R11F_G11F_B10F format leaves the
     * irradiance-only light standing, never faked.
     */
    private fun requestReflections(plan: ReflectionsPlan?) {
        if (plan == null) return
        if (!reflectionsFormatChecked) {
            reflectionsFormatSupported =
                Texture.isTextureFormatSupported(
                    engine,
                    Texture.InternalFormat.R11F_G11F_B10F,
                )
            reflectionsFormatChecked = true
        }
        if (!reflectionsFormatSupported) return
        if (!reflectionsNeedsGenerate(
                plan, reflectionsFingerprint,
                reflectionsRequested,
            )
        ) return
        val generation =
            reflectionsGeneration.incrementAndGet()
        reflectionsRequested = plan.fingerprint
        reflectionsReady.set(null)
        reflectionsWorker.execute {
            if (reflectionsGeneration.get() != generation) {
                return@execute
            }
            val cubemap = try {
                DynamicCubemap.generate(plan.sky, plan.state)
            } catch (_: Exception) {
                return@execute
            }
            if (reflectionsGeneration.get() != generation) {
                return@execute
            }
            val buffers = Array(plan.levels) { level ->
                cubemap.levelBuffer(level)
            }
            val ready = ReadyReflections(
                generation, plan, buffers,
            )
            if (reflectionsGeneration.get() == generation) {
                reflectionsReady.set(ready)
            }
        }
    }

    /**
     * Install a finished cubemap on this thread
     * (step 403): upload every mip level (one
     * contiguous 6-face slab per level, the trunk
     * shape), swap it in, rebuild the indirect
     * light around it, then retire the old
     * texture — consumers never sample a
     * destroyed one. Stale results (superseded
     * fingerprint, cleared environment) drop.
     */
    private fun pollReflections() {
        val ready = reflectionsReady.getAndSet(null) ?: return
        if (ready.generation != reflectionsGeneration.get() ||
            ready.plan.fingerprint != reflectionsRequested
        ) return
        val plan = ready.plan
        val texture = try {
            Texture.Builder()
                .width(plan.size).height(plan.size)
                .levels(plan.levels)
                .sampler(Texture.Sampler.SAMPLER_CUBEMAP)
                .format(Texture.InternalFormat.R11F_G11F_B10F)
                // Usage.DEFAULT whole from the plan:
                // UPLOADABLE is load-bearing (#758).
                .usage(plan.usage)
                .build(engine)
        } catch (_: Exception) {
            reflectionsRequested = null
            return
        }
        try {
            for (level in 0 until plan.levels) {
                val levelSize = plan.levelSize(level)
                texture.setImage(
                    engine, level, 0, 0, 0,
                    levelSize, levelSize, plan.faceCount,
                    Texture.PixelBufferDescriptor(
                        ready.levelBuffers[level],
                        Texture.Format.RGB,
                        Texture.Type.UINT_10F_11F_11F_REV,
                    ),
                )
            }
        } catch (_: Exception) {
            engine.destroyTexture(texture)
            reflectionsRequested = null
            return
        }
        val old = reflectionsTexture
        reflectionsTexture = texture
        reflectionsFingerprint = plan.fingerprint
        reflectionsRebuilds++
        // Rebuild the indirect light around the new
        // cubemap from the last sample; the old
        // texture retires only after that rebuild.
        lastSceneLight?.let { applySceneLight(it) }
        if (old != null && old !== reflectionsTexture) {
            engine.destroyTexture(old)
        }
    }

    /**
     * The texture upload, created lazily on the first
     * non-null fetcher (no GetTexture cap yet leaves
     * every face untextured, never a failure). The
     * destroy callback (M6 step 390) rebinds prim
     * faces bound to a texture about to be destroyed
     * — preview promotion hands the replacement,
     * eviction hands null and the face falls back to
     * white until the rebind pass re-fetches it — so
     * no material instance ever samples a destroyed
     * texture. The baked/attachment faces rebuild on
     * fresh references in [updateAvatar] each frame,
     * after this frame's prim pass.
     */
    private fun ensureGpuTextures(): GpuTextures? {
        val fetcher = textureFetcher?.invoke()
        if (gpuTextures != null && fetcher != null &&
            fetcher !== gpuFetcher
        ) {
            // The standing registry fetches through a
            // dead login's caps (step 866): retire it
            // whole — media registry included — after
            // the drawn faces bound to its textures
            // clear. The avatar, worn draw, and terrain
            // detail rebuild/rebind from the fresh
            // registry later this same frame, before
            // anything renders. The mesh-failure
            // latch clears with the registry (step
            // 867), so the body retries this same
            // frame on the new login's textures.
            avatarMeshFailed = false
            clearWorldCache()
            gpuTextures?.destroy()
            gpuTextures = null
            gpuFetcher = null
        }
        gpuTextures?.let { return it }
        if (fetcher == null) return null
        return GpuTextures(engine, fetcher).also { created ->
            gpuFetcher = fetcher
            created.onBeforeDestroyTexture = { _, old, replacement ->
                // The ground's detail layers (step 396)
                // rebind ahead of the destroy too.
                terrainDraw.onTextureDestroyed(old, replacement)
                for (d in drawn.values) {
                    for (binding in d.primFaces) {
                        if (binding.bound === old) {
                            // The callback carries no alpha
                            // presence for the replacement:
                            // promotion keeps the old
                            // texture's (same asset; the
                            // rebind pass reconciles from
                            // the uploaded texture next
                            // frame), eviction unbinds and
                            // the blend switch falls back
                            // to the appearance alone.
                            applyPrimFaceState(
                                binding, replacement,
                                if (replacement != null) binding.boundHasAlpha else null,
                            )
                        }
                        // Step 401: a slot sampler bound
                        // to the dying texture rebinds
                        // ahead of the destroy too —
                        // promotion hands the
                        // replacement, eviction falls
                        // back to white + factor.
                        for (slot in binding.slots) {
                            if (binding.slotBound[slot.slot] === old) {
                                materials.bindLitSlot(
                                    binding.material, slot.slot,
                                    replacement,
                                )
                                binding.slotBound[slot.slot] =
                                    replacement
                            }
                        }
                    }
                }
            }
            gpuTextures = created
        }
    }

    /** Bind [texture] (or the white fallback) on one prim face's instance. */
    private fun bindPrimTexture(binding: PrimFaceBinding, texture: Texture?) {
        binding.material.setParameter("uUseTexture", if (texture != null) 1f else 0f)
        binding.material.setParameter("uTexture", texture ?: materials.white, materials.sampler)
        binding.bound = texture
    }

    /**
     * Put one prim face on [texture] (null = white
     * fallback) with the blend state [primFaceBlend]
     * decides from [hasAlpha] (M6 step 391). Blend is
     * a material-level choice — `prim` vs `prim_blend`
     * — so a switch replaces the caller-owned instance
     * on the renderable primitive and destroys the old
     * one only after the swap, never leaving the
     * primitive pointing at a destroyed instance; no
     * switch rebinds the sampler in place as step 390
     * did. The fresh instance is configured whole
     * (appearance + texture + current lighting), so a
     * swap loses nothing the old instance carried.
     */
    private fun applyPrimFaceState(
        binding: PrimFaceBinding,
        texture: Texture?,
        hasAlpha: Boolean?,
    ) {
        val lit = binding.lit
        if (lit != null && !lit.legacy) {
            // Step 400: the material lit variant is
            // fixed by the alpha mode; arrival,
            // promotion and eviction only rebind the
            // sampler.
            bindPrimTexture(binding, texture)
            binding.boundHasAlpha = if (texture != null) hasAlpha else null
            return
        }
        if (lit != null) {
            // Step 402: a legacy lit face follows
            // step 391's texture-alpha rule between
            // the opaque and blend lit variants — a
            // switch replaces the caller-owned
            // instance whole (plan + appearance +
            // texture + current lighting; legacy
            // plans carry no slots), no switch
            // rebinds the sampler in place.
            val desired = primFaceBlend(
                binding.baseBlend, binding.textureAlphaBlends,
                binding.feed, hasAlpha,
            )
            if (desired == binding.blend) {
                bindPrimTexture(binding, texture)
            } else {
                val plan = lit.forTextureAlphaBlend(desired)
                val fresh = materials.unsharedLitFace(
                    plan, binding.appearance, texture, lighting,
                )
                rm.setMaterialInstanceAt(
                    rm.getInstance(binding.entity),
                    binding.primitiveIndex, fresh,
                )
                engine.destroyMaterialInstance(binding.material)
                binding.material = fresh
                binding.lit = plan
                binding.blend = desired
                binding.bound = texture
            }
            binding.boundHasAlpha = if (texture != null) hasAlpha else null
            return
        }
        val desired = primFaceBlend(
            binding.baseBlend, binding.textureAlphaBlends,
            binding.feed, hasAlpha,
        )
        if (desired == binding.blend) {
            bindPrimTexture(binding, texture)
        } else {
            val fresh = materials.unsharedFace(
                binding.appearance, texture, desired, lighting,
            )
            rm.setMaterialInstanceAt(
                rm.getInstance(binding.entity), binding.primitiveIndex, fresh,
            )
            engine.destroyMaterialInstance(binding.material)
            binding.material = fresh
            binding.blend = desired
            binding.bound = texture
        }
        binding.boundHasAlpha = if (texture != null) hasAlpha else null
    }

    /**
     * The prim texture feed's per-frame pass (M6 step
     * 390, docs/M6-PRIM-TEXTURE-FEED.md): every drawn
     * face with a feed asks for its texture — asset
     * faces through `GpuTextures.get` (which requests
     * the download, shows a preview mip while the
     * full decode runs, and bounds uploads per frame;
     * asking every frame also marks the texture used,
     * so the LRU never evicts what is drawn), media
     * faces resident-only (their ids are viewer-local,
     * never fetched). A face whose available texture
     * changed binds it; one whose texture vanished
     * (evicted under budget pressure) unbinds to
     * white and re-fetches next frame. Runs at the
     * head of [update], before the avatar faces, and
     * opens the upload budget's frame.
     */
    private fun rebindPrimTextures() {
        val gpu = ensureGpuTextures() ?: return
        gpu.beginFrame()
        var bound = 0
        var alphaBlend = 0
        var slotBoundCount = 0
        for (d in drawn.values) {
            for (binding in d.primFaces) {
                // Step 401: the lit slots feed on the
                // same pass and the same identity
                // rule as the base texture — asking
                // every frame marks each slot texture
                // used, so the LRU never evicts what
                // is drawn; a vanished one unbinds to
                // white and re-fetches next frame.
                for (slot in binding.slots) {
                    val available = gpu.get(slot.textureId)?.texture
                    when (primTextureAction(
                        binding.slotBound[slot.slot], available,
                    )) {
                        PrimTextureAction.BIND,
                        PrimTextureAction.UNBIND -> {
                            materials.bindLitSlot(
                                binding.material, slot.slot,
                                available,
                            )
                            binding.slotBound[slot.slot] = available
                        }
                        PrimTextureAction.KEEP -> Unit
                    }
                    if (binding.slotBound[slot.slot] != null) {
                        slotBoundCount++
                    }
                }
                val available = when (val feed = binding.feed) {
                    is PrimTextureFeed.Asset -> gpu.get(feed.textureId)
                    is PrimTextureFeed.Media -> gpu.peekResident(feed.textureId)
                    is PrimTextureFeed.None -> null
                }
                when (primTextureAction(binding.bound, available?.texture)) {
                    PrimTextureAction.BIND -> applyPrimFaceState(
                        binding, available?.texture, available?.hasAlpha,
                    )
                    PrimTextureAction.UNBIND -> applyPrimFaceState(binding, null, null)
                    PrimTextureAction.KEEP -> {
                        // Same texture object, but the
                        // blend state can still owe a
                        // reconciliation: a promotion the
                        // destroy callback bound without
                        // alpha knowledge, or a preview
                        // whose alpha presence the full
                        // decode revises. Reconcile from
                        // the available texture every
                        // frame; steady state is a no-op.
                        if (available != null &&
                            primFaceBlend(
                                binding.baseBlend, binding.textureAlphaBlends,
                                binding.feed, available.hasAlpha,
                            ) != binding.blend
                        ) {
                            applyPrimFaceState(
                                binding, available.texture, available.hasAlpha,
                            )
                        } else if (available != null) {
                            binding.boundHasAlpha = available.hasAlpha
                        }
                    }
                }
                if (binding.bound != null) bound++
                if (binding.blend && !binding.baseBlend) alphaBlend++
            }
        }
        primTexturesBound = bound
        primTextureAlphaBlendFaces = alphaBlend
        pbrSlotTexturesBound = slotBoundCount
    }

    /**
     * Draws the wearer's driven pose as the proxy (docs/M3-AVATAR-PROXY.md):
     * forward kinematics over the latest driven bone map, anchored so
     * the FK head lands on the rig head position, one unit-cube
     * entity per proxy part. The cube is uploaded once and shared;
     * entities are rebuilt only when the part count changes (a joint
     * appearing or dropping), otherwise their transforms are updated
     * in place. No driven pose — or a pose with no head to anchor
     * on — hides the proxy. This path does no I/O; if it throws,
     * the renderer's eye render fails that eye (counted) and the
     * loop continues — the proxy never wedges a frame.
     *
     * The skinned system body (docs/M3-AVATAR-MESH.md) rides the
     * same driven pose first: the bridge turns the driven bone
     * map into the trunk rig pose, the mesh's bone matrices
     * follow every frame, and the mesh head is anchored on the
     * rig head position like the proxy's. While the body draws,
     * the proxy hides — the body IS the pose now, and the boxes
     * would poke through it. A mesh build failure is terminal
     * for the session (same code, same mesh) and falls back to
     * the proxy instead of failing the eye.
     *
     * The M4 snap-turn offset (docs/M4-TOUCH-LOCOMOTION.md,
     * step 2) turns the whole local avatar — system body,
     * worn-mesh attachments, and proxy alike — by the frame
     * loop's mirrored locomotion yaw, the same offset the grid
     * already sees. Every turn pivots on the tracked head's
     * vertical line ([AvatarTurn]): the mesh head stays pinned
     * to the tracked head while the body turns beneath it, and
     * the bone palettes (rig space, from the unturned pose)
     * stay valid because the entity transforms carry the turn.
     */
    private fun updateAvatar(headPosition: DoubleArray) {
        // The panel pointer's laser (M4 step 3): one thin teal
        // beam from the pointing controller to the panel hit (or
        // to max length off-panel), drawn before anything that
        // can early-return below — the panel is up before login,
        // when there is no driven pose yet, and the laser matters
        // most then.
        updateLaser()
        // The capture indicator (M5 step 5): the dots draw before
        // anything that can early-return below, like the laser —
        // they matter in-world after login, when there may be no
        // driven pose yet, and they must never flicker on a frame
        // the avatar update skips.
        updateCaptureIndicator()
        // The touch highlight (M6 step 25): the struck object's
        // outline, drawn before anything that can early-return
        // below, like the laser — it matters while the wearer
        // points at the world, when there may be no driven pose
        // yet, and it must never flicker on a frame the avatar
        // update skips.
        updateHighlight()
        val pose = avatarPoseProvider?.invoke()
        val rigHead = Vec3(headPosition[0].toFloat(), headPosition[1].toFloat(), headPosition[2].toFloat())
        // The snap-turn yaw offset (M4 step 2): the frame
        // loop's mirrored locomotion intent, read once per
        // frame so body, attachments, and proxy all turn by
        // the same amount. A null provider (or no intent yet)
        // is 0 — the avatar faces play-space +X, as before.
        // AvatarTurn is exact identity at 0, so the unturned
        // path is bit-identical to the old one.
        val yawOffset = yawOffsetProvider?.invoke() ?: 0f
        val turn = AvatarTurn.rotation(yawOffset)
        var bridged: BridgedPose? = pose?.let {
            AvatarPoseBridge.avatarPoseFromDriven(
                it.bones.mapValues { (_, drive) -> drive.rotation },
                it.rootPosition,
            )
        }
        // The worn-mesh fetch tick (docs/M3-MESH-FETCH.md): once
        // per frame, with the bridged pose for the anchors (null
        // before the first driven frame — the fetch still runs,
        // the anchors resolve when a pose exists). Runs before
        // the body update below so this frame's BoM auto-hide
        // (hidden slots from the tick) applies to this frame's
        // body, and before the proxy early-return so fetches
        // start even while the system body draws.
        // Step 865: the resolver is the standing login's,
        // read per frame; no resolver (between logins)
        // clears the state, so the old login's attachments
        // never draw into the new one.
        val wornMesh = wornMeshProvider?.invoke()
        wornMeshState = wornMesh?.update(bridged?.pose)
            ?: WornMeshState.EMPTY
        // The baked-texture tick (docs/M3-BAKED-TEXTURES.md):
        // once per frame, the resolver's ids become Filament
        // textures through the trunk's GpuTextures (created
        // lazily on the first non-null fetcher; eight uploads a
        // frame at most, so a burst of arrivals never stalls
        // one frame). A preview mip shows while the full
        // decode runs and is promoted in place — the body
        // rebuilds on the new texture reference the same
        // frame, so no frame renders a face bound to a
        // destroyed texture. An invisible baked slot hides
        // its face, merged into the BoM auto-hide set.
        val baked = bakedTexturesProvider?.invoke()?.update()
        // Created lazily on the first non-null fetcher;
        // the upload budget's frame opened in the prim
        // rebind pass at the head of update (M6 step
        // 390), so baked/attachment/prim uploads share
        // one per-frame bound.
        val gpu = ensureGpuTextures()
        val faceTextures = HashMap<Int, GpuTexture>()
        baked?.faceIds?.forEachIndexed { faceIndex, id ->
            // The whole uploaded texture, not just the
            // Filament handle: its alpha presence decides
            // the face's blend at build (step 393).
            if (id != null) gpu?.get(id)?.let { faceTextures[faceIndex] = it }
        }
        // The attachment-face-texture tick
        // (docs/M3-ATTACHMENT-TEXTURES.md): once per frame, the
        // resolver's ids become Filament textures through the
        // same GpuTextures upload (eight uploads a frame at most
        // across both resolvers, so a burst of arrivals never
        // stalls one frame). A preview mip shows while the full
        // decode runs and is promoted in place — the draw
        // rebuilds the entry on the new texture reference the
        // same frame, so no frame renders a face bound to a
        // destroyed texture. An invisible face hides instead of
        // texturing (the plan carries the hidden flag; the draw
        // skips the face). A null gpu (no GetTexture cap yet)
        // leaves every face on the placeholder, never a failure.
        val attachmentFaces = attachmentFaceTexturesProvider?.invoke()?.update(wornMeshState)
        val attachmentTextures = HashMap<Long, Map<Int, GpuTexture>>()
        attachmentFaces?.faces?.forEach { (localId, perFace) ->
            val up = HashMap<Int, GpuTexture>()
            for ((faceIndex, face) in perFace) {
                val id = face.textureId ?: continue
                // Whole uploaded texture: alpha presence
                // decides blend at build (step 393).
                gpu?.get(id)?.let { up[faceIndex] = it }
            }
            if (up.isNotEmpty()) attachmentTextures[localId] = up
        }
        val hiddenFaces = hiddenBodyFaceIndices(wornMeshState.hiddenClassicSlots) +
            (baked?.hiddenFaceIndices ?: emptySet())
        // The turned anchor (AvatarTurn's contract): the
        // mesh's head stays on the tracked head while the
        // body turns beneath it — the rotation rides the
        // entity transform, so a turn never rebuilds the
        // entity. The own plate (M6 step 142) rides this
        // same anchor, so it sits above the body as drawn.
        val turnedAnchor = bridged?.let {
            AvatarTurn.rotateAboutVertical(it.anchorFor(rigHead), rigHead, yawOffset)
        }
        if (!avatarMeshFailed) {
            val meshOk = runCatching {
                if (bridged != null) {
                    avatarMesh.update(bridged, turnedAnchor!!, hiddenFaces, faceTextures, turn)
                } else avatarMesh.update(null, Vec3.ZERO, hiddenFaces, faceTextures)
            }.isSuccess
            if (!meshOk) {
                avatarMeshFailed = true
                avatarMesh.destroy()
            }
        }
        // The wearer's own nameplate (M6 step 142,
        // docs/M6-OWN-NAMEPLATE.md): planned from the same
        // turned anchor the body draws from, so the plate
        // sits above the body as drawn — drawn with the
        // residents' plates in updateNameplates, which only
        // runs with a snapshot. No driven pose, no plate;
        // no session (no own id), no plate. The providers
        // are read once per frame, so a resolving name or a
        // flipped tag re-plates the next frame.
        ownPlate = if (bridged != null && turnedAnchor != null) {
            val ownId = ownAgentIdProvider?.invoke()
            if (ownId != null) {
                ownPlateFor(
                    ownId, turnedAnchor, rigHead,
                    ownNameProvider?.invoke(), ownGroupLabelProvider?.invoke(),
                )
            } else null
        } else null
        // The worn-mesh draw (docs/M3-MESH-DRAW.md): the plan
        // from this frame's resolver state, anchored on the
        // bridged pose, with this frame's resolved face
        // textures (docs/M3-ATTACHMENT-TEXTURES.md). A null
        // bridged pose plans nothing, so the draw clears until
        // a pose exists. The plan turns by the same snap-turn
        // yaw about the tracked head (M4 step 2), so the
        // attachments turn with the body they are worn on.
        val drawPlan = if (bridged != null) {
            planWornMeshDraw(wornMeshState, bridged.anchorFor(rigHead), bridged.heightScale, attachmentFaces, yawOffset, rigHead)
        } else {
            emptyList()
        }
        wornMeshDraw.update(drawPlan, bridged?.pose, attachmentTextures)
        if (avatarMesh.drawn) {
            if (avatarEntities.isNotEmpty()) clearAvatar()
            return
        }
        val fk = pose?.let {
            AvatarKinematics.forwardKinematics(it.bones, it.rootPosition)
        }
        val head = fk?.get(JointId.HEAD)
        if (pose == null || fk == null || head == null) {
            if (avatarEntities.isNotEmpty()) clearAvatar()
            return
        }
        val parts = AvatarKinematics.proxyParts(fk)
        val anchor = AvatarKinematics.anchorOffset(
            rigHead,
            head.position,
        )
        if (avatarCube == null) avatarCube = Geometry.upload(engine, AvatarKinematics.unitCubeFace())
        val cube = avatarCube!!
        if (avatarEntities.size != parts.size) rebuildAvatarEntities(parts.size, cube)
        for ((i, part) in parts.withIndex()) {
            val entity = avatarEntities[i]
            // The proxy turns with the body (M4 step 2): each
            // part's centre rotates about the tracked head's
            // vertical line and its rotation pre-multiplies by
            // the yaw — the same turn the mesh and the worn
            // attachments take, so the fallback never disagrees
            // with the body it stands in for.
            val center = AvatarTurn.rotateAboutVertical(
                Vec3(part.center.x + anchor.x, part.center.y + anchor.y, part.center.z + anchor.z),
                rigHead, yawOffset,
            )
            val rotation = AvatarTurn.rotateRotation(part.rotation, yawOffset)
            tm.setTransform(
                tm.getInstance(entity),
                Geometry.transform(
                    center.x, center.y, center.z,
                    rotation.x, rotation.y, rotation.z, rotation.w,
                    part.scale.x, part.scale.y, part.scale.z,
                ),
            )
        }
        avatarParts = parts.size
    }

    /** (Re)builds one entity per proxy part, sharing the cube + material. */
    private fun rebuildAvatarEntities(count: Int, cube: GpuFace) {
        clearAvatar()
        val mat = materials.face(AVATAR_APPEARANCE, null, false, lighting)
        repeat(count) {
            val entity = EntityManager.get().create()
            tm.create(entity)
            RenderableManager.Builder(1)
                .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, cube.vb, cube.ib, 0, cube.indexCount)
                .material(0, mat)
                .boundingBox(Box(0f, 0f, 0f, 0.5f, 0.5f, 0.5f))
                .culling(true).castShadows(false).receiveShadows(false)
                .build(engine, entity)
            scene.addEntity(entity)
            avatarEntities += entity
        }
    }

    /** Removes every proxy entity (the shared cube outlives them). */
    private fun clearAvatar() {
        for (entity in avatarEntities) {
            scene.remove(entity)
            engine.destroyEntity(entity)
            EntityManager.get().destroy(entity)
        }
        avatarEntities.clear()
        avatarParts = 0
    }

    /**
     * Draws the panel pointer's laser beam (docs/M4-TOUCH-LOCOMOTION.md,
     * step 3): one entity sharing the proxy's unit cube, scaled to
     * (length, thickness, thickness), the thickness growing
     * with the beam's length (docs/M6-LASER-THICKNESS-SCALE.md) with its +X along the beam, in
     * the laser appearance. The entity is created once and its
     * transform updated per frame; no beam this frame removes it.
     * This path does no I/O; if it throws, the renderer's eye
     * render fails that eye (counted) and the loop continues —
     * the laser never wedges a frame.
     */
    private fun updateLaser() {
        // The laser's endpoints are LOCAL (the pointer's space);
        // the scene is region space once the camera is placed, so
        // the endpoints are placed with the frame loop's mirrored
        // placement (M2 rig placement) — without it the beam would
        // draw at the tracking origin, ~180 m from a placed
        // camera. No placement yet (before login) draws the beam
        // unplaced, next to the unplaced camera, as before.
        val laser = panelLaserProvider?.invoke()?.let { raw ->
            rigPlacementProvider?.invoke()?.let { rig -> placeLaserInRegion(raw, rig) } ?: raw
        }
        val plan = laser?.let { planPanelLaser(it) }
        if (plan == null) {
            clearLaser()
            return
        }
        if (avatarCube == null) avatarCube = Geometry.upload(engine, AvatarKinematics.unitCubeFace())
        val cube = avatarCube!!
        // Held amber, hover/panel teal (docs/M6-OBJECT-LASER-HELD.md):
        // the highlight plan carries the grab state; while a panel
        // is up the plan clears, so a panel laser never reads held.
        val highlightPlan = highlightProvider?.invoke()
        val held = highlightPlan?.held == true
        val groundPlane = held && highlightPlan?.groundPlane == true
        // A beam striking nothing wears dim grey, not the
        // striking teal (docs/M6-LASER-NO-HIT-COLOUR.md);
        // held colours win in laserAppearanceFor.
        val hit = laser?.hit == true
        if (laserEntity != null && (laserHeld != held || laserGroundPlane != groundPlane || laserHit != hit)) clearLaser()
        var entity = laserEntity
        if (entity == null) {
            val created = EntityManager.get().create()
            tm.create(created)
            RenderableManager.Builder(1)
                .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, cube.vb, cube.ib, 0, cube.indexCount)
                .material(0, materials.face(laserAppearanceFor(held, groundPlane, hit), null, false, lighting))
                .boundingBox(Box(0f, 0f, 0f, 0.5f, 0.5f, 0.5f))
                .culling(true).castShadows(false).receiveShadows(false)
                .build(engine, created)
            scene.addEntity(created)
            laserEntity = created
            laserHeld = held
            laserGroundPlane = groundPlane
            laserHit = hit
            entity = created
        }
        laserThicknessM = plan.scale.y
        tm.setTransform(
            tm.getInstance(entity),
            Geometry.transform(
                plan.center.x, plan.center.y, plan.center.z,
                plan.rotation.x, plan.rotation.y, plan.rotation.z, plan.rotation.w,
                plan.scale.x, plan.scale.y, plan.scale.z,
            ),
        )
        // The hit marker (docs/M6-LASER-HIT-MARKER.md): a small
        // cube on the strike point in the beam's own colour,
        // scaled with the beam's length so a far strike keeps
        // its dot (docs/M6-LASER-HIT-MARKER-SCALE.md). No strike, no
        // marker — the dim-grey beam claims nothing. A colour
        // flip clears the beam above, which clears the marker
        // with it, so the dot never lags the beam's colour.
        val markerPlan = laser?.let { planLaserHitMarker(it) }
        if (markerPlan == null) {
            clearLaserHitMarker()
        } else {
            var marker = laserHitMarkerEntity
            if (marker == null) {
                val created = EntityManager.get().create()
                tm.create(created)
                RenderableManager.Builder(1)
                    .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, cube.vb, cube.ib, 0, cube.indexCount)
                    .material(0, materials.face(laserAppearanceFor(held, groundPlane, hit), null, false, lighting))
                    .boundingBox(Box(0f, 0f, 0f, 0.5f, 0.5f, 0.5f))
                    .culling(true).castShadows(false).receiveShadows(false)
                    .build(engine, created)
                scene.addEntity(created)
                laserHitMarkerEntity = created
                marker = created
            }
            laserHitMarkerSizeM = markerPlan.scale.x
            tm.setTransform(
                tm.getInstance(marker),
                Geometry.transform(
                    markerPlan.center.x, markerPlan.center.y, markerPlan.center.z,
                    markerPlan.rotation.x, markerPlan.rotation.y, markerPlan.rotation.z, markerPlan.rotation.w,
                    markerPlan.scale.x, markerPlan.scale.y, markerPlan.scale.z,
                ),
            )
        }
    }

    /** Removes the hit marker's entity, if one is drawn. */
    private fun clearLaserHitMarker() {
        laserHitMarkerSizeM = 0f
        val entity = laserHitMarkerEntity ?: return
        scene.remove(entity)
        engine.destroyEntity(entity)
        EntityManager.get().destroy(entity)
        laserHitMarkerEntity = null
    }

    /** Removes the laser beam's entity, if one is drawn. */
    private fun clearLaser() {
        laserThicknessM = 0f
        clearLaserHitMarker()
        val entity = laserEntity ?: return
        scene.remove(entity)
        engine.destroyEntity(entity)
        EntityManager.get().destroy(entity)
        laserEntity = null
        laserHeld = false
        laserGroundPlane = false
        laserHit = false
    }

    /**
     * Draws the capture indicator (docs/M5-CAPTURE-INDICATOR.md):
     * one small dot per live capture source, in the plan's
     * head-locked positions, each sharing the proxy's unit cube
     * with its own appearance (teal eye, amber face, green
     * hand). The three slots are fixed — each slot always wears
     * its own appearance — so a dot
     * never needs a material swap; a dot that is not live this
     * frame has its entity removed. This path does no I/O; if it
     * throws, the renderer's eye render fails that eye (counted)
     * and the loop continues — the indicator never wedges a frame.
     */
    private fun updateCaptureIndicator() {
        val plan = captureIndicatorProvider?.invoke()
        captureIndicatorHeadQuatNorm = plan?.headQuatNorm ?: 0.0
        val eyeDot = plan?.dots?.firstOrNull { it.kind == CaptureIndicatorKind.EYE }
        val faceDot = plan?.dots?.firstOrNull { it.kind == CaptureIndicatorKind.FACE }
        val handDot = plan?.dots?.firstOrNull { it.kind == CaptureIndicatorKind.HAND }
        val bodyDot = plan?.dots?.firstOrNull { it.kind == CaptureIndicatorKind.BODY }
        indicatorEyeEntity =
            updateIndicatorDot(indicatorEyeEntity, eyeDot, INDICATOR_EYE_APPEARANCE)
        indicatorFaceEntity =
            updateIndicatorDot(indicatorFaceEntity, faceDot, INDICATOR_FACE_APPEARANCE)
        indicatorHandEntity =
            updateIndicatorDot(indicatorHandEntity, handDot, INDICATOR_HAND_APPEARANCE)
        indicatorBodyEntity =
            updateIndicatorDot(indicatorBodyEntity, bodyDot, INDICATOR_BODY_APPEARANCE)
    }

    /**
     * Ensures one indicator dot's entity exists with the given
     * appearance and carries the dot's transform, or removes the
     * entity when there is no dot this frame. Returns the entity
     * to keep in the slot (or null when there is none).
     */
    private fun updateIndicatorDot(
        entity: Int?,
        dot: CaptureIndicatorDot?,
        appearance: FaceAppearance,
    ): Int? {
        if (dot == null) {
            if (entity != null) {
                scene.remove(entity)
                engine.destroyEntity(entity)
                EntityManager.get().destroy(entity)
            }
            return null
        }
        if (avatarCube == null) avatarCube = Geometry.upload(engine, AvatarKinematics.unitCubeFace())
        val cube = avatarCube!!
        var kept = entity
        if (kept == null) {
            val created = EntityManager.get().create()
            tm.create(created)
            RenderableManager.Builder(1)
                .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, cube.vb, cube.ib, 0, cube.indexCount)
                .material(0, materials.face(appearance, null, false, lighting))
                .boundingBox(Box(0f, 0f, 0f, 0.5f, 0.5f, 0.5f))
                .culling(true).castShadows(false).receiveShadows(false)
                .build(engine, created)
            scene.addEntity(created)
            kept = created
        }
        tm.setTransform(
            tm.getInstance(kept),
            Geometry.transform(
                dot.center.x, dot.center.y, dot.center.z,
                dot.rotation.x, dot.rotation.y, dot.rotation.z, dot.rotation.w,
                dot.scale.x, dot.scale.y, dot.scale.z,
            ),
        )
        return kept
    }

    /** Removes all indicator dots' entities, if any are drawn. */
    private fun clearCaptureIndicator() {
        indicatorEyeEntity =
            updateIndicatorDot(indicatorEyeEntity, null, INDICATOR_EYE_APPEARANCE)
        indicatorFaceEntity =
            updateIndicatorDot(indicatorFaceEntity, null, INDICATOR_FACE_APPEARANCE)
        indicatorHandEntity =
            updateIndicatorDot(indicatorHandEntity, null, INDICATOR_HAND_APPEARANCE)
        indicatorBodyEntity =
            updateIndicatorDot(indicatorBodyEntity, null, INDICATOR_BODY_APPEARANCE)
    }

    /**
     * Draws the touch highlight (docs/M6-OBJECT-HIGHLIGHT.md):
     * one thin box per edge of the struck object's expanded
     * bounding box, sharing the proxy's unit cube in the
     * highlight appearance (amber while a grab is held,
     * teal on hover — docs/M6-OBJECT-HIGHLIGHT-HELD.md;
     * a held change rebuilds them in the other colour).
     * The entities are otherwise built once and
     * their transforms updated per frame — the plan is
     * recomputed from the snapshot each frame, so a dragged
     * object carries its outline with it; no plan this frame
     * removes the outline. This path does no I/O; if it
     * throws, the renderer's eye render fails that eye
     * (counted) and the loop continues — the highlight never
     * wedges a frame.
     */
    private fun updateHighlight() {
        val plan = highlightProvider?.invoke()
        if (plan == null || plan.edges.isEmpty()) {
            clearHighlight()
            return
        }
        if (avatarCube == null) avatarCube = Geometry.upload(engine, AvatarKinematics.unitCubeFace())
        val cube = avatarCube!!
        if (highlightEntities.size != plan.edges.size || highlightHeld != plan.held || highlightGroundPlane != plan.groundPlane) rebuildHighlightEntities(plan.edges.size, cube, plan.held, plan.groundPlane)
        for ((i, edge) in plan.edges.withIndex()) {
            val entity = highlightEntities[i]
            tm.setTransform(
                tm.getInstance(entity),
                Geometry.transform(
                    edge.center.x, edge.center.y, edge.center.z,
                    edge.rotation.x, edge.rotation.y, edge.rotation.z, edge.rotation.w,
                    edge.scale.x, edge.scale.y, edge.scale.z,
                ),
            )
        }
        highlightLocalId = plan.localId
        highlightHeld = plan.held
        highlightGroundPlane = plan.groundPlane
        highlightThicknessM = plan.thicknessM
        highlightMarginM = plan.marginM
    }

    /** (Re)builds one entity per highlight edge, sharing the cube + material (amber while held, teal on hover). */
    private fun rebuildHighlightEntities(count: Int, cube: GpuFace, held: Boolean, groundPlane: Boolean) {
        clearHighlight()
        val mat = materials.face(highlightAppearanceFor(held, groundPlane), null, false, lighting)
        repeat(count) {
            val entity = EntityManager.get().create()
            tm.create(entity)
            RenderableManager.Builder(1)
                .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, cube.vb, cube.ib, 0, cube.indexCount)
                .material(0, mat)
                .boundingBox(Box(0f, 0f, 0f, 0.5f, 0.5f, 0.5f))
                .culling(true).castShadows(false).receiveShadows(false)
                .build(engine, entity)
            scene.addEntity(entity)
            highlightEntities += entity
        }
    }

    /** Removes every highlight entity. */
    private fun clearHighlight() {
        for (entity in highlightEntities) {
            scene.remove(entity)
            engine.destroyEntity(entity)
            EntityManager.get().destroy(entity)
        }
        highlightEntities.clear()
        highlightLocalId = null
        highlightHeld = false
        highlightGroundPlane = false
        highlightThicknessM = 0f
        highlightMarginM = 0f
    }

    /**
     * Draws the residents' nameplates (docs/M5-SOCIAL.md)
     * plus the wearer's own plate (M6 step 142,
     * docs/M6-OWN-NAMEPLATE.md), planned in [updateAvatar]:
     * presence from this frame's snapshot, one textured quad
     * per planned plate. A plate whose text is unchanged only
     * moves (its transform is updated in place); a plate whose
     * text changed — a name resolving, or the own plate's
     * group line changing — is rebuilt, texture and material
     * instance included, so no frame renders a face bound to
     * a destroyed texture; a resident who left has their
     * plate destroyed. The listener hears only set
     * changes (join / leave / text resolve); motion past
     * the report threshold goes to the motion listener
     * instead (step 843), so the activity's positions
     * never freeze at join time.
     * This path does no I/O; if it throws, the renderer's eye
     * render fails that eye (counted) and the loop continues —
     * the plates never wedge a frame.
     */
    private fun updateNameplates(snapshot: WorldSnapshot, head: FloatArray) {
        val presence = presenceFromSnapshot(
            snapshot,
            ownAgentIdProvider?.invoke(),
            Vec3(head[0], head[1], head[2]),
            names = namesProvider?.invoke() ?: emptyMap(),
        )
        lastPresence = presence
        val signature = presence.nameplates.map { it.agentId to it.text }.toSet()
        if (signature != lastPlateSignature) {
            lastPlateSignature = signature
            lastNotifiedPresence = presence
            presenceListener?.invoke(presence)
        } else if (presenceMovedEnough(lastNotifiedPresence, presence)) {
            // Step 843: nobody joined, left or resolved,
            // but somebody walked — refresh the activity's
            // positions without the status repaint or the
            // name lookup the set-change listener carries.
            lastNotifiedPresence = presence
            presenceMotionListener?.invoke(presence)
        }
        // The own plate (M6 step 142) merges into the same
        // wanted set, keyed by our own id — presence never
        // carries it (our own avatar is excluded there), so
        // the keys cannot collide. The signature above stays
        // the residents' only: the listener reports other
        // residents, never our own plate. The merge judges
        // the plate's identity against the standing login
        // (M6 step 867, docs/M6-MIRROR-LANDING.md): the
        // plate is replanned from the current providers
        // every frame, and this judge is what keeps a
        // plate planned under a previous login — or left
        // standing by a frame that never replanned it —
        // from drawing over the new login's avatar.
        val wanted = HashMap<UUID, Nameplate>().apply {
            presence.nameplates.forEach { put(it.agentId, it) }
            ownPlate
                ?.takeIf { it.agentId == ownAgentIdProvider?.invoke() }
                ?.let { put(it.agentId, it) }
        }
        nameplateMaxScale = wanted.values.maxOfOrNull { it.scale } ?: 0f
        val it = nameplates.entries.iterator()
        while (it.hasNext()) {
            val e = it.next()
            if (e.key !in wanted) {
                destroyNameplate(e.value)
                it.remove()
            }
        }
        for (plate in wanted.values) {
            val existing = nameplates[plate.agentId]
            if (existing != null && existing.text == plate.text && existing.subText == plate.subText) {
                tm.setTransform(
                    tm.getInstance(existing.entity),
                    Geometry.transform(
                        plate.center.x, plate.center.y, plate.center.z,
                        plate.rotation.x, plate.rotation.y, plate.rotation.z, plate.rotation.w,
                        plate.widthM, plate.heightM, 1f,
                    ),
                )
            } else {
                if (existing != null) {
                    destroyNameplate(existing)
                    nameplates.remove(plate.agentId)
                }
                nameplates[plate.agentId] = buildNameplate(plate)
            }
        }
    }

    /**
     * Builds one plate's entity: the rasterized name pixels
     * become a Filament texture (the same Builder + setImage
     * the white texture uses — a local upload, not the
     * GetTexture path, so it needs no fetcher), bound through
     * a caller-owned material instance (the shared cache keys
     * on the texture's native object, which a rebuilt plate's
     * replacement can recycle). The single-face quad is
     * uploaded once and shared; the entity transform carries
     * the billboard rotation and the text's aspect. A
     * two-line plate (M6 step 142 — the own plate's group
     * line) rasterizes both lines; its aspect comes from
     * the same pixel size the plan used.
     */
    private fun buildNameplate(plate: Nameplate): NameplateDrawn {
        if (nameplateFace == null) nameplateFace = Geometry.upload(engine, nameplateFace())
        val face = nameplateFace!!
        val raster = renderNameplatePixels(plate.text, plate.subText)
        val texture = Texture.Builder().width(raster.width).height(raster.height).levels(1)
            .sampler(Texture.Sampler.SAMPLER_2D).format(Texture.InternalFormat.RGBA8).build(engine)
        val buf = ByteBuffer.allocateDirect(raster.pixels.size).order(ByteOrder.nativeOrder())
            .put(raster.pixels).also { it.flip() }
        texture.setImage(engine, 0, Texture.PixelBufferDescriptor(buf, Texture.Format.RGBA, Texture.Type.UBYTE))
        val material = materials.unsharedFace(NAMEPLATE_APPEARANCE, texture, false, lighting)
        val entity = EntityManager.get().create()
        tm.create(entity)
        RenderableManager.Builder(1)
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, face.vb, face.ib, 0, face.indexCount)
            .material(0, material)
            .boundingBox(Box(0f, 0f, 0f, 0.5f, 0.5f, 0.5f))
            .culling(true).castShadows(false).receiveShadows(false)
            .build(engine, entity)
        scene.addEntity(entity)
        tm.setTransform(
            tm.getInstance(entity),
            Geometry.transform(
                plate.center.x, plate.center.y, plate.center.z,
                plate.rotation.x, plate.rotation.y, plate.rotation.z, plate.rotation.w,
                plate.widthM, plate.heightM, 1f,
            ),
        )
        return NameplateDrawn(entity, texture, material, plate.text, plate.subText)
    }

    /** Destroys one plate's entity, texture, and material instance. */
    private fun destroyNameplate(drawn: NameplateDrawn) {
        scene.remove(drawn.entity)
        engine.destroyEntity(drawn.entity)
        EntityManager.get().destroy(drawn.entity)
        engine.destroyMaterialInstance(drawn.material)
        engine.destroyTexture(drawn.texture)
    }

    /**
     * Drop every cache the standing snapshot built (M6
     * step 866 — docs/M6-SCENE-CACHE.md): drawn objects
     * and the sync diff behind them, the applied
     * environment (water, sky dome, indirect light,
     * lighting, skybox colour back to the placeholder
     * sky), the stats, and the nameplates with their
     * presence signature. Runs on a provider switch
     * and on a null snapshot; a no-op while nothing
     * stands, so the null frames before first login
     * stay free. The GPU texture registry is not
     * cleared here — asset textures are keyed by
     * asset id and stand across logins; it retires
     * on its fetcher's identity in [ensureGpuTextures].
     */
    private fun clearWorldCache() {
        if (!worldCacheStanding) return
        worldCacheStanding = false
        for (localId in drawn.keys.toList()) destroyDrawn(localId)
        sync.reset()
        stats = WorldStats()
        waterDraw.clear()
        skyDraw.clear()
        clearIndirectLight()
        lastEnvironment = null
        waterAnchorNanos = 0L
        val fresh = Lighting()
        lighting.sky = fresh.sky
        lighting.lightDir = fresh.lightDir
        lighting.lightColor = fresh.lightColor
        lighting.ambient = fresh.ambient
        lighting.waterHeight = fresh.waterHeight
        skybox.setColor(
            lighting.sky[0], lighting.sky[1], lighting.sky[2], 1f,
        )
        materials.relight(lighting)
        clearNameplates()
    }

    /** Removes every nameplate, and tells the listener the region is empty (once). */
    private fun clearNameplates() {
        if (nameplates.isEmpty() && lastPresence == ResidentPresence.EMPTY &&
            lastNotifiedPresence == ResidentPresence.EMPTY
        ) return
        for (drawn in nameplates.values) destroyNameplate(drawn)
        nameplates.clear()
        nameplateMaxScale = 0f
        lastPresence = ResidentPresence.EMPTY
        // Step 843: the motion gate's baseline resets with
        // the plates, and a resident the activity heard
        // about only through motion (past the plated
        // subset) still gets the empty report.
        val heard = lastPlateSignature.isNotEmpty() ||
            lastNotifiedPresence.residents.isNotEmpty()
        lastPlateSignature = emptySet()
        lastNotifiedPresence = ResidentPresence.EMPTY
        if (heard) {
            presenceListener?.invoke(ResidentPresence.EMPTY)
        }
    }

    private fun destroyDrawn(localId: Long) {
        val d = drawn.remove(localId) ?: return
        // Filament 1.81.0's Scene removes by `remove(int)` — there
        // is no `removeEntity` (the trunk's head `destroyDrawn`
        // calls `d.owner.remove(d.entity)` the same way).
        scene.remove(d.entity)
        // The prim faces' caller-owned instances (M6
        // step 390) die with the object; the shared
        // cache's instances belong to WorldMaterials.
        pbrLitFaces -= d.primFaces.count { it.lit != null }
        legacyLitFaces -= d.primFaces.count { it.lit?.legacy == true }
        for (binding in d.primFaces) engine.destroyMaterialInstance(binding.material)
        for (f in d.faces) f.destroy(engine)
        engine.destroyEntity(d.entity)
        EntityManager.get().destroy(d.entity)
    }

    override fun destroy() {
        if (destroyed) return
        destroyed = true
        clearAvatar()
        clearLaser()
        clearCaptureIndicator()
        clearHighlight()
        clearNameplates()
        avatarMesh.destroy()
        wornMeshDraw.destroy()
        terrainDraw.destroy()
        waterDraw.destroy()
        skyDraw.destroy()
        // The body, the draw, and the prim faces (M6
        // step 390) hold material instances bound to
        // the uploaded textures: instances first, the
        // textures last.
        for (localId in drawn.keys.toList()) destroyDrawn(localId)
        gpuTextures?.destroy()
        gpuTextures = null
        gpuFetcher = null
        avatarCube?.destroy(engine)
        avatarCube = null
        nameplateFace?.destroy(engine)
        nameplateFace = null
        materials.destroy()
        reflectionsWorker.shutdownNow()
        clearIndirectLight()
        scene.remove(sunEntity)
        engine.destroyEntity(sunEntity)
        EntityManager.get().destroy(sunEntity)
        engine.destroySkybox(skybox)
        engine.destroyScene(scene)
    }
}
