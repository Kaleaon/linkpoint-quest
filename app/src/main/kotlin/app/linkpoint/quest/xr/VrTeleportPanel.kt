package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 19 — the teleport view (docs/M6-TELEPORT.md).
 *
 * Pure Kotlin, no Android imports: the teleport form ([TeleportForm])
 * becomes something the wearer can see and type into while
 * in-world. It is reached from the chat view's TELEPORT button
 * (bottom row, right of DONE — the last free slot on the chat
 * view) and BACK returns there; the panel is the same quad
 * swapchain, the same panel geometry, the same laser +
 * trigger-click pointer (PanelPointer) as the form, the keyboard
 * and the other chat views — no native change rides this step.
 *
 * The view: a REGION field, X / Y / Z fields, TELEPORT + HOME
 * + LANDMARKS + SIT buttons, LURES (M6, step 47 — the lure
 * view, a sub-view like the landmark picker and the sit
 * view), HISTORY (M6, step 60 — the history picker, a
 * sub-view like the landmark picker), EVENTS (M6, step 118 —
 * the events directory search, a sub-view like the landmark
 * picker, its button top-right in the title row), PLACES (M6,
 * step 119 — the places directory search, a sub-view like the
 * landmark picker, its button top-left in the title row),
 * BACK. Tapping a field opens the VR keyboard
 * ([VrKeyboard]) with that field as its field
 * ([LoginFormField.TELEPORT_REGION] / TELEPORT_X / TELEPORT_Y /
 * TELEPORT_Z) — the keyboard's edits land on the form, DONE on
 * the keyboard returns to the teleport view — and TELEPORT parses
 * the form ([TeleportForm.parse]) and hands it to the region
 * connect (the lookup, then the request), while HOME sends the
 * teleport-home request with no form at all. The layout is the
 * single source of truth for both the pixels and the hit test,
 * the same discipline as the form, the keyboard and the other
 * views: [TeleportPanelLayout] owns the rects in panel fractions,
 * the rasterizer draws them, and [TeleportPanelLayout.itemAt]
 * maps a click's UV to the item — so the drawn view and the
 * clickable view can never drift. The view shares the panel
 * palette + the 5×7 font with the form (PanelPixels.kt).
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One clickable item of the teleport view — the four fields, TELEPORT, HOME, LANDMARKS, SIT, LURES, REQUESTS, HISTORY, PLACES, EVENTS, or BACK. */
enum class TeleportPanelItem {
    /** The region-name field — tapping it opens the VR keyboard on the region. */
    REGION,
    /** The X field — tapping it opens the VR keyboard on X. */
    X,
    /** The Y field — tapping it opens the VR keyboard on Y. */
    Y,
    /** The Z field — tapping it opens the VR keyboard on Z. */
    Z,
    /** Sends the parsed form: the region lookup, then the teleport request. */
    TELEPORT,
    /** Teleports home — no form, no lookup, the null-landmark request. */
    HOME,
    /**
     * Opens the landmark picker (M6 step 21) — the wearer's
     * landmarks from the Landmarks folder, one tap each.
     */
    LANDMARKS,
    /**
     * Opens the sit view (M6 step 31) — sit on the ground,
     * stand up, or sit on the last touched object. The
     * teleport view is the movement hub, and the sit view is
     * its sub-view the way the landmark picker is.
     */
    SIT,
    /**
     * Opens the teleport-lure view (M6, step 47) — the
     * resident's invitations to teleport to where they are,
     * oldest first, with ACCEPT / DECLINE on each. The lure
     * view is a sub-view of the teleport view the way the
     * landmark picker and the sit view are: the teleport
     * view is the movement hub, and a lure is a movement
     * invitation. The label carries the unanswered count
     * while any lure waits for an answer. Since step 123 it
     * is the left half of the band it once filled alone —
     * REQUESTS is its right half.
     */
    LURES,
    /**
     * Opens the teleport-request view (M6, step 123) — the
     * residents asking to be teleported to where we are,
     * oldest first, with YES / NO on each. The request view
     * is a sub-view of the teleport view the way the lure
     * view is: the teleport view is the movement hub, and a
     * request is a movement invitation in the other
     * direction. The label carries the unanswered count
     * while any request waits for an answer.
     */
    REQUESTS,
    /**
     * Opens the teleport-history picker (M6, step 60) — the
     * destinations this login already arrived at, newest
     * first, one tap refilling the form. The history view
     * is a sub-view of the teleport view the way the
     * landmark picker is. The label carries the recorded
     * count while any arrival stands.
     */
    HISTORY,
    /**
     * Opens the events directory search (M6, step 118) — the
     * grid's upcoming events by name, one row each, with a
     * detail on a tap. The search view is a sub-view of the
     * teleport view the way the landmark picker is: the
     * teleport view is the movement hub, and an event is
     * somewhere to go — the teleport from a row waits on
     * the EventInfo surface, a later chunk.
     */
    EVENTS,
    /**
     * Opens the places directory search (M6, step 119) — the
     * grid's parcels by name, one row each, with a detail
     * on a tap. The search view is a sub-view of the
     * teleport view the way the landmark picker is: the
     * teleport view is the movement hub, and a place is
     * somewhere to go — the teleport from a row waits on
     * the parcel-info surface, a later chunk.
     */
    PLACES,
    /**
     * Opens the estate covenant view (M6, step 354) — the
     * region's estate name, owner and covenant record. A
     * sub-view of the teleport view the way the history
     * picker is: the HISTORY band halves, HISTORY left,
     * COVENANT right (the LURES / REQUESTS geometry).
     */
    COVENANT,
    /**
     * Opens the parcel access view (M6, step 355) —
     * the current parcel's Allowed / Banned resident
     * lists. A sub-view of the teleport view the way
     * the covenant view is: the HISTORY band thirds,
     * HISTORY / COVENANT / ACCESS.
     */
    ACCESS,
    /**
     * Opens the classifieds directory search (M6, step
     * 358) — the grid's classified ads by text, one row
     * each. A sub-view of the teleport view the way
     * PLACES / EVENTS are; its button sits left of BACK
     * in the BACK row's free left band (the title row
     * already flanks the title with PLACES / EVENTS).
     */
    CLASSIFIEDS,
    /** Closes the teleport view and returns to the chat view. */
    BACK,
}

