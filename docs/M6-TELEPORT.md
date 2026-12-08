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
  (PanelPixels.kt). The band between the action row and the
  cross-region hint carries the LURES sub-view button (step 47)
  and, since step 123, its REQUESTS half — see
  docs/M6-TELEPORT-LURE.md and docs/M6-TELEPORT-REQUEST.md. The layout is the single source of truth for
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
  right of DONE — the same size as DONE and INVENTORY, no badge.
  The step-19 doc called it the last free slot on the chat view;
  step 106 (docs/M6-BALANCE-REFRESH.md) took the right-hand gap
  between DONE and TELEPORT for BALANCE, so the bottom row's
  left-hand gap — between INVENTORY and DONE — is the last free
  slot now, and the next view lives inside another view.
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
- The cross-region gap is closed (M6 step 20,
  docs/M6-EVENT-QUEUE.md): the event queue runs, and a
  cross-region teleport's TeleportFinish re-enters on the
  destination instead of asking for a fresh login. The view +
  status still say the wearer logs in again after the move
  only while no event queue is running (a region that offers
  no `EventQueueGet`, or a dead queue). HOME is usually another
  region, so the same applies to it. The form never claims an
  arrival it cannot complete.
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

- The event queue + TeleportFinish arrival landed as M6 step 20
  (docs/M6-EVENT-QUEUE.md) — a cross-region teleport now
  reconnects instead of asking for a fresh login, while the
  queue runs.
- Landmark teleport landed as M6 step 21 (below).
- First run on a Quest.

## Step 21 — landmark teleport (Dec 6, 2026)

Step 21 landed Dec 6, 2026 (remote
276b9bf526cee6ed51279fda9416d1659fc50dbc).

