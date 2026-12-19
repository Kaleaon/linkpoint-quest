package app.linkpoint.quest.session

import app.linkpoint.core.scene.AttachmentPoint
import app.linkpoint.core.scene.AvatarAppearanceResolver
import app.linkpoint.core.scene.AvatarPose
import app.linkpoint.core.scene.LlMesh
import app.linkpoint.core.scene.MeshFetcher
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SculptKind
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.Vec3
import java.util.UUID

/** Fetch state of one worn mesh attachment. */
enum class WornMeshStatus {
    /** Requested (or not yet — no capability); the asset has not arrived. */
    PENDING,
    /** Decoded; the draw chunk can place it at [WornMeshEntry.anchorPosition]. */
    READY,
    /** The download or the decode failed; the error is kept, the attachment stays undrawn. */
    FAILED,
}

/** One worn mesh attachment: a mesh object parented to our avatar. */
data class WornMeshEntry(
    /** The attachment's local id in the region (the BoM auto-hide key). */
    val localId: Long,
    /** The attachment point id (1..30, 39..55 — never a HUD point). */
    val pointId: Int,
    /** The mesh asset id from the object's sculpt block (type 5). */
    val assetId: UUID,
    val status: WornMeshStatus,
    /** The decoded mesh once READY, null otherwise. */
    val decoded: LlMesh.Decoded?,
    /** The anchor from the driven pose (avatar-root space), null until a pose exists. */
    val anchorPosition: Vec3?,
    val anchorRotation: Quat?,
    /** The fetch failure once FAILED, null otherwise. */
    val error: Throwable?,
) {
    // The worn mesh asset, decoded mesh,
    // anchor pose and fetch error never
    // ride a toString (M6 step 516).
    override fun toString(): String =
        "WornMeshEntry(localId=$localId, " +
            "pointId=$pointId, " +
            "assetId=<redacted>, status=$status, " +
            "decoded=<redacted:${decoded != null}>, " +
            "anchorPosition=" +
            "<redacted:${anchorPosition != null}>, " +
            "anchorRotation=" +
            "<redacted:${anchorRotation != null}>, " +
            "error=<redacted:${error != null}>)"
}

/** The worn-mesh state after one [WornMeshAttachments.update]. */
data class WornMeshState(
    val entries: List<WornMeshEntry>,
    /**
     * Local ids whose mesh geometry has finished loading — the
     * input `AvatarAppearanceResolver.hiddenClassicSlots` wants
     * for Bakes on Mesh auto-hide: a ready mesh head/body hides
     * the classic slots it covers.
     */
    val readyAttachmentIds: Set<Long>,
    val pendingCount: Int,
    val failedCount: Int,
    /**
     * Classic baked slots (`AvatarTextureSlots.*_BAKED`) the
     * ready attachments hide — the trunk's official BoM
     * auto-hide rule over the wearer's own non-HUD attachments,
     * gated on `readyAttachmentIds` so a mesh head hides the
     * system head face only once its geometry has arrived.
     * The draw chunk maps these slots to system-body faces.
     */
    val hiddenClassicSlots: Set<Int> = emptySet(),
) {
    // The worn entries and ready ids never
    // ride a toString (M6 step 516).
    override fun toString(): String =
        "WornMeshState(" +
            "entries=<redacted:${entries.size}>, " +
            "readyAttachmentIds=" +
            "<redacted:${readyAttachmentIds.size}>, " +
            "pendingCount=$pendingCount, " +
            "failedCount=$failedCount, " +
            "hiddenClassicSlots=" +
            "<redacted:${hiddenClassicSlots.size}>)"

    companion object {
        val EMPTY = WornMeshState(emptyList(), emptySet(), 0, 0)
    }
}

