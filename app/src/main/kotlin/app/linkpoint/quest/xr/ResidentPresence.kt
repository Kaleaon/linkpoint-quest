package app.linkpoint.quest.xr

import app.linkpoint.core.scene.MeshFace
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.render.WorldSnapshot
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * M5 social, part 1 — presence + nameplates (docs/M5-SOCIAL.md).
 *
 * Pure Kotlin, no Android imports: who else is in the region,
 * from the session feed's [WorldSnapshot], and the billboarded
 * nameplate plan the world scene draws above each resident's
 * head. The frame loop does not see snapshots, so the scene
 * computes this itself from the snapshot it already pulls.
 *
 * What a resident is: an avatar-pcode object in the snapshot
 * with a non-null agent UUID, not parented (attachments ride
 * on avatars and are not residents), and not our own avatar
 * (excluded by agent id — the wearer never gets a plate).
 * A resident with a non-finite position is dropped, never
 * drawn at a garbage place — the snapshot must never put a
 * plate where the simulator did not put the avatar.
 *
 * Names: the simulator's ObjectUpdate carries NO display name
 * — a resident's name arrives over the region's GetDisplayNames
 * capability (M5 social, part 2, docs/M5-SOCIAL.md — the
 * DisplayNameCache the region connect owns, filled from the
 * activity's presence listener, read by the scene's names
 * provider). Until the lookup answers, a resident carries
 * [Resident.displayName] = null and [nameResolved] = false and
 * the plate reads "Resident" — never a UUID fragment dressed up
 * as a name, and never a name the grid did not give us. The
 * face-driven social cues for OTHER residents are not here either:
 * the grid carries no face weights natively, so another
 * resident's expressions can only arrive over the Layer 2 pose
 * stream (blocked on the base surface, like LookAt) — see
 * docs/M5-SOCIAL.md.
 *
 * A plate is a billboard: its centre sits
 * [NAMEPLATE_HEIGHT_ABOVE_M] above the avatar's snapshot
 * position (the placeholder prim is 1.8 m tall centred there,
 * so the plate floats just above the head), its +Z faces the
 * head (yaw only — plates never tilt), its height is
 * [NAMEPLATE_HEIGHT_M] and its width follows the rasterized
 * text's aspect, so a long name makes a wider plate, not
 * smaller text — up to [NAMEPLATE_MAX_TEXT_CHARS] characters.
 * Past that the plate stops growing (M6 step 332,
 * docs/M6-NAMEPLATE-FIT.md): the width holds at the
 * 15-character plate's width and the height shrinks in
 * proportion, so a whole 31-character display name stands
 * on a plate no wider than today's, in smaller text,
 * instead of losing its tail to the old 15-character cut.
 * Only the nearest [NAMEPLATE_MAX_COUNT]
 * residents get plates (the count in [describe] still names
 * everyone in range). A resident's plate grows with distance
 * past [NAMEPLATE_SCALE_REFERENCE_M], capped at
 * [NAMEPLATE_MAX_SCALE] (M6 step 540,
 * docs/M6-NAMEPLATE-SCALE.md): at the 32 m range edge a
 * fixed 14 cm plate is unreadable, so the plate keeps a
 * readable apparent size instead — the laser marker, beam
 * and outline already scale this way (steps 537-539). The
 * wearer's own plate is not scaled: it floats above the
 * wearer's own head, always near.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** A resident's plate shows only inside this distance from the head (32 m — a starting value, tune on-device). */
const val NAMEPLATE_RANGE_M: Float = 32f

/** How far above the avatar's snapshot position the plate's centre sits (the head top is ~+0.9 m). */
const val NAMEPLATE_HEIGHT_ABOVE_M: Float = 1.15f

/** One plate's height in metres at and under the scale reference (the width follows the text's aspect). */
const val NAMEPLATE_HEIGHT_M: Float = 0.14f

/** A resident's plate holds its base size at and under this distance, then grows in proportion (step 540). */
const val NAMEPLATE_SCALE_REFERENCE_M: Float = 6f

/** The most a resident's plate grows on a far resident (3× — past it the plate would hide the resident, step 540). */
const val NAMEPLATE_MAX_SCALE: Float = 3f

/**
 * The plate scale for a resident [distanceM] away (step 540):
 * 1 at and under [NAMEPLATE_SCALE_REFERENCE_M], growing in
 * proportion past it so a far plate keeps a readable apparent
 * size, never past [NAMEPLATE_MAX_SCALE]. A non-finite or
 * non-positive distance scales nothing — the base plate
 * stands, never a guessed bigger one.
 */
fun nameplateScaleFor(distanceM: Float): Float {
    if (!distanceM.isFinite() || distanceM <= 0f) return 1f
    return (distanceM / NAMEPLATE_SCALE_REFERENCE_M)
        .coerceAtLeast(1f)
        .coerceAtMost(NAMEPLATE_MAX_SCALE)
}

