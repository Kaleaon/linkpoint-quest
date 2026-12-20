package app.linkpoint.quest.tools

import app.linkpoint.core.model.AvatarClassifiedDetail
import app.linkpoint.core.model.AvatarPickDetail
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.CLASSIFIED_TELEPORT_STATUS_NO_POSITION
import app.linkpoint.quest.xr.CoarseNearby
import app.linkpoint.quest.xr.CoarseNearbyEntry
import app.linkpoint.quest.xr.CoarseYou
import app.linkpoint.quest.xr.PICK_TELEPORT_STATUS_NO_POSITION
import app.linkpoint.quest.xr.TeleportHistoryEntry
import app.linkpoint.quest.xr.VrPanelGeometry
import app.linkpoint.quest.xr.VrPanelPose
import app.linkpoint.quest.xr.XrSamplePose
import app.linkpoint.quest.xr.classifiedTeleportDestination
import app.linkpoint.quest.xr.classifiedTeleportRefusal
import app.linkpoint.quest.xr.coarseNearbyFor
import app.linkpoint.quest.xr.coarseRadarPlotFor
import app.linkpoint.quest.xr.followControlFor
import app.linkpoint.quest.xr.panelRayHit
import app.linkpoint.quest.xr.parseTeleportFinish
import app.linkpoint.quest.xr.pickTeleportDestination
import app.linkpoint.quest.xr.pickTeleportRefusal
import app.linkpoint.quest.xr.planCaptureIndicator
import app.linkpoint.quest.xr.restoredTeleportHistory
import java.io.File
import java.util.UUID
import kotlin.math.abs

/**
 * ProbeHarness section 622 (M6 step 568)
 * lives in its own file, like sections
 * 332-621. UNVERIFIED-ON-DEVICE.
 *
 * Step 567 named the remaining shell
 * Double-to-Float narrowings survey.
 * Genuinely unsafe: the TeleportFinish
 * Location/LookAt vec3 (huge/NaN wire
 * real narrowed to Float infinity/NaN
 * arrival the re-enter loop acts on);
 * panelRayHit / aim laser / capture
 * indicator / FrameLoop aim laser
 * (finite pose past Float range ->
 * infinity, NaN comparisons false, a
 * NaN panel hit stood as a click);
 * classified/pick globals at/past 2^32
 * moduloing to a plausible local spot;
 * coarse slots outside the wire's u8
 * (Int differences overflow, a far
 * resident aliases as near, plotted and
 * followed); teleport-history restore
 * riding stored Ints through Float
 * (past 2^24 aliases a metre the form
 * then teleports to). Safe, left alone:
 * follow bearing (atan2 bounded, tick
 * finite-guards positions), resident
 * plate sin/cos (bounded), sky-dome
 * unit verts, terrain Int indices,
 * water angle (finite-checked) / time
 * (Long seconds fit Float), PBR channel
 * (coerced 0..1), audio volume (Int,
 * coerced), normalised quaternions
 * (components in [-1,1]), rig/touch/
 * sampler positions (Float-guarded in
 * steps 545-549), event/place/classified/
 * pick locals once bounded, scene head
 * (caller placeHeadPose Float-guards),
 * environment colours (render-only,
 * trunk-derived). Shell-owned only,
 * no SEAM entry.
 * Docs: docs/M6-DOUBLE-FLOAT-NARROWING.md.
 */
