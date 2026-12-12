# M6 step 261 — object pay name wraps whole

Landed Dec 11, 2026. Remote:
afd92ec6de4c403787a189c95a8b432bbd4a792e.

## Why this step

Survey first: steps 254–260 exhausted detail
page-and-filter, the list filters, the login
field window, and the conversation log wrap;
the group powers views and script-question
pick stay passed over (filtering could hide a
granted bit / script-question semantics), and
Asset Blacklist waits on Joe. Grepping the
quest renderers for prefix truncation
(`take()` / clip) found one hardcoded count
left: the object pay view clipped its
"TO: <name>" line to 48 characters though the
name row fits 77 at the default panel — a long
vendor name's tail was unreachable on the very
view that confirms who gets paid, where the
tail is what tells two similarly-named vendors
apart. Every other renderer clip is width-math
(`take(maxChars)` and kin); this was the only
fixed-count one. This step wraps the line
whole.

## What landed

- Model in `VrObjectPayPanel.kt`:
  `objectPayNameLines` wraps "TO: <name>" with
  the readers' wrapper (`wrapDialogMessage` —
  own line breaks stand, a long word
  hard-splits), a blank name reading "-" like
  the inspector's NAME row;
  `objectPayNameMaxChars` is the renderer's
  own row math, shared so the wrap never
  breaks at a different width than the draw
  (the chat log's shape, step 260);
  `OBJECT_PAY_NAME_MAX_LINES` is 2.
- The renderer draws the wrapped lines on the
  inspector's name row and the free row under
  it, clear of the preset row below. Two lines
  at the row's width carry any grid object
  name (63 chars + the label) whole; a short
  name draws exactly as before, on the name
  row alone.
- No new state to clear: the lines derive
  from the state at render. No new wire, no
  trunk change, so no SEAM entry is owed.

## Verification

ProbeHarness section 315 (10 checks, harness
3886 total; no older check re-pinned):
short-name identity with blank reading "-",
a long name carried whole past the old 48
clip, space breaks and hard-split long words,
own line breaks with width clamping, max-chars
at both panel sizes with a 63-char solid name
fitting one line, the render drawing the tail
past char 48, a too-long name wrapping onto
the free row, a short name unchanged with
blank reading "-", the wrapped name clearing
the preset row, and the half-panel render.
Fixed verify.sh exit 0 "M2 verify OK"
(~19 min), all ten PASS, warnings
pre-existing (two new checks initially pinned
wrong wrapper expectations and were fixed
before landing; the rerun was clean).
verify.sh header updated.

Everything here is UNVERIFIED-ON-DEVICE until
a real Quest runs it. Still owed: first run
on Quest; Asset Blacklist only if Joe wants.
Next: next M6 piece next run's call, survey
first — group powers / script-question pick
stay passed over.
