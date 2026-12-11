# M6 step 251 — page and filter a notice composer preview by its displayed wrapped lines

Landed Dec 11, 2026. Remote:
f1256f12d000820d7eb189894e0a0955593300e1.

## Why this step

Survey first: the notice composer's preview cut
the packed notice (`subject|body`) at three
wrapped lines with "..." and the rest was
unreachable before sending — the last "..." cut
in the shell, kept when step 244 paged and
filtered the notice detail's body. A long draft
simply could not be read to its end in VR before
it went out. This step wraps the preview whole,
pages it under its label and gives it the
object-description filter's shape (step 250) over
the wrapped lines. The group powers views and
script-question pick stay passed over (filtering
could hide a granted bit). No wire, no re-fetch;
the draft, the attachment and the send are
untouched.

## What landed

- Model in `VrGroupNoticeSend.kt`:
  `noticePreviewLines` wraps the packed notice
  whole (both fields blank wraps to nothing — no
  preview, never a notice that says "|");
  `noticePreviewMaxChars` (the one width
  definition renderer and activity share, from
  the layout's preview area, so counted lines are
  drawn lines), `noticePreviewFilter` /
  `NoticePreviewFilterTap` /
  `noticePreviewFilterTap` /
  `noticePreviewFilterApply` /
  `noticePreviewFilterStatus`,
  `noticePreviewPageCount` /
  `noticePreviewPageLines`, `noticePreviewLabel`,
  cap 63. Blank is the identity, order untouched;
  otherwise trimmed, case-insensitive substring
  of each displayed wrapped line alone, never
  concatenated — a phrase split across a wrap
  boundary does not match. The group name and
  the attachment name are not preview lines,
  never haystacks. The wrap never changes under
  a query. The dead `noticeBodyLines` cut helper
  is removed; its last callers were this preview
  and the harness.
- Geometry: FILTER / PREV / NEXT ride the
  PREVIEW label band itself — y 224..252 at the
  default panel size, between the message box
  above and the preview lines below (two a page
  at y 252..308). FILTER x 404..524, PREV x
  548..668, NEXT x 692..812 (the role label
  band's x geometry), label and counts capped
  left of FILTER. No collision with the subject
  / message boxes, SEND / BACK or the ATTACH
  band. Drawn only while a preview stands (a
  draft, or a query over a blanked draft);
  FILTER lit while a query stands, PREV / NEXT
  dimmed past either end. Label "PREVIEW:",
  "(m/t)" while a query stands, then "(p/n)"
  when the text pages. NO MATCHES only while a
  query stands with no matching line (a blanked
  draft included); both fields blank unfiltered
  draws no preview at all.
- Panel: `GroupNoticeSendHit.Filter/Prev/Next`,
  `previewFilterQuery` + `previewPage` state,
  hitAt gated on a preview standing. Matches
  drive the preview pages and PREV/NEXT bounds.
- Keyboard field `NOTICE_PREVIEW_FILTER` in
  `LoginFormPixels.kt` (zero rect, label FILTER,
  excluded from formFields, own draft + cursor,
  63 cap, prompt "TYPE TEXT"), distinct from
  NOTICE_BODY_FILTER (the notice detail, step
  244) and NOTICE_SUBJECT / NOTICE_BODY (the
  composer drafts, step 61), so filtering a
  preview never touches a draft. Second FILTER
  tap or blank DONE clears, page resets to 0 on
  apply/clear; status `FILTER "q": N OF M` (0 OF
  0 with a blank draft).
- Activity: page clamp against the live matches
  writes back in the pixels provider. One query
  for the composer's draft: it STANDS and CLEARS
  with the draft itself — stands across the
  keyboard round-trips (subject, body and
  filter), preview paging, draft edits, the
  attachment-picker visit, BACK to the list,
  chat-panel close and Exit VR, and CLEARS on a
  successful send, the group leaving and fresh
  login — so a query typed on one notice never
  narrows another's preview. All draft-clear
  assignment sites were surveyed (five sites,
  each now clearing the filter too).
- No new wire, no trunk change, so no SEAM entry
  is owed.

## Verification

ProbeHarness section 305 (10 checks, harness 3786
total): matching (blank identity, trimmed
case-insensitive, order kept); no match across a
wrap boundary; tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); labels count
matches then page; FILTER/PREV/NEXT label band,
no hit collisions, gated on a preview; zero-rect
keyboard field distinct from NOTICE_BODY_FILTER,
NOTICE_SUBJECT and NOTICE_BODY; preview pages
whole past the old three-line cut incl. explicit
breaks, blank stays empty; filtered lines page
the matches, wrap unchanged; NO MATCHES distinct
from unfiltered, match and blank; FILTER lit,
PREV dimmed on the first preview page. Three
older checks were re-pinned deliberately from the
removed cut helper to the whole wrap. verify.sh
exit 0, "M2 verify OK" (~24 min) on run 2, all
ten PASS, warnings pre-existing (run 1 section
305 PASS, one unrelated connect flake: GetMesh
fallback when GetMesh2 is absent). Gate OK,
remote tree == local tree
(525c9f9d47ddcec387b25ee6e678434c0132a180),
patch_ref 200, head re-read fresh.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: next M6 piece next run's call, survey first —
the group powers views and script-question pick
stay passed over (filtering could hide a granted
bit). Still owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only if Joe
wants it.
