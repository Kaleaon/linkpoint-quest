# M6 step 897 — media-controls / pay confirms mirror their status lines

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 896's candidate: the same transient family in
remaining root-view switches beyond these — the
media-controls / pay sub-views' arms across their status
writers and landings, and any confirm named by a line
another surface's landing can write — for state judging
neither identity nor generation.

What already stood, now pinned:

- **The media-controls view carries no confirm.** PLAY /
  PAUSE / STOP / seek / history / volume act on the tap
  itself and report the session's decision on the one
  line; there is no arm a second tap would fire. The
  page-event callbacks (navigation, download, dialog,
  permission, progress, history, …) write that line only
  while the view is open on the very object the event
  names (`inspectObjectId == key.objectId`, object-media
  judged beside it) — identity-judged, never a stranger's
  line. Open clears the line, BACK / panel close / Exit
  VR / fresh login / region change close the view whole,
  and the excursion preserves a standing inspect confirm
  named on return, with the five notice landings behind
  it disarming (step 886).
- **The pay landings judge identity and disarm.** The
  payment notice writes the profile / membership line
  only on the peer / group it names and disarms the
  confirms with it, sparing a draft whose keyboard is up
  (steps 887 / 888); the object-pay notice does the same
  on the inspector (step 886). The three pay arms are
  radios on their surfaces, and every switch — BACK,
  panel close, Exit VR, fresh login, region change —
  closes or disarms them whole.
- **A preset tap and a valid DONE name themselves.** The
  object-pay preset tap writes the apply line (and
  deselecting blanks it), a valid custom DONE clears the
  preset and writes the apply line, and the PAY / SEND
  button labels carry the amount while one stands.

The real set:

- **Every refused pay confirm kept its arm.** On all
  three pay surfaces — the profile gift, the group gift
  and the object pay — the send refusals (PAYMENT IN
  FLIGHT, the validation refusal, NOT CONNECTED) and the
  keyboard-DONE refusals (amount, memo, custom amount)
  replaced the naming line (PAY L$ N TO …, memo
  included — the memo rides no button label) while the
  arm, drafts and selection stayed lit. Once the
  balance, the in-flight payment or the connection
  moved, the next PAY / SEND tap fired under a line
  naming neither amount nor memo — the refused-confirm
  shape steps 895 and 896 dropped on the parcel and
  inspect surfaces. The object-pay DONE refusal also
  left a standing preset selected, so SEND would have
  sent the preset under the typed amount's refusal.

## Fix

- `refuseProfilePay(text)` / `refuseGroupPay(text)` /
  `refuseObjectPay(text)` — each drops its arm, drafts
  and selection whole before writing the refusal, so the
  next tap re-latches and re-names instead of firing
  unnamed. All fourteen refusal sites route through
  them: three send refusals and two DONE refusals on
  each gift surface, three send refusals and the DONE
  refusal on the object pay. The helpers also shrink
  the click / DONE handlers, which sit at the JVM
  method limit (step 894).

## Verify

Harness section 951 (10 checks, 10023 total): the doc is
referenced; the helpers disarm before writing; the send
and DONE refusals route through them; and the stood pins
above (media no-confirm and identity-judged callbacks,
the excursion and landing disarms, switch closes) hold.
Whole verify.sh: harness + Android compile pass, native
127 expected (NDK gone).

Next: first Quest run (arm PAY, type amount and memo,
DONE, go offline, tap PAY — NOT CONNECTED, PAY unlit,
reconnect, tap PAY — keyboard fresh, nothing pays; arm
a group PAY, let a payment land in flight, tap PAY —
PAYMENT IN FLIGHT, PAY unlit; select an object-pay
preset, type a custom amount over balance, DONE — the
refusal stands, preset unlit, SEND sends nothing; open
media controls with an inspect confirm armed, BACK —
the confirm still stands named).
Candidate: same transient family in remaining root-view
switches beyond these (the inventory / radar / chat
sub-views' arms across their status writers and
landings, and any confirm named by a line another
surface's landing can write), for state judging neither
identity nor generation. Note onPanelClick is at the JVM
method limit — new inline click logic needs helper
extraction (prefer shrinking it). Layer 2 still
base-blocked.

## Landing

Landed Dec 27, 2026 as remote d84146445d18afd1bd0522d64e167f1074abee89 (tree 7cb652ff5acb0bf8ba845890615e9583c9555f3c, verified local=remote). Whole verify.sh: section 951 all 10 PASS, no FAIL, harness + Android compile passed, native 127 expected (NDK gone). UNVERIFIED-ON-DEVICE.
