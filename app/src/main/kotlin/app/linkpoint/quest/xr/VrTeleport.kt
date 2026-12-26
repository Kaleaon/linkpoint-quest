package app.linkpoint.quest.xr

import app.linkpoint.core.net.MapBlockInfo

/**
 * Teleport (M6 step 19 — docs/M6-TELEPORT.md): the teleport form
 * the wearer fills in on the quad panel (a region name + X / Y /
 * Z in the region), the region-name lookup, and the region
 * handle the request rides.
 *
 * What this is: the pure model — the form's four texts + cursors,
 * the parse into a destination (region name + coordinates), and
 * the map-block → region-handle rule. The region name is matched
 * case-insensitively against the simulator's MapBlockReply (the
 * flat viewer's rule — linkpoint-base `ViewerSession.teleport`
 * matches the same way, first match wins), and the handle is the
 * base's exact formula: `((block.x * 256L) shl 32) or
 * (block.y * 256L)` — the map block's X/Y are region-grid units,
 * each 256 m, and the handle packs the region's global metre
 * coordinates.
 *
 * What this is NOT: the arrival. A teleport inside the current
 * region lands with TeleportLocal, which the connect reports; a
 * teleport to another region lands with TeleportFinish, which
 * arrives over the event queue — and this shell has no event
 * queue yet (docs/M2-ENVIRONMENT.md names it as its own step).
 * Until that step lands, a cross-region teleport's request goes
 * out and its progress reports, but the wearer is NOT reconnected
 * to the new region: the view says so, and the wearer logs in
 * again after the move. The form never claims an arrival it
 * cannot complete.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The X / Y the base teleports to when the wearer names no spot (linkpoint-base `ViewerSession.teleport` defaults). */
const val TELEPORT_DEFAULT_X: Float = 128f

/** The Y the base teleports to when the wearer names no spot. */
const val TELEPORT_DEFAULT_Y: Float = 128f

/** The Z the base teleports to when the wearer names no spot. */
const val TELEPORT_DEFAULT_Z: Float = 30f

/** A region is 256 m on a side: X and Y run 0..256. */
const val TELEPORT_COORD_MAX_XY: Float = 256f

/** The highest Z a teleport may name (the region's height limit). */
const val TELEPORT_COORD_MAX_Z: Float = 4096f

/** How long the region-name lookup waits for the simulator's MapBlockReply (the base's 15 s). */
const val TELEPORT_MAP_LOOKUP_TIMEOUT_MS: Long = 15_000L

/** One field of the teleport form — the VR keyboard types one field at a time. */
enum class TeleportField {
    REGION,
    X,
    Y,
    Z,
}

/**
 * The teleport form's four texts + their carets (0 is before the
 * first character, the text's length is after the last; out of
 * range clamps in the rasterizer). Loop-thread only, like the
 * chat draft: the keyboard edits it on the loop thread and the
 * pixels provider reads it on the same thread. The coordinates
 * start at the base's defaults (128 / 128 / 30); the region
 * starts blank and the activity prefills it with the current
 * region's name when the view opens, so a same-region teleport
 * needs no typing at all.
 */
data class TeleportForm(
    val region: String = "",
    val regionCursor: Int = 0,
    val x: String = "128",
    val xCursor: Int = 3,
    val y: String = "128",
    val yCursor: Int = 3,
    val z: String = "30",
    val zCursor: Int = 2,
) {
    /** The form with the region prefilled (the cursor at the end, ready to edit). */
    fun withRegion(name: String): TeleportForm =
        copy(region = name, regionCursor = name.length)

    /** The text of one field. */
    fun textOf(field: TeleportField): String = when (field) {
        TeleportField.REGION -> region
        TeleportField.X -> x
        TeleportField.Y -> y
        TeleportField.Z -> z
    }

    /** The caret of one field. */
    fun cursorOf(field: TeleportField): Int = when (field) {
        TeleportField.REGION -> regionCursor
        TeleportField.X -> xCursor
        TeleportField.Y -> yCursor
        TeleportField.Z -> zCursor
    }

    /** The form with one field's text + caret replaced (one keyboard edit). */
    fun withEdit(field: TeleportField, text: String, cursor: Int): TeleportForm = when (field) {
        TeleportField.REGION -> copy(region = text, regionCursor = cursor)
        TeleportField.X -> copy(x = text, xCursor = cursor)
        TeleportField.Y -> copy(y = text, yCursor = cursor)
        TeleportField.Z -> copy(z = text, zCursor = cursor)
    }

    /**
     * The destination this form names, or null when it names none:
     * a blank region, an unparseable coordinate, a non-finite one,
     * or one outside its range (X / Y 0..256, Z 0..4096). A null
     * never means "teleport to the default" — the wearer must fix
     * the form ([refusal] says what is wrong) instead of the shell
     * guessing a spot.
     */
    fun parse(): TeleportDestination? {
        val region = region.trim()
        if (region.isEmpty()) return null
        val x = x.trim().toFloatOrNull()?.takeIf { it.isFinite() && it in 0f..TELEPORT_COORD_MAX_XY } ?: return null
        val y = y.trim().toFloatOrNull()?.takeIf { it.isFinite() && it in 0f..TELEPORT_COORD_MAX_XY } ?: return null
        val z = z.trim().toFloatOrNull()?.takeIf { it.isFinite() && it in 0f..TELEPORT_COORD_MAX_Z } ?: return null
        return TeleportDestination(region, x, y, z)
    }

    /**
     * Why this form does not parse, or null when it does — the first
     * problem in field order (region, then X, Y, Z), so the wearer
     * fixes one thing at a time. The refusal names the field and its
     * range, never the raw text: the region name is the wearer's own
     * typing, and the coordinates are numbers, so neither is a
     * secret — but the message stays short enough for the status
     * line.
     */
    fun refusal(): String? {
        if (region.trim().isEmpty()) return "NAME A REGION"
        val x = x.trim().toFloatOrNull()
        if (x == null || !x.isFinite()) return "X MUST BE A NUMBER"
        if (x !in 0f..TELEPORT_COORD_MAX_XY) return "X MUST BE 0-256"
        val y = y.trim().toFloatOrNull()
        if (y == null || !y.isFinite()) return "Y MUST BE A NUMBER"
        if (y !in 0f..TELEPORT_COORD_MAX_XY) return "Y MUST BE 0-256"
        val z = z.trim().toFloatOrNull()
        if (z == null || !z.isFinite()) return "Z MUST BE A NUMBER"
        if (z !in 0f..TELEPORT_COORD_MAX_Z) return "Z MUST BE 0-4096"
        return null
    }

    // The typed destination never rides
    // a toString (M6 step 526); the
    // carets stay.
    override fun toString(): String =
        "TeleportForm(region=<redacted>, " +
            "regionCursor=$regionCursor, " +
            "x=<redacted>, xCursor=$xCursor, " +
            "y=<redacted>, yCursor=$yCursor, " +
            "z=<redacted>, zCursor=$zCursor)"
}

