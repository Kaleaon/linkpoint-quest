package app.linkpoint.quest.xr

import app.linkpoint.core.model.AvatarClassifiedSummary
import app.linkpoint.core.model.AvatarPickSummary
import java.util.UUID

/**
 * M6 parity, step 380 — profile picks + classifieds
 * lists (docs/M6-PROFILE-LISTS.md).
 *
 * Pure Kotlin, no Android imports: the picks and the
 * classifieds a resident lists in their profile —
 * AvatarPicksReply (Low 178) answering a GenericMessage
 * "avatarpicksrequest", AvatarClassifiedReply (Low 42)
 * answering "avatarclassifiedsrequest" — become
 * something the wearer can read from the resident's
 * profile, their own included. The vendored trunk
 * already carried both reply decodes and both summary
 * models, and its genericMessage builder carries the
 * base's request shape (its str1 parameter carries the
 * trailing NUL linkpoint-base appends by hand — the
 * step-349 notes precedent), so no trunk change rides
 * this step and no SEAM entry is owed. The request
 * builders are base-only (avatarPicksRequest /
 * avatarClassifiedsRequest); the shell sends the same
 * GenericMessage shape directly, as it does for notes.
 *
 * One title-row button cycles the ABOUT block through
 * the lists — PICKS, then CLASSIFIEDS, then back to
 * the about — because the title row's ends are taken
 * (1ST LIFE left, NOTES right, the picture box past
 * it) and the free span between 1ST LIFE and the
 * centred title holds exactly one button. The label
 * names where the next tap goes, lit while a list
 * shows. The lists ride the about block's wrap, paging
 * and filter whole: numbered names, one a line.
 *
 * The cache is this login's, the notes cache's shape:
 * a list fetched once is kept for the login, a fresh
 * login starts empty, and opening a list tab re-asks
 * — a list changed from another viewer shows the old
 * names until the refresh lands, and the old names
 * stay on show while the refresh is in flight. An
 * empty reply is a real answer (no picks / no
 * classifieds listed), never a failure: it caches as
 * an empty list, distinct from never-asked (no entry)
 * and from asked-and-failed.
 *
 * Rows are read-only this step: a pick's detail
 * (pickinforequest / PickInfoReply, both decoded in
 * the trunk) and a classified row opening the standing
 * classified detail are the named next piece.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real
 * Quest runs it.
 */

/** Which profile list tab shows, if any (step 380). */
enum class ProfileListTab { NONE, PICKS, CLASSIFIEDS }

/**
 * The next list tab one tap on the cycle button opens
 * (step 380): about → picks → classifieds → about.
 */
fun nextProfileListTab(tab: ProfileListTab): ProfileListTab = when (tab) {
    ProfileListTab.NONE -> ProfileListTab.PICKS
    ProfileListTab.PICKS -> ProfileListTab.CLASSIFIEDS
    ProfileListTab.CLASSIFIEDS -> ProfileListTab.NONE
}

/**
 * The cycle button's label (step 380): where the next
 * tap goes, never where the wearer already is.
 * "CLASSIFIEDS" is 11 chars — the renderer steps it
 * down to line type in the button's 164 px span.
 */
fun profileListButtonLabel(tab: ProfileListTab): String = when (tab) {
    ProfileListTab.NONE -> "PICKS"
    ProfileListTab.PICKS -> "CLASSIFIEDS"
    ProfileListTab.CLASSIFIEDS -> "PROFILE"
}

/**
 * Whether the profile view shows the PICKS cycle
 * button (step 380): exactly while a record stands —
 * a peer's lists and our own alike (our own listings
 * are ours to read), and a profile with no record has
 * no resident whose lists to ask for yet.
 */
fun profileListsVisible(entry: ProfileEntry?): Boolean =
    entry != null

/**
 * The picks and classifieds lists this login, keyed by
 * the resident they belong to — an immutable value, so
 * one volatile write swaps the whole cache (the notes
 * discipline): the region scope writes it (the reply
 * listeners) while the loop thread reads it (the
 * pixels provider) and writes it too (opening a tab
 * marks it loading) — no torn reads. The entry maps
 * hold only residents the grid answered for; an empty
 * list is the grid's "none listed", kept distinct from
 * absence. The loading / failed sets are per list, so
 * a picks ask never narrates over the classifieds.
 * A fresh login starts empty.
 */
