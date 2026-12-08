# M6, step 123 — request a teleport from a radar row (Dec 8, 2026)

Landed Dec 8, 2026 (remote 90b89140e01841cc3e8c4dc49b797717f5d1aafd). Still UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

Step 112 gave the wearer one way to reach a resident from a
radar row — the OFFER button, inviting them here — and named
the gap itself: "No 'request a teleport' from a radar row:
the flat dialog's Request action (asking the resident to
offer *us* a teleport) has no Quest send yet — the grid's
dialog-23/24 answer shape is the offerer's side, and the
flat viewer ignores those; requesting is a later chunk on
evidence of the wire the flat viewer rides." The evidence
landed this step: the flat viewer's request is dialog 26,
`IM_TELEPORT_REQUEST`, a reliable ImprovedInstantMessage
whose session id is the null UUID — pinned from the official
viewer source (`LLAvatarActions::teleport_request_callback`,
`indra/newview/llavataractions.cpp` L961–1044, and the
receive side in `indra/newview/llviewermessage.cpp`
L11949–12039), the SL wiki (dialog 22 is the lure, 23/24 its
answers, 25 the godlike request, 26 the teleport request —
STORM-1917 is the server change that passes packet type code
26), the Radegast patch for STORM-1838 (dialog 26 →
notification "X is requesting to be teleported to your
location.", Teleport button → a lure back), and
linkpoint-base, which already names `ImDialog.REQUEST_LURE`
= 26. This step closes the gap: every radar list row carries
a REQUEST button at its right end, beside OFFER, and the
teleport view gains a REQUESTS band for answering the
requests that come back. The row's name part still opens the
IM thread; the buttons never do by mistake.

## What landed

- The wire (`Messages.kt`, `VrTeleportRequest.kt`): the
  vendored `ImDialog` gains `REQUEST_LURE = 26` (it stopped
  at 24; linkpoint-base already names it — SEAM entry owed).
  The send is `TeleportRequestSend.toOutgoing` over the
  vendored `instantMessage` builder: reliable
  ImprovedInstantMessage, FromGroup false, ToAgentID the
  resident, Offline IM_ONLINE (0), Dialog 26, ID the null
  UUID, Timestamp NO_TIMESTAMP (0), FromAgentName our full
  name, Message the typed text, ParentEstateID 0, RegionID
  null, Position zeros, an empty binary bucket — the
  official viewer's shape, with the builder's session id
  passed as the null UUID (`sessionIdForIm = UUID(0, 0)`),
  the same deviation the base carries on every IM send
  (Position zeros instead of the agent's position, proven
  accepted by the grid). The fixture body is 145 bytes
  ("Test Resident" 13 chars, "Please let me come" 18
  chars): 32 agentData + 1 bool + 16 toId + 4 u32 + 16 null
  UUID + 12 vec3 + 1 offline + 1 dialog + 16 session id + 4
  timestamp + 15 str1 + 21 str2 + 2 bin2 + 4 EstateBlock.
  The flat viewer's staged `RadarTeleportDialog` patch was
  not available locally (a whole-workspace grep found only
  pinned copies in MEMORY.md), so the wire was pinned from
  the official source, not from it.
- The receive log (`VrTeleportRequestLog`): one entry per
  requesting resident, keyed by the sender — never by a
  session id, because the request's wire session id is the
  null UUID and carries no identity. Cap 20, oldest drops;
  a re-request refreshes the entry (a blank name never
  overwrites a real one, a real name upgrades a
  "Resident"); an answered request stands (a second answer
  is a no-op in the model); `withoutResident` drops a muted
  resident's queued requests at once (the step-53 mute
  rule). It is not chat and never lands in any chat log:
  the step-3 log, the group log, the typing presence, the
  offer log, the friend log and the lure log all ignore
  dialog 26, and this log ignores every other dialog.