Landmark teleport — the teleport view's LANDMARKS button opens
a picker of the wearer's landmarks, and tapping one teleports
to it. The request half existed since step 19 (the trunk
builder + `teleportHome`'s null-landmark form); this step adds
the picker, the list, and the send.

## What landed

- The pure-Kotlin `VrLandmarks` (`app/linkpoint/quest/xr/VrLandmarks.kt`):
  the Landmarks system folder (`typeDefault == 3`, `FT_LANDMARK` —
  linkpoint-base `InventoryOrphans`) resolved from the inventory
  skeleton ([VrInventory.folderByType], the same lookup the
  calling-card folder and the Current Outfit Folder use), and the
  landmark items inside it (asset type 3, `AT_LANDMARK` — the
  trunk's `InventoryItem` table), sorted by name like the
  inventory view sorts its rows. A blank name reads as
  "UNNAMED LANDMARK" on the row (the chat logs' "Resident"
  discipline). Paging at nine rows, clamped like the
  attachment-point picker.
- The landmark picker view (`app/linkpoint/quest/xr/VrLandmarkPanel.kt`):
  the `LandmarkPanelState` / `LandmarkPanelLayout` / `LandmarkHit` /
  `renderLandmarkPanelPixels` quartet — the title carrying the page
  ("LANDMARKS (2/3)"), one bright row per landmark, PREV / BACK /
  NEXT in the footer band (dimmed past either end), "LOADING..."
  while the folder's contents are still being fetched, "NO
  LANDMARKS YET" for a fetched-but-empty folder — sharing the
  list layout (`ImPanelLayout`) with the IM view and the
  attachment-point picker, so the lists can never drift.
- The region connect (`app/linkpoint/quest/session/RegionConnect.kt`):
  `teleportLandmark` (reliable TeleportLandmarkRequest, Low 65),
  false — and sending nothing — when not CONNECTED or with no
  circuit, like `teleportTo` / `teleportHome`. The simulator
  answers the same way: a landmark is almost always another
  region, so its landing arrives as TeleportFinish over the event
  queue (step 20) and reports through `onTeleportArrived`; a
  same-region landmark lands with TeleportLocal instead.
- The teleport view (`app/linkpoint/quest/xr/VrTeleportPanel.kt`):
  the LANDMARKS button — the action row is now thirds
  (TELEPORT / HOME / LANDMARKS), like the X / Y / Z row, instead
  of halves.
- The activity wiring (`QuestVrActivity.kt`): the `landmarkOpen` /
  `landmarkPage` / `landmarkStatus` / `landmarkLoading` state +
  pixel cache, `openLandmarkPicker` (fetches the Landmarks
  folder's contents on open when they are not loaded yet — the
  retry the inventory view promised, for this one folder; a
  folder the skeleton never knew says "NO LANDMARKS FOLDER" at
  once, a failed fetch says "COULD NOT LOAD" and re-opening
  retries), `sendTeleportLandmark`, the click dispatch (a row
  teleports, PREV / NEXT walk the pages, BACK returns to the
  teleport view), and `setTeleportStatus` — the teleport
  listeners (start / progress / failure / landing / arrival)
  and the sends now write to the view that is open, so a
  landmark teleport's arrival lands on the picker while it is
  open and on the form when the wearer already went back; the
  flat status line mirrors the open view the same way. A failed
  re-enter says "TELEPORT FAILED" on the picker too. The picker
  closes with the chat panel, on a fresh login, and on session
  end — a picker from the old login never rides into the new one.

## What the wearer sees

- LANDMARKS on the teleport view opens the picker, listing the
  wearer's landmarks by name (or "LOADING..." while the folder
  loads, "NO LANDMARKS YET" when they have none).
- Tapping a landmark sends the request: the status says
  `TELEPORTING TO <name>...` (with the fresh-login warning
  appended while no event queue runs), then `ARRIVED IN
  <region>` when the arrival comes back, or `TELEPORT FAILED:
  <the simulator's reason>`.
- Not connected says `NOT CONNECTED` and leaves the picker open
  on the same row, so the wearer retries from it.
- No Landmarks folder in the login skeleton says `NO LANDMARKS
  FOLDER` — an empty list would claim the wearer has no
  landmarks when the shell simply does not know where they live.
- The flat status line carries the same last result (`— Teleport:
  ARRIVED IN <region>`) so the wearer can read it without
  reopening the view.

## Honesty rules (all harness-checked)

- Which UUID the request carries: the landmark inventory item's
  `id` — that is what the base sends, in two places:
  `ViewerSession.teleportToLandmark` ("Teleports to a landmark
  by its inventory item id") and the base's
  `Messages.teleportLandmark` ("AgentData + the landmark item
  id"), and the flat PC viewer calls it with `item.id`
  (`pc-seed/.../TextMode.kt`). The vendored trunk copy's comment
  says "landmark asset UUID" — loose wording on the same field,
  not a different value; the base governs. If a simulator ever
  answers that it wants the asset id instead, the fix is a
  one-line change at the send site — the entry keeps the item id
  and the model never invents one.
- No Landmarks folder, or a folder whose contents were never
  fetched, reads as no landmarks — never as a guessed folder or
  a stale list from an earlier login (the inventory is
  per-account and replaced on a fresh login, so the list follows
  it).
- Only asset-type-3 items are landmarks: a folder could hold
  other kinds, and those never appear as rows — a tap on one
  could never teleport anywhere.
- A tap sends the tapped row's item id, never the first match
  (two landmarks sharing a name keep their ids distinct).
- "LOADING..." and "NO LANDMARKS YET" are different states, and
  the wearer can tell which one they are in.
- A failed send leaves the picker open with the refusal on its
  status line, so the wearer retries from the same row instead
  of losing it.

## Verify

Host-verified by ProbeHarness section 75 (18 checks, harness 1271
total): the folder + asset types (FT_LANDMARK 3 / AT_LANDMARK 3),
the list (sorted, landmark items only, empty without a folder /
until fetched, non-landmark types excluded), the blank-name label,
the paging (count + clamping), the picker layout (rows + footer
hits / misses, rects inside, rows above the footer), the picker
render (title + rows, LOADING... vs NO LANDMARKS YET, the page in
the title, the status red on error, PREV / NEXT dimming), the
teleport view's LANDMARKS button (thirds action row, hit, label),
and the connect (TeleportLandmarkRequest bytes with the landmark
item id, nothing before connect). Plus the android compile clean +
NDK compile clean (real + stub) + the host probe / session /
swapchain / copy / frame / sample / filament / quad / face checks
the verify runs. Everything is UNVERIFIED-ON-DEVICE until a real
Quest runs it.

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