internal fun doubleFloatNarrowingChecks(
    seed: File,
) {
    // --- 622. M6, Double-to-Float
    // narrowing, step 568
    // (docs/M6-DOUBLE-FLOAT-NARROWING.md).
    check("TeleportFinish huge/NaN Location and LookAt take the absent default") {
        fun finish(location: Any?, lookAt: Any?) = parseTeleportFinish(
            mapOf(
                "Info" to listOf(
                    mapOf<String, Any?>(
                        "SimIP" to "10.0.0.2",
                        "SimPort" to 9001,
                        "Location" to location,
                        "LookAt" to lookAt,
                    ),
                ),
            ),
            99,
        )
        val ordinary = finish(
            listOf(128.5, 64.25, 30.0), listOf(0.0, 1.0, 0.0),
        )
        val huge = finish(
            listOf(1.0e300, 64.0, 30.0), listOf(Double.NaN, 1.0, 0.0),
        )
        val hugeLong = finish(
            listOf(Long.MAX_VALUE, 64L, 30L),
            listOf(0.0, Double.POSITIVE_INFINITY, 0.0),
        )
        val finiteHuge = finish(
            listOf(1.0e30, 64.0, 30.0), listOf(0.0, 1.0, 0.0),
        )
        ordinary != null &&
            ordinary.position.contentEquals(
                floatArrayOf(128.5f, 64.25f, 30f),
            ) &&
            huge != null &&
            huge.position.contentEquals(
                floatArrayOf(128f, 128f, 30f),
            ) &&
            huge.lookAt.contentEquals(floatArrayOf(0f, 1f, 0f)) &&
            hugeLong != null &&
            hugeLong.position.contentEquals(
                floatArrayOf(128f, 128f, 30f),
            ) &&
            hugeLong.lookAt.contentEquals(
                floatArrayOf(0f, 1f, 0f),
            ) &&
            finiteHuge != null &&
            finiteHuge.position.contentEquals(
                floatArrayOf(128f, 128f, 30f),
            )
    }
    check("panel ray past Float range hits nothing, ordinary hit exact") {
        val identity = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
        val panel = VrPanelPose(
            doubleArrayOf(0.0, 0.0, -1.2), identity,
        )
        fun aimAt(x: Double) = XrSamplePose(
            doubleArrayOf(x, 0.0, 0.0), identity, true,
        )
        val ordinary = panelRayHit(
            aimAt(0.0), panel, VrPanelGeometry.DEFAULT,
        )
        ordinary != null && ordinary.u == 0.5f &&
            ordinary.v == 0.5f &&
            panelRayHit(
                aimAt(1.0e300), panel, VrPanelGeometry.DEFAULT,
            ) == null &&
            panelRayHit(
                aimAt(0.0),
                VrPanelPose(
                    doubleArrayOf(0.0, 0.0, -1.0e300), identity,
                ),
                VrPanelGeometry.DEFAULT,
            ) == null
    }
    check("capture indicator past Float range plans nothing") {
        val identity = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
        planCaptureIndicator(
            doubleArrayOf(0.0, 1.66, 0.0), identity, true, true,
        )?.dots?.size == 2 &&
            planCaptureIndicator(
                doubleArrayOf(1.0e300, 1.66, 0.0),
                identity, true, true,
            ) == null &&
            planCaptureIndicator(
                doubleArrayOf(0.0, -1.0e300, 0.0),
                identity, true, false,
            ) == null
    }
    check("classified and pick globals at/past 2^32 refuse, just below reads") {
        val classified = AvatarClassifiedDetail(
            classifiedId = UUID(0, 1), creatorId = UUID(0, 2),
            creationDate = 0L, expirationDate = 0L,
            category = 0, name = "Sofa", description = "",
            parcelId = UUID(0, 3), parentEstate = 0L,
            snapshotId = UUID(0, 4), simName = "Haven",
            posGlobalX = 256128.4, posGlobalY = 256064.6,
            posGlobalZ = 22.0, parcelName = "",
            flags = 0, priceForListing = 0,
        )
        val pick = AvatarPickDetail(
            pickId = UUID(0, 1), creatorId = UUID(0, 2),
            topPick = false, parcelId = UUID(0, 3),
            name = "Home", description = "",
            snapshotId = UUID(0, 4), userName = "Peer",
            originalName = "Peer", simName = "Haven",
            posGlobalX = 256128.4, posGlobalY = 256064.6,
            posGlobalZ = 22.0, sortOrder = 0, enabled = true,
        )
        val justBelow = 4294967296.0 - 128.0
        classifiedTeleportDestination(classified) != null &&
            classifiedTeleportRefusal(
                classified.copy(posGlobalX = 4294967296.0),
            ) == CLASSIFIED_TELEPORT_STATUS_NO_POSITION &&
            classifiedTeleportDestination(
                classified.copy(posGlobalY = 1.0e300),
            ) == null &&
            classifiedTeleportDestination(
                classified.copy(posGlobalX = justBelow),
            )?.x == 128f &&
            pickTeleportDestination(pick) != null &&
            pickTeleportRefusal(
                pick.copy(posGlobalY = 4294967296.0),
            ) == PICK_TELEPORT_STATUS_NO_POSITION &&
            pickTeleportDestination(
                pick.copy(posGlobalX = 1.0e300),
            ) == null &&
            pickTeleportDestination(
                pick.copy(posGlobalY = justBelow),
            )?.y == 128f
    }
    check("coarse slots outside the wire byte never alias as near") {
        val self = UUID(0, 1)
        val other = UUID(0, 2)
        val ordinary = coarseNearbyFor(
            Incoming.CoarseLocations(
                listOf(
                    intArrayOf(128, 128, 10),
                    intArrayOf(255, 0, 255),
                ),
                0, listOf(self, other),
            ),
            self,
        )
        val aliased = coarseNearbyFor(
            Incoming.CoarseLocations(
                listOf(
                    intArrayOf(Int.MIN_VALUE, 128, 10),
                    intArrayOf(Int.MAX_VALUE, 128, 10),
                    intArrayOf(130, 128, 10),
                ),
                0, listOf(self, other, UUID(0, 3)),
            ),
            self,
        )
        val entryOut = coarseNearbyFor(
            Incoming.CoarseLocations(
                listOf(
                    intArrayOf(128, 128, 10),
                    intArrayOf(256, 128, 10),
                    intArrayOf(130, 128, 10),
                ),
                0, listOf(self, other, UUID(0, 3)),
            ),
            self,
        )
        val plot = coarseRadarPlotFor(
            CoarseNearby(
                listOf(
                    CoarseNearbyEntry(
                        other, Int.MAX_VALUE, 128, 40, 1f,
                    ),
                    CoarseNearbyEntry(
                        UUID(0, 3), 130, 128, 40, 2f,
                    ),
                ),
                CoarseYou(128, 128, 40),
            ),
        ) { "Resident" }
        ordinary.entries.single().let {
            it.xM == 255 && it.zM == 1020 &&
                abs(it.distanceM - 180.3f) < 0.1f
        } && aliased == CoarseNearby.EMPTY &&
            entryOut.entries.single().xM == 130 &&
            plot.residents.single().dxM == 2f
    }
    check("teleport history restore keeps stored coordinates exact") {
        val restored = restoredTeleportHistory(
            listOf(
                TeleportHistoryEntry("Haven", 128, 64, 30, 1000L),
                TeleportHistoryEntry(
                    "Far", 16777217, -16777217, 2147483647, 2000L,
                ),
                TeleportHistoryEntry("  ", 1, 2, 3, 3000L),
                TeleportHistoryEntry("HAVEN", 128, 64, 30, 4000L),
            ),
        )
        restored.entries.size == 2 &&
            restored.entries[0].let {
                it.region == "HAVEN" && it.x == 128 &&
                    it.atEpochMs == 4000L
            } && restored.entries[1].let {
                it.x == 16777217 && it.y == -16777217 &&
                    it.z == 2147483647
            }
    }
    check("follow bearing stays bounded at extreme finite positions") {
        val control = followControlFor(
            Vec3(-3.0e38f, -3.0e38f, 0f), 0f,
            Vec3(3.0e38f, 3.0e38f, 0f),
        )
        // atan2 of the Float differences
        // (which overflow to infinity) is
        // still pi/4, never NaN/infinity.
        control.yawOffsetRadians.isFinite() &&
            abs(control.yawOffsetRadians - 0.7853982f) < 0.001f &&
            followControlFor(
                Vec3(128f, 128f, 30f), 0f, Vec3(128f, 138f, 30f),
            ).yawOffsetRadians.isFinite()
    }
    check("narrowing guards stand in the shell files") {
        val base = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        fun read(name: String) = File(seed, base + name).readText()
        "maxAbs = 4096f" in read("VrEventQueue.kt") &&
            "it.toFloat().isFinite()" in read("PanelPointer.kt") &&
            "it.toFloat().isFinite()" in read("CaptureIndicator.kt") &&
            "it.toFloat().isFinite()" in read("FrameLoop.kt") &&
            "x >= 4294967296.0" in read("VrClassifiedTeleport.kt") &&
            "x >= 4294967296.0" in read("VrPickTeleport.kt") &&
            "it !in 0..255" in read("VrCoarseNearby.kt") &&
            "entry.x.toFloat()" !in read("VrTeleportHistoryStore.kt")
    }
}
