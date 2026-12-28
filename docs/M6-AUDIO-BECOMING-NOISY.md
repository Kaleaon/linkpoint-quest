# M6 step 922 — audio becoming-noisy

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 921 named three unclaimed system contracts; this
step takes the first. Grep of `app/src` found no
`ACTION_AUDIO_BECOMING_NOISY` handling anywhere — no
receiver, no route-drop answer at all. Steps 915-920
gate every sounding surface on the activity foreground
and on Android audio focus, but neither contract fires
when the output route itself drops: wired headphones
unplugged from the Quest's jack, or a Bluetooth headset
disconnecting, re-routes parcel music, looping world
sounds and sounding media prims straight to the
built-in speakers at headphone volume, and keeps them
there. On a headset worn in a shared room that is the
exact blast the platform broadcast exists to prevent.

## Decision

The platform contract for long-form audio: pause, and
do not auto-resume on replug. The route changed under
the wearer; only the wearer's own audio action says
the speakers may sound again.

Pure, in `quest/audio/BecomingNoisy.kt`:

- `becomingNoisySounding(focusWanted, previewActive)` —
  long-form audio stands sounding when a surface wants
  the standing focus request (parcel streams, a looping
  world sound, a sounding media prim; ducked or
  focus-paused included — the route changed under a
  pause too, and a later focus GAIN must not restart
  audio onto speakers the wearer never approved), or
  the wearer's sound preview is loading/playing. A lone
  one-shot world sound is transient and deliberately
  not counted: it finishes on the new route, and a
  chirp must not latch the parcel music silent.
- `becomingNoisyAction(sounding, latched)` —
  `LATCH_PAUSE` only when sounding and not already
  latched. An unplug with nothing playing holds, so
  music the wearer walks into later starts on the
  speakers the way it always would have.
- `audioEffectivePaused(focusPaused, noisyLatched)` —
  the one pause claim the surfaces read. The latch is
  its own claim beside the focus gate's, not folded
  into it: a focus GAIN resumes only what focus paused,
  so it can never clear a noisy pause. Either claim
  silences; both must clear to resume.

Semantics per surface, all through the existing
steps 915-920 machinery — no parallel state:

- Parcel music/media: the plan's foreground word reads
  the effective pause, exactly like a focus pause
  (seek clock unadvanced, parcel video impl drops).
- SoundPool world/preview and object-media decoders:
  the pushed gate claim is the effective pause, so the
  step-917/919 per-stream pause/defer and decoder gate
  do the silencing; commanded words are never
  rewritten, ended media never restarts.
- Audio focus: while latched nothing wants the
  standing request, so it abandons — a silent viewer
  must not keep other apps ducked — and re-asks when
  the latch clears.
- One-shots already sounding finish on the new route
  (transient; stopping them would need per-stream
  surgery for sub-second audio). Starts ordered while
  latched defer under the gate like any gate pause.

Clear points, wearer action or fresh start only —
never a replug broadcast, never a focus GAIN, never a
parcel event:

- Any sound-settings change (music/sound toggle,
  volume step): `applyAudioSettings` clears, then its
  parcel apply re-asks focus and re-plans.
- The MEDIA row tap: clears before its plan runs.
- `stopParcelMusic` (region change / fresh login /
  Exit VR): the latch dies with the stopped streams,
  like the focus claims; the next region asks afresh.

## Change

- Activity: a `BroadcastReceiver` for
  `AudioManager.ACTION_AUDIO_BECOMING_NOISY`, created
  lazily on the first resume, registered in `onResume`
  and unregistered symmetric in `onPause` (and
  `onDestroy` as a guard) — backgrounded, steps
  915-917 already silence everything, and a cold start
  creates nothing. `RECEIVER_NOT_EXPORTED` on API 33+.
- `applyBecomingNoisy` latches, runs the focus update
  (abandons the request), pushes the effective pause
  to the non-parcel surfaces, and re-plans the parcel
  streams silent when a player/session stands.
- `applyAudioFocusToSurfaces`, both surface-creation
  seeds, and the parcel plan now read the effective
  pause; `updateAudioFocus`'s wanted reads the latch.
- Shell-owned, no SEAM, no wire change.

## First Quest run checks

- Parcel music playing on wired/Bluetooth headphones;
  unplug/disconnect — music pauses, speakers stay
  silent; replug — still silent; toggle music off/on
  (or step a volume) — music resumes and focus is
  re-held.
- Looping attached sound + sounding media prim, no
  parcel audio; route drop — both pause; MEDIA row or
  a sound-settings change resumes them.
- Nothing playing; unplug, then walk into a music
  parcel — music starts normally (no latch).
- Ducked by a shell overlay, then unplug, then overlay
  closes — still silent until a wearer audio action.
- Preview playing; unplug — preview pauses; a
  sound-settings change resumes it under the gate.
- Confirm Horizon OS delivers the broadcast to a VR
  activity at all, for both the wired jack and
  Bluetooth routes.

## Landing

Whole verify.sh, two runs: run 1 section 976 all
10 PASS, sole failures three stale pins the change
legitimately moved (lifecycle-audio and audio-focus
plan/feed gate strings, focus-surfaces creation-seed
string — all updated to the effective-pause shape);
run 2 section 976 all 10 PASS, no FAIL, harness +
Android compile passed (reached native), native 127
expected (NDK gone). Harness total 10273 checks.

Landed Dec 28, 2026 as remote
f898da70340390006fe067ae5a6f6b72890792be
(tree 12c9b1dae53e0aa183217c553c310f3e8d2ea3ff,
verified local=remote). UNVERIFIED-ON-DEVICE.
