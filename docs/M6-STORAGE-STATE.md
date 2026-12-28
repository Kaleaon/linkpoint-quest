# M6 step 928 — device storage state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–927 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save. Device
storage was still unclaimed: nothing read the usable
space on the volume the shell writes to (surveyed by
grep: no `StatFs`, no `getUsableSpace`/`usableSpace`,
no `DEVICE_STORAGE` anywhere in the shell, tools or
docs). A Quest's storage fills quietly — other apps,
captures, downloads — and when it does, this viewer's
texture, mesh and cache writes start failing with no
word for the cause. Immersed, the wearer sees a world
that stops loading detail. "How much room is left on
this headset?" also had no answer at the login form.
This is the battery and thermal gauges' hole (steps
925–926) for space instead of charge or heat.

## Decision

Surface, never gate (pure half in
`quest/storage/StorageState.kt`). The activity reads
`filesDir.usableSpace` — the usable space on the
volume holding the app's own files, which is the
volume its caches write to; `java.io.File` over
`StatFs` because it needs no path plumbing and no
platform type in the read. The read lands once at
create and again on every `onResume`: there is no
storage-change broadcast worth a receiver, and space
changes exactly while the wearer is away in Horizon
OS settings deleting apps — returning is when the
new number matters. No permission is needed to ask
about one's own volume, so the manifest does not
change. A refused or failed read leaves unknown
standing; a read answering zero usable *and* zero
total is a broken read, not a full volume, and also
reads unknown. Cold start creates nothing heavy: one
stat of the app's own directory.

The pure model classifies the read: under 256 MiB
free is CRITICAL, under 1 GiB is LOW, 1 GiB or more
is OK, and a read that could not answer (null, or a
negative no platform reports) is UNKNOWN — never
guessed at, never alarmed on, and not OK: an
unanswered read is not evidence there is room. Zero
is a real answer — a full volume — and reads
CRITICAL. The thresholds are reporting thresholds: a
busy region's texture and mesh cache working set is
measured in hundreds of megabytes, so LOW speaks
while there is still time to clear space between
sessions and CRITICAL speaks when even one region's
fetches can start failing mid-session. Tuned on
hardware if a real Quest shows they speak too early
or too late.

The flat status line always names the free space
beside power save: `Storage: 12.3 GB free`,
`512 MB free`, or `unknown` when no read could
answer.

The in-world loop line speaks only when space runs
low (`— STORAGE LOW`) or critical
(`— STORAGE CRITICAL`). Plenty free is the normal
state; a standing word for it would bury the lines
that matter, the same rule the network, battery,
thermal and power-save lines follow. Unknown says
nothing.

Nothing is gated on the storage state: login is
never refused, the circuit is never torn down, and
no cache is purged. Reporting only, honestly: this
step does not shed cache or refuse fetches in answer
to low space — claiming a response the shell does
not make would be worse than none, and deleting the
wearer's cached world unasked would be worse still.
The wearer gets the word and can free space
themselves in Horizon OS settings; returning
refreshes the number.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 982, 11 checks (10337 total): the
thresholds classifying at both boundaries, a full
volume reading critical, an unread or negative read
reading unknown and not OK, warning only
low/critical, the flat word's human sizes and
unknown, the loop line speaking only low/critical
with critical named, the initial read at create
after power-save and before the first render (with
the UNKNOWN-until-read pin), the onResume refresh
with no polling loop, both status lines carrying
the state, and no manifest permission / pure model /
StatFs / purge. The step-923 adjacency pin moved
with the new read (storage now stands between the
power-save register and the first render) and was
updated. Whole verify.sh result is recorded in the
landing note below.

## First Quest run

At the login form, the flat status reads
`Storage: <n> GB free` beside the power-save word —
check it against Horizon OS settings' storage
figure for the same headset; they should agree to
within the reserved-space difference usable space
already accounts for. Fill the headset past 1 GiB
free (or trust a nearly-full one): the flat word
drops to MB and in-world the loop line gains
`STORAGE LOW`; under 256 MiB it reads
`STORAGE CRITICAL`. Delete something in Horizon
settings and return: the number refreshes on resume
without restarting the viewer — that pairing is the
check. Note whether texture/mesh loading visibly
degrades before CRITICAL on a real cache; if it
does, the thresholds move up, tuned on hardware,
not claimed here.

## Landing

Landed Dec 28, 2026: remote
61cb798fc02db128cebe7513b1d943956dce22b0, tree
5d7f867f1b488b49b3700e6e1d48df50ceced7ca verified
local=remote. Whole verify.sh: an interrupted first
attempt (runtime restart during harness compile, no
result), then section 982 10/11 with the sole failure
this step's own flat-word size fixture (a 12.3 GB
boundary value a hair under the tenth), fixed in the
harness. Final run no FAIL (10337 PASS), harness +
Android compile passed (reached native), native 127
expected (NDK gone).
