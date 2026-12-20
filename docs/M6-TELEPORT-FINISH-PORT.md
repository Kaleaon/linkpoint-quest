# M6 step 564 — teleport finish port

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## The gap

Step 563 named the next M6 survey:
Long→Int truncations / SkyDraw buffer
sizes. SkyDraw's buffers size off the
fixed subdivision-2 dome (162 vertices,
960 indices), so no wrap stands there.
The truncation survey found
`parseTeleportFinish` (VrEventQueue.kt)
reading `SimPort` and `CircuitCode` with
`Number.toInt()`, which truncates rather
than refusing:

- A Long port of 2^32+9001 aliased to
  port 9001 — a destination the event
  never named, which the re-enter loop
  then dials with the circuit code.
- Any Int outside 1..65535 (0, negative,
  65536+) stood as a port whole; nothing
  downstream bounds it before the circuit
  factory.
- A fractional real (9001.5) dropped its
  fraction, and NaN became port 0.
- A Long circuit code past 2^32 aliased
  onto another circuit's code, which is
  then sent in UseCircuitCode /
  CompleteAgentMovement to the
  destination.

## The change

Shell-owned only; no trunk file touched,
no SEAM entry owed. Both fields now read
through `exactIntOrNull`: Byte/Short/Int
as before, a Long only inside the Int
range, a real only when finite, integral,
and in range (a Float at 2^31 refuses —
`Int.MAX_VALUE.toFloat()` rounds up to
it and `toInt()` would saturate). The
port must additionally be a real UDP
port, 1..65535. Refusals take the
parser's existing malformed path — null,
the session stays where it is. A
malformed numeric circuit code refuses
the whole arrival rather than aliasing
another circuit; absent or non-numeric
still defaults to the current circuit's
code, as before, and ordinary Int /
integral Long / integral real values read
bit-for-bit.

## Verification

Harness section 618, 8 checks: ordinary
port/circuit exact, port 1/65535 and
circuit Int.MIN/MAX boundaries exact, a
Long port past 2^32 and 65536 refusing,
zero/negative ports refusing, fractional
and non-finite ports refusing, a Long
circuit code past 2^32 refusing, integral
Long/real reading as before with the
absent-circuit default preserved, and a
source scan that no truncating
`Number.toInt()` remains in the parser.
