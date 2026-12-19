package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryItem
import app.linkpoint.core.net.ImDialog
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Outgoing
import java.util.UUID

/**
 * M6 parity, step 45 — give inventory items to another
 * resident from VR (docs/M6-INVENTORY.md).
 *
 * Pure Kotlin, no Android imports: the give arm for the
 * inventory view, the recipient list it opens, and the
 * send command the region connect carries. The flat viewer
 * has no give UI of its own — this is new UX, not a port —
 * but the wire is the grid's own inventory-offer shape:
 * an ImprovedInstantMessage, dialog 4
 * (`ImDialog.INVENTORY_OFFERED`), to the recipient, carrying
 * the item's name as the text and `[S8 assetType][UUID
 * itemId]` as the binary bucket — the same bucket the
 * incoming-offer log parses (`Messages
 * .parseInventoryOfferBucket`), and the same builder the
 * offer answers ride (`Messages.instantMessage`). The
 * vendored trunk already carries both (`Messages
 * .encodeInventoryOfferBucket` + `Messages.instantMessage`),
 * so no SEAM divergence rides this step.
 *
 * Giving is not destructive in the shell's hands: the
 * offer is an offer — the recipient accepts or declines
 * it in their own viewer, and the grid decides the
 * transfer. The shell never removes the item from its own
 * record on send: a copyable item stays, a no-copy item
 * leaves, and only the grid knows which — so after a
 * successful send the activity re-fetches the item's
 * folder and the merge lands the truth under the item's
 * real id (the copy step's `refetchInventoryFolder`, the
 * same reason). The worn / active / playing sets are not
 * touched by the give either: a copyable worn item stays
 * worn, a no-copy one leaves with its row when the
 * refetch lands, and a stale mark on a row that no longer
 * exists is invisible.
 *
 * GIVE arms the view; a tap on an item row then picks it
 * up ("PICK WHO GETS IT" on the status line, " (GIVE?)"
 * on the row itself) and opens the recipient picker; a
 * tap on a resident there sends the offer, and the
 * activity closes the picker. A tap on a folder in the
 * inventory view opens it and clears the picked mark, so
 * navigation never carries a live pick into another
 * folder. GIVE again disarms (the pick goes with it),
 * BACK clears the picked mark, and closing the view or a
 * fresh login disarms outright.
 *
 * The recipients are the nearby residents — the same
 * presence the nameplates and the radar read
 * (`ResidentPresence`, 32 m, nearest first, our own avatar
 * never listed). Friends elsewhere are not recipients
 * yet: giving is an in-world act, and the friends-list
 * give is a named follow-up. An unresolved name still
 * gives — the id is what the message carries — and the row
 * reads "Resident" until the lookup answers, never a UUID
 * fragment dressed up as a name.
 *
 * The model only arms and picks. The send lives on the
 * region connect (`RegionConnect.giveInventoryItem`), and
 * the local record takes no echo. Arming GIVE disarms the
 * delete, move, copy, rename and new-folder arms (and
 * arming any of those disarms the give arm) — the activity
 * enforces it — so a row tap is never both a give and
 * something else.
 *
 * Honesty rules, all harness-checked:
 * - A tap while disarmed is not a give tap at all — the
 *   activity routes it to the wear path, so the GIVE
 *   button is the only way into the arm.
 * - The pick is by item id, never by name: two items
 *   sharing a name are distinct gifts, and a rename
 *   between the pick and the resident tap never gives the
 *   wrong one.
 * - The offer carries the item's name as the text and its
 *   asset type + id in the bucket: a rename between the
 *   pick and the tap sends the current name, and the
 *   bucket — not the text — is what the recipient's viewer
 *   matches the item by.
 * - The recipient is picked by agent id, never by name:
 *   two residents sharing a display name are distinct
 *   recipients, and a name resolving between the pick and
 *   the tap never gives to the wrong one.
 * - Arming, picking and paging are one immutable value:
 *   the loop thread holds it in one var, so one write
 *   swaps the whole arm — no torn reads.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** What a tap on an item row means while the give arm is considered. */
sealed interface InventoryGiveTap {
    /** The arm is off — the tap is not a give tap; the activity tries the copy arm next. */
    object NotArmed : InventoryGiveTap
    /** First tap on this item — it is now picked; the recipient picker opens. */
    data class Picked(val itemId: UUID) : InventoryGiveTap
}

