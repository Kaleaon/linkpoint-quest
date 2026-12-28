# M6 step 934 — interactive (screen on/off) state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–933 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket. Whether the display
itself is interactive was still unclaimed: nothing read
`PowerManager.isInteractive` or listened for
`ACTION_SCREEN_ON` / `ACTION_SCREEN_OFF` (surveyed by
grep: no `isInteractive` / `ACTION_SCREEN` anywhere in
the shell, tools or docs). On a headset that is the
proximity / power-button truth — the wearer took the
headset off, or the platform blanked the display — so
a session that froze or ghosted while nobody was
wearing it had no word for the cause. It is distinct
from every neighbour: device idle (929) is the
platform's doze decision deferring network access,
power-save (927) is a battery policy, the standby
bucket (933) grades this app's background deferral;
this one says whether the screen is on at all, and it
can read off while all of them read clear, or on while
doze still defers.

## Decision

Surface, never gate (pure half in
`quest/power/InteractiveState.kt`, beside the
device-idle model whose sleep decision it is not).
The activity reads
`(getSystemService(POWER_SERVICE) as? PowerManager)
?.isInteractive` once at create (after the app standby
bucket read, before the first render) and re-reads it
on every `ACTION_SCREEN_ON` / `ACTION_SCREEN_OFF`
broadcast for the activity's life, the receiver
unregistered in `onDestroy` beside the device-idle,
airplane-mode and data-saver receivers — the same
shape as step 929. The broadcasts are re-read rather
than trusted as the state, so a missed or reordered
broadcast cannot leave a stale word standing. Reading
`isInteractive` (API 20; minSdk is 29) and receiving
these broadcasts need no permission, so the manifest
does not change. A refused read or registration leaves
whatever the last read gave (or unknown) standing.
Cold start creates nothing heavy: one read, one
receiver.

The pure model classifies the platform's answer: true
ON, false OFF, and null for a refused read UNKNOWN,
never guessed at, never alarmed on, and not ON.
`isInteractive()` and the `ACTION_SCREEN_ON` /
`ACTION_SCREEN_OFF` constants were confirmed in the
android-34 jar via javap.

The flat status line always names the state beside
standby: `Screen: on`, `off`, or `unknown`.

The in-world loop line speaks only while off
(`— SCREEN OFF`), after the standby word. On and
unknown say nothing — the same rule the network,
battery, thermal, power-save, storage, device-idle,
airplane-mode, data-saver, background-restricted and
standby lines follow.

Nothing is gated on the state: login is never refused,
the circuit is never torn down, and the shell never
forces the screen on — no wake lock, no
turn-screen-on flag. Reporting only, honestly: whether
the display sleeps is the wearer's/platform's call, and
claiming a response the shell does not make would be
worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 988, 11 checks (10402 total): the doc,
both reads' classification, an unread read reading
unknown and not on, warning only off, the flat word,
the loop line speaking only off, the initial read at
create after the standby read and before the first
render (with the UNKNOWN-until-read pin), the
SCREEN_ON / SCREEN_OFF broadcasts re-reading with the
receiver unregistered on destroy, both status lines
carrying the state, no manifest/activity permission /
pure model / wake-lock ask, and off warning on its own
word. The step-923 adjacency pin moved with the new
register (the interactive register now stands between
the standby read and the first render) and was
updated, and section 988 is chained at the end of
section 987. Targeted compile of the pure model +
section 988 ran 11/11 PASS. Whole verify.sh was
attempted this run (also owed from steps 931–933) and
was still in harness compile after ~11 minutes under
box memory pressure, so it was stopped rather than
claimed; whole-verify remains owed — do not claim it.

## First Quest run

At the login form, the flat status reads `Screen: on`
beside the standby word — the expected word with the
headset worn. Take the headset off (or tap the power
button to blank it) and put it back on: if Horizon OS
delivers the broadcasts to a VR activity, the word
should read `off` while blanked and clear to `on` on
wake, with the in-world loop line gaining
`SCREEN OFF` while off. Confirm Horizon OS exposes the
read at all — unknown forever, or a word that never
moves, is the platform's answer, and whether Horizon
OS reports proximity blanking as screen-off is part of
what this run learns. Note whether screen-off stalls
circuit packets or only the display.

## Landing

Remote `4e4699f997de6bffee07ef519e3ef6750aabfaba`
(tree `09cd792f1a65e6337b1e28fefb89b2fa62f10f24`,
verified local=remote, gate OK, 422 standing on
ref-create, patch 200, head re-read separately after
the patch). Local `37742b27`. UNVERIFIED-ON-DEVICE.
