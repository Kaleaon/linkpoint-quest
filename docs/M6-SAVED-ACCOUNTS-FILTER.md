# M6 step 258 — filter the saved accounts by their displayed rows

Landed Dec 11, 2026. Remote:
9aa16c7e3743268494bb85b06978a2b944c81e4a.

## Why this step

Survey first: every other list already filters, every
detail with a body already pages and filters it, and
the group powers views and script-question pick stay
passed over (filtering could hide a granted bit /
script-question semantics). The saved-accounts picker
(steps 165/166) was the last list with no filter:
five accounts fit the nine rows, so there is no page
to walk, but a row clips to the list area — a long
avatar name hides the grid tail of its own row, and
finding one account meant reading clipped prefixes.
The FILTER band between the rows and the footer was
free. This step gives the picker the role pickers'
filter shape (step 257) over its displayed rows. No
wire, no re-read of the store; row fill, FORGET,
BACK and the five-account cap are untouched.

## What landed

- Model in `VrSavedAccountsPanel.kt`:
  `savedAccountsFilter` / `SavedAccountsFilterTap` /
  `savedAccountsFilterTap` /
  `savedAccountsFilterApply` /
  `savedAccountsFilterStatus` /
  `savedAccountsTitle`, cap 63. Blank is the
  identity, order untouched; otherwise trimmed,
  case-insensitive substring of each displayed
  haystack alone, never concatenated: the avatar
  name, the "@" the row shows, the grid, and — only
  while the forget arm holds the account pending —
  "(FORGET?)", so "forget" narrows to the account
  awaiting its confirming tap. Nothing beyond the
  displayed row is stored, so nothing else is a
  haystack; the password is never saved and never
  matches. An account forgotten under a standing
  query leaves the matches the same way.
- Geometry: FILTER draws at the list layout's own
  rect, the left third of the free band between the
  rows and the footer, so the hand finds it where
  the other lists' FILTER already lives; the band's
  other thirds stay empty (no page to walk — five
  accounts fit the nine rows, so there is no page
  clamp to write back). Lit while a query stands.
  The title counts matches against the whole saved
  list — "SAVED ACCOUNTS (m/t)" — only under a
  query. NO MATCHES only while a query stands; an
  empty list unfiltered keeps NO SAVED ACCOUNTS YET.
- Panel: `filterQuery` + `matchedCount` +
  `totalCount` state. Matches drive the rows; row
  taps resolve against the filtered rows, never the
  whole list.
- Keyboard: `SAVED_ACCOUNTS_FILTER` zero-rect,
  label FILTER, prompt TYPE TEXT, 63 cap, distinct
  from ROLE_PICKER_FILTER (step 257) and
  GROUP_MEMBERS_FILTER (step 220). Second FILTER
  tap or blank DONE clears; status FILTER "q": N
  OF M against the whole saved list.
- Clear semantics: one query for one open picker —
  STANDS across the keyboard round-trip, the forget
  arm's latch / pending tap / confirm (the list
  shrinks under it) and a BACK that only clears the
  pending mark, and CLEARS on BACK closing the
  picker, a row fill closing it, a fresh picker
  open, Exit VR, a fresh panel and fresh login — so
  a query typed on one open never narrows the next.
  All accountsOpen assignment sites were surveyed.
- No new wire, no trunk change, so no SEAM entry
  is owed.

## Verification

ProbeHarness section 312 (10 checks, harness 3856
total; no older check re-pinned): matching (blank
identity, trimmed case-insensitive, order kept,
name/grid/@ haystacks); "(FORGET?)" matches only
the pending account, never across a haystack
boundary; tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); title counts
matches against the whole list only under a query;
FILTER band is the list rect, no hit collisions;
SAVED_ACCOUNTS_FILTER zero-rect, distinct from
ROLE_PICKER_FILTER and GROUP_MEMBERS_FILTER;
filtered rows resolve against the matches, order
unchanged, cap fits the rows; NO MATCHES distinct
from empty and match; FILTER lit under a query;
pending mark renders only on the pending row under
a query.
verify.sh exit 0, "M2 verify OK" (~24 min) one run,
all ten PASS, warnings pre-existing.
Gate OK, remote tree == local tree
(417f4a23df5deb677e5dba3a05d2bdb60286ab36),
patch_ref 200, head re-read fresh.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: next M6 piece next run's call, survey first —
the group powers views and script-question pick
stay passed over (filtering could hide a granted
bit). Still owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only if Joe
wants it.
