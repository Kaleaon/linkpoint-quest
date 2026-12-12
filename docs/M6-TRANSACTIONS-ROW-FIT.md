# M6 step 280 — transactions row fits whole

Landed Dec 12, 2026. Remote: (filled in by the docs
follow-up commit).

## Why this step

Survey first: steps 263–279 fitted the reader /
inventory / group / conversation titles, the group
title label, the inventory / group / profile /
teleport / area-search status lines, the notice-send
ATTACHED label, and the inventory and friend rows.
The transactions list rows still clipped to their
prefix: the list is 928 px wide at the default panel
and holds 77 chars at line type (scale 2), while
even a modest refused row — "+L$ 50 GIFT " (12) + a
20-char counterpart name + " - " + a 40-char memo +
" FAILED" — already runs to 82 chars. The tail that
clipped was the " FAILED" mark itself, the one word
that tells the wearer the grid refused the payment
(the row's own doc promises a refusal stays visible
in the list), and a longer memo or a bigger amount
(a 124-char row: "-L$ 1000000 PAYMENT " + a 31-char
name + " - " + a 63-char description + " FAILED")
lost the memo's tail with it. The amount and kind
ride at the front and were never at risk; everything
that clipped was meaningful. There is no free row
under a list row to wrap onto. Group powers /
script-question pick stay passed over, and Asset
Blacklist waits on Joe.

## What landed

- Each transactions row draws at step 267's
  `centredTextScale` fitted scale for the list
  width from base type 2, capped at that scale's
  span width, the smaller glyphs vertically
  centred in the row's pitch. At the default panel
  a 124-char row fits whole at scale 1 (154 held);
  a row of 77 chars or fewer draws exactly as
  before; a row longer than scale 1 holds still
  clips to its prefix at the draw. Settled rows fit
  the same way and stay bright; refused rows stay
  dim.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 334 (10 checks, harness 4077
total; no older check re-pinned): the long refused
row's FAILED tail drawing whole, a stepped-down row
staying left-aligned inside the list, the short row
unchanged, a long settled row fitting bright, the
FAILED mark drawing whole against its settled twin,
a short row under a long row keeping line type, a
long memo's tail fitting, the half panel clipping
only at the scale-1 floor, a 124-char row fitting
whole at scale 1, and the 77/78-char step-down
boundary. The section lives in
tools/ProbeHarnessTransactionsRow.kt, compiled
beside ProbeHarness.kt by verify.sh, like sections
332–333 (the harness file class is at the JVM
class-size limit). Fixed verify.sh exit 0
"M2 verify OK", warnings pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — group powers /
script-question pick stay passed over.
