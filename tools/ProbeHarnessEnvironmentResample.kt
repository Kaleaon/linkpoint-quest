package app.linkpoint.quest.tools

import app.linkpoint.core.env.RegionEnvironment
import app.linkpoint.core.llsd.Llsd
import app.linkpoint.core.llsd.asLlsdMap
import app.linkpoint.core.net.Http
import app.linkpoint.core.net.HttpResponse
import app.linkpoint.quest.render.WorldEnvironment
import app.linkpoint.quest.session.ENVIRONMENT_RESAMPLE_INTERVAL_NS
import app.linkpoint.quest.session.EnvironmentFetch
import app.linkpoint.quest.session.EnvironmentResampler
import app.linkpoint.quest.session.ViewerSession
import kotlinx.coroutines.runBlocking
import kotlin.math.abs

/**
 * ProbeHarness section 453 (M6 step 399) lives in
 * its own file, like sections 332-452.
 * UNVERIFIED-ON-DEVICE.
 *
 * The environment resample: the fetch keeps the
 * day cycle, the session re-samples it at the
 * trunk's 1 Hz throttle so the sun moves between
 * fetches. Docs: docs/M6-ENVIRONMENT-RESAMPLE.md.
 */
internal fun environmentResampleChecks() {
    // Two sky keyframes: sun on the eastern horizon
    // at 0.0, overhead at 0.25 of a 14400 s day —
    // the section-20 fixture shape, rebuilt here.
    fun twoKeyCycle(): RegionEnvironment {
        val xml = Llsd.toXml(
            mapOf(
                "environment" to mapOf(
                    "day_cycle" to mapOf(
                        "tracks" to listOf(
                            listOf(
                                mapOf(
                                    "keyKeyframe" to 0.0,
                                    "keyName" to "water",
                                ),
                            ),
                            listOf(
                                mapOf(
                                    "keyKeyframe" to 0.0,
                                    "keyName" to "east",
                                ),
                                mapOf(
                                    "keyKeyframe" to 0.25,
                                    "keyName" to "noon",
                                ),
                            ),
                            emptyList<Map<String, Any?>>(),
                            emptyList<Map<String, Any?>>(),
                            emptyList<Map<String, Any?>>(),
                        ),
                        "frames" to mapOf(
                            "water" to mapOf(
                                "type" to "water",
                                "water_fog_color" to
                                    listOf(0.0156, 0.149, 0.2509),
                            ),
                            "east" to mapOf(
                                "type" to "sky",
                                "sunlight_color" to
                                    listOf(0.7342, 0.7815, 0.8999),
                                "ambient" to listOf(0.25, 0.25, 0.25),
                                "sun_rotation" to
                                    listOf(0.0, 0.0, 0.0, 1.0),
                                "moon_rotation" to
                                    listOf(0.0, 0.7071, 0.0, 0.7071),
                            ),
                            "noon" to mapOf(
                                "type" to "sky",
                                "sunlight_color" to
                                    listOf(0.7342, 0.7815, 0.8999),
                                "ambient" to listOf(0.25, 0.25, 0.25),
                                "sun_rotation" to
                                    listOf(0.0, -0.7071, 0.0, 0.7071),
                                "moon_rotation" to
                                    listOf(0.0, 0.7071, 0.0, 0.7071),
                            ),
                        ),
                    ),
                    "day_length" to 14400.0,
                    "day_offset" to 0.0,
                ),
            ),
        )
        return RegionEnvironment.fromLlsd(
            Llsd.parseXml(xml).asLlsdMap(),
        )!!
    }
    fun approx(a: FloatArray, b: FloatArray) =
        a.indices.all { abs(a[it] - b[it]) < 0.01f }
    val t0 = 5_000_000_000L

    // --- 453. M6, environment resample, step 399
    // (docs/M6-ENVIRONMENT-RESAMPLE.md).
    check("resample throttle is the trunk 1 Hz") {
        ENVIRONMENT_RESAMPLE_INTERVAL_NS == 1_000_000_000L
    }
    check("resampler stands on its first sample") {
        val r = EnvironmentResampler(twoKeyCycle(), 20f, 0.0, t0)
        r.resamples == 0 &&
            approx(r.current.lightDir, floatArrayOf(1f, 0f, 0f)) &&
            r.current.waterHeight == 20f &&
            r.current.water != null && r.current.skyDome != null
    }
    check("no resample inside the throttle interval") {
        val r = EnvironmentResampler(twoKeyCycle(), 20f, 0.0, t0)
        val before = r.current
        val inside = r.current(1800.0, t0 + 999_999_999L)
        inside === before && r.resamples == 0
    }
    check("resample at the interval moves the sun") {
        val r = EnvironmentResampler(twoKeyCycle(), 20f, 0.0, t0)
        val moved = r.current(1800.0, t0 + 1_000_000_000L)
        r.resamples == 1 &&
            approx(moved.lightDir, floatArrayOf(0.7071f, 0f, 0.7071f)) &&
            moved.waterHeight == 20f
    }
    check("throttle restamps from the resample") {
        val r = EnvironmentResampler(twoKeyCycle(), 20f, 0.0, t0)
        r.current(1800.0, t0 + 1_000_000_000L)
        val held = r.current(3600.0, t0 + 1_999_999_999L)
        val again = r.current(3600.0, t0 + 2_000_000_000L)
        r.resamples == 2 && held !== again &&
            approx(again.lightDir, floatArrayOf(0f, 0f, 1f))
    }
    check("non-finite clock never resamples") {
        val r = EnvironmentResampler(twoKeyCycle(), 20f, 0.0, t0)
        val before = r.current
        r.current(Double.NaN, t0 + 10_000_000_000L) === before &&
            r.current(
                Double.POSITIVE_INFINITY, t0 + 20_000_000_000L,
            ) === before && r.resamples == 0
    }
    check("backwards monotonic clock holds the sample") {
        val r = EnvironmentResampler(twoKeyCycle(), 20f, 0.0, t0)
        val before = r.current
        r.current(1800.0, t0 - 5_000_000_000L) === before &&
            r.resamples == 0
    }
    check("fetchResampler keeps the cycle whole") {
        val xml = Llsd.toXml(
            mapOf(
                "environment" to mapOf(
                    "day_cycle" to mapOf(
                        "tracks" to listOf(
                            listOf(
                                mapOf(
                                    "keyKeyframe" to 0.0,
                                    "keyName" to "water",
                                ),
                            ),
                            listOf(
                                mapOf(
                                    "keyKeyframe" to 0.0,
                                    "keyName" to "east",
                                ),
                                mapOf(
                                    "keyKeyframe" to 0.25,
                                    "keyName" to "noon",
                                ),
                            ),
                            emptyList<Map<String, Any?>>(),
                            emptyList<Map<String, Any?>>(),
                            emptyList<Map<String, Any?>>(),
                        ),
                        "frames" to mapOf(
                            "water" to mapOf("type" to "water"),
                            "east" to mapOf(
                                "type" to "sky",
                                "sun_rotation" to
                                    listOf(0.0, 0.0, 0.0, 1.0),
                            ),
                            "noon" to mapOf(
                                "type" to "sky",
                                "sun_rotation" to
                                    listOf(0.0, -0.7071, 0.0, 0.7071),
                            ),
                        ),
                    ),
                    "day_length" to 14400.0,
                    "day_offset" to 0.0,
                ),
            ),
        )
        val http = object : Http {
            override suspend fun get(
                url: String,
                headers: Map<String, String>,
                timeoutMs: Int,
            ) = HttpResponse(200, xml.toByteArray(Charsets.UTF_8))

            override suspend fun post(
                url: String,
                body: ByteArray,
                contentType: String,
                headers: Map<String, String>,
                timeoutMs: Int,
            ) = HttpResponse(405, ByteArray(0))
        }
        val r = runBlocking {
            EnvironmentFetch.fetchResampler(
                http,
                mapOf("ExtEnvironment" to "http://127.0.0.1:9000/env"),
                0.0, t0, 20f,
            )
        }
        val missing = runBlocking {
            EnvironmentFetch.fetchResampler(
                http, emptyMap(), 0.0, t0, 20f,
            )
        }
        r != null && missing == null &&
            approx(r.current.lightDir, floatArrayOf(1f, 0f, 0f)) &&
            approx(
                r.current(1800.0, t0 + 1_000_000_000L).lightDir,
                floatArrayOf(0.7071f, 0f, 0.7071f),
            )
    }
    check("session snapshot resamples at 1 Hz") {
        val s = ViewerSession("Test Resident", "11111111-1111-1111-1111-111111111111")
        var seconds = 0.0
        var nanos = t0
        s.environmentClockSeconds = { seconds }
        s.environmentClockNanos = { nanos }
        s.applyEnvironment(
            EnvironmentResampler(twoKeyCycle(), 20f, 0.0, t0),
        )
        val first = s.snapshot()!!.environment!!
        seconds = 1800.0
        nanos = t0 + 500_000_000L
        val held = s.snapshot()!!.environment!!
        nanos = t0 + 1_000_000_000L
        val moved = s.snapshot()!!.environment!!
        held === first && moved !== first &&
            approx(moved.lightDir, floatArrayOf(0.7071f, 0f, 0.7071f)) &&
            s.environment === moved
    }
    check("hand-built environment clears the resampler") {
        val s = ViewerSession("Test Resident", "11111111-1111-1111-1111-111111111111")
        s.applyEnvironment(
            EnvironmentResampler(twoKeyCycle(), 20f, 0.0, t0),
        )
        val hand = WorldEnvironment.fromSample(
            RegionEnvironment.FALLBACK.sample(0.0), 20f,
        )
        s.applyEnvironment(hand)
        s.environmentResampler == null && s.environment === hand &&
            s.snapshot()!!.environment === hand
    }
    check("resampler stands across clearWorld") {
        val s = ViewerSession("Test Resident", "11111111-1111-1111-1111-111111111111")
        val r = EnvironmentResampler(twoKeyCycle(), 20f, 0.0, t0)
        s.applyEnvironment(r)
        s.clearWorld()
        s.environmentResampler === r && s.environment === r.current
    }
    check("disconnect drops environment and resampler") {
        val s = ViewerSession("Test Resident", "11111111-1111-1111-1111-111111111111")
        s.applyEnvironment(
            EnvironmentResampler(twoKeyCycle(), 20f, 0.0, t0),
        )
        s.disconnect()
        s.environment == null && s.environmentResampler == null &&
            s.snapshot() == null
    }
}
