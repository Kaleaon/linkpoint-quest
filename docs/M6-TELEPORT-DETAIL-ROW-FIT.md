# M6 step 308 — teleport-lure / teleport-request detail lines fit whole

Landed Dec 13, 2026. Remote:
d9c7f4529134b0c57bcf18b73c4be33e26bbd572.

## Why this step

Survey first: steps 263–307 fitted the reader /
inventory / group / conversation titles, the group
title label, the inventory / group / profile /
teleport / area-search status lines, the notice-send
ATTACHED label, the inventory, friend-list,
transactions, group-notices, objects, group-members,
area-search, task-contents, offer, friend-request,
IM, group, teleport-lure, group-invite, event-search,
group-search, place-search, people-search, landmark,
mute-list, teleport-history, move-folder,
give-recipient, group-title, friend-rights,
teleport-request, saved-accounts and group-roles
rows, and the role-detail NAME / TITLE and
friend / group-invite detail lines. The
teleport-lure detail's FROM line and the
teleport-request detail's FROM line still clipped
to their prefix: both detail areas are 927 px wide
at the default panel and hold 77 chars at line type
(scale 2), while the sender names are grid-supplied,
uncapped text and run well past that. The tail that
clipped was the end of the very name the wearer
opened the detail to read. The messages below them
already wrap whole; STATUS is short. There is no
free row under either line to wrap onto. The
script-dialog and script-question FROM lines and
the profile URL line clip the same way and are
next. Group powers / script-question pick stay
passed over, and Asset Blacklist waits on Joe.

## What landed

- The lure detail's FROM line and the request
  detail's FROM line draw at step 267's
  `centredTextScale` fitted scale for the detail
  width from base type 2, capped at that scale's
  span width, the smaller glyphs vertically
  centred in the line's pitch. At the default
  panel a 139-char line fits whole at scale 1
  (154 held); a line of 77 chars or fewer draws
  exactly as before; a line longer than scale 1
  holds still clips to its prefix at the draw.
  The bright value colour is unchanged at either
  scale. The MESSAGE labels / wrapped lines,
  STATUS, titles, buttons and status lines are
  untouched.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 362 (10 checks, harness 4357
total; no older check re-pinned): the long lure
FROM tail drawing whole, a stepped-down FROM
staying left-aligned inside the detail, the short
lure FROM / MESSAGE label unchanged, a long
request FROM fitting whole while MESSAGE keeps
line type, the short request FROM / MESSAGE label
unchanged, both long lines stepping down while
STATUS keeps line type, a stepped-down line
keeping its bright colour, the half panel
clipping only at the scale-1 floor, a 139-char
line fitting whole at scale 1, and the 77/78-char
step-down boundary. The section lives in
tools/ProbeHarnessTeleportDetailRow.kt, compiled
beside ProbeHarness.kt by verify.sh, like sections
332–361 (the harness file class is at the JVM
class-size limit; sections 333–362 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — script-dialog and
script-question FROM lines and the profile URL
line still clip the same way; group powers /
script-question pick stay passed over.
