# M6 teleport — step 19 (Dec 6, 2026)

Step 19 landed Dec 6, 2026 (remote
284957e6e8c77d82c7d06520b1de3cdd69df5288).

Teleport to a region by name + coordinates, and teleport home —
the flat viewer's movement feature, rebuilt for VR one step at a
time. The request half is complete; the cross-region arrival
half waits on the event queue (the next step).

## What landed

- The pure-Kotlin `TeleportForm` (`app/linkpoint/quest/xr/VrTeleport.kt`):
  the teleport form's four texts + carets (region / X / Y / Z),
  the parse into a `TeleportDestination` (region blank, an
  unparseable coordinate, a non-finite one, or one outside its
  range — X / Y 0..256, Z 0..4096 — parses to nothing, never to a
  guessed spot), the first refusal in field order (`NAME A
  REGION`, `X MUST BE A NUMBER`, `X MUST BE 0-256`, …), and the
  map-block → region-handle rule (`regionHandleFor`, the flat
  viewer's exact formula — linkpoint-base `ViewerSession.teleport`:
  the first block whose name matches case-insensitively, then
  `((block.x * 256L) shl 32) or (block.y * 256L)`). The coordinates
  start at the base's defaults (128 / 128 / 30); the region starts
  blank and the activity prefills it with the current region's
  name when the view opens, so a same-region teleport needs no
  typing at all. `isCrossRegion` (case-insensitive, blank current
  region reads as not cross-region — the shell does not know, so
  it claims nothing) is the test the view's status uses.
- The teleport view (`app/linkpoint/quest/xr/VrTeleportPanel.kt`):
  the `TeleportPanelItem` / `TeleportPanelLayout` / `TeleportPanelState`
  / `renderTeleportPanelPixels` quartet — REGION + X / Y / Z field
  boxes with windowed values + carets, TELEPORT + HOME buttons,
  the cross-region hint, BACK in the chat DONE's spot, the status
  line — sharing the panel palette + 5×7 font with the form
  (PanelPixels.kt). The layout is the single source of truth for
  the pixels and the hit test, the same discipline as the other
  views.
- The region connect (`app/linkpoint/quest/session/RegionConnect.kt`):
  `lookupRegionHandle` (MapNameRequest on the circuit, the
  simulator's MapBlockReply completing the wait, bounded by the
  base's 15 s — `RegionLookup.Found` / `NoSuchRegion` / `TimedOut`
  / `NotConnected`), `teleportTo` (reliable TeleportLocationRequest
  with the handle + coordinates + the trunk builder's +Y
  look-at) and `teleportHome` (reliable TeleportLandmarkRequest
  with the null landmark), each false — and sending nothing — when
  not CONNECTED or with no circuit. The dispatch routes
  TeleportStart / TeleportProgress / TeleportFailed / TeleportLocal
  to four listeners, completes a waiting lookup on MapBlocks, and
  on TeleportLocal moves the camera to the new position at once
  and sends an AgentUpdate (the flat viewer's TeleportLocal
  handling) — the session's own-avatar record catches up from the
  object feed, so the camera may sit on the sim's word for a tick,
  never on a guess.
- The chat view's TELEPORT button (`VrChatPanel.kt`): bottom row,
  right of DONE — the last free slot on the chat view (the top row
  is full, the bottom row's left half is the inventory's), the same
  size as DONE and INVENTORY, no badge. The next view lives inside
  another view.
