# M6 step 134 — a group's title, set from VR

Dec 8, 2026 (remote 92e6a7de5d2c6981efc4b455a0fd3a49b90cbaae). The named later chunk from step 70
(docs/M6-GROUP-ROLES.md) and the named separate step from
docs/M6-GROUP-ACTIVATE.md: "The group title (which role's
title shows in the group — `GroupTitleUpdate`, Low 377) is
a separate step, not this one: the tag is the group, the
title is which of its roles speaks for you." The tag is
which group speaks for the wearer; the title is which of
its roles speaks for them inside it. The shell now sets
it: the membership detail names the title currently shown
and opens a picker of the wearer's titles in that group,
and a tap sets one through `GroupTitleUpdate`.

One honesty note, because the roles step could point at
a base decode and this one can too: linkpoint-base reads
the reply as `List(r.u8()) { GroupTitleChoice(r.str1(),
r.uuid(), r.bool()) }` (base-seed `Messages.kt`,
checked Dec 8, 2026) and sends the request and the
update as two 64-byte AgentData + group + id bodies —
the port is the base's shape field-for-field, and the
absence was the trunk's divergence (the vendored trunk
carries none of the three ids).

## How the title works

The picker is driven by the reply, never by the roles
list. The roles list may include roles the wearer does
not hold, and sending an update for an unheld role
would be a blind guess — so the shell asks the grid
which titles are ours and which is selected
(`GroupTitlesRequest`, Low 375), and the reply
(`GroupTitlesReply`, Low 376) is the authority: each
choice names the title string, the role it belongs to,
and whether it is the title currently shown. A title is
always set by role id, never by its string — two roles
may share one title, and the string alone could not tell
them apart.

The entry point is the membership detail (the tag's
home). It gains a TITLE button in the free band between
the four detail lines (ending y 160) and the NOTICES
toggle (y 208): full width at y 160..208, teal, its
label naming the title currently shown — "TITLE:
<title>" — or "TITLE: —" while no titles list ever
landed. A title is settable for any group, not only the
active one: it shows when that group becomes active.
The detail asks for the group's titles when it opens,
so the button reads true the same frame the picker
does.

The picker (`VrGroupTitlePanel.kt`) is the role picker's
shape (step 72): "TITLES FOR <name>" with the page,
nine rows a page, the shown row marked " (TITLE)" and
dim, PREV / BACK / NEXT in the footer. "LOADING..."
while the request is out; "NO TITLES YET" when the
reply landed empty — a group whose titles the grid
never names is empty, never broken. A tap on any other
row sends the `GroupTitleUpdate` (Low 377) naming that
role, and the record follows the send (the step-38
delete rule): the store marks that role selected only
when the update went out, and the grid's next reply
confirms it. A tap on the already-shown title sends
nothing — the row is dim and the mark already says it
is the title, the offer detail's answered-button idiom.
A send with nowhere to go (not connected) says "NOT
CONNECTED" on the view's status line and records
nothing.

The store (`VrGroupTitles`) mirrors the roles store:
the title lists per group from the reply, wholesale
per group — each reply replaces that group's titles
outright, so a title the grid removed leaves the view
when the next reply lands. The rows sort by title,
case-insensitive, then by role id (the membership
list's idiom), so two roles sharing a title stay
distinct and in a stable order. A blank title is a real
choice (the Everyone role often carries none): it
reads "(NO TITLE)", never an empty row, and never a
name invented for it. The detail's label reads "(NO
TITLE)" when the shown title is blank, and "—" while
no list landed or no choice stands selected — "no title
known" is not "no title".

The trunk port is the same divergence class as the
step-16 port: `Wire.kt` gains `GroupTitlesRequest`
(375) / `GroupTitlesReply` (376) / `GroupTitleUpdate`
(377) right after `GroupRoleDataReply`; `Models.kt`
gains `GroupTitleChoice`; `Messages.kt` gains
`Incoming.GroupTitlesData` + the `GroupTitlesReply`
decode arm + the `groupTitlesRequest` /
`groupTitleUpdate` builders. docs/SEAM.md records the
new blobs (`62c83ff8…`, `571df63a…`, `00a2b75a…`).
`RegionConnect` gains `requestGroupTitles` +
`setGroupTitle` + the `onGroupTitles` listener, each
mirroring the roles pair (`requestGroupRoles` /
`onGroupRoles`). The activity's titles view closes on
a fresh login (the store with it), on leaving the
group, and in `closeChatPanel` — the roles view's
shape, view by view.

## What is NOT here

- A title for a group the wearer does not belong to:
  the picker only ever opens from a membership detail,
  and a group that left the membership closes the view
  with it, falling back to the membership list.
- A title the grid refuses: the update carries no
  reply of its own, only the next `GroupTitlesReply` —
  a refused set reads as the old title standing when
  the next reply lands, never as a set that never
  happened. The wearer sees the confirmation in the
  status line ("TITLE SET - <title>") and the reply
  behind it.
- The active group on the flat status line / the
  wearer's own nameplate (named in
  docs/M6-GROUP-ACTIVATE.md): the flat status line half
  landed as M6 step 136
  (docs/M6-ACTIVE-GROUP-STATUS.md); the wearer's own
  nameplate is still open. The title is
  which role speaks inside the group, not where the
  group itself is shown. The detail names it; the
  status line now names the group too.
- The people directory search view (unlisted, bigger):
  the four directory searches are otherwise complete —
  places, events and groups have views, people only has
  the by-name add — and it stays the next genuinely
  workable M6 piece for the next run's call.

## Verification

Host-verified by ProbeHarness section 188 (21 checks,
harness 2606 total): the three wire ids and their order
after `GroupRoleDataReply`, both builders as reliable
64-byte bodies, the reply decode with the selected mark
and a blank title carried as blank, the store's
wholesale replace / sort / selected-label / send-following
record / drop rules, the row lines, the paging clamp,
the title function, both layouts' hit tests, the
picker's LOADING / empty / full renders with the shown
row dim and the rest bright, the detail's TITLE button
render, and the connect's request / set / listener /
silent-drop behaviour. The step-64 toggle-band check's
0.35 gap probe now reads TITLE (the button fills that
gap) — re-pitched, the step-116 precedent. Full
`verify.sh` green (`M2 verify OK`), log
`docs/verify-2026-12-08-m6-group-title.log`.
Still owed: first run on a Quest.
