package app.linkpoint.quest.xr

import app.linkpoint.core.net.Incoming
import java.util.UUID

/**
 * M6 parity, step 46 — the resident profile (docs/M6-PROFILE.md).
 *
 * Pure Kotlin, no Android imports: a resident's profile as the
 * grid sent it — the dataserver's AvatarPropertiesReply (Low
 * 171) — becomes something the wearer can read while in-world.
 * The IM thread view (M6 step 4) gains a PROFILE button —
 * top-right, the chat view's IMS rect, which the thread view
 * hides — that opens the profile for the thread's peer; the
 * friends list and the radar both open threads, so the profile
 * is one tap past any of them. The panel is the same quad
 * swapchain, the same panel geometry, the same laser +
 * trigger-click pointer as the form, the keyboard, the capture
 * view, the chat view, the IM view and the rest — no native
 * change rides this step.
 *
 * The record is the wire fields, by avatar id: the about text,
 * the born-on date, the partner id, the profile URL, the
 * profile image id. The display name is NOT here: names
 * resolve live through the region connect's display-name cache
 * (the friends list's discipline — docs/M6-FRIENDS-LIST.md),
 * so a name resolving while the view is open renames the panel
 * at once, and an unresolved resident reads "Resident", never a
 * UUID. The partner's name resolves the same way — the activity
 * asks for it when the profile lands — and a partner id of the
 * zero UUID means no partner, never a "Resident" partner. The
 * image id is the picture chunk's key (M6 step 96 —
 * docs/M6-PROFILE-PICTURE.md): the panel fetches it over
 * GetTexture and draws it in the top-right box; a zero id
 * reads "NO PICTURE" there, never a fetch.
 *
 * The cache is this login's: a profile fetched once is kept
 * for the login, a fresh login starts empty, and a cached
 * profile re-asks on reopen (M6 step 85,
 * docs/M6-PROFILE-REFRESH.md) — an about text or a partner
 * changed after the first open shows the old record until the
 * refresh lands, and the old record stays on show while the
 * refresh is in flight. A failed request with no record on
 * show retries from the view's RETRY button (M6 step 93,
 * docs/M6-PROFILE-RETRY.md) — or on reopen, the same fresh
 * request either way, never a stale error; a failed refresh
 * with a record on show retries from the view's REFRESH
 * button while the profile is a peer's (M6 step 94,
 * docs/M6-PROFILE-MANUAL-REFRESH.md) — or on reopen, the
 * same fresh request either way — and on reopen only while
 * the open profile is our own, whose edit band holds the
 * edit halves instead. The
 * request itself is the trunk's
 * AvatarPropertiesRequest (Low 169), reliable;
 * the reply is the trunk's AvatarProperties decode, so the
 * shell carries no profile wire of its own — no SEAM entry is
 * owed.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * How many wrapped ABOUT lines one profile page shows
 * (step 245 — docs/M6-PROFILE-ABOUT-FILTER.md): the
 * view used to cap the text here with "..." and the
 * rest was unreachable; now it pages whole, four
 * lines a page, and filters.
 */
const val PROFILE_ABOUT_MAX_LINES: Int = 4

/**
 * One resident's profile as the grid sent it: the avatar id,
 * the about text, the born-on date (the grid's own string,
 * blank when the grid sent none), the partner's avatar id
 * (the zero UUID when the resident has no partner), the
 * profile URL (blank when none), and the profile image's
 * asset id (the zero UUID when the resident has no profile
 * picture — the picture chunk, M6 step 96, fetches it over
 * GetTexture and draws it in the panel's top-right box;
 * a zero id reads "NO PICTURE" there, never a fetch). The
 * first-life picture id and first-life about text ride too
 * (M6 step 86 — docs/M6-OWN-PROFILE-EDIT.md): an about edit
 * sends the whole record back, and a send that zeroed them
 * would wipe the wearer's first-life picture and text.
 * [flags] is the reply's Flags word: bit 0 is allow-publish,
 * bit 1 mature-publish (Lumiya's about-edit fragment reads
 * them that way), so the edit preserves the wearer's publish
 * choices instead of the builder's defaults.
 */
data class ProfileEntry(
    val avatarId: UUID,
    val aboutText: String,
    val bornOn: String,
    val partnerId: UUID,
    val profileUrl: String,
    val imageId: UUID,
    val flImageId: UUID = UUID(0, 0),
    val flAboutText: String = "",
    val flags: Long = 0L,
) {
    // The about / first-life text, birth date and
    // profile URL are the resident's own words
    // and facts: none ride a toString (M6 step
    // 509). Ids and flags stay.
    override fun toString(): String =
        "ProfileEntry(avatarId=$avatarId, " +
            "aboutText=<redacted>, " +
            "bornOn=<redacted>, partnerId=$partnerId, " +
            "profileUrl=<redacted>, imageId=$imageId, " +
            "flImageId=$flImageId, " +
            "flAboutText=<redacted>, flags=$flags)"
}

