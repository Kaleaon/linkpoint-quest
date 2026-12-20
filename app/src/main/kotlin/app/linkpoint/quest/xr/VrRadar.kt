package app.linkpoint.quest.xr

import app.linkpoint.core.scene.Vec3
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * M6 parity, step 27 — the radar panel (docs/M6-RADAR.md).
 *
 * Pure Kotlin, no Android imports: the flat viewer's radar
 * (Linkpoint-Android `RadarScreen` — a north-up plot of the
 * nearby avatars in this region, the wearer as a white dot,
 * and a tap-to-IM list under it) rebuilt for the VR panel.
 * The flat radar plots the whole 256 m region from the
 * session's coarse nearby list; the Quest radar plots what
 * the snapshot knows — the residents in [ResidentPresence],
 * inside [RADAR_RANGE_M] of the head — in NEARBY mode, and
 * the coarse feed's whole region in REGION mode (M6 step 28,
 * docs/M6-COARSE-NEARBY.md — the RANGE button flips between
 * them), because the snapshot is only the nearby list and the
 * coarse feed is the region list. The plot is north-up
 * (region +Y up, +X east right), the wearer at the centre in
 * NEARBY mode and at their absolute spot in REGION mode, the
 * range rings at half and full range in NEARBY mode only.
 *
 * The view: the X button (left primary — X / Y / menu are
 * unbound by locomotion, Y is the chat toggle, M6 step 2)
 * toggles it open and closed, on the same quad panel as the
 * chat view — the chat view is full, so the radar is a
 * sibling view, not a button on it. Tapping a list row opens
 * that resident's IM thread (the log gains an empty thread
 * when they have never messaged — [VrImLog.ensureThread] —
 * so the composer works at once, the flat radar's tap-to-IM
 * with the same target); the row's OFFER button offers that
 * resident a teleport to where we are (M6 step 112,
 * docs/M6-RADAR-OFFER.md — the flat viewer's
 * RadarTeleportDialog offer, from the radar row instead of
 * the profile) and the row's REQUEST button asks to be
 * teleported to where they are (M6 step 123,
 * docs/M6-TELEPORT-REQUEST.md — the flat viewer's
 * TeleportRequestPrompt, from the radar row instead of the
 * profile). The plot itself is read, not pressed: dots
 * are small targets, rows are the tap surface.
 *
 * M6 step 232 (docs/M6-RADAR-PAGING.md): the list pages
 * nine at a time over EVERY resident the plot carries
 * ([RadarPlot.residents], nearest first, uncapped) in
 * both modes — the plot's dots stay capped at
 * [RADAR_MAX_DOTS], so a crowd past the dot cap is
 * reachable in the list (tap-to-IM / OFFER / REQUEST)
 * without flooding the plot. PREV / NEXT flank BACK;
 * the title carries the page when there is more than
 * one.
 *
 * M6 step 233 (docs/M6-RADAR-FILTER.md): FILTER narrows
 * the list by its displayed row ("NAME - 12 M") — the
 * RANGE band splits into FILTER / RANGE halves, the
 * query stands across a RANGE flip (the same residents
 * at another radius; the page resets as it always has)
 * and across the OBJECTS / SOUND sub-views, and clears
 * wherever the view closes. The plot's dots stay
 * UNFILTERED — spatial awareness is the plot's job, the
 * list is the tap surface the filter narrows; the
 * header still counts everyone in range and the title
 * counts carry the filter.
 *
 * Distances are horizontal: the plot is top-down, so a
 * resident on a sky platform above reads by their ground
 * distance, not their 3D distance — the row's metres are the
 * same number the dot's place uses, never two numbers for
 * one resident. An unresolved name plots dim and reads
 * "Resident" in the list, never a UUID fragment.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The radar's range: the presence range, the data we actually have (docs/M5-SOCIAL.md). */
const val RADAR_RANGE_M: Float = NAMEPLATE_RANGE_M

/** At most this many dots draw on the plot (the plate cap — a crowd never floods the plot). */
const val RADAR_MAX_DOTS: Int = NAMEPLATE_MAX_COUNT

/** How many list rows the panel shows — the nearest residents, like the other panels' nine. */
const val RADAR_LIST_ROWS: Int = 9

/** One plotted resident: their offset east / north of the head, in metres, and their name if resolved. */
data class RadarDot(
    val agentId: UUID,
    /** Metres east of the head (region +X — right on the north-up plot). */
    val dxM: Float,
    /** Metres north of the head (region +Y — up on the north-up plot). */
    val dyM: Float,
    /** Horizontal distance from the head — the same number the list row shows. */
    val distanceM: Float,
    /** Null until the GetDisplayNames lookup resolves it — the dot draws dim meanwhile. */
    val displayName: String?,
    /** True only when [displayName] came from the grid. */
    val nameResolved: Boolean,
) {
    // The resident name never rides a toString (M6
    // step 512).
    override fun toString(): String =
        "RadarDot(agentId=$agentId, dxM=$dxM, dyM=$dyM, " +
            "distanceM=$distanceM, displayName=<redacted>, " +
            "nameResolved=$nameResolved)"
}

/** The radar plot for one frame: the dots to draw, and how many residents are in range in total. */
data class RadarPlot(
    val dots: List<RadarDot>,
    /** Everyone in range, whether or not they drew (the header's count). */
    val totalInRange: Int,
    /**
     * The range the dots were plotted in (M6 step 28 —
     * docs/M6-COARSE-NEARBY.md): NEARBY dots are offsets
     * from the head and the renderer scales them by
     * [RADAR_RANGE_M] around the centre; REGION dots are
     * offsets from our coarse slot and the renderer places
     * them at absolute region coords on the 256 m square.
     */
    val mode: RadarRangeMode = RadarRangeMode.NEARBY,
    /**
     * Our slot's region X / Y in metres — only meaningful
     * in REGION mode, where the renderer adds it back to
     * each dot's offset to reach absolute coords, and
     * places the wearer's dot at it.
     */
    val youXM: Int = 0,
    val youYM: Int = 0,
    /**
     * Every resident the plot carries, nearest first,
     * uncapped (M6 step 232) — the list pages over this,
     * while [dots] stays capped at [RADAR_MAX_DOTS] so a
     * crowd never floods the plot. Defaults to [dots]
     * for a plot built without the wider list.
     */
    val residents: List<RadarDot> = dots,
) {
    // The resident names in the dots never ride a
    // toString (M6 step 512).
    override fun toString(): String =
        "RadarPlot(dots=<redacted:${dots.size}>, " +
            "totalInRange=$totalInRange, mode=$mode, " +
            "youXM=$youXM, youYM=$youYM, " +
            "residents=<redacted:${residents.size}>)"

    companion object {
        val EMPTY = RadarPlot(emptyList(), 0)
    }
}

