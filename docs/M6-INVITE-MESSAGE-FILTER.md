# M6 step 248 — page and filter an invitation message by its displayed wrapped lines

Landed Dec 11, 2026. Remote:
5d334084de5e76fdc89c15f6f457efeb957a2b2b.

## Why this step

Survey first: both invitation details — the
friend-request detail and the group-invite
detail — drew the message on ONE line,
`"MESSAGE: ${text}"` clipped to the detail
area's width with no marker, and the rest was
unreachable. A message past one displayed line
(~68 characters after the prefix; the wire text
rides the IM `str2`, and the shell's own typed
cap is 254) simply could not be read to its end
in VR — worse than the teleport details'
four-line cut (step 247), the same defect
family as the role description (246) and the
profile ABOUT (245). These were the only two
one-line message clips left in the panel code.
Both details are the same shape, so one step
takes both (the step-241 pattern) over one
shared model. The group powers views and the
script-question pick list stay passed over
(filtering could hide a granted bit); the
object-inspect description keeps its cut (127
characters fits its two lines); the notice
composer preview cut stays (step 244). No wire,
no re-fetch; the answer buttons are untouched.

## What landed

- Shared model in `VrFriendPanel.kt`:
  `inviteMessageLines` wraps whole (blank stays
  empty, the panel's dash);
  `inviteMessageMaxChars` (the one width
  definition renderers and activity share — both
  detail areas are the same rect, so counted
  lines are drawn lines), `inviteMessageFilter`
  / `InviteMessageFilterTap` /
  `inviteMessageFilterTap` /
  `inviteMessageFilterApply` /
  `inviteMessageFilterStatus`,
  `inviteMessagePageCount` /
  `inviteMessagePageLines`,
  `inviteMessageLabel`, cap 63. Blank is the
  identity, order untouched; otherwise trimmed,
  case-insensitive substring of each displayed
  wrapped line alone, never concatenated — a
  phrase split across a wrap boundary does not
  match. The FROM / GROUP / FEE / STATUS /
  RIGHTS rows are not message lines, never
  haystacks; the sender, group and session ids
  never are either. The wrap never changes
  under a query.
- Geometry: every lower band is spoken for
  (ACCEPT / DECLINE, BACK, the status line), so
  FILTER / PREV / NEXT ride the MESSAGE label
  band itself — friend y 76..104, invite
  y 104..132 at the default panel size (the
  invite details carry a GROUP row, so their
  label sits one row lower), 28 px tall, the
  row's own pitch. FILTER x 404..524, PREV
  x 548..668, NEXT x 692..812 (the teleport
  label band's x geometry, step 247), label and
  counts keeping x 48..380 left of FILTER.
  Drawn only while an entry stands; FILTER lit
  while a query stands, PREV / NEXT dimmed past
  either end. The friend details are now eight
  lines (FROM, label, four message lines,
  STATUS, RIGHTS on stable rows); the invite
  details nine (GROUP, FROM, label, four, FEE,
  STATUS). Label "MESSAGE:", "(m/t)" while a
  query stands, then "(p/n)" when the text
  pages. NO MATCHES only while a query stands
  with no matching line (a blank message
  included); a blank message unfiltered keeps
  its dash on the label row.
- Panels: `FriendDetailHit.Filter/Prev/Next`
  and `GroupInviteDetailHit.Filter/Prev/Next`,
  `messageFilterQuery` + `messagePage` state on
  both, hitAt gated on an entry standing.
  Matches drive the message pages and PREV/NEXT
  bounds.
- Keyboard fields `FRIEND_MESSAGE_FILTER` and
  `GROUP_INVITE_MESSAGE_FILTER` in
  `LoginFormPixels.kt` (zero rect, label FILTER,
  excluded from formFields, own draft + cursor
  each, 63 cap, prompt "TYPE TEXT"), distinct
  from the list filters (steps 213/214, which
  stand across the detail visit untouched),
  FRIEND_MESSAGE (the compose, step 80) and
  GROUP_INVITE_NAME (invite sending). Second
  FILTER tap or blank DONE clears, page resets
  to 0 on apply/clear; status `FILTER "q": N OF
  M` (0 OF 0 with no entry or a blank message).
- Activity: page clamp against the live matches
  writes back in the pixels provider. One query
  per open entry: it STANDS across the keyboard
  round-trip, message paging and answering, and
  CLEARS on BACK to the list, a fresh entry open
  (the same entry reopened starts whole), the
  entry leaving the log, list BACK / a fresh
  list open, chat-panel close (incl. Exit VR),
  and fresh login — so a query typed on one
  request/invitation never narrows another's
  text. All friendOpen / friendSessionId /
  groupInviteOpen / groupInviteSessionId
  assignment sites surveyed.
- No new wire, no trunk change, so no SEAM entry
  is owed.

## Verification

ProbeHarness section 302 (11 checks, harness 3756
total): matching (blank identity, trimmed
case-insensitive, order kept); no match across a
wrap boundary; tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); labels count
matches then page; friend FILTER/PREV/NEXT label
band, no hit collisions, gated on a request;
invite band one row lower, gated on an
invitation; zero-rect keyboard fields; message
pages whole past the old one-line clip, blank
stays empty; filtered lines page the matches;
friend NO MATCHES distinct from unfiltered,
match and blank; invite FILTER lit, PREV dimmed
on the first message page. The two step-105
RIGHTS-row checks re-pinned to the eighth detail
row (the message band moved it off the fourth).
verify.sh exit 0, "M2 verify OK" (~19 min), all
eleven PASS, warnings pre-existing (an earlier
run failed only on those two re-pinned checks,
section 302 itself PASS; a first compile error
in the new check's GroupInviteEntry constructor
was fixed before that). Gate OK, remote tree ==
local tree (418f7a5f3e471f8240e6c4ce03d1797baede3251),
patch_ref 200, head re-read fresh.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: next M6 piece next run's call, survey
first — the group powers views and
script-question pick stay passed over (filtering
could hide a granted bit). Still owed: first run
on a Quest; the Asset Blacklist, per-account and
persisted, only if Joe wants it.