/**
 * The worn mesh-attachment fetch (M3 chunk, docs/M3-MESH-FETCH.md):
 * the wearer's mesh attachments (mesh bodies / heads / clothing)
 * resolved from the session store and fetched through the trunk's
 * [MeshFetcher] over the region's GetMesh2 capability.
 *
 * An attachment is a [SimObject] parented to our own avatar
 * (`parentId == ownAvatar.localId`) with a body attachment point
 * and a sculpt block of kind MESH (sculpt type 5 — the mesh asset
 * id). HUD points (31–38) are screen-space and never fetched:
 * they have no world anchor, and the trunk's `HudLayout` owns
 * them. Prim and sculpt-map attachments are not entries here —
 * they are the world sync's concern, not the mesh fetch's.
 *
 * [update] is called once per frame from the scene's avatar
 * update (with the bridged driven pose, or null before the first
 * driven frame): it rebuilds the entry list from the store, so
 * an attachment that leaves the region drops out instead of
 * lingering, requests each mesh through the fetcher (cheap once
 * started — the fetcher remembers results including failures,
 * one request per asset), and anchors each entry at the driven
 * pose's attachment transform
 * (`AvatarPose.attachmentTransform` — the trunk's
 * `avatar_lad.xml` table via `AvatarRig.ATTACHMENT_ANCHORS`).
 * A null fetcher (no caps yet — the region has not handed out
 * GetMesh2) leaves every entry PENDING; the fetch starts on the
 * first update after the caps land. A null pose still fetches —
 * the anchor resolves when a pose exists; the draw chunk skips
 * an entry with no anchor rather than placing it at the origin.
 *
 * The fetch never draws: the draw chunk ([WornMeshDraw],
 * docs/M3-MESH-DRAW.md) consumes [WornMeshState] — upload via
 * `Geometry.upload` per decoded face, skinned or anchored at
 * the entry's transform — and the state's
 * [WornMeshState.hiddenClassicSlots] drives the system body's
 * BoM auto-hide. Nothing here has seen a live signal — the
 * harness drives it with canned mesh bytes. Until a real Quest
 * runs it, everything is UNVERIFIED-ON-DEVICE.
 */
class WornMeshAttachments(
    private val session: ViewerSession,
    private val fetcher: () -> MeshFetcher?,
) {
    /**
     * Resolve + request this frame's worn meshes. Pure except
     * for the fetcher's (deduped) network requests; safe to call
     * every frame — a second call for the same asset is a map
     * lookup, never a second download.
     */
    fun update(pose: AvatarPose?): WornMeshState {
        val me = session.ownAvatar() ?: return WornMeshState.EMPTY
        val f = fetcher()
        val entries = ArrayList<WornMeshEntry>()
        // Every worn non-HUD attachment of ours (mesh or not) is
        // the BoM auto-hide input; only the mesh entries fetch.
        val attachments = ArrayList<SimObject>()
        for (obj in session.store.snapshot()) {
            if (obj.parentId != me.localId) continue
            if (obj.attachmentPoint == 0) continue
            if (AttachmentPoint.isHud(obj.attachmentPoint)) continue
            attachments += obj
            val sculpt = obj.sculpt ?: continue
            if (sculpt.kind != SculptKind.MESH) continue
            val assetId = sculpt.assetId
            f?.request(assetId)
            val decoded = f?.peek(assetId)
            val error = f?.failure(assetId)
            val status = when {
                decoded != null -> WornMeshStatus.READY
                error != null -> WornMeshStatus.FAILED
                else -> WornMeshStatus.PENDING
            }
            val anchor = pose?.attachmentTransform(obj.attachmentPoint)
            entries += WornMeshEntry(
                localId = obj.localId,
                pointId = obj.attachmentPoint,
                assetId = assetId,
                status = status,
                decoded = decoded,
                anchorPosition = anchor?.first,
                anchorRotation = anchor?.second,
                error = error,
            )
        }
        entries.sortBy { it.localId }
        val readyIds = entries.filter { it.status == WornMeshStatus.READY }.map { it.localId }.toSet()
        return WornMeshState(
            entries = entries,
            readyAttachmentIds = readyIds,
            pendingCount = entries.count { it.status == WornMeshStatus.PENDING },
            failedCount = entries.count { it.status == WornMeshStatus.FAILED },
            hiddenClassicSlots = AvatarAppearanceResolver.hiddenClassicSlots(attachments, readyIds),
        )
    }
}
