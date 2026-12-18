# M6 step 487 — audio stream address never logged

UNVERIFIED-ON-DEVICE.

## Survey

Steps 479–486 closed the parcel
audio/video seek twins (silenced,
reopened, to-zero, STOP-rewind,
from-ended). Surveying the stream
handling that remains, the ported
`StreamPlayer` still wrote the
parcel stream's full address to
the device log in two places: the
player error listener
(`"Stream error $what/$extra for
$address"`) and the failed-open
catch (`"Could not open $address:
${e.message}"`). The same catch
also surfaced the exception's own
message as the ERROR status word,
and a `setDataSource` failure
message can carry the address it
refused. Media addresses are
compare-only in this shell — they
name the parcel owner's stream,
published in-world on the owner's
terms, not ours to persist in a
device log other apps and bug
reports can read. A grep of the
quest tree confirmed these were
the only two log lines naming a
media address.

## What landed

- `xr/VrParcelMusic.kt`: the pure
  `audioStreamErrorLog(what, extra)`
  — the error line built from the
  codes alone — and
  `audioStreamOpenFailureLog()` —
  the fixed failed-open line. The
  codes stay for diagnosis; neither
  function takes the address, so
  no caller can log it through them.
- `audio/StreamPlayer.kt` (ported
  file, divergence recorded in
  docs/SEAM.md, blob pin moved):
  the error listener logs through
  the pure rule; the failed-open
  catch logs the fixed line and
  stands it as the status word
  instead of the exception message.
  The address still reaches
  `setDataSource` — playback is
  unchanged, only the telling is.

## Verification

Harness section 541, 13 checks:
the pure lines carry the codes
and no address slot, no log line
in the player interpolates the
address or exception text, both
sites route through the rules,
the status word is the fixed line,
and the seam records the
divergence. No check claims a
stream played.

## Landing

Step landed Dec 18, 2026: remote
de0488c97d411b00f214de2e3dfbe6401850936e,
tree aff5569577a1bda5737422ac8fdf8dce8a0a0909
verified local = remote, sync
gate OK, standing 422 on
ref-create, patch_ref 200, head
re-read separately. Verify: one
run of the fixed verify.sh passed
the harness (6466 total, section
541's 13 checks included) and the
Android compile stage, then the
native stage stopped exit 127 —
the NDK r27c tree is gone from
this VM (disk cleanup; no
download taken, source-only).
This step touches no native code,
so the stages covering it passed;
the native check is owed once an
NDK stands again.
UNVERIFIED-ON-DEVICE.
