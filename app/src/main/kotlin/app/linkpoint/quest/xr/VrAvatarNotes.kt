package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 349 — private avatar notes from VR
 * (docs/M6-AVATAR-NOTES.md).
 *
 * Pure Kotlin, no Android imports: the wearer's own
 * private notes about a resident — the dataserver's
 * AvatarNotesReply (Low 176) answering a GenericMessage
 * "avatarnotesrequest", written back with
 * AvatarNotesUpdate (Low 177) — become something the
 * wearer can read and rewrite from the resident's
 * profile. The trunk already carried both halves (the
 * reply decode and the update builder sat vendored and
 * unused; the base's ViewerSession asks and stores the
 * same way), so no trunk change rides this step and no
 * SEAM entry is owed.
 *
 * The cache is this login's, the profile cache's shape:
 * notes fetched once are kept for the login, a fresh
 * login starts empty, and opening the NOTES tab re-asks
 * — notes changed from another viewer show the old text
 * until the refresh lands, and the old text stays on
 * show while the refresh is in flight. A blank reply is
 * a real answer (no notes yet), never a failure: it
 * caches as blank, distinct from never-asked (no entry)
 * and from asked-and-failed.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real
 * Quest runs it.
 */

/**
 * The notes' wire cap — the update's Notes field is a
 * Variable 2 field, 4096 in the vendored builder (the
 * base caps at 65534; the shell trims to its own
 * builder's cap, so the text the wearer sees is the
 * text the grid gets).
 */
const val AVATAR_NOTES_MAX_LENGTH: Int = 4096

/**
 * The private notes this login, keyed by the resident
 * they are about — an immutable value, so one volatile
 * write swaps the whole cache (the profiles discipline):
 * the region scope writes it (the notes listener) while
 * the loop thread reads it (the pixels provider) and
 * writes it too (opening the tab marks it loading, a
 * sent edit echoes into it) — no torn reads. [entries]
 * holds only residents the grid answered for; a blank
 * entry is the grid's "no notes", kept distinct from
 * absence. [loading] is the ids with a request in
 * flight; [failed] the ids whose last request failed
 * (a failed id retries from the tab's REFRESH or on
 * reopening the tab — [markLoading] clears the
 * failure, so a retry is never stuck on a stale error).
 * A fresh login starts empty.
 */
data class VrAvatarNotes(
    val entries: Map<UUID, String> = emptyMap(),
    val loading: Set<UUID> = emptySet(),
    val failed: Set<UUID> = emptySet(),
) {
    // The entries are the wearer's private
    // notes on residents: they stand as a
    // count (M6 step 510). Id sets stay.
    override fun toString(): String =
        "VrAvatarNotes(" +
            "entries=<redacted:${entries.size}>, " +
            "loading=$loading, failed=$failed)"
    companion object {
        val EMPTY = VrAvatarNotes()
    }

    /** The cached notes for [id], or null when the grid never answered for them. */
    fun notesFor(id: UUID): String? = entries[id]

    /** True while a request for [id] is in flight. */
    fun isLoading(id: UUID): Boolean = id in loading

    /** True when [id]'s last request failed (and no retry is in flight). */
    fun hasFailed(id: UUID): Boolean = id in failed

    /**
     * Mark [id] loading — a fresh request, or a retry
     * after a failure (the failure clears, so the retry
     * is never stuck on the old error). Cached notes
     * stand: a re-request never drops the text the
     * wearer already saw.
     */
    fun markLoading(id: UUID): VrAvatarNotes =
        copy(loading = loading + id, failed = failed - id)

    /** Mark [id] failed — the request went out (or could not) and no reply came back. */
    fun markFailed(id: UUID): VrAvatarNotes =
        copy(loading = loading - id, failed = failed + id)

    /**
     * Record [notes] for [id] — the reply landed, or a
     * sent edit echoes after its successful send (the
     * base's stored-copy rule): the text joins the
     * cache, and the id leaves loading and failed alike,
     * so a retried request that answers clears the old
     * failure. A blank text is kept, not dropped — the
     * grid answered "no notes", and the panel reads it
     * as such instead of asking again.
     */
    fun withNotes(id: UUID, notes: String): VrAvatarNotes = copy(
        entries = entries + (id to notes),
        loading = loading - id,
        failed = failed - id,
    )
}

/**
 * Refuse a notes edit that changes nothing — the
 * grid's record already reads this way, so there is
 * nothing to send. A blank draft is a real edit (it
 * clears the notes), never a refusal; an over-long
 * draft is the caller's to trim (the activity trims as
 * typed), never a refusal here. The comparison is
 * exact, like the own-profile edits'.
 */
fun validateAvatarNotes(current: String, draft: String): String? =
    if (draft == current) "NOTES UNCHANGED" else null

/**
 * Whether the profile view shows the NOTES tab button
 * (step 349): exactly while a record stands ([entry]
 * non-null) and the profile is a peer's — notes are
 * what the wearer wrote about someone else, so our own
 * profile never offers the tab, and a profile with no
 * record has no resident to have notes about yet. The
 * button rides the title row right of the centred
 * title, clear of 1ST LIFE and the picture box.
 */
fun profileNotesVisible(entry: ProfileEntry?, isOwn: Boolean): Boolean =
    entry != null && !isOwn

/**
 * Whether the profile view shows EDIT NOTES in the
 * edit band (step 349): exactly while the NOTES tab
 * shows on a peer's profile with a record — the band
 * halves there (EDIT NOTES left, REFRESH right, the
 * first-life band's shape), while the profile tab
 * keeps REFRESH full width. Our own profile and the
 * other tabs never show it, so the band's occupants
 * never share the rect.
 */
fun profileEditNotesVisible(
    entry: ProfileEntry?,
    isOwn: Boolean,
    showNotes: Boolean,
): Boolean = entry != null && !isOwn && showNotes

/**
 * The NOTES block's text state (step 349): what the
 * ABOUT area reads while the NOTES tab shows — the
 * notes themselves once the grid answered (blank is
 * the label's dash, like a blank about), "LOADING..."
 * while the first ask is in flight with nothing
 * cached, "COULD NOT LOAD" when the ask failed with
 * nothing cached. Cached notes win over loading and
 * failed alike (the profile refresh rule): a re-ask in
 * flight, or one that went nowhere, keeps the text on
 * show.
 */
fun avatarNotesBlockText(
    notes: String?,
    loading: Boolean,
    failed: Boolean,
): String = when {
    notes != null -> notes
    loading -> "LOADING..."
    failed -> "COULD NOT LOAD"
    else -> ""
}
