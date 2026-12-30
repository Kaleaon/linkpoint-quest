# M6 step 1029 — Input device vendor id state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1028 named
`InputDevice.getVendorId` next,
with the input-device product id word
landed. It is unclaimed (surveyed
by grep across the seed — no
getVendorId or vendor id hits in
the shell). Verified in
`api-versions.xml` and by
`javap` against android-34:
`android/view/InputDevice`
`getVendorId()I` dates to
API 19, below minSdk 29,
so no guard is needed. The
honest shape enumerates
`InputDevice.getDeviceIds()`
and, only if that enumeration
is non-empty, asks
`getDevice(firstId)` for its
vendor id — a device the
platform itself just named,
never invented. It is its own
word: whether an enumerated
input device hands back a
non-zero vendor id is
something the product id word
(step 1028) does not say.
The vendor id itself is
identity-ish and is never
stored or shown; the device,
the id, and the count are
likewise never stored or
shown — only whether the
vendor id came back non-zero,
and then only the flat
word, survives the read.

## Decision

Surface, never gate (pure half
in `quest/input/InputDeviceVendorIdState.kt`).
The activity reads once at
create (after the input-device
product id read, before the first
render) and re-reads on
resume beside it: enumerate
device ids and, only on a
non-empty enumeration, read
the first device's `vendorId`,
compared for non-zero and
discarded. No listener or
receiver is registered. A
handed-back non-zero vendor
id classifies reported; a
refused read, a null device,
a zero vendor id, or an
empty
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
product id word. The flat status
always names the state
beside it:
`Input device vendor id: reported`
or `unknown`.

Nothing is gated: no login
refused, no input behaviour
changed. Reporting only.
Shell-owned, no SEAM
divergence, no wire change.

## Verification

Harness section 1083, 12 checks
(11541 total): the doc,
classification reported, the
other named answers (false and
null reading unknown), unread
never reading reported, no
state noted, the flat word,
the loop line always empty,
the initial read at create
after the product id read and
before the first render, the
resume re-read with no
listener, both status lines,
the pure model / platform
read, and each state on its
own flat word. The step-923
adjacency pin moved with the
new read (steps 925-1029)
and section 1083 is chained
at the end of section 1082.
Targeted compile of the pure
model + section 1083 ran
12/12 PASS; the activity read
shape was compile-checked
against android.jar. Whole
verify.sh remains owed from
step 931 (box memory
pressure) — do not claim it.

## First Quest run

At the login form the flat
status reads
`Input device vendor id: unknown`
(or the platform's answer)
beside the product id word, silent
in-world either way. Confirm
what Horizon OS reports —
unknown forever is the
platform's answer, named as
read and never corrected
into the answer we expected.

## Landing

Local 7ac4c16a landed remote
1414a14f453802ae70efcecdbf85af995ab16137,
tree 29f64635 verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
