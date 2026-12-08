# M6 step 129 — browse-all with an empty places query from VR

Dec 8, 2026 (remote ae8bb3b52ce19bfb78feb2233336e1663b067fb5). The named later chunk from step 119
(docs/M6-PLACE-SEARCH.md) and step 127 (docs/M6-PLACE-STATUS.md):
"The shell refuses a blank draft like the other searches; the
base allows an empty text, and the grid's PLACES_ESTATE_EMPTY
status bit is the empty-estate note. A deliberate empty-query
browse is a later chunk." The second PLACES tap with a blank
draft now sends the browse — the empty text, DWELL_SORT plus
all maturities, category ANY, an empty SimName — instead of
refusing "TYPE A NAME". The view titles itself "BROWSE PLACES"
and reads "BROWSING..." while the reply is out, so the wearer
sees which ask is running; a grid that requires a query answers
with a status the shell already surfaces (SHORT_STRING, "QUERY
TOO SHORT", step 127), so a browse the grid refuses is named,
never silent.

## How the browse works

The browse rides the same DirPlacesQuery (Low 33) the search
rides — the step-119 doc proved the builder and the reply
decode — with only the text changed:

1. The first PLACES tap latches the arm and opens the VR
   keyboard on PLACE_SEARCH_NAME for the text, as before.
   The hint now names both ways in: "TYPE A NAME OR TAP
   PLACES TO BROWSE". DONE returns with the draft standing
   and names the pending ask on the teleport view's status
   line — "SEARCH <text>" for a typed text, "BROWSE ALL
   PLACES" for a blank one — so the wearer sees what the
   next PLACES tap will do before tapping it.
2. The second tap sends: a blank draft goes out as a
   reliable DirPlacesQuery with the trimmed empty text,
   flags DWELL_SORT = 1024 plus all maturities (117441536),
   category ANY (-1), an empty SimName, and query start 0 —
   61 body bytes (AgentData 32 + QueryID 16 + str1 2 — the
   empty text, its NUL, and the length byte — + flags 4 +
   category 1 + str1 2 for the empty SimName + start 4).
   The reply arrives as `Incoming.DirPlacesReply` (Low 35)
   on the `onPlaceSearchResults` listener, matched by query
   id and applied on the frame tick exactly like a search's.
   A search in flight still makes the tap inert, and a send
   with nowhere to go ("NOT CONNECTED") still stays armed
   with the draft standing, so the wearer retries.
3. The pending search carries `browse: Boolean` — true
   when it went out with a blank text — so the pixels
   provider titles the view "BROWSE PLACES" (with the
   page past the first) and the rows area reads
   "BROWSING..." while the reply is out. The status line
   reads "BROWSING..." too, the search's "SEARCHING..."
   beside it. A reply landing while the view is open
   replaces the rows at once, and a detail whose place
   left the answer falls back to the list, never a dead
   detail — the browse is a search with no text, and
   everything downstream already treats it as one. The
   timeout is the same 15 s, and the empty answer reads
   "NO PLACES FOUND" in the plain colour, as before.

## The correction to the step-119 claim

The step-119 chunk said "A blank text searches nothing —
the shell refuses it like the other searches, even though
the base's `searchPlaces` allows an empty text (the
viewer's places panel opens with an all-Linden-places
query that has none)". That was a shell rule, not the
base's: the base's `searchPlaces` allows an empty text,
and the grid's own SHORT_STRING bit is the half of the
conversation that says some grids require one. The shell
no longer refuses the blank draft on the places search —
it sends the browse and lets the grid answer, rows or
refusal, the way step 127 taught the view to hear both.
The people and group searches keep their blank refusal:
their base shapes require a name, and no browse exists
for them.

## The trunk: nothing to port

The `dirPlacesQuery` builder and the `DirPlacesReply` decode
were already vendored, byte-identical to
linkpoint-base's, so no trunk file changed and no SEAM
entry is owed. The browse sends through the same builder
the search rides; only the text differs, and the builder
takes the text as a parameter.

