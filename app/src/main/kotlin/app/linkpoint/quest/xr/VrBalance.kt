package app.linkpoint.quest.xr

import app.linkpoint.core.net.Incoming

/**
 * M6 parity, step 48 — the wearer's L$ balance (docs/M6-BALANCE.md).
 *
 * Pure Kotlin, no Android imports: the dataserver's
 * MoneyBalanceReply (Low 314) becomes a number the wearer can
 * read while in-world. The flat viewer shows it in its status
 * bar — "L$ 1234", "L$ —" while unknown — and asks for it once
 * per connect (the base's `ViewerSession` sends
 * MoneyBalanceRequest at connect, and `refreshBalance()` for a
 * manual refresh); this shell follows it exactly: the region
 * connect sends the request with the connect, a re-enter
 * re-requests, and the balance rides the flat status line.
 *
 * The record is one nullable integer: null until the first
 * successful reply lands. A failed reply changes nothing —
 * the flat viewer only sets its balance on success, and this
 * shell does the same, so a refused balance never wipes a
 * balance the wearer already saw. A MoneyBalanceReply that
 * carries a TransactionInfo block is a payment notice as well
 * as a balance answer (the base's `Money.kt` names the shape);
 * its balance field IS the new balance, so the notice updates
 * the number exactly like a plain answer — the notice itself
 * (who paid whom how much) is not surfaced: that is a later
 * chunk, and this model never invents it from the fields.
 *
 * The request + reply wire is the trunk's already — the
 * vendored `Messages.moneyBalanceRequest` (Low 313, reliable)
 * and the `Incoming.MoneyBalance` decode, byte-identical to
 * linkpoint-base's, so the shell carries no balance wire of
 * its own — no SEAM entry is owed. The trunk's decode is the
 * newer shape: it keeps the full TransactionInfo block (the
 * flat Android trunk's older decode drops it), which is what
 * lets a later payment-notice chunk read the fields without a
 * re-vendor.
 *
 * The manual refresh (M6 step 106 — docs/M6-BALANCE-REFRESH.md)
 * re-asks the balance from VR: the wearer taps BALANCE on the
 * chat view and the shell sends the same MoneyBalanceRequest the
 * connect sends — the base's `refreshBalance()`. The request
 * narrates itself on the chat view's status line ("ASKING
 * BALANCE...") until a successful reply lands — the balance is
 * fresh then, so the narration clears — or 30 s pass without
 * one, when the line names the miss ("NO ANSWER", the record
 * timeout's discipline, docs/M6-RECORD-TIMEOUT.md). A failed
 * reply answers nothing: the narration stands until the timeout,
 * the same as a reply that never comes. One refresh at a time:
 * a tap while one is out sends nothing — the button draws
 * dimmed while the request is outstanding, so the wearer sees
 * it is already asking.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * The wearer's L$ balance this login — null until the first
 * successful MoneyBalanceReply lands. An immutable value, so
 * one volatile write swaps the whole record (the profiles
 * discipline): the region scope writes it (the money-balance
 * listener) while the loop thread reads it (the status line),
 * and a fresh login starts unknown again — a new account is a
 * new balance.
 */
data class VrBalance(val balance: Int? = null) {
    // The balance never rides a toString (M6 step
    // 512).
    override fun toString(): String =
        "VrBalance(balance=${if (balance == null) null else "<redacted>"})"

    companion object {
        val EMPTY = VrBalance()
    }

    /**
     * Record [reply] — the balance lands only when the reply
     * says it succeeded: a failed reply leaves the record
     * untouched, so an unknown balance stays unknown and a
     * known balance stays known, never wiped by a refusal.
     * A payment notice (a reply carrying a TransactionInfo
     * block) updates the number the same way — its balance
     * field is the new balance — and the notice itself is not
     * kept: the model holds the balance only.
     */
    fun withReply(reply: Incoming.MoneyBalance): VrBalance =
        if (reply.success) copy(balance = reply.balance) else this

