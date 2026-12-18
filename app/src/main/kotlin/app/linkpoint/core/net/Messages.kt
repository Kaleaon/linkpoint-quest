package app.linkpoint.core.net

import app.linkpoint.core.model.AvatarClassifiedDetail
import app.linkpoint.core.model.AvatarClassifiedSummary
import app.linkpoint.core.model.AvatarPickDetail
import app.linkpoint.core.model.AvatarPickSummary
import app.linkpoint.core.model.DirClassifiedResult
import app.linkpoint.core.model.DirEventResult
import app.linkpoint.core.model.DirGroupResult
import app.linkpoint.core.model.DirPeopleResult
import app.linkpoint.core.model.DirPlaceResult
import app.linkpoint.core.model.EstateCovenantInfo
import app.linkpoint.core.model.GroupInfo
import app.linkpoint.core.model.GroupMember
import app.linkpoint.core.model.GroupNoticeSummary
import app.linkpoint.core.model.GroupProfile
import app.linkpoint.core.model.GroupRole
import app.linkpoint.core.model.GroupTitleChoice
import app.linkpoint.core.model.InventoryItem
import app.linkpoint.core.model.ObjectInspectInfo
import app.linkpoint.core.model.ParcelAccessEntry
import app.linkpoint.core.model.PaymentValidator
import app.linkpoint.core.scene.PrimParams
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import java.util.UUID

/** Standard Second Life / OpenSimulator `ImprovedInstantMessage` dialog codes (`EInstantMessage` in `llinstantmessage.h`). */
object ImDialog {
    const val MESSAGE_FROM_AGENT = 0
    const val GROUP_INVITATION = 3
    const val INVENTORY_OFFERED = 4
    const val INVENTORY_ACCEPTED = 5
    const val INVENTORY_DECLINED = 6
    const val GROUP_VOTE = 7
    const val TASK_INVENTORY_OFFERED = 9
    const val TASK_INVENTORY_ACCEPTED = 10
    const val TASK_INVENTORY_DECLINED = 11
    const val SESSION_GROUP_START = 15
    const val SESSION_SEND = 17
    const val SESSION_LEAVE = 18
    const val MESSAGE_FROM_OBJECT = 19
    const val LURE_USER = 22
    const val ACCEPT_LURE = 23
    const val DENY_LURE = 24
    /**
     * A resident asks to be teleported to where we are
     * (M6 step 123 — docs/M6-TELEPORT-REQUEST.md): the
     * official viewer's `IM_TELEPORT_REQUEST = 26`
     * (`indra/llmessage/llinstantmessage.h`; STORM-1917 is
     * the server change to pass packet type code 26) and
     * linkpoint-base's `ImDialog.REQUEST_LURE`. The vendored
     * trunk's pin names only 22/23/24 — see SEAM.md.
     */
    const val REQUEST_LURE = 26
    const val GROUP_NOTICE = 32
    const val GROUP_NOTICE_INVENTORY_ACCEPTED = 33
    const val GROUP_NOTICE_INVENTORY_DECLINED = 34
    const val GROUP_INVITATION_ACCEPT = 35
    const val GROUP_INVITATION_DECLINE = 36
    const val GROUP_NOTICE_REQUESTED = 37
    const val FRIENDSHIP_OFFERED = 38
    const val FRIENDSHIP_ACCEPTED = 39
    const val FRIENDSHIP_DECLINED = 40
    const val TYPING_START = 41
    const val TYPING_STOP = 42
}

/** A message ready to be sent on a circuit. */
class Outgoing(val id: Int, val body: ByteArray, val reliable: Boolean)

/** Messages the viewer receives, decoded. Anything not listed arrives as [Unhandled]. */
sealed class Incoming {
    data class ChatFromSimulator(
        val fromName: String, val sourceId: UUID, val ownerId: UUID, val sourceType: Int,
        val chatType: Int, val audible: Int, val position: FloatArray, val message: String,
    ) : Incoming()

    data class InstantMessage(
        val fromGroup: Boolean, val fromAgentId: UUID, val toAgentId: UUID, val regionId: UUID,
        val position: FloatArray, val offline: Int, val dialog: Int, val sessionId: UUID,
        val timestamp: Long, val fromName: String, val message: String, val binaryBucket: ByteArray,
    ) : Incoming()

    data class RegionHandshake(
        val regionName: String, val simAccess: Int, val regionFlags: Long, val waterHeight: Float, val regionId: UUID?,
        /** The four terrain detail texture ids, lowest layer first, or empty if the block was short. */
        val terrainDetail: List<UUID> = emptyList(),
        /** Terrain start heights and height ranges at the SW, SE, NW, NE corners (message order 00, 01, 10, 11). */
        val terrainStartHeights: FloatArray? = null, val terrainHeightRanges: FloatArray? = null,
    ) : Incoming()
    data class TerrainLayer(val type: Int, val data: ByteArray) : Incoming()
    data class AvatarProperties(
        val avatarId: UUID, val imageId: UUID, val partnerId: UUID, val aboutText: String, val bornOn: String,
        val profileUrl: String, val flags: Long,
        /**
         * First-life picture (the reply's FLImageID) — the
         * base carries it; the trunk used to discard it. M6
         * step 86 carries it now so an about edit can send
         * the whole record back (docs/M6-OWN-PROFILE-EDIT.md):
         * an update that zeroed it would wipe the wearer's
         * first-life picture.
         */
        val flImageId: UUID = UUID(0, 0),
        /**
         * First-life about text (FLAboutText) — likewise newly
         * carried, for the same send-back; the base carries it
         * too.
         */
        val flAboutText: String = "",
    ) : Incoming()
    /** AvatarAppearance (Low 158): baked texture entry, visual shape parameters, and hover offset for an avatar. */
    data class AvatarAppearance(
        val avatarId: UUID,
        val isTrial: Boolean,
        val textureEntry: ByteArray,
        val visualParams: ByteArray,
        val appearanceVersion: Int = 0,
        val cofVersion: Int = 0,
        val hoverHeight: Vec3 = Vec3.ZERO,
    ) : Incoming()
    /** AvatarAnimation (High 20): active animation UUIDs currently playing on an avatar. */
    data class AvatarAnimation(
        val avatarId: UUID,
        val animations: List<UUID>,
    ) : Incoming()
    /** AvatarSitResponse (High 21): simulator reply to AgentRequestSit with target, autopilot, sit transform, and camera offsets. A null [targetId] is the refusal. Ported field-for-field from the trunk (M6 step 351). */
    data class AvatarSitResponse(
        val targetId: UUID,
        val autoPilot: Boolean,
        val sitPosition: Vec3,
        val sitRotation: Quat,
        val cameraEyeOffset: Vec3,
        val cameraAtOffset: Vec3,
        val forceMouselook: Boolean,
    ) : Incoming()
    /**
     * What the dataserver says our own avatar is wearing (AgentWearablesUpdate,
     * Low 382, zerocoded): the full worn set, with a serial that increases
     * every time the wearables change so out-of-order copies can be dropped.
     * The template is explicit that this message is NEVER sent from viewer to
     * sim — the viewer-to-sim twin is AgentIsNowWearing (Low 383).
     * Ported field-for-field from linkpoint-base (`Messages.kt`) — the M6
     * wearables flow (docs/M6-INVENTORY.md, step 16).
     */
    data class AgentWearablesUpdate(
        val agentId: UUID, val serialNum: Long, val wearables: List<WearableEntry>,
    ) : Incoming()
    data class AgentMovementComplete(val position: FloatArray, val lookAt: FloatArray, val regionHandle: Long) : Incoming()
    data class OnlineStatus(val ids: List<UUID>, val online: Boolean) : Incoming()
    /**
     * TerminateFriendship (Low 300) from the other side: [otherId]
     * ended the friendship with us. AgentData names the
     * recipient, the single ExBlock names the ex-friend —
     * OpenSim's SendTerminateFriend shape, ported field-for-field
     * from linkpoint-base (the M6 step-50 unfriend flow,
     * docs/M6-FRIENDS-LIST.md); the android trunk parses no
     * inbound TerminateFriendship, so this file diverges from the
     * trunk pin by that port until a trunk re-vendor brings it in
     * (docs/SEAM.md).
     */
    data class FriendshipTerminated(val otherId: UUID) : Incoming()
    /**
     * A friend-rights change the simulator reports
     * (ChangeUserRights, Low 321, sim→viewer): [granterId]
     * (the packet's AgentData) set the rights each related
     * agent holds over them. [changes] pairs each related
     * agent id with its new rights bit set (a
     * `FriendRights` set — the shell's
     * `FRIEND_RIGHT_SEE_ONLINE` / `FRIEND_RIGHT_SEE_ON_MAP` /
     * `FRIEND_RIGHT_MODIFY_OBJECTS`). The message goes to
     * the granter as the echo of their GrantUserRights and
     * to the target when map/modify rights change; a
     * see-online-only change reaches the target as an
     * online/offline notification instead (the template's
     * own note). How the session applies a change depends
     * on which side of it names us — see
     * `VrFriends.withFriendRightsChanged`. Ported
     * field-for-field from linkpoint-base (`Messages.kt`) —
     * the M6 step-88 friend-rights flow
     * (docs/M6-FRIEND-RIGHTS.md); the android trunk parses
     * no inbound ChangeUserRights, so this file diverges
     * from the trunk pin by that port until a trunk
     * re-vendor brings it in (docs/SEAM.md).
     */
    data class FriendRightsChanged(val granterId: UUID, val changes: List<Pair<UUID, Int>>) : Incoming()
    data class UuidNames(val names: List<Triple<UUID, String, String>>) : Incoming()
    data class UuidGroupNames(val names: List<Pair<UUID, String>>) : Incoming()
    data class AgentGroupData(val agentId: UUID, val groups: List<GroupInfo>) : Incoming()
    data class CoarseLocations(val locations: List<IntArray>, val youIndex: Int, val ids: List<UUID>) : Incoming()
    data class MoneyBalance(
        val balance: Int,
        val success: Boolean,
        val description: String,
        val transactionId: UUID = UUID(0, 0),
        val transactionType: Int = 0,
        val sourceId: UUID = UUID(0, 0),
        val destId: UUID = UUID(0, 0),
        val amount: Int = 0,
        val itemDescription: String = "",
        val isSourceGroup: Boolean = false,
        val isDestGroup: Boolean = false,
    ) : Incoming()
    /** PayPriceReply (Low 162): configured default L$ pay price and quick-pay button slots for an object. */
    data class PayPriceReply(
        val objectId: UUID,
        val defaultPayPrice: Int,
        val buttons: List<Int>,
    ) : Incoming()
    /** ObjectPropertiesFamily (Medium 10): object name, description, owner, group, permissions, and sale metadata. */
    data class ObjectPropertiesFamily(
        val requestFlags: Long,
        val objectId: UUID,
        val ownerId: UUID,
        val groupId: UUID,
        val name: String,
        val description: String,
        val baseMask: Long = 0L,
        val ownerMask: Long = 0L,
        val groupMask: Long = 0L,
        val everyoneMask: Long = 0L,
        val nextOwnerMask: Long = 0L,
        val saleType: Int = 0,
        val salePrice: Int = 0,
        val lastOwnerId: UUID = UUID(0, 0),
    ) : Incoming()
    data class TeleportStart(val flags: Long) : Incoming()
    data class TeleportProgress(val flags: Long, val message: String) : Incoming()
    data class TeleportFailed(val reason: String) : Incoming()
    data class TeleportLocal(val position: FloatArray, val lookAt: FloatArray, val flags: Long) : Incoming()
    data class CrossedRegion(val ip: String, val port: Int, val regionHandle: Long, val seedCap: String, val position: FloatArray, val lookAt: FloatArray) : Incoming() {
        /**
         * M6 step 492 — the generated data-class
         * toString printed the seed capability
         * (a bearer <redacted>) verbatim, so any
         * log, status word or bug report
         * interpolating the crossing leaked it
         * (docs/M6-CROSSING-SECRET-TOSTRING.md).
         * The seed stands redacted; the rest
         * stays for diagnosis.
         */
        override fun toString(): String =
            "CrossedRegion(ip=$ip, port=$port, " +
                "regionHandle=$regionHandle, seedCap=<redacted>, " +
                "position=${position.contentToString()}, " +
                "lookAt=${lookAt.contentToString()})"
    }
    /** A one-shot sound played at a place (llTriggerSound, collision sounds, UI sounds from the simulator). */
    data class SoundTrigger(val soundId: UUID, val ownerId: UUID, val objectId: UUID, val parentId: UUID, val regionHandle: Long, val position: FloatArray, val gain: Float) : Incoming()
    /** A sound attached to an object (llPlaySound / llLoopSound); [flags] are the [app.linkpoint.core.scene.SoundFlags] bits. */
    data class AttachedSound(val soundId: UUID, val objectId: UUID, val ownerId: UUID, val gain: Float, val flags: Int) : Incoming()
    data class AttachedSoundGainChange(val objectId: UUID, val gain: Float) : Incoming()
    /** (objectId, ownerId, soundId) triples the simulator suggests fetching before they are needed. */
    data class PreloadSound(val entries: List<Triple<UUID, UUID, UUID>>) : Incoming()
    data class ParcelMediaUpdate(
        val url: String, val mediaId: UUID, val autoScale: Boolean,
        val type: String, val description: String, val width: Int, val height: Int, val loop: Boolean,
    ) : Incoming()
    data class ParcelMediaCommand(val flags: Long, val command: Long, val time: Float) : Incoming()
    /**
     * A ScriptDialog (Low 190): an object's llDialog / llTextBox prompt. The owner's name
     * travels as separate first/last fields; [buttons] are the labels in wire order, and a
     * label equal to the text-box marker turns the dialog into a text box (see the model).
     * [ownerId] comes from the OwnerData block newer simulators append; null when absent.
     */
    data class ScriptDialog(
        val objectId: UUID, val ownerFirstName: String, val ownerLastName: String,
        val objectName: String, val message: String, val channel: Int, val imageId: UUID,
        val buttons: List<String>, val ownerId: UUID? = null,
    ) : Incoming()
    /** ScriptQuestion (Low 188): a script asking for runtime permissions (llRequestPermissions). */
    data class ScriptQuestion(
        val taskId: UUID,
        val itemId: UUID,
        val objectName: String,
        val objectOwner: String,
        val questions: Int,
    ) : Incoming()
    /**
     * SimulatorViewerTimeMessage (Low 150): the simulator's space-time counter plus the sun's
     * direction, phase and angular velocity. The official viewer (design §6) keeps only
     * UsecSinceStart — SunPhase (radians, 0 = 06:00 sunrise) and SunDirection are decoded and
     * explicitly ignored; the EEP day cycle comes from wall-clock + day offset instead.
     */
    data class SimulatorViewerTime(
        val usecSinceStart: Long, val secPerDay: Long, val secPerYear: Long,
        val sunDirection: FloatArray, val sunPhase: Float, val sunAngVelocity: FloatArray,
    ) : Incoming()
    data class MapBlocks(val blocks: List<MapBlockInfo>) : Incoming()
    data class KickUser(val reason: String) : Incoming()
    data object LogoutReply : Incoming()
    /**
     * A GenericStreamingMessage (High 31): an experimental streaming method plus its
     * payload. The only method the viewer handles is 0x4175 (GLTF material override,
     * LLSD Notation); anything else gets a once-only warning at the dispatch site.
     */
    data class GenericStreaming(val method: Int, val data: ByteArray) : Incoming()
    data class DirPlacesReply(val queryId: UUID, val results: List<DirPlaceResult>, val status: Int) : Incoming()
    /**
     * A ParcelInfoReply (Low 55): the dataserver's answer to a
     * [parcelInfoRequest] for one parcel — its id, owner, name
     * and description, areas, flags, global position in meters,
     * region name, snapshot, dwell, sale price and auction id —
     * field-for-field the template (message_template.msg, M6 step
     * 120, docs/M6-PLACE-TELEPORT.md). The place teleport reads
     * only the globals; the rest rides so the record is the
     * grid's whole answer, never a partial one.
     */
    data class ParcelInfoReply(
        val parcelId: UUID,
        val ownerId: UUID,
        val name: String,
        val desc: String,
        val actualArea: Int,
        val billableArea: Int,
        val flags: Int,
        val globalX: Float,
        val globalY: Float,
        val globalZ: Float,
        val simName: String,
        val snapshotId: UUID,
        val dwell: Float,
        val salePrice: Int,
        val auctionId: Int,
    ) : Incoming()
    /**
     * An EventInfoReply (Low 180): the dataserver's answer to an
     * [eventInfoRequest] for one event — its id, creator, name,
     * category, description, date, UTC start, duration, cover,
     * amount, region name, global position in meters (LLVector3d
     * — doubles, unlike the parcel reply's F32 globals) and flags
     * — field-for-field the template (message_template.msg, M6 step
     * 121, docs/M6-EVENT-TELEPORT.md). The event teleport reads
     * only the globals; the rest rides so the record is the grid's
     * whole answer, never a partial one. The reply is Unencoded
     * in the template (not Zerocoded like the parcel reply), so
     * the simulator never sets the packet's zero-code flag for
     * it — the decode is flag-driven either way, so the arm
     * reads the body exactly as it arrives.
     */
    data class EventInfoReply(
        val eventId: Long,
        val creator: String,
        val name: String,
        val category: String,
        val desc: String,
        val date: String,
        val dateUtc: Long,
        val duration: Long,
        val cover: Long,
        val amount: Long,
        val simName: String,
        val globalX: Double,
        val globalY: Double,
        val globalZ: Double,
        val eventFlags: Long,
    ) : Incoming()
    data class DirPeopleReply(val queryId: UUID, val results: List<DirPeopleResult>) : Incoming()
    /**
     * One packet of an events directory search (DirEventsReply, Low
     * 37, zerocoded): the [queryId] the search was started with, its
     * hits in the dataserver's order, and the reply's [status] — the
     * first StatusData block's value (linkpoint-base's
     * `DirSearchStatus` bit set), 0 when the reply carries no
     * StatusData block. Ported field-for-field from
     * linkpoint-base (M6 step 126, docs/M6-EVENT-STATUS.md) —
     * the android trunk's decode drops the block, so this file
     * diverges from the trunk pin by that read until a trunk
     * re-vendor brings it in (docs/SEAM.md).
     */
    data class DirEventsReply(val queryId: UUID, val results: List<DirEventResult>, val status: Int) : Incoming()
    data class DirGroupsReply(val queryId: UUID, val results: List<DirGroupResult>) : Incoming()
    data class DirClassifiedReply(val queryId: UUID, val results: List<DirClassifiedResult>) : Incoming()
    data class ParcelAccessListReply(val localId: Int, val flags: Long, val entries: List<ParcelAccessEntry>) : Incoming()
    /** MuteListUpdate (Low 318): simulator announces a mute list file ready for Xfer download from LL_PATH_CACHE. */
    data class MuteListUpdate(val agentId: UUID, val filename: String) : Incoming()
    /** UseCachedMuteList (Low 319): simulator confirms the viewer's cached MuteCRC is current. */
    data class UseCachedMuteList(val agentId: UUID) : Incoming()
    /** GenericMessage (Low 261): method-dispatched simulator message (e.g. `"emptymutelist"`). */
    data class GenericMessage(
        val agentId: UUID,
        val sessionId: UUID,
        val transactionId: UUID,
        val method: String,
        val invoice: UUID,
        val params: List<String>,
    ) : Incoming()
    /** SendXferPacket (High 18): one Xfer chunk; bit 0x80000000 on [packet] marks EOF, and packet 0 prefixes a 4-byte S32 total size. */
    data class SendXferPacket(val xferId: Long, val packet: Long, val data: ByteArray) : Incoming() {
        val packetNum: Int get() = (packet and 0x0FFFFFFFL).toInt()
        val isLastPacket: Boolean get() = (packet and 0x80000000L) != 0L
    }
    /** AbortXfer (Low 157): simulator aborted an Xfer transfer. */
    data class AbortXfer(val xferId: Long, val result: Int) : Incoming()
    data class ObjectProperties(val items: List<ObjectInspectInfo>) : Incoming()
    data class GroupProfileReply(val profile: GroupProfile) : Incoming()
    data class GroupMembersData(val groupId: UUID, val requestId: UUID, val memberCount: Int, val members: List<GroupMember>) : Incoming()
    /** A group's role list (GroupRoleDataReply, Low 372). */
    data class GroupRolesData(val groupId: UUID, val requestId: UUID, val roleCount: Int, val roles: List<GroupRole>) : Incoming()
    /** Our titles in one group (GroupTitlesReply, Low 376); the selected one is the title we show. */
    data class GroupTitlesData(val groupId: UUID, val requestId: UUID, val titles: List<GroupTitleChoice>) : Incoming()
    data class GroupNoticesListReply(val groupId: UUID, val notices: List<GroupNoticeSummary>) : Incoming()
    data class LeaveGroupReply(val groupId: UUID, val success: Boolean) : Incoming()
    /** The dataserver's answer to a join (JoinGroupReply, Low 344). */
    data class GroupJoined(val groupId: UUID, val success: Boolean) : Incoming()
    /** The dataserver's answer to an ejection (EjectGroupMemberReply, Low 346). */
    data class GroupMemberEjected(val groupId: UUID, val success: Boolean) : Incoming()
    /** Confirmation that a group invitation was recorded (InviteGroupResponse, Low 350). */
    data class GroupInviteResponse(
        val agentId: UUID, val inviteeId: UUID, val groupId: UUID, val roleId: UUID,
        val membershipFee: Int, val groupLimit: Int,
    ) : Incoming()
    data class ReplyTaskInventory(val taskId: UUID, val serial: Int, val filename: String) : Incoming()
    data class ScriptRunningReply(val objectId: UUID, val itemId: UUID, val running: Boolean, val mono: Boolean) : Incoming()
    data class AvatarNotesReply(val targetId: UUID, val notes: String) : Incoming()
    data class AvatarPicksReply(val targetId: UUID, val picks: List<AvatarPickSummary>) : Incoming()
    data class PickInfoReply(val detail: AvatarPickDetail) : Incoming()
    data class AvatarClassifiedReply(val targetId: UUID, val classifieds: List<AvatarClassifiedSummary>) : Incoming()
    data class ClassifiedInfoReply(val detail: AvatarClassifiedDetail) : Incoming()
    data class EstateCovenantReply(val info: EstateCovenantInfo) : Incoming()
    data class Unhandled(val id: Int) : Incoming()
}