## Honesty rules

- A browse is deliberate, never a silent default: the
  wearer arms the search, leaves the text blank, and
  taps PLACES again — the first tap still opens the
  keyboard for a text, and DONE names the browse before
  the send, so nothing browses by accident.
- The view names the ask while it runs ("BROWSE PLACES" /
  "BROWSING...") and the status line does too, so a
  browse is never mistaken for a search that found
  nothing.
- A grid that requires a query answers with a status the
  shell already surfaces — SHORT_STRING reads "QUERY TOO
  SHORT" (step 127) — and the view reads it in red: the
  browse's refusal is the grid's answer, not the shell's,
  and it is named on the view's status line like any other
  refusal (step 127).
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

- `app/src/main/kotlin/app/linkpoint/quest/xr/VrPlaceSearch.kt`:
  the pure-Kotlin `isPlaceSearchBrowse` (blank after trim)
  + `PLACE_SEARCH_STATUS_BROWSING` ("BROWSING...") +
  the `browse` flag on `PlaceSearchSearch` (default false,
  so existing constructions still read as searches) +
  the file-doc honesty paragraph corrected (the blank
  text is a browse now, not a refusal — the
  `placeSearchTextValid` helper is gone).
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrPlaceSearchPanel.kt`:
  the `browsing` flag on `PlaceSearchPanelState` +
  the "BROWSE PLACES" title + the "BROWSING..." rows-area
  text while a browse is out + the file-doc honesty
  paragraph.
- `app/src/main/kotlin/app/linkpoint/quest/session/RegionConnect.kt`:
  `searchPlacesByName` no longer refuses a blank text —
  it sends it (the browse), returning null and sending
  nothing only when not CONNECTED or with no circuit.
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`:
  the PLACES arm's hint ("TYPE A NAME OR TAP PLACES TO
  BROWSE") + the DONE arm naming the browse ("BROWSE ALL
  PLACES") or the search ("SEARCH <text>") + the
  `searchPlacesByName()` helper sending the browse with
  the flag and the "BROWSING..." status + the pixels
  provider carrying `browsing` from the pending search +
  the state-vars doc + the `placeSearchTextValid` import
  removed.
- `tools/ProbeHarness.kt`: section 183 (7 checks) + the
  section-173 checks updated to the new rule (the blank
  text is a browse that sends, 61 bytes on the wire;
  before connect still sends nothing).
- `hidden_files/verify.sh`: the step-129 header note.

## What is NOT here

- Carrying blank-named places (the vendored decode's
  skip vs the base's keep) — landed as step 130
  (docs/M6-PLACE-BLANK-NAMES.md).
- First run on a Quest.

## Verification

Harness section 183 (7 checks, harness 2557 total): the
model (a blank text is a browse, a typed one a search;
the browse flag carried and defaulting to a search; the
browse timing out at the same 15 s); the wire (the
61-byte DirPlacesQuery with the empty text
field-for-field; the connect sending the browse for an
empty string); the panel (the browse title +
"BROWSING..." differing from the search's render, with
and without a page; rows listing under the browse title,
never "BROWSING..."; the detail render ignoring the
browse flag). Section 173's updated checks pin the new
rule at the old sites (blank is a browse that sends;
before connect still sends nothing). The Android compile
+ NDK compile + host probes + M2 verify ride `verify.sh`,
as usual. First run on a Quest is still owed.

## Still owed

- First run on a Quest.
- Carrying blank-named places (the vendored decode's
  skip vs the base's keep) — landed as step 130
  (docs/M6-PLACE-BLANK-NAMES.md).

## Next

Unlisted — the places search now browses as well as
searches, closing the step-119 / step-127 doc's later
chunk; the directory searches now all browse as well as
search, and the next genuinely workable M6 piece is the
next run's call.
