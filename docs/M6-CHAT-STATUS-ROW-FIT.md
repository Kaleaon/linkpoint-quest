# M6 step 311 — chat status / typing lines fit whole

Landed Dec 13, 2026. Remote:
a748d2636e8b6b07dbeaf28cd71c49258b96c2eb.

## Why this step

Survey first: steps 263–310 fitted the reader /
inventory / group / conversation titles, the group
title label, the inventory / group / profile /
teleport / area-search status lines, the notice-send
ATTACHED label, the list rows through the group-roles
rows, and the detail lines through the profile NAME /
PARTNER. The shared chat renderer's status and typing
lines still clipped to their prefix: status type holds
85 chars across the full 1024 px panel, while the
status embeds grid-supplied, uncapped names — the
leave arm names the group being left, the filter
status names the query — and the typing line names
the peer. The tail that clipped was the very name the
wearer was being asked about, in the chat, IM thread
and group session views alike, since all three render
through `renderChatPanelPixels`. There is no free row
under the status line to wrap onto. Group powers /
script-question pick stay passed over, and Asset
Blacklist waits on Joe.

## What landed

- The status line and the typing line draw at step
  267's `centredTextScale` fitted scale for the full
  panel width from base type 2, capped at that
  scale's span width, the smaller glyphs vertically
  centred on the status row — the shape the profile
  status already uses (step 273). A line of 85 chars
  or fewer draws exactly as before. At the default
  panel a 160-char line fits whole at scale 1 (170
  held); a line longer than scale 1 holds still
  clips to its prefix at the draw. The status, error
  and teal typing colours are unchanged at either
  scale, and a standing status still hides the typing
  line. Titles, log lines, composer and buttons are
  untouched.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 365 (10 checks, harness 4387
total; no older check re-pinned): the long status
tail drawing whole at the stepped-down scale, the
stepped-down status staying centred inside the
panel, the short status unchanged, a long error
status fitting whole in the error colour, the long
typing tail fitting whole in teal, the short typing
line unchanged, a standing status still hiding the
typing line, an empty status and typing line drawing
nothing, the half panel clipping only at the scale-1
floor, and the 160-char fit with the 85/86-char
step-down boundary. The section lives in
tools/ProbeHarnessChatStatusRow.kt, compiled beside
ProbeHarness.kt by verify.sh, like sections 332–364
(the harness file class is at the JVM class-size
limit; sections 333–365 ride one dispatcher call).
Fixed verify.sh exit 0 "M2 verify OK" (see the
session note for the run), warnings pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — the IM / group list
status lines and the other panels' status lines
still clip the same way; group powers /
script-question pick stay passed over.
