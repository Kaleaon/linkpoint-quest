# M6 step 325 — group-search / group-notice-send status lines fit whole

Landed Dec 13, 2026. Remote:
7c2b474768a196f2ab77c736d6076b5c662c243d.

## Why this step

Survey first: step 324 fitted the script /
task-contents status lines and named
texture-preview / group-search next.
Texture-preview is passed over — its statuses are
short fixed strings only ("COULD NOT LOAD", "NO
ASSET ID", "NOT CONNECTED", "NO GETTEXTURE
CAPABILITY"; the snapshot preview sharing the
panel is the same), so nothing there can clip.
Group-search and group-notice-send both still
clipped to their prefix: each quotes the typed
filter query (up to 63 chars) with the matched /
listed counts — and group-search's join statuses
name the group — so a long query's counts tail
clipped at the 85 chars status type holds at the
default panel. There is no free row under either
line to wrap onto. Friend-rights is likewise
passed over (short fixed statuses only); group
powers / script-question pick stay passed over,
and Asset Blacklist waits on Joe.

## What landed

- Both status lines draw at step 267's
  `centredTextScale` fitted scale from base type 2
  over the full panel width, capped at that
  scale's span width, the smaller glyphs
  vertically centred on the status row: the shape
  the script / task-contents statuses (step 324)
  already use. A status of 85 chars or fewer draws
  exactly as before. At the default panel a
  100-char status fits whole at scale 1 (170 held
  across the panel); a status longer than scale 1
  holds still clips to its prefix at the draw. The
  status / error colours are unchanged at either
  scale. Titles, rows and buttons are untouched.
  Both files keep their `max` import (the title /
  field caps still use it).
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 379 (10 checks, harness 4527
total; no older check re-pinned): the long
group-search status tail drawing whole at the
stepped-down scale, the stepped-down status
staying centred inside the panel, the short status
unchanged, a real 63-char-query group-search
filter status fitting whole, the same four for the
group-notice-send status (a real 63-char-query
notice-preview filter status), both lines clipping
only at the scale-1 floor at the half panel, and
the 100-char fits with the 85/86 step-down
boundaries. The section lives in
tools/ProbeHarnessGroupSearchNoticeSendStatusRow.kt,
compiled beside ProbeHarness.kt by verify.sh, like
sections 332–378 (the harness file class is at the
JVM class-size limit; sections 333–379 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — the other panels'
clipped lines still clip the same way
(saved-accounts / teleport-history statuses among
them; texture-preview / friend-rights / sit / pay /
people-search / capture passed over short); group
powers / script-question pick stay passed over.
