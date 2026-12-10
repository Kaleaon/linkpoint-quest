# M6 step 214 — filter the group-invite list by group, inviter, message or state

Step 213 named the remainder: the group-invite list
was the last first-nine shape. The list showed only
its first nine invitations, though the log keeps
twenty (`GROUP_INVITE_MAX_ENTRIES`), with no paging
and no filter — invitations ten onward could not be
opened from VR. FILTER + PREV/NEXT paging land
together, mirroring step 213. No wire, no re-fetch.

## What landed

- FILTER / PREV / NEXT in the free band between the
  rows (ending y 0.586) and the footer (y 0.7656),
  in thirds — the friend-request list's geometry
  (y 0.625, h 0.1016, x 0.0469 / 0.3594 / 0.6719, w
  0.2812). The footer holds SAVE (step 174,
  bottom-left of BACK) and BACK; the band sits clear
  above both. FILTER lit while a query stands, PREV /
  NEXT dimmed past their end. Rects ride
  `GroupInvitePanelLayout`; the shared `hitAt` gains
  no arm — the activity checks them first, before
  `hitAt`, on the group-invite list only, the
  saveButton discipline. SAVE still exports the whole
  log while a filter stands; its dim guard reads the
  whole log's count, never the page.
- The pure-Kotlin model (`VrGroupInvitePanel.kt`):
  `groupInviteFilter(invites, query, groupNames)` —
  blank is the identity, order untouched; otherwise
  trimmed, case-insensitive substring of the resolved
  group name (step 52's lookup — an unresolved group
  has no name haystack, never a UUID) OR the inviter
  display name (`fromName`) OR the invitation message
  (`text`, blank when the grid sent none — a blank
  message matches no non-blank query) OR the
  answer-state word (PENDING / ACCEPTED / DECLINED,
  the detail's STATUS word). Each haystack checked
  alone, so cross-boundary queries match nothing. The
  state words are safe substrings — none sits inside
  another, unlike read/unread (steps 210/211).
  `groupInviteFilterTap` / `groupInviteFilterApply`
  (63 cap) / `groupInviteFilterStatus`
  (`FILTER "q": N OF M`), `groupInvitePageCount/Rows/
  Up/Down` (nine a page; the twenty-deep log pages
  three deep unfiltered), `groupInviteTitle`
  ("GROUP INVITES (m/t) (p/n)" filtered).
- The keyboard field is `GROUP_INVITE_FILTER` —
  distinct from `GROUP_LIST_FILTER` (step 211, the
  group session list) and `GROUP_INVITE_NAME`
  (invite sending); none share state. Zero form rect,
  own draft + cursor, label FILTER. Prompt "TYPE
  GROUP, NAME, MESSAGE OR STATE".
- The activity: filtered list drives page rows, page
  count, listed count and row dispatch; second
  FILTER tap or blank DONE clears, page resets to 0
  on apply/clear; query clears on open, BACK out of
  the list, panel close and fresh login, and STANDS
  across a detail visit (the offer/friend rule,
  steps 212/213 — answering happens in the detail,
  so a filtered queue is worked invitation by
  invitation, page clamped; answering drops the row
  out of a "pending" match). Opening the list now
  asks the group-profile lookup for every invitation
  in the log, not just the first nine (was
  `take(9)`): paging and the group-name haystack
  reach every row, and the lookup dedups.
- Title carries matches against total while filtered
  (`GROUP INVITES (3/20)`, `(0/20)` at zero); an
  empty match reads "NO MATCHES", never "NO GROUP
  INVITES YET".
- No new wire, no trunk change, no SEAM entry owed.

## What is NOT here

- No editing a standing query in place: a second
  FILTER tap clears, then a fresh query is typed
  (the arms' idiom, as every filter step).
- No filter by fee or role: the haystacks are what
  the rows and detail name — group, inviter, message,
  state.
- The Asset Blacklist, per-account and persisted,
  only if Joe wants it (step-150 doc).

## Verification

Harness section 268 (6 checks, 3491 total;
`verify.sh` one run, exit 0, "M2 verify OK"): the
filter table (blank/whitespace identity, resolved
group name, unresolved group matching no name query,
inviter, trimmed + case-insensitive message,
blank-message inviter-only, the three state words
each matching only its own rows, cross-boundary
empty, no-match empty, order kept); tap toggle and
DONE apply (trim, blank-clears, 63 cap, status
words); band rects in the free thirds clear of rows
and SAVE/BACK footer with shared `hitAt` gaining no
arm, keyboard field zero rect and FILTER label;
filtered title counts, NO MATCHES distinct from NO
GROUP INVITES YET, FILTER lit vs unlit; filtered
paging and row resolution walking the matches
(twenty invitations, three pages unfiltered); a
filtered row opening its own invitation, answering
dropping it from a "pending" match.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: every first-nine list now filters and pages;
the landmark picker, which already paged but had no
filter, landed as step 215
(docs/M6-LANDMARK-FILTER.md). Still owed: first run
on a Quest.
