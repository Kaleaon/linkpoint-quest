package app.linkpoint.quest.xr

/**
 * M6 step 417 — the media controls view
 * (docs/M6-MEDIA-CONTROLS-PANEL.md).
 *
 * A sub-view of the inspector, opened from
 * the inspector's MEDIA button (drawn only
 * while the inspected object carries a
 * media face with a standing impl): one
 * row per such face — "FACE n STATE VOL%"
 * plus PLAY / PAUSE / STOP / VOL- / VOL+
 * buttons — and BACK returns to the
 * inspector. This is the production caller
 * step 407's `controlMedia` / step 407's
 * `setMediaVolume` waited for: the taps
 * ride those session entry points, perms
 * and all, and the status line reports
 * what the session decided.
 *
 * Honesty rules, recorded not faked:
 * - A MINI entry (`controls` 1) draws no
 *   STOP — the mini set is PLAY / PAUSE /
 *   volume, this shell's reading of the
 *   style step 407 left unpinned; STANDARD
 *   draws all five. The empty STOP slot
 *   hit-tests as nothing.
 * - SEEK -10/+10 (M6 step 419) draws
 *   only while a decoder-reported
 *   position stands on the row — a WEB
 *   face never reports one, so its seek
 *   slots stay empty and hit-test as
 *   nothing, exactly like a MINI STOP.
 *   The row label carries the reported
 *   position/duration while one stands.
 * - BACK/FWD (M6 step 422) ride those
 *   same two slots on a WEB row — a
 *   page reports history, never a
 *   position, so the slots never
 *   contend — drawn only while the
 *   decoder's reported history says
 *   that way can actually go; no
 *   history, no button, and the empty
 *   slot hit-tests as nothing. MINI
 *   rows draw them too, as they draw
 *   seek (step 419).
 * - At most [MEDIA_CONTROLS_MAX_ROWS] rows
 *   draw (a prim carries at most eight
 *   faces); a longer list is cut, never
 *   scrolled — recorded, not hidden.
 * - Volume steps 0.1 a tap, the audio
 *   rows' rule (step 183); the percent in
 *   the row label is the standing
 *   viewer-local volume.
 *
 * Pure Kotlin, no Android imports: the
 * layout is the single source of truth
 * for the pixels and the hit test, the
 * pay view's discipline.
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** Rows the view draws at most — a prim's face count. */
const val MEDIA_CONTROLS_MAX_ROWS: Int = 8

/** One face row as the view draws it. */
data class MediaControlsPanelRow(
    val faceIndex: Int,
    /** The playback state word (IDLE / LOADING / PLAYING / PAUSED / STOPPED, or FAILED). */
    val stateLabel: String,
    /** True for a MINI entry: no STOP button. */
    val mini: Boolean,
    /** The standing viewer-local volume, whole percent. */
    val volumePercent: Int,
    /** True while this face holds media focus. */
    val focused: Boolean,
    /**
     * The reported "0:42/1:30" (M6 step
     * 419), null while no position stands
     * — the seek buttons draw only then.
     */
    val positionLabel: String? = null,
    /** The reported history can go back (M6 step 422); BACK draws only then. */
    val canGoBack: Boolean = false,
    /** The reported history can go forward (M6 step 422); FWD draws only then. */
    val canGoForward: Boolean = false,
)

/** The view's state: the object name, the face rows, the hover, the status. */
data class MediaControlsPanelState(
    val objectName: String,
    val rows: List<MediaControlsPanelRow>,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
) {
    // The object name, rows and status never ride
    // a toString (M6 step 514); rows stand as a
    // count.
    override fun toString(): String =
        "MediaControlsPanelState(" +
            "objectName=<redacted>, " +
            "rows=<redacted:${rows.size}>, " +
            "hover=$hover, status=<redacted>, " +
            "statusError=$statusError)"
}

/** What a tap on the view hit. */
sealed interface MediaControlsPanelHit {
    data object Back : MediaControlsPanelHit
    data class Play(val faceIndex: Int) : MediaControlsPanelHit
    data class Pause(val faceIndex: Int) : MediaControlsPanelHit
    data class Stop(val faceIndex: Int) : MediaControlsPanelHit
    data class SeekBack(val faceIndex: Int) : MediaControlsPanelHit
    data class SeekForward(val faceIndex: Int) : MediaControlsPanelHit
    data class HistoryBack(val faceIndex: Int) : MediaControlsPanelHit
    data class HistoryForward(val faceIndex: Int) : MediaControlsPanelHit
    data class VolumeDown(val faceIndex: Int) : MediaControlsPanelHit
    data class VolumeUp(val faceIndex: Int) : MediaControlsPanelHit
}

object MediaControlsPanelLayout {
    /** The object-name line, on the inspector's name row. */
    val nameRow: PanelRect = ObjectInspectPanelLayout.nameRow