data class MapBlockInfo(val x: Int, val y: Int, val name: String, val access: Int, val regionFlags: Long, val waterHeight: Int, val agents: Int, val mapImageId: UUID)

/** One WearableData entry of the wearable messages: the worn item, its asset, and its wearable type (a [app.linkpoint.core.model.WearableType] code). Ported field-for-field from linkpoint-base (`Messages.kt`, `WearableEntry`) — the M6 wearables flow (docs/M6-INVENTORY.md, step 16). */
data class WearableEntry(val itemId: UUID, val assetId: UUID, val wearableType: Int)

/** One RoleChange entry of GroupRoleChanges: add a member to a role, or remove them from it. Ported field-for-field from linkpoint-base (`Messages.kt`, `GroupRoleChange`) — the M6 role assignment (docs/M6-GROUP-ROLE-ASSIGN.md, step 72). */
data class GroupRoleChange(val roleId: UUID, val memberId: UUID, val add: Boolean) {
    /** The wire Change code (LibreMetaverse's GroupRoleChangeType): 0 = add to role, 1 = remove from role. */
    val changeCode: Long get() = if (add) 0L else 1L
}

/**
 * One RoleData entry of GroupRoleUpdate: a role's whole
 * record — its id, name, description, title and powers —
 * plus the change type that says what the grid should do
 * with it. The codes are the SL viewer source's
 * `LLRoleChangeType` (`roles_constants.h`, proven against
 * Lumiya's `SetRoleProperties` / `DeleteRole` and the
 * viewer's `sendRoleChanges` — M6 step 73,
 * docs/M6-GROUP-ROLE-EDIT.md): 0 none (never sent), 1
 * update data (name / title / description), 2 update
 * powers, 3 update all (data + powers — what a rename
 * sends, carrying the role's current title, description
 * and powers beside the new name), 4 create (a new role,
 * with a fresh id the sender picks), 5 delete (empty
 * strings, zero powers — what a delete sends).
 */
data class GroupRoleUpdate(
    val roleId: UUID,
    val name: String,
    val description: String,
    val title: String,
    val powers: Long,
    val updateType: Int,
) {
    companion object {
        /** No change — the viewer's default; never sent. */
        const val UPDATE_NONE: Int = 0
        /** Update the name / title / description only. */
        const val UPDATE_DATA: Int = 1
        /** Update the powers only. */
        const val UPDATE_POWERS: Int = 2
        /** Update data + powers — the rename's code. */
        const val UPDATE_ALL: Int = 3
        /** Create a role with this id. */
        const val CREATE: Int = 4
        /** Delete the role — empty strings, zero powers. */
        const val DELETE: Int = 5
    }
}

object Messages {
    private val NULL_UUID = UUID(0, 0)
    /** `ELLPath::LL_PATH_CACHE` (`lldir.h`), used by `RequestXfer` when fetching mute list files. */
    const val XFER_FILE_PATH_CACHE = 4
    /** EOF flag bit in `SendXferPacket.XferID.Packet` (`LLXferManager::encodePacketNum`). */
    const val XFER_EOF_FLAG = 0x80000000L

    private fun agentData(agentId: UUID, sessionId: UUID) = WireWriter().uuid(agentId).uuid(sessionId)

    fun useCircuitCode(code: Int, sessionId: UUID, agentId: UUID) =
        Outgoing(Msg.UseCircuitCode, WireWriter().u32(code.toLong() and 0xFFFFFFFFL).uuid(sessionId).uuid(agentId).toByteArray(), true)

    fun completeAgentMovement(agentId: UUID, sessionId: UUID, code: Int) =
        Outgoing(Msg.CompleteAgentMovement, agentData(agentId, sessionId).u32(code.toLong() and 0xFFFFFFFFL).toByteArray(), true)

    fun regionHandshakeReply(agentId: UUID, sessionId: UUID) =
        Outgoing(Msg.RegionHandshakeReply, agentData(agentId, sessionId).u32(0).toByteArray(), true)

    /** Bandwidth in bits/s for resend, land, wind, cloud, task, texture and asset. */
    fun agentThrottle(agentId: UUID, sessionId: UUID, code: Int, bps: List<Float> = DEFAULT_THROTTLE): Outgoing {
        val t = WireWriter().apply { bps.forEach { f32(it) } }.toByteArray()
        return Outgoing(Msg.AgentThrottle, agentData(agentId, sessionId).u32(code.toLong() and 0xFFFFFFFFL).u32(0).bin1(t).toByteArray(), true)
    }

    /** Wrap an angle to [-pi, pi] so the quaternion's implied w (cos of half the angle) is never negative. */
    fun wrapAngle(a: Float): Float {
        val twoPi = (2.0 * Math.PI).toFloat()
        var x = a % twoPi
        if (x > Math.PI) x -= twoPi else if (x < -Math.PI) x += twoPi
        return x
    }

    val DEFAULT_THROTTLE = listOf(150_000f, 170_000f, 34_000f, 34_000f, 446_000f, 446_000f, 220_000f)

    /** An idle AgentUpdate: standing still, camera at the origin looking along +X. Keeps the agent alive in the region. */
    fun agentUpdate(agentId: UUID, sessionId: UUID, cameraX: Float = 0f, cameraY: Float = 0f, cameraZ: Float = 0f, farMeters: Float = 128f, controlFlags: Long = 0, bodyYaw: Float = 0f): Outgoing {
        val w = agentData(agentId, sessionId)
            .quat(0f, 0f, kotlin.math.sin(wrapAngle(bodyYaw) / 2f)) // body rotation about Z; w is implied and positive in [-pi, pi]
            .quat(0f, 0f, 0f)                    // head rotation
            .u8(0)                                // state
            .vec3(cameraX, cameraY, cameraZ)      // camera centre: the simulator sends objects near here
            .vec3(1f, 0f, 0f).vec3(0f, 1f, 0f).vec3(0f, 0f, 1f)
            .f32(farMeters).u32(controlFlags).u8(0)
        return Outgoing(Msg.AgentUpdate, w.toByteArray(), false)
    }

    /** chatType: 0 whisper, 1 normal, 2 shout. */
    fun chatFromViewer(agentId: UUID, sessionId: UUID, text: String, chatType: Int, channel: Int) =
        Outgoing(Msg.ChatFromViewer, agentData(agentId, sessionId).str2(text).u8(chatType).s32(channel).toByteArray(), true)

    /**
     * Answer a script dialog (message_template.msg: ScriptDialogReply, Low 191, Zerocoded).
     * The simulator delivers [buttonLabel] to the script as a listen event on [channel] from
     * the answering resident, with [buttonIndex] identifying the button; for a text box the
     * label is the typed text and the index is the marker button's. The label travels in a
     * Variable 1 field, so with its NUL terminator it must fit 255 bytes (see WireWriter.str1).
     */
    fun scriptDialogReply(agentId: UUID, sessionId: UUID, objectId: UUID, channel: Int, buttonIndex: Int, buttonLabel: String) =
        Outgoing(
            Msg.ScriptDialogReply,
            agentData(agentId, sessionId).uuid(objectId).s32(channel).s32(buttonIndex).str1(buttonLabel).toByteArray(),
            true,
        )

    /**
     * Touch an object face (message_template.msg: ObjectGrab, Low 117). This is
     * how HUD buttons are pressed: the simulator fires the object's touch event
     * with the [SurfaceInfo] the picker computed — [position] in the coordinate
     * frame the object's scripts expect (for HUDs, [HudLayout.touchPosition]),
     * [uv] the raw surface coordinates and [st] the texture coordinates after
     * the face's TE transform. A tap is a grab followed by [objectDeGrab], the
     * pair Lumiya's TouchObjectFace sends. [grabOffset] is the region-space
     * offset from the object's position to the grab point — zero for a touch,
     * the real offset for a drag (the base's `Messages.objectGrab` rule, and
     * what [objectGrabUpdate] echoes as its initial offset).
     */
    fun objectGrab(agentId: UUID, sessionId: UUID, localId: Long, faceIndex: Int, position: Vec3, uv: Vec3, st: Vec3, grabOffset: Vec3 = Vec3(0f, 0f, 0f)) =
        Outgoing(
            Msg.ObjectGrab,
            agentData(agentId, sessionId)
                .u32(localId).vec3(grabOffset.x, grabOffset.y, grabOffset.z) // ObjectLocalID, GrabOffset
                .u8(1) // one SurfaceInfo block
                .s32(faceIndex).vec3(position.x, position.y, position.z)
                .vec3(uv.x, uv.y, uv.z).vec3(st.x, st.y, st.z)
                .vec3(0f, 0f, 0f).vec3(0f, 0f, 0f) // Normal, Binormal (unused by touch handlers)
                .toByteArray(),
            true,
        )

    /**
     * Move a grabbed object (message_template.msg: ObjectGrabUpdate, Low 118,
     * zerocoded): AgentData + ObjectData{ObjectID LLUUID, GrabOffsetInitial
     * LLVector3, GrabPosition LLVector3, TimeSinceLast U32} + SurfaceInfo
     * Variable. Unlike the grab itself this takes the object's full id, per
     * the template. [grabOffsetInitial] is the region-space offset from the
     * object's position to the grab point at grab time; [grabPosition] is
     * the current grab position in region space; [timeSinceLastMs] is the
     * milliseconds since the last update (the sim caps it at 100). The
     * surface is the grab's surface, unchanged — the moving point is
     * [grabPosition]. Ported field-for-field from linkpoint-base's
     * `Messages.objectGrabUpdate` (the android trunk carries no builder
     * for Low 118); the surface here is inlined the way this file's
     * [objectGrab] inlines it, not the base's `GrabSurfaceInfo`.
     */
    fun objectGrabUpdate(agentId: UUID, sessionId: UUID, objectId: UUID, grabOffsetInitial: Vec3, grabPosition: Vec3, timeSinceLastMs: Long, faceIndex: Int, position: Vec3, uv: Vec3, st: Vec3) =
        Outgoing(
            Msg.ObjectGrabUpdate,
            agentData(agentId, sessionId).uuid(objectId)
                .vec3(grabOffsetInitial.x, grabOffsetInitial.y, grabOffsetInitial.z)
                .vec3(grabPosition.x, grabPosition.y, grabPosition.z)
                .u32(timeSinceLastMs)
                .u8(1) // one SurfaceInfo block, the grab's surface
                .s32(faceIndex).vec3(position.x, position.y, position.z)
                .vec3(uv.x, uv.y, uv.z).vec3(st.x, st.y, st.z)
                .vec3(0f, 0f, 0f).vec3(0f, 0f, 0f) // Normal, Binormal (unused by touch handlers)
                .toByteArray(),
            true,
        )

    /** Release a touched object face (message_template.msg: ObjectDeGrab, Low 119). Same SurfaceInfo as the grab. */
    fun objectDeGrab(agentId: UUID, sessionId: UUID, localId: Long, faceIndex: Int, position: Vec3, uv: Vec3, st: Vec3) =
        Outgoing(
            Msg.ObjectDeGrab,
            agentData(agentId, sessionId)
                .u32(localId)
                .u8(1)
                .s32(faceIndex).vec3(position.x, position.y, position.z)
                .vec3(uv.x, uv.y, uv.z).vec3(st.x, st.y, st.z)
                .vec3(0f, 0f, 0f).vec3(0f, 0f, 0f)
                .toByteArray(),
            true,
        )

    fun instantMessage(
        agentId: UUID,
        sessionId: UUID,
        fromName: String,
        toId: UUID,
        text: String,
        dialog: Int = 0,
        sessionIdForIm: UUID = imSessionId(agentId, toId),
        binaryBucket: ByteArray = ByteArray(0),
        fromGroup: Boolean = false,
    ) = Outgoing(
        Msg.ImprovedInstantMessage,
        agentData(agentId, sessionId)
            .bool(fromGroup).uuid(toId).u32(0).uuid(NULL_UUID).vec3(0f, 0f, 0f)
            .u8(0).u8(dialog).uuid(sessionIdForIm).u32(0).str1(fromName).str2(text).bin2(binaryBucket)
            .u32(0) // EstateBlock
            .toByteArray(),
        true,
    )

    /** Encode a 16-byte big-endian UUID for `ImprovedInstantMessage` binary buckets (e.g. target inventory folder). */
    fun uuidBytes(id: UUID): ByteArray = WireWriter().uuid(id).toByteArray()

    data class ParsedInventoryOfferBucket(val assetType: Int, val objectId: UUID?)
    data class ParsedGroupInvitationBucket(val membershipFee: Int, val roleId: UUID?, val useOfflineCap: Boolean)
    data class ParsedGroupNotice(
        val groupId: UUID,
        val subject: String,
        val body: String,
        val hasAttachment: Boolean,
        val attachmentAssetType: Int?,
        val attachmentName: String?,
    )

    /** Parse `IM_INVENTORY_OFFERED` / `IM_TASK_INVENTORY_OFFERED` binary bucket (`[S8 assetType][UUID itemId?]`). */
    fun parseInventoryOfferBucket(bucket: ByteArray): ParsedInventoryOfferBucket {
        if (bucket.isEmpty()) return ParsedInventoryOfferBucket(-1, null)
        val assetType = bucket[0].toInt()
        val objectId = if (bucket.size >= 17) {
            WireReader(bucket.copyOfRange(1, 17)).uuid().takeIf { it != NULL_UUID }
        } else null
        return ParsedInventoryOfferBucket(assetType, objectId)
    }

