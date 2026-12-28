# M6 step 917 — world sound lifecycle gate

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 916 named this candidate: world sound (SoundPool
previews/loops). The survey finds it real, not already
covered:

- Steps 915/916 gated parcel music/media and the
  object-media decoders on the activity foreground, but
  `QuestVrActivity`'s `onPause`/`onResume` never touched
  the SoundPool backend (`AndroidSoundBackend`, step 181)
  behind the inventory preview (channel 0) and the world
  sounds (step 182, channels 1+); only `release()` in
  `onDestroy` did.
- The scene tick is frame-driven and stops with the frame
  loop, but a stream the pool already started does not: a
  looping attached sound (`loop = -1`) sounds forever to
  an empty headset, a one-shot preview/world sound plays
  out through the pause, and the pool's async
  load-complete callback can start a waiting channel
  while backgrounded. A one-shot's finish timer also kept
  running under a pause, so the scene could free and
  reuse a channel whose stream still stood paused-able.

## Change

- Pure decision model `audio/SoundLifecycle.kt`:
  `soundLifecycle(foreground, streamStarted, gatePaused,
  waitingForSample)` answers PAUSE_STREAM / RESUME_STREAM
  / DEFER_START / START_DEFERRED / HOLD per channel,
  `soundLifecycleGatePausedAfter` carries the gate's
  claim, `soundStartAllowed` is the start-while-paused
  rule, `soundFinishRemainingMs` the suspended finish
  timer's time left, `soundLifecycleApply` the cold-start
  rule (no backend, nothing created — step 915's shape).
- `AndroidSoundBackend.setForeground(foreground)`, every
  verb under the backend's existing lock with the
  play/stop/load paths, so a load completing mid-gate
  cannot slip a start past it. Per-stream
  `pool.pause`/`pool.resume`, deliberately not
  `autoPause`/`autoResume`: autoResume restarts every
  stream autoPause paused, including a one-shot whose
  finish timer fired while paused and whose channel the
  scene already freed — an orphan nobody stops. The gate
  claims each channel it silences and the return
  resumes/starts only those:
  - Sounding loop or one-shot: paused in place; a
    one-shot's finish timer suspends with it and re-posts
    with the remaining time, so a paused preview is not
    reported finished under the gate and gains no time.
  - Channel waiting for its sample: claimed whole; its
    load completing, or a play ordered, while
    backgrounded defers (`start` claims instead of
    sounding) and the return starts it whole — a loop
    then loops, a one-shot plays with its finish timer
    starting then, never before. If the sample is still
    loading at the return, the claim drops and the
    load-complete starts it in the foreground.
  - Commanded stop while backgrounded removes the
    channel whole and stands; a one-shot finished before
    the pause is gone; neither is restarted. A play
    replacing a standing channel now stops the old stream
    whole (gate-paused or sounding) instead of orphaning
    it, and the finish timer checks channel identity, so
    a replaced channel's timer never finishes its
    successor.
  - Volume changes while gate-paused stand on the channel
    and reach the stream; a deferred start uses the
    latest volumes.
- Activity: `onPause`/`onResume` call
  `soundBackend?.setForeground(false/true)` — the nullable
  call creates nothing on a cold start — and a backend
  first created while paused is seeded with the standing
  `activityForeground`. No behaviour change while
  foreground; `onDestroy` unchanged.

Shell-owned, no SEAM, no wire.

## Not in this step

- Whether Horizon OS actually pauses the activity on
  headset-off (vs. only stopping the XR session) remains
  the first-run-on-hardware question from step 915; this
  gate rides the same hook. With it, every sounding
  surface the shell owns — parcel music/media, object
  media, world sound/preview — now gates on the pause.
- A one-shot deferred whole plays on the return even if
  its moment passed while paused (the scene's own 8 s
  one-shot ageing governs events not yet played; a
  channel already ordered stands). Recorded as the
  honest shape, same as a decoder ordered while paused
  in step 916.

## Verify

ProbeHarness section 971, 10 checks: doc exists;
background pauses sounding; background defers waiting +
start-allowed rule; background holds claimed/gone;
foreground resumes/starts claimed; foreground never
restarts unclaimed/finished; gate claim transitions;
finish-timer remaining + per-stream verbs (no autoPause);
backend gate wired; cold start creates nothing + activity
pins. Whole verify.sh, two runs: run 1 section 971
9/10 PASS, sole failure the finish-timer check's
no-autoPause pin matching the backend comment's
mention (pin narrowed to the pool.autoPause verb);
run 2 section 971 all 10 PASS, harness + Android
compile passed (reached native), native 127 expected
(NDK gone). UNVERIFIED-ON-DEVICE.

## Landing

Landed Dec 28, 2026 as remote
57123161f4e2ea866c198c0db8457de2f34e1425
(tree 6c4de02ae52109cd3f869afae27d9131bc1cd7ad,
verified local=remote). Harness total
10223 checks. UNVERIFIED-ON-DEVICE.

## First Quest run

Looping attached sound + a sound preview playing, then
headset off / shell overlay: both silence; resume
restarts the loop and the preview where they stood (the
preview does not report finished under the pause). Stop
the preview (or let a one-shot finish) before pausing:
the return does not restart it. Trigger a sound whose
sample is still loading, then pause before it lands: it
stands silent until the return. UNVERIFIED-ON-DEVICE.
