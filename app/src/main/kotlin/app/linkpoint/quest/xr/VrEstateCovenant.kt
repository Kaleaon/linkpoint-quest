package app.linkpoint.quest.xr

import app.linkpoint.core.model.EstateCovenantInfo
import java.util.UUID

/**
 * M6 parity, step 354 — the region estate covenant
 * (docs/M6-ESTATE-COVENANT.md).
 *
 * Pure Kotlin, no Android imports: the covenant record
 * the grid answers with, as a small state the covenant
 * view reads. The wire half is the vendored trunk pair
 * `Messages.estateCovenantRequest` (EstateCovenantRequest,
 * Low 203) / `Incoming.EstateCovenantReply` (Low 204) —
 * present since the seed, never sent or routed by this
 * shell until this step. The flat viewer asks on opening
 * its estate tools and again on its Refresh button
 * (EstateToolsSection) and shows the estate name (blank
 * reads "Unnamed Estate"), the owner, the covenant's
 * update time while the timestamp stands, and the
 * covenant notecard id; this shell had no surface for
 * any of it, so a wearer could not read whose estate
 * they were standing in or whether a covenant stands.
 *
 * Session-only, like the inspect cache: a fresh login
 * starts empty, a reply replaces the record whole, and
 * a failed re-ask keeps the record on show (stale-while-
 * revalidate) with the status line naming the miss. The
 * owner name is NOT here: it resolves live through the
 * region connect's display-name cache (the inspector's
 * discipline), so an unresolved owner reads "Resident",
 * never a UUID — the trunk falls back to the raw id,
 * which a VR panel cannot usefully show.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The covenant state for this login: the record, and whether an ask is out or failed. */
data class VrEstateCovenant(
    val info: EstateCovenantInfo? = null,
    val loading: Boolean = false,
    val failed: Boolean = false,
    /** The region the standing record was asked in — a record never crosses regions. */
    val regionName: String = "",
) {
    // The covenant record and its region never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "VrEstateCovenant(" +
            "info=${if (info == null) null else "<redacted>"}, " +
            "loading=$loading, failed=$failed, " +
            "regionName=<redacted>)"

    /**
     * An ask went out in [region]: loading, a standing
     * record kept on show only while it is the same
     * region's — after a teleport the old estate must
     * never read as this region's while the ask is out.
     */
    fun markLoading(region: String): VrEstateCovenant =
        if (region == regionName) copy(loading = true, failed = false)
        else VrEstateCovenant(loading = true, regionName = region)

    /** An ask had nowhere to go: failed, any standing record kept on show. */
    fun markFailed(): VrEstateCovenant = copy(loading = false, failed = true)

    /**
     * The ask aged out (M6 step 846 —
     * docs/M6-COVENANT-PARCEL-TIMEOUT.md): this ask had
     * no clock at all, so an unanswered covenant stood
     * loading forever and its REFRESH guard wedged shut.
     * Past the record window ([recordRequestExpired],
     * backwards clock included) a still-loading ask
     * marks failed — a standing record kept on show —
     * so REFRESH comes back; inside the window, with
     * no ask outstanding, or once answered, nothing
     * changes.
     */
    fun expireAskIfTimedOut(
        requestedAtMs: Long,
        nowMs: Long,
    ): VrEstateCovenant =
        if (loading && recordRequestExpired(requestedAtMs, nowMs)) {
            markFailed()
        } else {
            this
        }

    /** The grid answered: the record replaces whole, loading and failure clear. */
    fun withInfo(info: EstateCovenantInfo): VrEstateCovenant =
        VrEstateCovenant(info = info, regionName = regionName)

    companion object {
        /** A fresh login's covenant: nothing asked, nothing known. */
        val EMPTY: VrEstateCovenant = VrEstateCovenant()
    }
}

/** The ESTATE line: the grid's name, blank reading "UNNAMED ESTATE" (the trunk's word). */
fun estateNameLine(info: EstateCovenantInfo): String =
    "ESTATE: ${info.estateName.ifBlank { "UNNAMED ESTATE" }}"

/** The OWNER line: the resolved name, blank or unresolved reading "Resident". */
fun estateOwnerLine(ownerName: String): String =
    "OWNER: ${ownerName.ifBlank { "Resident" }}"

/**
 * The UPDATED line: the covenant timestamp as a UTC
 * calendar date, or "UPDATED: -" while no timestamp
 * stands (the trunk hides the line then; the panel
 * keeps its row so the rows never jump). UTC, named as
 * such: the pure model has no timezone, and an unlabelled
 * local-looking date would be a guess.
 */
fun estateUpdatedLine(info: EstateCovenantInfo): String =
    if (info.timestamp <= 0L) "UPDATED: -"
    else "UPDATED: ${utcDateOf(info.timestamp)} UTC"

/** The COVENANT line: the notecard id, a zero id reading NONE (no covenant stands). */
fun estateCovenantLine(info: EstateCovenantInfo): String =
    if (info.covenantId == UUID(0, 0)) "COVENANT: NONE"
    else "COVENANT: ${info.covenantId}"

/**
 * The UTC calendar date (YYYY-MM-DD) of [epochSeconds],
 * by the civil-from-days algorithm — no timezone, no
 * locale, the same answer on the harness and the
 * headset. Negative input never reaches here (the
 * UPDATED line guards it), but the arithmetic holds
 * for it all the same.
 */
fun utcDateOf(epochSeconds: Long): String {
    val days = Math.floorDiv(epochSeconds, 86_400L) + 719_468L
    val era = Math.floorDiv(days, 146_097L)
    val doe = days - era * 146_097L
    val yoe = (doe - doe / 1_460 + doe / 36_524 - doe / 146_096) / 365
    val y = yoe + era * 400
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val d = doy - (153 * mp + 2) / 5 + 1
    val m = if (mp < 10) mp + 3 else mp - 9
    val year = if (m <= 2) y + 1 else y
    fun pad(v: Long, w: Int): String = v.toString().padStart(w, '0')
    return "${pad(year, 4)}-${pad(m, 2)}-${pad(d, 2)}"
}
