# M6 step 144 — the Area Search scope: child prims + attachments from VR

Dec 8, 2026 (remote 38da7aa945d564568c04c7e632c079bcab9715a3). The named later chunk from
docs/M6-AREA-SEARCH.md "What is NOT here": "No root-only
toggle: the roots pass is fixed, Firestorm's default —
attachments are children, so they never list. An
attachment is reached by finding its root and opening the
inspector, as on the flat screen." This step is that
chunk: the search's scope is now a choice, not a fixed
pass. Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The pure-Kotlin scope model (`quest/xr/VrAreaSearch.kt`):
  `AreaSearchScope` (ROOTS / PRIMS / ALL, `next()` cycling
  ROOTS → PRIMS → ALL, `label()` — "ROOTS ONLY" / "CHILD
  PRIMS" / "ALL OBJECTS") + `AreaSearchQuery.rootOnly` /
  `includeAttachments` (the base's `AreaQuery` flags, same
  meanings, same defaults: roots only true, attachments
  false) + `fromDrafts` taking the scope + the derived
  `scope` (the round-trip of the drafts' scope) +
  `withScope` + `areaSearchScopeWord` ("" for ROOTS, so
  the step-143 header / done lines stand unchanged;
  "PRIMS" / "ALL" otherwise).
- `areaSearchCandidates` now takes the query — the base's
  `isAreaCandidate` field-for-field: avatars excluded
  (the simulator sends no ObjectPropertiesFamily for
  them), roots only under ROOTS (`parentId == 0`,
  Firestorm's "exclude child prims" default), child prims
  under PRIMS, attachments under ALL (the base's separate
  `includeAttachments` flag, only reachable with
  `rootOnly` false), and only objects with a full id. The
  attachment test is `isAreaSearchAttachment` — the base's
  `SceneStore.isAttachment` rule read off the snapshot
  list the shell holds instead of the store (`parentId !=
  0` and the parent is an avatar here; an object whose
  parent never arrived is not an attachment, so an
  orphaned child still lists under PRIMS). Nearest first,
  capped at the objects list's 300, as before — and the
  snapshot already carries world positions (the session
  composes a parented object's world transform before
  handing it over), so a child's distance is true even
  under PRIMS.
- The lines name the scope past ROOTS:
  `areaSearchHeaderLine` reads `BROWSE - PRIMS - 128
  RESULTS` / `NAME "chair" - PRIMS - 12 RESULTS`, and
  `areaSearchDoneLine` reads `BROWSE ALL PRIMS` /
  `BROWSE ALL OBJECTS` for the browse and `SEARCH NAME
  "chair" - PRIMS` for a filtered search.
- The form's SCOPE button (`quest/xr/VrAreaSearchPanel.kt`):
  `AreaSearchPanelHit.Scope` + `scopeButton` full width in
  the free band below the action row (the step-61 COMPOSE
  geometry: the action row ends at y 0.6954 and the status
  line sits at y 0.935, so the band between them holds one
  full-width row without touching either) + `formHitAt`
  taking it + `AreaSearchFormState.scope` + the renderer
  drawing it teal with the label `SCOPE: <label>`, the
  scope the next SEARCH will run.
- The activity wiring (`QuestVrActivity.kt`): the
  `areaSearchScope` volatile (ROOTS until the wearer taps
  it), the SCOPE dispatch cycling it (no re-ask rides the
  tap — a scope flipped with results open takes effect on
  the next search, never mid-results, so the ask still
  happens once, at SEARCH time, over the scoped
  candidates), `runAreaSearch` building the query from the
  drafts at the standing scope, the results provider and
  the results click branch passing the standing query into
  the candidates, and the scope resetting with the drafts
  on every close site and on opening the form fresh.

## What is NOT here

- No directory query: the search runs over the live
  snapshot, not the grid's search service — it finds only
  objects the region has already told the viewer about,
  the same 300 the objects list sees. An object outside
  the snapshot's range is not found, and the search never
  asks the grid for more.
- No saved searches, no history: the drafts and the scope
  stand while the form is open and clear with the panel. A
  SEARCH tap with all three fields blank is the browse,
  not an error — at the standing scope.
- No avatar scope: avatars never list, at any scope — the
  base's `includeAvatars` stays false, Firestorm's rule
  ("Avatars are spechiel objects that don't have normal
  properties" — fsareasearch.cpp, isSearchableObject).
  Residents are found on the radar and the people search,
  not here.
- No distance bounds: the base's `AreaQuery.minDistance` /
  `maxDistance` are still uncarried — the wearer reads
  distance on every row already, and a near / far bound
  is a later chunk if the wearer asks for it.
- The activity's wiring (the providers, the dispatch, the
  close sites) is covered by the Android compile, not the
  harness — the panel draws through the activity's pixel
  provider, so no render check can pin it.

## Verification

Host-verified by ProbeHarness section 198 (13 checks, harness
2718 total): the scope cycle and its labels; the query
flags carrying the scope and round-tripping (fromDrafts,
withScope, the derived scope); the candidates under ROOTS
(re-pin: roots only, children and attachments still
dropped), under PRIMS (child prims kept, attachments and
avatars dropped, an orphaned child kept, an id-less child
dropped, nearest first), and under ALL (attachments kept,
avatars still never listed); the attachment test reading
the parent off the list (an unknown parent is not an
attachment); the hits under PRIMS naming a child prim
from its properties; the header and done lines naming the
scope past ROOTS and standing unchanged at ROOTS; the
scope word; the form hit test (the SCOPE button, the gaps
above and below it miss, SEARCH / BACK still read); the
form render (the SCOPE button teal, the three scopes
drawing differently); the candidates under PRIMS still
capped at 300, nearest first. The activity wiring is
covered by the Android compile.

## Still owed

- First run on a Quest.

## Next

Unlisted — the Area Search now lists what the wearer
asks it to list, roots, child prims, or everything the
region carries; the next genuinely workable M6 piece is
the next run's call.
