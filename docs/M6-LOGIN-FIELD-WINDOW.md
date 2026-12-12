# M6 step 259 — login fields window to the caret

Landed Dec 11, 2026. Remote:
a74a75d22319281593fb1c803318fd369f144122.

## Why this step

Survey first: steps 254–258 exhausted detail
page-and-filter and the list filters (saved
accounts was the last unfiltered list); the group
powers views and script-question pick stay passed
over (filtering could hide a granted bit /
script-question semantics), and Asset Blacklist
waits on Joe. The next gap was in the editable
boxes: every other one in the shell — teleport
fields, chat composer, group-notice send, role
edit, script-dialog textbox, area search, and the
VR keyboard itself — windows its value to the
caret, but the login form alone clipped to the
prefix and drew no caret, though the snapshot has
carried each field's caret since M4 step 7 (the
keyboard draws it there). A box shows 35
characters at the default panel, so a long grid
URL, start location, or username hid its tail on
the form itself with no way to read it back after
the keyboard closed. This step windows the five
login fields like their siblings. No wire, no
activity change — the carets were already in the
snapshot; only the renderer ignored them.

## What landed

- Model in `LoginFormPixels.kt`: `LoginFieldWindow`
  (shown / start / caretSlot) and `loginFieldWindow`,
  the teleport / chat / keyboard formula verbatim —
  window starts at 0 while the caret fits, then
  follows it reserving the caret's own slot (an
  exact-fit value at the end caret shows one
  character fewer, the siblings' shape, pinned by a
  check rather than quietly diverging). A cursor
  outside the value clamps into it first; a box
  with no room shows nothing at slot 0, never a
  crash.
- Renderer: all five fields draw the windowed
  slice uppercased, as before. The password windows
  by square count alone — only the shown length is
  drawn, never text — so a long password's squares
  follow the caret the same way. The caret bar
  (the keyboard's bar, value colour) draws on the
  focused field only, even empty: five boxes never
  show five carets, and it stands beside the focus
  ring where typing lands. An unfocused field still
  windows to its recorded caret (the end of its
  text when unrecorded), so the tail is what the
  wearer reads back.
- No new wire, no trunk change, so no SEAM entry
  is owed. Login, prefill, saved accounts, capture
  and sound buttons untouched.

## Verification

ProbeHarness section 313 (10 checks, harness 3866
total; no older check re-pinned): identity while
value and caret fit, tail-following with the caret
slot reserved, mid-value window, cursor clamping,
no-room box, exact-fit slot reservation, long
username rendering its tail at the end caret and
its head at caret zero, long password windowing
its squares by count, caret bar solid on the
focused field only (and absent unfocused), caret
moving with the cursor and clamping past the end.
Fixed verify.sh exit 0 "M2 verify OK" (~24 min)
one run, all ten PASS, warnings pre-existing.
verify.sh header updated.

Everything here is UNVERIFIED-ON-DEVICE until a
real Quest runs it. Still owed: first run on
Quest; Asset Blacklist only if Joe wants. Next:
next M6 piece next run's call, survey first —
group powers / script-question pick stay passed
over.
