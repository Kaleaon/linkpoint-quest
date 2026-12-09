# M6 step 118 — events directory search from VR

Dec 8, 2026 (remote 6ebb5087087560885b5a3c95c0dd46cd40dd09e4). The named later chunk from step 104
(docs/M6-FRIEND-ADD-BY-NAME.md) and step 117 (docs/M6-GROUP-SEARCH.md): "Group /
places / events directory search from VR". Groups landed as step 117; events land
here. The teleport view now has an EVENTS button in its title row (top-right, the
membership SEARCH button's geometry mirrored) — first tap latches the arm and
opens the VR keyboard for the text, DONE returns with the draft standing, second
tap sends the events-directory search. The answer opens over the teleport view as
its own view — one row per event, the name with the grid's date string, paged at
nine — and a row tap opens the event's detail (NAME / DATE / HOST / MATURITY) on
the same panel; BACK returns to the list, BACK from the list returns to the
teleport view.

## How the search works

The search rides the same DirFindQuery (Low 31) the people and group searches ride
— the step-117 doc proved the builder and the reply decode — with only the flags
and the packed text changed:

1. The text is typed on the VR keyboard (EVENT_SEARCH_NAME, capped at the shell's
   64 characters as it is typed — the keyboard caps the draft the same way the
   group-search draft caps at the longest group name). A blank draft refuses with
   "TYPE A NAME" and stays armed, so the wearer types a text instead of searching
   nothing.
2. The search goes out as a reliable DirFindQuery carrying our agent + session ids,
   a fresh random query id, the packed text "u|0|<text>" (day "u" for in-progress
   and upcoming events, category ALL = 0 — the base's `ViewerSession.searchEvents`
   packed form), flags DATE_EVENTS = 32 plus all maturities (117440544), and query
   start 0 — 66 body bytes for "u|0|Jazz" (AgentData 32 + QueryID 16 + str1 10 — the
   text, its NUL, and the length byte — + flags 4 + start 4). The reply arrives as
   `Incoming.DirEventsReply` (Low 37) on the `onEventSearchResults` listener, which
   matches the query id and stashes the reply for the frame tick to apply — the
   results replace the rows at once, in the grid's order, and the view says "NO
   EVENTS FOUND" when the grid answered with none. A search that outlives its
   fifteen seconds (the base's `searchEvents` timeout) ages out with "NO ANSWER"
   and the pending search clears, so the wearer retries.
3. A row tap opens the detail: NAME is the event's name, DATE is the grid's date
   string verbatim, HOST is the owner's name resolved live through the
   display-name cache ("Resident" while unresolved, the nameplates' rule — the
   tap also asks for the name, the presence listener's lookup, unless the owner
   id is the zero UUID), MATURITY is the rating's word (PG / MATURE / ADULT, "-"
   for a rating the viewer does not know). A reply landing while the detail is
   open replaces the rows at once, and a detail whose event left the answer falls
   back to the list, never a dead detail.

## The correction to the step-117 claim

The step-117 doc said the remaining searches ride "the same DirFindQuery with
different flags (EVENTS = 8, DATE_EVENTS = 32)". That was true for events only,
and only half true even there:

- Events ride DirFindQuery with DATE_EVENTS = 32 — the modern events form the
  base's `searchEvents` sends, with the packed "day|category|text". EVENTS = 8 is
  the pre-1.21 form (the base's `DirFindFlags` doc says so); nothing here sends it.
- Places do NOT ride DirFindQuery at all: they ride their own query message,
  DirPlacesQuery (Low 33, with Category S8 + SimName), and answer DirPlacesReply
  (Low 35). Places stay the next run's piece, with their own builder and reply —
  the trunk already vendors both, so that step is the same shape as this one.

## The trunk: nothing to port

The `dirFindQuery` builder and the `DirEventsReply` decode were already vendored,
byte-identical to linkpoint-base's, so no trunk file changed and no SEAM entry is
owed. Two vendored imperfections are noted here, not fixed in the trunk (the
family rule — the trunk stays byte-identical, corrections live in the shell's
docs):

- The vendored `Messages.kt` docstring on `dirFindQuery` says events ride
  "flags 8" — the stale pre-1.21 form. The builder takes the flags as a
  parameter, so the shell passes DATE_EVENTS = 32; only the comment is wrong.
- The vendored `DirEventsReply` decode dropped the reply's StatusData block (the
  base reads it for BANNED_WORD and the rest) — closed by M6 step 126
  (docs/M6-EVENT-STATUS.md): the decode reads the block the base's way and the
  view names the grid's note on its status line.

## Honesty rules

- The list is the grid's last answer, read each frame — a reply landing while the
  view is open replaces the rows at once, and a row whose event left the answer
  falls back to nothing, never a dead detail.
- A detail landing while the view is open names its host at once once the cache
  answers; an unresolved host reads "Resident", never a guessed name.
- The empty states are the search's own: "SEARCHING..." while the reply is out,
  "NO EVENTS FOUND" when the grid answered with none, "NO ANSWER" when the reply
  never comes.
- A search in flight makes the EVENTS tap inert — the wearer waits for the grid,
  never queues a second search behind the first. A search that never went out
  ("NOT CONNECTED") stays armed with the draft standing, so the wearer retries.

## Threading

The search, the reply and the open flag are @Volatile: the region scope clears the
search when the reply lands and stashes the resolved reply, while the loop thread
writes the search when it goes out and applies the reply (and ages the search out)
on the frame tick, so one write swaps the whole value — no torn reads. The detail
is the loop thread's own state (an event id, resolved against the live results
each frame). A reply for a search that already timed out or closed drops by query
id; a detail whose event left a new answer clears on the tick that applies it.
Closing the teleport view (BACK, the chat panel, a fresh login, Exit VR) closes
the search view and clears the draft, the search, the reply, the results and the
detail together, so a standing text, a standing arm, or an open detail can never
fire later by surprise.

