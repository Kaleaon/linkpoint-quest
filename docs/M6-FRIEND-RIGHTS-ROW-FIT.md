# M6 step 302 — friend-rights rows fit whole

Landed Dec 12, 2026. Remote: (filled in by the
follow-up docs commit).

## Why this step

Survey first: steps 263–301 fitted the reader /
inventory / group / conversation titles, the group
title label, the inventory / group / profile /
teleport / area-search status lines, the notice-send
ATTACHED label, and the inventory, friend-list,
transactions, group-notices, objects, group-members,
area-search, task-contents, offer, friend-request,
IM, group, teleport-lure, group-invite, event-search,
group-search, place-search, people-search, landmark,
mute-list, teleport-history, move-folder,
give-recipient and group-title rows. The
friend-rights editor's rows still clipped to their
prefix: the list is 927 px wide at the default panel
and holds 77 chars at line type (scale 2), while the
NAME row — "NAME: " plus the friend's display name —
runs well past that. The name is the grid's own
uncapped text, so the tail that clipped was the end
of the name on the very editor that says whose
rights these are, before APPLY sends them. The
toggle rows and the read-only "THEY GRANT US" line
are fixed short text and never clipped. There is no
free row under a list row to wrap onto. Group
powers / script-question pick stay passed over, and
Asset Blacklist waits on Joe.

## What landed

- Each friend-rights row draws at step 267's
  `centredTextScale` fitted scale for the list width
  from base type 2, capped at that scale's span
  width, the smaller glyphs vertically centred in
  the row's pitch. At the default panel a 139-char
  row fits whole at scale 1 (154 held); a row of 77
  chars or fewer draws exactly as before; a row
  longer than scale 1 holds still clips to its
  prefix at the draw. The NAME row's bright
  colouring, the toggle rows' on/off colouring and
  the read-only line's dim colouring are unchanged
  at either scale.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 356 (10 checks, harness 4297
total; no older check re-pinned): the long NAME
row's tail drawing whole, a stepped-down row
staying left-aligned inside the list, the short
NAME row unchanged, the tail drawing whole against
a shorter twin, a toggle row under a long NAME row
keeping line type, the THEY GRANT US row unchanged,
a stepped-down NAME row keeping its bright colour,
the half panel clipping only at the scale-1 floor,
a 139-char row fitting whole at scale 1, and the
77/78-char step-down boundary. The section lives in
tools/ProbeHarnessFriendRightsRow.kt, compiled
beside ProbeHarness.kt by verify.sh, like sections
332–355 (the harness file class is at the JVM
class-size limit; sections 333–356 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first; group powers /
script-question pick stay passed over.
