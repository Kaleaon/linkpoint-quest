package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 183 — sound settings from VR
 * (docs/M6-AUDIO-SETTINGS.md).
 *
 * Pure Kotlin, no Android imports: the sound-settings
 * view on the login panel — the capture view's shape
 * (the login form's SOUND button switches the panel to
 * it, DONE returns to the form, the same quad swapchain,
 * the same panel geometry, the same laser + trigger-click
 * pointer). The layout is the single source of truth for
 * both the pixels and the hit test, the form's discipline:
 * [AudioSettingsPanelLayout] owns the row rects in panel
 * fractions, the rasterizer draws them, and
 * [AudioSettingsPanelLayout.itemAt] maps a click's UV to
 * the item — so the drawn view and the clickable view can
 * never drift. The rows share the panel palette + the 5×7
 * font with the form (PanelPixels.kt).
 *
 * Three rows, the flat viewer's Sound screen in VR shape:
 * SOUND (the on/off toggle — the capture row's box + X,
 * the state at the right edge), VOLUME (the level bar +
 * VOL- / VOL+ steppers + the percent — the flat slider
 * is a continuous drag, the panel has no slider, so the
 * wearer steps 0.1 a tap), MUSIC (the on/off toggle +
 * VOL- / VOL+ steppers + the percent, the parcel music
 * player's row — the description names the stream state:
 * NO STREAM / PLAYING / PAUSED / LOADING STREAM... /
 * COULD NOT PLAY / MUSIC OFF), MEDIA (M6 step 186 —
 * the parcel media player's row: the description names
 * the media state — NO MEDIA / LOADING VIDEO... /
 * PLAYING / PAUSED / STOPPED — and the right edge
 * carries PLAY / PAUSE while audio media stands, a
 * tap toggling the wearer's local play override).
 * The volume steppers dim while sound is off, the music
 * steppers while music is off — the flat slider's
 * disabled rule, visible — and a tap on them then is
 * silence, never a step.
 *
 * The settings are the wearer's device preference, set
 * here pre-login and applied in-world: the world scene
 * takes enabled + masterVolume, the inventory preview
 * takes the same volume flat. An in-world SOUND view is
 * a later chunk — the chat view is full, and the login
 * panel is the shell's settings surface (the capture
 * toggles live here too). Everything here is
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One clickable item of the sound view — a toggle row, a volume stepper, or DONE. */
enum class AudioSettingsItem {
    /** The SOUND toggle row — flips sound on/off. */
    SOUND,
    /** One volume step down (0.1) — dimmed and inert while sound is off. */
    VOL_DOWN,
    /** One volume step up (0.1) — dimmed and inert while sound is off. */
    VOL_UP,
    /** The MUSIC toggle row — flips parcel music on/off. */
    MUSIC,
    /** One music-volume step down (0.1) — dimmed and inert while music is off. */
    MUSIC_VOL_DOWN,
    /** One music-volume step up (0.1) — dimmed and inert while music is off. */
    MUSIC_VOL_UP,
    /** The MEDIA row — toggles the wearer's local play override for the parcel media (M6 step 186). */
    MEDIA,
    /** DONE — back to the login form. */
    DONE,
}

/**
 * The sound view's layout in panel fractions — the one
 * definition the rasterizer draws and [itemAt] hit-tests.
 * The panel is 1024×512 by default
 * (VrPanelGeometry.DEFAULT); the fractions are the
 * 1024×512 pixel layout (title at y 20, hint at y 64,
 * the four rows at y 123 / 193 / 263 / 333, DONE at y
 * 398..442, the status line at y 477 — the capture
 * view's rows), so the layout survives any panel size.
 * A row is the full panel width, so the whole row — box,
 * label, state — is clickable, not just the box; the
 * volume steppers sit inside the volume row, so they are
 * checked before the row, the radar's OFFER-before-row
 * rule.
 */
object AudioSettingsPanelLayout {
    /** The SOUND toggle row — the capture view's first toggle row. */
    val soundRow = PanelRect(0.0469f, 0.2402f, 0.9062f, 0.125f)

    /** The VOLUME row — the capture view's second toggle row. */
    val volumeRow = PanelRect(0.0469f, 0.3770f, 0.9062f, 0.125f)

