# M6 step 872 — the same transient family across fresh login and Exit VR

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire (the Exit VR always-run
OFF rides the standing SetAlwaysRun send, the deselect
the standing ObjectDeselect).

## Survey

Step 871's candidate: the inspector target and its
buy/pay arms, the media keyboard mirror, the always-run
grid flag and the teleport-to-resident pending, across
a fresh login and Exit VR instead of a region move.
The two legs judge differently: a fresh login is a new
account and circuit, so nothing of the old login's may
stand or be sent; Exit VR keeps the same login and
region standing, so what closes must close truthfully
against the grid state that still stands.

What already stood, now pinned:

- **Fresh login closes the inspector whole**: view,
  target, cache, description filter, all seven arms,
  rename / description drafts, pay / media / contents
  sub-views, and the selected local id forgotten, never
  deselected — the selection died with the old circuit
  (step 357's fresh-login half).
- **Fresh login forgets always-run** (step 352): the
  new circuit's grid flag is its default OFF, nothing
  is persisted or silently re-sent, and the button
  reads the state the new grid holds.
- **The resident-teleport pending clears on both
  legs** (step 139): no arrival in a new login, and no
  re-entry after Exit VR, names the old teleport's
  resident.
- **Exit VR closes the inspector's arms and
  sub-views** through `closeChatPanel` (steps 81/109/
  114/115/167-170/366/367/370/417): every armed
  confirm disarms, the drafts clear, pay / media /
  contents close. A buy / pay already sent stands on
  both legs' terms — fresh login drops its pending
  record with the account; Exit VR leaves the sent
  payment's confirmation to land on the flat line.

The real set:

- **The media keyboard mirror stood on both legs.**
  Fresh login nulled the keyboard field and reset the
  keyboard but never dropped the mirror; Exit VR rode
  `closeChatPanel`, which did the same. The mirror —
  a password field's included — stood over a page
  that died with the old login, or over a page nobody
  was typing into after Exit VR, until a reopen
  happened to reset it. Step 871 cleared it for a
  region move; the login and panel legs had not.
- **The selected local id stood across Exit VR** (and
  every panel close): the inspector closed, its arms
  disarmed, but the grid selection it made was never
  deselected and the local id never forgotten, against
  step 357's "the selection goes with the view". Same
  login, same region — so unlike the region move,
  a deselect here names the object it selected.
- **Exit VR forgot always-run without telling the
  grid.** Exit VR is not a logout: the same login
  stands, the grid flag it was told ON still stands,
  and re-entering VR showed an OFF button over a
  running avatar — two taps from stopping, the mirror
  image of step 871's region mismatch. The inspector
  status error flag likewise stood across the panel
  close that blanked its status.

## Fix

- `clearMediaKeyboard()` beside the keyboard reset on
  fresh login, and inside `closeChatPanel` beside its
  keyboard reset — so Exit VR and every panel close
  drop the mirror with the keyboard, the chat / radar
  toggles' existing rule made general.
- `closeChatPanel`'s inspector block deselects and
  forgets the selected local id and clears the status
  error flag with the status. The deselect is safe
  here precisely where step 871 forbade it: no region
  move has happened, so the number still names the
  selected object; a refused deselect is harmless
  (the selection dies with the circuit anyway).
- Exit VR tells the grid OFF before forgetting a
  standing always-run ON, and forgets only on a
  successful send — the toggle's discipline, so a
  refused send keeps the ON claim that is still the
  state the grid was last told. OFF needs no telling.
  Fresh login is unchanged: forget, never re-send.

Deliberate stands: the inspect cache and derender set
across Exit VR (same login, full-id keyed), sent
money on Exit VR, the notice composer's drafts (step
61's exception), and everything fresh login already
cleared.

## Harness

Section 926, 10 checks: doc referenced, fresh login's
inspector / arms / sub-views whole, fresh login's
media mirror, the panel close's mirror and selection
deselect, the panel close's arms and sub-views pinned,
Exit VR's always-run tell-or-keep with the model's
standing behaviour, fresh login's always-run forget
with no re-send, the resident pending on both legs,
and the cache / sent-money stands.

## First Quest run

Type into a media page field (password if handy),
then Exit VR and re-enter, and separately log in as
another account: no keyboard or mirror stands either
time, and the first media keyboard starts empty.
Open an inspector, Exit VR, re-enter: no inspector
stands and the object is no longer selected. Turn
ALWAYS RUN on, Exit VR, re-enter and walk: walking,
button OFF, one tap runs again; get kicked with it on
instead and log back in: OFF, as a fresh login always
was. Teleport to a resident, Exit VR before landing:
no arrival line names them later.

## Landing

Remote 5004ad5234d7a632dd31f5b52a0d24a0186084e8,
tree ff39a498489c6d531fc59ee91630fa4eddea4594
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 926, 10 checks, 9775 total; whole
verify.sh section 926 all 10 PASS, no FAIL, harness
+ Android compile passed, native 127 expected
(NDK gone). Local b843130f. UNVERIFIED-ON-DEVICE.
