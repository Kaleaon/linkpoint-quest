# M6 step 303 — teleport-request rows fit whole

Landed Dec 13, 2026. Remote:
ad1a027ee846c15ab26b616816f41a3a2a8de7f4.

## Why this step

Survey first: steps 263–302 fitted the reader /
inventory / group / conversation titles, the group
title label, the inventory / group / profile /
teleport / area-search status lines, the notice-send
ATTACHED label, and the inventory, friend-list,
transactions, group-notices, objects, group-members,
area-search, task-contents, offer, friend-request,
IM, group, teleport-lure, group-invite, event-search,
group-search, place-search, people-search, landmark,
mute-list, teleport-history, move-folder,
give-recipient, group-title and friend-rights rows.
The teleport-request list rows still clipped to their
prefix: the list is 927 px wide at the default panel
and holds 77 chars at line type (scale 2), while a
row — the sender's name plus their message, plus the
" (OFFERED)" / " (DECLINED)" answer mark — runs well
past that. Name and message are the grid's own
uncapped text, so the tail that clipped was the end
of the message (and the mark saying it was already
answered) on the very list the wearer picks from.
There is no free row under a list row to wrap onto.
Radar rows were passed over: their names are capped
at 15 chars before the row is built, so they cannot
clip. Group powers / script-question pick stay
passed over, and Asset Blacklist waits on Joe.

## What landed

- Each teleport-request list row draws at step 267's
  `centredTextScale` fitted scale for the list width
  from base type 2, capped at that scale's span
  width, the smaller glyphs vertically centred in
  the row's pitch. At the default panel a 139-char
  row fits whole at scale 1 (154 held); a row of 77
  chars or fewer draws exactly as before; a row
  longer than scale 1 holds still clips to its
  prefix at the draw. Unanswered-bright /
  answered-dim colouring is unchanged at either
  scale. The detail view is untouched (it wraps).
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 357 (10 checks, harness 4307
total; no older check re-pinned): the long row's
tail drawing whole, a stepped-down row staying
left-aligned inside the list, the short row
unchanged, the tail drawing whole against a shorter
twin, a short row under a long row keeping line
type, an answered long row keeping its dim colour
whole, a stepped-down row keeping its bright colour,
the half panel clipping only at the scale-1 floor,
a 139-char row fitting whole at scale 1, and the
77/78-char step-down boundary. The section lives in
tools/ProbeHarnessTeleportRequestRow.kt, compiled
beside ProbeHarness.kt by verify.sh, like sections
332–356 (the harness file class is at the JVM
class-size limit; sections 333–357 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: saved-accounts
rows fit whole, step 304
(docs/M6-SAVED-ACCOUNTS-ROW-FIT.md); group powers /
script-question pick stay passed over.
