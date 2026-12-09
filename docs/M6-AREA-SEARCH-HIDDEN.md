# M6 step 171 — mark derendered objects in Area Search results

Dec 9, 2026 (remote befe72541e0846bf2b35a1bae9a8ad7a7baabeac). The step-150 doc's named
non-goal, closed: the objects list marked a hidden row
" (HIDDEN)" and dimmed it, but a search hit for the
same object read like any other row — the wearer who
hid a wall to see past it could not tell, from the
search, that it was the hidden one. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## What it is

The Area Search results now carry the derendered
set's mark: a hit whose full id stands in this
session's derendered set reads " (HIDDEN)" at the end
of its row and draws dim, the objects list's rule.
The filter never drops a hit — a hidden object still
lists, still pages, and still opens its inspector on a
tap, whose button reads SHOW. The mark is the only
difference: the search is a way to find objects, and
a hidden one is still an object the wearer may want
to unhide.

## What landed

- The model (`quest/xr/VrAreaSearch.kt`):
  `AreaSearchHit` gains `hidden: Boolean = false`;
  `areaSearchHits` gains `derendered: Set<UUID> =
  emptySet()` (before `ownerNameOf`, so every
  existing call still compiles) and marks each hit
  `hidden = id in derendered`; `areaSearchRowText`
  appends " (HIDDEN)" for a hidden hit — its own
  suffix in the named branch, the list text's own
  hidden mark in the nameless branch.
- The results render
  (`quest/xr/VrAreaSearchPanel.kt`):
  `renderAreaSearchResultsPixels` draws a hidden
  row dim (`LABEL_TEXT`) and a shown row bright
  (`VALUE_TEXT`) — the objects panel's rule, and
  every hit still carries a full id, so every row
  still opens an inspector.
- The activity (`QuestVrActivity.kt`): both
  `areaSearchHits` call sites — the pixels provider
  and the click dispatch — pass `derendered =
  derendered.ids`. The pixels provider caches on
  `AreaSearchResultsState` equality, and the hit is
  a data class carrying `hidden`, so a hide / show
  toggle re-renders the results the frame it lands
  — the inspector's own cache rule, the step-150
  note's mechanism, applied to the search.

## What is NOT here

- No hiding from the search: HIDE / SHOW stays on
  the inspector — the search is a finder, and the
  inspector is where an object is acted on. A tap
  still opens the inspector for the hidden object.
- No filter for hidden objects: the search lists
  every match, hidden or not — hiding is a draw
  state, not a search criterion, and a hidden
  object the wearer wants back is found by
  searching for it.
- No persistence: the mark rides the session-only
  derendered set, so a fresh login starts empty —
  the base's rule, and the Asset Blacklist stays
  the persisted route, only if Joe wants it.

## Verification

Host-verified by ProbeHarness section 225 (5 checks,
harness 3086 total): the hits — a hit in the set
carries `hidden` and the other does not, and no set
leaves every hit shown; the row text — " (HIDDEN)"
appended for a hidden hit, named or not, and a shown
hit unchanged; the cache — a hidden hit and the same
hit shown are different rows, so the pixel cache
re-renders on a hide; the render — a hidden row
draws dim and a shown row bright in their own row
bands. The Android compile + NDK compile + host
probes + M2 verify ride `verify.sh`, as usual. No
new wire, no trunk change, so no SEAM entry is owed.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted,
  only if Joe wants it.

## Next

Unlisted — a hidden object now reads hidden
wherever it lists; the next genuinely workable M6
piece is the next run's call.