    private const val ROW_Y: Float = 0.1719f
    private const val ROW_PITCH: Float = 0.0703f
    private const val ROW_HEIGHT: Float = 0.0625f
    private const val BUTTON_X: Float = 0.3281f
    private const val BUTTON_WIDTH: Float = 0.0820f
    private const val BUTTON_GAP: Float = 0.0078f

    /**
     * Button slots left to right (M6 step
     * 419 added the seek pair): PLAY,
     * PAUSE, STOP, -10, +10, VOL-, VOL+.
     */
    const val SLOT_PLAY: Int = 0
    const val SLOT_PAUSE: Int = 1
    const val SLOT_STOP: Int = 2
    const val SLOT_SEEK_BACK: Int = 3
    const val SLOT_SEEK_FORWARD: Int = 4
    const val SLOT_VOL_DOWN: Int = 5
    const val SLOT_VOL_UP: Int = 6

    /** The label span of the [row]-th drawn row. */
    fun labelRect(row: Int): PanelRect = PanelRect(
        0.0469f, ROW_Y + row * ROW_PITCH, 0.2695f, ROW_HEIGHT,
    )

    /** The [slot] button rect of the [row]-th drawn row. */
    fun buttonRect(row: Int, slot: Int): PanelRect = PanelRect(
        BUTTON_X + slot * (BUTTON_WIDTH + BUTTON_GAP),
        ROW_Y + row * ROW_PITCH,
        BUTTON_WIDTH,
        ROW_HEIGHT,
    )

    /**
     * Maps a tap to a hit over the drawn
     * [rows] (at most [MEDIA_CONTROLS_MAX_ROWS]
     * of them): BACK, or one face's button.
     * A MINI row's STOP slot is no hit, a
     * row past the drawn cut is no hit, and
     * a non-finite UV is no hit.
     */
    fun hitAt(
        u: Float,
        v: Float,
        rows: List<MediaControlsPanelRow>,
    ): MediaControlsPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (ImPanelLayout.backButton.contains(u, v)) {
            return MediaControlsPanelHit.Back
        }
        for ((index, row) in rows.take(MEDIA_CONTROLS_MAX_ROWS).withIndex()) {
            for (slot in SLOT_PLAY..SLOT_VOL_UP) {
                if (slot == SLOT_STOP && row.mini) continue
                if (slot == SLOT_SEEK_BACK &&
                    row.positionLabel == null && !row.canGoBack
                ) {
                    continue
                }
                if (slot == SLOT_SEEK_FORWARD &&
                    row.positionLabel == null && !row.canGoForward
                ) {
                    continue
                }
                if (!buttonRect(index, slot).contains(u, v)) continue
                return when (slot) {
                    SLOT_PLAY -> MediaControlsPanelHit.Play(row.faceIndex)
                    SLOT_PAUSE -> MediaControlsPanelHit.Pause(row.faceIndex)
                    SLOT_STOP -> MediaControlsPanelHit.Stop(row.faceIndex)
                    SLOT_SEEK_BACK ->
                        if (row.positionLabel != null) {
                            MediaControlsPanelHit.SeekBack(row.faceIndex)
                        } else {
                            MediaControlsPanelHit.HistoryBack(row.faceIndex)
                        }
                    SLOT_SEEK_FORWARD ->
                        if (row.positionLabel != null) {
                            MediaControlsPanelHit.SeekForward(row.faceIndex)
                        } else {
                            MediaControlsPanelHit.HistoryForward(
                                row.faceIndex,
                            )
                        }
                    SLOT_VOL_DOWN ->
                        MediaControlsPanelHit.VolumeDown(row.faceIndex)
                    else -> MediaControlsPanelHit.VolumeUp(row.faceIndex)
                }
            }
        }
        return null
    }
}

/**
 * Renders the view into RGBA8 pixels, top
 * row first — the inspector renderer's
 * convention, so the upload swizzles R↔B
 * for a BGRA runtime exactly like the copy
 * does. [width] / [height] must be
 * positive; any size works — the layout
 * is fractional, the font scales with the
 * height.
 */
