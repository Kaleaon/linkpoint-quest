package app.linkpoint.quest.xr

import app.linkpoint.core.net.Incoming
import java.util.UUID
import kotlin.math.sqrt

/**
 * M6 parity, step 28 — the whole-region radar from the coarse
 * nearby feed (docs/M6-COARSE-NEARBY.md).
 *
 * Pure Kotlin, no Android imports: the simulator's
 * `CoarseLocationUpdate` (the flat viewer's whole-region
 * nearby list — Linkpoint-Android `RadarScreen` plots it as
 * the 256 m region square, absolute coordinates, the wearer
 * as a white dot) turned into the list the radar panel plots
 * in REGION mode. The step-27 radar plots only what the
 * snapshot knows — the residents inside 32 m — because the
 * snapshot was the only nearby list this shell had; the
 * coarse feed is the second list, and it covers the whole
 * region.
 *
 * The wire shape is the vendored trunk's
 * `Incoming.CoarseLocations` (already decoded — Messages.kt):
 * one `Location` block per agent (X / Y / Z as bytes), one
 * `Index` block (`you`, our slot), one `AgentData` block per
 * agent (the UUIDs, parallel to the locations, our own slot
 * included — verified against a live OpenSim 0.9.3 by the
 * base, which reads the two lists by the same index). The
 * bytes are region metres for X and Y, and Z is in 4 m steps
 * (the base's `applyCoarse` multiplies it by 4 — the flat
 * radar's "z ≈" the same way).
 *
 * Distances here are horizontal, like the step-27 radar's:
 * the plot is top-down, so a resident on a sky platform
 * reads by their ground distance, not their 3D distance —
 * the row's metres are the same number the dot's place
 * uses, never two numbers for one resident. (The base's
 * `applyCoarse` computes a 3D distance for its list; this
 * model deliberately does not — its only consumer is the
 * radar, and the radar is top-down.)
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The region is 256 m square — the flat radar's plot, and the REGION mode's. */
const val REGION_SIZE_M: Float = 256f

/** One resident from the coarse feed: region metres, and their horizontal distance from us. */
data class CoarseNearbyEntry(
    val agentId: UUID,
    /** Region X in metres (the wire byte, as-is). */
    val xM: Int,
    /** Region Y in metres (the wire byte, as-is). */
    val yM: Int,
    /** Region Z in metres (the wire byte × 4 — the coarse feed quantizes height). */
    val zM: Int,
    /** Horizontal metres from our coarse slot — the radar's dot and row number. */
    val distanceM: Float,
) {
    // The resident's region position never rides
    // a toString (M6 step 524).
    override fun toString(): String =
        "CoarseNearbyEntry(agentId=$agentId, " +
            "xM=<redacted>, yM=<redacted>, " +
            "zM=<redacted>, distanceM=$distanceM)"
}

/** Our own slot from the coarse feed: region metres, Z in 4 m steps like the entries. */
data class CoarseYou(
    val xM: Int,
    val yM: Int,
    val zM: Int,
) {
    // Our own region position never rides a
    // toString (M6 step 524).
    override fun toString(): String =
        "CoarseYou(xM=<redacted>, yM=<redacted>, " +
            "zM=<redacted>)"
}

/**
 * The coarse nearby list for one update: the other
 * residents in the region, nearest first, and our own
 * slot — the plot's centre in REGION mode is our slot,
 * not the snapshot's head position, because the coarse
 * feed carries our position itself. [you] is null when
 * the update carries no usable slot for us (the plot
 * then draws empty, never a dot at a guessed place).
 */
data class CoarseNearby(
    val entries: List<CoarseNearbyEntry>,
    val you: CoarseYou?,
    /**
     * Wall-clock ms the update arrived (M6 step 842,
     * docs/M6-COARSE-NEARBY-EXPIRY.md); 0 = undated, which
     * never reads as live.
     */
    val receivedAtMs: Long = 0L,
) {
    // The entries and our slot whole never ride
    // a toString (M6 step 524).
    override fun toString(): String =
        "CoarseNearby(entries=<redacted:${entries.size}>, " +
            "you=<redacted:${you != null}>)"

    companion object {
        val EMPTY = CoarseNearby(emptyList(), null)
    }
}

/**
 * The coarse nearby list from one `CoarseLocationUpdate`:
 * our own slot first (by [Incoming.CoarseLocations.youIndex]),
 * then every other resident with an id — nearest first.
 * Skips our own slot, any location without a parallel id,
 * and any id that is our own [selfId] (the feed carries our
 * slot, and the base skips it the same way); a location
 * short of three bytes is skipped, never read past its end.
 * Never throws: an update with no usable slot for us, or no
 * locations at all, yields [CoarseNearby.EMPTY], never a crash.
 */
