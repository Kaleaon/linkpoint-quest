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

/** How many wrapped ABOUT lines the profile view shows. */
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
)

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
 * The ABOUT text wrapped for the profile view: word-wrapped
 * ([wrapDialogMessage] — the dialog view's wrapper, so the
 * two views wrap alike) and capped at
 * [PROFILE_ABOUT_MAX_LINES] lines. A blank about wraps to
 * nothing — the panel draws "ABOUT: -" for it instead. When
 * the text runs longer than the cap, the last shown line ends
 * with "..." so the cut reads as a cut, never as the whole
 * text — three dots, ASCII, so the panel font carries them.
 */
fun profileAboutLines(aboutText: String, maxChars: Int): List<String> {
    if (aboutText.isBlank()) return emptyList()
    val wrapped = wrapDialogMessage(aboutText, maxChars)
    if (wrapped.size <= PROFILE_ABOUT_MAX_LINES) return wrapped
    val shown = wrapped.take(PROFILE_ABOUT_MAX_LINES).toMutableList()
    val last = shown.last()
    shown[shown.lastIndex] = when {
        last.length + 3 <= maxChars -> "$last..."
        maxChars > 3 -> last.dropLast(3) + "..."
        else -> last
    }
    return shown
}
