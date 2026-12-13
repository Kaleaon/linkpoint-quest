# M6 step 306 — role-detail NAME / TITLE lines fit whole

Landed Dec 13, 2026. Remote: (filled in by the
follow-up docs commit).

## Why this step

Survey first: steps 263–305 fitted the reader /
inventory / group / conversation titles, the group
title label, the inventory / group / profile /
teleport / area-search status lines, the notice-send
ATTACHED label, and the inventory, friend-list,
transactions, group-notices, objects, group-members,
area-search, task-contents, offer, friend-request,
IM, group, teleport-lure, group-invite, event-search,
group-search, place-search, people-search, landmark,
mute-list, teleport-history, move-folder,
give-recipient, group-title, friend-rights,
teleport-request, saved-accounts and group-roles
rows. The role detail's NAME / TITLE lines still
clipped to their prefix: the detail area is 927 px
wide at the default panel and holds 77 chars at
line type (scale 2), while "NAME: <name>" and
"TITLE: <title>" carry grid-supplied, uncapped text
and run well past that. The tail that clipped was
the end of the very name / title the wearer opened
the detail to read. The description below them
already wraps whole; MEMBERS is a short count.
There is no free row under either line to wrap
onto. Group powers / script-question pick stay
passed over, and Asset Blacklist waits on Joe.

## What landed

- Each of the detail's NAME / TITLE lines draws at
  step 267's `centredTextScale` fitted scale for
  the detail width from base type 2, capped at
  that scale's span width, the smaller glyphs
  vertically centred in the line's pitch. At the
  default panel a 139-char line fits whole at
  scale 1 (154 held); a line of 77 chars or fewer
  draws exactly as before; a line longer than
  scale 1 holds still clips to its prefix at the
  draw. The bright value colour is unchanged at
  either scale. The DESCRIPTION label / wrapped
  lines, MEMBERS, title, buttons and status line
  are untouched.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 360 (10 checks, harness 4337
total; no older check re-pinned): the long NAME
tail drawing whole, a stepped-down NAME staying
left-aligned inside the detail, the short NAME /
TITLE unchanged, the NAME tail drawing whole
against a shorter twin, a long TITLE fitting whole
while a short NAME keeps line type, both long
lines stepping down while DESCRIPTION / MEMBERS
keep line type, a stepped-down line keeping its
bright colour, the half panel clipping only at the
scale-1 floor, a 139-char line fitting whole at
scale 1, and the 77/78-char step-down boundary.
The section lives in
tools/ProbeHarnessGroupRoleDetailRow.kt, compiled
beside ProbeHarness.kt by verify.sh, like sections
332–359 (the harness file class is at the JVM
class-size limit; sections 333–360 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — friend-request
detail FROM and group-invite detail GROUP / FROM
lines still clip the same way; group powers /
script-question pick stay passed over.
