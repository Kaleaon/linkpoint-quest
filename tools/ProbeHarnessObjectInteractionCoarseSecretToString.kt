package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.CoarseNearby
import app.linkpoint.quest.xr.CoarseNearbyEntry
import app.linkpoint.quest.xr.CoarseYou
import app.linkpoint.quest.xr.FollowControl
import app.linkpoint.quest.xr.FollowState
import app.linkpoint.quest.xr.FollowStatus
import app.linkpoint.quest.xr.FollowTarget
import app.linkpoint.quest.xr.FollowTick
import app.linkpoint.quest.xr.HighlightEdge
import app.linkpoint.quest.xr.ObjectDragEvent
import app.linkpoint.quest.xr.ObjectDragState
import app.linkpoint.quest.xr.ObjectHighlightPlan
import app.linkpoint.quest.xr.ObjectTouchHit
import app.linkpoint.quest.xr.ObjectTouchRay
import app.linkpoint.quest.xr.PanelPointerHand
import app.linkpoint.quest.xr.TouchHand
import app.linkpoint.quest.xr.TouchState
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 578 (M6 step 524)
 * lives in its own file, like sections
 * 332-577. UNVERIFIED-ON-DEVICE.
 *
 * The object interaction / coarse-nearby
 * survey named next found the aim ray and
 * its hit still printing the controller
 * origin, direction, hit point and face
 * coordinates whole, the drag events and
 * state their grab hit, offset and
 * position, the highlight plan its edges,
 * and the coarse feed the residents' and
 * our own region positions. Beside them
 * the Touch state nested its hands whole
 * and the follow types printed the
 * followed resident's name, position and
 * steering yaw. All sixteen now stand
 * redacted; the fields still carry the
 * real values. No check claims an object
 * interaction ran on a headset. Docs:
 * docs/M6-OBJECT-INTERACTION-COARSE-SECRET-TOSTRING.md.
 */
