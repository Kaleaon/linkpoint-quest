# M6 — xfer abort (step 373)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

`Messages.abortXfer` (AbortXfer, Low 157) sat
vendored with no caller. Both Xfer downloads in
the shell — the mute-list seed fetch (step 36)
and one object's contents fetch (step 189) —
abandoned a broken download silently: a packet
gap, a first packet with no size prefix, an
out-of-range announced size, an overrun past the
announced size, or the 1 MiB shell guard failed
the fetch locally and sent nothing, leaving the
simulator retransmitting unconfirmed packets
until its own retry window ended the transfer.
Opening another object's contents likewise
reset an in-flight contents download without
telling the simulator. The old comments said so
plainly ("no abort is sent — the simulator's own
retry window ends the transfer"); this step
closes that.

No new wire, no trunk change, no SEAM entry:
the builder was already vendored, and both
fetches already return their sends through
`RegionConnect`'s deliver arms, so an abort
rides the same path as a confirm.

## What landed

- `MuteListFetch.kt`: `XFER_ABORT_RESULT` (0)
  and `xferAbortSend(xferId)`, the shared abort
  send. The message layout
  (message_template.msg / the SL wiki's
  AbortXfer page) is XferID + Result with no
  code table vendored anywhere in this tree, so
  no reason code is claimed — 0, rather than an
  invented one. The simulator ends the transfer
  on the id; nothing here reads a Result back
  (the inbound arm keys on the id alone).
- Both fetches: every abandonment inside
  `onPacket` where the final packet was NOT
  confirmed — gap, no size prefix, out-of-range
  size, overrun, 1 MiB guard — now returns the
  AbortXfer send beside its failure. The rule
  is exact, and its edges are pinned:
  - a truncated EOF is confirmed and then
    failed, so no abort follows it — the
    simulator already finished (the confirm
    itself was dropped on this path before this
    step; it now rides the failure);
  - a packet for another xfer id is ignored, no
    abort (it is not our transfer to end);
  - a simulator abort fails the fetch and is
    never echoed back.
- `TaskInventoryFetch.abandon()`: abandoning
  while the circuit stands (the wearer opened
  another object's contents) sends the abort
  for a download in flight, sends nothing for a
  request not yet answered (no xfer exists yet),
  and resets either way with the id counter
  unmoved back. `RegionConnect
  .requestTaskInventory` delivers it where it
  used to reset silently. The circuit-teardown
  resets stay silent — there is no circuit left
  to abort on. The mute fetch has no
  abandon-while-alive path, so it gains none.
- Status wording is untouched: the fetches
  still fail with the same reasons, and nothing
  claims the grid confirmed anything — the abort
  is send-first housekeeping, never a status
  line.

## Survey

Parity survey this run: 145 `Messages` functions,
25 never called outside `Messages.kt` (three are
helpers — `extractGroupNameFromInvitationText`,
`parseOrThrow`, `uuidCrc` — leaving 22 builders).
Picked `abortXfer`: an existing surface (both
fetch state machines), no money, no ownership,
no guessed flags — the one open value, Result,
is sent as 0 with no code claimed (above).

Dropped, with reasons:

- `objectDelete` — the inspector already deletes
  our own objects via DeRezObject-to-trash
  (step 169, two-tap arm, owned-only); the
  ObjectDelete wire would duplicate that surface
  with a `force` flag whose semantics nothing
  here grounds.
- `agentCachedTexture` / `agentSetAppearance` —
  no cached-texture or visual-params surface;
  sending empty or invented wearable data risks
  the avatar's appearance.
- `soundTrigger` — the sound preview is local
  playback by design (step 181); no surface asks
  the grid to trigger a sound.
- `pickInfoUpdate` / `pickDelete` — pick decodes
  stand (`AvatarPicksReply`, `PickInfoReply`)
  but no PickInfoRequest wire is vendored to ask
  for a pick, and no picks surface exists.
- `parcelBuy` / `parcelDeedToGroup` /
  `parcelReclaim` / `objectSaleInfo` — money and
  ownership.
- `objectFlagUpdate` / `parcelPropertiesUpdate`
  — guessed permission/parcel flags (the latter
  also carries sale and pass prices).
- `agentDataUpdateRequest` — no AgentDataUpdate
  decode stands to receive an answer.
- `estateOwnerMessage` — no estate-owner surface
  (the covenant view is read-only).
- `objectAdd` / `rezObject` /
  `multipleObjectUpdate` / `objectShape` /
  `objectImage` / `objectExtraParams` /
  `modifyLand` — build/rez/terraform chunks, not
  one step.

Inbound check: the undispatched decodes are
rendering chunks (`AvatarAppearance`,
`TerrainLayer`, `GenericStreaming`), replies
nothing here can request (`AvatarPicksReply`,
`PickInfoReply`, `AvatarClassifiedReply`), and
`SimulatorViewerTime` (the environment reads
wall-clock by design). Nothing smaller and real
stood there.

## Verify

Harness section 427
(`tools/ProbeHarnessXferAbort.kt`), 12 checks:
the abort wire (reliable, id, result 0); mute
gap / no-prefix / out-of-range / overrun aborts;
truncated EOF confirms with no abort; stray
packet and simulator abort send nothing back;
contents gap and overrun aborts; truncated
contents EOF with no abort; abandon aborts and
the counter keeps moving; abandon before any
download sends nothing. UNVERIFIED-ON-DEVICE.

## Landing

Step 373 landed on GitHub main as
`2cb99f35defe8f01f6da8ebbb0618d769f49a401` (tree
`1aa81e298a31db89fa23d343982ee00c8f7bc145`, verified
against the local tree). Verify: run 1 exit 1 —
the two truncated-EOF checks caught that the
confirm was dropped on that path, fixed in-step;
run 2 exit 0, "M2 verify OK", all 12 new checks
PASS, 5050 total. UNVERIFIED-ON-DEVICE.
