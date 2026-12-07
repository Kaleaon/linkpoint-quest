# M6, step 63 — mute a group from VR (Dec 7, 2026)

Remote: 0826258025207365e09808fe6ea20815879c91fa (tree 951ed7e254a33b2ac36e8b83dfe71295c8d7c45b, parent bdfc4fdc347fee99f3983a2045e8b7600d0cc76b).

The object mute's group half, closing the gap the step-53
doc named ("No muting of groups or by-name entries — the
seed parses them but never lists or suppresses them") and
the promise the step-57 doc made ("the wearer mutes the
group itself, not its notices"): a group muted from VR
goes quiet in every surface that carries its id — its
session lines and its notices never enqueue — and the
mute stands on the grid (muteType 3), so the flat viewer
holds it too and across logins. The MUTE button lives on
the group's session view, on the FRIENDS rect the session
view hides; the mute-list view lists muted groups beside
muted objects and residents, with unmute riding the same
RemoveMuteListEntry. Still UNVERIFIED-ON-DEVICE: first
run on a Quest.

## The wire

- `UpdateMuteListEntry` (Low 263): reliable, agent data +
  the group id + the best-known name + s32 muteType 3
  + u32 flags 0 — the trunk builder's own table (0
  by-name, 1 resident, 2 object, 3 group), so no SEAM
  entry is owed. The simulator keeps the record.
- `RemoveMuteListEntry` (Low 264): reliable, agent data +
  the group id + the best-known name ("" when the shell
  never learned one — the id is the key, never an invented
  name). The same builder the object and resident unmutes
  ride: the removal carries no mute type.
- The seed (`MuteListRequest`, Low 262 → `MuteListUpdate`
  / `UseCachedMuteList` / `"emptymutelist"`, step 36) now
  carries group ids too: `MuteListSeed.groupIds` from the
  file's type-3 entries, merged the same way as the object
  and resident ids — a union, never a replace.

## The model

`VrMute.kt` (pure Kotlin, no Android imports) gains the
group set beside the object and resident sets:
`MUTE_TYPE_GROUP` = 3, `mutedGroupIds`,
`isGroupMuted` / `muteGroup` / `unmuteGroup` /
`withSeededGroups`. One value holds all three sets, so one
volatile swap carries a group mute and its filter
together — the listeners can never read a mute the set
does not have for a frame. The same honesty rules as the
object and resident halves: muting is by id, never by
name; muting an already-muted group changes nothing; the
record survives a region crossing and clears on a fresh
login.

`VrGroupNotices.kt` gains `withoutGroup`: the group's
list, its full notices, their attachment answers, and the
latest when it names that group all drop at once — a group
with nothing here returns the same store, never a fresh
object.

## The suppression

The activity's region-scope listeners drop a muted
group's arrivals before they enqueue. Dropped: group
lines (`onGroupMessage` — the group is the session's
groupId when the session stands, else the toAgentId the
creation rule reads), notice lists (`onGroupNoticesList`
— a muted group's list reply never lands) and notice
pushes / answers (`onGroupNotice` — a muted group's
dialog-32 push or dialog-37 answer never joins the
store, so it never becomes the latest either).

Two differences from the resident guard, both deliberate
and both following the base:

- A muted group drops our own echoes too. The resident
  guard exempts our own lines (a muted resident never
  silences us); the base's session-mute rule suppresses
  the whole session — session id IS the group id — so an
  echo of our own send to a muted group drops with the
  rest. Nothing typed is lost: our own sends ride the
  send path and log at once, never the listener.
- A muted group drops its history: the session leaves
  the log (`VrGroupLog.withoutGroup`) and its notices
  leave the store (`VrGroupNotices.withoutGroup`). A
  muted resident's IM history stays — a mute is not an
  eraser — but a group session IS the muted thing: there
  is no conversation left to keep once the group is
  muted, and the session view falls back to the list.
  Unmuting does not restore the dropped lines; the grid
  sends nothing back.

Group invitations are NOT filtered, and the doc says so
instead of pretending otherwise: the invitation carries
the inviter's name only, never their id, and the invite
log keys on the transaction id — the wire's from-agent id
IS the group id, but there is no group to match it
against in the log. The wearer can still mute the group
from any session it already speaks in; the invitation
itself stays until answered or dismissed.

## The MUTE tap

The group session view gains MUTE on the top row, on the
FRIENDS rect (0.6094..0.7813) the session view hides —
the same rect the chat view's FRIENDS button wears, so
the hand finds it in the same place. One tap mutes the
session's group: the local set joins at once (the
suppression is immediate), the session and its notices
drop at once, the view falls back to the session list,
and the leave arm's pending mark goes with the view,
like BACK (step 54). A failed grid send still mutes
locally — the suppression is local and immediate — and
the status names the unsynced mute ("NOT SYNCED"), never
silently. An already-muted group answers "ALREADY
MUTED" and sends nothing: the button reads "MUTED",
dimmed, while the group is muted — the profile view's
rule (step 53). No session sends nothing, silently
(there is no group to mute).

The mute is one tap, not the leave's two-tap arm:
muting is reversible from the mute-list view, leaving
is not. The membership stays — muting is not leaving,
and the group still lists in the membership view.

No MUTE button on the membership detail: its composer
row is quarters-full (ACTIVATE / NOTICES / PAY / LEAVE,
step 59), and a fifth would crowd the row past the
teleport view's quarters precedent. A group with no
session yet — one that has never spoken — cannot be
muted from VR this step; it can be muted on the flat
viewer, and the seed then carries it here. That is the
same shape as the resident mute, which needs a thread
to reach a profile.

## The mute-list view

Muted groups list beside muted objects and residents —
one row per muted group, by group id, with the same
name-or-fallback rule ("Group <first 8 hex>") and the
same sort (display name, case-insensitive, then id).
The detail carries the kind: "MUTED GROUP" for the
title, "TYPE: GROUP" on the detail line. UNMUTE
dispatches by the row's kind to `unmuteGroup` /
`unmuteResident` / `unmuteObject`, and the local record
drops only when the grid send succeeds — the step-37
rule, unchanged. The inventory view's MUTED badge counts
all three sets.

## What this step does not do

- No group-invitation filter — the invitation carries no
  inviter id and the log keys on the transaction id (see
  above); that stays a named limit, not a silent gap.
- No muting of by-name entries — the seed parses them
  but never lists or suppresses them (a name is not an
  id, and two groups sharing a name are distinct mutes).
- No MUTE button on the membership detail — its composer
  row is quarters-full (see above); the session view is
  where a group is muted.
- No muting of a group with no session — it has never
  spoken, so there is no session view to mute from (see
  above); the flat viewer or the seed covers it.
- No unfriending, no leaving — a muted group stays a
  membership; muting is not leaving. The membership view
  still lists it, and the LEAVE arm is untouched by a
  mute.
- No Layer 2 — a muted group's pose stream, if it ever
  speaks one, is not filtered here; the mute covers the
  IM surfaces only.

## Verification

Host-verified by ProbeHarness section 117 (17 checks,
harness 1843 total): the group model (mute / unmute /
idempotence / seed merge / independence from the object
and resident sets), the seed's group ids from type-3
entries, the mute / unmute wire (muteType 3, reliable,
before-connect silence), `withoutGroup` on the group log
(drop + latest re-point + no-op identity) and on the
notices store (list + full + latest + no-op identity),
the mixed mute-list rows (sort, kind, fallback), the
session render (MUTE teal on the FRIENDS rect, MUTED dim
while muted, nothing without a label), and the mute-list
detail (the TYPE line carrying the kind). Android compile
clean apart from pre-existing warnings in untouched
files. Still owed: first run on a Quest.