    fun encodeInventoryOfferBucket(assetType: Int, objectId: UUID = NULL_UUID): ByteArray =
        WireWriter().u8(assetType and 0xFF).uuid(objectId).toByteArray()

    /** Parse `IM_GROUP_INVITATION` binary bucket (`[S32 feeBE][UUID roleId?][U8 useOfflineCap?]`). */
    fun parseGroupInvitationBucket(bucket: ByteArray): ParsedGroupInvitationBucket {
        if (bucket.size < 4) return ParsedGroupInvitationBucket(0, null, false)
        val r = WireReader(bucket)
        val fee = r.s32().coerceAtLeast(0)
        return when {
            bucket.size == 5 -> ParsedGroupInvitationBucket(fee, null, r.u8() != 0)
            bucket.size >= 20 -> {
                val roleId = r.uuid().takeIf { it != NULL_UUID }
                val offlineCap = if (r.remaining >= 1) r.u8() != 0 else false
                ParsedGroupInvitationBucket(fee, roleId, offlineCap)
            }
            else -> ParsedGroupInvitationBucket(fee, null, false)
        }
    }

    fun encodeGroupInvitationBucket(membershipFee: Int, roleId: UUID? = null, useOfflineCap: Boolean = false): ByteArray {
        val w = WireWriter().s32(membershipFee.coerceAtLeast(0))
        if (roleId != null) {
            w.uuid(roleId)
            w.u8(if (useOfflineCap) 1 else 0)
        } else if (useOfflineCap) {
            w.u8(1)
        }
        return w.toByteArray()
    }

    /** Parse `IM_GROUP_NOTICE` (`Subject|Body` + `[U8 hasInv][U8 assetType][UUID groupId][itemName\0]`). */
    fun parseGroupNoticePayload(fromAgentId: UUID, rawMessage: String, bucket: ByteArray): ParsedGroupNotice {
        val pipeIdx = rawMessage.indexOf('|')
        val subject: String
        val body: String
        if (pipeIdx >= 0) {
            subject = rawMessage.substring(0, pipeIdx).trim()
            body = rawMessage.substring(pipeIdx + 1).trim()
        } else {
            val trimmed = rawMessage.trim()
            val nl = trimmed.indexOf('\n')
            if (nl in 1..80) {
                subject = trimmed.substring(0, nl).trim()
                body = trimmed.substring(nl + 1).trim()
            } else {
                subject = trimmed.take(80)
                body = trimmed
            }
        }
        if (bucket.size >= 18) {
            val hasInv = bucket[0].toInt() != 0
            val assetType = bucket[1].toInt()
            val bucketGroup = WireReader(bucket.copyOfRange(2, 18)).uuid()
            val groupId = if (bucketGroup != NULL_UUID) bucketGroup else fromAgentId
            val itemName = if (hasInv && bucket.size > 18) {
                val end = (18 until bucket.size).firstOrNull { bucket[it] == 0.toByte() } ?: bucket.size
                bucket.copyOfRange(18, end).toString(Charsets.UTF_8).trim().ifEmpty { null }
            } else null
            return ParsedGroupNotice(
                groupId = groupId,
                subject = subject,
                body = body,
                hasAttachment = hasInv,
                attachmentAssetType = if (hasInv) assetType else null,
                attachmentName = itemName,
            )
        }
        return ParsedGroupNotice(fromAgentId, subject, body, false, null, null)
    }

    fun encodeGroupNoticeBucket(groupId: UUID, hasAttachment: Boolean = false, assetType: Int = 0, itemName: String = ""): ByteArray {
        val w = WireWriter().u8(if (hasAttachment) 1 else 0).u8(assetType and 0xFF).uuid(groupId)
        if (hasAttachment && itemName.isNotEmpty()) {
            val bytes = itemName.toByteArray(Charsets.UTF_8)
            bytes.forEach { w.u8(it.toInt() and 0xFF) }
            w.u8(0)
        }
        return w.toByteArray()
    }

    private val INVITE_COLON_GROUP = Regex("""invited you to join (?:(?:a|the)\s+)?group:\s*\r?\n\s*([^\r\n]+)""", RegexOption.IGNORE_CASE)
    private val INVITE_QUOTED_GROUP = Regex("""invited you to join (?:(?:a|the)\s+group\s+)?["'“]([^"'”\r\n]+)["'”]""", RegexOption.IGNORE_CASE)

    /** Extract an explicit group name when formatted by standard SL/OpenSim group invite templates, or null if absent. */
    fun extractGroupNameFromInvitationText(text: String): String? {
        INVITE_COLON_GROUP.find(text)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        INVITE_QUOTED_GROUP.find(text)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        return null
    }

    /** The id of a one-to-one IM session: the two agent ids combined with XOR. */
    fun imSessionId(a: UUID, b: UUID) = UUID(a.mostSignificantBits xor b.mostSignificantBits, a.leastSignificantBits xor b.leastSignificantBits)

    /** Ask for objects the simulator announced by id only (cache miss type 0 = full update). */
    fun requestMultipleObjects(agentId: UUID, sessionId: UUID, localIds: List<Long>): Outgoing {
        require(localIds.size in 1..255)
        val w = agentData(agentId, sessionId).u8(localIds.size)
        localIds.forEach { w.u8(0).u32(it) }
        return Outgoing(Msg.RequestMultipleObjects, w.toByteArray(), true)
    }

    /**
     * Create a new prim in the world (message_template.msg: ObjectAdd, Medium 1, Zerocoded).
     * The defaults describe the build floater's default box: a wood prim, straight path /
     * square profile, full path and profile (begin 0, end 100 in 0.01 quanta), scale 1.0
     * (100), one revolution (67 in 0.015 quanta). [bypassRaycast] places the prim at
     * [rayEnd] without a raycast; with it false the simulator raycasts from [rayStart]
     * to [rayEnd] and creates the prim where the ray lands. The simulator assigns the
     * local id and announces the new object with a full ObjectUpdate.
     */
    fun objectAdd(
        agentId: UUID,
        sessionId: UUID,
        groupId: UUID = UUID(0, 0),
        pcode: Int = 9,
        material: Int = 3,
        addFlags: Long = 0,
        pathCurve: Int = 16,
        profileCurve: Int = 0,
        pathBegin: Int = 0,
        pathEnd: Int = 100,
        pathScaleX: Int = 100,
        pathScaleY: Int = 100,
        pathShearX: Int = 0,
        pathShearY: Int = 0,
        pathTwist: Int = 0,
        pathTwistBegin: Int = 0,
        pathRadiusOffset: Int = 0,
        pathTaperX: Int = 0,
        pathTaperY: Int = 0,
        pathRevolutions: Int = 67,
        pathSkew: Int = 0,
        profileBegin: Int = 0,
        profileEnd: Int = 100,
        profileHollow: Int = 0,
        bypassRaycast: Boolean = true,
        rayStartX: Float = 0f, rayStartY: Float = 0f, rayStartZ: Float = 0f,
        rayEndX: Float = 0f, rayEndY: Float = 0f, rayEndZ: Float = 0f,
        rayTargetId: UUID = UUID(0, 0),
        rayEndIsIntersection: Boolean = false,
        scaleX: Float = 0.5f, scaleY: Float = 0.5f, scaleZ: Float = 0.5f,
        rotX: Float = 0f, rotY: Float = 0f, rotZ: Float = 0f,
        state: Int = 0,
    ): Outgoing {
        val w = agentData(agentId, sessionId).uuid(groupId)
            .u8(pcode).u8(material).u32(addFlags)
            .u8(pathCurve).u8(profileCurve)
            .u16(pathBegin).u16(pathEnd)
            .u8(pathScaleX).u8(pathScaleY)
            .u8(pathShearX).u8(pathShearY)
            .u8(pathTwist).u8(pathTwistBegin).u8(pathRadiusOffset)
            .u8(pathTaperX).u8(pathTaperY)
            .u8(pathRevolutions).u8(pathSkew)
            .u16(profileBegin).u16(profileEnd).u16(profileHollow)
            .u8(if (bypassRaycast) 1 else 0)
            .vec3(rayStartX, rayStartY, rayStartZ).vec3(rayEndX, rayEndY, rayEndZ)
            .uuid(rayTargetId).u8(if (rayEndIsIntersection) 1 else 0)
            .vec3(scaleX, scaleY, scaleZ).quat(rotX, rotY, rotZ)
            .u8(state)
        return Outgoing(Msg.ObjectAdd, w.toByteArray(), true)
    }

    /**
     * Set (or clear) one ExtraParams entry on an object (message_template.msg:
     * ObjectExtraParams, Low 99, Zerocoded) — the viewer-to-simulator half of the
     * ExtraParams block the simulator echoes in ObjectUpdate. [paramType] is the
     * LLNetworkData extra-parameter type (0x80 PARAMS_RENDER_MATERIAL carries an
     * LLRenderMaterialParams payload: U32 face count + one UUID per face);
     * [paramData] is the raw ParamData bytes (Variable 1, at most 255 bytes).
     * [paramInUse] false clears the parameter.
     */
    fun objectExtraParams(agentId: UUID, sessionId: UUID, localId: Long, paramType: Int, paramInUse: Boolean, paramData: ByteArray): Outgoing {
        val w = agentData(agentId, sessionId)
            .u8(1).u32(localId).u16(paramType).bool(paramInUse).u32(paramData.size.toLong()).bin1(paramData)
        return Outgoing(Msg.ObjectExtraParams, w.toByteArray(), true)
    }

    /** Delete objects by local id (message_template.msg: ObjectDelete, Low 89, Zerocoded). */
    fun objectDelete(agentId: UUID, sessionId: UUID, localIds: List<Long>, force: Boolean = false): Outgoing {
        require(localIds.size in 1..255)
        val w = agentData(agentId, sessionId).bool(force).u8(localIds.size)
        localIds.forEach { w.u32(it) }
        return Outgoing(Msg.ObjectDelete, w.toByteArray(), true)
    }

    /** Select objects by local id so the simulator sends full [Msg.ObjectProperties] (Low 110, Zerocoded). */
    fun objectSelect(agentId: UUID, sessionId: UUID, localIds: List<Long>): Outgoing {
        require(localIds.size in 1..255)
        val w = agentData(agentId, sessionId).u8(localIds.size)
        localIds.forEach { w.u32(it) }
        return Outgoing(Msg.ObjectSelect, w.toByteArray(), true)
    }

    /** Deselect objects after querying their properties (Low 111, Zerocoded). */
    fun objectDeselect(agentId: UUID, sessionId: UUID, localIds: List<Long>): Outgoing {
        require(localIds.size in 1..255)
        val w = agentData(agentId, sessionId).u8(localIds.size)
        localIds.forEach { w.u32(it) }
        return Outgoing(Msg.ObjectDeselect, w.toByteArray(), true)
    }

    /** Lightweight object hover/inspect properties request (`RequestObjectPropertiesFamily`, Medium 5). */
    fun requestObjectPropertiesFamily(
        agentId: UUID,
        sessionId: UUID,
        objectId: UUID,
        requestFlags: Long = 0L,
    ): Outgoing = Outgoing(
        Msg.RequestObjectPropertiesFamily,
        agentData(agentId, sessionId).u32(requestFlags).uuid(objectId).toByteArray(),
        true,
    )

    /** Request to sit on an in-world object (AgentRequestSit, High 6). */
    fun agentRequestSit(
        agentId: UUID,
        sessionId: UUID,
        targetId: UUID,
        offsetX: Float = 0f,
        offsetY: Float = 0f,
        offsetZ: Float = 0f,
    ): Outgoing = Outgoing(
        Msg.AgentRequestSit,
        agentData(agentId, sessionId).uuid(targetId).vec3(offsetX, offsetY, offsetZ).toByteArray(),
        true,
    )

    /** Confirm sit after sit-target response (AgentSit, High 7). */
    fun agentSit(agentId: UUID, sessionId: UUID): Outgoing =
        Outgoing(Msg.AgentSit, agentData(agentId, sessionId).toByteArray(), true)

    /** Toggle server-side Always Run flag (SetAlwaysRun, Low 88). */
    fun setAlwaysRun(agentId: UUID, sessionId: UUID, alwaysRun: Boolean): Outgoing =
        Outgoing(Msg.SetAlwaysRun, agentData(agentId, sessionId).bool(alwaysRun).toByteArray(), true)

    /** Query an object's scripted L$ pay buttons and default price (RequestPayPrice, Low 161). */
    fun requestPayPrice(objectId: UUID): Outgoing =
        Outgoing(Msg.RequestPayPrice, WireWriter().uuid(objectId).toByteArray(), true)

    /** Pay L$ to an object, resident or group (MoneyTransferRequest, Low 311). */
    fun moneyTransferRequest(
        agentId: UUID,
        sessionId: UUID,
        destId: UUID,
        amount: Int,
        transactionType: Int = 5008, // TRANS_PAY_OBJECT (5001 for gift)
        flags: Int = 0, // TransactionFlags.NONE (2 = DEST_GROUP, a group gift)
        description: String = "",
    ): Outgoing = Outgoing(
        Msg.MoneyTransferRequest,
        agentData(agentId, sessionId)
            .uuid(agentId)
            .uuid(destId)
            .u8(flags)
            .s32(amount)
            .u8(0)
            .u8(0)
            .s32(transactionType)
            .str1(PaymentValidator.sanitizeDescription(description))
            .toByteArray(),
        true,
    )

    /**
     * Take / return / derez objects into inventory (DeRezObject, Low 291).
     * [destination]: 4 = Take to Inventory, 1 = Save into Objects, 6 = Trash.
     */
    fun deRezObject(
        agentId: UUID,
        sessionId: UUID,
        localIds: List<Long>,
        destination: Int = 4,
        destFolderId: UUID = NULL_UUID,
        groupId: UUID = NULL_UUID,
    ): Outgoing {
        require(localIds.size in 1..255)
        val w = agentData(agentId, sessionId)
            .uuid(groupId)
            .u8(destination)
            .uuid(destFolderId)
            .uuid(UUID.randomUUID()) // TransactionID
            .u8(1) // PacketCount
            .u8(0) // PacketNumber
            .u8(localIds.size)
        localIds.forEach { w.u32(it) }
        return Outgoing(Msg.DeRezObject, w.toByteArray(), true)
    }

    /**
     * Update an object's position, rotation, and/or scale (MultipleObjectUpdate, Medium 2).
     * Type bitmask: 0x01 = Position, 0x02 = Rotation (packed XYZ quat), 0x04 = Scale.
     */
    fun multipleObjectUpdate(
        agentId: UUID,
        sessionId: UUID,
        localId: Long,
        position: Vec3? = null,
        rotationXyz: Vec3? = null,
        scale: Vec3? = null,
    ): Outgoing {
        var type = 0
        val data = WireWriter()
        if (position != null) { type = type or 0x01; data.vec3(position.x, position.y, position.z) }
        if (rotationXyz != null) { type = type or 0x02; data.quat(rotationXyz.x, rotationXyz.y, rotationXyz.z) }
        if (scale != null) { type = type or 0x04; data.vec3(scale.x, scale.y, scale.z) }
        val w = agentData(agentId, sessionId)
            .u8(1)
            .u32(localId)
            .u8(type)
            .bin1(data.toByteArray())
        return Outgoing(Msg.MultipleObjectUpdate, w.toByteArray(), true)
    }

    /** Attach a single inventory object to an attachment point (RezSingleAttachmentFromInv, Low 395). */
    fun rezSingleAttachmentFromInv(
        agentId: UUID,
        sessionId: UUID,
        itemId: UUID,
        ownerId: UUID = agentId,
        attachmentPt: Int = 0,
        name: String = "",
        description: String = "",
    ): Outgoing = Outgoing(
        Msg.RezSingleAttachmentFromInv,
        agentData(agentId, sessionId)
            .uuid(itemId)
            .uuid(ownerId)
            .u8(attachmentPt and 0xFF)
            .u32(0) // ItemFlags
            .u32(0) // GroupMask
            .u32(0) // EveryoneMask
            .u32(0) // NextOwnerMask
            .str1(name.take(254))
            .str1(description.take(254))
            .toByteArray(),
        true,
    )

    /** Detach an attachment back into inventory (DetachAttachmentIntoInv, Low 397). */
    fun detachAttachmentIntoInv(agentId: UUID, itemId: UUID): Outgoing = Outgoing(
        Msg.DetachAttachmentIntoInv,
        WireWriter().uuid(agentId).uuid(itemId).toByteArray(),
        true,
    )

    /** Rez an inventory object into the world at [rayEnd] (RezObject, Low 293). */
    fun rezObject(
        agentId: UUID,
        sessionId: UUID,
        itemId: UUID,
        folderId: UUID,
        assetId: UUID = NULL_UUID,
        invType: Int = 6,
        assetType: Int = 6,
        rayStart: Vec3,
        rayEnd: Vec3,
        name: String,
        description: String = "",
        groupId: UUID = NULL_UUID,
    ): Outgoing = Outgoing(
        Msg.RezObject,
        agentData(agentId, sessionId)
            .uuid(groupId)
            // RezData
            .uuid(NULL_UUID) // FromTaskID
            .u8(1) // BypassRaycast
            .vec3(rayStart.x, rayStart.y, rayStart.z)
            .vec3(rayEnd.x, rayEnd.y, rayEnd.z)
            .uuid(NULL_UUID) // RayTargetID
            .u8(0) // RayEndIsIntersection
            .u8(1) // RezSelected
            .u8(0) // RemoveItem
            .u32(0) // ItemFlags
            .u32(0) // GroupMask
            .u32(0) // EveryoneMask
            .u32(0) // NextOwnerMask
            // InventoryData
            .uuid(itemId)
            .uuid(folderId)
            .uuid(agentId) // CreatorID
            .uuid(agentId) // OwnerID
            .uuid(groupId) // GroupID
            .u32(0x7FFFFFFFL) // BaseMask
            .u32(0x7FFFFFFFL) // OwnerMask
            .u32(0) // GroupMask
            .u32(0) // EveryoneMask
            .u32(0x7FFFFFFFL) // NextOwnerMask
            .bool(false) // GroupOwned
            .uuid(assetId) // TransactionID
            .u8(assetType) // Type
            .u8(invType) // InvType
            .u32(0) // Flags
            .u8(0) // SaleType
            .s32(0) // SalePrice
            .str1(name.take(254))
            .str1(description.take(254))
            .s32(0) // CreationDate
            .u32(0) // CRC
            .toByteArray(),
        true,
    )

