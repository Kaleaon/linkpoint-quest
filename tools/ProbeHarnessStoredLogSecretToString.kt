package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.StoredGroupLine
import app.linkpoint.quest.xr.StoredImLine
import app.linkpoint.quest.xr.parseGroupLines
import app.linkpoint.quest.xr.parseImLines
import app.linkpoint.quest.xr.serializeGroupLine
import app.linkpoint.quest.xr.serializeImLine
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 556 (M6 step 502)
 * lives in its own file, like sections
 * 332-555. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-501 redacted the live login,
 * capture, keyboard, IM, group and chat
 * types, but the persisted forms still
 * exposed their text: a StoredImLine and
 * a StoredGroupLine printed the private
 * conversation they hold at rest. Both
 * now stand redacted; the serialize /
 * parse round trip still carries the
 * real text. No check claims a message
 * was read on a headset.
 * Docs: docs/M6-STORED-LOG-SECRET-TOSTRING.md.
 */
internal fun storedLogSecretToStringChecks(seed: File) {
    // --- 556. M6, stored-log secret
    // toString, step 502
    // (docs/M6-STORED-LOG-SECRET-TOSTRING.md).
    val peer = UUID(0L, 11L)
    val im = StoredImLine(
        peerId = peer,
        peerName = "Pyn",
        senderName = "Pyn",
        text = "stored-im-secret",
        own = false,
        atEpochMs = 42L,
    )
    check("stored IM word hides the text") {
        val word = im.toString()
        !word.contains("stored-im") && !word.contains("secret")
    }
    check("stored IM word stands redacted, peer redacted") {
        im.toString() ==
            "StoredImLine(peerId=$peer, peerName=<redacted>, " +
            "senderName=<redacted>, text=<redacted>, " +
            "own=false, atEpochMs=42)"
    }
    check("stored IM text still reaches its field") {
        im.text == "stored-im-secret" && im.peerId == peer
    }
    check("stored IM round trip still carries the text") {
        parseImLines(serializeImLine(im)).single().text ==
            "stored-im-secret"
    }
    val session = UUID(0L, 12L)
    val group = UUID(0L, 13L)
    val sender = UUID(0L, 14L)
    val line = StoredGroupLine(
        sessionId = session,
        groupId = group,
        groupName = "Family",
        senderName = "Sen",
        text = "stored-group-secret",
        own = true,
        atEpochMs = 43L,
        senderId = sender,
    )
    check("stored group word hides the text") {
        val word = line.toString()
        !word.contains("stored-group") && !word.contains("secret")
    }
    check("stored group word stands redacted, ids stay") {
        line.toString() ==
            "StoredGroupLine(sessionId=$session, " +
            "groupId=$group, groupName=<redacted>, " +
            "senderName=<redacted>, text=<redacted>, " +
            "own=true, atEpochMs=43, senderId=$sender)"
    }
    check("stored group text still reaches its field") {
        line.text == "stored-group-secret" &&
            line.senderId == sender
    }
    check("stored group round trip still carries the text") {
        parseGroupLines(serializeGroupLine(line)).single().text ==
            "stored-group-secret"
    }
    check("a list of stored lines hides every text") {
        val word = listOf(im, line).toString()
        !word.contains("secret") &&
            word.split("<redacted>").size - 1 == 6
    }
    check("both words are overridden in source") {
        val store = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/" +
                "VrImGroupLogStore.kt",
        ).readText()
        store.contains("StoredImLine(peerId=") &&
            store.contains("StoredGroupLine(sessionId=") &&
            store.split("override fun toString").size - 1 == 2 &&
            store.split("text=<redacted>").size - 1 == 2
    }
}
