# M6, step 92 — re-send the typing start while the episode is live (Dec 7, 2026)

Step 78 sent one start per episode and never refreshed
it: the VR keyboard opening on an IM or group composer
announced our typing once (dialog 41, the literal text
"typing"), and every keyboard close sent the stop — but
the peer's viewer expires a typing presence 15 s after
the start (`TYPING_TIMEOUT_MS`, the receive model's
rule), so a wearer typing for longer than that without
closing the keyboard went quiet on the peer's screen
mid-episode, and only a re-open re-announced them. This
step closes the gap: the frame loop's per-frame tick
re-sends the start while the episode is live, so the
presence stays up as long as the wearer is typing.

## What landed

- The rule (`VrTypingSend.kt`): the episode now carries
  `lastStartSentAtMs` — when its last start went out, 0
  while nothing is started — beside the target and the
  started flag, and `begin` takes the clock (`nowMs`)
  with the target, recording the start's time on a Start
  and on a Restart, and keeping the original start time
  on a same-target re-begin: the re-send is the tick's
  job, never `begin`'s. `resendDue(nowMs)` is the pure
  rule — started, with a start recorded, and the
  interval since it went out elapsed — and
  `withResent(nowMs)` refreshes only the clock after a
  re-send went out, so a failed re-send stays due and
  the next tick retries it. `TYPING_RESEND_INTERVAL_MS`
  is 10 s: inside the peer's 15-second expiry with 5 s
  of margin, so a long episode never goes stale between
  re-sends. The re-send is the same dialog-41 start the
  peer already saw — the same target, the same session
  id, the same "typing" text — so it only refreshes
  their timer, never a new episode.
- The wiring (`QuestVrActivity.kt`): `beginTyping` passes
  the wall clock to `begin`; the new
  `onTypingResendTick` (loop thread) rides the frame
  loop's `onFrameTick` hook beside the step-91 record
  tick — when the episode is due it re-sends the start
  through the same `sendTypingAction` the begin and the
  stop ride, refreshing the clock only when the send
  returns true. A send with nowhere to go returns false
  at once, so the retry costs no packet. Nothing started,
  or nothing due, sends nothing. The fresh-login clear
  already resets the episode to `EMPTY` (clock 0), and
  the keyboard close already ends it — a re-send can
  never outlive the episode it refreshes.

No new wire, no trunk change, no layout change — the
re-send is the dialog-41 start step 78 already sends,
the panel's rows stand exactly where they were, so no
SEAM entry is owed.

## What is NOT here

- A re-send while the keyboard is closed: DONE ends the
  episode even though the draft stands — the wearer
  stopped typing when they dismissed the keyboard — so
  there is nothing live to refresh, unchanged from step
  78.
- A re-send for the chat composer or the dialog textbox:
  typing notices are IM-only, the base's rule, so the
  tick only ever refreshes an IM or group episode,
  unchanged from step 78.
- No Layer 2: typing is the grid's own IM surface, sent,
  not streamed.

## Verification

ProbeHarness section 146 (11 checks, harness 2130 total): the model (begin records the start time; the re-send is not due before the interval, due at exactly it, and due past it; never due with nothing started or with no start recorded; a same-target re-begin keeps the original start time; a restart records the new start's time; end clears the clock; `withResent` refreshes the clock and nothing else) and the wire (a second `sendTyping` start reads back field-for-field the same dialog-41 message as the first — same session id, same "typing" text — so the re-send is a refresh, not a new episode). The Android compile + NDK compile + host probes + M2 verify ride `verify.sh`, as usual. First run on a Quest is still owed.

Landed Dec 7, 2026 (remote `74da2ed196880b1540c11dca620971992c2e12fb`). Still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.
