# M6 step 410 — media decoder platform half (WebView + MediaPlayer)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 409 landed the seam whole: the
manager orders Start/Stop/Pause/Resume/
Seek/SetVolume per face, `MediaFramePack`
packs ARGB and YUV_420_888, the session
delivers commands through
`mediaDecoderCommands` and takes frames
and failures back — but the hook was
unwired, so impls sat LOADING and nothing
played. The parcel music player
(step 185) is the activity-lifetime shape
to follow: lazy on the UI thread,
released in `onDestroy`. Both decoder
kinds are standard Android APIs and the
contract pins every decision they need,
so the full platform half lands in one
step, compile-verified against
android.jar, with its pure decisions
harness-checked. What a device run still
decides: offscreen WebView draw,
ImageReader YUV support on Horizon OS,
and capture timing.

## What landed

- `quest/session/MediaDecoderPlatform.kt`
  (pure): decoder size = the impl's
  texture size, refusing degenerate or
  oversize asks instead of allocating
  blind; frame cadence (WEB capture
  100 ms — draw + whole-frame pack is the
  expensive path and pages are mostly
  static; VIDEO cap 33 ms — packing YUV
  per pixel past 30 fps starves the
  activity; both this shell's unpinned
  choices); seek seconds → MediaPlayer
  milliseconds (NaN/infinite refuse);
  volume clamp (NaN refuses); the
  generation guard that drops late
  callbacks from a stopped/replaced
  decoder whole.
- `quest/media/AndroidMediaDecoderSource.kt`:
  the `MediaDecoderSource`. Commands
  marshal to the main thread (WebView and
  MediaPlayer's rule); every callback
  fires there.
  - WEB: an offscreen WebView measured/
    laid out at the texture size, JS +
    DOM storage on, media playback without
    a user gesture. No frame submits until
    `onPageFinished` — a blank pre-load
    capture must not switch the face or
    claim PLAYING; after that, captures
    draw to a reused Bitmap at the web
    cadence and pack through
    `packArgbMediaFrame`. A main-frame
    load error is the decoder's death;
    subresource misses are the page's
    business. Pause stops capture and
    pauses the view; stop destroys it.
    WebView has no volume or seek verb —
    those commands drop for WEB, recorded,
    not faked (page audio volume is a
    known gap).
  - VIDEO: MediaPlayer into an
    ImageReader (YUV_420_888, 2 images),
    frames packed through
    `packYuv420MediaFrame` at the video
    cadence, over-rate frames closed
    unpaked. Loop, volume, seek (pending
    until prepared), pause/resume all
    honoured. Start-paused starts, then
    pauses on the first frame, so the
    face switches while playback waits
    (step 407's rule). An error reports
    failure; completion without loop keeps
    the last frame and reports nothing —
    the media ended, it did not die.
  - Failures retire the decoder first,
    then report exactly once with the URL
    it was on; step 409's bounded retry
    (30 s, 3, then retire) decides what
    happens next. A degenerate size or an
    UNKNOWN plugin reports failure rather
    than opening a guessed decoder.
    URLs are never logged (no Log calls).
- Activity wiring beside the parcel music
  player: lazy source, each login's
  session hook forwards commands to it,
  frames return through that standing
  session's `submitMediaFrame` (only a
  real frame makes PLAYING), deaths
  through `reportMediaDecoderFailure`,
  release in `onDestroy`. An old login's
  disconnect delivers its stops to the
  source before the new session stands,
  and the manager's URL check retires
  nothing on a stale death.

Parcel video shares this source when its
caller lands; parcel audio stays the
parcel music player's. Click delivery
into a live WebView (focused-face input)
is not wired — first-click focus stands
(step 407), the tap-to-page mapping is
its own step.

Harness section 464
(`tools/ProbeHarnessMediaDecoderPlatform.kt`),
13 checks: the pure decisions plus source
pins (both decoders wired, WEB gated on
page finish, failures reported, no URL
logging, activity hook + release). No
check claims a decoder ran.

## Next

First Quest run (offscreen WebView draw,
ImageReader format, V orientation,
capture timing) — or the next M6 parity
piece: focused-face click delivery into
the WebView, parcel video on this source.
Asset Blacklist only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
64fd896eac67548cd53d96734ad4e4da04d8e4ba, tree
d8a359dded129122fd4be2837e47635712009546 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 section 464 all PASS with the known
texture-fetcher + kick-timing flakes, run 2 exit
0, "M2 verify OK", 5527 total.
UNVERIFIED-ON-DEVICE.
