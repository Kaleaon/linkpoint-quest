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
 * a payment. A notice whose destination is ourselves, from
 * someone else, is a received payment ("L$ 50 FROM Pyn");
 * a self-to-self notice reads as no notice at all. A
 * notice whose source is ourselves, to someone else, with
 * no pending payment behind it, is a payment we made
 * elsewhere (M6 step 145 — docs/M6-PAY-SENT.md): it reads
 * "PAID L$ 50 TO Pyn" on the flat status line, exactly
 * like one we made here, because from the wearer's side
 * of the books it is the same event. A notice between two
 * strangers is not ours — the balance still updates (the
 * step-48 record), the notice itself is not surfaced.
 *
 * Step 59 (docs/M6-PAY-GROUP.md) extends the same model
 * to a group gift: the region connect's `payGroup` sends
 * the identical request with only the DEST_GROUP flag bit
 * set (the base's `payGroup`), the pending payment carries
 * [PendingPayment.isGroup] so the confirmation line names
 * the group from the membership list, and the validation
 * runs with the group shape (no self check — a group id
 * is never the wearer). The match, the send-once rule and
 * the one-payment-at-a-time rule are unchanged.
 *
 * Step 107 (docs/M6-PAY-MEMO.md) adds the memo the
 * request already carried: the base's `payResident` takes
 * a description and the trunk's `moneyTransferRequest`
 * writes it (sanitized, `str1`), but the pay flow sent ""
 * — a gift arrived with no word attached. The profile pay
 * arm now types a memo after the amount (DONE on the
 * amount chains to the memo keyboard; DONE on an empty
 * memo sends none), and the second PAY tap sends amount +
 * memo. The confirmation match is unchanged (type +
 * destination + amount — the reply carries no description
 * to match on), and the memo is never shown on the
 * confirmation line: the grid's reply is the proof, the
 * memo was the wearer's own word.
 *
 * Step 108 (docs/M6-PAY-GROUP-MEMO.md) carries the same
 * memo to the group gift: the membership detail's pay arm
 * chains DONE on the group amount to the GROUP_PAY_MEMO
 * keyboard, and the second PAY tap sends amount + memo
 * through the region connect's `payGroup` (the same Low
 * 311 TRANS_GIFT wire with the DEST_GROUP flag, the
 * description filled in instead of empty). The memo model
 * is shared — [payMemoToSend] and the memoed
 * [payApplyLine] are the resident step's, unchanged — so
 * no new model function is owed here; the group arm is
 * the second caller of the same memo.
 *
 * Step 110 (docs/M6-OBJECT-PAYS-US.md) names an object
 * paying us: a MoneyBalanceReply of type OBJECT_PAYS
 * (5009 — the base's `MoneyTransactionType.OBJECT_PAYS`,
 * the official viewer's `lltransactiontypes.h` value)
 * carries an object id as its source, and the old
 * Received branch resolved every source through the
 * display-name cache, so a tip jar paying the wearer back
 * read "L$ 50 FROM Resident". The notice is now tagged
 * as an object payment at classification, and the flat
 * line names the object from the inspect cache when one
 * stands, falling back to "Object <first 8 hex>" (the
 * mute list's fallback discipline) — and the activity
 * asks the grid for the object's properties when no
 * cached name stands, so the line renames itself once
 * the reply lands, the friends-list discipline for
 * objects. No new wire: the properties request is the
 * inspector's own, and the reply merges into the same
 * cache the inspector reads.
 *
 * Step 111 (docs/M6-GROUP-DIVIDEND.md) names a group
 * dividend the same way: a MoneyBalanceReply of type
 * GROUP_DIVIDEND (6004 — the base's
 * `MoneyTransactionType.GROUP_DIVIDEND`) carries a group
 * id as its source, and the old Received branch resolved
 * it through the display-name cache too, so a dividend
 * from the wearer's group read "L$ 50 FROM Resident".
 * The notice is now tagged as a group dividend at
 * classification, and the flat line names it from the
 * group's name — the live membership first (a dividend
 * comes from a group the wearer belongs to, and the
 * membership list lands at login), the group-profile
 * cache second, "Group <first 8 hex>" when neither
 * names it — and the activity asks the dataserver for
 * the group's profile when no name stands anywhere, so
 * the line renames itself once the reply lands.
 *
 * Step 145 (docs/M6-PAY-SENT.md) surfaces the payments
 * the shell did not send: a settled MoneyBalanceReply
 * whose source is ourselves and whose destination is
 * someone else, with no pending payment behind it — a
 * gift from the flat viewer while in VR, a group-join
 * fee, group dues the grid deducted — reads "PAID L$
 * 50 TO Pyn" on the flat status line, the confirmation
 * line's own words, because the wearer needs to know
 * money left even when this viewer did not send it. The
 * destination's group flag rides the reply itself (the
 * TransactionInfo block's IsDestGroup bool, the base's
 * `MoneyTransaction.isDestGroup` — the vendored decode
 * read both group flags and dropped them; `Incoming
 * .MoneyBalance` now carries them, docs/SEAM.md), so a
 * group destination names the group and a resident
 * destination names the resident, and the activity asks
 * for whichever name is missing. A notice naming the
 * grid itself (the zero UUID — an upload, a teleport, a
 * tax), a zero amount, or a failed send stays silent:
 * nothing was paid to anyone the wearer knows.
 *
 * Step 146 (docs/M6-PAY-GRID.md) names the grid paying
 * us: a settled MoneyBalanceReply to us from the zero
 * UUID — a stipend, a Linden grant, a dwell bonus — is
 * the grid itself paying us (the base's `MoneyTransaction`
 * rule: a reply whose source and destination are both the
 * null id is a pure balance update, so a reply to us from
 * the null id is the grid paying us), and the null id
 * never resolves through the display-name cache, so until
 * now it read "L$ 50 FROM Resident". The notice is now
 * tagged as a grid payment at classification
 * ([PayNotice.Received.isGrid]) and the flat line reads
 * "L$ 50 FROM THE GRID" — the grid's own name for it —
 * without asking any name resolver for it (no
 * display-name lookup, no object-properties request, no
 * group-profile request: the zero UUID can never answer
 * any of them). The type does not decide it — any settled
 * notice to us from the zero UUID is the grid — and the
 * flag never stands with the object / dividend flags: a
 * zero source is neither an object id nor a group id.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The most digits a pay amount ever carries — 9 digits is under Int.MAX_VALUE. */
