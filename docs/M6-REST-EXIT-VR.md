# M6, step 115 — the rest of the panel views go with the panel on Exit VR (Dec 8, 2026)

Landed Dec 8, 2026 (remote `902fa34f7b39a41395867b9f21c2bb2006a3d5a7`). Still UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

Step 114 closed the chat-panel family at the one site
and named the gap itself: the views neither the teardown
nor `closeChatPanel` closed still survived Exit VR — the
object-pay view, the group-notice view, the notice composer
and its attachment picker, the group-members view, the
group-roles views, the membership list view, and the
mute-list view, with the group-pay and object-pay arms on
their own views. This step closes the whole remaining
family, each view with its own close block, in step 114's
shape, view by view.

## What landed

- `closeChatPanel()` (`QuestVrActivity.kt`) gains the
  close blocks, so every remaining view closes with the
  panel — and, since the teardown calls `closeChatPanel`,
  on Exit VR with it:
  - The object-pay view (M6, step 109): its own close
    block, `closePayObjectView()` — the selection, the
    draft and the status clear with the view, so reopening
    starts from the price's suggestion again. A payment
    already sent is untouched — its confirmation still
    lands on the inspector's status line.
  - The mute-list view (M6, step 37): open flag + row.
  - The membership list (M6, step 55): open flag, group,
    page — plus the leave arm (`groupLeave =
    GroupLeave.EMPTY`), which disarms on the view closing
    (the step-54 doc's rule, the FriendRemove arm's
    precedent: a live confirm never stands while the panel
    is down). The in-flight leave (`leavingGroupId`) is
    untouched — the reply still lands — and the tag
    (`activeGroup`) stands: account state, not view state.
  - The group-notices view (M6, step 57): open flag,
    group, notice, page.
  - The notice composer (M6, step 61): only the view flag
    closes. The DRAFTS stand, across a panel close and
    across Exit VR — the step-61 doc's explicit rule, a
    deliberate exception for a long-form draft (re-entering
    VR returns to the same login), clearing only on a fresh
    login, a group leave, or a successful send.
  - The attachment picker (M6, step 62): open flag,
    folder, page, status, loading marker. The picked
    attachment stands with the composer's draft — it is
    part of the notice being composed.
  - The group-members view (M6, step 66): open flag,
    group, member, page — plus the role-assign picker
    (M6, step 67), which opened over the member.
  - The group-roles view (M6, step 70): open flag, group,
    role, page — plus the powers view (step 71), the
    delete arm (step 73, the view-closing disarm), the
    rename draft (step 73 — it clears on the detail
    closing, so a draft for a role nobody is looking at
    anymore never applies to another one), the
    description / title drafts (step 75 — BACK clears the
    edit state with the view), the role-creation composer
    (step 74 — only the view flags and the picker's page
    close here; the draft stands across a panel close,
    the chat draft's rule), and the powers editor (step
    76 — BACK returns to the powers view with the draft
    cleared, so the panel closing is the editor closing).
- The teardown (`onVrClicked`) clears what
  `closeChatPanel` keeps across a panel close, because
  Exit VR ends the session (the step-114 rule):
  - The five statuses with their error flags —
    membership, notices, members, roles, mute-list — each
    naming a send that already landed or failed ("LEFT
    <name>", "SENT — <subject>", "EJECTED <name>",
    "RENAMED <name>", "UNMUTED <name>", or the refusal).
    The stores stand, so the wearer reads the result again
    from the views next time.
  - The group-pay arm (M6, steps 108/109): armed flag,
    amount draft + cursor, memo draft + cursor. A standing
    payment draft can never fire later by surprise (the
    memo doc's rule), and the arm is unsent text from the
    old VR session — `closeChatPanel` leaves it standing
    across a panel close (the step-108 doc's explicit
    rule), but Exit VR ends the session, so it dies here.
    A payment already sent is untouched.
  - The role-creation draft (M6, step 74): name, cursor,
    picked powers — a short draft, the chat draft's rule
    (the step-74 doc's own words).
- Deliberately NOT cleared, and why:
  - The notice composer's drafts, status and picked
    attachment: the step-61 doc says they stand across
    Exit VR. That sentence was written when the notices
    view itself survived Exit VR, but it is explicit and
    it names Exit VR — and it is the only draft the docs
    except from the session-end rule, for the long-form
    reason. Step 115 honors it rather than re-litigating
    it; if Joe wants notice drafts to die with the
    session like the chat drafts, that is one line in the
    teardown and a doc correction.
  - The leave arm in `closeChatPanel`: the pay-group doc's
    "like the leave arm" aside reads the other way — the
    leave arm follows its own doc ("closing the group view
    disarms outright") and the FriendRemove precedent and
    disarms in `closeChatPanel`, while the group-pay arm
    follows its own explicit rule and stands across a
    panel close. Both readings are recorded here so a
    later run can see the tension instead of re-deriving
    it.
  - The request-dedup sets (`noticesListsRequested`,
    `noticesBodiesRequested`, `membersListsRequested`,
    `rolesListsRequested`): they guard in-flight and
    asked-for requests, and the open path itself un-marks
    a request that never went out, so a reopen retries —
    clearing them in the close would only duplicate that
    discipline. The pixel caches (`last*Pixels` /
    `last*State`) stand too: they are keyed by the state
    they were rendered from.
  - The in-flight markers (`leavingGroupId`,
    `pendingObjectPayment` + `objectPayNotice`): the
    replies still land — the leave reply handler reads
    `leavingGroupId`, and the object-pay confirmation
    lands on the inspector's status line. The flat
    status-line notices (`groupLeftNotice`,
    `memberEjectedNotice`) stand for the same reason.

## What is NOT here

- The group mask on the inspector stays unrendered — no
  free band left — and a manual refresh while our own
  profile is open stays a later chunk's layout decision.
- The -2 preset discrepancy: the grid's actual bytes for
  an unset price are unverified — a live-grid check
  settles it.
- Request a teleport / follow from a radar row: later
  chunks on evidence of the wire.

## Verification

ProbeHarness section 169 (3 checks, harness 2360 total):
the teardown assignments are activity code, so the
harness pins the state they must leave — a set status
shows on the status line of the membership, notices,
members, roles, mute-list and object-pay views, and a
cleared one shows nothing there, like a view that never
reported; a typed notice-composer draft shows in its
subject and message boxes in VALUE_TEXT, and a cleared
one reads the "SUBJECT - TAP TO TYPE" / "MESSAGE - TAP
TO TYPE" hints in LABEL_TEXT like a composer never typed
into; a typed role-create name shows in its box, and a
cleared one reads "ROLE NAME - TAP TO TYPE" the same way.
First run on a Quest still owed.
