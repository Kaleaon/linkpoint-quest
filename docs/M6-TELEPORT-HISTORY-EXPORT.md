# M6 step 175 — export the teleport history as plain text from VR

Dec 9, 2026 (remote e99046a4807657f7e02ece72347f833debb48629). The last persisted
per-account log with no way out of the headset: the
nearby-chat log exports (step 160), the IM / group logs
export (step 161), the offer logs export (step 174) — and
the teleport history, persisted per account since step
163, still lived on-device only. This step exports it on
the same model: one file, the whole log, in arrival
order. There is no flat-viewer export format for a
teleport history to verify against (the flat viewer's
world-map history never exported), so the shape is the
shell's own, modelled on the step-160/161 chat export:
the same header convention, the same timestamp rule, the
same file-name sanitize rule, the same
external-files-dir write. Still UNVERIFIED-ON-DEVICE:
first run on a Quest.

## What landed

- Arrival times on the history
  (`quest/xr/VrTeleportHistory.kt`):
  `TeleportHistoryEntry.atEpochMs` (default 0 — undated,
  the pre-step-175 shape), stamped by
  `TeleportHistory.withArrival` with a `nowMs` parameter
  (default `System.currentTimeMillis()`). A re-arrival
  re-stamps the time — the newest arrival is the one the
  export dates — and the two activity call sites, at the
  arrivals, need no argument.
- The store (`quest/xr/VrTeleportHistoryStore.kt`): the
  serializer gains the timestamp as a fifth field, and
  the parser accepts four- and five-field lines, so a
  step-163 store still loads: a legacy line reads with
  `atEpochMs` 0, and a fifth field that is not a long
  drops the line, like any malformed field. The restore
  passes each row's stored time through `withArrival`,
  so a restored entry keeps the time it was recorded
  with, never the restore's.
- The export (`quest/xr/VrTeleportHistoryExport.kt`,
  new), one file, the whole log in arrival order:
  - File name `linkpoint_teleport_history_<safe>.txt`,
    the account label sanitized the chat export's way
    (a blank label reads `linkpoint`).
  - Header `# Linkpoint Teleport History — <account>`
    + `# Entries: <n>`, then one line per arrival:
    `[ts] <region> - <x>, <y>, <z>` — the entry's own
    label with its arrival time in front. No
    parenthetical label in the header: the log has one
    name and it is the header's, and a history has no
    channel to name.
  - The export is in arrival order (oldest first): the
    model stores newest first, so the formatter reverses
    — the file reads as a journey, the way a log reads,
    not the way the picker lists.
  - Timestamps `yyyy-MM-dd HH:mm:ss` in the device
    timezone, the chat export's rule; an undated line
    prints `[unknown]`, reusing
    `CHAT_EXPORT_TIMESTAMP_UNKNOWN`. The date format is
    a parameter, so the harness pins it.
- The SAVE button (`quest/xr/VrTeleportHistoryPanel.kt`):
  `TeleportHistoryPanelLayout.saveButton` sits in the
  footer gap right of BACK (0.6172, the chat view's
  BALANCE rect) — the gap-button idiom (LEDGER /
  BALANCE): 0.1016 wide, the label at line type, teal
  while the history holds an arrival, dimmed while
  empty. The title row was rejected: the centred title
  draws over any title-row rect (the step-161 lesson —
  a five-character name already covers it, and
  "TELEPORT HISTORY (2/3)" is longer still), and the
  gap left of BACK is PREV's neighbour, not a button of
  its own. The picker's own hit test gains the `Save`
  arm, so no rect-first workaround is needed (the
  step-174 lists share a hit test and could not take
  one). The render draws SAVE through the footer's
  shared `drawFooterButton`, dimmed on the same
  `BUTTON_FILL_BUSY` rule.
- The activity wiring (`QuestVrActivity.kt`):
  `exportTeleportHistory()` beside
  `exportGroupInviteLog()`, mirroring `exportChatLog`:
  an empty history reads "NOTHING TO SAVE", a null
  external-files dir reads "EXPORT FAILED", the write
  goes through the regionScope, and success reads
  "SAVED \<file\>" — on `historyStatus` /
  `historyStatusError`, the picker's own status line,
  which the export gives the view for the first time
  (the step-60 "no status of its own" line is gone: the
  export is the one asynchronous thing the view does).
  The status clears when the picker opens and on a
  fresh login, so a "SAVED ..." from the last visit
  never greets the wearer on the next one. The dispatch
  gains the `TeleportHistoryHit.Save` arm; the pixels
  provider passes the status into the panel state, so
  the pixel cache re-renders on a status change.

## What is NOT here

- No flat-viewer export format exists for a teleport
  history, so this is the shell's own format, modelled
  on the chat export — not verified against any viewer,
  and the doc says so honestly rather than claiming a
  standard.
- No wire change, no trunk file changed, so no SEAM
  entry is owed. The grid sends nothing new; the export
  reads the shell's own log.
- No per-arrival or partial export: one file, the whole
  log — the export rides the picker because the picker
  IS the log's view.
- No save on export: exporting the history does not
  rewrite its store — the store already carries the
  arrival times from the append.
- First run on a Quest.

## Verification

Harness section 229 (11 checks, 3142 total): the
arrival stamps (an arrival stamps the pinned time; a
re-arrival re-stamps and moves to the top), the store
(the fifth field round-trips; a four-field legacy line
reads with `atEpochMs` 0; a bad fifth field drops the
line; a restore keeps the recorded time), the export
text (the header, the count and the dated lines in
arrival order; an undated arrival as `[unknown]`; the
empty-history header; the file name sanitizing the
account label, a blank label reading `linkpoint`), the
SAVE rect (its centre inside the button, outside BACK,
NEXT and the rows, the hit test claiming it as Save, a
NaN UV no hit, the pixel rect 632 / 391 / 104 / 43),
and the render (SAVE teal live and dimmed empty). The
Android compile + NDK compile + host probes + M2 verify
ride `verify.sh`, as usual. Verify took four runs: run 1
failed at compile — the new `VrTeleportHistoryExport.kt`
was not in `verify.sh`'s PURE list; run 2 failed on five
pre-existing checks that compared entries to undated
`TeleportHistoryEntry` values (the new `atEpochMs` stamp)
— the checks were pinned to the recorded time and the
store check renamed to five fields, no source change; run
3 failed on the known pre-existing texture-fetcher timing
flake, unrelated to this step; run 4, unchanged, exit 0,
"M2 verify OK", first complete pass.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — a returning account's teleport history now
leaves the headset as plain text, like the conversation
and offer logs; the next genuinely workable M6 piece is
the next run's call.
