# M6 step 358 — classifieds search

Step 358 landed Dec 14, 2026 (remote 9c2b44cb12e84c8e0abd838b8dc913e13ac669db).

UNVERIFIED-ON-DEVICE: no Quest hardware here; verified
by the probe harness + Android compile only.

## Survey

Candidates from step 357's tail, weighed:

- **Autopilot walk-to-sit** — locomotion steering over
  the follow machinery; bigger than one step and its
  failure modes are movement, not a panel.
- **Parcel access adding** — needs a resident picker:
  keyboard field, people-search reply routing beside
  friend-add/people-search, exact-match, then the
  whole-list send. Genuine, but the plumbing is the
  step; deferred.
- **Classifieds search** — chosen. It was the last
  directory search the shell lacked: people, groups,
  events and places all search from VR, classifieds
  had no surface at all. `Messages.dirClassifiedQuery`
  (DirClassifiedQuery, Low 39), the
  `Incoming.DirClassifiedReply` decode (Low 41) and
  the `DirClassifiedResult` model sat vendored with
  no caller and no RegionConnect dispatch — the
  event/place search shape with every wire piece
  already in hand.

No trunk change, no SEAM entry owed: every wire piece
was already vendored.

## What landed

- Pure model `VrClassifiedSearch`: blank text never
  searches (no browse is claimed for classifieds —
  unlike events/places, a blank draft sends nothing);
  the keyboard caps the draft at 64, the event/place
  search text cap, so the text the wearer sees is
  the text the grid gets. The builder's flags (0xE)
  and category (0, every category) are named
  constants passed explicitly, never a silent
  default. A search unanswered past the family's
  15 s reads "NO ANSWER" and clears; a late reply
  for a cleared search is dropped by its query id.
- Rows name only what the reply carried: the
  classified's name ("UNNAMED" when the grid sent
  none), its listing price as sent, and its expiry
  as a UTC date — "-" when the grid sent no expiry,
  never an invented date. Nine rows a page in the
  grid's order, never re-sorted here; a local FILTER
  narrows by the row's standing text without
  re-asking the grid (the classified id is never a
  haystack), title carrying matches against the
  grid's answer.
- `RegionConnect.searchClassifiedsByText` sends the
  reliable Low 39 query send-first, returning the
  fresh query id, or null — sending nothing — when
  not CONNECTED, with no circuit, or on blank text;
  `Incoming.DirClassifiedReply` dispatched to the
  new `onClassifiedSearchResults` listener, the
  activity matching the query id.
- Activity + panel: CLASSIFIEDS button left of BACK
  in the teleport view's BACK row (the free left
  band; every standing rect keeps its place), lit
  while armed; first tap arms the VR keyboard for
  the text, second tap sends. Rows are read-only
  and draw dim, the inert idiom — no classified
  detail surface exists in the shell yet (no
  ClassifiedInfoRequest caller, no profile
  classifieds view), so a row tap does nothing
  rather than half-wiring a detail. Closing the
  view — BACK, the chat panel closing, a fresh
  login — clears draft, search, results, reply and
  filter, so a standing text can never fire later
  by surprise.

Opening a classified's detail was the named next
step, not silently dropped data claimed as shown —
landed as step 359 below.

Harness section 412, 14 checks, 4868 total.

## Step 359 — the classified detail

Step 359 landed Dec 15, 2026 (remote
14fbe37bda706bb61d10d4cfa9377835772b1b42).

UNVERIFIED-ON-DEVICE: no Quest hardware here;
verified by the probe harness + Android compile
only.

The follow-up step 358 named. The wire was already
vendored whole — `Messages.classifiedInfoRequest`
(ClassifiedInfoRequest, Low 43), the
`Incoming.ClassifiedInfoReply` decode (Low 44) and
the `AvatarClassifiedDetail` model — with no caller
and no RegionConnect dispatch, so no trunk change
and no SEAM entry is owed.

- Search rows are tappable now and draw bright (the
  tappable idiom; step 358 drew them dim while no
  detail existed). A row tap asks send-first via
  `RegionConnect.requestClassifiedInfo` — false,
  sending nothing, when not CONNECTED or with no
  circuit, and then nothing opens: the search view
  reads "NOT CONNECTED" and the wearer re-taps.
- The detail is a sub-view of the search view on
  the same quad panel and footer geometry: BACK
  closes only the detail, returning to the results
  with filter and page standing; closing the
  search (BACK, chat panel, fresh login) clears
  the detail with it. While the ask is out the
  view reads "LOADING..."; unanswered past the
  family's 15 s it reads "NO ANSWER" and the ask
  clears — a late reply, or one for a different
  classified than the one open, drops by its
  classified id.
- Only fields the reply carries are shown, as
  sent: name ("UNNAMED" when blank), creator from
  the display-name cache ("-" while unresolved,
  renaming live when the name lands), category as
  its raw code (no category-name table is claimed
  here), listing price, creation and expiry as UTC
  dates ("-" when none sent), region and parcel
  names ("-" when blank), the global position
  rounded as sent ("-" per non-finite coordinate),
  parent estate, flags, and the description
  wrapped whole. Lines page nine at a time, so a
  long description pages rather than clipping. The
  snapshot and parcel ids are decoded but not
  rendered — an id is not a picture or a place,
  and no teleport is claimed from this view.

Harness section 413, 12 checks, 4880 total.

## Step 360 — classified teleport

Step 360 landed Dec 15, 2026 (remote
fcae298c773832341748857b4ccd1757925100da).

UNVERIFIED-ON-DEVICE: no Quest hardware here;
verified by the probe harness + Android compile
only.

The follow-up step 359 named. The detail record
already carried what a teleport needs — region name
(`simName`) and global position (`posGlobalX/Y/Z`)
— so no new wire and no trunk change: the send
rides the step-19 machinery exactly as the teleport
form's own send does.

