# M6 step 920 — standalone audio-focus request

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 918–919 put every sounding surface under
Android audio focus, but only the parcel streams
ever asked for it: `applyParcelMusic` was the sole
caller of the request, wanted only while a parcel
carried audio with music on. The hole is real: a
looping attached/world sound or a sounding
object-media prim with no parcel audio held no
focus at all, so nothing ducked or paused for
another app and other audio played over it — and
it got no duck/pause signal either, because no
request stood for the platform to answer.

## Gain type

The standalone surfaces ask with the same
`AUDIOFOCUS_GAIN` (USAGE_MEDIA / CONTENT_TYPE_MUSIC,
delayed gain accepted) as the parcel streams, not
`AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`. A looping
sound and a media prim are long-form and indefinite
— exactly what full gain is for; transient-may-duck
would leave other apps' music playing ducked under
them indefinitely and, on loss, would not give the
pause/resume contract steps 918–919 built. There is
one standing request, one listener, one pair of
duck/pause claims: the holder is whichever surface
is sounding, and the request is abandoned only when
none is.

One-shot world sounds and the sound preview
deliberately do not ask. They are transient — a
chirp must not pause another app's music, and
request/abandon churn per trigger would fight the
platform contract. They still duck and pause under
the gate whenever something else holds it (step
919), which is the correct side of the line.

## Change

- Pure, in `audio/AudioFocusGate.kt`:
  `audioFocusStandaloneWanted` (connected +
  foreground + looping sound or sounding media; the
  parcel music toggle does not gate it — that word
  belongs to the parcel streams),
  `audioFocusAnyWanted` (parcel or standalone),
  `audioFocusLoopingSoundWorthy` (looping and
  commanded audible on a side; a one-shot never is),
  and `audioFocusMediaSounding` (not commanded
  paused, not ended, not commanded to zero volume;
  a null commanded volume — WEB has no volume word —
  counts as sounding, since a page may carry audio
  the shell cannot measure; the gate's own pause
  claim is not read, or abandoning would clear it
  and restart the decoder over the app that took
  focus).
- SoundPool backend: `hasLoopingChannel()` and an
  `onChannelsChanged` callback (after play/stop/
  finish/release, never under the lock) so the
  activity re-asks the moment a loop starts or ends.
- Object-media source: `hasSoundingDecoder()`
  (parcel decoder excluded — step 918 already holds
  focus for it) and an `onSoundingChanged` callback
  after command batches, decoder end, death, and
  release.
- Activity: `updateAudioFocus()` is the one place
  that asks/abandons, for parcel or standalone
  holders alike; `applyParcelMusic` rides it, and
  `refreshAudioFocus()` is the outside trigger
  (surface callbacks, the world-sound tick as a
  backstop poll, onPause/onResume). A standing
  wanted answer that changes nothing is a no-op, so
  the tick poll is cheap and a permanent-loss latch
  stands until every surface stops wanting — a new
  loop cannot restart over the app that took focus
  for good, exactly like a parcel event. Unwanted
  abandons and clears both claims and pushes the
  clear to the surfaces; a cold start requests
  nothing (nullable surface reads create nothing,
  and a claim move re-plans the parcel streams only
  when a player/session stands). `stopParcelMusic`
  still abandons outright and resets the standing
  answer, so a loop it did not touch re-asks through
  its callback or the tick; `onDestroy` abandons as
  before, and the surfaces' release callbacks cannot
  resurrect a player on a destroyed activity.

Shell-owned, no SEAM, no wire. Commanded state is
never rewritten by the gate.

## Not in this step

- Whether Horizon OS delivers focus changes the way
  stock Android does stays step 918's first-run
  question.
- A WEB page that is silent still holds focus while
  it stands unpaused: the shell cannot measure page
  audio, and asking is the honest side. If that
  proves annoying on device, the page-audio signal
  is its own survey.

## Verify

ProbeHarness section 974, 10 checks: doc exists;
standalone wanted rule; any-wanted holder rule;
looping-worthy rule (one-shot/preview excluded);
media-sounding rule (paused/ended/zero-volume
excluded, WEB null volume sounding); backend query
+ callback; decoder query + callback, parcel
excluded; activity one-request update + triggers
create nothing; latch/no-op standing answer;
abandon-on-none + destroy/stop paths. Whole
verify.sh: run 1 section 974 all 10 PASS, sole
failure the stale sound-backend blob pin (updated);
run 2 killed by a service restart mid-compile;
run 3 section 974 all 10 PASS, two unrelated
connect timing flakes; run 4 section 974 all 10
PASS, no FAIL, harness + Android compile passed
(reached native), native 127 expected (NDK gone).
UNVERIFIED-ON-DEVICE.

## Landing

Landed Dec 28, 2026 as remote
97086fe19cf1d328a3fdfa9497302a16efa63bb7
(tree 3001727cc52522a3b23fe47f6324713eacb61fea,
verified local=remote). Harness total
10253 checks. UNVERIFIED-ON-DEVICE.

## First Quest run

No parcel audio: start a looping attached sound
(or a sounding media prim), then another app taking
audio ducks/pauses it and the return resumes it;
stop the loop / pause the prim and focus is
released (other app resumes); a one-shot trigger or
preview alone takes no focus; music off with a loop
sounding still holds focus; headset off abandons,
return re-asks. UNVERIFIED-ON-DEVICE.
