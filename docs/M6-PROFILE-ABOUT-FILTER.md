# M6 step 245 — page and filter a profile's ABOUT text by its displayed wrapped lines

Landed Dec 11, 2026. Remote:
c8f47f2ec5984f8c79b003e7f42e56d187e48cc5.

## Why this step

Survey first: the profile view cut both tabs' about
text at four wrapped lines with "..." and the rest
was unreachable — a long profile or first-life
about simply could not be read in VR, the notice
body's defect (step 244). This step pages the whole
text and gives it the notice filter's shape over
the wrapped lines. No wire, no re-fetch; the edit
fields are untouched.

## What landed

- Model in `VrProfile.kt`: `profileAboutLines` now
  wraps whole (blank stays empty, the panel's dash);
  `profileAboutMaxChars` (the one width definition
  renderer and activity share, so counted lines are
  drawn lines), `profileAboutFilter` /
  `ProfileAboutFilterTap` / `profileAboutFilterTap`
  / `profileAboutFilterApply` /
  `profileAboutFilterStatus`, `profileAboutPageCount`
  / `profileAboutPageLines`, `profileAboutLabel`,
  cap 63. Blank is the identity, order untouched;
  otherwise trimmed, case-insensitive substring of
  each displayed wrapped line alone, never
  concatenated — a phrase split across a wrap
  boundary does not match. The NAME / BORN /
  PARTNER / URL rows are not about lines, never
  haystacks. The wrap never changes under a query.
  Both tabs ride it: profile about and first-life
  about wrap, page and filter alike.
- Geometry: the title row's ends are taken (1ST
  LIFE top-left, the picture box top-right) and
  every lower band is spoken for (composer
  quarters, PUBLISH / BACK / MATURE, the edit band,
  the status line), so FILTER / PREV / NEXT ride
  the ABOUT label band itself — y 144..176 at the
  default panel size, exactly between the PARTNER
  row's end and the about lines' start. FILTER x
  404..524, PREV x 548..668, NEXT x 692..812 (the
  composer's 24 px gap; NEXT 12 px clear of the
  picture box), label and counts keeping x 48..380
  left of FILTER. Drawn only while a record stands;
  FILTER lit while a query stands, PREV / NEXT
  dimmed past either end. Label "ABOUT:" /
  "1ST LIFE:", "(m/t)" while a query stands, then
  "(p/n)" when the text pages. NO MATCHES only
  while a query stands with no matching line (a
  blank about included); a blank about unfiltered
  keeps its dash, LOADING... while no record.
- Panel: `ProfilePanelHit.Filter/Prev/Next`,
  `aboutFilterQuery` + `aboutPage` state. Matches
  drive the about pages and PREV/NEXT bounds.
- Keyboard field `PROFILE_ABOUT_FILTER` in
  `LoginFormPixels.kt` (zero rect, label FILTER,
  excluded from formFields, own draft + cursor, 63
  cap, prompt "TYPE TEXT"), distinct from
  PROFILE_ABOUT (the own-about edit, step 86) and
  FIRST_LIFE_ABOUT (step 98). Second FILTER tap or
  blank DONE clears, page resets to 0 on
  apply/clear; status `FILTER "q": N OF M` (0 OF 0
  with no record or a blank about).
- Activity: page clamp against the live matches
  writes back in the pixels provider. One shared
  query for one profile's one tab: it STANDS across
  the keyboard round-trip, about paging and a
  refresh landing, and CLEARS on a tab flip, BACK,
  a fresh profile open (incl. the partner jump),
  chat-panel close (incl. Exit VR), and fresh
  login — so a query typed on one tab or profile
  never narrows another's text.
- No new wire, no trunk change, so no SEAM entry is
  owed.

## Verification

ProbeHarness section 299 (10 checks, harness 3724
total): matching (blank identity, trimmed
case-insensitive, order kept); no match across a
wrap boundary; tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); labels count
matches then page, per tab; FILTER/PREV/NEXT label
band, no hit collisions, gated on a record;
zero-rect keyboard field; about pages whole past
the old four-line cut, blank stays empty; filtered
lines page the matches; NO MATCHES distinct from
unfiltered, match, blank and loading; FILTER lit,
PREV dimmed on the first about page. The old
four-line-cap harness check was re-pinned
deliberately to the whole wrap. verify.sh exit 0,
"M2 verify OK" (~15 min), all ten PASS, warnings
pre-existing. Gate OK, remote tree == local tree
(a2a5f81d6567c49e17df3cf1965949b4df2766f3),
patch_ref 200, head re-read fresh.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: next M6 piece next run's call, survey first —
the group powers views and script-question pick
stay passed over (filtering could hide a granted
bit). Still owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only if Joe
wants it.
