# M6 step 331 — create-role preview fits whole

Landed Dec 13, 2026. Remote: (filled in by the
follow-up docs commit).

## Why this step

Survey first: step 330 named the remaining
`take(maxChars)` sites mostly wrapped message lines
/ short fixed lines, to check each for a genuinely
overflowing grid- or user-supplied line. The
create-role composer's preview is one: the preview
area holds only 77 chars at line type at the
default panel (928 px), while the typed role name
may run to `ROLE_NAME_MAX_LENGTH` (254 bytes) and
the picked-power count rides after it
(`ROLE '<name>' - n POWER(S)`), so a long name
lost its tail — and the count with it — on the
very line that says what CREATE will make. There
is no free row under it to wrap onto — the CREATE
/ BACK answer row starts there. The blank-name
hint is a short fixed line; the script-dialog
button labels fit their 24-byte llDialog cap
inside the 25-char cell, and the detail labels
carry counts only. Group powers /
script-question pick stay passed over, and Asset
Blacklist waits on Joe.

## What landed

- The preview draws at step 267's
  `centredTextScale` fitted scale from base type 2
  over the 928 px preview span, capped at that
  scale's span width, the smaller glyphs
  vertically centred in the pitch: the shape the
  membership rows (step 330) already use. A
  preview of 77 chars or fewer (the blank-name
  hint included) draws exactly as before. At the
  default panel a 118-char preview (a 100-char
  name plus its count) fits whole at scale 1
  (154 held across the preview area); a preview
  longer than scale 1 holds still clips to its
  prefix at the draw, never past the preview
  area. The preview keeps the dim label colour at
  either scale. The name box, POWERS button,
  answer row and status line are untouched.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 385 (10 checks, harness 4587
total; no older check re-pinned): the long preview
tail drawing whole at the stepped-down scale,
staying inside the preview area, the short preview
unchanged, a long preview keeping its power
count, the blank-name hint keeping line type, a
real 154-char preview fitting whole, clipping
only at the scale-1 floor at the half panel, the
154-char fit with the 77/78 step-down boundaries,
the 77-char preview boundary keeping line type
while one more char steps down, and a preview
past the floor clipping to the same prefix. The
section lives in
tools/ProbeHarnessCreateRolePreviewRow.kt,
compiled beside ProbeHarness.kt by verify.sh, like
sections 332–384 (the harness file class is at the
JVM class-size limit; sections 333–385 ride one
dispatcher call). Fixed verify.sh (see the session
note for the run), warnings pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first; group powers /
script-question pick stay passed over.
