# M6 step 1009 — UI mode type state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1008 named the UiModeManager getters
next. `UiModeManager.getCurrentModeType` is
unclaimed (surveyed case-insensitively by grep
across app, tools and docs — no hits beyond
the naming notes in step 1004/1005). Verified
with javap against android-34 and in
`api-versions.xml`: the class and
`getCurrentModeType()I` date to API 8, and
the `Configuration.UI_MODE_TYPE_*` codes are
UNDEFINED 0, NORMAL 1, DESK 2, CAR 3,
TELEVISION 4, APPLIANCE 5, WATCH 6 and
VR_HEADSET 7 — VR_HEADSET itself since
API 26, below minSdk 29, so the read needs
no guard. It is its own word: which UI mode
the platform says this shell is running in,
named honestly beside the vibrator
primitives word — on a Quest the honest
answer should be VR headset, and anything
else is worth seeing plainly rather than
assumed. The mode is never changed; car and
desk mode are never entered or exited.

## Decision

Surface, never gate (pure half in
`quest/uimode/UiModeTypeState.kt`). The
activity reads once at create (after the
vibrator primitive-support read, before the
first render) and re-reads on resume beside
it: `getCurrentModeType()` on the UI mode
service (class-based
`getSystemService(UiModeManager::class.java)`).
No listener or receiver is registered. The
seven named codes classify as themselves;
UI_MODE_TYPE_UNDEFINED, an unrecognised
code, a refused read or a missing service
classifies UNKNOWN — never normal, because
no mode named is not the normal mode.
Reading needs no permission, so the manifest
is untouched.

No state earns an in-world note: every
answer is an ordinary platform answer. Flat
word only, like the vibrator primitives
word. The flat status always names the state
beside it: `UI mode: vr-headset`, `normal`,
`desk`, `car`, `television`, `appliance`,
`watch`, or `unknown`.

Nothing is gated: no login refused, no mode
behaviour changed. Reporting only.
Shell-owned, no SEAM divergence, no wire
change.

## Verification

Harness section 1063, 12 checks (11301 total):
the doc, classification vr-headset / the
other named modes, unread / undefined /
unrecognised reading unknown, no state
noted, the flat word, the loop line always
empty, the initial read at create after the
vibrator primitive-support read and before
the first render, the resume re-read with no
listener, both status lines, the pure model
/ platform read, and each state on its own
flat word. The step-923 adjacency pin moved
with the new read (steps 925-1009) and
section 1063 is chained at the end of
section 1062. Targeted compile of the pure
model + section 1063 ran 12/12 PASS; the
activity read shape was compile-checked
against android.jar. Whole verify.sh remains
owed from step 931 (box memory pressure) —
do not claim it.

## First Quest run

At the login form the flat status reads
`UI mode: unknown` (or the platform's
answer) beside the vibrator primitives word,
silent in-world either way. Confirm Horizon
OS reports vr-headset — unknown forever, or
normal on a headset, is the platform's
answer, named as read and never corrected
into the answer we expected.

## Landing

Local 37924d12 landed remote
b9fbda5a5d8402e296f653ffe3a2e7588804786d,
tree a7fccd84 verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
