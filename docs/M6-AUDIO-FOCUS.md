# M6 step 918 — parcel-stream audio focus gate

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 915–917 gated every sounding surface on the
activity foreground (parcel music/media, object-media
decoders, world sound/preview). The survey for the
next piece finds the adjacent hole real: nothing in
the shell ever asked Android for audio focus — no
`AudioManager`, no focus request, no listener anywhere
in `app/src`. Parcel music/media, the long-form
streams, therefore played over whatever else took the
headset's audio (a shell overlay, another app, a
call): nothing ducked or paused it, and other apps
got no signal to yield to it either.

## Change

- Pure decision model `audio/AudioFocusGate.kt`: the
  `AudioManager` change codes as pure ints,
  `audioFocusAction(change, ducked, paused)` answering
  DUCK / UNDUCK / PAUSE / PAUSE_AND_RELEASE / RESUME /
  HOLD, the claim transitions
  (`audioFocusDuckedAfter` / `audioFocusPausedAfter` /
  `audioFocusHeldAfter`), `audioFocusWanted` (connected
  + music on + foreground + the parcel carries audio),
  and `audioFocusVolume` (the wearer's volume clamped,
  scaled by the 0.2 duck factor while ducked; zero
  stays zero).
- Activity: `applyParcelMusic` rides the gate.
  Wanted asks once for `AUDIOFOCUS_GAIN`
  (USAGE_MEDIA / CONTENT_TYPE_MUSIC, delayed gain
  accepted, listener on the main looper); a granted
  request clears any pause claim, a delayed/failed one
  pauses the streams until the delayed gain. Unwanted
  (music off, disconnected, background, silent parcel)
  abandons the request and clears both claims, so a
  cold start requests nothing and toggling music off
  and on asks afresh. `stopParcelMusic` (region change
  / fresh login / Exit VR) abandons and clears the
  same way; `onDestroy` abandons.
- The listener applies the pure decision and
  re-applies the plan on the UI thread: duck scales
  the music volume the plan and the parcel video/page
  feed read; a focus pause plans silence exactly like
  the step-915 foreground pause (streams released,
  parcel impl dropped, seek clock unadvanced, so the
  media position is re-asked on resume). A transient
  loss resumes on GAIN; a permanent loss pauses and
  abandons, and the pause latch stands — a standing
  claim never re-asks — until the streams stop being
  wanted, so a parcel event cannot restart music over
  the app that took focus for good. A gain restarts
  only what the gate claimed: a stream the wearer
  stopped under a focus loss stays stopped.

Shell-owned, no SEAM, no wire.

## Not in this step

- World sounds/preview and object-media decoders do
  not request or yield focus yet; the parcel streams
  are the long-form surface the platform contract is
  written for. Whether they should duck under the
  same gate is the follow-up survey.
- Whether Horizon OS delivers focus changes the way
  stock Android does (shell overlay vs. another app)
  is a first-run-on-hardware question, like step
  915's pause hook.

## Verify

ProbeHarness section 972, 10 checks: doc exists; duck
offer ducks once and holds while paused; transient
loss pauses; permanent loss releases; gain
resumes/unducks only what the gate claimed, unknown
codes hold; claim transitions; wanted rule; ducked
volume; activity request wired (gain request, delayed
gain, abandon, no re-ask under a pause claim); gate
rides plan + feed. The step-915 harness pin on the
feed's `musicOn` string was updated to the step-918
shape. Whole verify.sh, one run: section 972 all
10 PASS, no FAIL, harness + Android compile passed
(reached native), native 127 expected (NDK gone).
UNVERIFIED-ON-DEVICE.

## Landing

Landed Dec 28, 2026 as remote
e08246d5db35384bb333b46fcae6069920a67449
(tree 605b4ddc2ae707dc61c96aa98766dc046ca64970,
verified local=remote). Harness total
10233 checks. UNVERIFIED-ON-DEVICE.

## First Quest run

Parcel music playing, then a shell overlay or another
app taking audio: music ducks or pauses per the focus
change and resumes/unducks when focus returns. Music
off, a silent parcel, or headset off: no focus held.
Another app taking focus permanently: music stays
paused across parcel events until music is toggled
off and on. UNVERIFIED-ON-DEVICE.
