# M6 step 132 — carry blank-named groups from VR

Dec 8, 2026 (remote 39ba091f641db74d0d76463bc7dec6a4ae6152ac). The named later chunk from step 131
(docs/M6-EVENT-BLANK-NAMES.md): "Carrying blank-named
groups / people (each decode's own skip, each a later
chunk)". The vendored `DirGroupsReply` decode dropped
any hit whose group id was the zero UUID or whose name
was blank. The shell now carries every hit the grid
answers with, in the grid's order: a group the grid
answered without a name still lists, under "UNNAMED",
and a group it answered without an id still lists too —
but its join refuses "NO GROUP ID" instead of sending
a JoinGroupRequest for the zero UUID.

One honesty note, because the steps 130/131 docs could
point at linkpoint-base and this one cannot: base
carries no group directory search at all — no
`DirGroupsReply` decode, no `searchGroups`, no group
hit type anywhere in base-seed (checked Dec 8, 2026).
So there is no base `List(n) { ... }` with no skip to
cite. The authority here is the SL message template's
own field order — GroupID, Name, Members, SearchOrder,
read whole per hit — plus the family carry rule from
steps 130/131: the grid's answer is the answer, and a
viewer-side skip on a blank name is a filter, not the
wire. The trunk's skip stays a trunk divergence until
a re-vendor brings the carry in.

## How the carry works

The decode (`app/linkpoint/core/net/Messages.kt`) drops
its guard — the `if (gid != NULL_UUID &&
gname.isNotBlank())` around the append — and carries
every hit in the grid's order. The trunk port is the
same divergence class as the step-16 port (the android
trunk's decode skips null-id / blank-name hits, so this
file diverges from the trunk pin by that carry until a
trunk re-vendor brings it in); docs/SEAM.md records the
new blob `b484473cd31e05d9722cad4f087c9f930ed7dc0c`.

A carried hit with no name needs a name to draw under.
The pure-Kotlin `groupSearchDisplayName`
(`app/linkpoint/quest/xr/VrGroupSearch.kt`) reads the
grid's own name, or "UNNAMED" when the grid sent none —
blank or whitespace-only. "UNNAMED" is a label that says
the group has no name, never an invented one: the profile
view's "Resident" for a blank sender and the place
search's "UNNAMED" are the same idiom. The activity
applies it where the rows are built from the live
results each frame, so a row reads "UNNAMED (7 members)",
and passes it into `joinGroup` too, so the join status
reads "JOINING UNNAMED" instead of "JOINING ".

A carried hit with no id needs a join rule. The grid
has no group to join under the zero UUID, and a
JoinGroupRequest carrying it is an ask about nothing —
so the pure-Kotlin `groupJoinRefusal`
(`app/linkpoint/quest/xr/VrGroupSearch.kt`) refuses the
zero UUID with "NO GROUP ID" and nothing else, the pay /
buy / place-teleport refusal idiom, and the activity's
confirm tap names it on the view's status line in red
and sends nothing. The row still arms on the first tap —
the row is the affordance, and a tap still dispatches,
so the wearer learns why instead of tapping a dead row
(the place detail's dimmed TELEPORT idiom, without a
button to dim: the row is the button). The ALREADY A
MEMBER refusal still runs first: a zero-id group is
never a member, so the two refusals never meet.

## What is NOT here

- The people decode keeps its null-id skip still: the
  people search drops null-id people (`if (aid !=
  NULL_UUID)`). Carrying those is the last of the four
  — a separate later chunk, needing its own display
  label and its own un-sendable-action rule the way this
  step's UNNAMED / NO GROUP ID pair works here. (A
  blank-named person needs no carry: the people decode
  never skipped on the name — first + last name read
  verbatim, blank included.)
- Two null-id groups in one answer share the zero-UUID
  join-arm key: both rows read " (JOIN?)" while the arm
  stands, and a confirm tap on either refuses — no send
  either way, so no mis-join, only a shared mark. Two
  blank-named groups never collide: the join arm keys on
  the group id, and the carry keeps each group's own id,
  the events step's "detail key is the event id" idiom.
- First run on a Quest.

## Files

- `app/src/main/kotlin/app/linkpoint/core/net/Messages.kt`
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrGroupSearch.kt`
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`
- `tools/ProbeHarness.kt`: section 186 (7 checks) + the
  section-171 decode check now pinning the carry + the
  feed Messages blob pin + the new imports.
- `docs/SEAM.md`: the Messages entry.
- `hidden_files/verify.sh`: the step-132 header note.

## Verification

Harness section 186 (7 checks, harness 2578 total): the
model (`groupSearchDisplayName` — blank / whitespace-only
→ "UNNAMED", a real name verbatim, surrounding spaces
kept; the row text reading UNNAMED through it, with its
marks); the wire (the decode carrying a blank-name hit
and a zero-UUID hit in the grid's order; a carried
blank-named group's JoinGroupRequest still targeting its
own id); the list (two blank-named groups listing as two
rows, distinct ids); the refusal (`groupJoinRefusal` —
the zero UUID → "NO GROUP ID", any real id → null); the
panel (an UNNAMED row rendering differently from a named
row). Section 171's decode check now pins the carry at
the old site (four hits in, four hits out, the blank
name and the zero UUID carried in the middle). The
Android compile + NDK compile + host probes + M2 verify
ride `verify.sh`, as usual. First run on a Quest is
still owed.

## Still owed

- First run on a Quest.
- Carrying null-id people (the last of the four
  directory decodes).

## Next

Unlisted — the groups search now carries the grid's
whole answer, named or not; the next genuinely workable
M6 piece is the next run's call.
