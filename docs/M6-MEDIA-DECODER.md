# M6 step 409 — media decoder seam (session manager + frame packing)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 404–408 resolved object media whole:
fetch, impl registry, HEAD probe,
navigation, controls/first-click/volume,
group perms, and the frame seam
(`ViewerSession.submitMediaFrame`). What
stood missing was everything between "an
impl is LOADING on a known plugin" and a
live decoder: nothing decided which impls
get a decoder, when one starts or stops,
what a wearer control does to the live
source, or what a decoder failure costs.
The step 407 decoder-command hook had no
consumer and no lifecycle behind it.

Survey of the trunks found no decoder to
consume: no `submitMediaFrame` caller and
no WebView in android/base — the frame
source is quest-first, like the rest of
the media caller side. A full platform
decoder (WebView draw-to-bitmap for WEB,
MediaPlayer into an ImageReader/Surface
for VIDEO, main-thread lifecycle in the
activity, frame-rate capture) is not
honestly workable blind in one source-only
step: its failure modes (offscreen WebView
draw, ImageReader format support, capture
timing) are exactly what a device run
decides, and wiring it untested would be
the faked playback this loop refuses. So
this step lands the largest genuinely
workable prerequisite: the pure decision
layer and frame packing the platform
halves will consume, with the session
lifecycle wired end to end. Until the
platform half lands, commands are ordered
and counted, impls sit LOADING, and no
face switches — never presented as
playing.

## What landed

- `quest/session/MediaDecoder.kt`:
  `MediaDecoderManager`, the reconcile.
  A decoder is ordered only for an impl
  LOADING / PLAYING / PAUSED on a resolved
  plugin with a URL standing (UNKNOWN
  never starts anything — step 405's
  never-guess rule). Concurrency caps at 4
  (this shell's choice, unpinned: each
  decoder is a WebView/MediaPlayer with
  frame buffers on a headset); focused
  faces win, then PLAYING, PAUSED,
  LOADING, ties deterministic; over-cap
  impls stay pending, counted. URL /
  plugin / texture-size moves stop
  (REPLACED) then start; departures stop
  (UNLOADED / OVER_CAP / USER_STOP /
  SESSION_END); pause/resume and volume
  sync to the standing impl. Start carries
  the vendored no-source memory (seek
  seconds, start-paused) and the face's
  viewer-local volume. Wearer controls
  translate for live decoders only
  (pause/stop/seek/volume now; PLAY
  resumes/starts through the reconcile —
  one start path). Failures are bounded:
  same-URL retry after 30 s, at most 3,
  then exhausted; a frame clears the
  budget; stale reports (no live decoder
  on that URL) retire nothing.
  `MediaDecoderSource` pins the platform
  contract: apply commands in order,
  marshal to the decoder thread, report
  frames/failures back, tolerate stops for
  faces never started.
- `quest/session/MediaFramePack.kt`: the
  pure packing both platform halves share
  — ARGB ints (WebView Bitmap) and
  YUV_420_888 planes with row/pixel
  strides (MediaPlayer ImageReader,
  BT.601 limited, opaque alpha) into the
  vendored `MediaFrame` (RGBA8, top-left).
  Whole-frame only; dirty-rect diffing is
  a recorded later optimisation. Oversize
  or malformed shapes refuse (null), never
  crop/scale silently.
- `ViewerSession`: owns the manager,
  reconciles on every snapshot after the
  plan and HEAD-probe hooks, delivers
  queued commands through the new
  `mediaDecoderCommands` hook (non-empty
  lists only, one delivery point on the
  snapshot thread; disconnect delivers
  directly). A Start marks `hasSource` so
  the vendored pause/start memory is real
  — never PLAYING, only a frame does that;
  a Stop clears it. `controlMedia` /
  `setMediaVolume` translate applied
  actions into decoder commands beside
  step 407's hook. `submitMediaFrame`
  proves the decoder (budget clears).
  `reportMediaDecoderFailure` retires an
  exhausted impl (`onPluginExited` +
  failed); PLAY or a fresh navigation is a
  fresh attempt. `clearWorld` stops every
  decoder (stops deliver next snapshot);
  `disconnect` stops, delivers, and nulls
  the hook (and `mediaHeadProbe`, which
  disconnect previously left standing).
  Counters: live / pending-over-cap /
  pending-retry / starts / stops /
  failures / exhausted. The manager clock
  is injected for the harness.
- `MediaControls.decideMediaControl`: a
  pause saved after the decoder was
  ordered but before its first frame
  (`needsNewTexture` still standing)
  resumes LOADING on PLAY, never PLAYING —
  step 409's `hasSource`-on-Start would
  otherwise let the vendored `start` fake
  playback with no frame. Section 461's
  impl helper now stands frame-arrived
  (`needsNewTexture = false`), which is
  what its PLAYING/PAUSED impls always
  meant.

Honesty rules: ordering a decoder never
makes PLAYING and never switches a face.
No platform decoder exists yet, so in the
running shell the hook is unwired and
media still does not play — the seam is
ready for the Android half, recorded, not
hidden. Parcel video still shares that
half. Media URLs ride commands to the
platform source only, never logged.

Harness section 463
(`tools/ProbeHarnessMediaDecoder.kt`),
15 checks. No check claims a decoder ran.

## Next

Media decoder platform half: Android
WebView (WEB) + MediaPlayer/ImageReader
(VIDEO) sources behind `MediaDecoderSource`,
wired in the activity beside the parcel
music player, frames through
`MediaFramePack` into `submitMediaFrame`
(parcel video shares it) — or the next M6
parity piece. First Quest run still owed.
Asset Blacklist only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
180a67fe97439b691508ceedb4a4445b5e7584b9, tree
fc3d57c24418fdfec2bcde531f30f4a8f15ca238 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 harness compile failed on three
line-broken `is` checks in section 463 (fixed),
run 2 exit 0, "M2 verify OK", 5514 total.
UNVERIFIED-ON-DEVICE.
