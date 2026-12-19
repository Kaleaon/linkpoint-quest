package app.linkpoint.quest.xr

import app.linkpoint.core.model.PaymentValidationResult
import app.linkpoint.core.model.PaymentValidator
import app.linkpoint.core.net.Incoming
import java.util.UUID

/**
 * M6 parity, step 95 — buy the object from the inspector
 * (docs/M6-OBJECT-BUY.md).
 *
 * Pure Kotlin, no Android imports: the inspector (steps
 * 81–84, 89–91) could tell the wearer what an object costs
 * and what kind of sale it is, but VR had no way to buy it —
 * the flat viewer's Buy button had no VR half. This step
 * closes it: the inspector gains a BUY button, the region
 * connect gains the ObjectBuy send, and the MoneyBalanceReply
 * confirms the purchase the pay flow's way.
 *
 * The wire is the trunk's already-vendored `Messages
 * .objectBuy` (reliable ObjectBuy, Low 102) — verified
 * field-for-field against Lumiya's `ObjectBuy.java`
 * PackPayload this step (the step-89 note's "unverified"
 * is now closed): AgentData AgentID / SessionID / GroupID /
 * CategoryID in that order, then one ObjectData block —
 * count 1, ObjectLocalID (U32), SaleType (U8), SalePrice
 * (S32) — 74 body bytes, Lumiya's CalcPayloadSize 78
 * counting the 4 header bytes the packet layer adds. No
 * trunk file changed, so no SEAM entry is owed. Lumiya
 * fills GroupID with the active group (zero when none) and
 * CategoryID with the inventory root folder; this shell
 * does the same (the activity passes both). Lumiya
 * zero-codes the message; the trunk never zero-codes any
 * message — `Circuit.send` rides `PacketCodec.encode`,
 * which clears the ZEROCODE flag — and the simulator
 * accepts un-zero-coded packets, the same as every other
 * message this shell sends, so the buy rides the same
 * path unchanged.
 *
 * The money-safety contract is the pay flow's (M6 step
 * 49): the request is sent exactly once, never retried —
 * a retry cannot tell a lost request from a lost
 * confirmation, and guessing wrong pays twice — and the
 * confirmation arrives asynchronously as a
 * MoneyBalanceReply carrying a TransactionInfo block. The
 * buy's type is OBJECT_SALE (5000): the base's
 * `MoneyTransactionType.OBJECT_SALE`, the type the grid
 * records when an object sells. The match is the pay
 * match's shape (type + destination + amount) plus the
 * source — a buy's destination is the seller, not a peer
 * we chose, so the source (ourselves) is what separates
 * our purchase from someone else buying the same owner's
 * object for the same price at the same moment. The type
 * is viewer-derived (the base's enum + the pay match's
 * shape — no base source in this workspace carries an
 * ObjectBuy confirmation, and the grid has never been
 * observed answering one here), so the match is pinned
 * in the harness and the step doc says so plainly.
 * One buy is in flight at a time — the confirmation
 * match needs it — and a buy in flight does not block a
 * gift (and a gift in flight does not block a buy): the
 * two matches key on different types (5000 vs 5001), so
 * they cannot confuse each other, and each reply is
 * classified for the buy first, then for the pay. The
 * seller's side needs no new code: a sale TO us (we sold
 * an object) arrives as type 5000 with ourselves as the
 * destination, which the pay classifier already reads as
 * a received payment ("L$ 250 FROM <buyer>").
 *
 * The local id is the current region's: the ObjectBuy
 * wire carries the object's LOCAL id, not its full id,
 * and local ids are region-scoped — a tap's local id
 * goes stale on a region crossing, and a buy to a stale
 * id would buy the wrong object. So the send resolves
 * the local id fresh from the live world snapshot
 * (`viewerSession.snapshotProvider`, the frame loop's
 * own source) by the object's full id at send time, and
 * refuses with "OBJECT GONE" when the snapshot no
 * longer carries it — the object left the region, or
 * the wearer crossed since the tap — sending nothing.
 *
 * The price is the grid's, never typed: the validation
 * is the trunk's `PaymentValidator` called with the
 * listing's price (the flat viewer's pay floater's rule,
 * vendored already) — the balance must be known and
 * cover the price, and our own object is refused
 * ("CANNOT BUY YOUR OWN": buying what we already own
 * moves money to ourselves for nothing). A L$ 0 listing
 * is a free object and sends with no balance at all —
 * the validator's amount rule would refuse a zero price,
 * but ObjectBuy is not a MoneyTransferRequest and the
 * base's transfer rule does not apply to it.
 *
 * The button is a two-tap arm (the delete / remove /
 * leave arms' shape): BUY arms it ("BUY L$ 250 — TAP
 * AGAIN" on the status line, the button lit and its
 * label carrying "?"), a second tap confirms and sends.
 * BACK, REFRESH, closing the inspector, or a fresh login
 * disarm it — a refresh re-asks the listing, so an armed
 * confirm must not outlive the listing it was armed on.
 * The arm carries the price it was armed at, and the send
 * uses that price — the entry's price cannot change between
 * the two taps anyway (only a refresh replaces the entry,
 * and a refresh tap disarms first), so the armed price is
 * the listing's price.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The grid's transaction type for an object sale (the base's `MoneyTransactionType.OBJECT_SALE`). */
