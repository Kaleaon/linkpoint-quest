package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ChatKind
import app.linkpoint.quest.xr.ChatLine
import app.linkpoint.quest.xr.FriendshipOfferEntry
import app.linkpoint.quest.xr.GroupInviteEntry
import app.linkpoint.quest.xr.InventoryOfferEntry
import app.linkpoint.quest.xr.StoredGroupLine
import app.linkpoint.quest.xr.StoredImLine
import app.linkpoint.quest.xr.TeleportHistoryEntry
import app.linkpoint.quest.xr.TransactionLedgerEntry
import app.linkpoint.quest.xr.parseChatLines
import app.linkpoint.quest.xr.parseFriendEntries
import app.linkpoint.quest.xr.parseGroupInviteEntries
import app.linkpoint.quest.xr.parseGroupLines
import app.linkpoint.quest.xr.parseImLines
import app.linkpoint.quest.xr.parseLedgerEntries
import app.linkpoint.quest.xr.parseOfferEntries
import app.linkpoint.quest.xr.parseTeleportHistoryEntries
import app.linkpoint.quest.xr.serializeChatLine
import app.linkpoint.quest.xr.serializeFriendEntry
import app.linkpoint.quest.xr.serializeGroupInviteEntry
import app.linkpoint.quest.xr.serializeGroupLine
import app.linkpoint.quest.xr.serializeImLine
import app.linkpoint.quest.xr.serializeLedgerEntry
import app.linkpoint.quest.xr.serializeOfferEntry
import app.linkpoint.quest.xr.serializeTeleportHistoryEntry
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 633 (M6 step 579)
 * lives in its own file, like sections
 * 332-632. UNVERIFIED-ON-DEVICE.
 *
 * Survey: shell stored-number parsing,
 * the remainder steps 577-578 left as
 * "strict parsers" — they are not.
 * Unsafe: every on-device store writes
 * numbers with Int/Long.toString (the
 * canonical decimal form) but read them
 * back with toIntOrNull / toLongOrNull /
 * toInt / toLong, which accept "+5",
 * "007", "-0", and even non-ASCII
 * decimal digits — a torn field aliasing
 * a value the store never held, where
 * every parser already drops a malformed
 * line. Exact or absent now: shared
 * parseStoredIntOrNull /
 * parseStoredLongOrNull (the value's
 * toString must equal the field).
 * Safe, left: wire/native/user-typed
 * numbers (not this store's to name),
 * boolean/enum stored fields (strict),
 * stored UUIDs (577), stored base64
 * (578). Shell-owned only, no SEAM.
 * Docs: docs/M6-STORED-NUMBER-CANONICAL.md.
 */
internal fun storedNumberCanonicalChecks(
    seed: File,
) {
    // --- 633. M6, stored number
    // canonical form, step 579
    // (docs/M6-STORED-NUMBER-CANONICAL.md).
    val id = UUID.fromString(
        "23456789-0001-0001-0001-000000000001",
    )
    fun splice(line: String, index: Int, value: String): String {
        val fields = line.split("|").toMutableList()
        fields[index] = value
        return fields.joinToString("|")
    }
    val chat = serializeChatLine(
        ChatLine(
            "Pyn", "hello", ChatKind.SAY,
            own = false, atEpochMs = 1000L,
            senderId = id,
        ),
    )
    check("stored chat number exact, signed and padded dropped") {
        parseChatLines(chat).single().atEpochMs == 1000L &&
            parseChatLines(splice(chat, 4, "+1000")).isEmpty() &&
            parseChatLines(splice(chat, 4, "01000")).isEmpty()
    }
    // Arabic-Indic digits for 1000.
    val im = serializeImLine(
        StoredImLine(id, "A", "A", "A", false, 1000L),
    )
    val group = serializeGroupLine(
        StoredGroupLine(
            id, id, "A", "A", "A", false, 1000L, id,
        ),
    )
    check("stored im and group exact, unicode digits dropped") {
        parseImLines(im).single().atEpochMs == 1000L &&
            parseImLines(splice(im, 5, "١٠٠٠")).isEmpty() &&
            parseGroupLines(group).single().atEpochMs == 1000L &&
            parseGroupLines(splice(group, 6, "١٠٠٠")).isEmpty()
    }
    val offer = serializeOfferEntry(
        InventoryOfferEntry(
            sessionId = id, fromId = id, fromName = "Pyn",
            text = "a gift", assetType = 6, objectId = id,
            isTaskOffer = false, bucket = byteArrayOf(65),
            atEpochMs = 1000L,
        ),
    )
    check("stored offer exact, padded type and signed time dropped") {
        parseOfferEntries(offer).single().assetType == 6 &&
            parseOfferEntries(splice(offer, 4, "06")).isEmpty() &&
            parseOfferEntries(splice(offer, 9, "+1000")).isEmpty()
    }
    val friend = serializeFriendEntry(
        FriendshipOfferEntry(
            id, id, "Pyn", "hi", atEpochMs = 1000L,
        ),
    )
    val invite = serializeGroupInviteEntry(
        GroupInviteEntry(
            id, id, "Pyn", "join", fee = 0,
            roleId = null, transactionId = null,
            offline = false, atEpochMs = 1000L,
        ),
    )
    check("stored friend and invite exact, aliases dropped") {
        parseFriendEntries(friend).single().atEpochMs == 1000L &&
            parseFriendEntries(splice(friend, 5, "01000"))
                .isEmpty() &&
            parseGroupInviteEntries(invite).single().fee == 0 &&
            parseGroupInviteEntries(splice(invite, 4, "-0"))
                .isEmpty() &&
            parseGroupInviteEntries(splice(invite, 9, "+1000"))
                .isEmpty()
    }
    val teleport = serializeTeleportHistoryEntry(
        TeleportHistoryEntry("A", 128, 128, 0, 1000L),
    )
    check("stored teleport exact, padded and negative zero dropped") {
        parseTeleportHistoryEntries(teleport).single().x == 128 &&
            parseTeleportHistoryEntries(splice(teleport, 1, "0128"))
                .isEmpty() &&
            parseTeleportHistoryEntries(splice(teleport, 3, "-0"))
                .isEmpty() &&
            parseTeleportHistoryEntries(splice(teleport, 4, "+1000"))
                .isEmpty()
    }
    val ledger = serializeLedgerEntry(
        TransactionLedgerEntry(
            typeCode = 5001, incoming = true,
            counterpartId = id,
            counterpartIsGroup = false,
            signedAmount = 50L, balanceAfter = 0,
            atEpochMs = 1000L, success = true,
            description = "hello",
        ),
    )
    val ledgerNoBalance = serializeLedgerEntry(
        TransactionLedgerEntry(
            typeCode = 5001, incoming = true,
            counterpartId = id,
            counterpartIsGroup = false,
            signedAmount = -50L, balanceAfter = null,
            atEpochMs = 1000L, success = true,
            description = "hello",
        ),
    )
    check("stored ledger exact, aliases dropped, empty balance stands") {
        parseLedgerEntries(ledger).single().signedAmount == 50L &&
            parseLedgerEntries(splice(ledger, 0, "+5001"))
                .isEmpty() &&
            parseLedgerEntries(splice(ledger, 2, "050")).isEmpty() &&
            parseLedgerEntries(splice(ledger, 3, "00")).isEmpty() &&
            parseLedgerEntries(splice(ledger, 4, "01000"))
                .isEmpty() &&
            parseLedgerEntries(ledgerNoBalance).single()
                .balanceAfter == null
    }
    val chatMin = serializeChatLine(
        ChatLine(
            "Pyn", "hello", ChatKind.SAY,
            own = false, atEpochMs = Long.MIN_VALUE,
            senderId = id,
        ),
    )
    val teleportMin = serializeTeleportHistoryEntry(
        TeleportHistoryEntry(
            "A", Int.MIN_VALUE, -1, 0, Long.MAX_VALUE,
        ),
    )
    check("stored number extremes exact, overflow dropped") {
        parseChatLines(chatMin).single().atEpochMs ==
            Long.MIN_VALUE &&
            parseTeleportHistoryEntries(teleportMin).single()
                .x == Int.MIN_VALUE &&
            parseChatLines(
                splice(chat, 4, "9223372036854775808"),
            ).isEmpty()
    }
    check("stored number sources exact or absent") {
        fun read(path: String) = File(seed, path).readText()
        val base = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        val chatStore = read(base + "VrChatLogStore.kt")
        val others = listOf(
            "VrImGroupLogStore.kt",
            "VrOfferLogStore.kt",
            "VrLedgerExternal.kt",
            "VrTeleportHistoryStore.kt",
        ).map { read(base + it) }
        "fun parseStoredIntOrNull(" in chatStore &&
            "fun parseStoredLongOrNull(" in chatStore &&
            others.all {
                ".toIntOrNull()" !in it &&
                    ".toLongOrNull()" !in it &&
                    ".toInt()" !in it &&
                    ".toLong()" !in it
            } &&
            others.all {
                "parseStoredIntOrNull(" in it ||
                    "parseStoredLongOrNull(" in it
            }
    }
}
