package app.linkpoint.quest.xr

import app.linkpoint.core.net.Incoming
import java.util.UUID
import kotlin.math.max

/**
 * M6 parity, step 29 — script dialogs (docs/M6-SCRIPT-DIALOG.md).
 *
 * Pure Kotlin, no Android imports: an object's llDialog /
 * llTextBox prompt becomes something the wearer can read and
 * answer while in-world. The region connect delivers the
 * vendored trunk's `Incoming.ScriptDialog` decode (Low 190)
 * to the queue here; the dialog view answers it.
 *
 * The shape follows linkpoint-base's PendingOffer.ScriptDialog
 * (base-seed ViewerSession.onScriptDialog): the dialog's
 * buttons travel as-is, the owner's name is the first + last
 * name the wire carries, and dismissing a dialog sends
 * nothing — the viewer's ignore path. Two shapes, one wire
 * rule each:
 *
 * - A button dialog (one or more buttons) is answered with
 *   ScriptDialogReply (Low 191): the button's index + label
 *   on the dialog's channel ([ScriptDialogAnswer]).
 * - A textbox dialog (zero buttons — the llTextBox shape, the
 *   base's rule) is answered by chatting the typed text on the
 *   dialog's channel, chatType 1 ([dialogTextToSend] + the
 *   region connect's `sendChat`) — never a ScriptDialogReply.
 *   A blank submission is a real action, not an ignore: the
 *   wire carries "true" (the base's Firestorm rule), so
 *   submitted-blank differs from dismissed.
 *
 * The queue is first-in-first-out: the panel shows the dialog
 * that arrived first, and answering or dismissing it shows
 * the next. The panel's button grid holds twelve buttons —
 * llDialog's own cap — so the model caps the queue's buttons
 * there; a longer list is a protocol violation the grid never
 * sends, and the panel and the model agree on the cap.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many dialogs the queue holds — the oldest drops when a ninth arrives. */
const val SCRIPT_DIALOG_MAX_QUEUED: Int = 8

/** How many buttons the panel's grid holds — llDialog's own cap. */
const val SCRIPT_DIALOG_MAX_BUTTONS: Int = 12

/**
 * One script dialog waiting for an answer. [seq] is the
 * arrival order (the activity's counter); [ownerName] is the
 * wire's first + last name joined, blank when the grid sent
 * none. [buttons] is the wire's list in wire order, capped
 * at [SCRIPT_DIALOG_MAX_BUTTONS] by the queue.
 */
data class ScriptDialogEntry(
    val objectId: UUID,
    val objectName: String,
    val ownerName: String,
    val message: String,
    val channel: Int,
    val buttons: List<String>,
    val seq: Long,
) {
    /** A dialog with no buttons is llTextBox's shape — answered by chatting on its channel. */
    val isTextBox: Boolean get() = buttons.isEmpty()

    /** The status line's one-liner: the object the dialog comes from, never an invented name. */
    fun describe(): String = objectName.ifBlank { "Object" }

    /**
     * The message and button labels never ride a toString
     * (M6 step 503): a script's prompt is user content
     * addressed to the wearer, and any log interpolating
     * the entry (or the queue holding it) must not leak
     * it. Ids, names, channel, button count and seq stay.
     */
    override fun toString(): String =
        "ScriptDialogEntry(objectId=$objectId, " +
            "objectName=$objectName, ownerName=$ownerName, " +
            "message=<redacted>, channel=$channel, " +
            "buttons=<redacted:${buttons.size}>, seq=$seq)"
}

/** A button answer: the dialog's object + channel, the button's index + label. */
data class ScriptDialogAnswer(
    val objectId: UUID,
    val channel: Int,
    val buttonIndex: Int,
    val label: String,
) {
    /** The chosen label never rides a toString (M6 step 503); ids stay. */
    override fun toString(): String =
        "ScriptDialogAnswer(objectId=$objectId, " +
            "channel=$channel, buttonIndex=$buttonIndex, " +
            "label=<redacted>)"
}

/**
 * The queued dialogs, oldest first. An immutable value: the
 * region scope writes it (the onScriptDialog listener) while
 * the loop thread reads it (the pixels provider), so one
 * volatile write swaps the whole queue — no torn reads. A
 * fresh login starts an empty queue (a new region is a new
 * conversation); a disconnect clears it with the session.
 */
