package app.linkpoint.quest.tools

import app.linkpoint.quest.session.GroupMemberData
import app.linkpoint.quest.session.InventoryFetch
import app.linkpoint.quest.xr.parcelInfoOfEvent
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 619 (M6 step 565)
 * lives in its own file, like sections
 * 332-618. UNVERIFIED-ON-DEVICE.
 *
 * Step 564 named the remaining shell
 * Number.toInt() sites: InventoryFetch,
 * GroupMemberData, VrParcelMusic. All
 * truncated — a Long 2^32+mask aliased
 * permission bits the rename writes back
 * whole, a title index 2^32+1 named the
 * second title, a parcel LocalID aliased
 * another parcel, fractional reals
 * dropped their fraction, NaN became 0.
 * All read through wireIntOrNull now
 * (step 564's exactIntOrNull, shared);
 * a malformed number takes the field's
 * existing absent default, integral
 * Long/real in range reads as before.
 * The parcel media bool reads any finite
 * nonzero number as true (2^32 was 0).
 * Docs: docs/M6-WIRE-INT-PARSERS.md.
 */
private val wireItemId =
    UUID.fromString("11111111-1111-1111-1111-111111111111")
private val wireFolderId =
    UUID.fromString("22222222-2222-2222-2222-222222222222")
private val wireGroupId =
    UUID.fromString("33333333-3333-3333-3333-333333333333")
private val wireMemberId =
    UUID.fromString("44444444-4444-4444-4444-444444444444")
private const val WIRE_ALIAS = 4294967296L

private fun wireItem(
    type: Any? = 6,
    baseMask: Any? = 0x7fffffff,
    flags: Any? = 3,
    salePrice: Any? = 250,
) = InventoryFetch.parseFetchedItem(
    mapOf(
        "item_id" to wireItemId,
        "name" to "thing",
        "type" to type,
        "inv_type" to 6,
        "permissions" to mapOf("base_mask" to baseMask),
        "flags" to flags,
        "sale_info" to mapOf(
            "sale_type" to 1,
            "sale_price" to salePrice,
        ),
        "created_at" to 1700000000,
    ),
    wireFolderId,
)

private fun wireGroup(
    memberCount: Any? = 300,
    contribution: Any? = 512,
    title: Any? = 1,
) = GroupMemberData.parseReply(
    mapOf(
        "group_id" to wireGroupId,
        "member_count" to memberCount,
        "titles" to listOf("Everyone", "Officer"),
        "members" to mapOf(
            wireMemberId.toString() to mapOf(
                "donated_square_meters" to contribution,
                "title" to title,
            ),
        ),
    ),
)

private fun wireParcel(
    localId: Any? = 42,
    mediaWidth: Any? = 1024,
    autoScale: Any? = 1,
) = parcelInfoOfEvent(
    mapOf(
        "ParcelData" to listOf(
            mapOf(
                "LocalID" to localId,
                "Name" to "plot",
                "Area" to 1024,
                "MaxPrims" to 351,
                "MediaURL" to "https://example.invalid/x",
                "MediaWidth" to mediaWidth,
                "MediaHeight" to 512,
                "MediaAutoScale" to autoScale,
            ),
        ),
    ),
)

internal fun wireIntParsersChecks(
    seed: File,
) {
    // --- 619. M6, wire int parsers,
    // step 565
    // (docs/M6-WIRE-INT-PARSERS.md).
    check("ordinary inventory item parses exact") {
        val item = wireItem()
        item != null && item.assetType == 6 &&
            item.baseMask == 0x7fffffff &&
            item.flags == 3 && item.salePrice == 250 &&
            item.creationDate == 1700000000
    }
    check("inventory Long past 2^32 takes absent defaults, never aliases") {
        val item = wireItem(
            type = WIRE_ALIAS + 6,
            baseMask = WIRE_ALIAS + 0x4000,
            flags = WIRE_ALIAS + 3,
            salePrice = WIRE_ALIAS + 250,
        )
        item != null && item.assetType == -1 &&
            item.baseMask == 0 && item.flags == 0 &&
            item.salePrice == 0
    }
    check("inventory fractional and non-finite numbers take defaults") {
        val item = wireItem(
            type = 6.5,
            baseMask = Double.NaN,
            flags = 3.5f,
            salePrice = Double.POSITIVE_INFINITY,
        )
        item != null && item.assetType == -1 &&
            item.baseMask == 0 && item.flags == 0 &&
            item.salePrice == 0 &&
            wireItem(type = 6L, baseMask = 16384.0)
                ?.let { it.assetType == 6 && it.baseMask == 0x4000 } == true
    }
    check("ordinary group reply parses exact") {
        val g = wireGroup()
        g != null && g.memberCount == 300 &&
            g.members.single().contribution == 512 &&
            g.members.single().title == "Officer"
    }
    check("group Long past 2^32 never aliases count, contribution or title") {
        val g = wireGroup(
            memberCount = WIRE_ALIAS + 300,
            contribution = WIRE_ALIAS + 512,
            title = WIRE_ALIAS + 1,
        )
        g != null && g.memberCount == 1 &&
            g.members.single().contribution == 0 &&
            g.members.single().title == "" &&
            wireGroup(title = 1.5)?.members?.single()?.title == ""
    }
    check("ordinary parcel parses exact") {
        val p = wireParcel()
        p != null && p.localId == 42 && p.areaSqm == 1024 &&
            p.maxPrims == 351 && p.media?.width == 1024 &&
            p.media?.autoScale == true
    }
    check("parcel Long past 2^32 never aliases id or media size; bool stays true") {
        val p = wireParcel(
            localId = WIRE_ALIAS + 42,
            mediaWidth = WIRE_ALIAS + 1024,
            autoScale = WIRE_ALIAS,
        )
        p != null && p.localId == -1 &&
            p.media?.width == 0 && p.media?.autoScale == true &&
            wireParcel(autoScale = 0)?.media?.autoScale == false &&
            wireParcel(autoScale = Double.NaN)?.media?.autoScale == false &&
            wireParcel(localId = 42.0)?.localId == 42
    }
    check("no truncating Number.toInt remains in the three parsers") {
        val base = "app/src/main/kotlin/app/linkpoint/quest/"
        listOf(
            "session/InventoryFetch.kt",
            "session/GroupMemberData.kt",
            "xr/VrParcelMusic.kt",
        ).all { path ->
            val src = File(seed, base + path).readText()
            "as? Number)?.toInt()" !in src &&
                "wireIntOrNull" in src
        }
    }
}
