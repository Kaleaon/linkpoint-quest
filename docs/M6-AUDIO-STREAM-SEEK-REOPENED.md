# M6 step 480 — audio stream seek reopened

UNVERIFIED-ON-DEVICE.

## Survey

Step 479 froze the seek clock while
no media stream stood, so a position
commanded while silenced was
re-asked when the stream returned —
but survey found the unchanged
position never re-asked. Music off
and on, a disconnect and reconnect,
or an UNLOAD and return all release
the media player (its URL leaves
the plan), so the reopened stream
starts from the beginning, yet the
frozen clock read the standing
commanded time as already asked and
no seek was due: the media played
from the start, out of step with
the parcel, until the simulator
commanded a new time. A
ParcelMediaUpdate naming a new
address at the same commanded time
met the same silence — the update
does not reset playback, the fresh
player opened from the beginning,
and the clock, asked of the old
address, suppressed the seek.

## What landed

- `xr/VrParcelMusic.kt`: the pure
  rules `parcelMediaSeekClock` and
  the `sameStream` arm of
  `parcelMediaSeekDue`. The clock
  resets to its first-standing NaN
  whenever no stream stands, so the
  returning stream is asked whatever
  time then stands; and the plan
  carries the address the clock was
  asked of (`lastSeekUrl`), so a new
  address is asked its position even
  at the same commanded time. A
  stream standing throughout still
  asks each position once, and zero
  is still never sought. The
  activity carries the address
  beside the clock and both die in
  `stopParcelMusic`, so a new
  region's media at the same time is
  asked too. No player file touched,
  so no SEAM divergence; the stale
  clock pins in sections 532/533
  moved with the rule.
- Harness section 534
  (`tools/ProbeHarnessAudioStreamSeekReopened.kt`),
  13 checks; the fixed verify.sh
  list gained the file (contents
  edited only, invocation
  unchanged).

## Still owed

First run on a Quest: that toggling
music off and on mid-media, with no
new time commanded, lands the audio
back at the parcel's position is a
device-run fact. HOME/reload, Asset
Blacklist and downloads remain
Joe's calls. DRM preparation
remains not taken.

## Landing

Step landed Dec 18, 2026: remote
b878abae403495ba3f3c115850f569e76071e152,
tree 4bcc9ba52c2bd677576409de132bf06389fcd8c6 verified
local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
first run of the fixed verify.sh
failed one unrelated timing check
(connect auto re-enters on a region
crossing, a 5 s poll under CPU
throttle; all 13 new checks passed);
re-run passed the harness (6375
total, section 534's 13 checks
included) and the Android compile
stage, then the native stage stopped
exit 127 — the NDK r27c tree is gone
from this VM (disk cleanup; no
download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again. The remote head had moved
(docs bug-reporting gap pin) before
landing; the step was synced onto it
tree-verified and replayed.
UNVERIFIED-ON-DEVICE.
