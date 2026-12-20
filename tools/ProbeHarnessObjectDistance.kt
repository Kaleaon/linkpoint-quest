package app.linkpoint.quest.tools

import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.AreaSearchHit
import app.linkpoint.quest.xr.ObjectRow
import app.linkpoint.quest.xr.areaSearchCandidates
import app.linkpoint.quest.xr.areaSearchFilter
import app.linkpoint.quest.xr.areaSearchRowText
import app.linkpoint.quest.xr.distanceMetresText
import app.linkpoint.quest.xr.objectDistanceM
import app.linkpoint.quest.xr.objectRowText
import app.linkpoint.quest.xr.objectRows
import app.linkpoint.quest.xr.objectsFilter
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 624 (M6 step 570)
 * lives in its own file, like sections
 * 332-623. UNVERIFIED-ON-DEVICE.
 *
 * Survey: the shell distance producers
 * left as display-only in step 569.
 * Genuinely unsafe: the objects list and
 * Area Search computed sqrt(dx*dx+...)
 * unguarded — a non-finite snapshot
 * position or self position made the
 * distance NaN, which the row text's
 * toInt() read as a guessed "0 m" (the
 * row's own rule says a missing fact
 * reads as absent) and the filter matched
 * as "0 m"; a huge finite separation
 * overflowed the squared sum to infinity
 * and read as saturated Int.MAX_VALUE
 * metres; the candidate sort keyed on the
 * same NaN/infinity. Safe, left alone:
 * follow / walk-to-sit / radar / presence
 * distances (finite-checked after the
 * sqrt, range-bounded), coarse-nearby
 * (wire u8 slots), give-recipient and
 * radar rows (distances already bounded
 * by the presence/radar ranges).
 * Shell-owned only, no SEAM entry.
 * Docs: docs/M6-OBJECT-DISTANCE.md.
 */
internal fun objectDistanceChecks(
    seed: File,
) {
    // --- 624. M6, object distance,
    // step 570 (docs/M6-OBJECT-DISTANCE.md).
    val self = floatArrayOf(128f, 128f, 30f)
    check("object distance ordinary exact") {
        objectDistanceM(Vec3(131f, 132f, 30f), self) == 5f &&
            objectDistanceM(Vec3(128f, 128f, 30f), self) == 0f &&
            objectDistanceM(Vec3(131f, 132f, 30f), null) == null &&
            objectDistanceM(Vec3(131f, 132f, 30f), floatArrayOf(1f)) == null
    }
    check("object distance non-finite refuses") {
        objectDistanceM(Vec3(Float.NaN, 128f, 30f), self) == null &&
            objectDistanceM(
                Vec3(Float.POSITIVE_INFINITY, 128f, 30f), self,
            ) == null &&
            objectDistanceM(
                Vec3(131f, 132f, 30f),
                floatArrayOf(Float.NaN, 128f, 30f),
            ) == null &&
            objectDistanceM(
                Vec3(131f, 132f, 30f),
                floatArrayOf(128f, Float.NEGATIVE_INFINITY, 30f),
            ) == null
    }
    check("object distance squared-sum overflow refuses") {
        objectDistanceM(Vec3(1.0e20f, 128f, 30f), self) == null &&
            objectDistanceM(Vec3(-1.0e20f, -1.0e20f, 30f), self) == null &&
            (objectDistanceM(Vec3(1.0e18f, 128f, 30f), self) ?: 0f) > 1.0e17f
    }
    check("distance metres text ordinary exact") {
        distanceMetresText(0f) == "0 m" &&
            distanceMetresText(12.9f) == "12 m" &&
            distanceMetresText(2147483520f) == "2147483520 m" &&
            distanceMetresText(null) == null
    }
    check("distance metres text refuses saturation") {
        distanceMetresText(2147483648f) == null &&
            distanceMetresText(3.0e9f) == null &&
            distanceMetresText(Float.POSITIVE_INFINITY) == null &&
            distanceMetresText(Float.NaN) == null &&
            distanceMetresText(-1f) == null
    }
    check("object rows carry no guessed distance") {
        val near = SimObject(
            localId = 1, fullId = UUID(0, 1),
            position = Vec3(131f, 132f, 30f),
        )
        val nan = SimObject(
            localId = 2, fullId = UUID(0, 2),
            position = Vec3(Float.NaN, 128f, 30f),
        )
        val far = SimObject(
            localId = 3, fullId = UUID(0, 3),
            position = Vec3(1.0e20f, 128f, 30f),
        )
        val rows = objectRows(listOf(nan, far, near), self)
        rows.map { it.localId } == listOf(1L, 2L, 3L) &&
            rows[0].distanceM == 5f &&
            rows[1].distanceM == null &&
            rows[2].distanceM == null &&
            objectRowText(rows[0]).endsWith(" - 5 m") &&
            !objectRowText(rows[1]).contains(" m") &&
            objectsFilter(rows, "0 m").isEmpty() &&
            objectsFilter(rows, "5 m").map { it.localId } == listOf(1L)
    }
    check("area search candidates and hits refuse bad distance") {
        val near = SimObject(
            localId = 1, fullId = UUID(0, 1),
            position = Vec3(131f, 132f, 30f),
        )
        val nan = SimObject(
            localId = 2, fullId = UUID(0, 2),
            position = Vec3(Float.NaN, 128f, 30f),
        )
        val candidates = areaSearchCandidates(listOf(nan, near), self)
        val hit = AreaSearchHit(
            2, UUID(0, 2), "Chair", "Prim", null, Float.NaN,
        )
        val huge = AreaSearchHit(
            3, UUID(0, 3), "Chair", "Prim", null, 3.0e9f,
        )
        candidates.map { it.localId } == listOf(1L, 2L) &&
            areaSearchRowText(hit) == "\"Chair\" - Prim #2" &&
            areaSearchRowText(huge) == "\"Chair\" - Prim #3" &&
            areaSearchFilter(listOf(hit, huge), "0 m").isEmpty() &&
            areaSearchFilter(
                listOf(hit, huge), "2147483647 m",
            ).isEmpty()
    }
    check("distance guards stand in the shell files") {
        fun read(path: String) = File(seed, path).readText()
        val base = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        "fun objectDistanceM" in read(base + "VrObjects.kt") &&
            "it < 2147483648f" in read(base + "VrObjects.kt") &&
            "objectDistanceM(it.position, self)" in
            read(base + "VrAreaSearch.kt") &&
            "distanceMetresText(hit.distanceM)" in
            read(base + "VrAreaSearch.kt") &&
            ObjectRow(1, null, "Prim", null, Float.NaN)
                .let { objectRowText(it) } == "Prim #1"
    }
}