fun coarseNearbyFor(
    coarse: Incoming.CoarseLocations,
    selfId: UUID?,
    nowMs: Long = 0L,
): CoarseNearby {
    val youLoc = coarse.locations.getOrNull(coarse.youIndex)
    if (youLoc == null || youLoc.size < 3) return CoarseNearby.EMPTY
    // M6 step 568: the wire carries u8
    // coordinates; a slot outside 0..255
    // is no coarse slot — its Int
    // differences overflowed and aliased
    // a far resident as near (and z * 4
    // wrapped). Out-of-byte slots plot
    // nothing / are skipped, never aliased.
    if (youLoc.any { it !in 0..255 }) return CoarseNearby.EMPTY
    val you = CoarseYou(youLoc[0], youLoc[1], youLoc[2] * 4)
    val entries = ArrayList<CoarseNearbyEntry>()
    for ((i, loc) in coarse.locations.withIndex()) {
        if (i == coarse.youIndex) continue
        if (loc.size < 3) continue
        if (loc.any { it !in 0..255 }) continue
        val id = coarse.ids.getOrNull(i) ?: continue
        if (id == selfId) continue
        val dx = (loc[0] - youLoc[0]).toFloat()
        val dy = (loc[1] - youLoc[1]).toFloat()
        entries += CoarseNearbyEntry(id, loc[0], loc[1], loc[2] * 4, sqrt(dx * dx + dy * dy))
    }
    entries.sortBy { it.distanceM }
    return CoarseNearby(entries, you, nowMs)
}

/**
 * How long a coarse nearby list may stand without a fresh
 * `CoarseLocationUpdate` before it expires (M6 step 842,
 * docs/M6-COARSE-NEARBY-EXPIRY.md). The feed is periodic
 * and its rate on a live region is unmeasured here
 * (docs/M6-COARSE-NEARBY.md), so the window matches the
 * typing presence's 15 s: generous against a slow feed,
 * finite against a dead one. Before this the list stood
 * until the session reset — a stalled feed froze the
 * REGION radar on residents who had left, and the follow
 * tick kept walking to a coarse position nobody reported
 * any more (its stale stamp only ages on a null position,
 * which a frozen list never yields). A starting value to
 * tune on-device.
 */
const val COARSE_NEARBY_MAX_AGE_MS: Long = 15_000L

/**
 * True when [nearby] is older than [COARSE_NEARBY_MAX_AGE_MS]
 * at [nowMs] (M6 step 842), when the clock ran backwards
 * and its age cannot be known, or when it stands undated.
 * An empty list (no usable slot for us) is never expired —
 * there is nothing standing to expire.
 */
fun coarseNearbyExpired(nearby: CoarseNearby, nowMs: Long): Boolean {
    if (nearby.you == null) return false
    if (nearby.receivedAtMs <= 0L) return true
    val ageMs = nowMs - nearby.receivedAtMs
    return ageMs !in 0..COARSE_NEARBY_MAX_AGE_MS
}

/**
 * [nearby] while it is live at [nowMs], [CoarseNearby.EMPTY]
 * once it expires (M6 step 842) — the value every reader
 * (the REGION radar plot and its rows, the follow tick's
 * coarse position) judges, so a dead feed reads as no feed
 * instead of as residents frozen where they stood.
 */
fun coarseNearbyLive(nearby: CoarseNearby, nowMs: Long): CoarseNearby =
    if (coarseNearbyExpired(nearby, nowMs)) CoarseNearby.EMPTY else nearby

/** The radar view's range: the snapshot's 32 m, or the coarse feed's whole region. */
enum class RadarRangeMode {
    /** The step-27 plot: the snapshot's residents inside 32 m, wearer-centred, with range rings. */
    NEARBY,

    /** The step-28 plot: the coarse feed's residents across the whole 256 m region, absolute. */
    REGION,
}

/**
 * The radar plot for one coarse nearby list: one dot per
 * resident, nearest first, at most [RADAR_MAX_DOTS] of
 * them — the same cap as the nearby plot, so a crowd never
 * floods the panel; the plot still carries every resident
 * uncapped for the paging list (M6 step 232). The dots carry their offset from our
 * coarse slot (the renderer adds our slot back to place
 * them at absolute region coords); the plot carries our
 * slot so the renderer can place the wearer's dot too.
 * Names come from [nameOf] (the display-name cache — the
 * same lookup the presence plates read); an unanswered id
 * plots dim and reads "Resident" in the list, never a UUID
 * fragment. A list with no usable slot for us plots empty
 * in REGION mode — never a dot at a guessed place.
 */
fun coarseRadarPlotFor(nearby: CoarseNearby, nameOf: (UUID) -> String?): RadarPlot {
    val you = nearby.you ?: return RadarPlot(emptyList(), 0, RadarRangeMode.REGION, 0, 0)
    // M6 step 568: as in coarseNearbyFor —
    // an out-of-byte slot/entry differences
    // overflow and alias the dot's place.
    if (you.xM !in 0..255 || you.yM !in 0..255) {
        return RadarPlot(emptyList(), 0, RadarRangeMode.REGION, 0, 0)
    }
    val dots = ArrayList<RadarDot>()
    for (entry in nearby.entries) {
        if (entry.xM !in 0..255 || entry.yM !in 0..255) continue
        val name = nameOf(entry.agentId)
        dots += RadarDot(
            entry.agentId,
            (entry.xM - you.xM).toFloat(),
            (entry.yM - you.yM).toFloat(),
            entry.distanceM,
            name,
            name != null,
        )
    }
    dots.sortBy { it.distanceM }
    return RadarPlot(
        dots.take(RADAR_MAX_DOTS), nearby.entries.size, RadarRangeMode.REGION, you.xM, you.yM,
        residents = dots,
    )
}
