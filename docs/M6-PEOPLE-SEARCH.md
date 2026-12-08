# M6 step 135 — the people directory search view from VR

Dec 8, 2026 (remote 77f1ed0a76d5246bd49616e430e148b75d084e25). The named later chunk from step 134
(docs/M6-GROUP-TITLE.md): "the people directory search view
(places, events and groups have views, people only has the
by-name add)". The friends list is the wearer's people hub
(step 39), so the search lives there: a SEARCH button in its
title row, top-right (the membership list's SEARCH geometry
mirrored) — first tap latches the arm and opens the VR
keyboard for the name, DONE returns with the draft standing,
second tap sends the people-directory search. The answer
opens over the friends list as its own view — one row per
resident, the name with its online state, paged at nine —
and a row tap opens that resident's profile (step 46), which
already carries OFFER TELEPORT / MUTE / PAY / ADD FRIEND.

## How the search works

The search rides the same DirFindQuery (Low 31) the
friend-add search rides — the step-104 doc proved the
builder and the reply decode — through the region connect's
existing `searchPeopleByName`, so no new wire rides this
step and no SEAM entry is owed:

1. The name is typed on the VR keyboard (PEOPLE_SEARCH_NAME,
   capped at the longest legacy full name, 63 — the
   friend-add cap, the same text shape). A blank draft
   refuses with "TYPE A NAME" and stays armed, so the
   wearer types a name instead of searching nothing.
