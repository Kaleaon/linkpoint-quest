# M6, step 55 — the group membership list view (Dec 7, 2026)

Remote: 7bb9aaeb4f1b17664e878144b709fd4c1b483514 (tree 777e6c8625c1af0fe06a53712b42971396d5d953, parent 49964171aa823575ae311f67b13c1df9025b771c).

The wearer's whole group list, from AgentGroupDataUpdate —
every group they are in, whether or not it has a session —
so a group with no session can be left from VR at last.
The list is the named follow-up the step-54 doc owed: the
session view could only leave a group the wearer was
talking in. Still UNVERIFIED-ON-DEVICE: first run on a
Quest.

## The list

`VrMembership.kt` (pure Kotlin, no Android imports) is
the membership list: one `MembershipEntry` per group
(the id + the name as the grid gave it), keyed by group
id. `fromGroupData` builds it from AgentGroupDataUpdate
— a later entry for the same group id wins, like a later
update from the grid — and `listedMemberships` sorts by
display name, case-insensitive, then by id, so two groups
sharing a display name stay distinct and in a stable
order. A blank name keeps the membership (the membership
is real; only the label is missing) and displays as
"Group chat", the same label the sessions use — a label,
not a name claim.

The list is the grid's latest list, wholesale: each
AgentGroupDataUpdate replaces it outright (the same shape
as the coarse-nearby whole-region list), so a group the
grid no longer lists leaves the view when the next update
lands. A leave confirmed by LeaveGroupReply also drops
the group locally at once (`withoutGroup`) — the wearer
does not wait for the next update to see the leave land.
If a later update still lists the group (a stale list, or
a membership the grid re-sent), the row comes back — a
re-appearing row is honest about what the grid last said,
and the wearer leaves it again rather than the shell
pretending the grid agreed. The activity holds the list
in one @Volatile var (`groupMembership`), written by the
region scope's `onAgentGroupData` listener and read by the
loop thread (the membership view) and the UI thread (the
status line); a fresh login clears it with the log.

The list is paged at nine rows (`membershipPageCount` /
`membershipPageRows`, the landmark picker's shape): the
grid allows up to 70 groups and nine rows a page cannot
hold them all. A page past either end clamps, never reads
past the list.

## The view

`VrGroupMembershipPanel.kt` (pure Kotlin, no Android
imports) is the list + one group's detail on the same
quad panel. The group list view (M6 step 6) gains a
MEMBERSHIP button — bottom-right of BACK, mirroring
INVITES bottom-left — that opens the list; a row opens
that group's detail. The membership view is a sub-view
of the group view, not a chat-view button: the chat view
is full (the step-19 doc says so — the next view lives
inside another view), and the group view is already the
wearer's groups hub in VR — sessions, invitations, and
now memberships. BACK from the list returns to the group
list; BACK from a detail returns to the list.

LIST: one row per membership — its display name, with
" (CHAT)" while the session log holds a session for it —
all bright, because every row opens a detail; the title
carries the page ("MEMBERSHIP (2/3)") when there is more
than one; the footer carries PREV / BACK / NEXT, a button
past its end drawing dimmed; "NO GROUPS YET" when the
wearer is in no group yet. DETAIL: NAME, ID (the full
UUID, so two same-named groups stay distinct), and
SESSION (OPEN while the session log holds a session for
it, NONE otherwise) — with LEAVE teal on the composer
row and BACK under it. A row's session mark comes from
the session log, read the same frame — a group whose
first line arrives while the view is open gains its
"(CHAT)" at once. A detail whose group left the list
under it falls back to the list, never a dead view.

## The leave from the detail

LEAVE on the detail rides the same `GroupLeave` arm the
session view uses (step 54): first tap arms it for that
group ("LEAVE?", lit), second tap sends the leave
through the region connect's `leaveGroup` (reliable
LeaveGroupRequest, Low 347) via the activity's
`leaveGroup` helper, shared with the session view — the
helper's status is mirrored onto the membership view's
own status line, so "LEAVING <name>" and "NOT
CONNECTED" read where the wearer is looking. A leave in
flight reads "LEAVING" and its tap is inert. The arm is
shared between the two views, so arming LEAVE on a
session and opening the same group's detail shows it
lit — one arm, two doors — and a tap while the arm is
live for another group re-targets to this one, never
confirming the other (the step-54 rule). BACK from the
detail or the list clears the pending mark; closing the
group view disarms outright.

The reply is the step-54 confirm-by-reply rule, not the
step-38 delete rule: the session drops only when the
grid's LeaveGroupReply answers success — and this step
the membership drops with it (`groupMembership
.withoutGroup`), the detail falling back to the list
when it was the group left, the status reading "LEFT
<name>" on both views and "Left <name>" on the flat
status line. A refusal reads "CANNOT LEAVE - <name>",
red, on both views, and the membership stays — a sole
owner cannot leave, per the wiki.

## What is NOT here

Joining a group from a search result landed as step 117
(docs/M6-GROUP-SEARCH.md): SEARCH in the title row opens
the group-directory search over the list, and a row tap
arms the join for that group — a second tap sends the
JoinGroupRequest (Low 343) — while the invitation answer
(step 51) stays the other join path, and the grid is
expected to send a fresh AgentGroupDataUpdate after a
membership change — until it does, a newly-joined group is
missing from this list while its sessions still open from
its first line. Activating a group (the group tag,
`ActivateGroup`, Low 368) landed as step 56
(docs/M6-GROUP-ACTIVATE.md): ACTIVATE beside LEAVE on
the detail's composer row, the zero UUID clearing the
tag. Reading a group's notices landed as step 57
(docs/M6-GROUP-NOTICES.md): NOTICES in the middle of the
detail's composer row, opening the notice list for that
group. Paying the group landed as step 59
(docs/M6-PAY-GROUP.md): PAY in the third quarter of the
detail's composer row — the row is quarters now — sending
a group gift through the region connect's `payGroup`. The group
profile cache keeps the left group's name (a re-invite
still names it — true, not a leak); the mute list is
untouched (muting is separate from membership).

## Verification

ProbeHarness section 109 (9 checks, harness 1748
total): the membership build (sort by display name
case-insensitive, later duplicate wins, blank name
falls back to "Group chat"); `member` / `withoutGroup`
(absent ids no-ops); the paging (nine a page, clamped
past either end); the list layout hit test (rows, PREV /
NEXT / BACK, the MEMBERSHIP rect, non-finite null); the
detail layout hit test (LEAVE / BACK); the list render
("NO GROUPS YET" vs rows, the page in the title); the
footer dimming (PREV dimmed on the first page, NEXT on
the last); the detail render (LEAVE teal, lit while
armed, dimmed while leaving, the SESSION line naming
the session); the group list render drawing MEMBERSHIP
teal on the bottom-right rect.
