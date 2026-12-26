package app.linkpoint.quest.tools

import app.linkpoint.quest.session.circuitLandingStands
import java.io.File

/**
 * ProbeHarness section 905 (M6 step 851)
 * lives in its own file, like sections
 * 332-904. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 850's candidate — same-instance
 * re-enter landings inside RegionConnect. A
 * crossing / teleport re-enter closes the old
 * circuit and reconnects on the neighbour
 * inside the same RegionConnect instance, so
 * `state == CONNECTED` cannot tell the old
 * region's blocking-HTTP completion from the
 * new region's. Verified in code: the caps /
 * environment fetch judged only the state
 * after each blocking call (cancelling the
 * caps job does not interrupt HTTP, so a slow
 * seed fetch returns to an already-CONNECTED
 * new region and overwrites its capabilities,
 * fetchers, hooks, event queue, and sky with
 * the old region's); the ObjectMedia fetch and
 * media HEAD probe judged only the state too,
 * and their failure branches marked the retry
 * and bumped the counter on the new region's
 * cleared tracker even when disconnected.
 * The media-navigate POST already carried a
 * circuit epoch for exactly this (step 406).
 * Step 851 generalizes it: one circuitEpoch,
 * bumped when a circuit closes, captured at
 * launch and judged through
 * circuitLandingStands at all four landings;
 * a stale completion drops whole. Shell-owned,
 * no SEAM. Docs: docs/M6-CIRCUIT-LANDING.md.
 */
internal fun circuitLandingChecks(seed: File) {
    val connect = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "session/RegionConnect.kt",
    ).readText()

    // --- 905. M6, circuit landing, step 851
    // (docs/M6-CIRCUIT-LANDING.md).
    check("circuit landing: same epoch, connected stands") {
        circuitLandingStands(3, 3, true)
    }
    check("circuit landing: moved epoch drops though connected") {
        !circuitLandingStands(3, 4, true)
    }
    check("circuit landing: same epoch, not connected drops") {
        !circuitLandingStands(3, 3, false)
    }
    check("circuit landing: moved epoch and disconnected drops") {
        !circuitLandingStands(3, 4, false)
    }
    check("circuit landing: epoch zero stands only current") {
        circuitLandingStands(0, 0, true) &&
            !circuitLandingStands(0, 1, true)
    }
    check("circuit landing: epoch moves when circuit closes") {
        val close = connect.indexOf("private fun closeCircuit()")
        val bump = connect.indexOf("circuitEpoch++", close)
        close >= 0 && bump > close
    }
    check("circuit landing: ObjectMedia judged, stale drops whole") {
        val start = connect.indexOf("fun requestObjectMedia(")
        val judge = connect.indexOf(
            "circuitLandingStands(", start,
        )
        val landed = connect.indexOf(
            "objectMediaTracker.markLanded", start,
        )
        val failed = connect.indexOf(
            "objectMediaTracker.markFailed", start,
        )
        start >= 0 && judge in (start + 1) until landed &&
            failed > landed
    }
    check("circuit landing: head probe judged before its marks") {
        val start = connect.indexOf("fun requestMediaHeadProbes(")
        val judge = connect.indexOf(
            "circuitLandingStands(", start,
        )
        val landed = connect.indexOf(
            "mediaHeadProbeTracker.markLanded", start,
        )
        start >= 0 && judge in (start + 1) until landed
    }
    check("circuit landing: caps judged before capabilities stand") {
        val start = connect.indexOf(
            "private suspend fun fetchCapsAndEnvironment()",
        )
        val judge = connect.indexOf(
            "circuitLandingStands(", start,
        )
        val caps = connect.indexOf("capabilities = caps", start)
        start >= 0 && judge in (start + 1) until caps
    }
    check("circuit landing: environment and navigate judged too") {
        val env = connect.indexOf("session.applyEnvironment(env)")
        val envJudge = connect.lastIndexOf(
            "circuitLandingStands(", env,
        )
        val navigate = connect.indexOf("fun requestMediaNavigate(")
        val navJudge = connect.indexOf(
            "epoch != circuitEpoch", navigate,
        )
        env > 0 && envJudge in 1 until env &&
            navigate >= 0 && navJudge > navigate
    }
}
