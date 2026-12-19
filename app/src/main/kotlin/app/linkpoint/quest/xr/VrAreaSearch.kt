package app.linkpoint.quest.xr

import app.linkpoint.core.scene.SimObject
import java.util.UUID
import kotlin.math.min
import kotlin.math.sqrt

/**
 * M6 parity, step 143 — the name-filtered Area Search from
 * VR (docs/M6-AREA-SEARCH.md): the named later chunk the
 * step-141 doc owed — "the name / owner / description
 * filters joined to the properties store, with the session
 * asking for properties before searching" (the base's
 * `AreaSearch.kt`, design §14 U-51, Firestorm's Area
 * Search). The objects list (step 141) is the flat
 * screen's unfiltered list — the wearer finds an object by
 * distance, not by typing its name. This step is the search:
 * three typed filters (name, owner, description) over the
 * live snapshot joined to the properties store the shell
 * already keeps (`VrObjectInspect`, the inspector's cache),
 * with the SEARCH tap asking the grid for the properties
 * the candidates lack before the results derive — the
 * base's `ViewerSession.searchArea` shape, rebuilt for the
 * shell's single-object request + live cache instead of the
 * base's awaited batch.
 *
 * The search runs locally, over the snapshot the feed
 * already carries — no directory query goes out, so no new
 * wire rides this step and no SEAM entry is owed. The only
 * sends are the properties requests the base's verb sends
 * too (one `RequestObjectPropertiesFamily` per candidate
 * that lacks properties, through the region connect's
 * existing `requestObjectProperties`, flags 0 — the
 * inspector's plain request). The results derive live each
 * frame from the snapshot + the cache, so a reply landing
 * while the results are open adds its rows the frame it
 * lands — the shell's live-discipline, not a one-shot
 * snapshot taken at SEARCH time.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The longest name the VR keyboard types for an area search — SL object names cap at 63 characters. */
const val AREA_SEARCH_NAME_MAX_LENGTH: Int = 63

/** The longest owner name the VR keyboard types — the longest legacy full name (31 + 1 + 31), the people-search cap. */
const val AREA_SEARCH_OWNER_MAX_LENGTH: Int = 63

/** The longest description the VR keyboard types — SL object descriptions cap at 127 characters. */
const val AREA_SEARCH_DESCRIPTION_MAX_LENGTH: Int = 127

/**
 * How many properties requests one SEARCH tap may send —
 * the base's `MAX_PROPERTIES_IN_FLIGHT` (762), the
 * family's bound for one properties burst. The ask never
 * reaches it in practice: the candidates are capped at the
 * objects list's 300 first, and the loading set dedups the
 * ones already in flight — the shell's equivalent of the
 * base's dedup + room.
 */
const val AREA_SEARCH_MAX_PROPERTIES_ASK: Int = 762

/** The status line while an area search's properties are still in flight. */
const val AREA_SEARCH_STATUS_SEARCHING: String = "SEARCHING..."

/**
 * Which objects an Area Search may list — the base's
 * `AreaQuery.rootOnly` / `includeAttachments` flags as one
 * three-state scope, so the VR form carries one button
 * instead of two toggles that only make sense together
 * (attachments are children, so `includeAttachments`
 * only matters with `rootOnly` false — the base's rule).
 * ROOTS is Firestorm's "exclude child prims" default, the
 * step-143 search; PRIMS lists child prims too; ALL adds
 * the worn attachments.
 */
enum class AreaSearchScope {
    ROOTS,
    PRIMS,
    ALL;

    /** The next scope in the cycle — the form's SCOPE button taps through ROOTS → PRIMS → ALL. */
    fun next(): AreaSearchScope = when (this) {
        ROOTS -> PRIMS
        PRIMS -> ALL
        ALL -> ROOTS
    }

    /** The button's label for this scope. */
    fun label(): String = when (this) {
        ROOTS -> "ROOTS ONLY"
        PRIMS -> "CHILD PRIMS"
        ALL -> "ALL OBJECTS"
    }
}

