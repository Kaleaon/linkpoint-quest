# M6 step 335 — count labels fit whole

Landed Dec 14, 2026. Remote: eae21444.

## Why this step

Survey of the remaining `take(maxChars)` sites: the
wrapped message/detail lines are fine and the short
fixed lines are short, but the thirteen count labels
that sit left of a FILTER button — DETAIL (event,
place, mute, offer and member details), MESSAGE
(friend-request, group-invite, lure and teleport-
request details), DESCRIPTION (object inspector and
role detail), ABOUT / 1ST LIFE (profile) and PREVIEW
(notice composer) — still clipped to the 29 chars
that span holds at line type at the default
1024×512 panel. Each label carries its match counts
"(m/t)" while a filter query stands and its page
"(p/n)" while the text pages, both on the tail, so
on a long filtered text the page tail was the first
thing lost — "DESCRIPTION:" plus its counts passes
29 chars with only three-digit counts.

## What landed

- All thirteen labels now step down via
  `centredTextScale` from base type 2 over the
  356 px span left of FILTER, capped at that
  scale's span and vertically centred in their
  band or pitch — the exact idiom the detail lines
  and statuses already use. A label of 29 chars or
  fewer draws exactly as before; a longer one fits
  whole to the 59-char scale-1 floor and clips
  only past that.
- The five labels that ride inside a detail lines
  list (the four MESSAGE labels and the role
  DESCRIPTION label) fit over the label span, not
  the detail width, so they never run under the
  FILTER button; their pre-clip at 29 chars is gone.
- The stale "capped to the label space" comments
  now say the labels are fitted.
- No new state, no wire/trunk change, so no SEAM
  entry is owed.

## Verification

ProbeHarness section 389 (10 checks, harness 4627
total): the inspector DESCRIPTION, profile ABOUT
and notice PREVIEW label tails standing whole at
the stepped-down scale on rendered panels, a short
label unchanged at line type, MESSAGE / DETAIL /
role DESCRIPTION labels past 29 stepping down, the
29/30 boundary with the 59-char floor, a
stepped-down label staying left of FILTER, short
labels keeping line type, and clipping only at the
floor. The section lives in
tools/ProbeHarnessCountLabelFit.kt, compiled beside
ProbeHarness.kt by verify.sh, like sections
332–388.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — remaining
take(maxChars) sites are wrapped lines / short
fixed lines; group powers / script-question pick
stay passed over.
