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
 * (acceptOffer sends offer.questions whole) — unless the
 * wearer picks: step 159 (docs/M6-SCRIPT-QUESTION-PICK.md)
 * adds a per-permission picker over the same ScriptAnswerYes
 * wire, so a grant can carry a picked subset of the
 * requested set while GRANT keeps its all-or-nothing
 * meaning. The one permission worth reading twice is Debit
 * L$: it is money, and its label says so in the list.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many questions the queue holds — the oldest drops when a ninth arrives. */
const val SCRIPT_QUESTION_MAX_QUEUED: Int = 8

/**
 * The fifteen LSL permission bits in bit order, with their
 * corrected labels (see the file header — the vendored
 * trunk's table mislabels 0x100, 0x4000 and 0x8000 and
 * omits five bits outright). The single source of truth
 * for the labels: [ScriptQuestionEntry.permissionLabels]
 * and the per-permission picker both read it, so the
 * ASK view and the PICK view can never name a bit
 * differently.
 */
val SCRIPT_PERMISSION_BITS: List<Pair<Int, String>> = listOf(
    0x0002 to "Debit L$",
    0x0004 to "Take Controls",
    0x0008 to "Remap Controls",
    0x0010 to "Animate Avatar",
    0x0020 to "Attach to Avatar",
    0x0040 to "Release Ownership",
    0x0080 to "Change Links",
    0x0100 to "Change Joints",
    0x0200 to "Change Permissions",
    0x0400 to "Track Camera",
    0x0800 to "Control Camera",
    0x1000 to "Teleport",
    0x4000 to "Silent Estate Management",
    0x8000 to "Override Animations",
    0x10000 to "Return Objects",
)

/** The bit mask of every named permission bit — the table's union, for the unknown-bits test. */
val SCRIPT_PERMISSION_KNOWN_MASK: Int =
    SCRIPT_PERMISSION_BITS.fold(0) { acc, (bit, _) -> acc or bit }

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
        val out = SCRIPT_PERMISSION_BITS
            .filter { (bit, _) -> questions and bit != 0 }
            .map { (_, label) -> label }
        if (out.isEmpty()) return listOf("Script Permission (0x${questions.toString(16)})")
        return out
    }

    /** True when the request includes the money permission — the one worth reading twice. */
    val asksDebit: Boolean get() = questions and 0x0002 != 0

    /** The status line's one-liner: the object the request comes from, never an invented name. */
    fun describe(): String = objectName.ifBlank { "Object" }

    // The object and owner names never ride a
    // toString (M6 step 523); ids, bits and
    // order stay.
    override fun toString(): String =
        "ScriptQuestionEntry(taskId=$taskId, " +
            "itemId=$itemId, " +
            "objectName=<redacted>, " +
            "objectOwner=<redacted>, " +
            "questions=$questions, seq=$seq)"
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
    // The queued requests whole never ride a
    // toString (M6 step 523).
    override fun toString(): String =
        "VrScriptQuestions(entries=<redacted:${entries.size}>)"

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
     * The picked-grant answer for a request (M6 step 159,
     * docs/M6-SCRIPT-QUESTION-PICK.md): the picked subset
     * of the requested set, as the picker holds it. The
     * caller owns the mask — it must be a subset of the
     * request, which the picker's toggle + seed guarantee;
     * a mask the wearer never picked is GRANT's, never
     * this one's.
     */
    fun pickFor(entry: ScriptQuestionEntry, picked: Int): ScriptQuestionAnswer =
        ScriptQuestionAnswer(entry.taskId, entry.itemId, picked)

    /**
     * The deny answer for a request: zero permissions — a
     * reply, not silence, so the script hears the refusal.
     */
    fun denyFor(entry: ScriptQuestionEntry): ScriptQuestionAnswer =
        ScriptQuestionAnswer(entry.taskId, entry.itemId, 0)
}

/**
 * M6 parity, step 159 — the per-permission picker
 * (docs/M6-SCRIPT-QUESTION-PICK.md): GRANT is
 * all-or-nothing, the base's rule, but a wearer who wants
 * finer control picks the bits to grant and withholds the
 * rest. The draft seeds from the request's full set — the
 * wearer starts from what GRANT would do and removes
 * bits — and rides the same ScriptAnswerYes wire, so a
 * picked grant is a subset grant, never a different
 * message. An unnamed bit the grid asked for rides the
 * draft untouched: the picker can only toggle named bits,
 * so the wearer never silently drops (or grants) a
 * permission the view could not name.
 */

/** How many pick rows the panel shows — the permission paragraph's area, seven rows at 28 px pitch. */
const val SCRIPT_QUESTION_PICK_VISIBLE_ROWS: Int = 7

/** One line of the per-permission picker, in the request's bit order. */
sealed interface ScriptPermissionPickLine {
    /** One named requested permission — toggleable, [picked] while it stands in the draft. */
    data class Permission(val bit: Int, val label: String, val picked: Boolean) : ScriptPermissionPickLine
    /** The request's unnamed bits, collapsed to one dim line — never a hit, never toggled. */
    data class Unknown(val bits: List<Int>) : ScriptPermissionPickLine
}

/**
 * The requested bits the table does not name, ascending —
 * bit 0, the gap bits, anything above 0x10000. Empty for
 * an ordinary request; a request carrying one still grants
 * it through GRANT, and the picker shows it rather than
 * hiding it.
 */
fun unknownPermissionBits(questions: Int): List<Int> {
    val unknownMask = questions and SCRIPT_PERMISSION_KNOWN_MASK.inv()
    if (unknownMask == 0) return emptyList()
    val out = ArrayList<Int>()
    for (bit in 0..31) {
        if (unknownMask and (1 shl bit) != 0) out += bit
    }
    return out
}

