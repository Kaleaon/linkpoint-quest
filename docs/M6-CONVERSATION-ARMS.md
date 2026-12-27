# M6 step 880 — conversation arms mirror their BACKs

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 879's candidate: the same transient family in
remaining conversation switches beyond these — IM/group
session detail-gone fallbacks and composer arms/drafts
across row switch in place — for state judging neither
identity nor generation.

What already stood, now pinned:

- **Row switch in place** (thread list, friends, radar,
  session list) opens keyed drafts (step 873), resets
  page and log filter, clears status and the list filter;
  a draft typed for one correspondent never stands in
  another's composer, and SEND/export judge the open
  conversation's identity.
- **BACKs, panel close and fresh login** mirror their
  clear sets (id, page, log/list filters, leave arm,
  typing episode); the leave arm judges its group and a
  tap for another group re-arms, never confirms.
- **Mute from the session** closed the session whole and
  named the mute; a seeded mute closed it too (but see
  below). Muting a resident keeps their IM thread —
  deliberate, the thread is the record.
- **Export and teleport landings** judge identity and
  generation.

The real set:

- **A group session gone under the open view left its id
  standing.** Leave-group reply success, a force-close,
  and a start refusal that drops the empty session all
  removed the session from the log but left
  `groupSessionId`, the leave pending mark, the log
  filter and the page standing: render fell back to the
  list while taps still dispatched to the session layout
  over it — rows unclickable, the composer rect opening
  the keyboard for a dead session, FILTER for nobody.
  The step-878/879 detail-gone bug, in the conversation
  view itself. A seeded mute closed the id but left its
  status, so TAP LEAVE AGAIN stood over the list. The
  IM render fallback was the same shape defensively (no
  in-login path drops a thread today; muting keeps it).
- **A temp session id answered with the real one
  stranded the open view and its draft.** The start reply
  rekeyed the log, but an open session still named the
  temp id (gone, per above) and its composer draft
  stayed stashed under the dead id forever.
- **Composer drafts outlived their conversation.** Leave
  group/chat, mute, force-close and start-refusal drops
  kept the session's draft standing or stashed; a session
  recreated under the same id (a later group line after
  LEAVE CHAT) resurrected words typed into the
  conversation that ended — the notice-draft rule
  (step 874) not applied here. Keyboard edits after the
  drop recreated the draft under the gone owner, and the
  typing re-send kept announcing typing to a session
  that had left.
- **The log-filter keyboard DONE applied to a gone
  conversation** (IM and group): query applied, status
  counted 0 OF 0, id standing — step 879's filter bug.
- **Landings wrote status over a switch.** Start-reply,
  event-rejoin, force-close and leave-reply landings
  wrote `groupStatus`/`membershipStatus` unconditionally,
  overwriting another session's or another group's detail
  line when the wearer switched during the flight; the
  chat-invite accept landing wrote the group line over an
  open session the same way.
- **Fresh IMS/GROUPS open from chat did not mirror the
  BACK set** (log filter, page, leave pending) —
  unreachable through today's BACK/panel-close clears,
  held to the same rule defensively.

## Fix

- Every session-gone path (leave reply, leave chat,
  force-close, start refusal, seeded mute) closes the
  open session whole — id, leave pending, log filter,
  page — before setting its own LEFT / CLOSED / MUTED
  line; the render fallbacks (group and IM) clear the
  same set plus status for any drop no path claimed, so
  list taps route to the list layout.
- A temp→real start reply rekeys the open session id and
  its draft (`VrConversationDrafts.rekeyed`).
- `VrConversationDrafts.cleared(owner)` drops a gone
  conversation's draft wherever it stands, applied at
  every group-session drop; keyboard edits for a gone
  conversation are inert (DONE still closes); the typing
  re-send judges its target still stands, else ends the
  episode silently.
- Log-filter DONE judges the open conversation: gone
  takes the detail with it and no query applies.
- Start/event/force-close/leave landings write status
  only on their own session-or-list and their own
  membership detail-or-list; the chat-invite accept line
  lands only while no session is open. The flat
  left-notice still always lands.
- Fresh IMS/GROUPS open mirrors the BACK set.

## Verify

Harness section 934 (10 checks, 9855 total): the doc is
referenced; both render fallbacks clear their sets; both
filter DONEs judge the gone conversation; draft
cleared/rekeyed model + drop sites; temp rekey and
session-gone closes at the landings; landing status
judging; typing re-send and keyboard-edit guards; fresh
open mirrors BACK, with row-switch pins standing.
Whole verify.sh: harness + Android compile pass, native
127 expected (NDK gone).

Next: first Quest run (arm LEAVE in a session, confirm —
list rows tap through, no TAP LEAVE AGAIN; type a group
draft, LEAVE CHAT, reopen when a line recreates it —
composer empty; force-close under an open session — list
taps through; switch sessions while a start reply is out
— the other session's status stands).
Candidate: same transient family in remaining chat-view
switches beyond these (chat composer/filter arms across
panel switches and landings writing chat status over a
switch), for state judging neither identity nor
generation. Layer 2 still base-blocked.

## Landing

Remote fd38a93b8df1b7fa0129c1c1dcc2eca1677a4143,
tree 6320e255f47e77d687fa40b9bfb26d86a6d249fe
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 934, 10 checks, 9855 total; whole
verify.sh section 934 all 10 PASS, harness +
Android compile passed (set -e reached native),
native 127 expected (NDK gone). First verify run
caught a nullable-peer Android compile error
(section 934 all 10 PASS); fixed to thread.peerId,
one retry OOM-killed in harness compile, final
run clean.
Local a0ed15c2. UNVERIFIED-ON-DEVICE.
