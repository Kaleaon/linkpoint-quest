# M6 step 334 — the last seven status lines fit whole

Landed Dec 13, 2026. Remote: 5004c3ee.

## Why this step

Survey of the remaining `take(maxChars)` sites: the
wrapped message/detail lines are fine, but seven
panels still clipped their bottom status line to its
85-char prefix at the default 1024×512 panel —
capture settings, sound settings, friend rights,
object pay, people search, sit and texture preview —
while every other panel's status already steps down
(steps 311–325; the login form wraps, step 262).
Statuses naming grid text can run past 85 (the pay
line names the object being paid, the people-search
filter status names the typed query and its counts),
so the tail — the part that says who or how many —
was lost.

## What landed

- All seven status lines now step down via
  `centredTextScale` from base type 2 over the full
  panel width, capped at that scale's span and
  vertically centred on the status row — the exact
  idiom the other panels already use. A status of
  85 chars or fewer draws exactly as before; a
  longer one fits whole to the 170-char scale-1
  floor and clips only past that.
- The five renderer docstrings that still said the
  status clips to its centred prefix now say it
  steps down.
- No new state, no wire/trunk change, so no SEAM
  entry is owed.

## Verification

ProbeHarness section 388 (10 checks, harness 4617
total): a 120-char status tail standing whole at
the stepped-down scale on each of the seven panels,
a short status unchanged at status type, a long
error status keeping the error colour, and the
85/86 boundary with the 170-char floor. The section
lives in tools/ProbeHarnessLastStatusFit.kt,
compiled beside ProbeHarness.kt by verify.sh, like
sections 332–387.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — no status line
clips any more; group powers / script-question
pick stay passed over.
