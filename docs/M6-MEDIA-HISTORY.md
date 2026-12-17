# M6 step 422 — media page back/forward
history, gated before it moves

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 421 named back/forward history the
next piece. Grep confirmed the gap still
real: no `canGoBack` / `goBack` /
`goForward` / `copyBackForwardList`
anywhere in the shell. The honest shape
is set by step 418: an accepted object
navigation replaces the decoder, so a
face's platform history is only ever the
standing WebView's own list — fragment
moves, exact reloads, in-place loads
(parcel click-throughs, same-document
`_blank`), and whatever the initial load
accumulated. There is no cross-navigation
history to claim, and none is invented.
HOME/reload and Asset Blacklist remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model: `MediaDecoderHistory`
  (standing URL, the platform's can-go
  words, the neighbouring entries' URLs
  read from the back-forward list before
  any move — `goBack` itself moves the
  page, so the target is classified
  first or not at all) and
  `mediaHistoryMove`: object media to a
  different http/https document REPORTs
  to the session gate (step 418's
  classification reused unchanged, so
  whitelist and `perms_interact` gate a
  history move exactly as a clicked link,
  ObjectMediaNavigate POST on accept);
  the standing document (exact/fragment)
  and parcel http/https GO IN PLACE; no
  entry that way is NO HISTORY; a can-go
  word whose list names no target is
  UNKNOWN TARGET, refused rather than
  moved ungated; another scheme, or a
  different document while paused, is
  BLOCKED with the page unmoved.
  `mediaHistoryStatusLine` reads GOING
  BACK / GOING FWD (the move ordered,
  never a landing claimed), NO HISTORY,
  HISTORY UNKNOWN, HISTORY BLOCKED; a
  reported move reads NAVIGATING / NAV
  BLOCKED / NAV FAILED through step
  418's line. The target URL never rides
  a status line.
- `ViewerSession.reportMediaHistory`
  accepts a report only for the standing
  WEB impl on the reported URL while
  PLAYING/PAUSED (step 419's position
  discipline); the history clears on an
  accepted/failed navigation, STOP,
  decoder failure, world clear and
  disconnect — a bounce keeps it, the
  page never left. `moveMediaHistory`
  gates the reported target before the
  platform is told anything: REPORT
  rides `navigateMedia` whole, GO IN
  PLACE rides the new `mediaHistoryMove`
  hook (no hook wired refuses as
  UNKNOWN, claiming nothing).
- `AndroidMediaDecoderSource` reports
  the list on page finish and on
  `doUpdateVisitedHistory` (fragment
  moves included), and its `moveHistory`
  re-reads `copyBackForwardList` and
  re-gates the fresh target on the main
  thread before `goBack`/`goForward` —
  a list that moved under the order
  refuses whole, reports the refusal and
  the fresh history, and the page stands.
  A different object document never
  reaches the platform move at all.
- The controls panel (step 417) gains
  BACK/FWD in the seek slots: a WEB row
  reports history and never a position,
  a VIDEO row the reverse, so the slots
  never contend (a reported position
  keeps them). Each button draws only
  while the reported history says that
  way can actually go — no history, no
  button, the empty slot hit-tests as
  nothing. MINI rows draw them too, as
  they draw seek (step 419).

## Recorded choices and gaps

- An accepted document move consumes the
  list: the decoder is replaced (step
  418), so the forward stack above the
  entry moved to does not survive, and
  BACK after an accepted BACK starts
  from the new decoder's fresh list.
  Preserving a shell-side history across
  decoder replacement would be a second
  history beside the platform's — not
  built, and whether it should exist is
  unpinned.
- Parcel media reports its history under
  its synthetic key, but no panel moves
  it: parcel has no controls view (step
  417), so parcel BACK/FWD waits on a
  surface. The pure gate already
  classifies parcel moves in place.
- A paused page's fragment move goes
  (step 418 lets it load); a paused
  different-document move blocks, both
  kinds — the frozen page must not move
  under the wearer.
- Whether Horizon OS's WebView keeps a
  usable back-forward list for an
  offscreen, unattached view, and
  whether `doUpdateVisitedHistory`
  fires for fragment moves there, are
  device checks for the first Quest run;
  a list that never reports simply never
  draws the buttons.
- A plain object link to a download
  still gates as navigation first (step
  420's HEAD Content-Disposition chunk);
  HOME/reload and Asset Blacklist remain
  Joe's calls.

Harness section 476
(`tools/ProbeHarnessMediaHistory.kt`),
14 checks: sanitize, classification
(object report, same-document/fragment
in place incl. paused, parcel in place /
blocked, other scheme and paused
blocked, no-history / unknown-target /
stale list), status lines, session
end-to-end (fragment back in place with
impl unmoved, document back through the
gate with POST owed and list consumed,
refused back bouncing with page and
history standing, no-report / stale /
unhooked moving nothing), panel slots
(BACK only from can-go, seek precedence),
platform pins (list read, re-gate before
goBack, no page-navigation report from
the move), activity pins (wiring,
dispatch, refusal handler never
navigates). No check claims a WebView
ran.

## Next

First Quest run (media draw/touch/drag/
type/ENTER + controls panel + link click
+ seek + download click + `_blank` link
+ BACK/FWD on a real media prim) or the
next M6 parity piece (HEAD-probe
Content-Disposition); HOME/reload and
Asset Blacklist only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
203f01130cb82dae82b1eacfa8df1ac58f039fe7,
tree d9348c9f8b2ddcf4ac3aaf98ac69554925538560
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: one run
exit 0, "M2 verify OK", section 476
all PASS, 5662 total.
UNVERIFIED-ON-DEVICE.
