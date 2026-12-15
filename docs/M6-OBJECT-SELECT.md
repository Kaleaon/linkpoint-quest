# M6 step 357 — object select, full properties, the creator row

Step 357 landed Dec 14, 2026 (remote 5d02984dc3886a9e346c6935336a3de1a751e604).

UNVERIFIED-ON-DEVICE: no Quest hardware here; verified
by the probe harness + Android compile only.

## Survey

Candidates from step 356's tail, weighed:

- **Autopilot walk-to-sit** — locomotion steering over
  the follow machinery; bigger than one step and its
  failure modes are movement, not a panel.
- **Classifieds search** — `dirClassifiedQuery`
  (Low 39) + the `DirClassifiedReply` (Low 41) decode
  are vendored, but there is no surface at all: a new
  search view is the event-search shape (~1,100 lines
  model+panel) plus keyboard field and reply routing.
  Its own step, not a small one.
- **Parcel access adding** — needs a resident picker:
  keyboard field, people-search reply routing beside
  friend-add/people-search, exact-match, then the
  whole-list send. Genuine, but the plumbing is the
  step; deferred.
- **Object select full properties** — chosen. The
  inspector rode only RequestObjectPropertiesFamily /
  ObjectPropertiesFamily (Medium 5/10), which never
  carries the creator — the flat viewer's properties
  floater leads with Creator beside Owner, and this
  shell could not name who made anything.
  `Messages.objectSelect` (Low 110) /
  `objectDeselect` (Low 111) and the full
  ObjectProperties (Medium 9) decode sat vendored
  with no caller and no RegionConnect dispatch.
  Outbound survey re-run: 45 never-called builders
  (object-build, parcel-buy/deed/reclaim,
  classified/pick edit families among them — trunk
  surfaces this shell has no view for; drops proven
  by the absence of any panel to hang them on).

No trunk change, no SEAM entry owed: every wire piece
was already vendored.

## What landed

- `ObjectInspectEntry.creatorId` (null = not yet
  answered; the Family reply carries none).
  `VrObjectInspect.withFullProperties` merges a full
  record: shared fields take the full reply's values,
  the creator lands, and a null owner/group/creator
  (the decode's zero) keeps the standing value rather
  than erasing what Family already named. Loading /
  failed narration stands — the Family request owns
  it. `withEntry` preserves a landed creator across a
  Family refresh, so the row never blanks back to
  unknown while the re-select is in flight.
- `RegionConnect.selectObject` / `deselectObject`
  send-first over Low 110/111, false when not
  CONNECTED / no circuit / non-positive local id;
  `Incoming.ObjectProperties` dispatched to the new
  `onObjectProperties` listener.
- Activity: a refresh selects by the local id the
  live snapshot carries at send time (a tap's local
  id goes stale on a region crossing — the contents
  view's rule); no snapshot row or a refused select
  is harmless, the Family record stands and CREATOR
  reads "-". Closing the inspector, or opening
  another object, deselects; a fresh login forgets
  the selection (it died with the old circuit). An
  unresolved creator asks the display-name cache
  like the owner does.
- Panel: CREATOR row between OWNER and GROUP —
  "CREATOR: <name>", "Resident" unresolved, "-" until
  the full properties answer (never a claim the
  object made itself). The field rows re-pitch
  28 -> 25 px from OWNER to BASE PERMS to make the
  row (OWNER 164 … BASE PERMS 364, ends 389, clear of
  BACK at 392); NAME and the DESCRIPTION area stand.
  CREATOR joins NAME/OWNER/GROUP in fitting whole by
  stepping down. The two old pitch harness checks
  were updated to the new pitch (this step's own
  layout change).

Touch/sit names ride the full record too; they are
script-facing labels and stay unrendered — a row for
them is a later call, not silently dropped data
claimed as shown.

Harness section 411, 12 checks, 4854 total.
