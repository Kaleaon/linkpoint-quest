package app.linkpoint.quest.xr

import app.linkpoint.core.scene.PCode
import app.linkpoint.core.scene.SculptKind
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.Vec3
import java.util.UUID
import kotlin.math.min
import kotlin.math.sqrt

/**
 * M6 parity, step 141 — the objects list from VR
 * (docs/M6-OBJECTS.md): the flat viewer's Objects screen
 * (InfoScreens.kt `ObjectsScreen`), rebuilt for the panel.
 *
 * Pure Kotlin, no Android imports: the region's objects as
 * the session's snapshot last described them, listed
 * nearest first with the flat screen's kind + hover text +
 * distance — a row tap opens the inspector for that object
 * (the touch path's `openObjectInspect`, same full id).
 * The name-filtered Area Search (the base's
 * `AreaSearch.kt`, design §14 U-51) landed as step 143
 * (docs/M6-AREA-SEARCH.md): the filters joined to the
 * properties store, with the session asking for properties
 * before searching — the objects view's title row carries
 * its SEARCH button.
 *
 * Distances are 3D Euclidean (the flat screen's rule —
 * the radar's are horizontal, these are not), from the
 * snapshot's world position (the feed resolves each
 * object's world transform before handing the snapshot
 * over — docs/M2-WORLD-SYNC.md) to the avatar's region
 * position. A snapshot object with no full id yet (a
 * terse update before its full one) still lists — the
 * base's Area Search notes the same gap — but its row
 * draws dim and its tap refuses "NO OBJECT ID" instead
 * of opening an inspector for an id the shell does not
 * have (the place detail's refusal idiom, M6 step 130).
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many object rows one page shows — the panels' nine-row pitch. */
const val OBJECTS_LIST_ROWS: Int = 9

/** The most rows the list ever carries — the flat screen's take(300). */
const val OBJECTS_MAX_ROWS: Int = 300

/** One listed object: the snapshot's object, its distance from us, and its flat-screen kind. */
data class ObjectRow(
    val localId: Long,
    val fullId: UUID?,
    val kind: String,
    val hoverText: String?,
    val distanceM: Float?,
    /**
     * True while this session derendered this object (M6
     * step 150, docs/M6-OBJECT-DERENDER.md): the row reads
     * "(HIDDEN)" and draws dim, so the wearer sees at a
     * glance what is hidden — and a tap still opens the
     * inspector, whose HIDE button reads SHOW then, so
     * the list is the way back.
     */
    val hidden: Boolean = false,
) {
    // The object's hover text never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "ObjectRow(localId=$localId, fullId=$fullId, " +
            "kind=$kind, " +
            "hoverText=${if (hoverText == null) null else "<redacted>"}, " +
            "distanceM=$distanceM, hidden=$hidden)"

    /** Whether the row opens an inspector — a full id the shell actually has. */
    val inspectable: Boolean get() = fullId != null
}

/**
 * The 3D distance from [selfPosition] to [position], or
 * null when there is no usable distance (step 570 —
 * docs/M6-OBJECT-DISTANCE.md): no self position yet, a
 * non-finite component on either side, or a separation
 * so large the squared sum overflows to infinity. A
 * missing distance reads as absent — the row's own rule
 * — never as the guessed "0 m" a NaN's toInt() gave, nor
 * the saturated metres an infinite one gave. Ordinary
 * separations are bit-for-bit the old sqrt.
 */
fun objectDistanceM(position: Vec3, selfPosition: FloatArray?): Float? {
    val self = selfPosition?.takeIf { it.size >= 3 } ?: return null
    val dx = position.x - self[0]
    val dy = position.y - self[1]
    val dz = position.z - self[2]
    if (!dx.isFinite() || !dy.isFinite() || !dz.isFinite()) return null
    val distance = sqrt(dx * dx + dy * dy + dz * dz)
    return distance.takeIf { it.isFinite() }
}

/**
 * A distance as the row shows it ("12 m"), or null when
 * the row shows none (step 570): no distance, a
 * non-finite or negative one, or one at/past 2^31 m,
 * where toInt() would saturate and name a distance the
 * object is not at. The distance itself still stands
 * for sorting; only its text refuses.
 */
fun distanceMetresText(distanceM: Float?): String? =
    distanceM
        ?.takeIf { it.isFinite() && it >= 0f && it < 2147483648f }
        ?.let { "${it.toInt()} m" }

