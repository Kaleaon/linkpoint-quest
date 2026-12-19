package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryItem
import app.linkpoint.core.net.Incoming
import java.util.UUID

/**
 * M6 parity, step 16 — wearing clothing / body parts from
 * the inventory view (docs/M6-INVENTORY.md, step 16).
 *
 * Pure Kotlin, no Android imports: the clothing / body-part
 * half of what the wearer wears. The dataserver reports the
 * full worn set with AgentWearablesUpdate (Low 382 — the
 * inbound parse ported from linkpoint-base into the vendored
 * trunk this step), and the shell reports a changed set back
 * with AgentIsNowWearing (Low 383 — the trunk's
 * [Messages.agentIsNowWearing], already vendored): the full
 * set, every time, never a delta. A tap on a clothing /
 * body-part row toggles that item in the set and sends the
 * whole set; the grid's echo — an AgentWearablesUpdate with
 * a higher serial — replaces the local record wholesale,
 * so the row marks follow the grid, not the tap.
 *
 * The serial is the template's stated ordering: a serial
 * that does not increase is an out-of-order copy and is
 * dropped (the base's OwnAppearance doc says the same). The
 * first update applies whatever its serial — the model
 * starts at -1, below every real serial — and a later
 * update with the same serial is a re-delivery, not a
 * change. The local toggles never touch the serial: they
 * are the outfit the next send carries, and the echo that
 * answers it carries the new serial.
 *
 * The wearable slot comes from the inventory item itself:
 * [InventoryItem.wearableType] reads the slot from the
 * item's flags byte, but only when the asset type is
 * clothing (5) or body part (13) — the trunk's rule. An
 * item with no known slot cannot be sent: AgentIsNowWearing
 * carries (item, type) pairs, and a pair with a guessed
 * type would wear the item in the wrong slot. A tap on
 * such an item says so instead of sending.
 *
 * The worn set here is the grid's record, not this login's:
 * unlike attachments — where the simulator never sends the
 * item id back, so [VrWear] only records what this login
 * rezzed — the wearables update carries the item ids, so a
 * fresh login re-learns the outfit from the update the
 * connect's wearables request (sent on movement-complete)
 * draws out. A fresh login still clears the model first, so
 * a stale outfit never stands while the new one is in
 * flight.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The wearable slot an inventory item wears in, or null when the item carries no known slot. */
fun wearableTypeCodeOf(item: InventoryItem): Int? = item.wearableType?.code

/**
 * The clothing / body parts the grid says we wear, as item
 * id → wearable type code, with the serial of the update
 * that set them. Immutable value — the activity holds it in
 * one @Volatile var, so one volatile write swaps the whole set.
 */
data class VrWearables(
    val worn: Map<UUID, Int> = emptyMap(),
    val lastSerial: Long = -1,
) {
    // The worn item ids never ride a
    // toString (M6 step 515).
    override fun toString(): String =
        "VrWearables(worn=<redacted:${worn.size}>, " +
            "lastSerial=$lastSerial)"

    /** True when the grid's set — or this login's optimistic toggle of it — has [itemId] worn. */
    fun isWorn(itemId: UUID): Boolean = worn.containsKey(itemId)

    /** The wearable type code [itemId] is worn in, or null when it is not worn. */
    fun typeFor(itemId: UUID): Int? = worn[itemId]

    /**
     * The grid's full worn set after [update]: a serial that
     * does not increase is an out-of-order copy and is
     * dropped, so the standing set is returned unchanged;
     * otherwise the set is replaced wholesale — the update
     * carries the full set, never a delta, so an item missing
     * from it is unworn now, even if an earlier update wore it.
     */
    fun apply(update: Incoming.AgentWearablesUpdate): VrWearables =
        if (update.serialNum <= lastSerial) this
        else VrWearables(
            worn = update.wearables.associate { it.itemId to it.wearableType },
            lastSerial = update.serialNum,
        )

    /** This login's record after wearing [itemId] in slot [wearableType] — the set the next send carries. */
    fun withWorn(itemId: UUID, wearableType: Int): VrWearables =
        copy(worn = worn + (itemId to wearableType))

    /** This login's record after removing [itemId] — removing one never worn is a no-op. */
    fun withoutWorn(itemId: UUID): VrWearables =
        if (itemId !in worn) this else copy(worn = worn - itemId)

    /**
     * The full set AgentIsNowWearing carries, in a stable
     * order — by wearable type code, then item id — so the
     * same outfit always sends the same bytes.
     */
    fun toSendList(): List<Pair<UUID, Int>> =
        worn.entries
            .sortedWith(compareBy({ it.value }, { it.key.toString() }))
            .map { it.key to it.value }

    companion object {
        val EMPTY = VrWearables()
    }
}
