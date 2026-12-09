# M6 step 119 — places directory search from VR

Dec 8, 2026 (remote ecbc3f2bb65e357d10e3c7bfcdc230a807c04116). The named later chunk from step 104
(docs/M6-FRIEND-ADD-BY-NAME.md), step 117 (docs/M6-GROUP-SEARCH.md) and step 118
(docs/M6-EVENT-SEARCH.md): "Group / places / events directory search from VR".
Groups landed as step 117, events as step 118; places land here, and the trio is
done. The teleport view now has a PLACES button in its title row (top-left, the
EVENTS geometry mirrored) — first tap latches the arm and opens the VR keyboard
for the text, DONE returns with the draft standing, second tap sends the
places-directory search. The answer opens over the teleport view as its own view
— one row per place, the name with its dwell, paged at nine — and a row tap
opens the place's detail (NAME / FOR SALE / AUCTION / DWELL) on the same panel;
BACK returns to the list, BACK from the list returns to the teleport view.

## How the search works

The search rides DirPlacesQuery (Low 33) — the one directory family with its own
query message, not DirFindQuery — the base's `ViewerSession.searchPlaces` shape:

1. The text is typed on the VR keyboard (PLACE_SEARCH_NAME, capped at the shell's
   64 characters as it is typed — the keyboard caps the draft the same way the
   event-search draft caps). A blank draft refuses with "TYPE A NAME" and stays
   armed, so the wearer types a text instead of searching nothing. The shell
   refuses a blank draft even though the base's `searchPlaces` allows an empty
   text (the viewer's places panel opens with an all-Linden-places query that has
   none) — a deliberate empty-query browse is a later chunk, not a silent
   default.