- The activity wiring (`QuestVrActivity.kt`): the `teleportOpen` /
  `teleportForm` / `teleportStatus` state, the pixels-provider
  branch, the click dispatch (a field tap opens the VR keyboard on
  that field — `LoginFormField.TELEPORT_REGION` / `_X` / `_Y` /
  `_Z`, zero rects like CHAT / IM / GROUP — DONE on the keyboard
  returns to the teleport view; TELEPORT sends the parsed form;
  HOME sends the teleport-home request; BACK returns to the chat
  view), `sendTeleport` / `sendTeleportHome`, the four teleport
  listeners (start / progress / failure / same-region landing
  each rewrite the teleport view's status line + the flat line),
  the `teleportLine()` on the flat status line, and the close on
  `closeChatPanel` / fresh login / Exit VR (the form resets to the
  defaults on a fresh login, so a region + coordinates from the old
  login never rides into the new one).

## What the wearer sees

- TELEPORT on the chat view opens the form, prefilled with the
  current region's name and 128 / 128 / 30.
- TELEPORT with a valid form: the lookup runs, then the request —
  the status says `TELEPORTING...` while the simulator answers.
  A same-region teleport lands with `ARRIVED`; a refused one
  says `TELEPORT FAILED: <the simulator's reason>`; a bad form
  says what is wrong (`NAME A REGION`, `X MUST BE 0-256`, …)
  before anything goes out; an unknown region says `NO REGION
  NAMED <name>`; a lookup the grid never answers says `REGION
  LOOKUP TIMED OUT`; not connected says `NOT CONNECTED`.
- HOME sends the teleport-home request with no form at all.
- The flat status line carries the same last result (`— Teleport:
  ARRIVED`) so the wearer can read it without reopening the view.

## Honesty rules (all harness-checked)

- A form that does not parse sends nothing — the wearer fixes
  the form instead of the shell guessing a spot (the refusal
  names the field and its range).
- A region name the grid does not answer for is `NO REGION
  NAMED`, never a guessed handle; a lookup the grid never answers
  is `TIMED OUT`, never a stale handle from an earlier lookup (the
  deferred is cleared only when it is still ours).
- The cross-region gap is the named one: a teleport to another
  region lands with TeleportFinish, which arrives over the event
  queue — and this shell has no event queue yet
  (docs/M2-ENVIRONMENT.md names it as its own step). Until that
  step lands, a cross-region teleport's request goes out and its
  progress reports, but the wearer is NOT reconnected to the new
  region: the view says so before the tap (the hint line) and the
  status says `TELEPORTING TO <name> - LOG IN AGAIN AFTER THE
  MOVE` when the request goes out — and the wearer logs in again
  after the move (the login reply's region is where the agent is).
  HOME is usually another region, so the same applies to it. The
  form never claims an arrival it cannot complete.
- A same-region teleport is complete: the request, the progress,
  and the landing (TeleportLocal moves the camera + sends an
  AgentUpdate at once). The camera may sit on the sim's word for
  a tick — the session's own-avatar record catches up from the
  object feed — never on a guess.
- The handle formula is the base's, verbatim: the map block's X/Y
  are region-grid units (each 256 m), packed as `((x * 256L) shl
  32) or (y * 256L)`. A name match is case-insensitive, first
  match wins (the flat viewer's rule).

## Still owed

- The event queue (`EventQueueGet` in the caps map — the vendored
  trunk's `EventQueue` long-polls it already) + the TeleportFinish
  arrival: the destination sim's SimIP / SimPort / SeedCapability
  / CircuitCode, then the re-enter on the new region (the
  CrossedRegion re-enter machinery, reused) — after that step, a
  cross-region teleport reconnects instead of asking for a fresh
  login. That is the next M6 step.
- Landmark teleport (`teleportLandmark` — the trunk builder exists,
  the view has no landmark picker yet).
- First run on a Quest.

## Verify

Host-verified by ProbeHarness section 73 (29 checks, harness 1236
total): the form parse / refusals / defaults / withRegion / withEdit,
the handle formula + case-insensitive first-match + unknown-name
miss, the cross-region test, the keyboard fields' labels + zero
rects, the panel layout (inside + no overlap) + itemAt hits/misses,
the panel render (border / title / fields / value + caret / status
red on error), the chat TELEPORT button (rect + hit + label), and the
connect (MapNameRequest bytes + Found / NoSuchRegion / TimedOut /
NotConnected, TeleportLocationRequest bytes, TeleportLandmarkRequest
bytes, the four listeners' routing + the TeleportLocal camera move
on the AgentUpdate, the no-listener drop). Plus the android compile
clean + NDK compile clean (real + stub) + the host probe / session /
swapchain / copy / frame / sample / filament / quad / face checks
the verify runs. Everything is UNVERIFIED-ON-DEVICE until a real
Quest runs it.