/**
 * The wire profile as the shell's record — the fields the
 * dataserver sent, nothing invented: a blank about stays
 * blank (the panel reads it as "-"), a zero partner stays
 * zero (the panel reads it as no partner), and the image id
 * is kept for the picture chunk, never drawn.
 */
fun profileEntryOf(props: Incoming.AvatarProperties): ProfileEntry = ProfileEntry(
    avatarId = props.avatarId,
    aboutText = props.aboutText,
    bornOn = props.bornOn,
    partnerId = props.partnerId,
    profileUrl = props.profileUrl,
    imageId = props.imageId,
    flImageId = props.flImageId,
    flAboutText = props.flAboutText,
    flags = props.flags,
)

/**
 * The profiles this login, keyed by avatar id — an immutable
 * value, so one volatile write swaps the whole cache (the
 * imLog discipline): the region scope writes it (the profile
 * listener) while the loop thread reads it (the pixels
 * provider) and the loop thread writes it too (opening a
 * profile marks it loading) — no torn reads. [loading] is
 * the ids with a request in flight; [failed] the ids whose
 * last request failed (a failed id retries from the view's
 * RETRY button when it has no record, from REFRESH when it
 * has a record and is not our own, or when the wearer
 * reopens the view — [markLoading] clears the failure, so a
 * retry is never stuck on a stale error). A fresh login
 * starts empty.
 */
data class VrProfile(
    val entries: Map<UUID, ProfileEntry> = emptyMap(),
    val loading: Set<UUID> = emptySet(),
    val failed: Set<UUID> = emptySet(),
) {
    // The entries are the profiles the wearer has
    // opened: they stand as a count (M6 step
    // 509). The loading / failed id sets stay.
    override fun toString(): String =
        "VrProfile(" +
            "entries=<redacted:${entries.size}>, " +
            "loading=$loading, failed=$failed)"

    companion object {
        val EMPTY = VrProfile()
    }

    /** The cached profile for [id], or null when none arrived yet. */
    fun entryFor(id: UUID): ProfileEntry? = entries[id]

    /** True while a request for [id] is in flight. */
    fun isLoading(id: UUID): Boolean = id in loading

    /** True when [id]'s last request failed (and no retry is in flight). */
    fun hasFailed(id: UUID): Boolean = id in failed

    /**
     * Mark [id] loading — a fresh request, or a retry after a
     * failure (the failure clears, so the retry is never stuck
     * on the old error). A cached entry stands: a re-request
     * never drops the profile the wearer already saw.
     */
    fun markLoading(id: UUID): VrProfile =
        copy(loading = loading + id, failed = failed - id)

    /** Mark [id] failed — the request went out and no reply came back for it. */
    fun markFailed(id: UUID): VrProfile =
        copy(loading = loading - id, failed = failed + id)

    /**
     * Record [entry] — the reply landed: the entry joins the
     * cache, and the id leaves loading and failed alike, so a
     * retried request that answers clears the old failure.
     */
    fun withEntry(entry: ProfileEntry): VrProfile = copy(
        entries = entries + (entry.avatarId to entry),
        loading = loading - entry.avatarId,
        failed = failed - entry.avatarId,
    )
}

/**
 * The ABOUT text wrapped for the profile view, whole
 * (step 245 — docs/M6-PROFILE-ABOUT-FILTER.md):
 * word-wrapped ([wrapDialogMessage] — the dialog
 * view's wrapper, so the two views wrap alike), no
 * cap and no "..." — the panel pages it
 * [PROFILE_ABOUT_MAX_LINES] lines at a time under the
 * label, so a long about is readable to its end. A
 * blank about wraps to nothing — the panel draws
 * "ABOUT: -" for it instead, unfiltered. Both tabs
 * ride this: the profile about and the first-life
 * about wrap, page and filter the same way.
 */
fun profileAboutLines(aboutText: String, maxChars: Int): List<String> =
    if (aboutText.isBlank()) emptyList()
    else wrapDialogMessage(aboutText, maxChars)

/**
 * How many characters one ABOUT line holds at this
 * panel size (step 245) — the one definition the
 * renderer draws with and the activity clamps /
 * counts with, so the counted lines are the drawn
 * lines. The lines keep the rows' full width below
 * the picture box, never the field rows' narrowed
 * width.
 */
fun profileAboutMaxChars(width: Int, height: Int): Int {
    val lineScale = pxScale(2, height)
    val lw = (ImPanelLayout.threadArea.w * width).toInt()
    return maxOf(1, lw / (6 * lineScale))
}