const val PAY_AMOUNT_MAX_LENGTH = 9

/**
 * The most characters a pay memo ever carries — the wire's
 * `str1` cap, the trunk's `MAX_DESCRIPTION_BYTES` (254).
 * The draft is trimmed to this as it is typed, so the memo
 * the wearer sees is the memo the grid gets — up to the
 * builder's own byte-level sanitize, which trims
 * whitespace and cuts multi-byte text at 254 bytes, so a
 * memo of 254 multi-byte characters may still arrive
 * shorter. The lure and friend-request messages (M6 steps
 * 79/80) use the same 254-char draft rule on their own
 * wires.
 */
const val PAY_MEMO_MAX_LENGTH = 254

/**
 * The memo a pay draft sends (M6 step 107): a blank draft
 * sends "" — no memo — and any other draft sends itself,
 * trimmed to [PAY_MEMO_MAX_LENGTH] as typed. There is no
 * default memo: unlike a lure ("Join me") or a friend
 * request ("Would you like to be my friend?"), a payment
 * has no flat-viewer default text, so an untouched memo
 * is an absent one, never an invented one. The trim is
 * the wire's own: the trunk's `sanitizeDescription`
 * trims the description before writing it, so the memo
 * the wearer sees on the apply line is the memo the grid
 * gets.
 */
fun payMemoToSend(draft: String): String = draft.trim().take(PAY_MEMO_MAX_LENGTH)

