# M6 — duplicate our own object from VR (step 366)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

The parity survey counted 36 vendored `Messages` builders this
shell never calls (143 builders in the vendored file). Among
them `Messages.objectDuplicate` (ObjectDuplicate, Low 90) —
vendored whole, with no caller in this shell and none in the
trunk or base trees either. The object inspector could take,
take-copy, delete and return an object, but the wearer could
not duplicate one in-world, the flat viewer's Duplicate.

No new wire, no trunk change, no SEAM entry: the builder was
already vendored.

## What landed

- Pure model `VrObjectDuplicate.kt`: own-only visibility (the
  take's rule, shared), refusals in field order — `NO OBJECT
  YET` / `OWN ID UNKNOWN` / `NOT YOUR OBJECT` — the two-tap
  arm (the return arm's shape), the fixed offset (one metre
  east, +X), and the arm/sent lines.
- Inspector: DUPLICATE in the title row, left of HIDE — the
  slot RETURN takes for another's object, widened 16 px left
  (x 592..767 at 1024 wide) so the 9-character label fits at
  value type, still clear of the centred title (ends x 584)
  and HIDE (starts x 784). DUPLICATE and RETURN never show
  together; ownership decides. Lit while the arm is pending;
  the label stays plain "DUPLICATE" and the arm line names
  the offset: `TAP AGAIN - COPY 1M EAST`.
- `RegionConnect.duplicateObject` send-first: false when not
  CONNECTED or with no circuit, nothing sent. The local id is
  resolved fresh from the live snapshot at confirm
  (`OBJECT GONE` when it no longer stands, arm kept);
  ownership is re-checked against the standing record on
  every tap, so an ownership change under a standing arm
  refuses by name and disarms. The active group id rides the
  send, as the take/delete/return sends carry it.
- Honest status: `DUPLICATE SENT - GRID DECIDES`, never
  DUPLICATED. Copy permission and parcel rights are the
  grid's to enforce; no local echo is drawn and there is no
  in-flight record — the grid sends no reply and the copy
  arrives as a new snapshot object, which the world sync
  draws on its own.
- The arm clears on REFRESH, BACK/close, opening another
  object, panel close and fresh login — the return arm's
  discipline.

## Verification

Harness section 420 (`tools/ProbeHarnessObjectDuplicate.kt`),
12 checks, 4964 total: visibility and the RETURN exclusion,
refusals and their order, the offset and arm line, the arm's
tap shape, the sent line, the slot hit, and the render
(shown/armed apart, label fits, slot clear of title and
HIDE).

## Landing

Step 366 landed on GitHub main as
`a23601ed587b334be204e4ec81e78f71dcad0e5d` (tree
`2cbb61b6f1afbf80be3704b962de02ae5716c6c6`, verified against
the local tree). Verify run 1 exit 0, "M2 verify OK", all 12
new checks PASS. UNVERIFIED-ON-DEVICE.
