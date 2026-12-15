package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.SitPanelState
import app.linkpoint.quest.xr.VrSitState
import app.linkpoint.quest.xr.formatSitOffset
import app.linkpoint.quest.xr.renderSitPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 407 (M6 step 353) lives in its
 * own file, like sections 332-406: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: step 351 completed the object-sit handshake
 * but dropped the approval's camera eye/at offsets and
 * force-mouselook ask on the floor — decoded, carried,
 * never shown. Now VrSitState records them on CONFIRM
 * and the sit view names them in the hint band. The VR
 * rig is deliberately not moved: the tracked head is
 * the camera, and a stock-viewer offset would fight it.
 */
internal fun sitCameraChecks() {
    val seat = UUID.fromString("44444444-4444-4444-4444-444444444444")
    fun seated() = VrSitState.EMPTY.withTouchedObject(seat, 4242L)
        .afterSitOnObject(seat, 4242L)

    // --- 407. M6, the sit camera offsets, step 353
    // (docs/M6-SIT.md).
    check("sit camera starts absent, line blank") {
        VrSitState.EMPTY.sitCamera == null &&
            VrSitState.EMPTY.cameraLine == "" &&
            seated().cameraLine == ""
    }
    check("sit camera confirm records offsets and names them whole") {
        val s = seated().withSitConfirmed(
            Vec3(0f, 1.25f, 0.5f), Vec3(2f, 0f, 1f), false,
        )
        s.sitCamera?.eyeOffset == Vec3(0f, 1.25f, 0.5f) &&
            s.sitCamera?.atOffset == Vec3(2f, 0f, 1f) &&
            s.sitCamera?.forceMouselook == false &&
            s.cameraLine == "SIT CAMERA EYE 0.0 1.3 0.5 AT 2.0 0.0 1.0"
    }
    check("sit camera force-mouselook ask is named, not obeyed") {
        seated().withSitConfirmed(Vec3.ZERO, Vec3.ZERO, true)
            .cameraLine == "SIT CAMERA EYE 0.0 0.0 0.0 AT 0.0 0.0 0.0 MOUSELOOK"
    }
    check("sit camera confirm while standing is stale and dropped") {
        val s = VrSitState.EMPTY.withSitConfirmed(
            Vec3(1f, 1f, 1f), Vec3(1f, 1f, 1f), true,
        )
        s == VrSitState.EMPTY && s.cameraLine == ""
    }
    check("sit camera confirm while ground-sitting is stale and dropped") {
        val ground = VrSitState.EMPTY.afterSitOnGround()
        ground.withSitConfirmed(Vec3(1f, 0f, 0f), Vec3.ZERO, false) == ground
    }
    check("sit camera clears on a fresh object-sit request") {
        val s = seated().withSitConfirmed(Vec3(1f, 0f, 0f), Vec3.ZERO, false)
            .afterSitOnObject(seat, 4242L)
        s.sitCamera == null && s.cameraLine == ""
    }
    check("sit camera clears on stand and on ground sit") {
        val s = seated().withSitConfirmed(Vec3(1f, 0f, 0f), Vec3.ZERO, false)
        s.afterStandUp().sitCamera == null &&
            s.afterSitOnGround().sitCamera == null
    }
    check("sit camera clears on refusal, target stands for retry") {
        val s = seated().withSitConfirmed(Vec3(1f, 0f, 0f), Vec3.ZERO, true)
            .withSitRefused(1234L)
        s.sitCamera == null && s.cameraLine == "" &&
            s.touchedObjectId == seat
    }
    check("sit offset format: tenths, no negative zero, non-finite is a question mark") {
        formatSitOffset(Vec3(-1.26f, -0.04f, 12.34f)) == "-1.3 0.0 12.3" &&
            formatSitOffset(Vec3(Float.NaN, Float.POSITIVE_INFINITY, 0f)) == "? ? 0.0"
    }
    check("sit camera render draws the line in the hint band, blank without it") {
        fun bandDiffers(a: ByteArray, b: ByteArray): Boolean {
            // Hint band around y 356 at 1024x512 (0.6953*512).
            for (y in 350..375) {
                for (x in 0 until 1024) {
                    val i = (y * 1024 + x) * 4
                    if (a[i] != b[i] || a[i + 1] != b[i + 1] || a[i + 2] != b[i + 2]) {
                        return true
                    }
                }
            }
            return false
        }
        val without = renderSitPanelPixels(
            SitPanelState(sit = seated()), 1024, 512,
        )
        val with = renderSitPanelPixels(
            SitPanelState(
                sit = seated().withSitConfirmed(
                    Vec3(0f, 1f, 0.5f), Vec3(2f, 0f, 1f), true,
                ),
            ),
            1024, 512,
        )
        bandDiffers(without, with)
    }
}
