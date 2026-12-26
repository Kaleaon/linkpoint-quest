# M6 step 868 — the remaining mirrors, and the one that never expired

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 867's candidate: the remaining frame-loop mirrors
across a re-login — `lastSolved`, `lastLocomotion`'s
snap-turn offset, `lastFace`, `lastPanelPointer`,
`lastRigPlacement`, `lastObjectDrag` — plus the activity's
`poseCalibration`, for old-login state judging neither
identity nor generation.

Most stand, and the harness now pins why:

- **`lastSolved` stands.** The wearer's own pose, replanned
  per sample and expired past the sample-gap window (step
  841). A fresh login's connect reads the standing solved
  frame as its pose source; the gaze it carries is gated
  by the stored capture toggles, which are the wearer's,
  not the account's.
- **`lastFace` stands.** Expired past its freshness window
  (step 838) and cleared the frame the face toggle flips
  off. Face capture is opt-in wearer state; nothing about
  it belongs to a login.
- **`lastPanelPointer` stands.** Expired past the gap
  window (step 840), nulled while no panel is up, and the
  panel laser must stand pre-login to point at the form.
  Click counts are monotonic, so a click is delivered once
  and never replays into a later login.
- **`lastRigPlacement` stands.** Replanned every iteration
  from the standing region connect — null before login, so
  the verbatim LOCAL pose renders — and the snap-turn plus
  calibration offsets it carries are the wearer's.
- **`lastObjectDrag` stands.** A null snapshot, a panel up
  or no placement idles the model and releases a held
  grab; a dead feed expires the hold past the gap window
  (step 839); the touch status line clears on a fresh
  login. The highlight and beam it feeds were session-
  gated in step 867.
- **`poseCalibration` stands.** Measured against the VR
  session's LOCAL origin, which a re-login does not move;
  it dies on Exit VR, when the origin is re-established.
  The snap-turn offset is its pair — same origin, same
  lifetime (the sampler is rebuilt on re-entry) — so the
  two offsets stay consistent across a re-login.

The real set was inside `lastLocomotion`. Its snap-turn
offset is accumulated wearer state and rightly sticky —
the stale-intent egress keeps it by design. But the
intent's transient half (move flags, flying claim, jump
latch, move magnitude) had no expiry at all: every sibling
mirror expires past the 500 ms sample-gap window (steps
838–841), while a locomotion intent the feed stopped
feeding stood forever. The grid was protected — egress
zeroes stale flags — but the local readers were not: the
status line claimed "flying" for a feed that died, and a
stale stick magnitude blocked the follow merge's steering
indefinitely, across a re-login included.

## Fix

`CaptureSampler.expireStaleLocomotion`, called from the
frame loop's failed-sample branch beside the pointer
expiry: past the sample-gap window the transient half
clears and the loop mirror re-reads the cleared intent.
The snap-turn offset stands, the sample time stands (the
intent stays stale at egress), and the locomotion model's
own flying toggle stands, so a recovered feed resumes the
flight the wearer chose. A clock that ran backwards
expires too; an already-idle intent expires nothing and
counts nothing.

## Harness

Section 922, 10 checks (source-shape, the established
style): doc referenced, transient expiry clears the four
fields, offset and sample time stand, idle intent counts
nothing, loop wiring + counter, and the standing mirrors
pinned — solved expiry, face expiry + toggle clear,
pointer expiry, rig placement replan, drag idle/expiry +
calibration Exit-VR clear.

## First Quest run

Fly, then cover the tracking cameras (or otherwise stall
capture) past half a second: the status line drops the
flying claim while the yaw offset stays, and the world
does not rotate back. Uncover: flight resumes without
re-toggling. Re-login as a different account mid-flight:
the new avatar inherits the wearer's facing (snap-turn +
calibration), not the old account's anything.

## Landing

Remote `5aa9ab1cac2a910f8ab2451d4ba213da950a1f76`
(tree `35a88b60e0c911c5be52487ad9799f79be528bc9`,
verified local = remote; gate OK, 422 standing,
patch 200, head re-read separately after the patch).
Harness section 922, 10 checks, 9735 total; whole
verify.sh passed harness + Android compile, native
127 expected (NDK gone).
