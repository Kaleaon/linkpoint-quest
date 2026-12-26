package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.OBJECT_DRAG_MAX_SAMPLE_GAP_NS
import app.linkpoint.quest.xr.ObjectDrag
import app.linkpoint.quest.xr.ObjectDragEvent
import app.linkpoint.quest.xr.ObjectTouchRay
import app.linkpoint.quest.xr.PanelPointerHand
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 893 (M6 step 839)
 * lives in its own file, like sections
 * 332-892. UNVERIFIED-ON-DEVICE.
 *
 * Survey: the object drag only steps on
 * a solved capture frame, so a capture
 * feed that failed for good left a held
 * grab standing forever — the trigger
 * release could never be seen, the sim
 * never got its ObjectDeGrab, and the
 * laser + highlight froze on the held
 * object. The face feed got its freshness
 * window in step 838; the drag had none.
 * Step 839 expires a standing drag after
 * OBJECT_DRAG_MAX_SAMPLE_GAP_NS without a
 * fresh sample, releasing a held grab as
 * cancelled. Shell-owned, no SEAM. Docs:
 * docs/M6-OBJECT-DRAG-EXPIRY.md.
 */
private val expiryDragOrigin = Vec3(128.3f, 127.7f, 31.2f)
private val expiryDragDir = Vec3(1f, 0f, 0f)
private val expiryDragBox = SimObject(
    localId = 4242L,
    fullId = UUID.fromString("55555555-5555-5555-5555-555555555555"),
    position = Vec3(130f, 127.7f, 31.2f),
    rotation = Quat.IDENTITY,
    scale = Vec3(1f, 1f, 1f),
)

private fun expiryDragGrabbed(atNs: Long): ObjectDrag {
    val drag = ObjectDrag()
    val ray = ObjectTouchRay(expiryDragOrigin, expiryDragDir, true)
    drag.step(ray, ray, 0f, 1.0f, listOf(expiryDragBox), atNs)
    return drag
}

internal fun objectDragExpiryChecks(seed: File) {
    // --- 893. M6, object drag expiry, step 839
    // (docs/M6-OBJECT-DRAG-EXPIRY.md).
    check("drag expiry: the sample-gap window is half a second") {
        OBJECT_DRAG_MAX_SAMPLE_GAP_NS == 500_000_000L
    }
    check("drag expiry: a brief dropout keeps the hold, boundary included") {
        val drag = expiryDragGrabbed(1_000_000_000L)
        drag.expireStale(1_000_000_000L + OBJECT_DRAG_MAX_SAMPLE_GAP_NS) == null &&
            drag.lastState?.held == true && drag.holdsExpired == 0 &&
            drag.releases == 0
    }
    check("drag expiry: a lost feed releases the grab as cancelled") {
        val drag = expiryDragGrabbed(1_000_000_000L)
        val release = drag.expireStale(
            1_000_000_001L + OBJECT_DRAG_MAX_SAMPLE_GAP_NS,
        )
        release != null && release.cancelled &&
            release.hand == PanelPointerHand.RIGHT &&
            release.hit.localId == 4242L && release.updatesSent == 0 &&
            drag.lastState == null && drag.holdsExpired == 1 &&
            drag.releases == 1 && drag.events == 2
    }
    check("drag expiry: expiring before any step is a no-op") {
        val drag = ObjectDrag()
        drag.expireStale(5_000_000_000L) == null &&
            drag.lastState == null && drag.holdsExpired == 0 &&
            drag.events == 0
    }
    check("drag expiry: a hover-only state clears with no release") {
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(expiryDragOrigin, expiryDragDir, true)
        drag.step(ray, ray, 0f, 0f, listOf(expiryDragBox), 1_000_000_000L)
        val hovering = drag.lastState?.hovering == true
        val release = drag.expireStale(2_000_000_000L)
        hovering && release == null && drag.lastState == null &&
            drag.holdsExpired == 0 && drag.events == 0
    }
    check("drag expiry: a clock that ran backwards expires the hold") {
        val drag = expiryDragGrabbed(1_000_000_000L)
        val release = drag.expireStale(999_999_999L)
        release != null && release.cancelled && drag.holdsExpired == 1
    }
    check("drag expiry: a fresh step refreshes the window") {
        val drag = expiryDragGrabbed(1_000_000_000L)
        val ray = ObjectTouchRay(expiryDragOrigin, expiryDragDir, true)
        drag.step(ray, ray, 0f, 1.0f, listOf(expiryDragBox), 1_400_000_000L)
        val kept = drag.expireStale(1_800_000_000L)
        val dropped = drag.expireStale(1_900_000_001L)
        kept == null && dropped != null && drag.holdsExpired == 1
    }
    check("drag expiry: a trigger still held after expiry does not re-grab") {
        val drag = expiryDragGrabbed(1_000_000_000L)
        drag.expireStale(2_000_000_000L)
        val ray = ObjectTouchRay(expiryDragOrigin, expiryDragDir, true)
        val heldOn = drag.step(ray, ray, 0f, 1.0f, listOf(expiryDragBox), 2_100_000_000L)
        drag.step(ray, ray, 0f, 0f, listOf(expiryDragBox), 2_200_000_000L)
        val fresh = drag.step(ray, ray, 0f, 1.0f, listOf(expiryDragBox), 2_300_000_000L)
        !heldOn.held && heldOn.grabs == 1 && fresh.held && fresh.grabs == 2
    }
    check("drag expiry: an idle release is never expired twice") {
        val drag = expiryDragGrabbed(1_000_000_000L)
        val idle = drag.idle(0f, 1.0f, 1_100_000_000L)
        val expired = drag.expireStale(3_000_000_000L)
        idle != null && expired == null && drag.releases == 1 &&
            drag.holdsExpired == 0
    }
    check("drag expiry: the frame loop expires on a failed capture sample") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/FrameLoop.kt",
        ).readText()
        val expire = src.indexOf(
            "val release = objectDrag.expireStale(wait.predictedDisplayTimeNs)",
        )
        val face = src.indexOf("// 6c. Face sampling")
        expire >= 0 && face > expire &&
            src.contains("framesObjectDragExpired++") &&
            src.contains("deliverDragRelease(release)")
    }
}
