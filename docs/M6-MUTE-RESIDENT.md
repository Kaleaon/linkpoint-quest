# M6, step 53 — mute residents from VR (Dec 6, 2026)

Remote: ce93ab50733613f5a16cb1ba4a382b70163888a8 (tree 305513eae032be7b6efd11169f534c13f7ef34f2, parent 00eaf45697248f7b5081bb0380010b5c9393fcf5).

The object mute's resident half: a resident muted from VR
goes quiet in every surface that carries their id — their
IMs, group lines, inventory offers, friendship offers,
teleport lures and typing notices never enqueue — and the
mute stands on the grid (muteType 1), so the flat viewer
holds it too and across logins. The MUTE button lives on
the resident's profile view, beside OFFER TELEPORT and
PAY; the mute-list view lists muted residents beside
muted objects, with unmute riding the same
RemoveMuteListEntry. Still UNVERIFIED-ON-DEVICE: first
run on a Quest.

## The wire

- `UpdateMuteListEntry` (Low 263): reliable, agent data +
  the resident id + the best-known name + s32 muteType 1
  + u32 flags 0 — the trunk builder's own table (0
  by-name, 1 resident, 2 object, 3 group), so no SEAM
  entry is owed. The simulator keeps the record.
- `RemoveMuteListEntry` (Low 264): reliable, agent data +
  the resident id + the best-known name ("" when the shell
  never learned one — the id is the key, never an invented
  name). The same builder the object unmute rides: the
  removal carries no mute type.
- The seed (`MuteListRequest`, Low 262 → `MuteListUpdate`
  / `UseCachedMuteList` / `"emptymutelist"`, step 36) now
  carries resident ids too: `MuteListSeed.residentIds`
  from the file's type-1 entries, merged the same way as
  the object ids — a union, never a replace.

## The model

`VrMute.kt` (pure Kotlin, no Android imports) gains the
resident set beside the object set: `MUTE_TYPE_RESIDENT`
= 1, `mutedResidentIds`, `isResidentMuted` /
`muteResident` / `unmuteResident` /
`withSeededResidents`. One value holds both sets, so one
volatile swap carries a mute and its filter together —
the listeners can never read a mute the set does not
have for a frame. The same honesty rules as the object
half: muting is by id, never by name; muting an
already-muted resident changes nothing; the record
survives a region crossing and clears on a fresh login.

## The suppression

The activity's region-scope listeners drop a muted
resident's arrivals before they enqueue, on the same
guard in each: the sender is not ourselves, and the
sender is in the resident set. Own messages are never
muted (the own id can never join the set; the guard says
so anyway). Dropped: IMs (`onInstantMessage`), group
lines (`onGroupMessage`), inventory offers
(`onInventoryOffer`), friendship offers
(`onFriendshipOffer`), teleport lures
(`onTeleportLure`), typing notices (`onTyping` — a
muted resident's typing never shows). The drop blocks
new arrivals only: a muted resident's IM history stays
readable — a mute is not an eraser, the same rule the
flat viewer follows.

Group invitations are NOT filtered, and the doc says so
instead of pretending otherwise: the invitation carries
the inviter's name only, never their id — the wire's
from-agent id IS the group id (`VrGroupInviteLog`), so
there is no resident id to match. The wearer can still
mute the inviter from their profile; the invitation
itself stays until answered or dismissed.

## The MUTE tap

The profile view's composer row is thirds now — OFFER
TELEPORT / MUTE / PAY — so the MUTE button sits beside
the other resident actions. One tap mutes the peer: the
local set joins at once (the suppression is immediate),
their queued lures / friendship offers / inventory
offers drop with it (`withoutResident` on the three
logs, the latest re-pointing at the newest remaining
entry), their typing presence clears, and the grid send
goes out. A failed grid send still mutes locally, and
the status names the unsynced mute ("NOT SYNCED"),
never silently — the step-35 rule. An already-muted
peer answers "ALREADY MUTED" and sends nothing; the
button reads "MUTED", dimmed (`BUTTON_FILL_BUSY`, the
answered-offer dim), so a second tap can never
double-mute. Unmuting rides the mute-list view only —
the one place unmutes live. Muting ourselves is refused
("CANNOT MUTE YOURSELF"); the profile view never opens
on ourselves, and the guard says so anyway. The seed
merges resident ids the same way (their queued lures /
offers drop, their typing clears), and the flat status
line's mute note names the seed ("N resident(s) from
the grid", alongside the objects).

## The mute-list view

`listedMuteRows` lists residents beside objects, in the
same order (by display name, case-insensitive, then by
id), with the kind on each row (`MuteKind.OBJECT` /
`MuteKind.RESIDENT`). A resident with no name reads
"Resident <first 8 hex>", the same fallback shape as
the objects'. The detail draws a TYPE line — NAME /
TYPE / ID / STATUS — and the title reads "MUTED
RESIDENT" for a resident, "MUTED OBJECT" for an object;
the list title is "MUTED" now, never "MUTED OBJECTS".
UNMUTE dispatches by the row's kind to
`unmuteResident` / `unmuteObject`, and the local record
drops only when the grid send succeeds — the step-37
rule, unchanged. The inventory view's MUTED badge counts
both sets.

## What this step does not do

- No group-invitation filter — the inviter's id is not
  in the invitation (see above); that stays a named
  limit, not a silent gap.
- No muting of groups or by-name entries — the seed
  parses them but never lists or suppresses them.
- No unfriending — a muted resident stays a friend;
  muting is not removing. The friends list still shows
  them, and their online notices still merge.
- No Layer 2 — a muted resident's pose stream, if it
  ever speaks one, is not filtered here; the mute
  covers the IM surfaces only.

## Verification

Host-verified by ProbeHarness section 107 (18 checks,
harness 1729 total): the resident model (mute / unmute
/ idempotence / seed merge / independence from the
object set), the seed's resident ids from type-1
entries, the mute / unmute wire (muteType 1, reliable,
before-connect silence), `withoutResident` on the lure
/ friend / offer logs (drop + latest re-point + no-op
identity), the mixed mute-list rows (sort, kind,
fallback, unsynced flag), the profile render (MUTE teal,
MUTED dim, OFFER TELEPORT and PAY still teal on their
thirds), and the mute-list detail (the TYPE line
carrying the kind). The section-103 profile hit test now
pins the thirds (MUTE at u 0.5, the gaps at 0.345 /
0.655 null). Android compile clean apart from
pre-existing warnings in untouched files. Still owed:
first run on a Quest.
