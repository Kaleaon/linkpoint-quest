# M6 step 249 — page and filter a textbox dialog's message by its displayed wrapped lines

Landed Dec 11, 2026. Remote:
592ec2ffacaeeb03444693d64577fec35ca4ddc5.

## Why this step

Survey first: truncation caps, unfiltered paged
lists and unreachable text across the panel/model
code, the steps 243–248 survey. The group powers
views and the script-question pick stay passed over
(filtering could hide a granted bit); the
object-inspect description keeps its cut (127
characters fits its two lines); the notice composer
preview cut stays (step 244). What remained was the
textbox (llTextBox) script dialog: its message
showed the first eight wrapped lines with no page
and no filter, on the claim that llDialog's
512-byte cap fits eight full-width lines. That
holds only while the script sends no short lines —
explicit breaks (a list, a menu, instructions) run
past eight lines well inside 512 bytes, and the
rest was unreachable, the same defect family as
the invitation message (step 248) and the teleport
message (247). The button dialog already pages
(step 137) and filters (step 243); this step
extends both to the textbox shape over the same
model and field. No wire; the composer and SEND
are untouched.

## What landed

- Model in `VrScriptDialogPanel.kt`:
  `dialogMessagePageSize` is the one page-size
  definition (eight textbox, five button);
  `dialogMessagePageCount` / `dialogMessagePageLines`
  take the size (five by default, so button
  callers are unchanged); `dialogMessagePages`
  counts both shapes. `dialogMessageWrapped`
  narrows by the UP/DOWN scroll gutter only when
  the full-width wrap runs past one page — a
  fitting message (512 unbroken bytes wraps to
  seven lines) keeps its full width and one page,
  exactly as before. The wrap is a function of the
  message alone and never changes under a query.
- Filter: the step-243 `dialogMessageFilter`
  unchanged — blank is the identity, order kept,
  trimmed case-insensitive substring of each
  displayed wrapped line alone, never concatenated
  (a phrase split across a wrap boundary does not
  match). The FROM line, button labels, channel,
  object id and the textbox composer draft are not
  message lines, never haystacks.
- Geometry unchanged: FILTER top-left (IGNORE's
  mirror rect, x 48..168, y 12..44 at the default
  size) and UP/DOWN in the message area's right
  gutter are now drawn and hit on both shapes —
  FILTER whenever a dialog stands, lit while a
  query stands; UP/DOWN only while the (filtered)
  message runs past one page, dimmed past either
  end. Title "SCRIPT DIALOG", "(m/t)" while a
  query stands, then "(p/n)" when the matches
  page. NO MATCHES only while a query stands over
  a message with lines to match; a blank message
  keeps its dash (the panel's standing rule).
  Composer + SEND keep the chat view's rects and
  hits; no hit collisions.
- Keyboard: the existing `DIALOG_FILTER` field
  reused (zero rect, label FILTER, excluded from
  formFields, own draft + cursor, 63 cap, prompt
  "TYPE TEXT"), distinct from `DIALOG`, the textbox
  composer's field, so filtering never answers and
  answering never narrows. Second FILTER tap or
  blank DONE clears, page resets to 0 on
  apply/clear; status `FILTER "q": N OF M`.
- Activity: page clamp against the live matches
  writes back in the pixels provider, at the
  entry's page size; the click dispatch counts
  pages the same way. One query per dialog: it
  STANDS across the keyboard round-trip (the
  composer's own keyboard included), message
  paging, and CLEARS on answer / ignore / mute /
  send, when the dialog changes (the next queued
  prompt starts whole), at chat-panel close (incl.
  Exit VR), and on fresh login — the step-243
  clear sites, surveyed again; no new state.
- No new wire, no trunk change, so no SEAM entry
  is owed.

## Verification

ProbeHarness section 303 (10 checks, harness 3766
total): page size per shape and counts at eight;
eight-line page windows clamp; an explicit-break
12-line textbox message wraps whole past the old
cut and pages; the wrap narrows by the gutter
only past eight lines (a fitting 512-byte message
stays seven lines, one page); filter matching on
the textbox's wrapped lines (blank identity, order
kept); FILTER/scroll hits leave composer, SEND
and IGNORE alone; filtered lines page the matches
eight at a time; textbox NO MATCHES distinct from
unfiltered, match and blank; render pages the
message with UP dimmed on the first page;
DIALOG_FILTER distinct from DIALOG with the tap /
apply / status words. Three older checks re-pinned
to the new shape (fitting textbox one page, FILTER
hits and draws lit on textbox). verify.sh exit 0,
"M2 verify OK" (~31 min), one run, all ten PASS,
warnings pre-existing. Gate OK, remote tree ==
local tree (768a065dca2cca2f29d2ab5d7819474143229e89),
patch_ref 200, head re-read fresh.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: next M6 piece next run's call, survey
first — the group powers views and
script-question pick stay passed over (filtering
could hide a granted bit). Still owed: first run
on a Quest; the Asset Blacklist, per-account and
persisted, only if Joe wants it.
