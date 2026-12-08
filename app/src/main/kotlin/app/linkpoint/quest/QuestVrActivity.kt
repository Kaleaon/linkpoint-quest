package app.linkpoint.quest

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import app.linkpoint.core.model.CachedMuteList
import app.linkpoint.core.model.DirEventResult
import app.linkpoint.core.model.DirGroupResult
import app.linkpoint.core.model.DirPlaceResult
import app.linkpoint.core.model.GroupRole
import app.linkpoint.core.model.InventoryItem
import app.linkpoint.core.model.MuteCacheStore
import app.linkpoint.core.model.MuteType
import app.linkpoint.core.model.ObjectPayPrice
import app.linkpoint.core.net.ImDialog
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.UrlConnectionHttp
import app.linkpoint.core.tracking.CapabilityState
import app.linkpoint.core.tracking.CaptureToggles
import app.linkpoint.core.tracking.JointId
import app.linkpoint.core.tracking.PoseCalibration
import app.linkpoint.core.tracking.yawOf
import app.linkpoint.core.xr.NoRuntimeXrProbe
import app.linkpoint.core.xr.XrCameraRig
import app.linkpoint.core.xr.XrProbeResult
import app.linkpoint.core.xr.XrRuntimeProbe
import app.linkpoint.core.xr.XrSessionState
import com.google.android.filament.SwapChain
import app.linkpoint.quest.login.CoreLogin
import app.linkpoint.quest.login.CoreLoginResult
import app.linkpoint.quest.login.NotLinkedCoreLogin
import app.linkpoint.quest.login.QuestLoginRequest
import app.linkpoint.quest.login.TrunkCoreLogin
import app.linkpoint.quest.login.loadQuestMfaHash
import app.linkpoint.quest.login.questDeviceId
import app.linkpoint.quest.login.saveQuestMfaHash
import app.linkpoint.quest.login.validateLoginRequest
import app.linkpoint.quest.render.EyeCopyPipeline
import app.linkpoint.quest.render.FilamentEngineFactory
import app.linkpoint.quest.render.FilamentStereoRenderer
import app.linkpoint.quest.render.SyncedWorldScene
import app.linkpoint.quest.xr.CoarseNearby
import app.linkpoint.quest.xr.RadarOfferAction
import app.linkpoint.quest.xr.RadarPanelHit
import app.linkpoint.quest.xr.RadarPanelLayout
import app.linkpoint.quest.xr.RadarPanelState
import app.linkpoint.quest.xr.RadarPlot
import app.linkpoint.quest.xr.RadarRangeMode
import app.linkpoint.quest.xr.RadarRow
import app.linkpoint.quest.xr.ResidentPresence
import app.linkpoint.quest.xr.coarseRadarPlotFor
import app.linkpoint.quest.xr.coarseNearbyFor
import app.linkpoint.quest.xr.radarOfferAction
import app.linkpoint.quest.xr.radarPlotFor
import app.linkpoint.quest.xr.radarRowsFor
import app.linkpoint.quest.xr.renderRadarPanelPixels
import app.linkpoint.quest.render.ZeroCopySession
import app.linkpoint.quest.session.AttachmentFaceTextures
import app.linkpoint.quest.session.BakedTextures
import app.linkpoint.quest.session.RegionChange
import app.linkpoint.quest.session.RegionConnect
import app.linkpoint.quest.session.RegionConnectResult
import app.linkpoint.quest.session.RegionFacts
import app.linkpoint.quest.session.RegionLookup
import app.linkpoint.quest.session.regionChangeStatusText
import app.linkpoint.quest.session.teleportArrivedStatusText
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.WornMeshAttachments
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import app.linkpoint.quest.xr.AndroidQuestProbe
import app.linkpoint.quest.xr.BODY_TRACKING_PERMISSION
import app.linkpoint.quest.xr.CapturePermissions
import app.linkpoint.quest.xr.CaptureSampler
import app.linkpoint.quest.xr.CaptureSettingsItem
import app.linkpoint.quest.xr.CaptureSettingsLayout
import app.linkpoint.quest.xr.CaptureSettingsState
import app.linkpoint.quest.xr.ChatPanelItem
import app.linkpoint.quest.xr.ChatPanelLayout
import app.linkpoint.quest.xr.ChatPanelState
import app.linkpoint.quest.xr.ChatSend
import app.linkpoint.quest.xr.GROUP_PANEL_VISIBLE_SESSIONS
import app.linkpoint.quest.xr.GroupPanelHit
import app.linkpoint.quest.xr.GroupPanelLayout
import app.linkpoint.quest.xr.GroupPanelMode
import app.linkpoint.quest.xr.GroupPanelState
import app.linkpoint.quest.xr.GroupSend
import app.linkpoint.quest.xr.IM_PANEL_VISIBLE_THREADS
import app.linkpoint.quest.xr.ImPanelHit
import app.linkpoint.quest.xr.ImPanelLayout
import app.linkpoint.quest.xr.ImPanelMode
import app.linkpoint.quest.xr.ImPanelState
import app.linkpoint.quest.xr.ImSend
import app.linkpoint.quest.xr.OFFER_PANEL_VISIBLE_OFFERS
import app.linkpoint.quest.xr.OfferDetailHit
import app.linkpoint.quest.xr.OfferDetailLayout
import app.linkpoint.quest.xr.OfferPanelHit
import app.linkpoint.quest.xr.OfferPanelLayout
import app.linkpoint.quest.xr.OfferPanelMode
import app.linkpoint.quest.xr.OfferPanelState
import app.linkpoint.quest.xr.FRIEND_PANEL_VISIBLE_FRIENDS
import app.linkpoint.quest.xr.FriendDetailHit
import app.linkpoint.quest.xr.FriendDetailLayout
import app.linkpoint.quest.xr.FriendPanelHit
import app.linkpoint.quest.xr.FriendPanelLayout
import app.linkpoint.quest.xr.FriendPanelMode
import app.linkpoint.quest.xr.FriendPanelState
import app.linkpoint.quest.xr.ScriptDialogEntry
import app.linkpoint.quest.xr.ScriptDialogPanelHit
import app.linkpoint.quest.xr.ScriptDialogPanelLayout
import app.linkpoint.quest.xr.ScriptDialogPanelState
import app.linkpoint.quest.xr.ScriptQuestionEntry
import app.linkpoint.quest.xr.ScriptQuestionPanelHit
import app.linkpoint.quest.xr.ScriptQuestionPanelLayout
import app.linkpoint.quest.xr.ScriptQuestionPanelState
import app.linkpoint.quest.xr.VrScriptDialogs
import app.linkpoint.quest.xr.VrScriptQuestions
import app.linkpoint.quest.xr.MuteListSeed
import app.linkpoint.quest.xr.MUTE_LIST_PANEL_VISIBLE_ROWS
import app.linkpoint.quest.xr.MuteKind
import app.linkpoint.quest.xr.MutedObjectRow
import app.linkpoint.quest.xr.MuteListDetailHit
import app.linkpoint.quest.xr.MuteListDetailLayout
import app.linkpoint.quest.xr.MuteListPanelHit
import app.linkpoint.quest.xr.MuteListPanelLayout
import app.linkpoint.quest.xr.MuteListPanelMode
import app.linkpoint.quest.xr.MuteListPanelState
import app.linkpoint.quest.xr.VrMute
import app.linkpoint.quest.xr.listedMuteRows
import app.linkpoint.quest.xr.renderMuteListPanelPixels
import app.linkpoint.quest.xr.FRIEND_LIST_PANEL_VISIBLE_ROWS
import app.linkpoint.quest.xr.FriendListPanelHit
import app.linkpoint.quest.xr.FriendListPanelLayout
import app.linkpoint.quest.xr.FriendListPanelState
import app.linkpoint.quest.xr.VrFriends
import app.linkpoint.quest.xr.renderFriendListPanelPixels
import app.linkpoint.quest.xr.FriendRightsDraft
import app.linkpoint.quest.xr.FriendRightsPanelHit
import app.linkpoint.quest.xr.FriendRightsPanelLayout
import app.linkpoint.quest.xr.FriendRightsPanelState
import app.linkpoint.quest.xr.renderFriendRightsPanelPixels
import app.linkpoint.quest.xr.ProfilePanelHit
import app.linkpoint.quest.xr.ProfilePanelLayout
import app.linkpoint.quest.xr.ProfilePanelState
import app.linkpoint.quest.xr.VrBalance
import app.linkpoint.quest.xr.BALANCE_STATUS_ASKING
import app.linkpoint.quest.xr.BALANCE_STATUS_NO_ANSWER
import app.linkpoint.quest.xr.balanceRefreshStatusAfterLanding
import app.linkpoint.quest.xr.balanceRefreshStatusAfterTimeout
import app.linkpoint.quest.xr.PAY_AMOUNT_MAX_LENGTH
import app.linkpoint.quest.xr.PAY_MEMO_MAX_LENGTH
import app.linkpoint.quest.xr.PayNotice
import app.linkpoint.quest.xr.PendingPayment
import app.linkpoint.quest.xr.classifyPayNotice
import app.linkpoint.quest.xr.groupDividendSourceName
import app.linkpoint.quest.xr.objectPaySourceName
import app.linkpoint.quest.xr.payApplyLine
import app.linkpoint.quest.xr.payMemoToSend
import app.linkpoint.quest.xr.payNoticeLine
import app.linkpoint.quest.xr.payRefusal
import app.linkpoint.quest.xr.validatePayAmount
import app.linkpoint.quest.xr.VrProfile
import app.linkpoint.quest.xr.VrProfilePictures
import app.linkpoint.quest.xr.profileEntryOf
import app.linkpoint.quest.xr.profileEditFirstLifeVisible
import app.linkpoint.quest.xr.profileFirstLifeVisible
import app.linkpoint.quest.xr.profilePictureIdFor
import app.linkpoint.quest.xr.profilePublishTogglesVisible
import app.linkpoint.quest.xr.profileRefreshVisible
import app.linkpoint.quest.xr.profileRetryVisible
import app.linkpoint.quest.xr.renderProfilePanelPixels
import app.linkpoint.quest.xr.ObjectInspectEntry
import app.linkpoint.quest.xr.ObjectInspectPanelHit
import app.linkpoint.quest.xr.ObjectInspectPanelLayout
import app.linkpoint.quest.xr.ObjectInspectPanelState
import app.linkpoint.quest.xr.RECORD_STATUS_LOADING
import app.linkpoint.quest.xr.RECORD_STATUS_REFRESHING
import app.linkpoint.quest.xr.recordStatusAfterLanding
import app.linkpoint.quest.xr.BuyNotice
import app.linkpoint.quest.xr.ObjectBuyArm
import app.linkpoint.quest.xr.ObjectBuyTap
import app.linkpoint.quest.xr.PendingBuy
import app.linkpoint.quest.xr.buyNoticeLine
import app.linkpoint.quest.xr.buyRefusal
import app.linkpoint.quest.xr.buyVisible
import app.linkpoint.quest.xr.classifyBuyNotice
import app.linkpoint.quest.xr.validateBuy
import app.linkpoint.quest.xr.recordStatusAfterTimeout
import app.linkpoint.quest.xr.VrObjectInspect
import app.linkpoint.quest.xr.objectInspectEntryOf
import app.linkpoint.quest.xr.renderObjectInspectPanelPixels
import app.linkpoint.quest.xr.ObjectPayNotice
import app.linkpoint.quest.xr.ObjectPayPanelHit
import app.linkpoint.quest.xr.ObjectPayPanelLayout
import app.linkpoint.quest.xr.ObjectPayPanelState
import app.linkpoint.quest.xr.PendingObjectPayment
import app.linkpoint.quest.xr.classifyObjectPayNotice
import app.linkpoint.quest.xr.objectPayAmountToSend
import app.linkpoint.quest.xr.objectPayApplyLine
import app.linkpoint.quest.xr.objectPayNoticeLine
import app.linkpoint.quest.xr.objectPayPriceOf
import app.linkpoint.quest.xr.objectPayRefusal
import app.linkpoint.quest.xr.payObjectVisible
import app.linkpoint.quest.xr.renderObjectPayPanelPixels
import app.linkpoint.quest.xr.validateObjectPay
import app.linkpoint.quest.xr.LURE_MESSAGE_MAX_LENGTH
import app.linkpoint.quest.xr.LURE_OFFER_MESSAGE
import app.linkpoint.quest.xr.LURE_PANEL_VISIBLE_LURES
import app.linkpoint.quest.xr.lureMessageToSend
import app.linkpoint.quest.xr.FRIEND_REQUEST_DEFAULT_MESSAGE
import app.linkpoint.quest.xr.FRIEND_REQUEST_MAX_LENGTH
import app.linkpoint.quest.xr.friendRequestMessageToSend
import app.linkpoint.quest.xr.friendRequestArmedLine
import app.linkpoint.quest.xr.friendRequestSentLine
import app.linkpoint.quest.xr.friendshipAnswerOf
import app.linkpoint.quest.xr.FRIEND_ADD_NAME_MAX_LENGTH
import app.linkpoint.quest.xr.FRIEND_ADD_STATUS_NO_ANSWER
import app.linkpoint.quest.xr.FRIEND_ADD_STATUS_SEARCHING
import app.linkpoint.quest.xr.FriendAddReply
import app.linkpoint.quest.xr.FriendAddSearch
import app.linkpoint.quest.xr.exactPeopleMatch
import app.linkpoint.quest.xr.friendAddCachedId
import app.linkpoint.quest.xr.friendAddNameValid
import app.linkpoint.quest.xr.friendAddTimedOut
import app.linkpoint.quest.xr.LureDetailHit
import app.linkpoint.quest.xr.LureDetailLayout
import app.linkpoint.quest.xr.LurePanelHit
import app.linkpoint.quest.xr.LurePanelLayout
import app.linkpoint.quest.xr.LurePanelMode
import app.linkpoint.quest.xr.LurePanelState
import app.linkpoint.quest.xr.VrLureLog
import app.linkpoint.quest.xr.listedLures
import app.linkpoint.quest.xr.renderTeleportLurePanelPixels
import app.linkpoint.quest.xr.GROUP_INVITE_PANEL_VISIBLE_INVITES
import app.linkpoint.quest.xr.GroupInviteDetailHit
import app.linkpoint.quest.xr.GroupInviteDetailLayout
import app.linkpoint.quest.xr.GroupInvitePanelHit
import app.linkpoint.quest.xr.GroupInvitePanelLayout
import app.linkpoint.quest.xr.GroupInvitePanelMode
import app.linkpoint.quest.xr.GroupInvitePanelState
import app.linkpoint.quest.xr.VrGroupInviteLog
import app.linkpoint.quest.xr.VrGroupProfiles
import app.linkpoint.quest.xr.listedInvites
import app.linkpoint.quest.xr.renderGroupInvitePanelPixels
import app.linkpoint.quest.xr.dialogTextToSend
import app.linkpoint.quest.xr.renderScriptDialogPanelPixels
import app.linkpoint.quest.xr.renderScriptQuestionPanelPixels
import app.linkpoint.quest.xr.INVENTORY_PANEL_VISIBLE_ENTRIES
import app.linkpoint.core.scene.AttachmentPoint
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.AttachmentPickerHit
import app.linkpoint.quest.xr.AttachmentPickerLayout
import app.linkpoint.quest.xr.AttachmentPickerPanelState
import app.linkpoint.quest.xr.AttachmentTap
import app.linkpoint.quest.xr.NOTICE_ATTACH_PICKER_EMPTY_TEXT
import app.linkpoint.quest.xr.NOTICE_ATTACH_PICKER_TITLE
import app.linkpoint.quest.xr.FIRST_LIFE_PICTURE_PICKER_EMPTY_TEXT
import app.linkpoint.quest.xr.FIRST_LIFE_PICTURE_PICKER_TITLE
import app.linkpoint.quest.xr.FirstLifePicturePick
import app.linkpoint.quest.xr.FirstLifePictureTap
import app.linkpoint.quest.xr.PROFILE_PICTURE_PICKER_EMPTY_TEXT
import app.linkpoint.quest.xr.PROFILE_PICTURE_PICKER_TITLE
import app.linkpoint.quest.xr.ProfilePicturePick
import app.linkpoint.quest.xr.ProfilePictureTap
import app.linkpoint.quest.xr.TEXTURES_FOLDER_TYPE
import app.linkpoint.quest.xr.firstLifePictureRows
import app.linkpoint.quest.xr.firstLifePictureTap
import app.linkpoint.quest.xr.profileEditFirstLifePictureVisible
import app.linkpoint.quest.xr.profileEditProfilePictureVisible
import app.linkpoint.quest.xr.profilePictureRows
import app.linkpoint.quest.xr.profilePictureTap
import app.linkpoint.quest.xr.validateClearFirstLifePicture
import app.linkpoint.quest.xr.validateClearProfilePicture
import app.linkpoint.quest.xr.validateFirstLifePicture
import app.linkpoint.quest.xr.validateProfilePicture
import app.linkpoint.quest.xr.NoticeAttachment
import app.linkpoint.quest.xr.attachmentPointDisplayName
import app.linkpoint.quest.xr.attachmentPointPageCount
import app.linkpoint.quest.xr.attachmentPointPageRows
import app.linkpoint.quest.xr.attachmentTap
import app.linkpoint.quest.xr.noticeAttachmentRows
import app.linkpoint.quest.xr.renderAttachmentPickerPixels
import app.linkpoint.quest.xr.DEFAULT_ATTACHMENT_POINT
import app.linkpoint.quest.xr.InventoryEntry
import app.linkpoint.quest.xr.InventoryCopy
import app.linkpoint.quest.xr.InventoryCopyTap
import app.linkpoint.quest.xr.copyFolders
import app.linkpoint.quest.xr.GiveRecipientPanelState
import app.linkpoint.quest.xr.InventoryGive
import app.linkpoint.quest.xr.InventoryGiveTap
import app.linkpoint.quest.xr.giveRecipientPageCount
import app.linkpoint.quest.xr.giveRecipientPageRows
import app.linkpoint.quest.xr.giveRecipients
import app.linkpoint.quest.xr.renderGiveRecipientPanelPixels
import app.linkpoint.quest.xr.InventoryDelete
import app.linkpoint.quest.xr.InventoryDeleteTap
import app.linkpoint.quest.xr.FriendRemove
import app.linkpoint.quest.xr.FriendRemoveTap
import app.linkpoint.quest.xr.GroupLeave
import app.linkpoint.quest.xr.GroupLeaveTap
import app.linkpoint.quest.xr.MemberEject
import app.linkpoint.quest.xr.MemberEjectTap
import app.linkpoint.quest.xr.GroupActivate
import app.linkpoint.quest.xr.GROUP_ACTIVATE_ZERO_UUID
import app.linkpoint.quest.xr.InventoryMove
import app.linkpoint.quest.xr.InventoryMoveTap
import app.linkpoint.quest.xr.InventoryRename
import app.linkpoint.quest.xr.InventoryRenameTap
import app.linkpoint.quest.xr.RENAME_NAME_MAX_LENGTH
import app.linkpoint.quest.xr.RenamePendingKind
import app.linkpoint.quest.xr.validateFolderRename
import app.linkpoint.quest.xr.validateRename
import app.linkpoint.quest.xr.InventoryFolderCreate
import app.linkpoint.quest.xr.NEW_FOLDER_NAME_MAX_LENGTH
import app.linkpoint.quest.xr.validateNewFolderName
import app.linkpoint.core.model.InventoryFolder
import app.linkpoint.core.model.PaymentValidationResult
import app.linkpoint.quest.xr.MoveFolderHit
import app.linkpoint.quest.xr.MoveFolderPanelLayout
import app.linkpoint.quest.xr.MoveFolderPanelState
import app.linkpoint.quest.xr.moveFolderPageCount
import app.linkpoint.quest.xr.moveFolderPageRows
import app.linkpoint.quest.xr.moveFolders
import app.linkpoint.quest.xr.renderMoveFolderPanelPixels
import app.linkpoint.quest.xr.InventoryPanelHit
import app.linkpoint.quest.xr.InventoryPanelLayout
import app.linkpoint.quest.xr.InventoryPanelState
import app.linkpoint.quest.xr.folderTitle
import app.linkpoint.quest.xr.listedEntries
import app.linkpoint.quest.xr.listedFriends
import app.linkpoint.quest.xr.listedOffers
import app.linkpoint.quest.xr.listedSessions
import app.linkpoint.quest.xr.listedThreads
import app.linkpoint.quest.xr.renderInventoryPanelPixels
import app.linkpoint.quest.xr.EYE_TRACKING_PERMISSION
import app.linkpoint.quest.xr.FACE_TRACKING_PERMISSION
import app.linkpoint.quest.xr.FaceSampler
import app.linkpoint.quest.xr.FrameLoop
import app.linkpoint.quest.xr.HAND_TRACKING_PERMISSION
import app.linkpoint.quest.xr.JniXrCopyBridge
import app.linkpoint.quest.xr.JniXrFaceBridge
import app.linkpoint.quest.xr.JniXrFilamentEngineBridge
import app.linkpoint.quest.xr.JniXrFilamentPlatformBridge
import app.linkpoint.quest.xr.JniXrFrameBridge
import app.linkpoint.quest.xr.JniXrLoaderBridge
import app.linkpoint.quest.xr.JniXrQuadBridge
import app.linkpoint.quest.xr.JniXrSampleBridge
import app.linkpoint.quest.xr.JniXrSessionBridge
import app.linkpoint.quest.xr.JniXrSwapchainBridge
import app.linkpoint.quest.xr.LoginFormField
import app.linkpoint.quest.xr.LoginFormHover
import app.linkpoint.quest.xr.LoginFormLayout
import app.linkpoint.quest.xr.LoginFormState
import app.linkpoint.quest.xr.ObjectDragEvent
import app.linkpoint.quest.xr.PanelClick
import app.linkpoint.quest.xr.CHAT_FALLBACK_SENDER
import app.linkpoint.quest.xr.VrChatLog
import app.linkpoint.quest.xr.VrFriendLog
import app.linkpoint.quest.xr.VrGroupLog
import app.linkpoint.quest.xr.VrImLog
import app.linkpoint.quest.xr.VrInventory
import app.linkpoint.quest.xr.VrMembership
import app.linkpoint.quest.xr.MembershipEntry
import app.linkpoint.quest.xr.MembershipDetailHit
import app.linkpoint.quest.xr.MembershipDetailLayout
import app.linkpoint.quest.xr.MembershipPanelHit
import app.linkpoint.quest.xr.MembershipPanelLayout
import app.linkpoint.quest.xr.MembershipPanelMode
import app.linkpoint.quest.xr.MembershipPanelState
import app.linkpoint.quest.xr.MembershipRow
import app.linkpoint.quest.xr.membershipPageCount
import app.linkpoint.quest.xr.membershipPageRows
import app.linkpoint.quest.xr.renderMembershipPanelPixels
import app.linkpoint.quest.xr.GROUP_SEARCH_NAME_MAX_LENGTH
import app.linkpoint.quest.xr.GROUP_SEARCH_STATUS_NO_ANSWER
import app.linkpoint.quest.xr.GROUP_SEARCH_STATUS_SEARCHING
import app.linkpoint.quest.xr.GroupSearchJoin
import app.linkpoint.quest.xr.GroupSearchJoinTap
import app.linkpoint.quest.xr.GroupSearchPanelHit
import app.linkpoint.quest.xr.GroupSearchPanelLayout
import app.linkpoint.quest.xr.GroupSearchPanelState
import app.linkpoint.quest.xr.GroupSearchReply
import app.linkpoint.quest.xr.GroupSearchRow
import app.linkpoint.quest.xr.GroupSearchSearch
import app.linkpoint.quest.xr.groupSearchNameValid
import app.linkpoint.quest.xr.groupSearchPageCount
import app.linkpoint.quest.xr.groupSearchPageRows
import app.linkpoint.quest.xr.groupSearchTimedOut
import app.linkpoint.quest.xr.renderGroupSearchPanelPixels
import app.linkpoint.quest.xr.EVENT_SEARCH_TEXT_MAX_LENGTH
import app.linkpoint.quest.xr.EVENT_SEARCH_STATUS_NO_ANSWER
import app.linkpoint.quest.xr.EVENT_SEARCH_STATUS_SEARCHING
import app.linkpoint.quest.xr.EventSearchDetail
import app.linkpoint.quest.xr.EventSearchPanelHit
import app.linkpoint.quest.xr.EventSearchPanelLayout
import app.linkpoint.quest.xr.EventSearchPanelState
import app.linkpoint.quest.xr.EventSearchReply
import app.linkpoint.quest.xr.EventSearchRow
import app.linkpoint.quest.xr.EventSearchSearch
import app.linkpoint.quest.xr.eventMaturityWord
import app.linkpoint.quest.xr.eventSearchPageCount
import app.linkpoint.quest.xr.eventSearchPageRows
import app.linkpoint.quest.xr.eventSearchTextValid
import app.linkpoint.quest.xr.eventSearchTimedOut
import app.linkpoint.quest.xr.renderEventSearchPanelPixels
import app.linkpoint.quest.xr.PLACE_SEARCH_TEXT_MAX_LENGTH
import app.linkpoint.quest.xr.PLACE_SEARCH_STATUS_NO_ANSWER
import app.linkpoint.quest.xr.PLACE_SEARCH_STATUS_SEARCHING
import app.linkpoint.quest.xr.PLACE_TELEPORT_STATUS_FINDING
import app.linkpoint.quest.xr.PLACE_TELEPORT_STATUS_NO_ANSWER
import app.linkpoint.quest.xr.PLACE_TELEPORT_STATUS_NO_POSITION
import app.linkpoint.quest.xr.PlaceSearchDetail
import app.linkpoint.quest.xr.PlaceSearchPanelHit
import app.linkpoint.quest.xr.PlaceSearchPanelLayout
import app.linkpoint.quest.xr.PlaceSearchPanelState
import app.linkpoint.quest.xr.PlaceSearchReply
import app.linkpoint.quest.xr.PlaceSearchRow
import app.linkpoint.quest.xr.PlaceSearchSearch
import app.linkpoint.quest.xr.PlaceTeleportFetch
import app.linkpoint.quest.xr.placeSearchDetailLines
import app.linkpoint.quest.xr.placeSearchPageCount
import app.linkpoint.quest.xr.placeSearchPageRows
import app.linkpoint.quest.xr.placeSearchRowText
import app.linkpoint.quest.xr.placeSearchTextValid
import app.linkpoint.quest.xr.placeSearchTimedOut
import app.linkpoint.quest.xr.placeTeleportTarget
import app.linkpoint.quest.xr.placeTeleportTimedOut
import app.linkpoint.quest.xr.renderPlaceSearchPanelPixels
import app.linkpoint.quest.xr.GroupMemberRow
import app.linkpoint.quest.xr.GroupMembersDetailHit
import app.linkpoint.quest.xr.GroupMembersDetailLayout
import app.linkpoint.quest.xr.GroupMembersPanelHit
import app.linkpoint.quest.xr.GroupMembersPanelLayout
import app.linkpoint.quest.xr.GroupMembersPanelMode
import app.linkpoint.quest.xr.GroupMembersPanelState
import app.linkpoint.quest.xr.GroupPowerLine
import app.linkpoint.quest.xr.GroupRoleRow
import app.linkpoint.quest.xr.VrGroupMembers
import app.linkpoint.quest.xr.membersPageCount
import app.linkpoint.quest.xr.membersPageRows
import app.linkpoint.quest.xr.renderGroupMembersPanelPixels
import app.linkpoint.quest.xr.GroupRolesDetailHit
import app.linkpoint.quest.xr.GroupRolesDetailLayout
import app.linkpoint.quest.xr.GroupRolesCreateHit
import app.linkpoint.quest.xr.GroupRolesCreateLayout
import app.linkpoint.quest.xr.GroupRolesPanelHit
import app.linkpoint.quest.xr.GroupRolesPanelLayout
import app.linkpoint.quest.xr.GroupRolesPanelMode
import app.linkpoint.quest.xr.GroupRolesPanelState
import app.linkpoint.quest.xr.ROLE_DESCRIPTION_MAX_LENGTH
import app.linkpoint.quest.xr.ROLE_NAME_MAX_LENGTH
import app.linkpoint.quest.xr.ROLE_TITLE_MAX_LENGTH
import app.linkpoint.quest.xr.OWN_PROFILE_ABOUT_MAX_LENGTH
import app.linkpoint.quest.xr.OWN_PROFILE_FIRST_LIFE_ABOUT_MAX_LENGTH
import app.linkpoint.quest.xr.OWN_PROFILE_URL_MAX_LENGTH
import app.linkpoint.quest.xr.validateOwnAbout
import app.linkpoint.quest.xr.validateOwnFirstLifeAbout
import app.linkpoint.quest.xr.validateOwnUrl
import app.linkpoint.quest.xr.allowPublishOf
import app.linkpoint.quest.xr.maturePublishOf
import app.linkpoint.quest.xr.flagsWithAllowPublish
import app.linkpoint.quest.xr.flagsWithMaturePublish
import app.linkpoint.quest.xr.RoleCreatePowers
import app.linkpoint.quest.xr.RoleDelete
import app.linkpoint.quest.xr.RoleDeleteTap
import app.linkpoint.quest.xr.RolePowersDraft
import app.linkpoint.quest.xr.VrGroupRoles
import app.linkpoint.quest.xr.VrRoleAssignments
import app.linkpoint.quest.xr.freshRoleId
import app.linkpoint.quest.xr.groupPowerLines
import app.linkpoint.quest.xr.groupPowerPickLines
import app.linkpoint.quest.xr.groupPowersTitle
import app.linkpoint.quest.xr.isEveryoneRole
import app.linkpoint.quest.xr.powerLinesPageCount
import app.linkpoint.quest.xr.powerLinesPageRows
import app.linkpoint.quest.xr.rolesPageCount
import app.linkpoint.quest.xr.rolesPageRows
import app.linkpoint.quest.xr.validateRoleCreate
import app.linkpoint.quest.xr.validateRoleCreateList
import app.linkpoint.quest.xr.validateRoleDelete
import app.linkpoint.quest.xr.validateRoleDescription
import app.linkpoint.quest.xr.validateRolePowers
import app.linkpoint.quest.xr.validateRoleRename
import app.linkpoint.quest.xr.validateRoleTitle
import app.linkpoint.quest.xr.renderGroupRolesPanelPixels
import app.linkpoint.quest.xr.GROUP_NOTICES_PANEL_VISIBLE_ROWS
import app.linkpoint.quest.xr.GroupNoticesDetailHit
import app.linkpoint.quest.xr.GroupNoticesDetailLayout
import app.linkpoint.quest.xr.GroupNoticesPanelHit
import app.linkpoint.quest.xr.GroupNoticesPanelLayout
import app.linkpoint.quest.xr.GroupNoticesPanelMode
import app.linkpoint.quest.xr.GroupNoticesPanelState
import app.linkpoint.quest.xr.GroupNoticeEntry
import app.linkpoint.quest.xr.GroupNoticeSendHit
import app.linkpoint.quest.xr.GroupNoticeSendLayout
import app.linkpoint.quest.xr.GroupNoticeSendPanelState
import app.linkpoint.quest.xr.VrGroupNotices
import app.linkpoint.quest.xr.noticeAttachmentDestination
import app.linkpoint.quest.xr.noticeAttachmentDisplayName
import app.linkpoint.quest.xr.noticeSendRefusal
import app.linkpoint.quest.xr.noticesPageCount
import app.linkpoint.quest.xr.noticesPageRows
import app.linkpoint.quest.xr.renderGroupNoticesPanelPixels
import app.linkpoint.quest.xr.renderGroupNoticeSendPanelPixels
import app.linkpoint.quest.xr.VrOfferLog
import app.linkpoint.quest.xr.VrOutfit
import app.linkpoint.quest.xr.COF_FOLDER_TYPE
import app.linkpoint.quest.xr.LANDMARKS_FOLDER_TYPE
import app.linkpoint.quest.xr.LANDMARK_NAME_MAX_LENGTH
import app.linkpoint.quest.xr.LandmarkCreate
import app.linkpoint.quest.xr.LandmarkEntry
import app.linkpoint.quest.xr.LandmarkHit
import app.linkpoint.quest.xr.LandmarkPanelLayout
import app.linkpoint.quest.xr.LandmarkPanelState
import app.linkpoint.quest.xr.landmarkPageCount
import app.linkpoint.quest.xr.landmarkPageRows
import app.linkpoint.quest.xr.landmarks
import app.linkpoint.quest.xr.renderLandmarkPanelPixels
import app.linkpoint.quest.xr.validateLandmarkName
import app.linkpoint.quest.xr.TeleportField
import app.linkpoint.quest.xr.TeleportForm
import app.linkpoint.quest.xr.TeleportHistory
import app.linkpoint.quest.xr.TeleportHistoryHit
import app.linkpoint.quest.xr.TeleportHistoryPanelLayout
import app.linkpoint.quest.xr.TeleportHistoryPanelState
import app.linkpoint.quest.xr.TeleportPanelItem
import app.linkpoint.quest.xr.TeleportPanelLayout
import app.linkpoint.quest.xr.TeleportPanelState
import app.linkpoint.quest.xr.isCrossRegion
import app.linkpoint.quest.xr.renderTeleportHistoryPanelPixels
import app.linkpoint.quest.xr.renderTeleportPanelPixels
import app.linkpoint.quest.xr.teleportHistoryPageCount
import app.linkpoint.quest.xr.teleportHistoryPageRows
import app.linkpoint.quest.xr.SitPanelHit
import app.linkpoint.quest.xr.SitPanelLayout
import app.linkpoint.quest.xr.SitPanelState
import app.linkpoint.quest.xr.SitPose
import app.linkpoint.quest.xr.VrSitState
import app.linkpoint.quest.xr.renderSitPanelPixels
import app.linkpoint.quest.xr.animationEntryOf
import app.linkpoint.quest.xr.gestureEntryOf
import app.linkpoint.quest.xr.VrWear
import app.linkpoint.quest.xr.VrWearables
import app.linkpoint.quest.xr.wearableTypeCodeOf
import app.linkpoint.quest.xr.WearKind
import app.linkpoint.quest.xr.wearDisplayName
import app.linkpoint.quest.xr.wearKindOf
import app.linkpoint.quest.xr.VrKeyboard
import app.linkpoint.quest.xr.VrKeyboardEdit
import app.linkpoint.quest.xr.VrKeyboardLayout
import app.linkpoint.quest.xr.VrKeyboardState
import app.linkpoint.quest.xr.VrTyping
import app.linkpoint.quest.xr.TypingSendAction
import app.linkpoint.quest.xr.TypingTarget
import app.linkpoint.quest.xr.VrTypingSend
import app.linkpoint.quest.xr.applyKeyboardEdit
import app.linkpoint.quest.xr.captureUnavailableReason
import app.linkpoint.quest.xr.cursorOf
import app.linkpoint.quest.xr.panelLines
import app.linkpoint.quest.xr.renderCaptureSettingsPixels
import app.linkpoint.quest.xr.renderChatPanelPixels
import app.linkpoint.quest.xr.renderGroupPanelPixels
import app.linkpoint.quest.xr.renderImPanelPixels
import app.linkpoint.quest.xr.renderFriendPanelPixels
import app.linkpoint.quest.xr.renderOfferPanelPixels
import app.linkpoint.quest.xr.renderKeyboardPixels
import app.linkpoint.quest.xr.renderLoginFormPixels
import app.linkpoint.quest.xr.toggleEyeBones
import app.linkpoint.quest.xr.toggleEyeLookAt
import app.linkpoint.quest.xr.toggleFace
import app.linkpoint.quest.xr.valueOf
import app.linkpoint.quest.xr.NativeXrCopy
import app.linkpoint.quest.xr.NativeXrFace
import app.linkpoint.quest.xr.NativeXrFrame
import app.linkpoint.quest.xr.NativeXrFilamentEngine
import app.linkpoint.quest.xr.NativeXrFilamentPlatform
import app.linkpoint.quest.xr.NativeXrProbe
import app.linkpoint.quest.xr.NativeXrQuad
import app.linkpoint.quest.xr.NativeXrSample
import app.linkpoint.quest.xr.NativeXrSession
import app.linkpoint.quest.xr.NativeXrSwapchain
import app.linkpoint.quest.xr.QuadImageSourceAdapter
import app.linkpoint.quest.xr.QuestProbe
import app.linkpoint.quest.xr.QuestVrSession
import app.linkpoint.quest.xr.RigPlacement
import app.linkpoint.quest.xr.StereoFrameDriver
import app.linkpoint.quest.xr.SwapchainEyeImagesAdapter
import app.linkpoint.quest.xr.SwapchainLayout
import app.linkpoint.quest.xr.VrPanelController
import app.linkpoint.quest.xr.VrPanelGeometry
import app.linkpoint.quest.xr.XrFilamentEngineKind
import app.linkpoint.quest.xr.XrFilamentPlatformKind
import app.linkpoint.quest.xr.XrFaceKind
import app.linkpoint.quest.xr.XrQuadKind
import app.linkpoint.quest.xr.XrSampleKind
import app.linkpoint.quest.xr.XrSessionAttachKind
import app.linkpoint.quest.xr.XrSwapchainFacts
import app.linkpoint.quest.xr.XrSwapchainKind

/**
 * M1 VR activity skeleton for linkpoint-quest.
 *
 * What it does today: probes the headset (model + eye-tracking
 * capability as present / absent / permission-denied) and the OpenXR
 * runtime, shows the honest result in a flat panel, and offers the
 * login form, which calls the shared core login flow through
 * [CoreLogin]. With no runtime the panel says so and the flat login
 * stays usable — never a crash, never a fake session (the trunk
 * oracle's probe contract).
 *
 * What it does NOT do yet: the zero-copy path (Filament on the
 * XR session's Vulkan device, replacing the host-staging copy).
 * VR panels for the login form are still flat-only. The frame
 * loop (this M2 step) drives the renderer per frame on its own
 * thread: `xrWaitFrame` / `xrBeginFrame` / `xrLocateViews` /
 * `xrEndFrame` through [FrameLoop], with the copy pipeline
 * landing each eye's pixels into its acquired swapchain image.
 * The session feed (M2) wires a [ViewerSession] from a
 * successful login into the renderer: the scene draws the
 * region's objects from the session's snapshots, and the sky
 * until a snapshot arrives. The region connect (M2) opens the
 * simulator circuit from the login reply's region facts right
 * after login, so the session's store fills with live objects —
 * the handshake (UseCircuitCode → CompleteAgentMovement →
 * AgentMovementComplete) and the heartbeat + watchdog run on the
 * activity's IO scope. Until a real Quest runs it, everything is
 * still UNVERIFIED-ON-DEVICE.
 *
 * The login form calls the real grid login through [TrunkCoreLogin]
 * (vendored trunk `LoginClient.login` over `UrlConnectionHttp`) on a
 * worker thread, with the per-install device id and the shell's own
 * version — see `login/TrunkCoreLogin.kt`.
 *
 * No Compose here on purpose: the skeleton uses only platform views
 * so it verifies with `kotlinc` against `android.jar` on the dev VM
 * (Gradle does not run there).
 */
class QuestVrActivity : Activity() {

    /** The real binding (M1 login step); [NotLinkedCoreLogin] is the stand-in if it is ever unwired. */
    var coreLogin: CoreLogin = NotLinkedCoreLogin

    /**
     * The native OpenXR runtime probe (M1 loader step): one JNI
     * call enumerates extensions + creates an instance for the
     * runtime name. If `libquest_xr.so` is absent the bridge
     * degrades to loader-missing and the session reports
     * NO_RUNTIME honestly — never a crash on load.
     */
    var nativeProbe: NativeXrProbe = NativeXrProbe(
        JniXrLoaderBridge.tryCreate(),
    ) { eyeTrackingPermissionGranted(this) }

    /** The eye-tracking facts come from the one native probe call above. */
    var questProbe: QuestProbe = AndroidQuestProbe(
        extensionPresent = { nativeProbe.eyeTrackingExtensionPresent() },
        permissionGranted = { nativeProbe.eyeTrackingPermissionGranted() },
    )

    /** The native probe is the runtime probe; [NoRuntimeXrProbe] is the fallback if it is ever unwired. */
    var runtimeProbe: XrRuntimeProbe = nativeProbe

    /**
     * The native session attach (M2 attach step): instance + Vulkan
     * + xrCreateSession behind the JNI bridge. If `libquest_xr.so`
     * is absent the bridge degrades to loader-missing and the attach
     * reports it honestly — never a crash on load.
     */
    var nativeSession: NativeXrSession = NativeXrSession(
        JniXrSessionBridge.tryCreate(),
    )

    /**
     * The native swapchains (M2 swapchain step): one swapchain per
     * `PRIMARY_STEREO` view, created between the attach and the
     * begin. If `libquest_xr.so` is absent the bridge degrades to
     * loader-missing and the create reports it honestly — the
     * activity never crashes on load.
     */
    var nativeSwapchain: NativeXrSwapchain = NativeXrSwapchain(
        JniXrSwapchainBridge.tryCreate(),
    )

    /**
     * The native copy (M2 copy step): the Filament read-back bytes
     * into the acquired swapchain images, behind the JNI bridge.
     * If `libquest_xr.so` is absent the bridge degrades to
     * loader-missing and the copy reports it honestly — the
     * activity never crashes on load.
     */
    var nativeCopy: NativeXrCopy = NativeXrCopy(
        JniXrCopyBridge.tryCreate(),
    )

    /**
     * The native frame loop (M2 frame-loop step): `xrWaitFrame` /
     * `xrBeginFrame` / `xrLocateViews` / `xrEndFrame` plus the
     * LOCAL + VIEW reference spaces, behind the JNI bridge. If
     * `libquest_xr.so` is absent the bridge degrades to
     * loader-missing and the loop reports it honestly — the
     * activity never crashes on load.
     */
    var nativeFrame: NativeXrFrame = NativeXrFrame(
        JniXrFrameBridge.tryCreate(),
    )

    /**
     * The native per-frame capture sampling (M3 sampling step):
     * action sets for the eye-gaze pose + Touch controllers, hand
     * trackers, the body tracker. Created best-effort on Enter VR
     * after the frame spaces (a failure never aborts Enter VR —
     * the frame loop renders without a sampler then) and
     * destroyed by the session end. If `libquest_xr.so` is absent
     * the bridge degrades to loader-missing and the create reports
     * it honestly.
     */
    var nativeSample: NativeXrSample = NativeXrSample(
        JniXrSampleBridge.tryCreate(),
    )

    /**
     * The native face tracker (M5 sampling step): one
     * XR_FB_face_tracker2FB, created visual-only. Created
     * best-effort on Enter VR after the capture (a failure never
     * aborts Enter VR — the frame loop renders without a face
     * sampler then) and destroyed by the session end. If
     * `libquest_xr.so` is absent the bridge degrades to
     * loader-missing and the create reports it honestly.
     */
    var nativeFace: NativeXrFace = NativeXrFace(
        JniXrFaceBridge.tryCreate(),
    )

    /**
     * The native Filament Vulkan platform (M2 zero-copy step, part
     * 1): the platform object built on the attached session's Vulkan
     * handles, for the Engine step to render straight into the XR
     * swapchain images. Created best-effort on Enter VR after the
     * swapchains — the copy path still renders if it is unavailable,
     * so a failure never aborts Enter VR — and destroyed on Exit VR
     * before the session ends (it borrows the session's handles).
     * If `libquest_xr.so` is absent the bridge degrades to
     * loader-missing and the create reports it honestly.
     */
    var nativeFilamentPlatform: NativeXrFilamentPlatform = NativeXrFilamentPlatform(
        JniXrFilamentPlatformBridge.tryCreate(),
    )

    /**
     * The native Filament Engine (M2 zero-copy step, part 2): the
     * Engine built on the platform above, for the renderer to draw
     * straight into the XR swapchain images. Created best-effort
     * on Enter VR after the platform — the copy path still renders
     * if it is unavailable, so a failure never aborts Enter VR —
     * and destroyed (through the Java Engine object the renderer
     * owns) on Exit VR before the platform. If `libquest_xr.so`
     * is absent the bridge degrades to loader-missing and the
     * create reports it honestly.
     */
    var nativeFilamentEngine: NativeXrFilamentEngine = NativeXrFilamentEngine(
        JniXrFilamentEngineBridge.tryCreate(),
    )

    /**
     * The native quad-layer swapchain (M2 VR panels step): one
     * swapchain for the login panel, created best-effort on Enter
     * VR after the projection swapchains — the flat login form is
     * still there if it is unavailable, so a failure never aborts
     * Enter VR — and destroyed by the session end. If
     * `libquest_xr.so` is absent the bridge degrades to
     * loader-missing and the create reports it honestly.
     */
    var nativeQuad: NativeXrQuad = NativeXrQuad(
        JniXrQuadBridge.tryCreate(),
    )

    /**
     * The login panel's controller (M2 VR panels step): shown while
     * the login form is up, hidden once logged in. Created on
     * Enter VR when the quad swapchain exists; null when the panel
     * is unavailable. The frame loop reads its visibility (set
     * from the UI thread) and asks it for the per-frame layer.
     */
    var panelController: VrPanelController? = null
        private set

    /**
     * The grid session behind the world feed (M2 session-feed
     * step): created from a successful login, owns the scene
     * store, and hands the renderer its snapshot provider.
     * Null before login; the renderer gets a null provider
     * then and draws the sky.
     */
    var viewerSession: ViewerSession? = null
        private set

    /**
     * The region connection (M2 region-connect step): opened from
     * the login reply's region facts, feeding live simulator
     * messages into [viewerSession]. Null before login; the
     * renderer keeps drawing from the session's snapshots either
     * way (sky until the circuit delivers objects).
     */
    var regionConnect: RegionConnect? = null
        private set

    /**
     * The worn-mesh resolver (M3 mesh-fetch step): the wearer's
     * mesh attachments fetched through the region connect's
     * [MeshFetcher], ticked once per frame by the world scene.
     * Built with the session + region connect at login, null
     * before login; the scene gets a null resolver then and
     * fetches nothing.
     */
    var wornMeshAttachments: WornMeshAttachments? = null
        private set

    /**
     * The baked-texture resolver (M3 baked-textures step): the
     * wearer's four baked appearance textures, fetched through
     * the region connect's [TextureFetcher], ticked once per
     * frame by the world scene. Built with the session +
     * region connect at login, null before login; the scene
     * gets a null resolver then and every face wears the
     * placeholder.
     */
    var bakedTextures: BakedTextures? = null
        private set

    /**
     * The attachment-face-texture resolver (M3
     * attachment-face-textures step): the wearer's worn-mesh
     * attachment face textures, fetched through the region
     * connect's [TextureFetcher], ticked once per frame by
     * the world scene. Built with the session + region
     * connect at login, null before login; the scene gets a
     * null resolver then and every attachment face wears the
     * placeholder.
     */
    var attachmentFaceTextures: AttachmentFaceTextures? = null
        private set

    /**
     * The live login form's snapshot for the VR panel (M4 step
     * 4): the panel shows the form's pixels, so the flat form's
     * state is snapshotted here on the UI thread (text watchers
     * + checkbox listeners + login state) and rendered into the
     * quad swapchain image once per frame. Volatile: the frame
     * loop thread reads it (the pixels provider) while the UI
     * thread writes it; the loop thread also writes the focus
     * (a click's field) so the next frame's pixels show the
     * focus ring at once, and the UI thread overwrites it
     * consistently when it refreshes. The password rides the
     * snapshot only as a length — the rasterizer draws squares,
     * never the text.
     */
    @Volatile
    var formSnapshot: LoginFormState = LoginFormState()
        private set

    /** Whether a login attempt is in flight (M4 step 4) — the panel button shows LOGGING IN and clicks on it are ignored. Volatile: the frame loop thread reads it (the panel-click guard) while the UI thread writes it. */
    @Volatile
    private var loggingIn: Boolean = false

    /** Whether the login status line is an error (M4 step 4) — the panel draws it red. */
    private var formStatusError: Boolean = false

    /**
     * The last form pixels rendered for the panel + the state
     * they were rendered from (M4 step 4) — loop-thread only:
     * the pixels provider reads them, so a static form costs no
     * re-render (a 1024×512 RGBA frame is 2 MB of writes).
     */
    private var lastFormPixels: ByteArray? = null
    private var lastFormPixelsState: LoginFormState? = null

    /**
     * The VR keyboard (M4 step 5): the text field the keyboard
     * is typing into, or null when the panel shows the form.
     * Volatile: the frame loop thread reads it (the pixels
     * provider) while the UI thread writes it; the loop thread
     * also writes it (a click's field) so the next frame's
     * pixels show the keyboard at once, and the UI thread
     * overwrites it consistently when it refreshes. The
     * keyboard's own state machine ([keyboard]) is stepped on
     * the loop thread (panel clicks) and read on the loop
     * thread (the pixels provider) — the same thread, so no
     * cross-thread write races it.
     */
    @Volatile
    var keyboardField: LoginFormField? = null
        private set

    /** The keyboard's shift + symbols-page state (M4 steps 5–6) — loop-thread only, like the field above. */
    private val keyboard = VrKeyboard()

    /**
     * The last keyboard pixels rendered for the panel + the
     * state they were rendered from (M4 step 5) — loop-thread
     * only, the keyboard half of the form's cache above.
     */
    private var lastKeyboardPixels: ByteArray? = null
    private var lastKeyboardState: VrKeyboardState? = null

    /**
     * The wearer's stored capture toggles (M5 step 4): loaded
     * from SharedPreferences at startup, flipped from the
     * capture view, persisted on every flip. Volatile: the frame
     * loop reads them (through the effective-toggles provider)
     * while the UI / loop thread writes them. Default all off —
     * the proposed default (EYE-TRACKING.md open question #1,
     * Joe to confirm). Only booleans are stored — no gaze or
     * face data ever leaves the frame that produced it.
     */
    @Volatile
    private var captureToggles: CaptureToggles = CaptureToggles.DEFAULT

    /**
     * The current pose calibration (docs/M3-CALIBRATION.md): the
     * yaw offset that re-bases the grid-facing body yaw onto the
     * wearer's facing at the moment they tapped CALIBRATE on the
     * capture-settings view. NONE until then. Volatile: the
     * region connect's IO scope reads it (through the
     * calibration source) while the loop thread writes it (a
     * panel click). Cleared on Exit VR — the calibration belongs
     * to one VR session, and the LOCAL origin is re-established
     * each time VR starts. Never persisted: a stored offset would
     * outlive the play space it was measured against.
     */
    @Volatile
    var poseCalibration: PoseCalibration = PoseCalibration.NONE
        private set

    /**
     * Whether the panel shows the capture-settings view instead
     * of the form (M5 step 4). Volatile: the frame loop thread
     * reads it (the pixels provider) while the UI thread writes
     * it; the loop thread also writes it (a click's item) so the
     * next frame's pixels switch at once, and the UI thread
     * overwrites it consistently when it refreshes. The capture
     * view's own state (the toggles) is stepped on the loop
     * thread (panel clicks) and read on the loop thread (the
     * pixels provider) — the same thread, so no cross-thread
     * write races it.
     */
    @Volatile
    var captureOpen: Boolean = false
        private set

    /** The capture view's status line (M5 step 4) — loop-thread only, like the view flag above. */
    private var captureStatus: String = ""
    private var captureStatusError: Boolean = false

    /**
     * The last presence the world scene reported (M5 social,
     * docs/M5-SOCIAL.md) — the residents in range, for the flat
     * status line. Volatile: the render thread writes it (the
     * scene's presence listener) while the UI thread reads it.
     * Null before the first report (no session yet).
     */
    @Volatile
    private var lastPresence: ResidentPresence? = null

    /**
     * The in-world chat log (M6 chat, step 1 — docs/M6-CHAT.md):
     * every ChatFromSimulator line the region connect delivers,
     * in arrival order. Volatile: the region scope writes it
     * (the onChat listener) while the UI thread reads it (the
     * status line). The log is an immutable value, so one
     * volatile write swaps the whole log — no torn reads. A
     * fresh login starts a fresh log (a new region is a new
     * conversation); a disconnect clears it with the session.
     */
    @Volatile
    private var chatLog: VrChatLog = VrChatLog.EMPTY

    /**
     * The instant-message log (M6 chat, step 3 —
     * docs/M6-CHAT.md): one thread per correspondent, fed by
     * the region connect's onInstantMessage listener. Volatile,
     * like chatLog: the region scope writes it while the UI
     * thread reads it (the status line), and the log is an
     * immutable value, so one volatile write swaps the whole
     * log — no torn reads. A fresh login starts a fresh log (a
     * new region is a new conversation); a disconnect clears it
     * with the session.
     */
    @Volatile
    private var imLog: VrImLog = VrImLog.EMPTY

    /**
     * The outbound typing episode (M6, step 78 —
     * docs/M6-TYPING-SEND.md): which conversation — if any
     * — a typing start is currently out for, so the peer
     * (or the group session's members) see us typing
     * while the VR keyboard is open on an IM or group
     * composer. Loop-thread state only: the keyboard opens
     * and closes on the loop thread, and the value is
     * immutable, so one write swaps the whole episode —
     * no torn reads. A fresh login starts with nothing
     * started (a new region is a new conversation).
     */
    private var typingSend: VrTypingSend = VrTypingSend.EMPTY

    /**
     * The friends list (M6 friends list, step 39 —
     * docs/M6-FRIENDS-LIST.md): one entry per buddy from the
     * login reply, fed by the region connect's
     * onOnlineStatus listener (OnlineNotification /
     * OfflineNotification). Volatile, like imLog: the region
     * scope writes it while the UI thread reads it (the
     * status line) and the loop thread reads it (the pixels
     * provider), and the list is an immutable value, so one
     * volatile write swaps the whole list — no torn reads. A
     * fresh login starts a fresh list (a new account is a new
     * friends list); a disconnect clears it with the session.
     */
    @Volatile
    private var friends: VrFriends = VrFriends.EMPTY

    /**
     * The latest "removed you" notice (M6 step 50 —
     * docs/M6-FRIENDS-LIST.md): the display name of the last
     * friend who ended the friendship with us, from the
     * region connect's onFriendshipTerminated listener
     * (TerminateFriendship, Low 300) — "Resident" while the
     * name is unresolved, never a UUID — or "" before the
     * first one arrives. Volatile, like [friends]: the region
     * scope writes it while the UI thread reads it (the flat
     * status line), and a fresh login clears it with the
     * session.
     */
    @Volatile
    private var friendRemovedNotice: String = ""

    /**
     * " — Pyn accepted your friend request" (or "— Pyn
     * declined your friend request") while any resident has
     * answered a friendship offer we sent (M6 step 80) — the
     * grid's dialog-39/40 answer, in VR words. Volatile, like
     * [friendRemovedNotice]: the region scope writes it while
     * the UI thread reads it (the flat status line), and a
     * fresh login clears it with the session.
     */
    @Volatile
    private var friendAnswerNotice: String = ""

    /**
     * The profiles this login (M6 profile view, step 46 —
     * docs/M6-PROFILE.md): one entry per resident whose
     * profile the grid sent, fed by the region connect's
     * onProfile listener (AvatarPropertiesReply). Volatile,
     * like imLog: the region scope writes it while the loop
     * thread reads it (the pixels provider) and the loop
     * thread writes it too (opening a profile marks it
     * loading), and the cache is an immutable value, so one
     * volatile write swaps the whole cache — no torn reads. A
     * fresh login starts an empty cache (a new account is a
     * new set of profiles); a disconnect clears it with the
     * session.
     */
    @Volatile
    private var profiles: VrProfile = VrProfile.EMPTY

    /**
     * The profile pictures this login (M6 profile picture,
     * step 96 — docs/M6-PROFILE-PICTURE.md): the decoded
     * picture per picture asset id, fed by the pixels
     * provider's fetch tick over the region connect's
     * texture fetcher. Volatile, like profiles: the loop
     * thread writes it (a fetch landing) while the loop
     * thread reads it (the same provider, building the panel
     * state), and the cache is an immutable value, so one
     * volatile write swaps the whole cache — no torn reads.
     * A fresh login starts an empty cache (a new account is a
     * new set of pictures); a disconnect clears it with the
     * session.
     */
    @Volatile
    private var profilePictures: VrProfilePictures = VrProfilePictures.EMPTY

    /**
     * Whether the open profile shows its first-life tab (M6
     * step 97 — docs/M6-PROFILE-FIRST-LIFE.md): the picture
     * box carries the resident's first-life picture and the
     * ABOUT block their first-life about text while it
     * stands. Loop thread only — the pixels provider reads
     * it and the click dispatch writes it — and it resets
     * whenever the profile closes or a fresh login starts,
     * so a reopened profile always opens on the profile tab.
     */
    private var profileShowFirstLife: Boolean = false

    /**
     * The inspected objects this login (M6 object inspector,
     * step 81 — docs/M6-OBJECT-INSPECT.md): the properties the
     * grid sent, by object id, fed by the region connect's
     * onObjectPropertiesFamily listener. Volatile, like
     * profiles: the region scope writes it while the loop
     * thread reads it (the pixels provider) and the loop
     * thread writes it too (opening an inspector marks it
     * loading), and the cache is an immutable value, so one
     * volatile write swaps the whole cache — no torn reads. A
     * fresh login starts an empty cache (a new account is a
     * new set of properties); a disconnect clears it with the
     * session.
     */
    @Volatile
    private var objectInspect: VrObjectInspect = VrObjectInspect.EMPTY

    /**
     * The wearer's L$ balance (M6 balance, step 48 —
     * docs/M6-BALANCE.md): the balance the grid last reported,
     * fed by the region connect's onMoneyBalance listener
     * (MoneyBalanceReply). Volatile, like profiles: the region
     * scope writes it while the loop thread reads it (the
     * status line), and the record is an immutable value, so
     * one volatile write swaps the whole balance — no torn
     * reads. A fresh login starts unknown again (a new account
     * is a new balance); a disconnect clears it with the
     * session.
     */
    @Volatile
    private var balance: VrBalance = VrBalance.EMPTY

    /**
     * When the manual balance refresh went out (M6 step 106 —
     * docs/M6-BALANCE-REFRESH.md), or 0 when none is out: the
     * clock the frame tick ages out (past 30 s the chat view's
     * status line reads "NO ANSWER") and the MoneyBalanceReply
     * listener clears when a successful reply lands. Volatile,
     * like balance: the loop thread writes it (the BALANCE tap)
     * and the region scope reads it (the listener, through the
     * UI-thread post), and the frame tick reads it on the loop
     * thread. A fresh login clears it with the balance — a new
     * account never inherits the old one's outstanding refresh.
     */
    @Volatile
    private var balanceRequestedAtMs: Long = 0

    /**
     * The one payment in flight (M6 pay, step 49 —
     * docs/M6-PAY.md): the destination + amount the
     * MoneyBalanceReply's TransactionInfo block must match
     * before the wearer is told the gift landed. Volatile,
     * like balance: the loop thread writes it (the PAY tap
     * that sends) and the region scope reads it (the
     * onMoneyBalance listener that classifies the reply),
     * one volatile write swapping the whole record. A
     * fresh login clears it — a new account never confirms
     * the old one's payment.
     */
    @Volatile
    private var pendingPayment: PendingPayment? = null

    /**
     * The last classified payment notice (M6 pay, step 49):
     * the confirmation of our own gift, a failed gift, or
     * a payment someone sent us — the flat status line
     * composes its text from this at render time, so the
     * name resolves live from the display-name cache
     * (the lure line's discipline). Volatile, like the
     * pending payment: the region scope writes it (the
     * onMoneyBalance listener), the loop thread reads it
     * (the status line). Other (no notice) is the empty
     * state — the line reads "" and the balance line
     * stands alone. A fresh login clears it.
     */
    @Volatile
    private var paymentNotice: PayNotice = PayNotice.Other

    /**
     * The one purchase in flight (M6 object buy, step 95 —
     * docs/M6-OBJECT-BUY.md): the object + owner + price +
     * name the MoneyBalanceReply's TransactionInfo block must
     * match (type OBJECT_SALE 5000, source ourselves,
     * destination the owner) before the wearer is told the
     * purchase landed. Volatile, like the pending payment:
     * the loop thread writes it (the BUY tap that sends) and
     * the region scope reads it (the onMoneyBalance listener
     * that classifies the reply), one volatile write swapping
     * the whole record. A fresh login clears it — a new
     * account never confirms the old one's purchase. A buy
     * in flight does not block a gift (and a gift in flight
     * does not block a buy): the two matches key on
     * different types (5000 vs 5001), so they cannot confuse
     * each other.
     */
    @Volatile
    private var pendingBuy: PendingBuy? = null

    /**
     * The last classified purchase notice (M6 object buy,
     * step 95): the confirmation of our own purchase, or a
     * failed one — the flat status line composes its text
     * from this at render time (the pay notice's
     * discipline). Volatile, like the pending buy: the
     * region scope writes it (the onMoneyBalance listener),
     * the loop thread reads it (the status line). Other (no
     * notice) is the empty state — the line reads "" and the
     * pay line stands alone. A fresh login clears it.
     */
    @Volatile
    private var buyNotice: BuyNotice = BuyNotice.Other

    /**
     * The one object payment in flight (M6 object pay, step 109 —
     * docs/M6-OBJECT-PAY.md): the object + amount + name the
     * MoneyBalanceReply's TransactionInfo block must match
     * (type TRANS_PAY_OBJECT 5008, source ourselves,
     * destination the object id) before the wearer is told
     * the payment landed. Volatile, like the pending buy:
     * the loop thread writes it (the SEND tap that sends)
     * and the region scope reads it (the onMoneyBalance
     * listener that classifies the reply), one volatile
     * write swapping the whole record. A fresh login clears
     * it — a new account never confirms the old one's
     * payment. An object payment in flight does not block
     * a gift or a buy (and neither blocks it): the three
     * matches key on different types (5008 vs 5001 vs
     * 5000), so they cannot confuse each other.
     */
    @Volatile
    private var pendingObjectPayment: PendingObjectPayment? = null

    /**
     * The last classified object-pay notice (M6 object pay,
     * step 109): the confirmation of our own object payment,
     * or a failed one — the flat status line composes its
     * text from this at render time (the pay notice's
     * discipline). Volatile, like the pending object
     * payment: the region scope writes it (the
     * onMoneyBalance listener), the loop thread reads it
     * (the status line). Other (no notice) is the empty
     * state — the line reads "" and the pay line stands
     * alone. A fresh login clears it.
     */
    @Volatile
    private var objectPayNotice: ObjectPayNotice = ObjectPayNotice.Other

    /**
     * The buy arm on the object inspector (M6 object buy,
     * step 95): whether BUY is latched and which object id
     * + price is waiting for its confirming second tap.
     * Loop-thread only, like the inspector flags: the first
     * BUY tap arms it, the second confirms and sends. BACK,
     * REFRESH, closing the inspector, opening another
     * object, or a fresh login disarm it — a refresh re-asks
     * the listing, so an armed confirm must not outlive the
     * listing it was armed on.
     */
    private var buyArm: ObjectBuyArm = ObjectBuyArm.EMPTY

    /**
     * The pay arm on the profile view (M6 pay, step 49):
     * whether PAY is latched and the amount draft the VR
     * keyboard types. Loop-thread only, like the profile
     * view flags: the first PAY tap latches the arm and
     * opens the keyboard on PAY_AMOUNT; DONE returns with
     * the draft standing; the second PAY tap sends the
     * gift. Closing the profile (BACK, or the chat panel)
     * disarms it and clears the draft, so a standing draft
     * can never fire later by surprise; a fresh login
     * clears it too; Exit VR clears it too (M6 step 113).
     *
     * Step 107 (docs/M6-PAY-MEMO.md) adds the memo the
     * gift carries: DONE on the amount no longer returns
     * to the profile view — the keyboard chains to
     * PAY_MEMO, and DONE there returns with the payment to
     * apply (amount + memo when one was typed). The memo
     * draft is separate state from the amount draft, so a
     * memo typed after an amount starts empty.
     */
    private var payArmed: Boolean = false
    private var payDraft: String = ""
    private var payCursor: Int = 0
    private var payMemoDraft: String = ""
    private var payMemoCursor: Int = 0

    /**
     * The lure arm on the profile view (M6 lure, step 79):
     * whether OFFER TELEPORT is latched and the message draft
     * the VR keyboard types. Loop-thread only, like the pay
     * arm: the first OFFER TELEPORT tap latches the arm and
     * opens the keyboard on LURE_MESSAGE, prefilled with the
     * flat viewer's "Join me"; DONE returns with the draft
     * standing; the second tap sends the offer with the draft
     * (a blank draft sends "Join me"). Closing the profile
     * (BACK, or the chat panel) disarms it and clears the
     * draft, so a standing draft can never fire later by
     * surprise; a fresh login clears it too; Exit VR clears
     * it too (M6 step 113). The arm is
     * shared with the radar (M6 step 112): `lureTarget` is
     * the resident the latched offer goes to, `lureTargetName`
     * the name the radar's status line reads back (the
     * profile view already names its peer, so it never reads
     * the name), and `lureFromRadar` says which view's status
     * line the DONE and send narrate on — the arm latches
     * from one view at a time, and opening the other view
     * disarms it first, so the two can never share a draft.
     */
    private var lureArmed: Boolean = false
    private var lureDraft: String = ""
    private var lureCursor: Int = 0
    private var lureTarget: UUID? = null
    private var lureTargetName: String = ""
    private var lureFromRadar: Boolean = false

    /**
     * The friend-request arm on the profile view (M6 friend
     * offer, step 80): whether ADD FRIEND is latched and the
     * message draft the VR keyboard types. Loop-thread only,
     * like the lure arm: the first ADD FRIEND tap latches the
     * arm and opens the keyboard on FRIEND_MESSAGE, prefilled
     * with the flat viewer's "Would you like to be my
     * friend?"; DONE returns with the draft standing; the
     * second tap sends the offer with the draft (a blank
     * draft sends the default). Closing the profile (BACK, or
     * the chat panel) disarms it and clears the draft, so a
     * standing draft can never fire later by surprise; a
     * fresh login clears it too; Exit VR clears it too
     * (M6 step 113).
     */
    private var friendRequestArmed: Boolean = false
    private var friendRequestDraft: String = ""
    private var friendRequestCursor: Int = 0

    /**
     * The friend-add-by-name flow on the friends list (M6
     * step 104 — docs/M6-FRIEND-ADD-BY-NAME.md): whether ADD
     * is latched and the name draft the VR keyboard types,
     * plus the search in flight and the reply it stashed.
     * Loop-thread only, like the friend-request arm — except
     * the search and the reply, which are @Volatile: the
     * region scope clears the search when the reply lands
     * and stashes the resolved reply, while the loop thread
     * writes the search when it goes out and applies the
     * reply (and ages the search out) on the frame tick, so
     * one write swaps the whole value — no torn reads. The
     * first ADD tap latches the arm and opens the keyboard
     * on FRIEND_ADD_NAME for the name (the draft starts
     * blank); DONE returns with the draft standing; the
     * second ADD tap resolves the name — from the
     * display-name cache at once, or over a people-directory
     * search — and offers with the flat viewer's default
     * message. Closing the friends list (BACK, or the chat
     * panel) disarms it and clears the draft, the search
     * and the reply, so a standing name can never fire
     * later by surprise; a fresh login clears it too.
     */
    private var friendAddArmed: Boolean = false
    private var friendAddDraft: String = ""
    private var friendAddCursor: Int = 0
    @Volatile
    private var friendAddSearch: FriendAddSearch? = null
    @Volatile
    private var friendAddReply: FriendAddReply? = null

    /**
     * The group-search flow on the membership list (M6
     * step 117 — docs/M6-GROUP-SEARCH.md): whether SEARCH
     * is latched and the name draft the VR keyboard types,
     * plus the search in flight, the reply it stashed, and
     * the join state. Loop-thread only, like the
     * friend-add arm — except the search, the reply and the
     * open flag, which are @Volatile: the region scope
     * clears the search when the reply lands and stashes
     * the resolved reply, while the loop thread writes the
     * search when it goes out and applies the reply (and
     * ages the search out) on the frame tick, so one write
     * swaps the whole value — no torn reads. The first
     * SEARCH tap latches the arm and opens the keyboard on
     * GROUP_SEARCH_NAME for the name (the draft starts
     * blank); DONE returns with the draft standing; the
     * second SEARCH tap sends the group-directory search.
     * A result-row tap arms the join for that group (a
     * second tap on the same row sends the
     * JoinGroupRequest); a tap on another row re-arms
     * there; a tap on a group the wearer is already in
     * refuses "ALREADY A MEMBER" and arms nothing. The
     * join in flight is the group id and its name — the
     * name is cached here because the reply carries no
     * name, and only it lets the status name the group.
     * Closing the membership list (BACK, or the chat panel)
     * closes the search view and clears the draft, the
     * search, the reply and the join arm, so a standing
     * name or a standing arm can never fire later by
     * surprise; a fresh login clears it too.
     */
    private var groupSearchArmed: Boolean = false
    private var groupSearchDraft: String = ""
    private var groupSearchCursor: Int = 0
    @Volatile
    private var groupSearchSearch: GroupSearchSearch? = null
    @Volatile
    private var groupSearchReply: GroupSearchReply? = null
    @Volatile
    private var groupSearchOpen: Boolean = false
    private var groupSearchResults: List<DirGroupResult> = emptyList()
    private var groupSearchPage: Int = 0
    private var groupSearchStatus: String = ""
    private var groupSearchStatusError: Boolean = false
    private var groupSearchJoin: GroupSearchJoin = GroupSearchJoin()
    private var joiningGroupId: UUID? = null
    private var joiningGroupName: String = ""

    /** The last search-view pixels and the last panel state rendered from them. */
    private var lastGroupSearchPixels: ByteArray? = null
    private var lastGroupSearchState: GroupSearchPanelState? = null

    /**
     * The event-search flow on the teleport view (M6
     * step 118 — docs/M6-EVENT-SEARCH.md): whether EVENTS
     * is latched and the text draft the VR keyboard types,
     * plus the search in flight, the reply it stashed, and
     * the open detail. Loop-thread only, like the
     * group-search arm — except the search, the reply and
     * the open flag, which are @Volatile: the region scope
     * clears the search when the reply lands and stashes
     * the resolved reply, while the loop thread writes the
     * search when it goes out and applies the reply (and
     * ages the search out) on the frame tick, so one write
     * swaps the whole value — no torn reads. The first
     * EVENTS tap latches the arm and opens the keyboard on
     * EVENT_SEARCH_NAME for the text (the draft starts
     * blank); DONE returns with the draft standing; the
     * second EVENTS tap sends the events-directory search.
     * A result-row tap opens that event's detail (the
     * event's id — the reply carries the whole hit, and
     * the detail resolves it from the live results each
     * frame, falling back to the list when the event left
     * the answer); BACK from the detail returns to the
     * list, BACK from the list returns to the teleport
     * view. Closing the teleport view (BACK, or the chat
     * panel) closes the search view and clears the draft,
     * the search, the reply and the detail, so a standing
     * text or a standing arm can never fire later by
     * surprise; a fresh login clears it too.
     */
    private var eventSearchArmed: Boolean = false
    private var eventSearchDraft: String = ""
    private var eventSearchCursor: Int = 0
    @Volatile
    private var eventSearchSearch: EventSearchSearch? = null
    @Volatile
    private var eventSearchReply: EventSearchReply? = null
    @Volatile
    private var eventSearchOpen: Boolean = false
    private var eventSearchResults: List<DirEventResult> = emptyList()
    private var eventSearchPage: Int = 0
    private var eventSearchStatus: String = ""
    private var eventSearchStatusError: Boolean = false
    private var eventSearchDetailId: Long? = null

    /** The last search-view pixels and the last panel state rendered from them. */
    private var lastEventSearchPixels: ByteArray? = null
    private var lastEventSearchState: EventSearchPanelState? = null

    /**
     * The place-search flow on the teleport view (M6
     * step 119 — docs/M6-PLACE-SEARCH.md): whether PLACES
     * is latched and the text draft the VR keyboard types,
     * plus the search in flight, the reply it stashed, and
     * the open detail. Loop-thread only, like the
     * event-search arm — except the search, the reply and
     * the open flag, which are @Volatile: the region scope
     * clears the search when the reply lands and stashes
     * the resolved reply, while the loop thread writes the
     * search when it goes out and applies the reply (and
     * ages the search out) on the frame tick, so one write
     * swaps the whole value — no torn reads. The first
     * PLACES tap latches the arm and opens the keyboard on
     * PLACE_SEARCH_NAME for the text (the draft starts
     * blank); DONE returns with the draft standing; the
     * second PLACES tap sends the places-directory search.
     * A result-row tap opens that place's detail (the
     * parcel's id — the reply carries the whole hit, and
     * the detail resolves it from the live results each
     * frame, falling back to the list when the place left
     * the answer); BACK from the detail returns to the
     * list, BACK from the list returns to the teleport
     * view. Closing the teleport view (BACK, or the chat
     * panel) closes the search view and clears the draft,
     * the search, the reply and the detail, so a standing
     * text or a standing arm can never fire later by
     * surprise; a fresh login clears it too.
     */
    private var placeSearchArmed: Boolean = false
    private var placeSearchDraft: String = ""
    private var placeSearchCursor: Int = 0
    @Volatile
    private var placeSearchSearch: PlaceSearchSearch? = null
    @Volatile
    private var placeSearchReply: PlaceSearchReply? = null
    @Volatile
    private var placeSearchOpen: Boolean = false
    private var placeSearchResults: List<DirPlaceResult> = emptyList()
    private var placeSearchPage: Int = 0
    private var placeSearchStatus: String = ""
    private var placeSearchStatusError: Boolean = false
    private var placeSearchDetailId: UUID? = null
    /**
     * The parcel-info ask in flight for the open detail's
     * teleport (M6, step 120 — docs/M6-PLACE-TELEPORT.md), or
     * null when none is out. @Volatile: written by the loop
     * thread when the ask goes out, read by the region scope's
     * listener to match the reply's parcel id, and read by the
     * loop thread's frame tick to age it out. Cleared with the
     * view (and on BACK from the detail), so a standing ask can
     * never teleport after the wearer backed away.
     */
    @Volatile
    private var placeTeleportFetch: PlaceTeleportFetch? = null
    /**
     * The parcel-info reply the region scope stashed (M6, step
     * 120), or null when none is waiting. @Volatile: written by
     * the region scope's listener, read by the loop thread's
     * frame tick, which applies it by parcel id and clears it.
     */
    @Volatile
    private var placeParcelInfoReply: Incoming.ParcelInfoReply? = null

    /** The last search-view pixels and the last panel state rendered from them. */
    private var lastPlaceSearchPixels: ByteArray? = null
    private var lastPlaceSearchState: PlaceSearchPanelState? = null

    /**
     * The own-about arm on the profile view (M6 own-profile
     * edit, step 86): whether EDIT ABOUT is latched and the
     * about draft the VR keyboard types. Loop-thread only,
     * like the friend-request arm: the first EDIT ABOUT tap
     * latches the arm and opens the keyboard on
     * PROFILE_ABOUT, prefilled with the current about; DONE
     * returns with the draft standing; the second tap sends
     * the AvatarPropertiesUpdate. Closing the profile (BACK,
     * or the chat panel) disarms it and clears the draft, so
     * a standing draft can never fire later by surprise; a
     * fresh login clears it too; Exit VR clears it too
     * (M6 step 113). The arm only ever latches
     * while the open profile is our own — a peer's profile
     * never shows the button, and a tap in the empty band
     * answers with silence.
     */
    private var ownAboutArmed: Boolean = false
    private var ownAboutDraft: String = ""
    private var ownAboutCursor: Int = 0

    /**
     * The own-URL arm on the profile view (M6 own-profile
     * edit, step 87): whether EDIT URL is latched and the
     * URL draft the VR keyboard types. Loop-thread only,
     * like the own-about arm: the first EDIT URL tap
     * latches the arm and opens the keyboard on
     * PROFILE_URL, prefilled with the current URL; DONE
     * returns with the draft standing; the second tap sends
     * the AvatarPropertiesUpdate. Closing the profile (BACK,
     * or the chat panel) disarms it and clears the draft, so
     * a standing draft can never fire later by surprise; a
     * fresh login clears it too; Exit VR clears it too
     * (M6 step 113). The edit arms are a
     * three-way radio (M6 step 98): latching one disarms
     * the other two, so a standing about draft can never
     * fire while the wearer is typing a URL, and the other
     * way round. The arm only ever latches while the open
     * profile is our own — a peer's profile never shows the
     * button, and a tap in the empty band answers with
     * silence.
     */
    private var ownUrlArmed: Boolean = false
    private var ownUrlDraft: String = ""
    private var ownUrlCursor: Int = 0

    /**
     * The own first-life-about arm on the profile view (M6
     * own-profile edit, step 98): whether EDIT 1ST LIFE is
     * latched and the first-life about draft the VR keyboard
     * types. Loop-thread only, like the own-about arm: the
     * first EDIT 1ST LIFE tap latches the arm and opens the
     * keyboard on FIRST_LIFE_ABOUT, prefilled with the
     * current first-life about; DONE returns with the draft
     * standing; the second tap sends the
     * AvatarPropertiesUpdate. Closing the profile (BACK, or
     * the chat panel) disarms it and clears the draft, so a
     * standing draft can never fire later by surprise; a
     * fresh login clears it too; Exit VR clears it too
     * (M6 step 113). The edit arms are a
     * three-way radio: latching one disarms the other two —
     * the first-life arm lives on the first-life tab, so it
     * stands across a tab flip (the button that would send
     * it returns with the tab), and latching ABOUT or URL
     * disarms it. The arm only ever latches while the open
     * profile is our own AND the first-life tab shows — a
     * peer's profile never shows the button, and a tap in
     * the empty band answers with silence.
     */
    private var ownFirstLifeArmed: Boolean = false
    private var ownFirstLifeDraft: String = ""
    private var ownFirstLifeCursor: Int = 0

    /**
     * The group-pay arm on the membership detail (M6 pay,
     * step 59 — docs/M6-PAY-GROUP.md): the profile pay
     * arm's shape, on the group instead of a resident —
     * whether PAY is latched and the amount draft the VR
     * keyboard types. Loop-thread only, like the profile
     * view flags: the first PAY tap latches the arm and
     * opens the keyboard on GROUP_PAY_AMOUNT; DONE returns
     * with the draft standing; the second PAY tap sends
     * the gift. The target is always the open detail's
     * group (membershipGroupId) — no group id rides the
     * arm itself. Closing the detail (BACK, or the
     * membership view) disarms it and clears the draft, so
     * a standing draft can never fire later by surprise; a
     * fresh login clears it too. A payment already in
     * flight, already sent, is untouched by any of those
     * (its confirmation still lands on the flat status
     * line).
     *
     * Step 108 (docs/M6-PAY-GROUP-MEMO.md) adds the memo
     * the gift carries: DONE on the amount no longer
     * returns to the membership detail — the keyboard
     * chains to GROUP_PAY_MEMO, and DONE there returns
     * with the payment to apply (amount + memo when one
     * was typed). The memo draft is separate state from
     * the amount draft, so a memo typed after an amount
     * starts empty.
     */
    private var groupPayArmed: Boolean = false
    private var groupPayDraft: String = ""
    private var groupPayCursor: Int = 0
    private var groupPayMemoDraft: String = ""
    private var groupPayMemoCursor: Int = 0

    /**
     * The typing presence (M6 chat, step 7 —
     * docs/M6-CHAT.md): which correspondents are typing right
     * now, fed by the region connect's onTyping listener
     * (dialogs 41/42). Volatile, like imLog: the region scope
     * writes it while the loop thread reads it (the pixels
     * provider), and the presence is an immutable value, so one
     * volatile write swaps the whole presence — no torn reads.
     * A fresh login starts a fresh presence (a new region is a
     * new conversation); a disconnect clears it with the
     * session. The loop thread never writes it back: the pixels
     * provider prunes a local copy with the frame time, so an
     * expired entry vanishes from the panel without racing the
     * region scope's next note.
     */
    @Volatile
    private var typing: VrTyping = VrTyping.EMPTY

    /**
     * The group-session log (M6 chat, step 5 —
     * docs/M6-CHAT.md): one session per group conversation,
     * fed by the region connect's onGroupMessage listener.
     * Volatile, like imLog: the region scope writes it while
     * the UI thread reads it (the status line), and the log is
     * an immutable value, so one volatile write swaps the whole
     * log — no torn reads. A fresh login starts a fresh log (a
     * new region is a new conversation); a disconnect clears it
     * with the session.
     */
    @Volatile
    private var groupLog: VrGroupLog = VrGroupLog.EMPTY

    /**
     * The wearer's group memberships (M6, step 55 —
     * docs/M6-GROUP-MEMBERSHIP.md): the group list from
     * AgentGroupDataUpdate, fed by the region connect's
     * onAgentGroupData listener. Volatile, like groupLog:
     * the region scope writes it while the UI thread reads
     * it (the status line) and the loop thread reads it
     * (the membership view), and the list is an immutable
     * value, so one volatile write swaps the whole list —
     * no torn reads. A fresh login starts a fresh list (a
     * new region is a new membership list); a disconnect
     * clears it with the session. The membership view is
     * the reader that leaves a group from it, one group at
     * a time.
     */
    @Volatile
    private var groupMembership: VrMembership = VrMembership.EMPTY

    /**
     * The inventory-offer log (M6 chat, step 8 —
     * docs/M6-CHAT.md): one entry per inventory offer, fed by
     * the region connect's onInventoryOffer listener.
     * Volatile, like imLog: the region scope writes it while
     * the UI thread reads it (the status line), and the log is
     * an immutable value, so one volatile write swaps the whole
     * log — no torn reads. A fresh login starts a fresh log (a
     * new region is a new conversation); a disconnect clears it
     * with the session. The offer view (step 9) is the reader
     * that clears the unanswered count offer by offer, as the
     * wearer answers them.
     */
    @Volatile
    private var offerLog: VrOfferLog = VrOfferLog.EMPTY

    /**
     * The friendship-offer log (M6 chat, step 10 —
     * docs/M6-CHAT.md): one entry per friendship offer, fed by
     * the region connect's onFriendshipOffer listener.
     * Volatile, like offerLog: the region scope writes it while
     * the UI thread reads it (the status line), and the log is
     * an immutable value, so one volatile write swaps the whole
     * log — no torn reads. A fresh login starts a fresh log (a
     * new region is a new conversation); a disconnect clears it
     * with the session. The friend view (step 11) is the reader
     * that clears the unanswered count offer by offer, as the
     * wearer answers them.
     */
    @Volatile
    private var friendLog: VrFriendLog = VrFriendLog.EMPTY

    /**
     * The teleport-lure log (M6, step 47 —
     * docs/M6-TELEPORT-LURE.md): one entry per teleport
     * lure, fed by the region connect's onTeleportLure
     * listener. Volatile, like friendLog: the region scope
     * writes it while the UI thread reads it (the status
     * line), and the log is an immutable value, so one
     * volatile write swaps the whole log — no torn reads. A
     * fresh login starts a fresh log (a new region is a new
     * conversation); a disconnect clears it with the
     * session. The lure view (step 47) is the reader that
     * clears the unanswered count lure by lure, as the
     * wearer answers them.
     */
    @Volatile
    private var lureLog: VrLureLog = VrLureLog.EMPTY

    /**
     * The group-invitation log (M6, step 51 —
     * docs/M6-GROUP-INVITES.md): one entry per group
     * invitation, fed by the region connect's onGroupInvite
     * listener. Volatile, like friendLog: the region scope
     * writes it while the UI thread reads it (the status
     * line), and the log is an immutable value, so one
     * volatile write swaps the whole log — no torn reads. A
     * fresh login starts a fresh log (a new region is a new
     * conversation); a disconnect clears it with the
     * session. The invite view (step 51) is the reader that
     * clears the unanswered count invitation by invitation,
     * as the wearer answers them.
     */
    @Volatile
    private var groupInviteLog: VrGroupInviteLog = VrGroupInviteLog.EMPTY

    /**
     * The group names this login (M6, step 52 —
     * docs/M6-GROUP-PROFILE.md): the dataserver's
     * GroupProfileReply names, keyed by group id, fed by the
     * region connect's onGroupProfile listener. Volatile,
     * like groupInviteLog: the region scope writes it while
     * the UI thread reads it (the status line) and the loop
     * thread reads it too (the pixels provider), and the
     * model is an immutable value, so one volatile write
     * swaps the whole cache — no torn reads. A fresh login
     * starts empty (a new region is a new conversation);
     * a disconnect clears it with the session.
     */
    @Volatile
    private var groupProfiles: VrGroupProfiles = VrGroupProfiles.EMPTY

    /**
     * The group notices this login (M6, step 57 —
     * docs/M6-GROUP-NOTICES.md): the notice lists per group
     * from GroupNoticesListReply + the full notices by id
     * from the dialog-32 pushes and dialog-37 answers, fed
     * by the region connect's onGroupNoticesList /
     * onGroupNotice listeners. Volatile, like groupProfiles:
     * the region scope writes it while the UI thread reads
     * it (the status line) and the loop thread reads it too
     * (the pixels provider), and the model is an immutable
     * value, so one volatile write swaps the whole store —
     * no torn reads. A fresh login starts empty (a new
     * region is a new notice store); a disconnect clears it
     * with the session.
     */
    @Volatile
    private var groupNotices: VrGroupNotices = VrGroupNotices.EMPTY

    /**
     * The group members this login (M6, step 66 —
     * docs/M6-GROUP-MEMBERS.md): the member lists per group
     * from GroupMembersReply + the grid's total count per
     * group, fed by the region connect's onGroupMembers
     * listener. Volatile, like groupNotices: the region
     * scope writes it while the UI thread reads it (the
     * status line) and the loop thread reads it too (the
     * pixels provider), and the model is an immutable value,
     * so one volatile write swaps the whole store — no torn
     * reads. A fresh login starts empty (a new region is a
     * new member store); a disconnect clears it with the
     * session.
     */
    @Volatile
    private var groupMembers: VrGroupMembers = VrGroupMembers.EMPTY

    /**
     * The group roles this login (M6, step 70 —
     * docs/M6-GROUP-ROLES.md): the role lists per group
     * from GroupRoleDataReply + the grid's total count per
     * group, fed by the region connect's onGroupRoles
     * listener. Volatile, like groupMembers: the region
     * scope writes it while the UI thread reads it (the
     * status line) and the loop thread reads it too (the
     * pixels provider), and the model is an immutable value,
     * so one volatile write swaps the whole store — no torn
     * reads. A fresh login starts empty (a new region is a
     * new role store); a disconnect clears it with the
     * session.
     */
    @Volatile
    private var groupRoles: VrGroupRoles = VrGroupRoles.EMPTY

    /**
     * The role assignments this login made (M6, step 72 —
     * docs/M6-GROUP-ROLE-ASSIGN.md): the triples this login
     * added a member to a role, and the ones it removed
     * again, as [VrRoleAssignments]. Volatile, like
     * groupRoles: the loop thread writes it (a picker tap)
     * and reads it too (the pixels provider), and the
     * model is an immutable value, so one volatile write
     * swaps the whole store — no torn reads. A fresh login
     * starts empty (the assignments belong to the login,
     * not the region); a disconnect clears it with the
     * session. The record is this login's own — the grid
     * sends no reply to GroupRoleChanges and no wire
     * reports the roles a member already holds.
     */
    @Volatile
    private var roleAssignments: VrRoleAssignments = VrRoleAssignments.EMPTY

    /**
     * The inventory skeleton (M6, step 12 —
     * docs/M6-INVENTORY.md): the login reply's inventory
     * root + system folders, as [VrInventory]. Volatile,
     * like friendLog: written once per login on the UI
     * thread, read on the loop thread (answerFriend), and
     * the model is an immutable value, so one volatile
     * write swaps the whole skeleton — no torn reads. A
     * fresh login replaces it (a new account is a new
     * inventory); it stands across Exit VR like the logs
     * stand until the next login — the skeleton belongs to
     * the account, not the region.
     */
    @Volatile
    private var inventory: VrInventory = VrInventory.EMPTY

    /**
     * The attachments this login rezzed (M6, step 15 —
     * docs/M6-INVENTORY.md), as [VrWear]: item id → the
     * attachment point they were rezzed at. Volatile, like
     * [inventory]: written on the loop thread (a panel tap
     * wears / detaches) and once per login on the UI thread
     * (a fresh login clears it — the record belongs to the
     * login, not the account), read on the loop thread (the
     * pixels provider marks the worn rows). The simulator
     * never sends the item id back, so this is the only
     * record of what the wearer wore from the view; an
     * attachment worn before this login is not in it —
     * that half is [outfit] below, resolved from the
     * Current Outfit Folder (M6, step 18).
     */
    @Volatile
    private var wear: VrWear = VrWear.EMPTY

    /**
     * The attachments the grid has on from before this
     * login (M6, step 18 — docs/M6-INVENTORY.md), as
     * [VrOutfit]: the item ids the Current Outfit
     * Folder's links resolve to — the only record of a
     * worn attachment this login did not rez, because the
     * simulator never sends the item id back ([wear] only
     * knows what this login rezzed). Volatile, like
     * [inventory]: written once per login on the region
     * scope (the COF fetch) and on the loop thread (a
     * detach drops the id), read on the loop thread (the
     * pixels provider marks the worn rows). A fresh login
     * replaces it — the outfit belongs to the account,
     * like the skeleton — and it stands across Exit VR
     * until the next login.
     */
    @Volatile
    private var outfit: VrOutfit = VrOutfit.EMPTY

    /**
     * The clothing / body parts the grid says we wear (M6,
     * step 16 — docs/M6-INVENTORY.md), as [VrWearables]: item
     * id → wearable type code, from the inbound
     * AgentWearablesUpdate the connect delivers (the full set,
     * serial-guarded). Volatile, like [wear]: written on the
     * region scope (an update lands) and on the loop thread (a
     * panel tap toggles the set and sends AgentIsNowWearing),
     * read on the loop thread (the pixels provider marks the
     * worn rows). A fresh login clears it — the grid re-sends
     * the set in answer to the wearables request the connect
     * makes on movement-complete — so a stale outfit never
     * stands while the new one is in flight.
     */
    @Volatile
    private var wearables: VrWearables = VrWearables.EMPTY

    /**
     * The animation asset ids the simulator currently
     * reports active for our own avatar (M6, step 33 —
     * docs/M6-ANIMATIONS.md), as the AvatarAnimation echo
     * (M6 step 32) carries them: the set is replaced wholesale
     * on every echo, including the locomotion ids — the
     * inventory view only marks a row whose animation asset
     * id stands in it, so a walk or sit id never marks a row.
     * Volatile, like [wearables]: written on the region scope
     * (an echo lands) and read on the loop thread (the pixels
     * provider marks the playing rows). A fresh login clears
     * it — the set belongs to the old session, and the rows
     * stay unmarked until the next echo says otherwise.
     */
    @Volatile
    private var playingAnimationIds: Set<UUID> = emptySet()

    /**
     * The gesture item ids this login activated (M6 step
     * 34 — docs/M6-GESTURES.md). Volatile: the frame loop
     * thread reads it (the pixels provider) while the loop
     * thread writes it (the tap dispatch), like the worn
     * sets and the playing-animation set. The set is this
     * login's own record — the grid sends no
     * gesture-active echo — written only when the
     * activate / deactivate send succeeds, and cleared
     * on a fresh login.
     */
    @Volatile
    private var activeGestureItemIds: Set<UUID> = emptySet()

    /**
     * Whether the panel shows the chat view instead of the form
     * (M6 step 2 — docs/M6-CHAT.md). Volatile: the frame loop
     * thread reads it (the pixels provider) while the loop
     * thread writes it (a panel click, the Y toggle); the loop
     * thread also writes it (a click's item) so the next frame's
     * pixels switch at once. The chat view's own state (the
     * draft) is stepped on the loop thread (panel clicks) and
     * read on the loop thread (the pixels provider) — the same
     * thread, so no cross-thread write races it.
     */
    @Volatile
    var chatOpen: Boolean = false
        private set

    /** The chat composer's unsent draft (M6 step 2) — loop-thread only, like the view flag above. */
    private var chatDraft: String = ""
    private var chatCursor: Int = 0

    /** The chat view's status line (M6 step 2) — loop-thread only, like the view flag above. */
    private var chatStatus: String = ""
    private var chatStatusError: Boolean = false

    /**
     * The last chat pixels rendered for the panel + the state
     * they were rendered from (M6 step 2) — loop-thread only, the
     * chat half of the form's cache above.
     */
    private var lastChatPixels: ByteArray? = null
    private var lastChatState: ChatPanelState? = null

    /**
     * Whether the panel shows the radar view instead of the chat
     * view (M6 step 27 — docs/M6-RADAR.md): the north-up plot of
     * the nearby residents + the tap-to-IM list. Volatile: the
     * frame loop thread reads it (the pixels provider) while the
     * loop thread writes it (an X press, a panel click); the loop
     * thread also writes it so the next frame's pixels switch at
     * once. The view's own state (the plot) is read fresh from
     * the scene's presence each frame, never stored.
     */
    @Volatile
    var radarOpen: Boolean = false
        private set

    /** The radar view's status line (M6 step 27) — loop-thread only, like the view flag above. */
    private var radarStatus: String = ""
    private var radarStatusError: Boolean = false

    /**
     * The latest coarse nearby list (M6 step 28 —
     * docs/M6-COARSE-NEARBY.md): the whole region's
     * residents from the simulator's CoarseLocationUpdate,
     * replaced wholesale per update by the coarse listener
     * (region scope) and read fresh each frame by the pixels
     * provider (loop thread) — the presence's counterpart for
     * REGION mode. Cleared with the session, never carried
     * into the next region.
     */
    private var lastCoarseNearby: CoarseNearby = CoarseNearby.EMPTY

    /**
     * The radar view's range (M6 step 28): NEARBY plots the
     * snapshot's 32 m around the head, REGION the coarse
     * feed's whole 256 m region — flipped by the panel's
     * RANGE button, loop-thread only like the view flag.
     * Resets to NEARBY with the session.
     */
    private var radarRange: RadarRangeMode = RadarRangeMode.NEARBY

    /**
     * The last radar pixels rendered for the panel + the state
     * they were rendered from (M6 step 27) — loop-thread only, the
     * radar half of the form's cache above.
     */
    private var lastRadarPixels: ByteArray? = null
    private var lastRadarState: RadarPanelState? = null

    /**
     * Whether the panel shows the IM view instead of the chat
     * view (M6 step 4 — docs/M6-CHAT.md) — the thread list, or
     * one thread when [imPeer] is set. Volatile: the frame loop
     * thread reads it (the pixels provider) while the loop
     * thread writes it (a panel click, the chat view's IMS
     * button); the loop thread also writes it so the next
     * frame's pixels switch at once. The IM view's own state
     * (the open thread, the draft) is stepped on the loop
     * thread (panel clicks) and read on the loop thread (the
     * pixels provider) — the same thread, so no cross-thread
     * write races it. The log itself ([imLog]) is the region
     * scope's volatile swap.
     */
    @Volatile
    var imOpen: Boolean = false
        private set

    /**
     * The peer whose thread the IM view shows, or null for the
     * thread list (M6 step 4) — loop-thread only, like [imOpen].
     */
    @Volatile
    var imPeer: UUID? = null
        private set

    /** The IM composer's unsent draft (M6 step 4) — loop-thread only, like the chat draft. */
    private var imDraft: String = ""
    private var imCursor: Int = 0

    /** The IM view's status line (M6 step 4) — loop-thread only, like the view flags above. */
    private var imStatus: String = ""
    private var imStatusError: Boolean = false

    /**
     * The last IM pixels rendered for the panel + the state
     * they were rendered from (M6 step 4) — loop-thread only,
     * the IM half of the chat's cache above.
     */
    private var lastImPixels: ByteArray? = null
    private var lastImState: ImPanelState? = null

    /**
     * Whether the panel shows the friends list instead of
     * the IM thread list (M6 friends list, step 39 —
     * docs/M6-FRIENDS-LIST.md) — a sub-view of the IM view,
     * so [imOpen] stays true while it is up. Volatile: the
     * frame loop thread reads it (the pixels provider) while
     * the loop thread writes it (a panel click, the IM
     * list's FRIENDS button); the loop thread also writes it
     * so the next frame's pixels switch at once. The list
     * itself ([friends]) is the region scope's volatile swap.
     */
    @Volatile
    var friendsOpen: Boolean = false
        private set

    /** The friends list view's status line (M6 step 39) — loop-thread only, like the view flag above. */
    private var friendListStatus: String = ""
    private var friendListStatusError: Boolean = false

    /**
     * The remove arm (M6 step 50 — docs/M6-FRIENDS-LIST.md):
     * whether REMOVE is latched, and which friend id — if any
     * — waits for its confirming second tap. Volatile: the
     * region scope clears a pending mark when the grid ends
     * that friendship (the onFriendshipTerminated listener)
     * while the loop thread writes it (a panel click) and
     * reads it (the pixels provider), and one write swaps the
     * whole arm — no torn reads. A fresh login disarms it with
     * the list it names.
     */
    @Volatile
    private var friendRemove: FriendRemove = FriendRemove.EMPTY

    /**
     * The rights arm + editor (M6 step 88 —
     * docs/M6-FRIEND-RIGHTS.md): whether RIGHTS is latched
     * on the friends list, and the open editor's draft (null
     * while no editor is open). Loop-thread only, like the
     * remove arm — except the region scope re-seeds the draft
     * when the grid's ChangeUserRights echo moves the stored
     * rights under an open editor (the
     * onFriendRightsChanged listener), so one write swaps the
     * whole draft — no torn reads. A fresh login clears both
     * with the list they name.
     */
    private var friendRightsArmed: Boolean = false
    @Volatile
    private var friendRightsDraft: FriendRightsDraft? = null

    /** The friend-rights editor's status line (M6 step 88) — loop-thread only, like the draft above. */
    private var friendRightsStatus: String = ""
    private var friendRightsStatusError: Boolean = false

    /**
     * The last friends-list pixels rendered for the panel +
     * the state they were rendered from (M6 step 39) —
     * loop-thread only, the friends half of the IM cache
     * above.
     */
    private var lastFriendListPixels: ByteArray? = null
    private var lastFriendListState: FriendListPanelState? = null

    /**
     * The last friend-rights-editor pixels rendered for the
     * panel + the state they were rendered from (M6 step 88)
     * — loop-thread only, the editor half of the friends
     * cache above.
     */
    private var lastFriendRightsPixels: ByteArray? = null
    private var lastFriendRightsState: FriendRightsPanelState? = null

    /**
     * Whether the panel shows the resident profile instead of
     * the IM thread (M6 profile view, step 46 —
     * docs/M6-PROFILE.md) — a sub-view of the IM thread view,
     * so [imOpen] stays true while it is up. Exit VR closes
     * it with the panel (M6 step 113). Volatile: the
     * frame loop thread reads it (the pixels provider) while
     * the loop thread writes it (a panel click, the thread
     * view's PROFILE button); the loop thread also writes it
     * so the next frame's pixels switch at once. The profile
     * itself ([profilePeer]) is loop-thread only, like
     * [imPeer]; the cache ([profiles]) is the region scope's
     * volatile swap.
     */
    @Volatile
    var profileOpen: Boolean = false
        private set

    /**
     * The avatar whose profile the profile view shows, or null
     * when no profile is open (M6 step 46) — loop-thread only,
     * like [profileOpen].
     */
    @Volatile
    var profilePeer: UUID? = null
        private set

    /** The profile view's status line (M6 step 46) — loop-thread only, like the view flags above, except the
     * reply's listener clearing the loading narration from its UI-thread post (M6 step 90), the payment
     * notice's idiom. */
    private var profileStatus: String = ""
    private var profileStatusError: Boolean = false

    /**
     * When the profile view's current request went out, in
     * wall-clock ms (M6 step 91 — docs/M6-RECORD-TIMEOUT.md) —
     * 0 when no request is outstanding. The frame loop's tick
     * reads it once per iteration, so a request whose reply
     * never comes times out on the frame it ages out. Loop-thread
     * only, like the status above, except the reply's listener
     * clearing it from its UI-thread post, the step-90 idiom.
     */
    private var profileRequestedAtMs: Long = 0

    /**
     * The last profile pixels rendered for the panel + the
     * state they were rendered from (M6 step 46) —
     * loop-thread only, the profile half of the IM cache
     * above.
     */
    private var lastProfilePixels: ByteArray? = null
    private var lastProfileState: ProfilePanelState? = null

    /**
     * Whether the panel shows the object inspector instead of
     * the world (M6 step 81 — docs/M6-OBJECT-INSPECT.md) —
     * the tapped object's properties. Volatile: the frame loop
     * thread reads it (the pixels provider) while the loop
     * thread writes it (a tap opens it, BACK closes it); the
     * loop thread also writes it so the next frame's pixels
     * switch at once. The inspector itself ([inspectObjectId])
     * is loop-thread only, like [profilePeer]; the cache
     * ([objectInspect]) is the region scope's volatile swap.
     */
    @Volatile
    var inspectOpen: Boolean = false
        private set

    /**
     * The object whose properties the inspector view shows,
     * or null when no inspector is open (M6 step 81) —
     * loop-thread only, like [inspectOpen].
     */
    @Volatile
    var inspectObjectId: UUID? = null
        private set

    /**
     * True when the inspector summoned the panel itself (M6
     * step 81): a tap happens with no panel up, so the view
     * needs one — closing the inspector hides the panel again
     * when it opened it, the dialog's discipline.
     * Loop-thread only, like [inspectOpen].
     */
    private var inspectOpenedPanel: Boolean = false

    /** The inspector view's status line (M6 step 81) — loop-thread only, like the view flags above, except the
     * reply's listener clearing the loading narration from its UI-thread post (M6 step 90), the payment
     * notice's idiom. */
    private var inspectStatus: String = ""
    private var inspectStatusError: Boolean = false

    /**
     * When the inspector view's current request went out, in
     * wall-clock ms (M6 step 91 — docs/M6-RECORD-TIMEOUT.md) —
     * 0 when no request is outstanding. The frame loop's tick
     * reads it once per iteration, so a request whose reply
     * never comes times out on the frame it ages out. Loop-thread
     * only, like the status above, except the reply's listener
     * clearing it from its UI-thread post, the step-90 idiom.
     */
    private var inspectRequestedAtMs: Long = 0

    /**
     * The last inspector pixels rendered for the panel + the
     * state they were rendered from (M6 step 81) —
     * loop-thread only, the inspector half of the profile
     * cache above.
     */
    private var lastInspectPixels: ByteArray? = null
    private var lastInspectState: ObjectInspectPanelState? = null

    /**
     * Whether the panel shows the object pay view instead of
     * the inspector (M6 object pay, step 109 —
     * docs/M6-OBJECT-PAY.md) — the quick-pay presets and
     * the custom amount for the inspected object. A sub-view
     * of the inspector, like the sit view is of the teleport
     * view: it sits over the inspector in the pixels
     * provider and the click dispatch, and closing it
     * returns to the inspector. Loop-thread only, like
     * [inspectOpen].
     */
    private var payObjectOpen: Boolean = false

    /** The selected quick-pay preset amount, or null when none is selected (M6 step 109) — loop-thread only. */
    private var payObjectSelected: Int? = null

    /** The custom-amount draft the keyboard types (M6 step 109) — loop-thread only, like the pay drafts. */
    private var payObjectDraft: String = ""
    private var payObjectCursor: Int = 0

    /** The pay view's status line (M6 step 109) — loop-thread only, like the inspector's status. */
    private var payObjectStatus: String = ""
    private var payObjectStatusError: Boolean = false

    /**
     * The last pay-view pixels rendered for the panel + the
     * state they were rendered from (M6 step 109) —
     * loop-thread only, the pay view's half of the inspector
     * cache above.
     */
    private var lastPayObjectPixels: ByteArray? = null
    private var lastPayObjectState: ObjectPayPanelState? = null

    /**
     * Whether the panel shows the group view instead of the
     * chat view (M6 step 6 — docs/M6-CHAT.md) — the session
     * list, or one session when [groupSessionId] is set.
     * Volatile: the frame loop thread reads it (the pixels
     * provider) while the loop thread writes it (a panel click,
     * the chat view's GROUPS button); the loop thread also
     * writes it so the next frame's pixels switch at once. The
     * group view's own state (the open session, the draft) is
     * stepped on the loop thread (panel clicks) and read on the
     * loop thread (the pixels provider) — the same thread, so
     * no cross-thread write races it. The log itself
     * ([groupLog]) is the region scope's volatile swap.
     */
    @Volatile
    var groupOpen: Boolean = false
        private set

    /**
     * The session the group view shows, or null for the session
     * list (M6 step 6) — loop-thread only, like [groupOpen].
     */
    @Volatile
    var groupSessionId: UUID? = null
        private set

    /** The group composer's unsent draft (M6 step 6) — loop-thread only, like the chat draft. */
    private var groupDraft: String = ""
    private var groupCursor: Int = 0

    /** The group view's status line (M6 step 6) — loop-thread only, like the view flags above. */
    private var groupStatus: String = ""
    private var groupStatusError: Boolean = false

    /**
     * The leave arm (M6 step 54 — docs/M6-GROUP-LEAVE.md):
     * whether LEAVE is latched on the open session, and
     * which group id waits for its confirming second tap —
     * loop-thread only, like the view flags above. The arm
     * is the tap state; the grid's answer is [leavingGroupId].
     */
    private var groupLeave: GroupLeave = GroupLeave.EMPTY

    /**
     * The active group (M6 step 56 — docs/M6-GROUP-ACTIVATE.md):
     * which group id — if any — is the wearer's tag this
     * login. Loop-thread only, like [groupLeave]: the
     * activation is a toggle on the membership detail, and
     * the grid sends no reply, so the record follows the
     * send. A fresh login clears it — the grid's own active
     * group is not in AgentGroupDataUpdate — and a leave
     * confirmed by LeaveGroupReply clears it when the left
     * group was the tag.
     */
    private var activeGroup: GroupActivate = GroupActivate.EMPTY

    /**
     * The group whose leave is in flight (M6 step 54) —
     * the grid's LeaveGroupReply has not answered yet — or
     * null when no leave is outstanding. Loop-thread only,
     * like [groupLeave]: the reply arrives on the region
     * scope and the listener posts the rewrite to the UI
     * thread, which never touches this var. A fresh login
     * clears it with the log.
     */
    private var leavingGroupId: UUID? = null

    /**
     * "LEFT <name>" after the grid confirms a leave, or ""
     * before the first one (M6 step 54) — the flat status
     * line's record of the leave, standing until a fresh
     * login clears it: the group is gone either way, and the
     * status line is not a reader. Volatile: the reply
     * listener writes it from the region scope while the
     * status line reads it on the UI thread.
     */
    @Volatile
    private var groupLeftNotice: String = ""

    /**
     * The eject arm (M6 step 69 —
     * docs/M6-GROUP-MEMBER-EJECT.md): whether EJECT is
     * latched on the open member, and which group id +
     * member id wait for their confirming second tap —
     * loop-thread only, like the view flags above. The arm
     * is the tap state; the grid's answer is
     * [ejectingMember].
     */
    private var memberEject: MemberEject = MemberEject.EMPTY

    /**
     * The member whose eject is in flight (M6 step 69) —
     * the grid's EjectGroupMemberReply has not answered yet
     * — or null when no eject is outstanding. Loop-thread
     * only, like [memberEject]: the reply arrives on the
     * region scope and the listener posts the rewrite to the
     * UI thread, which never touches this var. A fresh login
     * clears it with the log.
     */
    private var ejectingMember: Pair<UUID, UUID>? = null

    /**
     * "Ejected <name>" after the grid confirms an eject, or
     * "" before the first one (M6 step 69) — the flat status
     * line's record of the eject, standing until a fresh
     * login clears it: the member is gone either way, and
     * the status line is not a reader. Volatile: the reply
     * listener writes it from the region scope while the
     * status line reads it on the UI thread.
     */
    @Volatile
    private var memberEjectedNotice: String = ""

    /**
     * The last group pixels rendered for the panel + the state
     * they were rendered from (M6 step 6) — loop-thread only,
     * the group half of the chat's cache above.
     */
    private var lastGroupPixels: ByteArray? = null
    private var lastGroupState: GroupPanelState? = null

    /**
     * Whether the panel shows the offer view instead of the
     * chat view (M6 step 9 — docs/M6-CHAT.md) — the offer
     * list, or one offer when [offerSessionId] is set.
     * Volatile: the frame loop thread reads it (the pixels
     * provider) while the loop thread writes it (a panel click,
     * the chat view's OFFERS button); the loop thread also
     * writes it so the next frame's pixels switch at once. The
     * offer view's own state (the open offer) is stepped on the
     * loop thread (panel clicks) and read on the loop thread
     * (the pixels provider) — the same thread, so no
     * cross-thread write races it. The log itself ([offerLog])
     * is the region scope's volatile swap.
     */
    @Volatile
    var offerOpen: Boolean = false
        private set

    /**
     * The offer the offer view shows, or null for the offer
     * list (M6 step 9) — loop-thread only, like [offerOpen].
     */
    @Volatile
    var offerSessionId: UUID? = null
        private set

    /** The offer view's status line (M6 step 9) — loop-thread only, like the view flags above. */
    private var offerStatus: String = ""
    private var offerStatusError: Boolean = false

    /**
     * The last object touch's send result (M6 step 23) —
     * "TOUCHED <localId> face <n>" or "NOT CONNECTED" — shown
     * on the status line's touch line; cleared on a fresh login.
     * Loop-thread only.
     */
    private var touchStatus: String = ""

    /**
     * The last offer pixels rendered for the panel + the state
     * they were rendered from (M6 step 9) — loop-thread only,
     * the offer half of the chat's cache above.
     */
    private var lastOfferPixels: ByteArray? = null
    private var lastOfferState: OfferPanelState? = null

    /**
     * Whether the panel shows the friend view instead of the
     * chat view (M6 step 11 — docs/M6-CHAT.md) — the friend
     * list, or one request when [friendSessionId] is set.
     * Volatile: the frame loop thread reads it (the pixels
     * provider) while the loop thread writes it (a panel click,
     * the chat view's FRIENDS button); the loop thread also
     * writes it so the next frame's pixels switch at once. The
     * friend view's own state (the open request) is stepped on
     * the loop thread (panel clicks) and read on the loop
     * thread (the pixels provider) — the same thread, so no
     * cross-thread write races it. The log itself ([friendLog])
     * is the region scope's volatile swap.
     */
    @Volatile
    var friendOpen: Boolean = false
        private set

    /**
     * The request the friend view shows, or null for the friend
     * list (M6 step 11) — loop-thread only, like [friendOpen].
     */
    @Volatile
    var friendSessionId: UUID? = null
        private set

    /** The friend view's status line (M6 step 11) — loop-thread only, like the view flags above. */
    private var friendStatus: String = ""
    private var friendStatusError: Boolean = false

    /**
     * The last friend pixels rendered for the panel + the state
     * they were rendered from (M6 step 11) — loop-thread only,
     * the friend half of the chat's cache above.
     */
    private var lastFriendPixels: ByteArray? = null
    private var lastFriendState: FriendPanelState? = null

    /**
     * The script dialogs waiting for an answer (M6 step 29 —
     * docs/M6-SCRIPT-DIALOG.md): every llDialog / llTextBox
     * prompt the region connect delivers, oldest first. The
     * queue is the region scope's volatile swap (the
     * onScriptDialog listener writes it while the loop thread
     * reads it in the pixels provider), and the queue is an
     * immutable value, so one volatile write swaps the whole
     * queue — no torn reads. A fresh login starts an empty
     * queue (a new region is a new conversation); a disconnect
     * clears it with the session.
     */
    @Volatile
    private var scriptDialogs: VrScriptDialogs = VrScriptDialogs.EMPTY

    /**
     * Whether the panel shows the script dialog view instead
     * of whatever was open (M6 step 29): the queue's current
     * dialog, answered or dismissed from here. Volatile: the
     * frame loop thread reads it (the pixels provider) while
     * the loop thread writes it (a panel click) and the region
     * scope writes it (a dialog arriving opens the view); the
     * loop thread also writes it so the next frame's pixels
     * switch at once. The view's own state (the queue) is the
     * region scope's volatile swap above.
     */
    @Volatile
    var dialogOpen: Boolean = false
        private set

    /**
     * Whether the dialog view opened the panel itself (M6 step
     * 29): true when a dialog arrived while no other view had
     * the panel open — the panel was hidden, and the dialog
     * asked a question, so the view summons it. Dismissing or
     * answering the last queued dialog hides the panel again
     * only when this is true; when false the panel falls back
     * to the view that had it open. Volatile: the region scope
     * writes it (a dialog arriving) while the loop thread reads
     * it (closing the view when the queue empties).
     */
    @Volatile
    private var dialogOpenedPanel: Boolean = false

    /** The arrival counter the dialog queue's entries carry (M6 step 29) — region-scope only. */
    private var dialogSeq: Long = 0

    /** The textbox dialog's unsent draft (M6 step 29) — loop-thread only, like the view flag above. */
    private var dialogDraft: String = ""
    private var dialogCursor: Int = 0

    /** The dialog view's status line (M6 step 29) — loop-thread only, like the view flag above. */
    private var dialogStatus: String = ""
    private var dialogStatusError: Boolean = false

    /**
     * The last dialog pixels rendered for the panel + the state
     * they were rendered from (M6 step 29) — loop-thread only,
     * the dialog half of the chat's cache above.
     */
    private var lastDialogPixels: ByteArray? = null
    private var lastDialogState: ScriptDialogPanelState? = null

    /**
     * The script permission requests waiting for an answer
     * (M6 step 30 — docs/M6-SCRIPT-QUESTION.md): every
     * llRequestPermissions prompt the region connect
     * delivers, oldest first. The queue is the region
     * scope's volatile swap (the onScriptQuestion listener
     * writes it while the loop thread reads it in the pixels
     * provider), and the queue is an immutable value, so one
     * volatile write swaps the whole queue — no torn reads.
     * A fresh login starts an empty queue (a new region is a
     * new conversation); a disconnect clears it with the
     * session.
     */
    @Volatile
    private var scriptQuestions: VrScriptQuestions = VrScriptQuestions.EMPTY

    /**
     * Whether the panel shows the script permission view
     * instead of whatever was open (M6 step 30): the queue's
     * current request, granted or denied from here.
     * Volatile: the frame loop thread reads it (the pixels
     * provider) while the loop thread writes it (a panel
     * click) and the region scope writes it (a request
     * arriving opens the view); the loop thread also writes
     * it so the next frame's pixels switch at once. The
     * view's own state (the queue) is the region scope's
     * volatile swap above.
     */
    @Volatile
    var questionOpen: Boolean = false
        private set

    /**
     * Whether the question view opened the panel itself (M6
     * step 30): true when a request arrived while no other
     * view had the panel open — the panel was hidden, and
     * the object asked for permissions, so the view summons
     * it. Answering the last queued request hides the panel
     * again only when this is true; when false the panel
     * falls back to the view that had it open. Volatile: the
     * region scope writes it (a request arriving) while the
     * loop thread reads it (closing the view when the queue
     * empties).
     */
    @Volatile
    private var questionOpenedPanel: Boolean = false

    /** The arrival counter the question queue's entries carry (M6 step 30) — region-scope only. */
    private var questionSeq: Long = 0

    /** The question view's status line (M6 step 30) — loop-thread only, like the view flag above. */
    private var questionStatus: String = ""
    private var questionStatusError: Boolean = false

    /**
     * The last question pixels rendered for the panel + the
     * state they were rendered from (M6 step 30) —
     * loop-thread only, the question half of the chat's
     * cache above.
     */
    private var lastQuestionPixels: ByteArray? = null
    private var lastQuestionState: ScriptQuestionPanelState? = null

    /**
     * The objects muted this login (M6 step 35 —
     * docs/M6-MUTE.md): the object ids the wearer muted
     * from the dialog or question view. The region scope
     * reads it (the dialog / question listeners drop a
     * muted object's arrivals before they enqueue) while
     * the loop thread writes it (a MUTE tap), so one
     * volatile write swaps the whole set — the same
     * discipline as the dialog and question queues. A
     * fresh login starts unmuted; a region crossing
     * keeps the set (it belongs to the account, not the
     * region).
     */
    @Volatile
    private var mutedObjects: VrMute = VrMute.EMPTY

    /** The last object muted this login, for the flat status line (M6 step 35) — loop-thread only. */
    private var muteStatus: String = ""

    /**
     * The muted objects' best-known names (M6 step 37 —
     * docs/M6-MUTE-LIST.md): the grid's name per muted
     * object id — from the seed's entries, or from the
     * dialog / permission request the wearer muted from.
     * The set is the record, this map is only labels, so
     * one volatile write swaps the whole map — the same
     * discipline as [mutedObjects]. The seed callback
     * writes it (region scope); the pixels provider reads
     * it (frame loop thread); the loop thread writes it
     * (a MUTE tap).
     */
    @Volatile
    private var mutedObjectNames: Map<UUID, String> = emptyMap()

    /**
     * The muted residents' best-known names (M6 step 53
     * — docs/M6-MUTE-RESIDENT.md): the grid's name per
     * muted resident id — from the seed's entries, or
     * from the profile the wearer muted from. The same
     * label-only rule as [mutedObjectNames]: the set is
     * the record, this map is only labels. Same
     * volatile-swap discipline as [mutedObjects].
     */
    @Volatile
    private var mutedResidentNames: Map<UUID, String> = emptyMap()

    /**
     * The muted groups' best-known names (M6 step 63
     * — docs/M6-MUTE-GROUP.md): the grid's name per
     * muted group id — from the seed's entries, or
     * from the session the wearer muted from. The same
     * label-only rule as [mutedObjectNames]: the set is
     * the record, this map is only labels. Same
     * volatile-swap discipline as [mutedObjects].
     */
    @Volatile
    private var mutedGroupNames: Map<UUID, String> = emptyMap()

    /**
     * The muted objects whose grid send failed (M6 step
     * 37): a mute made in VR whose `UpdateMuteListEntry`
     * never reached the simulator is local-only for this
     * login — the detail view says so ("THIS VIEWER
     * ONLY") instead of claiming a mute the grid does
     * not have. A seeded id is synced by definition, so
     * the seed clears it here; a successful unmute drops
     * it. Same volatile-swap discipline as [mutedObjects].
     */
    @Volatile
    private var unsyncedMuteIds: Set<UUID> = emptySet()

    /**
     * Whether the panel shows the mute-list view instead
     * of the inventory view (M6 step 37 —
     * docs/M6-MUTE-LIST.md) — the muted objects and
     * residents (step 53), with unmute. A sub-view of the inventory view: the
     * inventory stays open underneath (the pixels
     * provider checks this flag first, the click
     * dispatch too), and BACK from the list returns to
     * it. Volatile: the frame loop thread reads it (the
     * pixels provider) while the loop thread writes it
     * (a panel click, the inventory view's MUTED button).
     */
    @Volatile
    var muteListOpen: Boolean = false
        private set

    /**
     * The muted object whose detail the mute-list view
     * shows, or null for the list (M6 step 37) —
     * loop-thread only, like [muteListOpen]. A detail
     * whose object left the set falls back to the list,
     * never a dead view.
     */
    @Volatile
    var muteListRowId: UUID? = null
        private set

    /** The mute-list view's status line (M6 step 37) — loop-thread only, like the view flags above. */
    private var muteListStatus: String = ""
    private var muteListStatusError: Boolean = false

    /**
     * The last mute-list pixels rendered for the panel + the
     * state they were rendered from (M6 step 37) —
     * loop-thread only, the mute-list half of the
     * inventory's cache above.
     */
    private var lastMuteListPixels: ByteArray? = null
    private var lastMuteListState: MuteListPanelState? = null

    /**
     * Whether the panel shows the inventory view instead of
     * the chat view (M6 step 14 — docs/M6-INVENTORY.md) — one
     * folder's entries, or the root when [inventoryFolderId]
     * is null. Volatile: the frame loop thread reads it (the
     * pixels provider) while the loop thread writes it (a panel
     * click, the chat view's INVENTORY button); the loop thread
     * also writes it so the next frame's pixels switch at once.
     * The view's own state (the open folder) is stepped on the
     * loop thread (panel clicks) and read on the loop thread
     * (the pixels provider) — the same thread, so no
     * cross-thread write races it. The inventory itself
     * ([inventory]) is the region scope's volatile swap.
     */
    @Volatile
    var inventoryOpen: Boolean = false
        private set

    /**
     * The folder the inventory view shows, or null for the
     * root (M6 step 14) — loop-thread only, like
     * [inventoryOpen]. The root's id lives on the inventory
     * itself; null here means "whatever the root is".
     */
    @Volatile
    var inventoryFolderId: UUID? = null
        private set

    /** The inventory view's status line (M6 step 14) — loop-thread only, like the view flags above. */
    private var inventoryStatus: String = ""
    private var inventoryStatusError: Boolean = false

    /**
     * The inventory delete arm (M6 step 38 —
     * docs/M6-INVENTORY.md): whether DELETE is latched and
     * which item id waits for its confirming second tap.
     * Loop-thread only, like the view flags above — the
     * pixels provider reads it, panel clicks step it, a
     * fresh login disarms it.
     */
    private var inventoryDelete: InventoryDelete = InventoryDelete.EMPTY

    /**
     * The inventory move arm (M6 step 40 —
     * docs/M6-INVENTORY.md): whether MOVE is latched and
     * which item id is picked for its destination folder.
     * Loop-thread only, like the view flags above — the
     * pixels provider reads it, panel clicks step it, a
     * fresh login disarms it.
     */
    private var inventoryMove: InventoryMove = InventoryMove.EMPTY

    /**
     * The inventory copy arm (M6 step 44 —
     * docs/M6-INVENTORY.md): whether COPY is latched and
     * which item id is picked for its destination folder.
     * Loop-thread only, like the view flags above — the
     * pixels provider reads it, panel clicks step it, a
     * fresh login disarms it.
     */
    private var inventoryCopy: InventoryCopy = InventoryCopy.EMPTY

    /**
     * The inventory give arm (M6 step 45 —
     * docs/M6-INVENTORY.md): whether GIVE is latched and
     * which item id is picked for its recipient.
     * Loop-thread only, like the view flags above — the
     * pixels provider reads it, panel clicks step it, a
     * fresh login disarms it.
     */
    private var inventoryGive: InventoryGive = InventoryGive.EMPTY

    /**
     * The inventory rename arm (M6 step 41 —
     * docs/M6-INVENTORY.md): whether RENAME is latched and
     * which item id waits for its new name. Loop-thread
     * only, like the view flags above — the pixels provider
     * reads it, panel clicks step it, a fresh login disarms
     * it.
     */
    private var inventoryRename: InventoryRename = InventoryRename.EMPTY

    /**
     * The rename draft (M6 step 41): the new name the VR
     * keyboard is typing for the pending item, with its
     * caret — the chat draft's pattern, pure loop-thread
     * state (no EditText behind it). The draft never
     * exceeds the 63-character name cap: the keyboard
     * branch trims it as it is typed.
     */
    private var renameDraft: String = ""
    private var renameCursor: Int = 0

    /**
     * The inventory new-folder arm (M6 step 42 —
     * docs/M6-INVENTORY.md): whether NEW FOLDER is latched.
     * Loop-thread only, like the view flags above — the
     * pixels provider reads it, panel clicks step it, a
     * fresh login disarms it.
     */
    private var inventoryFolderCreate: InventoryFolderCreate = InventoryFolderCreate.EMPTY

    /**
     * The new-folder draft (M6 step 42): the name the VR
     * keyboard is typing for the folder to create, with its
     * caret — the rename draft's pattern, pure loop-thread
     * state (no EditText behind it). The draft never
     * exceeds the 63-character name cap: the keyboard
     * branch trims it as it is typed.
     */
    private var newFolderDraft: String = ""
    private var newFolderCursor: Int = 0

    /**
     * Whether the panel shows the move-folder picker
     * instead of the inventory view (M6 step 40) — the
     * destination folders for the picked item. A sub-view
     * of the inventory view: the inventory stays open
     * underneath (the pixels provider checks this flag
     * first, the click dispatch too), and BACK from the
     * picker returns to it with the pick standing. Volatile:
     * the frame loop thread reads it (the pixels provider)
     * while the loop thread writes it (a panel click, an
     * item row tap while the move arm is latched).
     */
    @Volatile
    var moveFolderOpen: Boolean = false
        private set
    private var moveFolderPage: Int = 0

    /** The move-folder picker's status line (M6 step 40) — loop-thread only, like the view flags above. */
    private var moveFolderStatus: String = ""
    private var moveFolderStatusError: Boolean = false

    /**
     * The last move-folder pixels rendered for the panel +
     * the state they were rendered from (M6 step 40) —
     * loop-thread only, the move-folder half of the
     * inventory's cache above.
     */
    private var lastMoveFolderPixels: ByteArray? = null
    private var lastMoveFolderState: MoveFolderPanelState? = null

    /**
     * Whether the panel shows the copy-folder picker
     * instead of the inventory view (M6 step 44) — the
     * destination folders for the picked item, the move
     * picker's shape with a "COPY TO" title. A sub-view of
     * the inventory view: the inventory stays open
     * underneath (the pixels provider checks this flag
     * first, the click dispatch too), and BACK from the
     * picker returns to it with the pick standing. Volatile:
     * the frame loop thread reads it (the pixels provider)
     * while the loop thread writes it (a panel click, an
     * item row tap while the copy arm is latched).
     */
    @Volatile
    var copyFolderOpen: Boolean = false
        private set
    private var copyFolderPage: Int = 0

    /** The copy-folder picker's status line (M6 step 44) — loop-thread only, like the view flags above. */
    private var copyFolderStatus: String = ""
    private var copyFolderStatusError: Boolean = false

    /**
     * The last copy-folder pixels rendered for the panel +
     * the state they were rendered from (M6 step 44) —
     * loop-thread only, the copy-folder half of the
     * inventory's cache above.
     */
    private var lastCopyFolderPixels: ByteArray? = null
    private var lastCopyFolderState: MoveFolderPanelState? = null

    /**
     * Whether the panel shows the give-recipient picker
     * instead of the inventory view (M6 step 45) — the
     * nearby residents for the picked item, the move
     * picker's shape with a "GIVE TO" title. A sub-view of
     * the inventory view: the inventory stays open
     * underneath (the pixels provider checks this flag
     * first, the click dispatch too), and BACK from the
     * picker returns to it with the pick standing. Volatile:
     * the frame loop thread reads it (the pixels provider)
     * while the loop thread writes it (a panel click, an
     * item row tap while the give arm is latched).
     */
    @Volatile
    var giveRecipientOpen: Boolean = false
        private set
    private var giveRecipientPage: Int = 0

    /** The give-recipient picker's status line (M6 step 45) — loop-thread only, like the view flags above. */
    private var giveRecipientStatus: String = ""
    private var giveRecipientStatusError: Boolean = false

    /**
     * The last give-recipient pixels rendered for the panel +
     * the state they were rendered from (M6 step 45) —
     * loop-thread only, the give-recipient half of the
     * inventory's cache above.
     */
    private var lastGiveRecipientPixels: ByteArray? = null
    private var lastGiveRecipientState: GiveRecipientPanelState? = null

    /**
     * The folder whose contents a fetch is in flight for, or
     * null when none is (M6 step 14) — written by the loop
     * thread when it launches a fetch and by the region scope
     * when the fetch lands or fails, so the pixels provider
     * can say "LOADING..." while the folder fills in. Volatile
     * for that cross-thread read; only ever one folder at a
     * time — a second open retires the first fetch's flag, and
     * the merge still lands (it is keyed by folder id).
     */
    @Volatile
    private var inventoryLoadingFolder: UUID? = null

    /**
     * The last inventory pixels rendered for the panel + the
     * state they were rendered from (M6 step 14) —
     * loop-thread only, the inventory half of the chat's cache
     * above.
     */
    private var lastInventoryPixels: ByteArray? = null
    private var lastInventoryState: InventoryPanelState? = null

    /**
     * Whether the panel shows the teleport view instead of
     * the chat view (M6 step 19 — docs/M6-TELEPORT.md) — a
     * region name + coordinates, or home. Volatile: the frame
     * loop thread reads it (the pixels provider) while the loop
     * thread writes it (a panel click, the chat view's TELEPORT
     * button); the loop thread also writes it so the next
     * frame's pixels switch at once. The view's own state (the
     * form) is stepped on the loop thread (panel clicks) and
     * read on the loop thread (the pixels provider) — the same
     * thread, so no cross-thread write races it. The status is
     * written by the region scope too (the teleport listeners),
     * so it is volatile for that cross-thread read.
     */
    @Volatile
    var teleportOpen: Boolean = false
        private set

    /** The teleport form's four texts + carets (M6 step 19) — loop-thread only, like the chat draft. */
    private var teleportForm: TeleportForm = TeleportForm()

    /** The teleport view's status line (M6 step 19) — loop-thread + region scope, like the inventory's loading flag. */
    @Volatile
    private var teleportStatus: String = ""
    @Volatile
    private var teleportStatusError: Boolean = false

    /**
     * The last teleport pixels rendered for the panel + the
     * state they were rendered from (M6 step 19) —
     * loop-thread only, the teleport half of the chat's cache
     * above.
     */
    private var lastTeleportPixels: ByteArray? = null
    private var lastTeleportState: TeleportPanelState? = null

    /**
     * The landmark picker (M6 step 21 —
     * docs/M6-TELEPORT.md): a sub-view of the teleport view
     * — it replaces the form while open, and BACK returns to
     * it. [landmarkOpen] is volatile because the teleport
     * listeners read it (through [setTeleportStatus]) from
     * the region scope; the page + the pixel cache are
     * loop-thread only, like the teleport form. The picker's
     * status is its own pair ([landmarkStatus] /
     * [landmarkStatusError]) — the loading + folder refusals
     * belong to the picker, not the form — and the teleport
     * listeners write whichever view is open, through
     * [setTeleportStatus], so a landmark teleport's arrival
     * lands on the picker when it is open and on the form
     * when the wearer already went back.
     */
    @Volatile
    var landmarkOpen: Boolean = false
        private set
    private var landmarkPage: Int = 0
    @Volatile
    private var landmarkStatus: String = ""
    @Volatile
    private var landmarkStatusError: Boolean = false

    /**
     * Whether the Landmarks folder's contents are being
     * fetched (M6 step 21) — loop-thread + region scope, like
     * the inventory's loading flag. While true the picker
     * draws "LOADING..." instead of rows.
     */
    @Volatile
    private var landmarkLoading: Boolean = false

    /**
     * The landmark create arm + draft (M6 step 77 —
     * docs/M6-LANDMARK-CREATE.md): NEW LANDMARK latches the
     * arm and opens the VR keyboard on the LANDMARK field,
     * prefilled with the current region name; DONE returns
     * with the draft standing, and a tap on NEW LANDMARK
     * applies it. Loop-thread only, like the new-folder
     * draft; a fresh login clears both with the picker.
     */
    private var landmarkCreate: LandmarkCreate = LandmarkCreate.EMPTY
    private var landmarkDraft: String = ""
    private var landmarkCursor: Int = 0

    /** The last landmark-picker pixels rendered + the state they were rendered from (M6 step 21). */
    private var lastLandmarkPixels: ByteArray? = null
    private var lastLandmarkState: LandmarkPanelState? = null

    /**
     * The teleport history (M6 step 60 —
     * docs/M6-TELEPORT-HISTORY.md): the destinations this
     * login arrived at, newest first. [teleportHistory] is
     * volatile because the arrival listeners write it from
     * the region scope while the pixels provider reads it on
     * the loop thread — one volatile swap per arrival, the
     * same pattern as the lure log. The history picker
     * ([historyOpen]) is a sub-view of the teleport view —
     * it replaces the form while open, and BACK returns to
     * it; the page + the pixel cache are loop-thread only,
     * like the landmark picker. The picker has no status of
     * its own: nothing about it is asynchronous, so its
     * status line stays blank and the form view's status
     * carries the "FILLED IN <region>" confirmation after a
     * row tap.
     */
    @Volatile
    private var teleportHistory: TeleportHistory = TeleportHistory.EMPTY
    @Volatile
    var historyOpen: Boolean = false
        private set
    private var historyPage: Int = 0

    /** The last history-picker pixels rendered + the state they were rendered from (M6 step 60). */
    private var lastHistoryPixels: ByteArray? = null
    private var lastHistoryState: TeleportHistoryPanelState? = null

    /**
     * The sit view (M6 step 31 — docs/M6-SIT.md): a sub-view
     * of the teleport view — it replaces the form while open,
     * and BACK returns to it. [sitOpen] is volatile because the
     * pixels provider reads it on the loop thread while panel
     * clicks write it on the same thread and the login / Exit
     * VR paths write it from the UI thread; the pose + the
     * pixel cache are loop-thread only, except the pose is
     * also read by the flat status line ([sitLine]) from the UI
     * thread, so it is volatile too. The status is written by
     * the loop thread only (a panel click) — never by the
     * region scope, since the sit sends answer at once.
     */
    @Volatile
    var sitOpen: Boolean = false
        private set
    @Volatile
    private var sitState: VrSitState = VrSitState.EMPTY
    private var sitStatus: String = ""
    private var sitStatusError: Boolean = false

    /** The last sit pixels rendered + the state they were rendered from (M6 step 31). */
    private var lastSitPixels: ByteArray? = null
    private var lastSitState: SitPanelState? = null

    /**
     * Whether the panel shows the teleport-lure view instead
     * of the teleport view (M6, step 47 —
     * docs/M6-TELEPORT-LURE.md) — the lure list, or one lure
     * when [lureSessionId] is set. Volatile: the frame loop
     * thread reads it (the pixels provider) while the loop
     * thread writes it (a panel click, the teleport view's
     * LURES button); the loop thread also writes it so the
     * next frame's pixels switch at once. The lure view's own
     * state (the open lure) is stepped on the loop thread
     * (panel clicks) and read on the loop thread (the pixels
     * provider) — the same thread, so no cross-thread write
     * races it. The log itself ([lureLog]) is the region
     * scope's volatile swap.
     */
    @Volatile
    var lureOpen: Boolean = false
        private set

    /**
     * The lure the lure view shows, or null for the lure
     * list (M6, step 47) — loop-thread only, like [lureOpen].
     */
    @Volatile
    var lureSessionId: UUID? = null
        private set

    /** The lure view's status line (M6, step 47) — loop-thread only, like the view flags above. */
    private var lureStatus: String = ""
    private var lureStatusError: Boolean = false

    /**
     * The last lure pixels rendered for the panel + the state
     * they were rendered from (M6, step 47) — loop-thread
     * only, the lure half of the teleport's cache above.
     */
    private var lastLurePixels: ByteArray? = null
    private var lastLureState: LurePanelState? = null

    /**
     * Whether the group-invite view is open (M6, step 51 —
     * docs/M6-GROUP-INVITES.md): the invite list, or one
     * invitation when one is open — a sub-view of the group
     * view (the group list stays open underneath, like the
     * lure view over the teleport view). Volatile, like
     * [lureOpen]: the view is opened from the group list's
     * INVITES button (the loop thread, a panel click) and
     * closed by the fresh-login clear (the UI thread) — the
     * group view's own state (the open session) is stepped on
     * the loop thread (panel clicks) and read on the loop
     * thread (the pixels provider) — the same thread, so no
     * cross-thread write races it. The log itself
     * ([groupInviteLog]) is the region scope's volatile swap.
     */
    @Volatile
    var groupInviteOpen: Boolean = false
        private set

    /**
     * The invitation the invite view shows, or null for the
     * invite list (M6, step 51) — loop-thread only, like
     * [groupInviteOpen].
     */
    @Volatile
    var groupInviteSessionId: UUID? = null
        private set

    /** The invite view's status line (M6, step 51) — loop-thread only, like the view flags above. */
    private var groupInviteStatus: String = ""
    private var groupInviteStatusError: Boolean = false

    /**
     * The invitations whose capability answer is in flight
     * (M6, step 51): an offline invitation's AcceptGroupInvite
     * / DeclineGroupInvite POST runs on the region scope, and
     * a second tap in that window would send the answer twice
     * — the set is the guard (the view's buttons draw dimmed
     * and are inert for an id in it). Volatile, like the log:
     * the loop thread adds the id on the tap, the region scope
     * removes it when the POST lands, and the model is an
     * immutable set, so one volatile write swaps the whole set
     * — no torn reads. A fresh login clears it with the log.
     */
    @Volatile
    private var groupInviteAnswering: Set<UUID> = emptySet()

    /**
     * The last invite pixels rendered for the panel + the state
     * they were rendered from (M6, step 51) — loop-thread
     * only, the invite half of the group's cache above.
     */
    private var lastGroupInvitePixels: ByteArray? = null
    private var lastGroupInviteState: GroupInvitePanelState? = null

    /**
     * Whether the group-membership view is open (M6, step 55 —
     * docs/M6-GROUP-MEMBERSHIP.md): the membership list, or
     * one group's detail when one is open — a sub-view of the
     * group view (the group list stays open underneath, like
     * the lure view over the teleport view). Volatile, like
     * [groupInviteOpen]: the view is opened from the group
     * list's MEMBERSHIP button (the loop thread, a panel
     * click) and closed by the fresh-login clear (the UI
     * thread) — the group view's own state (the open
     * membership, the page) is stepped on the loop thread
     * (panel clicks) and read on the loop thread (the pixels
     * provider) — the same thread, so no cross-thread write
     * races it. The list itself ([groupMembership]) is the
     * region scope's volatile swap.
     */
    @Volatile
    var groupMembershipOpen: Boolean = false
        private set

    /**
     * The group the membership view shows, or null for the
     * membership list (M6, step 55) — loop-thread only, like
     * [groupMembershipOpen].
     */
    @Volatile
    var membershipGroupId: UUID? = null
        private set

    /** The membership list's page (M6, step 55) — loop-thread only, like the view flags above. */
    private var membershipPage: Int = 0

    /** The membership view's status line (M6, step 55) — loop-thread only, like the view flags above. */
    private var membershipStatus: String = ""
    private var membershipStatusError: Boolean = false

    /**
     * The last membership pixels rendered for the panel + the
     * state they were rendered from (M6, step 55) —
     * loop-thread only, the membership half of the group's
     * cache above.
     */
    private var lastMembershipPixels: ByteArray? = null
    private var lastMembershipState: MembershipPanelState? = null

    /**
     * Whether the group-notices view is open (M6, step 57 —
     * docs/M6-GROUP-NOTICES.md): the notice list for one
     * group, or one notice when one is open — a sub-view of
     * the membership detail (the membership view stays open
     * underneath, like the membership view over the group
     * view). Volatile, like [groupMembershipOpen]: the view
     * is opened from the membership detail's NOTICES button
     * (the loop thread, a panel click) and closed by the
     * fresh-login clear (the UI thread) — the view's own
     * state (the open notice, the page) is stepped on the
     * loop thread (panel clicks) and read on the loop thread
     * (the pixels provider) — the same thread, so no
     * cross-thread write races it. The store itself
     * ([groupNotices]) is the region scope's volatile swap.
     */
    @Volatile
    var groupNoticesOpen: Boolean = false
        private set

    /**
     * The group the notices view shows, or null when it is
     * closed (M6, step 57) — loop-thread only, like
     * [groupNoticesOpen].
     */
    @Volatile
    var noticesGroupId: UUID? = null
        private set

    /** The notice the notices view shows, or null for the notice list (M6, step 57) — loop-thread only. */
    private var noticesNoticeId: UUID? = null

    /** The notices list's page (M6, step 57) — loop-thread only, like the view flags above. */
    private var noticesPage: Int = 0

    /** The notices view's status line (M6, step 57) — loop-thread only, like the view flags above. */
    private var noticesStatus: String = ""
    private var noticesStatusError: Boolean = false

    /**
     * The notice composer, open over the notices list (M6,
     * step 61) — a sub-view of the notices view, like the
     * membership view over the group view: the list stays
     * open underneath, and BACK from the composer returns
     * to it. Loop-thread only, like the view flags above.
     */
    private var noticeComposeOpen: Boolean = false

    /**
     * The composer's drafts (M6, step 61) — the subject and
     * the body with their carets, pure loop-thread state
     * like the chat draft: the keyboard types them on the
     * NOTICE_SUBJECT / NOTICE_BODY fields, and the
     * composer's pixels show them. The drafts stand across
     * close (the chat draft's rule) and across Exit VR,
     * like the notices view itself; they clear on a fresh
     * login, when the group leaves, and on a successful send.
     */
    private var noticeSubjectDraft: String = ""
    private var noticeSubjectCursor: Int = 0
    private var noticeBodyDraft: String = ""
    private var noticeBodyCursor: Int = 0

    /** The composer's status line (M6, step 61) — loop-thread only, like the view flags above. */
    private var noticeComposeStatus: String = ""
    private var noticeComposeStatusError: Boolean = false

    /** The composer's last pixels + the state they were rendered from (M6, step 61) — loop-thread only. */
    private var lastNoticeComposePixels: ByteArray? = null
    private var lastNoticeComposeState: GroupNoticeSendPanelState? = null

    /**
     * The composer's picked attachment (M6, step 62) — the
     * item the next send carries in its bucket, by id and
     * display name, or null when none is picked. Loop-thread
     * only, like the drafts: it stands across close and
     * across Exit VR with them, and clears on a fresh login,
     * when the group leaves, and on a successful send.
     */
    private var noticeAttachment: NoticeAttachment? = null

    /**
     * The attachment picker, open over the composer (M6,
     * step 62) — the move-folder picker's shape over the
     * open inventory folder, nine rows a page. Loop-thread
     * only, like the composer flags above; the picker stands
     * across Exit VR with the composer, and closes on a
     * fresh login, when the group leaves, and when its item
     * is picked.
     */
    private var noticeAttachOpen: Boolean = false
    private var noticeAttachFolderId: UUID? = null
    private var noticeAttachPage: Int = 0
    private var noticeAttachStatus: String = ""
    private var noticeAttachStatusError: Boolean = false

    /** The folder a picker fetch is in flight for (M6, step 62) — the inventory view's `inventoryLoadingFolder` shape. */
    private var noticeAttachLoadingFolder: UUID? = null

    /** The picker's last pixels + the state they were rendered from (M6, step 62) — loop-thread only. */
    private var lastNoticeAttachPixels: ByteArray? = null
    private var lastNoticeAttachState: MoveFolderPanelState? = null

    /**
     * The first-life picture picker, open over the profile
     * view (M6, step 100) — the move-folder picker's shape
     * over the open inventory folder, nine rows a page.
     * Loop-thread only, like the notice-attach picker
     * above; the picker stands across Exit VR with the
     * profile, and closes on a fresh login, when the
     * profile closes, and when its texture is picked.
     */
    private var firstLifePictureOpen: Boolean = false
    private var firstLifePictureFolderId: UUID? = null
    private var firstLifePicturePage: Int = 0
    private var firstLifePictureStatus: String = ""
    private var firstLifePictureStatusError: Boolean = false

    /** The folder a picker fetch is in flight for (M6, step 100) — the inventory view's `inventoryLoadingFolder` shape. */
    private var firstLifePictureLoadingFolder: UUID? = null

    /** The picker's last pixels + the state they were rendered from (M6, step 100) — loop-thread only. */
    private var lastFirstLifePicturePixels: ByteArray? = null
    private var lastFirstLifePictureState: MoveFolderPanelState? = null

    /**
     * The profile picture picker, open over the profile
     * view (M6, step 101) — the first-life picture
     * picker's shape, on the profile picture instead of
     * the first-life one. Loop-thread only, like the
     * first-life picker above; the picker stands across
     * Exit VR with the profile, and closes on a fresh
     * login, when the profile closes, and when its
     * texture is picked.
     */
    private var profilePictureOpen: Boolean = false
    private var profilePictureFolderId: UUID? = null
    private var profilePicturePage: Int = 0
    private var profilePictureStatus: String = ""
    private var profilePictureStatusError: Boolean = false

    /** The folder a picker fetch is in flight for (M6, step 101) — the inventory view's `inventoryLoadingFolder` shape. */
    private var profilePictureLoadingFolder: UUID? = null

    /** The picker's last pixels + the state they were rendered from (M6, step 101) — loop-thread only. */
    private var lastProfilePicturePixels: ByteArray? = null
    private var lastProfilePictureState: MoveFolderPanelState? = null

    /**
     * The groups with a notice-list request out (M6, step
     * 57) — the dedup, so opening the view twice never
     * re-asks for the same group's list: the list is asked
     * for once per view-open for a group with no list, and
     * a request that never went out un-marks the group, so
     * opening the view again retries it (the group-profile
     * discipline, docs/M6-GROUP-PROFILE.md). Loop-thread
     * only, like the view flags above.
     */
    private var noticesListsRequested: Set<UUID> = emptySet()

    /**
     * The notices with a body request out (M6, step 57) —
     * the same dedup, per notice: a body is asked for once
     * per detail-open for a notice with no body, and a
     * request that never went out un-marks the notice.
     * Loop-thread only, like the view flags above.
     */
    private var noticesBodiesRequested: Set<UUID> = emptySet()

    /**
     * The last notices pixels rendered for the panel + the
     * state they were rendered from (M6, step 57) —
     * loop-thread only, the notices half of the membership's
     * cache above.
     */
    private var lastNoticesPixels: ByteArray? = null
    private var lastNoticesState: GroupNoticesPanelState? = null

    /**
     * Whether the group-members view is open (M6, step 66 —
     * docs/M6-GROUP-MEMBERS.md): the member list for one
     * group, or one member when one is open — a sub-view of
     * the membership detail (the membership view stays open
     * underneath, like the membership view over the group
     * view). Volatile, like [groupNoticesOpen]: the view is
     * opened from the membership detail's MEMBERS button
     * (the loop thread, a panel click) and closed by the
     * fresh-login clear (the UI thread) — the view's own
     * state (the open member, the page) is stepped on the
     * loop thread (panel clicks) and read on the loop thread
     * (the pixels provider) — the same thread, so no
     * cross-thread write races it. The store itself
     * ([groupMembers]) is the region scope's volatile swap.
     */
    @Volatile
    var groupMembersOpen: Boolean = false
        private set

    /**
     * The group the members view shows, or null when it is
     * closed (M6, step 66) — loop-thread only, like
     * [groupMembersOpen].
     */
    @Volatile
    var membersGroupId: UUID? = null
        private set

    /** The member the members view shows, or null for the member list (M6, step 66) — loop-thread only. */
    private var membersMemberId: UUID? = null

    /**
     * The role picker for the open member (M6, step 72 —
     * docs/M6-GROUP-ROLE-ASSIGN.md): open while the wearer
     * assigns the open member to roles, with its own page.
     * Loop-thread only, like the view flags above: BACK on
     * the picker returns to the member detail, BACK on the
     * detail closes the picker with it.
     */
    private var rolesAssignOpen: Boolean = false
    private var rolesAssignPage: Int = 0

    /** The members list's page (M6, step 66) — loop-thread only, like the view flags above. */
    private var membersPage: Int = 0

    /** The members view's status line (M6, step 66) — loop-thread only, like the view flags above. */
    private var membersStatus: String = ""
    private var membersStatusError: Boolean = false

    /**
     * The groups with a member-list request out (M6, step
     * 66) — the dedup, so opening the view twice never
     * re-asks for the same group's list: the list is asked
     * for once per view-open for a group with no list, and
     * a request that never went out un-marks the group, so
     * opening the view again retries it (the group-profile
     * discipline, docs/M6-GROUP-PROFILE.md). Loop-thread
     * only, like the view flags above.
     */
    private var membersListsRequested: Set<UUID> = emptySet()

    /**
     * The last members pixels rendered for the panel + the
     * state they were rendered from (M6, step 66) —
     * loop-thread only, the members half of the membership's
     * cache above.
     */
    private var lastGroupMembersPixels: ByteArray? = null
    private var lastGroupMembersState: GroupMembersPanelState? = null

    /**
     * The roles view (M6, step 70): open while the wearer
     * reads one group's roles (the loop thread, a panel
     * click) and closed by the fresh-login clear (the UI
     * thread) — the view's own state (the open role, the
     * page) is stepped on the loop thread (panel clicks) and
     * read on the loop thread (the pixels provider) — the
     * same thread, so no cross-thread write races it. The
     * store itself ([groupRoles]) is the region scope's
     * volatile swap.
     */
    @Volatile
    var groupRolesOpen: Boolean = false
        private set

    /**
     * The group the roles view shows, or null when it is
     * closed (M6, step 70) — loop-thread only, like
     * [groupRolesOpen].
     */
    @Volatile
    var rolesGroupId: UUID? = null
        private set

    /** The role the roles view shows, or null for the role list (M6, step 70) — loop-thread only. */
    private var rolesRoleId: UUID? = null

    /** The roles list's page (M6, step 70) — loop-thread only, like the view flags above. */
    private var rolesPage: Int = 0

    /**
     * The role's powers view (M6, step 71) — open while the
     * wearer reads one role's named powers, with its own
     * page. Loop-thread only, like the view flags above:
     * BACK on the powers view returns to the role detail,
     * BACK on the detail closes the powers view with it.
     */
    private var rolesPowersOpen: Boolean = false
    private var rolesPowersPage: Int = 0

    /** The roles view's status line (M6, step 70) — loop-thread only, like the view flags above. */
    private var rolesStatus: String = ""
    private var rolesStatusError: Boolean = false

    /**
     * The role-delete arm (M6, step 73) — whether DELETE is
     * latched, and which group id + role id wait for their
     * confirming second tap. Loop-thread only, like the view
     * flags above: a fresh login, a leave, or the view
     * closing disarms it outright.
     */
    private var roleDelete: RoleDelete = RoleDelete.EMPTY

    /**
     * The role-rename draft (M6, step 73) — the VR
     * keyboard's ROLE_NAME field, prefilled with the open
     * role's name, with its cursor and the role it belongs
     * to. Loop-thread only, like the view flags above: the
     * draft stands across DONE so the wearer sees the new
     * name before tapping RENAME, and clears on a fresh
     * login, a leave, or the detail closing.
     */
    private var roleRenameDraft: String = ""
    private var roleRenameCursor: Int = 0
    private var roleRenameRoleId: UUID? = null

    /**
     * The role-description / role-title drafts (M6, step
     * 75) — the VR keyboard's ROLE_DESCRIPTION /
     * ROLE_TITLE fields, prefilled with the open role's
     * current text, with their cursors and the roles they
     * belong to. Loop-thread only, like the view flags
     * above: each draft stands across DONE so the wearer
     * sees the new text before tapping DESCRIPTION /
     * TITLE, and clears on a fresh login, a leave, or the
     * detail closing — a separate draft per field, so a
     * description typed after a title never starts
     * prefilled with the title. A blank draft is a real
     * edit here (it clears the field), unlike the rename.
     */
    private var roleDescriptionDraft: String = ""
    private var roleDescriptionCursor: Int = 0
    private var roleDescriptionRoleId: UUID? = null
    private var roleTitleDraft: String = ""
    private var roleTitleCursor: Int = 0
    private var roleTitleRoleId: UUID? = null

    /**
     * The role-creation composer (M6, step 74) — whether
     * the composer / its powers picker is open, the typed
     * name with its cursor, the picked powers, and the
     * picker's page. Loop-thread only, like the view flags
     * above: the draft stands across BACK (the chat draft's
     * rule) and clears on a fresh login, a leave, or a
     * successful create — a new role starts with no powers,
     * so the picker opens on an empty mask.
     */
    private var roleCreateOpen: Boolean = false
    private var roleCreatePickOpen: Boolean = false
    private var roleCreateName: String = ""
    private var roleCreateCursor: Int = 0
    private var roleCreatePowers: RoleCreatePowers = RoleCreatePowers.EMPTY
    private var roleCreatePage: Int = 0

    /**
     * The live role's powers editor (M6, step 76) — whether
     * the editor is open, the draft mask with its cursor's
     * role, and the editor's page. Loop-thread only, like
     * the view flags above: the draft starts at the open
     * role's current mask, stands across BACK to the powers
     * view only while the editor stays open, and clears on
     * a fresh login, a leave, or the detail closing — a
     * draft for a role nobody is looking at anymore never
     * applies to another one.
     */
    private var rolesPowersEditOpen: Boolean = false
    private var rolePowersDraft: RolePowersDraft = RolePowersDraft.EMPTY
    private var rolePowersDraftRoleId: UUID? = null
    private var rolesPowersEditPage: Int = 0

    /**
     * The groups with a role-list request out (M6, step
     * 70) — the dedup, so opening the view twice never
     * re-asks for the same group's list: the list is asked
     * for once per view-open for a group with no list, and
     * a request that never went out un-marks the group, so
     * opening the view again retries it (the group-profile
     * discipline, docs/M6-GROUP-PROFILE.md). Loop-thread
     * only, like the view flags above.
     */
    private var rolesListsRequested: Set<UUID> = emptySet()

    /**
     * The last roles pixels rendered for the panel + the
     * state they were rendered from (M6, step 70) —
     * loop-thread only, the roles half of the membership's
     * cache above.
     */
    private var lastGroupRolesPixels: ByteArray? = null
    private var lastGroupRolesState: GroupRolesPanelState? = null

    /**
     * Writes a teleport result (M6 step 21) to the view that
     * is open: the place-search view's status while it is open
     * (M6, step 120 — the wearer watches a place teleport's
     * outcome where they tapped it), the landmark picker's
     * status while it is open, the teleport view's otherwise.
     * The teleport listeners (start / progress / failure /
     * landing / arrival) and the sends route through here, so
     * a landmark teleport's arrival lands on the picker when
     * the wearer is still looking at it and on the form when
     * they already went back — never on a closed view. The
     * place-search view and the landmark picker never stand
     * open together (both are sub-views of the teleport view,
     * and the click dispatch returns after the first open
     * one), so the order is only a guard.
     */
    private fun setTeleportStatus(status: String, error: Boolean) {
        if (placeSearchOpen) {
            placeSearchStatus = status
            placeSearchStatusError = error
        } else if (landmarkOpen) {
            landmarkStatus = status
            landmarkStatusError = error
        } else {
            teleportStatus = status
            teleportStatusError = error
        }
    }

    /**
     * The item the attachment-point picker is open for (M6
     * step 17 — docs/M6-INVENTORY.md), or null when closed.
     * Loop-thread only, like [inventoryOpen]: the picker is
     * a sub-view of the inventory view — it replaces the
     * folder list while open, and closes back to it.
     */
    private var pointPickerItem: InventoryItem? = null

    /**
     * The picker's page (0-based) over the point list (M6
     * step 17) — loop-thread only, like the item above.
     */
    private var pointPickerPage: Int = 0

    /**
     * The last picker pixels rendered for the panel + the
     * state they were rendered from (M6 step 17) —
     * loop-thread only, the picker half of the inventory
     * cache above.
     */
    private var lastPickerPixels: ByteArray? = null
    private var lastPickerState: AttachmentPickerPanelState? = null

    /**
     * The last capture pixels rendered for the panel + the state
     * they were rendered from (M5 step 4) — loop-thread only, the
     * capture half of the form's cache above.
     */
    private var lastCapturePixels: ByteArray? = null
    private var lastCaptureState: CaptureSettingsState? = null

    /**
     * The wearer's effective capture toggles: the stored toggles
     * resolved against the probed capabilities, fresh on every
     * call — so a flip (or a permission change) takes effect the
     * same frame. Before attach the capabilities are NONE, so
     * everything resolves off; the frame loop only runs after
     * attach.
     */
    fun effectiveCaptureToggles(): CaptureToggles =
        captureToggles.effective(session.captureCapabilities)

    /**
     * The rig's placement in the region for this frame (M2
     * follow-up, docs/M2-RIG-PLACEMENT.md): the avatar's region
     * position (feet, from the region connect) plus the frame
     * rotation — the snap-turn offset from the frame loop's
     * mirrored locomotion intent plus the pose-calibration
     * offset — the same rotation the grid egress applies to the
     * body yaw, so the wearer sees the world from the facing
     * the grid sees. Null when not connected (no region connect
     * yet): the frame loop then renders the verbatim LOCAL pose,
     * the pre-placement behaviour. Read on the loop thread once
     * per iteration; the snap-turn offset is the loop's own
     * mirrored intent (sticky across a failed sample, like the
     * AgentUpdate path), the calibration is the activity's
     * volatile current calibration.
     */
    fun currentRigPlacement(): RigPlacement? {
        val rc = regionConnect ?: return null
        val pos = rc.avatarPosition()
        val offset = (frameLoop?.lastLocomotion?.yawOffsetRadians ?: 0f) +
            poseCalibration.yawOffsetRadians
        return RigPlacement(Vec3(pos[0], pos[1], pos[2]), offset)
    }

    /** Loads the stored capture toggles (SharedPreferences — booleans only). */
    private fun loadCaptureToggles(): CaptureToggles {
        val prefs = getSharedPreferences(CAPTURE_PREFS, Context.MODE_PRIVATE)
        return CaptureToggles.fromPrefs(
            mapOf(
                CaptureToggles.PREFS_EYE_BONES to prefs.getBoolean(CaptureToggles.PREFS_EYE_BONES, false),
                CaptureToggles.PREFS_EYE_LOOK_AT to prefs.getBoolean(CaptureToggles.PREFS_EYE_LOOK_AT, false),
                CaptureToggles.PREFS_FACE to prefs.getBoolean(CaptureToggles.PREFS_FACE, false),
            ),
        )
    }

    /** Persists the stored capture toggles (booleans only). */
    private fun saveCaptureToggles(toggles: CaptureToggles) {
        getSharedPreferences(CAPTURE_PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(CaptureToggles.PREFS_EYE_BONES, toggles.eyeBones)
            .putBoolean(CaptureToggles.PREFS_EYE_LOOK_AT, toggles.eyeLookAt)
            .putBoolean(CaptureToggles.PREFS_FACE, toggles.face)
            .apply()
    }

    /**
     * A [MuteCacheStore] backed by SharedPreferences (M6 step 36 —
     * docs/M6-MUTE-SEED.md): the last downloaded mute list text + its
     * CRC, keyed by agent id, so a cold start asks the simulator
     * with the right CRC instead of re-downloading every login. One
     * entry per agent id: the text under the id itself, the CRC
     * under "<id>_crc". A load whose CRC does not match its text is
     * still returned — the simulator answers MuteListUpdate and the
     * fetch re-downloads, so a torn write self-heals.
     */
    private class SharedPreferencesMuteCacheStore(
        private val prefs: SharedPreferences,
    ) : MuteCacheStore {
        override fun load(agentId: UUID): CachedMuteList? {
            val rawText = prefs.getString(agentId.toString(), null) ?: return null
            return CachedMuteList(rawText, prefs.getLong("${agentId}_crc", 0L))
        }

        override fun save(agentId: UUID, rawText: String, crc: Long) {
            prefs.edit()
                .putString(agentId.toString(), rawText)
                .putLong("${agentId}_crc", crc)
                .apply()
        }
    }

    companion object {
        /** SharedPreferences file for the capture toggles (booleans only). */
        private const val CAPTURE_PREFS = "linkpoint_quest_capture"

        /** SharedPreferences file for the cached mute list (text + CRC). */
        private const val MUTE_CACHE_PREFS = "linkpoint_quest_mute_cache"
    }

    /** The scope the region connect runs on (IO: sockets + handshake waits). */
    private val regionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * The Filament stereo renderer (M2 renderer step): created on
     * Enter VR after the swapchains, destroyed on Exit VR. Null
     * outside a VR session. The renderer owns its Vulkan engine
     * and the synced world scene — see
     * `render/FilamentStereoRenderer.kt` and docs/M2-FILAMENT.md.
     * In zero-copy mode (docs/M2-ZEROCOPY-PART2.md) the engine is
     * the one built on the XR platform and the renderer draws
     * straight into the swapchain images; in copy mode it owns a
     * fresh engine and renders into offscreen targets for the copy
     * pipeline. Either way the renderer is destroyed before the
     * platform on Exit VR — an Engine must never outlive its
     * platform. The frame loop drives it per frame; until a real
     * Quest runs it, everything is UNVERIFIED-ON-DEVICE.
     */
    var renderer: FilamentStereoRenderer? = null
        private set

    /**
     * The per-frame copy pipeline (M2 copy step): created on Enter
     * VR with the renderer, destroyed (nulled) on Exit VR. Null
     * outside a VR session. It wires the renderer's read-back to
     * the native copy through the driver's copy hook — the frame
     * loop calls it every rendered frame.
     */
    var copyPipeline: EyeCopyPipeline? = null
        private set

    /**
     * The frame loop (M2 frame-loop step): created on Enter VR
     * after the session begins, runs on its own thread until Exit
     * VR asks it to stop. Null outside a VR session.
     */
    var frameLoop: FrameLoop? = null
        private set

    /** The stereo frame driver the loop drives; null outside a VR session. */
    var frameDriver: StereoFrameDriver? = null
        private set

    /** The loop's worker thread; null outside a VR session. */
    var frameLoopThread: Thread? = null
        private set

    private lateinit var session: QuestVrSession
    private lateinit var statusView: TextView
    private lateinit var vrButton: Button
    private lateinit var vrStatusView: TextView
    private lateinit var userField: EditText
    private lateinit var passwordField: EditText
    private lateinit var gridField: EditText
    private lateinit var startField: EditText
    private lateinit var mfaField: EditText
    private lateinit var tosBox: CheckBox
    private lateinit var criticalBox: CheckBox
    private lateinit var loginButton: Button
    private lateinit var loginStatusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // The wearer's stored capture toggles (M5 step 4): the
        // panel's capture view flips them, the frame loop
        // consumes the effective value. A first run loads all
        // off — the proposed default, Joe to confirm.
        captureToggles = loadCaptureToggles()

        // The real M1 login binding: trunk LoginClient over plain
        // java.net HTTP, per-install device id, this shell's version.
        coreLogin = TrunkCoreLogin(
            http = UrlConnectionHttp(),
            deviceId = questDeviceId(this),
            viewerVersion = QuestBuildInfo.VERSION_NAME,
            loadMfaHash = { loadQuestMfaHash(this) },
            saveMfaHash = { saveQuestMfaHash(this, it) },
        )

        session = QuestVrSession(
            runtimeProbe, questProbe, nativeSession, nativeSwapchain, nativeFrame,
            nativeSample, nativeQuad, nativeFace,
            // The M3 capture permissions, read live at attach time
            // (the OS permission can be granted between probe and
            // attach; the resolver treats a null as unknown).
            capturePermissions = {
                CapturePermissions(
                    eyeTracking = eyeTrackingPermissionGranted(this),
                    handTracking = handTrackingPermissionGranted(this),
                    bodyTracking = bodyTrackingPermissionGranted(this),
                    faceTracking = faceTrackingPermissionGranted(this),
                )
            },
        )
        session.probeRuntime()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        statusView = TextView(this).apply { textSize = 18f }
        root.addView(statusView, fullWidth())
        vrButton = Button(this).apply {
            text = "Enter VR"
            setOnClickListener { onVrClicked() }
        }
        root.addView(vrButton, fullWidth())
        vrStatusView = TextView(this).apply { setPadding(0, 8, 0, 0) }
        root.addView(vrStatusView, fullWidth())
        root.addView(TextView(this).apply {
            text = "Log in"
            textSize = 22f
            setPadding(0, 32, 0, 8)
        }, fullWidth())

        userField = EditText(this).apply { hint = "Avatar name (First Last)" }
        root.addView(userField, fullWidth())
        passwordField = EditText(this).apply {
            hint = "Password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        root.addView(passwordField, fullWidth())
        gridField = EditText(this).apply {
            hint = "Grid (agni, aditi, osgrid, kitely)"
            setText("agni")
        }
        root.addView(gridField, fullWidth())
        startField = EditText(this).apply {
            hint = "Start (last, home, or uri:Region&x&y&z)"
            setText("last")
        }
        root.addView(startField, fullWidth())
        mfaField = EditText(this).apply {
            hint = "MFA code (only if the grid asks for one)"
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        root.addView(mfaField, fullWidth())
        tosBox = CheckBox(this).apply { text = "I accept the Terms of Service" }
        root.addView(tosBox, fullWidth())
        criticalBox = CheckBox(this).apply { text = "I have read the grid's critical message" }
        root.addView(criticalBox, fullWidth())

        loginButton = Button(this).apply {
            text = "Log in"
            setOnClickListener { onLoginClicked() }
        }
        root.addView(loginButton, fullWidth())
        loginStatusView = TextView(this).apply { setPadding(0, 16, 0, 0) }
        root.addView(loginStatusView, fullWidth())

        // The VR panel's form snapshot (M4 step 4): every edit +
        // checkbox toggle re-snapshots on the UI thread, so the
        // panel's pixels follow the flat form live. One shared
        // watcher — it only needs to know something changed.
        val formWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) { refreshFormSnapshot() }
        }
        userField.addTextChangedListener(formWatcher)
        passwordField.addTextChangedListener(formWatcher)
        gridField.addTextChangedListener(formWatcher)
        startField.addTextChangedListener(formWatcher)
        mfaField.addTextChangedListener(formWatcher)
        tosBox.setOnCheckedChangeListener { _, _ -> refreshFormSnapshot() }
        criticalBox.setOnCheckedChangeListener { _, _ -> refreshFormSnapshot() }
        refreshFormSnapshot()

        setContentView(root)
        renderStatus()
    }

    override fun onDestroy() {
        // The circuit must not outlive the activity: stop the
        // loops, close the socket, drop the scope.
        regionConnect?.disconnect()
        regionScope.cancel()
        super.onDestroy()
    }

    private fun fullWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT,
    )

    /**
     * Re-snapshots the flat login form into [formSnapshot] (M4
     * step 4) — UI thread only. The focus follows the flat focus
     * when it is on a form field; when it is elsewhere (the VR
     * button, nothing) the last VR-set focus stands, so the
     * panel's focus ring does not vanish when the wearer looks
     * away from the form. The hover is loop-thread state — the
     * pixels provider overwrites it per frame, so the refresh
     * keeps the snapshot's (stale) one.
     */
    private fun refreshFormSnapshot() {
        val focusedField = when (currentFocus) {
            userField -> LoginFormField.USERNAME
            passwordField -> LoginFormField.PASSWORD
            gridField -> LoginFormField.GRID
            startField -> LoginFormField.START
            mfaField -> LoginFormField.MFA
            loginButton -> LoginFormField.LOGIN
            tosBox -> LoginFormField.TOS
            criticalBox -> LoginFormField.CRITICAL
            else -> formSnapshot.focused
        }
        formSnapshot = LoginFormState(
            username = userField.text.toString(),
            password = passwordField.text.toString(),
            grid = gridField.text.toString(),
            start = startField.text.toString(),
            mfa = mfaField.text.toString(),
            tosAccepted = tosBox.isChecked,
            criticalRead = criticalBox.isChecked,
            focused = focusedField,
            hover = formSnapshot.hover,
            status = loginStatusView.text.toString(),
            statusError = formStatusError,
            loggingIn = loggingIn,
            // Each text field's caret (M4 step 7) — the VR
            // keyboard draws it. A field with no selection
            // reads as the end of its text, never -1.
            cursors = mapOf(
                LoginFormField.USERNAME to caretOf(userField),
                LoginFormField.PASSWORD to caretOf(passwordField),
                LoginFormField.GRID to caretOf(gridField),
                LoginFormField.START to caretOf(startField),
                LoginFormField.MFA to caretOf(mfaField),
            ),
        )
    }

    /** A field's caret position for the snapshot — its selection start, or the end when there is none. */
    private fun caretOf(field: EditText): Int =
        field.selectionStart.takeIf { it >= 0 } ?: field.text.length

    /**
     * The panel's pixels for this frame (M4 step 4) — loop thread
     * only (the panel controller calls it from `layerForFrame`).
     * The live hover rides the snapshot (the pointer's hit, when
     * a hand hovers); an unchanged state returns the cached
     * frame, so a static form costs no re-render. Null when no
     * panel is up — the controller then falls back to the
     * placeholder fill. While the VR keyboard is up (M4 step 5)
     * the panel shows the keyboard's pixels instead of the form's
     * — same panel, same swapchain, same provider — with the
     * keyboard's own cache. While the capture view is up (M5 step
     * 4) it shows the capture settings' pixels instead, with
     * their own cache. The capture view wins over the keyboard:
     * opening it closes the keyboard, and vice versa. While the
     * chat view is up (M6 step 2) it shows the chat log + the
     * composer's pixels instead, with their own cache — the
     * keyboard, opened from the composer's box, types the chat
     * draft instead of a form field while it is up. While the IM
     * view is up (M6 step 4) it shows the thread list's or one
     * thread's pixels instead, with their own cache — the
     * keyboard, opened from the thread's composer, types the IM
     * draft instead of a form field while it is up.
     */
    private fun formPixelsForFrame(): ByteArray? {
        val panel = panelController ?: return null
        val hover = frameLoop?.lastPanelPointer?.let { pointer ->
            if (pointer.hovering && pointer.hit != null) {
                LoginFormHover(pointer.hit.u, pointer.hit.v)
            } else {
                null
            }
        }
        if (captureOpen) {
            val caps = session.captureCapabilities
            val state = CaptureSettingsState(
                toggles = captureToggles,
                eyeCapability = caps.eyeTracking,
                faceCapability = caps.faceTracking,
                calibration = poseCalibration,
                hover = hover,
                status = captureStatus,
                statusError = captureStatusError,
            )
            val cached = lastCapturePixels
            if (cached != null && lastCaptureState == state) return cached
            val pixels = renderCaptureSettingsPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastCapturePixels = pixels
            lastCaptureState = state
            return pixels
        }
        val keyboardField = keyboardField
        if (keyboardField != null) {
            val snapshot = formSnapshot
            // The chat draft (M6 step 2) is pure loop-thread
            // state, not a form field: the keyboard types it when
            // its field is CHAT, and the form snapshot's value is
            // never read for it. The IM draft (M6 step 4) is the
            // same, on the IM field; the group draft (M6 step 6)
            // the same again, on the GROUP field; the teleport
            // form's four fields (M6 step 19) the same again, on
            // the TELEPORT_* fields.
            val state = VrKeyboardState(
                field = keyboardField,
                value = when (keyboardField) {
                    LoginFormField.CHAT -> chatDraft
                    LoginFormField.IM -> imDraft
                    LoginFormField.GROUP -> groupDraft
                    LoginFormField.DIALOG -> dialogDraft
                    LoginFormField.RENAME -> renameDraft
                    LoginFormField.ROLE_NAME -> roleRenameDraft
                    LoginFormField.ROLE_CREATE_NAME -> roleCreateName
                    LoginFormField.ROLE_DESCRIPTION -> roleDescriptionDraft
                    LoginFormField.ROLE_TITLE -> roleTitleDraft
                    LoginFormField.NEW_FOLDER -> newFolderDraft
                    LoginFormField.LANDMARK -> landmarkDraft
                    LoginFormField.PAY_AMOUNT -> payDraft
                    LoginFormField.PAY_MEMO -> payMemoDraft
                    LoginFormField.GROUP_PAY_AMOUNT -> groupPayDraft
                    LoginFormField.GROUP_PAY_MEMO -> groupPayMemoDraft
                    LoginFormField.PAY_OBJECT_AMOUNT -> payObjectDraft
                    LoginFormField.LURE_MESSAGE -> lureDraft
                    LoginFormField.FRIEND_MESSAGE -> friendRequestDraft
                    LoginFormField.FRIEND_ADD_NAME -> friendAddDraft
                    LoginFormField.GROUP_SEARCH_NAME -> groupSearchDraft
                    LoginFormField.EVENT_SEARCH_NAME -> eventSearchDraft
                    LoginFormField.PLACE_SEARCH_NAME -> placeSearchDraft
                    LoginFormField.PROFILE_ABOUT -> ownAboutDraft
                    LoginFormField.PROFILE_URL -> ownUrlDraft
                    LoginFormField.FIRST_LIFE_ABOUT -> ownFirstLifeDraft
                    LoginFormField.NOTICE_SUBJECT -> noticeSubjectDraft
                    LoginFormField.NOTICE_BODY -> noticeBodyDraft
                    LoginFormField.TELEPORT_REGION -> teleportForm.region
                    LoginFormField.TELEPORT_X -> teleportForm.x
                    LoginFormField.TELEPORT_Y -> teleportForm.y
                    LoginFormField.TELEPORT_Z -> teleportForm.z
                    else -> snapshot.valueOf(keyboardField)
                },
                cursor = when (keyboardField) {
                    LoginFormField.CHAT -> chatCursor
                    LoginFormField.IM -> imCursor
                    LoginFormField.GROUP -> groupCursor
                    LoginFormField.DIALOG -> dialogCursor
                    LoginFormField.RENAME -> renameCursor
                    LoginFormField.ROLE_NAME -> roleRenameCursor
                    LoginFormField.ROLE_CREATE_NAME -> roleCreateCursor
                    LoginFormField.ROLE_DESCRIPTION -> roleDescriptionCursor
                    LoginFormField.ROLE_TITLE -> roleTitleCursor
                    LoginFormField.NEW_FOLDER -> newFolderCursor
                    LoginFormField.LANDMARK -> landmarkCursor
                    LoginFormField.PAY_AMOUNT -> payCursor
                    LoginFormField.PAY_MEMO -> payMemoCursor
                    LoginFormField.GROUP_PAY_AMOUNT -> groupPayCursor
                    LoginFormField.GROUP_PAY_MEMO -> groupPayMemoCursor
                    LoginFormField.PAY_OBJECT_AMOUNT -> payObjectCursor
                    LoginFormField.LURE_MESSAGE -> lureCursor
                    LoginFormField.FRIEND_MESSAGE -> friendRequestCursor
                    LoginFormField.FRIEND_ADD_NAME -> friendAddCursor
                    LoginFormField.GROUP_SEARCH_NAME -> groupSearchCursor
                    LoginFormField.EVENT_SEARCH_NAME -> eventSearchCursor
                    LoginFormField.PLACE_SEARCH_NAME -> placeSearchCursor
                    LoginFormField.PROFILE_ABOUT -> ownAboutCursor
                    LoginFormField.PROFILE_URL -> ownUrlCursor
                    LoginFormField.FIRST_LIFE_ABOUT -> ownFirstLifeCursor
                    LoginFormField.NOTICE_SUBJECT -> noticeSubjectCursor
                    LoginFormField.NOTICE_BODY -> noticeBodyCursor
                    LoginFormField.TELEPORT_REGION -> teleportForm.regionCursor
                    LoginFormField.TELEPORT_X -> teleportForm.xCursor
                    LoginFormField.TELEPORT_Y -> teleportForm.yCursor
                    LoginFormField.TELEPORT_Z -> teleportForm.zCursor
                    else -> snapshot.cursorOf(keyboardField)
                },
                shift = keyboard.shift,
                symbols = keyboard.symbols,
                hover = hover,
                status = snapshot.status,
                statusError = snapshot.statusError,
            )
            val cached = lastKeyboardPixels
            if (cached != null && lastKeyboardState == state) return cached
            val pixels = renderKeyboardPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastKeyboardPixels = pixels
            lastKeyboardState = state
            return pixels
        }
        if (dialogOpen) {
            // The script dialog view (M6 step 29): the queue's
            // current dialog — its message, its buttons or its
            // textbox composer — read from the live queue each
            // frame, so an answer landing while the view is open
            // shows the next dialog at once. A queue that
            // cleared under the view falls back to whatever was
            // open before it, never a dead view.
            val entry = scriptDialogs.current
            if (entry == null) {
                dialogOpen = false
            } else {
                val state = ScriptDialogPanelState(
                    entry = entry,
                    draft = dialogDraft,
                    cursor = dialogCursor,
                    hover = hover,
                    status = dialogStatus,
                    statusError = dialogStatusError,
                )
                val cached = lastDialogPixels
                if (cached != null && lastDialogState == state) return cached
                val pixels = renderScriptDialogPanelPixels(
                    state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
                )
                lastDialogPixels = pixels
                lastDialogState = state
                return pixels
            }
        }
        if (questionOpen) {
            // The script permission view (M6 step 30): the
            // queue's current request — the object asking and
            // the permissions it asks for — read from the live
            // queue each frame, so an answer landing while the
            // view is open shows the next request at once. A
            // queue that cleared under the view falls back to
            // whatever was open before it, never a dead view.
            // The dialog branch above runs first: while a
            // dialog is up the question waits behind it, and
            // shows when the dialog closes.
            val entry = scriptQuestions.current
            if (entry == null) {
                questionOpen = false
            } else {
                val state = ScriptQuestionPanelState(
                    entry = entry,
                    hover = hover,
                    status = questionStatus,
                    statusError = questionStatusError,
                )
                val cached = lastQuestionPixels
                if (cached != null && lastQuestionState == state) return cached
                val pixels = renderScriptQuestionPanelPixels(
                    state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
                )
                lastQuestionPixels = pixels
                lastQuestionState = state
                return pixels
            }
        }
        if (payObjectOpen) {
            // The object pay view (M6 object pay, step 109):
            // the quick-pay presets and the custom amount for
            // the inspected object, on the pay price the grid
            // sent. A sub-view of the inspector, so this
            // branch sits before the inspector's — while the
            // pay view is open it takes the panel, and BACK
            // returns to the inspector. A pay view whose
            // entry or price went away closes itself instead
            // of drawing a dead view — the entry and the price
            // are both required to open it, so this is a guard,
            // not a path.
            val id = inspectObjectId
            if (id == null) {
                closePayObjectView()
            } else {
                val entry = objectInspect.entryFor(id)
                val payPrice = objectInspect.payPriceFor(id)
                if (entry == null || payPrice == null) {
                    closePayObjectView()
                } else {
                    val state = ObjectPayPanelState(
                        payPrice = payPrice,
                        objectName = entry.name,
                        selected = payObjectSelected,
                        customDraft = payObjectDraft,
                        hover = hover,
                        status = payObjectStatus,
                        statusError = payObjectStatusError,
                    )
                    val cached = lastPayObjectPixels
                    if (cached != null && lastPayObjectState == state) return cached
                    val pixels = renderObjectPayPanelPixels(
                        state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
                    )
                    lastPayObjectPixels = pixels
                    lastPayObjectState = state
                    return pixels
                }
            }
        }
        if (inspectOpen) {
            // The object inspector (M6 step 81): the tapped
            // object's cached properties, or the loading /
            // failed state while the request is in flight —
            // the names come from the region connect's
            // display-name and group-name caches, read live
            // each frame, so a name resolving while the view
            // is open renames the panel at once. An unresolved
            // owner reads "Resident", never a UUID; an
            // unnamed group reads "...", and a zero group id
            // reads as no group (the panel's "-" — the state
            // carries a blank group name for it, never
            // "..."). The branch sits over the chat, radar
            // and teleport views (the question branch above
            // runs first: while a script question is up the
            // inspector waits behind it, and shows when the
            // question closes) — and under the dialog, so an
            // inbound dialog still takes the panel first.
            val names = regionConnect?.displayNames?.names ?: emptyMap()
            val id = inspectObjectId
            if (id == null) {
                inspectOpen = false
                // Step 91 — no subject, no request: the
                // timeout's clock clears with the view.
                inspectRequestedAtMs = 0
            } else {
                val entry = objectInspect.entryFor(id)
                val groupId = entry?.groupId
                val state = ObjectInspectPanelState(
                    entry = entry,
                    ownerName = entry?.ownerId?.let { names[it] } ?: "Resident",
                    groupName = when {
                        groupId == null || groupId == UUID(0, 0) -> "-"
                        else -> groupProfiles.nameFor(groupId) ?: "..."
                    },
                    loading = objectInspect.isLoading(id),
                    failed = objectInspect.hasFailed(id),
                    hover = hover,
                    status = inspectStatus,
                    statusError = inspectStatusError,
                    // M6 step 95 — the buy arm's price while it
                    // is pending on this object (the BUY label
                    // reads "BUY L$ <price>?" then), and whether
                    // a purchase of this object is in flight
                    // (BUY dimmed and inert then).
                    buyPendingPrice = if (buyArm.pendingId == id) buyArm.pendingPrice else null,
                    buyInFlight = pendingBuy?.objectId == id,
                    // M6 step 109 — whether the grid sent a
                    // pay price that can pay for this object
                    // (the PAY button shows then), and whether
                    // a payment to this object is in flight
                    // (PAY dimmed then).
                    payVisible = payObjectVisible(objectInspect.payPriceFor(id)),
                    payInFlight = pendingObjectPayment?.objectId == id,
                )
                val cached = lastInspectPixels
                if (cached != null && lastInspectState == state) return cached
                val pixels = renderObjectInspectPanelPixels(
                    state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
                )
                lastInspectPixels = pixels
                lastInspectState = state
                return pixels
            }
        }
        if (offerOpen) {
            // The offer view (M6 step 9): the offer list, or
            // one offer when an offer is open — the offer is
            // read from the live log each frame, so an answer
            // landing while the view is open shows at once (its
            // buttons dim the frame it is answered). An offer
            // whose log cleared under it falls back to the
            // list, never a dead view.
            val sessionId = offerSessionId
            val entry = sessionId?.let { offerLog.entry(it) }
            val state = if (entry != null) {
                OfferPanelState(
                    mode = OfferPanelMode.OFFER,
                    offer = entry,
                    hover = hover,
                    status = offerStatus,
                    statusError = offerStatusError,
                )
            } else {
                OfferPanelState(
                    mode = OfferPanelMode.LIST,
                    offers = offerLog.listedOffers().take(OFFER_PANEL_VISIBLE_OFFERS),
                    hover = hover,
                    status = offerStatus,
                    statusError = offerStatusError,
                )
            }
            val cached = lastOfferPixels
            if (cached != null && lastOfferState == state) return cached
            val pixels = renderOfferPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastOfferPixels = pixels
            lastOfferState = state
            return pixels
        }
        if (friendOpen) {
            // The friend view (M6 step 11): the friend list, or
            // one request when a request is open — the request
            // is read from the live log each frame, so an answer
            // landing while the view is open shows at once (its
            // buttons dim the frame it is answered). A request
            // whose log cleared under it falls back to the
            // list, never a dead view.
            val sessionId = friendSessionId
            val entry = sessionId?.let { friendLog.entry(it) }
            val state = if (entry != null) {
                FriendPanelState(
                    mode = FriendPanelMode.FRIEND,
                    friend = entry,
                    hover = hover,
                    status = friendStatus,
                    statusError = friendStatusError,
                )
            } else {
                FriendPanelState(
                    mode = FriendPanelMode.LIST,
                    friends = friendLog.listedFriends().take(FRIEND_PANEL_VISIBLE_FRIENDS),
                    hover = hover,
                    status = friendStatus,
                    statusError = friendStatusError,
                )
            }
            val cached = lastFriendPixels
            if (cached != null && lastFriendState == state) return cached
            val pixels = renderFriendPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastFriendPixels = pixels
            lastFriendState = state
            return pixels
        }
        if (groupInviteOpen) {
            // The group-invite view (M6, step 51): the invite
            // list, or one invitation when one is open — the
            // invitation is read from the live log each frame,
            // so an answer landing while the view is open shows
            // at once (its buttons dim the frame it is
            // answered). An invitation whose log cleared under
            // it falls back to the list, never a dead view.
            val sessionId = groupInviteSessionId
            val entry = sessionId?.let { groupInviteLog.entry(it) }
            val state = if (entry != null) {
                GroupInvitePanelState(
                    mode = GroupInvitePanelMode.INVITE,
                    invite = entry,
                    groupNames = groupProfiles.names,
                    answering = sessionId in groupInviteAnswering,
                    hover = hover,
                    status = groupInviteStatus,
                    statusError = groupInviteStatusError,
                )
            } else {
                GroupInvitePanelState(
                    mode = GroupInvitePanelMode.LIST,
                    invites = groupInviteLog.listedInvites().take(GROUP_INVITE_PANEL_VISIBLE_INVITES),
                    groupNames = groupProfiles.names,
                    hover = hover,
                    status = groupInviteStatus,
                    statusError = groupInviteStatusError,
                )
            }
            val cached = lastGroupInvitePixels
            if (cached != null && lastGroupInviteState == state) return cached
            val pixels = renderGroupInvitePanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastGroupInvitePixels = pixels
            lastGroupInviteState = state
            return pixels
        }
        if (groupNoticesOpen) {
            // The notices view (M6, step 57): the notice list
            // for one group, or one notice when one is open —
            // the list and the open notice are read from the
            // live store each frame, so a push landing while
            // the view is open joins the list at once and a
            // body arriving while its detail is open fills it
            // the same frame. A detail whose notice left the
            // store under it falls back to the list, never a
            // dead view; a view whose group left the
            // membership falls back to the membership list,
            // never a dead view either.
            val groupId = noticesGroupId
            val entry = groupId?.let { groupMembership.member(it) }
            if (groupId == null || entry == null) {
                groupNoticesOpen = false
                noticesGroupId = null
                noticesNoticeId = null
                noticesStatus = ""
                // The composer goes with the view — and its
                // drafts with it (M6, step 61): the draft was
                // for this group, and the group is gone, so
                // it has nowhere to go.
                noticeComposeOpen = false
                noticeSubjectDraft = ""
                noticeSubjectCursor = 0
                noticeBodyDraft = ""
                noticeBodyCursor = 0
                noticeComposeStatus = ""
                noticeComposeStatusError = false
                // The picked attachment goes with it too (M6,
                // step 62): it was for this group's notice,
                // and the picker with it.
                noticeAttachment = null
                noticeAttachOpen = false
                noticeAttachFolderId = null
                noticeAttachPage = 0
                noticeAttachStatus = ""
                noticeAttachStatusError = false
                noticeAttachLoadingFolder = null
            } else if (noticeComposeOpen) {
                if (noticeAttachOpen) {
                    // The attachment picker (M6, step 62): the
                    // move-folder picker's shape over the open
                    // inventory folder — subfolders first, then
                    // items, nine rows a page, read from the
                    // live inventory each frame, so a fetch
                    // landing while it is open fills its rows
                    // at once. The title never names the folder
                    // — the move picker's rule — and the status
                    // reads "LOADING..." while the folder's
                    // fetch is in flight, "NO INVENTORY" when
                    // login carried none at all.
                    val folderId = noticeAttachFolderId ?: inventory.rootId
                    val allRows = if (folderId != null) {
                        noticeAttachmentRows(inventory, folderId)
                    } else {
                        emptyList()
                    }
                    val pageCount = moveFolderPageCount(allRows)
                    val page = noticeAttachPage.coerceIn(0, pageCount - 1)
                    val loading = noticeAttachLoadingFolder != null &&
                        noticeAttachLoadingFolder == folderId
                    val status = when {
                        folderId == null -> "NO INVENTORY"
                        loading -> "LOADING..."
                        else -> noticeAttachStatus
                    }
                    val state = MoveFolderPanelState(
                        title = NOTICE_ATTACH_PICKER_TITLE,
                        rows = moveFolderPageRows(allRows, page),
                        page = page,
                        pageCount = pageCount,
                        hover = hover,
                        status = status,
                        statusError = noticeAttachStatusError,
                        emptyText = NOTICE_ATTACH_PICKER_EMPTY_TEXT,
                    )
                    val cached = lastNoticeAttachPixels
                    if (cached != null && lastNoticeAttachState == state) return cached
                    val pixels = renderMoveFolderPanelPixels(
                        state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
                    )
                    lastNoticeAttachPixels = pixels
                    lastNoticeAttachState = state
                    return pixels
                }
                // The notice composer (M6, step 61): the
                // drafts read from the live state each frame,
                // so a key press shows the next frame — and
                // the title names the group the notice goes
                // to. The list stays open underneath, and BACK
                // from the composer returns to it.
                val state = GroupNoticeSendPanelState(
                    subject = noticeSubjectDraft,
                    subjectCursor = noticeSubjectCursor,
                    body = noticeBodyDraft,
                    bodyCursor = noticeBodyCursor,
                    groupName = entry.displayName(),
                    attachmentName = noticeAttachment?.itemName,
                    hover = hover,
                    status = noticeComposeStatus,
                    statusError = noticeComposeStatusError,
                )
                val cached = lastNoticeComposePixels
                if (cached != null && lastNoticeComposeState == state) return cached
                val pixels = renderGroupNoticeSendPanelPixels(
                    state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
                )
                lastNoticeComposePixels = pixels
                lastNoticeComposeState = state
                return pixels
            } else {
                val listed = groupNotices.listedNotices(groupId)
                val count = noticesPageCount(listed)
                val page = noticesPage.coerceIn(0, count - 1)
                // The open notice comes from the listed join, not
                // the full store alone: a summary with no body
                // yet still opens its detail (LOADING... while
                // the answer is out), and a body that landed
                // joins the row it belongs to.
                val openNotice = noticesNoticeId?.let { id -> listed.firstOrNull { it.noticeId == id } }
                val state = if (openNotice != null) {
                    GroupNoticesPanelState(
                        mode = GroupNoticesPanelMode.NOTICE,
                        notice = openNotice,
                        groupName = entry.displayName(),
                        hover = hover,
                        status = noticesStatus,
                        statusError = noticesStatusError,
                        attachmentAnswer = groupNotices.attachmentAnswer(openNotice.noticeId),
                    )
                } else {
                    GroupNoticesPanelState(
                        mode = GroupNoticesPanelMode.LIST,
                        notices = noticesPageRows(listed, page),
                        groupName = entry.displayName(),
                        page = page,
                        pageCount = count,
                        hover = hover,
                        status = noticesStatus,
                        statusError = noticesStatusError,
                    )
                }
                val cached = lastNoticesPixels
                if (cached != null && lastNoticesState == state) return cached
                val pixels = renderGroupNoticesPanelPixels(
                    state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
                )
                lastNoticesPixels = pixels
                lastNoticesState = state
                return pixels
            }
        }
        if (profilePictureOpen) {
            // The profile picture picker (M6, step 101): the
            // first-life picture picker's shape over the open
            // inventory folder — subfolders first, then
            // textures, nine rows a page, read from the live
            // inventory each frame, so a fetch landing while
            // it is open fills its rows at once. The title
            // never names the folder — the move picker's rule
            // — and the status reads "LOADING..." while the
            // folder's fetch is in flight, "NO INVENTORY"
            // when login carried none at all.
            val folderId = profilePictureFolderId ?: inventory.rootId
            val allRows = if (folderId != null) {
                profilePictureRows(inventory, folderId, profilePictureClearVisible())
            } else {
                emptyList()
            }
            val pageCount = moveFolderPageCount(allRows)
            val page = profilePicturePage.coerceIn(0, pageCount - 1)
            val loading = profilePictureLoadingFolder != null &&
                profilePictureLoadingFolder == folderId
            val status = when {
                folderId == null -> "NO INVENTORY"
                loading -> "LOADING..."
                else -> profilePictureStatus
            }
            val state = MoveFolderPanelState(
                title = PROFILE_PICTURE_PICKER_TITLE,
                rows = moveFolderPageRows(allRows, page),
                page = page,
                pageCount = pageCount,
                hover = hover,
                status = status,
                statusError = profilePictureStatusError,
                emptyText = PROFILE_PICTURE_PICKER_EMPTY_TEXT,
            )
            val cached = lastProfilePicturePixels
            if (cached != null && lastProfilePictureState == state) return cached
            val pixels = renderMoveFolderPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastProfilePicturePixels = pixels
            lastProfilePictureState = state
            return pixels
        }
        if (firstLifePictureOpen) {
            // The first-life picture picker (M6, step 100): the
            // move-folder picker's shape over the open
            // inventory folder — subfolders first, then
            // textures, nine rows a page, read from the live
            // inventory each frame, so a fetch landing while
            // it is open fills its rows at once. The title
            // never names the folder — the move picker's rule
            // — and the status reads "LOADING..." while the
            // folder's fetch is in flight, "NO INVENTORY"
            // when login carried none at all.
            val folderId = firstLifePictureFolderId ?: inventory.rootId
            val allRows = if (folderId != null) {
                firstLifePictureRows(inventory, folderId, firstLifePictureClearVisible())
            } else {
                emptyList()
            }
            val pageCount = moveFolderPageCount(allRows)
            val page = firstLifePicturePage.coerceIn(0, pageCount - 1)
            val loading = firstLifePictureLoadingFolder != null &&
                firstLifePictureLoadingFolder == folderId
            val status = when {
                folderId == null -> "NO INVENTORY"
                loading -> "LOADING..."
                else -> firstLifePictureStatus
            }
            val state = MoveFolderPanelState(
                title = FIRST_LIFE_PICTURE_PICKER_TITLE,
                rows = moveFolderPageRows(allRows, page),
                page = page,
                pageCount = pageCount,
                hover = hover,
                status = status,
                statusError = firstLifePictureStatusError,
                emptyText = FIRST_LIFE_PICTURE_PICKER_EMPTY_TEXT,
            )
            val cached = lastFirstLifePicturePixels
            if (cached != null && lastFirstLifePictureState == state) return cached
            val pixels = renderMoveFolderPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastFirstLifePicturePixels = pixels
            lastFirstLifePictureState = state
            return pixels
        }
        if (profileOpen) {
            // The resident profile (M6 step 46): the peer's
            // cached profile, or the loading / failed state
            // while the request is in flight — the names come
            // from the region connect's display-name cache,
            // read live each frame, so a name resolving while
            // the view is open renames the panel at once. An
            // unresolved peer reads "Resident", never a UUID;
            // a partner with no resolved name reads "Resident"
            // the same way, and a zero partner id reads as no
            // partner (the panel's "-" — the state carries a
            // blank partner name for it, never "Resident").
            // The branch sits over the members view too (M6,
            // step 67): a member detail's PROFILE button opens
            // the profile on top of the members view, like
            // over the IM thread, and BACK returns to the
            // member underneath it.
            val names = regionConnect?.displayNames?.names ?: emptyMap()
            val peer = profilePeer
            val entry = peer?.let { profiles.entryFor(it) }
            val partnerId = entry?.partnerId
            // The profile picture (M6 step 96): the entry's
            // image id fetches over the region's GetTexture
            // the baked-texture way — request once (the
            // fetcher dedups), peek each frame, so the picture
            // lands on the panel the frame it decodes. A zero
            // image id is no picture, never a fetch; a failed
            // fetch marks the picture failed, so the box reads
            // NO PICTURE instead of retrying every frame — the
            // failure clears on a profile re-ask
            // (refreshProfile), so reopening retries it. The
            // tick rides the pixels provider, which runs every
            // frame the view is open, so no separate timer is
            // owed; the state below carries the picture (and
            // the failure), so a landing picture re-renders
            // the panel the same frame through the cache key.
            // The first-life tab (M6 step 97) rides the same
            // tick: [profilePictureIdFor] picks the first-life
            // picture's id while the tab shows, so the box
            // fetches it the same way — the same cache, keyed
            // by asset id, so the two tabs never collide.
            val pictureId = profilePictureIdFor(entry, profileShowFirstLife)
            if (pictureId != null &&
                profilePictures.pictureFor(pictureId) == null &&
                !profilePictures.hasFailed(pictureId)
            ) {
                val fetcher = regionConnect?.textureFetcher
                fetcher?.request(pictureId)
                val decoded = fetcher?.peek(pictureId)
                if (decoded != null) {
                    profilePictures = profilePictures.withPicture(pictureId, decoded)
                } else if (fetcher?.failure(pictureId) != null) {
                    profilePictures = profilePictures.markFailed(pictureId)
                }
            }
            val state = ProfilePanelState(
                displayName = peer?.let { names[it] } ?: "Resident",
                entry = entry,
                partnerName = if (partnerId == null || partnerId == UUID(0, 0)) {
                    ""
                } else {
                    names[partnerId] ?: "Resident"
                },
                loading = peer != null && profiles.isLoading(peer),
                failed = peer != null && profiles.hasFailed(peer),
                hover = hover,
                status = profileStatus,
                statusError = profileStatusError,
                payArmed = payArmed,
                payDraft = payDraft,
                lureArmed = lureArmed,
                // ADD FRIEND reads the live friends list each
                // frame (M6 step 80), so an accept landing
                // while the view is open dims its button the
                // same frame — the same live-read discipline
                // as the mute button above it.
                friendArmed = friendRequestArmed,
                isFriend = peer?.let { friends.entries.containsKey(it) } ?: false,
                // EDIT ABOUT reads the live agent id each frame
                // (M6 step 86), so the button draws exactly while
                // the open profile is our own — a peer's profile
                // never offers it, and the arm's draft rides the
                // state so the button reads lit while it stands.
                isOwn = peer != null && peer == viewerSession?.agentUuid,
                editAboutArmed = ownAboutArmed,
                aboutDraft = ownAboutDraft,
                editUrlArmed = ownUrlArmed,
                urlDraft = ownUrlDraft,
                editFirstLifeArmed = ownFirstLifeArmed,
                firstLifeDraft = ownFirstLifeDraft,
                // MUTE reads the live set each frame (M6 step
                // 53), so a mute landing while the view is open
                // dims its button the same frame — the same
                // live-read discipline as the offer view.
                muted = peer?.let { mutedObjects.isResidentMuted(it) } ?: false,
                // The picture (M6 step 96): the decoded pixels
                // for the entry's image id, read live each
                // frame, so a fetch landing while the view is
                // open fills the box the same frame — the same
                // live-read discipline as the mute button above
                // it. A zero image id carries no picture and no
                // failure — the box reads NO PICTURE from the
                // id itself, never from a failed fetch. The
                // first-life tab (M6 step 97) rides the same
                // fields: the id above is the tab's picture,
                // so the box shows whichever tab is open.
                picture = pictureId?.let { profilePictures.pictureFor(it) },
                pictureFailed = pictureId?.let { profilePictures.hasFailed(it) } ?: false,
                showFirstLife = profileShowFirstLife,
            )
            val cached = lastProfilePixels
            if (cached != null && lastProfileState == state) return cached
            val pixels = renderProfilePanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastProfilePixels = pixels
            lastProfileState = state
            return pixels
        }
        if (groupMembersOpen) {
            // The members view (M6, step 66): the member list
            // for one group, or one member when one is open —
            // the list and the open member are read from the
            // live store each frame, so a name resolving while
            // the view is open renames its row at once and a
            // reply landing while the view is open fills the
            // list the same frame. A detail whose member left
            // the store under it falls back to the list, never
            // a dead view; a view whose group left the
            // membership falls back to the membership list,
            // never a dead view either.
            val groupId = membersGroupId
            val entry = groupId?.let { groupMembership.member(it) }
            if (groupId == null || entry == null) {
                groupMembersOpen = false
                membersGroupId = null
                membersMemberId = null
                rolesAssignOpen = false
                rolesAssignPage = 0
                memberEject = MemberEject.EMPTY
                membersStatus = ""
            } else {
                val names = regionConnect?.displayNames?.names ?: emptyMap()
                val listed = groupMembers.listedMembers(groupId, names)
                val count = membersPageCount(listed)
                val page = membersPage.coerceIn(0, count - 1)
                // The open member comes from the listed join,
                // not the store alone: a name resolving while
                // its detail is open renames it the same frame.
                val openMember = membersMemberId?.let { id -> listed.firstOrNull { it.id == id } }
                val state = if (openMember != null && rolesAssignOpen) {
                    // The role picker (M6, step 72): the
                    // group's roles for the open member, nine
                    // a page, with this login's assignments
                    // marked — the list is read from the live
                    // roles store each frame, so a reply
                    // landing while the picker is open fills
                    // it the same frame. A picker whose member
                    // left the store under it falls back to
                    // the list, never a dead view.
                    val rolesListed = groupRoles.listedRoles(groupId)
                    val rolesCount = rolesPageCount(rolesListed)
                    val pickerPage = rolesAssignPage.coerceIn(0, rolesCount - 1)
                    GroupMembersPanelState(
                        mode = GroupMembersPanelMode.ROLES,
                        roles = rolesPageRows(rolesListed, pickerPage),
                        assignedRoleIds = roleAssignments.assignedRoleIds(groupId, openMember.id),
                        rolesForName = openMember.displayName,
                        listedCount = rolesListed.size,
                        totalCount = groupRoles.roleCount(groupId),
                        rolesPage = pickerPage,
                        rolesPageCount = rolesCount,
                        rolesHasList = groupRoles.hasList(groupId),
                        hover = hover,
                        status = membersStatus,
                        statusError = membersStatusError,
                    )
                } else if (openMember != null) {
                    GroupMembersPanelState(
                        mode = GroupMembersPanelMode.MEMBER,
                        member = openMember,
                        hover = hover,
                        status = membersStatus,
                        statusError = membersStatusError,
                        // EJECT (M6 step 69's arm, shared):
                        // the detail's composer-row button —
                        // "EJECTING" while the grid's answer is
                        // in flight, "EJECT?" lit while the arm
                        // is live for this member, "EJECT"
                        // otherwise. A tap while the arm is live
                        // for another member re-targets to this
                        // one, never confirming the other.
                        ejectLabel = if (ejectingMember?.first == groupId && ejectingMember?.second == openMember.id) "EJECTING"
                            else if (memberEject.armed && memberEject.pendingGroupId == groupId && memberEject.pendingMemberId == openMember.id) "EJECT?"
                            else "EJECT",
                        ejectLit = memberEject.armed && memberEject.pendingGroupId == groupId && memberEject.pendingMemberId == openMember.id,
                    )
                } else {
                    // The member left the store under its
                    // detail — or under its picker — so the
                    // picker closes with it (M6, step 72): a
                    // picker for nobody assigns nothing.
                    if (rolesAssignOpen) {
                        rolesAssignOpen = false
                        rolesAssignPage = 0
                    }
                    GroupMembersPanelState(
                        mode = GroupMembersPanelMode.LIST,
                        members = membersPageRows(listed, page),
                        listedCount = listed.size,
                        totalCount = groupMembers.memberCount(groupId),
                        hasList = groupMembers.hasList(groupId),
                        page = page,
                        pageCount = count,
                        hover = hover,
                        status = membersStatus,
                        statusError = membersStatusError,
                    )
                }
                val cached = lastGroupMembersPixels
                if (cached != null && lastGroupMembersState == state) return cached
                val pixels = renderGroupMembersPanelPixels(
                    state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
                )
                lastGroupMembersPixels = pixels
                lastGroupMembersState = state
                return pixels
            }
        }
        if (groupRolesOpen) {
            // The roles view (M6, step 70): the role list
            // for one group, or one role when one is open —
            // the list and the open role are read from the
            // live store each frame, so a reply landing while
            // the view is open fills the list the same frame.
            // A detail whose role left the store under it
            // falls back to the list, never a dead view; a
            // view whose group left the membership falls back
            // to the membership list, never a dead view
            // either.
            val groupId = rolesGroupId
            val entry = groupId?.let { groupMembership.member(it) }
            if (groupId == null || entry == null) {
                groupRolesOpen = false
                rolesGroupId = null
                rolesRoleId = null
                roleDelete = roleDelete.disarm()
                roleRenameDraft = ""
                roleRenameCursor = 0
                roleRenameRoleId = null
                roleDescriptionDraft = ""
                roleDescriptionCursor = 0
                roleDescriptionRoleId = null
                roleTitleDraft = ""
                roleTitleCursor = 0
                roleTitleRoleId = null
                roleCreateOpen = false
                roleCreatePickOpen = false
                roleCreateName = ""
                roleCreateCursor = 0
                roleCreatePowers = RoleCreatePowers.EMPTY
                roleCreatePage = 0
                rolesPowersOpen = false
                rolesPowersPage = 0
                rolesPowersEditOpen = false
                rolesPowersEditPage = 0
                rolePowersDraft = RolePowersDraft.EMPTY
                rolePowersDraftRoleId = null
                rolesStatus = ""
            } else {
                val listed = groupRoles.listedRoles(groupId)
                val count = rolesPageCount(listed)
                val page = rolesPage.coerceIn(0, count - 1)
                // The open role comes from the listed join,
                // not the store alone: a reply landing while
                // its detail is open re-sorts it the same
                // frame.
                val openRole = rolesRoleId?.let { id -> listed.firstOrNull { it.id == id } }
                if (openRole == null && (rolesPowersOpen || rolesPowersEditOpen)) {
                    // The role left the store under its powers
                    // view or its powers editor — the view closes
                    // with it, so a reopened role starts at its
                    // detail, never straight at a stale powers
                    // list or a stale draft.
                    rolesPowersOpen = false
                    rolesPowersPage = 0
                    rolesPowersEditOpen = false
                    rolesPowersEditPage = 0
                    rolePowersDraft = RolePowersDraft.EMPTY
                    rolePowersDraftRoleId = null
                }
                val state = if (roleCreatePickOpen) {
                    // The powers picker (M6, step 74): all 47
                    // named powers under their section headers,
                    // nine lines a page — the picker's page walks
                    // the pick lines, and the title carries the
                    // picked count, so the wearer sees what the
                    // new role will carry before creating it.
                    val lines = groupPowerPickLines()
                    val lineCount = powerLinesPageCount(lines)
                    val pickPage = roleCreatePage.coerceIn(0, lineCount - 1)
                    GroupRolesPanelState(
                        mode = GroupRolesPanelMode.PICK,
                        groupName = entry.displayName(),
                        createName = roleCreateName,
                        createCursor = roleCreateCursor,
                        createPowersMask = roleCreatePowers.mask,
                        pickLines = powerLinesPageRows(lines, pickPage),
                        pickLineCount = lines.size,
                        pickPage = pickPage,
                        pickPageCount = lineCount,
                        hover = hover,
                        status = rolesStatus,
                        statusError = rolesStatusError,
                    )
                } else if (roleCreateOpen) {
                    // The creation composer (M6, step 74): the
                    // typed name, the picked powers, CREATE lit
                    // exactly while a sendable draft stands —
                    // the validation reads the live store each
                    // frame, so a reply landing while the
                    // composer is open dims CREATE the moment
                    // the group hits ten roles.
                    GroupRolesPanelState(
                        mode = GroupRolesPanelMode.CREATE,
                        groupName = entry.displayName(),
                        createName = roleCreateName,
                        createCursor = roleCreateCursor,
                        createPowersMask = roleCreatePowers.mask,
                        createLit = validateRoleCreate(
                            groupRoles.hasList(groupId),
                            groupRoles.roleCount(groupId),
                            roleCreateName,
                        ) == null,
                        hover = hover,
                        status = rolesStatus,
                        statusError = rolesStatusError,
                    )
                } else if (openRole != null && rolesPowersEditOpen) {
                    // The powers editor (M6, step 76): the
                    // step-74 pick lines seeded from the role's
                    // current mask — the draft is the wearer's
                    // in-progress edit, read from the live role
                    // when no draft stands for it, so a reply
                    // landing while the editor is open never
                    // shows a stale mask. APPLY lights exactly
                    // while the draft differs from the role's
                    // mask, so a tap on an unlit APPLY can only
                    // say why, never send a no-op edit.
                    val lines = groupPowerPickLines()
                    val lineCount = powerLinesPageCount(lines)
                    val editPage = rolesPowersEditPage.coerceIn(0, lineCount - 1)
                    val draftMask = if (rolePowersDraftRoleId == openRole.id) rolePowersDraft.mask else openRole.powers
                    GroupRolesPanelState(
                        mode = GroupRolesPanelMode.POWERS_EDIT,
                        role = openRole,
                        groupName = entry.displayName(),
                        editPowersMask = draftMask,
                        editPowersLines = powerLinesPageRows(lines, editPage),
                        editPowersLineCount = lines.size,
                        editPowersPage = editPage,
                        editPowersPageCount = lineCount,
                        editPowersLit = validateRolePowers(openRole, draftMask) == null,
                        hover = hover,
                        status = rolesStatus,
                        statusError = rolesStatusError,
                    )
                } else if (openRole != null && rolesPowersOpen) {
                    // The powers view (M6, step 71): the open
                    // role's granted powers under their
                    // section headers, nine lines a page — a
                    // reply landing while it is open re-sorts
                    // the role the same frame, like the
                    // detail. A role that left the store
                    // under it falls back to the list: the
                    // powers view never outlives its role.
                    val lines = groupPowerLines(openRole.powers)
                    val lineCount = powerLinesPageCount(lines)
                    val powerPage = rolesPowersPage.coerceIn(0, lineCount - 1)
                    GroupRolesPanelState(
                        mode = GroupRolesPanelMode.POWERS,
                        role = openRole,
                        groupName = entry.displayName(),
                        powerLines = powerLinesPageRows(lines, powerPage),
                        powerLineCount = lines.size,
                        powerPage = powerPage,
                        powerPageCount = lineCount,
                        hover = hover,
                        status = rolesStatus,
                        statusError = rolesStatusError,
                    )
                } else if (openRole != null) {
                    GroupRolesPanelState(
                        mode = GroupRolesPanelMode.ROLE,
                        role = openRole,
                        groupName = entry.displayName(),
                        hover = hover,
                        status = rolesStatus,
                        statusError = rolesStatusError,
                        // The edit state (M6, step 73): the
                        // Everyone role dims both buttons, DELETE
                        // reads "DELETE?" lit while its arm is
                        // live for this role, and RENAME lights
                        // exactly while a sendable rename draft
                        // stands for it — the button's light is
                        // the honest affordance, so a tap on an
                        // unlit RENAME can only open the
                        // keyboard, never send a refused rename.
                        // Step 75: DESCRIPTION and TITLE light
                        // the same way, each exactly while a
                        // sendable draft stands for it.
                        roleIsEveryone = isEveryoneRole(openRole.id),
                        deleteLabel = if (roleDelete.armed && roleDelete.pendingGroupId == groupId && roleDelete.pendingRoleId == openRole.id) "DELETE?" else "DELETE",
                        deleteLit = roleDelete.armed && roleDelete.pendingGroupId == groupId && roleDelete.pendingRoleId == openRole.id,
                        renameLit = roleRenameRoleId == openRole.id &&
                            validateRoleRename(openRole, roleRenameDraft) == null,
                        descriptionLit = roleDescriptionRoleId == openRole.id &&
                            validateRoleDescription(openRole, roleDescriptionDraft) == null,
                        titleLit = roleTitleRoleId == openRole.id &&
                            validateRoleTitle(openRole, roleTitleDraft) == null,
                    )
                } else {
                    if (rolesRoleId != null) {
                        // The open role left the store under its
                        // detail — the detail is gone, so its edit
                        // state goes with it: a live delete confirm,
                        // a rename draft, or a powers draft for a
                        // role that is no longer here never applies
                        // to the next role opened.
                        rolesRoleId = null
                        roleDelete = roleDelete.disarm()
                        roleRenameDraft = ""
                        roleRenameCursor = 0
                        roleRenameRoleId = null
                        roleDescriptionDraft = ""
                        roleDescriptionCursor = 0
                        roleDescriptionRoleId = null
                        roleTitleDraft = ""
                        roleTitleCursor = 0
                        roleTitleRoleId = null
                        rolesPowersEditOpen = false
                        rolesPowersEditPage = 0
                        rolePowersDraft = RolePowersDraft.EMPTY
                        rolePowersDraftRoleId = null
                    }
                    GroupRolesPanelState(
                        mode = GroupRolesPanelMode.LIST,
                        roles = rolesPageRows(listed, page),
                        groupName = entry.displayName(),
                        listedCount = listed.size,
                        totalCount = groupRoles.roleCount(groupId),
                        hasList = groupRoles.hasList(groupId),
                        page = page,
                        pageCount = count,
                        hover = hover,
                        status = rolesStatus,
                        statusError = rolesStatusError,
                    )
                }
                val cached = lastGroupRolesPixels
                if (cached != null && lastGroupRolesState == state) return cached
                val pixels = renderGroupRolesPanelPixels(
                    state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
                )
                lastGroupRolesPixels = pixels
                lastGroupRolesState = state
                return pixels
            }
        }
        if (groupSearchOpen) {
            // The group-search view (M6, step 117): the grid's
            // last answer to the group-directory search, read
            // from the live values each frame, so a reply
            // landing while the view is open replaces the rows
            // at once, and a row whose group left the answer
            // falls back to nothing, never a dead join. The
            // search view sits above the membership list, which
            // stays open underneath it — this branch is checked
            // first, so the search view wins while it is open.
            val search = groupSearchSearch
            val searching = search != null
            val rows = groupSearchPageRows(groupSearchResults, groupSearchPage).map {
                GroupSearchRow(
                    id = it.groupId,
                    displayName = it.groupName,
                    memberCount = it.members,
                    isMember = groupMembership.member(it.groupId) != null,
                    joinPending = groupSearchJoin.pendingId == it.groupId,
                    joining = joiningGroupId == it.groupId,
                )
            }
            val state = GroupSearchPanelState(
                rows = rows,
                page = groupSearchPage.coerceIn(0, groupSearchPageCount(groupSearchResults) - 1),
                pageCount = groupSearchPageCount(groupSearchResults),
                hover = hover,
                status = groupSearchStatus,
                statusError = groupSearchStatusError,
                searching = searching,
            )
            val cached = lastGroupSearchPixels
            if (cached != null && lastGroupSearchState == state) return cached
            val pixels = renderGroupSearchPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastGroupSearchPixels = pixels
            lastGroupSearchState = state
            return pixels
        }
        if (groupMembershipOpen) {
            // The membership view (M6, step 55): the membership
            // list, or one group's detail when one is open —
            // the membership and its session mark are read from
            // the live values each frame, so a leave landing
            // while the view is open drops its row at once and
            // a first line arriving in a group gains its
            // "(CHAT)" the same frame. A detail whose group
            // left the list under it falls back to the list,
            // never a dead view.
            val openId = membershipGroupId
            val entry = openId?.let { groupMembership.member(it) }
            val state = if (entry != null) {
                MembershipPanelState(
                    mode = MembershipPanelMode.DETAIL,
                    row = MembershipRow(
                        entry.id, entry.displayName(),
                        groupLog.sessionForGroup(entry.id) != null,
                        isActive = activeGroup.isActive(entry.id),
                        acceptNotices = entry.acceptNotices,
                    ),
                    hover = hover,
                    status = membershipStatus,
                    statusError = membershipStatusError,
                    // LEAVE (M6 step 54's arm, shared): the
                    // detail's composer-row button — "LEAVING"
                    // while the grid's answer is in flight,
                    // "LEAVE?" lit while the arm is live for
                    // this group, "LEAVE" otherwise. A tap
                    // while the arm is live for another group
                    // re-targets to this one, never confirms
                    // the other.
                    leaveLabel = if (leavingGroupId == entry.id) "LEAVING"
                        else if (groupLeave.armed && groupLeave.pendingId == entry.id) "LEAVE?"
                        else "LEAVE",
                    leaveArmed = groupLeave.armed && groupLeave.pendingId == entry.id,
                    // ACTIVATE (M6 step 56): the detail's
                    // other composer-row button — "ACTIVE" lit
                    // while this group is the tag, "ACTIVATE"
                    // otherwise; a tap on the tag clears it.
                    activateLabel = activeGroup.activateLabel(entry.id),
                    activateLit = activeGroup.isActive(entry.id),
                    // NOTICES (M6 step 57): the detail's second
                    // composer-row button — the group's notices
                    // open from it, and the row is quarters now
                    // (M6 step 59).
                    noticesLabel = "NOTICES",
                    // MEMBERS (M6 step 66): the detail's
                    // left-half button between the notices
                    // toggle and the composer row (halved by
                    // step 70) — the group's member list opens
                    // from it.
                    membersLabel = "MEMBERS",
                    // ROLES (M6 step 70): the detail's
                    // right-half button between the notices
                    // toggle and the composer row — the group's
                    // role list opens from it.
                    rolesLabel = "ROLES",
                    // NOTICES TOGGLE (M6 step 64): the detail's
                    // full-width button under the four detail
                    // lines — "NOTICES: ON" teal while the
                    // group's notices reach us, "NOTICES: OFF"
                    // dim while they do not; the label is the
                    // membership's word, read the same frame.
                    noticesToggleLabel = if (entry.acceptNotices) "NOTICES: ON" else "NOTICES: OFF",
                    noticesToggleOn = entry.acceptNotices,
                    // PAY (M6 step 59): the detail's third
                    // composer-row button — the group's gift,
                    // lit while the pay arm is live, its label
                    // naming the draft once one stands.
                    payArmed = groupPayArmed,
                    payDraft = groupPayDraft,
                )
            } else {
                val listed = groupMembership.listedMemberships()
                val count = membershipPageCount(listed)
                val page = membershipPage.coerceIn(0, count - 1)
                MembershipPanelState(
                    mode = MembershipPanelMode.LIST,
                    rows = membershipPageRows(listed, page).map {
                        MembershipRow(
                            it.id, it.displayName(),
                            groupLog.sessionForGroup(it.id) != null,
                            isActive = activeGroup.isActive(it.id),
                        )
                    },
                    page = page,
                    pageCount = count,
                    hover = hover,
                    status = membershipStatus,
                    statusError = membershipStatusError,
                    // SEARCH (M6 step 117): lit while the group-search
                    // arm is live, so the membership list says the
                    // search flow's state without the status line.
                    searchArmed = groupSearchArmed,
                )
            }
            val cached = lastMembershipPixels
            if (cached != null && lastMembershipState == state) return cached
            val pixels = renderMembershipPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastMembershipPixels = pixels
            lastMembershipState = state
            return pixels
        }
        if (groupOpen) {
            // The group view (M6 step 6): the session list, or
            // one session when a session is open — the session
            // is read from the live log each frame, so a line
            // arriving while the view is open shows at once. A
            // session whose log cleared under it falls back to
            // the list, never a dead view.
            val sessionId = groupSessionId
            val session = sessionId?.let { groupLog.session(it) }
            val state = if (session != null) {
                GroupPanelState(
                    mode = GroupPanelMode.SESSION,
                    groupName = session.displayName(),
                    lines = session.panelLines(),
                    draft = groupDraft,
                    cursor = groupCursor,
                    hover = hover,
                    status = groupStatus,
                    statusError = groupStatusError,
                    // LEAVE (M6 step 54): the session view's
                    // top-right button — "LEAVING" while the
                    // grid's answer is in flight, "LEAVE?"
                    // lit while the arm is live for this
                    // group, "LEAVE" otherwise. A tap while
                    // the arm is live for another group
                    // re-targets to this one, never confirms
                    // the other.
                    leaveLabel = if (leavingGroupId == session.groupId) "LEAVING"
                        else if (groupLeave.armed && groupLeave.pendingId == session.groupId) "LEAVE?"
                        else "LEAVE",
                    leaveArmed = groupLeave.armed && groupLeave.pendingId == session.groupId,
                    // MUTE (M6 step 63): the session view's
                    // top-row button, on the FRIENDS rect the
                    // session view hides — "MUTED", dimmed,
                    // while this group is muted, "MUTE"
                    // otherwise. A tap mutes the group at
                    // once (the one-tap rule, step 53).
                    muteLabel = if (mutedObjects.isGroupMuted(session.groupId)) "MUTED" else "MUTE",
                    muteDimmed = mutedObjects.isGroupMuted(session.groupId),
                )
            } else {
                GroupPanelState(
                    mode = GroupPanelMode.LIST,
                    sessions = groupLog.listedSessions().take(GROUP_PANEL_VISIBLE_SESSIONS),
                    hover = hover,
                    status = groupStatus,
                    statusError = groupStatusError,
                    inviteCount = groupInviteLog.totalUnanswered,
                )
            }
            val cached = lastGroupPixels
            if (cached != null && lastGroupState == state) return cached
            val pixels = renderGroupPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastGroupPixels = pixels
            lastGroupState = state
            return pixels
        }
        val draft = friendRightsDraft
        if (draft != null) {
            // The friend-rights editor (M6 step 88): the draft
            // is read from the live value each frame, so an
            // echo re-seeding it under an open editor redraws
            // at once. The name comes from the region connect's
            // display-name cache — an unresolved friend reads
            // "Resident" until the lookup answers, never a UUID.
            // The branch sits above the friends list, so the
            // editor draws over the list like the profile sits
            // over the IM thread.
            val names = regionConnect?.displayNames?.names ?: emptyMap()
            val state = FriendRightsPanelState(
                name = names[draft.friendId] ?: "Resident",
                draft = draft,
                hover = hover,
                status = friendRightsStatus,
                statusError = friendRightsStatusError,
            )
            val cached = lastFriendRightsPixels
            if (cached != null && lastFriendRightsState == state) return cached
            val pixels = renderFriendRightsPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastFriendRightsPixels = pixels
            lastFriendRightsState = state
            return pixels
        }
        if (friendsOpen) {
            // The friends list (M6 step 39): the rows are read
            // from the live friends value each frame, so a name
            // resolving or a friend coming online while the view
            // is open re-sorts them at once. The names come from
            // the region connect's display-name cache — an
            // unresolved friend reads "Resident" until the
            // lookup answers, never a UUID.
            val names = regionConnect?.displayNames?.names ?: emptyMap()
            val state = FriendListPanelState(
                rows = friends.listedFriends(names).take(FRIEND_LIST_PANEL_VISIBLE_ROWS),
                hover = hover,
                status = friendListStatus,
                statusError = friendListStatusError,
                removeArmed = friendRemove.armed,
                removePendingId = friendRemove.pendingId,
                rightsArmed = friendRightsArmed,
                // The add flow is live while ADD is latched
                // (the name keyboard open, or the draft
                // standing for its second tap) or a search is
                // in flight (M6 step 104).
                addArmed = friendAddArmed || friendAddSearch != null,
            )
            val cached = lastFriendListPixels
            if (cached != null && lastFriendListState == state) return cached
            val pixels = renderFriendListPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastFriendListPixels = pixels
            lastFriendListState = state
            return pixels
        }
        if (imOpen) {
            // The IM view (M6 step 4): the thread list, or one
            // thread when a peer is open — the thread is read
            // from the live log each frame, so a line arriving
            // while the view is open shows at once. A peer whose
            // thread vanished (the log cleared under it) falls
            // back to the list, never a dead view. Typing
            // presence (M6 step 7) is pruned with the frame time
            // into a local copy — the volatile is never written
            // here — so an expired entry vanishes from the panel
            // the frame it times out, a typing peer reads
            // "(typing)" on their list row, and the open thread
            // shows "… is typing..." on its status line.
            val nowMs = System.currentTimeMillis()
            val liveTyping = typing.prune(nowMs)
            val peer = imPeer
            val thread = peer?.let { imLog.thread(it) }
            val state = if (thread != null) {
                ImPanelState(
                    mode = ImPanelMode.THREAD,
                    peerName = thread.peerName,
                    lines = thread.panelLines(),
                    draft = imDraft,
                    cursor = imCursor,
                    hover = hover,
                    status = imStatus,
                    statusError = imStatusError,
                    typingLine = liveTyping.typingLine(peer, nowMs) ?: "",
                )
            } else {
                ImPanelState(
                    mode = ImPanelMode.LIST,
                    threads = imLog.listedThreads().take(IM_PANEL_VISIBLE_THREADS),
                    hover = hover,
                    status = imStatus,
                    statusError = imStatusError,
                    typingPeers = liveTyping.entries.keys,
                    // The FRIENDS button (M6 step 39) — list-only:
                    // it opens the friends list, badged with the
                    // online count while any friend is online.
                    showFriendsButton = true,
                    friendsOnline = friends.onlineCount,
                )
            }
            val cached = lastImPixels
            if (cached != null && lastImState == state) return cached
            val pixels = renderImPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastImPixels = pixels
            lastImState = state
            return pixels
        }
        if (pointPickerItem != null) {
            // The attachment-point picker (M6 step 17): the
            // item the wearer tapped + the picker's page, read
            // from the live state each frame, so a page turn
            // swaps the rows at once. The title carries the
            // page because the status line belongs to the wear
            // result, not the paging.
            val item = pointPickerItem!!
            val pageCount = attachmentPointPageCount()
            val page = pointPickerPage.coerceIn(0, pageCount - 1)
            val state = AttachmentPickerPanelState(
                title = "POINT FOR ${wearDisplayName(item)} (${page + 1}/$pageCount)",
                rows = attachmentPointPageRows(page),
                page = page,
                pageCount = pageCount,
                hover = hover,
                status = inventoryStatus,
                statusError = inventoryStatusError,
            )
            val cached = lastPickerPixels
            if (cached != null && lastPickerState == state) return cached
            val pixels = renderAttachmentPickerPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastPickerPixels = pixels
            lastPickerState = state
            return pixels
        }
        if (muteListOpen) {
            // The mute-list view (M6 step 37): the muted
            // objects, or one object's detail — the rows are
            // read from the live set each frame, so an unmute
            // landing while the view is open drops its row at
            // once, and a detail whose object left the set
            // falls back to the list, never a dead view. The
            // inventory view stays open underneath; BACK from
            // the list returns to it.
            val rows = listedMuteRows(
                mutedObjects.mutedObjectIds, mutedObjectNames, unsyncedMuteIds,
                mutedObjects.mutedResidentIds, mutedResidentNames,
                mutedObjects.mutedGroupIds, mutedGroupNames,
            )
            val row = muteListRowId?.let { id -> rows.firstOrNull { it.id == id } }
            val state = if (row != null) {
                MuteListPanelState(
                    mode = MuteListPanelMode.DETAIL,
                    row = row,
                    hover = hover,
                    status = muteListStatus,
                    statusError = muteListStatusError,
                )
            } else {
                MuteListPanelState(
                    mode = MuteListPanelMode.LIST,
                    rows = rows.take(MUTE_LIST_PANEL_VISIBLE_ROWS),
                    hover = hover,
                    status = muteListStatus,
                    statusError = muteListStatusError,
                )
            }
            val cached = lastMuteListPixels
            if (cached != null && lastMuteListState == state) return cached
            val pixels = renderMuteListPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastMuteListPixels = pixels
            lastMuteListState = state
            return pixels
        }
        if (giveRecipientOpen) {
            // The give-recipient picker (M6 step 45): the
            // nearby residents for the picked item, read
            // live each frame, so a resident walking in or
            // out, or a name resolving, moves their row at
            // once. The page clamps against the live list, so
            // a feed that shrank it never reads past the
            // end. The pick stands underneath — BACK returns
            // to the inventory view with the picked row still
            // marked. The title reads "GIVE TO": the move
            // picker's shape, the give verb — and unlike the
            // folder pickers, the rows are residents, so the
            // picker carries its own state + renderer.
            val all = giveRecipients(lastPresence)
            val count = giveRecipientPageCount(all)
            val page = giveRecipientPage.coerceIn(0, count - 1)
            val state = GiveRecipientPanelState(
                rows = giveRecipientPageRows(all, page),
                page = page,
                pageCount = count,
                hover = hover,
                status = giveRecipientStatus,
                statusError = giveRecipientStatusError,
            )
            val cached = lastGiveRecipientPixels
            if (cached != null && lastGiveRecipientState == state) return cached
            val pixels = renderGiveRecipientPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastGiveRecipientPixels = pixels
            lastGiveRecipientState = state
            return pixels
        }
        if (copyFolderOpen) {
            // The copy-folder picker (M6 step 44): the
            // destination folders for the picked item, read
            // live each frame, so a fetch landing while the
            // view is open fills its rows at once. The page
            // clamps against the live list, so a fetch that
            // shrank it never reads past the end. The pick
            // stands underneath — BACK returns to the
            // inventory view with the picked row still marked.
            // The title reads "COPY TO": the move picker's
            // shape, the copy verb — and unlike the move list,
            // the item's own folder is listed, because a copy
            // there is a legitimate duplicate.
            val all = copyFolders(inventory)
            val count = moveFolderPageCount(all)
            val page = copyFolderPage.coerceIn(0, count - 1)
            val state = MoveFolderPanelState(
                title = "COPY TO",
                rows = moveFolderPageRows(all, page),
                page = page,
                pageCount = count,
                hover = hover,
                status = copyFolderStatus,
                statusError = copyFolderStatusError,
            )
            val cached = lastCopyFolderPixels
            if (cached != null && lastCopyFolderState == state) return cached
            val pixels = renderMoveFolderPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastCopyFolderPixels = pixels
            lastCopyFolderState = state
            return pixels
        }
        if (moveFolderOpen) {
            // The move-folder picker (M6 step 40): the
            // destination folders for the picked item, read
            // live each frame, so a fetch landing while the
            // view is open fills its rows at once. The page
            // clamps against the live list, so a fetch that
            // shrank it never reads past the end. The pick
            // stands underneath — BACK returns to the
            // inventory view with the picked row still marked.
            val pendingId = inventoryMove.pendingId
            val all = pendingId?.let { moveFolders(inventory, it) } ?: emptyList()
            val count = moveFolderPageCount(all)
            val page = moveFolderPage.coerceIn(0, count - 1)
            val state = MoveFolderPanelState(
                rows = moveFolderPageRows(all, page),
                page = page,
                pageCount = count,
                hover = hover,
                status = moveFolderStatus,
                statusError = moveFolderStatusError,
            )
            val cached = lastMoveFolderPixels
            if (cached != null && lastMoveFolderState == state) return cached
            val pixels = renderMoveFolderPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastMoveFolderPixels = pixels
            lastMoveFolderState = state
            return pixels
        }
        if (inventoryOpen) {
            // The inventory view (M6 step 14): one folder's
            // entries — the folder's subfolders (the skeleton
            // already knows them) + its items (once the fetch
            // landed). The entries are read from the live
            // inventory each frame, so a fetch landing while
            // the view is open fills the rows in at once, and a
            // folder that never loaded reads "LOADING..." while
            // its fetch is in flight. A null folder id is the
            // root; a folder whose id the inventory does not
            // know lists nothing, never a guessed folder.
            val folderId = inventoryFolderId ?: inventory.rootId
            val inv = inventory
            val state = InventoryPanelState(
                folderTitle = inv.folderTitle(folderId),
                entries = folderId?.let { inv.listedEntries(it) } ?: emptyList(),
                loading = folderId != null &&
                    inventoryLoadingFolder == folderId &&
                    folderId !in inv.state.loaded,
                hasInventory = inv.hasSkeleton,
                hover = hover,
                status = inventoryStatus,
                statusError = inventoryStatusError,
                wornItemIds = wear.worn.keys + wearables.worn.keys + outfit.wornAttachmentIds,
                playingAnimationIds = playingAnimationIds,
                activeGestureItemIds = activeGestureItemIds,
                mutedCount = mutedObjects.mutedObjectIds.size + mutedObjects.mutedResidentIds.size + mutedObjects.mutedGroupIds.size,
                deleteArmed = inventoryDelete.armed,
                pendingDeleteId = inventoryDelete.pendingId,
                moveArmed = inventoryMove.armed,
                pendingMoveId = inventoryMove.pendingId,
                copyArmed = inventoryCopy.armed,
                pendingCopyId = inventoryCopy.pendingId,
                giveArmed = inventoryGive.armed,
                pendingGiveId = inventoryGive.pendingId,
                renameArmed = inventoryRename.armed,
                pendingRenameId = inventoryRename.pendingId,
                newFolderArmed = inventoryFolderCreate.armed,
            )
            val cached = lastInventoryPixels
            if (cached != null && lastInventoryState == state) return cached
            val pixels = renderInventoryPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastInventoryPixels = pixels
            lastInventoryState = state
            return pixels
        }
        if (landmarkOpen) {
            // The landmark picker (M6 step 21): the wearer's
            // landmarks from the Landmarks folder, read live
            // each frame, so a fetch landing while the view is
            // open fills its rows at once. The page clamps
            // against the live list, so a fetch that shrank it
            // never reads past the end. The status is the
            // picker's own — the teleport listeners write it
            // while this view is open, through setTeleportStatus.
            val all = landmarks(inventory)
            val count = landmarkPageCount(all)
            val page = landmarkPage.coerceIn(0, count - 1)
            val state = LandmarkPanelState(
                entries = landmarkPageRows(all, page),
                page = page,
                pageCount = count,
                loading = landmarkLoading,
                hover = hover,
                status = landmarkStatus,
                statusError = landmarkStatusError,
                createArmed = landmarkCreate.armed,
            )
            val cached = lastLandmarkPixels
            if (cached != null && lastLandmarkState == state) return cached
            val pixels = renderLandmarkPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastLandmarkPixels = pixels
            lastLandmarkState = state
            return pixels
        }
        if (sitOpen) {
            // The sit view (M6 step 31): the requested pose +
            // the last touched object, read live each frame, so
            // a grab landing while the view is open names its
            // target at once, and a sit tap rewrites the state
            // line on the next frame. The status is the view's
            // own — the last send's result.
            val state = SitPanelState(
                sit = sitState,
                hover = hover,
                status = sitStatus,
                statusError = sitStatusError,
            )
            val cached = lastSitPixels
            if (cached != null && lastSitState == state) return cached
            val pixels = renderSitPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastSitPixels = pixels
            lastSitState = state
            return pixels
        }
        if (lureOpen) {
            // The teleport-lure view (M6, step 47): the lure
            // list, or one lure when a lure is open — the lure
            // is read from the live log each frame, so an answer
            // landing while the view is open shows at once (its
            // buttons dim the frame it is answered). A lure
            // whose log cleared under it falls back to the
            // list, never a dead view.
            val sessionId = lureSessionId
            val entry = sessionId?.let { lureLog.entry(it) }
            val state = if (entry != null) {
                LurePanelState(
                    mode = LurePanelMode.LURE,
                    lure = entry,
                    hover = hover,
                    status = lureStatus,
                    statusError = lureStatusError,
                )
            } else {
                LurePanelState(
                    mode = LurePanelMode.LIST,
                    lures = lureLog.listedLures().take(LURE_PANEL_VISIBLE_LURES),
                    hover = hover,
                    status = lureStatus,
                    statusError = lureStatusError,
                )
            }
            val cached = lastLurePixels
            if (cached != null && lastLureState == state) return cached
            val pixels = renderTeleportLurePanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastLurePixels = pixels
            lastLureState = state
            return pixels
        }
        if (historyOpen) {
            // The teleport-history picker (M6 step 60): the
            // login's arrivals, newest first, read live each
            // frame, so an arrival landing while the view is
            // open fills its rows at once. The page clamps
            // against the live list, so a fresh login that
            // cleared it never reads past the end.
            val all = teleportHistory.listedEntries()
            val count = teleportHistoryPageCount(all)
            val page = historyPage.coerceIn(0, count - 1)
            val state = TeleportHistoryPanelState(
                entries = teleportHistoryPageRows(all, page),
                page = page,
                pageCount = count,
                hover = hover,
            )
            val cached = lastHistoryPixels
            if (cached != null && lastHistoryState == state) return cached
            val pixels = renderTeleportHistoryPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastHistoryPixels = pixels
            lastHistoryState = state
            return pixels
        }
        if (placeSearchOpen) {
            // The place-search view (M6, step 119): the grid's
            // last answer to the places-directory search, read
            // from the live values each frame, so a reply
            // landing while the view is open replaces the rows
            // at once, and a detail whose place left the answer
            // falls back to the list, never a dead detail. The
            // search view sits above the teleport view, which
            // stays open underneath it — this branch is checked
            // before the event-search branch, so the place view
            // wins while it is open. The detail needs no name
            // lookup: the reply carries the place's own name,
            // for sale / auction and dwell, and nothing else
            // names it.
            val search = placeSearchSearch
            val searching = search != null
            val rows = placeSearchPageRows(placeSearchResults, placeSearchPage).map {
                PlaceSearchRow(
                    parcelId = it.parcelId,
                    displayName = it.name,
                    dwell = it.dwell,
                )
            }
            val detailHit = placeSearchDetailId?.let { id ->
                placeSearchResults.firstOrNull { it.parcelId == id }
            }
            val detail = detailHit?.let {
                PlaceSearchDetail(
                    name = it.name,
                    forSale = it.forSale,
                    auction = it.auction,
                    dwell = it.dwell,
                )
            }
            val state = PlaceSearchPanelState(
                rows = rows,
                page = placeSearchPage.coerceIn(0, placeSearchPageCount(placeSearchResults) - 1),
                pageCount = placeSearchPageCount(placeSearchResults),
                hover = hover,
                status = placeSearchStatus,
                statusError = placeSearchStatusError,
                searching = searching,
                detail = detail,
                findingPlace = placeTeleportFetch != null,
            )
            val cached = lastPlaceSearchPixels
            if (cached != null && lastPlaceSearchState == state) return cached
            val pixels = renderPlaceSearchPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastPlaceSearchPixels = pixels
            lastPlaceSearchState = state
            return pixels
        }
        if (eventSearchOpen) {
            // The event-search view (M6, step 118): the grid's
            // last answer to the events-directory search, read
            // from the live values each frame, so a reply
            // landing while the view is open replaces the rows
            // at once, and a detail whose event left the answer
            // falls back to the list, never a dead detail. The
            // search view sits above the teleport view, which
            // stays open underneath it — this branch is checked
            // first, so the search view wins while it is open.
            // The detail's host name resolves live through the
            // display-name cache ("Resident" while unresolved),
            // the way the nameplates do.
            val search = eventSearchSearch
            val searching = search != null
            val rows = eventSearchPageRows(eventSearchResults, eventSearchPage).map {
                EventSearchRow(
                    eventId = it.eventId,
                    displayName = it.name,
                    date = it.date,
                    ownerId = it.ownerId,
                )
            }
            val detailHit = eventSearchDetailId?.let { id ->
                eventSearchResults.firstOrNull { it.eventId == id }
            }
            val detail = detailHit?.let {
                EventSearchDetail(
                    name = it.name,
                    date = it.date,
                    hostName = regionConnect?.displayNames?.names?.get(it.ownerId) ?: "Resident",
                    maturity = eventMaturityWord(it.eventFlags),
                )
            }
            val state = EventSearchPanelState(
                rows = rows,
                page = eventSearchPage.coerceIn(0, eventSearchPageCount(eventSearchResults) - 1),
                pageCount = eventSearchPageCount(eventSearchResults),
                hover = hover,
                status = eventSearchStatus,
                statusError = eventSearchStatusError,
                searching = searching,
                detail = detail,
            )
            val cached = lastEventSearchPixels
            if (cached != null && lastEventSearchState == state) return cached
            val pixels = renderEventSearchPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastEventSearchPixels = pixels
            lastEventSearchState = state
            return pixels
        }
        if (teleportOpen) {
            // The teleport view (M6 step 19): the region +
            // coordinates the wearer types, with the status of
            // the last lookup / request / arrival. The form is
            // read live each frame, so a keyboard edit shows on
            // the next frame, and a teleport event landing while
            // the view is open rewrites its status line at once.
            // The region is prefilled with the current region's
            // name when the view opens (the chat view's TELEPORT
            // button), so a same-region teleport needs no typing.
            val state = TeleportPanelState(
                form = teleportForm,
                hover = hover,
                status = teleportStatus,
                statusError = teleportStatusError,
                // The cross-region hint (M6 step 20): drawn only
                // while the event queue is not running — a running
                // queue brings the arrival back, so no fresh-login
                // warning is owed.
                arrivalHandled = regionConnect?.eventQueueRunning == true,
                // The LURES badge (M6, step 47): the unanswered
                // lure count, read live each frame so a lure
                // arriving while the view is open badges the
                // button at once.
                lureCount = lureLog.totalUnanswered,
                // The HISTORY badge (M6, step 60): the recorded
                // arrival count, read live each frame so an
                // arrival landing while the view is open badges
                // the button at once.
                historyCount = teleportHistory.entries.size,
                // The EVENTS button (M6, step 118): lit while the
                // events-search arm is live, so the teleport view
                // says the search flow's state without the status
                // line.
                eventSearchArmed = eventSearchArmed,
                // The PLACES button (M6, step 119): lit while the
                // places-search arm is live, the EVENTS rule.
                placeSearchArmed = placeSearchArmed,
            )
            val cached = lastTeleportPixels
            if (cached != null && lastTeleportState == state) return cached
            val pixels = renderTeleportPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastTeleportPixels = pixels
            lastTeleportState = state
            return pixels
        }
        if (radarOpen) {
            // The radar view (M6 step 27, RANGE in step 28):
            // the north-up plot of the nearby residents + the
            // tap-to-IM list — the plot is read fresh each
            // frame, so a resident walking in or out moves
            // their dot the frame the feed says so, and a name
            // resolving lights their dot up at once. NEARBY
            // plots the scene's presence (the centre is the
            // avatar's region position — the rig placement's
            // feet, the head directly above them, so the plot's
            // x / y are the head's); REGION plots the coarse
            // nearby list (the centre is our coarse slot, which
            // the feed carries itself — no placement needed).
            // With neither yet the plot draws empty and the
            // status reads NOT CONNECTED.
            val head = currentRigPlacement()?.avatarPosition
            val presence = lastPresence
            val plot = when (radarRange) {
                RadarRangeMode.NEARBY -> if (head != null && presence != null) {
                    radarPlotFor(presence, head)
                } else {
                    RadarPlot.EMPTY
                }
                RadarRangeMode.REGION -> coarseRadarPlotFor(lastCoarseNearby) { id ->
                    regionConnect?.displayNames?.names?.get(id)
                }
            }
            val known = when (radarRange) {
                RadarRangeMode.NEARBY -> head != null
                RadarRangeMode.REGION -> lastCoarseNearby.you != null
            }
            val state = RadarPanelState(
                plot = plot,
                rows = radarRowsFor(plot),
                headKnown = known,
                mode = radarRange,
                hover = hover,
                status = if (!known) "NOT CONNECTED" else radarStatus,
                statusError = !known || radarStatusError,
                // The OFFER button lights only for an arm
                // latched from this view (M6 step 112) — a
                // profile-latched arm never lights a radar
                // row, and the profile view is closed while
                // the radar is open.
                offerArmedFor = if (lureArmed && lureFromRadar) lureTarget else null,
            )
            val cached = lastRadarPixels
            if (cached != null && lastRadarState == state) return cached
            val pixels = renderRadarPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastRadarPixels = pixels
            lastRadarState = state
            return pixels
        }
        if (chatOpen) {
            val state = ChatPanelState(
                lines = chatLog.panelLines(),
                draft = chatDraft,
                cursor = chatCursor,
                hover = hover,
                status = chatStatus,
                statusError = chatStatusError,
                imUnread = imLog.totalUnread,
                groupUnread = groupLog.totalUnread,
                offerUnanswered = offerLog.totalUnanswered,
                friendUnanswered = friendLog.totalUnanswered,
                balanceRefreshing = balanceRequestedAtMs != 0L,
            )
            val cached = lastChatPixels
            if (cached != null && lastChatState == state) return cached
            val pixels = renderChatPanelPixels(
                state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
            )
            lastChatPixels = pixels
            lastChatState = state
            return pixels
        }
        val state = formSnapshot.copy(hover = hover)
        val cached = lastFormPixels
        if (cached != null && lastFormPixelsState == state) return cached
        val pixels = renderLoginFormPixels(
            state, panel.geometry.pixelWidth, panel.geometry.pixelHeight,
        )
        lastFormPixels = pixels
        lastFormPixelsState = state
        return pixels
    }

    /**
     * A VR panel click (M4 step 4) — the frame loop delivers it
     * on the loop thread. The snapshot's focus updates here so
     * the next frame's pixels show the focus ring at once; the
     * real View work runs on the UI thread. A click on a text
     * field focuses it (the system keyboard is the on-device
     * typing route — unverified on a Quest) and opens the VR
     * keyboard (M4 step 5); a checkbox toggles; the LOG IN button
     * logs in; the CAPTURE button opens the capture-settings view
     * (M5 step 4). A click while a login is in flight is ignored —
     * the button is disabled then — and a click on no field does
     * nothing. While the keyboard is up, the click goes to its
     * keys instead: a character / backspace edits the focused
     * field's text at its cursor (M4 step 7 — the "<" / ">" keys
     * move the cursor, the value box draws the caret), DONE closes
     * the keyboard and returns to the form, SYM / ABC flips the
     * keyboard's page (M4 step 6), and a click on no key does
     * nothing. While the
     * capture view is up, the click goes to its rows instead: a
     * toggle row flips its toggle (or refuses, with the reason on
     * the status line, when the capability is not PRESENT), the
     * CALIBRATE row takes the pose calibration from the live head
     * pose (or reports NO HEAD TRACKING YET when VR is not
     * running yet), DONE closes the view and returns to the form.
     * While the chat view is up (M6 step 2), the click goes to
     * its items instead — but only when the keyboard is not up
     * from it: the composer opens the VR keyboard on the draft
     * (DONE on the keyboard returns to the chat view), SEND sends
     * the draft, DONE closes the view and hides the panel, IMS
     * opens the IM thread list (M6 step 4), and a tap on the log
     * itself does nothing. While the IM view is up (M6 step 4),
     * the click goes to its items instead — but only when the
     * keyboard is not up from it: a thread row opens that
     * thread (and marks it read), BACK returns to the chat view
     * from the list or to the list from a thread, the thread's
     * composer opens the VR keyboard on the IM draft, SEND sends
     * the reply, and a tap on the log itself does nothing.
     * While the group view is up (M6 step 6), the click goes
     * to its items instead — but only when the keyboard is not
     * up from it: a session row opens that session (and marks
     * it read), BACK returns to the chat view from the list or
     * to the list from a session, the session's composer opens
     * the VR keyboard on the group draft, SEND sends the reply,
     * and a tap on the log itself does nothing. While the offer
     * view is up (M6 step 9), the click goes to its hits
     * instead — the offer view has no composer, so the keyboard
     * never opens from it: a row opens that offer, BACK returns
     * to the chat view from the list or to the list from an
     * offer, and ACCEPT / DECLINE answers it (a tap on an
     * already-answered offer sends nothing). While the friend
     * view is up (M6 step 11), the click goes to its hits
     * instead — the friend view has no composer either: a row
     * opens that request, BACK returns to the chat view from
     * the list or to the list from a request, and ACCEPT /
     * DECLINE answers it (a tap on an already-answered request
     * sends nothing). While the inventory view is up (M6 step
     * 14), the click goes to its hits instead — the inventory
     * view has no composer either: a folder row opens that
     * folder (fetching its contents when they are not loaded
     * yet), an item row does nothing (items are read-only here
     * for now — wearing is a later step), and BACK walks back
     * up: to the parent folder from a subfolder, to the chat
     * view from the root. While the teleport view is up (M6
     * step 19), the click goes to its items instead — but only
     * when the keyboard is not up from it: a field opens the VR
     * keyboard on that field (DONE on the keyboard returns to
     * the teleport view), TELEPORT sends the parsed form (the
     * region lookup, then the request), HOME sends the
     * teleport-home request, and BACK returns to the chat view.
     */
    private fun onPanelClick(click: PanelClick) {
        // The script dialog view (M6 step 29): the queue's
        // current dialog — a button answers it, the textbox
        // composer opens the VR keyboard on the dialog draft
        // (DONE on the keyboard returns to the dialog view),
        // SEND sends the draft on the dialog's channel, IGNORE
        // dismisses it and shows the next queued dialog (or
        // falls back to whatever was open before the dialog
        // arrived), and MUTE (M6 step 35) mutes the dialog's
        // object and drops its queued dialogs. The dialog is a layer over the other views,
        // so its branch runs first: while a dialog is up, no
        // click reaches the view underneath it. An answer tap
        // sends the answer and removes the dialog from the queue
        // only after the send succeeds, so a failed send never
        // reads as answered — and a tap on an empty grid cell
        // sends nothing at all.
        if (dialogOpen && keyboardField == null) {
            val entry = scriptDialogs.current
            if (entry == null) {
                dialogOpen = false
                dialogOpenedPanel = false
            } else {
                when (val hit = ScriptDialogPanelLayout.hitAt(click.u, click.v, entry)) {
                    null -> return
                    ScriptDialogPanelHit.Ignore -> dismissDialog(entry)
                    ScriptDialogPanelHit.Mute -> muteDialog(entry)
                    is ScriptDialogPanelHit.Button -> answerDialogButton(entry, hit.index)
                    ScriptDialogPanelHit.Composer -> {
                        this.keyboardField = LoginFormField.DIALOG
                        keyboard.reset()
                    }
                    ScriptDialogPanelHit.Send -> sendDialogText(entry)
                }
            }
            return
        }
        // The script permission view (M6 step 30): the queue's
        // current request — GRANT answers it with the full
        // requested permission set, DENY answers it with none
        // (a reply, not silence — the script hears the
        // refusal), and MUTE (M6 step 35) denies it first and
        // then mutes the object. The question is a layer over the other
        // views, so its branch runs after the dialog's: while
        // a dialog is up, no click reaches the question
        // underneath it. An answer tap sends the answer and
        // removes the request from the queue only after the
        // send succeeds, so a failed send never reads as
        // answered.
        if (questionOpen && keyboardField == null) {
            val entry = scriptQuestions.current
            if (entry == null) {
                questionOpen = false
                questionOpenedPanel = false
            } else {
                when (val hit = ScriptQuestionPanelLayout.hitAt(click.u, click.v, entry)) {
                    null -> return
                    ScriptQuestionPanelHit.Grant -> answerQuestion(entry, grant = true)
                    ScriptQuestionPanelHit.Deny -> answerQuestion(entry, grant = false)
                    ScriptQuestionPanelHit.Mute -> muteQuestion(entry)
                }
            }
            return
        }
        // The object inspector (M6 step 81): BACK closes it and
        // REFRESH re-asks it (M6 step 89) — returning to the
        // world (or the chat view underneath it, when Y opened
        // one while the inspector was up). The inspector is a
        // layer over the other views, so its branch runs after
        // the dialog's and the question's: while either is up, no
        // click reaches the inspector underneath it. A click
        // that lands on no hit sends nothing at all. A REFRESH
        // tap while a request is already in flight is inert —
        // the button is dimmed then, so the tap promises
        // nothing (the invite view's in-flight guard).
        if (payObjectOpen && keyboardField == null) {
            // The object pay view (M6 object pay, step 109):
            // a sub-view of the inspector, so this branch sits
            // before the inspector's — while the pay view is
            // open its hits take the panel. A preset tap
            // selects (tapping the selected one again
            // deselects); CUSTOM opens the keyboard on the
            // amount field when the price allows custom
            // amounts, and does nothing when it hides them
            // (the row draws dimmed then); SEND confirms the
            // payment; BACK returns to the inspector.
            val id = inspectObjectId
            val entry = id?.let { objectInspect.entryFor(it) }
            val payPrice = id?.let { objectInspect.payPriceFor(it) }
            if (id == null || entry == null || payPrice == null) {
                closePayObjectView()
                return
            }
            when (val hit = ObjectPayPanelLayout.hitAt(click.u, click.v, payPrice.visiblePresetButtons)) {
                null -> return
                ObjectPayPanelHit.Back -> closePayObjectView()
                is ObjectPayPanelHit.Preset -> {
                    payObjectSelected = if (payObjectSelected == hit.amount) null else hit.amount
                    val amount = objectPayAmountToSend(payObjectSelected, payObjectDraft)
                    payObjectStatus = amount?.let { objectPayApplyLine(it, entry.name) } ?: ""
                    payObjectStatusError = false
                }
                ObjectPayPanelHit.Custom -> {
                    if (payPrice.allowCustomAmount) {
                        keyboardField = LoginFormField.PAY_OBJECT_AMOUNT
                        keyboard.reset()
                    }
                }
                ObjectPayPanelHit.Send -> payFromInspectObject()
            }
            return
        }
        if (inspectOpen && keyboardField == null) {
            val inspectEntry = inspectObjectId?.let { objectInspect.entryFor(it) }
            val inspectPayPrice = inspectObjectId?.let { objectInspect.payPriceFor(it) }
            when (ObjectInspectPanelLayout.hitAt(click.u, click.v, buyVisible(inspectEntry), payObjectVisible(inspectPayPrice))) {
                null -> return
                ObjectInspectPanelHit.Back -> closeInspectPanel()
                ObjectInspectPanelHit.Refresh -> {
                    val id = inspectObjectId
                    if (id != null && !objectInspect.isLoading(id)) {
                        // M6 step 95 — a refresh re-asks the
                        // listing, so an armed confirm must not
                        // outlive the listing it was armed on:
                        // the buy arm disarms with the tap.
                        buyArm = buyArm.disarm()
                        refreshObjectInspect()
                    }
                }
                ObjectInspectPanelHit.Buy -> {
                    val id = inspectObjectId
                    val entry = id?.let { objectInspect.entryFor(it) }
                    if (id != null && entry != null && buyVisible(entry)) buyFromInspect(id, entry)
                }
                ObjectInspectPanelHit.Pay -> {
                    val id = inspectObjectId
                    val entry = id?.let { objectInspect.entryFor(it) }
                    val payPrice = id?.let { objectInspect.payPriceFor(it) }
                    if (id != null && entry != null && payPrice != null && payObjectVisible(payPrice)) {
                        openPayObjectView(entry, payPrice)
                    }
                }
            }
            return
        }
        // The offer view (M6 step 9): the offer list, or one
        // offer's ACCEPT / DECLINE — the click goes to its
        // hits instead, and never to the keyboard (the offer
        // view has no composer, so no keyboard ever opens from
        // it). A row opens that offer; BACK returns to the chat
        // view from the list or to the list from an offer; an
        // answer tap sends the answer and marks the entry only
        // after the send succeeds, so a failed send never reads
        // as answered — and a tap on an already-answered offer
        // sends nothing at all.
        if (offerOpen && keyboardField == null) {
            val sessionId = offerSessionId
            if (sessionId != null) {
                // One offer: ACCEPT, DECLINE, BACK.
                when (OfferDetailLayout.hitAt(click.u, click.v)) {
                    null -> return
                    OfferDetailHit.Back -> {
                        // BACK to the offer list — the status
                        // clears with the view.
                        offerSessionId = null
                        offerStatus = ""
                    }
                    OfferDetailHit.Accept -> answerOffer(sessionId, true)
                    OfferDetailHit.Decline -> answerOffer(sessionId, false)
                }
                return
            }
            when (val hit = OfferPanelLayout.hitAt(click.u, click.v)) {
                null -> return
                OfferPanelHit.Back -> {
                    // BACK to the chat view — the status clears
                    // with the view.
                    offerOpen = false
                    offerSessionId = null
                    offerStatus = ""
                }
                is OfferPanelHit.OfferRow -> {
                    val offers = offerLog.listedOffers().take(OFFER_PANEL_VISIBLE_OFFERS)
                    val offer = offers.getOrNull(hit.index) ?: return
                    // Opening an offer marks nothing — only an
                    // answer clears the unanswered count, offer
                    // by offer.
                    offerSessionId = offer.sessionId
                    offerStatus = ""
                }
            }
            return
        }
        // The friend view (M6 step 11): the friend list, or one
        // request's ACCEPT / DECLINE — the click goes to its
        // hits instead, and never to the keyboard (the friend
        // view has no composer, so no keyboard ever opens from
        // it). A row opens that request; BACK returns to the chat
        // view from the list or to the list from a request; an
        // answer tap sends the answer and marks the entry only
        // after the send succeeds, so a failed send never reads
        // as answered — and a tap on an already-answered request
        // sends nothing at all.
        if (friendOpen && keyboardField == null) {
            val sessionId = friendSessionId
            if (sessionId != null) {
                // One request: ACCEPT, DECLINE, BACK.
                when (FriendDetailLayout.hitAt(click.u, click.v)) {
                    null -> return
                    FriendDetailHit.Back -> {
                        // BACK to the friend list — the status
                        // clears with the view.
                        friendSessionId = null
                        friendStatus = ""
                    }
                    FriendDetailHit.Accept -> answerFriend(sessionId, true)
                    FriendDetailHit.Decline -> answerFriend(sessionId, false)
                }
                return
            }
            when (val hit = FriendPanelLayout.hitAt(click.u, click.v)) {
                null -> return
                FriendPanelHit.Back -> {
                    // BACK to the chat view — the status clears
                    // with the view.
                    friendOpen = false
                    friendSessionId = null
                    friendStatus = ""
                }
                is FriendPanelHit.FriendRow -> {
                    val friends = friendLog.listedFriends().take(FRIEND_PANEL_VISIBLE_FRIENDS)
                    val friend = friends.getOrNull(hit.index) ?: return
                    // Opening a request marks nothing — only an
                    // answer clears the unanswered count, request
                    // by request.
                    friendSessionId = friend.sessionId
                    friendStatus = ""
                }
            }
            return
        }
        // The attachment-point picker (M6 step 17): the
        // point list for the item the wearer tapped — the
        // click goes to its hits instead of the inventory
        // list, and never to the keyboard (the picker has no
        // composer, so no keyboard ever opens from it). A
        // point row wears the item at that point and closes
        // the picker back to the inventory view; PREV / NEXT
        // walk the pages (a no-op past either end); BACK
        // closes it without wearing.
        if (pointPickerItem != null && keyboardField == null) {
            val item = pointPickerItem!!
            when (val hit = AttachmentPickerLayout.hitAt(click.u, click.v)) {
                null -> return
                AttachmentPickerHit.Back -> closePointPicker()
                AttachmentPickerHit.Prev -> {
                    pointPickerPage = (pointPickerPage - 1)
                        .coerceAtLeast(0)
                }
                AttachmentPickerHit.Next -> {
                    pointPickerPage = (pointPickerPage + 1)
                        .coerceAtMost(attachmentPointPageCount() - 1)
                }
                is AttachmentPickerHit.PointRow -> {
                    val row = attachmentPointPageRows(pointPickerPage)
                        .getOrNull(hit.index) ?: return
                    wearItemAtPoint(item, row.pointId)
                }
            }
            return
        }
        // The mute-list view (M6 step 37): the muted-object
        // list, or one object's detail — but only when the
        // keyboard is not up from it (the view opens no
        // keyboard, so this is the whole branch). A detail
        // whose object left the set falls back to the list;
        // BACK from the list returns to the inventory view,
        // BACK from a detail returns to the list.
        if (muteListOpen && keyboardField == null) {
            val rowId = muteListRowId
            if (rowId != null) {
                when (val hit = MuteListDetailLayout.hitAt(click.u, click.v)) {
                    null -> return
                    MuteListDetailHit.Back -> {
                        muteListRowId = null
                        muteListStatus = ""
                    }
                    MuteListDetailHit.Unmute -> {
                        val rows = listedMuteRows(
                            mutedObjects.mutedObjectIds, mutedObjectNames, unsyncedMuteIds,
                            mutedObjects.mutedResidentIds, mutedResidentNames,
                            mutedObjects.mutedGroupIds, mutedGroupNames,
                        )
                        val row = rows.firstOrNull { it.id == rowId } ?: run {
                            muteListRowId = null
                            return
                        }
                        unmuteMuteListRow(row)
                    }
                }
                return
            }
            when (val hit = MuteListPanelLayout.hitAt(click.u, click.v)) {
                null -> return
                MuteListPanelHit.Back -> {
                    muteListOpen = false
                    muteListStatus = ""
                }
                is MuteListPanelHit.Row -> {
                    val rows = listedMuteRows(
                        mutedObjects.mutedObjectIds, mutedObjectNames, unsyncedMuteIds,
                        mutedObjects.mutedResidentIds, mutedResidentNames,
                        mutedObjects.mutedGroupIds, mutedGroupNames,
                    ).take(MUTE_LIST_PANEL_VISIBLE_ROWS)
                    val row = rows.getOrNull(hit.index) ?: return
                    muteListRowId = row.id
                    muteListStatus = ""
                }
            }
            return
        }
        // The give-recipient picker (M6 step 45): the
        // nearby residents for the picked item — but only
        // when the keyboard is not up from it (the view opens
        // no keyboard, so this is the whole branch). A
        // resident row gives the picked item to them; PREV /
        // NEXT walk the pages; BACK returns to the inventory
        // view with the pick standing, so the wearer can pick
        // a different resident instead of starting over.
        // The hit test is the move-folder picker's
        // (`MoveFolderPanelLayout.hitAt`) — the same rows at
        // the same pitch, the same footer — so a FolderRow
        // index reads as a recipient row index here.
        if (giveRecipientOpen && keyboardField == null) {
            val pendingId = inventoryGive.pendingId
            when (val hit = MoveFolderPanelLayout.hitAt(click.u, click.v)) {
                null -> return
                MoveFolderHit.Back -> {
                    giveRecipientOpen = false
                    giveRecipientStatus = ""
                    giveRecipientStatusError = false
                }
                MoveFolderHit.Prev -> {
                    giveRecipientPage = (giveRecipientPage - 1).coerceAtLeast(0)
                }
                MoveFolderHit.Next -> {
                    val rows = giveRecipients(lastPresence)
                    giveRecipientPage = (giveRecipientPage + 1)
                        .coerceAtMost(giveRecipientPageCount(rows) - 1)
                }
                is MoveFolderHit.FolderRow -> {
                    val rows = giveRecipients(lastPresence)
                    val count = giveRecipientPageCount(rows)
                    val page = giveRecipientPage.coerceIn(0, count - 1)
                    val row = giveRecipientPageRows(rows, page).getOrNull(hit.index) ?: return
                    val item = pendingId?.let { id ->
                        inventory.state.items.values.flatten().firstOrNull { it.id == id }
                    } ?: return
                    giveInventoryItem(item, row.agentId, row.label)
                }
            }
            return
        }
        // The copy-folder picker (M6 step 44): the
        // destination folders for the picked item — but only
        // when the keyboard is not up from it (the view opens
        // no keyboard, so this is the whole branch). A folder
        // row copies the picked item there; PREV / NEXT walk
        // the pages; BACK returns to the inventory view with
        // the pick standing, so the wearer can pick a
        // different folder instead of starting over. The
        // item's own folder is a row here, unlike the move
        // picker: a copy there duplicates the item.
        if (copyFolderOpen && keyboardField == null) {
            val pendingId = inventoryCopy.pendingId
            when (val hit = MoveFolderPanelLayout.hitAt(click.u, click.v)) {
                null -> return
                MoveFolderHit.Back -> {
                    copyFolderOpen = false
                    copyFolderStatus = ""
                    copyFolderStatusError = false
                }
                MoveFolderHit.Prev -> {
                    copyFolderPage = (copyFolderPage - 1).coerceAtLeast(0)
                }
                MoveFolderHit.Next -> {
                    val rows = copyFolders(inventory)
                    copyFolderPage = (copyFolderPage + 1)
                        .coerceAtMost(moveFolderPageCount(rows) - 1)
                }
                is MoveFolderHit.FolderRow -> {
                    val rows = copyFolders(inventory)
                    val count = moveFolderPageCount(rows)
                    val page = copyFolderPage.coerceIn(0, count - 1)
                    val row = moveFolderPageRows(rows, page).getOrNull(hit.index) ?: return
                    val item = pendingId?.let { id ->
                        inventory.state.items.values.flatten().firstOrNull { it.id == id }
                    } ?: return
                    copyInventoryItem(item, row.folderId, row.label)
                }
            }
            return
        }
        // The move-folder picker (M6 step 40): the
        // destination folders for the picked item — but only
        // when the keyboard is not up from it (the view opens
        // no keyboard, so this is the whole branch). A folder
        // row moves the picked item there; PREV / NEXT walk
        // the pages; BACK returns to the inventory view with
        // the pick standing, so the wearer can pick a
        // different folder instead of starting over.
        if (moveFolderOpen && keyboardField == null) {
            val pendingId = inventoryMove.pendingId
            when (val hit = MoveFolderPanelLayout.hitAt(click.u, click.v)) {
                null -> return
                MoveFolderHit.Back -> {
                    moveFolderOpen = false
                    moveFolderStatus = ""
                    moveFolderStatusError = false
                }
                MoveFolderHit.Prev -> {
                    moveFolderPage = (moveFolderPage - 1).coerceAtLeast(0)
                }
                MoveFolderHit.Next -> {
                    val rows = pendingId?.let { moveFolders(inventory, it) } ?: emptyList()
                    moveFolderPage = (moveFolderPage + 1)
                        .coerceAtMost(moveFolderPageCount(rows) - 1)
                }
                is MoveFolderHit.FolderRow -> {
                    val rows = pendingId?.let { moveFolders(inventory, it) } ?: emptyList()
                    val count = moveFolderPageCount(rows)
                    val page = moveFolderPage.coerceIn(0, count - 1)
                    val row = moveFolderPageRows(rows, page).getOrNull(hit.index) ?: return
                    val item = pendingId?.let { id ->
                        inventory.state.items.values.flatten().firstOrNull { it.id == id }
                    } ?: return
                    moveInventoryItem(item, row.folderId, row.label)
                }
            }
            return
        }
        // The inventory view (M6 step 14): one folder's
        // entries — the click goes to its hits instead, and
        // never to the keyboard (the inventory view has no
        // composer, so no keyboard ever opens from it). A folder
        // row opens that folder (fetching its contents when they
        // are not loaded yet); an item row wears it (M6 step 15
        // — an attachable object rezzes at its default point, one
        // this login already rezzed detaches, anything else
        // unwearable says so on the status line). BACK walks
        // back up: to the parent folder from a subfolder, to
        // the chat view from the root.
        if (inventoryOpen && keyboardField == null) {
            val folderId = inventoryFolderId ?: inventory.rootId
            when (val hit = InventoryPanelLayout.hitAt(click.u, click.v)) {
                null -> return
                InventoryPanelHit.Muted -> {
                    // MUTED: the mute-list view — the muted
                    // objects, with unmute; BACK returns here.
                    // The status clears on open so a stale
                    // result never reads as this visit's.
                    muteListOpen = true
                    muteListRowId = null
                    muteListStatus = ""
                    muteListStatusError = false
                }
                InventoryPanelHit.Delete -> {
                    // DELETE: latch — or drop — the delete arm
                    // (M6 step 38). Arming clears any pending
                    // mark, so a re-arm never carries a stale
                    // confirm; disarming clears the status, so
                    // a stale "TAP AGAIN" never stands. Arming
                    // DELETE disarms MOVE (M6 step 40), COPY
                    // (M6 step 44), GIVE (M6 step 45), RENAME
                    // (M6 step 41) and NEW FOLDER (M6 step 42)
                    // — the six arms are a radio, so a row tap
                    // is never both a delete and a move, a copy,
                    // a give, a rename or a create.
                    inventoryDelete = inventoryDelete.toggleArmed()
                    inventoryMove = inventoryMove.disarm()
                    inventoryCopy = inventoryCopy.disarm()
                    inventoryGive = inventoryGive.disarm()
                    inventoryRename = inventoryRename.disarm()
                    renameDraft = ""
                    renameCursor = 0
                    inventoryFolderCreate = inventoryFolderCreate.disarm()
                    newFolderDraft = ""
                    newFolderCursor = 0
                    moveFolderOpen = false
                    copyFolderOpen = false
                    giveRecipientOpen = false
                    inventoryStatus =
                        if (inventoryDelete.armed) "DELETE ARMED — TAP AN ITEM" else ""
                    inventoryStatusError = false
                }
                InventoryPanelHit.Move -> {
                    // MOVE: latch — or drop — the move arm
                    // (M6 step 40). Arming clears any picked
                    // mark, so a re-arm never carries a stale
                    // pick; disarming clears the status, so a
                    // stale "PICK THE DESTINATION" never stands.
                    // Arming MOVE disarms DELETE, COPY (M6 step
                    // 44), GIVE (M6 step 45), RENAME (M6 step
                    // 41) and NEW FOLDER (M6 step 42) — the six
                    // arms are a radio, so a row tap is never
                    // both a move and a delete, a copy, a give,
                    // a rename or a create.
                    inventoryMove = inventoryMove.toggleArmed()
                    inventoryDelete = inventoryDelete.disarm()
                    inventoryCopy = inventoryCopy.disarm()
                    inventoryGive = inventoryGive.disarm()
                    inventoryRename = inventoryRename.disarm()
                    renameDraft = ""
                    renameCursor = 0
                    inventoryFolderCreate = inventoryFolderCreate.disarm()
                    newFolderDraft = ""
                    newFolderCursor = 0
                    copyFolderOpen = false
                    giveRecipientOpen = false
                    inventoryStatus =
                        if (inventoryMove.armed) "MOVE ARMED — TAP AN ITEM" else ""
                    inventoryStatusError = false
                }
                InventoryPanelHit.Copy -> {
                    // COPY: latch — or drop — the copy arm
                    // (M6 step 44). Arming clears any picked
                    // mark, so a re-arm never carries a stale
                    // pick; disarming clears the status, so a
                    // stale "PICK THE DESTINATION" never stands.
                    // Arming COPY disarms DELETE, MOVE, GIVE
                    // (M6 step 45), RENAME (M6 step 41) and NEW
                    // FOLDER (M6 step 42) — the six arms are a
                    // radio, so a row tap is never both a copy
                    // and a delete, a move, a give, a rename or
                    // a create.
                    inventoryCopy = inventoryCopy.toggleArmed()
                    inventoryDelete = inventoryDelete.disarm()
                    inventoryMove = inventoryMove.disarm()
                    inventoryGive = inventoryGive.disarm()
                    inventoryRename = inventoryRename.disarm()
                    renameDraft = ""
                    renameCursor = 0
                    inventoryFolderCreate = inventoryFolderCreate.disarm()
                    newFolderDraft = ""
                    newFolderCursor = 0
                    moveFolderOpen = false
                    giveRecipientOpen = false
                    inventoryStatus =
                        if (inventoryCopy.armed) "COPY ARMED — TAP AN ITEM" else ""
                    inventoryStatusError = false
                }
                InventoryPanelHit.Give -> {
                    // GIVE: latch — or drop — the give arm
                    // (M6 step 45). Arming clears any picked
                    // mark, so a re-arm never carries a stale
                    // pick; disarming clears the status, so a
                    // stale "PICK WHO GETS IT" never stands.
                    // Arming GIVE disarms DELETE, MOVE, COPY
                    // (M6 step 44), RENAME (M6 step 41) and NEW
                    // FOLDER (M6 step 42) — the six arms are a
                    // radio, so a row tap is never both a give
                    // and a delete, a move, a copy, a rename or
                    // a create.
                    inventoryGive = inventoryGive.toggleArmed()
                    inventoryDelete = inventoryDelete.disarm()
                    inventoryMove = inventoryMove.disarm()
                    inventoryCopy = inventoryCopy.disarm()
                    inventoryRename = inventoryRename.disarm()
                    renameDraft = ""
                    renameCursor = 0
                    inventoryFolderCreate = inventoryFolderCreate.disarm()
                    newFolderDraft = ""
                    newFolderCursor = 0
                    moveFolderOpen = false
                    copyFolderOpen = false
                    inventoryStatus =
                        if (inventoryGive.armed) "GIVE ARMED — TAP AN ITEM" else ""
                    inventoryStatusError = false
                }
                InventoryPanelHit.Rename -> {
                    // RENAME: apply the standing draft — or
                    // latch / drop the arm (M6 step 41). With
                    // a pending item and a draft, this tap is
                    // the confirm: the rename goes out, and
                    // the arm drops with it. Without a pending
                    // draft it toggles the arm, clearing any
                    // stale draft; arming RENAME disarms DELETE,
                    // MOVE, COPY (M6 step 44), GIVE (M6 step
                    // 45) and NEW FOLDER (M6 step 42) — the six
                    // arms are a radio, so a row tap is never
                    // both a rename and a delete, a move, a copy,
                    // a give or a create.
                    val pendingId = inventoryRename.pendingId
                    if (inventoryRename.armed && pendingId != null) {
                        if (inventoryRename.pendingKind == RenamePendingKind.FOLDER) {
                            val folder = inventory.folders[pendingId]
                            if (folder == null) {
                                inventoryRename = inventoryRename.clearPending()
                                renameDraft = ""
                                renameCursor = 0
                                inventoryStatus = "FOLDER NO LONGER HERE"
                                inventoryStatusError = true
                            } else {
                                renameInventoryFolder(folder, renameDraft)
                            }
                        } else {
                            val item = inventory.state.items.values.flatten()
                                .firstOrNull { it.id == pendingId }
                            if (item == null) {
                                inventoryRename = inventoryRename.clearPending()
                                renameDraft = ""
                                renameCursor = 0
                                inventoryStatus = "ITEM NO LONGER HERE"
                                inventoryStatusError = true
                            } else {
                                renameInventoryItem(item, renameDraft)
                            }
                        }
                    } else {
                        inventoryRename = inventoryRename.toggleArmed()
                        inventoryDelete = inventoryDelete.disarm()
                        inventoryMove = inventoryMove.disarm()
                        inventoryCopy = inventoryCopy.disarm()
                        inventoryGive = inventoryGive.disarm()
                        moveFolderOpen = false
                        copyFolderOpen = false
                        giveRecipientOpen = false
                        renameDraft = ""
                        renameCursor = 0
                        inventoryFolderCreate = inventoryFolderCreate.disarm()
                        newFolderDraft = ""
                        newFolderCursor = 0
                        inventoryStatus =
                            if (inventoryRename.armed) "RENAME ARMED — TAP AN ITEM OR FOLDER" else ""
                        inventoryStatusError = false
                    }
                }
                InventoryPanelHit.NewFolder -> {
                    // NEW FOLDER: apply the standing draft — or
                    // open the keyboard for the name (M6 step
                    // 42). With the arm latched and a valid
                    // draft, this tap is the confirm: the folder
                    // goes out, and the arm drops with it. With
                    // a blank draft it re-opens the keyboard,
                    // prefilled with the draft, so a blank name
                    // can be fixed in place instead of sending a
                    // packet the grid would reject. Without the
                    // arm it latches it — disarming DELETE, MOVE,
                    // COPY (M6 step 44), GIVE (M6 step 45) and
                    // RENAME, the six arms are a radio — and
                    // opens the keyboard on an empty draft.
                    val refusal = validateNewFolderName(newFolderDraft)
                    if (inventoryFolderCreate.armed && refusal == null) {
                        createInventoryFolder(newFolderDraft)
                    } else {
                        if (!inventoryFolderCreate.armed) {
                            inventoryFolderCreate = inventoryFolderCreate.toggleArmed()
                            inventoryDelete = inventoryDelete.disarm()
                            inventoryMove = inventoryMove.disarm()
                            inventoryCopy = inventoryCopy.disarm()
                            inventoryGive = inventoryGive.disarm()
                            inventoryRename = inventoryRename.disarm()
                            renameDraft = ""
                            renameCursor = 0
                            moveFolderOpen = false
                            copyFolderOpen = false
                            giveRecipientOpen = false
                        }
                        this.keyboardField = LoginFormField.NEW_FOLDER
                        keyboard.reset()
                        inventoryStatus = "TYPE THE FOLDER NAME"
                        inventoryStatusError = false
                    }
                }
                InventoryPanelHit.Back -> {
                    // BACK: up one level — to the parent folder
                    // when the open folder has one in the
                    // inventory, else to the chat view (the root
                    // has no parent, and neither does a folder
                    // the inventory does not know). The status
                    // clears with the step up. The pending mark
                    // clears too — a confirm never rides into
                    // another folder — and leaving the view
                    // disarms outright. The new-folder draft
                    // clears with the step up as well (a name
                    // typed for one folder never creates in
                    // another), while the arm stays latched, so
                    // a tap on NEW FOLDER re-opens the keyboard:
                    // the re-edit path.
                    inventoryDelete = inventoryDelete.clearPending()
                    inventoryMove = inventoryMove.clearPending()
                    inventoryCopy = inventoryCopy.clearPending()
                    inventoryGive = inventoryGive.clearPending()
                    inventoryRename = inventoryRename.clearPending()
                    renameDraft = ""
                    renameCursor = 0
                    newFolderDraft = ""
                    newFolderCursor = 0
                    val parent = folderId?.let { inventory.folders[it]?.parentId }
                    if (parent == null) {
                        inventoryOpen = false
                        inventoryFolderId = null
                        closePointPicker()
                        inventoryDelete = inventoryDelete.disarm()
                        inventoryMove = inventoryMove.disarm()
                        inventoryCopy = inventoryCopy.disarm()
                        inventoryGive = inventoryGive.disarm()
                        inventoryRename = inventoryRename.disarm()
                        renameDraft = ""
                        renameCursor = 0
                        inventoryFolderCreate = inventoryFolderCreate.disarm()
                        newFolderDraft = ""
                        newFolderCursor = 0
                        moveFolderOpen = false
                        copyFolderOpen = false
                        giveRecipientOpen = false
                        inventoryStatus = ""
                    } else {
                        openInventoryFolder(parent)
                    }
                }
                is InventoryPanelHit.EntryRow -> {
                    val entries = folderId?.let { inventory.listedEntries(it) } ?: emptyList()
                    val entry = entries.getOrNull(hit.index) ?: return
                    // A folder opens; an item wears (or
                    // detaches, when this login rezzed it) —
                    // unless the delete arm is latched (M6 step
                    // 38): then a folder opens and clears the
                    // pending mark, and an item row marks
                    // pending on its first tap and deletes on
                    // its confirming second — or the move arm
                    // is latched (M6 step 40): then a folder
                    // opens and clears the picked mark, and an
                    // item row picks it up and opens the folder
                    // picker for its destination — or the copy
                    // arm is latched (M6 step 44): then a folder
                    // opens and clears the picked mark, and an
                    // item row picks it up and opens the folder
                    // picker for its destination, the move
                    // picker's shape with a "COPY TO" title — or
                    // the give arm is latched (M6 step 45): then
                    // a folder opens and clears the picked mark,
                    // and an item row picks it up and opens the
                    // recipient picker for the resident who gets
                    // it — or the rename arm is latched (M6 step
                    // 41): then an item row opens the VR keyboard
                    // prefilled with that item's name — and a
                    // folder row opens the keyboard prefilled
                    // with the folder's name instead of opening
                    // it (M6 step 43), or refuses when the folder
                    // is protected or the root — or the
                    // new-folder arm is latched (M6 step 42):
                    // then a folder opens and clears the draft,
                    // and an item row abandons the create and
                    // wears.
                    when (entry) {
                        is InventoryEntry.Folder -> {
                            // A folder opens — unless the rename
                            // arm is latched (M6 step 43): then a
                            // tap renames instead of opening — the
                            // keyboard opens prefilled with the
                            // folder's name, or the refusal names
                            // why a protected folder or the root
                            // cannot be renamed — and the tap is
                            // consumed either way, so a rename
                            // attempt never opens the folder
                            // behind the wearer's back.
                            val (nextRename, folderTap) = inventoryRename.tapFolder(
                                entry.folder, entry.folder.id == inventory.rootId,
                            )
                            inventoryRename = nextRename
                            when (folderTap) {
                                is InventoryRenameTap.OpenKeyboard -> {
                                    renameDraft = entry.folder.name
                                    renameCursor = entry.folder.name.length
                                    this.keyboardField = LoginFormField.RENAME
                                    keyboard.reset()
                                    inventoryStatus = "TYPE THE NEW NAME"
                                    inventoryStatusError = false
                                }
                                is InventoryRenameTap.Refused -> {
                                    inventoryStatus = folderTap.reason
                                    inventoryStatusError = true
                                }
                                InventoryRenameTap.NotArmed -> {
                                    inventoryDelete = inventoryDelete.clearPending()
                                    inventoryMove = inventoryMove.clearPending()
                                    inventoryCopy = inventoryCopy.clearPending()
                                    inventoryGive = inventoryGive.clearPending()
                                    inventoryRename = inventoryRename.clearPending()
                                    renameDraft = ""
                                    renameCursor = 0
                                    newFolderDraft = ""
                                    newFolderCursor = 0
                                    openInventoryFolder(entry.folder.id)
                                }
                            }
                        }
                        is InventoryEntry.Item -> {
                            // A tap on an item row while NEW
                            // FOLDER is latched abandons the
                            // create: the arm drops and the draft
                            // clears, so a standing draft can
                            // never fire later by surprise — then
                            // the tap proceeds as a wear / delete
                            // / move tap.
                            if (inventoryFolderCreate.armed) {
                                inventoryFolderCreate = inventoryFolderCreate.disarm()
                                newFolderDraft = ""
                                newFolderCursor = 0
                            }
                            val (nextRename, renameTap) = inventoryRename.tap(entry.item.id)
                            inventoryRename = nextRename
                            if (renameTap is InventoryRenameTap.OpenKeyboard) {
                                // The keyboard opens on the RENAME
                                // field, prefilled with the item's
                                // current name — the draft replaces
                                // any standing one, so a re-target
                                // never renames the first item.
                                renameDraft = entry.item.name
                                renameCursor = entry.item.name.length
                                this.keyboardField = LoginFormField.RENAME
                                keyboard.reset()
                                inventoryStatus = "TYPE THE NEW NAME"
                                inventoryStatusError = false
                            } else {
                                val (nextGive, giveTap) = inventoryGive.tap(entry.item.id)
                                inventoryGive = nextGive
                                when (giveTap) {
                                    InventoryGiveTap.NotArmed -> {
                                        val (nextCopy, copyTap) = inventoryCopy.tap(entry.item.id)
                                        inventoryCopy = nextCopy
                                        when (copyTap) {
                                            InventoryCopyTap.NotArmed -> {
                                                val (nextMove, moveTap) = inventoryMove.tap(entry.item.id)
                                                inventoryMove = nextMove
                                                when (moveTap) {
                                                    InventoryMoveTap.NotArmed -> {
                                                        val (next, tap) = inventoryDelete.tap(entry.item.id)
                                                        inventoryDelete = next
                                                        when (tap) {
                                                            InventoryDeleteTap.NotArmed -> wearItem(entry.item)
                                                            is InventoryDeleteTap.FirstTap -> {
                                                                inventoryStatus =
                                                                    "TAP AGAIN TO DELETE ${wearDisplayName(entry.item)}"
                                                                inventoryStatusError = false
                                                            }
                                                            is InventoryDeleteTap.Confirm -> deleteInventoryItem(entry.item)
                                                        }
                                                    }
                                                    is InventoryMoveTap.Picked -> {
                                                        moveFolderOpen = true
                                                        moveFolderPage = 0
                                                        moveFolderStatus = "PICK THE DESTINATION FOLDER"
                                                        moveFolderStatusError = false
                                                    }
                                                }
                                            }
                                            is InventoryCopyTap.Picked -> {
                                                copyFolderOpen = true
                                                copyFolderPage = 0
                                                copyFolderStatus = "PICK THE DESTINATION FOLDER"
                                                copyFolderStatusError = false
                                            }
                                        }
                                    }
                                    is InventoryGiveTap.Picked -> {
                                        giveRecipientOpen = true
                                        giveRecipientPage = 0
                                        giveRecipientStatus = "PICK WHO GETS IT"
                                        giveRecipientStatusError = false
                                    }
                                }
                            }
                        }
                    }
                }
            }
            return
        }
        // The group view (M6 step 6): the session list, or one
        // session's log + composer — but only when the keyboard
        // is not up from it (the keyboard's keys are panel
        // clicks too, and they belong to the keyboard block
        // below, which types the draft).
        // The group-invite view (M6, step 51): the invite list,
        // or one invitation's ACCEPT / DECLINE — the click goes
        // to its hits instead, and never to the keyboard (the
        // invite view has no composer, so no keyboard ever opens
        // from it). A row opens that invitation; BACK returns to
        // the group view from the list or to the list from an
        // invitation; an answer tap sends the answer and marks
        // the entry only after the send succeeds, so a failed
        // send never reads as answered — and a tap on an
        // already-answered invitation sends nothing at all. An
        // offline invitation's answer rides the capability on the
        // region scope, so its buttons stay dimmed until the POST
        // lands and a second tap in that window sends nothing.
        if (groupInviteOpen && keyboardField == null) {
            val sessionId = groupInviteSessionId
            if (sessionId != null) {
                // One invitation: ACCEPT, DECLINE, BACK.
                when (GroupInviteDetailLayout.hitAt(click.u, click.v)) {
                    null -> return
                    GroupInviteDetailHit.Back -> {
                        // BACK to the invite list — the status
                        // clears with the view.
                        groupInviteSessionId = null
                        groupInviteStatus = ""
                    }
                    GroupInviteDetailHit.Accept -> answerGroupInvite(sessionId, true)
                    GroupInviteDetailHit.Decline -> answerGroupInvite(sessionId, false)
                }
                return
            }
            when (val hit = GroupInvitePanelLayout.hitAt(click.u, click.v)) {
                null -> return
                GroupInvitePanelHit.Back -> {
                    // BACK to the group view — the status clears
                    // with the view.
                    groupInviteOpen = false
                    groupInviteSessionId = null
                    groupInviteStatus = ""
                }
                is GroupInvitePanelHit.InviteRow -> {
                    val invites = groupInviteLog.listedInvites().take(GROUP_INVITE_PANEL_VISIBLE_INVITES)
                    val invite = invites.getOrNull(hit.index) ?: return
                    // Opening an invitation marks nothing — only
                    // an answer clears the unanswered count,
                    // invitation by invitation — but it asks for
                    // the group's name when the lookup has not
                    // answered yet (step 52): the arrival-time
                    // request may have had nowhere to go, and
                    // the detail reads "GROUP: ..." until the
                    // name lands.
                    requestGroupProfileFor(invite.groupId)
                    groupInviteSessionId = invite.sessionId
                    groupInviteStatus = ""
                }
            }
            return
        }
        // The notices view (M6, step 57): the notice list for
        // one group, or one notice — the click goes to its
        // hits instead, and never to the keyboard (the notices
        // view has no composer, so no keyboard ever opens from
        // it). A row opens that notice (asking for its body
        // when it has none); PREV / NEXT walk the pages (a
        // no-op past either end); BACK returns to the
        // membership detail from the list or to the list from
        // a notice.
        if (groupNoticesOpen && keyboardField == null) {
            val groupId = noticesGroupId
            val entry = groupId?.let { groupMembership.member(it) }
            if (groupId == null || entry == null) {
                // The group left the membership under the view
                // — fall back to the membership detail, never a
                // dead view. The click is spent: the wearer taps
                // again on the detail.
                groupNoticesOpen = false
                noticesGroupId = null
                noticesNoticeId = null
                noticesStatus = ""
                // The composer goes with the view, and its
                // drafts with it (M6, step 61): the draft was
                // for this group, and the group is gone.
                noticeComposeOpen = false
                noticeSubjectDraft = ""
                noticeSubjectCursor = 0
                noticeBodyDraft = ""
                noticeBodyCursor = 0
                noticeComposeStatus = ""
                noticeComposeStatusError = false
                // The picked attachment goes with it too (M6,
                // step 62): it was for this group's notice,
                // and the picker with it.
                noticeAttachment = null
                noticeAttachOpen = false
                noticeAttachFolderId = null
                noticeAttachPage = 0
                noticeAttachStatus = ""
                noticeAttachStatusError = false
                noticeAttachLoadingFolder = null
            } else if (noticeComposeOpen) {
                if (noticeAttachOpen) {
                    // The attachment picker (M6, step 62): a
                    // folder row opens that folder (fetching
                    // on demand, the inventory view's rule);
                    // an item row attaches that item and closes
                    // the picker back to the composer; PREV /
                    // NEXT walk the pages; BACK closes it with
                    // the attachment standing.
                    when (val hit = MoveFolderPanelLayout.hitAt(click.u, click.v)) {
                        null -> return
                        MoveFolderHit.Back -> {
                            noticeAttachOpen = false
                            noticeAttachStatus = ""
                            noticeAttachStatusError = false
                        }
                        MoveFolderHit.Prev -> {
                            noticeAttachPage = (noticeAttachPage - 1).coerceAtLeast(0)
                        }
                        MoveFolderHit.Next -> {
                            val folderId = noticeAttachFolderId ?: inventory.rootId
                            val rows = if (folderId != null) {
                                noticeAttachmentRows(inventory, folderId)
                            } else {
                                emptyList()
                            }
                            noticeAttachPage = (noticeAttachPage + 1)
                                .coerceAtMost(moveFolderPageCount(rows) - 1)
                        }
                        is MoveFolderHit.FolderRow -> {
                            val folderId = noticeAttachFolderId ?: inventory.rootId ?: return
                            val rows = noticeAttachmentRows(inventory, folderId)
                            val page = noticeAttachPage.coerceIn(
                                0, moveFolderPageCount(rows) - 1,
                            )
                            val row = moveFolderPageRows(rows, page)
                                .getOrNull(hit.index) ?: return
                            when (val tap = attachmentTap(inventory, folderId, row.folderId)) {
                                is AttachmentTap.Folder -> openNoticeAttachFolder(tap.folderId)
                                is AttachmentTap.Item -> {
                                    noticeAttachment = NoticeAttachment(tap.itemId, tap.itemName)
                                    noticeAttachOpen = false
                                    noticeAttachStatus = ""
                                    noticeAttachStatusError = false
                                    noticeComposeStatus = ""
                                    noticeComposeStatusError = false
                                }
                                AttachmentTap.Unknown -> return
                            }
                        }
                    }
                } else {
                    // The notice composer (M6, step 61): SUBJECT /
                    // MESSAGE open the VR keyboard on their fields
                    // (DONE returns here, the draft standing);
                    // SEND posts the notice; BACK returns to the
                    // notice list with the draft standing. ATTACH
                    // (M6, step 62) opens the item picker; CLEAR
                    // drops the picked attachment, the draft
                    // standing.
                    when (GroupNoticeSendLayout.hitAt(click.u, click.v, noticeAttachment != null)) {
                        null -> return
                        GroupNoticeSendHit.Subject -> {
                            this.keyboardField = LoginFormField.NOTICE_SUBJECT
                            keyboard.reset()
                        }
                        GroupNoticeSendHit.Message -> {
                            this.keyboardField = LoginFormField.NOTICE_BODY
                            keyboard.reset()
                        }
                        GroupNoticeSendHit.Send -> {
                            sendGroupNoticeFromComposer()
                        }
                        GroupNoticeSendHit.Back -> {
                            // BACK to the notice list — the draft
                            // stands (the chat draft's rule), and
                            // the composer's status clears with the
                            // view.
                            noticeComposeOpen = false
                            noticeComposeStatus = ""
                            noticeComposeStatusError = false
                        }
                        GroupNoticeSendHit.Attach -> {
                            // ATTACH (M6, step 62): the picker
                            // opens over the composer at the root
                            // folder — with no inventory, or no
                            // root to open, the composer says so
                            // instead of opening an empty picker.
                            val rootId = inventory.rootId
                            if (rootId == null) {
                                noticeComposeStatus = "NO INVENTORY"
                                noticeComposeStatusError = true
                            } else {
                                noticeAttachOpen = true
                                noticeAttachStatus = ""
                                noticeAttachStatusError = false
                                openNoticeAttachFolder(rootId)
                            }
                        }
                        GroupNoticeSendHit.ClearAttachment -> {
                            noticeAttachment = null
                            noticeComposeStatus = "ATTACHMENT REMOVED"
                            noticeComposeStatusError = false
                        }
                    }
                }
            } else if (noticesNoticeId != null) {
                // One notice: BACK, ACCEPT, DECLINE.
                val openNotice = noticesNoticeId?.let { id ->
                    groupNotices.listedNotices(groupId).firstOrNull { it.noticeId == id }
                }
                when (GroupNoticesDetailLayout.hitAt(click.u, click.v)) {
                    null -> return
                    GroupNoticesDetailHit.Back -> {
                        // BACK to the notice list — the status
                        // clears with the view.
                        noticesNoticeId = null
                        noticesStatus = ""
                    }
                    GroupNoticesDetailHit.Accept -> {
                        // ACCEPT (M6, step 58): takes the
                        // attachment into inventory — a tap
                        // on a notice with none, or one
                        // already answered, sends nothing.
                        if (openNotice != null) answerNoticeAttachment(openNotice, true)
                    }
                    GroupNoticesDetailHit.Decline -> {
                        // DECLINE (M6, step 58): the same
                        // guard — no attachment or already
                        // answered sends nothing.
                        if (openNotice != null) answerNoticeAttachment(openNotice, false)
                    }
                }
            } else {
                when (val hit = GroupNoticesPanelLayout.hitAt(click.u, click.v)) {
                    null -> return
                    GroupNoticesPanelHit.Back -> {
                        // BACK to the membership detail — the
                        // status clears with the view.
                        groupNoticesOpen = false
                        noticesGroupId = null
                        noticesStatus = ""
                    }
                    GroupNoticesPanelHit.Prev -> {
                        if (noticesPage > 0) noticesPage--
                    }
                    GroupNoticesPanelHit.Next -> {
                        val count = noticesPageCount(groupNotices.listedNotices(groupId))
                        if (noticesPage < count - 1) noticesPage++
                    }
                    GroupNoticesPanelHit.Compose -> {
                        // COMPOSE (M6, step 61): the composer
                        // opens over the list — the drafts stand
                        // from before, and the composer's status
                        // starts empty.
                        noticeComposeOpen = true
                        noticeComposeStatus = ""
                        noticeComposeStatusError = false
                    }
                    is GroupNoticesPanelHit.Row -> {
                        val listed = groupNotices.listedNotices(groupId)
                        val rows = noticesPageRows(listed, noticesPage)
                        val row = rows.getOrNull(hit.index) ?: return
                        // Opening a notice marks nothing — but it
                        // asks for the body when the notice has
                        // none yet: the list carries summaries
                        // only, and the detail reads "LOADING..."
                        // until the answer lands.
                        noticesNoticeId = row.noticeId
                        noticesStatus = ""
                        requestGroupNoticeBody(row)
                    }
                }
            }
            return
        }
        // The members view (M6, step 66): the member list, or
        // one member when one is open — the click goes to its
        // hits instead. A row opens that member's detail; PREV
        // / NEXT walk the pages (a no-op past either end); BACK
        // returns to the membership detail from the list or to
        // the list from a detail. PROFILE on the detail (M6,
        // step 67) opens the member's profile over the view.
        // A detail whose member left the store under it falls
        // back to the list, never a dead view.
        // The profile picture picker (M6, step 101): a
        // folder row opens that folder (fetching on demand,
        // the inventory view's rule); a texture row pictures
        // that texture and closes the picker back to the
        // profile view; PREV / NEXT walk the pages; BACK
        // closes it with nothing picked. The branch runs
        // before the profile's — and before the first-life
        // picture picker's, though the two never stand
        // together: while a picker is up, no click reaches
        // the profile underneath it.
        if (profilePictureOpen && keyboardField == null) {
            when (val hit = MoveFolderPanelLayout.hitAt(click.u, click.v)) {
                null -> return
                MoveFolderHit.Back -> {
                    profilePictureOpen = false
                    profilePictureStatus = ""
                    profilePictureStatusError = false
                }
                MoveFolderHit.Prev -> {
                    profilePicturePage = (profilePicturePage - 1).coerceAtLeast(0)
                }
                MoveFolderHit.Next -> {
                    val folderId = profilePictureFolderId ?: inventory.rootId
                    val rows = if (folderId != null) {
                        profilePictureRows(inventory, folderId, profilePictureClearVisible())
                    } else {
                        emptyList()
                    }
                    profilePicturePage = (profilePicturePage + 1)
                        .coerceAtMost(moveFolderPageCount(rows) - 1)
                }
                is MoveFolderHit.FolderRow -> {
                    val folderId = profilePictureFolderId ?: inventory.rootId ?: return
                    val rows = profilePictureRows(inventory, folderId, profilePictureClearVisible())
                    val page = profilePicturePage.coerceIn(
                        0, moveFolderPageCount(rows) - 1,
                    )
                    val row = moveFolderPageRows(rows, page)
                        .getOrNull(hit.index) ?: return
                    when (val tap = profilePictureTap(inventory, folderId, row.folderId)) {
                        is ProfilePictureTap.Folder -> openProfilePictureFolder(tap.folderId)
                        is ProfilePictureTap.Picture -> setProfilePictureFromPicker(tap.pick)
                        ProfilePictureTap.Clear -> clearProfilePictureFromPicker()
                        ProfilePictureTap.Unknown -> return
                    }
                }
            }
            return
        }
        // The first-life picture picker (M6, step 100): a
        // folder row opens that folder (fetching on demand,
        // the inventory view's rule); a texture row pictures
        // that texture and closes the picker back to the
        // profile view; PREV / NEXT walk the pages; BACK
        // closes it with nothing picked. The branch runs
        // before the profile's: while the picker is up, no
        // click reaches the profile underneath it.
        if (firstLifePictureOpen && keyboardField == null) {
            when (val hit = MoveFolderPanelLayout.hitAt(click.u, click.v)) {
                null -> return
                MoveFolderHit.Back -> {
                    firstLifePictureOpen = false
                    firstLifePictureStatus = ""
                    firstLifePictureStatusError = false
                }
                MoveFolderHit.Prev -> {
                    firstLifePicturePage = (firstLifePicturePage - 1).coerceAtLeast(0)
                }
                MoveFolderHit.Next -> {
                    val folderId = firstLifePictureFolderId ?: inventory.rootId
                    val rows = if (folderId != null) {
                        firstLifePictureRows(inventory, folderId, firstLifePictureClearVisible())
                    } else {
                        emptyList()
                    }
                    firstLifePicturePage = (firstLifePicturePage + 1)
                        .coerceAtMost(moveFolderPageCount(rows) - 1)
                }
                is MoveFolderHit.FolderRow -> {
                    val folderId = firstLifePictureFolderId ?: inventory.rootId ?: return
                    val rows = firstLifePictureRows(inventory, folderId, firstLifePictureClearVisible())
                    val page = firstLifePicturePage.coerceIn(
                        0, moveFolderPageCount(rows) - 1,
                    )
                    val row = moveFolderPageRows(rows, page)
                        .getOrNull(hit.index) ?: return
                    when (val tap = firstLifePictureTap(inventory, folderId, row.folderId)) {
                        is FirstLifePictureTap.Folder -> openFirstLifePictureFolder(tap.folderId)
                        is FirstLifePictureTap.Picture -> setFirstLifePictureFromPicker(tap.pick)
                        FirstLifePictureTap.Clear -> clearFirstLifePictureFromPicker()
                        FirstLifePictureTap.Unknown -> return
                    }
                }
            }
            return
        }
        // The resident profile (M6 step 46): BACK returns to
        // the view that opened it — the IM thread, or the
        // member detail (M6, step 67) — the profile is a
        // sub-view of either, so the opener stands
        // underneath. The branch runs before the members
        // view's and the IM view's: while the profile is up,
        // no click reaches the view underneath it.
        if (profileOpen && keyboardField == null) {
            // M6 step 93 — RETRY shows exactly while the open
            // profile has no record and has failed, so the hit
            // test carries the same rule the renderer draws on.
            val retryPeer = profilePeer
            val retryVisible = retryPeer != null &&
                profileRetryVisible(profiles.entryFor(retryPeer), profiles.hasFailed(retryPeer))
            // M6 step 94 — REFRESH shows exactly while the
            // open profile has a record and is not our own, so
            // the hit test carries the same rule the renderer
            // draws on — the pixels provider's isOwn, read
            // live each frame from the agent id, so the two
            // can never disagree about whose profile is open.
            val refreshVisible = retryPeer != null &&
                profileRefreshVisible(profiles.entryFor(retryPeer), retryPeer == viewerSession?.agentUuid)
            // M6 step 97 — 1ST LIFE shows exactly while the
            // open profile has a record, so the hit test
            // carries the same rule the renderer draws on.
            val firstLifeVisible = retryPeer != null &&
                profileFirstLifeVisible(profiles.entryFor(retryPeer))
            // M6 step 98 — EDIT 1ST LIFE shows exactly while
            // the open profile is our own AND the first-life
            // tab shows, so the hit test carries the same rule
            // the renderer draws on. This was missing until
            // step 99: the dispatch passed only the first
            // three flags, so the button drew but its tap
            // fell through to the halves — silent on the
            // first-life tab — and the first-life edit could
            // never fire from the live panel.
            val editFirstLifeVisible = retryPeer != null &&
                profileEditFirstLifeVisible(
                    profiles.entryFor(retryPeer),
                    retryPeer == viewerSession?.agentUuid,
                    profileShowFirstLife,
                )
            // M6 step 99 — PUBLISH / MATURE show exactly while
            // the open profile is our own with a record on
            // show, so the hit test carries the same rule the
            // renderer draws on.
            val publishTogglesVisible = retryPeer != null &&
                profilePublishTogglesVisible(
                    profiles.entryFor(retryPeer),
                    retryPeer == viewerSession?.agentUuid,
                )
            // M6 step 100 — the picture box opens the picker
            // exactly while the open profile is our own AND
            // the first-life tab shows, so the hit test
            // carries the same rule the renderer draws on.
            val editFirstLifePictureVisible = retryPeer != null &&
                profileEditFirstLifePictureVisible(
                    profiles.entryFor(retryPeer),
                    retryPeer == viewerSession?.agentUuid,
                    profileShowFirstLife,
                )
            // M6 step 101 — the same box opens the profile
            // picture picker exactly while the open profile
            // is our own AND the profile tab shows — the two
            // rules are disjoint by tab, so the hit test
            // carries both and the dispatch picks by tab.
            val editProfilePictureVisible = retryPeer != null &&
                profileEditProfilePictureVisible(
                    profiles.entryFor(retryPeer),
                    retryPeer == viewerSession?.agentUuid,
                    profileShowFirstLife,
                )
            when (val hit = ProfilePanelLayout.hitAt(click.u, click.v, retryVisible, refreshVisible, firstLifeVisible, editFirstLifeVisible, publishTogglesVisible, editFirstLifePictureVisible, editProfilePictureVisible)) {
                null -> return
                ProfilePanelHit.Back -> {
                    profileOpen = false
                    profilePeer = null
                    profileStatus = ""
                    // Step 91 — the timeout's clock goes with
                    // the view, so a closed view can never time
                    // out a request it no longer shows.
                    profileRequestedAtMs = 0
                    // M6 step 97 — the first-life tab goes with
                    // the view too, so a reopened profile always
                    // opens on the profile tab.
                    profileShowFirstLife = false
                    // The pay arm goes with the profile (M6
                    // step 49): a standing draft can never
                    // fire later by surprise — a payment in
                    // flight, already sent, is untouched (its
                    // confirmation still lands on the flat
                    // status line).
                    payArmed = false
                    payDraft = ""
                    payCursor = 0
                    payMemoDraft = ""
                    payMemoCursor = 0
                    // The lure arm goes with it too (M6 step
                    // 79): a standing message can never fire
                    // later by surprise either.
                    lureArmed = false
                    lureTarget = null
                    lureTargetName = ""
                    lureFromRadar = false
                    lureDraft = ""
                    lureCursor = 0
                    // The friend-request arm goes with it too
                    // (M6 step 80): a standing message can
                    // never fire later by surprise either.
                    friendRequestArmed = false
                    friendRequestDraft = ""
                    friendRequestCursor = 0
                    // The own-about arm goes with it too (M6
                    // step 86): a standing about can never
                    // fire later by surprise either.
                    ownAboutArmed = false
                    ownAboutDraft = ""
                    ownAboutCursor = 0
                    // The own-URL arm goes with it too (M6
                    // step 87): a standing URL can never
                    // fire later by surprise either.
                    ownUrlArmed = false
                    ownUrlDraft = ""
                    ownUrlCursor = 0
                    // The own first-life-about arm goes with
                    // it too (M6 step 98): a standing
                    // first-life text can never fire later by
                    // surprise either.
                    ownFirstLifeArmed = false
                    ownFirstLifeDraft = ""
                    ownFirstLifeCursor = 0
                    // The first-life picture picker goes with
                    // it too (M6 step 100): it opened over
                    // this profile, and the profile is gone.
                    firstLifePictureOpen = false
                    firstLifePictureFolderId = null
                    firstLifePicturePage = 0
                    firstLifePictureStatus = ""
                    firstLifePictureStatusError = false
                    firstLifePictureLoadingFolder = null
                    // The profile picture picker goes with it
                    // too (M6 step 101): it opened over this
                    // profile, and the profile is gone.
                    profilePictureOpen = false
                    profilePictureFolderId = null
                    profilePicturePage = 0
                    profilePictureStatus = ""
                    profilePictureStatusError = false
                    profilePictureLoadingFolder = null
                }
                ProfilePanelHit.OfferTeleport -> offerTeleportFromProfile()
                ProfilePanelHit.Mute -> muteResidentFromProfile()
                ProfilePanelHit.Pay -> payFromProfile()
                ProfilePanelHit.AddFriend -> offerFriendshipFromProfile()
                ProfilePanelHit.FirstLife -> {
                    // M6 step 97 — the first-life tab flips on
                    // the tap, back on the next one; the hit
                    // test already gated on a standing record,
                    // so the toggle never opens a tab with
                    // nothing to show.
                    profileShowFirstLife = !profileShowFirstLife
                }
                ProfilePanelHit.EditAbout -> {
                    // M6 step 97 — the edit halves hide while
                    // the first-life tab shows (they rewrite
                    // the profile about, never the first-life
                    // text), so a tap in the band then is
                    // silence, never an edit of the wrong text.
                    if (!profileShowFirstLife) editOwnAboutFromProfile()
                }
                ProfilePanelHit.EditUrl -> {
                    // M6 step 97 — the same guard as EDIT
                    // ABOUT: the URL half hides on the
                    // first-life tab too.
                    if (!profileShowFirstLife) editOwnUrlFromProfile()
                }
                ProfilePanelHit.EditFirstLifeAbout -> {
                    // M6 step 98 — the first-life edit lives
                    // on the first-life tab: the button draws
                    // only there, so a tap in the band on the
                    // profile tab is silence, never an edit
                    // of the wrong text — the mirror of the
                    // step-97 guards above it.
                    if (profileShowFirstLife) editOwnFirstLifeAboutFromProfile()
                }
                ProfilePanelHit.TogglePublish -> {
                    // M6 step 99 — one tap flips our own
                    // allow-publish flag and sends the update;
                    // the hit test already gated on our own
                    // profile with a record, so the toggle
                    // never flips a peer's flags.
                    toggleOwnProfilePublishFlag(mature = false)
                }
                ProfilePanelHit.ToggleMaturePublish -> {
                    // M6 step 99 — the allow toggle's mirror,
                    // on the mature-publish flag instead.
                    toggleOwnProfilePublishFlag(mature = true)
                }
                ProfilePanelHit.Picture -> {
                    // M6 steps 100 + 101 — the picture box
                    // opens the texture picker for the tab's
                    // picture: the first-life picture on the
                    // first-life tab, the profile picture on
                    // the profile tab; the hit test already
                    // gated on our own profile, so the tap
                    // never opens a picker on a peer.
                    if (profileShowFirstLife) openFirstLifePicturePicker()
                    else openProfilePicturePicker()
                }
                ProfilePanelHit.Retry -> {
                    // M6 step 93 — RETRY re-asks the grid for
                    // the open profile without closing the
                    // view. A tap while a request is already
                    // in flight is inert — the button is
                    // dimmed then, so the tap promises nothing
                    // (the inspector's REFRESH guard).
                    val id = profilePeer
                    if (id != null && !profiles.isLoading(id)) refreshProfile()
                }
                ProfilePanelHit.Refresh -> {
                    // M6 step 94 — REFRESH re-asks the grid for
                    // the open profile without closing the
                    // view. A tap while a request is already
                    // in flight is inert — the button is
                    // dimmed then, so the tap promises nothing
                    // (the inspector's REFRESH guard, the
                    // RETRY dispatch's shape — the same
                    // refreshProfile rides both buttons).
                    val id = profilePeer
                    if (id != null && !profiles.isLoading(id)) refreshProfile()
                }
            }
            return
        }
        if (groupMembersOpen && keyboardField == null) {
            val groupId = membersGroupId
            val entry = groupId?.let { groupMembership.member(it) }
            if (groupId == null || entry == null) {
                // The group left the membership under the view
                // — fall back to the membership list, never a
                // dead view.
                groupMembersOpen = false
                membersGroupId = null
                membersMemberId = null
                rolesAssignOpen = false
                rolesAssignPage = 0
                memberEject = MemberEject.EMPTY
                membersStatus = ""
            } else if (membersMemberId != null) {
                if (rolesAssignOpen) {
                    // The role picker (M6, step 72): rows
                    // toggle the member in or out of the role,
                    // PREV / NEXT page, BACK returns to the
                    // member detail. The member comes from the
                    // listed join, not the stored id alone, so
                    // a member who left the store under the
                    // view falls back to the list instead of
                    // assigning a stale id.
                    val names = regionConnect?.displayNames?.names ?: emptyMap()
                    val listed = groupMembers.listedMembers(groupId, names)
                    val openMember = listed.firstOrNull { it.id == membersMemberId }
                    if (openMember == null) {
                        membersMemberId = null
                        rolesAssignOpen = false
                        rolesAssignPage = 0
                        membersStatus = ""
                    } else {
                        when (val hit = GroupMembersPanelLayout.hitAt(click.u, click.v)) {
                            null -> return
                            GroupMembersPanelHit.Back -> {
                                // BACK to the member detail —
                                // the page goes with it, so
                                // reopening starts at the first
                                // page.
                                rolesAssignOpen = false
                                rolesAssignPage = 0
                                membersStatus = ""
                            }
                            GroupMembersPanelHit.Prev -> {
                                if (rolesAssignPage > 0) rolesAssignPage--
                            }
                            GroupMembersPanelHit.Next -> {
                                val rolesListed = groupRoles.listedRoles(groupId)
                                val count = rolesPageCount(rolesListed)
                                if (rolesAssignPage < count - 1) rolesAssignPage++
                            }
                            is GroupMembersPanelHit.Row -> {
                                val rolesListed = groupRoles.listedRoles(groupId)
                                val rows = rolesPageRows(rolesListed, rolesAssignPage)
                                val row = rows.getOrNull(hit.index) ?: return
                                toggleMemberRole(groupId, openMember, row)
                            }
                        }
                    }
                } else when (GroupMembersDetailLayout.hitAt(click.u, click.v)) {
                    null -> return
                    GroupMembersDetailHit.Back -> {
                        // BACK to the member list — the open
                        // member goes with it, and the eject
                        // arm's pending mark with it (M6 step
                        // 69): a standing confirm can never
                        // fire later by surprise.
                        membersMemberId = null
                        memberEject = memberEject.clearPending()
                        membersStatus = ""
                    }
                    GroupMembersDetailHit.Profile -> {
                        // PROFILE (M6 step 67): the open
                        // member's profile — the id comes from
                        // the listed join, not the stored id
                        // alone, so a member who left the store
                        // under the view falls back to the list
                        // instead of opening a stale profile.
                        // The profile opens over the members
                        // view (its branch sits above this one),
                        // and BACK on it returns to the member.
                        val names = regionConnect?.displayNames?.names ?: emptyMap()
                        val listed = groupMembers.listedMembers(groupId, names)
                        val openMember = listed.firstOrNull { it.id == membersMemberId }
                        if (openMember == null) {
                            membersMemberId = null
                            membersStatus = ""
                        } else {
                            openProfile(openMember.id)
                        }
                    }
                    GroupMembersDetailHit.Roles -> {
                        // ROLES (M6 step 72): the open member's
                        // role picker — the member comes from the
                        // listed join, not the stored id alone, so
                        // a member who left the store under the
                        // view falls back to the list instead of
                        // opening a picker for a stale id.
                        val names = regionConnect?.displayNames?.names ?: emptyMap()
                        val listed = groupMembers.listedMembers(groupId, names)
                        val openMember = listed.firstOrNull { it.id == membersMemberId }
                        if (openMember == null) {
                            membersMemberId = null
                            membersStatus = ""
                        } else {
                            openRoleAssign(groupId, openMember)
                        }
                    }
                    GroupMembersDetailHit.Eject -> {
                        // EJECT (M6 step 69): two taps to eject
                        // this member — the leave arm's shape
                        // per member. The member comes from the
                        // listed join, not the stored id alone,
                        // so a member who left the store under
                        // the view falls back to the list instead
                        // of ejecting a stale id. An eject in
                        // flight makes the tap inert, and a tap
                        // while the arm is live for another
                        // member re-targets to this one, never
                        // confirming the other.
                        val names = regionConnect?.displayNames?.names ?: emptyMap()
                        val listed = groupMembers.listedMembers(groupId, names)
                        val openMember = listed.firstOrNull { it.id == membersMemberId }
                        if (openMember == null) {
                            membersMemberId = null
                            membersStatus = ""
                        } else if (ejectingMember?.first == groupId && ejectingMember?.second == openMember.id) {
                            return
                        } else {
                            val (arm, tap) = memberEject.tap(groupId, openMember.id)
                            when (tap) {
                                MemberEjectTap.NotArmed -> {
                                    memberEject = MemberEject(armed = true, pendingGroupId = groupId, pendingMemberId = openMember.id)
                                    membersStatus = "TAP EJECT AGAIN TO EJECT ${openMember.displayName}"
                                    membersStatusError = false
                                }
                                is MemberEjectTap.FirstTap -> {
                                    memberEject = arm
                                    membersStatus = "TAP EJECT AGAIN TO EJECT ${openMember.displayName}"
                                    membersStatusError = false
                                }
                                is MemberEjectTap.Confirm -> ejectMember(groupId, openMember.id, openMember.displayName)
                            }
                        }
                    }
                }
            } else {
                when (val hit = GroupMembersPanelLayout.hitAt(click.u, click.v)) {
                    null -> return
                    GroupMembersPanelHit.Back -> {
                        // BACK to the membership detail — the
                        // page goes with it, so reopening starts
                        // at the first page, and the eject arm
                        // disarms with the view (M6 step 69): a
                        // standing confirm can never fire later
                        // by surprise.
                        groupMembersOpen = false
                        membersGroupId = null
                        memberEject = MemberEject.EMPTY
                        membersPage = 0
                        membersStatus = ""
                    }
                    GroupMembersPanelHit.Prev -> {
                        if (membersPage > 0) membersPage--
                    }
                    GroupMembersPanelHit.Next -> {
                        val names = regionConnect?.displayNames?.names ?: emptyMap()
                        val listed = groupMembers.listedMembers(groupId, names)
                        val count = membersPageCount(listed)
                        if (membersPage < count - 1) membersPage++
                    }
                    is GroupMembersPanelHit.Row -> {
                        val names = regionConnect?.displayNames?.names ?: emptyMap()
                        val listed = groupMembers.listedMembers(groupId, names)
                        val rows = membersPageRows(listed, membersPage)
                        val row = rows.getOrNull(hit.index) ?: return
                        // Opening a member marks nothing — the
                        // detail reads the row the list already
                        // holds, so no request goes out here.
                        membersMemberId = row.id
                        membersStatus = ""
                    }
                }
            }
            return
        }
        if (groupRolesOpen && keyboardField == null) {
            val groupId = rolesGroupId
            val entry = groupId?.let { groupMembership.member(it) }
            if (groupId == null || entry == null) {
                // The group left the membership under the view
                // — fall back to the membership list, never a
                // dead view.
                groupRolesOpen = false
                rolesGroupId = null
                rolesRoleId = null
                roleDelete = roleDelete.disarm()
                roleRenameDraft = ""
                roleRenameCursor = 0
                roleRenameRoleId = null
                roleDescriptionDraft = ""
                roleDescriptionCursor = 0
                roleDescriptionRoleId = null
                roleTitleDraft = ""
                roleTitleCursor = 0
                roleTitleRoleId = null
                roleCreateOpen = false
                roleCreatePickOpen = false
                roleCreateName = ""
                roleCreateCursor = 0
                roleCreatePowers = RoleCreatePowers.EMPTY
                roleCreatePage = 0
                rolesPowersOpen = false
                rolesPowersPage = 0
                rolesPowersEditOpen = false
                rolesPowersEditPage = 0
                rolePowersDraft = RolePowersDraft.EMPTY
                rolePowersDraftRoleId = null
                rolesStatus = ""
            } else if (roleCreatePickOpen) {
                // The powers picker (M6, step 74): PREV / NEXT
                // walk the pick lines, BACK returns to the
                // composer — a row tap toggles that power, a
                // section header tap toggles nothing, and a
                // tap on the list layout's CREATE rect (dead
                // space in the picker) is a no-op.
                when (val hit = GroupRolesPanelLayout.hitAt(click.u, click.v)) {
                    null -> return
                    GroupRolesPanelHit.Back -> {
                        // BACK to the composer — the page goes
                        // with it, so reopening starts at the
                        // first page; the picked mask stands.
                        roleCreatePickOpen = false
                        roleCreatePage = 0
                        rolesStatus = ""
                    }
                    GroupRolesPanelHit.Prev -> {
                        if (roleCreatePage > 0) roleCreatePage--
                    }
                    GroupRolesPanelHit.Next -> {
                        val lines = groupPowerPickLines()
                        val count = powerLinesPageCount(lines)
                        if (roleCreatePage < count - 1) roleCreatePage++
                    }
                    GroupRolesPanelHit.Create -> {
                        // Dead space in the picker — no button
                        // lives there.
                    }
                    is GroupRolesPanelHit.Row -> {
                        val lines = groupPowerPickLines()
                        val visible = powerLinesPageRows(lines, roleCreatePage)
                        val line = visible.getOrNull(hit.index) ?: return
                        if (line is GroupPowerLine.Power) {
                            roleCreatePowers = roleCreatePowers.toggle(line.power.bit)
                        }
                        // A section header is not a hit.
                    }
                }
            } else if (roleCreateOpen) {
                // The creation composer (M6, step 74): NAME
                // opens the keyboard, POWERS opens the picker,
                // CREATE sends, BACK returns to the list with
                // the draft standing (the chat draft's rule).
                when (GroupRolesCreateLayout.hitAt(click.u, click.v)) {
                    null -> return
                    GroupRolesCreateHit.Back -> {
                        roleCreateOpen = false
                        rolesStatus = ""
                    }
                    GroupRolesCreateHit.Name -> {
                        // NAME opens the VR keyboard on the new
                        // ROLE_CREATE_NAME field, prefilled with
                        // the draft standing.
                        this.keyboardField = LoginFormField.ROLE_CREATE_NAME
                        keyboard.reset()
                        rolesStatus = "TYPE THE ROLE NAME"
                        rolesStatusError = false
                    }
                    GroupRolesCreateHit.Powers -> {
                        // POWERS opens the picker at the first
                        // page — the picked mask stands.
                        roleCreatePickOpen = true
                        roleCreatePage = 0
                        rolesStatus = ""
                    }
                    GroupRolesCreateHit.Create -> {
                        createGroupRole(groupId)
                    }
                }
            } else if (rolesRoleId != null && rolesPowersEditOpen) {
                // The powers editor (M6, step 76): PREV / NEXT
                // walk the pick lines, BACK returns to the
                // powers view — a row tap toggles that power, a
                // section header tap toggles nothing, and a tap
                // on the list layout's CREATE rect is APPLY: the
                // draft goes out as a GroupRoleUpdate when it
                // differs from the role's mask, and says why
                // when it does not.
                when (val hit = GroupRolesPanelLayout.hitAt(click.u, click.v)) {
                    null -> return
                    GroupRolesPanelHit.Back -> {
                        // BACK to the powers view — the page and
                        // the draft go with it, so reopening
                        // starts at the first page on the role's
                        // current mask.
                        rolesPowersEditOpen = false
                        rolesPowersEditPage = 0
                        rolePowersDraft = RolePowersDraft.EMPTY
                        rolePowersDraftRoleId = null
                        rolesStatus = ""
                    }
                    GroupRolesPanelHit.Prev -> {
                        if (rolesPowersEditPage > 0) rolesPowersEditPage--
                    }
                    GroupRolesPanelHit.Next -> {
                        val lines = groupPowerPickLines()
                        val count = powerLinesPageCount(lines)
                        if (rolesPowersEditPage < count - 1) rolesPowersEditPage++
                    }
                    GroupRolesPanelHit.Create -> {
                        // APPLY — the draft goes out when it
                        // differs from the role's mask; the role
                        // comes from the listed join, so a role
                        // that left the store under its editor
                        // falls back to the list instead of
                        // editing a stale id.
                        val openRole = groupRoles.listedRoles(groupId).firstOrNull { it.id == rolesRoleId }
                        if (openRole == null) {
                            rolesRoleId = null
                            rolesPowersEditOpen = false
                            rolesPowersEditPage = 0
                            rolePowersDraft = RolePowersDraft.EMPTY
                            rolePowersDraftRoleId = null
                            rolesStatus = ""
                        } else {
                            val draftMask = if (rolePowersDraftRoleId == openRole.id) rolePowersDraft.mask else openRole.powers
                            editGroupRolePowers(groupId, openRole, draftMask)
                        }
                    }
                    is GroupRolesPanelHit.Row -> {
                        val openRole = groupRoles.listedRoles(groupId).firstOrNull { it.id == rolesRoleId }
                        if (openRole == null) {
                            rolesRoleId = null
                            rolesPowersEditOpen = false
                            rolesPowersEditPage = 0
                            rolePowersDraft = RolePowersDraft.EMPTY
                            rolePowersDraftRoleId = null
                            rolesStatus = ""
                            return
                        }
                        val lines = groupPowerPickLines()
                        val visible = powerLinesPageRows(lines, rolesPowersEditPage)
                        val line = visible.getOrNull(hit.index) ?: return
                        if (line is GroupPowerLine.Power) {
                            val base = if (rolePowersDraftRoleId == openRole.id) rolePowersDraft else RolePowersDraft(openRole.powers)
                            rolePowersDraft = base.toggle(line.power.bit)
                            rolePowersDraftRoleId = openRole.id
                        }
                        // A section header is not a hit.
                    }
                }
            } else if (rolesRoleId != null && rolesPowersOpen) {
                // The powers view (M6, step 71): PREV / NEXT
                // walk the lines, BACK returns to the role
                // detail — the rows are a read, so a row tap
                // is a no-op, never a dead hit.
                when (val hit = GroupRolesPanelLayout.hitAt(click.u, click.v)) {
                    null -> return
                    GroupRolesPanelHit.Back -> {
                        // BACK to the role detail — the page
                        // goes with it, so reopening starts at
                        // the first page.
                        rolesPowersOpen = false
                        rolesPowersPage = 0
                        rolesStatus = ""
                    }
                    GroupRolesPanelHit.Prev -> {
                        if (rolesPowersPage > 0) rolesPowersPage--
                    }
                    GroupRolesPanelHit.Next -> {
                        val openRole = groupRoles.listedRoles(groupId).firstOrNull { it.id == rolesRoleId }
                        val lines = openRole?.let { groupPowerLines(it.powers) } ?: emptyList()
                        val count = powerLinesPageCount(lines)
                        if (rolesPowersPage < count - 1) rolesPowersPage++
                    }
                    GroupRolesPanelHit.Create -> {
                        // EDIT POWERS (M6, step 76) — the band
                        // holds the editor's button now, not a
                        // CREATE ROLE button: it opens the editor
                        // on the role's current mask at the first
                        // page. The role comes from the listed
                        // join, so a role that left the store
                        // under its powers view never opens a
                        // stale editor — and the Everyone role
                        // opens it too: the stock viewer's
                        // role-properties panel leaves the
                        // abilities editable for Everyone.
                        val openRole = groupRoles.listedRoles(groupId).firstOrNull { it.id == rolesRoleId }
                        if (openRole == null) {
                            rolesRoleId = null
                            rolesPowersOpen = false
                            rolesPowersPage = 0
                            rolesStatus = ""
                        } else {
                            rolesPowersEditOpen = true
                            rolesPowersEditPage = 0
                            rolePowersDraft = RolePowersDraft(openRole.powers)
                            rolePowersDraftRoleId = openRole.id
                            rolesStatus = ""
                        }
                    }
                    is GroupRolesPanelHit.Row -> {
                        // A power opens nothing — the view is
                        // a read.
                    }
                }
            } else if (rolesRoleId != null) {
                when (GroupRolesDetailLayout.hitAt(click.u, click.v)) {
                    null -> return
                    GroupRolesDetailHit.Back -> {
                        // BACK to the role list — the open role
                        // goes with it, and the edit state goes
                        // too: a live delete confirm never
                        // carries into the list, and a rename,
                        // description, title or powers draft for
                        // a role nobody is looking at anymore
                        // never applies to another one.
                        rolesRoleId = null
                        roleDelete = roleDelete.disarm()
                        roleRenameDraft = ""
                        roleRenameCursor = 0
                        roleRenameRoleId = null
                        roleDescriptionDraft = ""
                        roleDescriptionCursor = 0
                        roleDescriptionRoleId = null
                        roleTitleDraft = ""
                        roleTitleCursor = 0
                        roleTitleRoleId = null
                        rolesPowersEditOpen = false
                        rolesPowersEditPage = 0
                        rolePowersDraft = RolePowersDraft.EMPTY
                        rolePowersDraftRoleId = null
                        rolesStatus = ""
                    }
                    GroupRolesDetailHit.Rename -> {
                        // RENAME (M6, step 73): with a sendable
                        // draft standing for this role, this tap
                        // is the confirm — the rename goes out.
                        // Without one it opens the VR keyboard
                        // prefilled with the role's name, so the
                        // wearer types the new name in place. The
                        // role comes from the listed join, so a
                        // role that left the store under its
                        // detail falls back to the list instead of
                        // renaming a stale id — and the Everyone
                        // role refuses before any keyboard opens.
                        val openRole = groupRoles.listedRoles(groupId).firstOrNull { it.id == rolesRoleId }
                        if (openRole == null) {
                            rolesRoleId = null
                            rolesStatus = ""
                        } else if (isEveryoneRole(openRole.id)) {
                            rolesStatus = "CANNOT RENAME EVERYONE"
                            rolesStatusError = true
                        } else if (roleRenameRoleId == openRole.id &&
                            validateRoleRename(openRole, roleRenameDraft) == null
                        ) {
                            renameGroupRole(groupId, openRole, roleRenameDraft)
                        } else {
                            roleRenameRoleId = openRole.id
                            roleRenameDraft = openRole.name
                            roleRenameCursor = openRole.name.length
                            this.keyboardField = LoginFormField.ROLE_NAME
                            keyboard.reset()
                            rolesStatus = "TYPE THE NEW NAME"
                            rolesStatusError = false
                        }
                    }
                    GroupRolesDetailHit.Description -> {
                        // DESCRIPTION (M6, step 75): with a
                        // sendable draft standing for this role,
                        // this tap is the confirm — the edit goes
                        // out. Without one it opens the VR
                        // keyboard prefilled with the role's
                        // description, so the wearer types the new
                        // text in place — a blank draft clears
                        // the description, which is a real edit.
                        // The role comes from the listed join, so
                        // a role that left the store under its
                        // detail falls back to the list instead of
                        // editing a stale id — and the Everyone
                        // role refuses before any keyboard opens.
                        val openRole = groupRoles.listedRoles(groupId).firstOrNull { it.id == rolesRoleId }
                        if (openRole == null) {
                            rolesRoleId = null
                            rolesStatus = ""
                        } else if (isEveryoneRole(openRole.id)) {
                            rolesStatus = "CANNOT EDIT EVERYONE"
                            rolesStatusError = true
                        } else if (roleDescriptionRoleId == openRole.id &&
                            validateRoleDescription(openRole, roleDescriptionDraft) == null
                        ) {
                            editGroupRoleDescription(groupId, openRole, roleDescriptionDraft)
                        } else {
                            roleDescriptionRoleId = openRole.id
                            roleDescriptionDraft = openRole.description
                            roleDescriptionCursor = openRole.description.length
                            this.keyboardField = LoginFormField.ROLE_DESCRIPTION
                            keyboard.reset()
                            rolesStatus = "TYPE THE NEW DESCRIPTION"
                            rolesStatusError = false
                        }
                    }
                    GroupRolesDetailHit.Title -> {
                        // TITLE (M6, step 75): the description's
                        // twin — a sendable draft confirms, else
                        // the keyboard opens prefilled with the
                        // role's title, and a blank draft clears
                        // it. The same listed-join and Everyone
                        // rules as DESCRIPTION.
                        val openRole = groupRoles.listedRoles(groupId).firstOrNull { it.id == rolesRoleId }
                        if (openRole == null) {
                            rolesRoleId = null
                            rolesStatus = ""
                        } else if (isEveryoneRole(openRole.id)) {
                            rolesStatus = "CANNOT EDIT EVERYONE"
                            rolesStatusError = true
                        } else if (roleTitleRoleId == openRole.id &&
                            validateRoleTitle(openRole, roleTitleDraft) == null
                        ) {
                            editGroupRoleTitle(groupId, openRole, roleTitleDraft)
                        } else {
                            roleTitleRoleId = openRole.id
                            roleTitleDraft = openRole.title
                            roleTitleCursor = openRole.title.length
                            this.keyboardField = LoginFormField.ROLE_TITLE
                            keyboard.reset()
                            rolesStatus = "TYPE THE NEW TITLE"
                            rolesStatusError = false
                        }
                    }
                    GroupRolesDetailHit.Delete -> {
                        // DELETE (M6, step 73): two taps to
                        // delete this role — the eject arm's
                        // shape per role. The role comes from the
                        // listed join, so a role that left the
                        // store under its detail falls back to the
                        // list instead of deleting a stale id —
                        // and the Everyone role refuses before
                        // the arm ever latches.
                        val openRole = groupRoles.listedRoles(groupId).firstOrNull { it.id == rolesRoleId }
                        if (openRole == null) {
                            rolesRoleId = null
                            rolesStatus = ""
                        } else if (isEveryoneRole(openRole.id)) {
                            rolesStatus = "CANNOT DELETE EVERYONE"
                            rolesStatusError = true
                        } else {
                            val (arm, tap) = roleDelete.tap(groupId, openRole.id)
                            when (tap) {
                                RoleDeleteTap.NotArmed -> {
                                    roleDelete = RoleDelete(armed = true, pendingGroupId = groupId, pendingRoleId = openRole.id)
                                    rolesStatus = "TAP DELETE AGAIN TO DELETE ${openRole.name}"
                                    rolesStatusError = false
                                }
                                is RoleDeleteTap.FirstTap -> {
                                    roleDelete = arm
                                    rolesStatus = "TAP DELETE AGAIN TO DELETE ${openRole.name}"
                                    rolesStatusError = false
                                }
                                is RoleDeleteTap.Confirm -> deleteGroupRole(groupId, openRole)
                            }
                        }
                    }
                    GroupRolesDetailHit.Powers -> {
                        // POWERS opens the role's powers list
                        // at the first page — the role is the
                        // listed join's, so a role that left
                        // the store under its detail never
                        // opens a stale powers list.
                        val openRole = groupRoles.listedRoles(groupId).firstOrNull { it.id == rolesRoleId }
                        if (openRole == null) {
                            rolesRoleId = null
                            rolesStatus = ""
                        } else {
                            rolesPowersOpen = true
                            rolesPowersPage = 0
                            rolesStatus = ""
                        }
                    }
                }
            } else {
                when (val hit = GroupRolesPanelLayout.hitAt(click.u, click.v)) {
                    null -> return
                    GroupRolesPanelHit.Back -> {
                        // BACK to the membership detail — the
                        // page goes with it, so reopening starts
                        // at the first page.
                        groupRolesOpen = false
                        rolesGroupId = null
                        rolesPage = 0
                        rolesStatus = ""
                    }
                    GroupRolesPanelHit.Prev -> {
                        if (rolesPage > 0) rolesPage--
                    }
                    GroupRolesPanelHit.Next -> {
                        val listed = groupRoles.listedRoles(groupId)
                        val count = rolesPageCount(listed)
                        if (rolesPage < count - 1) rolesPage++
                    }
                    is GroupRolesPanelHit.Row -> {
                        val listed = groupRoles.listedRoles(groupId)
                        val rows = rolesPageRows(listed, rolesPage)
                        val row = rows.getOrNull(hit.index) ?: return
                        // Opening a role marks nothing — the
                        // detail reads the row the list already
                        // holds, so no request goes out here.
                        rolesRoleId = row.id
                        rolesStatus = ""
                    }
                    GroupRolesPanelHit.Create -> {
                        // CREATE ROLE (M6, step 74): opens the
                        // composer when a role can be created —
                        // otherwise the refusal names the reason
                        // (no list yet, or ten roles already).
                        // The name is not checked here: a
                        // standing blank draft never bars the
                        // composer itself, only the CREATE tap.
                        val refusal = validateRoleCreateList(
                            groupRoles.hasList(groupId),
                            groupRoles.roleCount(groupId),
                        )
                        if (refusal != null) {
                            rolesStatus = refusal
                            rolesStatusError = true
                        } else {
                            roleCreateOpen = true
                            rolesStatus = "TYPE THE ROLE NAME"
                            rolesStatusError = false
                        }
                    }
                }
            }
            return
        }
        // The group-search view (M6, step 117): the grid's
        // answer to the group-directory search, over the
        // membership list — the click goes to its hits
        // instead, and never to the keyboard while the
        // keyboard is down (SEARCH opens the keyboard on
        // GROUP_SEARCH_NAME — while it is up the keyboard
        // block above owns the clicks). A row tap arms the
        // join for that group; a second tap on the same row
        // sends the JoinGroupRequest; a tap on another row
        // re-arms there; a tap on a group the wearer is
        // already in refuses "ALREADY A MEMBER" and arms
        // nothing; a join in flight makes the tap inert.
        // PREV / NEXT walk the pages (a no-op past either
        // end); BACK closes the search view back to the
        // membership list.
        if (groupSearchOpen && keyboardField == null) {
            val hit = GroupSearchPanelLayout.hitAt(click.u, click.v) ?: return
            when (hit) {
                is GroupSearchPanelHit.Row -> {
                    val rows = groupSearchPageRows(groupSearchResults, groupSearchPage)
                    val row = rows.getOrNull(hit.index) ?: return
                    if (joiningGroupId != null) return
                    if (groupMembership.member(row.groupId) != null) {
                        groupSearchStatus = "ALREADY A MEMBER"
                        groupSearchStatusError = true
                        groupSearchJoin = groupSearchJoin.clearPending()
                        return
                    }
                    val (arm, tap) = groupSearchJoin.tap(row.groupId)
                    groupSearchJoin = arm
                    when (tap) {
                        is GroupSearchJoinTap.FirstTap -> {
                            groupSearchStatus = ""
                            groupSearchStatusError = false
                        }
                        is GroupSearchJoinTap.Confirm -> {
                            groupSearchJoin = groupSearchJoin.clearPending()
                            joinGroup(row.groupId, row.groupName)
                        }
                    }
                }
                GroupSearchPanelHit.Prev -> {
                    groupSearchPage = (groupSearchPage - 1).coerceAtLeast(0)
                    groupSearchJoin = groupSearchJoin.clearPending()
                }
                GroupSearchPanelHit.Next -> {
                    groupSearchPage = (groupSearchPage + 1)
                        .coerceAtMost(groupSearchPageCount(groupSearchResults) - 1)
                    groupSearchJoin = groupSearchJoin.clearPending()
                }
                GroupSearchPanelHit.Back -> clearGroupSearch()
            }
            return
        }
        // The membership view (M6, step 55): the membership
        // list, or one group's detail — the click goes to its
        // hits instead, and never to the keyboard while the
        // keyboard is down (the detail's PAY opens the keyboard
        // on GROUP_PAY_AMOUNT, M6 step 59 — while it is up the
        // keyboard block above owns the clicks). A row opens
        // that group's detail; PREV / NEXT walk the pages (a
        // no-op past either end); BACK returns to the group
        // list from the list or to the list from a detail;
        // LEAVE arms the leave on the first tap and sends it
        // on the second, through the same GroupLeave arm the
        // session view uses — a leave in flight makes the tap
        // inert, and a tap while the arm is live for another
        // group re-targets to this one, never confirming the
        // other.
        if (groupMembershipOpen && keyboardField == null) {
            val openId = membershipGroupId
            if (openId != null) {
                // One group: LEAVE, BACK.
                val entry = groupMembership.member(openId)
                if (entry == null) {
                    // The group left the list under the view —
                    // fall back to the list, never a dead view.
                    membershipGroupId = null
                    membershipStatus = ""
                } else {
                    when (MembershipDetailLayout.hitAt(click.u, click.v)) {
                        null -> return
                        MembershipDetailHit.Back -> {
                            // BACK to the membership list — the
                            // leave arm's pending mark goes with
                            // it (M6 step 54): a live confirm
                            // never carries into another group.
                            // The group-pay arm goes with it too
                            // (M6 step 59): a standing draft can
                            // never fire later by surprise.
                            membershipGroupId = null
                            groupLeave = groupLeave.clearPending()
                            groupPayArmed = false
                            groupPayDraft = ""
                            groupPayCursor = 0
                            groupPayMemoDraft = ""
                            groupPayMemoCursor = 0
                            membershipStatus = ""
                        }
                        MembershipDetailHit.Activate -> {
                            // ACTIVATE (M6 step 56): the tag
                            // toggles — a tap on the active group
                            // clears it, a tap on any other group
                            // makes that one the tag. A tap while
                            // the leave arm is live for this group
                            // leaves the arm alone: the two
                            // buttons are independent.
                            activateGroupFromMembership(entry)
                        }
                        MembershipDetailHit.Notices -> {
                            // NOTICES (M6 step 57): the group's
                            // notices open — the membership view
                            // stays open underneath, and the list
                            // is asked for when the group has
                            // none. A tap while the leave arm is
                            // live for this group leaves the arm
                            // alone: the two buttons are
                            // independent.
                            openGroupNotices(entry)
                        }
                        MembershipDetailHit.Members -> {
                            // MEMBERS (M6 step 66): the group's
                            // member list opens — the membership
                            // view stays open underneath, and the
                            // list is asked for when the group has
                            // none. A tap while the leave arm is
                            // live for this group leaves the arm
                            // alone: the two buttons are
                            // independent.
                            openGroupMembers(entry)
                        }
                        MembershipDetailHit.Roles -> {
                            // ROLES (M6 step 70): the group's
                            // role list opens — the membership
                            // view stays open underneath, and the
                            // list is asked for when the group has
                            // none. A tap while the leave arm is
                            // live for this group leaves the arm
                            // alone: the two buttons are
                            // independent.
                            openGroupRoles(entry)
                        }
                        MembershipDetailHit.ToggleNotices -> {
                            // TOGGLE NOTICES (M6 step 64): one
                            // tap flips whether this group's
                            // notices reach us — the record
                            // following the send, like the tag.
                            // A tap while the leave arm is live
                            // for this group leaves the arm
                            // alone: the two buttons are
                            // independent.
                            toggleGroupNotices(entry)
                        }
                        MembershipDetailHit.Pay -> {
                            // PAY (M6 step 59): the group's gift
                            // — the first tap arms the pay and
                            // opens the keyboard, the second sends
                            // it. A tap while the leave arm is
                            // live for this group leaves the arm
                            // alone: the two buttons are
                            // independent.
                            payFromGroup()
                        }
                        MembershipDetailHit.Leave -> {
                            if (leavingGroupId == entry.id) return
                            val (arm, tap) = groupLeave.tap(entry.id)
                            when (tap) {
                                GroupLeaveTap.NotArmed -> {
                                    groupLeave = GroupLeave(armed = true, pendingId = entry.id)
                                    membershipStatus = "TAP LEAVE AGAIN TO LEAVE ${entry.displayName()}"
                                    membershipStatusError = false
                                }
                                is GroupLeaveTap.FirstTap -> {
                                    groupLeave = arm
                                    membershipStatus = "TAP LEAVE AGAIN TO LEAVE ${entry.displayName()}"
                                    membershipStatusError = false
                                }
                                is GroupLeaveTap.Confirm -> {
                                    leaveGroup(entry.id, entry.displayName())
                                    membershipStatus = groupStatus
                                    membershipStatusError = groupStatusError
                                }
                            }
                        }
                    }
                }
                return
            }
            when (val hit = MembershipPanelLayout.hitAt(click.u, click.v)) {
                null -> return
                MembershipPanelHit.Search -> {
                    // SEARCH (M6, step 117): opens the group
                    // search — the first tap latches the arm and
                    // opens the keyboard on GROUP_SEARCH_NAME for
                    // the name (the draft starts blank); DONE
                    // returns with the draft standing; the second
                    // tap sends the group-directory search. A
                    // search in flight makes the tap inert — the
                    // wearer waits for the grid, never queues a
                    // second search behind the first.
                    if (groupSearchSearch != null) return
                    if (!groupSearchArmed) {
                        groupSearchArmed = true
                        groupSearchDraft = ""
                        groupSearchCursor = 0
                        this.keyboardField = LoginFormField.GROUP_SEARCH_NAME
                        keyboard.reset()
                        membershipStatus = "TYPE A NAME"
                        membershipStatusError = false
                    } else {
                        searchGroupsByName()
                    }
                }
                MembershipPanelHit.Back -> {
                    // BACK to the group list — the leave arm's
                    // pending mark goes with the view, and the
                    // group-pay arm with it (M6 step 59): a
                    // standing draft can never fire later by
                    // surprise.
                    groupMembershipOpen = false
                    membershipGroupId = null
                    groupLeave = groupLeave.clearPending()
                    groupPayArmed = false
                    groupPayDraft = ""
                    groupPayCursor = 0
                    groupPayMemoDraft = ""
                    groupPayMemoCursor = 0
                    membershipStatus = ""
                    // The search flow goes with the view (M6 step
                    // 117) — a standing name or a standing arm
                    // can never fire later by surprise.
                    clearGroupSearch()
                }
                MembershipPanelHit.Prev -> {
                    if (membershipPage > 0) membershipPage--
                }
                MembershipPanelHit.Next -> {
                    val count = membershipPageCount(groupMembership.listedMemberships())
                    if (membershipPage < count - 1) membershipPage++
                }
                is MembershipPanelHit.Row -> {
                    val listed = groupMembership.listedMemberships()
                    val rows = membershipPageRows(listed, membershipPage)
                    val row = rows.getOrNull(hit.index) ?: return
                    membershipGroupId = row.id
                    membershipStatus = ""
                }
            }
            return
        }
        if (groupOpen && keyboardField == null) {
            val sessionId = groupSessionId
            if (sessionId != null) {
                // One session: the chat view's shape — the log,
                // the composer, SEND, and BACK (its DONE slot).
                val item = ChatPanelLayout.itemAt(click.u, click.v) ?: return
                when (item) {
                    ChatPanelItem.LOG -> return // the log is read, not pressed
                    ChatPanelItem.COMPOSER -> {
                        // The composer opens the VR keyboard on
                        // the draft — DONE on the keyboard
                        // returns here. Opening it announces
                        // our typing to the session (M6 step 78).
                        this.keyboardField = LoginFormField.GROUP
                        keyboard.reset()
                        beginTyping()
                    }
                    ChatPanelItem.SEND -> sendGroupDraft()
                    ChatPanelItem.DONE -> {
                        // BACK to the session list — the draft
                        // stands, like the chat draft across
                        // close. The leave arm's pending mark
                        // goes with it (M6 step 54): a live
                        // confirm never carries into another
                        // session — the arm itself stays
                        // latched, so the wearer re-arms from
                        // the new session with one tap.
                        groupSessionId = null
                        groupLeave = groupLeave.clearPending()
                        groupStatus = ""
                    }
                    // LEAVE (M6 step 54) rides the IMS rect: the
                    // session view hides IMS, so the top-right
                    // button is LEAVE — first tap arms it for
                    // this session's group, second tap sends
                    // the leave. A leave in flight makes the
                    // tap inert — the grid's answer is
                    // outstanding. LEAVE is the arm and the tap
                    // in one control (unlike the friends list,
                    // where REMOVE arms and a row confirms), so
                    // an unarmed tap arms with this group
                    // pending instead of doing nothing.
                    ChatPanelItem.IMS -> {
                        val open = groupLog.session(sessionId) ?: return
                        if (leavingGroupId == open.groupId) return
                        val (arm, tap) = groupLeave.tap(open.groupId)
                        when (tap) {
                            GroupLeaveTap.NotArmed -> {
                                groupLeave = GroupLeave(armed = true, pendingId = open.groupId)
                                groupStatus = "TAP LEAVE AGAIN TO LEAVE ${open.displayName()}"
                                groupStatusError = false
                            }
                            is GroupLeaveTap.FirstTap -> {
                                groupLeave = arm
                                groupStatus = "TAP LEAVE AGAIN TO LEAVE ${open.displayName()}"
                                groupStatusError = false
                            }
                            is GroupLeaveTap.Confirm -> leaveGroup(open.groupId, open.displayName())
                        }
                    }
                    ChatPanelItem.GROUPS -> return
                    // The OFFERS button is the chat view's too —
                    // same discipline as IMS / GROUPS (M6 step 9).
                    ChatPanelItem.OFFERS -> return
                    // MUTE (M6 step 63) rides the FRIENDS rect:
                    // the session view hides FRIENDS, so the
                    // top-row button is MUTE — one tap mutes
                    // this session's group at once. A tap while
                    // the group is already muted answers
                    // "ALREADY MUTED" and sends nothing.
                    ChatPanelItem.FRIENDS -> muteGroupFromSession()
                    // The INVENTORY button is the chat view's too —
                    // same discipline as IMS / GROUPS / OFFERS / FRIENDS (M6 step 14).
                    ChatPanelItem.INVENTORY -> return
                    // The TELEPORT button is the chat view's too —
                    // same discipline as IMS / GROUPS / OFFERS / FRIENDS / INVENTORY (M6 step 19).
                    ChatPanelItem.TELEPORT -> return
                    // The BALANCE button is the chat view's too —
                    // same discipline as IMS / GROUPS / OFFERS / FRIENDS / INVENTORY / TELEPORT (M6 step 106).
                    ChatPanelItem.BALANCE -> return
                }
                return
            }
            // INVITES (M6 step 51): the invite list lives under
            // the rows, bottom-left of BACK — the group view is
            // the groups hub, and the chat view is full. The
            // rect is checked before hitAt (the shared layout
            // knows no INVITES hit) and only on the list: the
            // session view never draws it. Opening the list
            // answers nothing: only ACCEPT / DECLINE on an
            // invitation answers it.
            if (ImPanelLayout.invitesButton.contains(click.u, click.v)) {
                groupInviteOpen = true
                groupInviteSessionId = null
                groupInviteStatus = ""
                // Opening the list asks for the names it does not
                // have yet (step 52): an invitation that arrived
                // before this login's cache, or whose arrival-time
                // request had nowhere to go, gets its name here —
                // the lookup dedups, so a group already asked for
                // costs nothing.
                groupInviteLog.listedInvites()
                    .take(GROUP_INVITE_PANEL_VISIBLE_INVITES)
                    .forEach { requestGroupProfileFor(it.groupId) }
                return
            }
            // MEMBERSHIP (M6 step 55): the membership list lives
            // under the rows, bottom-right of BACK, mirroring
            // INVITES — the group view is the groups hub, and
            // the chat view is full. The rect is checked before
            // hitAt (the shared layout knows no MEMBERSHIP hit)
            // and only on the list: the session view never draws
            // it. Opening the list reads the live membership —
            // a leave landing while it is open drops its row
            // the same frame.
            if (MembershipPanelLayout.membershipButton.contains(click.u, click.v)) {
                groupMembershipOpen = true
                membershipGroupId = null
                membershipPage = 0
                membershipStatus = ""
                return
            }
            when (val hit = GroupPanelLayout.hitAt(click.u, click.v)) {
                null -> return
                GroupPanelHit.Back -> {
                    // BACK to the chat view — the draft stands.
                    // The leave arm goes with the view (M6 step
                    // 54): closing the view disarms outright,
                    // so a live confirm never fires later by
                    // surprise — a leave in flight, already
                    // sent, is untouched (its reply still lands
                    // on the flat status line).
                    groupOpen = false
                    groupSessionId = null
                    groupLeave = GroupLeave.EMPTY
                    groupStatus = ""
                }
                is GroupPanelHit.SessionRow -> {
                    val sessions = groupLog.listedSessions().take(GROUP_PANEL_VISIBLE_SESSIONS)
                    val session = sessions.getOrNull(hit.index) ?: return
                    // Opening a session marks it read — the
                    // wearer is looking at it.
                    groupSessionId = session.sessionId
                    groupLog = groupLog.markRead(session.sessionId)
                    groupStatus = ""
                }
            }
            return
        }
        // The friend-rights editor (M6 step 88): the toggle
        // rows, APPLY, and BACK — a sub-view of the friends
        // list, so the branch sits above the list's, and the
        // editor's clicks never reach the list while it is up.
        // The keyboard is never up from the editor (it has no
        // keyboard field), so the guard is only a guard.
        if (friendRightsDraft != null && keyboardField == null) {
            when (val hit = FriendRightsPanelLayout.hitAt(click.u, click.v)) {
                null -> return
                is FriendRightsPanelHit.Toggle -> {
                    val draft = friendRightsDraft ?: return
                    friendRightsDraft = draft.toggle(hit.bit)
                    friendRightsStatus = ""
                    friendRightsStatusError = false
                }
                FriendRightsPanelHit.Apply -> applyFriendRights()
                FriendRightsPanelHit.Back -> {
                    friendRightsDraft = null
                    friendRightsStatus = ""
                    friendRightsStatusError = false
                }
            }
            return
        }
        // The friends list (M6 step 39): a row opens that
        // friend's IM thread — created empty when they have
        // never messaged, so the composer works at once — and
        // closes the list with it; BACK returns to the IM
        // thread list. The rows are computed the pixels
        // provider's way, so the rows the hit-test reads are
        // the rows the panel drew. A tap on an empty row (past
        // the last friend on the page) does nothing — the row
        // index resolves against the visible entries, never
        // past them. REMOVE (M6 step 50) latches the remove
        // arm instead: while it is latched a row tap arms or
        // confirms a removal, never a thread — a slip of the
        // hand can never remove the wrong friend. RIGHTS (M6
        // step 88) latches the rights arm instead: while it is
        // latched a row tap opens the rights editor for that
        // friend, never a thread — and the two arms are a
        // two-way radio, latching one disarms the other.
        if (friendsOpen && keyboardField == null) {
            when (val hit = FriendListPanelLayout.hitAt(click.u, click.v)) {
                null -> return
                FriendListPanelHit.Add -> {
                    // ADD (M6 step 104): the friend-add-by-name
                    // arm — the profile arm's shape, on a typed
                    // name. A search already in flight makes the
                    // tap inert (the button stays lit while it
                    // runs); otherwise the first tap latches the
                    // arm and opens the keyboard for the name, and
                    // the second tap — the draft standing after
                    // DONE — resolves it and offers.
                    if (friendAddSearch != null) return
                    if (!friendAddArmed) {
                        friendAddArmed = true
                        friendAddDraft = ""
                        friendAddCursor = 0
                        this.keyboardField = LoginFormField.FRIEND_ADD_NAME
                        keyboard.reset()
                        friendListStatus = "TYPE A NAME"
                        friendListStatusError = false
                        return
                    }
                    searchFriendByName()
                }
                FriendListPanelHit.Remove -> {
                    friendRemove = friendRemove.toggleArmed()
                    friendRightsArmed = false
                    friendListStatus = if (friendRemove.armed) "TAP A FRIEND TO REMOVE" else ""
                    friendListStatusError = false
                }
                FriendListPanelHit.Rights -> {
                    friendRightsArmed = !friendRightsArmed
                    friendRemove = FriendRemove.EMPTY
                    friendListStatus = if (friendRightsArmed) "TAP A FRIEND FOR RIGHTS" else ""
                    friendListStatusError = false
                }
                FriendListPanelHit.Back -> {
                    friendsOpen = false
                    friendRemove = friendRemove.clearPending()
                    friendRightsArmed = false
                    friendListStatus = ""
                    // The add arm goes with the view (M6 step
                    // 104) — a standing name can never fire later
                    // by surprise.
                    clearFriendAdd()
                }
                is FriendListPanelHit.Row -> {
                    val names = regionConnect?.displayNames?.names ?: emptyMap()
                    val rows = friends.listedFriends(names).take(FRIEND_LIST_PANEL_VISIBLE_ROWS)
                    val row = rows.getOrNull(hit.index) ?: return
                    if (friendRightsArmed) {
                        openFriendRights(row.id)
                        return
                    }
                    val (arm, tap) = friendRemove.tap(row.id)
                    friendRemove = arm
                    when (tap) {
                        FriendRemoveTap.NotArmed -> {
                            imLog = imLog.ensureThread(row.id, row.name)
                            imOpen = true
                            imPeer = row.id
                            imLog = imLog.markRead(row.id)
                            friendsOpen = false
                            friendRemove = FriendRemove.EMPTY
                            // The add flow closes with the list (M6
                            // step 104): a standing name can never
                            // fire later by surprise.
                            clearFriendAdd()
                            imStatus = ""
                        }
                        is FriendRemoveTap.FirstTap -> {
                            friendListStatus = "TAP AGAIN TO REMOVE ${row.name}"
                            friendListStatusError = false
                        }
                        is FriendRemoveTap.Confirm -> removeFriend(row.id, row.name)
                    }
                }
            }
            return
        }
        // The IM view (M6 step 4): the thread list, or one
        // thread's log + composer — but only when the keyboard
        // is not up from it (the keyboard's keys are panel
        // clicks too, and they belong to the keyboard block
        // below, which types the draft).
        if (imOpen && keyboardField == null) {
            val peer = imPeer
            if (peer != null) {
                // PROFILE (M6 step 46) — top-right, the chat
                // view's IMS rect: the thread view hides IMS,
                // so the rect is free. Checked before itemAt,
                // which would read the rect as IMS (ignored
                // below) — the profile opens instead.
                if (ChatPanelLayout.imButton.contains(click.u, click.v)) {
                    openProfile(peer)
                    return
                }
                // One thread: the chat view's shape — the log,
                // the composer, SEND, and BACK (its DONE slot).
                val item = ChatPanelLayout.itemAt(click.u, click.v) ?: return
                when (item) {
                    ChatPanelItem.LOG -> return // the log is read, not pressed
                    ChatPanelItem.COMPOSER -> {
                        // The composer opens the VR keyboard on
                        // the draft — DONE on the keyboard
                        // returns here. Opening it announces
                        // our typing to the peer (M6 step 78).
                        this.keyboardField = LoginFormField.IM
                        keyboard.reset()
                        beginTyping()
                    }
                    ChatPanelItem.SEND -> sendImDraft()
                    ChatPanelItem.DONE -> {
                        // BACK to the thread list — the draft
                        // stands, like the chat draft across
                        // close.
                        imPeer = null
                        imStatus = ""
                    }
                    // The IMS button is the chat view's, not the
                    // thread's — it does not draw here, so a hit
                    // on its rect is a tap on empty title row.
                    ChatPanelItem.IMS -> return
                    // The GROUPS button is the chat view's too —
                    // same discipline as IMS (M6 step 6).
                    ChatPanelItem.GROUPS -> return
                    // The OFFERS button is the chat view's too —
                    // same discipline as IMS / GROUPS (M6 step 9).
                    ChatPanelItem.OFFERS -> return
                    // The FRIENDS button is the chat view's too —
                    // same discipline as IMS / GROUPS / OFFERS (M6 step 11).
                    ChatPanelItem.FRIENDS -> return
                    // The INVENTORY button is the chat view's too —
                    // same discipline as IMS / GROUPS / OFFERS / FRIENDS (M6 step 14).
                    ChatPanelItem.INVENTORY -> return
                    // The TELEPORT button is the chat view's too —
                    // same discipline as IMS / GROUPS / OFFERS / FRIENDS / INVENTORY (M6 step 19).
                    ChatPanelItem.TELEPORT -> return
                    // The BALANCE button is the chat view's too —
                    // same discipline as IMS / GROUPS / OFFERS / FRIENDS / INVENTORY / TELEPORT (M6 step 106).
                    ChatPanelItem.BALANCE -> return
                }
                return
            }
            // The FRIENDS button (M6 step 39) — list-only: it
            // opens the friends list. The rect is checked
            // before hitAt, which the group, offer, friend,
            // inventory and mute-list panels share and must not
            // gain a new arm. Opening the list asks for the
            // friends' names now — the caps are landed by the
            // time the wearer is in-world, and the lookup
            // dedups, so opening the list twice costs one
            // request.
            if (ImPanelLayout.friendsButton.contains(click.u, click.v)) {
                friendsOpen = true
                friendListStatus = ""
                friendListStatusError = false
                val unresolved = friends.ids
                    .filter { regionConnect?.displayNames?.names?.get(it) == null }
                    .toSet()
                if (unresolved.isNotEmpty()) {
                    regionScope.launch { regionConnect?.resolveDisplayNames(unresolved) }
                }
                return
            }
            when (val hit = ImPanelLayout.hitAt(click.u, click.v)) {
                null -> return
                ImPanelHit.Back -> {
                    // BACK to the chat view — the draft stands.
                    imOpen = false
                    imPeer = null
                    imStatus = ""
                }
                is ImPanelHit.ThreadRow -> {
                    val threads = imLog.listedThreads().take(IM_PANEL_VISIBLE_THREADS)
                    val thread = threads.getOrNull(hit.index) ?: return
                    // Opening a thread marks it read — the
                    // wearer is looking at it.
                    imPeer = thread.peerId
                    imLog = imLog.markRead(thread.peerId)
                    imStatus = ""
                }
            }
            return
        }
        // The teleport view (M6 step 19): the four fields,
        // TELEPORT, HOME, BACK — but only when the keyboard is
        // not up from it (the keyboard's keys are panel clicks
        // too, and they belong to the keyboard block below,
        // which types the field). A field tap opens the VR
        // The landmark picker (M6 step 21): a row teleports
        // to that landmark; PREV / NEXT walk the pages; BACK
        // returns to the teleport view. A tap on an empty row
        // (past the last landmark on the page) does nothing —
        // the row index resolves against the visible entries,
        // never past them. NEW LANDMARK (M6 step 77) arms the
        // create and opens the VR keyboard for the name, or
        // applies the standing draft when the arm is latched
        // and the draft is valid.
        if (landmarkOpen && keyboardField == null) {
            val hit = LandmarkPanelLayout.hitAt(click.u, click.v) ?: return
            when (hit) {
                is LandmarkHit.LandmarkRow -> {
                    // A row tap while the create arm is latched
                    // abandons the create (M6 step 77): the arm
                    // drops and the draft clears, then the tap
                    // proceeds as a teleport — a standing draft
                    // can never fire later by surprise.
                    if (landmarkCreate.armed) {
                        landmarkCreate = landmarkCreate.disarm()
                        landmarkDraft = ""
                        landmarkCursor = 0
                    }
                    val entries = landmarkPageRows(
                        landmarks(inventory), landmarkPage,
                    )
                    entries.getOrNull(hit.index)?.let { sendTeleportLandmark(it) }
                }
                LandmarkHit.Prev -> {
                    if (landmarkPage > 0) landmarkPage--
                }
                LandmarkHit.Next -> {
                    val count = landmarkPageCount(landmarks(inventory))
                    if (landmarkPage < count - 1) landmarkPage++
                }
                LandmarkHit.NewLandmark -> {
                    // NEW LANDMARK: apply the standing draft — or
                    // open the keyboard for the name (M6 step 77).
                    // With the arm latched and a valid draft, this
                    // tap is the confirm: the landmark goes out,
                    // and the arm drops with it. With a blank draft
                    // it re-opens the keyboard, prefilled with the
                    // draft, so a blank name can be fixed in place
                    // instead of sending a packet the grid would
                    // reject. Without the arm it latches it — and
                    // opens the keyboard on the current region
                    // name, the stock viewer's own default for a
                    // new landmark, unless a draft already stands.
                    val refusal = validateLandmarkName(landmarkDraft)
                    if (landmarkCreate.armed && refusal == null) {
                        createLandmark(landmarkDraft)
                    } else {
                        if (!landmarkCreate.armed) {
                            landmarkCreate = landmarkCreate.toggleArmed()
                            if (landmarkDraft.isBlank()) {
                                landmarkDraft = regionConnect?.region?.name ?: ""
                                landmarkCursor = landmarkDraft.length
                            }
                        }
                        this.keyboardField = LoginFormField.LANDMARK
                        keyboard.reset()
                        landmarkStatus = "TYPE THE LANDMARK NAME"
                        landmarkStatusError = false
                    }
                }
                LandmarkHit.Back -> {
                    landmarkOpen = false
                    landmarkCreate = landmarkCreate.disarm()
                    landmarkDraft = ""
                    landmarkCursor = 0
                }
            }
            return
        }
        // The sit view (M6 step 31): the toggle sits or stands,
        // SIT ON OBJECT sits on the last grabbed object, BACK
        // returns to the teleport view. A tap sends first and
        // records the pose only after the send succeeds, so a
        // failed send never reads as sitting — and a tap on
        // SIT ON OBJECT with nothing touched says so instead
        // of sending. The sit view is a sub-view of the
        // teleport view, so its branch runs before the
        // teleport's: while it is up, no click reaches the form
        // underneath it.
        if (sitOpen && keyboardField == null) {
            when (val hit = SitPanelLayout.itemAt(click.u, click.v)) {
                null -> return
                SitPanelHit.Toggle -> toggleSit()
                SitPanelHit.SitObject -> sitOnTouchedObject()
                SitPanelHit.Back -> {
                    sitOpen = false
                    sitStatus = ""
                }
            }
            return
        }
        // The teleport-lure view (M6, step 47): the lure list,
        // or one lure's ACCEPT / DECLINE — the click goes to
        // its hits instead, and never to the keyboard (the lure
        // view has no composer, so no keyboard ever opens from
        // it). A row opens that lure; BACK returns to the
        // teleport view from the list or to the list from a
        // lure; an answer tap sends the answer and marks the
        // entry only after the send succeeds, so a failed send
        // never reads as answered — and a tap on an
        // already-answered lure sends nothing at all. A
        // decline sends no wire message (the flat viewer's
        // rule), so it marks at once.
        if (lureOpen && keyboardField == null) {
            val sessionId = lureSessionId
            if (sessionId != null) {
                // One lure: ACCEPT, DECLINE, BACK.
                when (LureDetailLayout.hitAt(click.u, click.v)) {
                    null -> return
                    LureDetailHit.Back -> {
                        // BACK to the lure list — the status
                        // clears with the view.
                        lureSessionId = null
                        lureStatus = ""
                    }
                    LureDetailHit.Accept -> answerLure(sessionId, true)
                    LureDetailHit.Decline -> answerLure(sessionId, false)
                }
                return
            }
            when (val hit = LurePanelLayout.hitAt(click.u, click.v)) {
                null -> return
                LurePanelHit.Back -> {
                    // BACK to the teleport view — the status
                    // clears with the view.
                    lureOpen = false
                    lureSessionId = null
                    lureStatus = ""
                }
                is LurePanelHit.LureRow -> {
                    val lures = lureLog.listedLures().take(LURE_PANEL_VISIBLE_LURES)
                    val lure = lures.getOrNull(hit.index) ?: return
                    // Opening a lure marks nothing — only an
                    // answer clears the unanswered count, lure
                    // by lure.
                    lureSessionId = lure.sessionId
                    lureStatus = ""
                }
            }
            return
        }
        // The teleport-history picker (M6 step 60): the
        // login's arrivals, newest first — a tap on a row
        // refills the teleport form with that destination
        // and returns to the form view, where TELEPORT sends
        // it again; the row never teleports by itself. A tap
        // on an empty row (past the last arrival on the page)
        // does nothing — the row index resolves against the
        // visible entries, never past them.
        if (historyOpen && keyboardField == null) {
            val hit = TeleportHistoryPanelLayout.hitAt(click.u, click.v) ?: return
            when (hit) {
                is TeleportHistoryHit.HistoryRow -> {
                    val entries = teleportHistoryPageRows(
                        teleportHistory.listedEntries(), historyPage,
                    )
                    entries.getOrNull(hit.index)?.let { entry ->
                        teleportForm = entry.form()
                        historyOpen = false
                        setTeleportStatus(
                            "FILLED IN ${entry.region.uppercase()}",
                            false,
                        )
                    }
                }
                TeleportHistoryHit.Prev -> {
                    if (historyPage > 0) historyPage--
                }
                TeleportHistoryHit.Next -> {
                    val count = teleportHistoryPageCount(teleportHistory.listedEntries())
                    if (historyPage < count - 1) historyPage++
                }
                TeleportHistoryHit.Back -> historyOpen = false
            }
            return
        }
        // keyboard on that field — DONE on the keyboard returns
        // here; TELEPORT sends the parsed form (the region
        // lookup, then the request); HOME sends the
        // teleport-home request with no form; LANDMARKS opens
        // the landmark picker (M6 step 21); SIT opens the sit
        // view (M6 step 31); LURES opens the lure view (M6,
        // step 47); HISTORY opens the history picker (M6, step
        // 60); BACK returns to
        // the chat view (the form + the status stand, so the
        // wearer can read the last result without retyping).
        // The event-search view (M6, step 118): a row opens
        // that event's detail (and asks for its host's name,
        // the display-name lookup the presence listener
        // rides — a zero owner id is never looked up, and
        // the detail reads "Resident" until the cache
        // answers); PREV / NEXT walk the pages (a no-op past
        // either end); BACK returns to the list from a detail,
        // or closes the search view back to the teleport view
        // from the list. While a detail is open only BACK is
        // a hit — the rows and the paging belong to the list.
        // The place-search view (M6, step 119): a row opens
        // that place's detail (no name lookup is owed — the
        // reply carries the place's own name, for sale /
        // auction and dwell); PREV / NEXT walk the pages (a
        // no-op past either end); BACK returns to the list
        // from a detail, or closes the search view back to
        // the teleport view from the list. While a detail is
        // open BACK and TELEPORT are the hits — the rows and
        // the paging belong to the list, and TELEPORT (M6,
        // step 120) asks the dataserver for the parcel's
        // position and teleports to it; BACK from the detail
        // clears a standing ask, so a teleport the wearer
        // backed away from can never fire later.
        if (placeSearchOpen && keyboardField == null) {
            val detailId = placeSearchDetailId
            val detailOpen = detailId != null &&
                placeSearchResults.any { it.parcelId == detailId }
            val hit = PlaceSearchPanelLayout.hitAt(click.u, click.v, detailOpen) ?: return
            when (hit) {
                is PlaceSearchPanelHit.Row -> {
                    val rows = placeSearchPageRows(placeSearchResults, placeSearchPage)
                    val row = rows.getOrNull(hit.index) ?: return
                    placeSearchDetailId = row.parcelId
                    placeSearchStatus = ""
                    placeSearchStatusError = false
                }
                PlaceSearchPanelHit.Prev -> {
                    placeSearchPage = (placeSearchPage - 1).coerceAtLeast(0)
                }
                PlaceSearchPanelHit.Next -> {
                    placeSearchPage = (placeSearchPage + 1)
                        .coerceAtMost(placeSearchPageCount(placeSearchResults) - 1)
                }
                PlaceSearchPanelHit.Back -> {
                    if (detailOpen) {
                        placeSearchDetailId = null
                        placeTeleportFetch = null
                        placeParcelInfoReply = null
                    } else {
                        clearPlaceSearch()
                    }
                }
                PlaceSearchPanelHit.Teleport -> teleportFromPlace()
            }
            return
        }
        if (eventSearchOpen && keyboardField == null) {
            val detailId = eventSearchDetailId
            val detailOpen = detailId != null &&
                eventSearchResults.any { it.eventId == detailId }
            val hit = EventSearchPanelLayout.hitAt(click.u, click.v, detailOpen) ?: return
            when (hit) {
                is EventSearchPanelHit.Row -> {
                    val rows = eventSearchPageRows(eventSearchResults, eventSearchPage)
                    val row = rows.getOrNull(hit.index) ?: return
                    eventSearchDetailId = row.eventId
                    if (row.ownerId != UUID(0, 0)) {
                        regionScope.launch { regionConnect?.resolveDisplayNames(setOf(row.ownerId)) }
                    }
                    eventSearchStatus = ""
                    eventSearchStatusError = false
                }
                EventSearchPanelHit.Prev -> {
                    eventSearchPage = (eventSearchPage - 1).coerceAtLeast(0)
                }
                EventSearchPanelHit.Next -> {
                    eventSearchPage = (eventSearchPage + 1)
                        .coerceAtMost(eventSearchPageCount(eventSearchResults) - 1)
                }
                EventSearchPanelHit.Back -> {
                    if (detailOpen) {
                        eventSearchDetailId = null
                    } else {
                        clearEventSearch()
                    }
                }
            }
            return
        }
        if (teleportOpen && keyboardField == null) {
            val item = TeleportPanelLayout.itemAt(click.u, click.v) ?: return
            when (item) {
                TeleportPanelItem.REGION -> {
                    this.keyboardField = LoginFormField.TELEPORT_REGION
                    keyboard.reset()
                }
                TeleportPanelItem.X -> {
                    this.keyboardField = LoginFormField.TELEPORT_X
                    keyboard.reset()
                }
                TeleportPanelItem.Y -> {
                    this.keyboardField = LoginFormField.TELEPORT_Y
                    keyboard.reset()
                }
                TeleportPanelItem.Z -> {
                    this.keyboardField = LoginFormField.TELEPORT_Z
                    keyboard.reset()
                }
                TeleportPanelItem.TELEPORT -> sendTeleport()
                TeleportPanelItem.HOME -> sendTeleportHome()
                TeleportPanelItem.LANDMARKS -> openLandmarkPicker()
                TeleportPanelItem.SIT -> {
                    // The sit view (M6 step 31) — the panel
                    // switches from the teleport view to the sit
                    // controls; BACK returns here. The status
                    // clears on open so a stale result never
                    // reads as this visit's.
                    sitOpen = true
                    sitStatus = ""
                    sitStatusError = false
                }
                TeleportPanelItem.LURES -> {
                    // The lure view (M6, step 47) — the panel
                    // switches from the teleport view to the
                    // lure list; BACK returns here. The status
                    // clears on open so a stale result never
                    // reads as this visit's.
                    lureOpen = true
                    lureSessionId = null
                    lureStatus = ""
                    lureStatusError = false
                }
                TeleportPanelItem.HISTORY -> {
                    // The history picker (M6, step 60) — the
                    // panel switches from the teleport view to
                    // the login's arrivals; BACK returns here.
                    // The page resets to the first, so a stale
                    // page never reads as this visit's.
                    historyOpen = true
                    historyPage = 0
                }
                TeleportPanelItem.PLACES -> {
                    // PLACES (M6, step 119): opens the places
                    // search — the first tap latches the arm and
                    // opens the keyboard on PLACE_SEARCH_NAME for
                    // the text (the draft starts blank); DONE
                    // returns with the draft standing; the second
                    // tap sends the places-directory search. A
                    // search in flight makes the tap inert — the
                    // wearer waits for the grid, never queues a
                    // second search behind the first.
                    if (placeSearchSearch != null) return
                    if (!placeSearchArmed) {
                        placeSearchArmed = true
                        placeSearchDraft = ""
                        placeSearchCursor = 0
                        this.keyboardField = LoginFormField.PLACE_SEARCH_NAME
                        keyboard.reset()
                        teleportStatus = "TYPE A NAME"
                        teleportStatusError = false
                    } else {
                        searchPlacesByName()
                    }
                }
                TeleportPanelItem.EVENTS -> {
                    // EVENTS (M6, step 118): opens the events
                    // search — the first tap latches the arm and
                    // opens the keyboard on EVENT_SEARCH_NAME for
                    // the text (the draft starts blank); DONE
                    // returns with the draft standing; the second
                    // tap sends the events-directory search. A
                    // search in flight makes the tap inert — the
                    // wearer waits for the grid, never queues a
                    // second search behind the first.
                    if (eventSearchSearch != null) return
                    if (!eventSearchArmed) {
                        eventSearchArmed = true
                        eventSearchDraft = ""
                        eventSearchCursor = 0
                        this.keyboardField = LoginFormField.EVENT_SEARCH_NAME
                        keyboard.reset()
                        teleportStatus = "TYPE A NAME"
                        teleportStatusError = false
                    } else {
                        searchEventsByName()
                    }
                }
                TeleportPanelItem.BACK -> {
                    // BACK to the chat view — the search flows
                    // go with the view (M6 steps 118/119): a
                    // standing text or a standing arm can never
                    // fire later by surprise.
                    clearEventSearch()
                    clearPlaceSearch()
                    teleportOpen = false
                }
            }
            return
        }
        // The radar view (M6 step 27, RANGE in step 28, the
        // row's OFFER button in step 112): BACK, RANGE, one
        // list row opening that resident's IM thread, or one
        // row's OFFER button offering them a teleport — but
        // only when the keyboard is not up from it (the
        // keyboard's keys are panel clicks too, and they
        // belong to the keyboard block below, which types the
        // draft). A row whose resident has never messaged
        // gains an empty thread first, so the composer works
        // at once; the plot itself is read, not pressed. The
        // plot is computed the pixels provider's way, so the
        // rows the hit-test reads are the rows the panel drew.
        if (radarOpen && keyboardField == null) {
            val head = currentRigPlacement()?.avatarPosition
            val presence = lastPresence
            val plot = when (radarRange) {
                RadarRangeMode.NEARBY -> if (head != null && presence != null) {
                    radarPlotFor(presence, head)
                } else {
                    RadarPlot.EMPTY
                }
                RadarRangeMode.REGION -> coarseRadarPlotFor(lastCoarseNearby) { id ->
                    regionConnect?.displayNames?.names?.get(id)
                }
            }
            val rows = radarRowsFor(plot)
            when (val hit = RadarPanelLayout.itemAt(click.u, click.v, rows.size)) {
                null -> return
                RadarPanelHit.Back -> closeRadarPanel()
                RadarPanelHit.Range -> {
                    radarRange = if (radarRange == RadarRangeMode.NEARBY) {
                        RadarRangeMode.REGION
                    } else {
                        RadarRangeMode.NEARBY
                    }
                    radarStatus = ""
                }
                is RadarPanelHit.Offer -> {
                    val row = rows.getOrNull(hit.index) ?: return
                    offerTeleportFromRadar(row)
                }
                is RadarPanelHit.Row -> {
                    val row = rows.getOrNull(hit.index) ?: return
                    // The radar closes for the thread — and
                    // the lure arm goes with it (M6 step
                    // 112): a standing message can never
                    // fire later by surprise, and the thread
                    // is a different conversation.
                    lureArmed = false
                    lureTarget = null
                    lureTargetName = ""
                    lureFromRadar = false
                    lureDraft = ""
                    lureCursor = 0
                    imLog = imLog.ensureThread(row.agentId, row.name)
                    imOpen = true
                    imPeer = row.agentId
                    imLog = imLog.markRead(row.agentId)
                    radarOpen = false
                    imStatus = ""
                }
            }
            return
        }
        // The chat view (M6 step 2): the log, the composer, SEND,
        // DONE — but only when the keyboard is not up from it (the
        // keyboard's keys are panel clicks too, and they belong to
        // the keyboard block below, which types the draft).
        if (chatOpen && keyboardField == null) {
            val item = ChatPanelLayout.itemAt(click.u, click.v) ?: return
            when (item) {
                ChatPanelItem.LOG -> return // the log is read, not pressed
                ChatPanelItem.COMPOSER -> {
                    // The composer opens the VR keyboard on the
                    // draft — DONE on the keyboard returns here.
                    this.keyboardField = LoginFormField.CHAT
                    keyboard.reset()
                }
                ChatPanelItem.SEND -> sendChatDraft()
                ChatPanelItem.DONE -> closeChatPanel()
                ChatPanelItem.IMS -> {
                    // The IM thread list (M6 step 4) — the panel
                    // switches from the chat view to the threads;
                    // BACK returns here. Opening the list marks
                    // nothing read: the wearer has not read any
                    // thread yet.
                    imOpen = true
                    imPeer = null
                    imStatus = ""
                }
                ChatPanelItem.GROUPS -> {
                    // The group session list (M6 step 6) — the
                    // panel switches from the chat view to the
                    // sessions; BACK returns here. Opening the
                    // list marks nothing read: the wearer has
                    // not read any session yet.
                    groupOpen = true
                    groupSessionId = null
                    groupStatus = ""
                }
                ChatPanelItem.OFFERS -> {
                    // The inventory-offer list (M6 step 9) — the
                    // panel switches from the chat view to the
                    // offers; BACK returns here. Opening the
                    // list answers nothing: only ACCEPT /
                    // DECLINE on an offer answers it.
                    offerOpen = true
                    offerSessionId = null
                    offerStatus = ""
                }
                ChatPanelItem.FRIENDS -> {
                    // The friend-request list (M6 step 11) — the
                    // panel switches from the chat view to the
                    // requests; BACK returns here. Opening the
                    // list answers nothing: only ACCEPT /
                    // DECLINE on a request answers it.
                    friendOpen = true
                    friendSessionId = null
                    friendStatus = ""
                }
                ChatPanelItem.INVENTORY -> {
                    // The inventory view (M6 step 14) — the panel
                    // switches from the chat view to the root
                    // folder; BACK returns here from the root, or
                    // to the parent folder from a subfolder.
                    // Opening it fetches the root's contents when
                    // they are not loaded yet — the same retry
                    // step 13 promised on open.
                    inventoryOpen = true
                    openInventoryFolder(inventory.rootId)
                }
                ChatPanelItem.TELEPORT -> {
                    // The teleport view (M6 step 19) — the panel
                    // switches from the chat view to the region +
                    // coordinates form; BACK returns here. The
                    // region is prefilled with the current
                    // region's name, so a same-region teleport
                    // needs no typing; the form + the status
                    // stand across close, and the status clears
                    // on open so a stale result never reads as
                    // this visit's.
                    teleportOpen = true
                    teleportForm = teleportForm.withRegion(
                        regionConnect?.region?.name ?: "",
                    )
                    teleportStatus = ""
                    teleportStatusError = false
                }
                ChatPanelItem.BALANCE -> refreshBalanceFromChat()
            }
            return
        }
        if (captureOpen) {
            val item = CaptureSettingsLayout.itemAt(click.u, click.v) ?: return
            if (item == CaptureSettingsItem.DONE) {
                captureOpen = false
                captureStatus = ""
                return
            }
            if (item == CaptureSettingsItem.CALIBRATE) {
                // The wearer faces their chosen forward and taps:
                // the live head yaw becomes grid-forward
                // (docs/M3-CALIBRATION.md). No solved frame yet
                // (VR not running) means no calibration — say so,
                // never invent a facing.
                val headYaw = frameLoop?.lastSolved?.pose?.joint(JointId.HEAD)
                    ?.let { yawOf(it.rotation) }
                if (headYaw == null) {
                    captureStatus = "NO HEAD TRACKING YET"
                    captureStatusError = true
                } else {
                    poseCalibration = PoseCalibration.calibrate(headYaw)
                    captureStatus = "CALIBRATED"
                    captureStatusError = false
                }
                return
            }
            val caps = session.captureCapabilities
            val before = captureToggles
            val after = when (item) {
                CaptureSettingsItem.EYE_BONES -> toggleEyeBones(before, caps.eyeTracking)
                CaptureSettingsItem.EYE_LOOK_AT -> toggleEyeLookAt(before, caps.eyeTracking)
                CaptureSettingsItem.FACE -> toggleFace(before, caps.faceTracking)
                CaptureSettingsItem.CALIBRATE -> before // unreachable — handled above
                CaptureSettingsItem.DONE -> before // unreachable — DONE returns above
            }
            if (after == before) {
                // Refused: the capability is not PRESENT — say why
                // on the view's status line, so the wearer is never
                // left wondering why the row did not move.
                val capability = when (item) {
                    CaptureSettingsItem.FACE -> caps.faceTracking
                    else -> caps.eyeTracking
                }
                captureStatus = when (capability) {
                    CapabilityState.ABSENT -> "NOT AVAILABLE ON THIS HEADSET"
                    CapabilityState.PERMISSION_DENIED -> "ENABLE IT IN HORIZON OS SETTINGS"
                    CapabilityState.PRESENT -> "NOT CHANGED"
                }
                captureStatusError = capability == CapabilityState.PERMISSION_DENIED
            } else {
                captureToggles = after
                saveCaptureToggles(after)
                val name = when (item) {
                    CaptureSettingsItem.EYE_BONES -> "EYE BONES"
                    CaptureSettingsItem.EYE_LOOK_AT -> "LOOKAT"
                    CaptureSettingsItem.FACE -> "FACE"
                    CaptureSettingsItem.CALIBRATE -> "" // unreachable — handled above
                    CaptureSettingsItem.DONE -> ""
                }
                val on = when (item) {
                    CaptureSettingsItem.EYE_BONES -> after.eyeBones
                    CaptureSettingsItem.EYE_LOOK_AT -> after.eyeLookAt
                    CaptureSettingsItem.FACE -> after.face
                    CaptureSettingsItem.CALIBRATE -> false // unreachable — handled above
                    CaptureSettingsItem.DONE -> false
                }
                captureStatus = "$name ${if (on) "ON" else "OFF"}"
                captureStatusError = false
            }
            return
        }
        val keyboardField = keyboardField
        if (keyboardField != null) {
            val key = VrKeyboardLayout.keyAt(click.u, click.v, keyboard.symbols) ?: return
            when (val edit = keyboard.press(key)) {
                null -> return
                VrKeyboardEdit.Done -> {
                    // DONE on a pay amount chains to the memo
                    // keyboard (M6 step 107 for the resident
                    // amount, step 108 for the group amount)
                    // instead of closing: a valid amount
                    // re-opens the keyboard on the arm's memo
                    // field, and DONE there closes it. Set only
                    // by the PAY_AMOUNT / GROUP_PAY_AMOUNT
                    // blocks, read only by the tail below —
                    // every other field closes the keyboard as
                    // before.
                    var chainTo: LoginFormField? = null
                    if (keyboardField == LoginFormField.RENAME) {
                        // DONE on the rename keyboard returns to
                        // the inventory view with the draft
                        // standing: the status names the rename
                        // to apply, so the wearer sees the new
                        // name before tapping RENAME — or the
                        // refusal, when the draft cannot be sent.
                        // A pending folder (M6 step 43) resolves
                        // and validates the same way, against its
                        // own refusal table.
                        if (inventoryRename.pendingKind == RenamePendingKind.FOLDER) {
                            val folder = inventoryRename.pendingId?.let { id ->
                                inventory.folders[id]
                            }
                            val refusal = folder?.let {
                                validateFolderRename(it, renameDraft, it.id == inventory.rootId)
                            }
                            inventoryStatus = when {
                                folder == null -> "FOLDER NO LONGER HERE"
                                refusal != null -> refusal
                                else -> "APPLY RENAME TO $renameDraft"
                            }
                            inventoryStatusError = folder == null || refusal != null
                        } else {
                            val item = inventoryRename.pendingId?.let { id ->
                                inventory.state.items.values.flatten().firstOrNull { it.id == id }
                            }
                            val refusal = item?.let { validateRename(it, renameDraft) }
                            inventoryStatus = when {
                                item == null -> "ITEM NO LONGER HERE"
                                refusal != null -> refusal
                                else -> "APPLY RENAME TO $renameDraft"
                            }
                            inventoryStatusError = item == null || refusal != null
                        }
                    }
                    if (keyboardField == LoginFormField.ROLE_NAME) {
                        // DONE on the role-rename keyboard returns
                        // to the role detail with the draft
                        // standing: the status names the rename to
                        // apply, so the wearer sees the new name
                        // before tapping RENAME — or the refusal,
                        // when the draft cannot be sent. The role
                        // comes from the listed join, so a role
                        // that left the store under the keyboard
                        // reads as gone, never as renamed.
                        val openRole = rolesGroupId?.let { gid ->
                            groupRoles.listedRoles(gid).firstOrNull { it.id == rolesRoleId }
                        }
                        val refusal = openRole?.let { validateRoleRename(it, roleRenameDraft) }
                        rolesStatus = when {
                            openRole == null -> "ROLE NO LONGER HERE"
                            refusal != null -> refusal
                            else -> "APPLY RENAME TO $roleRenameDraft"
                        }
                        rolesStatusError = openRole == null || refusal != null
                    }
                    if (keyboardField == LoginFormField.ROLE_DESCRIPTION) {
                        // DONE on the role-description keyboard
                        // returns to the role detail with the
                        // draft standing: the status names the
                        // description to apply — or "CLEAR
                        // DESCRIPTION" when the draft is blank,
                        // since a blank draft clears the field —
                        // or the refusal, when the draft cannot
                        // be sent. The role comes from the listed
                        // join, so a role that left the store
                        // under the keyboard reads as gone, never
                        // as edited.
                        val openRole = rolesGroupId?.let { gid ->
                            groupRoles.listedRoles(gid).firstOrNull { it.id == rolesRoleId }
                        }
                        val refusal = openRole?.let { validateRoleDescription(it, roleDescriptionDraft) }
                        rolesStatus = when {
                            openRole == null -> "ROLE NO LONGER HERE"
                            refusal != null -> refusal
                            roleDescriptionDraft.isBlank() -> "CLEAR DESCRIPTION"
                            else -> "APPLY DESCRIPTION TO $roleDescriptionDraft"
                        }
                        rolesStatusError = openRole == null || refusal != null
                    }
                    if (keyboardField == LoginFormField.ROLE_TITLE) {
                        // DONE on the role-title keyboard returns
                        // to the role detail with the draft
                        // standing: the status names the title to
                        // apply — or "CLEAR TITLE" when the draft
                        // is blank — or the refusal, when the
                        // draft cannot be sent. The same
                        // listed-join rule as DESCRIPTION.
                        val openRole = rolesGroupId?.let { gid ->
                            groupRoles.listedRoles(gid).firstOrNull { it.id == rolesRoleId }
                        }
                        val refusal = openRole?.let { validateRoleTitle(it, roleTitleDraft) }
                        rolesStatus = when {
                            openRole == null -> "ROLE NO LONGER HERE"
                            refusal != null -> refusal
                            roleTitleDraft.isBlank() -> "CLEAR TITLE"
                            else -> "APPLY TITLE TO $roleTitleDraft"
                        }
                        rolesStatusError = openRole == null || refusal != null
                    }
                    if (keyboardField == LoginFormField.ROLE_CREATE_NAME) {
                        // DONE on the role-create keyboard returns
                        // to the composer with the draft standing:
                        // the status names the role to create, so
                        // the wearer sees the name before tapping
                        // CREATE — or the refusal, when the draft
                        // cannot be sent. The validation reads the
                        // live store, so a reply landing under the
                        // keyboard can refuse a create the group
                        // no longer has room for.
                        val refusal = rolesGroupId?.let { gid ->
                            validateRoleCreate(
                                groupRoles.hasList(gid),
                                groupRoles.roleCount(gid),
                                roleCreateName,
                            )
                        }
                        rolesStatus = when {
                            rolesGroupId == null -> "ROLE NO LONGER HERE"
                            refusal != null -> refusal
                            else -> "CREATE ROLE $roleCreateName"
                        }
                        rolesStatusError = rolesGroupId == null || refusal != null
                    }
                    if (keyboardField == LoginFormField.NEW_FOLDER) {
                        // DONE on the new-folder keyboard returns
                        // to the inventory view with the draft
                        // standing: the status names the folder to
                        // create, so the wearer sees the name
                        // before tapping NEW FOLDER — or the
                        // refusal, when the draft cannot be sent.
                        val refusal = validateNewFolderName(newFolderDraft)
                        inventoryStatus = when {
                            refusal != null -> refusal
                            else -> "CREATE FOLDER $newFolderDraft"
                        }
                        inventoryStatusError = refusal != null
                    }
                    if (keyboardField == LoginFormField.LANDMARK) {
                        // DONE on the landmark keyboard returns
                        // to the picker with the draft standing:
                        // the status names the landmark to
                        // create, so the wearer sees the name
                        // before tapping NEW LANDMARK — or the
                        // refusal, when the draft cannot be sent.
                        val refusal = validateLandmarkName(landmarkDraft)
                        landmarkStatus = when {
                            refusal != null -> refusal
                            else -> "CREATE LANDMARK $landmarkDraft"
                        }
                        landmarkStatusError = refusal != null
                    }
                    if (keyboardField == LoginFormField.PAY_AMOUNT) {
                        // DONE on the pay keyboard chains to the
                        // memo keyboard when the amount is valid
                        // (M6 step 107): the keyboard re-opens on
                        // PAY_MEMO, so the wearer types the memo
                        // right after the amount — DONE on an
                        // empty memo sends none — and DONE there
                        // returns to the profile view with the
                        // payment to apply. A refused amount
                        // still returns at once, so the wearer
                        // corrects the amount instead of typing
                        // a memo for a payment that cannot go.
                        // The peer's name comes from the
                        // display-name cache ("Resident" while
                        // unresolved — the profile view's own
                        // discipline).
                        val peer = profilePeer
                        val result = if (peer == null) {
                            null
                        } else {
                            validatePayAmount(
                                payDraft, balance.balance, peer,
                                viewerSession?.agentUuid,
                            )
                        }
                        val refusal = result?.let { payRefusal(it) }
                        val name = peer?.let {
                            regionConnect?.displayNames?.names?.get(it)
                        } ?: "Resident"
                        if (result is PaymentValidationResult.Valid) {
                            chainTo = LoginFormField.PAY_MEMO
                            payMemoDraft = ""
                            payMemoCursor = 0
                            profileStatus = "ENTER MEMO"
                            profileStatusError = false
                        } else {
                            profileStatus = when {
                                peer == null -> "NO PROFILE OPEN"
                                refusal != null -> refusal
                                else -> "INVALID AMOUNT"
                            }
                            profileStatusError = peer == null || refusal != null
                        }
                    }
                    if (keyboardField == LoginFormField.PAY_MEMO) {
                        // DONE on the memo keyboard returns to
                        // the profile view with the drafts
                        // standing (M6 step 107): the status
                        // names the payment to apply — amount,
                        // peer, and the memo when one was typed
                        // — so the wearer sees the whole payment
                        // before tapping PAY a second time. The
                        // amount is re-validated here (the
                        // balance may have moved under the
                        // keyboard), so a payment that stopped
                        // being affordable reads as refused,
                        // never as sendable; the memo itself is
                        // never refused — any text up to the
                        // 254-char cap goes, and an empty memo
                        // sends none.
                        val peer = profilePeer
                        val result = if (peer == null) {
                            null
                        } else {
                            validatePayAmount(
                                payDraft, balance.balance, peer,
                                viewerSession?.agentUuid,
                            )
                        }
                        val refusal = result?.let { payRefusal(it) }
                        val name = peer?.let {
                            regionConnect?.displayNames?.names?.get(it)
                        } ?: "Resident"
                        profileStatus = when {
                            peer == null -> "NO PROFILE OPEN"
                            refusal != null -> refusal
                            result is PaymentValidationResult.Valid ->
                                payApplyLine(
                                    result.amount, name,
                                    payMemoToSend(payMemoDraft),
                                )
                            else -> "INVALID AMOUNT"
                        }
                        profileStatusError = peer == null || refusal != null
                    }
                    if (keyboardField == LoginFormField.LURE_MESSAGE) {
                        // DONE on the lure-message keyboard
                        // returns with the draft standing: the
                        // status names the message to send, so
                        // the wearer sees it before the second
                        // tap — a blank draft sends "Join me",
                        // the flat viewer's default, so the
                        // status names that. From the radar
                        // (M6 step 112) the status also names
                        // the resident, because the radar shows
                        // nine of them and the profile view
                        // already names its peer; from the
                        // profile the peer is on screen, so
                        // the message alone is the confirmation.
                        if (lureFromRadar) {
                            radarStatus = when {
                                lureTarget == null -> "NO RESIDENT"
                                else -> "OFFER ${lureTargetName.uppercase()}: ${lureMessageToSend(lureDraft)}"
                            }
                            radarStatusError = lureTarget == null
                        } else {
                            val peer = profilePeer
                            profileStatus = when {
                                peer == null -> "NO PROFILE OPEN"
                                else -> "OFFER: ${lureMessageToSend(lureDraft)}"
                            }
                            profileStatusError = peer == null
                        }
                    }
                    if (keyboardField == LoginFormField.FRIEND_MESSAGE) {
                        // DONE on the friend-message keyboard returns
                        // to the profile view with the draft
                        // standing: the status names the message to
                        // send and the right the offer carries, so
                        // the wearer sees both before tapping ADD
                        // FRIEND — a blank draft sends "Would you
                        // like to be my friend?", the flat viewer's
                        // default, so the status names that, and the
                        // right is SEE ONLINE on accept (step 105).
                        val peer = profilePeer
                        profileStatus = when {
                            peer == null -> "NO PROFILE OPEN"
                            else -> friendRequestArmedLine(friendRequestMessageToSend(friendRequestDraft))
                        }
                        profileStatusError = peer == null
                    }
                    if (keyboardField == LoginFormField.FRIEND_ADD_NAME) {
                        // DONE on the friend-add-name keyboard returns
                        // to the friends list with the draft
                        // standing: the status names the resident to
                        // search for, so the wearer sees the name
                        // before tapping ADD — or the refusal, when
                        // the draft cannot be searched.
                        friendListStatus = when {
                            !friendAddNameValid(friendAddDraft) -> "TYPE A NAME"
                            else -> "SEARCH ${friendAddDraft.trim()}"
                        }
                        friendListStatusError = !friendAddNameValid(friendAddDraft)
                    }
                    if (keyboardField == LoginFormField.GROUP_SEARCH_NAME) {
                        // DONE on the group-search-name keyboard returns
                        // to the membership list with the draft
                        // standing: the status names the group to
                        // search for, so the wearer sees the name
                        // before tapping SEARCH — or the refusal, when
                        // the draft cannot be searched.
                        membershipStatus = when {
                            !groupSearchNameValid(groupSearchDraft) -> "TYPE A NAME"
                            else -> "SEARCH ${groupSearchDraft.trim()}"
                        }
                        membershipStatusError = !groupSearchNameValid(groupSearchDraft)
                    }
                    if (keyboardField == LoginFormField.EVENT_SEARCH_NAME) {
                        // DONE on the event-search-name keyboard returns
                        // to the teleport view with the draft
                        // standing: the status names the text to
                        // search for, so the wearer sees the text
                        // before tapping EVENTS — or the refusal, when
                        // the draft cannot be searched.
                        teleportStatus = when {
                            !eventSearchTextValid(eventSearchDraft) -> "TYPE A NAME"
                            else -> "SEARCH ${eventSearchDraft.trim()}"
                        }
                        teleportStatusError = !eventSearchTextValid(eventSearchDraft)
                    }
                    if (keyboardField == LoginFormField.PLACE_SEARCH_NAME) {
                        // DONE on the place-search-name keyboard returns
                        // to the teleport view with the draft
                        // standing: the status names the text to
                        // search for, so the wearer sees the text
                        // before tapping PLACES — or the refusal, when
                        // the draft cannot be searched.
                        teleportStatus = when {
                            !placeSearchTextValid(placeSearchDraft) -> "TYPE A NAME"
                            else -> "SEARCH ${placeSearchDraft.trim()}"
                        }
                        teleportStatusError = !placeSearchTextValid(placeSearchDraft)
                    }
                    if (keyboardField == LoginFormField.PROFILE_ABOUT) {
                        // DONE on the own-about keyboard returns to
                        // the profile view with the draft standing
                        // (M6 step 86): the status names the about
                        // to apply, so the wearer sees the new text
                        // before tapping EDIT ABOUT — or the
                        // refusal, when the draft cannot be sent. A
                        // blank draft clears the about, so the
                        // status names that. The entry comes from
                        // the live cache, so a profile that left
                        // the cache under the keyboard reads as
                        // gone, never as edited.
                        val entry = profilePeer?.let { profiles.entryFor(it) }
                        val refusal = entry?.let { validateOwnAbout(it, ownAboutDraft) }
                        profileStatus = when {
                            entry == null -> "PROFILE NO LONGER HERE"
                            refusal != null -> refusal
                            ownAboutDraft.isBlank() -> "CLEAR ABOUT"
                            else -> "APPLY ABOUT TO $ownAboutDraft"
                        }
                        profileStatusError = entry == null || refusal != null
                    }
                    if (keyboardField == LoginFormField.PROFILE_URL) {
                        // DONE on the own-URL keyboard returns to
                        // the profile view with the draft standing
                        // (M6 step 87): the status names the URL
                        // to apply, so the wearer sees the new
                        // link before tapping EDIT URL — or the
                        // refusal, when the draft cannot be sent. A
                        // blank draft clears the URL, so the
                        // status names that. The entry comes from
                        // the live cache, so a profile that left
                        // the cache under the keyboard reads as
                        // gone, never as edited.
                        val entry = profilePeer?.let { profiles.entryFor(it) }
                        val refusal = entry?.let { validateOwnUrl(it, ownUrlDraft) }
                        profileStatus = when {
                            entry == null -> "PROFILE NO LONGER HERE"
                            refusal != null -> refusal
                            ownUrlDraft.isBlank() -> "CLEAR URL"
                            else -> "APPLY URL TO $ownUrlDraft"
                        }
                        profileStatusError = entry == null || refusal != null
                    }
                    if (keyboardField == LoginFormField.FIRST_LIFE_ABOUT) {
                        // DONE on the own first-life-about
                        // keyboard returns to the profile view
                        // with the draft standing (M6 step 98):
                        // the status names the first-life text
                        // to apply, so the wearer sees the new
                        // text before tapping EDIT 1ST LIFE — or
                        // the refusal, when the draft cannot be
                        // sent. A blank draft clears the
                        // first-life about, so the status names
                        // that. The entry comes from the live
                        // cache, so a profile that left the
                        // cache under the keyboard reads as gone,
                        // never as edited.
                        val entry = profilePeer?.let { profiles.entryFor(it) }
                        val refusal = entry?.let { validateOwnFirstLifeAbout(it, ownFirstLifeDraft) }
                        profileStatus = when {
                            entry == null -> "PROFILE NO LONGER HERE"
                            refusal != null -> refusal
                            ownFirstLifeDraft.isBlank() -> "CLEAR 1ST LIFE"
                            else -> "APPLY 1ST LIFE TO $ownFirstLifeDraft"
                        }
                        profileStatusError = entry == null || refusal != null
                    }
                    if (keyboardField == LoginFormField.GROUP_PAY_AMOUNT) {
                        // DONE on the group-pay keyboard chains
                        // to the memo keyboard when the amount is
                        // valid (M6 step 108 — the resident
                        // amount's step-107 chain, on the group
                        // arm): the keyboard re-opens on
                        // GROUP_PAY_MEMO, so the wearer types the
                        // memo right after the amount — DONE on
                        // an empty memo sends none — and DONE
                        // there returns to the membership detail
                        // with the payment to apply. A refused
                        // amount still returns at once, so the
                        // wearer corrects the amount instead of
                        // typing a memo for a payment that cannot
                        // go. The group's name comes from the
                        // live membership ("Group chat" when the
                        // detail closed under the keyboard — the
                        // list's own fallback discipline).
                        val openId = membershipGroupId
                        val entry = openId?.let { groupMembership.member(it) }
                        val result = if (entry == null) {
                            null
                        } else {
                            validatePayAmount(
                                groupPayDraft, balance.balance, entry.id,
                                viewerSession?.agentUuid, isResident = false,
                            )
                        }
                        val refusal = result?.let { payRefusal(it) }
                        val name = entry?.displayName() ?: "Group chat"
                        if (result is PaymentValidationResult.Valid) {
                            chainTo = LoginFormField.GROUP_PAY_MEMO
                            groupPayMemoDraft = ""
                            groupPayMemoCursor = 0
                            membershipStatus = "ENTER MEMO"
                            membershipStatusError = false
                        } else {
                            membershipStatus = when {
                                entry == null -> "NO GROUP OPEN"
                                refusal != null -> refusal
                                else -> "INVALID AMOUNT"
                            }
                            membershipStatusError = entry == null || refusal != null
                        }
                    }
                    if (keyboardField == LoginFormField.GROUP_PAY_MEMO) {
                        // DONE on the group memo keyboard returns
                        // to the membership detail with the drafts
                        // standing (M6 step 108): the status
                        // names the payment to apply — amount,
                        // group, and the memo when one was typed
                        // — so the wearer sees the whole payment
                        // before tapping PAY a second time. The
                        // amount is re-validated here (the
                        // balance may have moved under the
                        // keyboard), so a payment that stopped
                        // being affordable reads as refused,
                        // never as sendable; the memo itself is
                        // never refused — any text up to the
                        // 254-char cap goes, and an empty memo
                        // sends none.
                        val openId = membershipGroupId
                        val entry = openId?.let { groupMembership.member(it) }
                        val result = if (entry == null) {
                            null
                        } else {
                            validatePayAmount(
                                groupPayDraft, balance.balance, entry.id,
                                viewerSession?.agentUuid, isResident = false,
                            )
                        }
                        val refusal = result?.let { payRefusal(it) }
                        val name = entry?.displayName() ?: "Group chat"
                        membershipStatus = when {
                            entry == null -> "NO GROUP OPEN"
                            refusal != null -> refusal
                            result is PaymentValidationResult.Valid ->
                                payApplyLine(
                                    result.amount, name,
                                    payMemoToSend(groupPayMemoDraft),
                                )
                            else -> "INVALID AMOUNT"
                        }
                        membershipStatusError = entry == null || refusal != null
                    }
                    if (keyboardField == LoginFormField.PAY_OBJECT_AMOUNT) {
                        // DONE on the object-pay amount keyboard
                        // returns to the pay view with the draft
                        // standing (M6 step 109): the status
                        // names the payment to apply — or the
                        // refusal, when the draft cannot be sent.
                        // The amount is validated here against
                        // the pay price (custom input, so a
                        // hidden custom amount refuses) and the
                        // balance (which may have moved under
                        // the keyboard); a valid draft clears
                        // the preset selection, so the typed
                        // amount is the amount to send. There is
                        // no memo chain — the description is the
                        // object's name — so the keyboard closes
                        // with the field, like every other field.
                        val id = inspectObjectId
                        val entry = id?.let { objectInspect.entryFor(it) }
                        val payPrice = id?.let { objectInspect.payPriceFor(it) }
                        val amount = objectPayAmountToSend(null, payObjectDraft)
                        val result = if (entry == null || payPrice == null || id == null) {
                            null
                        } else {
                            validateObjectPay(
                                amount = amount,
                                rawInputEmpty = payObjectDraft.isBlank(),
                                balance = balance.balance,
                                objectId = id,
                                selfId = viewerSession?.agentUuid,
                                payPrice = payPrice,
                                usingCustomInput = true,
                            )
                        }
                        val refusal = result?.let { objectPayRefusal(it) }
                        if (result is PaymentValidationResult.Valid) {
                            payObjectSelected = null
                            payObjectStatus = objectPayApplyLine(result.amount, entry?.name ?: "")
                            payObjectStatusError = false
                        } else {
                            payObjectStatus = when {
                                entry == null || payPrice == null -> "NO OBJECT OPEN"
                                refusal != null -> refusal
                                else -> "INVALID AMOUNT"
                            }
                            payObjectStatusError = entry == null || payPrice == null || refusal != null
                        }
                    }
                    // DONE closes the keyboard — and our typing
                    // ends with it (M6 step 78): the stop goes
                    // out before the field clears, so the peer
                    // never keeps a presence for a closed
                    // composer. Except a pay-amount DONE (M6
                    // steps 107/108): a valid amount chains to
                    // the arm's memo keyboard instead, so the
                    // field switches to the memo field and the
                    // keyboard stays up — the typing stop still
                    // goes out first (no episode is live for a
                    // pay field, so it is a no-op there).
                    stopTyping()
                    this.keyboardField = chainTo
                    keyboard.reset()
                }
                is VrKeyboardEdit.Char, VrKeyboardEdit.Backspace,
                VrKeyboardEdit.CursorLeft, VrKeyboardEdit.CursorRight -> {
                    if (keyboardField == LoginFormField.CHAT) {
                        // The chat draft is pure loop-thread state
                        // (no EditText behind it): the edit applies
                        // here, on the loop thread, and the next
                        // frame's pixels show it. DONE returns to
                        // the chat view, not the form.
                        val result = applyKeyboardEdit(chatDraft, chatCursor, edit) ?: return
                        chatDraft = result.text
                        chatCursor = result.cursor
                        return
                    }
                    if (keyboardField == LoginFormField.IM) {
                        // The IM draft is the same, on the IM
                        // field (M6 step 4): the edit applies
                        // here, on the loop thread, and the next
                        // frame's pixels show it. DONE returns to
                        // the thread view, not the form.
                        val result = applyKeyboardEdit(imDraft, imCursor, edit) ?: return
                        imDraft = result.text
                        imCursor = result.cursor
                        return
                    }
                    if (keyboardField == LoginFormField.GROUP) {
                        // The group draft is the same, on the
                        // GROUP field (M6 step 6): the edit applies
                        // here, on the loop thread, and the next
                        // frame's pixels show it. DONE returns to
                        // the session view, not the form.
                        val result = applyKeyboardEdit(groupDraft, groupCursor, edit) ?: return
                        groupDraft = result.text
                        groupCursor = result.cursor
                        return
                    }
                    if (keyboardField == LoginFormField.DIALOG) {
                        // The dialog draft is the same, on the
                        // DIALOG field (M6 step 29): the edit
                        // applies here, on the loop thread, and
                        // the next frame's pixels show it. DONE
                        // returns to the dialog view, not the
                        // form.
                        val result = applyKeyboardEdit(dialogDraft, dialogCursor, edit) ?: return
                        dialogDraft = result.text
                        dialogCursor = result.cursor
                        return
                    }
                    if (keyboardField == LoginFormField.RENAME) {
                        // The rename draft is the same, on the
                        // RENAME field (M6 step 41): the edit
                        // applies here, on the loop thread, and
                        // the next frame's pixels show it. DONE
                        // returns to the inventory view, not the
                        // form. The draft is trimmed to the
                        // 63-character name cap as it is typed,
                        // so the name the wearer sees is the name
                        // the grid gets.
                        val result = applyKeyboardEdit(renameDraft, renameCursor, edit) ?: return
                        renameDraft = result.text.take(RENAME_NAME_MAX_LENGTH)
                        renameCursor = result.cursor.coerceAtMost(renameDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.ROLE_NAME) {
                        // The role-rename draft is the same, on the
                        // ROLE_NAME field (M6 step 73): the edit
                        // applies here, on the loop thread, and the
                        // next frame's pixels show it. DONE returns
                        // to the role detail, not the form. The
                        // draft is trimmed to the wire's Variable 1
                        // field as it is typed, so the name the
                        // wearer sees is the name the grid gets.
                        val result = applyKeyboardEdit(roleRenameDraft, roleRenameCursor, edit) ?: return
                        roleRenameDraft = result.text.take(ROLE_NAME_MAX_LENGTH)
                        roleRenameCursor = result.cursor.coerceAtMost(roleRenameDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.ROLE_DESCRIPTION) {
                        // The role-description draft is the same,
                        // on the ROLE_DESCRIPTION field (M6 step
                        // 75): the edit applies here, on the loop
                        // thread, and the next frame's pixels show
                        // it. DONE returns to the role detail, not
                        // the form. The draft is trimmed to the
                        // wire's Variable 1 field as it is typed,
                        // so the description the wearer sees is the
                        // description the grid gets.
                        val result = applyKeyboardEdit(roleDescriptionDraft, roleDescriptionCursor, edit) ?: return
                        roleDescriptionDraft = result.text.take(ROLE_DESCRIPTION_MAX_LENGTH)
                        roleDescriptionCursor = result.cursor.coerceAtMost(roleDescriptionDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.ROLE_TITLE) {
                        // The role-title draft is the same, on the
                        // ROLE_TITLE field (M6 step 75): the edit
                        // applies here, on the loop thread, and the
                        // next frame's pixels show it. DONE returns
                        // to the role detail, not the form. The
                        // draft is trimmed to the wire's Variable 1
                        // field as it is typed, so the title the
                        // wearer sees is the title the grid gets.
                        val result = applyKeyboardEdit(roleTitleDraft, roleTitleCursor, edit) ?: return
                        roleTitleDraft = result.text.take(ROLE_TITLE_MAX_LENGTH)
                        roleTitleCursor = result.cursor.coerceAtMost(roleTitleDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.ROLE_CREATE_NAME) {
                        // The role-create draft is the same, on the
                        // ROLE_CREATE_NAME field (M6 step 74): the
                        // edit applies here, on the loop thread,
                        // and the next frame's pixels show it.
                        // DONE returns to the composer, not the
                        // form. The draft is trimmed to the wire's
                        // Variable 1 field as it is typed, so the
                        // name the wearer sees is the name the grid
                        // gets.
                        val result = applyKeyboardEdit(roleCreateName, roleCreateCursor, edit) ?: return
                        roleCreateName = result.text.take(ROLE_NAME_MAX_LENGTH)
                        roleCreateCursor = result.cursor.coerceAtMost(roleCreateName.length)
                        return
                    }
                    if (keyboardField == LoginFormField.NEW_FOLDER) {
                        // The new-folder draft is the same, on the
                        // NEW_FOLDER field (M6 step 42): the edit
                        // applies here, on the loop thread, and
                        // the next frame's pixels show it. DONE
                        // returns to the inventory view, not the
                        // form. The draft is trimmed to the
                        // 63-character name cap as it is typed,
                        // so the name the wearer sees is the name
                        // the grid gets.
                        val result = applyKeyboardEdit(newFolderDraft, newFolderCursor, edit) ?: return
                        newFolderDraft = result.text.take(NEW_FOLDER_NAME_MAX_LENGTH)
                        newFolderCursor = result.cursor.coerceAtMost(newFolderDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.LANDMARK) {
                        // The landmark draft is the same, on the
                        // LANDMARK field (M6 step 77): the edit
                        // applies here, on the loop thread, and
                        // the next frame's pixels show it. DONE
                        // returns to the picker, not the form.
                        // The draft is trimmed to the 63-character
                        // name cap as it is typed, so the name
                        // the wearer sees is the name the grid
                        // gets.
                        val result = applyKeyboardEdit(landmarkDraft, landmarkCursor, edit) ?: return
                        landmarkDraft = result.text.take(LANDMARK_NAME_MAX_LENGTH)
                        landmarkCursor = result.cursor.coerceAtMost(landmarkDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.PAY_AMOUNT) {
                        // The pay draft is the same, on the
                        // PAY_AMOUNT field (M6 step 49): the edit
                        // applies here, on the loop thread, and
                        // the next frame's pixels show it. DONE
                        // returns to the profile view, not the
                        // form. The draft is trimmed to the
                        // 9-digit amount cap as it is typed, so
                        // the amount the wearer sees is the amount
                        // the grid gets — and a non-digit draft
                        // is refused on DONE, never trimmed here
                        // (the wearer sees what they typed).
                        val result = applyKeyboardEdit(payDraft, payCursor, edit) ?: return
                        payDraft = result.text.take(PAY_AMOUNT_MAX_LENGTH)
                        payCursor = result.cursor.coerceAtMost(payDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.PAY_MEMO) {
                        // The memo draft is the same, on the
                        // PAY_MEMO field (M6 step 107): the edit
                        // applies here, on the loop thread, and
                        // the next frame's pixels show it. DONE
                        // returns to the profile view, not the
                        // form. The draft is trimmed to the
                        // wire's 254-char cap as it is typed, so
                        // the memo the wearer sees is the memo
                        // the grid gets — up to the builder's
                        // byte-level sanitize (multi-byte text
                        // may still arrive shorter).
                        val result = applyKeyboardEdit(payMemoDraft, payMemoCursor, edit) ?: return
                        payMemoDraft = result.text.take(PAY_MEMO_MAX_LENGTH)
                        payMemoCursor = result.cursor.coerceAtMost(payMemoDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.LURE_MESSAGE) {
                        // The lure-message draft is the same, on the
                        // LURE_MESSAGE field (M6 step 79): the edit
                        // applies here, on the loop thread, and the
                        // next frame's pixels show it. DONE returns
                        // to the profile view, not the form. The
                        // draft is trimmed to the wire's 254-char
                        // cap as it is typed, so the message the
                        // wearer sees is the message the grid gets.
                        val result = applyKeyboardEdit(lureDraft, lureCursor, edit) ?: return
                        lureDraft = result.text.take(LURE_MESSAGE_MAX_LENGTH)
                        lureCursor = result.cursor.coerceAtMost(lureDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.FRIEND_MESSAGE) {
                        // The friend-message draft is the same, on the
                        // FRIEND_MESSAGE field (M6 step 80): the edit
                        // applies here, on the loop thread, and the
                        // next frame's pixels show it. DONE returns
                        // to the profile view, not the form. The
                        // draft is trimmed to the typed-message
                        // 254-char cap as it is typed, so the
                        // message the wearer sees is the message
                        // the grid gets.
                        val result = applyKeyboardEdit(friendRequestDraft, friendRequestCursor, edit) ?: return
                        friendRequestDraft = result.text.take(FRIEND_REQUEST_MAX_LENGTH)
                        friendRequestCursor = result.cursor.coerceAtMost(friendRequestDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.FRIEND_ADD_NAME) {
                        // The friend-add-name draft is the same, on the
                        // FRIEND_ADD_NAME field (M6 step 104): the edit
                        // applies here, on the loop thread, and the
                        // next frame's pixels show it. DONE returns
                        // to the friends list, not the form. The
                        // draft is trimmed to the longest legacy
                        // full name as it is typed, so the name the
                        // wearer sees is the name the grid gets.
                        val result = applyKeyboardEdit(friendAddDraft, friendAddCursor, edit) ?: return
                        friendAddDraft = result.text.take(FRIEND_ADD_NAME_MAX_LENGTH)
                        friendAddCursor = result.cursor.coerceAtMost(friendAddDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.GROUP_SEARCH_NAME) {
                        // The group-search-name draft is the same, on the
                        // GROUP_SEARCH_NAME field (M6 step 117): the edit
                        // applies here, on the loop thread, and the
                        // next frame's pixels show it. DONE returns
                        // to the membership list, not the form. The
                        // draft is trimmed to the longest group name
                        // as it is typed, so the name the wearer
                        // sees is the name the grid gets.
                        val result = applyKeyboardEdit(groupSearchDraft, groupSearchCursor, edit) ?: return
                        groupSearchDraft = result.text.take(GROUP_SEARCH_NAME_MAX_LENGTH)
                        groupSearchCursor = result.cursor.coerceAtMost(groupSearchDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.EVENT_SEARCH_NAME) {
                        // The event-search-name draft is the same, on the
                        // EVENT_SEARCH_NAME field (M6 step 118): the edit
                        // applies here, on the loop thread, and the
                        // next frame's pixels show it. DONE returns
                        // to the teleport view, not the form. The
                        // draft is trimmed to the shell's 64-char
                        // cap as it is typed, so the text the wearer
                        // sees is the text the grid gets.
                        val result = applyKeyboardEdit(eventSearchDraft, eventSearchCursor, edit) ?: return
                        eventSearchDraft = result.text.take(EVENT_SEARCH_TEXT_MAX_LENGTH)
                        eventSearchCursor = result.cursor.coerceAtMost(eventSearchDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.PLACE_SEARCH_NAME) {
                        // The place-search-name draft is the same, on the
                        // PLACE_SEARCH_NAME field (M6 step 119): the edit
                        // applies here, on the loop thread, and the
                        // next frame's pixels show it. DONE returns
                        // to the teleport view, not the form. The
                        // draft is trimmed to the shell's 64-char
                        // cap as it is typed, so the text the wearer
                        // sees is the text the grid gets.
                        val result = applyKeyboardEdit(placeSearchDraft, placeSearchCursor, edit) ?: return
                        placeSearchDraft = result.text.take(PLACE_SEARCH_TEXT_MAX_LENGTH)
                        placeSearchCursor = result.cursor.coerceAtMost(placeSearchDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.PROFILE_ABOUT) {
                        // The own-about draft is the same, on the
                        // PROFILE_ABOUT field (M6 step 86): the edit
                        // applies here, on the loop thread, and the
                        // next frame's pixels show it. DONE returns
                        // to the profile view, not the form. The
                        // draft is trimmed to the wire's Variable 2
                        // field as it is typed, so the about the
                        // wearer sees is the about the grid gets.
                        val result = applyKeyboardEdit(ownAboutDraft, ownAboutCursor, edit) ?: return
                        ownAboutDraft = result.text.take(OWN_PROFILE_ABOUT_MAX_LENGTH)
                        ownAboutCursor = result.cursor.coerceAtMost(ownAboutDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.PROFILE_URL) {
                        // The own-URL draft is the same, on the
                        // PROFILE_URL field (M6 step 87): the edit
                        // applies here, on the loop thread, and the
                        // next frame's pixels show it. DONE returns
                        // to the profile view, not the form. The
                        // draft is trimmed to the wire's Variable 1
                        // field as it is typed, so the URL the
                        // wearer sees is the URL the grid gets.
                        val result = applyKeyboardEdit(ownUrlDraft, ownUrlCursor, edit) ?: return
                        ownUrlDraft = result.text.take(OWN_PROFILE_URL_MAX_LENGTH)
                        ownUrlCursor = result.cursor.coerceAtMost(ownUrlDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.FIRST_LIFE_ABOUT) {
                        // The own first-life-about draft is the
                        // same, on the FIRST_LIFE_ABOUT field (M6
                        // step 98): the edit applies here, on the
                        // loop thread, and the next frame's pixels
                        // show it. DONE returns to the profile
                        // view, not the form. The draft is trimmed
                        // to the wire's Variable 1 field as it is
                        // typed, so the first-life text the wearer
                        // sees is the text the grid gets.
                        val result = applyKeyboardEdit(ownFirstLifeDraft, ownFirstLifeCursor, edit) ?: return
                        ownFirstLifeDraft = result.text.take(OWN_PROFILE_FIRST_LIFE_ABOUT_MAX_LENGTH)
                        ownFirstLifeCursor = result.cursor.coerceAtMost(ownFirstLifeDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.GROUP_PAY_AMOUNT) {
                        // The group-pay draft is the same, on the
                        // GROUP_PAY_AMOUNT field (M6 step 59): the
                        // edit applies here, on the loop thread,
                        // and the next frame's pixels show it.
                        // DONE returns to the membership detail,
                        // not the form. The draft is trimmed to
                        // the 9-digit amount cap as it is typed,
                        // so the amount the wearer sees is the
                        // amount the grid gets — and a non-digit
                        // draft is refused on DONE, never trimmed
                        // here (the wearer sees what they typed).
                        // The group draft is separate state from
                        // the resident one, so a group payment
                        // typed after a resident one starts empty.
                        val result = applyKeyboardEdit(groupPayDraft, groupPayCursor, edit) ?: return
                        groupPayDraft = result.text.take(PAY_AMOUNT_MAX_LENGTH)
                        groupPayCursor = result.cursor.coerceAtMost(groupPayDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.GROUP_PAY_MEMO) {
                        // The group memo draft is the same, on
                        // the GROUP_PAY_MEMO field (M6 step 108):
                        // the edit applies here, on the loop
                        // thread, and the next frame's pixels
                        // show it. DONE returns to the membership
                        // detail, not the form. The draft is
                        // trimmed to the wire's 254-char cap as
                        // it is typed, so the memo the wearer
                        // sees is the memo the grid gets — up to
                        // the builder's byte-level sanitize
                        // (multi-byte text may still arrive
                        // shorter). The group memo is separate
                        // state from the group amount, so a memo
                        // typed after an amount starts empty.
                        val result = applyKeyboardEdit(groupPayMemoDraft, groupPayMemoCursor, edit) ?: return
                        groupPayMemoDraft = result.text.take(PAY_MEMO_MAX_LENGTH)
                        groupPayMemoCursor = result.cursor.coerceAtMost(groupPayMemoDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.PAY_OBJECT_AMOUNT) {
                        // The object-pay draft is the same, on
                        // the PAY_OBJECT_AMOUNT field (M6 step
                        // 109): the edit applies here, on the
                        // loop thread, and the next frame's
                        // pixels show it. DONE returns to the pay
                        // view, not the form. The draft is
                        // trimmed to the 9-digit amount cap as it
                        // is typed, so the amount the wearer sees
                        // is the amount the grid gets — and a
                        // non-digit draft is refused on DONE,
                        // never trimmed here (the wearer sees
                        // what they typed). The object draft is
                        // separate state from the resident and
                        // group ones, so an object payment typed
                        // after a resident one starts from the
                        // object's default price.
                        val result = applyKeyboardEdit(payObjectDraft, payObjectCursor, edit) ?: return
                        payObjectDraft = result.text.take(PAY_AMOUNT_MAX_LENGTH)
                        payObjectCursor = result.cursor.coerceAtMost(payObjectDraft.length)
                        return
                    }
                    if (keyboardField == LoginFormField.NOTICE_SUBJECT) {
                        // The notice subject draft is the same,
                        // on the NOTICE_SUBJECT field (M6 step
                        // 61): the edit applies here, on the loop
                        // thread, and the next frame's pixels show
                        // it. DONE returns to the composer, not
                        // the form. No length cap is invented
                        // here (the step-61 doc's rule): the draft
                        // grows as typed, windowed in the
                        // composer's box.
                        val result = applyKeyboardEdit(noticeSubjectDraft, noticeSubjectCursor, edit) ?: return
                        noticeSubjectDraft = result.text
                        noticeSubjectCursor = result.cursor
                        return
                    }
                    if (keyboardField == LoginFormField.NOTICE_BODY) {
                        // The notice body draft is the same, on
                        // the NOTICE_BODY field (M6 step 61): the
                        // edit applies here, on the loop thread,
                        // and the next frame's pixels show it.
                        // DONE returns to the composer, not the
                        // form. No length cap is invented here
                        // either — the same rule as the subject.
                        val result = applyKeyboardEdit(noticeBodyDraft, noticeBodyCursor, edit) ?: return
                        noticeBodyDraft = result.text
                        noticeBodyCursor = result.cursor
                        return
                    }
                    if (
                        keyboardField == LoginFormField.TELEPORT_REGION ||
                        keyboardField == LoginFormField.TELEPORT_X ||
                        keyboardField == LoginFormField.TELEPORT_Y ||
                        keyboardField == LoginFormField.TELEPORT_Z
                    ) {
                        // The teleport form (M6 step 19) is the
                        // same, on its four fields: the edit
                        // applies here, on the loop thread, and
                        // the next frame's pixels show it. DONE
                        // returns to the teleport view, not the
                        // form.
                        val field = when (keyboardField) {
                            LoginFormField.TELEPORT_REGION -> TeleportField.REGION
                            LoginFormField.TELEPORT_X -> TeleportField.X
                            LoginFormField.TELEPORT_Y -> TeleportField.Y
                            else -> TeleportField.Z
                        }
                        val result = applyKeyboardEdit(
                            teleportForm.textOf(field),
                            teleportForm.cursorOf(field),
                            edit,
                        ) ?: return
                        teleportForm = teleportForm.withEdit(field, result.text, result.cursor)
                        return
                    }
                    val field = fieldForTyping(keyboardField) ?: return
                    runOnUiThread {
                        val current = field.text.toString()
                        // A flat-form selection collapses to its
                        // start before the edit applies — the VR
                        // keyboard never creates a selection, so
                        // this only fires for one the flat form
                        // left behind. No selection reads as the
                        // end of the text, never -1.
                        val start = field.selectionStart.takeIf { it >= 0 } ?: current.length
                        val end = field.selectionEnd.takeIf { it >= 0 } ?: start
                        val lo = minOf(start, end).coerceAtMost(current.length)
                        val hi = maxOf(start, end).coerceAtMost(current.length)
                        val base = if (hi > lo) current.removeRange(lo, hi) else current
                        val result = applyKeyboardEdit(base, lo, edit) ?: return@runOnUiThread
                        field.setText(result.text)
                        field.setSelection(result.cursor)
                        refreshFormSnapshot()
                    }
                }
            }
            return
        }
        val field = LoginFormLayout.fieldAt(click.u, click.v) ?: return
        if (field == LoginFormField.LOGIN && loggingIn) return
        formSnapshot = formSnapshot.copy(focused = field)
        runOnUiThread {
            when (field) {
                LoginFormField.USERNAME -> focusForTyping(userField)
                LoginFormField.PASSWORD -> focusForTyping(passwordField)
                LoginFormField.GRID -> focusForTyping(gridField)
                LoginFormField.START -> focusForTyping(startField)
                LoginFormField.MFA -> focusForTyping(mfaField)
                LoginFormField.TOS -> tosBox.toggle()
                LoginFormField.CRITICAL -> criticalBox.toggle()
                LoginFormField.LOGIN -> onLoginClicked()
                // CAPTURE does its work below, on the loop thread
                // — the view switch shows on the next frame.
                LoginFormField.CAPTURE -> {}
                // CHAT is unreachable here — fieldAt never returns
                // it (zero rect, not a form hit) — but the enum
                // exhaustive `when` needs the branch.
                LoginFormField.CHAT -> {}
                // IM is unreachable here too — the same zero-rect
                // discipline as CHAT (M6 step 4).
                LoginFormField.IM -> {}
                // GROUP is unreachable here too — the same
                // zero-rect discipline as CHAT (M6 step 6).
                LoginFormField.GROUP -> {}
                // DIALOG is unreachable here too — the same
                // zero-rect discipline as CHAT (M6 step 29):
                // the keyboard opens on it from the script
                // dialog view, never from a form tap.
                LoginFormField.DIALOG -> {}
                // RENAME is unreachable here too — the same
                // zero-rect discipline as CHAT (M6 step 41):
                // the keyboard opens on it from the inventory
                // view, never from a form tap.
                LoginFormField.RENAME -> {}
                // NEW FOLDER is unreachable here too — the same
                // zero-rect discipline as CHAT (M6 step 42):
                // the keyboard opens on it from the inventory
                // view, never from a form tap.
                LoginFormField.NEW_FOLDER -> {}
                // PAY AMOUNT is unreachable here too — the same
                // zero-rect discipline as CHAT (M6 step 49):
                // the keyboard opens on it from the profile
                // view, never from a form tap.
                LoginFormField.PAY_AMOUNT -> {}
                // PAY MEMO is unreachable here too — the same
                // zero-rect discipline as CHAT (M6 step 107):
                // the keyboard opens on it from the profile
                // view, never from a form tap — DONE on the
                // amount chains to it.
                LoginFormField.PAY_MEMO -> {}
                // GROUP PAY AMOUNT is unreachable here too — the
                // same zero-rect discipline as CHAT (M6 step 59):
                // the keyboard opens on it from the membership
                // detail, never from a form tap.
                LoginFormField.GROUP_PAY_AMOUNT -> {}
                // GROUP PAY MEMO is unreachable here too — the
                // same zero-rect discipline as CHAT (M6 step
                // 108): the keyboard opens on it from the
                // membership detail, never from a form tap —
                // DONE on the amount chains to it.
                LoginFormField.GROUP_PAY_MEMO -> {}
                // PAY OBJECT AMOUNT is unreachable here too —
                // the same zero-rect discipline as CHAT (M6
                // step 109): the keyboard opens on it from the
                // pay view, never from a form tap.
                LoginFormField.PAY_OBJECT_AMOUNT -> {}
                // LURE MESSAGE is unreachable here too — the same
                // zero-rect discipline as CHAT (M6 step 79):
                // the keyboard opens on it from the profile
                // view, never from a form tap.
                LoginFormField.LURE_MESSAGE -> {}
                // FRIEND MESSAGE is unreachable here too — the same
                // zero-rect discipline as CHAT (M6 step 80):
                // the keyboard opens on it from the profile
                // view, never from a form tap.
                LoginFormField.FRIEND_MESSAGE -> {}
                // FRIEND ADD NAME is unreachable here too — the same
                // zero-rect discipline as CHAT (M6 step 104):
                // the keyboard opens on it from the friends
                // list, never from a form tap.
                LoginFormField.FRIEND_ADD_NAME -> {}
                // GROUP SEARCH NAME is unreachable here too — the same
                // zero-rect discipline as CHAT (M6 step 117):
                // the keyboard opens on it from the membership
                // list, never from a form tap.
                LoginFormField.GROUP_SEARCH_NAME -> {}
                // EVENT SEARCH NAME is unreachable here too — the same
                // zero-rect discipline as CHAT (M6 step 118):
                // the keyboard opens on it from the teleport
                // view, never from a form tap.
                LoginFormField.EVENT_SEARCH_NAME -> {}
                // PLACE SEARCH NAME is unreachable here too — the same
                // zero-rect discipline as CHAT (M6 step 119):
                // the keyboard opens on it from the teleport
                // view, never from a form tap.
                LoginFormField.PLACE_SEARCH_NAME -> {}
                // PROFILE ABOUT is unreachable here too — the same
                // zero-rect discipline as CHAT (M6 step 86):
                // the keyboard opens on it from the profile
                // view, never from a form tap.
                LoginFormField.PROFILE_ABOUT -> {}
                // PROFILE URL is unreachable here too — the same
                // zero-rect discipline as CHAT (M6 step 87):
                // the keyboard opens on it from the profile
                // view, never from a form tap.
                LoginFormField.PROFILE_URL -> {}
                // FIRST LIFE ABOUT is unreachable here too — the
                // same zero-rect discipline as CHAT (M6 step 98):
                // the keyboard opens on it from the profile
                // view's first-life tab, never from a form tap.
                LoginFormField.FIRST_LIFE_ABOUT -> {}
                // NOTICE SUBJECT is unreachable here too — the
                // same zero-rect discipline as CHAT (M6 step 61):
                // the keyboard opens on it from the notice
                // composer, never from a form tap.
                LoginFormField.NOTICE_SUBJECT -> {}
                // NOTICE BODY is unreachable here too — the same
                // zero-rect discipline as CHAT (M6 step 61):
                // the keyboard opens on it from the notice
                // composer, never from a form tap.
                LoginFormField.NOTICE_BODY -> {}
                // ROLE NAME is unreachable here too — the same
                // zero-rect discipline as CHAT (M6 step 73):
                // the keyboard opens on it from the role detail
                // view, never from a form tap.
                LoginFormField.ROLE_NAME -> {}
                // ROLE CREATE NAME is unreachable here too — the
                // same zero-rect discipline as CHAT (M6 step 74):
                // the keyboard opens on it from the role-creation
                // composer, never from a form tap.
                LoginFormField.ROLE_CREATE_NAME -> {}
                // ROLE DESCRIPTION is unreachable here too — the
                // same zero-rect discipline as CHAT (M6 step 75):
                // the keyboard opens on it from the role detail
                // view, never from a form tap.
                LoginFormField.ROLE_DESCRIPTION -> {}
                // ROLE TITLE is unreachable here too — the same
                // zero-rect discipline as CHAT (M6 step 75):
                // the keyboard opens on it from the role detail
                // view, never from a form tap.
                LoginFormField.ROLE_TITLE -> {}
                // LANDMARK is unreachable here too — the same
                // zero-rect discipline as CHAT (M6 step 77):
                // the keyboard opens on it from the landmark
                // picker, never from a form tap.
                LoginFormField.LANDMARK -> {}
                // The teleport fields are unreachable here too —
                // the same zero-rect discipline as CHAT (M6 step
                // 19): the keyboard opens on them from the
                // teleport view, never from a form tap.
                LoginFormField.TELEPORT_REGION -> {}
                LoginFormField.TELEPORT_X -> {}
                LoginFormField.TELEPORT_Y -> {}
                LoginFormField.TELEPORT_Z -> {}
            }
            refreshFormSnapshot()
        }
        // A text field opens the VR keyboard on the next frame —
        // the panel switches from the form to the keyboard view.
        if (field in TEXT_FIELDS) {
            this.keyboardField = field
            keyboard.reset()
        }
        // CAPTURE opens the capture-settings view on the next
        // frame (M5 step 4) — the panel switches from the form to
        // the toggle rows, and the keyboard closes if it was up.
        if (field == LoginFormField.CAPTURE) {
            this.captureOpen = true
            this.keyboardField = null
            keyboard.reset()
            captureStatus = ""
        }
    }

    /**
     * Re-asks the wearer's L$ balance from the grid (M6 step
     * 106 — docs/M6-BALANCE-REFRESH.md) — loop thread. The
     * BALANCE button on the chat view's bottom row sends the
     * same MoneyBalanceRequest the connect sends once per
     * connect (the base's `refreshBalance()`), and the chat
     * view's status line narrates it ("ASKING BALANCE...")
     * until a successful reply lands — the listener clears
     * the narration then, and the flat status line already
     * shows the new balance — or the frame tick ages it out
     * ("NO ANSWER" past 30 s). One refresh at a time: a tap
     * while one is out sends nothing — the button draws
     * dimmed while the request is outstanding, so the wearer
     * sees it is already asking. A send with nowhere to go
     * (not connected) says so and sets no clock.
     */
    private fun refreshBalanceFromChat() {
        if (balanceRequestedAtMs != 0L) return
        val sent = regionConnect?.requestMoneyBalance() ?: false
        if (!sent) {
            chatStatus = "NOT CONNECTED"
            chatStatusError = true
            return
        }
        balanceRequestedAtMs = System.currentTimeMillis()
        chatStatus = BALANCE_STATUS_ASKING
        chatStatusError = false
    }

    /**
     * Sends the chat draft (M6 step 2) — loop thread. The draft
     * parses to a send ([ChatSend.parse]); a blank draft or a
     * bare command sends nothing and says so on the view's
     * status line; a send with nowhere to go (not connected)
     * says so too. A sent line is logged at once (the
     * simulator's echo is deduped by the log) and the draft
     * clears — the wearer sees the line in the log, which is the
     * confirmation. The send itself rides the circuit's
     * thread-safe `send` (atomic sequence + channel), so the
     * loop thread may call it; the log write is one volatile
     * swap, like the region scope's own appends.
     */
    private fun sendChatDraft() {
        val send = ChatSend.parse(chatDraft)
        if (send == null) {
            chatStatus = "NOTHING TO SEND"
            chatStatusError = false
            return
        }
        val sent = regionConnect?.sendChat(send.sentText, send.chatType, send.channel) ?: false
        if (!sent) {
            chatStatus = "NOT CONNECTED"
            chatStatusError = true
            return
        }
        chatLog = chatLog.appendOwn(send, viewerSession?.avatarName ?: "")
        chatDraft = ""
        chatCursor = 0
        chatStatus = ""
        chatStatusError = false
    }

    /**
     * Answers a script dialog's button (M6 step 29 — loop
     * thread). The answer rides the region connect's
     * `answerScriptDialog` (reliable ScriptDialogReply, the
     * button's index + label on the dialog's channel); the
     * dialog leaves the queue only after the send succeeds, so
     * a failed send never reads as answered — and a tap on an
     * empty grid cell sends nothing at all. Answering the last
     * queued dialog closes the view (and hides the panel again
     * when the dialog opened it itself); otherwise the next
     * queued dialog shows, with the answer on the view's status
     * line. A textbox dialog never reaches here: it has no
     * buttons, so the hit test never yields one.
     */
    private fun answerDialogButton(entry: ScriptDialogEntry, buttonIndex: Int) {
        val answer = scriptDialogs.answerFor(entry, buttonIndex)
        if (answer == null) {
            dialogStatus = "NO SUCH BUTTON"
            dialogStatusError = true
            return
        }
        val sent = regionConnect?.answerScriptDialog(answer) ?: false
        if (!sent) {
            dialogStatus = "NOT CONNECTED"
            dialogStatusError = true
            return
        }
        scriptDialogs = scriptDialogs.dismiss(entry)
        dialogDraft = ""
        dialogCursor = 0
        dialogStatus = "ANSWERED ${answer.label.uppercase()}"
        dialogStatusError = false
        closeDialogViewIfEmpty()
    }

    /**
     * Dismisses a script dialog (M6 step 29 — loop thread):
     * the dialog leaves the queue and nothing is sent — the
     * viewer's ignore path (the base's rule). Dismissing the
     * last queued dialog closes the view (and hides the panel
     * again when the dialog opened it itself); otherwise the
     * next queued dialog shows with a clear status. A draft
     * for the dismissed dialog dies with it.
     */
    private fun dismissDialog(entry: ScriptDialogEntry) {
        scriptDialogs = scriptDialogs.dismiss(entry)
        dialogDraft = ""
        dialogCursor = 0
        dialogStatus = ""
        dialogStatusError = false
        closeDialogViewIfEmpty()
    }

    /**
     * Mutes a script dialog's object (M6 step 35 — loop
     * thread): the object joins this login's mute set, its
     * queued dialogs — and any queued permission requests
     * from the same object — drop at once, and the grid
     * records the mute (reliable UpdateMuteListEntry,
     * muteType 2) so it stands on the flat viewer too. The
     * mute dismisses the dialog without answering — the
     * dialog ignore path, the same silence a dismiss
     * sends. The local mute applies even when the grid
     * send fails (the suppression is local and immediate);
     * then the status names the unsynced mute ("NOT
     * SYNCED"), never silently. Muting the last queued
     * dialog closes the view (and hides the panel again
     * when the dialog opened it itself); otherwise the
     * next queued dialog shows. A draft for the muted
     * dialog dies with it.
     */
    private fun muteDialog(entry: ScriptDialogEntry) {
        mutedObjects = mutedObjects.mute(entry.objectId)
        mutedObjectNames = mutedObjectNames + (entry.objectId to entry.objectName)
        scriptDialogs = scriptDialogs.withoutObject(entry.objectId)
        scriptQuestions = scriptQuestions.withoutObject(entry.objectId)
        val synced = regionConnect?.muteObject(entry.objectId, entry.objectName) ?: false
        unsyncedMuteIds = if (synced) unsyncedMuteIds - entry.objectId else unsyncedMuteIds + entry.objectId
        muteStatus = entry.describe()
        dialogDraft = ""
        dialogCursor = 0
        dialogStatus = if (synced) "MUTED ${entry.describe().uppercase()}"
            else "MUTED ${entry.describe().uppercase()} (NOT SYNCED)"
        dialogStatusError = false
        closeDialogViewIfEmpty()
    }

    /**
     * Sends a textbox dialog's draft (M6 step 29 — loop
     * thread): the text rides the region connect's `sendChat`
     * on the dialog's channel (chatType 1 — the base's rule:
     * a textbox is answered by chatting on its channel, never
     * a ScriptDialogReply). A blank draft sends "true" (the
     * base's Firestorm rule), so SEND is never dimmed for it.
     * The dialog leaves the queue only after the send succeeds
     * — a failed send keeps the draft, so the wearer can try
     * again. Sending the last queued dialog closes the view
     * (and hides the panel again when the dialog opened it
     * itself); otherwise the next queued dialog shows.
     */
    private fun sendDialogText(entry: ScriptDialogEntry) {
        val text = dialogTextToSend(dialogDraft)
        val sent = regionConnect?.sendChat(text, 1, entry.channel) ?: false
        if (!sent) {
            dialogStatus = "NOT CONNECTED"
            dialogStatusError = true
            return
        }
        scriptDialogs = scriptDialogs.dismiss(entry)
        dialogDraft = ""
        dialogCursor = 0
        dialogStatus = "SENT"
        dialogStatusError = false
        closeDialogViewIfEmpty()
    }

    /**
     * Closes the dialog view when the queue is empty (M6 step
     * 29 — loop thread): the view falls back to whatever was
     * open before the dialog arrived, and the panel hides
     * again when the dialog opened it itself. A non-empty queue
     * keeps the view open on the next dialog.
     */
    private fun closeDialogViewIfEmpty() {
        if (scriptDialogs.current != null) return
        dialogOpen = false
        if (dialogOpenedPanel) {
            dialogOpenedPanel = false
            panelController?.hide()
        }
    }

    /**
     * Answers a script permission request (M6 step 30 —
     * loop thread). A grant rides the region connect's
     * `answerScriptQuestion` with the full requested
     * permission set (reliable ScriptAnswerYes); a denial
     * rides the same wire with zero permissions — a reply,
     * not silence, so the script hears the refusal. The
     * request leaves the queue only after the send succeeds,
     * so a failed send never reads as answered. Answering
     * the last queued request closes the view (and hides the
     * panel again when the question opened it itself);
     * otherwise the next queued request shows, with the
     * answer on the view's status line.
     */
    private fun answerQuestion(entry: ScriptQuestionEntry, grant: Boolean) {
        val answer = if (grant) scriptQuestions.grantFor(entry) else scriptQuestions.denyFor(entry)
        val sent = regionConnect?.answerScriptQuestion(answer) ?: false
        if (!sent) {
            questionStatus = "NOT CONNECTED"
            questionStatusError = true
            return
        }
        scriptQuestions = scriptQuestions.dismiss(entry)
        questionStatus = if (grant) "GRANTED" else "DENIED"
        questionStatusError = false
        closeQuestionViewIfEmpty()
    }

    /**
     * Mutes a script permission request's object (M6 step
     * 35 — loop thread): the request is denied FIRST
     * (ScriptAnswerYes carrying no permissions — the
     * step-30 rule, a denial is a reply, not silence), so
     * the script hears the refusal before it goes quiet.
     * Only then does the object join this login's mute
     * set, its queued requests — and any queued dialogs
     * from the same object — drop at once, and the grid
     * records the mute (reliable UpdateMuteListEntry,
     * muteType 2). A failed denial sends nothing and
     * mutes nothing — a mute must never swallow the
     * refusal. The local mute applies even when the grid
     * send fails; then the status names the unsynced
     * mute ("NOT SYNCED"), never silently. Answering
     * the last queued request closes the view (and hides
     * the panel again when the question opened it
     * itself); otherwise the next queued request shows.
     */
    private fun muteQuestion(entry: ScriptQuestionEntry) {
        val answer = scriptQuestions.denyFor(entry)
        val sent = regionConnect?.answerScriptQuestion(answer) ?: false
        if (!sent) {
            questionStatus = "NOT CONNECTED"
            questionStatusError = true
            return
        }
        scriptQuestions = scriptQuestions.dismiss(entry)
        mutedObjects = mutedObjects.mute(entry.taskId)
        mutedObjectNames = mutedObjectNames + (entry.taskId to entry.objectName)
        scriptDialogs = scriptDialogs.withoutObject(entry.taskId)
        scriptQuestions = scriptQuestions.withoutObject(entry.taskId)
        val synced = regionConnect?.muteObject(entry.taskId, entry.objectName) ?: false
        unsyncedMuteIds = if (synced) unsyncedMuteIds - entry.taskId else unsyncedMuteIds + entry.taskId
        muteStatus = entry.describe()
        questionStatus = if (synced) "MUTED ${entry.describe().uppercase()}"
            else "MUTED ${entry.describe().uppercase()} (NOT SYNCED)"
        questionStatusError = false
        closeQuestionViewIfEmpty()
    }

    /**
     * Unmutes one entry from the mute-list view (M6 step
     * 37 — loop thread): the detail's UNMUTE tap. The grid
     * send goes first — a reliable `RemoveMuteListEntry`
     * (Low 264) carrying the entry's id + the best-known
     * name (blank when the shell never learned one — the
     * id is the key, never an invented name) — and the
     * local record drops only when the send succeeds. A
     * failed send keeps the mute and names the refusal
     * ("NOT CONNECTED"): unlike a mute, a failed unmute
     * must not pretend the entry can talk again, because
     * the grid would re-seed it on the next login anyway.
     * On success the row leaves the set, its name and any
     * unsynced mark go with it, the detail closes back to
     * the list, and the flat status line's mute note clears
     * when the set empties (nothing is muted anymore);
     * otherwise it keeps naming the last mute. Residents
     * (M6 step 53) and groups (M6 step 63) ride the same
     * path — the wire carries no mute type on removal, so
     * one builder serves all three kinds, and the row's
     * [MuteKind] picks which set drops.
     */
    private fun unmuteMuteListRow(row: MutedObjectRow) {
        val sent = when (row.kind) {
            MuteKind.RESIDENT -> regionConnect?.unmuteResident(row.id, row.name) ?: false
            MuteKind.GROUP -> regionConnect?.unmuteGroup(row.id, row.name) ?: false
            else -> regionConnect?.unmuteObject(row.id, row.name) ?: false
        }
        if (!sent) {
            muteListStatus = "NOT CONNECTED"
            muteListStatusError = true
            return
        }
        when (row.kind) {
            MuteKind.RESIDENT -> {
                mutedObjects = mutedObjects.unmuteResident(row.id)
                mutedResidentNames = mutedResidentNames - row.id
            }
            MuteKind.GROUP -> {
                mutedObjects = mutedObjects.unmuteGroup(row.id)
                mutedGroupNames = mutedGroupNames - row.id
            }
            else -> {
                mutedObjects = mutedObjects.unmute(row.id)
                mutedObjectNames = mutedObjectNames - row.id
            }
        }
        unsyncedMuteIds = unsyncedMuteIds - row.id
        if (mutedObjects.mutedObjectIds.isEmpty() && mutedObjects.mutedResidentIds.isEmpty() && mutedObjects.mutedGroupIds.isEmpty()) muteStatus = ""
        muteListRowId = null
        muteListStatus = "UNMUTED ${row.displayName.uppercase()}"
        muteListStatusError = false
        runOnUiThread { renderStatus() }
    }

    /**
     * Merges the grid's seeded mute list into this login's mute set (M6
     * step 36 — region scope): the seeded object ids join the set — a
     * merge, never a replace, so a mute made in VR before the seed
     * landed survives it — and the queued dialogs / permission
     * requests the newly-seeded objects already sent drop at once,
     * the same drop a MUTE tap performs. Only newly added objects
     * drop queues (an object already muted had its entries dropped
     * when it was muted). Residents (M6 step 53) and groups (M6 step
     * 63) ride the same merge: a newly-seeded resident drops their
     * queued lures / offers, a newly-seeded group drops its session
     * and notices — and a seed landing on the open session closes
     * it. The status line names the seed when it added anything, so
     * the wearer knows what went quiet; an empty seed — or one that
     * added nothing — changes no status. The views close when their
     * queues empty, the same as a MUTE tap. The status rewrite posts
     * to the UI thread; the queue and set swaps follow the listeners'
     * discipline (volatile + immutable values, written on the region
     * scope).
     */
    private fun seedMutedObjects(seed: MuteListSeed) {
        // The seed carries names too (M6 step 37): merge them
        // over whatever the VR mutes recorded — the grid's
        // list is the record — and a seeded id is synced by
        // definition, so it leaves the unsynced set. This runs
        // even when the seed added no new ids: a VR mute
        // recorded under a blank name gains its grid name
        // from the seed. Residents ride the same merge (M6
        // step 53): their names come from the seed's
        // resident-type entries, and their queued lures /
        // offers drop like the objects' dialogs did.
        val seededNames = seed.entries
            .filter { it.type == MuteType.OBJECT }
            .associate { it.id to it.name }
        mutedObjectNames = mutedObjectNames + seededNames
        val seededResidentNames = seed.entries
            .filter { it.type == MuteType.AGENT }
            .associate { it.id to it.name }
        mutedResidentNames = mutedResidentNames + seededResidentNames
        val seededGroupNames = seed.entries
            .filter { it.type == MuteType.GROUP }
            .associate { it.id to it.name }
        mutedGroupNames = mutedGroupNames + seededGroupNames
        unsyncedMuteIds = unsyncedMuteIds - seed.objectIds - seed.residentIds - seed.groupIds
        val addedObjects = seed.objectIds - mutedObjects.mutedObjectIds
        val addedResidents = seed.residentIds - mutedObjects.mutedResidentIds
        val addedGroups = seed.groupIds - mutedObjects.mutedGroupIds
        if (addedObjects.isEmpty() && addedResidents.isEmpty() && addedGroups.isEmpty()) return
        mutedObjects = mutedObjects.withSeeded(seed.objectIds)
            .withSeededResidents(seed.residentIds)
            .withSeededGroups(seed.groupIds)
        for (objectId in addedObjects) {
            scriptDialogs = scriptDialogs.withoutObject(objectId)
            scriptQuestions = scriptQuestions.withoutObject(objectId)
        }
        for (residentId in addedResidents) {
            lureLog = lureLog.withoutResident(residentId)
            friendLog = friendLog.withoutResident(residentId)
            offerLog = offerLog.withoutResident(residentId)
            typing = typing.clearFor(residentId)
        }
        for (groupId in addedGroups) {
            groupLog = groupLog.withoutGroup(groupId)
            groupNotices = groupNotices.withoutGroup(groupId)
        }
        // A seeded mute landing on the open session closes
        // it (M6 step 63): the session is gone, so the
        // pixels provider would fall back to the list
        // anyway — the id goes with it, like the MUTE
        // tap, and the leave arm's pending mark with the
        // view, like BACK (M6 step 54).
        val openSessionId = groupSessionId
        if (openSessionId != null && groupLog.session(openSessionId) == null) {
            groupSessionId = null
            groupLeave = groupLeave.clearPending()
        }
        val parts = buildList {
            if (addedObjects.isNotEmpty()) add("${addedObjects.size} object(s)")
            if (addedResidents.isNotEmpty()) add("${addedResidents.size} resident(s)")
            if (addedGroups.isNotEmpty()) add("${addedGroups.size} group(s)")
        }
        muteStatus = "${parts.joinToString(", ")} from the grid"
        closeDialogViewIfEmpty()
        closeQuestionViewIfEmpty()
        runOnUiThread { renderStatus() }
    }

    /**
     * Closes the question view when the queue is empty (M6
     * step 30 — loop thread): the view falls back to
     * whatever was open before the request arrived, and the
     * panel hides again when the question opened it itself.
     * A non-empty queue keeps the view open on the next
     * request.
     */
    private fun closeQuestionViewIfEmpty() {
        if (scriptQuestions.current != null) return
        questionOpen = false
        if (questionOpenedPanel) {
            questionOpenedPanel = false
            panelController?.hide()
        }
    }

    /**
     * Send the teleport form (M6 step 19 — docs/M6-TELEPORT.md):
     * the region-name lookup, then the teleport request. The
     * lookup runs on the region scope (it waits up to 15 s for
     * the simulator's MapBlockReply); the refusal for an
     * unparseable form answers at once, on the loop thread, so
     * the wearer fixes the form instead of waiting. A lookup
     * that finds no such region, or times out, says so on the
     * view's status line — the request never goes out without a
     * handle. A cross-region request says on the status line
     * that the arrival comes back over the event queue (M6 step
     * 20) while the queue runs — and that the wearer logs in
     * again after the move while it does not (the status is the
     * send-time read; the arrival listener is authoritative,
     * and overwrites it with ARRIVED IN <region> when the
     * re-enter lands). A same-region one just says TELEPORTING...
     * until the simulator answers with TeleportLocal or
     * TeleportFailed.
     */
    private fun sendTeleport() {
        val form = teleportForm
        val destination = form.parse()
        if (destination == null) {
            setTeleportStatus(form.refusal() ?: "CANNOT TELEPORT", true)
            runOnUiThread { renderStatus() }
            return
        }
        val currentRegion = regionConnect?.region?.name ?: ""
        val crossRegion = isCrossRegion(destination.region, currentRegion)
        setTeleportStatus("TELEPORTING...", false)
        runOnUiThread { renderStatus() }
        regionScope.launch {
            when (val lookup = regionConnect?.lookupRegionHandle(destination.region)) {
                null, RegionLookup.NotConnected -> {
                    setTeleportStatus("NOT CONNECTED", true)
                }
                RegionLookup.TimedOut -> {
                    setTeleportStatus("REGION LOOKUP TIMED OUT", true)
                }
                RegionLookup.NoSuchRegion -> {
                    setTeleportStatus("NO REGION NAMED ${destination.region.uppercase()}", true)
                }
                is RegionLookup.Found -> {
                    val sent = regionConnect?.teleportTo(
                        lookup.regionHandle, destination.x, destination.y, destination.z,
                    ) ?: false
                    if (!sent) {
                        setTeleportStatus("NOT CONNECTED", true)
                    } else if (crossRegion) {
                        // The arrival comes back over the event
                        // queue while it runs (M6 step 20); with
                        // no queue running, the wearer logs in
                        // again after the move — the status is the
                        // send-time read, and the arrival listener
                        // overwrites it when the re-enter lands.
                        setTeleportStatus(
                            if (regionConnect?.eventQueueRunning == true) {
                                "TELEPORTING TO ${destination.region.uppercase()}..."
                            } else {
                                "TELEPORTING TO ${destination.region.uppercase()} - " +
                                    "LOG IN AGAIN AFTER THE MOVE"
                            },
                            false,
                        )
                    } else {
                        setTeleportStatus("TELEPORTING...", false)
                    }
                }
            }
            runOnUiThread { renderStatus() }
        }
    }

    /**
     * Teleport home (M6 step 19): the null-landmark request, no
     * form and no lookup. Home is usually another region, so the
     * status says TELEPORTING HOME... while the event queue runs
     * (M6 step 20 — the arrival comes back over it) and adds the
     * fresh-login warning while it does not. A failed send (not
     * connected) says so at once.
     */
    private fun sendTeleportHome() {
        val sent = regionConnect?.teleportHome() ?: false
        if (!sent) {
            setTeleportStatus("NOT CONNECTED", true)
        } else if (regionConnect?.eventQueueRunning == true) {
            setTeleportStatus("TELEPORTING HOME...", false)
        } else {
            setTeleportStatus("TELEPORTING HOME... - LOG IN AGAIN AFTER THE MOVE", false)
        }
        runOnUiThread { renderStatus() }
    }

    /**
     * Opens the landmark picker (M6 step 21) from the
     * teleport view's LANDMARKS button — loop thread. The
     * page resets to the first and the picker's status
     * clears, so a stale result never reads as this visit's;
     * then the Landmarks folder's contents are fetched when
     * they are not loaded yet — the retry the inventory view
     * promised on open, for this one folder. The fetch runs
     * on the region scope, never the loop thread: while it
     * is in flight the picker lists nothing and draws
     * "LOADING...", and the merge lands the rows the frame
     * it returns (the pixels provider reads the live
     * inventory each frame). A folder the skeleton never
     * knew says "NO LANDMARKS FOLDER" at once — an empty
     * list would claim the wearer has no landmarks when the
     * shell simply does not know where they live. A failed
     * fetch says "COULD NOT LOAD" — re-opening the picker
     * retries. The failure status only lands when the picker
     * is still open: a fetch for a picker the wearer already
     * left never writes on the form's view.
     */
    private fun openLandmarkPicker() {
        landmarkOpen = true
        landmarkPage = 0
        landmarkStatus = ""
        landmarkStatusError = false
        val folder = inventory.folderByType(LANDMARKS_FOLDER_TYPE) ?: run {
            setTeleportStatus("NO LANDMARKS FOLDER", true)
            return
        }
        if (folder in inventory.state.loaded || landmarkLoading) return
        val rc = regionConnect ?: return
        landmarkLoading = true
        regionScope.launch {
            val contents = try {
                rc.fetchInventoryFolder(folder)
            } catch (_: Exception) {
                landmarkLoading = false
                if (landmarkOpen) setTeleportStatus("COULD NOT LOAD", true)
                return@launch
            }
            landmarkLoading = false
            if (contents != null) {
                inventory = inventory.withContents(contents)
            }
        }
    }

    /**
     * The sit toggle (M6 step 31) — loop thread. Standing
     * stages the SIT_ON_GROUND pulse, sitting stages
     * STAND_UP — one AgentUpdate each, through the region
     * connect (the base's one-pulse rule: the simulator
     * latches the transition on receipt, and a lost
     * unreliable packet means the sit did not happen, so a
     * tap while the pulse is in flight re-sends it). The pose
     * records only after the stage succeeds, so a failed
     * stage (not connected) never reads as sitting — and the
     * flat status line follows the pose through [sitLine].
     */
    private fun toggleSit() {
        val rc = regionConnect
        val sitting = sitState.pose != SitPose.STANDING
        val sent = if (sitting) rc?.standUp() ?: false else rc?.sitOnGround() ?: false
        if (!sent) {
            sitStatus = "NOT CONNECTED"
            sitStatusError = true
        } else {
            sitState = if (sitting) sitState.afterStandUp() else sitState.afterSitOnGround()
            sitStatus = if (sitting) "STANDING" else "SITTING ON THE GROUND"
            sitStatusError = false
        }
        runOnUiThread { renderStatus() }
    }

    /**
     * Sit on the last touched object (M6 step 31) — loop
     * thread. The request rides the region connect's
     * `requestSitOnObject` (a reliable AgentRequestSit
     * carrying the grabbed object's full id — the base's
     * rule). Nothing touched yet says TOUCH AN OBJECT FIRST
     * instead of sending; a failed send (not connected) says
     * so and leaves the target standing, so the wearer
     * retries from the same view. The pose records only
     * after the send succeeds.
     */
    private fun sitOnTouchedObject() {
        val target = sitState.touchedObjectId
        val localId = sitState.touchedObjectLocalId
        if (target == null || localId == null) {
            sitStatus = "TOUCH AN OBJECT FIRST"
            sitStatusError = true
            runOnUiThread { renderStatus() }
            return
        }
        val sent = regionConnect?.requestSitOnObject(target) ?: false
        if (!sent) {
            sitStatus = "NOT CONNECTED"
            sitStatusError = true
        } else {
            sitState = sitState.afterSitOnObject(target, localId)
            sitStatus = "SITTING ON OBJECT $localId"
            sitStatusError = false
        }
        runOnUiThread { renderStatus() }
    }

    /**
     * Teleports to a landmark (M6 step 21) — loop thread.
     * The request rides the region connect's
     * `teleportLandmark` (reliable TeleportLandmarkRequest
     * carrying the row's inventory item id — the base's
     * rule). A landmark is almost always another region, so
     * the status says TELEPORTING TO <name>... while the
     * event queue runs (M6 step 20 — the arrival comes back
     * over it) and adds the fresh-login warning while it
     * does not. A failed send (not connected) says so at
     * once and leaves the picker open on the same row, so
     * the wearer retries from it instead of losing it.
     */
    private fun sendTeleportLandmark(entry: LandmarkEntry) {
        val sent = regionConnect?.teleportLandmark(entry.itemId) ?: false
        if (!sent) {
            setTeleportStatus("NOT CONNECTED", true)
        } else if (regionConnect?.eventQueueRunning == true) {
            setTeleportStatus("TELEPORTING TO ${entry.label.uppercase()}...", false)
        } else {
            setTeleportStatus(
                "TELEPORTING TO ${entry.label.uppercase()} - LOG IN AGAIN AFTER THE MOVE",
                false,
            )
        }
        runOnUiThread { renderStatus() }
    }

    /**
     * Sends the IM draft (M6 step 4) — loop thread. The draft
     * parses to a send ([ImSend.parse]); a blank draft sends
     * nothing and says so on the view's status line; a send with
     * nowhere to go (not connected) says so too. A sent line is
     * logged at once in the peer's thread (the simulator does
     * not echo IMs back) and the draft clears — the wearer sees
     * the line in the thread, which is the confirmation. The
     * send itself rides the circuit's thread-safe `send` (atomic
     * sequence + channel), so the loop thread may call it; the
     * log write is one volatile swap, like the region scope's
     * own appends.
     */
    /**
     * Announce that we started typing (M6, step 78 —
     * docs/M6-TYPING-SEND.md) — loop thread. Called when
     * the VR keyboard opens on an IM or group composer:
     * the target comes from the field it opened on (the
     * open thread's peer, or the open session's ids) and
     * the start goes out through the region connect's
     * `sendTyping` / `sendSessionTyping` (dialog 41, the
     * literal text "typing" — the base's
     * `ViewerSession.sendTyping` shape). The new episode
     * is adopted only when the start went out — a start
     * that never reached the grid is not an episode, so a
     * later stop would be a stop for a start the peer
     * never saw. A restart's stop is best-effort (the
     * peer's 15-second expiry bounds a stop the grid never
     * heard); the new episode is adopted only when the
     * new start went out, else the episode ends.
     */
    private fun beginTyping() {
        val target: TypingTarget? = when (keyboardField) {
            LoginFormField.IM -> imPeer?.let { TypingTarget.OneToOne(it) }
            LoginFormField.GROUP -> {
                val sessionId = groupSessionId ?: return
                val groupId = groupLog.session(sessionId)?.groupId ?: return
                TypingTarget.Group(sessionId, groupId)
            }
            else -> return
        }
        val (next, action) = typingSend.begin(target, System.currentTimeMillis())
        when (action) {
            TypingSendAction.None -> typingSend = next
            is TypingSendAction.Start -> {
                if (sendTypingAction(action.target, true)) typingSend = next
            }
            is TypingSendAction.Restart -> {
                sendTypingAction(action.stopTarget, false)
                typingSend = if (sendTypingAction(action.startTarget, true)) next else VrTypingSend.EMPTY
            }
            is TypingSendAction.Stop -> Unit // begin never stops alone
        }
    }

    /** One typing notice out, start or stop, to its target — true when the send went out. */
    private fun sendTypingAction(target: TypingTarget, typing: Boolean): Boolean {
        val fromName = viewerSession?.avatarName ?: ""
        return when (target) {
            is TypingTarget.OneToOne ->
                regionConnect?.sendTyping(target.peerId, fromName, typing) ?: false
            is TypingTarget.Group ->
                regionConnect?.sendSessionTyping(target.sessionId, target.groupId, fromName, typing) ?: false
        }
    }

    /**
     * Announce that we stopped typing (M6, step 78 —
     * docs/M6-TYPING-SEND.md) — loop thread. Called
     * everywhere the VR keyboard closes: DONE on the
     * keyboard, the chat panel closing, Exit VR, a fresh
     * panel, entering the world. The stop goes out through
     * the region connect (dialog 42) and the episode ends
     * regardless of whether the send went out — the
     * episode is over locally the moment the keyboard
     * closes, and the peer's 15-second expiry bounds a
     * stale presence. A no-op when nothing is started.
     */
    private fun stopTyping() {
        val (next, action) = typingSend.end()
        if (action is TypingSendAction.Stop) sendTypingAction(action.target, false)
        typingSend = next
    }

    /**
     * Refresh a live typing episode (M6, step 92 —
     * docs/M6-TYPING-RESEND.md) — loop thread, once per
     * frame iteration through the frame loop's
     * `onFrameTick` hook beside the record-request tick.
     * A start is out and its interval elapsed, so the
     * peer's 15-second expiry would clear the presence
     * mid-episode: the same dialog-41 start goes out
     * again to the same target, and the episode's clock
     * refreshes only when the re-send went out — a failed
     * re-send stays due, and the next tick retries it (a
     * send with nowhere to go returns false at once, so
     * the retry costs no packet). Nothing started, or
     * nothing due, sends nothing.
     */
    private fun onTypingResendTick(nowMs: Long = System.currentTimeMillis()) {
        val episode = typingSend
        if (!episode.resendDue(nowMs)) return
        val target = episode.target ?: return
        if (sendTypingAction(target, true)) typingSend = episode.withResent(nowMs)
    }

    private fun sendImDraft() {
        val peer = imPeer ?: return
        val thread = imLog.thread(peer) ?: return
        val send = ImSend.parse(peer, thread.peerName, imDraft)
        if (send == null) {
            imStatus = "NOTHING TO SEND"
            imStatusError = false
            return
        }
        val sent = regionConnect?.sendInstantMessage(
            send.toId, send.text, viewerSession?.avatarName ?: "",
        ) ?: false
        if (!sent) {
            imStatus = "NOT CONNECTED"
            imStatusError = true
            return
        }
        imLog = imLog.appendOwn(send.toId, send.toName, send.text, viewerSession?.avatarName ?: "")
        imDraft = ""
        imCursor = 0
        imStatus = ""
        imStatusError = false
    }

    /**
     * Opens one resident's profile (M6 step 46) — loop thread.
     * The view opens at once (the panel shows "LOADING..." while
     * the first request is in flight); a cached profile opens
     * WITH a fresh request (M6 step 85,
     * docs/M6-PROFILE-REFRESH.md) — an about text or a partner
     * changed after the first open shows the old record until
     * the refresh lands, and the old record stays visible
     * while the refresh is in flight, so the wearer never
     * loses what they were reading to a spinner — and a failed
     * profile retries on reopen, or from the view's RETRY
     * button when it has no record (M6 step 93,
     * docs/M6-PROFILE-RETRY.md) — the loading mark clears the
     * old failure either way — or from the view's REFRESH
     * button when it has a record and is a peer's (M6 step
     * 94, docs/M6-PROFILE-MANUAL-REFRESH.md). A request with nowhere to go (not
     * connected) marks the profile failed and says so on the
     * view's status line, so a dead request never reads as a
     * profile still coming; a failed refresh keeps the cached
     * record on the panel, with the status line naming the
     * miss. The send itself rides the circuit's thread-safe
     * `send`, so the loop thread may call it; the cache write
     * is one volatile swap, like the region scope's own merges.
     */
    private fun openProfile(peerId: UUID) {
        profilePeer = peerId
        profileOpen = true
        profileStatus = ""
        profileStatusError = false
        // M6 step 97 — a profile always opens on the profile
        // tab, even when the view was already open for
        // another peer.
        profileShowFirstLife = false
        refreshProfile()
    }

    /**
     * Re-asks the grid for the open profile (M6 profile view,
     * steps 46 + 85 + 93 + 94 — docs/M6-PROFILE.md,
     * docs/M6-PROFILE-REFRESH.md, docs/M6-PROFILE-RETRY.md,
     * docs/M6-PROFILE-MANUAL-REFRESH.md) —
     * loop thread. The same plain `requestProfile` (Low 169,
     * reliable) the first open sends, so the reply replaces
     * the cached record when it lands. Step 85 rides it on
     * reopen (a cached profile re-asks when the wearer opens
     * it again); step 93 rides it on the RETRY button while
     * the profile is open with no record — a timed-out or
     * refused first request retries without closing and
     * re-tapping, and a failed first request retries from the
     * same button. Step 94 rides it on the REFRESH button
     * while a peer's profile is open with a record — an about
     * text or a partner changed after the first open shows at
     * once without closing and re-tapping, and a failed
     * refresh retries from the same button. The status line says "REFRESHING..." while
     * a record is already on show, and "LOADING..." on a
     * first request — the wearer can tell a refresh from a
     * first load. A request with nowhere to go (not connected)
     * marks the entry failed and says "NOT CONNECTED" on the
     * status line, as before — a failed refresh keeps the
     * cached record on the panel, with the status line naming
     * the miss. The send itself rides the circuit's
     * thread-safe `send`, so the loop thread may call it; the
     * cache write is one volatile swap, like the region
     * scope's own merges. Nothing here guards on an
     * in-flight request: the caller does — the RETRY and
     * REFRESH dispatches ignore a tap while loading, and the
     * reopen path re-asks by design.
     */
    private fun refreshProfile() {
        val peerId = profilePeer ?: return
        // Step 85 — the refresh: a cached profile re-asks on
        // reopen (markLoading keeps the entry, so the panel
        // shows the old record while the refresh is in
        // flight); the status line says REFRESHING... instead
        // of LOADING... while a record is already on show.
        val hadEntry = profiles.entryFor(peerId) != null
        profiles = profiles.markLoading(peerId)
        // Step 96 — the picture: a re-ask retries a failed
        // picture fetch, so a picture that failed once is not
        // NO PICTURE for the rest of the login — the failure
        // clears for the entry's current image id (a re-baked
        // picture is a new id, and the old failure never
        // applied to it). The picture itself, when one stands,
        // is untouched: a re-ask never drops what the wearer
        // already saw. The first-life picture (M6 step 97)
        // clears the same way, on its own id.
        profiles.entryFor(peerId)?.imageId?.takeIf { it != UUID(0, 0) }?.let {
            profilePictures = profilePictures.clearFailed(it)
        }
        profiles.entryFor(peerId)?.flImageId?.takeIf { it != UUID(0, 0) }?.let {
            profilePictures = profilePictures.clearFailed(it)
        }
        profileStatus = if (hadEntry) RECORD_STATUS_REFRESHING else RECORD_STATUS_LOADING
        profileStatusError = false
        if (regionConnect?.requestProfile(peerId) != true) {
            profiles = profiles.markFailed(peerId)
            profileStatus = "NOT CONNECTED"
            profileStatusError = true
        } else {
            // Step 91 — the timeout: the request went out, so
            // the frame loop's tick can age it out when the
            // reply never comes; a request with nowhere to go
            // sets no timestamp, its "NOT CONNECTED" never
            // times out.
            profileRequestedAtMs = System.currentTimeMillis()
        }
    }

    /**
     * Opens the object inspector for [objectId] (M6 object
     * inspector, step 81 — docs/M6-OBJECT-INSPECT.md) — loop
     * thread. The view opens at once (the panel shows
     * "LOADING..." while the first request is in flight); a
     * cached entry opens WITH a fresh request (M6 step 84,
     * docs/M6-OBJECT-INSPECT-REFRESH.md) — a sale or a perm
     * change after the first inspect shows the old record
     * until the refresh lands, and the old record stays
     * visible while the refresh is in flight, so the wearer
     * never loses what they were reading to a spinner — and
     * a failed entry retries on reopen (the loading mark
     * clears the old failure). A request with nowhere to go
     * (not connected) marks the entry failed and says so on
     * the view's status line, so a dead request never reads
     * as properties still coming; a failed refresh keeps the
     * cached record on the panel, with the status line
     * naming the miss. The tap happened with no panel up, so the view summons the
     * panel when it is down (the dialog's discipline — the
     * flag remembers it summoned it, so closing the inspector
     * hides the panel again). The send itself rides the
     * circuit's thread-safe `send`, so the loop thread may call
     * it; the cache write is one volatile swap, like the region
     * scope's own merges.
     */
    private fun openObjectInspect(objectId: UUID) {
        inspectObjectId = objectId
        inspectOpen = true
        inspectStatus = ""
        inspectStatusError = false
        // M6 step 95 — a new object is a new arm: the buy
        // arm never carries a pending confirm into another
        // object's inspector.
        buyArm = buyArm.disarm()
        // M6 step 109 — a new object is a new pay view: the
        // pay view never carries a selection or a draft into
        // another object's inspector.
        closePayObjectView()
        if (panelController?.visible != true) {
            inspectOpenedPanel = true
            panelController?.show()
        }
        refreshObjectInspect()
    }

    /**
     * Re-asks the grid for the open inspector's object
     * properties (M6 object inspector, steps 84 + 89 —
     * docs/M6-OBJECT-INSPECT-REFRESH.md,
     * docs/M6-OBJECT-INSPECT-MANUAL-REFRESH.md) — loop
     * thread. The same plain `requestObjectProperties`
     * (Medium 5, reliable, request flags 0) the first inspect
     * sends, so the reply replaces the cached record when it
     * lands. Step 84 rides it on reopen (a cached entry
     * re-asks when the wearer taps the object again); step 89
     * rides it on the REFRESH button while the inspector is
     * open — a sale or a perm change after the first inspect
     * shows at once without closing and re-tapping, and a
     * failed first inspect retries from the same button. The
     * status line says "REFRESHING..." while a record is
     * already on show, and "LOADING..." on a first inspect —
     * the wearer can tell a refresh from a first load. A
     * request with nowhere to go (not connected) marks the
     * entry failed and says "NOT CONNECTED" on the status
     * line, as before — a failed refresh keeps the cached
     * record on the panel, with the status line naming the
     * miss. The pay price rides the same request (M6 step
     * 109 — docs/M6-OBJECT-PAY.md): a refresh re-asks it
     * alongside the properties, so the PAY band button shows
     * (or hides) with the record. The send itself rides the circuit's thread-safe
     * `send`, so the loop thread may call it; the cache write
     * is one volatile swap, like the region scope's own
     * merges. Nothing here guards on an in-flight request:
     * the caller does — the REFRESH dispatch ignores a tap
     * while loading, and the reopen path re-asks by design.
     */
    private fun refreshObjectInspect() {
        val objectId = inspectObjectId ?: return
        // Step 84 — the refresh: a cached entry re-asks on
        // reopen (markLoading keeps the entry, so the panel
        // shows the old record while the refresh is in
        // flight); the status line says REFRESHING... instead
        // of LOADING... while a record is already on show.
        val hadEntry = objectInspect.entryFor(objectId) != null
        objectInspect = objectInspect.markLoading(objectId)
        inspectStatus = if (hadEntry) RECORD_STATUS_REFRESHING else RECORD_STATUS_LOADING
        inspectStatusError = false
        if (regionConnect?.requestObjectProperties(objectId) != true) {
            objectInspect = objectInspect.markFailed(objectId)
            inspectStatus = "NOT CONNECTED"
            inspectStatusError = true
        } else {
            // Step 91 — the timeout, the profile's rule: the
            // request went out, so the frame loop's tick can
            // age it out when the reply never comes.
            inspectRequestedAtMs = System.currentTimeMillis()
            // M6 step 109 — the pay price rides the refresh:
            // the same request the first inspect sends, so a
            // re-inspect re-asks the price too and the PAY
            // band button shows (or hides) with the record.
            // A pay-price request that goes nowhere is
            // harmless — the price simply stays uncached and
            // PAY stays hidden.
            regionConnect?.requestObjectPayPrice(objectId)
        }
    }

    /**
     * Time out a record request whose reply never came (M6 step
     * 91 — docs/M6-RECORD-TIMEOUT.md) — loop thread, called once
     * per frame iteration by the frame loop's tick. Each open
     * view whose status still reads a loading narration past the
     * window names the miss — "NO ANSWER", an error — and its
     * entry is marked failed, the "NOT CONNECTED" failure idiom,
     * so the panel's body reads COULD NOT LOAD beside it and a
     * reopen retries. A view whose status is anything else — a
     * save confirmation, an instruction, an error, or a blank
     * line — is untouched, and a request still inside its window
     * keeps narrating; the tick fires once, because after it the
     * status is no longer a loading narration. The edit arms'
     * re-ask never sets a timestamp (it never narrates), so it
     * can never time out a save confirmation.
     */
    private fun onRecordRequestTick() {
        val nowMs = System.currentTimeMillis()
        if (profileOpen) {
            val (text, error) = recordStatusAfterTimeout(
                profileStatus, profileStatusError, profileRequestedAtMs, nowMs,
            )
            if (text != profileStatus || error != profileStatusError) {
                profileStatus = text
                profileStatusError = error
                profileRequestedAtMs = 0
                profilePeer?.let { profiles = profiles.markFailed(it) }
            }
        }
        if (inspectOpen) {
            val (text, error) = recordStatusAfterTimeout(
                inspectStatus, inspectStatusError, inspectRequestedAtMs, nowMs,
            )
            if (text != inspectStatus || error != inspectStatusError) {
                inspectStatus = text
                inspectStatusError = error
                inspectRequestedAtMs = 0
                inspectObjectId?.let { objectInspect = objectInspect.markFailed(it) }
            }
        }
    }

    /**
     * Applies the manual balance refresh's timeout on the frame
     * tick (M6 step 106 — docs/M6-BALANCE-REFRESH.md) — loop
     * thread, riding the frame loop beside
     * `onRecordRequestTick` (the profile/inspector timeout's
     * own tick). A refresh whose reply never lands ages out
     * past 30 s with "NO ANSWER" on the chat view's status
     * line, and the clock clears so the wearer retries. The
     * tick runs whether the chat view is up or not — closing
     * the panel does not cancel the grid's request, and the
     * narration stands across close, so a refresh out when
     * the wearer closes still resolves instead of sticking
     * the clock. A reply landing late still clears the line
     * through the listener (the aged-out narration is the
     * same request's narration).
     */
    private fun onBalanceRefreshTick() {
        val (text, error) = balanceRefreshStatusAfterTimeout(
            chatStatus, chatStatusError, balanceRequestedAtMs, System.currentTimeMillis(),
        )
        if (text != chatStatus || error != chatStatusError) {
            chatStatus = text
            chatStatusError = error
            balanceRequestedAtMs = 0
        }
    }

    /**
     * Applies the friend-add search on the frame tick (M6
     * step 104 — docs/M6-FRIEND-ADD-BY-NAME.md) — loop
     * thread, riding the frame loop beside
     * `onRecordRequestTick` (the profile/inspector timeout's
     * own tick). The region scope stashes the resolved reply
     * when it lands; this tick picks it up on the next
     * frame and applies it — a match offers at once, no
     * match refuses with "NO MATCH FOR <name>" — then a
     * search that outlives its fifteen seconds ages out with
     * "NO ANSWER" and the pending search clears, so the
     * wearer retries. A reply stashed while the friends
     * list was open applies even though the tick runs a
     * frame later; closing the list clears the stash, so a
     * late reply for a closed list never offers.
     */
    private fun onFriendAddTick() {
        val reply = friendAddReply
        if (reply != null) {
            friendAddReply = null
            val match = reply.matchId
            if (match == null) {
                friendListStatus = "NO MATCH FOR ${reply.name}"
                friendListStatusError = true
            } else {
                offerFriendshipToId(match)
            }
            return
        }
        val pending = friendAddSearch
        if (pending != null && friendAddTimedOut(pending, System.currentTimeMillis())) {
            friendAddSearch = null
            friendListStatus = FRIEND_ADD_STATUS_NO_ANSWER
            friendListStatusError = true
        }
    }

    /**
     * Applies the group-search reply and ages the search
     * out (M6 step 117 — docs/M6-GROUP-SEARCH.md) — loop
     * thread, on the frame tick, the same shape as
     * onFriendAddTick: the region scope stashes the
     * resolved reply when it lands; this tick picks it up
     * on the next frame and applies it — the results replace
     * the rows at once, in the grid's order, and the view
     * says "NO GROUPS FOUND" when the grid answered with
     * none — then a search that outlives its fifteen
     * seconds ages out with "NO ANSWER" and the pending
     * search clears, so the wearer retries. A reply stashed
     * while the search view was open applies even though
     * the tick runs a frame later; closing the view clears
     * the stash, so a late reply for a closed view never
     * replaces the rows. The reply's query id is matched to
     * the pending search first: a reply for a search that
     * already timed out or closed is dropped, never applied.
     */
    private fun onGroupSearchTick() {
        val reply = groupSearchReply
        if (reply != null) {
            groupSearchReply = null
            val pending = groupSearchSearch
            if (pending != null && reply.queryId == pending.queryId) {
                groupSearchSearch = null
                groupSearchResults = reply.results
                groupSearchPage = 0
                groupSearchJoin = groupSearchJoin.clearPending()
                groupSearchStatus = if (reply.results.isEmpty()) "NO GROUPS FOUND" else ""
                groupSearchStatusError = false
            }
            return
        }
        val pending = groupSearchSearch
        if (pending != null && groupSearchTimedOut(pending, System.currentTimeMillis())) {
            groupSearchSearch = null
            groupSearchStatus = GROUP_SEARCH_STATUS_NO_ANSWER
            groupSearchStatusError = true
        }
    }

    /**
     * Applies the event-search reply and ages the search
     * out (M6 step 118 — docs/M6-EVENT-SEARCH.md) — loop
     * thread, on the frame tick, the same shape as
     * onGroupSearchTick: the region scope stashes the
     * resolved reply when it lands; this tick picks it up
     * on the next frame and applies it — the results replace
     * the rows at once, in the grid's order, and the view
     * says "NO EVENTS FOUND" when the grid answered with
     * none — then a search that outlives its fifteen
     * seconds ages out with "NO ANSWER" and the pending
     * search clears, so the wearer retries. A reply stashed
     * while the search view was open applies even though
     * the tick runs a frame later; closing the view clears
     * the stash, so a late reply for a closed view never
     * replaces the rows. The reply's query id is matched to
     * the pending search first: a reply for a search that
     * already timed out or closed is dropped, never applied.
     * A new reply also drops an open detail whose event
     * left the answer, so the view falls back to the list.
     */
    private fun onEventSearchTick() {
        val reply = eventSearchReply
        if (reply != null) {
            eventSearchReply = null
            val pending = eventSearchSearch
            if (pending != null && reply.queryId == pending.queryId) {
                eventSearchSearch = null
                eventSearchResults = reply.results
                eventSearchPage = 0
                val detailId = eventSearchDetailId
                if (detailId != null && reply.results.none { it.eventId == detailId }) {
                    eventSearchDetailId = null
                }
                eventSearchStatus = if (reply.results.isEmpty()) "NO EVENTS FOUND" else ""
                eventSearchStatusError = false
            }
            return
        }
        val pending = eventSearchSearch
        if (pending != null && eventSearchTimedOut(pending, System.currentTimeMillis())) {
            eventSearchSearch = null
            eventSearchStatus = EVENT_SEARCH_STATUS_NO_ANSWER
            eventSearchStatusError = true
        }
    }

    /**
     * Applies the places-directory reply the region scope
     * stashed, or ages the pending search out (M6, step 119
     * — docs/M6-PLACE-SEARCH.md) — loop thread, on the frame
     * tick after [onEventSearchTick]. The reply's query id
     * is matched to the pending search first: a reply for a
     * search that already timed out or closed is dropped,
     * never applied. A new reply also drops an open detail
     * whose place left the answer, so the view falls back
     * to the list.
     */
    private fun onPlaceSearchTick() {
        val reply = placeSearchReply
        if (reply != null) {
            placeSearchReply = null
            val pending = placeSearchSearch
            if (pending != null && reply.queryId == pending.queryId) {
                placeSearchSearch = null
                placeSearchResults = reply.results
                placeSearchPage = 0
                val detailId = placeSearchDetailId
                if (detailId != null && reply.results.none { it.parcelId == detailId }) {
                    placeSearchDetailId = null
                }
                placeSearchStatus = if (reply.results.isEmpty()) "NO PLACES FOUND" else ""
                placeSearchStatusError = false
            }
            return
        }
        val pending = placeSearchSearch
        if (pending != null && placeSearchTimedOut(pending, System.currentTimeMillis())) {
            placeSearchSearch = null
            placeSearchStatus = PLACE_SEARCH_STATUS_NO_ANSWER
            placeSearchStatusError = true
        }
    }

    /**
     * Applies the parcel-info reply the region scope stashed,
     * or ages the pending ask out (M6, step 120 —
     * docs/M6-PLACE-TELEPORT.md) — loop thread, on the frame
     * tick after [onPlaceSearchTick]. The reply's parcel id is
     * matched to the pending ask first: a reply for an ask that
     * already timed out or closed is dropped, never teleported
     * on. A matching reply turns its global position into a
     * region handle + local position and sends the teleport
     * through the step-19 `teleportTo` — its start / progress /
     * failure / arrival narrate through `setTeleportStatus`,
     * which routes to the place view while it is open. A
     * reply with no usable position refuses "NO POSITION" and
     * sends nothing; a send with nowhere to go says "NOT
     * CONNECTED".
     */
    private fun onPlaceTeleportTick() {
        val reply = placeParcelInfoReply
        if (reply != null) {
            placeParcelInfoReply = null
            val pending = placeTeleportFetch
            if (pending != null && reply.parcelId == pending.parcelId) {
                placeTeleportFetch = null
                val target = placeTeleportTarget(reply.globalX, reply.globalY, reply.globalZ)
                if (target == null) {
                    placeSearchStatus = PLACE_TELEPORT_STATUS_NO_POSITION
                    placeSearchStatusError = true
                    return
                }
                val sent = regionConnect?.teleportTo(target.regionHandle, target.x, target.y, target.z) ?: false
                if (!sent) {
                    placeSearchStatus = "NOT CONNECTED"
                    placeSearchStatusError = true
                } else {
                    setTeleportStatus("TELEPORTING...", false)
                }
            }
            return
        }
        val pending = placeTeleportFetch
        if (pending != null && placeTeleportTimedOut(pending, System.currentTimeMillis())) {
            placeTeleportFetch = null
            placeSearchStatus = PLACE_TELEPORT_STATUS_NO_ANSWER
            placeSearchStatusError = true
        }
    }

    /**
     * Closes the object inspector (M6 step 81) — loop thread.
     * The panel hides with it when the inspector summoned it;
     * when the inspector opened over a panel that was already
     * up (the chat view underneath), the panel stays, showing
     * the view underneath. The cache stands: the wearer opens
     * the same object again from its next tap with a fresh
     * request (M6 step 84 — the refresh re-asks on reopen).
     */
    private fun closeInspectPanel() {
        inspectOpen = false
        inspectObjectId = null
        inspectStatus = ""
        // M6 step 95 — the buy arm goes with the view.
        buyArm = buyArm.disarm()
        // M6 step 109 — the pay view goes with the view: it
        // is the inspector's sub-view, so closing the
        // inspector closes it and clears its selection and
        // draft.
        closePayObjectView()
        // Step 91 — the timeout's clock goes with the view.
        inspectRequestedAtMs = 0
        if (inspectOpenedPanel) {
            inspectOpenedPanel = false
            panelController?.hide()
        }
    }

    /**
     * Buys the open inspector's object (M6 object buy, step
     * 95 — docs/M6-OBJECT-BUY.md) — loop thread. The BUY
     * button is a two-tap arm (the delete / remove / leave
     * arms' shape): the first tap arms it and says "BUY L$
     * N — TAP AGAIN" on the view's status line, the second
     * tap validates and sends. A purchase already in flight
     * refuses with "BUY IN FLIGHT" (one buy at a time — the
     * confirmation match needs it; a gift in flight does not
     * block a buy — the two matches key on different types).
     * The validation is the trunk's PaymentValidator on the
     * listing's price: a refused purchase stays armed, so
     * the wearer re-taps after the balance lands instead of
     * starting over. The local id is the current region's:
     * it resolves fresh from the live world snapshot by the
     * object's full id at send time — a tap's local id goes
     * stale on a region crossing — and a snapshot that no
     * longer carries the object refuses "OBJECT GONE",
     * sending nothing. A sent purchase records the pending
     * buy (object + owner + price + name — the confirmation
     * match), disarms, and says "BUYING L$ N..." — the
     * confirmation itself arrives asynchronously on the
     * MoneyBalanceReply and rewrites the status (and the
     * flat line) from the onMoneyBalance listener. A send
     * with nowhere to go (not connected) stays armed too.
     * The send itself rides the circuit's thread-safe
     * `send`, so the loop thread may call it.
     */
    private fun buyFromInspect(objectId: UUID, entry: ObjectInspectEntry) {
        if (pendingBuy != null) {
            inspectStatus = "BUY IN FLIGHT"
            inspectStatusError = true
            return
        }
        val (arm, tap) = buyArm.tap(objectId, entry.salePrice)
        buyArm = arm
        when (tap) {
            ObjectBuyTap.NotArmed -> return
            is ObjectBuyTap.FirstTap -> {
                inspectStatus = "BUY L$ ${tap.price} — TAP AGAIN"
                inspectStatusError = false
            }
            is ObjectBuyTap.Confirm -> {
                val result = validateBuy(entry, balance.balance, viewerSession?.agentUuid)
                val refusal = buyRefusal(result)
                if (refusal != null) {
                    inspectStatus = refusal
                    inspectStatusError = true
                    return
                }
                val localId = viewerSession?.snapshotProvider?.snapshot()?.objects
                    ?.firstOrNull { it.fullId == objectId }?.localId
                if (localId == null) {
                    inspectStatus = "OBJECT GONE"
                    inspectStatusError = true
                    return
                }
                val sent = regionConnect?.buyObject(
                    localId, entry.saleType, tap.price,
                    groupId = activeGroup.activeId ?: UUID(0, 0),
                    categoryId = inventory.rootId ?: UUID(0, 0),
                ) ?: false
                if (!sent) {
                    inspectStatus = "NOT CONNECTED"
                    inspectStatusError = true
                    return
                }
                pendingBuy = PendingBuy(objectId, entry.ownerId, tap.price, entry.name)
                buyArm = buyArm.disarm()
                inspectStatus = "BUYING L$ ${tap.price}..."
                inspectStatusError = false
            }
        }
    }

    /**
     * Opens the pay view for the open inspector's object (M6
     * object pay, step 109 — docs/M6-OBJECT-PAY.md) — loop
     * thread. The inspector stays open underneath (the view
     * is a sub-view of the inspector, like the notices view
     * is of the membership detail): BACK on the pay view
     * returns to the inspector. The custom draft is prefilled
     * with the price's suggested custom amount — the default
     * price, when positive, the official viewer's rule — so
     * the wearer sees the amount the object's owner set
     * before typing over it.
     */
    private fun openPayObjectView(entry: ObjectInspectEntry, payPrice: ObjectPayPrice) {
        payObjectSelected = null
        payObjectDraft = payPrice.suggestedCustomAmount?.toString() ?: ""
        payObjectCursor = payObjectDraft.length
        payObjectStatus = ""
        payObjectStatusError = false
        payObjectOpen = true
    }

    /**
     * Closes the pay view (M6 object pay, step 109) — loop
     * thread. The inspector stays open underneath; the
     * selection, the draft and the status clear with the
     * view, so reopening starts from the price's suggestion
     * again.
     */
    private fun closePayObjectView() {
        payObjectOpen = false
        payObjectSelected = null
        payObjectDraft = ""
        payObjectCursor = 0
        payObjectStatus = ""
        payObjectStatusError = false
    }

    /**
     * Pays the open inspector's object (M6 object pay, step
     * 109 — docs/M6-OBJECT-PAY.md) — loop thread. The SEND
     * tap of the pay view: the amount is the selected preset,
     * or the typed custom draft. A payment already in flight
     * refuses with "PAYMENT IN FLIGHT" (one object payment
     * at a time — the confirmation match needs it; a gift or
     * a buy in flight does not block an object payment —
     * the matches key on different types). The validation is
     * the trunk's PaymentValidator on the amount, with the
     * pay price's rules: a refused payment stays open, so
     * the wearer re-taps after the balance lands instead of
     * starting over. A sent payment records the pending
     * object payment and closes the pay view back to the
     * inspector — the confirmation lands on the inspector's
     * status line (the buy's idiom), so the wearer sees it
     * beside the object.
     */
    private fun payFromInspectObject() {
        val objectId = inspectObjectId ?: return
        val entry = objectInspect.entryFor(objectId) ?: return
        val payPrice = objectInspect.payPriceFor(objectId) ?: return
        if (pendingObjectPayment != null) {
            payObjectStatus = "PAYMENT IN FLIGHT"
            payObjectStatusError = true
            return
        }
        val amount = objectPayAmountToSend(payObjectSelected, payObjectDraft)
        val result = validateObjectPay(
            amount = amount,
            rawInputEmpty = payObjectSelected == null && payObjectDraft.isBlank(),
            balance = balance.balance,
            objectId = objectId,
            selfId = viewerSession?.agentUuid,
            payPrice = payPrice,
            usingCustomInput = payObjectSelected == null,
        )
        val refusal = objectPayRefusal(result)
        if (refusal != null) {
            payObjectStatus = refusal
            payObjectStatusError = true
            return
        }
        val valid = (result as PaymentValidationResult.Valid).amount
        val sent = regionConnect?.payObject(objectId, valid, entry.name) ?: false
        if (!sent) {
            payObjectStatus = "NOT CONNECTED"
            payObjectStatusError = true
            return
        }
        pendingObjectPayment = PendingObjectPayment(objectId, valid, entry.name)
        closePayObjectView()
        inspectStatus = "PAYING L$ $valid..."
        inspectStatusError = false
    }

    /**
     * Ask the dataserver for one group's name (M6
     * group-profile lookup, step 52 —
     * docs/M6-GROUP-PROFILE.md) — loop thread or region
     * scope. A group already named, or already asked for, is
     * never re-asked: the cache's [VrGroupProfiles
     * .needsRequest] is the dedup, so an invitation arriving,
     * the invite list opening, and the detail opening all
     * call this and only the first one sends. The send
     * itself rides the circuit's thread-safe `send`, so the
     * loop thread may call it; the cache write is one
     * volatile swap, like the region scope's own merges. A
     * send with nowhere to go (not connected) un-marks the
     * group, so opening the view again retries it — a
     * request that never went out never reads as a profile
     * still coming.
     */
    private fun requestGroupProfileFor(groupId: UUID) {
        if (!groupProfiles.needsRequest(groupId)) return
        groupProfiles = groupProfiles.withRequested(groupId)
        if (regionConnect?.requestGroupProfile(groupId) != true) {
            groupProfiles = groupProfiles.withRequestFailed(groupId)
        }
    }

    /**
     * Opens the notices view for one group (M6, step 57 —
     * docs/M6-GROUP-NOTICES.md) — loop thread. The
     * membership view stays open underneath (the view is a
     * sub-view of the detail, like the membership view over
     * the group view), and the list is asked for when the
     * group has none: a group with a list opens straight
     * onto it, so re-opening never re-asks. A send with
     * nowhere to go (not connected) un-marks the group and
     * says so on the view's status line, so opening the view
     * again retries it — a request that never went out never
     * reads as a list still coming.
     */
    private fun openGroupNotices(entry: MembershipEntry) {
        noticesGroupId = entry.id
        noticesNoticeId = null
        noticesPage = 0
        noticesStatus = ""
        noticesStatusError = false
        groupNoticesOpen = true
        requestGroupNoticesFor(entry.id)
    }

    /**
     * Asks for one group's notice list (M6, step 57) — loop
     * thread or region scope. A group with a list, or with a
     * request already out, is never re-asked: the
     * [noticesListsRequested] set is the dedup. The send
     * itself rides the circuit's thread-safe `send`, so the
     * loop thread may call it. A send with nowhere to go
     * (not connected) un-marks the group and says so on the
     * view's status line, so opening the view again retries
     * it. [force] (M6, step 61) re-asks even for a group
     * with a list: after the wearer sends a notice, the
     * list is re-fetched so the new notice joins it from
     * the grid's reply (the inventory give's rule — only
     * the grid knows the new id).
     */
    private fun requestGroupNoticesFor(groupId: UUID, force: Boolean = false) {
        if (!force && (groupNotices.hasList(groupId) || groupId in noticesListsRequested)) return
        noticesListsRequested = noticesListsRequested + groupId
        if (regionConnect?.requestGroupNotices(groupId) != true) {
            noticesListsRequested = noticesListsRequested - groupId
            noticesStatus = "COULD NOT LOAD"
            noticesStatusError = true
        }
    }

    /**
     * Opens the group-members view for one group (M6, step
     * 66 — docs/M6-GROUP-MEMBERS.md) — loop thread. The
     * membership view stays open underneath (the view is a
     * sub-view of the detail, like the notices view over the
     * detail), and the list is asked for when the group has
     * none: a group with a list opens straight onto it, so
     * re-opening never re-asks. A send with nowhere to go
     * (not connected) un-marks the group and says so on the
     * view's status line, so opening the view again retries
     * it — a request that never went out never reads as a
     * list still coming.
     */
    private fun openGroupMembers(entry: MembershipEntry) {
        membersGroupId = entry.id
        membersMemberId = null
        membersPage = 0
        membersStatus = ""
        membersStatusError = false
        groupMembersOpen = true
        requestGroupMembersFor(entry.id)
    }

    /**
     * Asks for one group's member list (M6, step 66 — the
     * UDP path; M6, step 68 — the capability path,
     * docs/M6-GROUP-MEMBER-DATA.md) — loop thread or region
     * scope. A group with a list, or with a request already
     * out, is never re-asked: the [membersListsRequested]
     * set is the dedup. When the region offers the
     * GroupMemberData capability the list comes back over
     * one LLSD POST ([RegionConnect.fetchGroupMembersViaCaps],
     * launched on the region scope like the inventory
     * fetches) — the whole list, no 255 cap — and the
     * answer joins the store straight from the fetch; when
     * it offers none, the UDP GroupMembersRequest goes out
     * instead and the reply lands through the listener. The
     * send itself rides the circuit's thread-safe `send`, so
     * the loop thread may call it. Either way a failed ask
     * un-marks the group and says so on the view's status
     * line, so opening the view again retries it — a
     * request that never went out never reads as a list
     * still coming.
     */
    private fun requestGroupMembersFor(groupId: UUID) {
        if (groupMembers.hasList(groupId) || groupId in membersListsRequested) return
        membersListsRequested = membersListsRequested + groupId
        val rc = regionConnect
        if (rc?.groupMemberDataCapability != null) {
            // The fetch never throws except on cancellation
            // (a failed POST is a null), so no catch rides
            // here — catching Exception would swallow the
            // scope's own cancellation.
            regionScope.launch {
                val result = rc.fetchGroupMembersViaCaps(groupId)
                if (result != null) {
                    groupMembers = groupMembers.withMembers(result.groupId, result.members, result.memberCount)
                } else {
                    membersListsRequested = membersListsRequested - groupId
                    membersStatus = "COULD NOT LOAD"
                    membersStatusError = true
                }
            }
            return
        }
        if (rc?.requestGroupMembers(groupId) != true) {
            membersListsRequested = membersListsRequested - groupId
            membersStatus = "COULD NOT LOAD"
            membersStatusError = true
        }
    }

    /**
     * Opens the roles view for one group (M6, step 70 —
     * docs/M6-GROUP-ROLES.md) — loop thread, from the
     * membership detail's ROLES button. The membership view
     * stays open underneath (its detail is what the roles
     * view backs onto), and the list is asked for when the
     * group has none: a group with a list opens straight
     * onto it, so re-opening never re-asks. A send with
     * nowhere to go (not connected) un-marks the group and
     * says so on the view's status line, so opening the view
     * again retries it — a request that never went out never
     * reads as a list still coming.
     */
    private fun openGroupRoles(entry: MembershipEntry) {
        rolesGroupId = entry.id
        rolesRoleId = null
        roleDelete = roleDelete.disarm()
        roleRenameDraft = ""
        roleRenameCursor = 0
        roleRenameRoleId = null
        roleDescriptionDraft = ""
        roleDescriptionCursor = 0
        roleDescriptionRoleId = null
        roleTitleDraft = ""
        roleTitleCursor = 0
        roleTitleRoleId = null
        roleCreateOpen = false
        roleCreatePickOpen = false
        roleCreateName = ""
        roleCreateCursor = 0
        roleCreatePowers = RoleCreatePowers.EMPTY
        roleCreatePage = 0
        rolesPowersOpen = false
        rolesPowersPage = 0
        rolesPowersEditOpen = false
        rolesPowersEditPage = 0
        rolePowersDraft = RolePowersDraft.EMPTY
        rolePowersDraftRoleId = null
        rolesPage = 0
        rolesStatus = ""
        rolesStatusError = false
        groupRolesOpen = true
        requestGroupRolesFor(entry.id)
    }

    /**
     * Asks for one group's role list (M6, step 70) — loop
     * thread or region scope. A group with a list, or with a
     * request already out, is never re-asked: the
     * [rolesListsRequested] set is the dedup. The UDP
     * GroupRoleDataRequest goes out and the reply lands
     * through the listener — there is no capability path
     * for roles. A failed ask un-marks the group and says so
     * on the view's status line, so opening the view again
     * retries it — a request that never went out never reads
     * as a list still coming.
     */
    private fun requestGroupRolesFor(groupId: UUID) {
        if (groupRoles.hasList(groupId) || groupId in rolesListsRequested) return
        rolesListsRequested = rolesListsRequested + groupId
        if (regionConnect?.requestGroupRoles(groupId) != true) {
            rolesListsRequested = rolesListsRequested - groupId
            rolesStatus = "COULD NOT LOAD"
            rolesStatusError = true
        }
    }

    /**
     * Asks for one notice's full text (M6, step 57) — loop
     * thread. A notice with a body, or with a request
     * already out, is never re-asked: the
     * [noticesBodiesRequested] set is the dedup. A send with
     * nowhere to go (not connected) un-marks the notice, so
     * opening it again retries it — the detail reads
     * "LOADING..." meanwhile, never a body from another
     * notice.
     */
    private fun requestGroupNoticeBody(row: GroupNoticeEntry) {
        if (row.hasBody || row.noticeId in noticesBodiesRequested) return
        noticesBodiesRequested = noticesBodiesRequested + row.noticeId
        if (regionConnect?.requestGroupNotice(row.noticeId) != true) {
            noticesBodiesRequested = noticesBodiesRequested - row.noticeId
        }
    }

    /**
     * Offers the profile's peer a teleport to where we are
     * (M6, step 47 — docs/M6-TELEPORT-LURE.md; step 79 adds
     * the typed message) — loop thread. The first OFFER
     * TELEPORT tap latches the lure arm and opens the VR
     * keyboard on LURE_MESSAGE, prefilled with the flat
     * viewer's "Join me"; DONE returns with the draft
     * standing and the status naming the message to send.
     * The second tap sends the offer through the region
     * connect's `offerTeleport` (StartLure, Low 70) with
     * the draft — a blank draft sends "Join me", so a
     * wearer who taps straight through sends exactly what
     * step 47 sent. No peer sends nothing, silently (there
     * is no peer to offer to); a send with nowhere to go
     * (not connected) stays armed, so the wearer retries
     * instead of starting over; offering ourselves is
     * refused by the connect and reads "CANNOT OFFER
     * YOURSELF". A sent offer disarms, clears the draft
     * and says "OFFER SENT" — the wearer sees the offer in
     * the profile, which is the confirmation. The send
     * itself rides the circuit's thread-safe `send` (atomic
     * sequence + channel), so the loop thread may call it.
     */
    private fun offerTeleportFromProfile() {
        val peer = profilePeer ?: return
        if (!lureArmed || lureFromRadar) {
            // A radar-latched arm re-latches here: the
            // profile's peer is a different resident, and a
            // message typed for the radar row never rides to
            // the profile's peer on a first tap.
            lureArmed = true
            lureTarget = peer
            lureTargetName = ""
            lureFromRadar = false
            lureDraft = LURE_OFFER_MESSAGE
            lureCursor = lureDraft.length
            this.keyboardField = LoginFormField.LURE_MESSAGE
            keyboard.reset()
            profileStatus = "ENTER MESSAGE"
            profileStatusError = false
            return
        }
        val message = lureMessageToSend(lureDraft)
        val sent = regionConnect?.offerTeleport(peer, message) ?: false
        if (!sent) {
            profileStatus = if (peer == viewerSession?.agentUuid) {
                "CANNOT OFFER YOURSELF"
            } else {
                "NOT CONNECTED"
            }
            profileStatusError = true
            return
        }
        lureArmed = false
        lureTarget = null
        lureTargetName = ""
        lureFromRadar = false
        lureDraft = ""
        lureCursor = 0
        profileStatus = "OFFER SENT"
        profileStatusError = false
    }

    /**
     * Offers a radar row's resident a teleport to where we
     * are (M6, step 112 — docs/M6-RADAR-OFFER.md) — loop
     * thread. The profile arm's shape, on a radar row: the
     * first OFFER tap latches the shared lure arm for that
     * resident and opens the VR keyboard on LURE_MESSAGE,
     * prefilled with the flat viewer's "Join me"; DONE
     * returns to the radar with the draft standing and the
     * status naming the resident and the message to send.
     * The second OFFER tap on the same row sends the offer
     * through the region connect's `offerTeleport`
     * (StartLure, Low 70) with the draft — a blank draft
     * sends "Join me", so a wearer who taps straight
     * through sends exactly what step 47 sent. A tap on
     * another row's OFFER re-targets the arm (the draft
     * re-prefills — a message typed for one resident never
     * rides to another by surprise); a send with nowhere
     * to go (not connected) stays armed, so the wearer
     * retries instead of starting over; a resident can
     * never be ourselves — the radar never lists us — but
     * the connect refuses it all the same and it reads
     * "CANNOT OFFER YOURSELF". A sent offer disarms, clears
     * the draft and says "OFFER SENT TO <name>" — the
     * wearer sees the offer on the radar, which is the
     * confirmation. The send itself rides the circuit's
     * thread-safe `send`, so the loop thread may call it.
     */
    private fun offerTeleportFromRadar(row: RadarRow) {
        if (radarOfferAction(lureArmed, lureFromRadar, lureTarget, row.agentId) == RadarOfferAction.LATCH) {
            lureArmed = true
            lureTarget = row.agentId
            lureTargetName = row.name
            lureFromRadar = true
            lureDraft = LURE_OFFER_MESSAGE
            lureCursor = lureDraft.length
            this.keyboardField = LoginFormField.LURE_MESSAGE
            keyboard.reset()
            radarStatus = "ENTER MESSAGE"
            radarStatusError = false
            return
        }
        val message = lureMessageToSend(lureDraft)
        val sent = regionConnect?.offerTeleport(row.agentId, message) ?: false
        if (!sent) {
            radarStatus = if (row.agentId == viewerSession?.agentUuid) {
                "CANNOT OFFER YOURSELF"
            } else {
                "NOT CONNECTED"
            }
            radarStatusError = true
            return
        }
        lureArmed = false
        lureTarget = null
        lureTargetName = ""
        lureFromRadar = false
        lureDraft = ""
        lureCursor = 0
        radarStatus = "OFFER SENT TO ${row.name.uppercase()}"
        radarStatusError = false
    }

    /**
     * Offers the profile's peer friendship (M6, step 80 —
     * docs/M6-FRIEND-OFFER.md) — loop thread. The lure arm's
     * shape, on a friendship offer: the first ADD FRIEND tap
     * latches the friend-request arm and opens the VR keyboard
     * on FRIEND_MESSAGE for the message (the draft starts
     * prefilled with the flat viewer's "Would you like to be
     * my friend?", unlike a payment, which starts empty);
     * DONE returns with the draft standing and the status
     * naming the message to send. The second ADD FRIEND tap
     * sends the offer through the region connect's
     * `offerFriendship` (a reliable ImprovedInstantMessage,
     * dialog 38, with a fresh random IM session id). A peer
     * already on the friends list refuses with "ALREADY
     * FRIENDS" — the button reads "FRIEND" then, so the tap
     * is the answer, not a second offer; a send with nowhere
     * to go (not connected) stays armed, and offering
     * ourselves refuses with "CANNOT ADD YOURSELF". A sent
     * offer disarms, clears the draft, and says "REQUEST
     * SENT - SEE ONLINE ON ACCEPT" (step 105: the right
     * the offer carries, named on the confirmation) — the answer itself arrives asynchronously on
     * the dialog-39/40 listener and rewrites the friends
     * list (and the flat line) from there. The send itself
     * rides the circuit's thread-safe `send`, so the loop
     * thread may call it.
     */
    private fun offerFriendshipFromProfile() {
        val peer = profilePeer ?: return
        if (friends.entries.containsKey(peer)) {
            profileStatus = "ALREADY FRIENDS"
            profileStatusError = true
            return
        }
        if (!friendRequestArmed) {
            friendRequestArmed = true
            friendRequestDraft = FRIEND_REQUEST_DEFAULT_MESSAGE
            friendRequestCursor = friendRequestDraft.length
            this.keyboardField = LoginFormField.FRIEND_MESSAGE
            keyboard.reset()
            profileStatus = "ENTER MESSAGE"
            profileStatusError = false
            return
        }
        val message = friendRequestMessageToSend(friendRequestDraft)
        val sent = regionConnect?.offerFriendship(
            peer, message, viewerSession?.avatarName ?: "",
        ) ?: false
        if (!sent) {
            profileStatus = if (peer == viewerSession?.agentUuid) {
                "CANNOT ADD YOURSELF"
            } else {
                "NOT CONNECTED"
            }
            profileStatusError = true
            return
        }
        friendRequestArmed = false
        friendRequestDraft = ""
        friendRequestCursor = 0
        profileStatus = friendRequestSentLine()
        profileStatusError = false
    }

    /**
     * Clears the friend-add-by-name flow (M6 step 104) —
     * loop thread. The arm disarms and the draft, the search
     * and the reply clear together: a standing name can
     * never fire later by surprise, and a reply landing
     * after the close finds no pending search and drops.
     * Called from every site that closes the friends list
     * (BACK, a row tap opening a thread, the chat panel
     * closing, a fresh login).
     */
    private fun clearFriendAdd() {
        friendAddArmed = false
        friendAddDraft = ""
        friendAddCursor = 0
        friendAddSearch = null
        friendAddReply = null
    }

    /**
     * Offers friendship to one resident by id (M6 step 104
     * — docs/M6-FRIEND-ADD-BY-NAME.md) — loop thread. The
     * profile arm's send, without the profile: a peer
     * already on the friends list refuses with "ALREADY
     * FRIENDS"; the offer goes out with the flat viewer's
     * default message through the region connect's
     * `offerFriendship` (a reliable ImprovedInstantMessage,
     * dialog 38, with a fresh random IM session id); a send
     * with nowhere to go stays legible — "CANNOT ADD
     * YOURSELF" for ourselves, "NOT CONNECTED" otherwise —
     * and never reads as offered; a failed send stays armed
     * with the draft standing, so the wearer taps ADD again
     * to retry. A sent offer disarms the add flow, clears
     * the draft, and says "REQUEST SENT - SEE ONLINE ON
     * ACCEPT" (step 105: the right the offer carries,
     * named on the confirmation) — the answer
     * itself arrives asynchronously on the dialog-39/40
     * listener and rewrites the friends list (and the flat
     * line) from there. The send itself rides the circuit's
     * thread-safe `send`, so the loop thread may call it.
     */
    private fun offerFriendshipToId(toId: UUID) {
        if (friends.entries.containsKey(toId)) {
            friendListStatus = "ALREADY FRIENDS"
            friendListStatusError = true
        } else {
            val sent = regionConnect?.offerFriendship(
                toId, FRIEND_REQUEST_DEFAULT_MESSAGE, viewerSession?.avatarName ?: "",
            ) ?: false
            if (!sent) {
                friendListStatus = if (toId == viewerSession?.agentUuid) {
                    "CANNOT ADD YOURSELF"
                } else {
                    "NOT CONNECTED"
                }
                friendListStatusError = true
                return
            }
            friendListStatus = friendRequestSentLine()
            friendListStatusError = false
        }
        clearFriendAdd()
    }

    /**
     * Resolves the friend-add draft to an offer (M6 step
     * 104 — docs/M6-FRIEND-ADD-BY-NAME.md) — loop thread,
     * the second ADD tap. A blank draft refuses with "TYPE
     * A NAME" and stays armed, so the wearer types the name
     * instead of searching nothing; a search already in
     * flight makes the tap inert (the button stays lit
     * while it runs). A name the shell already knows — one
     * id in the display-name cache carrying it — offers at
     * once, no search; otherwise the people-directory
     * search goes out (a reliable DirFindQuery, flags
     * PEOPLE = 1) and the reply lands on the
     * onPeopleSearchResults listener, which stashes the
     * exact match for the frame tick to offer. A search
     * that never went out ("NOT CONNECTED") stays armed
     * with the draft standing, so the wearer retries; a
     * search that went out disarms and clears the draft —
     * the name rides in the pending search now.
     */
    private fun searchFriendByName() {
        val name = friendAddDraft.trim()
        if (!friendAddNameValid(name)) {
            friendListStatus = "TYPE A NAME"
            friendListStatusError = true
            return
        }
        if (friendAddSearch != null) return
        val names = regionConnect?.displayNames?.names ?: emptyMap()
        val cached = friendAddCachedId(name, names)
        if (cached != null) {
            offerFriendshipToId(cached)
            return
        }
        val queryId = regionConnect?.searchPeopleByName(name)
        if (queryId == null) {
            friendListStatus = "NOT CONNECTED"
            friendListStatusError = true
            return
        }
        friendAddSearch = FriendAddSearch(queryId, name, System.currentTimeMillis())
        friendAddArmed = false
        friendAddDraft = ""
        friendAddCursor = 0
        friendListStatus = FRIEND_ADD_STATUS_SEARCHING
        friendListStatusError = false
    }

    /**
     * Clears the group-search flow (M6 step 117) — loop
     * thread. The search view closes, the arm disarms and
     * the draft, the search, the reply, the results and the
     * join arm clear together: a standing name or a standing
     * arm can never fire later by surprise, and a reply
     * landing after the close finds no pending search and
     * drops. Called from every site that closes the
     * membership list (the search view's BACK, the
     * membership list's BACK, the chat panel closing, a
     * fresh login).
     */
    private fun clearGroupSearch() {
        groupSearchOpen = false
        groupSearchArmed = false
        groupSearchDraft = ""
        groupSearchCursor = 0
        groupSearchSearch = null
        groupSearchReply = null
        groupSearchResults = emptyList()
        groupSearchPage = 0
        groupSearchStatus = ""
        groupSearchStatusError = false
        groupSearchJoin = groupSearchJoin.clearPending()
        joiningGroupId = null
        joiningGroupName = ""
    }

    /**
     * Sends the group-directory search for the typed name
     * (M6 step 117 — docs/M6-GROUP-SEARCH.md) — loop
     * thread, the second SEARCH tap. A blank draft refuses
     * with "TYPE A NAME" and stays armed, so the wearer
     * types the name instead of searching nothing; a search
     * already in flight makes the tap inert (the button
     * stays lit while it runs). Otherwise the search goes
     * out (a reliable DirFindQuery, Low 31, flags GROUPS =
     * 16) and the reply lands on the
     * onGroupSearchResults listener, which stashes the
     * reply for the frame tick to apply. A search that
     * never went out ("NOT CONNECTED") stays armed with
     * the draft standing, so the wearer retries; a search
     * that went out disarms and clears the draft — the name
     * rides in the pending search now — opens the search
     * view over the membership list, and says "SEARCHING..."
     * until the grid answers.
     */
    private fun searchGroupsByName() {
        val name = groupSearchDraft.trim()
        if (!groupSearchNameValid(name)) {
            membershipStatus = "TYPE A NAME"
            membershipStatusError = true
            return
        }
        if (groupSearchSearch != null) return
        val queryId = regionConnect?.searchGroupsByName(name)
        if (queryId == null) {
            membershipStatus = "NOT CONNECTED"
            membershipStatusError = true
            return
        }
        groupSearchSearch = GroupSearchSearch(queryId, name, System.currentTimeMillis())
        groupSearchArmed = false
        groupSearchDraft = ""
        groupSearchCursor = 0
        groupSearchOpen = true
        groupSearchResults = emptyList()
        groupSearchPage = 0
        groupSearchStatus = GROUP_SEARCH_STATUS_SEARCHING
        groupSearchStatusError = false
    }

    /**
     * Joins one group by id (M6 step 117 —
     * docs/M6-GROUP-SEARCH.md) — loop thread, the
     * confirming second row tap. A send with nowhere to go
     * ("NOT CONNECTED") clears the in-flight mark and says
     * so, so the wearer retries instead of staring at a
     * stuck " (JOINING)"; a sent join marks the group in
     * flight by id and name (the reply carries no name, so
     * only the cached name lets the status name the group)
     * and says "JOINING <name>" until the grid answers.
     * The send itself rides the circuit's thread-safe
     * `send`, so the loop thread may call it. The
     * membership itself gains the group only on the grid's
     * next list — the base answers a successful join with a
     * system line and nothing else — so a refused join never
     * reads as joined, and the row stands to retry.
     */
    private fun joinGroup(groupId: UUID, groupName: String) {
        val sent = regionConnect?.joinGroup(groupId) ?: false
        if (!sent) {
            joiningGroupId = null
            joiningGroupName = ""
            groupSearchStatus = "NOT CONNECTED"
            groupSearchStatusError = true
            return
        }
        joiningGroupId = groupId
        joiningGroupName = groupName
        groupSearchStatus = "JOINING ${groupName.uppercase()}"
        groupSearchStatusError = false
    }

    /**
     * Closes the event-search view (M6 step 118 —
     * docs/M6-EVENT-SEARCH.md) — loop thread. Called from
     * every site that closes the teleport view (the search
     * view's BACK, the teleport view's BACK, the chat panel
     * closing, a fresh login): a standing text, a standing
     * arm, or an open detail never survives the view
     * closing. A reply landing after the close finds no
     * pending search and drops, and the results stand only
     * while the view is open.
     */
    private fun clearEventSearch() {
        eventSearchOpen = false
        eventSearchArmed = false
        eventSearchDraft = ""
        eventSearchCursor = 0
        eventSearchSearch = null
        eventSearchReply = null
        eventSearchResults = emptyList()
        eventSearchPage = 0
        eventSearchStatus = ""
        eventSearchStatusError = false
        eventSearchDetailId = null
    }

    /**
     * Sends the events-directory search for the typed text
     * (M6 step 118 — docs/M6-EVENT-SEARCH.md) — loop
     * thread, the second EVENTS tap. A blank draft refuses
     * with "TYPE A NAME" and stays armed, so the wearer
     * types the text instead of searching nothing; a search
     * already in flight makes the tap inert (the button
     * stays lit while it runs). Otherwise the search goes
     * out (a reliable DirFindQuery, Low 31, the packed
     * "u|0|<text>" with flags DATE_EVENTS = 32 plus all
     * maturities) and the reply lands on the
     * onEventSearchResults listener, which stashes the
     * reply for the frame tick to apply. A search that
     * never went out ("NOT CONNECTED") stays armed with
     * the draft standing, so the wearer retries; a search
     * that went out disarms and clears the draft — the text
     * rides in the pending search now — opens the search
     * view over the teleport view, and says "SEARCHING..."
     * until the grid answers.
     */
    private fun searchEventsByName() {
        val text = eventSearchDraft.trim()
        if (!eventSearchTextValid(text)) {
            teleportStatus = "TYPE A NAME"
            teleportStatusError = true
            return
        }
        if (eventSearchSearch != null) return
        val queryId = regionConnect?.searchEventsByName(text)
        if (queryId == null) {
            teleportStatus = "NOT CONNECTED"
            teleportStatusError = true
            return
        }
        eventSearchSearch = EventSearchSearch(queryId, text, System.currentTimeMillis())
        eventSearchArmed = false
        eventSearchDraft = ""
        eventSearchCursor = 0
        eventSearchOpen = true
        eventSearchResults = emptyList()
        eventSearchPage = 0
        eventSearchDetailId = null
        eventSearchStatus = EVENT_SEARCH_STATUS_SEARCHING
        eventSearchStatusError = false
    }

    /**
     * Closes the places-directory search view (M6, step 119
     * — docs/M6-PLACE-SEARCH.md) — loop thread, beside
     * [clearEventSearch]. Closing the search view (BACK,
     * the chat panel closing, a fresh login): a standing
     * text, a standing arm, or an open detail never survives
     * the view closing. A reply landing after the close
     * finds no pending search and drops, and the results
     * stand only while the view is open.
     */
    private fun clearPlaceSearch() {
        placeSearchOpen = false
        placeSearchArmed = false
        placeSearchDraft = ""
        placeSearchCursor = 0
        placeSearchSearch = null
        placeSearchReply = null
        placeSearchResults = emptyList()
        placeSearchPage = 0
        placeSearchStatus = ""
        placeSearchStatusError = false
        placeSearchDetailId = null
        // M6 step 120 — the teleport ask goes with the view:
        // a standing fetch or a stashed reply can never fire
        // after the view closed.
        placeTeleportFetch = null
        placeParcelInfoReply = null
    }

    /**
     * Sends the places-directory search for the typed text
     * (M6 step 119 — docs/M6-PLACE-SEARCH.md) — loop
     * thread, the second PLACES tap. A blank draft refuses
     * with "TYPE A NAME" and stays armed, so the wearer
     * types the text instead of searching nothing; a search
     * already in flight makes the tap inert (the button
     * stays lit while it runs). Otherwise the search goes
     * out (a reliable DirPlacesQuery, Low 33, the trimmed
     * text with flags DWELL_SORT = 1024 plus all maturities,
     * category ANY, an empty SimName, query start 0) and the
     * reply lands on the onPlaceSearchResults listener,
     * which stashes the reply for the frame tick to apply.
     * A search that never went out ("NOT CONNECTED") stays
     * armed with the draft standing, so the wearer retries;
     * a search that went out disarms and clears the draft —
     * the text rides in the pending search now — opens the
     * search view over the teleport view, and says
     * "SEARCHING..." until the grid answers.
     */
    private fun searchPlacesByName() {
        val text = placeSearchDraft.trim()
        if (!placeSearchTextValid(text)) {
            teleportStatus = "TYPE A NAME"
            teleportStatusError = true
            return
        }
        if (placeSearchSearch != null) return
        val queryId = regionConnect?.searchPlacesByName(text)
        if (queryId == null) {
            teleportStatus = "NOT CONNECTED"
            teleportStatusError = true
            return
        }
        placeSearchSearch = PlaceSearchSearch(queryId, text, System.currentTimeMillis())
        placeSearchArmed = false
        placeSearchDraft = ""
        placeSearchCursor = 0
        placeSearchOpen = true
        placeSearchResults = emptyList()
        placeSearchPage = 0
        placeSearchDetailId = null
        placeSearchStatus = PLACE_SEARCH_STATUS_SEARCHING
        placeSearchStatusError = false
    }

    /**
     * Teleports to the open place detail's parcel (M6, step
     * 120 — docs/M6-PLACE-TELEPORT.md) — loop thread, the
     * detail's TELEPORT tap. The directory reply carries a
     * parcel id, not a position, so the tap asks the
     * dataserver for the parcel's info first (a reliable
     * ParcelInfoRequest, Low 54, through the region connect's
     * `requestParcelInfo`); the reply's global position lands
     * on the frame tick, which turns it into a region handle
     * + local position and sends the teleport. A tap while an
     * ask is already out is inert (the button draws dimmed);
     * a tap with no detail open does nothing; a send with
     * nowhere to go (not connected) says "NOT CONNECTED" and
     * leaves nothing standing, so the wearer re-taps instead
     * of starting over. The send itself rides the circuit's
     * thread-safe `send`, so the loop thread may call it.
     */
    private fun teleportFromPlace() {
        val detailId = placeSearchDetailId ?: return
        if (placeSearchResults.none { it.parcelId == detailId }) return
        if (placeTeleportFetch != null) return
        val sent = regionConnect?.requestParcelInfo(detailId) ?: false
        if (!sent) {
            placeSearchStatus = "NOT CONNECTED"
            placeSearchStatusError = true
            return
        }
        placeTeleportFetch = PlaceTeleportFetch(detailId, System.currentTimeMillis())
        placeSearchStatus = PLACE_TELEPORT_STATUS_FINDING
        placeSearchStatusError = false
    }

    /**
     * Rewrites our own profile's about text (M6, step 86 —
     * docs/M6-OWN-PROFILE-EDIT.md) — loop thread. The
     * role-description edit's shape, on our own profile: the
     * first EDIT ABOUT tap latches the own-about arm and opens
     * the VR keyboard on PROFILE_ABOUT, prefilled with the
     * current about; DONE returns with the draft standing and
     * the status naming the about to apply, or the refusal.
     * The second tap sends the AvatarPropertiesUpdate through
     * the region connect's `updateOwnProfileAbout` — the
     * cached entry's whole record back, only the about new.
     * A peer's profile never reaches here with an edit: the
     * button draws only while the open profile is our own,
     * and a tap in the empty band on a peer's profile returns
     * silently. No entry (the profile never loaded) refuses
     * with "NO PROFILE LOADED"; an unchanged draft refuses
     * with "ABOUT UNCHANGED"; a blank draft is a real edit
     * (it clears the about). A send with nowhere to go (not
     * connected) stays armed, so the wearer retries instead
     * of starting over. A sent edit disarms, clears the
     * draft, says "ABOUT SAVED", and re-asks the profile —
     * the dataserver sends no reply to an update, so the
     * panel shows the grid's record once the refresh lands;
     * the refresh is best-effort (the send just proved the
     * circuit), and a missed one still heals on the next
     * reopen, the step-85 rule. The send itself rides the
     * circuit's thread-safe `send`, so the loop thread may
     * call it.
     */
    private fun editOwnAboutFromProfile() {
        val peer = profilePeer ?: return
        if (peer != viewerSession?.agentUuid) return
        val entry = profiles.entryFor(peer)
        if (entry == null) {
            profileStatus = "NO PROFILE LOADED"
            profileStatusError = true
            return
        }
        if (!ownAboutArmed) {
            ownAboutArmed = true
            ownAboutDraft = entry.aboutText
            ownAboutCursor = ownAboutDraft.length
            this.keyboardField = LoginFormField.PROFILE_ABOUT
            keyboard.reset()
            // The edit arms are a three-way radio (M6 step
            // 98): latching ABOUT disarms URL and 1ST LIFE, so
            // a standing URL or first-life draft can never fire
            // while the wearer is typing an about.
            ownUrlArmed = false
            ownUrlDraft = ""
            ownUrlCursor = 0
            ownFirstLifeArmed = false
            ownFirstLifeDraft = ""
            ownFirstLifeCursor = 0
            profileStatus = "TYPE THE NEW ABOUT"
            profileStatusError = false
            return
        }
        val applied = ownAboutDraft.take(OWN_PROFILE_ABOUT_MAX_LENGTH)
        val refusal = validateOwnAbout(entry, applied)
        if (refusal != null) {
            profileStatus = refusal
            profileStatusError = true
            return
        }
        val sent = regionConnect?.updateOwnProfileAbout(entry, applied) ?: false
        if (!sent) {
            profileStatus = "NOT CONNECTED"
            profileStatusError = true
            return
        }
        ownAboutArmed = false
        ownAboutDraft = ""
        ownAboutCursor = 0
        profileStatus = "ABOUT SAVED"
        profileStatusError = false
        profiles = profiles.markLoading(peer)
        regionConnect?.requestProfile(peer)
    }

    /**
     * Rewrites our own profile's URL (M6, step 87 —
     * docs/M6-OWN-PROFILE-URL.md) — loop thread. The
     * role-description edit's shape, on our own profile: the
     * first EDIT URL tap latches the own-URL arm and opens
     * the VR keyboard on PROFILE_URL, prefilled with the
     * current URL; DONE returns with the draft standing and
     * the status naming the URL to apply, or the refusal.
     * The second tap sends the AvatarPropertiesUpdate through
     * the region connect's `updateOwnProfileUrl` — the
     * cached entry's whole record back, only the URL new.
     * A peer's profile never reaches here with an edit: the
     * button draws only while the open profile is our own,
     * and a tap in the empty band on a peer's profile returns
     * silently. No entry (the profile never loaded) refuses
     * with "NO PROFILE LOADED"; an unchanged draft refuses
     * with "URL UNCHANGED"; a blank draft is a real edit
     * (it clears the URL). A send with nowhere to go (not
     * connected) stays armed, so the wearer retries instead
     * of starting over. A sent edit disarms, clears the
     * draft, says "URL SAVED", and re-asks the profile —
     * the dataserver sends no reply to an update, so the
     * panel shows the grid's record once the refresh lands;
     * the refresh is best-effort (the send just proved the
     * circuit), and a missed one still heals on the next
     * reopen, the step-85 rule. The send itself rides the
     * circuit's thread-safe `send`, so the loop thread may
     * call it.
     */
    private fun editOwnUrlFromProfile() {
        val peer = profilePeer ?: return
        if (peer != viewerSession?.agentUuid) return
        val entry = profiles.entryFor(peer)
        if (entry == null) {
            profileStatus = "NO PROFILE LOADED"
            profileStatusError = true
            return
        }
        if (!ownUrlArmed) {
            ownUrlArmed = true
            ownUrlDraft = entry.profileUrl
            ownUrlCursor = ownUrlDraft.length
            this.keyboardField = LoginFormField.PROFILE_URL
            keyboard.reset()
            // The edit arms are a three-way radio (M6 step
            // 98): latching URL disarms ABOUT and 1ST LIFE, so
            // a standing about or first-life draft can never
            // fire while the wearer is typing a URL.
            ownAboutArmed = false
            ownAboutDraft = ""
            ownAboutCursor = 0
            ownFirstLifeArmed = false
            ownFirstLifeDraft = ""
            ownFirstLifeCursor = 0
            profileStatus = "TYPE THE NEW URL"
            profileStatusError = false
            return
        }
        val applied = ownUrlDraft.take(OWN_PROFILE_URL_MAX_LENGTH)
        val refusal = validateOwnUrl(entry, applied)
        if (refusal != null) {
            profileStatus = refusal
            profileStatusError = true
            return
        }
        val sent = regionConnect?.updateOwnProfileUrl(entry, applied) ?: false
        if (!sent) {
            profileStatus = "NOT CONNECTED"
            profileStatusError = true
            return
        }
        ownUrlArmed = false
        ownUrlDraft = ""
        ownUrlCursor = 0
        profileStatus = "URL SAVED"
        profileStatusError = false
        profiles = profiles.markLoading(peer)
        regionConnect?.requestProfile(peer)
    }

    /**
     * Rewrites our own first-life about text (M6, step 98 —
     * docs/M6-OWN-PROFILE-FIRST-LIFE.md) — loop thread. The
     * role-description edit's shape, on our own profile's
     * first-life tab: the first EDIT 1ST LIFE tap latches
     * the own first-life-about arm and opens the VR keyboard
     * on FIRST_LIFE_ABOUT, prefilled with the current
     * first-life about; DONE returns with the draft standing
     * and the status naming the text to apply, or the
     * refusal. The second tap sends the
     * AvatarPropertiesUpdate through the region connect's
     * `updateOwnProfileFirstLifeAbout` — the cached entry's
     * whole record back, only the first-life about new. A
     * peer's profile never reaches here with an edit: the
     * button draws only while the open profile is our own
     * AND the first-life tab shows, and a tap in the band on
     * the profile tab returns silently. No entry (the profile
     * never loaded) refuses with "NO PROFILE LOADED"; an
     * unchanged draft refuses with "1ST LIFE UNCHANGED"; a
     * blank draft is a real edit (it clears the first-life
     * about). A send with nowhere to go (not connected) stays
     * armed, so the wearer retries instead of starting over.
     * A sent edit disarms, clears the draft, says "1ST LIFE
     * SAVED", and re-asks the profile — the dataserver sends
     * no reply to an update, so the panel shows the grid's
     * record once the refresh lands; the refresh is
     * best-effort (the send just proved the circuit), and a
     * missed one still heals on the next reopen, the step-85
     * rule. The send itself rides the circuit's thread-safe
     * `send`, so the loop thread may call it.
     */
    private fun editOwnFirstLifeAboutFromProfile() {
        val peer = profilePeer ?: return
        if (peer != viewerSession?.agentUuid) return
        val entry = profiles.entryFor(peer)
        if (entry == null) {
            profileStatus = "NO PROFILE LOADED"
            profileStatusError = true
            return
        }
        if (!ownFirstLifeArmed) {
            ownFirstLifeArmed = true
            ownFirstLifeDraft = entry.flAboutText
            ownFirstLifeCursor = ownFirstLifeDraft.length
            this.keyboardField = LoginFormField.FIRST_LIFE_ABOUT
            keyboard.reset()
            // The edit arms are a three-way radio (M6 step
            // 98): latching 1ST LIFE disarms ABOUT and URL, so
            // a standing about or URL draft can never fire
            // while the wearer is typing a first-life text.
            ownAboutArmed = false
            ownAboutDraft = ""
            ownAboutCursor = 0
            ownUrlArmed = false
            ownUrlDraft = ""
            ownUrlCursor = 0
            profileStatus = "TYPE THE NEW 1ST LIFE"
            profileStatusError = false
            return
        }
        val applied = ownFirstLifeDraft.take(OWN_PROFILE_FIRST_LIFE_ABOUT_MAX_LENGTH)
        val refusal = validateOwnFirstLifeAbout(entry, applied)
        if (refusal != null) {
            profileStatus = refusal
            profileStatusError = true
            return
        }
        val sent = regionConnect?.updateOwnProfileFirstLifeAbout(entry, applied) ?: false
        if (!sent) {
            profileStatus = "NOT CONNECTED"
            profileStatusError = true
            return
        }
        ownFirstLifeArmed = false
        ownFirstLifeDraft = ""
        ownFirstLifeCursor = 0
        profileStatus = "1ST LIFE SAVED"
        profileStatusError = false
        profiles = profiles.markLoading(peer)
        regionConnect?.requestProfile(peer)
    }

    /**
     * Flips one of our own publish flags (M6, step 99 —
     * docs/M6-OWN-PROFILE-PUBLISH-FLAGS.md) — loop thread.
     * The group-notice toggle's shape (M6, step 64), not
     * the edit arms': one tap flips the flag and sends —
     * no keyboard, no draft, no second tap. [mature] false
     * flips allow-publish (bit 0), true flips
     * mature-publish (bit 1); the other flag rides
     * unchanged, and the cached entry's whole record rides
     * back with only the two booleans new. A peer's profile
     * never reaches here with a flip: the buttons draw only
     * while the open profile is our own with a record, and
     * a tap on a peer's flanks returns silently. No entry
     * (the profile never loaded) refuses with "NO PROFILE
     * LOADED". A tap while a request is in flight is inert
     * — the buttons dim then, so the tap promises nothing
     * (the RETRY / REFRESH guard): a reply landing after
     * the flip would overwrite the toggled flags with the
     * pre-toggle record, and the re-ask below would have
     * to flip them back. A send with nowhere to go (not
     * connected) says "NOT CONNECTED", red, and sends
     * nothing, leaving the flags standing. A sent flip
     * updates the cached entry's flags at once — the record
     * follows the send, so the button reads its new state
     * the same frame — says "PUBLISH ON" / "PUBLISH OFF" /
     * "MATURE ON" / "MATURE OFF", and re-asks the profile,
     * the edit arms' shape, so the grid's record confirms
     * it once the reply lands. The send itself rides the
     * circuit's thread-safe `send`, so the loop thread may
     * call it.
     */
    private fun toggleOwnProfilePublishFlag(mature: Boolean) {
        val peer = profilePeer ?: return
        if (peer != viewerSession?.agentUuid) return
        val entry = profiles.entryFor(peer)
        if (entry == null) {
            profileStatus = "NO PROFILE LOADED"
            profileStatusError = true
            return
        }
        if (profiles.isLoading(peer)) return
        val nextAllow = if (mature) allowPublishOf(entry.flags) else !allowPublishOf(entry.flags)
        val nextMature = if (mature) !maturePublishOf(entry.flags) else maturePublishOf(entry.flags)
        val sent = regionConnect?.updateOwnProfilePublishFlags(entry, nextAllow, nextMature) ?: false
        if (!sent) {
            profileStatus = "NOT CONNECTED"
            profileStatusError = true
            return
        }
        val newFlags = flagsWithMaturePublish(
            flagsWithAllowPublish(entry.flags, nextAllow), nextMature,
        )
        profiles = profiles.withEntry(entry.copy(flags = newFlags))
        profileStatus = when {
            mature && nextMature -> "MATURE ON"
            mature -> "MATURE OFF"
            nextAllow -> "PUBLISH ON"
            else -> "PUBLISH OFF"
        }
        profileStatusError = false
        profiles = profiles.markLoading(peer)
        regionConnect?.requestProfile(peer)
    }

    /**
     * Pays the profile's peer L$ (M6, step 49 —
     * docs/M6-PAY.md; the memo is step 107,
     * docs/M6-PAY-MEMO.md) — loop thread. The first PAY tap
     * latches the pay arm and opens the VR keyboard on
     * PAY_AMOUNT for the amount (the draft starts empty —
     * a payment has no current value to prefill, unlike a
     * rename); DONE on the amount chains to the memo
     * keyboard (PAY_MEMO — DONE on an empty memo sends
     * none), and DONE there returns with the drafts
     * standing and the status naming the payment to apply,
     * or the refusal. The second PAY tap validates the
     * draft ([validatePayAmount] — the trunk's
     * PaymentValidator, the flat viewer's pay floater's
     * rule) and sends the gift — amount plus the memo —
     * through the region connect's `payResident`
     * (MoneyTransferRequest, Low 311, TRANS_GIFT 5001).
     * No peer sends nothing, silently (there is no peer
     * to pay); a payment already in flight refuses with
     * "PAYMENT IN FLIGHT" (one payment at a time — the
     * confirmation match needs it); a refused draft stays
     * armed, so the wearer corrects the amount instead of
     * starting over; a send with nowhere to go (not
     * connected) stays armed too. A sent gift records the
     * pending payment (destination + amount — the
     * confirmation match), disarms, clears the draft, and
     * says "PAYING L$ N..." — the confirmation itself
     * arrives asynchronously on the MoneyBalanceReply and
     * rewrites the status (and the flat line) from the
     * onMoneyBalance listener. The send itself rides the
     * circuit's thread-safe `send`, so the loop thread may
     * call it.
     */
    private fun payFromProfile() {
        val peer = profilePeer ?: return
        if (pendingPayment != null) {
            profileStatus = "PAYMENT IN FLIGHT"
            profileStatusError = true
            return
        }
        if (!payArmed) {
            payArmed = true
            payDraft = ""
            payCursor = 0
            payMemoDraft = ""
            payMemoCursor = 0
            this.keyboardField = LoginFormField.PAY_AMOUNT
            keyboard.reset()
            profileStatus = "ENTER AMOUNT"
            profileStatusError = false
            return
        }
        val result = validatePayAmount(
            payDraft, balance.balance, peer, viewerSession?.agentUuid,
        )
        val refusal = payRefusal(result)
        if (refusal != null) {
            profileStatus = refusal
            profileStatusError = true
            return
        }
        val amount = (result as PaymentValidationResult.Valid).amount
        val sent = regionConnect?.payResident(peer, amount, payMemoToSend(payMemoDraft)) ?: false
        if (!sent) {
            profileStatus = "NOT CONNECTED"
            profileStatusError = true
            return
        }
        pendingPayment = PendingPayment(peer, amount)
        payArmed = false
        payDraft = ""
        payCursor = 0
        payMemoDraft = ""
        payMemoCursor = 0
        profileStatus = "PAYING L$ $amount..."
        profileStatusError = false
    }

    /**
     * Pays the open membership detail's group L$ (M6, step
     * 59 — docs/M6-PAY-GROUP.md; the memo is step 108,
     * docs/M6-PAY-GROUP-MEMO.md) — loop thread. The profile
     * pay's shape, on a group: the first PAY tap latches
     * the group-pay arm and opens the VR keyboard on
     * GROUP_PAY_AMOUNT for the amount (the draft starts
     * empty — a payment has no current value to prefill,
     * unlike a rename, and the group draft is separate
     * state from the resident one); DONE on the amount
     * chains to the memo keyboard (GROUP_PAY_MEMO — DONE
     * on an empty memo sends none), and DONE there returns
     * with the drafts standing and the status naming the
     * payment to apply, or the refusal. The second PAY tap
     * validates the draft ([validatePayAmount] with the
     * group shape — the trunk's PaymentValidator, no self
     * check: a group id is never the wearer) and sends the
     * gift — amount plus the memo — through the region
     * connect's `payGroup` (MoneyTransferRequest, Low 311,
     * TRANS_GIFT 5001 with the DEST_GROUP flag). No open
     * group sends nothing, silently (there is no group to
     * pay — the detail closed under the view); a payment
     * already in flight refuses with "PAYMENT IN FLIGHT"
     * (one payment at a time — the confirmation match
     * needs it); a refused draft stays armed, so the
     * wearer corrects the amount instead of starting over;
     * a send with nowhere to go (not connected) stays armed
     * too. A sent gift records the pending payment
     * (destination + amount + isGroup — the confirmation
     * match, and the line's name source), disarms, clears
     * the drafts, and says "PAYING L$ N..." — the
     * confirmation itself arrives asynchronously on the
     * MoneyBalanceReply and rewrites the status (and the
     * flat line) from the onMoneyBalance listener. The send
     * itself rides the circuit's thread-safe `send`, so the
     * loop thread may call it.
     */
    private fun payFromGroup() {
        val openId = membershipGroupId ?: return
        val entry = groupMembership.member(openId) ?: return
        if (pendingPayment != null) {
            membershipStatus = "PAYMENT IN FLIGHT"
            membershipStatusError = true
            return
        }
        if (!groupPayArmed) {
            groupPayArmed = true
            groupPayDraft = ""
            groupPayCursor = 0
            groupPayMemoDraft = ""
            groupPayMemoCursor = 0
            this.keyboardField = LoginFormField.GROUP_PAY_AMOUNT
            keyboard.reset()
            membershipStatus = "ENTER AMOUNT"
            membershipStatusError = false
            return
        }
        val result = validatePayAmount(
            groupPayDraft, balance.balance, entry.id,
            viewerSession?.agentUuid, isResident = false,
        )
        val refusal = payRefusal(result)
        if (refusal != null) {
            membershipStatus = refusal
            membershipStatusError = true
            return
        }
        val amount = (result as PaymentValidationResult.Valid).amount
        val sent = regionConnect?.payGroup(entry.id, amount, payMemoToSend(groupPayMemoDraft)) ?: false
        if (!sent) {
            membershipStatus = "NOT CONNECTED"
            membershipStatusError = true
            return
        }
        pendingPayment = PendingPayment(entry.id, amount, isGroup = true)
        groupPayArmed = false
        groupPayDraft = ""
        groupPayCursor = 0
        groupPayMemoDraft = ""
        groupPayMemoCursor = 0
        membershipStatus = "PAYING L$ $amount..."
        membershipStatusError = false
    }

    /**
     * Mutes the profile's peer (M6 step 53 —
     * docs/M6-MUTE-RESIDENT.md) — loop thread. The
     * peer joins this login's resident set at once
     * (the local suppression is immediate — their
     * queued lures / friendship offers / inventory
     * offers drop with the tap, and their typing
     * presence clears), and the grid records the mute
     * (reliable UpdateMuteListEntry, muteType 1). A
     * failed grid send still mutes locally — the
     * suppression is local and immediate — and the
     * status names the unsynced mute ("NOT SYNCED"),
     * never silently. An already-muted peer answers
     * "ALREADY MUTED" and sends nothing: the button
     * reads "MUTED" then, and this is the answer for
     * a tap that lands anyway. No peer sends nothing,
     * silently (there is no peer to mute); muting
     * ourselves is refused ("CANNOT MUTE YOURSELF")
     * — the profile view never opens on ourselves,
     * and the guard says so anyway.
     */
    private fun muteResidentFromProfile() {
        val peer = profilePeer ?: return
        if (peer == viewerSession?.agentUuid) {
            profileStatus = "CANNOT MUTE YOURSELF"
            profileStatusError = true
            return
        }
        val name = regionConnect?.displayNames?.names?.get(peer) ?: "Resident"
        if (mutedObjects.isResidentMuted(peer)) {
            profileStatus = "ALREADY MUTED"
            profileStatusError = false
            return
        }
        mutedObjects = mutedObjects.muteResident(peer)
        mutedResidentNames = mutedResidentNames + (peer to name)
        lureLog = lureLog.withoutResident(peer)
        friendLog = friendLog.withoutResident(peer)
        offerLog = offerLog.withoutResident(peer)
        typing = typing.clearFor(peer)
        val synced = regionConnect?.muteResident(peer, name) ?: false
        unsyncedMuteIds = if (synced) unsyncedMuteIds - peer else unsyncedMuteIds + peer
        muteStatus = name
        profileStatus = if (synced) "MUTED ${name.uppercase()}"
            else "MUTED ${name.uppercase()} (NOT SYNCED)"
        profileStatusError = false
        runOnUiThread { renderStatus() }
    }

    /**
     * Mutes the open group session's group (M6 step 63
     * — docs/M6-MUTE-GROUP.md): one tap on the session
     * view's MUTE button — the group mute's one-tap
     * rule, the resident profile's rule (step 53), not
     * the leave's two-tap arm: muting is reversible
     * from the mute-list view, leaving is not. The
     * local set joins at once (the suppression is
     * immediate), the session and its notices drop at
     * once, and the view falls back to the session
     * list — the session is gone, so the pixels
     * provider reads no dead view. The membership
     * stays: muting is not leaving, and the group
     * still lists in the membership view. A failed
     * grid send still mutes locally — the suppression
     * is local and immediate — and the status names
     * the unsynced mute ("NOT SYNCED"), never
     * silently. An already-muted group answers
     * "ALREADY MUTED" and sends nothing: the button
     * reads "MUTED" then, and this is the answer for
     * a tap that lands anyway. No session sends
     * nothing, silently (there is no group to mute).
     * The leave arm's pending mark goes with the
     * view, like BACK (M6 step 54): a live confirm
     * never carries into another session.
     */
    private fun muteGroupFromSession() {
        val sessionId = groupSessionId ?: return
        val session = groupLog.session(sessionId) ?: return
        val groupId = session.groupId
        val name = session.displayName()
        if (mutedObjects.isGroupMuted(groupId)) {
            groupStatus = "ALREADY MUTED"
            groupStatusError = false
            return
        }
        mutedObjects = mutedObjects.muteGroup(groupId)
        mutedGroupNames = mutedGroupNames + (groupId to name)
        groupLog = groupLog.withoutGroup(groupId)
        groupNotices = groupNotices.withoutGroup(groupId)
        groupSessionId = null
        groupLeave = groupLeave.clearPending()
        val synced = regionConnect?.muteGroup(groupId, name) ?: false
        unsyncedMuteIds = if (synced) unsyncedMuteIds - groupId else unsyncedMuteIds + groupId
        muteStatus = name
        groupStatus = if (synced) "MUTED ${name.uppercase()}"
            else "MUTED ${name.uppercase()} (NOT SYNCED)"
        groupStatusError = false
        runOnUiThread { renderStatus() }
    }

    /**
     * Writes a classified payment notice onto the profile
     * view's status line (M6, step 49) — UI thread only.
     * Only when the profile is open on the peer the notice
     * names: a confirmation landing while another peer's
     * profile is up (or none is) stays on the flat status
     * line only, never on the wrong peer's view. The name
     * resolves from the display-name cache ("Resident"
     * while unresolved — the profile view's own
     * discipline).
     */
    private fun showPaymentOnProfile(notice: PayNotice, peerId: UUID, error: Boolean) {
        if (!profileOpen || profilePeer != peerId) return
        profileStatus = payNoticeLine(notice, { id ->
            regionConnect?.displayNames?.names?.get(id) ?: "Resident"
        }) ?: ""
        profileStatusError = error
    }

    /**
     * Writes a classified purchase notice onto the object
     * inspector's status line (M6, step 95) — UI thread
     * only. Only when the inspector is open on the object
     * the notice names: a confirmation landing while
     * another object's inspector is up (or none is) stays
     * on the flat status line only, never on the wrong
     * object's view. The name rides the pending buy (the
     * name as the wearer saw it when they confirmed), so
     * no lookup is needed.
     */
    private fun showBuyOnInspect(notice: BuyNotice, objectId: UUID) {
        if (!inspectOpen || inspectObjectId != objectId) return
        inspectStatus = buyNoticeLine(notice) ?: ""
        inspectStatusError = notice is BuyNotice.Failed
    }

    /**
     * Writes a classified object-pay notice onto the object
     * inspector's status line (M6, step 109) — UI thread
     * only. Only when the inspector is open on the object
     * the notice names: a confirmation landing while
     * another object's inspector is up (or none is) stays
     * on the flat status line only, never on the wrong
     * object's view. The amount and the name ride the
     * pending object payment (the name as the wearer saw
     * it when they confirmed), so no lookup is needed.
     */
    private fun showObjectPayOnInspect(notice: ObjectPayNotice, objectId: UUID) {
        if (!inspectOpen || inspectObjectId != objectId) return
        inspectStatus = objectPayNoticeLine(notice) ?: ""
        inspectStatusError = notice is ObjectPayNotice.Failed
    }

    /**
     * Writes a classified payment notice onto the membership
     * detail's status line (M6, step 59) — UI thread only.
     * Only when the membership detail is open on the group
     * the notice names: a confirmation landing while
     * another group's detail is up (or none is) stays on
     * the flat status line only, never on the wrong group's
     * view. The name resolves from the live membership
     * ("Group chat" when the group left the list — the
     * list's own fallback discipline). A group dividend
     * landing while its group's detail is open (M6 step
     * 111 — docs/M6-GROUP-DIVIDEND.md) names the group
     * through [groupDividendName] instead — the same
     * membership-first chain the flat line reads — so the
     * detail reads "L$ 50 FROM Builders Guild", never
     * "L$ 50 FROM Resident". The profile view's
     * [showPaymentOnProfile] is called beside this one for
     * every notice — each no-ops unless its own view is
     * open on that id, so a group notice never writes onto
     * a resident's profile and a resident notice never
     * writes onto a group's detail.
     */
    private fun showPaymentOnMembership(notice: PayNotice, groupId: UUID, error: Boolean) {
        if (!groupMembershipOpen || membershipGroupId != groupId) return
        membershipStatus = payNoticeLine(notice, { id ->
            groupMembership.member(id)?.displayName() ?: "Group chat"
        }, groupName = ::groupDividendName) ?: ""
        membershipStatusError = error
    }

    /**
     * Sends the group draft (M6 step 6) — loop thread. The draft
     * parses to a send ([GroupSend.parse]); a blank draft sends
     * nothing and says so on the view's status line; a send with
     * nowhere to go (not connected) says so too. A sent line is
     * logged at once in the session (the simulator does not
     * echo group sends back) and the draft clears — the wearer
     * sees the line in the session, which is the confirmation.
     * The send itself rides the circuit's thread-safe `send`
     * (atomic sequence + channel), so the loop thread may call
     * it; the log write is one volatile swap, like the region
     * scope's own appends.
     */
    private fun sendGroupDraft() {
        val sessionId = groupSessionId ?: return
        val session = groupLog.session(sessionId) ?: return
        val send = GroupSend.parse(sessionId, session.groupId, groupDraft)
        if (send == null) {
            groupStatus = "NOTHING TO SEND"
            groupStatusError = false
            return
        }
        val sent = regionConnect?.sendGroupMessage(
            send.sessionId, send.groupId, send.text, viewerSession?.avatarName ?: "",
        ) ?: false
        if (!sent) {
            groupStatus = "NOT CONNECTED"
            groupStatusError = true
            return
        }
        groupLog = groupLog.appendOwn(send.sessionId, send.groupId, send.text, viewerSession?.avatarName ?: "")
        groupDraft = ""
        groupCursor = 0
        groupStatus = ""
        groupStatusError = false
    }

    /**
     * Load the inventory root's contents once (M6, step 13 —
     * docs/M6-INVENTORY.md): the subfolders + items over the
     * region's FetchInventoryDescendents2 capability, merged
     * into [inventory] wholesale (the trunk's rule — a
     * re-fetch replaces the folder's contents, so deleted
     * items disappear). Best-effort and silent: no root, an
     * already-loaded root, a caps map that never lands, a
     * region that does not offer the capability, or a failed
     * fetch all leave the skeleton standing — the inventory
     * view retries on open. The caps land on the connect
     * scope's caps job just after connect() returns
     * Connected, so the wait is for the caps map itself
     * (bounded — 15 s): once the map stands, the answer is
     * final, offered or not. The inventory is per-account, so
     * a root loaded once stays loaded across region crossings;
     * a fresh login replaces [inventory] and loads its own
     * root. Runs on the region scope, never the UI thread.
     */
    private suspend fun loadInventoryRoot(rc: RegionConnect) {
        val root = inventory.rootId ?: return
        if (root in inventory.state.loaded) return
        var waited = 0
        while (rc.capabilities.isEmpty() && waited < 60) {
            delay(250)
            waited++
        }
        val contents = try {
            rc.fetchInventoryFolder(root)
        } catch (_: Exception) {
            return
        } ?: return
        inventory = inventory.withContents(contents)
    }

    /**
     * Loads the Current Outfit Folder's contents (M6,
     * step 18 — docs/M6-INVENTORY.md): one
     * FetchInventoryDescendents2 POST for the folder the
     * skeleton names with `typeDefault == 46`
     * ([COF_FOLDER_TYPE]), so the worn attachments this
     * login did not rez resolve to their inventory item
     * ids ([VrOutfit.fromContents] — the COF holds links
     * to everything worn, and a link's `asset_id` is the
     * worn item's id). No skeleton COF folder means no
     * fetch — the worn set stays this login's only, as
     * before. The fetch never merges into [inventory]:
     * its link rows must never appear in the inventory
     * view, where a tap would send the link's id as the
     * item id. Best-effort, like [loadInventoryRoot]: a
     * failed fetch leaves [outfit] empty and the view
     * marks only what this login rezzed. Runs on the
     * region scope, never the UI thread; called once per
     * login, right after [loadInventoryRoot].
     */
    private suspend fun loadOutfit(rc: RegionConnect) {
        val cof = inventory.folderByType(COF_FOLDER_TYPE) ?: return
        var waited = 0
        while (rc.capabilities.isEmpty() && waited < 60) {
            delay(250)
            waited++
        }
        val contents = try {
            rc.fetchInventoryFolder(cof)
        } catch (_: Exception) {
            return
        } ?: return
        outfit = VrOutfit.fromContents(contents.items)
    }

    /**
     * Opens one inventory folder in the inventory view (M6,
     * step 14 — docs/M6-INVENTORY.md): sets the open folder
     * (null is the root) and clears the view's status, then
     * fetches the folder's contents when they are not loaded
     * yet — the retry step 13 promised on open. The fetch runs
     * on the region scope, never the loop thread: while it is
     * in flight the view lists the subfolders the skeleton
     * already knows with "LOADING..." on the status line, and
     * the merge lands the items the frame it returns (the
     * pixels provider reads the live inventory each frame). A
     * failed fetch leaves the skeleton standing and says
     * "COULD NOT LOAD" — re-opening the folder retries. The
     * failure status only lands when the view still shows that
     * folder: a fetch for a folder the wearer already left
     * never writes on the new folder's view. Runs on the loop
     * thread; the fetch itself runs on the region scope.
     */
    private fun openInventoryFolder(folderId: UUID?) {
        inventoryFolderId = folderId
        inventoryStatus = ""
        inventoryStatusError = false
        if (folderId == null) return
        if (folderId in inventory.state.loaded) return
        val rc = regionConnect ?: return
        inventoryLoadingFolder = folderId
        regionScope.launch {
            val contents = try {
                rc.fetchInventoryFolder(folderId)
            } catch (_: Exception) {
                if (inventoryLoadingFolder == folderId) inventoryLoadingFolder = null
                if (inventoryFolderId == folderId) {
                    inventoryStatus = "COULD NOT LOAD"
                    inventoryStatusError = true
                }
                return@launch
            }
            if (inventoryLoadingFolder == folderId) inventoryLoadingFolder = null
            if (contents != null) {
                inventory = inventory.withContents(contents)
            }
        }
    }

    /**
     * Opens one folder in the notice-attachment picker (M6,
     * step 62) — `openInventoryFolder`'s shape for the
     * picker's own folder: the page resets, the picker's
     * status clears, and an unloaded folder fetches on
     * demand (the inventory view's rule — the fetch is
     * best-effort, a failure reads "COULD NOT LOAD" on the
     * picker's status line, and the folder's skeleton rows
     * still list meanwhile). A loaded folder opens at once
     * with no fetch; a null folder opens nothing. The
     * inventory view's open folder never moves: the picker
     * keeps its own.
     */
    private fun openNoticeAttachFolder(folderId: UUID?) {
        noticeAttachFolderId = folderId
        noticeAttachPage = 0
        noticeAttachStatus = ""
        noticeAttachStatusError = false
        if (folderId == null) return
        if (folderId in inventory.state.loaded) return
        val rc = regionConnect ?: return
        noticeAttachLoadingFolder = folderId
        regionScope.launch {
            val contents = try {
                rc.fetchInventoryFolder(folderId)
            } catch (_: Exception) {
                if (noticeAttachLoadingFolder == folderId) noticeAttachLoadingFolder = null
                if (noticeAttachFolderId == folderId) {
                    noticeAttachStatus = "COULD NOT LOAD"
                    noticeAttachStatusError = true
                }
                return@launch
            }
            if (noticeAttachLoadingFolder == folderId) noticeAttachLoadingFolder = null
            if (contents != null) {
                inventory = inventory.withContents(contents)
            }
        }
    }

    /**
     * Opens the first-life picture picker over the profile
     * view (M6, step 100 — docs/M6-OWN-PROFILE-FIRST-LIFE-PICTURE.md)
     * — loop thread. The picker opens at the Textures
     * system folder when the skeleton knows it, at the
     * inventory root otherwise — the wearer's textures may
     * live anywhere, and the picker navigates like the
     * inventory view does. With no inventory at all the
     * profile says so instead of opening an empty picker
     * (the notice-attach picker's "NO INVENTORY" rule).
     * The hit test already gated on our own profile with
     * the first-life tab showing, so the guards here are
     * the same rule restated, never a second decision.
     */
    private fun openFirstLifePicturePicker() {
        val peer = profilePeer ?: return
        if (peer != viewerSession?.agentUuid) return
        if (!profileShowFirstLife) return
        if (profiles.entryFor(peer) == null) return
        val folderId = inventory.folderByType(TEXTURES_FOLDER_TYPE) ?: inventory.rootId
        if (folderId == null) {
            profileStatus = "NO INVENTORY"
            profileStatusError = true
            return
        }
        firstLifePictureOpen = true
        firstLifePictureStatus = ""
        firstLifePictureStatusError = false
        openFirstLifePictureFolder(folderId)
    }

    /**
     * Opens one folder of the first-life picture picker
     * (M6, step 100) — loop thread. The notice-attach
     * folder opener's shape: the folder becomes the open
     * one, the page resets, and a folder whose contents
     * never landed fetches on demand through the region
     * connect — the fetch landing fills the picker's rows
     * the next frame, the same live-read discipline as the
     * inventory view. A failed fetch says so on the
     * picker's status line, and the rows stay what the
     * skeleton knew.
     */
    private fun openFirstLifePictureFolder(folderId: UUID?) {
        firstLifePictureFolderId = folderId
        firstLifePicturePage = 0
        firstLifePictureStatus = ""
        firstLifePictureStatusError = false
        if (folderId == null) return
        if (folderId in inventory.state.loaded) return
        val rc = regionConnect ?: return
        firstLifePictureLoadingFolder = folderId
        regionScope.launch {
            val contents = try {
                rc.fetchInventoryFolder(folderId)
            } catch (_: Exception) {
                if (firstLifePictureLoadingFolder == folderId) firstLifePictureLoadingFolder = null
                if (firstLifePictureFolderId == folderId) {
                    firstLifePictureStatus = "COULD NOT LOAD"
                    firstLifePictureStatusError = true
                }
                return@launch
            }
            if (firstLifePictureLoadingFolder == folderId) firstLifePictureLoadingFolder = null
            if (contents != null) {
                inventory = inventory.withContents(contents)
            }
        }
    }

    /**
     * Pictures the picked texture as our own first-life
     * picture (M6, step 100) — loop thread. The pick is
     * the send, the publish toggles' one-tap shape: the
     * region connect's `updateOwnProfileFirstLifePicture`
     * (a reliable AvatarPropertiesUpdate, Low 174, the
     * whole record back with only the first-life picture
     * new) goes out, the cached entry's picture id updates
     * in place so the box fetches the new picture the same
     * frame, the picker closes, and the profile says
     * "PICTURE SAVED" — then the profile re-asks, so the
     * panel shows the grid's record once it lands (the
     * dataserver sends no reply to an update). A pick of
     * the picture the grid already shows refuses with
     * "PICTURE UNCHANGED" and the picker stays open; a
     * send with nowhere to go says "NOT CONNECTED" and the
     * picker stays open too; a tap while a request is
     * already in flight is inert — the publish toggle's
     * guard — so a second pick can never stack two
     * updates on one record.
     */
    private fun setFirstLifePictureFromPicker(pick: FirstLifePicturePick) {
        val peer = profilePeer ?: return
        if (peer != viewerSession?.agentUuid) return
        val entry = profiles.entryFor(peer)
        if (entry == null) {
            firstLifePictureStatus = "NO PROFILE LOADED"
            firstLifePictureStatusError = true
            return
        }
        val refusal = validateFirstLifePicture(entry, pick.assetId)
        if (refusal != null) {
            firstLifePictureStatus = refusal
            firstLifePictureStatusError = true
            return
        }
        if (profiles.isLoading(peer)) return
        val sent = regionConnect?.updateOwnProfileFirstLifePicture(entry, pick.assetId) ?: false
        if (!sent) {
            firstLifePictureStatus = "NOT CONNECTED"
            firstLifePictureStatusError = true
            return
        }
        profiles = profiles.withEntry(entry.copy(flImageId = pick.assetId))
        firstLifePictureOpen = false
        firstLifePictureFolderId = null
        firstLifePicturePage = 0
        firstLifePictureStatus = ""
        firstLifePictureStatusError = false
        firstLifePictureLoadingFolder = null
        profileStatus = "PICTURE SAVED"
        profileStatusError = false
        profiles = profiles.markLoading(peer)
        regionConnect?.requestProfile(peer)
    }

    /**
     * Opens the profile picture picker over the profile
     * view (M6, step 101 — docs/M6-OWN-PROFILE-PICTURE.md)
     * — the first-life picture picker's shape, on the
     * profile picture instead of the first-life one: the
     * picker opens at the Textures system folder when the
     * skeleton knows it, at the inventory root otherwise —
     * the wearer's textures may live anywhere, and the
     * picker navigates like the inventory view does. With
     * no inventory at all the profile says so instead of
     * opening an empty picker (the notice-attach picker's
     * "NO INVENTORY" rule). The hit test already gated on
     * our own profile with the profile tab showing, so the
     * guards here are the same rule restated, never a
     * second decision.
     */
    private fun openProfilePicturePicker() {
        val peer = profilePeer ?: return
        if (peer != viewerSession?.agentUuid) return
        if (profileShowFirstLife) return
        if (profiles.entryFor(peer) == null) return
        val folderId = inventory.folderByType(TEXTURES_FOLDER_TYPE) ?: inventory.rootId
        if (folderId == null) {
            profileStatus = "NO INVENTORY"
            profileStatusError = true
            return
        }
        profilePictureOpen = true
        profilePictureStatus = ""
        profilePictureStatusError = false
        openProfilePictureFolder(folderId)
    }

    /**
     * Opens one folder of the profile picture picker
     * (M6, step 101) — loop thread. The notice-attach
     * folder opener's shape: the folder becomes the open
     * one, the page resets, and a folder whose contents
     * never landed fetches on demand through the region
     * connect — the fetch landing fills the picker's rows
     * the next frame, the same live-read discipline as the
     * inventory view. A failed fetch says so on the
     * picker's status line, and the rows stay what the
     * skeleton knew.
     */
    private fun openProfilePictureFolder(folderId: UUID?) {
        profilePictureFolderId = folderId
        profilePicturePage = 0
        profilePictureStatus = ""
        profilePictureStatusError = false
        if (folderId == null) return
        if (folderId in inventory.state.loaded) return
        val rc = regionConnect ?: return
        profilePictureLoadingFolder = folderId
        regionScope.launch {
            val contents = try {
                rc.fetchInventoryFolder(folderId)
            } catch (_: Exception) {
                if (profilePictureLoadingFolder == folderId) profilePictureLoadingFolder = null
                if (profilePictureFolderId == folderId) {
                    profilePictureStatus = "COULD NOT LOAD"
                    profilePictureStatusError = true
                }
                return@launch
            }
            if (profilePictureLoadingFolder == folderId) profilePictureLoadingFolder = null
            if (contents != null) {
                inventory = inventory.withContents(contents)
            }
        }
    }

    /**
     * Pictures the picked texture as our own profile
     * picture (M6, step 101) — loop thread. The pick is
     * the send, the publish toggles' one-tap shape: the
     * region connect's `updateOwnProfilePicture`
     * (a reliable AvatarPropertiesUpdate, Low 174, the
     * whole record back with only the profile picture
     * new) goes out, the cached entry's picture id updates
     * in place so the box fetches the new picture the same
     * frame, the picker closes, and the profile says
     * "PICTURE SAVED" — then the profile re-asks, so the
     * panel shows the grid's record once it lands (the
     * dataserver sends no reply to an update). A pick of
     * the picture the grid already shows refuses with
     * "PICTURE UNCHANGED" and the picker stays open; a
     * send with nowhere to go says "NOT CONNECTED" and the
     * picker stays open too; a tap while a request is
     * already in flight is inert — the publish toggle's
     * guard — so a second pick can never stack two
     * updates on one record.
     */
    private fun setProfilePictureFromPicker(pick: ProfilePicturePick) {
        val peer = profilePeer ?: return
        if (peer != viewerSession?.agentUuid) return
        val entry = profiles.entryFor(peer)
        if (entry == null) {
            profilePictureStatus = "NO PROFILE LOADED"
            profilePictureStatusError = true
            return
        }
        val refusal = validateProfilePicture(entry, pick.assetId)
        if (refusal != null) {
            profilePictureStatus = refusal
            profilePictureStatusError = true
            return
        }
        if (profiles.isLoading(peer)) return
        val sent = regionConnect?.updateOwnProfilePicture(entry, pick.assetId) ?: false
        if (!sent) {
            profilePictureStatus = "NOT CONNECTED"
            profilePictureStatusError = true
            return
        }
        profiles = profiles.withEntry(entry.copy(imageId = pick.assetId))
        profilePictureOpen = false
        profilePictureFolderId = null
        profilePicturePage = 0
        profilePictureStatus = ""
        profilePictureStatusError = false
        profilePictureLoadingFolder = null
        profileStatus = "PICTURE SAVED"
        profileStatusError = false
        profiles = profiles.markLoading(peer)
        regionConnect?.requestProfile(peer)
    }

    /**
     * Whether the profile picture picker's "CLEAR PICTURE"
     * row shows (M6, step 102) — exactly while the open
     * profile pictures one: the cached entry's `imageId`
     * is not the zero id. The picker opens only on our
     * own profile with a record on show, so a null peer
     * or a missing entry reads as no picture to clear —
     * the row never appears, never a no-op. The pixels
     * provider, the NEXT page count and the row dispatch
     * all read this one helper, so the rendered rows and
     * the tapped rows can never disagree about the row.
     */
    private fun profilePictureClearVisible(): Boolean {
        val entry = profilePeer?.let { profiles.entryFor(it) } ?: return false
        return entry.imageId != UUID(0, 0)
    }

    /**
     * Whether the first-life picture picker's "CLEAR
     * PICTURE" row shows (M6, step 102) — exactly while
     * the open profile pictures a first-life one: the
     * cached entry's `flImageId` is not the zero id. The
     * profile tab's rule, on the first-life field.
     */
    private fun firstLifePictureClearVisible(): Boolean {
        val entry = profilePeer?.let { profiles.entryFor(it) } ?: return false
        return entry.flImageId != UUID(0, 0)
    }

    /**
     * Clears our own profile picture from its picker (M6,
     * step 102 — docs/M6-OWN-PROFILE-PICTURE-CLEAR.md) —
     * loop thread. The clear is the send, the publish
     * toggles' one-tap shape: the region connect's
     * `clearOwnProfilePicture` (a reliable
     * AvatarPropertiesUpdate, Low 174, the whole record
     * back with only the profile picture zeroed) goes
     * out, the cached entry's picture id updates in place
     * so the box reads NO PICTURE the same frame, the
     * picker closes, and the profile says "PICTURE
     * CLEARED" — then the profile re-asks, so the panel
     * shows the grid's record once it lands (the
     * dataserver sends no reply to an update). A clear of
     * a picture already gone refuses with "NO PICTURE"
     * and the picker stays open; a send with nowhere to
     * go says "NOT CONNECTED" and the picker stays open
     * too; a tap while a request is already in flight is
     * inert — the publish toggle's guard — so a second
     * clear can never stack two updates on one record.
     */
    private fun clearProfilePictureFromPicker() {
        val peer = profilePeer ?: return
        if (peer != viewerSession?.agentUuid) return
        val entry = profiles.entryFor(peer)
        if (entry == null) {
            profilePictureStatus = "NO PROFILE LOADED"
            profilePictureStatusError = true
            return
        }
        val refusal = validateClearProfilePicture(entry)
        if (refusal != null) {
            profilePictureStatus = refusal
            profilePictureStatusError = true
            return
        }
        if (profiles.isLoading(peer)) return
        val sent = regionConnect?.clearOwnProfilePicture(entry) ?: false
        if (!sent) {
            profilePictureStatus = "NOT CONNECTED"
            profilePictureStatusError = true
            return
        }
        profiles = profiles.withEntry(entry.copy(imageId = UUID(0, 0)))
        profilePictureOpen = false
        profilePictureFolderId = null
        profilePicturePage = 0
        profilePictureStatus = ""
        profilePictureStatusError = false
        profilePictureLoadingFolder = null
        profileStatus = "PICTURE CLEARED"
        profileStatusError = false
        profiles = profiles.markLoading(peer)
        regionConnect?.requestProfile(peer)
    }

    /**
     * Clears our own first-life picture from its picker
     * (M6, step 102 — docs/M6-OWN-PROFILE-PICTURE-CLEAR.md)
     * — loop thread. The profile picture clear's shape,
     * on the first-life field: the region connect's
     * `clearOwnFirstLifePicture` (a reliable
     * AvatarPropertiesUpdate, Low 174, the whole record
     * back with only the first-life picture zeroed) goes
     * out, the cached entry's first-life picture id
     * updates in place so the box reads NO PICTURE the
     * same frame, the picker closes, and the profile says
     * "PICTURE CLEARED" — then the profile re-asks. A
     * clear of a picture already gone refuses with "NO
     * PICTURE" and the picker stays open; a send with
     * nowhere to go says "NOT CONNECTED" and the picker
     * stays open too; a tap while a request is already in
     * flight is inert.
     */
    private fun clearFirstLifePictureFromPicker() {
        val peer = profilePeer ?: return
        if (peer != viewerSession?.agentUuid) return
        val entry = profiles.entryFor(peer)
        if (entry == null) {
            firstLifePictureStatus = "NO PROFILE LOADED"
            firstLifePictureStatusError = true
            return
        }
        val refusal = validateClearFirstLifePicture(entry)
        if (refusal != null) {
            firstLifePictureStatus = refusal
            firstLifePictureStatusError = true
            return
        }
        if (profiles.isLoading(peer)) return
        val sent = regionConnect?.clearOwnFirstLifePicture(entry) ?: false
        if (!sent) {
            firstLifePictureStatus = "NOT CONNECTED"
            firstLifePictureStatusError = true
            return
        }
        profiles = profiles.withEntry(entry.copy(flImageId = UUID(0, 0)))
        firstLifePictureOpen = false
        firstLifePictureFolderId = null
        firstLifePicturePage = 0
        firstLifePictureStatus = ""
        firstLifePictureStatusError = false
        firstLifePictureLoadingFolder = null
        profileStatus = "PICTURE CLEARED"
        profileStatusError = false
        profiles = profiles.markLoading(peer)
        regionConnect?.requestProfile(peer)
    }

    /**
     * Answers one inventory offer (M6 step 9) — loop thread.
     * The answer rides the region connect's
     * `answerInventoryOffer` (dialog 5 / 6, or 10 / 11 for a
     * task offer, on the offer's session id, the offer's own
     * binary bucket echoed back). An unknown session, an
     * already-answered offer, or a send with nowhere to go (not
     * connected) sends nothing — the first two say nothing (the
     * tap was on a dimmed button), the last says so on the
     * view's status line. A sent answer is marked at once in
     * the log, so the unanswered count drops offer by offer and
     * the buttons dim — the wearer sees the answer in the
     * offer, which is the confirmation. The send itself rides
     * the circuit's thread-safe `send` (atomic sequence +
     * channel), so the loop thread may call it; the log write
     * is one volatile swap, like the region scope's own
     * appends.
     */
    private fun answerOffer(sessionId: UUID, accept: Boolean) {
        val entry = offerLog.entry(sessionId) ?: return
        if (entry.isAnswered) return
        val sent = regionConnect?.answerInventoryOffer(
            entry, accept, viewerSession?.avatarName ?: "",
        ) ?: false
        if (!sent) {
            offerStatus = "NOT CONNECTED"
            offerStatusError = true
            return
        }
        offerLog = offerLog.markAnswered(sessionId, accept)
        offerStatus = if (accept) "ACCEPTED" else "DECLINED"
        offerStatusError = false
    }

    /**
     * Sends the composer's notice (M6, step 61) — loop
     * thread. The draft validates first ([noticeSendRefusal]):
     * a blank subject or a blank body sends nothing and
     * says which half is missing on the composer's status
     * line (not red — the draft is unfinished, not wrong).
     * A send with nowhere to go (not connected) says so,
     * red, and the composer stays open with the draft
     * standing. A sent notice closes the composer, clears
     * the drafts, and says "SENT — <subject>" on the list's
     * status line — and the list is re-fetched, so the new
     * notice joins it from the grid's reply (the inventory
     * give's rule: only the grid knows the new id). The
     * grid's dialog-32 push of our own notice joins the list
     * the same way, when it comes. The picked attachment
     * (M6, step 62) rides the send's bucket and clears with
     * it — a failed send keeps it, so the wearer retries
     * with the same attachment instead of picking it again.
     * The send itself rides the circuit's thread-safe `send`,
     * so the loop thread may call it; the store write is one
     * volatile swap, like the region scope's own appends.
     */
    private fun sendGroupNoticeFromComposer() {
        val groupId = noticesGroupId
        if (groupId == null) {
            noticeComposeStatus = "NO GROUP OPEN"
            noticeComposeStatusError = true
            return
        }
        val refusal = noticeSendRefusal(noticeSubjectDraft, noticeBodyDraft)
        if (refusal != null) {
            noticeComposeStatus = refusal
            noticeComposeStatusError = false
            return
        }
        val sent = regionConnect?.sendGroupNotice(
            groupId, noticeSubjectDraft, noticeBodyDraft, viewerSession?.avatarName ?: "",
            attachmentItemId = noticeAttachment?.itemId,
        ) ?: false
        if (!sent) {
            noticeComposeStatus = "NOT CONNECTED"
            noticeComposeStatusError = true
            return
        }
        val subject = noticeSubjectDraft.trim()
        noticeComposeOpen = false
        noticeSubjectDraft = ""
        noticeSubjectCursor = 0
        noticeBodyDraft = ""
        noticeBodyCursor = 0
        noticeComposeStatus = ""
        noticeComposeStatusError = false
        // The attachment goes with the send (M6, step 62):
        // it rode this notice's bucket, and the picker with it.
        noticeAttachment = null
        noticeAttachOpen = false
        noticeAttachFolderId = null
        noticeAttachPage = 0
        noticeAttachStatus = ""
        noticeAttachStatusError = false
        noticeAttachLoadingFolder = null
        noticesStatus = "SENT — $subject"
        noticesStatusError = false
        noticesListsRequested = noticesListsRequested - groupId
        requestGroupNoticesFor(groupId, force = true)
    }

    /**
     * Answers one group notice's inventory attachment (M6,
     * step 58 — docs/M6-NOTICE-ATTACHMENT.md) — loop thread.
     * The answer rides the region connect's
     * `answerNoticeAttachment` (a reliable
     * ImprovedInstantMessage to the notice's group on the
     * notice's id — dialog 33 with the destination folder's
     * id in the bucket on accept, 34 with an empty bucket on
     * decline — the base's `respondToGroupNoticeAttachment`
     * shape). The destination is
     * `noticeAttachmentDestination` (the base's legacy
     * type-folder rule: the root's child folder carrying
     * the attachment's asset type, else any folder carrying
     * it, else the root). A notice with no attachment, one
     * already answered, or an accept with no inventory to
     * file into sends nothing — the first two say nothing
     * (the tap was on a dimmed button, or on no button at
     * all), the last says "NO INVENTORY" on the view's
     * status line, and a send with nowhere to go says
     * "NOT CONNECTED", red. A sent answer is marked at once
     * in the store, so the buttons dim — the wearer sees
     * the answer in the notice, which is the confirmation —
     * and an accept re-fetches the destination folder, so
     * the item joins the local inventory from the grid's
     * reply (the base's rule: only the grid knows the
     * item's new id). The send itself rides the circuit's
     * thread-safe `send`, so the loop thread may call it;
     * the store write is one volatile swap, like the region
     * scope's own appends.
     */
    private fun answerNoticeAttachment(notice: GroupNoticeEntry, accept: Boolean) {
        if (!notice.hasAttachment) return
        if (groupNotices.attachmentAnswer(notice.noticeId) != null) return
        val destination = if (accept) noticeAttachmentDestination(inventory, notice.attachmentAssetType) else null
        if (accept && destination == null) {
            noticesStatus = "NO INVENTORY"
            noticesStatusError = true
            return
        }
        val sent = regionConnect?.answerNoticeAttachment(
            notice, accept, destination, viewerSession?.avatarName ?: "",
        ) ?: false
        if (!sent) {
            noticesStatus = "NOT CONNECTED"
            noticesStatusError = true
            return
        }
        groupNotices = groupNotices.withAttachmentAnswered(notice.noticeId, accept)
        val name = noticeAttachmentDisplayName(notice)
        noticesStatus = if (accept) "TAKEN $name" else "DECLINED $name"
        noticesStatusError = false
        if (accept && destination != null) refetchInventoryFolder(destination)
    }

    /**
     * Answers one friend request (M6 step 11) — loop thread.
     * The answer rides the region connect's
     * `answerFriendshipOffer` (AcceptFriendship 297 carrying
     * the calling-card folder — the inventory's
     * `callingCardFolderId` (M6 step 12,
     * docs/M6-INVENTORY.md), the folder with `typeDefault
     * == 2`, then the inventory root, then the zero UUID —
     * or DeclineFriendship 298, on the request's session id
     * as the transaction id). An unknown session, an
     * already-answered request, or a send with nowhere to go
     * (not connected) sends nothing — the first two say
     * nothing (the tap was on a dimmed button), the last
     * says so on the view's status line. A sent answer is
     * marked at once in the log, so the unanswered count
     * drops request by request and the buttons dim — the
     * wearer sees the answer in the request, which is the
     * confirmation. The send itself rides the circuit's
     * thread-safe `send` (atomic sequence + channel), so the
     * loop thread may call it; the log write is one volatile
     * swap, like the region scope's own appends.
     */
    private fun answerFriend(sessionId: UUID, accept: Boolean) {
        val entry = friendLog.entry(sessionId) ?: return
        if (entry.isAnswered) return
        val sent = regionConnect?.answerFriendshipOffer(entry, accept, inventory.callingCardFolderId) ?: false
        if (!sent) {
            friendStatus = "NOT CONNECTED"
            friendStatusError = true
            return
        }
        friendLog = friendLog.markAnswered(sessionId, accept)
        friendStatus = if (accept) "ACCEPTED" else "DECLINED"
        friendStatusError = false
    }

    /**
     * Answers one teleport lure (M6, step 47 —
     * docs/M6-TELEPORT-LURE.md) — loop thread. The answer
     * rides the region connect's `answerTeleportLure` (an
     * accept is a reliable TeleportLureRequest, Low 71, on
     * the lure's session id; a decline sends no wire message
     * — the flat viewer's rule — so the connect reports it
     * sent without touching the circuit). An unknown session,
     * an already-answered lure, or a send with nowhere to go
     * (not connected) sends nothing — the first two say
     * nothing (the tap was on a dimmed button), the last
     * says so on the view's status line. A sent answer is
     * marked at once in the log, so the unanswered count
     * drops lure by lure and the buttons dim — the wearer
     * sees the answer in the lure, which is the
     * confirmation. An accept also writes the teleport
     * status ("ACCEPTED — TELEPORTING...") through
     * [setTeleportStatus], so the teleport view names the
     * in-flight move at once; the teleport listeners
     * (TeleportStart / Progress / Failed / Local, plus the
     * event queue's TeleportFinish) take the status over
     * from there. The send itself rides the circuit's
     * thread-safe `send` (atomic sequence + channel), so the
     * loop thread may call it; the log write is one volatile
     * swap, like the region scope's own appends.
     */
    private fun answerLure(sessionId: UUID, accept: Boolean) {
        val entry = lureLog.entry(sessionId) ?: return
        if (entry.isAnswered) return
        val sent = regionConnect?.answerTeleportLure(entry, accept) ?: false
        if (!sent) {
            lureStatus = "NOT CONNECTED"
            lureStatusError = true
            return
        }
        lureLog = lureLog.markAnswered(sessionId, accept)
        lureStatus = if (accept) "ACCEPTED" else "DECLINED"
        lureStatusError = false
        if (accept) {
            setTeleportStatus("ACCEPTED — TELEPORTING...", false)
        }
    }

    /**
     * Answers one group invitation (M6, step 51 —
     * docs/M6-GROUP-INVITES.md) — loop thread. An online
     * invitation's answer rides the region connect's
     * `answerGroupInvite` (a reliable ImprovedInstantMessage,
     * dialog 35 accept / 36 decline, on the invitation's
     * session id as the transaction id); an offline
     * invitation's answer rides the AcceptGroupInvite /
     * DeclineGroupInvite capability on the region scope
     * (`answerOfflineGroupInvite`), so its buttons stay dimmed
     * while the POST is in flight and a second tap in that
     * window sends nothing. An unknown session, an
     * already-answered invitation, or a send with nowhere to
     * go (not connected) sends nothing — the first two say
     * nothing (the tap was on a dimmed button), the last says
     * so on the view's status line; an offline answer that
     * never lands says "NOT SENT" the same way, and the entry
     * stays PENDING so the wearer can answer again. A sent
     * answer is marked at once in the log, so the unanswered
     * count drops invitation by invitation and the buttons dim
     * — the wearer sees the answer in the invitation, which is
     * the confirmation. The online send rides the circuit's
     * thread-safe `send` (atomic sequence + channel), so the
     * loop thread may call it; the log write is one volatile
     * swap, like the region scope's own appends.
     */
    private fun answerGroupInvite(sessionId: UUID, accept: Boolean) {
        val entry = groupInviteLog.entry(sessionId) ?: return
        if (entry.isAnswered) return
        if (sessionId in groupInviteAnswering) return
        if (entry.offline) {
            val rc = regionConnect
            if (rc == null) {
                groupInviteStatus = "NOT CONNECTED"
                groupInviteStatusError = true
                return
            }
            groupInviteAnswering = groupInviteAnswering + sessionId
            regionScope.launch {
                val ok = rc.answerOfflineGroupInvite(entry, accept)
                groupInviteAnswering = groupInviteAnswering - sessionId
                if (!ok) {
                    groupInviteStatus = "NOT SENT"
                    groupInviteStatusError = true
                    runOnUiThread { renderStatus() }
                    return@launch
                }
                groupInviteLog = groupInviteLog.markAnswered(sessionId, accept)
                groupInviteStatus = if (accept) "ACCEPTED" else "DECLINED"
                groupInviteStatusError = false
                runOnUiThread { renderStatus() }
            }
            return
        }
        val sent = regionConnect?.answerGroupInvite(entry, accept) ?: false
        if (!sent) {
            groupInviteStatus = "NOT CONNECTED"
            groupInviteStatusError = true
            return
        }
        groupInviteLog = groupInviteLog.markAnswered(sessionId, accept)
        groupInviteStatus = if (accept) "ACCEPTED" else "DECLINED"
        groupInviteStatusError = false
    }

    /**
     * Wears — or detaches — one inventory item from the
     * inventory view (M6 step 15 — docs/M6-INVENTORY.md),
     * loop thread. An attachable object (`invType == 6`)
     * opens the attachment-point picker (M6 step 17) when
     * this login has not rezzed it yet — the wearer picks
     * the point (DEFAULT is the old one-tap wear at point
     * 0) and the picker's row wears it there through the
     * region connect's `wearAttachment`
     * (RezSingleAttachmentFromInv, Low 395); one this login
     * already rezzed detaches through `detachAttachment`
     * (DetachAttachmentIntoInv, Low 397) instead — the same
     * tap toggles it off, so the wearer takes off what they
     * put on from the same row. A clothing / body-part item
     * (M6 step 16) toggles in the wearables set instead: the
     * tap sends the full set with the item added — or
     * removed, when it is already worn — through the region
     * connect's `sendWearables` (AgentIsNowWearing, Low
     * 383), and the grid's echo replaces the set wholesale;
     * an item with no known wearable slot says "NO SLOT" and
     * sends nothing. Anything else unwearable says "NOT
     * WEARABLE" — both refusals, red — and neither sends
     * anything. An animation item (M6 step 33) never reaches
     * the wear dispatch at all: the tap plays or stops it
     * through `toggleAnimation` instead, and the row's
     * " (PLAYING)" mark follows the simulator's echo, not
     * the tap. A gesture item (M6 step 34) never reaches it
     * either: the tap activates or deactivates it through
     * `toggleGesture` instead, and the row's " (ACTIVE)"
     * mark follows this login's own record — the grid sends
     * no gesture-active echo. The worn record is marked only after the
     * send returns true, so a send with nowhere to go ("NOT
     * CONNECTED", red) never reads as worn or detached. The
     * send itself rides the circuit's thread-safe `send`, so
     * the loop thread may call it; the worn write is one
     * volatile swap, like the region scope's own appends.
     * The view stays open — the wearer sees the row gain (or
     * lose) its " (WORN)" mark on the next frame, and the
     * worn mesh follows through the existing
     * WornMeshAttachments resolver when the grid's
     * appearance update lands.
     */
    private fun wearItem(item: InventoryItem) {
        // An animation item plays or stops instead of
        // wearing (M6 step 33 — docs/M6-ANIMATIONS.md): the
        // tap toggles it through the region connect, and the
        // row's " (PLAYING)" mark follows the simulator's
        // echo. Without this branch an animation would fall
        // through to "NOT WEARABLE", because no wear kind
        // claims it.
        if (animationEntryOf(item) != null) {
            toggleAnimation(item)
            return
        }
        // A gesture item activates or deactivates instead
        // of wearing (M6 step 34 — docs/M6-GESTURES.md):
        // the tap toggles it through the region connect,
        // and the row's " (ACTIVE)" mark follows this
        // login's own record — the grid sends no
        // gesture-active echo. Without this branch a
        // gesture would fall through to "NOT WEARABLE",
        // because no wear kind claims it.
        if (gestureEntryOf(item) != null) {
            toggleGesture(item)
            return
        }
        when (wearKindOf(item)) {
            WearKind.WEARABLE -> {
                val name = wearDisplayName(item)
                val typeCode = wearableTypeCodeOf(item)
                if (typeCode == null) {
                    inventoryStatus = "NO SLOT"
                    inventoryStatusError = true
                    return
                }
                val next = if (wearables.isWorn(item.id)) wearables.withoutWorn(item.id)
                else wearables.withWorn(item.id, typeCode)
                val sent = regionConnect?.sendWearables(next.toSendList()) ?: false
                if (!sent) {
                    inventoryStatus = "NOT CONNECTED"
                    inventoryStatusError = true
                    return
                }
                wearables = next
                inventoryStatus = if (wearables.isWorn(item.id)) "WEARING $name" else "REMOVED $name"
                inventoryStatusError = false
                return
            }
            WearKind.OTHER -> {
                inventoryStatus = "NOT WEARABLE"
                inventoryStatusError = true
                return
            }
            WearKind.ATTACHMENT -> Unit
        }
        val name = wearDisplayName(item)
        if (wear.isWorn(item.id) || outfit.isWornAttachment(item.id)) {
            val sent = regionConnect?.detachAttachment(item.id) ?: false
            if (!sent) {
                inventoryStatus = "NOT CONNECTED"
                inventoryStatusError = true
                return
            }
            wear = wear.withoutWorn(item.id)
            outfit = outfit.withoutWorn(item.id)
            inventoryStatus = "DETACHED $name"
            inventoryStatusError = false
            return
        }
        // Not worn yet: the point picker (M6 step 17) — the
        // wearer picks the point instead of the item rezzing
        // at its default; DEFAULT on the picker is the old
        // one-tap wear. The picker replaces the folder list
        // until a point is picked or BACK closes it.
        pointPickerItem = item
        pointPickerPage = 0
        inventoryStatus = ""
        inventoryStatusError = false
    }

    /**
     * Deletes one inventory item from the inventory view
     * (M6 step 38 — docs/M6-INVENTORY.md), loop thread,
     * after the delete arm's confirming second tap. The
     * send goes first: a failed send keeps the item — and
     * the pending mark with it, so the wearer can retry —
     * and only a send that returned true drops the local
     * record (the step-37 unmute rule). The drop covers
     * every local set the item can stand in — the folder's
     * items, the worn attachments, the worn clothing, the
     * outfit's pre-login attachments, the active gestures,
     * the playing animations by asset id — so no row keeps
     * marking a deleted item. The grid detaches a worn
     * attachment as a side effect of deleting its item,
     * which is why the worn sets drop here too.
     */
    /**
     * Removes one friend from the friends list (M6 step 50 —
     * docs/M6-FRIENDS-LIST.md), loop thread. The removal goes
     * out through the region connect's `removeFriend`
     * (reliable TerminateFriendship, Low 300, carrying the
     * ex-friend's id — the base's `ViewerSession.removeFriend`,
     * U-16). An id that is not a friend sends nothing (the
     * base's guard — there is no friendship to end), and a
     * send with nowhere to go says "NOT CONNECTED", red, and
     * sends nothing, leaving the arm latched so the wearer
     * retries from the same row. The local record drops only
     * when the send returns true (the step-38 delete rule),
     * the pending mark clears, and the status names the
     * removal ("REMOVED <name>") — the grid deletes both
     * sides, and its TerminateFriendship to the other viewer
     * is the only confirmation the protocol sends.
     */
    private fun removeFriend(friendId: UUID, friendName: String) {
        if (friendId !in friends.entries) {
            friendListStatus = "NOT A FRIEND"
            friendListStatusError = true
            return
        }
        val sent = regionConnect?.removeFriend(friendId) ?: false
        if (!sent) {
            friendListStatus = "NOT CONNECTED"
            friendListStatusError = true
            return
        }
        friends = friends.withoutFriend(friendId)
        friendRemove = friendRemove.clearPending()
        friendListStatus = "REMOVED $friendName"
        friendListStatusError = false
    }

    /**
     * Opens the friend-rights editor for [friendId] (M6 step
     * 88 — docs/M6-FRIEND-RIGHTS.md), loop thread. The draft
     * seeds from the friend's stored rights — the last echo's
     * truth — and the RIGHTS arm disarms with the open (the
     * arm did its job), like the REMOVE arm disarming when a
     * row opens its thread. An id that is not on the list
     * opens nothing: the wearer stays on the list, never a
     * dead editor — the row came from the live list, so this
     * only fires when a fresh login cleared the list under
     * the view.
     */
    private fun openFriendRights(friendId: UUID) {
        val entry = friends.entries[friendId] ?: return
        friendRightsDraft = FriendRightsDraft.fromEntry(entry)
        friendRightsStatus = ""
        friendRightsStatusError = false
        friendRightsArmed = false
        friendRemove = FriendRemove.EMPTY
    }

    /**
     * Sends the open rights draft (M6 step 88 —
     * docs/M6-FRIEND-RIGHTS.md), loop thread. The draft goes
     * out through the region connect's `setFriendRights`
     * (reliable GrantUserRights, Low 320, carrying the
     * friend's id + the whole new set — the base's
     * `ViewerSession.setFriendRights`, U-16). An unchanged
     * draft refuses ("RIGHTS UNCHANGED") instead of sending
     * a no-op, and a send with nowhere to go says "NOT
     * CONNECTED", red, leaving the draft standing so the
     * wearer retries from the same editor. A successful send
     * closes the editor and says "RIGHTS SENT" on the list's
     * status line — the local record follows the echo, never
     * the send, so the list shows the old rights until the
     * grid's ChangeUserRights answers (see the
     * onFriendRightsChanged listener).
     */
    private fun applyFriendRights() {
        val draft = friendRightsDraft ?: return
        if (!draft.differs) {
            friendRightsStatus = "RIGHTS UNCHANGED"
            friendRightsStatusError = false
            return
        }
        val sent = regionConnect?.setFriendRights(draft.friendId, draft.draft) ?: false
        if (!sent) {
            friendRightsStatus = "NOT CONNECTED"
            friendRightsStatusError = true
            return
        }
        friendRightsDraft = null
        friendRightsArmed = false
        friendListStatus = "RIGHTS SENT"
        friendListStatusError = false
    }

    /**
     * Leave one group from the group session view (M6 step
     * 54 — docs/M6-GROUP-LEAVE.md) or the membership detail
     * (M6, step 55 — docs/M6-GROUP-MEMBERSHIP.md), loop
     * thread. The leave goes out through the region
     * connect's `leaveGroup`
     * (reliable LeaveGroupRequest, Low 347, carrying the
     * group id — the base's `ViewerSession.leaveGroup`). A
     * send with nowhere to go says "NOT CONNECTED", red, and
     * sends nothing, leaving the arm latched so the wearer
     * retries from the same session. A successful send
     * disarms the arm and marks the leave in flight — the
     * session drops only when the grid's LeaveGroupReply
     * answers success (see the `onLeaveGroupReply`
     * listener): the protocol sends a confirmation here, and
     * a refused leave must not silently lose the session.
     * The status names the send ("LEAVING <name>…") — the
     * reply names the outcome.
     */
    private fun leaveGroup(groupId: UUID, groupName: String) {
        val sent = regionConnect?.leaveGroup(groupId) ?: false
        if (!sent) {
            groupStatus = "NOT CONNECTED"
            groupStatusError = true
            return
        }
        groupLeave = GroupLeave.EMPTY
        leavingGroupId = groupId
        groupStatus = "LEAVING $groupName"
        groupStatusError = false
    }

    /**
     * Eject one member from one group from the member
     * detail (M6 step 69 — docs/M6-GROUP-MEMBER-EJECT.md),
     * loop thread. The eject goes out through the region
     * connect's `ejectGroupMember`
     * (reliable EjectGroupMemberRequest, Low 345, carrying
     * the group id + the one ejectee — the base's
     * `ViewerSession.ejectGroupMember`). A send with
     * nowhere to go says "NOT CONNECTED", red, and sends
     * nothing, leaving the arm latched so the wearer
     * retries from the same member. Ejecting ourselves is
     * refused at the connect (it returns false for our own
     * id — leaving is the way to remove ourselves), so the
     * status says "CANNOT EJECT YOURSELF", red, and the arm
     * disarms: retrying would fail the same way. A
     * successful send disarms the arm and marks the eject
     * in flight — the member drops only when the grid's
     * EjectGroupMemberReply answers success (see the
     * `onGroupMemberEjected` listener): the protocol sends
     * a confirmation here, and a refused eject must not
     * silently lose the member. The status names the send
     * ("EJECTING <name>…") — the reply names the outcome.
     */
    private fun ejectMember(groupId: UUID, memberId: UUID, memberName: String) {
        val sent = regionConnect?.ejectGroupMember(groupId, memberId) ?: false
        if (!sent) {
            if (memberId == viewerSession?.agentUuid) {
                memberEject = MemberEject.EMPTY
                membersStatus = "CANNOT EJECT YOURSELF"
            } else {
                membersStatus = "NOT CONNECTED"
            }
            membersStatusError = true
            return
        }
        memberEject = MemberEject.EMPTY
        ejectingMember = groupId to memberId
        membersStatus = "EJECTING $memberName"
        membersStatusError = false
    }

    /**
     * Opens the role picker for [openMember] (M6 step 72 —
     * docs/M6-GROUP-ROLE-ASSIGN.md) — loop thread, from the
     * member detail's ROLES button. The role list is asked
     * for when the group has none (the roles view's dedup,
     * [requestGroupRolesFor] — a group with a list opens
     * straight onto it, so re-opening never re-asks); a
     * send with nowhere to go (not connected) says so on
     * the picker's status line, so opening the picker again
     * retries it — a request that never went out never reads
     * as a list still coming.
     */
    private fun openRoleAssign(groupId: UUID, openMember: GroupMemberRow) {
        rolesAssignPage = 0
        membersStatus = ""
        membersStatusError = false
        rolesAssignOpen = true
        requestGroupRolesFor(groupId)
        if (!groupRoles.hasList(groupId) && groupId !in rolesListsRequested) {
            membersStatus = "COULD NOT LOAD"
            membersStatusError = true
        }
    }

    /**
     * Toggles [openMember] in or out of [role] (M6 step 72
     * — docs/M6-GROUP-ROLE-ASSIGN.md): a tap on a role this
     * login assigned removes them; a tap on any other role
     * adds them (the gesture toggle's rule). The grid sends
     * no reply, so the record follows the send (the
     * step-38 delete rule): a failed send changes nothing
     * and the status says so, because the grid still holds
     * the old membership. The status lives on the members
     * view — the picker is only there.
     */
    private fun toggleMemberRole(groupId: UUID, openMember: GroupMemberRow, role: GroupRoleRow) {
        val add = roleAssignments.assignOnTap(groupId, role.id, openMember.id)
        val sent = regionConnect?.assignGroupRole(groupId, role.id, openMember.id, add) ?: false
        if (!sent) {
            membersStatus = "NOT CONNECTED"
            membersStatusError = true
            return
        }
        roleAssignments = if (add) {
            roleAssignments.withAssigned(groupId, role.id, openMember.id)
        } else {
            roleAssignments.withRemoved(groupId, role.id, openMember.id)
        }
        membersStatus = if (add) {
            "ADDED ${openMember.displayName} TO ${role.name}"
        } else {
            "REMOVED ${openMember.displayName} FROM ${role.name}"
        }
        membersStatusError = false
    }

    /**
     * Toggle the group tag for [entry] (M6 step 56 —
     * docs/M6-GROUP-ACTIVATE.md): a tap on the active group
     * clears the tag (the zero UUID goes out, Lumiya's
     * deactivation), a tap on any other group makes that
     * one the tag. The grid sends no reply, so the record
     * follows the send (the step-38 delete rule): a failed
     * send changes nothing and the status says so, because
     * the grid still holds the old tag. The status lives
     * on the membership view — the tag button is only there.
     */
    private fun activateGroupFromMembership(entry: MembershipEntry) {
        val name = entry.displayName()
        if (activeGroup.isActive(entry.id)) {
            val sent = regionConnect?.activateGroup(GROUP_ACTIVATE_ZERO_UUID) ?: false
            if (!sent) {
                membershipStatus = "NOT CONNECTED"
                membershipStatusError = true
                return
            }
            activeGroup = activeGroup.deactivated()
            membershipStatus = "GROUP TAG OFF"
            membershipStatusError = false
            return
        }
        val sent = regionConnect?.activateGroup(entry.id) ?: false
        if (!sent) {
            membershipStatus = "NOT CONNECTED"
            membershipStatusError = true
            return
        }
        activeGroup = activeGroup.withActivated(entry.id)
        membershipStatus = "ACTIVE $name"
        membershipStatusError = false
    }

    /**
     * Flip whether [entry]'s notices reach us (M6 step 64 —
     * docs/M6-GROUP-NOTICE-TOGGLE.md): one tap, the record
     * following the send (the step-38 delete rule) — a
     * failed send changes nothing and the status says so,
     * because the grid still holds the old acceptance. The
     * status lives on the membership view — the toggle
     * button is only there.
     */
    private fun toggleGroupNotices(entry: MembershipEntry) {
        val name = entry.displayName()
        val next = !entry.acceptNotices
        // The listing flag rides from the membership (M6
        // step 65 — docs/M6-GROUP-LISTING.md): the caps
        // event's per-group flag, or true, the grid
        // default, while it never carried one — so a
        // group opted out of the profile listing is not
        // re-listed by toggling notices here.
        val sent = regionConnect?.setGroupAcceptNotices(entry.id, next, entry.listInProfile ?: true) ?: false
        if (!sent) {
            membershipStatus = "NOT CONNECTED"
            membershipStatusError = true
            return
        }
        groupMembership = groupMembership.withAcceptNotices(entry.id, next)
        membershipStatus = if (next) "NOTICES ON $name" else "NOTICES OFF $name"
        membershipStatusError = false
    }

    /**
     * Rename one group role from the role detail view (M6
     * step 73 — docs/M6-GROUP-ROLE-EDIT.md), loop thread.
     * The rename goes out through the region connect's
     * `renameGroupRole` (reliable GroupRoleUpdate, Low 378,
     * RC_UPDATE_ALL carrying the role's current title,
     * description and powers beside the new name). The
     * Everyone role, a blank draft or one equal to the
     * current name is refused with the reason on the status
     * line — no packet goes out — and a send with nowhere to
     * go says "NOT CONNECTED", red, and sends nothing,
     * leaving the draft standing so the wearer retries from
     * the same role. The local record takes the new name
     * only when the send returns true (the step-38 delete
     * rule), the draft drops with it, and the status names
     * the rename ("RENAMED <name>") the moment the send
     * succeeds. The detail stays open on the renamed role —
     * the listed join re-sorts it the same frame. The name
     * is trimmed to the wire's Variable 1 field here as well
     * as while typing, so the grid never sees a longer one.
     */
    private fun renameGroupRole(groupId: UUID, role: GroupRoleRow, newName: String) {
        val applied = newName.take(ROLE_NAME_MAX_LENGTH)
        val refusal = validateRoleRename(role, applied)
        if (refusal != null) {
            rolesStatus = refusal
            rolesStatusError = true
            return
        }
        val sent = regionConnect?.renameGroupRole(groupId, role, applied) ?: false
        if (!sent) {
            rolesStatus = "NOT CONNECTED"
            rolesStatusError = true
            return
        }
        groupRoles = groupRoles.withRenamed(groupId, role.id, applied)
        roleRenameDraft = ""
        roleRenameCursor = 0
        roleRenameRoleId = null
        rolesStatus = "RENAMED $applied"
        rolesStatusError = false
    }

    /**
     * Edit one group role's description from the role
     * detail view (M6 step 75 —
     * docs/M6-GROUP-ROLE-DESC-TITLE.md), loop thread. The
     * edit goes out through the region connect's
     * `editGroupRoleDescription` (reliable GroupRoleUpdate,
     * Low 378, RC_UPDATE_ALL carrying the role's current
     * name, title and powers beside the new description).
     * The Everyone role, an unchanged draft or a too-long
     * one is refused with the reason on the status line —
     * no packet goes out — and a send with nowhere to go
     * says "NOT CONNECTED", red, and sends nothing,
     * leaving the draft standing so the wearer retries
     * from the same role. A blank draft clears the
     * description — a real edit, not a refusal. The local
     * record takes the new description only when the send
     * returns true (the step-38 delete rule), the draft
     * drops with it, and the status names the edit
     * ("DESCRIPTION SET") the moment the send succeeds.
     * The detail stays open on the edited role — the
     * listed join re-reads it the same frame. The text is
     * trimmed to the wire's Variable 1 field here as well
     * as while typing, so the grid never sees a longer one.
     */
    private fun editGroupRoleDescription(groupId: UUID, role: GroupRoleRow, newDescription: String) {
        val applied = newDescription.take(ROLE_DESCRIPTION_MAX_LENGTH)
        val refusal = validateRoleDescription(role, applied)
        if (refusal != null) {
            rolesStatus = refusal
            rolesStatusError = true
            return
        }
        val sent = regionConnect?.editGroupRoleDescription(groupId, role, applied) ?: false
        if (!sent) {
            rolesStatus = "NOT CONNECTED"
            rolesStatusError = true
            return
        }
        groupRoles = groupRoles.withEditedDescription(groupId, role.id, applied)
        roleDescriptionDraft = ""
        roleDescriptionCursor = 0
        roleDescriptionRoleId = null
        rolesStatus = "DESCRIPTION SET"
        rolesStatusError = false
    }

    /**
     * Edit one group role's title from the role detail
     * view (M6 step 75 —
     * docs/M6-GROUP-ROLE-DESC-TITLE.md), loop thread. The
     * edit goes out through the region connect's
     * `editGroupRoleTitle` (reliable GroupRoleUpdate, Low
     * 378, RC_UPDATE_ALL carrying the role's current name,
     * description and powers beside the new title). The
     * Everyone role, an unchanged draft or a too-long one
     * is refused with the reason on the status line — no
     * packet goes out — and a send with nowhere to go says
     * "NOT CONNECTED", red, and sends nothing, leaving the
     * draft standing so the wearer retries from the same
     * role. A blank draft clears the title — a real edit,
     * not a refusal. The local record takes the new title
     * only when the send returns true (the step-38 delete
     * rule), the draft drops with it, and the status names
     * the edit ("TITLE SET") the moment the send succeeds.
     * The detail stays open on the edited role. The text
     * is trimmed to the wire's Variable 1 field here as
     * well as while typing, so the grid never sees a longer
     * one.
     */
    private fun editGroupRoleTitle(groupId: UUID, role: GroupRoleRow, newTitle: String) {
        val applied = newTitle.take(ROLE_TITLE_MAX_LENGTH)
        val refusal = validateRoleTitle(role, applied)
        if (refusal != null) {
            rolesStatus = refusal
            rolesStatusError = true
            return
        }
        val sent = regionConnect?.editGroupRoleTitle(groupId, role, applied) ?: false
        if (!sent) {
            rolesStatus = "NOT CONNECTED"
            rolesStatusError = true
            return
        }
        groupRoles = groupRoles.withEditedTitle(groupId, role.id, applied)
        roleTitleDraft = ""
        roleTitleCursor = 0
        roleTitleRoleId = null
        rolesStatus = "TITLE SET"
        rolesStatusError = false
    }

    /**
     * Edit one group role's powers from its powers editor (M6
     * step 76 — docs/M6-GROUP-ROLE-POWERS-EDIT.md), loop thread. The
     * edit goes out through the region connect's
     * `editGroupRolePowers` (reliable GroupRoleUpdate, Low 378,
     * RC_UPDATE_ALL carrying the role's whole record with the new
     * mask). An unchanged draft is refused with the reason on the
     * status line — no packet goes out — and a send with nowhere to
     * go says "NOT CONNECTED", red, and sends nothing, leaving the
     * draft standing so the wearer retries from the same editor. The
     * local record takes the new mask only when the send returns true
     * (the step-38 delete rule), the editor closes back to the powers
     * view with it, and the status names the edit ("POWERS SET") the
     * moment the send succeeds. The detail stays open on the edited
     * role — the listed join re-reads it the same frame. The Everyone
     * role is NOT refused here: the stock viewer's role-properties
     * panel leaves the abilities editable for Everyone.
     */
    private fun editGroupRolePowers(groupId: UUID, role: GroupRoleRow, newPowers: Long) {
        val refusal = validateRolePowers(role, newPowers)
        if (refusal != null) {
            rolesStatus = refusal
            rolesStatusError = true
            return
        }
        val sent = regionConnect?.editGroupRolePowers(groupId, role, newPowers) ?: false
        if (!sent) {
            rolesStatus = "NOT CONNECTED"
            rolesStatusError = true
            return
        }
        groupRoles = groupRoles.withEditedPowers(groupId, role.id, newPowers)
        rolesPowersEditOpen = false
        rolesPowersEditPage = 0
        rolePowersDraft = RolePowersDraft.EMPTY
        rolePowersDraftRoleId = null
        rolesStatus = "POWERS SET"
        rolesStatusError = false
    }

    /**
     * Delete one group role from the role detail view (M6
     * step 73 — docs/M6-GROUP-ROLE-EDIT.md), loop thread.
     * The delete goes out through the region connect's
     * `deleteGroupRole` (reliable GroupRoleUpdate, Low 378,
     * RC_DELETE with empty strings and zero powers). The
     * Everyone role is refused with the reason on the status
     * line — no packet goes out — and a send with nowhere to
     * go says "NOT CONNECTED", red, and sends nothing,
     * leaving the arm standing so the wearer confirms again
     * from the same role. The local record drops the role
     * only when the send returns true (the step-38 delete
     * rule), the arm disarms with it, the detail closes back
     * to the list (its role is gone), and the status names
     * the delete ("DELETED <name>") the moment the send
     * succeeds. A rename, description, title or powers draft
     * for the deleted role clears with it, so none of them ever
     * applies to another role.
     */
    private fun deleteGroupRole(groupId: UUID, role: GroupRoleRow) {
        val refusal = validateRoleDelete(role.id)
        if (refusal != null) {
            rolesStatus = refusal
            rolesStatusError = true
            return
        }
        val sent = regionConnect?.deleteGroupRole(groupId, role.id) ?: false
        if (!sent) {
            rolesStatus = "NOT CONNECTED"
            rolesStatusError = true
            return
        }
        groupRoles = groupRoles.withoutRole(groupId, role.id)
        roleDelete = roleDelete.disarm()
        roleRenameDraft = ""
        roleRenameCursor = 0
        roleRenameRoleId = null
        roleDescriptionDraft = ""
        roleDescriptionCursor = 0
        roleDescriptionRoleId = null
        roleTitleDraft = ""
        roleTitleCursor = 0
        roleTitleRoleId = null
        rolesPowersEditOpen = false
        rolesPowersEditPage = 0
        rolePowersDraft = RolePowersDraft.EMPTY
        rolePowersDraftRoleId = null
        rolesRoleId = null
        rolesStatus = "DELETED ${role.name}"
        rolesStatusError = false
    }

    /**
     * Create one group role from the creation composer (M6
     * step 74 — docs/M6-GROUP-ROLE-CREATE.md), loop thread.
     * The create goes out through the region connect's
     * `createGroupRole` (reliable GroupRoleUpdate, Low 378,
     * RC_CREATE carrying a fresh random id, the typed name,
     * empty description and title, and the picked powers
     * mask). A refused draft says why on the status line —
     * no packet goes out — and a send with nowhere to go
     * says "NOT CONNECTED", red, and sends nothing,
     * leaving the draft standing so the wearer retries from
     * the same composer. The local record gains the role
     * only when the send returns true (the step-38 delete
     * rule), the draft clears with it, the composer closes
     * back to the list, and the status names the create
     * ("CREATED <name>") the moment the send succeeds. The
     * name is trimmed to the wire's Variable 1 field here
     * as well as while typing, so the grid never sees a
     * longer one.
     */
    private fun createGroupRole(groupId: UUID) {
        val applied = roleCreateName.take(ROLE_NAME_MAX_LENGTH)
        val refusal = validateRoleCreate(
            groupRoles.hasList(groupId),
            groupRoles.roleCount(groupId),
            applied,
        )
        if (refusal != null) {
            rolesStatus = refusal
            rolesStatusError = true
            return
        }
        val roleId = freshRoleId()
        val sent = regionConnect?.createGroupRole(
            groupId, roleId, applied, roleCreatePowers.mask,
        ) ?: false
        if (!sent) {
            rolesStatus = "NOT CONNECTED"
            rolesStatusError = true
            return
        }
        groupRoles = groupRoles.withCreated(
            groupId,
            GroupRole(
                id = roleId, name = applied, title = "",
                description = "", powers = roleCreatePowers.mask,
                memberCount = 0,
            ),
        )
        roleCreateOpen = false
        roleCreatePickOpen = false
        roleCreateName = ""
        roleCreateCursor = 0
        roleCreatePowers = RoleCreatePowers.EMPTY
        roleCreatePage = 0
        rolesStatus = "CREATED $applied"
        rolesStatusError = false
    }

    private fun deleteInventoryItem(item: InventoryItem) {
        val name = wearDisplayName(item)
        val sent = regionConnect?.removeInventoryItem(item.id) ?: false
        if (!sent) {
            inventoryStatus = "NOT CONNECTED"
            inventoryStatusError = true
            return
        }
        inventory = inventory.withoutItem(item.id)
        wear = wear.withoutWorn(item.id)
        wearables = wearables.withoutWorn(item.id)
        outfit = outfit.withoutWorn(item.id)
        activeGestureItemIds = activeGestureItemIds - item.id
        if (item.assetId != null) playingAnimationIds = playingAnimationIds - item.assetId
        inventoryDelete = inventoryDelete.clearPending()
        inventoryStatus = "DELETED $name"
        inventoryStatusError = false
    }

    /**
     * Moves one inventory item to another folder from the
     * inventory view (M6 step 40 —
     * docs/M6-INVENTORY.md), loop thread. The move goes
     * out through the region connect's `moveInventoryItem`
     * (reliable MoveInventoryItem, Low 268, carrying the
     * item's id and the destination folder's id). The status
     * names the move ("MOVED <name> TO <folder>") the moment
     * the send succeeds — the same request-side wording the
     * wear path uses — and a send with nowhere to go says
     * "NOT CONNECTED", red, and sends nothing, leaving the
     * picker open so the wearer retries from the same row.
     * The local record moves only when the send returns true
     * (the step-38 delete rule), the picked mark clears, and
     * the picker closes — the inventory view underneath
     * shows the move at once when the destination's
     * contents were already fetched.
     */
    private fun moveInventoryItem(item: InventoryItem, folderId: UUID, folderLabel: String) {
        val name = wearDisplayName(item)
        val sent = regionConnect?.moveInventoryItem(item.id, folderId) ?: false
        if (!sent) {
            moveFolderStatus = "NOT CONNECTED"
            moveFolderStatusError = true
            return
        }
        inventory = inventory.withMoved(item.id, folderId)
        inventoryMove = inventoryMove.clearPending()
        moveFolderOpen = false
        moveFolderStatus = ""
        moveFolderStatusError = false
        inventoryStatus = "MOVED $name TO $folderLabel"
        inventoryStatusError = false
    }

    /**
     * Copies one inventory item into another folder from the
     * inventory view (M6 step 44 —
     * docs/M6-INVENTORY.md), loop thread. The copy goes out
     * through the region connect's `copyInventoryItem`
     * (reliable CopyInventoryItem, Low 269, carrying the
     * item's id and the destination folder's id). The status
     * names the copy ("COPIED <name> TO <folder>") the moment
     * the send succeeds — the same request-side wording the
     * move path uses — and a send with nowhere to go says
     * "NOT CONNECTED", red, and sends nothing, leaving the
     * picker open so the wearer retries from the same row.
     * The picked mark clears and the picker closes — and the
     * destination folder is re-fetched, because the copy's
     * new id comes from the grid: no local echo is written
     * (the shell never invents an id), and the merge lands
     * the copy under its real id when the reply arrives. A
     * fetch whose reply predates the grid processing the
     * copy simply lands the old list; the copy appears on
     * the next open.
     */
    private fun copyInventoryItem(item: InventoryItem, folderId: UUID, folderLabel: String) {
        val name = wearDisplayName(item)
        val sent = regionConnect?.copyInventoryItem(item.id, folderId) ?: false
        if (!sent) {
            copyFolderStatus = "NOT CONNECTED"
            copyFolderStatusError = true
            return
        }
        inventoryCopy = inventoryCopy.clearPending()
        copyFolderOpen = false
        copyFolderStatus = ""
        copyFolderStatusError = false
        inventoryStatus = "COPIED $name TO $folderLabel"
        inventoryStatusError = false
        refetchInventoryFolder(folderId)
    }

    /**
     * Gives one inventory item to one nearby resident (M6
     * step 45 — docs/M6-INVENTORY.md), through the region
     * connect's `giveInventoryItem`: a reliable
     * ImprovedInstantMessage, dialog 4, carrying the item's
     * name and its asset-type + id bucket. The offer is an
     * offer — the recipient answers it in their own viewer,
     * and the grid decides the transfer — so the local
     * record takes no echo: the item's folder is re-fetched
     * after a successful send, and the merge lands the
     * truth (a copyable item stays, a no-copy one leaves).
     * A send with nowhere to go ("NOT CONNECTED") leaves
     * the picker open with the refusal on its status line,
     * so the wearer retries from the same row instead of
     * losing it; a successful send clears the pick, closes
     * the picker, and says who got what on the inventory
     * view's status line. Runs on the loop thread.
     */
    private fun giveInventoryItem(item: InventoryItem, toId: UUID, toLabel: String) {
        val name = wearDisplayName(item)
        val sent = regionConnect?.giveInventoryItem(item, toId, viewerSession?.avatarName ?: "") ?: false
        if (!sent) {
            giveRecipientStatus = "NOT CONNECTED"
            giveRecipientStatusError = true
            return
        }
        val folderId = inventoryFolderId ?: inventory.rootId
        inventoryGive = inventoryGive.clearPending()
        giveRecipientOpen = false
        giveRecipientStatus = ""
        giveRecipientStatusError = false
        inventoryStatus = "GAVE $name TO $toLabel"
        inventoryStatusError = false
        if (folderId != null) refetchInventoryFolder(folderId)
    }

    /**
     * Re-fetches one folder's contents even when they are
     * already loaded (M6 step 44): the copy's new item id
     * comes from the grid, so after a copy send the
     * destination folder is re-fetched and the wholesale
     * merge lands the copy under its real id. Runs on the
     * loop thread; the fetch itself runs on the region
     * scope, like `openInventoryFolder`'s — which this
     * deliberately does not call, because that helper
     * returns early for a loaded folder and never touches
     * the open folder's state. A failed fetch leaves the
     * skeleton standing and says nothing: the copy still
     * went out, and it appears when the folder is next
     * opened.
     */
    private fun refetchInventoryFolder(folderId: UUID) {
        val rc = regionConnect ?: return
        inventoryLoadingFolder = folderId
        regionScope.launch {
            val contents = try {
                rc.fetchInventoryFolder(folderId)
            } catch (_: Exception) {
                if (inventoryLoadingFolder == folderId) inventoryLoadingFolder = null
                return@launch
            }
            if (inventoryLoadingFolder == folderId) inventoryLoadingFolder = null
            if (contents != null) {
                inventory = inventory.withContents(contents)
            }
        }
    }

    /**
     * Renames one inventory item from the inventory view (M6
     * step 41 — docs/M6-INVENTORY.md), loop thread. The rename
     * goes out through the region connect's `renameInventoryItem`
     * (reliable UpdateInventoryItem, Low 266, carrying the
     * item's full record with the new name). A blank draft or
     * one equal to the current name is refused with the reason
     * on the status line — no packet goes out — and a send with
     * nowhere to go says "NOT CONNECTED", red, and sends
     * nothing, leaving the draft standing so the wearer
     * retries from the same row. The local record takes the
     * new name only when the send returns true (the step-38
     * delete rule), the arm drops with it, and the status
     * names the rename ("RENAMED <name>") the moment the send
     * succeeds — the same request-side wording the wear path
     * uses. The name is trimmed to the 63-character cap here
     * as well as while typing, so the grid never sees a longer
     * one.
     */
    private fun renameInventoryItem(item: InventoryItem, newName: String) {
        val applied = newName.take(RENAME_NAME_MAX_LENGTH)
        val refusal = validateRename(item, applied)
        if (refusal != null) {
            inventoryStatus = refusal
            inventoryStatusError = true
            return
        }
        val sent = regionConnect?.renameInventoryItem(item, applied) ?: false
        if (!sent) {
            inventoryStatus = "NOT CONNECTED"
            inventoryStatusError = true
            return
        }
        inventory = inventory.withRenamed(item.id, applied)
        inventoryRename = inventoryRename.disarm()
        renameDraft = ""
        renameCursor = 0
        inventoryStatus = "RENAMED $applied"
        inventoryStatusError = false
    }

    /**
     * Renames one inventory folder from the inventory view (M6
     * step 43 — docs/M6-INVENTORY.md), loop thread. The rename
     * goes out through the region connect's `renameInventoryFolder`
     * (reliable UpdateInventoryFolder, Low 274, carrying the
     * folder's id, parent, type and the new name). A protected
     * folder, the root, a blank draft or one equal to the
     * current name is refused with the reason on the status
     * line — no packet goes out — and a send with nowhere to
     * go says "NOT CONNECTED", red, and sends nothing, leaving
     * the draft standing so the wearer retries from the same
     * row. The local record takes the new name only when the
     * send returns true (the step-38 delete rule), the arm
     * drops with it, and the status names the rename
     * ("RENAMED <name>") the moment the send succeeds. The
     * name is trimmed to the 63-character cap here as well as
     * while typing, so the grid never sees a longer one.
     */
    private fun renameInventoryFolder(folder: InventoryFolder, newName: String) {
        val applied = newName.take(RENAME_NAME_MAX_LENGTH)
        val refusal = validateFolderRename(folder, applied, folder.id == inventory.rootId)
        if (refusal != null) {
            inventoryStatus = refusal
            inventoryStatusError = true
            return
        }
        val sent = regionConnect?.renameInventoryFolder(folder, applied) ?: false
        if (!sent) {
            inventoryStatus = "NOT CONNECTED"
            inventoryStatusError = true
            return
        }
        inventory = inventory.withRenamedFolder(folder.id, applied)
        inventoryRename = inventoryRename.disarm()
        renameDraft = ""
        renameCursor = 0
        inventoryStatus = "RENAMED $applied"
        inventoryStatusError = false
    }

    /**
     * Creates one inventory folder from the inventory view (M6
     * step 42 — docs/M6-INVENTORY.md), loop thread. The folder
     * goes out through the region connect's `createInventoryFolder`
     * (reliable CreateInventoryFolder, Low 273, carrying the
     * client-generated folder id, the open folder's id as the
     * parent, and the name). A blank draft is refused with the
     * reason on the status line — no packet goes out — and a
     * send with nowhere to go says "NOT CONNECTED", red, and
     * sends nothing, leaving the draft standing so the wearer
     * retries from the same name. The local record gains the
     * folder only when the send returns true (the step-38
     * delete rule), the arm drops with it, and the status
     * names the folder ("CREATED <name>") the moment the send
     * succeeds — the same request-side wording the wear path
     * uses. The name is trimmed to the 63-character cap here
     * as well as while typing, so the grid never sees a longer
     * one. The folder is type -1 (no system type) and version
     * 0 (the fetch's own default for an unknown version) — the
     * first fetch of its parent replaces the record wholesale
     * anyway.
     */
    private fun createInventoryFolder(name: String) {
        val applied = name.take(NEW_FOLDER_NAME_MAX_LENGTH)
        val refusal = validateNewFolderName(applied)
        if (refusal != null) {
            inventoryStatus = refusal
            inventoryStatusError = true
            return
        }
        val parentId = inventoryFolderId ?: inventory.rootId
        if (parentId == null) {
            inventoryStatus = "NO INVENTORY"
            inventoryStatusError = true
            return
        }
        val folderId = UUID.randomUUID()
        val sent = regionConnect?.createInventoryFolder(folderId, parentId, applied) ?: false
        if (!sent) {
            inventoryStatus = "NOT CONNECTED"
            inventoryStatusError = true
            return
        }
        inventory = inventory.withFolder(InventoryFolder(folderId, parentId, applied, -1, 0))
        inventoryFolderCreate = inventoryFolderCreate.disarm()
        newFolderDraft = ""
        newFolderCursor = 0
        inventoryStatus = "CREATED $applied"
        inventoryStatusError = false
    }

    /**
     * Creates a landmark at the wearer's current position (M6
     * step 77 — docs/M6-LANDMARK-CREATE.md), loop thread.
     * The name validates first; the Landmarks folder comes
     * from the inventory skeleton (the picker's own lookup),
     * and a skeleton that never knew one says so instead of
     * sending nowhere. The send goes first and the local
     * record takes no echo — the landmark's id is
     * sim-assigned — so a successful send re-fetches the
     * Landmarks folder (the step-44 copy rule) and the new
     * row appears on the next fetch; a failed send leaves
     * the draft standing, so the wearer retries from the
     * same name instead of losing it. The arm drops with a
     * successful send, and the picker stays open on the new
     * row.
     */
    private fun createLandmark(name: String) {
        val applied = name.take(LANDMARK_NAME_MAX_LENGTH)
        val refusal = validateLandmarkName(applied)
        if (refusal != null) {
            landmarkStatus = refusal
            landmarkStatusError = true
            return
        }
        val folder = inventory.folderByType(LANDMARKS_FOLDER_TYPE) ?: run {
            landmarkStatus = "NO LANDMARKS FOLDER"
            landmarkStatusError = true
            return
        }
        val sent = regionConnect?.createLandmark(folder, applied) ?: false
        if (!sent) {
            landmarkStatus = "NOT CONNECTED"
            landmarkStatusError = true
            return
        }
        landmarkCreate = landmarkCreate.disarm()
        landmarkDraft = ""
        landmarkCursor = 0
        landmarkStatus = "CREATED $applied"
        landmarkStatusError = false
        refetchInventoryFolder(folder)
    }

    /**
     * Plays — or stops — one inventory animation from the
     * inventory view (M6 step 33 —
     * docs/M6-ANIMATIONS.md), loop thread. The tap toggles
     * on the echo's word: an animation whose asset id the
     * simulator currently reports active stops, any other
     * plays, through the region connect's `playAnimation`
     * (reliable AgentAnimation, High 5, carrying the asset
     * id). The status names the request ("PLAYING <name>" /
     * "STOPPED <name>") the moment the send succeeds — the
     * same request-side wording the wear path uses — and a
     * send with nowhere to go says "NOT CONNECTED", red,
     * and sends nothing. The row's " (PLAYING)" mark is not
     * set here: it follows the simulator's AvatarAnimation
     * echo ([playingAnimationIds]), so a refused play never
     * reads as playing. The view stays open — the wearer
     * sees the row gain (or lose) its mark on the next echo.
     */
    private fun toggleAnimation(item: InventoryItem) {
        val entry = animationEntryOf(item) ?: return
        val start = entry.assetId !in playingAnimationIds
        val sent = regionConnect?.playAnimation(entry.assetId, start) ?: false
        if (!sent) {
            inventoryStatus = "NOT CONNECTED"
            inventoryStatusError = true
            return
        }
        inventoryStatus = if (start) "PLAYING ${entry.label}" else "STOPPED ${entry.label}"
        inventoryStatusError = false
    }

    /**
     * Activates — or deactivates — one inventory gesture
     * from the inventory view (M6 step 34 —
     * docs/M6-GESTURES.md), loop thread. The tap toggles
     * on this login's own record: a gesture whose item id
     * the set already holds deactivates, any other
     * activates, through the region connect's
     * `activateGesture` / `deactivateGesture` (reliable
     * ActivateGestures, Low 316, carrying the item id and
     * the asset id / DeactivateGestures, Low 317, carrying
     * the item id). The status names the request
     * ("GESTURE <name>" / "GESTURE OFF <name>") the moment
     * the send succeeds — the same request-side wording
     * the wear and animation paths use — and a send with
     * nowhere to go says "NOT CONNECTED", red, and sends
     * nothing. The row's " (ACTIVE)" mark is set here, on
     * the send's success: unlike the animation rows, there
     * is no simulator echo to follow — the grid sends no
     * gesture-active echo — so the mark is this login's
     * own record, and a refused send never marks the row.
     * Activating a gesture does not play it at once: the
     * gesture answers its chat trigger, and the animation
     * it triggers reaches the wearer through the grid's
     * own AvatarAnimation broadcast. The view stays open —
     * the wearer sees the row gain (or lose) its mark on
     * the next frame.
     */
    private fun toggleGesture(item: InventoryItem) {
        val entry = gestureEntryOf(item) ?: return
        val active = entry.itemId in activeGestureItemIds
        val sent = if (active) {
            regionConnect?.deactivateGesture(entry.itemId) ?: false
        } else {
            regionConnect?.activateGesture(entry.itemId, entry.assetId) ?: false
        }
        if (!sent) {
            inventoryStatus = "NOT CONNECTED"
            inventoryStatusError = true
            return
        }
        activeGestureItemIds = if (active) {
            activeGestureItemIds - entry.itemId
        } else {
            activeGestureItemIds + entry.itemId
        }
        inventoryStatus = if (active) "GESTURE OFF ${entry.label}" else "GESTURE ${entry.label}"
        inventoryStatusError = false
    }

    /**
     * Wears one inventory item at the point the picker
     * chose (M6 step 17 — docs/M6-INVENTORY.md), loop
     * thread. The send is the same `wearAttachment` the
     * one-tap wear used (RezSingleAttachmentFromInv, Low
     * 395), now at the picked point; the worn record keeps
     * the point ([VrWear.withWorn]), so the row's " (WORN)"
     * mark and any later re-wear know where it landed. The
     * picker closes on a successful send and the status
     * names the point ("WEARING <name> @ CHEST", "WEARING
     * <name> @ DEFAULT"); a send with nowhere to go ("NOT
     * CONNECTED", red) leaves the picker open on the same
     * point, so the wearer retries from there instead of
     * losing it.
     */
    private fun wearItemAtPoint(item: InventoryItem, point: Int) {
        val name = wearDisplayName(item)
        val sent = regionConnect?.wearAttachment(item, point) ?: false
        if (!sent) {
            inventoryStatus = "NOT CONNECTED"
            inventoryStatusError = true
            return
        }
        wear = wear.withWorn(item.id, point)
        closePointPicker()
        inventoryStatus = "WEARING $name @ ${attachmentPointDisplayName(point)}"
        inventoryStatusError = false
    }

    /**
     * Closes the attachment-point picker (M6 step 17) back
     * to the inventory view — loop thread. The page resets
     * with it, so the next item opens on the first page.
     */
    private fun closePointPicker() {
        pointPickerItem = null
        pointPickerPage = 0
    }

    /**
     * Closes the chat view and hides the panel (M6 step 2) —
     * loop thread. Exit VR calls it too (M6 step 114 —
     * docs/M6-CHAT-PANEL-EXIT-VR.md): the teardown used to
     * duplicate only part of this list, which is how the
     * dialog, question, inspector, offer, friend,
     * friends-list, group-invite, inventory, lure and picker
     * views survived Exit VR, so the teardown now calls this
     * instead of duplicating it. The draft stands: closing
     * the panel is not discarding unsent text (it clears on
     * the next login instead, with the log). The IM view goes
     * with it (M6 step
     * 4) — its draft stands the same way — and the group view
     * goes with it too (M6 step 6), its draft standing the same
     * way. The offer view goes with it too (M6 step 9) — an
     * unanswered offer stays unanswered, and the wearer answers
     * it from the chat view's OFFERS button next time. The
     * friend view goes with it too (M6 step 11) — an unanswered
     * request stays unanswered, and the wearer answers it from
     * the chat view's FRIENDS button next time. The inventory
     * view goes with it too (M6 step 14) — the open folder
     * resets to the root, and the wearer browses it again from
     * the chat view's INVENTORY button next time. The point
     * picker goes with it too (M6 step 17) — an unworn pick
     * is not a wear, so it closes with the view. The rest of
     * the panel views go with it too (M6 step 115 —
     * docs/M6-REST-EXIT-VR.md): the object-pay view, the mute
     * list, the membership list with its leave arm, the notices
     * view with its composer and attachment picker, the members
     * view with its role-assign picker, and the roles view with
     * its powers view, powers editor, role create and its delete
     * / rename / description / title arms — each with its own
     * close block, in this step's shape, view by view.
     */
    private fun closeChatPanel() {
        chatOpen = false
        radarOpen = false
        radarStatus = ""
        // The keyboard goes with the panel — and our typing
        // ends with it (M6 step 78).
        stopTyping()
        keyboardField = null
        keyboard.reset()
        imOpen = false
        imPeer = null
        groupOpen = false
        groupSessionId = null
        offerOpen = false
        offerSessionId = null
        friendOpen = false
        friendSessionId = null
        // The friends list goes with it too (M6 step 39) — it
        // is a sub-view of the IM view, so it closes with the
        // chat panel; the list itself stands, and the wearer
        // opens it again from the IM list's FRIENDS button.
        // The remove arm goes with it (M6 step 50) — a live
        // confirm never stands while the panel is down.
        friendsOpen = false
        friendRemove = FriendRemove.EMPTY
        friendListStatus = ""
        // The rights arm + editor go with it too (M6 step
        // 88) — a draft never stands while the panel is down.
        friendRightsArmed = false
        friendRightsDraft = null
        friendRightsStatus = ""
        // The add arm goes with it too (M6 step 104) — a
        // standing name can never fire later by surprise,
        // and a search in flight dies with the panel.
        clearFriendAdd()
        // The resident profile goes with it too (M6 step 46)
        // — it is a sub-view of the IM thread view, so it
        // closes with the chat panel; the cache stands, and
        // the wearer opens it again from a thread's PROFILE
        // button.
        profileOpen = false
        profilePeer = null
        profileStatus = ""
        // M6 step 97 — the first-life tab goes with the view
        // too, so a reopened profile always opens on the
        // profile tab.
        profileShowFirstLife = false
        // Step 91 — the timeout's clock goes with the view.
        profileRequestedAtMs = 0
        // The first-life picture picker goes with the
        // profile too (M6 step 100): it opened over this
        // profile, and the panel is down.
        firstLifePictureOpen = false
        firstLifePictureFolderId = null
        firstLifePicturePage = 0
        firstLifePictureStatus = ""
        firstLifePictureStatusError = false
        firstLifePictureLoadingFolder = null
        // The profile picture picker goes with the profile
        // too (M6 step 101): it opened over this profile,
        // and the panel is down.
        profilePictureOpen = false
        profilePictureFolderId = null
        profilePicturePage = 0
        profilePictureStatus = ""
        profilePictureStatusError = false
        profilePictureLoadingFolder = null
        // The object inspector goes with it too (M6 step 81)
        // — it is a layer over the world a tap opened, so it
        // closes with the chat panel; the cache stands, and
        // the wearer opens it again from the object's next
        // tap. The panel hides with the chat panel, so the
        // summoned flag clears with it.
        inspectOpen = false
        inspectObjectId = null
        inspectOpenedPanel = false
        inspectStatus = ""
        // M6 step 95 — the buy arm goes with the view (a
        // purchase in flight, already sent, is untouched —
        // its confirmation still lands on the flat status
        // line).
        buyArm = buyArm.disarm()
        // Step 91 — the timeout's clock goes with the view.
        inspectRequestedAtMs = 0
        // The pay arm goes with the profile (M6 step 49) —
        // a standing draft can never fire later by surprise.
        // A payment in flight, already sent, is untouched
        // (its confirmation still lands on the flat status
        // line).
        payArmed = false
        payDraft = ""
        payCursor = 0
        payMemoDraft = ""
        payMemoCursor = 0
        // The lure arm goes with it too (M6 step 79).
        lureArmed = false
        lureTarget = null
        lureTargetName = ""
        lureFromRadar = false
        lureDraft = ""
        lureCursor = 0
        // The friend-request arm goes with it too (M6 step 80).
        friendRequestArmed = false
        friendRequestDraft = ""
        friendRequestCursor = 0
        // The own-about arm goes with it too (M6 step 86).
        ownAboutArmed = false
        ownAboutDraft = ""
        ownAboutCursor = 0
        // The own-URL arm goes with it too (M6 step 87).
        ownUrlArmed = false
        ownUrlDraft = ""
        ownUrlCursor = 0
        // The own first-life-about arm goes with it too (M6
        // step 98).
        ownFirstLifeArmed = false
        ownFirstLifeDraft = ""
        ownFirstLifeCursor = 0
        dialogOpen = false
        dialogOpenedPanel = false
        questionOpen = false
        questionOpenedPanel = false
        inventoryOpen = false
        teleportOpen = false
        // The event-search view goes with it too (M6, step
        // 118) — it is a sub-view of the teleport view, so
        // it closes with the chat panel; a standing text, a
        // standing arm, or an open detail never stands
        // while the panel is down. A reply landing after
        // the close finds no pending search and drops.
        clearEventSearch()
        // The place-search view goes with it too (M6, step
        // 119) — the same sub-view rule, the same close.
        clearPlaceSearch()
        // The teleport-lure view goes with it too (M6, step
        // 47) — it is a sub-view of the teleport view, so it
        // closes with the chat panel; the log stands, and the
        // wearer answers a pending lure from the teleport
        // view's LURES button next time.
        lureOpen = false
        lureSessionId = null
        lureStatus = ""
        // The group-invite view goes with it too (M6, step 51)
        // — it is a sub-view of the group view, so it closes
        // with the chat panel; the log stands, and the wearer
        // answers a pending invitation from the group view's
        // INVITES button next time.
        groupInviteOpen = false
        groupInviteSessionId = null
        groupInviteStatus = ""
        landmarkOpen = false
        landmarkCreate = landmarkCreate.disarm()
        landmarkDraft = ""
        landmarkCursor = 0
        sitOpen = false
        sitStatus = ""
        // The object-pay view goes with it too (M6, step 109)
        // — it is a sub-view of the inspector, so it closes
        // with the chat panel; closePayObjectView is its own
        // close block (the selection, the draft and the status
        // clear with the view, so reopening starts from the
        // price's suggestion again). A payment already sent is
        // untouched — its confirmation still lands on the
        // inspector's status line.
        closePayObjectView()
        // The mute-list view goes with it too (M6, step 37) —
        // it is a sub-view of the inventory view, so it closes
        // with the chat panel; the mute set stands, and the
        // wearer opens it again from the inventory view's
        // MUTED button. The status stands across a panel close
        // (M6 step 115): it names a send that already landed
        // or failed ("UNMUTED <name>"), and the teardown
        // clears it — the dialog / question / offer / friend
        // statuses' rule.
        muteListOpen = false
        muteListRowId = null
        // The membership list goes with it too (M6, step 55) —
        // it is a sub-view of the group view, so it closes with
        // the chat panel; the membership stands, and the wearer
        // opens it again from the group list's MEMBERSHIP
        // button. The status stands across a panel close for
        // the teardown (M6 step 115, the send-names rule).
        groupMembershipOpen = false
        membershipGroupId = null
        membershipPage = 0
        // The leave arm goes with it too (M6, step 54) — a
        // live confirm never stands while the panel is down
        // (the FriendRemove arm's rule, M6 step 50: BACK
        // clears only the pending mark, closing the view
        // disarms outright — and closeChatPanel closes the
        // view). The in-flight leave ([leavingGroupId]) is
        // untouched — the reply still lands. The pay-group
        // doc's "like the leave arm" aside reads the other
        // way for this arm; the group-pay arm itself follows
        // its own explicit rule below and stands across a
        // panel close instead.
        groupLeave = GroupLeave.EMPTY
        // The group-search view goes with it too (M6, step
        // 117) — it is a sub-view of the membership list, so
        // it closes with the chat panel; a standing name, a
        // standing arm, or a join in flight never stands
        // while the panel is down. A reply landing after
        // the close finds no pending search and drops, and a
        // join reply for a group with no join in flight is
        // not ours — the membership itself still gains the
        // group on the grid's next list.
        clearGroupSearch()
        // The group-notices view goes with it too (M6, step
        // 57) — it is a sub-view of the membership detail, so
        // it closes with the chat panel; the notices store
        // stands, and the wearer opens it again from the
        // detail's NOTICES button. The status stands across a
        // panel close for the teardown (M6 step 115).
        groupNoticesOpen = false
        noticesGroupId = null
        noticesNoticeId = null
        noticesPage = 0
        // The notice composer goes with it too (M6, step 61)
        // — it is a sub-view of the notices view, so it closes
        // with the chat panel; the DRAFTS stand, across a
        // panel close and across Exit VR (the step-61 doc's
        // explicit rule — a long-form draft for a group, and
        // re-entering VR returns to the same login), clearing
        // only on a fresh login, a group leave, or a
        // successful send. Only the view flag closes here.
        noticeComposeOpen = false
        // The attachment picker goes with it too (M6, step
        // 62) — it opened over the composer, so it closes
        // with it; the picked attachment stands with the
        // composer's draft (it is part of the notice being
        // composed), and only the picker's navigation closes
        // here.
        noticeAttachOpen = false
        noticeAttachFolderId = null
        noticeAttachPage = 0
        noticeAttachStatus = ""
        noticeAttachStatusError = false
        noticeAttachLoadingFolder = null
        // The group-members view goes with it too (M6, step
        // 66) — it is a sub-view of the membership detail, so
        // it closes with the chat panel; the members store
        // stands, and the wearer opens it again from the
        // detail's MEMBERS button. The status stands across a
        // panel close for the teardown (M6 step 115). The
        // role-assign picker goes with it (M6, step 67): it
        // opened over the member, and the panel is down.
        groupMembersOpen = false
        membersGroupId = null
        membersMemberId = null
        membersPage = 0
        rolesAssignOpen = false
        rolesAssignPage = 0
        // The group-roles view goes with it too (M6, step
        // 70) — it is a sub-view of the membership detail, so
        // it closes with the chat panel; the roles store
        // stands, and the wearer opens it again from the
        // detail's ROLES button. The status stands across a
        // panel close for the teardown (M6 step 115).
        groupRolesOpen = false
        rolesGroupId = null
        rolesRoleId = null
        rolesPage = 0
        // The role's powers view goes with it too (M6, step
        // 71) — it opened over the role detail, and the panel
        // is down.
        rolesPowersOpen = false
        rolesPowersPage = 0
        // The role-delete arm goes with it too (M6, step 73)
        // — a live confirm never stands while the panel is
        // down (the view-closing disarm, the FriendRemove
        // arm's rule).
        roleDelete = RoleDelete.EMPTY
        // The role-rename draft goes with it too (M6, step
        // 73) — it clears on the detail closing, so a draft
        // for a role nobody is looking at anymore never
        // applies to another one.
        roleRenameDraft = ""
        roleRenameCursor = 0
        roleRenameRoleId = null
        // The role-description / role-title drafts go with it
        // too (M6, step 75) — BACK clears the edit state with
        // the view, and the panel closing is the view closing.
        roleDescriptionDraft = ""
        roleDescriptionCursor = 0
        roleDescriptionRoleId = null
        roleTitleDraft = ""
        roleTitleCursor = 0
        roleTitleRoleId = null
        // The role-creation composer goes with it too (M6,
        // step 74) — it opened over the role list, and the
        // panel is down. The DRAFT stands across a panel close
        // (the chat draft's rule, the step-74 doc's own words:
        // it clears on a fresh login, a leave, or a
        // successful create) and dies in the teardown with the
        // VR session; only the view flags and the picker's page
        // close here.
        roleCreateOpen = false
        roleCreatePickOpen = false
        roleCreatePage = 0
        // The live role's powers editor goes with it too (M6,
        // step 76) — BACK returns to the powers view with the
        // draft cleared, so reopening starts on the role's
        // current mask, and the panel closing is the editor
        // closing.
        rolesPowersEditOpen = false
        rolePowersDraft = RolePowersDraft.EMPTY
        rolePowersDraftRoleId = null
        rolesPowersEditPage = 0
        inventoryFolderId = null
        closePointPicker()
        inventoryStatus = ""
        // The move-folder picker goes with it too (M6
        // step 40) — it is a sub-view of the inventory
        // view, so it closes with the chat panel; the pick
        // itself stands until the inventory view re-arms.
        moveFolderOpen = false
        moveFolderStatus = ""
        // The copy-folder picker goes with it too (M6
        // step 44) — the move picker's shape with a "COPY
        // TO" title, a sub-view of the inventory view like
        // the move picker, so it closes with the chat panel
        // the same way.
        copyFolderOpen = false
        copyFolderStatus = ""
        // The give-recipient picker goes with it too (M6
        // step 45) — the move picker's shape with a "GIVE
        // TO" title, a sub-view of the inventory view like
        // the folder pickers, so it closes with the chat
        // panel the same way.
        giveRecipientOpen = false
        giveRecipientStatus = ""
        panelController?.hide()
    }

    /**
     * The chat-panel toggle (M6 step 2) — the frame loop
     * delivers a Y press edge here, on the loop thread. Before
     * login the panel is the form and Y does nothing; after
     * login it opens the chat view (and marks the log read —
     * the wearer is looking at it) or closes it again. A panel
     * that never existed (no quad swapchain) still toggles the
     * flag — the pixels provider returns null without a panel,
     * so nothing renders, and Y stays the way back.
     */
    private fun onChatToggle() {
        if (viewerSession == null) return
        if (chatOpen) {
            closeChatPanel()
        } else {
            // The radar closes for the chat view — and the
            // lure arm goes with it (M6 step 112): the
            // keyboard is dismissed with the view, so a
            // standing radar message can never fire from the
            // profile on a later tap.
            lureArmed = false
            lureTarget = null
            lureTargetName = ""
            lureFromRadar = false
            lureDraft = ""
            lureCursor = 0
            radarOpen = false
            chatOpen = true
            keyboardField = null
            keyboard.reset()
            chatLog = chatLog.markRead()
            panelController?.show()
            runOnUiThread { renderStatus() }
        }
    }

    /**
     * The radar-panel toggle (M6 step 27) — the frame loop
     * delivers an X press edge here, on the loop thread. Before
     * login the panel is the form and X does nothing; after
     * login it opens the radar view (closing the chat view
     * first — the two share the one quad panel) or closes it
     * again. A panel that never existed (no quad swapchain)
     * still toggles the flag — the pixels provider returns null
     * without a panel, so nothing renders, and X stays the way
     * back.
     */
    private fun onRadarToggle() {
        if (viewerSession == null) return
        if (radarOpen) {
            closeRadarPanel()
        } else {
            closeChatPanel()
            radarOpen = true
            keyboardField = null
            keyboard.reset()
            panelController?.show()
            runOnUiThread { renderStatus() }
        }
    }

    /** Closes the radar view (M6 step 27) — the panel hides with it, like the chat view's close. */
    private fun closeRadarPanel() {
        radarOpen = false
        radarStatus = ""
        // The lure arm goes with the radar view too (M6
        // step 112) — a standing message can never fire
        // later by surprise — and the keyboard goes with
        // it when it was opened from a radar row: the view
        // the keyboard belonged to is gone, so the draft
        // goes with it. The keyboard can only be up from
        // the radar while the radar is open (the radar and
        // the chat view are mutually exclusive), so clearing
        // it here can never dismiss the chat view's keyboard.
        lureArmed = false
        lureTarget = null
        lureTargetName = ""
        lureFromRadar = false
        lureDraft = ""
        lureCursor = 0
        keyboardField = null
        keyboard.reset()
        panelController?.hide()
    }

    /**
     * Sends one object-drag event (M6 step 24) — loop thread.
     * A grab rides the region connect's `grabObject` and the
     * status line reports "GRABBED <localId>" (or "NOT
     * CONNECTED" when the circuit is gone); a move rides
     * `updateGrabbedObject` and changes no status (the grab's
     * report stands); a release rides `releaseGrabbedObject`
     * and reports "MOVED <localId>" when the hold moved the
     * object, "TOUCHED <localId> face <n>" when it never did
     * (a tap is a short hold), or "NOT CONNECTED". The send
     * result stands until the next event or a fresh login
     * clears it. A failed send never reads as a grab.
     */
    private fun onObjectDrag(event: ObjectDragEvent) {
        when (event) {
            is ObjectDragEvent.Grabbed -> {
                val sent = regionConnect?.grabObject(event) ?: false
                // The sit view's target (M6 sit, step 31): the
                // last object a controller grabbed — its full id
                // rides the sit request, its local id is the
                // label. Recorded whether or not the grab sent:
                // the target is what the wearer touched, and a
                // failed grab still names it (the sit request
                // says NOT CONNECTED itself when it has nowhere
                // to go). A grab with no full id (the snapshot
                // never carried one) names nothing — the sit
                // target stands as it was.
                event.objectId?.let { sitState = sitState.withTouchedObject(it, event.hit.localId) }
                touchStatus = if (sent) {
                    "GRABBED ${event.hit.localId}"
                } else {
                    "NOT CONNECTED"
                }
                runOnUiThread { renderStatus() }
            }
            is ObjectDragEvent.Moved -> {
                regionConnect?.updateGrabbedObject(event)
            }
            is ObjectDragEvent.Released -> {
                val sent = regionConnect?.releaseGrabbedObject(event) ?: false
                touchStatus = when {
                    !sent -> "NOT CONNECTED"
                    event.updatesSent > 0 -> "MOVED ${event.hit.localId}"
                    else -> "TOUCHED ${event.hit.localId} face ${event.hit.faceIndex}"
                }
                // A tap (M6 object inspector, step 81 —
                // docs/M6-OBJECT-INSPECT.md): the hold never
                // moved the object, so the wearer selected it
                // — open the inspector for the object the grab
                // recorded. The guard is the local id: a grab
                // with no full id (the snapshot never carried
                // one) leaves the sit target standing, so the
                // match is what keeps a stale target from
                // opening the wrong object's inspector. A drag
                // never opens it — a drag is a move, not a
                // selection — and a release that sent nothing
                // still opens it: the inspector says NOT
                // CONNECTED itself when the request has nowhere
                // to go, the profile's discipline.
                if (event.updatesSent == 0) {
                    val target = sitState.touchedObjectId
                    if (target != null && sitState.touchedObjectLocalId == event.hit.localId) {
                        openObjectInspect(target)
                    }
                }
                runOnUiThread { renderStatus() }
            }
        }
    }

    /** The five text fields — the ones the VR keyboard types into. */
    private val TEXT_FIELDS = setOf(
        LoginFormField.USERNAME,
        LoginFormField.PASSWORD,
        LoginFormField.GRID,
        LoginFormField.START,
        LoginFormField.MFA,
    )

    /** The flat EditText for a keyboard field, or null when the field is not a text field. */
    private fun fieldForTyping(field: LoginFormField): EditText? = when (field) {
        LoginFormField.USERNAME -> userField
        LoginFormField.PASSWORD -> passwordField
        LoginFormField.GRID -> gridField
        LoginFormField.START -> startField
        LoginFormField.MFA -> mfaField
        else -> null
    }

    /** Focuses a field for typing and asks for the system keyboard (best-effort on-device — the focus still happened if the keyboard call fails). */
    private fun focusForTyping(field: EditText) {
        field.requestFocus()
        try {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showSoftInput(field, 0)
        } catch (_: Throwable) {
            // The keyboard is best-effort — the focus still happened.
        }
    }

    /**
     * The Horizon OS eye-tracking permission, read at probe time.
     * `checkSelfPermission` returns DENIED for an undeclared or
     * unknown permission, which is the honest "not granted" answer
     * on a headset without the permission — and on Quest 2/3/3S the
     * hardware check in `resolveEyeTracking` fires first anyway, so
     * a denied permission there never misreports as
     * PERMISSION_DENIED. The OS prompt itself is an M3 item (the
     * user grants it in Settings / on first eye-tracking use).
     */
    private fun eyeTrackingPermissionGranted(activity: Activity): Boolean =
        activity.checkSelfPermission(EYE_TRACKING_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * The Horizon OS hand-tracking permission, read at attach time
     * (M3 capture seams). Same `checkSelfPermission` discipline
     * as eye tracking; the in-viewer toggle is a later M3 item and
     * the OS permission alone never starts capture.
     */
    private fun handTrackingPermissionGranted(activity: Activity): Boolean =
        activity.checkSelfPermission(HAND_TRACKING_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * The Horizon OS body-tracking permission, read at attach time
     * (M3 capture seams). Meta documents it as an install-time
     * permission (granted automatically once declared), so this
     * normally reads granted — the resolver still asks the OS
     * rather than assuming, because the OS is the authority.
     */
    private fun bodyTrackingPermissionGranted(activity: Activity): Boolean =
        activity.checkSelfPermission(BODY_TRACKING_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * The Horizon OS face-tracking permission, read at attach time
     * (M5, docs/M5-FACE-TRACKING.md). Same `checkSelfPermission`
     * discipline as eye tracking; the in-viewer toggle is a later
     * M5 item and the OS permission alone never starts capture.
     */
    private fun faceTrackingPermissionGranted(activity: Activity): Boolean =
        activity.checkSelfPermission(FACE_TRACKING_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED

    /** The probe result, as plain lines. Unknown values show "—", never invented. */
    private fun renderStatus() {
        val report = session.report
        val lines = StringBuilder()
        lines.append("Headset: ")
        if (report == null) {
            lines.append("—\n")
        } else {
            lines.append("${report.headsetModel} (${report.manufacturer})\n")
        }
        lines.append("XR session: ${session.state}")
        when (val runtime = report?.runtime) {
            is XrProbeResult.Present -> lines.append(" — ${runtime.runtimeName}\n")
            is XrProbeResult.Absent -> lines.append(" — ${runtime.reason}\n")
            is XrProbeResult.LoaderMissing -> lines.append(" — ${runtime.reason}\n")
            null -> {
                if (session.state == XrSessionState.ERROR) {
                    lines.append(" — probe failed: ${session.lastError?.message ?: "—"}\n")
                } else {
                    lines.append("\n")
                }
            }
        }
        if (report == null) {
            lines.append("Eye tracking: —\n")
        } else {
            lines.append("Eye tracking: ${report.eyeTracking}\n${report.eyeTrackingDetail}\n")
        }
        // The M3 capture capabilities, resolved at attach time from
        // the attach facts + OS permissions — shown only once a
        // session is attached, so the pre-attach NONE (all ABSENT)
        // never reads as a probed answer.
        if (session.nativeAttached) {
            val caps = session.captureCapabilities
            lines.append(
                "Capture: eyes ${caps.eyeTracking} · hands ${caps.handTracking} · " +
                    "body ${caps.bodyTracking} · face ${caps.faceTracking} · " +
                    "controllers ${caps.controllers} " +
                    "(controllers probed at action-set creation, next chunk)\n",
            )
        }
        if (session.state == XrSessionState.NO_RUNTIME) {
            lines.append("\nNo XR runtime found on this device — flat login below. " +
                "Stereo in-world (M2) needs a runtime.")
        }
        statusView.text = lines.toString().trimEnd()
        statusView.gravity = Gravity.START
        renderVrStatus()
    }

    /** The native VR session line + the Enter/Exit VR button state. */
    private fun renderVrStatus() {
        vrButton.text = when (session.state) {
            XrSessionState.SESSION_RUNNING -> "Exit VR"
            else -> "Enter VR"
        }
        vrButton.isEnabled = session.state == XrSessionState.READY ||
            session.state == XrSessionState.SESSION_RUNNING
        val attach = session.lastAttach
        val swapchain = session.lastSwapchain
        vrStatusView.text = when {
            session.state == XrSessionState.SESSION_RUNNING ->
                "VR session running" +
                    (attach?.systemName?.let { " on $it" } ?: "") +
                    swapchainLine(swapchain) +
                    platformLine() +
                    rendererLine() +
                    loopLine()
            swapchain != null && swapchain.kind != XrSwapchainKind.CREATED ->
                "VR swapchains failed: ${swapchain.reason}" +
                    (swapchain.xrResult?.let { " (XrResult $it)" } ?: "")
            attach == null -> "VR session not attached yet."
            attach.kind == XrSessionAttachKind.ATTACHED ->
                "VR session attached" +
                    (attach.systemName?.let { " on $it" } ?: "") +
                    " (${attach.viewConfig}) — not begun."
            else -> "VR attach failed: ${attach.reason}" +
                (attach.xrResult?.let { " (XrResult $it)" } ?: "") +
                (attach.vkResult?.let { " (VkResult $it)" } ?: "")
        }
    }

    /** " — loop 12 rendered, 0 skipped, 0 empty, 0 failed" + the local avatar drive line + the locomotion line + the panel pointer line + the capture indicator line, or "" when no loop. */
    private fun loopLine(): String {
        val loop = frameLoop ?: return ""
        return " — loop ${loop.framesRendered} rendered" +
            ", ${loop.framesSkipped} skipped" +
            ", ${loop.framesEmpty} empty" +
            ", ${loop.framesFailed} failed" +
            driveLine(loop) +
            locomotionLine(loop) +
            pointerLine(loop) +
            touchLine(loop) +
            sitLine() +
            indicatorLine(loop) +
            presenceLine() +
            balanceLine() +
            payLine() +
            buyLine() +
            objectPayLine() +
            chatLine() +
            imLine() +
            groupLine() +
            groupLeftLine() +
            memberEjectedLine() +
            offerLine() +
            friendLine() +
            friendRemovedLine() +
            friendAnswerLine() +
            lureLine() +
            groupInviteLine() +
            groupNoticeLine() +
            dialogLine() +
            questionLine() +
            muteLine() +
            teleportLine()
            (loop.stopReason?.let { " (stopped: $it)" } ?: "")
    }

    /**
     * " — avatar 36 bones, eyes tracked" (or "eyes head-gaze" when no
     * gaze sample drove them), or "" before the first driven frame.
     * The bone count is the driven Bento map — the scene draws the
     * pose proxy from it (docs/M3-AVATAR-PROXY.md); the skinned
     * avatar mesh is still owed.
     */
    private fun driveLine(loop: FrameLoop): String {
        val driven = loop.lastDriven ?: return ""
        return " — avatar ${driven.bonesDriven} bones" +
            if (driven.eyesTracked) ", eyes tracked" else ", eyes head-gaze"
    }

    /**
     * " — flying, yaw +30°" (or " — yaw +30°" on the ground) when
     * the locomotion intent says so — flying, or a non-zero
     * snap-turn offset — or "" before the first sampled frame
     * and whenever the avatar is walking straight
     * (docs/M4-TOUCH-LOCOMOTION.md). The yaw is the accumulated
     * snap-turn offset in degrees, rounded.
     */
    private fun locomotionLine(loop: FrameLoop): String {
        val intent = loop.lastLocomotion ?: return ""
        if (!intent.flying && intent.yawOffsetRadians == 0f) return ""
        val degrees = Math.toDegrees(intent.yawOffsetRadians.toDouble()).toInt()
        val yaw = if (degrees >= 0) "+$degrees°" else "$degrees°"
        return " — " + (if (intent.flying) "flying, " else "") + "yaw $yaw"
    }

    /**
     * " — panel hover (0.42, 0.61)" while a controller hovers the
     * login panel, plus "clicked (0.42, 0.61) ×2" once clicks
     * have fired — or "" before the first sampled frame and
     * whenever no panel is up (docs/M4-TOUCH-LOCOMOTION.md,
     * step 3). The hover UV is the live one; the click is the
     * latest, with its count. A click is wired to the form's
     * fields (M4 step 4) — the status line reports it alongside
     * the focus it sets.
     */
    private fun pointerLine(loop: FrameLoop): String {
        val pointer = loop.lastPanelPointer ?: return ""
        val parts = ArrayList<String>()
        if (pointer.hovering && pointer.hit != null) {
            parts += "hover (%.2f, %.2f)".format(pointer.hit.u, pointer.hit.v)
        }
        if (pointer.clicks > 0) {
            val click = pointer.lastClick
            parts += if (click != null) {
                "clicked (%.2f, %.2f) ×${pointer.clicks}".format(click.u, click.v)
            } else {
                "clicked ×${pointer.clicks}"
            }
        }
        if (parts.isEmpty()) return ""
        return " — panel " + parts.joinToString(", ")
    }

    /**
     * " — object hover 1234 face 2" while a controller hovers a
     * world object, plus the last drag's send result ("GRABBED
     * 1234" / "MOVED 1234" / "TOUCHED 1234 face 2" / "NOT
     * CONNECTED") once a grab has fired — or "" before the
     * first stepped frame and whenever no panel is down
     * in-world (docs/M6-OBJECT-DRAG.md, step 24). The hover is
     * the live one (the held object while a grab is held); the
     * send result stands until the next event or a fresh login
     * clears it. A held drag on the ground plane reads
     * "ground plane" after the hover (docs/M6-GROUND-DRAG.md,
     * step 26).
     */
    private fun touchLine(loop: FrameLoop): String {
        val touch = loop.lastObjectDrag
        if (touch == null && touchStatus.isEmpty()) return ""
        val parts = ArrayList<String>()
        if (touch?.hovering == true && touch.hit != null) {
            parts += "hover ${touch.hit.localId} face ${touch.hit.faceIndex}"
        }
        if (touch?.held == true && touch.groundPlane) {
            parts += "ground plane"
        }
        if (touchStatus.isNotEmpty()) {
            parts += touchStatus
        } else if (touch != null && touch.grabs > 0) {
            parts += "grabbed ×${touch.grabs}"
        }
        if (parts.isEmpty()) return ""
        return " — object " + parts.joinToString(", ")
    }

    /**
     * " — sitting" while the wearer sits on the ground, " —
     * sitting on object 1234" while seated on an object, or
     * "" while standing (docs/M6-SIT.md). The pose is the
     * grid-confirmed one when the AvatarAnimation echo has
     * spoken (M6 step 32), else the requested one — the grid
     * is the truth about the avatar, and while no echo has
     * confirmed anything since the last request the line reads
     * what the wearer asked for. The flat status line names
     * the same state the sit view shows, so the wearer sees
     * it with the panel hidden.
     */
    private fun sitLine(): String {
        val pose = sitState.confirmedPose ?: sitState.pose
        return when (pose) {
            SitPose.STANDING -> ""
            SitPose.SITTING_GROUND -> " — sitting"
            SitPose.SITTING_OBJECT -> " — sitting on object ${sitState.sittingObjectLocalId ?: "?"}"
        }
    }

    /**
     * " — capture: Eye live · Face live" while a capture source is
     * actually driving the avatar, or "" when nothing is live (or
     * before the first rendered frame) — the in-world dots are the
     * indicator in VR; the flat status line names the same state
     * (docs/M5-CAPTURE-INDICATOR.md). A plan with no dots is not
     * a live source, so it reads as nothing, never as "off".
     */
    private fun indicatorLine(loop: FrameLoop): String {
        val plan = loop.lastCaptureIndicator ?: return ""
        if (plan.dots.isEmpty()) return ""
        return " — capture: ${plan.describe()}"
    }

    /**
     * " — 3 residents nearby" while anyone else is in range, or
     * "" before the first presence report and whenever nobody is
     * around — the in-world plates are the presence in VR; the
     * flat status line names the same state (docs/M5-SOCIAL.md).
     * An empty presence is not a count, so it reads as nothing,
     * never as "0 residents".
     */
    private fun presenceLine(): String {
        val presence = lastPresence ?: return ""
        if (presence.residents.isEmpty()) return ""
        return " — ${presence.describe()}"
    }

    /**
     * " — L$ 1234" once the grid has answered the balance
     * request, " — L$ —" while the answer is still coming
     * (M6 balance, step 48 — docs/M6-BALANCE.md) — the flat
     * viewer's exact strings, so the wearer reads the same
     * balance in VR as on the flat viewer. The line always
     * stands once the loop runs (unlike the event lines,
     * which read "" before their first event): the balance
     * is account state, and "L$ —" says plainly that no
     * answer has landed yet instead of hiding the question.
     */
    private fun balanceLine(): String = " — ${balance.balanceText()}"

    /**
     * " — PAID L$ 50 TO Pyn" / " — PAYMENT FAILED" / " — L$
     * 50 FROM Pyn" for the last classified payment notice
     * (M6 pay, step 49 — docs/M6-PAY.md), or "" when no
     * notice stands. The text is composed at render time
     * from the live display-name cache, so a name resolving
     * after the notice renames the line at once (the
     * friends-list discipline — "Resident" until resolved,
     * never a UUID) — or from the live membership for a
     * group gift's confirmation (M6 step 59 —
     * docs/M6-PAY-GROUP.md), "Group chat" when the group
     * left the list. A received payment from an object
     * (M6 step 110 — docs/M6-OBJECT-PAYS-US.md) names it
     * from the live inspect cache instead — the object's
     * name when one stands, "Object <first 8 hex>" when
     * none does — so a tip jar paying the wearer back
     * never reads as a resident. A group dividend (M6
     * step 111 — docs/M6-GROUP-DIVIDEND.md) names its
     * group through [groupDividendName] instead — the
     * live membership, then the group-profile cache,
     * "Group <first 8 hex>" when neither names it — so
     * a dividend from the wearer's group never reads as
     * a resident either. The line stands until
     * the next notice or a fresh login — a payment is
     * account history, not a momentary event.
     */
    /**
     * The name a group-dividend source reads as on a pay
     * line (M6 step 111 — docs/M6-GROUP-DIVIDEND.md) —
     * the live membership first, the group-profile cache
     * second, "Group <first 8 hex>" when neither names
     * it. The membership is the direct source: a dividend
     * comes from a group the wearer belongs to, and the
     * list lands at login (AgentGroupDataUpdate, step 55).
     * The profile cache covers a group the list somehow
     * lacks (the step-52 lookup, asked for by the
     * Received branch when no name stands anywhere).
     * The membership's own fallback ("Group chat" for a
     * blank name) stands when the group is listed — the
     * list's discipline, the step-59 confirmation's.
     */
    private fun groupDividendName(id: UUID): String =
        groupMembership.member(id)?.displayName()
            ?: groupProfiles.nameFor(id)
            ?: groupDividendSourceName(id)

    private fun payLine(): String {
        val notice = paymentNotice
        val line = payNoticeLine(notice, { id ->
            // A group gift's confirmation names the group from
            // the live membership (M6 step 59) — "Group chat"
            // when the group left the list, the list's own
            // fallback discipline — never from the display-name
            // cache, which holds residents only. Any other
            // notice names a resident from the cache.
            if (notice is PayNotice.Confirmed && notice.isGroup) {
                groupMembership.member(id)?.displayName() ?: "Group chat"
            } else {
                regionConnect?.displayNames?.names?.get(id) ?: "Resident"
            }
        }, { id ->
            // An object paying us (M6 step 110): the name from
            // the live inspect cache when one stands (a blank
            // name is no name — the inspector reads a blank as
            // "-"), "Object <first 8 hex>" when none does.
            objectInspect.entryFor(id)?.name?.takeIf { it.isNotBlank() }
                ?: objectPaySourceName(id)
        }, ::groupDividendName) ?: return ""
        return " — $line"
    }

    /**
     * " — BOUGHT Oak Table" after a purchase confirms, " —
     * BUY FAILED" after one is refused (M6 object buy, step
     * 95 — docs/M6-OBJECT-BUY.md), or "" with no purchase
     * notice — the pay line's discipline: the line stands
     * until the next notice or a fresh login — a purchase is
     * account history, not a momentary event.
     */
    private fun buyLine(): String {
        val line = buyNoticeLine(buyNotice) ?: return ""
        return " — $line"
    }

    /**
     * " — PAID L$ 50 TO Vendor" after an object payment
     * confirms, " — PAYMENT FAILED" after one is refused
     * (M6 object pay, step 109 — docs/M6-OBJECT-PAY.md), or
     * "" with no object-pay notice — the pay line's
     * discipline: the line stands until the next notice or
     * a fresh login — a payment is account history, not a
     * momentary event.
     */
    private fun objectPayLine(): String {
        val line = objectPayNoticeLine(objectPayNotice) ?: return ""
        return " — $line"
    }

    /**
     * " — chat: Pyn: hello" while the log holds a line, or ""
     * before the first line arrives — plus " (2 unread)" while
     * lines arrived since the log was last read (the chat panel
     * is the reader now, docs/M6-CHAT.md step 2 — opening it
     * marks the log read, so the count means something).
     */
    private fun chatLine(): String {
        val latest = chatLog.lastLine ?: return ""
        return " — chat: ${latest.describe()}" +
            if (chatLog.unread > 0) " (${chatLog.unread} unread)" else ""
    }

    /**
     * " — IM: Pyn: hello" while any IM thread holds a line, or
     * "" before the first IM arrives — plus " (2 unread)" while
     * lines arrived since the log was last read (the IM thread
     * view is the reader, step 4 — opening a thread marks it
     * read, and lines arriving while it is open are read at
     * once; opening the chat panel does not clear it: an IM is
     * not public chat).
     */
    private fun imLine(): String {
        val latest = imLog.latestLine ?: return ""
        return " — IM: ${latest.describe()}" +
            if (imLog.totalUnread > 0) " (${imLog.totalUnread} unread)" else ""
    }

    /**
     * " — Group chat: Pyn: hello" (or " — Group <name>: Pyn:
     * hello" once the grid has named the session) while any
     * group session holds a line, or "" before the first group
     * line arrives — plus " (2 unread)" while lines arrived
     * since the log was last read (no group view exists yet to
     * read them — step 6's panel will clear the count session
     * by session; the status line is the only reader until
     * then, and it does not clear it: a group line is not
     * public chat and not a 1:1 IM).
     */
    private fun groupLine(): String {
        val session = groupLog.latestSession ?: return ""
        val latest = session.lastLine ?: return ""
        return " — Group ${session.displayName()}: ${latest.describe()}" +
            if (groupLog.totalUnread > 0) " (${groupLog.totalUnread} unread)" else ""
    }

    /**
     * " — Offer: Pyn: a gift" while any inventory offer is
     * logged, or "" before the first offer arrives — plus
     * " (2 unanswered)" while offers wait for an answer (the
     * offer view — step 9's panel — clears the count offer by
     * offer as the wearer answers them; the status line is not
     * a reader and never clears it: an offer is not public
     * chat, not a 1:1 IM, and not a group line).
     */
    private fun offerLine(): String {
        val latest = offerLog.latestEntry ?: return ""
        return " — Offer: ${latest.describe()}" +
            if (offerLog.totalUnanswered > 0) " (${offerLog.totalUnanswered} unanswered)" else ""
    }

    /**
     * " — Friend request: Pyn" while any friendship offer is
     * logged, or "" before the first offer arrives — plus
     * " (2 unanswered)" while offers wait for an answer (the
     * friend view — step 11's panel — clears the count offer
     * by offer as the wearer answers them; the status line is
     * not a reader and never clears it: a friendship offer is
     * not public chat, not a 1:1 IM, and not a group line).
     */
    private fun friendLine(): String {
        val latest = friendLog.latestEntry ?: return ""
        return " — Friend request: ${latest.describe()}" +
            if (friendLog.totalUnanswered > 0) " (${friendLog.totalUnanswered} unanswered)" else ""
    }

    /**
     * " — Pyn removed you" while any friend has ended the
     * friendship with us (M6 step 50), or "" before the first
     * one — the base's system message for the other side's
     * TerminateFriendship, in VR words. The notice stands
     * until a fresh login clears it: the friendship is gone
     * either way, and the status line is not a reader.
     */
    private fun friendRemovedLine(): String {
        val notice = friendRemovedNotice
        if (notice.isEmpty()) return ""
        return " — $notice"
    }

    /**
     * " — Pyn accepted your friend request" (or "— Pyn
     * declined your friend request") while any resident has
     * answered a friendship offer we sent (M6 step 80), or
     * "" before the first one — the grid's dialog-39/40
     * answer, in VR words. The notice stands until a fresh
     * login clears it: the friendship is joined (or not)
     * either way, and the status line is not a reader.
     */
    private fun friendAnswerLine(): String {
        val notice = friendAnswerNotice
        if (notice.isEmpty()) return ""
        return " — $notice"
    }

    /**
     * " — Left <name>" after the grid confirms a leave (M6
     * step 54), or "" before the first one — the flat status
     * line's record of the leave. The notice stands until a
     * fresh login clears it: the group is gone either way,
     * and the status line is not a reader.
     */
    private fun groupLeftLine(): String {
        val notice = groupLeftNotice
        if (notice.isEmpty()) return ""
        return " — $notice"
    }

    /**
     * " — Ejected <name>" after the grid confirms an eject
     * (M6 step 69), or "" before the first one — the flat
     * status line's record of the eject. The notice stands
     * until a fresh login clears it: the member is gone
     * either way, and the status line is not a reader.
     */
    private fun memberEjectedLine(): String {
        val notice = memberEjectedNotice
        if (notice.isEmpty()) return ""
        return " — $notice"
    }

    /**
     * " — Teleport lure: Pyn" while any teleport lure is
     * logged, or "" before the first lure arrives — plus
     * " (2 unanswered)" while lures wait for an answer (the
     * lure view — step 47's panel — clears the count lure by
     * lure as the wearer answers them; the status line is not
     * a reader and never clears it: a lure is not public
     * chat, not a 1:1 IM, and not a group line).
     */
    private fun lureLine(): String {
        val latest = lureLog.latestEntry ?: return ""
        return " — Teleport lure: ${latest.describe()}" +
            if (lureLog.totalUnanswered > 0) " (${lureLog.totalUnanswered} unanswered)" else ""
    }

    /**
     * " — Group invite: Pyn" while any group invitation is
     * logged, or "" before the first invitation arrives —
     * plus " (2 unanswered)" while invitations wait for an
     * answer (the invite view — step 51's panel — clears the
     * count invitation by invitation as the wearer answers
     * them; the status line is not a reader and never clears
     * it: an invitation is not public chat, not a 1:1 IM, and
     * not a group line).
     */
    private fun groupInviteLine(): String {
        val latest = groupInviteLog.latestEntry ?: return ""
        return " — Group invite: ${latest.describe(groupProfiles.nameFor(latest.groupId))}" +
            if (groupInviteLog.totalUnanswered > 0) " (${groupInviteLog.totalUnanswered} unanswered)" else ""
    }

    /**
     * " — Group notice: Dance night" while any group notice
     * has been pushed, or "" before the first push arrives —
     * the latest push only, never an answer to our own
     * request: a notice we asked for is not news. The group
     * is named from the membership when it is one, and the
     * line reads without a group name when the membership
     * has not named it yet — never a UUID.
     */
    private fun groupNoticeLine(): String {
        val latest = groupNotices.latest ?: return ""
        val groupName = groupMembership.member(latest.groupId)?.displayName()
        return " — Group notice: ${latest.subject}" +
            (groupName?.let { " ($it)" } ?: "")
    }

    /**
     * " — Dialog: Vendor" while any script dialog waits for
     * an answer, or "" before the first dialog arrives — plus
     * " (2 waiting)" while more than one waits (the dialog
     * view — step 29's panel — answers them one at a time,
     * oldest first; the status line is not a reader and never
     * clears it: a dialog is not public chat, not a 1:1 IM,
     * and not a group line).
     */
    private fun dialogLine(): String {
        val current = scriptDialogs.current ?: return ""
        return " — Dialog: ${current.describe()}" +
            if (scriptDialogs.totalWaiting > 1) " (${scriptDialogs.totalWaiting} waiting)" else ""
    }

    /**
     * " — Permission: <object>" while a script permission
     * request waits (M6 step 30), or "" when none does — the
     * flat status line's permission half. A request is not
     * public chat, not a 1:1 IM, and not a group line; the
     * status line names it and the count waiting, and the
     * question view — step 30's panel — answers them one at
     * a time, oldest first.
     */
    private fun questionLine(): String {
        val current = scriptQuestions.current ?: return ""
        return " — Permission: ${current.describe()}" +
            if (scriptQuestions.totalWaiting > 1) " (${scriptQuestions.totalWaiting} waiting)" else ""
    }

    /**
     * " — Muted: <object>" naming the last object muted
     * this login (M6 step 35), or "" before the first mute
     * — the flat status line's mute half. The line stands
     * after the mute (like the teleport line's last
     * result) so the wearer can read what went quiet
     * without reopening a view; a fresh login clears it.
     */
    private fun muteLine(): String {
        if (muteStatus.isEmpty()) return ""
        return " — Muted: $muteStatus"
    }

    /**
     * " — Teleport: ARRIVED" while a teleport status stands, or
     * "" before the first teleport (M6 step 19) — the flat
     * status line's teleport half. The status stands until the
     * next teleport (or the next login, which resets the form)
     * — the wearer can read the last result without reopening
     * the view.
     */
    private fun teleportLine(): String {
        // The open view's status (M6 step 21): the landmark
        // picker's while it is open, the teleport view's
        // otherwise — the flat line mirrors the view the
        // wearer is looking at, through setTeleportStatus.
        val status = if (landmarkOpen) landmarkStatus else teleportStatus
        if (status.isEmpty()) return ""
        return " — Teleport: $status"
    }

    /**
     * " — Filament platform ready (zero-copy, XR Vulkan device)" when
     * the platform was created, " — Filament platform unavailable:
     * <reason> (copy path in use)" when the best-effort create
     * failed, or "" before any create attempt.
     */
    private fun platformLine(): String {
        val facts = nativeFilamentPlatform.lastCreate ?: return ""
        return if (facts.kind == XrFilamentPlatformKind.READY) {
            " — Filament platform ready (zero-copy, XR Vulkan device)"
        } else {
            " — Filament platform unavailable: ${facts.reason} (copy path in use)"
        }
    }

    /**
     * " — renderer ready (Filament 1.81.0, Vulkan, sky scene,
     * zero-copy)" when the renderer draws straight into the XR
     * swapchain images, " — renderer ready (Filament 1.81.0,
     * Vulkan, sky scene, copy path)" when it renders into
     * offscreen targets for the copy pipeline — or "" when none.
     */
    private fun rendererLine(): String {
        val r = renderer ?: return ""
        val mode = if (r.isZeroCopy) "zero-copy" else "copy path"
        return " — renderer ready (Filament 1.81.0, Vulkan, sky scene" +
            ", $mode, ${r.eyesRendered} eyes rendered)" +
            copyLine()
    }

    /** " — copy ready (N copied, M failed)" or "" when no pipeline. */
    private fun copyLine(): String {
        val p = copyPipeline ?: return ""
        return " — copy ready (${p.copiesSucceeded} copied" +
            ", ${p.copiesFailed} failed, ${p.copiesSkipped} skipped)"
    }

    /** " — swapchains 2× 2064×2208 (format 100)" or "" when none were created. */
    private fun swapchainLine(swapchain: XrSwapchainFacts?): String {
        val views = swapchain?.views
        if (swapchain?.kind != XrSwapchainKind.CREATED || views.isNullOrEmpty()) return ""
        return " — swapchains ${views.size}× ${views[0].width}×${views[0].height}" +
            " (format ${views[0].format})"
    }

    /**
     * Builds the zero-copy session (Engine on the platform + one
     * Filament SwapChain per eye), or null when any step fails —
     * the caller then renders on the copy path. Best-effort: a
     * failure never throws, and any partial build is torn down
     * here (an Engine created but never wrapped is destroyed
     * natively; a wrapped Engine with a failed SwapChain is
     * destroyed through the Java object), so a failed build leaks
     * nothing. The caller owns the returned session: the renderer
     * destroys its Engine and SwapChains, and the platform is
     * destroyed after the renderer.
     */
    private fun tryBuildZeroCopySession(): ZeroCopySession? {
        val engineFacts = nativeFilamentEngine.createEngine()
        if (engineFacts.kind != XrFilamentEngineKind.READY) return null
        val enginePtr = engineFacts.enginePtr
        val engine = try {
            FilamentEngineFactory.wrapNativeEngine(enginePtr)
        } catch (t: Throwable) {
            nativeFilamentEngine.destroyEngine(enginePtr)
            return null
        }
        val leftHandle = nativeSwapchain.swapchainHandle(0)
        val rightHandle = nativeSwapchain.swapchainHandle(1)
        if (leftHandle == 0L || rightHandle == 0L) {
            engine.destroy()
            return null
        }
        val leftFacts = nativeFilamentEngine.createSwapchain(enginePtr, leftHandle)
        if (leftFacts.kind != XrFilamentEngineKind.READY) {
            engine.destroy()
            return null
        }
        val leftSwapChain = SwapChain.wrap(leftFacts.swapchainPtr)
        val rightFacts = nativeFilamentEngine.createSwapchain(enginePtr, rightHandle)
        if (rightFacts.kind != XrFilamentEngineKind.READY) {
            engine.destroySwapChain(leftSwapChain)
            engine.destroy()
            return null
        }
        val rightSwapChain = SwapChain.wrap(rightFacts.swapchainPtr)
        return ZeroCopySession(
            engine = engine,
            leftSwapChain = leftSwapChain,
            rightSwapChain = rightSwapChain,
            acquiredIndex = { eye ->
                val view = if (eye == XrCameraRig.XrEye.LEFT) 0 else 1
                nativeFilamentEngine.acquiredIndex(view).takeIf { it >= 0 }
            },
        )
    }

    /**
     * Enter / exit VR. The attach + swapchains + Filament platform
     * (best-effort, zero-copy part 1 — a platform failure never
     * aborts Enter VR; the copy path still renders) + renderer +
     * copy pipeline + begin + frame spaces + loop thread run on a
     * worker thread (xrCreateSession can block); every failure is
     * shown with its real reason and native code, never a fake
     * session. A failed swapchain create detaches the session
     * again (see QuestVrSession), so Enter VR retries cleanly —
     * and a failed renderer create destroys the swapchains and
     * detaches too, for the same reason; a failed frame-spaces
     * create destroys the renderer, the swapchains, and the
     * session too. Exit VR stops the loop thread first (bounded
     * join — a thread stuck in xrWaitFrame reports, but never
     * blocks the exit), destroys the frame spaces, then the
     * renderer, then the Filament platform, then ends the session,
     * then drops the copy pipeline. The renderer goes before the
     * platform in zero-copy mode: the Engine must never outlive
     * its platform (the native platform destroy refuses while an
     * Engine exists).
     */
    private fun onVrClicked() {
        vrButton.isEnabled = false
        Thread {
            val message = try {
                if (session.state == XrSessionState.SESSION_RUNNING) {
                    frameLoop?.requestStop()
                    frameLoopThread?.join(5000)
                    val loopStopped = frameLoopThread?.isAlive != true
                    frameLoop = null
                    // The pose calibration dies with the VR session
                    // (docs/M3-CALIBRATION.md): the LOCAL origin is
                    // re-established each time VR starts, so an
                    // offset measured against the old one would
                    // face the avatar wrong. The wearer
                    // re-calibrates after re-entering VR.
                    poseCalibration = PoseCalibration.NONE
                    frameLoopThread = null
                    frameDriver = null
                    val spaces = session.destroyFrameSpaces()
                    // Teardown order is the dependency order: the
                    // renderer first (in zero-copy mode its Engine
                    // is built on the platform — an Engine must
                    // never outlive its platform, and the native
                    // platform destroy refuses while one exists),
                    // then the platform (it borrows the session's
                    // Vulkan handles, so it goes before the
                    // session ends). A destroy failure is reported
                    // below like the other teardown steps.
                    renderer?.destroy()
                    renderer = null
                    val platformCall = nativeFilamentPlatform.destroy()
                    session.endSession()
                    // The session end destroys the quad swapchain
                    // with the projection swapchains; the panel
                    // controller dies with it.
                    panelController = null
                    // The panel goes with the session (M6 step 114):
                    // Exit VR hid the panel, so every view that
                    // lived on it closes with it — and
                    // closeChatPanel is the one list of those
                    // views (chat, radar, IM, group, offer,
                    // friend, friends list, profile with its
                    // arms and pickers, inspector with its buy
                    // arm, dialog, question, inventory with its
                    // pickers, teleport, lure, group-invite,
                    // landmark, sit — and, since M6 step 115, the
                    // object-pay view, the mute list, the
                    // membership list with its leave arm, the
                    // notices view with its composer and
                    // attachment picker, the members view with its
                    // role-assign picker, and the roles view with
                    // its powers view, powers editor, role create
                    // and its delete / rename / description /
                    // title arms). The teardown used to
                    // duplicate only part of that list, which is
                    // how the dialog, question, inspector, offer,
                    // friend, friends-list, group-invite,
                    // inventory, lure and picker views survived
                    // Exit VR (M6 step 113's named gap) — one
                    // call now closes them all, and a view added
                    // to closeChatPanel closes on Exit VR with
                    // it, so the two sites can never drift again.
                    // The panel controller is already null here,
                    // so closeChatPanel's hide() is a no-op, and
                    // its typing stop + keyboard reset are the
                    // step-78 teardown lines. A payment, purchase
                    // or object payment already sent is untouched
                    // (its confirmation still lands on the flat
                    // status line).
                    closeChatPanel()
                    // The capture view goes with the panel (M5 step
                    // 4) — the toggles stand, the view just closes.
                    captureOpen = false
                    captureStatus = ""
                    // The radar's range state goes with it too (M6
                    // step 28) — the coarse feed stands, the range
                    // resets to the nearby view.
                    lastCoarseNearby = CoarseNearby.EMPTY
                    radarRange = RadarRangeMode.NEARBY
                    // The drafts are unsent text from the old VR
                    // session, so they clear (M6 steps 2/4/6) —
                    // the logs stand, and clear on the next login.
                    chatDraft = ""
                    chatCursor = 0
                    chatStatus = ""
                    imDraft = ""
                    imCursor = 0
                    imStatus = ""
                    groupDraft = ""
                    groupCursor = 0
                    groupStatus = ""
                    // The teleport view's form goes with it too (M6
                    // step 19) — it resets to the defaults, its
                    // status clears the same way.
                    teleportForm = TeleportForm()
                    teleportStatus = ""
                    teleportStatusError = false
                    // The landmark picker goes with it as well
                    // (M6 step 21) — a picker from the old login
                    // never rides into the new one.
                    landmarkPage = 0
                    landmarkStatus = ""
                    landmarkStatusError = false
                    landmarkLoading = false
                    // The history picker goes with it too (M6
                    // step 60) — a picker from the old login
                    // never rides into the new one.
                    historyOpen = false
                    historyPage = 0
                    // The sit view's pose goes with it too (M6
                    // step 31) — a fresh login's avatar starts
                    // standing, and the old login's touched object
                    // is not the new one's target.
                    sitState = VrSitState.EMPTY
                    sitStatusError = false
                    // The script views' unsent text and statuses
                    // go with it too (M6 steps 29/30): the dialog
                    // draft is unsent text from the old VR
                    // session, and a status names a send that
                    // already landed or failed — closeChatPanel
                    // keeps both across a panel close, but Exit VR
                    // ends the session, so they die here. The
                    // queues stand (a pending dialog is still
                    // pending — a new arrival re-opens the view),
                    // and a sent answer is untouched.
                    dialogDraft = ""
                    dialogCursor = 0
                    dialogStatus = ""
                    dialogStatusError = false
                    questionStatus = ""
                    questionStatusError = false
                    // The offer and friend views' statuses go with
                    // it too (M6 steps 9/11): a status names a send
                    // that already landed or failed, and the logs
                    // stand. An unanswered offer stays unanswered,
                    // and the wearer answers it from the chat
                    // view's OFFERS button next time — same for a
                    // friend request, from FRIENDS.
                    offerStatus = ""
                    offerStatusError = false
                    friendStatus = ""
                    friendStatusError = false
                    // The rest of the panel views' statuses go with
                    // it too (M6 step 115): membership, notices,
                    // members, roles and the mute list — each names
                    // a send that already landed or failed ("LEFT
                    // <name>", "SENT — <subject>", "EJECTED
                    // <name>", "RENAMED <name>", "UNMUTED <name>",
                    // or the refusal), and the stores stand, so the
                    // wearer reads them again from their views next
                    // time. closeChatPanel keeps them across a panel
                    // close, but Exit VR ends the session, so they
                    // die here — the dialog / question / offer /
                    // friend statuses' rule.
                    membershipStatus = ""
                    membershipStatusError = false
                    noticesStatus = ""
                    noticesStatusError = false
                    membersStatus = ""
                    membersStatusError = false
                    rolesStatus = ""
                    rolesStatusError = false
                    muteListStatus = ""
                    muteListStatusError = false
                    // The group-pay arm goes with it too (M6 steps
                    // 108/109): a standing payment draft can never
                    // fire later by surprise (the memo doc's rule),
                    // and the arm is unsent text from the old VR
                    // session — closeChatPanel leaves it standing
                    // across a panel close (the step-108 doc's
                    // explicit rule), but Exit VR ends the session,
                    // so it dies here. A payment already sent is
                    // untouched — its confirmation still lands on
                    // the flat status line.
                    groupPayArmed = false
                    groupPayDraft = ""
                    groupPayCursor = 0
                    groupPayMemoDraft = ""
                    groupPayMemoCursor = 0
                    // The role-creation draft goes with it too (M6,
                    // step 74): a short draft, the chat draft's rule
                    // (the step-74 doc's own words) — it stands
                    // across a panel close and dies with the VR
                    // session. The notice composer's drafts do NOT
                    // die here: the step-61 doc says they stand
                    // across Exit VR, a deliberate exception for a
                    // long-form draft, and the picked attachment
                    // stands with them.
                    roleCreateName = ""
                    roleCreateCursor = 0
                    roleCreatePowers = RoleCreatePowers.EMPTY
                    copyPipeline = null
                    val swapchainCall = session.lastSwapchainCall
                    val quadCall = session.lastQuadCall
                    val call = session.lastSessionCall
                    if (!loopStopped) {
                        "VR session ended, but the frame loop thread did not stop."
                    } else if (!spaces.ok) {
                        "VR session ended, but frame spaces destroy failed: ${spaces.reason}"
                    } else if (!platformCall.ok) {
                        "VR session ended, but Filament platform destroy failed: ${platformCall.reason}"
                    } else if (swapchainCall != null && !swapchainCall.ok) {
                        "VR session ended, but swapchain destroy failed: ${swapchainCall.reason}"
                    } else if (quadCall != null && !quadCall.ok) {
                        "VR session ended, but quad swapchain destroy failed: ${quadCall.reason}"
                    } else if (call != null && !call.ok) {
                        "VR session ended, but detach failed: ${call.reason}"
                    } else {
                        "VR session ended."
                    }
                } else {
                    val attach = session.attachNativeSession()
                    if (attach.kind != XrSessionAttachKind.ATTACHED) {
                        "VR attach failed: ${attach.reason}"
                    } else {
                        val swapchains = session.createSwapchains()
                        if (swapchains.kind != XrSwapchainKind.CREATED) {
                            "VR swapchains failed: ${swapchains.reason}" +
                                (swapchains.xrResult?.let { " (XrResult $it)" } ?: "")
                        } else {
                            // The login panel's quad swapchain (M2
                            // VR panels): best-effort — the flat
                            // login form is still there if it is
                            // unavailable, so a failure never
                            // aborts Enter VR. The panel is shown
                            // while the login form is up (before
                            // login) and hidden on login success.
                            val quadFacts = session.createQuadSwapchain()
                            val panel = if (quadFacts.kind == XrQuadKind.CREATED) {
                                VrPanelController(
                                    VrPanelGeometry.DEFAULT,
                                    QuadImageSourceAdapter(nativeQuad),
                                    // The live login form's pixels
                                    // (M4 step 4) — the panel shows
                                    // the form, not the placeholder.
                                    pixelsProvider = { formPixelsForFrame() },
                                )
                            } else {
                                null
                            }
                            panelController = panel
                            // A fresh panel is a fresh keyboard (M4
                            // step 5) — a re-enter never inherits a
                            // stale keyboard view.
                            stopTyping()
                            keyboardField = null
                            keyboard.reset()
                            // A fresh panel is a fresh capture view
                            // too (M5 step 4) — a re-enter starts
                            // on the form, the toggles stand.
                            captureOpen = false
                            captureStatus = ""
                            if (panel != null && viewerSession == null) {
                                panel.show()
                            }
                            // The Filament platform (zero-copy part
                            // 1) + Engine (part 2): best-effort —
                            // the copy path still renders if either
                            // is unavailable, so a failure never
                            // aborts Enter VR. The status line
                            // reports it (platformLine /
                            // rendererLine).
                            nativeFilamentPlatform.create()
                            val zeroCopySession = tryBuildZeroCopySession()
                            val firstView = swapchains.views[0]
                            var rendererError: String? = null
                            val createdRenderer = try {
                                FilamentStereoRenderer(
                                    // The session feed's provider
                                    // when logged in; null before
                                    // login, and the scene draws
                                    // the sky until a snapshot
                                    // arrives (docs/M2-SESSION-FEED.md).
                                    worldSceneFactory = { engine -> SyncedWorldScene(engine, applicationContext, viewerSession?.snapshotProvider, avatarPoseProvider = { frameLoop?.lastDriven }, yawOffsetProvider = { currentRigPlacement()?.frameOffsetRadians ?: 0f }, panelLaserProvider = { if (panelController?.visible == true) frameLoop?.lastPanelPointer?.laser else frameLoop?.lastObjectTouchLaser }, rigPlacementProvider = { frameLoop?.lastRigPlacement }, captureIndicatorProvider = { if (viewerSession != null) frameLoop?.lastCaptureIndicator else null }, highlightProvider = { frameLoop?.lastObjectHighlight }, ownAgentIdProvider = { viewerSession?.agentUuid }, presenceListener = { presence -> lastPresence = presence; runOnUiThread { renderStatus() }; val unresolved = presence.residents.filter { !it.nameResolved }.map { it.agentId }.toSet(); if (unresolved.isNotEmpty()) regionScope.launch { regionConnect?.resolveDisplayNames(unresolved) } }, namesProvider = { regionConnect?.displayNames?.names ?: emptyMap() }, wornMesh = wornMeshAttachments, bakedTextures = bakedTextures, attachmentFaceTextures = attachmentFaceTextures, textureFetcher = { regionConnect?.textureFetcher }) },
                                    swapchainWidth = firstView.width,
                                    swapchainHeight = firstView.height,
                                    layout = SwapchainLayout.PER_EYE,
                                    // The copy pipeline reads the
                                    // targets back — the renderer
                                    // must issue readPixels per eye.
                                    // Zero-copy mode renders
                                    // straight into the swapchain
                                    // images, so there is nothing
                                    // to read back.
                                    readbackEnabled = zeroCopySession == null,
                                    zeroCopy = zeroCopySession,
                                )
                            } catch (t: Throwable) {
                                rendererError = t.message
                                    ?: t::class.simpleName ?: "unknown error"
                                null
                            }
                            if (createdRenderer == null) {
                                // A renderer that failed to build
                                // never owned the zero-copy
                                // session: tear it down here (the
                                // session builder only returns
                                // complete sessions), then the
                                // platform (after the Engine),
                                // the swapchains, and the session.
                                // The panel dies with the session
                                // (its swapchain is destroyed by
                                // the detach cleanup), so drop the
                                // controller too.
                                zeroCopySession?.let { zc ->
                                    zc.engine.destroySwapChain(zc.leftSwapChain)
                                    zc.engine.destroySwapChain(zc.rightSwapChain)
                                    zc.engine.destroy()
                                }
                                nativeFilamentPlatform.destroy()
                                panelController = null
                                session.destroySwapchains()
                                session.detachNativeSession()
                                "VR renderer failed: $rendererError"
                            } else {
                                renderer = createdRenderer
                                copyPipeline = if (zeroCopySession == null) {
                                    EyeCopyPipeline(
                                        readback = createdRenderer,
                                        swapchain = nativeSwapchain,
                                        copy = nativeCopy,
                                    )
                                } else {
                                    null
                                }
                                session.beginSession()
                                val spaces = session.createFrameSpaces()
                                if (!spaces.ok) {
                                    copyPipeline = null
                                    createdRenderer.destroy()
                                    renderer = null
                                    nativeFilamentPlatform.destroy()
                                    panelController = null
                                    session.destroySwapchains()
                                    session.detachNativeSession()
                                    "VR frame spaces failed: ${spaces.reason}" +
                                        (spaces.xrResult?.let { " (XrResult $it)" } ?: "")
                                } else {
                                    // The M3 capture (per-frame
                                    // sampling): best-effort — a
                                    // failed create never aborts
                                    // Enter VR, the loop renders
                                    // without a sampler then (the
                                    // status line says which).
                                    val captureFacts = session.createCapture()
                                    val captureSampler =
                                        if (captureFacts.kind == XrSampleKind.OK) {
                                            // The panel pointer
                                            // (M4 step 3): the
                                            // sampler steps it from
                                            // the controllers' aim
                                            // poses while the login
                                            // panel is shown, so the
                                            // laser + hover + click
                                            // ride the same frames as
                                            // the panel. The geometry
                                            // is the panel
                                            // controller's default,
                                            // so the hit matches the
                                            // submitted quad exactly.
                                            CaptureSampler(
                                                nativeSample,
                                                panelGeometry = VrPanelGeometry.DEFAULT,
                                                panelActive = { panelController?.visible == true },
                                            )
                                        } else {
                                            null
                                        }
                                    // The M5 face tracker (per-frame
                                    // face sampling): best-effort — a
                                    // failed create never aborts
                                    // Enter VR, the loop renders
                                    // without a face sampler then
                                    // (the status line says which).
                                    // No tracker on a headset
                                    // without face cameras is not a
                                    // failure: the facts say so and
                                    // no sampler is built.
                                    val faceFacts = session.createFaceTracker()
                                    val faceSampler =
                                        if (faceFacts.faceCreated == true) {
                                            FaceSampler(nativeFace)
                                        } else {
                                            null
                                        }
                                    val driver = StereoFrameDriver(
                                        { session.state },
                                        firstView.width,
                                        firstView.height,
                                        SwapchainLayout.PER_EYE,
                                    )
                                    frameDriver = driver
                                    val loop = FrameLoop(
                                        nativeFrame,
                                        driver,
                                        createdRenderer,
                                        SwapchainEyeImagesAdapter(nativeSwapchain),
                                        copyPipeline,
                                        captureSampler,
                                        faceSampler,
                                        // Zero-copy mode: the loop
                                        // renders through the
                                        // driver's zero-copy path
                                        // (no adapter acquire /
                                        // release, no copy) and the
                                        // renderer reports the
                                        // acquired indices. Copy
                                        // mode passes null and the
                                        // loop runs exactly as before.
                                        zeroCopy = if (zeroCopySession != null) createdRenderer else null,
                                        // The login panel: null when
                                        // the quad swapchain was not
                                        // created, and the loop
                                        // renders without a panel
                                        // then. Shown while the login
                                        // form is up; hidden on login.
                                        panel = panel,
                                        // A panel click reaches the
                                        // form's fields (M4 step 4).
                                        onPanelClick = { click -> onPanelClick(click) },
                                        // A Y press toggles the chat
                                        // panel (M6 step 2).
                                        onChatToggle = { onChatToggle() },
                                        // An X press toggles the radar
                                        // panel (M6 step 27).
                                        onRadarToggle = { onRadarToggle() },
                                        // The per-frame tick (M6 step 91):
                                        // a record request whose reply
                                        // never comes times out on the
                                        // frame it ages out — and (M6 step
                                        // 92) a live typing episode's start
                                        // is re-sent before the peer's
                                        // 15-second expiry clears it — and
                                        // (M6 step 106) a manual balance
                                        // refresh whose reply never comes
                                        // times out the same way.
                                        onFrameTick = { onRecordRequestTick(); onTypingResendTick(); onFriendAddTick(); onGroupSearchTick(); onEventSearchTick(); onPlaceSearchTick(); onPlaceTeleportTick(); onBalanceRefreshTick() },
                                        // The world snapshot's
                                        // objects, for the object-
                                        // touch ray (M6 step 23) —
                                        // null before login, so the
                                        // touch never steps on sky.
                                        snapshotProvider = { viewerSession?.snapshotProvider?.snapshot() },
                                        // A tap on a world object
                                        // sends the grab+degrab
                                        // pair (M6 step 23).
                                        onObjectDrag = { event -> onObjectDrag(event) },
                                        // The capture toggles (M5
                                        // step 4): the loop reads
                                        // the effective toggles
                                        // once per iteration, so a
                                        // flip takes effect the
                                        // same frame.
                                        togglesProvider = { effectiveCaptureToggles() },
                                        // The rig placement (M2
                                        // follow-up): the loop reads
                                        // it once per iteration, so
                                        // the camera sits in region
                                        // space once logged in.
                                        rigPlacementProvider = { currentRigPlacement() },
                                    )
                                    frameLoop = loop
                                    val loopThread = Thread { loop.run() }
                                    loopThread.isDaemon = true
                                    loopThread.start()
                                    frameLoopThread = loopThread
                                    // The live indicator (M5 step
                                    // 4): "Face live." only when the
                                    // face sampler exists AND the
                                    // face toggle is effectively
                                    // on — a sampler with the toggle
                                    // off says so, not "live". The
                                    // toggle summary closes the
                                    // line, so the flat status view
                                    // always shows what is actually
                                    // driving the avatar.
                                    val effectiveToggles = effectiveCaptureToggles()
                                    "VR session running on ${attach.systemName ?: "headset"}." +
                                        if (captureSampler != null) {
                                            " Capture live."
                                        } else {
                                            " Capture unavailable: ${captureFacts.reason}"
                                        } +
                                        if (faceSampler != null && effectiveToggles.face) {
                                            " Face live."
                                        } else if (faceSampler != null) {
                                            " Face off (toggle)."
                                        } else if (faceFacts.reason.isNotEmpty()) {
                                            " Face unavailable: ${faceFacts.reason}"
                                        } else {
                                            " Face unavailable."
                                        } +
                                        " Toggles: ${effectiveToggles.describe()}." +
                                        if (panel != null) {
                                            " Panel live."
                                        } else {
                                            " Panel unavailable: ${quadFacts.reason}"
                                        }
                                }
                            }
                        }
                    }
                }
            } catch (t: Throwable) {
                t.message ?: "VR session failed: ${t::class.simpleName}"
            }
            runOnUiThread {
                vrStatusView.text = message
                renderStatus()
            }
        }.start()
    }

    private fun onLoginClicked() {
        val request = QuestLoginRequest(
            gridKey = gridField.text.toString().trim().ifEmpty { "agni" },
            username = userField.text.toString(),
            password = passwordField.text.toString(),
            start = startField.text.toString().trim().ifEmpty { "last" },
            agreeToTos = tosBox.isChecked,
            readCritical = criticalBox.isChecked,
            mfaToken = mfaField.text.toString().trim(),
        )
        val problem = validateLoginRequest(request)
        if (problem != null) {
            loginStatusView.text = problem
            formStatusError = true
            refreshFormSnapshot()
            return
        }
        loginButton.isEnabled = false
        loginStatusView.text = "Logging in…"
        loggingIn = true
        formStatusError = false
        refreshFormSnapshot()
        Thread {
            val result = try {
                coreLogin.login(request)
            } catch (t: Throwable) {
                CoreLoginResult.Failed(t.message ?: "Login failed")
            } finally {
                // The password and the single-use MFA code never linger
                // in the fields after an attempt.
                runOnUiThread {
                    passwordField.setText("")
                    mfaField.setText("")
                }
            }
            runOnUiThread {
                loginButton.isEnabled = true
                loggingIn = false
                formStatusError = result !is CoreLoginResult.LoggedIn
                loginStatusView.text = when (result) {
                    is CoreLoginResult.LoggedIn -> {
                        // The session feed starts here: the login
                        // facts become the grid session whose
                        // snapshots the renderer draws — and the
                        // region connect opens the simulator
                        // circuit from the reply's region facts, so
                        // live objects start flowing into it.
                        // The login form is gone now, so the VR
                        // panel hides too — the world is the UI
                        // then. (If VR is entered after login,
                        // the panel is never shown in the first
                        // place.)
                        panelController?.hide()
                        // The keyboard goes with the panel (M4
                        // step 5) — the world is the UI now, and a
                        // later re-enter starts on the form.
                        stopTyping()
                        keyboardField = null
                        keyboard.reset()
                        // The capture view goes with the panel too
                        // (M5 step 4) — the toggles stand (they
                        // are stored, not panel state), the view
                        // just closes.
                        captureOpen = false
                        captureStatus = ""
                        regionConnect?.disconnect()
                        wornMeshAttachments = null
                        bakedTextures = null
                        attachmentFaceTextures = null
                        viewerSession = ViewerSession(result.avatarName, result.agentId)
                        // A fresh login is a fresh chat log (M6
                        // chat, step 1 — docs/M6-CHAT.md): a new
                        // region is a new conversation.
                        chatLog = VrChatLog.EMPTY
                        // The IM log goes with it (M6 chat, step
                        // 3): same fresh-conversation rule, one
                        // thread per correspondent.
                        imLog = VrImLog.EMPTY
                        // The typing presence goes with it (M6
                        // chat, step 7): same fresh-conversation
                        // rule — nobody is typing in a conversation
                        // that has not started yet.
                        typing = VrTyping.EMPTY
                        // The outbound typing episode goes with it
                        // too (M6, step 78): a start out for the
                        // old account's conversation is not a
                        // start for the new one — and the old
                        // circuit is gone, so there is no stop to
                        // send; the peer's 15-second expiry ends
                        // the stale presence on their side.
                        typingSend = VrTypingSend.EMPTY
                        // The group log goes with it (M6 chat,
                        // step 5): same fresh-conversation rule,
                        // one session per group conversation.
                        groupLog = VrGroupLog.EMPTY
                        // The membership list goes with it (M6,
                        // step 55): same fresh-conversation rule
                        // — the new region's group list arrives
                        // on its own AgentGroupDataUpdate, and a
                        // membership from the old region is not a
                        // membership in the new one. The view
                        // closes with it, and a leave in flight
                        // dies with the list.
                        groupMembership = VrMembership.EMPTY
                        // The tag goes with it (M6 step 56):
                        // the grid's own active group is not in
                        // AgentGroupDataUpdate, so a fresh login
                        // clears the record instead of replaying
                        // the old tag.
                        activeGroup = GroupActivate.EMPTY
                        groupMembershipOpen = false
                        membershipGroupId = null
                        membershipPage = 0
                        membershipStatus = ""
                        membershipStatusError = false
                        // The group-pay arm goes with the view
                        // (M6 step 59): a standing draft can
                        // never fire later by surprise.
                        groupPayArmed = false
                        groupPayDraft = ""
                        groupPayCursor = 0
                        // The group-search flow goes with the
                        // view too (M6 step 117): a standing
                        // name, a standing arm, or a join in
                        // flight never carries into the new
                        // region.
                        clearGroupSearch()
                        // The event-search flow goes with the
                        // view too (M6 step 118): a standing
                        // text, a standing arm, or an open
                        // detail never carries into the new
                        // region.
                        clearEventSearch()
                        // The place-search flow goes with the
                        // view too (M6 step 119): the same
                        // fresh-region rule.
                        clearPlaceSearch()
                        groupPayMemoDraft = ""
                        groupPayMemoCursor = 0
                        // The offer log goes with it (M6 chat,
                        // step 8): same fresh-conversation rule —
                        // an offer from the old region is not
                        // waiting in the new one.
                        offerLog = VrOfferLog.EMPTY
                        // The friend log goes with it (M6 chat,
                        // step 10): same fresh-conversation rule —
                        // a friendship offer from the old region
                        // is not waiting in the new one.
                        friendLog = VrFriendLog.EMPTY
                        // The lure log goes with it (M6, step 47):
                        // same fresh-conversation rule — a lure
                        // from the old region is not waiting in
                        // the new one. The view closes with it.
                        lureLog = VrLureLog.EMPTY
                        lureOpen = false
                        lureSessionId = null
                        lureStatus = ""
                        lureStatusError = false
                        // The teleport history goes with it (M6,
                        // step 60): same fresh-conversation rule
                        // — an arrival from the old region is not
                        // a destination in the new one. The view
                        // closes with it.
                        teleportHistory = TeleportHistory.EMPTY
                        historyOpen = false
                        historyPage = 0
                        // The group-invite log goes with it (M6,
                        // step 51): same fresh-conversation rule
                        // — an invitation from the old region is
                        // not waiting in the new one. The view
                        // closes with it, and an in-flight
                        // capability answer dies with the log.
                        groupInviteLog = VrGroupInviteLog.EMPTY
                        groupInviteOpen = false
                        groupInviteSessionId = null
                        groupInviteStatus = ""
                        groupInviteStatusError = false
                        groupInviteAnswering = emptySet()
                        // The group names go with it (M6, step
                        // 52): same fresh-conversation rule — a
                        // name from the old region is not a name
                        // in the new one, and the lookup re-asks
                        // for the groups the new region's
                        // invitations name.
                        groupProfiles = VrGroupProfiles.EMPTY
                        // The group notices go with it (M6, step
                        // 57): same fresh-conversation rule — a
                        // notice from the old region is not
                        // waiting in the new one. The view closes
                        // with it, and a list / body request in
                        // flight dies with the store.
                        groupNotices = VrGroupNotices.EMPTY
                        groupNoticesOpen = false
                        noticesGroupId = null
                        noticesNoticeId = null
                        noticesPage = 0
                        noticesStatus = ""
                        noticesStatusError = false
                        noticesListsRequested = emptySet()
                        noticesBodiesRequested = emptySet()
                        // The group members go with it (M6, step
                        // 66): same fresh-conversation rule — a
                        // member list from the old region is not
                        // this region's list. The view closes
                        // with it, and a list request in flight
                        // dies with the store.
                        groupMembers = VrGroupMembers.EMPTY
                        groupMembersOpen = false
                        membersGroupId = null
                        membersMemberId = null
                        rolesAssignOpen = false
                        rolesAssignPage = 0
                        membersPage = 0
                        membersStatus = ""
                        membersStatusError = false
                        membersListsRequested = emptySet()
                        // The role assignments go with it (M6,
                        // step 72): the record belongs to the
                        // login, not the region — a new login
                        // starts with no assignments of its own.
                        roleAssignments = VrRoleAssignments.EMPTY
                        // The group roles go with it (M6, step
                        // 70): same fresh-conversation rule — a
                        // role list from the old region is not
                        // this region's list. The view closes
                        // with it, and a list request in flight
                        // dies with the store.
                        groupRoles = VrGroupRoles.EMPTY
                        groupRolesOpen = false
                        rolesGroupId = null
                        rolesRoleId = null
                        roleDelete = roleDelete.disarm()
                        roleRenameDraft = ""
                        roleRenameCursor = 0
                        roleRenameRoleId = null
                        roleDescriptionDraft = ""
                        roleDescriptionCursor = 0
                        roleDescriptionRoleId = null
                        roleTitleDraft = ""
                        roleTitleCursor = 0
                        roleTitleRoleId = null
                        roleCreateOpen = false
                        roleCreatePickOpen = false
                        roleCreateName = ""
                        roleCreateCursor = 0
                        roleCreatePowers = RoleCreatePowers.EMPTY
                        roleCreatePage = 0
                        rolesPowersOpen = false
                        rolesPowersPage = 0
                        rolesPowersEditOpen = false
                        rolesPowersEditPage = 0
                        rolePowersDraft = RolePowersDraft.EMPTY
                        rolePowersDraftRoleId = null
                        rolesPage = 0
                        rolesStatus = ""
                        rolesStatusError = false
                        rolesListsRequested = emptySet()
                        // The composer goes with it too (M6,
                        // step 61): a draft for the old login's
                        // group has nowhere to go on the new one.
                        noticeComposeOpen = false
                        noticeSubjectDraft = ""
                        noticeSubjectCursor = 0
                        noticeBodyDraft = ""
                        noticeBodyCursor = 0
                        noticeComposeStatus = ""
                        noticeComposeStatusError = false
                        // The picked attachment goes with it too
                        // (M6, step 62): it was for the old
                        // login's notice, and the picker with it.
                        noticeAttachment = null
                        noticeAttachOpen = false
                        noticeAttachFolderId = null
                        noticeAttachPage = 0
                        noticeAttachStatus = ""
                        noticeAttachStatusError = false
                        noticeAttachLoadingFolder = null
                        // The first-life picture picker goes
                        // with it too (M6, step 100): it was
                        // for the old login's profile, and
                        // the picker with it.
                        firstLifePictureOpen = false
                        firstLifePictureFolderId = null
                        firstLifePicturePage = 0
                        firstLifePictureStatus = ""
                        firstLifePictureStatusError = false
                        firstLifePictureLoadingFolder = null
                        // The profile picture picker goes with
                        // it too (M6, step 101): it was for
                        // the old login's profile, and the
                        // picker with it.
                        profilePictureOpen = false
                        profilePictureFolderId = null
                        profilePicturePage = 0
                        profilePictureStatus = ""
                        profilePictureStatusError = false
                        profilePictureLoadingFolder = null
                        // The script-dialog queue goes with it
                        // (M6 step 29): same fresh-conversation
                        // rule — a dialog from the old region is
                        // not waiting in the new one. The view
                        // closes with it; a draft for a dismissed
                        // dialog dies with the dialog.
                        scriptDialogs = VrScriptDialogs.EMPTY
                        dialogOpen = false
                        dialogOpenedPanel = false
                        dialogDraft = ""
                        dialogCursor = 0
                        dialogStatus = ""
                        // The script-question queue goes with it
                        // (M6 step 30): same fresh-conversation
                        // rule — a request from the old region is
                        // not waiting in the new one. The view
                        // closes with it.
                        scriptQuestions = VrScriptQuestions.EMPTY
                        questionOpen = false
                        questionOpenedPanel = false
                        questionStatus = ""
                        // The mute set goes with it (M6 step 35):
                        // the record belongs to the login — what
                        // this login muted — so a fresh login
                        // starts unmuted, the same rule as the
                        // worn set and the gesture record. The
                        // grid keeps its own record (the
                        // UpdateMuteListEntry the MUTE tap sent),
                        // and the seed fetch — when it lands —
                        // re-seeds this set from it.
                        mutedObjects = VrMute.EMPTY
                        muteStatus = ""
                        // The mute names, the unsynced marks and
                        // the mute-list view go with it (M6 step
                        // 37): the names belong to the old login's
                        // set — a fresh login starts with no names
                        // until the seed lands them — and the view
                        // closes with the panel, like the inventory
                        // view it hangs from.
                        mutedObjectNames = emptyMap()
                        mutedResidentNames = emptyMap()
                        mutedGroupNames = emptyMap()
                        unsyncedMuteIds = emptySet()
                        muteListOpen = false
                        muteListRowId = null
                        muteListStatus = ""
                        muteListStatusError = false
                        // The touch result goes with it (M6, step
                        // 23): a touch from the old login is not
                        // waiting in the new one.
                        touchStatus = ""
                        // The inventory skeleton goes with it (M6,
                        // step 12 — docs/M6-INVENTORY.md): the
                        // login reply's inventory root + system
                        // folders — the calling-card folder the
                        // friend answers file into now comes from
                        // here instead of the zero UUID. A new
                        // account is a new inventory, so a fresh
                        // login replaces the whole skeleton.
                        inventory = VrInventory.fromLogin(result.inventoryRootId, result.inventorySkeleton)
                        // The friends list goes with it (M6,
                        // step 39 — docs/M6-FRIENDS-LIST.md): the
                        // login reply's buddy list — ids + rights,
                        // no names, all offline until the grid's
                        // OnlineNotification says otherwise. A new
                        // account is a new friends list, so a fresh
                        // login replaces the whole list.
                        friends = VrFriends.fromLogin(result.buddies)
                        // The worn set goes with it (M6, step 15):
                        // the record belongs to the login — what
                        // this login rezzed — so a fresh login
                        // starts unworn, even when the grid still
                        // has the attachment on (the grid never
                        // sends the item id back, so the shell
                        // cannot re-derive it from the scene — the
                        // outfit record below re-derives it from
                        // the Current Outfit Folder instead, M6
                        // step 18).
                        wear = VrWear.EMPTY
                        // The outfit goes with it (M6, step 18):
                        // the worn attachments from before this
                        // login belong to the account, so a fresh
                        // login starts with an empty outfit until
                        // the COF fetch lands its links — a stale
                        // outfit never stands while the new one is
                        // in flight.
                        outfit = VrOutfit.EMPTY
                        // The point picker goes with it (M6,
                        // step 17): it names an item from the old
                        // account's inventory, so a fresh login
                        // closes it instead of offering the old
                        // item's points.
                        closePointPicker()
                        // The worn clothing goes with it (M6,
                        // step 16): the record belongs to the
                        // login — the grid re-sends the full set
                        // in answer to the wearables request the
                        // connect makes on movement-complete —
                        // so a fresh login starts unworn instead
                        // of standing a stale outfit.
                        wearables = VrWearables.EMPTY
                        // The delete arm goes with it (M6,
                        // step 38): it names an item from the
                        // old account's inventory, so a fresh
                        // login disarms it instead of offering
                        // the old item's confirm.
                        inventoryDelete = InventoryDelete.EMPTY
                        // The remove arm goes with it (M6,
                        // step 50): it names a friend from the
                        // old account's list, so a fresh login
                        // disarms it instead of offering the
                        // old friend's confirm — and the
                        // "removed you" notice goes with the
                        // old account too.
                        friendRemove = FriendRemove.EMPTY
                        friendRemovedNotice = ""
                        // The rights arm + editor go with it
                        // too (M6, step 88): they name a friend
                        // from the old account's list, so a
                        // fresh login disarms them instead of
                        // offering the old friend's draft.
                        friendRightsArmed = false
                        friendRightsDraft = null
                        friendRightsStatus = ""
                        // The add arm goes with it too (M6 step
                        // 104): it names a friend the wearer was
                        // adding from the old account's list, so a
                        // fresh login disarms it instead of
                        // offering the old name — and a search in
                        // flight dies with the old account.
                        clearFriendAdd()
                        // The friend-answer notice goes with the
                        // old account too (M6 step 80): it names
                        // a resident who answered the old
                        // account's offer.
                        friendAnswerNotice = ""
                        // The leave arm goes with it (M6, step
                        // 54): it names a group from the old
                        // account's sessions, so a fresh login
                        // disarms it instead of offering the old
                        // group's confirm — and a leave in
                        // flight dies with the log, its notice
                        // going with the old account too.
                        groupLeave = GroupLeave.EMPTY
                        leavingGroupId = null
                        groupLeftNotice = ""
                        // The eject arm goes with it too (M6,
                        // step 69): it names a member from the
                        // old account's groups, so a fresh login
                        // disarms it instead of offering the old
                        // member's confirm — and an eject in
                        // flight dies with the log, its notice
                        // going with the old account too.
                        memberEject = MemberEject.EMPTY
                        ejectingMember = null
                        memberEjectedNotice = ""
                        // The move arm goes with it too (M6,
                        // step 40): it names an item from the
                        // old account's inventory, so a fresh
                        // login disarms it instead of offering
                        // the old item's pick — and the picker
                        // closes with it.
                        inventoryMove = InventoryMove.EMPTY
                        moveFolderOpen = false
                        moveFolderStatus = ""
                        moveFolderStatusError = false
                        // The copy arm goes with it too (M6,
                        // step 44): it names an item from the
                        // old account's inventory, so a fresh
                        // login disarms it instead of offering
                        // the old item's pick — and the picker
                        // closes with it.
                        inventoryCopy = InventoryCopy.EMPTY
                        copyFolderOpen = false
                        copyFolderStatus = ""
                        copyFolderStatusError = false
                        // The give arm goes with it too (M6,
                        // step 45): it names an item from the
                        // old account's inventory, so a fresh
                        // login disarms it instead of offering
                        // the old item's pick — and the picker
                        // closes with it.
                        inventoryGive = InventoryGive.EMPTY
                        giveRecipientOpen = false
                        giveRecipientStatus = ""
                        giveRecipientStatusError = false
                        // The rename arm goes with it too (M6,
                        // step 41): it names an item from the
                        // old account's inventory, so a fresh
                        // login disarms it instead of offering
                        // the old item's rename — and the draft
                        // goes with it.
                        inventoryRename = InventoryRename.EMPTY
                        renameDraft = ""
                        renameCursor = 0
                        // The new-folder arm goes with it too (M6,
                        // step 42): it names a folder from the
                        // old account's inventory, so a fresh
                        // login disarms it instead of offering
                        // the old folder's create — and the draft
                        // goes with it.
                        inventoryFolderCreate = InventoryFolderCreate.EMPTY
                        newFolderDraft = ""
                        newFolderCursor = 0
                        // The playing animations go with it (M6,
                        // step 33): the set belongs to the old
                        // session — the grid re-sends it when the
                        // set next changes — so a fresh login
                        // starts with no row marked playing
                        // instead of standing a stale one.
                        playingAnimationIds = emptySet()
                        // The active gestures go with it too (M6,
                        // step 34): the set is this login's own
                        // record — the grid sends no gesture
                        // list — so a fresh login starts with no
                        // row marked active instead of standing
                        // a stale one.
                        activeGestureItemIds = emptySet()
                        // The chat view goes with the panel (M6
                        // step 2) — the draft is unsent text from
                        // the old session, so it clears with the
                        // log. The IM view goes with it (M6 step
                        // 4) — its draft clears with its log. The
                        // group view goes with it too (M6 step
                        // 6) — its draft clears with its log. The
                        // radar view goes with it too (M6 step
                        // 27) — it is a view of the old region's
                        // presence, so it closes.
                        chatOpen = false
                        radarOpen = false
                        radarStatus = ""
                        lastCoarseNearby = CoarseNearby.EMPTY
                        radarRange = RadarRangeMode.NEARBY
                        chatDraft = ""
                        chatCursor = 0
                        chatStatus = ""
                        imOpen = false
                        imPeer = null
                        imDraft = ""
                        imCursor = 0
                        imStatus = ""
                        // The friends list view goes with it (M6
                        // step 39): it is a sub-view of the IM
                        // view, so it closes with the thread list
                        // — the list itself is replaced above, from
                        // the new login's buddies.
                        friendsOpen = false
                        friendListStatus = ""
                        friendListStatusError = false
                        // The resident profile goes with it (M6
                        // step 46): it is a sub-view of the IM
                        // thread view, so it closes with the
                        // thread list — and the cache clears, so
                        // a new account never reads the old
                        // one's profiles.
                        profileOpen = false
                        profilePeer = null
                        profiles = VrProfile.EMPTY
                        profilePictures = VrProfilePictures.EMPTY
                        profileStatus = ""
                        profileStatusError = false
                        // M6 step 97 — the first-life tab goes
                        // with the login too.
                        profileShowFirstLife = false
                        // Step 91 — the timeout's clock goes
                        // with the login.
                        profileRequestedAtMs = 0
                        // The object inspector goes with it (M6
                        // step 81): it closes with the thread
                        // list — and the cache clears, so a new
                        // account never reads the old one's
                        // properties.
                        inspectOpen = false
                        inspectObjectId = null
                        inspectOpenedPanel = false
                        objectInspect = VrObjectInspect.EMPTY
                        inspectStatus = ""
                        inspectStatusError = false
                        // Step 91 — the timeout's clock goes
                        // with the login.
                        inspectRequestedAtMs = 0
                        // The L$ balance goes with it (M6 step
                        // 48): the record clears, so a new
                        // account never reads the old one's
                        // balance — the connect re-requests it
                        // and the line reads "L$ —" until the
                        // answer lands. A manual refresh's clock
                        // goes with it too (M6 step 106): a new
                        // account never inherits the old one's
                        // outstanding refresh, and the chat
                        // view's asking narration goes with the
                        // login's status clears above.
                        balance = VrBalance.EMPTY
                        balanceRequestedAtMs = 0
                        // A payment in flight and its notice go
                        // with it too (M6 step 49): a new
                        // account never confirms the old one's
                        // payment, and the pay arm disarms with
                        // its draft — the profile itself closes
                        // with the panel above.
                        pendingPayment = null
                        paymentNotice = PayNotice.Other
                        payArmed = false
                        payDraft = ""
                        payCursor = 0
                        payMemoDraft = ""
                        payMemoCursor = 0
                        // A purchase in flight and its notice go
                        // with it too (M6 step 95): a new
                        // account never confirms the old one's
                        // purchase, and the buy arm disarms with
                        // the inspector — the inspector itself
                        // closes with the panel above.
                        pendingBuy = null
                        buyNotice = BuyNotice.Other
                        buyArm = buyArm.disarm()
                        // An object payment in flight and its
                        // notice go with it too (M6 step 109):
                        // a new account never confirms the old
                        // one's object payment, and the pay view
                        // closes with the inspector — the
                        // inspector itself closes with the panel
                        // above.
                        pendingObjectPayment = null
                        objectPayNotice = ObjectPayNotice.Other
                        closePayObjectView()
                        // The lure arm disarms with its draft
                        // too (M6 step 79) — the profile itself
                        // closes with the panel above.
                        lureArmed = false
                        lureTarget = null
                        lureTargetName = ""
                        lureFromRadar = false
                        lureDraft = ""
                        lureCursor = 0
                        // The friend-request arm disarms with its
                        // draft too (M6 step 80) — the profile
                        // itself closes with the panel above.
                        friendRequestArmed = false
                        friendRequestDraft = ""
                        friendRequestCursor = 0
                        // The own-about arm disarms with its
                        // draft too (M6 step 86) — the profile
                        // itself closes with the panel above.
                        ownAboutArmed = false
                        ownAboutDraft = ""
                        ownAboutCursor = 0
                        // The own-URL arm disarms with its
                        // draft too (M6 step 87) — the profile
                        // itself closes with the panel above.
                        ownUrlArmed = false
                        ownUrlDraft = ""
                        ownUrlCursor = 0
                        // The own first-life-about arm disarms
                        // with its draft too (M6 step 98) — the
                        // profile itself closes with the panel
                        // above.
                        ownFirstLifeArmed = false
                        ownFirstLifeDraft = ""
                        ownFirstLifeCursor = 0
                        groupPayArmed = false
                        groupPayDraft = ""
                        groupPayCursor = 0
                        groupPayMemoDraft = ""
                        groupPayMemoCursor = 0
                        groupOpen = false
                        groupSessionId = null
                        groupDraft = ""
                        groupCursor = 0
                        groupStatus = ""
                        // The offer view goes with it too (M6
                        // chat, step 9): the offer view closes
                        // with the panel — an unanswered offer
                        // stays unanswered, and the log is fresh
                        // with the region anyway.
                        offerOpen = false
                        offerSessionId = null
                        offerStatus = ""
                        offerStatusError = false
                        // The friend view goes with it too (M6
                        // chat, step 11): the friend view closes
                        // with the panel — an unanswered request
                        // stays unanswered, and the log is fresh
                        // with the region anyway.
                        friendOpen = false
                        friendSessionId = null
                        friendStatus = ""
                        friendStatusError = false
                        // The inventory view goes with it too (M6,
                        // step 14): the view closes with the panel
                        // and the open folder resets to the root —
                        // the inventory itself is per-account and
                        // stands, replaced only by the next login.
                        inventoryOpen = false
                        inventoryFolderId = null
                        inventoryStatus = ""
                        inventoryStatusError = false
                        // The teleport view goes with it too (M6,
                        // step 19): the view closes with the panel
                        // and the form resets to the defaults — a
                        // region + coordinates from the old login
                        // never rides into the new one — while the
                        // status clears with it, so a stale result
                        // never reads as this login's. The landmark
                        // picker goes with it as well (M6 step 21).
                        teleportOpen = false
                        teleportForm = TeleportForm()
                        teleportStatus = ""
                        teleportStatusError = false
                        landmarkOpen = false
                        landmarkPage = 0
                        landmarkStatus = ""
                        landmarkStatusError = false
                        landmarkLoading = false
                        landmarkCreate = LandmarkCreate.EMPTY
                        landmarkDraft = ""
                        landmarkCursor = 0
                        // The sit pose goes with it too (M6 step
                        // 31): a fresh login's avatar starts
                        // standing, and the old login's touched
                        // object is not the new one's target —
                        // the view closes with the pose.
                        sitOpen = false
                        sitState = VrSitState.EMPTY
                        sitStatus = ""
                        sitStatusError = false
                        val facts = result.region?.let { RegionFacts.fromLogin(it, result.agentId) }
                        if (facts == null) {
                            "Logged in as ${result.avatarName} — world feed ready " +
                                "(no region connected yet; objects arrive with the sim circuit)."
                        } else {
                            // The pose source is the frame loop's
                            // latest solved frame (null until Enter
                            // VR runs) — Layer 1 egress: the idle
                            // AgentUpdate carries the solved
                            // head/torso at grid rate once VR is
                            // running (docs/M3-EGRESS-LAYER1.md).
                            // The locomotion source is the loop's
                            // latest intent (null until Enter VR) —
                            // M4 Touch locomotion: the idle update
                            // carries the thumbstick control flags
                            // + the snap-turn yaw offset
                            // (docs/M4-TOUCH-LOCOMOTION.md).
                            // The calibration source is the
                            // activity's current pose calibration
                            // (NONE until the wearer taps
                            // CALIBRATE, cleared on Exit VR) —
                            // it shifts the grid-facing body yaw
                            // onto the calibrated facing
                            // (docs/M3-CALIBRATION.md).
                            val rc = RegionConnect(
                                viewerSession!!, regionScope,
                                http = UrlConnectionHttp(),
                                poseSource = { frameLoop?.lastSolved },
                                locomotionSource = { frameLoop?.lastLocomotion },
                                calibrationSource = { poseCalibration },
                                // The status line follows crossings
                                // (docs/M2-REGION-CROSSING.md): a
                                // re-enter lands on a new region,
                                // and the flat line + the VR panel
                                // (through the form snapshot) must
                                // name it, not the region the
                                // wearer logged into. The callback
                                // fires on the region scope, so the
                                // rewrite posts to the UI thread.
                                onRegionChanged = { change ->
                                    runOnUiThread {
                                        loginStatusView.text =
                                            regionChangeStatusText(result.avatarName, change)
                                        // A failed re-enter kills the
                                        // connection (M6 step 20): when
                                        // the teleport view — or its
                                        // landmark picker (M6 step 21)
                                        // — is open, its status says so
                                        // too — otherwise a "TELEPORTING
                                        // TO ..." line would stand
                                        // forever with no arrival coming.
                                        // The flat line already carries
                                        // the reason.
                                        if ((teleportOpen || landmarkOpen) &&
                                            change is RegionChange.Failed
                                        ) {
                                            setTeleportStatus("TELEPORT FAILED", true)
                                        }
                                        refreshFormSnapshot()
                                        renderStatus()
                                    }
                                },
                                // In-world chat (M6 chat, step 1 —
                                // docs/M6-CHAT.md): each simulator
                                // line appends to the log (the echo
                                // of our own send is deduped there)
                                // and the status line re-renders.
                                // The callback fires on the region
                                // scope, so the rewrite posts to
                                // the UI thread.
                                onChat = { chat ->
                                    chatLog = chatLog.appendIncoming(chat, viewerSession?.agentUuid)
                                        // Lines that arrive while
                                        // the chat panel is open
                                        // are read at once (M6
                                        // step 2) — the wearer is
                                        // looking at them, so they
                                        // never count as unread.
                                        .let { if (chatOpen) it.markRead() else it }
                                    runOnUiThread { renderStatus() }
                                },
                                // Instant messages (M6 chat, step
                                // 3 — docs/M6-CHAT.md): each 1:1
                                // message appends to its thread
                                // (other dialogs are ignored by
                                // the log) and the status line
                                // re-renders. The callback fires
                                // on the region scope, so the
                                // rewrite posts to the UI thread.
                                // Lines that arrive while their
                                // thread is open are read at once
                                // (M6 step 4) — the wearer is
                                // looking at them, so they never
                                // count as unread. The list is not
                                // a reader: opening it marks
                                // nothing.
                                onInstantMessage = { im ->
                                    // A muted resident's IM never
                                    // enqueues (M6 step 53,
                                    // docs/M6-MUTE-RESIDENT.md): the
                                    // mute blocks new arrivals, never
                                    // erases the thread's history — a
                                    // message from ourselves is never
                                    // muted (the own id can never
                                    // join the set; the guard says so
                                    // anyway). The callback fires on
                                    // the region scope, so the rewrite
                                    // posts to the UI thread.
                                    if (im.fromAgentId == viewerSession?.agentUuid ||
                                        !mutedObjects.isResidentMuted(im.fromAgentId)
                                    ) {
                                        val ownId = viewerSession?.agentUuid
                                        val peerId = if (ownId != null && im.fromAgentId == ownId) {
                                            im.toAgentId
                                        } else {
                                            im.fromAgentId
                                        }
                                        imLog = imLog.appendIncoming(im, ownId)
                                            .let { if (imOpen && imPeer == peerId) it.markRead(peerId) else it }
                                        // A message from the peer ends
                                        // their typing (M6 step 7): they
                                        // sent the text, so the presence
                                        // clears even when the simulator's
                                        // stop notice never arrives.
                                        if (im.dialog == ImDialog.MESSAGE_FROM_AGENT) {
                                            typing = typing.clearFor(peerId)
                                        }
                                        runOnUiThread { renderStatus() }
                                    }
                                },
                                // Group sessions (M6 chat, step 5):
                                // dialog-17 lines go to the group
                                // log (the 1:1 log ignores them).
                                // Lines that arrive while their
                                // session is open are read at once
                                // (M6 step 6) — the wearer is
                                // looking at them, so they never
                                // count as unread. The list is not
                                // a reader: opening it marks
                                // nothing. The status line names
                                // the latest line meanwhile. The
                                // callback fires on the region
                                // scope, so the rewrite posts to
                                // the UI thread.
                                onGroupMessage = { im ->
                                    // A muted resident's group line
                                    // never enqueues (M6 step 53) —
                                    // the same drop as their IM, on
                                    // the same guard: a line from
                                    // ourselves is never muted. A
                                    // muted group's line never
                                    // enqueues either (M6 step 63):
                                    // the group is the session's
                                    // groupId when the session
                                    // stands, else the toAgentId
                                    // the creation rule reads — and
                                    // unlike the resident guard, a
                                    // muted group drops our own
                                    // echoes too (the base's rule:
                                    // a muted session suppresses
                                    // the whole session; our own
                                    // sends ride the send path, so
                                    // nothing typed is lost).
                                    val groupId = groupLog.session(im.sessionId)?.groupId
                                        ?: im.toAgentId
                                    if (!mutedObjects.isGroupMuted(groupId) &&
                                        (im.fromAgentId == viewerSession?.agentUuid ||
                                            !mutedObjects.isResidentMuted(im.fromAgentId))
                                    ) {
                                        groupLog = groupLog.appendIncoming(im, viewerSession?.agentUuid)
                                            .let { if (groupOpen && groupSessionId == im.sessionId) it.markRead(im.sessionId) else it }
                                        runOnUiThread { renderStatus() }
                                    }
                                },
                                // Typing notices (M6 chat, step 7):
                                // dialogs 41/42 mark a correspondent
                                // typing / done — presence for the IM
                                // thread view, never a chat line. The
                                // callback fires on the region scope;
                                // the panel reads the volatile on the
                                // loop thread and prunes it with the
                                // frame time.
                                // A muted resident's typing never
                                // shows either (M6 step 53): the
                                // notice is presence, not a message,
                                // but a muted resident stays quiet
                                // in every surface — the same guard
                                // as their IM.
                                onTyping = { m ->
                                    if (m.fromAgentId == viewerSession?.agentUuid ||
                                        !mutedObjects.isResidentMuted(m.fromAgentId)
                                    ) {
                                        typing = typing.note(m, viewerSession?.agentUuid, System.currentTimeMillis())
                                    }
                                },
                                // The wearer's group list (M6
                                // chat, step 6): the sessions take
                                // their names from it, by group id
                                // — a session shows its real name
                                // once the grid has given it. The
                                // update is about us (the agent id
                                // is ours); a list about anyone
                                // else is not ours to apply. The
                                // status line re-renders: a named
                                // session reads "Group <name>:".
                                // The callback fires on the region
                                // scope, so the rewrite posts to
                                // the UI thread.
                                onAgentGroupData = { data ->
                                    if (data.agentId == viewerSession?.agentUuid) {
                                        groupLog = groupLog.applyGroupData(data.groups)
                                        // The membership list is
                                        // the grid's latest list
                                        // (M6, step 55): each
                                        // update replaces it
                                        // wholesale, so a group
                                        // the grid no longer lists
                                        // leaves the view when the
                                        // next update lands. The
                                        // UDP form carries no
                                        // profile-listing flag, so
                                        // the rebuild carries each
                                        // group's flag forward from
                                        // the list it replaces (M6,
                                        // step 65) — the caps
                                        // event's flag is not lost
                                        // to a UDP update.
                                        groupMembership = VrMembership.fromGroupData(data.groups, groupMembership)
                                        runOnUiThread { renderStatus() }
                                    }
                                },
                                // The per-group profile-listing
                                // flags (M6, step 65 —
                                // docs/M6-GROUP-LISTING.md):
                                // the caps AgentGroupDataUpdate
                                // event's parallel NewGroupData
                                // block, merged into the
                                // membership without touching
                                // its names or its notice
                                // acceptance. The callback fires
                                // on the event queue's scope, so
                                // the rewrite posts to the UI
                                // thread.
                                onGroupListing = { listing ->
                                    groupMembership = groupMembership.withListInProfile(listing)
                                    runOnUiThread { renderStatus() }
                                },
                                // The coarse nearby list (M6 radar,
                                // step 28 — docs/M6-COARSE-NEARBY.md):
                                // each CoarseLocationUpdate replaces
                                // the whole-region list wholesale,
                                // and the unresolved ids go to the
                                // display-name lookup the presence
                                // listener drives the same way — a
                                // resident past the snapshot's 32 m
                                // still gets a name on the radar.
                                // The callback fires on the region
                                // scope, so the rewrite posts to
                                // the UI thread.
                                onCoarseLocations = { coarse ->
                                    lastCoarseNearby = coarseNearbyFor(coarse, viewerSession?.agentUuid)
                                    val unresolved = lastCoarseNearby.entries
                                        .filter { regionConnect?.displayNames?.names?.get(it.agentId) == null }
                                        .map { it.agentId }.toSet()
                                    if (unresolved.isNotEmpty()) {
                                        regionScope.launch { regionConnect?.resolveDisplayNames(unresolved) }
                                    }
                                    runOnUiThread { renderStatus() }
                                },
                                // Inventory offers (M6 chat, step
                                // 8): dialog-4/9 offers go to the
                                // offer log (the 1:1 log ignores
                                // them). The status line names the
                                // latest offer meanwhile; the offer
                                // view (step 9) will answer them.
                                // The callback fires on the region
                                // scope, so the rewrite posts to
                                // the UI thread.
                                onInventoryOffer = { im ->
                                    // A muted resident's inventory
                                    // offer never enqueues (M6 step
                                    // 53) — an offer is an IM, and a
                                    // muted resident's IMs go quiet
                                    // in every surface.
                                    if (im.fromAgentId == viewerSession?.agentUuid ||
                                        !mutedObjects.isResidentMuted(im.fromAgentId)
                                    ) {
                                        offerLog = offerLog.appendIncoming(im, viewerSession?.agentUuid)
                                        runOnUiThread { renderStatus() }
                                    }
                                },
                                // Friendship offers (M6 chat, step
                                // 10): dialog-38 offers go to the
                                // friend log (the 1:1 log ignores
                                // them). The status line names the
                                // latest offer meanwhile; the friend
                                // view (step 11) will answer them.
                                // The callback fires on the region
                                // scope, so the rewrite posts to
                                // the UI thread.
                                onFriendshipOffer = { im ->
                                    // A muted resident's friendship
                                    // offer never enqueues (M6 step
                                    // 53): muting them is the refusal
                                    // — their re-request never reaches
                                    // the view to be answered again.
                                    if (im.fromAgentId == viewerSession?.agentUuid ||
                                        !mutedObjects.isResidentMuted(im.fromAgentId)
                                    ) {
                                        friendLog = friendLog.appendIncoming(im, viewerSession?.agentUuid)
                                        runOnUiThread { renderStatus() }
                                    }
                                },
                                // Friendship-offer answers (M6, step
                                // 80 — docs/M6-FRIEND-OFFER.md):
                                // dialog-39/40 answers go to the
                                // friends list (an accept joins them
                                // to it, a decline is only a notice)
                                // and the flat status line. An answer
                                // is the completion of an offer WE
                                // sent, so the mute filter never
                                // applies to it: muting the resident
                                // after offering does not swallow
                                // their answer, and the answer is
                                // never a new arrival to suppress.
                                // The callback fires on the region
                                // scope, so the rewrite posts to
                                // the UI thread.
                                onFriendshipAnswer = { im ->
                                    val answer = friendshipAnswerOf(im)
                                    if (answer != null) {
                                        val name = answer.fromName
                                        if (answer.accepted) {
                                            friends = friends.withAcceptedFriend(answer.fromId)
                                            friendAnswerNotice = "$name ACCEPTED YOUR FRIEND REQUEST"
                                        } else {
                                            friendAnswerNotice = "$name DECLINED YOUR FRIEND REQUEST"
                                        }
                                        runOnUiThread { renderStatus() }
                                    }
                                },
                                // Friend-add people search (M6 step
                                // 104 — docs/M6-FRIEND-ADD-BY-NAME.md):
                                // a DirPeopleReply answering the
                                // search in flight resolves on the
                                // region scope and stashes the exact
                                // match for the loop thread's frame
                                // tick to offer — the offer itself,
                                // and the status line it writes,
                                // stay loop-thread work. A reply for
                                // a search that is no longer pending
                                // (aged out, or closed with the
                                // friends list) drops by query id —
                                // a late reply never offers.
                                onPeopleSearchResults = { reply ->
                                    val pending = friendAddSearch
                                    if (pending != null && reply.queryId == pending.queryId) {
                                        friendAddSearch = null
                                        friendAddReply = FriendAddReply(
                                            pending.name, exactPeopleMatch(pending.name, reply.results),
                                        )
                                    }
                                },
                                // A group-directory reply (M6,
                                // step 117 — docs/M6-GROUP-SEARCH.
                                // md): the region scope clears the
                                // pending search when the reply
                                // lands and stashes the resolved
                                // reply — the results, in the
                                // grid's order — for the frame tick
                                // to apply, and the status line it
                                // writes, stay loop-thread work. A
                                // reply for a search that is no
                                // longer pending (aged out, or
                                // closed with the search view) drops
                                // by query id — a late reply never
                                // replaces the rows.
                                onGroupSearchResults = { reply ->
                                    val pending = groupSearchSearch
                                    if (pending != null && reply.queryId == pending.queryId) {
                                        groupSearchSearch = null
                                        groupSearchReply = GroupSearchReply(
                                            pending.queryId, reply.results,
                                        )
                                    }
                                },
                                // An events-directory reply (M6, step
                                // 118 — docs/M6-EVENT-SEARCH.md): the
                                // reply goes to the activity's
                                // event-search flow — the region scope
                                // clears the pending search when the
                                // reply lands and stashes the
                                // resolved reply for the frame tick
                                // to apply, and the status line it
                                // writes, stay loop-thread work. A
                                // reply for a search that is no
                                // longer pending (aged out, or
                                // closed with the search view) drops
                                // by query id — a late reply never
                                // replaces the rows.
                                onEventSearchResults = { reply ->
                                    val pending = eventSearchSearch
                                    if (pending != null && reply.queryId == pending.queryId) {
                                        eventSearchSearch = null
                                        eventSearchReply = EventSearchReply(
                                            pending.queryId, reply.results,
                                        )
                                    }
                                },
                                // Places-directory replies (M6, step
                                // 119 — docs/M6-PLACE-SEARCH.md): the
                                // reply goes to the activity's
                                // place-search flow — the region scope
                                // clears the pending search when the
                                // reply lands and stashes the
                                // resolved reply for the frame tick
                                // to apply, and the status line it
                                // writes, stay loop-thread work. A
                                // reply for a search that is no
                                // longer pending (aged out, or
                                // closed with the search view) drops
                                // by query id — a late reply never
                                // replaces the rows.
                                onPlaceSearchResults = { reply ->
                                    val pending = placeSearchSearch
                                    if (pending != null && reply.queryId == pending.queryId) {
                                        placeSearchSearch = null
                                        placeSearchReply = PlaceSearchReply(
                                            pending.queryId, reply.results,
                                        )
                                    }
                                },
                                // Parcel-info replies (M6, step 120 —
                                // docs/M6-PLACE-TELEPORT.md): the answer
                                // to a requestParcelInfo the activity
                                // sent for a place detail's teleport.
                                // The reply is stashed only when its
                                // parcel id is the ask in flight's —
                                // a late reply for a closed detail
                                // drops by parcel id, never applied.
                                // The resolved reply and the status
                                // line it writes stay loop-thread
                                // work, on the frame tick.
                                onParcelInfo = { reply ->
                                    val pending = placeTeleportFetch
                                    if (pending != null && reply.parcelId == pending.parcelId) {
                                        placeParcelInfoReply = reply
                                    }
                                },
                                // Teleport lures (M6, step 47 —
                                // docs/M6-TELEPORT-LURE.md):
                                // dialog-22 lures go to the lure
                                // log (the 1:1 log ignores them).
                                // The status line names the latest
                                // lure meanwhile; the lure view
                                // (step 47) will answer them. The
                                // callback fires on the region
                                // scope, so the rewrite posts to
                                // the UI thread.
                                onTeleportLure = { im ->
                                    // A muted resident's lure never
                                    // enqueues (M6 step 53): a lure
                                    // is an invitation to follow them,
                                    // and a muted resident's
                                    // invitations go quiet.
                                    if (im.fromAgentId == viewerSession?.agentUuid ||
                                        !mutedObjects.isResidentMuted(im.fromAgentId)
                                    ) {
                                        lureLog = lureLog.appendIncoming(im, viewerSession?.agentUuid)
                                        runOnUiThread { renderStatus() }
                                    }
                                },
                                // Group invitations (M6, step 51 —
                                // docs/M6-GROUP-INVITES.md):
                                // dialog-3 invitations go to the
                                // invite log (the 1:1 log ignores
                                // them). The status line names the
                                // latest invitation meanwhile; the
                                // invite view (step 51) will answer
                                // them. The callback fires on the
                                // region scope, so the rewrite posts
                                // to the UI thread.
                                onGroupInvite = { im ->
                                    // Group invitations are NOT
                                    // filtered by the resident mute
                                    // (M6 step 53): the invitation
                                    // carries the inviter's name only,
                                    // never their id — the wire's
                                    // from-agent id IS the group id
                                    // (VrGroupInviteLog), so there is
                                    // no resident id to match. The
                                    // wearer can still mute the
                                    // inviter from their profile; the
                                    // invitation itself stays until
                                    // answered or dismissed.
                                    groupInviteLog = groupInviteLog.appendIncoming(im, viewerSession?.agentUuid)
                                    // The invitation carries no group
                                    // name (step 52): ask the
                                    // dataserver for it now, so the
                                    // name is there when the wearer
                                    // opens the invite — the lookup
                                    // dedups, so a re-invitation to
                                    // the same group costs nothing.
                                    requestGroupProfileFor(im.fromAgentId)
                                    runOnUiThread { renderStatus() }
                                },
                                // Friends presence (M6 friends list,
                                // step 39 — docs/M6-FRIENDS-LIST.md):
                                // each OnlineNotification /
                                // OfflineNotification merges into
                                // the buddy list (ids that are not
                                // buddies are ignored there, never
                                // invented into friends), and a
                                // notice may name friends whose
                                // names the cache never resolved —
                                // the lookup is asked for them now
                                // (it dedups, so a repeated notice
                                // costs nothing). The callback fires
                                // on the region scope, so the
                                // rewrite posts to the UI thread.
                                onOnlineStatus = { status ->
                                    friends = friends.withOnlineStatus(status)
                                    val unresolved = friends.ids
                                        .filter { regionConnect?.displayNames?.names?.get(it) == null }
                                        .toSet()
                                    if (unresolved.isNotEmpty()) {
                                        regionScope.launch { regionConnect?.resolveDisplayNames(unresolved) }
                                    }
                                    runOnUiThread { renderStatus() }
                                },
                                // The other side ended the friendship
                                // (M6 step 50 —
                                // docs/M6-FRIENDS-LIST.md): the
                                // ex-friend leaves the buddy list,
                                // and a pending removal of the same
                                // friend clears with them — the arm
                                // can never confirm a removal of
                                // someone already gone. The notice
                                // names them on the flat status line
                                // (the base's system message, in VR
                                // words). The callback fires on the
                                // region scope, so the rewrite posts
                                // to the UI thread.
                                onFriendshipTerminated = { terminated ->
                                    val name = regionConnect?.displayNames?.names?.get(terminated.otherId)
                                        ?: "Resident"
                                    friends = friends.withoutFriend(terminated.otherId)
                                    if (friendRemove.pendingId == terminated.otherId) {
                                        friendRemove = friendRemove.clearPending()
                                    }
                                    friendRemovedNotice = "$name REMOVED YOU"
                                    runOnUiThread { renderStatus() }
                                },
                                // A friend-rights change (M6 step 88 —
                                // docs/M6-FRIEND-RIGHTS.md): the echo of
                                // our own GrantUserRights, or a friend's
                                // change to what we hold over them — the
                                // list takes the change by the base's
                                // rule, and an open editor for an
                                // affected friend re-seeds from the new
                                // stored rights (the grid is the truth)
                                // or closes when its friend left the
                                // list. The callback fires on the
                                // region scope, so the rewrite posts to
                                // the UI thread.
                                onFriendRightsChanged = { change ->
                                    val selfId = viewerSession?.agentUuid
                                    if (selfId != null) {
                                        friends = friends.withFriendRightsChanged(change, selfId)
                                        val draft = friendRightsDraft
                                        if (draft != null) {
                                            val entry = friends.entries[draft.friendId]
                                            if (entry == null) {
                                                friendRightsDraft = null
                                                friendRightsStatus = ""
                                                friendRightsStatusError = false
                                            } else if (entry.rightsGiven != draft.storedGiven ||
                                                entry.rightsHas != draft.storedHas
                                            ) {
                                                friendRightsDraft = draft.reseed(
                                                    entry.rightsGiven, entry.rightsHas,
                                                )
                                            }
                                        }
                                    }
                                    runOnUiThread { renderStatus() }
                                },
                                // The grid's answer to leaving a
                                // group (M6 step 54 —
                                // docs/M6-GROUP-LEAVE.md): success
                                // drops the session from the log —
                                // its lines go with it — and the
                                // view falls back to the list when
                                // the open session was the one left;
                                // a refusal names itself on the
                                // view's status line and the session
                                // stays (a sole owner cannot leave,
                                // per the wiki). A reply for a group
                                // with no leave in flight is not
                                // ours — the log stands. The
                                // callback fires on the region
                                // scope, so the rewrite posts to
                                // the UI thread.
                                onLeaveGroupReply = { reply ->
                                    val leftId = leavingGroupId
                                    if (leftId != null && reply.groupId == leftId) {
                                        leavingGroupId = null
                                        // The session is keyed by
                                        // the wire session id, the
                                        // leave by the group id —
                                        // the two are never assumed
                                        // equal, so the name comes
                                        // from the session addressed
                                        // to this group, and the drop
                                        // takes every session of it.
                                        val name = groupLog.sessionForGroup(leftId)?.displayName() ?: "Group chat"
                                        if (reply.success) {
                                            groupLog = groupLog.withoutGroup(leftId)
                                            // The membership leaves
                                            // the list with the
                                            // session (M6, step 55):
                                            // the wearer does not
                                            // wait for the next
                                            // AgentGroupDataUpdate
                                            // to see the leave land,
                                            // and a detail open for
                                            // this group falls back
                                            // to the list.
                                            groupMembership = groupMembership.withoutGroup(leftId)
                                            // The tag goes with the
                                            // membership (M6 step
                                            // 56): a left group is
                                            // never still the tag.
                                            if (activeGroup.isActive(leftId)) activeGroup = activeGroup.deactivated()
                                            if (membershipGroupId == leftId) membershipGroupId = null
                                            // The notices view goes
                                            // with it (M6 step 57):
                                            // a left group has no
                                            // notices to read, and
                                            // its view falls back
                                            // to the membership
                                            // list with the detail.
                                            if (noticesGroupId == leftId) {
                                                groupNoticesOpen = false
                                                noticesGroupId = null
                                                noticesNoticeId = null
                                                noticesStatus = ""
                                                // The composer goes
                                                // with it too (M6,
                                                // step 61): its
                                                // draft was for
                                                // this group.
                                                noticeComposeOpen = false
                                                noticeSubjectDraft = ""
                                                noticeSubjectCursor = 0
                                                noticeBodyDraft = ""
                                                noticeBodyCursor = 0
                                                noticeComposeStatus = ""
                                                noticeComposeStatusError = false
                                                // The picked attachment goes with
                                                // it too (M6, step 62): it was
                                                // for this group's notice, and
                                                // the picker with it.
                                                noticeAttachment = null
                                                noticeAttachOpen = false
                                                noticeAttachFolderId = null
                                                noticeAttachPage = 0
                                                noticeAttachStatus = ""
                                                noticeAttachStatusError = false
                                                noticeAttachLoadingFolder = null
                                            }
                                            // The members view goes
                                            // with it too (M6 step
                                            // 66): a left group has
                                            // no members to read,
                                            // and its view falls
                                            // back to the membership
                                            // list with the detail.
                                            // The store keeps the
                                            // list, like the notices
                                            // store — the fresh-login
                                            // clear drops it.
                                            if (membersGroupId == leftId) {
                                                groupMembersOpen = false
                                                membersGroupId = null
                                                membersMemberId = null
                                                // The role picker
                                                // goes with the view
                                                // (M6, step 72): it
                                                // named a member of
                                                // the left group.
                                                rolesAssignOpen = false
                                                rolesAssignPage = 0
                                                // The eject arm goes
                                                // with the view (M6,
                                                // step 69): it named
                                                // a member of the
                                                // left group, and an
                                                // eject in flight
                                                // dies with the
                                                // membership.
                                                memberEject = MemberEject.EMPTY
                                                ejectingMember = null
                                                membersStatus = ""
                                            }
                                            // The roles view goes
                                            // with it too (M6 step
                                            // 70): a left group has
                                            // no roles to read, and
                                            // its view falls back to
                                            // the membership list
                                            // with the detail. The
                                            // store keeps the list,
                                            // like the members store
                                            // — the fresh-login
                                            // clear drops it.
                                            if (rolesGroupId == leftId) {
                                                groupRolesOpen = false
                                                rolesGroupId = null
                                                rolesRoleId = null
                                                roleDelete = roleDelete.disarm()
                                                roleRenameDraft = ""
                                                roleRenameCursor = 0
                                                roleRenameRoleId = null
                                                roleDescriptionDraft = ""
                                                roleDescriptionCursor = 0
                                                roleDescriptionRoleId = null
                                                roleTitleDraft = ""
                                                roleTitleCursor = 0
                                                roleTitleRoleId = null
                                                roleCreateOpen = false
                                                roleCreatePickOpen = false
                                                roleCreateName = ""
                                                roleCreateCursor = 0
                                                roleCreatePowers = RoleCreatePowers.EMPTY
                                                roleCreatePage = 0
                                                rolesPowersOpen = false
                                                rolesPowersPage = 0
                                                rolesPowersEditOpen = false
                                                rolesPowersEditPage = 0
                                                rolePowersDraft = RolePowersDraft.EMPTY
                                                rolePowersDraftRoleId = null
                                                rolesStatus = ""
                                            }
                                            groupLeave = GroupLeave.EMPTY
                                            groupLeftNotice = "Left $name"
                                            groupStatus = "LEFT $name"
                                            groupStatusError = false
                                            membershipStatus = "LEFT $name"
                                            membershipStatusError = false
                                        } else {
                                            groupStatus = "CANNOT LEAVE - $name"
                                            groupStatusError = true
                                            membershipStatus = "CANNOT LEAVE - $name"
                                            membershipStatusError = true
                                        }
                                        runOnUiThread { renderStatus() }
                                    }
                                },
                                // The grid's answer to joining a
                                // group (M6 step 117 — docs/M6-
                                // GROUP-SEARCH.md): success names
                                // itself on the search view's status
                                // line ("JOINED <name>") and the
                                // membership gains the group only on
                                // the grid's next list — the base
                                // answers a successful join with a
                                // system line and nothing else — so
                                // a refused join ("CANNOT JOIN -
                                // <name>") leaves the row standing
                                // to retry. A reply for a group
                                // with no join in flight is not
                                // ours — the search view stands.
                                // The callback fires on the region
                                // scope, so the rewrite posts to
                                // the UI thread.
                                onGroupJoined = { reply ->
                                    val joiningId = joiningGroupId
                                    if (joiningId != null && reply.groupId == joiningId) {
                                        joiningGroupId = null
                                        val name = joiningGroupName
                                        joiningGroupName = ""
                                        if (reply.success) {
                                            groupSearchStatus = "JOINED $name"
                                            groupSearchStatusError = false
                                        } else {
                                            groupSearchStatus = "CANNOT JOIN - $name"
                                            groupSearchStatusError = true
                                        }
                                        runOnUiThread { renderStatus() }
                                    }
                                },
                                // The grid's answer to ejecting a
                                // member (M6 step 69 — docs/M6-
                                // GROUP-MEMBER-EJECT.md): success
                                // drops the member from the list and
                                // closes the detail back to the list
                                // — the member is gone, so the
                                // detail has nobody to show — and
                                // the flat status line records it;
                                // a refusal names itself on the
                                // view's status line and the member
                                // stays (the wearer lacks the eject
                                // power, or the member owns the
                                // group, per the wiki). A reply for
                                // a member with no eject in flight
                                // is not ours — the list stands. The
                                // callback fires on the region
                                // scope, so the rewrite posts to
                                // the UI thread.
                                onGroupMemberEjected = { reply ->
                                    val ejecting = ejectingMember
                                    if (ejecting != null && reply.groupId == ejecting.first) {
                                        ejectingMember = null
                                        val names = regionConnect?.displayNames?.names ?: emptyMap()
                                        val name = groupMembers.listedMembers(reply.groupId, names)
                                            .firstOrNull { it.id == ejecting.second }?.displayName
                                            ?: CHAT_FALLBACK_SENDER
                                        if (reply.success) {
                                            groupMembers = groupMembers.withoutMember(reply.groupId, ejecting.second)
                                            if (membersMemberId == ejecting.second) membersMemberId = null
                                            memberEject = MemberEject.EMPTY
                                            memberEjectedNotice = "Ejected $name"
                                            membersStatus = "EJECTED $name"
                                            membersStatusError = false
                                        } else {
                                            membersStatus = "CANNOT EJECT - $name"
                                            membersStatusError = true
                                        }
                                        runOnUiThread { renderStatus() }
                                    }
                                },
                                // Script dialogs (M6 step 29 —
                                // docs/M6-SCRIPT-DIALOG.md): an
                                // object's llDialog / llTextBox
                                // prompt joins the dialog queue,
                                // oldest first, and the dialog view
                                // opens for it — a dialog asks a
                                // question, so the panel shows it
                                // even when it was hidden (the view
                                // remembers that it opened the
                                // panel itself, so dismissing the
                                // last queued dialog hides it
                                // again). The status line names the
                                // waiting dialog meanwhile. The
                                // callback fires on the region
                                // scope, so the rewrite posts to
                                // the UI thread.
                                onScriptDialog = { dialog ->
                                    // A muted object's dialog never
                                    // enqueues (M6 step 35,
                                    // docs/M6-MUTE.md): the object
                                    // went quiet when the wearer
                                    // muted it, so its arrivals are
                                    // dropped here — no queue entry,
                                    // no view opening, no status
                                    // line. The callback fires on
                                    // the region scope, so the
                                    // rewrite posts to the UI thread.
                                    if (!mutedObjects.isMuted(dialog.objectId)) {
                                        scriptDialogs = scriptDialogs.add(dialog, dialogSeq++)
                                        if (!dialogOpen) {
                                            dialogOpenedPanel = panelController?.visible != true
                                            dialogOpen = true
                                            panelController?.show()
                                        }
                                        runOnUiThread { renderStatus() }
                                    }
                                },
                                // The script permission requests
                                // (M6 step 30 —
                                // docs/M6-SCRIPT-QUESTION.md): a
                                // request arrives on the region
                                // scope and joins the question
                                // queue; the view opens on it — a
                                // request arriving while a dialog
                                // is up waits behind the dialog
                                // (the pixels provider's branch
                                // order), and the status line names
                                // the waiting request meanwhile.
                                // The callback fires on the region
                                // scope, so the rewrite posts to
                                // the UI thread.
                                onScriptQuestion = { question ->
                                    // A muted object's request never
                                    // enqueues (M6 step 35,
                                    // docs/M6-MUTE.md) — the same
                                    // drop as the dialog listener,
                                    // on the request's task id (its
                                    // object id). The callback fires
                                    // on the region scope, so the
                                    // rewrite posts to the UI thread.
                                    if (!mutedObjects.isMuted(question.taskId)) {
                                        scriptQuestions = scriptQuestions.add(question, questionSeq++)
                                        if (!questionOpen) {
                                            questionOpenedPanel = panelController?.visible != true
                                            questionOpen = true
                                            panelController?.show()
                                        }
                                        runOnUiThread { renderStatus() }
                                    }
                                },
                                // The wearer's clothing / body parts
                                // (M6 inventory, step 16): the
                                // dataserver's AgentWearablesUpdate
                                // carries the full worn set whenever
                                // it changes — including the echo of
                                // our own AgentIsNowWearing — so the
                                // model replaces wholesale, serial-
                                // guarded, and the status line
                                // re-renders. An update for another
                                // agent is not ours and is ignored.
                                // The callback fires on the region
                                // scope, so the rewrite posts to the
                                // UI thread.
                                onWearables = { update ->
                                    if (update.agentId == viewerSession?.agentUuid) {
                                        wearables = wearables.apply(update)
                                        runOnUiThread { renderStatus() }
                                    }
                                },
                                // The AvatarAnimation echo (M6 sit,
                                // step 32 — docs/M6-SIT.md): the
                                // simulator's answer to a sit (or a
                                // stand) — the active animation set
                                // for our own avatar confirms the
                                // pose the sit view shows. An update
                                // for another avatar is not ours and
                                // is ignored. The callback fires on
                                // the region scope, so the rewrite
                                // posts to the UI thread.
                                onAvatarAnimation = { animation ->
                                    if (animation.avatarId == viewerSession?.agentUuid) {
                                        sitState = sitState.withEcho(
                                            animation.animations,
                                            System.currentTimeMillis(),
                                        )
                                        // The same echo is the playing
                                        // set for the inventory view
                                        // (M6 step 33): replaced
                                        // wholesale, locomotion ids
                                        // included — only an animation
                                        // asset id ever marks a row.
                                        playingAnimationIds = animation.animations.toSet()
                                        runOnUiThread { renderStatus() }
                                    }
                                },
                                // A resident's profile (M6 profile
                                // view, step 46 —
                                // docs/M6-PROFILE.md): the reply
                                // joins this login's profile cache
                                // by avatar id, so the view shows
                                // it the same frame it lands — a
                                // reply for an avatar nobody asked
                                // about is cached all the same (the
                                // grid only answers a request, so an
                                // unasked reply cannot arrive). A
                                // partner id with no name yet asks
                                // for one now — the lookup dedups —
                                // so the view names the partner once
                                // the grid answers instead of
                                // reading "Resident". The callback
                                // fires on the region scope, so the
                                // rewrite posts to the UI thread.
                                onProfile = { props ->
                                    profiles = profiles.withEntry(profileEntryOf(props))
                                    val partner = props.partnerId
                                    if (partner != UUID(0, 0) &&
                                        regionConnect?.displayNames?.names?.get(partner) == null
                                    ) {
                                        regionScope.launch { regionConnect?.resolveDisplayNames(setOf(partner)) }
                                    }
                                    runOnUiThread {
                                        // Step 90 — the landing clears
                                        // the loading narration on the
                                        // open profile's status line
                                        // (docs/M6-STATUS-CLEAR-ON-LANDING.md):
                                        // "LOADING..." / "REFRESHING..."
                                        // reads blank beside the record
                                        // instead of standing after it
                                        // lands. A reply for another
                                        // avatar clears nothing.
                                        val (statusText, statusError) = recordStatusAfterLanding(
                                            profileStatus,
                                            profileStatusError,
                                            profileOpen && props.avatarId == profilePeer,
                                        )
                                        profileStatus = statusText
                                        profileStatusError = statusError
                                        // Step 91 — the reply landed,
                                        // so no request is outstanding
                                        // for this avatar any more: the
                                        // timeout's clock clears with
                                        // the narration, whatever the
                                        // line read.
                                        if (profileOpen && props.avatarId == profilePeer) {
                                            profileRequestedAtMs = 0
                                        }
                                        renderStatus()
                                    }
                                },
                                // An object's properties (M6 object
                                // inspector, step 81 —
                                // docs/M6-OBJECT-INSPECT.md): the
                                // reply joins this login's inspect
                                // cache by object id, so the view
                                // shows it the same frame it lands —
                                // a reply for an object nobody asked
                                // about is cached all the same (the
                                // grid only answers a request, so an
                                // unasked reply cannot arrive). An
                                // owner id with no name yet asks for
                                // one now — the lookup dedups — so
                                // the view names the owner once the
                                // grid answers instead of reading
                                // "Resident"; a group id with no name
                                // yet asks for one the same way, so
                                // the view names the group once the
                                // dataserver answers instead of
                                // reading "...". The callback fires
                                // on the region scope, so the
                                // rewrite posts to the UI thread.
                                onObjectPropertiesFamily = { props ->
                                    objectInspect = objectInspect.withEntry(objectInspectEntryOf(props))
                                    val owner = props.ownerId
                                    if (owner != UUID(0, 0) &&
                                        regionConnect?.displayNames?.names?.get(owner) == null
                                    ) {
                                        regionScope.launch { regionConnect?.resolveDisplayNames(setOf(owner)) }
                                    }
                                    val group = props.groupId
                                    if (group != UUID(0, 0)) {
                                        requestGroupProfileFor(group)
                                    }
                                    runOnUiThread {
                                        // Step 90 — the landing clears
                                        // the loading narration on the
                                        // open inspector's status line
                                        // (docs/M6-STATUS-CLEAR-ON-LANDING.md),
                                        // the profile's rule: a reply for
                                        // another object clears nothing.
                                        val (statusText, statusError) = recordStatusAfterLanding(
                                            inspectStatus,
                                            inspectStatusError,
                                            inspectOpen && props.objectId == inspectObjectId,
                                        )
                                        inspectStatus = statusText
                                        inspectStatusError = statusError
                                        // Step 91 — the reply landed,
                                        // so no request is outstanding
                                        // for this object any more: the
                                        // timeout's clock clears with
                                        // the narration, whatever the
                                        // line read.
                                        if (inspectOpen && props.objectId == inspectObjectId) {
                                            inspectRequestedAtMs = 0
                                        }
                                        renderStatus()
                                    }
                                },
                                // An object's pay price (M6 object
                                // pay, step 109 —
                                // docs/M6-OBJECT-PAY.md): the price
                                // joins the inspect cache by object
                                // id — the inspector's PAY band button
                                // shows at once when it lands, and the
                                // flat status line re-renders with it.
                                // The callback fires on the region
                                // scope, so the rewrite posts to the
                                // UI thread.
                                onPayPrice = { reply ->
                                    objectInspect = objectInspect.withPayPrice(objectPayPriceOf(reply))
                                    runOnUiThread { renderStatus() }
                                },
                                // A group's profile (M6 group-profile
                                // lookup, step 52 —
                                // docs/M6-GROUP-PROFILE.md): the name
                                // joins this login's group-name cache
                                // — the invite rows rename at once
                                // when it lands, and the flat status
                                // line re-renders with it. The
                                // callback fires on the region scope,
                                // so the rewrite posts to the UI
                                // thread.
                                onGroupProfile = { reply ->
                                    groupProfiles = groupProfiles.withProfile(reply.profile)
                                    runOnUiThread { renderStatus() }
                                },
                                // A group's notice list (M6 group
                                // notices, step 57 —
                                // docs/M6-GROUP-NOTICES.md): the
                                // summaries replace that group's
                                // list wholesale — the reply is the
                                // grid's latest list — and the flat
                                // status line re-renders with it.
                                // The callback fires on the region
                                // scope, so the rewrite posts to
                                // the UI thread.
                                onGroupNoticesList = { reply ->
                                    // A muted group's list never
                                    // lands (M6 step 63): the reply
                                    // is the grid's latest list for
                                    // that group, and a muted group
                                    // stays quiet in every surface.
                                    if (!mutedObjects.isGroupMuted(reply.groupId)) {
                                        groupNotices = groupNotices.withList(reply.groupId, reply.notices)
                                        runOnUiThread { renderStatus() }
                                    }
                                },
                                // A group's member list (M6 group
                                // members, step 66 —
                                // docs/M6-GROUP-MEMBERS.md): the
                                // members replace that group's list
                                // wholesale — the reply is the
                                // grid's latest list — and the
                                // unresolved member ids go to the
                                // display-name lookup the presence
                                // listener drives the same way, so
                                // a member reads by name once it
                                // answers. A muted group's list
                                // lands all the same (M6 step 63):
                                // muting quiets a group's
                                // messages, and the member list is
                                // a read, not a message — the
                                // membership stays, so the list
                                // stays. The callback fires on the
                                // region scope, so the rewrite posts
                                // to the UI thread.
                                onGroupMembers = { reply ->
                                    groupMembers = groupMembers.withMembers(reply)
                                    val unresolved = reply.members
                                        .map { it.id }
                                        .filter { regionConnect?.displayNames?.names?.get(it) == null }
                                        .toSet()
                                    if (unresolved.isNotEmpty()) {
                                        regionScope.launch { regionConnect?.resolveDisplayNames(unresolved) }
                                    }
                                    runOnUiThread { renderStatus() }
                                },
                                // A group's roles (M6 group roles,
                                // step 70 —
                                // docs/M6-GROUP-ROLES.md): the roles
                                // replace that group's list
                                // wholesale — the reply is the grid's
                                // latest list. No name lookup rides
                                // here: a role's name comes on the
                                // wire, never from GetDisplayNames.
                                // The callback fires on the region
                                // scope, so the rewrite posts to the
                                // UI thread.
                                onGroupRoles = { reply ->
                                    groupRoles = groupRoles.withRoles(reply)
                                    runOnUiThread { renderStatus() }
                                },
                                // A group notice as an instant
                                // message (M6 group notices, step
                                // 57): dialog 32 is a fresh push
                                // from the grid, dialog 37 the
                                // answer to our GroupNoticeRequest
                                // — the notice's id is the IM's
                                // session id, its group the sender
                                // id, its text `subject|body`. The
                                // model parses the payload through
                                // the trunk's parser; a push becomes
                                // the latest notice (the flat status
                                // line names it), an answer never
                                // does. Group notices are never
                                // filtered by the resident mute (M6
                                // step 53): a notice comes from a
                                // group id, never a resident id, so
                                // there is no resident to match —
                                // the wearer mutes the group
                                // itself, not its notices (M6 step
                                // 63): a muted group's push or
                                // answer drops below, before it
                                // joins the store. The callback
                                // fires on the region scope, so the
                                // rewrite posts to the UI thread.
                                onGroupNotice = { im ->
                                    val parsed = Messages.parseGroupNoticePayload(
                                        im.fromAgentId, im.message, im.binaryBucket,
                                    )
                                    val entry = GroupNoticeEntry(
                                        groupId = parsed.groupId,
                                        noticeId = im.sessionId,
                                        timestampSec = im.timestamp,
                                        fromName = im.fromName,
                                        subject = parsed.subject,
                                        body = parsed.body,
                                        hasAttachment = parsed.hasAttachment,
                                        attachmentAssetType = parsed.attachmentAssetType,
                                        attachmentName = parsed.attachmentName,
                                    )
                                    // A muted group's notice never
                                    // lands (M6 step 63): a push or
                                    // an answer for that group is
                                    // dropped before it joins the
                                    // store, so it never becomes
                                    // the latest either.
                                    val pushed = im.dialog == ImDialog.GROUP_NOTICE
                                    if (!mutedObjects.isGroupMuted(entry.groupId)) {
                                        groupNotices = groupNotices.withNotice(entry, pushed)
                                        runOnUiThread { renderStatus() }
                                    }
                                },
                                // The wearer's L$ balance (M6
                                // balance, step 48 —
                                // docs/M6-BALANCE.md): the reply
                                // joins this login's balance
                                // record — on success only, so a
                                // failed reply never wipes a
                                // balance the wearer already saw
                                // — and the status line re-renders
                                // with it. A payment notice rides
                                // the same reply shape (M6 pay,
                                // step 49 — docs/M6-PAY.md): the
                                // reply is classified against the
                                // one pending payment here, on the
                                // region scope, and the UI-thread
                                // rewrite below carries the notice
                                // onto the flat status line (and
                                // the profile view's, when the peer
                                // it names is showing). The balance
                                // record itself still takes the
                                // balance from every successful
                                // reply, notice or not.
                                onMoneyBalance = { reply ->
                                    balance = balance.withReply(reply)
                                    // A manual balance refresh's
                                    // answer (M6 step 106 —
                                    // docs/M6-BALANCE-REFRESH.md):
                                    // a successful reply is the
                                    // refresh's answer — the
                                    // balance is fresh now — so
                                    // the chat view's asking
                                    // narration clears on the UI
                                    // thread (the pay-notice
                                    // rewrite's shape) and the
                                    // clock clears with it. A
                                    // failed reply answers
                                    // nothing: the narration
                                    // stands until the frame tick
                                    // ages it out. An unasked
                                    // reply with no refresh out
                                    // clears nothing — the clock
                                    // is 0, so the rule stands
                                    // pat.
                                    runOnUiThread {
                                        val (text, error) =
                                            balanceRefreshStatusAfterLanding(
                                                chatStatus, chatStatusError,
                                                balanceRequestedAtMs, reply.success,
                                            )
                                        chatStatus = text
                                        chatStatusError = error
                                        if (reply.success) balanceRequestedAtMs = 0
                                        renderStatus()
                                    }
                                    // A purchase is classified first
                                    // (M6 object buy, step 95 —
                                    // docs/M6-OBJECT-BUY.md): the
                                    // reply is classified against
                                    // the one pending purchase here,
                                    // on the region scope, and the
                                    // UI-thread rewrite below carries
                                    // the notice onto the flat status
                                    // line (and the inspector's,
                                    // when the object it names is
                                    // showing). A reply that is no
                                    // purchase of ours falls through
                                    // to the pay classification
                                    // below — a gift reply while a
                                    // purchase is pending still
                                    // surfaces as a received payment,
                                    // and a sale TO us (we sold an
                                    // object) reads as one too.
                                    val buy = classifyBuyNotice(
                                        reply, viewerSession?.agentUuid, pendingBuy,
                                    )
                                    if (buy is BuyNotice.Confirmed || buy is BuyNotice.Failed) {
                                        val bought = pendingBuy
                                        pendingBuy = null
                                        buyNotice = buy
                                        runOnUiThread {
                                            if (bought != null) showBuyOnInspect(buy, bought.objectId)
                                            renderStatus()
                                        }
                                    } else {
                                        // An object payment is
                                        // classified next (M6 object
                                        // pay, step 109 —
                                        // docs/M6-OBJECT-PAY.md): the
                                        // reply is classified against
                                        // the one pending object
                                        // payment here, on the region
                                        // scope, and the UI-thread
                                        // rewrite below carries the
                                        // notice onto the flat status
                                        // line (and the inspector's,
                                        // when the object it names is
                                        // showing). A reply that is no
                                        // object payment of ours falls
                                        // through to the pay
                                        // classification below.
                                        val objPay = classifyObjectPayNotice(
                                            reply, viewerSession?.agentUuid, pendingObjectPayment,
                                        )
                                        if (objPay is ObjectPayNotice.Confirmed || objPay is ObjectPayNotice.Failed) {
                                            val paid = pendingObjectPayment
                                            pendingObjectPayment = null
                                            objectPayNotice = objPay
                                            runOnUiThread {
                                                if (paid != null) showObjectPayOnInspect(objPay, paid.objectId)
                                                renderStatus()
                                            }
                                        } else {
                                        val notice = classifyPayNotice(
                                            reply, viewerSession?.agentUuid, pendingPayment,
                                        )
                                        runOnUiThread {
                                        when (notice) {
                                            is PayNotice.Confirmed -> {
                                                pendingPayment = null
                                                paymentNotice = notice
                                                showPaymentOnProfile(
                                                    notice, notice.destId, false,
                                                )
                                                showPaymentOnMembership(
                                                    notice, notice.destId, false,
                                                )
                                            }
                                            is PayNotice.Failed -> {
                                                pendingPayment = null
                                                paymentNotice = notice
                                                showPaymentOnProfile(
                                                    notice, notice.destId, true,
                                                )
                                                showPaymentOnMembership(
                                                    notice, notice.destId, true,
                                                )
                                            }
                                            is PayNotice.Received -> {
                                                paymentNotice = notice
                                                showPaymentOnProfile(
                                                    notice, notice.sourceId, false,
                                                )
                                                if (notice.isObject) {
                                                    // An object paying us
                                                    // (M6 step 110 —
                                                    // docs/M6-OBJECT-PAYS-US.md):
                                                    // no display-name lookup
                                                    // — an object id is not
                                                    // a resident — and the
                                                    // pay line reads the
                                                    // object's name from the
                                                    // inspect cache, so ask
                                                    // the grid for its
                                                    // properties when no
                                                    // cached name stands
                                                    // (the inspector's own
                                                    // request; the reply
                                                    // merges into the same
                                                    // cache, so the line
                                                    // renames itself once it
                                                    // lands). A request that
                                                    // goes nowhere marks the
                                                    // failure, the refresh's
                                                    // idiom — a later
                                                    // inspector open re-asks.
                                                    // The step-91 clock is
                                                    // not set: this ask is
                                                    // background name
                                                    // resolution, not a view
                                                    // the wearer is watching.
                                                    if (objectInspect.entryFor(notice.sourceId) == null &&
                                                        !objectInspect.isLoading(notice.sourceId)
                                                    ) {
                                                        objectInspect = objectInspect.markLoading(notice.sourceId)
                                                        if (regionConnect?.requestObjectProperties(notice.sourceId) != true) {
                                                            objectInspect = objectInspect.markFailed(notice.sourceId)
                                                        }
                                                    }
                                                } else if (notice.isGroupDividend) {
                                                    // A group dividend (M6 step 111 —
                                                    // docs/M6-GROUP-DIVIDEND.md): no
                                                    // display-name lookup — a group id
                                                    // is not a resident — and the pay
                                                    // line reads the group's name from
                                                    // the live membership first, the
                                                    // group-profile cache second, so
                                                    // ask the dataserver for the
                                                    // group's profile when neither
                                                    // names it (the step-52 request;
                                                    // the reply merges into the same
                                                    // cache, so the line renames
                                                    // itself once it lands). The send
                                                    // rides the circuit's thread-safe
                                                    // `send` (the
                                                    // `requestGroupProfileFor`
                                                    // contract), and the neighbouring
                                                    // object arm asks the same way
                                                    // from this UI-thread context. A
                                                    // request that goes nowhere
                                                    // un-marks the group inside
                                                    // `requestGroupProfileFor`, so a
                                                    // later dividend re-asks. The
                                                    // step-91 clock is not set: this
                                                    // ask is background name
                                                    // resolution, not a view the
                                                    // wearer is watching.
                                                    if (groupProfiles.nameFor(notice.sourceId) == null &&
                                                        groupMembership.member(notice.sourceId) == null
                                                    ) {
                                                        requestGroupProfileFor(notice.sourceId)
                                                    }
                                                } else {
                                                    // Ask for the payer's name
                                                    // when it is unresolved, so
                                                    // the flat line renames
                                                    // itself once the lookup
                                                    // answers (the friends-list
                                                    // discipline — never a UUID).
                                                    if (regionConnect?.displayNames?.names?.get(notice.sourceId) == null) {
                                                        regionScope.launch {
                                                            regionConnect?.resolveDisplayNames(
                                                                setOf(notice.sourceId),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            PayNotice.Other -> {}
                                        }
                                        renderStatus()
                                    }
                                    }
                                    }
                                },
                                // Teleport progress (M6 teleport, step 19 —
                                // docs/M6-TELEPORT.md): the simulator's
                                // start / progress / failure / same-region
                                // landing each rewrite the teleport view's
                                // status line (and the flat line, through
                                // renderStatus). The callbacks fire on the
                                // region scope, so the rewrite posts to
                                // the UI thread. A cross-region landing
                                // arrives as TeleportFinish over the event
                                // queue (M6 step 20, docs/M6-EVENT-QUEUE.md)
                                // and reports through onTeleportArrived
                                // below — the status says ARRIVED IN
                                // <region> instead of standing on
                                // TELEPORTING... until the wearer logs in
                                // again.
                                onTeleportStart = {
                                    setTeleportStatus("TELEPORTING...", false)
                                    runOnUiThread { renderStatus() }
                                },
                                onTeleportProgress = { progress ->
                                    setTeleportStatus(
                                        progress.message.ifBlank { "TELEPORTING..." }, false,
                                    )
                                    runOnUiThread { renderStatus() }
                                },
                                onTeleportFailed = { failed ->
                                    setTeleportStatus(
                                        "TELEPORT FAILED: " +
                                            failed.reason.ifBlank { "UNKNOWN REASON" },
                                        true,
                                    )
                                    runOnUiThread { renderStatus() }
                                },
                                onTeleportLocal = {
                                    // The arrival joins the teleport
                                    // history (M6 step 60): a
                                    // same-region landing is a real
                                    // destination the wearer arrived
                                    // at — the current region's name
                                    // + the landed spot. The record
                                    // happens here, at the arrival,
                                    // never at the send, so a failed
                                    // teleport can never pollute it.
                                    teleportHistory = teleportHistory.withArrival(
                                        regionConnect?.region?.name ?: "",
                                        it.position,
                                    )
                                    setTeleportStatus("ARRIVED", false)
                                    runOnUiThread { renderStatus() }
                                },
                                // A cross-region teleport's arrival (M6
                                // teleport, step 20): the TeleportFinish
                                // re-enter landed on the destination, so
                                // the view says ARRIVED IN <region> and
                                // the flat line names it too (the
                                // teleport line mirrors the view's
                                // status, through renderStatus). The
                                // callback fires from the re-enter loop
                                // on the region scope, so the rewrite
                                // posts to the UI thread.
                                onTeleportArrived = { region ->
                                    // The arrival joins the teleport
                                    // history (M6 step 60): a
                                    // cross-region landing is a real
                                    // destination the wearer arrived
                                    // at — the destination's name +
                                    // the landed spot from the
                                    // re-enter. The record happens
                                    // here, at the arrival, never at
                                    // the send, so a failed teleport
                                    // can never pollute it.
                                    teleportHistory = teleportHistory.withArrival(
                                        region.name,
                                        region.position,
                                    )
                                    setTeleportStatus(
                                        "ARRIVED IN " +
                                            region.name.ifBlank { "THE NEXT REGION" }.uppercase(),
                                        false,
                                    )
                                    runOnUiThread {
                                        loginStatusView.text =
                                            teleportArrivedStatusText(result.avatarName, region)
                                        refreshFormSnapshot()
                                        renderStatus()
                                    }
                                },
                                // The grid mute list, seeded from the
                                // simulator (M6 step 36 —
                                // docs/M6-MUTE-SEED.md): the cached
                                // list lives in SharedPreferences, so
                                // a cold start asks with the right CRC
                                // instead of re-downloading.
                                muteCacheStore = SharedPreferencesMuteCacheStore(
                                    getSharedPreferences(MUTE_CACHE_PREFS, Context.MODE_PRIVATE),
                                ),
                                // The seed merges into this login's
                                // mute set (M6 step 36): a mute made
                                // on the flat viewer now suppresses
                                // in VR too. The callback fires on
                                // the region scope, so the rewrite
                                // posts to the UI thread.
                                onMuteListSeeded = { seed -> seedMutedObjects(seed) },
                            )
                            regionConnect = rc
                            // The worn-mesh resolver (docs/M3-MESH-FETCH.md):
                            // the wearer's mesh attachments, fetched
                            // through this region's GetMesh2 capability
                            // once the connect stores the caps map.
                            wornMeshAttachments = WornMeshAttachments(viewerSession!!) { rc.meshFetcher }
                            // The baked-texture resolver
                            // (docs/M3-BAKED-TEXTURES.md): the
                            // wearer's four baked appearance
                            // textures, fetched through this
                            // region's GetTexture capability
                            // once the connect stores the caps
                            // map.
                            bakedTextures = BakedTextures(viewerSession!!) { rc.textureFetcher }
                            // The attachment-face-texture resolver
                            // (docs/M3-ATTACHMENT-TEXTURES.md):
                            // the wearer's worn-mesh attachment
                            // face textures, fetched through this
                            // region's GetTexture capability once
                            // the connect stores the caps map.
                            attachmentFaceTextures = AttachmentFaceTextures(viewerSession!!) { rc.textureFetcher }
                            regionScope.launch {
                                when (val connected = rc.connect(facts)) {
                                    is RegionConnectResult.Connected -> {
                                        runOnUiThread {
                                            loginStatusView.text =
                                                "Logged in as ${result.avatarName} — connected to " +
                                                    connected.region.name +
                                                    " (region ${connected.region.regionHandle})."
                                            refreshFormSnapshot()
                                        }
                                        // The root folder's contents
                                        // (M6, step 13 —
                                        // docs/M6-INVENTORY.md): one
                                        // FetchInventoryDescendents2
                                        // POST so the top level is
                                        // loaded for the inventory
                                        // view step; deeper folders
                                        // load on demand when the
                                        // view opens them.
                                        // Best-effort — a failed fetch
                                        // leaves the skeleton standing
                                        // and the view retries on open.
                                        loadInventoryRoot(rc)
                                        // The outfit (M6, step 18 —
                                        // docs/M6-INVENTORY.md): one
                                        // FetchInventoryDescendents2
                                        // POST for the Current Outfit
                                        // Folder, so the attachments
                                        // worn before this login
                                        // resolve to their item ids
                                        // and detach from their rows.
                                        // Best-effort like the root
                                        // fetch above — a failed fetch
                                        // leaves the worn rows this
                                        // login's only.
                                        loadOutfit(rc)
                                    }
                                    is RegionConnectResult.Failed ->
                                        runOnUiThread {
                                            loginStatusView.text =
                                                "Logged in as ${result.avatarName} — region connect failed: " +
                                                    connected.reason +
                                                    " (the world feed stays empty; try logging in again)."
                                            formStatusError = true
                                            refreshFormSnapshot()
                                        }
                                }
                            }
                            "Logged in as ${result.avatarName} — connecting to the region…"
                        }
                    }
                    is CoreLoginResult.Refused ->
                        result.message + if (result.mfaRequired) {
                            " Enter the code from your authenticator app."
                        } else {
                            ""
                        }
                    CoreLoginResult.NotLinked ->
                        "Core login is not linked yet — the linkpoint-base Android " +
                        "binding lands in the next M1 step. Nothing was sent."
                    is CoreLoginResult.Failed -> result.message
                }
                // The panel's status line follows the flat one.
                refreshFormSnapshot()
            }
        }.start()
    }
}
