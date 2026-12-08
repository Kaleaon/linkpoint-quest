# M6, step 113 — the profile view goes with the panel on Exit VR (Dec 8, 2026)

Landed Dec 8, 2026 (remote `9363d368012e354c1cc394f3aa89a3558ee9dccf`). Still UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

Step 112 closed the lure arm's hole and named the gap
itself: the pay and friend-request arms still rode out
the Exit-VR teardown un-cleared. The teardown resets the
views and the drafts, but a latched arm is state that can
fire — a PAY with an amount draft, an ADD FRIEND with a
message draft, an EDIT ABOUT / EDIT URL / EDIT 1ST LIFE
with text — and the profile view redraws on re-entry:
`formPixelsForFrame` draws it whenever `profileOpen`
stands, with no `imOpen` gate, so an armed button shows
lit and the second tap sends to a peer who may no longer
be the one the draft was typed for. The close-site audit
showed the hole is wider than the step-112 note named:
the profile-close block clears six arms and two pickers,
and the teardown cleared only the lure. This step closes
the profile view's whole family at the one site.

## What landed

- The teardown (`QuestVrActivity.kt`, `onVrClicked`):
  the Exit-VR block now mirrors the profile-close block
  (BACK from the profile), right after the step-112 lure
  block and before the chat view closes. The view closes
  — `profileOpen = false`, `profilePeer = null`,
  `profileStatus = ""`, the step-91 clock
  `profileRequestedAtMs = 0` (a closed view can never
  time out a request it no longer shows), the first-life
  tab `profileShowFirstLife = false` (a reopened profile
  always opens on the profile tab) — and every arm
  latched on it clears with it: the pay arm (step 49 +
  the step-107 memo: `payArmed`, `payDraft`,
  `payCursor`, `payMemoDraft`, `payMemoCursor`), the
  friend-request arm (step 80: `friendRequestArmed`,
  `friendRequestDraft`, `friendRequestCursor`), the
  own-about arm (step 86), the own-URL arm (step 87)
  and the own-first-life arm (step 98, each its armed
  flag + draft + cursor) — plus the two picture pickers
  opened over the profile (steps 100 + 101:
  `firstLifePictureOpen` / `profilePictureOpen` with
  their folder id, page, status, status error and
  loading folder). The step-112 teardown comment's
  named-gap sentence is gone — the gap is closed.
- The docs on the state say so now: the pay, lure,
  friend-request, own-about, own-URL and own-first-life
  arm docs each carry "Exit VR clears it too (M6 step
  113)", and the `profileOpen` doc carries "Exit VR
  closes it with the panel (M6 step 113)".
- Deliberately untouched: a payment already sent —
  `pendingPayment`, `pendingBuy`,
  `pendingObjectPayment` — is not cleared. The region
  connect persists across Exit VR (only a fresh login
  clears those), so a sent gift's, purchase's or object
  payment's confirmation still lands on the flat status
  line; clearing the pending record would orphan it.
  The profile record itself stands in the cache too — a
  reopen re-asks (step 85) — only the view's own state
  dies here.

## What is NOT here

- The other sub-views' flags still survive Exit VR: the
  pixel provider draws each sub-view whenever its own
  flag stands, regardless of its parent — dialog,
  question, pay-object, inspector, offer, friend,
  group-invite, group-notice, notice-composer,
  notice-attach, group-members, group-roles (+ powers
  view / powers editor / role create), membership,
  friends list, mute list, give-recipient, copy / move
  folder pickers, inventory, lure — and their arms ride
  the same hole on their own views: the group-pay arm
  (membership detail), the friend-add arm (friends
  list), the buy arm and the object-pay arm
  (inspector). Each is a named later chunk, view by
  view, in this step's shape — this step closes the
  profile view only.
- The group mask on the inspector stays unrendered — no
  free band left — and a manual refresh while our own
  profile is open stays a later chunk's layout decision.
- The -2 preset discrepancy: the grid's actual bytes for
  an unset price are unverified — a live-grid check
  settles it.
- Request a teleport / follow from a radar row: later
  chunks on evidence of the wire.

## Verification

ProbeHarness section 167 (2 checks, harness 2355 total):
the teardown assignments are activity code, so the
harness pins the state they must leave — a profile with
every arm armed renders every arm button lit (PAY,
OFFER TELEPORT, ADD FRIEND, EDIT ABOUT, EDIT URL on the
profile tab; EDIT 1ST LIFE on the first-life tab), and
the same profile with the arms cleared renders teal on
every button, byte-identical to a profile that was never
armed. One verify run, exit 0, "M2 verify OK", harness
2355, 0 failures, Android compile clean (pre-existing
warnings only, including the step-109 cosmetic `id ==
null` warning, now at QuestVrActivity.kt:9367), native
host tests green (probe 5/5 + 4/4, session 23/23 + 25/25,
swapchain 17/17 + 18/18, copy 22/22 + 23/23, frame 19/19
+ 20/20, sample 19/19 + 20/20, filament stub 13/13 +
  real 19/19, quad stub 36/36 + real 37/37, face stub 18/18
+ real 19/19). Full log (stdout only)
docs/verify-2026-12-08-m6-profile-exit-vr.log
(gitignored, local evidence). First run on a Quest still
owed.
