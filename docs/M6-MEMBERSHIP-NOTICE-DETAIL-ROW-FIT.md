# M6 step 327 — membership / group-notice detail lines fit whole

Landed Dec 13, 2026. Remote:
9ba00bdc56f747cbc7221267bbde400d464f634e.

## Why this step

Survey first: step 326 finished the clipped-status
series, and the capture-settings / audio-settings
status lines are short fixed strings only (checked
every assignment — the longest is "NO HEAD TRACKING
YET" / "VIDEO - NOT PLAYED"), so nothing there can
clip; sit / pay / people-search / texture-preview /
friend-rights stay passed over the same way. The
next genuinely overflowing lines are detail lines,
not statuses: the membership detail's NAME line and
the group-notice header's SUBJECT / FROM /
ATTACHMENT lines still clipped to their prefix.
Each names grid-supplied, uncapped text, while the
detail area holds only 77 chars at line type at the
default panel, so a long group name, subject,
sender or attachment name lost its tail on the very
detail the wearer opened to read it. There is no
free row under either header to wrap onto — the
membership buttons and the notice body start there.
Group powers / script-question pick stay passed
over, and Asset Blacklist waits on Joe.

## What landed

- Those four lines draw at step 267's
  `centredTextScale` fitted scale from base type 2
  over the 928 px detail width, capped at that
  scale's span width, the smaller glyphs
  vertically centred in the line pitch: the shape
  the friend detail's FROM line (step 307) already
  uses. A line of 77 chars or fewer draws exactly
  as before. At the default panel a 100-char line
  fits whole at scale 1 (154 held across the
  detail area); a line longer than scale 1 holds
  still clips to its prefix at the draw. The
  membership ID / SESSION / ACTIVE lines, the
  notice DATE line and the wrapped notice body
  keep line type untouched. Titles, rows and
  buttons are untouched.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 381 (10 checks, harness 4547
total; no older check re-pinned): the long
membership NAME tail drawing whole at the
stepped-down scale, the stepped-down NAME staying
inside the detail area, the short NAME unchanged, a
real 100-char NAME line fitting whole, the long
group-notice SUBJECT / FROM / ATTACHMENT tails
drawing whole, the short header unchanged, both
details clipping only at the scale-1 floor at the
half panel, and the 100-char fits with the 77/78
step-down boundaries. The section lives in
tools/ProbeHarnessMembershipNoticeDetailRow.kt,
compiled beside ProbeHarness.kt by verify.sh, like
sections 332–380 (the harness file class is at the
JVM class-size limit; sections 333–381 ride one
dispatcher call). Fixed verify.sh exit 0 "M2 verify
OK" (see the session note for the run), warnings
pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — the object
inspector's NAME / OWNER / GROUP detail lines clip
the same way; group powers / script-question pick
stay passed over.
