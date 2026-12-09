# M6, step 159 — a per-permission picker on the script question view (Dec 9, 2026)

Dec 9, 2026 (remote 3378b196). The script permission
view granted all-or-nothing: GRANT answered with the full
requested set, DENY with none, the base's rule (step 30).
A script asking for Debit L$ plus Track Camera plus
Teleport forced the wearer to take all three or refuse
the whole request — there was no way to grant the camera
and withhold the money. The step-30 doc named the finer
control as a later chunk. This step builds it, as a UI
over the existing verb: the wire already takes an
arbitrary s32 mask (`Messages.scriptAnswerYes` carries
whatever `questions` it is given), and the region
connect's `answerScriptQuestion` passes the answer
through unchanged, so a picked grant rides the same
reliable ScriptAnswerYes GRANT rides — only the mask
differs. No new wire, no trunk file changes, so no SEAM
entry is owed.

The draft seeds from the request's full set: opening the
picker starts from what GRANT would do, and the wearer
removes bits. Only named requested bits are toggleable;
an unnamed bit — a bit the LSL table does not name —
rides the draft untouched and reads as one dim line, so
the picker never silently drops a permission the grid
asked for, and never offers to toggle a bit it cannot
name. APPLY lights exactly while a picked subset stands:
nothing picked refuses with "NOTHING PICKED — USE
DENY", nothing withheld refuses with "NOTHING WITHHELD
— USE GRANT", and either refusal answers on the status
line and sends nothing. GRANT, DENY and MUTE keep their
step-30 / step-35 meanings exactly — the picker is a
fourth answer, not a replacement.

## What landed

