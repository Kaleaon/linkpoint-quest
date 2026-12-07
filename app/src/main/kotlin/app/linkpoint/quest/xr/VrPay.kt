package app.linkpoint.quest.xr

import app.linkpoint.core.model.PaymentValidationResult
import app.linkpoint.core.model.PaymentValidator
import app.linkpoint.core.net.Incoming
import java.util.UUID

/**
 * M6 parity, step 49 — pay L$ to a resident from VR
 * (docs/M6-PAY.md).
 *
 * Pure Kotlin, no Android imports: the step-48 balance ("L$
 * 1234" on the flat status line) told the wearer what they
 * have, but VR had no way to spend it — no payment went out
 * and no payment notice was ever surfaced. This step closes
 * both gaps: the profile view gains a PAY button that sends
 * a resident gift (the base's `ViewerSession.payResident`:
 * MoneyTransferRequest, Low 311, TRANS_GIFT 5001), and the
 * MoneyBalanceReply's TransactionInfo block becomes a
 * payment line on the flat status line — the confirmation
 * of our own payment, and a notice when someone pays us
 * (the step-48 doc's owed "L$ 50 from Pyn").
 *
 * The validation is the trunk's `PaymentValidator` — the
 * flat viewer's pay floater's rule, vendored already — so
 * the wearer is refused before a byte is sent when the
 * amount is not a whole positive number, when the balance
 * is unknown, when it does not cover the amount, and when
 * the peer is ourselves. The wire itself follows the base
 * exactly: `transferMoney` refuses only a non-positive
 * amount and a null destination, and paying yourself is
 * NOT refused at the wire — the protocol allows it and the
 * grid just moves the money back — so the connect's
 * `payResident` mirrors that (false, sending nothing, for
 * a non-positive amount or a null destination) and the
 * self-refusal lives in the UI validation only.
 *
 * Confirmation is asynchronous (the base's money-safety
 * contract: the request is sent exactly once, never
 * retried — a retry cannot tell a lost request from a lost
 * confirmation, and guessing wrong pays twice): the grid
 * answers with a MoneyBalanceReply carrying a
 * TransactionInfo block, and [classifyPayNotice] matches
 * it to the one pending payment by type + destination +
 * amount. One payment is in flight at a time — the PAY
 * button refuses a second send while one waits — so the
 * match is the confirmation, never a guess. A failed
 * notice (success false) reports "PAYMENT FAILED" and the
 * balance is unchanged, exactly as the base promises.
 *
 * A notice is only ever classified when the reply carries
 * a TransactionInfo block: the trunk's decode defaults the
 * type to 0 when the block is absent (step 48's harness
 * pins that), so type 0 is a plain balance answer, never
 * a payment. A notice to someone else, or with no pending
 * payment behind it, is not ours — the balance still
 * updates (the step-48 record), the notice itself is not
 * surfaced. A notice whose destination is ourselves, from
 * someone else, is a received payment ("L$ 50 FROM Pyn");
 * a self-to-self notice reads as no notice at all.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The most digits a pay amount ever carries — 9 digits is under Int.MAX_VALUE. */
const val PAY_AMOUNT_MAX_LENGTH = 9

/**
 * One payment in flight — the destination and amount the
 * confirmation notice must match. The transaction id is
 * the grid's, never ours: the request carries no id the
 * reply could echo, so type + destination + amount is the
 * match (the base's `MoneyTransaction` carries the same
 * three fields for exactly this).
 */
data class PendingPayment(val destId: UUID, val amount: Int)

/** What one MoneyBalanceReply means as a payment, if anything. */
sealed interface PayNotice {
    /** Our pending gift confirmed (the reply said it succeeded). */
    data class Confirmed(val destId: UUID, val amount: Int) : PayNotice
    /** Our pending gift refused (the reply said it failed). */
    data class Failed(val destId: UUID, val amount: Int) : PayNotice
    /** Someone else paid us — the source and the amount. */
    data class Received(val sourceId: UUID, val amount: Int) : PayNotice
    /** No payment in this reply — a plain balance answer or someone else's money. */
    data object Other : PayNotice
}

