# M6 step 337 — detail titles + BORN fit whole

Landed Dec 14, 2026. Remote: 350b6a15.

## Why this step

Survey of the remaining fixed-scale text after step
336 fitted the sixteen clipped list titles: three
count titles still drew bare at fixed title type
with no clip at all — the radar title, the
script-dialog title and the group-notice detail
title. Each carries unbounded match counts "(m/t)"
and a page "(p/n)" on its tail (residents on the
radar; wrapped message/body lines for the dialog
and the notice, both grid text of any length), so
a large enough tail ran the centred title off
both panel edges, losing its head as well as its
page. The profile BORN line still prefix-clipped
at fixed line type: the born-on string is
grid-supplied and uncapped on the wire exactly
like the NAME / PARTNER lines fitted in step 310,
so a long one lost its tail on the very profile
opened to read it.

Surveyed and dropped, verified against their
sources: the group-powers titles in the roles
panel (the named count is bounded by the
47-power catalogue, so the title tops out at 17
chars, well inside the 42-char row), the fixed
"CREATE ROLE" title (11 chars), the
script-question pick title (both counts bounded
by the 15-bit permission table, topping out at
33 chars), the attachment-picker row labels
(fixed point names inside the 77-char row), and
the profile PARTNER line (already fitted in
step 310).

## What landed

- The radar, script-dialog and notice-detail
  titles now step down via `panelTitleScale` +
  `panelTitleMaxChars` (steps 263–265), the exact
  idiom step 336 used. A title of 42 chars or
  fewer draws exactly as before; a longer one
  fits whole stepping down, clipping only at the
  170-char scale-1 floor.
- The BORN line steps down via `centredTextScale`
  over the same 768 px field span NAME / PARTNER
  use, vertically centred in its pitch; a line
  inside the 64-char row draws exactly as
  before, a longer one fits whole to 128 at
  scale 1 and clips only at that floor.
- The now-unused fixed title-scale declarations
  are gone from the three title panels.
- No new state, no wire/trunk change, so no SEAM
  entry is owed.

## Verification

ProbeHarness section 391 (10 checks, harness 4647
total): the radar title tail standing whole at
the stepped-down scale on a rendered panel, a
short radar title unchanged at title type, the
script-dialog and notice-detail titles stepping
down, a long BORN line standing whole and a
short one unchanged on rendered profiles, group
powers and script-question pick proven never to
overflow, huge counts standing whole, and the
42/43 boundary with the 56/85/170 floors. The
section lives in tools/ProbeHarnessDetailTitleFit.kt,
compiled beside ProbeHarness.kt by verify.sh,
like sections 332–390.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — remaining
take(maxChars) sites are wrapped lines / short
fixed lines; group powers / script-question pick
are now proven bounded, not just passed over.