/** Whether the next OFFER tap on a radar row latches the lure arm or sends the offer. */
enum class RadarOfferAction {
    /** Latch the arm for this row (and open the keyboard for the message). */
    LATCH,

    /** Send the standing offer to this row's resident. */
    SEND,
}

/**
 * The radar offer's next step (M6 step 112): latch when no
 * arm stands, when the standing arm belongs to the profile,
 * or when it belongs to another resident; send only when
 * the arm stands for this very resident from this view. The
 * profile arm reads the same rule the other way — a
 * radar-latched arm re-latches there — so a message typed
 * for one resident never rides to another on a first tap.
 */
fun radarOfferAction(
    armed: Boolean,
    fromRadar: Boolean,
    target: UUID?,
    rowId: UUID,
): RadarOfferAction =
    if (!armed || !fromRadar || target != rowId) RadarOfferAction.LATCH else RadarOfferAction.SEND

/** Whether the next REQUEST tap on a radar row latches the request arm or sends the request. */
enum class RadarRequestAction {
    /** Latch the arm for this row (and open the keyboard for the message). */
    LATCH,

    /** Send the standing request to this row's resident. */
    SEND,
}

/**
 * The radar request's next step (M6 step 123): latch when no
 * arm stands or when it belongs to another resident; send
 * only when the arm stands for this very resident. The offer
 * rule's shape (minus the profile arm — the profile has no
 * request arm, its composer row is already full, so this arm
 * is radar-only), so a message typed for one resident never
 * rides to another on a first tap.
 */
fun radarRequestAction(
    armed: Boolean,
    target: UUID?,
    rowId: UUID,
): RadarRequestAction =
    if (!armed || target != rowId) RadarRequestAction.LATCH else RadarRequestAction.SEND

/** One list row: the resident's name as the list shows it, and their horizontal distance. */
data class RadarRow(
    val agentId: UUID,
    val name: String,
    val distanceM: Float,
    val nameResolved: Boolean,
) {
    // The resident name never rides a toString (M6
    // step 512).
    override fun toString(): String =
        "RadarRow(agentId=$agentId, name=<redacted>, " +
            "distanceM=$distanceM, " +
            "nameResolved=$nameResolved)"
}

/**
 * The plot for one presence snapshot: the residents in range
 * as dots, nearest first, at most [RADAR_MAX_DOTS] of them.
 * The plot is top-down, so the offsets are horizontal (x / y
 * only — a resident's height never moves their dot); a
 * non-finite offset or a resident past the range plots
 * nothing, never a dot at a garbage place. Never throws: a
 * malformed presence yields fewer dots, never a crash.
 */
fun radarPlotFor(presence: ResidentPresence, headPosition: Vec3): RadarPlot {
    val dots = ArrayList<RadarDot>()
    for (r in presence.residents) {
        val dx = r.position.x - headPosition.x
        val dy = r.position.y - headPosition.y
        if (!dx.isFinite() || !dy.isFinite()) continue
        val horizontal = sqrt(dx * dx + dy * dy)
        if (!horizontal.isFinite() || horizontal > RADAR_RANGE_M) continue
        dots += RadarDot(r.agentId, dx, dy, horizontal, r.displayName, r.nameResolved)
    }
    dots.sortBy { it.distanceM }
    return RadarPlot(dots.take(RADAR_MAX_DOTS), dots.size, residents = dots)
}

/** How many pages [rowCount] residents fill at [RADAR_LIST_ROWS] a page — one, never zero. */
fun radarPageCount(rowCount: Int): Int =
    max(1, (rowCount + RADAR_LIST_ROWS - 1) / RADAR_LIST_ROWS)

/** One page back — a no-op on the first page. */
fun radarPageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/** One page forward — a no-op on the last page. */
fun radarPageDown(page: Int, rowCount: Int): Int =
    (page + 1).coerceAtMost(radarPageCount(rowCount) - 1)

/**
 * The radar title (M6 step 232): "RADAR", with the page
 * when there is more than one — the other panels' idiom.
 * Filtered (step 233), the count is matches against the
 * residents the plot carries — "(3/40)", even at zero
 * matches — before the page, so a filtered list never
 * reads as everyone in range; the header still counts
 * everyone, unfiltered.
 */
fun radarTitle(
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    listedCount: Int = 0,
): String {
    val count = if (filterQuery.isNotBlank()) " ($matchedCount/$listedCount)" else ""
    val pagePart = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "RADAR$count$pagePart"
}

/** The longest radar-filter query the keyboard takes (step 233 — docs/M6-RADAR-FILTER.md): the transactions filter's cap. */
const val RADAR_FILTER_MAX_LENGTH: Int = 63

/**
 * One resident's row as the list displays it (step 233):
 * "NAME - 12 M" — the name or the "Resident" fallback,
 * whole to [NAMEPLATE_WHOLE_TEXT_CHARS] (step 333: the
 * old 15-char plate cap lost a display name's tail on
 * the row and in the filter's haystack alike; the row
 * renderer steps its type down, step 329, and 31 + the
 * distance fits its scale-1 floor), and the whole-metre
 * distance. The filter's haystack and the row's text
 * are this one string, so they can never disagree.
 */
fun radarRowText(dot: RadarDot): String =
    "${(dot.displayName ?: NAMEPLATE_FALLBACK_TEXT).take(NAMEPLATE_WHOLE_TEXT_CHARS)}" +
        " - ${dot.distanceM.toInt()} M"