    /** The MUSIC row — the capture view's third toggle row: the parcel music player's toggle + steppers. */
    val musicRow = PanelRect(0.0469f, 0.5137f, 0.9062f, 0.125f)

    /** The MEDIA row — the capture view's fourth toggle row: the parcel media player's play / pause (M6 step 186). */
    val mediaRow = PanelRect(0.0469f, 0.6504f, 0.9062f, 0.125f)

    /** DONE — the capture view's DONE button. */
    val doneButton = PanelRect(0.3828f, 0.7773f, 0.2344f, 0.0859f)

    /**
     * VOL- — inside the volume row, left of VOL+, the
     * flat slider's drag replaced by a step button. The
     * row's label ends before the bar starts, the bar ends
     * before this button starts, so nothing overlaps.
     */
    val volDownButton = PanelRect(0.6406f, 0.3984f, 0.0781f, 0.0781f)

    /** VOL+ — inside the volume row, right of VOL-, the same size. */
    val volUpButton = PanelRect(0.7344f, 0.3984f, 0.0781f, 0.0781f)

    /** The level bar's rect inside the volume row — ten blocks, never stretched. */
    val volumeBar = PanelRect(0.2813f, 0.4160f, 0.3437f, 0.0469f)

    /**
     * MUSIC VOL- — inside the music row, left of MUSIC
     * VOL+, the same x as the volume steppers, the same
     * size: the row's label ends before the steppers
     * start, so nothing overlaps.
     */
    val musicVolDownButton = PanelRect(0.6406f, 0.5351f, 0.0781f, 0.0781f)

    /** MUSIC VOL+ — inside the music row, right of MUSIC VOL-, the same size. */
    val musicVolUpButton = PanelRect(0.7344f, 0.5351f, 0.0781f, 0.0781f)

    /** The checkbox box drawn inside the SOUND row (48×48 at 1024×512, the capture row's box). */
    fun boxRect(row: PanelRect): PanelRect =
        PanelRect(row.x, row.y + (row.h - 0.0938f) / 2f, 0.0469f, 0.0938f)

    /** The label drawn next to a row's box, or at the row's left edge where there is no box. */
    fun label(item: AudioSettingsItem): String = when (item) {
        AudioSettingsItem.SOUND -> "SOUND"
        AudioSettingsItem.VOL_DOWN -> "VOLUME"
        AudioSettingsItem.VOL_UP -> "VOLUME"
        AudioSettingsItem.MUSIC -> "MUSIC"
        AudioSettingsItem.MUSIC_VOL_DOWN -> "MUSIC"
        AudioSettingsItem.MUSIC_VOL_UP -> "MUSIC"
        AudioSettingsItem.MEDIA -> "MEDIA"
        AudioSettingsItem.DONE -> ""
    }

    /** The description drawn under a row's label. */
    fun description(item: AudioSettingsItem): String = when (item) {
        AudioSettingsItem.SOUND -> "PLAY SOUNDS IN 3D"
        AudioSettingsItem.VOL_DOWN -> "WORLD + PREVIEW"
        AudioSettingsItem.VOL_UP -> "WORLD + PREVIEW"
        AudioSettingsItem.MUSIC -> "PARCEL STREAM"
        AudioSettingsItem.MUSIC_VOL_DOWN -> "PARCEL STREAM"
        AudioSettingsItem.MUSIC_VOL_UP -> "PARCEL STREAM"
        AudioSettingsItem.MEDIA -> "PARCEL MEDIA"
        AudioSettingsItem.DONE -> ""
    }

    fun rect(item: AudioSettingsItem): PanelRect = when (item) {
        AudioSettingsItem.SOUND -> soundRow
        AudioSettingsItem.VOL_DOWN -> volDownButton
        AudioSettingsItem.VOL_UP -> volUpButton
        AudioSettingsItem.MUSIC -> musicRow
        AudioSettingsItem.MUSIC_VOL_DOWN -> musicVolDownButton
        AudioSettingsItem.MUSIC_VOL_UP -> musicVolUpButton
        AudioSettingsItem.MEDIA -> mediaRow
        AudioSettingsItem.DONE -> doneButton
    }

