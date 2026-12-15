# M6 — delink our own linked object from VR (step 370)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

The parity survey counted 34 vendored `Messages` builders this
shell never calls (141 builders in the vendored file). Among
them `Messages.objectDelink` (ObjectDelink, Low 116) — the
inspector could duplicate, rename and re-describe an owned
object, but the wearer could not unlink one, the flat
viewer's Unlink.

Survey drops for this step, with reasons: sale/parcel money
(`objectSaleInfo`, `parcelBuy`, `parcelDeedToGroup`,
`parcelReclaim`); guessed-flag writes (`objectFlagUpdate` —
the shell caches none of its four current flags, so any send
would guess the other three; `objectExtraParams`,
`objectShape`, `objectImage` likewise need state the shell
does not hold); destructive-without-surface (`objectDelete`
— DELETE already rides DeRezObject; `pickDelete` /
`pickInfoUpdate` — no picks surface stands); unclear or
no-reply semantics (`agentDataUpdateRequest` — no
AgentDataUpdate decode stands to receive the answer;
`muteListUpdate` / `useCachedMuteList` — the fetch already
seeds; `abortXfer` / `sendXferPacket` — the upload side, no
surface); build/rez/land/estate-owner surfaces this shell
does not have (`objectAdd`, `rezObject`, `modifyLand`,
`parcelPropertiesUpdate`, `estateOwnerMessage`,
`classifiedInfoUpdate` — a listing edit is also a money
surface). `uuidNameRequest` / `uuidGroupNameRequest` stay
for a name-cache step of their own.

No new wire, no trunk change, no SEAM entry: the builder was
already vendored.

## What landed

- Pure model `VrObjectDelink.kt`: linkset resolution from the
  live snapshot (root only — a child prim yields nothing —
  every descendant breadth-first to depth 8, root first, the
  scene store's members discipline), own-and-linked
  visibility (2..255 prims, the builder's u8 count),
  refusals in field order — `NO OBJECT YET` / `OWN ID
  UNKNOWN` / `NOT YOUR OBJECT` / `OBJECT GONE` / `NOT
  LINKED` / `TOO MANY PRIMS` — the two-tap arm (the
  duplicate arm's shape), and the arm/sent lines.
- Inspector: DELINK on the NAME row's right span (x 835..975
  at 1024 wide, EDIT's x geometry one row up), drawn only
  while the wearer owns a linked root the snapshot proves.
  The NAME line fits into the span left of the button while
  it shows instead of running under it. Lit while the arm
  is pending; the label stays plain "DELINK" and the arm
  line names the count: `TAP AGAIN - UNLINK <n> PRIMS`.
- `RegionConnect.delinkObject` send-first: false when not
  CONNECTED, with no circuit, or outside 2..255 ids, nothing
  sent. Every member's local id is resolved fresh from the
  live snapshot at confirm; ownership and linkedness are
  re-checked on every tap, so a change under a standing arm
  refuses by name and disarms.
- Honest status: `DELINK SENT - GRID DECIDES`, never
  DELINKED. Modify permission is the grid's to enforce; no
  local echo splits the snapshot and there is no in-flight
  record — the prims arrive as separate snapshot objects,
  which the world sync draws on its own.
- The arm clears wherever the duplicate arm clears: REFRESH,
  BACK/close, opening another object, panel close and fresh
  login.

## Verification

Harness section 424 (`tools/ProbeHarnessObjectDelink.kt`),
12 checks: linkset resolution (root first, descendants,
child/missing empty), visibility bounds, refusals and their
order, the arm line and tap shape, the sent line, the slot
hit, slot geometry, and the render (shown/armed apart, long
name fitted left of the button), 5016 total.

## Landing

Step 370 landed on GitHub main as
`668952e902eea00109eea4804d0e0554d6eab916` (tree
`e7e9c12e587e1fe7708103fb1e866cb91f5ac1f8`, verified against
the local tree). Verify: runs 1-2 one new geometry check
failed on harness pixel arithmetic (fixed), run 3 exit 0,
"M2 verify OK", all 12 new checks PASS. UNVERIFIED-ON-DEVICE.
