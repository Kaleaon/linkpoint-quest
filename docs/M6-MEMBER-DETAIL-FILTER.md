# M6 step 254 — page and filter a member detail by its displayed wrapped lines

Landed Dec 11, 2026. Remote:
dc2a816c7ed4f051fe5a7d34af9e8446739f0391.

## Why this step

Survey first: no "..." cuts remain in the shell,
so the survey moved to clipped detail lines. The
group-member detail's five lines (NAME / TITLE /
CONTRIBUTION / OWNER / STATUS) each clipped to
the detail area's width, so a long display name
or group title — the grid's own text, unbounded
here — lost its tail with no way to read it.
This step wraps the lines whole, pages them in
the detail area's free height and gives them the
place-detail filter's shape (step 253) over the
wrapped lines. The group powers views and
script-question pick stay passed over (filtering
could hide a granted bit). No wire, no re-ask of
the grid; PROFILE / ROLES / EJECT and BACK are
untouched.

## What landed

- Model in `VrGroupMembers.kt`:
  `memberDetailTextLines` (the five lines,
  unwrapped), `memberDetailLines` wraps each
  whole (explicit breaks wrap as breaks);
  `MEMBER_DETAIL_MAX_LINES` 8;
  `memberDetailMaxChars` (the one width
  definition renderer and activity share, from
  the detail area, so counted lines are drawn
  lines), `memberDetailFilter` /
  `MemberDetailFilterTap` /
  `memberDetailFilterTap` /
  `memberDetailFilterApply` /
  `memberDetailFilterStatus`,
  `memberDetailPageCount` /
  `memberDetailPageLines`, `memberDetailLabel`,
  cap 63. Blank is the identity, order
  untouched; otherwise trimmed,
  case-insensitive substring of each displayed
  wrapped line alone, never concatenated — a
  phrase split across a wrap boundary does not
  match. The member id is not a detail line,
  never a haystack. The wrap never changes
  under a query.
- Geometry: FILTER / PREV / NEXT ride the band
  under the eight detail lines — y 280..312 at
  the default panel size, between the lines' end
  (y 272) and the PROFILE / ROLES / EJECT band
  (y 320). FILTER x 404..524, PREV x 548..668,
  NEXT x 692..812 (the label bands' x geometry);
  the DETAIL label and counts capped left of
  FILTER. No collision with the lines, the
  composer row or BACK. Drawn/hit only while a
  member stands; FILTER lit while a query
  stands, PREV / NEXT dimmed past either end.
  Label "DETAIL:", "(m/t)" while a query stands,
  then "(p/n)" when the text pages. NO MATCHES
  only while a query stands with no matching
  line.
- Panel: `GroupMembersDetailHit.DetailFilter/
  DetailPrev/DetailNext`, `detailFilterQuery` +
  `detailPage` state. Matches drive the detail
  pages and PREV/NEXT bounds.
- Keyboard: `MEMBER_DETAIL_FILTER` zero-rect,
  label FILTER, prompt TYPE TEXT, 63 cap,
  distinct from GROUP_MEMBERS_FILTER and
  GROUP_INVITE_NAME. Second FILTER tap or blank
  DONE clears + page reset; status
  FILTER "q": N OF M. Page clamp written back
  in the pixels provider.
- Clear semantics: one query for one open
  member — STANDS across the keyboard
  round-trip, detail paging, a reply landing /
  name resolving, a PROFILE visit and a ROLES
  picker visit, and CLEARS on BACK to the list,
  a fresh member open (the same member starts
  whole), the member leaving the store (incl. a
  successful eject and the pixels provider),
  the list's BACK, a fresh list open, the group
  leaving, chat-panel close incl. Exit VR and
  fresh login — so a query typed on one member
  never narrows another's detail. All
  membersMemberId / groupMembersOpen assignment
  sites were surveyed.
- No new wire, no trunk change, so no SEAM entry
  is owed.

## Verification

ProbeHarness section 308 (10 checks, harness 3816
total; one older composer-band hit check
re-pinned — its gap probe now lands on the
FILTER band): matching (blank identity, trimmed
case-insensitive, order kept); no match across a
wrap boundary; tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); labels count
matches then page; FILTER/PREV/NEXT band, no hit
collisions; zero-rect keyboard field distinct
from GROUP_MEMBERS_FILTER and GROUP_INVITE_NAME;
detail pages whole past the old width clip incl.
explicit breaks; filtered lines page the matches,
wrap unchanged; NO MATCHES distinct from
unfiltered and match; FILTER lit, PREV dimmed on
the first detail page.
verify.sh exit 0, "M2 verify OK" (~24 min) on
run 2, all ten PASS, warnings pre-existing (run 1
stopped after the one re-pinned check failed).
Gate OK, remote tree == local tree
(8015eaf0ca0d169cacff5f7b1bd084899d0f02a4),
patch_ref 200, head re-read fresh.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: next M6 piece next run's call, survey first —
the group powers views and script-question pick
stay passed over (filtering could hide a granted
bit). Still owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only if Joe
wants it.
