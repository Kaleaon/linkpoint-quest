# M6 step 891 — export landings judge the detail, chat-invite ACCEPT mirrors its line

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 890's candidate: the same transient family in
remaining root-view switches beyond these — offer /
friend-request export landings writing SAVED over a
detail switch (their step-855 guard judges generation
and owner, never the open detail, unlike the group
export's session judge), and the chat-invite list
ACCEPT arm across its status writers — for state
judging neither identity nor generation. Both halves
were real, and the group-invite export is the same
whole-log-with-a-detail shape as offer / friend, so
it joins the real set rather than waiting a step.

What already stood, now pinned:

- **The other export landings judge their surface.**
  IM judges the open peer and group the open session
  (step 855); chat and teleport-history have no detail
  sub-view to switch into, so generation + owner is
  the whole judge there. Every export's synchronous
  NOTHING TO SAVE / EXPORT FAILED answers in the list
  that tapped SAVE, in-view. The file write itself
  always stands — only the status landing is judged.
- **The chat-invite arm's switches stand.** BACK to
  the group list keeps the arm (ACCEPT? shows there;
  the confirm tap exists only in the list, and
  reopening selects the armed invitation and re-names
  it), a page change disarms (step 879), selecting a
  different row disarms, the group list's quick
  DISMISS drops the arm when it drops the armed
  invitation, a gone invitation's arm dies in render,
  and panel close / fresh login clear arm and line
  together. The accept landing judges the selection
  it finds (step 879), so a row switch during the
  POST keeps its own line.

The real set:

- **Three export landings wrote over a detail.**
  SAVE is list-only on the offer, friend-request and
  group-invite surfaces, but the landing judged only
  generation + owner: open a detail while the write
  is in flight and SAVED / EXPORT FAILED landed on
  the detail's status line — over its blank fresh
  line, its TYPE TEXT, even an ACCEPTED / DECLINED
  answer — and likewise over the chat view after
  BACK out of the list.
- **Re-tapping the armed chat-invite row unnamed
  it.** The row tap wrote the select line (TAP ACCEPT)
  while the arm for that same invitation stood, so
  the next ACCEPT tap fired with its naming line
  gone — the open-list path already re-named the arm
  in this exact state; the row tap did not.
- **A refused accept kept the arm unnamed.** NOT
  CONNECTED overwrote the arm line and left the arm
  latched, so reconnecting and tapping ACCEPT fired
  unseen. The NO CHAT INVITATION answers and a
  DISMISS likewise overwrote the line while an arm
  could stand (the dismiss dropped only its own
  invitation's arm).

## Fix

- The offer / friend / group-invite export landings
  add the surface to the step-855 judge: the view
  still open and no detail open (`offerOpen &&
  offerSessionId == null` and its two siblings).
  BACK from a detail to the exporting list before
  the landing still receives SAVED — that list is
  the surface that asked.
- The chat-invite row tap re-names the arm when the
  tapped row is the armed invitation (the open-list
  rule), and the select line otherwise.
- NOT CONNECTED, both NO CHAT INVITATION answers,
  the empty-list open, and DISMISS drop any standing
  arm before writing their line — the next ACCEPT
  tap re-arms and re-names, like every refused
  confirm in steps 885–890.

## Verify

Harness section 945 (10 checks, 9963 total): the doc
is referenced; the three landings judge their list
surface; the IM / group / chat / history judges
stand; the row re-tap re-names, the refusal and the
no-invitation / dismiss writes drop the arm; and the
stood pins above (BACK keeps and reopen re-names,
paging and row switch disarm, landing judges
selection) hold. Whole verify.sh: harness + Android
compile pass, native 127 expected (NDK gone).

Next: first Quest run (SAVE on the offer list, open
an offer before SAVED lands — the detail line stays
its own, BACK to the list shows no stale SAVED;
SAVE, BACK to chat, reopen — no SAVED over the fresh
list; arm a chat invite, tap its row again — the arm
line stands, ACCEPT fires named; arm offline, ACCEPT
— NOT CONNECTED, reconnect, ACCEPT — it re-arms and
re-names, nothing sends; arm one invite, DISMISS it
— ACCEPT reads unlit).
Candidate: same transient family in remaining
root-view switches beyond these (the notices /
membership sub-view status lines across landings
that judge identity but not a standing sub-view, and
any confirm named by a line another surface's
landing can write), for state judging neither
identity nor generation. Layer 2 still base-blocked.

## Landing

Remote 053f0a31ce3e99008d5ba530c31b31b7a8d666f3,
tree b7e204dc6ebdd66d8ac7f48ca81fd7dd07da719e
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 945, 10 checks, 9963 total; whole
verify.sh run 1 section 945 all 10 PASS, killed
SIGTERM mid-Android-compile (service restart); run 2
section 945 all 10 PASS, no FAIL, harness + Android
compile passed (set -e reached native), native 127
expected (NDK gone).
Local e660ff16. UNVERIFIED-ON-DEVICE.
