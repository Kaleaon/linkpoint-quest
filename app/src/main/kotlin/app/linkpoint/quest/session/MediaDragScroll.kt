package app.linkpoint.quest.session

import app.linkpoint.core.scene.ObjectMediaPlayback.MediaImplState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlaybackState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlugin
import app.linkpoint.quest.render.MediaFaceKey
import java.util.UUID
import kotlin.math.hypot

/**
 * M6 step 414 — drag-scroll into a focused
 * media page (docs/M6-MEDIA-DRAG-SCROLL.md).
 *
 * Steps 411/413 delivered a click as an
 * immediate down+up pair on the trigger
 * press edge, so a held trigger could never
 * scroll the page: the press was already
 * released into the page before the pointer
 * moved. This file is the pure half of the
 * unified gesture that replaces that pair:
 * a DELIVERED press on a live WEB page
 * dispatches DOWN and holds it; pointer
 * movement past [MEDIA_DRAG_THRESHOLD_PX]
 * turns the hold into a drag (MOVE events
 * mapped through step 411's st -> page
 * mapping); the trigger release dispatches
 * UP at the last point. A press released
 * under the threshold is exactly the click
 * steps 411/413 delivered — down+up at
 * (nearly) one point — so a tap stays a
 * click and no page sees a click followed
 * by a second, separate drag gesture.
 *
 * Honesty rules, recorded not faked:
 * - Only a live page begins a touch:
 *   plugin WEB, state PLAYING, not failed,
 *   a real frame landed (`needsNewTexture`
 *   false — the face has switched to the
 *   page). VIDEO, LOADING, PAUSED, STOPPED
 *   and FAILED faces begin nothing; the
 *   object drag then stands as it did, and
 *   no DOWN is claimed into a page that
 *   cannot receive it. The Android source
 *   re-checks its own guards (standing WEB
 *   decoder, URL pinned, page finished,
 *   not paused) at dispatch.
 * - The URL is pinned at DOWN: every phase
 *   carries it, so a decoder replaced
 *   mid-drag drops the rest whole.
 * - Movement maps through the same
 *   fractional-wrap st mapping as the
 *   click (step 411): crossing a TE repeat
 *   boundary jumps across the page, which
 *   is what the tiled texture shows. A
 *   malformed st moves nothing and does
 *   not end the touch.
 * - Pointer off the struck face moves
 *   nothing (the caller passes no st);
 *   the touch stands and UP lands at the
 *   last point on the page. No clamped
 *   edge point is invented from a hit
 *   that is not on the face.
 * - One touch at a time: beginning a new
 *   one answers the old one's CANCEL
 *   first, so a page never holds a press
 *   this shell has forgotten.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** One phase of a wearer touch into a media page. */
enum class MediaTouchPhase { DOWN, MOVE, UP, CANCEL }

/**
 * Page pixels the pointer must travel from
 * the DOWN point before the hold reads as
 * a drag rather than a tap. In texture
 * (= page) pixels, the mapping's own unit;
 * a shell choice, not a pinned viewer
 * value.
 */
const val MEDIA_DRAG_THRESHOLD_PX: Float = 12f

/**
 * True when [impl] is a live WEB page a
 * touch can begin on: WEB plugin, PLAYING,
 * not failed, and a real frame has landed
 * (the face switched to the page). The
 * parcel decision (step 413) gates its
 * click the same way through
 * `parcelMediaFaceSwitched`; this is the
 * shared form both kinds begin from.
 */
fun mediaPageLive(impl: MediaImplState?): Boolean =
    impl != null &&
        impl.plugin == MediaPlugin.WEB &&
        impl.state == MediaPlaybackState.PLAYING &&
        !impl.failed &&
        !impl.needsNewTexture

/**
 * The pure drag-scroll state machine: one
 * held touch into one focused page. The
 * session owns the single instance, feeds
 * it the grab hit at press, the held
 * pointer's fresh st on each drag update,
 * and the release; each call answers the
 * delivery owed to the platform source,
 * or null when nothing is owed.
 */
class MediaDragScroll {

