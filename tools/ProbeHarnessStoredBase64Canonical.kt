package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ChatKind
import app.linkpoint.quest.xr.ChatLine
import app.linkpoint.quest.xr.InventoryOfferEntry
import app.linkpoint.quest.xr.LoginPrefill
import app.linkpoint.quest.xr.StoredGroupLine
import app.linkpoint.quest.xr.StoredImLine
import app.linkpoint.quest.xr.TeleportHistoryEntry
import app.linkpoint.quest.xr.TransactionLedgerEntry
import app.linkpoint.quest.xr.parseChatLines
import app.linkpoint.quest.xr.parseGroupLines
import app.linkpoint.quest.xr.parseImLines
import app.linkpoint.quest.xr.parseLedgerEntries
import app.linkpoint.quest.xr.parseOfferEntries
import app.linkpoint.quest.xr.parseSavedAccountEntries
import app.linkpoint.quest.xr.parseTeleportHistoryEntries
import app.linkpoint.quest.xr.serializeChatLine
import app.linkpoint.quest.xr.serializeGroupLine
import app.linkpoint.quest.xr.serializeImLine
import app.linkpoint.quest.xr.serializeLedgerEntry
import app.linkpoint.quest.xr.serializeOfferEntry
import app.linkpoint.quest.xr.serializeSavedAccount
import app.linkpoint.quest.xr.serializeTeleportHistoryEntry
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 632 (M6 step 578)
 * lives in its own file, like sections
 * 332-631. UNVERIFIED-ON-DEVICE.
 *
 * Survey: shell stored-text parsing,
 * the remainder step 577 left as
 * "decoder-strict" — it is not.
 * Unsafe: every on-device store writes
 * text/bytes with Base64.getEncoder
 * (canonical: padded, unused trailing
 * bits zero) but read them back with
 * Base64.getDecoder, which accepts
 * missing padding ("aGVsbG8" for
 * "hello") and non-zero trailing bits
 * ("QR==" for "A"), and String(bytes,
 * UTF_8), which silently replaces
 * malformed UTF-8 (a lone 0xFF, an
 * overlong encoding) with U+FFFD — a
 * torn field aliasing or inventing
 * content the store never held, where
 * every parser already drops a
 * malformed line. Exact or absent now:
 * shared decodeStoredBase64 (canonical
 * re-encoding must equal the field) +
 * decodeStoredText (strict UTF-8).
 * Safe, left: wire/login base64 (the
 * grid's to name), numeric/boolean/
 * enum stored fields (strict parsers),
 * stored UUIDs (577). Shell-owned
 * only, no SEAM entry.
 * Docs: docs/M6-STORED-BASE64-CANONICAL.md.
 */
internal fun storedBase64CanonicalChecks(
    seed: File,
) {
    // --- 632. M6, stored base64
    // canonical form + strict UTF-8,
    // step 578
    // (docs/M6-STORED-BASE64-CANONICAL.md).
    val id = UUID.fromString(
        "23456789-0001-0001-0001-000000000001",
    )
    // "hello" canonical aGVsbG8=;
    // missing padding aGVsbG8.
    val chat = serializeChatLine(
        ChatLine(
            "Pyn", "hello", ChatKind.SAY,
            own = false, atEpochMs = 1000L,
            senderId = id,
        ),
    )
    check("stored chat canonical text exact, unpadded dropped") {
        parseChatLines(chat).single().text == "hello" &&
            parseChatLines(chat.replace("aGVsbG8=", "aGVsbG8"))
                .isEmpty()
    }
    // "A" canonical QQ==; trailing-bit
    // alias QR==.
    val im = serializeImLine(
        StoredImLine(id, "A", "A", "A", false, 1000L),
    )
    val group = serializeGroupLine(
        StoredGroupLine(
            id, id, "A", "A", "A", false, 1000L, id,
        ),
    )
    check("stored im and group exact, trailing-bit alias dropped") {
        parseImLines(im).single().text == "A" &&
            parseImLines(im.replace("QQ==", "QR==")).isEmpty() &&
            parseGroupLines(group).single().text == "A" &&
            parseGroupLines(group.replace("QQ==", "QR=="))
                .isEmpty()
    }
    // Malformed UTF-8: 0xFF is /w==;
    // overlong '/' (C0 AF) is wK8=.
    check("stored chat malformed utf8 dropped, not replaced") {
        parseChatLines(chat.replace("aGVsbG8=", "/w=="))
            .isEmpty() &&
            parseChatLines(chat.replace("aGVsbG8=", "wK8="))
                .isEmpty()
    }
    // Valid non-ASCII + empty stand:
    // "é" is w6k=, "" is "".
    val unicode = serializeChatLine(
        ChatLine(
            "", "é", ChatKind.SAY,
            own = false, atEpochMs = 1000L,
            senderId = null,
        ),
    )
    check("stored chat unicode and empty text exact") {
        parseChatLines(unicode).single().let {
            it.sender == "" && it.text == "é"
        }
    }
    // The offer bucket is binary: one
    // 0x41 byte, QQ== canonical.
    val offer = serializeOfferEntry(
        InventoryOfferEntry(
            sessionId = id, fromId = id, fromName = "Pyn",
            text = "a gift", assetType = 6, objectId = id,
            isTaskOffer = false, bucket = byteArrayOf(65),
        ),
    )
    check("stored offer bucket exact, alias dropped") {
        parseOfferEntries(offer).single().bucket
            .contentEquals(byteArrayOf(65)) &&
            parseOfferEntries(offer.replace("QQ==", "QR=="))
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
    check("stored ledger exact, unpadded and malformed dropped") {
        parseLedgerEntries(ledger).single()
            .description == "hello" &&
            parseLedgerEntries(
                ledger.replace("aGVsbG8=", "aGVsbG8"),
            ).isEmpty() &&
            parseLedgerEntries(
                ledger.replace("aGVsbG8=", "/w=="),
            ).isEmpty()
    }
    val saved = serializeSavedAccount(
        LoginPrefill(grid = "agni", username = "A"),
    )
    val teleport = serializeTeleportHistoryEntry(
        TeleportHistoryEntry("A", 128, 128, 30, 1000L),
    )
    check("stored saved and teleport exact, alias dropped") {
        parseSavedAccountEntries(saved).single()
            .username == "A" &&
            parseSavedAccountEntries(
                saved.replace("QQ==", "QR=="),
            ).isEmpty() &&
            parseTeleportHistoryEntries(teleport).single()
                .region == "A" &&
            parseTeleportHistoryEntries(
                teleport.replace("QQ==", "QR=="),
            ).isEmpty()
    }
    check("stored base64 sources exact or absent") {
        fun read(path: String) = File(seed, path).readText()
        val base = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        val chatStore = read(base + "VrChatLogStore.kt")
        val others = listOf(
            "VrImGroupLogStore.kt",
            "VrOfferLogStore.kt",
            "VrLedgerExternal.kt",
            "VrTeleportHistoryStore.kt",
            "VrSavedAccounts.kt",
        ).map { read(base + it) }
        "fun decodeStoredBase64(" in chatStore &&
            "fun decodeStoredText(" in chatStore &&
            "CodingErrorAction.REPORT" in chatStore &&
            others.all { "getDecoder" !in it } &&
            others.all {
                "decodeStoredText(" in it ||
                    "decodeStoredBase64(" in it
            }
    }
}
