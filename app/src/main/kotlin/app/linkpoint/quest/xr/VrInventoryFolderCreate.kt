package app.linkpoint.quest.xr

/**
 * M6 parity, step 42 — create a new inventory folder from VR
 * (docs/M6-INVENTORY.md).
 *
 * Pure Kotlin, no Android imports: the new-folder arm for the
 * inventory view. Creating a folder is not destructive — the
 * grid creates it on `CreateInventoryFolder` (Low 273, the
 * trunk builder, already in the vendored trunk; the flat
 * viewer's route is the base's `UdpInventoryDataSource
 * .createFolder`, which generates the folder id client-side
 * and sends exactly this message) — but the folder is born
 * under the open folder with a name the wearer typed, so the
 * view still never creates on a single tap. NEW FOLDER arms
 * the view and opens the VR keyboard for the name; DONE on
 * the keyboard returns to the view with the draft standing,
 * and a tap on NEW FOLDER applies it. A tap on NEW FOLDER
 * with a blank draft re-opens the keyboard instead of
 * sending a packet the grid would reject — a blank name can
 * be fixed in place — and BACK clears the draft (the arm
 * stays latched, so a tap on NEW FOLDER re-opens the
 * keyboard: the re-edit path), while opening a folder
 * clears the draft too, so a name typed for one folder
 * never creates in another. A tap on an item row while the
 * arm is latched disarms it and clears the draft, then the
 * tap proceeds as a wear / delete / move tap — a deliberate
 * action on an item abandons the create, so a standing
 * draft can never fire later by surprise. Closing the view
 * or a fresh login disarms outright.
 *
 * The model only arms and validates. The send lives on the
 * region connect (`RegionConnect.createInventoryFolder`), and
 * the local record gains the folder only when that send
 * returns true — the step-38 delete rule: a failed send
 * creates nothing locally, because the grid would still hold
 * no folder and a row that appears then vanishes reads as
 * broken. A re-fetch of the parent would list it anyway (the
 * trunk's wholesale rule: a re-fetch replaces the folder's
 * contents), so the local folder is only the immediate echo
 * of a send. Arming NEW FOLDER disarms the delete, move,
 * copy (M6 step 44) and give (M6 step 45) and rename arms
 * (and arming any of them disarms the create arm) — the
 * activity enforces it — so the six arms are one radio,
 * and a row tap is never both a create and a delete, a
 * move, a copy, a give or a rename.
 *
 * Honesty rules, all harness-checked:
 * - The arm is the only state here: the draft lives on the
 *   activity with the keyboard cursor (the rename draft's
 *   pattern), so the keyboard can type it while the arm
 *   says the view is creating.
 * - A blank draft cannot be sent — it is refused with the
 *   reason on the status line instead of a packet the grid
 *   would reject. A name that duplicates a sibling folder's
 *   is NOT refused: the grid permits same-name folders, and
 *   inventing a refusal would lie about the grid.
 * - The draft never exceeds the viewer's 63-character name
 *   cap: the activity trims it as it is typed, so the name
 *   the wearer sees is the name the grid gets — and the
 *   trunk builder truncates to 63 as well, so a long name
 *   can never overrun the packet either way.
 * - The folder id is generated client-side at apply time
 *   (the base's UDP contract — AIS3 assigns ids server-side
 *   instead, and the shell has no AIS3 client): the same id
 *   rides the packet and the local echo, so the row the
 *   wearer sees is the folder the grid just made.
 * - The new folder is type -1 (no system type) and version
 *   0 (the fetch's own default for an unknown version): a
 *   created folder is an ordinary folder until the grid
 *   says otherwise, and the first fetch of its parent
 *   replaces the record wholesale anyway.
 * - Arming and validating are one immutable value: the loop
 *   thread holds it in one var, so one write swaps the
 *   whole arm — no torn reads.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The viewer-side cap on an inventory folder's name — the create builder takes 63, and the rename takes the same. */
const val NEW_FOLDER_NAME_MAX_LENGTH: Int = 63

/**
 * The new-folder arm: whether NEW FOLDER is latched. An
 * immutable value; [EMPTY] is disarmed, the fresh-login
 * state. The draft itself lives on the activity with the
 * keyboard cursor (the rename draft's pattern), so the
 * keyboard can type it while the arm says the view is
 * creating.
 */
data class InventoryFolderCreate(
    val armed: Boolean = false,
) {
    companion object {
        val EMPTY: InventoryFolderCreate = InventoryFolderCreate()
    }

    /**
     * The NEW FOLDER button: latch the arm, or drop it — a
     * re-arm never carries a stale draft, because the
     * activity clears the draft whenever it disarms.
     */
    fun toggleArmed(): InventoryFolderCreate =
        InventoryFolderCreate(armed = !armed)

    /** Drop the arm outright — closing the view, a fresh login, a row tap. */
    fun disarm(): InventoryFolderCreate = EMPTY
}

/**
 * The refusal for a new-folder draft that cannot be sent, or
 * null when it can: a blank name is refused — the grid would
 * reject it — and anything else goes. A duplicate sibling
 * name is not a refusal: the grid permits same-name folders.
 */
fun validateNewFolderName(name: String): String? = when {
    name.isBlank() -> "NAME CANNOT BE BLANK"
    else -> null
}