- The connect (`RegionConnect.kt`): `requestTeleport(toId,
  message, fromName)` — the reliable dialog-26 IM above,
  false (and sending nothing) when not CONNECTED, with no
  circuit, or to ourselves — plus `onTeleportRequest`, a
  listener beside `onTeleportLure`, with its own dispatch
  arm in the IM switch. The activity listener filters muted
  residents first (the lure listener's shape), and the
  muted-requester drop the official viewer does before its
  notification rides the log's `withoutResident` instead.
- The answer (`answerTeleportRequest`): YES rides the
  existing `offerTeleport(fromId, "Join me")` — the flat /
  Quest offer default — and its NO sends NOTHING, the
  official viewer's rule. The request view's status reads
  "OFFER SENT" / "DECLINED"; there is no teleport status
  on YES (we stay put; they teleport to us).
- The request view (`VrTeleportRequestPanel.kt`): LIST /
  REQUEST modes over the lure panel's shape — nine rows,
  the sender + message, unanswered rows bright, answered
  rows dim, "NO REQUESTS YET" when empty; one request's
  detail with YES / NO on the offer detail's answer row
  (the official viewer's notification options) and BACK
  under them. The list reuses `ImPanelLayout`, the detail
  reuses `OfferDetailLayout` — one list shape, one
  two-answer shape, so the views can never drift.
- The radar row (`VrRadar.kt`): the row's right end splits
  into OFFER (100 px, `0.0977f` — shrunk from 144 px) +
  REQUEST (130 px, `0.1270f` — "REQUEST" needs 126 px at
  the BACK button's scale), 8 px gap (`0.0078f`), REQUEST
  at the right end (row right edge 0.9532: REQUEST x
  0.8262..0.9532, OFFER x 0.7207..0.8184). Hit test order:
  REQUEST before OFFER before Row. The name cap follows
  the split (the list width minus both buttons and an 8 px
  gap on each side — ~20 chars now, down from 28), so a
  long name still truncates before the OFFER button instead
  of painting under either button. `radarRequestAction`
  mirrors `radarOfferAction` (LATCH unless armed for this
  row; SEND only then) — minus the profile arm: the request
  arm is radar-only, because the profile composer row is
  already thirds (OFFER TELEPORT / MUTE / PAY — full).
- The request arm (`QuestVrActivity.kt`): `requestArmed`,
  `requestTarget`, `requestTargetName`, `requestDraft`,
  `requestCursor`, the new keyboard field `REQUEST_MESSAGE`
  (label "MESSAGE", no form rect — the step-79 shape), the
  254-char cap, and `requestTeleportFromRadar` — the offer
  arm's two-tap shape on a radar row, a re-target
  re-latching with the draft re-prefilled blank (a message
  typed for one resident never rides to another), a second
  tap on the same row sending the request. Blank draft
  sends blank — the official viewer sends the prompt's text
  as-is with no default, so there is no default to invent.
  The arm disarms at the same seven sites the lure arm
  does (radar close, row-tap IM open, chat toggle, the
  closeChatPanel block, Exit-VR teardown, fresh login,
  send-success clear) — `closeChatPanel` gains a
  request-view close block in the step-115 shape, and the
  Exit-VR teardown's comment list now names "request".
- The teleport view (`VrTeleportPanel.kt`): the LURES band
  splits into halves — LURES left (x 0.0469, w 0.4375),
  REQUESTS right (x 0.5156, w 0.4375), the quarters' gap
  (0.0312) between them — with `TeleportPanelItem.REQUESTS`
  and `TeleportPanelState.requestCount` badging the
  unanswered count, the LURES badge's shape. The generic
  `TeleportPanelLayout` check covers REQUESTS automatically.
- The activity wiring: the volatile `requestLog` /
  `requestOpen` / request from-id / `requestStatus`, the
  `requestLine()` flat-status line, the pixels provider +
  click dispatch, the draft/cursor accessors, the keyboard
  DONE / edit branches for REQUEST_MESSAGE, the mute
  `withoutResident` at both sites (receive + teardown),
  and `requestArmedFor` lighting the armed row's REQUEST
  button (the offer arm's lit idiom).

## What is NOT here

- No follow from a radar row: the flat dialog's Follow
  action is a separate surface (an autopilot state, not a
  lure) — LANDED Dec 8, 2026 as M6 step 124
  (docs/M6-FOLLOW.md): the IM thread view carries a
  FOLLOW button at the hidden INVENTORY rect, and the
  avatar walks itself toward the resident by steering the
  posed AgentUpdate, walk-only, stopping within 2 m.
- The group mask on the inspector stays unrendered — no
  free band left. (The manual refresh while our own profile
  is open, which sat beside it in the step-112 doc's list,
  landed as step 122.)
- The wearer's own nameplate showing the active group:
  weak — our own plate is not drawn.
- The -2 preset discrepancy: live-grid check only.
- M3 Layer 2 / face-driven social cues: still blocked on
  the base gaze→LookAt surface (the base seed diverged
  from linkpoint-base remote main; the sync belongs to the
  base workstream).

## Verification

ProbeHarness section 177 (28 checks, harness 2498 total):
the log (append / ignore / self / blank sender / re-request
refresh / markAnswered / cap / listing / mute drop), the
wire (the 145-byte dialog-26 body field by field, the null
UUID as its session id), the connect (delivery to
`onTeleportRequest` + `onInstantMessage`, the silent drop
without a listener, the send incl. self / dead-circuit /
pre-connect refusals), `radarRequestAction` (latch unarmed
or for another resident — send only for this resident),
the render (the REQUEST button teal on each row, lit while
its resident's arm stands, teal again for another
resident's arm), the request panels (list + detail hit
tests, the rows' bright/dim draw, the empty hint, the
detail's teal-while-pending and dim-once-answered YES /
NO, the positive-size requirement), the teleport view's
REQUESTS button (teal in the free band, badged, hit-tested
clear of the other rects), and the REQUEST_MESSAGE field
(no form rect, label MESSAGE). Section 166's four
geometry / render checks moved with the split (OFFER
moved, REQUEST at the right end, the probe pixels moved to
a genuinely bare strip above the label), and section 101's
LURES probe moved to the band's new centre with a REQUESTS
probe and a gap probe beside it. The Android compile + NDK
compile + host probes + M2 verify ride `verify.sh`, as
usual — "M2 verify OK", full log (stdout)
docs/verify-2026-12-08-m6-teleport-request.log. First run
on a Quest still owed.