const val TRANS_OBJECT_SALE: Int = 5000

/**
 * One purchase in flight — the object, its owner (the
 * sale's destination), the price, and the name as the
 * wearer saw it when they confirmed (the confirmation
 * line's name source — the inspector cache may have
 * moved on by the time the reply lands). The grid's
 * transaction id is the grid's, never ours: the request
 * carries no id the reply could echo, so type + source
 * + destination + amount is the match (the pay's
 * PendingPayment carries the same three fields for
 * exactly this).
 */
data class PendingBuy(
    val objectId: UUID,
    val ownerId: UUID,
    val amount: Int,
    val name: String,
) {
    // The bought object's name and amount never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "PendingBuy(objectId=$objectId, " +
            "ownerId=$ownerId, amount=<redacted>, " +
            "name=<redacted>)"
}

/** What one MoneyBalanceReply means as a purchase, if anything. */
sealed interface BuyNotice {
    /** Our pending purchase confirmed (the reply said it succeeded). */
    data class Confirmed(val objectId: UUID, val amount: Int, val name: String) : BuyNotice {
        // The confirmed purchase's name and amount
        // never ride a toString (M6 step 513).
        override fun toString(): String =
            "Confirmed(objectId=$objectId, " +
                "amount=<redacted>, name=<redacted>)"
    }
    /** Our pending purchase refused (the reply said it failed). */
    data class Failed(val objectId: UUID, val amount: Int, val name: String) : BuyNotice {
        // The refused purchase's name and amount
        // never ride a toString (M6 step 513).
        override fun toString(): String =
            "Failed(objectId=$objectId, " +
                "amount=<redacted>, name=<redacted>)"
    }
    /** No purchase in this reply — a plain balance answer, a gift, or someone else's money. */
    data object Other : BuyNotice
}

/**
 * What [reply] means as a purchase, against the one
 * [pending] purchase and our own id. A reply with no
 * TransactionInfo block (type 0 — the decode's default)
 * is a plain balance answer, never a purchase, even with
 * a purchase pending: the grid's balance answers carry
 * no block, so matching one would confirm a purchase
 * that never happened. A pending purchase matches on
 * type (OBJECT_SALE 5000), source (ourselves),
 * destination (the owner) and amount — success confirms
 * it, failure reports it. Otherwise the reply is not a
 * purchase of ours — including a sale TO us (ourselves
 * as the destination, someone else as the source), which
 * the pay classifier reads as a received payment.
 */
fun classifyBuyNotice(
    reply: Incoming.MoneyBalance,
    selfId: UUID?,
    pending: PendingBuy?,
): BuyNotice {
    if (reply.transactionType == 0) return BuyNotice.Other
    if (pending != null &&
        reply.transactionType == TRANS_OBJECT_SALE &&
        reply.sourceId == selfId &&
        reply.destId == pending.ownerId &&
        reply.amount == pending.amount
    ) {
        return if (reply.success) {
            BuyNotice.Confirmed(pending.objectId, pending.amount, pending.name)
        } else {
            BuyNotice.Failed(pending.objectId, pending.amount, pending.name)
        }
    }
    return BuyNotice.Other
}

/**
 * The flat status line's text for a classified purchase
 * notice — null when there is none to show. The
 * confirmation names the object the wearer bought (a
 * blank name reads "OBJECT", never a blank line); a
 * failed purchase names no object (the failure is the
 * news, and the balance is unchanged).
 */
fun buyNoticeLine(notice: BuyNotice): String? = when (notice) {
    is BuyNotice.Confirmed -> "BOUGHT ${notice.name.ifBlank { "OBJECT" }}"
    is BuyNotice.Failed -> "BUY FAILED"
    BuyNotice.Other -> null
}

/**
 * True exactly while [entry] carries a listing the
 * wearer can buy — the trunk's isForSale rule (saleType
 * in 1..3), the same rule the SALE line reads. A null
 * entry (no record yet, or a failed request) never
 * shows BUY, and neither does an undefined sale type —
 * an undefined code is not a listing, even with a price
 * on the wire.
 */
fun buyVisible(entry: ObjectInspectEntry?): Boolean =
    entry != null && entry.saleType in 1..3

/**
 * The BUY button's label for [entry] — "BUY L$ <price>",
 * or "BUY L$ <price>?" while [pendingPrice] stands (the
 * arm's price — the confirm's price, so the label never
 * promises a price the tap will not pay). Null when the
 * entry carries no listing: the button draws nothing
 * then, and REFRESH stays full width.
 */
fun buyLabel(entry: ObjectInspectEntry?, pendingPrice: Int?): String? {
    if (!buyVisible(entry)) return null
    val price = pendingPrice ?: entry!!.salePrice
    return if (pendingPrice != null) "BUY L$ $price?" else "BUY L$ $price"
}

