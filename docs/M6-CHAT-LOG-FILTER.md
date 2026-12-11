# M6 step 240 — filter the nearby chat log by its displayed lines

Landed Dec 11, 2026. Remote:
66cbc35c1889107a97e912256ecedbbb4dc32b77.

## Why this step

Both readers filter now (steps 238–239); the survey of
the remaining unfiltered panels found mostly
detail/settings shapes (AudioSettings, FriendRights,
GroupNoticeSend, ObjectInspect, ObjectPay, Profile,
SavedAccounts capped at five, ScriptDialog,
ScriptQuestion, Sit, Teleport's form, TexturePreview)
where a filter genuinely does not help. The one paging
list left was the conversation scrollback (steps
156–157): the nearby chat log holds fifty lines and
pages eight at a time, so finding a line meant paging
through all of it. The three conversation views share
one renderer, so this step filters the nearby chat log
and names the IM thread and group session views as the
follow-on, the notecard-then-script pattern.

Geometry, surveyed on its own terms: the scrollback
row (the log area's ninth row) holds PREV left and NEXT
right with only the centred page label between them.
FILTER takes the centre band's left half (x 0.2891,
y 0.5313, w 0.2031, h 0.0547 — x 296..504 at 1024
wide, 8 px clear of PREV ending x 288) and the label
centres in the band's right half (x 512..728, 8 px
clear of NEXT starting x 736). The match counts ride
that label — "(3/50) PAGE 1/1" — not the title: the
chat title row is full (GROUPS / OFFERS / SAVE /
FRIENDS / IMS around the centred "CHAT"), where the
row's label band is not. A one-page log draws no row
and offers no filter — all of it is already on show —
but a standing filter keeps the row drawn even when
the matches fit one page, so the lit FILTER that
clears it never vanishes exactly when it narrowed the
log to a page. No wire, no re-fetch of anything.

## What landed

- Model in `VrChatScrollback.kt`: `chatLogFilter` /
  `ChatLogFilterTap` / `chatLogFilterApply` /
  `chatLogFilterStatus`, `chatScrollbackLabel` gains
  the optional filter counts, and
  `CHAT_LOG_FILTER_MAX_LENGTH` 63. Blank is the
  identity, the log's order untouched; otherwise
  trimmed, case-insensitive substring of each line's
  displayed text (`ChatLine.describe()` — sender, kind
  word and text as drawn). The sender's id is never a
  haystack. Order preserved, newest last, so the
  scrollback pages the matches newest-first exactly as
  it pages the log.
- Panel in `VrChatPanel.kt`: `ChatScrollbackItem.FILTER`,
  the band-left-half rect, `showLogFilter` /
  `filterQuery` / `matchedCount` / `totalCount` state,
  NO MATCHES vs NO CHAT YET, lit FILTER, the counts in
  the row label. The hit is gated on `showFilter`, so
  the IM thread and group session views — which share
  the row — draw and hit exactly as before, label
  centred, until their follow-on.
- Keyboard field `CHAT_LOG_FILTER` in
  `LoginFormPixels.kt` (zero rect, own draft + cursor,
  63 cap, prompt "TYPE TEXT"); second FILTER tap or
  blank DONE clears, page resets to 0 (the newest
  matches) on apply/clear.
- Activity: the matches drive the rows, page count,
  PREV / NEXT dispatch and the line-tap slice, with
  the page clamp written back in the pixels provider;
  the query STANDS across sub-views (IMS / GROUPS / a
  profile visit) and as new lines arrive; it clears
  wherever the chat view closes (chat-panel close,
  which Exit VR also rides), on every fresh open, and
  on a fresh login. Status `FILTER "q": N OF M`.
  No new wire, no trunk change, so no SEAM entry is owed.

## Verification

ProbeHarness section 294 (8 checks, harness 3673 total):
filter matching (blank identity, trimmed
case-insensitive, kind word a haystack, order kept);
tap toggle + DONE apply (trimmed, blank-clears, 63
cap, status words); the band geometry clear of PREV,
NEXT and the label band; hits gated on the view
offering FILTER, with the row standing while a filter
stands at one page; the zero-rect FILTER keyboard
field; filtered paging newest-first with NEXT stopping
at the oldest match page; the label counts; NO MATCHES
distinct from NO CHAT YET, FILTER lit. verify.sh exit
0, "M2 verify OK" (~21.5 min), all eight PASS; two
earlier runs did not finish clean — the first was cut
by a runtime restart in the android-compile phase with
section 294 already PASS, the second failed that
compile on the IM/group scrollback `when`s missing the
new FILTER branch (fixed with the gated-off branch in
both). Warnings pre-existing.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: the IM thread and group session scrollback
filter landed as step 241
(docs/M6-IM-GROUP-LOG-FILTER.md) — all three
conversation views filter now. Still owed: first run
on a Quest; the Asset Blacklist, per-account and
persisted, only if Joe wants it.
