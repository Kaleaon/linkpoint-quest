# M6, step 52 — the group-profile lookup for invite rows (Dec 6, 2026)

Landed Dec 6, 2026 (remote 4411ab15b92ed383f52e640b18336ba7322f17e7). Still UNVERIFIED-ON-DEVICE:
nothing here has run on a Quest.

The group invitation (step 51) carries no group name: the grid
sends the group's id, the inviter's name, the message, the fee
and the role id — so the invite view could say who invited the
wearer and what joining costs, but never which group the
invitation was for. This step closes that gap, the named later
chunk from step 51: the dataserver is asked for the group's
profile, and the name it answers with lands on the invite rows
and the invite detail.

## What landed

- The pure-Kotlin `VrGroupProfiles` cache
  (`app/linkpoint/quest/xr/VrGroupProfile.kt`): the resolved
  group names by group id (`names`) plus the ids already asked
  for (`requested`), as one immutable value — one volatile swap
  moves the whole cache, so the region scope (the profile
  listener), the UI thread (the status line) and the loop thread
  (the pixels provider) never see a torn read. `needsRequest`
  is the dedup: a group with no name and no request out still
  needs asking for, and a group is asked for at most once per
  login — an invitation arriving, the invite list opening, and
  the detail opening all ask through the same helper and only
  the first one sends. `withProfile` records the reply's name
  when the grid sent one and clears the asked-for mark with it.
  A reply with a blank name caches nothing — the view reads
  "GROUP: ..." for it, never an empty name — but the id stays
  asked-for, because the dataserver answered and re-asking the
  same server would not conjure a name.
  `withRequestFailed` un-marks a group whose request never went
  out, so opening the view again retries it (the profile view's
  failed-request discipline, docs/M6-PROFILE.md). A fresh login
  starts empty.
- The region connect's `onGroupProfile` listener +
  `requestGroupProfile` (`RegionConnect`): the request is a
  reliable GroupProfileRequest (Low 351) carrying our agent +
  session ids and the group id — the trunk's builder,
  byte-identical to linkpoint-base's `Messages
  .groupProfileRequest` (the base's `ViewerSession
  .requestGroupProfile` asks the same question the same way,
  filling `groupStore.profiles`), so no SEAM entry is owed.
  The reply arrives as `Incoming.GroupProfileReply`
  (GroupProfileReply, Low 352) on the listener — the trunk's
  decode, field-for-field with the base's, including the
  optional trailing OwnerRole (read only when 16 bytes
  remain). `requestGroupProfile` returns false — and sends
  nothing — when not CONNECTED or with no circuit, like
  `requestProfile` before it.
- The invite view (`VrGroupInvitePanel.kt` + the
  `GroupInviteEntry.describe` group-name prefix in
  `VrGroupInvite.kt`): the detail gains a GROUP line — the
  first of five lines now, the resolved name or "..." while
  the lookup has not answered (the dots are ASCII, so the
  panel font carries them) — and the list rows prefix the
  resolved name ("Furries of the Grid - Pyn: join us", the
  dash ASCII for the same reason), reading without a prefix
  until it lands, never a UUID. The activity asks for the
  name in three places, all through the one helper: when an
  invitation arrives, when the invite list opens (for every
  visible invitation), and when one invitation opens — so a
  name resolving while the view is open renames the rows at
  once (the pixels provider reads the live cache each frame,
  and the state carries the names, so the pixel cache turns
  over when a name lands). The flat status line names the
  group too, through the same prefix. The cache clears on a
  fresh login with the invite log.
- `verify.sh`: `VrGroupProfile.kt` joins the PURE list.

## Verification

Host-verified by ProbeHarness section 106 (16 checks, harness
1711 total): the empty cache (no name, every group still needs
asking for), the asked-for mark clearing `needsRequest` without
a name, the reply caching the name and clearing asked-for, the
blank-name reply caching nothing while the id stays asked-for,
two groups' names kept side by side, the failed request
un-marking the group (keeping a cached name), the
GroupProfileRequest builder (reliable Low 351, agent / session /
group in order, 48-byte body), the GroupProfileReply decode
field-for-field (including a trailing OwnerRole read the same
way), the connect sending the request (connected) and sending
nothing (before connect), the connect delivering the reply to
its listener, the `describe` prefix (with a name, without one,
blank, and with a blank message), the detail render drawing the
resolved name (more name text than "GROUP: ...") and the list
render prefixing it, and the very-long-name render clipping
without crashing. Still owed: first run on a Quest.
