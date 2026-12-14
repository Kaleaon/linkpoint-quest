# M6 step 333 — radar names stand whole

Landed Dec 13, 2026. Remote: af30a23a.

## Why this step

Step 332's named next survey item: VrRadar still
capped the resident name at
`NAMEPLATE_MAX_TEXT_CHARS` (15) in `radarRowText`
and `radarRowsFor`, so a grid display name — up to
31 characters — lost its tail on the tap-to-IM row,
and the step-233 filter could not find a resident
by the part of their name past 15 either (the
haystack is the row text, by design).

## What landed

- Both caps move to `NAMEPLATE_WHOLE_TEXT_CHARS`
  (31, step 332's plate rule): the row and the
  filter haystack carry the whole display name;
  only past 31 does text clip, at that floor.
- No renderer change owed: step 329 already steps
  the row's type down over its 240 px name area,
  and the longest possible row — 31 chars plus
  " - 362 M" — is 39 chars, inside the 40-char
  scale-1 floor, so name and distance both stand.
- `NAMEPLATE_MAX_TEXT_CHARS` keeps its value and
  its remaining use (the plate full-height width
  cap). No new state, no wire/trunk/SEAM change.

## Verification

ProbeHarness section 387 (10 checks, harness 4607
total): a 31-char name whole on the row, the 15/16
boundary no longer cutting, clipping only past 31,
the "Resident" fallback unchanged, listed rows
carrying the whole name, the filter matching a
tail past 15 and still matching the distance,
short names unchanged, whole name + longest
distance fitting the row floor, and the rendered
row holding its tail glyphs. The section lives in
tools/ProbeHarnessRadarNameFit.kt, compiled beside
ProbeHarness.kt by verify.sh, like sections
332–386.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: next M6 piece
next run's call, survey first — remaining
take(maxChars) sites mostly wrapped / short fixed;
group powers / script-question pick stay passed
over.
