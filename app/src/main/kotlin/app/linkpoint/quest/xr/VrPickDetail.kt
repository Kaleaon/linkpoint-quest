package app.linkpoint.quest.xr

import app.linkpoint.core.model.AvatarPickDetail
import java.util.UUID
import kotlin.math.roundToLong

/**
 * M6 parity, step 381 — one profile pick in full
 * (docs/M6-PICK-DETAIL.md).
 *
 * Pure Kotlin, no Android imports: the follow-up step
 * 380 named. Its picks list was read-only — a pick's
 * name stood numbered in the ABOUT block and tapping
 * it did nothing. The vendored trunk already decoded
 * PickInfoReply (Low 184) and carried the
 * AvatarPickDetail model, but nothing dispatched the
 * reply and nothing asked. The request builder is
 * base-only: linkpoint-base's pickInfoRequest is a
 * GenericMessage "pickinforequest" carrying the
 * creator id then the pick id as NUL-terminated
 * parameters — the same shape the step-380 list asks
 * already send over the vendored genericMessage
 * builder (its str1 parameters carry the trailing
 * NUL the base appends by hand), so no trunk change
 * rides this step and no SEAM entry is owed.
 *
 * The detail is a sub-state of the picks tab on the
 * same profile panel: tapping a numbered pick line
 * asks for that pick and the ABOUT block carries the
 * detail (labelled "PICK:") under the same wrap,
 * four-line paging and filter; the edit band halves
 * into BACK TO PICKS and REFRESH. BACK TO PICKS
 * returns to the list; leaving the picks tab, the
 * profile or the login clears the detail with it.
 *
 * Honesty rules, all harness-checked:
 * - Only fields the reply actually carries are
 *   shown, as sent: name, creator (the reply's own
 *   user / original names — "-" when the grid sent
 *   none, never a made-up name), region ("-" when
 *   blank), the global position rounded as sent
 *   ("-" when non-finite), top-pick and enabled as
 *   the flags read, and the description whole ("-"
 *   when blank). The parcel and snapshot ids are
 *   decoded but not rendered — an id is not a
 *   picture.
 * - A reply answers only the ask in flight, by its
 *   own pick id: a late reply for a closed or
 *   replaced detail drops instead of painting over
 *   the open one. An ask unanswered past the
 *   family's 15 s reads failed and clears; a failed
 *   re-ask keeps the standing detail on show.
 * - The line a tap lands on maps to the entry whose
 *   wrapped line it is — wrap, filter and paging
 *   counted exactly as the renderer draws them, so
 *   a wrapped continuation line still opens its own
 *   pick and a filtered page opens the pick whose
 *   line survived the filter. A tap past the drawn
 *   lines opens nothing.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** How long a pick-detail ask may go unanswered before it reads failed — the family's 15 s. */
const val PICK_DETAIL_TIMEOUT_MS: Long = 15_000L

/** One pick-detail ask in flight: the pick it asks about, its creator, and when it went out. */
data class PickDetailFetch(
    val pickId: UUID,
    val creatorId: UUID,
    val sentAtMs: Long,
)

/** True once a pick-detail ask has gone unanswered past the timeout; no ask never times out. */
fun pickDetailTimedOut(fetch: PickDetailFetch?, nowMs: Long): Boolean =
    fetch != null && nowMs - fetch.sentAtMs >= PICK_DETAIL_TIMEOUT_MS

/**
 * True when [detail] answers the ask in flight — the
 * reply's own pick id must be the one asked about,
 * so a late reply for a closed or replaced detail
 * drops instead of painting over the open one.
 */
fun pickDetailAnswers(
    fetch: PickDetailFetch?,
    detail: AvatarPickDetail,
): Boolean = fetch != null && fetch.pickId == detail.pickId

/** One decoded text field as the block draws it — the grid's own, or "-" when it sent none. */
private fun pickDetailTextOrDash(text: String): String =
    if (text.isBlank()) "-" else text

/**
 * The global position as the block draws it — each
 * coordinate rounded to the nearest metre as sent,
 * "-" for a coordinate that is not finite, never an
 * invented place.
 */
