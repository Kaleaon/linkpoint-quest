# M6 step 262 — login status wraps whole

Landed Dec 11, 2026. Remote:
5fe3c2d69261ac61534ab582caf2241ed07d9ea6.

## Why this step

Survey first: steps 254–261 exhausted detail
page-and-filter, the list filters, the login
field window, the conversation log wrap, and
the object pay name wrap; the group powers
views and script-question pick stay passed
over (filtering could hide a granted bit /
script-question semantics), and Asset
Blacklist waits on Joe. The login form's
status line clipped to its centred prefix —
85 characters at the default panel — though
the panel's bottom is free under it: a long
grid login-failure reason's tail was
unreachable on the very form that must
explain the failure. This step wraps the
status whole.

## What landed

- Model in `LoginFormPixels.kt`:
  `loginStatusLines` wraps the uppercased
  status with the readers' wrapper
  (`wrapDialogMessage` — own line breaks
  stand, a long word hard-splits), a blank
  status wrapping to no lines;
  `loginStatusMaxChars` is the renderer's
  own status math, shared so the wrap never
  breaks at a different width than the draw
  (the pay name's shape, step 261);
  `LOGIN_STATUS_MAX_LINES` is 2.
- The renderer draws the wrapped lines
  centred on the status row and the free row
  under it (the other views' status height),
  clear of the LOG IN button above and the
  panel's bottom edge, in the same
  text/error colours. Lines past the second
  are not drawn; a short status draws
  exactly as before, on the status row
  alone.
- No new state to clear: the lines derive
  from the state at render. No new wire, no
  trunk change, so no SEAM entry is owed.

## Verification

ProbeHarness section 316 (10 checks, harness
3896 total; no older check re-pinned):
short-status identity with blank wrapping to
nothing, a long reason carried whole past
the old 85 clip, space breaks and hard-split
long words, own line breaks with width
clamping, max-chars at both panel sizes with
an exact-fit status on one line, the render
drawing the tail past char 85, a long error
wrapping onto the free row, a short status
unchanged with blank drawing nothing, the
wrapped status clearing the LOG IN button
with a third line not drawn, and the
half-panel render. Fixed verify.sh exit 0
"M2 verify OK" (~22 min), all ten PASS,
warnings pre-existing (the first run's only
failure was one unrelated connect flake —
"connect falls back to GetMesh when GetMesh2
is absent" — with all ten new checks PASS;
the rerun was clean). verify.sh header
updated.

Everything here is UNVERIFIED-ON-DEVICE until
a real Quest runs it. Still owed: first run
on Quest; Asset Blacklist only if Joe wants.
Next: next M6 piece next run's call, survey
first — group powers / script-question pick
stay passed over.
