# M6 step 343 — empty hints gate on the count

Landed Dec 14, 2026. Remote: a47d22bb.

## Why this step

The label-fit survey is exhausted: every remaining
bare centred label is fixed text, a 99+-capped badge
(chat IMS/GROUPS/OFFERS/FRIENDS, INVITES/FRIENDS/
MUTED, teleport LURES/REQUESTS/HISTORY), or already
fitted via `centredTextScale`/`panelTitleScale`, and
the remaining `take(maxChars)` sites are wrapped
lines or short fixed lines. Verified bounded in the
survey: membership labels, the POWERS label (the
47-power catalogue), the script badge, the radar
header and range label, the nameplate (sized to
text, step 332), the login status (wrapped, step
262), the audio media/music lines (step 341), the
capture state and calibration lines, the profile
NAME/BORN/PARTNER/URL rows, the inspector
NAME/OWNER/GROUP rows (step 328), the group-invite
GROUP/FROM rows (step 307), the saved-accounts rows
(step 304), the attachment rows (56 fixed names),
the fixed-scale titles (group powers, script-
question pick, saved-accounts, EVENT, PLACE, CREATE
ROLE — steps 337/342), the object-inspect
TAKE/TAKE COPY/DELETE/RETURN labels, the login
checkbox labels, the chat BALANCE/LEDGER/SAVE
labels, the transactions summary, and the
objects/area count headers.

The next genuine parity gap the survey turned up:
two list empty-hints read "NO MATCHES" whenever a
filter query stood over an empty list — even when
the list itself was empty and there was nothing to
match. Every sibling list (chat, friends, friend
requests, group invites, membership, group
sessions, group notices, IMs, inventory, landmarks,
mute list, offers, teleport
lures/requests/history, task contents, objects,
area/event/place/group/people search, the
attachment picker, the give/move pickers, group
titles, the group roles and members lists,
transactions, notecard/script wrapped text, radar)
gates the hint on its total/listed count, so a query
over a truly empty list keeps the empty hint. The
saved-accounts hint and the role-picker hint were
the only ungated list hints left; the detail-text
"NO MATCHES" sites are already effectively gated
by wrapped text existing.

## What landed

- The saved-accounts hint reads "NO MATCHES" only
  when a filter query stands over a non-empty saved
  list (`totalCount > 0`); a query over no saved
  accounts keeps "NO SAVED ACCOUNTS YET". The title
  counts are unchanged — only the hint is gated.
- The role-picker hint (both picker modes) reads
  "NO MATCHES" only when a filter query stands over
  listed roles (`listedCount > 0`); a query over no
  roles keeps "NO ROLES YET", and "LOADING..." still
  outranks the hint.
- No new state, no wire/trunk change, so no SEAM
  entry is owed.

## Verification

ProbeHarness section 397 (10 checks, harness 4707
total): a query over an empty saved list keeping
"NO SAVED ACCOUNTS YET", a query over saved
accounts reading "NO MATCHES", the empty hint
standing, a matched row still drawing, the title
counts unchanged, the same pair for the role
picker, "LOADING..." outranking the hint, the
roles empty hint standing, and the INVITE_ROLES
picker gating the same both ways. The section
lives in tools/ProbeHarnessEmptyHintGate.kt,
compiled beside ProbeHarness.kt by verify.sh, like
sections 332–396. Verify run 1 was interrupted by
a runtime restart during the harness compile;
run 2 exit 0 "M2 verify OK", all 10 new checks
passing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — the label-fit
survey is exhausted and every list empty-hint now
gates on its count.
