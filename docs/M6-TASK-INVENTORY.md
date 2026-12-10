# M6 step 189 — an object's contents from the inspector

Dec 10, 2026 (remote 01614dec0ba181456d91122a427931b512aea89f). The inspector showed an
object's properties — its name, owner, permissions, sale — but never what was inside it.
A scripted object's scripts and notecards were unreachable from VR: the inventory view
only ever showed *our* inventory, and an object's contents needed a task inventory
request the shell never sent. This step sends it: a CONTENTS button in the inspector's
title row opens the object's contents on the same quad panel — scripts first, then by
name — and a tap on a script or a notecard opens the step-177 / step-176 reader for it.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The wire was already vendored, no SEAM entry owed: `Messages.requestTaskInventory`
  (Low 289, agentData + u32 localId, reliable) and the `Incoming.ReplyTaskInventory`
  decode (task id, serial, filename) plus `TaskInventoryParser.parse` all ride the
  trunk seam the shell already carries — verified against Lumiya's decompiled
  `SLTaskInventories.smali`, where a ReplyTaskInventory starts an Xfer download of the
  named file, the mute seed's shape. The trunk already carries `GetScriptRunning` /
  `SetScriptRunning` / `ScriptRunningReply` (Low 243/244/245) and `UpdateScriptTask`
  (Low 337) too, so the badge and the editor this step enables need no new wire.
- The fetch (`xr/VrTaskInventory.kt`, `TaskInventoryFetch`): one request → one reply →
  at most one Xfer download, the mute seed's discipline exactly — state
  IDLE → REQUESTED → DOWNLOADING; the xfer id an incrementing counter from 1, one per
  download; foreign-id packets ignored; duplicates re-confirmed, never appended twice;
  a gap fails the fetch; EOF completes only at the announced size (packet 0's 4-byte
  LE S32 prefix); a simulator abort fails; a 1 MiB shell guard; best-effort, no
  timeout, no retry. `reset()` does NOT reset the counter, so stale packets can never
  match a new download's id.
- The xfer-id collision guard (connect-level): the mute seed and the task fetch each
  count from 1, so `requestTaskInventory` refuses while the mute fetch is not IDLE.
  The mute seed runs once per connect, before any inspect can happen, so the refusal
  is a sub-second window and the view answers "TRY AGAIN". The reverse cannot happen
  (the mute seed is only requested at connect, after teardown resets both fetches).
- The cache (`VrTaskContents`, the `VrObjectInspect` discipline): one entry per object
  (`items` map) plus `loading` / `failed` sets, `markLoading` / `markFailed` /
  `withItems`, `EMPTY`. A cached list stands while the view refreshes (the step-84
  inspector discipline: reopening shows the list at once and "REFRESHING..." until
  the new list lands). A failed re-request never drops the list the wearer already
  saw; a retry clears the failure, so it is never stuck on a stale error.
- The panel (`xr/VrTaskInventoryPanel.kt`, `TaskInventoryPanelState` /
  `TaskInventoryPanelLayout` / `renderTaskInventoryPanelPixels`): title `contentsTitle`
  — "CONTENTS (n)" + " (p/q)" past one page; LOADING... / COULD NOT LOAD /
  NO CONTENTS dim centred in the rows area (`ImPanelLayout.threadArea`) when there
  is no list to show; nine rows a page (`taskContentsPageCount` / `PageRows` /
  `PageUp` / `PageDown`, the members list's paging shape, page clamped); footer
  PREV / BACK / NEXT at the form's button rects. Rows read "NAME (TYPE)" via the
  trunk's `TaskInventoryItem.typeLabel` ("LSL Script", "Notecard", "Texture" — the
  inventory label reads "Script" where this reads "LSL Script"); a blank name reads
  the type label alone, never a blank row. Readable rows (script, asset type 10;
  notecard, 7) draw VALUE_TEXT bright, unreadable rows LABEL_TEXT dim — the offer
  panel's answered-row idiom.
- The reader bridge (`taskItemToInventoryItem`): a task item maps to an
  `InventoryItem` by id + asset id, so `openScript` / `openNotecard` ride it exactly
  like an inventory item — the id is the task item's id, so a late fetch still guards
  on the open view, and the asset id is the script's or the card's asset, so the
  ViewerAsset GET fetches the same bytes the inventory row would have. An unreadable
  row answers "NOT READABLE" on the view's status line instead of opening a reader
  that has nothing to read.
- The CONTENTS button (`xr/VrObjectInspectPanel.kt`): top-left in the inspector title
  row, `PanelRect(0.0469f, 0.0312f, 0.1875f, 0.0625f)` — the friends list's SEARCH
  geometry mirrored left. The band below is full and the title row's right side
  already holds RETURN + HIDE, while the centred title ("OBJECT", ending at x 584 px
  at 1024 wide) leaves the left side free; the button ends at x 240, no overlap.
  "CONTENTS" is 8 characters at value type — 144 px at the panel's scale, inside its
  192 px width with room. Drawn only while a record stands (the HIDE rule);
  `ObjectInspectPanelState.contentsVisible`, `ObjectInspectPanelHit.Contents`,
  `hitAt` gains a `contentsVisible` param.
