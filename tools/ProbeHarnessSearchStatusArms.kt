package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 947 (M6 step 893)
 * lives in its own file, like sections
 * 332-946. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 892's candidate — the
 * search views' join / add arms across
 * their status writers and landings, and
 * any confirm named by a line another
 * surface's landing can write. Already
 * stood, now pinned: the group join
 * pending is named by its row's (JOIN?)
 * suffix, not the status line, and
 * paging / FILTER clear + DONE / reply /
 * ALREADY A MEMBER / BACK clear it;
 * people / place / event / classified
 * list carry no confirm; the classified
 * detail's DELETE and edit draft already
 * drop each other and die on paging /
 * TELEPORT / SNAPSHOT / BACK / open; the
 * PLACES / EVENTS / CLASSIFIEDS arms are
 * a radio (step 883) whose DONEs re-name
 * them. The real set: setTeleportStatus,
 * the other surface's landing writer,
 * overwrote the naming line in four
 * branches without disarming — classified
 * detail (DELETE / edit), landmark
 * (create), inventory (button confirms,
 * plus the teleport line's search arms
 * underneath), and the else branch
 * (search arms) — the profile branch
 * alone disarmed (step 887); and
 * sendTeleport's refusal overwrote the
 * line before its disarm. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-SEARCH-STATUS-ARMS.md.
 */
internal fun searchStatusArmsChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    fun count(needle: String) =
        activity.split(needle).size - 1
    fun block(marker: String, span: Int): String {
        val at = activity.indexOf(marker)
        return if (at < 0) "" else
            activity.substring(at, minOf(at + span, activity.length))
    }

    // --- 947. M6, search status arms, step 893
    // (docs/M6-SEARCH-STATUS-ARMS.md).
    check("search status arms: doc referenced") {
        activity.contains("M6-SEARCH-STATUS-ARMS")
    }
    check("search status arms: classified helper shape") {
        block("private fun disarmClassifiedDetailArms(", 500).let {
            it.contains("classifiedDeletePending = null") &&
                it.contains("clearClassifiedEdit()")
        } && block("private fun classifiedDetailArmKeyboardKeep(", 400)
            .let {
                it.contains("CLASSIFIED_NAME") &&
                    it.contains("CLASSIFIED_DESCRIPTION -> \"edit\"")
            }
    }
    check("search status arms: teleport search keep shape") {
        block("private fun disarmTeleportSearchArms(", 700).let {
            it.contains("keep != \"places\"") &&
                it.contains("keep != \"events\"") &&
                it.contains("keep != \"classifieds\"")
        } && block("private fun teleportSearchArmKeyboardKeep(", 500)
            .let {
                it.contains("PLACE_SEARCH_NAME -> \"places\"") &&
                    it.contains("EVENT_SEARCH_NAME -> \"events\"") &&
                    it.contains(
                        "CLASSIFIED_SEARCH_NAME -> \"classifieds\"",
                    )
            }
    }
    check("search status arms: inventory keep shape") {
        block("private fun disarmInventoryButtonConfirms(", 700).let {
            it.contains("keep != \"rename\"") &&
                it.contains("keep != \"folder\"") &&
                it.contains("trashPurgePending = null") &&
                it.contains("inventoryDelete.clearPending()")
        } && block("private fun inventoryArmKeyboardKeep(", 400)
            .let {
                it.contains("RENAME -> \"rename\"") &&
                    it.contains("NEW_FOLDER -> \"folder\"")
            }
    }
    check("search status arms: landing branches disarm") {
        block("private fun setTeleportStatus(", 6000).let {
            it.contains(
                "disarmClassifiedDetailArms(\n" +
                    "                keep = " +
                    "classifiedDetailArmKeyboardKeep(),",
            ) && it.contains(
                "keyboardField != LoginFormField.LANDMARK",
            ) && it.contains(
                "disarmInventoryButtonConfirms(\n" +
                    "                keep = inventoryArmKeyboardKeep(),",
            ) && it.split(
                "disarmTeleportSearchArms(\n" +
                    "                keep = " +
                    "teleportSearchArmKeyboardKeep(),",
            ).size - 1 == 2
        }
    }
    check("search status arms: refusal disarms first") {
        block("private fun sendTeleport() {", 900).let {
            val disarm = it.indexOf("disarmTeleportSearchArms()")
            val refusal = it.indexOf("CANNOT TELEPORT")
            disarm in 0 until refusal
        }
    }
    check("search status arms: group join stood") {
        count("groupSearchJoin.clearPending()") >= 6 &&
            block("GroupSearchPanelHit.Filter -> {", 1200)
                .contains("groupSearchJoin.clearPending()") &&
            block("private fun onGroupSearchTick() {", 1200)
                .contains("groupSearchJoin.clearPending()")
    }
    check("search status arms: classified radio stood") {
        block("private fun deleteClassified() {", 500)
            .contains("clearClassifiedEdit()") &&
            block("private fun editClassified() {", 300)
                .contains("classifiedDeletePending = null") &&
            block("private fun handleClassifiedDetailClick(", 1200)
                .let {
                    it.split("classifiedDeletePending = null")
                        .size - 1 >= 3
                }
    }
    check("search status arms: search arms radio stood") {
        count("disarmTeleportSearchArms()") >= 5 &&
            activity.contains("\"SEARCH \${placeSearchDraft.trim()}\"") &&
            activity.contains("\"SEARCH \${eventSearchDraft.trim()}\"") &&
            activity.contains(
                "\"SEARCH \${classifiedSearchDraft.trim()}\"",
            )
    }
    check("search status arms: no-confirm views stood") {
        !activity.contains("peopleSearchJoin") &&
            !activity.contains("placeSearchJoin") &&
            !activity.contains("eventSearchJoin") &&
            block("private fun onPeopleSearchTick() {", 1100)
                .contains("reply.queryId == pending.queryId") &&
            block("private fun onPlaceSearchTick() {", 1600)
                .contains("placeTeleportFetch = null")
    }
    teleportSubViewStatusArmsChecks(seed)
}
