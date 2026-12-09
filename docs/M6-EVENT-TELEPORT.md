# M6 step 121 — teleport to an event from its search row

Dec 8, 2026 (remote 9b758abad23b2953a5e37fc43256b1f4309cc9ab). The named later chunk from step 118
(docs/M6-EVENT-SEARCH.md): "Teleport to an event from its row
(EventInfo template port first)". The directory reply carries an
event id, not a region handle or a position — this step ports the
event-info template pair and puts a TELEPORT button on the event
detail, so a tap asks the dataserver for the event's position and
teleports to it when the reply lands.

## The template port, verified first

The base carries no EventInfoRequest / EventInfoReply surface (no
builder, no decode, no session call — verified: no EventInfo in
base-seed Wire.kt, Messages.kt or ViewerSession.kt, nor in the
vendored trunk), so the numbers and the field order were proven
four ways before any code was written:

- The linkpoint-agy `message_template.msg` copy:
  `EventInfoRequest Low 179 NotTrusted Unencoded` — AgentData
  (AgentID, SessionID) + EventData (EventID U32) — and
  `EventInfoReply Low 180 Trusted Unencoded` — AgentData
  (AgentID) + EventData (EventID U32, Creator Variable 1, Name
  Variable 1, Category Variable 1, Desc Variable 2, Date
  Variable 1, DateUTC U32, Duration U32, Cover U32, Amount U32,
  SimName Variable 1, GlobalPos LLVector3d, EventFlags U32).
  Both messages are marked reliable.
- linkpoint-agy's generated protocol (MessageIdRegistry):
  EVENT_INFO_REQUEST = 0xFFFF00B3 (wire FF FF 00 B3 = 179),
  EVENT_INFO_REPLY = 0xFFFF00B4 (wire FF FF 00 B4 = 180).
- The SL wiki's EventInfoRequest / EventInfoReply layouts carry
  the same blocks and fields, in the same order.
- Lumiya's EventInfoRequest / EventInfoReply classes carry the
  same wire bytes (FF FF 00 B3 / B4) and the same field order —
  the request packs AgentData + the U32 EventID (CalcPayloadSize
  40 = 4 message-number bytes + 32 AgentData + 4 EventID), the
  reply unpacks EventID, Creator / Name / Category (Variable 1),
  Desc (Variable 2), Date (Variable 1), DateUTC / Duration /
  Cover / Amount (U32), SimName (Variable 1), GlobalPos
  (LLVector3d), EventFlags (U32) — and both set zeroCoded false,
  the template's Unencoded.

The run around them is also pinned: 175–178 are
AvatarInterestsUpdate / AvatarNotesReply / AvatarNotesUpdate /
AvatarPicksReply, 181–183 are EventNotificationAddRequest /
EventNotificationRemoveRequest / EventGodDelete — so 179/180 sit
in their true slot, never a guessed one. 56/57
(ParcelObjectOwners*) stay unported.

## What landed

- The trunk port (`app/linkpoint/core/net/Wire.kt` +
  `Messages.kt`): `Msg.EventInfoRequest = low(179)` /
  `Msg.EventInfoReply = low(180)` + `Messages.eventInfoRequest`
  (reliable, AgentData + the event id as a U32, 36 body bytes) +
  `Incoming.EventInfoReply` (the reply's whole record, all
  fifteen EventData fields) + its decode arm, field-for-field
  the template. The reply is Unencoded, unlike the parcel
  reply's Zerocoded — the circuit's zero-decode is driven by
  the packet's flag, not the message, so the arm reads the body
  exactly as it arrives either way. New blob SHAs `df4ef8fb…`
  (Wire) / `178e2037…` (Messages); docs/SEAM.md records the
  divergence (the android trunk carries neither id).
