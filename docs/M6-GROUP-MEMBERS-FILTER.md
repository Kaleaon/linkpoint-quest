# M6 step 220 — filter the group-members list by name, title or status

Step 219 filtered the group-notices list; the
group-members list already paged (nine rows a
page, step 66, up to 255 members over UDP and
the whole list over the caps path) but had no
filter, so finding one member meant paging
through all of it. FILTER lands mirroring step
219, adapted to this panel's real geometry. No
wire, no re-fetch.

## What landed

- The band was NOT free here: INVITE held it
  full width (step 151) and PREV / BACK / NEXT
  hold the footer. So the band splits into
  halves at its own height: FILTER left
  (x 0.0469, w 0.4297), INVITE right
  (x 0.5234, w 0.4297), both y 0.6641,
  h 0.0859, clear of the rows above (ending
  y 0.586), the footer below (y 0.7656), and
  the status line at y 0.935. Neither button
  is broken; INVITE just narrows. FILTER lit
  while a query stands, INVITE lit while the
  invite flow is live. The rects ride
  `GroupMembersPanelLayout` and its own `hitAt`
  gains the Filter arm; the role pickers share
  that hit test, so FILTER is inert there,
  exactly like INVITE — the query stands across
  a picker visit.
- The pure-Kotlin model
  (`VrGroupMembersPanel.kt`):
  `groupMembersFilter(members, query)` — blank
  is the identity, the grid's order untouched;
  otherwise trimmed, case-insensitive substring
  of the display name OR the group title OR the
  status mark the row shows ("Online",
  "Offline", or "last seen <date>" — so
  "2026-12" narrows to when they were last
  seen). Each haystack is checked alone, never
  concatenated, so a query cannot match across
  a boundary. The state words are safe: no one
  of "Online" / "Offline" / "last seen" is a
  substring of another, so "online" never
  matches an offline member. The owner flag
  and the contribution are detail-only, never
  row text, so neither is a haystack; the
  member id never is either.
  `groupMembersFilterTap` /
  `groupMembersFilterApply` (63 cap) /
  `groupMembersFilterStatus`
  (`FILTER "q": N OF M`), `membersTitle`
  ("MEMBERS (m/t) (p/n)" filtered — matches
  against the listed list, keeping "OF
  <grid total>" after it when the list is
  partial, so a filtered partial list still
  never reads as the whole group; the step-66
  shape kept unfiltered; the longest realistic
  form, "MEMBERS (255/255 OF 300) (29/29)", is
  32 characters, inside the title's
  42-character clip at 1024 wide). Paging
  reuses `membersPageCount/Rows`.
- The keyboard field is `GROUP_MEMBERS_FILTER`
  — zero form rect, own draft + cursor, label
  FILTER, distinct from `GROUP_INVITE_NAME`
  (step 151, the invitee name). Prompt
  "TYPE NAME, TITLE OR STATUS".
- The activity: filtered list drives page rows,
  page count and row dispatch; a second FILTER
  tap clears and a blank DONE clears the same
  way; the page resets to 0 on apply/clear and
  clamps (written back) against the live list;
  the query clears on open, BACK out of the
  list, panel close, fresh login and the group
  leaving, and STANDS across a member-detail
  visit, the role picker and an invite visit,
  so a filtered list is worked member by
  member. Empty match reads "NO MATCHES",
  never "NO MEMBERS YET" (and "LOADING..."
  still wins while the reply is out). No new
  wire, no trunk change, so no SEAM entry is
  owed.

## Verification

ProbeHarness section 274 (6 checks, harness
3527 total): filter matching (name / title /
status mark, blank identity, trimmed
case-insensitive, state words each matching
only their own members, owner flag /
contribution / id never haystacks,
cross-boundary matches nothing, order kept);
tap toggle + DONE apply (trimmed, blank-clears,
63 cap, status words); band halves clear of the
footer with FILTER / INVITE / gap / PREV /
BACK / NEXT / row hits, keyboard field zero
rect and FILTER label; filtered title counts
(including the partial-list OF form), NO
MATCHES distinct from NO MEMBERS YET, FILTER
lit vs unlit; filtered paging and row
resolution walking the matches (twenty members,
three pages unfiltered, page clamp); a filtered
row opening its own member. The step-151 INVITE
geometry check was updated to the halved band.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: the group-members list now filters and
pages. The objects list pages already (nine
rows a page, up to 300 rows, counts header in
the band, SEARCH in the title row,
PREV / BACK / NEXT footer) but has no filter —
the next genuinely workable M6 piece. Still
owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only if
Joe wants it.
