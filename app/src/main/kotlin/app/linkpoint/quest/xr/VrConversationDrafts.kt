package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 step 873 — conversation drafts keyed by
 * conversation (docs/M6-PANEL-DRAFTS.md).
 *
 * Pure Kotlin, no Android imports. The IM and group
 * composers each held ONE draft with no owner: text
 * typed in one thread stood in the composer of the
 * next thread opened, and SEND delivered it to that
 * thread's peer — the draft judged neither identity
 * nor generation, the exact leak the step-241 log
 * filter already refuses ("never leaks to another
 * correspondent"). The draft standing across a panel
 * close is deliberate (steps 4/6); standing across a
 * change of correspondent is not.
 *
 * This state keeps the standing draft beside the
 * conversation it belongs to and stashes it under
 * that conversation when another opens, restoring
 * the opened conversation's own draft (blank when it
 * has none). Switching back restores the first
 * draft whole, cursor included, so the deliberate
 * stand-across-close survives per conversation.
 * A sent draft clears its conversation's stash too.
 * Exit VR and a fresh login clear the whole state,
 * as they always cleared the single draft.
 *
 * Draft text is the wearer's unsent words: toString
 * is redacted like a credential, never the text.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** One conversation's unsent draft + caret. */
class VrDraft(val text: String = "", val cursor: Int = 0) {
    val isBlank: Boolean get() = text.isEmpty()

    override fun equals(other: Any?): Boolean =
        other is VrDraft && text == other.text &&
            cursor == other.cursor

    override fun hashCode(): Int =
        31 * text.hashCode() + cursor

    override fun toString(): String =
        "VrDraft(len=${text.length}, cursor=$cursor)"

    companion object {
        val EMPTY: VrDraft = VrDraft()
    }
}

/**
 * The standing draft, its owner, and every other
 * conversation's stashed draft. [standingOwner] is
 * null only before the first conversation opens.
 */
class VrConversationDrafts(
    val standingOwner: UUID? = null,
    val standing: VrDraft = VrDraft.EMPTY,
    val stashed: Map<UUID, VrDraft> = emptyMap(),
) {
    /** The keyboard edited the standing draft. */
    fun edited(text: String, cursor: Int): VrConversationDrafts =
        VrConversationDrafts(
            standingOwner, VrDraft(text, cursor), stashed,
        )

    /**
     * [owner]'s conversation opens: the standing draft
     * stashes under its own owner (a blank one leaves
     * no stash) and [owner]'s draft stands. Reopening
     * the standing conversation changes nothing.
     */
    fun opened(owner: UUID): VrConversationDrafts {
        if (owner == standingOwner) return this
        val next = stashed.toMutableMap()
        standingOwner?.let { old ->
            if (standing.isBlank) next.remove(old)
            else next[old] = standing
        }
        val restored = next.remove(owner) ?: VrDraft.EMPTY
        return VrConversationDrafts(owner, restored, next)
    }

    /** The standing draft was sent: it and its stash go. */
    fun sent(): VrConversationDrafts =
        VrConversationDrafts(
            standingOwner,
            VrDraft.EMPTY,
            if (standingOwner == null) stashed
            else stashed - standingOwner,
        )

    /**
     * [owner]'s conversation is gone (left, muted,
     * force-closed — M6 step 880,
     * docs/M6-CONVERSATION-ARMS.md): its draft drops
     * wherever it stands, so a session recreated
     * under the same id never resurrects words typed
     * into the conversation that ended. Other
     * conversations' drafts stand.
     */
    fun cleared(owner: UUID): VrConversationDrafts =
        VrConversationDrafts(
            standingOwner,
            if (owner == standingOwner) VrDraft.EMPTY else standing,
            stashed - owner,
        )

    /**
     * [from]'s conversation was rekeyed to [to] (a
     * temp session id answered with the real one —
     * step 880): the draft follows its conversation,
     * standing or stashed, never strands under the
     * dead id.
     */
    fun rekeyed(from: UUID, to: UUID): VrConversationDrafts {
        if (from == to) return this
        val moved = stashed[from]
        return VrConversationDrafts(
            if (standingOwner == from) to else standingOwner,
            standing,
            (stashed - from).let {
                if (moved == null) it else it + (to to moved)
            },
        )
    }

    override fun equals(other: Any?): Boolean =
        other is VrConversationDrafts &&
            standingOwner == other.standingOwner &&
            standing == other.standing &&
            stashed == other.stashed

    override fun hashCode(): Int =
        31 * (31 * (standingOwner?.hashCode() ?: 0) +
            standing.hashCode()) + stashed.hashCode()

    override fun toString(): String =
        "VrConversationDrafts(owner=$standingOwner, " +
            "standing=$standing, stashed=${stashed.size})"

    companion object {
        /** Exit VR / a fresh login: no draft stands. */
        val EMPTY: VrConversationDrafts =
            VrConversationDrafts()
    }
}
