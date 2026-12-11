# M6 step 243 — filter a button script dialog's message by its displayed wrapped lines

Landed Dec 11, 2026. Remote:
40bd99d5b3fd6ae6a3cf1d828eb308fc2cca4f2e.

## Why this step

The brief named the inventory-offer list, but that
filter already landed at step 212
(docs/M6-OFFER-FILTER.md), and the friend-request and
group-invite lists followed at steps 213/214 — so the
step took the next genuinely unfiltered paged view
instead of re-landing a done one. A button script
dialog's message pages five wrapped lines at a time
(step 137) and finding a line in a 512-byte prompt
meant paging through all of it. This is the
notecard/script readers' filter (steps 238/239) over
the prompt's wrapped lines. The script-question pick
list was surveyed and passed over: filtering a
permission picker could hide a bit a grant would
give, and that view's rule is never a blind tap. No
wire, no re-fetch, the answer buttons untouched.

## What landed

- Model in `VrScriptDialogPanel.kt`:
  `dialogMessageFilter` / `DialogFilterTap` /
  `dialogFilterTap` / `dialogFilterApply` /
  `dialogFilterStatus` / `dialogFilterTitle`, cap 63.
  Blank is the identity, order untouched; otherwise
  trimmed, case-insensitive substring of each
  displayed wrapped line alone, never concatenated —
  a phrase split across a wrap boundary does not
  match, the displayed-row rule the other filters
  keep. The FROM line, button labels, channel and
  object id are not message lines, never haystacks.
  The wrap never changes under a query, so a line
  reads exactly as drawn unfiltered.
- Geometry: FILTER mirrors IGNORE at the top-left
  (x 0.0469, y 0.0234, w 0.1172, h 0.0625 — the top
  row's left end was free; title centres, MUTE/IGNORE
  hold the right), lit while a query stands. Button
  dialogs only: a textbox dialog draws no FILTER and
  its top-left tap is no hit, because its eight lines
  already show the whole 512-byte cap.
- Panel: `ScriptDialogPanelHit.Filter`,
  `filterQuery` state, title "SCRIPT DIALOG (m/t)"
  plus "(p/n)" when matches page, NO MATCHES only
  while a query stands over a message with lines (a
  blank message keeps its dash). Matches drive the
  message pages and the UP/DOWN bounds and dimming.
- Keyboard field `DIALOG_FILTER` in
  `LoginFormPixels.kt` (zero rect, label FILTER,
  excluded from formFields, own draft + cursor, 63
  cap, prompt "TYPE TEXT"), distinct from DIALOG the
  textbox composer. Second FILTER tap or blank DONE
  clears, page resets to 0 on apply/clear; status
  `FILTER "q": N OF M`.
- Activity: page clamp against the live matches
  writes back in the pixels provider. The query
  belongs to ONE dialog: it STANDS across the
  keyboard round-trip and message paging, and CLEARS
  when the dialog changes (answered, ignored, muted,
  sent — explicitly in each handler and again on the
  seq change in the pixels provider, so the next
  queued prompt always starts whole), at chat-panel
  close (incl. Exit VR), and on fresh login. Never
  leaks across prompts or logins.
- No new wire, no trunk change, so no SEAM entry is
  owed.

## Verification

ProbeHarness section 297 (10 checks, harness 3704
total): matching (blank identity, trimmed
case-insensitive, order kept); no match across a wrap
boundary; tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); filtered title
counts; FILTER geometry mirroring IGNORE, hitting
only on a button dialog; zero-rect keyboard field;
filtered paging with DOWN stopping at the last match
page; NO MATCHES distinct from unfiltered and from a
match; FILTER lit, absent on textbox; blank message
keeps its dash. verify.sh exit 0, "M2 verify OK"
(~28.7 min), all ten PASS, warnings pre-existing.
Gate OK, remote tree == local tree
(7c1a3fbdc8bb8de824451991b92979938941ca21),
patch_ref 200, head re-read fresh.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: next M6 piece next run's call, survey first —
the offer/friend/group-invite lists already filter
(steps 212–214), so survey before naming one. Still
owed: first run on a Quest; the Asset Blacklist,
per-account and persisted, only if Joe wants it.