    /** The delivery key of the standing touch, null when none stands. */
    var activeKey: MediaFaceKey? = null
        private set

    /** The struck object/face the touch began on (the parcel key names no struck prim). */
    var struckObjectId: UUID? = null
        private set
    var struckFaceIndex: Int = -1
        private set

    /** True once movement crossed the threshold: this hold is a drag, not a tap. */
    var dragging: Boolean = false
        private set

    /** True while a touch stands (DOWN dispatched, no UP/CANCEL yet). */
    val active: Boolean get() = activeKey != null

    private var url: String = ""
    private var textureWidth: Int = 0
    private var textureHeight: Int = 0
    private var startPoint: MediaClickPoint? = null
    private var lastPoint: MediaClickPoint? = null

    /**
     * Begin a touch on the struck face at
     * TE-transformed ([stU], [stV]): answers
     * the DOWN delivery, or null when the
     * hit cannot stand (malformed st,
     * degenerate texture) — nothing begins.
     * A touch already standing is cancelled
     * first; its CANCEL is answered ahead of
     * the DOWN through [onCancel] so the old
     * page releases its press before the
     * new page takes one.
     */
    fun begin(
        key: MediaFaceKey,
        struckObjectId: UUID,
        struckFaceIndex: Int,
        url: String,
        stU: Float,
        stV: Float,
        textureWidth: Int,
        textureHeight: Int,
        onCancel: (MediaClickDelivery) -> Unit,
    ): MediaClickDelivery? {
        val point = mediaClickPoint(
            stU, stV, textureWidth, textureHeight,
        ) ?: return null
        end(cancel = true)?.let(onCancel)
        activeKey = key
        this.struckObjectId = struckObjectId
        this.struckFaceIndex = struckFaceIndex
        this.url = url
        this.textureWidth = textureWidth
        this.textureHeight = textureHeight
        startPoint = point
        lastPoint = point
        dragging = false
        return MediaClickDelivery(
            key, url, point, MediaTouchPhase.DOWN,
        )
    }

    /**
     * One held-pointer update at
     * TE-transformed ([stU], [stV]) on the
     * struck face: answers a MOVE once the
     * pointer has travelled past
     * [MEDIA_DRAG_THRESHOLD_PX] from the
     * DOWN point (and on every later point
     * change), else null — under the
     * threshold the hold is still a tap in
     * progress and the page sees no jitter.
     * A malformed st answers null and the
     * touch stands.
     */
    fun move(stU: Float, stV: Float): MediaClickDelivery? {
        val key = activeKey ?: return null
        val start = startPoint ?: return null
        val point = mediaClickPoint(
            stU, stV, textureWidth, textureHeight,
        ) ?: return null
        if (!dragging) {
            val travelled = hypot(
                point.xPx - start.xPx,
                point.yPx - start.yPx,
            )
            if (travelled < MEDIA_DRAG_THRESHOLD_PX) return null
            dragging = true
        }
        if (point == lastPoint) return null
        lastPoint = point
        return MediaClickDelivery(
            key, url, point, MediaTouchPhase.MOVE,
        )
    }

    /**
     * End the standing touch: UP on a
     * trigger release, CANCEL when the hold
     * is taken away (panel opening, focus
     * or page death, disconnect). Answers
     * the final delivery at the last point
     * the page saw, or null when no touch
     * stands.
     */
    fun end(cancel: Boolean): MediaClickDelivery? {
        val key = activeKey ?: return null
        val point = lastPoint ?: return null
        val delivery = MediaClickDelivery(
            key, url, point,
            if (cancel) {
                MediaTouchPhase.CANCEL
            } else {
                MediaTouchPhase.UP
            },
        )
        activeKey = null
        struckObjectId = null
        struckFaceIndex = -1
        url = ""
        textureWidth = 0
        textureHeight = 0
        startPoint = null
        lastPoint = null
        dragging = false
        return delivery
    }

    /** The URL the standing touch is pinned to, null when none stands. Never logged. */
    fun pinnedUrl(): String? = if (active) url else null
}
