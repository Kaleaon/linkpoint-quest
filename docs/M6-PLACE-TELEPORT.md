# M6 step 120 — teleport to a place from its search row

Dec 8, 2026 (remote b023bb6920f47a7a9d813ef958d83068f150408e). The named later chunk from step 119
(docs/M6-PLACE-SEARCH.md): "Teleport to a place from its row
(parcel-info template port first)". The directory reply carries a
parcel id, not a region handle or a position — this step ports the
parcel-info template pair and puts a TELEPORT button on the place
detail, so a tap asks the dataserver for the parcel's position and
teleports to it when the reply lands.

## The template port, verified first

The base carries no ParcelInfoRequest / ParcelInfoReply surface (no
builder, no decode, no session call — only the ParcelInfo model the
parcel properties carry), so the numbers and the field order were
proven three ways before any code was written:

- Two local `message_template.msg` copies (libremetaverse +
  linkpoint-agy) agree: `ParcelInfoRequest Low 54 NotTrusted
  Unencoded` — AgentData (AgentID, SessionID) + Data (ParcelID) —
  and `ParcelInfoReply Low 55 Trusted Zerocoded` — AgentData
  (AgentID) + Data (ParcelID, OwnerID, Name Variable 1, Desc
  Variable 1, ActualArea S32, BillableArea S32, Flags U8, GlobalX
  F32, GlobalY F32, GlobalZ F32, SimName Variable 1, SnapshotID,
  Dwell F32, SalePrice S32, AuctionID S32). Both messages are
  marked reliable.
- The SL wiki's ParcelInfoRequest / ParcelInfoReply layouts carry
  the same blocks and fields, in the same order.
- linkpoint-agy's generated protocol carries the same numbers
  (ParcelInfoRequest Low 54, ParcelInfoReply Low 55).

The run around them is also pinned: 47–53 are ClassifiedGodDelete /
DirLand* / DirPopular* (still unported here), 56 is
ParcelObjectOwnersRequest — so 54/55 sit in their true slot, never
a guessed one.

## What landed

- The trunk port (`app/linkpoint/core/net/Wire.kt` +
  `Messages.kt`): `Msg.ParcelInfoRequest = low(54)` /
  `Msg.ParcelInfoReply = low(55)` + `Messages.parcelInfoRequest`
  (reliable, AgentData + the parcel id, 48 body bytes) +
  `Incoming.ParcelInfoReply` (the reply's whole record, all
  fifteen Data fields) + its decode arm, field-for-field the
  template. The reply is Zerocoded, like the other directory
  replies, so the circuit's zero-decode applies before the arm
  reads it. New blob SHAs `ef3f1502…` (Wire) / `b0d5da79…`
  (Messages); docs/SEAM.md records the divergence (the android
  trunk carries neither id).
