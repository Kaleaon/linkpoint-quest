# M6 step 136 — the active group on the flat status line

Dec 8, 2026 (remote 28e90de7). The named later chunk from step 56
(docs/M6-GROUP-ACTIVATE.md): "The active group is not shown
on the nameplate or the flat status line yet: the membership
view names it, and the wearer's own nameplate is a later
chunk." The membership detail is where the tag is set; this
step puts it where the wearer reads it without opening a
view — the flat status line's group part, beside the group
chat line. Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The pure-Kotlin `activeGroupStatusLine` (`VrGroupActivate.kt`):
  " — Group: \<name\>" while a tag stands, "" otherwise. The
  name is the membership's — the grid's name for the group, or
  `GROUP_FALLBACK_NAME` ("Group chat") while the grid never gave
  one (`MembershipEntry.displayName`) — so the line never
  invents a name and never prints an id. A tag whose group is
  not in the membership reads "" (a stale tag shows nothing).
  The line is by id, never by name: a group sharing the tag's
  name does not stand in for it — two groups sharing a display
  name stay distinct tags, the step-56 rule.
- The activity's `activeGroupLine()` (`QuestVrActivity.kt`),
  riding `loopLine()` right after the group chat line
  (`groupLine()`): the tag's part is " — Group: Titan Family"
  where the chat line is " — Group Titan Family: \<latest\>" —
  the colon's place tells the two apart at a glance.
- The toggle refreshes the flat line: `activateGroupFromMembership`
  posts `runOnUiThread { renderStatus() }` on both successful
  sends (activate and deactivate). The toggle runs on the frame
  loop's thread (the panel click dispatch), so the re-render
  posts — a failed send posts nothing, because nothing changed.
- The stale-tag hole, closed: the wholesale `AgentGroupDataUpdate`
  rebuild (`onAgentGroupData`) never cleared the tag when its
  group dropped from the list — only the `LeaveGroupReply` path
  did — so the step-56 claim ("a group that left the list can
  never be the active one — the activity clears the mark when
  the membership drops") was true for a leave and false for a
  list that no longer names the group. The rebuild now clears
  the tag when its group is no longer a member, beside the
  rebuild itself, and the re-render the handler already posts
  carries the cleared line at once. The leave-reply clear and
  the fresh-login clear stand unchanged; the three clear sites
  are now leave / wholesale drop / fresh login.

No new wire, no trunk file changed, so no SEAM entry is owed.
The `ActivateGroup` send (Low 368) is step 56's, unchanged.

## What is NOT here

- The wearer's own nameplate showing the active group (the
  step-56 chunk's other half, still open): our own plate is
  not drawn, and the value is weak — a plate floating above
  the wearer's own head is out of view in first person, and
  other residents' viewers draw the wearer's plate from their
  own presence, not from this viewer. Drawing it would need
  two-line plates (name over group title) plus the wearer's
  own head position plumbed into the scene — a bigger design
  than a status-line part. The flat line is the surface that
  actually tells the wearer their tag stands.
- The group title on the line: the title (step 134) is which
  role speaks inside the group, not the group itself — the
  line names the group; the title stays on the membership
  detail, where its picker lives.
- A tag for a group the wearer never joined: the toggle only
  ever fires from the membership detail, and the line only
  ever names a member — a stale tag reads "" until the next
  membership update clears it.

## Verification

Host-verified by ProbeHarness section 190 (7 checks, harness
2628 total): the model (no tag reads ""; the tag's group
named with the flat line's part shape; a blank-named tag
falling back to "Group chat"; a tag whose group left the
membership reading ""; resolution by id, never by name — a
same-named group with another id stands in for nothing; the
line following the tag through activate and deactivate; a
tag on an empty membership reading ""). The activity wiring
(the `loopLine()` part, the two render posts, the wholesale
clear) is covered by the Android compile, not the harness —
the status line is a View's text, not panel pixels, so no
render check can pin it.

## Still owed

- First run on a Quest.
- The wearer's own nameplate showing the active group (weak —
  our own plate is not drawn).
- The group mask on the object inspector (no free band left).

## Next

Unlisted — the active group now reads on the flat status line
as well as the membership detail; the next genuinely workable
M6 piece is the next run's call.
