# M6 step 340 — group-pay label fits whole

Landed Dec 14, 2026. Remote: a62a5fbc.

## Why this step

Survey of the remaining bare centred labels after
step 339 fitted the dialog and preset buttons: the
membership detail's PAY button drew its armed label
bare at value type in a quarter button holding 11
chars at the default panel, while the group-pay
draft caps at PAY_AMOUNT_MAX_LENGTH = 9 digits — so
a five-digit draft's 12-char label ("PAY L$ 99999")
already ran past both button edges, and the 16-char
maximum ran well past. The amount the wearer is
about to send was clipped by its own button.

Surveyed and dropped, verified against their
sources: the profile PAY label (its 214 px button
draws at composer type, holding 18 — the 16-char
maximum already stands whole there), the 99+-capped
badge labels (FRIENDS in its 176 px line-type button,
INVITES / MUTED in their 240 px value-type buttons),
and the fixed quarter labels beside PAY (ACTIVATE /
NOTICES / LEAVING, all inside the 11-char quarter).

## What landed

- The group-pay label steps down via
  `centredTextScale` from base type 3 over the button
  width, capped at that scale's span and vertically
  centred in the button. A label of 11 chars or fewer
  (a four-digit draft or less, and "PAY" alone) draws
  exactly as before; the 16-char maximum stands whole
  at scale 2, which holds 17.
- No new state, no wire/trunk change, so no SEAM
  entry is owed.

## Verification

ProbeHarness section 394 (10 checks, harness 4677
total): the maximum draft stepping down with head
and tail whole on a rendered panel, the 11/12
boundary, a short draft and "PAY" alone unchanged,
two maximum drafts staying distinct, the draft cap
bounding the label, and the profile / badge / quarter
drops proven bounded. The section lives in
tools/ProbeHarnessGroupPayLabelFit.kt, compiled
beside ProbeHarness.kt by verify.sh, like sections
332–393.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — remaining
take(maxChars) sites are wrapped lines / short fixed
lines; the profile PAY label and the capped badge
labels are now proven bounded.