/** At most this many plates draw (nearest first); the resident count is uncapped. */
const val NAMEPLATE_MAX_COUNT: Int = 16

/** Characters that fit a plate at full height; past this the plate shrinks instead of widening (step 332). */
const val NAMEPLATE_MAX_TEXT_CHARS: Int = 15

/** Plate text stands whole to this many characters (a grid display name's maximum); only past it does text clip. */
const val NAMEPLATE_WHOLE_TEXT_CHARS: Int = 31

/** What an unresolved name reads as — never a UUID fragment, never a made-up name. */
const val NAMEPLATE_FALLBACK_TEXT: String = "Resident"

/**
 * How far a resident must move from the last presence the
 * activity heard before the scene reports motion again
 * (M6 step 843, docs/M6-PRESENCE-MOTION.md). The plate
 * signature listener fires only on join / leave / name
 * resolve, so without this the activity's copy froze at
 * join-time positions. Half a metre: small against the
 * 32 m plate range and a walking resident crosses it in
 * well under a second, large enough that standing jitter
 * does not report every frame. A starting value, tune
 * on-device.
 */
const val PRESENCE_MOTION_REPORT_M: Float = 0.5f

/**
 * Whether [next] differs from [previous] enough that the
 * activity's copy must refresh (step 843): the resident
 * set changed (a join or leave counts — the plate
 * signature only covers the plated subset, so a resident
 * past [NAMEPLATE_MAX_COUNT] joining or leaving would
 * otherwise never be heard), or some resident present in
 * both moved at least [PRESENCE_MOTION_REPORT_M] from
 * their position in [previous]. Judged against the last
 * REPORTED presence, so small steps accumulate across
 * frames until they cross the threshold. A resident whose
 * position is non-finite on either side never trips the
 * gate on distance alone ([presenceFromSnapshot] drops
 * non-finite positions, so in practice they arrive and
 * leave through the set change) — the gate can neither
 * wedge shut nor spam open on garbage coordinates.
 */
fun presenceMovedEnough(
    previous: ResidentPresence,
    next: ResidentPresence,
): Boolean {
    val before = previous.residents.associateBy { it.agentId }
    if (before.keys != next.residents.map { it.agentId }.toSet()) return true
    val thresholdSq = PRESENCE_MOTION_REPORT_M * PRESENCE_MOTION_REPORT_M
    for (resident in next.residents) {
        val was = before.getValue(resident.agentId).position
        val now = resident.position
        if (!was.x.isFinite() || !was.y.isFinite() || !was.z.isFinite()) continue
        if (!now.x.isFinite() || !now.y.isFinite() || !now.z.isFinite()) continue
        val dx = now.x - was.x
        val dy = now.y - was.y
        val dz = now.z - was.z
        if (dx * dx + dy * dy + dz * dz >= thresholdSq) return true
    }
    return false
}

/** One other resident in range: agent id + position + distance, and the name if the lookup has resolved it. */
data class Resident(
    val agentId: UUID,
    val position: Vec3,
    val distanceM: Float,
    /** Null until the GetDisplayNames lookup resolves it — the plate falls back to [NAMEPLATE_FALLBACK_TEXT]. */
    val displayName: String?,
    /** True only when [displayName] came from the grid. */
    val nameResolved: Boolean,
) {
    // The resident name never rides a toString (M6
    // step 512).
    override fun toString(): String =
        "Resident(agentId=$agentId, position=$position, " +
            "distanceM=$distanceM, displayName=<redacted>, " +
            "nameResolved=$nameResolved)"
}

/** One nameplate to draw: the text, its billboarded centre + rotation, and its world size. */
data class Nameplate(
    val agentId: UUID,
    val text: String,
    val center: Vec3,
    /** Yaw-only rotation: the plate's +Z points at the head. */
    val rotation: Quat,
    val widthM: Float,
    val heightM: Float,
    val nameResolved: Boolean,
    /**
     * The second line (M6 step 142, docs/M6-OWN-NAMEPLATE.md):
     * the own plate's group label — null on every resident's
     * plate, which carries one line only.
     */
    val subText: String? = null,
    /** The distance scale the size carries (step 540); 1 on the own plate and on near residents. */
    val scale: Float = 1f,
) {
    // The plate text never rides a toString (M6
    // step 512); neither do the size or scale, which
    // now encode the resident's distance (step 540).
    override fun toString(): String =
        "Nameplate(agentId=$agentId, text=<redacted>, " +
            "center=$center, rotation=$rotation, " +
            "widthM=<redacted>, heightM=<redacted>, " +
            "nameResolved=$nameResolved, subText=<redacted>, " +
            "scale=<redacted>)"
}