2. The search goes out as a reliable DirFindQuery carrying
   our agent + session ids, a fresh random query id, the
   typed name, flags PEOPLE = 1, and query start 0 — 70
   body bytes for "Pyn Resident" (AgentData 32 + QueryID 16
   + str1 14 + flags 4 + start 4), the step-104 pin. The
   reply arrives as `Incoming.DirPeopleReply` (Low 36) on
   the shared `onPeopleSearchResults` listener, which
   dispatches by query id: a reply answering the view's
   search stashes the rows for the frame tick to apply, a
   reply answering the friend-add search stashes the exact
   match for the add's tick to offer, and a reply for
   neither drops. The results replace the rows at once, in
   the grid's order, and the view says "NO PEOPLE FOUND"
   when the grid answered with none. A search that outlives
   its fifteen seconds (the base's `searchPeople` timeout)
   ages out with "NO ANSWER" and the pending search clears,
   so the wearer retries.
3. A row tap opens the profile for that resident — the
   places / events detail idiom, a row tap opening the
   detail. The search view stays open underneath the profile
   (the step-67 members-view idiom), so BACK from the
   profile returns to the results with them intact. A tap
   on a carried hit with no id refuses "NO PERSON ID" and
   opens nothing (the step-133 friend-add rule, on the row).

## The shared listener

The friend-add search (step 104) and this view both ride
`onPeopleSearchResults`, and the activity's listener
dispatches by query id — the view's pending search first,
then the add's. The two searches carry distinct random
query ids (the harness pins a fresh id per send), so they
never collide: a friend-add search in flight does not block
a directory search, and a reply for one never answers the
other. The view's status line is its own
(`peopleSearchStatus`), never the friends list's — the
friends list's line stays the add flow's, so a directory
search narrating "SEARCHING..." never overwrites an add's
"NO MATCH FOR <name>" underneath it, and the search view's
own line is what the wearer reads while it is open.

## Honesty rules

- The list is the grid's last answer, read each frame — a
  reply landing while the view is open replaces the rows at
  once, and a row whose resident left the answer falls back
  to nothing, never a dead profile. A new reply never closes
  an open profile: the profile is the cache's, not the
  search's, and its own re-ask keeps it honest.
- A row for a resident already on the friends list reads
  " (FRIEND)" and still opens the profile — the profile
  view knows a friend already, and its ADD FRIEND answers
  "ALREADY FRIENDS".
- Online rows draw bright, offline rows dim — the friends
  list's idiom, so the eye finds who is reachable first,
  and the text names the state either way, so brightness is
  never the only signal. A friend row draws by its online
  state, not dimmed — it is not inert, it opens the
  profile like any row.
- The empty states are the search's own: "SEARCHING..."
  while the reply is out, "NO PEOPLE FOUND" when the grid
  answered with none, "NO ANSWER" when the reply never
  comes.
- A search in flight makes the SEARCH tap inert — the
  wearer waits for the grid, never queues a second search
  behind the first. A search that never went out ("NOT
  CONNECTED") stays armed with the draft standing, so the
  wearer retries.

## Threading

The search, the reply and the open flag are @Volatile: the
region scope clears the search when the reply lands and
stashes the resolved reply, while the loop thread writes the
search when it goes out and applies the reply (and ages the
search out) on the frame tick, so one write swaps the whole
value — no torn reads. A reply for a search that already
timed out or closed drops by query id; a profile opened
from a result row is loop-thread state, so it never races
the reply. Closing the friends list (BACK, a row tap
opening a thread, the chat panel closing, a fresh login)
closes the search view and clears the draft, the search,
the reply and the results together, so a standing name can
never fire later by surprise. A region crossing does not
clear it — the directory is not the region's, the same rule
as the friend-add flow.

## What changed

- `app/src/main/kotlin/app/linkpoint/quest/xr/VrPeopleSearch.kt` (new): the
  pure-Kotlin model — `PEOPLE_SEARCH_NAME_MAX_LENGTH` 63,
  `PEOPLE_SEARCH_TIMEOUT_MS` 15 s, `PEOPLE_SEARCH_STATUS_SEARCHING` /
  `PEOPLE_SEARCH_STATUS_NO_ANSWER` /
  `PEOPLE_SEARCH_STATUS_NO_PERSON_ID`, `peopleSearchNameValid`,
  `PeopleSearchSearch` / `PeopleSearchReply`,
  `peopleSearchTimedOut`, `peopleSearchDisplayName` (blank →
  "UNNAMED"), `peopleSearchProfileRefusal` (the zero UUID →
  "NO PERSON ID"), `peopleSearchRowText` ("Name (online)" /
  "(offline)", plus the (FRIEND) mark),
  `peopleSearchPageCount` / `peopleSearchPageRows` (nine rows
  a page).
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrPeopleSearchPanel.kt` (new): the
  search view — `PeopleSearchRow`, `PeopleSearchPanelState`,
  `PeopleSearchPanelHit` (Row / Prev / Next / Back),
  `PeopleSearchPanelLayout` (rows in the IM thread list's
  area, footer PREV / BACK / NEXT on the friends list's
  rects), `renderPeopleSearchPanelPixels` (title "SEARCH
  PEOPLE" with the page past the first, "SEARCHING..." /
  "NO PEOPLE FOUND", online rows bright and offline rows
  dim).
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrFriendListPanel.kt`: the
  SEARCH button — `FriendListPanelLayout.searchButton`
  (top-right in the title row, the membership SEARCH
  geometry mirrored: 192×32 px at x 784..976, y 16..48,
  clear of the centred title), `FriendListPanelHit.Search`,
  `hitAt` checks it after ADD, `FriendListPanelState
  .searchArmed`, the LIST branch rendering it teal, lit
  while armed or hovered.
- `app/src/main/kotlin/app/linkpoint/quest/xr/LoginFormPixels.kt`:
  `PEOPLE_SEARCH_NAME` — enum entry, label "NAME", formFields exclusion (comment +
  filter), zero rect. A separate field from FRIEND_ADD_NAME so the two people-search drafts never share state.
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`: the search flow —
  state vars (arm, draft + cursor, @Volatile search / reply / open flag, results,
  page, status + error, last-pixels / last-state cache); the pixels-provider search branch before the friends-list branch (rows
  built from the live values each frame, the (FRIEND) mark read
  from the friends list); the click block before the friends-list block (row → null-id refuse / open profile; Prev / Next; Back → `clearPeopleSearch()`); the SEARCH
  check in the friends-list branch (in-flight → inert; unarmed → arm + open
  keyboard on PEOPLE_SEARCH_NAME with "TYPE A NAME"; armed → `searchPeopleByName()`);
  `searchPeopleByName()` + `clearPeopleSearch()` beside the friend-add helpers; `onPeopleSearchTick()` on the frame tick after
  `onGroupSearchTick()`; the `onPeopleSearchResults` listener dispatching by query id to the view's stash first, then the add's; the keyboard DONE / edit / snapshot /
  unreachable arms for PEOPLE_SEARCH_NAME; `searchArmed` in the pixels provider;
  the search flow clearing at all four friends-list close sites (BACK, a row tap opening a thread, the chat panel closing, a fresh login).
- `tools/ProbeHarness.kt`: section 189 (15 checks) + the imports.
- `hidden_files/verify.sh`: the step-135 header note + `VrPeopleSearch.kt` +
  `VrPeopleSearchPanel.kt` in the PURE list.

## What is NOT here

- A two-tap offer arm on the result rows — the profile view
  already offers (step 80), so the row opens the profile
  instead of duplicating the offer on the row.
- The group name on a result row — the reply carries the
  resident's active group, but the row is the name and the
  online state; the group is the profile's to show.
- A browse-all with an empty people query — the base's
  `searchPeople` requires non-empty text, so a blank draft
  refuses "TYPE A NAME" instead of browsing (the events /
  places browse idiom does not apply here).
- First run on a Quest.

## Verification

Harness section 189 (15 checks, 2621 total): the model (blank / typed name, the
63-char cap, the timeout not-due / at-15s / after, null never due; the display
name blank → "UNNAMED" / verbatim; the profile refusal zero-UUID / real id; the
row text online / offline / friend; paging at nine — 20 results in
3 pages); the wire (searchPeopleByName returns a fresh query id per search, so
the two people flows never share one — the shared-listener design's pin; the
dirFindQuery body itself stays pinned by section 158); the panel (SEARCH hit at
the title-row rect, ADD still hitting beside it, null between the buttons, the
render lighting SEARCH while the flow is armed; the search hits Row /
Prev / Next / Back, null on the title and status line; the renders SEARCHING... /
NO PEOPLE FOUND / rows, offline rows dim and online rows bright); the keyboard field
(PEOPLE_SEARCH_NAME zero rect, label "NAME").

## Still owed

- First run on a Quest.
- Friend request / offer flows naming the rights they ask for.
- A manual refresh while our own profile is open (the edit band is full — the
  halves — so it stays a layout decision).
- The group mask on the object inspector (no free band left).

## Next

Unlisted — the directory searches now cover all four kinds (people, places,
events, groups); the next genuinely workable M6 piece is the next run's call.