/**
 * The residents narrowed to [query] (step 233): a blank
 * query is the identity — everyone, nearest-first order
 * untouched. Otherwise the query is trimmed and matched
 * case-insensitively as a substring of exactly what the
 * row displays ([radarRowText] — the name and the
 * distance), so a name narrows and "12 m" narrows too.
 * The agent id is never a haystack — an unresolved
 * resident reads "Resident", never a UUID fragment.
 * Order preserved. The plot's dots are NOT filtered —
 * spatial awareness stays whole. Purely local: no wire,
 * no re-read of the grid.
 */
fun radarFilter(residents: List<RadarDot>, query: String): List<RadarDot> {
    val needle = query.trim()
    if (needle.isEmpty()) return residents
    return residents.filter { dot -> radarRowText(dot).contains(needle, ignoreCase = true) }
}

/** What a tap on the FILTER button means (step 233). */
sealed interface RadarFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : RadarFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : RadarFilterTap
}

/**
 * One FILTER tap, gated (step 233): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole list
 * returns. DONE on the keyboard with a blank draft
 * clears the same way ([radarFilterApply]).
 */
fun radarFilterTap(query: String): RadarFilterTap =
    if (query.isBlank()) RadarFilterTap.OpenKeyboard
    else RadarFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 233): the
 * draft trimmed, capped at [RADAR_FILTER_MAX_LENGTH] —
 * a blank draft applies blank, which is the clear.
 */
fun radarFilterApply(draft: String): String =
    draft.trim().take(RADAR_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 233) —
 * the query and the match count against the residents
 * the plot carries; a blank query (the clear) reads
 * empty.
 */
fun radarFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * One page of the list rows for a plot (M6 step 232):
 * [RADAR_LIST_ROWS] of [RadarPlot.residents] — every
 * resident the plot carries, not only the capped dots —
 * nearest first, name or the "Resident" fallback. A page
 * past either end clamps, never reads past the list, so
 * residents coming and going under a standing page can
 * never strand the wearer past the end. Filtered (step
 * 233), the page slices the [radarFilter] matches — the
 * rows a tap lands on are the matches the panel drew.
 */
fun radarRowsFor(plot: RadarPlot, page: Int = 0, filterQuery: String = ""): List<RadarRow> {
    val residents = radarFilter(plot.residents, filterQuery)
    val clamped = page.coerceIn(0, radarPageCount(residents.size) - 1)
    val from = clamped * RADAR_LIST_ROWS
    val to = min(residents.size, from + RADAR_LIST_ROWS)
    val slice = if (from >= to) emptyList() else residents.subList(from, to)
    return slice.map { dot ->
        RadarRow(
            dot.agentId,
            (dot.displayName ?: NAMEPLATE_FALLBACK_TEXT).take(NAMEPLATE_WHOLE_TEXT_CHARS),
            dot.distanceM,
            dot.nameResolved,
        )
    }
}

/**
 * The radar-panel toggle: the X button (left primary,
 * [TOUCH_BUTTON_PRIMARY]) press edge. One instance per VR
 * session (owned by the capture sampler); [step] is called
 * once per sampled frame with the frame's touch state and
 * returns true on the frame X goes down — a held X never
 * re-fires, and Y / A / B / menu never fire it (Y is the chat
 * toggle, A jumps, B toggles flying, menu is the OS's
 * universal menu on Quest). Never throws for a bad touch
 * state — the button mask is just bits.
 */
class RadarPanelToggle {
    /** X presses seen so far — the frame loop mirrors this count and fires once per new press. */
    var presses: Int = 0
        private set

    private var previousLeftButtons: Int = 0

    /** Forget the button state — the harness / re-enter path. */
    fun reset() {
        presses = 0
        previousLeftButtons = 0
    }

    /** One frame's touch state: true on the frame X goes down, false otherwise (held or up). */
    fun step(touch: TouchState): Boolean {
        val pressed = (touch.left.buttons and TOUCH_BUTTON_PRIMARY) != 0 &&
            (previousLeftButtons and TOUCH_BUTTON_PRIMARY) == 0
        previousLeftButtons = touch.left.buttons
        if (pressed) presses++
        return pressed
    }
}

/** One hit on the radar view — PREV / BACK / NEXT, RANGE, OBJECTS, SOUND, one list row (tap-to-IM), or one row's OFFER / REQUEST button. The plot itself is read, not pressed. */
sealed interface RadarPanelHit {
    /** BACK — closes the radar view (the panel hides with it, like the chat view's DONE). */
    data object Back : RadarPanelHit

    /** PREV — one list page back (M6 step 232); a no-op on the first page, drawn dimmed there. */
    data object Prev : RadarPanelHit

    /** NEXT — one list page forward (M6 step 232); a no-op on the last page, drawn dimmed there. */
    data object Next : RadarPanelHit

    /**
     * RANGE — flips the plot between NEARBY (the snapshot's
     * 32 m) and REGION (the coarse feed's whole 256 m),
     * M6 step 28.
     */
    data object Range : RadarPanelHit

    /**
     * FILTER — narrows the list by its displayed row
     * (M6 step 233, docs/M6-RADAR-FILTER.md): the first
     * tap opens the keyboard for a query, a second tap
     * while one stands clears it. The plot's dots stay
     * unfiltered.
     */
    data object Filter : RadarPanelHit

    /**
     * OBJECTS — opens the objects list (M6 step 141,
     * docs/M6-OBJECTS.md): the flat viewer's Objects
     * screen over the live snapshot, a sub-view of the
     * radar view — BACK on that list returns here.
     */
    data object Objects : RadarPanelHit

    /**
     * SOUND — opens the sound-settings view (M6 step 184,
     * docs/M6-AUDIO-IN-WORLD.md): the step-183 sound view,
     * in-world — the same VrAudioSettingsPanel the login
     * form's SOUND button opens, on the same panel, with
     * the same rows. DONE returns here. The chat view is
     * full, so the button lives in this view's title row —
     * the teleport PLACES / objects SEARCH geometry — the
     * radar is the "what is around me" view and the
     * family's overflow host for in-world views (the
     * objects list's precedent, step 141).
     */
    data object Sound : RadarPanelHit

    /** One list row — opens that resident's IM thread. */
    data class Row(val index: Int) : RadarPanelHit

