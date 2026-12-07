# M6, step 68 — the GroupMemberData capability path, from VR (Dec 7, 2026)

Remote: 416187b44ceef2ac4e93e295a634a90a675e6f32 (tree 11461e1ad6de81a199c25d06152263b4be39c14b, parent c069157b21fe3acfd58e18ead46cfafd09cac018).

The member list (M6, step 66 — docs/M6-GROUP-MEMBERS.md)
came over UDP only: a reliable GroupMembersRequest (Low 366)
answered by a GroupMembersReply (Low 367) whose member-count
block is a u8, so a group over 255 members read as a partial
list — "MEMBERS (12 OF 300)". The base prefers the
GroupMemberData capability for this: one LLSD POST carrying
the group id alone, answered with the whole list plus the
grid's total count, and the UDP pair is only the fallback
for a region that offers no capability. This step adds the
path the base already owns, and the member view stops
capping at 255 whenever the region offers it. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## Where the wire lives

The request body and the reply shape are linkpoint-base's
`GroupCapsProtocol` (`memberDataRequestBody` /
`parseMemberDataResponse`, in the base's `GroupStore.kt`),
ported field-for-field into the shell's own
`session/GroupMemberData.kt` — the base's
`ViewerSession.requestGroupMembers` is the caller the shell
mirrors: the capability URL from the caps map, a 60 s LLSD
POST (`application/llsd+xml` both ways), the answer parsed
the base's way, and the UDP request only when the region
offers no capability. No trunk file changed and no new wire
exists, so no SEAM entry is owed — the parse is shell-owned
code in the `DisplayNames` / `InventoryFetch` idiom, not a
vendored-trunk divergence.

Two deliberate divergences from the base's parse, both
honest improvements, not drift:

- The base's parse returns a Pair and drops the reply's
  `member_count`. The shell keeps it: the member list's
  title names the grid's total ("MEMBERS (12 OF 300)"), and
  a caps reply that listed fewer than its total must still
  read as partial. When the reply carries no
  `member_count`, the count is the listed size — the caps
  answer is whole by construction, so the two agree.
- The base reads `last_login` with a bare `.toString()`,
  which prints "LlsdDate(iso=…)" for a real LLSD `<date>`
  element. The shell reads the date's `iso` instead (a
  plain string reads as itself, anything else as ""), so a
  member's last login reaches the view as the date the grid
  sent, never as a parser type name.

The capability is already in the trunk's `Caps.WANTED`
list, so the seed fetch asks for it — no explicit ask
needed, unlike GetDisplayNames.

## The model

`GroupMemberDataResult` (group id, members, member count)
is the parsed answer. `GroupMemberData.fetch` is the POST:
null on a blank URL, a failed request, a non-2xx answer, or
an unparseable reply — never throwing except on
cancellation, the display-names idiom. `VrGroupMembers`
gains the three-argument `withMembers(groupId, members,
memberCount)` the caps answer rides; the UDP reply's
`withMembers(Incoming.GroupMembersData)` delegates to it,
so both paths are the same store update — a member who left
the group leaves the view whichever path answered, and the
title's partial-list honesty holds on both.

## The last-login honesty

The caps reply carries no live online flag: its members
report `last_login`, a date, where the UDP reply reports
"Online" / "Offline". The `GroupMember.onlineStatus` field
carries whichever the path gave it — the model is the
base's, unchanged — and the row reads the difference:
`GroupMemberRow` gains `lastLogin`, set from any status
string that is neither "Online" nor "Offline" (the UDP
path only ever sends those two, so any other string is a
caps-path date). The row line reads "(last seen
2026-01-01)" for such a member and the detail's STATUS
line reads "LAST SEEN 2026-01-01" — a caps-path member
online right now is never shown offline for having logged
in this morning, and a member the grid never named online
is never shown online either. The UDP rows are unchanged:
"(Online)" / "(Offline)", "ONLINE" / "OFFLINE".

## The activity

`requestGroupMembersFor` chooses the path: when the region
offers the capability the list comes back over
`RegionConnect.fetchGroupMembersViaCaps`, launched on the
region scope like the inventory fetches (the fetch never
throws except on cancellation, so no catch rides there —
catching Exception would swallow the scope's own
cancellation), and the answer joins the store straight
from the fetch; when it offers none, the UDP
GroupMembersRequest goes out as before and the reply lands
through the listener. Either way the once-per-group dedup
and the fresh-login clear are unchanged, and a failed ask
un-marks the group with "COULD NOT LOAD" on the view's
status line, so opening the view again retries it.

## What this step does not do

- No change to the UDP path — the request, the decode, and
  the listener are step 66's, untouched; a region with no
  GroupMemberData capability lists exactly as before,
  capped at 255 with the title naming the total.
- No member actions — no kick, no role change, no invite
  from the list. The view is still a read.
- No Layer 2 — a member's pose stream is a separate
  surface; the list shows who is in the group, not how
  they move.
- No change to the names lookup — a caps-path member's
  display name still comes from GetDisplayNames, and an
  unresolved member still reads "Resident" until it
  answers.
- No online presence from the caps path — the grid sends
  no live flag there, and the shell does not invent one
  from the last-login date (a member whose last login was
  today may or may not be online now; "last seen" says
  only what the grid said).

## Verification

Host-verified by ProbeHarness section 122 (14 checks,
harness 1897 total): the request body (the group id alone
as an LLSD `<uuid>`), the reply parse field-for-field
(titles, the defaults' powers, owner Y/N, the last-login
date, the title index, the contribution), the member count
beside the list (the reply's `member_count`, else the
listed size), the empty-list / null-shape rules, the
skipped bad entries (an unparseable member id, a non-map
entry, an out-of-range title index), `lastLoginOf` (an
LLSD date, a string, nothing), the fetch (the POST to the
capability URL with the body, the parsed answer; null on
non-2xx, a blank URL, and an unparseable reply), the
region connect's fetch (null before connect and with no
capability; the whole list over the capability with no UDP
request sent), the store (a caps answer recording like a
UDP reply), the row (a caps last-login date carried as
lastLogin, never as offline; Online / Offline unchanged),
the row line and status line ("(last seen 2026-01-01)" /
"LAST SEEN 2026-01-01"), and the detail render (LAST SEEN
for a caps member, ONLINE and OFFLINE for UDP members).
Android compile clean apart from pre-existing warnings in
untouched files. Still owed: first run on a Quest.
