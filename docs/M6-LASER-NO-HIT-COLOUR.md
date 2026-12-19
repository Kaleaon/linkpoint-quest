# M6 step 535 — laser no-hit colour

UNVERIFIED-ON-DEVICE.

## Survey

The secret-toString survey is
exhausted for quest-owned types.
Re-running it over the shell and
core-tracking sources (SEAM-pinned
vendored trunk files excluded, every
candidate read at its declaration —
long KDoc makes parser hits lie):
every data class still on a
generated toString is an id/flag-only
arm or tap word, a fixed viewer
label (group powers, keyboard keys,
media row labels, script-permission
labels), an array-identity plan, a
constant template, or a container
nesting a word already redacted in
steps 490–534 (`Connected` /
`Crossed`, the picture taps,
`LureSend`, `WalkToSitTick`). All
were judged public in the
docs/M6-*-SECRET-TOSTRING.md
surveys; none is redone here.

So this step takes the next parity
gap in the steps 528–530 line
(held outline amber, held beam
amber, ground-plane violet). The
beam still wore the striking teal
at max length, when it had struck
no panel and no object — pointing
at something and pointing past
everything read the same colour,
told apart only by beam length.
`PanelLaser` carried no strike
flag, so the scene could not know.
Shell-owned files only, so no SEAM
entry is owed; no vendored trunk
type is touched.

## Change

- `PanelLaser.hit` (default false,
  so existing positional
  construction stands and claims no
  strike): true only from the panel
  pointer's hit branch and from
  `objectTouchLaser` with a hit
  distance; carried through
  `placeLaserInRegion`. The laser
  word keeps the flag, endpoints
  still redacted (step 518).
- `LASER_NO_HIT_APPEARANCE` in
  `WorldSync.kt`: dim grey, opaque,
  distinct from striking teal, held
  amber and ground-plane violet.
  The three-argument
  `laserAppearanceFor(held,
  groundPlane, hit)` picks it only
  for an unheld beam striking
  nothing and otherwise defers to
  the step-529/530 forms, so held
  colours always win.
- The world scene reads the strike
  from the laser each frame,
  rebuilds the beam entity when it
  flips, records the drawn state as
  `laserHit`, and resets it on
  clear. The step-529/530 harness
  string checks were updated for
  the three-argument scene call.

## Verification

Harness section 589, 8 checks: a
beam striking nothing is dim grey,
a striking beam stays teal, held
amber and ground-plane violet win
over no-hit, grey differs from
teal/amber/violet and is opaque,
the object-touch laser carries its
strike with endpoints unchanged,
the laser word hides endpoints
with the flag kept, the panel
strike and region placement carry
the flag, and a strike flip
rebuilds the beam with the drawn
state recorded and reset. No check
claims a beam drew on a headset.

## Landing

Step landed Dec 19, 2026: remote
653fe01826a08634b6b1796b068c37bdcd021bd1,
tree 4d3573e8a80ded2d1ef5bd184c1873c3037148b3
(remote = local, verified). Sync
gate OK on head 564fdaad80; standing
422 on ref-create; patch_ref 200;
head re-read separately. Verify:
one fixed verify.sh run passed the
harness whole (section 589, 8
checks; 7010 total) and the Android
compile, native exit 127 (NDK gone,
expected). UNVERIFIED-ON-DEVICE.
