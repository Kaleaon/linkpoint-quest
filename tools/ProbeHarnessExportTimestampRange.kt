package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ChatKind
import app.linkpoint.quest.xr.ChatLine
import app.linkpoint.quest.xr.GroupLine
import app.linkpoint.quest.xr.GroupSession
import app.linkpoint.quest.xr.ImLine
import app.linkpoint.quest.xr.ImThread
import app.linkpoint.quest.xr.TeleportHistory
import app.linkpoint.quest.xr.TeleportHistoryEntry
import app.linkpoint.quest.xr.formatChatLogExport
import app.linkpoint.quest.xr.formatGroupLogExport
import app.linkpoint.quest.xr.formatImLogExport
import app.linkpoint.quest.xr.formatTeleportHistoryExport
import java.io.File
import java.util.TimeZone
import java.util.UUID

/**
 * ProbeHarness section 630 (M6 step 576)
 * lives in its own file, like sections
 * 332-629. UNVERIFIED-ON-DEVICE.
 *
 * Survey: shell date/time formatting
 * extremes over stored input (substring /
 * index arithmetic and quaternion
 * normalization surveyed first, both
 * guarded). Unsafe: every plain-text
 * export formatted its stored atEpochMs
 * Long unbounded — Long.MIN_VALUE
 * printed as a positive nine-digit BC
 * year with no era, aliasing an AD
 * date, and past-9999 years printed
 * wider than the yyyy the format
 * promises. Exact or absent now: a
 * stamp formats only in AD 1..9999 in
 * the formatter's zone, else the
 * existing "unknown". Safe, left:
 * noticeDate / utcDateOf civil dates
 * (signed year, overflow-free),
 * media position label (saturating
 * whole seconds, display), substring
 * sites (clamped / index-guarded),
 * normalizedPanelQuat family
 * (scaled, finite-checked).
 * Shell-owned only, no SEAM entry.
 * Docs: docs/M6-EXPORT-TIMESTAMP-RANGE.md.
 */
internal fun exportTimestampRangeChecks(
    seed: File,
) {
    // --- 630. M6, export timestamp
    // range, step 576
    // (docs/M6-EXPORT-TIMESTAMP-RANGE.md).
    val utc = TimeZone.getTimeZone("UTC")
    fun chatAt(at: Long): String =
        formatChatLogExport(
            listOf(
                ChatLine(
                    "Pyn", "hello", ChatKind.SAY,
                    own = false, atEpochMs = at,
                ),
            ),
            "Pyn Resident", utc,
        ).lines()[3]
    check("export ordinary stamp and zero unknown exact") {
        chatAt(1796790600000L) ==
            "[2026-12-09 04:30:00] [Local Chat] Pyn: hello" &&
            chatAt(0L) ==
            "[unknown] [Local Chat] Pyn: hello"
    }
    check("export Long.MAX_VALUE stamp reads unknown") {
        chatAt(Long.MAX_VALUE) ==
            "[unknown] [Local Chat] Pyn: hello"
    }
    check("export Long.MIN_VALUE stamp reads unknown, no BC alias") {
        chatAt(Long.MIN_VALUE) ==
            "[unknown] [Local Chat] Pyn: hello"
    }
    check("export year 9999 edge exact, past it unknown") {
        chatAt(253402300799000L) ==
            "[9999-12-31 23:59:59] [Local Chat] Pyn: hello" &&
            chatAt(253402300800000L) ==
            "[unknown] [Local Chat] Pyn: hello"
    }
    check("export year 1 edge exact, before it unknown") {
        chatAt(-62135769600000L) ==
            "[0001-01-01 00:00:00] [Local Chat] Pyn: hello" &&
            chatAt(-62135769600001L) ==
            "[unknown] [Local Chat] Pyn: hello"
    }
    check("export pre-epoch ordinary stamp bit-for-bit") {
        chatAt(-1000L) ==
            "[1969-12-31 23:59:59] [Local Chat] Pyn: hello"
    }
    check("im group teleport extremes read unknown") {
        val id = UUID(0L, 1L)
        val im = formatImLogExport(
            ImThread(
                peerId = id, peerName = "Pyn",
                lines = listOf(
                    ImLine(
                        "Pyn", "hi", own = false,
                        atEpochMs = Long.MAX_VALUE,
                    ),
                ),
            ),
            "Pyn Resident", utc,
        ).lines()[3]
        val group = formatGroupLogExport(
            GroupSession(
                sessionId = id, groupId = id,
                groupName = "Group",
                lines = listOf(
                    GroupLine(
                        "Pyn", "hi", own = false,
                        atEpochMs = Long.MIN_VALUE,
                    ),
                ),
            ),
            "Pyn Resident", utc,
        ).lines()[3]
        val teleport = formatTeleportHistoryExport(
            TeleportHistory(
                listOf(
                    TeleportHistoryEntry(
                        "Region", 128, 128, 20,
                        atEpochMs = Long.MAX_VALUE,
                    ),
                ),
            ),
            "Pyn Resident", utc,
        ).lines()[3]
        im.startsWith("[unknown]") &&
            group.startsWith("[unknown]") &&
            teleport.startsWith("[unknown]")
    }
    check("export timestamp sources exact or absent") {
        fun read(path: String) = File(seed, path).readText()
        val base = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        val chat = read(base + "VrChatExport.kt")
        val offer = read(base + "VrOfferExport.kt")
        val teleport = read(base + "VrTeleportHistoryExport.kt")
        "fun exportTimestampText(" in chat &&
            "GregorianCalendar.AD" in chat &&
            "year in 1..9999" in chat &&
            chat.countExportCalls() == 4 &&
            offer.countExportCalls() == 3 &&
            teleport.countExportCalls() == 1 &&
            "fmt.format(Date(" !in offer &&
            "fmt.format(Date(" !in teleport
    }
}

private fun String.countExportCalls(): Int =
    split("exportTimestampText(").size - 1