    /** Reply to a ScriptQuestion permission prompt (ScriptAnswerYes, Low 189). */
    fun scriptAnswerYes(
        agentId: UUID,
        sessionId: UUID,
        taskId: UUID,
        itemId: UUID,
        questions: Int,
    ): Outgoing = Outgoing(
        Msg.ScriptAnswerYes,
        agentData(agentId, sessionId).uuid(taskId).uuid(itemId).s32(questions).toByteArray(),
        true,
    )

    /** Request the resident's mute list from the simulator (`MuteListRequest`, Low 262). */
    fun muteListRequest(
        agentId: UUID,
        sessionId: UUID,
        muteCrc: Long = 0L,
    ): Outgoing = Outgoing(
        Msg.MuteListRequest,
        agentData(agentId, sessionId).u32(muteCrc).toByteArray(),
        true,
    )

    /** Mute / block a resident or object (`UpdateMuteListEntry`, Low 263). muteType: 0 = by-name, 1 = resident, 2 = object, 3 = group. */
    fun updateMuteListEntry(
        agentId: UUID,
        sessionId: UUID,
        muteId: UUID,
        muteName: String,
        muteType: Int = 1,
        muteFlags: Long = 0L,
    ): Outgoing = Outgoing(
        Msg.UpdateMuteListEntry,
        agentData(agentId, sessionId).uuid(muteId).str1(muteName.take(254)).s32(muteType).u32(muteFlags).toByteArray(),
        true,
    )

    /** Remove a mute/block entry (`RemoveMuteListEntry`, Low 264). */
    fun removeMuteListEntry(
        agentId: UUID,
        sessionId: UUID,
        muteId: UUID,
        muteName: String,
    ): Outgoing = Outgoing(
        Msg.RemoveMuteListEntry,
        agentData(agentId, sessionId).uuid(muteId).str1(muteName.take(254)).toByteArray(),
        true,
    )

    /** Announce an updated mute list Xfer filename (`MuteListUpdate`, Low 318). */
    fun muteListUpdate(agentId: UUID, filename: String): Outgoing = Outgoing(
        Msg.MuteListUpdate,
        WireWriter().uuid(agentId).str1(filename.take(254)).toByteArray(),
        true,
    )

    /** Confirm the viewer's cached mute list CRC matches (`UseCachedMuteList`, Low 319). */
    fun useCachedMuteList(agentId: UUID): Outgoing = Outgoing(
        Msg.UseCachedMuteList,
        WireWriter().uuid(agentId).toByteArray(),
        true,
    )

    /** Request a file or vfile over the Second Life Xfer system (`RequestXfer`, Low 156). */
    fun requestXfer(
        xferId: Long,
        filename: String,
        filePath: Int = XFER_FILE_PATH_CACHE,
        deleteOnCompletion: Boolean = true,
        useBigPackets: Boolean = false,
        vFileId: UUID = NULL_UUID,
        vFileType: Int = -1,
    ): Outgoing = Outgoing(
        Msg.RequestXfer,
        WireWriter()
            .u64(xferId)
            .str1(filename.take(254))
            .u8(filePath)
            .bool(deleteOnCompletion)
            .bool(useBigPackets)
            .uuid(vFileId)
            .s16(vFileType)
            .toByteArray(),
        true,
    )

    /** Acknowledge an Xfer data packet (`ConfirmXferPacket`, High 19). */
    fun confirmXferPacket(xferId: Long, packet: Long): Outgoing = Outgoing(
        Msg.ConfirmXferPacket,
        WireWriter().u64(xferId).u32(packet and 0x0FFFFFFFL).toByteArray(),
        false,
    )

    /** Abort an in-flight Xfer (`AbortXfer`, Low 157). */
    fun abortXfer(xferId: Long, result: Int): Outgoing = Outgoing(
        Msg.AbortXfer,
        WireWriter().u64(xferId).s32(result).toByteArray(),
        true,
    )

    /** Build a `SendXferPacket` (High 18) frame; when [packetNum] == 0 and [totalSizePrefix] != null, prefixes S32 size. */
    fun sendXferPacket(
        xferId: Long,
        packetNum: Int,
        payload: ByteArray,
        isLast: Boolean,
        totalSizePrefix: Int? = if (packetNum == 0) payload.size else null,
    ): Outgoing {
        val wirePacket = (packetNum.toLong() and 0x0FFFFFFFL) or (if (isLast) XFER_EOF_FLAG else 0L)
        val data = if (totalSizePrefix != null) {
            WireWriter().s32(totalSizePrefix).bytes(payload).toByteArray()
        } else {
            payload
        }
        return Outgoing(
            Msg.SendXferPacket,
            WireWriter().u64(xferId).u32(wirePacket).bin2(data).toByteArray(),
            false,
        )
    }

    fun avatarPropertiesRequest(agentId: UUID, sessionId: UUID, avatarId: UUID) =
        Outgoing(Msg.AvatarPropertiesRequest, agentData(agentId, sessionId).uuid(avatarId).toByteArray(), true)

    /** Offer a teleport to [targetId]: the simulator turns it into a lure instant message for them. */
    fun startLure(agentId: UUID, sessionId: UUID, targetId: UUID, message: String) =
        Outgoing(Msg.StartLure, agentData(agentId, sessionId).u8(0).str1(message.take(254)).u8(1).uuid(targetId).toByteArray(), true)

    fun teleportLureRequest(agentId: UUID, sessionId: UUID, lureId: UUID, flags: Long = 0) =
        Outgoing(Msg.TeleportLureRequest, agentData(agentId, sessionId).uuid(lureId).u32(flags).toByteArray(), true)

    fun acceptFriendship(agentId: UUID, sessionId: UUID, transactionId: UUID, callingCardFolder: UUID) =
        Outgoing(Msg.AcceptFriendship, agentData(agentId, sessionId).uuid(transactionId).u8(1).uuid(callingCardFolder).toByteArray(), true)

    fun declineFriendship(agentId: UUID, sessionId: UUID, transactionId: UUID) =
        Outgoing(Msg.DeclineFriendship, agentData(agentId, sessionId).uuid(transactionId).toByteArray(), true)

    /**
     * End the friendship with [otherId] (TerminateFriendship, Low 300):
     * AgentData, then the single ExBlock carrying the ex-friend's id.
     * Unencoded per the template. Ported field-for-field from
     * linkpoint-base (`Messages.kt`) — the M6 step-50 unfriend flow
     * (docs/M6-FRIENDS-LIST.md); the android trunk carries no
     * builder for it, so this file diverges from the trunk pin by
     * that port until a trunk re-vendor brings it in (docs/SEAM.md).
     */
    fun terminateFriendship(agentId: UUID, sessionId: UUID, otherId: UUID) =
        Outgoing(Msg.TerminateFriendship, agentData(agentId, sessionId).uuid(otherId).toByteArray(), true)

    /**
     * Set the rights [friendId] holds over us
     * (GrantUserRights, Low 320): AgentData, then one
     * Rights block — the friend's id and the new
     * [app.linkpoint.quest.xr.FriendRights] bit set as an
     * S32. The set replaces the old one wholesale
     * (LibreMetaverse's GrantRights sends exactly one
     * block; OpenSim reads Rights[0]). Ported
     * field-for-field from linkpoint-base (`Messages.kt`) —
     * the M6 step-88 friend-rights flow
     * (docs/M6-FRIEND-RIGHTS.md); the android trunk carries
     * no builder for it, so this file diverges from the
     * trunk pin by that port until a trunk re-vendor brings
     * it in (docs/SEAM.md).
     */
    fun grantUserRights(agentId: UUID, sessionId: UUID, friendId: UUID, rights: Int) =
        Outgoing(Msg.GrantUserRights, agentData(agentId, sessionId).u8(1).uuid(friendId).s32(rights).toByteArray(), true)

    fun uuidNameRequest(ids: List<UUID>): Outgoing {
        require(ids.size in 1..255) { "1..255 ids per request" }
        val w = WireWriter().u8(ids.size)
        ids.forEach { w.uuid(it) }
        return Outgoing(Msg.UUIDNameRequest, w.toByteArray(), true)
    }

    fun uuidGroupNameRequest(ids: List<UUID>): Outgoing {
        require(ids.size in 1..255) { "1..255 ids per request" }
        val w = WireWriter().u8(ids.size)
        ids.forEach { w.uuid(it) }
        return Outgoing(Msg.UUIDGroupNameRequest, w.toByteArray(), true)
    }

    fun agentDataUpdateRequest(agentId: UUID, sessionId: UUID): Outgoing =
        Outgoing(Msg.AgentDataUpdateRequest, agentData(agentId, sessionId).toByteArray(), true)

    fun moneyBalanceRequest(agentId: UUID, sessionId: UUID) =
        Outgoing(Msg.MoneyBalanceRequest, agentData(agentId, sessionId).uuid(NULL_UUID).toByteArray(), true)

    fun mapNameRequest(agentId: UUID, sessionId: UUID, name: String) =
        Outgoing(Msg.MapNameRequest, agentData(agentId, sessionId).u32(0).u32(0).bool(false).str1(name).toByteArray(), true)

    fun teleportLocationRequest(agentId: UUID, sessionId: UUID, regionHandle: Long, x: Float, y: Float, z: Float) =
        Outgoing(
            Msg.TeleportLocationRequest,
            agentData(agentId, sessionId).u64(regionHandle).vec3(x, y, z).vec3(0f, 1f, 0f).toByteArray(),
            true,
        )

    /** Teleport to the home location (a null landmark means "home"). */
    fun teleportHome(agentId: UUID, sessionId: UUID) =
        Outgoing(Msg.TeleportLandmarkRequest, agentData(agentId, sessionId).uuid(NULL_UUID).toByteArray(), true)

    /** Teleport to a specific landmark asset UUID. */
    fun teleportLandmark(agentId: UUID, sessionId: UUID, landmarkAssetId: UUID) =
        Outgoing(Msg.TeleportLandmarkRequest, agentData(agentId, sessionId).uuid(landmarkAssetId).toByteArray(), true)

    // ---- Gestures (ActivateGestures Low 316, DeactivateGestures Low 317) ----

    fun activateGestures(agentId: UUID, sessionId: UUID, gestures: List<Pair<UUID, UUID>>): Outgoing {
        val w = agentData(agentId, sessionId).u32(0).u8(gestures.size.coerceAtMost(255))
        for ((itemId, assetId) in gestures.take(255)) {
            w.uuid(itemId).uuid(assetId).u32(0)
        }
        return Outgoing(Msg.ActivateGestures, w.toByteArray(), true)
    }

    fun deactivateGestures(agentId: UUID, sessionId: UUID, itemIds: List<UUID>): Outgoing {
        val w = agentData(agentId, sessionId).u32(0).u8(itemIds.size.coerceAtMost(255))
        for (itemId in itemIds.take(255)) {
            w.uuid(itemId).u32(0)
        }
        return Outgoing(Msg.DeactivateGestures, w.toByteArray(), true)
    }

    /** Start or stop an avatar animation (`AgentAnimation`, High 5). */
    fun agentAnimation(agentId: UUID, sessionId: UUID, animId: UUID, start: Boolean = true): Outgoing {
        val w = agentData(agentId, sessionId)
            .u8(1).uuid(animId).bool(start)
            .u8(0) // PhysicalAvatarEventList
        return Outgoing(Msg.AgentAnimation, w.toByteArray(), true)
    }

    /** Trigger a 3D sound at [position] (`SoundTrigger`, High 29). */
    fun soundTrigger(
        soundId: UUID,
        ownerId: UUID,
        objectId: UUID,
        parentId: UUID,
        regionHandle: Long,
        position: Vec3,
        gain: Float = 1.0f,
    ): Outgoing = Outgoing(
        Msg.SoundTrigger,
        WireWriter()
            .uuid(soundId).uuid(ownerId).uuid(objectId).uuid(parentId)
            .u64(regionHandle).vec3(position.x, position.y, position.z).f32(gain)
            .toByteArray(),
        false,
    )

    // ---- Grid Directory Search (DirFindQuery Low 31 +
    // the Dir*Reply family) ----

    /**
     * Start a directory query (DirFindQuery, Low 31,
     * zerocoded in the template; like every builder here the
     * body is sent unencoded — the packet flag, not the
     * template, says how a packet is read). QueryData order
     * is the template's: QueryID, QueryText (Variable 1),
     * QueryFlags U32, QueryStart S32. People searches carry
     * flags 1 (PEOPLE) and answer with DirPeopleReply under
     * the same [queryId] (LibreMetaverse's StartPeopleSearch
     * sends exactly this shape) — ported field-for-field
     * from linkpoint-base (M6 step 104 —
     * docs/M6-FRIEND-ADD-BY-NAME.md). There is no
     * per-kind query message: events (flags 8), groups
     * (flags 16) and every other kind ride this same
     * builder, and the trunk's old `dirPeopleQuery` /
     * `dirEventsQuery` / `dirGroupsQuery` builders sent on
     * phantom numbers (36 / 38 / 40 — 36 is DirPeopleReply,
     * 38 is DirGroupsReply, 40 is no message at all), so
     * they are gone; `dirClassifiedQuery` stays, its
     * message (Low 39) being real.
     */
    fun dirFindQuery(
        agentId: UUID, sessionId: UUID, queryId: UUID, text: String,
        flags: Int, queryStart: Int,
    ) = Outgoing(
        Msg.DirFindQuery,
        agentData(agentId, sessionId)
            .uuid(queryId).str1(text).u32(flags.toLong() and 0xFFFFFFFFL).s32(queryStart).toByteArray(),
        true,
    )

    fun dirPlacesQuery(
        agentId: UUID, sessionId: UUID, queryId: UUID, queryText: String,
        queryFlags: Long = 0x00000401L, category: Int = -1, simName: String = "", queryStart: Int = 0,
    ) = Outgoing(
        Msg.DirPlacesQuery,
        agentData(agentId, sessionId)
            .uuid(queryId).str1(queryText.take(254)).u32(queryFlags).u8(category and 0xFF)
            .str1(simName.take(254)).s32(queryStart).toByteArray(),
        true,
    )

    fun dirClassifiedQuery(
        agentId: UUID, sessionId: UUID, queryId: UUID, queryText: String,
        queryFlags: Long = 0x0000000EL, category: Long = 0L, queryStart: Int = 0,
    ) = Outgoing(
        Msg.DirClassifiedQuery,
        agentData(agentId, sessionId)
            .uuid(queryId).str1(queryText.take(254)).u32(queryFlags).u32(category).s32(queryStart).toByteArray(),
        true,
    )

    // ---- Land / Parcel Management & Terraform ----

    /**
     * Ask the dataserver for one parcel's info by its id (M6,
     * step 120 — docs/M6-PLACE-TELEPORT.md): a reliable
     * ParcelInfoRequest (Low 54), AgentData + Data ParcelID —
     * the template's shape, verified against
     * message_template.msg and the SL wiki layout. The answer
     * is [Incoming.ParcelInfoReply] (Low 55) with the parcel's
     * global position, which the place teleport turns into a
     * region handle + local position. 48 body bytes (32 AgentData
     * + 16 ParcelID).
     */
    fun parcelInfoRequest(agentId: UUID, sessionId: UUID, parcelId: UUID) =
        Outgoing(Msg.ParcelInfoRequest, agentData(agentId, sessionId).uuid(parcelId).toByteArray(), true)

    /**
     * Ask the dataserver for one event's info by its id (M6,
     * step 121 — docs/M6-EVENT-TELEPORT.md): a reliable
     * EventInfoRequest (Low 179), AgentData + EventData EventID
     * (U32) — the template's shape, verified against
     * message_template.msg and the SL wiki layout. The answer
     * is [Incoming.EventInfoReply] (Low 180) with the event's
     * global position, which the event teleport turns into a
     * region handle + local position. 36 body bytes (32 AgentData
     * + 4 EventID).
     */
    fun eventInfoRequest(agentId: UUID, sessionId: UUID, eventId: Long) =
        Outgoing(Msg.EventInfoRequest, agentData(agentId, sessionId).u32(eventId).toByteArray(), true)

    fun parcelPropertiesUpdate(
        agentId: UUID,
        sessionId: UUID,
        localId: Int,
        updateFlags: Long,
        parcelFlags: Long,
        salePrice: Int,
        name: String,
        description: String,
        musicUrl: String,
        mediaUrl: String,
        mediaId: UUID = NULL_UUID,
        mediaAutoScale: Boolean = true,
        groupId: UUID = NULL_UUID,
        passPrice: Int = 0,
        passHours: Float = 0f,
        landingType: Int = 0,
    ) = Outgoing(
        Msg.ParcelPropertiesUpdate,
        agentData(agentId, sessionId)
            .s32(localId)
            .u32(updateFlags)
            .u32(parcelFlags)
            .s32(salePrice)
            .str1(name.take(63))
            .str1(description.take(254))
            .str1(musicUrl.take(254))
            .str1(mediaUrl.take(254))
            .uuid(mediaId)
            .u8(if (mediaAutoScale) 1 else 0)
            .uuid(groupId)
            .s32(passPrice)
            .f32(passHours)
            .u8(0) // Category
            .uuid(NULL_UUID) // AuthBuyerID
            .uuid(NULL_UUID) // SnapshotID
            .vec3(0f, 0f, 0f) // UserLocation
            .vec3(1f, 0f, 0f) // UserLookAt
            .u8(landingType)
            .toByteArray(),
        true,
    )

