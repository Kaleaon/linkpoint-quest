package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 150 — derender an object from VR
 * (docs/M6-OBJECT-DERENDER.md).
 *
 * Pure Kotlin, no Android imports: the session-only
 * temporary derender set — the object instances hidden
 * until relog — mirroring linkpoint-base's
 * `DerenderStore` (core/scene/AreaSearch.kt, lines
 * 131–160; design §14 U-51, F289.1 option a,
 * Firestorm-faithful) field for field:
 *
 * - `derender` hides one object instance (by full id)
 *   for the rest of the session; `underender` shows it
 *   again; `isDerendered` answers the draw list.
 * - A re-rezzed copy gets a new object UUID and is NOT
 *   derendered by this set — that is what the permanent
 *   Asset Blacklist is for (a later chunk: the blacklist
 *   is per-account and persisted, this set is per-login
 *   and never written anywhere).
 * - Cleared on login (a fresh session starts with
 *   nothing derendered); survives teleports and region
 *   crossings within the session — the ids are per-region
 *   object instances, so after a crossing they simply
 *   match nothing until an object with that id is seen
 *   again, which a new region never sends.
 * - No wire rides this: hiding is local — the grid keeps
 *   sending the object, the shell stops drawing it. The
 *   inspector still opens for a hidden object (its
 *   properties come from the grid, not the draw list),
 *   and the objects list still rows it, marked
 *   "(HIDDEN)" — the list is the way back, the inspector
 *   is the way to show it again.
 *
 * Enforcement lives in the world sync
 * (`WorldSync.sync`'s `derendered` parameter): a listed
 * id never reaches the draw list, and one drawn already
 * is destroyed on the next sync — so the hide lands
 * within one sync interval (500 ms) of the tap, never
 * at once, and the doc says so.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
data class VrDerender(
    val ids: Set<UUID> = emptySet(),
) {
    companion object {
        val EMPTY = VrDerender()
    }

    /** How many object instances are hidden this session. */
    val count: Int get() = ids.size

    /** True while [id] is hidden this session. */
    fun isDerendered(id: UUID): Boolean = id in ids

    /** Hide [id] for the rest of the session (a no-op when already hidden). */
    fun derender(id: UUID): VrDerender = if (id in ids) this else copy(ids = ids + id)

    /** Show [id] again (a no-op when it was never hidden). */
    fun underender(id: UUID): VrDerender = if (id in ids) copy(ids = ids - id) else this

    /** The hidden ids, for the world sync's filter. */
    fun snapshot(): Set<UUID> = ids

    /** The set emptied (a fresh login starts with nothing derendered). */
    fun clear(): VrDerender = EMPTY
}

/**
 * The status line after hiding [name] — "HIDDEN <name>",
 * or "HIDDEN" when the grid sent no name (the panel never
 * invents one).
 */
fun derenderStatusLine(name: String): String =
    if (name.isBlank()) "HIDDEN" else "HIDDEN $name"

/**
 * The status line after showing [name] again — "SHOWN
 * <name>", or "SHOWN" when the grid sent no name.
 */
fun underenderStatusLine(name: String): String =
    if (name.isBlank()) "SHOWN" else "SHOWN $name"
