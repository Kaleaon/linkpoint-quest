package app.linkpoint.quest.xr

import app.linkpoint.core.net.ImDialog
import app.linkpoint.core.net.Incoming
import java.util.UUID

/**
 * M6 parity, step 7 — typing notices as presence in the IM
 * thread view (docs/M6-CHAT.md, step 7).
 *
 * Pure Kotlin, no Android imports: the typing presence the
 * region connect fills from `Incoming.InstantMessage` dialogs
 * [ImDialog.TYPING_START] (41) / [ImDialog.TYPING_STOP] (42).
 * A typing notice is presence, not text — the step-3 log never
 * records one as a chat line (harness-checked there), and this
 * model never sends one: our own typing is not announced, only
 * theirs is shown. The wire already exists in the vendored
 * trunk (`Messages.parse` decodes ImprovedInstantMessage with
 * any dialog); this file is only the shell-side shape around
 * it, and the connect's `onTyping` listener is the delivery.
 *
 * What the wearer sees: the correspondent's row in the IM
 * thread list reads "Pyn (2): hello (typing)" while they type,
 * and the open thread shows "Pyn is typing..." on its status
 * line — presence where the conversation is, nowhere else. The
 * flat status line does not name it: a typing notice is not a
 * message, and the flat line names messages.
 *
 * Honesty rules, all harness-checked:
 * - Only dialogs 41 / 42 count. Any other dialog leaves the
 *   presence untouched — a group line, an offer, a 1:1 message
 *   is not a typing notice (a real 1:1 message clears the
 *   peer's typing instead, through [clearFor] — they sent the
 *   text, so the presence ends even when the simulator's stop
 *   notice never arrives).
 * - A notice from ourselves (fromAgentId == our id) is
 *   ignored: our own typing is never shown as someone else's.
 * - A start records the peer under the name the notice
 *   carries; a blank name reads as "Resident" — the same
 *   fallback the chat log and the nameplates use (docs/M6-CHAT
 *   .md, docs/M5-SOCIAL.md) — never a UUID fragment, never a
 *   name the grid did not give us. A later start carrying a
 *   real name upgrades a "Resident" entry; a blank name never
 *   overwrites a real one.
 * - A start refreshes the entry: a peer still typing re-sends
 *   the notice, and each one extends the presence. A stop
 *   clears it at once. A start with no stop expires after
 *   [TYPING_TIMEOUT_MS] — the peer's viewer may have crashed
 *   or the stop may be lost, and presence must not stick
 *   forever. The expiry is judged against the time the caller
 *   passes in, so the model stays pure and the harness can pin
 *   the boundary.
 * - The panel reads a pruned value: the activity prunes with
 *   the frame time before building the panel state, so the
 *   rasterizer only ever sees live entries. [isTyping] without
 *   a time is membership on that pruned value; [isTyping] with
 *   a time judges the expiry itself.
 *
 * NOT in this step: inventory offers, friendship offers. The
 * send half — announcing our own typing — landed as M6 step
 * 78 (docs/M6-TYPING-SEND.md): the region connect's
 * `sendTyping` / `sendSessionTyping` (dialog 41 / 42, the
 * literal text "typing"), announced while the VR keyboard is
 * open on an IM or group composer. Step 7's "typing in group
 * sessions (the grid's typing notices are 1:1)" was wrong for
 * the send side — the base carries `sendSessionTyping` beside
 * `sendTyping` — and the correction lives in that doc. First
 * run on a Quest is still owed.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * A typing notice stays live this long without a refresh,
 * then it expires — the stop notice is not guaranteed to
 * arrive, so presence must end on its own.
 */
const val TYPING_TIMEOUT_MS: Long = 15_000L

/** One peer typing: who, under what name, and when the last start notice arrived. */
data class TypingEntry(
    val peerId: UUID,
    val peerName: String,
    /** Wall-clock ms of the last TYPING_START for this peer; a repeat start refreshes it. */
    val seenAtMs: Long,
) {
    // M6 step 522: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "TypingEntry(peerId=$peerId, peerName=<redacted>, " +
            "seenAtMs=$seenAtMs)"
}

