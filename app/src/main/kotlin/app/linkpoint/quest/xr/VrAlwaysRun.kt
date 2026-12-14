package app.linkpoint.quest.xr

/**
 * M6 parity, step 352 — the always-run toggle
 * (docs/M6-ALWAYS-RUN.md).
 *
 * Pure Kotlin, no Android imports: the wearer's always-run
 * choice as a small state the sit view's ALWAYS RUN button
 * reads and the activity flips only after the grid send
 * succeeds. The wire half is the vendored trunk builder
 * `Messages.setAlwaysRun` (SetAlwaysRun, Low 88) — present
 * since the seed, never sent by this shell until this step.
 * Until now the only way to run was full thumbstick
 * deflection past [LOCOMOTION_RUN_THRESHOLD], which sets
 * the FAST_AT / FAST_LEFT control flags per update; the
 * grid-side always-run flag is the stock viewers' toggle
 * (walk becomes run at any deflection) and had no surface
 * here at all.
 *
 * Session-only, deliberately: unlike the capture toggles
 * and the audio settings (local device preferences,
 * persisted per device), always-run is grid-side agent
 * state with no readback message — this shell cannot ask
 * the grid what the flag currently is. Persisting the
 * choice and silently re-sending it on every fresh login
 * could override a setting the wearer made in another
 * viewer, so the toggle starts OFF each login (the sit
 * pose's rule) and only a tap in this session turns it
 * on. The button label names the state the grid was last
 * successfully told in this session, never a guess.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The always-run choice for this login: off until a tap's send succeeds. */
data class VrAlwaysRun(val enabled: Boolean = false) {
    /** The button label: the state last successfully sent, named whole. */
    val buttonLabel: String get() = if (enabled) "ALWAYS RUN: ON" else "ALWAYS RUN: OFF"

    /** The status line after a successful send of [next]. */
    fun statusLineFor(next: Boolean): String =
        if (next) "ALWAYS RUN ON - WALKING RUNS" else "ALWAYS RUN OFF - WALKING WALKS"

    /** The state to send on the next tap: always the opposite of the standing one. */
    val next: Boolean get() = !enabled

    /** The state after [sent] went out successfully — the only way it changes. */
    fun afterSuccessfulSend(sent: Boolean): VrAlwaysRun = VrAlwaysRun(sent)

    companion object {
        /** A fresh login's toggle: off, whatever the last login chose. */
        val EMPTY: VrAlwaysRun = VrAlwaysRun(false)
    }
}
