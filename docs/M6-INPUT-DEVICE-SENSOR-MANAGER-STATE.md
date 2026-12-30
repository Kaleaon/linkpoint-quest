# M6 step 1023 — Input device sensor manager state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1022 named
`InputDevice.getSensorManager` next,
with the input-device vibrator word
landed. It is unclaimed (surveyed
case-insensitively by grep across
the seed — no `getSensorManager`
or `SensorManager` hits at all, and
no sensor package existed; this
step opens `quest/sensors`).
Verified in `api-versions.xml` and
by `javap` against android-34:
`android/view/InputDevice`
`getSensorManager()Landroid/hardware/SensorManager;`
dates to API 31, above minSdk 29,
so the read is guarded
`SDK_INT >= 31`. The honest shape
enumerates
`InputDevice.getDeviceIds()` and,
only if that enumeration is
non-empty, asks
`getDevice(firstId)` for its sensor
manager — a device the platform
itself just named, never invented.
It is its own word: whether an
enumerated input device hands back
a sensor manager is something the
vibrator words (steps 1021–1022)
do not say. The manager, the
device, the id, and the count are
never stored or shown, and no
sensor is ever registered through
it — only the flat word survives
the read.

## Decision

Surface, never gate (pure half in
`quest/sensors/InputDeviceSensorManagerState.kt`).
The activity reads once at create
(after the input-device vibrator
read, before the first render) and
re-reads on resume beside it:
guarded `SDK_INT >= 31`, enumerate
device ids and, only on a non-empty
enumeration, read the first
device's `sensorManager`, compared
against null and discarded. No
listener or receiver is
registered. A handed-back manager
classifies reported; a refused
read, a null device, a null
manager, an empty enumeration, or
a below-API-31 device classifies
UNKNOWN — never absent, because no
answer named is not an empty
answer. Reading needs no
permission, so the manifest is
untouched.

No state earns an in-world note:
every answer is an ordinary
platform answer. Flat word only,
like the vibrator words. The flat
status always names the state
beside it:
`Input device sensor manager: reported`
or `unknown`.

Nothing is gated: no login
refused, no sensor behaviour
changed. Reporting only.
Shell-owned, no SEAM divergence,
no wire change.

## Verification

Harness section 1077, 12 checks
(11469 total): the doc,
classification reported, the
other named answers (false and
null reading unknown), unread
never reading reported, no state
noted, the flat word, the loop
line always empty, the initial
read at create after the vibrator
read and before the first render,
the resume re-read with no
listener, both status lines, the
pure model / platform read, and
each state on its own flat word.
The step-923 adjacency pin moved
with the new read (steps
925-1023) and section 1077 is
chained at the end of section
1076. Targeted compile of the
pure model + section 1077 ran
12/12 PASS; the activity read
shape was compile-checked against
android.jar. Whole verify.sh
remains owed from step 931 (box
memory pressure) — do not claim
it.

## First Quest run

At the login form the flat status
reads
`Input device sensor manager: unknown`
(or the platform's answer) beside
the vibrator word, silent in-world
either way. Confirm what Horizon
OS reports — unknown forever is
the platform's answer, named as
read and never corrected into the
answer we expected.

## Landing

Local 23614125 landed remote
18a62050d6b99cf66a1e4940c95a1f622449c985,
tree 5d602ab3 verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
