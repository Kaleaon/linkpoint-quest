package app.linkpoint.quest.session

import app.linkpoint.core.env.RegionEnvironment
import app.linkpoint.core.llsd.Llsd
import app.linkpoint.core.llsd.asLlsdMap
import app.linkpoint.core.net.Caps
import app.linkpoint.core.net.Http
import app.linkpoint.quest.render.WorldEnvironment
import app.linkpoint.quest.xr.canonicalCapabilities
import kotlinx.coroutines.CancellationException

/**
 * The caps environment fetch (M2 step): the login reply's seed
 * capability → the region's capability map → the ExtEnvironment
 * sample → [WorldEnvironment] into
 * [ViewerSession.applyEnvironment].
 *
 * The discipline is the trunk's `startCaps`
 * (`Linkpoint-Android`, `core/.../ViewerSession.kt`, head
 * `6d1e7a7f` — read-only reference, not vendored; see
 * docs/SEAM.md): `Caps.fetch` posts the wanted-capability list
 * as LLSD to the seed URL, then the `ExtEnvironment` URL is
 * fetched with `?parcelid=-1` and `Accept:
 * application/llsd+xml` (30 s), and the reply parses through
 * `RegionEnvironment.fromLlsd` (null when it carries no day
 * cycle) and samples at [nowSeconds]. The water height is the
 * region's from the RegionHandshake — the trunk's
 * `syncEnvironment` takes it from `session.region`, never the
 * sample — so the caller passes it in.
 *
 * A failed fetch is silent: it returns null and the session
 * keeps drawing the sky — the trunk's "keep the estimated sky"
 * (its env fetch swallows the failure the same way). A null
 * result therefore never means "the region has no sky", only
 * "no sample yet". Cancellation is never swallowed: a
 * disconnect cancels the in-flight fetch instead of letting it
 * apply a stale environment after the region is gone.
 *
 * Re-sampling the day cycle as time passes is M6 step 399
 * (docs/M6-ENVIRONMENT-RESAMPLE.md): [fetchResampler] keeps
 * the cycle behind an [EnvironmentResampler] the session
 * re-samples at the trunk's 1 Hz. Until a real Quest runs
 * it, everything is UNVERIFIED-ON-DEVICE.
 */
object EnvironmentFetch {
    /**
     * Fetch the region's environment sample, or null when the
     * seed is blank, the caps map has no ExtEnvironment, the
     * environment fetch fails, or the reply carries no day
     * cycle. Never throws except on cancellation.
     */
    suspend fun fetch(
        http: Http,
        seedCapability: String,
        nowSeconds: Double,
        waterHeight: Float,
    ): WorldEnvironment? {
        if (seedCapability.isBlank()) return null
        return try {
            fetch(http, canonicalCapabilities(Caps.fetch(http, seedCapability)), nowSeconds, waterHeight)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Fetch the environment sample from an already-fetched caps
     * map (the region connect's stored map — one seed POST per
     * connect serves both the caps store and this fetch). Null
     * when the map has no ExtEnvironment, the fetch fails, or the
     * reply carries no day cycle. Never throws except on
     * cancellation.
     */
    suspend fun fetch(
        http: Http,
        caps: Map<String, String>,
        nowSeconds: Double,
        waterHeight: Float,
    ): WorldEnvironment? =
        fetchCycle(http, caps)?.let { env ->
            WorldEnvironment.fromSample(env.sample(nowSeconds), waterHeight)
        }

    /**
     * Fetch the environment as a retained day cycle (M6 step
     * 399): the same fetch as [fetch], but the cycle is kept
     * behind an [EnvironmentResampler] stamped at
     * [nowSeconds]/[nowNanos], so the session can re-sample
     * it at 1 Hz as the day turns instead of freezing the
     * sky at connect time. Null exactly when [fetch] is.
     */
    suspend fun fetchResampler(
        http: Http,
        caps: Map<String, String>,
        nowSeconds: Double,
        nowNanos: Long,
        waterHeight: Float,
    ): EnvironmentResampler? =
        fetchCycle(http, caps)?.let { env ->
            EnvironmentResampler(env, waterHeight, nowSeconds, nowNanos)
        }

    /** The ExtEnvironment fetch itself: the parsed day cycle, or null. */
    private suspend fun fetchCycle(
        http: Http,
        caps: Map<String, String>,
    ): RegionEnvironment? {
        return try {
            val url = caps["ExtEnvironment"] ?: return null
            val r = http.get(
                "$url?parcelid=-1",
                mapOf("Accept" to "application/llsd+xml"),
                30_000,
            )
            if (!r.ok) return null
            RegionEnvironment.fromLlsd(
                Llsd.parseXml(r.body).asLlsdMap(),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
}
