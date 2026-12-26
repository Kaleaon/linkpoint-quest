# M6 step 875 — profile arms judge their peer, every status flag dies with its line

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 874's candidate: the same transient family in the
remaining status flags (membership/profile/notices and
other sub-view lines blanked without their flag) and
profile arms across peer switch — state judging neither
identity nor generation.

What already stood, now pinned:

- **The profile BACK close disarmed everything** (pay,
  lure, request, friend-request, notes, own-about/URL/
  first-life, both picture pickers), and step 874 made
  `openProfile` disarm the pay arm; notes, tabs, picks,
  classifieds and the about filter already reset there.
- **Most status blankings cleared their flag**; step 874
  fixed chat/IM/group/friend-list.

The real set:

- **The lure and friend-request arms survived a peer
  switch.** The PARTNER row opens the partner's profile
  in place. The lure arm stored its target but
  `offerTeleportFromProfile` never compared it to the
  open peer, and the friend-request arm stored no target
  at all — so a teleport-offer or friendship message
  armed (and typed) for one resident sent to the partner
  on the second tap.
- **The request arm, own-profile edit arms and picture
  pickers likewise stood** across `openProfile`, though
  BACK cleared them all.
- **93 status blankings left their error flag standing**
  across 24 lines: roles (21), members (12), notices (6),
  group-invite (5), membership (5), capture (5), titles
  (4), offer (4), friend (4), request (4), lure (4),
  mute-list (3), profile (2), inventory (2), sit (2),
  friend-rights (2), and one each of accounts, inspect,
  move-folder, copy-folder, task-copy-folder,
  give-recipient, dialog and question. The next non-error
  line on those views would draw red.

## Fix

- `openProfile` mirrors the BACK close's arm set: lure,
  request, friend-request, own-about, own-URL and
  own-first-life arms disarm with their drafts, and both
  picture pickers close whole. Opening any profile —
  partner in place included — starts with no arm
  standing; the first tap on OFFER / ADD FRIEND latches
  fresh for the peer actually open.
- Every `xStatus = ""` in the activity is now followed
  immediately by `xStatusError = false` where that flag
  exists — all 93 remaining sites, no exceptions left
  for a later step to find.

## Verify

Harness section 929 (10 checks, 9805 total): the doc is
referenced; `openProfile` disarms lure/request/friend/
own arms and closes both pickers; no blanked status
keeps its flag (scanned over every `*StatusError` name
in the activity, not a hand list); the send paths still
latch and clear as before. Whole verify.sh: harness +
Android compile pass, native 127 expected (NDK gone).

Next: first Quest run (arm OFFER + type a message, tap
PARTNER, tap OFFER — keyboard opens fresh, nothing
sends; same for ADD FRIEND; red status on roles/members/
notices, BACK + reopen — no red stands).
Candidate: same transient family in non-blank status
assignments set without their flag, and arms across
group/membership detail switch beyond group-pay, for
state judging neither identity nor generation.
Layer 2 still base-blocked.

## Landing

Remote 044b797babb6b1d16b58ae4088bcd47821f9c87c,
tree 0f7b6c2ef76c04a757172d5966d2f551044fdab9
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 929, 10 checks, 9805 total; whole
verify.sh section 929 all 10 PASS, no FAIL, harness +
Android compile passed (first run OOM-killed 137 and
second SIGTERM on a VM reboot, both in harness
compile; third clean), native 127 expected
(NDK gone). Local 0e45d736. UNVERIFIED-ON-DEVICE.
