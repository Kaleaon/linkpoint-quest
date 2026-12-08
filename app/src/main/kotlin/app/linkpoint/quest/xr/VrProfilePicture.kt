package app.linkpoint.quest.xr

import app.linkpoint.core.image.TextureData
import java.util.UUID
import kotlin.math.max

/**
 * M6 parity, step 96 — the profile picture
 * (docs/M6-PROFILE-PICTURE.md).
 *
 * Pure Kotlin, no Android imports: the resident profile's
 * picture (the `imageId` the profile step kept for this
 * chunk — docs/M6-PROFILE.md) becomes something the wearer
 * can see while in-world. The picture fetches over the
 * region's GetTexture capability through the trunk's
 * [TextureFetcher] — the baked-texture path (M3,
 * docs/M3-BAKED-TEXTURES.md), the same shape with a
 * different capability: `request` once (the fetcher
 * dedups), `peek` each frame, so the picture lands on the
 * panel the frame it decodes. The panel is a 2D rasterized
 * RGBA8 buffer, not a Filament texture, so the decoded
 * level-0 pixels blit straight into it ([blitTextureData])
 * — no GPU upload rides this step, and no trunk file
 * changes, so no SEAM entry is owed.
 *
 * The picture box is the profile panel's top-right square
 * ([ProfilePanelLayout.pictureBox]): the NAME / BORN /
 * PARTNER rows narrow to end at its left edge
 * ([profileFieldMaxChars]) while it shows, so no text ever
 * runs under the picture; the ABOUT lines and the URL sit
 * below it and keep their full width. The box draws
 * whenever a record stands: the picture when it decoded,
 * "LOADING" while the fetch is in flight, "NO PICTURE"
 * when the resident has no picture (a zero image id) or
 * the fetch failed. A failed fetch never retries every
 * frame — the activity clears the failure when the profile
 * is re-asked, so reopening (or RETRY / REFRESH) retries
 * it. The first-life picture (`flImageId`) rides the same
 * box on the first-life tab (M6 step 97 —
 * docs/M6-PROFILE-FIRST-LIFE.md): [profilePictureIdFor]
 * picks which asset id the box shows, and the same cache —
 * keyed by asset id, so the two pictures never collide —
 * the same fetch tick and the same blit carry it.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * The profile pictures this login, keyed by the picture's
 * asset id (the entry's `imageId`) — an immutable value, so
 * one volatile write swaps the whole cache (the profiles
 * discipline): the loop thread writes it (the pixels
 * provider, when a fetch lands) while the loop thread reads
 * it (the same provider, building the panel state) — no torn
 * reads. [failed] is the ids whose fetch failed; a failed id
 * never re-requests until the activity clears it on a
 * profile re-ask. A fresh login starts empty.
 */
data class VrProfilePictures(
    val pictures: Map<UUID, TextureData> = emptyMap(),
    val failed: Set<UUID> = emptySet(),
) {
    companion object {
        val EMPTY = VrProfilePictures()
    }

    /** The decoded picture for [id], or null while it has not landed yet. */
    fun pictureFor(id: UUID): TextureData? = pictures[id]

    /** True when [id]'s fetch failed (and no retry has been asked for). */
    fun hasFailed(id: UUID): Boolean = id in failed

    /**
     * Record [data] for [id] — the fetch landed: the picture
     * joins the cache, and the id leaves failed, so a retried
     * fetch that answers clears the old failure.
     */
    fun withPicture(id: UUID, data: TextureData): VrProfilePictures = copy(
        pictures = pictures + (id to data),
        failed = failed - id,
    )

    /** Mark [id] failed — the fetch went out and no picture came back for it. */
    fun markFailed(id: UUID): VrProfilePictures =
        copy(failed = failed + id)

    /**
     * Clear [id]'s failure — a profile re-ask, so the next
     * frame fetches again instead of reading "NO PICTURE"
     * for the rest of the login. The picture itself, when
     * one stands, is untouched: a re-ask never drops what
     * the wearer already saw.
     */
    fun clearFailed(id: UUID): VrProfilePictures =
        copy(failed = failed - id)
}

/**
 * Whether the profile view shows the picture box — exactly
 * while a record stands ([entry] non-null). A zero image id
 * is a resident with no picture: the box still draws (reading
 * "NO PICTURE"), so the layout never shifts between a
 * resident with a picture and one without — but no fetch
 * ever goes out for it (the activity checks the id). No
 * record, no box: the loading / failed states own the rows'
 * area until one lands.
 */
fun profilePictureVisible(entry: ProfileEntry?): Boolean =
    entry != null