    /**
     * One list row's OFFER button — offers that resident a
     * teleport to where we are (M6 step 112,
     * docs/M6-RADAR-OFFER.md): the first tap latches the
     * lure arm and opens the VR keyboard for the message,
     * the second tap sends it, the profile arm's shape.
     */
    data class Offer(val index: Int) : RadarPanelHit

    /**
     * One list row's REQUEST button — asks to be teleported
     * to where that resident is (M6 step 123,
     * docs/M6-TELEPORT-REQUEST.md): the first tap latches
     * the request arm and opens the VR keyboard for the
     * message, the second tap sends it, the offer arm's
     * shape — the request arm is radar-only, the profile's
     * composer row is already full.
     */
    data class Request(val index: Int) : RadarPanelHit
}

/**
 * The radar view's layout in panel fractions — the one
 * definition the rasterizer draws and [itemAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (the plot a 400 px
 * square at x 48..448, y 60..460; the list at x 488..976 with
 * a header row then nine 28 px rows; BACK under the list, in
 * the chat view's DONE row), so the layout survives any panel size.
 */
object RadarPanelLayout {
    /** The plot: a square, left — the fractions are its 1024×512 pixel rect (48, 60, 400, 400). */
    val plotArea = PanelRect(0.0469f, 0.1172f, 0.3906f, 0.7812f)

    /** The list: right — the header at its top, the rows under it. */
    val listArea = PanelRect(0.4766f, 0.1172f, 0.4766f, 0.4922f)

    /** One list row's height in panel fractions (28 px at 512 tall, the other panels' pitch). */
    const val rowPitch: Float = 0.0547f

    /** BACK — under the list, clear of the plot (the chat view's DONE slot would cover the plot's corner). */
    val backButton = PanelRect(0.6094f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * PREV / NEXT — flanking BACK in its row (M6 step
     * 232): the free slots left and right of BACK under
     * the list, an 8 px gap each side, BACK's height.
     * PREV starts at the list's left edge and NEXT ends
     * at its right edge, so the footer spans the list
     * exactly and neither button touches the plot (which
     * ends at x 0.4375) or RANGE above / OBJECTS below.
     */
    val prevButton = PanelRect(0.4766f, 0.7656f, 0.1250f, 0.0859f)
    val nextButton = PanelRect(0.8516f, 0.7656f, 0.1016f, 0.0859f)

    /**
     * FILTER / RANGE — under the list, between the rows
     * and BACK (M6 step 28, split step 233): the band
     * halves with an 8 px gap, FILTER left, RANGE right,
     * spanning the list's width exactly. "RANGE: REGION"
     * at value type needs 234 of the half's 240 px, so
     * the label stays whole. Both sit below the ninth
     * row's end (0.6642) and above BACK (0.7656), clear
     * of both.
     */
    val filterButton = PanelRect(0.4766f, 0.6642f, 0.2344f, 0.0859f)
    val rangeButton = PanelRect(0.7188f, 0.6642f, 0.2344f, 0.0859f)

    /**
     * OBJECTS — under the list, below BACK (M6 step 141):
     * the objects-list switch, full list width. It sits
     * below BACK's end (0.8516) and above the status line
     * (0.935), clear of both — and clear of the plot, which
     * ends at x 0.4375 while this button starts at 0.4766.
     * The chat view is full and the radar is the "what is
     * around me" view, so the objects list opens from here,
     * not from a face button (all four are bound: A jumps,
     * B flies, X is this view, Y is the chat view).
     */
    val objectsButton = PanelRect(0.4766f, 0.8594f, 0.4766f, 0.0625f)

    /**
     * SOUND — top-left in the title row (M6 step 184): the
     * teleport PLACES button's geometry (192×32 px at
     * 1024×512), mirrored — the centred title ("RADAR",
     * 120 px at the default panel) ends well right of it,
     * so the two never cover each other. The label
     * ("SOUND", 5 characters) fits at line type with room,
     * where it would not at value type.
     */
    val soundButton = PanelRect(0.0469f, 0.0312f, 0.1875f, 0.0625f)

    /** One list row's rect: the list's width, the header's row below the header, then down. */
    fun rowRect(index: Int): PanelRect =
        PanelRect(listArea.x, listArea.y + (index + 1) * rowPitch, listArea.w, rowPitch)

    /**
     * One list row's OFFER button (M6 step 112): left of the
     * REQUEST button, with an 8 px gap between them — 100 px
     * at 1024 wide, the full row height, so the button is a
     * thumb target and the name never paints under it. The
     * label is "OFFER" at the BACK button's scale, which
     * needs 90 px of the 100. (Step 123 shrank it from 144
     * px to make room for REQUEST — see below.)
     */
    const val offerButtonWidth: Float = 0.0977f

    /** One row's OFFER button rect: left of the REQUEST button, with the 8 px gap. */
    fun offerButton(index: Int): PanelRect =
        PanelRect(
            listArea.x + listArea.w - requestButtonWidth - radarButtonGap - offerButtonWidth,
            listArea.y + (index + 1) * rowPitch,
            offerButtonWidth,
            rowPitch,
        )

    /** The gap between a row's OFFER and REQUEST buttons — 8 px at 1024 wide. */
    const val radarButtonGap: Float = 0.0078f

    /**
     * One list row's REQUEST button (M6 step 123): the row's
     * right end — 130 px at 1024 wide, the full row height,
     * so the button is a thumb target and the name never
     * paints under it. The label is "REQUEST" at the BACK
     * button's scale, which needs 126 px of the 130.
     */
    const val requestButtonWidth: Float = 0.1270f

    /** One row's REQUEST button rect: the row's right end. */
    fun requestButton(index: Int): PanelRect =
        PanelRect(
            listArea.x + listArea.w - requestButtonWidth,
            listArea.y + (index + 1) * rowPitch,
            requestButtonWidth,
            rowPitch,
        )

    fun rect(hit: RadarPanelHit): PanelRect = when (hit) {
        RadarPanelHit.Back -> backButton
        RadarPanelHit.Prev -> prevButton
        RadarPanelHit.Next -> nextButton
        RadarPanelHit.Range -> rangeButton
        RadarPanelHit.Filter -> filterButton
        RadarPanelHit.Objects -> objectsButton
        RadarPanelHit.Sound -> soundButton
        is RadarPanelHit.Row -> rowRect(hit.index)
        is RadarPanelHit.Offer -> offerButton(hit.index)
        is RadarPanelHit.Request -> requestButton(hit.index)
    }

    /**
     * The hit at a click's UV, or null when the click lands on
     * no item (title, plot, gaps, status line). A row past the
     * last listed resident is no hit — the click lands on empty
     * list space, never on a resident who is not there. A
     * non-finite UV is no item, never a crash. The REQUEST
     * button is checked before OFFER, and OFFER before its
     * row (both sit inside the row's rect), so a tap on a
     * button asks or offers a teleport and never opens the
     * thread by mistake.
     */
    fun itemAt(u: Float, v: Float, rowCount: Int): RadarPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return RadarPanelHit.Back
        if (prevButton.contains(u, v)) return RadarPanelHit.Prev
        if (nextButton.contains(u, v)) return RadarPanelHit.Next
        if (rangeButton.contains(u, v)) return RadarPanelHit.Range
        if (filterButton.contains(u, v)) return RadarPanelHit.Filter
        if (objectsButton.contains(u, v)) return RadarPanelHit.Objects
        if (soundButton.contains(u, v)) return RadarPanelHit.Sound
        for (i in 0 until min(rowCount, RADAR_LIST_ROWS)) {
            if (requestButton(i).contains(u, v)) return RadarPanelHit.Request(i)
            if (offerButton(i).contains(u, v)) return RadarPanelHit.Offer(i)
            if (rowRect(i).contains(u, v)) return RadarPanelHit.Row(i)
        }
        return null
    }
}

