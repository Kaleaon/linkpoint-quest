# M6 step 130 — carry blank-named places from VR

Dec 8, 2026 (remote ee1ccebec5b2a5a9d7c2d05cd66e3e0dcec05a6c). The named later chunk from step 119
(docs/M6-PLACE-SEARCH.md) and step 127
(docs/M6-PLACE-STATUS.md): "Carrying blank-named places
(the vendored decode's skip vs the base's keep)". The
vendored `DirPlacesReply` decode dropped any hit whose
parcel id was the zero UUID or whose name was blank, while
linkpoint-base keeps every hit the grid answers with — its
decode reads `List(n) { PlaceHit(...) }` with no skip at
all. The shell now carries the base's rule: a place the
grid answered without a name still lists, under "UNNAMED",
and a place it answered without an id still lists too —
but its TELEPORT refuses "NO PLACE ID" instead of asking
the dataserver about the zero UUID.

## How the carry works

The decode (`app/linkpoint/core/net/Messages.kt`) drops
its guard — the `if (pid != NULL_UUID &&
name.isNotBlank())` around the append — and carries every
hit in the grid's order, the base's shape field-for-field.
The StatusData read step 127 ported is untouched: the
status still reads block 0's value, 0 when the reply
carries none. The trunk port is the same divergence class
as the step-16 port (the android trunk's decode skips
null-id / blank-name hits, so this file diverges from the
trunk pin by that carry until a trunk re-vendor brings it
in); docs/SEAM.md records the new blob
`cfe75ff7cc20927b83710663000912d23fbb8149`.

A carried hit with no name needs a name to draw under.
The pure-Kotlin `placeSearchDisplayName`
(`app/linkpoint/quest/xr/VrPlaceSearch.kt`) reads the
grid's own name, or "UNNAMED" when the grid sent none —
blank or whitespace-only. "UNNAMED" is a label that says
the place has no name, never an invented one: the profile
view's "Resident" for a blank sender is the same idiom.
The activity applies it where the rows and the detail are
built from the live results each frame, so a row reads
"UNNAMED (DWELL 12)" and the detail's NAME line reads
"NAME: UNNAMED".

A carried hit with no id needs a teleport rule. The
dataserver has no parcel to report a position for, and a
ParcelInfoRequest for the zero UUID is an ask about
nothing — so the pure-Kotlin `placeTeleportRefusal`
(`app/linkpoint/quest/xr/VrPlaceTeleport.kt`) refuses the
zero UUID with "NO PLACE ID" and nothing else, the pay /
buy refusal idiom, and the activity's `teleportFromPlace`
names it on the view's status line in red and sends
nothing. The detail's TELEPORT button draws dimmed for a
null-id place (`teleportAvailable` on
`PlaceSearchPanelState`, false exactly then), the
findingPlace dimming's idiom — a tap still dispatches, so
the wearer learns why instead of tapping a dead button.

## What is NOT here

- The events / groups / people decodes carry their own
  skips still: the events decode drops blank-named events
  (`if (name.isNotBlank())`), the groups decode drops
  null-id / blank-name groups, the people decode drops
  null-id people. Carrying those is a separate later chunk
  each — one surface per step, and each needs its own
  display label and its own un-sendable-action rule the
  way this step's UNNAMED / NO PLACE ID pair works here.
- Two null-id places in one answer share the zero-UUID
  detail key: both list as rows, and a tap on either
  opens the detail of the first — the friends list's
  "keeps the first of a repeat" idiom. A null-id place
  has no identity to key on, so first-wins is the honest
  rule, and the rows themselves never collide (they are
  by visible index, not by id).
- The `dirPlacesQuery` default flags (0x401, not the
  base's 117441536) stay wrong in the vendored builder —
  the shell passes the base's flags explicitly, so only
  the default is wrong, noted in the step-119 doc.
- First run on a Quest.

## Files

- `app/src/main/kotlin/app/linkpoint/core/net/Messages.kt`
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrPlaceSearch.kt`
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrPlaceTeleport.kt`
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrPlaceSearchPanel.kt`
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`
- `tools/ProbeHarness.kt`: section 184 (7 checks) + the
  section-173 decode check now pinning the carry + the
  feed Messages blob pin + the new imports.
- `docs/SEAM.md`: the Messages entry.
- `hidden_files/verify.sh`: the step-130 header note.

## Verification

Harness section 184 (7 checks, harness 2564 total): the
model (`placeSearchDisplayName` — blank / whitespace-only
→ "UNNAMED", a real name verbatim, surrounding spaces
kept; the row text and the detail lines reading UNNAMED
through it); the wire (the decode carrying a null-id hit
in the grid's order, a blank-name hit's for-sale / auction
/ dwell surviving the carry); the list (two null-id places
listing as two rows); the refusal (`placeTeleportRefusal`
— the zero UUID → "NO PLACE ID", any real id → null);
the panel (the detail render dimming TELEPORT when
`teleportAvailable` is false, the default state carrying
it true; an UNNAMED row rendering differently from a
named row). Section 173's decode check now pins the carry
at the old site (three hits in, three hits out, the blank
name carried in the middle). The Android compile + NDK
compile + host probes + M2 verify ride `verify.sh`, as
usual. First run on a Quest is still owed.

## Still owed

- First run on a Quest.
- Carrying blank-named events / groups / people (each
  decode's own skip, each a later chunk).

## Next

Unlisted — the places search now carries the grid's whole
answer, named or not; the next genuinely workable M6 piece
is the next run's call.
