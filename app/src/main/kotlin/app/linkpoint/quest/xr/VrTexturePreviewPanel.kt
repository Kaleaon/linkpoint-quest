package app.linkpoint.quest.xr

import app.linkpoint.core.image.TextureData
import kotlin.math.max

/**
 * M6 parity, step 180 — preview a texture from the inventory
 * view (docs/M6-TEXTURE-PREVIEW.md).
 *
 * Pure Kotlin, no Android imports: the texture preview view
 * — the same quad panel, the same list layout, the same
 * laser + trigger-click pointer as the notecard reader —
 * and the wearer sees a texture they already own: a tap
 * on a texture row in the inventory view opens its picture
 * here; BACK returns to the folder. The picture fills the
 * list area fitted, never stretched ([texturePreviewFit]),
 * so a square texture reads square and a wide one reads
 * wide. The picture itself is never a hit — a tap on it
 * reads nothing, so the view has no row hits, only the
 * footer: the notecard reader's rule, with only BACK in
 * the footer, because a single picture has no pages to
 * walk.
 *
 * The fetch states read in the picture area, the profile
 * view's idiom: "LOADING..." while the GetTexture fetch
 * is in flight, "COULD NOT LOAD" when it fails (the status
 * line names the miss — "NOT CONNECTED", "NO ASSET ID",
 * "NO GETTEXTURE CAPABILITY"), and no empty-texture hint:
 * a texture with no pixels is a fetch failure, never a
 * blank picture. A failed fetch retries on reopen — a tap
 * on the row re-opens the view and re-asks, the profile's
 * retry-on-reopen rule — so no RETRY button rides this
 * view.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One snapshot of the texture preview, as the panel draws
 * it. [title] is the texture's name, uppercased by the
 * activity; [texture] is the decoded picture, or null
 * while the fetch is in flight or failed — the renderer
 * blits it ([blitTextureData]) fitted into the list area
 * from the panel's own geometry, the profile view's
 * idiom, so the fit never drifts from the draw;
 * [loading] says the GetTexture fetch is in flight;
 * [failed] says it failed; [hover] is the loop thread's
 * live hover; [status] is the one-line confirmation /
 * refusal shown at the bottom.
 */
data class TexturePreviewPanelState(
    val title: String = "TEXTURE",
    val texture: TextureData? = null,
    val loading: Boolean = false,
    val failed: Boolean = false,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
) {
    // The title, texture, hover and status
    // never ride a toString (M6 step 523);
    // the flags stay.
    override fun toString(): String =
        "TexturePreviewPanelState(" +
            "title=<redacted>, " +
            "texture=<redacted:${texture != null}>, " +
            "loading=$loading, failed=$failed, " +
            "hover=<redacted:${hover != null}>, " +
            "status=<redacted>, " +
            "statusError=$statusError)"
}

/** One hit of the texture preview — BACK only. The picture itself is never a hit. */
sealed interface TexturePreviewPanelHit {
    /** BACK — closes the preview back to the inventory view. */
    object Back : TexturePreviewPanelHit
}

/**
 * The preview's hit test — the notecard reader's layout,
 * shared by design: the same 1024×512 panel, the same
 * BACK rect, so the views can never drift. BACK is the
 * only hit: a tap on the picture reads nothing. A
 * non-finite UV is no hit, never a crash.
 */
object TexturePreviewPanelLayout {
    /** BACK — the list layout's own BACK, centred under the picture. */
    val backButton = ImPanelLayout.backButton

    /**
     * The preview hit at a click's UV, or null when the
     * click lands on no hit (title, picture, gaps, status
     * line).
     */
    fun hitAt(u: Float, v: Float): TexturePreviewPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return TexturePreviewPanelHit.Back
        return null
    }
}

/**
 * Renders the texture preview into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view, the inventory
 * view, the point picker, the landmark picker, the history
 * picker, the notecard reader and the script reader, so
 * the upload swizzles R↔B for a BGRA runtime exactly like
 * the copy does. [width] / [height] must be positive (a
 * programming error throws); any size works — the layout
 * is fractional, the font scales with the height.
 *
 * The picture blits fitted into the list area, centred;
 * the fetch states read there instead, centred too, dim.
 * The footer carries BACK alone, live — there is no page
 * to walk, so no PREV / NEXT rides this view. A long
 * status steps down a size so it fits whole (step 334).
 */
fun renderTexturePreviewPanelPixels(
    state: TexturePreviewPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // The picture area is the list area: the same rows the
    // inventory list, the notecard text and the script
    // source read, so the picture never drifts from the
    // rows it replaces.
    val (ax, ay, aw, ah) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )

    // Title, centred — the texture's name. A long name
    // steps the title down a size so it fits whole
    // (step 263 — it used to clip to its 42-char
    // prefix); a short title draws exactly as before.
    val fittedTitleScale = panelTitleScale(state.title, width, height)
    drawTextCentred(
        pixels, width, height,
        state.title.take(panelTitleMaxChars(width, fittedTitleScale)),
        fittedTitleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The picture, or the fetch state in its place,
    // centred in the area: the hint's band is the area's
    // own middle, not its first row — a picture has no
    // first line to stand on.
    val hintY = ay + (ah - 7 * lineScale) / 2
    when {
        state.loading -> {
            drawTextCentred(
                pixels, width, height, "LOADING...", lineScale,
                ax + aw / 2, hintY, LABEL_TEXT,
            )
        }
        state.failed -> {
            drawTextCentred(
                pixels, width, height, "COULD NOT LOAD", lineScale,
                ax + aw / 2, hintY, LABEL_TEXT,
            )
        }
        state.texture == null -> {
            drawTextCentred(
                pixels, width, height, "LOADING...", lineScale,
                ax + aw / 2, hintY, LABEL_TEXT,
            )
        }
        else -> {
            val texture = state.texture
            val fit = texturePreviewFit(ax, ay, aw, ah, texture.width, texture.height)
            blitTextureData(pixels, width, height, texture, fit.x, fit.y, fit.w, fit.h)
        }
    }

    // The footer: BACK alone, live — the same button the
    // notecard reader draws, so the hand finds it in the
    // same place; a hovered BACK wears the hover fill +
    // outline.
    fun drawFooterButton(rect: PanelRect, label: String) {
        val (bx, by, bw, bh) = intArrayOf(
            (rect.x * width).toInt(),
            (rect.y * height).toInt(),
            (rect.w * width).toInt(),
            (rect.h * height).toInt(),
        )
        val hovered = state.hover?.let { rect.contains(it.u, it.v) } ?: false
        val fill = if (hovered) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, bx, by, bw, bh, fill)
        if (hovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val labelY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, label, valueScale, bx + bw / 2, labelY, BUTTON_TEXT)
    }
    drawFooterButton(TexturePreviewPanelLayout.backButton, "BACK")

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