- The pure-Kotlin model (`app/linkpoint/quest/xr/VrEventTeleport.kt`):
  `EVENT_TELEPORT_TIMEOUT_MS` (15 s, the base's search bound —
  the event search's own timeout) + `EventTeleportFetch` (the
  event id + when the ask went out) + `eventTeleportTimedOut` +
  `eventTeleportTarget` (the region handle + local position off
  the reply's globals: the region is the globals floored to
  their 256 m tile, the local position the remainder inside it,
  the handle the base's rule — `(regionMetersX shl 32) or
  regionMetersY`, linkpoint-base ViewerSession.kt:5155, the same
  rule `regionHandleFor` builds from a MapBlockReply — a
  position on a tile boundary reads as the tile's origin, never
  the next tile's; the globals arrive as an LLVector3d, so the
  tile math rides doubles and the local position narrows to
  float at the end) + the status lines "FINDING EVENT..." /
  "NO ANSWER" / "NO POSITION".
- The region connect (`app/linkpoint/quest/session/RegionConnect.kt`):
  `requestEventInfo` (reliable EventInfoRequest, false — and
  sending nothing — when not CONNECTED or with no circuit) +
  the `onEventInfo` listener, dispatched beside the
  ParcelInfoReply arm.
- The event detail (`app/linkpoint/quest/xr/VrEventSearchPanel.kt`):
  the TELEPORT button in the free band between the detail and the
  footer (the teleport view's HISTORY geometry, full width at y
  340..384 — the detail area ends at y 300, BACK starts at y 392,
  so it covers nothing the detail draws) + `EventSearchPanelHit
  .Teleport` + `findingEvent` on the panel state, dimming the
  button while the ask is out. BACK stays centred in the footer,
  exactly where it was.
- The activity (`app/linkpoint/quest/QuestVrActivity.kt`):
  `teleportFromEvent` (the TELEPORT tap — a tap while an ask is
  already out is inert; a send with nowhere to go says "NOT
  CONNECTED" and leaves nothing standing) + `onEventTeleportTick`
  (on the frame tick after `onPlaceTeleportTick` — the reply's
  event id matched to the pending ask, the target computed,
  the send through the step-19 `teleportTo`, a reply with no
  usable position refusing "NO POSITION" and sending nothing)
  + `setTeleportStatus` routing to the event view while it is
  open (the landmark picker's pattern — the wearer watches the
  teleport's outcome where they tapped it; the place view, the
  event view and the landmark picker never stand open together,
  all being sub-views of the teleport view, so the order is only
  a guard) + the fetch + stashed reply clearing with the view
  (`clearEventSearch`) and on BACK from the detail, so a
  teleport the wearer backed away from can never fire later.

## What is NOT here

- No landing-point invention: the position is the grid's own —
  the reply's globals are the event's position as the
  dataserver reports it, and the teleport sends them verbatim.
  An event's real landing point (the parcel it sits on, the
  ParcelProperties UserLocation the flat viewer teleports to
  from a parcel's own panel) is a later chunk if the grid's
  position proves wrong in practice; this step never claims the
  globals are a landing point.
- No browse-all with an empty query — the shell still refuses a
  blank draft like the other searches (step 118's later chunk).
- The reply's StatusData is still dropped by the vendored decode
  (step 118's later chunk).
- First run on a Quest.

## Files

- `app/src/main/kotlin/app/linkpoint/quest/xr/VrEventTeleport.kt` (new)
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrEventSearchPanel.kt`
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrEventSearch.kt`
- `app/src/main/kotlin/app/linkpoint/core/net/Wire.kt`
- `app/src/main/kotlin/app/linkpoint/core/net/Messages.kt`
- `app/src/main/kotlin/app/linkpoint/quest/session/RegionConnect.kt`
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`
- `tools/ProbeHarness.kt`: section 175 (13 checks) + the new
  imports + the Wire / Messages blob pins + the section-172
  detail-hit check now naming BACK and TELEPORT.
- `docs/SEAM.md`: the Wire + Messages entries.
- `hidden_files/verify.sh`: the step-121 header note +
  `VrEventTeleport.kt` in the PURE list.

## Verification

ProbeHarness section 175 (13 checks, harness 2459 total): the
model (the target off the globals — tile origin, mid-tile,
tile-boundary, the handle matching `regionHandleFor` for the
same region; the refusal of a NaN / infinite / negative global,
never a guessed handle; the timeout not-due / at-15s / after,
null never due; the three status lines); the wire
(eventInfoRequest — Low 179 + reliable, AgentData + U32 event
id, 36 bytes; the number relations 179 / 180, reply == request + 1;
EventInfoReply decode field-for-field, all fifteen EventData
fields, the str2 Desc and the vec3d GlobalPos); the connect
(requestEventInfo sends + returns true; false + sends nothing
before connect; the listener delivery + the null-listener drop);
the panel (the detail render dimming the TELEPORT button while
the ask is out; the section-172 detail-hit check now asserting
BACK + TELEPORT, and no hit on the button's rect while the list
is up). The Android compile + NDK compile + host probes + M2
verify ride `verify.sh`, as usual. First run on a Quest is still
owed.

## Still owed

- First run on a Quest.
- A manual refresh while our own profile is open (the edit band
  is full — the halves — so it stays a layout decision).
- The base mask on the inspector — landed as step 155 (docs/M6-OBJECT-INSPECT-BASE-PERMS.md).
- Teleport to a place from its search row — landed as step 120.

## Next

Unlisted — the event teleport closes the step-118 doc's named
later chunk; the directory-search trio's teleport legs are now
both done (places step 120, events step 121); the next genuinely
workable M6 piece is the next run's call.