    /**
     * The item at a click's UV, or null when the click
     * lands on no item (title, hint, gaps, status line,
     * the level bar). The steppers are checked before
     * the row they sit inside, so a tap on VOL- steps
     * down and never toggles sound — and a tap on MUSIC
     * VOL- steps the music volume, never the music
     * toggle. A non-finite UV is no item, never a crash.
     */
    fun itemAt(u: Float, v: Float): AudioSettingsItem? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (volDownButton.contains(u, v)) return AudioSettingsItem.VOL_DOWN
        if (volUpButton.contains(u, v)) return AudioSettingsItem.VOL_UP
        if (musicVolDownButton.contains(u, v)) return AudioSettingsItem.MUSIC_VOL_DOWN
        if (musicVolUpButton.contains(u, v)) return AudioSettingsItem.MUSIC_VOL_UP
        if (soundRow.contains(u, v)) return AudioSettingsItem.SOUND
        if (musicRow.contains(u, v)) return AudioSettingsItem.MUSIC
        if (mediaRow.contains(u, v)) return AudioSettingsItem.MEDIA
        if (doneButton.contains(u, v)) return AudioSettingsItem.DONE
        return null
    }
}

/**
 * One snapshot of the sound view, as the panel draws it.
 * [settings] is the wearer's stored preference — the view
 * shows what the wearer asked for, and the scene +
 * preview take it from there. [hover] is the loop
 * thread's live hover. [status] is the one-line
 * confirmation / refusal shown at the bottom.
 * [musicStatus] is the MUSIC row's description line —
 * the parcel stream's state (NO STREAM / PLAYING /
 * PAUSED / LOADING STREAM... / COULD NOT PLAY / MUSIC
 * OFF), computed by the activity from the parcel music
 * player; empty reads as the static "PARCEL STREAM".
 * [mediaStatus] is the MEDIA row's description line —
 * the parcel media's state (NO MEDIA / VIDEO - NOT
 * PLAYED / PLAYING / PAUSED / STOPPED), computed by
 * the activity from the parcel media feed; empty reads
 * as the static "NO MEDIA". [mediaAction] is the MEDIA
 * row's right-edge action — PLAY / PAUSE while audio
 * media stands, empty when there is nothing to play.
 */
data class AudioSettingsPanelState(
    val settings: VrAudioSettings = VrAudioSettings.DEFAULT,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    val musicStatus: String = "",
    val mediaStatus: String = "",
    val mediaAction: String = "",
) {
    // The status lines and hover never ride a
    // toString (M6 step 523); the settings
    // flags / volumes stay.
    override fun toString(): String =
        "AudioSettingsPanelState(settings=$settings, " +
            "hover=<redacted:${hover != null}>, " +
            "status=<redacted>, " +
            "statusError=$statusError, " +
            "musicStatus=<redacted>, " +
            "mediaStatus=<redacted>, " +
            "mediaAction=<redacted>)"
}

/**
 * Renders the sound view into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view and the chat view, so the upload
 * swizzles R↔B for a BGRA runtime exactly like the copy
 * does. [width] / [height] must be positive (a
 * programming error throws); any size works — the layout
 * is fractional, the font scales with the height.
 */
