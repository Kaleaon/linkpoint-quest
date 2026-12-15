# M6 — pending chat-session invite list (step 377)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Step 376 answered the latest chat-session
invitation only, from the group list's
title-row corners. An older invitation
surfaced only as the latest cleared: the
wearer could not see who else was waiting,
could not answer an older invitation
first, and dismissing meant dropping the
newest unseen. The pending log already
held up to twenty, deduped by session id —
only the view was missing. No new wire, no
trunk change, no SEAM entry: the accept is
step 376's ChatSessionRequest POST, and
dismissing stays local, as the base has no
decline wire.

## What landed

- `VrChatSessionInvitePanel.kt` (pure):
  `listedChatSessionInvites` (latest first,
  then newest-arrived first, the group-invite
  list's order), paging nine a page (the
  twenty cap runs to at most three pages,
  stale pages clamped), the title with count
  and page, row text (selection marker,
  inviter, `(VOICE)` on the voice form, the
  message), the select line, the ACCEPT
  label (ACCEPT / ACCEPT? / ACCEPTING), and
  `resolvedChatSessionInviteSelection`: a
  standing selection stands, a stale one
  (answered, dismissed, capped off) resolves
  to the latest remaining, an empty log
  selects nothing. The layout reuses the IM
  list's row area and BACK rect;
  ACCEPT / DISMISS take the composer band's
  halves (the group-invite detail's answer
  geometry) and PREV / NEXT the footer
  thirds either side of BACK — no two rects
  touch (rows end y 0.586, band
  0.625..0.7266, footer 0.7656..0.8515).
  The selected row draws bright with its
  marker, the rest dim; ACCEPT / DISMISS
  dim while nothing is selected or the
  selected answer is in flight; the empty
  log reads NO CHAT INVITES YET.
- Activity: CHAT INV on the group list now
  opens the pending list (NO CHAT INVITATION
  and nothing opens while none waits),
  selecting the armed invitation while an
  arm stands, else the latest, on the page
  that holds it. A row tap selects and
  disarms a standing arm for a different
  invitation, so a confirm never lands on
  one the arm did not name. ACCEPT keeps
  step 376's two taps and send-first rule,
  aimed at the selection: first tap arms
  naming inviter and message, the armed tap
  POSTs, the invitation stands until the
  capability answers 2xx, the local session
  stands only then, a failure says NOT SENT
  and keeps the invitation, and the status
  reads CHAT INVITE ACCEPT SENT, never
  JOINED. DISMISS drops the selected
  invitation locally (never under an accept
  in flight for it); the title-row DISMISS
  stays the quick drop of the latest. After
  an answer the selection resolves to the
  latest remaining, so the list works
  invitation by invitation; an invitation
  arriving while the list is open joins it
  without stealing the selection. BACK
  returns to the group list with the arm
  standing (ACCEPT? shows there, reopening
  selects the armed invitation); a panel
  close or fresh login closes the list and
  disarms outright.
- Harness section 431, 14 checks: list
  order, paging and clamps, page bounds,
  title, selection resolution (standing /
  stale / empty / after removal), row text,
  select line, accept label, rect disjointness,
  hit test, and the renders (empty / pending /
  moved selection, armed / accepting,
  no-selection dimming, page two).

## Still owed

First run on a Quest.
ChatterBoxSessionStartReply remains
undispatched, so a session the grid refuses
after a 2xx accept stands locally until its
traffic — or silence — tells. Profile
picks/classifieds lists (replies decoded,
request builders only in base) remain a
candidate chunk.

## Landing

Step 377 landed on GitHub main as
`a191cf98ae8fac73e4773b5a5f1e7ab66b094127` (tree
`0c64b1eb20f188088e1b44ec0f5b1fedc489fbb9`, verified
against the local tree). Verify: earlier runs
caught one harness bound and one activity
syntax error (both fixed in-step) and one run
was interrupted by a restart during the
Android compile with all checks PASS; the
final run exited 0, "M2 verify OK", all 14
new checks PASS, 5102 total.
UNVERIFIED-ON-DEVICE.
