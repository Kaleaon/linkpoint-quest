# M6 step 212 — filter the inventory-offer list by sender, item, type or state

Steps 207–211 added filter + paging to the mute,
friends, membership, IM and group lists and step 211
closed claiming every list view filters. It did not:
the inventory-offer list still showed only its first
nine offers, though the log keeps twenty
(`OFFER_MAX_ENTRIES`), with no paging and no filter —
offers ten onward could not be opened from VR however
the wearer tapped. This step adds both halves of the
same shape: FILTER, narrowing the list already held,
and PREV/NEXT paging over the (filtered) rows. No
wire, no re-fetch. The friend-request and group-invite
lists are the same shape and remain — see below.

## What landed

- The FILTER / PREV / NEXT buttons in the free band
  between the rows (ending y 0.586) and the footer
  (y 0.7656), in thirds — the group list's geometry
  (y 0.625, h 0.1016, x 0.0469 / 0.3594 / 0.6719, w
  0.2812). The offer list's footer holds SAVE (step
  174, bottom-left of BACK) and BACK; the band sits
  clear above both, and the title keeps its centre for
  its count and page. FILTER draws lit while a query
  stands — the arms' lit shape — and PREV / NEXT dim
  past their end. The rects live on `OfferPanelLayout`
  but the shared `hitAt` does NOT cover them — it
  rides `ImPanelLayout.hitAt`, shared by the IM,
  group, friend, inventory and mute-list panels, whose
  `when` would need new arms — the activity checks
  the rects first, before `hitAt`, on the offer list
  only, the saveButton discipline. SAVE is untouched
  and still exports the whole log while a filter
  stands — the filter narrows the view, never the
  export — and its dim guard now reads the whole
  log's count, never the page, so a no-match filter
  never dims a SAVE that still has a log to save.
- The pure-Kotlin model (`VrOfferPanel.kt`):
  `offerFilter(offers, query)` — a blank query is the
  identity (whole list, `listedOffers`' order
  untouched); otherwise the query is trimmed and
  matched case-insensitively as a substring of the
  sender's display name OR the item's name (the row's
  own text, so a nameless offer matches the asset-type
  label the row shows in its place) OR the asset-type
  label ("Texture", "Object", … — every texture
  whoever sent it, named or not) OR the answer-state
  word (PENDING / ACCEPTED / DECLINED, the detail's
  STATUS word). Each haystack is checked alone, never
  concatenated, so a query cannot match across a
  boundary ("pyn pending" matches nothing). The state
  words are safe as substrings — none of PENDING /
  ACCEPTED / DECLINED sits inside another, unlike the
  IM/group lists' read/unread pair (steps 210/211),
  where any substring rule collides — so "pending"
  never matches an answered row nor "accepted" a
  declined one; a sender or item literally carrying
  one of those words matches on its own text, the
  same honesty every substring filter here carries.
  Order preserved. `offerFilterTap` gates the button:
  `OpenKeyboard` with no query standing, `Clear` with
  one — a second tap stands the filter down, the
  arms' toggle, so clearing never means backspacing a
  query away. `offerFilterApply` is what DONE
  applies: the draft trimmed and capped at 63 (the
  longest entry name); a blank DONE clears the same
  way the second tap does. `offerFilterStatus` names
  the query and the match count against the whole
  list (`FILTER "pending": 3 OF 20`). Paging rides
  the same model: `offerPageCount` / `offerPageRows`
  / `offerPageUp` / `offerPageDown`, nine rows a
  page, the group list's shape — the twenty-deep log
  pages three deep unfiltered.
- The keyboard field `OFFER_LIST_FILTER`
  (`LoginFormPixels.kt`): no form rect, opened from
  the offer-list view only, its own draft + cursor —
  the GROUP_LIST_FILTER wiring, never sharing state
  with any other view's filter.
- The activity: the filtered list drives the page
  rows, the page count, the listed count and —
  critically — row dispatch, so the row the wearer
  sees is the offer that opens. NEXT pages the
  matches, not the whole list behind the filter.
  Applying or clearing resets to page 0. The query
  clears on list open, on BACK out of the list, on
  panel close and on a fresh login. It STANDS across
  a detail visit — the membership/mute rule (steps
  207/209), deliberately not the IM/group one:
  answering happens in the detail, so the wearer
  works a filtered queue (every "pending" from one
  sender) offer by offer, BACK returning to the same
  narrowed list with its page clamped against the
  live log; an answer that drops its row out of a
  "pending" match never strands the page past the
  end.
- Honest standing indication: the panel state carries
  the query, the counts and the page; the title reads
  the count and page (`OFFERS (20) (2/3)`), matches
  against total while filtered (`OFFERS (3/20)`,
  `(0/20)` at zero), and an empty match reads
  "NO MATCHES" — never "NO OFFERS YET", which stays
  for a list with nobody in it. A narrowed list never
  reads as the whole offer log.
- No new wire, no trunk change, no SEAM entry owed.

## What is NOT here

- No editing a standing query in place: a second
  FILTER tap clears, then a fresh query is typed. The
  toggle is the arms' idiom; prefill-and-edit is a
  later call if clearing to retype proves annoying on
  device.
- No filter on the friend-request list or the
  group-invite list — the same first-nine shape lives
  in both, and the same shape would fit each if it
  runs long in practice. They are the named remainder
  of the filter shape; step 211's "every list view
  now filters" was wrong about all three of these.
- The Asset Blacklist, per-account and persisted, only
  if Joe wants it (step-150 doc).

## Verification

Harness section 266 (6 checks, 3479 total; `verify.sh`
one run, exit 0, "M2 verify OK", all six section-266
PASS lines in the output): the filter table (blank/
whitespace identity, sender substring, trimmed +
case-insensitive, item name, asset-type label named
and nameless, the three state words each matching
only its own rows, a cross-boundary query matching
nothing, no-match empty, order kept); the tap toggle
and DONE apply (trim, blank-clears, 63 cap, status
words); the band rects in the free thirds clear of
the rows and the SAVE/BACK footer with the shared
`hitAt` gaining no arm (band centres, the SAVE rect
still misses it, BACK and rows unmoved), with the
keyboard field's zero rect and FILTER label; the
filtered title counts, NO MATCHES distinct from
NO OFFERS YET, FILTER lit vs unlit rendering;
filtered paging and row resolution walking the
matches (twenty offers, three pages unfiltered); a
filtered row opening its own offer exactly as
unfiltered, and answering dropping it from a
"pending" match. UNVERIFIED-ON-DEVICE until a real
Quest runs it.

Next: the friend-request and group-invite lists are
the same first-nine shape — filter + paging for each,
in some order, is the named remainder. Still owed:
first run on a Quest.

Update (step 213, docs/M6-FRIEND-FILTER.md): the
friend-request half landed — filter + paging, the
same shape. The group-invite list is the remaining
remainder.