/**
 * One snapshot of the radar view, as the panel draws it.
 * [plot] is this frame's plot (empty with no presence yet);
 * [rows] its list rows; [headKnown] false when the avatar has
 * no region position yet (before the first region connect) —
 * the plot still draws its rings, with "NOT CONNECTED" on the
 * status line. [hover] is the loop thread's live hover.
 * [status] is the one-line confirmation / refusal shown at
 * the bottom.
 */
data class RadarPanelState(
    val plot: RadarPlot = RadarPlot.EMPTY,
    val rows: List<RadarRow> = emptyList(),
    val headKnown: Boolean = false,
    /**
     * The range the plot is drawn in (M6 step 28): NEARBY
     * is the snapshot's 32 m around the head, REGION the
     * coarse feed's whole 256 m region. Part of the state
     * so the pixels cache re-renders on a mode flip.
     */
    val mode: RadarRangeMode = RadarRangeMode.NEARBY,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /**
     * The resident whose lure arm is latched from this view
     * (M6 step 112) — their row's OFFER button draws lit
     * while the arm stands, so the wearer sees whom the
     * standing message goes to. Null while no radar offer
     * is armed (including an arm latched from the profile —
     * the profile view is closed while the radar is open,
     * and its arm never lights a radar row).
     */
    val offerArmedFor: UUID? = null,
    /**
     * The resident whose request arm is latched from this
     * view (M6 step 123) — their row's REQUEST button draws
     * lit while the arm stands, so the wearer sees whom the
     * standing message goes to. Null while no radar request
     * is armed. The request arm is radar-only — the profile
     * has no request arm — so no profile case reads here.
     */
    val requestArmedFor: UUID? = null,
    /**
     * Whether the world's sound is on (M6 step 184): the
     * SOUND button draws dimmed while it is off — the
     * BALANCE idiom — so the wearer sees at a glance that
     * the world is muted without opening the view. Part of
     * the state so the pixels cache re-renders on a toggle.
     */
    val soundOn: Boolean = true,
    /**
     * The list page standing (M6 step 232) + how many
     * pages the residents fill — the title's page and
     * the PREV / NEXT dim ends read from these. Part of
     * the state so the pixels cache re-renders on a flip.
     */
    val page: Int = 0,
    val pageCount: Int = 1,
    /**
     * The filter query standing (M6 step 233) + the
     * match count against the residents the plot
     * carries — FILTER draws lit while a query stands,
     * the title counts read from these, and an empty
     * match reads NO MATCHES, never the plot's NO
     * RESIDENTS line. Part of the state so the pixels
     * cache re-renders on an apply / clear.
     */
    val filterQuery: String = "",
    val matchedCount: Int = 0,
    val listedCount: Int = 0,
) {
    // The residents, status and typed filter query
    // never ride a toString (M6 step 512).
    override fun toString(): String =
        "RadarPanelState(plot=<redacted>, " +
            "rows=<redacted:${rows.size}>, " +
            "headKnown=$headKnown, mode=$mode, hover=$hover, " +
            "status=<redacted>, statusError=$statusError, " +
            "offerArmedFor=$offerArmedFor, " +
            "requestArmedFor=$requestArmedFor, " +
            "soundOn=$soundOn, page=$page, " +
            "pageCount=$pageCount, filterQuery=<redacted>, " +
            "matchedCount=$matchedCount, " +
            "listedCount=$listedCount)"
}

/** The unresolved dot's colour — dim slate, against the resolved dot's teal. */
internal val RADAR_DOT_UNRESOLVED = Rgb(100, 116, 139)

/**
 * Renders the radar view into RGBA8 pixels, top row first —
 * the same convention as the form, the keyboard and the chat
 * view, so the upload swizzles R↔B for a BGRA runtime exactly
 * like the copy does. [width] / [height] must be positive (a
 * programming error throws); any size works — the layout is
 * fractional, the font scales with the height. A name longer
 * than the list area clips to its prefix; a distance is whole
 * metres, never a fraction the wearer cannot read at a glance.
 *
 * The plot: the border, the half- and full-range rings, "N"
 * at the top, the wearer's white dot at the centre, each
 * resident a teal dot (dim while their name is unresolved) —
 * north-up, so east is right and north is up. An empty plot
 * reads "NO RESIDENTS NEARBY" across its centre, never a
 * blank square. The list: "N NEARBY" as its header, then one
 * row per resident — "NAME - 12 M", resolved rows bright,
 * unresolved rows dim — with BACK under it.
 */
