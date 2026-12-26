# M6 step 849 — silent root/outfit fetches belong to their login

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing extra is sent —
a stale reply simply drops instead of merging.

## Survey

Step 848's candidate, verified in code. The two silent
per-login inventory fetches — the root contents
(`loadInventoryRoot`, step 13) and the Current Outfit
Folder (`loadOutfit`, step 18) — had no loading flag, no
clock and no generation. Each waits up to 15 s for the
caps map, then on a `fetchInventoryFolder` HTTP post that
gives up at 60 s, and merges into whatever `inventory` /
`outfit` stands when it lands:

- A fresh login replaces both wholesale, so a reply
  landing after a re-login merged the old account's root
  contents into the new one's inventory (marking the old
  root loaded in it), or stood the old account's worn set
  as the new one's outfit — the worn rows then offered
  detach for attachments the new account never wore.
- Worse, the two run sequentially in the connect
  coroutine: `loadOutfit` starting after a re-login read
  the *new* skeleton's COF folder and fetched it through
  the *old* login's region connect.
- Within one login, a root snapshot asked for at connect
  merging after the wearer had already loaded (and
  changed) the root through the inventory view would
  resurrect what changed meanwhile, wholesale.

## Fix

- `silentInventoryFetchStands` (VrInventory.kt): the
  fetch stands only while its captured login generation
  is still current AND the folder it asked for is still
  the folder the current skeleton names for that role
  (the root id, or the type-46 COF, re-derived at each
  judgement). A null captured folder never stands.
- The activity carries `loginInventoryGeneration`,
  bumped where a fresh login replaces the inventory —
  which retires any silent fetch still out from the
  previous login — captured there as `loginGeneration`
  and threaded to both fetches. Each judges the guard
  before the caps wait, after it, and on landing, so a
  stale fetch neither waits, nor posts, nor merges.
- The root merge also re-checks `loaded` on landing: a
  root already loaded through the view stands over the
  older silent snapshot.
- No timeout narration: these fetches are silent by
  design (the inventory view retries on open, the outfit
  marks only this login's rezzes until the COF lands),
  so there is no status line to name a miss on — the
  generation guard is the whole fix. Exit VR needs no
  clear: same login, the merge is still wanted.

## Verification

Harness section 903, 10 checks
(tools/ProbeHarnessSilentInventoryFetch.kt): the guard's
same-login / later-login / folder-moved / missing-folder
arms, plus the activity bumping and threading the
generation, judging both fetches, re-deriving the COF,
and the loaded-root re-check. `verify.sh` compile list
updated.

## Still owed

First run on a Quest: re-login while the root/COF fetch
is still out (slow region) and confirm the new account's
inventory and worn rows carry nothing of the old one's.
Layer 2 / face social cues remain blocked on the
linkpoint-base gaze→LookAt surface. Next candidate:
survey other silent per-login launches in the connect
coroutine for the same cross-login landing shape.

## Landing

Step landed Dec 25, 2026: remote
b6fe8d001b2e9c9ae906afcc607fc3399360406d, tree
8bcd3a0cb37e98f52f4280c1319959e0f5b70870 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200. Verify: whole `verify.sh`
run — section 903 all 10 PASS (9545 total), no FAIL;
Android compile stage passed; native 127 expected
(NDK gone). UNVERIFIED-ON-DEVICE.