/**
 * The give arm: whether GIVE is latched, and which item
 * id — if any — is picked and waiting for its recipient.
 * An immutable value; [EMPTY] is disarmed with nothing
 * picked, the fresh-login state.
 */
data class InventoryGive(
    val armed: Boolean = false,
    val pendingId: UUID? = null,
) {
    companion object {
        val EMPTY: InventoryGive = InventoryGive()
    }

    /**
     * The GIVE button: latch the arm, or drop it — and
     * the picked mark goes with the arm either way, so a
     * re-arm never carries a stale pick.
     */
    fun toggleArmed(): InventoryGive =
        InventoryGive(armed = !armed, pendingId = null)

    /** Drop the arm outright — closing the view, a fresh login. */
    fun disarm(): InventoryGive = EMPTY

    /** Clear only the picked mark — BACK, or opening a folder. */
    fun clearPending(): InventoryGive = copy(pendingId = null)

    /**
     * One tap on an item row: disarmed is not a give tap;
     * any item becomes the picked one (a tap on a different
     * row re-targets the pick instead of giving the first
     * one — a slip of the hand can never give the wrong
     * item).
     */
    fun tap(itemId: UUID): Pair<InventoryGive, InventoryGiveTap> =
        when {
            !armed -> this to InventoryGiveTap.NotArmed
            else -> copy(pendingId = itemId) to InventoryGiveTap.Picked(itemId)
        }
}

/**
 * One recipient row in the give picker: the resident's
 * agent id — the message's `toId`, never a name — and the
 * row's label, already resolved for display.
 */
data class GiveRecipientRow(
    val agentId: UUID,
    val label: String,
) {
    // The recipient label never rides a
    // toString (M6 step 511).
    override fun toString(): String =
        "GiveRecipientRow(agentId=$agentId, label=<redacted>)"
}

/**
 * The give picker's recipients, from the presence: every
 * resident in range, nearest first — the presence already
 * sorts that way and already excludes our own avatar — so
 * the list is the wearer's neighbours, in the order the
 * radar shows them. A resident whose name the lookup has
 * not resolved yet still lists, as "Resident (N m)":
 * the id is what the offer carries, so the name is only
 * ever a label, never the address. The distance reads in
 * whole metres — a plate's exact centimetres are not a
 * picking aid. An empty or null presence lists nobody,
 * never a guessed resident.
 */
fun giveRecipients(presence: ResidentPresence?): List<GiveRecipientRow> {
    val residents = presence?.residents ?: return emptyList()
    return residents.map { resident ->
        val name = resident.displayName ?: NAMEPLATE_FALLBACK_TEXT
        GiveRecipientRow(resident.agentId, "$name (${resident.distanceM.toInt()} m)")
    }
}

/**
 * One inventory-item gift: the item, and the resident it
 * goes to. The offer is an ImprovedInstantMessage to the
 * recipient, dialog 4 (`ImDialog.INVENTORY_OFFERED`), with
 * the item's name as the text and `[S8 assetType][UUID
 * itemId]` as the binary bucket — the trunk's
 * `encodeInventoryOfferBucket`, the same bucket the
 * incoming-offer log parses. The session id is the
 * deterministic `imSessionId(agentId, toId)` the builder
 * supplies by default — the same session the recipient's
 * answer rides back on, so the simulator can match the
 * answer to this offer.
 */
data class InventoryGiveSend(
    val item: InventoryItem,
    val toId: UUID,
) {
    // The gifted item's name / description
    // never rides a toString (M6 step 511).
    override fun toString(): String =
        "InventoryGiveSend(itemId=${item.id}, " +
            "item=<redacted>, toId=$toId)"

    /** The ImprovedInstantMessage for this gift (reliable, dialog 4). */
    fun toOutgoing(agentId: UUID, sessionId: UUID, fromName: String): Outgoing =
        Messages.instantMessage(
            agentId, sessionId, fromName, toId, item.name,
            dialog = ImDialog.INVENTORY_OFFERED,
            binaryBucket = Messages.encodeInventoryOfferBucket(item.assetType, item.id),
        )
}
