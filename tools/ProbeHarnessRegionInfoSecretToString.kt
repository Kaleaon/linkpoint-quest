package app.linkpoint.quest.tools

import app.linkpoint.quest.session.RegionChange
import app.linkpoint.quest.session.RegionConnectResult
import app.linkpoint.quest.session.RegionInfo
import java.io.File

/**
 * ProbeHarness section 585 (M6 step 531)
 * lives in its own file, like sections
 * 332-584. UNVERIFIED-ON-DEVICE.
 *
 * RegionFacts and the crossing facts were
 * redacted at steps 492/493, but RegionInfo
 * — the region the wearer is actually in —
 * still printed its name, handle and the
 * wearer's position / look direction whole,
 * and Connected / Crossed nested it. Later
 * surveys redacted coarse positions (524)
 * and teleport destinations (526); where
 * the wearer stands is the same fact.
 * Docs: docs/M6-REGION-INFO-SECRET-TOSTRING.md.
 */
internal fun regionInfoSecretToStringChecks(
    seed: File,
) {
    // --- 585. M6, region info secret
    // toString, step 531
    // (docs/M6-REGION-INFO-SECRET-TOSTRING.md).
    val info = RegionInfo(
        "Secret Region 531", 13, 20f, 987654321L,
        floatArrayOf(11f, 22f, 33f),
        floatArrayOf(0f, 1f, 0f),
    )
    check("region info word hides the region name") {
        !info.toString().contains("Secret Region 531")
    }
    check("region info word hides handle and position") {
        !info.toString().contains("987654321") &&
            !info.toString().contains("11.0") &&
            info.toString().contains("position=<redacted>") &&
            info.toString().contains("lookAt=<redacted>")
    }
    check("region info word keeps access and water") {
        info.toString().contains("simAccess=13") &&
            info.toString().contains("waterHeight=20.0") &&
            info.toString().contains("terrain=null")
    }
    check("region info fields still reach their readers") {
        info.name == "Secret Region 531" &&
            info.regionHandle == 987654321L &&
            info.position.contentEquals(
                floatArrayOf(11f, 22f, 33f),
            )
    }
    check("connected word inherits the redaction") {
        val word =
            RegionConnectResult.Connected(info).toString()
        !word.contains("Secret Region 531") &&
            word.contains("name=<redacted>")
    }
    check("crossed word inherits, count stays") {
        val word =
            RegionChange.Crossed(info, 3).toString()
        !word.contains("Secret Region 531") &&
            word.contains("crossingCount=3")
    }
    check("empty-name region still redacts, no crash") {
        val word = RegionInfo(
            "", 0, 20f, 0L,
            floatArrayOf(), floatArrayOf(),
        ).toString()
        word.contains("name=<redacted>") &&
            word.contains("simAccess=0")
    }
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/session/RegionConnect.kt",
    ).readText()
    check("the override stands in source") {
        src.contains("RegionInfo(name=<redacted>, ")
    }
}