/**
 * The teleport view's layout in panel fractions — the one
 * definition the rasterizer draws and [itemAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (title at y 20, the
 * REGION label at y 48 with its box at y 64..116, the X / Y / Z
 * labels at y 128 with their boxes at y 144..196, TELEPORT +
 * HOME + LANDMARKS + SIT at y 216..268 — quarters, like the
 * X / Y / Z row was thirds before the sit button joined it
 * (M6 step 31) — LURES at y 268..312, the left half of
 * the free band between the action row and the hint (M6,
 * step 47; REQUESTS is its right half since step 123),
 * the cross-region hint at y 320, HISTORY at y 340..384, full
 * width in the free band between the hint and BACK (M6, step
 * 60), BACK at y 392..436 — the chat DONE's spot, so the close button sits in
 * the same place across views — EVENTS at y 16..48, top-right
 * in the title row (M6, step 118: 192×32 px at x 784..976,
 * the membership SEARCH button's geometry mirrored — the
 * action row and the bands below it are full, so the search
 * lives beside the centred title, never over it) — PLACES at
 * y 16..48, top-left in the title row (M6, step 119: 192×32
 * px at x 48..240, the EVENTS geometry mirrored — the title,
 * "TELEPORT", ends well right of it, so the two searches
 * flank the title without covering it) — and the status line at y 478),
 * so the layout survives any panel size.
 */
