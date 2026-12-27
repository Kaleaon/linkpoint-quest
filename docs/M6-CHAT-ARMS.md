# M6 step 881 — chat arms mirror their closes

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 880's candidate: the same transient family in
remaining chat-view switches beyond these — chat
composer/filter arms across panel switches and landings
writing chat status over a switch — for state judging
neither identity nor generation.

What already stood, now pinned:

- **The composer draft** stands across panel close,
  fresh open, radar switch and every sub-view trip
  (closing is not discarding unsent text); it clears on
  SEND, Exit VR and fresh login. Keyboard edits type it
  in place; DONE returns to the chat view. No cancel
  edit exists to strand it.
- **The log filter** (query + draft + cursor) stands
  across sub-views and as lines arrive, deliberately;
  it clears wherever the chat view closes, on every
  fresh open and on fresh login, page with it. The
  filter keyboard can only be up from the chat view and
  the panel close clears the field with it, so DONE
  never applies under a view that left (a dialog
  auto-opening over it leaves the chat underneath, where
  the filter stands by rule).
- **Export and balance landings judge their own
  identity**: SAVE by generation + login session (step
  855), the balance reply and its timeout by the asking
  line + the request clock (steps 106/845). A landing
  while a sub-view is up writes the chat view's own
  line, which the wearer returns to — the draft/filter
  rule, not a switch overwrite. Fresh login clears
  draft, status, filter, page and the balance clock;
  Exit VR clears draft and status through the panel
  close plus its own set.

The real set:

- **The chat status survived the panel close.** Close
  and fresh open cleared the filter and the page, but
  not the status — so the filter's count, TYPE TEXT,
  SENT ON CHANNEL or NOT CONNECTED stood over the
  reopened whole log, naming a filter that no longer
  stood. Every sub-view's fresh open clears its own
  status (IMS/GROUPS since step 880, offers, friends,
  teleport, ledger); the root view was the odd one.
- **A SAVE landing wrote over a close/reopen.** The
  export generation judged a newer export and the
  session judged a fresh login, but nothing judged the
  panel switch: SAVE, DONE, Y, and the slow write's
  SAVED / EXPORT FAILED landed on the fresh view. The
  IM/group exports never had this — their panel close
  clears the conversation the landing judges; the chat
  view has no conversation identity to judge.
- **Clearing the status naively would strand the
  balance ask**: its narration is the line the reply
  landing and the timeout tick judge, and its clock
  dims BALANCE while out. The close must clear the
  line without cancelling the request, and the fresh
  open must re-stand the narration from the clock —
  else a reopened view shows a dimmed BALANCE over a
  blank line and NO ANSWER can never surface.

## Fix

- `closeChatPanel` clears `chatStatus` /
  `chatStatusError` with the filter and page, and
  bumps `chatExportGeneration`, so a SAVE landing
  after a close/reopen drops its line (the file write
  stands, step 855's rule). Exit VR and the radar
  switch ride the same close.
- The fresh open (`onChatToggle`) mirrors the close:
  status blank over the whole log — except a balance
  ask still out, whose ASKING narration re-stands from
  its clock, so the landing clears it and the timeout
  can still name NO ANSWER. A refresh that expired
  while the panel was down resolves silently (the
  tick judged the cleared line and dropped the clock),
  like every other status the close clears.
- The draft, filter-across-sub-views and landing
  judging above are unchanged.

## Verify

Harness section 935 (8 checks, 9863 total): the doc is
referenced; the close clears status and bumps the
export generation; the fresh open mirrors it and
re-stands the balance narration; export/balance
landing judging, draft and filter stand/clear sets,
and the filter DONE / keyboard-close pins stand.
Whole verify.sh: harness + Android compile pass, native
127 expected (NDK gone).

Next: first Quest run (filter the log, DONE out, Y
back in — whole log, blank status; SAVE, DONE, Y at
once — no SAVED over the fresh view, file still
written; BALANCE, close, reopen while asking — ASKING
stands, reply clears it; let it age out closed —
reopen blank, BALANCE live).
Candidate: same transient family in remaining
root-view switches beyond these (radar view
status/filter arms across chat/radar switches and
landings writing radar status over a switch), for
state judging neither identity nor generation. Layer 2
still base-blocked.

## Landing

Remote 587cb1ebe6aef017d54b4d9f3cc77c9ff7995aa6,
tree 9090bd78bb09f43ca3c0b8f8557e8b0416429d42
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 935, 8 checks, 9863 total; whole
verify.sh section 935 all 8 PASS, harness +
Android compile passed (set -e reached native),
native 127 expected (NDK gone). Earlier runs:
two section-935 harness-marker FAILs (fixed) and
unrelated connect timing FAILs under concurrent
load, a different one each run; final run clean.
Local 205cada7. UNVERIFIED-ON-DEVICE.
