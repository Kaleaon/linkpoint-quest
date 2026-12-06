package app.linkpoint.quest.xr

import app.linkpoint.core.net.Incoming
import java.util.UUID

/**
 * M6 parity, step 30 — script permission requests
 * (docs/M6-SCRIPT-QUESTION.md).
 *
 * Pure Kotlin, no Android imports: an object's
 * llRequestPermissions prompt becomes something the wearer
 * can read and answer while in-world. The region connect
 * delivers the vendored trunk's `Incoming.ScriptQuestion`
 * decode (Low 188) to the queue here; the question view
 * answers it.
 *
 * The shape follows linkpoint-base's PendingOffer
 * .ScriptPermissions (base-seed ViewerSession
 * .onScriptQuestion + acceptOffer / declineOffer): the
 * request becomes a pending offer the shell presents for a
 * grant/deny answer, and BOTH answers ride ScriptAnswerYes
 * (Low 189) — a grant carries the requested permission bits,
 * a denial carries none. Denial is a reply, not silence:
 * the script's run_time_permissions event fires with zero
 * permissions, and the script knows it was refused instead
 * of waiting forever. The shell never answers on its own
 * and never auto-grants: every permission the wearer gives
 * is a tap they made, on the view, while in-world.
 *
 * The permission labels are LSL's PERMISSION_* constants
 * (base-seed `ScriptPermission`: DEBIT 0x2, TAKE_CONTROLS
 * 0x4, REMAP_CONTROLS 0x8, TRIGGER_ANIMATION 0x10, ATTACH
 * 0x20, RELEASE_OWNERSHIP 0x40, CHANGE_LINKS 0x80,
 * CHANGE_JOINTS 0x100, CHANGE_PERMISSIONS 0x200,
 * TRACK_CAMERA 0x400, CONTROL_CAMERA 0x800, TELEPORT
 * 0x1000, plus the three the base does not name:
 * SILENT_ESTATE_MANAGEMENT 0x4000,
 * OVERRIDE_ANIMATIONS 0x8000, RETURN_OBJECTS 0x10000).
 * The vendored trunk's `ScriptPermissionPrompt
 * .permissionLabels` (Models.kt) is NOT used here: it
 * mislabels 0x100 as "Change Links" (that is Change Joints;
 * Change Links is 0x80), calls 0x4000 "Override Animations"
 * (that is Silent Estate Management) and 0x8000 "Return
 * Objects" (that is Override Animations), and omits 0x8,
 * 0x40, 0x80, 0x200 and 0x10000 outright — the correction
 * lives in docs/M6-SCRIPT-QUESTION.md, and the vendored
 * trunk files stay byte-identical to their pins.
 *
 * The queue is first-in-first-out, like the dialog queue:
 * the panel shows the request that arrived first, and
 * granting or denying it shows the next. A grant is
 * all-or-nothing — the full requested set, the base's rule
 * (acceptOffer sends offer.questions whole); there is no
 * per-permission picker yet, and the view says so by
 * listing every requested permission before the two
 * buttons. The one permission worth reading twice is Debit
 * L$: it is money, and its label says so in the list.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many questions the queue holds — the oldest drops when a ninth arrives. */
const val SCRIPT_QUESTION_MAX_QUEUED: Int = 8

/**
 * One script permission request waiting for an answer.
 * [seq] is the arrival order (the activity's counter);
 * [objectOwner] is the wire's owner string as the grid
 * sent it, blank when it sent none. [questions] is the
 * requested permission bit field, as-is — the grant
 * answer carries it whole.
 */
