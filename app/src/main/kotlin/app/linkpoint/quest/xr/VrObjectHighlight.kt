package app.linkpoint.quest.xr

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.aimRotation

/**
 * M6 touch highlight on the struck object — the step-24
 * follow-up (docs/M6-OBJECT-DRAG.md, step 25). Until this step
 * the laser ended at the hit but the object itself did not
 * answer; now the struck object wears an outline, so the wearer
 * sees which object the pointer is on — and, while a grab is
 * held, which object is being dragged.
 *
 * The outline is the object's oriented bounding box — the same
 * box the pick uses (the prim's scale as its full size, its
 * position + rotation as the box's frame; docs/M6-OBJECT-TOUCH.md)
 * — drawn as its twelve edges: thin boxes sharing the unit
 * cube, like the laser beam. Filament's Java API offers no
 * wireframe mode, so the edges are real geometry, not a render
 * mode; a sculpt or mesh prim is still outlined by its box
 * here, the same honesty limit as the pick. The box is expanded
 * by [OBJECT_HIGHLIGHT_MARGIN_M] on every side so the edges
 * sit just outside the object's faces instead of z-fighting
 * them.
 *
 * Space: everything here is region space (SL world, z-up) — the
 * plan is computed from the snapshot's objects, whose world
 * transforms are already resolved, so the scene draws it as-is:
 * unlike the laser (LOCAL, placed into region space by the rig
 * placement), the highlight needs no placement. While a grab is
 * held the plan is recomputed from the snapshot each frame, so
 * the outline follows the object as the sim moves it under the
 * hand; a held object that leaves the snapshot (deleted
 * mid-drag) loses its outline — the drag itself still holds
 * and releases as before.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The outline sits this far outside the object's faces at base thickness, per side — past the faces, never z-fighting them. */
const val OBJECT_HIGHLIGHT_MARGIN_M: Float = 0.015f

/** The farthest the outline stands off a far object's faces (7.5 cm at the thickness cap, step 541). */
const val OBJECT_HIGHLIGHT_MAX_MARGIN_M: Float = 0.075f

/** One outline edge's base thickness in metres at 1 m (10 mm — visible, not a rope; a starting value to tune on-device). */
const val OBJECT_HIGHLIGHT_THICKNESS_M: Float = 0.01f

/** The thickest an outline edge grows on a far strike (5 cm — past it the outline would hide the object, step 539). */
const val OBJECT_HIGHLIGHT_MAX_THICKNESS_M: Float = 0.05f

/**
 * The outline edge thickness for a strike [distanceM] away
 * (step 539): the base thickness at and under 1 m, growing in
 * proportion past it so a far object's outline keeps its
 * apparent thickness — the beam (step 538) and its marker
 * (step 537) already scale this way, the outline was the last
 * fixed-size piece of the strike. Null for a non-finite or
 * non-positive distance or base.
 */
fun highlightThicknessFor(
    distanceM: Float,
    baseThicknessM: Float = OBJECT_HIGHLIGHT_THICKNESS_M,
): Float? {
    if (!distanceM.isFinite() || distanceM <= 0f) return null
    if (!baseThicknessM.isFinite() || baseThicknessM <= 0f) return null
    return (baseThicknessM * distanceM)
        .coerceAtLeast(baseThicknessM)
        .coerceAtMost(OBJECT_HIGHLIGHT_MAX_THICKNESS_M)
}

/**
 * The outline margin for edges [thicknessM] thick
 * (step 541): the base margin is 1.5× the base
 * thickness, and the margin keeps that ratio as the
 * edges thicken with distance (step 539), capped at
 * [OBJECT_HIGHLIGHT_MAX_MARGIN_M]. A fixed 15 mm
 * margin left a capped 5 cm edge centred 15 mm off
 * the face, so the edge sank 10 mm into the object
 * it outlined. Null for a non-finite or non-positive
 * thickness.
 */
fun highlightMarginFor(thicknessM: Float): Float? {
    if (!thicknessM.isFinite() || thicknessM <= 0f) return null
    return (thicknessM * (OBJECT_HIGHLIGHT_MARGIN_M / OBJECT_HIGHLIGHT_THICKNESS_M))
        .coerceAtLeast(OBJECT_HIGHLIGHT_MARGIN_M)
        .coerceAtMost(OBJECT_HIGHLIGHT_MAX_MARGIN_M)
}

/** One outline edge: a thin box, the same centre + rotation + scale shape the laser plan uses. */
data class HighlightEdge(
    val center: Vec3,
    val rotation: Quat,
    val scale: Vec3,
) {
    // The edge centre and rotation never ride
    // a toString (M6 step 524).
    override fun toString(): String =
        "HighlightEdge(center=<redacted>, " +
            "rotation=<redacted>, scale=<redacted>)"
}

/**
 * The highlight for one frame: which object it outlines
 * ([localId], the grab's id), whether a grab is held on it,
 * and its twelve edges in a stable order — for each of the
 * three box axes, the four edges parallel to it (the two signs
 * on each of the other two axes).
 */
