# M6 step 190 — the running-state badge on the script reader

Dec 10, 2026 (remote 11d82fcca8d48816380bf04d0518875d3cef4711). The step-177 doc's named gap, and the
step-189 doc's named next piece: the reader showed a script's source
only, never whether the script runs — and the step-189 contents view
supplied the object context the badge needs, but not the badge itself.
This step asks the grid and draws the answer: a script opened from an
object's contents carries a "RUNNING" / "STOPPED" badge (with
" (MONO)" for a mono-compiled script) on the reader, bright while it
runs, dim while it is stopped. A script from our inventory asks
nothing and draws no badge: unknown is never shown as stopped.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The wire was already vendored, no SEAM entry owed:
  `Messages.getScriptRunning` (Low 243, reliable, agentData +
  object id + item id) and the `Incoming.ScriptRunningReply`
  decode (Low 245: object id, item id, running, mono) plus the
  trunk's `ScriptRunStatus` model all ride the seam the shell
  already carries. Correction to the step-177 doc's wording:
  it said the reply "already feeds the flat viewer's
  script-running states" — verified this step by grep, neither
  Linkpoint-Android (android-seed) nor linkpoint-base
  (base-seed) carries any `ScriptRunning` reference at all, so
  no flat-viewer surface uses the wire; the builder + decode
  ride the vendored trunk (present since the M2 session-feed
  vendor, Dec 3–4, 2026) and the request, the listener and the
  badge are new shell work on it. No trunk file changed.
- The model (`quest/xr/VrScript.kt`): `scriptRunBadge(status)`
  — null with no answer, "RUNNING" / "STOPPED", with
  " (MONO)" appended for a mono-compiled script. The mono bit
  rides because the reply carries it and a scripter deciding
  whether to reset a script wants to know which runtime it
  runs under.
- The panel (`quest/xr/VrScriptPanel.kt`): `ScriptPanelState`
  gains `runStatus: ScriptRunStatus? = null`, and the
  renderer draws the badge as one centred line in the empty
  band between the text rows and the footer — the sit view's
  hint band (y 0.66 of the height, clear of the last row above
  it and the footer below it) — bright (`VALUE_TEXT`) while
  the script runs, dim (`LABEL_TEXT`) while it is stopped.
  The badge draws whatever the fetch state is: the running
  answer is independent of the source, so a script that failed
  to load still says whether it runs. The badge is never a hit
  — the hit test claims only the footer — and it is read-only:
  there is no toggle here, only the answer. `SetScriptRunning`
  (Low 244) stays unused; starting / stopping a script from VR
  is the editor chunk's, not this step's.
- The region connect (`quest/session/RegionConnect.kt`):
  `requestScriptRunning(objectId, itemId)` — a reliable
  `GetScriptRunning` on the circuit, false (and sending
  nothing) when not CONNECTED or with no circuit — plus the
  `onScriptRunning` listener param and the
  `Incoming.ScriptRunningReply` dispatch arm beside the
  `ReplyTaskInventory` arm. A failed send reads as no badge,
  never as a stopped script.
- The activity wiring (`QuestVrActivity.kt`): `openScript(item,
  objectId: UUID? = null)` — the new `scriptObjectId` +
  `scriptRunStatus` volatiles beside `scriptItem`, set on
  open (the badge clears on every open, so a reopened script
  never wears the last one's) and cleared at the five close
  sites (the reader's BACK, the texture preview's open, the
  snapshot preview's open, `closeChatPanel`, the fresh-login
  reset). The open asks `GetScriptRunning` exactly when an
  object id stands, after the region-connect check and before
  the source fetch launches — an inventory script asks
  nothing. The task-contents dispatch passes its
  `taskContentsObjectId`; the inventory `wearItem` call site
  keeps the default null. The `onScriptRunning` listener
  applies the reply only when it names the open script in the
  open object (`scriptItem?.id == reply.itemId &&
  scriptObjectId == reply.objectId`) — a late reply for a
  closed reader, or for another script, changes nothing — and
  the pixels provider passes `runStatus = scriptRunStatus`
  into the state, so the data-class cache key changes the
  frame the reply lands and the badge draws at once. No
  UI-thread post is owed: the badge is read by the frame
  loop, not the flat status line.

## What is NOT here

- No start / stop: the badge reads the running state only.
  `SetScriptRunning` (Low 244) is the editor chunk's wire.
- No badge for an inventory script: no object runs it, so
  there is nothing to ask — the reader draws no badge at
  all, never a guessed one.
- No retry on a missing reply: a simulator that never
  answers leaves the reader badge-less until the wearer
  reopens the script, the mute seed's best-effort rule.
  Reopening re-asks.
- No wire change, no trunk file changed: the request, the
  reply and the model were already vendored.
- First run on a Quest.

## Verification

Harness section 244: 9 checks; 3363 checks total, 0 failures,
exit 0, "M2 verify OK". The wire numbers (243 / 244 / 245);
the builder (reliable, agent + session + object + item in
order); the decode (object + item + running + mono) and the
truncated-body Unhandled; the badge text (null, RUNNING,
RUNNING (MONO), STOPPED, STOPPED (MONO)); and the render
(bright while running, dim while stopped, absent with no
answer, and drawing on a failed fetch too — the running
answer is independent of the source). The Android compile +
NDK compile + host probes + M2 verify ride `verify.sh`, as
usual — the Dec 10, 2026 run: exit 0, "M2 verify OK".

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — a script's source now says whether it runs, for
the scripts inside objects; the next genuinely workable M6
piece is the next run's call.