/**
 * The DEST_GROUP bit of MoneyTransferRequest's Flags byte —
 * the base's `TransactionFlags.DEST_GROUP`
 * (`core/money/Money.kt`): a group gift differs from a
 * resident gift *only* by this bit (the official viewer's
 * `give_money` packs `pack_transaction_flags(false,
 * is_group)`, and LibreMetaverse's GiveGroupMoney is Gift +
 * DestGroup). The trunk's `moneyTransferRequest` carries
 * the flags byte (default 0, the resident gift); the region
 * connect's `payGroup` passes this.
 */
const val TRANSACTION_FLAGS_DEST_GROUP = 2

/**
 * The OBJECT_PAYS type of MoneyBalanceReply's
 * TransactionInfo block — the base's
 * `MoneyTransactionType.OBJECT_PAYS`
 * (`core/money/Money.kt`), the official viewer's
 * `lltransactiontypes.h` value: the grid's notice that
 * an object paid us (a tip jar paying back, a vendor's
 * refund). The trunk's `PaymentValidator` carries only
 * the two types a viewer *sends* (GIFT 5001, PAY_OBJECT
 * 5008), so this receive-side type lives here beside
 * [TRANSACTION_FLAGS_DEST_GROUP] — the shell's own
 * constant, never a trunk change.
 */
const val TRANSACTION_TYPE_OBJECT_PAYS = 5009

/**
 * The GROUP_DIVIDEND type of MoneyBalanceReply's
 * TransactionInfo block — the base's
 * `MoneyTransactionType.GROUP_DIVIDEND`
 * (`core/money/Money.kt`), the official viewer's
 * `lltransactiontypes.h` value: the grid's notice that
 * a group paid the wearer a dividend (a share of the
 * group's income). Like [TRANSACTION_TYPE_OBJECT_PAYS]
 * it is a receive-side type only, so it lives here
 * beside it — the shell's own constant, never a trunk
 * change.
 */
const val TRANSACTION_TYPE_GROUP_DIVIDEND = 6004

/**
 * The name a zero-UUID source reads as on the pay line —
 * the grid itself (M6 step 146 — docs/M6-PAY-GRID.md): a
 * stipend, a Linden grant, a dwell bonus — the grid pays
 * us as the null id (the base's `MoneyTransaction` rule:
 * a reply whose source and destination are both the null
 * id is a pure balance update; a reply to us from the
 * null id is the grid paying us), and the null id never
 * resolves through the display-name cache, so the line
 * names the grid itself instead of reading "Resident".
 * There is no fallback chain here — the grid needs no
 * name resolution, so no resolver is ever asked for it.
 */
const val PAY_GRID_SOURCE_NAME = "THE GRID"

/**
 * The name a group-dividend source reads as when no
 * membership entry or group-profile name stands for it
 * — "Group <first 8 hex>", the object fallback's
 * discipline ([objectPaySourceName]) for groups, never
 * a UUID. The activity's pay line prefers the live
 * membership, then the group-profile cache, and falls
 * back to this.
 */
fun groupDividendSourceName(id: UUID): String = "Group ${id.toString().take(8)}"

/**
 * The name an object source reads as when no inspected
 * name stands for it — "Object <first 8 hex>", the mute
 * list's fallback discipline (docs/M6-MUTE-LIST.md),
 * never a UUID. The activity's pay line prefers the
 * inspect cache's name when one stands and falls back
 * to this.
 */
fun objectPaySourceName(id: UUID): String = "Object ${id.toString().take(8)}"

/**
 * One payment in flight — the destination and amount the
 * confirmation notice must match. The transaction id is
 * the grid's, never ours: the request carries no id the
 * reply could echo, so type + destination + amount is the
 * match (the base's `MoneyTransaction` carries the same
 * three fields for exactly this). [isGroup] says the
 * destination is a group (M6 step 59 — docs/M6-PAY-GROUP.md):
 * the match is the same either way, but the confirmation
 * line names a group from the membership list, never from
 * the display-name cache, so the notice carries it.
 */
