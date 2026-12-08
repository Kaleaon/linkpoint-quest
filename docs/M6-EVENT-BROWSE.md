# M6 step 128 — browse-all with an empty event query from VR

Dec 8, 2026 (remote b28fb7219bda023c70e473e7aeb8ab0505f87b20). The named later chunk from step 118
(docs/M6-EVENT-SEARCH.md) and step 126 (docs/M6-EVENT-STATUS.md):
"The shell refuses a blank draft like the other searches; the
base allows an empty text, and the grid's EVENTS_NO_QUERY status
bit suggests some grids require one. A deliberate empty-query
browse is a later chunk." The second EVENTS tap with a blank
draft now sends the browse — the packed text "u|0|", in-progress
and upcoming events of every category — instead of refusing
"TYPE A NAME". The view titles itself "BROWSE EVENTS" and reads
"BROWSING..." while the reply is out, so the wearer sees which
ask is running; a grid that requires a query answers
EVENTS_NO_QUERY, which the shell already surfaces as "NO QUERY"
(step 126), so a browse the grid refuses is named, never silent.

## How the browse works

The browse rides the same DirFindQuery (Low 31) the search
rides — the step-118 doc proved the builder and the reply
decode — with only the text changed:

1. The first EVENTS tap latches the arm and opens the VR
   keyboard on EVENT_SEARCH_NAME for the text, as before.
   The hint now names both ways in: "TYPE A NAME OR TAP
   EVENTS TO BROWSE". DONE returns with the draft standing
   and names the pending ask on the teleport view's status
   line — "SEARCH <text>" for a typed text, "BROWSE ALL
   EVENTS" for a blank one — so the wearer sees what the
   next EVENTS tap will do before tapping it.
2. The second tap sends: a blank draft packs as "u|0|"
   (`packEventSearchText("")`, the base's
   `ViewerSession.searchEvents` packed form with an empty
   text) and goes out as a reliable DirFindQuery with
   flags DATE_EVENTS = 32 plus all maturities (117440544)
   and query start 0 — 62 body bytes (AgentData 32 +
   QueryID 16 + str1 6 — the text, its NUL, and the
   length byte — + flags 4 + start 4). The reply arrives
   as `Incoming.DirEventsReply` (Low 37) on the
   `onEventSearchResults` listener, matched by query id
   and applied on the frame tick exactly like a search's.
   A search in flight still makes the tap inert, and a
   send with nowhere to go ("NOT CONNECTED") still stays
   armed with the draft standing, so the wearer retries.
3. The pending search carries `browse: Boolean` — true
   when it went out with a blank text — so the pixels
   provider titles the view "BROWSE EVENTS" (with the
   page past the first) and the rows area reads
   "BROWSING..." while the reply is out. The status line
   reads "BROWSING..." too, the search's "SEARCHING..."
   beside it. A reply landing while the view is open
   replaces the rows at once, and a detail whose event
   left the answer falls back to the list, never a dead
   detail — the browse is a search with no text, and
   everything downstream already treats it as one. The
   timeout is the same 15 s, and the empty answer reads
   "NO EVENTS FOUND" in the plain colour, as before.

## The correction to the step-118 claim

The step-118 doc said a blank text "searches nothing —
the base's `searchPeople` requires non-empty after trim,
and the same rule rides the events search". That was the
people search's rule, not the events search's: the base's
`searchEvents` allows an empty text, and the grid's own
EVENTS_NO_QUERY bit is the half of the conversation that
says some grids require one. The shell no longer refuses
the blank draft on the events search — it sends the
browse and lets the grid answer, rows or refusal, the
way step 126 taught the view to hear both. The people
and group searches keep their blank refusal: their base
shapes require a name, and no browse exists for them.
The places search keeps its blank refusal too — its
browse is the next run's piece, not this step's.

## The trunk: nothing to port

The `dirFindQuery` builder and the `DirEventsReply` decode
were already vendored, byte-identical to
linkpoint-base's, so no trunk file changed and no SEAM
entry is owed. The browse sends through the same builder
the search rides; only the packed text differs, and the
builder takes the text as a parameter.

## Honesty rules

- A browse is deliberate, never a silent default: the
  wearer arms the search, leaves the text blank, and
  taps EVENTS again — the first tap still opens the
  keyboard for a text, and DONE names the browse before
  the send, so nothing browses by accident.