fun renderRadarPanelPixels(
    state: RadarPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred. The title fits whole (step
    // 337): the match counts and page on its tail
    // are unbounded, so a large enough resident
    // list ran the bare title off both panel edges
    // at fixed title type. It steps down via
    // panelTitleScale, clipping only at the
    // scale-1 floor; a short title draws exactly
    // as before.
    val radarTitleText = radarTitle(
        state.page, state.pageCount, state.filterQuery,
        state.matchedCount, state.listedCount,
    )
    val fittedRadarTitleScale =
        panelTitleScale(radarTitleText, width, height)
    drawTextCentred(
        pixels, width, height,
        radarTitleText.take(
            panelTitleMaxChars(width, fittedRadarTitleScale),
        ),
        fittedRadarTitleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // SOUND — top-left in the title row (M6 step 184):
    // opens the sound-settings view. Dimmed while sound
    // is off (the BALANCE idiom), so the wearer sees at a
    // glance that the world is muted without opening it.
    val (sx, sy, sw, sh) = intArrayOf(
        (RadarPanelLayout.soundButton.x * width).toInt(),
        (RadarPanelLayout.soundButton.y * height).toInt(),
        (RadarPanelLayout.soundButton.w * width).toInt(),
        (RadarPanelLayout.soundButton.h * height).toInt(),
    )
    val soundHovered = state.hover?.let { RadarPanelLayout.soundButton.contains(it.u, it.v) } ?: false
    val soundFill = when {
        !state.soundOn -> BUTTON_FILL_BUSY
        soundHovered -> BUTTON_FILL_HOVER
        else -> BUTTON_FILL
    }
    fillRect(pixels, width, height, sx, sy, sw, sh, soundFill)
    if (soundHovered) {
        drawRectOutline(pixels, width, height, sx, sy, sw, sh, pxScale(2, height), HOVER_OUTLINE)
    }
    val soundY = sy + (sh - 7 * lineScale) / 2
    drawTextCentred(pixels, width, height, "SOUND", lineScale, sx + sw / 2, soundY, BUTTON_TEXT)

    // The plot: border, rings, "N", dots, the wearer.
    val (px, py, pw, ph) = intArrayOf(
        (RadarPanelLayout.plotArea.x * width).toInt(),
        (RadarPanelLayout.plotArea.y * height).toInt(),
        (RadarPanelLayout.plotArea.w * width).toInt(),
        (RadarPanelLayout.plotArea.h * height).toInt(),
    )
    val side = min(pw, ph)
    val cx = px + pw / 2
    val cy = py + ph / 2
    val halfSide = side / 2
    drawRectOutline(pixels, width, height, px, py, pw, ph, pxScale(1, height), BOX_BORDER)
    // The range rings are a NEARBY-mode thing: the plot is
    // centred on the head and the rings are half / full range.
    // In REGION mode the plot IS the region square — the flat
    // radar's plot has no rings, and a ring would claim a
    // range the square does not have.
    if (state.mode == RadarRangeMode.NEARBY) {
        drawCircleOutline(pixels, width, height, cx, cy, halfSide / 2, BOX_BORDER)
        drawCircleOutline(pixels, width, height, cx, cy, halfSide - 1, BOX_BORDER)
    }
    drawTextCentred(
        pixels, width, height, "N", lineScale,
        cx, py + pxScale(6, height), LABEL_TEXT,
    )
    val dotRadius = pxScale(3, height)
    for (dot in state.plot.dots) {
        // North-up: east right, north up. In NEARBY mode a dot
        // at the range lands on the full ring, never outside
        // the plot — the model drops anything past the range,
        // and the clamp keeps the dot's edge inside the
        // border. In REGION mode the dot's offset is from our
        // coarse slot, so the renderer adds the slot back and
        // places it at absolute region coords on the square —
        // the flat radar's mapping, x / 256 across, y / 256
        // down from the top — and the clamp keeps the edge
        // inside the border the same way.
        val dotX = when (state.mode) {
            RadarRangeMode.NEARBY -> (cx + (dot.dxM / RADAR_RANGE_M * halfSide).toInt())
                .coerceIn(cx - halfSide + dotRadius + 1, cx + halfSide - dotRadius - 1)
            RadarRangeMode.REGION -> (px + ((state.plot.youXM + dot.dxM) / REGION_SIZE_M * pw).toInt())
                .coerceIn(px + dotRadius + 1, px + pw - dotRadius - 1)
        }
        val dotY = when (state.mode) {
            RadarRangeMode.NEARBY -> (cy - (dot.dyM / RADAR_RANGE_M * halfSide).toInt())
                .coerceIn(cy - halfSide + dotRadius + 1, cy + halfSide - dotRadius - 1)
            RadarRangeMode.REGION -> (py + ((1f - (state.plot.youYM + dot.dyM) / REGION_SIZE_M) * ph).toInt())
                .coerceIn(py + dotRadius + 1, py + ph - dotRadius - 1)
        }
        fillCircle(
            pixels, width, height, dotX, dotY, dotRadius,
            if (dot.nameResolved) BUTTON_FILL else RADAR_DOT_UNRESOLVED,
        )
    }
    // The wearer: a white dot, drawn last so it stays white
    // even when a resident stands on top of us. NEARBY puts
    // it at the centre (the plot is centred on the head);
    // REGION puts it at our coarse slot's absolute spot —
    // and only when the slot is known, never at a guessed
    // corner when the coarse feed has not arrived yet.
    if (state.mode == RadarRangeMode.REGION) {
        if (state.headKnown) {
            val wx = (px + (state.plot.youXM / REGION_SIZE_M * pw).toInt())
                .coerceIn(px + pxScale(4, height) + 1, px + pw - pxScale(4, height) - 1)
            val wy = (py + ((1f - state.plot.youYM / REGION_SIZE_M) * ph).toInt())
                .coerceIn(py + pxScale(4, height) + 1, py + ph - pxScale(4, height) - 1)
            fillCircle(pixels, width, height, wx, wy, pxScale(4, height), VALUE_TEXT)
        }
    } else {
        fillCircle(pixels, width, height, cx, cy, pxScale(4, height), VALUE_TEXT)
    }
    if (state.headKnown && state.plot.dots.isEmpty()) {
        // Below the centre, clear of the wearer dot — the hint
        // never paints over the wearer.
        drawTextCentred(
            pixels, width, height,
            if (state.mode == RadarRangeMode.REGION) "NO RESIDENTS IN REGION" else "NO RESIDENTS NEARBY",
            lineScale,
            cx, cy + halfSide / 4, LABEL_TEXT,
        )
    }

    // The list: "N NEARBY" as the header, then one row per
    // resident — "NAME - 12 M", resolved bright, unresolved
    // dim, the hovered row outlined — with an OFFER button
    // and a REQUEST button on each row's right end (M6 step
    // 112, step 123).
    val (lx, ly, lw, _) = intArrayOf(
        (RadarPanelLayout.listArea.x * width).toInt(),
        (RadarPanelLayout.listArea.y * height).toInt(),
        (RadarPanelLayout.listArea.w * width).toInt(),
        (RadarPanelLayout.listArea.h * height).toInt(),
    )
    val header = if (state.mode == RadarRangeMode.REGION) {
        "${state.plot.totalInRange} IN REGION"
    } else {
        "${state.plot.totalInRange} NEARBY"
    }
    drawText(pixels, width, height, header, lineScale, lx, ly, LABEL_TEXT)
    val rowPitchPx = pxScale(14, height) * 2
    // The name text is capped to the name area — the list
    // width minus both buttons and an 8 px gap on each side
    // of them — so it never paints under a button (M6 step
    // 112, step 123).
    val offerW = (RadarPanelLayout.offerButtonWidth * width).toInt()
    val requestW = (RadarPanelLayout.requestButtonWidth * width).toInt()
    val maxChars = max(1, (lw - offerW - requestW - 2 * pxScale(8, height)) / (6 * lineScale))
    if (state.rows.isEmpty() && state.filterQuery.isNotBlank() && state.listedCount > 0) {
        // An empty match reads NO MATCHES in the list
        // (step 233), never the plot's NO RESIDENTS line —
        // residents stand, the query just finds none.
        val y = ly + rowPitchPx + (rowPitchPx - 7 * lineScale) / 2
        drawText(pixels, width, height, "NO MATCHES", lineScale, lx, y, LABEL_TEXT)
    }
    state.rows.forEachIndexed { i, row ->
        val rowRect = RadarPanelLayout.rowRect(i)
        val offerRect = RadarPanelLayout.offerButton(i)
        val requestRect = RadarPanelLayout.requestButton(i)
        val offerHovered = state.hover?.let { offerRect.contains(it.u, it.v) } ?: false
        val requestHovered = state.hover?.let { requestRect.contains(it.u, it.v) } ?: false
        // The hover outline follows the part the hand is
        // actually over — a button, or the name part of
        // the row — never both at once.
        val rowHovered = state.hover?.let {
            rowRect.contains(it.u, it.v) && !offerRect.contains(it.u, it.v) &&
                !requestRect.contains(it.u, it.v)
        } ?: false
        if (rowHovered) {
            val (rx, ry, rw, rh) = intArrayOf(
                (rowRect.x * width).toInt(),
                (rowRect.y * height).toInt(),
                (rowRect.w * width).toInt(),
                (rowRect.h * height).toInt(),
            )
            drawRectOutline(pixels, width, height, rx, ry, rw, rh, pxScale(2, height), HOVER_OUTLINE)
        }
        // Radar rows fit whole (step 329): the name
        // area beside OFFER / REQUEST holds only 20
        // chars at line type at the default panel,
        // while the resident name is grid-supplied and
        // uncapped, so a long name lost its tail --
        // and the distance with it -- on the row the
        // wearer taps to IM them. The row steps down
        // via centredTextScale from base type 2 over
        // the 240 px span those 20 chars occupy (never
        // under either button), capped at that scale's
        // span, vertically centred in the pitch; a row
        // of 20 or fewer draws exactly as before, and
        // a longer row clips only at the scale-1 floor
        // (40 held), as the inspector detail lines do
        // (step 328). The header and NO MATCHES keep
        // line type -- short fixed lines.
        val text = "${row.name} - ${row.distanceM.toInt()} M".uppercase()
        val rowScale = centredTextScale(text, maxChars * 6 * lineScale, height, 2)
        val y = ly + (i + 1) * rowPitchPx + (rowPitchPx - 7 * rowScale) / 2
        drawText(
            pixels, width, height,
            text.take(centredTitleMaxChars(maxChars * 6 * lineScale, rowScale)),
            rowScale, lx, y, if (row.nameResolved) VALUE_TEXT else LABEL_TEXT,
        )
        // The row's OFFER button (M6 step 112): teal, lit
        // while the lure arm stands for this resident — the
        // profile arm's lit idiom — so the wearer sees whom
        // the standing message goes to.
        val (ox, oy, ow, oh) = intArrayOf(
            (offerRect.x * width).toInt(),
            (offerRect.y * height).toInt(),
            (offerRect.w * width).toInt(),
            (offerRect.h * height).toInt(),
        )
        val offerFill =
            if (state.offerArmedFor == row.agentId) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, ox, oy, ow, oh, if (offerHovered) BUTTON_FILL_HOVER else offerFill)
        if (offerHovered) {
            drawRectOutline(pixels, width, height, ox, oy, ow, oh, pxScale(2, height), HOVER_OUTLINE)
        }
        val offerY = oy + (oh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "OFFER", valueScale, ox + ow / 2, offerY, BUTTON_TEXT)
        // The row's REQUEST button (M6 step 123): teal, lit
        // while the request arm stands for this resident — the
        // offer button's lit idiom — so the wearer sees whom
        // the standing message goes to.
        val (qx, qy, qw, qh) = intArrayOf(
            (requestRect.x * width).toInt(),
            (requestRect.y * height).toInt(),
            (requestRect.w * width).toInt(),
            (requestRect.h * height).toInt(),
        )
        val requestFill =
            if (state.requestArmedFor == row.agentId) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, qx, qy, qw, qh, if (requestHovered) BUTTON_FILL_HOVER else requestFill)
        if (requestHovered) {
            drawRectOutline(pixels, width, height, qx, qy, qw, qh, pxScale(2, height), HOVER_OUTLINE)
        }
        val requestY = qy + (qh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "REQUEST", valueScale, qx + qw / 2, requestY, BUTTON_TEXT)
    }

    // BACK: teal, under the list.
    val (bx, by, bw, bh) = intArrayOf(
        (RadarPanelLayout.backButton.x * width).toInt(),
        (RadarPanelLayout.backButton.y * height).toInt(),
        (RadarPanelLayout.backButton.w * width).toInt(),
        (RadarPanelLayout.backButton.h * height).toInt(),
    )
    val backHovered = state.hover?.let { RadarPanelLayout.backButton.contains(it.u, it.v) } ?: false
    fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
    if (backHovered) {
        drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
    }
    val backY = by + (bh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)

    // PREV / NEXT: flanking BACK (M6 step 232). A button
    // past its end draws dimmed (the other panels'
    // dimmed-button idiom); a hovered live button wears
    // the hover fill + outline.
    fun drawPageButton(rect: PanelRect, label: String, dimmed: Boolean) {
        val (qx, qy, qw, qh) = intArrayOf(
            (rect.x * width).toInt(),
            (rect.y * height).toInt(),
            (rect.w * width).toInt(),
            (rect.h * height).toInt(),
        )
        val hovered = !dimmed && (state.hover?.let { rect.contains(it.u, it.v) } ?: false)
        val fill = when {
            dimmed -> BUTTON_FILL_BUSY
            hovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, qx, qy, qw, qh, fill)
        if (hovered) {
            drawRectOutline(pixels, width, height, qx, qy, qw, qh, pxScale(2, height), HOVER_OUTLINE)
        }
        val labelY = qy + (qh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, label, valueScale, qx + qw / 2, labelY, BUTTON_TEXT)
    }
    drawPageButton(RadarPanelLayout.prevButton, "PREV", state.page <= 0)
    drawPageButton(RadarPanelLayout.nextButton, "NEXT", state.page >= state.pageCount - 1)

    // FILTER: the list filter (M6 step 233), teal, the
    // left half of the RANGE band — lit while a query
    // stands, so the wearer sees the list is narrowed
    // (and a second tap clears it).
    val (fx, fy, fw, fh) = intArrayOf(
        (RadarPanelLayout.filterButton.x * width).toInt(),
        (RadarPanelLayout.filterButton.y * height).toInt(),
        (RadarPanelLayout.filterButton.w * width).toInt(),
        (RadarPanelLayout.filterButton.h * height).toInt(),
    )
    val filterHovered = state.hover?.let { RadarPanelLayout.filterButton.contains(it.u, it.v) } ?: false
    val filterFill = if (state.filterQuery.isNotBlank() || filterHovered) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, fx, fy, fw, fh, filterFill)
    if (filterHovered) {
        drawRectOutline(pixels, width, height, fx, fy, fw, fh, pxScale(2, height), HOVER_OUTLINE)
    }
    val filterY = fy + (fh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "FILTER", valueScale, fx + fw / 2, filterY, BUTTON_TEXT)

    // RANGE: the mode switch (M6 step 28), teal, under the
    // list between the rows and BACK — it reads the range
    // the plot is in now, so a tap flips to the other one.
    val (gx, gy, gw, gh) = intArrayOf(
        (RadarPanelLayout.rangeButton.x * width).toInt(),
        (RadarPanelLayout.rangeButton.y * height).toInt(),
        (RadarPanelLayout.rangeButton.w * width).toInt(),
        (RadarPanelLayout.rangeButton.h * height).toInt(),
    )
    val rangeHovered = state.hover?.let { RadarPanelLayout.rangeButton.contains(it.u, it.v) } ?: false
    fillRect(pixels, width, height, gx, gy, gw, gh, if (rangeHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
    if (rangeHovered) {
        drawRectOutline(pixels, width, height, gx, gy, gw, gh, pxScale(2, height), HOVER_OUTLINE)
    }
    val rangeLabel = if (state.mode == RadarRangeMode.REGION) "RANGE: REGION" else "RANGE: NEARBY"
    val rangeY = gy + (gh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, rangeLabel, valueScale, gx + gw / 2, rangeY, BUTTON_TEXT)

    // OBJECTS: the objects-list switch (M6 step 141), teal,
    // under the list below BACK — full list width, so the
    // label reads at a glance. It draws even while the list
    // is empty: the wearer opens it to see that, not only
    // to check the button is there.
    val (jx, jy, jw, jh) = intArrayOf(
        (RadarPanelLayout.objectsButton.x * width).toInt(),
        (RadarPanelLayout.objectsButton.y * height).toInt(),
        (RadarPanelLayout.objectsButton.w * width).toInt(),
        (RadarPanelLayout.objectsButton.h * height).toInt(),
    )
    val objectsHovered = state.hover?.let { RadarPanelLayout.objectsButton.contains(it.u, it.v) } ?: false
    fillRect(pixels, width, height, jx, jy, jw, jh, if (objectsHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
    if (objectsHovered) {
        drawRectOutline(pixels, width, height, jx, jy, jw, jh, pxScale(2, height), HOVER_OUTLINE)
    }
    val objectsY = jy + (jh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "OBJECTS", valueScale, jx + jw / 2, objectsY, BUTTON_TEXT)

    // The status line, centred at the bottom — red when it is an error.
    // It fits whole (step 318): the status embeds
    // uncapped text (FILTER quotes the query, the
    // lure / request confirmations name the resident
    // and quote the message, OFFER / REQUEST SENT
    // name the resident), while status type holds
    // only 85 chars at the default panel, so the
    // tail clipped. The line steps down via
    // centredTextScale from base type 2 over the
    // full panel width, capped at that scale's span,
    // vertically centred on the status row; a line
    // of 85 or fewer draws exactly as before, and a
    // longer line clips only at the scale-1 floor
    // (170 held), as the keyboard status already
    // does (step 317).
    if (state.status.isNotEmpty()) {
        val status = state.status.uppercase()
        val fittedScale = centredTextScale(status, width, height, 2)
        val shown = status.take(centredTitleMaxChars(width, fittedScale))
        drawTextCentred(
            pixels, width, height, shown, fittedScale,
            width / 2,
            (0.935f * height).toInt() + (7 * statusScale - 7 * fittedScale) / 2,
            if (state.statusError) STATUS_ERROR else STATUS_TEXT,
        )
    }
    return pixels
}
