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
    // The decoded pictures never ride a
    // toString whole (M6 step 527); the
    // count and the failed ids stay.
    override fun toString(): String =
        "VrProfilePictures(" +
            "pictures=<redacted:${pictures.size}>, " +
            "failed=$failed)"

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
 * texture, a panel buffer shorter than the panel, or a
 * level-0 buffer shorter than the image is a programming
 * error and throws; a box partly outside the panel clips,
 * never writes out of bounds. Size and index arithmetic is
 * Long (M6 step 560, docs/M6-BLIT-TEXTURE-SIZE.md): in Int,
 * a 65536×65536 texture's byte count wrapped to zero, so a
 * short level 0 passed the size check and the blit indexed
 * past it; the panel buffer's size was never checked at
 * all; and a huge off-panel box looped over every cell of
 * the box instead of the clipped intersection.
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
    // Long, so a wrapping extent cannot read as a small one:
    // 65536x65536x4 is 2^34, not zero.
    require(pixels.size.toLong() >= width.toLong() * height * 4) {
        "panel buffer is ${pixels.size} bytes for a ${width}x$height panel"
    }
    val src = texture.levels[0]
    require(src.size.toLong() >= texture.width.toLong() * texture.height * 4) {
        "level 0 is ${src.size} bytes for a ${texture.width}x${texture.height} image"
    }
    // Clip the box to the panel before looping, in Long so a
    // box origin / extent near Int.MAX_VALUE cannot wrap:
    // only the intersection is walked, however large or far
    // off-panel the box claims to be.
    val dyFrom = maxOf(0L, -y0.toLong())
    val dyTo = minOf(h.toLong(), height.toLong() - y0)
    val dxFrom = maxOf(0L, -x0.toLong())
    val dxTo = minOf(w.toLong(), width.toLong() - x0)
    for (dy in dyFrom until dyTo) {
        val py = y0 + dy
        // Panel row dy from the top is texture row dy from the
        // top — the texture's level 0 stores row 0 at the
        // bottom, so the source row is counted from the bottom.
        val srcY = dy * texture.height / h
        val sRow = texture.height - 1 - srcY
        for (dx in dxFrom until dxTo) {
            val px = x0 + dx
            val srcX = dx * texture.width / w
            // Both indices land inside buffers the size checks
            // above proved large enough, so the Long index
            // always fits Int.
            val s = ((sRow * texture.width + srcX) * 4).toInt()
            val d = ((py * width + px) * 4).toInt()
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
) {
    // The picked texture's name never
    // rides a toString (M6 step 527);
    // the ids stay, and the tap word
    // inherits this.
    override fun toString(): String =
        "ProfilePicturePick(itemId=$itemId, " +
            "assetId=$assetId, " +
            "itemName=<redacted>)"
}

/**
 * The profile picture picker's rows for [folderId]: the open
 * folder's entries as move-picker rows — a folder reads
 * "NAME /", a texture "NAME (Texture)", the inventory
 * view's own labels — so the wearer tells a row that
 * opens from a row that pictures before tapping it. Only
 * folders and textures list: a non-texture item never
 * appears, and a texture with no asset id never appears
 * either. An unloaded folder lists the subfolders the
 * skeleton already knows and no textures; an unknown
 * folder lists nothing.
 *
 * M6 step 102 — clearing the picture
 * (docs/M6-OWN-PROFILE-PICTURE-CLEAR.md): while the open
 * profile already pictures one ([clearVisible]), a
 * "CLEAR PICTURE" row stands first — above the folders —
 * so the wearer can clear the picture from the same
 * picker that sets it. It is the picker's own action, not
 * a folder's content, so it lists on an unknown folder
 * too, and it counts toward the picker's nine rows a
 * page: a full folder gains a second page. With no
 * picture to clear the row never appears, so the picker
 * is exactly the step-101 picker.
 */
fun profilePictureRows(
    inventory: VrInventory,
    folderId: UUID,
    clearVisible: Boolean = false,
): List<MoveFolderRow> {
    val rows = inventory.listedEntries(folderId)
        .filter { entry ->
            when (entry) {
                is InventoryEntry.Folder -> true
                is InventoryEntry.Item ->
                    entry.item.assetType == TEXTURE_ASSET_TYPE && entry.item.assetId != null
            }
        }
        .map { MoveFolderRow(it.rowId(), it.describe()) }
    return if (clearVisible) {
        listOf(MoveFolderRow(CLEAR_PICTURE_ROW_ID, CLEAR_PICTURE_ROW_LABEL)) + rows
    } else {
        rows
    }
}

/** What a tap on one of the picker's rows means. */
sealed interface ProfilePictureTap {
    /** A folder row — open that folder (fetching on demand). */
    data class Folder(val folderId: UUID) : ProfilePictureTap
    /** A texture row — picture that texture, by asset id. */
    data class Picture(val pick: ProfilePicturePick) : ProfilePictureTap
    /**
     * The "CLEAR PICTURE" row (M6 step 102 —
     * docs/M6-OWN-PROFILE-PICTURE-CLEAR.md) — clear the
     * profile picture back to the zero id.
     */
    object Clear : ProfilePictureTap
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
 * The clear row resolves first: its id is the sentinel
 * no inventory entry can carry, so it can never be
 * mistaken for a folder or a texture.
 */
fun profilePictureTap(inventory: VrInventory, folderId: UUID, rowId: UUID): ProfilePictureTap {
    if (rowId == CLEAR_PICTURE_ROW_ID) return ProfilePictureTap.Clear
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

/**
 * M6 parity, step 102 — clear our own profile picture /
 * first-life picture from VR
 * (docs/M6-OWN-PROFILE-PICTURE-CLEAR.md).
 *
 * Pure Kotlin, no Android imports: the picture pickers
 * (steps 100/101) list textures only, so there was no
 * row that clears — a resident who wanted no picture had
 * no way to say so from VR. This step closes that gap:
 * a "CLEAR PICTURE" row stands first in each picker
 * while the open profile pictures one, and tapping it
 * sends the same AvatarPropertiesUpdate (Low 174) the
 * picture edits ride, carrying the whole record back
 * with only the picture new — the zero id, the grid's
 * own "no picture".
 *
 * The row is the picker's own action, shared by both
 * pickers: one sentinel id ([CLEAR_PICTURE_ROW_ID])
 * resolves it in both tap functions, and one label
 * ([CLEAR_PICTURE_ROW_LABEL]) draws it in both rows
 * lists. The sentinel is the all-ones UUID — the grid
 * never issues it as an inventory id (no inventory
 * entry can carry it), so the row can never be mistaken
 * for a folder or a texture, and the tap functions
 * resolve it before any inventory lookup. The row
 * appears exactly while the tab's picture stands: the
 * activity passes the tab's id, so a profile with no
 * picture never offers a no-op clear.
 *
 * Honesty rules, all harness-checked — the picture
 * edits', on the clear instead:
 * - The clear is by id, never by name: the send carries
 *   the zero UUID, so a rename between the tap and the
 *   send clears the same record.
 * - The send carries the whole record back with only the
 *   picture zeroed — the first-life picture, about text,
 *   first-life about text, profile URL and publish flags
 *   ride unchanged, the step-101 update's shape.
 * - A clear of a picture that is already gone refuses
 *   "NO PICTURE" and sends nothing — the row should
 *   never show then, so this is the stale-row guard, not
 *   a second filter.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The row id the "CLEAR PICTURE" row carries in both picture pickers — the all-ones UUID, never an inventory id. */
val CLEAR_PICTURE_ROW_ID: UUID = UUID(-1L, -1L)

/** The label the "CLEAR PICTURE" row wears in both picture pickers. */
const val CLEAR_PICTURE_ROW_LABEL: String = "CLEAR PICTURE"

/**
 * Refuse a profile picture clear that changes nothing —
 * the grid's record already pictures nothing, so there
 * is nothing to send. The comparison is by id: a zero
 * `imageId` is no picture, never a fetch.
 */
fun validateClearProfilePicture(entry: ProfileEntry): String? =
    if (entry.imageId == UUID(0, 0)) "NO PICTURE" else null

/**
 * M6 parity, step 230 — filter BOTH picture
 * pickers by their displayed label
 * (docs/M6-PICTURE-PICKER-FILTER.md).
 *
 * The profile (step 101) and first-life (step
 * 100) pickers already paged nine rows a page
 * over the open folder but had no filter, so
 * finding one texture among many meant paging
 * through all of it. The band between the rows
 * and the footer was wholly free (the
 * notice-attach picker's band, step 229), so
 * FILTER holds it full width, narrowing the
 * CURRENT folder's rows by the displayed label,
 * lit while a query stands.
 *
 * One shared model, two separate states — the
 * deliberate shape: the two pickers' rows are
 * the same [MoveFolderRow]s with the same
 * labels ("NAME /", "NAME (Texture)", and the
 * shared "CLEAR PICTURE" row), the same layout
 * and the same sub-visit, so the filter, tap,
 * apply, status and hit wrapper are shared here
 * exactly as [CLEAR_PICTURE_ROW_ID] already is.
 * What is NOT shared is the standing state: the
 * activity keeps a query + draft + cursor per
 * picker on its own keyboard field
 * (PROFILE_PICTURE_FILTER /
 * FIRST_LIFE_PICTURE_FILTER), so a query typed
 * in one picker can never narrow the other.
 * The state + renderer are shared with the
 * move, copy, task destination and
 * notice-attachment pickers, so FILTER rides
 * the [MoveFolderPanelState.showFilter] gate
 * (default off; both picture pickers now set
 * it, the last modes to join) behind the
 * picture pickers' own
 * [PictureFilterPanelLayout] wrapper — the
 * shared hit test is untouched.
 *
 * The CLEAR row filters by its label like any
 * other row — the surveyed decision: it is a
 * displayed row that counts toward the page
 * (step 102), so "clear" finds it and any other
 * query hides it until the filter clears, the
 * same predictability every other row has.
 * Pinning it above every filter would make an
 * empty match impossible to read as NO MATCHES
 * and the title counts dishonest (a pinned row
 * is neither matched nor listed content).
 * Clearing the filter (second FILTER tap, blank
 * DONE) always brings it back.
 *
 * Sub-visit rule (step 229's): the query
 * narrows the current folder only and clears on
 * descending into a folder (the folder openers,
 * which also cover the Textures/root open), on
 * BACK (which closes the picker — there is no
 * up-navigation), the picture pick, the CLEAR
 * pick, panel close, fresh login and every
 * path that closes the picker. A refused pick
 * or clear (PICTURE UNCHANGED / NO PICTURE /
 * NOT CONNECTED / NO PROFILE LOADED) leaves the
 * picker open, and the query stands across it,
 * on the narrowed list the refusal came from.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until
 * a real Quest runs it.
 */

/** The longest picture-filter query the keyboard takes (step 230 — docs/M6-PICTURE-PICKER-FILTER.md): the longest entry name, the notice-attach filter's cap. */
const val PICTURE_FILTER_MAX_LENGTH: Int = 63

/**
 * The current folder's rows narrowed to [query]
 * (step 230), shared by both picture pickers:
 * a blank query is the identity — the whole
 * list, the listed order untouched (CLEAR
 * first when it shows, then subfolders, then
 * textures, each sorted by name). Otherwise
 * the query is trimmed and matched
 * case-insensitively as a substring of exactly
 * what the row displays: the label — a folder's
 * "NAME /", a texture's "NAME (Texture)", the
 * CLEAR row's "CLEAR PICTURE" — so "/",
 * "(texture)" and "clear" narrow too. The row
 * id is never a haystack. Order preserved.
 * Purely local: no wire, no re-fetch, and it
 * narrows the open folder only — descending
 * clears it, so a query never silently narrows
 * a folder it was not typed against.
 */
fun pictureFilter(
    rows: List<MoveFolderRow>,
    query: String,
): List<MoveFolderRow> {
    val needle = query.trim()
    if (needle.isEmpty()) return rows
    return rows.filter { row -> row.label.contains(needle, ignoreCase = true) }
}

/** What a tap on the FILTER button means (step 230), shared by both picture pickers. */
sealed interface PictureFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : PictureFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : PictureFilterTap
}

/**
 * One FILTER tap, gated (step 230): with no
 * query standing the keyboard opens (draft
 * blank); with one standing the tap clears it
 * and the whole folder list returns — the arms'
 * toggle, so clearing never means backspacing
 * a query away. DONE on the keyboard with a
 * blank draft clears the same way
 * ([pictureFilterApply]).
 */
fun pictureFilterTap(query: String): PictureFilterTap =
    if (query.isBlank()) PictureFilterTap.OpenKeyboard
    else PictureFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 230):
 * the draft trimmed, capped at
 * [PICTURE_FILTER_MAX_LENGTH] — a blank draft
 * applies blank, which is the clear.
 */
fun pictureFilterApply(draft: String): String =
    draft.trim().take(PICTURE_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 230) — the query and the match count against
 * the current folder's whole listed list (the
 * CLEAR row counts in both when it matches,
 * like any row); a blank query (the clear)
 * reads empty.
 */
