# M6 — edit our own object's description from VR (step 368)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Step 367's survey left 37 vendored `Messages` builders
never called by this shell; its named natural sibling was
`Messages.objectDescription` (ObjectDescription, Low 108)
— vendored whole, with no caller here. The inspector
showed the DESCRIPTION rows read-only (paged and filtered
since step 250): the wearer could rename an own object
but not describe it, the flat viewer's build-floater
description field.

No new wire, no trunk change, no SEAM entry: the builder
was already vendored.

## Blank semantics

Unlike the name, a blank description is a legitimate
state, and clearing is a real edit. Evidence: the panel
already draws a blank description as "DESCRIPTION: -"
with no lines under it, and the trunk's
`ViewerSession.renameObject` skips a blank name
(`if (cleanName.isNotEmpty())`) but sends the description
unconditionally, trimmed and capped at 127 — blank
included. So a blank draft clears; it refuses only as
unchanged when the standing description is already blank.
The cap is the builder's 127.

## What landed

- Pure model `VrObjectDescriptionEdit.kt`: own-only
  visibility (the take's rule, shared with RENAME),
  refusals in field order — `NO OBJECT YET` / `OWN ID
  UNKNOWN` / `NOT YOUR OBJECT` — the applied description
  (trimmed, capped at the builder's 127), draft
  validation (`DESCRIPTION UNCHANGED` only, trim and cap
  included; blank clears), and the type/apply/sent lines
  (a blank draft's apply line names the clear:
  `TAP EDIT - (CLEAR)`).
- Inspector: EDIT on the DESCRIPTION label band right of
  NEXT — the band's one free span (x 836..976 at 1024
  wide; NEXT ends x 812, a 24 px gap; ends at the rows'
  right edge) — so no rect moves; the title row is full
  since RENAME. Drawn only for an object the wearer
  owns; lit while a draft stands on it; the label stays
  plain "EDIT".
- The rename's shape: the first tap arms it and opens
  the VR keyboard on the new `OBJECT_DESCRIPTION` field
  (no form rect, label DESC, distinct from OBJECT_NAME
  and the description FILTER field), prefilled with the
  standing description, draft capped at 127 as typed;
  DONE returns with the draft standing and the status
  naming the edit to apply (`TAP EDIT - <text>`, or the
  clear) or the refusal, read from the live cache. The
  second tap re-checks ownership and validates against
  the standing description; an unchanged draft reopens
  the keyboard on it instead of dead-ending.
- `RegionConnect.setObjectDescription` send-first: false
  when not CONNECTED or with no circuit, nothing sent.
  The local id is resolved fresh from the live snapshot
  at confirm (`OBJECT GONE` when it no longer stands,
  draft kept); `NOT CONNECTED` keeps the draft armed for
  a retry.
- Honest status: `DESCRIPTION SENT - GRID DECIDES`,
  never a claim the description stands. Modify
  permission is the grid's to enforce; no local echo
  rewrites the DESCRIPTION rows — REFRESH re-asks the
  truth, and there is no in-flight record.
- The draft clears on REFRESH, BACK/close, opening
  another object, panel close and fresh login — the
  rename draft's discipline. The two drafts are
  independent: a sent or refused rename does not clear
  a standing description draft, and vice versa.

## Verification

Harness section 422
(`tools/ProbeHarnessObjectDescriptionEdit.kt`), 13
checks, 4990 total: visibility, refusals and their
order, the applied description's trim/cap, blank-clear
and unchanged validation, the apply/sent lines, the
slot hit and its clearance from NEXT and the rows, and
the render (shown/armed apart).

## Landing

Step 368 landed on GitHub main as
`5bffc714ac352f6fe57033a6b3523b0a4413a0c8` (tree
`34097879c16144edd470516652b4fd653155d06d`, verified
against the local tree). Verify: run 1 one harness
failure (the slot check compared the label band's float
bottom against the description area's float top —
0.21095 vs 0.2109375, the same 108 px row; the check
now compares pixel rows), run 2 exit 0, "M2 verify OK".
UNVERIFIED-ON-DEVICE.
