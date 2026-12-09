# M6, step 60 — teleport history from VR (Dec 7, 2026)

Remote: a2891885c7b7d6b4d453922da21d84a2768860d7 (tree 4d6e6cc0276395eb46eb929fc3a49f26801204f5, parent 7ec1b285b6687ee8e5557fe0e3d0bac4bb89c254).

Teleport history, from VR at last: the destinations this
login arrived at, newest first, one tap refilling the
teleport form — so a place already visited is a row tap
away instead of a retyped region name. Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

## What landed

- The pure-Kotlin `TeleportHistory` model
  (`app/linkpoint/quest/xr/VrTeleportHistory.kt`):
  `TeleportHistoryEntry` (the region name as the grid sent
  it + the landed spot in whole metres, rounded at record
  time — the simulator lands within centimetres of the
  asked spot, and the form the row refills takes whole
  numbers) + `TeleportHistory` (newest first, cap 20 —
  the lure log's cap) + `withArrival(region, position)`
  + `teleportHistoryPageCount` / `teleportHistoryPageRows`
  (nine rows a page, the page clamped into range, the
  landmark picker's shape). The entry's `label` reads
  "Ahern - 128, 128, 30", and `form()` refills a
  `TeleportForm` with the region + the three coordinates,
  carets at the end, so the refilled form parses back to
  the same destination.
- The record rule — the step's honesty core: an entry
  joins only at the arrival, never at the send. The
  activity's `onTeleportLocal` records the current
  region's name + the landed position, and
  `onTeleportArrived` records the destination's name +
  the re-enter's position. A lookup that found no region,
  a timed-out lookup, a failed teleport, or a request that
  never went out therefore can never pollute the list —
  the flat viewer's world-map history had exactly that
  pollution bug (failed lookups landing in the history),
  and here the record is written at the arrival, so the
  bug class cannot occur. A blank region or a position
  that is not three finite numbers records nothing,
  never a guessed destination. A re-arrival at a
  destination already on the list moves it to the top
  instead of duplicating it (the region matches
  case-insensitively; the coordinates must match
  exactly, so the same region at a different spot is a
  different row). A region crossing is not a teleport
  and is not recorded; the login region is not a
  teleport either.
- The HISTORY button (`VrTeleportPanel.kt` + the
  activity): full width, teal, in the free band between
  the cross-region hint and BACK (y 340..384 — the hint
  ends at y 334, BACK starts at y 392, so the button
  never covers anything the view already draws),
  badged with the recorded count while any arrival
  stands, like LURES above it. The teleport view's
  `TeleportPanelState` gains `historyCount` (default 0,
  so every existing construction still compiles).
- The history picker (`VrTeleportHistoryPanel.kt` + the
  activity): the landmark picker's layout, shared by
  design — the same 1024×512 panel, the same nine rows
  at 28 px pitch, the same BACK rect — with its own hit
  type (`TeleportHistoryHit`: row / PREV / NEXT / BACK)
  so the activity's `when` reads as history, not
  landmark. A row tap refills the teleport form with that
  destination and returns to the form view, where
  TELEPORT sends it again, and the form view's status
  reads "FILLED IN <region>"; the row never teleports by
  itself, so a mistap costs a BACK, not a teleport. An
  empty history reads "NO TELEPORTS YET" — the wearer
  has not arrived anywhere by teleport this login. The
  picker has no status of its own: nothing about it is
  asynchronous, so its status line stays blank.
- The activity's wiring (`QuestVrActivity.kt`): the
  volatile `teleportHistory` (one volatile swap per
  arrival — the region scope writes, the loop thread
  reads, the lure log's pattern) + `historyOpen` /
  `historyPage` + the pixel cache, the pixels-provider
  branch before the teleport view (the history is read
  live each frame, so an arrival landing while the view
  is open fills its rows at once; the page clamps against
  the live list), the click branch before the teleport
  dispatch, the HISTORY arm opening the picker with the
  page reset to the first, and the fresh-login clear
  (`TeleportHistory.EMPTY`, the view closed, the page
  reset — the offer / friend / lure logs' rule: the
  history is this login's record, and a destination the
  wearer wants to keep is a landmark, which is what the
  landmark picker is for) + the Exit VR close.
- No SEAM entry is owed — no trunk file changed, no new
  wire, no port: the arrivals the history records are
  the existing TeleportLocal / TeleportFinish paths.

## What is NOT here

- Persisting the history across logins — LANDED as M6 step
  163 (docs/M6-TELEPORT-HISTORY-PERSIST.md): the step-60
  session-only rule is gone; the history now persists per
  account and merges back on a fresh login, the step-153 /
  154 / 162 shape. The landmark picker stays the
  keep-forever route.
- Recording region crossings or the login region (they
  are not teleports).
- A "clear history" button (the list is twenty rows at
  most and a fresh login clears it; the wearer never
  needs to clear it mid-login).
- First run on a Quest.

## Verification

ProbeHarness section 114 (12 checks, harness 1801
total): `withArrival` recording a region + its landed
spot newest first; refusing a blank region and a bad
position (short, NaN, infinite); rounding the landed
spot to whole metres; a re-arrival refreshing to the top
without duplicating (case-insensitive region match) and
the same region at a different spot staying a different
row; the cap at 20 dropping the oldest; paging (nine
rows a page, the page clamped); a row refilling the form
and parsing back to the same destination, with the label
reading "Ahern - 128, 200, 30"; the teleport view's hit
test mapping HISTORY on its rect (LURES still mapping
above it, the gaps null, BACK still mapping below it);
the history picker's hit test mapping rows / PREV /
NEXT / BACK; the teleport view's render drawing HISTORY
teal, badged with the recorded count; the history
picker's render drawing rows bright and the empty state
dim. The older section-73 check "teleport panel itemAt
misses the gaps..." needed one probe moved: its 0.74
point is the HISTORY button now (v 0.6641..0.75), so the
gap probe reads 0.658 — the sliver between the hint text
and HISTORY — no source change. Still owed: first run on
a Quest.
