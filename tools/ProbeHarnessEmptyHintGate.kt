package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.GroupMembersPanelMode
import app.linkpoint.quest.xr.GroupMembersPanelState
import app.linkpoint.quest.xr.LoginPrefill
import app.linkpoint.quest.xr.SavedAccountsPanelState
import app.linkpoint.quest.xr.renderGroupMembersPanelPixels
import app.linkpoint.quest.xr.renderSavedAccountsPanelPixels

/**
 * ProbeHarness section 397 (M6 step 343) lives in its
 * own file, like sections 332-396: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun emptyHintGateChecks() {
    fun region(
        pixels: ByteArray, width: Int, x0: Int, y0: Int,
        w: Int, h: Int,
    ): ByteArray {
        val out = ByteArray(w * h * 4)
        for (y in 0 until h) {
            System.arraycopy(
                pixels, ((y0 + y) * width + x0) * 4,
                out, y * w * 4, w * 4,
            )
        }
        return out
    }
    fun countPx(
        pixels: ByteArray, width: Int, x0: Int, y0: Int,
        w: Int, h: Int, r: Int, g: Int, b: Int,
    ): Int {
        var n = 0
        for (y in y0 until y0 + h) {
            for (x in x0 until x0 + w) {
                val o = (y * width + x) * 4
                if ((pixels[o].toInt() and 0xFF) == r &&
                    (pixels[o + 1].toInt() and 0xFF) == g &&
                    (pixels[o + 2].toInt() and 0xFF) == b
                ) {
                    n++
                }
            }
        }
        return n
    }
    // --- 397. M6, empty hints gate on the count, step
    // 343 (docs/M6-EMPTY-HINT-GATE.md).
    // Survey: the label-fit survey is exhausted (every
    // remaining bare centred label is fixed text, a
    // 99+-capped badge, or already fitted; the
    // remaining take(maxChars) sites are wrapped
    // lines / short fixed lines). The next genuine
    // gap: the saved-accounts hint and the role
    // picker's hint read "NO MATCHES" whenever a
    // filter query stood over an empty list — even
    // when the list itself was empty and there was
    // nothing to match — where every sibling list
    // (chat, friends, groups, offers, lures, and the
    // rest) gates the hint on its total/listed
    // count. Both now gate the same way; a query
    // over a non-empty list still reads NO MATCHES.
    // Saved hint: x 48, glyphs y 55..68.
    // Roles hint: centred, glyphs y 167..180.
    // LABEL_TEXT 203,213,225.
    fun saved(state: SavedAccountsPanelState): ByteArray =
        renderSavedAccountsPanelPixels(state, 1024, 512)
    fun savedHint(state: SavedAccountsPanelState): ByteArray =
        region(saved(state), 1024, 48, 55, 260, 14)
    fun roles(state: GroupMembersPanelState): ByteArray =
        renderGroupMembersPanelPixels(state, 1024, 512)
    fun rolesHint(state: GroupMembersPanelState): ByteArray =
        region(roles(state), 1024, 430, 167, 164, 14)
    val savedEmpty = SavedAccountsPanelState()
    val rolesEmpty = GroupMembersPanelState(
        mode = GroupMembersPanelMode.ROLES,
        rolesHasList = true,
    )
    check("empty hint gate: saved query over empty list keeps yet") {
        savedHint(
            SavedAccountsPanelState(
                filterQuery = "x", matchedCount = 0, totalCount = 0,
            ),
        ).contentEquals(savedHint(savedEmpty))
    }
    check("empty hint gate: saved query over saved list reads no matches") {
        !savedHint(
            SavedAccountsPanelState(
                filterQuery = "x", matchedCount = 0, totalCount = 2,
            ),
        ).contentEquals(savedHint(savedEmpty))
    }
    check("empty hint gate: saved empty hint stands") {
        countPx(saved(savedEmpty), 1024, 48, 55, 260, 14, 203, 213, 225) > 0
    }
    check("empty hint gate: saved matched row still draws") {
        !savedHint(
            SavedAccountsPanelState(
                accounts = listOf(LoginPrefill("grid", "Resident")),
                filterQuery = "x", matchedCount = 1, totalCount = 2,
            ),
        ).contentEquals(savedHint(savedEmpty))
    }
    check("empty hint gate: saved title counts unchanged") {
        // Only the hint is gated: the title still
        // carries "(0/0)" while the query stands.
        !region(
            saved(
                SavedAccountsPanelState(
                    filterQuery = "x", matchedCount = 0, totalCount = 0,
                ),
            ),
            1024, 300, 20, 424, 28,
        ).contentEquals(region(saved(savedEmpty), 1024, 300, 20, 424, 28))
    }
    check("empty hint gate: roles query over empty list keeps yet") {
        rolesHint(
            rolesEmpty.copy(rolesFilterQuery = "x", listedCount = 0),
        ).contentEquals(rolesHint(rolesEmpty))
    }
    check("empty hint gate: roles query over listed roles reads no matches") {
        !rolesHint(
            rolesEmpty.copy(rolesFilterQuery = "x", listedCount = 3),
        ).contentEquals(rolesHint(rolesEmpty))
    }
    check("empty hint gate: roles loading outranks the hint") {
        !rolesHint(
            rolesEmpty.copy(
                rolesHasList = false, rolesFilterQuery = "x",
            ),
        ).contentEquals(rolesHint(rolesEmpty))
    }
    check("empty hint gate: roles empty hint stands") {
        countPx(roles(rolesEmpty), 1024, 430, 167, 164, 14, 203, 213, 225) > 0
    }
    check("empty hint gate: invite roles picker gates the same") {
        val inviteEmpty = rolesEmpty.copy(
            mode = GroupMembersPanelMode.INVITE_ROLES,
        )
        rolesHint(
            inviteEmpty.copy(rolesFilterQuery = "x", listedCount = 0),
        ).contentEquals(rolesHint(inviteEmpty)) &&
            !rolesHint(
                inviteEmpty.copy(rolesFilterQuery = "x", listedCount = 3),
            ).contentEquals(rolesHint(inviteEmpty))
    }
}
