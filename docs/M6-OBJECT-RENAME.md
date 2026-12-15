# M6 — rename our own object from VR (step 367)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

The parity survey counted 38 vendored `Messages` builders this
shell never calls by this run's count (143 builders in the
vendored file, helpers included; 35 by step 366's count).
Among them `Messages.objectName` (ObjectName, Low 107) —
vendored whole, with no caller in this shell. The object
inspector showed the NAME row read-only: the wearer could
duplicate, take, take-copy, delete and return an own object,
but not rename it, the flat viewer's build-floater name
field. Survey drops: `objectFlagUpdate` (current
physics/phantom/temporary/shadow state is not in the
inspector record — sending guessed flags would be
destructive), `objectDelink` (linkset semantics from a
single grabbed id are unclear), `objectSaleInfo` /
`parcelBuy` / `parcelDeedToGroup` / `parcelReclaim`
(money/deed semantics), `pickInfoUpdate` / `pickDelete`
(still no pick surface), `classifiedInfoUpdate` (a
multi-field edit, its own step).

No new wire, no trunk change, no SEAM entry: the builder was
already vendored.

## What landed

- Pure model `VrObjectRename.kt`: own-only visibility (the
  take's rule, shared), refusals in field order — `NO OBJECT
  YET` / `OWN ID UNKNOWN` / `NOT YOUR OBJECT` — the applied
  name (trimmed, capped at the builder's 63), draft
  validation (`NAME BLANK` — blank does not clear an object
  name — then `NAME UNCHANGED`, trim and cap included), and
  the type/apply/sent lines.
- Inspector: RENAME in the title row between CONTENTS and
  the centred title — the one free title-row span (x
  264..416 at 1024 wide; CONTENTS ends x 240, the title
  starts about x 440, 24 px gaps both sides) — so no band
  rect moves. Drawn only for an object the wearer owns; lit
  while a draft stands on it; the label stays plain
  "RENAME".
- The notes edit's shape: the first tap arms it and opens
  the VR keyboard on the new `OBJECT_NAME` field (no form
  rect, label NAME, distinct from the inventory RENAME
  field), prefilled with the standing name, draft capped at
  63 as typed; DONE returns with the draft standing and the
  status naming the rename to apply (`TAP RENAME - <name>`)
  or the refusal, read from the live cache. The second tap
  re-checks ownership and validates against the standing
  name; an invalid draft reopens the keyboard on it instead
  of dead-ending.
- `RegionConnect.renameObject` send-first: false when not
  CONNECTED or with no circuit, nothing sent. The local id
  is resolved fresh from the live snapshot at confirm
  (`OBJECT GONE` when it no longer stands, draft kept);
  `NOT CONNECTED` keeps the draft armed for a retry.
- Honest status: `RENAME SENT - GRID DECIDES`, never
  RENAMED. Modify permission is the grid's to enforce; no
  local echo rewrites the NAME row — REFRESH re-asks the
  truth, and there is no in-flight record.
- The inspector's click dispatch moved out of
  `onPanelClick` into `handleInspectClick` — the RENAME
  branch pushed `onPanelClick` past the JVM method-size
  limit (`MethodTooLargeException` on the first full
  verify); behaviour unchanged.
- The draft clears on REFRESH, BACK/close, opening another
  object, panel close and fresh login — the duplicate arm's
  discipline.

## Verification

Harness section 421 (`tools/ProbeHarnessObjectRename.kt`),
13 checks, 4977 total: visibility, refusals and their
order, the applied name's trim/cap, blank/unchanged
validation, the apply/sent lines, the slot hit and its
clearance, and the render (shown/armed apart).

## Landing

Step 367 landed on GitHub main as
`f757e62928659d83cf4e3fa8aae064d832e7a11e` (tree
`fe119f2de7a3c5d3bee01ab81a91a8b5d1746a6f`, verified against
the local tree). Verify: run 1 SIGTERM during the Android
compile (all 13 new checks PASS), run 2
`MethodTooLargeException` on `onPanelClick` (fixed by the
`handleInspectClick` extraction above), run 3 exit 0,
"M2 verify OK". UNVERIFIED-ON-DEVICE.
