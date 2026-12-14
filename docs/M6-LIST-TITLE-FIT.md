# M6 step 336 — list titles fit whole

Landed Dec 14, 2026. Remote: fd4c6f3c.

## Why this step

Survey of the remaining `title.take(maxTitleChars)`
sites: sixteen list-panel titles — landmarks, the
move/copy and give pickers, membership, group
notices, teleport history, group members, group
roles, event / place / people / group search,
objects, area search, transactions and task
contents — still drew at fixed title type, clipped
to the 42 chars the row holds at the default
1024×512 panel. The filter query itself is not in
these titles; the match counts "(m/t)" and the
page "(p/n)" on the tail are, and both are
unbounded, so a large enough list clipped its own
page tail first — "TELEPORT HISTORY" plus its
counts passes 42 chars at six-digit counts, the
members/roles "(m/t OF total)" shape sooner.

Two surveyed sites were dropped, verified against
their title functions: saved accounts carries no
page part, so its title tops out at 38 chars even
at Int.MAX_VALUE counts and never clips; the
script-question title is short and fixed (passed
over, as before). The group-powers titles in the
roles panel stay passed over per STATE.

## What landed

- All sixteen titles now step down via
  `panelTitleScale` + `panelTitleMaxChars`
  (steps 263–265), the exact idiom the
  attachment-point picker title already uses. A
  title of 42 chars or fewer draws exactly as
  before; a longer one fits whole stepping down,
  clipping only at the 170-char scale-1 floor.
- The stale "clipped to the panel" comments now
  say the titles are fitted; the now-unused fixed
  title-scale declarations are gone where no other
  branch used them.
- No new state, no wire/trunk change, so no SEAM
  entry is owed.

## Verification

ProbeHarness section 390 (10 checks, harness 4637
total): the teleport-history and landmark title
tails standing whole at the stepped-down scale on
rendered panels, a short title unchanged at title
type, members/roles, search and picker/list
titles past 42 stepping down, the 42/43 boundary
with the 56/85/170 floors, saved accounts never
clipping, huge counts standing whole, and short
titles keeping title type. The section lives in
tools/ProbeHarnessListTitleFit.kt, compiled beside
ProbeHarness.kt by verify.sh, like sections
332–389.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — remaining
take(maxChars) sites are wrapped lines / short
fixed lines; group powers / script-question pick
stay passed over.
