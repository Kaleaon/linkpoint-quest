package app.linkpoint.quest.session

/**
 * Whether a blocking-HTTP completion launched
 * on one circuit may land on the connect as it
 * stands now (M6 step 851 —
 * docs/M6-CIRCUIT-LANDING.md).
 *
 * A same-instance re-enter (crossing /
 * teleport) closes the old circuit and
 * reconnects on the neighbour inside the same
 * [RegionConnect], so `state == CONNECTED`
 * alone cannot tell the old region's landing
 * from the new one's: a caps / environment /
 * ObjectMedia / head-probe fetch still blocked
 * in HTTP when the crossing tears the circuit
 * down returns after the new region is already
 * CONNECTED and, judged on state alone, lands
 * the old region's answer over the new
 * region's state. The media-navigate POST
 * already carried a circuit epoch for exactly
 * this (M6 step 406); step 851 generalizes it
 * to every such landing.
 *
 * The landing stands only while the epoch
 * captured at launch is still the connect's
 * epoch (the epoch moves when a circuit
 * closes) AND the connect is CONNECTED.
 * A stale landing drops whole — no tracker
 * mark, no counter — because the trackers
 * were cleared with the old circuit and the
 * new region must not inherit the old
 * region's retry or fetched state.
 */
fun circuitLandingStands(
    capturedEpoch: Int,
    currentEpoch: Int,
    connected: Boolean,
): Boolean = capturedEpoch == currentEpoch && connected
