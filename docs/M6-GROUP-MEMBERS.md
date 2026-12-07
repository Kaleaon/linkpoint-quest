# M6, step 66 — a group's member list, read from VR (Dec 7, 2026)

Remote: 35e9b04278066dcd162441589378c52122c78f6e (tree bd6bc95b785b9232396dc7b5656f9029834c2638, parent 1f18eac725fd3b640c126de2a25881794f7fb756).

The membership detail names a group and its notices,
but not the people in it. This step adds the member
list: a MEMBERS button on the detail opens the list
for that group, paged at nine rows, and a row tap
opens the member's detail — name, title,
contribution, owner mark, online status. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## Where the wire lives

The pair is linkpoint-base's, ported field-for-field
(`groupMembersRequest`, linkpoint-base
`Messages.kt`; the decode in the base's
`GroupMembersReply` arm; `ViewerSession
.requestGroupMembers`): `GroupMembersRequest` Low
366 and `GroupMembersReply` Low 367. The request
body is four UUIDs in order — agent, session, group,
a fresh request id — 64 bytes, reliable. The reply
decode is AgentData uuid, group uuid, request uuid,
s32 member count, u8 member count again, then per
member: uuid, s32 contribution, str1 online status
("Online" / "Offline" on the UDP path), u64 powers,
str1 title, bool isOwner.

Two divergences from the base, both recorded in
docs/SEAM.md: the Android trunk carried neither
message id (366 / 367 are new), and the shell sends
the request on UDP only — the base prefers the
GroupMemberData capability (an LLSD POST carrying
the same fields for groups over 255 members) and
falls back to UDP; the shell has no capability
path yet, so a group over 255 members reads as a
partial list, and the store keeps the grid's total
beside the members so the title says so —
"MEMBERS (12 OF 300)". The capability path is a
named later chunk, not this step.

## The model

`GroupMember` (id, contribution, onlineStatus,
powers, title, isOwner) is the base's model, carried
over. `VrGroupMembers` holds one list per group:
`withMembers` replaces a group's list wholesale —
the reply is the grid's latest list, so a member who
left the group leaves the store, and a fresh reply
replaces an old one rather than merging into it.
`listedMembers` sorts by display name
case-insensitive, then id, so two members with the
same name still order deterministically; a member
whose name the lookup has not answered yet reads
"Resident", the chat fallback, never the UUID.
Online is the grid's "Online" string,
case-insensitive; anything else reads as offline.
`withoutGroup` drops one group's list and count; an
empty map returns the same store. `clear` drops the
whole store on a fresh login.

The store holds no names: names come from the
display-name lookup the presence listener drives
the same way, and the activity re-reads the live
store plus the live names each frame, so a member
whose name arrives while the view is open joins
the list at once.

## The view

The MEMBERS button is a plain view button like
NOTICES — teal, full width, in the free band
between the notices toggle (ends y 260) and the
composer row (starts y 320): `PanelRect(0.0469f,
0.5078f, 0.9062f, 0.1016f)`. It opens the members
view, a sub-view of the membership detail like the
notices view: the list, paged at nine rows (the IM
thread list's layout), then a member detail. The
list reads "LOADING..." while the reply is still on
its way and "NO MEMBERS YET" when the reply landed
empty, so a slow answer never reads as an empty
group. A row tap opens the detail for that member:
NAME / TITLE / CONTRIBUTION / OWNER / STATUS. No
actions on the detail — the member-to-profile jump
is a named later chunk.

The list asks once per group per login: the request
goes out when the view opens, unless the store
already holds a list for the group or a request is
already in flight. A failed send un-marks the
request and sets "COULD NOT LOAD", so the wearer
can try again. The view closes on BACK, when the
group is left (the leave-success handler closes it
with the notices view), when the group leaves the
membership under it (the provider falls back to
the membership list), and on a fresh login (the
store clears with the notices store). Muting a
group does not drop its members (M6 step 63):
muting quiets a group's messages, and the member
list is a read, not a message — the membership
stays, so the list stays.

## What this step does not do

- No GroupMemberData capability path — the base's
  large-group LLSD POST. A group over 255 members
  reads as the reply's first 255, and the title
  names the total so the partial read is visible.
  (Landed as M6, step 68 — docs/M6-GROUP-MEMBER-DATA.md:
  when the region offers the capability the list comes
  back whole, and the UDP reply is only the fallback.)
- No member-to-profile jump — the detail names the
  member and stops; the jump to their profile is a
  later chunk.
- No member actions — no kick, no role change, no
  invite from the list. The view is a read.
- No Layer 2 — a member's pose stream is a
  separate surface; the list shows who is in the
  group, not how they move.
- No change to the notices toggle, the composer
  row, or the leave arm — the MEMBERS button sits
  in the band between them and touches neither.

## Verification

Host-verified by ProbeHarness section 120 (18
checks, harness 1880 total): the request (reliable
Low 366, agent / session / group / request in
order, 64 bytes), the reply decode field-for-field
(including an empty reply), the send (reliable,
with the ids, nothing before connect), the
delivery to the listener, the rows (name, Resident
while unresolved, Online only for the grid's
"Online", the row line), the store (wholesale per
group, sort by name then id, nothing for a group
with no list, withoutGroup, clear), the paging (at
nine, clamped), the title (whole, partial, paged),
the hit tests (rows, footer, BACK only on the
detail, the MEMBERS band on the membership
detail — the old 0.55 / 0.6055 gap probes moved to
the 8 px band between MEMBERS and the composer
row), and the renders (MEMBERS teal in the free
band, LOADING / NO MEMBERS YET / rows, the detail
lines). Android compile clean apart from
pre-existing warnings in untouched files. Still
owed: first run on a Quest.
