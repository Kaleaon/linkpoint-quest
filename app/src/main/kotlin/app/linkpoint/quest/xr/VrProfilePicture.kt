package app.linkpoint.quest.xr

import app.linkpoint.core.image.TextureData
import app.linkpoint.core.model.PendingOffer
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

/**
 * M6 parity, step 101 — edit our own profile picture
 * from VR (docs/M6-OWN-PROFILE-PICTURE.md): the first-life
 * picture became rewritable in step 100, and the profile
 * tab's box stayed display-only — this step closes that
 * gap, the same picker shape on the other field. The
 * picture is the profile record's `imageId` — the
 * texture's asset id, never the inventory item's id — and
 * the update is the dataserver's AvatarPropertiesUpdate
 * (Low 174), the same send the about / URL / first-life
 * / publish edits ride, carrying the whole record back
 * with only the profile picture new.
 *
 * The pick is a texture from the wearer's inventory: the
 * picker is the move-folder picker's shape
 * ([MoveFolderPanelState] + `renderMoveFolderPanelPixels`,
 * the same layout and hit test, the same nine rows a page,
 * only the verb changes — the first-life picture picker's
 * shape too), opening at the Textures system folder
 * (`TEXTURES_FOLDER_TYPE`, `FT_TEXTURE` — the
 * `llfoldertype.h` table, where the folder type mirrors
 * the asset type) when the skeleton knows it, at the root
 * otherwise. A folder row opens that folder (fetching on
 * demand, the inventory view's rule); a texture row picks
 * that texture and sends the update at once — the pick is
 * the send, like the publish toggles' one tap — and closes
 * the picker back to the profile view. BACK closes it with
 * nothing picked, like the composer's own BACK.
 *
 * Honesty rules, all harness-checked — the first-life
 * picture's, on the profile picture instead:
 * - The pick is by asset id, never by name: two textures
 *   sharing a name are distinct pictures, and a rename
 *   between the pick and the send never pictures the wrong
 *   one.
 * - Only textures appear as pickable rows: a folder could
 *   hold other kinds (a misfiled item, a subfolder's link),
 *   and those never appear — the animations list's
 *   discipline — so a tap on a row can only open a folder
 *   or picture a texture.
 * - A texture with no asset id (a zero `asset_id` in the
 *   fetch reply reads as null, step 13) can never be a
 *   picture and never appears as a row.
 * - A folder row never pictures: only a texture row does,
 *   and the row kind is resolved from the live inventory
 *   at tap time, never from the label — a folder and a
 *   texture can never be confused by a shared name.
 * - The send carries the picked asset id verbatim — if the
 *   texture left the inventory between the pick and the
 *   send, the grid's answer is the grid's, and the shell
 *   reports the send, not the arrival.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The title the profile picture picker wears — the move picker's shape, the picture's verb. */
const val PROFILE_PICTURE_PICKER_TITLE: String = "PROFILE PICTURE"

/** What the profile picture picker reads when the open folder lists nothing at all. */
const val PROFILE_PICTURE_PICKER_EMPTY_TEXT: String = "EMPTY FOLDER"

/**
 * One picked profile picture: the inventory item's id
 * (what identifies the row) and the texture's asset id
 * (what the update carries as the new `imageId`), and
 * the name the profile's status line shows (what the
 * wearer picked). The name is display only — the send
 * never carries it.
 */
data class ProfilePicturePick(
    val itemId: UUID,
    val assetId: UUID,
    val itemName: String,
)

/**
 * The picture picker's rows for [folderId]: the open
 * folder's entries as move-picker rows — a folder reads
 * "NAME /", a texture "NAME (Texture)", the inventory
 * view's own labels — so the wearer tells a row that
 * opens from a row that pictures before tapping it. Only
 * folders and textures list: a non-texture item never
 * appears, and a texture with no asset id never appears
 * either. An unloaded folder lists the subfolders the
 * skeleton already knows and no textures; an unknown
 * folder lists nothing.
 */
fun profilePictureRows(inventory: VrInventory, folderId: UUID): List<MoveFolderRow> =
    inventory.listedEntries(folderId)
        .filter { entry ->
            when (entry) {
                is InventoryEntry.Folder -> true
                is InventoryEntry.Item ->
                    entry.item.assetType == TEXTURE_ASSET_TYPE && entry.item.assetId != null
            }
        }
        .map { MoveFolderRow(it.rowId(), it.describe()) }

/** What a tap on one of the picker's rows means. */
sealed interface ProfilePictureTap {
    /** A folder row — open that folder (fetching on demand). */
    data class Folder(val folderId: UUID) : ProfilePictureTap
    /** A texture row — picture that texture, by asset id. */
    data class Picture(val pick: ProfilePicturePick) : ProfilePictureTap
    /** Neither a folder nor a texture of this folder — the row is stale, and the tap sends nothing. */
    object Unknown : ProfilePictureTap
}

/**
 * One tap on the picker's rows, resolved against the
 * live inventory: a folder id opens, a texture id of the
 * open folder pictures, anything else is unknown — the
 * tap is spent, never a guess. The folder check wins:
 * an id the inventory knows as a folder is a folder,
 * even if an item somehow shared it. A non-texture item
 * is unknown, not a picture — the rows never list one,
 * so this is the stale-row guard, not a second filter.
 */
fun profilePictureTap(inventory: VrInventory, folderId: UUID, rowId: UUID): ProfilePictureTap {
    if (rowId in inventory.state.folders) return ProfilePictureTap.Folder(rowId)
    val item = inventory.state.items[folderId]?.firstOrNull { it.id == rowId }
    if (item != null && item.assetType == TEXTURE_ASSET_TYPE && item.assetId != null) {
        // The name the status line shows: the item's own, or
        // its asset-type label when it has none — the
        // inventory view's blank-name rule, so the line never
        // reads "PICTURE SAVED" with nothing after it.
        val name = item.name.ifBlank { PendingOffer.assetTypeLabelFor(item.assetType) }
        return ProfilePictureTap.Picture(ProfilePicturePick(item.id, item.assetId, name))
    }
    return ProfilePictureTap.Unknown
}

/**
 * Refuse a profile picture pick that changes nothing —
 * the grid's record already pictures this texture, so
 * there is nothing to send. The comparison is by asset
 * id, never by name: two textures sharing a name are
 * distinct pictures.
 */
fun validateProfilePicture(entry: ProfileEntry, assetId: UUID): String? =
    if (assetId == entry.imageId) "PICTURE UNCHANGED" else null
