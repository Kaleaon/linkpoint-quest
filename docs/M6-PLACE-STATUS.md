# M6 step 127 — the DirPlacesReply StatusData from VR

Dec 8, 2026 (remote ba20ada2ed061726d21123544513ae82ae836b7f). The named later chunk from step 119
(docs/M6-PLACE-SEARCH.md): "The reply's StatusData (BANNED_WORD
and the rest) — the vendored decode drops it; carrying it is a
later chunk." The places search now reads the grid's status
notes, not only its hits: a search refused for a banned word,
a too-short query, a disabled search, or an estate part that
came back empty names the refusal on the view's status line,
in red; an empty answer still reads "NO PLACES FOUND" in the
plain colour.

## How the status works

The reply carries its status in a StatusData block after the
result rows — a Variable block, one S32 per block, the viewer
reading block 0. The vendored `DirPlacesReply` decode now
reads it the base's way:

1. The decode reads the results exactly as before (the
   blank-name / null-id skip stands — see below), then reads
   the status as `if (r.remaining >= 1 && r.u8() > 0) r.s32()
   else 0`: block 0's value when the reply carries a
   StatusData block, 0 when it carries none or the block
   count is zero. A grid sending one block per hit repeats
   the value, so block 0 is the whole note. The QueryData
   count byte rides first, as before — the shape the
   step-126 doc named ("the QueryData count byte first,
   then the block-0 read").
2. `Incoming.DirPlacesReply` carries the status beside the
   query id and the rows, and `PlaceSearchReply` carries it
   from the listener into the tick — the same stash-and-apply
   path the results ride, so the status can never arrive
   for a search that already timed out or closed.
3. The tick names the line from `placeSearchStatusLine`:
   the refusal words joined, or null when the reply
   carries no note. A null line falls back to "NO PLACES
   FOUND" for an empty answer and to blank for hits, as
   before — so a bare FOUND_NONE (the grid's "nothing
   matched") reads exactly as it did before this step, and
   only a refusal changes the line.
4. The error flag rides `placeSearchStatusIsError`:
   anything but FOUND_NONE alone is an error, drawn red.
   FOUND_NONE alone is an answer, not a failure.

## The words

The bits are linkpoint-base's `DirSearchStatus`, the places
meanings (`PlaceSearchStatus` in `VrPlaceSearch.kt`): 1
BANNED_WORD → "BANNED WORD", 2 SHORT_STRING → "QUERY TOO
SHORT", 4 FOUND_NONE → no word (the empty answer already
names it), 8 SEARCH_DISABLED → "SEARCH DISABLED", 16
PLACES_ESTATE_EMPTY → "ESTATE EMPTY". The words join in
bit order with a space, the inspector's `permWords`
idiom. Bits the shell does not name collapse to one
"STATUS <bits>" word carrying their raw mask, the powers
view's unknown-bits idiom — a grid note is never silently
dropped, and a future bit shows up as a number the wearer
can report instead of silence. Bit 16 is the places-only
one: the base's PLACES_ESTATE_EMPTY shares it with the
events-only EVENTS_NO_DATE_OFFSET, and the two never meet,
one reply kind each.

## The trunk: one read ported

`Messages.kt` gains the StatusData read on the
`DirPlacesReply` decode arm plus the `status` field on
`Incoming.DirPlacesReply` — ported field-for-field from
linkpoint-base (`PlacesSearchResults.status`, read the
base's way), the same divergence class as the step-16
port; docs/SEAM.md records the new blob
`555faf397e6d527d8b8a2d576c5e08254e48b77a`. `Wire.kt` is
untouched — no new message id, no number moved — and the
harness's feed Wire blob pin stands. Two vendored
imperfections stay, not fixed in the trunk (the family
rule — corrections live in the shell's docs):

- The vendored decode carries every hit the base's way
  since M6 step 130 (docs/M6-PLACE-BLANK-NAMES.md) — a
  blank-named place lists as "UNNAMED", a null-id place's
  TELEPORT refuses "NO PLACE ID". The harness pins the
  carry (section 173's decode check, section 184).
- The vendored `Messages.kt` docstring on `dirPlacesQuery`
  still carries the wrong default flags (0x401, not the
  base's 117441536) — the shell passes the base's flags
  explicitly, so only the default is wrong, noted in the
  step-119 doc.

## Honesty rules

- A status of 0 means the grid said nothing about the
  search — the line falls back to the empty answer or to
  blank, never to an invented note.
- A refusal names itself even when the grid also sent
  hits: the line reads the status, not the row count.
- The status line draws in both modes — the panel renders
  it after the list / detail branch — so a reply landing
  while the detail is open names the note on the detail
  too, and a row tap still clears the line.
- A status the shell does not name reads "STATUS <bits>",
  never silence and never a guessed word.

## Threading

Nothing new: the status rides the reply the region scope
already stashes in one @Volatile var, and the loop
thread's frame tick applies it with the results — one
write swaps the whole value, no torn reads. A reply for a
search that already timed out or closed drops by query id
before it is stashed, status and all.

## What changed

- `app/src/main/kotlin/app/linkpoint/core/net/Messages.kt`:
  `Incoming.DirPlacesReply` gains `status: Int`; the
  decode arm reads the StatusData block the base's way
  (block 0, 0 when absent).
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrPlaceSearch.kt`:
  the pure-Kotlin `PlaceSearchStatus` bits (the base's
  `DirSearchStatus`, places meanings) +
  `placeSearchStatusWords` / `placeSearchStatusLine` /
  `placeSearchStatusIsError` + the `status` on
  `PlaceSearchReply` + the file-doc bullet corrected (the
  decode no longer drops the block).
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`:
  the `onPlaceSearchResults` listener passes the reply's
  status into `PlaceSearchReply`; `onPlaceSearchTick`
  names the line from it, falling back to "NO PLACES
  FOUND" / blank as before.
- `tools/ProbeHarness.kt`: section 181 (10 checks) + the
  feed Messages blob pin moved to the new blob + the
  section-173 decode check now also pins status 0 on a
  body with no StatusData block.
- `docs/SEAM.md`: the Messages.kt entry gains the step-127
  port.
- `hidden_files/verify.sh`: the step-127 header note.

## What is NOT here

- Browse-all with an empty event query — the shell still
  refuses a blank draft like the other searches; the
  EVENTS_NO_QUERY bit the step-126 doc now surfaces is the
  grid's half of that conversation. A deliberate
  empty-query browse is a later chunk.
- Browse-all with an empty places query — the same rule:
  the shell refuses a blank draft, and the
  PLACES_ESTATE_EMPTY bit this step now surfaces is the
  grid's half of that conversation. A deliberate
  empty-query browse is a later chunk.
- First run on a Quest.

## Verification

Harness section 181 (10 checks, harness 2542 total): the
model (the five bits' values; each refusal bit's word
and FOUND_NONE / 0 naming nothing; the join in bit order;
unknown bits collapsing to "STATUS <bits>"; the line null
with no note and naming a refusal otherwise; the error
rule — everything but FOUND_NONE alone); the wire (the
FOUND_NONE empty answer; block 0 winning over a second
block; status 0 on a zero count; the section-173 body
with no StatusData block still parsing with status 0);
the connect (the listener delivering the status with the
rows); the panel (a refused status rendering on the
status line, red where the plain line is not). The
Android compile + NDK compile + host probes + M2 verify
ride `verify.sh`, as usual. First run on a Quest is still
owed.

## Still owed

- First run on a Quest.
- Browse-all with an empty event query — landed as step
  128 (docs/M6-EVENT-BROWSE.md).
- Browse-all with an empty places query — landed as step
  129 (docs/M6-PLACE-BROWSE.md).
- Carrying blank-named places (the vendored decode's
  skip vs the base's keep) — landed as step 130
  (docs/M6-PLACE-BLANK-NAMES.md).

## Next

Unlisted — the places search now hears the grid's
refusals as well as its hits, closing the step-119 doc's
later chunk; the next genuinely workable M6 piece is the
next run's call.
