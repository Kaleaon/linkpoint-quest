# M6 step 194 — play a sound from the object's contents view

Dec 10, 2026 (remote 49e0eb8f50961a23196e8e756b9d8fd3dd1aa844). The step-193 doc's named later
chunk: a sound row in an object's contents answered "NOT
READABLE", while the same sound in the inventory played
since step 181 — and the stock viewer plays a sound
wherever it sits, so a wearer holding an object full of
sounds had no way to hear what any of them is without
taking the object apart. A sound is a noise in the
contents too; a viewer that cannot play it makes the row
a blind label. This step plays it from the tap.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The model (`quest/xr/VrTaskInventory.kt`):
  `isTaskSoundItem(item)` (asset type 1, keyed on the
  asset type alone, never the folder: the step-181 rule,
  the same shape as `isSoundItem` for inventory items,
  so a misfiled sound inside an object plays exactly
  like one in the inventory — the preview needs only the
  asset id, which `taskItemToInventoryItem` carries
  across) + `taskContentsRowOpens` (a reader kind, a
  texture or a sound — the one rule the renderer and the
  dispatch share, so a row that opens something draws
  bright and a row that answers "NOT READABLE" draws
  dim). `isTaskItemReadable` is unchanged: a sound is
  not readable — the preview is not a reader.
- The view (`quest/xr/VrTaskInventoryPanel.kt`): no
  change — the row brightness already rides
  `taskContentsRowOpens`, so a sound row draws bright
  beside the scripts, notecards and textures now, and a
  sound row is no longer the dim example.
