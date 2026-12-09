# M6 step 160 — export the nearby-chat log as plain text from VR

Dec 9, 2026 (remote 5270c2fe). The step-153 doc's named later
chunk — "Exporting it is a later chunk (the flat viewer's
plain-text export, cycle 340)". The nearby-chat log now
leaves the headset as a plain-text file, in the flat
viewer's own format: the wearer taps SAVE on the chat
view and the log lands as `linkpoint_chat_<name>.txt`.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## The flat viewer's shape, verified live

The format is not re-derived: it is read from
Linkpoint-Android main, `ChatLogStore.formatPlainTextExport`
(`app/src/main/kotlin/app/linkpoint/viewer/data/ChatLogStore.kt`,
commit d7557524429593056b71b97e0b80bf2d75a56250) —

```
# Linkpoint Chat Log — <account> (<channel>)
# Entries: <n>

[<yyyy-MM-dd HH:mm:ss>] [<channel>] <You|sender|Unknown>: <message>
```

— with the timestamp `SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
Locale.US)` on the device timezone, the direction "You" for
an outgoing line else the sender's name or "Unknown", and
the file named the `PresenceAndLogsUi.kt` way:
`linkpoint_chat_<safe>.txt`, safe being the account label
with every character outside `[A-Za-z0-9._-]` replaced by
`_`, blank reading "linkpoint". The wearer's nearby chat is
the flat viewer's "Local Chat" channel (`ViewerHost.kt`:
local chat records carry channelKey "local", channelLabel
"Local Chat"). The flat viewer never logs system lines
(`ChatKind.SYSTEM -> continue` in its record builder), so
this export skips them too — and the Entries count counts
only the lines exported.

## What landed

- The arrival time on the log (`quest/xr/VrChat.kt`):
  `ChatLine` gains `atEpochMs: Long = 0L` — the flat record
  carries a timestamp per line, and a log that never
  recorded arrival times could not print one honestly.
  `VrChatLog.appendIncoming` / `appendOwn` take a `nowMs`
  (default `System.currentTimeMillis()`, the `DiskByteCache.put`
  idiom) and stamp the line at append; the activity's two
  call sites ride the default, so nothing there changes.
  0 means no time was recorded — only a line restored from
  a store written before this step, or a local notice, ever
  reads 0. The echo dedup compares sender + text + kind,
  never the time: a restored own line stamped in a prior
  session still drops its echo this login.
- The store's fifth field (`quest/xr/VrChatLogStore.kt`):
  `serializeChatLine` writes
  sender | text | kind | own | atEpochMs, and the parser
  reads five-field lines and the legacy four-field lines —
  a four-field line reads with atEpochMs 0, so a store
  written before this step loads whole and its lines export
  as "[unknown]". A five-field line whose fifth field is
  not a number is dropped, the malformed rule.
- The pure-Kotlin export (`quest/xr/VrChatExport.kt`):
  `chatExportLines` (the log minus its system lines),
  `chatExportFileName` (the flat viewer's rule, verbatim),
  `formatChatLogExport` (the flat viewer's shape with
  channelLabel "Local Chat" — the timestamp via the flat
  viewer's formatter, a line with no recorded time printing
  "[unknown]", never a stamped time it did not observe).
  The kind is not carried: the flat record has none, so a
  whisper or a shout reads as a plain line — the flat
  viewer's export losing the same distinction. The
  `timeZone` parameter defaults to the device zone (the
  flat viewer's rule) and exists so the harness can pin a
  zone.
- The SAVE button (`quest/xr/VrChatPanel.kt`):
  `ChatPanelItem.SAVE` in the title row's right-hand gap,
  between the centred title and FRIENDS (0.5469..0.6094,
  64 px at 1024 — the label "SAVE" fits at line type,
  48 px, where it would not at value type). The bottom row
  is full (INVENTORY / LEDGER / DONE / BALANCE / TELEPORT),
  so the next button lives in the title row, the ledger
  view's TAB idiom. It draws dimmed while the log holds
  nothing exportable, the flat viewer's
  `enabled = filtered.isNotEmpty()`; the thread and session
  views hide it (they have no log of their own to save),
  and their dispatch arms return on it.
- The activity (`QuestVrActivity.kt`): `exportChatLog`
  writes the file to the app's external files dir — no SAF /
  Share sheet exists in VR, so the file is written there and
  named on the status line ("SAVED linkpoint_chat_<name>.txt"),
  and the wearer pulls it over USB / SideQuest / the Quest
  file browser. The write runs on the region scope
  (Dispatchers.IO); the status lands on the UI thread
  afterwards, the balance-refresh reply's idiom. A log with
  nothing exportable writes nothing ("NOTHING TO SAVE");
  an unavailable external dir answers "EXPORT FAILED"
  instead of throwing. `chatExportAccountLabel` is the
  wearer's resolved display name when the grid has given
  one, else the avatar name from login — the flat viewer's
  active-account label, this shell's shape of it. One-shot,
  no view state: nothing to reset on close or a fresh login.

## What is NOT here

- No wire change, no trunk file changed, so no SEAM entry
  is owed. The grid sends nothing new; the export is the
  shell's own log, formatted.
- No IM / group log export: the threads and the sessions
  are separate stores with their own line shapes, and the
  flat viewer's sheet exports them beside chat with channel
  filters — their export is a later chunk on this step's
  model.
- No share sheet, no SAF picker: neither exists in VR, so
  the file is written to the app's external files dir and
  named on the status line. The wearer takes it from there.
- No kind in the export: the flat record carries none, so a
  whisper or a shout reads as a plain line.
- No timestamps on lines restored from a pre-step-160 store:
  those lines print "[unknown]" — the export never invents
  an arrival time.
- First run on a Quest.

## Verification

Harness section 214 (12 checks, harness 2904 total): the
model (the appends stamp the passed arrival time, the
default stamp is a real time, the echo dedup still holds
when the restored own line carries a timestamp); the
store (five fields serialized, the arrival time round-tripped,
a legacy four-field line reading with atEpochMs 0, a
five-field line with a bad fifth field dropped); the export
(the flat viewer's header + count + dated line in UTC, own
as You, a blank sender as Unknown, an undated line as
"[unknown]", system lines skipped and uncounted, the kind
not carried, an empty log exporting the header with zero
entries, the filename sanitized the flat viewer's way);
the panel (SAVE hitting in the title-row gap, the gaps
beside it null, SAVE drawing teal and dimming while the
log holds nothing exportable). The Android compile + NDK
compile + host probes + M2 verify ride `verify.sh`, as
usual. First run on a Quest is still owed.

## Still owed

- First run on a Quest.
- The IM / group log export, on this step's model.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — the nearby-chat log now leaves the headset as a
plain-text file in the flat viewer's own format; the next
genuinely workable M6 piece is the next run's call.
