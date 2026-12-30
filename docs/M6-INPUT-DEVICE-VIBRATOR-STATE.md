# M6 step 1022 — Input device vibrator state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1021 named
`InputDevice.getVibrator` next,
with the vibrator-manager word
landed. As an InputDevice getter
it is unclaimed (surveyed
case-insensitively by grep across
the seed — the only `getVibrator`
hits were VibratorManager's,
steps 1019–1020). Verified in
`api-versions.xml` and by `javap`
against android-34:
`android/view/InputDevice`
`getVibrator()Landroid/os/Vibrator;`
dates to API 16, below minSdk 29,
so no guard is needed; it was
deprecated in API 31 in favour of
`getVibratorManager` (step 1021),
and the word names that rather
than pretending otherwise. The
honest shape enumerates
`InputDevice.getDeviceIds()` and,
only if that enumeration is
non-empty, asks
`getDevice(firstId)` for its
vibrator — a device the platform
itself just named, never
invented. It is its own word:
whether an enumerated input device
hands back a legacy vibrator is
something the manager word does
not say. The vibrator, the
device, the id, and the count are
never stored or shown, and
nothing is ever vibrated through
it — only the flat word survives
the read.

## Decision

Surface, never gate (pure half in
`quest/haptics/InputDeviceVibratorState.kt`).
The activity reads once at create
(after the input-device vibrator
manager read, before the first
render) and re-reads on resume
beside it: enumerate device ids
and, only on a non-empty
enumeration, read the first
device's `vibrator`, compared
against null and discarded. No
listener or receiver is
registered. A handed-back
vibrator classifies reported; a
refused read, a null device, a
null vibrator, or an empty
enumeration classifies UNKNOWN —
never absent, because no answer
named is not an empty answer.
Reading needs no permission, so
the manifest is untouched.

No state earns an in-world note:
every answer is an ordinary
platform answer. Flat word only,
like the manager word. The flat
status always names the state
beside it:
`Input device vibrator: reported`
or `unknown`.

Nothing is gated: no login
refused, no haptics behaviour
changed. Reporting only.
Shell-owned, no SEAM divergence,
no wire change.

## Verification

Harness section 1076, 12 checks
(11457 total): the doc,
classification reported, the
other named answers (false and
null reading unknown), unread
never reading reported, no state
noted, the flat word, the loop
line always empty, the initial
read at create after the manager
read and before the first
render, the resume re-read with
no listener, both status lines,
the pure model / platform read,
and each state on its own flat
word. The step-923 adjacency pin
moved with the new read (steps
925-1022) and section 1076 is
chained at the end of section
1075. Targeted compile of the
pure model + section 1076 ran
12/12 PASS; the activity read
shape was compile-checked against
android.jar. Whole verify.sh
remains owed from step 931 (box
memory pressure) — do not claim
it.

## First Quest run

At the login form the flat status
reads
`Input device vibrator: unknown`
(or the platform's answer) beside
the manager word, silent
in-world either way. Confirm what
Horizon OS reports — unknown
forever is the platform's answer,
named as read and never corrected
into the answer we expected.

## Landing

Local 94ae5294 landed remote
592a1a6c8269b9f0620a1234a36cf9bde195ce00,
tree e006ff7d verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
