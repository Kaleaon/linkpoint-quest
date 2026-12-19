package app.linkpoint.quest.tools

import app.linkpoint.quest.GradleDaemonConfig
import app.linkpoint.quest.login.CoreLoginResult
import app.linkpoint.quest.xr.FriendAddReply
import app.linkpoint.quest.xr.FriendAddSearch
import app.linkpoint.quest.xr.FriendAnswerState
import app.linkpoint.quest.xr.FriendEntry
import app.linkpoint.quest.xr.FriendListPanelState
import app.linkpoint.quest.xr.FriendRightsDraft
import app.linkpoint.quest.xr.FriendRightsPanelState
import app.linkpoint.quest.xr.FriendRow
import app.linkpoint.quest.xr.FriendSend
import app.linkpoint.quest.xr.FriendshipAnswer
import app.linkpoint.quest.xr.FriendshipOfferEntry
import app.linkpoint.quest.xr.VrFriendLog
import app.linkpoint.quest.xr.VrFriends
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 574 (M6 step 520)
 * lives in its own file, like sections
 * 332-573. UNVERIFIED-ON-DEVICE.
 *
 * The build-config / activity / platform
 * survey named next found one leaking
 * type — GradleDaemonConfig printed its
 * JVM flags whole (QuestVrActivity and
 * the platform classes are non-data, so
 * carry no generated toString;
 * GradleSdkLevels is public ints) — plus
 * the login results' free-text message.
 * The next remaining shell area, the
 * friends types, still exposed names,
 * the friend / offer maps whole, rows,
 * status and typed filter queries, and
 * the step-504 offer words still printed
 * the sender's name. All now stand
 * redacted; the fields still carry the
 * real values. No check claims a login
 * or a friend action ran on a headset.
 * Docs:
 * docs/M6-BUILD-FRIENDS-SECRET-TOSTRING.md.
 */
