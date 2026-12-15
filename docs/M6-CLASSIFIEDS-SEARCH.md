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

Opening a classified's detail is the named next
step, not silently dropped data claimed as shown.

Harness section 412, 14 checks, 4868 total.