/**
 * Validate a typed pay amount against the known balance
 * and the peer — the trunk's `PaymentValidator`, the flat
 * viewer's pay floater's rule, called with the resident
 * shape (isResident, no pay-price): a blank draft is
 * EmptyAmount, a non-digit / zero / negative / decimal /
 * overflowing draft is InvalidAmount, an unknown balance
 * is BalanceUnavailable, more than the balance is
 * InsufficientBalance, and the peer being ourselves is
 * SelfTransferNotAllowed — in the validator's own order
 * (self first, then the amount, then the balance).
 */
fun validatePayAmount(
    raw: String,
    balance: Int?,
    targetId: UUID,
    selfId: UUID?,
): PaymentValidationResult {
    val amount = PaymentValidator.parsePositiveAmount(raw)
    return PaymentValidator.validate(
        amount = amount,
        rawInputEmpty = raw.isBlank(),
        currentBalance = balance,
        isResident = true,
        targetId = targetId,
        selfId = selfId,
    )
}

/**
 * The refusal a validation result reads as on the profile
 * view's status line — null when the amount may be sent.
 * Short, so it fits the panel's status line: the balance
 * a short payment leaves behind is the number that
 * matters, not the sentence.
 */
fun payRefusal(result: PaymentValidationResult): String? = when (result) {
    is PaymentValidationResult.Valid -> null
    PaymentValidationResult.EmptyAmount -> "ENTER AN AMOUNT"
    PaymentValidationResult.InvalidAmount -> "INVALID AMOUNT"
    PaymentValidationResult.BalanceUnavailable -> "BALANCE UNKNOWN"
    is PaymentValidationResult.InsufficientBalance -> "NOT ENOUGH L\$ — HAVE ${result.available}"
    PaymentValidationResult.SelfTransferNotAllowed -> "CANNOT PAY YOURSELF"
    // Unreachable for a resident gift (no pay-price ever
    // rides this validation), mapped so the `when` stays
    // exhaustive without inventing a resident rule.
    PaymentValidationResult.CustomAmountHidden -> "NOT PAYABLE"
    PaymentValidationResult.ObjectNotPayable -> "NOT PAYABLE"
}

/** "PAY L$ 50 TO Pyn" — the apply prompt DONE leaves standing on the profile view. */
fun payApplyLine(amount: Int, displayName: String): String = "PAY L\$ $amount TO $displayName"

/**
 * What [reply] means as a payment, against the one
 * [pending] payment and our own id. A reply with no
 * TransactionInfo block (type 0 — the decode's default)
 * is a plain balance answer, never a payment, even with
 * a payment pending: the grid's balance answers carry no
 * block, so matching one would confirm a payment that
 * never happened. A pending gift matches on type
 * (TRANS_GIFT), destination and amount — success
 * confirms it, failure reports it. Otherwise a
 * successful notice whose destination is ourselves, from
 * someone else, is a received payment; anything else —
 * a notice to someone else, a self-to-self notice, a
 * notice of another type — is not ours.
 */
fun classifyPayNotice(
    reply: Incoming.MoneyBalance,
    selfId: UUID?,
    pending: PendingPayment?,
): PayNotice {
    if (reply.transactionType == 0) return PayNotice.Other
    if (pending != null &&
        reply.transactionType == PaymentValidator.TRANS_GIFT &&
        reply.destId == pending.destId &&
        reply.amount == pending.amount
    ) {
        return if (reply.success) {
            PayNotice.Confirmed(pending.destId, pending.amount)
        } else {
            PayNotice.Failed(pending.destId, pending.amount)
        }
    }
    if (selfId != null && reply.success &&
        reply.destId == selfId && reply.sourceId != selfId
    ) {
        return PayNotice.Received(reply.sourceId, reply.amount)
    }
    return PayNotice.Other
}

/**
 * The flat status line's text for a classified notice —
 * null when there is none to show. [displayName] resolves
 * the id the line names ("Resident" while unresolved —
 * the friends-list discipline, never a UUID). The
 * confirmation names the peer the wearer paid; a received
 * payment names the payer; a failed payment names no one
 * (the failure is the news, and the balance is unchanged).
 */
fun payNoticeLine(notice: PayNotice, displayName: (UUID) -> String): String? = when (notice) {
    is PayNotice.Confirmed -> "PAID L\$ ${notice.amount} TO ${displayName(notice.destId)}"
    is PayNotice.Failed -> "PAYMENT FAILED"
    is PayNotice.Received -> "L\$ ${notice.amount} FROM ${displayName(notice.sourceId)}"
    PayNotice.Other -> null
}
