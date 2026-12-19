package app.linkpoint.quest.xr

import app.linkpoint.core.model.ObjectPayPrice
import app.linkpoint.core.model.PaymentValidationResult
import app.linkpoint.core.model.PaymentValidator
import app.linkpoint.core.net.Incoming
import java.util.UUID

/**
 * M6 step 109 — pay an object from the inspector.
 *
 * The grid's pay-price handshake, taken from the official
 * viewer (llfloaterpay.cpp): a RequestPayPrice (Low 161) on
 * the object returns a PayPriceReply (Low 162) with the
 * default price and the quick-pay buttons the object's owner
 * set. Paying then sends a money transfer of type
 * TRANS_PAY_OBJECT (5008) to the object itself, with the
 * description the root object's name. The wire shapes are
 * the vendored trunk's: [app.linkpoint.core.net.Messages]
 * builds the request, decodes the reply, and sends the
 * transfer — this file only names the shell's rules on top
 * of them.
 *
 * The two-tap money discipline is the shell's own: a preset
 * tap selects the amount, CUSTOM opens the keyboard, and
 * SEND confirms — the same arm as the profile and group
 * pays (docs/M6-PAY.md) and the object buy (docs/M6-OBJECT-BUY.md).
 * The official viewer's quick-pay buttons pay on one tap;
 * this shell does not.
 */

/**
 * A payment to an object that has been sent and is waiting
 * for the MoneyBalanceReply that confirms or fails it. The
 * name rides the record, like [PendingBuy]: the confirmation
 * reply carries no name, and the pending object is the one
 * the wearer saw.
 */
data class PendingObjectPayment(
    val objectId: UUID,
    val amount: Int,
    val name: String,
) {
    // The object name and payment amount never
    // ride a toString (M6 step 512).
    override fun toString(): String =
        "PendingObjectPayment(objectId=$objectId, " +
            "amount=<redacted>, name=<redacted>)"
}

/**
 * The verdict of a MoneyBalanceReply against a pending
 * object payment. A plain balance reply (type 0) is Other,
 * like the buy's [ObjectBuyNotice] and the profile pay's
 * [PayNotice]: it carries no verdict at all. A verdict
 * carries the pending payment's object, amount and name —
 * the buy's shape, so the line never needs the pending
 * record again (the listener clears it before the
 * UI-thread rewrite runs).
 */
sealed interface ObjectPayNotice {
    /** The balance moved for our payment: it landed. */
    data class Confirmed(val objectId: UUID, val amount: Int, val name: String) : ObjectPayNotice {
        // The object name and payment amount never
        // ride a toString (M6 step 512).
        override fun toString(): String =
            "Confirmed(objectId=$objectId, " +
                "amount=<redacted>, name=<redacted>)"
    }

    /** The balance moved the other way: it failed. */
    data class Failed(val objectId: UUID, val amount: Int, val name: String) : ObjectPayNotice {
        // The object name and payment amount never
        // ride a toString (M6 step 512).
        override fun toString(): String =
            "Failed(objectId=$objectId, amount=<redacted>, " +
                "name=<redacted>)"
    }

    /** Not a verdict on this payment. */
    data object Other : ObjectPayNotice
}

/**
 * Classifies a MoneyBalanceReply against a pending object
 * payment: the match is type 5008, source ourselves, dest
 * the object id, amount the sent amount — the buy's shape
 * (docs/M6-OBJECT-BUY.md), since the destination object is
 * shared. The source check is not the resident-pay match
 * (which only checks type + dest + amount): two residents
 * paying the same object the same amount would otherwise
 * cross.
 */
fun classifyObjectPayNotice(
    reply: Incoming.MoneyBalance,
    selfId: UUID?,
    pending: PendingObjectPayment?,
): ObjectPayNotice {
    if (reply.transactionType == 0 || pending == null || selfId == null) return ObjectPayNotice.Other
    return if (reply.transactionType == PaymentValidator.TRANS_PAY_OBJECT &&
        reply.sourceId == selfId && reply.destId == pending.objectId &&
        reply.amount == pending.amount
    ) {
        if (reply.success) {
            ObjectPayNotice.Confirmed(pending.objectId, pending.amount, pending.name)
        } else {
            ObjectPayNotice.Failed(pending.objectId, pending.amount, pending.name)
        }
    } else {
        ObjectPayNotice.Other
    }
}

/** The flat status line for a classified object-pay notice. */
fun objectPayNoticeLine(notice: ObjectPayNotice): String? = when (notice) {
    is ObjectPayNotice.Confirmed -> "PAID L$ ${notice.amount} TO ${notice.name.ifBlank { "OBJECT" }}"
    is ObjectPayNotice.Failed -> "PAYMENT FAILED"
    ObjectPayNotice.Other -> null
}

/** Whether the inspector's PAY band button shows: a pay price that can pay. */
fun payObjectVisible(payPrice: ObjectPayPrice?): Boolean = payPrice?.isPayable == true

/**
 * Validates an object payment through the trunk's
 * [PaymentValidator] with `isResident=false`: there is no
 * self-refusal for objects — the grid allows paying your
 * own object — and the pay-price rules (not payable,
 * custom hidden) ride the price the grid sent.
 */
fun validateObjectPay(
    amount: Int?,
    rawInputEmpty: Boolean,
    balance: Int?,
    objectId: UUID,
    selfId: UUID?,
    payPrice: ObjectPayPrice?,
    usingCustomInput: Boolean,
): PaymentValidationResult = PaymentValidator.validate(
    amount = amount,
    rawInputEmpty = rawInputEmpty,
    currentBalance = balance,
    isResident = false,
    targetId = objectId,
    selfId = selfId,
    payPrice = payPrice,
    usingCustomInput = usingCustomInput,
)

/** The inspector status line for a failed object-pay validation. */
fun objectPayRefusal(result: PaymentValidationResult): String? = when (result) {
    is PaymentValidationResult.Valid -> null
    PaymentValidationResult.EmptyAmount -> "ENTER AN AMOUNT"
    PaymentValidationResult.InvalidAmount -> "INVALID AMOUNT"
    PaymentValidationResult.BalanceUnavailable -> "BALANCE UNKNOWN"
    is PaymentValidationResult.InsufficientBalance -> "NOT ENOUGH L$ — HAVE ${result.available}"
    PaymentValidationResult.SelfTransferNotAllowed -> "NOT PAYABLE"
    PaymentValidationResult.ObjectNotPayable -> "NOT PAYABLE"
    PaymentValidationResult.CustomAmountHidden -> "CUSTOM HIDDEN"
}

/**
 * The amount a SEND would send: the selected preset wins
 * over the custom draft, which is parsed the same way the
 * profile pay parses its amount field.
 */
fun objectPayAmountToSend(selected: Int?, draft: String): Int? =
    selected ?: PaymentValidator.parsePositiveAmount(draft)

/** The apply line a selected amount shows on the pay view's status. */
fun objectPayApplyLine(amount: Int, name: String): String =
    "PAY L$ $amount TO ${name.ifBlank { "OBJECT" }}"

/**
 * Converts a PayPriceReply into the trunk's
 * [ObjectPayPrice]: the default price plus the quick-pay
 * buttons, in the order the grid sent them.
 */
fun objectPayPriceOf(reply: Incoming.PayPriceReply): ObjectPayPrice =
    ObjectPayPrice(reply.objectId, reply.defaultPayPrice, reply.buttons)
