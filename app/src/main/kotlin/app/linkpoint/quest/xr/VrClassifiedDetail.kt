package app.linkpoint.quest.xr

import app.linkpoint.core.model.AvatarClassifiedDetail
import java.util.UUID
import kotlin.math.roundToLong

/**
 * M6 parity, step 359 — one classified's detail from
 * VR (docs/M6-CLASSIFIEDS-SEARCH.md).
 *
 * Pure Kotlin, no Android imports: the follow-up step
 * 358 named. Tapping a classifieds-search row asks
 * for the full record — `Messages.classifiedInfoRequest`
 * (ClassifiedInfoRequest, Low 43), the
 * `Incoming.ClassifiedInfoReply` decode (Low 44) and
 * the `AvatarClassifiedDetail` model were vendored
 * with no caller and no RegionConnect dispatch, the
 * same shape the search itself had. The detail is a
 * sub-view of the search view on the same quad panel:
 * BACK returns to the results with the filter and
 * page standing; closing the search (or a fresh
 * login) clears the detail with it.
 *
 * Honesty rules, all harness-checked:
 * - Only fields the reply actually carries are shown,
 *   as sent: name, creator (the display-name cache's
 *   answer, "-" while unresolved — never a made-up
 *   name), category as its raw code (no category-name
 *   table is claimed here), listing price, creation
 *   and expiry as UTC dates ("-" when the grid sent
 *   none), region and parcel names ("-" when blank),
 *   the global position rounded as sent ("-" when
 *   non-finite), parent estate, flags, and the
 *   description wrapped whole. The parcel id is
 *   decoded but not rendered — an id is not a
 *   picture; the snapshot id's picture is step 361
 *   (VrClassifiedSnapshot). Teleporting to the record's
 *   region + position is step 360
 *   (VrClassifiedTeleport), riding the region name
 *   and global position shown here.
 * - An ask unanswered past the family's 15 s reads
 *   "NO ANSWER" and clears; a reply landing late, or
 *   for a different classified than the one open, is
 *   dropped by its classified id.
 * - The lines page at nine, the list layout's nine,
 *   so a long description is paged, never clipped
 *   away silently.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How long a classified-detail ask may go unanswered before the line names the miss — the family's 15 s. */
const val CLASSIFIED_DETAIL_TIMEOUT_MS: Long = 15_000L

/** The status line while a classified-detail ask is in flight. */
const val CLASSIFIED_DETAIL_STATUS_LOADING: String = "LOADING..."

/** The status line when a classified-detail ask's reply never came. */
const val CLASSIFIED_DETAIL_STATUS_NO_ANSWER: String = "NO ANSWER"

/** The columns the detail description wraps at — inside the panel's row span at the row scale. */
const val CLASSIFIED_DETAIL_DESC_WRAP_CHARS: Int = 72

/** One classified-detail ask in flight: the classified it asks about and when it went out. */
data class ClassifiedDetailFetch(
    val classifiedId: UUID,
    val sentAtMs: Long,
)

/** True once a detail ask has gone unanswered past the timeout; no ask never times out. */
fun classifiedDetailTimedOut(fetch: ClassifiedDetailFetch?, nowMs: Long): Boolean =
    fetch != null && nowMs - fetch.sentAtMs >= CLASSIFIED_DETAIL_TIMEOUT_MS

/**
 * True when [detail] answers the ask in flight — the
 * reply's own classified id must be the one asked
 * about, so a late reply for a closed or replaced
 * detail drops instead of painting over the open one.
 */
fun classifiedDetailAnswers(
    fetch: ClassifiedDetailFetch?,
    detail: AvatarClassifiedDetail,
): Boolean = fetch != null && fetch.classifiedId == detail.classifiedId

/** One decoded text field as the panel draws it — the grid's own, or "-" when it sent none. */
private fun classifiedDetailTextOrDash(text: String): String =
    if (text.isBlank()) "-" else text

/** One decoded date as the panel draws it — its UTC calendar date, or "-" when the grid sent none. */
private fun classifiedDetailDateOrDash(epochSeconds: Long): String =
    if (epochSeconds > 0L) utcDateOf(epochSeconds) else "-"

/**
 * The global position as the panel draws it — each
 * coordinate rounded to the nearest metre as sent,
 * "-" for a coordinate that is not finite, never an
 * invented place.
 */
fun classifiedDetailPositionText(detail: AvatarClassifiedDetail): String {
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
 * The detail's lines, in draw order: the field rows
 * first, then the description wrapped whole under its
 * own heading ("-" when the grid sent none). The
 * creator is the display-name cache's answer passed
 * in by the caller; blank reads "-", the inspector's
 * unresolved rule.
 */
fun classifiedDetailLines(
    detail: AvatarClassifiedDetail,
    creatorName: String,
): List<String> {
    val lines = mutableListOf(
        "NAME: ${classifiedSearchDisplayName(detail.name)}",
        "CREATOR: ${classifiedDetailTextOrDash(creatorName)}",
        "CATEGORY: ${detail.category}",
        "PRICE: L\$${detail.priceForListing}",
        "CREATED: ${classifiedDetailDateOrDash(detail.creationDate)}",
        "EXPIRES: ${classifiedDetailDateOrDash(detail.expirationDate)}",
        "REGION: ${classifiedDetailTextOrDash(detail.simName)}",
        "PARCEL: ${classifiedDetailTextOrDash(detail.parcelName)}",
        "POSITION: ${classifiedDetailPositionText(detail)}",
        "ESTATE: ${detail.parentEstate}  FLAGS: ${detail.flags}",
        "",
        "DESCRIPTION:",
    )
    if (detail.description.isBlank()) {
        lines += "-"
    } else {
        lines += wrapDialogMessage(
            detail.description, CLASSIFIED_DETAIL_DESC_WRAP_CHARS,
        )
    }
    return lines
}

/** How many pages the detail lines need — paged at nine, the list layout's nine. */
fun classifiedDetailPageCount(lines: List<String>): Int {
    val count = (lines.size + CLASSIFIED_SEARCH_PANEL_VISIBLE_ROWS - 1) /
        CLASSIFIED_SEARCH_PANEL_VISIBLE_ROWS
    return maxOf(count, 1)
}

/** The detail lines on one page — the page clamped into range, so a stale page never reads past the lines. */
fun classifiedDetailPageLines(lines: List<String>, page: Int): List<String> {
    val count = classifiedDetailPageCount(lines)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * CLASSIFIED_SEARCH_PANEL_VISIBLE_ROWS
    val to = minOf(from + CLASSIFIED_SEARCH_PANEL_VISIBLE_ROWS, lines.size)
    if (from >= lines.size) return emptyList()
    return lines.subList(from, to)
}

/** The detail title: "CLASSIFIED", with the page when the lines need more than one. */
fun classifiedDetailTitle(page: Int, pageCount: Int): String =
    if (pageCount > 1) "CLASSIFIED (${page + 1}/$pageCount)" else "CLASSIFIED"
