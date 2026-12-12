# M6 step 283 — group-members rows fit whole

Landed Dec 12, 2026. Remote: (filled in by the docs
follow-up commit).

## Why this step

Survey first: steps 263–282 fitted the reader /
inventory / group / conversation titles, the group
title label, the inventory / group / profile /
teleport / area-search status lines, the notice-send
ATTACHED label, and the inventory, friend,
transactions, group-notices and objects rows. The
group-members list and its role picker still clipped
to their prefix: the list is 928 px wide at the
default panel and holds 77 chars at line type
(scale 2), while a 20-char display name + " - " + a
40-char group title + " (last seen 2026-01-01)"
already runs to 86 chars, and a 30-char role name +
" - " + a 40-char title + " (12) (IN ROLE)" runs to
88. Names and titles are the grid's own uncapped
text, so the tail that clipped was the online /
last-seen mark on a member row and the member count
plus the IN ROLE mark on a role row — whether the
member is around, and whether this login already put
them in the role, before opening the detail. There
is no free row under a list row to wrap onto. Group
powers / script-question pick stay passed over, and
Asset Blacklist waits on Joe.

## What landed

- Each member row and each role-picker row (both
  the assign picker and the invite picker, which
  share the renderer) draws at step 267's
  `centredTextScale` fitted scale for the list
  width from base type 2, capped at that scale's
  span width, the smaller glyphs vertically
  centred in the row's pitch. At the default panel
  a 139-char member row fits whole at scale 1 (154
  held); a row of 77 chars or fewer draws exactly
  as before; a row longer than scale 1 holds still
  clips to its prefix at the draw.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 337 (10 checks, harness 4107
total; no older check re-pinned): the long member
row's last-seen tail drawing whole, a stepped-down
row staying left-aligned inside the list, the short
row unchanged, the last-seen mark drawing whole
against a statusless twin, a short row under a long
row keeping line type, the role row's IN ROLE tail
fitting, the invite picker's count tail fitting with
no mark, the half panel clipping only at the
scale-1 floor, a 139-char member row fitting whole
at scale 1, and the 77/78-char step-down boundary.
The section lives in
tools/ProbeHarnessGroupMembersRow.kt, compiled
beside ProbeHarness.kt by verify.sh, like sections
332–336 (the harness file class is at the JVM
class-size limit). Fixed verify.sh exit 0
"M2 verify OK" first run, warnings pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — group powers /
script-question pick stay passed over.
