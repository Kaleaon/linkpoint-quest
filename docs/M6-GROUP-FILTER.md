# M6 step 211 — filter the group session list by name or latest line

Step 210's named remainder: the IM thread list filters
and pages now, but the group session list — the same
first-nine shape — still showed only its first nine
sessions at all, with no paging, so session ten onward
could not be opened from VR however the wearer tapped.
This step adds both halves of the same shape: FILTER,
narrowing the list already held, and PREV/NEXT paging
over the (filtered) rows. No wire, no re-fetch. With
this, every list view in the viewer filters.
(Correction, step 212: it did not — the
inventory-offer list, the friend-request list and
the group-invite list were still first-nine-only.
Offers landed as step 212, docs/M6-OFFER-FILTER.md;
the other two remain.)

## What landed

- The FILTER / PREV / NEXT buttons in the free band
  between the rows (ending y 0.586) and the footer
  (y 0.7656), in thirds — the IM list's geometry
  (y 0.625, h 0.1016, x 0.0469 / 0.3594 / 0.6719, w
  0.2812). The session list's footer holds INVITES /
  BACK / MEMBERSHIP and its title row is free, but the
  band thirds keep the one geometry every filter
  already uses, and the title keeps its centre for its
  count and page. FILTER draws lit while a query
  stands — the arms' lit shape — and PREV / NEXT dim
  past their end. The rects live on `GroupPanelLayout`
  but the shared `hitAt` does NOT cover them — it
  rides `ImPanelLayout.hitAt`, shared by the IM,
  offer, friend, inventory and mute-list panels, whose
  `when` would need new arms — the activity checks
  the rects first, before `hitAt`, on the session
  list only, the `invitesButton` discipline.
- The pure-Kotlin model (`VrGroupPanel.kt`):
  `groupSessionFilter(sessions, query)` — a blank
  query is the identity (whole list,
  `listedSessions`' order untouched); otherwise the
  query is trimmed and matched case-insensitively as a
  substring of the group's display name OR the latest
  line's text, the row's preview — find a conversation
  by what was last said in it, ours or theirs; an
  empty session matches its name alone, and an unnamed
  session matches the "Group chat" label the row
  actually shows. The unread state is deliberately NOT
  a filter word, the IM list's rule: "read" is a
  substring of "unread", so any substring rule over
  those two words matches read rows for an "unread"
  query or the reverse — the name/preview pair has no
  such collision, and the unread count already draws
  bright on the row. Order preserved.
  `groupSessionFilterTap` gates the button:
  `OpenKeyboard` with no query standing, `Clear` with
  one — a second tap stands the filter down, the
  arms' toggle, so clearing never means backspacing a
  query away. `groupSessionFilterApply` is what DONE
  applies: the draft trimmed and capped at 63 (the
  longest entry name); a blank DONE clears the same
  way the second tap does. `groupSessionFilterStatus`
  names the query and the match count against the
  whole list (`FILTER "door": 3 OF 40`). Paging rides
  the same model: `groupSessionPageCount` /
  `groupSessionPageRows` / `groupSessionPageUp` /
  `groupSessionPageDown`, nine rows a page, the IM
  list's shape. The panel state's list page is
  `listPage`, named apart from the session view's
  scrollback `page` (step 157) — the two pages never
  share a value.
- The keyboard field `GROUP_LIST_FILTER`
  (`LoginFormPixels.kt`): no form rect, opened from
  the session-list view only, its own draft + cursor —
  the IM_LIST_FILTER wiring, never sharing state with
  the IM-list filter or with GROUP (the reply
  composer).
- The activity: the filtered list drives the page
  rows, the page count, the listed count and —
  critically — row dispatch, so the row the wearer
  sees is the session that opens. NEXT pages the
  matches, not the whole list behind the filter.
  Applying or clearing resets to page 0. The query
  clears on list open, on BACK out of the list, on a
  row opening a session (the IM rule — BACK from the
  session returns to the whole list, never a narrowed
  one), on panel close and on a fresh login; it
  stands across an INVITES or MEMBERSHIP visit — both
  are sub-views of this list, the returned-to list
  narrowed the same way with its page clamped against
  the live log.
- Honest standing indication: the panel state carries
  the query, the counts and the page; the title reads
  the count and page (`GROUPS (40) (2/5)`), matches
  against total while filtered (`GROUPS (3/40)`,
  `(0/40)` at zero), and an empty match reads
  "NO MATCHES" — never "NO GROUPS YET", which stays
  for a list with nobody in it. A narrowed list never
  reads as the whole session list.
- No new wire, no trunk change, no SEAM entry owed.

## What is NOT here

- No editing a standing query in place: a second
  FILTER tap clears, then a fresh query is typed. The
  toggle is the arms' idiom; prefill-and-edit is a
  later call if clearing to retype proves annoying on
  device.
- No unread/read filter word — see above: the two
  words collide as substrings, so the state stays a
  brightness signal on the row, not a query term. An
  exact-word state term is a later call if finding
  unread sessions in a long list proves painful on
  device.
- The Asset Blacklist, per-account and persisted, only
  if Joe wants it (step-150 doc).

## Verification

Harness section 265 (6 checks, 3473 total; `verify.sh`
one run, exit 0, "M2 verify OK", all six section-265
PASS lines in the output): the filter table (blank/
whitespace identity, name substring, trimmed +
case-insensitive, latest-line matches ours and
theirs, an empty session by name alone, an unnamed
session by its "Group chat" label, "unread" and
"read" matching nothing, no-match empty, order
kept); the tap toggle and DONE apply (trim,
blank-clears, 63 cap, status words); the band rects
in the free thirds clear of the rows and footer with
the shared `hitAt` gaining no arm (band centres, the
INVITES rect and the MEMBERSHIP rect still miss it,
BACK and rows unmoved), with the keyboard field's
zero rect and FILTER label; the filtered title
counts, NO MATCHES distinct from NO GROUPS YET,
FILTER lit vs unlit rendering; filtered paging and
row resolution walking the matches; a filtered row
opening its own session exactly as unfiltered.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: unlisted — every list view now filters; the
next genuinely workable M6 piece is the next run's
call. Still owed: first run on a Quest. (Step 212
found the offer, friend-request and group-invite
lists still unfiltered; offers landed there.)
