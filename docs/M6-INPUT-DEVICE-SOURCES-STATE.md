# M6 step 1027 — Input device sources state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1026 named
`InputDevice.getSources` next,
with the input-device name word
landed. It is unclaimed (surveyed
by grep across the seed — no
getSources or sources hits in
the shell). Verified in
`api-versions.xml` and by
`javap` against android-34:
`android/view/InputDevice`
`getSources()I` carries no
since entry (the class dates
to API 9), below minSdk 29,
so no guard is needed. The
honest shape enumerates
`InputDevice.getDeviceIds()`
and, only if that enumeration
is non-empty, asks
`getDevice(firstId)` for its
sources — a device the
platform itself just named,
never invented. It is its own
word: whether an enumerated
input device hands back a
non-zero sources mask is
something the name word
(step 1026) does not say.
The mask itself is never
stored or shown; the device,
the id, and the count are
likewise never stored or
shown — only whether the
mask came back non-zero,
and then only the flat
word, survives the read.

## Decision

Surface, never gate (pure half
in `quest/input/InputDeviceSourcesState.kt`).
The activity reads once at
create (after the input-device
name read, before the first
render) and re-reads on
resume beside it: enumerate
device ids and, only on a
non-empty enumeration, read
the first device's `sources`,
compared for non-zero and
discarded. No listener or
receiver is registered. A
handed-back non-zero mask
classifies reported; a
refused read, a null device,
a zero mask, or an empty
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
name word. The flat status
always names the state
beside it:
`Input device sources: reported`
or `unknown`.

Nothing is gated: no login
refused, no input behaviour
changed. Reporting only.
Shell-owned, no SEAM
divergence, no wire change.

## Verification

Harness section 1081, 12 checks
(11517 total): the doc,
classification reported, the
other named answers (false and
null reading unknown), unread
never reading reported, no
state noted, the flat word,
the loop line always empty,
the initial read at create
after the name read and
before the first render, the
resume re-read with no
listener, both status lines,
the pure model / platform
read, and each state on its
own flat word. The step-923
adjacency pin moved with the
new read (steps 925-1027)
and section 1081 is chained
at the end of section 1080.
Targeted compile of the pure
model + section 1081 ran
12/12 PASS; the activity read
shape was compile-checked
against android.jar. Whole
verify.sh remains owed from
step 931 (box memory
pressure) — do not claim it.

## First Quest run

At the login form the flat
status reads
`Input device sources: unknown`
(or the platform's answer)
beside the name word, silent
in-world either way. Confirm
what Horizon OS reports —
unknown forever is the
platform's answer, named as
read and never corrected
into the answer we expected.

## Landing

Local 492e0ec9 landed remote
a2d2d3778ffb4d2d811c0325a4915b968ad1a6e9,
tree 77627206 verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
