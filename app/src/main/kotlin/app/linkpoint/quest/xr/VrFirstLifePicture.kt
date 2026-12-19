package app.linkpoint.quest.xr

import app.linkpoint.core.model.PendingOffer
import java.util.UUID

/**
 * M6 parity, step 100 — edit our own first-life picture
 * from VR (docs/M6-OWN-PROFILE-FIRST-LIFE-PICTURE.md).
 *
 * Pure Kotlin, no Android imports: the first-life picture
 * the profile view's first-life tab shows (M6, step 97 —
 * docs/M6-PROFILE-FIRST-LIFE.md) becomes something the
 * wearer can rewrite, the way the first-life about text
 * became rewritable in step 98. The picture is the
 * profile record's `flImageId` — the texture's asset id,
 * never the inventory item's id — and the update is the
 * dataserver's AvatarPropertiesUpdate (Low 174), the
 * same send the about / URL / first-life-about / publish
 * edits ride, carrying the whole record back with only
 * the first-life picture new.
 *
 * The pick is a texture from the wearer's inventory: the
 * picker is the move-folder picker's shape
 * ([MoveFolderPanelState] + `renderMoveFolderPanelPixels`,
 * the same layout and hit test, the same nine rows a page,
 * only the verb changes — the notice-attachment picker's
 * shape too), opening at the Textures system folder
 * (`typeDefault == 0`, `FT_TEXTURE` — the `llfoldertype.h`
 * table the base's `InventoryOrphans` cites, where the
 * folder type mirrors the asset type exactly as the
 * Landmarks folder's 3 mirrors `AT_LANDMARK` and the
 * calling-card folder's 2 mirrors its type) when the
 * skeleton knows it, at the root otherwise. A folder row
 * opens that folder (fetching on demand, the inventory
 * view's rule); a texture row picks that texture and
 * sends the update at once — the pick is the send, like
 * the publish toggles' one tap — and closes the picker
 * back to the profile view. BACK closes it with nothing
 * picked, like the composer's own BACK.
 *
 * Honesty rules, all harness-checked:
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

/** The inventory folder type for textures (`FT_TEXTURE`, `llfoldertype.h`) — linkpoint-base's own mock grid builds the "Textures" folder with typeDefault 0. */
const val TEXTURES_FOLDER_TYPE: Int = 0

/** The asset type for texture items (`AT_TEXTURE`, the trunk's `InventoryItem` table). */
const val TEXTURE_ASSET_TYPE: Int = 0

/** The title the first-life picture picker wears — the move picker's shape, the picture's verb. */
const val FIRST_LIFE_PICTURE_PICKER_TITLE: String = "1ST LIFE PICTURE"

/** What the first-life picture picker reads when the open folder lists nothing at all. */
const val FIRST_LIFE_PICTURE_PICKER_EMPTY_TEXT: String = "EMPTY FOLDER"

/**
 * One picked first-life picture: the inventory item's id
 * (what identifies the row) and the texture's asset id
 * (what the update carries as the new `flImageId`), and
 * the name the profile's status line shows (what the
 * wearer picked). The name is display only — the send
 * never carries it.
 */
data class FirstLifePicturePick(
    val itemId: UUID,
    val assetId: UUID,
    val itemName: String,
) {
    // The picked texture's name never
    // rides a toString (M6 step 527);
    // the ids stay, and the tap word
    // inherits this.
    override fun toString(): String =
        "FirstLifePicturePick(itemId=$itemId, " +
            "assetId=$assetId, " +
            "itemName=<redacted>)"
}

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
 * is exactly the step-100 picker.
 */
fun firstLifePictureRows(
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
sealed interface FirstLifePictureTap {
    /** A folder row — open that folder (fetching on demand). */
    data class Folder(val folderId: UUID) : FirstLifePictureTap
    /** A texture row — picture that texture, by asset id. */
    data class Picture(val pick: FirstLifePicturePick) : FirstLifePictureTap
    /**
     * The "CLEAR PICTURE" row (M6 step 102 —
     * docs/M6-OWN-PROFILE-PICTURE-CLEAR.md) — clear the
     * first-life picture back to the zero id.
     */
    object Clear : FirstLifePictureTap
    /** Neither a folder nor a texture of this folder — the row is stale, and the tap sends nothing. */
    object Unknown : FirstLifePictureTap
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
fun firstLifePictureTap(inventory: VrInventory, folderId: UUID, rowId: UUID): FirstLifePictureTap {
    if (rowId == CLEAR_PICTURE_ROW_ID) return FirstLifePictureTap.Clear
    if (rowId in inventory.state.folders) return FirstLifePictureTap.Folder(rowId)
    val item = inventory.state.items[folderId]?.firstOrNull { it.id == rowId }
    if (item != null && item.assetType == TEXTURE_ASSET_TYPE && item.assetId != null) {
        // The name the status line shows: the item's own, or
        // its asset-type label when it has none — the
        // inventory view's blank-name rule, so the line never
        // reads "PICTURE SAVED" with nothing after it.
        val name = item.name.ifBlank { PendingOffer.assetTypeLabelFor(item.assetType) }
        return FirstLifePictureTap.Picture(FirstLifePicturePick(item.id, item.assetId, name))
    }
    return FirstLifePictureTap.Unknown
}

/**
 * Refuse a first-life picture pick that changes nothing —
 * the grid's record already pictures this texture, so
 * there is nothing to send. The comparison is by asset
 * id, never by name: two textures sharing a name are
 * distinct pictures.
 */
fun validateFirstLifePicture(entry: ProfileEntry, assetId: UUID): String? =
    if (assetId == entry.flImageId) "PICTURE UNCHANGED" else null

/**
 * Refuse a first-life picture clear that changes nothing
 * — the grid's record already pictures nothing, so there
 * is nothing to send (M6 step 102 —
 * docs/M6-OWN-PROFILE-PICTURE-CLEAR.md). The comparison
 * is by id: a zero `flImageId` is no picture, never a
 * fetch.
 */
fun validateClearFirstLifePicture(entry: ProfileEntry): String? =
    if (entry.flImageId == UUID(0, 0)) "NO PICTURE" else null

/**
 * The first-life picture picker's title:
 * [FIRST_LIFE_PICTURE_PICKER_TITLE] ("1ST LIFE
 * PICTURE"), with its page when there is more
 * than one — the step-100 shape. Filtered (M6
 * step 230 — docs/M6-PICTURE-PICKER-FILTER.md),
 * the count is matches against the open
 * folder's listed list — "(3/40)", even at zero
 * matches — before the page, so a filtered list
 * never reads as the whole folder. The counts'
 * longest realistic form, "(255/255) (29/29)",
 * is 18 chars after the 16-char base — 34 in
 * all, inside the title's 42-character clip at
 * 1024 wide. The filter model itself is shared
 * with the profile picker ([pictureFilter] in
 * VrProfilePicture.kt); only the standing
 * query/draft/cursor and the keyboard field are
 * this picker's own.
 */
fun firstLifePictureTitle(
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = 0,
    listedCount: Int = 0,
): String = moveFolderTitle(
    FIRST_LIFE_PICTURE_PICKER_TITLE, page, pageCount, filterQuery, matchedCount, listedCount,
)