object TeleportPanelLayout {
    /** The region-name field — full width, like the chat composer box. */
    val regionBox = PanelRect(0.0469f, 0.125f, 0.9062f, 0.1016f)
    /** The X field — the left third of the coordinates row. */
    val xBox = PanelRect(0.0469f, 0.2812f, 0.2812f, 0.1016f)
    /** The Y field — the middle third of the coordinates row. */
    val yBox = PanelRect(0.3594f, 0.2812f, 0.2812f, 0.1016f)
    /** The Z field — the right third of the coordinates row. */
    val zBox = PanelRect(0.6719f, 0.2812f, 0.2812f, 0.1016f)
    /** TELEPORT — the first quarter of the action row. */
    val teleportButton = PanelRect(0.0469f, 0.4219f, 0.2031f, 0.1016f)
    /** HOME — the second quarter of the action row. */
    val homeButton = PanelRect(0.2813f, 0.4219f, 0.2031f, 0.1016f)
    /** LANDMARKS — the third quarter of the action row (M6 step 21). */
    val landmarksButton = PanelRect(0.5157f, 0.4219f, 0.2031f, 0.1016f)
    /** SIT — the fourth quarter of the action row (M6 step 31): opens the sit view. */
    val sitButton = PanelRect(0.7501f, 0.4219f, 0.2031f, 0.1016f)
    /**
     * LURES — the left half of the band between the action
     * row and the cross-region hint (M6, step 47): opens the
     * lure view. The band is empty (the hint sits at y 320,
     * the button ends at y 312), so the button never covers
     * anything the view already draws. Since step 123 the
     * band is halves — LURES left, REQUESTS right — with
     * the quarters' gap between them.
     */
    val luresButton = PanelRect(0.0469f, 0.5235f, 0.4375f, 0.0859f)
    /**
     * REQUESTS — the right half of the same band (M6, step
     * 123): opens the request view. The same empty band, the
     * same gap — LURES ends at x 0.4844, REQUESTS starts at
     * x 0.5157, the action row's quarter gap (0.0313) between
     * them.
     */
    val requestsButton = PanelRect(0.5157f, 0.5235f, 0.4375f, 0.0859f)
    /**
     * HISTORY — full width, in the free band between the
     * cross-region hint and BACK (M6, step 60): opens the
     * history picker. The band is empty (the hint sits at y
     * 320 and ends at y 334, BACK starts at y 392), so the
     * button never covers anything the view already draws.
     */
    val historyButton = PanelRect(0.0469f, 0.6641f, 0.2864f, 0.0859f)
    /**
     * COVENANT — the middle third of the HISTORY band
     * (M6, step 354; thirds since step 355): opens the
     * estate covenant view.
     */
    val covenantButton = PanelRect(0.3567f, 0.6641f, 0.2864f, 0.0859f)
    /**
     * ACCESS — the right third of the HISTORY band
     * (M6, step 355): opens the parcel access view.
     * The band thirds the inspector band's geometry,
     * the quarters' gap between them.
     */
    val accessButton = PanelRect(0.6665f, 0.6641f, 0.2864f, 0.0859f)
    /**
     * EVENTS — top-right in the title row, the membership
     * SEARCH button's geometry mirrored (M6 step 118:
     * 192×32 px at x 784..976, y 16..48): the action row and
     * the bands below it are full, so the search lives where
     * the membership list's SEARCH lives — beside the
     * centred title, never over it (the title, "TELEPORT",
     * ends well left of it) — and the hit test checks it
     * before the fields, which start below the title row.
     */
    val eventsButton = PanelRect(0.7656f, 0.0312f, 0.1875f, 0.0625f)
    /**
     * PLACES — top-left in the title row, the EVENTS button's
     * geometry mirrored (M6 step 119: 192×32 px at x 48..240,
     * y 16..48): the title, "TELEPORT", ends well right of it
     * (the title spans roughly x 416..608 at the default
     * panel), so the two searches flank the centred title
     * without covering it — and the hit test checks both
     * before the fields, which start below the title row.
     */
    val placesButton = PanelRect(0.0469f, 0.0312f, 0.1875f, 0.0625f)
    /**
     * CLASSIFIEDS — left of BACK in the BACK row (M6,
     * step 358: 320x44 px at x 48..368, y 392..436):
     * the band left of the centred BACK was empty, so
     * the button covers nothing the view already draws
     * and every standing rect keeps its place.
     */
    val classifiedsButton = PanelRect(0.0469f, 0.7656f, 0.3125f, 0.0859f)
    /** BACK — centred, the chat DONE's spot. */
    val backButton = PanelRect(0.3828f, 0.7656f, 0.2344f, 0.0859f)