fun pictureFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * The profile picture picker's title:
 * [PROFILE_PICTURE_PICKER_TITLE] ("PROFILE
 * PICTURE"), with its page when there is more
 * than one — the step-101 shape. Filtered (step
 * 230), the count is matches against the open
 * folder's listed list — "(3/40)", even at zero
 * matches — before the page, so a filtered list
 * never reads as the whole folder. The counts'
 * longest realistic form, "(255/255) (29/29)",
 * is 18 chars after the 15-char base — 33 in
 * all, inside the title's 42-character clip at
 * 1024 wide.
 */
fun profilePictureTitle(
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    listedCount: Int = 0,
): String = moveFolderTitle(
    PROFILE_PICTURE_PICKER_TITLE, page, pageCount, filterQuery, matchedCount, listedCount,
)

/** One hit of a picture picker with its filter — a row (by visible index), FILTER, or a footer button (step 230), shared by both picture pickers. */
sealed interface PictureFilterHit {
    /** A tap on the [index]-th visible row — a folder row descends, a texture row pictures, the CLEAR row clears (the kind resolved live, never from the label). */
    data class FolderRow(val index: Int) : PictureFilterHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : PictureFilterHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : PictureFilterHit
    /** BACK — closes the picker back to the profile view, nothing picked. */
    object Back : PictureFilterHit
    /** FILTER — opens the keyboard for a query, or clears the standing one (M6, step 230). */
    object Filter : PictureFilterHit
}

/**
 * The picture pickers' own hit test (step 230),
 * shared by both — the shared-renderer trap
 * avoided by construction: the rows and footer
 * are shared with the move, copy, task
 * destination and notice-attachment pickers,
 * but FILTER is the picture pickers' own here,
 * so [MoveFolderPanelLayout.hitAt] and
 * [MoveFolderHit] stay untouched. Here the
 * FILTER rect is checked first and every other
 * hit maps from the shared test, so the lists
 * still can never drift.
 */
object PictureFilterPanelLayout {
    /**
     * FILTER — full width in the free band between
     * the rows and the footer (M6, step 230): the
     * rows end at y 0.586 and the footer sits at
     * y 0.7656, so the band at y 0.6641..0.75 sits
     * in the gap with room either side, wholly
     * free before this step.
     */
    val filterButton = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)

    /**
     * The picker hit at a click's UV, or null when
     * the click lands on no hit (title, gaps,
     * status line). A non-finite UV is no hit,
     * never a crash — the shared test's rule,
     * kept here before the FILTER check.
     */
    fun hitAt(u: Float, v: Float): PictureFilterHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (filterButton.contains(u, v)) return PictureFilterHit.Filter
        return when (val hit = MoveFolderPanelLayout.hitAt(u, v)) {
            null -> null
            MoveFolderHit.Back -> PictureFilterHit.Back
            MoveFolderHit.Prev -> PictureFilterHit.Prev
            MoveFolderHit.Next -> PictureFilterHit.Next
            is MoveFolderHit.FolderRow -> PictureFilterHit.FolderRow(hit.index)
        }
    }
}
