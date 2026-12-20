# M6 step 569 — Float-to-Int saturation

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `c75a6f738e6d5f01205a723c8d5a1fa3dd8e3c87`
(local `7212931f7bcfc2420936de0b4a86f1e05a143561`,
tree `51f0fcac90bf79d6a00c52836d93df81f58cf1b0`
verified local = remote).

## The gap

Surveying shell-owned Float/Double-to-Int
conversions whose result is acted on
(not vendored `core/`) found these
genuinely unsafe — saturation or NaN
aliasing a value that is then used:

- Parcel-audio seek (VrParcelMusic): a
  wire TIME infinite or past ~24.8 days
  saturated `Float.toInt()` to
  Int.MAX_VALUE milliseconds and the
  player seeked to a time never
  commanded, the seek clock still
  advancing past it.
- Video decoder seek (`mediaSeekMs`): a
  huge finite seek saturated
  `roundToInt()` the same way, aliasing
  distinct commanded times to one
  24.8-day seek. NaN/infinite already
  refused; past-the-end seeks were and
  stay the player's business.
- Teleport-history recording
  (`withArrival`): a finite component
  past the Int range saturated
  `roundToInt()` to Int.MAX_VALUE /
  MIN_VALUE — a destination the arrival
  never named, persisted and refilled
  into the teleport form by the picker.
- Stored audio volumes
  (`VrAudioSettings.fromPrefs`): a
  stored NaN passed `coerceIn` through
  (NaN comparisons read false) and the
  level bars' `roundToInt()` threw on
  it; the NaN also rode to the player
  volume.

Safe, left alone: panel/layout UV rows
and rects (finite-checked, bounded
fractions); stereo/texture scales
(contract/area bounded); volume
stepping (clamp semantics, NaN
refused); media position label (Int-ms
source); frame-pack channels (byte
bounded); distance / sit-offset /
classified-position text (display-only
saturation, nothing acted on);
eye/panel buffer byte counts
(Long-guarded, steps 563–564);
event/place region math (bounded,
steps 565–568); viewer-time
dead-reckoning (diagnostics only).
Vendored trunk (`core/`) conversions
were not touched.

## The change

Shell-owned only; no trunk file
touched, no SEAM entry owed. Ordinary
values behave bit-for-bit.

- Both seeks refuse (their existing
  null path — the platform/player is
  sent nothing) when the milliseconds
  reach 2^31, the first value no Int
  can name; just below reads exact,
  and the parcel seek clock still
  advances so the refused time is not
  re-asked every frame.
- `withArrival` records nothing when a
  component is at/past 2^31 or below
  -2^31, its existing nothing-to-record
  path; -2^31 itself records exact.
- A stored NaN volume reads as the
  flat default, like a missing or
  wrong-typed value; infinities still
  clamp to the range ends as before.

## Verification

Harness section 623, 8 checks, 7282
total: decoder seek ordinary and
past-end exact with the just-below
boundary standing; decoder seek
past Int milliseconds / infinite /
NaN refusing; parcel-audio seek
ordinary exact; parcel-audio seek
infinite/huge refusing with the clock
advancing; teleport-history ordinary
arrival exact with dedup;
past-Int-range arrivals recording
nothing with -2^31 exact; stored NaN
volumes reading as defaults with
levels standing and infinities
clamping; and a source scan that the
guards stand in the shell files.
Verify: section 623 all passing;
first runs failed only on a verify.sh
list-quoting mistake and a source-scan
check pinning the old seek expression
(both fixed) plus an unrelated GetMesh
timing flake; final harness PASS +
Android compile, native exit 127 (NDK
gone). Still owed:
first run on a Quest. Next: first
Quest run; HOME/reload and Asset
Blacklist only if Joe wants; DRM
preparation not taken.