/**
 * The unknown bits as one line, consecutive bits collapsed
 * to ranges — the powers table's idiom
 * ([unknownPowerBitsLabel]): "UNKNOWN PERMISSIONS: BIT
 * 21", "UNKNOWN PERMISSIONS: BITS 0, 13-15".
 */
fun unknownPermissionBitsLabel(bits: List<Int>): String {
    if (bits.isEmpty()) return ""
    val runs = mutableListOf<String>()
    var start = bits[0]
    var last = bits[0]
    for (bit in bits.drop(1)) {
        if (bit == last + 1) {
            last = bit
        } else {
            runs += if (start == last) "$start" else "$start-$last"
            start = bit
            last = bit
        }
    }
    runs += if (start == last) "$start" else "$start-$last"
    val noun = if (bits.size == 1) "BIT" else "BITS"
    return "UNKNOWN PERMISSIONS: $noun ${runs.joinToString(", ")}"
}

/**
 * The pick lines for one request under a draft mask: one
 * line per named requested bit, in bit order, carrying
 * whether the draft still holds it, plus one dim unknown
 * line when the request carries unnamed bits. A request
 * with no named bits and no unknown bits — questions 0 —
 * reads as no lines, and the panel says so ("NO
 * PERMISSIONS REQUESTED"), never as a dead picker.
 */
fun permissionPickLines(entry: ScriptQuestionEntry, picked: Int): List<ScriptPermissionPickLine> {
    val lines = ArrayList<ScriptPermissionPickLine>()
    for ((bit, label) in SCRIPT_PERMISSION_BITS) {
        if (entry.questions and bit != 0) {
            lines += ScriptPermissionPickLine.Permission(bit, label, picked and bit != 0)
        }
    }
    val unknown = unknownPermissionBits(entry.questions)
    if (unknown.isNotEmpty()) lines += ScriptPermissionPickLine.Unknown(unknown)
    return lines
}

/**
 * How many pages the pick lines need — the lines paged at
 * [SCRIPT_QUESTION_PICK_VISIBLE_ROWS], the unknown line
 * included. At least one page, even for an empty list —
 * the empty list is a page, not a broken panel.
 */
fun questionPickPageCount(lines: List<ScriptPermissionPickLine>): Int {
    val count = (lines.size + SCRIPT_QUESTION_PICK_VISIBLE_ROWS - 1) / SCRIPT_QUESTION_PICK_VISIBLE_ROWS
    return maxOf(count, 1)
}

/**
 * The lines on one page — the page clamped into range, so
 * a stale page (a view left open across a request that
 * shrank the list, or a tap racing a page turn) never
 * reads past the list. A negative page reads as the first,
 * one past the end as the last.
 */
fun questionPickPageRows(lines: List<ScriptPermissionPickLine>, page: Int): List<ScriptPermissionPickLine> {
    val count = questionPickPageCount(lines)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * SCRIPT_QUESTION_PICK_VISIBLE_ROWS
    val to = minOf(from + SCRIPT_QUESTION_PICK_VISIBLE_ROWS, lines.size)
    if (from >= lines.size) return emptyList()
    return lines.subList(from, to)
}

/**
 * Flips one bit in the picked mask — a bit the request
 * never asked for is never a pick, so a tap on it (or a
 * stale draft) changes nothing. An unnamed bit never
 * reaches this function: the picker never offers it as a
 * row.
 */
fun pickToggle(picked: Int, bit: Int, requested: Int): Int =
    if (requested and bit == 0) picked else picked xor bit

/** How many of the requested named bits the draft still holds. */
fun pickedPermissionCount(picked: Int, requested: Int): Int =
    SCRIPT_PERMISSION_BITS.count { (bit, _) -> requested and bit != 0 && picked and bit != 0 }

/** How many named bits the request carries — the picker's "OF m". */
fun requestedPermissionCount(requested: Int): Int =
    SCRIPT_PERMISSION_BITS.count { (bit, _) -> requested and bit != 0 }

/**
 * The refusal for an APPLY tap, or null when the draft
 * sends: nothing picked is a denial (DENY is the button
 * for it), and nothing withheld is a grant (GRANT is the
 * button for it). APPLY is only for a picked subset —
 * the middle ground, never either end.
 */
fun pickApplyRefusal(picked: Int, requested: Int): String? = when {
    picked == 0 -> "NOTHING PICKED — USE DENY"
    picked == requested -> "NOTHING WITHHELD — USE GRANT"
    else -> null
}

/** APPLY lights exactly while a picked subset stands — the roles editor's honest affordance. */
fun pickApplyLit(picked: Int, requested: Int): Boolean = pickApplyRefusal(picked, requested) == null

/**
 * The picker's title: "PICK PERMISSIONS", carrying the
 * picked count over the requested count — "PICK
 * PERMISSIONS (3 OF 5)" — and the page when there is more
 * than one, so a long list never reads as one page. The
 * count is the named bits only; unknown bits ride their
 * own line, never the title.
 */
fun questionPickTitle(pickedCount: Int, requestedCount: Int, page: Int, pageCount: Int): String {
    val paging = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "PICK PERMISSIONS ($pickedCount OF $requestedCount)$paging"
}

/** The picked-grant confirmation: "GRANTED 3 OF 5" on the view's status line. */
fun pickedGrantStatusLine(pickedCount: Int, requestedCount: Int): String =
    "GRANTED $pickedCount OF $requestedCount"
