package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 949 (M6 step 895)
 * lives in its own file, like sections
 * 332-948. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 894's candidate — the
 * covenant / parcel-access sub-views'
 * arms across their status writers and
 * landings, and any confirm named by a
 * line another surface's landing can
 * write. Already stood, now pinned: the
 * covenant view carries no confirm and
 * its landing / timeout rewrite only
 * the loading narration; the three
 * parcel arms are a radio (step 878)
 * naming themselves on the one line,
 * inert under a standing ask / search;
 * the list landing and ask timeout are
 * narration-only; the add search's
 * reply stash dies with every arm
 * latch, so its landings only overwrite
 * SEARCHING; open / BACK / panel close
 * / fresh login / region change clear
 * arms with the line. The real set:
 * PREV / NEXT disarmed but left the arm
 * line standing over dropped arms;
 * RETURN's NO PARCEL YET refusal
 * overwrote a standing add draft's
 * naming line while the arm stayed lit;
 * the add search's NOT CONNECTED kept
 * arm and draft under a line naming
 * neither. Shell-owned, no SEAM. Docs:
 * docs/M6-COVENANT-PARCEL-STATUS-ARMS.md.
 */
internal fun covenantParcelStatusArmsChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    fun block(marker: String, span: Int): String {
        val at = activity.indexOf(marker)
        return if (at < 0) "" else
            activity.substring(at, minOf(at + span, activity.length))
    }

    // --- 949. M6, covenant / parcel-access status
    // arms, step 895
    // (docs/M6-COVENANT-PARCEL-STATUS-ARMS.md).
    check("covenant parcel status arms: doc referenced") {
        activity.contains("M6-COVENANT-PARCEL-STATUS-ARMS")
    }
    check("covenant parcel status arms: helper disarms whole") {
        block("private fun disarmParcelAccessArms() {", 400).let {
            it.contains("parcelAccessPendingRemoval = null") &&
                it.contains("parcelReturnArm = null") &&
                it.contains("clearParcelAccessAdd()") &&
                it.contains("parcelAccessStatus = \"\"")
        }
    }
    check("covenant parcel status arms: paging takes line") {
        block("ParcelAccessPanelHit.Prev -> {", 500)
            .contains("disarmParcelAccessArms()") &&
            block("ParcelAccessPanelHit.Next -> {", 700)
                .contains("disarmParcelAccessArms()")
    }
    check("covenant parcel status arms: return refusal disarms") {
        block("private fun tapParcelReturnOthers() {", 1100).let {
            val disarm = it.indexOf("disarmParcelAccessArms()")
            val write = it.indexOf("parcelAccessStatus = refusal")
            disarm >= 0 && write > disarm
        }
    }
    check("covenant parcel status arms: refused search drops") {
        block("private fun searchParcelAccessAddByName(", 2600).let {
            val drop = it.indexOf("refuseParcelAccessAdd(\"NOT CONNECTED\")")
            val write = it.indexOf("\"NOT CONNECTED\"")
            drop >= 0 && write > drop &&
                it.contains("\"TYPE A NAME\"")
        }
    }
    check("covenant parcel status arms: covenant stood") {
        block("EstateCovenantPanelHit.Refresh -> {", 600).let {
            it.contains("refreshEstateCovenant()") &&
                it.contains("covenantOpen = false") &&
                it.contains("covenantStatus = \"\"")
        } && block("private fun refreshEstateCovenant() {", 900)
            .contains("\"NOT CONNECTED\"")
    }
    check("covenant parcel status arms: radio stood") {
        block("is ParcelAccessPanelHit.Row -> {", 1600).let {
            it.contains("parcelReturnArm = null") &&
                it.contains("clearParcelAccessAdd()") &&
                it.contains("TAP AGAIN TO REMOVE")
        } && block("private fun tapParcelAccessAdd(", 800).let {
            it.contains("parcelAccess.loading") &&
                it.contains("parcelAccessPendingRemoval = null") &&
                it.contains("parcelReturnArm = null")
        }
    }
    check("covenant parcel status arms: landings stood") {
        block("onParcelAccessList = parcelAccessFeed@", 3400)
            .contains("recordStatusAfterLanding(") &&
            block("onEstateCovenant = covenantFeed@", 2600)
                .contains("recordStatusAfterLanding(") &&
            block("private fun onParcelAccessAddTick() {", 1400).let {
                it.contains("FRIEND_ADD_STATUS_NO_ANSWER") &&
                    it.contains("addParcelAccessEntry(")
            }
    }
    check("covenant parcel status arms: visit clears stood") {
        block("TeleportPanelItem.ACCESS -> {", 1100).let {
            it.contains("parcelAccessOpen = true") &&
                it.contains("clearParcelAccessAdd()") &&
                it.contains("parcelAccessStatus = \"\"") &&
                it.contains("refreshParcelAccess()")
        } && block("ParcelAccessPanelHit.Back -> {", 500).let {
            it.contains("parcelAccessOpen = false") &&
                it.contains("clearParcelAccessAdd()") &&
                it.contains("parcelAccessStatus = \"\"")
        }
    }
    check("covenant parcel status arms: confirms judge stood") {
        block("private fun removeParcelAccessEntry(", 1600).let {
            it.contains("parcelAccessPendingRemoval = null") &&
                it.contains("PARCEL CHANGED - REFRESH FIRST")
        } && block("private fun addParcelAccessEntry(", 2200).let {
            it.contains("parcelAccessAddArmedKind = null") &&
                it.contains("PARCEL CHANGED - REFRESH FIRST")
        }
    }
    objectsContentsInspectStatusArmsChecks(seed)
}
