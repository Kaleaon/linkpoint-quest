# M6 step 919 — world sound + object media under the audio-focus gate

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 918 put the parcel streams under Android audio
focus, and named the follow-up: world sound/preview
(SoundPool, steps 181/182) and the object-media
decoders (WebView/MediaPlayer, step 410) neither
requested nor yielded focus. The hole is real: with
parcel music holding focus, a duck or transient loss
silenced the music while a looping attached sound, a
preview, and a sounding media prim kept playing over
whatever took the headset's audio. Both families fit
one step because steps 916/917 already gave each a
per-surface gate claim to combine with.

## Change

- Pure: `audioFocusGateOpen(foreground, focusPaused)`
  in `audio/AudioFocusGate.kt` — the lifecycle gate
  and the focus gate are one combined gate, open only
  in the foreground with no focus pause claimed.
  Either closing silences; both must clear before
  anything the gate claimed resumes, so a focus gain
  while backgrounded (or a foreground return under a
  focus pause) restarts nothing. Ducking reuses
  step 918's `audioFocusVolume` (0.2 factor, zero
  stays zero).
- SoundPool backend: `setAudioFocus(ducked, paused)`
  under the existing lock. A duck re-volumes every
  sounding stream at the duck factor of its commanded
  left/right; commanded volumes are stored unducked,
  so setVolume/start read scaled and the unduck
  restores exactly. A focus pause runs the same
  per-stream gate pass as backgrounding (pause in
  place, defer waiting starts, suspend finish timers);
  a start ordered or load-completed under it defers.
  Commanded stop/finished stand, never restarted.
- Object-media decoders: `MediaDecoderSource
  .setAudioFocus` (default drop, like `setForeground`);
  the Android source marshals it in command order. A
  focus pause closes the combined gate — playing
  decoders pause behind it, decoders ordered under it
  stand claimed, commanded Resume under it clears only
  the commanded word, seek-from-ended resume owed
  under it is claimed, ended never restarted. A duck
  scales each VIDEO decoder's commanded volume (now
  stored unducked on the standing decoder; start and
  SetVolume read scaled). WEB has no volume verb: a
  duck leaves pages standing, dropped not faked —
  the same rule SetVolume already had.
- Activity: `applyAudioFocusToSurfaces()` pushes the
  standing claims to both surfaces through nullable
  calls (cold start creates nothing) — from the focus
  listener, from `applyParcelMusic` (a delayed/failed
  request's pause claim, and the clear when streams
  stop being wanted), and from `stopParcelMusic`, so
  no surface stands ducked/paused after the request
  is abandoned and no GAIN is owed. Both surfaces are
  seeded with the standing claims at creation. The
  parcel video/page impl stays feed-owned (step 918
  drops it on a focus pause); the gate pausing its
  decoder underneath changes nothing it reports.

Shell-owned, no SEAM, no wire. Commanded state is
never rewritten by the gate.

## Not in this step

- Neither surface requests focus on its own: the
  parcel stream is still the focus holder, so a world
  sound or media prim sounding with no parcel audio
  holds no focus and gets no duck/pause signal.
  Whether a looping attached sound or a sounding
  media prim should ask (and with which gain type —
  transient-may-duck vs. full gain) is the follow-up
  survey; asking wrong would duck other apps for a
  one-shot preview.
- Whether Horizon OS delivers focus changes the way
  stock Android does stays step 918's first-run
  question.

## Verify

ProbeHarness section 973, 10 checks: doc exists;
combined-gate truth table; duck scaling; SoundPool
duck over stored commanded volumes; start deferral
under a focus pause; decoder contract default drop;
VIDEO commanded-volume storage + duck; combined
decoder gate at creation/resume; activity push +
seeding creates nothing; cleared claims release the
surfaces. The step-917 harness pin on the backend's
start-allowed string was updated to the combined-gate
shape. Whole verify.sh, two runs: run 1 section 973
all 10 PASS, three stale pins (sound-backend blob
sha, two decoder-lifecycle gate strings — updated);
run 2 section 973 all 10 PASS, no FAIL, harness +
Android compile passed (reached native), native 127
expected (NDK gone). UNVERIFIED-ON-DEVICE.

## Landing

Landed Dec 28, 2026 as remote
801900f49a1fe268843699287aef5b0ff95f49d4
(tree 715a8e8353254a9db6fa997ed01a2e57abfdad8d,
verified local=remote). Harness total
10243 checks. UNVERIFIED-ON-DEVICE.

## First Quest run

Parcel music plus a looping attached sound, a
preview, and a sounding media prim: another app
taking audio ducks all of them (media page audio
excepted — no volume verb) or pauses all of them per
the focus change, and the return resumes/unducks
only what the gate claimed; grid-paused media and
stopped/finished sounds stay gone; music toggled off
under a duck releases everything. UNVERIFIED-ON-DEVICE.
