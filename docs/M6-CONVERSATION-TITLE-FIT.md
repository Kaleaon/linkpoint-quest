# M6 step 266 — conversation titles fit whole

Landed Dec 12, 2026. Remote:
226e1b773902f76a7640d12f9c2ccaa9d49d54ec.

## Why this step

Survey first: steps 263–265 fitted the reader,
inventory and group/member-name titles. The
conversation views were the remaining name-bearing
titles: the IM thread titles itself with the peer's
name and the group session with the group's name,
centred — and the centred draw clipped nothing, so a
long name ran off both panel edges and under the
PROFILE / MUTE / LEAVE buttons drawn after it; its
middle and tail were lost. The title row's buttons
leave a free span far narrower than the panel (at
1024 wide: chat 96 px between OFFERS' end and SAVE,
IM thread 672 before PROFILE, group session 224
before MUTE), so the full-width fit of steps 263–265
would still have hidden a segment behind a button.
Fixed-word and count titles already fit and stay
exact. Group powers / script-question pick stay
passed over, and Asset Blacklist waits on Joe.

## What landed

- `centredTitleScale` / `centredTitleMaxChars` in
  PanelPixels.kt: the title scale stepped down while
  the title is longer than the free span holds,
  floor 1, using the centred draw's own width math.
- The shared conversation renderer computes the span
  from the title-row buttons actually drawn (OFFERS
  on the left in the chat view; the nearest of SAVE /
  FRIENDS-or-MUTE / PROFILE-or-LEAVE on the right)
  and draws the title at the fitted scale, capped at
  that scale's span width. At the default panel a
  35-char peer name fits whole at scale 3, a 35-char
  group name at scale 1 (37 held; a longer name clips
  only at that floor), and "CHAT" / short names draw
  exactly as before.
- No new state to clear: the scale derives at
  render. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 320 (10 checks, harness 3937
total; no older check re-pinned): each view's span
fitting whole, the scale-1 floor, short/empty titles
at title type, each render drawing a long name's
tail clear of PROFILE / MUTE, a stepped-down title
clearing the log area, the short chat title
unchanged, and a half-panel render.
Fixed verify.sh: first run all ten PASS plus one
unrelated connect flake; rerun exit 0
"M2 verify OK", all ten PASS, warnings
pre-existing. verify.sh
header updated.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — group powers /
script-question pick stay passed over.
