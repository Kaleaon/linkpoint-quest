# M6 step 287 — friend-request rows fit whole

Landed Dec 12, 2026. Remote: 53c982d4
(step), docs follow-up on top.

## Why this step

Survey first: steps 263–286 fitted the reader /
inventory / group / conversation titles, the group
title label, the inventory / group / profile /
teleport / area-search status lines, the notice-send
ATTACHED label, and the inventory, friend-list,
transactions, group-notices, objects, group-members,
area-search, task-contents and offer rows. The
friend-request list rows still clipped to their
prefix: the list is 927 px wide at the default panel
and holds 77 chars at line type (scale 2), while a
20-char sender + ": " + a 50-char message +
" (ACCEPTED)" already runs to 83 chars. The message
is the grid's own uncapped text, so the tail that
clipped was the message's end and the ACCEPTED /
DECLINED mark — what they wrote and whether it
already stands answered, before tapping the row.
There is no free row under a list row to wrap onto.
Group powers / script-question pick stay passed
over, and Asset Blacklist waits on Joe.

## What landed

- Each friend-request row (bright pending or dim
  answered) draws at step 267's `centredTextScale`
  fitted scale for the list width from base type 2,
  capped at that scale's span width, the smaller
  glyphs vertically centred in the row's pitch. At
  the default panel a 139-char row fits whole at
  scale 1 (154 held); a row of 77 chars or fewer
  draws exactly as before; a row longer than scale
  1 holds still clips to its prefix at the draw.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 341 (10 checks, harness 4147
total; no older check re-pinned): the long pending
row's message tail drawing whole, a stepped-down row
staying left-aligned inside the list, the short row
unchanged, the ACCEPTED tail drawing whole against a
pending twin, a short row under a long row keeping
line type, the dim row's ACCEPTED tail fitting dim,
the dim row's DECLINED tail fitting dim, the half
panel clipping only at the scale-1 floor, a 139-char
row fitting whole at scale 1, and the 77/78-char
step-down boundary. The section lives in
tools/ProbeHarnessFriendRequestRow.kt, compiled
beside ProbeHarness.kt by verify.sh, like sections
332–340 (the harness file class is at the JVM
class-size limit — section 341's call in main
pushed it past, so sections 333–341 now ride one
dispatcher call from the new sibling file). Fixed verify.sh exit 0
"M2 verify OK" (see the session note for the run),
warnings pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — group powers /
script-question pick stay passed over.
