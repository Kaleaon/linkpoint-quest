# M6, step 35 — mute objects from script dialogs / permission requests (Dec 6, 2026)

Remote: eba83915f9d27d0bf076d2c983bd581070c754ba (tree 6cc92da0e40b3d30fd506291ea5447a615223fb0, parent b0ee21c32fbf05e140f1d88ca7b91a89f6e77c5e).

A spammy script goes quiet: the MUTE button on the
script dialog view and on the script permission view
mutes the object the current entry comes from — this
login's mute set, plus the grid's own record — and a
muted object's later dialogs and permission requests
never reach the queue at all. Muting from the
permission view denies the current request first (a
reply, not silence — the step-30 rule), so the script
hears the refusal before it goes quiet; muting from
the dialog view dismisses without answering (the
dialog ignore path — a dialog's silence is already an
answer the script can hear, since no listen event
fires).

## The wire

- `UpdateMuteListEntry` (Low 263): reliable, agent
  data + the muted id + the name + s32 muteType +
  u32 flags. The trunk builder
  (`Messages.updateMuteListEntry`) carries the mute
  type as a parameter (0 by-name, 1 resident, 2
  object, 3 group — its own table); the shell sends
  muteType 2 with the object's id and the name as the
  grid sent it, flags 0. The simulator keeps the
  record, so the mute stands on the flat viewer too
  and across logins.
- No new incoming message rides this step. The
  grid's list itself is fetched, not pushed: the
  simulator announces a new mute-list file with
  `MuteListUpdate` (Low 318) and answers
  `MuteListRequest` (Low 262) with one, and the file
  travels over the trunk's Xfer (`requestXfer`, Low
  156, `LL_PATH_CACHE`) — that fetch is the named
  follow-up, not this step.

No incoming message reports the mute list on login
either, so the local set starts empty on a fresh
login — the same rule as the gesture record (step
34) — until the seed fetch lands and re-seeds it
from the grid's list. A mute made on the flat viewer
does not suppress in VR until then; a mute made here
whose grid send failed is local-only for this login,
and the view's status says so ("NOT SYNCED"), never
silently.

## The model

`VrMute.kt` (pure Kotlin, no Android imports):

- `MUTE_TYPE_OBJECT = 2` (object — the trunk
  builder's muteType table).
- `VrMute` (an immutable value, `@Volatile` in the
  activity like the dialog and question queues):
  `mutedObjectIds`, `isMuted(id)`, `mute(id)`,
  `unmute(id)`. The set is a set: muting an
  already-muted object changes nothing, and
  unmuting one that was never muted changes nothing.
- The mute is by object id, never by name: two
  objects sharing a name are distinct mutes, and a
  rename never unmutes one. A dialog's object id is
  its `objectId`; a permission request's is its
  `taskId`.
- `VrScriptDialogs.withoutObject(objectId)` and
  `VrScriptQuestions.withoutObject(objectId)`: drop
  every queued entry from one object — the mute
  silences the entries the object already sent as
  well as the ones it would send next. Entries from
  other objects are untouched.

## The activity

- `mutedObjects` (`@Volatile`, the same discipline
  as the dialog and question queues): the region
  scope reads it, the loop thread writes it.
  Cleared on a fresh login — the record belongs to
  the login, like the worn set and the gesture
  record — and kept across a region crossing (it
  belongs to the account, not the region).
- The `onScriptDialog` / `onScriptQuestion`
  listeners drop a muted object's arrivals before
  they enqueue: no queue entry, no view opening, no
  status line.
- `muteDialog(entry)`: the object joins the set, its
  queued dialogs — and any queued permission
  requests from the same object — drop at once, and
  the grid records the mute through the region
  connect's `muteObject`. The dialog is dismissed
  without an answer. The local mute applies even
  when the grid send fails; then the status reads
  "MUTED <name> (NOT SYNCED)". A draft for the
  muted dialog dies with it.
- `muteQuestion(entry)`: the request is denied
  FIRST — `denyFor` through `answerScriptQuestion`
  — and only a successful denial mutes anything: a
  failed denial sends nothing and mutes nothing, so
  a mute can never swallow the refusal. Then the
  same mute steps as the dialog path (set, drops,
  grid send, status). Muting the last queued entry
  closes the view (and hides the panel again when
  the entry opened it itself); otherwise the next
  queued entry shows.
- `muteStatus` names the last object muted this
  login on the flat status line (" — Muted:
  <name>"), standing after the mute like the
  teleport line's last result, cleared on a fresh
  login.

## The panels

- `VrScriptDialogPanel.kt`: MUTE in the top row,
  left of IGNORE, the same size
  (`ScriptDialogPanelLayout.muteButton`); the hit is
  `ScriptDialogPanelHit.Mute`.
- `VrScriptQuestionPanel.kt`: MUTE in the same
  top-right rect (`ScriptQuestionPanelLayout
  .muteButton` is the dialog view's rect, so the
  wearer's hand finds the mute in the same place on
  both views); the hit is
  `ScriptQuestionPanelHit.Mute`. There is still no
  IGNORE on the permission view — a denial IS the
  answer — and MUTE denies before it mutes.

## What this step does not do

- No mute-list view: there is no way to unmute from
  VR yet — a mute made here stands on the grid
  until the flat viewer (or the follow-up list view)
  removes it. The view's status names the mute so
  the wearer knows what went quiet.
- No grid seed fetch (`MuteListRequest` → Xfer):
  the local set starts empty on a fresh login until
  that chunk lands.
- No muting of residents, groups, or by-name entries
  — only objects, only from the two script views.
  The wire carries the other types; the views do
  not offer them yet. (Residents landed later as
  step 53 — docs/M6-MUTE-RESIDENT.md — from the
  profile view, not from here.)
- No Layer 2 — a muted object's pose stream, if it
  ever speaks one, is not filtered here; the mute
  silences its dialogs and permission requests only.

## Verification

Host-verified by ProbeHarness section 89 (13 checks,
harness 1435 total): the mute type (2); the set
starting empty, muting one object and only it,
muting twice keeping one entry, unmuting removing
it and unmuting an absent id changing nothing;
`withoutObject` dropping every entry from one
object on both queues and changing nothing for an
absent object; the dialog layout hitting MUTE and
still hitting IGNORE, with the gap between them
missing; the question layout hitting MUTE with
GRANT / DENY still hitting; `muteObject` sending a
reliable UpdateMuteListEntry with agent / session,
the object id, the name, s32 muteType 2, u32 flags
0; nothing sent before connect; both renders
drawing MUTE teal in the top row.

Everything here is UNVERIFIED-ON-DEVICE until a real
Quest runs it.
