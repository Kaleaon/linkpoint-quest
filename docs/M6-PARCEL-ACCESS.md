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

Read-only at step 355: replacing a list was the
later chunk — step 356 below.

No new wire, no trunk change, so no SEAM entry is
owed: builder and decode were already vendored.

Harness section 409, 12 checks, 4830 total.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

# M6 step 356 — parcel access list editing (Dec 14, 2026)

Step 356 landed Dec 14, 2026 (remote caca12347e19e6c01c1b757f07f5a6a6fa23a531).

The follow-up step 355 explicitly left. The
vendored trunk already carried
`Messages.parcelAccessListUpdate`
(ParcelAccessListUpdate, Low 217) with no caller,
so no trunk port and no SEAM entry is owed.

## What landed

- Entries are kept whole: `VrParcelAccess` now
  stores `ParcelAccessListEntry` (id + the grid's
  own time/flags) instead of bare ids, because an
  update replaces the list entire — survivors sent
  back zeroed would have their terms (a timed
  ban's) rewritten. A duplicate id keeps the first
  entry's terms.
- Removal only, two-tap: a row tap arms that row
  (it draws lit with a TAP AGAIN TO REMOVE tail,
  the friend-remove discipline; the counts line
  carries a TAP A ROW TO REMOVE hint while rows
  stand), a second tap on the same row confirms,
  a tap on a different row re-arms there — never a
  cross-row confirm. The arm clears on open, BACK,
  REFRESH, page change, panel close and fresh
  login.
- Send-first, grid-echo truth: the confirmed
  removal sends the whole list minus that entry
  over Low 217, then re-asks both lists at once.
  The standing lists do not change on send; the
  fresh ParcelAccessListReply is the truth, so a
  refused edit (not the parcel's owner) reads back
  unchanged instead of as a removal that happened.
  Status reads REMOVE SENT, never REMOVED.
- Refused whole, nothing sent: an ask still out,
  that list unanswered, the resident no longer
  listed, or the parcel underfoot no longer the
  parcel the lists name (PARCEL CHANGED - REFRESH
  FIRST). `RegionConnect.updateParcelAccessList`
  returns false when not CONNECTED, with no
  circuit, no parcel named, flags neither list
  owns, or more than 255 entries (the builder
  would silently truncate a replacement).
- Adding is deliberately absent: there is no
  resident picker on this surface to name who to
  add, and inventing one is its own step, not a
  side effect of removal. Session-only, fresh
  login clears, as before.

Harness section 410, 12 checks, 4842 total.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: autopilot walk-to-sit, classifieds search,
parcel access list adding (needs a resident
picker), object select full properties, or
another parity survey. First Quest run still
owed; Asset Blacklist is Joe's call.

## Step 362 — adding to the lists

The step step 356 named: a resident picker to
name who to add. The picker is the one this
shell already owns — the friend-add-by-name
resolution (step 104) — so no new wire, no trunk
change, no SEAM entry.

## What landed

- The REFRESH band splits into thirds (the
  teleport HISTORY band's geometry): ADD ALLOWED /
  ADD BANNED / REFRESH. Footer unmoved.
- First ADD tap arms that list (button lit,
  removal arm disarmed) and opens the VR keyboard
  on the new PARCEL_ACCESS_ADD_NAME field; DONE
  returns with the draft standing and the status
  naming resident + list; second tap on the same
  list resolves. A tap on the other list re-arms
  there with a fresh draft — a name typed for one
  list never rides onto the other.
- Resolution is friend-add's exactly: a unique
  display-name-cache hit adds at once; otherwise
  the people directory (DirFindQuery PEOPLE) and
  only its exact legacy-name match counts — NO
  MATCH FOR <name>, NO PERSON ID for a null-id
  hit, NO ANSWER past fifteen seconds, a late
  reply dropped by query id. The search carries
  the list kind and the parcel it was armed for
  (the group-invite search carrying its group,
  step 151): a reply after moving parcels adds
  nobody there (PARCEL CHANGED - REFRESH FIRST).
- Send-first, grid-echo truth, as removal: the
  whole list plus the new entry over
  ParcelAccessListUpdate (Low 217), survivors'
  time/flags intact, then a re-ask; status reads
  ADD SENT, never ADDED. The new entry rides
  time 0 / flags 0 — no timed-ban term is typed
  or claimed on this surface; the grid's reply
  carries whatever term it set.
- Refused whole, nothing sent, in field order:
  NO PARCEL YET, ASK STILL OUT - WAIT, LIST NOT
  LOADED - REFRESH FIRST (adding to an unanswered
  list would replace it with one entry), NO
  PERSON ID, ALREADY ON <list> LIST, LIST FULL
  (255, the wire's count byte). Inert while a
  list ask or an add search is out. The flow
  clears on open, BACK, panel close and fresh
  login.

Harness section 416, 12 checks, 4916 total.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Step 362 landed Dec 15, 2026 (remote
8aa03ab8ae4624fb9a88fcd700a4b6df837d210f).

## Step 363 — return other residents' objects

Survey: 40 vendored builders still never called;
`Messages.parcelReturnObjects`
(ParcelReturnObjects, Low 199) is the parcel
owner's bulk return — the inspector returns one
grabbed object, but nothing could clear the
standing parcel of everyone else's things, the
flat viewer parcel tools' action. No new wire,
no trunk change, no SEAM entry. Autopilot
walk-to-sit stays deferred (movement failure
modes).

- RETURN quarters the access footer — PREV /
  RETURN / BACK / NEXT, one row inside the span,
  gaps miss; the band thirds and rows unmoved.
- Two taps, the removal discipline: first arms
  (lit, TAP AGAIN TO RETURN OTHER OBJECTS, a
  standing removal arm disarms), second sends
  send-first through
  `RegionConnect.returnParcelOtherObjects`
  (false when not CONNECTED / no circuit / no
  parcel, NOT CONNECTED on the status line) and
  disarms either way.
- Other return type (8) only: Owner (2) and
  Group (4) returns — sending our own or our
  group's objects home — deliberately never ride
  this path; they are a sharper tool, not this
  step.
- RETURN SENT - GRID DECIDES, never RETURNED:
  the grid arbitrates who may return here
  (parcel owner / estate rights), the
  access-edit honesty rule.
- The arm carries region + parcel local id (the
  add search's rule): confirming over a
  different parcel refuses PARCEL CHANGED -
  REFRESH FIRST and returns nothing. No parcel
  named refuses NO PARCEL YET; a list ask still
  out does not refuse — the parcel's identity is
  known, only its lists are pending, and a
  return reads no list.
- Clears on open, BACK, REFRESH, page change, a
  row/add arm, panel close and fresh login.

Harness section 417, 12 checks, 4928 total;
sections 409/416 footer checks updated to the
quarters. UNVERIFIED-ON-DEVICE until a real
Quest runs it.

Next: autopilot walk-to-sit, or another parity
survey. First Quest run still owed; Asset
Blacklist is Joe's call.

Step 363 landed Dec 15, 2026 (remote
918a4235a91d7df72149a0559117b9e3e1cf7208).
