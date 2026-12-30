# M6 step 1024 — Input device battery state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1023 named
`InputDevice.getBatteryState` next,
with the input-device sensor-manager word
landed. It is unclaimed (surveyed
case-insensitively by grep across
the seed — only `power/BatteryState` hits).
Verified in `api-versions.xml` and
by `javap` against android-34:
`android/view/InputDevice`
`getBatteryState()Landroid/hardware/BatteryState;`
dates to API 31, above minSdk 29,
so the read is guarded
`SDK_INT >= 31`. The honest shape
enumerates
`InputDevice.getDeviceIds()` and,
only if that enumeration is
non-empty, asks
`getDevice(firstId)` for its battery
state — a device the platform
itself just named, never invented.
It is its own word: whether an
enumerated input device hands back
a battery state is something the
sensor-manager word (step
1023) does not say. The battery state, the
device, the id, and the count are
never stored or shown, and no
battery level is ever read out of
it — only the flat word survives
the read.

## Decision

Surface, never gate (pure half in
`quest/power/InputDeviceBatteryState.kt`).
The activity reads once at create
(after the input-device sensor-manager
read, before the first render) and
re-reads on resume beside it:
guarded `SDK_INT >= 31`, enumerate
device ids and, only on a non-empty
enumeration, read the first
device's `batteryState`, compared
against null and discarded. No
listener or receiver is
registered. A handed-back manager
classifies reported; a refused
read, a null device, a null
battery state, an empty enumeration, or
a below-API-31 device classifies
UNKNOWN — never absent, because no
answer named is not an empty
answer. Reading needs no
permission, so the manifest is
untouched.

No state earns an in-world note:
every answer is an ordinary
platform answer. Flat word only,
like the sensor-manager word. The flat
status always names the state
beside it:
`Input device battery state: reported`
or `unknown`.

Nothing is gated: no login
refused, no battery behaviour
changed. Reporting only.
Shell-owned, no SEAM divergence,
no wire change.

## Verification

Harness section 1078, 12 checks
(11481 total): the doc,
classification reported, the
other named answers (false and
null reading unknown), unread
never reading reported, no state
noted, the flat word, the loop
line always empty, the initial
read at create after the sensor-manager
read and before the first render,
the resume re-read with no
listener, both status lines, the
pure model / platform read, and
each state on its own flat word.
The step-923 adjacency pin moved
with the new read (steps
925-1024) and section 1078 is
chained at the end of section
1077. Targeted compile of the
pure model + section 1078 ran
12/12 PASS; the activity read
shape was compile-checked against
android.jar. Whole verify.sh
remains owed from step 931 (box
memory pressure) — do not claim
it.

## First Quest run

At the login form the flat status
reads
`Input device battery state: unknown`
(or the platform's answer) beside
the sensor-manager word, silent in-world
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
