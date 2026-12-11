# M6 step 246 — page and filter a role's description by its displayed wrapped lines

Landed Dec 11, 2026. Remote:
576d442ef9ba1e38e26aad73dc1ea5d65afc1b73.

## Why this step

Survey first: the role detail cut the role's
description (up to 254 characters) at two wrapped
lines with "...", inline after the label, and the
rest was unreachable — a long role description
simply could not be read in VR, the profile
ABOUT's defect (step 245). This step pages the
whole text and gives it the profile filter's shape
over the wrapped lines. The object inspect
description keeps its cut: 127 characters fits its
two lines at panel width. No wire, no re-fetch;
the edit fields are untouched.

## What landed

- Model in `VrGroupRoles.kt`: `roleDescriptionLines`
  now wraps whole (blank stays empty, the panel's
  dash); `roleDescriptionMaxChars` (the one width
  definition renderer and activity share, so
  counted lines are drawn lines),
  `roleDescriptionFilter` /
  `RoleDescriptionFilterTap` /
  `roleDescriptionFilterTap` /
  `roleDescriptionFilterApply` /
  `roleDescriptionFilterStatus`,
  `roleDescriptionPageCount` /
  `roleDescriptionPageLines`, `roleDescriptionLabel`,
  cap 63. Blank is the identity, order untouched;
  otherwise trimmed, case-insensitive substring of
  each displayed wrapped line alone, never
  concatenated — a phrase split across a wrap
  boundary does not match. The NAME / TITLE /
  MEMBERS rows are not description lines, never
  haystacks; the role and group ids never are
  either. The wrap never changes under a query.
- Geometry: every lower band is spoken for
  (RENAME / DELETE, DESCRIPTION / TITLE, POWERS,
  BACK, the status line), so FILTER / PREV / NEXT
  ride the DESCRIPTION label band itself — y
  104..132 at the default panel size, the label
  row between TITLE's end and the description
  lines' start, the details growing to six lines
  (NAME, TITLE, label, two description lines,
  MEMBERS on its own stable row). FILTER x
  404..524, PREV x 548..668, NEXT x 692..812 (the
  profile label band's x geometry, the composer's
  24 px gap), label and counts keeping x 48..380
  left of FILTER. Drawn only while a role stands;
  FILTER lit while a query stands, PREV / NEXT
  dimmed past either end. Label "DESCRIPTION:",
  "(m/t)" while a query stands, then "(p/n)" when
  the text pages. NO MATCHES only while a query
  stands with no matching line (a blank
  description included); a blank description
  unfiltered keeps its dash on the label row.
- Panel: `GroupRolesDetailHit.Filter/Prev/Next`,
  `descriptionFilterQuery` + `descriptionPage`
  state, hitAt gated on a role standing. Matches
  drive the description pages and PREV/NEXT
  bounds.
- Keyboard field `ROLE_DESCRIPTION_FILTER` in
  `LoginFormPixels.kt` (zero rect, label FILTER,
  excluded from formFields, own draft + cursor, 63
  cap, prompt "TYPE TEXT"), distinct from
  ROLE_DESCRIPTION (the description edit, step 75)
  and GROUP_ROLES_FILTER (the role list, step
  222), so filtering never edits and editing never
  narrows, and the list query stands across the
  detail visit untouched. Second FILTER tap or
  blank DONE clears, page resets to 0 on
  apply/clear; status `FILTER "q": N OF M` (0 OF 0
  with no role or a blank description).
- Activity: page clamp against the live matches
  writes back in the pixels provider. One query
  for one role's description: it STANDS across the
  keyboard round-trip, description paging, a
  powers / powers-editor visit, the edit keyboards
  and an applied edit, and a reply landing, and
  CLEARS on BACK to the list, a fresh role open
  (the same role reopened starts whole), the role
  leaving the store or being deleted, list BACK /
  a fresh list open, the group leaving, chat-panel
  close (incl. Exit VR), and fresh login — so a
  query typed on one role never narrows another's
  text.
- No new wire, no trunk change, so no SEAM entry
  is owed.

## Verification

ProbeHarness section 300 (10 checks, harness 3734
total): matching (blank identity, trimmed
case-insensitive, order kept); no match across a
wrap boundary; tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); labels count
matches then page; FILTER/PREV/NEXT label band,
no hit collisions, gated on a role; zero-rect
keyboard field; description pages whole past the
old two-line cut, blank stays empty; filtered
lines page the matches; NO MATCHES distinct from
unfiltered, match and blank; FILTER lit, PREV
dimmed on the first description page. The old
two-line-cap harness check was re-pinned
deliberately to the whole wrap. verify.sh exit 0,
"M2 verify OK" (~35 min), all ten PASS, warnings
pre-existing. Gate OK, remote tree == local tree
(a4f38264957f3fd93a27b56b5460a00c850fdb1f),
patch_ref 200, head re-read fresh.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: next M6 piece next run's call, survey first —
the group powers views and script-question pick
stay passed over (filtering could hide a granted
bit). Still owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only if Joe
wants it.
