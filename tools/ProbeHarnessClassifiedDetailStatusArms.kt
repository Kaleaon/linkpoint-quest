package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 956 (M6 step 902)
 * lives in its own file, like sections
 * 332-955. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 901's candidate — any
 * remaining keep-on-refusal surface,
 * any confirm named by a line another
 * surface's landing can write. Every
 * armed confirm / draft / mark was
 * surveyed. Already stood, now pinned:
 * the classified detail's DELETE mark
 * and edit draft are a radio and
 * switches / landings disarm them
 * (step 893); composer- and picker-
 * visible drafts (group-invite picker,
 * role create composer, powers editor,
 * friend-rights editor, notice
 * composer, question picker, chat /
 * IM / group / dialog composers,
 * inventory and task-contents
 * destination pickers) retry named;
 * answer surfaces carry no arm. The
 * real set: the classified detail
 * carries only editDraftStanding,
 * never the draft text, so TAP EDIT
 * TO SEND is the sole naming — yet a
 * valid draft's NOT CONNECTED refusal
 * and the DONE refusals kept it lit
 * under the refusal, so the next EDIT
 * tap fired unnamed once the
 * connection moved. Shell-owned, no
 * SEAM. Docs:
 * docs/M6-CLASSIFIED-DETAIL-STATUS-
 * ARMS.md.
 */
internal fun classifiedDetailStatusArmsChecks(seed: File) {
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

    // --- 956. M6, classified-detail
    // status arms, step 902
    // (docs/M6-CLASSIFIED-DETAIL-
    // STATUS-ARMS.md).
    check("classified detail arms: doc referenced") {
        activity.contains("M6-CLASSIFIED-DETAIL-STATUS-")
    }
    check("classified detail arms: helper disarms first") {
        block("private fun refuseClassifiedDetailConfirm(", 400).let {
            val disarm = it.indexOf("disarmClassifiedDetailArms()")
            val write = it.indexOf("classifiedDetailStatus = text")
            disarm >= 0 && write > disarm &&
                it.contains("classifiedDetailStatusError = true")
        } && count(activity, "refuseClassifiedDetailConfirm(") == 13
    }
    check("classified detail arms: edit send refusals") {
        block("private fun editClassified() {", 2600).let {
            count(it, "refuseClassifiedDetailConfirm(") == 4 &&
                it.contains(
                    "refuseClassifiedDetailConfirm(\"NOT CONNECTED\")",
                ) &&
                it.contains("refuseClassifiedDetailConfirm(refusal)") &&
                !it.contains("classifiedDetailStatus = \"NOT CONNECTED\"")
        }
    }
    check("classified detail arms: done refusals") {
        block("private fun classifiedNameDone()", 700).let {
            count(it, "refuseClassifiedDetailConfirm(") == 1 &&
                it.contains(
                    "refuseClassifiedDetailConfirm(\"NO DETAIL YET\")",
                )
        } && block("private fun classifiedDescriptionDone()", 1100).let {
            count(it, "refuseClassifiedDetailConfirm(") == 2 &&
                it.contains("refuseClassifiedDetailConfirm(refusal)") &&
                it.contains(
                    "classifiedDetailStatus = CLASSIFIED_EDIT_SEND_LINE",
                ) &&
                !it.contains("refusal ?: CLASSIFIED_EDIT_SEND_LINE")
        }
    }
    check("classified detail arms: delete refusals") {
        block("private fun deleteClassified() {", 1800).let {
            count(it, "refuseClassifiedDetailConfirm(") == 3 &&
                it.contains(
                    "refuseClassifiedDetailConfirm(\"NOT CONNECTED\")",
                ) &&
                it.contains("CLASSIFIED_DELETE_ARM_LINE")
        }
    }
    check("classified detail arms: snapshot teleport refusals") {
        block("private fun openClassifiedSnapshot()", 900).let {
            it.contains(
                "refuseClassifiedDetailConfirm(refusal ?: \"NO SNAPSHOT\")",
            )
        } && block("private fun teleportFromClassified()", 900).let {
            it.contains(
                "refuseClassifiedDetailConfirm(refusal ?: \"CANNOT TELEPORT\")",
            )
        }
    }
    check("classified detail arms: naming line stands") {
        activity.contains("editDraftStanding = classifiedEditDraft?.let {") &&
            activity.contains("CLASSIFIED_EDIT_SEND_LINE") &&
            activity.contains("CLASSIFIED_EDIT_TYPE_NAME_LINE") &&
            activity.contains("CLASSIFIED_EDIT_TYPE_DESCRIPTION_LINE")
    }
    check("classified detail arms: stood pins") {
        block("private fun disarmClassifiedDetailArms(", 400).let {
            it.contains("classifiedDeletePending = null") &&
                it.contains("clearClassifiedEdit()")
        } && activity.contains("classifiedDetailArmKeyboardKeep(),") &&
            block("private fun handleClassifiedDetailClick(", 1200).let {
                count(it, "classifiedDeletePending = null") >= 3 &&
                    count(it, "clearClassifiedEdit()") >= 3
            }
    }
    check("classified detail arms: keyboard reopen left") {
        block("private fun editClassified() {", 2600).let {
            it.contains("val draftRefusal = validateClassifiedEdit") &&
                it.contains("classifiedDetailStatus = draftRefusal") &&
                it.contains(
                    "this.keyboardField = LoginFormField.CLASSIFIED_NAME",
                )
        }
    }
    check("classified detail arms: visible drafts left") {
        activity.contains("rolesForName = pending.inviteeName") &&
            activity.contains("createName = roleCreateName") &&
            activity.contains("editPowersMask = draftMask") &&
            block("private fun sendGroupNoticeFromComposer()", 900).let {
                it.contains("noticeComposeStatus = \"NOT CONNECTED\"") &&
                    !it.contains("refuseClassifiedDetailConfirm(")
            } && block("private fun applyFriendRights()", 900).let {
                it.contains("friendRightsStatus = \"NOT CONNECTED\"")
            }
    }
    // Section 957 lands here next run.
}
