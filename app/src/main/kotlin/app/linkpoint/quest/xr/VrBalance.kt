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