- The status sink (`QuestVrActivity.kt`): the sound
  preview's fetch tick and its status line both rode the
  inventory view (`inventoryStatus`), which the contents
  view never shows — that is why the contents half
  needed its own sink, and not just a dispatch arm. The
  preview's writes now ride `soundPreviewStatus` /
  `soundPreviewStatusError`, a computed pair that reads
  `soundPreviewFromContents`: true while the preview
  standing now was started from the contents view (the
  contents view's `taskContentsStatus`), false while it
  was started from the inventory view (the inventory
  view's `inventoryStatus`). `playSound` takes
  `fromContents: Boolean = false` and sets the flag
  before any status write; the tick, `stopSoundPreview`
  and the sound-off clear in `applyAudioSettings` all
  ride the same pair, so a preview started from the
  contents never writes on the inventory view's line,
  and a preview started from the inventory never writes
  on the contents view's. The views themselves keep
  reading their own lines — the pair only routes the
  preview's writes. The flag is set only in `playSound`:
  after a stop it names the last preview, which is safe,
  because the tick's finished-line clear after a stop is
  a no-op either way — `stopSoundPreview` already
  cleared the sink's line.
- The activity wiring (`QuestVrActivity.kt`): the
  contents dispatch's Row branch gains the sound arm
  after the texture arm and before the "NOT READABLE"
  refusal — a sound row calls
  `playSound(taskItemToInventoryItem(item),
  fromContents = true)`, the step-181 open with its own
  refusals at once ("NO ASSET ID", "NOT CONNECTED",
  "NO VIEWERASSET CAPABILITY", "SOUND OFF"). The
  preview has no panel, so there is no view to draw over
  the contents and no BACK to fall back from: BACK to
  the inspector leaves the sound playing — the
  inventory's folder-navigation rule, where a folder
  change while a sound plays keeps it playing too — and
  the contents view reopens with a clean status
  (`openTaskContents` clears it, the `openInventoryFolder`
  rule), so a reopened contents while a sound plays
  reads blank until the sound ends, exactly like a
  folder change on the inventory side. The preview stops
  with the chat panel and on a fresh login, the step-181
  rule, through the same `stopSoundPreview` — the
  contents view lives inside the chat panel, so a
  contents-started preview stops with it too.

## What the wearer sees

- A tap on a sound row in an object's contents plays it
  once, flat, at the wearer's volume — with the contents
  view's status line reading "PLAYING <name>" while it
  plays and clearing when it ends.
- While the sound fetches, the status reads
  "LOADING..."; a failed fetch reads "COULD NOT LOAD",
  and the status line names the miss ("NO ASSET ID",
  "NOT CONNECTED", "NO VIEWERASSET CAPABILITY",
  "SOUND OFF"). A failed fetch retries on re-tap — a
  tap on the row re-asks, the profile's retry rule —
  so no RETRY button rides this view.
- A tap on the sound already playing stops it, so a
  long sound has a way to end before its bytes run
  out; a tap on a different sound stops the old one
  and starts the new one — one sound at a time,
  never two over each other.
- A sound row draws bright in the contents list now,
  beside the scripts, notecards and textures; an
  object, landmark or setting row still draws dim and
  still answers "NOT READABLE".

## Honesty rules (all harness-checked)

- Only asset-type-1 items are sounds: a script, a
  notecard, a texture, a snapshot, an object, a
  landmark or a setting never plays — a tap on one
  reaches its own opening or the "NOT READABLE"
  refusal, never the preview.
- The folder is not part of the rule: a sound inside
  any object plays. The Sounds folder is where the grid
  files them — the contents view is the way to a
  misfiled one, and to one the wearer never owned in
  inventory at all.
- The preview is not a reader: `isTaskItemReadable`
  stays false for a sound, so no reader state (page,
  text, run badge) ever attaches to a played sound.
- The sound is the fetched asset, never a placeholder:
  the status reads LOADING... until the bytes land,
  and a fetch that fails reads COULD NOT LOAD — a
  sound that never arrives never plays another
  sound's bytes.
- The status line is the starting view's: a preview
  started from the contents writes "PLAYING <name>" on
  the contents view, never on the inventory view — the
  sink pair pins this, so the line is never stranded on
  a view the wearer is not looking at.
- A tap on the sound already playing stops it, and a
  tap on a different sound re-targets — the step-181
  state machine pins both, so the preview is one sound
  at a time by construction, not by the wearer's
  discipline.
- The preview rides channel 0, below the scene's
  channels (which start at 1), so a world sound wired
  later never steals the preview's channel.

## What is NOT here

- No sound preview from the inventory view's arms: a tap
  on a sound while DELETE, MOVE, COPY, GIVE, RENAME or
  NEW FOLDER is armed does the arm's action, never a
  preview — the contents view carries no arms, so no
  arm ever wins over a contents tap.
- No SoundWAV preview from the contents either: a WAV
  row (asset type 16) still answers "NOT READABLE" —
  the fetcher is Ogg-only by the flat viewer's own
  design, so a WAV fails the Ogg check. The WAV path
  is a flat-viewer gap, not a Quest one.
- No loop, no 3D placement, no stop button: the
  preview is one flat play per tap, and the tap itself
  is the stop. A looping world sound rides the scene,
  not this preview.
- No script editing from the reader: the editor chunk's
  named pieces (badge, toggle, reset) are done; the
  editor itself needs `UpdateScriptTask` (Low 337,
  already in the seam) and a composer for LSL text.
- No wire change, no trunk file changed: the fetch is
  the trunk `SoundFetcher` the region connect already
  carries, the backend is the flat viewer's own, and no
  new panel geometry is owed — the preview has no panel,
  only the contents view's status line.

## Verification

Harness section 248: 3 checks; 3386 checks total, 0 failures,
exit 0, "M2 verify OK". The dispatch (only a sound plays the
preview from the contents — an eight-kinds table plus a
blank-named sound); the sound not being readable (the
preview is not a reader); and the bridge (the sound's asset
id carried to the preview, and the tap starts it). The
updated section-247 checks (a contents row opens exactly
for a reader kind, a texture or a sound; the contents panel
draws a texture row and a sound row bright now) passed too.
The verify run passed on its third attempt — the first
failed at exactly one check, section 243 (readable rows
bright, unreadable rows dim), which used a sound item as
its dim example; fixed by making the dim example an object
item ("Crate", asset type 6), no behaviour change. The
second failed at exactly one check, the step-31 sit check
("stand up rides exactly one AgentUpdate as a one-pulse
flag") — a wall-clock timing check that passed in the first
and third runs, and this step touches nothing in the
sit/AgentUpdate/idle-loop path, so it reads as the known
load flake (the step-184 teleport / step-186 connect
precedents), not a defect; no sit code was changed. The
Android compile + NDK compile + host probes + M2 verify ride
`verify.sh`, as usual — the Dec 10, 2026 run: exit 0, "M2
verify OK". The saved verify log is a partial capture: the
tool-result capture truncated the harness head, so the log
holds from mid-harness through the verdict; the exit code,
the verdict line and all three section-248 PASS lines are in
it.