    /** Request parcel Allowed (flags=1) or Banned (flags=2) residents list. */
    fun parcelAccessListRequest(agentId: UUID, sessionId: UUID, localId: Int, flags: Long, sequenceId: Int = 1) = Outgoing(
        Msg.ParcelAccessListRequest,
        agentData(agentId, sessionId).s32(sequenceId).u32(flags).s32(localId).toByteArray(),
        true,
    )

    /** Replace parcel Allowed (flags=1) or Banned (flags=2) residents list. */
    fun parcelAccessListUpdate(
        agentId: UUID, sessionId: UUID, localId: Int, flags: Long, entries: List<ParcelAccessEntry>,
    ): Outgoing {
        val w = agentData(agentId, sessionId)
            .u32(flags).s32(localId).uuid(UUID.randomUUID()).s32(1).s32(1)
            .u8(entries.size.coerceAtMost(255))
        for (e in entries.take(255)) {
            w.uuid(e.agentId).s32(e.time).u32(e.flags)
        }
        return Outgoing(Msg.ParcelAccessListUpdate, w.toByteArray(), true)
    }

    /** Return objects on parcel: returnType 2 = Owner, 4 = Group, 8 = Other/Non-owner. */
    fun parcelReturnObjects(
        agentId: UUID, sessionId: UUID, localId: Int, returnType: Long, ownerIds: List<UUID> = emptyList(),
    ): Outgoing {
        val w = agentData(agentId, sessionId).s32(localId).u32(returnType)
        w.u8(ownerIds.size.coerceAtMost(255))
        for (id in ownerIds.take(255)) w.uuid(id)
        w.u8(0) // TaskIDs
        return Outgoing(Msg.ParcelReturnObjects, w.toByteArray(), true)
    }

    /** Apply a terraform brush stroke around [west]..[east], [south]..[north] (`ModifyLand`, Low 124). */
    fun modifyLand(
        agentId: UUID,
        sessionId: UUID,
        localId: Int,
        action: Int,
        brushSize: Int,
        seconds: Float,
        height: Float,
        west: Float,
        south: Float,
        east: Float,
        north: Float,
    ) = Outgoing(
        Msg.ModifyLand,
        agentData(agentId, sessionId)
            .u8(action).u8(brushSize.coerceIn(0, 2)).f32(seconds).f32(height)
            .u8(1).s32(localId).f32(west).f32(south).f32(east).f32(north)
            .u8(1).f32((brushSize + 1) * 2f)
            .toByteArray(),
        true,
    )

    // ---- Inventory Folder & Item Management ----

    fun createInventoryFolder(agentId: UUID, sessionId: UUID, folderId: UUID, parentId: UUID, name: String, type: Int = -1) = Outgoing(
        Msg.CreateInventoryFolder,
        agentData(agentId, sessionId).uuid(folderId).uuid(parentId).u8(type and 0xFF).str1(name.take(63)).toByteArray(),
        true,
    )

    /**
     * CreateInventoryItem (Low 305, zerocoded in the template):
     * create an inventory item in [folderId]. [transactionId]
     * names the uploaded asset, or is zero for grid-built
     * content — a landmark (Type 3, InvType 3) is built by
     * the simulator from where the agent stands, so the
     * transaction is the zero UUID and no asset data rides
     * the packet. The created item's id is assigned by the
     * simulator and arrives in UpdateCreateInventoryItem;
     * CallbackID is 0. Ported field-for-field from
     * linkpoint-base (M6 step 77 — docs/M6-LANDMARK-CREATE.md):
     * the android trunk carries no builder for it.
     */
    fun createInventoryItem(
        agentId: UUID, sessionId: UUID, folderId: UUID, transactionId: UUID,
        nextOwnerMask: Int, type: Int, invType: Int, wearableType: Int,
        name: String, description: String,
    ) = Outgoing(
        Msg.CreateInventoryItem,
        agentData(agentId, sessionId).u32(0).uuid(folderId).uuid(transactionId)
            .u32(nextOwnerMask.toLong() and 0xFFFFFFFFL).u8(type).u8(invType).u8(wearableType)
            .str1(name).str1(description).toByteArray(),
        true,
    )

    fun updateInventoryFolder(agentId: UUID, sessionId: UUID, folderId: UUID, parentId: UUID, name: String, type: Int = -1) = Outgoing(
        Msg.UpdateInventoryFolder,
        agentData(agentId, sessionId).u8(1).uuid(folderId).uuid(parentId).u8(type and 0xFF).str1(name.take(63)).toByteArray(),
        true,
    )

    fun moveInventoryFolder(agentId: UUID, sessionId: UUID, folderId: UUID, newParentId: UUID) = Outgoing(
        Msg.MoveInventoryFolder,
        agentData(agentId, sessionId).bool(true).u8(1).uuid(folderId).uuid(newParentId).toByteArray(),
        true,
    )

    fun removeInventoryFolder(agentId: UUID, sessionId: UUID, folderId: UUID) = Outgoing(
        Msg.RemoveInventoryFolder,
        agentData(agentId, sessionId).u8(1).uuid(folderId).toByteArray(),
        true,
    )

    /**
     * The LLUUID CRC of LibreMetaverse (`UUID.CRC()`): the sum,
     * mod 2^32, of the UUID's four big-endian U32 words. Returned
     * as a Long holding the unsigned value. Ported field-for-field
     * from linkpoint-base (M6 step 41, docs/M6-INVENTORY.md) —
     * the android trunk carries no CRC helper.
     */
    fun uuidCrc(u: UUID): Long {
        fun w(v: Long) = v and 0xFFFFFFFFL
        return (w(u.mostSignificantBits ushr 32) + w(u.mostSignificantBits) +
            w(u.leastSignificantBits ushr 32) + w(u.leastSignificantBits)) and 0xFFFFFFFFL
    }

    /**
     * The CRC an UpdateInventoryItem block carries, computed
     * exactly as LibreMetaverse's `InventoryManager.ItemCRC`:
     * the UUID CRCs of asset / parent / item / creator / owner /
     * group, the owner / next-owner / everyone / group masks, then
     * flags, inventory type, asset type, creation date, sale price
     * and the sale type times 0x07073096 — all mod 2^32. The name
     * is NOT in the CRC: a rename writes the same CRC the item
     * already carried. Ported field-for-field from linkpoint-base
     * (M6 step 41) — the android trunk carries no builder for it.
     */
    fun itemCrc(item: InventoryItem): Long {
        fun u(v: Int) = v.toLong() and 0xFFFFFFFFL
        val crc = uuidCrc(item.assetId ?: NULL_UUID) + uuidCrc(item.parentId) + uuidCrc(item.id) +
            uuidCrc(item.creatorId) + uuidCrc(item.ownerId) + uuidCrc(item.groupId) +
            u(item.ownerMask) + u(item.nextOwnerMask) + u(item.everyoneMask) + u(item.groupMask) +
            u(item.flags) + u(item.invType) + u(item.assetType) + u(item.creationDate) + u(item.salePrice) +
            ((item.saleType.toLong() and 0xFF) * 0x07073096L)
        return crc and 0xFFFFFFFFL
    }

    /**
     * UpdateInventoryItem (Low 266, zerocoded in the template):
     * write each item's full record. The message-level TransactionID
     * is the caller's (asset-upload flows own it; inventory edits
     * pass the null UUID, as Lumiya does), and each block's own
     * TransactionID is null for the same reason — the viewer's
     * transaction ids are set by upload flows, never by edits.
     * CallbackID is 0: the shell does not correlate async responses.
     * Ported field-for-field from linkpoint-base (M6 step 41) — the
     * android trunk carries no builder for it.
     */
    fun updateInventoryItem(agentId: UUID, sessionId: UUID, items: List<InventoryItem>, transactionId: UUID = NULL_UUID): Outgoing {
        val w = agentData(agentId, sessionId).uuid(transactionId).u8(items.size)
        for (item in items) {
            w.uuid(item.id).uuid(item.parentId).u32(0)
                .uuid(item.creatorId).uuid(item.ownerId).uuid(item.groupId)
                .u32(item.baseMask.toLong() and 0xFFFFFFFFL).u32(item.ownerMask.toLong() and 0xFFFFFFFFL)
                .u32(item.groupMask.toLong() and 0xFFFFFFFFL).u32(item.everyoneMask.toLong() and 0xFFFFFFFFL)
                .u32(item.nextOwnerMask.toLong() and 0xFFFFFFFFL).bool(item.groupOwned)
                .uuid(NULL_UUID)
                .u8(item.assetType).u8(item.invType).u32(item.flags.toLong() and 0xFFFFFFFFL)
                .u8(item.saleType).s32(item.salePrice)
                .str1(item.name).str1(item.description)
                .s32(item.creationDate).u32(itemCrc(item))
        }
        return Outgoing(Msg.UpdateInventoryItem, w.toByteArray(), true)
    }

    /**
     * MoveInventoryItem (Low 268): reparent one item, each
     * optionally renamed by the same message. Stamp is false
     * — the template's own comment ("should the server
     * re-timestamp?"), linkpoint-base's port and
     * LibreMetaverse's `InventoryManager.MoveItem` all send
     * false: the server does not re-timestamp moved items.
     * This file previously sent true here — a one-bool
     * divergence from the android trunk pin, recorded in
     * docs/SEAM.md (M6 step 40, Dec 6, 2026) — so a move
     * never re-dates the item.
     */
    fun moveInventoryItem(agentId: UUID, sessionId: UUID, itemId: UUID, newFolderId: UUID, newName: String = "") = Outgoing(
        Msg.MoveInventoryItem,
        agentData(agentId, sessionId).bool(false).u8(1).uuid(itemId).uuid(newFolderId).str1(newName.take(63)).toByteArray(),
        true,
    )

    fun removeInventoryItem(agentId: UUID, sessionId: UUID, itemId: UUID) = Outgoing(
        Msg.RemoveInventoryItem,
        agentData(agentId, sessionId).u8(1).uuid(itemId).toByteArray(),
        true,
    )

    /**
     * CopyInventoryItem (Low 269, zerocoded in the template):
     * copy one item into a destination folder, optionally
     * under a new name. CallbackID is 0 (no async-response
     * correlation). Ported field-for-field from
     * linkpoint-base (M6 step 44, Dec 6, 2026) — the
     * android trunk carries no builder for it.
     */
    fun copyInventoryItem(
        agentId: UUID,
        sessionId: UUID,
        oldAgentId: UUID,
        oldItemId: UUID,
        newFolderId: UUID,
        newName: String = "",
    ) = Outgoing(
        Msg.CopyInventoryItem,
        agentData(agentId, sessionId).u8(1).u32(0).uuid(oldAgentId)
            .uuid(oldItemId).uuid(newFolderId).str1(newName).toByteArray(),
        true,
    )

    fun purgeInventoryDescendents(agentId: UUID, sessionId: UUID, folderId: UUID) = Outgoing(
        Msg.PurgeInventoryDescendents,
        agentData(agentId, sessionId).uuid(folderId).toByteArray(),
        true,
    )

    // ---- Object Inspect, Rename, Buy ----

    fun objectBuy(
        agentId: UUID,
        sessionId: UUID,
        localId: Long,
        saleType: Int,
        salePrice: Int,
        categoryId: UUID = NULL_UUID,
        groupId: UUID = NULL_UUID,
    ): Outgoing = Outgoing(
        Msg.ObjectBuy,
        agentData(agentId, sessionId)
            .uuid(groupId)
            .uuid(categoryId)
            .u8(1)
            .u32(localId)
            .u8(saleType and 0xFF)
            .s32(salePrice)
            .toByteArray(),
        true,
    )

    fun objectName(agentId: UUID, sessionId: UUID, localId: Long, name: String): Outgoing = Outgoing(
        Msg.ObjectName,
        agentData(agentId, sessionId).u8(1).u32(localId).str1(name.take(63)).toByteArray(),
        true,
    )

    fun objectDescription(agentId: UUID, sessionId: UUID, localId: Long, description: String): Outgoing = Outgoing(
        Msg.ObjectDescription,
        agentData(agentId, sessionId).u8(1).u32(localId).str1(description.take(127)).toByteArray(),
        true,
    )

    // ---- Build Studio, Shape, Flags, TextureEntry, Task Inventory, & LSL Scripts ----

    fun objectShape(agentId: UUID, sessionId: UUID, localId: Long, params: PrimParams): Outgoing {
        val pathBegin = (params.pathBegin / 0.00002f).toInt().coerceIn(0, 50000)
        val pathEnd = (50000 - (params.pathEnd / 0.00002f).toInt()).coerceIn(0, 50000)
        val pathScaleX = (200 - (params.pathScaleX * 100f).toInt()).coerceIn(0, 200)
        val pathScaleY = (200 - (params.pathScaleY * 100f).toInt()).coerceIn(0, 200)
        val pathShearX = (params.shearX * 100f).toInt().coerceIn(-128, 127) and 0xFF
        val pathShearY = (params.shearY * 100f).toInt().coerceIn(-128, 127) and 0xFF
        val pathTwist = (params.twist * 100f).toInt().coerceIn(-128, 127) and 0xFF
        val pathTwistBegin = (params.twistBegin * 100f).toInt().coerceIn(-128, 127) and 0xFF
        val pathRadiusOffset = (params.radiusOffset * 100f).toInt().coerceIn(-128, 127) and 0xFF
        val pathTaperX = (params.taperX * 100f).toInt().coerceIn(-128, 127) and 0xFF
        val pathTaperY = (params.taperY * 100f).toInt().coerceIn(-128, 127) and 0xFF
        val pathRevolutions = (((params.revolutions - 1f) / 0.015f).toInt()).coerceIn(0, 255)
        val pathSkew = (params.skew * 100f).toInt().coerceIn(-128, 127) and 0xFF
        val profileBegin = (params.profileBegin / 0.00002f).toInt().coerceIn(0, 50000)
        val profileEnd = (50000 - (params.profileEnd / 0.00002f).toInt()).coerceIn(0, 50000)
        val profileHollow = (params.profileHollow / 0.00002f).toInt().coerceIn(0, 50000)

        return Outgoing(
            Msg.ObjectShape,
            agentData(agentId, sessionId)
                .u8(1)
                .u32(localId)
                .u8(params.pathCurve)
                .u8(params.profileCurve)
                .u16(pathBegin)
                .u16(pathEnd)
                .u8(pathScaleX)
                .u8(pathScaleY)
                .u8(pathShearX)
                .u8(pathShearY)
                .u8(pathTwist)
                .u8(pathTwistBegin)
                .u8(pathRadiusOffset)
                .u8(pathTaperX)
                .u8(pathTaperY)
                .u8(pathRevolutions)
                .u8(pathSkew)
                .u16(profileBegin)
                .u16(profileEnd)
                .u16(profileHollow)
                .toByteArray(),
            true,
        )
    }

    fun objectFlagUpdate(
        agentId: UUID,
        sessionId: UUID,
        localId: Long,
        usePhysics: Boolean,
        isTemporary: Boolean,
        isPhantom: Boolean,
        castShadows: Boolean,
    ): Outgoing = Outgoing(
        Msg.ObjectFlagUpdate,
        agentData(agentId, sessionId)
            .u32(localId)
            .bool(usePhysics)
            .bool(isTemporary)
            .bool(isPhantom)
            .bool(castShadows)
            .u8(0) // ExtraPhysics block count
            .toByteArray(),
        true,
    )

    fun objectImage(
        agentId: UUID,
        sessionId: UUID,
        localId: Long,
        textureEntry: ByteArray,
        mediaUrl: String = "",
    ): Outgoing = Outgoing(
        Msg.ObjectImage,
        agentData(agentId, sessionId)
            .u8(1)
            .u32(localId)
            .str1(mediaUrl.take(254))
            .bin2(textureEntry)
            .toByteArray(),
        true,
    )

    fun objectDuplicate(
        agentId: UUID,
        sessionId: UUID,
        localIds: List<Long>,
        offset: Vec3,
        dupFlags: Long = 0L,
        groupId: UUID = NULL_UUID,
    ): Outgoing {
        require(localIds.size in 1..255)
        val w = agentData(agentId, sessionId)
            .uuid(groupId)
            .vec3(offset.x, offset.y, offset.z)
            .u32(dupFlags)
            .u8(localIds.size)
        localIds.forEach { w.u32(it) }
        return Outgoing(Msg.ObjectDuplicate, w.toByteArray(), true)
    }

    fun objectDelink(agentId: UUID, sessionId: UUID, localIds: List<Long>): Outgoing {
        require(localIds.size in 1..255)
        val w = agentData(agentId, sessionId).u8(localIds.size)
        localIds.forEach { w.u32(it) }
        return Outgoing(Msg.ObjectDelink, w.toByteArray(), true)
    }

    fun objectSaleInfo(agentId: UUID, sessionId: UUID, localId: Long, saleType: Int, salePrice: Int): Outgoing = Outgoing(
        Msg.ObjectSaleInfo,
        agentData(agentId, sessionId)
            .u8(1)
            .u32(localId)
            .u8(saleType and 0xFF)
            .s32(salePrice)
            .toByteArray(),
        true,
    )

    fun requestTaskInventory(agentId: UUID, sessionId: UUID, localId: Long): Outgoing = Outgoing(
        Msg.RequestTaskInventory,
        agentData(agentId, sessionId).u32(localId).toByteArray(),
        true,
    )

    fun removeTaskInventory(agentId: UUID, sessionId: UUID, localId: Long, itemId: UUID): Outgoing = Outgoing(
        Msg.RemoveTaskInventory,
        agentData(agentId, sessionId).u32(localId).uuid(itemId).toByteArray(),
        true,
    )

