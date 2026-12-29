# M6 step 931 — data saver state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–930 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode. Data saver was still
unclaimed: nothing read ConnectivityManager's
restrict-background status or listened for
`ACTION_RESTRICT_BACKGROUND_CHANGED` (surveyed by
grep: no `RESTRICT_BACKGROUND` / `DATA_SAVER`
anywhere in the shell, tools or docs). Connectivity
(step 923) can say online and airplane mode (930)
off, yet background data is still restricted on a
metered network — fetches running while the wearer
is in Horizon settings, or after the activity leaves
the foreground, stall with no word for the cause.
That cause is distinct from offline, doze (step 929)
and power-save (step 927): a data policy, not a
radio, sleep or battery state.

## Decision

Surface, never gate (pure half in
`quest/network/DataSaverState.kt`, beside the
connectivity and airplane-mode models whose online
it qualifies). The activity reads
`ConnectivityManager.restrictBackgroundStatus` once
at create and re-reads it on every
`ACTION_RESTRICT_BACKGROUND_CHANGED` broadcast for
the activity's life — the broadcast carries no
status, so the re-read is the only path, the same
shape as step 929's device-idle receiver, including
the `RECEIVER_NOT_EXPORTED` registration on API 33+.
No permission is needed for this read or broadcast,
so the manifest does not change. A refused read or
registration leaves whatever the initial read gave
(or unknown) standing, and the receiver unregisters
on destroy. Cold start creates nothing heavy: one
receiver.

The pure model classifies the platform's three
answers: 1 DISABLED, 2 WHITELISTED (saver on,
this app exempt by the wearer), 3 ENABLED (this
app is restricted) — corrected step 984
(docs/M6-DATA-SAVER-CONSTANTS-FIX.md); step 931
had 2/3 swapped against the platform
constants. Anything else, or null for a
refused read, is UNKNOWN — never guessed at, never
alarmed on, and not DISABLED. Whitelisted must not
warn (nothing is restricted for us) and must not
read as off either (the wearer's saver is still on).

The flat status line always names the state beside
airplane mode: `Data saver: off`, `on`,
`whitelisted`, or `unknown`.

The in-world loop line speaks only while this app
is actually restricted (`— DATA SAVER`), after the
airplane-mode word. Disabled, whitelisted and
unknown say nothing — the same rule the network,
battery, thermal, power-save, storage, device-idle
and airplane-mode lines follow.

Nothing is gated on the data-saver state: login is
never refused (foreground data is not what saver
restricts), the circuit is never torn down, and the
shell never asks for a whitelist exemption — no
settings intent, no exemption request. Reporting
only, honestly: the wearer's data policy is theirs,
and claiming a response the shell does not make
would be worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 985, 11 checks (10368 total): the
doc, the 1/2/3 classifications, unread and
undefined values reading unknown and not disabled,
warning only enabled (not whitelisted), the flat
word, the loop line speaking only enabled, the
initial read at create after the airplane-mode
register and before the first render (with the
UNKNOWN-until-read pin), the broadcast re-read and
the destroy unregister, both status lines carrying
the state, and no manifest permission / pure model
/ exemption ask. The step-923 adjacency pin moved
with the new register (data saver now stands between
the airplane-mode register and the first render)
and was updated. Whole verify.sh was attempted twice this
run and did not complete: first OOM-killed
in harness compile under box memory
pressure, second SIGTERM'd by a VM restart.
Targeted compile of the pure model +
section 985 harness ran 11/11 PASS.
Whole-verify remains owed next run.

## First Quest run

At the login form, the flat status reads
`Data saver: off` beside the airplane-mode word —
the expected word on an unmetered headset. Enable
data saver (or mark the network metered with saver
on) and return: the word should read `on` and
in-world the loop line gains `DATA SAVER`;
whitelisting the app in settings should read
`whitelisted` and clear the in-world word while
saver stays on. Confirm Horizon OS exposes the
status and delivers the broadcast to a VR activity
at all — unknown forever, or a word that never
moves, is the platform's answer, and whether
Horizon OS offers data saver on Quest is part of
what this run learns.

## Landing

Remote 3cfdf0ee6d1528c60341ecde922a6ea9b482b01c,
tree 74496f638f329ce134d4eec691c0d36b58d75887
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately.
