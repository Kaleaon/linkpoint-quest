# M6 step 295 — people-search rows fit whole

Landed Dec 12, 2026. Remote:
160c93b533e8177cc2425cb67e43c2fefcfc9450.

## Why this step

Survey first: steps 263–294 fitted the reader /
inventory / group / conversation titles, the group
title label, the inventory / group / profile /
teleport / area-search status lines, the notice-send
ATTACHED label, and the inventory, friend-list,
transactions, group-notices, objects, group-members,
area-search, task-contents, offer, friend-request,
IM, group, teleport-lure, group-invite, event-search,
group-search and place-search rows. The
people-search list rows still clipped to their
prefix: the list is 927 px wide at the default panel
and holds 77 chars at line type (scale 2), while a
70-char name + " (offline)" + " (FRIEND)" already
runs to 89 chars. The name is the grid's own
uncapped text, so the tail that clipped was the
name's end and the online/friend marks — who it is
and whether they are reachable, before tapping the
row for their profile. There is no free row under a
list row to wrap onto. Chat log lines were passed
over: step 260 already wraps them whole. Group
powers / script-question pick stay passed over, and
Asset Blacklist waits on Joe.

## What landed

- Each people-search row (name and marks included)
  draws at step 267's `centredTextScale` fitted
  scale for the list width from base type 2, capped
  at that scale's span width, the smaller glyphs
  vertically centred in the row's pitch. At the
  default panel a 139-char row fits whole at
  scale 1 (154 held); a row of 77 chars or fewer
  draws exactly as before; a row longer than
  scale 1 holds still clips to its prefix at the
  draw. The online-bright / offline-dim colouring
  is unchanged at either scale.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 349 (10 checks, harness 4227
total; no older check re-pinned): the long row's
friend tail drawing whole, a stepped-down row
staying left-aligned inside the list, the short row
unchanged, the friend tail drawing whole against a
non-friend's twin, a short row under a long row
keeping line type, the searching and empty hints
unchanged, the half panel clipping only at the
scale-1 floor, a 139-char row fitting whole at
scale 1, and the 77/78-char step-down boundary. The
section lives in tools/ProbeHarnessPeopleSearchRow.kt,
compiled beside ProbeHarness.kt by verify.sh, like
sections 332–348 (the harness file class is at the
JVM class-size limit; sections 333–349 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — group powers /
script-question pick stay passed over.
