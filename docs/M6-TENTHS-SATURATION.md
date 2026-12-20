# M6 step 571 — tenths conversions refuse saturation

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `319e87b9414ffeddf623c98b3947802b4a2dd01f`
(local `7b7ca5de7a7c0da3b5c943aa031275bf84b531c8`,
tree `ae36d243f8d4bf2c52404a4987498383c70cd5b4`
verified local = remote).

## The gap

Steps 569-570 surveyed the shell
Float-to-Int conversions and distance
producers. Re-surveying the remaining
tenths conversions (`* 10f` into an
Int) found two genuinely unsafe:

- The sit camera offset formatter
  (`formatSitOffset`, step 353): its
  eye/at offsets are the grid's
  AvatarSitResponse wire floats,
  unbounded. A component past ~2.1e8 m
  saturated `(c * 10f).roundToInt()` to
  a guessed 214748364.7 — and on the
  negative side `abs(Int.MIN_VALUE)`
  stayed negative, breaking the text
  outright. Past Float.MAX/10 the
  scaling itself overflowed to
  infinity, whose `roundToInt()` throws:
  a crash on the status line the
  formatter's own doc promises never to
  cause ("never a crash or a fake
  zero").
- The media volume step
  (`mediaVolumeStepped`, step 417): the
  tenths rode Int, so a finite current
  past ~2.1e8 saturated the tenths and
  a step up wrapped past Int.MAX_VALUE
  to a huge negative — stepping up
  silenced the face instead of clamping
  at full. A huge step count wrapped
  the same way from an ordinary
  current.

## The fix

Shell-owned only (`VrSit.kt`,
`MediaControls.kt`), no trunk change,
so no SEAM entry is owed:

- `formatSitComponent` refuses "?" —
  the existing absent form — when the
  scaled tenths are non-finite or
  at/past 2^31 in either direction.
  Ordinary offsets, including a
  200,000,000 m component whose tenths
  still fit, are bit-for-bit.
- `mediaVolumeStepped` counts tenths
  in Long, and past the Float tenths
  range computes the landing in Double
  so the 0..1 clamp decides it by sign.
  Ordinary steps (including a current
  above full stepping down, which still
  clamps at full) are bit-for-bit.

Safe and left alone: the audio-settings
level/step conversions (stored volumes
load-clamped 0..1 with NaN defaulted,
step 569), the media scale percent
(bounded 0..100 before converting),
the volume percent lines (fed the
clamped stepped volume), and the media
position label (its producer is bounded
by Int milliseconds).

## Verification

Harness section 625
(`tools/ProbeHarnessTenthsSaturation.kt`),
8 checks, 7298 total; verify.sh list
updated. UNVERIFIED-ON-DEVICE.

Next: first Quest run; HOME/reload and
Asset Blacklist only if Joe wants; DRM
preparation not taken.