fun renderAudioSettingsPanelPixels(
    state: AudioSettingsPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val titleScale = pxScale(4, height)
    val labelScale = pxScale(2, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred, + the hint under it (the flat Sound
    // screen's line, in the panel's words).
    drawTextCentred(
        pixels, width, height, "SOUND", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )
    drawTextCentred(
        pixels, width, height, "LOUDER WHEN CLOSER", labelScale,
        width / 2, (0.125f * height).toInt(), LABEL_TEXT,
    )

    // The SOUND toggle row: box + check + label +
    // description + the state at the right edge (ON teal,
    // OFF plain).
    drawSoundRow(pixels, width, height, state, labelScale)

    // The VOLUME row: label + description, the level bar,
    // the steppers, the percent at the right edge.
    drawVolumeRow(pixels, width, height, state, labelScale)

    // The MUSIC row: the parcel music player's toggle +
    // steppers — the box + X while music is on, the
    // stream state under the label, the percent at the
    // right edge.
    drawMusicRow(pixels, width, height, state, labelScale)

    // The MEDIA row: the parcel media player's play /
    // pause — the media state under the label, the PLAY
    // / PAUSE action at the right edge while audio media
    // stands (M6 step 186).
    drawMediaRow(pixels, width, height, state, labelScale)

    // The DONE button.
    val (x0, y0, w, h) = rectPx(AudioSettingsPanelLayout.doneButton, width, height)
    val isHovered = state.hover?.let { AudioSettingsPanelLayout.doneButton.contains(it.u, it.v) } ?: false
    fillRect(pixels, width, height, x0, y0, w, h, if (isHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
    if (isHovered) {
        drawRectOutline(pixels, width, height, x0, y0, w, h, pxScale(2, height), HOVER_OUTLINE)
    }
    val textY = y0 + (h - 7 * labelScale) / 2
    drawTextCentred(pixels, width, height, "DONE", labelScale, x0 + w / 2, textY, BUTTON_TEXT)

    // The status line, centred at the bottom — red when it is an error.
    // It fits whole (step 334): these were the last
    // seven panels still clipping the status to its
    // 85-char prefix at the default panel, while every
    // other panel's status steps down (steps 311-325);
    // a status naming grid text (the pay line names the
    // object, the people filter names the query) lost
    // its tail. The line steps down via
    // centredTextScale from base type 2 over the full
    // panel width, capped at that scale's span,
    // vertically centred on the status row; a line of
    // 85 or fewer draws exactly as before, and a longer
    // line clips only at the scale-1 floor (170 held).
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

private fun rectPx(rect: PanelRect, width: Int, height: Int): IntArray {
    return intArrayOf(
        (rect.x * width).toInt(),
        (rect.y * height).toInt(),
        (rect.w * width).toInt(),
        (rect.h * height).toInt(),
    )
}

private fun drawSoundRow(
    pixels: ByteArray, width: Int, height: Int,
    state: AudioSettingsPanelState, labelScale: Int,
) {
    val row = AudioSettingsPanelLayout.soundRow
    val box = AudioSettingsPanelLayout.boxRect(row)
    val (bx0, by0, bw, bh) = rectPx(box, width, height)
    val isHovered = state.hover?.let { row.contains(it.u, it.v) } ?: false
    // The box: hover lightens the fill; the row is always
    // available — sound has no capability to lack.
    fillRect(pixels, width, height, bx0, by0, bw, bh, if (isHovered) BOX_FILL_HOVER else BOX_FILL)
    drawRectOutline(pixels, width, height, bx0, by0, bw, bh, pxScale(1, height), BOX_BORDER)
    if (isHovered) {
        drawRectOutline(pixels, width, height, bx0, by0, bw, bh, pxScale(2, height), HOVER_OUTLINE)
    }
    if (state.settings.soundOn) {
        // A teal X inside the box (the form's checkbox mark).
        val inset = pxScale(5, height)
        val thick = pxScale(2, height)
        val inner = minOf(bw, bh) - 2 * inset
        for (i in 0 until inner) {
            fillRect(pixels, width, height, bx0 + inset + i, by0 + inset + i, thick, thick, BORDER)
            fillRect(pixels, width, height, bx0 + inset + inner - 1 - i, by0 + inset + i, thick, thick, BORDER)
        }
    }
    // The label + description, right of the box.
    val labelX = (0.1172f * width).toInt()
    val labelY = by0 + (bh - 7 * labelScale) / 2 - pxScale(8, height)
    drawText(pixels, width, height, "SOUND", labelScale, labelX, labelY, LABEL_TEXT)
    drawText(pixels, width, height, "PLAY SOUNDS IN 3D", labelScale, labelX, labelY + pxScale(14, height), LABEL_TEXT)
    // The state at the right edge: ON in teal, OFF plain.
    val stateText = if (state.settings.soundOn) "ON" else "OFF"
    val stateColor = if (state.settings.soundOn) BORDER else LABEL_TEXT
    val stateW = textWidth(stateText, labelScale)
    val stateX = (0.9531f * width).toInt() - stateW
    val stateY = by0 + (bh - 7 * labelScale) / 2
    drawText(pixels, width, height, stateText, labelScale, stateX, stateY, stateColor)
}

private fun drawVolumeRow(
    pixels: ByteArray, width: Int, height: Int,
    state: AudioSettingsPanelState, labelScale: Int,
) {
    val row = AudioSettingsPanelLayout.volumeRow
    val (rx0, ry0, rw, rh) = rectPx(row, width, height)
    val isHovered = state.hover?.let { row.contains(it.u, it.v) } ?: false
    if (isHovered) {
        drawRectOutline(pixels, width, height, rx0, ry0, rw, rh, pxScale(2, height), HOVER_OUTLINE)
    }
    // The label + description at the row's left edge — no
    // box on this row, the steppers are the controls.
    val labelX = (0.0469f * width).toInt()
    val labelY = ry0 + (rh - 7 * labelScale) / 2 - pxScale(8, height)
    drawText(pixels, width, height, "VOLUME", labelScale, labelX, labelY, LABEL_TEXT)
    drawText(pixels, width, height, "WORLD + PREVIEW", labelScale, labelX, labelY + pxScale(14, height), LABEL_TEXT)
    // The level bar: ten blocks, filled to the level,
    // teal while sound is on, the box fill while off.
    val (barX0, barY0, barW, barH) = rectPx(AudioSettingsPanelLayout.volumeBar, width, height)
    val blockW = barW / VrAudioSettings.VOLUME_LEVELS
    for (i in 0 until VrAudioSettings.VOLUME_LEVELS) {
        val filled = i < state.settings.volumeLevel
        val color = when {
            filled && state.settings.soundOn -> BORDER
            filled -> BOX_FILL_HOVER
            else -> BOX_FILL
        }
        fillRect(
            pixels, width, height,
            barX0 + i * blockW + 2, barY0, blockW - 4, barH, color,
        )
    }
    // The steppers: teal while sound is on, dim while off
    // (the flat slider's disabled rule, visible), hover
    // lightens them only while they work.
    drawStepper(pixels, width, height, AudioSettingsPanelLayout.volDownButton, "-", state, labelScale, state.settings.soundOn)
    drawStepper(pixels, width, height, AudioSettingsPanelLayout.volUpButton, "+", state, labelScale, state.settings.soundOn)
    // The percent at the right edge.
    val percent = state.settings.volumePercent
    val percentW = textWidth(percent, labelScale)
    val percentX = (0.9531f * width).toInt() - percentW
    val percentY = ry0 + (rh - 7 * labelScale) / 2
    drawText(
        pixels, width, height, percent, labelScale, percentX, percentY,
        if (state.settings.soundOn) VALUE_TEXT else LABEL_TEXT,
    )
}

private fun drawStepper(
    pixels: ByteArray, width: Int, height: Int,
    rect: PanelRect, glyph: String,
    state: AudioSettingsPanelState, labelScale: Int,
    enabled: Boolean,
) {
    val (x0, y0, w, h) = rectPx(rect, width, height)
    val isHovered = state.hover?.let { rect.contains(it.u, it.v) } ?: false
    val fill = when {
        !enabled -> BUTTON_FILL_BUSY
        isHovered -> BUTTON_FILL_HOVER
        else -> BUTTON_FILL
    }
    fillRect(pixels, width, height, x0, y0, w, h, fill)
    if (isHovered && enabled) {
        drawRectOutline(pixels, width, height, x0, y0, w, h, pxScale(2, height), HOVER_OUTLINE)
    }
    val glyphW = textWidth(glyph, labelScale)
    drawText(
        pixels, width, height, glyph, labelScale,
        x0 + (w - glyphW) / 2, y0 + (h - 7 * labelScale) / 2, BUTTON_TEXT,
    )
}

private fun drawMediaRow(
    pixels: ByteArray, width: Int, height: Int,
    state: AudioSettingsPanelState, labelScale: Int,
) {
    val row = AudioSettingsPanelLayout.mediaRow
    val (rx0, ry0, rw, rh) = rectPx(row, width, height)
    val isHovered = state.hover?.let { row.contains(it.u, it.v) } ?: false
    if (isHovered) {
        drawRectOutline(pixels, width, height, rx0, ry0, rw, rh, pxScale(2, height), HOVER_OUTLINE)
    }
    // The label + the media state under it, at the row's
    // left edge — no box on this row, the action at the
    // right edge is the control. The state is the
    // activity's line (NO MEDIA / LOADING VIDEO... /
    // PLAYING / PAUSED / STOPPED), "NO MEDIA" while none
    // stands.
    val labelX = (0.0469f * width).toInt()
    val labelY = ry0 + (rh - 7 * labelScale) / 2 - pxScale(8, height)
    drawText(pixels, width, height, "MEDIA", labelScale, labelX, labelY, LABEL_TEXT)
    val mediaLine = state.mediaStatus.ifEmpty { "NO MEDIA" }
    drawText(pixels, width, height, mediaLine, labelScale, labelX, labelY + pxScale(14, height), LABEL_TEXT)
    // The action at the right edge — PLAY / PAUSE in teal
    // while audio media stands, nothing when there is
    // nothing to play.
    if (state.mediaAction.isNotEmpty()) {
        val actionW = textWidth(state.mediaAction, labelScale)
        val actionX = (0.9531f * width).toInt() - actionW
        val actionY = ry0 + (rh - 7 * labelScale) / 2
        drawText(pixels, width, height, state.mediaAction, labelScale, actionX, actionY, BORDER)
    }
}

private fun drawMusicRow(
    pixels: ByteArray, width: Int, height: Int,
    state: AudioSettingsPanelState, labelScale: Int,
) {
    val row = AudioSettingsPanelLayout.musicRow
    val box = AudioSettingsPanelLayout.boxRect(row)
    val (bx0, by0, bw, bh) = rectPx(box, width, height)
    val isHovered = state.hover?.let { row.contains(it.u, it.v) } ?: false
    // The box: hover lightens the fill; the row is always
    // available — parcel music has no capability to lack.
    fillRect(pixels, width, height, bx0, by0, bw, bh, if (isHovered) BOX_FILL_HOVER else BOX_FILL)
    drawRectOutline(pixels, width, height, bx0, by0, bw, bh, pxScale(1, height), BOX_BORDER)
    if (isHovered) {
        drawRectOutline(pixels, width, height, bx0, by0, bw, bh, pxScale(2, height), HOVER_OUTLINE)
    }
    if (state.settings.musicOn) {
        // A teal X inside the box (the form's checkbox mark).
        val inset = pxScale(5, height)
        val thick = pxScale(2, height)
        val inner = minOf(bw, bh) - 2 * inset
        for (i in 0 until inner) {
            fillRect(pixels, width, height, bx0 + inset + i, by0 + inset + i, thick, thick, BORDER)
            fillRect(pixels, width, height, bx0 + inset + inner - 1 - i, by0 + inset + i, thick, thick, BORDER)
        }
    }
    // The label + the stream state under it, right of the
    // box — the state is the activity's line (NO STREAM /
    // PLAYING / ...), "PARCEL STREAM" while none stands.
    val labelX = (0.1172f * width).toInt()
    val labelY = by0 + (bh - 7 * labelScale) / 2 - pxScale(8, height)
    drawText(pixels, width, height, "MUSIC", labelScale, labelX, labelY, LABEL_TEXT)
    val streamLine = state.musicStatus.ifEmpty { "PARCEL STREAM" }
    drawText(pixels, width, height, streamLine, labelScale, labelX, labelY + pxScale(14, height), LABEL_TEXT)
    // The music steppers: teal while music is on, dim
    // while off (the flat slider's disabled rule,
    // visible), hover lightens them only while they work.
    drawStepper(pixels, width, height, AudioSettingsPanelLayout.musicVolDownButton, "-", state, labelScale, state.settings.musicOn)
    drawStepper(pixels, width, height, AudioSettingsPanelLayout.musicVolUpButton, "+", state, labelScale, state.settings.musicOn)
    // The music percent at the right edge.
    val percent = state.settings.musicVolumePercent
    val percentW = textWidth(percent, labelScale)
    val percentX = (0.9531f * width).toInt() - percentW
    val percentY = by0 + (bh - 7 * labelScale) / 2
    drawText(
        pixels, width, height, percent, labelScale, percentX, percentY,
        if (state.settings.musicOn) VALUE_TEXT else LABEL_TEXT,
    )
}
