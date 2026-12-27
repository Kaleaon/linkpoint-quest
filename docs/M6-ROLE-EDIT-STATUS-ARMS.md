# M6 step 901 — role-detail confirms mirror their status line

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 900's candidate: the same transient-status-arm family
in the remaining keep-on-refusal surfaces — the role-edit
(rename / description / title) and membership create /
powers drafts in their own detail / sub-views, and any
confirm named by a line another surface's landing can
write, for state judging neither identity nor generation.

What already stood, now pinned:

- **The four detail confirms are a radio.** DELETE's
  pending mark and the RENAME / DESCRIPTION / TITLE drafts
  latch one at a time (step 892); FILTER, the powers
  excursion, BACK, row taps, panel close, fresh login and
  the COULD NOT LOAD landing drop them, sparing a standing
  keyboard draft whose DONE re-names it. The Everyone
  refusals in the detail already disarmed before writing.
- **The create composer stands.** Its state carries the
  typed name and picked powers mask, CREATE lights only
  while the draft validates, and a refused CREATE (or a
  refused DONE) leaves the composer open with the draft
  visible — the retry is named by the composer itself.
  The create-list refusal on the list view already
  disarmed before writing.
- **The powers editor stands.** Its state carries the open
  role and the draft mask as toggled rows, APPLY lights
  only while the draft differs, and a refused APPLY leaves
  the editor open — the retry is named by the visible
  toggles under the role's header.
- **The invite picker stands** (step 900's pin):
  `rolesForName = pending.inviteeName` names a refused
  invite send's retry.

The real set: the role detail itself. Its state carries
only the buttons' light (`renameLit` / `descriptionLit` /
`titleLit`), never the draft text, so the line DONE writes
— APPLY RENAME TO …, APPLY DESCRIPTION TO …, CLEAR TITLE
— is the sole naming of what the next tap sends. Every
refused send kept the draft lit while the refusal replaced
that line: rename, description and title validation and
NOT CONNECTED, so once the connection came back the next
tap on the lit button fired a draft nothing on screen
named. The keyboard-DONE refusals (ROLE NO LONGER HERE,
validation) kept the draft too, and the delete validation
refusal kept its pending mark under the refusal line.
Steps 892 kept these lit on the theory that the refusal
line names the retry; it names neither draft nor target,
so that discipline is retired here, as 895–900 retired it
surface by surface.

Deliberately left: the create composer and powers editor
above, whose drafts are genuinely visible in their own
sub-views, and the picker-named invite send.

## Fix

- `refuseRolesConfirm(text)` — disarms the four detail
  confirms whole (delete pending mark, the three drafts
  with their role ids) before writing the refusal. The
  rename / description / title send refusals (validation
  and NOT CONNECTED) and the delete refusals route
  through it: eight sites.
- `finishRoleEditDone(keep, gone, refusal, naming)` — DONE
  on the three role-edit keyboards: a gone role or a
  refused draft disarms whole under its refusal; a
  sendable draft keeps only its own arm and the APPLY /
  CLEAR naming line stands. The DONE handlers shrink
  inside the click handler, which sits at the JVM method
  limit (step 894).

## Verify

Harness section 955 (10 checks): the doc is referenced;
the helper disarms before writing; the rename /
description / title / delete send refusals route through
it; the DONE refusals route through the finisher while
the naming lines stand; and the stood / left-by-design
pins above hold (radio, Everyone refusals, composer and
powers-editor visibility, picker naming).
Whole verify.sh: harness + Android compile pass, native
127 expected (NDK gone).

Next: first Quest run (open a role, type a rename, DONE,
go offline, tap RENAME — NOT CONNECTED, RENAME unlit,
reconnect, tap RENAME — keyboard fresh on the current
name, nothing renames; same for DESCRIPTION and TITLE;
arm DELETE, go offline, tap DELETE — NOT CONNECTED,
DELETE? unlit, next tap re-names; open the create
composer, type a name, go offline, tap CREATE — NOT
CONNECTED, name still in the composer, reconnect, tap
CREATE — role created named; toggle powers in the editor,
go offline, APPLY — NOT CONNECTED, toggles still showing,
reconnect, APPLY — powers set named).
Candidate: same transient family in any remaining
keep-on-refusal surface (any confirm named by a line
another surface's landing can write), for state judging
neither identity nor generation. Note onPanelClick is at
the JVM method limit — new inline click logic needs
helper extraction (prefer shrinking it). Layer 2 still
base-blocked.

## Landing

Landed Dec 27, 2026 as remote e93b051c9db7ac2649d6ed750990c17b1a14ab89 (tree 98006aabebf98f5fb9f3702a19ea97bbd3a441c9, verified local=remote). Whole verify.sh: one run, section 955 all 10 PASS, no FAIL, harness + Android compile passed (reached native), native 127 expected (NDK gone). Recovered from the timed-out prior run uncommitted, audited, no restart. UNVERIFIED-ON-DEVICE.
