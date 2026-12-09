# M6 step 161 — IM / group log export as plain text from VR

Dec 9, 2026 (remote 27d3a129). The step-160 doc's named later
chunk — "No IM / group log export: the threads and the
sessions are separate stores with their own line shapes,
and the flat viewer's sheet exports them beside chat with
channel filters — their export is a later chunk on this
step's model." The open IM thread's log and the open group
session's log now leave the headset as plain-text files, in
the flat viewer's own format, one file per conversation.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## The flat viewer's shape, verified live

The format is not re-derived: it is read from
Linkpoint-Android main — `ChatLogStore.formatPlainTextExport`
(`app/src/main/kotlin/app/linkpoint/viewer/data/ChatLogStore.kt`,
commit d7557524429593056b71b97e0b80bf2d75a56250, the same
commit step 160 verified against) and the record shapes in
`ViewerHost.kt` —

```
# Linkpoint Chat Log — <account> (<channel>)
# Entries: <n>

[<yyyy-MM-dd HH:mm:ss>] [<channel>] <You|sender|Unknown>: <message>
```

— with the timestamp `SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
Locale.US)` on the device timezone, the direction "You" for
an outgoing line else the sender's name or "Unknown". The
flat viewer records one channel per conversation:

- IM: channelKey `im_<sessionId or fromId>`, channelLabel
  `IM · <partner>` — the partner the peer's name as the grid
  gave it, "IM" while unnamed (incoming: fromName or "IM";
  outgoing: the known name or "IM").
- Group: channelKey `group_<gid>`, channelLabel
  `Group · <name>` — the group's name as the grid gave it,
  "Group" while unnamed.

The flat viewer's sheet exports the filtered set under one
name, `linkpoint_chat_<safeAccount>.txt`
(`PresenceAndLogsUi.kt`: the account label with every
character outside `[A-Za-z0-9._-]` replaced by `_`, blank
reading "linkpoint"), the header's channel label defaulting
to "All Channels" while each line carries its own record's
channel label. VR exports one conversation per file from
its own view, so the conversation joins the name — otherwise
the thread's export would overwrite the chat log's.

## What landed

- The arrival time on the logs (`quest/xr/VrInstantMessage.kt`,
  `quest/xr/VrGroupSession.kt`): `ImLine` and `GroupLine`
  gain `atEpochMs: Long = 0L` — the step-160 shape, on the
  same model. `ImThread.appendIncoming` / `appendOwn`,
  `GroupSession.appendIncoming` / `appendOwn` take a `nowMs`
  (default `System.currentTimeMillis()`, the `DiskByteCache.put`
  idiom) and stamp the line at append; `VrImLog` /
  `VrGroupLog` thread it through, and the activity's call
  sites ride the defaults, so nothing there changes. 0 means
  no time was recorded — only a line restored from a store
  written before this step ever reads 0. The echo dedup
  compares sender + text, never the time: a restored own line
  stamped in a prior session still drops its echo this login
  (the dedup already compared text only — no change was
  needed there, only the stamp).
- The stores' new fields
  (`quest/xr/VrImGroupLogStore.kt`): the IM line gains a
  sixth field and the group line a seventh — the arrival time
  as epoch millis. A five-field IM / six-field group line
  still reads, with atEpochMs 0 — the export prints those
  as "[unknown]". A six-field IM / seven-field group line
  whose last field is not a number is dropped, the malformed
  rule. Since M6 step 173 (docs/M6-GROUP-CHAT-PROFILE.md)
  the group line carries an eighth field — the speaker's
  agent id, bare, empty when none; a seven-field group line
  still reads, with a null sender id, and an eight-field line
  whose last field is neither empty nor a UUID is dropped.
  `restoredImLog` / `restoredGroupLog` carry the time
  into the live lines.
- The pure-Kotlin export (`quest/xr/VrChatExport.kt`):
  `imChannelLabel` ("IM · <partner>", "IM" while unnamed —
  the shell's thread peer name is never blank in practice,
  `ImThread.forPeer` reading a blank name as "Resident", so
  the fallback is a guard for a directly-built thread, never
  a label the wearer sees) and `groupChannelLabel`
  ("Group · <name>", "Group" while unnamed — the flat
  viewer's fallback verbatim, not the panel's "Group chat"
  view label, so an unnamed session exports under
  "Group · Group"); `imExportFileName`
  (`linkpoint_im_<safePeer>.txt`) and `groupExportFileName`
  (`linkpoint_group_<safeDisplay>.txt`, the display name so
  an unnamed session's file reads
  `linkpoint_group_Group_chat.txt`, never the bare
  "linkpoint"); `formatImLogExport` and
  `formatGroupLogExport` (the flat viewer's shape with the
  conversation's own label in the header and on every line —
  the timestamp via the flat viewer's formatter, a line with
  no recorded time printing "[unknown]", never a stamped
  time it did not observe). The kind is not carried: the
  flat record has none. An IM / group log carries no system
  lines, so nothing is skipped and the Entries count is the
  thread's / session's whole line count.
