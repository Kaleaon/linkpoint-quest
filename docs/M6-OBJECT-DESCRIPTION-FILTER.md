# M6 step 250 — page and filter an object description by its displayed wrapped lines

Landed Dec 11, 2026. Remote:
0140ccc6dc80eac2ca362a4f70d1302488d51c28.

## Why this step

Survey first: the object inspect panel cut the
object's description at two wrapped lines with
"...", and the rest was unreachable. Earlier runs
kept the cut claiming 127 characters fits two
lines at panel width — false once the text carries
explicit line breaks or short lines, which wrap
past two lines well inside the cap, the same
defect step 249 fixed for the textbox dialog.
This was the last two-line "..." cut. This step
pages the whole text and gives it the role
description filter's shape (step 246) over the
wrapped lines. No wire, no re-fetch; the inspect
rows and actions are untouched.

## What landed

- Model in `VrObjectInspect.kt`:
  `objectInspectDescriptionLines` now wraps whole
  (blank stays empty, the panel's dash);
  `objectDescriptionMaxChars` (the one width
  definition renderer and activity share, from the
  layout's description area, so counted lines are
  drawn lines), `objectDescriptionFilter` /
  `ObjectDescriptionFilterTap` /
  `objectDescriptionFilterTap` /
  `objectDescriptionFilterApply` /
  `objectDescriptionFilterStatus`,
  `objectDescriptionPageCount` /
  `objectDescriptionPageLines`,
  `objectDescriptionLabel`, cap 63. Blank is the
  identity, order untouched; otherwise trimmed,
  case-insensitive substring of each displayed
  wrapped line alone, never concatenated — a
  phrase split across a wrap boundary does not
  match. The NAME / OWNER / GROUP / PERMS / SALE
  rows are not description lines, never haystacks;
  the object and owner ids never are either. The
  wrap never changes under a query.
- Geometry: FILTER / PREV / NEXT ride the
  DESCRIPTION label band itself — y 80..108 at
  the default panel size, between the NAME row
  above and the description lines below. FILTER x
  404..524, PREV x 548..668, NEXT x 692..812 (the
  role label band's x geometry), label and counts
  capped left of FILTER. No collision with the
  BACK / REFRESH / BUY / TAKE / PAY bands. Drawn
  only while an entry stands; FILTER lit while a
  query stands, PREV / NEXT dimmed past either
  end. Label "DESCRIPTION:", "(m/t)" while a
  query stands, then "(p/n)" when the text pages.
  NO MATCHES only while a query stands with no
  matching line (a blank description included); a
  blank description unfiltered keeps its dash on
  the label row.
- Panel: `ObjectInspectPanelHit.Filter/Prev/Next`,
  `descriptionFilterQuery` + `descriptionPage`
  state, hitAt gated on an entry standing.
  Matches drive the description pages and
  PREV/NEXT bounds.
- Keyboard field `OBJECT_DESCRIPTION_FILTER` in
  `LoginFormPixels.kt` (zero rect, label FILTER,
  excluded from formFields, own draft + cursor, 63
  cap, prompt "TYPE TEXT"), distinct from
  OBJECTS_FILTER (the nearby-objects list) and
  TASK_CONTENTS_FILTER, so filtering a description
  never narrows a list. Second FILTER tap or
  blank DONE clears, page resets to 0 on
  apply/clear; status `FILTER "q": N OF M` (0 OF 0
  with no entry or a blank description).
- Activity: page clamp against the live matches
  writes back in the pixels provider. One query
  for one inspected object: it STANDS across the
  keyboard round-trip, description paging, a
  refresh landing, and contents / pay sub-view
  visits, and CLEARS on BACK, a fresh inspect open
  (the same object reopened starts whole), the
  entry leaving, chat-panel close (incl. Exit VR),
  and fresh login — so a query typed on one object
  never narrows another's text. All inspect-open
  assignment sites were surveyed; the contents
  sub-view's open/close is deliberately not a
  clear site.
- No new wire, no trunk change, so no SEAM entry
  is owed.

## Verification

ProbeHarness section 304 (10 checks, harness 3776
total): matching (blank identity, trimmed
case-insensitive, order kept); no match across a
wrap boundary; tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); labels count
matches then page; FILTER/PREV/NEXT label band,
no hit collisions, gated on an entry; zero-rect
keyboard field distinct from OBJECTS_FILTER and
TASK_CONTENTS_FILTER; description pages whole
past the old two-line cut incl. explicit breaks,
blank stays empty; filtered lines page the
matches, wrap unchanged; NO MATCHES distinct
from unfiltered, match and blank; FILTER lit,
PREV dimmed on the first description page. The
old two-line-cap harness check was re-pinned
deliberately to the whole wrap. verify.sh exit 0,
"M2 verify OK" (~23 min), all ten PASS, warnings
pre-existing. Gate OK, remote tree == local tree
(9c23c0b02caa4db5494bf62305797c5e0450ac15),
patch_ref 200, head re-read fresh.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: next M6 piece next run's call, survey first —
the group powers views and script-question pick
stay passed over (filtering could hide a granted
bit). Still owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only if Joe
wants it.
