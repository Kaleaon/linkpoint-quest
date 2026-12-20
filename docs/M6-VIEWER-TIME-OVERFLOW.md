# M6 step 575 — viewer time refuses timestamp overflow

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `55f3b1066bb53556286ca1dafa1bdab572080377`
(local `6479b9bd89a6426baba8e57fa7b86832352e9016`,
tree `5202f03e57bf44f89c3e56b0c33c9e6222140a67`
verified local = remote).

## The gap

Steps 565-574 surveyed shell numeric
conversions that saturate or wrap, and
step 574's own survey named the families
it left: multiplication, shift,
division, timestamp arithmetic. This
step surveyed those over wire/stored
input. The unsafe site is the simulator
viewer's space-time dead reckoning
(step 387, `VrViewerTime.spaceTimeUsecAt`):

- `usecSinceStart` is the grid's
  unbounded wire Long
  (`SimulatorViewerTime`, Low 150). A
  counter near `Long.MAX_VALUE` wrapped
  to a huge negative one millisecond
  after arrival:
  `usecSinceStart + (nowMs - receivedAtMs) * 1000`
  had no guard on any of its three
  operations.
- The elapsed-millis scaling (`* 1000`)
  wrapped for an elapsed past
  `Long.MAX_VALUE / 1000` ms, and the
  anchor subtraction wrapped when the
  two wall-clock readings stood at
  opposite Long extremes.
- The result is the session's standing
  simulator clock
  (`ViewerSession.spaceTimeUsecNow`),
  whose reader already has an absent
  form — null before the first message
  or after a crossing cleared it — so a
  wrapped counter read as a real,
  guessed clock instead of no clock.

## The fix

Shell-owned only (`VrViewerTime.kt`), no
trunk change, so no SEAM entry is owed:

- Dead reckoning is exact-or-absent:
  `Math.subtractExact` for the elapsed,
  `Math.multiplyExact` for the
  millis-to-micros scaling,
  `Math.addExact` onto the wire
  counter; any overflow reads null, the
  existing absent form, through the
  session reader unchanged.
- `Long.MAX_VALUE` at the anchor still
  reads exact, one millisecond below it
  still lands on it exact, and ordinary
  counters (including a wall clock
  stepping backwards) are bit-for-bit.

Safe and left alone: page/drop products
(page clamped by list size before the
multiply), percent (audio levels
clamped 0..10 before `* 10`; media
scale percent capped at a hundredfold
before `* 100f`; row volume clamped
0..1), shifts (script-question bit loop
bounded 0..31 with the sign bit
checked by `and`; teleport handle
range-checked; reflections `levelSize`
caller-bounded over the trunk's 64px
constant; inventory flags fold is an
Int bitmask, low bits standing),
division (every shell divisor is a
constant or a clamped scale — no
wire `-1` divisor reaches a
`MIN_VALUE` dividend), retry-after
additions (wall clock plus a constant),
civil-date arithmetic (`utcDateOf` /
`noticeDate`, Long throughout,
overflow-free at the Long extremes),
media frame packing (step 559's Long
guards), and the vendored trunk
`OggInfo` duration scaling
(trunk-owned).

## Verification

Harness section 629
(`tools/ProbeHarnessViewerTimeOverflow.kt`),
8 checks, 7330 total; verify.sh list
updated. UNVERIFIED-ON-DEVICE.

Next: first Quest run; HOME/reload and
Asset Blacklist only if Joe wants; DRM
preparation not taken.
