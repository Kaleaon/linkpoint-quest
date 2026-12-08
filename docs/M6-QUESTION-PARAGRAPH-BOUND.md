# M6, step 138 — the question view's permission paragraph never clips (Dec 8, 2026)

Landed Dec 8, 2026 (remote `90ea747255da17f8c39a727c71e177a676f06135`). Still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.

The step-137 doc named it a later chunk: the question
view's permission paragraph was wrapped and silently
capped at seven lines, so a request for many permissions
could in principle hide some behind the cap — and a grant
is all-or-nothing, so a hidden permission would make it a
blind tap. This step is that chunk, closed as a bound
rather than a scroll: the worst case fits, so there is
nothing to page.

## The bound

The paragraph is the entry's labels comma-joined. The
worst case is all fifteen LSL permission bits set — the
full label table, 244 characters:

"Debit L$, Take Controls, Remap Controls, Animate Avatar,
Attach to Avatar, Release Ownership, Change Links, Change
Joints, Change Permissions, Track Camera, Control Camera,
Teleport, Silent Estate Management, Override Animations,
Return Objects"

At the DEFAULT 1024×512 panel the permissions area is
928 px wide and a character is 12 px, so 77 columns a
line, and the paragraph wraps to exactly four lines:

1. "Debit L$, Take Controls, Remap Controls, Animate Avatar, Attach to Avatar,"
2. "Release Ownership, Change Links, Change Joints, Change Permissions, Track"
3. "Camera, Control Camera, Teleport, Silent Estate Management, Override"
4. "Animations, Return Objects"

Four lines against a seven-line cap — three lines of
headroom, and every label survives the wrap (the joined
lines reconstruct the paragraph exactly). The bound rides
the panel's 2:1 aspect, not its absolute size: the same
four lines at 512×256. A squarer panel would break it —
eight lines at 1:1 — so the cap stays a guard and a
future geometry change must re-prove the bound first, or
page the paragraph the step-137 dialog-scroll way; it
must never silently grow the cap. The label set itself is
fixed by LSL's PERMISSION_* bits; an unknown bit falls
back to one short line ("Script Permission (0x…)"), never
a longer paragraph.

## What landed

- The pure-Kotlin wrap
  (`app/linkpoint/quest/xr/VrScriptQuestionPanel.kt`):
  `questionPermissionWrapped(entry, width, height)` — the
  paragraph wrapped to the permissions area's width at
  this panel size, the single source of truth for the
  rasterizer and the harness, so the drawn lines and the
  counted lines can never disagree. The rasterizer rides
  it (still `.take(SCRIPT_QUESTION_PERMISSION_LINES)` as
  its guard) instead of wrapping inline. No new wire, no
  trunk change, so no SEAM entry is owed.
- The bound pinned in the doc on
  `SCRIPT_QUESTION_PERMISSION_LINES`: the worst case is
  four lines at the DEFAULT panel, the cap never engages
  at the geometry the shell builds, and a future geometry
  change must re-prove it first.
- `docs/M6-DIALOG-MESSAGE-SCROLL.md`: the step-137 doc's
  "Still owed" paragraph line now points here — the chunk
  is closed, not carried forward.

## What is NOT here

- No scroll on the question view: the paragraph fits, so
  there is nothing to page — the step-137 precedent ("a
  textbox dialog never pages: its eight lines already
  cover the cap") applied to the other view.
- No per-permission picker: the grant stays
  all-or-nothing, the base's rule (step 30).
- No geometry change: the panel stays
  `VrPanelGeometry.DEFAULT`, the only geometry the shell
  ever builds — the bound is proven for that geometry,
  and the 1:1 number above is the warning label for
  anyone who changes it.

## Verification

ProbeHarness section 192 (3 checks, harness 2639 total):
the worst case (all fifteen bits, 0x1FFFE — a 244-char
paragraph, fifteen labels) wraps to four lines at
1024×512 and at 512×256, under the seven-line cap, with
the joined lines reconstructing the paragraph and every
label present; a single permission and the unknown-bits
fallback are each one line; and the render of the
all-bits entry at 1024×512 draws VALUE_TEXT on the
fourth line's band (y 194..207) and none on a fifth
line's band (y 222..235). The Android compile + NDK
compile + host probes + M2 verify ride `verify.sh`, as
usual. First run on a Quest is still owed.

## Still owed

- First run on a Quest (a real llRequestPermissions
  asking for many permissions at once, every label
  readable before the grant).
- The wearer's own nameplate showing the active group
  (weak — our own plate is not drawn).