/** The presence for one snapshot: everyone in range, nearest first, and their plates. */
data class ResidentPresence(
    val residents: List<Resident>,
    val nameplates: List<Nameplate>,
) {
    // The resident names never ride a toString (M6
    // step 512).
    override fun toString(): String =
        "ResidentPresence(residents=<redacted:${residents.size}>, " +
            "nameplates=<redacted:${nameplates.size}>)"

    /** "No residents nearby", "1 resident nearby", "3 residents nearby". */
    fun describe(): String = when (residents.size) {
        0 -> "No residents nearby"
        1 -> "1 resident nearby"
        else -> "${residents.size} residents nearby"
    }

    companion object {
        val EMPTY = ResidentPresence(emptyList(), emptyList())
    }
}

/**
 * Presence from one snapshot: avatar objects with an agent id,
 * not parented, not our own, within [NAMEPLATE_RANGE_M] of the
 * head, nearest first. [names] is the name cache the
 * GetDisplayNames lookup fills (empty until the first lookup
 * answers — every resident is unresolved until then). Never
 * throws: a malformed snapshot (null objects are impossible by
 * type; non-finite positions are dropped) yields fewer
 * residents, never a crash.
 */
fun presenceFromSnapshot(
    snapshot: WorldSnapshot,
    ownAgentId: UUID?,
    headPosition: Vec3,
    names: Map<UUID, String> = emptyMap(),
): ResidentPresence {
    val inRange = ArrayList<Resident>()
    for (o in snapshot.objects) {
        if (!o.isAvatar) continue
        val agentId = o.fullId ?: continue
        if (o.parentId != 0L) continue
        if (ownAgentId != null && agentId == ownAgentId) continue
        val p = o.position
        if (!p.x.isFinite() || !p.y.isFinite() || !p.z.isFinite()) continue
        val dx = p.x - headPosition.x
        val dy = p.y - headPosition.y
        val dz = p.z - headPosition.z
        val distance = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
        if (!distance.isFinite() || distance > NAMEPLATE_RANGE_M) continue
        val displayName = names[agentId]
        inRange += Resident(agentId, p, distance, displayName, displayName != null)
    }
    inRange.sortBy { it.distanceM }
    val plates = inRange.take(NAMEPLATE_MAX_COUNT).map { plateFor(it, headPosition) }
    return ResidentPresence(inRange, plates)
}

/** One resident's plate: text (resolved name whole to 31 chars, or the fallback), billboarded above the head. */
fun plateFor(resident: Resident, headPosition: Vec3): Nameplate {
    val text = (resident.displayName ?: NAMEPLATE_FALLBACK_TEXT).take(NAMEPLATE_WHOLE_TEXT_CHARS)
    val center = Vec3(
        resident.position.x,
        resident.position.y + NAMEPLATE_HEIGHT_ABOVE_M,
        resident.position.z,
    )
    // Yaw-only billboard: the plate's +Z points from the plate
    // at the head. atan2(dx, dz) is the yaw whose rotated +Z is
    // exactly that direction (checked by the harness).
    val yaw = atan2(headPosition.x - center.x, headPosition.z - center.z)
    val rotation = Quat(0f, sin(yaw / 2).toFloat(), 0f, cos(yaw / 2).toFloat())
    val (baseWidthM, baseHeightM) = nameplateWorldSize(text)
    // The plate grows with the head-to-plate distance past
    // the reference, capped (step 540); both dimensions
    // scale together, so the raster aspect never stretches.
    val dx = center.x - headPosition.x
    val dy = center.y - headPosition.y
    val dz = center.z - headPosition.z
    val scale = nameplateScaleFor(kotlin.math.sqrt(dx * dx + dy * dy + dz * dz))
    return Nameplate(
        resident.agentId, text, center, rotation,
        baseWidthM * scale, baseHeightM * scale,
        resident.nameResolved, scale = scale,
    )
}

/**
 * The nameplate's geometry: one +Z quad, 1×1 m centred on the
 * entity origin (the scene scales it to the plate's world
 * size), UVs 0..1 — the single face the rasterized name
 * texture lands on. A thin box would show the name mirrored
 * on its back face; one face has no back to mirror. Winding
 * (a, b, c) + (a, c, d) with the +Z corner order below puts the
 * outward normal along +Z (checked by the harness).
 */
fun nameplateFace(): MeshFace {
    val positions = floatArrayOf(
        -0.5f, -0.5f, 0f,
        0.5f, -0.5f, 0f,
        0.5f, 0.5f, 0f,
        -0.5f, 0.5f, 0f,
    )
    val normals = floatArrayOf(
        0f, 0f, 1f,
        0f, 0f, 1f,
        0f, 0f, 1f,
        0f, 0f, 1f,
    )
    val uvs = floatArrayOf(
        0f, 0f,
        1f, 0f,
        1f, 1f,
        0f, 1f,
    )
    val indices = intArrayOf(0, 1, 2, 0, 2, 3)
    return MeshFace(0, positions, normals, uvs, indices)
}