    fun rect(item: TeleportPanelItem): PanelRect = when (item) {
        TeleportPanelItem.REGION -> regionBox
        TeleportPanelItem.X -> xBox
        TeleportPanelItem.Y -> yBox
        TeleportPanelItem.Z -> zBox
        TeleportPanelItem.TELEPORT -> teleportButton
        TeleportPanelItem.HOME -> homeButton
        TeleportPanelItem.LANDMARKS -> landmarksButton
        TeleportPanelItem.SIT -> sitButton
        TeleportPanelItem.LURES -> luresButton
        TeleportPanelItem.REQUESTS -> requestsButton
        TeleportPanelItem.HISTORY -> historyButton
        TeleportPanelItem.COVENANT -> covenantButton
        TeleportPanelItem.ACCESS -> accessButton
        TeleportPanelItem.CLASSIFIEDS -> classifiedsButton
        TeleportPanelItem.EVENTS -> eventsButton
        TeleportPanelItem.PLACES -> placesButton
        TeleportPanelItem.BACK -> backButton
    }

    /**
     * The item at a click's UV, or null when the click lands on
     * no item (title, labels, gaps, hint, status line). The
     * rects do not overlap, so the first hit is the hit. A
     * non-finite UV is no item, never a crash.
     */
    fun itemAt(u: Float, v: Float): TeleportPanelItem? {
        if (!u.isFinite() || !v.isFinite()) return null
        return TeleportPanelItem.entries.firstOrNull { rect(it).contains(u, v) }
    }
}

/**
 * One snapshot of the teleport view, as the panel draws it.
 * [form] is the four fields with their carets; [hover] is the
 * loop thread's live hover; [status] is the one-line
 * confirmation / refusal shown at the bottom; [arrivalHandled]
 * is whether the event queue is running (M6 step 20) — when
 * true, a cross-region teleport's arrival comes back over the
 * queue and the view draws no fresh-login warning; when false,
 * the view warns before the tap, as before.
 */
data class TeleportPanelState(
    val form: TeleportForm = TeleportForm(),
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    val arrivalHandled: Boolean = false,
    /** Lures waiting for an answer (M6, step 47) — the LURES button's badge. */
    val lureCount: Int = 0,
    /** Requests waiting for an answer (M6, step 123) — the REQUESTS button's badge. */
    val requestCount: Int = 0,
    /** Arrived-at destinations recorded this login (M6, step 60) — the HISTORY button's badge. */
    val historyCount: Int = 0,
    /** True while the events-search arm is live, so the EVENTS button draws lit (M6 step 118 — docs/M6-EVENT-SEARCH.md). */
    val eventSearchArmed: Boolean = false,
    /** True while the places-search arm is live, so the PLACES button draws lit (M6 step 119 — docs/M6-PLACE-SEARCH.md). */
    val placeSearchArmed: Boolean = false,
    /** True while the classifieds-search arm is live, so the CLASSIFIEDS button draws lit (M6 step 358). */
    val classifiedSearchArmed: Boolean = false,
) {
    // The form and the status (which can
    // name the destination) never ride a
    // toString whole (M6 step 526); the
    // form stands through its own
    // redacted override, counts and
    // flags stay.
    override fun toString(): String =
        "TeleportPanelState(form=$form, " +
            "hover=$hover, status=<redacted>, " +
            "statusError=$statusError, " +
            "arrivalHandled=$arrivalHandled, " +
            "lureCount=$lureCount, " +
            "requestCount=$requestCount, " +
            "historyCount=$historyCount, " +
            "eventSearchArmed=$eventSearchArmed, " +
            "placeSearchArmed=$placeSearchArmed, " +
            "classifiedSearchArmed=" +
            "$classifiedSearchArmed)"
}