data class PendingPayment(val destId: UUID, val amount: Int, val isGroup: Boolean = false) {
    // The payment amount never rides a toString
    // (M6 step 512).
    override fun toString(): String =
        "PendingPayment(destId=$destId, " +
            "amount=<redacted>, isGroup=$isGroup)"
}

/** What one MoneyBalanceReply means as a payment, if anything. */
sealed interface PayNotice {
    /** Our pending gift confirmed (the reply said it succeeded). */
    data class Confirmed(val destId: UUID, val amount: Int, val isGroup: Boolean = false) : PayNotice {
        // The payment amount never rides a toString
        // (M6 step 512).
        override fun toString(): String =
            "Confirmed(destId=$destId, amount=<redacted>, " +
                "isGroup=$isGroup)"
    }
    /** Our pending gift refused (the reply said it failed). */
    data class Failed(val destId: UUID, val amount: Int, val isGroup: Boolean = false) : PayNotice {
        // The payment amount never rides a toString
        // (M6 step 512).
        override fun toString(): String =
            "Failed(destId=$destId, amount=<redacted>, " +
                "isGroup=$isGroup)"
    }
    /** Someone else paid us — the source and the amount. [isObject] says the source is an object id (a type-5009 OBJECT_PAYS notice, M6 step 110 — docs/M6-OBJECT-PAYS-US.md), not a resident: the line names it from the object's name, never from the display-name cache. [isGroupDividend] says the source is a group id (a type-6004 GROUP_DIVIDEND notice, M6 step 111 — docs/M6-GROUP-DIVIDEND.md), not a resident: the line names it from the group's name, never from the display-name cache. [isGrid] says the source is the zero UUID — the grid itself paying us (a stipend, a Linden grant, a dwell bonus; M6 step 146 — docs/M6-PAY-GRID.md): the line reads "L$ 50 FROM THE GRID" and no name resolver is ever asked for it, because the zero UUID can never answer one. The three flags never stand together — one reply carries one source. */
    data class Received(val sourceId: UUID, val amount: Int, val isObject: Boolean = false, val isGroupDividend: Boolean = false, val isGrid: Boolean = false) : PayNotice {
        // The payment amount never rides a toString
        // (M6 step 512).
        override fun toString(): String =
            "Received(sourceId=$sourceId, amount=<redacted>, " +
                "isObject=$isObject, " +
                "isGroupDividend=$isGroupDividend, " +
                "isGrid=$isGrid)"
    }
    /** We paid someone else, and the shell did not send it (M6 step 145 — docs/M6-PAY-SENT.md): the destination and the amount. [isDestGroup] says the destination is a group id (the reply's own IsDestGroup flag, the base's `MoneyTransaction.isDestGroup`) — the line names it from the group's name, never from the display-name cache. A payment the shell sent matches the pending record first and reads Confirmed, never Sent; a payment from another viewer or session, an automatic deduction the grid reports (group dues, a join fee), or any other settled outgoing transfer with a real destination reads Sent. */
    data class Sent(val destId: UUID, val amount: Int, val isDestGroup: Boolean = false) : PayNotice {
        // The payment amount never rides a toString
        // (M6 step 512).
        override fun toString(): String =
            "Sent(destId=$destId, amount=<redacted>, " +
                "isDestGroup=$isDestGroup)"
    }
    /** No payment in this reply — a plain balance answer or someone else's money. */
    data object Other : PayNotice
}

/**
 * Validate a typed pay amount against the known balance
 * and the peer — the trunk's `PaymentValidator`, the flat
 * viewer's pay floater's rule, called with the resident
 * shape (isResident, no pay-price) by default: a blank draft is
 * EmptyAmount, a non-digit / zero / negative / decimal /
 * overflowing draft is InvalidAmount, an unknown balance
 * is BalanceUnavailable, more than the balance is
 * InsufficientBalance, and the peer being ourselves is
 * SelfTransferNotAllowed — in the validator's own order
 * (self first, then the amount, then the balance). Called
 * with isResident false for a group gift (M6 step 59 —
 * docs/M6-PAY-GROUP.md): the self check is skipped — a
 * group id is never the wearer — and no pay-price rules
 * apply, so the same amount / balance rules decide alone.
 */
