# M6 step 231 — filter the Transactions ledger by its displayed row

Steps 226–230 filtered every paging picker
sharing the move-folder shape; surveyed next,
the remaining paging lists: inventory folder
view, friends, IM/group/offer/friend-request,
radar-adjacent objects, landmarks, mute,
group members/roles/titles, teleport
history/lures/requests, task contents and
destination, notice-attach and both picture
pickers already filter. The search panels
(people/group/place/event/area) are already
query-driven. Saved accounts cap at five rows
with no paging, script-dialog buttons cap at
twelve, and the radar list truncates to the
nearest nine with no paging to narrow. The
Transactions ledger (step 147) pages nine
rows a page over the ALL / PAYMENTS /
RECEIPTS tabs and, since step 148, a
returning account's persisted entries merge
in, so it can run long — but it had no
filter, and finding one payment meant paging
through all of it. FILTER lands there. No
wire, no re-read of the grid.

## What landed

- The band was NOT free here: the summary
  strip held it full width (y 0.6641), TAB
  holds the title row's right and PREV / BACK
  / NEXT hold the footer. So the band splits
  the objects list's way (step 221): FILTER
  the left third (x 0.0469, w 0.2812,
  y 0.6641, h 0.0859), the summary narrowed
  into the right two-thirds (x 0.3438,
  w 0.6093, clipped to that width), lit while
  a query stands. The summary still reads the
  tab's totals, unfiltered — the strip and
  the tab can never disagree; the title
  counts carry the filter. The panel is the
  ledger's own (no shared renderer), so no
  gate or wrapper is owed; the shared
  thread-area/BACK geometry is untouched.
- Model in `VrTransactions.kt`:
  `transactionsFilter` / `TransactionsFilterTap`
  / `transactionsFilterApply` /
  `transactionsFilterStatus` /
  `transactionsTitle`, mirroring the picture
  filter's shape. Blank is the identity,
  listed (newest-first) order untouched;
  otherwise trimmed, case-insensitive
  substring of exactly what the row displays
  (`LedgerRow.text` — signed amount, kind
  word, counterpart name, description, FAILED
  mark), so "gift", a name, a memo word and
  "failed" narrow too. No id is a haystack —
  a row carries none.
- Keyboard field `TRANSACTIONS_FILTER` (own
  draft + cursor, zero form rect, label
  FILTER, prompt "TYPE NAME OR KIND", 63
  cap). The view gains a status line (it had
  none) for the prompt and the apply line
  `FILTER "q": N OF M`.
- The activity: the filtered list drives page
  rows, page count and matched count (NEXT
  walks the filtered pages; the page clamps
  against the live matches and writes back),
  a second FILTER tap clears and a blank DONE
  clears the same way, page resets to 0 on
  apply/clear. The query narrows the CURRENT
  tab and STANDS across a TAB cycle — the
  tabs are slices of the same ledger, so the
  same query reads against payments, then
  receipts (the page resets on the cycle as
  it always has) — and clears on open, BACK,
  panel close and fresh login (both blocks),
  through `clearTransactionsFilter`. There is
  no send to refuse — the rows are read, not
  pressed — so no refused-send standing rule
  arises; a payment landing while a query
  stands joins (or not) the matches the frame
  it records. Title "TRANSACTIONS (m/t)
  (p/n)" filtered, prior shape unfiltered; an
  empty match reads "NO MATCHES", never
  "NO TRANSACTIONS YET", which stays the
  nothing-listed state. No new wire, no trunk
  change, so no SEAM entry is owed.

## Verification

ProbeHarness section 285 (8 checks, harness
3601 total): filter matching (kind, name,
memo, FAILED and signed-amount narrowing,
blank identity, trimmed case-insensitive,
order kept); tap toggle + DONE apply
(trimmed, blank-clears, 63 cap, status
words); the split band geometry with the
summary narrowed beside FILTER and the other
hits exact; the zero-rect FILTER keyboard
field; filtered title counts, NO MATCHES
distinct from NO TRANSACTIONS YET, FILTER
lit; filtered paging walking the matches; a
filtered row keeping its own text and failed
mark. UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Next: surveyed remaining lists are already
filtered, query-driven, capped small, or
unpaged — the radar's nearest-nine
truncation LANDED Dec 10, 2026 as M6 step
232 (docs/M6-RADAR-PAGING.md): the list
pages nine at a time over every resident
the plot carries, both modes. Still owed:
first run on a Quest;
the Asset Blacklist, per-account and
persisted, only if Joe wants it.
