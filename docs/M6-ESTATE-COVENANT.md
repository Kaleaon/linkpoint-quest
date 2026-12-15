# M6 step 354 — the estate covenant (Dec 14, 2026)

Step 354 landed Dec 14, 2026 (remote dae7088a76957d56da31d5405b9e540f253cf6c3).

Survey: the outbound-builder survey re-run found 45
vendored `Messages` builders this shell never calls
(object-build / parcel / classified families mostly
trunk-unused drops). Autopilot walk-to-sit was assessed
and left: it needs a pathing/locomotion drive loop,
larger and riskier than one verified step. The
genuinely workable trunk-used gap was the estate
covenant: `Messages.estateCovenantRequest`
(EstateCovenantRequest, Low 203) and the
`Incoming.EstateCovenantReply` (Low 204) decode sat
vendored since the seed with no caller and no
RegionConnect dispatch arm, while the flat viewer
asks on opening its estate tools and again on Refresh
(EstateToolsSection / `ViewerSession
.requestEstateCovenant`) and shows the estate name,
owner, covenant update time and notecard id. This
shell could not read whose estate it stood in at all.

## What landed

- Pure `VrEstateCovenant` (xr/VrEstateCovenant.kt):
  the record + loading/failed + the region it was
  asked in. A re-ask in the same region keeps the
  record on show (stale-while-revalidate); an ask
  after a teleport drops the old region's record, so
  one estate never reads as another's. Lines:
  ESTATE (blank reads UNNAMED ESTATE, the trunk's
  word), OWNER (resolved live through the display-name
  cache, unresolved reads Resident, never a UUID —
  the trunk's raw-id fallback is unusable on a panel),
  UPDATED as a UTC calendar date (named UTC; the pure
  model has no timezone and an unlabelled local-looking
  date would be a guess; no timestamp reads "-"),
  COVENANT notecard id (zero reads NONE).
- `VrEstateCovenantPanel`: title, the four rows fitted
  whole, REFRESH full width in the HISTORY band's row
  (dimmed while an ask is out, tap inert then), BACK
  in the chat DONE's spot, status fitted whole.
  LOADING... / COULD NOT LOAD are first-ask states; a
  standing record wins over both.
- Teleport view: the HISTORY band halves — HISTORY
  left, COVENANT right, the LURES / REQUESTS geometry.
  Opening COVENANT asks at once (the flat viewer's
  estate-tools rule); REFRESH re-asks. A send with
  nowhere to go marks failed and says NOT CONNECTED.
- RegionConnect: `requestEstateCovenant` send-first,
  false when not CONNECTED or with no circuit;
  `onEstateCovenant` listener routing the reply. The
  activity records the reply whole, asks for the
  owner's name when unresolved (the inspector's rule),
  and clears the loading narration on landing.
- Session-only: panel close closes the view (record
  stands for the login); fresh login clears both.

No new wire, no trunk change, so no SEAM entry is
owed: builder and decode were already vendored.

Harness section 408, 11 checks, 4818 total.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: autopilot walk-to-sit or another parity survey
(classifieds search is the remaining trunk search tab;
parcel access lists and object select/deselect full
properties are the other trunk-used gaps). First
Quest run still owed; Asset Blacklist is Joe's call.