- `VrScriptQuestion.kt`: the 15-bit
  `SCRIPT_PERMISSION_BITS` table in bit order (the same
  labels `permissionLabels` already drew, now one table
  instead of two lists — 0x0002 Debit L$, 0x0004 Take
  Controls, 0x0008 Remap Controls, 0x0010 Animate Avatar,
  0x0020 Attach to Avatar, 0x0040 Release Ownership,
  0x0080 Change Links, 0x0100 Change Joints, 0x0200
  Change Permissions, 0x0400 Track Camera, 0x0800 Control
  Camera, 0x1000 Teleport, 0x4000 Silent Estate
  Management, 0x8000 Override Animations, 0x10000 Return
  Objects) with `SCRIPT_PERMISSION_KNOWN_MASK` as its
  union, and `VrScriptQuestions.pickFor(entry, picked)`
  beside `grantFor` / `denyFor`. The picker model:
  `ScriptPermissionPickLine` (`Permission(bit, label,
  picked)` / `Unknown(bits)`), `unknownPermissionBits`
  (bits outside the table, ascending),
  `unknownPermissionBitsLabel` (runs collapsed —
  "UNKNOWN PERMISSIONS: BIT 21", "BITS 0, 13-15"),
  `permissionPickLines` (named requested bits in order
  plus one Unknown line), `questionPickPageCount` /
  `questionPickPageRows` (seven rows a page, clamped, the
  roles powers' shape), `pickToggle` (flips only a bit
  the request asked for), `pickedPermissionCount` /
  `requestedPermissionCount`, `pickApplyRefusal` /
  `pickApplyLit`, `questionPickTitle` ("PICK PERMISSIONS
  (n OF m)" plus the page past one), and
  `pickedGrantStatusLine` ("GRANTED n OF m").
- `VrScriptQuestionPanel.kt`: `ScriptQuestionPanelMode`
  (`ASK` / `PICK`) and `ScriptQuestionPanelState`
  gaining `mode`, `pickLines`, `pickLineCount`,
  `pickPage`, `pickPageCount`, `pickApplyLit`,
  `pickedCount`, `requestedCount`; `ScriptQuestionPanelHit.Pick`
  and `ScriptQuestionPickHit` (`Row(index)` / `Prev` /
  `Next` / `Back` / `Apply`). The layout puts PICK
  PERMISSIONS full width in the free band between the
  answer row (ending y 372) and the status line (y 478),
  APPLY on the roles `createButton` rect (y 340..384),
  and the picker's footer on the roles list footer rects
  (PREV / BACK / NEXT, y 392..436). In PICK mode the
  title reads the pick title, the FROM line still draws,
  and the requested bits draw as toggle rows in the
  paragraph's area — "[X] LABEL" bright for a picked
  permission, "[ ] LABEL" dim for an unpicked one, the
  unknown-bits line dim, "NO PERMISSIONS REQUESTED"
  centred when the request asked for nothing — with
  APPLY lit exactly while `pickApplyLit` and the footer
  end-dimmed. ASK mode is unchanged plus the PICK button.
- The activity (`QuestVrActivity.kt`):
  `questionPickOpen` / `questionPickPage` /
  `questionPickMask` / `questionPickSeq` (loop-thread
  only, beside `questionOpen`). The pixels provider
  re-seeds the draft when the current request changes
  (a new `seq` resets the mask to the new request's
  full set and the page to 0), so a pick never rides to
  the wrong object. The click dispatch splits by mode:
  in ASK, PICK opens the picker seeded from the
  request; in PICK, a row tap toggles only a named
  permission (an unknown-bits line is a read, never a
  pick), PREV / NEXT page, BACK returns to the request
  view with the draft standing, APPLY sends the picked
  subset. `answerQuestionPicked` mirrors
  `answerQuestion`: the refusal answers on the status
  line and sends nothing, a failed send ("NOT
  CONNECTED") leaves the draft standing, and the request
  leaves the queue only after the send succeeds — a
  failed send never reads as answered. Answering the
  last queued request closes the view; otherwise the
  next queued request shows, re-seeding the picker.
  The picker closes with the view on empty
  (`closeQuestionViewIfEmpty`), on the Exit-VR
  teardown, and on a fresh login. `muteQuestion` needs
  no reset: the pixels provider re-seeds to the next
  request. `closeChatPanel` does not touch the question
  layer — the question view is a layer that survives a
  chat-panel close by design, and the picker survives
  with it.

## What is NOT here

- A per-permission picker on any other view: the
  question view is the only place the grid asks for
  script permissions.
- Picking bits the request never asked for: the draft
  starts from the request's set and toggles only
  within it — an unrequested bit can never be granted
  by picking.
- First run on a Quest.

## Verification

ProbeHarness section 213 (14 checks, harness 2892
total): the lines in bit order with the draft's picks,
the toggle flipping only a requested bit, the unknown
bits riding the draft and reading as one line (with the
label collapsing runs), the refusal naming both ends
and lit following it, the counts and title naming the
subset, the paging (fifteen named bits plus bits 0 and
13 unnamed: sixteen lines, three pages of 7 / 7 / 2,
clamped), `pickFor` carrying the picked mask, the wire
(a picked mask building a reliable ScriptAnswerYes
with the s32 reading it back), the layout (PICK in the
free band with GRANT and DENY still hitting, the pick
rows / APPLY / footer hitting, the gaps and a bad UV
missing), and the renders (PICK PERMISSIONS teal in
the free band, a picked row bright and an unpicked row
dim, APPLY dimmed while the draft is whole and lit on
a subset — probed at the button's left edge, clear of
the centred label — and NO PERMISSIONS REQUESTED for a
zero request). The first verify run caught two check
errors only: the paging check counted fifteen lines
where the full mask carries sixteen (the two unnamed
bits ride one line), and the APPLY probe sat on the
centred label instead of the fill — both fixed in the
checks, the source untouched. The same first run also
failed the pre-existing TeleportFinish event-queue
check, which passed on the re-run with no change to
that code — a timing flake under load (the check polls
up to 5 s for the re-entry; the VM was loaded), not a
regression. The Android compile + NDK compile + host
probes + M2 verify ride `verify.sh`, as usual (exit 0,
"M2 verify OK"). First run on a Quest is still owed.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — a script's permission request is no longer
take-it-or-leave-it; the next genuinely workable M6
piece is the next run's call.
