package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 955 (M6 step 901)
 * lives in its own file, like sections
 * 332-954. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 900's candidate — the
 * role-edit (rename / description /
 * title) and membership create /
 * powers drafts in their own detail /
 * sub-views, and any confirm named by
 * a line another surface's landing
 * can write. Already stood, now
 * pinned: the four detail confirms
 * are a radio and switches / landings
 * disarm them (step 892), the Everyone
 * refusals already disarmed, the
 * create composer and powers editor
 * carry their drafts visible in their
 * own sub-views so a refused CREATE /
 * APPLY retries named, and the invite
 * send is picker-named. The real set:
 * the role detail carries only the
 * buttons' light, never the draft
 * text, so the APPLY line after DONE
 * is the sole naming — yet every
 * refused rename / description /
 * title send kept its draft lit under
 * the refusal, the DONE refusals kept
 * theirs, and the delete validation
 * refusal kept its pending mark, so
 * the next tap fired unnamed once the
 * connection moved. Shell-owned, no
 * SEAM. Docs:
 * docs/M6-ROLE-EDIT-STATUS-ARMS.md.
 */
internal fun roleEditStatusArmsChecks(seed: File) {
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

    // --- 955. M6, role-edit status
    // arms, step 901
    // (docs/M6-ROLE-EDIT-STATUS-
    // ARMS.md).
    check("role edit arms: doc referenced") {
        activity.contains("M6-ROLE-EDIT-STATUS-ARMS")
    }
    check("role edit arms: helper disarms first") {
        block("private fun refuseRolesConfirm(", 300).let {
            val disarm = it.indexOf("disarmRolesArms()")
            val write = it.indexOf("rolesStatus = text")
            disarm >= 0 && write > disarm
        } && block("private fun finishRoleEditDone(", 700).let {
            it.contains("refuseRolesConfirm(\"ROLE NO LONGER HERE\")") &&
                it.contains("refuseRolesConfirm(refusal)") &&
                it.contains("disarmRolesArms(keep = keep)")
        }
    }
    check("role edit arms: rename refusals") {
        block("private fun renameGroupRole(", 900).let {
            count(it, "refuseRolesConfirm(") == 2 &&
                it.contains("refuseRolesConfirm(refusal)") &&
                it.contains("refuseRolesConfirm(\"NOT CONNECTED\")") &&
                !it.contains("rolesStatus = refusal")
        }
    }
    check("role edit arms: description title refusals") {
        block("private fun editGroupRoleDescription(", 900).let {
            count(it, "refuseRolesConfirm(") == 2 &&
                !it.contains("rolesStatus = \"NOT CONNECTED\"")
        } && block("private fun editGroupRoleTitle(", 900).let {
            count(it, "refuseRolesConfirm(") == 2 &&
                !it.contains("rolesStatus = \"NOT CONNECTED\"")
        }
    }
    check("role edit arms: delete refusals") {
        block("private fun deleteGroupRole(", 1100).let {
            count(it, "refuseRolesConfirm(") == 2 &&
                it.contains("refuseRolesConfirm(refusal)") &&
                it.contains("refuseRolesConfirm(\"NOT CONNECTED\")")
        } && count(activity, "refuseRolesConfirm(") == 11
    }
    check("role edit arms: done refusals") {
        count(activity, "finishRoleEditDone(") == 4 &&
            activity.contains("\"rename\", openRole == null, refusal") &&
            activity.contains(
                "\"description\", openRole == null, refusal",
            ) &&
            activity.contains("\"title\", openRole == null, refusal")
    }
    check("role edit arms: done naming stands") {
        activity.contains("\"APPLY RENAME TO \$roleRenameDraft\"") &&
            activity.contains(
                "\"APPLY DESCRIPTION TO \$roleDescriptionDraft\"",
            ) &&
            activity.contains("\"APPLY TITLE TO \$roleTitleDraft\"") &&
            activity.contains("\"CLEAR DESCRIPTION\"") &&
            activity.contains("\"CLEAR TITLE\"")
    }
    check("role edit arms: stood pins") {
        activity.contains("disarmRolesArms(keep = \"rename\")") &&
            activity.contains("disarmRolesArms(keep = \"delete\")") &&
            activity.contains("\"CANNOT RENAME EVERYONE\"") &&
            activity.contains("\"COULD NOT LOAD\"") &&
            activity.contains("renameLit = roleRenameRoleId == openRole.id")
    }
    check("role edit arms: composer visible left") {
        activity.contains("createName = roleCreateName") &&
            activity.contains("createPowersMask = roleCreatePowers.mask") &&
            block("private fun createGroupRole(", 1100).let {
                it.contains("rolesStatus = \"NOT CONNECTED\"") &&
                    !it.contains("refuseRolesConfirm(")
            }
    }
    check("role edit arms: powers editor visible left") {
        activity.contains("editPowersMask = draftMask") &&
            activity.contains(
                "editPowersLit = validateRolePowers(openRole, draftMask) == null",
            ) &&
            block("private fun editGroupRolePowers(", 900).let {
                it.contains("rolesStatus = \"NOT CONNECTED\"") &&
                    !it.contains("refuseRolesConfirm(")
            } &&
            activity.contains("rolesForName = pending.inviteeName")
    }
    classifiedDetailStatusArmsChecks(seed)
}