/**
 * Renders the teleport view into RGBA8 pixels, top row first —
 * the same convention as the form, the keyboard and the chat
 * view, so the upload swizzles R↔B for a BGRA runtime exactly
 * like the copy does. [width] / [height] must be positive (a
 * programming error throws); any size works — the layout is
 * fractional, the font scales with the height. A value longer
 * than its box windows to the cursor (the window follows the
 * caret so it stays visible); a long status steps down a
 * size to fit whole (step 274), clipping only at the scale-1 floor.
 * The font has no lowercase, so
 * values render uppercased — the form still holds the true
 * case, and the region lookup matches case-insensitively.
 */
fun renderTeleportPanelPixels(
    state: TeleportPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val titleScale = pxScale(4, height)
    val labelScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred.
    drawTextCentred(
        pixels, width, height, "TELEPORT", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // EVENTS: teal, top-right in the title row — the
    // membership SEARCH button's geometry mirrored (M6
    // step 118). Lit while the events-search arm is live
    // (the name keyboard open, or a search in flight), so
    // the wearer sees the flow's state without reading the
    // status line.
    drawTeleportButton(
        pixels, width, height, state,
        TeleportPanelLayout.eventsButton, "EVENTS", valueScale,
        lit = state.eventSearchArmed,
    )

    // PLACES: teal, top-left in the title row — the EVENTS
    // button's geometry mirrored (M6 step 119). Lit while
    // the places-search arm is live, the EVENTS rule.
    drawTeleportButton(
        pixels, width, height, state,
        TeleportPanelLayout.placesButton, "PLACES", valueScale,
        lit = state.placeSearchArmed,
    )

    // The four fields: a label above each box, the box with its
    // value windowed to the caret, and the caret itself — the
    // same value-box discipline as the chat composer and the
    // keyboard (M4 step 7). A blank field draws its hint instead
    // of nothing, so the wearer can see the box is for typing.
    drawTeleportField(pixels, width, height, state, TeleportField.REGION, "REGION", valueScale)
    drawTeleportField(pixels, width, height, state, TeleportField.X, "X", valueScale)
    drawTeleportField(pixels, width, height, state, TeleportField.Y, "Y", valueScale)
    drawTeleportField(pixels, width, height, state, TeleportField.Z, "Z", valueScale)

    // TELEPORT + HOME + LANDMARKS + SIT: teal, quarters on the action row.
    drawTeleportButton(
        pixels, width, height, state,
        TeleportPanelLayout.teleportButton, "TELEPORT", valueScale,
    )
    drawTeleportButton(
        pixels, width, height, state,
        TeleportPanelLayout.homeButton, "HOME", valueScale,
    )
    drawTeleportButton(
        pixels, width, height, state,
        TeleportPanelLayout.landmarksButton, "LANDMARKS", valueScale,
    )
    drawTeleportButton(
        pixels, width, height, state,
        TeleportPanelLayout.sitButton, "SIT", valueScale,
    )

    // LURES: teal, the left half of the free band between
    // the action row and the cross-region hint (M6, step 47)
    // — badged with the unanswered count while any lure
    // waits, like the chat view's OFFERS badge (capped at
    // 99+). Since step 123 the band is halves, so the label
    // sits in the left half.
    val lureLabel = if (state.lureCount > 0) {
        "LURES (${minOf(state.lureCount, 99)}${if (state.lureCount > 99) "+" else ""})"
    } else {
        "LURES"
    }
    drawTeleportButton(
        pixels, width, height, state,
        TeleportPanelLayout.luresButton, lureLabel, valueScale,
    )

    // REQUESTS: teal, the right half of the same band (M6,
    // step 123) — badged with the unanswered count while any
    // request waits, the LURES badge's shape.
    val requestLabel = if (state.requestCount > 0) {
        "REQUESTS (${minOf(state.requestCount, 99)}${if (state.requestCount > 99) "+" else ""})"
    } else {
        "REQUESTS"
    }
    drawTeleportButton(
        pixels, width, height, state,
        TeleportPanelLayout.requestsButton, requestLabel, valueScale,
    )

    // HISTORY: teal, the left third of the free band between the
    // cross-region hint and BACK (M6, step 60) — badged with
    // the recorded count while any arrival stands, like
    // LURES above it.
    val historyLabel = if (state.historyCount > 0) {
        "HISTORY (${minOf(state.historyCount, 99)}${if (state.historyCount > 99) "+" else ""})"
    } else {
        "HISTORY"
    }
    drawTeleportButton(
        pixels, width, height, state,
        TeleportPanelLayout.historyButton, historyLabel, valueScale,
    )

    // COVENANT: teal, the HISTORY band's middle third
    // (M6, step 354) — opens the estate covenant view.
    drawTeleportButton(
        pixels, width, height, state,
        TeleportPanelLayout.covenantButton, "COVENANT", valueScale,
    )

    // ACCESS: teal, the HISTORY band's right third
    // (M6, step 355) — opens the parcel access view.
    drawTeleportButton(
        pixels, width, height, state,
        TeleportPanelLayout.accessButton, "ACCESS", valueScale,
    )

    // The cross-region hint, centred between the action row and
    // BACK: only when the arrival is NOT handled (M6 step 20) —
    // with no event queue running, another region needs a fresh
    // login after the move, so the wearer reads it here, before
    // tapping — not after the move. With the queue running, the
    // arrival comes back over it and no warning is owed; the row
    // stays blank.
    if (!state.arrivalHandled) {
        drawTextCentred(
            pixels, width, height,
            "ANOTHER REGION NEEDS A FRESH LOGIN AFTER THE MOVE",
            labelScale, width / 2, (0.625f * height).toInt(), LABEL_TEXT,
        )
    }

    // CLASSIFIEDS: teal, left of BACK in the BACK row
    // (M6, step 358). Lit while the classifieds-search
    // arm is live, the PLACES / EVENTS rule.
    drawTeleportButton(
        pixels, width, height, state,
        TeleportPanelLayout.classifiedsButton, "CLASSIFIEDS", valueScale,
        lit = state.classifiedSearchArmed,
    )

    // BACK: teal, centred — the chat DONE's spot.
    drawTeleportButton(
        pixels, width, height, state,
        TeleportPanelLayout.backButton, "BACK", valueScale,
    )

    // The status line, centred at the bottom — red when it is an error.
    // A long status steps down a size so it fits whole
    // (step 274): the grid's TeleportProgress message and
    // the TeleportFailed reason ride this line unbounded,
    // and the landmark send line carries a 63-char label
    // plus the fresh-login warning (108 chars), far past
    // the 85 chars status type holds at the default
    // panel, so clipping to the centred prefix lost the
    // tail — exactly what a failure reason exists to
    // show. There is no free row under the status to
    // wrap onto, so the smaller glyphs centre
    // vertically in the old line height; a short status
    // draws exactly as before. A status longer than
    // even scale 1 holds (170 at the default panel)
    // still clips to its prefix at the draw. The same
    // status on the landmark / place-search /
    // event-search sub-views fits the same way since
    // step 275 (the inventory view since step 268).
    if (state.status.isNotEmpty()) {
        val status = state.status.uppercase()
        val fittedScale = centredTextScale(status, width, height, 2)
        val shown = status.take(centredTitleMaxChars(width, fittedScale))
        drawTextCentred(
            pixels, width, height, shown, fittedScale,
            width / 2,
            (0.935f * height).toInt() + (7 * statusScale - 7 * fittedScale) / 2,
            if (state.statusError) STATUS_ERROR else STATUS_TEXT,
        )
    }
    return pixels
}

/** One field of the teleport view: its label, its box, its value + caret. */
private fun drawTeleportField(
    pixels: ByteArray,
    width: Int,
    height: Int,
    state: TeleportPanelState,
    field: TeleportField,
    label: String,
    valueScale: Int,
) {
    val rect = TeleportPanelLayout.rect(
        when (field) {
            TeleportField.REGION -> TeleportPanelItem.REGION
            TeleportField.X -> TeleportPanelItem.X
            TeleportField.Y -> TeleportPanelItem.Y
            TeleportField.Z -> TeleportPanelItem.Z
        },
    )
    val (x, y, w, h) = intArrayOf(
        (rect.x * width).toInt(),
        (rect.y * height).toInt(),
        (rect.w * width).toInt(),
        (rect.h * height).toInt(),
    )
    // The label sits just above the box, left-aligned with it.
    val labelScale = pxScale(2, height)
    drawText(
        pixels, width, height, label, labelScale,
        x, y - 8 * labelScale, LABEL_TEXT,
    )
    val hovered = state.hover?.let { rect.contains(it.u, it.v) } ?: false
    fillRect(pixels, width, height, x, y, w, h, if (hovered) BOX_FILL_HOVER else BOX_FILL)
    drawRectOutline(pixels, width, height, x, y, w, h, pxScale(1, height), BOX_BORDER)
    if (hovered) {
        drawRectOutline(pixels, width, height, x, y, w, h, pxScale(2, height), HOVER_OUTLINE)
    }
    val padding = max(2, (8 * width + 512) / 1024)
    val valueY = y + (h - 7 * valueScale) / 2
    val maxChars = max(0, (w - 2 * padding) / (6 * valueScale))
    val value = state.form.textOf(field)
    val cursor = state.form.cursorOf(field).coerceIn(0, value.length)
    val windowStart = if (maxChars > 0) max(0, cursor - maxChars + 1) else 0
    val shown = value.substring(
        windowStart, minOf(value.length, windowStart + maxChars),
    )
    if (shown.isNotEmpty()) {
        drawText(pixels, width, height, shown.uppercase(), valueScale, x + padding, valueY, VALUE_TEXT)
    } else {
        drawText(pixels, width, height, "TAP TO TYPE", valueScale, x + padding, valueY, LABEL_TEXT)
    }
    // The caret: a vertical bar at the cursor's slot — after
    // the (cursor - windowStart)-th shown character, so it sits
    // between characters (or at the start / end). It draws even
    // for an empty value, so the wearer always sees where typing
    // lands.
    val caretX = x + padding + (cursor - windowStart) * 6 * valueScale
    fillRect(pixels, width, height, caretX, valueY, max(2, valueScale), 7 * valueScale, VALUE_TEXT)
}

/** One teal button of the teleport view (TELEPORT, HOME, LANDMARKS, SIT, BACK, EVENTS, PLACES). */
private fun drawTeleportButton(
    pixels: ByteArray,
    width: Int,
    height: Int,
    state: TeleportPanelState,
    rect: PanelRect,
    label: String,
    valueScale: Int,
    lit: Boolean = false,
) {
    val (x, y, w, h) = intArrayOf(
        (rect.x * width).toInt(),
        (rect.y * height).toInt(),
        (rect.w * width).toInt(),
        (rect.h * height).toInt(),
    )
    val hovered = state.hover?.let { rect.contains(it.u, it.v) } ?: false
    val fill = if (lit || hovered) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, x, y, w, h, fill)
    if (hovered) {
        drawRectOutline(pixels, width, height, x, y, w, h, pxScale(2, height), HOVER_OUTLINE)
    }
    val labelY = y + (h - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, label, valueScale, x + w / 2, labelY, BUTTON_TEXT)
}
