package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 step 874 — notice composer drafts keyed by
 * group (docs/M6-TARGET-DRAFTS.md).
 *
 * Pure Kotlin, no Android imports. The group-notice
 * composer held ONE subject/body draft pair (and one
 * picked attachment) with no owner: text typed for
 * one group stood in the composer of the next group
 * opened, and SEND delivered it there — step 873's
 * conversation-draft leak on the notice composer.
 * The draft standing across a close is deliberate
 * (step 61); standing across a change of group is
 * not.
 *
 * This state keeps the standing draft beside the
 * group it belongs to and stashes it under that
 * group when another opens, restoring the opened
 * group's own draft (blank when it has none), the
 * picked attachment riding with its draft. A sent
 * draft clears its group's stash too; a group the
 * wearer leaves drops its draft wherever it stands;
 * a fresh login clears the whole state, as it always
 * cleared the single draft. Exit VR leaves it
 * standing, as it always did (step 61).
 *
 * Draft text is the wearer's unsent words: toString
 * is redacted like a credential, never the text.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** One group's unsent notice: subject, body, attachment. */
class VrNoticeDraft(
    val subject: VrDraft = VrDraft.EMPTY,
    val body: VrDraft = VrDraft.EMPTY,
    val attachment: NoticeAttachment? = null,
) {
    val isBlank: Boolean
        get() = subject.isBlank && body.isBlank &&
            attachment == null

    override fun equals(other: Any?): Boolean =
        other is VrNoticeDraft &&
            subject == other.subject &&
            body == other.body &&
            attachment == other.attachment

    override fun hashCode(): Int =
        31 * (31 * subject.hashCode() +
            body.hashCode()) + (attachment?.hashCode() ?: 0)

    override fun toString(): String =
        "VrNoticeDraft(subject=$subject, body=$body, " +
            "attachment=${attachment != null})"

    companion object {
        val EMPTY: VrNoticeDraft = VrNoticeDraft()
    }
}

/**
 * The standing notice draft, its group, and every
 * other group's stashed draft. [standingOwner] is
 * null only before the first group's notices open.
 */
class VrNoticeDrafts(
    val standingOwner: UUID? = null,
    val standing: VrNoticeDraft = VrNoticeDraft.EMPTY,
    val stashed: Map<UUID, VrNoticeDraft> = emptyMap(),
) {
    /** The keyboard edited the standing subject. */
    fun editedSubject(
        text: String,
        cursor: Int,
    ): VrNoticeDrafts = VrNoticeDrafts(
        standingOwner,
        VrNoticeDraft(
            VrDraft(text, cursor),
            standing.body,
            standing.attachment,
        ),
        stashed,
    )

    /** The keyboard edited the standing body. */
    fun editedBody(
        text: String,
        cursor: Int,
    ): VrNoticeDrafts = VrNoticeDrafts(
        standingOwner,
        VrNoticeDraft(
            standing.subject,
            VrDraft(text, cursor),
            standing.attachment,
        ),
        stashed,
    )

    /** The picker set (or cleared) the attachment. */
    fun withAttachment(
        attachment: NoticeAttachment?,
    ): VrNoticeDrafts = VrNoticeDrafts(
        standingOwner,
        VrNoticeDraft(
            standing.subject,
            standing.body,
            attachment,
        ),
        stashed,
    )

    /**
     * [owner]'s notices open: the standing draft
     * stashes under its own group (a blank one leaves
     * no stash) and [owner]'s draft stands. Reopening
     * the standing group changes nothing.
     */
    fun opened(owner: UUID): VrNoticeDrafts {
        if (owner == standingOwner) return this
        val next = stashed.toMutableMap()
        standingOwner?.let { old ->
            if (standing.isBlank) next.remove(old)
            else next[old] = standing
        }
        val restored = next.remove(owner) ?:
            VrNoticeDraft.EMPTY
        return VrNoticeDrafts(owner, restored, next)
    }

    /** The standing draft was sent: it and its stash go. */
    fun sent(): VrNoticeDrafts =
        VrNoticeDrafts(
            standingOwner,
            VrNoticeDraft.EMPTY,
            if (standingOwner == null) stashed
            else stashed - standingOwner,
        )

    /**
     * [owner]'s group is gone (left, or fell out of
     * the membership): its draft drops wherever it
     * stands, other groups' drafts stand.
     */
    fun cleared(owner: UUID): VrNoticeDrafts =
        VrNoticeDrafts(
            standingOwner,
            if (owner == standingOwner) {
                VrNoticeDraft.EMPTY
            } else {
                standing
            },
            stashed - owner,
        )

    override fun equals(other: Any?): Boolean =
        other is VrNoticeDrafts &&
            standingOwner == other.standingOwner &&
            standing == other.standing &&
            stashed == other.stashed

    override fun hashCode(): Int =
        31 * (31 * (standingOwner?.hashCode() ?: 0) +
            standing.hashCode()) + stashed.hashCode()

    override fun toString(): String =
        "VrNoticeDrafts(owner=$standingOwner, " +
            "standing=$standing, stashed=${stashed.size})"

    companion object {
        /** A fresh login: no notice draft stands. */
        val EMPTY: VrNoticeDrafts = VrNoticeDrafts()
    }
}