- The view names the ask while it runs ("BROWSE EVENTS" /
  "BROWSING...") and the status line does too, so a
  browse is never mistaken for a search that found
  nothing.
- A grid that requires a query answers EVENTS_NO_QUERY
  and the view reads "NO QUERY" in red — the browse's
  refusal is the grid's answer, not the shell's, and it
  is named on the view's status line like any other
  refusal (step 126).
- The browse's rows are the grid's answer, in the grid's
  order, never re-sorted here — the same rule the search
  rides.

## Threading

Nothing new: the browse flag rides the pending search
the activity already holds in one @Volatile var, and
the loop thread reads it in the pixels provider — one
write swaps the whole value, no torn reads. A reply for
a browse that already timed out or closed drops by
query id before it is stashed, never applied.

## What changed

- `app/src/main/kotlin/app/linkpoint/quest/xr/VrEventSearch.kt`:
  the pure-Kotlin `isEventSearchBrowse` (blank after trim)
  + `EVENT_SEARCH_STATUS_BROWSING` ("BROWSING...") +
  the `browse` flag on `EventSearchSearch` (default false,
  so existing constructions still read as searches) +
  `packEventSearchText`'s doc noting the empty form +
  the file-doc honesty paragraph corrected (the blank
  text is a browse now, not a refusal — the
  `eventSearchTextValid` helper is gone).
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrEventSearchPanel.kt`:
  the `browsing` flag on `EventSearchPanelState` +
  the "BROWSE EVENTS" title + the "BROWSING..." rows-area
  text while a browse is out + the file-doc honesty
  paragraph.
- `app/src/main/kotlin/app/linkpoint/quest/session/RegionConnect.kt`:
  `searchEventsByName` no longer refuses a blank text —
  it packs and sends it (the browse), returning null and
  sending nothing only when not CONNECTED or with no
  circuit.
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`:
  the EVENTS arm's hint ("TYPE A NAME OR TAP EVENTS TO
  BROWSE") + the DONE arm naming the browse ("BROWSE ALL
  EVENTS") or the search ("SEARCH <text>") + the
  `searchEventsByName()` helper sending the browse with
  the flag and the "BROWSING..." status + the pixels
  provider carrying `browsing` from the pending search +
  the state-vars doc + the `eventSearchTextValid` import
  removed.
- `tools/ProbeHarness.kt`: section 182 (8 checks) + the
  section-172 checks updated to the new rule (the blank
  text is a browse that sends, 62 bytes on the wire;
  before connect still sends nothing).
- `hidden_files/verify.sh`: the step-128 header note.

## What is NOT here

- Browse-all with an empty places query — landed as step
  129 (docs/M6-PLACE-BROWSE.md): the same rule, the second
  PLACES tap with a blank draft sending the deliberate
  empty-query browse (a reliable DirPlacesQuery, Low 33,
  61 body bytes); the shell no longer refuses a blank
  draft, and the PLACES_ESTATE_EMPTY bit the step-127 doc
  now surfaces is the grid's half of that conversation.
- Carrying blank-named events (the vendored decode's
  skip vs the base's keep) — the step-126 doc's later
  chunk, still open.
- First run on a Quest.

## Verification

Harness section 182 (8 checks, harness 2550 total): the
model (a blank text packing as "u|0|"; the browse flag
carried and defaulting to a search; the browse timing out
at the same 15 s); the wire (the 62-byte DirFindQuery
with the packed "u|0|" field-for-field; the connect
sending the browse for an empty string); the panel (the
browse title + "BROWSING..." differing from the search's
render, with and without a page; rows listing under the
browse title, never "BROWSING..."; the detail render
ignoring the browse flag). Section 172's updated checks
pin the new rule at the old sites (blank is a browse
that sends; before connect still sends nothing). The
Android compile + NDK compile + host probes + M2 verify
ride `verify.sh`, as usual. First run on a Quest is still
owed.

## Still owed

- First run on a Quest.
- Browse-all with an empty places query.
- Carrying blank-named events (the vendored decode's
  skip vs the base's keep).

## Next

Unlisted — the events search now browses as well as
searches, closing the step-118 / step-126 doc's later
chunk; the next genuinely workable M6 piece is the
next run's call.
