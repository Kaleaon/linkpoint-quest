# M6 step 338 — uncapped list titles fit whole

Landed Dec 14, 2026. Remote: 574e680d.

## Why this step

Survey of the remaining fixed-scale text after step
337 fitted the detail titles: four list titles still
drew bare at fixed title type with no clip at all —
the friends list, the IM thread list, the group
session list and the muted list. Each sits over a
collection with no cap (the login buddy list, the
live thread and session maps, the grid-seeded mute
set), and each carries match counts "(m/t)" and a
page "(p/n)" on its tail, so a large enough tail ran
the centred title off both panel edges, losing its
head as well as its page.

Surveyed and dropped, verified against their
sources: the friend-request, group-invite, offer,
teleport-lure and teleport-request titles (their
logs each cap at 20 entries, nine rows a page, so
the longest title — "TELEPORT REQUESTS (20/20)
(3/3)" — tops out at 31 chars, well inside the
42-char row), and the sit state/confirmation lines
(fixed words plus a Long local id, 37/47 chars
inside their 56/85-char rows at value/label type).

## What landed

- The four titles now step down via
  `panelTitleScale` + `panelTitleMaxChars` (steps
  263–265), the exact idiom steps 336–337 used. A
  title of 42 chars or fewer draws exactly as
  before; a longer one fits whole stepping down,
  clipping only at the 170-char scale-1 floor.
- The now-unused fixed title-scale declarations
  are gone from the friends-list, group and IM
  panels (the muted panel's detail title still
  uses its own).
- No new state, no wire/trunk change, so no SEAM
  entry is owed.

## Verification

ProbeHarness section 392 (10 checks, harness 4657
total): the friends title tail standing whole at
the stepped-down scale on a rendered panel, a
short friends title unchanged at title type, the
IM / group / muted / friends titles stepping down,
the five capped-log titles and the sit lines
proven never to overflow, huge counts standing
whole, and the 42/43 boundary with the 56/85/170
floors. The section lives in
tools/ProbeHarnessUncappedListTitleFit.kt,
compiled beside ProbeHarness.kt by verify.sh,
like sections 332–391.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — remaining
take(maxChars) sites are wrapped lines / short
fixed lines; the capped-log titles and sit lines
are now proven bounded, not just passed over.
