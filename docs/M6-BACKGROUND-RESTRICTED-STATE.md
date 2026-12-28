# M6 step 932 — background restricted state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–931 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver. Background
restriction was still unclaimed: nothing read
`ActivityManager.isBackgroundRestricted` (surveyed by
grep: no `isBackgroundRestricted` / `appStandbyBucket`
anywhere in the shell, tools or docs). That read is
the platform's per-app verdict — the wearer, or the
platform judging the app abusive, placed this app in
the restricted standby bucket, so its background
work, jobs and network access are severely deferred
while it is not in the foreground. It is distinct
from every neighbour: data saver (step 931) is a
network policy, doze (929) is the device sleeping,
power-save (927) is a battery policy; this one is
about this app alone and can stand while all three
read clear. Foreground use is not what it restricts,
so a session in the headset runs — what stalls is
everything after the wearer leaves for Horizon
settings, with no word for the cause.

## Decision

Surface, never gate (pure half in
`quest/power/BackgroundRestrictedState.kt`, beside
the power-save and device-idle models whose
deferrals it is distinct from). The activity reads
`ActivityManager.isBackgroundRestricted` once at
create (after the data-saver register, before the
first render) and refreshes it on resume — there is
no broadcast for the bucket changing; the wearer
toggles it in settings and returns, the same shape
as step 928's storage refresh, beside it in
`onResume`. No permission is needed for this read
(it is API 28; minSdk is 29), so the manifest does
not change. A refused read leaves whatever the last
read gave (or unknown) standing. Cold start creates
nothing: one read, no receiver.

The pure model classifies the platform's answer:
true RESTRICTED, false UNRESTRICTED, and null for a
refused read UNKNOWN — never guessed at, never
alarmed on, and not UNRESTRICTED.

The flat status line always names the state beside
data saver: `Background: unrestricted`, `restricted`,
or `unknown`.

The in-world loop line speaks only while restricted
(`— BACKGROUND RESTRICTED`), after the data-saver
word. Unrestricted and unknown say nothing — the
same rule the network, battery, thermal, power-save,
storage, device-idle, airplane-mode and data-saver
lines follow.

Nothing is gated on the state: login is never
refused (foreground is not what restriction defers),
the circuit is never torn down, and the shell never
asks to be let out of the bucket — no settings
intent, no exemption request. Reporting only,
honestly: the bucket is the wearer's/platform's
call, and claiming a response the shell does not
make would be worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 986, 11 checks (10379 total): the
doc, the true/false classifications, an unread read
reading unknown and not unrestricted, warning only
restricted, the flat word, the loop line speaking
only restricted, the initial read at create after
the data-saver register and before the first render
(with the UNKNOWN-until-read pin), the resume
refresh beside the storage refresh, both status
lines carrying the state, no manifest permission /
pure model / settings-intent ask, and restricted
warning on its own word. The step-923 adjacency pin
moved with the new read (the background-restricted
read now stands between the data-saver register and
the first render) and was updated. Whole verify.sh
was attempted this run (also owed from step 931)
and OOM-killed in harness compile under box memory
pressure, as step 931's first attempt was; targeted
compile of the pure model + section 986 ran 11/11
PASS, and `isBackgroundRestricted` was confirmed
present in the android-34 jar the activity compiles
against. Whole-verify remains owed — do not claim
it.

## First Quest run

At the login form, the flat status reads
`Background: unrestricted` beside the data-saver
word — the expected word for a normally-used app.
Restrict the app's background use in Horizon
settings (if Horizon OS exposes the toggle) and
return: the word should read `restricted` on resume
and in-world the loop line gains
`BACKGROUND RESTRICTED`; lifting the restriction
and returning clears both. Confirm Horizon OS
exposes the read and the toggle at all — unknown
forever, or a word that never moves, is the
platform's answer, and whether Horizon OS puts VR
apps in standby buckets is part of what this run
learns.

## Landing

Remote 960c92b17b98c973adecb6b11d54458ad51b5695,
tree 7bec78651f92dd4f42cd3d4a177ac0a13790d995
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately.
