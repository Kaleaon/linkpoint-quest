# M6 step 126 — the DirEventsReply StatusData from VR

Dec 8, 2026 (remote 3020b43f07ac4d396dd44d898ebb7fb5b1b3f4e4). The named later chunk from step 118
(docs/M6-EVENT-SEARCH.md): "The reply's StatusData (BANNED_WORD
and the rest) — the vendored decode drops it; carrying it is a
later chunk." The events search now reads the grid's status
notes, not only its hits: a search refused for a banned word,
a too-short query, a disabled search, or a missing day /
category / query names the refusal on the view's status line,
in red; an empty answer still reads "NO EVENTS FOUND" in the
plain colour.

## How the status works

The reply carries its status in a StatusData block after the
result rows — a Variable block, one S32 per block, the viewer
reading block 0. The vendored `DirEventsReply` decode now
reads it the base's way:

1. The decode reads the results exactly as before (the
   blank-name skip stood until M6 step 131, which dropped
   it — docs/M6-EVENT-BLANK-NAMES.md — so a blank-named
   event now lists under "UNNAMED"), then reads the
   status as `if (r.remaining >= 1 && r.u8() > 0) r.s32()
   else 0`: block 0's value when the reply carries a
   StatusData block, 0 when it carries none or the block
   count is zero. A grid sending one block per hit repeats
   the value, so block 0 is the whole note.
2. `Incoming.DirEventsReply` carries the status beside the
   query id and the rows, and `EventSearchReply` carries it
   from the listener into the tick — the same stash-and-apply
   path the results ride, so the status can never arrive
   for a search that already timed out or closed.
3. The tick names the line from `eventSearchStatusLine`:
   the refusal words joined, or null when the reply
   carries no note. A null line falls back to "NO EVENTS
   FOUND" for an empty answer and to blank for hits, as
   before — so a bare FOUND_NONE (the grid's "nothing
   matched") reads exactly as it did before this step, and
   only a refusal changes the line.
4. The error flag rides `eventSearchStatusIsError`: anything
   but FOUND_NONE alone is an error, drawn red. FOUND_NONE
   alone is an answer, not a failure.

## The words

The bits are linkpoint-base's `DirSearchStatus`, the events
meanings (`EventSearchStatus` in `VrEventSearch.kt`): 1
BANNED_WORD → "BANNED WORD", 2 SHORT_STRING → "QUERY TOO
SHORT", 4 FOUND_NONE → no word (the empty answer already
names it), 8 SEARCH_DISABLED → "SEARCH DISABLED", 16
EVENTS_NO_DATE_OFFSET → "NO DATE", 32 EVENTS_NO_CATEGORY →
"NO CATEGORY", 64 EVENTS_NO_QUERY → "NO QUERY". The words
join in bit order with a space, the inspector's `permWords`
idiom. Bits the shell does not name collapse to one
"STATUS <bits>" word carrying their raw mask, the powers
view's unknown-bits idiom — a grid note is never silently
dropped, and a future bit shows up as a number the wearer
can report instead of silence.

## The trunk: one read ported

`Messages.kt` gains the StatusData read on the
`DirEventsReply` decode arm plus the `status` field on
`Incoming.DirEventsReply` — ported field-for-field from
linkpoint-base (`EventsSearchResults.status`, read the
base's way), the same divergence class as the step-16
port; docs/SEAM.md records the new blob
`241592d1b40a12d813f6c8b051794f8bbbde3183`. `Wire.kt` is
untouched — no new message id, no number moved — and the
harness's feed Wire blob pin stands. One vendored
imperfection stays, not fixed in the trunk (the family
rule — corrections live in the shell's docs):

- The vendored decode carried a blank-name skip until M6
  step 131 dropped it (docs/M6-EVENT-BLANK-NAMES.md) — the
  base keeps every hit, and the shell now does too, listing
  a blank-named event under "UNNAMED".
- The vendored `Messages.kt` docstring on `dirFindQuery`
  still says events ride "flags 8" — the stale pre-1.21
  form, noted in the step-118 doc. The builder takes the
  flags as a parameter, so only the comment is wrong.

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
  `Incoming.DirEventsReply` gains `status: Int`; the
  decode arm reads the StatusData block the base's way
  (block 0, 0 when absent).
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrEventSearch.kt`:
  the pure-Kotlin `EventSearchStatus` bits (the base's
  `DirSearchStatus`, events meanings) +
  `eventSearchStatusWords` / `eventSearchStatusLine` /
  `eventSearchStatusIsError` + the `status` on
  `EventSearchReply` + the file-doc bullet corrected (the
  decode no longer drops the block).
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`:
  the `onEventSearchResults` listener passes the reply's
  status into `EventSearchReply`; `onEventSearchTick`
  names the line from it, falling back to "NO EVENTS
  FOUND" / blank as before.
- `tools/ProbeHarness.kt`: section 180 (10 checks) + the
  feed Messages blob pin moved to the new blob + the
  section-172 decode check now also pins status 0 on a
  body with no StatusData block.
- `docs/SEAM.md`: the Messages.kt entry gains the step-126
  port; the Wire.kt entry loses a step-123 paragraph the
  step-123 run had filed under the wrong file (it named
  `ImDialog.REQUEST_LURE`, which lives in Messages.kt,
  and claimed Messages.kt's blob — Wire.kt's true last
  blob is the step-121 one, `df4ef8fb…`, which the
  harness pins).
- `hidden_files/verify.sh`: the step-126 header note.

## What is NOT here

- The places StatusData — the step-119 doc's later chunk:
  the vendored `DirPlacesReply` decode still drops its
  StatusData block, so a places search still sees the
  grid's hits, never its status notes. The same shape as
  this step (the QueryData count byte first, then the
  block-0 read), a later chunk.
- Browse-all with an empty event query — landed as step 128
  (docs/M6-EVENT-BROWSE.md): the second EVENTS tap with a
  blank draft sends the deliberate empty-query browse
  (packed "u|0|"), and the view titles itself "BROWSE
  EVENTS" while it runs.
- First run on a Quest.

## Verification

Harness section 180 (10 checks, harness 2532 total): the
model (the seven bits' values; each refusal bit's word
and FOUND_NONE / 0 naming nothing; the join in bit order;
unknown bits collapsing to "STATUS <bits>"; the line null
with no note and naming a refusal otherwise; the error
rule — everything but FOUND_NONE alone); the wire (the
FOUND_NONE empty answer; block 0 winning over a second
block; status 0 on a zero count; the section-172 body
with no StatusData block still parsing with status 0);
the connect (the listener delivering the status with the
rows); the panel (a refused status rendering on the
status line, red where the plain line is not). The
Android compile + NDK compile + host probes + M2 verify
ride `verify.sh`, as usual. First run on a Quest is still
owed.

## Still owed

- First run on a Quest.
- The places StatusData (docs/M6-PLACE-SEARCH.md).
- Browse-all with an empty event query — landed as step 128
  (docs/M6-EVENT-BROWSE.md): the second EVENTS tap with a
  blank draft sends the deliberate empty-query browse
  (packed "u|0|"), and the view titles itself "BROWSE
  EVENTS" while it runs.
- Carrying blank-named events (the vendored decode's
  skip vs the base's keep).

## Next

Unlisted — the events search now hears the grid's
refusals as well as its hits; the next genuinely
workable M6 piece is the next run's call.
