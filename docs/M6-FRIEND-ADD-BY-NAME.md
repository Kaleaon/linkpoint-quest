# M6 step 104 — offer friendship by typing a name from VR

Dec 8, 2026 (remote 7980bd3281dca8d4e4fe8f334a06f2ea41b3f776). The named later chunk from step 80
(docs/M6-FRIEND-OFFER.md): "Offering by typing a name is
a later chunk (it needs the name-to-id lookup the base's
`sendFriendRequestByName` rides)". The profile view's ADD
FRIEND offers to a resident the wearer already meets —
the profile carries their id — but a name typed cold
carries no id, so the friends list now has an ADD button
in its title row: first tap latches the arm and opens the
VR keyboard for the name, DONE returns with the draft
standing, second tap resolves the name and offers with
the flat viewer's default message, "Would you like to be
my friend?".

## How the name resolves

The resolution follows the base exactly
(`findUuidByName` + `sendFriendRequestByName`):

1. A name the shell already knows — exactly one id in
   the region's display-name cache carrying it — resolves
   without a search, so a resident the wearer has already
   seen (a plate, a row, a friend) answers at once. Two
   ids sharing one display name resolve to nothing: a
   display name is not unique, and the search's exact
   legacy-name match is the authority, never a guess.
2. Otherwise the shell searches the people directory
   (DirFindQuery, Low 31, flags PEOPLE = 1 — the trunk's
   old per-kind query numbers were phantoms, see below)
   and takes the first hit whose full name equals the
   typed name, case-insensitive. A search with no exact
   match offers nobody: near is not exact, and a mistyped
   name never befriends a stranger.
3. The offer itself is the step-80 send — a reliable
   ImprovedInstantMessage, dialog 38, with a fresh random
   IM session id — and the grid's dialog-39/40 answer
   lands on the same listener step 80 wired, rewriting
   the friends list from there. The by-name flow never
   types a custom message: one keyboard round names the
   resident, and the custom-message path stays the
   profile arm.

## The trunk correction: the directory run was wrong

This step's first finding was that the vendored trunk's
directory numbers were wrong — a phantom
`DirPeopleQuery = low(36)` stole DirPeopleReply's number
and shifted the whole run +1. Proven three ways before
any code was written:

1. linkpoint-base `Wire.kt`: FindQuery 31, PlacesQuery
   33, PlacesReply 35, PeopleReply 36, EventsReply 37.
2. Lumiya's `SLMessageFactory.smali` sparse-switch keys
   **and** each message class's `PackPayload` header byte
   — DirPeopleReply writes `0x24` = 36, DirPlacesReply
   `0x23` = 35, DirFindQuery `0x1f` = 31,
   ClassifiedDelete `0x2e` = 46.
3. The SL wiki layouts, confirming the field shapes
   (DirFindQuery: AgentData + QueryData[QueryID,
   QueryText var1, QueryFlags U32, QueryStart S32];
   DirPeopleReply: AgentData + QueryData[QueryID] +
   QueryReplies[AgentID, FirstName, LastName, Group,
   Online, Reputation] — matching the base decode and
   the trunk decode).

The true run: DirFindQuery 31, DirPlacesQuery 33,
DirPlacesReply 35, DirPeopleReply 36, DirEventsReply 37,
DirGroupsReply 38, DirClassifiedQuery 39,
DirClassifiedReply 41, AvatarClassifiedReply 42,
ClassifiedInfoRequest 43 / Reply 44 / Update 45,
ClassifiedDelete 46, ClassifiedGodDelete 47,
DirLandQuery 48. There is **no** DirPeopleQuery /
DirEventsQuery / DirGroupsQuery wire message — all
directory searches ride the single DirFindQuery with
flags (base `DirFindFlags`: PEOPLE = 1, ONLINE = 2,
EVENTS = 8, GROUPS = 16, DATE_EVENTS = 32,
AGENT_OWNED = 64, FOR_SALE = 128, GROUP_OWNED = 256,
DWELL_SORT = 1024, PG_SIMS_ONLY = 2048). Lumiya's
`*Backend` classes at 32/34/40 are Lumiya-internal
backend-protocol variants, not wire messages.

