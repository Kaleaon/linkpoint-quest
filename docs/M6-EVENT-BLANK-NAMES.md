# M6 step 131 — carry blank-named events from VR

Dec 8, 2026 (remote ab6c7e9577cd2f24f1a00d3e7fce50baf3fcf2ad). The named later chunk from step 130
(docs/M6-PLACE-BLANK-NAMES.md): "Carrying blank-named events /
groups / people (each decode's own skip, each a later chunk)". The
vendored `DirEventsReply` decode dropped any hit whose name was
blank, while linkpoint-base keeps every hit the grid answers with —
its decode reads `List(n) { EventHit(...) }` with no skip at all.
The shell now carries the base's rule: an event the grid answered
without a name still lists, under "UNNAMED", and its TELEPORT
still works — the event's identity is its event id, which the
carry keeps, so no refusal is owed the way the place's zero UUID
owed one.

## How the carry works

The decode (`app/linkpoint/core/net/Messages.kt`) drops its guard —
the `if (name.isNotBlank())` around the append — and carries every
hit in the grid's order, the base's shape field-for-field.
The StatusData read step 126 ported is untouched: the status still
reads block 0's value, 0 when the reply carries none. The trunk port
is the same divergence class as the step-16 port (the android trunk's
decode skips blank-name hits, so this file diverges from the trunk
pin by that carry until a trunk re-vendor brings it in); docs/SEAM.md
records the new blob
`1960b6dcf71d1af43ad125ec554761c154765973`.

A carried hit with no name needs a name to draw under. The
pure-Kotlin `eventSearchDisplayName`
(`app/linkpoint/quest/xr/VrEventSearch.kt`) reads the grid's own
name, or "UNNAMED" when the grid sent none — blank or
whitespace-only. "UNNAMED" is a label that says the event has no
name, never an invented one: the profile view's "Resident" for a
blank sender and the places search's "UNNAMED" are the same idiom.
The activity applies it where the rows and the detail are built
from the live results each frame, so a row reads "UNNAMED (Dec 9)"
and the detail's NAME line reads "NAME: UNNAMED".

A carried hit needs no teleport rule. The place step owed one
because the place's identity is its parcel id, and a null-id place
has none — a ParcelInfoRequest for the zero UUID is an ask about
nothing. The event's identity is its event id (a U32), which the
carry keeps verbatim: a blank-named event still asks the dataserver
for its own info (EventInfoRequest, Low 179) and teleports to the
reply's global position exactly like a named one. Two blank-named
events in one answer never collide either — their event ids differ,
so the detail key (the event id, the step-118 rule) opens the right
one, never the first of a repeat the way two null-id places share
the zero UUID.

## What is NOT here

- The groups / people decodes' skips are carried, one
  surface per step: groups by step 132
  (docs/M6-GROUP-BLANK-NAMES.md), people by step 133
  (docs/M6-PEOPLE-NULL-ID.md) — each with its own display
  label and its own un-sendable-action rule the way the
  places step's UNNAMED / NO PLACE ID pair works there.
- An event id of 0 would still ask the dataserver about event 0:
  the grid assigns event ids, and no reply in the harness or the
  base's shape says 0 is a null — inventing a refusal for it would
  be guessing at the grid. If a grid ever answers one, the
  EventInfoRequest goes out and the reply's position (or its
  absence, "NO POSITION") decides, the step-121 honesty rule.
- First run on a Quest.

## Files

- `app/src/main/kotlin/app/linkpoint/core/net/Messages.kt`
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrEventSearch.kt`
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`
- `tools/ProbeHarness.kt`: section 185 (7 checks) + the
  section-172 decode check now pinning the carry + the
  feed Messages blob pin + the new import.
- `docs/M6-EVENT-SEARCH.md` + `docs/M6-EVENT-STATUS.md`:
  the two stale blank-name-skip notes corrected (the
  step-126 doc's "skip stands" and "still skips" lines, and
  the step-118 doc's harness paragraph).
- `docs/SEAM.md`: the Messages entry.
- `hidden_files/verify.sh`: the step-131 header note.

## Verification

Harness section 185 (7 checks, harness 2571 total): the
model (`eventSearchDisplayName` — blank / whitespace-only
→ "UNNAMED", a real name verbatim, surrounding spaces
kept; the row text and the detail lines reading UNNAMED
through it); the wire (the decode carrying a blank-name hit
in the grid's order, its event id / date / flags surviving
the carry); the list (two blank-named events listing as two
rows, three distinct event ids); the teleport (the carried
hit's event id building a reliable EventInfoRequest carrying
1002, so the blank name never blocks the teleport); the
panel (an UNNAMED row rendering differently from a named
row, an UNNAMED detail rendering differently from a named
detail). Section 172's decode check now pins the carry at
the old site (three hits in, three hits out, the blank
name carried in the middle). The Android compile + NDK
compile + host probes + M2 verify ride `verify.sh`, as
usual. First run on a Quest is still owed.

## Still owed

- First run on a Quest.
- Blank-named groups / null-id people are carried now:
  groups by step 132 (docs/M6-GROUP-BLANK-NAMES.md),
  people by step 133 (docs/M6-PEOPLE-NULL-ID.md).

## Next

Unlisted — the events search now carries the grid's whole
answer, named or not; the next genuinely workable M6 piece
is the next run's call.
