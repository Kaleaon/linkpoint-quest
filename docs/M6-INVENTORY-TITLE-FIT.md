# M6 step 264 — inventory titles fit whole

Landed Dec 12, 2026. Remote:
c8de0e5da6b0ad38bdadd3495a9f7f085b5287ba.

## Why this step

Survey first: step 263 fitted the asset readers'
titles; the inventory family still clipped the two
titles carrying a user name. The inventory view
titles itself with the open folder's name — up to
63 characters, plus the count and page — and the
attachment-point picker with "POINT FOR <item>",
a 63-character item name plus the match count and
page, 87 characters at longest. The title row
holds only 42 characters at title type, so a long
name clipped to its prefix and the counts, riding
the tail, were the first thing lost. The give /
move / landmark / task-contents titles are fixed
words plus counts and already fit, so they stay
exact. Group powers / script-question pick stay
passed over, and Asset Blacklist waits on Joe.
There is no free row under the title to wrap onto
(the list starts there), so this step steps the
title down a size until it fits whole, reusing
step 263's fit.

## What landed

- The inventory and attachment-point-picker
  renderers draw their titles at
  `panelTitleScale` (step 263), still capped at
  that scale's row width. At the default panel a
  full 63-char folder name with its counts (76)
  fits whole at scale 2; the picker's longest
  title (87) fits at scale 1. A short title draws
  exactly as before, at title type on the same
  row. At the half panel the picker's longest
  title still clips its last two characters at
  scale 1 — the floor, stated plainly.
- `panelTitleScale`'s doc now names the inventory
  titles beside the readers, and
  `attachmentPointTitle`'s doc carries the
  corrected longest form.
- No new state to clear: the scale derives from
  the title at render. No new wire, no trunk
  change, so no SEAM entry is owed.

## Verification

ProbeHarness section 318 (11 checks, harness
3917 total; no older check re-pinned): a full
folder name with its counts fitting whole, a
full item name with its counts fitting at scale
one, short titles staying at title type, the
fixed-word picker titles already fitting, each
renderer drawing a long name's tail past char
42, a short title unchanged at title type,
stepped-down titles clearing the list area, and
both half-panel renders. Fixed verify.sh exit 0
"M2 verify OK" on the first run, all eleven PASS,
warnings pre-existing. verify.sh header updated.

Everything here is UNVERIFIED-ON-DEVICE until
a real Quest runs it. Still owed: first run on
Quest; Asset Blacklist only if Joe wants.
Next: next M6 piece next run's call, survey
first — group powers / script-question pick
stay passed over.