The old decode arms were dead — nothing outside
`core/net` called any `dir*` builder, and nothing in
the shell or harness referenced DirEvents / DirGroups /
DirClassified / ClassifiedInfo outside the trunk files
— so the renumber is safe. Two repairs the first verify
run caught, worth the record: the trunk already carried
a `ClassifiedDelete = low(48)` (the shifted run's
number), so restoring the true `low(46)` had to replace
it, not sit beside it as a duplicate declaration; and
the `dirFindQuery` insertion had eaten the
`dirPlacesQuery` function's header line, leaving its
parameter list orphaned — both fixed before the green
run. `ClassifiedDelete`'s correction (48 → 46) is part
of the same renumber; `ClassifiedGodDelete` (47) and
`DirLandQuery` (48) were never in the trunk and are
still not added — nothing here uses them.

## Honesty rules

- A blank name searches nothing — the base's
  `searchPeople` requires non-empty after trim — and
  the keyboard caps the draft at the longest legacy
  full name (31 + 1 + 31 = 63), so the text the wearer
  sees is the text the grid gets.
- A search that never answers names the miss ("NO
  ANSWER") past the base's 15 s, and the pending search
  clears — a reply landing late for a cleared search is
  dropped by its query id, never offered on.
- The offer's guards are the profile arm's: already a
  friend refuses "ALREADY FRIENDS", ourselves refuses
  "CANNOT ADD YOURSELF", and a send with nowhere to go
  says "NOT CONNECTED" and never reads as offered. A
  failed send stays armed with the draft standing, so
  the wearer taps ADD again to retry; a failed search
  ("NOT CONNECTED") stays armed the same way.
- A muted resident is NOT refused here: offering is
  ours to send, and their answer completes an offer we
  sent — the step-80 rule, not a new arrival to
  suppress.
- A search already in flight makes the ADD tap inert
  (the button stays lit while it runs). Closing the
  friends list — BACK, a row tap opening a thread, the
  chat panel closing, a fresh login — disarms the arm
  and clears the draft, the search and the reply, so a
  standing name can never fire later by surprise.

## Threading

The friends-list status line is loop-thread only, like
the record timeout's. The reply listener runs on the
region scope, so it only swaps two @Volatile vars — it
clears the pending search and stashes the resolved
reply — and the loop thread's frame tick (`onFriendAddTick`,
riding `onFrameTick` beside `onRecordRequestTick` and
`onTypingResendTick`) applies it on the next frame:
a match offers at once, no match refuses with "NO
MATCH FOR <name>", and a search past 15 s ages out
with "NO ANSWER". One write swaps the whole value —
no torn reads.

## What changed

- `core/net/Wire.kt`: added `DirFindQuery = low(31)`;
  fixed `DirPeopleReply` 37 → 36, `DirEventsReply`
  39 → 37, `DirGroupsReply` 41 → 38,
  `DirClassifiedQuery` 42 → 39, `DirClassifiedReply`
  43 → 41, `AvatarClassifiedReply` 44 → 42,
  `ClassifiedInfoRequest` / `Reply` / `Update`
  45 / 46 / 47 → 43 / 44 / 45; removed the phantom
  `DirPeopleQuery` / `DirEventsQuery` /
  `DirGroupsQuery`; corrected `ClassifiedDelete`
  48 → 46 (it is used by `Messages.classifiedDelete`);
  a comment block documents the true run and the
  phantom.
- `core/net/Messages.kt`: added `dirFindQuery(agentId,
  sessionId, queryId, text, flags, queryStart)` ported
  field-for-field from base (no defaults; `str1(text)`
  with no `.take(254)` — base's exact shape; the name
  is capped at 63 by the keyboard); deleted the phantom
  builders `dirPeopleQuery` / `dirEventsQuery` /
  `dirGroupsQuery`; kept `dirClassifiedQuery` (a real
  message, Low 39, body shape matching the template).