data class ObjectHighlightPlan(
    val localId: Long,
    val held: Boolean,
    val edges: List<HighlightEdge>,
    /** True while a held grab rides the ground plane (grip squeezed, M6 step 530). */
    val groundPlane: Boolean = false,
    /** The edges' thickness in metres, scaled by strike distance (step 539). */
    val thicknessM: Float = OBJECT_HIGHLIGHT_THICKNESS_M,
    /** How far the edges stand off the faces, scaled with the thickness (step 541). */
    val marginM: Float = OBJECT_HIGHLIGHT_MARGIN_M,
) {
    // The outline edges whole never ride a
    // toString (M6 step 524).
    override fun toString(): String =
        "ObjectHighlightPlan(localId=$localId, " +
            "held=$held, edges=<redacted:${edges.size}>, " +
            "groundPlane=$groundPlane, thicknessM=<redacted>, " +
            "marginM=<redacted>)"
}

/**
 * The twelve edges of one object's expanded bounding box, in
 * region space — or null when the object has no volume to
 * outline (a zero scale component, or a non-finite transform:
 * no box is ever guessed). The edge's long axis is its scale's
 * X: [aimRotation] puts +X along the edge's direction, and the
 * cross-section is square ([thicknessM] on both sides), so
 * the twist around the edge never shows. A non-finite or
 * non-positive thickness outlines nothing (step 539).
 * The box expands by [marginM] per side — by default
 * the margin scaled to the thickness (step 541), so
 * a thickened far edge stands clear of the faces
 * instead of sinking into them; a non-finite or
 * non-positive margin outlines nothing.
 */
fun highlightEdgesFor(
    obj: SimObject,
    thicknessM: Float = OBJECT_HIGHLIGHT_THICKNESS_M,
    marginM: Float? = null,
): List<HighlightEdge>? {
    val pos = obj.position
    val scale = obj.scale
    val rot = obj.rotation
    if (!thicknessM.isFinite() || thicknessM <= 0f) return null
    val margin = marginM ?: highlightMarginFor(thicknessM) ?: return null
    if (!margin.isFinite() || margin <= 0f) return null
    if (!pos.isFiniteVec() || !scale.isFiniteVec() || !rot.isFiniteQuat()) return null
    if (scale.x <= 0f || scale.y <= 0f || scale.z <= 0f) return null
    val half = floatArrayOf(
        scale.x * 0.5f + margin,
        scale.y * 0.5f + margin,
        scale.z * 0.5f + margin,
    )
    val axes = arrayOf(Vec3(1f, 0f, 0f), Vec3(0f, 1f, 0f), Vec3(0f, 0f, 1f))
    val up = Vec3(0f, 0f, 1f)
    val edges = ArrayList<HighlightEdge>(12)
    for (axis in 0..2) {
        val b = (axis + 1) % 3
        val c = (axis + 2) % 3
        val direction = rot.rotate(axes[axis])
        val rotation = aimRotation(direction, up)
        val length = half[axis] * 2f
        for (sb in floatArrayOf(-1f, 1f)) {
            for (sc in floatArrayOf(-1f, 1f)) {
                val local = FloatArray(3)
                local[axis] = 0f
                local[b] = sb * half[b]
                local[c] = sc * half[c]
                val center = pos + rot.rotate(Vec3(local[0], local[1], local[2]))
                edges += HighlightEdge(center, rotation, Vec3(length, thicknessM, thicknessM))
            }
        }
    }
    return edges
}

private fun Vec3.isFiniteVec(): Boolean = x.isFinite() && y.isFinite() && z.isFinite()

private fun Quat.isFiniteQuat(): Boolean = x.isFinite() && y.isFinite() && z.isFinite() && w.isFinite()

/**
 * The highlight plan for one drag state + snapshot, or null
 * when nothing is struck — no hover and no hold, or the struck
 * object left the snapshot, or it has no volume to outline.
 * While a grab is held the plan follows the held hit (the
 * drag state's [ObjectDragState.hit] is the held hit while
 * held, so the same field serves both); [held] reports the
 * state's hold, so the scene — and the wearer — can tell a
 * hover outline from a held one.
 */
fun planObjectHighlight(state: ObjectDragState, objects: List<SimObject>): ObjectHighlightPlan? {
    val hit = state.hit ?: return null
    val obj = objects.firstOrNull { it.localId == hit.localId } ?: return null
    // The edge thickness scales with the strike distance
    // (step 539); a hit with no sound distance outlines
    // nothing rather than guessing a thickness.
    val thickness = highlightThicknessFor(hit.distanceM) ?: return null
    // The margin scales with the thickness (step 541),
    // so the thickened far edges clear the faces.
    val margin = highlightMarginFor(thickness) ?: return null
    val edges = highlightEdgesFor(obj, thickness, margin) ?: return null
    return ObjectHighlightPlan(localId = hit.localId, held = state.held, edges = edges, groundPlane = state.held && state.groundPlane, thicknessM = thickness, marginM = margin)
}