- The pure-Kotlin model (`app/linkpoint/quest/xr/VrPlaceTeleport.kt`):
  `PLACE_TELEPORT_TIMEOUT_MS` (15 s, the base's search bound —
  the place search's own timeout) + `PlaceTeleportFetch` (the
  parcel id + when the ask went out) + `placeTeleportTimedOut` +
  `placeTeleportTarget` (the region handle + local position off
  the reply's globals: the region is the globals floored to
  their 256 m tile, the local position the remainder inside it,
  the handle the base's rule — `(regionMetersX shl 32) or
  regionMetersY`, linkpoint-base ViewerSession.kt:5155, the same
  rule `regionHandleFor` builds from a MapBlockReply — a
  position on a tile boundary reads as the tile's origin, never
  the next tile's) + the status lines "FINDING PLACE..." /
  "NO ANSWER" / "NO POSITION".
- The region connect (`app/linkpoint/quest/session/RegionConnect.kt`):
  `requestParcelInfo` (reliable ParcelInfoRequest, false — and
  sending nothing — when not CONNECTED or with no circuit) +
  the `onParcelInfo` listener, dispatched beside the
  DirPlacesReply arm.
- The place detail (`app/linkpoint/quest/xr/VrPlaceSearchPanel.kt`):
  the TELEPORT button in the free band between the detail and the
  footer (the teleport view's HISTORY geometry, full width at y
  340..384 — the detail area ends at y 300, BACK starts at y 392,
  so it covers nothing the detail draws) + `PlaceSearchPanelHit
  .Teleport` + `findingPlace` on the panel state, dimming the
  button while the ask is out. BACK stays centred in the footer,
  exactly where it was.
- The activity (`app/linkpoint/quest/QuestVrActivity.kt`):
  `teleportFromPlace` (the TELEPORT tap — a tap while an ask is
  already out is inert; a send with nowhere to go says "NOT
  CONNECTED" and leaves nothing standing) + `onPlaceTeleportTick`
  (on the frame tick after `onPlaceSearchTick` — the reply's
  parcel id matched to the pending ask, the target computed,
  the send through the step-19 `teleportTo`, a reply with no
  usable position refusing "NO POSITION" and sending nothing)
  + `setTeleportStatus` routing to the place view while it is
  open (the landmark picker's pattern — the wearer watches the
  teleport's outcome where they tapped it; the place view and
  the landmark picker never stand open together, both being
  sub-views of the teleport view, so the order is only a guard)
  + the fetch + stashed reply clearing with the view
  (`clearPlaceSearch`) and on BACK from the detail, so a
  teleport the wearer backed away from can never fire later.

## What is NOT here

- No landing-point invention: the position is the grid's own —
  the reply's globals are the parcel's position as the
  dataserver reports it, and the teleport sends them verbatim.
  A parcel's real landing point (the ParcelProperties
  UserLocation the flat viewer teleports to from a parcel's own
  panel) is a later chunk if the grid's position proves wrong in
  practice; this step never claims the globals are a landing
  point.
- No browse-all with an empty query — the shell still refuses a
  blank draft like the other searches (step 119's later chunk).
- The reply's StatusData is still dropped by the vendored decode
  (step 119's later chunk).
- The event teleport-from-row stays owed (step 118: the base
  carries no EventInfoRequest / EventInfoReply, so it needs its
  own fresh template port).

## Files

- `app/src/main/kotlin/app/linkpoint/quest/xr/VrPlaceTeleport.kt` (new)
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrPlaceSearchPanel.kt`
- `app/src/main/kotlin/app/linkpoint/core/net/Wire.kt`
- `app/src/main/kotlin/app/linkpoint/core/net/Messages.kt`
- `app/src/main/kotlin/app/linkpoint/quest/session/RegionConnect.kt`
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`
- `tools/ProbeHarness.kt`: section 174 (13 checks) + the new
  imports + the Wire / Messages blob pins + the section-173
  detail-hit check now naming BACK and TELEPORT.
- `docs/SEAM.md`: the Wire + Messages entries.
- `hidden_files/verify.sh`: the step-120 header note +
  `VrPlaceTeleport.kt` in the PURE list.

## Verification

ProbeHarness section 174 (13 checks, harness 2446 total): the
model (the target off the globals — tile origin, mid-tile,
tile-boundary, the handle matching `regionHandleFor` for the
same region; the refusal of a NaN / infinite / negative global,
never a guessed handle; the timeout not-due / at-15s / after,
null never due; the three status lines); the wire
(parcelInfoRequest — Low 54 + reliable, AgentData + ParcelID,
48 bytes; the number relations 54 / 55, reply == request + 1;
ParcelInfoReply decode field-for-field, all fifteen Data fields);
the connect (requestParcelInfo sends + returns true; false +
sends nothing before connect; the listener delivery + the
null-listener drop); the panel (the detail render dimming the
TELEPORT button while the ask is out; the section-173 detail-hit
check now asserting BACK + TELEPORT, and no hit on the button's
rect while the list is up). The Android compile + NDK compile +
host probes + M2 verify ride `verify.sh`, as usual. First run on
a Quest is still owed.

Verify note: run 1 failed at the Android compile only (the
harness was green, 2446, 0 failures): `QuestVrActivity.kt` used
`Incoming.ParcelInfoReply` with no `Incoming` import — fixed
with the one import, no other change; run 2 exit 0, "M2 verify
OK", harness 2446, 0 failures, Android compile clean
(pre-existing warnings only, none in the changed files), native
host tests green.

## Still owed

- First run on a Quest.
- A manual refresh while our own profile is open (the edit band
  is full — the halves — so it stays a layout decision).
- The base mask on the inspector — landed as step 155 (docs/M6-OBJECT-INSPECT-BASE-PERMS.md).
- Teleport to an event from its row (its own template port first).

## Next

Unlisted — the place teleport closes the step-119 doc's named
later chunk; the next genuinely workable M6 piece is the next
run's call.
