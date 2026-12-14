# M6 parity, step 352 — the always-run toggle

Step 352 landed Dec 14, 2026 (remote 5abc01005eac33d4e60e2822c0911267bc894afd).

## Why this step

Survey: the vendored trunk builder `Messages.setAlwaysRun`
(SetAlwaysRun, Low 88, `Msg.SetAlwaysRun` in Wire.kt) existed
with no caller anywhere in this shell — grep found only its
definition. Running was thumbstick-only: past
`LOCOMOTION_RUN_THRESHOLD` (0.85 deflection) `Locomotion.step`
adds the FAST_AT / FAST_LEFT control flags to the AgentUpdate,
and below that the avatar walks. The stock viewers' always-run
toggle — walk input runs, at any deflection — is grid-side
agent state set by SetAlwaysRun, and it had no surface here at
all. Step 351's Next named it; the survey proved it genuine.

## What landed

- Pure model `VrAlwaysRun` (xr/VrAlwaysRun.kt): the login's
  choice, off by default, `buttonLabel` naming the state the
  grid was last successfully told ("ALWAYS RUN: ON/OFF"),
  `next` the opposite to send, `afterSuccessfulSend` the only
  transition, status lines naming the new state whole.
- The sit view gains an ALWAYS RUN row under SIT ON OBJECT
  (y 288..340 at the default panel; the touch hint moves to
  y 356, BACK and status unmoved) — the panel's other
  locomotion-adjacent actions live there, so no new panel.
  `SitPanelHit.AlwaysRun`, layout single-source for pixels +
  hit test as ever; `SitPanelState.alwaysRun` rides the state
  so the pixel cache invalidates on a flip.
- `RegionConnect.setAlwaysRun(Boolean)` sends the vendored
  builder reliable, at once, and returns false — sending
  nothing — when not CONNECTED or with no circuit. The
  activity records the new state only after a true (the sit
  toggle's send-first discipline), so a failed send never
  reads as running; the status line names the result.
- Local locomotion is untouched: full deflection still sets
  FAST_AT/FAST_LEFT, half deflection still sends no FAST
  flag. Always-run is the grid's interpretation of walk
  input, not a local flag change.

## Persistence: session-only, deliberately

The capture toggles and audio settings persist per device —
they are local preferences. Always-run is grid-side agent
state with no readback message: this shell cannot ask the
grid what the flag currently is. Persisting the choice and
silently re-sending it on every fresh login could override a
setting made in another viewer, so the toggle starts OFF
each login (the sit pose's rule; both reset blocks clear it)
and only a tap in this session turns it on. The label always
names the last value successfully sent this login, never a
guess about the grid.

No trunk change, so no SEAM entry is owed. Harness section
406, 10 checks, 4797 total. UNVERIFIED-ON-DEVICE until a real
Quest runs at half stick.
