# M6 step 1021 — Input device vibrator manager state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1020 named the InputDevice
vibrator getters next, with
VibratorManager's own getters
exhausted (vibrate/cancel are
actions, never probe). InputDevice
is unclaimed (surveyed
case-insensitively by grep across
the seed — no hits). Verified in
`api-versions.xml` and by `javap`
against android-34:
`android/view/InputDevice`
`getVibratorManager()Landroid/os/VibratorManager;`
dates to API 31, above minSdk 29,
so the shell guards the read with
`SDK_INT >= 31` and a platform
below that reads unknown. The
honest shape enumerates
`InputDevice.getDeviceIds()` and,
only if that enumeration is
non-empty, asks
`getDevice(firstId)` for its
vibrator manager — a device the
platform itself just named, never
invented. It is its own word:
whether an enumerated input device
hands back a vibrator manager is
something the system-service words
(steps 1018–1020) do not say. The
manager, the device, the id, and
the count are never stored or
shown, and nothing is ever
vibrated through it — only the
flat word survives the read.

## Decision

Surface, never gate (pure half in
`quest/haptics/InputDeviceVibratorManagerState.kt`).
The activity reads once at create
(after the vibrator-by-id read,
before the first render) and
re-reads on resume beside it:
enumerate device ids, guarded to
API 31+, and only on a non-empty
enumeration read the first
device's `vibratorManager`,
compared against null and
discarded. No listener or receiver
is registered. A handed-back
manager classifies reported; a
refused read, a null device, a
null manager, an empty
enumeration, or a platform below
API 31 classifies UNKNOWN — never
absent, because no answer named
is not an empty answer. Reading
needs no permission, so the
manifest is untouched.

No state earns an in-world note:
every answer is an ordinary
platform answer. Flat word only,
like the vibrator-by-id word. The
flat status always names the
state beside it:
`Input device vibrator manager: reported`
or `unknown`.

Nothing is gated: no login
refused, no haptics behaviour
changed. Reporting only.
Shell-owned, no SEAM divergence,
no wire change.

## Verification

Harness section 1075, 12 checks
(11445 total): the doc,
classification reported, the
other named answers (false and
null reading unknown), unread
never reading reported, no state
noted, the flat word, the loop
line always empty, the initial
read at create after the vibrator
by id read and before the first
render, the resume re-read with
no listener, both status lines,
the pure model / platform read,
and each state on its own flat
word. The step-923 adjacency pin
moved with the new read (steps
925-1021) and section 1075 is
chained at the end of section
1074. Targeted compile of the
pure model + section 1075 ran
12/12 PASS; the activity read
shape was compile-checked against
android.jar. Whole verify.sh
remains owed from step 931 (box
memory pressure) — do not claim
it.

## First Quest run

At the login form the flat status
reads
`Input device vibrator manager: unknown`
(or the platform's answer) beside
the vibrator by id word, silent
in-world either way. Confirm what
Horizon OS reports — unknown
forever is the platform's answer,
named as read and never corrected
into the answer we expected.

## Landing

Local 400187a2 landed remote
84a65e2f7fa0a9e7279905b7e6bb6f23053dbb36,
tree ec96aefd verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
