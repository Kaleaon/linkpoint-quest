# M6 step 1032 — Input device controller number state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1031 named `InputDevice.getControllerNumber` next, with the
input-device motion ranges word landed. It is unclaimed (surveyed
by grep across the seed — no getControllerNumber hits in the shell).
Verified in `api-versions.xml` and by `javap` against android-34:
`android/view/InputDevice` `getControllerNumber()I` dates to API 19,
below minSdk 29, so no guard is needed. The honest shape enumerates
`InputDevice.getDeviceIds()` and, only if that enumeration is
non-empty, asks `getDevice(firstId)` for its controller number — a
device the platform itself just named, never invented. It is its
own word: whether an enumerated input device hands back its
controller number is something the motion ranges word (step 1031)
does not say. Unlike a zero vendor or product id, where zero means
unset, zero here is a legitimate reported value: the platform
assigns 0 to every device that is not a gamepad or joystick, and a
unique positive number to each gamepad or joystick. So reported
means a recognised number was handed back, zero included. The
number itself is never stored or shown; the device and the id are
likewise never stored or shown — only whether a recognised number
came back, and then only the flat word, survives the read.

## Decision

Surface, never gate (pure half in
`quest/input/InputDeviceControllerNumberState.kt`). The activity
reads once at create (after the input-device motion ranges read,
before the first render) and re-reads on resume beside it:
enumerate device ids and, only on a non-empty enumeration, read the
first device's `controllerNumber`, checked only for being a
recognised (non-negative) number and discarded. No listener or
receiver is registered. A recognised number (zero included)
classifies reported; a refused read, a null device, a negative
number, or an empty enumeration classifies UNKNOWN — never absent,
because no answer named is not an empty answer. Reading needs no
permission, so the manifest is untouched.

No state earns an in-world note: every answer is an ordinary
platform answer. Flat word only, like the motion ranges word. The
flat status always names the state beside it:
`Input device controller number: reported` or `unknown`.

Nothing is gated: no login refused, no input behaviour changed.
Reporting only. Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1086, 12 checks (11577 total): the doc,
classification reported, the other named answers (false and null
reading unknown), unread never reading reported, no state noted,
the flat word, the loop line always empty, the initial read at
create after the motion ranges read and before the first render,
the resume re-read with no listener, both status lines, the pure
model / platform read, and each state on its own flat word. The
step-923 adjacency pin moved with the new read (steps 925-1032)
and section 1086 is chained at the end of section 1085. Targeted
compile of the pure model + section 1086 ran 12/12 PASS; the
activity read shape was compile-checked against android.jar.
Whole verify.sh remains owed from step 931 (box memory pressure)
— do not claim it.

## First Quest run

At the login form the flat status reads
`Input device controller number: unknown` (or the platform's answer)
beside the motion ranges word, silent in-world either way.
Confirm what Horizon OS reports — unknown forever is the
platform's answer, named as read and never corrected into the
answer we expected.

## Landing

Local b8ed3548 landed remote
046d41c5ea574fdb90d69a72f466524a0bcdf849, tree 60fbe13d verified,
patch 200, head re-read. UNVERIFIED-ON-DEVICE.
