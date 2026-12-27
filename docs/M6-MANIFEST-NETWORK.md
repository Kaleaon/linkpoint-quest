# M6 step 903 — the manifest declares networking

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Defect

Step 902's survey exhausted the transient status-arm
family, so this run re-surveyed for the next genuinely
workable piece and found a first-run blocker instead:
`app/src/main/AndroidManifest.xml` declared exactly four
permissions, all capture-related (eye, hand, body, face),
and no `android.permission.INTERNET` anywhere in the
tree. The `<application>` element carried no
`android:usesCleartextTraffic` and no
`networkSecurityConfig`. The header comment still called
it the M1 skeleton manifest that "only launches the flat
probe + login activity" — the network half of the
manifest never landed when the shell grew past the probe.

Consequences on a real Quest:

- **No INTERNET, no sockets.** Android denies socket
  creation without it, so every network path fails at
  first use: login over `HttpURLConnection`
  (`core/net/Http.kt`), the UDP region circuit
  (`DatagramSocket`, `core/net/Circuit.kt`), caps and
  asset/texture fetches, media head probes, parcel
  music/media streams. Even an HTTPS grid login cannot
  open a connection. The first Quest run would have died
  at the login form, before any in-world work was
  reachable.
- **No cleartext opt-in at targetSdk 35.** Cleartext HTTP
  is blocked by default since API 28, so INTERNET alone
  would still leave the OpenSim presets broken: OSgrid
  and Kitely log in over `http://` (`core/login/Login.kt`),
  custom grids default to `http://`, and OpenSim seed
  capabilities / parcel streams are routinely plain HTTP
  on hosts the wearer or parcel owner chooses.

No dependency rescued this: the merged manifest carried
only the four capture permissions plus the OpenXR loader's.
The flat trunk declares both lines; the Quest shell
simply never got them.

## Fix

- `<uses-permission android:name="android.permission.INTERNET" />`
  — a normal install-time permission, no runtime prompt,
  no interaction with the eye/face privacy gating in
  docs/EYE-TRACKING.md; gaze/pose capture rules untouched.
- `android:usesCleartextTraffic="true"` on `<application>`.
  App-wide rather than a domain list because arbitrary
  user-entered grids and parcel stream hosts cannot be
  enumerated; this matches the flat trunk. It is a
  store-review justification item if distribution ever
  goes beyond sideload/SideQuest (already an open question
  for Joe in docs/SCOPE.md) — named here plainly rather
  than discovered there.
- Deliberately **not** `ACCESS_NETWORK_STATE` (which the
  trunk also declares): nothing in the Quest shell reads
  `ConnectivityManager`, so the permission waits for a
  consumer. The harness pins its absence so it is added
  deliberately, not by copy.
- The stale M1 header comment now names what the manifest
  actually carries.

## Verify

Harness section 957 (10 checks): the doc is referenced
from the manifest; the manifest parses as well-formed
XML (verify.sh's kotlinc path never runs aapt, so text
pins alone would not catch a malformed manifest);
INTERNET is declared exactly once, as a plain
install-time declaration outside `<application>`;
cleartext is true exactly once on the application
element, with no `false` and no `networkSecurityConfig`
contradicting it; the four capture permissions and their
optional (`required="false"`) features still stand, so
Quest 2/3/3S installability is unchanged; the need still
stands (http OSgrid/Kitely login URLs, the circuit's
`DatagramSocket`, `Http.kt`'s `HttpURLConnection`); and
`ACCESS_NETWORK_STATE` stays absent while no
`ConnectivityManager` consumer exists. Whole verify.sh:
harness + Android compile pass, native 127 expected
(NDK gone). The real proof is still the first Quest
login — this step unblocks it rather than replacing it.

## Landing

Landed Dec 27, 2026 as remote 07598f534a058396f8dd4afc7cfbe7d0e634f9e0 (tree 44148fa8a6d4a753bff2e6f9d337956076a4f7c9, verified local=remote). Whole verify.sh: run 1 section 957 eight PASS, two pins counting comment mentions (capture permission names, ACCESS_NETWORK_STATE in the manifest comment) fixed to count declarations; run 2 section 957 all 10 PASS, no FAIL, harness + Android compile passed (reached native), native 127 expected (NDK gone). UNVERIFIED-ON-DEVICE.