- The SAVE button on the thread / session views
  (`quest/xr/VrChatPanel.kt`, `quest/xr/VrImPanel.kt`,
  `quest/xr/VrGroupPanel.kt`): `renderChatPanelPixels`
  gains `saveInBottomGap` — the thread view and the session
  view pass true, so SAVE draws at the bottom-row BALANCE
  gap (0.6172..0.7188 × 0.7656..0.8516, 104 px at 1024 — the
  label "SAVE" fits at line type, 48 px) instead of the
  title row. The title-row gap is unusable there: the
  centred title is the peer's / group's name, and a name of
  five characters already draws over the title-row SAVE rect
  (`drawTextCentred` clips nothing — a 5-char name spans
  454..570 px at 1024, and SAVE starts at 560). The BALANCE
  gap is clear of every title and free in both views (they
  hide BALANCE); it abuts BACK on the left and TELEPORT on
  the right in the thread view, the INVENTORY / LEDGER
  idiom, and TELEPORT wins a click exactly on the shared
  edge (it is earlier in the enum). The SAVE block moved out
  of the `showImButton` if — the chat view is unchanged
  (SAVE in the title row, `saveInBottomGap` false) — and
  `ImPanelState` / `GroupPanelState` gain `saveDimmed`,
  passed through to the shared `ChatPanelState`, so SAVE
  draws dimmed while the open thread / session holds no
  lines.
- The activity (`QuestVrActivity.kt`): `exportImLog` /
  `exportGroupLog` beside `exportChatLog` — the open thread's
  / session's lines through `formatImLogExport` /
  `formatGroupLogExport`, written to the app's external files
  dir on the region scope (Dispatchers.IO), the status
  landing on the UI thread afterwards ("SAVED
  linkpoint_im_<name>.txt" / "SAVED
  linkpoint_group_<name>.txt" on the thread's / session's
  status line). A thread / session with no lines writes
  nothing ("NOTHING TO SAVE"); an unavailable external dir
  answers "EXPORT FAILED" instead of throwing; a thread /
  session that vanished under the view (the log cleared
  under it) exports nothing. The click dispatch reinterprets
  the BALANCE hit as SAVE in the thread / session branches
  (the LEAVE idiom, M6 step 54 — the BALANCE rect is SAVE
  there, and the title-row SAVE rect draws nothing, so a tap
  on it is a tap on empty title row); the pixels provider
  passes `saveDimmed = <lines>.isEmpty()` for the open
  thread / session.

## What is NOT here

- No wire change, no trunk file changed, so no SEAM entry
  is owed. The grid sends nothing new; the export is the
  shell's own log, formatted.
- No share sheet, no SAF picker: neither exists in VR, so
  the file is written to the app's external files dir and
  named on the status line. The wearer takes it from there.
- No kind in the export: the flat record carries none.
- No timestamps on lines restored from a pre-step-161 store:
  those lines print "[unknown]" — the export never invents
  an arrival time.
- No export from the thread / session LISTS: the lists show
  previews, not logs — the wearer opens the conversation
  first, then saves it. One file per conversation, never a
  merged sheet.
- First run on a Quest.

## Verification

Harness section 215 (18 checks, harness 2922 total): the
model (the IM / group appends stamp the passed arrival
time, the default stamp is a real time, the echo dedup
still holds when the restored own line carries a
timestamp); the stores (six fields serialized, the arrival
time round-tripped, a legacy five-field IM line reading
with atEpochMs 0, a six-field line with a bad sixth field
dropped; eight fields since step 173, a legacy seven-field
group line, a bad eighth field dropped); the export (the flat
viewer's header + count + dated line with the "IM · Pyn"
and "Group · Titans" labels, an unnamed session reading
"Group · Group", own as You, a blank sender as Unknown,
an undated line as "[unknown]", an empty session exporting
the header with zero entries, the filenames sanitized the
flat viewer's way); the panel (SAVE teal at the bottom-row
gap in the thread and session views, dimmed while the
conversation is empty, the title-row SAVE rect drawing
nothing there; the BALANCE gap's centre hitting BALANCE).
The Android compile + NDK compile + host probes + M2 verify
ride `verify.sh`, as usual. First run on a Quest is still owed.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — the IM thread and group session logs now leave
the headset as plain-text files in the flat viewer's own
format, beside the nearby-chat log; the next genuinely
workable M6 piece is the next run's call.
