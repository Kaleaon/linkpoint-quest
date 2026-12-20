# M6 step 576 — export timestamps refuse unnameable years

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `c2e2ee3737fe17b63e37d1612b146a8b582e93ba`
(local `af3bc3a683fa2c5323c653c97abf1246a2c34e12`,
tree `d7849a5041ec1ef0b029f0dc0b0bf9a2f41216e9`
verified local = remote).

## The gap

Steps 559-575 surveyed shell numeric
conversions that saturate or wrap. This
step surveyed date/time formatting
extremes over stored input (substring /
index arithmetic and quaternion
normalization surveyed first — both
guarded: keyboard/dialog/chat substring
sites clamp or index-guard, the
`normalizedPanelQuat` family scales and
finite-checks). The unsafe sites are
every plain-text export's timestamp:
nearby chat, IM, and group
(`VrChatExport.kt`), the three offer
logs (`VrOfferExport.kt`), and the
teleport history
(`VrTeleportHistoryExport.kt`) — seven
`SimpleDateFormat("yyyy-MM-dd HH:mm:ss")`
sites in all.

- `atEpochMs` is a stored Long read back
  unbounded by every log store's parser,
  so a torn or hand-edited store can
  carry `Long.MIN_VALUE` /
  `Long.MAX_VALUE` into an export.
- The bare formatter printed the BC
  extreme as a positive nine-digit year
  with no era (`292269055-12-02 ...` for
  `Long.MIN_VALUE` on the host JVM) — a
  date that aliases an AD year instead
  of naming the stored one. Past-9999
  years printed wider than the `yyyy`
  the format promises (`292278994-...`
  for `Long.MAX_VALUE`).
- The exports already have an absent
  form — "unknown" for a line with no
  recorded time (0) — so an unnameable
  stamp read as a real, guessed date
  instead of no date.

## The fix

Shell-owned only, no trunk change, so
no SEAM entry is owed:

- One shared `exportTimestampText` in
  `VrChatExport.kt` serves all seven
  sites (the offer file's private copy
  is gone). A stamp formats only when
  its year in the formatter's zone is
  AD 1..9999 — exactly what `yyyy`
  names — and reads "unknown"
  otherwise.
- 0 still reads "unknown", ordinary
  stamps (1969 included) and both
  boundary years (0001-01-01 and
  9999-12-31 23:59:59 UTC) are
  bit-for-bit; one millisecond past
  either boundary reads "unknown".

Safe and left alone: the civil-date
formatters (`noticeDate` /
`utcDateOf` — signed year printed
whole, Long arithmetic overflow-free
at the extremes, step 575's survey),
the media position label (whole
seconds saturate into a display-only
clock), substring/index sites
(clamped or index-guarded), and the
quaternion normalization family
(scaled by max component,
finite-checked).

## Verification

Harness section 630
(`tools/ProbeHarnessExportTimestampRange.kt`),
8 checks, 7338 total; verify.sh list
updated. UNVERIFIED-ON-DEVICE.

Next: first Quest run; HOME/reload and
Asset Blacklist only if Joe wants; DRM
preparation not taken.