internal fun buildFriendsSecretToStringChecks(
    seed: File,
) {
    // --- 574. M6, build-config / friends
    // secret toString, step 520
    // (docs/M6-BUILD-FRIENDS-SECRET-TOSTRING.md).
    val secret = "secret520"
    val daemon = GradleDaemonConfig(
        "-Xmx2g -Djava.net.preferIPv4Stack=true " +
            "-Dsecret520.path=/home/secret520",
    )
    check("daemon word hides the jvm flags") {
        !daemon.toString().contains(secret) &&
            daemon.toString().contains(
                "jvmArgs=<redacted:true>",
            ) &&
            daemon.toString()
                .contains("prefersIPv4=true") &&
            daemon.toString().contains("maxHeapMb=2048") &&
            daemon.jvmArgs.contains(secret) &&
            daemon.prefersIPv4
    }
    val refused = CoreLoginResult.Refused(
        "key", "secret520 grid message", true,
    )
    val failed = CoreLoginResult.Failed(
        "secret520 failure message",
    )
    check("login result words hide the message") {
        !refused.toString().contains(secret) &&
            !failed.toString().contains(secret) &&
            refused.toString().contains("code=key") &&
            refused.toString().contains(
                "message=<redacted:true>",
            ) &&
            refused.toString()
                .contains("mfaRequired=true") &&
            failed.toString() ==
            "Failed(message=<redacted:true>)" &&
            refused.message.contains(secret) &&
            failed.message.contains(secret)
    }
    val friendId = UUID(0L, 520L)
    val row = FriendRow(friendId, "Secret520 Friend", true, 7)
    val friends = VrFriends(
        mapOf(
            friendId to FriendEntry(friendId, 7, 3, true),
        ),
    )
    check("friend row and list words hide the name and map") {
        !row.toString().contains("Secret520") &&
            row.toString().contains(
                "name=<redacted:true>",
            ) &&
            row.toString().contains("online=true") &&
            row.toString().contains("rightsGiven=7") &&
            friends.toString() ==
            "VrFriends(entries=<redacted:1>, " +
            "onlineCount=1)" &&
            row.name == "Secret520 Friend" &&
            friends.entries.size == 1
    }
    val search = FriendAddSearch(
        UUID(0L, 521L), "Secret520 Typed", 520L,
    )
    val reply = FriendAddReply(
        "Secret520 Typed", friendId, false,
    )
    check("friend-add words hide the typed name") {
        !search.toString().contains("Secret520") &&
            !reply.toString().contains("Secret520") &&
            search.toString().contains("sentAtMs=520") &&
            reply.toString().contains(
                "name=<redacted:true>",
            ) &&
            reply.toString()
                .contains("matchHasNoId=false") &&
            search.name == "Secret520 Typed" &&
            reply.matchId == friendId
    }
    val listState = FriendListPanelState(
        rows = listOf(row),
        status = "secret520 status",
        statusError = true,
        removeArmed = true,
        removePendingId = friendId,
        filterQuery = "secret520 query",
        listedCount = 1,
        totalCount = 2,
        page = 1,
        pageCount = 2,
    )
    check("friend list panel word hides rows status query") {
        val word = listState.toString()
        !word.contains(secret) &&
            !word.contains("Secret520") &&
            word.contains("rows=<redacted:1>") &&
            word.contains("status=<redacted:true>") &&
            word.contains(
                "filterQuery=<redacted:true>",
            ) &&
            word.contains("totalCount=2") &&
            word.contains("pageCount=2") &&
            listState.rows.size == 1 &&
            listState.filterQuery == "secret520 query"
    }
    val rightsState = FriendRightsPanelState(
        name = "Secret520 Friend",
        draft = FriendRightsDraft(friendId, 7, 3, 1),
        status = "secret520 rights status",
        statusError = false,
    )
    check("friend rights panel word hides name and status") {
        val word = rightsState.toString()
        !word.contains(secret) &&
            !word.contains("Secret520") &&
            word.contains("name=<redacted:true>") &&
            word.contains("status=<redacted:true>") &&
            word.contains("statusError=false") &&
            rightsState.name == "Secret520 Friend" &&
            rightsState.draft.draft == 3
    }
    val entry = FriendshipOfferEntry(
        sessionId = UUID(0L, 522L),
        fromId = friendId,
        fromName = "Secret520 Sender",
        text = "secret520 offer text",
        answer = FriendAnswerState.PENDING,
        atEpochMs = 520L,
    )
    val log = VrFriendLog(
        mapOf(entry.sessionId to entry), entry.sessionId,
    )
    val send = FriendSend(entry, true, UUID(0L, 523L))
    val answer = FriendshipAnswer(
        friendId, "Secret520 Sender", true,
    )
    check("offer log send answer words hide name and text") {
        val words = listOf(entry, log, send, answer)
            .toString()
        !words.contains(secret) &&
            !words.contains("Secret520") &&
            entry.toString().contains(
                "fromName=<redacted:true>",
            ) &&
            log.toString().contains(
                "entries=<redacted:1>",
            ) &&
            log.toString()
                .contains("totalUnanswered=1") &&
            send.toString().contains("accept=true") &&
            answer.toString().contains("accepted=true") &&
            entry.fromName == "Secret520 Sender" &&
            log.entries.size == 1
    }
    check("a list of the words hides every value") {
        val word = listOf(
            daemon, refused, failed, row, friends,
            search, reply, listState, rightsState,
            entry, log, send, answer,
        ).toString()
        !word.contains(secret) &&
            !word.contains("Secret520")
    }
    check("all fourteen words are overridden") {
        val quest = "app/src/main/kotlin/app/linkpoint/quest/"
        fun overrides(path: String): Int =
            File(seed, path).readText()
                .split("override fun toString").size - 1
        // CoreLogin also carries the step-490
        // request / logged-in / region
        // overrides; VrFriendshipOffer the
        // step-504 entry / request overrides
        // (tightened here).
        overrides(quest + "GradleBuildConfig.kt") == 1 &&
            overrides(quest + "login/CoreLogin.kt") == 5 &&
            overrides(quest + "xr/VrFriends.kt") == 2 &&
            overrides(quest + "xr/VrFriendAdd.kt") == 2 &&
            overrides(
                quest + "xr/VrFriendListPanel.kt",
            ) == 1 &&
            overrides(
                quest + "xr/VrFriendRightsPanel.kt",
            ) == 1 &&
            overrides(
                quest + "xr/VrFriendshipOffer.kt",
            ) == 5
    }
}
