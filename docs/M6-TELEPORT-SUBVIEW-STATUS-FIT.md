# M6 step 275 — teleport sub-view status lines fit whole

Landed Dec 12, 2026. Remote:
d950214720b7a9ca176f9860d3380774eaae7649.

## Why this step

Survey first: step 274 fitted the teleport view's
status line and named the remainder — the same status
also draws on the landmark / place-search /
event-search sub-views, which still clipped to the
centred prefix at status type (base scale 2, 85 chars
at the default panel). The grid's TeleportProgress
message and TeleportFailed reason ride that line
unbounded, and the landmark send line carries a
63-char label plus the fresh-login warning (108
chars) — so on the sub-views clipping still lost the
tail, exactly what a failure reason exists to show.
There is no free row under any of the three statuses
to wrap onto. Group powers / script-question pick
stay passed over, and Asset Blacklist waits on Joe.

## What landed

- The landmark, place-search and event-search
  renderers draw the status at step 267's
  `centredTextScale` fitted scale for the panel width
  from base type 2, capped at that scale's span width,
  the smaller glyphs vertically centred in the old
  status line height — the teleport view's step-274
  fit, now on all four views that show the status. At
  the default panel a 158-char teleport-failed status
  and the 108-char landmark send line fit whole at
  scale 1 (170 held); a short status draws exactly as
  before; a status longer than scale 1 holds still
  clips to its prefix at the draw.
- Renderer doc comments updated, including the
  teleport view's note that its sub-views still
  clipped. No new state to clear: the scale derives
  at render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 329 (10 checks, harness 4027
total; no older check re-pinned): each of the three
renders drawing a long status's tail centred in its
line, a stepped-down status staying centred on the
panel, each short status unchanged, a long error
status still red, no status drawing nothing, and the
half panel clipping only at the scale-1 floor. Fixed
verify.sh exit 0 "M2 verify OK" first run (~16 min),
warnings pre-existing, header updated.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece next
run's call, survey first — group powers /
script-question pick stay passed over.
