# M6 step 930 — airplane mode state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–929 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle. Airplane mode was still unclaimed:
nothing read `Settings.Global.AIRPLANE_MODE_ON` or
listened for `ACTION_AIRPLANE_MODE_CHANGED` (surveyed
by grep: no `AIRPLANE` anywhere in the shell, tools
or docs). Connectivity (step 923) says the headset
is offline but not why — and airplane mode is the
one offline cause that is the wearer or the platform
deliberately switching every radio off, not a
dropped join, a captive portal, or a dozing headset
(step 929). A login refusing "no network" while the
wearer forgot airplane mode is on sends them hunting
Wi-Fi settings for a switch that lives somewhere
else entirely. This is the network gauge's hole
(step 923) for the cause instead of the symptom.

## Decision

Surface, never gate (pure half in
`quest/network/AirplaneModeState.kt`, beside the
connectivity model whose offline it explains). The
activity reads `Settings.Global.AIRPLANE_MODE_ON`
once at create and re-reads it on every
`ACTION_AIRPLANE_MODE_CHANGED` broadcast for the
activity's life. The broadcast does carry a boolean
extra (`"state"`), but the re-read is authoritative —
the setting is what the radios actually obey, and
one read path cannot disagree with itself — the same
shape as step 929's device-idle receiver, including
the `RECEIVER_NOT_EXPORTED` registration on API 33+.
No permission is needed to read this setting or
receive this broadcast, so the manifest does not
change. A refused read or registration leaves
whatever the initial read gave (or unknown)
standing, and the receiver unregisters on destroy so
none outlives the activity. Cold start creates
nothing heavy: one receiver.

The pure model classifies the raw int the setting
holds: 0 is OFF, 1 is ON, and anything else — the
absent-setting sentinel passed as the read's
default, any value the platform never defined, or
null for a refused read — is UNKNOWN, never guessed
at, never alarmed on, and not OFF: an unanswered
read is not evidence the radios are on.

The flat status line always names the state beside
device idle: `Airplane mode: off`, `on`, or
`unknown` when no read could answer.

The in-world loop line speaks only while airplane
mode is on (`— AIRPLANE MODE`), after the
device-idle word. Off is the normal state; a
standing word for it would bury the lines that
matter, the same rule the network, battery, thermal,
power-save, storage and device-idle lines follow.
Unknown says nothing.

Nothing is gated on the airplane-mode state: login
is never refused here (step 923's known-OFFLINE
refusal already covers the attempt; this state only
explains it), the circuit is never torn down, and
the shell never toggles radios — no `WRITE_SETTINGS`,
no write to the setting. Reporting only, honestly:
the switch is the wearer's, and claiming a response
the shell does not make would be worse than none.
The wearer gets the word; the quick-settings toggle
is what ends it.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 984, 10 checks (10357 total): the doc, the 0/1
classifications, unread and undefined values reading
unknown and not off, warning only on, the flat word,
the loop line speaking only on, the initial read at
create after the device-idle register and before the
first render (with the UNKNOWN-until-read pin), the
broadcast re-read and the destroy unregister, both
status lines carrying the state, and no manifest
permission / pure model / radio toggle. The step-923
adjacency pin moved with the new register (airplane
mode now stands between the device-idle register and
the first render) and was updated. Whole verify.sh
result is recorded in the landing note below.

## First Quest run

At the login form, the flat status reads
`Airplane mode: off` beside the device-idle word —
that is the expected word on a headset with radios
on. Turn airplane mode on in quick settings and
return: the word should read `on`, the network word
should go offline beside it, and in-world the loop
line gains `AIRPLANE MODE`; turning it back off
should clear both on the broadcast. Confirm Horizon
OS exposes the setting and delivers the broadcast to
a VR activity at all — unknown forever, or a word
that never moves, is the platform's answer, and
whether Horizon OS even offers an airplane-mode
toggle on Quest is part of what this run learns.

## Landing

Landed Dec 28, 2026: remote
9b3e551d564307dee2e2f93ad8e2bc2e5eaec34b, tree
9c84e26f42640bc9b09f454bb5b239dda9f6dfab verified
local=remote. Whole verify.sh, two runs: run one
section 984 all 10 PASS with one unrelated connect
timing flake (texture-fetcher create/clear); run two
clean — section 984 all 10 PASS, no FAIL, harness +
Android compile passed (reached native), native 127
expected (NDK gone).
