package app.linkpoint.quest.session

import app.linkpoint.core.llsd.Llsd
import app.linkpoint.core.llsd.asLlsdList
import app.linkpoint.core.llsd.asLlsdMap
import app.linkpoint.core.net.Http
import kotlinx.coroutines.CancellationException
import java.util.UUID

/**
 * M5 social, part 2 — the GetDisplayNames lookup (docs/M5-SOCIAL.md).
 *
 * The simulator's ObjectUpdate carries NO display name, so a
 * nameplate reads "Resident" until this fetch resolves the
 * resident's agent UUID over the region's GetDisplayNames
 * capability (the caps map the region connect stores once per
 * connect). The wire format is the viewer name-cache
 * capability's: POST an LLSD map `{"ids": [<uuid>, ...]}` and
 * the reply is an LLSD map `{"agents": [{"id": <uuid>,
 * "display_name": "...", "username": "...",
 * "legacy_first_name": "...", "legacy_last_name": "...",
 * "is_display_name_default": <bool>}, ...], "bad_ids": [...]}`.
 * Only `id` + `display_name` are read — the rest is ignored, so
 * a reply that carries extra keys, or drops `bad_ids`, still
 * parses. A name is never invented: an id the reply does not
 * answer, or answers with a blank display name, stays
 * unresolved and its plate keeps reading "Resident".
 *
 * [DisplayNameCache] is the per-region cache the activity's
 * presence listener drives: on a presence change it asks for
 * the unresolved ids, and the scene's next frame plates the
 * names that came back. A failed id is remembered as asked
 * (never retried in a loop — the LSL docs warn a name may
 * never come back while the avatar is in the region) until
 * [DisplayNameCache.clear] on disconnect. The cache is
 * per-region: a disconnect clears it with the caps map, so the
 * next region never plates the old region's names.
 *
 * Until a real Quest runs it, everything is
 * UNVERIFIED-ON-DEVICE: no live region connect has exercised
 * this path yet, and the first real region has to show real
 * names above real residents.
 */
object DisplayNames {
    /**
     * The request body for [ids]: an LLSD map with the ids as
     * `<uuid>` elements (the viewer name-cache sends ids as
     * LLSD uuids, not strings).
     */
    fun requestBody(ids: Collection<UUID>): String =
        Llsd.toXml(mapOf("ids" to ids.toList()))

    /**
     * Names from a parsed GetDisplayNames reply: the `agents`
     * array's `id` + `display_name` pairs, skipping entries
     * with no id, an unparseable id, or a blank display name.
     * Never throws: a malformed reply (a non-map root, no
     * `agents` array, a non-map entry) yields fewer names,
     * never a crash — an unanswered id simply stays
     * unresolved.
     */
    fun parseReply(parsed: Any?): Map<UUID, String> {
        val root = parsed.asLlsdMap() ?: return emptyMap()
        val agents = root["agents"].asLlsdList() ?: return emptyMap()
        val out = LinkedHashMap<UUID, String>()
        for (entry in agents) {
            val agent = entry.asLlsdMap() ?: continue
            val id = when (val raw = agent["id"]) {
                is UUID -> raw
                is String -> try {
                    UUID.fromString(raw)
                } catch (_: IllegalArgumentException) {
                    continue
                }
                else -> continue
            }
            val name = agent["display_name"] as? String ?: continue
            if (name.isBlank()) continue
            out[id] = name
        }
        return out
    }

    /**
     * Fetch display names for [ids] over the region's
     * GetDisplayNames capability URL, or an empty map when the
     * URL is blank, the request fails, the region answers
     * non-2xx, or the reply does not parse. Never throws
     * except on cancellation — a failed lookup is an empty
     * map, and the plates stay "Resident".
     */
    suspend fun fetch(http: Http, url: String, ids: Set<UUID>): Map<UUID, String> {
        if (url.isBlank() || ids.isEmpty()) return emptyMap()
        return try {
            val r = http.post(
                url,
                requestBody(ids).toByteArray(Charsets.UTF_8),
                "application/llsd+xml",
                mapOf("Accept" to "application/llsd+xml"),
                30_000,
            )
            if (!r.ok) return emptyMap()
            parseReply(Llsd.parseXml(r.body))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyMap()
        }
    }
}

/**
 * The per-region display-name cache: resolved names + the ids
 * already asked for (resolved or not). [lookup] only ever
 * POSTs for ids it has neither resolved nor asked about, so a
 * presence change that re-reports the same residents costs no
 * second request; [clear] on disconnect resets both sets for
 * the next region. [names] is read by the render thread (the
 * scene's names provider) and written by the activity's IO
 * scope, so it is volatile — a lookup's merge replaces the
 * whole map, never mutates it in place.
 */
class DisplayNameCache {
    /** Resolved names, by agent id. */
    @Volatile
    var names: Map<UUID, String> = emptyMap()
        private set

    /** Ids already asked for (resolved or failed) — never re-requested until [clear]. */
    var requested: Set<UUID> = emptySet()
        private set

    /** POSTs actually made (harness visibility: one presence change costs at most one). */
    var lookups: Int = 0
        private set

    /**
     * Resolve [ids], POSTing only for the ones neither
     * resolved nor already asked about. A null client or a
     * null/blank capability URL is a no-op that returns the
     * names already held. Returns the names after the merge.
     */
    suspend fun lookup(http: Http?, url: String?, ids: Set<UUID>): Map<UUID, String> {
        val missing = ids - names.keys - requested
        if (missing.isEmpty() || http == null || url.isNullOrBlank()) return names
        lookups++
        requested = requested + missing
        val resolved = DisplayNames.fetch(http, url, missing)
        // Only merge names for ids this lookup asked about — a
        // reply answering ids we never sent is ignored, never
        // cached as if we had asked.
        val wanted = resolved.filterKeys { it in missing }
        if (wanted.isNotEmpty()) names = names + wanted
        return names
    }

    /** Forget everything: the next region starts with no names and no asked ids. */
    fun clear() {
        names = emptyMap()
        requested = emptySet()
        lookups = 0
    }
}
