# M6, step 114 — the chat-panel views go with the panel on Exit VR (Dec 8, 2026)

Landed Dec 8, 2026 (remote `144273f1d6bfd58d7df2b17841358762e8b14199`). Still UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

Step 113 closed the profile view's hole and named the gap
itself: the other sub-views' flags still survived Exit VR.
The teardown reset the views and the drafts, but it did so
by duplicating only part of `closeChatPanel`'s list — so the
dialog, question, inspector, offer, friend, friends-list,
group-invite, inventory, lure and picker views rode out the
teardown un-closed, and a standing draft or status could
fire by surprise on re-entry, the same hole step 113 closed
for the profile. This step closes the whole family at the
one site, by removing the duplication instead of extending
it.

## What landed

- The teardown (`QuestVrActivity.kt`, `onVrClicked`) now
  calls `closeChatPanel()` instead of duplicating its list:
  chat, radar, IM, group, offer, friend, friends list
  (with the remove, rights and add arms), profile (with its
  whole arm family and both picture pickers), inspector
  (with the buy arm), dialog, question, inventory (with its
  move / copy / give folder pickers and the point picker),
  teleport, lure view, group-invite, landmark, sit — all
  close on Exit VR, and a view added to `closeChatPanel`
  closes on Exit VR with it, so the two sites can never
  drift again. The panel controller is already null at
  that point, so `closeChatPanel`'s `hide()` is a no-op,
  and its typing stop + keyboard reset are the step-78
  teardown lines. The teardown's own extras stand beside
  the call: the capture view, the radar range, the chat /
  IM / group drafts and statuses, the teleport form, the
  landmark page / status / loading, the history picker,
  the sit pose, the copy pipeline.
- The drafts and statuses `closeChatPanel` keeps across a
  panel close die here too, because Exit VR ends the
  session where a panel close does not: the dialog draft
  (`dialogDraft` / `dialogCursor` — unsent text from the
  old VR session) and the dialog, question, offer and
  friend statuses (each naming a send that already landed
  or failed, with its error flag). The queues stand — a
  pending dialog is still pending, and a new arrival
  re-opens the view — and a sent answer, payment,
  purchase or object payment is untouched (its
  confirmation still lands on the flat status line).
- The `closeChatPanel` doc carries the Exit VR note now
  (M6 step 114).

## What is NOT here

- The views neither the teardown nor `closeChatPanel`
  closes still survive Exit VR: the object-pay view
  (`payObjectOpen`, step 109), the group-notice view, the
  notice composer and its attachment picker, the
  group-members view, the group-roles views (list, powers
  view, powers editor, role create + picker), the
  membership list view, and the mute-list view — with the
  group-pay arm on the membership detail and the object-pay
  arm on the inspector. Each needs its own close block
  first (the chat-panel family had one; these do not yet),
  so each is a named later chunk, view by view, in this
  step's shape.
- The group mask on the inspector stays unrendered — no
  free band left — and a manual refresh while our own
  profile is open stays a later chunk's layout decision.
- The -2 preset discrepancy: the grid's actual bytes for
  an unset price are unverified — a live-grid check
  settles it.
- Request a teleport / follow from a radar row: later
  chunks on evidence of the wire.

## Verification

ProbeHarness section 168 (2 checks, harness 2357 total):
the teardown assignments are activity code, so the
harness pins the state they must leave — a textbox dialog
with a draft shows the draft in its composer (VALUE_TEXT
in the composer box, no LABEL_TEXT hint), and the same
dialog with the draft cleared reads TAP TO TYPE in
LABEL_TEXT like one never typed into; a set status shows
on the status line of the dialog, question, offer and
friend views (STATUS_TEXT in the y 470..492 band), and a
cleared one shows nothing there, like a view that never
reported. First run on a Quest still owed.
