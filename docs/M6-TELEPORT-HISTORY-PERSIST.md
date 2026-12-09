# M6 step 163 — the teleport history persists per account across logins from VR

Dec 9, 2026 (remote 4fab3734). The step-153/154/162 shape for the
teleport history: the step-60 rule cleared the history on
every fresh login — "a destination the wearer wants to keep
is a landmark" — so a returning account's history picker
started empty, and a place visited last login was a retyped
region name again. That was the logs' rule before steps 153
/ 154 / 162, and it has not survived them: the nearby-chat
log, the IM / group logs and the offer logs all persist per
account now, because a returning account's own record
reaching back past this login is worth more than a clean
slate. The history is the same shape — a per-account record
of where this account has been, newest first, capped at 20
— and the same answer: the source that exists and is
verifiable now is the shell's own prior sessions. The
landmark picker stays the keep-forever route (a landmark is
a named destination the wearer chose to keep; the history
is a record of arrivals, and it still caps at 20 and still
drops the oldest), so this step changes where the history
lives, not what the landmark picker is for. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The pure-Kotlin store
  (`quest/xr/VrTeleportHistoryStore.kt`):
  `serializeTeleportHistory` / `parseTeleportHistoryEntries`
  / `restoredTeleportHistory` over the history's own line
  format — the chat store's `|`-separated shape, one line
  per entry, arrival order (oldest first — the order IS the
  log, so nothing is re-sorted on load):
  `region (base64) | x | y | z` — four fields, five since
  M6 step 175 (docs/M6-TELEPORT-HISTORY-EXPORT.md), which
  adds the arrival time as the last field; a four-field
  line still reads, with no time. The region
  rides base64'd because a region name can carry the
  separator (and a newline, which a stored line must never
  contain); the coordinates ride bare as whole metres, the
  form's own units. The model stores newest first, so the
  serialize reverses to arrival order and the restore folds
  `TeleportHistory.withArrival` over the arrival-order rows,
  which re-applies the model's own dedup (a re-arrival
  moves to the top) and cap on the way back in — a
  hand-edited store with a duplicate row still loads as the
  model would have recorded it. A malformed line is dropped,
  never fatal (wrong field count, an int / base64 that does
  not parse); a blank store parses to no entries; the parse
  caps at the history's cap.
- The activity's per-account store
  (`QuestVrActivity.kt`): `TELEPORT_HISTORY_PREFS =
  "linkpoint_quest_teleport_history"` with
  `loadTeleportHistoryExternal` / `saveTeleportHistoryExternal`
  beside the offer log's — keyed by the agent id, the mute
  cache's idiom, so another account's record can never ride
  along. The fresh-login reset restores the history instead
  of `TeleportHistory.EMPTY` (the view stays closed: the
  history restores, the view does not reopen), and the store
  is written through on every arrival — both `withArrival`
  sites, the same-region landing and the cross-region
  re-enter — so a crash loses nothing.
- The step-60 record rule is untouched and is what makes
  the restore honest: only arrivals were ever written to
  the store, so a restored history can never hold a failed
  teleport — a lookup that found no region, a timed-out
  lookup, or a request that never went out never reached
  the store. A restored entry refills the teleport form
  with the same destination it refilled last login.
- Corrections: the step-60 model file's "never persisted"
  paragraph and the step-60 doc's "Persisting the history
  across logins" bullet now name step 163 as the change;
  the activity's `teleportHistory` field comment names the
  restore.
- No SEAM entry is owed — no trunk file changed, no new
  wire, no port: the arrivals the history records are the
  existing TeleportLocal / TeleportFinish paths.

## What is NOT here

- Recording region crossings or the login region (they
  are not teleports — the step-60 rule, unchanged).
- A "clear history" button (the list is twenty rows at
  most and a fresh login used to clear it; the history
  now persists, and the wearer still never needs to clear
  it mid-login — a kept destination is a landmark).
- First run on a Quest.

## Verification

ProbeHarness section 217 (10 checks, harness 2951
total — the store check now serializes five fields,
M6 step 175): the store serializing five fields and
round-tripping a region carrying the separator; the whole
history round-tripping newest first; a malformed line
dropped (wrong field count, a bad coordinate, bad base64)
with the good line kept; the cap at 20 on serialize and
on parse; a blank store reading as no entries and an
empty history writing as an empty string; a re-arrival on
a restored history refreshing to the top without
duplicating; a restored entry refilling the teleport form
with the same destination; a hand-edited duplicate row
deduped and a blank-region row dropped by the restore;
whole-metre coordinates kept, including zero and the top
of the Z range; the restored history's newest entry the
last arrival, paged the same way by the picker.
