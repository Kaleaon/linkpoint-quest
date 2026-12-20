package app.linkpoint.quest.tools

import app.linkpoint.core.net.Incoming
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.VrViewerTime
import java.io.File

/**
 * ProbeHarness section 629 (M6 step 575)
 * lives in its own file, like sections
 * 332-628. UNVERIFIED-ON-DEVICE.
 *
 * Survey: shell Int/Long multiplication,
 * shift, division and timestamp
 * arithmetic over wire/stored input.
 * Unsafe: the simulator viewer's
 * space-time dead reckoning —
 * usecSinceStart is the grid's unbounded
 * wire Long, so a counter near
 * Long.MAX_VALUE wrapped to a huge
 * negative one millisecond after
 * arrival, and the elapsed-millis
 * scaling (x1000) and anchor
 * subtraction wrapped at their
 * extremes. Exact or absent now
 * (null, the session reader's existing
 * absent form). Safe, left: page/drop
 * products (list-clamped), percent
 * (clamped levels / scale capped at
 * 100x), shifts (bit loops bounded,
 * teleport handle range-checked step
 * 565-era, reflections level
 * caller-bounded over a trunk
 * constant), division (constant
 * divisors), retry-after additions
 * (wall clock + constant), civil-date
 * arithmetic (Long, overflow-free),
 * vendored OggInfo duration scaling
 * (trunk-owned). Shell-owned only, no
 * SEAM entry.
 * Docs: docs/M6-VIEWER-TIME-OVERFLOW.md.
 */
internal fun viewerTimeOverflowChecks(
    seed: File,
) {
    // --- 629. M6, viewer time overflow,
    // step 575
    // (docs/M6-VIEWER-TIME-OVERFLOW.md).
    fun at(
        usec: Long,
        receivedAtMs: Long = 50_000L,
    ) = VrViewerTime(
        usecSinceStart = usec,
        secPerDay = 14_400L,
        secPerYear = 5_256_000L,
        sunDirection = floatArrayOf(0f, 0f, 0f),
        sunPhase = 0f,
        sunAngVelocity = floatArrayOf(0f, 0f, 0f),
        receivedAtMs = receivedAtMs,
    )
    check("viewer time ordinary dead reckoning exact") {
        at(1_000_000L).spaceTimeUsecAt(50_000L) ==
            1_000_000L &&
            at(1_000_000L).spaceTimeUsecAt(51_500L) ==
            2_500_000L &&
            at(1_000_000L).spaceTimeUsecAt(49_000L) == 0L
    }
    check("Long.MAX_VALUE counter exact at anchor, absent past") {
        at(Long.MAX_VALUE).spaceTimeUsecAt(50_000L) ==
            Long.MAX_VALUE &&
            at(Long.MAX_VALUE).spaceTimeUsecAt(50_001L) ==
            null
    }
    check("counter one millisecond below MAX lands exact") {
        at(Long.MAX_VALUE - 1000L)
            .spaceTimeUsecAt(50_001L) == Long.MAX_VALUE &&
            at(Long.MAX_VALUE - 1000L)
                .spaceTimeUsecAt(50_002L) == null
    }
    check("Long.MIN_VALUE counter exact at anchor, absent before") {
        at(Long.MIN_VALUE).spaceTimeUsecAt(50_000L) ==
            Long.MIN_VALUE &&
            at(Long.MIN_VALUE).spaceTimeUsecAt(49_999L) ==
            null &&
            at(Long.MIN_VALUE + 1000L)
                .spaceTimeUsecAt(49_999L) == Long.MIN_VALUE
    }
    check("elapsed scaling past Long reads absent") {
        val edge = Long.MAX_VALUE / 1000L
        at(0L, 0L).spaceTimeUsecAt(edge) == edge * 1000L &&
            at(0L, 0L).spaceTimeUsecAt(edge + 1L) == null &&
            at(0L, 0L).spaceTimeUsecAt(-edge - 1L) == null
    }
    check("anchor subtraction past Long reads absent") {
        at(0L, Long.MIN_VALUE)
            .spaceTimeUsecAt(Long.MAX_VALUE) == null &&
            at(0L, Long.MAX_VALUE)
                .spaceTimeUsecAt(Long.MIN_VALUE) == null
    }
    check("session reader absent past the counter edge") {
        val session = ViewerSession(
            "First Last",
            "00000000-0000-0000-0000-000000000001",
        )
        session.applyViewerTime(
            Incoming.SimulatorViewerTime(
                usecSinceStart = Long.MAX_VALUE,
                secPerDay = 14_400L,
                secPerYear = 5_256_000L,
                sunDirection = floatArrayOf(0f, 0f, 0f),
                sunPhase = 0f,
                sunAngVelocity = floatArrayOf(0f, 0f, 0f),
            ),
            50_000L,
        )
        session.spaceTimeUsecNow(50_000L) ==
            Long.MAX_VALUE &&
            session.spaceTimeUsecNow(50_001L) == null
    }
    check("viewer time sources exact or absent") {
        fun read(path: String) = File(seed, path).readText()
        val src = read(
            "app/src/main/kotlin/app/linkpoint/quest/" +
                "session/VrViewerTime.kt",
        )
        "Math.multiplyExact" in src &&
            "Math.subtractExact" in src &&
            "Math.addExact" in src &&
            "fun spaceTimeUsecAt(nowMs: Long): Long?" in src
    }
}
