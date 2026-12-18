# M6 step 474 — audio stream stall before prepared stands pending

UNVERIFIED-ON-DEVICE.

## Survey

Steps 467/472 stood the buffering
stall and its pending shape, but the
buffering rule knew only `ended`: the
info listener is registered before
`setDataSource`/`prepareAsync` and
nothing gated it on `prepared` or
`errored`. A stall reported while the
stream was still preparing took the
STALLS arm and overwrote PREPARING
with BUFFERING, and its end flipped
the word to PLAYING while apply —
gated on prepared-and-unerrored since
step 470 — could not have started
anything. Worse, a stall reported
after an error flipped ERROR to
BUFFERING and then PLAYING over a
dead player, losing the error word
the deliberate retry (step 469) waits
behind. The seek path never had this
hole: a seek is only issued once
prepared and its flag is cleared by
end/error/release.

## What landed

- `xr/VrParcelMusic.kt`:
  `audioStreamBuffering` gains
  `prepared` (default true) and
  `errored` (default false) inputs, so
  the older sections' calls stand: a
  stall on an errored stream is
  IGNORED; a stall begun before
  prepared returns PENDING — the flag,
  not the BUFFERING word — the same
  pending shape step 472 gave a stall
  begun while paused. Its end still
  RESUMES, clearing the flag wanted
  or not, prepared or not.
- `audio/StreamPlayer.kt`: the info
  listener passes `prepared` and
  `errored` to the rule, and the
  stall-end word flip is gated on
  `prepared` as well as the want and
  no pending seek, so a pending stall
  ending before prepared leaves
  PREPARING standing. Prepared
  arriving under a standing stall
  surfaces BUFFERING through apply,
  the start gated on the flag
  throughout. No new status word,
  nothing told to the sim. The port
  blob SHA moved, SEAM divergence
  recorded.
- Harness section 528
  (`tools/ProbeHarnessAudioStreamBufferingUnprepared.kt`),
  13 checks; the section 521 call pin
  and the stall-end flip pins in
  sections 522/526/527 moved; the
  fixed verify.sh list gained the file
  (contents edited only, invocation
  unchanged).

## Still owed

First run on a Quest: that a stall
reported during prepare reads
LOADING STREAM... then BUFFERING on
device, and a stall after an error
leaves COULD NOT PLAY standing, are
device-run facts. HOME/reload, Asset
Blacklist and downloads remain Joe's
calls. DRM preparation remains not
taken.
