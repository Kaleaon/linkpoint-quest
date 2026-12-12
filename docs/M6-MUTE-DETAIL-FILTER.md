# M6 step 256 — page and filter a mute detail by its displayed wrapped lines

Landed Dec 11, 2026. Remote:
e2ad74e03b70273721c67b0f74ddc0e8a1249aa5.

## Why this step

Survey first: the mute detail's four lines
(NAME / TYPE / ID / STATUS) each clipped to
the detail area's width, so a long muted name
— the grid's own text, unbounded here — lost
its tail with no way to read it. The notice
detail already pages and filters its body
(step 244; its header lines still clip, but
its FILTER / PREV / NEXT already serve the
body), and the membership detail's free band
is filled by TITLE / NOTICES / MEMBERS /
ROLES, so neither mirrors cleanly. The mute
detail has the offer detail's free height:
UNMUTE at y 320, nothing between the lines
and it. This step wraps the lines whole,
pages them in that free height and gives
them the offer-detail filter's shape (step
255) over the wrapped lines. The group powers
views and script-question pick stay passed
over (filtering could hide a granted bit).
No wire, no re-ask of the grid; UNMUTE and
BACK are untouched.

## What landed

- Model in `VrMuteListPanel.kt`:
  `muteDetailTextLines` (the four lines,
  unwrapped), `muteDetailLines` wraps each
  whole (explicit breaks wrap as breaks);
  `MUTE_DETAIL_MAX_LINES` 8;
  `muteDetailMaxChars` (the one width
  definition renderer and activity share, from
  the detail area, so counted lines are drawn
  lines), `muteDetailFilter` /
  `MuteDetailFilterTap` /
  `muteDetailFilterTap` /
  `muteDetailFilterApply` /
  `muteDetailFilterStatus`,
  `muteDetailPageCount` /
  `muteDetailPageLines`, `muteDetailLabel`,
  cap 63. Blank is the identity, order
  untouched; otherwise trimmed,
  case-insensitive substring of each displayed
  wrapped line alone, never concatenated — a
  phrase split across a wrap boundary does not
  match. The ID line is displayed (telling
  same-named entries apart) but never a
  haystack. The wrap never changes under a
  query.
- Geometry: FILTER / PREV / NEXT ride the band
  under the eight detail lines — y 280..312 at
  the default panel size, between the lines' end
  (y 272) and the UNMUTE row (y 320).
  FILTER x 404..524, PREV x 548..668, NEXT x
  692..812 (the offer detail band's x
  geometry); the DETAIL label and counts capped
  left of FILTER. No collision with the lines,
  UNMUTE or BACK. Drawn/hit only while an
  entry stands; FILTER lit while a query
  stands, PREV / NEXT dimmed past either end.
  Label "DETAIL:", "(m/t)" while a query stands,
  then "(p/n)" when the text pages. NO MATCHES
  only while a query stands with no matching
  line.
- Panel: `MuteListDetailHit.DetailFilter/
  DetailPrev/DetailNext`, `detailFilterQuery` +
  `detailPage` state. Matches drive the detail
  pages and PREV/NEXT bounds.
- Keyboard: `MUTE_DETAIL_FILTER` zero-rect,
  label FILTER, prompt TYPE TEXT, 63 cap,
  distinct from MUTE_LIST_FILTER. Second
  FILTER tap or blank DONE clears + page reset;
  status FILTER "q": N OF M. Page clamp written
  back in the pixels provider.
- Clear semantics: one query for one open
  entry — STANDS across the keyboard
  round-trip, detail paging, a failed unmute
  and a seed landing, and CLEARS on BACK to
  the list, a fresh entry open (the same entry
  starts whole), the entry leaving the set
  (unmute success or elsewhere — the pixels
  provider's fallback), the list's BACK, a
  fresh list open, chat-panel close incl. Exit
  VR and fresh login — so a query typed on one
  entry never narrows another's detail. All
  muteListOpen / muteListRowId assignment sites
  were surveyed.
- No new wire, no trunk change, so no SEAM entry
  is owed.

## Verification

ProbeHarness section 310 (10 checks, harness 3836
total; one older check re-pinned — the mute
detail layout gap probe at (0.5, 0.6) now lands
on the FILTER band, so it expects DetailFilter
and the gap probe moved to (0.1, 0.6)):
matching (blank identity, trimmed
case-insensitive, order kept, id never a
haystack); no match across a wrap boundary;
tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words);
labels count matches then page;
FILTER/PREV/NEXT band, no hit collisions;
zero-rect keyboard field distinct from
MUTE_LIST_FILTER; detail pages whole past the
old width clip incl. explicit breaks; filtered
lines page the matches, wrap unchanged; NO
MATCHES distinct from unfiltered and match;
FILTER lit, PREV dimmed on the first detail
page.
verify.sh exit 0, "M2 verify OK" (~24 min) on
run 2, all ten PASS, warnings pre-existing
(run 1 section 310 PASS; failures were four
unrelated connect flakes under load plus the
older gap probe since re-pinned).
Gate OK, remote tree == local tree
(914310d04c8104ce2e735b3d6185c8a9b481bc56),
patch_ref 200, head re-read fresh.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: next M6 piece next run's call, survey first —
the group powers views and script-question pick
stay passed over (filtering could hide a granted
bit). Still owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only if Joe
wants it.
