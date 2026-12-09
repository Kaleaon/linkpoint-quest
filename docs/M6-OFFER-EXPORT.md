# M6 step 174 — export the offer / friendship-offer / group-invite logs as plain text from VR

Dec 9, 2026 (remote 9525af7db7144484ae46f503c5d3b68aa9fc7c59). The step-162 persist doc's
named later chunk ("No offer / friend / invite export …
waits on its own format decision"): the three decision logs
lived on-device only, and unlike chat there is no
flat-viewer export format for them to verify against — so
this step makes the shell's own format decision, modelled
on the step-160/161 chat export: the same header
convention, the same timestamp rule, the same file-name
sanitize rule, the same external-files-dir write — one
file per log, the whole log, arrival order. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- Arrival times on the three logs
  (`quest/xr/VrInventoryOffer.kt` /
  `VrFriendshipOffer.kt` / `VrGroupInvite.kt`):
  `InventoryOfferEntry.atEpochMs` /
  `FriendshipOfferEntry.atEpochMs` /
  `GroupInviteEntry.atEpochMs` (default 0 — undated,
  the pre-step-174 shape), stamped by
  `VrOfferLog.appendIncoming` /
  `VrFriendLog.appendIncoming` /
  `VrGroupInviteLog.appendIncoming` with a `nowMs`
  parameter (default `System.currentTimeMillis()`).
  A re-offer re-stamps the arrival; answering an entry
  keeps its time — the answer is a state change, not a
  new arrival.
- The store (`quest/xr/VrOfferLogStore.kt`): the
  serializers gain the timestamp as the last field —
  offer nine fields to ten, friend five to six, invite
  nine to ten — and the parsers accept the old and the
  new counts, so a step-162 store still loads: a legacy
  line reads with `atEpochMs` 0, and a timestamp field
  that is not a long drops the line, like any malformed
  field.
- The export (`quest/xr/VrOfferExport.kt`, new), one
  file per log, the whole log in arrival order:
  - Labels "Inventory Offers" / "Friendship Offers" /
    "Group Invitations"; file names
    `linkpoint_offers_<safe>.txt` /
    `linkpoint_friend_offers_<safe>.txt` /
    `linkpoint_group_invites_<safe>.txt`, the account
    label sanitized the chat export's way (a blank
    label reads `linkpoint`).
  - Header `# Linkpoint Offer Log — <account> (<label>)`
    + `# Entries: <n>`, then one line per entry.
  - Offer: `[ts] <from>: <item> (<type>) — <ANSWER>`,
    with ` — TASK` for a task offer; a blank item name
    prints the type label once, never "Texture
    (Texture)".
  - Friend: `[ts] <from>: <text or "friendship offer"> —
    <ANSWER>`.
  - Invite: `[ts] <from>: <group> — <fee> — <ANSWER>`,
    the message in parens after the group when present;
    an unnamed group prints `Group <first 8 hex>`, the
    mute-list fallback idiom, never an invented name.
  - Timestamps `yyyy-MM-dd HH:mm:ss` in the device
    timezone, the chat export's rule; an undated line
    prints `[unknown]`, reusing
    `CHAT_EXPORT_TIMESTAMP_UNKNOWN`. The date format is
    a parameter, so the harness pins it.
- The SAVE button (`quest/xr/VrImPanel.kt`):
  `ImPanelLayout.saveButton` is the form's button rect
  bottom-left of BACK — the same rect as
  `friendsButton` / `invitesButton`, each view using
  the bottom-left of BACK for its own purpose, no view
  drawing two of them. The hit test does NOT cover it
  (the step-39/51 idiom — the shared `hitAt` would
  need a new arm); the activity checks this rect first,
  before `hitAt`, on the offer, friend and invite lists
  only. The three list renders draw SAVE teal while
  entries exist and dimmed (`BUTTON_FILL_BUSY`) while
  empty, the chat view's SAVE fill rule. The title-row
  SAVE was rejected for these lists: centred titles
  draw over that rect (the step-161 lesson).
- The activity wiring (`QuestVrActivity.kt`):
  `exportOfferLog()` / `exportFriendLog()` /
  `exportGroupInviteLog()` beside `exportGroupLog()`,
  mirroring `exportChatLog`: an empty log reads
  "NOTHING TO SAVE", a null external-files dir reads
  "EXPORT FAILED", the write goes through the
  regionScope, and success reads "SAVED \<file\>". The
  SAVE-rect checks sit in the offer / friend / invite
  list dispatch branches, after the detail `if` and
  before the `when (hitAt...)`, using `offerStatus` /
  `friendStatus` / `groupInviteStatus` and
  `groupProfiles.names` for the invites.

## What is NOT here

- No flat-viewer export format exists for offers, so
  this is the shell's own format, modelled on the chat
  export — not verified against any viewer, and the doc
  says so honestly rather than claiming a standard.
- No wire change, no trunk file changed, so no SEAM
  entry is owed. The grid sends nothing new; the export
  reads the shell's own logs.
- No per-entry or partial export: one file per log, the
  whole log — the export rides the list because the
  list IS the log's view, an entry having no lines
  beneath it, so there is no detail view to export from.
- No save on export: exporting a log does not rewrite
  its store — the store already carries the arrival
  times from the append.
- First run on a Quest.

## Verification

Harness section 228 (18 checks, 3131 total): the
arrival stamps (append stamps the pinned time on all
three logs; a re-offer re-stamps; answering keeps the
time), the stores (legacy nine / five / nine-field
lines read with `atEpochMs` 0; a bad timestamp field
drops the line), the export text (the offer line with
its TASK marker; a blank item name once and an undated
line as `[unknown]`; the whole log in arrival order;
the friend line with its blank-message fallback and
ACCEPTED; the invite line with its fee and its message
in parens; an unnamed group as `Group <first 8 hex>`;
the empty-log headers; the file names sanitizing the
account label, a blank label reading `linkpoint`), the
SAVE rect (its centre inside the button, outside BACK
and the rows, the shared hit test not claiming it, a
NaN UV no hit, the pixel rect 48 / 391 / 240 / 43 —
0.7656 × 512 is 391.99, so the truncated pixel y is
391, not 392), and the renders (SAVE teal live and
dimmed empty on all three lists). The Android compile
+ NDK compile + host probes + M2 verify ride
`verify.sh`, as usual. Verify took two runs: run 1 failed
on one new check — the SAVE pixel rect pinned sy 392, but
0.7656 × 512 is 391.99 and `formRectPx` truncates, so the
real pixel y is 391; run 2, with the expectation corrected
and no other change, exit 0, "M2 verify OK", first complete
pass.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — a returning account's offer, friend and invite
logs now leave the headset as plain text, like the
conversation logs; the next genuinely workable M6 piece is
the next run's call.
