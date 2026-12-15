# M6 step 355 — the parcel access lists (Dec 14, 2026)

Step 355 landed Dec 14, 2026 (remote 49cb21b25ab8f8ef05e2c44f3e3528a24f40d832).

Survey: the outbound-builder survey re-run found 49
vendored `Messages` builders this shell never calls
(object-build / parcel / classified families mostly
trunk-unused drops; helpers like `imSessionId` ride
inside other builders) and the undispatched-inbound
survey found `DirClassifiedReply`,
`ParcelAccessListReply`, `AvatarPicksReply`,
`PickInfoReply`, `AvatarClassifiedReply` and
`ClassifiedInfoReply` decoded but never routed.
Autopilot walk-to-sit was assessed again and left:
it needs a pathing/locomotion drive loop, larger
and riskier than one verified step. Classifieds
search is a whole search tab (keyboard field,
filter, detail — the place-search shape at ~1,500
lines). The genuinely workable bounded gap was the
parcel access lists: `Messages
.parcelAccessListRequest` (ParcelAccessListRequest,
Low 215) and the `Incoming.ParcelAccessListReply`
(Low 216) decode sat vendored since the seed with
no caller and no RegionConnect dispatch arm, while
the flat viewer asks for both lists when its parcel
tools open. This shell could not read who may
enter, or who is banned from, the parcel it stood
in at all.

## What landed

- Pure `VrParcelAccess` (xr/VrParcelAccess.kt):
  the lists keyed by region + parcel local id, each
  list null until the grid answers it (an answered
  empty list is a real answer, never conflated with
  no answer), both asks pending until each lands.
  A re-ask on the same parcel keeps the lists on
  show (stale-while-revalidate); an ask after
  walking or teleporting elsewhere drops the old
  parcel's lists, so one parcel's bans never read
  as another's. A reply for a different parcel, or
  with flags neither list owns, is ignored whole;
  duplicates and the zero id drop, grid order
  stands. Rows list allowed first, then banned,
  each naming its list; names resolve live through
  the display-name cache, unresolved reads
  Resident, never a UUID. The counts line reads
  "?" for a list still out, never 0.
- `VrParcelAccessPanel`: title, parcel line,
  counts, nine rows a page (dim — rows are
  read-only this step), REFRESH full width in the
  HISTORY band's row (dimmed while an ask is out,
  tap inert then), PREV / BACK / NEXT in the mute
  list's paging geometry (dimmed past either end),
  status fitted whole. LOADING... / COULD NOT LOAD
  are pre-answer states; NO ONE LISTED only once
  both lists answered empty.
- Teleport view: the HISTORY band thirds —
  HISTORY / COVENANT / ACCESS, the inspector band's
  geometry. Opening ACCESS asks for both lists at
  once (the flat viewer's parcel-tools rule);
  REFRESH re-asks. The parcel is the
  ParcelProperties feed's standing parcel; with no
  parcel named yet the view says NO PARCEL YET
  instead of asking for parcel -1, and a send with
  nowhere to go marks failed and says NOT
  CONNECTED.
- RegionConnect: `requestParcelAccessLists`
  send-first (Allowed flags 1, then Banned flags
  2), false when not CONNECTED, with no circuit,
  or with a negative local id;
  `onParcelAccessList` listener routing each
  reply. The activity records each list whole,
  asks for unresolved entries' names, and clears
  the loading narration only once both lists
  landed — one list alone never clears it.
- Session-only: panel close closes the view (lists
  stand for the login, page resets); fresh login
  clears both.

Read-only: replacing a list
(`parcelAccessListUpdate`, Low 217) is the later
chunk — a wearer reads the lists before anyone
edits them from VR.

No new wire, no trunk change, so no SEAM entry is
owed: builder and decode were already vendored.

Harness section 409, 12 checks, 4830 total.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: autopilot walk-to-sit, classifieds search,
parcel access list editing, object select full
properties, or another parity survey. First Quest
run still owed; Asset Blacklist is Joe's call.