/**
 * The asset id the profile view's picture box shows for
 * [entry] — the first-life picture (`flImageId`) while the
 * first-life tab is showing ([showFirstLife], M6 step 97 —
 * docs/M6-PROFILE-FIRST-LIFE.md), the profile picture
 * (`imageId`) otherwise. Null when there is no record, or
 * when the tab's id is the zero UUID: a resident with no
 * picture on that tab reads "NO PICTURE" there, never a
 * fetch — the activity checks the id before it asks the
 * fetcher. The cache is keyed by asset id, so the two tabs'
 * pictures never collide and a re-baked picture is a new
 * id either way.
 */
fun profilePictureIdFor(entry: ProfileEntry?, showFirstLife: Boolean): UUID? {
    if (entry == null) return null
    val id = if (showFirstLife) entry.flImageId else entry.imageId
    return id.takeIf { it != UUID(0, 0) }
}

/**
 * How many characters fit on the profile view's field rows
 * (NAME / BORN / PARTNER, and the ABOUT label — the rows
 * whose y-range the picture box overlaps) at [width] ×
 * [height]. While the picture box shows ([pictureVisible]),
 * the rows end at the box's left edge; otherwise they run
 * the rows' full width. The ABOUT lines and the URL sit
 * below the box and always use the full width — this is
 * the field rows' count only, never theirs.
 */
fun profileFieldMaxChars(width: Int, height: Int, pictureVisible: Boolean): Int {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val lineScale = pxScale(2, height)
    val rowsLeft = (ImPanelLayout.threadArea.x * width).toInt()
    val rowsRight = if (pictureVisible) {
        (ProfilePanelLayout.pictureBox.x * width).toInt()
    } else {
        ((ImPanelLayout.threadArea.x + ImPanelLayout.threadArea.w) * width).toInt()
    }
    return max(1, (rowsRight - rowsLeft) / (6 * lineScale))
}

/**
 * Blit [texture]'s level-0 RGBA8 into [pixels] at
 * ([x0], [y0], [w] × [h]) — nearest-neighbour, scaled to
 * the box. The texture's level 0 is bottom-row-first
 * (v = 0 at the bottom) while the panel buffer is
 * top-row-first, so the rows flip: the panel's top row
 * reads the texture's top row. A fully opaque source pixel
 * replaces the panel pixel; a fully transparent one leaves
 * it alone; a partly transparent one blends src-over the
 * panel pixel, so a picture with an alpha channel never
 * punches a hole in the panel. A non-positive box, an empty
 * texture, or a level-0 buffer shorter than the image is a
 * programming error and throws; a box partly outside the
 * panel clips, never writes out of bounds.
 */
fun blitTextureData(
    pixels: ByteArray,
    width: Int,
    height: Int,
    texture: TextureData,
    x0: Int,
    y0: Int,
    w: Int,
    h: Int,
) {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    require(w > 0) { "blit width must be positive, was $w" }
    require(h > 0) { "blit height must be positive, was $h" }
    require(texture.width > 0) { "texture width must be positive, was ${texture.width}" }
    require(texture.height > 0) { "texture height must be positive, was ${texture.height}" }
    require(texture.levels.isNotEmpty()) { "texture has no mip levels" }
    val src = texture.levels[0]
    require(src.size >= texture.width * texture.height * 4) {
        "level 0 is ${src.size} bytes for a ${texture.width}x${texture.height} image"
    }
    for (dy in 0 until h) {
        val py = y0 + dy
        if (py !in 0 until height) continue
        // Panel row dy from the top is texture row dy from the
        // top — the texture's level 0 stores row 0 at the
        // bottom, so the source row is counted from the bottom.
        val srcY = (dy * texture.height) / h
        val sRow = texture.height - 1 - srcY
        for (dx in 0 until w) {
            val px = x0 + dx
            if (px !in 0 until width) continue
            val srcX = (dx * texture.width) / w
            val s = (sRow * texture.width + srcX) * 4
            val d = (py * width + px) * 4
            val a = src[s + 3].toInt() and 0xFF
            when (a) {
                255 -> {
                    pixels[d] = src[s]
                    pixels[d + 1] = src[s + 1]
                    pixels[d + 2] = src[s + 2]
                    pixels[d + 3] = 255.toByte()
                }
                0 -> Unit
                else -> {
                    for (k in 0..2) {
                        val sv = src[s + k].toInt() and 0xFF
                        val dv = pixels[d + k].toInt() and 0xFF
                        pixels[d + k] = ((sv * a + dv * (255 - a)) / 255).toByte()
                    }
                    pixels[d + 3] = 255.toByte()
                }
            }
        }
    }
}
