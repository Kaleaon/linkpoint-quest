package app.linkpoint.quest.session

import app.linkpoint.core.net.Http
import java.io.IOException
import java.util.UUID

/**
 * M6 parity, step 177 — read an LSL script from the
 * inventory view (docs/M6-SCRIPT.md).
 *
 * Pure Kotlin, no Android imports: the fetch behind the
 * script reader — one GET over the region's `ViewerAsset`
 * capability, the flat viewer's `ViewerSession
 * .fetchAssetText` wire for `assetType == 10`, never
 * re-derived. The script's source comes back as raw UTF-8
 * — an LSL script carries no Linden framing to parse, so
 * there is no parser beside this fetch, unlike the
 * notecard (step 176).
 *
 * The caller ([RegionConnect.fetchScriptText]) owns the
 * connected / HTTP-client / capability checks; this object
 * owns only the request shape, so the harness can pin it
 * against a fake [Http] without a live region.
 *
 * The trunk's `fetchAssetText` also keeps a disk cache;
 * the shell takes none — the script is re-fetched on
 * reopen, the notecard's rule — so a script edited on the
 * desktop reads fresh in VR.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
object ScriptFetch {
    /**
     * The GET's timeout — the flat viewer's 20 s, the
     * `fetchAssetText` budget (the notecard's own wire
     * rides 25 s; the script branch rides 20 s). A script
     * is a small asset; a region that cannot answer in
     * 20 s has not got the asset to give.
     */
    const val SCRIPT_FETCH_TIMEOUT_MS: Int = 20_000

    /**
     * The GET's Accept header — the flat viewer's
     * `application/octet-stream`: the asset arrives as raw
     * bytes, and the reader takes them as UTF-8 text.
     */
    const val SCRIPT_FETCH_ACCEPT: String = "application/octet-stream"

    /**
     * The fetch URL for [assetId] on [viewerAssetUrl]: the
     * flat viewer's `?lsltext_id=<assetId>` — `&` when the
     * capability URL already carries a query string, `?`
     * when it does not. The parameter is the script's own:
     * `notecard_id` reads a notecard, `lsltext_id` reads a
     * script, and `asset_id` is the trunk's fallback for
     * every other text asset.
     */
    fun fetchUrl(viewerAssetUrl: String, assetId: UUID): String {
        val sep = if ('?' in viewerAssetUrl) '&' else '?'
        return "$viewerAssetUrl${sep}lsltext_id=$assetId"
    }

    /**
     * Fetches one script's source text over [viewerAssetUrl]
     * and returns it — the flat viewer's shape, field for
     * field. Throws [IOException] when the service answers
     * non-2xx, carrying the flat viewer's wording with the
     * status in it, so the caller can name the miss on the
     * status line.
     */
    @Throws(IOException::class)
    suspend fun fetch(http: Http, viewerAssetUrl: String, assetId: UUID): String {
        val response = http.get(
            fetchUrl(viewerAssetUrl, assetId),
            mapOf("Accept" to SCRIPT_FETCH_ACCEPT),
            SCRIPT_FETCH_TIMEOUT_MS,
        )
        if (!response.ok) {
            throw IOException("Asset download failed (HTTP ${response.status})")
        }
        return String(response.body, Charsets.UTF_8)
    }
}
