# M6 step 143 — the name-filtered Area Search from VR

Dec 8, 2026 (remote 5ab975b8b78d1c2a5dc836e4b12439696e2d886e). The named later chunk from
docs/M6-OBJECTS.md "What is NOT here": "The name-filtered
Area Search (the base's `AreaSearch.kt`, design §14 U-51):
this list is the flat screen's unfiltered list, not a search
— the wearer finds an object by distance, not by typing its
name. The search — the name / owner / description filters
joined to the properties store, with the session asking for
properties before searching — is the named later chunk."
This step is that chunk. Still UNVERIFIED-ON-DEVICE: first
run on a Quest.

## What landed

- The pure-Kotlin `VrAreaSearch.kt` (`quest/xr/`):
  `AreaSearchQuery` (name / ownerName / description, all
  optional; `fromDrafts` trims, a blank draft is no filter;
  `isBrowse` when none stands), `areaSearchCandidates`
  (roots only — `parentId == 0`, the attachments are children
  so the roots pass drops them, Firestorm's "exclude child
  prims" default — non-avatars with a full id, nearest
  first with a null distance last, capped at the objects
  list's 300 — one candidate list for the ask and the
  search, the base's rule), `areaSearchMissingProperties`
  (no cached entry, no request in flight; a failed id
  re-asks on a new SEARCH tap — the inspector's retry rule,
  `markLoading` clearing the failure — capped at the base's
  762 in-flight bound, a guard since the candidates are
  already capped at 300), `areaSearchHits` (the base's
  `searchArea` rules field-for-field: case-insensitive
  substring on name / owner name / description, an object
  whose properties never arrived matches nothing while any
  property filter stands, an unresolved owner name matches
  nothing, the filters AND, a blank query is the browse of
  the roots — results in candidate order, the shell sorts),
  `areaSearchRowText` (the name first when the hit has one
  — `"Red Chair" - Prim #12 - 12 m` — else the objects-list
  text verbatim), `areaSearchStillLoading` (any asked id
  still marked loading), `areaSearchHeaderLine` (the
  standing filters over the count — `NAME "chair" - 12
  RESULTS`, or `BROWSE - 128 RESULTS` when none stands),
  `areaSearchDoneLine` (the first standing filter, or
  `BROWSE ALL ROOTS`), and the 9-row paging over
  `OBJECTS_LIST_ROWS`.
- The panel (`VrAreaSearchPanel.kt`): the form (three
  keyboard fields — NAME, OWNER, DESCRIPTION, the
  teleport-field shape: the label above the box, the value
  with the caret, "TAP TO TYPE" while empty — plus SEARCH
  and BACK, the form's action row) and the results (the
  objects-list shape: the rows, the header band carrying the
  query line, the footer PREV / BACK / NEXT; a row tap
  opens the inspector for that hit's full id). The empty
  states are the people-search idiom: "SEARCHING..." while
  any asked id is still loading, "NO OBJECTS FOUND" once
  the run has no match.
- The objects view (`VrObjectsPanel.kt`): a SEARCH button
  in the title row (the friends-list SEARCH geometry,
  top-right) opens the search form with blank drafts; the
  rows and the footer are untouched.
- The keyboard fields (`LoginFormPixels.kt`):
  `AREA_SEARCH_NAME` (63, the SL object-name cap),
  `AREA_SEARCH_OWNER` (63, the legacy full name),
  `AREA_SEARCH_DESCRIPTION` (127, the SL description cap)
  — three new `LoginFormField` entries, zero rects (the
  panel draws them), listed with the other views.
- The activity (`QuestVrActivity.kt`): the form and results
  state (three drafts + cursors, the standing query, the
  asked ids, the page, the status), the pixels-provider
  branch before the objects' (the results derive live each
  frame from the snapshot + the inspect cache, so a reply
  landing while the view is open adds its rows the frame it
  lands), the click-dispatch branch before the objects'
  (a field tap opens the keyboard prefilled with the
  standing draft; SEARCH runs the search; a result row
  opens the inspector), `runAreaSearch` (asks properties
  for the missing candidates over the existing
  `requestObjectProperties` — `markLoading` first, a failed
  send marked failed — warms the owner names of the cached
  entries, sets the query and the results mode), and the
  close sites (the chat panel, the radar panel, and the
  fresh-login reset all clear the search, the drafts and
  the query going with the view they belong to).

No new wire, no trunk file changed, so no SEAM entry is
owed. Only the sends the viewer already had:
`RequestObjectPropertiesFamily` via `requestObjectProperties`.

## Why the search asks before it searches

The base's `ViewerSession.searchArea` asks properties first
because a filter cannot be answered from the snapshot: the
snapshot carries positions and text, not names,
descriptions, or owners. The ask is one request per
candidate, deduped, bounded — and a search with no property
filter does not fetch properties at all: the browse lists
the roots from the snapshot alone, and the inspector's cache
is the properties store, so a second search reuses whatever
the first one fetched. The ask is the only grid traffic the
step adds, and it rides the request the objects list already
sends for a tapped row.

## What is NOT here

- No directory query: the search runs over the live
  snapshot, not the grid's search service — it finds only
  objects the region has already told the viewer about, the
  same 300 the objects list sees. An object outside the
  snapshot's range is not found, and the search never asks
  the grid for more.
- No root-only toggle: the roots pass is fixed, Firestorm's
  default — attachments are children, so they never list.
  An attachment is reached by finding its root and opening
  the inspector, as on the flat screen. Landed as step 144
  (docs/M6-AREA-SEARCH-SCOPE.md): the SCOPE button cycles
  ROOTS → PRIMS → ALL, the base's `rootOnly` /
  `includeAttachments` flags.
- No saved searches, no history: the drafts stand while the
  form is open and clear with the panel. A SEARCH tap with
  all three fields blank is the browse, not an error.
- The owner filter matches the resolved display name, never
  the legacy name the grid stores: the owner id the cache
  holds resolves through `resolveDisplayNames`, and while
  that resolution is in flight the name is unresolved and
  matches nothing — the wearer taps SEARCH again once the
  names land. The owner id is never matched against the
  typed text directly.
- The activity's wiring (the providers, the dispatch, the
  close sites) is covered by the Android compile, not the
  harness — the panel draws through the activity's pixel
  provider, so no render check can pin it.

## Verification

Host-verified by ProbeHarness section 197 (20 checks, harness
2705 total): the candidates (roots only — a child, an avatar
and an id-less object all dropped; nearest first, capped at
300); the ask (cached and in-flight excluded, a failed id
re-asked); the filters (name case-insensitive, no entry
matching nothing while a filter stands, owner by resolved
name with unresolved matching nothing, description, the
filters ANDed, a blank query browsing every candidate named
or not); the hits (nearest first, capped at 300); the row
text (named first, the list text verbatim without one); the
loading (an asked id still loading, answered and failed both
clear); the header and DONE lines (the filters named, the
browse named when none stands); the paging (clamped past
either end); the objects SEARCH button (hits, the old probes
still read); the form and results hit tests (three fields,
SEARCH, BACK, rows, footer, the header band and the gaps
miss); the renders (the typed value and the SEARCH button
draw, the searching and found-nothing states differ). The
activity wiring is covered by the Android compile.

## Still owed

- First run on a Quest.
- The group mask on the object inspector — landed as step
  116 (docs/M6-OBJECT-INSPECT-GROUP-PERMS.md); do not copy
  this item forward as owed.
- A manual refresh while our own profile is open — landed as
  step 122 (docs/M6-OWN-PROFILE-REFRESH.md).

## Next

Unlisted — the wearer can now find an object by name, owner
or description instead of by distance alone; the next
genuinely workable M6 piece is the next run's call.
