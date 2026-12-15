package app.linkpoint.quest.tools

import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Msg
import app.linkpoint.core.net.WireReader
import app.linkpoint.core.net.WireWriter
import app.linkpoint.quest.xr.MuteListFetch
import app.linkpoint.quest.xr.TaskInventoryFetch
import app.linkpoint.quest.xr.XFER_ABORT_RESULT
import app.linkpoint.quest.xr.xferAbortSend
import java.util.UUID

/**
 * ProbeHarness section 427 (M6 step 373) lives
 * in its own file, like sections 332-426:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: Messages.abortXfer sat vendored with no
 * caller — both Xfer downloads (the mute-list seed,
 * an object's contents) abandoned a broken download
 * silently and left the simulator retransmitting
 * unconfirmed packets until its retry window ended
 * the transfer. Now every unconfirmed abandonment
 * sends AbortXfer for its xfer id; a truncated EOF
 * (confirmed, then failed) and a simulator abort
 * send none. Docs: docs/M6-XFER-ABORT.md.
 */
internal fun xferAbortChecks() {
    val agent = UUID.randomUUID()
    val session = UUID.randomUUID()
    fun packet(xferId: Long, num: Int, payload: ByteArray, last: Boolean) =
        Incoming.SendXferPacket(
            xferId,
            (num.toLong() and 0x0FFFFFFFL) or (if (last) 0x80000000L else 0L),
            payload,
        )
    fun sizedPacket0(xferId: Long, size: Int, payload: ByteArray, last: Boolean = false) =
        packet(
            xferId, 0,
            WireWriter().s32(size).bytes(payload).toByteArray(),
            last,
        )
    fun isAbort(send: app.linkpoint.core.net.Outgoing?, xferId: Long): Boolean {
        if (send == null || send.id != Msg.AbortXfer || !send.reliable) return false
        val r = WireReader(send.body)
        return r.u64() == xferId && r.s32() == XFER_ABORT_RESULT
    }
    fun muteDownloading(): MuteListFetch {
        val fetch = MuteListFetch()
        fetch.request(agent, session, 0L)
        fetch.onMuteListUpdate("mutelist-123.dat")
        return fetch
    }
    fun taskDownloading(): TaskInventoryFetch {
        val fetch = TaskInventoryFetch()
        fetch.request(agent, session, 7L)
        fetch.onReplyTaskInventory(
            Incoming.ReplyTaskInventory(UUID.randomUUID(), 1, "contents.dat"),
        )
        return fetch
    }

    // --- 427. M6, xfer abort, step 373
    // (docs/M6-XFER-ABORT.md).
    check("the abort send is a reliable AbortXfer carrying the id and result 0") {
        XFER_ABORT_RESULT == 0 && isAbort(xferAbortSend(42L), 42L)
    }
    check("a mute-list gap aborts its download and fails") {
        val fetch = muteDownloading()
        val bad = fetch.onPacket(packet(1L, 1, byteArrayOf(1, 2, 3), false))
        bad.failed != null && bad.seed == null &&
            isAbort(bad.sends.singleOrNull(), 1L) &&
            fetch.state == MuteListFetch.State.IDLE
    }
    check("a mute-list first packet with no size prefix aborts") {
        val fetch = muteDownloading()
        val bad = fetch.onPacket(packet(1L, 0, byteArrayOf(1, 2), false))
        bad.failed != null && isAbort(bad.sends.singleOrNull(), 1L)
    }
    check("an out-of-range mute-list size aborts") {
        val fetch = muteDownloading()
        val bad = fetch.onPacket(sizedPacket0(1L, -1, byteArrayOf()))
        bad.failed != null && isAbort(bad.sends.singleOrNull(), 1L)
    }
    check("a mute-list overrun aborts") {
        val fetch = muteDownloading()
        val bad = fetch.onPacket(sizedPacket0(1L, 2, "01234".toByteArray()))
        bad.failed != null && isAbort(bad.sends.singleOrNull(), 1L)
    }
    check("a truncated mute-list EOF confirms and sends no abort") {
        val fetch = muteDownloading()
        val done = fetch.onPacket(sizedPacket0(1L, 10, "01234".toByteArray(), last = true))
        val send = done.sends.singleOrNull()
        done.failed != null && send != null &&
            send.id == Msg.ConfirmXferPacket && !send.reliable
    }
    check("a stray packet and a simulator abort send no abort back") {
        val fetch = muteDownloading()
        val stray = fetch.onPacket(packet(99L, 0, byteArrayOf(1), false))
        val aborted = fetch.onAbort(1L)
        stray.sends.isEmpty() && stray.failed == null &&
            aborted.sends.isEmpty() && aborted.failed != null
    }
    check("a contents gap aborts its download and fails") {
        val fetch = taskDownloading()
        val bad = fetch.onPacket(packet(1L, 2, byteArrayOf(1), false))
        bad.failed != null && bad.items == null &&
            isAbort(bad.sends.singleOrNull(), 1L) &&
            fetch.state == TaskInventoryFetch.State.IDLE
    }
    check("a contents overrun aborts") {
        val fetch = taskDownloading()
        val bad = fetch.onPacket(sizedPacket0(1L, 1, "012".toByteArray()))
        bad.failed != null && isAbort(bad.sends.singleOrNull(), 1L)
    }
    check("a truncated contents EOF confirms and sends no abort") {
        val fetch = taskDownloading()
        val done = fetch.onPacket(sizedPacket0(1L, 9, "012".toByteArray(), last = true))
        val send = done.sends.singleOrNull()
        done.failed != null && send != null &&
            send.id == Msg.ConfirmXferPacket && !send.reliable
    }
    check("abandoning a contents download aborts it and the counter keeps moving") {
        val fetch = taskDownloading()
        val abandoned = fetch.abandon()
        val again = fetch.request(agent, session, 8L)
        val reply = fetch.onReplyTaskInventory(
            Incoming.ReplyTaskInventory(UUID.randomUUID(), 2, "contents2.dat"),
        )
        val r = reply.sends.singleOrNull()?.let { WireReader(it.body) }
        isAbort(abandoned.sends.singleOrNull(), 1L) &&
            abandoned.failed == null && abandoned.items == null &&
            again.sends.isNotEmpty() && r?.u64() == 2L
    }
    check("abandoning before any download sends nothing") {
        val idle = TaskInventoryFetch()
        val requested = TaskInventoryFetch()
        requested.request(agent, session, 7L)
        idle.abandon().sends.isEmpty() &&
            requested.abandon().sends.isEmpty() &&
            requested.state == TaskInventoryFetch.State.IDLE
    }
}
