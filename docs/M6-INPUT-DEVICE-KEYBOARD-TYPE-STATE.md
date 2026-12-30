# M6 step 1030 — Input device keyboard type state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1029 named
`InputDevice.getKeyboardType` next,
with the input-device vendor id word
landed. It is unclaimed (surveyed
by grep across the seed — no
getKeyboardType hits in
the shell). Verified in
`api-versions.xml` and by
`javap` against android-34:
`android/view/InputDevice`
`getKeyboardType()I` carries
no since entry and its class
dates to API 9, below
minSdk 29, so no guard is
needed. The honest shape
enumerates
`InputDevice.getDeviceIds()`
and, only if that enumeration
is non-empty, asks
`getDevice(firstId)` for its
keyboard type — a device the
platform itself just named,
never invented. It is its own
word: whether an enumerated
input device hands back a
recognised keyboard type is
something the vendor id word
(step 1029) does not say.
Unlike the vendor and product
ids, where zero means unset,
zero here is a legitimate
reported value:
`KEYBOARD_TYPE_NONE` is 0,
`KEYBOARD_TYPE_NON_ALPHABETIC`
is 1, and
`KEYBOARD_TYPE_ALPHABETIC`
is 2 (`javap -constants`,
android-34). So reported
means the value handed back
is one of those three known
constants, zero included; an
unrecognised value is not a
keyboard type this shell can
name. The keyboard type
value itself is never stored
or shown; the device, the
id, and the count are
likewise never stored or
shown — only whether the
keyboard type came back
recognised, and then only
the flat word, survives the
read.

## Decision

Surface, never gate (pure half
in `quest/input/InputDeviceKeyboardTypeState.kt`).
The activity reads once at
create (after the input-device
vendor id read, before the first
render) and re-reads on
resume beside it: enumerate
device ids and, only on a
non-empty enumeration, read
the first device's
`keyboardType`, checked
against the known constants
(0..2, zero included) and
discarded. No listener or
receiver is registered. A
handed-back recognised
keyboard type classifies
reported; a refused read, a
null device, an unrecognised
value, or an empty
enumeration classifies
UNKNOWN — never absent,
because no answer named is
not an empty answer. Reading
needs no permission, so the
manifest is untouched.

No state earns an in-world
note: every answer is an
ordinary platform answer.
Flat word only, like the
vendor id word. The flat status
always names the state
beside it:
`Input device keyboard type: reported`
or `unknown`.

Nothing is gated: no login
refused, no input behaviour
changed. Reporting only.
Shell-owned, no SEAM
divergence, no wire change.

## Verification

Harness section 1084, 12 checks
(11553 total): the doc,
classification reported, the
other named answers (false and
null reading unknown), unread
never reading reported, no
state noted, the flat word,
the loop line always empty,
the initial read at create
after the vendor id read and
before the first render, the
resume re-read with no
listener, both status lines,
the pure model / platform
read, and each state on its
own flat word. The step-923
adjacency pin moved with the
new read (steps 925-1030)
and section 1084 is chained
at the end of section 1083.
Targeted compile of the pure
model + section 1084 ran
12/12 PASS; the activity read
shape was compile-checked
against android.jar. Whole
verify.sh remains owed from
step 931 (box memory
pressure) — do not claim it.

## First Quest run

At the login form the flat
status reads
`Input device keyboard type: unknown`
(or the platform's answer)
beside the vendor id word, silent
in-world either way. Confirm
what Horizon OS reports —
unknown forever is the
platform's answer, named as
read and never corrected
into the answer we expected.

## Landing

Local 4c787900 landed remote
72e2e5e4543a54cb600afd52b8b92eb922e6d900,
tree 73248346 verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
