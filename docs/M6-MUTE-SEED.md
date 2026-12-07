# M6, step 36 — the grid mute-list seed fetch (Dec 6, 2026)

Remote: c89eb5cc348051cfc7807a5acd9f1dc1d50fdf65 (tree 687c11a2b587523669a8752903a24a837f2a81a5, parent 019a69f4bb4b8b1f485de60943a5ed183396d5af).

A mute made on the flat viewer now suppresses in VR
too: on every connect the shell asks the simulator
for the resident's mute list and merges its object
entries into this login's mute set — so the dialogs
and permission requests a muted object would send
never reach the queue at all. The seed is a merge,
never a replace: a mute made in VR before the seed
lands survives it, and the seed never unmutes
anything.

## The wire

- `MuteListRequest` (Low 262): reliable, agent data
  + the CRC of the list we have cached
  (`MuteListCodec.crc32`, 0 when we have none). The
  simulator answers one of three ways:
  - `UseCachedMuteList` (Low 319): our copy is
    current — seed from the cache, no download.
  - `MuteListUpdate` (Low 318): a file is ready —
    the announcement carries its filename.
  - a `GenericMessage` with method `"emptymutelist"`:
    the list is empty — seed empty.
- `RequestXfer` (Low 156): reliable, the viewer-chosen
  xfer id (an incrementing counter from 1, one per
  download) + the announced filename +
  `LL_PATH_CACHE` (the trunk's
  `Messages.XFER_FILE_PATH_CACHE` = 4) +
  delete-on-completion. The trunk's builder carries
  the defaults; the shell passes only the id and
  the filename.
- `SendXferPacket` (High 18): one chunk per packet
  number, in order. Packet 0 prefixes a 4-byte S32
  total size (the trunk's `sendXferPacket` builder
  is the mirror); the last packet carries the EOF
  bit (`0x80000000`). Each chunk is confirmed
  (`ConfirmXferPacket`, High 19, unreliable,
  carrying the packet number).
- `AbortXfer` (Low 157): the simulator aborted the
  download — the fetch ends without a seed.
- No timeout, no retry, no second request while one
  is in flight: a simulator that never answers
  leaves the local set as it is, and the wearer can
  still mute in VR. A second `MuteListUpdate` while
  a download runs is ignored — the in-flight file
  is already the newer list in the common case.

## The file

The pipe-delimited mute file
(`LLMuteList::loadFromFile`): one entry per line,
`"<type> <uuid> <name>|<flags>\n"` — type 0
by-name, 1 resident, 2 object, 3 group — plus the
legacy `"0 <null-uuid> <name>|\n"` by-name form.
The vendored trunk codec (`MuteListCodec` in
`Models.kt`) parses it (malformed lines are
skipped, never failing the whole list), formats it,
and computes its `LLCRC` (IEEE CRC-32). The object-type
entries seed the VR mute set, and — since step 53
(docs/M6-MUTE-RESIDENT.md) — the resident-type entries
seed it too; group / by-name entries are parsed — and
cached, in the raw text — but never suppress anything.

## The model

`MuteListFetch.kt` (pure Kotlin, no Android imports):

- `MuteListSeed`: the seed — the object ids that
  suppress, the full parsed entries, the file's CRC,
  and the raw text for the cache store.
- `MuteListFetch`: one request → one answer → at
  most one download. `request` sends the
  `MuteListRequest`; `onMuteListUpdate` starts the
  download; `onUseCached` / `onEmptyList` seed
  without one; `onPacket` confirms each chunk and
  completes the seed on the EOF packet; `onAbort`
  fails it; `reset` forgets an in-flight request or
  download (the circuit is gone).
- The xfer id keys everything: a packet for another
  id — another transfer's, or a stale download's —
  is ignored, never appended. A duplicate packet is
  re-confirmed, never appended twice; a gap fails
  the fetch (no seed, no partial list) and a later
  request starts clean — no abort is sent on a gap,
  the simulator's own retry window ends the
  transfer. The download completes only when the
  EOF packet lands with exactly the announced size;
  a truncated file fails, never seeds half a list.
  A shell guard, not a protocol value: a list
  larger than 1 MiB fails instead of growing memory
  without bound.

## The activity

- The cache store is SharedPreferences
  (`linkpoint_quest_mute_cache`): the last
  downloaded list text + its CRC, keyed by agent
  id, so a cold start asks with the right CRC
  instead of re-downloading every login. A load
  whose CRC does not match its text is still
  returned — the simulator answers `MuteListUpdate`
  and the fetch re-downloads, so a torn write
  self-heals.
- The connect sends the request once per connect —
  a re-enter re-requests with the cached CRC, so
  the simulator usually answers `UseCachedMuteList`
  instead of a download. The fetch resets when the
  circuit closes, so a re-enter never waits on a
  dead download; the cache store is not reset — it
  is the point of the CRC.
- `seedMutedObjects(seed)`: the seeded ids merge
  into `mutedObjects` (`VrMute.withSeeded`), and
  the queued dialogs / permission requests the
  newly-seeded objects already sent drop at once —
  the same drop a MUTE tap performs, only for
  newly added objects. The status line names the
  seed when it added anything (" — Muted: N
  object(s) from the grid"); an empty seed — or one
  that added nothing — changes no status.

## What this step does not do

- No mute-list view: there is still no way to
  unmute from VR — a mute stands on the grid until
  the flat viewer (or the follow-up list view)
  removes it. The seed fetch is the other half of
  that view: the view lists the seeded set, and
  unmutes through `RemoveMuteListEntry` (Low 264).
- No muting of residents, groups, or by-name
  entries — only objects, only from the two script
  views and now from the grid's list.
- No Layer 2 — a muted object's pose stream, if it
  ever speaks one, is not filtered here; the mute
  silences its dialogs and permission requests only.
- No persistence beyond the app's SharedPreferences:
  the cache lives on the device, per agent id, and
  a fresh install re-downloads once.

## Verification

Host-verified by ProbeHarness section 90 (20 checks,
harness 1454 total): the request carrying agent /
session / cached CRC and the second request sending
nothing; the `MuteListUpdate` starting an Xfer on
`LL_PATH_CACHE` with the announced filename and a
second update ignored; two packets assembling the
file, confirming each chunk, and completing the seed
on EOF with only the object ids (resident and
by-name entries parsed but not seeded) and the
right CRC + raw text; a duplicate re-confirming
without appending twice; an out-of-order packet
failing the fetch and a later request starting
clean; a wrong-xfer-id packet ignored; an abort
failing the download; a truncated download failing
without a seed; `UseCachedMuteList` seeding from
the cache with no send (and empty with no cache);
`emptymutelist` seeding empty, only while
requested; `withSeeded` merging without unmuting;
the codec parsing object / resident / by-name lines
and skipping malformed ones; and through the
connect — the request with the stored CRC right
after CONNECTED (CRC 0 with no cache), the full
download seeding the listener and saving the cache,
`UseCachedMuteList` seeding from the store without
a download, and `emptymutelist` seeding empty.

Everything here is UNVERIFIED-ON-DEVICE until a real
Quest runs it.
