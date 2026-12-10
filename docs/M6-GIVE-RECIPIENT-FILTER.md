# M6 step 225 — filter the give-recipient picker by its displayed label

Step 224 filtered the attachment-point picker; the
give-recipient picker already paged (the nearby
residents, nine a page, step 45) but had no
filter, so finding one resident in a crowd meant
paging through all of it. FILTER lands mirroring
step 224, adapted to this panel's real geometry
and its shared layout. No wire, no re-fetch.

## What landed

- The band was wholly free here: the rows end
  at y 0.586 and PREV / BACK / NEXT hold the
  footer at y 0.7656. So FILTER holds the band
  full width (x 0.0469, w 0.9062, y 0.6641,
  h 0.0859), lit while a query stands, like
  the attachment-point step.
- The shared-layout trap, surveyed first: this
  picker's rows and footer are the move-folder
  picker's (`MoveFolderPanelLayout.hitAt` /
  `MoveFolderHit`), shared with the move and
  copy folder pickers, the task move/copy
  destination picker, the notice-attachment
  picker and the profile / first-life picture
  pickers. Adding a Filter arm to the shared
  hit test would have changed every one of
  them. So the shared layout and hit type are
  untouched, and the give picker wraps them in
  its own `GiveRecipientPanelLayout` /
  `GiveRecipientHit`: its own FILTER rect is
  checked first and every other hit maps from
  the shared test, so the lists still can never
  drift and the band stays no-hit for every
  other picker. The harness pins that.
- The pure-Kotlin model
  (`VrInventoryGivePanel.kt`):
  `giveRecipientFilter(rows, query)` — blank
  is the identity, nearest-first order
  untouched; otherwise trimmed,
  case-insensitive substring of exactly what
  the row displays: the label — the name with
  the distance ("NAME (12 m)"), so "(12 m)"
  narrows to that distance and a bare "12"
  also catches "(120 m)". The agent id is
  never a haystack. `giveRecipientFilterTap` /
  `giveRecipientFilterApply` (63 cap) /
  `giveRecipientFilterStatus`
  (`FILTER "q": N OF M`), `giveRecipientTitle`
  ("GIVE TO (m/t) (p/n)" filtered — matches
  against the listed list, page after it; the
  step-45 shape kept unfiltered; the counts'
  longest realistic form, "(255/255) (29/29)",
  is 18 characters after "GIVE TO", inside the
  title's 42-character clip at 1024 wide).
- The keyboard field is
  `GIVE_RECIPIENT_FILTER` — zero form rect,
  own draft + cursor, label FILTER. Prompt
  "TYPE NAME OR DISTANCE".
- The activity: filtered list drives page
  rows, page count, matched count and row
  dispatch (picking a resident resolves
  against the filtered page, still gives to
  the picked recipient id; NEXT walks the
  filtered pages; the page clamps against the
  live list and writes back), a second FILTER
  tap clears and a blank DONE clears the same
  way, page resets to 0 on apply/clear. The
  query clears on open, BACK out of the
  picker, the give, panel close, fresh login
  (both blocks) and every inventory arm or
  BACK path that closes the picker, and
  STANDS across a refused give (the picker
  has no sub-visit — a row tap gives and
  closes, a send with nowhere to go leaves it
  open on the narrowed list). An empty match
  reads "NO MATCHES", never "NO RESIDENTS
  NEARBY", which stays the nobody-nearby
  state. No new wire, no trunk change, so no
  SEAM entry is owed.

## Verification

ProbeHarness section 279 (6 checks, harness
3557 total): filter matching (label / distance
riding the label, "(12 m)" vs bare "12", blank
identity, trimmed case-insensitive, agent id
never a haystack, order kept); tap toggle +
DONE apply (trimmed, blank-clears, 63 cap,
status words); full-width band clear of the
rows and the footer with FILTER hits across it
and the gap above it no hit, the shared
move/copy hit test pinned unchanged (band
no-hit, footer intact), keyboard field zero
rect and FILTER label; filtered title counts,
NO MATCHES distinct from NO RESIDENTS NEARBY,
FILTER lit vs unlit; filtered paging and row
resolution walking the matches (fourteen
matches, two pages filtered, three
unfiltered, page clamp); a filtered row
giving to its own resident. No earlier
geometry check broke — the shared hit test
did not change. UNVERIFIED-ON-DEVICE until a
real Quest runs it.

Next: the give-recipient picker now filters
and pages. The remaining unfiltered paging
pickers all share the move-folder shape: the
move-folder picker (step 40) is next — nine
rows a page, PREV / BACK / NEXT footer, band
y 0.6641 wholly free — narrowing by the
displayed folder label; its renderer
(`MoveFolderPanelState`) is shared with the
copy, task move/copy, notice-attachment and
picture pickers, so FILTER must be gated to
the move mode (a show-filter state flag,
default off) with its own hit wrapper like
this step, leaving the other modes' pixels
and hits exact. Still owed: first run on a
Quest; the Asset Blacklist, per-account and
persisted, only if Joe wants it.
