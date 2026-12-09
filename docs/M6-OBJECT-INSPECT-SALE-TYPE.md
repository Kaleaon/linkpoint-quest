# M6, step 83 — the sale-type word on the object inspector (Dec 7, 2026)

The step-81 inspector named the price and nothing else
while the object was listed — "SALE: L$ 250" — and the
step-81 and step-82 docs both left the type word as a later
chunk's verification against the template, not a guess. A
wearer reading the inspector could not tell whether buying
the object hands them the original, a copy, or the
object's contents — three different transactions at the
same price. This step renders the word, after the
verification the earlier steps deferred.

## The verification

The SaleType U8's four codes, proven three ways — all
three agree, so the word is rendered, not guessed:

- The SL wiki's ObjectProperties Sale Type table
  (https://wiki.secondlife.com/wiki/ObjectProperties):
  0x00 FS_NOT — "Item is not for sale, price is ignored";
  0x01 FS_ORIGINAL — "Original items ownership is
  transferred to buyer when bought"; 0x02 FS_COPY — "Copy
  of item is given to buyer with next owner permissions
  when bought"; 0x03 FS_CONTENTS — "The contents of the
  item are given to the buyer as a folder when bought".
  The ObjectPropertiesFamily page carries the same SaleType
  U8 in its layout and reads "0 is 'no sale'".
- linkpoint-base's `SALE_TYPE_NAMES`
  (`ViewerSession.kt`): "Sale-type names in wire order
  (llsaleinfo.cpp's FOR_SALE_NAMES); the index is the
  SaleType code" — `listOf("not", "orig", "copy", "cntn")`,
  index 0 not, 1 orig, 2 copy, 3 cntn.
- The vendored trunk's `ObjectInspectInfo.saleTypeLabel`
  (`Models.kt`): 1 → "Original", 2 → "Copy", 3 →
  "Contents", else "Not for sale" — the same three codes,
  the same order.

The shell's word is uppercase — ORIGINAL / COPY /
CONTENTS — the panel's word style (MOVE MODIFY COPY
TRANSFER), not the trunk label's title case, and it is the
shell's own function: the trunk label is a model property
the shell does not ride, so no SEAM entry is owed.

## What landed

- `saleTypeWord` in `VrObjectInspect.kt`: the word for a
  code, or null for 0 and for any code the wiki does not
  define — an undefined code is not a listing.
- `inspectSaleLine` in `VrObjectInspect.kt`: "SALE: L$
  <price> (<word>)" while the grid lists the object,
  "SALE: NOT FOR SALE" otherwise. Listed follows the
  trunk's `isForSale` rule (`saleType in 1..3`): this
  tightens the step-81 rule, which listed anything but 0
  — a code outside 1..3 would have read a price with no
  word. A code the wiki does not define now reads NOT FOR
  SALE instead.
- The panel (`VrObjectInspectPanel.kt`): no layout change
  — the word sits inside the SALE row, clipped to its
  prefix like every other row, and the `saleRow` doc now
  reads "L$ <price> (<type>)". BACK, the status line, and
  every earlier row stand exactly where they were.
- The step-81 and step-82 docs' later-chunk paragraphs now
  point here: the sale-type word is no longer a later
  chunk.

## What is NOT here

- The group mask: still unrendered — the panel has no free
  band left for it (the next row down would touch BACK),
  unchanged from step 82. A group line is a later chunk's
  layout decision, not a squeeze.
- The base mask: landed as step 155 (docs/M6-OBJECT-INSPECT-BASE-PERMS.md) — it reads as BASE PERMS, the ceiling the other masks sit under.
- A refresh for a re-inspected object: LANDED as step 84
  (docs/M6-OBJECT-INSPECT-REFRESH.md) — a cached entry
  re-asks on reopen, the old record staying visible while
  the refresh is in flight.

## Verification

ProbeHarness section 137 (3 checks, harness 2061 total):
the words (0 null, 1 ORIGINAL, 2 COPY, 3 CONTENTS, 4 and
-1 null), the lines (each type reading "SALE: L$ 250
(<WORD>)", 0 and the undefined code 4 reading "SALE: NOT
FOR SALE"), and the render (a loaded panel with saleType 2
differs from one with saleType 1 and from one with
saleType 0 — so the word draws from the entry's own code).
The section-135 sale-line check now pins the word too
(the fixture, saleType 2, reads "SALE: L$ 250 (COPY)").
The Android compile + NDK compile + host probes + M2
verify ride `verify.sh`, as usual. First run on a Quest
is still owed.

## Remote sha

Landed Dec 7, 2026 (remote `1ac2c77888057598b697efa50733c7ac2ecbcb16`). Still UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.
