# M6 step 255 — page and filter an inventory-offer detail by its displayed wrapped lines

Landed Dec 11, 2026. Remote:
7f3a8bf5c09fc78af85c09bfd3734abd2ce62328.

## Why this step

Survey first: the inventory-offer detail's four
lines (FROM / ITEM / TYPE / STATUS) each clipped
to the detail area's width, so a long sender or
item name — the grid's own text, unbounded here
— lost its tail with no way to read it, unlike
the friend / lure / group-invite details, which
gained message filters, and steps 252–254, which
added detail filters. This step wraps the lines
whole, pages them in the detail area's free
height and gives them the member-detail
filter's shape (step 254) over the wrapped
lines. The group powers views and
script-question pick stay passed over (filtering
could hide a granted bit). No wire, no re-ask of
the grid; ACCEPT / DECLINE and BACK are
untouched.

## What landed

- Model in `VrOfferPanel.kt`:
  `offerDetailTextLines` (the four lines,
  unwrapped), `offerDetailLines` wraps each
  whole (explicit breaks wrap as breaks);
  `OFFER_DETAIL_MAX_LINES` 8;
  `offerDetailMaxChars` (the one width
  definition renderer and activity share, from
  the detail area, so counted lines are drawn
  lines), `offerDetailFilter` /
  `OfferDetailFilterTap` /
  `offerDetailFilterTap` /
  `offerDetailFilterApply` /
  `offerDetailFilterStatus`,
  `offerDetailPageCount` /
  `offerDetailPageLines`, `offerDetailLabel`,
  cap 63. Blank is the identity, order
  untouched; otherwise trimmed,
  case-insensitive substring of each displayed
  wrapped line alone, never concatenated — a
  phrase split across a wrap boundary does not
  match. The session / sender / item ids are
  not detail lines, never haystacks. The wrap
  never changes under a query.
- Geometry: FILTER / PREV / NEXT ride the band
  under the eight detail lines — y 280..312 at
  the default panel size, between the lines' end
  (y 272) and the ACCEPT / DECLINE row (y 320).
  FILTER x 404..524, PREV x 548..668, NEXT x
  692..812 (the member detail band's x
  geometry); the DETAIL label and counts capped
  left of FILTER. No collision with the lines,
  the answer row or BACK. Drawn/hit only while
  an offer stands; FILTER lit while a query
  stands, PREV / NEXT dimmed past either end.
  Label "DETAIL:", "(m/t)" while a query stands,
  then "(p/n)" when the text pages. NO MATCHES
  only while a query stands with no matching
  line.
- Panel: `OfferDetailHit.DetailFilter/
  DetailPrev/DetailNext`, `detailFilterQuery` +
  `detailPage` state. Matches drive the detail
  pages and PREV/NEXT bounds.
- Keyboard: `OFFER_DETAIL_FILTER` zero-rect,
  label FILTER, prompt TYPE TEXT, 63 cap,
  distinct from OFFER_LIST_FILTER. Second
  FILTER tap or blank DONE clears + page reset;
  status FILTER "q": N OF M. Page clamp written
  back in the pixels provider.
- Clear semantics: one query for one open
  offer — STANDS across the keyboard
  round-trip, detail paging and an answer
  landing, and CLEARS on BACK to the list, a
  fresh offer open (the same offer starts
  whole), the offer leaving the log (mute, cap,
  restore — the pixels provider's fallback),
  the list's BACK, a fresh list open,
  chat-panel close incl. Exit VR and fresh
  login — so a query typed on one offer never
  narrows another's detail. All offerOpen /
  offerSessionId assignment sites were surveyed.
- No new wire, no trunk change, so no SEAM entry
  is owed.

## Verification

ProbeHarness section 309 (10 checks, harness 3826
total; no older check re-pinned — the band sits
in free height and the older offer-detail hit
probes miss it): matching (blank identity,
trimmed case-insensitive, order kept); no match
across a wrap boundary; tap toggle + DONE apply
(trimmed, blank-clears, 63 cap, status words);
labels count matches then page;
FILTER/PREV/NEXT band, no hit collisions;
zero-rect keyboard field distinct from
OFFER_LIST_FILTER; detail pages whole past the
old width clip incl. explicit breaks; filtered
lines page the matches, wrap unchanged; NO
MATCHES distinct from unfiltered and match;
FILTER lit, PREV dimmed on the first detail
page.
verify.sh exit 0, "M2 verify OK" (~24 min) on
run 1, all ten PASS, warnings pre-existing.
Gate OK, remote tree == local tree
(6d7885e01cfe5e99972599067585dfe99b421f8b),
patch_ref 200, head re-read fresh.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: next M6 piece next run's call, survey first —
the group powers views and script-question pick
stay passed over (filtering could hide a granted
bit). Still owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only if Joe
wants it.
