# M6 step 873 — drafts judge their conversation across panel close and the radar switch

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 872's candidate: the same transient family across
panel close and the radar switch — radar objects and
sound arms, chat sub-view drafts — for state judging
neither identity nor generation.

What already stood, now pinned:

- **The lure and request arms disarm** on every radar
  close, the chat switch and a radar row opening a
  thread (steps 112/123): no standing teleport message
  fires later by surprise.
- **The objects list closes whole**: filter and page
  clear on BACK, panel close and radar close (step
  221), the Area Search clears with it (step 143), and
  its rows are the live snapshot's, re-read per frame
  — no stored object is judged after a switch. Its
  status stands across a panel close deliberately
  (step 115, the send-names rule).
- **The radar filter stands across a RANGE flip**
  (step 233): the same residents at another radius;
  the page resets on the flip as it always has.
- **Chat, IM and group drafts stand across a panel
  close** (steps 2/4/6), and the sound settings stand
  across every close (stored, step 183). Neither is
  broken here.

The real set:

- **The IM and group composers each held one ownerless
  draft.** Text typed in one thread stood in the
  composer of the next thread opened — from the thread
  list, the friends list, a radar row, or the group
  session list — and SEND delivered it to that
  correspondent. The step-241 log filter already
  refuses exactly this leak ("never leaks to another
  correspondent"); the draft itself still made it.
- **`closeChatPanel` never closed the sound view.**
  It is the radar's sub-view, and the panel close is
  the one close every leg rides: Exit VR cleared the
  sound view again by hand after it, the chat switch
  and radar close cleared it themselves, but the radar
  reopening through `closeChatPanel` did not — the
  invariant lived in the callers, not the close.
- **Radar and sound status error flags stood** after
  their lines blanked (panel close, radar close, RANGE
  flip, chat switch, sound DONE, Exit VR, fresh login),
  step 872's inspector-flag shape on the radar family;
  the radar status itself also stood across the chat
  switch and a radar reopen.

## Fix

- `VrConversationDrafts` (xr, pure): the standing draft
  beside its owner conversation, other conversations'
  drafts stashed by id. Opening a conversation stashes
  the standing draft under its own owner and stands
  the opened one's (blank when none); switching back
  restores it whole, cursor included, so the deliberate
  stand-across-close survives per conversation. Send
  clears the standing draft and its stash; Exit VR and
  a fresh login clear the whole state, as they always
  cleared the single draft. Draft text is redacted in
  `toString` like a credential. Every IM open (thread
  list, friends list, radar row) and the group session
  open key the draft before the peer/session stands.
- `closeChatPanel` closes the sound view whole (view,
  status, error flag) beside the radar block; the
  settings stand. Radar/sound error flags clear beside
  every blanked line, and a radar fresh visit and the
  chat switch clear the radar status with its flag.

Deliberate stands: drafts across panel close (now per
conversation), the radar filter across RANGE, the
objects status across panel close, sound settings,
sent messages.

## Harness

Section 927, 10 checks: doc referenced, a draft never
crossing threads and restoring whole, reopen/blank/
sent stash discipline, redacted text, every IM/group
open keying the draft, send and teardown on the model,
drafts standing across panel close, panel close
closing sound whole, radar close and RANGE clearing
error flags, and the arms/stands pinned.

## First Quest run

Type an IM draft to one resident, BACK out, open
another resident's thread: the composer is empty;
return to the first: the draft stands with its caret.
Same across two group sessions. Open the radar's
SOUND view, Exit VR, re-enter and open the radar: the
radar list shows, not the sound view. Provoke a radar
error line, flip RANGE and close/reopen the panel: no
red status stands over the fresh list.

## Landing

Remote 536c1923ed8757b1daee16a8263bd51d1c1eac0b,
tree 3f87852c0072e6964d9266aee2c5172776fa5874
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 927, 10 checks, 9785 total; whole
verify.sh section 927 all 10 PASS, no FAIL, harness
+ Android compile passed, native 127 expected
(NDK gone). Local 2284318c. UNVERIFIED-ON-DEVICE.