data class VrScriptDialogs(
    val entries: List<ScriptDialogEntry> = emptyList(),
) {
    // The entries never ride a toString
    // (M6 step 534): the queue word nested
    // every dialog whole, object and
    // owner names included, though the
    // entry word hides its message.
    // The count stays.
    override fun toString(): String =
        "VrScriptDialogs(entries=<redacted:${entries.size}>)"

    companion object {
        val EMPTY = VrScriptDialogs()
    }

    /** The dialog the panel shows — the one that arrived first — or null when nothing waits. */
    val current: ScriptDialogEntry? get() = entries.firstOrNull()

    /** How many dialogs wait for an answer, the current one included. */
    val totalWaiting: Int get() = entries.size

    /**
     * Enqueues a dialog as decoded: the owner's name is the
     * first + last name joined (blank when the grid sent
     * none), the buttons capped at the panel's twelve. A ninth
     * dialog drops the oldest — the queue never grows past
     * [SCRIPT_DIALOG_MAX_QUEUED], and the drop is the oldest
     * unanswered dialog, never the current one's replacement
     * out from under the wearer (the current one is the
     * oldest, so it is the one that drops — the panel then
     * shows the next, and the status line says so).
     */
    fun add(incoming: Incoming.ScriptDialog, seq: Long): VrScriptDialogs {
        val owner = listOf(incoming.ownerFirstName, incoming.ownerLastName)
            .filter { it.isNotBlank() }.joinToString(" ")
        val entry = ScriptDialogEntry(
            objectId = incoming.objectId,
            objectName = incoming.objectName,
            ownerName = owner,
            message = incoming.message,
            channel = incoming.channel,
            buttons = incoming.buttons.take(SCRIPT_DIALOG_MAX_BUTTONS),
            seq = seq,
        )
        val kept = (entries + entry).takeLast(SCRIPT_DIALOG_MAX_QUEUED)
        return copy(entries = kept)
    }

    /**
     * Removes a dialog from the queue — answered or dismissed,
     * the same removal: the entry leaves, the next becomes
     * current. Removal is by [seq], so two dialogs from the
     * same object on the same channel never remove each other.
     * Removing an entry that is not queued changes nothing.
     */
    fun dismiss(entry: ScriptDialogEntry): VrScriptDialogs =
        copy(entries = entries.filterNot { it.seq == entry.seq })

    /**
     * Drops every queued dialog from one object — the mute
     * path (M6 step 35, docs/M6-MUTE.md): muting an object
     * silences the dialogs it already sent as well as the
     * ones it would send next. Entries from other objects
     * are untouched; dropping from an object with nothing
     * queued changes nothing.
     */
    fun withoutObject(objectId: UUID): VrScriptDialogs =
        copy(entries = entries.filterNot { it.objectId == objectId })

    /**
     * The button answer for a dialog's [buttonIndex] — the
     * button's label in wire order — or null when the index
     * names no button (a tap on an empty grid cell, or a stale
     * index after the queue moved). A null answer sends
     * nothing.
     */
    fun answerFor(entry: ScriptDialogEntry, buttonIndex: Int): ScriptDialogAnswer? {
        val label = entry.buttons.getOrNull(buttonIndex) ?: return null
        return ScriptDialogAnswer(entry.objectId, entry.channel, buttonIndex, label)
    }
}

/**
 * The text a textbox dialog sends on its channel: the typed
 * text as-is — or "true" when it is blank. A blank submission
 * is a real action (the script hears "true"), distinct from
 * dismissing the dialog, which sends nothing — the base's
 * Firestorm rule (base-seed ViewerSession
 * .maybeAutoAnswerScriptDialog).
 */
fun dialogTextToSend(text: String): String = if (text.isBlank()) "true" else text

/**
 * Word-wraps a dialog message to [maxChars] columns, keeping
 * the message's own line breaks: each '\n' segment wraps on
 * its own, an empty segment stays an empty line. A word longer
 * than the width hard-splits at the width — a long URL never
 * overflows the panel. [maxChars] clamps to at least 1; a
 * blank message wraps to one empty line, never to nothing, so
 * the renderer can draw its "—" for it.
 */
fun wrapDialogMessage(message: String, maxChars: Int): List<String> {
    val width = max(1, maxChars)
    val lines = mutableListOf<String>()
    for (rawPart in message.split('\n')) {
        val part = rawPart.removeSuffix("\r")
        if (part.isEmpty()) {
            lines += ""
            continue
        }
        var rest = part
        while (rest.length > width) {
            val cut = rest.lastIndexOf(' ', width)
            if (cut > 0) {
                lines += rest.substring(0, cut)
                rest = rest.substring(cut + 1).trimStart()
            } else {
                lines += rest.substring(0, width)
                rest = rest.substring(width)
            }
            if (rest.isEmpty()) break
        }
        if (rest.isNotEmpty()) lines += rest
    }
    return lines
}
