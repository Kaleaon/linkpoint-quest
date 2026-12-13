# M6 step 309 — script-dialog / script-question FROM and profile URL lines fit whole

Landed Dec 13, 2026. Remote: (filled in by the
follow-up docs commit).

## Why this step

Survey first: steps 263–308 fitted the reader /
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
rows, and the role-detail NAME / TITLE, friend /
group-invite detail and teleport detail FROM lines.
The script-dialog FROM line, the script-question
FROM line and the profile URL line still clipped to
their prefix: all three areas are 927 px wide at the
default panel and hold 77 chars at line type
(scale 2), while the object / owner names and the
URL are grid-supplied, uncapped text and run well
past that. The tail that clipped was the end of the
very name or address the wearer opened the view to
read — on the script views, the identity behind a
dialog answer or a permission grant. The dialog
message, the REQUESTS paragraph and the profile
ABOUT already wrap whole. There is no free row
under any of the three lines to wrap onto. The
profile NAME / PARTNER lines clip the same way
(narrower beside the picture box) and are next;
BORN is a short grid date and stays passed over.
Group powers / script-question pick stay passed
over, and Asset Blacklist waits on Joe.

## What landed

- The script-dialog FROM line, the script-question
  FROM line (both modes share one draw, so the
  picker fits too) and the profile URL line draw at
  step 267's `centredTextScale` fitted scale for
  their 927 px width from base type 2, capped at
  that scale's span width. The URL's smaller glyphs
  are vertically centred in the line's pitch; the
  script FROM areas' y is the glyph top rather than
  a pitch top, so their smaller glyphs centre in
  the line's glyph box instead — either way a line
  of 77 chars or fewer draws exactly as before. At
  the default panel a 139-char line fits whole at
  scale 1 (154 held); a line longer than scale 1
  holds still clips to its prefix at the draw. The
  bright value colour is unchanged at either scale.
  The messages, REQUESTS paragraph, NAME / BORN /
  PARTNER / ABOUT lines, titles, buttons and status
  lines are untouched.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 363 (10 checks, harness 4367
total; no older check re-pinned): the long dialog
FROM tail drawing whole, a stepped-down FROM
staying left-aligned inside its area, the short
dialog FROM / message unchanged, a long question
FROM fitting whole while REQUESTS keeps line type,
the short question FROM / REQUESTS label unchanged,
a long profile URL fitting whole while NAME keeps
line type, the short URL unchanged, stepped-down
lines keeping their bright colour, the half panel
clipping only at the scale-1 floor, and the
139-char fit with the 77/78-char step-down
boundary. The section lives in
tools/ProbeHarnessScriptProfileDetailRow.kt,
compiled beside ProbeHarness.kt by verify.sh, like
sections 332–362 (the harness file class is at the
JVM class-size limit; sections 333–363 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — profile NAME /
PARTNER lines still clip the same way; group powers
/ script-question pick stay passed over.