/**
 * The longest profile-about-filter query the keyboard
 * takes (step 245 — docs/M6-PROFILE-ABOUT-FILTER.md):
 * the readers' cap.
 */
const val PROFILE_ABOUT_FILTER_MAX_LENGTH: Int = 63

/**
 * The wrapped ABOUT lines narrowed to [query] (step
 * 245): the notice-body filter (step 244) over a
 * profile about. A blank query is the identity —
 * every wrapped line, order untouched. Otherwise the
 * query is trimmed and matched case-insensitively
 * as a substring of each displayed wrapped line
 * alone, never concatenated, so a phrase split
 * across a wrap boundary does not match. The NAME /
 * BORN / PARTNER / URL rows are not about lines,
 * never haystacks; the wrap never changes under a
 * query. Purely local: no wire, no re-fetch.
 */
fun profileAboutFilter(lines: List<String>, query: String): List<String> {
    val needle = query.trim()
    if (needle.isEmpty()) return lines
    return lines.filter { it.contains(needle, ignoreCase = true) }
}

/** What a tap on the profile view's FILTER button means (step 245). */
sealed interface ProfileAboutFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : ProfileAboutFilterTap
    /** A query stands — the tap clears it, the readers' toggle shape. */
    object Clear : ProfileAboutFilterTap
}

/** One FILTER tap, gated (step 245) — blank DONE clears the same way ([profileAboutFilterApply]). */
fun profileAboutFilterTap(query: String): ProfileAboutFilterTap =
    if (query.isBlank()) ProfileAboutFilterTap.OpenKeyboard
    else ProfileAboutFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 245): the
 * draft trimmed, capped at
 * [PROFILE_ABOUT_FILTER_MAX_LENGTH] — a blank draft
 * applies blank, which is the clear.
 */
fun profileAboutFilterApply(draft: String): String =
    draft.trim().take(PROFILE_ABOUT_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 245)
 * — the query and the match count against the
 * whole wrapped about; a blank query reads empty.
 */
fun profileAboutFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a wrapped about runs to, at
 * [PROFILE_ABOUT_MAX_LINES] lines a page — at
 * least one, so a short about is one page.
 */
fun profileAboutPageCount(lines: List<String>): Int =
    maxOf(1, (lines.size + PROFILE_ABOUT_MAX_LINES - 1) / PROFILE_ABOUT_MAX_LINES)

/** The about lines one page shows — clamped to the first / last page. */
fun profileAboutPageLines(lines: List<String>, page: Int): List<String> {
    val pages = profileAboutPageCount(lines)
    val p = page.coerceIn(0, pages - 1)
    return lines.drop(p * PROFILE_ABOUT_MAX_LINES).take(PROFILE_ABOUT_MAX_LINES)
}

/**
 * The ABOUT label (step 245): "ABOUT:" on the
 * profile tab, "1ST LIFE:" on the first-life tab,
 * with the about page "(p/n)" when the text pages
 * and the match counts "(m/t)" first while a query
 * stands — the readers' title shape, on the label
 * row, the space the label band leaves left of the
 * FILTER button. A blank about unfiltered is the
 * renderer's dash, never this label's.
 */
fun profileAboutLabel(
    showFirstLife: Boolean,
    query: String,
    matched: Int,
    total: Int,
    page: Int,
    pageCount: Int,
    showNotes: Boolean = false,
    showPicks: Boolean = false,
    showClassifieds: Boolean = false,
    showPickDetail: Boolean = false,
    showClassifiedDetail: Boolean = false,
): String {
    val pages = maxOf(1, pageCount)
    // Step 349 — the NOTES tab's block is the wearer's
    // private notes, labelled as theirs, never the
    // resident's about. Step 380 — the list tabs'
    // blocks are the resident's picks / classifieds,
    // labelled as the lists they are.
    val base = when {
        // Step 381 — an open pick's detail labels
        // itself, never the list it opened from.
        showPickDetail -> "PICK:"
        // Step 382 — an open classified's detail
        // labels itself the same way, singular
        // against the list's CLASSIFIEDS:.
        showClassifiedDetail -> "CLASSIFIED:"
        showPicks -> "PICKS:"
        showClassifieds -> "CLASSIFIEDS:"
        showNotes -> "MY NOTES:"
        showFirstLife -> "1ST LIFE:"
        else -> "ABOUT:"
    }
    val counts = if (query.isNotBlank()) " ($matched/$total)" else ""
    val paging = if (pages > 1) " (${page.coerceIn(0, pages - 1) + 1}/$pages)" else ""
    return "$base$counts$paging"
}
