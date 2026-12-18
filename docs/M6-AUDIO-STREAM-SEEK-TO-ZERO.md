# M6 step 481 — audio stream seek to zero

UNVERIFIED-ON-DEVICE.

## Survey

Steps 478–480 held a seek asked
before prepared, froze the seek
clock while no stream stood, and
re-asked a reopened stream — but
survey found zero itself never
sought. `parcelMediaSeekDue`
required a commanded time past
zero, while `applyMediaCommand`
clamps a TIME command at zero —
zero is a legitimate target, the
start of the media — and STOP
resets the playback time to zero.
So a TIME to the start, or a STOP
after a nonzero TIME, asked for a
rewind the plan never emitted, yet
the seek clock still advanced to
zero, so the position was never
re-asked: the media played on (or
resumed on the next PLAY) from
where it stood instead of from the
beginning, out of step with the
parcel until a new nonzero time
was commanded.

## What landed

- `xr/VrParcelMusic.kt`: the zero
  arm of `parcelMediaSeekDue`. Zero
  is due only on the same stream
  whose clock last stood at a
  nonzero time — the stream that
  was asked away from the start is
  the one that must be asked back.
  A fresh or reopened stream
  already stands at zero (clock
  NaN after silence, or a new
  address), and zero standing
  throughout is asked once, so
  those still seek nothing; the
  nonzero rule is unchanged. The
  emitted seek is 0 ms, which the
  player already takes through the
  step-478 held path (latest-wins
  while preparing or errored,
  pending under pause or stall,
  clearing an ended stream). No
  player file touched, so no SEAM
  divergence. The parcel-video
  seek in `ViewerSession` carries
  the same past-zero gate; it is
  left for its own step.
- Harness section 535
  (`tools/ProbeHarnessAudioStreamSeekToZero.kt`),
  13 checks; the fixed verify.sh
  list gained the file (contents
  edited only, invocation
  unchanged).

## Still owed

First run on a Quest: that a TIME
to zero, or STOP then PLAY after a
nonzero TIME, lands the audio back
at the beginning is a device-run
fact. A STOP after playing from
zero with no TIME ever commanded
still resumes where it stood —
the clock never left zero, so no
rewind is distinguishable from
standing at the start; that wants
a state-transition carry, its own
step. HOME/reload, Asset
Blacklist and downloads remain
Joe's calls. DRM preparation
remains not taken.