/**
 * Validate the grid's price for [entry] against the
 * known balance and ourselves — the trunk's
 * `PaymentValidator`, the flat viewer's pay floater's
 * rule, called with the listing's price as the amount:
 * our own object is refused first (buying what we
 * already own moves money to ourselves for nothing),
 * a L$ 0 listing is a free object and valid with no
 * balance at all (ObjectBuy is not a
 * MoneyTransferRequest, so the transfer rule that
 * refuses a zero amount does not apply), and a priced
 * listing needs a known balance that covers the price.
 * A null entry is not a listing and is never validated
 * here — the button never shows for it.
 */
fun validateBuy(
    entry: ObjectInspectEntry,
    balance: Int?,
    selfId: UUID?,
): PaymentValidationResult {
    if (selfId != null && entry.ownerId == selfId) {
        return PaymentValidationResult.SelfTransferNotAllowed
    }
    if (entry.salePrice <= 0) return PaymentValidationResult.Valid(0)
    return PaymentValidator.validate(
        amount = entry.salePrice,
        rawInputEmpty = false,
        currentBalance = balance,
        isResident = true,
        targetId = entry.ownerId,
        selfId = selfId,
    )
}

/**
 * The refusal a buy validation reads as on the
 * inspector view's status line — null when the purchase
 * may be sent. Short, so it fits the panel's status
 * line: the balance a short purchase leaves behind is
 * the number that matters, not the sentence.
 */
fun buyRefusal(result: PaymentValidationResult): String? = when (result) {
    is PaymentValidationResult.Valid -> null
    PaymentValidationResult.BalanceUnavailable -> "BALANCE UNKNOWN"
    is PaymentValidationResult.InsufficientBalance -> "NOT ENOUGH L$ — HAVE ${result.available}"
    PaymentValidationResult.SelfTransferNotAllowed -> "CANNOT BUY YOUR OWN"
    // Unreachable for a purchase (no draft is ever typed,
    // and a free listing never reaches the validator),
    // mapped so the `when` stays exhaustive without
    // inventing a buy rule.
    PaymentValidationResult.EmptyAmount -> "NOT FOR SALE"
    PaymentValidationResult.InvalidAmount -> "NOT FOR SALE"
    PaymentValidationResult.CustomAmountHidden -> "NOT FOR SALE"
    PaymentValidationResult.ObjectNotPayable -> "NOT FOR SALE"
}

/** What a tap on the BUY button means while the buy arm is considered. */
sealed interface ObjectBuyTap {
    /** The arm is off — the tap is not a buy tap; unreachable while BUY shows, kept for the arm's shape. */
    object NotArmed : ObjectBuyTap
    /** First tap on this object — it is now pending; a second tap on it confirms. */
    data class FirstTap(val objectId: UUID, val price: Int) : ObjectBuyTap
    /** Second tap on the pending object — the activity sends the purchase at the armed price. */
    data class Confirm(val objectId: UUID, val price: Int) : ObjectBuyTap
}

/**
 * The buy arm: whether BUY is latched, and which object
 * id + price — if any — is waiting for its confirming
 * second tap. An immutable value; [EMPTY] is disarmed
 * with nothing pending, the fresh-login state. The BUY
 * button arms and pends in one tap (there is no separate
 * latch button, unlike the friends list's REMOVE): a
 * first tap arms it, a second tap on the same object
 * confirms at the armed price, a tap on a different
 * object re-targets it.
 */
data class ObjectBuyArm(
    val armed: Boolean = false,
    val pendingId: UUID? = null,
    val pendingPrice: Int? = null,
) {
    companion object {
        val EMPTY: ObjectBuyArm = ObjectBuyArm()
    }

    /** Drop the arm outright — closing the view, a fresh login, a refresh, a sent purchase. */
    fun disarm(): ObjectBuyArm = EMPTY

    /** Clear only the pending mark — BACK, or leaving the view. */
    fun clearPending(): ObjectBuyArm = copy(armed = false, pendingId = null, pendingPrice = null)

    /**
     * One tap on the BUY button: disarmed arms it and
     * pends this object at this price; the pending object
     * confirms on its second tap at the armed price; any
     * other object becomes the pending one. The confirm
     * carries the ARMED price, not the entry's current
     * one — the two cannot differ while the view is open
     * (only a refresh replaces the entry, and a refresh
     * tap disarms first), but the arm's price is the
     * contract either way.
     */
    fun tap(objectId: UUID, price: Int): Pair<ObjectBuyArm, ObjectBuyTap> =
        when {
            !armed -> copy(armed = true, pendingId = objectId, pendingPrice = price) to
                ObjectBuyTap.FirstTap(objectId, price)
            pendingId == objectId -> this to
                ObjectBuyTap.Confirm(objectId, pendingPrice ?: price)
            else -> copy(pendingId = objectId, pendingPrice = price) to
                ObjectBuyTap.FirstTap(objectId, price)
        }
}