/**
 * The three typed filters of an area search — the base's
 * `AreaQuery` name / ownerName / description, without its
 * distance bounds (the wearer reads distance on every row
 * already; a near / far bound is a later chunk if the
 * wearer asks for it). Each is a case-insensitive
 * substring; null (blank after trim) means no filter on
 * that field. Every filter is ANDed, the base's rule — a
 * search with all three blank is a browse of the region's
 * objects in scope, the events / places browse idiom (M6
 * steps 128 / 129). The scope flags are the base's
 * `rootOnly` / `includeAttachments`, same meanings, same
 * defaults (step 144 — docs/M6-AREA-SEARCH-SCOPE.md).
 */
data class AreaSearchQuery(
    val name: String? = null,
    val ownerName: String? = null,
    val description: String? = null,
    /**
     * Roots only (parentId == 0). Default true, as
     * Firestorm's "exclude child prims" default: a search
     * lists whole objects, and children are reachable
     * through their root's parentId.
     */
    val rootOnly: Boolean = true,
    /**
     * Include attachments (objects parented to an avatar).
     * Only reachable with [rootOnly] false — attachments
     * are children.
     */
    val includeAttachments: Boolean = false,
) {
    // The typed name / owner / description
    // are the wearer's own search text:
    // none ride a toString (M6 step 510).
    override fun toString(): String =
        "AreaSearchQuery(name=<redacted>, " +
            "ownerName=<redacted>, " +
            "description=<redacted>, " +
            "rootOnly=$rootOnly, " +
            "includeAttachments=$includeAttachments)"
    companion object {
        /** The query the drafts carry — each trimmed, blank reading as no filter on that field. */
        fun fromDrafts(
            name: String, ownerName: String, description: String,
            scope: AreaSearchScope = AreaSearchScope.ROOTS,
        ): AreaSearchQuery =
            AreaSearchQuery(
                name = name.trim().takeIf { it.isNotEmpty() },
                ownerName = ownerName.trim().takeIf { it.isNotEmpty() },
                description = description.trim().takeIf { it.isNotEmpty() },
                rootOnly = scope == AreaSearchScope.ROOTS,
                includeAttachments = scope == AreaSearchScope.ALL,
            )
    }

    /** True when no filter stands — the search is a browse of the region's objects in scope. */
    val isBrowse: Boolean get() = name == null && ownerName == null && description == null

    /** This query's scope, derived from its two flags — the round-trip of [fromDrafts]'s scope. */
    val scope: AreaSearchScope get() = when {
        rootOnly -> AreaSearchScope.ROOTS
        includeAttachments -> AreaSearchScope.ALL
        else -> AreaSearchScope.PRIMS
    }

    /** This query with [scope]'s flags — the form's SCOPE button retargets the standing query. */
    fun withScope(scope: AreaSearchScope): AreaSearchQuery = copy(
        rootOnly = scope == AreaSearchScope.ROOTS,
        includeAttachments = scope == AreaSearchScope.ALL,
    )
}

/**
 * One area-search hit: the snapshot's object, the name the
 * properties store gave it (null while its properties never
 * arrived), its flat-screen kind, its hover text, and its
 * 3D distance from us (null while our position is unknown).
 * Every hit carries a full id — a candidate without one has
 * no properties to filter on, so it never reaches the
 * results (the base's note, and the objects list's dim-row
 * rule for the same gap). [hidden] is true while the hit's
 * full id stands in this session's derendered set (M6 step
 * 171 — docs/M6-AREA-SEARCH-HIDDEN.md): the row reads
 * " (HIDDEN)" and draws dim, the objects list's rule, so
 * the wearer sees at a glance what is hidden — and a tap
 * still opens its inspector, whose button reads SHOW.
 */
data class AreaSearchHit(
    val localId: Long,
    val fullId: UUID,
    val name: String?,
    val kind: String,
    val hoverText: String?,
    val distanceM: Float?,
    val hidden: Boolean = false,
) {
    // The object's name and hover text
    // never ride a toString (M6 step
    // 510); ids, kind and flags stay.
    override fun toString(): String =
        "AreaSearchHit(localId=$localId, " +
            "fullId=$fullId, name=<redacted>, " +
            "kind=$kind, hoverText=<redacted>, " +
            "distanceM=$distanceM, hidden=$hidden)"
}

