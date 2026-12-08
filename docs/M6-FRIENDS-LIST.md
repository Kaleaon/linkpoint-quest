# M6, step 39 — the friends list view (Dec 6, 2026)
# M6, step 50 — remove a friend from VR (Dec 6, 2026)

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

- Adding friends: the flat viewer's friend add rides its own
  dialog, and no add wire is in the vendored trunk yet.
- The friends' rights: `rightsGiven` / `rightsHas` are kept,
  not displayed — the list shows presence, not permissions.

## Step 50 — remove a friend from VR (Dec 6, 2026)

Landed Dec 6, 2026 (remote 0a7cb7beec6e06024be358aa34b5179db7e2164c). Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

The flat viewer ends friendships from its friends list; VR
had no way to remove anyone — the wearer could only watch a
friend go offline. This step closes that gap, both ways: the
wearer can remove a friend, and a friend removing the wearer
drops them from the list with a notice.

### What landed

- The trunk port (`app/linkpoint/core/net/Messages.kt`):
  `Messages.terminateFriendship` (TerminateFriendship, Low
  300 — AgentData + the single ExBlock carrying the
  ex-friend's id, reliable, unencoded) + the
  `Incoming.FriendshipTerminated` data class + its decode arm
  (AgentData's two ids, then the ExBlock's id), all ported
  field-for-field from linkpoint-base (`Messages.kt` +
  `ViewerSession.removeFriend`, U-16). The android trunk
  carries the message id (`Msg.TerminateFriendship`, Low 300
  — already in the vendored `Wire.kt`) but no builder and no
  inbound parse, so `Messages.kt` diverges from the trunk pin
  by this port until a trunk re-vendor brings it in
  (docs/SEAM.md — the same divergence class as the step-16
  port; the new blob is `88fbfe97…`).
- The pure-Kotlin `FriendRemove` arm
  (`app/linkpoint/quest/xr/VrFriendRemove.kt`): the
  step-38 delete arm's shape, for friends — REMOVE latches
  the arm (a second REMOVE drops it, pending with it); a tap
  on a friend row marks them pending ("TAP AGAIN TO REMOVE
  <name>", " (REMOVE?)" on the row); a second tap on the same
  friend confirms; a tap on a different friend re-targets;
  BACK clears only the pending mark; closing the view or a
  fresh login disarms outright. The confirm is by friend id,
  never by name.
- `VrFriends.withoutFriend` (`VrFriends.kt`): drops one
  entry, returns the list unchanged for an id that is not on
  it.
- The region connect's `removeFriend`
  (`RegionConnect`): a reliable TerminateFriendship on the
  friend's id — false, sending nothing, when not CONNECTED
  or with no circuit. The not-a-friend guard lives in the
  activity, which holds the list (the base's
  `ViewerSession.removeFriend` guards the same way — there is
  no friendship to end).
- The region connect's `onFriendshipTerminated` listener:
  the decoded `Incoming.FriendshipTerminated` goes to the
  listener; a missing listener drops the notice without
  affecting the connection.
- The friends list view (`VrFriendListPanel.kt`): the REMOVE
  button on the IM list's FRIENDS rect
  (`ImPanelLayout.friendsButton`, bottom-left of BACK — free
  on this view), teal and lit while the arm is latched; the
  hit test checks it before the rows (the rects do not
  overlap, so the order is only a guard); the pending row
  reads " (REMOVE?)" after its online state.
- The activity wiring (`QuestVrActivity.kt`): the volatile
  `friendRemove` (the region scope clears a pending mark
  when the grid ends that friendship, while the loop thread
  writes it on a click and reads it for the pixels — one
  write swaps the whole arm); the volatile
  `friendRemovedNotice` (the last friend who removed us,
  "Resident" while unresolved); `removeFriend` (send-first —
  the local record drops only when the send returns true,
  the step-38 delete rule — "NOT CONNECTED" red on a failed
  send, "NOT A FRIEND" when the id is not on the list, both
  leaving the arm latched for a retry); the
  `onFriendshipTerminated` listener (drops the ex-friend,
  clears a pending removal of the same friend, names them on
  the flat status line — " — Pyn removed you" — the base's
  system message in VR words); `closeChatPanel` disarming the
  arm with the view; a fresh login disarming it and clearing
  the notice with the old account's list.

### Honesty rules (step 50)

- A tap while REMOVE is off is not a remove tap at all — the
  activity opens the IM thread, so the button is the only way
  into the arm.
- The local record drops only when the send succeeds: the
  base drops the friend with the send (its `removeFriend`
  has no confirmation back — the protocol sends none to the
  terminator), so the drop is the immediate echo of the send,
  and a failed send keeps the friend because the grid still
  holds them.
- The other side's termination is never invented into a
  removal: `withoutFriend` drops only the named id, and an
  id that is not a friend changes nothing.
- The notice names the ex-friend from the display-name cache
  — "Resident" while unresolved, never a UUID.

### Verification (step 50)

Host-verified by ProbeHarness section 104 (9 checks, harness
1670 total): the `terminateFriendship` builder (reliable Low
300, 48-byte body, the three ids in order), the
`FriendshipTerminated` decode, `withoutFriend` (drops one,
keeps the rest, absent id is a no-op returning the same
instance), the `FriendRemove` arm (toggle, first tap,
confirm, re-target, disarm, clearPending, disarmed tap is
not a remove tap), `removeFriend` on the connect (sends the
reliable message, true; false before connect), the connect
delivering TerminateFriendship to `onFriendshipTerminated`
(and dropping silently with no listener), the list hit test
(REMOVE on the friendsButton rect, BACK first, rows after,
the gap and the status line as misses), and the list render
(REMOVE teal, lit while armed, the pending row's mark making
the armed pixels differ).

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
- Adding friends from VR (needs the wire + the flat viewer's dialog shape).
- Showing the friends' rights anywhere — closed by step 88 (docs/M6-FRIEND-RIGHTS.md): the RIGHTS arm on the list opens the rights editor for one friend, and the echo keeps the list's stored rights current — and the list itself now shows the granted rights on each row, step 103 (docs/M6-FRIEND-RIGHTS-LINE.md).