/** The flat screen's counts line, over the whole snapshot (avatars included, like the flat header). */
data class ObjectsCounts(
    val objects: Int = 0,
    val avatars: Int = 0,
    val withParticles: Int = 0,
    val meshes: Int = 0,
    val sculpts: Int = 0,
)

/**
 * The flat screen's kind rule, verbatim: a mesh sculpt is
 * "Mesh", any other sculpt is "Sculpt", a plain prim is
 * "Prim", and anything else names its pcode — the wearer
 * can tell a mesh from a prim at a glance, and an odd
 * pcode reads as a number instead of a guessed word.
 */
fun objectKindLabel(obj: SimObject): String = when {
    obj.sculpt?.kind == SculptKind.MESH -> "Mesh"
    obj.sculpt != null -> "Sculpt"
    obj.pcode == PCode.PRIM -> "Prim"
    else -> "Object (pcode ${obj.pcode})"
}

/**
 * The flat screen's counts, over the snapshot as given:
 * every object (avatars included) + the avatars among
 * them + the ones with particles + the meshes + the
 * sculpts. Attachments count — the flat screen counts
 * what the snapshot carries, and the snapshot carries
 * them (they ride along, counted not drawn).
 */
fun objectsCounts(objects: List<SimObject>): ObjectsCounts = ObjectsCounts(
    objects = objects.size,
    avatars = objects.count { it.isAvatar },
    withParticles = objects.count { it.particles != null },
    meshes = objects.count { it.sculpt?.kind == SculptKind.MESH },
    sculpts = objects.count { it.sculpt?.kind == SculptKind.SCULPT },
)

/**
 * The flat screen's header line, over [objectsCounts]:
 * "128 objects · 3 avatars · 5 with particles · 12 meshes
 * · 4 sculpts" — with " - " for the flat screen's " · ",
 * which the panel font cannot draw (anything outside
 * A–Z / 0–9 / the 32 punctuation glyphs maps to a space).
 */
fun objectsHeaderLine(counts: ObjectsCounts): String =
    "${counts.objects} objects - ${counts.avatars} avatars - " +
        "${counts.withParticles} with particles - ${counts.meshes} meshes - ${counts.sculpts} sculpts"

/**
 * The listed objects: every non-avatar object in the
 * snapshot (avatars are residents, and the radar lists
 * those), nearest first — a null distance (no self
 * position yet) sorts last, never first, and a tie breaks
 * by local id so the order is stable frame to frame —
 * capped at [OBJECTS_MAX_ROWS], the flat screen's 300.
 * A child prim lists under its own world position (the
 * snapshot already composed it), not its parent's.
 * [derendered] is this session's hidden full ids (M6 step
 * 150): a listed row carries `hidden`, so it reads
 * "(HIDDEN)" — hiding never removes a row from the list,
 * the list is the way back.
 */
fun objectRows(
    objects: List<SimObject>,
    selfPosition: FloatArray?,
    derendered: Set<UUID> = emptySet(),
): List<ObjectRow> {
    val rows = ArrayList<ObjectRow>(min(objects.size, OBJECTS_MAX_ROWS))
    for (obj in objects) {
        if (obj.isAvatar) continue
        val distance = objectDistanceM(obj.position, selfPosition)
        rows += ObjectRow(
            localId = obj.localId,
            fullId = obj.fullId,
            kind = objectKindLabel(obj),
            hoverText = obj.text?.takeIf { it.isNotBlank() },
            distanceM = distance,
            hidden = obj.fullId != null && obj.fullId in derendered,
        )
    }
    rows.sortWith(
        compareBy<ObjectRow> { it.distanceM ?: Float.MAX_VALUE }.thenBy { it.localId },
    )
    return if (rows.size > OBJECTS_MAX_ROWS) rows.subList(0, OBJECTS_MAX_ROWS) else rows
}

/** How many pages [rowCount] rows fill at [OBJECTS_LIST_ROWS] a page — one, never zero. */
fun objectsPageCount(rowCount: Int): Int = maxOf(1, (rowCount + OBJECTS_LIST_ROWS - 1) / OBJECTS_LIST_ROWS)

/** The page's slice of [rows] — a page past either end clamps, never reads past the list. */
fun objectsPageRows(rows: List<ObjectRow>, page: Int): List<ObjectRow> {
    val count = objectsPageCount(rows.size)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * OBJECTS_LIST_ROWS
    val to = min(rows.size, from + OBJECTS_LIST_ROWS)
    return if (from >= to) emptyList() else rows.subList(from, to)
}