/**
 * Whether [obj] is an attachment — parented to an avatar in
 * the same snapshot — the base's `SceneStore.isAttachment`
 * rule, read off the list the shell holds instead of the
 * store: `parentId != 0` and the parent is an avatar here.
 * An object whose parent never arrived is not an attachment
 * (the base reads the same unknown parent as not an avatar),
 * so an orphaned child still lists under PRIMS.
 */
fun isAreaSearchAttachment(obj: SimObject, objects: List<SimObject>): Boolean {
    if (obj.parentId == 0L) return false
    return objects.any { it.localId == obj.parentId && it.isAvatar }
}

/**
 * The candidates worth asking properties for — the base's
 * `isAreaCandidate` with [query]'s scope: avatars excluded
 * (the simulator sends no ObjectPropertiesFamily for them,
 * so an avatar hit would carry null properties and only its
 * resolved name), roots only under ROOTS (`parentId == 0`,
 * Firestorm's "exclude child prims" default — a search lists
 * whole objects), child prims under PRIMS, attachments under
 * ALL (the base's separate `includeAttachments` flag, only
 * reachable with `rootOnly` false), and only objects with a
 * full id (a terse update before its full one has no
 * properties to filter on). Attachments never reach here
 * under ROOTS or PRIMS: they are children of avatars, so
 * the roots pass drops them under ROOTS and the attachment
 * gate drops them under PRIMS. Nearest first (a null
 * distance sorts last, never first, the objects list's rule;
 * a tie breaks by local id so the order is stable frame to
 * frame), capped at the objects list's 300 — the ask and the
 * search ride this one list, so the two never disagree about
 * who is a candidate (the base's rule for its verb). The
 * snapshot already carries world positions (the session
 * composes a parented object's world transform before
 * handing it over), so the distances here are true
 * distances even for children.
 */
fun areaSearchCandidates(
    objects: List<SimObject>,
    selfPosition: FloatArray?,
    query: AreaSearchQuery = AreaSearchQuery(),
): List<SimObject> {
    val self = selfPosition?.takeIf { it.size >= 3 }
    val rows = ArrayList<SimObject>(min(objects.size, OBJECTS_MAX_ROWS))
    for (obj in objects) {
        if (obj.isAvatar) continue
        if (query.rootOnly && obj.parentId != 0L) continue
        if (!query.includeAttachments && isAreaSearchAttachment(obj, objects)) continue
        if (obj.fullId == null) continue
        rows += obj
    }
    rows.sortWith(
        compareBy<SimObject> {
            if (self == null) Float.MAX_VALUE else {
                val dx = it.position.x - self[0]
                val dy = it.position.y - self[1]
                val dz = it.position.z - self[2]
                sqrt(dx * dx + dy * dy + dz * dz)
            }
        }.thenBy { it.localId },
    )
    return if (rows.size > OBJECTS_MAX_ROWS) rows.subList(0, OBJECTS_MAX_ROWS) else rows
}

/**
 * The candidates whose properties the search still lacks —
 * no cached entry and no request in flight. A failed id
 * re-asks on a new SEARCH tap (the inspector's retry rule:
 * the caller marks it loading before requesting, and
 * [VrObjectInspect.markLoading] clears the failure, so a
 * retry is never stuck on the old error). A cached entry
 * stands: the ask never re-asks for properties the wearer
 * already has. The list is capped at
 * [AREA_SEARCH_MAX_PROPERTIES_ASK], the base's in-flight
 * bound — the candidates are already capped at 300, so the
 * cap is a guard, never the bound that bites.
 */
fun areaSearchMissingProperties(
    candidates: List<SimObject>,
    inspect: VrObjectInspect,
): List<UUID> {
    val out = ArrayList<UUID>()
    for (obj in candidates) {
        val id = obj.fullId ?: continue
        if (inspect.entryFor(id) != null) continue
        if (inspect.isLoading(id)) continue
        out += id
        if (out.size >= AREA_SEARCH_MAX_PROPERTIES_ASK) break
    }
    return out
}

