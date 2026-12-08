# M6, step 47 — teleport lures: offer + answer (Dec 6, 2026)

Landed Dec 6, 2026 (remote
9152a923bca2f08c06f743be70161d4b18c0ddf9). Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

The flat viewer has teleport lures: a resident invites you to
teleport to where they are ("Join me"), and you answer yes or
no — and you can invite them the same way. VR had the teleport
itself (steps 19–21: region, home, landmarks) and the radar
(steps 27–28), but no way to send or answer an invitation.
This step closes the gap: the lure log, the lure view with
ACCEPT / DECLINE, and the offer from the profile view.

## What landed

- The pure-Kotlin `VrLureLog` model
  (`app/linkpoint/quest/xr/VrTeleportLure.kt`): one
  `TeleportLureEntry` per lure — the wire session id, the
  sender's agent id + name, the message text, the answer
  state — built by `appendIncoming` from the decoded
  `Incoming.InstantMessage` with dialog
  `ImDialog.LURE_USER` (22), nothing invented: a blank
  sender reads "Resident" (the chat log's fallback), a
  re-lure carrying a real name upgrades a "Resident" entry
  and a blank name never overwrites a real one, a blank
  message still stands (the display falls back to the
  sender alone). The log caps at `LURE_MAX_ENTRIES` (20),
  oldest dropped; `listedLures` puts the latest first, then
  newest-created first; `markAnswered` moves PENDING →
  ACCEPTED / DECLINED once, and a second answer is a no-op.
  A re-lure of an unanswered session replaces the entry; a
  re-lure of an answered session is ignored — the answer
  stands, and answering twice can never teleport twice.
  `LureSend.toOutgoing` builds the answer: an accept is a
  reliable TeleportLureRequest (Low 71, flags 0) on the
  lure's session id; a decline builds NOTHING — the flat
  viewer's rule (its `declineOffer` sends no message for a
  lure), so a decline is a local drop. `LURE_OFFER_MESSAGE`
  ("Join me") is the flat viewer's default offer message.
  `toPendingOffer` maps an entry to the trunk's
  `PendingOffer.Lure` — the same offer the flat viewer
  carries.
- The region connect's `onTeleportLure` listener + `offerTeleport`
  + `answerTeleportLure` (`RegionConnect`): the connect
  delivers every dialog-22 ImprovedInstantMessage to the
  listener (the 1:1 log ignores dialog 22, the lure log
  ignores everything else — each listener is the filter for
  its own model). Dialogs 23/24 (`ACCEPT_LURE` / `DENY_LURE`
  — what the grid sends the *offerer* when a lure they sent
  is answered) go nowhere: the flat viewer ignores them, and
  this shell follows it. `offerTeleport` sends a reliable
  StartLure (Low 70) carrying the message — the trunk's
  `Messages.startLure` — and returns false, sending nothing,
  when not CONNECTED, with no circuit, or when the target is
  ourselves. `answerTeleportLure` sends the `LureSend`
  outgoing on an accept (and reports a decline sent without
  touching the circuit), and returns false, sending nothing,
  when not CONNECTED or with no circuit. Both builders were
  already in the vendored trunk, byte-identical to
  linkpoint-base's (`startLure`: agentData + u8(0) +
  str1(message ≤ 254) + u8(1) + target; `teleportLureRequest`:
  agentData + lure + u32 flags) — the shell carries no lure
  wire of its own, so no SEAM entry is owed.
- The lure view (`VrTeleportLurePanel.kt`): the lure list
  (one row per lure — the sender plus the message, with the
  answer state while answered — unanswered rows bright,
  answered rows dim; "NO LURES YET" when empty) + one
  lure's detail (FROM, the MESSAGE wrapped to four lines,
  STATUS) with ACCEPT and DECLINE on the offer detail's
  answer row and BACK under them. The list reuses the IM
  thread list's layout, the detail reuses the offer
  detail's rects — one list shape, one two-answer shape, so
  the views can never drift. The answer buttons draw teal
  while the lure is unanswered and dimmed once it is
  answered, so an answered lure never reads as answerable.
