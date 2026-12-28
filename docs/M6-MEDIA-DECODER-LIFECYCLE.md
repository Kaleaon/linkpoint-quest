# M6 step 916 — object-media decoder lifecycle gate

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 915 gated parcel music/media on the activity
foreground and named this as its candidate: object-media
decoders behind `AndroidMediaDecoderSource` (a WebView per
WEB face, a MediaPlayer feeding an ImageReader per VIDEO
face, step 410) still played through an activity pause.
`QuestVrActivity` called only `mediaDecoderSource?.release()`
in `onDestroy`; the step-915 `onPause`/`onResume` gated the
parcel player and the parcel-media feed (so parcel
video/page already dropped), but a media prim's page kept
animating/sounding and its video kept playing to an empty
headset, and a decoder ordered while paused started at
once. Each standing decoder already carries the commanded
pause word (`Standing.paused`, the grid/wearer state) with
platform verbs pinned in step 410: WebView `onPause`/
`onResume`, MediaPlayer `pause`/`start`.

## Change

- Pure decision model `session/MediaDecoderLifecycle.kt`:
  `mediaDecoderLifecycle(foreground, commandedPaused,
  gatePaused, ended)` answers PAUSE / RESUME / HOLD per
  decoder, `mediaDecoderGatePausedAfter` carries the gate's
  claim, `mediaDecoderEffectivelyPaused` is the
  either-reason word, `mediaDecoderLifecycleApply` is the
  cold-start rule (no source, nothing created — step 915's
  shape). Backgrounding pauses only a decoder actually
  playing (not commanded-paused, not already gate-paused,
  not ended — starting an ended player would replay it);
  foregrounding resumes only what the gate claimed that the
  grid/wearer still wants playing.
- `MediaDecoderSource.setForeground(foreground)` — default
  drops it (a source with no platform decoder must not
  pretend); `AndroidMediaDecoderSource` implements it,
  marshalled to the main thread in order with the decoder
  commands. The gate is a second pause layered over the
  commanded word and never rewrites it:
  - WEB: `webView.onPause()` / `onResume()` + capture
    re-post. `WebView.pauseTimers()` is deliberately not
    used — it is global to every WebView in the process,
    while this gate is per-decoder like the commanded verb.
    Honest limit, same as step 410's commanded pause:
    `onPause` is the verb the platform gives per view;
    whether it silences every page's own media element is a
    device question.
  - VIDEO: `player.pause()` where prepared (settled
    position reported, as on a commanded pause) /
    `player.start()` on the gate's resume. An unprepared
    player is claimed and its prepared listener does not
    start it, so no frame and no sound reach an empty
    headset; the resume starts the prepared player.
  - A decoder ordered while backgrounded is gate-claimed
    whole (loads paused; video does not start on prepare).
  - A commanded Resume while backgrounded clears the
    commanded word but not the gate — the foreground return
    starts it. A commanded Pause under the gate stands; the
    return holds, and the later commanded Resume drops the
    claim where its start runs.
  - A seek-from-ended resume owed while backgrounded
    (step 486) is claimed by the gate instead of sounding;
    the return starts it.
  - Capture and the touch/key guards read the
    effectively-paused word; reports keep carrying the
    commanded word alone, so the grid's view never moves.
- Activity: `onPause`/`onResume` call
  `mediaDecoderSource?.setForeground(false/true)` — the
  nullable call creates nothing on a cold start — and a
  source first created while paused is seeded with the
  standing `activityForeground`. No behaviour change while
  foreground; `onDestroy` unchanged.

Shell-owned, no SEAM, no wire.

## Not in this step

- World sound (SoundPool previews/loops) is frame-driven
  and stops with the frame loop; no explicit gate yet
  (step 915's note stands).
- Whether Horizon OS actually pauses the activity on
  headset-off (vs. only stopping the XR session) remains
  the first-run-on-hardware question from step 915; this
  gate rides the same hook.

## Verify

ProbeHarness section 970, 10 checks: doc exists; background
pauses playing only (commanded-paused / already-gated /
ended hold); foreground resumes gate-claimed only
(commanded-paused and ended never start); gate claim
transitions; effectively-paused truth table; cold-start
apply rule; source wiring pins (setForeground, gate
claim on start, prepared listener, commanded-resume gate);
activity wiring pins (nullable pause/resume calls, creation
seed). Whole verify.sh: section 970 all 10 PASS, harness +
Android compile passed (reached native), native 127
expected (NDK gone). UNVERIFIED-ON-DEVICE.

## Landing

Landed Dec 28, 2026 as remote
418d7b85cba0f58cc3db415447d8ca6663be8759
(tree ea49d08ed3810ce24a2d998cc76fcbbb861f473b, verified
local=remote). Harness total
10213 checks. UNVERIFIED-ON-DEVICE.

## First Quest run

Media prim playing video and a page with sound, then
headset off / shell overlay: both silence; resume restarts
only those — a prim the grid had paused stays paused, an
ended video does not replay. Order media while paused (via
another resident): it stands silent until the return.
Confirm whether WebView `onPause` silences page media
elements on Horizon OS. UNVERIFIED-ON-DEVICE.
