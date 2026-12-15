# M6 — classified edit (step 372)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

`Messages.classifiedInfoUpdate`
(ClassifiedInfoUpdate) sat vendored with no
caller. The classified detail view (steps
359–364) could read a classified, teleport to
it, picture its snapshot and delete our own
listing, but the wearer could not edit their
own listing's name or description — the flat
viewer's classified editor had no VR twin.

No new wire, no trunk change, no SEAM entry:
the builder was already vendored, and
`AvatarClassifiedDetail` already carries every
field the update needs.

## What landed

- `VrClassifiedEdit.kt` (pure): the delete's
  ownership proof under the edit's own name
  (`classifiedEditRefusal` — NO DETAIL YET /
  OWN ID UNKNOWN / NOT YOUR CLASSIFIED, in that
  order), the standing draft
  (`ClassifiedEditDraft`: classified id + name +
  description as typed), applied forms (trimmed,
  capped 254 name — the builder's Variable 1
  cap — and 1024 description; the builder trims
  the Variable 2 description to 4096, but that
  is not a VR-keyboard draft, so the draft caps
  at 1024 as typed and a longer standing
  description echoes back truncated on a send,
  which the unchanged check reads as a change),
  validation (NAME BLANK refuses — blank never
  clears a classified's name; a blank
  description clears; both unchanged refuse as
  CLASSIFIED UNCHANGED rather than sending a
  no-op, caps applied before the comparison),
  the stale check, and the status lines (TYPE
  THE NEW NAME, TYPE THE DESCRIPTION, TAP EDIT
  TO SEND, EDIT SENT - GRID DECIDES — never
  EDITED).
- Panel: the detail band quarters
  TELEPORT / SNAPSHOT / EDIT / DELETE (the
  membership band's quarter fractions, the
  thirds' gaps, footer unmoved). EDIT draws
  dimmed unless the record is our own listing,
  lit while a draft stands for it. The step-364
  harness geometry checks read quarters now.
- `RegionConnect.updateClassified(detail, name,
  description)`: a reliable ClassifiedInfoUpdate
  echoing the whole standing record back
  unchanged apart from name and description —
  category, parcel, parent estate, snapshot,
  global position, flags and the price for
  listing exactly as the grid sent them, the
  price echoed as-is, never a new price. False
  when not CONNECTED or with no circuit; the
  caller owns the ownership proof.
- Activity: EDIT with no draft standing refuses
  by name or opens the VR keyboard on the new
  `LoginFormField.CLASSIFIED_NAME`, prefilled
  with the standing name; DONE chains (the pay
  amount's chain shape) to
  `CLASSIFIED_DESCRIPTION`, prefilled with the
  standing description; DONE there leaves the
  draft standing lit with TAP EDIT TO SEND, or
  the validation refusal named and the draft
  kept. The EDIT tap then re-checks ownership
  and the draft — an invalid draft reopens the
  name keyboard on it (the step-367 discipline),
  a valid one sends send-first, clears on send,
  keeps the draft on NOT CONNECTED, and a draft
  over a replaced detail refuses CLASSIFIED
  CHANGED - REFRESH FIRST and clears. The draft
  clears on page change, TELEPORT, SNAPSHOT,
  DELETE, BACK, panel close and fresh login
  (`clearClassifiedDetail` / `openClassifiedDetail`);
  a DELETE tap drops the draft and an EDIT tap
  drops the delete arm. Both fields are wired
  everywhere OBJECT_NAME / OBJECT_DESCRIPTION
  are: value/cursor reads, keyboard edit (capped
  as typed) and DONE branches, zero rect and
  outside the form fields, labels NAME / DESC,
  the form-tap exhaustive branch. The detail's
  click dispatch moved to
  `handleClassifiedDetailClick` and the DONE /
  keyboard-edit work to helpers, keeping
  `onPanelClick` off the method-size limit it
  hit at step 367.

Honest limits: only name and description edit —
category, snapshot, parcel and price echo as
sent and have no VR surface here. No local echo
rewrites the record; the grid arbitrates and a
fresh detail ask re-reads the truth.

## Verification

Harness section 426
(`tools/ProbeHarnessClassifiedEdit.kt`), 12
checks: refusals named + own listing may edit,
refusal order, blank name, both unchanged,
description-clear allowed, single-field
changes, caps/trim, past-cap unchanged, stale
draft, band quarters order/no-overlap/footer,
lit/dim/unavailable rendering + label fit,
zero-rect fields + honest lines. 5038 total
expected.

## Landing

Step 372 landed on GitHub main as
`20359fd36c87c9652aea8c5bc49dc58f87d94f1a` (tree
`6f0ceb797bf3336d4026e9cf51a5d1f7485d3649`, verified
against the local tree). Verify: one run, exit 0,
"M2 verify OK", all 12 new checks PASS, 5038 total.
UNVERIFIED-ON-DEVICE.