    /**
     * MoveTaskInventory (Low 288): copy (or, without copy
     * permission, move) one item out of an object's contents
     * into the agent's inventory folder [folderId]. The
     * template's AgentData carries the folder beside the
     * agent + session ids; InventoryData carries the
     * object's local id + the task item's id. The shell
     * only sends this for copy-permitted items, so the
     * original stays in the object (M6 step 199).
     */
    fun moveTaskInventory(
        agentId: UUID,
        sessionId: UUID,
        folderId: UUID,
        localId: Long,
        itemId: UUID,
    ): Outgoing = Outgoing(
        Msg.MoveTaskInventory,
        agentData(agentId, sessionId).uuid(folderId).u32(localId).uuid(itemId).toByteArray(),
        true,
    )

    fun getScriptRunning(agentId: UUID, sessionId: UUID, objectId: UUID, itemId: UUID): Outgoing = Outgoing(
        Msg.GetScriptRunning,
        agentData(agentId, sessionId).uuid(objectId).uuid(itemId).toByteArray(),
        true,
    )

    fun setScriptRunning(agentId: UUID, sessionId: UUID, objectId: UUID, itemId: UUID, running: Boolean): Outgoing = Outgoing(
        Msg.SetScriptRunning,
        agentData(agentId, sessionId).uuid(objectId).uuid(itemId).bool(running).toByteArray(),
        true,
    )

    fun scriptReset(agentId: UUID, sessionId: UUID, objectId: UUID, itemId: UUID): Outgoing = Outgoing(
        Msg.ScriptReset,
        agentData(agentId, sessionId).uuid(objectId).uuid(itemId).toByteArray(),
        true,
    )

    // ---- Avatar Appearance & Wearables ----

    fun agentSetAppearance(
        agentId: UUID,
        sessionId: UUID,
        serialNum: Long,
        size: Vec3 = Vec3(0.45f, 0.6f, 1.75f),
        visualParams: ByteArray,
        textureEntry: ByteArray = ByteArray(0),
    ): Outgoing {
        val count = visualParams.size.coerceAtMost(255)
        val w = agentData(agentId, sessionId)
            .u32(serialNum)
            .vec3(size.x, size.y, size.z)
            .u8(0) // WearableData
            .bin2(textureEntry)
            .u8(count)
        for (i in 0 until count) {
            w.u8(visualParams[i].toInt() and 0xFF)
        }
        return Outgoing(Msg.AgentSetAppearance, w.toByteArray(), true)
    }

    fun agentIsNowWearing(
        agentId: UUID,
        sessionId: UUID,
        wearables: List<Pair<UUID, Int>>,
    ): Outgoing {
        val list = wearables.take(255)
        val w = agentData(agentId, sessionId).u8(list.size)
        for ((itemId, wearableType) in list) {
            w.uuid(itemId).u8(wearableType and 0xFF)
        }
        return Outgoing(Msg.AgentIsNowWearing, w.toByteArray(), true)
    }

    fun linkInventoryItem(
        agentId: UUID,
        sessionId: UUID,
        folderId: UUID,
        oldItemId: UUID,
        assetType: Int,
        invType: Int,
        name: String,
        description: String = "",
        callbackId: Long = 0L,
        transactionId: UUID = UUID.randomUUID(),
    ): Outgoing = Outgoing(
        Msg.LinkInventoryItem,
        agentData(agentId, sessionId)
            .u32(callbackId)
            .uuid(folderId)
            .uuid(transactionId)
            .uuid(oldItemId)
            .u8(assetType and 0xFF)
            .u8(invType and 0xFF)
            .str1(name.take(254))
            .str1(description.take(254))
            .toByteArray(),
        true,
    )

    fun agentWearablesRequest(agentId: UUID, sessionId: UUID): Outgoing = Outgoing(
        Msg.AgentWearablesRequest,
        agentData(agentId, sessionId).toByteArray(),
        true,
    )

    fun agentCachedTexture(
        agentId: UUID,
        sessionId: UUID,
        serialNum: Int,
        wearables: List<Pair<Int, UUID>>,
    ): Outgoing {
        val list = wearables.take(255)
        val w = agentData(agentId, sessionId).s32(serialNum).u8(list.size)
        for ((wearableIdx, textureId) in list) {
            w.uuid(textureId).u8(wearableIdx and 0xFF)
        }
        return Outgoing(Msg.AgentCachedTexture, w.toByteArray(), true)
    }

    // ---- Profile Updates, Picks, Classifieds, Private Notes, Estate & Parcel Actions ----

    fun genericMessage(
        agentId: UUID,
        sessionId: UUID,
        method: String,
        params: List<String> = emptyList(),
        invoice: UUID = NULL_UUID,
        transactionId: UUID = UUID.randomUUID(),
    ): Outgoing {
        val w = agentData(agentId, sessionId)
            .uuid(transactionId)
            .str1(method.take(254))
            .uuid(invoice)
            .u8(params.size.coerceAtMost(255))
        for (p in params.take(255)) {
            w.str1(p.take(254))
        }
        return Outgoing(Msg.GenericMessage, w.toByteArray(), true)
    }

    fun avatarPropertiesUpdate(
        agentId: UUID,
        sessionId: UUID,
        imageId: UUID,
        flImageId: UUID = NULL_UUID,
        aboutText: String,
        flAboutText: String = "",
        allowPublish: Boolean = true,
        maturePublish: Boolean = false,
        profileUrl: String = "",
    ): Outgoing = Outgoing(
        Msg.AvatarPropertiesUpdate,
        agentData(agentId, sessionId)
            .uuid(imageId)
            .uuid(flImageId)
            .str2(aboutText.take(4096))
            .str1(flAboutText.take(254))
            .bool(allowPublish)
            .bool(maturePublish)
            .str1(profileUrl.take(254))
            .toByteArray(),
        true,
    )

    fun avatarNotesUpdate(
        agentId: UUID,
        sessionId: UUID,
        targetId: UUID,
        notes: String,
    ): Outgoing = Outgoing(
        Msg.AvatarNotesUpdate,
        agentData(agentId, sessionId)
            .uuid(targetId)
            .str2(notes.take(4096))
            .toByteArray(),
        true,
    )

    fun pickInfoUpdate(
        agentId: UUID,
        sessionId: UUID,
        pickId: UUID,
        creatorId: UUID,
        topPick: Boolean = false,
        parcelId: UUID = NULL_UUID,
        name: String,
        desc: String,
        snapshotId: UUID = NULL_UUID,
        posGlobalX: Double,
        posGlobalY: Double,
        posGlobalZ: Double,
        sortOrder: Int = 0,
        enabled: Boolean = true,
    ): Outgoing = Outgoing(
        Msg.PickInfoUpdate,
        agentData(agentId, sessionId)
            .uuid(pickId)
            .uuid(creatorId)
            .bool(topPick)
            .uuid(parcelId)
            .str1(name.take(254))
            .str2(desc.take(4096))
            .uuid(snapshotId)
            .vec3d(posGlobalX, posGlobalY, posGlobalZ)
            .s32(sortOrder)
            .bool(enabled)
            .toByteArray(),
        true,
    )

    fun pickDelete(agentId: UUID, sessionId: UUID, pickId: UUID): Outgoing = Outgoing(
        Msg.PickDelete,
        agentData(agentId, sessionId).uuid(pickId).toByteArray(),
        true,
    )

    fun classifiedInfoRequest(agentId: UUID, sessionId: UUID, classifiedId: UUID): Outgoing = Outgoing(
        Msg.ClassifiedInfoRequest,
        agentData(agentId, sessionId).uuid(classifiedId).toByteArray(),
        true,
    )

    fun classifiedInfoUpdate(
        agentId: UUID,
        sessionId: UUID,
        classifiedId: UUID,
        category: Long = 1L,
        name: String,
        desc: String,
        parcelId: UUID = NULL_UUID,
        parentEstate: Long = 0L,
        snapshotId: UUID = NULL_UUID,
        posGlobalX: Double,
        posGlobalY: Double,
        posGlobalZ: Double,
        classifiedFlags: Int = 0,
        priceForListing: Int = 50,
    ): Outgoing = Outgoing(
        Msg.ClassifiedInfoUpdate,
        agentData(agentId, sessionId)
            .uuid(classifiedId)
            .u32(category)
            .str1(name.take(254))
            .str2(desc.take(4096))
            .uuid(parcelId)
            .u32(parentEstate)
            .uuid(snapshotId)
            .vec3d(posGlobalX, posGlobalY, posGlobalZ)
            .u8(classifiedFlags and 0xFF)
            .s32(priceForListing)
            .toByteArray(),
        true,
    )

    fun classifiedDelete(agentId: UUID, sessionId: UUID, classifiedId: UUID): Outgoing = Outgoing(
        Msg.ClassifiedDelete,
        agentData(agentId, sessionId).uuid(classifiedId).toByteArray(),
        true,
    )

    fun parcelDeedToGroup(agentId: UUID, sessionId: UUID, groupId: UUID, localId: Int): Outgoing = Outgoing(
        Msg.ParcelDeedToGroup,
        agentData(agentId, sessionId).uuid(groupId).s32(localId).toByteArray(),
        true,
    )

    fun parcelBuy(
        agentId: UUID,
        sessionId: UUID,
        localId: Int,
        price: Int,
        area: Int,
        groupId: UUID = NULL_UUID,
        finalBuy: Boolean = true,
        isGroupOwned: Boolean = false,
        removeContribution: Boolean = false,
    ): Outgoing = Outgoing(
        Msg.ParcelBuy,
        agentData(agentId, sessionId)
            .uuid(groupId)
            .bool(finalBuy)
            .bool(isGroupOwned)
            .bool(removeContribution)
            .s32(localId)
            .s32(area)
            .s32(price)
            .toByteArray(),
        true,
    )

    fun parcelReclaim(agentId: UUID, sessionId: UUID, localId: Int): Outgoing = Outgoing(
        Msg.ParcelReclaim,
        agentData(agentId, sessionId).s32(localId).toByteArray(),
        true,
    )

    fun estateCovenantRequest(agentId: UUID, sessionId: UUID): Outgoing = Outgoing(
        Msg.EstateCovenantRequest,
        agentData(agentId, sessionId).toByteArray(),
        true,
    )

    fun estateOwnerMessage(
        agentId: UUID,
        sessionId: UUID,
        method: String,
        params: List<String> = emptyList(),
        invoice: UUID = NULL_UUID,
        transactionId: UUID = UUID.randomUUID(),
    ): Outgoing {
        val w = agentData(agentId, sessionId)
            .uuid(transactionId)
            .str1(method.take(254))
            .uuid(invoice)
            .u8(params.size.coerceAtMost(255))
        for (p in params.take(255)) {
            w.str1(p.take(254))
        }
        return Outgoing(Msg.EstateOwnerMessage, w.toByteArray(), true)
    }

    // ---- Groups (Active Tag, Profile, Notices, Leave) ----

    fun activateGroup(agentId: UUID, sessionId: UUID, groupId: UUID): Outgoing = Outgoing(
        Msg.ActivateGroup,
        agentData(agentId, sessionId).uuid(groupId).toByteArray(),
        true,
    )

    /**
     * Set whether a group's notices reach us, and whether
     * the group lists in our profile (SetGroupAcceptNotices,
     * Low 370 — ported field-for-field from linkpoint-base,
     * M6 step 64, docs/M6-GROUP-NOTICE-TOGGLE.md): AgentData
     * + the group id + the two bools, reliable. The base's
     * `ViewerSession.setGroupAcceptNotices` sends exactly
     * this.
     */
    fun setGroupAcceptNotices(
        agentId: UUID, sessionId: UUID, groupId: UUID,
        acceptNotices: Boolean, listInProfile: Boolean,
    ): Outgoing = Outgoing(
        Msg.SetGroupAcceptNotices,
        agentData(agentId, sessionId).uuid(groupId)
            .bool(acceptNotices).bool(listInProfile).toByteArray(),
        true,
    )

    fun groupProfileRequest(agentId: UUID, sessionId: UUID, groupId: UUID): Outgoing = Outgoing(
        Msg.GroupProfileRequest,
        agentData(agentId, sessionId).uuid(groupId).toByteArray(),
        true,
    )

    /**
     * Ask for a group's members (GroupMembersRequest, Low
     * 366) — ported from linkpoint-base Dec 7, 2026 (M6
     * step 66, docs/M6-GROUP-MEMBERS.md); the android trunk
     * carries no builder for it. The request id is the
     * caller's fresh UUID, so a reply can be matched to its
     * request — the base sends `Uuid.random()` the same way.
     */
    fun groupMembersRequest(agentId: UUID, sessionId: UUID, groupId: UUID, requestId: UUID): Outgoing = Outgoing(
        Msg.GroupMembersRequest,
        agentData(agentId, sessionId).uuid(groupId).uuid(requestId).toByteArray(),
        true,
    )

    /**
     * Add members to / remove members from roles
     * (GroupRoleChanges, Low 342) — ported from
     * linkpoint-base Dec 7, 2026 (M6 step 72,
     * docs/M6-GROUP-ROLE-ASSIGN.md); the android trunk
     * carries no builder for it. AgentData + GroupData /
     * GroupID + a u8 count + one RoleChange block per
     * change (RoleID + MemberID + Change as a u32 — 0 add,
     * 1 remove, LibreMetaverse's GroupRoleChangeType), the
     * base's builder field-for-field. One change is 85
     * bytes (48 + 1 + 36); the count is a u8, so 1..255
     * changes per message — the shell sends one at a time.
     */
    fun groupRoleChanges(agentId: UUID, sessionId: UUID, groupId: UUID, changes: List<GroupRoleChange>): Outgoing {
        require(changes.size in 1..255) { "1..255 role changes per message" }
        val w = agentData(agentId, sessionId).uuid(groupId).u8(changes.size)
        changes.forEach { w.uuid(it.roleId).uuid(it.memberId).u32(it.changeCode) }
        return Outgoing(Msg.GroupRoleChanges, w.toByteArray(), true)
    }

    /**
     * Create / rename / delete roles (GroupRoleUpdate, Low
     * 378) — ported Dec 7, 2026 (M6 step 73,
     * docs/M6-GROUP-ROLE-EDIT.md); neither the android trunk
     * nor linkpoint-base carries a builder for it. AgentData
     * + GroupData / GroupID + a u8 count + one RoleData block
     * per update (RoleID + Name + Description + Title as
     * Variable 1 strings + Powers as a u64 + UpdateType as a
     * u8), the template's layout field-for-field and
     * Lumiya's pack order. One rename of "Officers" is 88
     * bytes (48 + 1 + 39); one delete is 80 bytes
     * (48 + 1 + 31); the count is a u8, so 1..255 updates per
     * message — the shell sends one at a time.
     */
    fun groupRoleUpdate(agentId: UUID, sessionId: UUID, groupId: UUID, updates: List<GroupRoleUpdate>): Outgoing {
        require(updates.size in 1..255) { "1..255 role updates per message" }
        val w = agentData(agentId, sessionId).uuid(groupId).u8(updates.size)
        updates.forEach {
            w.uuid(it.roleId).str1(it.name).str1(it.description).str1(it.title).u64(it.powers).u8(it.updateType)
        }
        return Outgoing(Msg.GroupRoleUpdate, w.toByteArray(), true)
    }

    /**
     * Ask for a group's roles (GroupRoleDataRequest, Low
     * 371) — ported from linkpoint-base Dec 7, 2026 (M6
     * step 70, docs/M6-GROUP-ROLES.md); the android trunk
     * carries no builder for it. The request id is the
     * caller's fresh UUID, so a reply can be matched to its
     * request — the base sends `Uuid.random()` the same way.
     */
    fun groupRoleDataRequest(agentId: UUID, sessionId: UUID, groupId: UUID, requestId: UUID): Outgoing = Outgoing(
        Msg.GroupRoleDataRequest,
        agentData(agentId, sessionId).uuid(groupId).uuid(requestId).toByteArray(),
        true,
    )

    /**
     * Ask which of a group's titles are ours and which is
     * selected (GroupTitlesRequest, Low 375) — ported from
     * linkpoint-base Dec 8, 2026 (M6 step 134,
     * docs/M6-GROUP-TITLE.md); the android trunk carries
     * no builder for it. The request id is the caller's
     * fresh UUID, so a reply can be matched to its request
     * — the base sends `Uuid.random()` the same way.
     */
    fun groupTitlesRequest(agentId: UUID, sessionId: UUID, groupId: UUID, requestId: UUID): Outgoing = Outgoing(
        Msg.GroupTitlesRequest,
        agentData(agentId, sessionId).uuid(groupId).uuid(requestId).toByteArray(),
        true,
    )

    /**
     * Choose which of our roles' titles we show in a group
     * (GroupTitleUpdate, Low 377) — ported from
     * linkpoint-base Dec 8, 2026 (M6 step 134,
     * docs/M6-GROUP-TITLE.md); the android trunk carries
     * no builder for it. AgentData + the group id + the
     * role whose title shows, reliable. The base's
     * `ViewerSession.setGroupTitleRole` sends exactly this.
     */
    fun groupTitleUpdate(agentId: UUID, sessionId: UUID, groupId: UUID, titleRoleId: UUID): Outgoing = Outgoing(
        Msg.GroupTitleUpdate,
        agentData(agentId, sessionId).uuid(groupId).uuid(titleRoleId).toByteArray(),
        true,
    )

    fun groupNoticesListRequest(agentId: UUID, sessionId: UUID, groupId: UUID): Outgoing = Outgoing(
        Msg.GroupNoticesListRequest,
        agentData(agentId, sessionId).uuid(groupId).toByteArray(),
        true,
    )

    fun groupNoticeRequest(agentId: UUID, sessionId: UUID, noticeId: UUID): Outgoing = Outgoing(
        Msg.GroupNoticeRequest,
        agentData(agentId, sessionId).uuid(noticeId).toByteArray(),
        true,
    )

