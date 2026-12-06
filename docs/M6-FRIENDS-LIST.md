# M6, step 39 — the friends list view (Dec 6, 2026)

Landed Dec 6, 2026 (remote
e2f868fc425f2db64eb7e1612129bf454318b844). Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

The flat viewer has a friends list: who is on it, who is
online, and a way to start a conversation with one of them.
VR had none of that — the wearer could only reply to friends
who messaged first (the IM threads, steps 3–4) or tap a
nearby resident on the radar (step 27). This step closes the
gap: the buddy list from the login reply, each friend's online
state from the simulator, and a tap that opens their IM thread.

## What landed

- The pure-Kotlin `VrFriends` model
  (`app/linkpoint/quest/xr/VrFriends.kt`): one `FriendEntry`
  per buddy — the login reply's id + `buddy_rights_given` /
  `buddy_rights_has` (kept on the entry for a later step, not
  shown — the list shows presence, not permissions) + the
  online flag. `fromLogin` builds it from the reply's buddies
  (a malformed id is dropped, never a friend; a repeated id
  keeps its first entry). `withOnlineStatus` merges one
  `Incoming.OnlineStatus` — the named ids that are on the list
  take the notice's state, ids that are not buddies are ignored
  (a stranger's presence is never invented into a friend), and
  a merge that changes nothing returns the same instance.
  `listedFriends(names)` sorts online first, then by display
  name (case-insensitive, then by the name itself so the order
  is total) — an unresolved id reads "Resident", the same
  fallback the chat log and the nameplates use.
- The login threading (`CoreLoginResult.LoggedIn.buddies` +
  `TrunkCoreLogin` passing `result.buddies` through): the
  step-12 pattern — the trunk's `LoginResult` already parsed
  `buddy-list` from the reply, the shell just never carried it.
- The region connect's `onOnlineStatus` listener
  (`RegionConnect`): the decoded `Incoming.OnlineStatus`
  (OnlineNotification, Low 322 / OfflineNotification, Low 323
  — the trunk decodes both already) goes to the listener; a
  missing listener drops the notice without affecting the
  connection.
- The friends list view (`VrFriendListPanel.kt`): the list
  reusing the IM thread list's layout (`ImPanelLayout` — the
  rows at y 48..300, BACK at y 392..436) and its row shape, so
  the lists can never drift. One row per friend — the name with
  "(online)" / "(offline)" — online rows bright, offline rows
  dim, so the eye finds who is reachable first, and the text
  names the state either way, so brightness is never the only
  signal. "NO FRIENDS YET" when the list holds nobody.
- The IM view's FRIENDS button (`VrImPanel.kt`): bottom-left
  of BACK, the form's button rect, badged with the online count
  while any friend is online ("FRIENDS (2)", capped at 99+ like
  the inventory view's MUTED badge). It draws on the thread list
  only, never on the thread view. Its rect
  (`ImPanelLayout.friendsButton`) is checked by the activity
  before `hitAt` — `hitAt` is shared by the group, offer,
  friend, inventory and mute-list panels, whose `when` would
  need a new arm for a new hit type, so the button stays out of
  it.
- The activity wiring (`QuestVrActivity.kt`): the volatile
  `friends` (the region scope writes it, the UI thread and the
  loop thread read it); the `friendsOpen` sub-view of the IM
  view (the pixels branch runs before the IM branch, the click
  branch runs before the IM branch — `imOpen` stays true while
  it is up); a row opening that friend's IM thread through
  `VrImLog.ensureThread` (created empty when they have never
  messaged — the same call the radar's tap-to-IM uses) and
  closing the list with it; BACK returning to the thread list.
  The names come from the region connect's display-name cache
  (the same `DisplayNameCache` the presence listener drives) —
  the lookup is asked for on opening the list and on each
  presence notice (it dedups, so a repeated ask costs one
  request), and the rows are read from the live friends value
  each frame, so a name resolving or a friend coming online
  while the view is open re-sorts them at once. A fresh login
  replaces the list from the new reply's buddies and closes the
  view; `closeChatPanel` closes it with the chat panel.

## Why the list lives on the IM view, not the chat view

The chat view is full — the step-19 doc says so, and the next
view lives inside another view. The inventory view is the
per-account-lists hub (folders, wearables, animations,
gestures, the outfit, the mute list), but a friend is not
inventory: a friend is a conversation. The IM view is where a
friend becomes a conversation — the row opens the thread — so
the list lives where the threads do.

## Honesty rules

- A friend reads offline until an OnlineNotification names
  them. The grid sends one per online friend after login; no
  notice means offline as far as the viewer knows — the list
  never claims a friend is online on the strength of the login
  reply alone, because the reply carries no presence.
- The login reply carries no names, so an unresolved friend
  reads "Resident" — never a UUID fragment, never a name the
  grid did not give us. The name upgrades when the
  GetDisplayNames lookup answers.
- The list is the login's record: a fresh login replaces it
  wholesale (a new account is a new friends list), and a
  disconnect clears it with the session.
- A row whose friend left the list (a fresh login cleared it
  under the view) never opens a dead thread: the row index
  resolves against the visible entries, and the view closes
  with the chat panel on a fresh login.

## Not in this step

- Adding / removing friends: no wire in the vendored trunk
  yet — the flat viewer's friend add/remove rides its own
  dialogs, and the reply's rights are kept on the entry for a
  later step, not shown.
- The friends' rights: `rightsGiven` / `rightsHas` are kept,
  not displayed — the list shows presence, not permissions.

## Verification

Host-verified by ProbeHarness section 93 (14 checks, harness
1492 total): fromLogin (offline start, rights kept, empty,
malformed id dropped, repeat keeps first), the online/offline
merge (named only, stranger ignored, no-change returns the
same instance), the row sort (online first, then name,
"Resident" unresolved), the list hit test (row / BACK /
misses), the list render (BACK teal, positive size required),
the IM list render (FRIENDS button teal bottom-left of BACK,
absent without the flag), the friends-button rect (bottom-left
of BACK, no overlap), the connect delivering
OnlineNotification / OfflineNotification to `onOnlineStatus`
(and dropping silently with no listener), and the login reply
carrying the buddy list to the friends model end to end.

## Still owed

- First run on a Quest.
- Adding / removing friends from VR (needs the wire + the
  flat viewer's dialog shape).
- Showing the friends' rights anywhere (a later step's call).