/**
 * The pure Area Search query: [candidates] (the
 * [areaSearchCandidates] list, nearest first) joined to the
 * properties store [inspect], distances from [selfPosition]
 * (the 3D Euclidean rule, the objects list's — the radar's
 * are horizontal, these are not). [ownerNameOf] resolves an
 * owner id to a name (the activity passes its display-name
 * cache). [derendered] is this session's hidden full ids
 * (M6 step 171): a hit whose id stands in it carries
 * `hidden`, so its row reads " (HIDDEN)" and draws dim —
 * the objects list's rule, and the filter never drops a
 * hit, so a hidden object still lists and still opens its
 * inspector. The filters are the base's `searchArea` rules,
 * field for field: a name filter matches the entry's name
 * as a case-insensitive substring, an owner filter matches
 * the resolved owner name the same way, a description filter
 * matches the entry's description — and an object whose
 * properties never arrived matches nothing while any
 * property filter stands (the base's rule: the session asks
 * first, and what never answers cannot match). With no
 * filter standing, every candidate lists — the browse. A
 * hit with no entry lists under the objects-list text (kind
 * + local id + hover + distance), never under a guessed
 * name. Results stay in candidate order (nearest first),
 * capped at the objects list's 300 by the candidates.
 */
fun areaSearchHits(
    candidates: List<SimObject>,
    inspect: VrObjectInspect,
    selfPosition: FloatArray?,
    query: AreaSearchQuery,
    derendered: Set<UUID> = emptySet(),
    ownerNameOf: (UUID) -> String? = { null },
): List<AreaSearchHit> {
    val nameNeedle = query.name?.trim()?.takeIf { it.isNotEmpty() }?.lowercase()
    val ownerNeedle = query.ownerName?.trim()?.takeIf { it.isNotEmpty() }?.lowercase()
    val descNeedle = query.description?.trim()?.takeIf { it.isNotEmpty() }?.lowercase()
    val self = selfPosition?.takeIf { it.size >= 3 }
    val out = ArrayList<AreaSearchHit>(min(candidates.size, OBJECTS_MAX_ROWS))
    for (obj in candidates) {
        val id = obj.fullId ?: continue
        val props = inspect.entryFor(id)
        if (nameNeedle != null && (props?.name?.lowercase()?.contains(nameNeedle) != true)) continue
        if (ownerNeedle != null) {
            val ownerName = props?.ownerId?.let(ownerNameOf)
            if (ownerName?.lowercase()?.contains(ownerNeedle) != true) continue
        }
        if (descNeedle != null && (props?.description?.lowercase()?.contains(descNeedle) != true)) continue
        val distance = if (self != null) {
            val dx = obj.position.x - self[0]
            val dy = obj.position.y - self[1]
            val dz = obj.position.z - self[2]
            sqrt(dx * dx + dy * dy + dz * dz)
        } else {
            null
        }
        out += AreaSearchHit(
            localId = obj.localId,
            fullId = id,
            name = props?.name?.takeIf { it.isNotBlank() },
            kind = objectKindLabel(obj),
            hoverText = obj.text?.takeIf { it.isNotBlank() },
            distanceM = distance,
            hidden = id in derendered,
        )
    }
    return if (out.size > OBJECTS_MAX_ROWS) out.subList(0, OBJECTS_MAX_ROWS) else out
}

/**
 * One result row's line: the name first (that is what the
 * wearer searched for) — `"Chair" - Mesh #12 - 12 m` —
 * then the objects-list identity (kind + local id) and the
 * 3D distance. A hit with no name yet reads the
 * objects-list text verbatim (kind + local id + hover +
 * distance), never a guessed name. No distance yet reads
 * without the distance — a missing fact reads as absent,
 * never as a guessed "0 m". A hidden hit (M6 step 171)
 * reads " (HIDDEN)" at the end, the objects list's rule —
 * in the named branch as its own suffix, in the nameless
 * branch through the list text's own hidden mark.
 */