/**
 * The typing presence: which correspondents are typing right
 * now. Immutable value — every note returns the new presence,
 * so the activity can hold it in one volatile swap across the
 * region scope and the loop thread.
 */
data class VrTyping(
    val entries: Map<UUID, TypingEntry> = emptyMap(),
) {
    // M6 step 522: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "VrTyping(entries=<redacted:${entries.size}>)"

    /**
     * Whether this peer is typing — membership on a pruned
     * value (the activity prunes with the frame time before
     * the panel reads it). On an unpruned value this can still
     * name an expired entry; judge expiry with the timed
     * overload when the caller holds the clock.
     */
    fun isTyping(peerId: UUID): Boolean = entries.containsKey(peerId)

    /** Whether this peer is typing at [nowMs] — the entry stands and has not timed out. */
    fun isTyping(peerId: UUID, nowMs: Long): Boolean {
        val entry = entries[peerId] ?: return false
        return nowMs - entry.seenAtMs <= TYPING_TIMEOUT_MS
    }

    /**
     * "Pyn is typing..." for a peer typing at [nowMs], or null
     * when they are not typing (or the entry expired). The
     * panel draws it uppercased like every other line; the
     * model keeps the mixed-case form.
     */
    fun typingLine(peerId: UUID, nowMs: Long): String? {
        val entry = entries[peerId] ?: return null
        if (nowMs - entry.seenAtMs > TYPING_TIMEOUT_MS) return null
        return "${entry.peerName} is typing..."
    }

    /**
     * One incoming typing notice, from the decoded [Incoming
     * .InstantMessage]. Only dialogs [ImDialog.TYPING_START]
     * and [ImDialog.TYPING_STOP] count; anything else returns
     * this presence unchanged. A start records (or refreshes)
     * the peer; a stop clears them. A notice from ourselves
     * returns this presence unchanged — our own typing is
     * never shown. The peer is the sender: a typing notice
     * always comes from the one typing.
     */
    fun note(m: Incoming.InstantMessage, ownAgentId: UUID?, nowMs: Long): VrTyping {
        if (m.dialog != ImDialog.TYPING_START && m.dialog != ImDialog.TYPING_STOP) return this
        if (ownAgentId != null && m.fromAgentId == ownAgentId) return this
        val peerId = m.fromAgentId
        if (m.dialog == ImDialog.TYPING_STOP) {
            if (!entries.containsKey(peerId)) return this
            return copy(entries = entries - peerId)
        }
        val existing = entries[peerId]
        val peerName = when {
            m.fromName.isNotBlank() -> m.fromName
            existing != null -> existing.peerName
            else -> CHAT_FALLBACK_SENDER
        }
        return copy(entries = entries + (peerId to TypingEntry(peerId, peerName, nowMs)))
    }

    /**
     * The entries still live at [nowMs]; expired ones drop.
     * Returns this presence unchanged when nothing expired,
     * so a caller comparing snapshots sees no change.
     */
    fun prune(nowMs: Long): VrTyping {
        if (entries.values.none { nowMs - it.seenAtMs > TYPING_TIMEOUT_MS }) return this
        return copy(entries = entries.filterValues { nowMs - it.seenAtMs <= TYPING_TIMEOUT_MS })
    }

    /**
     * One peer's typing ended — their message arrived, so the
     * presence clears even when the simulator's stop notice
     * never arrives. Returns this presence unchanged when they
     * were not typing.
     */
    fun clearFor(peerId: UUID): VrTyping {
        if (!entries.containsKey(peerId)) return this
        return copy(entries = entries - peerId)
    }

    /** The presence emptied (a disconnect clears it — a new region is a new conversation). */
    fun clear(): VrTyping = EMPTY

    companion object {
        val EMPTY = VrTyping()
    }
}
