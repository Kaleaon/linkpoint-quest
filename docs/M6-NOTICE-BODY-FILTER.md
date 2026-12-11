# M6 step 244 — page and filter a group notice's body by its displayed wrapped lines

Landed Dec 11, 2026. Remote:
81de6f2ad5dff388ae9d1e3aac9be865a8d1222f.

## Why this step

Survey first: every paged list already filters
except the group powers views and the
script-question pick, both passed over — filtering
could hide a granted bit, and those views' rule is
never a blind tap. The notice detail instead cut
its body at five wrapped lines with "..." and the
rest was unreachable: a long notice simply could
not be read in VR. This step pages the whole body
and gives it the dialog filter (step 243), the
readers' shape (steps 238/239) over the wrapped
lines. No wire, no re-fetch, the attachment answer
untouched; the composer preview keeps its cut.

## What landed

- Model in `VrGroupNoticesPanel.kt`:
  `noticeBodyWrapped` (whole wrap; a blank body
  reads as one "-" line), `noticeBodyMaxChars`
  (the one width definition renderer and activity
  share, so counted lines are drawn lines),
  `noticeBodyFilter` / `NoticeBodyFilterTap` /
  `noticeBodyFilterTap` / `noticeBodyFilterApply` /
  `noticeBodyFilterStatus`, `noticeBodyPageCount` /
  `noticeBodyPageLines`, `noticeBodyTitle` /
  `noticeBodyFilterTitle`, cap 63. Blank is the
  identity, order untouched; otherwise trimmed,
  case-insensitive substring of each displayed
  wrapped line alone, never concatenated — a phrase
  split across a wrap boundary does not match. The
  SUBJECT / FROM / DATE / ATTACHMENT header lines
  are not body lines, never haystacks. The wrap
  never changes under a query.
- Geometry: FILTER top-left (x 0.0469, y 0.0234,
  w 0.1172, h 0.0625 — the dialog filter's rect;
  the title centres short), lit while a query
  stands, drawn only over an open notice. PREV /
  NEXT reuse the list footer's rects, free in the
  detail, dimmed past either end. Title "NOTICE",
  "(p/n)" when the body pages, "NOTICE (m/t)" plus
  "(p/n)" while a query stands; plain while the
  body is still out. NO MATCHES only while a query
  stands over a landed body with no matching line;
  a blank body keeps its dash, LOADING... while out.
- Panel: `GroupNoticesDetailHit.Filter/Prev/Next`,
  `bodyFilterQuery` + `bodyPage` state (detail-only;
  the list never passes them). Matches drive the
  body pages and PREV/NEXT bounds.
- Keyboard field `NOTICE_BODY_FILTER` in
  `LoginFormPixels.kt` (zero rect, label FILTER,
  excluded from formFields, own draft + cursor, 63
  cap, prompt "TYPE TEXT"), distinct from
  GROUP_NOTICES_FILTER (the list, step 219) and
  NOTICE_BODY (the composer, step 61). Second
  FILTER tap or blank DONE clears, page resets to 0
  on apply/clear; status `FILTER "q": N OF M`
  (0 OF 0 while the body is still out; the title
  counts once it lands).
- Activity: page clamp against the live matches
  writes back in the pixels provider. The query
  belongs to ONE notice: it STANDS across the
  keyboard round-trip, body paging, the attachment
  answer and the body landing, and CLEARS on BACK
  to the list, a fresh notice open, the notice
  leaving the store under the detail, the group
  leaving, list BACK / fresh list open, chat-panel
  close (incl. Exit VR), and fresh login. The
  step-219 list filter stands across the detail
  visit untouched. Never leaks across notices or
  logins.
- No new wire, no trunk change, so no SEAM entry is
  owed.

## Verification

ProbeHarness section 298 (10 checks, harness 3714
total): matching (blank identity, trimmed
case-insensitive, order kept); no match across a
wrap boundary; tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); titles count
matches then page; FILTER top-left, PREV/NEXT
footer, no hit collisions; zero-rect keyboard
field; body pages whole past the old five-line
cut, composer cut kept; filtered lines page the
matches; NO MATCHES distinct from unfiltered,
match and loading; FILTER lit, PREV dimmed on the
first body page. verify.sh exit 0, "M2 verify OK"
(~29 min), all ten PASS, warnings pre-existing.
Gate OK, remote tree == local tree
(e72ba342e58d698da7d73ca24f7600bb89e098a1),
patch_ref 200, head re-read fresh.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: next M6 piece next run's call, survey first —
the group powers views and script-question pick
stay passed over (filtering could hide a granted
bit). Still owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only if Joe
wants it.