- The activity wiring (`QuestVrActivity.kt`): `openTaskContents` / `closeTaskContents`
  + the `onTaskContentsArrived` / `onTaskContentsFailed` listeners (the mute-seed
  threading idiom — the cache write is one volatile swap, the status rewrite posts
  to the UI thread); the provider branch immediately before `inventoryOpen` and the
  dispatch branch immediately before the inventory dispatch, so the readers (which
  sit above both) draw over the contents and their BACK falls back to it. The
  inspector closes while the contents is open (`inspectOpen=false`, `inspectObjectId`
  kept); BACK re-shows the inspector on the same object from its entry cache, no
  re-request. A fetch already in flight for the same object is not re-asked — the
  view just shows it. Opening another object's contents while one is in flight
  abandons the first (the connect resets its fetch) and marks it failed in the cache,
  so its view retries on reopen instead of reading "LOADING..." forever. The local
  id resolves from the live world snapshot by the object's full id at open time — a
  snapshot that no longer carries the object refuses "OBJECT GONE", the buy's idiom.
  `closeInspectPanel()` closes the contents; `closeChatPanel` closes it too; the
  fresh-login reset clears the contents state + cache, so a new account never reads
  the old one's contents.
- The region connect (`session/RegionConnect.kt`): `requestTaskInventory(objectId,
  localId)` + the `onTaskInventory` / `onTaskInventoryFailed` listener params beside
  `onMuteListSeeded` (fired on the circuit's collection scope); the
  `ReplyTaskInventory` dispatch arm beside the MuteListUpdate arm, and the task fetch
  fed in the existing `SendXferPacket` / `AbortXfer` arms after the mute lines; the
  fetch reset in teardown beside `muteListFetch.reset()`.
- Drive-by fix found in this step: the inspector's RETURN button was drawn but dead.
  The dispatch call called `ObjectInspectPanelLayout.hitAt(...)` without passing
  `returnVisible`, so it defaulted to `false` and the `returnButton` check never
  fired — the `ObjectInspectPanelHit.Return` arm (step 170) was unreachable. One
  dispatch site (verified by grep). Fixed by passing
  `returnVisible = returnVisible(inspectEntry, viewerSession?.agentUuid)` — the same
  expression the provider already used. Activity-only, covered by the Android
  compile, not the harness (the harness already pins the `returnVisible()` rule
  itself).

## Verify

Harness section 243: 28 checks; 3354 checks total, 0 failures, exit 0, "M2 verify
OK". The first verify run failed on a shadowing bug in the step's own new file —
`VrTaskContents.withItems` wrote `items = items + (id to items)` where the parameter
`items` shadowed the property, so the map addition typed as `List<Any>`; fixed with
`this.items`, re-ran green. Count reconciliation: `grep -c "check("` returns 3355
because it counts the `private fun check` definition at line 1466 too; the true
test count is 3354 (`grep -c "    check("`). The delivered stdout was elided
mid-way (the step-184/185 precedent); all 28 section-243 PASS lines were seen live
in the saved output, plus the "M2 verify OK" tail.

## What is NOT here

- The running-state badge on the script reader landed as step 190
  (docs/M6-SCRIPT-RUNNING.md): the object context this step
  supplies now feeds `openScript`'s objectId + itemId, and the
  reader asks `GetScriptRunning` on open.
- The script editor: it needs `UpdateScriptTask` (Low 337, already in the seam) and
  a composer for LSL text; this step only opens scripts read-only.
- The texture preview from the contents view landed as step 193
  (docs/M6-TASK-TEXTURE-PREVIEW.md): a texture row opens its picture
  now, the same shape as the inventory's texture preview (step 180).
  A sound row plays now — the sound preview from the contents landed
  as step 194 (docs/M6-TASK-SOUND-PREVIEW.md), the same shape as the
  inventory's sound preview (step 181), through its own status sink.
  An animation row plays / stops now — landed as step 195
  (docs/M6-TASK-ANIMATION.md), the step-33 toggle through the
  bridge, since AgentAnimation carries the asset id alone.
  A calling-card row opens its resident's profile now —
  landed as step 197 (docs/M6-TASK-CALLING-CARD.md), the
  step-179 open through the bridge, since the profile
  request carries the card's asset id alone. A snapshot
  row previews now — landed as step 198
  (docs/M6-TASK-SNAPSHOT-PREVIEW.md), the step-187 open
  through the bridge, since the GetTexture fetch
  carries the asset id alone.
- Copying an item out to inventory landed as step 199
  (docs/M6-TASK-COPY.md): the COPY arm, gated on the item's
  copy permission so the original never moves; the
  destination-folder picker landed as step 200
  (docs/M6-TASK-COPY-DESTINATION.md).
- No timeout, no retry on the fetch: a simulator that never answers leaves the view
  on "LOADING..." until the wearer closes it, the mute seed's best-effort rule.
  Reopening re-asks.
- The Asset Blacklist, per-account and persisted, only if Joe wants it (step-150
  doc).
