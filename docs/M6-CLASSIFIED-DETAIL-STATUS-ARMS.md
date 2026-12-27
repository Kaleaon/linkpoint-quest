# M6 step 902 — classified-detail confirms mirror their status line

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 901's candidate: the same transient-status-arm family
in any remaining keep-on-refusal surface (any confirm
named by a line another surface's landing can write), for
state judging neither identity nor generation.

Surveyed thoroughly: every armed confirm / draft / mark
in `QuestVrActivity.kt` (the `*Armed` / `*Pending` /
`*Draft` fields and the arm value types), and every
direct refusal write to a status line. What already
stood, now pinned:

- **The classified detail's two confirms are a radio.**
  DELETE's pending mark and the edit draft drop each
  other on their own taps; PREV / NEXT, BACK, panel
  close, fresh login and a replaced detail drop both,
  and a teleport landing writing the detail line disarms
  them sparing a keyboard draft whose DONE re-names it
  (step 893). The delete arm was already consumed before
  its stale / NOT CONNECTED refusals, and the stale /
  ownership edit refusals already cleared the draft.
- **Composer- and picker-visible drafts stand.** The
  group-invite role picker (`rolesForName =
  pending.inviteeName`, step 900), the role create
  composer and powers editor (step 901), the friend-rights
  editor (its draft toggles under the friend's header),
  the group-notice composer (subject / body / attachment
  standing), the question pick picker (toggled rows), the
  chat / IM / group / dialog composers, and the inventory
  and task-contents destination pickers (step 896's
  contents rule) all retry named after a refused send —
  re-verified, left.
- **Answer surfaces carry no arm.** Offer / friend /
  lure / teleport-request / group-invite / notice-
  attachment answers and dialog / question answers are
  single taps on a visible detail whose buttons name
  themselves; a refused send leaves the detail standing.
  The chat-invite ACCEPT arm already drops on refusal
  (step 891). Join, eject, role-assign, title, picture,
  script, wear and mute taps likewise carry no standing
  confirm across their refusal line (steps 888–892 pins
  re-verified), and the trash-purge arm drops before its
  refusals.

The real set: the classified detail's edit draft. Its
panel state carries only `editDraftStanding`, never the
draft text, so the line DONE writes — TAP EDIT TO SEND —
is the sole naming of what the next EDIT tap sends. Yet
a valid draft's NOT CONNECTED send refusal kept the
draft lit while the refusal replaced that line, so once
the connection came back the next tap on the lit EDIT
fired a draft nothing on screen named. The keyboard-DONE
refusals (ownership, validation, NO DETAIL YET) likewise
kept the assembled draft lit under the refusal. The
step-372 keep-for-retry discipline is retired here, as
895–901 retired it surface by surface.

Deliberately left: the invalid-draft EDIT tap, which
re-opens the name keyboard on the draft itself — the
keyboard names what stands, and DONE re-names it — and
every composer- / picker-visible draft above.

## Fix

- `refuseClassifiedDetailConfirm(text)` — disarms both
  detail confirms whole (delete pending mark, edit draft
  with its keyboard drafts) before writing the refusal.
  Twelve sites route through it: the snapshot and
  teleport refusals, the delete stale / NOT CONNECTED /
  not-yours refusals, the edit stale / ownership /
  NOT CONNECTED / no-detail refusals, and the DONE
  refusals for both keyboards. A sendable DONE draft
  keeps its arm and the TAP EDIT TO SEND naming line
  stands.

## Verify

Harness section 956 (10 checks): the doc is referenced;
the helper disarms before writing; the edit send and
DONE refusals route through it while the naming line
stands; the delete / snapshot / teleport refusals route
through it; and the stood / left-by-design pins above
hold (radio, teleport-landing disarm, keyboard-visible
invalid-draft reopen, composer / picker visibility).
Whole verify.sh: harness + Android compile pass, native
127 expected (NDK gone).

Next: first Quest run (open your own classified, type a
new name and description, DONE, go offline, tap EDIT —
NOT CONNECTED, EDIT unlit, reconnect, tap EDIT —
keyboard fresh on the current name, nothing edits; type
a blank name, DONE through both keyboards — refusal,
EDIT unlit; arm DELETE, go offline, tap DELETE — NOT
CONNECTED, DELETE? unlit, next tap re-names; open the
notice composer, type a subject and body, go offline,
tap SEND — NOT CONNECTED, draft still in the composer,
reconnect, tap SEND — notice sends named).
Candidate: same transient family in any remaining
keep-on-refusal surface (any confirm named by a line
another surface's landing can write), for state judging
neither identity nor generation — the survey above
found none left outside the deliberately-left visible
drafts, so the next run should re-survey and otherwise
take the next genuinely workable M6 parity piece. Note
onPanelClick is at the JVM method limit — new inline
click logic needs helper extraction (prefer shrinking
it). Layer 2 still base-blocked.

## Landing

Landed Dec 27, 2026 as remote 8a4abdc64365944a830960d9fd25ec7f1c20f5f1 (tree 191e7218eab6d73889ca82edecaf0e9b982dcabb, verified local=remote). Whole verify.sh: run 1 SIGTERM-killed during harness compile; run 2 section 956 all 10 PASS, no FAIL, harness + Android compile passed (reached native), native 127 expected (NDK gone). UNVERIFIED-ON-DEVICE.
