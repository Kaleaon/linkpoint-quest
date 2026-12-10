# M6 step 222 — filter the group-roles list by name, title or members

Step 221 filtered the objects list; the
group-roles list already paged (nine rows a
page, step 70) but had no filter, so finding
one role meant paging through all of it.
FILTER lands mirroring step 220, adapted to
this panel's real geometry. No wire, no
re-fetch.

## What landed

- The band was NOT free here: CREATE ROLE held
  it full width and PREV / BACK / NEXT hold
  the footer. So the band splits into halves
  at its own height: FILTER the left half
  (x 0.0469, w 0.4297), CREATE ROLE the right
  half (x 0.5234, w 0.4297), both y 0.6641,
  h 0.0859, clear of the rows above and the
  footer below. FILTER lit while a query
  stands; CREATE ROLE keeps its can-create
  dimming, read off the grid total against
  `GROUP_MAX_ROLES`, never the filtered count.
  The rects ride `GroupRolesPanelLayout` and
  its own `hitAt` gains the Filter arm.
- One adaptation the brief did not foresee:
  the old full-width `createButton` was reused
  for EDIT POWERS (POWERS mode) and APPLY
  (POWERS_EDIT mode), and borrowed by the
  script-question panel's APPLY button — all
  dispatching through the same `hitAt`. So the
  old rect survives as `bandButton`, full
  width: POWERS / POWERS_EDIT render and the
  script-question APPLY use it unchanged, and
  in those modes both halves (Create and
  Filter arms together) mean the whole-band
  action, so no half is left dead and the
  query stands across the visit. In PICK mode
  the Filter arm is inert dead space, like
  Create already was. Non-LIST behaviour is
  preserved exactly.
- The pure-Kotlin model (`VrGroupRoles.kt`):
  `groupRolesFilter(rows, query)` — blank is
  the identity, order untouched; otherwise
  trimmed, case-insensitive substring of the
  role name OR the title OR the member count
  the row shows ("(N)"). Each haystack is
  checked alone, never concatenated, so a
  query cannot match across a boundary; "(12)"
  does not match "(120)" while a bare "12"
  matches both. The description, the powers
  and the role id are detail-only text, never
  haystacks. `groupRolesFilterTap` /
  `groupRolesFilterApply` (63 cap) /
  `groupRolesFilterStatus`
  (`FILTER "q": N OF M`), `rolesTitle`
  ("ROLES (m/t) (p/n)" filtered — matches
  against the listed list, keeping
  "OF <grid total>" when the listed list is
  partial, page after it; the step-70 shape
  kept unfiltered; the longest realistic form,
  "ROLES (255/255 OF 300) (29/29)", is 30
  characters, inside the title's 42-character
  clip at 1024 wide).
- The keyboard field is `GROUP_ROLES_FILTER` —
  zero form rect, own draft + cursor, label
  FILTER, distinct from `ROLE_CREATE_NAME`
  (step 74), `ROLE_NAME` (step 73) and
  `ROLE_TITLE` (step 75). Prompt
  "TYPE NAME, TITLE OR MEMBERS".
- The activity: filtered list drives page
  rows, page count, matched count and row
  dispatch; a second FILTER tap clears and a
  blank DONE clears the same way; the page
  resets to 0 on apply/clear and clamps
  (written back) against the live list; the
  query clears on open, BACK out of the list,
  panel close, fresh login, group-gone and
  group-leave fallbacks, and STANDS across a
  role-detail, powers, create, pick and
  powers-edit visit, so a filtered list is
  worked role by role. Empty match reads "NO
  MATCHES", never "NO ROLES YET", and
  "LOADING..." is unchanged while no list has
  arrived. No new wire, no trunk change, so
  no SEAM entry is owed.

## Verification

ProbeHarness section 276 (6 checks, harness
3539 total): filter matching (name / title /
shown member count, blank identity, trimmed
case-insensitive, "(12)" not matching "(120)",
description / powers / id never haystacks,
cross-boundary matches nothing, order kept);
tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); band
halves clear of the footer with FILTER /
centre-gap / CREATE ROLE hits and the
`bandButton` rect pinned, keyboard field zero
rect and FILTER label; filtered title counts
including the partial "OF <grid total>" form,
NO MATCHES distinct from NO ROLES YET and
from LOADING..., FILTER lit vs unlit;
filtered paging and row resolution walking
the matches (twenty roles, three pages
unfiltered, page clamp); a filtered row
opening its own role. The earlier step-74
CREATE geometry check and the powers-editor
band check were updated to the halved band,
and the CREATE render probe moved to the
right half. UNVERIFIED-ON-DEVICE until a real
Quest runs it.

Next: the group-roles list now filters and
pages. The group-titles picker (step 134)
pages already — nine rows a page, PREV /
BACK / NEXT footer, the band y 0.6641 wholly
free — but has no filter, so a full-width
FILTER fits the free band like the landmark
and teleport-history steps: the next
genuinely workable M6 piece. Still owed:
first run on a Quest; the Asset Blacklist,
per-account and persisted, only if Joe wants
it.
