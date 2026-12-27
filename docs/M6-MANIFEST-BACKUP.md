# M6 step 905 — backup exclusion covers device transfer too

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Defect

Step 904's candidate: re-survey the remaining platform
declarations (icon/banner resources, extractNativeLibs /
largeHeap need, dataExtractionRules). The survey:

- **Icon/banner:** there is no `res/` tree at all, so no
  icon is declared or referenced — nothing is broken (the
  shell shows the default icon), but a real launcher icon
  is its own step, not a one-line declaration.
- **extractNativeLibs:** every native load in the shell is
  `System.loadLibrary("quest_xr")` (the JNI bridges), and
  AGP's default non-legacy packaging loads page-aligned
  `.so` files straight from the APK. Extraction is not
  needed; declaring it would only bloat installs.
- **largeHeap:** the heavy memory — Filament, textures,
  the OpenXR session — is native / off-heap, and there is
  no on-device OOM evidence to justify a bigger Java heap.
  It stays undeclared until a real Quest says otherwise.
- **queries / foreground service:** nothing in the shell
  resolves intents (no `startActivity` / `ACTION_VIEW`)
  and no service exists, so neither declaration is owed.
- **dataExtractionRules — the real gap.** Step 904 set
  `allowBackup="false"` so the persisted chat / IM / group
  logs, the L$ ledger, saved account names and the mute
  cache would not leave the headset by backup. At
  targetSdk 35 that stops cloud backup, but on Android 12+
  it does **not** stop device-to-device transfer — that is
  governed solely by `dataExtractionRules`, and if the
  `<device-transfer>` section is absent everything
  transfers. Quest OS is Android 12L-based, so setting up
  a replacement headset would migrate the whole
  conversation history despite step 904. The pre-31 half
  was missing too: minSdk is 29, and Android 10/11 devices
  read the legacy `fullBackupContent` rules file instead —
  which also did not exist.

## Fix

- `app/src/main/res/xml/data_extraction_rules.xml` —
  `<cloud-backup>` and `<device-transfer>` both exclude
  every domain (`root`, `file`, `database`, `sharedpref`,
  `external`, each `path="."`). The `external` domain
  covers the `getExternalFilesDir` exports as well.
- `app/src/main/res/xml/backup_rules.xml` —
  `<full-backup-content>` excluding the same five domains
  for Android 10/11, so the exclusion holds on every
  supported OS and survives even if `allowBackup` is ever
  revisited.
- `<application>` gains
  `android:dataExtractionRules="@xml/data_extraction_rules"`
  and `android:fullBackupContent="@xml/backup_rules"`;
  `allowBackup="false"` stands. Nothing is included
  anywhere — a fresh headset starts with empty logs by
  design, the same on-device-only rule as
  docs/EYE-TRACKING.md. If Joe ever wants logs to migrate
  with the wearer, that is a deliberate opt-in to design,
  not a default to inherit.

## Verify

Harness section 959 (10 checks): the doc is referenced
from the manifest; both rules attributes are declared
exactly once on `<application>`; the extraction rules
parse as well-formed XML with the right root (verify.sh's
kotlinc path never runs aapt, so text pins alone would
not catch a malformed rules file); the cloud-backup and
device-transfer sections each exclude all five domains
exactly once; no `<include>` appears in either file and
the exclude counts are exact (10 + 5); the legacy rules
parse with the right root and exclude all five domains;
`allowBackup="false"` stands with no `true` contradicting
it; the need still stands (minSdk 29 / targetSdk 35 in
the build file, the log/ledger/saved-account prefs and
the external-files exports still exist); and no creep
(no largeHeap / extractNativeLibs declarations, the
cleartext and VR-category declarations stand). Whole
verify.sh: harness + Android compile pass, native 127
expected (NDK gone). The real proof is a device-transfer
setup on a second Quest — this step makes that transfer
carry nothing rather than replacing it.

## Landing

Landed Dec 27, 2026 as remote fe28cdc8401086366d91d5a04739111fc425825c
(tree c1f9045ad33ad9ba10cb31c4bac4a3c904f629f9, verified
local=remote). Whole verify.sh: one run, section 959 all 10
PASS, no FAIL, harness + Android compile passed (reached
native), native 127 expected (NDK gone). Harness total
10103 checks. UNVERIFIED-ON-DEVICE.