    /**
     * "L$ 1234" when the balance is known, "L$ —" while it is
     * not — the flat viewer's exact strings, so the wearer
     * reads the same balance in VR as on the flat viewer.
     * Zero is a balance, not an unknown: "L$ 0".
     */
    fun balanceText(): String = balance?.let { "L$ $it" } ?: "L$ —"
}

/** The chat view's status line while a manual balance refresh is out. */
const val BALANCE_STATUS_ASKING: String = "ASKING BALANCE..."

/** The chat view's status line when a manual balance refresh's reply never came — an error, the reply-failure name beside "NOT CONNECTED"'s send-failure name. */
const val BALANCE_STATUS_NO_ANSWER: String = "NO ANSWER"

/**
 * How long a manual balance refresh may narrate itself before the
 * line names the miss (M6 step 106): 30 s — the region connect's
 * handshake wait is the family's slow-grid bound, the same bound
 * the record timeout (M6 step 91) uses, and a dataserver round
 * trip for one balance answers well inside it when the grid is
 * answering at all.
 */
const val BALANCE_REFRESH_TIMEOUT_MS: Long = 30_000L

/**
 * The chat view's status line after a MoneyBalanceReply lands
 * while a manual refresh is out: the text and the error flag to
 * show. When a request is outstanding ([requestedAtMs], 0 meaning
 * none) and the reply succeeded — the balance is fresh now — and
 * the line still reads the asking narration
 * ([BALANCE_STATUS_ASKING] — or the aged-out
 * [BALANCE_STATUS_NO_ANSWER], the same request's narration when
 * the reply lands late), the narration clears — the flat status
 * line already shows the new balance — and the error flag clears
 * with it (a loading narration never carries an error, and a late
 * landing answers the timeout's claim). Anything else stands: a
 * failed reply answers nothing, so the narration stands until the
 * timeout; another status is a confirmation, an instruction or an
 * error the landing must not wipe; and with no request out, a
 * reply — the connect's own, a payment's, or one the simulator
 * sent unasked — is not this refresh's answer.
 */
fun balanceRefreshStatusAfterLanding(
    currentText: String,
    currentError: Boolean,
    requestedAtMs: Long,
    replySucceeded: Boolean,
): Pair<String, Boolean> =
    if (requestedAtMs > 0 && replySucceeded &&
        (currentText == BALANCE_STATUS_ASKING || currentText == BALANCE_STATUS_NO_ANSWER)
    ) {
        "" to false
    } else {
        currentText to currentError
    }

/**
 * Whether a manual balance refresh's clock has run out (M6
 * step 845, docs/M6-RECORD-TIMEOUT-NARRATION.md): the
 * record asks' rule ([recordRequestExpired]) on the balance
 * bound — judged on the clock alone, because any chat
 * status overwriting the asking narration used to leave the
 * clock standing and the BALANCE button dimmed forever.
 */
fun balanceRefreshExpired(requestedAtMs: Long, nowMs: Long): Boolean {
    if (requestedAtMs <= 0L) return false
    val ageMs = nowMs - requestedAtMs
    return ageMs < 0L || ageMs >= BALANCE_REFRESH_TIMEOUT_MS
}

/**
 * The chat view's status line when a manual balance refresh has
 * been out too long: the text and the error flag to show. When the
 * line still reads the asking narration ([BALANCE_STATUS_ASKING])
 * and the request went out ([requestedAtMs], 0 meaning no request
 * outstanding) at least [BALANCE_REFRESH_TIMEOUT_MS] ago
 * ([nowMs]), the line names the miss — [BALANCE_STATUS_NO_ANSWER],
 * an error — so the wearer stops waiting on a reply that is not
 * coming. Anything else stands: another status is a confirmation,
 * an instruction or an error the timeout must not wipe, and a
 * request still inside its window keeps narrating.
 */
fun balanceRefreshStatusAfterTimeout(
    currentText: String,
    currentError: Boolean,
    requestedAtMs: Long,
    nowMs: Long,
): Pair<String, Boolean> =
    if (balanceRefreshExpired(requestedAtMs, nowMs) &&
        currentText == BALANCE_STATUS_ASKING
    ) {
        BALANCE_STATUS_NO_ANSWER to true
    } else {
        currentText to currentError
    }
