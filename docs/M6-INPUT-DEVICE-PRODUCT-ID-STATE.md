# M6 step 1028 — Input device product id state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1027 named
`InputDevice.getProductId` next,
with the input-device sources word
landed. It is unclaimed (surveyed
by grep across the seed — no
getProductId or product id hits in
the shell). Verified in
`api-versions.xml` and by
`javap` against android-34:
`android/view/InputDevice`
`getProductId()I` dates to
API 19, below minSdk 29,
so no guard is needed. The
honest shape enumerates
`InputDevice.getDeviceIds()`
and, only if that enumeration
is non-empty, asks
`getDevice(firstId)` for its
product id — a device the
platform itself just named,
never invented. It is its own
word: whether an enumerated
input device hands back a
non-zero product id is
something the sources word
(step 1027) does not say.
The product id itself is
identity-ish and is never
stored or shown; the device,
the id, and the count are
likewise never stored or
shown — only whether the
product id came back non-zero,
and then only the flat
word, survives the read.

## Decision

Surface, never gate (pure half
in `quest/input/InputDeviceProductIdState.kt`).
The activity reads once at
create (after the input-device
sources read, before the first
render) and re-reads on
resume beside it: enumerate
device ids and, only on a
non-empty enumeration, read
the first device's `productId`,
compared for non-zero and
discarded. No listener or
receiver is registered. A
handed-back non-zero product
id classifies reported; a
refused read, a null device,
a zero product id, or an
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
sources word. The flat status
always names the state
beside it:
`Input device product id: reported`
or `unknown`.

Nothing is gated: no login
refused, no input behaviour
changed. Reporting only.
Shell-owned, no SEAM
divergence, no wire change.

## Verification

Harness section 1082, 12 checks
(11529 total): the doc,
classification reported, the
other named answers (false and
null reading unknown), unread
never reading reported, no
state noted, the flat word,
the loop line always empty,
the initial read at create
after the sources read and
before the first render, the
resume re-read with no
listener, both status lines,
the pure model / platform
read, and each state on its
own flat word. The step-923
adjacency pin moved with the
new read (steps 925-1028)
and section 1082 is chained
at the end of section 1081.
Targeted compile of the pure
model + section 1082 ran
12/12 PASS; the activity read
shape was compile-checked
against android.jar. Whole
verify.sh remains owed from
step 931 (box memory
pressure) — do not claim it.

## First Quest run

At the login form the flat
status reads
`Input device product id: unknown`
(or the platform's answer)
beside the sources word, silent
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