    /**
     * Eject members from a group (EjectGroupMemberRequest,
     * Low 345) — ported from linkpoint-base Dec 7, 2026 (M6
     * step 69, docs/M6-GROUP-MEMBER-EJECT.md); the android
     * trunk carries no builder for it. AgentData + GroupData
     * / GroupID + EjectData / EjecteeID, the wiki's layout
     * field-for-field; the count is a u8, so 1..255 ejectees
     * per message — the shell ejects one at a time.
     */
    fun ejectGroupMemberRequest(agentId: UUID, sessionId: UUID, groupId: UUID, ejecteeIds: List<UUID>): Outgoing {
        require(ejecteeIds.size in 1..255) { "1..255 ejectees per message" }
        val w = agentData(agentId, sessionId).uuid(groupId).u8(ejecteeIds.size)
        ejecteeIds.forEach { w.uuid(it) }
        return Outgoing(Msg.EjectGroupMemberRequest, w.toByteArray(), true)
    }

    fun leaveGroupRequest(agentId: UUID, sessionId: UUID, groupId: UUID): Outgoing = Outgoing(
        Msg.LeaveGroupRequest,
        agentData(agentId, sessionId).uuid(groupId).toByteArray(),
        true,
    )

    /**
     * Join a group (JoinGroupRequest, Low 343, zerocoded).
     * Ported field-for-field from linkpoint-base Dec 8,
     * 2026 (M6 step 117, docs/M6-GROUP-SEARCH.md): the
     * base's `ViewerSession.joinGroup` sends exactly this
     * — AgentData + GroupData/GroupID, reliable, 48 body
     * bytes — and the grid answers JoinGroupReply (Low
     * 344). The vendored trunk carried neither the 343 id
     * nor a builder, docs/SEAM.md.
     */
    fun joinGroupRequest(agentId: UUID, sessionId: UUID, groupId: UUID): Outgoing = Outgoing(
        Msg.JoinGroupRequest,
        agentData(agentId, sessionId).uuid(groupId).toByteArray(),
        true,
    )

    /**
     * Invite residents into a group, each with a starting
     * role (InviteGroupRequest, Low 349). Ported
     * field-for-field from linkpoint-base Dec 8, 2026 (M6
     * step 151, docs/M6-GROUP-INVITE-SEND.md): the base's
     * `ViewerSession.inviteToGroup` sends exactly this —
     * AgentData + GroupData/GroupID + a u8 count + one
     * InviteeData block (InviteeID + RoleID) per invitee,
     * reliable, 81 body bytes for a single invite — and the
     * grid answers InviteGroupResponse (Low 350). The
     * vendored trunk carried neither the 349 id nor a
     * builder, docs/SEAM.md.
     */
    fun inviteGroupRequest(agentId: UUID, sessionId: UUID, groupId: UUID, invites: List<Pair<UUID, UUID>>): Outgoing {
        require(invites.size in 1..255) { "1..255 invitees per message" }
        val w = agentData(agentId, sessionId).uuid(groupId).u8(invites.size)
        invites.forEach { (invitee, role) -> w.uuid(invitee).uuid(role) }
        return Outgoing(Msg.InviteGroupRequest, w.toByteArray(), true)
    }

    fun logoutRequest(agentId: UUID, sessionId: UUID) =
        Outgoing(Msg.LogoutRequest, agentData(agentId, sessionId).toByteArray(), true)

    fun completePingCheck(pingId: Int) = Outgoing(Msg.CompletePingCheck, WireWriter().u8(pingId).toByteArray(), false)

    fun packetAck(sequences: List<Int>): Outgoing {
        require(sequences.size in 1..255)
        val w = WireWriter().u8(sequences.size)
        sequences.forEach { w.u32(it.toLong() and 0xFFFFFFFFL) }
        return Outgoing(Msg.PacketAck, w.toByteArray(), false)
    }

    /** Decode a received message. Returns null for a start-ping/ack that the circuit handles itself. */
    fun parse(id: Int, body: ByteArray): Incoming = try {
        parseOrThrow(id, body)
    } catch (e: IllegalArgumentException) {
        Incoming.Unhandled(id)
    }