/** One page back — a no-op on the first page. */
fun objectsPageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/** One page forward — a no-op on the last page. */
fun objectsPageDown(page: Int, rowCount: Int): Int =
    (page + 1).coerceAtMost(objectsPageCount(rowCount) - 1)

/**
 * One row's line: "Mesh #1234 \"hover text\" - 12 m" — the
 * flat screen's headline ("Mesh #1234 \"hover\"") plus its
 * supporting distance, on one line (the panels' nine-row
 * pitch leaves no second line). No hover text reads without
 * the quotes; no distance yet reads without the distance —
 * a missing fact reads as absent, never as a guessed
 * "0 m". A hidden row (M6 step 150) reads " (HIDDEN)" at
 * the end, so the wearer sees at a glance what is hidden.
 * The size the flat screen's supporting line also carries
 * is not here: the one-line row has no room for it, and the
 * inspector (the row's tap target) does not show it either
 * — a size line is a later chunk if the wearer asks for it.
 */
fun objectRowText(row: ObjectRow): String {
    val sb = StringBuilder()
    sb.append(row.kind).append(" #").append(row.localId)
    row.hoverText?.let { sb.append(" \"").append(it).append("\"") }
    distanceMetresText(row.distanceM)?.let { sb.append(" - ").append(it) }
    if (row.hidden) sb.append(" (HIDDEN)")
    return sb.toString()
}

/** The longest objects-filter query the keyboard takes (step 221 — docs/M6-OBJECTS-FILTER.md): the longest entry name, the group-members filter's cap. */
const val OBJECTS_FILTER_MAX_LENGTH: Int = 63

/**
 * The objects narrowed to [query] (step 221): the
 * list already pages nine rows a page (step 141)
 * but had no filter, so finding one object in a
 * 300-row list meant paging through all of it (the
 * Area Search, step 143, is the name / owner /
 * description search over the properties store —
 * this is the quick narrow over what the row
 * already shows). A blank query is the identity —
 * the whole list, nearest-first order untouched.
 * Otherwise the query is trimmed and matched
 * case-insensitively as a substring of the kind
 * ([ObjectRow.kind] — "Mesh", "Sculpt", "Prim",
 * "Object (pcode N)") OR the hover text
 * ([ObjectRow.hoverText]) OR the distance the row
 * shows ("12 m") OR the "(HIDDEN)" mark a
 * derendered row carries (step 150). Each haystack
 * is checked alone, never concatenated, so a query
 * cannot match across a boundary. The kind words
 * are safe: no one of "Mesh" / "Sculpt" / "Prim" /
 * "Object" is a substring of another, so "prim"
 * never matches a mesh. The local id the row shows
 * and the full id behind it are ids, never
 * haystacks; the object's name, owner and
 * description are not row text (they live in the
 * inspector / Area Search), so none is a haystack
 * either. Order preserved. Purely local: no wire,
 * no re-fetch, and an object rezzing under a
 * standing query is narrowed the same way.
 */
fun objectsFilter(
    rows: List<ObjectRow>,
    query: String,
): List<ObjectRow> {
    val needle = query.trim()
    if (needle.isEmpty()) return rows
    return rows.filter { row ->
        row.kind.contains(needle, ignoreCase = true) ||
            (row.hoverText?.contains(needle, ignoreCase = true) ?: false) ||
            (distanceMetresText(row.distanceM)?.contains(needle, ignoreCase = true) ?: false) ||
            (row.hidden && "(HIDDEN)".contains(needle, ignoreCase = true))
    }
}

/** What a tap on the FILTER button means (step 221). */
sealed interface ObjectsFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : ObjectsFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : ObjectsFilterTap
}

/**
 * One FILTER tap, gated (step 221): with no query
 * standing the keyboard opens (draft blank); with
 * one standing the tap clears it and the whole
 * list returns — the arms' toggle, so clearing
 * never means backspacing a query away. DONE on
 * the keyboard with a blank draft clears the same
 * way ([objectsFilterApply]).
 */
fun objectsFilterTap(query: String): ObjectsFilterTap =
    if (query.isBlank()) ObjectsFilterTap.OpenKeyboard
    else ObjectsFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 221): the
 * draft trimmed, capped at
 * [OBJECTS_FILTER_MAX_LENGTH] — a blank draft
 * applies blank, which is the clear.
 */
fun objectsFilterApply(draft: String): String =
    draft.trim().take(OBJECTS_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 221)
 * — the query and the match count against the whole
 * listed list; a blank query (the clear) reads empty.
 */
fun objectsFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"