## What changed

- `app/src/main/kotlin/app/linkpoint/quest/xr/VrEventSearch.kt` (new): the
  pure-Kotlin model — `EVENT_SEARCH_TEXT_MAX_LENGTH` 64, `EVENT_SEARCH_TIMEOUT_MS`
  15 s, `DIR_FIND_FLAGS_DATE_EVENTS` 32 + `DIR_FIND_FLAGS_INCLUDE_ALL_MATURITIES`
  117440512 → `DIR_FIND_FLAGS_EVENTS` 117440544, `packEventSearchText` ("u|0|<text>",
  day + category parameters with the base's defaults), `eventSearchTextValid`,
  `EventSearchSearch` / `EventSearchReply`, `eventSearchTimedOut`,
  `eventMaturityWord` (PG / MATURE / ADULT, null otherwise),
  `eventSearchRowText` ("Name (date)"), `eventSearchDetailLines` (NAME / DATE /
  HOST / MATURITY), `eventSearchPageCount` / `eventSearchPageRows` (nine rows a page).
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrEventSearchPanel.kt` (new): the
  search view — `EventSearchRow`, `EventSearchDetail`, `EventSearchPanelState`,
  `EventSearchPanelHit` (Row / Prev / Next / Back), `EventSearchPanelLayout`
  (rows in the IM thread list's area, footer PREV / BACK / NEXT on the membership
  list's rects, the detail in the member detail's area; in detail mode only BACK
  is a hit), `renderEventSearchPanelPixels` (title "SEARCH EVENTS" with the page
  past the first, "SEARCHING..." / "NO EVENTS FOUND", the detail's title "EVENT"
  with its four lines and BACK alone in the footer).
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrTeleportPanel.kt`: the EVENTS
  button — `TeleportPanelItem.EVENTS`, `eventsButton` (top-right in the title row,
  the membership SEARCH geometry mirrored: 192×32 px at x 784..976, y 16..48),
  `TeleportPanelState.eventSearchArmed`, the button drawn teal and lit while the
  arm is live (`drawTeleportButton` gains a defaulted `lit` flag — the other
  buttons are unchanged).
- `app/src/main/kotlin/app/linkpoint/quest/xr/LoginFormPixels.kt`:
  `EVENT_SEARCH_NAME` — enum entry, label "NAME", formFields exclusion, zero
  rect. A separate field from GROUP_SEARCH_NAME so the two search drafts never
  share state.
- `app/src/main/kotlin/app/linkpoint/quest/session/RegionConnect.kt`: the
  `onEventSearchResults` listener param, the DirEventsReply dispatch arm,
  `searchEventsByName` (the people/group search's builder, only the flags and
  the packed text differ).
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`: the search flow —
  state vars (arm, draft + cursor, @Volatile search / reply / open flag, results,
  page, status + error, detail id, last-pixels / last-state cache); the pixels
  provider search branch before the teleport branch (rows built from the live
  values each frame, the detail resolved from the live results with the host name
  from the display-name cache); the click block before the teleport block (row →
  detail open + host lookup, Prev / Next, Back → detail close or search close);
  the EVENTS check in the teleport branch (in-flight → inert; unarmed → arm +
  open keyboard on EVENT_SEARCH_NAME with "TYPE A NAME"; armed →
  `searchEventsByName()`); `searchEventsByName()` + `clearEventSearch()` beside
  the group-search helpers; `onEventSearchTick()` on the frame tick after
  `onGroupSearchTick()`; the `onEventSearchResults` listener (query-id match,
  stash reply); the keyboard DONE / edit / snapshot / unreachable arms for
  EVENT_SEARCH_NAME; `clearEventSearch()` in the teleport view's BACK, in
  `closeChatPanel`'s teleport block, and in the fresh-region clear.
- `tools/ProbeHarness.kt`: section 172 (21 checks) + the new imports.
- `hidden_files/verify.sh`: the step-118 header note + `VrEventSearch.kt` +
  `VrEventSearchPanel.kt` in the PURE list.

## What is NOT here

- Places directory search from VR — landed as step 119 (docs/M6-PLACE-SEARCH.md):
  DirPlacesQuery (Low 33) with Category + SimName, answering DirPlacesReply (Low
  35); the builder and the decode were already vendored, so it was this step's
  shape on the other query.
- Teleport to an event from its row — landed as step 121
  (docs/M6-EVENT-TELEPORT.md): the EventInfo template port
  (EventInfoRequest Low 179 / EventInfoReply Low 180) + the
  TELEPORT button on the event detail, teleporting to the
  reply's global position.
- Browse-all with an empty query — landed as step 128
  (docs/M6-EVENT-BROWSE.md): the second EVENTS tap with a
  blank draft sends the deliberate empty-query browse
  (packed "u|0|"), and the view titles itself "BROWSE
  EVENTS" while it runs.
- The reply's StatusData (BANNED_WORD and the rest) — closed by M6 step 126
  (docs/M6-EVENT-STATUS.md): the decode reads the block the base's way and the
  view names the grid's note on its status line.
- First run on a Quest.

## Verification

Harness section 172 (22 checks, harness 2411 total): the model (blank / typed
text, the 64-char cap, the pack default + explicit day/category + trim, the
timeout not-due / at-15s / after, null never due; the row text; the maturity
words 0/1/2 + unknown null; the detail lines incl. "-" for an unknown rating;
paging at nine — 20 results in 3 pages); the wire (dirFindQuery body
field-for-field — Low 31 + reliable, AgentData + QueryID + str1 "u|0|Jazz" +
flags = 117440544 + start = 0, 66 bytes for the packed text — the str1 NUL
included; the number relations DirFindQuery 31, DirEventsReply == DirPeopleReply
+ 1; DirEventsReply decode including the blank-name skip
until M6 step 131 dropped it — the decode now carries a
blank-name hit, section 172 pins the carry); the connect
(searchEventsByName sends + returns the query id; null + sends nothing when not
connected / no circuit / blank; the listener delivery + the null-listener drop);
the panel (EVENTS hit at the title-row rect, null beside it, the render differing
lit vs unlit; the search hits Row / Prev / Next / Back, null on the title and
status line; detail mode taking BACK only; the renders SEARCHING... / NO EVENTS
FOUND / rows, the detail render differing from the list and from another host's
detail); the keyboard field (EVENT_SEARCH_NAME zero rect, label "NAME"). The
Android compile + NDK compile + host probes + M2 verify ride `verify.sh`, as
usual. First run on a Quest is still owed.

## Still owed

- First run on a Quest.
- Places directory search from VR — landed as step 119 (docs/M6-PLACE-SEARCH.md).
- Teleport to an event from its row — landed as step 121 (docs/M6-EVENT-TELEPORT.md).
- A manual refresh while our own profile is open (the edit band is full — the
  halves — so it stays a layout decision).
- The base mask on the inspector — landed as step 155 (docs/M6-OBJECT-INSPECT-BASE-PERMS.md).

## Next

Unlisted — the teleport view now searches as well as moves; the next genuinely
workable M6 piece is the next run's call.
