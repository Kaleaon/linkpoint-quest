# M6 step 534 — container log secret toString

UNVERIFIED-ON-DEVICE.

## Survey

The entry words hid their message text
(steps 503/505), but the log, queue and
state containers still used generated
toStrings and nested every entry whole.
`VrLureLog` and `VrTeleportRequestLog`
printed their entry maps — sender names
included, though the entry words hide
the lure / request text — and
`VrScriptDialogs` printed its queue,
object and owner names included, though
the entry word hides the dialog
message. `VrSitState` printed its full
sitting / touched object ids beside the
nested sit camera (step 523), and
`TeleportRetryState` nested the stored
request whole — landmark / lure ids
included, though step 526 hid the
location spot. The two region outcome
words, `RegionConnectResult.Failed` and
`RegionChange.Failed`, printed their
reason verbatim, and that reason can
carry grid / simulator text (a kick
reason). Any log, status word or bug
report interpolating one of those
values directly named who had written
to the wearer, what they were sitting
on, where a retry would go, or why the
grid had refused them.

Shell-owned files only
(`quest/xr/VrTeleportLure.kt`,
`VrTeleportRequest.kt`,
`VrScriptDialog.kt`, `VrSit.kt`,
`VrTeleportRetry.kt`,
`quest/session/RegionConnect.kt`);
docs/SEAM.md pins none of them, so no
SEAM entry is owed, and no vendored
trunk type is touched. The wire
`Incoming` words in the SEAM-pinned
`core/net/Messages.kt` were surveyed
and left alone for that reason.

## Change

- Seven types now override toString
  redacted: entries stand behind their
  counts, the sit ids and camera and
  the stored retry request behind
  their presence, and the Failed
  reasons behind their lengths; latest
  ids, unanswered counts, poses, local
  ids, confirmation time, retries and
  the stale-failure window stay for
  diagnosis. Fields are untouched, so
  the panels, connect and retry read
  the same values as before.
- The step-503/505/523/526/531 harness
  checks that read the nested words
  through these containers still pass;
  the override counts in the crossing,
  region, settings-capture and
  teleport-destination harnesses now
  include the new words.
- Judged public, left alone: the
  id/flag-only arm and tap words, the
  fixed viewer labels (group powers,
  keyboard keys, media row labels),
  `Connected` / `Crossed` (their nested
  `RegionInfo` word is already
  redacted, step 531), the constant
  finger template, and the array words
  whose generated form is an identity,
  not contents.

## Verification

Harness section 588, 8 checks: lure
log, request log and dialog queue
words hide their entries with counts
(and latest / unanswered) kept; sit
state hides its full ids and camera
with pose and local ids kept; retry
state hides the stored request with
retries kept; both Failed words hide
the reason with its length kept; all
seven overrides stand in source.
Fields intact throughout. No check
claims a session ran on a headset.

## Landing

Step landed Dec 19, 2026: remote
5060934f3caf086520b297b3da800a4f1cceb8a2,
tree 4fe26d0d04c482fd0d8291a04bf609d1f0a1d135
(remote = local, verified). Sync
gate OK on head 869a6be822; standing
422 on ref-create; patch_ref 200;
head re-read separately. Verify run
1 exposed stale older-harness checks
(count-form container words and
override counts in the script-dialog
and teleport harnesses) plus one
unrelated kick timing flake; those
checks were updated and run 2 passed
the harness whole (section 588, 8
checks; 7002 total) and the Android
compile, native exit 127 (NDK gone,
expected). UNVERIFIED-ON-DEVICE.