2. The search goes out as a reliable DirPlacesQuery carrying our agent + session
   ids, a fresh random query id, the trimmed text, flags DWELL_SORT = 1024 plus
   all maturities (117441536 — the base's `searchPlaces` default), category ANY
   (-1, parcels of every category — the base's `ParcelCategory.ANY`), an empty
   SimName (queries by region name are no longer supported in the official
   viewer, per the base's `dirPlacesQuery` doc), and query start 0 — 65 body
   bytes for "park" (AgentData 32 + QueryID 16 + str1 6 — the text, its NUL, and
   the length byte — + flags 4 + category 1 + str1 2 for the empty SimName +
   start 4). The reply arrives as `Incoming.DirPlacesReply` (Low 35) on the
   `onPlaceSearchResults` listener, which matches the query id and stashes the
   reply for the frame tick to apply — the results replace the rows at once, in
   the grid's order, and the view says "NO PLACES FOUND" when the grid answered
   with none. A search that outlives its fifteen seconds (the base's
   `searchPlaces` timeout) ages out with "NO ANSWER" and the pending search
   clears, so the wearer retries.
3. A row tap opens the detail: NAME is the place's name, FOR SALE / AUCTION are
   the reply's own booleans (YES / NO), DWELL is the grid's traffic figure
   (a whole number drops its ".0" — "12" reads better than "12.0" on a row).
   A reply landing while the detail is open replaces the rows at once, and a
   detail whose place left the answer falls back to the list, never a dead
   detail. No name lookup is owed: the reply carries the place's own name, and
   nothing else names it.

## The trunk: nothing to port

The `dirPlacesQuery` builder and the `DirPlacesReply` decode were already
vendored, byte-identical to linkpoint-base's in body, so no trunk file changed
and no SEAM entry is owed. Three vendored imperfections are noted here, not
fixed in the trunk (the family rule — the trunk stays byte-identical,
corrections live in the shell's docs):

- The vendored `Wire.kt` comment on the directory run says DirFindQuery is "the
  ONE query message" for places too — wrong for places, which ride DirPlacesQuery
  (Low 33). The comment is stale; the builder exists and is used.
- The vendored `dirPlacesQuery` default flags (0x401) are NOT the base's
  `searchPlaces` default (117441536 = DWELL_SORT plus all maturities). The
  builder takes the flags as a parameter, so the shell passes the base's flags
  explicitly; only the default is wrong.
- The vendored `DirPlacesReply` decode carries the reply's
  StatusData block since M6 step 127 (docs/M6-PLACE-STATUS.md)
  and every hit the base's way since M6 step 130
  (docs/M6-PLACE-BLANK-NAMES.md) — a blank-named place lists
  as "UNNAMED" and a null-id place's TELEPORT refuses "NO
  PLACE ID" instead of asking the dataserver about the zero
  UUID. The trunk's `dirPlacesQuery` default flags (0x401) are
  NOT the base's `searchPlaces` default (117441536) — the shell
  passes the base's flags explicitly, so the default never rides.

## Honesty rules

- The list is the grid's last answer, read each frame — a reply landing while the
  view is open replaces the rows at once, and a row whose place left the answer
  falls back to nothing, never a dead detail.
- The empty states are the search's own: "SEARCHING..." while the reply is out,
  "NO PLACES FOUND" when the grid answered with none, "NO ANSWER" when the reply
  never comes.
- A search in flight makes the PLACES tap inert — the wearer waits for the grid,
  never queues a second search behind the first. A search that never went out
  ("NOT CONNECTED") stays armed with the draft standing, so the wearer retries.
- The dwell is the grid's traffic figure, shown verbatim — the shell never
  re-sorts by it, and the row order is the grid's order.

## Threading

The search, the reply and the open flag are @Volatile: the region scope clears
the search when the reply lands and stashes the resolved reply, while the loop
thread writes the search when it goes out and applies the reply (and ages the
search out) on the frame tick, so one write swaps the whole value — no torn
reads. The detail is the loop thread's own state (a parcel id, resolved against
the live results each frame). A reply for a search that already timed out or
closed drops by query id; a detail whose place left a new answer clears on the
tick that applies it. Closing the teleport view (BACK, the chat panel, a fresh
login, Exit VR) closes the search view and clears the draft, the search, the
reply, the results and the detail together, so a standing text, a standing arm,
or an open detail can never fire later by surprise.

## What changed

- `app/src/main/kotlin/app/linkpoint/quest/xr/VrPlaceSearch.kt` (new): the
  pure-Kotlin model — `PLACE_SEARCH_TEXT_MAX_LENGTH` 64,
  `PLACE_SEARCH_TIMEOUT_MS` 15 s, `DIR_FIND_FLAGS_DWELL_SORT` 1024 +
  `DIR_FIND_FLAGS_INCLUDE_ALL_MATURITIES` 117440512 → `DIR_FIND_FLAGS_PLACES`
  117441536, `PLACE_SEARCH_CATEGORY_ANY` -1, `placeSearchTextValid`,
  `PlaceSearchSearch` / `PlaceSearchReply`, `placeSearchTimedOut`,
  `formatDwell` (whole numbers drop ".0"), `placeSearchRowText` ("Name (DWELL
  n)"), `placeSearchDetailLines` (NAME / FOR SALE / AUCTION / DWELL),
  `placeSearchPageCount` / `placeSearchPageRows` (nine rows a page).
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrPlaceSearchPanel.kt` (new): the
  search view — `PlaceSearchRow`, `PlaceSearchDetail`, `PlaceSearchPanelState`,
  `PlaceSearchPanelHit` (Row / Prev / Next / Back), `PlaceSearchPanelLayout`
  (rows in the IM thread list's area, footer PREV / BACK / NEXT on the membership
  list's rects, the detail in the member detail's area; in detail mode only BACK
  is a hit), `renderPlaceSearchPanelPixels` (title "SEARCH PLACES" with the page
  past the first, "SEARCHING..." / "NO PLACES FOUND", the detail's title "PLACE"
  with its four lines and BACK alone in the footer).
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrTeleportPanel.kt`: the PLACES
  button — `TeleportPanelItem.PLACES`, `placesButton` (top-left in the title row,
  the EVENTS geometry mirrored: 192×32 px at x 48..240, y 16..48),
  `TeleportPanelState.placeSearchArmed`, the button drawn teal and lit while the
  arm is live.
- `app/src/main/kotlin/app/linkpoint/quest/xr/LoginFormPixels.kt`:
  `PLACE_SEARCH_NAME` — enum entry, label "NAME", formFields exclusion, zero
  rect. A separate field from EVENT_SEARCH_NAME so the two search drafts never
  share state.
- `app/src/main/kotlin/app/linkpoint/quest/session/RegionConnect.kt`: the
  `onPlaceSearchResults` listener param, the DirPlacesReply dispatch arm,
  `searchPlacesByName` (a reliable DirPlacesQuery, Low 33, the base's
  `searchPlaces` shape — flags, category, empty SimName, start 0).
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`: the search flow —
  state vars (arm, draft + cursor, @Volatile search / reply / open flag, results,
  page, status + error, detail id, last-pixels / last-state cache); the pixels
  provider search branch before the event-search branch (rows built from the live
  values each frame, the detail resolved from the live results); the click block
  before the event-search block (row → detail open, Prev / Next, Back → detail
  close or search close); the PLACES check in the teleport branch (in-flight →
  inert; unarmed → arm + open keyboard on PLACE_SEARCH_NAME with "TYPE A NAME";
  armed → `searchPlacesByName()`); `searchPlacesByName()` + `clearPlaceSearch()`
  beside the event-search helpers; `onPlaceSearchTick()` on the frame tick after
  `onEventSearchTick()`; the `onPlaceSearchResults` listener (query-id match,
  stash reply); the keyboard DONE / edit / snapshot arms for PLACE_SEARCH_NAME;
  `clearPlaceSearch()` in the teleport view's BACK, in `closeChatPanel`'s
  teleport block, and in the fresh-region clear.
- `tools/ProbeHarness.kt`: section 173 (22 checks) + the new imports.
- `hidden_files/verify.sh`: the step-119 header note + `VrPlaceSearch.kt` +
  `VrPlaceSearchPanel.kt` in the PURE list.

## What is NOT here

- Teleport to a place from its row — landed as step 120
  (docs/M6-PLACE-TELEPORT.md): the ParcelInfoRequest (Low 54) /
  ParcelInfoReply (Low 55) template port + the TELEPORT button on
  the detail, asking the dataserver for the parcel's position and
  teleporting to it when the reply lands.
- Browse-all with an empty query — landed as step 129
  (docs/M6-PLACE-BROWSE.md): the second PLACES tap with a
  blank draft sends the deliberate empty-query browse (a
  reliable DirPlacesQuery, Low 33, 61 body bytes) instead
  of refusing "TYPE A NAME"; the view titles itself
  "BROWSE PLACES" and reads "BROWSING..." while the reply
  is out. The shell no longer refuses a blank draft.
- The reply's StatusData (BANNED_WORD and the rest) — landed as step 127
  (docs/M6-PLACE-STATUS.md): the vendored decode now reads the block the
  base's way, and the view names a refusal on its status line in red.
- First run on a Quest.

## Verification

Harness section 173 (22 checks, harness 2433 total): the model (blank / typed
text, the 64-char cap, the flags 117441536 + DWELL_SORT 1024 + category ANY -1,
the timeout not-due / at-15s / after, null never due; the dwell format 12.5 /
12 / 0 / 0.25; the row text; the detail lines incl. FOR SALE YES / AUCTION NO;
paging at nine — 20 results in 3 pages); the wire (dirPlacesQuery body
field-for-field — Low 33 + reliable, AgentData + QueryID + str1 "park" + flags =
117441536 + category -1 as U8 255 + empty SimName + start = 0, 65 bytes for the
query text — the str1 NULs included; the number relations DirPlacesQuery 33,
DirPlacesReply 35 == DirPeopleReply - 1; DirPlacesReply decode including the
blank-name skip); the connect (searchPlacesByName sends + returns the query id;
null + sends nothing when not connected / no circuit / blank; the listener
delivery + the null-listener drop); the panel (PLACES hit at the title-row
top-left rect, null beside it, EVENTS still top-right; the render differing lit
vs unlit; the search hits Row / Prev / Next / Back, null on the title and
status line; detail mode taking BACK only; the renders SEARCHING... / NO PLACES
FOUND / rows, the detail render differing from the list and from another
for-sale value); the keyboard field (PLACE_SEARCH_NAME zero rect, label "NAME").
The Android compile + NDK compile + host probes + M2 verify ride `verify.sh`, as
usual. First run on a Quest is still owed.

## Still owed

- First run on a Quest.
- A manual refresh while our own profile is open (the edit band is full — the
  halves — so it stays a layout decision).
- The base mask on the inspector — landed as step 155 (docs/M6-OBJECT-INSPECT-BASE-PERMS.md).

## Next

Unlisted — the teleport view now searches places as well as events, and a
place's detail teleports to it (step 120, docs/M6-PLACE-TELEPORT.md); the
directory-search trio the step-104 doc owed is done (people step 104, groups
step 117, events step 118, places step 119). The next genuinely workable M6 piece
is the next run's call.
