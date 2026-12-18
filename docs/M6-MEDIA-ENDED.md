# M6 step 465 — media ended, reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 464 reported the VIDEO decoder's
DRM info and left the DRM-preparation
surface not taken. A fresh survey of
the remaining surfaces found the
MediaPlayer and WebView listener sets
covered through step 464 except
`setOnDrmPreparedListener` /
`setOnDrmConfigHelper` (dead unless
DRM preparation is started, which
this shell never does — not taken)
and `onGeolocationPermissionsHidePrompt`
(cannot happen, step 442). The one
listener standing but saying nothing
was completion: the VIDEO decoder's
`player.setOnCompletionListener { }`
kept the last frame standing with no
word back, a deliberate "nothing to
report" from before the reporting
pattern of steps 448–464. Revisited
under that pattern it is a real gap:
a non-looping stream that reached
its end reads exactly like a stalled
or frozen face, and the wearer had
no word back that the media had
ended rather than died or hung. The
call carries nothing but the player
itself; taken honestly, it is not
read, stored or shown. Only the fact
that playback ended is reported,
once per decoder; a repeat (seek
back and play to the end again)
stays silent rather than restating
the identical content-free line over
whatever stands there. Nothing is
decided new: the last frame stands,
playback is not restarted, seeked or
stopped, and the decoder is not
released (steps 448–464 reasoning).
A looping player never completes, so
it never reports. DRM preparation
remains not taken: whether this
shell ever prepares DRM is its own
deliberate call.
`onGeolocationPermissionsHidePrompt`
stays not taken (step 442).
HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 464's:
  `MediaEnded` (REPORTED only for
  the first completion a decoder
  reports; repeats IGNORED;
  paused/objectMedia stated, changing
  nothing). There is no absent case:
  the call carries no content, so
  nothing else enters the model.
  Status lines: `FACE n ENDED` /
  `PARCEL ENDED`; IGNORED formats
  as the empty string and is never
  shown. First-per-decoder is the
  steps 440–464 reasoning: the line
  carries nothing about the stream,
  and a repeat would restate it
  identically.
- `AndroidMediaDecoderSource` gains an
  `onEnded` callback, a per-decoder
  `VideoStanding.endedReported`
  flag, and the standing
  `player.setOnCompletionListener`
  (already before `prepareAsync`)
  now reports instead of standing
  empty (SDK-verified via javap
  against android-37: `void
  onCompletion(MediaPlayer)` and
  `void setOnCompletionListener(
  OnCompletionListener)`; the
  listener predates minSdk 29, so no
  gate owed). It reports
  first-per-decoder, current only;
  the player the call carries is
  never read (the lambda parameter
  is unnamed), so nothing is
  retained, shown or logged,
  playback is not restarted, and the
  decoder is NOT stopped or released
  either: ended is information, not
  a refusal, and the error listener
  remains transport death. The
  reported flag lives on the
  per-decoder `VideoStanding`, so a
  replaced decoder starts fresh and
  its first call reports, while
  repeats on the same decoder stay
  silent. There is no transport
  analogue: the new-window transport
  is a WebView, not a player, so
  nothing there is ignored or
  reported.
- `QuestVrActivity` wires `onEnded`
  panel-else-touch exactly like
  `onDrmInfo`: the controls panel
  when it shows this object (not
  error-styled), else the touch
  status line. Moves nothing, sim
  never told.
- Harness section 519
  (`tools/ProbeHarnessMediaEnded.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only, invocation unchanged).

## Still owed

First run on a Quest: whether a
non-looping media face reaching its
end reports ENDED on device, and
that a looping face never does, are
device-run facts. Nothing here acts
on completion — it is reported once
per decoder, the last frame stands,
and playback stands as it did;
restarting or releasing on end
would be a separate deliberate
decision. HOME/reload, Asset
Blacklist and downloads remain
Joe's calls.

## Landing

Step landed Dec 17, 2026: remote
580934f14cbeca5ac974db41852a88944b2f2770,
tree 14971568cc1631daccc8a391373e88ac493b0607
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
the first run failed one unrelated
timing-sensitive check (connect falls
back to GetMesh when GetMesh2 is
absent) with section 519's 13 checks
passing; the re-run passed the harness
(6180 total, section 519's 13 checks
included) and the Android compile
stage, then the native stage stopped
exit 127 — the NDK r27c tree is gone
from this VM (disk cleanup; no
download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again. UNVERIFIED-ON-DEVICE.