internal fun objectInteractionCoarseSecretToStringChecks(
    seed: File,
) {
    // --- 578. M6, object interaction /
    // coarse-nearby secret toString, step 524
    // (docs/M6-OBJECT-INTERACTION-COARSE-SECRET-TOSTRING.md).
    val secret = "Secret524"
    val pid = UUID(0L, 524L)
    val ray = ObjectTouchRay(
        Vec3(524.25f, 524.5f, 524.75f),
        Vec3(0.524f, 0f, -1f),
        true,
    )
    val hit = ObjectTouchHit(
        524L, 2, 524.25f,
        Vec3(524.25f, 524.5f, 524.75f),
        Vec3(0.524f, 0.25f, 0f),
        Vec3(0.524f, 0.75f, 0f),
        Vec3(0.524f, 0.5f, 0f),
    )
    check("touch ray and hit hide aim and face") {
        val words = listOf(ray, hit).toString()
        !words.contains("524.25") &&
            !words.contains("0.524") &&
            ray.toString()
                .contains("origin=<redacted>") &&
            ray.toString()
                .contains("direction=<redacted>") &&
            ray.toString().contains("valid=true") &&
            hit.toString().contains("localId=524") &&
            hit.toString().contains("faceIndex=2") &&
            hit.toString().contains("uv=<redacted>") &&
            hit.toString().contains("st=<redacted>") &&
            ray.origin.x == 524.25f &&
            hit.point.x == 524.25f &&
            hit.uv.x == 0.524f
    }
    val grabbed = ObjectDragEvent.Grabbed(
        hit, PanelPointerHand.RIGHT, pid,
        Vec3(524.25f, 0f, 0f), 524L,
    )
    val moved = ObjectDragEvent.Moved(
        hit, PanelPointerHand.RIGHT, pid,
        Vec3(524.25f, 0f, 0f),
        Vec3(524.5f, 524.75f, 0f),
        16L, true, 525L, hit,
    )
    val released = ObjectDragEvent.Released(
        hit, PanelPointerHand.RIGHT, 3, 526L, false,
    )
    val dragState = ObjectDragState(
        hovering = true,
        hand = PanelPointerHand.RIGHT,
        hit = hit,
        held = true,
        heldHit = hit,
        heldHand = PanelPointerHand.RIGHT,
        groundPlane = true,
        dragDistanceM = 524.25f,
        grabs = 1,
        updates = 3,
        releases = 0,
        events = 4,
        lastEvent = moved,
        sampledAtNs = 527L,
    )
    check("drag words hide grab hit and position") {
        val words = listOf(
            grabbed, moved, released, dragState,
        ).toString()
        !words.contains("524.25") &&
            !words.contains("0.524") &&
            grabbed.toString()
                .contains("hit=<redacted>") &&
            grabbed.toString()
                .contains("grabOffsetInitial=<redacted>") &&
            moved.toString()
                .contains("grabPosition=<redacted>") &&
            moved.toString()
                .contains("currentHit=<redacted:true>") &&
            moved.toString()
                .contains("groundPlane=true") &&
            released.toString()
                .contains("updatesSent=3") &&
            dragState.toString()
                .contains("hit=<redacted:true>") &&
            dragState.toString()
                .contains("dragDistanceM=<redacted>") &&
            dragState.toString()
                .contains("lastEvent=<redacted:true>") &&
            grabbed.grabOffsetInitial.x == 524.25f &&
            moved.grabPosition.x == 524.5f &&
            dragState.dragDistanceM == 524.25f
    }
    val edge = HighlightEdge(
        Vec3(524.25f, 524.5f, 524.75f),
        Quat(0.524f, 0f, 0f, 1f),
        Vec3(524.25f, 0.01f, 0.01f),
    )
    val plan = ObjectHighlightPlan(524L, true, listOf(edge))
    check("highlight words hide the outline") {
        val words = listOf(edge, plan).toString()
        !words.contains("524.25") &&
            !words.contains("0.524") &&
            edge.toString()
                .contains("center=<redacted>") &&
            edge.toString()
                .contains("rotation=<redacted>") &&
            plan.toString().contains("localId=524") &&
            plan.toString().contains("held=true") &&
            plan.toString()
                .contains("edges=<redacted:1>") &&
            edge.center.x == 524.25f &&
            plan.edges.size == 1
    }
    val entry = CoarseNearbyEntry(pid, 524, 125, 128, 12.5f)
    val you = CoarseYou(524, 126, 132)
    val nearby = CoarseNearby(listOf(entry), you)
    check("coarse words hide region positions") {
        val words = listOf(entry, you, nearby).toString()
        !words.contains("xM=524") &&
            !words.contains("yM=125") &&
            entry.toString().contains("xM=<redacted>") &&
            entry.toString()
                .contains("distanceM=12.5") &&
            you.toString().contains("xM=<redacted>") &&
            nearby.toString()
                .contains("entries=<redacted:1>") &&
            nearby.toString()
                .contains("you=<redacted:true>") &&
            entry.xM == 524 &&
            you.xM == 524 &&
            nearby.entries.size == 1
    }
    val touch = TouchState(
        TouchHand(0.524f, -0.524f, 1),
        TouchHand(-0.524f, 0.524f, 2),
        524L,
    )
    check("touch state hides its hands whole") {
        val word = touch.toString()
        !word.contains("0.524") &&
            word.contains("left=<redacted>") &&
            word.contains("right=<redacted>") &&
            word.contains("sampledAtNs=524") &&
            touch.left.thumbstickX == 0.524f &&
            touch.right.buttons == 2
    }
    val target = FollowTarget(
        pid, "$secret Resident",
        Vec3(524.25f, 524.5f, 524.75f), 524L,
    )
    val followState = FollowState(
        target, FollowStatus.FOLLOWING,
    )
    val control = FollowControl(524L, 0.524f)
    val tick = FollowTick(followState, control, false, true)
    check("follow words hide name position and yaw") {
        val words = listOf(
            target, followState, control, tick,
        ).toString()
        !words.contains(secret) &&
            !words.contains("524.25") &&
            !words.contains("0.524") &&
            target.toString()
                .contains("displayName=<redacted>") &&
            target.toString()
                .contains("position=<redacted>") &&
            followState.toString()
                .contains("target=<redacted:true>") &&
            followState.toString()
                .contains("status=FOLLOWING") &&
            control.toString()
                .contains("yawOffsetRadians=<redacted>") &&
            tick.toString()
                .contains("control=<redacted:true>") &&
            tick.toString().contains("running=true") &&
            target.displayName == "$secret Resident" &&
            target.position.x == 524.25f &&
            control.yawOffsetRadians == 0.524f
    }
    check("a list of the words hides every value") {
        val word = listOf(
            ray, hit, grabbed, moved, released,
            dragState, edge, plan, entry, you,
            nearby, touch, target, followState,
            control, tick,
        ).toString()
        !word.contains(secret) &&
            !word.contains("524.25") &&
            !word.contains("0.524") &&
            !word.contains("xM=524")
    }
    check("all sixteen words are overridden") {
        val xr = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        fun overrides(path: String): Int =
            File(seed, path).readText()
                .split("override fun toString").size - 1
        // Sixteen new overrides this step
        // (touch ray / hit, drag grabbed /
        // moved / released / state, highlight
        // edge / plan, coarse entry / you /
        // nearby, Touch state beside the
        // step-518 hands, follow target /
        // state / control / tick).
        overrides(xr + "VrObjectTouch.kt") == 2 &&
            overrides(xr + "VrObjectDrag.kt") == 4 &&
            overrides(xr + "VrObjectHighlight.kt") == 2 &&
            overrides(xr + "VrCoarseNearby.kt") == 3 &&
            overrides(xr + "TouchLocomotion.kt") == 3 &&
            overrides(xr + "VrFollow.kt") == 4
    }
}
