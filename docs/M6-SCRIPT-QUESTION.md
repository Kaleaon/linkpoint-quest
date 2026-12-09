# M6 parity, step 30 — script permission requests (llRequestPermissions)

Landed Dec 6, 2026 — remote: fe731b7f5c109021d2e635234533b99e1b788a9c (UNVERIFIED-ON-DEVICE).

## Why this step

M6 step 29 built the script dialog view — the surface scripted
objects use to ask the wearer things. The other half of that
conversation is the permission request: llRequestPermissions
prompts (a vendor asking to debit L$, a dance ball asking to
animate the avatar, a pose stand asking to attach, a camera
script asking to track the camera). Without it a script can ask
and the wearer can never answer — the request arrives on the
circuit and dies unheard, and the script waits forever for a
run_time_permissions event that never fires. The vendored trunk
already decodes `Incoming.ScriptQuestion` (Low 188) and builds
`Messages.scriptAnswerYes` (Low 189); this step is the shell
half: the queue, the view, and the answer.

## The wire, as the base has it

The shape follows linkpoint-base's `PendingOffer
.ScriptPermissions` (base-seed `ViewerSession.onScriptQuestion`
/ `acceptOffer` / `declineOffer` + `ScriptPermission` in
`im/Offers.kt`) — the base is the authority here, and the
trunk's permission table is corrected by it (see below):

- A script permission request becomes a pending offer the
  shell presents for a grant/deny answer. A muted object's
  questions are suppressed like its dialogs (the base purges
  queued questions from a source the moment it is muted) —
  the Quest shell has no mute store yet, so that suppression
  is a later step, and the doc says so.
- A grant answers with ScriptAnswerYes carrying the full
  requested permission set — all-or-nothing, the base's rule
  (acceptOffer sends offer.questions whole). A
  per-permission picker now rides beside it (step 159,
  docs/M6-SCRIPT-QUESTION-PICK.md): the wearer grants a
  picked subset, and the grant still answers as one
  ScriptAnswerYes — only the mask differs.
- A denial answers with ScriptAnswerYes carrying NO
  permissions (`ScriptPermission.NONE`) — a reply, not
  silence. The script's run_time_permissions event fires with
  zero permissions, and the script knows it was refused
  instead of waiting forever. The base's declineOffer doc says
  exactly this, and the model here follows it: `denyFor`
  carries 0.
- The request's `questions` field is LSL's PERMISSION_*
  bit field: DEBIT 0x2, TAKE_CONTROLS 0x4, REMAP_CONTROLS
  0x8, TRIGGER_ANIMATION 0x10, ATTACH 0x20,
  RELEASE_OWNERSHIP 0x40, CHANGE_LINKS 0x80,
  CHANGE_JOINTS 0x100, CHANGE_PERMISSIONS 0x200,
  TRACK_CAMERA 0x400, CONTROL_CAMERA 0x800, TELEPORT 0x1000,
  SILENT_ESTATE_MANAGEMENT 0x4000, OVERRIDE_ANIMATIONS 0x8000,
  RETURN_OBJECTS 0x10000.

The trunk's `ScriptPermissionPrompt.permissionLabels`
(vendored `Models.kt`) is wrong in four places and is NOT
used here — the shell carries its own label table in
`ScriptQuestionEntry.permissionLabels`:

- 0x100 is labelled "Change Links" — that is Change Joints;
  Change Links is 0x80.
- 0x4000 is labelled "Override Animations" — that is Silent
  Estate Management; Override Animations is 0x8000.
- 0x8000 is labelled "Return Objects" — that is Override
  Animations; Return Objects is 0x10000.
- 0x8 (Remap Controls), 0x40 (Release Ownership), 0x80
  (Change Links), 0x200 (Change Permissions) and 0x10000
  (Return Objects) are omitted outright.

The trunk's labels are not corrected in the trunk (the
vendored files stay byte-identical to their pins); this doc
is the correction's home. A request with no recognised bit
reads as one fallback line naming the raw value ("Script
Permission (0x...)"), never as an empty list — the wearer
always sees what was asked.

One more trunk/base divergence, noted not used: the base's
`Incoming.ScriptQuestion` carries an `experienceId` (read
from the Experience block the template appends, tolerated
absent as zero); the vendored trunk's decode reads only the
five fields. The answer wire carries no experience id, so
nothing is lost — the shell works with the vendored shape.

## What landed

- New `app/linkpoint/quest/xr/VrScriptQuestion.kt` (pure
  Kotlin): `ScriptQuestionEntry` (task + item id, object
  name + owner as the grid sent them, the requested bit
  field, arrival sequence; `permissionLabels` is the
  corrected fifteen-bit LSL table in bit order, with the
  raw-value fallback; `asksDebit` flags the money
  permission); `ScriptQuestionAnswer` (task + item id, the
  granted bits — the full set for a grant, zero for a
  denial); `VrScriptQuestions` (the queue, oldest first,
  capped at eight — a ninth drops the oldest; `current` is
  the first arrival; `dismiss` removes by sequence, so two
  requests from the same object never remove each other;
  `grantFor` carries the full requested set, `denyFor`
  carries 0).
- New `app/linkpoint/quest/xr/VrScriptQuestionPanel.kt`
  (pure Kotlin): `ScriptQuestionPanelState` (the queue's
  current entry, hover, status);
  `ScriptQuestionPanelLayout` (the one definition the
  rasterizer draws and `hitAt` hit-tests: title at y 20,
  the FROM line at y 48, the REQUESTS label at y 76, the
  permission paragraph at y 104..300, GRANT / DENY on the
  offer detail's answer row at y 320..372, the status line
  at y 478); `renderScriptQuestionPanelPixels` (the FROM
  line naming the object plus its owner; the requested
  permissions as one comma-joined paragraph wrapped to the
  panel's width — seven lines at most, and fifteen labels
  fit in four — so a grant is never a blind tap; GRANT and
  DENY teal with a hover outline, like the offer view's
  ACCEPT / DECLINE). There is no IGNORE: a denial IS the
  answer, and the base has no local-only dismiss for a
  permission request — dismissing one without answering
  would leave the script waiting forever.
- `RegionConnect`: the `onScriptQuestion` listener + the
  `onMessage` dispatch arm + `answerScriptQuestion(answer)`
  (a reliable ScriptAnswerYes; false — and nothing sent —
  when not CONNECTED or with no circuit).
- `QuestVrActivity`: the `scriptQuestions` queue (volatile,
  the region scope's swap) + `questionOpen` (volatile) +
  `questionOpenedPanel` (whether the request summoned a
  hidden panel) + the status + the pixel cache; the pixels
  provider's question branch (after the dialog, before the
  offer view — while a dialog is up the question waits
  behind it, and shows when the dialog closes); the click
  dispatch's question branch after the dialog's (GRANT
  answers with the full set, DENY with none — each removing
  the request from the queue only after the send succeeds);
  the `onScriptQuestion` wiring (a request arriving opens
  the view and summons the panel when it was hidden); the
  flat status line's `questionLine()` (" — Permission:
  Vendor", plus "(2 waiting)" while more than one waits);
  `closeChatPanel` closing the question view with the panel;
  the fresh-login clear (an empty queue, a closed view).
  Answering the last queued request closes the view — and
  hides the panel again when the question opened it itself
  — through `closeQuestionViewIfEmpty`.

## Verification

- Full run (bare `bash .../verify.sh`, no redirect, no
  decoration): harness 1380/1380, 0 failures (10 new
  section-84 checks); Android compile clean; NDK compile clean
  (real + stub); host probe 5/5 + 4/4, session 23/23 + 25/25,
  swapchain 17/17 + 18/18, copy 22/22 + 23/23, frame 19/19 +
  20/20, sample 19/19 + 20/20, filament 13/13 + 19/19, quad
  36/36 + 37/37, face 18/18 + 19/19. (Verified Dec 6, 2026 —
  verify run 3, exit 0, "M2 verify OK"; the region-crossing
  timing flake from run 2 passed on this re-run.)

## Still owed

- First run on a Quest (a real llRequestPermissions from a
  scripted object, the grant firing run_time_permissions with
  the full set, the denial firing it with none, the view
  summoning from a hidden panel, the flat status line naming
  a waiting request).
- Muted objects' questions are suppressed (step 35): the
  `onScriptDialog` / `onScriptQuestion` listeners drop
  muted arrivals before enqueue. The step-30 doc's
  still-owed bullet here was stale — the suppression
  landed with the mute surface, not with a later step.
- A per-permission picker (grant some bits, deny others) is
  built (step 159, docs/M6-SCRIPT-QUESTION-PICK.md) — the
  grant stays all-or-nothing by default, and the picker
  grants a picked subset through the same ScriptAnswerYes.
- The queued questions are not persisted across a fresh
  login — by design (a new region is a new conversation), so
  a request that arrived before a teleport's re-enter is gone
  after it.