fun areaSearchRowText(hit: AreaSearchHit): String {
    val name = hit.name
    if (name == null) {
        return objectRowText(
            ObjectRow(hit.localId, hit.fullId, hit.kind, hit.hoverText, hit.distanceM, hidden = hit.hidden),
        )
    }
    val sb = StringBuilder()
    sb.append("\"").append(name).append("\" - ").append(hit.kind).append(" #").append(hit.localId)
    hit.distanceM?.let { sb.append(" - ").append(it.toInt()).append(" m") }
    if (hit.hidden) sb.append(" (HIDDEN)")
    return sb.toString()
}

/**
 * True while any id the SEARCH tap asked for is still
 * loading — the results view reads "SEARCHING..." while
 * true, so a search whose properties are still in flight
 * never reads as a search that found nothing. A failed
 * send is not loading (the inspector's `markFailed`
 * clears it), so a search that went nowhere names "NOT
 * CONNECTED" on its status line instead of searching
 * forever.
 */
fun areaSearchStillLoading(askedIds: List<UUID>, inspect: VrObjectInspect): Boolean =
    askedIds.any { inspect.isLoading(it) }

/**
 * The scope's word on the header / done lines — empty for
 * ROOTS, the default, so the step-143 lines stand unchanged;
 * "PRIMS" / "ALL" while the search lists beyond the roots.
 */
fun areaSearchScopeWord(query: AreaSearchQuery): String = when (query.scope) {
    AreaSearchScope.ROOTS -> ""
    AreaSearchScope.PRIMS -> "PRIMS"
    AreaSearchScope.ALL -> "ALL"
}

/**
 * The results view's header line: the filters that stand,
 * then the scope word when the search lists beyond the
 * roots, then the count — `NAME "chair" - 12 RESULTS`, or
 * `BROWSE - 128 RESULTS` when none stands (the objects
 * header's always-plural style). The line is the query the
 * wearer sent, so a results view left open across a region
 * change still names what it searched for.
 */
fun areaSearchHeaderLine(query: AreaSearchQuery, resultCount: Int): String {
    val parts = ArrayList<String>(5)
    query.name?.let { parts += "NAME \"$it\"" }
    query.ownerName?.let { parts += "OWNER \"$it\"" }
    query.description?.let { parts += "DESC \"$it\"" }
    if (parts.isEmpty()) parts += "BROWSE"
    areaSearchScopeWord(query).takeIf { it.isNotEmpty() }?.let { parts += it }
    parts += "$resultCount RESULTS"
    return parts.joinToString(" - ")
}

/**
 * The DONE line for the search form: the first filter that
 * stands, named before the send — `SEARCH NAME "chair"`,
 * `SEARCH OWNER "pyn"`, `SEARCH DESC "red"` — or `BROWSE
 * ALL ROOTS` when all three drafts are blank (the
 * events-browse idiom: DONE names the browse before the
 * send). The form's status carries it, so the wearer sees
 * what SEARCH will send before tapping it. A scope beyond
 * the roots rides as a suffix — `SEARCH NAME "chair" -
 * PRIMS`, `BROWSE ALL PRIMS`, `BROWSE ALL OBJECTS` — so
 * the line names the whole search, filters and scope.
 */
fun areaSearchDoneLine(query: AreaSearchQuery): String {
    val scopeSuffix = areaSearchScopeWord(query).takeIf { it.isNotEmpty() }?.let { " - $it" } ?: ""
    return when {
        query.name != null -> "SEARCH NAME \"${query.name}\"$scopeSuffix"
        query.ownerName != null -> "SEARCH OWNER \"${query.ownerName}\"$scopeSuffix"
        query.description != null -> "SEARCH DESC \"${query.description}\"$scopeSuffix"
        query.scope == AreaSearchScope.PRIMS -> "BROWSE ALL PRIMS"
        query.scope == AreaSearchScope.ALL -> "BROWSE ALL OBJECTS"
        else -> "BROWSE ALL ROOTS"
    }
}

/** How many pages [hits] fill at [OBJECTS_LIST_ROWS] a page — one, never zero. */
fun areaSearchPageCount(hits: List<AreaSearchHit>): Int =
    maxOf(1, (hits.size + OBJECTS_LIST_ROWS - 1) / OBJECTS_LIST_ROWS)