- The teleport view's LURES button (`VrTeleportPanel.kt`):
  the left half of the free band between the action row and
  the cross-region hint (the right half is REQUESTS since M6
  step 123, docs/M6-TELEPORT-REQUEST.md; the band is empty
  — the hint sits at y 320, the button ends at y 312), badged with the
  unanswered count while any lure waits ("LURES (2)",
  capped at 99+ like the chat view's badges). The lure view
  is a sub-view of the teleport view the way the landmark
  picker and the sit view are: the teleport view is the
  movement hub, and a lure is a movement invitation.
- The profile view's OFFER TELEPORT button
  (`VrProfilePanel.kt`): full width on the composer row —
  the peer's id is known even while the profile is loading,
  so the button is live whenever the view is up. It invites
  the peer to teleport to where we are, with the flat
  "Join me" message.
- The activity (`QuestVrActivity.kt`): the volatile `lureLog`
  (the region scope's swap) + the lure view's state
  (`lureOpen` / `lureSessionId` / `lureStatus` + pixel
  cache) + the `onTeleportLure` listener (append + status
  refresh) + `offerTeleportFromProfile` ("OFFER SENT" /
  "NOT CONNECTED" / "CANNOT OFFER YOURSELF" on the
  profile's status line) + `answerLure` (marks only after
  the send succeeds; an accept also writes "ACCEPTED —
  TELEPORTING..." to the teleport status, so the teleport
  view names the in-flight move at once — the TeleportStart
  / Progress / Failed / Local listeners, plus the event
  queue's TeleportFinish, take the status over from there)
  + `lureLine` on the flat status line (" — Teleport lure:
  Pyn (2 unanswered)") + the lure view closing with the
  chat panel and the log clearing on a fresh login (the same
  fresh-conversation rule as the offer and friend logs).

## What is NOT here

- A radar-row offer: the flat viewer's RadarTeleportDialog
  offers from the radar; this step offers from the profile
  (one button, one resident, no ambiguity). Offering from a
  radar row — LANDED Dec 8, 2026 as M6 step 112
  (docs/M6-RADAR-OFFER.md): each radar list row carries an
  OFFER button on its right end, latching the shared lure
  arm for that resident.
- The offerer's answer: when we offer a teleport and the
  peer answers, the grid sends us dialog 23/24 — the flat
  viewer ignores those, and this step ignores them too.
  The offerer reads "OFFER SENT" and nothing more, the
  same as the flat viewer.

## Verification

ProbeHarness section 101 (29 checks, harness 1632 total):
the log (append / ignore / self / blank sender / blank
text / re-offer / markAnswered / cap / listing), the wire
(StartLure + TeleportLureRequest byte layouts, the
decline's null outgoing, the `PendingOffer.Lure` map), the
connect (delivery to `onTeleportLure` + `onInstantMessage`,
the silent drop without a listener, the offer + answer
sends incl. self / dead-circuit / pre-connect refusals),
the panels (list + detail hit tests, the rows' bright/dim
draw, the empty hint, the detail's teal-while-pending and
dim-once-answered ACCEPT / DECLINE, the positive-size
requirement), the teleport view's LURES button (teal in the
left half of the free band since step 123, badged,
hit-tested clear of the other rects),
and the profile view's OFFER TELEPORT button (teal on the
composer row, hit-tested). The Android compile + NDK
compile + host probes + M2 verify ride `verify.sh`, as
usual. First run on a Quest is still owed.

## Step 79 — a custom lure message (Dec 7, 2026)

Landed Dec 7, 2026 (remote `974bcd2c82dfee32d721e26e65f3cdae13a5a2ab`). Still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.

The offer always carried the flat viewer's "Join me" — the
wearer could invite a resident but never say why, or where
to. This step closes the gap: OFFER TELEPORT is a two-tap
arm now (the pay arm's shape, M6 step 49) — the first tap
latches the arm and opens the VR keyboard on the new
LURE_MESSAGE field, prefilled with "Join me"; DONE returns
with the draft standing and the status naming the message
to send; the second tap sends the StartLure with the draft.
A blank draft sends "Join me", so a wearer who taps
straight through sends exactly what step 47 sent.

### What landed

- The pure-Kotlin `lureMessageToSend`
  (`app/linkpoint/quest/xr/VrTeleportLure.kt`): a blank
  draft reads as the flat default "Join me" — never a
  refusal — and an over-long draft truncates to
  `LURE_MESSAGE_MAX_LENGTH` (254, the trunk's
  `Messages.startLure` `str1` cap), so the message the
  wearer sees is the message the grid gets.
- The `LURE_MESSAGE` keyboard field
  (`app/linkpoint/quest/xr/LoginFormPixels.kt`): no form
  rect (the keyboard opens on it from the profile view,
  never from a form tap), label "MESSAGE" — a separate
  field from every other draft so the message never
  shares state.
- The profile view's lure arm (`QuestVrActivity` +
  `VrProfilePanel.kt`): `lureArmed` / `lureDraft` /
  `lureCursor` (loop-thread only, like the pay arm);
  OFFER TELEPORT lit while armed; the arm disarms and
  clears on BACK, on the chat panel closing, and on a
  fresh login, so a standing message can never fire
  later by surprise. The member-detail profile (M6 step
  67) rides the same dispatch, so the arm works from a
  member's profile too.
- No wire change: the send path already took the message
  as a parameter (`RegionConnect.offerTeleport(toId,
  message)`), and the StartLure body grows with the
  message (52 + length — 59 for "Join me", as step 47
  pinned).

### Verification

ProbeHarness section 133 (8 checks, harness 2026 total):
the cap (254, the wire's `str1` cap); the message
resolution (blank → "Join me", a typed message through,
an over-long draft truncated to 254); the wire (a custom
message riding a reliable StartLure with the right body
size and text, a blank message still sending "Join me"
at 59 bytes); the field (no form rect, not in
formFields, label "MESSAGE"); the panel (OFFER TELEPORT
teal plain, lit while armed, PAY untouched). The Android
compile + NDK compile + host probes + M2 verify ride
`verify.sh`, as usual. First run on a Quest is still
owed.