data class ScriptQuestionEntry(
    val taskId: UUID,
    val itemId: UUID,
    val objectName: String,
    val objectOwner: String,
    val questions: Int,
    val seq: Long,
) {
    /**
     * The requested permissions as readable labels, in
     * LSL's bit order — the full fifteen, corrected where
     * the trunk's table is wrong (see the file header). A
     * request with no recognised bit reads as one fallback
     * line naming the raw value, never as an empty list,
     * so the wearer always sees what was asked.
     */
    val permissionLabels: List<String> get() {
        val out = ArrayList<String>()
        if (questions and 0x0002 != 0) out += "Debit L$"
        if (questions and 0x0004 != 0) out += "Take Controls"
        if (questions and 0x0008 != 0) out += "Remap Controls"
        if (questions and 0x0010 != 0) out += "Animate Avatar"
        if (questions and 0x0020 != 0) out += "Attach to Avatar"
        if (questions and 0x0040 != 0) out += "Release Ownership"
        if (questions and 0x0080 != 0) out += "Change Links"
        if (questions and 0x0100 != 0) out += "Change Joints"
        if (questions and 0x0200 != 0) out += "Change Permissions"
        if (questions and 0x0400 != 0) out += "Track Camera"
        if (questions and 0x0800 != 0) out += "Control Camera"
        if (questions and 0x1000 != 0) out += "Teleport"
        if (questions and 0x4000 != 0) out += "Silent Estate Management"
        if (questions and 0x8000 != 0) out += "Override Animations"
        if (questions and 0x10000 != 0) out += "Return Objects"
        if (out.isEmpty()) out += "Script Permission (0x${questions.toString(16)})"
        return out
    }

    /** True when the request includes the money permission — the one worth reading twice. */
    val asksDebit: Boolean get() = questions and 0x0002 != 0

    /** The status line's one-liner: the object the request comes from, never an invented name. */
    fun describe(): String = objectName.ifBlank { "Object" }
}

/**
 * A grant/deny answer: the request's task + item ids, and
 * the permission bits granted — the full requested set for
 * a grant, zero for a denial. Both ride ScriptAnswerYes
 * (Low 189); a denial is a reply carrying no permissions,
 * never silence.
 */
data class ScriptQuestionAnswer(
    val taskId: UUID,
    val itemId: UUID,
    val questions: Int,
)

/**
 * The queued permission requests, oldest first. An
 * immutable value: the region scope writes it (the
 * onScriptQuestion listener) while the loop thread reads
 * it (the pixels provider), so one volatile write swaps
 * the whole queue — no torn reads. A fresh login starts
 * an empty queue (a new region is a new conversation); a
 * disconnect clears it with the session.
 */
data class VrScriptQuestions(
    val entries: List<ScriptQuestionEntry> = emptyList(),
) {
    companion object {
        val EMPTY = VrScriptQuestions()
    }

    /** The request the panel shows — the one that arrived first — or null when nothing waits. */
    val current: ScriptQuestionEntry? get() = entries.firstOrNull()

    /** How many requests wait for an answer, the current one included. */
    val totalWaiting: Int get() = entries.size

    /**
     * Enqueues a request as decoded. A ninth request drops
     * the oldest — the queue never grows past
     * [SCRIPT_QUESTION_MAX_QUEUED], and the drop is the
     * oldest unanswered request, never the current one's
     * replacement out from under the wearer (the current
     * one is the oldest, so it is the one that drops — the
     * panel then shows the next, and the status line says
     * so).
     */
    fun add(incoming: Incoming.ScriptQuestion, seq: Long): VrScriptQuestions {
        val entry = ScriptQuestionEntry(
            taskId = incoming.taskId,
            itemId = incoming.itemId,
            objectName = incoming.objectName,
            objectOwner = incoming.objectOwner,
            questions = incoming.questions,
            seq = seq,
        )
        val kept = (entries + entry).takeLast(SCRIPT_QUESTION_MAX_QUEUED)
        return copy(entries = kept)
    }

    /**
     * Removes a request from the queue — granted or denied,
     * the same removal: the entry leaves, the next becomes
     * current. Removal is by [seq], so two requests from
     * the same object never remove each other. Removing an
     * entry that is not queued changes nothing.
     */
    fun dismiss(entry: ScriptQuestionEntry): VrScriptQuestions =
        copy(entries = entries.filterNot { it.seq == entry.seq })

    /**
     * Drops every queued request from one object — the mute
     * path (M6 step 35, docs/M6-MUTE.md): muting an object
     * silences the requests it already sent as well as the
     * ones it would send next. A request's object id is its
     * `taskId`. Entries from other objects are untouched;
     * dropping from an object with nothing queued changes
     * nothing.
     */
    fun withoutObject(objectId: UUID): VrScriptQuestions =
        copy(entries = entries.filterNot { it.taskId == objectId })

    /**
     * The grant answer for a request: the full requested
     * permission set, the base's all-or-nothing rule.
     */
    fun grantFor(entry: ScriptQuestionEntry): ScriptQuestionAnswer =
        ScriptQuestionAnswer(entry.taskId, entry.itemId, entry.questions)

    /**
     * The deny answer for a request: zero permissions — a
     * reply, not silence, so the script hears the refusal.
     */
    fun denyFor(entry: ScriptQuestionEntry): ScriptQuestionAnswer =
        ScriptQuestionAnswer(entry.taskId, entry.itemId, 0)
}
