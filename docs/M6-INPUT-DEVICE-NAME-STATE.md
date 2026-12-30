# M6 step 1026 — Input device name state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1025 named
`InputDevice.getName` next,
with the input-device name word
landed. It is unclaimed (surveyed
case-insensitively by grep across
the seed — only targetName hits,
no InputDevice name read).
Verified in `api-versions.xml` and
by `javap` against android-34:
`android/view/InputDevice`
`getName()Ljava/lang/String;`
carries no since entry (the class
dates to API 9), below minSdk 29,
so no guard is needed. The honest shape
enumerates
`InputDevice.getDeviceIds()` and,
only if that enumeration is
non-empty, asks
`getDevice(firstId)` for its
name — a device the platform
itself just named, never invented.
It is its own word: whether an
enumerated input device hands back
a name is something the
descriptor word (step
1025) does not say. The name is
identity-ish, so it is never
stored or shown; the device, the
id, and the count are likewise
never stored or shown — only
whether the name came back
non-null and non-empty, and then
only the flat word, survives
the read.

## Decision

Surface, never gate (pure half in
`quest/input/InputDeviceNameState.kt`).
The activity reads once at create
(after the input-device descriptor
read, before the first render) and
re-reads on resume beside it:
enumerate device ids and, only on
a non-empty enumeration, read the
first device's `name`,
compared for non-null/non-empty
and discarded. No listener or
receiver is registered. A
handed-back non-empty name
classifies reported; a refused
read, a null device, a null or
empty name, or an empty
enumeration classifies
UNKNOWN — never absent, because no
answer named is not an empty
answer. Reading needs no
permission, so the manifest is
untouched.

No state earns an in-world note:
every answer is an ordinary
platform answer. Flat word only,
like the descriptor word. The flat
status always names the state
beside it:
`Input device name: reported`
or `unknown`.

Nothing is gated: no login
refused, no input behaviour
changed. Reporting only.
Shell-owned, no SEAM divergence,
no wire change.

## Verification

Harness section 1080, 12 checks
(11505 total): the doc,
classification reported, the
other named answers (false and
null reading unknown), unread
never reading reported, no state
noted, the flat word, the loop
line always empty, the initial
read at create after the descriptor
read and before the first render,
the resume re-read with no
listener, both status lines, the
pure model / platform read, and
each state on its own flat word.
The step-923 adjacency pin moved
with the new read (steps
925-1026) and section 1080 is
chained at the end of section
1079. Targeted compile of the
pure model + section 1080 ran
12/12 PASS; the activity read
shape was compile-checked against
android.jar. Whole verify.sh
remains owed from step 931 (box
memory pressure) — do not claim
it.

## First Quest run

At the login form the flat status
reads
`Input device name: unknown`
(or the platform's answer) beside
the descriptor word, silent in-world
either way. Confirm what Horizon
OS reports — unknown forever is
the platform's answer, named as
read and never corrected into the
answer we expected.

## Landing

Local 9f6ec4d6 landed remote
53ba0f6bda23201bc10e33e53725174a21c2fd38,
tree 06e38084 verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
