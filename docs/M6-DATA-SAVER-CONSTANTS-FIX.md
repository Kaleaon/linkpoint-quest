# M6 step 984 — data saver constants fix

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 983 read the multipath preference and left
"survey beyond ConnectivityManager multipath
(remaining unclaimed getters)". Surveying those
(`getNetworkPreference`, `getBackgroundDataSetting`,
`getProcessDefaultNetwork`, `getActiveNetworkInfo`
and kin, all unclaimed by case-insensitive grep)
meant re-reading the claimed getters' constants
with `javap -constants` on android-34 — and that
caught a live bug in step 931's data-saver model.

The platform constants are
`RESTRICT_BACKGROUND_STATUS_DISABLED = 1`,
`RESTRICT_BACKGROUND_STATUS_WHITELISTED = 2`,
`RESTRICT_BACKGROUND_STATUS_ENABLED = 3`.
Step 931 mapped 2 to ENABLED and 3 to
WHITELISTED — swapped. The effect was exactly
backwards from the design: the flat word read
`on` and the in-world `— DATA SAVER` warning
fired while this app was exempt, and both stayed
quiet (`whitelisted`, no warning) while the app
was actually restricted.

## Decision

Fix the pure model, nothing else moves:
`dataSaverState` now classifies 1 DISABLED,
2 WHITELISTED, 3 ENABLED; null/undefined still
UNKNOWN, never guessed at. The activity read
(`restrictBackgroundStatus` at create + broadcast
re-read), the flat word, the loop line and the
no-gate/no-exemption-ask rules are unchanged —
only which raw value means restricted. The
step-931 harness pins and
`docs/M6-DATA-SAVER-STATE.md` are corrected to
the platform values, with the swap recorded
rather than silently rewritten.

Shell-owned, no SEAM divergence, no wire change,
manifest untouched.

## Verification

Harness section 1038, 12 checks (11001 total):
the doc, 1/2/3 classifying disabled /
whitelisted / enabled (and explicitly not the
swapped state), unread unknown, warning and
loop line speaking only for raw 3, flat words
following the raw values, the model naming the
corrected constants and staying pure, the old
harness pins and old doc corrected, and each
state on its own flat word. Section 1038 is
chained at the end of section 1037. Targeted
compile of the pure model + section 1038
ran 12/12 PASS; whole verify.sh
remains owed from step 931 (box memory
pressure) — do not claim it.

## First Quest run

With data saver on and this app restricted, the
flat status should now read `Data saver: on`
with `— DATA SAVER` in-world; whitelisting the
app should read `whitelisted` and clear the
in-world word. Before this fix those two were
reversed.

## Landing

Landed remote d814d6cddc0993f7fed630f5f121e3a688f0cf23
(tree 30b17075 verified local=remote).