- TELEPORT full width in the detail view's free
  band (the search list's FILTER rect; footer rects
  unmoved), dimmed while a lookup/send is in flight,
  a second tap then inert.
- Pure `VrClassifiedTeleport`: the destination is
  the step-19 `TeleportDestination` — region name
  trimmed, local X/Y the globals modulo one 256 m
  region tile (a tile boundary reads as that tile's
  origin), Z the global Z as sent — validated
  against the form's ranges (X/Y 0..256, Z 0..4096)
  rather than clamped into a spot the grid never
  named.
- Refusals send nothing and name themselves on the
  detail status line, in field order: "NO DETAIL
  YET" while no record has answered (ask out or
  aged out), "NO REGION" for a blank region name
  (the lookup is by name; the position alone is
  never turned into a guessed handle), "NO
  POSITION" for an absent (all-zero), non-finite,
  negative, or Z-out-of-range position.
- Send-first, like every action in this shell: the
  activity looks the name up (`lookupRegionHandle`)
  then sends (`teleportTo`); only the send is
  claimed, and TeleportStart/Progress/Failed/Local/
  Finish narrate through the standing listeners,
  routed to the detail view while it is open (the
  place/event rule). A detail closed or replaced
  while the lookup is out drops the send
  ("TELEPORT CANCELLED") instead of firing from a
  view the wearer backed away from. Not connected,
  an unknown region, and a timed-out lookup read
  exactly as the form's send reads them.

Harness section 414, 12 checks, 4892 total.

## Step 361 — classified snapshot

Step 361 landed Dec 15, 2026 (remote
acab02c4a85b57cca73e833b3fb785263b952a5e).

UNVERIFIED-ON-DEVICE: no Quest hardware here;
verified by the probe harness + Android compile
only.

The other half of what step 359 decoded and left
unrendered. The detail record already carried the
snapshot asset id, and the texture-preview panel
plus the trunk `TextureFetcher` over the region's
`GetTexture` capability already existed (the
inventory snapshot preview's path), so no new
wire, no trunk change, and no SEAM entry: the
picture is fetched and drawn exactly as that
preview's is.

- The detail view's free band splits into halves:
  TELEPORT left (step 360's button, half width),
  SNAPSHOT right, the quarters' gap between them
  inert; footer rects unmoved. Teleporting dims
  only its own half; SNAPSHOT is never dimmed —
  its refusals name themselves on tap.
- Pure `VrClassifiedSnapshot`: the asset id is the
  record's own `snapshotId`, read from the
  standing detail each frame so the picture can
  never outlive the record it came from; the
  picture's title is the classified's name as
  sent, or "SNAPSHOT" when none was sent.
- Refusals open and fetch nothing and name
  themselves on the detail status line, in field
  order: "NO DETAIL YET" while no record has
  answered, "NO SNAPSHOT" for a null snapshot id
  (never fetched, never drawn as a blank picture).
- The picture opens over the standing detail on
  the texture-preview panel: LOADING... while the
  fetcher works, the fitted picture when it lands,
  "COULD NOT LOAD" on a failed fetch (reopening
  retries; the fetcher dedups). Not connected and
  a region offering no `GetTexture` capability
  refuse on the picture's own status line
  ("NOT CONNECTED" / "NO GETTEXTURE CAPABILITY")
  instead of loading forever. BACK closes only
  the picture, back to the detail; closing the
  detail, the search, or the panel, or a fresh
  login, clears the picture with them. The parcel
  id is still decoded but not rendered.

Harness section 415, 12 checks, 4904 total.

## Step 364 — delete our own classified

Step 364 landed Dec 15, 2026 (remote
3b450dc50ce7cfb50489236a06b40e4cc4e9d9a0).

UNVERIFIED-ON-DEVICE: no Quest hardware here;
verified by the probe harness + Android compile
only.

Survey: 33 vendored `Messages` builders still
never called by this shell (39 by the prior
runs' wider count); `Messages.classifiedDelete`
(ClassifiedDelete, Low 46) is the flat viewer's
classified delete — the detail (steps 359-361)
could read, teleport to and picture a listing,
but the wearer could not take their own down.
No new wire, no trunk change, no SEAM entry.
Autopilot walk-to-sit stays deferred (movement
failure modes).

- DELETE thirds the detail band — TELEPORT /
  SNAPSHOT / DELETE, gaps inert, footer rects
  unmoved; DELETE lit while armed, dimmed when
  the standing record is not our own (its tap
  still refuses by name, never silent).
- Own listing only, proven from the record: the
  creator id must be the wearer's own agent id.
  Refused whole, nothing sent, in field order:
  NO DETAIL YET, OWN ID UNKNOWN, NOT YOUR
  CLASSIFIED.
- Two taps, the removal discipline: first arms
  (TAP AGAIN TO DELETE CLASSIFIED, arm carries
  the classified id), second sends send-first
  through `RegionConnect.deleteClassified`
  (false when not CONNECTED / no circuit, NOT
  CONNECTED on the status line) and disarms
  either way. A stale arm over a replaced detail
  refuses CLASSIFIED CHANGED - REFRESH FIRST
  and deletes nothing.
- DELETE SENT - GRID DECIDES, never DELETED:
  the grid arbitrates, and the record and its
  search row stand until a fresh answer says
  otherwise — no optimistic local removal.
- Clears on page change, TELEPORT, SNAPSHOT,
  BACK, panel close and fresh login.

Harness section 418, 12 checks, 4940 total;
sections 413/414/415 band checks updated to
thirds.

Next: autopilot walk-to-sit, or another parity
survey. First Quest run still owed; Asset
Blacklist is Joe's call.
