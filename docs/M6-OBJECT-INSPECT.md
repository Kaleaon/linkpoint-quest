# M6, step 81 — inspect a touched object from VR (Dec 7, 2026)

Landed Dec 7, 2026 (remote `49f597d869d09f67a9b428958f1ac3132b542a1e`). Still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.

The viewer could touch an object (step 23), drag it (step
24), highlight it (step 25) and sit on it (step 31) — but
it could never say what the object *is*. A tap selected
nothing the wearer could read: the touch status line named
only a local id and a face. This step closes the gap: a tap
opens the inspector for the object the grab recorded, and
the grid's name, description, owner, group, permissions and
sale state answer it.

## What landed

- The pure-Kotlin inspect model
  (`app/linkpoint/quest/xr/VrObjectInspect.kt`):
  `ObjectInspectEntry` is the wire fields, by object id —
  the name, the description, the owner and group ids, the
  five permission masks, and the sale type + price — and
  `objectInspectEntryOf` maps the trunk's
  `Incoming.ObjectPropertiesFamily` field-for-field onto it.
  `ObjectPermBits` carries the SL permission-mask bits (SL
  wiki, llGetObjectPermMask / llGetInventoryPermMask —
  PERM_ALL 0x7FFFFFFF is Move/Modify/Copy/Transfer): MOVE
  0x80000, MODIFY 0x4000, COPY 0x8000, TRANSFER 0x2000. MOVE
  is 0x80000, not the 0x1000 a reader might guess from the
  other three — the wiki's table is the authority, and the
  harness pins all four. `permWords` reads a mask in the
  wiki's PERM_ALL order (Move, Modify, Copy, Transfer), so
  a full mask reads "MOVE MODIFY COPY TRANSFER".
  `inspectPermsLine` reads the owner mask — the object's
  current owner permissions, the same reading the flat
  viewer's properties floater leads with — or "PERMS: NONE"
  when it grants nothing. `inspectSaleLine` reads "SALE: L$
  <price>" while the grid lists the object and "SALE: NOT
  FOR SALE" otherwise; the sale type is not named past 0
  (the template's SaleType U8 says 0 is not for sale, and
  the type word — original / copy / contents — is a later
  chunk's verification, not a guess).
  `objectInspectDescriptionLines` wraps the description to
  two lines with "..." on the cut, the profile's ABOUT
  discipline at two lines instead of four.
  `VrObjectInspect` is the cache — entries / loading /
  failed, the profile's shape: a request that went out but
  was never answered stays loading (the simulator answers
  every plain request, and a reply that never arrives is a
  grid problem the shell cannot distinguish from a slow
  one, so the view says LOADING... until the wearer closes
  it — the profile's discipline, not a timeout the shell
  invented), and a failed id retries when the wearer
  reopens the view.
- The inspector view
  (`app/linkpoint/quest/xr/VrObjectInspectPanel.kt`): NAME /
  DESCRIPTION (wrapped, two lines) / OWNER / GROUP / PERMS /
  SALE — one line each in the log's area, the offer detail's
  shape (docs/M6-CHAT.md, step 9), so the detail views can
  never drift — plus BACK on the form's button rect, the
  view's only hit. A blank field reads "-" — never a blank
  row, and never an invented value: a blank name is no name,
  a zero group id is no group (the GROUP row reads "-" for
  it), and an unnamed group reads "..." until the grid
  answers. The owner and group names come from the region
  connect's display-name and group-name caches at render
  time (the friends list's and the invite rows'
  discipline) — an unresolved owner reads "Resident", never
  a UUID. While the request is in flight the view reads
  "LOADING..."; a failed request reads "COULD NOT LOAD".
- The region connect's `onObjectPropertiesFamily` listener +
  `requestObjectProperties` (`RegionConnect`): the connect
  delivers every ObjectPropertiesFamily reply to the
  listener (the activity's inspect cache); `requestObjectProperties`
  sends the trunk's `Messages.requestObjectPropertiesFamily`
  (Medium 5, reliable, request flags 0 — a plain request,
  the flat viewer's `ViewerSession.requestObjectProperties`
  sends 0) and returns false, sending nothing, when not
  CONNECTED or with no circuit. Both the builder and the
  decode were already in the vendored trunk, byte-identical
  to linkpoint-base's, so no SEAM entry is owed.
- The tap rule (`QuestVrActivity.onObjectDrag`): a tap — a
  release with zero updates sent — opens the inspector for
  the object the grab recorded; a drag never does (a drag
  is a move, not a selection). The guard is the local id: a
  grab with no full id (the snapshot never carried one)
  leaves the sit target standing, so the match is what keeps
  a stale target from opening the wrong object's inspector.
  A release that sent nothing still opens it: the inspector
  says NOT CONNECTED itself when the request has nowhere to
  go, the profile's discipline. The view summons the panel
  when it is down (a tap happens with no panel up — the
  dialog's discipline, the flag remembering it summoned
  it, so closing the inspector hides the panel again); the
  inspector is a layer over the chat, radar and teleport
  views, so Y opening the chat view underneath it leaves
  the inspector showing until BACK returns to the chat view,
  and X (the radar toggle) closes the panel with it. BACK
  closes the inspector; closing the chat panel closes it
  too; a fresh login closes it and clears the cache.
- The name resolution on landing: the listener asks for the
  owner's display name when it has none yet (the profile's
  partner ask — the lookup dedups), and for the group's
  profile when it has none yet (the invite rows' ask), so
  the view names the owner and the group once the grid
  answers instead of reading "Resident" / "...".

## What is NOT here

- The everyone and next-owner permission lines: LANDED as
  step 82 (docs/M6-OBJECT-INSPECT-PERMS.md) — the inspector
  now draws EVERYONE and NEXT OWNER beside PERMS, from the
  masks the step-81 record already carried. A wearer who
  wants to know what *they* can do with an object they do
  not own reads the owner mask here and the everyone mask
  there.
- The sale-type word: LANDED as step 83
  (docs/M6-OBJECT-INSPECT-SALE-TYPE.md) — the SALE line now
  reads "SALE: L$ <price> (COPY)" while the grid lists the
  object, the word verified three ways (the SL wiki's Sale
  Type table, linkpoint-base's SALE_TYPE_NAMES, the trunk's
  saleTypeLabel) before it was rendered. An undefined code
  reads NOT FOR SALE, the trunk's isForSale rule.
- Inspecting from anywhere but a tap: the radar, the chat
  view, and the inventory have no INSPECT button — the tap
  is where the wearer meets the object (one tap, one
  object, no ambiguity), the same rule step 80 set for
  ADD FRIEND. Avatars are never inspectable this way: the
  touch model excludes them already (avatars are selected,
  not grabbed), so a tap always names a real in-world prim.
- Re-inspecting a changed object: LANDED as step 84
  (docs/M6-OBJECT-INSPECT-REFRESH.md) — a cached entry
  re-asks on reopen, and the old record stays on the panel
  while the refresh is in flight, so a sale or a perm change
  after the first inspect lands on the panel instead of
  waiting for a fresh login.
- Buying the object from the inspector: LANDED as step 95
  (docs/M6-OBJECT-BUY.md) — a BUY button halving the band
  with REFRESH while the grid lists the object, sending
  the grid's ObjectBuy (Low 102, verified field-for-field
  against Lumiya's PackPayload in that step) on a two-tap
  arm and confirming it the pay flow's way on the
  MoneyBalanceReply.
- Paying the object from the inspector: LANDED as step 109
  (docs/M6-OBJECT-PAY.md) — a PAY button in the band
  (thirding it with REFRESH / BUY while both show, halving
  it while PAY shows alone) opening a pay view with the
  grid's quick-pay buttons and a custom amount, sending
  the grid's MoneyTransferRequest TRANS_PAY_OBJECT 5008
  (verified field-for-field against the official viewer's
  `llfloaterpay.cpp` in that step) on a two-tap arm and
  confirming it the pay flow's way on the MoneyBalanceReply.
- Reading the object's contents from the inspector: LANDED as step 189
  (docs/M6-TASK-INVENTORY.md) — a CONTENTS button top-left in the title row (the
  friends list's SEARCH geometry mirrored left) opening the object's scripts and
  notecards on the same quad panel, nine rows a page, scripts first then by name; a
  readable row opens the step-177 / step-176 reader for it, an unreadable row answers
  "NOT READABLE". BACK re-shows the inspector on the same object from its entry
  cache, no re-request. The step also fixed the drawn-but-dead RETURN button (the
  dispatch never passed returnVisible to hitAt, so the step-170 arm was
  unreachable).

## Verification

ProbeHarness section 135 (14 checks, harness 2054 total):
the bits (all four, MOVE 0x80000 pinned), the words (the
wiki's order, the empty mask, single bits), the entry (the
wire fields mapped), the lines (owner words / NONE, the
price / NOT FOR SALE), the description wrap (two lines,
"..." on the cut), the cache (loading / failed / record /
retry clears the failure), the wire (the Medium-5 body
field-for-field — 52 bytes, flags 0 — and the pre-connect
refusal), the connect (the Medium-10 delivery to
`onObjectPropertiesFamily`, the silent drop without a
listener), and the panel (LOADING / COULD NOT LOAD /
loaded as three distinct panels with a teal BACK, BACK lit
on hover, the hit test). The Android compile + NDK compile
+ host probes + M2 verify ride `verify.sh`, as usual. First
run on a Quest is still owed.
