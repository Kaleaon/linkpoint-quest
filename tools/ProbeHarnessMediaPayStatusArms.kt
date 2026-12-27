package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 951 (M6 step 897)
 * lives in its own file, like sections
 * 332-950. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 896's candidate — the
 * media-controls / pay sub-views' arms
 * across their status writers and
 * landings, and any confirm named by a
 * line another surface's landing can
 * write. Already stood, now pinned:
 * media controls carry no confirm and
 * their page-event callbacks judge the
 * object identity; the pay landings
 * judge identity and disarm (steps
 * 886-888); switches close both
 * sub-views whole. The real set: every
 * refused pay confirm (profile gift,
 * group gift, object pay — send and
 * keyboard-DONE refusals alike) kept
 * its arm, drafts and selection lit
 * under the refusal line, so the next
 * PAY / SEND tap fired unnamed once
 * the balance, in-flight payment or
 * connection moved. Shell-owned, no
 * SEAM. Docs:
 * docs/M6-MEDIA-PAY-STATUS-ARMS.md.
 */
internal fun mediaPayStatusArmsChecks(seed: File) {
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
    fun count(text: String, needle: String): Int =
        text.split(needle).size - 1

    // --- 951. M6, media-controls / pay status
    // arms, step 897
    // (docs/M6-MEDIA-PAY-STATUS-ARMS.md).
    check("media pay arms: doc referenced") {
        activity.contains("M6-MEDIA-PAY-STATUS-ARMS")
    }
    check("media pay arms: helpers disarm first") {
        block("private fun refuseProfilePay(", 500).let {
            val disarm = it.indexOf("payArmed = false")
            val write = it.indexOf("profileStatus = text")
            disarm >= 0 && write > disarm &&
                it.contains("payMemoDraft = \"\"")
        } && block("private fun refuseGroupPay(", 500).let {
            val disarm = it.indexOf("groupPayArmed = false")
            val write = it.indexOf("membershipStatus = text")
            disarm >= 0 && write > disarm &&
                it.contains("groupPayMemoDraft = \"\"")
        } && block("private fun refuseObjectPay(", 400).let {
            val disarm = it.indexOf("payObjectSelected = null")
            val write = it.indexOf("payObjectStatus = text")
            disarm >= 0 && write > disarm &&
                it.contains("payObjectDraft = \"\"")
        }
    }
    check("media pay arms: profile send refusals") {
        count(
            block("private fun payFromProfile() {", 2400),
            "refuseProfilePay(",
        ) == 3
    }
    check("media pay arms: group send refusals") {
        count(
            block("private fun payFromGroup() {", 2400),
            "refuseGroupPay(",
        ) == 3
    }
    check("media pay arms: object send refusals") {
        count(
            block("private fun payFromInspectObject() {", 1600),
            "refuseObjectPay(",
        ) == 3
    }
    check("media pay arms: done refusals") {
        count(activity, "refuseProfilePay(when {") == 2 &&
            count(activity, "refuseGroupPay(when {") == 2 &&
            count(activity, "refuseObjectPay(when {") == 1
    }
    check("media pay arms: media no confirm stood") {
        block("if (mediaControlsOpen && keyboardField == null) {", 5200)
            .let {
                it.contains("session.controlMedia(id, face, action)") &&
                    it.contains("MediaControlsPanelHit.Back -> closeMediaControlsView()") &&
                    !it.contains("Armed")
            }
    }
    check("media pay arms: media callbacks judge identity") {
        block("private fun onMediaDownload(", 900)
            .contains("inspectObjectId == key.objectId") &&
            block("private fun onMediaPageNavigation(", 700)
                .contains("inspectObjectId == key.objectId")
    }
    check("media pay arms: pay landings stood") {
        block("private fun showPaymentOnProfile(", 700)
            .contains("disarmProfileArms(keep = profileArmKeyboardKeep())") &&
            block("private fun showPaymentOnMembership(", 900)
                .contains("disarmMembershipArms(keep = membershipArmKeyboardKeep())") &&
            block("private fun showObjectPayOnInspect(", 900)
                .contains("disarmInspectArms(")
    }
    check("media pay arms: switch closes stood") {
        block("private fun closePayObjectView() {", 300).let {
            it.contains("payObjectOpen = false") &&
                it.contains("payObjectSelected = null")
        } && block("private fun closeMediaControlsView() {", 300)
            .contains("mediaControlsOpen = false")
    }
    inventoryRadarChatStatusArmsChecks(seed)
}
