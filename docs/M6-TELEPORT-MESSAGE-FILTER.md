# M6 step 247 — page and filter a teleport message by its displayed wrapped lines

Landed Dec 11, 2026. Remote:
21ee17b5ad495401b45f6961e146961dce0328ae.

## Why this step

Survey first: both teleport details — the lure
detail and the request detail — capped the
message at four wrapped lines
(`wrapDialogMessage(...).take(4)`) with no
marker, and the rest was unreachable. A message
that wraps past four lines (explicit breaks,
short lines; the wire carries up to 254
characters) simply could not be read to its end
in VR, the role description's defect (step 246).
These were the only two `.take(4)` message cuts
left in the panel code. Both details are the
same shape, so one step takes both (the step-241
pattern) over one shared model. The group powers
views and the script-question pick list stay
passed over (filtering could hide a granted
bit); the object-inspect description keeps its
cut (127 characters fits its two lines). No
wire, no re-fetch; the answer buttons are
untouched.

## What landed

- Shared model in `VrTeleportLurePanel.kt`:
  `teleportMessageLines` wraps whole (blank stays
  empty, the panel's dash);
  `teleportMessageMaxChars` (the one width
  definition renderers and activity share — both
  detail areas are the same rect, so counted
  lines are drawn lines), `teleportMessageFilter`
  / `TeleportMessageFilterTap` /
  `teleportMessageFilterTap` /
  `teleportMessageFilterApply` /
  `teleportMessageFilterStatus`,
  `teleportMessagePageCount` /
  `teleportMessagePageLines`,
  `teleportMessageLabel`, cap 63. Blank is the
  identity, order untouched; otherwise trimmed,
  case-insensitive substring of each displayed
  wrapped line alone, never concatenated — a
  phrase split across a wrap boundary does not
  match. The FROM / STATUS rows are not message
  lines, never haystacks; the sender and session
  ids never are either. The wrap never changes
  under a query.
- Geometry: every lower band is spoken for
  (ACCEPT / DECLINE or YES / NO, BACK, the status
  line), so FILTER / PREV / NEXT ride the MESSAGE
  label band itself — y 76..104 at the default
  panel size, the label row between FROM's end
  and the message lines' start, the details now
  seven lines (FROM, label, four message lines,
  STATUS on its own stable row). FILTER x
  404..524, PREV x 548..668, NEXT x 692..812 (the
  role label band's x geometry, step 246), label
  and counts keeping x 48..380 left of FILTER.
  Drawn only while an entry stands; FILTER lit
  while a query stands, PREV / NEXT dimmed past
  either end. Label "MESSAGE:", "(m/t)" while a
  query stands, then "(p/n)" when the text pages.
  NO MATCHES only while a query stands with no
  matching line (a blank message included); a
  blank message unfiltered keeps its dash on the
  label row.
- Panels: `LureDetailHit.Filter/Prev/Next` and
  `TeleportRequestDetailHit.Filter/Prev/Next`
  (the request layout shares the lure rects),
  `messageFilterQuery` + `messagePage` state on
  both, hitAt gated on an entry standing.
  Matches drive the message pages and PREV/NEXT
  bounds.
- Keyboard fields `TELEPORT_LURE_MESSAGE_FILTER`
  and `TELEPORT_REQUEST_MESSAGE_FILTER` in
  `LoginFormPixels.kt` (zero rect, label FILTER,
  excluded from formFields, own draft + cursor
  each, 63 cap, prompt "TYPE TEXT"), distinct
  from the list filters (steps 217/218, which
  stand across the detail visit untouched) and
  from LURE_MESSAGE / REQUEST_MESSAGE. Second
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
  lure/request never narrows another's text.
- No new wire, no trunk change, so no SEAM entry
  is owed.

## Verification

ProbeHarness section 301 (11 checks, harness 3745
total): matching (blank identity, trimmed
case-insensitive, order kept); no match across a
wrap boundary; tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); labels count
matches then page; lure FILTER/PREV/NEXT label
band, no hit collisions, gated on a lure; request
band shares lure geometry, gated on a request;
zero-rect keyboard fields; message pages whole
past the old four-line cut, blank stays empty;
filtered lines page the matches; lure NO MATCHES
distinct from unfiltered, match and blank;
request FILTER lit, PREV dimmed on the first
message page. verify.sh exit 0, "M2 verify OK"
(~27.5 min) on run 2, all eleven PASS, warnings
pre-existing (run 1: section 301 PASS, one
unrelated connect flake — "connect creates the
texture fetcher over GetTexture and disconnect
clears it"). Gate OK, remote tree == local tree
(9924aad2e179086b25a9723e4e0ab33e3c66c05b),
patch_ref 200, head re-read fresh.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: next M6 piece next run's call, survey
first — the group powers views and
script-question pick stay passed over (filtering
could hide a granted bit). Still owed: first run
on a Quest; the Asset Blacklist, per-account and
persisted, only if Joe wants it.