/** A parsed teleport destination: the region name as typed + the coordinates in it. */
data class TeleportDestination(
    val region: String,
    val x: Float,
    val y: Float,
    val z: Float,
) {
    // The destination never rides a
    // toString (M6 step 526).
    override fun toString(): String =
        "TeleportDestination(" +
            "region=<redacted>, " +
            "x=<redacted>, y=<redacted>, " +
            "z=<redacted>)"
}

/**
 * The region handle for a region name, from the simulator's map
 * blocks (MapBlockReply): the first block whose name matches,
 * case-insensitively (the flat viewer's rule — first match wins,
 * so two regions differing only by case resolve
 * deterministically). Null when no block matches — the name is
 * not a region the grid knows, never a guessed handle. The
 * handle packs the block's region-grid X/Y (each 256 m) the
 * base's way: `((x * 256L) shl 32) or (y * 256L)`.
 */
fun regionHandleFor(blocks: List<MapBlockInfo>, name: String): Long? {
    val block = blocks.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) } ?: return null
    // M6 step 567: a grid coordinate at or
    // past 2^24 packs meters past the
    // handle's 32-bit half (2^24 * 256 is
    // 2^32, aliasing coordinate 0; a large
    // Y ORs into the X half), and a
    // negative coordinate sign-extends
    // across both halves. The wire's u16
    // coordinates never reach this, but
    // the model refuses rather than
    // aliasing another region — the first
    // match still wins, malformed or not.
    if (block.x !in 0 until (1 shl 24) ||
        block.y !in 0 until (1 shl 24)
    ) {
        return null
    }
    return ((block.x * 256L) shl 32) or (block.y * 256L)
}

/**
 * Whether a destination region is another region than the one
 * the wearer is in — the cross-region test the view's status
 * uses (a cross-region teleport needs a fresh login after the
 * move, until the event-queue arrival lands). A blank current
 * region (the connect has not named one yet) reads as NOT
 * cross-region: the shell does not know, so it claims nothing.
 */
fun isCrossRegion(destinationRegion: String, currentRegion: String): Boolean {
    if (currentRegion.isBlank()) return false
    return !destinationRegion.equals(currentRegion.trim(), ignoreCase = true)
}

/**
 * Whether a blocking fetch launched from the
 * activity may still land on the activity as
 * it stands now (M6 step 853 —
 * docs/M6-FETCH-LANDING.md): the notecard /
 * script text GET and the teleport region-
 * handle lookup both wait (HTTP / up to 15 s
 * for MapBlockReply) while the wearer can
 * reopen the same reader, send a newer
 * teleport, or log in fresh — which replaces
 * the region connect wholesale. Judged on
 * item id alone, a reopened reader's older
 * fetch could land after the newer one and
 * write its failure over the loaded text;
 * judged on nothing, a stale lookup sent its
 * teleport through whatever connect stood at
 * landing, teleporting a fresh login to the
 * old login's destination. The landing
 * stands only while its captured generation
 * is still current AND its region connect is
 * still the activity's; a stale landing
 * drops whole. A same-instance re-enter
 * keeps the connect and generation, so a
 * reader fetch (asset-global text) and a
 * lookup the wearer still wants stand.
 */
fun activityFetchLandingStands(
    capturedGeneration: Int,
    currentGeneration: Int,
    connectIsCurrent: Boolean,
): Boolean =
    capturedGeneration == currentGeneration &&
        connectIsCurrent
