package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 355 — the parcel access lists
 * (docs/M6-PARCEL-ACCESS.md).
 *
 * Pure Kotlin, no Android imports: the current
 * parcel's Allowed (flags 1) and Banned (flags 2)
 * resident lists, as a small state the access view
 * reads. The wire half is the vendored trunk pair
 * `Messages.parcelAccessListRequest`
 * (ParcelAccessListRequest, Low 215) /
 * `Incoming.ParcelAccessListReply` (Low 216) —
 * present since the seed, never sent or routed by
 * this shell until this step, while the flat viewer
 * asks for both lists when its parcel tools open.
 * This shell could not read who may enter, or who
 * is banned from, the parcel it stood in at all.
 *
 * Step 356 adds removal editing over the vendored
 * `Messages.parcelAccessListUpdate` (Low 217): a
 * row tap arms, a second tap on the same row
 * confirms, and the whole list goes back minus
 * that entry — every surviving entry carrying the
 * time/flags the grid gave it, never zeroed, so a
 * timed ban keeps its term. The local lists do
 * NOT change on send: the activity re-asks and
 * the grid's fresh reply is the truth (a refused
 * edit — not the parcel's owner — reads back
 * unchanged, never as a removal that happened).
 * Adding was deliberately absent here — no
 * resident picker on this surface to name who to
 * add; step 362 lands it over the friend-add
 * name resolution (VrParcelAccessAdd.kt).
 * Session-only, like the
 * covenant record: a fresh login starts empty, a
 * reply replaces its list whole, and a failed
 * re-ask keeps the lists on show (stale-while-
 * revalidate) with the status line naming the miss.
 * The lists are keyed by the parcel they were asked
 * for (region name + parcel local id): standing in
 * a different parcel drops the old parcel's lists,
 * so one parcel's bans never read as another's.
 * Names are NOT here: they resolve live through the
 * region connect's display-name cache (the
 * inspector's discipline), so an unresolved entry
 * reads "Resident", never a UUID.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** ParcelAccessList flags for the Allowed Residents list (the trunk builder's table). */
const val PARCEL_ACCESS_ALLOWED: Long = 1L

/** ParcelAccessList flags for the Banned Residents list (the trunk builder's table). */
const val PARCEL_ACCESS_BANNED: Long = 2L

/** Which of the parcel's two lists a row belongs to. */
enum class ParcelAccessKind {
    /** Allowed Residents (flags 1). */
    ALLOWED,
    /** Banned Residents (flags 2). */
    BANNED,
}

/**
 * One listed resident as the grid gave them: the
 * id plus the entry's own time/flags (a ban's
 * term rides there). Kept whole because an update
 * replaces the list entire — sending survivors
 * back zeroed would rewrite their terms.
 */
data class ParcelAccessListEntry(
    val agentId: UUID,
    val time: Int = 0,
    val flags: Long = 0L,
) {
    // Who stands on an access list never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "ParcelAccessListEntry(agentId=<redacted>, " +
            "time=$time, flags=$flags)"
}

/**
 * The access-list state for this login: the parcel
 * the lists were asked for, each list once the grid
 * answered it (null while unanswered — an answered
 * empty list is a real answer, never conflated with
 * no answer), and which asks are still out.
 */
data class VrParcelAccess(
    /** The region the standing lists were asked in — lists never cross regions. */
    val regionName: String = "",
    /** The parcel local id the lists were asked for; -1 while nothing was asked. */
    val parcelLocalId: Int = -1,
    /** The parcel's name as the ParcelProperties feed gave it, blank while unknown. */
    val parcelName: String = "",
    /** Allowed entries in the grid's order, null until the grid answers. */
    val allowed: List<ParcelAccessListEntry>? = null,
    /** Banned entries in the grid's order, null until the grid answers. */
    val banned: List<ParcelAccessListEntry>? = null,
    /** List flags whose ask is still out (1 allowed, 2 banned). */
    val pending: Set<Long> = emptySet(),
    /** The last ask had nowhere to go. */
    val failed: Boolean = false,
) {
    // The parcel, its access lists and pending asks never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "VrParcelAccess(regionName=<redacted>, " +
            "parcelLocalId=$parcelLocalId, " +
            "parcelName=<redacted>, " +
            "allowed=${if (allowed == null) null else "<redacted:${allowed.size}>"}, " +
            "banned=${if (banned == null) null else "<redacted:${banned.size}>"}, " +
            "pending=<redacted:${pending.size}>, " +
            "failed=$failed)"

    /** True while either list's ask is still out. */
    val loading: Boolean get() = pending.isNotEmpty()

    /** True once the grid answered at least one list for the standing parcel. */
    val answered: Boolean get() = allowed != null || banned != null

    /**
     * An ask went out for [parcelLocalId] in [region]:
     * both lists pending, standing lists kept on show
     * only while they are the same parcel's — after
     * walking or teleporting elsewhere the old
     * parcel's lists must never read as this one's
     * while the ask is out.
     */
    fun markLoading(region: String, parcelLocalId: Int, parcelName: String): VrParcelAccess =
        if (region == regionName && parcelLocalId == this.parcelLocalId) {
            copy(
                parcelName = parcelName.ifBlank { this.parcelName },
                pending = setOf(PARCEL_ACCESS_ALLOWED, PARCEL_ACCESS_BANNED),
                failed = false,
            )
        } else {
            VrParcelAccess(
                regionName = region,
                parcelLocalId = parcelLocalId,
                parcelName = parcelName,
                pending = setOf(PARCEL_ACCESS_ALLOWED, PARCEL_ACCESS_BANNED),
            )
        }

    /** An ask had nowhere to go: failed, any standing lists kept on show, nothing pending. */
    fun markFailed(): VrParcelAccess = copy(pending = emptySet(), failed = true)

    /**
     * The ask aged out (M6 step 846 —
     * docs/M6-COVENANT-PARCEL-TIMEOUT.md): this ask had
     * no clock at all, so one unanswered list stood
     * pending forever — REFRESH, row taps and the ADD
     * buttons all guard on [loading], so the whole view
     * wedged. Past the record window
     * ([recordRequestExpired], backwards clock
     * included) a still-pending ask marks failed: the
     * pending flags clear, a list that did land stands,
     * and a late reply for the other still lands whole
     * through [withReply]. Inside the window, with no
     * ask outstanding, or once both lists answered,
     * nothing changes.
     */
    fun expireAskIfTimedOut(
        requestedAtMs: Long,
        nowMs: Long,
    ): VrParcelAccess =
        if (loading && recordRequestExpired(requestedAtMs, nowMs)) {
            markFailed()
        } else {
            this
        }

    /**
     * The grid answered one list: it replaces whole
     * (duplicates and the zero id dropped — the grid
     * listing a resident twice, or nobody, is not two
     * rows), its pending flag clears, and the other
     * list stands as it was. A reply for a different
     * parcel, or with flags neither list owns, is
     * ignored whole — a late answer for the parcel
     * behind us never lands on this one.
     */
    fun withReply(
        parcelLocalId: Int,
        flags: Long,
        entries: List<ParcelAccessListEntry>,
    ): VrParcelAccess {
        if (parcelLocalId != this.parcelLocalId) return this
        val kept = entries.filter { it.agentId != UUID(0, 0) }
            .distinctBy { it.agentId }
        return when (flags) {
            PARCEL_ACCESS_ALLOWED ->
                copy(allowed = kept, pending = pending - flags, failed = false)
            PARCEL_ACCESS_BANNED ->
                copy(banned = kept, pending = pending - flags, failed = false)
            else -> this
        }
    }

    /** The answered entries of [kind]'s list, or null while that list is still out. */
    fun entriesFor(kind: ParcelAccessKind): List<ParcelAccessListEntry>? =
        when (kind) {
            ParcelAccessKind.ALLOWED -> allowed
            ParcelAccessKind.BANNED -> banned
        }

    companion object {
        /** A fresh login's access lists: nothing asked, nothing known. */
        val EMPTY: VrParcelAccess = VrParcelAccess()
    }
}

/** One row of the access view: a resident on one of the two lists. */
data class ParcelAccessRow(
    val kind: ParcelAccessKind,
    val agentId: UUID,
) {
    // Who stands on an access list never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "ParcelAccessRow(kind=$kind, " +
            "agentId=<redacted>)"
}

/**
 * The access view's rows: the allowed list first,
 * then the banned, each in the grid's order — the
 * order the flat viewer's two lists keep. An
 * unanswered list contributes no rows (the panel's
 * loading / empty narration covers it, never a
 * fabricated empty list).
 */
fun listedParcelAccessRows(access: VrParcelAccess): List<ParcelAccessRow> =
    (access.allowed.orEmpty().map {
        ParcelAccessRow(ParcelAccessKind.ALLOWED, it.agentId)
    }) +
        (access.banned.orEmpty().map {
            ParcelAccessRow(ParcelAccessKind.BANNED, it.agentId)
        })

/** The wire flags [kind]'s list rides under (1 allowed, 2 banned). */
fun parcelAccessFlags(kind: ParcelAccessKind): Long = when (kind) {
    ParcelAccessKind.ALLOWED -> PARCEL_ACCESS_ALLOWED
    ParcelAccessKind.BANNED -> PARCEL_ACCESS_BANNED
}

/**
 * The replacement list for removing [agentId] from
 * [kind] (step 356), or null when the removal must
 * not go out: an ask still out (the standing list
 * may already be stale), that list unanswered, the
 * resident not on it, or no parcel named. The
 * survivors keep their grid order and their own
 * time/flags whole. Validation only — the caller
 * sends first and the grid's re-asked reply, not
 * this list, becomes the standing truth.
 */
fun parcelAccessRemoval(
    access: VrParcelAccess,
    kind: ParcelAccessKind,
    agentId: UUID,
): List<ParcelAccessListEntry>? {
    if (access.loading || access.parcelLocalId < 0) return null
    val entries = access.entriesFor(kind) ?: return null
    if (entries.none { it.agentId == agentId }) return null
    return entries.filter { it.agentId != agentId }
}

/** How many access rows one page shows — the lists' nine. */
const val PARCEL_ACCESS_PAGE_SIZE: Int = 9

/** How many pages [rowCount] rows run to — at least one, so page 1 of 1 reads honestly. */
fun parcelAccessPageCount(rowCount: Int): Int =
    maxOf(1, (rowCount + PARCEL_ACCESS_PAGE_SIZE - 1) / PARCEL_ACCESS_PAGE_SIZE)

/** The rows on [page] (clamped into range) — a page past the end shows the last page. */
fun parcelAccessPageRows(rows: List<ParcelAccessRow>, page: Int): List<ParcelAccessRow> {
    val clamped = page.coerceIn(0, parcelAccessPageCount(rows.size) - 1)
    return rows.drop(clamped * PARCEL_ACCESS_PAGE_SIZE).take(PARCEL_ACCESS_PAGE_SIZE)
}

/**
 * One row's line: "ALLOWED: <name>" / "BANNED:
 * <name>", an unresolved name reading "Resident",
 * never a UUID (the inspector's discipline).
 */
fun parcelAccessRowLine(row: ParcelAccessRow, name: String): String =
    "${row.kind.name}: ${name.ifBlank { "Resident" }}"

/**
 * The parcel line over the rows: "PARCEL: <name>",
 * a blank name reading "PARCEL: -" (the
 * ParcelProperties feed has not named it yet —
 * never an invented name).
 */
fun parcelAccessParcelLine(parcelName: String): String =
    "PARCEL: ${parcelName.ifBlank { "-" }}"

/**
 * The counts line under the parcel line, once the
 * grid answered: "ALLOWED <n>  BANNED <n>", an
 * unanswered list reading "?" — a list still out
 * never reads as an empty one.
 */
fun parcelAccessCountsLine(access: VrParcelAccess): String =
    "ALLOWED ${access.allowed?.size?.toString() ?: "?"}  " +
        "BANNED ${access.banned?.size?.toString() ?: "?"}"