    private fun parseOrThrow(id: Int, body: ByteArray): Incoming {
        val r = WireReader(body)
        return when (id) {
            Msg.ChatFromSimulator -> Incoming.ChatFromSimulator(
                r.str1(), r.uuid(), r.uuid(), r.u8(), r.u8(), r.u8(), r.vec3(), r.str2(),
            )
            Msg.ImprovedInstantMessage -> {
                val sender = r.uuid(); r.uuid() // AgentData: the sender's agent id, then session id
                Incoming.InstantMessage(
                    fromGroup = r.bool(), toAgentId = r.uuid(), regionId = r.run { u32(); uuid() },
                    position = r.vec3(), offline = r.u8(), dialog = r.u8(), sessionId = r.uuid(),
                    timestamp = r.u32(), fromName = r.str1(), message = r.str2(), binaryBucket = r.bin2(),
                    fromAgentId = sender,
                )
            }
            Msg.RegionHandshake -> {
                val flags = r.u32(); val access = r.u8(); val name = r.str1()
                r.uuid(); r.bool()
                val water = r.f32()
                // The terrain block is optional for our purposes: a short message still names the region.
                try {
                    r.f32(); r.uuid()                       // billable factor, cache id
                    repeat(4) { r.uuid() }                  // terrain base textures (unused)
                    val detail = List(4) { r.uuid() }
                    val starts = floatArrayOf(r.f32(), r.f32(), r.f32(), r.f32())
                    val ranges = floatArrayOf(r.f32(), r.f32(), r.f32(), r.f32())
                    Incoming.RegionHandshake(name, access, flags, water, null, detail, starts, ranges)
                } catch (_: IllegalArgumentException) {
                    Incoming.RegionHandshake(name, access, flags, water, null)
                }
            }
            Msg.AgentMovementComplete -> {
                r.uuid(); r.uuid()
                Incoming.AgentMovementComplete(r.vec3(), r.vec3(), r.u64())
            }
            Msg.OnlineNotification, Msg.OfflineNotification -> {
                val n = r.u8()
                Incoming.OnlineStatus(List(n) { r.uuid() }, id == Msg.OnlineNotification)
            }
            Msg.TerminateFriendship -> {
                r.uuid(); r.uuid() // AgentData: our agent id, then our session id
                Incoming.FriendshipTerminated(r.uuid())
            }
            Msg.ChangeUserRights -> {
                // AgentData carries only the granter's id (no
                // session id); then the variable Rights blocks.
                val granter = r.uuid()
                val n = r.u8()
                Incoming.FriendRightsChanged(granter, List(n) { r.uuid() to r.s32() })
            }
            Msg.UUIDNameReply -> {
                val n = r.u8()
                Incoming.UuidNames(List(n) { Triple(r.uuid(), r.str1(), r.str1()) })
            }
            Msg.UUIDGroupNameReply -> {
                val n = r.u8()
                Incoming.UuidGroupNames(List(n) { r.uuid() to r.str1() })
            }
            Msg.AgentGroupDataUpdate -> {
                val agent = r.uuid()
                val n = r.u8()
                val groups = ArrayList<GroupInfo>(n)
                repeat(n) {
                    val gid = r.uuid()
                    r.u64() // GroupPowers
                    val acceptNotices = r.bool()
                    r.uuid() // GroupInsigniaID
                    r.s32() // Contribution
                    val name = r.str1()
                    if (gid != NULL_UUID) groups += GroupInfo(gid, name, acceptNotices)
                }
                Incoming.AgentGroupData(agent, groups)
            }
            Msg.CoarseLocationUpdate -> {
                val n = r.u8()
                val locs = List(n) { intArrayOf(r.u8(), r.u8(), r.u8()) }
                val you = r.s16(); r.s16()
                val count = r.u8()
                Incoming.CoarseLocations(locs, you, List(count) { r.uuid() })
            }
            Msg.MoneyBalanceReply -> {
                r.uuid() // AgentID
                val txId = r.uuid()
                val ok = r.bool(); val bal = r.s32(); r.s32(); r.s32()
                val desc = r.str1()
                if (r.remaining >= 43) {
                    val txType = r.s32()
                    val sourceId = r.uuid()
                    val srcGroup = r.bool() // IsSourceGroup
                    val destId = r.uuid()
                    val dstGroup = r.bool() // IsDestGroup
                    val amt = r.s32()
                    val itemDesc = r.str1()
                    Incoming.MoneyBalance(
                        bal, ok, desc, txId, txType, sourceId, destId, amt, itemDesc,
                        isSourceGroup = srcGroup, isDestGroup = dstGroup,
                    )
                } else {
                    Incoming.MoneyBalance(bal, ok, desc, txId)
                }
            }
            Msg.PayPriceReply -> {
                val objectId = r.uuid()
                val defaultPrice = r.s32()
                val buttonCount = if (r.remaining >= 1) r.u8() else 0
                val buttons = ArrayList<Int>(buttonCount)
                repeat(buttonCount) {
                    if (r.remaining >= 4) buttons += r.s32()
                }
                Incoming.PayPriceReply(objectId, defaultPrice, buttons)
            }
            Msg.ObjectPropertiesFamily -> {
                val reqFlags = r.u32()
                val objectId = r.uuid()
                val ownerId = r.uuid()
                val groupId = r.uuid()
                val baseMask = r.u32()
                val ownerMask = r.u32()
                val groupMask = r.u32()
                val everyoneMask = r.u32()
                val nextOwnerMask = r.u32()
                r.s32() // OwnershipCost
                val saleType = r.u8()
                val salePrice = r.s32()
                r.u32() // Category
                val lastOwnerId = r.uuid()
                val name = r.str1()
                val desc = r.str1()
                Incoming.ObjectPropertiesFamily(
                    requestFlags = reqFlags,
                    objectId = objectId,
                    ownerId = ownerId,
                    groupId = groupId,
                    name = name,
                    description = desc,
                    baseMask = baseMask,
                    ownerMask = ownerMask,
                    groupMask = groupMask,
                    everyoneMask = everyoneMask,
                    nextOwnerMask = nextOwnerMask,
                    saleType = saleType,
                    salePrice = salePrice,
                    lastOwnerId = lastOwnerId,
                )
            }
            Msg.TeleportStart -> Incoming.TeleportStart(r.u32())
            Msg.TeleportProgress -> { r.uuid(); Incoming.TeleportProgress(r.u32(), r.str1()) }
            Msg.TeleportFailed -> { r.uuid(); Incoming.TeleportFailed(r.str1()) }
            Msg.TeleportLocal -> { r.uuid(); r.u32(); Incoming.TeleportLocal(r.vec3(), r.vec3(), r.u32()) }
            Msg.CrossedRegion -> {
                r.uuid(); r.uuid()
                val ip = r.ipv4(); val port = r.port(); val handle = r.u64(); val seed = r.str2()
                val pos = r.vec3(); val lookAt = r.vec3()
                Incoming.CrossedRegion(ip, port, handle, seed, pos, lookAt)
            }
            Msg.SoundTrigger -> Incoming.SoundTrigger(r.uuid(), r.uuid(), r.uuid(), r.uuid(), r.u64(), r.vec3(), r.f32())
            Msg.AttachedSound -> Incoming.AttachedSound(r.uuid(), r.uuid(), r.uuid(), r.f32(), r.u8())
            Msg.AttachedSoundGainChange -> Incoming.AttachedSoundGainChange(r.uuid(), r.f32())
            Msg.PreloadSound -> Incoming.PreloadSound(List(r.u8()) { Triple(r.uuid(), r.uuid(), r.uuid()) })
            Msg.ParcelMediaUpdate -> {
                val url = r.str1(); val id = r.uuid(); val auto = r.u8() != 0
                // The extended block is missing from older simulators.
                if (r.remaining >= 2) Incoming.ParcelMediaUpdate(url, id, auto, r.str1(), r.str1(), r.s32(), r.s32(), r.u8() != 0)
                else Incoming.ParcelMediaUpdate(url, id, auto, "", "", 0, 0, false)
            }
            Msg.ParcelMediaCommandMessage -> Incoming.ParcelMediaCommand(r.u32(), r.u32(), r.f32())
            Msg.ScriptDialog -> {
                // Data block, then the variable Buttons block (one Variable 1 label each).
                val objectId = r.uuid()
                val first = r.str1(); val last = r.str1()
                val objectName = r.str1(); val message = r.str2()
                val channel = r.s32(); val imageId = r.uuid()
                val buttons = List(r.u8()) { r.str1() }
                // Newer templates append an OwnerData block (one owner id per entry, in
                // practice one). Older simulators end after the buttons; both are accepted.
                val ownerId = if (r.remaining > 0) {
                    val n = r.u8()
                    if (n > 0) r.uuid().also { repeat(n - 1) { r.uuid() } } else null
                } else null
                Incoming.ScriptDialog(objectId, first, last, objectName, message, channel, imageId, buttons, ownerId)
            }
            Msg.ScriptQuestion -> Incoming.ScriptQuestion(
                taskId = r.uuid(),
                itemId = r.uuid(),
                objectName = r.str1(),
                objectOwner = r.str1(),
                questions = r.s32(),
            )
            Msg.SimulatorViewerTime -> Incoming.SimulatorViewerTime(
                // Single TimeInfo block, no AgentData (message_template.msg:3440-3453).
                r.u64(), r.u32(), r.u32(), r.vec3(), r.f32(), r.vec3(),
            )
            Msg.MapBlockReply -> {
                r.uuid(); r.u32()
                val n = r.u8()
                Incoming.MapBlocks(List(n) {
                    MapBlockInfo(r.u16(), r.u16(), r.str1(), r.u8(), r.u32(), r.u8(), r.u8(), r.uuid())
                })
            }
            Msg.KickUser -> { r.bytes(6); r.uuid(); r.uuid(); Incoming.KickUser(r.str2()) }
            Msg.AvatarPropertiesReply -> {
                r.uuid(); val avatar = r.uuid()
                val image = r.uuid(); val flImage = r.uuid(); val partner = r.uuid()
                val about = r.str2(); val flAbout = r.str1(); val born = r.str1(); val url = r.str1(); r.bin1()
                Incoming.AvatarProperties(avatar, image, partner, about, born, url, r.u32(), flImage, flAbout)
            }
            Msg.AvatarAppearance -> {
                val avatar = r.uuid()
                val isTrial = r.bool()
                val te = r.bin2()
                val paramCount = r.u8()
                val params = ByteArray(paramCount) { r.u8().toByte() }
                var appVer = 0
                var cofVer = 0
                if (r.remaining > 0) {
                    val dataCount = r.u8()
                    repeat(dataCount) { i ->
                        val v = r.u8(); val c = r.s32(); r.u32()
                        if (i == 0) { appVer = v; cofVer = c }
                    }
                }
                var hover = Vec3.ZERO
                if (r.remaining > 0) {
                    val hoverCount = r.u8()
                    repeat(hoverCount) { i ->
                        val h = r.vec3()
                        if (i == 0) hover = Vec3(h[0], h[1], h[2])
                    }
                }
                Incoming.AvatarAppearance(avatar, isTrial, te, params, appVer, cofVer, hover)
            }
            Msg.AvatarAnimation -> {
                val avatar = r.uuid()
                val n = r.u8()
                val anims = ArrayList<UUID>(n)
                repeat(n) {
                    anims += r.uuid()
                    r.s32() // AnimSequenceID
                }
                Incoming.AvatarAnimation(avatar, anims)
            }
            Msg.AvatarSitResponse -> {
                val targetId = r.uuid()
                val autoPilot = r.bool()
                val sp = r.vec3()
                val sr = r.vec3()
                val eye = r.vec3()
                val at = r.vec3()
                val forceMouselook = r.bool()
                Incoming.AvatarSitResponse(
                    targetId = targetId,
                    autoPilot = autoPilot,
                    sitPosition = Vec3(sp[0], sp[1], sp[2]),
                    sitRotation = Quat.fromPacked(sr[0], sr[1], sr[2]),
                    cameraEyeOffset = Vec3(eye[0], eye[1], eye[2]),
                    cameraAtOffset = Vec3(at[0], at[1], at[2]),
                    forceMouselook = forceMouselook,
                )
            }
            Msg.AgentWearablesUpdate -> {
                val agent = r.uuid(); r.uuid() // AgentData: the agent id, then the session id (not carried)
                val serial = r.u32()
                val wearables = List(r.u8()) { WearableEntry(r.uuid(), r.uuid(), r.u8()) }
                Incoming.AgentWearablesUpdate(agent, serial, wearables)
            }
            Msg.LayerData -> { val t = r.u8(); Incoming.TerrainLayer(t, r.bin2()) }
            Msg.GenericStreamingMessage -> Incoming.GenericStreaming(r.u16(), r.bin2())
            Msg.DirPlacesReply -> {
                r.uuid() // AgentID
                val qCount = r.u8()
                var qid = NULL_UUID
                repeat(qCount) { i -> val id0 = r.uuid(); if (i == 0) qid = id0 }
                val n = r.u8()
                val out = ArrayList<DirPlaceResult>(n)
                // Every hit is carried, the base's way
                // (linkpoint-base reads `List(n) { PlaceHit(...) }`
                // with no skip — M6 step 130,
                // docs/M6-PLACE-BLANK-NAMES.md): a blank-named
                // or null-id place is still a hit the grid
                // answered with, and the shell names it
                // "UNNAMED" / refuses its teleport instead of
                // dropping it silently. The android trunk's
                // decode skipped null-id / blank-name hits, so
                // this file diverges from the trunk pin by that
                // carry until a trunk re-vendor brings it in.
                repeat(n) {
                    val pid = r.uuid()
                    val name = r.str1()
                    val forSale = r.bool()
                    val auction = r.bool()
                    val dwell = r.f32()
                    out += DirPlaceResult(pid, name, forSale, auction, dwell)
                }
                // StatusData is Variable too; the status is block
                // 0's (the viewer reads only it — grids that send
                // one block per hit repeat the value). Absent on a
                // truncated packet — then the status is 0. The
                // base's read, ported field-for-field (M6 step
                // 127, docs/M6-PLACE-STATUS.md).
                val status = if (r.remaining >= 1 && r.u8() > 0) r.s32() else 0
                Incoming.DirPlacesReply(qid, out, status)
            }
            Msg.ParcelInfoReply -> {
                r.uuid() // AgentID
                val parcelId = r.uuid()
                val ownerId = r.uuid()
                val name = r.str1()
                val desc = r.str1()
                val actualArea = r.s32()
                val billableArea = r.s32()
                val flags = r.u8()
                val globalX = r.f32()
                val globalY = r.f32()
                val globalZ = r.f32()
                val simName = r.str1()
                val snapshotId = r.uuid()
                val dwell = r.f32()
                val salePrice = r.s32()
                val auctionId = r.s32()
                Incoming.ParcelInfoReply(
                    parcelId, ownerId, name, desc, actualArea, billableArea, flags,
                    globalX, globalY, globalZ, simName, snapshotId, dwell, salePrice, auctionId,
                )
            }
            Msg.EventInfoReply -> {
                r.uuid() // AgentID
                val eventId = r.u32()
                val creator = r.str1()
                val name = r.str1()
                val category = r.str1()
                val desc = r.str2()
                val date = r.str1()
                val dateUtc = r.u32()
                val duration = r.u32()
                val cover = r.u32()
                val amount = r.u32()
                val simName = r.str1()
                val pos = r.vec3d()
                val eventFlags = r.u32()
                Incoming.EventInfoReply(
                    eventId, creator, name, category, desc, date, dateUtc, duration,
                    cover, amount, simName, pos[0], pos[1], pos[2], eventFlags,
                )
            }
            Msg.DirPeopleReply -> {
                r.uuid() // AgentID
                val qid = r.uuid()
                val n = r.u8()
                val out = ArrayList<DirPeopleResult>(n)
                repeat(n) {
                    val aid = r.uuid()
                    val first = r.str1()
                    val last = r.str1()
                    r.str1() // Group
                    val online = r.bool()
                    r.s32() // Reputation
                    // M6 step 133 (docs/M6-PEOPLE-NULL-ID.md):
                    // the null-id skip is gone — the decode
                    // carries every hit the base's way
                    // (linkpoint-base reads `List(n) {
                    // PeopleHit(...) }` with no skip), so a
                    // hit with no id still stands in the
                    // answer instead of vanishing from it.
                    out += DirPeopleResult(aid, first, last, online)
                }
                Incoming.DirPeopleReply(qid, out)
            }
            Msg.DirEventsReply -> {
                r.uuid() // AgentID
                val qid = r.uuid()
                val n = r.u8()
                val out = ArrayList<DirEventResult>(n)
                repeat(n) {
                    val owner = r.uuid()
                    val name = r.str1()
                    val eventId = r.u32()
                    val date = r.str1()
                    val unixTime = r.u32()
                    val flags = r.u32()
                    // M6 step 131 (docs/M6-EVENT-BLANK-NAMES.md):
                    // the blank-name skip is gone — the decode
                    // carries every hit the base's way
                    // (linkpoint-base reads `List(n) {
                    // EventHit(...) }` with no skip), so a
                    // blank-named event lists under "UNNAMED"
                    // instead of vanishing from the answer.
                    out += DirEventResult(owner, name, eventId, date, unixTime, flags)
                }
                // StatusData is Variable too; the status is block
                // 0's (the viewer reads only it — grids that send
                // one block per hit repeat the value). Absent on a
                // truncated packet — then the status is 0. The
                // base's read, ported field-for-field (M6 step
                // 126, docs/M6-EVENT-STATUS.md).
                val status = if (r.remaining >= 1 && r.u8() > 0) r.s32() else 0
                Incoming.DirEventsReply(qid, out, status)
            }
            Msg.DirGroupsReply -> {
                r.uuid() // AgentID
                val qid = r.uuid()
                val n = r.u8()
                val out = ArrayList<DirGroupResult>(n)
                repeat(n) {
                    val gid = r.uuid()
                    val gname = r.str1()
                    val members = r.s32()
                    val order = r.f32()
                    // M6 step 132 (docs/M6-GROUP-BLANK-NAMES.md):
                    // the null-id / blank-name skip is gone —
                    // the decode carries every hit in the
                    // grid's order, the steps 130/131 carry
                    // rule (linkpoint-base carries no group
                    // directory search to compare against — no
                    // DirGroupsReply decode in base at all — so
                    // the authority is the template's field
                    // order, GroupID / Name / Members /
                    // SearchOrder, which the decode reads whole
                    // per hit). A blank-named group lists under
                    // "UNNAMED" and a null-id one refuses its
                    // join with "NO GROUP ID".
                    out += DirGroupResult(gid, gname, members, order)
                }
                Incoming.DirGroupsReply(qid, out)
            }
            Msg.DirClassifiedReply -> {
                r.uuid() // AgentID
                val qid = r.uuid()
                val n = r.u8()
                val out = ArrayList<DirClassifiedResult>(n)
                repeat(n) {
                    val cid = r.uuid()
                    val name = r.str1()
                    r.u8() // ClassifiedFlags
                    val created = r.u32()
                    val expires = r.u32()
                    val price = r.s32()
                    if (cid != NULL_UUID && name.isNotBlank()) out += DirClassifiedResult(cid, name, created, expires, price)
                }
                Incoming.DirClassifiedReply(qid, out)
            }
            Msg.ParcelAccessListReply -> {
                r.uuid() // AgentID
                r.s32() // SequenceID
                val flags = r.u32()
                val localId = r.s32()
                val n = r.u8()
                val entries = List(n) { ParcelAccessEntry(r.uuid(), r.s32(), r.u32()) }
                Incoming.ParcelAccessListReply(localId, flags, entries)
            }
            Msg.MuteListUpdate -> Incoming.MuteListUpdate(r.uuid(), r.str1())
            Msg.UseCachedMuteList -> Incoming.UseCachedMuteList(r.uuid())
            Msg.GenericMessage -> {
                val aid = r.uuid()
                val sid = r.uuid()
                val tid = r.uuid()
                val method = r.str1()
                val invoice = r.uuid()
                val paramCount = r.u8()
                val params = List(paramCount) { r.str1() }
                Incoming.GenericMessage(aid, sid, tid, method, invoice, params)
            }
            Msg.SendXferPacket -> Incoming.SendXferPacket(r.u64(), r.u32(), r.bin2())
            Msg.AbortXfer -> Incoming.AbortXfer(r.u64(), r.s32())
            Msg.ObjectProperties -> {
                val n = r.u8()
                val items = ArrayList<ObjectInspectInfo>(n)
                repeat(n) {
                    val objectId = r.uuid()
                    val creatorId = r.uuid().takeIf { it != NULL_UUID }
                    val ownerId = r.uuid().takeIf { it != NULL_UUID }
                    val groupId = r.uuid().takeIf { it != NULL_UUID }
                    r.u64() // CreationDate
                    val baseMask = r.u32()
                    val ownerMask = r.u32()
                    val groupMask = r.u32()
                    val everyoneMask = r.u32()
                    val nextOwnerMask = r.u32()
                    r.s32() // OwnershipCost
                    val saleType = r.u8()
                    val salePrice = r.s32()
                    r.u8(); r.u8(); r.u8() // AggregatePerms, AggregatePermTextures, AggregatePermTexturesOwner
                    r.u32() // Category
                    r.s16() // InventorySerial
                    r.uuid(); r.uuid(); r.uuid() // ItemID, FolderID, FromTaskID
                    val lastOwnerId = r.uuid().takeIf { it != NULL_UUID }
                    val name = r.str1()
                    val description = r.str1()
                    val touchName = r.str1()
                    val sitName = r.str1()
                    r.bin1() // TextureID
                    if (objectId != NULL_UUID) {
                        items += ObjectInspectInfo(
                            objectId = objectId,
                            creatorId = creatorId,
                            ownerId = ownerId,
                            groupId = groupId,
                            lastOwnerId = lastOwnerId,
                            baseMask = baseMask,
                            ownerMask = ownerMask,
                            groupMask = groupMask,
                            everyoneMask = everyoneMask,
                            nextOwnerMask = nextOwnerMask,
                            saleType = saleType,
                            salePrice = salePrice,
                            name = name,
                            description = description,
                            touchName = touchName,
                            sitName = sitName,
                        )
                    }
                }
                Incoming.ObjectProperties(items)
            }
            Msg.GroupProfileReply -> {
                r.uuid() // AgentID
                val gid = r.uuid()
                val name = r.str1()
                val charter = r.str2()
                r.bool() // ShowInList
                val memberTitle = r.str1()
                r.u64() // PowersMask
                val insigniaId = r.uuid()
                val founderId = r.uuid()
                val membershipFee = r.s32()
                val openEnrollment = r.bool()
                r.s32() // Money
                val memberCount = r.s32()
                val roleCount = r.s32()
                r.bool() // AllowPublish
                r.bool() // MaturePublish
                if (r.remaining >= 16) r.uuid() // OwnerRole (optional on older OpenSim)
                Incoming.GroupProfileReply(
                    GroupProfile(
                        groupId = gid,
                        name = name,
                        charter = charter,
                        memberTitle = memberTitle,
                        founderId = founderId,
                        insigniaId = insigniaId,
                        membershipFee = membershipFee,
                        openEnrollment = openEnrollment,
                        memberCount = memberCount,
                        roleCount = roleCount,
                    ),
                )
            }
            Msg.GroupMembersReply -> {
                // A group's member list (GroupMembersReply, Low
                // 367) — ported from linkpoint-base Dec 7, 2026
                // (M6 step 66, docs/M6-GROUP-MEMBERS.md); the
                // android trunk parses no inbound
                // GroupMembersReply. The member count is the
                // grid's total; the block carries at most 255
                // members (the count is a u8), so a larger group
                // reads as a partial list — the store keeps the
                // total beside the members, never inventing the
                // rest.
                r.uuid() // AgentData
                val group = r.uuid()
                val request = r.uuid()
                val count = r.s32()
                val members = List(r.u8()) {
                    GroupMember(r.uuid(), r.s32(), r.str1(), r.u64(), r.str1(), r.bool())
                }
                Incoming.GroupMembersData(group, request, count, members)
            }
            Msg.GroupRoleDataReply -> {
                // A group's role list (GroupRoleDataReply, Low
                // 372) — ported from linkpoint-base Dec 7, 2026
                // (M6 step 70, docs/M6-GROUP-ROLES.md); the
                // android trunk parses no inbound
                // GroupRoleDataReply. The role count is the
                // grid's total; the block carries at most 255
                // roles (the count is a u8), so a larger group
                // reads as a partial list — the store keeps the
                // total beside the roles, never inventing the
                // rest.
                r.uuid() // AgentData
                val group = r.uuid()
                val request = r.uuid()
                val count = r.s32()
                val roles = List(r.u8()) {
                    GroupRole(r.uuid(), r.str1(), r.str1(), r.str1(), r.u64(), r.u32().toInt())
                }
                Incoming.GroupRolesData(group, request, count, roles)
            }
            Msg.GroupTitlesReply -> {
                // Our titles in one group (GroupTitlesReply,
                // Low 376) — ported from linkpoint-base Dec 8,
                // 2026 (M6 step 134, docs/M6-GROUP-TITLE.md);
                // the android trunk parses no inbound
                // GroupTitlesReply. One choice per title the
                // wearer holds in the group: the title string,
                // the role it belongs to, and whether it is the
                // title currently shown.
                r.uuid() // AgentData
                val group = r.uuid()
                val request = r.uuid()
                val titles = List(r.u8()) { GroupTitleChoice(r.str1(), r.uuid(), r.bool()) }
                Incoming.GroupTitlesData(group, request, titles)
            }
            Msg.GroupNoticesListReply -> {
                r.uuid() // AgentID
                val gid = r.uuid()
                val n = r.u8()
                val notices = List(n) {
                    GroupNoticeSummary(
                        groupId = gid,
                        noticeId = r.uuid(),
                        timestamp = r.u32(),
                        fromName = r.str2(),
                        subject = r.str2(),
                        hasAttachment = r.bool(),
                        assetType = r.u8(),
                    )
                }
                Incoming.GroupNoticesListReply(gid, notices)
            }
            Msg.EjectGroupMemberReply -> {
                // The grid's answer to an ejection
                // (EjectGroupMemberReply, Low 346) — ported
                // from linkpoint-base Dec 7, 2026 (M6 step
                // 69, docs/M6-GROUP-MEMBER-EJECT.md); the
                // android trunk parses no inbound
                // EjectGroupMemberReply. AgentID, GroupID,
                // success — the reply carries no member id,
                // so the caller matches it to the eject in
                // flight by group.
                r.uuid() // AgentID
                Incoming.GroupMemberEjected(groupId = r.uuid(), success = r.bool())
            }
            Msg.LeaveGroupReply -> {
                r.uuid() // AgentID
                Incoming.LeaveGroupReply(groupId = r.uuid(), success = r.bool())
            }
            Msg.JoinGroupReply -> {
                // The grid's answer to a join (JoinGroupReply,
                // Low 344) — ported from linkpoint-base Dec 8,
                // 2026 (M6 step 117, docs/M6-GROUP-SEARCH.md);
                // the android trunk parses no inbound
                // JoinGroupReply. AgentID, GroupID, success —
                // the reply carries no name, so the caller
                // matches it to the join in flight by group.
                r.uuid() // AgentID
                Incoming.GroupJoined(groupId = r.uuid(), success = r.bool())
            }
            Msg.InviteGroupResponse -> {
                // The grid's answer to an invitation
                // (InviteGroupResponse, Low 350) — ported from
                // linkpoint-base Dec 8, 2026 (M6 step 151,
                // docs/M6-GROUP-INVITE-SEND.md); the android
                // trunk parses no inbound InviteGroupResponse.
                // AgentID, InviteeID, GroupID, RoleID, the
                // membership fee the invitee pays on accepting
                // (s32), the group's member limit (s32) — the
                // caller matches it to the invite in flight by
                // group + invitee.
                val agent = r.uuid(); val invitee = r.uuid(); val group = r.uuid(); val role = r.uuid()
                val fee = r.s32(); val limit = r.s32()
                Incoming.GroupInviteResponse(agent, invitee, group, role, fee, limit)
            }
            Msg.ReplyTaskInventory -> Incoming.ReplyTaskInventory(
                taskId = r.uuid(),
                serial = r.s16(),
                filename = r.str1(),
            )
            Msg.ScriptRunningReply -> Incoming.ScriptRunningReply(
                objectId = r.uuid(),
                itemId = r.uuid(),
                running = r.bool(),
                mono = r.bool(),
            )
            Msg.AvatarNotesReply -> {
                r.uuid() // AgentID
                Incoming.AvatarNotesReply(targetId = r.uuid(), notes = r.str2())
            }
            Msg.AvatarPicksReply -> {
                r.uuid() // AgentID
                val targetId = r.uuid()
                val n = r.u8()
                Incoming.AvatarPicksReply(
                    targetId = targetId,
                    picks = List(n) { AvatarPickSummary(r.uuid(), r.str1()) },
                )
            }
            Msg.PickInfoReply -> {
                r.uuid() // AgentID
                val pickId = r.uuid()
                val creatorId = r.uuid()
                val topPick = r.bool()
                val parcelId = r.uuid()
                val name = r.str1()
                val desc = r.str2()
                val snapshotId = r.uuid()
                val userName = r.str1()
                val originalName = r.str1()
                val simName = r.str1()
                val pos = r.vec3d()
                val sortOrder = r.s32()
                val enabled = r.bool()
                Incoming.PickInfoReply(
                    AvatarPickDetail(
                        pickId = pickId,
                        creatorId = creatorId,
                        topPick = topPick,
                        parcelId = parcelId,
                        name = name,
                        description = desc,
                        snapshotId = snapshotId,
                        userName = userName,
                        originalName = originalName,
                        simName = simName,
                        posGlobalX = pos[0],
                        posGlobalY = pos[1],
                        posGlobalZ = pos[2],
                        sortOrder = sortOrder,
                        enabled = enabled,
                    ),
                )
            }
            Msg.AvatarClassifiedReply -> {
                r.uuid() // AgentID
                val targetId = r.uuid()
                val n = r.u8()
                Incoming.AvatarClassifiedReply(
                    targetId = targetId,
                    classifieds = List(n) { AvatarClassifiedSummary(r.uuid(), r.str1()) },
                )
            }
            Msg.ClassifiedInfoReply -> {
                r.uuid() // AgentID
                val classifiedId = r.uuid()
                val creatorId = r.uuid()
                val creationDate = r.u32()
                val expirationDate = r.u32()
                val category = r.u32().toInt()
                val name = r.str1()
                val desc = r.str2()
                val parcelId = r.uuid()
                val parentEstate = r.u32()
                val snapshotId = r.uuid()
                val simName = r.str1()
                val pos = r.vec3d()
                val parcelName = r.str1()
                val flags = r.u8()
                val priceForListing = r.s32()
                Incoming.ClassifiedInfoReply(
                    AvatarClassifiedDetail(
                        classifiedId = classifiedId,
                        creatorId = creatorId,
                        creationDate = creationDate,
                        expirationDate = expirationDate,
                        category = category,
                        name = name,
                        description = desc,
                        parcelId = parcelId,
                        parentEstate = parentEstate,
                        snapshotId = snapshotId,
                        simName = simName,
                        posGlobalX = pos[0],
                        posGlobalY = pos[1],
                        posGlobalZ = pos[2],
                        parcelName = parcelName,
                        flags = flags,
                        priceForListing = priceForListing,
                    ),
                )
            }
            Msg.EstateCovenantReply -> Incoming.EstateCovenantReply(
                EstateCovenantInfo(
                    covenantId = r.uuid(),
                    timestamp = r.u32(),
                    estateName = r.str1(),
                    estateOwnerId = r.uuid(),
                ),
            )
            Msg.LogoutReply -> Incoming.LogoutReply
            else -> Incoming.Unhandled(id)
        }
    }
}
