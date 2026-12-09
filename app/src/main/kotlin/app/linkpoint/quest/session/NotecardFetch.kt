package app.linkpoint.quest.session

import app.linkpoint.core.inventory.NotecardParser
import app.linkpoint.core.net.Http
import java.io.IOException
import java.util.UUID

/**
 * M6 parity, step 176 — read a notecard from the inventory
 * view (docs/M6-NOTECARD.md).
 *
 * Pure Kotlin, no Android imports: the fetch behind the
 * notecard reader — one GET over the region's `ViewerAsset`
 * capability, the flat viewer's `ViewerSession
 * .fetchNotecardText` wire, never re-derived. The body text
 * comes out through the vendored trunk's [NotecardParser]
 * (the `Linden text version 2` container framing, or plain
 * UTF-8 when the asset carries no header — an OpenSim
 * notecard).
 *
 * The caller ([RegionConnect.fetchNotecardText]) owns the
 * connected / HTTP-client / capability checks; this object
 * owns only the request shape, so the harness can pin it
 * against a fake [Http] without a live region.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
object NotecardFetch {
    /**
     * The GET's timeout — the flat viewer's 25 s, the same
     * budget the inventory fetch's caps POSTs ride. A
     * notecard is a small asset; a region that cannot answer
     * in 25 s has not got the asset to give.
     */
    const val NOTECARD_FETCH_TIMEOUT_MS: Int = 25_000

    /**
     * The GET's Accept header — the flat viewer's
     * `application/octet-stream`: the asset arrives as raw
     * bytes, and the parser reads the framing off them.
     */
    const val NOTECARD_FETCH_ACCEPT: String = "application/octet-stream"

    /**
     * The fetch URL for [assetId] on [viewerAssetUrl]: the
     * flat viewer's `?notecard_id=<assetId>` — `&` when the
     * capability URL already carries a query string, `?`
     * when it does not.
     */
    fun fetchUrl(viewerAssetUrl: String, assetId: UUID): String {
        val sep = if ('?' in viewerAssetUrl) '&' else '?'
        return "$viewerAssetUrl${sep}notecard_id=$assetId"
    }

    /**
     * Fetches one notecard's body text over [viewerAssetUrl]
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
            mapOf("Accept" to NOTECARD_FETCH_ACCEPT),
            NOTECARD_FETCH_TIMEOUT_MS,
        )
        if (!response.ok) {
            throw IOException("Could not download notecard (HTTP ${response.status}).")
        }
        return NotecardParser.extractBodyText(response.body)
    }
}