fun pickDetailPositionText(detail: AvatarPickDetail): String {
    fun coord(value: Double): String =
        // M6 step 573: a finite coordinate at
        // or past 2^63 saturated roundToLong()
        // to Long.MAX_VALUE (below -2^63 to
        // Long.MIN_VALUE), so distinct wire
        // positions read one guessed metre.
        // Outside the Long range it reads "-",
        // the non-finite absent form; -2^63
        // itself is Long.MIN_VALUE exact and
        // just below 2^63 rounds exact
        // (docs/M6-POSITION-ROUND-SATURATION.md).
        if (value.isFinite() &&
            value >= -9223372036854775808.0 &&
            value < 9223372036854775808.0
        ) {
            value.roundToLong().toString()
        } else {
            "-"
        }
    return "${coord(detail.posGlobalX)}, ${coord(detail.posGlobalY)}, " +
        coord(detail.posGlobalZ)
}

/**
 * The detail's block text (step 381): what the ABOUT
 * area reads while a pick stands open — the field
 * lines first, then the description whole under its
 * own heading, riding the about's wrap, paging and
 * filter. While the first ask is in flight with
 * nothing standing it reads "LOADING...", a failed
 * ask with nothing standing "COULD NOT LOAD", and a
 * standing detail wins over loading and failed
 * alike (the profile refresh rule: a re-ask in
 * flight, or one that went nowhere, keeps the
 * record on show).
 */
fun pickDetailBlockText(
    detail: AvatarPickDetail?,
    loading: Boolean,
    failed: Boolean,
): String = when {
    detail != null -> listOf(
        "NAME: ${pickDetailTextOrDash(detail.name)}",
        "CREATOR: ${pickDetailTextOrDash(detail.userName)}" +
            if (detail.originalName.isNotBlank() &&
                detail.originalName != detail.userName
            ) {
                " (${detail.originalName})"
            } else {
                ""
            },
        "REGION: ${pickDetailTextOrDash(detail.simName)}",
        "POSITION: ${pickDetailPositionText(detail)}",
        "TOP PICK: ${if (detail.topPick) "YES" else "NO"}" +
            "  ENABLED: ${if (detail.enabled) "YES" else "NO"}",
        "",
        "DESCRIPTION:",
        detail.description.ifBlank { "-" },
    ).joinToString("\n")
    loading -> "LOADING..."
    failed -> "COULD NOT LOAD"
    else -> ""
}

/**
 * Which list entry the tapped line opens (step 381):
 * the entry whose wrapped line stands at [line] on
 * the page the panel draws — the numbered names
 * wrapped per entry (the wrap splits on the block's
 * own line breaks, so per-entry wrapping is the
 * block's wrapping, line for line), narrowed by the
 * standing filter query exactly as the renderer
 * narrows them, then paged four at a time with the
 * page clamped as the renderer clamps it. A wrapped
 * continuation line belongs to its entry, so tapping
 * it opens that pick; a line past the drawn lines
 * (an empty page slot, a negative line) opens
 * nothing — null, never a guessed entry.
 */
fun profileListEntryAtLine(
    names: List<String>,
    query: String,
    page: Int,
    line: Int,
    maxChars: Int,
): Int? {
    if (line < 0 || line >= PROFILE_ABOUT_MAX_LINES) return null
    val owned = mutableListOf<Pair<Int, String>>()
    names.forEachIndexed { index, name ->
        val flat = name.replace('\n', ' ').replace('\r', ' ').trim()
        val numbered = "${index + 1}. ${flat.ifBlank { "-" }}"
        profileAboutLines(numbered, maxChars).forEach { wrapped ->
            owned += index to wrapped
        }
    }
    val needle = query.trim()
    val matched = if (needle.isEmpty()) {
        owned
    } else {
        owned.filter { it.second.contains(needle, ignoreCase = true) }
    }
    val pages = profileAboutPageCount(matched.map { it.second })
    val clamped = page.coerceIn(0, pages - 1)
    val shown = matched.drop(clamped * PROFILE_ABOUT_MAX_LINES)
        .take(PROFILE_ABOUT_MAX_LINES)
    return shown.getOrNull(line)?.first
}