- `xr/VrFriendAdd.kt` (new): the pure model —
  `FRIEND_ADD_NAME_MAX_LENGTH` 63,
  `FRIEND_ADD_SEARCH_TIMEOUT_MS` 15 s,
  `DIR_FIND_FLAGS_PEOPLE` 1, the SEARCHING... / NO
  ANSWER status lines, `friendAddNameValid`,
  `friendAddCachedId`, `exactPeopleMatch` (first hit
  whose full name equals the typed name,
  case-insensitive, on the trunk's `DirPeopleResult.fullName`),
  `FriendAddSearch` (query id + name + sent-at) and
  `FriendAddReply` (name + matched id or null, the
  cross-thread stash), `friendAddTimedOut`.
- `session/RegionConnect.kt`: added the
  `onPeopleSearchResults` listener param and its
  dispatch arm (after the GroupRolesData arm), and
  `searchPeopleByName(name)` — a fresh query id, or
  null when not CONNECTED / no circuit / blank name —
  sending the reliable `Messages.dirFindQuery` with
  flags PEOPLE = 1 and start 0.
- `xr/VrFriendListPanel.kt`: `FriendListPanelState`
  gains `addArmed`; `FriendListPanelHit` gains `Add`;
  the ADD button sits in the title row
  (`PanelRect(0.0469f, 0.0312f, 0.1875f, 0.0625f)` —
  the step-97 1ST LIFE toggle geometry: the footer is
  full with REMOVE / BACK / RIGHTS), `hitAt` checks it
  first, and the render draws it top-left, teal, lit
  while armed or hovered.
- `xr/LoginFormPixels.kt`: the `FRIEND_ADD_NAME`
  keyboard field — label "NAME", zero rect, on the
  no-form-rect list (the keyboard opens on it from the
  friends list, never from a form tap).
- `QuestVrActivity.kt`: the add state (`friendAddArmed`,
  `friendAddDraft` / `friendAddCursor`, @Volatile
  `friendAddSearch` / `friendAddReply`); `openFriendAdd`
  is the ADD dispatch arm itself (first tap latches +
  opens the keyboard with "TYPE A NAME", second tap
  resolves); `searchFriendByName` (blank → "TYPE A
  NAME"; cache hit → offer at once; else the search
  goes out with "SEARCHING...", a search that never
  went out stays armed); `offerFriendshipToId` (the
  profile arm's guards and send, disarming on a sent
  offer); `onPeopleSearchResults` at the RegionConnect
  construction site (query-id match, stash, drop the
  late reply); `onFriendAddTick` on the frame loop;
  the FRIEND_ADD_NAME keyboard DONE / edit /
  unreachable arms; `addArmed` in the pixels provider;
  the add flow clears at all four friends-list close
  sites.

## What is NOT here

- A custom message for the by-name offer — that stays
  the profile arm (step 80); the by-name offer always
  sends the flat viewer's default.
- Group directory search from VR landed as step 117
  (docs/M6-GROUP-SEARCH.md): SEARCH on the membership
  list, the same DirFindQuery with flags GROUPS = 16, and
  the two-tap join from a result row. Places / events
  directory search is still owed — the builder rides the
  same DirFindQuery with different flags, but no view
  exposes them yet.
- Friend request / offer flows naming the rights they
  ask for (the step-80 offer doc's later chunk).
- First run on a Quest.

## Verification

Harness section 158 (19 checks, 2259 total): the
model (blank / invalid name, the 63-char cap, the
cached id single / ambiguous / none / blank, the
exact match case-insensitive / first-wins / no-match /
blank-last-name, the timeout not-due / at-15s / after,
null never due); the wire (dirFindQuery body
field-for-field — Low 31 + reliable, AgentData +
QueryID + str1 + flags = 1 + start = 0, 70 bytes; the
number relations `DirFindQuery == DirPlacesQuery - 2`
and `DirPeopleReply == DirPlacesReply + 1`; DirPeopleReply
decode field-for-field now carrying the zero-UUID hit
(step 133, docs/M6-PEOPLE-NULL-ID.md);
the connect (searchPeopleByName sends + returns the
query id; null + sends nothing when not connected / no
circuit / blank; the listener delivery + the
null-listener drop); the panel (ADD hit at the title-row
rect, null beside it, the render differing lit vs
unlit); the keyboard field (FRIEND_ADD_NAME zero rect,
label "NAME"). The two blob-SHA pins (Wire, Messages)
were recomputed after the trunk edits. Verify: three
runs — the first failed at compile on the duplicate
ClassifiedDelete, the eaten dirPlacesQuery header and
a mangled harness import line (all three fixed, see
above); the second ran the harness to 2256 passed, 3
failures — the FRIEND_ADD_NAME entry had been added to
the formFields comment but not to the filter, so the
zero-rect field counted as a form field (fixed: the
exclusion line, one line); the third exit 0, "M2 verify
OK", first complete pass.

## Still owed

- First run on a Quest.
- Friend request / offer flows naming the rights they ask for.
- A manual refresh while our own profile is open (the edit band is full — the halves — so it stays a layout decision).
- The group mask on the object inspector (no free band left).

## Next

Unlisted — the friends list now offers as well as
lists; the next genuinely workable M6 piece is the
next run's call.
