package app.linkpoint.quest.tools

import app.linkpoint.core.model.AvatarClassifiedDetail
import app.linkpoint.core.model.AvatarPickDetail
import app.linkpoint.quest.xr.classifiedDetailPositionText
import app.linkpoint.quest.xr.pickDetailPositionText
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 627 (M6 step 573)
 * lives in its own file, like sections
 * 332-626. UNVERIFIED-ON-DEVICE.
 *
 * Survey: shell roundToLong() and
 * Double/Float-to-Long conversions whose
 * result is acted on. Unsafe: the
 * classified/pick detail position text
 * (steps 359/381) — the coordinates are
 * the grid's unbounded wire doubles, and
 * a finite coordinate at or past 2^63
 * saturated roundToLong() to
 * Long.MAX_VALUE (below -2^63 to
 * Long.MIN_VALUE), so distinct wire
 * positions read one guessed metre.
 * Outside the Long range a coordinate
 * now reads "-", the non-finite absent
 * form. Safe, left: the classified/pick
 * teleports (bounded, steps 566-568),
 * event teleport (566-567), wire Long
 * parsers (566), media volume tenths
 * (571), stereo frame budget (trunk
 * constant), vendored DiskByteCache
 * water marks (limit/ratio clamped,
 * trunk-owned). Shell-owned only, no
 * SEAM entry.
 * Docs: docs/M6-POSITION-ROUND-SATURATION.md.
 */
internal fun positionRoundSaturationChecks(
    seed: File,
) {
    // --- 627. M6, position round saturation,
    // step 573
    // (docs/M6-POSITION-ROUND-SATURATION.md).
    val id = UUID.fromString(
        "11111111-1111-1111-1111-111111111111",
    )
    val classified = AvatarClassifiedDetail(
        classifiedId = id, creatorId = id,
        creationDate = 0L, expirationDate = 0L,
        category = 0, name = "Sofa",
        description = "", parcelId = id,
        parentEstate = 0L, snapshotId = id,
        simName = "Haven",
        posGlobalX = 256_128.4,
        posGlobalY = 256_064.6,
        posGlobalZ = 22.0,
        parcelName = "", flags = 0,
        priceForListing = 0,
    )
    val pick = AvatarPickDetail(
        pickId = id, creatorId = id,
        topPick = false, parcelId = id,
        name = "Home", description = "",
        snapshotId = id, userName = "",
        originalName = "", simName = "Haven",
        posGlobalX = 1000.4,
        posGlobalY = 2000.6,
        posGlobalZ = 30.0,
        sortOrder = 0, enabled = true,
    )
    check("classified ordinary position exact") {
        classifiedDetailPositionText(classified) ==
            "256128, 256065, 22" &&
            classifiedDetailPositionText(
                classified.copy(
                    posGlobalX = -0.4,
                    posGlobalY = 0.5,
                ),
            ) == "0, 1, 22"
    }
    check("pick ordinary position exact") {
        pickDetailPositionText(pick) ==
            "1000, 2001, 30" &&
            pickDetailPositionText(
                pick.copy(
                    posGlobalX = -0.4,
                    posGlobalY = 0.5,
                ),
            ) == "0, 1, 30"
    }
    check("classified at/past 2^63 reads dash") {
        classifiedDetailPositionText(
            classified.copy(
                posGlobalX = 9223372036854775808.0,
            ),
        ) == "-, 256065, 22" &&
            classifiedDetailPositionText(
                classified.copy(posGlobalX = 1.0e30),
            ) == "-, 256065, 22"
    }
    check("pick at/past 2^63 reads dash") {
        pickDetailPositionText(
            pick.copy(
                posGlobalY = 9223372036854775808.0,
            ),
        ) == "1000, -, 30" &&
            pickDetailPositionText(
                pick.copy(posGlobalY = 1.0e30),
            ) == "1000, -, 30"
    }
    check("just below 2^63 rounds exact") {
        // The largest Double below 2^63.
        val below = 9223372036854774784.0
        classifiedDetailPositionText(
            classified.copy(posGlobalX = below),
        ) == "9223372036854774784, 256065, 22" &&
            pickDetailPositionText(
                pick.copy(posGlobalX = below),
            ) == "9223372036854774784, 2001, 30"
    }
    check("Long.MIN_VALUE exact, below reads dash") {
        val min = -9223372036854775808.0
        val below = min - 2048.0
        classifiedDetailPositionText(
            classified.copy(posGlobalZ = min),
        ) == "256128, 256065, -9223372036854775808" &&
            classifiedDetailPositionText(
                classified.copy(posGlobalZ = below),
            ) == "256128, 256065, -" &&
            pickDetailPositionText(
                pick.copy(posGlobalZ = below),
            ) == "1000, 2001, -"
    }
    check("non-finite dash, neighbours stand") {
        classifiedDetailPositionText(
            classified.copy(
                posGlobalX = Double.NaN,
                posGlobalY = Double.POSITIVE_INFINITY,
            ),
        ) == "-, -, 22" &&
            pickDetailPositionText(
                pick.copy(
                    posGlobalX = Double.NEGATIVE_INFINITY,
                ),
            ) == "-, 2001, 30"
    }
    check("position sources guard the Long range") {
        fun read(path: String) = File(seed, path).readText()
        val base = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        "value < 9223372036854775808.0" in
            read(base + "VrClassifiedDetail.kt") &&
            "value < 9223372036854775808.0" in
            read(base + "VrPickDetail.kt")
    }
}
