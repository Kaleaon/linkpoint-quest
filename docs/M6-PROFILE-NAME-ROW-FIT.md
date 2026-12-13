# M6 step 310 — profile NAME / PARTNER lines fit whole

Landed Dec 13, 2026. Remote:
738edb01a27adbead28b24ce94af3f463beeee9b.

## Why this step

Survey first: steps 263–309 fitted the reader /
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
group-invite detail, teleport detail FROM,
script-dialog / script-question FROM and profile URL
lines. The profile NAME and PARTNER lines still
clipped to their prefix: the field rows narrow beside
the picture box to 776 px at the default panel and
hold 64 chars at line type (scale 2, a 768 px span),
while both names are grid-supplied, uncapped text and
run well past that. The tail that clipped was the end
of the very name the wearer opened the profile to
read — and for PARTNER, the name that is also the
jump to the partner's profile. BORN is a short grid
date and stays passed over; the ABOUT already wraps
whole. There is no free row under either line to wrap
onto. Group powers / script-question pick stay passed
over, and Asset Blacklist waits on Joe.

## What landed

- The NAME line and the PARTNER line draw at step
  267's `centredTextScale` fitted scale for the
  768 px field span from base type 2, capped at that
  scale's span width, the smaller glyphs vertically
  centred in the line's pitch. The PARTNER label and
  its teal name step down together over the whole
  line, so the jump colour survives the fit; a
  partnerless "PARTNER: -" keeps line type exactly
  as before. A line of 64 chars or fewer draws
  exactly as before. At the default panel a 120-char
  line fits whole at scale 1 (128 held); a line
  longer than scale 1 holds still clips to its
  prefix at the draw, never under the picture box.
  The bright value colour and the teal are unchanged
  at either scale. BORN, ABOUT, URL, titles, buttons
  and the status line are untouched.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 364 (10 checks, harness 4377
total; no older check re-pinned): the long NAME tail
drawing whole while BORN keeps line type, a
stepped-down NAME staying left-aligned inside the
field row, the short NAME / BORN unchanged, a long
PARTNER tail fitting whole in teal with its label,
the short PARTNER label / teal name unchanged, the
partnerless dash unchanged, a long NAME not stepping
the PARTNER row down with it, stepped-down lines
keeping their colours, the half panel clipping only
at the scale-1 floor, and the 120-char fit with the
64/65-char step-down boundary. The section lives in
tools/ProbeHarnessProfileNameRow.kt, compiled beside
ProbeHarness.kt by verify.sh, like sections 332–363
(the harness file class is at the JVM class-size
limit; sections 333–364 ride one dispatcher call).
Fixed verify.sh exit 0 "M2 verify OK" (see the
session note for the run), warnings pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: chat status /
typing lines fit whole, step 311
(docs/M6-CHAT-STATUS-ROW-FIT.md); group powers /
script-question pick stay passed over.
