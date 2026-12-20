package app.linkpoint.quest.tools

import app.linkpoint.core.login.Buddy
import app.linkpoint.quest.xr.VrFriends
import app.linkpoint.quest.xr.VrInventory
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 638 (M6 step 584)
 * lives in its own file, like sections
 * 332-637. UNVERIFIED-ON-DEVICE.
 *
 * Survey: login-reply UUID parsing, the
 * grid twin of step 577's stored UUIDs:
 * the grid sends ids in the canonical
 * 36-char lowercase form, but the shell's
 * two login parsers (inventory root,
 * buddy list) read them with
 * UUID.fromString, which accepts short
 * components ("1-1-1-1-1"), uppercase,
 * and a first component wider than eight
 * digits, which it truncates
 * ("123456789-..." reads as
 * "23456789-..."), so a malformed reply
 * aliased an inventory root or a buddy
 * the grid never named. Exact or absent
 * now: shared parseLoginUuidOrNull,
 * null routing to each parser's existing
 * absent path. Safe, left: trunk-core
 * login/model UUID parses (vendored,
 * SEAM), stored UUIDs (577). Shell-owned,
 * no SEAM.
 * Docs: docs/M6-LOGIN-UUID-CANONICAL.md.
 */
internal fun loginUuidCanonicalChecks(
    seed: File,
) {
    // --- 638. M6, login UUID canonical
    // form, step 584
    // (docs/M6-LOGIN-UUID-CANONICAL.md).
    val root = "aaaaaaaa-1111-2222-3333-444444444444"
    val buddy = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee"
    check("login root uuid exact") {
        VrInventory.fromLogin(root, emptyList())
            .callingCardFolderId == UUID.fromString(root) &&
            VrInventory.fromLogin(
                "00000000-0000-0000-0000-000000000000",
                emptyList(),
            ).callingCardFolderId == UUID(0, 0)
    }
    check("login root uuid aliases refused") {
        listOf(
            "1-1-1-1-1",
            root.uppercase(),
            "9aaaaaaaa-1111-2222-3333-444444444444",
            " $root",
            "$root ",
        ).all {
            VrInventory.fromLogin(it, emptyList())
                .callingCardFolderId == UUID(0, 0)
        }
    }
    check("login buddy uuid exact") {
        val list = VrFriends.fromLogin(
            listOf(Buddy(buddy, 1, 0)),
        )
        list.ids == setOf(UUID.fromString(buddy)) &&
            list.onlineCount == 0
    }
    check("login buddy uuid aliases refused") {
        VrFriends.fromLogin(
            listOf(
                Buddy("1-1-1-1-1", 1, 0),
                Buddy(buddy.uppercase(), 1, 0),
                Buddy(
                    "9aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee",
                    1, 0,
                ),
                Buddy(" $buddy", 1, 0),
            ),
        ) == VrFriends.EMPTY
    }
    check("login uuid canonical beside alias") {
        val list = VrFriends.fromLogin(
            listOf(
                Buddy(buddy.uppercase(), 7, 7),
                Buddy(buddy, 1, 0),
            ),
        )
        list.ids == setOf(UUID.fromString(buddy))
    }
    check("login uuid absent stays absent") {
        VrInventory.fromLogin(null, emptyList())
            .callingCardFolderId == UUID(0, 0) &&
            VrInventory.fromLogin("not-a-uuid", emptyList())
                .callingCardFolderId == UUID(0, 0) &&
            VrFriends.fromLogin(
                listOf(Buddy("not-a-uuid", 1, 0)),
            ) == VrFriends.EMPTY
    }
    check("login uuid duplicate keeps first") {
        val list = VrFriends.fromLogin(
            listOf(Buddy(buddy, 1, 0), Buddy(buddy, 7, 7)),
        )
        list.ids.size == 1
    }
    check("login uuid sources exact or absent") {
        fun read(path: String) = File(seed, path).readText()
        val base = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        val helper = read(base + "VrChatLogStore.kt")
        val parsers = listOf(
            "VrInventory.kt",
            "VrFriends.kt",
        ).map { read(base + it) }
        "fun parseLoginUuidOrNull(" in helper &&
            parsers.all {
                "parseLoginUuidOrNull(" in it &&
                    "UUID.fromString" !in it
            }
    }
}
