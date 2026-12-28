# M6 step 915 — lifecycle audio pause (onPause/onResume)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Capture opt-in family complete (steps 911–914); re-surveying
for the next genuinely workable M6 parity piece:

- No TODO/FIXME stands in app/src. The manifest's declared
  permissions are all requested/used now (eye/face/hand
  runtime prompts step 911/912, body install-time step 914,
  INTERNET step 903); no microphone/voice surface exists to
  declare for (audio face tracking is deliberately never
  enabled).
- But `QuestVrActivity` overrode only `onDestroy` — no
  `onPause`/`onResume` at all. Parcel music and audio-only
  parcel media run on two `MediaPlayer`s (`ParcelMusicPlayer`)
  driven by the pure `parcelMusicPlan`, re-applied on parcel
  events and settings taps; parcel video/page rides the
  session feed's `musicOn`. Nothing silenced any of it when
  Android paused the activity — headset off, shell overlay,
  guardian — so streams kept sounding to an empty headset,
  and a ParcelProperties/media event landing while paused
  would happily (re)start them. The flat viewer gets this
  from the OS pausing its activity-bound players; the shell
  had no equivalent.

## Change

- `parcelMusicPlan(..., foreground: Boolean = true)` — last
  parameter, existing positional callers stand. Paused
  (`foreground=false`) plans exactly like disconnected:
  both stream URLs released (not held paused), nothing
  wanted, and the media seek clock does not advance past a
  position never asked (the step-479 rule), so resume
  re-asks the commanded position instead of restarting out
  of step. A parcel event while paused therefore plans
  silence rather than restarting audio.
- `parcelMusicLifecycleReapply(playerStarted, sessionStarted)`
  — pause/resume re-apply only once a player or a session
  exists; a cold start's first `onResume` must not create
  the lazy player a silent region never opens, and a pause
  before login silences nothing.
- Activity: `activityForeground` (UI-thread, starts true)
  rides `applyParcelMusic` into the plan and into the
  parcel-media feed as `musicOn = foreground && musicOn`
  (musicOn=false is that feed's standing drop rule, so the
  parcel video/page impl drops with the music and stands
  again on resume). `onPause` clears it and re-applies;
  `onResume` sets it and re-applies. `onDestroy` unchanged.

Shell-owned, no SEAM, no wire.

## Not in this step

- Object-media decoders (WebView/MediaPlayer behind
  `AndroidMediaDecoderSource`) still play through a pause;
  they need their own lifecycle gate (pause/resume per
  decoder, not a feed flag) — next candidate.
- World sound (SoundPool previews/loops) is frame-driven
  and stops with the frame loop; no explicit gate yet.
- Whether Horizon OS actually pauses the activity on
  headset-off (vs. only stopping the XR session) is a
  first-run-on-hardware question; if it does not, the XR
  session-stopping event is the other hook and this gate
  still covers shell-overlay pauses.

## Verify

ProbeHarness section 969, 10 checks: doc exists; paused
plan silences music+media and releases URLs; paused seek
clock unadvanced + resume re-asks; foreground default
unchanged (plays + seeks); wearer PLAY override cannot
sound while paused; lifecycle reapply truth table; activity
wiring pins (onPause/onResume, foreground into plan and
feed). Whole verify.sh: section 969 all 10 PASS,
harness + Android compile passed (reached native),
native 127 expected (NDK gone). UNVERIFIED-ON-DEVICE.

## Landing

Landed Dec 27, 2026 as remote
1758687ed0deb52cd5c4a04362f887193a177bce
(tree b55cd0f01ea5e19e840fa08b17473de7a03a0d58, verified
local=remote). Harness total 10203 checks.
UNVERIFIED-ON-DEVICE.

## First Quest run

Parcel music playing, then headset off / shell overlay:
music + parcel media silence; resume restarts them and
the media position is re-asked. Confirm Horizon OS
actually pauses the activity on headset-off; if it only
stops the XR session, that event is the other hook.
UNVERIFIED-ON-DEVICE.