fun validatePayAmount(
    raw: String,
    balance: Int?,
    targetId: UUID,
    selfId: UUID?,
    isResident: Boolean = true,
): PaymentValidationResult {
    val amount = PaymentValidator.parsePositiveAmount(raw)
    return PaymentValidator.validate(
        amount = amount,
        rawInputEmpty = raw.isBlank(),
        currentBalance = balance,
        isResident = isResident,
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
fun payApplyLine(amount: Int, displayName: String, memo: String = ""): String =
    if (memo.isBlank()) {
        "PAY L\$ $amount TO $displayName"
    } else {
        // The memo rides the apply line so the wearer sees
        // the whole payment before the second PAY tap sends
        // it — the profile status line truncates what does
        // not fit (the lure arm names its message the same
        // way), and the hyphen is the panel font's "-" (it
        // has no em-dash — the step-105 note). A blank memo
        // reads exactly as before, so the group-pay DONE —
        // which calls this with no memo — is untouched.
        "PAY L\$ $amount TO $displayName - $memo"
    }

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
 * notice of another type — is not ours. A received
 * payment of type OBJECT_PAYS (5009) is tagged as an
 * object payment ([PayNotice.Received.isObject]) — its
 * source is an object id, and the line names it from the
 * object's name, never from the display-name cache
 * (M6 step 110 — docs/M6-OBJECT-PAYS-US.md). A received
 * payment of type GROUP_DIVIDEND (6004) is tagged as a
 * group dividend ([PayNotice.Received.isGroupDividend])
 * — its source is a group id, and the line names it
 * from the group's name, never from the display-name
 * cache (M6 step 111 — docs/M6-GROUP-DIVIDEND.md). A
 * received payment from the zero UUID is tagged as a grid
 * payment ([PayNotice.Received.isGrid]) — its source is
 * the grid itself paying us (a stipend, a Linden grant, a
 * dwell bonus), and the line reads "L$ 50 FROM THE GRID"
 * (M6 step 146 — docs/M6-PAY-GRID.md). The type does not
 * decide the grid tag — any settled notice to us from the
 * zero UUID is the grid — and a zero source is neither an
 * object id nor a group id, so the grid tag never stands
 * with the object / dividend tags.
 * Every other received type keeps the resident rule: a
 * sale TO us (type 5000, the buyer a resident) still
 * reads as a received payment from that resident, and a
 * type-5008 notice to us still reads as one too.
 * A successful notice whose source is ourselves, to
 * someone else, with a real destination and a positive
 * amount, is a payment we sent elsewhere ([PayNotice.Sent],
 * M6 step 145 — docs/M6-PAY-SENT.md) — a gift from the
 * flat viewer, a join fee, group dues — and reads on the
 * flat line exactly like a confirmation; the destination's
 * group flag ([Incoming.MoneyBalance.isDestGroup]) decides
 * whether the line names a group or a resident. A notice
 * to the zero UUID, of zero amount, or failed, is not a
 * payment to anyone and stays silent; anything else — a
 * notice between two strangers, a self-to-self notice — is
 * not ours.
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
            PayNotice.Confirmed(pending.destId, pending.amount, pending.isGroup)
        } else {
            PayNotice.Failed(pending.destId, pending.amount, pending.isGroup)
        }
    }
    if (selfId != null && reply.success &&
        reply.destId == selfId && reply.sourceId != selfId
    ) {
        return PayNotice.Received(
            reply.sourceId,
            reply.amount,
            reply.transactionType == TRANSACTION_TYPE_OBJECT_PAYS &&
                reply.sourceId != UUID(0, 0),
            reply.transactionType == TRANSACTION_TYPE_GROUP_DIVIDEND &&
                reply.sourceId != UUID(0, 0),
            reply.sourceId == UUID(0, 0),
        )
    }
    // A settled payment we made that the shell did not send
    // (M6 step 145 — docs/M6-PAY-SENT.md): the source is us,
    // the destination is someone else, and the amount moved.
    // The pending match above already took the payments this
    // shell sent, so anything reaching here went out from
    // another viewer or session, or the grid deducted it
    // (group dues, a join fee). The guards are the ones that
    // keep the line true: the destination must be a real id
    // (charges the grid keeps — an upload, a teleport, a tax
    // — name the grid itself, the zero UUID, and read as no
    // payment to anyone), the amount must be positive (a
    // zero-amount notice moved nothing), and the reply must
    // have succeeded (a failed send from elsewhere is the
    // other viewer's news — the balance never moved, and
    // this shell has no pending record to fail). A
    // self-to-self notice still reads as no notice at all.
    if (selfId != null && reply.success &&
        reply.sourceId == selfId && reply.destId != selfId &&
        reply.destId != UUID(0, 0) && reply.amount > 0
    ) {
        return PayNotice.Sent(reply.destId, reply.amount, reply.isDestGroup)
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
 * A payment sent elsewhere names its destination the same
 * way a confirmation names its peer (M6 step 145) — a
 * group destination through [groupName] instead, so a
 * join fee reads "PAID L$ 50 TO Builders Guild", never
 * "PAID L$ 50 TO Resident".
 * A received payment from an object ([PayNotice.Received.isObject])
 * names it through [objectName] instead — the inspect
 * cache's name when one stands, "Object <first 8 hex>"
 * ([objectPaySourceName]) when none does — so a tip jar
 * paying the wearer back never reads as a resident. A
 * received payment that is a group dividend
 * ([PayNotice.Received.isGroupDividend]) names it
 * through [groupName] instead — the live membership,
 * then the group-profile cache, "Group <first 8 hex>"
 * ([groupDividendSourceName]) when neither names it —
 * so a dividend from the wearer's group never reads as
 * a resident either. A received payment from the grid
 * ([PayNotice.Received.isGrid]) names it
 * [PAY_GRID_SOURCE_NAME] — "THE GRID" — and none of the
 * resolvers is called for it: the zero UUID is not a
 * resident, not an object, and not a group, so no name
 * lookup can ever answer for it. The grid is checked
 * first, so a reply whose type and source disagree still
 * reads as the grid.
 */
fun payNoticeLine(
    notice: PayNotice,
    displayName: (UUID) -> String,
    objectName: (UUID) -> String = ::objectPaySourceName,
    groupName: (UUID) -> String = ::groupDividendSourceName,
): String? = when (notice) {
    is PayNotice.Confirmed -> "PAID L\$ ${notice.amount} TO ${displayName(notice.destId)}"
    is PayNotice.Failed -> "PAYMENT FAILED"
    is PayNotice.Received -> "L\$ ${notice.amount} FROM " +
        if (notice.isGrid) PAY_GRID_SOURCE_NAME
        else if (notice.isObject) objectName(notice.sourceId)
        else if (notice.isGroupDividend) groupName(notice.sourceId)
        else displayName(notice.sourceId)
    // A payment we made elsewhere reads exactly like one
    // we made here — "PAID L$ 50 TO Pyn" — because from
    // the wearer's side of the books it is the same event:
    // the money left, and the peer is who got it. A group
    // destination names the group through [groupName]
    // (the membership first, the group-profile cache
    // second, "Group <first 8 hex>" when neither names
    // it — the dividend's chain), never through the
    // display-name cache, which holds residents only.
    is PayNotice.Sent -> "PAID L\$ ${notice.amount} TO " +
        if (notice.isDestGroup) groupName(notice.destId)
        else displayName(notice.destId)
    PayNotice.Other -> null
}
