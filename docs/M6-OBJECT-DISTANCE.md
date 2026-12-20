# M6 step 570 — object distance refuses guessed metres

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `fbaa6651e6dd2a26a9868ea11257067b007f58c5`
(local `3aed184f1c5e1e31262641d9578ba465588d6733`,
tree `dcad8168d811dd5b1fb2fb8664f35ef6e4e3e5a1`
verified local = remote).

## The gap

Step 569 left distance text as
display-only. Re-surveying the shell
distance producers (not vendored
`core/`) found the objects list and
Area Search genuinely unsafe: both
computed `sqrt(dx*dx + dy*dy + dz*dz)`
unguarded from the snapshot position
and the wearer's position.

- A non-finite component on either side
  made the distance NaN. The row text's
  `toInt()` read that as a guessed
  "0 m" — the row's own rule is that a
  missing fact reads as absent, never a
  guessed zero — and the list filter
  matched the object under "0 m".
- A huge finite separation (a snapshot
  position at 1e20 m) overflowed the
  squared sum to infinity, which read
  as saturated 2147483647 m in the row
  and the filter, aliasing every such
  object to one distance.
- The Area Search candidate sort keyed
  on the same NaN/infinity, so a
  malformed position sorted by a value
  that is not a distance at all.

## The fix

Shell-owned only (`VrObjects.kt`,
`VrAreaSearch.kt`), no trunk change,
so no SEAM entry is owed:

- `objectDistanceM(position, self)` is
  the one producer for both lists: null
  when there is no self position, a
  component on either side is
  non-finite, or the squared sum
  overflows — the existing absent-
  distance path (sorts last, no metres
  in the row). Ordinary separations
  are bit-for-bit the old sqrt.
- `distanceMetresText(distanceM)` is
  the one text form: null for no
  distance, a non-finite or negative
  one, or one at/past 2^31 m where
  `toInt()` would saturate. A huge
  finite distance still stands for
  sorting; only its text refuses. Both
  row texts and both list filters read
  through it, so a filter can no longer
  match metres the row does not show.

Safe and left alone: follow,
walk-to-sit, radar and presence
distances (finite-checked after the
sqrt and range-bounded), coarse-nearby
(wire u8 slots, differences bounded),
give-recipient and radar rows (their
distances are already bounded by the
presence/radar ranges).

## Verification

Harness section 624
(`tools/ProbeHarnessObjectDistance.kt`),
8 checks, 7290 total; verify.sh list
updated. UNVERIFIED-ON-DEVICE.

Next: first Quest run; HOME/reload and
Asset Blacklist only if Joe wants; DRM
preparation not taken.
