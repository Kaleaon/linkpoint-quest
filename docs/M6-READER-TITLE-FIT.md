# M6 step 263 — reader titles fit whole

Landed Dec 12, 2026. Remote:
c7002de0e3cfab9464b9eedd5241a8af6302f666.

## Why this step

Survey first: steps 254–262 exhausted detail
page-and-filter, the list filters, the login
field window, the conversation log wrap, the
object pay name wrap, and the login status
wrap; the group powers views and
script-question pick stay passed over
(filtering could hide a granted bit /
script-question semantics), and Asset
Blacklist waits on Joe. The asset readers —
notecard, script, texture preview — title
themselves with the asset's name, up to 63
characters, plus the readers' page / match
counts, but the title row holds only 42
characters at title type: a long name
clipped to its prefix and the counts, riding
the tail, were the first thing lost. There
is no free row under the title to wrap onto
(the text area starts there), so this step
steps the title down a size until it fits
whole.

## What landed

- Model in `PanelPixels.kt`: `panelTitleScale`
  is the panels' title scale stepped down one
  size at a time while the title is longer
  than the row holds at that size, never
  below 1; `panelTitleMaxChars` is the title
  row's own width math, shared so the fit
  never breaks at a different width than the
  draw (the login status's shape, step 262).
  At the default panel a title of 43–56
  characters draws at scale 3, 57–85 at
  scale 2, longer at scale 1; a full 63-char
  asset name with its counts (76) fits whole
  at scale 2.
- The notecard, script, and texture-preview
  renderers draw their titles at the fitted
  scale, still capped at that scale's row
  width. A short title draws exactly as
  before, at title type on the same row.
- No new state to clear: the scale derives
  from the title at render. No new wire, no
  trunk change, so no SEAM entry is owed.

## Verification

ProbeHarness section 317 (10 checks, harness
3906 total; no older check re-pinned):
short-title identity with the row widths at
every scale, step-down thresholds with the
scale-1 floor, a full asset name with its
counts fitting whole, the half-panel
thresholds, each reader drawing a long
name's tail past char 42, a short title
unchanged at title type, a stepped-down
title clearing the text area, and the
half-panel render. Fixed verify.sh exit 0
"M2 verify OK" (~18 min), all ten PASS,
warnings pre-existing (the first run's only
failure was one unrelated connect flake —
"connect falls back to GetMesh when GetMesh2
is absent" — with all ten new checks PASS;
the rerun was clean). verify.sh header
updated.

Everything here is UNVERIFIED-ON-DEVICE until
a real Quest runs it. Still owed: first run
on Quest; Asset Blacklist only if Joe wants.
Next: next M6 piece next run's call, survey
first — group powers / script-question pick
stay passed over.