/** The page's slice of [hits] — a page past either end clamps, never reads past the list. */
fun areaSearchPageRows(hits: List<AreaSearchHit>, page: Int): List<AreaSearchHit> {
    val count = areaSearchPageCount(hits)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * OBJECTS_LIST_ROWS
    val to = min(hits.size, from + OBJECTS_LIST_ROWS)
    return if (from >= to) emptyList() else hits.subList(from, to)
}

/** One page back — a no-op on the first page. */
fun areaSearchPageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/** One page forward — a no-op on the last page. */
fun areaSearchPageDown(page: Int, hitCount: Int): Int {
    val count = maxOf(1, (hitCount + OBJECTS_LIST_ROWS - 1) / OBJECTS_LIST_ROWS)
    return (page + 1).coerceAtMost(count - 1)
}

/** The longest area-search-filter query the keyboard takes (step 242 — docs/M6-AREA-SEARCH-FILTER.md): the longest object name, the objects filter's cap. */
const val AREA_SEARCH_FILTER_MAX_LENGTH: Int = 63

/**
 * The hits narrowed to [query] (step 242): the
 * results already page nine rows a page (step 143)
 * but had no quick narrow, so finding one hit in a
 * 300-row result meant paging through all of it —
 * or re-running the search with different typed
 * filters. This is the objects filter (step 221)
 * over what the result row already shows. A blank
 * query is the identity — the whole result,
 * nearest-first order untouched. Otherwise the
 * query is trimmed and matched case-insensitively
 * as a substring of the name the row shows
 * ([AreaSearchHit.name], when properties gave it
 * one) OR the kind OR the hover text OR the
 * distance the row shows ("12 m") OR the
 * "(HIDDEN)" mark a derendered hit carries (step
 * 171). Each haystack is checked alone, never
 * concatenated, so a query cannot match across a
 * boundary. The local id the row shows and the
 * full id behind it are ids, never haystacks; the
 * owner and description are not row text (they
 * are search-form filters, step 143), so neither
 * is a haystack either. Order preserved. Purely
 * local: no wire, no re-search, and a hit whose
 * properties land under a standing query is
 * narrowed the same way.
 */
fun areaSearchFilter(
    hits: List<AreaSearchHit>,
    query: String,
): List<AreaSearchHit> {
    val needle = query.trim()
    if (needle.isEmpty()) return hits
    return hits.filter { hit ->
        (hit.name?.contains(needle, ignoreCase = true) ?: false) ||
            hit.kind.contains(needle, ignoreCase = true) ||
            (hit.hoverText?.contains(needle, ignoreCase = true) ?: false) ||
            (hit.distanceM?.let { "${it.toInt()} m".contains(needle, ignoreCase = true) } ?: false) ||
            (hit.hidden && "(HIDDEN)".contains(needle, ignoreCase = true))
    }
}

/** What a tap on the FILTER button means (step 242). */
sealed interface AreaSearchFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : AreaSearchFilterTap
    /** A query stands — the tap clears it, the objects filter's toggle shape: a lit FILTER tapped again stands down. */
    object Clear : AreaSearchFilterTap
}

/**
 * One FILTER tap, gated (step 242): with no query
 * standing the keyboard opens (draft blank); with
 * one standing the tap clears it and the whole
 * result returns. DONE on the keyboard with a
 * blank draft clears the same way
 * ([areaSearchFilterApply]).
 */
fun areaSearchFilterTap(query: String): AreaSearchFilterTap =
    if (query.isBlank()) AreaSearchFilterTap.OpenKeyboard
    else AreaSearchFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 242):
 * the draft trimmed, capped at
 * [AREA_SEARCH_FILTER_MAX_LENGTH] — a blank draft
 * applies blank, which is the clear.
 */
fun areaSearchFilterApply(draft: String): String =
    draft.trim().take(AREA_SEARCH_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 242)
 * — the query and the match count against the
 * whole result; a blank query (the clear) reads
 * empty.
 */
fun areaSearchFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"
