# M6 step 117 — group directory search from VR

Dec 8, 2026 (remote c4697608a0cba3c1365a3900fb2cb5c3e53bc806). The named later chunk from step 104
(docs/M6-FRIEND-ADD-BY-NAME.md): "Group / places / events directory search from VR —
the builder rides the same DirFindQuery with different flags, but no view exposes
them yet". Groups first: the membership list now has a SEARCH button in its title row
(the friends-list ADD button's geometry mirrored) — first tap latches the arm and
opens the VR keyboard for the name, DONE returns with the draft standing, second tap
sends the group-directory search. The answer opens over the membership list as its
own view — one row per group, the name with the grid's member count, paged at nine —
and a row tap arms the join for that group (" (JOIN?)"); a second tap on the same row
sends the JoinGroupRequest.

## How the search works

The search rides the same DirFindQuery (Low 31) the people search rides — the
step-104 doc proved the builder and the reply decode — with only the flags changed:

1. The name is typed on the VR keyboard (GROUP_SEARCH_NAME, capped at the SL wiki's
   maximum group name, 35 single-byte characters — the keyboard caps the draft as it
   is typed, the same way the friend-add draft caps at the longest legacy full name).
   A blank draft refuses with "TYPE A NAME" and stays armed, so the wearer types a
   name instead of searching nothing.
2. The search goes out as a reliable DirFindQuery carrying our agent + session ids,
   a fresh random query id, the typed name, flags GROUPS = 16, and query start 0 —
   66 body bytes for "Builders" (AgentData 32 + QueryID 16 + str1 10 — the name, its
   NUL, and the length byte — + flags 4 + start 4). The reply arrives as
   `Incoming.DirGroupsReply` (Low 38) on the `onGroupSearchResults` listener, which
   matches the query id and stashes the reply for the frame tick to apply — the
   results replace the rows at once, in the grid's order, and the view says "NO
   GROUPS FOUND" when the grid answered with none. A search that outlives its
   fifteen seconds (the base's `searchPeople` timeout) ages out with "NO ANSWER"
   and the pending search clears, so the wearer retries.
3. The join is a two-tap arm on the row, the leave arm's shape: the first tap arms
   it, the second sends a reliable JoinGroupRequest (Low 343) carrying the group id
   — 48 body bytes, AgentData + GroupID, field-for-field the base's
   `ViewerSession.joinGroup`. A tap on another row re-arms there; a tap on a group
   the wearer is already in refuses "ALREADY A MEMBER" and arms nothing; a join in
   flight makes the tap inert. The grid answers JoinGroupReply (Low 344) — success
   names itself on the status line ("JOINED <name>"), a refusal names itself too
   ("CANNOT JOIN - <name>") and the row stands to retry.

## The trunk port: JoinGroupRequest + JoinGroupReply

The vendored trunk carried neither id — the join is a new port, not a correction.
Proven four ways before any code was written:

1. linkpoint-base `Wire.kt`: JoinGroupRequest = low(343), JoinGroupReply = low(344),
   inside the template's own group block (340–352, the step-54 LeaveGroup proof:
   CreateGroupReply 340 … GroupProfileReply 352).
2. linkpoint-base `Messages.kt`: `joinGroupRequest` = `Outgoing(Msg.JoinGroupRequest,
   agentData(agentId, sessionId).uuid(groupId).toByteArray(), true)` — the 48-byte
   body this step sends — and the JoinGroupReply decode (AgentID, groupId, success
   bool → `Incoming.GroupJoined`).
3. linkpoint-base `ViewerSession.kt`: a successful join answers with a system line
   and nothing else — the membership itself gains the group only on the grid's next
   AgentGroupDataUpdate, so a refused join never reads as joined, and this step
   never merges a membership optimistically.
4. linkpoint-base `GroupCodecTest.kt`: the join round trip is pinned there.

The numbers pin the run the same way step 104 pinned the directory run:
JoinGroupRequest == LeaveGroupRequest - 4, JoinGroupReply == LeaveGroupReply - 4,
DirGroupsReply == DirPeopleReply + 2. The two blob-SHA pins (Wire, Messages) were
recomputed after the trunk edits.

## Honesty rules

- The list is the grid's last answer, read each frame — a reply landing while the
  view is open replaces the rows at once, and a row whose group left the answer
  falls back to nothing, never a dead join.
- A join landing while the view is open marks its row at once (" (JOINING)" while
  the grid's answer is in flight, "JOINED <name>" on the status line when it
  answers success); a refused join ("CANNOT JOIN - <name>") leaves the row
  standing to retry.
- A member row draws dim and never arms — the membership list is the authority,
  and the row says so (" (MEMBER)").
- The empty states are the search's own: "SEARCHING..." while the reply is out,
  "NO GROUPS FOUND" when the grid answered with none, "NO ANSWER" when the reply
  never comes.
- A search in flight makes the SEARCH tap inert — the wearer waits for the grid,
  never queues a second search behind the first. A search that never went out
  ("NOT CONNECTED") stays armed with the draft standing, so the wearer retries.

## Threading

The search, the reply and the open flag are @Volatile: the region scope clears the
search when the reply lands and stashes the resolved reply, while the loop thread
writes the search when it goes out and applies the reply (and ages the search out)
on the frame tick, so one write swaps the whole value — no torn reads. The join
reply is the leave reply's discipline, not the stash+tick pattern: `onGroupJoined`
mutates the state directly on the region scope (the in-flight mark clears, the
status names the outcome), posting to the UI thread itself. A reply for a search
that already timed out or closed drops by query id; a join reply for a group with
no join in flight drops by group id. Closing the membership list (BACK, the chat
panel, a fresh login, Exit VR) closes the search view and clears the draft, the
search, the reply, the results and the join arm together, so a standing name, a
standing arm, or a join in flight can never fire later by surprise.

## What changed

- `app/src/main/kotlin/app/linkpoint/quest/xr/VrGroupSearch.kt` (new): the
  pure-Kotlin model — `GROUP_SEARCH_NAME_MAX_LENGTH` 35, `GROUP_SEARCH_TIMEOUT_MS`
  15 s, `DIR_FIND_FLAGS_GROUPS` 16, `groupSearchNameValid`, `GroupSearchSearch` /
  `GroupSearchReply`, `groupSearchTimedOut`, the two-tap `GroupSearchJoin` arm
  (pendingId only — the row is the affordance, so no latched flag; `tap()` returns
  the new arm with the tap kind, the leave arm's shape), `groupSearchRowText`
  ("Name (42 members)" / "(1 member)", plus the (MEMBER) / (JOIN?) / (JOINING)
  marks), `groupSearchPageCount` / `groupSearchPageRows` (nine rows a page).
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrGroupSearchPanel.kt` (new): the
  search view — `GroupSearchRow`, `GroupSearchPanelState`, `GroupSearchPanelHit`
  (Row / Prev / Next / Back), `GroupSearchPanelLayout` (rows in the IM thread
  list's area, footer PREV / BACK / NEXT on the membership list's rects),
  `renderGroupSearchPanelPixels` (title "SEARCH GROUPS" with the page past the
  first, "SEARCHING..." / "NO GROUPS FOUND", member and joining rows dim).
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrGroupMembershipPanel.kt`: the
  SEARCH button — `MembershipPanelLayout.searchButton` (top-right in the title
  row, the friends-list ADD geometry mirrored: 192×32 px at x 784..976, y 16..48,
  clear of the centred title), `MembershipPanelHit.Search`, `hitAt` checks it
  first, `MembershipPanelState.searchArmed`, the LIST branch rendering it teal,
  lit while armed or hovered.
- `app/src/main/kotlin/app/linkpoint/core/net/Wire.kt`: JoinGroupRequest = low(343)
  + JoinGroupReply = low(344), after the GroupRoleChanges block, with the
  step-69-style comment citing base Wire.kt + the template group block 340–352.
  New blob `08a3b20c6d9f932306538d16a92d8eda90b686c9`.
- `app/src/main/kotlin/app/linkpoint/core/net/Messages.kt`: `Incoming.GroupJoined`
  beside LeaveGroupReply, `joinGroupRequest` beside `leaveGroupRequest`, the
  JoinGroupReply decode arm beside the LeaveGroupReply decode (AgentID, groupId,
  success bool). New blob `7fa38b291670d27bd9055e5c4bb3b7398a486d98`.
- `app/src/main/kotlin/app/linkpoint/quest/session/RegionConnect.kt`: the
  `onGroupSearchResults` + `onGroupJoined` listener params, the DirGroupsReply +
  GroupJoined dispatch arms, `searchGroupsByName` (the people search's builder,
  only the flags differ) + `joinGroup` (the leave's shape, false + sends nothing
  when not connected).
- `app/src/main/kotlin/app/linkpoint/quest/xr/LoginFormPixels.kt`:
  `GROUP_SEARCH_NAME` — enum entry, label "NAME", formFields exclusion (comment +
  filter), zero rect. A separate field from FRIEND_ADD_NAME so the two search
  drafts never share state.
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`: the search flow —
  state vars (arm, draft + cursor, @Volatile search / reply / open flag, results,
  page, status + error, join arm, joining id + name, last-pixels / last-state
  cache); the pixels-provider search branch before the membership branch (rows
  built from the live values each frame, member / pending / joining marks read
  from the membership list, the join arm, and the in-flight join); the click
  block before the membership block (row → member refuse / join-arm tap / confirm
  → `joinGroup(id, name)`; Prev / Next; Back → `clearGroupSearch()`); the SEARCH
  check in the membership list branch (in-flight → inert; unarmed → arm + open
  keyboard on GROUP_SEARCH_NAME with "TYPE A NAME"; armed → `searchGroupsByName()`);
  `searchGroupsByName()` + `joinGroup(id, name)` + `clearGroupSearch()` beside
  the friend-add helpers; `onGroupSearchTick()` on the frame tick after
  `onFriendAddTick()`; the `onGroupSearchResults` listener (query-id match, stash
  reply) + the `onGroupJoined` listener (match `joiningGroupId`, clear it, status
  "JOINED <name>" / "CANNOT JOIN - <name>"); the keyboard DONE / edit / snapshot /
  unreachable arms for GROUP_SEARCH_NAME; `clearGroupSearch()` in the membership
  list's BACK, in `closeChatPanel`'s membership block, and in the fresh-login
  clear. The membership list's BACK also clears the search flow — a standing name
  or arm never survives the view closing.
- `tools/ProbeHarness.kt`: section 171 (26 checks) + the two updated blob pins.
- `hidden_files/verify.sh`: the step-117 header note + `VrGroupSearch.kt` +
  `VrGroupSearchPanel.kt` in the PURE list.

## What is NOT here

- Places / events directory search from VR — events landed as step 118
  (docs/M6-EVENT-SEARCH.md: DirFindQuery with DATE_EVENTS = 32, the packed
  "u|0|<text>"); places stay owed, and they do NOT ride DirFindQuery — they
  ride their own DirPlacesQuery (Low 33), answering DirPlacesReply (Low 35).
  (Correction Dec 8, 2026: this bullet's "same DirFindQuery with different
  flags (EVENTS = 8, DATE_EVENTS = 32)" was true for events only, and EVENTS
  = 8 is the pre-1.21 form.)
- A join that merges the membership optimistically — the base answers a successful
  join with a system line only; the membership gains the group on the grid's next
  list.
- A join fee shown before the join — the directory reply carries no fee; a closed
  group or an unpaid fee answers as a refusal ("CANNOT JOIN - <name>"), and the
  row stands to retry.
- First run on a Quest.

## Verification

Harness section 171 (26 checks, 2389 total): the model (blank / typed name, the
35-char cap, the timeout not-due / at-15s / after, null never due; the row text
singular / plural / zero, the (MEMBER) / (JOIN?) / (JOINING) marks; the join arm
first-tap / confirm / re-target / disarm / clear; paging at nine — 20 results in
3 pages); the wire (dirFindQuery body field-for-field — Low 31 + reliable,
AgentData + QueryID + str1 + flags = 16 + start = 0, 66 bytes for "Builders" — the
str1 NUL included; joinGroupRequest field-for-field — Low 343 + reliable, 48
bytes; the number relations JoinGroupRequest == LeaveGroupRequest - 4,
JoinGroupReply == LeaveGroupReply - 4, DirGroupsReply == DirPeopleReply + 2;
JoinGroupReply decode true + false; DirGroupsReply decode now carrying the
zero-UUID and blank-name hits (step 132, docs/M6-GROUP-BLANK-NAMES.md); the connect (searchGroupsByName sends + returns
the query id; null + sends nothing when not connected / no circuit / blank;
joinGroup sends + true, false + sends nothing when not connected; the listener
deliveries + the null-listener drops); the panel (SEARCH hit at the title-row
rect, null beside it, the render differing lit vs unlit; the search hits Row /
Prev / Next / Back, null on the title and status line; the renders SEARCHING... /
NO GROUPS FOUND / rows, member and joining rows dim); the keyboard field
(GROUP_SEARCH_NAME zero rect, label "NAME"). The two blob-SHA pins (Wire,
Messages) were recomputed after the trunk edits. Verify: three runs — the first
failed at the Android compile on the missing `DirGroupResult` import in the
activity and the search click block's `uv` (the dispatch parameter is `click`;
fixed: the import + the name); the second was killed by a service restart
mid-run; the third exit 0, "M2 verify OK", first complete pass. Full stream:
docs/verify-2026-12-08-m6-group-search.log.

Two drifts this run are worth naming, because both were the same class: the
summary I carried into the run described the join arm with an `armed` flag and
`tap()` returning the tap kind alone, but the model file as written holds only
`pendingId` and `tap()` returns the new arm with the tap kind — the activity
and the harness were first written against the summary, not the file, and the
compile caught both. The lesson stands: read the file, not the summary, before
writing its callers. (The same run also caught the summary's 65-byte
dirFindQuery arithmetic: str1 carries a NUL, so "Builders" is 66 bytes, not 65.)

## Still owed

- First run on a Quest.
- Places / events directory search from VR.
- A manual refresh while our own profile is open (the edit band is full — the
  halves — so it stays a layout decision).
- The base mask on the inspector — landed as step 155 (docs/M6-OBJECT-INSPECT-BASE-PERMS.md).

## Next

Unlisted — the membership list now searches as well as lists; the next genuinely
workable M6 piece is the next run's call.
