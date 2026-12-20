package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ChatKind
import app.linkpoint.quest.xr.ChatLine
import app.linkpoint.quest.xr.InventoryOfferEntry
import app.linkpoint.quest.xr.StoredGroupLine
import app.linkpoint.quest.xr.StoredImLine
import app.linkpoint.quest.xr.TransactionLedgerEntry
import app.linkpoint.quest.xr.parseChatLines
import app.linkpoint.quest.xr.parseGroupLines
import app.linkpoint.quest.xr.parseImLines
import app.linkpoint.quest.xr.parseLedgerEntries
import app.linkpoint.quest.xr.parseOfferEntries
import app.linkpoint.quest.xr.serializeChatLine
import app.linkpoint.quest.xr.serializeGroupLine
import app.linkpoint.quest.xr.serializeImLine
import app.linkpoint.quest.xr.serializeLedgerEntry
import app.linkpoint.quest.xr.serializeOfferEntry
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 631 (M6 step 577)
 * lives in its own file, like sections
 * 332-630. UNVERIFIED-ON-DEVICE.
 *
 * Survey: shell stored-id parsing.
 * Unsafe: every on-device store writes
 * ids with UUID.toString (canonical
 * 36-char lowercase) but read them back
 * with UUID.fromString, which accepts
 * short components ("1-1-1-1-1"),
 * uppercase, and a first component
 * wider than eight digits — truncating
 * it ("123456789-…" reads as
 * "23456789-…") — so a torn or
 * hand-edited field aliased an id the
 * store never held, where every parser
 * already drops a malformed line.
 * Exact or absent now: one shared
 * parseStoredUuid refuses any field
 * that is not the canonical form.
 * Safe, left: wire/login UUID strings
 * (the grid's to name, not the store's
 * own format), numeric stored fields
 * (value-exact), base64 fields
 * (decoder-strict). Shell-owned only,
 * no SEAM entry.
 * Docs: docs/M6-STORED-UUID-CANONICAL.md.
 */
internal fun storedUuidCanonicalChecks(
    seed: File,
) {
    // --- 631. M6, stored UUID
    // canonical form, step 577
    // (docs/M6-STORED-UUID-CANONICAL.md).
    val id = UUID.fromString(
        "23456789-0001-0001-0001-000000000001",
    )
    val short = "1-1-1-1-1"
    val wide = "123456789-0001-0001-0001-000000000001"
    val upper = "ABCDEFAB-CDEF-ABCD-EFAB-CDEFABCDEFAB"
    val chat = serializeChatLine(
        ChatLine(
            "Pyn", "hello", ChatKind.SAY,
            own = false, atEpochMs = 1000L,
            senderId = id,
        ),
    )
    check("stored chat canonical id exact, short dropped") {
        parseChatLines(chat).single().senderId == id &&
            parseChatLines(chat.replace(id.toString(), short))
                .isEmpty()
    }
    check("stored chat wide component no truncation alias") {
        parseChatLines(chat.replace(id.toString(), wide))
            .isEmpty()
    }
    check("stored chat uppercase id dropped") {
        parseChatLines(chat.replace(id.toString(), upper))
            .isEmpty()
    }
    val im = serializeImLine(
        StoredImLine(id, "Pyn", "Pyn", "hi", false, 1000L),
    )
    val group = serializeGroupLine(
        StoredGroupLine(
            id, id, "Group", "Pyn", "hi", false, 1000L, id,
        ),
    )
    check("stored im and group canonical exact, short dropped") {
        parseImLines(im).single().peerId == id &&
            parseImLines(im.replace(id.toString(), short))
                .isEmpty() &&
            parseGroupLines(group).single().senderId == id &&
            parseGroupLines(
                group.replace(id.toString(), wide),
            ).isEmpty()
    }
    val offer = serializeOfferEntry(
        InventoryOfferEntry(
            sessionId = id, fromId = id, fromName = "Pyn",
            text = "a gift", assetType = 6, objectId = id,
            isTaskOffer = false, bucket = ByteArray(0),
        ),
    )
    check("stored offer canonical exact, alias forms dropped") {
        parseOfferEntries(offer).single().sessionId == id &&
            parseOfferEntries(offer.replace(id.toString(), short))
                .isEmpty() &&
            parseOfferEntries(offer.replace(id.toString(), upper))
                .isEmpty()
    }
    val ledger = serializeLedgerEntry(
        TransactionLedgerEntry(
            typeCode = 5001, incoming = true,
            counterpartId = id,
            counterpartIsGroup = false,
            signedAmount = 50L, balanceAfter = 0,
            atEpochMs = 1000L, success = true,
            description = "",
        ),
    )
    check("stored ledger canonical exact, wide dropped") {
        parseLedgerEntries(ledger).single().counterpartId == id &&
            parseLedgerEntries(ledger.replace(id.toString(), wide))
                .isEmpty()
    }
    check("stored zero id canonical stands, short zero dropped") {
        val zero = UUID(0L, 0L)
        val line = serializeChatLine(
            ChatLine(
                "Pyn", "hello", ChatKind.SAY,
                own = false, atEpochMs = 1000L,
                senderId = zero,
            ),
        )
        parseChatLines(line).single().senderId == zero &&
            parseChatLines(line.replace(zero.toString(), "0-0-0-0-0"))
                .isEmpty()
    }
    check("stored uuid sources exact or absent") {
        fun read(path: String) = File(seed, path).readText()
        val base = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        val chatStore = read(base + "VrChatLogStore.kt")
        val others = listOf(
            "VrImGroupLogStore.kt",
            "VrOfferLogStore.kt",
            "VrLedgerExternal.kt",
        ).map { read(base + it) }
        "fun parseStoredUuid(" in chatStore &&
            "id.toString() != field" in chatStore &&
            others.all { "UUID.fromString" !in it } &&
            others.all { "parseStoredUuid(" in it }
    }
}