fun renderMediaControlsPanelPixels(
    state: MediaControlsPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val titleScale = pxScale(4, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)
    val linePitch = pxScale(14, height) * 2

    drawPanelBackground(pixels, width, height)
    drawTextCentred(
        pixels, width, height, "MEDIA", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The object name on the inspector's name
    // row, fitted whole over the row span.
    val nameRow = MediaControlsPanelLayout.nameRow
    val nameLine = state.objectName.ifBlank { "-" }
    val nameSpan = (nameRow.w * width).toInt()
    val nameScale = centredTextScale(nameLine, nameSpan, height, 2)
    drawText(
        pixels, width, height,
        nameLine.take(centredTitleMaxChars(nameSpan, nameScale)),
        nameScale,
        (nameRow.x * width).toInt(),
        (nameRow.y * height).toInt() +
            (linePitch - 7 * nameScale) / 2,
        LABEL_TEXT,
    )

    val rows = state.rows.take(MEDIA_CONTROLS_MAX_ROWS)
    if (rows.isEmpty()) {
        // The button only opens over standing
        // rows, so this is a guard: the media
        // left under the open view.
        drawTextCentred(
            pixels, width, height, "NO MEDIA", lineScale,
            width / 2, (0.42f * height).toInt(), LABEL_TEXT,
        )
    }
    for ((index, row) in rows.withIndex()) {
        val label = MediaControlsPanelLayout.labelRect(index)
        val (lx, ly, lw, lh) = intArrayOf(
            (label.x * width).toInt(), (label.y * height).toInt(),
            (label.w * width).toInt(), (label.h * height).toInt(),
        )
        val text = "FACE ${row.faceIndex} ${row.stateLabel} " +
            "${row.volumePercent}%" +
            (row.positionLabel?.let { " $it" } ?: "")
        val textScale = centredTextScale(text, lw, height, 2)
        drawText(
            pixels, width, height,
            text.take(centredTitleMaxChars(lw, textScale)),
            textScale, lx, ly + (lh - 7 * textScale) / 2,
            if (row.focused) BORDER else VALUE_TEXT,
        )
        val labels = listOf(
            "PLAY", "PAUSE", "STOP",
            if (row.positionLabel != null) "-10" else "BACK",
            if (row.positionLabel != null) "+10" else "FWD",
            "VOL-", "VOL+",
        )
        for (slot in labels.indices) {
            if (slot == MediaControlsPanelLayout.SLOT_STOP && row.mini) {
                continue
            }
            if (slot == MediaControlsPanelLayout.SLOT_SEEK_BACK &&
                row.positionLabel == null && !row.canGoBack
            ) {
                continue
            }
            if (slot ==
                MediaControlsPanelLayout.SLOT_SEEK_FORWARD &&
                row.positionLabel == null && !row.canGoForward
            ) {
                continue
            }
            val rect = MediaControlsPanelLayout.buttonRect(index, slot)
            val (bx, by, bw, bh) = intArrayOf(
                (rect.x * width).toInt(), (rect.y * height).toInt(),
                (rect.w * width).toInt(), (rect.h * height).toInt(),
            )
            val hovered = state.hover?.let { rect.contains(it.u, it.v) }
                ?: false
            fillRect(
                pixels, width, height, bx, by, bw, bh,
                if (hovered) BUTTON_FILL_HOVER else BUTTON_FILL,
            )
            if (hovered) {
                drawRectOutline(
                    pixels, width, height, bx, by, bw, bh,
                    pxScale(2, height), HOVER_OUTLINE,
                )
            }
            val labelScale = centredTextScale(labels[slot], bw, height, 3)
            drawTextCentred(
                pixels, width, height,
                labels[slot].take(centredTitleMaxChars(bw, labelScale)),
                labelScale, bx + bw / 2,
                by + (bh - 7 * labelScale) / 2, BUTTON_TEXT,
            )
        }
    }

    // BACK: teal, centred under the rows.
    val (bx, by, bw, bh) = intArrayOf(
        (ImPanelLayout.backButton.x * width).toInt(),
        (ImPanelLayout.backButton.y * height).toInt(),
        (ImPanelLayout.backButton.w * width).toInt(),
        (ImPanelLayout.backButton.h * height).toInt(),
    )
    val backHovered = state.hover?.let {
        ImPanelLayout.backButton.contains(it.u, it.v)
    } ?: false
    fillRect(
        pixels, width, height, bx, by, bw, bh,
        if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL,
    )
    if (backHovered) {
        drawRectOutline(
            pixels, width, height, bx, by, bw, bh,
            pxScale(2, height), HOVER_OUTLINE,
        )
    }
    drawTextCentred(
        pixels, width, height, "BACK", valueScale,
        bx + bw / 2, by + (bh - 7 * valueScale) / 2, BUTTON_TEXT,
    )

    // The status line, centred at the bottom
    // — the pay view's fitted line (step 334).
    if (state.status.isNotEmpty()) {
        val status = state.status.uppercase()
        val fittedScale = centredTextScale(status, width, height, 2)
        val shown = status.take(centredTitleMaxChars(width, fittedScale))
        drawTextCentred(
            pixels, width, height, shown, fittedScale,
            width / 2,
            (0.935f * height).toInt() +
                (7 * statusScale - 7 * fittedScale) / 2,
            if (state.statusError) STATUS_ERROR else STATUS_TEXT,
        )
    }
    return pixels
}