data class VrProfileLists(
    val picks: Map<UUID, List<AvatarPickSummary>> = emptyMap(),
    val classifieds: Map<UUID, List<AvatarClassifiedSummary>> = emptyMap(),
    val picksLoading: Set<UUID> = emptySet(),
    val picksFailed: Set<UUID> = emptySet(),
    val classifiedsLoading: Set<UUID> = emptySet(),
    val classifiedsFailed: Set<UUID> = emptySet(),
) {
    // The lists hold trunk summaries whose
    // generated word prints each pick / ad name:
    // they stand as counts (M6 step 509). The
    // loading / failed id sets stay.
    override fun toString(): String =
        "VrProfileLists(" +
            "picks=<redacted:${picks.values.sumOf { it.size }}>, " +
            "classifieds=<redacted:${classifieds.values.sumOf { it.size }}>, " +
            "picksLoading=$picksLoading, " +
            "picksFailed=$picksFailed, " +
            "classifiedsLoading=$classifiedsLoading, " +
            "classifiedsFailed=$classifiedsFailed)"

    companion object {
        val EMPTY = VrProfileLists()
    }

    /** The cached picks for [id], or null when the grid never answered for them. */
    fun picksFor(id: UUID): List<AvatarPickSummary>? = picks[id]

    /** The cached classifieds for [id], or null when the grid never answered for them. */
    fun classifiedsFor(id: UUID): List<AvatarClassifiedSummary>? = classifieds[id]

    /** True while a picks request for [id] is in flight. */
    fun picksIsLoading(id: UUID): Boolean = id in picksLoading

    /** True when [id]'s last picks request failed (and no retry is in flight). */
    fun picksHasFailed(id: UUID): Boolean = id in picksFailed

    /** True while a classifieds request for [id] is in flight. */
    fun classifiedsIsLoading(id: UUID): Boolean = id in classifiedsLoading

    /** True when [id]'s last classifieds request failed (and no retry is in flight). */
    fun classifiedsHasFailed(id: UUID): Boolean = id in classifiedsFailed

    /**
     * Mark [id]'s picks loading — a fresh request, or a
     * retry after a failure (the failure clears, so the
     * retry is never stuck on the old error). Cached
     * picks stand: a re-request never drops the names
     * the wearer already saw.
     */
    fun markPicksLoading(id: UUID): VrProfileLists =
        copy(picksLoading = picksLoading + id, picksFailed = picksFailed - id)

    /** Mark [id]'s picks failed — the request went out (or could not) and no reply came back. */
    fun markPicksFailed(id: UUID): VrProfileLists =
        copy(picksLoading = picksLoading - id, picksFailed = picksFailed + id)

    /**
     * Record [list] as [id]'s picks — the reply landed:
     * the list joins the cache (empty included — the
     * grid answered "none listed"), and the id leaves
     * loading and failed alike.
     */
    fun withPicks(id: UUID, list: List<AvatarPickSummary>): VrProfileLists = copy(
        picks = picks + (id to list),
        picksLoading = picksLoading - id,
        picksFailed = picksFailed - id,
    )

    /** Mark [id]'s classifieds loading — [markPicksLoading]'s mirror. */
    fun markClassifiedsLoading(id: UUID): VrProfileLists =
        copy(
            classifiedsLoading = classifiedsLoading + id,
            classifiedsFailed = classifiedsFailed - id,
        )

    /** Mark [id]'s classifieds failed — [markPicksFailed]'s mirror. */
    fun markClassifiedsFailed(id: UUID): VrProfileLists =
        copy(
            classifiedsLoading = classifiedsLoading - id,
            classifiedsFailed = classifiedsFailed + id,
        )

    /** Record [list] as [id]'s classifieds — [withPicks]'s mirror. */
    fun withClassifieds(
        id: UUID,
        list: List<AvatarClassifiedSummary>,
    ): VrProfileLists = copy(
        classifieds = classifieds + (id to list),
        classifiedsLoading = classifiedsLoading - id,
        classifiedsFailed = classifiedsFailed - id,
    )
}

/**
 * One list's block text (step 380): what the ABOUT
 * area reads while a list tab shows — the numbered
 * names once the grid answered (an empty list reads
 * [emptyText], the grid's "none listed" in words),
 * "LOADING..." while the first ask is in flight with
 * nothing cached, "COULD NOT LOAD" when the ask failed
 * with nothing cached. Cached names win over loading
 * and failed alike (the profile refresh rule): a
 * re-ask in flight, or one that went nowhere, keeps
 * the names on show. A blank name reads "-" — never a
 * blank row, never an invented name — and a name's
 * own line breaks flatten to spaces, so one entry is
 * always one numbered line before the wrap.
 */
fun profileListBlockText(
    names: List<String>?,
    loading: Boolean,
    failed: Boolean,
    emptyText: String,
): String = when {
    names != null ->
        if (names.isEmpty()) {
            emptyText
        } else {
            names.mapIndexed { i, name ->
                val flat = name.replace('\n', ' ').replace('\r', ' ').trim()
                "${i + 1}. ${flat.ifBlank { "-" }}"
            }.joinToString("\n")
        }
    loading -> "LOADING..."
    failed -> "COULD NOT LOAD"
    else -> ""
}
