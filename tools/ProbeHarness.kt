package app.linkpoint.quest.tools

import app.linkpoint.core.env.Env
import app.linkpoint.core.env.RegionEnvironment
import app.linkpoint.core.image.TextureFetcher
import app.linkpoint.core.llsd.Llsd
import app.linkpoint.core.llsd.asLlsdList
import app.linkpoint.core.llsd.asLlsdMap
import app.linkpoint.core.llsd.LlsdBinary
import app.linkpoint.core.model.CachedMuteList
import app.linkpoint.core.model.GroupInfo
import app.linkpoint.core.model.InMemoryMuteCacheStore
import app.linkpoint.core.model.InventoryFolder
import app.linkpoint.core.model.InventoryItem
import app.linkpoint.core.model.MuteListCodec
import app.linkpoint.core.scene.AnimConstraints
import app.linkpoint.core.scene.AnimDecoder
import app.linkpoint.core.scene.AnimationPlayer
import app.linkpoint.core.scene.AvatarBodyMesh
import app.linkpoint.core.scene.AvatarMotionPose
import app.linkpoint.core.scene.AvatarRig
import app.linkpoint.core.scene.AvatarSkeleton
import app.linkpoint.core.scene.AvatarTextureSlots
import app.linkpoint.core.scene.BlendedPose
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.KeyframeAnim
import app.linkpoint.core.scene.LlMesh
import app.linkpoint.core.scene.MeshFetcher
import app.linkpoint.core.scene.MeshSkinner
import app.linkpoint.core.scene.PCode
import app.linkpoint.core.scene.PrimParams
import app.linkpoint.core.scene.PrimVolume
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SculptInfo
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.ArmIkSolver
import app.linkpoint.core.tracking.AvatarKinematics
import app.linkpoint.core.tracking.AvatarKinematics.ProxyPartKind
import app.linkpoint.core.tracking.AvatarPoseBridge
import app.linkpoint.core.tracking.AvatarShape
import app.linkpoint.core.tracking.AvatarTurn
import app.linkpoint.core.tracking.CapabilityState
import app.linkpoint.core.tracking.CaptureToggles
import app.linkpoint.core.tracking.FaceDataSource
import app.linkpoint.core.tracking.FaceDrive
import app.linkpoint.core.tracking.FaceExpression
import app.linkpoint.core.tracking.FaceWeights
import app.linkpoint.core.tracking.Finger
import app.linkpoint.core.tracking.FingerBone
import app.linkpoint.core.tracking.HandMapper
import app.linkpoint.core.tracking.HandPose
import app.linkpoint.core.tracking.HandSide
import app.linkpoint.core.tracking.JointId
import app.linkpoint.core.tracking.JointPose
import app.linkpoint.core.tracking.Provenance
import app.linkpoint.core.tracking.TorsoEstimator
import app.linkpoint.core.tracking.TrackedPose
import app.linkpoint.core.tracking.TrackingCapabilities
import app.linkpoint.core.tracking.TwoBoneIk
import app.linkpoint.core.tracking.OneEuroFilter
import app.linkpoint.core.tracking.PoseCalibration
import app.linkpoint.core.tracking.pitchOf
import app.linkpoint.core.tracking.pitchQuat
import app.linkpoint.core.tracking.yawOf
import app.linkpoint.core.tracking.quatAngleBetween
import app.linkpoint.core.tracking.resolveCapability
import app.linkpoint.core.tracking.withinReach
import app.linkpoint.core.tracking.wrapAngle
import app.linkpoint.core.tracking.yawQuat
import app.linkpoint.core.xr.NoRuntimeXrProbe
import app.linkpoint.core.xr.XrCameraRig
import app.linkpoint.core.xr.XrProbeResult
import app.linkpoint.core.xr.XrRuntimeProbe
import app.linkpoint.core.xr.XrSessionController
import app.linkpoint.core.xr.XrSessionState
import app.linkpoint.core.net.AgentControl
import app.linkpoint.core.net.Http
import app.linkpoint.core.net.HttpResponse
import app.linkpoint.core.net.ImDialog
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.MapBlockInfo
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Msg
import app.linkpoint.core.net.Outgoing
import app.linkpoint.core.net.Received
import app.linkpoint.core.net.WearableEntry
import app.linkpoint.core.net.WireReader
import app.linkpoint.core.net.WireWriter
import app.linkpoint.core.scene.MaterialOverride
import app.linkpoint.core.scene.OverridePayload
import app.linkpoint.quest.GradleDaemonConfig
import app.linkpoint.quest.GradleSdkLevels
import app.linkpoint.quest.QuestBuildInfo
import app.linkpoint.quest.session.AttachmentFaceTextures
import app.linkpoint.quest.session.DisplayNameCache
import app.linkpoint.quest.session.DisplayNames
import app.linkpoint.quest.session.AttachmentFaceTextureState
import app.linkpoint.quest.session.BakedTextures
import app.linkpoint.quest.session.BakedTextureState
import app.linkpoint.quest.session.EnvironmentFetch
import app.linkpoint.quest.session.FolderContents
import app.linkpoint.quest.session.InventoryFetch
import app.linkpoint.quest.session.PoseAgentUpdate
import app.linkpoint.quest.session.RegionChange
import app.linkpoint.quest.session.RegionCircuit
import app.linkpoint.quest.session.RegionConnect
import app.linkpoint.quest.session.RegionConnectResult
import app.linkpoint.quest.session.RegionConnectState
import app.linkpoint.quest.session.RegionFacts
import app.linkpoint.quest.session.RegionInfo
import app.linkpoint.quest.session.RegionLookup
import app.linkpoint.quest.session.regionChangeStatusText
import app.linkpoint.quest.session.teleportArrivedStatusText
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.ViewerSessionState
import app.linkpoint.quest.session.WornMeshAttachments
import app.linkpoint.quest.session.WornMeshEntry
import app.linkpoint.quest.session.WornMeshState
import app.linkpoint.quest.session.WornMeshStatus
import app.linkpoint.core.login.Buddy
import app.linkpoint.quest.login.CoreLogin
import app.linkpoint.quest.login.CoreLoginResult
import app.linkpoint.quest.login.LoginRegionFacts
import app.linkpoint.quest.login.NotLinkedCoreLogin
import app.linkpoint.quest.login.QuestLoginRequest
import app.linkpoint.quest.login.TrunkCoreLogin
import app.linkpoint.quest.login.validateLoginRequest
import app.linkpoint.quest.render.AVATAR_APPEARANCE
import app.linkpoint.quest.render.INDICATOR_EYE_APPEARANCE
import app.linkpoint.quest.render.INDICATOR_FACE_APPEARANCE
import app.linkpoint.quest.render.WHITE_APPEARANCE
import app.linkpoint.quest.render.attachmentPalette
import app.linkpoint.quest.render.faceIsRigged
import app.linkpoint.quest.render.hiddenBodyFaceIndices
import app.linkpoint.quest.render.planWornMeshDraw
import app.linkpoint.quest.render.WorldEnvironment
import app.linkpoint.quest.render.WorldSnapshot
import app.linkpoint.quest.render.WorldSync
import app.linkpoint.quest.render.faceAppearance
import app.linkpoint.viewer.world.Geometry
import app.linkpoint.viewer.world.NativeBufferPool
import app.linkpoint.viewer.world.TextureUploadBudget
import app.linkpoint.quest.render.EyeCopyPipeline
import app.linkpoint.quest.render.EyeReadbackSource
import app.linkpoint.quest.xr.BoneDrive
import app.linkpoint.quest.xr.EyeTrackingCapability
import app.linkpoint.quest.xr.FaceFrame
import app.linkpoint.quest.xr.FaceSampler
import app.linkpoint.quest.xr.FACE_WIRE_FIELD_COUNT
import app.linkpoint.quest.xr.FrameLoop
import app.linkpoint.quest.xr.FrameLoopResult
import app.linkpoint.quest.xr.GazePose
import app.linkpoint.quest.xr.LocalAvatarDrive
import app.linkpoint.quest.xr.CAPTURE_INDICATOR_DOT_SIZE_M
import app.linkpoint.quest.xr.CaptureIndicatorKind
import app.linkpoint.quest.xr.CaptureIndicatorPlan
import app.linkpoint.quest.xr.CaptureSampler
import app.linkpoint.quest.xr.NAMEPLATE_FALLBACK_TEXT
import app.linkpoint.quest.xr.NAMEPLATE_HEIGHT_ABOVE_M
import app.linkpoint.quest.xr.NAMEPLATE_HEIGHT_M
import app.linkpoint.quest.xr.NAMEPLATE_MAX_COUNT
import app.linkpoint.quest.xr.NAMEPLATE_MAX_TEXT_CHARS
import app.linkpoint.quest.xr.ResidentPresence
import app.linkpoint.quest.xr.nameplateFace
import app.linkpoint.quest.xr.nameplatePixelSize
import app.linkpoint.quest.xr.presenceFromSnapshot
import app.linkpoint.quest.xr.renderNameplatePixels
import app.linkpoint.quest.xr.planCaptureIndicator
import app.linkpoint.quest.xr.GAZE_MAX_PITCH_RAD
import app.linkpoint.quest.xr.GAZE_MAX_YAW_RAD
import app.linkpoint.quest.xr.HAND_JOINT_COUNT
import app.linkpoint.quest.xr.Locomotion
import app.linkpoint.quest.xr.LocomotionIntent
import app.linkpoint.quest.xr.TOUCH_BUTTON_MENU
import app.linkpoint.quest.xr.TOUCH_BUTTON_PRIMARY
import app.linkpoint.quest.xr.TOUCH_BUTTON_SECONDARY
import app.linkpoint.quest.xr.TouchHand
import app.linkpoint.quest.xr.TouchState
import app.linkpoint.quest.xr.LoaderMissingXrCopyBridge
import app.linkpoint.quest.xr.LoaderMissingXrFaceBridge
import app.linkpoint.quest.xr.LoaderMissingXrFrameBridge
import app.linkpoint.quest.xr.NativeXrCopy
import app.linkpoint.quest.xr.NativeXrFace
import app.linkpoint.quest.xr.NativeXrFrame
import app.linkpoint.quest.xr.NativeXrSample
import app.linkpoint.quest.xr.SAMPLE_BODY_JOINTS
import app.linkpoint.quest.xr.SAMPLE_WIRE_FIELD_COUNT
import app.linkpoint.quest.xr.XrBodyJointSample
import app.linkpoint.quest.xr.XrBodySample
import app.linkpoint.quest.xr.XrControllerSample
import app.linkpoint.quest.xr.XrFaceBridge
import app.linkpoint.quest.xr.XrFaceCreateFacts
import app.linkpoint.quest.xr.XrFaceKind
import app.linkpoint.quest.xr.XrFaceSampleFacts
import app.linkpoint.quest.xr.XrHandJointSample
import app.linkpoint.quest.xr.XrHandSample
import app.linkpoint.quest.xr.XrSampleBridge
import app.linkpoint.quest.xr.XrSampleCreateFacts
import app.linkpoint.quest.xr.XrSampleFacts
import app.linkpoint.quest.xr.XrSampleKind
import app.linkpoint.quest.xr.XrSamplePose
import app.linkpoint.quest.xr.parseNativeFaceCreate
import app.linkpoint.quest.xr.parseNativeFaceSample
import app.linkpoint.quest.xr.parseNativeSample
import app.linkpoint.quest.xr.parseNativeSampleCreate
import app.linkpoint.quest.xr.xrOrientationToAvatarLocal
import app.linkpoint.quest.xr.xrPositionToAvatarLocal
import app.linkpoint.quest.xr.XrCopyBridge
import app.linkpoint.quest.xr.XrCopyFacts
import app.linkpoint.quest.xr.XrCopyKind
import app.linkpoint.quest.xr.XrFrameBridge
import app.linkpoint.quest.xr.XrFrameCallFacts
import app.linkpoint.quest.xr.XrFrameEventsFacts
import app.linkpoint.quest.xr.XrFrameKind
import app.linkpoint.quest.xr.XrFrameSessionState
import app.linkpoint.quest.xr.XrFrameView
import app.linkpoint.quest.xr.XrFrameViewsFacts
import app.linkpoint.quest.xr.XrFrameWaitFacts
import app.linkpoint.quest.xr.parseNativeCopy
import app.linkpoint.quest.xr.parseNativeFrameCall
import app.linkpoint.quest.xr.parseNativeFrameEvents
import app.linkpoint.quest.xr.parseNativeFrameViews
import app.linkpoint.quest.xr.parseNativeFrameWait
import app.linkpoint.quest.xr.QuestProbe
import app.linkpoint.quest.xr.QuestVrSession
import app.linkpoint.quest.xr.buildReport
import app.linkpoint.quest.xr.hasEyeTrackingHardware
import app.linkpoint.quest.xr.resolveEyeTracking
import app.linkpoint.quest.xr.EYE_GAZE_EXTENSION
import app.linkpoint.quest.xr.EYE_TRACKING_PERMISSION
import app.linkpoint.quest.xr.BODY_TRACKING_EXTENSION
import app.linkpoint.quest.xr.BODY_TRACKING_PERMISSION
import app.linkpoint.quest.xr.CapturePermissions
import app.linkpoint.quest.xr.FACE_TRACKING_EXTENSION
import app.linkpoint.quest.xr.FACE_TRACKING_PERMISSION
import app.linkpoint.quest.xr.HAND_TRACKING_EXTENSION
import app.linkpoint.quest.xr.HAND_TRACKING_PERMISSION
import app.linkpoint.quest.xr.hasBodyTrackingHardware
import app.linkpoint.quest.xr.hasFaceTrackingHardware
import app.linkpoint.quest.xr.hasHandTrackingHardware
import app.linkpoint.quest.xr.isKnownQuestModel
import app.linkpoint.quest.xr.resolveTrackingCapabilities
import app.linkpoint.quest.render.FilamentEngineFactory
import app.linkpoint.quest.xr.LoaderMissingXrBridge
import app.linkpoint.quest.xr.LoaderMissingXrFilamentEngineBridge
import app.linkpoint.quest.xr.LoaderMissingXrFilamentPlatformBridge
import app.linkpoint.quest.xr.LoaderMissingXrSessionBridge
import app.linkpoint.quest.xr.LoaderMissingXrSwapchainBridge
import app.linkpoint.quest.xr.NativeXrFilamentEngine
import app.linkpoint.quest.xr.NativeXrFilamentPlatform
import app.linkpoint.quest.xr.NativeXrProbe
import app.linkpoint.quest.xr.NativeXrSession
import app.linkpoint.quest.xr.NativeXrSwapchain
import app.linkpoint.quest.xr.SolvedFrame
import app.linkpoint.quest.xr.StereoEyePose
import app.linkpoint.quest.xr.StereoFrameContract
import app.linkpoint.quest.xr.StereoFrameCopy
import app.linkpoint.quest.xr.StereoFrameDriver
import app.linkpoint.quest.xr.StereoFrustum
import app.linkpoint.quest.xr.StereoHeadPose
import app.linkpoint.quest.xr.StereoEyeRenderer
import app.linkpoint.quest.xr.SwapchainEyeImages
import app.linkpoint.quest.xr.SwapchainEyeImagesAdapter
import app.linkpoint.quest.xr.SwapchainLayout
import app.linkpoint.quest.xr.XrSwapchainImage
import app.linkpoint.quest.xr.XrLoaderBridge
import app.linkpoint.quest.xr.XrLoaderFacts
import app.linkpoint.quest.xr.XrLoaderKind
import app.linkpoint.quest.xr.XrFilamentEngineBridge
import app.linkpoint.quest.xr.XrFilamentEngineCallFacts
import app.linkpoint.quest.xr.XrFilamentEngineFacts
import app.linkpoint.quest.xr.XrFilamentEngineKind
import app.linkpoint.quest.xr.XrFilamentEngineSwapchainFacts
import app.linkpoint.quest.xr.XrFilamentPlatformBridge
import app.linkpoint.quest.xr.XrFilamentPlatformCallFacts
import app.linkpoint.quest.xr.XrFilamentPlatformFacts
import app.linkpoint.quest.xr.XrFilamentPlatformKind
import app.linkpoint.quest.xr.XrSessionAttachFacts
import app.linkpoint.quest.xr.XrSessionAttachKind
import app.linkpoint.quest.xr.XrSessionBridge
import app.linkpoint.quest.xr.XrSessionCallFacts
import app.linkpoint.quest.xr.XrSwapchainBridge
import app.linkpoint.quest.xr.XrSwapchainCallFacts
import app.linkpoint.quest.xr.XrSwapchainFacts
import app.linkpoint.quest.xr.XrSwapchainKind
import app.linkpoint.quest.xr.XrSwapchainView
import app.linkpoint.quest.xr.LoaderMissingXrQuadBridge
import app.linkpoint.quest.xr.NativeXrQuad
import app.linkpoint.quest.xr.QuadImageSource
import app.linkpoint.quest.xr.QuadImageSourceAdapter
import app.linkpoint.quest.xr.VrPanelController
import app.linkpoint.quest.xr.VrPanelGeometry
import app.linkpoint.quest.xr.PanelLaser
import app.linkpoint.quest.xr.PanelPointer
import app.linkpoint.quest.xr.PanelPointerHand
import app.linkpoint.quest.xr.PanelClick
import app.linkpoint.quest.xr.PanelRect
import app.linkpoint.quest.xr.PUNCTUATION
import app.linkpoint.quest.xr.glyphRows
import app.linkpoint.quest.xr.LoginFormField
import app.linkpoint.quest.xr.LoginFormHover
import app.linkpoint.quest.xr.LoginFormLayout
import app.linkpoint.quest.xr.LoginFormState
import app.linkpoint.quest.xr.renderLoginFormPixels
import app.linkpoint.quest.xr.VrKeyboard
import app.linkpoint.quest.xr.VrKeyboardEdit
import app.linkpoint.quest.xr.VrKeyboardKey
import app.linkpoint.quest.xr.VrKeyboardKeyKind
import app.linkpoint.quest.xr.VrKeyboardLayout
import app.linkpoint.quest.xr.VrKeyboardState
import app.linkpoint.quest.xr.KeyboardEditResult
import app.linkpoint.quest.xr.applyKeyboardEdit
import app.linkpoint.quest.xr.pxScale
import app.linkpoint.quest.xr.renderKeyboardPixels
import app.linkpoint.quest.xr.valueOf
import app.linkpoint.quest.xr.cursorOf
import app.linkpoint.quest.xr.CaptureSettingsItem
import app.linkpoint.quest.xr.CaptureSettingsLayout
import app.linkpoint.quest.xr.CaptureSettingsState
import app.linkpoint.quest.xr.captureUnavailableReason
import app.linkpoint.quest.xr.renderCaptureSettingsPixels
import app.linkpoint.quest.xr.toggleEyeBones
import app.linkpoint.quest.xr.toggleEyeLookAt
import app.linkpoint.quest.xr.toggleFace
import app.linkpoint.quest.xr.CHAT_MAX_LINES
import app.linkpoint.quest.xr.CHAT_PANEL_VISIBLE_LINES
import app.linkpoint.quest.xr.ChatKind
import app.linkpoint.quest.xr.ChatLine
import app.linkpoint.quest.xr.IM_MAX_LINES_PER_THREAD
import app.linkpoint.quest.xr.IM_PANEL_VISIBLE_LINES
import app.linkpoint.quest.xr.IM_PANEL_VISIBLE_THREADS
import app.linkpoint.quest.xr.ImPanelHit
import app.linkpoint.quest.xr.ImPanelLayout
import app.linkpoint.quest.xr.ImPanelMode
import app.linkpoint.quest.xr.ImPanelState
import app.linkpoint.quest.xr.ImSend
import app.linkpoint.quest.xr.VrImLog
import app.linkpoint.quest.xr.TYPING_TIMEOUT_MS
import app.linkpoint.quest.xr.VrTyping
import app.linkpoint.quest.xr.OFFER_MAX_ENTRIES
import app.linkpoint.quest.xr.OfferAnswerState
import app.linkpoint.quest.xr.OfferSend
import app.linkpoint.quest.xr.VrOfferLog
import app.linkpoint.quest.xr.FRIEND_MAX_ENTRIES
import app.linkpoint.quest.xr.FriendAnswerState
import app.linkpoint.quest.xr.FriendSend
import app.linkpoint.quest.xr.VrFriendLog
import app.linkpoint.quest.xr.CALLING_CARD_FOLDER_TYPE
import app.linkpoint.quest.xr.VrInventory
import app.linkpoint.quest.xr.INVENTORY_PANEL_VISIBLE_ENTRIES
import app.linkpoint.quest.xr.InventoryDelete
import app.linkpoint.quest.xr.InventoryDeleteTap
import app.linkpoint.quest.xr.InventoryMove
import app.linkpoint.quest.xr.InventoryMoveTap
import app.linkpoint.quest.xr.MOVE_FOLDER_PICKER_VISIBLE_ROWS
import app.linkpoint.quest.xr.MoveFolderHit
import app.linkpoint.quest.xr.MoveFolderPanelLayout
import app.linkpoint.quest.xr.MoveFolderPanelState
import app.linkpoint.quest.xr.moveFolderPageCount
import app.linkpoint.quest.xr.moveFolderPageRows
import app.linkpoint.quest.xr.moveFolders
import app.linkpoint.quest.xr.renderMoveFolderPanelPixels
import app.linkpoint.quest.xr.InventoryEntry
import app.linkpoint.quest.xr.InventoryPanelHit
import app.linkpoint.quest.xr.InventoryPanelLayout
import app.linkpoint.quest.xr.InventoryPanelState
import app.linkpoint.quest.xr.DEFAULT_ATTACHMENT_POINT
import app.linkpoint.quest.xr.ATTACHMENT_PICKER_VISIBLE_POINTS
import app.linkpoint.quest.xr.AttachmentPickerHit
import app.linkpoint.quest.xr.AttachmentPickerLayout
import app.linkpoint.quest.xr.AttachmentPickerPanelState
import app.linkpoint.quest.xr.attachmentPointDisplayName
import app.linkpoint.quest.xr.attachmentPointPageCount
import app.linkpoint.quest.xr.attachmentPointPageRows
import app.linkpoint.quest.xr.attachmentPointRows
import app.linkpoint.quest.xr.renderAttachmentPickerPixels
import app.linkpoint.quest.xr.VrWear
import app.linkpoint.quest.xr.VrWearables
import app.linkpoint.quest.xr.COF_FOLDER_TYPE
import app.linkpoint.quest.xr.LINK_ASSET_TYPE
import app.linkpoint.quest.xr.ATTACHMENT_INV_TYPE
import app.linkpoint.quest.xr.VrOutfit
import app.linkpoint.quest.xr.WearKind
import app.linkpoint.quest.xr.wearDisplayName
import app.linkpoint.quest.xr.wearKindOf
import app.linkpoint.quest.xr.wearableTypeCodeOf
import app.linkpoint.quest.xr.folderTitle
import app.linkpoint.quest.xr.listedEntries
import app.linkpoint.quest.xr.renderInventoryPanelPixels
import app.linkpoint.quest.xr.OFFER_PANEL_VISIBLE_OFFERS
import app.linkpoint.quest.xr.OfferDetailHit
import app.linkpoint.quest.xr.OfferDetailLayout
import app.linkpoint.quest.xr.OfferPanelHit
import app.linkpoint.quest.xr.OfferPanelLayout
import app.linkpoint.quest.xr.OfferPanelMode
import app.linkpoint.quest.xr.OfferPanelState
import app.linkpoint.quest.xr.listedOffers
import app.linkpoint.quest.xr.renderOfferPanelPixels
import app.linkpoint.quest.xr.TELEPORT_COORD_MAX_XY
import app.linkpoint.quest.xr.TELEPORT_COORD_MAX_Z
import app.linkpoint.quest.xr.TeleportDestination
import app.linkpoint.quest.xr.TeleportField
import app.linkpoint.quest.xr.TeleportForm
import app.linkpoint.quest.xr.TeleportPanelItem
import app.linkpoint.quest.xr.TeleportPanelLayout
import app.linkpoint.quest.xr.TeleportPanelState
import app.linkpoint.quest.xr.isCrossRegion
import app.linkpoint.quest.xr.parseTeleportFinish
import app.linkpoint.quest.xr.regionHandleFor
import app.linkpoint.quest.xr.renderTeleportPanelPixels
import app.linkpoint.quest.xr.LANDMARKS_FOLDER_TYPE
import app.linkpoint.quest.xr.LANDMARK_ASSET_TYPE
import app.linkpoint.quest.xr.LANDMARK_PICKER_VISIBLE_ROWS
import app.linkpoint.quest.xr.ANIMATIONS_FOLDER_TYPE
import app.linkpoint.quest.xr.ANIMATION_ASSET_TYPE
import app.linkpoint.quest.xr.AnimationEntry
import app.linkpoint.quest.xr.animationEntryOf
import app.linkpoint.quest.xr.animations
import app.linkpoint.quest.xr.GESTURES_FOLDER_TYPE
import app.linkpoint.quest.xr.GESTURE_ASSET_TYPE
import app.linkpoint.quest.xr.GestureEntry
import app.linkpoint.quest.xr.gestureEntryOf
import app.linkpoint.quest.xr.gestures
import app.linkpoint.quest.xr.MUTE_TYPE_OBJECT
import app.linkpoint.quest.xr.MuteListFetch
import app.linkpoint.quest.xr.VrMute
import app.linkpoint.quest.xr.MUTE_LIST_PANEL_VISIBLE_ROWS
import app.linkpoint.quest.xr.MuteListDetailHit
import app.linkpoint.quest.xr.MuteListDetailLayout
import app.linkpoint.quest.xr.MuteListPanelHit
import app.linkpoint.quest.xr.MuteListPanelLayout
import app.linkpoint.quest.xr.MuteListPanelMode
import app.linkpoint.quest.xr.MuteListPanelState
import app.linkpoint.quest.xr.MutedObjectRow
import app.linkpoint.quest.xr.listedMuteRows
import app.linkpoint.quest.xr.renderMuteListPanelPixels
import app.linkpoint.quest.xr.FRIEND_LIST_PANEL_VISIBLE_ROWS
import app.linkpoint.quest.xr.FriendEntry
import app.linkpoint.quest.xr.FriendListPanelHit
import app.linkpoint.quest.xr.FriendListPanelLayout
import app.linkpoint.quest.xr.FriendListPanelState
import app.linkpoint.quest.xr.VrFriends
import app.linkpoint.quest.xr.renderFriendListPanelPixels
import app.linkpoint.quest.xr.LandmarkEntry
import app.linkpoint.quest.xr.LandmarkHit
import app.linkpoint.quest.xr.SitPanelHit
import app.linkpoint.quest.xr.SitPanelLayout
import app.linkpoint.quest.xr.SitPanelState
import app.linkpoint.quest.xr.SitPose
import app.linkpoint.quest.xr.VrSitState
import app.linkpoint.quest.xr.renderSitPanelPixels
import app.linkpoint.quest.xr.LandmarkPanelLayout
import app.linkpoint.quest.xr.LandmarkPanelState
import app.linkpoint.quest.xr.landmarkPageCount
import app.linkpoint.quest.xr.landmarkPageRows
import app.linkpoint.quest.xr.landmarks
import app.linkpoint.quest.xr.renderLandmarkPanelPixels
import app.linkpoint.quest.xr.RigPlacement
import app.linkpoint.quest.xr.placeCaptureIndicatorPlan
import app.linkpoint.quest.xr.placeHeadPose
import app.linkpoint.quest.xr.placeLaserInRegion
import app.linkpoint.quest.xr.placePointInRegion
import app.linkpoint.quest.xr.placeRotationInRegion
import app.linkpoint.quest.xr.OBJECT_TOUCH_MAX_DISTANCE_M
import app.linkpoint.quest.xr.OBJECT_HIGHLIGHT_MARGIN_M
import app.linkpoint.quest.xr.OBJECT_HIGHLIGHT_THICKNESS_M
import app.linkpoint.quest.xr.ObjectHighlightPlan
import app.linkpoint.quest.xr.highlightEdgesFor
import app.linkpoint.quest.xr.planObjectHighlight
import app.linkpoint.quest.xr.ObjectDrag
import app.linkpoint.quest.xr.ObjectDragEvent
import app.linkpoint.quest.xr.ObjectDragState
import app.linkpoint.quest.xr.ObjectTouchHit
import app.linkpoint.quest.xr.ObjectTouchRay
import app.linkpoint.quest.xr.applyTextureTransform
import app.linkpoint.quest.xr.boxFaceIndexForAxis
import app.linkpoint.quest.xr.boxFaceUv
import app.linkpoint.quest.xr.isObjectTouchCandidate
import app.linkpoint.quest.xr.objectTouchLaser
import app.linkpoint.quest.xr.pickObjectTouch
import app.linkpoint.quest.xr.rayObjectHit
import app.linkpoint.quest.xr.rayPlaneHit
import app.linkpoint.quest.xr.regionTouchRay
import app.linkpoint.quest.xr.FRIEND_PANEL_VISIBLE_FRIENDS
import app.linkpoint.quest.xr.FriendDetailHit
import app.linkpoint.quest.xr.FriendDetailLayout
import app.linkpoint.quest.xr.FriendPanelHit
import app.linkpoint.quest.xr.FriendPanelLayout
import app.linkpoint.quest.xr.FriendPanelMode
import app.linkpoint.quest.xr.FriendPanelState
import app.linkpoint.quest.xr.listedFriends
import app.linkpoint.quest.xr.renderFriendPanelPixels
import app.linkpoint.quest.xr.GROUP_FALLBACK_NAME
import app.linkpoint.quest.xr.GROUP_MAX_LINES_PER_SESSION
import app.linkpoint.quest.xr.GROUP_PANEL_VISIBLE_LINES
import app.linkpoint.quest.xr.GROUP_PANEL_VISIBLE_SESSIONS
import app.linkpoint.quest.xr.GroupPanelHit
import app.linkpoint.quest.xr.GroupPanelLayout
import app.linkpoint.quest.xr.GroupPanelMode
import app.linkpoint.quest.xr.GroupPanelState
import app.linkpoint.quest.xr.GroupSend
import app.linkpoint.quest.xr.GroupSession
import app.linkpoint.quest.xr.VrGroupLog
import app.linkpoint.quest.xr.listedSessions
import app.linkpoint.quest.xr.listedThreads
import app.linkpoint.quest.xr.renderGroupPanelPixels
import app.linkpoint.quest.xr.renderImPanelPixels
import app.linkpoint.quest.xr.ChatPanelItem
import app.linkpoint.quest.xr.ChatPanelLayout
import app.linkpoint.quest.xr.ChatPanelState
import app.linkpoint.quest.xr.ChatPanelToggle
import app.linkpoint.quest.xr.ChatSend
import app.linkpoint.quest.xr.VrChatLog
import app.linkpoint.quest.xr.panelLines
import app.linkpoint.quest.xr.renderChatPanelPixels
import app.linkpoint.quest.xr.SCRIPT_DIALOG_BUTTON_MESSAGE_LINES
import app.linkpoint.quest.xr.SCRIPT_DIALOG_MAX_BUTTONS
import app.linkpoint.quest.xr.SCRIPT_DIALOG_MAX_QUEUED
import app.linkpoint.quest.xr.SCRIPT_DIALOG_TEXT_MESSAGE_LINES
import app.linkpoint.quest.xr.SCRIPT_QUESTION_MAX_QUEUED
import app.linkpoint.quest.xr.SCRIPT_QUESTION_PERMISSION_LINES
import app.linkpoint.quest.xr.ScriptDialogPanelHit
import app.linkpoint.quest.xr.ScriptDialogPanelLayout
import app.linkpoint.quest.xr.ScriptDialogPanelState
import app.linkpoint.quest.xr.ScriptQuestionPanelHit
import app.linkpoint.quest.xr.ScriptQuestionPanelLayout
import app.linkpoint.quest.xr.ScriptQuestionPanelState
import app.linkpoint.quest.xr.VrScriptDialogs
import app.linkpoint.quest.xr.VrScriptQuestions
import app.linkpoint.quest.xr.dialogTextToSend
import app.linkpoint.quest.xr.renderScriptDialogPanelPixels
import app.linkpoint.quest.xr.renderScriptQuestionPanelPixels
import app.linkpoint.quest.xr.wrapDialogMessage
import app.linkpoint.quest.xr.CoarseNearby
import app.linkpoint.quest.xr.CoarseYou
import app.linkpoint.quest.xr.RADAR_LIST_ROWS
import app.linkpoint.quest.xr.RADAR_MAX_DOTS
import app.linkpoint.quest.xr.RADAR_RANGE_M
import app.linkpoint.quest.xr.RadarPanelHit
import app.linkpoint.quest.xr.RadarPanelLayout
import app.linkpoint.quest.xr.RadarPanelState
import app.linkpoint.quest.xr.RadarPanelToggle
import app.linkpoint.quest.xr.RadarPlot
import app.linkpoint.quest.xr.RadarRangeMode
import app.linkpoint.quest.xr.coarseRadarPlotFor
import app.linkpoint.quest.xr.coarseNearbyFor
import app.linkpoint.quest.xr.radarPlotFor
import app.linkpoint.quest.xr.radarRowsFor
import app.linkpoint.quest.xr.renderRadarPanelPixels
import app.linkpoint.quest.xr.PANEL_LASER_MAX_LENGTH_M
import app.linkpoint.quest.xr.panelRayHit
import app.linkpoint.quest.xr.placePanelInFrontOfHead
import app.linkpoint.quest.xr.planPanelLaser
import app.linkpoint.quest.xr.XrFrameQuadLayer
import app.linkpoint.quest.xr.XrQuadBridge
import app.linkpoint.quest.xr.XrQuadCallFacts
import app.linkpoint.quest.xr.XrQuadFacts
import app.linkpoint.quest.xr.XrQuadKind
import app.linkpoint.quest.xr.parseNativeQuad
import app.linkpoint.quest.xr.parseNativeQuadCall
import app.linkpoint.quest.xr.placePanelInFrontOfHead
import app.linkpoint.quest.xr.ZeroCopyImageIndices
import app.linkpoint.quest.xr.parseNativeFilamentEngine
import app.linkpoint.quest.xr.parseNativeFilamentEngineCall
import app.linkpoint.quest.xr.parseNativeFilamentEngineSwapchain
import app.linkpoint.quest.xr.parseNativeFilamentPlatform
import app.linkpoint.quest.xr.parseNativeFilamentPlatformCall
import app.linkpoint.quest.xr.parseNativeAttach
import app.linkpoint.quest.xr.parseNativeProbe
import app.linkpoint.quest.xr.parseNativeSessionCall
import app.linkpoint.quest.xr.parseNativeSwapchainCall
import app.linkpoint.quest.xr.parseNativeSwapchains
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.runBlocking
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * M1 verification harness for linkpoint-quest. JVM only, no Android
 * imports: it compiles the pure-Kotlin sources (vendored seam +
 * probe + session + login contract) and checks the contracts the M1
 * skeleton promises. Run via `hidden_files/verify.sh` in the goal
 * workspace. Exits 0 only when every check passes.
 *
 * Usage: ProbeHarnessKt <seed-dir>
 */
private var passed = 0
private var failed = 0
private val failures = mutableListOf<String>()

private fun check(name: String, block: () -> Boolean) {
    try {
        if (block()) {
            passed++
            println("PASS $name")
        } else {
            failed++
            failures += name
            println("FAIL $name")
        }
    } catch (t: Throwable) {
        failed++
        failures += "$name (threw ${t::class.simpleName}: ${t.message})"
        println("FAIL $name (threw ${t::class.simpleName}: ${t.message})")
    }
}

private fun approx(a: Double, b: Double, eps: Double = 1e-9) = abs(a - b) <= eps

private fun approxVec(a: DoubleArray, b: DoubleArray, eps: Double = 1e-9): Boolean {
    if (a.size != b.size) return false
    return a.indices.all { approx(a[it], b[it], eps) }
}

private fun approxF(a: FloatArray, b: FloatArray, eps: Float = 1e-3f): Boolean {
    if (a.size != b.size) return false
    return a.indices.all { abs(a[it] - b[it]) <= eps }
}

/** git blob id: sha1("blob <len>\0" + bytes). */
private fun gitBlobSha(bytes: ByteArray): String {
    val md = MessageDigest.getInstance("SHA-1")
    md.update("blob ${bytes.size}\u0000".toByteArray(Charsets.UTF_8))
    md.update(bytes)
    return md.digest().joinToString("") { "%02x".format(it) }
}

fun main(args: Array<String>) {
    val seed = File(if (args.isNotEmpty()) args[0] else ".")

    // --- 1. Vendored seam files are byte-identical to the pinned trunk blobs.
    check("seam XrCameraRig blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/xr/XrCameraRig.kt").readBytes()
        gitBlobSha(bytes) == "26a37a0aba4e618f3cc382d4d1ffcb2e9cf6e7c4"
    }
    check("seam XrSession blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/xr/XrSession.kt").readBytes()
        gitBlobSha(bytes) == "b8010b1ca4f4eca57c47635c830f6eabccec4f97"
    }

    // --- 2. Eye-tracking hardware table (docs/EYE-TRACKING.md).
    check("hardware Quest Pro") { hasEyeTrackingHardware("Quest Pro") }
    check("hardware quest pro lowercase") { hasEyeTrackingHardware("quest pro") }
    check("hardware Quest 3 absent") { !hasEyeTrackingHardware("Quest 3") }
    check("hardware Quest 3S absent") { !hasEyeTrackingHardware("Quest 3S") }
    check("hardware Quest 2 absent") { !hasEyeTrackingHardware("Quest 2") }
    check("hardware Quest 1 absent") { !hasEyeTrackingHardware("Quest 1") }
    check("hardware unknown absent") { !hasEyeTrackingHardware("Unknown Headset") }
    check("hardware blank absent") { !hasEyeTrackingHardware("") }

    // --- 3. Capability decision table: the three states stay distinct.
    check("capability present") {
        val (cap, detail) = resolveEyeTracking("Quest Pro", true, true, true)
        cap == EyeTrackingCapability.PRESENT && "XR_EXT_eye_gaze_interaction" in detail
    }
    check("capability absent hardware") {
        val (cap, detail) = resolveEyeTracking("Quest 3", true, true, true)
        cap == EyeTrackingCapability.ABSENT && "no eye-tracking cameras" in detail
    }
    check("capability absent extension") {
        val (cap, detail) = resolveEyeTracking("Quest Pro", true, false, true)
        cap == EyeTrackingCapability.ABSENT && "not enumerated" in detail
    }
    check("capability permission denied distinct") {
        val (cap, detail) = resolveEyeTracking("Quest Pro", true, true, false)
        cap == EyeTrackingCapability.PERMISSION_DENIED && "permission is off" in detail
    }
    check("capability permission denied beats unknown extension") {
        // Permission known-refused is PERMISSION_DENIED even if the
        // extension fact is unknown — the states are not conflated.
        val (cap, _) = resolveEyeTracking("Quest Pro", true, null, false)
        cap == EyeTrackingCapability.PERMISSION_DENIED
    }
    check("capability probe did not run") {
        val (cap, detail) = resolveEyeTracking("Quest Pro", false, null, null)
        cap == EyeTrackingCapability.ABSENT && "did not run" in detail
    }
    check("capability incomplete loader") {
        val (cap, detail) = resolveEyeTracking("Quest Pro", true, null, null)
        cap == EyeTrackingCapability.ABSENT && "not linked yet" in detail
    }
    check("capability unknown model") {
        val (cap, detail) = resolveEyeTracking("", true, true, true)
        cap == EyeTrackingCapability.ABSENT && "unknown" in detail.lowercase()
    }

    // --- 4. Report assembly.
    check("report quest 3 head-gaze") {
        val report = buildReport("Quest 3", "Meta", XrProbeResult.Present("Meta XR"), null, null)
        report.headsetModel == "Quest 3" && report.eyeTracking == EyeTrackingCapability.ABSENT &&
            "head-gaze" in report.eyeTrackingDetail
    }
    check("report blank model shows dash") {
        val report = buildReport("", "", XrProbeResult.Absent("No XR runtime found on this device", null), null, null)
        report.headsetModel == "—" && report.manufacturer == "—"
    }

    // --- 5. Trunk probe honesty: no runtime, no invented result code.
    check("no-runtime probe honest") {
        val result = NoRuntimeXrProbe.probe()
        result is XrProbeResult.Absent && result.xrResult == null &&
            "No XR runtime found" in result.reason
    }

    // --- 6. Trunk session graph: legal edges + illegal calls throw.
    check("session legal path") {
        val c = XrSessionController(XrRuntimeProbe { XrProbeResult.Present("Test Runtime") })
        c.state == XrSessionState.IDLE &&
            run { c.probeRuntime(); c.state == XrSessionState.READY && c.runtimeName == "Test Runtime" } &&
            run { c.beginSession(); c.state == XrSessionState.SESSION_RUNNING } &&
            run { c.endSession(); c.state == XrSessionState.SESSION_STOPPED } &&
            run { c.reset(); c.state == XrSessionState.IDLE && c.runtimeName == null }
    }
    check("session no-runtime path") {
        val c = XrSessionController(NoRuntimeXrProbe)
        c.probeRuntime()
        c.state == XrSessionState.NO_RUNTIME && c.runtimeName == null &&
            run { c.reset(); c.state == XrSessionState.IDLE }
    }
    check("session throwing probe latches ERROR") {
        val boom = RuntimeException("loader exploded")
        val c = XrSessionController(XrRuntimeProbe { throw boom })
        c.probeRuntime()
        c.state == XrSessionState.ERROR && c.lastError === boom &&
            run { c.reset(); c.state == XrSessionState.IDLE && c.lastError == null }
    }
    check("session beginSession from IDLE throws") {
        val c = XrSessionController(NoRuntimeXrProbe)
        try {
            c.beginSession(); false
        } catch (e: IllegalStateException) { true }
    }
    check("session probeRuntime from READY throws") {
        val c = XrSessionController(XrRuntimeProbe { XrProbeResult.Present("T") })
        c.probeRuntime()
        try {
            c.probeRuntime(); false
        } catch (e: IllegalStateException) { true }
    }
    check("session reset from IDLE throws") {
        val c = XrSessionController(NoRuntimeXrProbe)
        try {
            c.reset(); false
        } catch (e: IllegalStateException) { true }
    }
    check("session endSession from READY throws") {
        val c = XrSessionController(XrRuntimeProbe { XrProbeResult.Present("T") })
        c.probeRuntime()
        try {
            c.endSession(); false
        } catch (e: IllegalStateException) { true }
    }

    // --- 7. Quest session: one native probe call, shared result.
    check("quest session probes runtime once") {
        var calls = 0
        val runtimeProbe = XrRuntimeProbe {
            calls++
            XrProbeResult.Present("Meta XR")
        }
        val questProbe = QuestProbe { runtime ->
            buildReport("Quest Pro", "Meta", runtime, true, true)
        }
        val session = QuestVrSession(runtimeProbe, questProbe)
        session.probeRuntime()
        calls == 1 && session.state == XrSessionState.READY &&
            session.runtimeName == "Meta XR" &&
            session.report?.eyeTracking == EyeTrackingCapability.PRESENT &&
            run {
                session.beginSession()
                session.endSession()
                session.reset()
                session.state == XrSessionState.IDLE && session.report == null
            }
    }
    check("quest session no-runtime report") {
        val questProbe = QuestProbe { runtime ->
            buildReport("Quest 3", "Meta", runtime, null, null)
        }
        val session = QuestVrSession(NoRuntimeXrProbe, questProbe)
        session.probeRuntime()
        session.state == XrSessionState.NO_RUNTIME &&
            session.report?.eyeTracking == EyeTrackingCapability.ABSENT &&
            session.report?.eyeTrackingDetail?.contains("no eye-tracking cameras") == true
    }
    check("quest session no-runtime report on Quest Pro says probe did not run") {
        val questProbe = QuestProbe { runtime ->
            buildReport("Quest Pro", "Meta", runtime, null, null)
        }
        val session = QuestVrSession(NoRuntimeXrProbe, questProbe)
        session.probeRuntime()
        session.state == XrSessionState.NO_RUNTIME &&
            session.report?.eyeTracking == EyeTrackingCapability.ABSENT &&
            session.report?.eyeTrackingDetail?.contains("did not run") == true
    }
    check("quest session throwing probe has no report") {
        val session = QuestVrSession(
            XrRuntimeProbe { throw RuntimeException("boom") },
            QuestProbe { runtime -> buildReport("Quest Pro", "Meta", runtime, true, true) },
        )
        session.probeRuntime()
        session.state == XrSessionState.ERROR && session.report == null &&
            session.lastError?.message == "boom"
    }

    // --- 7b. Native session attach: wire format, mapping, trunk ordering.
    val attachedFacts = XrSessionAttachFacts(
        XrSessionAttachKind.ATTACHED, "Meta XR", "Quest 3", "", 0, null, "PRIMARY_STEREO",
    )
    check("attach parse attached") {
        val f = parseNativeAttach(arrayOf("ATTACHED", "Meta XR", "Quest 3", "", "0", "", "PRIMARY_STEREO", "1", "1", "0", "1", "1", "0", "1", "1"))
        f.kind == XrSessionAttachKind.ATTACHED && f.runtimeName == "Meta XR" &&
            f.systemName == "Quest 3" && f.reason == "" && f.xrResult == 0 &&
            f.vkResult == null && f.viewConfig == "PRIMARY_STEREO" &&
            f.eyeGazeEnabled == true && f.handTrackingEnabled == true &&
            f.bodyTrackingEnabled == false && f.eyeGazeSupported == true &&
            f.handTrackingSupported == true && f.bodyTrackingSupported == false &&
            f.faceTrackingEnabled == true && f.faceTrackingSupported == true
    }
    check("attach parse absent keeps real code") {
        val f = parseNativeAttach(arrayOf("ABSENT", "", "", "xrCreateInstance failed", "-51", "", "", "", "", "", "", "", "", "", ""))
        f.kind == XrSessionAttachKind.ABSENT && f.xrResult == -51 &&
            f.vkResult == null && f.reason == "xrCreateInstance failed" &&
            f.eyeGazeEnabled == null && f.handTrackingSupported == null &&
            f.faceTrackingEnabled == null && f.faceTrackingSupported == null
    }
    check("attach parse error keeps vk code") {
        val f = parseNativeAttach(arrayOf("ERROR", "", "", "xrCreateVulkanDeviceKHR failed", "-1", "-3", "", "", "", "", "", "", "", "", ""))
        f.kind == XrSessionAttachKind.ERROR && f.xrResult == -1 && f.vkResult == -3
    }
    check("attach parse malformed degrades loader-missing") {
        val f = parseNativeAttach(arrayOf("ATTACHED", "Meta XR"))
        f.kind == XrSessionAttachKind.LOADER_MISSING && f.xrResult == null && f.vkResult == null
    }
    check("attach parse unknown kind is error") {
        val f = parseNativeAttach(arrayOf("BOGUS", "", "", "", "", "", "", "", "", "", "", "", "", "", ""))
        f.kind == XrSessionAttachKind.ERROR && "BOGUS" in f.reason
    }
    check("attach parse garbage code is null not invented") {
        val f = parseNativeAttach(arrayOf("ERROR", "", "", "boom", "not-a-number", "also-bad", "", "maybe", "yes", "", "", "", "", "", ""))
        f.xrResult == null && f.vkResult == null && f.kind == XrSessionAttachKind.ERROR &&
            f.eyeGazeEnabled == null && f.handTrackingEnabled == null &&
            f.faceTrackingEnabled == null
    }
    check("attach parse empty reason on error gets one") {
        val f = parseNativeAttach(arrayOf("ERROR", "", "", "", "", "", "", "", "", "", "", "", "", "", ""))
        f.reason.isNotEmpty()
    }
    check("attach parse old 7-field array degrades loader-missing") {
        // The wire grew 7 -> 13 fields with the M3 capture flags and
        // 13 -> 15 with the M5 face flags; an array from an older
        // native library is malformed, never trusted as a partial answer.
        val f = parseNativeAttach(arrayOf("ATTACHED", "Meta XR", "Quest 3", "", "0", "", "PRIMARY_STEREO"))
        f.kind == XrSessionAttachKind.LOADER_MISSING && f.runtimeName == null
    }
    check("attach parse old 13-field array degrades loader-missing") {
        // A pre-M5 native library sends 13 fields (no face flags) —
        // same rule as the 7-field array: malformed, never a partial answer.
        val f = parseNativeAttach(arrayOf("ATTACHED", "Meta XR", "Quest 3", "", "0", "", "PRIMARY_STEREO", "1", "1", "0", "1", "1", "0"))
        f.kind == XrSessionAttachKind.LOADER_MISSING && f.runtimeName == null
    }
    check("session call parse ok") {
        val f = parseNativeSessionCall(arrayOf("OK", "", "", ""))
        f.ok && f.reason == "" && f.xrResult == null && f.vkResult == null
    }
    check("session call parse error keeps codes") {
        val f = parseNativeSessionCall(arrayOf("ERROR", "xrBeginSession failed", "-2", ""))
        !f.ok && f.reason == "xrBeginSession failed" && f.xrResult == -2 && f.vkResult == null
    }
    check("session call parse malformed fails with reason") {
        val f = parseNativeSessionCall(arrayOf("OK"))
        !f.ok && f.reason.isNotEmpty()
    }
    check("session call parse unknown kind fails") {
        val f = parseNativeSessionCall(arrayOf("MAYBE", "", "", ""))
        !f.ok && "MAYBE" in f.reason
    }
    check("native session flags follow attach begin end detach") {
        val bridge = FakeSessionBridge(attachedFacts)
        val native = NativeXrSession(bridge)
        native.attach().kind == XrSessionAttachKind.ATTACHED && native.attached && !native.begun &&
            native.begin().ok && native.begun &&
            native.end().ok && !native.begun && native.attached &&
            native.detach().ok && !native.attached && !native.begun &&
            bridge.attachCalls == 1 && bridge.beginCalls == 1 &&
            bridge.endCalls == 1 && bridge.detachCalls == 1
    }
    check("native session failed attach clears flags") {
        val native = NativeXrSession(FakeSessionBridge(
            XrSessionAttachFacts(XrSessionAttachKind.ABSENT, null, null, "no runtime", -51, null, ""),
        ))
        native.attach().kind == XrSessionAttachKind.ABSENT && !native.attached && !native.begun
    }
    check("loader-missing session bridge") {
        val b = LoaderMissingXrSessionBridge
        b.attach().kind == XrSessionAttachKind.LOADER_MISSING && !b.begin().ok &&
            !b.end().ok && b.detach().ok
    }
    check("quest session attach requires READY") {
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest 3", "Meta", runtime, true, true) },
            NativeXrSession(FakeSessionBridge(attachedFacts)),
        )
        try {
            session.attachNativeSession(); false
        } catch (e: IllegalStateException) { true }
    }
    check("quest session begin without attach throws") {
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest 3", "Meta", runtime, true, true) },
            NativeXrSession(FakeSessionBridge(attachedFacts)),
        )
        session.probeRuntime()
        try {
            session.beginSession(); false
        } catch (e: IllegalStateException) {
            session.state == XrSessionState.READY
        }
    }
    check("quest session attach begin end detach flow") {
        val bridge = FakeSessionBridge(attachedFacts)
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest 3", "Meta", runtime, true, true) },
            NativeXrSession(bridge),
        )
        session.probeRuntime()
        session.attachNativeSession().kind == XrSessionAttachKind.ATTACHED &&
            session.nativeAttached && session.lastAttach?.viewConfig == "PRIMARY_STEREO" &&
            run {
                session.beginSession()
                session.state == XrSessionState.SESSION_RUNNING && session.nativeBegun
            } &&
            run {
                session.endSession()
                session.state == XrSessionState.SESSION_STOPPED &&
                    !session.nativeAttached && bridge.detachCalls == 1
            } &&
            run {
                session.reset()
                session.state == XrSessionState.IDLE && session.lastAttach == null &&
                    session.lastSessionCall == null
            }
    }
    check("quest session failed native begin stays READY") {
        val bridge = FakeSessionBridge(
            attachedFacts,
            beginFacts = XrSessionCallFacts(false, "xrBeginSession failed", -2, null),
        )
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest 3", "Meta", runtime, true, true) },
            NativeXrSession(bridge),
        )
        session.probeRuntime()
        session.attachNativeSession()
        try {
            session.beginSession(); false
        } catch (e: IllegalStateException) {
            session.state == XrSessionState.READY && session.nativeAttached &&
                session.lastSessionCall?.xrResult == -2
        }
    }
    check("quest session failed attach leaves READY and retries") {
        val bridge = FakeSessionBridge(
            XrSessionAttachFacts(XrSessionAttachKind.ERROR, null, null, "no vulkan", null, -3, ""),
        )
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest 3", "Meta", runtime, true, true) },
            NativeXrSession(bridge),
        )
        session.probeRuntime()
        val first = session.attachNativeSession()
        first.kind == XrSessionAttachKind.ERROR && session.state == XrSessionState.READY &&
            !session.nativeAttached && session.lastAttach?.vkResult == -3 &&
            run {
                bridge.attachFacts = attachedFacts
                session.attachNativeSession().kind == XrSessionAttachKind.ATTACHED &&
                    session.nativeAttached
            }
    }
    check("quest session unwired attach is loader-missing") {
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest 3", "Meta", runtime, true, true) },
        )
        session.probeRuntime()
        session.attachNativeSession().kind == XrSessionAttachKind.LOADER_MISSING &&
            !session.nativeAttached
    }

    // --- 8. XrCameraRig: T1 identity eye split, T2 90-degree yaw, projection.
    check("rig T1 identity eye split") {
        val q = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
        val head = doubleArrayOf(0.0, 0.0, 0.0)
        val left = XrCameraRig.eyeView(head, q, XrCameraRig.XrEye.LEFT)
        val right = XrCameraRig.eyeView(head, q, XrCameraRig.XrEye.RIGHT)
        approxVec(left.eye, doubleArrayOf(0.0, -0.032, 0.0)) &&
            approxVec(right.eye, doubleArrayOf(0.0, 0.032, 0.0)) &&
            approxVec(left.target, doubleArrayOf(1.0, -0.032, 0.0)) &&
            approxVec(right.target, doubleArrayOf(1.0, 0.032, 0.0)) &&
            approxVec(left.up, doubleArrayOf(0.0, 0.0, 1.0))
    }
    check("rig T1 IPD zero collapses eyes") {
        val q = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
        val head = doubleArrayOf(1.0, 2.0, 3.0)
        val left = XrCameraRig.eyeView(head, q, XrCameraRig.XrEye.LEFT, 0.0)
        val right = XrCameraRig.eyeView(head, q, XrCameraRig.XrEye.RIGHT, 0.0)
        approxVec(left.eye, head) && approxVec(right.eye, head)
    }
    check("rig T2 ninety-degree yaw") {
        val s = sqrt(2.0) / 2.0
        val q = doubleArrayOf(0.0, 0.0, s, s) // +90 deg about +Z
        val forward = XrCameraRig.rotateVector(q, doubleArrayOf(1.0, 0.0, 0.0))
        val left = XrCameraRig.eyeView(doubleArrayOf(0.0, 0.0, 0.0), q, XrCameraRig.XrEye.LEFT)
        approxVec(forward, doubleArrayOf(0.0, 1.0, 0.0)) &&
            approxVec(left.eye, doubleArrayOf(0.032, 0.0, 0.0))
    }
    check("rig default IPD fallback") {
        XrCameraRig.DEFAULT_IPD_METERS == 0.064
    }
    check("rig symmetric projection centre") {
        val m = XrCameraRig.symmetricProjection(PI / 2.0, 1.0, 0.1, 100.0)
        approx(m[0], 1.0) && approx(m[5], 1.0) && approx(m[14], -1.0) &&
            approxVec(XrCameraRig.project(m, 0.0, 0.0, -1.0), doubleArrayOf(0.0, 0.0, 80.1 / 99.9))
    }
    check("rig flat eye views agree") {
        val (a, b) = XrCameraRig.flatEyeViews(
            doubleArrayOf(1.0, 2.0, 3.0), doubleArrayOf(4.0, 5.0, 6.0), doubleArrayOf(0.0, 0.0, 1.0),
        )
        approxVec(a.eye, doubleArrayOf(1.0, 2.0, 3.0)) &&
            approxVec(b.target, doubleArrayOf(4.0, 5.0, 6.0))
    }
    check("rig rejects non-finite pose") {
        try {
            XrCameraRig.eyeView(
                doubleArrayOf(Double.NaN, 0.0, 0.0),
                doubleArrayOf(0.0, 0.0, 0.0, 1.0),
                XrCameraRig.XrEye.LEFT,
            )
            false
        } catch (e: IllegalArgumentException) { true }
    }

    // --- 9. Login contract: NotLinked honesty, validation, password never in results.
    check("login not-linked") {
        val req = QuestLoginRequest("agni", "Test Resident", "s3cret-pw-123", "last", true, true)
        NotLinkedCoreLogin.login(req) == CoreLoginResult.NotLinked
    }
    check("login validation blank name") {
        validateLoginRequest(QuestLoginRequest("agni", "  ", "pw", "last", true, true)) != null
    }
    check("login validation empty password") {
        validateLoginRequest(QuestLoginRequest("agni", "Test Resident", "", "last", true, true)) != null
    }
    check("login validation tos required") {
        validateLoginRequest(QuestLoginRequest("agni", "Test Resident", "pw", "last", false, true))
            ?.contains("Terms of Service") == true
    }
    check("login validation critical required") {
        validateLoginRequest(QuestLoginRequest("agni", "Test Resident", "pw", "last", true, false))
            ?.contains("critical") == true
    }
    check("login validation valid passes") {
        validateLoginRequest(QuestLoginRequest("agni", "Test Resident", "pw", "last", true, true)) == null
    }
    check("login password never in results") {
        val password = "s3cret-pw-123"
        val req = QuestLoginRequest("agni", "Test Resident", password, "last", true, true)
        val results: List<CoreLoginResult> = listOf(
            NotLinkedCoreLogin.login(req),
            CoreLoginResult.LoggedIn("Test Resident", "agent-1"),
            CoreLoginResult.Refused("bad_credentials", "The name or password is incorrect.", false),
            CoreLoginResult.Failed("transport down"),
        )
        val fakeLogin = CoreLogin { CoreLoginResult.LoggedIn("Test Resident", "agent-1") }
        results.none { password in it.toString() } && password !in fakeLogin.login(req).toString()
    }

    // --- 10. M1 core-login binding: vendored trunk login files + TrunkCoreLogin over a fake transport.
    check("login vendored ViewerIdentity blob sha") {
        gitBlobSha(File(seed, "app/src/main/kotlin/app/linkpoint/core/ViewerIdentity.kt").readBytes()) ==
            "051836206cc913c776c92a7ba587a36d45517e06"
    }
    check("login vendored Login blob sha") {
        gitBlobSha(File(seed, "app/src/main/kotlin/app/linkpoint/core/login/Login.kt").readBytes()) ==
            "f67e80a9fb31fd93127107239c43232bd55149b7"
    }
    check("login vendored XmlRpc blob sha") {
        gitBlobSha(File(seed, "app/src/main/kotlin/app/linkpoint/core/login/XmlRpc.kt").readBytes()) ==
            "551cc90597eecde8b3994de32e268116a4f06a32"
    }
    check("login vendored Http blob sha") {
        gitBlobSha(File(seed, "app/src/main/kotlin/app/linkpoint/core/net/Http.kt").readBytes()) ==
            "1104f5703c909e42c16ec937ec4814e5867d17f3"
    }
    check("login vendored Models blob sha") {
        gitBlobSha(File(seed, "app/src/main/kotlin/app/linkpoint/core/model/Models.kt").readBytes()) ==
            "c11d76ecbfc150eb44932aa8506a227955d1287f"
    }
    check("build version in sync") {
        QuestBuildInfo.VERSION_NAME == "0.1.0-M1" &&
            File(seed, "app/build.gradle.kts").readText().contains("versionName = \"0.1.0-M1\"")
    }
    check("login success maps to LoggedIn") {
        val http = FakeHttp(HttpResponse(200, SUCCESS_XML.toByteArray(Charsets.UTF_8)))
        var savedHash: String? = null
        val binding = TrunkCoreLogin(http, "device-1", "0.1.0-M1", { "" }, { savedHash = it })
        val result = binding.login(QuestLoginRequest("agni", "Test Resident", "pw-9", "last", true, true))
        result == CoreLoginResult.LoggedIn(
            "Test Resident",
            "11111111-1111-1111-1111-111111111111",
            LoginRegionFacts("127.0.0.1", 9000, 12345, "http://127.0.0.1:9000/seed", "22222222-2222-2222-2222-222222222222"),
            inventoryRootId = "44444444-4444-4444-4444-444444444444",
            inventorySkeleton = listOf(
                InventoryFolder(UUID.fromString("55555555-5555-5555-5555-555555555555"), UUID.fromString("44444444-4444-4444-4444-444444444444"), "Calling Cards", 2, 1),
                InventoryFolder(UUID.fromString("66666666-6666-6666-6666-666666666666"), UUID.fromString("44444444-4444-4444-4444-444444444444"), "Trash", 14, 1),
                InventoryFolder(UUID.fromString("13131313-1313-1313-1313-131313131313"), UUID.fromString("44444444-4444-4444-4444-444444444444"), "Current Outfit", 46, 1),
            ),
            // The buddy list rides the same reply (M6 step 39):
            // one buddy, rights given 1, rights has 0.
            buddies = listOf(Buddy("33333333-3333-3333-3333-333333333333", 1, 0)),
        ) &&
            http.lastUrl == "https://login.agni.lindenlab.com/cgi-bin/login.cgi" &&
            savedHash == "mfa-hash-abc" &&
            http.lastBody?.contains("<name>version</name><value><string>0.1.0-M1</string></value>") == true
    }
    check("login tos and critical map from real checkboxes") {
        val http = FakeHttp(HttpResponse(200, SUCCESS_XML.toByteArray(Charsets.UTF_8)))
        val binding = TrunkCoreLogin(http, "device-1", "0.1.0-M1")
        binding.login(QuestLoginRequest("agni", "Test Resident", "pw-9", "last", true, true))
        val agreed = http.lastBody ?: ""
        val agreedOk = "<name>agree_to_tos</name><value><boolean>1</boolean></value>" in agreed &&
            "<name>read_critical</name><value><boolean>1</boolean></value>" in agreed
        binding.login(QuestLoginRequest("agni", "Test Resident", "pw-9", "last", false, false))
        val refused = http.lastBody ?: ""
        agreedOk &&
            "<name>agree_to_tos</name><value><boolean>0</boolean></value>" in refused &&
            "<name>read_critical</name><value><boolean>0</boolean></value>" in refused
    }
    check("login unknown grid falls back to Agni") {
        val http = FakeHttp(HttpResponse(200, SUCCESS_XML.toByteArray(Charsets.UTF_8)))
        val binding = TrunkCoreLogin(http, "device-1", "0.1.0-M1")
        binding.login(QuestLoginRequest("nope", "Test Resident", "pw-9", "last", true, true))
        http.lastUrl == "https://login.agni.lindenlab.com/cgi-bin/login.cgi"
    }
    check("login mfa challenge maps to Refused mfa_required") {
        val http = FakeHttp(HttpResponse(200, MFA_XML.toByteArray(Charsets.UTF_8)))
        val binding = TrunkCoreLogin(http, "device-1", "0.1.0-M1")
        val result = binding.login(QuestLoginRequest("agni", "Test Resident", "pw-9", "last", true, true))
        result is CoreLoginResult.Refused && result.code == "mfa_required" && result.mfaRequired
    }
    check("login bad credentials maps to Refused") {
        val http = FakeHttp(HttpResponse(200, BAD_CREDS_XML.toByteArray(Charsets.UTF_8)))
        val binding = TrunkCoreLogin(http, "device-1", "0.1.0-M1")
        val result = binding.login(QuestLoginRequest("agni", "Test Resident", "pw-9", "last", true, true))
        result is CoreLoginResult.Refused && result.code == "bad_credentials" && !result.mfaRequired
    }
    check("login stored mfa hash is sent") {
        val http = FakeHttp(HttpResponse(200, SUCCESS_XML.toByteArray(Charsets.UTF_8)))
        val binding = TrunkCoreLogin(http, "device-1", "0.1.0-M1", { "stored-hash" }, {})
        binding.login(QuestLoginRequest("agni", "Test Resident", "pw-9", "last", true, true, "123456"))
        (http.lastBody ?: "").contains("<name>mfa_hash</name><value><string>stored-hash</string></value>") &&
            (http.lastBody ?: "").contains("<name>token</name><value><string>123456</string></value>")
    }
    check("login http 500 maps to Failed") {
        val http = FakeHttp(HttpResponse(500, "boom".toByteArray(Charsets.UTF_8)))
        val binding = TrunkCoreLogin(http, "device-1", "0.1.0-M1")
        val result = binding.login(QuestLoginRequest("agni", "Test Resident", "pw-9", "last", true, true))
        result is CoreLoginResult.Failed && "HTTP 500" in result.message
    }
    check("login garbage xml maps to Failed") {
        val http = FakeHttp(HttpResponse(200, "not xml at all".toByteArray(Charsets.UTF_8)))
        val binding = TrunkCoreLogin(http, "device-1", "0.1.0-M1")
        binding.login(QuestLoginRequest("agni", "Test Resident", "pw-9", "last", true, true)) is CoreLoginResult.Failed
    }
    check("login binding never leaks the password") {
        val password = "s3cret-pw-123"
        val http = FakeHttp(HttpResponse(200, SUCCESS_XML.toByteArray(Charsets.UTF_8)))
        val binding = TrunkCoreLogin(http, "device-1", "0.1.0-M1")
        val ok = binding.login(QuestLoginRequest("agni", "Test Resident", password, "last", true, true))
        val bad = FakeHttp(HttpResponse(200, BAD_CREDS_XML.toByteArray(Charsets.UTF_8)))
        val refused = TrunkCoreLogin(bad, "device-1", "0.1.0-M1")
            .login(QuestLoginRequest("agni", "Test Resident", password, "last", true, true))
        // The request body carries only the $1$-md5 hash, never the cleartext password.
        password !in ok.toString() && password !in refused.toString() &&
            password !in (http.lastBody ?: "") && password !in (bad.lastBody ?: "")
    }

    // --- 11. M1 native OpenXR loader probe: JNI wire parsing + NativeXrProbe mapping.
    check("loader permission constant") {
        EYE_TRACKING_PERMISSION == "com.oculus.permission.EYE_TRACKING"
    }
    check("loader gaze extension constant") {
        EYE_GAZE_EXTENSION == "XR_EXT_eye_gaze_interaction"
    }
    check("loader parse present with gaze") {
        val facts = parseNativeProbe(arrayOf("PRESENT", "Meta XR", "Quest Pro", "XR_EXT_eye_gaze_interaction,XR_KHR_vulkan_enable2", "1", "", "0"))
        facts.kind == XrLoaderKind.PRESENT && facts.runtimeName == "Meta XR" &&
            facts.systemName == "Quest Pro" && facts.extensionsKnown &&
            EYE_GAZE_EXTENSION in facts.extensions && facts.xrResult == 0
    }
    check("loader parse present without gaze") {
        val facts = parseNativeProbe(arrayOf("PRESENT", "Meta XR", "Quest 3", "XR_KHR_vulkan_enable2", "1", "", "0"))
        facts.kind == XrLoaderKind.PRESENT && facts.extensionsKnown &&
            EYE_GAZE_EXTENSION !in facts.extensions
    }
    check("loader parse absent keeps real code") {
        val facts = parseNativeProbe(arrayOf("ABSENT", "", "", "", "0", "xrCreateInstance failed", "-51"))
        facts.kind == XrLoaderKind.ABSENT && facts.xrResult == -51 &&
            !facts.extensionsKnown && facts.reason == "xrCreateInstance failed"
    }
    check("loader parse loader-missing") {
        val facts = parseNativeProbe(arrayOf("LOADER_MISSING", "", "", "", "0", "no loader", ""))
        facts.kind == XrLoaderKind.LOADER_MISSING && facts.xrResult == null
    }
    check("loader parse malformed short array") {
        val facts = parseNativeProbe(arrayOf("PRESENT", "Meta XR"))
        facts.kind == XrLoaderKind.LOADER_MISSING && "Malformed" in facts.reason
    }
    check("loader parse unknown kind is error") {
        val facts = parseNativeProbe(arrayOf("WEIRD", "", "", "", "0", "", ""))
        facts.kind == XrLoaderKind.ERROR && "Unknown native probe kind" in facts.reason
    }
    check("loader parse garbage result code") {
        val facts = parseNativeProbe(arrayOf("ABSENT", "", "", "", "0", "boom", "not-a-number"))
        facts.xrResult == null && facts.reason == "boom"
    }
    check("loader parse empty reason on absent gets a default") {
        val facts = parseNativeProbe(arrayOf("ABSENT", "", "", "", "0", "", ""))
        facts.reason.isNotEmpty()
    }
    check("loader missing bridge is honest") {
        val facts = LoaderMissingXrBridge.probe()
        facts.kind == XrLoaderKind.LOADER_MISSING && facts.xrResult == null &&
            !facts.extensionsKnown
    }
    check("native probe present maps to Present") {
        val probe = NativeXrProbe(XrLoaderBridge {
            XrLoaderFacts(XrLoaderKind.PRESENT, "Meta XR", "Quest Pro", setOf(EYE_GAZE_EXTENSION), true, "", 0)
        }) { true }
        val result = probe.probe()
        result is XrProbeResult.Present && result.runtimeName == "Meta XR" &&
            probe.eyeTrackingExtensionPresent() == true &&
            probe.eyeTrackingPermissionGranted() == true
    }
    check("native probe present without runtime name falls back") {
        val probe = NativeXrProbe(XrLoaderBridge {
            XrLoaderFacts(XrLoaderKind.PRESENT, null, null, emptySet(), true, "", 0)
        })
        val result = probe.probe()
        result is XrProbeResult.Present && result.runtimeName == "OpenXR runtime"
    }
    check("native probe absent maps with real code") {
        val probe = NativeXrProbe(XrLoaderBridge {
            XrLoaderFacts(XrLoaderKind.ABSENT, null, null, emptySet(), false, "xrCreateInstance failed", -51)
        }) { null }
        val result = probe.probe()
        result is XrProbeResult.Absent && result.reason == "xrCreateInstance failed" &&
            result.xrResult == -51 && probe.eyeTrackingExtensionPresent() == null &&
            probe.eyeTrackingPermissionGranted() == null
    }
    check("native probe error maps to Absent with the code") {
        val probe = NativeXrProbe(XrLoaderBridge {
            XrLoaderFacts(XrLoaderKind.ERROR, null, null, emptySet(), true, "validation failed", -1)
        })
        val result = probe.probe()
        result is XrProbeResult.Absent && result.xrResult == -1
    }
    check("native probe loader-missing maps") {
        val probe = NativeXrProbe(LoaderMissingXrBridge)
        probe.probe() is XrProbeResult.LoaderMissing &&
            probe.eyeTrackingExtensionPresent() == null
    }
    check("native probe unknown extensions stay unknown") {
        val probe = NativeXrProbe(XrLoaderBridge {
            XrLoaderFacts(XrLoaderKind.PRESENT, "Meta XR", "Quest Pro", emptySet(), false, "", 0)
        }) { true }
        probe.probe()
        probe.eyeTrackingExtensionPresent() == null
    }
    check("native probe permission denied passes through") {
        val probe = NativeXrProbe(XrLoaderBridge {
            XrLoaderFacts(XrLoaderKind.PRESENT, "Meta XR", "Quest Pro", setOf(EYE_GAZE_EXTENSION), true, "", 0)
        }) { false }
        probe.probe()
        probe.eyeTrackingPermissionGranted() == false &&
            probe.eyeTrackingExtensionPresent() == true
    }
    check("native probe bridge runs once per probe call") {
        var calls = 0
        val probe = NativeXrProbe(XrLoaderBridge {
            calls++
            XrLoaderFacts(XrLoaderKind.PRESENT, "Meta XR", null, emptySet(), true, "", 0)
        })
        probe.probe()
        calls == 1
    }
    check("quest session plus native probe call the bridge once") {
        var calls = 0
        val nativeProbe = NativeXrProbe(XrLoaderBridge {
            calls++
            XrLoaderFacts(XrLoaderKind.PRESENT, "Meta XR", "Quest Pro", setOf(EYE_GAZE_EXTENSION), true, "", 0)
        }) { true }
        val questProbe = QuestProbe { runtime ->
            buildReport("Quest Pro", "Meta", runtime, nativeProbe.eyeTrackingExtensionPresent(), nativeProbe.eyeTrackingPermissionGranted())
        }
        val session = QuestVrSession(nativeProbe, questProbe)
        session.probeRuntime()
        calls == 1 && session.state == XrSessionState.READY &&
            session.report?.eyeTracking == EyeTrackingCapability.PRESENT &&
            session.report?.eyeTrackingDetail?.contains("XR_EXT_eye_gaze_interaction") == true
    }

    // --- 12. M2 stereo frame driver: per-eye frames from the rig, session gate, render scale.
    val identityPose = StereoHeadPose(
        doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
        XrCameraRig.XrFov(-0.8, 0.8, 0.8, -0.8), XrCameraRig.XrFov(-0.8, 0.8, 0.8, -0.8),
    )
    val asymmetricPose = StereoHeadPose(
        doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
        XrCameraRig.XrFov(-0.9, 0.7, 0.8, -0.8), XrCameraRig.XrFov(-0.7, 0.9, 0.8, -0.8),
        predictedDisplayTimeNs = 123456789L,
    )
    check("stereo frame constants") {
        StereoFrameContract.NEAR_METERS == 0.05 && StereoFrameContract.FAR_METERS == 512.0 &&
            StereoFrameContract.FRAME_BUDGET_NS == 13_888_889L &&
            StereoFrameContract.RENDER_SCALES.contentEquals(doubleArrayOf(1.0, 0.75, 0.5))
    }
    check("stereo frame from head pose uses rig IPD split") {
        val driver = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2048, 1024)
        val frame = driver.beginFrame(identityPose)
        frame != null &&
            approxVec(frame.left.view.eye, doubleArrayOf(0.0, -0.032, 0.0)) &&
            approxVec(frame.right.view.eye, doubleArrayOf(0.0, 0.032, 0.0)) &&
            approxVec(frame.left.view.target, doubleArrayOf(1.0, -0.032, 0.0)) &&
            frame.renderScale == 1.0 && frame.predictedDisplayTimeNs == 0L &&
            run {
                var eyes = 0
                driver.renderFrame(frame, StereoEyeRenderer { _, _ -> eyes++ })
                eyes == 2 && driver.framesRendered == 1
            }
    }
    check("stereo frame asymmetric FOVs differ per eye") {
        val driver = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2048, 1024)
        val frame = driver.beginFrame(asymmetricPose)
        frame != null &&
            !approx(frame.left.projection[2], frame.right.projection[2]) &&
            frame.predictedDisplayTimeNs == 123456789L &&
            run { driver.renderFrame(frame, StereoEyeRenderer { _, _ -> }); true }
    }
    check("stereo frame runtime per-eye poses used verbatim") {
        val leftPose = StereoEyePose(doubleArrayOf(0.1, -0.04, 1.6), doubleArrayOf(0.0, 0.0, 0.0, 1.0))
        val rightPose = StereoEyePose(doubleArrayOf(0.1, 0.04, 1.6), doubleArrayOf(0.0, 0.0, 0.0, 1.0))
        val pose = identityPose.copy(leftEyePose = leftPose, rightEyePose = rightPose)
        val driver = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2048, 1024)
        val frame = driver.beginFrame(pose)
        frame != null &&
            approxVec(frame.left.view.eye, doubleArrayOf(0.1, -0.04, 1.6)) &&
            approxVec(frame.right.view.eye, doubleArrayOf(0.1, 0.04, 1.6)) &&
            approxVec(frame.left.view.target, doubleArrayOf(1.1, -0.04, 1.6)) &&
            run { driver.renderFrame(frame, StereoEyeRenderer { _, _ -> }); true }
    }
    check("stereo frame runtime pose orientation rotates the eye") {
        val s = sqrt(2.0) / 2.0
        val q = doubleArrayOf(0.0, 0.0, s, s) // +90 deg about +Z: forward +X -> +Y
        val pose = identityPose.copy(
            leftEyePose = StereoEyePose(doubleArrayOf(0.0, 0.0, 0.0), q),
            rightEyePose = StereoEyePose(doubleArrayOf(0.0, 0.0, 0.0), q),
        )
        val driver = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2048, 1024)
        val frame = driver.beginFrame(pose)
        frame != null && approxVec(frame.left.view.target, doubleArrayOf(0.0, 1.0, 0.0)) &&
            run { driver.renderFrame(frame, StereoEyeRenderer { _, _ -> }); true }
    }
    check("stereo frame mixed per-eye poses skipped") {
        val driver = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2048, 1024)
        val pose = identityPose.copy(
            leftEyePose = StereoEyePose(doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0)),
        )
        driver.beginFrame(pose) == null && driver.framesSkipped == 1 && driver.framesRendered == 0
    }
    check("stereo frame skipped when session not running") {
        var state = XrSessionState.READY
        val rendered = mutableListOf<String>()
        val driver = StereoFrameDriver({ state }, 2048, 1024)
        val skipped = driver.beginFrame(identityPose) == null && driver.framesSkipped == 1
        state = XrSessionState.SESSION_RUNNING
        val frame = driver.beginFrame(identityPose)
        frame != null && skipped &&
            run {
                driver.renderFrame(frame, StereoEyeRenderer { _, eye -> rendered += eye.eye.name })
                rendered == listOf("LEFT", "RIGHT") && driver.framesRendered == 1
            }
    }
    check("stereo frame invalid pose skipped not thrown") {
        val driver = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2048, 1024)
        val bad = identityPose.copy(position = doubleArrayOf(Double.NaN, 0.0, 0.0))
        driver.beginFrame(bad) == null && driver.framesSkipped == 1
    }
    check("stereo frame invalid FOV skipped not thrown") {
        val driver = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2048, 1024)
        val bad = identityPose.copy(leftFov = XrCameraRig.XrFov(Double.NaN, 0.8, 0.8, -0.8))
        driver.beginFrame(bad) == null && driver.framesSkipped == 1
    }
    check("stereo frame negative display time skipped") {
        val driver = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2048, 1024)
        driver.beginFrame(identityPose.copy(predictedDisplayTimeNs = -1L)) == null &&
            driver.framesSkipped == 1
    }
    check("stereo frame double begin throws") {
        val driver = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2048, 1024)
        driver.beginFrame(identityPose)
        try {
            driver.beginFrame(identityPose); false
        } catch (e: IllegalStateException) { true }
    }
    check("stereo frame render of foreign frame throws") {
        val driver = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2048, 1024)
        val frame = driver.beginFrame(identityPose)!!
        val other = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2048, 1024)
            .beginFrame(identityPose)!!
        try {
            driver.renderFrame(other, StereoEyeRenderer { _, _ -> }); false
        } catch (e: IllegalStateException) {
            run { driver.renderFrame(frame, StereoEyeRenderer { _, _ -> }); true }
        }
    }
    check("stereo frame renderer throw counts failed and ends frame") {
        val driver = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2048, 1024)
        val frame = driver.beginFrame(identityPose)!!
        try {
            driver.renderFrame(frame, StereoEyeRenderer { _, _ -> throw RuntimeException("gpu down") })
            false
        } catch (e: RuntimeException) {
            driver.framesFailed == 1 && driver.framesRendered == 0 &&
                driver.beginFrame(identityPose) != null
        }
    }
    check("stereo frame slow frame steps scale down") {
        var now = 0L
        val driver = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2048, 1024, clockNs = { now })
        val frame = driver.beginFrame(identityPose)!!
        now = StereoFrameContract.FRAME_BUDGET_NS + 1L
        driver.renderFrame(frame, StereoEyeRenderer { _, _ -> })
        driver.renderScale == 0.75 &&
            driver.viewportFor(XrCameraRig.XrEye.LEFT) ==
                app.linkpoint.quest.xr.StereoViewport(0, 0, 768, 768)
    }
    check("stereo frame scale clamps at floor") {
        var now = 0L
        val driver = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2048, 1024, clockNs = { now })
        repeat(5) {
            val frame = driver.beginFrame(identityPose)!!
            now += StereoFrameContract.FRAME_BUDGET_NS + 1L
            driver.renderFrame(frame, StereoEyeRenderer { _, _ -> })
        }
        driver.renderScale == 0.5
    }
    check("stereo frame fast streak steps scale back up") {
        var now = 0L
        val driver = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2048, 1024, clockNs = { now })
        // One slow frame to step down, then 30 comfortable frames to step back up.
        var frame = driver.beginFrame(identityPose)!!
        now = StereoFrameContract.FRAME_BUDGET_NS + 1L
        driver.renderFrame(frame, StereoEyeRenderer { _, _ -> })
        require(driver.renderScale == 0.75)
        repeat(StereoFrameContract.SCALE_UP_STREAK) {
            frame = driver.beginFrame(identityPose)!!
            now += 1_000_000L // 1 ms: comfortably under budget
            driver.renderFrame(frame, StereoEyeRenderer { _, _ -> })
        }
        driver.renderScale == 1.0
    }
    check("stereo frame in-between frame time holds scale") {
        var now = 0L
        val driver = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2048, 1024, clockNs = { now })
        var frame = driver.beginFrame(identityPose)!!
        now = StereoFrameContract.FRAME_BUDGET_NS + 1L
        driver.renderFrame(frame, StereoEyeRenderer { _, _ -> })
        require(driver.renderScale == 0.75)
        // 29 comfortable frames: not yet enough to step up.
        repeat(StereoFrameContract.SCALE_UP_STREAK - 1) {
            frame = driver.beginFrame(identityPose)!!
            now += 1_000_000L
            driver.renderFrame(frame, StereoEyeRenderer { _, _ -> })
        }
        driver.renderScale == 0.75
    }
    check("stereo viewport side-by-side halves") {
        val driver = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2048, 1024)
        val v = app.linkpoint.quest.xr.StereoViewport(0, 0, 1024, 1024)
        driver.viewportFor(XrCameraRig.XrEye.LEFT) == v &&
            driver.viewportFor(XrCameraRig.XrEye.RIGHT) ==
                app.linkpoint.quest.xr.StereoViewport(1024, 0, 1024, 1024)
    }
    check("stereo viewport per-eye full image") {
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        driver.viewportFor(XrCameraRig.XrEye.LEFT) ==
            app.linkpoint.quest.xr.StereoViewport(0, 0, 2048, 1024) &&
            driver.viewportFor(XrCameraRig.XrEye.RIGHT) ==
                app.linkpoint.quest.xr.StereoViewport(0, 0, 2048, 1024)
    }
    check("stereo viewport never below one pixel") {
        val driver = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2, 2)
        // Step the scale to the floor with slow frames, then check the 1x1 viewport.
        var now = 0L
        val slow = StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 2, 2, clockNs = { now })
        repeat(3) {
            val frame = slow.beginFrame(identityPose)!!
            now += StereoFrameContract.FRAME_BUDGET_NS + 1L
            slow.renderFrame(frame, StereoEyeRenderer { _, _ -> })
        }
        slow.renderScale == 0.5 &&
            slow.viewportFor(XrCameraRig.XrEye.LEFT) ==
                app.linkpoint.quest.xr.StereoViewport(0, 0, 1, 1) &&
            driver.viewportFor(XrCameraRig.XrEye.LEFT).width >= 1
    }
    check("stereo viewport side-by-side needs width two") {
        try {
            StereoFrameDriver({ XrSessionState.SESSION_RUNNING }, 1, 1024)
            false
        } catch (e: IllegalArgumentException) { true }
    }

    // --- 13. M2 swapchains: JNI wire parsing + NativeXrSwapchain mapping + driver hook + session wiring.
    val createdFacts = XrSwapchainFacts(
        XrSwapchainKind.CREATED,
        listOf(XrSwapchainView(2064, 2208, 100L, 3), XrSwapchainView(2064, 2208, 100L, 3)),
        "", null,
    )
    check("swapchain parse created two views") {
        val facts = parseNativeSwapchains(arrayOf(
            "CREATED", "", "", "2",
            "2064", "2208", "100", "3",
            "2064", "2208", "100", "3",
        ))
        facts.kind == XrSwapchainKind.CREATED && facts.views.size == 2 &&
            facts.views[0] == XrSwapchainView(2064, 2208, 100L, 3) &&
            facts.views[1] == XrSwapchainView(2064, 2208, 100L, 3) &&
            facts.xrResult == null && facts.reason.isEmpty()
    }
    check("swapchain parse absent keeps real code") {
        val facts = parseNativeSwapchains(arrayOf("ABSENT", "runtime died", "-51", "0"))
        facts.kind == XrSwapchainKind.ABSENT && facts.xrResult == -51 && facts.views.isEmpty()
    }
    check("swapchain parse error keeps reason") {
        val facts = parseNativeSwapchains(arrayOf("ERROR", "no session attached", "", "0"))
        facts.kind == XrSwapchainKind.ERROR && facts.reason == "no session attached" &&
            facts.xrResult == null
    }
    check("swapchain parse malformed short array degrades loader-missing") {
        val facts = parseNativeSwapchains(arrayOf("CREATED", ""))
        facts.kind == XrSwapchainKind.LOADER_MISSING && "Malformed" in facts.reason
    }
    check("swapchain parse view count mismatch degrades loader-missing") {
        val facts = parseNativeSwapchains(
            arrayOf("CREATED", "", "", "2", "2064", "2208", "100", "3"),
        )
        facts.kind == XrSwapchainKind.LOADER_MISSING && "Malformed" in facts.reason
    }
    check("swapchain parse garbage view number degrades loader-missing") {
        val facts = parseNativeSwapchains(
            arrayOf("CREATED", "", "", "1", "wide", "2208", "100", "3"),
        )
        facts.kind == XrSwapchainKind.LOADER_MISSING
    }
    check("swapchain parse unknown kind is error") {
        val facts = parseNativeSwapchains(arrayOf("WEIRD", "", "", "0"))
        facts.kind == XrSwapchainKind.ERROR && "Unknown native swapchain kind" in facts.reason
    }
    check("swapchain parse garbage code is null not invented") {
        val facts = parseNativeSwapchains(arrayOf("ERROR", "boom", "not-a-number", "0"))
        facts.xrResult == null && facts.reason == "boom"
    }
    check("swapchain parse empty reason on error gets one") {
        val facts = parseNativeSwapchains(arrayOf("ERROR", "", "", "0"))
        facts.reason.isNotEmpty()
    }
    check("swapchain call parse acquire ok with index") {
        val call = parseNativeSwapchainCall(arrayOf("OK", "", "2", ""))
        call.ok && call.imageIndex == 2 && call.xrResult == null
    }
    check("swapchain call parse error keeps code") {
        val call = parseNativeSwapchainCall(arrayOf("ERROR", "already acquired", "", "-9"))
        !call.ok && call.reason == "already acquired" && call.xrResult == -9 &&
            call.imageIndex == null
    }
    check("swapchain call parse malformed fails with reason") {
        val call = parseNativeSwapchainCall(arrayOf("OK", ""))
        !call.ok && "Malformed" in call.reason
    }
    check("swapchain call parse unknown kind fails") {
        val call = parseNativeSwapchainCall(arrayOf("WEIRD", "", "", ""))
        !call.ok && "Unknown native swapchain call kind" in call.reason
    }
    check("native swapchain flags follow create destroy") {
        val bridge = FakeSwapchainBridge(createdFacts)
        val swapchain = NativeXrSwapchain(bridge)
        val facts = swapchain.create()
        facts.kind == XrSwapchainKind.CREATED && swapchain.created &&
            swapchain.views.size == 2 && bridge.createCalls == 1 &&
            run {
                val destroyed = swapchain.destroy()
                destroyed.ok && !swapchain.created && swapchain.views.isEmpty() &&
                    bridge.destroyCalls == 1
            }
    }
    check("native swapchain failed create clears flags") {
        val bridge = FakeSwapchainBridge(
            XrSwapchainFacts(XrSwapchainKind.ERROR, emptyList(), "no session attached", null),
        )
        val swapchain = NativeXrSwapchain(bridge)
        swapchain.create()
        !swapchain.created && swapchain.views.isEmpty()
    }
    check("loader-missing swapchain bridge") {
        val facts = LoaderMissingXrSwapchainBridge.create()
        facts.kind == XrSwapchainKind.LOADER_MISSING && facts.xrResult == null &&
            !LoaderMissingXrSwapchainBridge.acquire(0).ok &&
            LoaderMissingXrSwapchainBridge.destroy().ok
    }
    check("swapchain adapter maps eyes to views and waits") {
        val bridge = FakeSwapchainBridge(
            createdFacts,
            acquireFacts = XrSwapchainCallFacts(true, "", 1, null),
        )
        val swapchain = NativeXrSwapchain(bridge)
        swapchain.create()
        val adapter = SwapchainEyeImagesAdapter(swapchain)
        val left = adapter.acquireEye(XrCameraRig.XrEye.LEFT)
        val right = adapter.acquireEye(XrCameraRig.XrEye.RIGHT)
        left == 1 && right == 1 &&
            bridge.acquireViews == listOf(0, 1) && bridge.waitViews == listOf(0, 1) &&
            run {
                adapter.releaseEye(XrCameraRig.XrEye.LEFT, left)
                adapter.releaseEye(XrCameraRig.XrEye.RIGHT, right)
                bridge.releaseViews == listOf(0, 1)
            }
    }
    check("swapchain adapter wait failure releases and throws") {
        val bridge = FakeSwapchainBridge(
            XrSwapchainFacts(
                XrSwapchainKind.CREATED,
                listOf(XrSwapchainView(2064, 2208, 100L, 3)), "", null,
            ),
            acquireFacts = XrSwapchainCallFacts(true, "", 0, null),
            waitFacts = XrSwapchainCallFacts(false, "timed out", null, -7),
        )
        val swapchain = NativeXrSwapchain(bridge)
        swapchain.create()
        val adapter = SwapchainEyeImagesAdapter(swapchain)
        try {
            adapter.acquireEye(XrCameraRig.XrEye.LEFT)
            false
        } catch (e: IllegalStateException) {
            "timed out" in (e.message ?: "") && bridge.releaseCalls == 1
        }
    }
    check("driver renders through swapchain left then right") {
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val order = mutableListOf<String>()
        val swapchain = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int {
                order += "acquire-$eye"
                return if (eye == XrCameraRig.XrEye.LEFT) 0 else 1
            }

            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {
                order += "release-$eye-$imageIndex"
            }
        }
        val frame = driver.beginFrame(identityPose)!!
        var eyes = 0
        driver.renderFrame(frame, StereoEyeRenderer { _, eyeFrame ->
            order += "render-${eyeFrame.eye}"
            eyes++
        }, swapchain)
        eyes == 2 && driver.framesRendered == 1 &&
            order == listOf(
                "acquire-LEFT", "render-LEFT", "release-LEFT-0",
                "acquire-RIGHT", "render-RIGHT", "release-RIGHT-1",
            )
    }
    check("driver swapchain acquire failure fails the frame") {
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val swapchain = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int =
                throw IllegalStateException("swapchain acquire failed for $eye: boom")

            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) = Unit
        }
        val frame = driver.beginFrame(identityPose)!!
        var rendered = 0
        try {
            driver.renderFrame(frame, StereoEyeRenderer { _, _ -> rendered++ }, swapchain)
            false
        } catch (e: IllegalStateException) {
            rendered == 0 && driver.framesFailed == 1 && driver.framesRendered == 0
        }
    }
    check("driver releases the image when the renderer throws") {
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val released = mutableListOf<String>()
        val swapchain = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0

            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {
                released += "$eye-$imageIndex"
            }
        }
        val frame = driver.beginFrame(identityPose)!!
        try {
            driver.renderFrame(frame, StereoEyeRenderer { _, _ ->
                throw RuntimeException("render boom")
            }, swapchain)
            false
        } catch (e: RuntimeException) {
            released == listOf("LEFT-0") && driver.framesFailed == 1
        }
    }
    check("quest session create swapchains requires READY") {
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest 3", "Meta", runtime, true, true) },
            NativeXrSession(FakeSessionBridge(attachedFacts)),
            NativeXrSwapchain(FakeSwapchainBridge(createdFacts)),
        )
        try {
            session.createSwapchains(); false
        } catch (e: IllegalStateException) { true }
    }
    check("quest session swapchain flow attach create begin end destroy") {
        val sessionBridge = FakeSessionBridge(attachedFacts)
        val swapchainBridge = FakeSwapchainBridge(createdFacts)
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest 3", "Meta", runtime, true, true) },
            NativeXrSession(sessionBridge),
            NativeXrSwapchain(swapchainBridge),
        )
        session.probeRuntime()
        session.attachNativeSession()
        session.createSwapchains().kind == XrSwapchainKind.CREATED &&
            session.swapchainsCreated && session.swapchainViews.size == 2 &&
            swapchainBridge.createCalls == 1 &&
            run {
                session.beginSession()
                session.state == XrSessionState.SESSION_RUNNING
            } &&
            run {
                session.endSession()
                session.state == XrSessionState.SESSION_STOPPED &&
                    !session.swapchainsCreated && swapchainBridge.destroyCalls == 1 &&
                    sessionBridge.detachCalls == 1
            } &&
            run {
                session.reset()
                session.lastSwapchain == null && session.lastSwapchainCall == null
            }
    }
    check("quest session failed swapchain create detaches and stays READY") {
        val sessionBridge = FakeSessionBridge(attachedFacts)
        val swapchainBridge = FakeSwapchainBridge(
            XrSwapchainFacts(XrSwapchainKind.ERROR, emptyList(), "no usable format", -9),
        )
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest 3", "Meta", runtime, true, true) },
            NativeXrSession(sessionBridge),
            NativeXrSwapchain(swapchainBridge),
        )
        session.probeRuntime()
        session.attachNativeSession()
        val facts = session.createSwapchains()
        facts.kind == XrSwapchainKind.ERROR && session.state == XrSessionState.READY &&
            !session.nativeAttached && sessionBridge.detachCalls == 1 &&
            session.lastSwapchain?.xrResult == -9 &&
            run {
                swapchainBridge.createFacts = createdFacts
                session.attachNativeSession().kind == XrSessionAttachKind.ATTACHED &&
                    session.createSwapchains().kind == XrSwapchainKind.CREATED &&
                    session.swapchainsCreated
            }
    }
    check("quest session unwired swapchains are loader-missing") {
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest 3", "Meta", runtime, true, true) },
            NativeXrSession(FakeSessionBridge(attachedFacts)),
        )
        session.probeRuntime()
        session.attachNativeSession()
        session.createSwapchains().kind == XrSwapchainKind.LOADER_MISSING &&
            !session.swapchainsCreated
    }

    // --- 14. M2 Filament renderer: frustum recovery from the rig's
    // projection matrix + swapchain image-handle plumbing. The
    // renderer itself (Filament engine, cameras, views) cannot run
    // on the JVM — no native libs here — so the harness checks the
    // pure math it depends on and the handle path it will copy
    // from; the renderer file is compile-checked against the
    // Filament 1.81.0 classes.jar (hidden_files/verify.sh).
    check("frustum recovery symmetric fov") {
        val near = StereoFrameContract.NEAR_METERS
        val far = StereoFrameContract.FAR_METERS
        val fov = XrCameraRig.XrFov(-0.8, 0.8, 0.8, -0.8)
        val planes = StereoFrustum.fromProjection(
            XrCameraRig.fovToProjection(fov, near, far), near, far,
        )
        approx(planes.left, near * tan(-0.8)) &&
            approx(planes.right, near * tan(0.8)) &&
            approx(planes.bottom, near * tan(-0.8)) &&
            approx(planes.top, near * tan(0.8))
    }
    check("frustum recovery asymmetric fov differs per eye") {
        val near = StereoFrameContract.NEAR_METERS
        val far = StereoFrameContract.FAR_METERS
        val leftPlanes = StereoFrustum.fromProjection(
            XrCameraRig.fovToProjection(XrCameraRig.XrFov(-0.9, 0.7, 0.8, -0.8), near, far),
            near, far,
        )
        val rightPlanes = StereoFrustum.fromProjection(
            XrCameraRig.fovToProjection(XrCameraRig.XrFov(-0.7, 0.9, 0.8, -0.8), near, far),
            near, far,
        )
        approx(leftPlanes.left, near * tan(-0.9)) &&
            approx(leftPlanes.right, near * tan(0.7)) &&
            approx(rightPlanes.left, near * tan(-0.7)) &&
            approx(rightPlanes.right, near * tan(0.9)) &&
            !approx(leftPlanes.left, rightPlanes.left) &&
            leftPlanes.top == rightPlanes.top &&
            leftPlanes.bottom == rightPlanes.bottom
    }
    check("frustum recovery round-trips through the rig projector") {
        // Recovering the planes and rebuilding the matrix must
        // reproduce the rig's own matrix exactly.
        val near = StereoFrameContract.NEAR_METERS
        val far = StereoFrameContract.FAR_METERS
        val fov = XrCameraRig.XrFov(-0.75, 0.85, 0.7, -0.9)
        val m = XrCameraRig.fovToProjection(fov, near, far)
        val planes = StereoFrustum.fromProjection(m, near, far)
        val rebuilt = XrCameraRig.fovToProjection(
            XrCameraRig.XrFov(
                kotlin.math.atan(planes.left / near),
                kotlin.math.atan(planes.right / near),
                kotlin.math.atan(planes.top / near),
                kotlin.math.atan(planes.bottom / near),
            ),
            near, far,
        )
        approxVec(m, rebuilt, 1e-12)
    }
    check("frustum recovery rejects wrong-size matrix") {
        try {
            StereoFrustum.fromProjection(DoubleArray(15), 0.05, 512.0)
            false
        } catch (e: IllegalArgumentException) { true }
    }
    check("frustum recovery rejects non-finite matrix") {
        val m = XrCameraRig.fovToProjection(XrCameraRig.XrFov(-0.8, 0.8, 0.8, -0.8), 0.05, 512.0)
        m[0] = Double.NaN
        try {
            StereoFrustum.fromProjection(m, 0.05, 512.0)
            false
        } catch (e: IllegalArgumentException) { true }
    }
    check("frustum recovery rejects non-positive scale") {
        val m = DoubleArray(16)
        m[0] = -1.0
        m[5] = 1.0
        try {
            StereoFrustum.fromProjection(m, 0.05, 512.0)
            false
        } catch (e: IllegalArgumentException) { true }
    }
    check("frustum recovery rejects bad near far") {
        val m = XrCameraRig.fovToProjection(XrCameraRig.XrFov(-0.8, 0.8, 0.8, -0.8), 0.05, 512.0)
        try {
            StereoFrustum.fromProjection(m, 512.0, 0.05)
            false
        } catch (e: IllegalArgumentException) { true }
    }
    check("swapchain image handle returns the bridge value when created") {
        val bridge = FakeSwapchainBridge(createdFacts, imageHandleValue = 0x1234_5678_9ABCL)
        val swapchain = NativeXrSwapchain(bridge)
        swapchain.create()
        swapchain.imageHandle(0, 2) == 0x1234_5678_9ABCL &&
            swapchain.imageHandle(1, 0) == 0x1234_5678_9ABCL
    }
    check("swapchain image handle is zero when not created") {
        val bridge = FakeSwapchainBridge(createdFacts, imageHandleValue = 0x1234_5678_9ABCL)
        val swapchain = NativeXrSwapchain(bridge)
        swapchain.imageHandle(0, 0) == 0L
    }
    check("swapchain image handle is zero out of range") {
        val bridge = FakeSwapchainBridge(createdFacts, imageHandleValue = 0x1234_5678_9ABCL)
        val swapchain = NativeXrSwapchain(bridge)
        swapchain.create()
        swapchain.imageHandle(2, 0) == 0L &&
            swapchain.imageHandle(0, 3) == 0L &&
            swapchain.imageHandle(-1, 0) == 0L &&
            swapchain.imageHandle(0, -1) == 0L
    }
    check("loader-missing swapchain image handle is zero") {
        LoaderMissingXrSwapchainBridge.imageHandle(0, 0) == 0L
    }

    // --- 15. M2 copy: JNI wire parsing + NativeXrCopy guards +
    // driver copy hook + eye copy pipeline. The native upload
    // itself (staging buffer + barriers + vkCmdCopyBufferToImage)
    // needs a live session + swapchains, so it is covered by the
    // host C++ test's pure helpers and first-run-on-hardware — the
    // harness checks the Kotlin side of the contract: the wire
    // format, the caller-bug guards, the acquire/render/copy/
    // release order, and the pipeline's per-eye format + failure
    // discipline.
    check("copy parse copied") {
        val facts = parseNativeCopy(arrayOf("COPIED", "", ""))
        facts.ok && facts.kind == XrCopyKind.COPIED && facts.vkResult == null &&
            facts.reason.isEmpty()
    }
    check("copy parse absent keeps reason") {
        val facts = parseNativeCopy(arrayOf("ABSENT", "no session attached", ""))
        !facts.ok && facts.kind == XrCopyKind.ABSENT &&
            facts.reason == "no session attached" && facts.vkResult == null
    }
    check("copy parse error keeps vk code") {
        val facts = parseNativeCopy(arrayOf("ERROR", "vkQueueSubmit failed", "-4"))
        !facts.ok && facts.kind == XrCopyKind.ERROR && facts.vkResult == -4
    }
    check("copy parse malformed short array degrades loader-missing") {
        val facts = parseNativeCopy(arrayOf("COPIED", ""))
        facts.kind == XrCopyKind.LOADER_MISSING && "Malformed" in facts.reason
    }
    check("copy parse unknown kind is error") {
        val facts = parseNativeCopy(arrayOf("WEIRD", "", ""))
        facts.kind == XrCopyKind.ERROR && "Unknown native copy kind" in facts.reason
    }
    check("copy parse garbage vk code is null not invented") {
        val facts = parseNativeCopy(arrayOf("ERROR", "boom", "not-a-number"))
        facts.vkResult == null && facts.reason == "boom"
    }
    check("loader-missing copy bridge") {
        val facts = LoaderMissingXrCopyBridge.copy(
            0, 0, ByteBuffer.allocateDirect(16), 2, 2, 43L,
        )
        !facts.ok && facts.kind == XrCopyKind.LOADER_MISSING && facts.vkResult == null
    }
    check("native copy guards reject caller bugs without a native call") {
        val bridge = FakeCopyBridge()
        val copy = NativeXrCopy(bridge)
        val direct = ByteBuffer.allocateDirect(16)
        val heap = ByteBuffer.allocate(16)
        !copy.copy(-1, 0, direct, 2, 2, 43L).ok &&
            !copy.copy(0, -1, direct, 2, 2, 43L).ok &&
            !copy.copy(0, 0, direct, 0, 2, 43L).ok &&
            !copy.copy(0, 0, heap, 2, 2, 43L).ok &&
            !copy.copy(0, 0, direct, 3, 3, 43L).ok &&
            bridge.calls.isEmpty() && copy.lastCopy != null
    }
    check("native copy success keeps last facts and passes the format through") {
        val bridge = FakeCopyBridge()
        val copy = NativeXrCopy(bridge)
        val facts = copy.copy(0, 1, ByteBuffer.allocateDirect(16), 2, 2, 43L)
        facts.ok && copy.lastCopy === facts && bridge.calls.size == 1 &&
            bridge.calls[0].viewIndex == 0 && bridge.calls[0].imageIndex == 1 &&
            bridge.calls[0].width == 2 && bridge.calls[0].height == 2 &&
            bridge.calls[0].dstFormat == 43L
    }
    check("driver copy hook acquires renders copies releases in order") {
        val events = mutableListOf<String>()
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int {
                events += "acquire-$eye"
                return if (eye == XrCameraRig.XrEye.LEFT) 7 else 9
            }

            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {
                events += "release-$eye-$imageIndex"
            }
        }
        var copied: Map<XrCameraRig.XrEye, XrSwapchainImage>? = null
        val copy = StereoFrameCopy { _, imgs ->
            events += "copy"
            copied = imgs
        }
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val frame = driver.beginFrame(identityPose)!!
        driver.renderFrame(
            frame,
            StereoEyeRenderer { _, eye -> events += "render-${eye.eye}" },
            images, copy,
        )
        events == listOf(
            "acquire-LEFT", "render-LEFT",
            "acquire-RIGHT", "render-RIGHT",
            "copy", "release-RIGHT-9", "release-LEFT-7",
        ) && copied == mapOf(
            XrCameraRig.XrEye.LEFT to XrSwapchainImage(0, 7),
            XrCameraRig.XrEye.RIGHT to XrSwapchainImage(1, 9),
        ) && driver.framesRendered == 1
    }
    check("driver copy hook releases both images when the copy throws") {
        val events = mutableListOf<String>()
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int =
                if (eye == XrCameraRig.XrEye.LEFT) 7 else 9

            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {
                events += "release-$eye"
            }
        }
        val copy = StereoFrameCopy { _, _ -> throw RuntimeException("upload down") }
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val frame = driver.beginFrame(identityPose)!!
        var threw = false
        try {
            driver.renderFrame(frame, StereoEyeRenderer { _, _ -> }, images, copy)
        } catch (_: RuntimeException) {
            threw = true
        }
        threw && events == listOf("release-RIGHT", "release-LEFT") &&
            driver.framesFailed == 1 && driver.framesRendered == 0
    }
    check("driver copy hook releases the left image when the right acquire fails") {
        val events = mutableListOf<String>()
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int {
                if (eye == XrCameraRig.XrEye.RIGHT) throw IllegalStateException("no image")
                events += "acquire-LEFT"
                return 7
            }

            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {
                events += "release-$eye"
            }
        }
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val frame = driver.beginFrame(identityPose)!!
        var threw = false
        try {
            driver.renderFrame(
                frame, StereoEyeRenderer { _, _ -> }, images,
                StereoFrameCopy { _, _ -> events += "copy" },
            )
        } catch (_: IllegalStateException) {
            threw = true
        }
        threw && events == listOf("acquire-LEFT", "release-LEFT") &&
            "copy" !in events && driver.framesFailed == 1
    }
    check("driver copy without a swapchain is a caller bug") {
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val frame = driver.beginFrame(identityPose)!!
        var threw = false
        try {
            driver.renderFrame(
                frame, StereoEyeRenderer { _, _ -> }, null,
                StereoFrameCopy { _, _ -> },
            )
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        threw
    }
    check("pipeline copies both eyes with their views formats") {
        val leftBuf = ByteBuffer.allocateDirect(4 * 4 * 4)
        val rightBuf = ByteBuffer.allocateDirect(4 * 4 * 4)
        val source = EyeReadbackSource { onEyePixels ->
            onEyePixels(XrCameraRig.XrEye.LEFT, leftBuf, 4, 4)
            onEyePixels(XrCameraRig.XrEye.RIGHT, rightBuf, 4, 4)
            true
        }
        val bridge = FakeSwapchainBridge(
            XrSwapchainFacts(
                XrSwapchainKind.CREATED,
                listOf(XrSwapchainView(4, 4, 43L, 3), XrSwapchainView(4, 4, 50L, 3)),
                "", null,
            ),
        )
        val swapchain = NativeXrSwapchain(bridge)
        swapchain.create()
        val copyBridge = FakeCopyBridge()
        val pipeline = EyeCopyPipeline(source, swapchain, NativeXrCopy(copyBridge))
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 4, 4, SwapchainLayout.PER_EYE,
        )
        val frame = driver.beginFrame(identityPose)!!
        pipeline.copyFrame(
            frame,
            mapOf(
                XrCameraRig.XrEye.LEFT to XrSwapchainImage(0, 7),
                XrCameraRig.XrEye.RIGHT to XrSwapchainImage(1, 9),
            ),
        )
        copyBridge.calls.size == 2 &&
            copyBridge.calls[0].viewIndex == 0 &&
            copyBridge.calls[0].imageIndex == 7 &&
            copyBridge.calls[0].dstFormat == 43L &&
            copyBridge.calls[0].pixels === leftBuf &&
            copyBridge.calls[1].viewIndex == 1 &&
            copyBridge.calls[1].imageIndex == 9 &&
            copyBridge.calls[1].dstFormat == 50L &&
            copyBridge.calls[1].pixels === rightBuf &&
            pipeline.copiesSucceeded == 2 && pipeline.copiesFailed == 0
    }
    check("pipeline copies the other eye when one copy fails") {
        val leftBuf = ByteBuffer.allocateDirect(4 * 4 * 4)
        val rightBuf = ByteBuffer.allocateDirect(4 * 4 * 4)
        val source = EyeReadbackSource { onEyePixels ->
            onEyePixels(XrCameraRig.XrEye.LEFT, leftBuf, 4, 4)
            onEyePixels(XrCameraRig.XrEye.RIGHT, rightBuf, 4, 4)
            true
        }
        val bridge = FakeSwapchainBridge(
            XrSwapchainFacts(
                XrSwapchainKind.CREATED,
                listOf(XrSwapchainView(4, 4, 43L, 3), XrSwapchainView(4, 4, 50L, 3)),
                "", null,
            ),
        )
        val swapchain = NativeXrSwapchain(bridge)
        swapchain.create()
        val copyBridge = FakeCopyBridge(
            failView = 0,
            failFacts = XrCopyFacts(false, XrCopyKind.ERROR, "vkQueueSubmit failed", -4),
        )
        val pipeline = EyeCopyPipeline(source, swapchain, NativeXrCopy(copyBridge))
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 4, 4, SwapchainLayout.PER_EYE,
        )
        val frame = driver.beginFrame(identityPose)!!
        var threw = false
        try {
            pipeline.copyFrame(
                frame,
                mapOf(
                    XrCameraRig.XrEye.LEFT to XrSwapchainImage(0, 7),
                    XrCameraRig.XrEye.RIGHT to XrSwapchainImage(1, 9),
                ),
            )
        } catch (t: IllegalStateException) {
            threw = true
            require("LEFT" in (t.message ?: ""))
        }
        threw && copyBridge.calls.size == 2 &&
            pipeline.copiesSucceeded == 1 && pipeline.copiesFailed == 1 &&
            pipeline.lastFailure?.contains("VkResult -4") == true
    }
    check("pipeline skips when no read-back pixels arrive") {
        val source = EyeReadbackSource { _ -> false }
        val bridge = FakeSwapchainBridge(
            XrSwapchainFacts(
                XrSwapchainKind.CREATED,
                listOf(XrSwapchainView(4, 4, 43L, 3), XrSwapchainView(4, 4, 50L, 3)),
                "", null,
            ),
        )
        val swapchain = NativeXrSwapchain(bridge)
        swapchain.create()
        val copyBridge = FakeCopyBridge()
        val pipeline = EyeCopyPipeline(source, swapchain, NativeXrCopy(copyBridge))
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 4, 4, SwapchainLayout.PER_EYE,
        )
        val frame = driver.beginFrame(identityPose)!!
        pipeline.copyFrame(
            frame,
            mapOf(
                XrCameraRig.XrEye.LEFT to XrSwapchainImage(0, 7),
                XrCameraRig.XrEye.RIGHT to XrSwapchainImage(1, 9),
            ),
        )
        copyBridge.calls.isEmpty() && pipeline.copiesSkipped == 1 &&
            pipeline.copiesSucceeded == 0 && pipeline.copiesFailed == 0
    }
    check("pipeline missing image for an eye fails that eye only") {
        val leftBuf = ByteBuffer.allocateDirect(4 * 4 * 4)
        val rightBuf = ByteBuffer.allocateDirect(4 * 4 * 4)
        val source = EyeReadbackSource { onEyePixels ->
            onEyePixels(XrCameraRig.XrEye.LEFT, leftBuf, 4, 4)
            onEyePixels(XrCameraRig.XrEye.RIGHT, rightBuf, 4, 4)
            true
        }
        val bridge = FakeSwapchainBridge(
            XrSwapchainFacts(
                XrSwapchainKind.CREATED,
                listOf(XrSwapchainView(4, 4, 43L, 3), XrSwapchainView(4, 4, 50L, 3)),
                "", null,
            ),
        )
        val swapchain = NativeXrSwapchain(bridge)
        swapchain.create()
        val copyBridge = FakeCopyBridge()
        val pipeline = EyeCopyPipeline(source, swapchain, NativeXrCopy(copyBridge))
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 4, 4, SwapchainLayout.PER_EYE,
        )
        val frame = driver.beginFrame(identityPose)!!
        var threw = false
        try {
            pipeline.copyFrame(
                frame,
                mapOf(XrCameraRig.XrEye.RIGHT to XrSwapchainImage(1, 9)),
            )
        } catch (_: IllegalStateException) {
            threw = true
        }
        threw && copyBridge.calls.size == 1 &&
            copyBridge.calls[0].viewIndex == 1 &&
            pipeline.copiesSucceeded == 1 && pipeline.copiesFailed == 1 &&
            pipeline.lastFailure?.contains("LEFT") == true
    }

    // --- 10. Native frame loop: wire formats, guards, and the loop driver.
    val goodViewsRaw: Array<String> = run {
        val fields = mutableListOf("OK", "", "", "2")
        fields += listOf("0.0", "0.0", "0.0", "0.0", "0.0", "0.0", "1.0", "3")
        fields += listOf("-0.032", "0.0", "0.0", "0.0", "0.0", "0.0", "1.0", "-0.8", "0.8", "0.8", "-0.8", "3")
        fields += listOf("0.032", "0.0", "0.0", "0.0", "0.0", "0.0", "1.0", "-0.8", "0.8", "0.8", "-0.8", "3")
        fields.toTypedArray()
    }
    check("frame wait parse ok renders") {
        val facts = parseNativeFrameWait(arrayOf("OK", "1", "123456789", "13888889", "", ""))
        facts.kind == XrFrameKind.OK && facts.shouldRender &&
            facts.predictedDisplayTimeNs == 123456789L &&
            facts.predictedDisplayPeriodNs == 13_888_889L && facts.xrResult == null
    }
    check("frame wait parse no-render") {
        val facts = parseNativeFrameWait(arrayOf("OK", "0", "123456789", "13888889", "", ""))
        facts.kind == XrFrameKind.OK && !facts.shouldRender
    }
    check("frame wait parse error keeps code") {
        val facts = parseNativeFrameWait(arrayOf("ERROR", "0", "0", "0", "session lost", "-2"))
        facts.kind == XrFrameKind.ERROR && facts.reason == "session lost" && facts.xrResult == -2
    }
    check("frame wait parse malformed degrades loader-missing") {
        val facts = parseNativeFrameWait(arrayOf("OK", "1"))
        facts.kind == XrFrameKind.LOADER_MISSING && !facts.reason.isEmpty()
    }
    check("frame wait parse unknown kind is error") {
        val facts = parseNativeFrameWait(arrayOf("BOGUS", "1", "1", "1", "", ""))
        facts.kind == XrFrameKind.ERROR
    }
    check("frame wait parse garbage time is loader-missing") {
        val facts = parseNativeFrameWait(arrayOf("OK", "1", "soon", "13888889", "", ""))
        facts.kind == XrFrameKind.LOADER_MISSING
    }
    check("frame views parse ok two views") {
        val facts = parseNativeFrameViews(goodViewsRaw)
        facts.kind == XrFrameKind.OK && facts.views.size == 2 &&
            approxVec(facts.headPosition, doubleArrayOf(0.0, 0.0, 0.0)) &&
            approxVec(facts.headOrientation, doubleArrayOf(0.0, 0.0, 0.0, 1.0)) &&
            facts.headPositionValid && facts.headOrientationValid &&
            approx(facts.views[0].position[0], -0.032) &&
            approx(facts.views[1].position[0], 0.032) &&
            approx(facts.views[0].fov.angleLeft, -0.8) &&
            approx(facts.views[1].fov.angleRight, 0.8) &&
            facts.views.all { it.positionValid && it.orientationValid }
    }
    check("frame views parse error keeps reason") {
        val facts = parseNativeFrameViews(arrayOf("ERROR", "no session", "-2", "0"))
        facts.kind == XrFrameKind.ERROR && facts.views.isEmpty() &&
            facts.reason == "no session" && facts.xrResult == -2
    }
    check("frame views parse one view is malformed") {
        val raw = goodViewsRaw.copyOfRange(0, 24).toMutableList()
        raw[3] = "1"
        val facts = parseNativeFrameViews(raw.toTypedArray())
        facts.kind == XrFrameKind.ERROR && facts.views.isEmpty()
    }
    check("frame views parse garbage number is malformed") {
        val raw = goodViewsRaw.copyOf()
        raw[4] = "abc"
        val facts = parseNativeFrameViews(raw)
        facts.kind == XrFrameKind.ERROR && facts.views.isEmpty()
    }
    check("frame views parse unknown kind is error") {
        val facts = parseNativeFrameViews(arrayOf("BOGUS", "", "", "0"))
        facts.kind == XrFrameKind.ERROR
    }
    check("frame call parse ok") {
        val facts = parseNativeFrameCall(arrayOf("OK", "", ""))
        facts.ok && facts.reason.isEmpty() && facts.xrResult == null
    }
    check("frame call parse error keeps code") {
        val facts = parseNativeFrameCall(arrayOf("ERROR", "xrBeginFrame failed", "-2"))
        !facts.ok && facts.reason == "xrBeginFrame failed" && facts.xrResult == -2
    }
    check("frame call parse malformed fails with reason") {
        val facts = parseNativeFrameCall(arrayOf("OK"))
        !facts.ok && facts.reason.isNotEmpty()
    }
    check("frame call parse unknown kind fails") {
        val facts = parseNativeFrameCall(arrayOf("BOGUS", "", ""))
        !facts.ok
    }
    check("frame events parse stopping") {
        val facts = parseNativeFrameEvents(arrayOf("OK", "STOPPING", "", ""))
        facts.kind == XrFrameKind.OK && facts.state == XrFrameSessionState.STOPPING &&
            facts.stateChanged
    }
    check("frame events parse none") {
        val facts = parseNativeFrameEvents(arrayOf("OK", "NONE", "", ""))
        facts.kind == XrFrameKind.OK && facts.state == XrFrameSessionState.NONE &&
            !facts.stateChanged
    }
    check("frame events parse unknown state is error") {
        val facts = parseNativeFrameEvents(arrayOf("OK", "BOGUS", "", ""))
        facts.kind == XrFrameKind.ERROR && facts.state == XrFrameSessionState.NONE
    }
    check("frame events parse malformed fails") {
        val facts = parseNativeFrameEvents(arrayOf("OK", "NONE"))
        facts.kind == XrFrameKind.ERROR && facts.reason.isNotEmpty()
    }
    check("loader-missing frame bridge") {
        val bridge = LoaderMissingXrFrameBridge
        !bridge.createSpaces().ok && bridge.destroySpaces().ok &&
            bridge.waitFrame().kind == XrFrameKind.LOADER_MISSING &&
            bridge.locateViews(1L).kind == XrFrameKind.LOADER_MISSING &&
            bridge.pollEvents().kind == XrFrameKind.LOADER_MISSING &&
            !bridge.endFrame(0, 0, true).ok
    }
    check("native frame flags follow create destroy") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces().ok && native.spacesCreated &&
            native.beginFrame().ok && native.frameBegun &&
            native.locateViews(123456789L).kind == XrFrameKind.OK &&
            native.endFrame(7, 9, true).ok && !native.frameBegun &&
            native.destroySpaces().ok && !native.spacesCreated &&
            bridge.createCalls == 1 && bridge.beginCalls == 1 &&
            bridge.locateCalls == 1 && bridge.endCalls == 1 &&
            bridge.destroyCalls == 1
    }
    check("native frame guards reject caller bugs without a native call") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        val waitBefore = native.waitFrame()
        val beginBefore = native.beginFrame()
        val locateBefore = native.locateViews(1L)
        val endBefore = native.endFrame(0, 0, true)
        val created = native.createSpaces()
        val endWithoutBegin = native.endFrame(0, 0, true)
        val secondCreate = native.createSpaces()
        val begun = native.beginFrame()
        val secondBegin = native.beginFrame()
        val destroyed = native.destroySpaces()
        waitBefore.kind == XrFrameKind.ERROR && !beginBefore.ok &&
            locateBefore.kind == XrFrameKind.ERROR && !endBefore.ok &&
            created.ok && !endWithoutBegin.ok && !secondCreate.ok &&
            begun.ok && !secondBegin.ok && destroyed.ok &&
            bridge.waitCalls == 0 && bridge.beginCalls == 1 &&
            bridge.locateCalls == 0 && bridge.endCalls == 0 &&
            bridge.createCalls == 1 && bridge.destroyCalls == 1 &&
            !native.spacesCreated && !native.frameBegun
    }
    check("quest session frame spaces require running") {
        val frameBridge = FakeFrameBridge()
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest 3", "Meta", runtime, true, true) },
            NativeXrSession(FakeSessionBridge(attachedFacts)),
            null,
            NativeXrFrame(frameBridge),
        )
        session.probeRuntime()
        var threw = false
        try {
            session.createFrameSpaces()
        } catch (_: IllegalStateException) {
            threw = true
        }
        threw && run {
            session.attachNativeSession()
            session.beginSession()
            session.state == XrSessionState.SESSION_RUNNING &&
                session.createFrameSpaces().ok && session.frameSpacesCreated &&
                frameBridge.createCalls == 1 &&
                session.destroyFrameSpaces().ok && !session.frameSpacesCreated
        }
    }
    check("frame loop renders one frame in order") {
        val events = mutableListOf<String>()
        val bridge = FakeFrameBridge(events = events)
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        events.clear()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int {
                events += "acquire-$eye"
                return if (eye == XrCameraRig.XrEye.LEFT) 7 else 9
            }

            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {
                events += "release-$eye-$imageIndex"
            }
        }
        var copied: Map<XrCameraRig.XrEye, XrSwapchainImage>? = null
        val copy = StereoFrameCopy { _, imgs ->
            events += "copy"
            copied = imgs
        }
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, eye -> events += "render-${eye.eye}" },
            images, copy,
        )
        val result = loop.runOnce()
        result == FrameLoopResult.RENDERED && loop.framesRendered == 1 &&
            loop.iterations == 1 &&
            events == listOf(
                "poll", "wait", "begin", "locate",
                "acquire-LEFT", "render-LEFT",
                "acquire-RIGHT", "render-RIGHT",
                "copy", "release-RIGHT-9", "release-LEFT-7",
                "end-layers-7-9",
            ) &&
            copied == mapOf(
                XrCameraRig.XrEye.LEFT to XrSwapchainImage(0, 7),
                XrCameraRig.XrEye.RIGHT to XrSwapchainImage(1, 9),
            ) &&
            bridge.lastEndLeft == 7 && bridge.lastEndRight == 9 &&
            bridge.lastEndHasLayers == true
    }
    check("frame loop empty frame when shouldRender false") {
        val events = mutableListOf<String>()
        val bridge = FakeFrameBridge(
            waitFacts = XrFrameWaitFacts(XrFrameKind.OK, false, 123456789L, 13_888_889L, "", null),
            events = events,
        )
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> events += "render" },
            object : SwapchainEyeImages {
                override fun acquireEye(eye: XrCameraRig.XrEye): Int {
                    events += "acquire-$eye"
                    return 0
                }

                override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {
                    events += "release-$eye"
                }
            },
        )
        val result = loop.runOnce()
        result == FrameLoopResult.EMPTY && loop.framesEmpty == 1 &&
            "render" !in events && "locate" !in events &&
            bridge.locateCalls == 0 && bridge.endCalls == 1 &&
            bridge.lastEndHasLayers == false
    }
    check("frame loop locate failure ends empty and continues") {
        val events = mutableListOf<String>()
        val bridge = FakeFrameBridge(events = events)
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        var locates = 0
        bridge.locateOverride = { _ ->
            if (locates++ == 0) {
                XrFrameViewsFacts(
                    XrFrameKind.ERROR,
                    doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
                    false, false, emptyList(), "locate lost", null,
                )
            } else {
                goodFrameViewsFacts()
            }
        }
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, eye -> events += "render-${eye.eye}" },
            object : SwapchainEyeImages {
                override fun acquireEye(eye: XrCameraRig.XrEye): Int =
                    if (eye == XrCameraRig.XrEye.LEFT) 7 else 9

                override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
            },
        )
        val first = loop.runOnce()
        val eventsAfterFirst = events.toList()
        val second = loop.runOnce()
        first == FrameLoopResult.FAILED && loop.framesFailed == 1 &&
            loop.lastFailure?.contains("locate lost") == true &&
            "render-LEFT" !in eventsAfterFirst && "render-RIGHT" !in eventsAfterFirst &&
            second == FrameLoopResult.RENDERED && loop.framesRendered == 1
    }
    check("frame loop invalid pose skips") {
        val events = mutableListOf<String>()
        val badViews = goodFrameViewsFacts().let { facts ->
            facts.copy(views = listOf(facts.views[0].copy(positionValid = false), facts.views[1]))
        }
        val bridge = FakeFrameBridge(locateFacts = badViews, events = events)
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> events += "render" },
            object : SwapchainEyeImages {
                override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
                override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
            },
        )
        val result = loop.runOnce()
        result == FrameLoopResult.SKIPPED && loop.framesSkipped == 1 &&
            "render" !in events && bridge.endCalls == 1 &&
            bridge.lastEndHasLayers == false
    }
    check("frame loop renderer throw ends empty and continues") {
        val events = mutableListOf<String>()
        val bridge = FakeFrameBridge(events = events)
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        var throwing = true
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, eye ->
                events += "render-${eye.eye}"
                if (throwing) throw RuntimeException("gpu down")
            },
            object : SwapchainEyeImages {
                override fun acquireEye(eye: XrCameraRig.XrEye): Int {
                    events += "acquire-$eye"
                    return if (eye == XrCameraRig.XrEye.LEFT) 7 else 9
                }

                override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {
                    events += "release-$eye-$imageIndex"
                }
            },
        )
        val first = loop.runOnce()
        throwing = false
        val second = loop.runOnce()
        first == FrameLoopResult.FAILED && loop.framesFailed == 1 &&
            loop.lastFailure?.contains("gpu down") == true &&
            events.contains("release-RIGHT-9") && events.contains("release-LEFT-7") &&
            second == FrameLoopResult.RENDERED && loop.framesRendered == 1
    }
    check("frame loop stopping event stops") {
        val bridge = FakeFrameBridge(
            eventsFacts = XrFrameEventsFacts(
                XrFrameKind.OK, XrFrameSessionState.STOPPING, true, "", null,
            ),
        )
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            object : SwapchainEyeImages {
                override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
                override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
            },
        )
        val result = loop.runOnce()
        result == FrameLoopResult.STOPPED && bridge.waitCalls == 0 &&
            loop.stopReason?.contains("STOPPING") == true
    }
    check("frame loop wait failure stops") {
        val bridge = FakeFrameBridge(
            waitFacts = XrFrameWaitFacts(
                XrFrameKind.ERROR, false, 0L, 0L, "session lost", -2,
            ),
        )
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            object : SwapchainEyeImages {
                override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
                override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
            },
        )
        val result = loop.runOnce()
        result == FrameLoopResult.STOPPED && bridge.beginCalls == 0 &&
            bridge.endCalls == 0 && loop.stopReason?.contains("session lost") == true
    }
    check("frame loop end failure stops") {
        val bridge = FakeFrameBridge(
            endFacts = XrFrameCallFacts(false, "xrEndFrame failed", -2),
        )
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            object : SwapchainEyeImages {
                override fun acquireEye(eye: XrCameraRig.XrEye): Int =
                    if (eye == XrCameraRig.XrEye.LEFT) 7 else 9

                override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
            },
        )
        val result = loop.runOnce()
        result == FrameLoopResult.STOPPED && loop.framesFailed == 1 &&
            loop.stopReason?.contains("end failed") == true
    }
    check("frame loop run renders three frames") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            object : SwapchainEyeImages {
                override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
                override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
            },
        )
        val result = loop.run(3)
        result == FrameLoopResult.RENDERED && loop.framesRendered == 3 &&
            loop.iterations == 3 && bridge.waitCalls == 3
    }
    check("frame loop requestStop stops run") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            object : SwapchainEyeImages {
                override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
                override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
            },
        )
        loop.requestStop()
        val result = loop.run()
        result == FrameLoopResult.STOPPED && loop.iterations == 1 &&
            loop.framesRendered == 0 && bridge.waitCalls == 0
    }

    // --- 17. M2 world sync: vendored world files + the pure sync engine.
    check("world PrimVolume blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/PrimVolume.kt").readBytes()
        gitBlobSha(bytes) == "60d059b526da129074bb780cd05edb3e4c96f55c"
    }
    check("world Objects blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/Objects.kt").readBytes()
        gitBlobSha(bytes) == "7f95056699605ea908e1331066f071f32b0370a5"
    }
    check("world Math blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/Math.kt").readBytes()
        gitBlobSha(bytes) == "db1c125cd75eb940db82198c8d18eac5b29a13a5"
    }
    check("world TextureEntry blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/TextureEntry.kt").readBytes()
        gitBlobSha(bytes) == "831bfba9840021e5aea13454370851a84f6bac84"
    }
    check("world LightParams blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/LightParams.kt").readBytes()
        gitBlobSha(bytes) == "906aa1181e1267bf2b0758c8792250770f1390a3"
    }
    check("world Particles blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/Particles.kt").readBytes()
        gitBlobSha(bytes) == "90a7e20aa8767bbad8331c7f4bc224c9df8e1d61"
    }
    check("world ObjectMedia blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/ObjectMedia.kt").readBytes()
        gitBlobSha(bytes) == "acbbb16a3a750dcb1ef5876d27ea0f41b50b0f1d"
    }
    check("world MediaPlayback blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/MediaPlayback.kt").readBytes()
        gitBlobSha(bytes) == "bfef08417058aa745ac563d7295fba73fa9c69e4"
    }
    check("world DynamicPrimEffects blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/DynamicPrimEffects.kt").readBytes()
        gitBlobSha(bytes) == "cb724ac35073b6cdabc5d88d2f798ef1e339eb9f"
    }
    check("world Llsd blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/llsd/Llsd.kt").readBytes()
        gitBlobSha(bytes) == "7742de48e54c515a163b1c8963024716f6051f13"
    }
    check("world LlsdBinary blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/llsd/LlsdBinary.kt").readBytes()
        gitBlobSha(bytes) == "cb5b896043111ac82df657755f9b3c7445767588"
    }
    check("world Geometry blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/viewer/world/Geometry.kt").readBytes()
        gitBlobSha(bytes) == "24954de187616d994e424f87767b710251b10457"
    }
    check("world prim.filamat blob sha") {
        val bytes = File(seed, "app/src/main/assets/materials/prim.filamat").readBytes()
        gitBlobSha(bytes) == "b68fee75b349caa13cbc380e63c6bfa26382f4ec"
    }
    check("world prim_blend.filamat blob sha") {
        val bytes = File(seed, "app/src/main/assets/materials/prim_blend.filamat").readBytes()
        gitBlobSha(bytes) == "b3307cf69ab35fa1627c1c4a289c53c0d192c310"
    }
    check("mesh LlMesh blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/LlMesh.kt").readBytes()
        gitBlobSha(bytes) == "d32a823b2e54921be1b239abe130e64aa8a17539"
    }
    check("mesh AvatarSkeleton blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/AvatarSkeleton.kt").readBytes()
        gitBlobSha(bytes) == "32ee2538b27a45ee0314b1d8d760a5620586ebfd"
    }
    check("mesh AvatarRig blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/AvatarRig.kt").readBytes()
        gitBlobSha(bytes) == "2fa5a99efefe67e829a2494c35cd87c52f84f810"
    }
    check("mesh AvatarBodyMesh blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/AvatarBodyMesh.kt").readBytes()
        gitBlobSha(bytes) == "34bca6877034a70d66306c12151a0012b456623d"
    }
    check("mesh AnimationPlayer blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/AnimationPlayer.kt").readBytes()
        gitBlobSha(bytes) == "7581e381954b35f1c8977b0c728b59b4f3e5db40"
    }
    check("mesh AnimConstraints blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/AnimConstraints.kt").readBytes()
        gitBlobSha(bytes) == "f1e912a8192983b3c473906b90045badc09671cc"
    }
    check("mesh VisualParams blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/VisualParams.kt").readBytes()
        gitBlobSha(bytes) == "6f3c5b263fabc17ac9b21b61703200843737f0c1"
    }
    check("mesh AnimDecoder blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/AnimDecoder.kt").readBytes()
        gitBlobSha(bytes) == "336fa52da6ab9d5bfa3926b8ef1e0bffdbec950c"
    }
    check("mesh DiskByteCache blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/cache/DiskByteCache.kt").readBytes()
        gitBlobSha(bytes) == "73cd99ffb6236aebd698d747cc0f987e81a8074a"
    }
    check("mesh CapabilityAssetCache blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/net/CapabilityAssetCache.kt").readBytes()
        gitBlobSha(bytes) == "6fd12da6b727220f0cded13c04cb39968e2df7e4"
    }

    // World-sync helpers: fake snapshots over the vendored scene types.
    fun primObj(
        localId: Long, x: Float, y: Float, z: Float,
        params: PrimParams = PrimParams(), scale: Vec3 = Vec3(0.5f, 0.5f, 0.5f),
        parentId: Long = 0, pcode: Int = PCode.PRIM,
        sculpt: SculptInfo? = null, textures: TextureEntry? = null,
    ) = SimObject(
        localId = localId, position = Vec3(x, y, z), rotation = Quat.IDENTITY,
        params = params, scale = scale, parentId = parentId, pcode = pcode,
        sculpt = sculpt, textures = textures,
    )
    fun avatarObj(localId: Long, x: Float, y: Float, z: Float) = SimObject(
        localId = localId, position = Vec3(x, y, z), rotation = Quat.IDENTITY,
        pcode = PCode.AVATAR, scale = Vec3(0.5f, 0.5f, 0.5f),
    )
    fun trunkEnv(waterHeight: Float = 20f) = WorldEnvironment(
        sky = floatArrayOf(0.36f, 0.56f, 0.86f),
        lightDir = floatArrayOf(0.4f, 0.3f, 0.85f),
        lightColor = floatArrayOf(0.8f, 0.78f, 0.72f),
        ambient = floatArrayOf(0.35f, 0.38f, 0.45f),
        waterHeight = waterHeight,
    )
    fun snap(objects: List<SimObject>, version: Long, env: WorldEnvironment? = null) =
        WorldSnapshot(objects, env, version)
    val head = floatArrayOf(0f, 0f, 30f)
    val t0 = 1_000_000_000L

    check("world prim volume builds faces") {
        val mesh = PrimVolume.build(PrimParams())
        mesh.faces.isNotEmpty() && mesh.faces.all { it.vertexCount > 0 && it.indices.isNotEmpty() } &&
            mesh.faces.all { it.positions.size == it.vertexCount * 3 && it.normals.size == it.vertexCount * 3 }
    }
    check("world avatar shape builds faces") {
        PrimVolume.build(WorldSync.AVATAR_SHAPE).faces.isNotEmpty()
    }
    check("world geometry transform identity") {
        val m = Geometry.transform(0f, 0f, 0f, 0f, 0f, 0f, 1f, 1f, 1f, 1f)
        m[0] == 1f && m[5] == 1f && m[10] == 1f && m[15] == 1f &&
            m[1] == 0f && m[4] == 0f && m[12] == 0f && m[13] == 0f && m[14] == 0f
    }
    check("world geometry transform translation and scale") {
        val m = Geometry.transform(10f, 20f, 30f, 0f, 0f, 0f, 1f, 0.5f, 2f, 3f)
        m[12] == 10f && m[13] == 20f && m[14] == 30f &&
            m[0] == 0.5f && m[5] == 2f && m[10] == 3f && m[15] == 1f
    }
    check("world geometry transform 90-degree yaw") {
        val s = sqrt(0.5f)
        val m = Geometry.transform(0f, 0f, 0f, 0f, 0f, s, s, 1f, 1f, 1f)
        abs(m[0]) < 1e-5f && abs(m[1] - 1f) < 1e-5f &&
            abs(m[4] + 1f) < 1e-5f && abs(m[5]) < 1e-5f && m[10] == 1f
    }
    check("world sync empty snapshot") {
        val sync = WorldSync()
        val plan = sync.sync(snap(emptyList(), 1), head, t0)
        plan.synced && plan.creates.isEmpty() && plan.updates.isEmpty() && plan.destroys.isEmpty() &&
            plan.stats.objectsInRegion == 0 && plan.stats.drawn == 0
    }
    check("world sync one prim creates with its faces") {
        val sync = WorldSync()
        val obj = primObj(1, 10f, 20f, 30f)
        val plan = sync.sync(snap(listOf(obj), 1), head, t0)
        plan.synced && plan.creates.size == 1 &&
            plan.creates[0].faces.faces.size == PrimVolume.build(PrimParams()).faces.size &&
            plan.creates[0].transform[12] == 10f && plan.creates[0].transform[13] == 20f &&
            plan.creates[0].transform[14] == 30f && plan.creates[0].transform[0] == 0.5f &&
            plan.stats.drawn == 1 && plan.stats.objectsInRegion == 1
    }
    check("world sync throttles same version inside interval") {
        val sync = WorldSync()
        val obj = primObj(1, 10f, 20f, 30f)
        sync.sync(snap(listOf(obj), 1), head, t0)
        val plan = sync.sync(snap(listOf(obj), 1), head, t0 + 100_000_000L)
        !plan.synced && plan.creates.isEmpty() && plan.updates.isEmpty() && plan.destroys.isEmpty()
    }
    check("world sync same version after interval re-syncs without rebuilding") {
        val sync = WorldSync()
        val obj = primObj(1, 10f, 20f, 30f)
        sync.sync(snap(listOf(obj), 1), head, t0)
        val plan = sync.sync(snap(listOf(obj), 1), head, t0 + 600_000_000L)
        plan.synced && plan.creates.isEmpty() && plan.updates.isEmpty() && plan.destroys.isEmpty() &&
            plan.stats.drawn == 1
    }
    check("world sync version bump unchanged rebuilds nothing") {
        val sync = WorldSync()
        val obj = primObj(1, 10f, 20f, 30f)
        sync.sync(snap(listOf(obj), 1), head, t0)
        val plan = sync.sync(snap(listOf(obj), 2), head, t0)
        plan.synced && plan.creates.isEmpty() && plan.updates.isEmpty() && plan.destroys.isEmpty()
    }
    check("world sync motion only moves") {
        val sync = WorldSync()
        sync.sync(snap(listOf(primObj(1, 10f, 20f, 30f)), 1), head, t0)
        val plan = sync.sync(snap(listOf(primObj(1, 11f, 20f, 30f)), 2), head, t0)
        plan.creates.isEmpty() && plan.destroys.isEmpty() && plan.updates.size == 1 &&
            plan.updates[0].localId == 1L && plan.updates[0].transform[12] == 11f
    }
    check("world sync param change rebuilds") {
        val sync = WorldSync()
        sync.sync(snap(listOf(primObj(1, 10f, 20f, 30f)), 1), head, t0)
        val changed = primObj(1, 10f, 20f, 30f, params = PrimParams(profileCurve = 0))
        val plan = sync.sync(snap(listOf(changed), 2), head, t0)
        plan.destroys == listOf(1L) && plan.creates.size == 1 && plan.updates.isEmpty() &&
            plan.stats.drawn == 1
    }
    check("world sync removed object destroys") {
        val sync = WorldSync()
        sync.sync(snap(listOf(primObj(1, 10f, 20f, 30f), primObj(2, 12f, 20f, 30f)), 1), head, t0)
        val plan = sync.sync(snap(listOf(primObj(2, 12f, 20f, 30f)), 2), head, t0)
        plan.destroys == listOf(1L) && plan.creates.isEmpty() && plan.stats.drawn == 1
    }
    check("world sync distance cull") {
        val sync = WorldSync()
        val far = primObj(1, 200f, 0f, 30f)
        val plan = sync.sync(snap(listOf(far), 1), head, t0)
        plan.creates.isEmpty() && plan.stats.culled == 1 && plan.stats.drawn == 0
    }
    check("world sync draw distance edge") {
        val sync = WorldSync()
        val atEdge = primObj(1, 128f, 0f, 30f)
        val justPast = primObj(2, 129f, 0f, 30f)
        val plan = sync.sync(snap(listOf(atEdge, justPast), 1), head, t0)
        plan.creates.size == 1 && plan.creates[0].obj.localId == 1L && plan.stats.culled == 1
    }
    check("world sync create cap defers rest to next sync") {
        val sync = WorldSync()
        val objs = (1..50).map { primObj(it.toLong(), (it % 10).toFloat() * 3f, (it / 10).toFloat() * 3f, 30f) }
        val first = sync.sync(snap(objs, 1), head, t0)
        val second = sync.sync(snap(objs, 2), head, t0)
        val third = sync.sync(snap(objs, 3), head, t0)
        first.creates.size == 40 && second.creates.size == 10 && third.creates.isEmpty() &&
            first.destroys.isEmpty() && second.destroys.isEmpty() && sync.drawnCount == 50
    }
    check("world sync max objects cap") {
        val sync = WorldSync()
        val objs = (1..1005).map {
            primObj(it.toLong(), (it % 32).toFloat() * 3f, (it / 32).toFloat() * 3f, 30f)
        }
        var version = 1L
        var plan = sync.sync(snap(objs, version), head, t0)
        while (plan.creates.isNotEmpty()) {
            version++
            plan = sync.sync(snap(objs, version), head, t0)
        }
        sync.drawnCount == 1000 && plan.stats.drawn == 1000 && plan.stats.objectsInRegion == 1005
    }
    check("world sync avatar placeholder") {
        val sync = WorldSync()
        val av = avatarObj(7, 5f, 5f, 30f)
        val plan = sync.sync(snap(listOf(av), 1), head, t0)
        plan.creates.size == 1 &&
            plan.creates[0].faces.faces.size == PrimVolume.build(WorldSync.AVATAR_SHAPE).faces.size &&
            plan.creates[0].transform[0] == 0.55f && plan.creates[0].transform[5] == 0.55f &&
            plan.creates[0].transform[10] == 1.8f && plan.stats.avatars == 1 &&
            sync.signature(av) == 0x41564154
    }
    check("world sync mesh sculpt pending not drawn") {
        val sync = WorldSync()
        val mesh = primObj(1, 10f, 20f, 30f, sculpt = SculptInfo(UUID.randomUUID(), 5))
        val plan = sync.sync(snap(listOf(mesh), 1), head, t0)
        plan.creates.isEmpty() && plan.stats.meshesPending == 1 && plan.stats.meshesFailed == 0
    }
    check("world sync sculpt map skipped") {
        val sync = WorldSync()
        val sculpt = primObj(1, 10f, 20f, 30f, sculpt = SculptInfo(UUID.randomUUID(), 1))
        val plan = sync.sync(snap(listOf(sculpt), 1), head, t0)
        plan.creates.isEmpty() && plan.stats.sculptsSkipped == 1
    }
    check("world sync non-prim without sculpt skipped silently") {
        val sync = WorldSync()
        val tree = primObj(1, 10f, 20f, 30f, pcode = PCode.TREE)
        val plan = sync.sync(snap(listOf(tree), 1), head, t0)
        plan.creates.isEmpty() && plan.stats.meshesPending == 0 && plan.stats.sculptsSkipped == 0
    }
    check("world sync parented object skipped as attachment") {
        val sync = WorldSync()
        val attached = primObj(1, 10f, 20f, 30f, parentId = 9)
        val plan = sync.sync(snap(listOf(attached), 1), head, t0)
        plan.creates.isEmpty() && plan.stats.attachmentsSkipped == 1
    }
    check("world sync environment change flag") {
        val sync = WorldSync()
        val first = sync.sync(snap(listOf(primObj(1, 10f, 20f, 30f)), 1, trunkEnv()), head, t0)
        val same = sync.sync(snap(listOf(primObj(1, 10f, 20f, 30f)), 2, trunkEnv()), head, t0)
        val changedEnv = trunkEnv().copy(sky = floatArrayOf(0.1f, 0.1f, 0.2f))
        val changed = sync.sync(snap(listOf(primObj(1, 10f, 20f, 30f)), 3, changedEnv), head, t0)
        first.environmentChanged && first.environment != null &&
            !same.environmentChanged && changed.environmentChanged
    }
    check("world sync signature follows texture change") {
        val sync = WorldSync()
        val plain = primObj(1, 10f, 20f, 30f)
        val red = FaceAppearance(UUID(0, 0), floatArrayOf(1f, 0f, 0f, 1f), 1f, 1f, 0f)
        val textured = primObj(
            1, 10f, 20f, 30f,
            textures = TextureEntry(red, emptyMap()),
        )
        sync.signature(plain) == sync.signature(plain) &&
            sync.signature(plain) != sync.signature(textured)
    }
    check("world sync face appearance rules") {
        val red = FaceAppearance(UUID(0, 0), floatArrayOf(1f, 0f, 0f, 1f), 1f, 1f, 0f)
        val textured = primObj(1, 10f, 20f, 30f, textures = TextureEntry(red, emptyMap()))
        faceAppearance(textured, 0) == red &&
            faceAppearance(avatarObj(2, 0f, 0f, 30f), 0) == null &&
            faceAppearance(primObj(3, 0f, 0f, 30f), 0) == null &&
            WHITE_APPEARANCE.color[0] == 1f && AVATAR_APPEARANCE.color[0] == 0.85f
    }
    check("world sync negative scale passes through") {
        val sync = WorldSync()
        val flipped = primObj(1, 10f, 20f, 30f, scale = Vec3(-2f, 0.5f, 0.5f))
        val plan = sync.sync(snap(listOf(flipped), 1), head, t0)
        plan.creates.size == 1 && plan.creates[0].transform[0] == -2f
    }
    check("world sync head position must be 3 components") {
        val sync = WorldSync()
        try {
            sync.sync(snap(emptyList(), 1), floatArrayOf(0f, 0f), t0)
            false
        } catch (e: IllegalArgumentException) {
            true
        }
    }
    check("world sync re-add after destroy creates again") {
        val sync = WorldSync()
        sync.sync(snap(listOf(primObj(1, 10f, 20f, 30f)), 1), head, t0)
        sync.sync(snap(emptyList(), 2), head, t0)
        val plan = sync.sync(snap(listOf(primObj(1, 10f, 20f, 30f)), 3), head, t0)
        plan.creates.size == 1 && plan.destroys.isEmpty() && plan.stats.drawn == 1
    }
    check("world sync two identical prims share cached faces") {
        val sync = WorldSync()
        val a = primObj(1, 10f, 20f, 30f)
        val b = primObj(2, 14f, 20f, 30f)
        val plan = sync.sync(snap(listOf(a, b), 1), head, t0)
        plan.creates.size == 2 &&
            plan.creates[0].faces.faces.size == plan.creates[1].faces.faces.size &&
            sync.signature(a) == sync.signature(b)
    }

    // --- 18. M2 session feed: vendored wire/scene files + ViewerSession.
    check("feed SceneStore blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/SceneStore.kt").readBytes()
        gitBlobSha(bytes) == "9017d9e3d0b75cbd6e458b51d4a6a8036eef6ace"
    }
    check("feed ObjectDecoder blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/ObjectDecoder.kt").readBytes()
        gitBlobSha(bytes) == "ef9ccce0834bbaab14ecead4fa71c44907681285"
    }
    check("feed AvatarAppearance blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/AvatarAppearance.kt").readBytes()
        gitBlobSha(bytes) == "9746945b82370875f47ddd3f899432c56cf2e272"
    }
    check("feed GltfMaterial blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/GltfMaterial.kt").readBytes()
        gitBlobSha(bytes) == "45df5f9fc70fed27612d398df44b4b1860507849"
    }
    check("feed AttachmentPoint blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/AttachmentPoint.kt").readBytes()
        gitBlobSha(bytes) == "4a679771f4e21a49789ca330b52ad2da8726e7af"
    }
    check("feed Wire blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/net/Wire.kt").readBytes()
        gitBlobSha(bytes) == "7e5dacc19513386ddc46866b6a57522e147cb905"
    }
    check("feed Circuit blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/net/Circuit.kt").readBytes()
        gitBlobSha(bytes) == "ea11bc736314ca2d48af995d051414dc0f5b449b"
    }
    check("feed Messages blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/net/Messages.kt").readBytes()
        gitBlobSha(bytes) == "1e2567bd081c742e8b372fd47087b304da91ae64"
    }
    check("feed message ids distinct") {
        val ids = listOf(
            Msg.ObjectUpdate, Msg.ObjectUpdateCompressed, Msg.ObjectUpdateCached,
            Msg.ImprovedTerseObjectUpdate, Msg.KillObject,
        )
        ids.toSet().size == ids.size
    }
    check("feed wire round trip") {
        val id = UUID.fromString("11111111-2222-3333-4444-555555555555")
        val bytes = WireWriter()
            .u8(7).u16(513).u32(70000L).f32(1.5f).uuid(id)
            .vec3(1f, 2f, 3f).str1("hi").bin2(byteArrayOf(9, 8, 7))
            .toByteArray()
        val r = app.linkpoint.core.net.WireReader(bytes)
        r.u8() == 7 && r.u16() == 513 && r.u32() == 70000L && r.f32() == 1.5f &&
            r.uuid() == id && r.vec3().contentEquals(floatArrayOf(1f, 2f, 3f)) &&
            r.str1() == "hi" && r.bin2().contentEquals(byteArrayOf(9, 8, 7))
    }
    check("feed override payload constructs") {
        val payload = OverridePayload(1, listOf(0 to MaterialOverride(baseColor = floatArrayOf(1f, 0f, 0f, 1f))))
        payload.localId == 1 && payload.faces.size == 1 &&
            payload.faces[0].second.baseColor?.contentEquals(floatArrayOf(1f, 0f, 0f, 1f)) == true
    }

    // Session-feed helpers: real simulator bytes via the vendored wire writer.
    /** A minimal 60-byte motion block: position + identity rotation. */
    fun motionBlock60(x: Float, y: Float, z: Float): ByteArray {
        val w = WireWriter().vec3(x, y, z)
        repeat(24) { w.u8(0) } // velocity + acceleration (skipped by the decoder)
        w.f32(0f); w.f32(0f); w.f32(0f) // packed quat (0,0,0) -> identity
        repeat(12) { w.u8(0) } // angular velocity (unread by the decoder)
        return w.toByteArray()
    }
    /** A minimal ObjectUpdate (Full) body for one object, per ObjectDecoder.full. */
    fun objectUpdateFull(
        localId: Long, fullId: UUID, x: Float, y: Float, z: Float,
        parentId: Long = 0, pcode: Int = PCode.PRIM,
    ): ByteArray {
        val w = WireWriter()
        w.u64(0L); w.u16(0); w.u8(1)
        w.u32(localId); w.u8(0) // state: not attached
        w.uuid(fullId); w.u32(0L) // crc (ignored by the decoder)
        w.u8(pcode); w.u8(0); w.u8(0) // pcode + two ignored bytes
        w.vec3(0.5f, 0.5f, 0.5f) // scale
        w.bin1(motionBlock60(x, y, z)) // motion
        w.u32(parentId); w.u32(0L) // parent, update flags
        w.u8(0); w.u8(0) // pathCurve, profileCurve
        w.u16(0); w.u16(50000) // pathBegin, pathEnd
        w.u8(100); w.u8(100) // pathScaleX/Y -> 1.0
        w.u8(0); w.u8(0) // shearX/Y
        w.u8(0); w.u8(0); w.u8(0) // twist, twistBegin, radius
        w.u8(0); w.u8(0) // taperX/Y
        w.u8(0); w.u8(0) // revolutions, skew
        w.u16(0); w.u16(50000); w.u16(0) // profileBegin, profileEnd, hollow
        w.bin2(ByteArray(0)) // texture entry (empty -> null)
        w.bin1(ByteArray(0)) // texture anim
        w.bin2(ByteArray(0)); w.bin2(ByteArray(0)) // name values, data
        w.str1(""); w.bytes(ByteArray(4)) // text, text colour
        w.str1("") // media url
        w.bin1(ByteArray(0)) // particle system
        w.bin1(ByteArray(0)) // extra params
        w.uuid(UUID(0, 0)); w.uuid(UUID(0, 0)) // sound id, sound owner
        w.f32(0f); w.u8(0); w.f32(0f) // sound gain, flags, radius
        w.u8(0); w.vec3(0f, 0f, 0f); w.vec3(0f, 0f, 0f) // joint
        return w.toByteArray()
    }
    /** A minimal ImprovedTerseObjectUpdate body moving one object. */
    fun terseUpdate(localId: Long, x: Float, y: Float, z: Float): ByteArray {
        val d = WireWriter()
        d.u32(localId); d.u8(0); d.u8(0) // state, not an avatar
        d.vec3(x, y, z)
        repeat(6) { d.u8(0) } // velocity (compressed, skipped)
        d.u16(32768); d.u16(32768); d.u16(32768); d.u16(65535) // quat ~= identity
        val w = WireWriter()
        w.u64(0L); w.u16(0); w.u8(1)
        w.bin1(d.toByteArray()); w.bin2(ByteArray(0))
        return w.toByteArray()
    }
    fun feedSession() = ViewerSession(
        "Test Resident",
        "11111111-2222-3333-4444-555555555555",
    )

    check("feed session starts connected with login facts") {
        val s = feedSession()
        s.state == ViewerSessionState.CONNECTED &&
            s.avatarName == "Test Resident" &&
            s.agentId == "11111111-2222-3333-4444-555555555555" &&
            s.agentUuid == UUID.fromString("11111111-2222-3333-4444-555555555555") &&
            s.store.size == 0 && s.store.version == 0L
    }
    check("feed session unparseable agent id is null uuid") {
        ViewerSession("Test Resident", "not-a-uuid").agentUuid == null
    }
    check("feed session empty snapshot") {
        val s = feedSession()
        val snap = s.snapshotProvider.snapshot()
        snap != null && snap.objects.isEmpty() && snap.version == 0L && snap.environment == null
    }
    check("feed full ObjectUpdate ingests a prim") {
        val s = feedSession()
        val id = UUID.fromString("22222222-3333-4444-5555-666666666666")
        val need = s.process(Received(Msg.ObjectUpdate, objectUpdateFull(1, id, 10f, 20f, 30f)))
        need.isEmpty() && s.store.size == 1 && s.store.version == 1L &&
            s.store.get(1)?.let { it.position == Vec3(10f, 20f, 30f) && it.pcode == PCode.PRIM } == true &&
            s.snapshot()?.let { it.objects.size == 1 && it.objects[0].localId == 1L && it.version == 1L } == true
    }
    check("feed full ObjectUpdate avatar is found as own avatar") {
        val s = feedSession()
        val agent = UUID.fromString("11111111-2222-3333-4444-555555555555")
        s.process(Received(Msg.ObjectUpdate, objectUpdateFull(7, agent, 5f, 5f, 30f, pcode = PCode.AVATAR)))
        val av = s.ownAvatar()
        av != null && av.localId == 7L && av.isAvatar &&
            s.snapshot()?.objects?.any { it.localId == 7L } == true
    }
    check("feed linkset child resolves to world transform") {
        val s = feedSession()
        val parentId = UUID.fromString("33333333-4444-5555-6666-777777777777")
        val childId = UUID.fromString("44444444-5555-6666-7777-888888888888")
        s.process(Received(Msg.ObjectUpdate, objectUpdateFull(10, parentId, 10f, 0f, 20f)))
        s.process(Received(Msg.ObjectUpdate, objectUpdateFull(11, childId, 1f, 0f, 0f, parentId = 10)))
        val snap = s.snapshot()
        // The store keeps the parent-relative position; the snapshot resolves it.
        s.store.get(11)?.position == Vec3(1f, 0f, 0f) &&
            snap?.objects?.firstOrNull { it.localId == 11L }?.position == Vec3(11f, 0f, 20f) &&
            snap.objects.firstOrNull { it.localId == 10L }?.position == Vec3(10f, 0f, 20f)
    }
    check("feed broken chain dropped until parent arrives") {
        val s = feedSession()
        val parentId = UUID.fromString("33333333-4444-5555-6666-777777777777")
        val childId = UUID.fromString("44444444-5555-6666-7777-888888888888")
        s.process(Received(Msg.ObjectUpdate, objectUpdateFull(11, childId, 1f, 0f, 0f, parentId = 10)))
        val before = s.snapshot()
        s.process(Received(Msg.ObjectUpdate, objectUpdateFull(10, parentId, 10f, 0f, 20f)))
        val after = s.snapshot()
        s.store.size == 2 &&
            before?.objects?.none { it.localId == 11L } == true &&
            after?.objects?.firstOrNull { it.localId == 11L }?.position == Vec3(11f, 0f, 20f)
    }
    check("feed terse motion moves an object") {
        val s = feedSession()
        val id = UUID.fromString("22222222-3333-4444-5555-666666666666")
        s.process(Received(Msg.ObjectUpdate, objectUpdateFull(1, id, 10f, 20f, 30f)))
        val need = s.process(Received(Msg.ImprovedTerseObjectUpdate, terseUpdate(1, 11f, 20f, 30f)))
        need.isEmpty() && s.store.get(1)?.position == Vec3(11f, 20f, 30f)
    }
    check("feed terse motion for unknown object asks for full") {
        val s = feedSession()
        val need = s.process(Received(Msg.ImprovedTerseObjectUpdate, terseUpdate(9, 11f, 20f, 30f)))
        need == listOf(9L) && s.store.size == 0
    }
    check("feed kill removes an object") {
        val s = feedSession()
        val id = UUID.fromString("22222222-3333-4444-5555-666666666666")
        s.process(Received(Msg.ObjectUpdate, objectUpdateFull(1, id, 10f, 20f, 30f)))
        val body = WireWriter().u8(1).u32(1L).toByteArray()
        val need = s.process(Received(Msg.KillObject, body))
        need.isEmpty() && s.store.size == 0 && s.store.get(1) == null &&
            s.snapshot()?.objects?.isEmpty() == true
    }
    check("feed cached asks for full ids") {
        val s = feedSession()
        val body = WireWriter().u64(0L).u16(0).u8(2)
            .u32(5L).u32(0L).u32(0L).u32(6L).u32(0L).u32(0L).toByteArray()
        s.process(Received(Msg.ObjectUpdateCached, body)) == listOf(5L, 6L)
    }
    check("feed unknown message id ignored") {
        val s = feedSession()
        val before = s.store.version
        s.process(Received(999999, byteArrayOf(1, 2, 3))).isEmpty() && s.store.version == before
    }
    check("feed truncated body dropped") {
        val s = feedSession()
        val before = s.store.version
        // The decoder drops the malformed body (empty need, no
        // object), but the store still bumps its version on every
        // message in the object set — the trunk's `process`
        // increments after the decode loop, dropped or not — so
        // the next snapshot re-syncs with unchanged objects.
        s.process(Received(Msg.ObjectUpdate, byteArrayOf(1, 2))).isEmpty() &&
            s.store.version == before + 1 && s.store.size == 0
    }
    check("feed environment applies to snapshot") {
        val s = feedSession()
        val env = trunkEnv(waterHeight = 21f)
        s.applyEnvironment(env)
        val snap = s.snapshot()
        snap?.environment == env && s.store.version == 0L
    }
    check("feed clearWorld forgets the region's objects") {
        val s = feedSession()
        val id = UUID.fromString("22222222-3333-4444-5555-666666666666")
        s.process(Received(Msg.ObjectUpdate, objectUpdateFull(1, id, 10f, 20f, 30f)))
        val env = trunkEnv(waterHeight = 21f)
        s.applyEnvironment(env)
        s.clearWorld()
        // The old region's objects are gone, the session stays
        // CONNECTED with its snapshot live, and the environment
        // stands until the new region's fetch replaces it (the
        // trunk's enterSimulator clears the scene, not the sky).
        s.state == ViewerSessionState.CONNECTED && s.store.size == 0 &&
            s.snapshot()?.objects?.isEmpty() == true && s.snapshot()?.environment == env
    }
    check("feed disconnect clears and nulls") {
        val s = feedSession()
        val id = UUID.fromString("22222222-3333-4444-5555-666666666666")
        s.process(Received(Msg.ObjectUpdate, objectUpdateFull(1, id, 10f, 20f, 30f)))
        s.applyEnvironment(trunkEnv())
        s.disconnect()
        s.state == ViewerSessionState.DISCONNECTED &&
            s.snapshot() == null && s.snapshotProvider.snapshot() == null &&
            s.store.size == 0 && s.environment == null &&
            s.process(Received(Msg.ObjectUpdate, objectUpdateFull(2, id, 1f, 1f, 1f))).isEmpty() &&
            s.store.size == 0
    }
    check("feed disconnect is idempotent and ignores environment") {
        val s = feedSession()
        s.disconnect()
        s.disconnect()
        s.applyEnvironment(trunkEnv())
        s.state == ViewerSessionState.DISCONNECTED && s.environment == null && s.snapshot() == null
    }
    check("feed snapshot drives world sync") {
        val s = feedSession()
        val id = UUID.fromString("22222222-3333-4444-5555-666666666666")
        s.process(Received(Msg.ObjectUpdate, objectUpdateFull(1, id, 10f, 20f, 30f)))
        val snap = s.snapshot()!!
        val sync = WorldSync()
        val plan = sync.sync(snap, head, t0)
        plan.synced && plan.creates.size == 1 && plan.creates[0].obj.localId == 1L &&
            plan.creates[0].transform[12] == 10f && plan.stats.drawn == 1
    }

    // --- 19. M2 region connect: login reply -> handshake -> Circuit -> live flow into the session.
    fun connectFacts() = RegionFacts(
        "127.0.0.1", 9000, 12345, "http://127.0.0.1:9000/seed",
        UUID.fromString("22222222-2222-2222-2222-222222222222"),
        UUID.fromString("11111111-1111-1111-1111-111111111111"),
    )
    fun connectScope() = CoroutineScope(Dispatchers.Default + SupervisorJob())
    fun connectFactory(
        created: MutableList<FakeRegionCircuit>,
        mode: FakeRegionCircuit.ReplyMode = FakeRegionCircuit.ReplyMode.NORMAL,
    ): (CoroutineScope, String, Int) -> RegionCircuit =
        { _, h, p ->
            // One handle per circuit, counting from the first
            // circuit's 987654321 — the existing checks pin that
            // value for the first connect, and a re-enter must
            // land on a different handle to prove it moved.
            FakeRegionCircuit(mode, h, p, 987654321L + created.size).also { created += it }
        }

    check("connect login region facts map to RegionFacts") {
        val facts = RegionFacts.fromLogin(
            LoginRegionFacts("127.0.0.1", 9000, 12345, "http://127.0.0.1:9000/seed", "22222222-2222-2222-2222-222222222222"),
            "11111111-1111-1111-1111-111111111111",
        )
        facts == connectFacts() &&
            RegionFacts.fromLogin(
                LoginRegionFacts("127.0.0.1", 9000, 12345, "", "not-a-uuid"),
                "11111111-1111-1111-1111-111111111111",
            ) == null &&
            RegionFacts.fromLogin(
                LoginRegionFacts("127.0.0.1", 9000, 12345, "", "22222222-2222-2222-2222-222222222222"),
                "not-a-uuid",
            ) == null
    }
    check("connect sends UseCircuitCode first with the login token") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val first = created[0].sent.firstOrNull()
        val r = first?.let { WireReader(it.body) }
        val ok = result is RegionConnectResult.Connected &&
            first?.id == Msg.UseCircuitCode && first.reliable &&
            r?.u32() == 12345L &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111")
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect sends CompleteAgentMovement with the login token") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = created[0].sent
        val movement = sent.firstOrNull { it.id == Msg.CompleteAgentMovement }
        val wearables = sent.indexOfFirst { it.id == Msg.AgentWearablesRequest }
        val r = movement?.let { WireReader(it.body) }
        // The handshake reply can interleave with the movement
        // send (the fake answers on another thread), so the
        // contract is presence + body + order before wearables,
        // not an exact index.
        val ok = result is RegionConnectResult.Connected &&
            movement != null && movement.reliable &&
            r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.u32() == 12345L &&
            wearables > sent.indexOfFirst { it.id == Msg.CompleteAgentMovement }
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect sends an idle AgentUpdate") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val ok = result is RegionConnectResult.Connected &&
            created[0].sent.any { it.id == Msg.AgentUpdate && !it.reliable }
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect answers RegionHandshake with reply + throttle") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = created[0].sent
        val reply = sent.firstOrNull { it.id == Msg.RegionHandshakeReply }
        val throttle = sent.firstOrNull { it.id == Msg.AgentThrottle }
        val rr = reply?.let { WireReader(it.body) }
        val tr = throttle?.let { WireReader(it.body) }
        val ok = result is RegionConnectResult.Connected &&
            reply != null && reply.reliable &&
            rr?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            rr?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            rr?.u32() == 0L &&
            throttle != null && throttle.reliable &&
            tr?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            tr?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            tr?.u32() == 12345L
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect completes on AgentMovementComplete with region facts") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val ok = result is RegionConnectResult.Connected &&
            result.region.name == "Test Region" &&
            result.region.simAccess == 0 &&
            result.region.waterHeight == 20f &&
            result.region.regionHandle == 987654321L &&
            result.region.position.contentEquals(floatArrayOf(128f, 128f, 30f)) &&
            result.region.lookAt.contentEquals(floatArrayOf(1f, 0f, 0f)) &&
            rc.state == RegionConnectState.CONNECTED && rc.region == result.region
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect sends AgentWearablesRequest after movement complete") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = created[0].sent
        val wearables = sent.indexOfFirst { it.id == Msg.AgentWearablesRequest }
        val movement = sent.indexOfFirst { it.id == Msg.CompleteAgentMovement }
        val ok = result is RegionConnectResult.Connected &&
            wearables > movement && sent[wearables].reliable
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect live ObjectUpdate lands in the session") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val s = feedSession()
        val rc = RegionConnect(s, scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val id = UUID.fromString("22222222-3333-4444-5555-666666666666")
        created[0].emitReceived(Msg.ObjectUpdate, objectUpdateFull(1, id, 10f, 20f, 30f))
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            s.store.size == 1 && s.store.get(1)?.position == Vec3(10f, 20f, 30f) &&
            s.snapshot()?.objects?.size == 1
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect cached announcement requests the object in full") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val body = WireWriter().u64(0L).u16(0).u8(2)
            .u32(5L).u32(0L).u32(0L).u32(6L).u32(0L).u32(0L).toByteArray()
        created[0].emitReceived(Msg.ObjectUpdateCached, body)
        runBlocking { kotlinx.coroutines.delay(200) }
        val req = created[0].sent.firstOrNull { it.id == Msg.RequestMultipleObjects }
        val r = req?.let { WireReader(it.body) }
        r?.uuid(); r?.uuid()
        val count = r?.u8()
        val ids = (0 until (count ?: 0)).map { r?.u8(); r?.u32() }
        val ok = result is RegionConnectResult.Connected &&
            req != null && req.reliable && count == 2 && ids == listOf(5L, 6L)
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect terse motion for unknown object asks for full") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(Msg.ImprovedTerseObjectUpdate, terseUpdate(9, 11f, 20f, 30f))
        runBlocking { kotlinx.coroutines.delay(200) }
        val req = created[0].sent.firstOrNull { it.id == Msg.RequestMultipleObjects }
        val r = req?.let { WireReader(it.body) }
        r?.uuid(); r?.uuid()
        val count = r?.u8()
        val ids = (0 until (count ?: 0)).map { r?.u8(); r?.u32() }
        val ok = result is RegionConnectResult.Connected &&
            req != null && count == 1 && ids == listOf(9L)
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect records a region crossing") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val body = WireWriter()
            .uuid(UUID.fromString("11111111-1111-1111-1111-111111111111"))
            .uuid(UUID.fromString("22222222-2222-2222-2222-222222222222"))
            .bytes(byteArrayOf(10, 0, 0, 2)).bytes(byteArrayOf(0x23, 0x29))
            .u64(555L).str2("http://10.0.0.2:9000/seed")
            .vec3(200f, 200f, 30f).vec3(0f, 1f, 0f).toByteArray()
        created[0].emitReceived(Msg.CrossedRegion, body)
        runBlocking { kotlinx.coroutines.delay(200) }
        val c = rc.pendingCrossing
        val ok = result is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.CONNECTED &&
            c != null && c.ip == "10.0.0.2" && c.port == 9001 && c.regionHandle == 555L &&
            c.seedCapability == "http://10.0.0.2:9000/seed" &&
            c.position.contentEquals(floatArrayOf(200f, 200f, 30f))
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect auto re-enters on a region crossing") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.CrossedRegion,
            crossedRegionBody(
                "10.0.0.2", 9001, 555L, "http://10.0.0.2:9000/seed",
                floatArrayOf(200f, 200f, 30f), floatArrayOf(0f, 1f, 0f),
            ),
        )
        // The re-enter runs on its own job: poll until the second
        // circuit is connected (bounded, so a stuck re-enter
        // fails the check instead of hanging the harness).
        var reentered = false
        runBlocking {
            for (i in 0 until 100) {
                if (created.size == 2 && rc.state == RegionConnectState.CONNECTED &&
                    rc.region?.regionHandle == 987654322L
                ) { reentered = true; break }
                kotlinx.coroutines.delay(50)
            }
        }
        // The neighbour's handshake used the same login token,
        // and the first idle update reports the crossing's
        // position, not the region default.
        val firstUpdate = created.getOrNull(1)?.sent?.firstOrNull { it.id == Msg.AgentUpdate }
        val r = firstUpdate?.let { WireReader(it.body) }
        r?.uuid(); r?.uuid()
        repeat(3) { r?.f32() }; repeat(3) { r?.f32() }; r?.u8()
        val camera = r?.vec3()
        val secondUse = created.getOrNull(1)?.sent?.firstOrNull { it.id == Msg.UseCircuitCode }
        val u = secondUse?.let { WireReader(it.body) }
        val ok = result is RegionConnectResult.Connected && reentered &&
            created.size == 2 && created[0].closed && !created[1].closed &&
            created[1].host == "10.0.0.2" && created[1].port == 9001 &&
            rc.crossingCount == 1 && rc.lastCrossingError == null &&
            rc.pendingCrossing?.regionHandle == 555L &&
            secondUse != null && u?.u32() == 12345L &&
            u?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            u?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            camera?.contentEquals(floatArrayOf(200f, 200f, 30f)) == true
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect re-enter clears the old region's objects") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val s = feedSession()
        val rc = RegionConnect(s, scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val id = UUID.fromString("22222222-3333-4444-5555-666666666666")
        created[0].emitReceived(Msg.ObjectUpdate, objectUpdateFull(1, id, 10f, 20f, 30f))
        runBlocking { kotlinx.coroutines.delay(200) }
        val before = s.store.size
        created[0].emitReceived(
            Msg.CrossedRegion,
            crossedRegionBody(
                "10.0.0.2", 9001, 555L, "http://10.0.0.2:9000/seed",
                floatArrayOf(200f, 200f, 30f), floatArrayOf(0f, 1f, 0f),
            ),
        )
        var reentered = false
        runBlocking {
            for (i in 0 until 100) {
                if (created.size == 2 && rc.state == RegionConnectState.CONNECTED &&
                    rc.region?.regionHandle == 987654322L
                ) { reentered = true; break }
                kotlinx.coroutines.delay(50)
            }
        }
        val ok = result is RegionConnectResult.Connected && before == 1 && reentered &&
            s.store.size == 0 && s.snapshot()?.objects?.isEmpty() == true
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect chained crossing re-enters again") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.CrossedRegion,
            crossedRegionBody(
                "10.0.0.2", 9001, 555L, "http://10.0.0.2:9000/seed",
                floatArrayOf(200f, 200f, 30f), floatArrayOf(0f, 1f, 0f),
            ),
        )
        var second = false
        runBlocking {
            for (i in 0 until 100) {
                if (created.size == 2 && rc.state == RegionConnectState.CONNECTED &&
                    rc.region?.regionHandle == 987654322L
                ) { second = true; break }
                kotlinx.coroutines.delay(50)
            }
        }
        // The next crossing arrives on the new region's circuit,
        // once it is live — the chain follows it the same way.
        created[1].emitReceived(
            Msg.CrossedRegion,
            crossedRegionBody(
                "10.0.0.3", 9002, 777L, "http://10.0.0.3:9000/seed",
                floatArrayOf(10f, 10f, 30f), floatArrayOf(1f, 0f, 0f),
            ),
        )
        var third = false
        runBlocking {
            for (i in 0 until 100) {
                if (created.size == 3 && rc.state == RegionConnectState.CONNECTED &&
                    rc.region?.regionHandle == 987654323L
                ) { third = true; break }
                kotlinx.coroutines.delay(50)
            }
        }
        val ok = result is RegionConnectResult.Connected && second && third &&
            created.size == 3 && created[1].closed && !created[2].closed &&
            created[2].host == "10.0.0.3" && created[2].port == 9002 &&
            rc.crossingCount == 2 && rc.lastCrossingError == null
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect failed re-enter reports the crossing failure") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        // The neighbour never answers: only the first circuit
        // talks, the re-enter's circuit stays silent.
        val factory: (CoroutineScope, String, Int) -> RegionCircuit = { _, h, p ->
            val mode = if (created.isEmpty()) FakeRegionCircuit.ReplyMode.NORMAL
                else FakeRegionCircuit.ReplyMode.SILENT
            FakeRegionCircuit(mode, h, p, 987654321L + created.size).also { created += it }
        }
        val rc = RegionConnect(feedSession(), scope, factory, handshakeTimeoutMs = 200)
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.CrossedRegion,
            crossedRegionBody(
                "10.0.0.2", 9001, 555L, "http://10.0.0.2:9000/seed",
                floatArrayOf(200f, 200f, 30f), floatArrayOf(0f, 1f, 0f),
            ),
        )
        var failed = false
        runBlocking {
            for (i in 0 until 60) {
                if (rc.state == RegionConnectState.FAILED) { failed = true; break }
                kotlinx.coroutines.delay(50)
            }
        }
        val reason = "Crossing into the next region failed: " +
            "The simulator did not complete the handshake in 0.2 seconds"
        val ok = result is RegionConnectResult.Connected && failed &&
            rc.state == RegionConnectState.FAILED &&
            rc.lastError == "The simulator did not complete the handshake in 0.2 seconds" &&
            rc.lastCrossingError == reason && rc.crossingCount == 1 &&
            created.size == 2 && created[0].closed && created[1].closed && rc.region == null
        scope.cancel()
        ok
    }
    check("connect disconnect cancels an in-flight re-enter") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val factory: (CoroutineScope, String, Int) -> RegionCircuit = { _, h, p ->
            val mode = if (created.isEmpty()) FakeRegionCircuit.ReplyMode.NORMAL
                else FakeRegionCircuit.ReplyMode.SILENT
            FakeRegionCircuit(mode, h, p, 987654321L + created.size).also { created += it }
        }
        // A long handshake budget so the re-enter is still in
        // flight when the disconnect lands.
        val rc = RegionConnect(feedSession(), scope, factory, handshakeTimeoutMs = 5_000)
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.CrossedRegion,
            crossedRegionBody(
                "10.0.0.2", 9001, 555L, "http://10.0.0.2:9000/seed",
                floatArrayOf(200f, 200f, 30f), floatArrayOf(0f, 1f, 0f),
            ),
        )
        var connecting = false
        runBlocking {
            for (i in 0 until 60) {
                if (rc.state == RegionConnectState.CONNECTING) { connecting = true; break }
                kotlinx.coroutines.delay(50)
            }
        }
        rc.disconnect()
        runBlocking { kotlinx.coroutines.delay(300) }
        val ok = result is RegionConnectResult.Connected && connecting &&
            rc.state == RegionConnectState.DISCONNECTED &&
            created.size == 2 && created[1].closed && rc.crossingCount == 1
        scope.cancel()
        ok
    }
    check("connect timeout fails with the trunk wording") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created, FakeRegionCircuit.ReplyMode.SILENT),
            handshakeTimeoutMs = 200,
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        val reason = "The simulator did not complete the handshake in 0.2 seconds"
        val ok = result is RegionConnectResult.Failed && result.reason == reason &&
            rc.state == RegionConnectState.FAILED && rc.lastError == reason &&
            created[0].closed && rc.region == null
        scope.cancel()
        ok
    }
    check("connect handshake without movement does not complete") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(
            feedSession(), scope,
            connectFactory(created, FakeRegionCircuit.ReplyMode.HANDSHAKE_ONLY),
            handshakeTimeoutMs = 200,
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = created[0].sent
        val ok = result is RegionConnectResult.Failed &&
            result.reason == "The simulator did not complete the handshake in 0.2 seconds" &&
            rc.state == RegionConnectState.FAILED &&
            sent.any { it.id == Msg.RegionHandshakeReply } &&
            sent.any { it.id == Msg.AgentThrottle }
        scope.cancel()
        ok
    }
    check("connect disconnect closes the circuit and is idempotent") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        rc.disconnect()
        rc.disconnect()
        val ok = result is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.DISCONNECTED && created[0].closed
        scope.cancel()
        ok
    }
    check("connect reconnects after disconnect on a fresh circuit") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val first = runBlocking { rc.connect(connectFacts()) }
        rc.disconnect()
        val second = runBlocking { rc.connect(connectFacts()) }
        val ok = first is RegionConnectResult.Connected &&
            second is RegionConnectResult.Connected &&
            created.size == 2 && created[0].closed && !created[1].closed &&
            rc.state == RegionConnectState.CONNECTED
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect double connect while connected fails") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val first = runBlocking { rc.connect(connectFacts()) }
        val second = runBlocking { rc.connect(connectFacts()) }
        val ok = first is RegionConnectResult.Connected &&
            second is RegionConnectResult.Failed &&
            second.reason == "Already connected to a region" &&
            rc.state == RegionConnectState.CONNECTED && !created[0].closed
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect watchdog ends a silent session") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            agentUpdateIntervalMs = 50, watchdogIntervalMs = 50, silenceTimeoutMs = 250,
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        runBlocking { kotlinx.coroutines.delay(700) }
        val ok = result is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.DISCONNECTED &&
            rc.lastError == "The simulator stopped responding" && created[0].closed
        scope.cancel()
        ok
    }
    check("connect agent update loop ticks while connected") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created), agentUpdateIntervalMs = 50,
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        runBlocking { kotlinx.coroutines.delay(300) }
        val updates = created[0].sent.count { it.id == Msg.AgentUpdate }
        val ok = result is RegionConnectResult.Connected && updates >= 4
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect unknown messages are ignored") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val s = feedSession()
        val rc = RegionConnect(s, scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val version = s.store.version
        created[0].emitReceived(999999, byteArrayOf(1, 2, 3))
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.CONNECTED && s.store.version == version
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect follows our avatar for the camera") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val s = feedSession()
        val rc = RegionConnect(
            s, scope, connectFactory(created), agentUpdateIntervalMs = 50,
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        // The session's own agent id (feedSession's), not the
        // login reply's — the avatar is ours only when its full
        // id matches the session.
        val agent = UUID.fromString("11111111-2222-3333-4444-555555555555")
        created[0].emitReceived(
            Msg.ObjectUpdate,
            objectUpdateFull(7, agent, 200f, 100f, 25f, pcode = PCode.AVATAR),
        )
        // The loop ticks on another thread: poll until an update
        // after the avatar lands carries its position (bounded,
        // so a stuck loop still fails the check).
        var camera: FloatArray? = null
        runBlocking {
            for (i in 0 until 40) {
                val last = created[0].sent.lastOrNull { it.id == Msg.AgentUpdate }
                val r = last?.let { WireReader(it.body) }
                r?.uuid(); r?.uuid()
                repeat(3) { r?.f32() }; repeat(3) { r?.f32() }; r?.u8()
                camera = r?.vec3()
                if (camera?.contentEquals(floatArrayOf(200f, 100f, 25f)) == true) break
                kotlinx.coroutines.delay(50)
            }
        }
        val ok = result is RegionConnectResult.Connected &&
            s.ownAvatar()?.localId == 7L &&
            camera?.contentEquals(floatArrayOf(200f, 100f, 25f)) == true
        rc.disconnect(); scope.cancel()
        ok
    }

    // --- 20. M2 caps environment fetch: seed capability -> ExtEnvironment -> ViewerSession.applyEnvironment.
    check("env Caps blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/net/Caps.kt").readBytes()
        gitBlobSha(bytes) == "3372a4717cafe27cee008f208bb3f9c21e3b7383"
    }
    check("env Environment blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/env/Environment.kt").readBytes()
        gitBlobSha(bytes) == "3eddda3d9114328c94260e8bb8478e73d472c10b"
    }
    check("env RegionEnvironment blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/env/RegionEnvironment.kt").readBytes()
        gitBlobSha(bytes) == "e2a265515160152ebe529202038339b3958f94f1"
    }
    check("env Amblit blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/env/Amblit.kt").readBytes()
        gitBlobSha(bytes) == "a190fd6c5eaf68e0aca779234d05385c211f685c"
    }
    check("env DynamicSH blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/env/DynamicSH.kt").readBytes()
        gitBlobSha(bytes) == "43ecb2523e5d44e2cb40c78637702a406e08d62d"
    }
    // One ExtEnvironment reply: a day cycle with a single noon
    // keyframe (sun overhead), built with the vendored Llsd so
    // the wire format is the real one.
    fun envNoonXml(): String = Llsd.toXml(
        mapOf(
            "environment" to mapOf(
                "day_cycle" to mapOf(
                    "tracks" to listOf(
                        listOf(mapOf("keyKeyframe" to 0.0, "keyName" to "water")),
                        listOf(mapOf("keyKeyframe" to 0.0, "keyName" to "noon")),
                        emptyList<Map<String, Any?>>(),
                        emptyList<Map<String, Any?>>(),
                        emptyList<Map<String, Any?>>(),
                    ),
                    "frames" to mapOf(
                        "water" to mapOf(
                            "type" to "water",
                            "water_fog_color" to listOf(0.0156, 0.149, 0.2509),
                        ),
                        "noon" to mapOf(
                            "type" to "sky",
                            "sunlight_color" to listOf(0.7342, 0.7815, 0.8999),
                            "ambient" to listOf(0.25, 0.25, 0.25),
                            "sun_rotation" to listOf(0.0, -0.7071, 0.0, 0.7071),
                            "moon_rotation" to listOf(0.0, 0.7071, 0.0, 0.7071),
                        ),
                    ),
                ),
                "day_length" to 14400.0,
                "day_offset" to 0.0,
            ),
        ),
    )
    // Two sky keyframes: the sun on the eastern horizon at 0.0,
    // overhead at 0.25 — the day cycle moves between them.
    fun envTwoKeyXml(): String = Llsd.toXml(
        mapOf(
            "environment" to mapOf(
                "day_cycle" to mapOf(
                    "tracks" to listOf(
                        listOf(mapOf("keyKeyframe" to 0.0, "keyName" to "water")),
                        listOf(
                            mapOf("keyKeyframe" to 0.0, "keyName" to "east"),
                            mapOf("keyKeyframe" to 0.25, "keyName" to "noon"),
                        ),
                        emptyList<Map<String, Any?>>(),
                        emptyList<Map<String, Any?>>(),
                        emptyList<Map<String, Any?>>(),
                    ),
                    "frames" to mapOf(
                        "water" to mapOf(
                            "type" to "water",
                            "water_fog_color" to listOf(0.0156, 0.149, 0.2509),
                        ),
                        "east" to mapOf(
                            "type" to "sky",
                            "sunlight_color" to listOf(0.7342, 0.7815, 0.8999),
                            "ambient" to listOf(0.25, 0.25, 0.25),
                            "sun_rotation" to listOf(0.0, 0.0, 0.0, 1.0),
                            "moon_rotation" to listOf(0.0, 0.7071, 0.0, 0.7071),
                        ),
                        "noon" to mapOf(
                            "type" to "sky",
                            "sunlight_color" to listOf(0.7342, 0.7815, 0.8999),
                            "ambient" to listOf(0.25, 0.25, 0.25),
                            "sun_rotation" to listOf(0.0, -0.7071, 0.0, 0.7071),
                            "moon_rotation" to listOf(0.0, 0.7071, 0.0, 0.7071),
                        ),
                    ),
                ),
                "day_length" to 14400.0,
                "day_offset" to 0.0,
            ),
        ),
    )
    fun capsHttp(envXml: String, seedCaps: Map<String, String> = mapOf(
        "ExtEnvironment" to "http://127.0.0.1:9000/env",
        "EventQueueGet" to "http://127.0.0.1:9000/eq",
    )) = FakeCapsHttp(
        HttpResponse(200, Llsd.toXml(seedCaps).toByteArray(Charsets.UTF_8)),
        HttpResponse(200, envXml.toByteArray(Charsets.UTF_8)),
    )
    check("env fetch posts the wanted caps as LLSD to the seed") {
        val http = capsHttp(envNoonXml())
        val env = runBlocking {
            EnvironmentFetch.fetch(http, "http://127.0.0.1:9000/seed", 0.0, 20f)
        }
        val wanted = Llsd.parseXml(http.lastSeedBody ?: "") as? List<*>
        env != null &&
            http.seedCalls == 1 && http.lastSeedUrl == "http://127.0.0.1:9000/seed" &&
            wanted != null && "ExtEnvironment" in wanted && "EventQueueGet" in wanted &&
            http.envCalls == 1 && http.lastEnvUrl == "http://127.0.0.1:9000/env?parcelid=-1" &&
            http.lastEnvHeaders?.get("Accept") == "application/llsd+xml"
    }
    check("env fetch samples the noon sun overhead") {
        val http = capsHttp(envNoonXml())
        val env = runBlocking {
            EnvironmentFetch.fetch(http, "http://127.0.0.1:9000/seed", 0.0, 20f)
        }
        env != null &&
            approxF(env.lightDir, floatArrayOf(0f, 0f, 1f)) &&
            // The raw sky ambient by day (the trunk's new
            // semantics) — the cloud-shadow-raised sunAmbient
            // would be ~0.35, not 0.25.
            env.ambient.contentEquals(floatArrayOf(0.25f, 0.25f, 0.25f)) &&
            // Real attenuated sunlight, not a constant and not a
            // copy of the ambient: ~0.59-0.61 per channel.
            env.lightColor.all { it > 0.5f && it < 0.7f } &&
            !env.lightColor.contentEquals(env.ambient) &&
            env.sky.all { it in 0f..1f } && env.sky[2] > env.sky[0] &&
            env.waterHeight == 20f
    }
    check("env fetch follows the day cycle") {
        val http = capsHttp(envTwoKeyXml())
        val east = runBlocking {
            EnvironmentFetch.fetch(http, "http://127.0.0.1:9000/seed", 0.0, 20f)
        }
        val mid = runBlocking {
            EnvironmentFetch.fetch(http, "http://127.0.0.1:9000/seed", 1800.0, 20f)
        }
        east != null && mid != null &&
            approxF(east.lightDir, floatArrayOf(1f, 0f, 0f)) &&
            approxF(mid.lightDir, floatArrayOf(0.7071f, 0f, 0.7071f)) &&
            !east.lightDir.contentEquals(mid.lightDir)
    }
    check("env fetch blank seed never calls http") {
        val http = capsHttp(envNoonXml())
        val env = runBlocking {
            EnvironmentFetch.fetch(http, "   ", 0.0, 20f)
        }
        env == null && http.seedCalls == 0 && http.envCalls == 0
    }
    check("env fetch seed error returns null") {
        val http = FakeCapsHttp(
            HttpResponse(500, byteArrayOf()),
            HttpResponse(200, envNoonXml().toByteArray(Charsets.UTF_8)),
        )
        val env = runBlocking {
            EnvironmentFetch.fetch(http, "http://127.0.0.1:9000/seed", 0.0, 20f)
        }
        env == null && http.envCalls == 0
    }
    check("env fetch without ExtEnvironment returns null") {
        val http = capsHttp(
            envNoonXml(),
            mapOf("EventQueueGet" to "http://127.0.0.1:9000/eq"),
        )
        val env = runBlocking {
            EnvironmentFetch.fetch(http, "http://127.0.0.1:9000/seed", 0.0, 20f)
        }
        env == null && http.envCalls == 0
    }
    check("env fetch environment 404 returns null") {
        val http = FakeCapsHttp(
            HttpResponse(200, Llsd.toXml(mapOf("ExtEnvironment" to "http://127.0.0.1:9000/env")).toByteArray(Charsets.UTF_8)),
            HttpResponse(404, byteArrayOf()),
        )
        val env = runBlocking {
            EnvironmentFetch.fetch(http, "http://127.0.0.1:9000/seed", 0.0, 20f)
        }
        env == null
    }
    check("env fetch without a day cycle returns null") {
        val http = FakeCapsHttp(
            HttpResponse(200, Llsd.toXml(mapOf("ExtEnvironment" to "http://127.0.0.1:9000/env")).toByteArray(Charsets.UTF_8)),
            HttpResponse(200, Llsd.toXml(mapOf("environment" to mapOf("day_length" to 14400.0))).toByteArray(Charsets.UTF_8)),
        )
        val env = runBlocking {
            EnvironmentFetch.fetch(http, "http://127.0.0.1:9000/seed", 0.0, 20f)
        }
        env == null
    }
    check("env fetch bad LLSD returns null") {
        val http = FakeCapsHttp(
            HttpResponse(200, Llsd.toXml(mapOf("ExtEnvironment" to "http://127.0.0.1:9000/env")).toByteArray(Charsets.UTF_8)),
            HttpResponse(200, "not xml at all".toByteArray(Charsets.UTF_8)),
        )
        val env = runBlocking {
            EnvironmentFetch.fetch(http, "http://127.0.0.1:9000/seed", 0.0, 20f)
        }
        env == null
    }
    check("env fallback sample is the built-in default") {
        val a = RegionEnvironment.FALLBACK.sample(0.0)
        val b = RegionEnvironment.FALLBACK.sample(99999.0)
        // No cycle installed yet (estimated), but the sample
        // itself is the viewer's built-in default (W-6) — the
        // pre-W-6 WindLight wall-clock estimate is gone.
        RegionEnvironment.FALLBACK.estimated &&
            !a.estimated && !b.estimated &&
            a.sky === Env.DEFAULT_SKY && b.sky === Env.DEFAULT_SKY &&
            a.sky.sunlightColor.contentEquals(b.sky.sunlightColor) &&
            a.lightDirection.contentEquals(b.lightDirection)
    }
    check("connect fetches the environment after movement completes") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val s = feedSession()
        val http = capsHttp(envTwoKeyXml())
        val rc = RegionConnect(
            s, scope, connectFactory(created), http = http,
            environmentClock = { 0.0 },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        // The fetch runs on another thread after the connect
        // returns: poll until the sample lands (bounded, so a
        // stuck fetch still fails the check).
        var env: WorldEnvironment? = null
        runBlocking {
            for (i in 0 until 40) {
                env = s.environment
                if (env != null) break
                kotlinx.coroutines.delay(50)
            }
        }
        val ok = result is RegionConnectResult.Connected &&
            env != null && env.waterHeight == 20f &&
            approxF(env.lightDir, floatArrayOf(1f, 0f, 0f))
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect without ExtEnvironment leaves the sky alone") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val s = feedSession()
        val http = capsHttp(
            envNoonXml(),
            mapOf("EventQueueGet" to "http://127.0.0.1:9000/eq"),
        )
        val rc = RegionConnect(s, scope, connectFactory(created), http = http)
        val result = runBlocking { rc.connect(connectFacts()) }
        runBlocking { kotlinx.coroutines.delay(300) }
        val ok = result is RegionConnectResult.Connected && s.environment == null
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect disconnect cancels the in-flight environment fetch") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val s = feedSession()
        val gate = CompletableDeferred<Unit>()
        val http = capsHttp(envNoonXml()).also { it.gateEnv = gate }
        val rc = RegionConnect(s, scope, connectFactory(created), http = http)
        val result = runBlocking { rc.connect(connectFacts()) }
        // Wait until the fetch has started (seed posted), then
        // disconnect while the environment GET is still gated.
        runBlocking {
            for (i in 0 until 40) {
                if (http.seedCalls > 0) break
                kotlinx.coroutines.delay(50)
            }
        }
        rc.disconnect()
        gate.complete(Unit)
        runBlocking { kotlinx.coroutines.delay(300) }
        val ok = result is RegionConnectResult.Connected && s.environment == null
        scope.cancel()
        ok
    }

    // --- 21. M2 zero-copy part 1: Filament platform JNI wire parsing
    // + NativeXrFilamentPlatform mapping (the Engine step, which
    // builds on the platform, is next — this only proves the
    // create/destroy surface and its honesty).
    check("platform parse ready") {
        val facts = parseNativeFilamentPlatform(arrayOf("READY", "", ""))
        facts.kind == XrFilamentPlatformKind.READY && facts.xrResult == null &&
            facts.reason.isEmpty()
    }
    check("platform parse absent keeps reason") {
        val facts = parseNativeFilamentPlatform(
            arrayOf("ABSENT", "No XR session attached — attach first", ""),
        )
        facts.kind == XrFilamentPlatformKind.ABSENT &&
            facts.reason == "No XR session attached — attach first" &&
            facts.xrResult == null
    }
    check("platform parse loader-missing") {
        val facts = parseNativeFilamentPlatform(
            arrayOf("LOADER_MISSING", "Built without the OpenXR SDK or Filament headers (no Vulkan platform)", ""),
        )
        facts.kind == XrFilamentPlatformKind.LOADER_MISSING && facts.xrResult == null
    }
    check("platform parse error keeps reason") {
        val facts = parseNativeFilamentPlatform(
            arrayOf("ERROR", "Filament platform already created", ""),
        )
        facts.kind == XrFilamentPlatformKind.ERROR &&
            facts.reason == "Filament platform already created"
    }
    check("platform parse malformed short array degrades loader-missing") {
        val facts = parseNativeFilamentPlatform(arrayOf("READY", ""))
        facts.kind == XrFilamentPlatformKind.LOADER_MISSING && "Malformed" in facts.reason
    }
    check("platform parse unknown kind is error") {
        val facts = parseNativeFilamentPlatform(arrayOf("WEIRD", "", ""))
        facts.kind == XrFilamentPlatformKind.ERROR && "Unknown native Filament platform kind" in facts.reason
    }
    check("platform parse garbage code is null not invented") {
        val facts = parseNativeFilamentPlatform(arrayOf("ERROR", "boom", "not-a-number"))
        facts.xrResult == null && facts.reason == "boom"
    }
    check("platform parse empty reason on error gets one") {
        val facts = parseNativeFilamentPlatform(arrayOf("ERROR", "", ""))
        facts.reason.isNotEmpty()
    }
    check("platform call parse ok") {
        val call = parseNativeFilamentPlatformCall(arrayOf("OK", "", ""))
        call.ok && call.reason.isEmpty()
    }
    check("platform call parse error keeps reason") {
        val call = parseNativeFilamentPlatformCall(arrayOf("ERROR", "destroy failed", ""))
        !call.ok && call.reason == "destroy failed"
    }
    check("platform call parse malformed fails with reason") {
        val call = parseNativeFilamentPlatformCall(arrayOf("OK", ""))
        !call.ok && "Malformed" in call.reason
    }
    check("platform call parse unknown kind fails") {
        val call = parseNativeFilamentPlatformCall(arrayOf("WEIRD", "", ""))
        !call.ok && "Unknown native Filament platform call kind" in call.reason
    }
    check("native platform flags follow create destroy") {
        val bridge = FakeFilamentPlatformBridge(
            XrFilamentPlatformFacts(XrFilamentPlatformKind.READY, "", null),
        )
        val platform = NativeXrFilamentPlatform(bridge)
        val facts = platform.create()
        facts.kind == XrFilamentPlatformKind.READY && platform.ready &&
            bridge.createCalls == 1 &&
            run {
                val destroyed = platform.destroy()
                destroyed.ok && !platform.ready && bridge.destroyCalls == 1
            }
    }
    check("native platform failed create clears flags") {
        val bridge = FakeFilamentPlatformBridge(
            XrFilamentPlatformFacts(XrFilamentPlatformKind.ERROR, "already created", null),
        )
        val platform = NativeXrFilamentPlatform(bridge)
        platform.create()
        !platform.ready && platform.lastCreate?.kind == XrFilamentPlatformKind.ERROR
    }
    check("loader-missing platform bridge") {
        val facts = LoaderMissingXrFilamentPlatformBridge.create()
        facts.kind == XrFilamentPlatformKind.LOADER_MISSING && facts.xrResult == null &&
            LoaderMissingXrFilamentPlatformBridge.destroy().ok
    }

    // --- 22. M3 tracking core: TrackedPose + capability states +
    // two-bone IK + torso estimator + hand mapper (docs/TRACKING.md).
    val shape = AvatarShape()
    check("tracking capability present") {
        val (state, _) = resolveCapability("body tracking", true, "XR_FB_body_tracking", true, true)
        state == CapabilityState.PRESENT
    }
    check("tracking capability absent hardware") {
        val (state, detail) = resolveCapability("body tracking", false, "XR_FB_body_tracking", true, true)
        state == CapabilityState.ABSENT && "not available on this headset" in detail
    }
    check("tracking capability permission denied distinct") {
        val (state, detail) = resolveCapability("hand tracking", true, "XR_EXT_hand_tracking", true, false)
        state == CapabilityState.PERMISSION_DENIED && "permission is off" in detail
    }
    check("tracking capability absent extension") {
        val (state, detail) = resolveCapability("hand tracking", true, "XR_EXT_hand_tracking", false, true)
        state == CapabilityState.ABSENT && "not enumerated" in detail
    }
    check("tracking capability unknown is absent not present") {
        val (state, detail) = resolveCapability("controllers", true, null, null, null)
        state == CapabilityState.ABSENT && "unknown" in detail
    }
    check("ik reaches a reachable target") {
        val shoulder = JointPose(Vec3.ZERO, Quat.IDENTITY, Provenance.ESTIMATED)
        val target = JointPose(Vec3(0.40f, 0f, 0f), Quat.IDENTITY, Provenance.TRACKED)
        val arm = ArmIkSolver.solve(shoulder, target, shape, Vec3(0f, 0f, -1f))
        arm.reachedTarget &&
            (arm.wrist.position - target.position).length() < 1e-3f &&
            abs((arm.elbow.position - arm.shoulder.position).length() - shape.upperArmLength) < 1e-3f &&
            abs((arm.wrist.position - arm.elbow.position).length() - shape.forearmLength) < 1e-3f &&
            withinReach(Vec3.ZERO, target.position, shape.upperArmLength, shape.forearmLength)
    }
    check("ik clamps an unreachable target") {
        val shoulder = JointPose(Vec3.ZERO, Quat.IDENTITY, Provenance.ESTIMATED)
        val target = JointPose(Vec3(1.20f, 0f, 0f), Quat.IDENTITY, Provenance.TRACKED)
        val arm = ArmIkSolver.solve(shoulder, target, shape, Vec3(0f, 0f, -1f))
        val reach = arm.wrist.position.length()
        !arm.reachedTarget && reach < shape.upperArmLength + shape.forearmLength &&
            reach > shape.upperArmLength + shape.forearmLength - 0.01f &&
            arm.wrist.position.x > 0.5f && abs(arm.wrist.position.y) < 1e-3f && abs(arm.wrist.position.z) < 1e-3f
    }
    check("ik elbow follows the pole") {
        val shoulder = JointPose(Vec3.ZERO, Quat.IDENTITY, Provenance.ESTIMATED)
        val target = JointPose(Vec3(0.40f, 0f, 0f), Quat.IDENTITY, Provenance.TRACKED)
        val arm = ArmIkSolver.solve(shoulder, target, shape, Vec3(0f, 0f, -1f))
        arm.elbow.position.z < -0.05f
    }
    check("ik provenance: tracked target solves, shoulder passes through") {
        val shoulder = JointPose(Vec3.ZERO, Quat.IDENTITY, Provenance.ESTIMATED)
        val target = JointPose(Vec3(0.40f, 0f, 0f), Quat.IDENTITY, Provenance.TRACKED)
        val arm = ArmIkSolver.solve(shoulder, target, shape, Vec3(0f, 0f, -1f))
        arm.elbow.provenance == Provenance.IK_SOLVED &&
            arm.shoulder.provenance == Provenance.ESTIMATED &&
            arm.wrist.provenance == Provenance.TRACKED
    }
    check("ik provenance: estimated target is never upgraded") {
        val shoulder = JointPose(Vec3.ZERO, Quat.IDENTITY, Provenance.ESTIMATED)
        val target = JointPose(Vec3(0.40f, 0f, 0f), Quat.IDENTITY, Provenance.ESTIMATED)
        val arm = ArmIkSolver.solve(shoulder, target, shape, Vec3(0f, 0f, -1f))
        arm.elbow.provenance == Provenance.ESTIMATED && arm.wrist.provenance == Provenance.ESTIMATED
    }
    check("two-bone raw solve keeps segment lengths") {
        val r = TwoBoneIk.solve(Vec3(0f, 0f, 1f), Vec3(0.3f, 0.2f, 0.6f), 0.45f, 0.45f, Vec3(1f, 0f, 0f))
        abs((r.middle - r.root).length() - 0.45f) < 1e-3f && abs((r.end - r.middle).length() - 0.45f) < 1e-3f
    }
    check("torso standing: pelvis at leg height, head tracked, pelvis estimated") {
        val est = TorsoEstimator(shape)
        val pose = est.estimate(Vec3(0f, 0f, shape.eyeHeight), Quat.IDENTITY, 0.016f)
        abs(pose.pelvis.position.z - shape.pelvisHeight) < 1e-3f && pose.crouch < 0.01f &&
            pose.head.provenance == Provenance.TRACKED && pose.pelvis.provenance == Provenance.ESTIMATED &&
            pose.chest.provenance == Provenance.ESTIMATED
    }
    check("torso crouch: head drop lowers pelvis") {
        val est = TorsoEstimator(shape)
        val pose = est.estimate(Vec3(0f, 0f, shape.eyeHeight - 0.45f), Quat.IDENTITY, 0.016f)
        pose.pelvis.position.z < shape.pelvisHeight - 0.30f && pose.crouch > 0.4f
    }
    check("torso body yaw lags then follows head yaw") {
        val est = TorsoEstimator(shape)
        est.estimate(Vec3(0f, 0f, shape.eyeHeight), Quat.IDENTITY, 0.016f)
        val first = est.estimate(Vec3(0f, 0f, shape.eyeHeight), yawQuat(Math.PI.toFloat() / 2f), 0.016f)
        val lagging = first.bodyYaw > 0.03f && first.bodyYaw < Math.PI.toFloat() / 2f - 0.2f
        var last = first
        repeat(90) { last = est.estimate(Vec3(0f, 0f, shape.eyeHeight), yawQuat(Math.PI.toFloat() / 2f), 0.016f) }
        lagging && abs(last.bodyYaw - Math.PI.toFloat() / 2f) < 0.05f
    }
    check("torso untwist: big twist catches up faster than small") {
        val big = TorsoEstimator(shape)
        big.estimate(Vec3(0f, 0f, shape.eyeHeight), Quat.IDENTITY, 0.016f)
        val bigYaw = big.estimate(Vec3(0f, 0f, shape.eyeHeight), yawQuat(2.0f), 0.016f).bodyYaw
        val small = TorsoEstimator(shape)
        small.estimate(Vec3(0f, 0f, shape.eyeHeight), Quat.IDENTITY, 0.016f)
        val smallYaw = small.estimate(Vec3(0f, 0f, shape.eyeHeight), yawQuat(0.5f), 0.016f).bodyYaw
        (bigYaw / 2.0f) > (smallYaw / 0.5f) + 0.05f
    }
    check("torso shoulders sit out along the chest") {
        val est = TorsoEstimator(shape)
        val pose = est.estimate(Vec3(0f, 0f, shape.eyeHeight), Quat.IDENTITY, 0.016f)
        val left = est.shoulderPosition(pose.chest, 1f)
        val right = est.shoulderPosition(pose.chest, -1f)
        abs(left.y - shape.shoulderWidth / 2f) < 0.02f && abs(right.y + shape.shoulderWidth / 2f) < 0.02f &&
            left.z > pose.chest.position.z
    }
    check("torso stance leg plants the ankle and bends the knee forward") {
        val est = TorsoEstimator(shape)
        val pose = est.estimate(Vec3(0f, 0f, shape.eyeHeight), Quat.IDENTITY, 0.016f)
        val (_, knee, ankle) = est.estimateLeg(pose.pelvis, 1f)
        abs(ankle.position.z) < 2e-3f && knee.position.x > ankle.position.x + 0.05f &&
            ankle.provenance == Provenance.ESTIMATED && knee.provenance == Provenance.ESTIMATED
    }
    check("provenance cappedBy never raises") {
        Provenance.ESTIMATED.cappedBy(Provenance.TRACKED) == Provenance.ESTIMATED &&
            Provenance.TRACKED.cappedBy(Provenance.IK_SOLVED) == Provenance.IK_SOLVED &&
            Provenance.DEFAULT.cappedBy(Provenance.TRACKED) == Provenance.DEFAULT
    }
    check("pose fillMissing adds defaults and never rewrites") {
        val pose = TrackedPose(
            1L,
            mapOf(JointId.PELVIS to JointPose(Vec3(0f, 0f, 0.9f), Quat.IDENTITY, Provenance.ESTIMATED)),
        )
        val filled = pose.fillMissing(TrackedPose.restPose(shape))
        filled.joints.size == JointId.entries.size &&
            filled.joint(JointId.PELVIS)?.provenance == Provenance.ESTIMATED &&
            filled.joint(JointId.HEAD)?.provenance == Provenance.DEFAULT
    }
    check("pose smoothing never upgrades provenance") {
        val estimated = TrackedPose(
            1L,
            mapOf(JointId.PELVIS to JointPose(Vec3(0f, 0f, 0f), Quat.IDENTITY, Provenance.ESTIMATED)),
        )
        val tracked = TrackedPose(
            2L,
            mapOf(JointId.PELVIS to JointPose(Vec3(1f, 0f, 0f), Quat.IDENTITY, Provenance.TRACKED)),
        )
        val blended = tracked.smoothedFrom(estimated, 0.5f)
        val p = blended.joint(JointId.PELVIS)!!
        p.provenance == Provenance.ESTIMATED && abs(p.position.x - 0.5f) < 1e-3f
    }
    check("rest pose is complete and all default") {
        val rest = TrackedPose.restPose(shape)
        rest.keys == JointId.entries.toSet() && rest.values.all { it.provenance == Provenance.DEFAULT }
    }
    // A straight tracked hand: every finger chain collinear along +X.
    fun straightHand(bentIndex: Boolean): List<Vec3> {
        val joints = MutableList(26) { Vec3.ZERO }
        joints[HandMapper.XR_PALM] = Vec3(-0.01f, 0f, 0f)
        joints[HandMapper.XR_WRIST] = Vec3(-0.04f, 0f, 0f)
        for (finger in Finger.entries) {
            val start = HandMapper.xrChainStart(finger)
            val len = HandMapper.xrChainLength(finger)
            val y = finger.ordinal * 0.012f
            for (k in 0 until len) {
                joints[start + k] = Vec3(k * 0.025f, y, 0f)
            }
        }
        if (bentIndex) {
            val s = HandMapper.XR_INDEX_METACARPAL
            joints[s + 3] = Vec3(0.050f, joints[s].y, -0.025f)
            joints[s + 4] = Vec3(0.050f, joints[s].y, -0.050f)
        }
        return joints
    }
    check("hand tracked: straight hand has no finger bend") {
        val hand = HandMapper.fromHandTracking(HandSide.LEFT, straightHand(false), Quat.IDENTITY)
        hand.fingers.size == 15 && hand.tips.size == 5 &&
            hand.fingers.values.all { quatAngleBetween(it.rotation, Quat.IDENTITY) < 0.01f } &&
            hand.fingers.values.all { it.provenance == Provenance.TRACKED } &&
            hand.wrist.provenance == Provenance.TRACKED
    }
    check("hand tracked: 90-degree index bend lands on the middle bone") {
        val hand = HandMapper.fromHandTracking(HandSide.LEFT, straightHand(true), Quat.IDENTITY)
        val mid = hand.finger(Finger.INDEX, 2)!!
        val prox = hand.finger(Finger.INDEX, 1)!!
        val other = hand.finger(Finger.MIDDLE, 2)!!
        abs(quatAngleBetween(mid.rotation, Quat.IDENTITY) - Math.PI.toFloat() / 2f) < 0.02f &&
            quatAngleBetween(prox.rotation, Quat.IDENTITY) < 0.01f &&
            quatAngleBetween(other.rotation, Quat.IDENTITY) < 0.01f
    }
    check("hand bento bone names") {
        FingerBone(Finger.INDEX, 2).bentoName(HandSide.LEFT) == "mHandIndex2Left" &&
            FingerBone(Finger.THUMB, 1).bentoName(HandSide.RIGHT) == "mHandThumb1Right" &&
            JointId.WRIST_LEFT.bentoName == "mWristLeft"
    }
    check("hand controller: open hand is fully extended and solver-flagged") {
        val wrist = JointPose(Vec3.ZERO, Quat.IDENTITY, Provenance.TRACKED)
        val hand = HandMapper.fromControllerCurl(HandSide.LEFT, wrist, trigger = 0f, grip = 0f)
        val tip = hand.tip(Finger.INDEX)!!
        // Template: base (0.082, 0.030) fanned by 0.06 rad, then
        // 0.085 m of straight segments along the fan direction.
        val ex = 0.082f + 0.085f * kotlin.math.cos(0.06f)
        val ey = 0.030f + 0.085f * kotlin.math.sin(0.06f)
        val expected = kotlin.math.sqrt(ex * ex + ey * ey)
        abs(tip.position.length() - expected) < 2e-3f &&
            hand.fingers.values.all { it.provenance == Provenance.IK_SOLVED } &&
            hand.wrist.provenance == Provenance.TRACKED
    }
    check("hand controller: trigger curl closes the index monotonically") {
        val wrist = JointPose(Vec3.ZERO, Quat.IDENTITY, Provenance.TRACKED)
        val open = HandMapper.fromControllerCurl(HandSide.LEFT, wrist, 0f, 0f).tip(Finger.INDEX)!!.position.length()
        val half = HandMapper.fromControllerCurl(HandSide.LEFT, wrist, 0.5f, 0f).tip(Finger.INDEX)!!.position.length()
        val full = HandMapper.fromControllerCurl(HandSide.LEFT, wrist, 1f, 0f).tip(Finger.INDEX)!!.position.length()
        open > half + 0.01f && half > full + 0.01f
    }
    check("hand controller: grip curls the other fingers, not the index") {
        val wrist = JointPose(Vec3.ZERO, Quat.IDENTITY, Provenance.TRACKED)
        val openHand = HandMapper.fromControllerCurl(HandSide.LEFT, wrist, 0f, 0f)
        val gripped = HandMapper.fromControllerCurl(HandSide.LEFT, wrist, 0f, 1f)
        val middleOpen = openHand.tip(Finger.MIDDLE)!!.position.length()
        val middleGripped = gripped.tip(Finger.MIDDLE)!!.position.length()
        val indexOpen = openHand.tip(Finger.INDEX)!!.position.length()
        val indexGripped = gripped.tip(Finger.INDEX)!!.position.length()
        middleGripped < middleOpen - 0.04f && abs(indexGripped - indexOpen) < 2e-3f &&
            gripped.tip(Finger.THUMB)!!.position.length() < openHand.tip(Finger.THUMB)!!.position.length()
    }
    check("tracking pitch helper: pitchQuat tips forward up") {
        val f = pitchQuat(0.5f).rotate(Vec3(1f, 0f, 0f))
        abs(f.z - kotlin.math.sin(0.5f)) < 1e-3f && abs(f.x - kotlin.math.cos(0.5f)) < 1e-3f
    }

    // --- 23. M3 capture seams at session attach: model tables +
    // capability resolution from the attach facts + the session's
    // captureCapabilities (docs/M3-CAPTURE.md).
    val allGranted = CapturePermissions(true, true, true)
    fun captureFacts(
        eyeEnabled: Boolean?, handEnabled: Boolean?, bodyEnabled: Boolean?,
        eyeSupported: Boolean?, handSupported: Boolean?, bodySupported: Boolean?,
    ) = XrSessionAttachFacts(
        XrSessionAttachKind.ATTACHED, "Meta XR", "Quest Pro", "", null, null, "PRIMARY_STEREO",
        eyeGazeEnabled = eyeEnabled, handTrackingEnabled = handEnabled,
        bodyTrackingEnabled = bodyEnabled, eyeGazeSupported = eyeSupported,
        handTrackingSupported = handSupported, bodyTrackingSupported = bodySupported,
    )
    check("capture model: known Quest models") {
        isKnownQuestModel("Quest 2") && isKnownQuestModel("Quest 3") &&
            isKnownQuestModel("Quest 3S") && isKnownQuestModel("Quest Pro") &&
            isKnownQuestModel("quest pro") && !isKnownQuestModel("Unknown Headset") &&
            !isKnownQuestModel("")
    }
    check("capture model: hand/body hardware is any known Quest") {
        hasHandTrackingHardware("Quest 2") && hasHandTrackingHardware("Quest 3S") &&
            hasBodyTrackingHardware("Quest 2") && hasBodyTrackingHardware("Quest Pro") &&
            !hasHandTrackingHardware("Unknown Headset") && !hasBodyTrackingHardware("")
    }
    check("capture resolve: Quest Pro with everything live") {
        val caps = resolveTrackingCapabilities(
            "Quest Pro", captureFacts(true, true, true, true, true, true), allGranted,
        )
        caps.eyeTracking == CapabilityState.PRESENT &&
            caps.handTracking == CapabilityState.PRESENT &&
            caps.bodyTracking == CapabilityState.PRESENT &&
            caps.controllers == CapabilityState.ABSENT
    }
    check("capture resolve: Quest 3 has no eye cameras, hands + body live") {
        val caps = resolveTrackingCapabilities(
            "Quest 3", captureFacts(true, true, true, true, true, true), allGranted,
        )
        caps.eyeTracking == CapabilityState.ABSENT &&
            caps.handTracking == CapabilityState.PRESENT &&
            caps.bodyTracking == CapabilityState.PRESENT
    }
    check("capture resolve: Quest 2 body tracking is not gated out") {
        // Meta's body-tracking doc: XR_FB_body_tracking reconstructs
        // from headset + hands/controllers, so it works on the older
        // headsets too — the runtime's support flag decides.
        val caps = resolveTrackingCapabilities(
            "Quest 2", captureFacts(false, true, true, false, true, true), allGranted,
        )
        caps.eyeTracking == CapabilityState.ABSENT &&
            caps.handTracking == CapabilityState.PRESENT &&
            caps.bodyTracking == CapabilityState.PRESENT
    }
    check("capture resolve: refused eye permission is its own state") {
        val caps = resolveTrackingCapabilities(
            "Quest Pro", captureFacts(true, true, true, true, true, true),
            CapturePermissions(eyeTracking = false, handTracking = true, bodyTracking = true),
        )
        caps.eyeTracking == CapabilityState.PERMISSION_DENIED &&
            caps.handTracking == CapabilityState.PRESENT
    }
    check("capture resolve: extension not enumerated is absent") {
        val caps = resolveTrackingCapabilities(
            "Quest Pro", captureFacts(false, false, false, false, false, false), allGranted,
        )
        caps.eyeTracking == CapabilityState.ABSENT &&
            caps.handTracking == CapabilityState.ABSENT &&
            caps.bodyTracking == CapabilityState.ABSENT
    }
    check("capture resolve: enabled but unsupported is absent, not unknown") {
        // The extension was enumerated (enabled) but the runtime's
        // system-properties flag says unsupported — ABSENT with the
        // precise wording, via the resolveCapability detail override.
        val caps = resolveTrackingCapabilities(
            "Quest Pro", captureFacts(true, true, true, false, true, true), allGranted,
        )
        caps.eyeTracking == CapabilityState.ABSENT &&
            caps.handTracking == CapabilityState.PRESENT
    }
    check("capture resolve: no capture facts is unknown-absent") {
        val caps = resolveTrackingCapabilities(
            "Quest Pro",
            XrSessionAttachFacts(
                XrSessionAttachKind.LOADER_MISSING, null, null,
                "Native OpenXR loader library (quest_xr) is not linked on this build",
                null, null, "",
            ),
            allGranted,
        )
        caps.eyeTracking == CapabilityState.ABSENT &&
            caps.handTracking == CapabilityState.ABSENT &&
            caps.bodyTracking == CapabilityState.ABSENT &&
            caps.controllers == CapabilityState.ABSENT
    }
    check("capture resolve: unknown model claims nothing") {
        val caps = resolveTrackingCapabilities(
            "Unknown Headset", captureFacts(true, true, true, true, true, true), allGranted,
        )
        caps.eyeTracking == CapabilityState.ABSENT &&
            caps.handTracking == CapabilityState.ABSENT &&
            caps.bodyTracking == CapabilityState.ABSENT
    }
    check("capture resolveCapability detail override") {
        val (_, custom) = resolveCapability(
            "body tracking", true, BODY_TRACKING_EXTENSION, false, true,
            "XR_FB_body_tracking is offered but the runtime reports body tracking unsupported on this headset",
        )
        val (_, default) = resolveCapability(
            "body tracking", true, BODY_TRACKING_EXTENSION, false, true,
        )
        "unsupported on this headset" in custom && "not enumerated" in default
    }
    check("quest session attach resolves capture capabilities") {
        val bridge = FakeSessionBridge(captureFacts(true, true, true, true, true, true))
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest Pro", "Meta", runtime, true, true) },
            NativeXrSession(bridge),
            capturePermissions = { allGranted },
        )
        session.probeRuntime()
        session.attachNativeSession().kind == XrSessionAttachKind.ATTACHED &&
            session.captureCapabilities.eyeTracking == CapabilityState.PRESENT &&
            session.captureCapabilities.handTracking == CapabilityState.PRESENT &&
            session.captureCapabilities.bodyTracking == CapabilityState.PRESENT &&
            session.captureCapabilities.controllers == CapabilityState.ABSENT &&
            run {
                // reset() only accepts SESSION_STOPPED (like the
                // other session tests), so walk the attach through
                // begin/end first — the reset-clearing check is the
                // point, not the state it is called from.
                session.beginSession()
                session.endSession()
                session.reset()
                session.captureCapabilities == TrackingCapabilities.NONE
            }
    }
    check("quest session failed attach leaves capture capabilities NONE") {
        val bridge = FakeSessionBridge(
            XrSessionAttachFacts(XrSessionAttachKind.ERROR, null, null, "no vulkan", null, -3, ""),
        )
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest Pro", "Meta", runtime, true, true) },
            NativeXrSession(bridge),
            capturePermissions = { allGranted },
        )
        session.probeRuntime()
        session.attachNativeSession().kind == XrSessionAttachKind.ERROR &&
            session.captureCapabilities == TrackingCapabilities.NONE
    }
    check("quest session unwired attach leaves capture capabilities NONE") {
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest Pro", "Meta", runtime, true, true) },
            capturePermissions = { allGranted },
        )
        session.probeRuntime()
        session.attachNativeSession().kind == XrSessionAttachKind.LOADER_MISSING &&
            session.captureCapabilities == TrackingCapabilities.NONE
    }

    // --- 24. M3 per-frame capture sampling: wire parsing, XR→avatar
    // conversion, One-Euro gaze filtering, the solver feed, and the
    // session + frame-loop wiring (docs/M3-SAMPLING.md).
    check("sample wire field count is 377") {
        SAMPLE_WIRE_FIELD_COUNT == 377
    }
    check("sample body joints are the 13 in JointId order") {
        SAMPLE_BODY_JOINTS == listOf(
            JointId.PELVIS, JointId.TORSO, JointId.CHEST, JointId.NECK, JointId.HEAD,
            JointId.COLLAR_LEFT, JointId.COLLAR_RIGHT,
            JointId.SHOULDER_LEFT, JointId.SHOULDER_RIGHT,
            JointId.ELBOW_LEFT, JointId.ELBOW_RIGHT,
            JointId.WRIST_LEFT, JointId.WRIST_RIGHT,
        )
    }
    check("sample parser: good wire round-trips") {
        val facts = parseNativeSample(goodSampleWire())
        facts.kind == XrSampleKind.OK && facts.timestampNs == 123456789L &&
            facts.gaze.valid && approxVec(facts.gaze.position, doubleArrayOf(0.0, 1.66, 0.0)) &&
            facts.leftController.trigger == 0.5f && facts.rightController.gripValue == 0.25f &&
            facts.leftController.grip.valid && facts.leftController.aim.valid &&
            facts.leftController.thumbstickX == 0.5f && facts.leftController.thumbstickY == -0.25f &&
            facts.leftController.buttons == (TOUCH_BUTTON_PRIMARY or TOUCH_BUTTON_MENU) &&
            facts.rightController.thumbstickX == -0.75f && facts.rightController.thumbstickY == 0.25f &&
            facts.rightController.buttons == (TOUCH_BUTTON_PRIMARY or TOUCH_BUTTON_SECONDARY) &&
            facts.leftHand.valid && facts.leftHand.joints.size == 26 &&
            facts.leftHand.joints.all { it.positionValid && it.orientationValid } &&
            facts.rightHand.valid && facts.body.valid &&
            facts.body.joints.size == 13 &&
            facts.body.joints[JointId.PELVIS]?.position?.let { approxVec(it, doubleArrayOf(0.0, 0.9, 0.0)) } == true
    }
    check("sample parser: failure array degrades to all-invalid") {
        val facts = parseNativeSample(arrayOf("ERROR", "sync failed", "-7", "0"))
        facts.kind == XrSampleKind.ERROR && facts.timestampNs == 0L &&
            !facts.gaze.valid && !facts.leftHand.valid && !facts.rightHand.valid &&
            !facts.body.valid && facts.body.joints.isEmpty()
    }
    check("sample parser: short array is malformed") {
        parseNativeSample(Array(100) { "0" }).kind == XrSampleKind.ERROR
    }
    check("sample parser: garbage number is malformed") {
        val wire = goodSampleWire()
        wire[5] = "not-a-number"
        parseNativeSample(wire).kind == XrSampleKind.ERROR
    }
    check("sample parser: unknown kind is malformed") {
        val wire = goodSampleWire()
        wire[0] = "MAYBE"
        parseNativeSample(wire).kind == XrSampleKind.ERROR
    }
    check("sample create parser: flags round-trip, empty is null") {
        val facts = parseNativeSampleCreate(
            arrayOf("OK", "", "", "1", "0", "", "1", "default"),
        )
        facts.kind == XrSampleKind.OK && facts.eyeCreated == true &&
            facts.handCreated == false && facts.bodyCreated == null &&
            facts.controllersCreated == true && facts.bodyJointSet == "default"
    }
    check("sample create parser: wrong length is malformed") {
        parseNativeSampleCreate(arrayOf("OK", "")).kind == XrSampleKind.ERROR
    }
    check("sample create parser: garbage flag is null, never a throw") {
        val facts = parseNativeSampleCreate(
            arrayOf("OK", "", "", "yes", "0", "1", "0", ""),
        )
        facts.eyeCreated == null && facts.handCreated == false
    }
    check("one-euro: steady input converges") {
        val filter = OneEuroFilter(1.0f, 0.0f, 1.0f)
        var out = 0f
        for (i in 0 until 200) {
            out = filter.filter(1.0f, i * 13_888_889L)
        }
        kotlin.math.abs(out - 1.0f) < 0.01f
    }
    check("one-euro: a step moves partway, not all at once") {
        val filter = OneEuroFilter(1.0f, 0.0f, 1.0f)
        filter.filter(0.0f, 0L)
        val out = filter.filter(1.0f, 13_888_889L)
        out > 0.05f && out < 0.95f
    }
    check("one-euro: reset re-seeds the next sample") {
        val filter = OneEuroFilter(1.0f, 0.0f, 1.0f)
        filter.filter(0.0f, 0L)
        filter.filter(1.0f, 13_888_889L)
        filter.reset()
        filter.filter(5.0f, 27_777_778L) == 5.0f
    }
    check("one-euro: a wrapped angle filters across the seam, not through zero") {
        val filter = OneEuroFilter(1.0f, 0.3f, 1.0f)
        filter.filter(3.1f, 0L)
        val out = filter.filter(-3.1f, 13_888_889L, wrap = true)
        kotlin.math.abs(out) > 3.0f
    }
    check("xr→avatar: position basis change") {
        val v = xrPositionToAvatarLocal(doubleArrayOf(1.0, 2.0, 3.0))
        v.x == -3.0f && v.y == -1.0f && v.z == 2.0f
    }
    check("xr→avatar: identity orientation stays identity") {
        val q = xrOrientationToAvatarLocal(doubleArrayOf(0.0, 0.0, 0.0, 1.0))
        kotlin.math.abs(yawOf(q)) < 1e-6f && kotlin.math.abs(pitchOf(q)) < 1e-6f
    }
    check("xr→avatar: a 90-degree yaw left becomes avatar yaw +90") {
        // Rotation about XR +Y by +90°: the head turns left.
        val q = xrOrientationToAvatarLocal(doubleArrayOf(0.0, 0.7071067811865476, 0.0, 0.7071067811865476))
        kotlin.math.abs(yawOf(q) - (Math.PI / 2).toFloat()) < 1e-4f
    }
    val standingHead = doubleArrayOf(0.0, 1.66, 0.0)
    val headIdentity = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
    fun feedSampler(facts: XrSampleFacts): CaptureSampler {
        val native = NativeXrSample(FakeSampleBridge(sampleFacts = facts))
        native.create()
        return CaptureSampler(native)
    }
    check("feed: head-only sample solves the estimated body, no hands, no gaze") {
        val sampler = feedSampler(
            goodSampleFacts(controllersValid = false, handsValid = false),
        )
        val solved = sampler.sampleFrame(standingHead, headIdentity, 1_000_000L)
        solved != null && solved.gaze == null && solved.pose.leftHand == null &&
            solved.pose.rightHand == null &&
            solved.pose.joint(JointId.HEAD)?.provenance == Provenance.TRACKED &&
            solved.pose.joint(JointId.PELVIS)?.provenance == Provenance.ESTIMATED &&
            solved.pose.joint(JointId.HIP_LEFT)?.provenance == Provenance.ESTIMATED &&
            solved.pose.joint(JointId.SHOULDER_LEFT) == null &&
            sampler.samplesOk == 1
    }
    check("feed: controller grip drives arm IK + curl hands") {
        val sampler = feedSampler(goodSampleFacts(handsValid = false))
        val solved = sampler.sampleFrame(standingHead, headIdentity, 1_000_000L)
        val wrist = solved?.pose?.joint(JointId.WRIST_LEFT)
        val elbow = solved?.pose?.joint(JointId.ELBOW_LEFT)
        solved != null && wrist?.provenance == Provenance.TRACKED &&
            elbow?.provenance == Provenance.IK_SOLVED &&
            kotlin.math.abs(wrist.position.x - 0.3f) < 0.01f &&
            kotlin.math.abs(wrist.position.y - 0.3f) < 0.01f &&
            solved.pose.leftHand != null &&
            solved.pose.leftHand?.fingers?.values?.all { it.provenance == Provenance.IK_SOLVED } == true
    }
    check("feed: tracked hands map to TRACKED finger bones") {
        val sampler = feedSampler(goodSampleFacts())
        val solved = sampler.sampleFrame(standingHead, headIdentity, 1_000_000L)
        val hand = solved?.pose?.leftHand
        hand != null && hand.wrist.provenance == Provenance.TRACKED &&
            hand.fingers.values.all { it.provenance == Provenance.TRACKED } &&
            kotlin.math.abs(hand.wrist.position.x - 0.3f) < 0.01f &&
            kotlin.math.abs(hand.wrist.position.y - 0.3f) < 0.01f
    }
    check("feed: body tracking passes joints through TRACKED") {
        val sampler = feedSampler(goodSampleFacts(bodyValid = true, bodyPelvisY = 0.85))
        val solved = sampler.sampleFrame(standingHead, headIdentity, 1_000_000L)
        val pelvis = solved?.pose?.joint(JointId.PELVIS)
        val elbow = solved?.pose?.joint(JointId.ELBOW_LEFT)
        solved != null && pelvis?.provenance == Provenance.TRACKED &&
            kotlin.math.abs(pelvis.position.z - 0.85f) < 0.01f &&
            elbow?.provenance == Provenance.TRACKED &&
            // Legs have no body joints: still the estimator's.
            solved.pose.joint(JointId.HIP_LEFT)?.provenance == Provenance.ESTIMATED
    }
    check("feed: an invalid body joint falls back to the estimator, never a guess") {
        val sampler = feedSampler(
            goodSampleFacts(bodyValid = true, invalidBodyJoints = setOf(JointId.PELVIS)),
        )
        val solved = sampler.sampleFrame(standingHead, headIdentity, 1_000_000L)
        val pelvis = solved?.pose?.joint(JointId.PELVIS)
        solved != null && pelvis?.provenance == Provenance.ESTIMATED &&
            kotlin.math.abs(pelvis.position.z - 0.9f) < 0.01f
    }
    check("feed: gaze yaw clamps to 25 degrees") {
        // Gaze 60° left: rotation about XR +Y by +60°.
        val sampler = feedSampler(
            goodSampleFacts(
                gazeValid = true,
                gazeOrientation = doubleArrayOf(0.0, 0.5, 0.0, 0.8660254037844386),
            ),
        )
        val solved = sampler.sampleFrame(standingHead, headIdentity, 1_000_000L)
        solved?.gaze != null &&
            kotlin.math.abs(solved.gaze.yaw - GAZE_MAX_YAW_RAD) < 1e-4f
    }
    check("feed: gaze pitch clamps to 15 degrees") {
        // Gaze 40° up: rotation about XR +X by +40°.
        val sampler = feedSampler(
            goodSampleFacts(
                gazeValid = true,
                gazeOrientation = doubleArrayOf(0.3420201433256687, 0.0, 0.0, 0.9396926207859084),
            ),
        )
        val solved = sampler.sampleFrame(standingHead, headIdentity, 1_000_000L)
        solved?.gaze != null &&
            kotlin.math.abs(solved.gaze.pitch - GAZE_MAX_PITCH_RAD) < 1e-4f
    }
    check("feed: a failed sample is counted and the previous pose stands") {
        val bridge = FakeSampleBridge()
        val native = NativeXrSample(bridge)
        native.create()
        val sampler = CaptureSampler(native)
        val first = sampler.sampleFrame(standingHead, headIdentity, 1_000_000L)
        bridge.sampleFacts = goodSampleFacts().copy(kind = XrSampleKind.ERROR, reason = "sync failed")
        val second = sampler.sampleFrame(standingHead, headIdentity, 1_013_888L)
        first != null && second == null && sampler.samplesFailed == 1 &&
            sampler.lastSolved == first
    }
    check("feed: a non-finite head pose fails the sample, never the loop") {
        val sampler = feedSampler(goodSampleFacts())
        val solved = sampler.sampleFrame(
            doubleArrayOf(0.0, Double.NaN, 0.0), headIdentity, 1_000_000L,
        )
        solved == null && sampler.samplesFailed == 1
    }
    check("native sample guards: sample before create, create twice, destroy resets") {
        val bridge = FakeSampleBridge()
        val native = NativeXrSample(bridge)
        val early = native.sample(1L)
        val created = native.create()
        val twice = native.create()
        val destroyed = native.destroy()
        val afterDestroy = native.sample(2L)
        early.kind == XrSampleKind.ERROR && bridge.sampleCalls == 0 &&
            created.kind == XrSampleKind.OK && bridge.createCalls == 1 &&
            twice.kind == XrSampleKind.ERROR &&
            destroyed.ok && !native.created && afterDestroy.kind == XrSampleKind.ERROR
    }
    check("quest session createCapture resolves controllers PRESENT") {
        val bridge = FakeSessionBridge(captureFacts(true, true, true, true, true, true))
        val sampleBridge = FakeSampleBridge()
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest Pro", "Meta", runtime, true, true) },
            NativeXrSession(bridge),
            nativeSample = NativeXrSample(sampleBridge),
            capturePermissions = { allGranted },
        )
        session.probeRuntime()
        session.attachNativeSession()
        session.beginSession()
        val facts = session.createCapture()
        facts.kind == XrSampleKind.OK && facts.controllersCreated == true &&
            session.captureCapabilities.controllers == CapabilityState.PRESENT &&
            session.captureCreated && run {
                session.endSession()
                sampleBridge.destroyCalls == 1 && session.captureCreated == false
            }
    }
    check("quest session createCapture with failed controllers stays ABSENT") {
        val bridge = FakeSessionBridge(captureFacts(true, true, true, true, true, true))
        val sampleBridge = FakeSampleBridge(
            createFacts = XrSampleCreateFacts(
                XrSampleKind.OK, "Touch profile failed", null,
                true, true, true, false, "default",
            ),
        )
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest Pro", "Meta", runtime, true, true) },
            NativeXrSession(bridge),
            nativeSample = NativeXrSample(sampleBridge),
            capturePermissions = { allGranted },
        )
        session.probeRuntime()
        session.attachNativeSession()
        session.beginSession()
        session.createCapture()
        session.captureCapabilities.controllers == CapabilityState.ABSENT && run {
            session.endSession()
            session.reset()
            session.captureCapabilities == TrackingCapabilities.NONE &&
                session.lastCapture == null
        }
    }
    check("quest session createCapture requires SESSION_RUNNING") {
        val bridge = FakeSessionBridge(captureFacts(true, true, true, true, true, true))
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest Pro", "Meta", runtime, true, true) },
            NativeXrSession(bridge),
            nativeSample = NativeXrSample(FakeSampleBridge()),
            capturePermissions = { allGranted },
        )
        session.probeRuntime()
        session.attachNativeSession()
        try {
            session.createCapture()
            false
        } catch (e: IllegalStateException) {
            true
        }
    }
    check("frame loop with a sampler solves one pose per rendered frame") {
        val events = mutableListOf<String>()
        val bridge = FakeFrameBridge(events = events)
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val sampler = feedSampler(goodSampleFacts())
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, sampler,
        )
        val result = loop.runOnce()
        result == FrameLoopResult.RENDERED && loop.framesSampled == 1 &&
            loop.framesSampleFailed == 0 && loop.lastSolved != null
    }
    check("frame loop with a failing sampler still renders the frame") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val failing = goodSampleFacts().copy(kind = XrSampleKind.ERROR, reason = "sync failed")
        val sampler = feedSampler(failing)
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, sampler,
        )
        val result = loop.runOnce()
        result == FrameLoopResult.RENDERED && loop.framesSampled == 0 &&
            loop.framesSampleFailed == 1 && loop.lastSolved == null
    }

    // --- 25. M3 grid egress Layer 1: the solved pose rides AgentUpdate.
    fun poseFrame(
        chestYaw: Float,
        headYaw: Float,
        headPitch: Float = 0f,
        sampledAtNs: Long = 1_000_000_000L,
        chest: Boolean = true,
        head: Boolean = true,
        torsoYaw: Float? = null,
    ): SolvedFrame {
        val joints = mutableMapOf<JointId, JointPose>()
        if (chest) joints[JointId.CHEST] =
            JointPose(Vec3(0f, 0f, 1.2f), yawQuat(chestYaw), Provenance.TRACKED)
        if (torsoYaw != null) joints[JointId.TORSO] =
            JointPose(Vec3(0f, 0f, 1.0f), yawQuat(torsoYaw), Provenance.ESTIMATED)
        if (head) joints[JointId.HEAD] =
            JointPose(Vec3(0f, 0f, 1.6f), yawQuat(headYaw) * pitchQuat(headPitch), Provenance.TRACKED)
        return SolvedFrame(TrackedPose(sampledAtNs, joints), null, sampledAtNs)
    }
    fun agentUpdateQuats(msg: Outgoing): Pair<FloatArray, FloatArray>? {
        if (msg.id != Msg.AgentUpdate) return null
        val r = WireReader(msg.body)
        r.uuid(); r.uuid()
        return r.vec3() to r.vec3()
    }
    val egressAgentId = UUID.fromString("11111111-1111-1111-1111-111111111111")
    val egressSessionId = UUID.fromString("22222222-2222-2222-2222-222222222222")
    check("egress identity pose matches the idle update bytes") {
        val frame = poseFrame(0f, 0f)
        val posed = PoseAgentUpdate.agentUpdateWithPose(
            egressAgentId, egressSessionId, 128f, 128f, 30f, pose = frame.pose,
        )
        val idle = Messages.agentUpdate(egressAgentId, egressSessionId, 128f, 128f, 30f)
        posed != null && !posed.reliable && posed.body.contentEquals(idle.body)
    }
    check("egress body yaw 90 carries head relative -90") {
        val frame = poseFrame((PI / 2).toFloat(), 0f)
        val posed = PoseAgentUpdate.agentUpdateWithPose(
            egressAgentId, egressSessionId, 128f, 128f, 30f, pose = frame.pose,
        ) ?: return@check false
        val (body, head) = agentUpdateQuats(posed) ?: return@check false
        approx(body[2].toDouble(), 0.707107, 1e-3) && approx(head[2].toDouble(), -0.707107, 1e-3) &&
            approx(body[0].toDouble(), 0.0, 1e-3) && approx(head[0].toDouble(), 0.0, 1e-3)
    }
    check("egress head yaw matching body yaw is identity relative") {
        val frame = poseFrame((PI / 2).toFloat(), (PI / 2).toFloat())
        val posed = PoseAgentUpdate.agentUpdateWithPose(
            egressAgentId, egressSessionId, 128f, 128f, 30f, pose = frame.pose,
        ) ?: return@check false
        val (_, head) = agentUpdateQuats(posed) ?: return@check false
        approxF(head, floatArrayOf(0f, 0f, 0f), 1e-3f)
    }
    check("egress head pitch passes through relative to the body") {
        val frame = poseFrame(0f, 0f, headPitch = (PI / 6).toFloat())
        val posed = PoseAgentUpdate.agentUpdateWithPose(
            egressAgentId, egressSessionId, 128f, 128f, 30f, pose = frame.pose,
        ) ?: return@check false
        val (_, head) = agentUpdateQuats(posed) ?: return@check false
        approxF(head, floatArrayOf(0f, -0.258819f, 0f), 1e-3f)
    }
    check("egress w-negative head is negated on the wire") {
        val frame = poseFrame(0f, (3 * PI / 2).toFloat())
        val posed = PoseAgentUpdate.agentUpdateWithPose(
            egressAgentId, egressSessionId, 128f, 128f, 30f, pose = frame.pose,
        ) ?: return@check false
        val (_, head) = agentUpdateQuats(posed) ?: return@check false
        approx(head[2].toDouble(), -0.707107, 1e-3) &&
            approx(Quat.fromPacked(head[0], head[1], head[2]).w.toDouble(), 0.707107, 1e-3)
    }
    check("egress missing head sends nothing") {
        val frame = poseFrame(0f, 0f, head = false)
        PoseAgentUpdate.agentUpdateWithPose(
            egressAgentId, egressSessionId, 128f, 128f, 30f, pose = frame.pose,
        ) == null
    }
    check("egress missing torso sends nothing") {
        val frame = poseFrame(0f, 0f, chest = false)
        PoseAgentUpdate.agentUpdateWithPose(
            egressAgentId, egressSessionId, 128f, 128f, 30f, pose = frame.pose,
        ) == null
    }
    check("egress torso fallback supplies body yaw") {
        val frame = poseFrame(0f, 0f, chest = false, torsoYaw = (PI / 4).toFloat())
        val rotations = PoseAgentUpdate.poseRotations(frame.pose)
        rotations != null && approx(rotations.first.toDouble(), PI / 4, 1e-3)
    }
    check("egress freshness window") {
        val frame = poseFrame(0f, 0f)
        PoseAgentUpdate.isFresh(frame, 1_000_000_000L) &&
            !PoseAgentUpdate.isFresh(frame, 3_000_000_001L) &&
            PoseAgentUpdate.isFresh(frame, 750_000_000L) &&
            !PoseAgentUpdate.isFresh(frame, 0L)
    }
    check("egress connect sends posed AgentUpdates from a fresh frame") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val frame = poseFrame((PI / 2).toFloat(), 0f)
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            poseSource = { frame }, poseClock = { 1_000_000_000L },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        val updates = created[0].sent.filter { it.id == Msg.AgentUpdate }
            .mapNotNull { agentUpdateQuats(it) }
        val ok = result is RegionConnectResult.Connected && rc.agentUpdatesWithPose >= 1 &&
            updates.isNotEmpty() && updates.all { (body, head) ->
                approx(body[2].toDouble(), 0.707107, 1e-3) && approx(head[2].toDouble(), -0.707107, 1e-3)
            }
        rc.disconnect(); scope.cancel()
        ok
    }
    check("egress stale pose sends idle updates only") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val frame = poseFrame((PI / 2).toFloat(), 0f, sampledAtNs = 0L)
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            poseSource = { frame }, poseClock = { 3_000_000_001L },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        val updates = created[0].sent.filter { it.id == Msg.AgentUpdate }
            .mapNotNull { agentUpdateQuats(it) }
        val ok = result is RegionConnectResult.Connected && rc.agentUpdatesWithPose == 0 &&
            rc.agentUpdatesIdle >= 1 && updates.isNotEmpty() &&
            updates.all { (body, head) ->
                body.contentEquals(floatArrayOf(0f, 0f, 0f)) &&
                    head.contentEquals(floatArrayOf(0f, 0f, 0f))
            }
        rc.disconnect(); scope.cancel()
        ok
    }

    // --- 26. M2 zero-copy part 2: Engine on the platform + renderer rewire.
    check("engine wire ready parses pointer") {
        val facts = parseNativeFilamentEngine(arrayOf("READY", "", "", "140736951234560"))
        facts.kind == XrFilamentEngineKind.READY && facts.enginePtr == 140736951234560L &&
            facts.reason == "" && facts.xrResult == null
    }
    check("engine wire malformed size degrades loader-missing") {
        val facts = parseNativeFilamentEngine(arrayOf("READY", "", ""))
        facts.kind == XrFilamentEngineKind.LOADER_MISSING && facts.enginePtr == 0L
    }
    check("engine wire unknown kind is error") {
        val facts = parseNativeFilamentEngine(arrayOf("WAT", "nope", "", "1"))
        facts.kind == XrFilamentEngineKind.ERROR && facts.enginePtr == 0L
    }
    check("engine wire ready with null pointer is error") {
        val facts = parseNativeFilamentEngine(arrayOf("READY", "", "", "0"))
        facts.kind == XrFilamentEngineKind.ERROR && facts.enginePtr == 0L
    }
    check("engine wire ready with bad pointer is error") {
        val facts = parseNativeFilamentEngine(arrayOf("READY", "", "", "not-a-pointer"))
        facts.kind == XrFilamentEngineKind.ERROR && facts.enginePtr == 0L
    }
    check("engine wire absent keeps reason and no code") {
        val facts = parseNativeFilamentEngine(
            arrayOf("ABSENT", "No Filament platform created — create it first", "", "0"),
        )
        facts.kind == XrFilamentEngineKind.ABSENT && facts.enginePtr == 0L &&
            "platform" in facts.reason && facts.xrResult == null
    }
    check("engine wire xrResult parses") {
        val facts = parseNativeFilamentEngine(arrayOf("ERROR", "boom", "-7", "0"))
        facts.xrResult == -7
    }
    check("engine call wire ok") {
        parseNativeFilamentEngineCall(arrayOf("OK", "", "")).ok
    }
    check("engine call wire error keeps reason") {
        val facts = parseNativeFilamentEngineCall(
            arrayOf("ERROR", "No such Filament Engine to destroy", ""),
        )
        !facts.ok && "No such" in facts.reason
    }
    check("engine call wire malformed is error") {
        !parseNativeFilamentEngineCall(arrayOf("OK", "")).ok
    }
    check("engine swapchain wire ready parses pointer") {
        val facts = parseNativeFilamentEngineSwapchain(arrayOf("READY", "", "", "987654321"))
        facts.kind == XrFilamentEngineKind.READY && facts.swapchainPtr == 987654321L
    }
    check("engine swapchain wire ready with null pointer is error") {
        val facts = parseNativeFilamentEngineSwapchain(arrayOf("READY", "", "", "0"))
        facts.kind == XrFilamentEngineKind.ERROR && facts.swapchainPtr == 0L
    }
    check("engine swapchain wire malformed degrades loader-missing") {
        val facts = parseNativeFilamentEngineSwapchain(arrayOf("READY", "", ""))
        facts.kind == XrFilamentEngineKind.LOADER_MISSING && facts.swapchainPtr == 0L
    }
    check("engine loader-missing bridge degrades honestly") {
        val b = LoaderMissingXrFilamentEngineBridge
        b.createEngine().kind == XrFilamentEngineKind.LOADER_MISSING &&
            b.createEngine().enginePtr == 0L &&
            b.destroyEngine(123L).ok &&
            b.createSwapchain(1L, 2L).kind == XrFilamentEngineKind.LOADER_MISSING &&
            b.createSwapchain(1L, 2L).swapchainPtr == 0L &&
            b.acquiredIndex(0) == -1
    }
    check("engine wrapper tracks ready and destroy clears it") {
        val bridge = FakeFilamentEngineBridge(
            createFacts = XrFilamentEngineFacts(XrFilamentEngineKind.READY, "", null, 4242L),
            swapchainFacts = XrFilamentEngineSwapchainFacts(
                XrFilamentEngineKind.READY, "", 5151L,
            ),
        )
        val engine = NativeXrFilamentEngine(bridge)
        val created = engine.createEngine()
        created.kind == XrFilamentEngineKind.READY && created.enginePtr == 4242L &&
            engine.ready && engine.lastCreate == created &&
            engine.createSwapchain(4242L, 999L).swapchainPtr == 5151L &&
            bridge.swapchainCalls == 1 &&
            engine.destroyEngine(4242L).ok && !engine.ready &&
            bridge.destroyedPtr == 4242L
    }
    check("engine wrapper acquired index reads the bridge") {
        val bridge = FakeFilamentEngineBridge(
            createFacts = XrFilamentEngineFacts(
                XrFilamentEngineKind.ABSENT, "no platform", null, 0L,
            ),
            swapchainFacts = XrFilamentEngineSwapchainFacts(
                XrFilamentEngineKind.ABSENT, "no platform", 0L,
            ),
            acquiredByView = mapOf(0 to 3, 1 to 5),
        )
        val engine = NativeXrFilamentEngine(bridge)
        engine.acquiredIndex(0) == 3 && engine.acquiredIndex(1) == 5 &&
            engine.acquiredIndex(2) == -1 && engine.acquiredIndex(-1) == -1
    }
    check("swapchain handle returns the bridge value when created") {
        val facts = XrSwapchainFacts(
            XrSwapchainKind.CREATED,
            listOf(
                XrSwapchainView(2048, 1024, 43, 3),
                XrSwapchainView(2048, 1024, 43, 3),
            ),
            "", null,
        )
        val bridge = FakeSwapchainBridge(facts, swapchainHandleValue = 0xABCDEF01L)
        val swapchain = NativeXrSwapchain(bridge)
        swapchain.create()
        swapchain.swapchainHandle(0) == 0xABCDEF01L &&
            swapchain.swapchainHandle(1) == 0xABCDEF01L &&
            swapchain.swapchainHandle(2) == 0L &&
            swapchain.swapchainHandle(-1) == 0L
    }
    check("swapchain handle is 0 before create") {
        val facts = XrSwapchainFacts(
            XrSwapchainKind.CREATED,
            listOf(
                XrSwapchainView(2048, 1024, 43, 3),
                XrSwapchainView(2048, 1024, 43, 3),
            ),
            "", null,
        )
        val bridge = FakeSwapchainBridge(facts, swapchainHandleValue = 0xABCDEF01L)
        val swapchain = NativeXrSwapchain(bridge)
        swapchain.swapchainHandle(0) == 0L
    }
    check("engine factory wraps a native pointer without a native call") {
        val engine = FilamentEngineFactory.wrapNativeEngine(140736951234560L)
        engine.getNativeObject() == 140736951234560L
    }
    check("engine factory rejects a null pointer") {
        try {
            FilamentEngineFactory.wrapNativeEngine(0L); false
        } catch (e: IllegalArgumentException) {
            true
        }
    }
    check("driver zero-copy renders both eyes and returns indices") {
        val events = mutableListOf<String>()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val indices = object : ZeroCopyImageIndices {
            override fun acquiredIndex(eye: XrCameraRig.XrEye): Int? =
                if (eye == XrCameraRig.XrEye.LEFT) 7 else 9
        }
        val frame = driver.beginFrame(identityPose)
        frame != null && run {
            val result = driver.renderFrameZeroCopy(
                frame,
                StereoEyeRenderer { _, eye -> events += "render-${eye.eye}" },
                indices,
            )
            result == mapOf(
                XrCameraRig.XrEye.LEFT to 7,
                XrCameraRig.XrEye.RIGHT to 9,
            ) &&
                driver.framesRendered == 1 &&
                events == listOf("render-LEFT", "render-RIGHT")
        }
    }
    check("driver zero-copy missing index fails the frame") {
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val indices = object : ZeroCopyImageIndices {
            override fun acquiredIndex(eye: XrCameraRig.XrEye): Int? =
                if (eye == XrCameraRig.XrEye.LEFT) 7 else null
        }
        val frame = driver.beginFrame(identityPose)
        frame != null && run {
            var threw = false
            try {
                driver.renderFrameZeroCopy(frame, StereoEyeRenderer { _, _ -> }, indices)
            } catch (_: IllegalStateException) {
                threw = true
            }
            threw && driver.framesFailed == 1 && driver.framesRendered == 0
        }
    }
    check("driver zero-copy renderer throw fails the frame") {
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val indices = object : ZeroCopyImageIndices {
            override fun acquiredIndex(eye: XrCameraRig.XrEye): Int? = 7
        }
        val frame = driver.beginFrame(identityPose)
        frame != null && run {
            var threw = false
            try {
                driver.renderFrameZeroCopy(
                    frame,
                    StereoEyeRenderer { _, eye ->
                        if (eye.eye == XrCameraRig.XrEye.RIGHT) throw RuntimeException("boom")
                    },
                    indices,
                )
            } catch (_: RuntimeException) {
                threw = true
            }
            threw && driver.framesFailed == 1 && driver.framesRendered == 0
        }
    }
    check("driver zero-copy double begin throws") {
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        driver.beginFrame(identityPose)
        try {
            driver.beginFrame(identityPose); false
        } catch (_: IllegalStateException) {
            true
        }
    }
    check("frame loop zero-copy renders without acquire or copy") {
        val events = mutableListOf<String>()
        val bridge = FakeFrameBridge(events = events)
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        events.clear()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val indices = object : ZeroCopyImageIndices {
            override fun acquiredIndex(eye: XrCameraRig.XrEye): Int? =
                if (eye == XrCameraRig.XrEye.LEFT) 7 else 9
        }
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, eye -> events += "render-${eye.eye}" },
            object : SwapchainEyeImages {
                override fun acquireEye(eye: XrCameraRig.XrEye): Int {
                    events += "acquire-$eye"
                    return 0
                }

                override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {
                    events += "release-$eye"
                }
            },
            zeroCopy = indices,
        )
        val result = loop.runOnce()
        result == FrameLoopResult.RENDERED && loop.framesRendered == 1 &&
            loop.iterations == 1 &&
            events == listOf(
                "poll", "wait", "begin", "locate",
                "render-LEFT", "render-RIGHT",
                "end-layers-7-9",
            ) &&
            bridge.lastEndLeft == 7 && bridge.lastEndRight == 9 &&
            bridge.lastEndHasLayers == true
    }
    check("frame loop zero-copy render failure ends empty and continues") {
        val events = mutableListOf<String>()
        val bridge = FakeFrameBridge(events = events)
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val indices = object : ZeroCopyImageIndices {
            override fun acquiredIndex(eye: XrCameraRig.XrEye): Int? = 7
        }
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, eye ->
                if (eye.eye == XrCameraRig.XrEye.RIGHT) throw RuntimeException("boom")
            },
            object : SwapchainEyeImages {
                override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
                override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
            },
            zeroCopy = indices,
        )
        val result = loop.runOnce()
        result == FrameLoopResult.FAILED && loop.framesFailed == 1 &&
            bridge.endCalls == 1 && bridge.lastEndHasLayers == false
    }

    // --- 27. M2 VR panels (quad layers) for the login form.
    class FakeQuadSource(var next: Int? = 3) : QuadImageSource {
        var calls = 0
        var pixelCalls = 0
        var lastPixels: ByteArray? = null
        var nextPixels: Int? = 3
        override fun acquireFilledImage(): Int? {
            calls++
            return next
        }
        override fun acquireFilledImageWithPixels(pixels: ByteArray): Int? {
            pixelCalls++
            lastPixels = pixels
            // The real adapter rejects a buffer that is not exactly
            // one 1024x512 RGBA frame — the fake keeps that guard,
            // so the controller's placeholder fallback is testable.
            if (pixels.size != 1024 * 512 * 4) return null
            return nextPixels
        }
    }
    check("panel geometry defaults are 1024x512 at 0.9m by 0.45m, 1.2m out") {
        val g = VrPanelGeometry.DEFAULT
        g.pixelWidth == 1024 && g.pixelHeight == 512 &&
            g.widthM == 0.9f && g.heightM == 0.45f && g.distanceM == 1.2f
    }
    check("panel geometry rejects non-positive sizes") {
        var threw = 0
        try { VrPanelGeometry(0, 512, 0.9f, 0.45f, 1.2f) } catch (_: IllegalArgumentException) { threw++ }
        try { VrPanelGeometry(1024, 0, 0.9f, 0.45f, 1.2f) } catch (_: IllegalArgumentException) { threw++ }
        try { VrPanelGeometry(1024, 512, 0f, 0.45f, 1.2f) } catch (_: IllegalArgumentException) { threw++ }
        try { VrPanelGeometry(1024, 512, 0.9f, -0.45f, 1.2f) } catch (_: IllegalArgumentException) { threw++ }
        try { VrPanelGeometry(1024, 512, 0.9f, 0.45f, 0f) } catch (_: IllegalArgumentException) { threw++ }
        threw == 5
    }
    check("panel placement identity head sits 1.2m ahead, facing the wearer") {
        val pose = placePanelInFrontOfHead(
            doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            VrPanelGeometry.DEFAULT,
        )
        approxVec(pose.position, doubleArrayOf(0.0, 0.0, -1.2), 1e-6) &&
            approxVec(pose.orientation, doubleArrayOf(0.0, 0.0, 0.0, 1.0), 1e-6)
    }
    check("panel front face points back at the wearer, right is the wearer's right") {
        val pose = placePanelInFrontOfHead(
            doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            VrPanelGeometry.DEFAULT,
        )
        val q = Quat(
            pose.orientation[0].toFloat(), pose.orientation[1].toFloat(),
            pose.orientation[2].toFloat(), pose.orientation[3].toFloat(),
        )
        val normal = q.rotate(Vec3(0f, 0f, 1f))
        val right = q.rotate(Vec3(1f, 0f, 0f))
        approx(normal.x.toDouble(), 0.0, 1e-6) && approx(normal.y.toDouble(), 0.0, 1e-6) &&
            approx(normal.z.toDouble(), 1.0, 1e-6) &&
            approx(right.x.toDouble(), 1.0, 1e-6) && approx(right.y.toDouble(), 0.0, 1e-6) &&
            approx(right.z.toDouble(), 0.0, 1e-6)
    }
    check("panel placement follows a head yawed 90 degrees") {
        val s = 0.7071067811865476
        val pose = placePanelInFrontOfHead(
            doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(0.0, s, 0.0, s),
            VrPanelGeometry.DEFAULT,
        )
        approxVec(pose.position, doubleArrayOf(-1.2, 0.0, 0.0), 1e-6) &&
            approxVec(pose.orientation, doubleArrayOf(0.0, s, 0.0, s), 1e-6) &&
            run {
                val q = Quat(
                    pose.orientation[0].toFloat(), pose.orientation[1].toFloat(),
                    pose.orientation[2].toFloat(), pose.orientation[3].toFloat(),
                )
                val normal = q.rotate(Vec3(0f, 0f, 1f))
                val right = q.rotate(Vec3(1f, 0f, 0f))
                approx(normal.x.toDouble(), 1.0, 1e-6) &&
                    approx(normal.y.toDouble(), 0.0, 1e-6) &&
                    approx(normal.z.toDouble(), 0.0, 1e-6) &&
                    approx(right.x.toDouble(), 0.0, 1e-6) &&
                    approx(right.y.toDouble(), 0.0, 1e-6) &&
                    approx(right.z.toDouble(), -1.0, 1e-6)
            }
    }
    check("panel placement follows a head pitched down 30 degrees") {
        val s = -0.25881904510252074
        val c = 0.9659258262890683
        val pose = placePanelInFrontOfHead(
            doubleArrayOf(0.0, 1.6, 0.0), doubleArrayOf(s, 0.0, 0.0, c),
            VrPanelGeometry.DEFAULT,
        )
        approxVec(pose.position, doubleArrayOf(0.0, 1.0, -1.0392304845413265), 1e-6) &&
            approxVec(pose.orientation, doubleArrayOf(s, 0.0, 0.0, c), 1e-6)
    }
    check("panel placement honours a custom geometry") {
        val geometry = VrPanelGeometry(512, 256, 0.5f, 0.25f, 2.0f)
        val pose = placePanelInFrontOfHead(
            doubleArrayOf(1.0, 2.0, 3.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            geometry,
        )
        approxVec(pose.position, doubleArrayOf(1.0, 2.0, 1.0), 1e-6)
    }
    check("panel placement rejects malformed head arrays") {
        var threw = 0
        try {
            placePanelInFrontOfHead(
                doubleArrayOf(0.0, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
                VrPanelGeometry.DEFAULT,
            )
        } catch (_: IllegalArgumentException) { threw++ }
        try {
            placePanelInFrontOfHead(
                doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(0.0, 0.0, 1.0),
                VrPanelGeometry.DEFAULT,
            )
        } catch (_: IllegalArgumentException) { threw++ }
        threw == 2
    }
    check("panel controller hidden at first and acquires nothing") {
        val source = FakeQuadSource()
        val panel = VrPanelController(VrPanelGeometry.DEFAULT, source)
        !panel.visible && panel.layerForFrame(
            doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
        ) == null && source.calls == 0 && panel.framesPanelShown == 0
    }
    check("panel controller show builds the layer from the head pose") {
        val source = FakeQuadSource(next = 3)
        val panel = VrPanelController(VrPanelGeometry.DEFAULT, source)
        panel.show()
        val layer = panel.layerForFrame(
            doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
        )
        layer != null && layer.imageIndex == 3 &&
            approxVec(layer.pose.position, doubleArrayOf(0.0, 0.0, -1.2), 1e-6) &&
            // widthM / heightM are Float geometry values widened to
            // Double — 0.9f is 0.89999997 as a Double, so compare
            // with tolerance, never with ==.
            approx(layer.widthM, 0.9, 1e-6) && approx(layer.heightM, 0.45, 1e-6) &&
            panel.framesPanelShown == 1 && source.calls == 1
    }
    check("panel controller hide stops the layer and the acquire") {
        val source = FakeQuadSource()
        val panel = VrPanelController(VrPanelGeometry.DEFAULT, source)
        panel.show()
        panel.hide()
        panel.layerForFrame(
            doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
        ) == null && source.calls == 0 && panel.framesPanelShown == 0
    }
    check("panel controller show and hide are idempotent") {
        val source = FakeQuadSource()
        val panel = VrPanelController(VrPanelGeometry.DEFAULT, source)
        panel.show()
        panel.show()
        panel.layerForFrame(
            doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
        ) != null && panel.framesPanelShown == 1 &&
            run {
                panel.hide()
                panel.hide()
                panel.layerForFrame(
                    doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
                ) == null && panel.framesPanelShown == 1
            }
    }
    check("panel controller acquire failure counts and returns no layer") {
        val source = FakeQuadSource(next = null)
        val panel = VrPanelController(VrPanelGeometry.DEFAULT, source)
        panel.show()
        panel.layerForFrame(
            doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
        ) == null && panel.framesPanelFailed == 1 && panel.framesPanelShown == 0
    }
    check("quad wire created parses size, format, and image count") {
        val facts = parseNativeQuad(
            arrayOf("CREATED", "", "", "1024", "512", "43", "3"),
        )
        facts.kind == XrQuadKind.CREATED && facts.width == 1024 &&
            facts.height == 512 && facts.format == 43L && facts.imageCount == 3 &&
            facts.reason == "" && facts.xrResult == null
    }
    check("quad wire absent keeps reason and no code") {
        val facts = parseNativeQuad(
            arrayOf("ABSENT", "No OpenXR session attached — attach first", "", "0", "0", "0", "0"),
        )
        facts.kind == XrQuadKind.ABSENT && facts.width == 0 && facts.imageCount == 0 &&
            "attach" in facts.reason && facts.xrResult == null
    }
    check("quad wire malformed size degrades loader-missing") {
        val facts = parseNativeQuad(arrayOf("CREATED", "", ""))
        facts.kind == XrQuadKind.LOADER_MISSING && facts.width == 0
    }
    check("quad wire unknown kind is error") {
        val facts = parseNativeQuad(arrayOf("WAT", "nope", "", "1", "1", "1", "1"))
        facts.kind == XrQuadKind.ERROR
    }
    check("quad wire created with non-positive size is loader-missing") {
        val facts = parseNativeQuad(
            arrayOf("CREATED", "", "", "0", "512", "43", "3"),
        )
        facts.kind == XrQuadKind.LOADER_MISSING
    }
    check("quad wire xrResult parses") {
        val facts = parseNativeQuad(arrayOf("ERROR", "boom", "-7", "0", "0", "0", "0"))
        facts.xrResult == -7
    }
    check("quad call wire ok carries the image index") {
        val facts = parseNativeQuadCall(arrayOf("OK", "", "2", "", ""))
        facts.ok && facts.imageIndex == 2 && facts.xrResult == null && facts.vkResult == null
    }
    check("quad call wire error keeps reason and vkResult") {
        val facts = parseNativeQuadCall(arrayOf("ERROR", "boom", "", "", "-4"))
        !facts.ok && "boom" in facts.reason && facts.vkResult == -4
    }
    check("quad call wire malformed is error") {
        !parseNativeQuadCall(arrayOf("OK", "")).ok
    }
    check("quad loader-missing bridge degrades honestly") {
        val b = LoaderMissingXrQuadBridge
        b.create(1024, 512).kind == XrQuadKind.LOADER_MISSING &&
            !b.acquireFilledImage().ok && b.destroy().ok && b.swapchainHandle() == 0L
    }
    check("quad wrapper tracks create and destroy clears it") {
        val bridge = FakeQuadBridge(swapchainHandleValue = 0x1234L)
        val quad = NativeXrQuad(bridge)
        val created = quad.create(1024, 512)
        created.kind == XrQuadKind.CREATED && quad.created &&
            quad.width == 1024 && quad.height == 512 && quad.format == 43L &&
            quad.imageCount == 3 && quad.swapchainHandle() == 0x1234L &&
            bridge.createCalls == 1 && bridge.lastCreateWidth == 1024 &&
            bridge.lastCreateHeight == 512 &&
            quad.destroy().ok && !quad.created && quad.swapchainHandle() == 0L
    }
    check("quad wrapper double create is a guard error without a native call") {
        val bridge = FakeQuadBridge()
        val quad = NativeXrQuad(bridge)
        quad.create(1024, 512)
        val second = quad.create(1024, 512)
        second.kind == XrQuadKind.ERROR && "already created" in second.reason &&
            bridge.createCalls == 1
    }
    check("quad wrapper acquire before create is a guard error without a native call") {
        val bridge = FakeQuadBridge()
        val quad = NativeXrQuad(bridge)
        val facts = quad.acquireFilledImage()
        !facts.ok && "create it first" in facts.reason && bridge.acquireCalls == 0
    }
    check("quad wrapper acquire returns the bridge image index") {
        val bridge = FakeQuadBridge()
        val quad = NativeXrQuad(bridge)
        quad.create(1024, 512)
        val facts = quad.acquireFilledImage()
        facts.ok && facts.imageIndex == 1 && bridge.acquireCalls == 1
    }
    check("quad wrapper swapchain handle is 0 before create") {
        val bridge = FakeQuadBridge(swapchainHandleValue = 0x1234L)
        val quad = NativeXrQuad(bridge)
        quad.swapchainHandle() == 0L
    }
    check("quad image source adapter returns the index on success and null on failure") {
        val good = NativeXrQuad(FakeQuadBridge())
        good.create(1024, 512)
        val bad = NativeXrQuad(
            FakeQuadBridge(
                acquireFacts = XrQuadCallFacts(false, "boom", null, null, null),
            ),
        )
        bad.create(1024, 512)
        QuadImageSourceAdapter(good).acquireFilledImage() == 1 &&
            QuadImageSourceAdapter(bad).acquireFilledImage() == null
    }
    check("session quad create needs READY and records the facts") {
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest 3", "Meta", runtime, true, true) },
            NativeXrSession(FakeSessionBridge(attachedFacts)),
            nativeQuad = NativeXrQuad(FakeQuadBridge()),
        )
        session.probeRuntime()
        val facts = session.createQuadSwapchain()
        facts.kind == XrQuadKind.CREATED && session.quadCreated &&
            session.lastQuad == facts && session.destroyQuadSwapchain().ok &&
            !session.quadCreated
    }
    check("frame loop zero-copy submits the panel quad layer") {
        val events = mutableListOf<String>()
        val bridge = FakeFrameBridge(events = events)
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        events.clear()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val indices = object : ZeroCopyImageIndices {
            override fun acquiredIndex(eye: XrCameraRig.XrEye): Int? =
                if (eye == XrCameraRig.XrEye.LEFT) 7 else 9
        }
        val source = FakeQuadSource(next = 3)
        val panel = VrPanelController(VrPanelGeometry.DEFAULT, source)
        panel.show()
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, eye -> events += "render-${eye.eye}" },
            object : SwapchainEyeImages {
                override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
                override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
            },
            zeroCopy = indices,
            panel = panel,
        )
        val result = loop.runOnce()
        result == FrameLoopResult.RENDERED && loop.framesRendered == 1 &&
            bridge.lastEndQuad != null && bridge.lastEndQuad?.imageIndex == 3 &&
            approxVec(bridge.lastEndQuad?.position ?: doubleArrayOf(), doubleArrayOf(0.0, 0.0, -1.2), 1e-6) &&
            approx(bridge.lastEndQuad?.widthM ?: 0.0, 0.9, 1e-6) &&
            approx(bridge.lastEndQuad?.heightM ?: 0.0, 0.45, 1e-6) &&
            panel.framesPanelShown == 1
    }
    check("frame loop zero-copy without a panel submits no quad layer") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val indices = object : ZeroCopyImageIndices {
            override fun acquiredIndex(eye: XrCameraRig.XrEye): Int? = 7
        }
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            object : SwapchainEyeImages {
                override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
                override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
            },
            zeroCopy = indices,
        )
        loop.runOnce() == FrameLoopResult.RENDERED && bridge.lastEndQuad == null
    }
    check("frame loop panel acquire failure still renders without the panel") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val indices = object : ZeroCopyImageIndices {
            override fun acquiredIndex(eye: XrCameraRig.XrEye): Int? = 7
        }
        val source = FakeQuadSource(next = null)
        val panel = VrPanelController(VrPanelGeometry.DEFAULT, source)
        panel.show()
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            object : SwapchainEyeImages {
                override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
                override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
            },
            zeroCopy = indices,
            panel = panel,
        )
        val result = loop.runOnce()
        result == FrameLoopResult.RENDERED && bridge.lastEndQuad == null &&
            panel.framesPanelFailed == 1 && panel.framesPanelShown == 0
    }
    check("frame loop copy path submits the panel quad layer") {
        val events = mutableListOf<String>()
        val bridge = FakeFrameBridge(events = events)
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        events.clear()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int {
                events += "acquire-$eye"
                return if (eye == XrCameraRig.XrEye.LEFT) 7 else 9
            }

            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {
                events += "release-$eye-$imageIndex"
            }
        }
        val copy = StereoFrameCopy { _, _ -> events += "copy" }
        val source = FakeQuadSource(next = 5)
        val panel = VrPanelController(VrPanelGeometry.DEFAULT, source)
        panel.show()
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, eye -> events += "render-${eye.eye}" },
            images, copy, panel = panel,
        )
        val result = loop.runOnce()
        result == FrameLoopResult.RENDERED && loop.framesRendered == 1 &&
            bridge.lastEndQuad != null && bridge.lastEndQuad?.imageIndex == 5 &&
            panel.framesPanelShown == 1
    }
    check("frame loop hidden panel submits no quad layer") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val indices = object : ZeroCopyImageIndices {
            override fun acquiredIndex(eye: XrCameraRig.XrEye): Int? = 7
        }
        val source = FakeQuadSource(next = 3)
        val panel = VrPanelController(VrPanelGeometry.DEFAULT, source)
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            object : SwapchainEyeImages {
                override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
                override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
            },
            zeroCopy = indices,
            panel = panel,
        )
        loop.runOnce() == FrameLoopResult.RENDERED && bridge.lastEndQuad == null &&
            source.calls == 0
    }

    // --- 28. M3 local avatar drive: the solved pose drives the wearer's own Bento avatar.
    fun driveJoint(
        pos: Vec3 = Vec3(0f, 0f, 1f),
        rot: Quat = Quat.IDENTITY,
        prov: Provenance = Provenance.TRACKED,
    ) = JointPose(pos, rot, prov)
    fun driveFrame(
        joints: Map<JointId, JointPose>,
        gaze: GazePose? = null,
        leftHand: HandPose? = null,
        rightHand: HandPose? = null,
    ): SolvedFrame =
        SolvedFrame(TrackedPose(1_000_000_000L, joints, leftHand, rightHand), gaze, 1_000_000_000L)
    fun spineJoints(rot: Quat, headRot: Quat = rot): Map<JointId, JointPose> = mapOf(
        JointId.PELVIS to driveJoint(rot = rot),
        JointId.TORSO to driveJoint(rot = rot),
        JointId.CHEST to driveJoint(rot = rot),
        JointId.NECK to driveJoint(rot = rot),
        JointId.HEAD to driveJoint(rot = headRot),
    )
    fun eyeForward(q: Quat): FloatArray {
        val f = q.rotate(Vec3(1f, 0f, 0f))
        return floatArrayOf(f.x, f.y, f.z)
    }
    check("drive rest pose is all identity with the pelvis root") {
        val driven = LocalAvatarDrive.drive(driveFrame(TrackedPose.restPose(AvatarShape())))
        driven.bonesDriven == 21 &&
            driven.bones.values.all { quatAngleBetween(it.rotation, Quat.IDENTITY) < 1e-3f } &&
            driven.rootPosition == Vec3(0f, 0f, 0.9f) &&
            driven.rootRotation == Quat.IDENTITY && !driven.eyesTracked &&
            driven.bone("mEyeLeft")?.provenance == Provenance.DEFAULT
    }
    check("drive head yaw 90 with body identity puts the yaw on mHead") {
        val driven = LocalAvatarDrive.drive(
            driveFrame(spineJoints(Quat.IDENTITY, yawQuat((PI / 2).toFloat()))),
        )
        quatAngleBetween(driven.bone("mHead")!!.rotation, yawQuat((PI / 2).toFloat())) < 1e-3f &&
            quatAngleBetween(driven.bone("mNeck")!!.rotation, Quat.IDENTITY) < 1e-3f &&
            driven.bone("mHead")!!.provenance == Provenance.TRACKED
    }
    check("drive body yaw 90 with matching head yaw leaves the relative bones quiet") {
        val driven = LocalAvatarDrive.drive(
            driveFrame(spineJoints(yawQuat((PI / 2).toFloat()))),
        )
        quatAngleBetween(driven.bone("mHead")!!.rotation, Quat.IDENTITY) < 1e-3f &&
            quatAngleBetween(driven.bone("mNeck")!!.rotation, Quat.IDENTITY) < 1e-3f &&
            quatAngleBetween(driven.bone("mChest")!!.rotation, Quat.IDENTITY) < 1e-3f &&
            quatAngleBetween(driven.bone("mPelvis")!!.rotation, yawQuat((PI / 2).toFloat())) < 1e-3f
    }
    check("drive chest pitch 30 bends the neck back relative") {
        val joints = mapOf(
            JointId.PELVIS to driveJoint(),
            JointId.TORSO to driveJoint(),
            JointId.CHEST to driveJoint(rot = pitchQuat((PI / 6).toFloat())),
            JointId.NECK to driveJoint(),
            JointId.HEAD to driveJoint(),
        )
        val driven = LocalAvatarDrive.drive(driveFrame(joints))
        quatAngleBetween(driven.bone("mChest")!!.rotation, pitchQuat((PI / 6).toFloat())) < 1e-3f &&
            quatAngleBetween(driven.bone("mNeck")!!.rotation, pitchQuat((-PI / 6).toFloat())) < 1e-3f &&
            quatAngleBetween(driven.bone("mHead")!!.rotation, Quat.IDENTITY) < 1e-3f
    }
    check("drive arm chain is parent-relative") {
        val joints = mapOf(
            JointId.CHEST to driveJoint(),
            JointId.COLLAR_LEFT to driveJoint(),
            JointId.SHOULDER_LEFT to driveJoint(rot = yawQuat((PI / 4).toFloat())),
            JointId.ELBOW_LEFT to driveJoint(rot = yawQuat((PI / 4).toFloat())),
            JointId.WRIST_LEFT to driveJoint(rot = yawQuat((PI / 2).toFloat())),
        )
        val driven = LocalAvatarDrive.drive(driveFrame(joints))
        quatAngleBetween(driven.bone("mShoulderLeft")!!.rotation, yawQuat((PI / 4).toFloat())) < 1e-3f &&
            quatAngleBetween(driven.bone("mElbowLeft")!!.rotation, Quat.IDENTITY) < 1e-3f &&
            quatAngleBetween(driven.bone("mWristLeft")!!.rotation, yawQuat((PI / 4).toFloat())) < 1e-3f
    }
    check("drive eye bones follow the gaze, tracked") {
        val driven = LocalAvatarDrive.drive(
            driveFrame(emptyMap(), GazePose(0.34907f, 0.17453f)),
        )
        approxF(
            eyeForward(driven.bone("mEyeLeft")!!.rotation),
            floatArrayOf(0.92542f, 0.33682f, 0.17365f), 1e-3f,
        ) &&
            driven.bone("mEyeRight")!!.rotation == driven.bone("mEyeLeft")!!.rotation &&
            driven.bone("mEyeLeft")!!.provenance == Provenance.TRACKED && driven.eyesTracked
    }
    check("drive gaze beyond the clamp is clamped to natural eye rotation") {
        val driven = LocalAvatarDrive.drive(driveFrame(emptyMap(), GazePose(0.7f, 0.5f)))
        approx(yawOf(driven.bone("mEyeLeft")!!.rotation).toDouble(), GAZE_MAX_YAW_RAD.toDouble(), 1e-3) &&
            approx(pitchOf(driven.bone("mEyeLeft")!!.rotation).toDouble(), GAZE_MAX_PITCH_RAD.toDouble(), 1e-3)
    }
    check("drive no gaze leaves the eyes on head-gaze") {
        val driven = LocalAvatarDrive.drive(driveFrame(emptyMap()))
        driven.bone("mEyeLeft")!!.rotation == Quat.IDENTITY &&
            driven.bone("mEyeLeft")!!.provenance == Provenance.DEFAULT && !driven.eyesTracked
    }
    check("drive fingers pass through with Bento names and provenance") {
        val tracked = HandMapper.fromHandTracking(HandSide.LEFT, straightHand(false), Quat.IDENTITY)
        val wrist = JointPose(Vec3.ZERO, Quat.IDENTITY, Provenance.TRACKED)
        val curled = HandMapper.fromControllerCurl(HandSide.RIGHT, wrist, trigger = 0f, grip = 0f)
        val driven = LocalAvatarDrive.drive(driveFrame(emptyMap(), leftHand = tracked, rightHand = curled))
        driven.bone("mHandIndex1Left")?.provenance == Provenance.TRACKED &&
            driven.bone("mHandIndex1Right")?.provenance == Provenance.IK_SOLVED &&
            driven.bone("mHandThumb3Left") != null && driven.bone("mHandPinky2Right") != null
    }
    check("drive controller finger bends are relative, not wrist-relative") {
        // A yawed wrist separates the two readings: the old code
        // stored wrist * bend, the drive stores the bend itself.
        val wrist = JointPose(Vec3.ZERO, yawQuat((PI / 2).toFloat()), Provenance.TRACKED)
        val hand = HandMapper.fromControllerCurl(HandSide.LEFT, wrist, trigger = 1f, grip = 0f)
        val index1 = hand.finger(Finger.INDEX, 1)!!
        quatAngleBetween(index1.rotation, pitchQuat(-(HandMapper.MAX_CURL_RAD * 0.45f))) < 1e-3f
    }
    check("drive provenance weakens across the parent") {
        val joints = mapOf(
            JointId.CHEST to driveJoint(),
            JointId.COLLAR_LEFT to driveJoint(),
            JointId.SHOULDER_LEFT to driveJoint(
                rot = yawQuat((PI / 4).toFloat()), prov = Provenance.ESTIMATED,
            ),
            JointId.ELBOW_LEFT to driveJoint(rot = yawQuat((PI / 4).toFloat())),
        )
        val driven = LocalAvatarDrive.drive(driveFrame(joints))
        driven.bone("mElbowLeft")!!.provenance == Provenance.ESTIMATED &&
            driven.bone("mShoulderLeft")!!.provenance == Provenance.ESTIMATED
    }
    check("drive missing joint or parent omits the bone") {
        val joints = mapOf(
            JointId.SHOULDER_LEFT to driveJoint(rot = yawQuat((PI / 4).toFloat())),
            JointId.ELBOW_LEFT to driveJoint(rot = yawQuat((PI / 4).toFloat())),
        )
        val driven = LocalAvatarDrive.drive(driveFrame(joints))
        driven.bone("mShoulderLeft") == null && driven.bone("mElbowLeft") != null &&
            driven.bone("mWristLeft") == null
    }
    check("drive empty pose drives only the eyes") {
        val driven = LocalAvatarDrive.drive(driveFrame(emptyMap()))
        driven.bonesDriven == 2 && driven.rootPosition == null && driven.rootRotation == null
    }
    check("frame loop drives one local avatar pose per sampled frame") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val sampler = feedSampler(goodSampleFacts(gazeValid = true))
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, sampler,
        )
        val result = loop.runOnce()
        val driven = loop.lastDriven
        result == FrameLoopResult.RENDERED && loop.framesDriven == 1 &&
            loop.framesDriveFailed == 0 && driven != null && driven.eyesTracked &&
            driven.bone("mElbowLeft") != null &&
            driven.bone("mHandIndex1Left")?.provenance == Provenance.TRACKED &&
            // The sampler's IK arms have no collar joint, so the
            // shoulder bone has no parent to be relative to and is
            // honestly omitted — the elbow and wrist still drive.
            driven.bone("mShoulderLeft") == null
    }
    check("frame loop failing sample leaves the driven pose standing") {
        val sampleBridge = FakeSampleBridge(sampleFacts = goodSampleFacts())
        val sampleNative = NativeXrSample(sampleBridge)
        sampleNative.create()
        val sampler = CaptureSampler(sampleNative)
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, sampler,
        )
        val first = loop.runOnce()
        val drivenAt = loop.lastDriven?.drivenAtNs
        sampleBridge.sampleFacts =
            goodSampleFacts().copy(kind = XrSampleKind.ERROR, reason = "sync failed")
        val second = loop.runOnce()
        first == FrameLoopResult.RENDERED && second == FrameLoopResult.RENDERED &&
            loop.framesSampled == 1 && loop.framesSampleFailed == 1 &&
            loop.framesDriven == 1 && loop.framesDriveFailed == 0 &&
            loop.lastDriven?.drivenAtNs == drivenAt
    }

    // --- 29. M3 avatar mesh rendering, first chunk: forward kinematics over the
    // driven Bento bones + the pose-proxy plan the world scene draws.
    fun fkOf(driven: app.linkpoint.quest.xr.LocalAvatarPose) =
        AvatarKinematics.forwardKinematics(driven.bones, driven.rootPosition)
    fun approxV(a: Vec3, b: Vec3, eps: Float = 1e-3f) =
        approxF(floatArrayOf(a.x, a.y, a.z), floatArrayOf(b.x, b.y, b.z), eps)
    check("FK rest pose puts every joint at its rest position, identity rotations") {
        val rest = TrackedPose.restPose(AvatarShape())
        val driven = LocalAvatarDrive.drive(driveFrame(rest))
        val fk = fkOf(driven)
        fk.size == 19 && rest.all { (id, pose) ->
            val got = fk[id]
            got != null && approxV(got.position, pose.position) &&
                quatAngleBetween(got.rotation, Quat.IDENTITY) < 1e-3f
        }
    }
    check("FK pelvis yaw 90 rotates the whole chain about the pelvis") {
        val rest = TrackedPose.restPose(AvatarShape())
        val yawed = rest.mapValues { (_, pose) ->
            pose.copy(rotation = yawQuat((PI / 2).toFloat()))
        }
        val fk = fkOf(LocalAvatarDrive.drive(driveFrame(yawed)))
        approxV(fk[JointId.SHOULDER_LEFT]!!.position, Vec3(-0.21f, 0f, 1.36f)) &&
            approxV(fk[JointId.HEAD]!!.position, Vec3(0f, 0f, 1.54f)) &&
            quatAngleBetween(fk[JointId.HEAD]!!.rotation, yawQuat((PI / 2).toFloat())) < 1e-3f &&
            approxV(fk[JointId.ANKLE_RIGHT]!!.position, Vec3(0.095f, 0f, -0.03f))
    }
    check("FK head yaw 90 with body identity moves only the head rotation") {
        val fk = fkOf(
            LocalAvatarDrive.drive(driveFrame(spineJoints(Quat.IDENTITY, yawQuat((PI / 2).toFloat())))),
        )
        // The canned joints ride at z = 1 (driveJoint's default),
        // so the FK head sits 0.1 above its rest height.
        quatAngleBetween(fk[JointId.HEAD]!!.rotation, yawQuat((PI / 2).toFloat())) < 1e-3f &&
            quatAngleBetween(fk[JointId.NECK]!!.rotation, Quat.IDENTITY) < 1e-3f &&
            approxV(fk[JointId.HEAD]!!.position, Vec3(0f, 0f, 1.64f))
    }
    check("FK chest pitch 30 leans the neck and head back over the chest") {
        val joints = mapOf(
            JointId.PELVIS to driveJoint(),
            JointId.TORSO to driveJoint(),
            JointId.CHEST to driveJoint(rot = pitchQuat((PI / 6).toFloat())),
            JointId.NECK to driveJoint(),
            JointId.HEAD to driveJoint(),
        )
        val fk = fkOf(LocalAvatarDrive.drive(driveFrame(joints)))
        quatAngleBetween(fk[JointId.CHEST]!!.rotation, pitchQuat((PI / 6).toFloat())) < 1e-3f &&
            quatAngleBetween(fk[JointId.NECK]!!.rotation, Quat.IDENTITY) < 1e-3f &&
            // Pelvis at z = 1 (the canned default): chest at 1.28,
            // neck 0.24 up the pitched chest.
            approxV(fk[JointId.NECK]!!.position, Vec3(-0.12f, 0f, 1.4878f))
    }
    check("FK missing collar omits the shoulder but still places the elbow under the chest") {
        val joints = mapOf(
            JointId.PELVIS to driveJoint(),
            JointId.TORSO to driveJoint(),
            JointId.CHEST to driveJoint(),
            JointId.SHOULDER_LEFT to driveJoint(),
            JointId.ELBOW_LEFT to driveJoint(),
            JointId.WRIST_LEFT to driveJoint(),
        )
        val fk = fkOf(LocalAvatarDrive.drive(driveFrame(joints)))
        fk[JointId.SHOULDER_LEFT] == null &&
            // Pelvis at z = 1 (the canned default): chest at 1.28,
            // so the elbow rides 0.1 above its rest height too.
            approxV(fk[JointId.ELBOW_LEFT]!!.position, Vec3(0f, 0.25f, 1.16f)) &&
            quatAngleBetween(fk[JointId.ELBOW_LEFT]!!.rotation, Quat.IDENTITY) < 1e-3f &&
            approxV(fk[JointId.WRIST_LEFT]!!.position, Vec3(0f, 0.27f, 0.89f))
    }
    check("FK empty bone map is empty, and a pose with no pelvis anchors nothing") {
        AvatarKinematics.forwardKinematics(emptyMap(), Vec3(0f, 0f, 0.9f)).isEmpty() &&
            AvatarKinematics.forwardKinematics(
                mapOf("mPelvis" to BoneDrive(Quat.IDENTITY, Provenance.TRACKED)),
                null,
            ).isEmpty()
    }
    check("FK carries the bone provenance, weakened across the parent like the drive") {
        val joints = mapOf(
            JointId.PELVIS to driveJoint(),
            JointId.TORSO to driveJoint(),
            JointId.CHEST to driveJoint(),
            JointId.COLLAR_LEFT to driveJoint(prov = Provenance.ESTIMATED),
            JointId.SHOULDER_LEFT to driveJoint(prov = Provenance.ESTIMATED),
            JointId.ELBOW_LEFT to driveJoint(prov = Provenance.TRACKED),
        )
        val fk = fkOf(LocalAvatarDrive.drive(driveFrame(joints)))
        fk[JointId.ELBOW_LEFT]?.provenance == Provenance.ESTIMATED &&
            fk[JointId.SHOULDER_LEFT]?.provenance == Provenance.ESTIMATED
    }
    check("proxy plan for the rest pose is 19 joints + 18 limbs with the right sizes") {
        val rest = TrackedPose.restPose(AvatarShape())
        val fk = fkOf(LocalAvatarDrive.drive(driveFrame(rest)))
        val parts = AvatarKinematics.proxyParts(fk)
        val head = parts.first { it.kind == ProxyPartKind.JOINT && approxV(it.center, Vec3(0f, 0f, 1.54f)) }
        val spine = parts.first {
            it.kind == ProxyPartKind.LIMB && approxV(it.center, Vec3(0f, 0f, 0.97f))
        }
        parts.size == 37 &&
            parts.count { it.kind == ProxyPartKind.JOINT } == 19 &&
            parts.count { it.kind == ProxyPartKind.LIMB } == 18 &&
            approxV(head.scale, Vec3(0.2f, 0.2f, 0.2f)) && approxV(spine.scale, Vec3(0.1f, 0.1f, 0.14f))
    }
    check("proxy plan with no shoulder has no shoulder joint and no limb through it") {
        val joints = mapOf(
            JointId.PELVIS to driveJoint(),
            JointId.TORSO to driveJoint(),
            JointId.CHEST to driveJoint(),
            JointId.SHOULDER_LEFT to driveJoint(),
            JointId.ELBOW_LEFT to driveJoint(),
            JointId.WRIST_LEFT to driveJoint(),
        )
        val fk = fkOf(LocalAvatarDrive.drive(driveFrame(joints)))
        val parts = AvatarKinematics.proxyParts(fk)
        parts.count { it.kind == ProxyPartKind.JOINT } == 5 &&
            parts.count { it.kind == ProxyPartKind.LIMB } == 3 &&
            parts.none { it.kind == ProxyPartKind.JOINT && approxV(it.center, Vec3(0f, 0.21f, 1.36f)) }
    }
    check("proxy plan stretches the limb box along the segment, midpoint centred") {
        val rest = TrackedPose.restPose(AvatarShape())
        val yawed = rest.mapValues { (_, pose) ->
            pose.copy(rotation = yawQuat((PI / 2).toFloat()))
        }
        val fk = fkOf(LocalAvatarDrive.drive(driveFrame(yawed)))
        val parts = AvatarKinematics.proxyParts(fk)
        // Pelvis (0,0,0.9) -> chest (0,0,1.18) is on the yaw axis, so
        // the spine is unchanged; the left upper arm swings from
        // +Y to -X, running mostly straight down from the shoulder.
        val arm = parts.first {
            it.kind == ProxyPartKind.LIMB && approxV(it.center, Vec3(-0.23f, 0f, 1.21f))
        }
        // Shoulder (-0.21, 0, 1.36) -> elbow (-0.25, 0, 1.06): the
        // segment is sqrt(0.04^2 + 0.30^2) long, mostly straight down.
        approxV(arm.scale, Vec3(0.07f, 0.07f, 0.3027f)) &&
            approxF(
                floatArrayOf(arm.rotation.rotate(Vec3(0f, 0f, 1f)).x, arm.rotation.rotate(Vec3(0f, 0f, 1f)).y, arm.rotation.rotate(Vec3(0f, 0f, 1f)).z),
                floatArrayOf(-0.1322f, 0f, -0.9912f), 1e-3f,
            )
    }
    check("anchor offset lands the FK head on the rig head position") {
        approxV(
            AvatarKinematics.anchorOffset(Vec3(1f, 2f, 3f), Vec3(0.1f, 0.2f, 1.5f)),
            Vec3(0.9f, 1.8f, 1.5f),
        )
    }
    check("unit cube face is 24 verts, 36 indices, outward winding on every triangle") {
        val face = AvatarKinematics.unitCubeFace()
        var ok = face.vertexCount == 24 && face.indices.size == 36 &&
            face.indices.all { it in 0 until 24 } &&
            face.positions.all { it == -0.5f || it == 0.5f }
        var t = 0
        while (ok && t < 12) {
            val a = Vec3(face.positions[face.indices[t * 3] * 3], face.positions[face.indices[t * 3] * 3 + 1], face.positions[face.indices[t * 3] * 3 + 2])
            val b = Vec3(face.positions[face.indices[t * 3 + 1] * 3], face.positions[face.indices[t * 3 + 1] * 3 + 1], face.positions[face.indices[t * 3 + 1] * 3 + 2])
            val c = Vec3(face.positions[face.indices[t * 3 + 2] * 3], face.positions[face.indices[t * 3 + 2] * 3 + 1], face.positions[face.indices[t * 3 + 2] * 3 + 2])
            val n = Vec3(face.normals[face.indices[t * 3] * 3], face.normals[face.indices[t * 3] * 3 + 1], face.normals[face.indices[t * 3] * 3 + 2])
            ok = (b - a).cross(c - a).normalized().dot(n) > 0.99f
            t++
        }
        ok
    }

    // --- 30. M3 skinned Bento mesh, part 1: the wearer's system
    // body — the trunk's procedural AvatarBodyMesh + AvatarRig
    // skeleton, bridged from the driven bone map and GPU-skinned
    // per frame (MeshSkinner.palette -> setBonesAsMatrices).
    fun restRotations(): Map<String, Quat> =
        JointId.entries.associate { it.bentoName to Quat.IDENTITY }
    fun applyMat(m: FloatArray, v: Vec3): Vec3 = Vec3(
        m[0] * v.x + m[4] * v.y + m[8] * v.z + m[12],
        m[1] * v.x + m[5] * v.y + m[9] * v.z + m[13],
        m[2] * v.x + m[6] * v.y + m[10] * v.z + m[14],
    )
    fun restBridged() = AvatarPoseBridge.avatarPoseFromDriven(
        restRotations(), Vec3(0f, 0f, 0.9f),
    )!!
    check("rig has 157 joints under Filament's 256-bone limit, pelvis at origin") {
        val joints = AvatarRig.JOINTS
        val idx = AvatarRig.JOINT_INDEX
        joints.size == 157 && joints.size < 256 &&
            AvatarRig.REST_POSITIONS[idx.getValue("mPelvis")] == Vec3.ZERO &&
            approxV(AvatarRig.REST_POSITIONS[idx.getValue("mHead")], Vec3(-0.01f, 0f, 0.616f)) &&
            approxV(AvatarRig.REST_POSITIONS[idx.getValue("mAnkleLeft")], Vec3(0.004f, 0.082f, -1.0f)) &&
            approxV(AvatarRig.REST_POSITIONS[idx.getValue("mEyeLeft")], Vec3(0.088f, 0.036f, 0.695f)) &&
            AvatarRig.SOLE_TO_PELVIS == 1.09f && AvatarRig.REST_HEIGHT == 1.90f
    }
    check("body mesh is four rigged faces on the rig's skin, weights normalised") {
        val skin = AvatarBodyMesh.SKIN
        val faces = AvatarBodyMesh.FACES
        faces.size == 4 && skin.jointNames == AvatarRig.JOINTS.map { it.name } &&
            AvatarBodyMesh.FACE_TO_BAKED_SLOT.contentEquals(intArrayOf(8, 9, 10, 11)) &&
            faces.all { it.isRigged && it.vertexCount > 0 } &&
            faces.all { f ->
                (0 until f.vertexCount).all { v ->
                    val s = (0 until 4).sumOf { f.skinWeights!![v * 4 + it].toDouble() }
                    kotlin.math.abs(s - 1.0) < 1e-3
                }
            } &&
            faces[0].positions.filterIndexed { i, _ -> i % 3 == 2 }.let { zs -> zs.min() == 0.51f && zs.max() == 0.812f } &&
            faces[2].positions.filterIndexed { i, _ -> i % 3 == 2 }.min() == -1.09f
    }
    check("body skin inverse-bind is the negative rest position, bind shape identity") {
        val skin = AvatarBodyMesh.SKIN
        val headIdx = AvatarRig.JOINT_INDEX.getValue("mHead")
        skin.pelvisOffset == null && skin.altInverseBind == null &&
            approxF(
                floatArrayOf(skin.inverseBind[headIdx][12], skin.inverseBind[headIdx][13], skin.inverseBind[headIdx][14]),
                floatArrayOf(0.01f, 0f, -0.616f),
            ) &&
            approxF(
                skin.bindShape,
                floatArrayOf(1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f),
            ) &&
            // Bento extras (face, wings, tail) are unknown to the
            // base skeleton list — informational, never rejected —
            // while the core bones are known.
            skin.unknownJoints.contains("mFaceJaw") &&
            !skin.unknownJoints.contains("mHead") &&
            AvatarSkeleton.isKnown("mHead") && !AvatarSkeleton.isKnown("tail_01")
    }
    check("bridge rest pose puts the pelvis at sole height and the head over it") {
        val b = restBridged()
        approxV(b.pose.jointPosition("mPelvis"), Vec3(0f, 0f, 1.09f)) &&
            approxV(b.pose.jointPosition("mHead"), Vec3(-0.01f, 0f, 1.706f)) &&
            approxV(b.pose.jointPosition("mShoulderLeft"), Vec3(-0.021f, 0.164f, 1.534f)) &&
            approxV(b.pose.jointPosition("mAnkleLeft"), Vec3(0.004f, 0.082f, 0.09f)) &&
            quatAngleBetween(b.pose.jointRotation("mHead"), Quat.IDENTITY) < 1e-3f &&
            kotlin.math.abs(b.heightScale - 1.78f / 1.90f) < 1e-4f
    }
    check("bridge pelvis yaw 90 rotates the chain about the pelvis") {
        val b = AvatarPoseBridge.avatarPoseFromDriven(
            mapOf("mPelvis" to yawQuat((PI / 2).toFloat())),
            Vec3(0f, 0f, 0.9f),
        )!!
        approxV(b.pose.jointPosition("mHead"), Vec3(0f, -0.01f, 1.706f)) &&
            approxV(b.pose.jointPosition("mShoulderLeft"), Vec3(-0.164f, -0.021f, 1.534f)) &&
            quatAngleBetween(b.pose.jointRotation("mHead"), yawQuat((PI / 2).toFloat())) < 1e-3f
    }
    check("bridge missing elbow still places it under the shoulder, rotation inherited") {
        val rots = restRotations().filterKeys {
            it in setOf("mPelvis", "mTorso", "mChest", "mCollarLeft", "mShoulderLeft", "mWristLeft")
        }
        val b = AvatarPoseBridge.avatarPoseFromDriven(rots, Vec3(0f, 0f, 0.9f))!!
        approxV(b.pose.jointPosition("mElbowLeft"), Vec3(-0.021f, 0.412f, 1.534f)) &&
            approxV(b.pose.jointPosition("mWristLeft"), Vec3(-0.021f, 0.617f, 1.534f)) &&
            quatAngleBetween(b.pose.jointRotation("mElbowLeft"), Quat.IDENTITY) < 1e-3f
    }
    check("bridge crouch drops the pelvis by the tracked amount") {
        val b = AvatarPoseBridge.avatarPoseFromDriven(
            restRotations(), Vec3(0f, 0f, 0.7f),
        )!!
        kotlin.math.abs(b.pose.jointPosition("mPelvis").z - 0.8765f) < 1e-3f &&
            kotlin.math.abs(b.pose.jointPosition("mHead").z - 1.4925f) < 1e-3f
    }
    check("bridge returns null without a pelvis position or pelvis bone") {
        AvatarPoseBridge.avatarPoseFromDriven(restRotations(), null) == null &&
            AvatarPoseBridge.avatarPoseFromDriven(
                restRotations() - "mPelvis", Vec3(0f, 0f, 0.9f),
            ) == null
    }
    check("mesh anchor lands the skinned head on the rig head position") {
        val b = restBridged()
        val anchor = b.anchorFor(Vec3(1f, 2f, 3f))
        approxV(anchor, Vec3(1.0094f, 2f, 1.4018f)) &&
            approxV(anchor + b.headPosition * b.heightScale, Vec3(1f, 2f, 3f))
    }
    check("rest palette is one shared pelvis translation for every joint") {
        val b = restBridged()
        val palette = MeshSkinner.palette(AvatarBodyMesh.SKIN, b.pose)
        palette.size == 157 && palette.all { m ->
            m[0] == 1f && m[5] == 1f && m[10] == 1f && m[15] == 1f &&
                m[1] == 0f && m[2] == 0f && m[4] == 0f && m[6] == 0f && m[8] == 0f && m[9] == 0f &&
                m[12] == 0f && m[13] == 0f && kotlin.math.abs(m[14] - 1.09f) < 1e-4f
        }
    }
    check("palette maps a rest vertex to the posed joint") {
        val b = AvatarPoseBridge.avatarPoseFromDriven(
            mapOf("mPelvis" to yawQuat((PI / 2).toFloat())),
            Vec3(0f, 0f, 0.9f),
        )!!
        val palette = MeshSkinner.palette(AvatarBodyMesh.SKIN, b.pose)
        val headIdx = AvatarRig.JOINT_INDEX.getValue("mHead")
        approxV(applyMat(palette[headIdx], Vec3(-0.01f, 0f, 0.616f)), Vec3(0f, -0.01f, 1.706f))
    }
    check("flattened palette is contiguous column-major, head matrix at its joint offset") {
        val b = restBridged()
        val palette = MeshSkinner.palette(AvatarBodyMesh.SKIN, b.pose)
        val flat = MeshSkinner.flattenPalette(palette)
        val headIdx = AvatarRig.JOINT_INDEX.getValue("mHead")
        flat.size == 157 * 16 &&
            approxF(flat.copyOfRange(0, 16), palette[0]) &&
            approxF(flat.copyOfRange(headIdx * 16, headIdx * 16 + 16), palette[headIdx])
    }
    check("CPU skin of the body at rest is the bind pose translated to the pelvis") {
        val b = restBridged()
        val skinned = AvatarBodyMesh.skinFor(b.pose)
        val bind = AvatarBodyMesh.FACES
        skinned.size == 4 &&
            skinned[0].vertexCount == bind[0].vertexCount &&
            approxV(
                Vec3(skinned[0].positions[0], skinned[0].positions[1], skinned[0].positions[2]),
                Vec3(-0.066f, 0f, 1.6f),
            )
    }
    check("canned rigged LLMesh decodes with its skin and normalised weights") {
        fun u16(v: Int) = byteArrayOf((v and 0xFF).toByte(), ((v ushr 8) and 0xFF).toByte())
        fun deflate(data: ByteArray): ByteArray {
            val def = java.util.zip.Deflater()
            def.setInput(data)
            def.finish()
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(1024)
            while (!def.finished()) out.write(buf, 0, def.deflate(buf))
            def.end()
            return out.toByteArray()
        }
        val identity = listOf(1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f)
        val headInv = listOf(1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f, 0.01f, 0f, -0.616f, 1f)
        val pos = u16(0) + u16(0) + u16(0) + u16(65535) + u16(0) + u16(0) + u16(0) + u16(65535) + u16(0)
        val tris = u16(0) + u16(1) + u16(2)
        val weights = byteArrayOf(0, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte())
        val block = deflate(
            LlsdBinary.encode(
                listOf(
                    mapOf(
                        "Position" to pos,
                        "TriangleList" to tris,
                        "PositionDomain" to mapOf("Min" to listOf(0f, 0f, 0f), "Max" to listOf(1f, 1f, 1f)),
                        "Weights" to weights,
                    ),
                ),
            ),
        )
        val skinBlock = deflate(
            LlsdBinary.encode(
                mapOf(
                    "joint_names" to listOf("mPelvis", "mHead"),
                    "inverse_bind_matrix" to listOf(identity, headInv),
                    "bind_shape_matrix" to identity,
                    "pelvis_offset" to 0.125f,
                ),
            ),
        )
        val header = LlsdBinary.encode(
            mapOf(
                "high_lod" to mapOf("offset" to 0, "size" to block.size),
                "skin" to mapOf("offset" to block.size, "size" to skinBlock.size),
            ),
        )
        val asset = header + block + skinBlock
        val m = LlMesh.decode(asset)
        val face = m.faces.single()
        m.lod == "high_lod" && m.hasSkin && face.vertexCount == 3 && face.isRigged &&
            m.skin!!.jointNames == listOf("mPelvis", "mHead") &&
            kotlin.math.abs(m.skin!!.pelvisOffset!! - 0.125f) < 1e-6f &&
            approxF(face.positions, floatArrayOf(0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f)) &&
            face.skinWeights!![0] == 1f && face.skinJoints!![0] == 0 &&
            approxF(face.skinWeights!!.copyOfRange(0, 4), floatArrayOf(1f, 0f, 0f, 0f))
    }
    check("malformed mesh asset fails instead of inventing geometry") {
        runCatching { LlMesh.decode(ByteArray(0)) }.isFailure &&
            runCatching {
                LlMesh.decode(LlsdBinary.encode(mapOf("high_lod" to mapOf("offset" to 0, "size" to 4))))
            }.isFailure
    }

    // --- 31. M3 worn mesh-attachment fetch: caps store on the
    // region connect + MeshFetcher over GetMesh2 + the resolver
    // that turns worn mesh attachments into fetch entries.
    check("mesh AssetFetcher blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/scene/AssetFetcher.kt").readBytes()
        gitBlobSha(bytes) == "02d8a88aa33c1d27a0b379f5d9acb1589fd1c3ae"
    }
    check("mesh J2kDecoder blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/image/J2kDecoder.kt").readBytes()
        gitBlobSha(bytes) == "fbb46b5157955545984aba64738dce5ab8b6a4f8"
    }
    check("mesh J2kEntropy blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/image/J2kEntropy.kt").readBytes()
        gitBlobSha(bytes) == "920d25f27f66d10c848e569e14bff670e5aee1cb"
    }
    check("mesh TextureData blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/image/TextureData.kt").readBytes()
        gitBlobSha(bytes) == "962a1b2263740121f3617d90b581e6b0aaa53d68"
    }
    check("mesh TextureEviction blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/core/image/TextureEviction.kt").readBytes()
        gitBlobSha(bytes) == "6eab870143c82d5f7dc435dea7f5955c3b571ff4"
    }
    check("connect stores the caps map and prefers GetMesh2") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val s = feedSession()
        val http = capsHttp(
            envTwoKeyXml(),
            mapOf(
                "ExtEnvironment" to "http://127.0.0.1:9000/env",
                "EventQueueGet" to "http://127.0.0.1:9000/eq",
                "GetMesh2" to "http://127.0.0.1:9000/mesh2",
                "GetMesh" to "http://127.0.0.1:9000/mesh",
            ),
        )
        val rc = RegionConnect(s, scope, connectFactory(created), http = http)
        val result = runBlocking { rc.connect(connectFacts()) }
        // The caps job runs after the connect returns: poll
        // until the map lands (bounded, so a stuck fetch still
        // fails the check — 120 × 50 ms, up from 40: under
        // sibling-loop load the Default dispatcher can starve
        // the caps job past the old 2 s bound, which failed
        // this check once with identical sources). The poll
        // also waits for the environment sample: the check
        // asserts it landed, and it rides a separate job that
        // can lag the caps map under load — polling caps alone
        // let the check read `environment == null` and fail
        // after the caps had already landed.
        runBlocking {
            for (i in 0 until 120) {
                if (rc.capabilities.isNotEmpty() && s.environment != null) break
                kotlinx.coroutines.delay(50)
            }
        }
        // One seed POST serves both the caps store and the
        // environment fetch — the env sample still lands, and
        // the seed is not posted twice.
        val ok = result is RegionConnectResult.Connected &&
            rc.capabilities["GetMesh2"] == "http://127.0.0.1:9000/mesh2" &&
            rc.meshCapability == "http://127.0.0.1:9000/mesh2" &&
            rc.meshFetcher != null && s.environment != null &&
            http.seedCalls == 1 && http.envCalls == 1
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect falls back to GetMesh when GetMesh2 is absent") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val s = feedSession()
        val http = capsHttp(
            envTwoKeyXml(),
            mapOf(
                "ExtEnvironment" to "http://127.0.0.1:9000/env",
                "GetMesh" to "http://127.0.0.1:9000/mesh",
            ),
        )
        val rc = RegionConnect(s, scope, connectFactory(created), http = http)
        val result = runBlocking { rc.connect(connectFacts()) }
        runBlocking {
            for (i in 0 until 120) {
                if (rc.capabilities.isNotEmpty()) break
                kotlinx.coroutines.delay(50)
            }
        }
        val ok = result is RegionConnectResult.Connected &&
            rc.meshCapability == "http://127.0.0.1:9000/mesh" &&
            rc.meshFetcher != null
        rc.disconnect(); scope.cancel()
        ok
    }
    check("disconnect clears the caps map and the mesh fetcher") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val s = feedSession()
        val http = capsHttp(envTwoKeyXml())
        val rc = RegionConnect(s, scope, connectFactory(created), http = http)
        val result = runBlocking { rc.connect(connectFacts()) }
        runBlocking {
            for (i in 0 until 120) {
                if (rc.capabilities.isNotEmpty()) break
                kotlinx.coroutines.delay(50)
            }
        }
        rc.disconnect()
        val ok = result is RegionConnectResult.Connected &&
            rc.capabilities.isEmpty() && rc.meshCapability == null &&
            rc.meshFetcher == null
        scope.cancel()
        ok
    }
    // The canned mesh asset, same builder as the section-30
    // rigged-decode check (one triangle, skinned mPelvis/mHead).
    fun cannedMeshAsset(): ByteArray {
        fun u16(v: Int) = byteArrayOf((v and 0xFF).toByte(), ((v ushr 8) and 0xFF).toByte())
        fun deflate(data: ByteArray): ByteArray {
            val def = java.util.zip.Deflater()
            def.setInput(data)
            def.finish()
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(1024)
            while (!def.finished()) out.write(buf, 0, def.deflate(buf))
            def.end()
            return out.toByteArray()
        }
        val identity = listOf(1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f)
        val headInv = listOf(1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f, 0.01f, 0f, -0.616f, 1f)
        val pos = u16(0) + u16(0) + u16(0) + u16(65535) + u16(0) + u16(0) + u16(0) + u16(65535) + u16(0)
        val tris = u16(0) + u16(1) + u16(2)
        val weights = byteArrayOf(0, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte())
        val block = deflate(
            LlsdBinary.encode(
                listOf(
                    mapOf(
                        "Position" to pos,
                        "TriangleList" to tris,
                        "PositionDomain" to mapOf("Min" to listOf(0f, 0f, 0f), "Max" to listOf(1f, 1f, 1f)),
                        "Weights" to weights,
                    ),
                ),
            ),
        )
        val skinBlock = deflate(
            LlsdBinary.encode(
                mapOf(
                    "joint_names" to listOf("mPelvis", "mHead"),
                    "inverse_bind_matrix" to listOf(identity, headInv),
                    "bind_shape_matrix" to identity,
                    "pelvis_offset" to 0.125f,
                ),
            ),
        )
        val header = LlsdBinary.encode(
            mapOf(
                "high_lod" to mapOf("offset" to 0, "size" to block.size),
                "skin" to mapOf("offset" to block.size, "size" to skinBlock.size),
            ),
        )
        return header + block + skinBlock
    }
    fun meshSession(): ViewerSession {
        val s = feedSession()
        s.store.putForTest(
            SimObject(
                localId = 1, fullId = s.agentUuid, pcode = PCode.AVATAR,
                position = Vec3(128f, 128f, 30f),
            ),
        )
        return s
    }
    fun meshAttachment(
        localId: Long, pointId: Int, assetId: UUID, sculptType: Int = 5,
    ) = SimObject(
        localId = localId, parentId = 1, attachmentPoint = pointId,
        sculpt = SculptInfo(assetId, sculptType),
    )
    val meshAssetId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
    check("worn mesh attachment resolves and fetches to READY") {
        val s = meshSession()
        s.store.putForTest(meshAttachment(2, 1, meshAssetId))
        // Gated fake: the first update is deterministically
        // PENDING — a live fake's instant response can win the
        // race to READY inside the first update, which failed
        // this check (and the BoM check) under load.
        val http = GatedMeshHttp(HttpResponse(200, cannedMeshAsset()))
        val scope = connectScope()
        val fetcher = MeshFetcher(http, scope, { "http://127.0.0.1:9000/mesh2" })
        val worn = WornMeshAttachments(s) { fetcher }
        val pose = restBridged().pose
        val first = worn.update(pose)
        val pending = first.entries.singleOrNull()
        // The first update starts the download; the asset has
        // not arrived yet, so the entry is PENDING.
        val started = pending != null && pending.status == WornMeshStatus.PENDING &&
            pending.pointId == 1 && pending.assetId == meshAssetId
        http.gate.complete(Unit)
        runBlocking { fetcher.request(meshAssetId)?.await() }
        val fetched = http.meshCalls == 1 &&
            http.lastMeshUrl?.contains("mesh_id=$meshAssetId") == true &&
            http.lastMeshHeaders?.get("Accept") == "application/vnd.ll.mesh"
        val second = worn.update(pose)
        val ready = second.entries.singleOrNull()
        val done = ready != null && ready.status == WornMeshStatus.READY &&
            ready.decoded != null && ready.decoded.faces.single().vertexCount == 3 &&
            ready.decoded.hasSkin &&
            second.readyAttachmentIds == setOf(2L) &&
            second.pendingCount == 0 && second.failedCount == 0 &&
            ready.anchorPosition != null &&
            ready.anchorPosition == pose.attachmentTransform(1).first &&
            ready.anchorRotation == pose.attachmentTransform(1).second
        scope.cancel()
        started && fetched && done
    }
    check("worn mesh without a pose still fetches, anchor stays null") {
        val s = meshSession()
        s.store.putForTest(meshAttachment(2, 1, meshAssetId))
        val http = FakeMeshHttp(HttpResponse(200, cannedMeshAsset()))
        val scope = connectScope()
        val fetcher = MeshFetcher(http, scope, { "http://127.0.0.1:9000/mesh2" })
        val worn = WornMeshAttachments(s) { fetcher }
        runBlocking { fetcher.request(meshAssetId)?.await() }
        val state = worn.update(null)
        val e = state.entries.singleOrNull()
        val ok = e != null && e.status == WornMeshStatus.READY && e.decoded != null &&
            e.anchorPosition == null && e.anchorRotation == null
        scope.cancel()
        ok
    }
    check("worn mesh without a fetcher stays PENDING, never FAILED") {
        val s = meshSession()
        s.store.putForTest(meshAttachment(2, 1, meshAssetId))
        val worn = WornMeshAttachments(s) { null }
        val state = worn.update(restBridged().pose)
        val e = state.entries.singleOrNull()
        e != null && e.status == WornMeshStatus.PENDING && e.decoded == null &&
            e.error == null && state.pendingCount == 1 && state.failedCount == 0
    }
    check("worn mesh fetch failure is FAILED with the error kept") {
        val s = meshSession()
        s.store.putForTest(meshAttachment(2, 1, meshAssetId))
        val http = FakeMeshHttp(HttpResponse(404, byteArrayOf()))
        val scope = connectScope()
        val fetcher = MeshFetcher(http, scope, { "http://127.0.0.1:9000/mesh2" })
        val worn = WornMeshAttachments(s) { fetcher }
        runBlocking { fetcher.request(meshAssetId)?.await() }
        val state = worn.update(restBridged().pose)
        val e = state.entries.singleOrNull()
        val ok = e != null && e.status == WornMeshStatus.FAILED && e.decoded == null &&
            e.error != null && state.failedCount == 1 &&
            state.readyAttachmentIds.isEmpty()
        scope.cancel()
        ok
    }
    check("worn mesh ignores HUD, prim and sculpt-map attachments") {
        val s = meshSession()
        s.store.putForTest(meshAttachment(2, 35, meshAssetId)) // HUD Center — screen-space
        s.store.putForTest(meshAttachment(3, 1, UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"), sculptType = 1)) // sculpt map
        s.store.putForTest(
            SimObject(localId = 4, parentId = 1, attachmentPoint = 1), // plain prim
        )
        val http = FakeMeshHttp(HttpResponse(200, cannedMeshAsset()))
        val scope = connectScope()
        val fetcher = MeshFetcher(http, scope, { "http://127.0.0.1:9000/mesh2" })
        val worn = WornMeshAttachments(s) { fetcher }
        val state = worn.update(restBridged().pose)
        val ok = state.entries.isEmpty() && http.meshCalls == 0
        scope.cancel()
        ok
    }
    check("worn mesh without our avatar is empty") {
        val s = feedSession()
        val worn = WornMeshAttachments(s) { null }
        worn.update(restBridged().pose) == WornMeshState.EMPTY
    }
    check("worn mesh entry drops out when the attachment leaves") {
        val s = meshSession()
        s.store.putForTest(meshAttachment(2, 1, meshAssetId))
        val http = FakeMeshHttp(HttpResponse(200, cannedMeshAsset()))
        val scope = connectScope()
        val fetcher = MeshFetcher(http, scope, { "http://127.0.0.1:9000/mesh2" })
        val worn = WornMeshAttachments(s) { fetcher }
        val first = worn.update(restBridged().pose)
        s.store.clear()
        s.store.putForTest(
            SimObject(
                localId = 1, fullId = s.agentUuid, pcode = PCode.AVATAR,
                position = Vec3(128f, 128f, 30f),
            ),
        )
        val second = worn.update(restBridged().pose)
        val ok = first.entries.size == 1 && second.entries.isEmpty() &&
            second.readyAttachmentIds.isEmpty()
        scope.cancel()
        ok
    }

    // --- 32. M3 draw ready worn-mesh attachments + BoM
    // auto-hide + the trunk AvatarRig re-vendor at b5d51ec9
    // (the CI #65 procedural-pose factoring the fetch chunk
    // queued alongside).
    check("re-vendored rig factors the procedural pose without changing it") {
        val stand = AvatarRig.proceduralLocalRotations(AvatarMotionPose.STAND, 0f)
        val crouchOff = AvatarRig.proceduralPelvisOffsetZ(AvatarMotionPose.CROUCH, 0f, 1f)
        val walkOff = AvatarRig.proceduralPelvisOffsetZ(AvatarMotionPose.WALK, 0f, 1f)
        val standPelvis = AvatarRig.computePose(1.9f).jointPosition("mPelvis").z
        val crouchPelvis = AvatarRig.computePose(1.9f, motion = AvatarMotionPose.CROUCH).jointPosition("mPelvis").z
        stand.size == 9 && "mTorso" in stand &&
            crouchOff == -0.32f && walkOff == 0.025f &&
            kotlin.math.abs(standPelvis - 0.14f) < 1e-4f &&
            kotlin.math.abs(crouchPelvis - -0.18f) < 1e-4f
    }
    check("draw plan places a READY attachment at its anchor, scaled") {
        val bridged = restBridged()
        val pose = bridged.pose
        val decoded = LlMesh.decode(cannedMeshAsset())
        val anchor = pose.attachmentTransform(1)
        val entry = WornMeshEntry(
            localId = 2, pointId = 1, assetId = meshAssetId,
            status = WornMeshStatus.READY, decoded = decoded,
            anchorPosition = anchor.first, anchorRotation = anchor.second,
            error = null,
        )
        val rigHead = Vec3(0f, 0f, 1.7f)
        val avatarAnchor = bridged.anchorFor(rigHead)
        val plan = planWornMeshDraw(
            WornMeshState(listOf(entry), setOf(2L), 0, 0),
            avatarAnchor, bridged.heightScale,
        )
        val d = plan.singleOrNull()
        val expectedPos = avatarAnchor + anchor.first * bridged.heightScale
        d != null && d.rigged && d.boneCount == 2 &&
            d.scale == bridged.heightScale &&
            d.worldRotation == anchor.second &&
            kotlin.math.abs(d.worldPosition.x - expectedPos.x) < 1e-5f &&
            kotlin.math.abs(d.worldPosition.y - expectedPos.y) < 1e-5f &&
            kotlin.math.abs(d.worldPosition.z - expectedPos.z) < 1e-5f
    }
    check("draw plan skips PENDING, FAILED, anchorless and decoded-less entries") {
        val bridged = restBridged()
        val pose = bridged.pose
        val decoded = LlMesh.decode(cannedMeshAsset())
        val anchor = pose.attachmentTransform(1)
        fun e(id: Long, status: WornMeshStatus, dec: LlMesh.Decoded?, pos: Vec3?) = WornMeshEntry(
            localId = id, pointId = 1, assetId = meshAssetId,
            status = status, decoded = dec,
            anchorPosition = pos, anchorRotation = anchor.second,
            error = null,
        )
        val state = WornMeshState(
            listOf(
                e(2, WornMeshStatus.PENDING, decoded, anchor.first),
                e(3, WornMeshStatus.FAILED, null, anchor.first),
                e(4, WornMeshStatus.READY, decoded, null),
                e(5, WornMeshStatus.READY, null, anchor.first),
            ),
            emptySet(), 2, 1,
        )
        planWornMeshDraw(state, bridged.anchorFor(Vec3(0f, 0f, 1.7f)), bridged.heightScale).isEmpty()
    }
    check("draw plan is empty without a bridged pose") {
        val bridged = restBridged()
        val decoded = LlMesh.decode(cannedMeshAsset())
        val anchor = bridged.pose.attachmentTransform(1)
        val entry = WornMeshEntry(
            localId = 2, pointId = 1, assetId = meshAssetId,
            status = WornMeshStatus.READY, decoded = decoded,
            anchorPosition = anchor.first, anchorRotation = anchor.second,
            error = null,
        )
        val state = WornMeshState(listOf(entry), setOf(2L), 0, 0)
        planWornMeshDraw(state, null, bridged.heightScale).isEmpty()
    }
    check("draw plan keeps local-id order") {
        val bridged = restBridged()
        val decoded = LlMesh.decode(cannedMeshAsset())
        val anchor = bridged.pose.attachmentTransform(1)
        fun e(id: Long) = WornMeshEntry(
            localId = id, pointId = 1, assetId = meshAssetId,
            status = WornMeshStatus.READY, decoded = decoded,
            anchorPosition = anchor.first, anchorRotation = anchor.second,
            error = null,
        )
        val state = WornMeshState(listOf(e(9), e(2)), setOf(2L, 9L), 0, 0)
        val plan = planWornMeshDraw(state, bridged.anchorFor(Vec3(0f, 0f, 1.7f)), bridged.heightScale)
        plan.map { it.entry.localId } == listOf(9L, 2L)
    }
    check("hidden body faces map from baked slots") {
        hiddenBodyFaceIndices(setOf(AvatarTextureSlots.HEAD_BAKED)) == setOf(AvatarBodyMesh.FACE_HEAD) &&
            hiddenBodyFaceIndices(
                setOf(
                    AvatarTextureSlots.UPPER_BAKED,
                    AvatarTextureSlots.LOWER_BAKED,
                    AvatarTextureSlots.EYES_BAKED,
                ),
            ) == setOf(AvatarBodyMesh.FACE_UPPER, AvatarBodyMesh.FACE_LOWER, AvatarBodyMesh.FACE_EYES) &&
            hiddenBodyFaceIndices(setOf(AvatarTextureSlots.SKIRT_BAKED, AvatarTextureSlots.HAIR_BAKED)).isEmpty() &&
            hiddenBodyFaceIndices(emptySet()).isEmpty()
    }
    check("a face is rigged only with skin joints and a skin") {
        val decoded = LlMesh.decode(cannedMeshAsset())
        val face = decoded.faces.single()
        val flat = app.linkpoint.core.scene.MeshFace(
            0,
            floatArrayOf(0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f),
            floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f),
            floatArrayOf(0f, 0f, 1f, 0f, 1f, 1f),
            intArrayOf(0, 1, 2),
        )
        faceIsRigged(face, decoded.skin) && !faceIsRigged(face, null) && !faceIsRigged(flat, decoded.skin)
    }
    check("attachment palette follows the driven pose, null when unrigged") {
        val bridged = restBridged()
        val decoded = LlMesh.decode(cannedMeshAsset())
        val anchor = bridged.pose.attachmentTransform(1)
        fun e(id: Long, dec: LlMesh.Decoded?) = WornMeshEntry(
            localId = id, pointId = 1, assetId = meshAssetId,
            status = WornMeshStatus.READY, decoded = dec,
            anchorPosition = anchor.first, anchorRotation = anchor.second,
            error = null,
        )
        val plan = planWornMeshDraw(
            WornMeshState(listOf(e(2, decoded)), setOf(2L), 0, 0),
            bridged.anchorFor(Vec3(0f, 0f, 1.7f)), bridged.heightScale,
        )
        val rigged = plan.singleOrNull()?.let { attachmentPalette(it, bridged.pose) }
        val flat = app.linkpoint.core.scene.MeshFace(
            0,
            floatArrayOf(0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f),
            floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f),
            floatArrayOf(0f, 0f, 1f, 0f, 1f, 1f),
            intArrayOf(0, 1, 2),
        )
        val unriggedDecoded = LlMesh.Decoded(decoded.lod, listOf(flat), hasSkin = false, skin = null)
        val unriggedPlan = planWornMeshDraw(
            WornMeshState(listOf(e(3, unriggedDecoded)), setOf(3L), 0, 0),
            bridged.anchorFor(Vec3(0f, 0f, 1.7f)), bridged.heightScale,
        )
        val unrigged = unriggedPlan.singleOrNull()?.let { attachmentPalette(it, bridged.pose) }
        rigged != null && rigged.size == 2 && unrigged == null
    }
    fun bomAttachment(
        localId: Long, pointId: Int, default: java.util.UUID,
        explicit: Map<Int, java.util.UUID> = emptyMap(),
    ) = SimObject(
        localId = localId, parentId = 1, attachmentPoint = pointId,
        sculpt = SculptInfo(meshAssetId, 5),
        textures = TextureEntry(
            FaceAppearance(default, floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f),
            explicit.mapValues { (_, u) ->
                FaceAppearance(u, floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f)
            },
        ),
    )
    check("BoM auto-hide hides the head slot once the mesh head is READY, not while PENDING") {
        // The PENDING phase is deterministic with no fetcher
        // (no capability, so the entry cannot be READY — a
        // live fetcher's instant fake can win the race to
        // READY inside the first update, which made this check
        // flaky when it asserted PENDING on a real fetch).
        val s = meshSession()
        s.store.putForTest(bomAttachment(2, 1, AvatarTextureSlots.BOM_HEAD))
        val pending = WornMeshAttachments(s) { null }.update(restBridged().pose)
        val pendingHidesNothing = pending.entries.singleOrNull()?.status == WornMeshStatus.PENDING &&
            pending.hiddenClassicSlots.isEmpty()
        // The READY phase: the real fetch lands, then the slot hides.
        val http = FakeMeshHttp(HttpResponse(200, cannedMeshAsset()))
        val scope = connectScope()
        val fetcher = MeshFetcher(http, scope, { "http://127.0.0.1:9000/mesh2" })
        val worn = WornMeshAttachments(s) { fetcher }
        runBlocking { fetcher.request(meshAssetId)?.await() }
        val second = worn.update(restBridged().pose)
        val readyHidesHead = second.entries.singleOrNull()?.status == WornMeshStatus.READY &&
            second.hiddenClassicSlots == setOf(AvatarTextureSlots.HEAD_BAKED)
        scope.cancel()
        pendingHidesNothing && readyHidesHead
    }
    check("BoM auto-hide ignores HUD attachments and counts explicit-face sentinels") {
        val s = meshSession()
        s.store.putForTest(bomAttachment(2, 35, AvatarTextureSlots.BOM_HEAD)) // HUD Center
        s.store.putForTest(
            bomAttachment(3, 1, FaceAppearance.BLANK_ID, mapOf(0 to AvatarTextureSlots.BOM_UPPER)),
        )
        val http = FakeMeshHttp(HttpResponse(200, cannedMeshAsset()))
        val scope = connectScope()
        val fetcher = MeshFetcher(http, scope, { "http://127.0.0.1:9000/mesh2" })
        val worn = WornMeshAttachments(s) { fetcher }
        runBlocking { fetcher.request(meshAssetId)?.await() }
        val state = worn.update(restBridged().pose)
        // The HUD head never hides; the explicit-face upper
        // sentinel on the READY chest attachment hides slot 9.
        val ok = state.hiddenClassicSlots == setOf(AvatarTextureSlots.UPPER_BAKED)
        scope.cancel()
        ok
    }
    check("BoM auto-hide never hides for a prim attachment with a baked sentinel") {
        val s = meshSession()
        s.store.putForTest(
            SimObject(
                localId = 4, parentId = 1, attachmentPoint = 1,
                textures = TextureEntry(
                    FaceAppearance(AvatarTextureSlots.BOM_LOWER, floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f),
                    emptyMap(),
                ),
            ),
        )
        val worn = WornMeshAttachments(s) { null }
        val state = worn.update(restBridged().pose)
        state.entries.isEmpty() && state.hiddenClassicSlots.isEmpty()
    }

    // --- 33. M3 baked textures: the wearer's four baked
    // appearance textures over GetTexture, resolved from the
    // AvatarAppearance state + the avatar object's TextureEntry,
    // uploaded to Filament through the trunk's GpuTextures.
    check("baked GpuTextures blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/viewer/world/GpuTextures.kt").readBytes()
        gitBlobSha(bytes) == "173cdfa5e2735dd96ce966be1719e8bda8b4dc48"
    }
    check("baked tiny J2K fixture blob sha") {
        val bytes = File(seed, "tools/j2k/tiny.j2k").readBytes()
        gitBlobSha(bytes) == "8a8e935c0db7fd7534d673dd0a135063cf5ef353"
    }
    // Canned baked appearance: one UUID per baked slot, carried
    // as an AvatarAppearance TextureEntry (the serialize/parse
    // round trip is the store's own path, not a shortcut).
    val bakedHead = UUID.fromString("11111111-1111-1111-1111-111111111111")
    val bakedUpper = UUID.fromString("22222222-2222-2222-2222-222222222222")
    val bakedLower = UUID.fromString("33333333-3333-3333-3333-333333333333")
    val bakedEyes = UUID.fromString("44444444-4444-4444-4444-444444444444")
    fun bakedFace(id: UUID) = FaceAppearance(id, floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f)
    fun bakedSession(slotIds: Map<Int, UUID>): ViewerSession {
        val s = meshSession()
        val te = TextureEntry(
            FaceAppearance(FaceAppearance.NULL_ID, floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f),
            slotIds.mapValues { (_, id) -> bakedFace(id) },
        )
        s.store.applyAvatarAppearance(s.agentUuid!!, te.serialize(), ByteArray(0), 0, 0, Vec3.ZERO)
        return s
    }
    check("baked slots resolve from AvatarAppearance") {
        val s = bakedSession(
            mapOf(
                AvatarTextureSlots.HEAD_BAKED to bakedHead,
                AvatarTextureSlots.UPPER_BAKED to bakedUpper,
                AvatarTextureSlots.LOWER_BAKED to bakedLower,
                AvatarTextureSlots.EYES_BAKED to bakedEyes,
            ),
        )
        val state = BakedTextures(s) { null }.update()
        state.faceIds == listOf(bakedHead, bakedUpper, bakedLower, bakedEyes) &&
            state.hiddenFaceIndices.isEmpty() &&
            state.pendingCount == 4 && state.failedCount == 0
    }
    check("baked slots fall back to classic layers on legacy sims") {
        val s = bakedSession(
            mapOf(
                AvatarTextureSlots.HEAD_BODYPAINT to bakedHead,
                AvatarTextureSlots.UPPER_SHIRT to bakedUpper,
                AvatarTextureSlots.LOWER_PANTS to bakedLower,
                AvatarTextureSlots.EYES_IRIS to bakedEyes,
            ),
        )
        val state = BakedTextures(s) { null }.update()
        state.faceIds == listOf(bakedHead, bakedUpper, bakedLower, bakedEyes) &&
            state.pendingCount == 4 && state.failedCount == 0
    }
    check("baked invisible hides the face instead of fetching") {
        val s = bakedSession(
            mapOf(
                AvatarTextureSlots.HEAD_BAKED to AvatarTextureSlots.IMG_INVISIBLE,
                AvatarTextureSlots.UPPER_BAKED to bakedUpper,
            ),
        )
        val state = BakedTextures(s) { null }.update()
        state.faceIds[0] == null && state.faceIds[1] == bakedUpper &&
            state.hiddenFaceIndices == setOf(0) &&
            state.pendingCount == 1 && state.failedCount == 0
    }
    check("baked blank keeps the placeholder, never fetches") {
        val s = bakedSession(mapOf(AvatarTextureSlots.HEAD_BAKED to FaceAppearance.BLANK_ID))
        val state = BakedTextures(s) { null }.update()
        state.faceIds[0] == null && state.hiddenFaceIndices.isEmpty() &&
            state.pendingCount == 0 && state.failedCount == 0
    }
    check("baked fetch goes READY over GetTexture") {
        val s = bakedSession(mapOf(AvatarTextureSlots.HEAD_BAKED to bakedHead))
        val j2k = File(seed, "tools/j2k/tiny.j2k").readBytes()
        val http = GatedTextureHttp(HttpResponse(200, j2k))
        val scope = connectScope()
        val fetcher = TextureFetcher(http, scope, { "http://127.0.0.1:9000/texture" })
        val baked = BakedTextures(s) { fetcher }
        val first = baked.update()
        // The first update starts the download; the gate holds
        // the GET open, so the face is deterministically PENDING
        // (a live fake's instant response can win the race to
        // READY inside the first update — the section-31 lesson).
        val started = first.faceIds[0] == bakedHead && first.pendingCount == 1 &&
            first.failedCount == 0 && first.hiddenFaceIndices.isEmpty()
        http.gate.complete(Unit)
        runBlocking {
            for (i in 0 until 120) {
                if (fetcher.peek(bakedHead) != null) break
                kotlinx.coroutines.delay(50)
            }
        }
        val data = fetcher.peek(bakedHead)
        val fetched = http.textureCalls == 1 &&
            http.lastTextureUrl?.contains("texture_id=$bakedHead") == true &&
            http.lastTextureHeaders?.get("Accept") == "image/x-j2c"
        val second = baked.update()
        val done = data != null && data.width > 0 && data.height > 0 && data.levels.isNotEmpty() &&
            second.pendingCount == 0 && second.failedCount == 0 &&
            second.faceIds[0] == bakedHead
        scope.cancel()
        started && fetched && done
    }
    check("baked fetch failure is FAILED with the error kept") {
        val s = bakedSession(mapOf(AvatarTextureSlots.HEAD_BAKED to bakedHead))
        val http = FakeTextureHttp(HttpResponse(404, byteArrayOf()))
        val scope = connectScope()
        val fetcher = TextureFetcher(http, scope, { "http://127.0.0.1:9000/texture" })
        val baked = BakedTextures(s) { fetcher }
        baked.update()
        runBlocking {
            for (i in 0 until 120) {
                if (fetcher.failure(bakedHead) != null) break
                kotlinx.coroutines.delay(50)
            }
        }
        val state = baked.update()
        val ok = state.faceIds[0] == bakedHead && state.failedCount == 1 &&
            state.pendingCount == 0 && fetcher.failure(bakedHead) != null
        scope.cancel()
        ok
    }
    check("baked textures without our avatar are empty") {
        val s = feedSession()
        BakedTextures(s) { null }.update() == BakedTextureState.EMPTY
    }
    check("baked textures without a fetcher stay PENDING, never FAILED") {
        val s = bakedSession(mapOf(AvatarTextureSlots.HEAD_BAKED to bakedHead))
        val state = BakedTextures(s) { null }.update()
        state.faceIds[0] == bakedHead && state.pendingCount == 1 && state.failedCount == 0
    }
    check("baked re-bake changes the id the scene rebuilds on") {
        val s = bakedSession(mapOf(AvatarTextureSlots.HEAD_BAKED to bakedHead))
        val baked = BakedTextures(s) { null }
        val first = baked.update()
        val newHead = UUID.fromString("55555555-5555-5555-5555-555555555555")
        val te = TextureEntry(
            FaceAppearance(FaceAppearance.NULL_ID, floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f),
            mapOf(AvatarTextureSlots.HEAD_BAKED to bakedFace(newHead)),
        )
        s.store.applyAvatarAppearance(s.agentUuid!!, te.serialize(), ByteArray(0), 0, 0, Vec3.ZERO)
        val second = baked.update()
        first.faceIds[0] == bakedHead && second.faceIds[0] == newHead
    }
    check("connect creates the texture fetcher over GetTexture and disconnect clears it") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val s = feedSession()
        val http = capsHttp(
            envTwoKeyXml(),
            mapOf(
                "ExtEnvironment" to "http://127.0.0.1:9000/env",
                "EventQueueGet" to "http://127.0.0.1:9000/eq",
                "GetTexture" to "http://127.0.0.1:9000/texture",
            ),
        )
        val rc = RegionConnect(s, scope, connectFactory(created), http = http)
        val result = runBlocking { rc.connect(connectFacts()) }
        runBlocking {
            for (i in 0 until 120) {
                if (rc.capabilities.isNotEmpty()) break
                kotlinx.coroutines.delay(50)
            }
        }
        val createdOk = result is RegionConnectResult.Connected &&
            rc.textureCapability == "http://127.0.0.1:9000/texture" &&
            rc.textureFetcher != null
        rc.disconnect()
        val clearedOk = rc.textureCapability == null && rc.textureFetcher == null
        scope.cancel()
        createdOk && clearedOk
    }

    // --- 34. M3 attachment-face textures: each ready worn-mesh
    // attachment's faces resolved from its TextureEntry through
    // AvatarAppearanceResolver.resolveTexture (BoM sentinels
    // become the baked UUIDs), fetched over GetTexture, applied
    // per face with the entry's own appearance.
    // A session with our avatar, the given baked slots in its
    // AvatarAppearance, and one worn mesh attachment (local id
    // 2, point 1) whose TextureEntry carries [defaultId] as the
    // default and [explicit] as the explicit faces.
    fun attachFaceSession(
        defaultId: UUID = FaceAppearance.NULL_ID,
        explicit: Map<Int, UUID> = emptyMap(),
        bakedSlots: Map<Int, UUID> = emptyMap(),
    ): ViewerSession {
        val s = bakedSession(bakedSlots)
        val face = { id: UUID -> FaceAppearance(id, floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f) }
        val te = TextureEntry(face(defaultId), explicit.mapValues { (_, id) -> face(id) })
        s.store.putForTest(meshAttachment(2, 1, meshAssetId).copy(textures = te))
        return s
    }
    // The worn-mesh state for the canned attachment, READY with
    // its single decoded face (face index 0), fetched through a
    // live fake mesh fetcher on the caller's scope.
    fun readyAttachmentState(s: ViewerSession, scope: kotlinx.coroutines.CoroutineScope): WornMeshState {
        val http = FakeMeshHttp(HttpResponse(200, cannedMeshAsset()))
        val fetcher = MeshFetcher(http, scope, { "http://127.0.0.1:9000/mesh2" })
        val worn = WornMeshAttachments(s) { fetcher }
        runBlocking { fetcher.request(meshAssetId)?.await() }
        return worn.update(restBridged().pose)
    }
    val plainFaceTexture = UUID.fromString("66666666-6666-6666-6666-666666666666")
    check("attachment face BoM sentinel resolves to the baked UUID") {
        val s = attachFaceSession(
            explicit = mapOf(0 to AvatarTextureSlots.BOM_HEAD),
            bakedSlots = mapOf(AvatarTextureSlots.HEAD_BAKED to bakedHead),
        )
        val scope = connectScope()
        val state = readyAttachmentState(s, scope)
        val resolved = AttachmentFaceTextures(s) { null }.update(state)
        val face = resolved.faces[2L]?.get(0)
        val ok = face != null && face.textureId == bakedHead && !face.hidden &&
            face.appearance.textureId == AvatarTextureSlots.BOM_HEAD &&
            resolved.pendingCount == 1 && resolved.failedCount == 0
        scope.cancel()
        ok
    }
    check("attachment face plain texture passes through unchanged") {
        val s = attachFaceSession(explicit = mapOf(0 to plainFaceTexture))
        val scope = connectScope()
        val state = readyAttachmentState(s, scope)
        val resolved = AttachmentFaceTextures(s) { null }.update(state)
        val face = resolved.faces[2L]?.get(0)
        val ok = face != null && face.textureId == plainFaceTexture && !face.hidden &&
            resolved.pendingCount == 1 && resolved.failedCount == 0
        scope.cancel()
        ok
    }
    check("attachment face default applies when no explicit face") {
        val s = attachFaceSession(defaultId = plainFaceTexture)
        val scope = connectScope()
        val state = readyAttachmentState(s, scope)
        val resolved = AttachmentFaceTextures(s) { null }.update(state)
        val face = resolved.faces[2L]?.get(0)
        val ok = face != null && face.textureId == plainFaceTexture && !face.hidden &&
            resolved.pendingCount == 1 && resolved.failedCount == 0
        scope.cancel()
        ok
    }
    check("attachment face BoM sentinel without a baked texture keeps the placeholder") {
        val s = attachFaceSession(explicit = mapOf(0 to AvatarTextureSlots.BOM_HEAD))
        val scope = connectScope()
        val state = readyAttachmentState(s, scope)
        val resolved = AttachmentFaceTextures(s) { null }.update(state)
        val face = resolved.faces[2L]?.get(0)
        val ok = face != null && face.textureId == null && !face.hidden &&
            resolved.pendingCount == 0 && resolved.failedCount == 0
        scope.cancel()
        ok
    }
    check("attachment face IMG_INVISIBLE hides the face instead of fetching") {
        val s = attachFaceSession(explicit = mapOf(0 to AvatarTextureSlots.IMG_INVISIBLE))
        val scope = connectScope()
        val state = readyAttachmentState(s, scope)
        val resolved = AttachmentFaceTextures(s) { null }.update(state)
        val face = resolved.faces[2L]?.get(0)
        val ok = face != null && face.textureId == null && face.hidden &&
            resolved.pendingCount == 0 && resolved.failedCount == 0
        scope.cancel()
        ok
    }
    check("attachment face blank keeps the placeholder, never fetches") {
        val s = attachFaceSession(explicit = mapOf(0 to FaceAppearance.BLANK_ID))
        val scope = connectScope()
        val state = readyAttachmentState(s, scope)
        val resolved = AttachmentFaceTextures(s) { null }.update(state)
        val face = resolved.faces[2L]?.get(0)
        val ok = face != null && face.textureId == null && !face.hidden &&
            resolved.pendingCount == 0 && resolved.failedCount == 0
        scope.cancel()
        ok
    }
    check("attachment face fetch goes READY over GetTexture") {
        val s = attachFaceSession(
            explicit = mapOf(0 to AvatarTextureSlots.BOM_HEAD),
            bakedSlots = mapOf(AvatarTextureSlots.HEAD_BAKED to bakedHead),
        )
        val scope = connectScope()
        val state = readyAttachmentState(s, scope)
        val j2k = File(seed, "tools/j2k/tiny.j2k").readBytes()
        val http = GatedTextureHttp(HttpResponse(200, j2k))
        val fetcher = TextureFetcher(http, scope, { "http://127.0.0.1:9000/texture" })
        val faces = AttachmentFaceTextures(s) { fetcher }
        val first = faces.update(state)
        // The first update starts the download; the gate holds
        // the GET open, so the face is deterministically PENDING
        // (a live fake's instant response can win the race to
        // READY inside the first update — the section-31 lesson).
        val started = first.faces[2L]?.get(0)?.textureId == bakedHead &&
            first.pendingCount == 1 && first.failedCount == 0
        http.gate.complete(Unit)
        runBlocking {
            for (i in 0 until 120) {
                if (fetcher.peek(bakedHead) != null) break
                kotlinx.coroutines.delay(50)
            }
        }
        val data = fetcher.peek(bakedHead)
        val fetched = http.textureCalls == 1 &&
            http.lastTextureUrl?.contains("texture_id=$bakedHead") == true &&
            http.lastTextureHeaders?.get("Accept") == "image/x-j2c"
        val second = faces.update(state)
        val done = data != null && data.width > 0 && data.height > 0 && data.levels.isNotEmpty() &&
            second.pendingCount == 0 && second.failedCount == 0 &&
            second.faces[2L]?.get(0)?.textureId == bakedHead
        scope.cancel()
        started && fetched && done
    }
    check("attachment face fetch failure is FAILED with the error kept") {
        val s = attachFaceSession(explicit = mapOf(0 to plainFaceTexture))
        val scope = connectScope()
        val state = readyAttachmentState(s, scope)
        val http = FakeTextureHttp(HttpResponse(404, byteArrayOf()))
        val fetcher = TextureFetcher(http, scope, { "http://127.0.0.1:9000/texture" })
        val faces = AttachmentFaceTextures(s) { fetcher }
        faces.update(state)
        runBlocking {
            for (i in 0 until 120) {
                if (fetcher.failure(plainFaceTexture) != null) break
                kotlinx.coroutines.delay(50)
            }
        }
        val second = faces.update(state)
        val ok = second.faces[2L]?.get(0)?.textureId == plainFaceTexture &&
            second.failedCount == 1 && second.pendingCount == 0 &&
            fetcher.failure(plainFaceTexture) != null
        scope.cancel()
        ok
    }
    check("attachment faces without our avatar are empty") {
        val s = feedSession()
        AttachmentFaceTextures(s) { null }.update(WornMeshState.EMPTY) == AttachmentFaceTextureState.EMPTY
    }
    check("attachment faces without a fetcher stay PENDING, never FAILED") {
        val s = attachFaceSession(explicit = mapOf(0 to plainFaceTexture))
        val scope = connectScope()
        val state = readyAttachmentState(s, scope)
        val resolved = AttachmentFaceTextures(s) { null }.update(state)
        val face = resolved.faces[2L]?.get(0)
        val ok = face != null && face.textureId == plainFaceTexture &&
            resolved.pendingCount == 1 && resolved.failedCount == 0
        scope.cancel()
        ok
    }
    check("attachment face re-bake changes the id the draw rebuilds on") {
        val s = attachFaceSession(
            explicit = mapOf(0 to AvatarTextureSlots.BOM_HEAD),
            bakedSlots = mapOf(AvatarTextureSlots.HEAD_BAKED to bakedHead),
        )
        val scope = connectScope()
        val state = readyAttachmentState(s, scope)
        val faces = AttachmentFaceTextures(s) { null }
        val first = faces.update(state)
        val newHead = UUID.fromString("55555555-5555-5555-5555-555555555555")
        val te = TextureEntry(
            FaceAppearance(FaceAppearance.NULL_ID, floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f),
            mapOf(AvatarTextureSlots.HEAD_BAKED to bakedFace(newHead)),
        )
        s.store.applyAvatarAppearance(s.agentUuid!!, te.serialize(), ByteArray(0), 0, 0, Vec3.ZERO)
        val second = faces.update(state)
        val ok = first.faces[2L]?.get(0)?.textureId == bakedHead &&
            second.faces[2L]?.get(0)?.textureId == newHead
        scope.cancel()
        ok
    }
    check("draw plan carries the resolved attachment face texture") {
        val s = attachFaceSession(
            explicit = mapOf(0 to AvatarTextureSlots.BOM_HEAD),
            bakedSlots = mapOf(AvatarTextureSlots.HEAD_BAKED to bakedHead),
        )
        val scope = connectScope()
        val state = readyAttachmentState(s, scope)
        val faceState = AttachmentFaceTextures(s) { null }.update(state)
        val bridged = restBridged()
        val plan = planWornMeshDraw(
            state, bridged.anchorFor(Vec3(0f, 0f, 1.7f)), bridged.heightScale, faceState,
        )
        val d = plan.singleOrNull()
        val ok = d != null && d.faceTextures[0]?.textureId == bakedHead &&
            !d.faceTextures[0]!!.hidden
        scope.cancel()
        ok
    }
    check("draw plan carries the hidden attachment face") {
        val s = attachFaceSession(explicit = mapOf(0 to AvatarTextureSlots.IMG_INVISIBLE))
        val scope = connectScope()
        val state = readyAttachmentState(s, scope)
        val faceState = AttachmentFaceTextures(s) { null }.update(state)
        val bridged = restBridged()
        val plan = planWornMeshDraw(
            state, bridged.anchorFor(Vec3(0f, 0f, 1.7f)), bridged.heightScale, faceState,
        )
        val d = plan.singleOrNull()
        val ok = d != null && d.faceTextures[0]?.hidden == true &&
            d.faceTextures[0]?.textureId == null
        scope.cancel()
        ok
    }
    check("draw plan without a face state keeps the placeholder") {
        val s = attachFaceSession(explicit = mapOf(0 to plainFaceTexture))
        val scope = connectScope()
        val state = readyAttachmentState(s, scope)
        val bridged = restBridged()
        val plan = planWornMeshDraw(
            state, bridged.anchorFor(Vec3(0f, 0f, 1.7f)), bridged.heightScale,
        )
        val d = plan.singleOrNull()
        val ok = d != null && d.faceTextures.isEmpty()
        scope.cancel()
        ok
    }
    check("attachment faces ignore PENDING entries and entries without a TextureEntry") {
        val s = attachFaceSession(explicit = mapOf(0 to plainFaceTexture))
        val scope = connectScope()
        val ready = readyAttachmentState(s, scope)
        val pending = WornMeshEntry(
            localId = 3, pointId = 1, assetId = meshAssetId,
            status = WornMeshStatus.PENDING, decoded = null,
            anchorPosition = null, anchorRotation = null, error = null,
        )
        // A second READY attachment with no TextureEntry at all.
        s.store.putForTest(meshAttachment(4, 1, meshAssetId))
        val withPending = readyAttachmentState(s, scope)
        val mixed = WornMeshState(
            ready.entries + withPending.entries.filter { it.localId == 4L } + pending,
            setOf(2L, 4L), 1, 0,
        )
        val resolved = AttachmentFaceTextures(s) { null }.update(mixed)
        val ok = resolved.faces.keys == setOf(2L) &&
            resolved.pendingCount == 1 && resolved.failedCount == 0
        scope.cancel()
        ok
    }

    // --- 35. M4 Touch input + thumbstick locomotion: the sample
    // wire's touch tail, the Touch → AgentUpdate model, snap turn,
    // fly toggle, the jump latch, and the region connect carrying
    // the intent (docs/M4-TOUCH-LOCOMOTION.md).
    fun touchIntent(
        leftX: Float = 0f, leftY: Float = 0f, leftButtons: Int = 0,
        rightX: Float = 0f, rightY: Float = 0f, rightButtons: Int = 0,
        nowNs: Long = 1_000_000_000L,
    ): LocomotionIntent {
        val locomotion = Locomotion()
        return locomotion.step(
            TouchState(
                TouchHand(leftX, leftY, leftButtons),
                TouchHand(rightX, rightY, rightButtons),
                nowNs,
            ),
            nowNs,
        )
    }
    // The control flags inside an AgentUpdate's body: uuid, uuid,
    // body quat, head quat, state u8, camera vec3, three axis
    // vec3s, far f32, then the u32 flags.
    fun agentUpdateControlFlags(msg: Outgoing): Long? {
        if (msg.id != Msg.AgentUpdate) return null
        val r = WireReader(msg.body)
        r.uuid(); r.uuid()
        r.vec3(); r.vec3(); r.u8(); r.vec3(); r.vec3(); r.vec3(); r.vec3()
        r.f32()
        return r.u32()
    }
    check("touch parser: old 371-field wire is malformed") {
        val wire = goodSampleWire().take(371).toTypedArray()
        parseNativeSample(wire).kind == XrSampleKind.ERROR
    }
    check("touch parser: garbage tail number is malformed") {
        val wire = goodSampleWire()
        wire[371] = "not-a-number"
        parseNativeSample(wire).kind == XrSampleKind.ERROR
    }
    check("touch parser: garbage tail button mask is malformed") {
        val wire = goodSampleWire()
        wire[373] = "1.5"
        parseNativeSample(wire).kind == XrSampleKind.ERROR
    }
    check("locomotion centred sticks send no flags") {
        val intent = touchIntent()
        intent.controlFlags == 0L && !intent.flying &&
            intent.yawOffsetRadians == 0f && intent.moveMagnitude == 0f
    }
    check("locomotion dead zone swallows small deflections") {
        val intent = touchIntent(leftX = 0.1f, leftY = 0.1f)
        intent.controlFlags == 0L && intent.moveMagnitude == 0f
    }
    check("locomotion forward back strafe map to the AT and LEFT flags") {
        val forward = touchIntent(leftY = 0.5f)
        val back = touchIntent(leftY = -0.5f)
        val right = touchIntent(leftX = 0.5f)
        val left = touchIntent(leftX = -0.5f)
        forward.controlFlags == AgentControl.AT_POS &&
            back.controlFlags == AgentControl.AT_NEG &&
            right.controlFlags == AgentControl.LEFT_NEG &&
            left.controlFlags == AgentControl.LEFT_POS
    }
    check("locomotion full deflection runs") {
        val forward = touchIntent(leftY = 1f)
        val strafe = touchIntent(leftX = 1f)
        val diagonal = touchIntent(leftX = 1f, leftY = 1f)
        forward.controlFlags == (AgentControl.AT_POS or AgentControl.FAST_AT) &&
            strafe.controlFlags == (AgentControl.LEFT_NEG or AgentControl.FAST_LEFT) &&
            diagonal.controlFlags ==
                (AgentControl.AT_POS or AgentControl.LEFT_NEG or
                    AgentControl.FAST_AT or AgentControl.FAST_LEFT)
    }
    check("locomotion snap turn right steps -30 degrees once per arm") {
        val locomotion = Locomotion()
        fun step(rightX: Float, nowNs: Long): LocomotionIntent =
            locomotion.step(
                TouchState(TouchHand(0f, 0f, 0), TouchHand(rightX, 0f, 0), nowNs),
                nowNs,
            )
        val first = step(0.8f, 1_000_000_000L)
        val held = step(0.8f, 1_100_000_000L)
        val rearmed = step(0.0f, 1_200_000_000L)
        val second = step(0.8f, 1_300_000_000L)
        approx(first.yawOffsetRadians.toDouble(), -(PI / 6), 1e-4) &&
            held.yawOffsetRadians == first.yawOffsetRadians &&
            rearmed.yawOffsetRadians == first.yawOffsetRadians &&
            approx(second.yawOffsetRadians.toDouble(), -(PI / 3), 1e-4)
    }
    check("locomotion snap turn left steps +30 degrees") {
        val intent = touchIntent(rightX = -0.8f)
        approx(intent.yawOffsetRadians.toDouble(), PI / 6, 1e-4)
    }
    check("locomotion snap turn cooldown paces repeated steps") {
        val locomotion = Locomotion()
        fun step(rightX: Float, nowNs: Long): LocomotionIntent =
            locomotion.step(
                TouchState(TouchHand(0f, 0f, 0), TouchHand(rightX, 0f, 0), nowNs),
                nowNs,
            )
        step(0.8f, 1_000_000_000L)
        step(0.0f, 1_100_000_000L)
        val early = step(0.8f, 1_200_000_000L)
        step(0.0f, 1_300_000_000L)
        val late = step(0.8f, 1_400_000_000L)
        approx(early.yawOffsetRadians.toDouble(), -(PI / 6), 1e-4) &&
            approx(late.yawOffsetRadians.toDouble(), -(PI / 3), 1e-4)
    }
    check("locomotion B toggles flying, second press toggles off") {
        val locomotion = Locomotion()
        fun step(buttons: Int, nowNs: Long): LocomotionIntent =
            locomotion.step(
                TouchState(TouchHand(0f, 0f, 0), TouchHand(0f, 0f, buttons), nowNs),
                nowNs,
            )
        val on = step(TOUCH_BUTTON_SECONDARY, 1_000_000_000L)
        val held = step(TOUCH_BUTTON_SECONDARY, 1_100_000_000L)
        val released = step(0, 1_200_000_000L)
        val off = step(TOUCH_BUTTON_SECONDARY, 1_300_000_000L)
        on.flying && (on.controlFlags and AgentControl.FLY) != 0L &&
            held.flying && released.flying && !off.flying &&
            (off.controlFlags and AgentControl.FLY) == 0L
    }
    check("locomotion right stick Y flies up and down only while flying") {
        val grounded = touchIntent(rightY = 0.8f)
        val locomotion = Locomotion()
        locomotion.step(
            TouchState(TouchHand(0f, 0f, 0), TouchHand(0f, 0f, TOUCH_BUTTON_SECONDARY), 1_000_000_000L),
            1_000_000_000L,
        )
        val up = locomotion.step(
            TouchState(TouchHand(0f, 0f, 0), TouchHand(0f, 0.8f, 0), 1_100_000_000L),
            1_100_000_000L,
        )
        val down = locomotion.step(
            TouchState(TouchHand(0f, 0f, 0), TouchHand(0f, -0.8f, 0), 1_200_000_000L),
            1_200_000_000L,
        )
        (grounded.controlFlags and AgentControl.UP_POS) == 0L &&
            (grounded.controlFlags and AgentControl.UP_NEG) == 0L &&
            (up.controlFlags and AgentControl.UP_POS) != 0L &&
            (down.controlFlags and AgentControl.UP_NEG) != 0L
    }
    check("locomotion A latches the jump for 1.2 seconds, then expires") {
        val locomotion = Locomotion()
        fun step(buttons: Int, nowNs: Long): LocomotionIntent =
            locomotion.step(
                TouchState(TouchHand(0f, 0f, 0), TouchHand(0f, 0f, buttons), nowNs),
                nowNs,
            )
        val pressed = step(TOUCH_BUTTON_PRIMARY, 1_000_000_000L)
        val released = step(0, 1_100_000_000L)
        val atOneSecond = step(0, 2_000_000_000L)
        val expired = step(0, 2_300_000_000L)
        pressed.jumpPressed && released.jumpPressed && atOneSecond.jumpPressed &&
            !expired.jumpPressed &&
            (pressed.controlFlags and AgentControl.UP_POS) != 0L &&
            (expired.controlFlags and AgentControl.UP_POS) == 0L
    }
    check("locomotion X Y and menu are reported but unbound") {
        val intent = touchIntent(leftButtons = TOUCH_BUTTON_PRIMARY or TOUCH_BUTTON_SECONDARY or TOUCH_BUTTON_MENU)
        intent.controlFlags == 0L && !intent.flying
    }
    check("locomotion freshness window matches the pose rule") {
        val intent = touchIntent(nowNs = 1_000_000_000L)
        Locomotion.isFresh(intent, 1_000_000_000L) &&
            Locomotion.isFresh(intent, 750_000_000L) &&
            !Locomotion.isFresh(intent, 3_000_000_001L) &&
            !Locomotion.isFresh(intent, 0L)
    }
    check("locomotion yaw offset turns the posed body and keeps the head world-fixed") {
        val frame = poseFrame(0f, 0f)
        val posed = PoseAgentUpdate.agentUpdateWithPose(
            egressAgentId, egressSessionId, 128f, 128f, 30f,
            yawOffsetRadians = (PI / 6).toFloat(), pose = frame.pose,
        ) ?: return@check false
        val (body, head) = agentUpdateQuats(posed) ?: return@check false
        approx(body[2].toDouble(), 0.258819, 1e-3) && approx(head[2].toDouble(), -0.258819, 1e-3)
    }
    check("locomotion connect sends posed updates with the move flags and the yaw offset") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val frame = poseFrame(0f, 0f)
        val intent = LocomotionIntent(
            AgentControl.AT_POS, (PI / 6).toFloat(), false, false, 0.5f, 1_000_000_000L,
        )
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            poseSource = { frame }, poseClock = { 1_000_000_000L },
            locomotionSource = { intent },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        val updates = created[0].sent.filter { it.id == Msg.AgentUpdate }
        val flags = updates.mapNotNull { agentUpdateControlFlags(it) }
        val quats = updates.mapNotNull { agentUpdateQuats(it) }
        val ok = result is RegionConnectResult.Connected && rc.agentUpdatesWithPose >= 1 &&
            rc.agentUpdatesWithMovement >= 1 && updates.isNotEmpty() &&
            flags.all { (it and AgentControl.AT_POS) != 0L } &&
            quats.all { (body, head) ->
                approx(body[2].toDouble(), 0.258819, 1e-3) && approx(head[2].toDouble(), -0.258819, 1e-3)
            }
        rc.disconnect(); scope.cancel()
        ok
    }
    check("locomotion stale intent sends zero flags but keeps the yaw offset") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val frame = poseFrame(0f, 0f, sampledAtNs = 2_500_000_000L)
        val intent = LocomotionIntent(
            AgentControl.AT_POS, (PI / 6).toFloat(), false, false, 0.5f, 0L,
        )
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            poseSource = { frame }, poseClock = { 2_500_000_000L },
            locomotionSource = { intent },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        val updates = created[0].sent.filter { it.id == Msg.AgentUpdate }
        val flags = updates.mapNotNull { agentUpdateControlFlags(it) }
        val quats = updates.mapNotNull { agentUpdateQuats(it) }
        val ok = result is RegionConnectResult.Connected && rc.agentUpdatesWithPose >= 1 &&
            rc.agentUpdatesWithMovement == 0 && updates.isNotEmpty() &&
            flags.all { it == 0L } &&
            quats.all { (body, head) ->
                approx(body[2].toDouble(), 0.258819, 1e-3) && approx(head[2].toDouble(), -0.258819, 1e-3)
            }
        rc.disconnect(); scope.cancel()
        ok
    }
    check("locomotion frame loop mirrors the sampler intent") {
        val events = mutableListOf<String>()
        val bridge = FakeFrameBridge(events = events)
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val sampler = feedSampler(
            goodSampleFacts(leftThumbstickY = 1f),
        )
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, sampler,
        )
        val result = loop.runOnce()
        val intent = loop.lastLocomotion
        result == FrameLoopResult.RENDERED && loop.framesSampled == 1 &&
            intent != null && (intent.controlFlags and AgentControl.AT_POS) != 0L &&
            (intent.controlFlags and AgentControl.FAST_AT) != 0L &&
            intent.moveMagnitude == 1f
    }

    // --- 36. M4 Touch input + thumbstick locomotion, step 2: the
    // snap-turn yaw offset turns the local avatar mesh (system
    // body, worn-mesh attachments, and pose proxy alike) about
    // the tracked head's vertical line, so the mesh head stays
    // pinned to the tracked head while the body turns beneath
    // it — the same offset the grid already sees.
    val turnYaw = (PI / 6).toFloat()
    check("avatar turn zero yaw is identity for a point") {
        AvatarTurn.rotateAboutVertical(Vec3(1f, 2f, 3f), Vec3(0f, 0f, 1.7f), 0f) == Vec3(1f, 2f, 3f)
    }
    check("avatar turn zero yaw is identity for a rotation") {
        AvatarTurn.rotateRotation(yawQuat(0.7f), 0f) == yawQuat(0.7f) &&
            AvatarTurn.rotation(0f) == Quat.IDENTITY
    }
    check("avatar turn +30 degrees rotates +X toward +Y") {
        val turned = AvatarTurn.rotateAboutVertical(Vec3(1f, 0f, 0f), Vec3.ZERO, turnYaw)
        approxV(turned, Vec3(0.8660254f, 0.5f, 0f), 1e-5f) &&
            approx(yawOf(AvatarTurn.rotation(turnYaw)).toDouble(), (PI / 6), 1e-4)
    }
    check("avatar turn -30 degrees rotates +X toward -Y") {
        val turned = AvatarTurn.rotateAboutVertical(Vec3(1f, 0f, 0f), Vec3.ZERO, -turnYaw)
        approxV(turned, Vec3(0.8660254f, -0.5f, 0f), 1e-5f) &&
            approx(yawOf(AvatarTurn.rotation(-turnYaw)).toDouble(), -(PI / 6), 1e-4)
    }
    check("avatar turn leaves the pivot point itself unmoved") {
        val pivot = Vec3(0.3f, -0.2f, 1.7f)
        AvatarTurn.rotateAboutVertical(pivot, pivot, 1.2f) == pivot
    }
    check("avatar turn rotation composes on the outside") {
        AvatarTurn.rotateRotation(Quat.IDENTITY, turnYaw) == yawQuat(turnYaw) &&
            approx(
                yawOf(AvatarTurn.rotateRotation(yawQuat(0.7f), turnYaw)).toDouble(),
                wrapAngle(0.7f + turnYaw).toDouble(), 1e-4,
            )
    }
    check("avatar turn keeps the mesh head pinned to the tracked head") {
        val bridged = restBridged()
        val rigHead = Vec3(0f, 0f, 1.7f)
        val anchor = bridged.anchorFor(rigHead)
        val turnedAnchor = AvatarTurn.rotateAboutVertical(anchor, rigHead, turnYaw)
        // The mesh entity transform is T(turnedAnchor) * Rz * S:
        // the head vertex lands on the tracked head exactly.
        val turnedHead = turnedAnchor + AvatarTurn.rotation(turnYaw).rotate(bridged.headPosition) * bridged.heightScale
        approxV(turnedHead, rigHead, 1e-5f)
    }
    check("avatar turn moves the pelvis with the body, not the head") {
        val bridged = AvatarPoseBridge.avatarPoseFromDriven(restRotations(), Vec3(0.2f, 0f, 0.9f))!!
        val rigHead = Vec3(0f, 0f, 1.7f)
        val anchor = bridged.anchorFor(rigHead)
        val pelvis = bridged.pose.jointPosition("mPelvis")
        val unturned = anchor + pelvis * bridged.heightScale
        val turnedAnchor = AvatarTurn.rotateAboutVertical(anchor, rigHead, turnYaw)
        val turned = turnedAnchor + AvatarTurn.rotation(turnYaw).rotate(pelvis) * bridged.heightScale
        // The turned pelvis is the unturned pelvis rotated about
        // the head's vertical line — and it did move (the pelvis
        // is off that line while leaning 0.2 m forward).
        approxV(turned, AvatarTurn.rotateAboutVertical(unturned, rigHead, turnYaw), 1e-5f) &&
            !approxV(turned, unturned, 1e-3f)
    }
    check("draw plan turns a READY attachment about the head pivot") {
        val bridged = restBridged()
        val pose = bridged.pose
        val decoded = LlMesh.decode(cannedMeshAsset())
        val anchor = pose.attachmentTransform(1)
        val entry = WornMeshEntry(
            localId = 2, pointId = 1, assetId = meshAssetId,
            status = WornMeshStatus.READY, decoded = decoded,
            anchorPosition = anchor.first, anchorRotation = anchor.second,
            error = null,
        )
        val state = WornMeshState(listOf(entry), setOf(2L), 0, 0)
        val rigHead = Vec3(0f, 0f, 1.7f)
        val avatarAnchor = bridged.anchorFor(rigHead)
        val plain = planWornMeshDraw(state, avatarAnchor, bridged.heightScale).single()
        val turned = planWornMeshDraw(state, avatarAnchor, bridged.heightScale, null, turnYaw, rigHead).single()
        approxV(turned.worldPosition, AvatarTurn.rotateAboutVertical(plain.worldPosition, rigHead, turnYaw), 1e-5f) &&
            quatAngleBetween(turned.worldRotation, yawQuat(turnYaw) * plain.worldRotation) < 1e-3f &&
            turned.scale == plain.scale && turned.rigged == plain.rigged
    }
    check("draw plan zero yaw is unchanged") {
        val bridged = restBridged()
        val decoded = LlMesh.decode(cannedMeshAsset())
        val anchor = bridged.pose.attachmentTransform(1)
        val entry = WornMeshEntry(
            localId = 2, pointId = 1, assetId = meshAssetId,
            status = WornMeshStatus.READY, decoded = decoded,
            anchorPosition = anchor.first, anchorRotation = anchor.second,
            error = null,
        )
        val state = WornMeshState(listOf(entry), setOf(2L), 0, 0)
        val rigHead = Vec3(0f, 0f, 1.7f)
        val avatarAnchor = bridged.anchorFor(rigHead)
        val plain = planWornMeshDraw(state, avatarAnchor, bridged.heightScale).single()
        val zero = planWornMeshDraw(state, avatarAnchor, bridged.heightScale, null, 0f, rigHead).single()
        zero.worldPosition == plain.worldPosition && zero.worldRotation == plain.worldRotation
    }
    check("draw plan turns nothing without a pivot") {
        val bridged = restBridged()
        val decoded = LlMesh.decode(cannedMeshAsset())
        val anchor = bridged.pose.attachmentTransform(1)
        val entry = WornMeshEntry(
            localId = 2, pointId = 1, assetId = meshAssetId,
            status = WornMeshStatus.READY, decoded = decoded,
            anchorPosition = anchor.first, anchorRotation = anchor.second,
            error = null,
        )
        val state = WornMeshState(listOf(entry), setOf(2L), 0, 0)
        val rigHead = Vec3(0f, 0f, 1.7f)
        val avatarAnchor = bridged.anchorFor(rigHead)
        val plain = planWornMeshDraw(state, avatarAnchor, bridged.heightScale).single()
        val noPivot = planWornMeshDraw(state, avatarAnchor, bridged.heightScale, null, turnYaw, null).single()
        noPivot.worldPosition == plain.worldPosition && noPivot.worldRotation == plain.worldRotation
    }
    check("proxy part turns about the head, keeping its distance from the head line") {
        val rest = TrackedPose.restPose(AvatarShape())
        val fk = fkOf(LocalAvatarDrive.drive(driveFrame(rest)))
        val parts = AvatarKinematics.proxyParts(fk)
        val rigHead = Vec3(0f, 0f, 1.7f)
        val anchor = AvatarKinematics.anchorOffset(rigHead, fk[JointId.HEAD]!!.position)
        // A limb off the head's vertical line: the left upper arm.
        val arm = parts.first { it.kind == ProxyPartKind.LIMB && it.center.y > 0.15f }
        val unturned = arm.center + anchor
        val turned = AvatarTurn.rotateAboutVertical(unturned, rigHead, turnYaw)
        val turnedRot = AvatarTurn.rotateRotation(arm.rotation, turnYaw)
        val offBefore = Vec3(unturned.x - rigHead.x, unturned.y - rigHead.y, 0f)
        val offAfter = Vec3(turned.x - rigHead.x, turned.y - rigHead.y, 0f)
        approx(offAfter.length().toDouble(), offBefore.length().toDouble(), 1e-4) &&
            approx(
                yawOf(turnedRot).toDouble(),
                wrapAngle(yawOf(arm.rotation) + turnYaw).toDouble(), 1e-4,
            ) &&
            approx(
                kotlin.math.atan2(offAfter.y.toDouble(), offAfter.x.toDouble()),
                wrapAngle(kotlin.math.atan2(offBefore.y.toDouble(), offBefore.x.toDouble()).toFloat() + turnYaw).toDouble(),
                1e-4,
            )
    }
    check("locomotion snap-turn offset turns the local avatar and keeps the head pinned") {
        val locomotion = Locomotion()
        val intent = locomotion.step(
            TouchState(TouchHand(0f, 0f, 0), TouchHand(0.8f, 0f, 0), 1_000_000_000L),
            1_000_000_000L,
        )
        val bridged = restBridged()
        val rigHead = Vec3(0f, 0f, 1.7f)
        val anchor = bridged.anchorFor(rigHead)
        val turnedAnchor = AvatarTurn.rotateAboutVertical(anchor, rigHead, intent.yawOffsetRadians)
        val turnedHead = turnedAnchor + AvatarTurn.rotation(intent.yawOffsetRadians).rotate(bridged.headPosition) * bridged.heightScale
        approx(intent.yawOffsetRadians.toDouble(), -(PI / 6), 1e-4) &&
            approxV(turnedHead, rigHead, 1e-5f)
    }
    check("avatar turn 180 degrees flips the facing") {
        val turned = AvatarTurn.rotateAboutVertical(Vec3(1f, 0f, 0f), Vec3.ZERO, PI.toFloat())
        approxV(turned, Vec3(-1f, 0f, 0f), 1e-5f) &&
            // atan2's branch at 180° is -π, not +π — the facing
            // is flipped either way, so compare the magnitude.
            approx(kotlin.math.abs(yawOf(AvatarTurn.rotation(PI.toFloat())).toDouble()), PI, 1e-4)
    }

    // --- 37. M4 Touch input + thumbstick locomotion, step 3: panel
    // interaction — the laser pointer + click on the M2 quad
    // panels (docs/M4-TOUCH-LOCOMOTION.md, step 3). The ray is
    // the controller aim pose (-Z forward) against the panel quad
    // in LOCAL space; the click is the trigger's press edge while
    // hovering, with hysteresis; the laser is the beam the world
    // scene draws.
    fun pointerController(
        x: Double, y: Double, z: Double,
        trigger: Float = 0f,
        valid: Boolean = true,
        orientation: DoubleArray = doubleArrayOf(0.0, 0.0, 0.0, 1.0),
    ): XrControllerSample = XrControllerSample(
        XrSamplePose.INVALID,
        XrSamplePose(doubleArrayOf(x, y, z), orientation, valid),
        trigger, 0f,
    )
    fun pointerHeadPose() = placePanelInFrontOfHead(
        doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
        VrPanelGeometry.DEFAULT,
    )
    fun pointerStep(
        pointer: PanelPointer,
        left: XrControllerSample, right: XrControllerSample,
        nowNs: Long = 1_000_000_000L,
    ) = pointer.step(
        left, right,
        doubleArrayOf(0.0, 0.0, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
        VrPanelGeometry.DEFAULT, nowNs,
    )
    fun feedPointerSampler(facts: XrSampleFacts, active: Boolean = true): CaptureSampler {
        val native = NativeXrSample(FakeSampleBridge(sampleFacts = facts))
        native.create()
        return CaptureSampler(
            native,
            panelGeometry = VrPanelGeometry.DEFAULT,
            panelActive = { active },
        )
    }
    check("pointer ray hits the panel centre") {
        val hit = panelRayHit(
            pointerController(0.0, 0.0, 0.0).aim, pointerHeadPose(), VrPanelGeometry.DEFAULT,
        )
        hit != null && approx(hit.u.toDouble(), 0.5, 1e-4) &&
            approx(hit.v.toDouble(), 0.5, 1e-4) &&
            approx(hit.distanceM.toDouble(), 1.2, 1e-4) &&
            approxV(hit.point, Vec3(0f, 0f, -1.2f), 1e-4f)
    }
    check("pointer ray maps the panel edges to the UV edges") {
        val pose = pointerHeadPose()
        val g = VrPanelGeometry.DEFAULT
        val left = panelRayHit(pointerController(-0.45, 0.0, 0.0).aim, pose, g)
        val right = panelRayHit(pointerController(0.45, 0.0, 0.0).aim, pose, g)
        val top = panelRayHit(pointerController(0.0, 0.225, 0.0).aim, pose, g)
        val bottom = panelRayHit(pointerController(0.0, -0.225, 0.0).aim, pose, g)
        left != null && approx(left.u.toDouble(), 0.0, 1e-4) &&
            approx(left.v.toDouble(), 0.5, 1e-4) &&
            right != null && approx(right.u.toDouble(), 1.0, 1e-4) &&
            approx(right.v.toDouble(), 0.5, 1e-4) &&
            top != null && approx(top.u.toDouble(), 0.5, 1e-4) &&
            approx(top.v.toDouble(), 0.0, 1e-4) &&
            bottom != null && approx(bottom.u.toDouble(), 0.5, 1e-4) &&
            approx(bottom.v.toDouble(), 1.0, 1e-4)
    }
    check("pointer ray past the edge misses") {
        val pose = pointerHeadPose()
        val g = VrPanelGeometry.DEFAULT
        panelRayHit(pointerController(-0.46, 0.0, 0.0).aim, pose, g) == null &&
            panelRayHit(pointerController(0.0, 0.23, 0.0).aim, pose, g) == null
    }
    check("pointer ray parallel to the panel misses") {
        // A 90° yaw about Y: the aim direction is +X, parallel to the quad.
        val yaw90 = doubleArrayOf(0.0, kotlin.math.sin(PI / 4), 0.0, kotlin.math.cos(PI / 4))
        panelRayHit(pointerController(0.0, 0.0, 0.0, orientation = yaw90).aim, pointerHeadPose(), VrPanelGeometry.DEFAULT) == null
    }
    check("pointer ray away from the panel misses") {
        // A 180° yaw about Y: the aim direction is +Z, away from the panel.
        val yaw180 = doubleArrayOf(0.0, 1.0, 0.0, 0.0)
        panelRayHit(pointerController(0.0, 0.0, 0.0, orientation = yaw180).aim, pointerHeadPose(), VrPanelGeometry.DEFAULT) == null
    }
    check("pointer ray from behind the panel misses") {
        // The controller is past the panel (z = -2.4); the ray
        // runs away from the quad, so the strike is behind it.
        panelRayHit(pointerController(0.0, 0.0, -2.4).aim, pointerHeadPose(), VrPanelGeometry.DEFAULT) == null
    }
    check("pointer invalid aim is no hover and no laser") {
        val pointer = PanelPointer()
        val state = pointerStep(
            pointer,
            pointerController(0.0, 0.0, 0.0, valid = false),
            pointerController(0.0, 0.0, 0.0, valid = false),
        )
        !state.hovering && state.hand == null && state.hit == null && state.laser == null
    }
    check("pointer trigger press while hovering fires one click") {
        val pointer = PanelPointer()
        val state = pointerStep(
            pointer,
            pointerController(0.0, 0.0, 0.0),
            pointerController(0.0, 0.0, 0.0, trigger = 1f),
        )
        state.hovering && state.hand == PanelPointerHand.RIGHT &&
            state.clicks == 1 && state.lastClick != null &&
            approx(state.lastClick!!.u.toDouble(), 0.5, 1e-4) &&
            approx(state.lastClick!!.v.toDouble(), 0.5, 1e-4) &&
            state.lastClick!!.hand == PanelPointerHand.RIGHT
    }
    check("pointer held trigger never repeats") {
        val pointer = PanelPointer()
        val right = pointerController(0.0, 0.0, 0.0, trigger = 1f)
        pointerStep(pointer, pointerController(0.0, 0.0, 0.0), right)
        val state = pointerStep(
            pointer, pointerController(0.0, 0.0, 0.0), right, nowNs = 1_000_014_000L,
        )
        state.clicks == 1
    }
    check("pointer release re-arms the next press") {
        val pointer = PanelPointer()
        val left = pointerController(0.0, 0.0, 0.0)
        pointerStep(pointer, left, pointerController(0.0, 0.0, 0.0, trigger = 1f))
        pointerStep(pointer, left, pointerController(0.0, 0.0, 0.0, trigger = 0f), nowNs = 1_000_014_000L)
        val state = pointerStep(
            pointer, left, pointerController(0.0, 0.0, 0.0, trigger = 1f), nowNs = 1_000_028_000L,
        )
        state.clicks == 2
    }
    check("pointer press while not hovering fires nothing") {
        val pointer = PanelPointer()
        // Both hands point past the panel (x = 2, off the quad),
        // the right trigger held — no hover, so no click.
        val state = pointerStep(
            pointer,
            pointerController(2.0, 0.0, 0.0),
            pointerController(2.0, 0.0, 0.0, trigger = 1f),
        )
        !state.hovering && state.clicks == 0 && state.lastClick == null
    }
    check("pointer press that starts off-panel fires nothing when it lands on-panel") {
        val pointer = PanelPointer()
        // The right trigger is held from off-panel (x = 2, a miss).
        pointerStep(pointer, pointerController(0.0, 0.0, 0.0), pointerController(2.0, 0.0, 0.0, trigger = 1f))
        // The hand wanders onto the panel still holding the trigger:
        // the edge already passed, so no click.
        val state = pointerStep(
            pointer,
            pointerController(0.0, 0.0, 0.0),
            pointerController(0.0, 0.0, 0.0, trigger = 1f),
            nowNs = 1_000_014_000L,
        )
        state.hovering && state.clicks == 0
    }
    check("pointer nearer hand wins, tie goes right") {
        val pointer = PanelPointer()
        // Left is closer to the panel (z = -0.6, 0.6 m out); right
        // is a full 1.2 m out — the nearer hit points.
        val near = pointerStep(
            pointer,
            pointerController(0.0, 0.0, -0.6),
            pointerController(0.2, 0.0, 0.0),
        )
        val nearOk = near.hand == PanelPointerHand.LEFT &&
            near.hit != null && approx(near.hit!!.distanceM.toDouble(), 0.6, 1e-4)
        // Both at the same distance: the right hand points.
        val tied = pointerStep(
            pointer,
            pointerController(0.0, 0.0, 0.0),
            pointerController(0.0, 0.0, 0.0),
            nowNs = 1_000_014_000L,
        )
        nearOk && tied.hand == PanelPointerHand.RIGHT
    }
    check("pointer laser ends at the hit while hovering") {
        val pointer = PanelPointer()
        val state = pointerStep(
            pointer,
            pointerController(0.0, 0.0, 0.0),
            pointerController(0.2, 0.0, 0.0),
        )
        val laser = state.laser
        laser != null && approxV(laser.start, Vec3(0.2f, 0f, 0f), 1e-4f) &&
            approxV(laser.end, Vec3(0.2f, 0f, -1.2f), 1e-4f)
    }
    check("pointer laser reaches max length off-panel") {
        val pointer = PanelPointer()
        // Both hands point past the panel (x = 2, off the quad),
        // so nothing hovers and the beam runs to max length from
        // the right hand.
        val state = pointerStep(
            pointer,
            pointerController(2.0, 0.0, 0.0),
            pointerController(2.0, 0.0, 0.0),
        )
        val laser = state.laser
        laser != null && approxV(laser.start, Vec3(2f, 0f, 0f), 1e-4f) &&
            approxV(laser.end, Vec3(2f, 0f, -PANEL_LASER_MAX_LENGTH_M), 1e-4f)
    }
    check("pointer laser plan aims the cube along the beam") {
        val pointer = PanelPointer()
        val state = pointerStep(
            pointer,
            pointerController(0.0, 0.0, 0.0),
            pointerController(0.2, 0.0, 0.0),
        )
        val plan = state.laser?.let { planPanelLaser(it) }
        plan != null && approxV(plan.center, Vec3(0.2f, 0f, -0.6f), 1e-4f) &&
            approx(plan.scale.x.toDouble(), 1.2, 1e-4) &&
            approx(plan.scale.y.toDouble(), 0.005, 1e-4) &&
            approx(plan.scale.z.toDouble(), 0.005, 1e-4) &&
            approxV(plan.rotation.rotate(Vec3(1f, 0f, 0f)), Vec3(0f, 0f, -1f), 1e-4f)
    }
    check("pointer laser plan rejects a degenerate beam") {
        planPanelLaser(PanelLaser(Vec3(0f, 0f, 0f), Vec3(0f, 0f, 0f))) == null
    }
    check("pointer sampler steps only while the panel is up") {
        val facts = goodSampleFacts()
        val up = feedPointerSampler(facts, active = true)
        val solvedUp = up.sampleFrame(standingHead, headIdentity, 1_000_000L)
        val down = feedPointerSampler(facts, active = false)
        val solvedDown = down.sampleFrame(standingHead, headIdentity, 1_000_000L)
        solvedUp != null && up.lastPointer != null && !up.lastPointer!!.hovering &&
            up.lastPointer!!.laser != null && solvedDown != null &&
            down.lastPointer == null
    }
    check("pointer frame loop mirrors the sampler state") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val sampler = feedPointerSampler(
            goodSampleFacts(
                rightAimPosition = doubleArrayOf(0.2, 0.0, 0.0),
            ),
            active = true,
        )
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, sampler,
        )
        val result = loop.runOnce()
        val pointer = loop.lastPanelPointer
        result == FrameLoopResult.RENDERED && loop.framesSampled == 1 &&
            pointer != null && pointer.hovering &&
            pointer.hand == PanelPointerHand.RIGHT &&
            pointer.hit != null &&
            approx(pointer.hit!!.u.toDouble(), (0.2 + 0.45) / 0.9, 1e-4) &&
            approx(pointer.hit!!.v.toDouble(), 0.5, 1e-4)
    }
    check("pointer reset clears clicks and trigger state") {
        val pointer = PanelPointer()
        pointerStep(pointer, pointerController(0.0, 0.0, 0.0), pointerController(0.0, 0.0, 0.0, trigger = 1f))
        pointer.reset()
        val state = pointerStep(
            pointer,
            pointerController(0.0, 0.0, 0.0),
            pointerController(0.0, 0.0, 0.0, trigger = 1f),
            nowNs = 1_000_014_000L,
        )
        pointer.clicks == 1 && state.clicks == 1 && state.lastClick != null
    }

    // --- 38. M4 Touch input + thumbstick locomotion, step 4: the
    // live login form's pixels (View → texture,
    // docs/M4-TOUCH-LOCOMOTION.md, step 4). The pure-Kotlin form
    // rasterizer draws the live form (fields, focus ring, hover
    // highlight, checkboxes, LOG IN button, status line) into
    // RGBA8; the layout is the single source of truth for the
    // pixels and the click hit-test; the native quad fill uploads
    // caller pixels, and the controller falls back to the
    // placeholder when the pixel path fails.
    fun formPx(pixels: ByteArray, width: Int, x: Int, y: Int): IntArray {
        val o = (y * width + x) * 4
        return intArrayOf(
            pixels[o].toInt() and 0xFF, pixels[o + 1].toInt() and 0xFF,
            pixels[o + 2].toInt() and 0xFF, pixels[o + 3].toInt() and 0xFF,
        )
    }
    fun formIs(p: IntArray, r: Int, g: Int, b: Int, a: Int = 255) =
        p[0] == r && p[1] == g && p[2] == b && p[3] == a
    fun formCount(
        pixels: ByteArray, width: Int, x0: Int, y0: Int, w: Int, h: Int,
        r: Int, g: Int, b: Int,
    ): Int {
        var n = 0
        for (y in y0 until y0 + h) {
            for (x in x0 until x0 + w) {
                if (formIs(formPx(pixels, width, x, y), r, g, b)) n++
            }
        }
        return n
    }
    fun formRectPx(rect: PanelRect, width: Int, height: Int) = intArrayOf(
        (rect.x * width).toInt(), (rect.y * height).toInt(),
        (rect.w * width).toInt(), (rect.h * height).toInt(),
    )
    fun formHeadPose() = doubleArrayOf(0.0, 0.0, 0.0) to
        doubleArrayOf(0.0, 0.0, 0.0, 1.0)
    check("form layout rects are inside the panel and do not overlap") {
        val rects = LoginFormLayout.formFields.map { LoginFormLayout.rect(it) }
        val inside = rects.all { r ->
            r.x >= 0f && r.y >= 0f && r.w > 0f && r.h > 0f &&
                r.x + r.w <= 1f && r.y + r.h <= 1f
        }
        var overlap = false
        for (i in rects.indices) {
            for (j in i + 1 until rects.size) {
                val a = rects[i]
                val b = rects[j]
                if (a.x < b.x + b.w && b.x < a.x + a.w &&
                    a.y < b.y + b.h && b.y < a.y + a.h
                ) overlap = true
            }
        }
        inside && !overlap
    }
    check("form fieldAt hits each field centre") {
        LoginFormLayout.formFields.all { field ->
            val r = LoginFormLayout.rect(field)
            LoginFormLayout.fieldAt(r.x + r.w / 2f, r.y + r.h / 2f) == field
        }
    }
    check("form fieldAt misses the gaps, the title, and the edges") {
        LoginFormLayout.fieldAt(0.5f, 0.05f) == null &&
            LoginFormLayout.fieldAt(0.5f, 0.265f) == null &&
            LoginFormLayout.fieldAt(0.5f, 0.95f) == null &&
            LoginFormLayout.fieldAt(0.01f, 0.01f) == null &&
            LoginFormLayout.fieldAt(-0.1f, 0.5f) == null &&
            LoginFormLayout.fieldAt(1.2f, 0.5f) == null &&
            LoginFormLayout.fieldAt(Float.NaN, 0.5f) == null
    }
    check("form render returns width*height*4 RGBA bytes at any size") {
        renderLoginFormPixels(LoginFormState(), 1024, 512).size == 1024 * 512 * 4 &&
            renderLoginFormPixels(LoginFormState(), 256, 128).size == 256 * 128 * 4
    }
    check("form render corner is the accent border and the gradient matches the placeholder") {
        val pixels = renderLoginFormPixels(LoginFormState(), 1024, 512)
        formIs(formPx(pixels, 1024, 0, 0), 45, 212, 191) &&
            formIs(formPx(pixels, 1024, 1023, 511), 45, 212, 191) &&
            run {
                val top = formPx(pixels, 1024, 100, 5)
                top[0] in 25..26 && top[1] in 33..34 && top[2] in 50..51 && top[3] == 255
            } &&
            run {
                val bottom = formPx(pixels, 1024, 100, 506)
                bottom[0] in 13..14 && bottom[1] in 17..18 &&
                    bottom[2] in 23..24 && bottom[3] == 255
            }
    }
    check("form title draws LINKPOINT centred") {
        val pixels = renderLoginFormPixels(LoginFormState(), 1024, 512)
        val count = formCount(pixels, 1024, 0, 19, 1024, 28, 235, 240, 245)
        var leftmost = Int.MAX_VALUE
        for (x in 0 until 1024) {
            for (y in 19 until 47) {
                if (formIs(formPx(pixels, 1024, x, y), 235, 240, 245)) {
                    if (x < leftmost) leftmost = x
                }
            }
        }
        count > 100 && leftmost in 400..412
    }
    check("form labels draw next to their boxes") {
        val pixels = renderLoginFormPixels(LoginFormState(), 1024, 512)
        val (_, y, _, h) = formRectPx(LoginFormLayout.usernameBox, 1024, 512)
        formCount(pixels, 1024, 48, y, 200, h, 203, 213, 225) > 20
    }
    check("form username value draws, and lower case renders uppercased") {
        val lower = renderLoginFormPixels(LoginFormState(username = "joe"), 1024, 512)
        val upper = renderLoginFormPixels(LoginFormState(username = "JOE"), 1024, 512)
        val empty = renderLoginFormPixels(LoginFormState(username = ""), 1024, 512)
        val (x, y, w, h) = formRectPx(LoginFormLayout.usernameBox, 1024, 512)
        lower.contentEquals(upper) &&
            formCount(lower, 1024, x, y, w, h, 235, 240, 245) > 0 &&
            formCount(empty, 1024, x, y, w, h, 235, 240, 245) == 0
    }
    check("form password renders as filled squares, never glyphs") {
        val masked = renderLoginFormPixels(LoginFormState(password = "A"), 1024, 512)
        val plain = renderLoginFormPixels(LoginFormState(username = "A"), 1024, 512)
        val (x, y, w, h) = formRectPx(LoginFormLayout.passwordBox, 1024, 512)
        val valueY = y + (h - 21) / 2
        val squareX = x + 8
        val squareY = valueY + 7
        // The 6x6 square is solid — a glyph always has a clear cell.
        var solid = true
        for (dy in 0 until 6) {
            for (dx in 0 until 6) {
                if (!formIs(formPx(masked, 1024, squareX + dx, squareY + dy), 235, 240, 245)) solid = false
            }
        }
        solid && formCount(plain, 1024, x, y, w, h, 235, 240, 245) == 0 &&
            !masked.contentEquals(plain)
    }
    check("form focus ring is teal around the focused field only") {
        val focused = renderLoginFormPixels(
            LoginFormState(focused = LoginFormField.USERNAME), 1024, 512,
        )
        val plain = renderLoginFormPixels(LoginFormState(), 1024, 512)
        val (x, y, w, h) = formRectPx(LoginFormLayout.usernameBox, 1024, 512)
        formIs(formPx(focused, 1024, x + w / 2, y - 2), 45, 212, 191) &&
            !formIs(formPx(plain, 1024, x + w / 2, y - 2), 45, 212, 191)
    }
    check("form hover lightens the hovered field and outlines it") {
        val rect = LoginFormLayout.passwordBox
        val hover = LoginFormState(
            hover = LoginFormHover(rect.x + rect.w / 2f, rect.y + rect.h / 2f),
        )
        val hovered = renderLoginFormPixels(hover, 1024, 512)
        val plain = renderLoginFormPixels(LoginFormState(), 1024, 512)
        val (x, y, w, h) = formRectPx(rect, 1024, 512)
        formIs(formPx(hovered, 1024, x + w / 2, y + h / 2), 44, 58, 84) &&
            formIs(formPx(plain, 1024, x + w / 2, y + h / 2), 30, 41, 59) &&
            formIs(formPx(hovered, 1024, x, y + h / 2), 148, 163, 184)
    }
    check("form checkbox check draws inside the box when checked") {
        val checked = renderLoginFormPixels(LoginFormState(tosAccepted = true), 1024, 512)
        val unchecked = renderLoginFormPixels(LoginFormState(tosAccepted = false), 1024, 512)
        val (x, y, w, h) = formRectPx(LoginFormLayout.tosBox, 1024, 512)
        formCount(checked, 1024, x, y, w, h, 45, 212, 191) > 0 &&
            formCount(unchecked, 1024, x, y, w, h, 45, 212, 191) == 0
    }
    check("form button is teal with dark text, dimmed while logging in") {
        val idle = renderLoginFormPixels(LoginFormState(), 1024, 512)
        val busy = renderLoginFormPixels(LoginFormState(loggingIn = true), 1024, 512)
        val (x, y, w, h) = formRectPx(LoginFormLayout.loginButton, 1024, 512)
        formIs(formPx(idle, 1024, x + 3, y + 2), 45, 212, 191) &&
            formCount(idle, 1024, x, y, w, h, 13, 17, 23) > 0 &&
            formIs(formPx(busy, 1024, x + 3, y + 2), 24, 90, 84) &&
            !idle.contentEquals(busy)
    }
    check("form status draws when set and nothing when empty") {
        val set = renderLoginFormPixels(LoginFormState(status = "HELLO"), 1024, 512)
        val empty = renderLoginFormPixels(LoginFormState(status = ""), 1024, 512)
        val y = (0.8867f * 512).toInt()
        formCount(set, 1024, 0, y, 1024, 14, 203, 213, 225) > 0 &&
            formCount(empty, 1024, 0, y, 1024, 14, 203, 213, 225) == 0
    }
    check("form status error is red, info is grey") {
        val error = renderLoginFormPixels(
            LoginFormState(status = "BAD", statusError = true), 1024, 512,
        )
        val info = renderLoginFormPixels(
            LoginFormState(status = "BAD", statusError = false), 1024, 512,
        )
        val y = (0.8867f * 512).toInt()
        formCount(error, 1024, 0, y, 1024, 14, 248, 113, 113) > 0 &&
            formCount(error, 1024, 0, y, 1024, 14, 203, 213, 225) == 0 &&
            formCount(info, 1024, 0, y, 1024, 14, 248, 113, 113) == 0 &&
            formCount(info, 1024, 0, y, 1024, 14, 203, 213, 225) > 0
    }
    check("form value clips at the box edge, never spills") {
        val long = renderLoginFormPixels(
            LoginFormState(username = "A".repeat(60)), 1024, 512,
        )
        val empty = renderLoginFormPixels(LoginFormState(username = ""), 1024, 512)
        val (x, y, w, h) = formRectPx(LoginFormLayout.usernameBox, 1024, 512)
        var spilled = false
        for (py in y until y + h) {
            for (px in x + w + 2 until x + w + 22) {
                if (!formPx(long, 1024, px, py).contentEquals(formPx(empty, 1024, px, py))) spilled = true
            }
        }
        !spilled && formCount(long, 1024, x, y, w, h, 235, 240, 245) > 0
    }
    check("form controller uses supplied pixels and falls back to the placeholder") {
        val (headPos, headOri) = formHeadPose()
        val pixels = ByteArray(1024 * 512 * 4) { 7 }
        val source = FakeQuadSource()
        val panel = VrPanelController(
            VrPanelGeometry.DEFAULT, source,
            pixelsProvider = { pixels },
        )
        panel.show()
        val layer = panel.layerForFrame(headPos, headOri)
        val usedPixels = layer != null && layer.imageIndex == 3 &&
            source.pixelCalls == 1 && source.calls == 0 &&
            source.lastPixels === pixels
        val wrong = FakeQuadSource()
        val wrongPanel = VrPanelController(
            VrPanelGeometry.DEFAULT, wrong,
            pixelsProvider = { ByteArray(10) },
        )
        wrongPanel.show()
        val wrongLayer = wrongPanel.layerForFrame(headPos, headOri)
        val fellBack = wrongLayer != null && wrongLayer.imageIndex == 3 &&
            wrong.pixelCalls == 1 && wrong.calls == 1
        val plain = FakeQuadSource()
        val plainPanel = VrPanelController(VrPanelGeometry.DEFAULT, plain)
        plainPanel.show()
        val plainLayer = plainPanel.layerForFrame(headPos, headOri)
        val placeholder = plainLayer != null && plain.pixelCalls == 0 && plain.calls == 1
        val failing = FakeQuadSource(next = null)
        failing.nextPixels = null
        val failingPanel = VrPanelController(
            VrPanelGeometry.DEFAULT, failing,
            pixelsProvider = { pixels },
        )
        failingPanel.show()
        val failedLayer = failingPanel.layerForFrame(headPos, headOri)
        val failed = failedLayer == null && failingPanel.framesPanelFailed == 1 &&
            failing.pixelCalls == 1 && failing.calls == 1
        usedPixels && fellBack && placeholder && failed
    }
    check("form native quad rejects a wrong-size pixel buffer without a native call") {
        val bridge = FakeQuadBridge()
        val native = NativeXrQuad(bridge)
        native.create(1024, 512)
        val wrong = native.acquireFilledImageWithPixels(ByteArray(10))
        val wrongRejected = !wrong.ok && bridge.acquireWithPixelsCalls == 0
        val right = native.acquireFilledImageWithPixels(ByteArray(1024 * 512 * 4))
        val rightCalled = right.ok && right.imageIndex == 1 &&
            bridge.acquireWithPixelsCalls == 1 &&
            bridge.lastPixelsSize == 1024 * 512 * 4
        val uncreatedBridge = FakeQuadBridge()
        val uncreated = NativeXrQuad(uncreatedBridge)
        val uncreatedCall = uncreated.acquireFilledImageWithPixels(ByteArray(1024 * 512 * 4))
        val uncreatedRejected = !uncreatedCall.ok && uncreatedBridge.acquireWithPixelsCalls == 0
        wrongRejected && rightCalled && uncreatedRejected
    }
    check("form frame loop delivers a panel click to the handler once") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val sampler = feedPointerSampler(
            goodSampleFacts(
                rightAimPosition = doubleArrayOf(0.2, 0.0, 0.0),
                rightTrigger = 1.0f,
            ),
            active = true,
        )
        val delivered = ArrayList<PanelClick>()
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, sampler,
            onPanelClick = { delivered.add(it) },
        )
        val result = loop.runOnce()
        val first = result == FrameLoopResult.RENDERED && delivered.size == 1 &&
            loop.panelClicksDelivered == 1 &&
            approx(delivered[0].u.toDouble(), (0.2 + 0.45) / 0.9, 1e-4) &&
            approx(delivered[0].v.toDouble(), 0.5, 1e-4)
        loop.runOnce()
        first && delivered.size == 1
    }
    check("form render at a small size keeps the border and the title") {
        val pixels = renderLoginFormPixels(LoginFormState(), 256, 128)
        formIs(formPx(pixels, 256, 0, 0), 45, 212, 191) &&
            formCount(pixels, 256, 0, 4, 256, 8, 235, 240, 245) > 0
    }

    // --- 39. M4 Touch input + thumbstick locomotion, step 5: the
    // VR keyboard (docs/M4-TOUCH-LOCOMOTION.md, step 5). The
    // pure-Kotlin keyboard model (layout + one-shot shift +
    // backspace + DONE) and its rasterizer share the panel
    // palette + font with the form; the layout is the single
    // source of truth for the pixels and the hit test.
    fun kbKey(c: Char) = VrKeyboardLayout.keys.first { it.char == c }
    fun kbKeyByLabel(label: String) = VrKeyboardLayout.keys.first { it.label == label }
    fun kbKeyCentre(key: VrKeyboardKey) =
        (key.rect.x + key.rect.w / 2f) to (key.rect.y + key.rect.h / 2f)
    fun kbValueBoxPx() = formRectPx(VrKeyboardLayout.valueBox, 1024, 512)
    check("keyboard layout rects are inside the panel and do not overlap") {
        val rects = VrKeyboardLayout.keys.map { it.rect } + VrKeyboardLayout.valueBox
        val inside = rects.all { r ->
            r.x >= 0f && r.y >= 0f && r.w > 0f && r.h > 0f &&
                r.x + r.w <= 1f && r.y + r.h <= 1f
        }
        var overlap = false
        for (i in rects.indices) {
            for (j in i + 1 until rects.size) {
                val a = rects[i]
                val b = rects[j]
                if (a.x < b.x + b.w && b.x < a.x + a.w &&
                    a.y < b.y + b.h && b.y < a.y + a.h
                ) overlap = true
            }
        }
        inside && !overlap
    }
    check("keyboard keyAt hits each key centre") {
        VrKeyboardLayout.keys.all { key ->
            val (u, v) = kbKeyCentre(key)
            VrKeyboardLayout.keyAt(u, v) == key
        }
    }
    check("keyboard keyAt misses the gaps, the title, the value box, and the edges") {
        VrKeyboardLayout.keyAt(0.5f, 0.05f) == null &&
            VrKeyboardLayout.keyAt(0.5f, 0.15f) == null &&
            VrKeyboardLayout.keyAt(0.5f, 0.371f) == null &&
            VrKeyboardLayout.keyAt(0.5f, 0.23f) == null &&
            VrKeyboardLayout.keyAt(0.5f, 0.96f) == null &&
            VrKeyboardLayout.keyAt(0.01f, 0.01f) == null &&
            VrKeyboardLayout.keyAt(-0.1f, 0.5f) == null &&
            VrKeyboardLayout.keyAt(1.2f, 0.5f) == null &&
            VrKeyboardLayout.keyAt(Float.NaN, 0.5f) == null
    }
    check("keyboard rows are in order, digits above letters above the bottom row") {
        val digit = kbKey('1').rect
        val letter = kbKey('q').rect
        val bottom = kbKeyByLabel("SPACE").rect
        digit.y < letter.y && letter.y < bottom.y &&
            kbKey('a').rect.y > letter.y && kbKey('z').rect.y > kbKey('a').rect.y
    }
    check("keyboard shift is one-shot: the next letter capitalises, then shift clears") {
        val kb = VrKeyboard()
        kb.press(kbKeyByLabel("SHIFT"))
        val armed = kb.shift
        val first = kb.press(kbKey('a'))
        val cleared = !kb.shift
        val second = kb.press(kbKey('b'))
        armed && first == VrKeyboardEdit.Char('A') &&
            cleared && second == VrKeyboardEdit.Char('b')
    }
    check("keyboard shift does not change digits or symbols") {
        val kb = VrKeyboard()
        kb.press(kbKeyByLabel("SHIFT"))
        kb.press(kbKey('1')) == VrKeyboardEdit.Char('1') && kb.shift &&
            kb.press(kbKey('.')) == VrKeyboardEdit.Char('.') && kb.shift
    }
    check("keyboard shift toggles off on a second press, and space and backspace do not clear it") {
        val kb = VrKeyboard()
        kb.press(kbKeyByLabel("SHIFT"))
        kb.press(kbKeyByLabel("SHIFT"))
        val off = !kb.shift
        kb.press(kbKeyByLabel("SHIFT"))
        kb.press(kbKeyByLabel("SPACE"))
        val spaceKept = kb.shift
        kb.press(kbKeyByLabel("DEL"))
        val backspaceKept = kb.shift
        off && spaceKept && backspaceKept
    }
    check("keyboard backspace removes the last character and is empty on an empty field") {
        applyKeyboardEdit("abc", VrKeyboardEdit.Backspace) == "ab" &&
            applyKeyboardEdit("", VrKeyboardEdit.Backspace) == ""
    }
    check("keyboard DONE returns the Done edit and applies no text change") {
        val kb = VrKeyboard()
        kb.press(kbKeyByLabel("DONE")) == VrKeyboardEdit.Done &&
            applyKeyboardEdit("abc", VrKeyboardEdit.Done) == null
    }
    check("keyboard char edits append at the end") {
        applyKeyboardEdit("jo", VrKeyboardEdit.Char('e')) == "joe" &&
            applyKeyboardEdit("", VrKeyboardEdit.Char('a')) == "a"
    }
    check("keyboard press on a char key with no character is no edit") {
        val kb = VrKeyboard()
        val bad = VrKeyboardKey(
            VrKeyboardKeyKind.CHAR, "?", null, PanelRect(0f, 0f, 0.1f, 0.1f),
        )
        kb.press(bad) == null
    }
    check("keyboard valueOf reads each text field and nothing for the rest") {
        val snapshot = LoginFormState(
            username = "joe", password = "secret", grid = "agni",
            start = "last", mfa = "123456",
        )
        snapshot.valueOf(LoginFormField.USERNAME) == "joe" &&
            snapshot.valueOf(LoginFormField.PASSWORD) == "secret" &&
            snapshot.valueOf(LoginFormField.GRID) == "agni" &&
            snapshot.valueOf(LoginFormField.START) == "last" &&
            snapshot.valueOf(LoginFormField.MFA) == "123456" &&
            snapshot.valueOf(LoginFormField.LOGIN) == "" &&
            snapshot.valueOf(LoginFormField.TOS) == ""
    }
    check("keyboard render returns width*height*4 RGBA bytes at any size") {
        renderKeyboardPixels(VrKeyboardState(LoginFormField.USERNAME), 1024, 512).size ==
            1024 * 512 * 4 &&
            renderKeyboardPixels(VrKeyboardState(LoginFormField.USERNAME), 256, 128).size ==
            256 * 128 * 4
    }
    check("keyboard render corner is the accent border and the gradient matches the placeholder") {
        val pixels = renderKeyboardPixels(VrKeyboardState(LoginFormField.USERNAME), 1024, 512)
        formIs(formPx(pixels, 1024, 0, 0), 45, 212, 191) &&
            formIs(formPx(pixels, 1024, 1023, 511), 45, 212, 191) &&
            run {
                val top = formPx(pixels, 1024, 100, 5)
                top[0] in 25..26 && top[1] in 33..34 && top[2] in 50..51 && top[3] == 255
            } &&
            run {
                val bottom = formPx(pixels, 1024, 100, 506)
                bottom[0] in 13..14 && bottom[1] in 17..18 &&
                    bottom[2] in 23..24 && bottom[3] == 255
            }
    }
    check("keyboard title draws TYPE USERNAME centred") {
        val pixels = renderKeyboardPixels(VrKeyboardState(LoginFormField.USERNAME), 1024, 512)
        formCount(pixels, 1024, 0, 19, 1024, 28, 235, 240, 245) > 0
    }
    check("keyboard value line draws the username text") {
        val pixels = renderKeyboardPixels(
            VrKeyboardState(LoginFormField.USERNAME, "joe"), 1024, 512,
        )
        val (x, y, w, h) = kbValueBoxPx()
        formCount(pixels, 1024, x, y, w, h, 235, 240, 245) > 0
    }
    check("keyboard password value draws squares, never glyphs") {
        val pixels = renderKeyboardPixels(
            VrKeyboardState(LoginFormField.PASSWORD, "ab", cursor = 2), 1024, 512,
        )
        val (x, y, w, h) = kbValueBoxPx()
        // Two filled 6x6 squares (value scale 3) + the caret at
        // the end (3 wide x 21 tall, no overlap with the squares)
        // — and nothing else in the value colour inside the box.
        formCount(pixels, 1024, x, y, w, h, 235, 240, 245) == 72 + 63
    }
    check("keyboard hover lightens the hovered key") {
        val q = kbKey('q')
        val (u, v) = kbKeyCentre(q)
        val hovered = renderKeyboardPixels(
            VrKeyboardState(
                LoginFormField.USERNAME, hover = LoginFormHover(u, v),
            ), 1024, 512,
        )
        val plain = renderKeyboardPixels(
            VrKeyboardState(LoginFormField.USERNAME), 1024, 512,
        )
        val x0 = (q.rect.x * 1024).toInt()
        val y0 = (q.rect.y * 512).toInt()
        formIs(formPx(hovered, 1024, x0 + 3, y0 + 3), 44, 58, 84) &&
            formIs(formPx(plain, 1024, x0 + 3, y0 + 3), 30, 41, 59)
    }
    check("keyboard armed SHIFT key wears the teal fill, disarmed it does not") {
        val shiftKey = kbKeyByLabel("SHIFT")
        val x0 = (shiftKey.rect.x * 1024).toInt()
        val y0 = (shiftKey.rect.y * 512).toInt()
        val armed = renderKeyboardPixels(
            VrKeyboardState(LoginFormField.USERNAME, shift = true), 1024, 512,
        )
        val plain = renderKeyboardPixels(
            VrKeyboardState(LoginFormField.USERNAME), 1024, 512,
        )
        formIs(formPx(armed, 1024, x0 + 3, y0 + 3), 45, 212, 191) &&
            formIs(formPx(plain, 1024, x0 + 3, y0 + 3), 30, 41, 59)
    }
    check("keyboard DONE key wears the teal fill and SPACE is wide") {
        val pixels = renderKeyboardPixels(VrKeyboardState(LoginFormField.USERNAME), 1024, 512)
        val done = kbKeyByLabel("DONE")
        val space = kbKeyByLabel("SPACE")
        val x0 = (done.rect.x * 1024).toInt()
        val y0 = (done.rect.y * 512).toInt()
        formIs(formPx(pixels, 1024, x0 + 3, y0 + 3), 45, 212, 191) &&
            space.rect.w > 3f * kbKey('q').rect.w
    }
    check("keyboard render at a small size keeps the border and the title") {
        val pixels = renderKeyboardPixels(VrKeyboardState(LoginFormField.USERNAME), 256, 128)
        formIs(formPx(pixels, 256, 0, 0), 45, 212, 191) &&
            formCount(pixels, 256, 0, 4, 256, 8, 235, 240, 245) > 0
    }

    // --- 40. M5 face-tracking evaluation, part 1: the attach probe
    // (XR_FB_face_tracking2 enablement + visual support flag +
    // three-state capability) + the core 70-weight model
    // (docs/M5-FACE-TRACKING.md).
    fun faceFacts(
        faceEnabled: Boolean?, faceSupported: Boolean?,
    ) = XrSessionAttachFacts(
        XrSessionAttachKind.ATTACHED, "Meta XR", "Quest Pro", "", null, null, "PRIMARY_STEREO",
        faceTrackingEnabled = faceEnabled, faceTrackingSupported = faceSupported,
    )
    fun allLiveFaceFacts() = XrSessionAttachFacts(
        XrSessionAttachKind.ATTACHED, "Meta XR", "Quest Pro", "", null, null, "PRIMARY_STEREO",
        eyeGazeEnabled = true, handTrackingEnabled = true, bodyTrackingEnabled = true,
        eyeGazeSupported = true, handTrackingSupported = true, bodyTrackingSupported = true,
        faceTrackingEnabled = true, faceTrackingSupported = true,
    )
    val allFaceGranted = CapturePermissions(true, true, true, true)
    fun faceRaw(vararg set: Pair<FaceExpression, Float>): FloatArray {
        val raw = FloatArray(FaceExpression.COUNT)
        for ((expr, v) in set) raw[expr.index] = v
        return raw
    }
    check("face hardware is Quest Pro only") {
        hasFaceTrackingHardware("Quest Pro") && hasFaceTrackingHardware("quest pro") &&
            !hasFaceTrackingHardware("Quest 3") && !hasFaceTrackingHardware("Quest 3S") &&
            !hasFaceTrackingHardware("Quest 2") && !hasFaceTrackingHardware("Unknown Headset") &&
            !hasFaceTrackingHardware("")
    }
    check("face extension and permission are the Meta names") {
        FACE_TRACKING_EXTENSION == "XR_FB_face_tracking2" &&
            FACE_TRACKING_EXTENSION != "XR_FB_face_tracking" &&
            FACE_TRACKING_PERMISSION == "com.oculus.permission.FACE_TRACKING"
    }
    check("face resolve: Quest Pro with everything live is PRESENT") {
        val caps = resolveTrackingCapabilities("Quest Pro", allLiveFaceFacts(), allFaceGranted)
        caps.faceTracking == CapabilityState.PRESENT &&
            caps.eyeTracking == CapabilityState.PRESENT &&
            caps.handTracking == CapabilityState.PRESENT &&
            caps.bodyTracking == CapabilityState.PRESENT
    }
    check("face resolve: Quest 3 has no face cameras") {
        val caps = resolveTrackingCapabilities("Quest 3", allLiveFaceFacts(), allFaceGranted)
        caps.faceTracking == CapabilityState.ABSENT &&
            caps.handTracking == CapabilityState.PRESENT
    }
    check("face resolve: refused face permission is its own state") {
        val caps = resolveTrackingCapabilities(
            "Quest Pro", allLiveFaceFacts(),
            CapturePermissions(
                eyeTracking = true, handTracking = true,
                bodyTracking = true, faceTracking = false,
            ),
        )
        caps.faceTracking == CapabilityState.PERMISSION_DENIED &&
            caps.eyeTracking == CapabilityState.PRESENT
    }
    check("face resolve: extension not enumerated is absent") {
        val caps = resolveTrackingCapabilities("Quest Pro", faceFacts(false, false), allFaceGranted)
        caps.faceTracking == CapabilityState.ABSENT
    }
    check("face resolve: enabled but visually unsupported is absent") {
        val caps = resolveTrackingCapabilities("Quest Pro", faceFacts(true, false), allFaceGranted)
        caps.faceTracking == CapabilityState.ABSENT
    }
    check("face resolve: no face facts is unknown-absent") {
        val caps = resolveTrackingCapabilities(
            "Quest Pro",
            XrSessionAttachFacts(
                XrSessionAttachKind.ATTACHED, "Meta XR", "Quest Pro", "", null, null, "PRIMARY_STEREO",
            ),
            allFaceGranted,
        )
        caps.faceTracking == CapabilityState.ABSENT
    }
    check("face expressions: 70 entries in SDK order") {
        FaceExpression.COUNT == 70 && FaceExpression.entries.size == 70 &&
            FaceExpression.BROW_LOWERER_L.index == 0 &&
            FaceExpression.EYES_LOOK_LEFT_L.index == 16 &&
            FaceExpression.JAW_DROP.index == 24 &&
            FaceExpression.TONGUE_RETREAT.index == 69 &&
            FaceExpression.byIndex(0) == FaceExpression.BROW_LOWERER_L &&
            FaceExpression.byIndex(69) == FaceExpression.TONGUE_RETREAT &&
            FaceExpression.byIndex(70) == null && FaceExpression.byIndex(-1) == null
    }
    check("face weights: wrong size is null, right size clamps") {
        FaceWeights.fromRaw(FloatArray(63), true, FaceDataSource.VISUAL) == null &&
            FaceWeights.fromRaw(FloatArray(71), true, FaceDataSource.VISUAL) == null &&
            run {
                val w = FaceWeights.fromRaw(
                    faceRaw(
                        FaceExpression.JAW_DROP to 1.5f,
                        FaceExpression.LIP_CORNER_PULLER_L to -0.5f,
                    ),
                    true, FaceDataSource.VISUAL,
                )
                w != null && w.weight(FaceExpression.JAW_DROP) == 1f &&
                    w.weight(FaceExpression.LIP_CORNER_PULLER_L) == 0f &&
                    w.provenance == Provenance.TRACKED && w.isValid
            }
    }
    check("face weights: invalid frame carries DEFAULT provenance") {
        val w = FaceWeights.fromRaw(FloatArray(FaceExpression.COUNT), false, FaceDataSource.VISUAL)
        w != null && !w.isValid && w.provenance == Provenance.DEFAULT
    }
    check("face weights: neutral is all zeros, DEFAULT provenance") {
        FaceWeights.NEUTRAL.weights.all { it == 0f } &&
            FaceWeights.NEUTRAL.provenance == Provenance.DEFAULT &&
            FaceWeights.NEUTRAL.expressionState().let {
                it.browRaise == 0f && it.browLower == 0f && it.eyesClosed == 0f &&
                    it.jawDrop == 0f && it.smile == 0f && it.lipPucker == 0f &&
                    it.cheekPuff == 0f && it.tongueOut == 0f
            }
    }
    check("face channels: smile, jaw and blink come from the right weights") {
        val w = FaceWeights.fromRaw(
            faceRaw(
                FaceExpression.LIP_CORNER_PULLER_L to 0.8f,
                FaceExpression.LIP_CORNER_PULLER_R to 0.6f,
                FaceExpression.JAW_DROP to 0.5f,
                FaceExpression.EYES_CLOSED_L to 1f,
                FaceExpression.EYES_CLOSED_R to 0f,
            ),
            true, FaceDataSource.VISUAL,
        )!!
        val s = w.expressionState()
        // Float32 means: (0.8f + 0.6f) / 2 is 0.70000005, not 0.7f —
        // the mean is right, exact equality is the wrong assertion.
        approx(s.smile.toDouble(), 0.7, 1e-6) && s.jawDrop == 0.5f &&
            s.eyesClosed == 0.5f && s.browRaise == 0f && s.tongueOut == 0f
    }
    check("face channels: eye-look weights move no channel — they are not gaze") {
        val w = FaceWeights.fromRaw(
            faceRaw(
                FaceExpression.EYES_LOOK_LEFT_L to 1f,
                FaceExpression.EYES_LOOK_RIGHT_R to 1f,
                FaceExpression.EYES_LOOK_UP_L to 1f,
                FaceExpression.EYES_LOOK_DOWN_R to 1f,
            ),
            true, FaceDataSource.VISUAL,
        )!!
        w.expressionState().let {
            it.browRaise == 0f && it.browLower == 0f && it.eyesClosed == 0f &&
                it.jawDrop == 0f && it.smile == 0f && it.lipPucker == 0f &&
                it.cheekPuff == 0f && it.tongueOut == 0f
        }
    }
    check("face channels: brow raise averages inner and outer raisers") {
        val w = FaceWeights.fromRaw(
            faceRaw(
                FaceExpression.INNER_BROW_RAISER_L to 1f,
                FaceExpression.INNER_BROW_RAISER_R to 1f,
                FaceExpression.OUTER_BROW_RAISER_L to 0f,
                FaceExpression.OUTER_BROW_RAISER_R to 0f,
            ),
            true, FaceDataSource.VISUAL,
        )!!
        w.expressionState().browRaise == 0.5f
    }
    check("face smoothing: blends toward the new frame and caps provenance") {
        val prev = FaceWeights.fromRaw(faceRaw(FaceExpression.JAW_DROP to 0f), true, FaceDataSource.VISUAL)!!
        val cur = FaceWeights.fromRaw(faceRaw(FaceExpression.JAW_DROP to 1f), true, FaceDataSource.VISUAL)!!
        val smoothed = cur.smoothedFrom(prev, 0.5f)
        smoothed.weight(FaceExpression.JAW_DROP) == 0.5f &&
            smoothed.provenance == Provenance.TRACKED &&
            cur.smoothedFrom(FaceWeights.NEUTRAL, 0.5f).provenance == Provenance.DEFAULT
    }
    check("face smoothing: a source change does not blend") {
        val visual = FaceWeights.fromRaw(faceRaw(FaceExpression.JAW_DROP to 0f), true, FaceDataSource.VISUAL)!!
        val audio = FaceWeights.fromRaw(faceRaw(FaceExpression.JAW_DROP to 1f), true, FaceDataSource.AUDIO)!!
        val blended = audio.smoothedFrom(visual, 0.5f)
        blended.weight(FaceExpression.JAW_DROP) == 1f && blended.dataSource == FaceDataSource.AUDIO
    }
    check("face audio source is labelled, never mistaken for visual") {
        val w = FaceWeights.fromRaw(FloatArray(FaceExpression.COUNT), true, FaceDataSource.AUDIO)
        w != null && w.dataSource == FaceDataSource.AUDIO && w.dataSource != FaceDataSource.VISUAL
    }
    check("quest session attach resolves the face capability") {
        val bridge = FakeSessionBridge(allLiveFaceFacts())
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest Pro", "Meta", runtime, true, true) },
            NativeXrSession(bridge),
            capturePermissions = { allFaceGranted },
        )
        session.probeRuntime()
        session.attachNativeSession().kind == XrSessionAttachKind.ATTACHED &&
            session.captureCapabilities.faceTracking == CapabilityState.PRESENT &&
            run {
                session.beginSession()
                session.endSession()
                session.reset()
                session.captureCapabilities == TrackingCapabilities.NONE
            }
    }

    // --- 41. M5 face-tracking evaluation, part 2: per-frame face
    // sampling (docs/M5-FACE-SAMPLING.md) — the visual-only
    // XR_FB_face_tracker2FB read once per frame, the 78-field JNI
    // wire, the FaceSampler smoothing + invalid-drop + audio
    // refusal, and the session + frame-loop wiring.
    fun faceSamplerWith(vararg set: Pair<FaceExpression, Float>): FaceSampler {
        val bridge = FakeFaceBridge(sampleFacts = goodFaceFacts(set = set.toMap()))
        val native = NativeXrFace(bridge)
        native.create()
        return FaceSampler(native)
    }
    check("face wire: 78 fields by the documented arithmetic") {
        FACE_WIRE_FIELD_COUNT == 4 + 1 + 1 + FaceExpression.COUNT + 2
    }
    check("face wire: a good wire round-trips") {
        val facts = parseNativeFaceSample(
            goodFaceWire(FaceExpression.JAW_DROP to 0.5f, FaceExpression.LIP_CORNER_PULLER_L to 0.8f),
        )
        facts.kind == XrFaceKind.OK && facts.timestampNs == 123456789L && facts.valid &&
            facts.dataSource == FaceDataSource.VISUAL &&
            facts.weights[FaceExpression.JAW_DROP.index] == 0.5f &&
            facts.weights[FaceExpression.LIP_CORNER_PULLER_L.index] == 0.8f &&
            facts.weights[FaceExpression.TONGUE_RETREAT.index] == 0f &&
            facts.confidences[0] == 0.9f && facts.confidences[1] == 0.8f
    }
    check("face wire: a failure array degrades to error facts, never a fake face") {
        val facts = parseNativeFaceSample(arrayOf("ERROR", "sync failed", "", "0"))
        facts.kind == XrFaceKind.ERROR && facts.timestampNs == 0L && !facts.valid &&
            facts.weights.all { it == 0f }
    }
    check("face wire: a short array is malformed") {
        parseNativeFaceSample(arrayOf("OK", "", "", "1", "1")).kind == XrFaceKind.ERROR
    }
    check("face wire: a garbage weight is malformed") {
        val wire = goodFaceWire().copyOf()
        wire[6 + FaceExpression.JAW_DROP.index] = "not-a-number"
        parseNativeFaceSample(wire).kind == XrFaceKind.ERROR
    }
    check("face wire: an unknown data source is malformed") {
        val wire = goodFaceWire().copyOf()
        wire[5] = "SMELL"
        parseNativeFaceSample(wire).kind == XrFaceKind.ERROR
    }
    check("face wire: an unknown kind is malformed") {
        val wire = goodFaceWire().copyOf()
        wire[0] = "MAYBE"
        parseNativeFaceSample(wire).kind == XrFaceKind.ERROR
    }
    check("face create wire: a created tracker round-trips") {
        val facts = parseNativeFaceCreate(arrayOf("OK", "", "", "1", "1"))
        facts.kind == XrFaceKind.OK && facts.faceEnabled == true &&
            facts.faceCreated == true && facts.dataSource == "visual"
    }
    check("face create wire: not-enabled degrades to not-attempted, never a partial answer") {
        val facts = parseNativeFaceCreate(arrayOf("OK", "Face tracking was not enabled at attach", "", "0", ""))
        facts.kind == XrFaceKind.OK && facts.faceEnabled == false &&
            facts.faceCreated == null && facts.dataSource == null
    }
    check("face create wire: a wrong length is malformed") {
        parseNativeFaceCreate(arrayOf("OK", "", "")).kind == XrFaceKind.ERROR
    }
    check("face sampler: a valid frame returns the weights, smoothed from neutral on the first frame") {
        val sampler = faceSamplerWith(FaceExpression.JAW_DROP to 1f)
        val frame = sampler.sampleFrame(1_000_000L)
        frame != null && frame.weights.weight(FaceExpression.JAW_DROP) == 1f &&
            frame.confidences[0] == 0.9f && sampler.samplesOk == 1 &&
            sampler.lastFace == frame && frame.sampledAtNs == 1_000_000L
    }
    check("face sampler: smoothing blends toward the new frame") {
        val bridge = FakeFaceBridge()
        val native = NativeXrFace(bridge)
        native.create()
        val sampler = FaceSampler(native, smoothingAlpha = 0.5f)
        bridge.sampleFacts = goodFaceFacts(set = mapOf(FaceExpression.JAW_DROP to 0f))
        sampler.sampleFrame(1_000_000L)
        bridge.sampleFacts = goodFaceFacts(set = mapOf(FaceExpression.JAW_DROP to 1f))
        val frame = sampler.sampleFrame(1_013_888L)
        frame != null && frame.weights.weight(FaceExpression.JAW_DROP) == 0.5f &&
            frame.weights.provenance == Provenance.TRACKED
    }
    check("face sampler: an invalid frame is dropped and the previous face stands") {
        val bridge = FakeFaceBridge()
        val native = NativeXrFace(bridge)
        native.create()
        val sampler = FaceSampler(native)
        bridge.sampleFacts = goodFaceFacts(set = mapOf(FaceExpression.JAW_DROP to 1f))
        val first = sampler.sampleFrame(1_000_000L)
        bridge.sampleFacts = goodFaceFacts(valid = false)
        val second = sampler.sampleFrame(1_013_888L)
        first != null && second == null && sampler.samplesOk == 1 &&
            sampler.samplesFailed == 1 && sampler.lastFace == first &&
            sampler.lastFailure == "face sample invalid this frame"
    }
    check("face sampler: audio data is refused, never blended into a visual face") {
        val bridge = FakeFaceBridge()
        val native = NativeXrFace(bridge)
        native.create()
        val sampler = FaceSampler(native)
        bridge.sampleFacts = goodFaceFacts(set = mapOf(FaceExpression.JAW_DROP to 0f))
        val first = sampler.sampleFrame(1_000_000L)
        bridge.sampleFacts = goodFaceFacts(
            set = mapOf(FaceExpression.JAW_DROP to 1f),
            dataSource = FaceDataSource.AUDIO,
        )
        val second = sampler.sampleFrame(1_013_888L)
        first != null && second == null && sampler.samplesOk == 1 &&
            sampler.samplesFailed == 1 && sampler.lastFace == first &&
            sampler.lastFailure == "face sample refused: audio data source"
    }
    check("face sampler: a sample before create is guarded in Kotlin — zero native calls") {
        val bridge = FakeFaceBridge()
        val native = NativeXrFace(bridge)
        val sampler = FaceSampler(native)
        val frame = sampler.sampleFrame(1_000_000L)
        frame == null && bridge.sampleCalls == 0 && sampler.samplesFailed == 1 &&
            sampler.lastFailure == "face sample failed: Face tracker is not created — create it first"
    }
    check("face tracker: a second create is rejected in Kotlin — one native call") {
        val bridge = FakeFaceBridge()
        val native = NativeXrFace(bridge)
        val first = native.create()
        val second = native.create()
        first.kind == XrFaceKind.OK && second.kind == XrFaceKind.ERROR &&
            bridge.createCalls == 1 && native.created
    }
    check("face sampler: reset clears the face, the counters stand") {
        val sampler = faceSamplerWith(FaceExpression.JAW_DROP to 1f)
        sampler.sampleFrame(1_000_000L)
        sampler.reset()
        sampler.lastFace == null && sampler.samplesOk == 1 && sampler.samplesFailed == 0
    }
    check("quest session createFaceTracker requires SESSION_RUNNING") {
        val bridge = FakeSessionBridge(allLiveFaceFacts())
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest Pro", "Meta", runtime, true, true) },
            NativeXrSession(bridge),
            nativeFace = NativeXrFace(FakeFaceBridge()),
            capturePermissions = { allFaceGranted },
        )
        session.probeRuntime()
        session.attachNativeSession()
        try {
            session.createFaceTracker()
            false
        } catch (e: IllegalStateException) {
            true
        }
    }
    check("quest session createFaceTracker creates and endSession destroys it") {
        val bridge = FakeSessionBridge(allLiveFaceFacts())
        val faceBridge = FakeFaceBridge()
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest Pro", "Meta", runtime, true, true) },
            NativeXrSession(bridge),
            nativeFace = NativeXrFace(faceBridge),
            capturePermissions = { allFaceGranted },
        )
        session.probeRuntime()
        session.attachNativeSession()
        session.beginSession()
        val facts = session.createFaceTracker()
        facts.kind == XrFaceKind.OK && facts.faceCreated == true &&
            session.faceTrackerCreated && run {
                session.endSession()
                faceBridge.destroyCalls == 1 && !session.faceTrackerCreated
            }
    }
    check("quest session createFaceTracker with no native face wired is loader-missing") {
        val bridge = FakeSessionBridge(allLiveFaceFacts())
        val session = QuestVrSession(
            XrRuntimeProbe { XrProbeResult.Present("Meta XR") },
            QuestProbe { runtime -> buildReport("Quest Pro", "Meta", runtime, true, true) },
            NativeXrSession(bridge),
            capturePermissions = { allFaceGranted },
        )
        session.probeRuntime()
        session.attachNativeSession()
        session.beginSession()
        val facts = session.createFaceTracker()
        facts.kind == XrFaceKind.LOADER_MISSING && facts.faceCreated == null &&
            session.lastFaceTracker == facts && run {
                session.endSession()
                session.reset()
                session.lastFaceTracker == null && session.lastFaceTrackerDestroy == null
            }
    }
    check("frame loop with a face sampler samples the face and mirrors it") {
        val faceBridge = FakeFaceBridge()
        val nativeFace = NativeXrFace(faceBridge)
        nativeFace.create()
        val faceSampler = FaceSampler(nativeFace)
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, null, faceSampler,
        )
        val result = loop.runOnce()
        result == FrameLoopResult.RENDERED && loop.framesFaceSampled == 1 &&
            loop.framesFaceSampleFailed == 0 && loop.lastFace != null &&
            faceBridge.sampleCalls == 1
    }
    check("frame loop with a failing face sampler renders on from the previous face") {
        val faceBridge = FakeFaceBridge(
            sampleFacts = goodFaceFacts().copy(kind = XrFaceKind.ERROR, reason = "get failed"),
        )
        val nativeFace = NativeXrFace(faceBridge)
        nativeFace.create()
        val faceSampler = FaceSampler(nativeFace)
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, null, faceSampler,
        )
        val result = loop.runOnce()
        result == FrameLoopResult.RENDERED && loop.framesFaceSampled == 0 &&
            loop.framesFaceSampleFailed == 1 && loop.lastFace == null
    }

    // --- 42. M5 face-tracking evaluation, part 3: the avatar face
    // drive (docs/M5-FACE-DRIVE.md) — the smoothed face frame
    // becomes Bento facial bones in the driven pose (blink joining
    // the eye-bone drive), confidence-gated per region, refused
    // for invalid / audio / DEFAULT frames, and the frame loop
    // drives it the same frame it was sampled.
    fun faceWeightsOf(vararg set: Pair<FaceExpression, Float>): FaceWeights {
        val raw = FloatArray(FaceExpression.COUNT)
        for ((e, v) in set) raw[e.index] = v
        return FaceWeights.fromRaw(raw, true, FaceDataSource.VISUAL)!!
    }
    fun faceFrameOf(
        vararg set: Pair<FaceExpression, Float>,
        lower: Float = 0.9f,
        upper: Float = 0.8f,
    ): FaceFrame =
        FaceFrame(faceWeightsOf(*set), floatArrayOf(lower, upper), 1_000_000L)
    check("face drive: a neutral tracked face drives no bones") {
        FaceDrive.driveFace(faceWeightsOf(), floatArrayOf(1f, 1f)).isEmpty()
    }
    check("face drive: jaw drop pitches the jaw down 25 degrees") {
        val bones = FaceDrive.driveFace(
            faceWeightsOf(FaceExpression.JAW_DROP to 1f), floatArrayOf(1f, 1f),
        )
        bones.size == 1 && approx(
            pitchOf(bones["mFaceJaw"]!!.rotation).toDouble(),
            (-25.0 * PI / 180.0), 1e-3,
        ) && bones["mFaceJaw"]!!.provenance == Provenance.TRACKED
    }
    check("face drive: a blink closes the upper lids 18 degrees and lifts the lower lids 8") {
        val bones = FaceDrive.driveFace(
            faceWeightsOf(FaceExpression.EYES_CLOSED_L to 1f, FaceExpression.EYES_CLOSED_R to 1f),
            floatArrayOf(1f, 1f),
        )
        approx(pitchOf(bones["mFaceEyeLidUpperLeft"]!!.rotation).toDouble(), (-18.0 * PI / 180.0), 1e-3) &&
            approx(pitchOf(bones["mFaceEyeLidUpperRight"]!!.rotation).toDouble(), (-18.0 * PI / 180.0), 1e-3) &&
            approx(pitchOf(bones["mFaceEyeLidLowerLeft"]!!.rotation).toDouble(), (8.0 * PI / 180.0), 1e-3) &&
            approx(pitchOf(bones["mFaceEyeLidLowerRight"]!!.rotation).toDouble(), (8.0 * PI / 180.0), 1e-3)
    }
    check("face drive: a smile rolls the lip corners up and out, opposite sides") {
        val bones = FaceDrive.driveFace(
            faceWeightsOf(
                FaceExpression.LIP_CORNER_PULLER_L to 1f,
                FaceExpression.LIP_CORNER_PULLER_R to 1f,
            ),
            floatArrayOf(1f, 1f),
        )
        val left = bones["mFaceLipCornerLeft"]!!.rotation
        val right = bones["mFaceLipCornerRight"]!!.rotation
        approx(left.x.toDouble(), kotlin.math.sin(7.5 * PI / 180.0), 1e-4) &&
            approx(right.x.toDouble(), -kotlin.math.sin(7.5 * PI / 180.0), 1e-4) &&
            left.y == 0f && left.z == 0f && right.y == 0f && right.z == 0f
    }
    check("face drive: a brow raise pitches the inner brow up 12 degrees") {
        // The brow-raise channel is the mean of the inner + outer
        // raisers (section 40) — all four at 1 make the channel 1.
        val bones = FaceDrive.driveFace(
            faceWeightsOf(
                FaceExpression.INNER_BROW_RAISER_L to 1f,
                FaceExpression.INNER_BROW_RAISER_R to 1f,
                FaceExpression.OUTER_BROW_RAISER_L to 1f,
                FaceExpression.OUTER_BROW_RAISER_R to 1f,
            ),
            floatArrayOf(1f, 1f),
        )
        approx(pitchOf(bones["mFaceEyebrowInnerLeft"]!!.rotation).toDouble(), (12.0 * PI / 180.0), 1e-3) &&
            approx(pitchOf(bones["mFaceEyebrowInnerRight"]!!.rotation).toDouble(), (12.0 * PI / 180.0), 1e-3)
    }
    check("face drive: a brow lower pitches the inner brow down 8 degrees") {
        val bones = FaceDrive.driveFace(
            faceWeightsOf(FaceExpression.BROW_LOWERER_L to 1f, FaceExpression.BROW_LOWERER_R to 1f),
            floatArrayOf(1f, 1f),
        )
        approx(pitchOf(bones["mFaceEyebrowInnerLeft"]!!.rotation).toDouble(), (-8.0 * PI / 180.0), 1e-3)
    }
    check("face drive: jaw sideways left yaws the jaw 10 degrees") {
        val bones = FaceDrive.driveFace(
            faceWeightsOf(FaceExpression.JAW_SIDEWAYS_LEFT to 1f), floatArrayOf(1f, 1f),
        )
        approx(yawOf(bones["mFaceJaw"]!!.rotation).toDouble(), (10.0 * PI / 180.0), 1e-3)
    }
    check("face drive: tongue out pitches the tongue down") {
        val bones = FaceDrive.driveFace(
            faceWeightsOf(FaceExpression.TONGUE_OUT to 1f), floatArrayOf(1f, 1f),
        )
        approx(pitchOf(bones["mFaceTongueBase"]!!.rotation).toDouble(), (-15.0 * PI / 180.0), 1e-3) &&
            approx(pitchOf(bones["mFaceTongueTip"]!!.rotation).toDouble(), (-10.0 * PI / 180.0), 1e-3)
    }
    check("face drive: the eye-look weights move no bone") {
        val bones = FaceDrive.driveFace(
            faceWeightsOf(
                FaceExpression.EYES_LOOK_LEFT_L to 1f, FaceExpression.EYES_LOOK_LEFT_R to 1f,
                FaceExpression.EYES_LOOK_UP_L to 1f, FaceExpression.EYES_LOOK_UP_R to 1f,
            ),
            floatArrayOf(1f, 1f),
        )
        bones.isEmpty()
    }
    check("face drive: upper confidence zero leaves the brows and lids undriven") {
        val bones = FaceDrive.driveFace(
            faceWeightsOf(
                FaceExpression.INNER_BROW_RAISER_L to 1f,
                FaceExpression.EYES_CLOSED_L to 1f,
                FaceExpression.JAW_DROP to 1f,
            ),
            floatArrayOf(1f, 0f),
        )
        bones["mFaceEyebrowInnerLeft"] == null && bones["mFaceEyeLidUpperLeft"] == null &&
            bones["mFaceJaw"] != null
    }
    check("face drive: lower confidence zero leaves the jaw and lips undriven") {
        val bones = FaceDrive.driveFace(
            faceWeightsOf(
                FaceExpression.INNER_BROW_RAISER_L to 1f,
                FaceExpression.JAW_DROP to 1f,
                FaceExpression.LIP_CORNER_PULLER_L to 1f,
            ),
            floatArrayOf(0f, 1f),
        )
        bones["mFaceJaw"] == null && bones["mFaceLipCornerLeft"] == null &&
            bones["mFaceEyebrowInnerLeft"] != null
    }
    check("face drive: half confidence halves the jaw angle") {
        val bones = FaceDrive.driveFace(
            faceWeightsOf(FaceExpression.JAW_DROP to 1f), floatArrayOf(0.5f, 1f),
        )
        approx(pitchOf(bones["mFaceJaw"]!!.rotation).toDouble(), (-12.5 * PI / 180.0), 1e-3)
    }
    check("face drive: an invalid frame drives nothing") {
        val raw = FloatArray(FaceExpression.COUNT)
        raw[FaceExpression.JAW_DROP.index] = 1f
        val weights = FaceWeights.fromRaw(raw, false, FaceDataSource.VISUAL)!!
        FaceDrive.driveFace(weights, floatArrayOf(1f, 1f)).isEmpty()
    }
    check("face drive: a DEFAULT-provenance frame drives nothing") {
        val raw = FloatArray(FaceExpression.COUNT)
        raw[FaceExpression.JAW_DROP.index] = 1f
        val weights = FaceWeights(raw, true, FaceDataSource.VISUAL, Provenance.DEFAULT)
        FaceDrive.driveFace(weights, floatArrayOf(1f, 1f)).isEmpty()
    }
    check("face drive: audio-sourced weights drive nothing") {
        val raw = FloatArray(FaceExpression.COUNT)
        raw[FaceExpression.JAW_DROP.index] = 1f
        val weights = FaceWeights.fromRaw(raw, true, FaceDataSource.AUDIO)!!
        FaceDrive.driveFace(weights, floatArrayOf(1f, 1f)).isEmpty()
    }
    check("face drive: a short confidences array gates its region to zero") {
        val withLowerOnly = FaceDrive.driveFace(
            faceWeightsOf(
                FaceExpression.INNER_BROW_RAISER_L to 1f,
                FaceExpression.JAW_DROP to 1f,
            ),
            floatArrayOf(1f),
        )
        val none = FaceDrive.driveFace(
            faceWeightsOf(FaceExpression.JAW_DROP to 1f), floatArrayOf(),
        )
        withLowerOnly["mFaceEyebrowInnerLeft"] == null &&
            withLowerOnly["mFaceJaw"] != null && none.isEmpty()
    }
    check("drive with a face frame merges the facial bones and reports faceDriven") {
        val driven = LocalAvatarDrive.drive(
            driveFrame(TrackedPose.restPose(AvatarShape())),
            faceFrameOf(FaceExpression.JAW_DROP to 1f, lower = 1f, upper = 1f),
        )
        driven.faceDriven && driven.bone("mFaceJaw") != null &&
            driven.bone("mFaceJaw")!!.provenance == Provenance.TRACKED &&
            driven.bone("mPelvis") != null
    }
    check("drive without a face frame drives no face bones") {
        val driven = LocalAvatarDrive.drive(driveFrame(TrackedPose.restPose(AvatarShape())))
        !driven.faceDriven && driven.bone("mFaceJaw") == null
    }
    check("frame loop drives the face the same frame it was sampled") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val sampler = feedSampler(goodSampleFacts(gazeValid = true))
        val faceSampler = faceSamplerWith(FaceExpression.JAW_DROP to 1f)
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, sampler, faceSampler,
        )
        val result = loop.runOnce()
        val driven = loop.lastDriven
        result == FrameLoopResult.RENDERED && loop.framesDriven == 1 &&
            loop.framesFaceSampled == 1 && driven != null && driven.faceDriven &&
            driven.bone("mFaceJaw") != null &&
            approx(
                pitchOf(driven.bone("mFaceJaw")!!.rotation).toDouble(),
                (-22.5 * PI / 180.0), 1e-3,
            )
    }
    check("frame loop with a failing face sampler still drives the body, face neutral") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val sampler = feedSampler(goodSampleFacts(gazeValid = true))
        val faceBridge = FakeFaceBridge(
            sampleFacts = goodFaceFacts().copy(kind = XrFaceKind.ERROR, reason = "get failed"),
        )
        val nativeFace = NativeXrFace(faceBridge)
        nativeFace.create()
        val faceSampler = FaceSampler(nativeFace)
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, sampler, faceSampler,
        )
        val result = loop.runOnce()
        val driven = loop.lastDriven
        result == FrameLoopResult.RENDERED && loop.framesDriven == 1 &&
            loop.framesFaceSampleFailed == 1 && driven != null && !driven.faceDriven &&
            driven.bone("mFaceJaw") == null && driven.bone("mElbowLeft") != null
    }
    check("bridge: driven face bones reach the skinned mesh pose") {
        val driven = LocalAvatarDrive.drive(
            driveFrame(TrackedPose.restPose(AvatarShape())),
            faceFrameOf(FaceExpression.JAW_DROP to 1f, lower = 1f, upper = 1f),
        )
        val bridged = AvatarPoseBridge.avatarPoseFromDriven(
            driven.bones.mapValues { it.value.rotation },
            driven.rootPosition,
        )
        bridged != null && approx(
            pitchOf(bridged.pose.jointRotation("mFaceJaw")).toDouble(),
            (-25.0 * PI / 180.0), 1e-3,
        ) && approx(
            pitchOf(bridged.pose.jointRotation("mHead")).toDouble(), 0.0, 1e-3,
        )
    }

    // --- 43. M5 face-tracking evaluation, part 4: the in-viewer
    // capture toggle + live indicator (docs/M5-CAPTURE-TOGGLE.md) —
    // three separate toggles (eye bones, LookAt, face), default
    // all off, effective only when the capability is PRESENT;
    // the drive, the sampler and the frame loop all gate on the
    // effective toggles the same frame; the capture view on the
    // login panel flips them with the laser, and refuses a row
    // whose capability is not PRESENT.
    fun capsFor(eye: CapabilityState, face: CapabilityState) = TrackingCapabilities(
        bodyTracking = CapabilityState.PRESENT,
        handTracking = CapabilityState.PRESENT,
        controllers = CapabilityState.PRESENT,
        eyeTracking = eye,
        faceTracking = face,
    )
    check("toggles: the proposed default is all off") {
        CaptureToggles.DEFAULT == CaptureToggles(false, false, false)
    }
    check("toggles: ALL_ON is all on") {
        CaptureToggles.ALL_ON == CaptureToggles(true, true, true)
    }
    check("toggles: effective gates the eye toggles on absent eye capability") {
        val effective = CaptureToggles.ALL_ON.effective(capsFor(CapabilityState.ABSENT, CapabilityState.PRESENT))
        !effective.eyeBones && !effective.eyeLookAt && effective.face
    }
    check("toggles: effective gates the face toggle on absent face capability") {
        val effective = CaptureToggles.ALL_ON.effective(capsFor(CapabilityState.PRESENT, CapabilityState.ABSENT))
        effective.eyeBones && effective.eyeLookAt && !effective.face
    }
    check("toggles: effective gates on permission-denied, both sources") {
        val eyeDenied = CaptureToggles.ALL_ON.effective(capsFor(CapabilityState.PERMISSION_DENIED, CapabilityState.PRESENT))
        val faceDenied = CaptureToggles.ALL_ON.effective(capsFor(CapabilityState.PRESENT, CapabilityState.PERMISSION_DENIED))
        !eyeDenied.eyeBones && !eyeDenied.eyeLookAt && eyeDenied.face &&
            faceDenied.eyeBones && faceDenied.eyeLookAt && !faceDenied.face
    }
    check("toggles: effective keeps all three on when both capabilities are PRESENT") {
        CaptureToggles.ALL_ON.effective(capsFor(CapabilityState.PRESENT, CapabilityState.PRESENT)) ==
            CaptureToggles.ALL_ON
    }
    check("toggles: prefs round-trip both ways") {
        CaptureToggles.fromPrefs(CaptureToggles.ALL_ON.toPrefs()) == CaptureToggles.ALL_ON &&
            CaptureToggles.fromPrefs(CaptureToggles.DEFAULT.toPrefs()) == CaptureToggles.DEFAULT
    }
    check("toggles: fromPrefs defaults missing keys to off") {
        CaptureToggles.fromPrefs(emptyMap()) == CaptureToggles.DEFAULT &&
            CaptureToggles.fromPrefs(mapOf(CaptureToggles.PREFS_FACE to true)) ==
            CaptureToggles(face = true)
    }
    check("toggles: describe names the three states") {
        CaptureToggles(true, false, true).describe() == "Eye on · LookAt off · Face on" &&
            CaptureToggles.DEFAULT.describe() == "Eye off · LookAt off · Face off"
    }
    check("drive: eye toggle off leaves identity eyes, DEFAULT provenance, eyesTracked false") {
        val driven = LocalAvatarDrive.drive(
            driveFrame(emptyMap(), GazePose(0.34907f, 0.17453f)),
            toggles = CaptureToggles.DEFAULT,
        )
        driven.bone("mEyeLeft")!!.rotation == Quat.IDENTITY &&
            driven.bone("mEyeLeft")!!.provenance == Provenance.DEFAULT && !driven.eyesTracked
    }
    check("drive: eye toggle on drives the gaze eye bones") {
        val driven = LocalAvatarDrive.drive(
            driveFrame(emptyMap(), GazePose(0.34907f, 0.17453f)),
            toggles = CaptureToggles.ALL_ON,
        )
        approxF(
            eyeForward(driven.bone("mEyeLeft")!!.rotation),
            floatArrayOf(0.92542f, 0.33682f, 0.17365f), 1e-3f,
        ) && driven.bone("mEyeLeft")!!.provenance == Provenance.TRACKED && driven.eyesTracked
    }
    check("drive: face toggle off drives no face bones even with a face frame") {
        val driven = LocalAvatarDrive.drive(
            driveFrame(TrackedPose.restPose(AvatarShape())),
            faceFrameOf(FaceExpression.JAW_DROP to 1f, lower = 1f, upper = 1f),
            toggles = CaptureToggles.DEFAULT,
        )
        !driven.faceDriven && driven.bone("mFaceJaw") == null
    }
    check("drive: LookAt toggle off does not change the local eye drive") {
        val driven = LocalAvatarDrive.drive(
            driveFrame(emptyMap(), GazePose(0.34907f, 0.17453f)),
            toggles = CaptureToggles(eyeBones = true, eyeLookAt = false, face = false),
        )
        driven.eyesTracked && driven.bone("mEyeLeft")!!.provenance == Provenance.TRACKED
    }
    check("feed: eye toggle off drops the gaze, body still solves") {
        val sampler = feedSampler(goodSampleFacts(gazeValid = true))
        val solved = sampler.sampleFrame(standingHead, headIdentity, 1_000_000L, captureEye = false)
        solved != null && solved.gaze == null && sampler.samplesOk == 1
    }
    check("feed: eye toggle on keeps the gaze") {
        val sampler = feedSampler(goodSampleFacts(gazeValid = true))
        val solved = sampler.sampleFrame(standingHead, headIdentity, 1_000_000L, captureEye = true)
        solved?.gaze != null
    }
    check("feed: re-enabling the eye toggle after off starts the gaze filter clean") {
        val sampler = feedSampler(
            goodSampleFacts(
                gazeValid = true,
                gazeOrientation = doubleArrayOf(0.0, 0.5, 0.0, 0.8660254037844386),
            ),
        )
        val off = sampler.sampleFrame(standingHead, headIdentity, 1_000_000L, captureEye = false)
        val on = sampler.sampleFrame(standingHead, headIdentity, 2_000_000L, captureEye = true)
        off?.gaze == null && on?.gaze != null &&
            kotlin.math.abs(on.gaze.yaw - GAZE_MAX_YAW_RAD) < 1e-4f
    }
    check("frame loop: flipping the toggles off mid-run drops the face and reverts the eyes the same frame") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val sampler = feedSampler(
            goodSampleFacts(
                gazeValid = true,
                gazeOrientation = doubleArrayOf(0.0, 0.5, 0.0, 0.8660254037844386),
            ),
        )
        val faceSampler = faceSamplerWith(FaceExpression.JAW_DROP to 1f)
        var toggles = CaptureToggles.ALL_ON
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, sampler, faceSampler,
            togglesProvider = { toggles },
        )
        val first = loop.runOnce()
        val on = loop.lastDriven
        val onOk = first == FrameLoopResult.RENDERED && on != null && on.eyesTracked &&
            on.faceDriven && loop.lastFace != null &&
            approx(yawOf(on.bone("mEyeLeft")!!.rotation).toDouble(), GAZE_MAX_YAW_RAD.toDouble(), 1e-3)
        toggles = CaptureToggles.DEFAULT
        val second = loop.runOnce()
        val off = loop.lastDriven
        val offOk = second == FrameLoopResult.RENDERED && off != null && !off.eyesTracked &&
            !off.faceDriven && loop.lastFace == null &&
            off.bone("mEyeLeft")!!.rotation == Quat.IDENTITY &&
            off.bone("mEyeLeft")!!.provenance == Provenance.DEFAULT
        toggles = CaptureToggles.ALL_ON
        val third = loop.runOnce()
        val back = loop.lastDriven
        val backOk = third == FrameLoopResult.RENDERED && back != null && back.eyesTracked &&
            back.faceDriven && loop.lastFace != null
        onOk && offOk && backOk
    }
    check("capture layout rects are inside the panel and do not overlap") {
        val rects = listOf(
            CaptureSettingsLayout.eyeBonesRow,
            CaptureSettingsLayout.eyeLookAtRow,
            CaptureSettingsLayout.faceRow,
            CaptureSettingsLayout.doneButton,
        )
        val inside = rects.all { r ->
            r.x >= 0f && r.y >= 0f && r.w > 0f && r.h > 0f &&
                r.x + r.w <= 1f && r.y + r.h <= 1f
        }
        var overlap = false
        for (i in rects.indices) {
            for (j in i + 1 until rects.size) {
                val a = rects[i]
                val b = rects[j]
                if (a.x < b.x + b.w && b.x < a.x + a.w &&
                    a.y < b.y + b.h && b.y < a.y + a.h
                ) overlap = true
            }
        }
        inside && !overlap
    }
    check("capture itemAt hits each row centre and DONE") {
        CaptureSettingsItem.entries.all { item ->
            val r = CaptureSettingsLayout.rect(item)
            CaptureSettingsLayout.itemAt(r.x + r.w / 2f, r.y + r.h / 2f) == item
        }
    }
    check("capture itemAt misses the gaps, the title, the hint, and the edges") {
        CaptureSettingsLayout.itemAt(0.5f, 0.05f) == null &&
            CaptureSettingsLayout.itemAt(0.5f, 0.125f) == null &&
            CaptureSettingsLayout.itemAt(0.5f, 0.37f) == null &&
            CaptureSettingsLayout.itemAt(0.5f, 0.96f) == null &&
            CaptureSettingsLayout.itemAt(0.01f, 0.01f) == null &&
            CaptureSettingsLayout.itemAt(-0.1f, 0.5f) == null &&
            CaptureSettingsLayout.itemAt(1.2f, 0.5f) == null &&
            CaptureSettingsLayout.itemAt(Float.NaN, 0.5f) == null
    }
    check("capture toggle flips are refused without PRESENT, and the three toggles are separate") {
        toggleEyeBones(CaptureToggles.DEFAULT, CapabilityState.ABSENT) == CaptureToggles.DEFAULT &&
            toggleEyeBones(CaptureToggles.DEFAULT, CapabilityState.PERMISSION_DENIED) == CaptureToggles.DEFAULT &&
            toggleFace(CaptureToggles.DEFAULT, CapabilityState.ABSENT) == CaptureToggles.DEFAULT &&
            toggleEyeBones(CaptureToggles.DEFAULT, CapabilityState.PRESENT) ==
            CaptureToggles(eyeBones = true) &&
            toggleEyeLookAt(CaptureToggles.DEFAULT, CapabilityState.PRESENT) ==
            CaptureToggles(eyeLookAt = true) &&
            toggleFace(CaptureToggles.DEFAULT, CapabilityState.PRESENT) ==
            CaptureToggles(face = true) &&
            toggleEyeBones(
                toggleEyeBones(CaptureToggles.DEFAULT, CapabilityState.PRESENT),
                CapabilityState.PRESENT,
            ) == CaptureToggles.DEFAULT
    }
    check("capture unavailable reason names the state") {
        captureUnavailableReason(CapabilityState.PRESENT) == null &&
            captureUnavailableReason(CapabilityState.ABSENT) == "NO HEADSET" &&
            captureUnavailableReason(CapabilityState.PERMISSION_DENIED) == "NO PERMISSION"
    }
    check("capture render returns width*height*4 RGBA bytes at any size") {
        renderCaptureSettingsPixels(CaptureSettingsState(), 1024, 512).size ==
            1024 * 512 * 4 &&
            renderCaptureSettingsPixels(CaptureSettingsState(), 256, 128).size ==
            256 * 128 * 4
    }
    check("capture render title draws CAPTURE SETTINGS centred") {
        val pixels = renderCaptureSettingsPixels(CaptureSettingsState(), 1024, 512)
        formCount(pixels, 1024, 0, 19, 1024, 28, 235, 240, 245) > 0
    }
    check("capture render ON row wears the teal X, OFF row wears the box fill") {
        val on = renderCaptureSettingsPixels(
            CaptureSettingsState(
                toggles = CaptureToggles(eyeBones = true),
                eyeCapability = CapabilityState.PRESENT,
                faceCapability = CapabilityState.PRESENT,
            ), 1024, 512,
        )
        val off = renderCaptureSettingsPixels(
            CaptureSettingsState(
                eyeCapability = CapabilityState.PRESENT,
                faceCapability = CapabilityState.PRESENT,
            ), 1024, 512,
        )
        // The eye row's box centre (72, 155): the X crosses it when on.
        formIs(formPx(on, 1024, 72, 155), 45, 212, 191) &&
            formIs(formPx(off, 1024, 72, 155), 30, 41, 59)
    }
    check("capture render unavailable row names the reason and draws no box fill") {
        val pixels = renderCaptureSettingsPixels(
            CaptureSettingsState(
                eyeCapability = CapabilityState.ABSENT,
                faceCapability = CapabilityState.PERMISSION_DENIED,
            ), 1024, 512,
        )
        // "NO HEADSET" at the eye row's right edge, "NO PERMISSION" at the face row's.
        formCount(pixels, 1024, 856, 148, 120, 14, 203, 213, 225) > 0 &&
            formCount(pixels, 1024, 820, 288, 156, 14, 248, 113, 113) > 0 &&
            // The eye box interior is the background gradient, not the box fill.
            !formIs(formPx(pixels, 1024, 72, 155), 30, 41, 59)
    }
    check("form fieldAt hits the CAPTURE button and the form draws it teal") {
        LoginFormLayout.fieldAt(0.918f, 0.0547f) == LoginFormField.CAPTURE &&
            LoginFormLayout.fieldAt(0.5f, 0.0547f) == null &&
            run {
                val pixels = renderLoginFormPixels(LoginFormState(), 1024, 512)
                formIs(formPx(pixels, 1024, 885, 16), 45, 212, 191)
            }
    }

    // --- 44. M5 face-tracking evaluation, part 5: the persistent
    // in-world capture indicator (docs/M5-CAPTURE-INDICATOR.md) —
    // the pure-Kotlin CaptureIndicator plan (two head-locked dots,
    // teal eye / amber face, drawn only for sources actually live
    // this frame) mirrored by the frame loop and drawn by the world
    // scene after login.
    check("indicator: plan is null on a malformed head pose") {
        planCaptureIndicator(doubleArrayOf(0.0, 1.66), headIdentity, true, true) == null &&
            planCaptureIndicator(standingHead, doubleArrayOf(0.0, 0.0, 0.0), true, true) == null &&
            planCaptureIndicator(
                doubleArrayOf(0.0, Double.NaN, 0.0), headIdentity, true, true,
            ) == null &&
            planCaptureIndicator(
                standingHead,
                doubleArrayOf(0.0, 0.0, 0.0, Double.POSITIVE_INFINITY), true, true,
            ) == null
    }
    check("indicator: plan is empty when nothing is live, and describes Capture off") {
        val plan = planCaptureIndicator(standingHead, headIdentity, false, false)
        plan != null && plan.dots.isEmpty() && plan.describe() == "Capture off"
    }
    check("indicator: eye-only plan has one EYE dot, face-only one FACE dot, both live two dots eye first") {
        val eye = planCaptureIndicator(standingHead, headIdentity, true, false)!!
        val face = planCaptureIndicator(standingHead, headIdentity, false, true)!!
        val both = planCaptureIndicator(standingHead, headIdentity, true, true)!!
        eye.dots.size == 1 && eye.dots[0].kind == CaptureIndicatorKind.EYE &&
            face.dots.size == 1 && face.dots[0].kind == CaptureIndicatorKind.FACE &&
            both.dots.size == 2 &&
            both.dots[0].kind == CaptureIndicatorKind.EYE &&
            both.dots[1].kind == CaptureIndicatorKind.FACE
    }
    check("indicator: eye dot sits 0.9 m ahead, 0.30 m right, 0.22 m down of the head at identity") {
        val dot = planCaptureIndicator(standingHead, headIdentity, true, false)!!.dots[0]
        approxF(
            floatArrayOf(dot.center.x, dot.center.y, dot.center.z),
            floatArrayOf(0.30f, 1.44f, -0.90f), 1e-5f,
        ) && dot.rotation == Quat.IDENTITY &&
            approxF(
                floatArrayOf(dot.scale.x, dot.scale.y, dot.scale.z),
                floatArrayOf(0.012f, 0.012f, 0.003f), 1e-6f,
            )
    }
    check("indicator: face dot sits 0.03 m right of the eye dot, same height and depth") {
        val both = planCaptureIndicator(standingHead, headIdentity, true, true)!!.dots
        approx((both[1].center.x - both[0].center.x).toDouble(), 0.03, 1e-6) &&
            approx((both[1].center.y - both[0].center.y).toDouble(), 0.0, 1e-6) &&
            approx((both[1].center.z - both[0].center.z).toDouble(), 0.0, 1e-6) &&
            both[1].rotation == both[0].rotation && both[1].scale == both[0].scale
    }
    check("indicator: dots follow a head turned 90 degrees — same offsets in head space") {
        // +90° about Y: the head's forward is world -X, its right is world -Z.
        val turned = doubleArrayOf(0.0, 0.7071067811865476, 0.0, 0.7071067811865476)
        val plan = planCaptureIndicator(standingHead, turned, true, true)!!
        val headQuat = Quat(0f, 0.70710678f, 0f, 0.70710678f)
        val forward = headQuat.rotate(Vec3(0f, 0f, -1f))
        val right = headQuat.rotate(Vec3(1f, 0f, 0f))
        val up = headQuat.rotate(Vec3(0f, 1f, 0f))
        val head = Vec3(0f, 1.66f, 0f)
        plan.dots.all { dot ->
            val rel = dot.center - head
            approx(rel.dot(forward).toDouble(), 0.9, 1e-5) &&
                approx(rel.dot(up).toDouble(), -0.22, 1e-5) &&
                approxF(
                    floatArrayOf(dot.rotation.x, dot.rotation.y, dot.rotation.z, dot.rotation.w),
                    floatArrayOf(0f, 0.70710678f, 0f, 0.70710678f), 1e-6f,
                )
        } &&
            approx((plan.dots[0].center - head).dot(right).toDouble(), 0.30, 1e-5) &&
            approx((plan.dots[1].center - head).dot(right).toDouble(), 0.33, 1e-5)
    }
    check("indicator: describe names the live sources") {
        planCaptureIndicator(standingHead, headIdentity, true, false)!!.describe() == "Eye live" &&
            planCaptureIndicator(standingHead, headIdentity, false, true)!!.describe() == "Face live" &&
            planCaptureIndicator(standingHead, headIdentity, true, true)!!.describe() ==
            "Eye live · Face live"
    }
    check("frame loop: mirrors both indicator dots after a frame with gaze + face live") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val sampler = feedSampler(goodSampleFacts(gazeValid = true))
        val faceSampler = faceSamplerWith(FaceExpression.JAW_DROP to 1f)
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, sampler, faceSampler,
            togglesProvider = { CaptureToggles.ALL_ON },
        )
        val result = loop.runOnce()
        val plan = loop.lastCaptureIndicator
        result == FrameLoopResult.RENDERED && plan != null && plan.dots.size == 2 &&
            plan.dots[0].kind == CaptureIndicatorKind.EYE &&
            plan.dots[1].kind == CaptureIndicatorKind.FACE
    }
    check("frame loop: mirrors only the eye dot when no face sampler is wired") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val sampler = feedSampler(goodSampleFacts(gazeValid = true))
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, sampler, null,
            togglesProvider = { CaptureToggles.ALL_ON },
        )
        val result = loop.runOnce()
        val plan = loop.lastCaptureIndicator
        result == FrameLoopResult.RENDERED && plan != null && plan.dots.size == 1 &&
            plan.dots[0].kind == CaptureIndicatorKind.EYE
    }
    check("frame loop: mirrors only the face dot when the gaze is invalid — head-gaze is never live") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val sampler = feedSampler(goodSampleFacts(gazeValid = false))
        val faceSampler = faceSamplerWith(FaceExpression.JAW_DROP to 1f)
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, sampler, faceSampler,
            togglesProvider = { CaptureToggles.ALL_ON },
        )
        val result = loop.runOnce()
        val plan = loop.lastCaptureIndicator
        result == FrameLoopResult.RENDERED && plan != null && plan.dots.size == 1 &&
            plan.dots[0].kind == CaptureIndicatorKind.FACE
    }
    check("frame loop: flipping the toggles off mid-run empties the indicator the same frame") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val sampler = feedSampler(goodSampleFacts(gazeValid = true))
        val faceSampler = faceSamplerWith(FaceExpression.JAW_DROP to 1f)
        var toggles = CaptureToggles.ALL_ON
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, sampler, faceSampler,
            togglesProvider = { toggles },
        )
        val first = loop.runOnce()
        val onOk = first == FrameLoopResult.RENDERED &&
            loop.lastCaptureIndicator?.dots?.size == 2
        toggles = CaptureToggles.DEFAULT
        val second = loop.runOnce()
        val offOk = second == FrameLoopResult.RENDERED &&
            loop.lastCaptureIndicator?.dots?.isEmpty() == true
        toggles = CaptureToggles.ALL_ON
        val third = loop.runOnce()
        val backOk = third == FrameLoopResult.RENDERED &&
            loop.lastCaptureIndicator?.dots?.size == 2
        onOk && offOk && backOk
    }
    check("frame loop: no capture sampler means an empty indicator plan, never a null") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, null, null,
        )
        val result = loop.runOnce()
        val plan = loop.lastCaptureIndicator
        result == FrameLoopResult.RENDERED && plan != null && plan.dots.isEmpty() &&
            plan.describe() == "Capture off"
    }
    check("indicator appearances are distinct — teal eye, amber face") {
        INDICATOR_EYE_APPEARANCE.color.contentEquals(floatArrayOf(0.2f, 0.8f, 0.8f, 1f)) &&
            INDICATOR_FACE_APPEARANCE.color.contentEquals(floatArrayOf(1f, 0.65f, 0.2f, 1f)) &&
            !INDICATOR_EYE_APPEARANCE.color.contentEquals(INDICATOR_FACE_APPEARANCE.color)
    }

    // --- 45. M5 face-tracking evaluation, part 6: the native-side
    // eye-gaze action skip (docs/M5-EYE-GAZE-SKIP.md) — when no
    // eye consumer is on (both eye toggles off) the native sample
    // skips the eye-gaze action locate entirely, so no gaze data
    // is read from the runtime at all; the wire shape never
    // changes (the gaze fields arrive as invalid zeros) and the
    // controllers / hands / body sample exactly as before. The
    // gaze is captured when either eye toggle is on — bones drive
    // the local eyes, LookAt feeds the grid — and the drive still
    // gates the eye bones on eyeBones alone, so a LookAt-only
    // gaze never moves the local eyes.
    fun samplerWithBridge(facts: XrSampleFacts): Pair<FakeSampleBridge, CaptureSampler> {
        val bridge = FakeSampleBridge(sampleFacts = facts)
        val native = NativeXrSample(bridge)
        native.create()
        return bridge to CaptureSampler(native)
    }
    fun gazeSkipLoop(
        sampler: CaptureSampler,
        toggles: () -> CaptureToggles,
    ): FrameLoop {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        return FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, sampler, null,
            togglesProvider = toggles,
        )
    }
    check("gaze skip: capturesEye is true when either eye toggle is on, false when both are off") {
        !CaptureToggles.DEFAULT.capturesEye &&
            CaptureToggles(eyeBones = true).capturesEye &&
            CaptureToggles(eyeLookAt = true).capturesEye &&
            CaptureToggles.ALL_ON.capturesEye
    }
    check("gaze skip: the bridge defaults to sampling the eye") {
        val bridge = FakeSampleBridge()
        val native = NativeXrSample(bridge)
        native.create()
        native.sample(1_000_000L)
        bridge.lastSampleEye == true
    }
    check("gaze skip: the bridge passes sampleEye through both ways") {
        val bridge = FakeSampleBridge()
        val native = NativeXrSample(bridge)
        native.create()
        native.sample(1_000_000L, sampleEye = false)
        val off = bridge.lastSampleEye == false
        native.sample(2_000_000L, sampleEye = true)
        off && bridge.lastSampleEye == true
    }
    check("gaze skip: sampling without a created capture errors without calling the bridge") {
        val bridge = FakeSampleBridge()
        val native = NativeXrSample(bridge)
        val facts = native.sample(1_000_000L, sampleEye = false)
        facts.kind == XrSampleKind.ERROR && bridge.sampleCalls == 0
    }
    check("gaze skip: the sampler passes captureEye=false to the native sample and the gaze is null") {
        val (bridge, sampler) = samplerWithBridge(goodSampleFacts(gazeValid = true))
        val solved = sampler.sampleFrame(standingHead, headIdentity, 1_000_000L, captureEye = false)
        bridge.lastSampleEye == false && solved != null && solved.gaze == null &&
            sampler.samplesOk == 1
    }
    check("gaze skip: the sampler passes captureEye=true to the native sample and the gaze stands") {
        val (bridge, sampler) = samplerWithBridge(goodSampleFacts(gazeValid = true))
        val solved = sampler.sampleFrame(standingHead, headIdentity, 1_000_000L, captureEye = true)
        bridge.lastSampleEye == true && solved?.gaze != null
    }
    check("gaze skip: a skipped gaze still solves the body") {
        val (bridge, sampler) = samplerWithBridge(
            goodSampleFacts(gazeValid = true, bodyValid = true, bodyPelvisY = 0.85),
        )
        val solved = sampler.sampleFrame(standingHead, headIdentity, 1_000_000L, captureEye = false)
        val pelvis = solved?.pose?.joint(JointId.PELVIS)
        bridge.lastSampleEye == false && solved != null && solved.gaze == null &&
            pelvis?.provenance == Provenance.TRACKED &&
            kotlin.math.abs(pelvis.position.z - 0.85f) < 0.01f
    }
    check("gaze skip: a skipped-gaze wire parses to an invalid gaze and the rest stays live") {
        val wire = goodSampleWire()
        wire[4] = "0"
        val parsed = parseNativeSample(wire)
        parsed.kind == XrSampleKind.OK && !parsed.gaze.valid &&
            parsed.leftController.grip.valid && parsed.rightController.grip.valid
    }
    check("frame loop: both eye toggles off skips the native gaze action") {
        val (bridge, sampler) = samplerWithBridge(goodSampleFacts(gazeValid = true))
        val loop = gazeSkipLoop(sampler) { CaptureToggles.DEFAULT }
        val result = loop.runOnce()
        result == FrameLoopResult.RENDERED && bridge.lastSampleEye == false &&
            loop.lastSolved?.gaze == null && loop.lastDriven?.eyesTracked == false
    }
    check("frame loop: eye bones on samples the gaze and drives the eyes") {
        val (bridge, sampler) = samplerWithBridge(goodSampleFacts(gazeValid = true))
        val loop = gazeSkipLoop(sampler) { CaptureToggles(eyeBones = true) }
        val result = loop.runOnce()
        result == FrameLoopResult.RENDERED && bridge.lastSampleEye == true &&
            loop.lastSolved?.gaze != null && loop.lastDriven?.eyesTracked == true
    }
    check("frame loop: LookAt on alone still samples the gaze, but the eyes stay identity") {
        val (bridge, sampler) = samplerWithBridge(goodSampleFacts(gazeValid = true))
        val loop = gazeSkipLoop(sampler) { CaptureToggles(eyeLookAt = true) }
        val result = loop.runOnce()
        val driven = loop.lastDriven
        result == FrameLoopResult.RENDERED && bridge.lastSampleEye == true &&
            loop.lastSolved?.gaze != null && driven?.eyesTracked == false &&
            driven?.bone("mEyeLeft")?.rotation == Quat.IDENTITY
    }
    check("frame loop: flipping the eye toggles off mid-run skips the gaze the same frame") {
        val (bridge, sampler) = samplerWithBridge(goodSampleFacts(gazeValid = true))
        var toggles = CaptureToggles.ALL_ON
        val loop = gazeSkipLoop(sampler) { toggles }
        val first = loop.runOnce()
        val onOk = first == FrameLoopResult.RENDERED && bridge.lastSampleEye == true &&
            loop.lastSolved?.gaze != null
        toggles = CaptureToggles.DEFAULT
        val second = loop.runOnce()
        val offOk = second == FrameLoopResult.RENDERED && bridge.lastSampleEye == false &&
            loop.lastSolved?.gaze == null && loop.lastDriven?.eyesTracked == false
        onOk && offOk
    }
    check("frame loop: the indicator stays dark when the gaze is skipped") {
        val (_, sampler) = samplerWithBridge(goodSampleFacts(gazeValid = true))
        val loop = gazeSkipLoop(sampler) { CaptureToggles.DEFAULT }
        val result = loop.runOnce()
        val plan = loop.lastCaptureIndicator
        result == FrameLoopResult.RENDERED && plan != null && plan.dots.isEmpty() &&
            plan.describe() == "Capture off"
    }

    // --- 46. M5 social, part 1 — presence + nameplates (docs/M5-SOCIAL.md).
    val ownId = UUID.fromString("11111111-1111-1111-1111-111111111111")
    val otherId = UUID.fromString("22222222-2222-2222-2222-222222222222")
    val presenceHead = Vec3(0f, 1.66f, 0f)
    fun avatarObject(
        localId: Long, agentId: UUID?, x: Float, y: Float = 1.66f, z: Float = 0f,
        parentId: Long = 0L, pcode: Int = PCode.AVATAR,
    ) = SimObject(
        localId = localId, fullId = agentId, parentId = parentId,
        pcode = pcode, position = Vec3(x, y, z),
    )
    fun presenceSnapshot(vararg objects: SimObject) =
        WorldSnapshot(objects.toList(), null, 1L)
    check("social: an empty region has no residents and no plates") {
        val presence = presenceFromSnapshot(presenceSnapshot(), ownId, presenceHead)
        presence == ResidentPresence.EMPTY && presence.residents.isEmpty() &&
            presence.nameplates.isEmpty() && presence.describe() == "No residents nearby"
    }
    check("social: one avatar in range is an unresolved resident with a Resident plate") {
        val presence = presenceFromSnapshot(
            presenceSnapshot(avatarObject(1L, otherId, 5f)), ownId, presenceHead,
        )
        presence.residents.size == 1 &&
            presence.residents[0].agentId == otherId &&
            presence.residents[0].displayName == null &&
            !presence.residents[0].nameResolved &&
            kotlin.math.abs(presence.residents[0].distanceM - 5f) < 0.001f &&
            presence.nameplates.size == 1 &&
            presence.nameplates[0].text == NAMEPLATE_FALLBACK_TEXT &&
            !presence.nameplates[0].nameResolved &&
            presence.describe() == "1 resident nearby"
    }
    check("social: our own avatar is never a resident") {
        val presence = presenceFromSnapshot(
            presenceSnapshot(avatarObject(1L, ownId, 5f)), ownId, presenceHead,
        )
        presence.residents.isEmpty() && presence.nameplates.isEmpty()
    }
    check("social: an avatar without an agent id is not a resident") {
        val presence = presenceFromSnapshot(
            presenceSnapshot(avatarObject(1L, null, 5f)), ownId, presenceHead,
        )
        presence.residents.isEmpty()
    }
    check("social: a parented avatar is not a resident") {
        val presence = presenceFromSnapshot(
            presenceSnapshot(avatarObject(1L, otherId, 5f, parentId = 9L)), ownId, presenceHead,
        )
        presence.residents.isEmpty()
    }
    check("social: a non-avatar object is not a resident") {
        val presence = presenceFromSnapshot(
            presenceSnapshot(avatarObject(1L, otherId, 5f, pcode = PCode.PRIM)), ownId, presenceHead,
        )
        presence.residents.isEmpty()
    }
    check("social: residents past the plate range are not counted") {
        val near = presenceFromSnapshot(
            presenceSnapshot(avatarObject(1L, otherId, 31f)), ownId, presenceHead,
        )
        val far = presenceFromSnapshot(
            presenceSnapshot(avatarObject(1L, otherId, 33f)), ownId, presenceHead,
        )
        near.residents.size == 1 && far.residents.isEmpty()
    }
    check("social: residents sort nearest first") {
        val ids = (1..3).map { UUID.fromString("22222222-2222-2222-2222-22222222222$it") }
        val presence = presenceFromSnapshot(
            presenceSnapshot(
                avatarObject(1L, ids[0], 20f),
                avatarObject(2L, ids[1], 5f),
                avatarObject(3L, ids[2], 10f),
            ),
            ownId, presenceHead,
        )
        presence.residents.map { it.agentId } == listOf(ids[1], ids[2], ids[0]) &&
            presence.describe() == "3 residents nearby"
    }
    check("social: a resolved name plates in full, a long name truncates") {
        val longId = UUID.fromString("44444444-4444-4444-4444-444444444444")
        val presence = presenceFromSnapshot(
            presenceSnapshot(
                avatarObject(1L, otherId, 5f),
                avatarObject(2L, longId, 6f),
            ),
            ownId, presenceHead,
            names = mapOf(
                otherId to "Test Resident",
                longId to "ABCDEFGHIJKLMNOPQRST",
            ),
        )
        val byId = presence.nameplates.associateBy { it.agentId }
        presence.residents.all { it.nameResolved } &&
            byId[otherId]?.text == "Test Resident" &&
            byId[longId]?.text == "ABCDEFGHIJKLMNO" &&
            byId[longId]?.text?.length == NAMEPLATE_MAX_TEXT_CHARS
    }
    check("social: the plate floats above the avatar's head") {
        val presence = presenceFromSnapshot(
            presenceSnapshot(avatarObject(1L, otherId, 5f, y = 0f, z = 3f)), ownId, presenceHead,
        )
        val plate = presence.nameplates[0]
        plate.center.x == 5f && plate.center.z == 3f &&
            kotlin.math.abs(plate.center.y - NAMEPLATE_HEIGHT_ABOVE_M) < 0.001f
    }
    check("social: the plate's +Z faces the head, ahead and to the side") {
        val ahead = presenceFromSnapshot(
            presenceSnapshot(avatarObject(1L, otherId, 0f, y = 0f, z = 5f)), ownId, presenceHead,
        ).nameplates[0]
        val side = presenceFromSnapshot(
            presenceSnapshot(avatarObject(1L, otherId, 0f, y = 0f, z = 0f)),
            ownId, Vec3(5f, 1.66f, 0f),
        ).nameplates[0]
        val aheadDir = ahead.rotation.rotate(Vec3(0f, 0f, 1f))
        val sideDir = side.rotation.rotate(Vec3(0f, 0f, 1f))
        kotlin.math.abs(aheadDir.x) < 0.001f && kotlin.math.abs(aheadDir.y) < 0.001f &&
            kotlin.math.abs(aheadDir.z + 1f) < 0.001f &&
            kotlin.math.abs(sideDir.x - 1f) < 0.001f && kotlin.math.abs(sideDir.y) < 0.001f &&
            kotlin.math.abs(sideDir.z) < 0.001f
    }
    check("social: the plate width follows the raster aspect at the fixed height") {
        val presence = presenceFromSnapshot(
            presenceSnapshot(avatarObject(1L, otherId, 5f)), ownId, presenceHead,
        )
        val plate = presence.nameplates[0]
        val (pixelWidth, pixelHeight) = nameplatePixelSize(plate.text)
        plate.heightM == NAMEPLATE_HEIGHT_M &&
            kotlin.math.abs(plate.widthM / plate.heightM - pixelWidth.toFloat() / pixelHeight) < 0.001f
    }
    check("social: only the nearest sixteen residents get plates") {
        val objects = (1..17).map { i ->
            avatarObject(
                i.toLong(),
                UUID.fromString("55555555-5555-5555-5555-5555555555%02d".format(i)),
                i.toFloat(),
            )
        }
        val presence = presenceFromSnapshot(presenceSnapshot(*objects.toTypedArray()), ownId, presenceHead)
        val farthest = UUID.fromString("55555555-5555-5555-5555-555555555517")
        presence.residents.size == 17 && presence.nameplates.size == NAMEPLATE_MAX_COUNT &&
            presence.nameplates.none { it.agentId == farthest }
    }
    check("social: a non-finite position is dropped, never plated at a garbage place") {
        val presence = presenceFromSnapshot(
            presenceSnapshot(avatarObject(1L, otherId, Float.NaN)), ownId, presenceHead,
        )
        presence.residents.isEmpty()
    }
    check("social: the nameplate face is one +Z quad with 0..1 UVs") {
        val face = nameplateFace()
        val positions = face.positions
        val a = Vec3(positions[0], positions[1], positions[2])
        val b = Vec3(positions[3], positions[4], positions[5])
        val c = Vec3(positions[6], positions[7], positions[8])
        // (b-a) x (c-a) points along the outward normal — +Z for this face.
        val ab = b - a
        val ac = c - a
        val crossZ = ab.x * ac.y - ab.y * ac.x
        face.vertexCount == 4 && face.indices.contentEquals(intArrayOf(0, 1, 2, 0, 2, 3)) &&
            face.normals.all { it == 0f || it == 1f } &&
            face.normals[2] == 1f && face.normals[5] == 1f &&
            face.uvs.contentEquals(
                floatArrayOf(0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f),
            ) && crossZ > 0f
    }
    check("social: the rasterizer sizes from the text and draws white glyphs on a dark plate") {
        val raster = renderNameplatePixels("A")
        val (pixelWidth, pixelHeight) = nameplatePixelSize("A")
        val glyphX = pixelWidth / 2 - 10 + 4 // centred 'A', glyph column 1, scale 4
        val glyphY = 8 // padding + row 0, scale 4
        val glyphOff = (glyphY * pixelWidth + glyphX) * 4
        val bgOff = 0
        raster.width == pixelWidth && raster.height == pixelHeight &&
            raster.pixels.size == pixelWidth * pixelHeight * 4 &&
            raster.pixels[glyphOff] == 235.toByte() &&
            raster.pixels[glyphOff + 1] == 240.toByte() &&
            raster.pixels[glyphOff + 2] == 245.toByte() &&
            raster.pixels[bgOff] == 13.toByte() &&
            raster.pixels[bgOff + 1] == 17.toByte() &&
            raster.pixels[bgOff + 2] == 23.toByte() &&
            renderNameplatePixels("ab").pixels.contentEquals(renderNameplatePixels("AB").pixels)
    }

    // --- 47. M5 social, part 2 — the GetDisplayNames lookup (docs/M5-SOCIAL.md).
    val nameIdA = UUID.fromString("66666666-6666-6666-6666-666666666666")
    val nameIdB = UUID.fromString("77777777-7777-7777-7777-777777777777")
    val nameIdBad = UUID.fromString("88888888-8888-8888-8888-888888888888")
    val namesReply = """<?xml version="1.0" encoding="UTF-8"?><llsd><map><key>agents</key><array><map><key>id</key><uuid>66666666-6666-6666-6666-666666666666</uuid><key>display_name</key><string>Test Resident</string><key>username</key><string>test.resident</string><key>legacy_first_name</key><string>Test</string><key>legacy_last_name</key><string>Resident</string><key>is_display_name_default</key><boolean>0</boolean></map><map><key>id</key><string>77777777-7777-7777-7777-777777777777</string><key>display_name</key><string>Second Name</string></map></array><key>bad_ids</key><array><uuid>88888888-8888-8888-8888-888888888888</uuid></array></map></llsd>"""
    val namesUrl = "https://sim.example.invalid/cap/get-display-names"
    check("names: the request body carries the ids as LLSD uuids") {
        val parsed = Llsd.parseXml(DisplayNames.requestBody(listOf(nameIdA, nameIdB))).asLlsdMap()
        parsed?.get("ids").asLlsdList() == listOf(nameIdA, nameIdB)
    }
    check("names: the request body for no ids is an empty array") {
        val parsed = Llsd.parseXml(DisplayNames.requestBody(emptyList())).asLlsdMap()
        parsed?.get("ids").asLlsdList()?.isEmpty() == true
    }
    check("names: a reply with two agents resolves both names") {
        DisplayNames.parseReply(Llsd.parseXml(namesReply)) == mapOf(
            nameIdA to "Test Resident",
            nameIdB to "Second Name",
        )
    }
    check("names: a blank display name stays unresolved") {
        val reply = """<?xml version="1.0" encoding="UTF-8"?><llsd><map><key>agents</key><array><map><key>id</key><uuid>66666666-6666-6666-6666-666666666666</uuid><key>display_name</key><string></string></map></array></map></llsd>"""
        DisplayNames.parseReply(Llsd.parseXml(reply)).isEmpty()
    }
    check("names: an agent without a display name stays unresolved") {
        val reply = """<?xml version="1.0" encoding="UTF-8"?><llsd><map><key>agents</key><array><map><key>id</key><uuid>66666666-6666-6666-6666-666666666666</uuid></map></array></map></llsd>"""
        DisplayNames.parseReply(Llsd.parseXml(reply)).isEmpty()
    }
    check("names: an unparseable id is skipped and the good agent still resolves") {
        val reply = """<?xml version="1.0" encoding="UTF-8"?><llsd><map><key>agents</key><array><map><key>id</key><string>not-a-uuid</string><key>display_name</key><string>Bad Id</string></map><map><key>id</key><uuid>66666666-6666-6666-6666-666666666666</uuid><key>display_name</key><string>Test Resident</string></map></array></map></llsd>"""
        DisplayNames.parseReply(Llsd.parseXml(reply)) == mapOf(nameIdA to "Test Resident")
    }
    check("names: a non-map reply and a reply without agents resolve nothing") {
        DisplayNames.parseReply("not a map").isEmpty() &&
            DisplayNames.parseReply(mapOf("bad_ids" to listOf(nameIdBad))).isEmpty()
    }
    check("names: fetch posts the ids to the capability URL and returns the names") {
        val http = FakeHttp(HttpResponse(200, namesReply.toByteArray(Charsets.UTF_8)))
        val names = runBlocking { DisplayNames.fetch(http, namesUrl, setOf(nameIdA, nameIdB)) }
        http.calls == 1 && http.lastUrl == namesUrl &&
            http.lastBody?.contains("66666666-6666-6666-6666-666666666666") == true &&
            http.lastBody?.contains("77777777-7777-7777-7777-777777777777") == true &&
            names == mapOf(nameIdA to "Test Resident", nameIdB to "Second Name")
    }
    check("names: fetch on a non-2xx answer resolves nothing") {
        val http = FakeHttp(HttpResponse(500, "boom".toByteArray(Charsets.UTF_8)))
        val names = runBlocking { DisplayNames.fetch(http, namesUrl, setOf(nameIdA)) }
        http.calls == 1 && names.isEmpty()
    }
    check("names: fetch on a garbage body resolves nothing") {
        val http = FakeHttp(HttpResponse(200, "not xml at all".toByteArray(Charsets.UTF_8)))
        val names = runBlocking { DisplayNames.fetch(http, namesUrl, setOf(nameIdA)) }
        names.isEmpty()
    }
    check("names: fetch with no ids posts nothing") {
        val http = FakeHttp(HttpResponse(200, namesReply.toByteArray(Charsets.UTF_8)))
        val names = runBlocking { DisplayNames.fetch(http, namesUrl, emptySet()) }
        http.calls == 0 && names.isEmpty()
    }
    check("names: the cache merges a lookup and asks once per id") {
        val http = FakeHttp(HttpResponse(200, namesReply.toByteArray(Charsets.UTF_8)))
        val cache = DisplayNameCache()
        val first = runBlocking { cache.lookup(http, namesUrl, setOf(nameIdA, nameIdB)) }
        val second = runBlocking { cache.lookup(http, namesUrl, setOf(nameIdA, nameIdB)) }
        http.calls == 1 && cache.lookups == 1 &&
            first == mapOf(nameIdA to "Test Resident", nameIdB to "Second Name") &&
            second == first
    }
    check("names: an id the region never answers is not re-requested") {
        val oneReply = """<?xml version="1.0" encoding="UTF-8"?><llsd><map><key>agents</key><array><map><key>id</key><uuid>66666666-6666-6666-6666-666666666666</uuid><key>display_name</key><string>Test Resident</string></map></array><key>bad_ids</key><array><uuid>88888888-8888-8888-8888-888888888888</uuid></array></map></llsd>"""
        val http = FakeHttp(HttpResponse(200, oneReply.toByteArray(Charsets.UTF_8)))
        val cache = DisplayNameCache()
        runBlocking { cache.lookup(http, namesUrl, setOf(nameIdA, nameIdBad)) }
        runBlocking { cache.lookup(http, namesUrl, setOf(nameIdA, nameIdBad)) }
        http.calls == 1 && cache.names == mapOf(nameIdA to "Test Resident") &&
            cache.requested == setOf(nameIdA, nameIdBad)
    }
    check("names: lookup with no client or no capability URL posts nothing") {
        val http = FakeHttp(HttpResponse(200, namesReply.toByteArray(Charsets.UTF_8)))
        val cache = DisplayNameCache()
        val noClient = runBlocking { cache.lookup(null, namesUrl, setOf(nameIdA)) }
        val noUrl = runBlocking { cache.lookup(http, null, setOf(nameIdA)) }
        val blankUrl = runBlocking { cache.lookup(http, "  ", setOf(nameIdA)) }
        http.calls == 0 && noClient.isEmpty() && noUrl.isEmpty() && blankUrl.isEmpty()
    }
    check("names: clear forgets names and asked ids, so the next lookup posts again") {
        val http = FakeHttp(HttpResponse(200, namesReply.toByteArray(Charsets.UTF_8)))
        val cache = DisplayNameCache()
        runBlocking { cache.lookup(http, namesUrl, setOf(nameIdA)) }
        cache.clear()
        val after = runBlocking { cache.lookup(http, namesUrl, setOf(nameIdA)) }
        http.calls == 2 && cache.lookups == 1 &&
            cache.names == mapOf(nameIdA to "Test Resident") && after == cache.names
    }
    check("names: a resolved name plates through presenceFromSnapshot") {
        val http = FakeHttp(HttpResponse(200, namesReply.toByteArray(Charsets.UTF_8)))
        val cache = DisplayNameCache()
        runBlocking { cache.lookup(http, namesUrl, setOf(nameIdA)) }
        val presence = presenceFromSnapshot(
            presenceSnapshot(avatarObject(1L, nameIdA, 5f)), ownId, presenceHead,
            names = cache.names,
        )
        presence.residents.size == 1 && presence.residents[0].nameResolved &&
            presence.residents[0].displayName == "Test Resident" &&
            presence.nameplates[0].text == "Test Resident"
    }

    // --- 48. M4 Touch input + thumbstick locomotion, step 6: the
    // VR keyboard's full symbol set (docs/M4-TOUCH-LOCOMOTION.md,
    // step 6). The symbols page (SYM / ABC toggle) carries the
    // 28 punctuation marks the letters page lacks, "~", and the
    // digits 1–9; the 5×7 font grew the 32 punctuation glyphs,
    // so the ".", "-", "_", "@" keys finally draw labels instead
    // of blank keys.
    fun kbSymKey(c: Char) = VrKeyboardLayout.symbolKeys.first { it.char == c }
    fun kbSymKeyByLabel(label: String) = VrKeyboardLayout.symbolKeys.first { it.label == label }
    check("font punctuation glyphs are all non-blank and distinct") {
        PUNCTUATION.length == 32 && PUNCTUATION.toSet().size == 32 &&
            PUNCTUATION.all { glyphRows(it).any { row -> row != 0 } } &&
            PUNCTUATION.map { glyphRows(it).toList() }.toSet().size == 32
    }
    check("font unknown characters still map to the blank space") {
        glyphRows('€').all { it == 0 } && glyphRows('\n').all { it == 0 } &&
            glyphRows('é').all { it == 0 } && glyphRows(' ').all { it == 0 }
    }
    check("font letters and digits are unchanged by the punctuation rows") {
        glyphRows('A').contentEquals(intArrayOf(0x0E, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11)) &&
            glyphRows('Z').contentEquals(intArrayOf(0x1F, 0x01, 0x02, 0x04, 0x08, 0x10, 0x1F)) &&
            glyphRows('0').contentEquals(intArrayOf(0x0E, 0x11, 0x13, 0x15, 0x19, 0x11, 0x0E)) &&
            glyphRows('9').contentEquals(intArrayOf(0x0E, 0x11, 0x11, 0x0F, 0x01, 0x02, 0x0C))
    }
    check("symbols layout rects are inside the panel and do not overlap") {
        val rects = VrKeyboardLayout.symbolKeys.map { it.rect } + VrKeyboardLayout.valueBox
        val inside = rects.all { r ->
            r.x >= 0f && r.y >= 0f && r.w > 0f && r.h > 0f &&
                r.x + r.w <= 1f && r.y + r.h <= 1f
        }
        var overlap = false
        for (i in rects.indices) {
            for (j in i + 1 until rects.size) {
                val a = rects[i]
                val b = rects[j]
                if (a.x < b.x + b.w && b.x < a.x + a.w &&
                    a.y < b.y + b.h && b.y < a.y + a.h
                ) overlap = true
            }
        }
        inside && !overlap
    }
    check("symbols keyAt hits each symbol key centre") {
        VrKeyboardLayout.symbolKeys.all { key ->
            val (u, v) = kbKeyCentre(key)
            VrKeyboardLayout.keyAt(u, v, true) == key
        }
    }
    check("symbols keyAt misses the gaps, the title, the value box, and the edges") {
        VrKeyboardLayout.keyAt(0.5f, 0.05f, true) == null &&
            VrKeyboardLayout.keyAt(0.5f, 0.15f, true) == null &&
            VrKeyboardLayout.keyAt(0.5f, 0.371f, true) == null &&
            VrKeyboardLayout.keyAt(0.5f, 0.23f, true) == null &&
            VrKeyboardLayout.keyAt(0.5f, 0.96f, true) == null &&
            VrKeyboardLayout.keyAt(0.01f, 0.01f, true) == null &&
            VrKeyboardLayout.keyAt(-0.1f, 0.5f, true) == null &&
            VrKeyboardLayout.keyAt(1.2f, 0.5f, true) == null &&
            VrKeyboardLayout.keyAt(Float.NaN, 0.5f, true) == null
    }
    check("every ASCII punctuation mark has a key on one page or the other") {
        PUNCTUATION.all { c ->
            VrKeyboardLayout.keys.any { it.char == c } ||
                VrKeyboardLayout.symbolKeys.any { it.char == c }
        }
    }
    check("the symbols page adds exactly the 28 marks the letters page lacks") {
        val lettersPunct = VrKeyboardLayout.keys.mapNotNull { it.char }
            .filter { it in PUNCTUATION }.toSet()
        val symbolsPunct = VrKeyboardLayout.symbolKeys.mapNotNull { it.char }
            .filter { it in PUNCTUATION }.toSet()
        lettersPunct == setOf('.', '-', '_', '@') &&
            (symbolsPunct - lettersPunct).size == 28 &&
            (symbolsPunct - lettersPunct).contains('~')
    }
    check("the symbols page carries digits 1-9, and 0 stays on the letters page") {
        ('1'..'9').all { d -> VrKeyboardLayout.symbolKeys.any { it.char == d } } &&
            VrKeyboardLayout.symbolKeys.none { it.char == '0' } &&
            VrKeyboardLayout.keys.any { it.char == '0' }
    }
    check("the bottom row is the same on both pages except the toggle label") {
        val lettersBottom = VrKeyboardLayout.keys.filter { it.rect.y > 0.78f }
        val symbolsBottom = VrKeyboardLayout.symbolKeys.filter { it.rect.y > 0.78f }
        lettersBottom.size == 7 && symbolsBottom.size == 7 &&
            lettersBottom.map { it.rect } == symbolsBottom.map { it.rect } &&
            kbKeyByLabel("SYM").label == "SYM" &&
            kbSymKeyByLabel("ABC").label == "ABC" &&
            kbKeyByLabel("SPACE").rect.w > 3f * kbKey('q').rect.w
    }
    check("MODE flips the page and back, and is a state-only press") {
        val kb = VrKeyboard()
        val mode = kbKeyByLabel("SYM")
        kb.press(mode) == null && kb.symbols &&
            kb.press(mode) == null && !kb.symbols
    }
    check("shift survives a page flip and a symbol press, then capitalises") {
        val kb = VrKeyboard()
        kb.press(kbKeyByLabel("SHIFT"))
        kb.press(kbKeyByLabel("SYM"))
        val flipped = kb.symbols && kb.shift
        val bang = kb.press(kbSymKey('!'))
        val kept = kb.shift && bang == VrKeyboardEdit.Char('!')
        kb.press(kbSymKeyByLabel("ABC"))
        val back = !kb.symbols && kb.shift
        val capital = kb.press(kbKey('a'))
        flipped && kept && back && capital == VrKeyboardEdit.Char('A') && !kb.shift
    }
    check("reset returns to the letters page and clears shift") {
        val kb = VrKeyboard()
        kb.press(kbKeyByLabel("SHIFT"))
        kb.press(kbKeyByLabel("SYM"))
        kb.reset()
        !kb.symbols && !kb.shift
    }
    check("symbol chars press through unchanged with shift armed") {
        val kb = VrKeyboard()
        kb.press(kbKeyByLabel("SHIFT"))
        kb.press(kbKeyByLabel("SYM"))
        kb.press(kbSymKey('!')) == VrKeyboardEdit.Char('!') && kb.shift &&
            kb.press(kbSymKey('?')) == VrKeyboardEdit.Char('?') && kb.shift
    }
    check("symbols render draws the '!' label inside its key") {
        val pixels = renderKeyboardPixels(
            VrKeyboardState(LoginFormField.USERNAME, symbols = true), 1024, 512,
        )
        val (x, y, w, h) = formRectPx(kbSymKey('!').rect, 1024, 512)
        formCount(pixels, 1024, x, y, w, h, 235, 240, 245) > 0
    }
    check("the '.' key label draws now, not a blank key") {
        val pixels = renderKeyboardPixels(VrKeyboardState(LoginFormField.USERNAME), 1024, 512)
        val (x, y, w, h) = formRectPx(kbKey('.').rect, 1024, 512)
        formCount(pixels, 1024, x, y, w, h, 235, 240, 245) > 0
    }
    check("the '@' key label draws on both pages") {
        val letters = renderKeyboardPixels(VrKeyboardState(LoginFormField.USERNAME), 1024, 512)
        val symbols = renderKeyboardPixels(
            VrKeyboardState(LoginFormField.USERNAME, symbols = true), 1024, 512,
        )
        val (x, y, w, h) = formRectPx(kbKey('@').rect, 1024, 512)
        formCount(letters, 1024, x, y, w, h, 235, 240, 245) > 0 &&
            formCount(symbols, 1024, x, y, w, h, 235, 240, 245) > 0
    }
    check("the ABC toggle wears the teal fill on the symbols page, SYM does not") {
        val abc = kbSymKeyByLabel("ABC")
        val x0 = (abc.rect.x * 1024).toInt()
        val y0 = (abc.rect.y * 512).toInt()
        val symbols = renderKeyboardPixels(
            VrKeyboardState(LoginFormField.USERNAME, symbols = true), 1024, 512,
        )
        val letters = renderKeyboardPixels(VrKeyboardState(LoginFormField.USERNAME), 1024, 512)
        formIs(formPx(symbols, 1024, x0 + 3, y0 + 3), 45, 212, 191) &&
            formIs(formPx(letters, 1024, x0 + 3, y0 + 3), 30, 41, 59)
    }
    check("symbols render keeps the border, the title, and the value") {
        val pixels = renderKeyboardPixels(
            VrKeyboardState(LoginFormField.USERNAME, "joe", symbols = true), 1024, 512,
        )
        val (x, y, w, h) = kbValueBoxPx()
        formIs(formPx(pixels, 1024, 0, 0), 45, 212, 191) &&
            formCount(pixels, 1024, 0, 19, 1024, 28, 235, 240, 245) > 0 &&
            formCount(pixels, 1024, x, y, w, h, 235, 240, 245) > 0
    }
    check("symbols render at a small size keeps the border and the title") {
        val pixels = renderKeyboardPixels(
            VrKeyboardState(LoginFormField.USERNAME, symbols = true), 256, 128,
        )
        formIs(formPx(pixels, 256, 0, 0), 45, 212, 191) &&
            formCount(pixels, 256, 0, 4, 256, 8, 235, 240, 245) > 0
    }
    check("the same rect is SHIFT on the letters page and '~' on the symbols page") {
        val tilde = kbSymKey('~')
        val (u, v) = kbKeyCentre(tilde)
        VrKeyboardLayout.keyAt(u, v, true) == tilde &&
            VrKeyboardLayout.keyAt(u, v, false) == kbKeyByLabel("SHIFT") &&
            VrKeyboardLayout.keyAt(u, v) == kbKeyByLabel("SHIFT")
    }
    check("DONE closes the keyboard from the symbols page too") {
        val kb = VrKeyboard()
        kb.press(kbKeyByLabel("SYM"))
        kb.press(kbSymKeyByLabel("DONE")) == VrKeyboardEdit.Done
    }

    // --- 49. M4 VR keyboard, step 7 — mid-field editing
    // (docs/M4-TOUCH-LOCOMOTION.md, step 7). Cursor keys on the
    // bottom row, insert / delete at the cursor, and the caret in
    // the value box (windowed so it stays visible on a long value).
    fun kbCursorKey(kind: VrKeyboardKeyKind) =
        VrKeyboardLayout.keys.first { it.kind == kind }
    fun kbSymCursorKey(kind: VrKeyboardKeyKind) =
        VrKeyboardLayout.symbolKeys.first { it.kind == kind }
    // The value-colour count in the caret's strip (3 wide x 21
    // tall at 1024x512) — 63 when the caret fills it, less when
    // only a glyph edge falls in it, 0 when it is empty.
    fun caretStripCount(value: String, cursor: Int, field: LoginFormField = LoginFormField.USERNAME): Int {
        val pixels = renderKeyboardPixels(
            VrKeyboardState(field, value, cursor = cursor), 1024, 512,
        )
        val (bx, by, bw, bh) = kbValueBoxPx()
        val scale = pxScale(3, 512)
        val padding = maxOf(2, (8 * 1024 + 512) / 1024)
        val maxChars = maxOf(0, (bw - 2 * padding) / (6 * scale))
        val at = cursor.coerceIn(0, value.length)
        val windowStart = maxOf(0, at - maxChars + 1)
        val caretX = bx + padding + (at - windowStart) * 6 * scale
        val caretY = by + (bh - 7 * scale) / 2
        return formCount(pixels, 1024, caretX, caretY, maxOf(2, scale), 7 * scale, 235, 240, 245)
    }
    check("cursor keys sit on the bottom row of both pages, SPACE narrows to three columns") {
        val left = kbCursorKey(VrKeyboardKeyKind.CURSOR_LEFT)
        val right = kbCursorKey(VrKeyboardKeyKind.CURSOR_RIGHT)
        val symLeft = kbSymCursorKey(VrKeyboardKeyKind.CURSOR_LEFT)
        val symRight = kbSymCursorKey(VrKeyboardKeyKind.CURSOR_RIGHT)
        left.label == "<" && right.label == ">" &&
            left.rect == symLeft.rect && right.rect == symRight.rect &&
            kbKeyByLabel("SPACE").rect.w > 3f * kbKey('q').rect.w &&
            kbKeyByLabel("SPACE").rect.w < 4f * kbKey('q').rect.w &&
            left.rect.x > kbKeyByLabel("SPACE").rect.x &&
            right.rect.x > left.rect.x &&
            kbKeyByLabel("SYM").rect.x > right.rect.x
    }
    check("cursor keyAt hits each cursor key centre on both pages") {
        VrKeyboardLayout.keys.filter {
            it.kind == VrKeyboardKeyKind.CURSOR_LEFT || it.kind == VrKeyboardKeyKind.CURSOR_RIGHT
        }.all { key ->
            val (u, v) = kbKeyCentre(key)
            VrKeyboardLayout.keyAt(u, v) == key &&
                VrKeyboardLayout.keyAt(u, v, true) == kbSymCursorKey(key.kind)
        }
    }
    check("cursor keys press to CursorLeft and CursorRight edits") {
        val kb = VrKeyboard()
        kb.press(kbCursorKey(VrKeyboardKeyKind.CURSOR_LEFT)) == VrKeyboardEdit.CursorLeft &&
            kb.press(kbCursorKey(VrKeyboardKeyKind.CURSOR_RIGHT)) == VrKeyboardEdit.CursorRight
    }
    check("cursor keys neither use nor clear shift") {
        val kb = VrKeyboard()
        kb.press(kbKeyByLabel("SHIFT"))
        kb.press(kbCursorKey(VrKeyboardKeyKind.CURSOR_LEFT)) == VrKeyboardEdit.CursorLeft && kb.shift &&
            kb.press(kbCursorKey(VrKeyboardKeyKind.CURSOR_RIGHT)) == VrKeyboardEdit.CursorRight && kb.shift &&
            kb.press(kbKey('a')) == VrKeyboardEdit.Char('A') && !kb.shift
    }
    check("a character inserts at the cursor, mid-field") {
        applyKeyboardEdit("joey", 2, VrKeyboardEdit.Char('e')) == KeyboardEditResult("joeey", 3) &&
            applyKeyboardEdit("ab", 0, VrKeyboardEdit.Char('x')) == KeyboardEditResult("xab", 1) &&
            applyKeyboardEdit("ab", 2, VrKeyboardEdit.Char('c')) == KeyboardEditResult("abc", 3) &&
            applyKeyboardEdit("", 0, VrKeyboardEdit.Char('a')) == KeyboardEditResult("a", 1)
    }
    check("backspace deletes the character before the cursor") {
        applyKeyboardEdit("abc", 2, VrKeyboardEdit.Backspace) == KeyboardEditResult("ac", 1) &&
            applyKeyboardEdit("abc", 3, VrKeyboardEdit.Backspace) == KeyboardEditResult("ab", 2) &&
            applyKeyboardEdit("abc", 0, VrKeyboardEdit.Backspace) == KeyboardEditResult("abc", 0) &&
            applyKeyboardEdit("", 0, VrKeyboardEdit.Backspace) == KeyboardEditResult("", 0)
    }
    check("cursor moves step one and clamp at the ends, text unchanged") {
        applyKeyboardEdit("abc", 1, VrKeyboardEdit.CursorLeft) == KeyboardEditResult("abc", 0) &&
            applyKeyboardEdit("abc", 0, VrKeyboardEdit.CursorLeft) == KeyboardEditResult("abc", 0) &&
            applyKeyboardEdit("abc", 2, VrKeyboardEdit.CursorRight) == KeyboardEditResult("abc", 3) &&
            applyKeyboardEdit("abc", 3, VrKeyboardEdit.CursorRight) == KeyboardEditResult("abc", 3)
    }
    check("a cursor outside the text clamps into it first") {
        applyKeyboardEdit("ab", 99, VrKeyboardEdit.Char('c')) == KeyboardEditResult("abc", 3) &&
            applyKeyboardEdit("ab", -5, VrKeyboardEdit.Char('c')) == KeyboardEditResult("cab", 1) &&
            applyKeyboardEdit("ab", 99, VrKeyboardEdit.CursorLeft) == KeyboardEditResult("ab", 1)
    }
    check("DONE carries no text change at a cursor") {
        applyKeyboardEdit("abc", 1, VrKeyboardEdit.Done) == null
    }
    check("the end-of-field overload still appends and drops the last, and cursor moves change nothing") {
        applyKeyboardEdit("jo", VrKeyboardEdit.Char('e')) == "joe" &&
            applyKeyboardEdit("abc", VrKeyboardEdit.Backspace) == "ab" &&
            applyKeyboardEdit("abc", VrKeyboardEdit.CursorLeft) == "abc" &&
            applyKeyboardEdit("abc", VrKeyboardEdit.CursorRight) == "abc"
    }
    check("cursorOf reads the snapshot cursor, defaults to the end, and clamps") {
        val snapshot = LoginFormState(
            username = "joe",
            cursors = mapOf(LoginFormField.USERNAME to 1, LoginFormField.PASSWORD to 99),
        )
        snapshot.cursorOf(LoginFormField.USERNAME) == 1 &&
            snapshot.cursorOf(LoginFormField.GRID) == 4 &&
            snapshot.cursorOf(LoginFormField.PASSWORD) == 0
    }
    check("the caret draws at the cursor in the value box") {
        caretStripCount("joe", 1) == 63 &&
            caretStripCount("joe", 0) == 63 &&
            caretStripCount("joe", 3) == 63
    }
    check("the caret draws for an empty value") {
        caretStripCount("", 0) == 63
    }
    check("the caret draws between the password squares") {
        caretStripCount("ab", 1, LoginFormField.PASSWORD) == 63
    }
    check("a long value windows to the caret at the end") {
        caretStripCount("a".repeat(100), 100) == 63
    }
    check("a long value with the cursor at the start keeps the caret at the start") {
        caretStripCount("a".repeat(100), 0) == 63
    }
    check("a cursor outside the value clamps in the render") {
        caretStripCount("joe", 99) == 63 &&
            caretStripCount("joe", -5) == 63
    }

    // --- 50. M3 .anim joint constraints (trunk Phase 1 solver,
    // docs/M3-ANIM-CONSTRAINTS.md). The trunk's AnimConstraintsTest
    // ported as harness checks: the solver was parsed-but-unconsumed
    // until trunk e62cc9fb, and the skinned Bento mesh now honours
    // it through AvatarRig.computePose.
    fun approxF1(a: Float, b: Float, eps: Float = 1e-4f) = kotlin.math.abs(a - b) <= eps
    fun constraint50(
        chainLength: Int = 1,
        type: Int = AnimConstraints.CONSTRAINT_TYPE_POINT,
        sourceVolume: String = "B",
        sourceOffset: Vec3 = Vec3.ZERO,
        targetVolume: String = "R",
        targetOffset: Vec3 = Vec3.ZERO,
        easeInStart: Float = 0f,
        easeInStop: Float = 1f,
        easeOutStart: Float = 9f,
        easeOutStop: Float = 10f,
    ) = KeyframeAnim.AnimConstraint(
        chainLength = chainLength,
        constraintType = type,
        sourceVolume = sourceVolume,
        sourceOffset = sourceOffset,
        targetVolume = targetVolume,
        targetOffset = targetOffset,
        targetDir = Vec3.ZERO,
        easeInStart = easeInStart,
        easeInStop = easeInStop,
        easeOutStart = easeOutStart,
        easeOutStop = easeOutStop,
    )
    // A straight 3-joint chain on the X axis: R at the origin, A at
    // x=1, B at x=2.
    val chainJoints50 = listOf(
        AvatarRig.JointDef("R", null, Vec3.ZERO),
        AvatarRig.JointDef("A", "R", Vec3(1f, 0f, 0f)),
        AvatarRig.JointDef("B", "A", Vec3(1f, 0f, 0f)),
    )
    val chainOffsets50 = Array(chainJoints50.size) { chainJoints50[it].pos }
    fun fk50(
        joints: List<AvatarRig.JointDef>,
        offsets: Array<Vec3>,
        rotations: Map<String, Quat>,
        extraPositions: Map<String, Vec3> = emptyMap(),
    ): Pair<Array<Vec3>, Array<Quat>> {
        val idx = joints.withIndex().associate { it.value.name to it.index }
        val pos = Array(joints.size) { Vec3.ZERO }
        val rot = Array(joints.size) { Quat.IDENTITY }
        for ((i, j) in joints.withIndex()) {
            val lr = rotations[j.name] ?: Quat.IDENTITY
            val off = offsets[i] + (extraPositions[j.name] ?: Vec3.ZERO)
            val p = j.parent?.let { idx[it] }
            if (p == null) {
                pos[i] = off
                rot[i] = lr
            } else {
                pos[i] = pos[p] + rot[p].rotate(off)
                rot[i] = rot[p] * lr
            }
        }
        return pos to rot
    }
    fun solve50(
        joints: List<AvatarRig.JointDef>,
        offsets: Array<Vec3>,
        rotations: Map<String, Quat>,
        applications: List<AnimConstraints.ConstraintApplication>,
    ): AnimConstraints.SolvedConstraints {
        val (worldPos, worldRot) = fk50(joints, offsets, rotations)
        return AnimConstraints.apply(joints, offsets, rotations, worldPos, worldRot, applications) { rots, extras ->
            fk50(joints, offsets, rots, extras)
        }
    }
    fun dist50(a: Vec3, b: Vec3): Float = (a - b).length()
    check("constraint weight follows the ease windows") {
        val c = constraint50(easeInStart = 1f, easeInStop = 2f, easeOutStart = 8f, easeOutStop = 9f)
        approxF1(AnimConstraints.constraintWeight(c, 0.5f), 0f, 1e-6f) &&
            approxF1(AnimConstraints.constraintWeight(c, 1.5f), 0.5f, 1e-6f) &&
            approxF1(AnimConstraints.constraintWeight(c, 5f), 1f, 1e-6f) &&
            approxF1(AnimConstraints.constraintWeight(c, 8.5f), 0.5f, 1e-6f) &&
            approxF1(AnimConstraints.constraintWeight(c, 9.5f), 0f, 1e-6f)
    }
    check("constraint weight with easeOutStop == 0 matches the viewer quirk") {
        val c = constraint50(easeInStart = 0f, easeInStop = 0f, easeOutStart = 0f, easeOutStop = 0f)
        approxF1(AnimConstraints.constraintWeight(c, 0.5f), 0f, 1e-6f) &&
            approxF1(AnimConstraints.constraintWeight(c, 0f), 1f, 1e-6f)
    }
    check("shortest arc is a quarter turn about Z") {
        val q = AnimConstraints.shortestArc(Vec3(1f, 0f, 0f), Vec3(0f, 1f, 0f))
        approxF1(q.z, 0.70710677f, 1e-5f) && approxF1(q.w, 0.70710677f, 1e-5f) &&
            approxV(q.rotate(Vec3(1f, 0f, 0f)), Vec3(0f, 1f, 0f), 1e-5f)
    }
    check("shortest arc is identity for parallel vectors and flips opposite ones") {
        AnimConstraints.shortestArc(Vec3(1f, 0f, 0f), Vec3(2f, 0f, 0f)) == Quat.IDENTITY &&
            approxV(
                AnimConstraints.shortestArc(Vec3(1f, 0f, 0f), Vec3(-1f, 0f, 0f)).rotate(Vec3(1f, 0f, 0f)),
                Vec3(-1f, 0f, 0f), 1e-5f,
            )
    }
    check("a chain constraint rotates the root and preserves the end joint's world orientation") {
        val app = AnimConstraints.ConstraintApplication(
            constraint50(easeInStart = 0f, easeInStop = 1f, easeOutStart = 9f, easeOutStop = 10f).copy(
                sourceVolume = "B",
                targetVolume = "R",
                targetOffset = Vec3(0f, 2f, 0f),
            ),
            sampleTimeSec = 5f,
        )
        val solved = solve50(chainJoints50, chainOffsets50, emptyMap(), listOf(app))
        val rootRot = solved.rotations.getValue("R")
        val endRot = solved.rotations.getValue("A")
        val (finalPos, finalRot) = fk50(chainJoints50, chainOffsets50, solved.rotations, solved.positions)
        approxF1(rootRot.z, 0.70710677f) && approxF1(rootRot.w, 0.70710677f) &&
            approxF1(endRot.z, -0.70710677f) && approxF1(endRot.w, 0.70710677f) &&
            approxF1(finalRot[1].x, 0f) && approxF1(finalRot[1].y, 0f) &&
            approxF1(finalRot[1].z, 0f) && approxF1(finalRot[1].w, 1f) &&
            approxF1(dist50(finalPos[2], Vec3(0f, 2f, 0f)), sqrt(2f), 1e-3f) &&
            dist50(finalPos[2], Vec3(0f, 2f, 0f)) < 2f
    }
    check("a chainLength-0 constraint moves the source joint by the exact delta") {
        val app = AnimConstraints.ConstraintApplication(
            constraint50(chainLength = 0, sourceVolume = "A", targetVolume = "B"),
            sampleTimeSec = 5f,
        )
        val solved = solve50(chainJoints50, chainOffsets50, emptyMap(), listOf(app))
        solved.positions.getValue("A") == Vec3(1f, 0f, 0f) && solved.rotations.isEmpty()
    }
    check("a chainLength-0 delta is converted to the parent space") {
        val rots = mapOf("R" to Quat(0f, 0f, 0.70710677f, 0.70710677f))
        val app = AnimConstraints.ConstraintApplication(
            constraint50(chainLength = 0, sourceVolume = "A", targetVolume = "B"),
            sampleTimeSec = 5f,
        )
        val solved = solve50(chainJoints50, chainOffsets50, rots, listOf(app))
        val (finalPos, _) = fk50(chainJoints50, chainOffsets50, solved.rotations, solved.positions)
        approxF1(solved.positions.getValue("A").x, 1f) &&
            approxF1(solved.positions.getValue("A").y, 0f) &&
            approxF1(finalPos[1].x, 0f) && approxF1(finalPos[1].y, 2f)
    }
    check("an unreachable target applies nothing") {
        val app = AnimConstraints.ConstraintApplication(
            constraint50(sourceVolume = "B", targetVolume = "R", targetOffset = Vec3(0f, 10f, 0f)),
            sampleTimeSec = 5f,
        )
        val solved = solve50(chainJoints50, chainOffsets50, emptyMap(), listOf(app))
        solved.rotations.isEmpty() && solved.positions.isEmpty()
    }
    check("invalid constraints are skipped without touching the pose") {
        val apps = listOf(
            AnimConstraints.ConstraintApplication(constraint50(sourceVolume = "NOPE"), 5f),
            AnimConstraints.ConstraintApplication(constraint50(targetVolume = "NOPE"), 5f),
            AnimConstraints.ConstraintApplication(constraint50(type = 2), 5f),
            AnimConstraints.ConstraintApplication(constraint50(chainLength = 4), 5f),
            AnimConstraints.ConstraintApplication(constraint50(targetVolume = "GROUND"), 5f),
            AnimConstraints.ConstraintApplication(constraint50(easeInStart = 6f), 5f),
        )
        val solved = solve50(chainJoints50, chainOffsets50, emptyMap(), apps)
        solved.rotations.isEmpty() && solved.positions.isEmpty()
    }
    check("the decoder reads one constraint record") {
        val base = KeyframeAnim(
            version = 1, subVersion = 0, basePriority = 4, duration = 10f,
            emoteName = "", loopInPoint = 0f, loopOutPoint = 10f, loop = false,
            easeInDuration = 0f, easeOutDuration = 0f, handPose = 0, joints = emptyList(),
        )
        val encoded = AnimDecoder.encode(base)
        val buf = ByteBuffer.allocate(encoded.size + 86).order(ByteOrder.LITTLE_ENDIAN)
        buf.put(encoded, 0, encoded.size - 4)
        buf.putInt(1)
        buf.put(2)
        buf.put(1)
        val srcVol = ByteArray(16)
        "L_HAND".toByteArray(Charsets.UTF_8).copyInto(srcVol)
        buf.put(srcVol)
        buf.putFloat(0.01f); buf.putFloat(0.05f); buf.putFloat(0f)
        val tgtVol = ByteArray(16)
        "R_HAND".toByteArray(Charsets.UTF_8).copyInto(tgtVol)
        buf.put(tgtVol)
        buf.putFloat(0.01f); buf.putFloat(-0.05f); buf.putFloat(0f)
        buf.putFloat(0f); buf.putFloat(0f); buf.putFloat(1f)
        buf.putFloat(0f); buf.putFloat(1f); buf.putFloat(9f); buf.putFloat(10f)
        val decoded = AnimDecoder.decode(buf.array())
        decoded.constraints.size == 1 &&
            decoded.constraints[0].let { c ->
                c.chainLength == 2 &&
                    c.constraintType == AnimConstraints.CONSTRAINT_TYPE_PLANE &&
                    c.sourceVolume == "L_HAND" && c.targetVolume == "R_HAND" &&
                    approxF1(c.sourceOffset.x, 0.01f, 1e-6f) &&
                    approxF1(c.sourceOffset.y, 0.05f, 1e-6f) &&
                    approxF1(c.targetOffset.y, -0.05f, 1e-6f) &&
                    approxF1(c.easeInStop, 1f, 1e-6f) &&
                    approxF1(c.easeOutStop, 10f, 1e-6f)
            }
    }
    check("the player collects live constraints with their sample time") {
        val anim = KeyframeAnim(
            version = 1, subVersion = 0, basePriority = 4, duration = 10f,
            emoteName = "", loopInPoint = 0f, loopOutPoint = 10f, loop = false,
            easeInDuration = 0f, easeOutDuration = 0f, handPose = 0,
            joints = emptyList(),
            constraints = listOf(constraint50(sourceVolume = "L_HAND", targetVolume = "CHEST")),
        )
        val id = UUID.randomUUID()
        val player = AnimationPlayer()
        player.syncActive(listOf(id), 0f)
        val pose = player.evaluate(5f) { if (it == id) anim else null }
        pose.constraints.size == 1 &&
            approxF1(pose.constraints[0].sampleTimeSec, 5f, 1e-6f) &&
            pose.constraints[0].constraint.sourceVolume == "L_HAND"
    }
    check("computePose moves a constrained hand toward its target, deterministically") {
        val c = constraint50(
            chainLength = 2,
            sourceVolume = "L_HAND",
            targetVolume = "CHEST",
        )
        val withConstraint = AvatarRig.computePose(
            avatarScaleZ = AvatarRig.REST_HEIGHT,
            motion = AvatarMotionPose.STAND,
            blendedPose = BlendedPose(
                constraints = listOf(AnimConstraints.ConstraintApplication(c, 5f)),
            ),
        )
        val without = AvatarRig.computePose(
            avatarScaleZ = AvatarRig.REST_HEIGHT,
            motion = AvatarMotionPose.STAND,
        )
        val chest = without.jointPosition("CHEST")
        val before = dist50(without.jointPosition("L_HAND"), chest)
        val after = dist50(withConstraint.jointPosition("L_HAND"), chest)
        val again = AvatarRig.computePose(
            avatarScaleZ = AvatarRig.REST_HEIGHT,
            motion = AvatarMotionPose.STAND,
            blendedPose = BlendedPose(
                constraints = listOf(AnimConstraints.ConstraintApplication(c, 5f)),
            ),
        )
        after < before && before != after &&
            again.jointPosition("L_HAND") == withConstraint.jointPosition("L_HAND")
    }

    // --- 51. M3 render core: the trunk's 3D-backend-selector
    // re-vendor (trunk head 98b61e9e, docs/M3-RENDER-CORE.md).
    // Geometry.packVertices pools its SurfaceOrientation scratch
    // through the new NativeBufferPool instead of allocating five
    // direct buffers per mesh/skin update, and GpuTextures paces
    // uploads through the new TextureUploadBudget (8 uploads +
    // 4 MiB per frame). The trunk's FilamentSharedCoreTest
    // assertions ported as harness checks.
    check("render-core NativeBufferPool blob sha") {
        val bytes = File(seed, "app/src/main/kotlin/app/linkpoint/viewer/world/NativeBufferPool.kt").readBytes()
        gitBlobSha(bytes) == "6114538a2642fd4f976e932d03fbd1214cb853d6"
    }
    check("pool buckets power-of-two slabs and reuses them") {
        val pool = NativeBufferPool(
            minSlabBytes = 1024,
            maxRetainedSlabBytes = 16 * 1024,
            maxTotalRetainedBytes = 32 * 1024L,
        )
        val first = pool.acquire(1500)
        val firstDirect = first.isDirect && first.capacity() == 2048 && first.limit() == 1500 &&
            pool.hitCount == 0L && pool.missCount == 1L
        pool.release(first)
        val pooled = pool.pooledCount == 1 && pool.pooledBytes == 2048L
        val second = pool.acquire(1800)
        firstDirect && pooled && second === first && second.limit() == 1800 &&
            pool.hitCount == 1L && pool.missCount == 1L && pool.pooledCount == 0
    }
    check("pool bypasses oversized slabs and evicts on cap") {
        val pool = NativeBufferPool(
            minSlabBytes = 1024,
            maxRetainedSlabBytes = 4096,
            maxTotalRetainedBytes = 4096L,
        )
        val oversized = pool.acquire(8192)
        val oversizedOk = oversized.capacity() == 8192 && pool.oversizedAllocations == 1L
        pool.release(oversized)
        val dropped = pool.pooledCount == 0
        val slabA = pool.acquire(4096)
        val slabB = pool.acquire(2048)
        pool.release(slabA)
        val afterA = pool.pooledBytes == 4096L
        pool.release(slabB)
        val evicted = pool.pooledBytes <= 4096L && pool.pooledBytes == 2048L
        pool.clear()
        oversizedOk && dropped && afterA && evicted &&
            pool.pooledCount == 0 && pool.pooledBytes == 0L
    }
    check("pool withScratch releases even on exception") {
        val pool = NativeBufferPool(minSlabBytes = 1024, maxRetainedSlabBytes = 8192, maxTotalRetainedBytes = 16384L)
        val thrown = runCatching {
            pool.withScratch(1200) { buf ->
                if (buf.limit() != 1200) throw AssertionError("limit")
                throw IllegalStateException("boom")
            }
        }.exceptionOrNull()
        thrown is IllegalStateException && pool.pooledCount == 1 && pool.pooledBytes == 2048L
    }
    check("upload budget enforces count and byte caps without starving large textures") {
        val budget = TextureUploadBudget(
            maxUploadsPerFrame = 4,
            maxPreloadUploadsPerFrame = 2,
            maxBytesPerFrame = 2L * 1024L * 1024L,
        )
        budget.beginFrame()
        // A single 4 MiB texture must still be admitted when
        // uploadsThisFrame == 0 so it never starves.
        val firstAdmits = budget.canUpload(4L * 1024L * 1024L)
        budget.recordUpload(4L * 1024L * 1024L)
        val afterLarge = !budget.canUpload(1024L) && !budget.canPreload(1024L)
        budget.markDeferred()
        val deferred = budget.deferredThisFrame
        // Reset next frame and verify preload & count caps.
        budget.beginFrame()
        val reset = !budget.deferredThisFrame && budget.canPreload(256L * 1024L)
        budget.recordUpload(256L * 1024L)
        val preloadOneLeft = budget.canPreload(256L * 1024L)
        budget.recordUpload(256L * 1024L)
        val preloadCapped = !budget.canPreload(256L * 1024L)
        val foregroundStillOpen = budget.canUpload(256L * 1024L)
        firstAdmits && afterLarge && deferred && reset && preloadOneLeft && preloadCapped && foregroundStillOpen
    }
    check("upload budget defaults are 8 uploads and 4 MiB a frame") {
        TextureUploadBudget.DEFAULT_MAX_UPLOADS_PER_FRAME == 8 &&
            TextureUploadBudget.DEFAULT_MAX_PRELOAD_UPLOADS_PER_FRAME == 4 &&
            TextureUploadBudget.DEFAULT_MAX_BYTES_PER_FRAME == 4L * 1024L * 1024L &&
            TextureUploadBudget().let { budget ->
                budget.beginFrame()
                budget.canUpload(4L * 1024L * 1024L)
            }
    }
    check("Geometry.releaseScratchBuffers is a safe no-op when empty") {
        Geometry.releaseScratchBuffers()
        Geometry.releaseScratchBuffers()
        true
    }

    // --- 52. M3 pose calibration: the grid-facing yaw re-bases
    // onto the wearer's facing (docs/M3-CALIBRATION.md).
    check("calibration NONE is zero, unset, and an identity") {
        PoseCalibration.NONE == PoseCalibration(0f) &&
            !PoseCalibration.NONE.isSet &&
            PoseCalibration.NONE.degrees() == 0 &&
            PoseCalibration.NONE.apply(1f) == 1f
    }
    check("calibration from a head yaw zeroes that facing") {
        val cal = PoseCalibration.calibrate((PI / 2).toFloat())
        cal.isSet && approx(cal.yawOffsetRadians.toDouble(), -PI / 2, 1e-6) &&
            approx(cal.apply((PI / 2).toFloat()).toDouble(), 0.0, 1e-6) &&
            approx(cal.apply(0f).toDouble(), -PI / 2, 1e-6)
    }
    check("calibration wraps across the plus-minus-pi seam") {
        val cal = PoseCalibration.calibrate((170f * PI / 180f).toFloat())
        approx(cal.apply((-170f * PI / 180f).toFloat()).toDouble(), 20f * PI / 180f, 1e-6)
    }
    check("calibration fromHead reads the head rotation's yaw") {
        val cal = PoseCalibration.fromHead(yawQuat((PI / 4).toFloat()))
        approx(cal.yawOffsetRadians.toDouble(), -PI / 4, 1e-6)
    }
    check("calibration degrees round to whole degrees") {
        PoseCalibration.calibrate(-0.5f).degrees() == 29 &&
            PoseCalibration.calibrate((PI / 2).toFloat()).degrees() == -90
    }
    check("egress calibration zeroes the calibrated body yaw and leaves the head relative") {
        val frame = poseFrame((PI / 2).toFloat(), 0f)
        val rotations = PoseAgentUpdate.poseRotations(
            frame.pose, calibration = PoseCalibration.calibrate((PI / 2).toFloat()),
        ) ?: return@check false
        approx(rotations.first.toDouble(), 0.0, 1e-3) &&
            approx(rotations.second.z.toDouble(), -0.707107, 1e-3)
    }
    check("egress calibration composes with the snap-turn offset") {
        val frame = poseFrame((PI / 2).toFloat(), 0f)
        val rotations = PoseAgentUpdate.poseRotations(
            frame.pose,
            yawOffsetRadians = (PI / 6).toFloat(),
            calibration = PoseCalibration.calibrate((PI / 2).toFloat()),
        ) ?: return@check false
        approx(rotations.first.toDouble(), PI / 6, 1e-3) &&
            approx(rotations.second.z.toDouble(), -0.866025, 1e-3)
    }
    check("egress calibration on the wire carries a zero body yaw") {
        val frame = poseFrame((PI / 2).toFloat(), 0f)
        val posed = PoseAgentUpdate.agentUpdateWithPose(
            egressAgentId, egressSessionId, 128f, 128f, 30f,
            calibration = PoseCalibration.calibrate((PI / 2).toFloat()),
            pose = frame.pose,
        ) ?: return@check false
        val (body, head) = agentUpdateQuats(posed) ?: return@check false
        approx(body[2].toDouble(), 0.0, 1e-3) && approx(head[2].toDouble(), -0.707107, 1e-3)
    }
    check("egress no calibration is the same update as before") {
        val frame = poseFrame((PI / 2).toFloat(), 0f)
        val plain = PoseAgentUpdate.agentUpdateWithPose(
            egressAgentId, egressSessionId, 128f, 128f, 30f, pose = frame.pose,
        ) ?: return@check false
        val withNone = PoseAgentUpdate.agentUpdateWithPose(
            egressAgentId, egressSessionId, 128f, 128f, 30f,
            calibration = PoseCalibration.NONE, pose = frame.pose,
        ) ?: return@check false
        plain.body.contentEquals(withNone.body)
    }
    check("egress connect sends calibrated posed AgentUpdates") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val frame = poseFrame((PI / 2).toFloat(), 0f)
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            poseSource = { frame }, poseClock = { 1_000_000_000L },
            calibrationSource = { PoseCalibration.calibrate((PI / 2).toFloat()) },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        val updates = created[0].sent.filter { it.id == Msg.AgentUpdate }
            .mapNotNull { agentUpdateQuats(it) }
        val ok = result is RegionConnectResult.Connected && rc.agentUpdatesWithPose >= 1 &&
            updates.isNotEmpty() && updates.all { (body, head) ->
                approx(body[2].toDouble(), 0.0, 1e-3) && approx(head[2].toDouble(), -0.707107, 1e-3)
            }
        rc.disconnect(); scope.cancel()
        ok
    }
    check("capture calibrate row is inside the panel and does not overlap") {
        val rects = listOf(
            CaptureSettingsLayout.eyeBonesRow,
            CaptureSettingsLayout.eyeLookAtRow,
            CaptureSettingsLayout.faceRow,
            CaptureSettingsLayout.calibrateRow,
            CaptureSettingsLayout.doneButton,
        )
        val inside = rects.all { r ->
            r.x >= 0f && r.y >= 0f && r.w > 0f && r.h > 0f &&
                r.x + r.w <= 1f && r.y + r.h <= 1f
        }
        var overlap = false
        for (i in rects.indices) {
            for (j in i + 1 until rects.size) {
                val a = rects[i]
                val b = rects[j]
                if (a.x < b.x + b.w && b.x < a.x + a.w &&
                    a.y < b.y + b.h && b.y < a.y + a.h
                ) overlap = true
            }
        }
        inside && !overlap
    }
    check("capture render shows the calibration state") {
        val unset = renderCaptureSettingsPixels(CaptureSettingsState(), 1024, 512)
        val set = renderCaptureSettingsPixels(
            CaptureSettingsState(calibration = PoseCalibration.calibrate((PI / 2).toFloat())),
            1024, 512,
        )
        unset.size == 1024 * 512 * 4 && set.size == 1024 * 512 * 4 &&
            !unset.contentEquals(set)
    }

    // --- 53. M2 follow-up: the status line follows region
    // crossings (docs/M2-REGION-CROSSING.md) — the re-enter
    // reports each new region (and each failure) through
    // onRegionChanged, and the activity rewrites its status
    // line from it instead of naming the login region forever.
    check("crossing status text names the new region and the crossing count") {
        val region = RegionInfo(
            name = "Test Region", simAccess = 0, waterHeight = 20f,
            regionHandle = 987654322L,
            position = floatArrayOf(200f, 200f, 30f), lookAt = floatArrayOf(1f, 0f, 0f),
        )
        regionChangeStatusText("Test Avatar", RegionChange.Crossed(region, 1)) ==
            "Logged in as Test Avatar — crossed into Test Region (region 987654322) — crossing 1."
    }
    check("crossing status text never invents a blank region name") {
        val region = RegionInfo(
            name = "", simAccess = 0, waterHeight = 20f,
            regionHandle = 987654322L,
            position = floatArrayOf(200f, 200f, 30f), lookAt = floatArrayOf(1f, 0f, 0f),
        )
        regionChangeStatusText("Test Avatar", RegionChange.Crossed(region, 1)) ==
            "Logged in as Test Avatar — crossed into the next region (region 987654322) — crossing 1."
    }
    check("crossing status text reports a failed crossing and the reconnect") {
        regionChangeStatusText(
            "Test Avatar",
            RegionChange.Failed(
                "Crossing into the next region failed: " +
                    "The simulator did not complete the handshake in 0.2 seconds",
            ),
        ) == "Logged in as Test Avatar — Crossing into the next region failed: " +
            "The simulator did not complete the handshake in 0.2 seconds (log in again to reconnect)."
    }
    check("connect re-enter reports the new region to the status listener") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val changes = java.util.concurrent.CopyOnWriteArrayList<RegionChange>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            onRegionChanged = { changes += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.CrossedRegion,
            crossedRegionBody(
                "10.0.0.2", 9001, 555L, "http://10.0.0.2:9000/seed",
                floatArrayOf(200f, 200f, 30f), floatArrayOf(0f, 1f, 0f),
            ),
        )
        var reentered = false
        runBlocking {
            for (i in 0 until 100) {
                if (created.size == 2 && rc.state == RegionConnectState.CONNECTED &&
                    rc.region?.regionHandle == 987654322L
                ) { reentered = true; break }
                kotlinx.coroutines.delay(50)
            }
        }
        val first = changes.firstOrNull() as? RegionChange.Crossed
        val ok = result is RegionConnectResult.Connected && reentered &&
            changes.size == 1 && first != null &&
            first.region.name == "Test Region" &&
            first.region.regionHandle == 987654322L && first.crossingCount == 1
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect chained crossing reports each region to the status listener") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val changes = java.util.concurrent.CopyOnWriteArrayList<RegionChange>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            onRegionChanged = { changes += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.CrossedRegion,
            crossedRegionBody(
                "10.0.0.2", 9001, 555L, "http://10.0.0.2:9000/seed",
                floatArrayOf(200f, 200f, 30f), floatArrayOf(0f, 1f, 0f),
            ),
        )
        var second = false
        runBlocking {
            for (i in 0 until 100) {
                if (created.size == 2 && rc.state == RegionConnectState.CONNECTED &&
                    rc.region?.regionHandle == 987654322L
                ) { second = true; break }
                kotlinx.coroutines.delay(50)
            }
        }
        created[1].emitReceived(
            Msg.CrossedRegion,
            crossedRegionBody(
                "10.0.0.3", 9002, 777L, "http://10.0.0.3:9000/seed",
                floatArrayOf(10f, 10f, 30f), floatArrayOf(1f, 0f, 0f),
            ),
        )
        var third = false
        runBlocking {
            for (i in 0 until 100) {
                if (created.size == 3 && rc.state == RegionConnectState.CONNECTED &&
                    rc.region?.regionHandle == 987654323L
                ) { third = true; break }
                kotlinx.coroutines.delay(50)
            }
        }
        val first = changes.getOrNull(0) as? RegionChange.Crossed
        val secondChange = changes.getOrNull(1) as? RegionChange.Crossed
        val ok = result is RegionConnectResult.Connected && second && third &&
            changes.size == 2 && first != null && secondChange != null &&
            first.region.regionHandle == 987654322L && first.crossingCount == 1 &&
            secondChange.region.regionHandle == 987654323L && secondChange.crossingCount == 2
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect failed re-enter reports the failure to the status listener") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val factory: (CoroutineScope, String, Int) -> RegionCircuit = { _, h, p ->
            val mode = if (created.isEmpty()) FakeRegionCircuit.ReplyMode.NORMAL
                else FakeRegionCircuit.ReplyMode.SILENT
            FakeRegionCircuit(mode, h, p, 987654321L + created.size).also { created += it }
        }
        val changes = java.util.concurrent.CopyOnWriteArrayList<RegionChange>()
        val rc = RegionConnect(
            feedSession(), scope, factory, handshakeTimeoutMs = 200,
            onRegionChanged = { changes += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.CrossedRegion,
            crossedRegionBody(
                "10.0.0.2", 9001, 555L, "http://10.0.0.2:9000/seed",
                floatArrayOf(200f, 200f, 30f), floatArrayOf(0f, 1f, 0f),
            ),
        )
        var failed = false
        runBlocking {
            for (i in 0 until 60) {
                if (rc.state == RegionConnectState.FAILED) { failed = true; break }
                kotlinx.coroutines.delay(50)
            }
        }
        val reason = "Crossing into the next region failed: " +
            "The simulator did not complete the handshake in 0.2 seconds"
        val change = changes.firstOrNull() as? RegionChange.Failed
        val ok = result is RegionConnectResult.Connected && failed &&
            changes.size == 1 && change != null && change.reason == reason
        scope.cancel()
        ok
    }
    check("connect with no crossing never calls the status listener") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val changes = java.util.concurrent.CopyOnWriteArrayList<RegionChange>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            onRegionChanged = { changes += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        runBlocking { kotlinx.coroutines.delay(300) }
        val ok = result is RegionConnectResult.Connected && changes.isEmpty()
        rc.disconnect(); scope.cancel()
        ok
    }

    // --- 54. Gradle build groundwork (docs/GRADLE-BUILD.md) —
    // the pinned SDK levels against the platforms installed on
    // this VM, and the daemon flags carrying the Dec 4 IPv4-stack
    // fix without which the daemon never accepts connections.
    check("gradle pinned levels buildable on this VM") {
        GradleSdkLevels(37, 35, 29, setOf(34, 36, 37)).buildable
    }
    check("gradle compileSdk 35 not installed fails") {
        val levels = GradleSdkLevels(35, 35, 29, setOf(34, 36, 37))
        !levels.buildable && levels.problems().size == 2 &&
            levels.problems().all { "35" in it }
    }
    check("gradle lower targetSdk than compileSdk is legal") {
        GradleSdkLevels(36, 34, 29, setOf(34, 36, 37)).buildable
    }
    check("gradle targetSdk newer than compileSdk fails") {
        val levels = GradleSdkLevels(36, 37, 29, setOf(34, 36, 37))
        !levels.buildable && levels.problems().any { "newer than compileSdk" in it }
    }
    check("gradle minSdk newer than targetSdk fails") {
        val levels = GradleSdkLevels(36, 36, 37, setOf(34, 36, 37))
        !levels.buildable && levels.problems().any { "minSdk" in it }
    }
    check("gradle compileSdk below the AGP floor fails") {
        val levels = GradleSdkLevels(33, 33, 29, setOf(33, 34, 36, 37))
        !levels.buildable && levels.problems().any { "floor" in it }
    }
    check("gradle daemon flags carry the IPv4-stack fix") {
        GradleDaemonConfig("-Xmx2g -Dfile.encoding=UTF-8 -Djava.net.preferIPv4Stack=true").prefersIPv4
    }
    check("gradle daemon flags without the fix do not prefer IPv4") {
        !GradleDaemonConfig("-Xmx2g -Dfile.encoding=UTF-8").prefersIPv4
    }
    check("gradle daemon heap parses -Xmx2g as 2048 MiB") {
        GradleDaemonConfig("-Xmx2g -Djava.net.preferIPv4Stack=true").maxHeapMb == 2048
    }
    check("gradle daemon heap parses -Xmx512m and absent as 512 and null") {
        GradleDaemonConfig("-Xmx512m").maxHeapMb == 512 &&
            GradleDaemonConfig("-Djava.net.preferIPv4Stack=true").maxHeapMb == null
    }
    check("gradle seed pins compileSdk 37 targetSdk 35 minSdk 29") {
        val build = File(seed, "app/build.gradle.kts").readText()
        Regex("compileSdk = 37").containsMatchIn(build) &&
            Regex("targetSdk = 35").containsMatchIn(build) &&
            Regex("minSdk = 29").containsMatchIn(build)
    }
    check("gradle seed gradle.properties carries the IPv4-stack fix") {
        val props = File(seed, "gradle.properties").readText()
        "-Djava.net.preferIPv4Stack=true" in props
    }
    check("gradle pinned compileSdk is an installed platform on this VM") {
        val platforms = File("/home/hatch/workspace/tools/android-build/sdk/platforms")
            .listFiles()?.mapNotNull { it.name.removePrefix("android-").toIntOrNull() }?.toSet()
            ?: emptySet()
        37 in platforms &&
            GradleSdkLevels(37, 35, 29, platforms).buildable
    }

    // --- 55. M6 chat, step 1 — receive + log + send
    // (docs/M6-CHAT.md): the pure log around the vendored
    // trunk's ChatFromSimulator decode + chatFromViewer build,
    // the region connect delivering lines to a listener, and
    // the send path on the circuit.
    val chatOwn = UUID.fromString("11111111-1111-1111-1111-111111111111")
    val chatOther = UUID.fromString("33333333-3333-3333-3333-333333333333")
    fun chatIncoming(
        fromName: String,
        sourceId: UUID,
        chatType: Int,
        message: String,
    ) = Incoming.ChatFromSimulator(
        fromName, sourceId, sourceId, 0, chatType, 0,
        floatArrayOf(128f, 128f, 30f), message,
    )
    check("chat say maps chatType 1 to SAY") {
        val log = VrChatLog.EMPTY.appendIncoming(
            chatIncoming("Pyn", chatOther, 1, "hello"), chatOwn,
        )
        log.lines.size == 1 && log.unread == 1 &&
            log.lines[0].kind == ChatKind.SAY &&
            log.lines[0].sender == "Pyn" && !log.lines[0].own &&
            log.lines[0].describe() == "Pyn: hello"
    }
    check("chat whisper and shout map chatType 0 and 2") {
        val log = VrChatLog.EMPTY
            .appendIncoming(chatIncoming("Pyn", chatOther, 0, "hi"), chatOwn)
            .appendIncoming(chatIncoming("Pyn", chatOther, 2, "hey"), chatOwn)
        log.lines.size == 2 &&
            log.lines[0].kind == ChatKind.WHISPER &&
            log.lines[0].describe() == "Pyn (whisper): hi" &&
            log.lines[1].kind == ChatKind.SHOUT &&
            log.lines[1].describe() == "Pyn (shout): hey"
    }
    check("chat unknown chatType still shows as SAY") {
        val log = VrChatLog.EMPTY.appendIncoming(
            chatIncoming("Pyn", chatOther, 7, "future"), chatOwn,
        )
        log.lines.size == 1 && log.lines[0].kind == ChatKind.SAY &&
            log.lines[0].describe() == "Pyn: future"
    }
    check("chat blank message appends no line") {
        val log = VrChatLog.EMPTY.appendIncoming(
            chatIncoming("Pyn", chatOther, 1, "   "), chatOwn,
        )
        log == VrChatLog.EMPTY && log.unread == 0
    }
    check("chat blank sender reads Resident") {
        val log = VrChatLog.EMPTY.appendIncoming(
            chatIncoming("", chatOther, 1, "hello"), chatOwn,
        )
        log.lines.size == 1 && log.lines[0].sender == "Resident" &&
            log.lines[0].describe() == "Resident: hello"
    }
    check("chat /me incoming renders as emote") {
        val log = VrChatLog.EMPTY.appendIncoming(
            chatIncoming("Pyn", chatOther, 1, "/me waves"), chatOwn,
        )
        log.lines.size == 1 && log.lines[0].kind == ChatKind.EMOTE &&
            log.lines[0].text == "waves" &&
            log.lines[0].describe() == "Pyn waves"
    }
    check("chat log caps at 50 lines, oldest dropped") {
        var log = VrChatLog.EMPTY
        repeat(CHAT_MAX_LINES + 1) { i ->
            log = log.appendIncoming(
                chatIncoming("Pyn", chatOther, 1, "line $i"), chatOwn,
            )
        }
        log.lines.size == CHAT_MAX_LINES &&
            log.lines.first().text == "line 1" &&
            log.lines.last().text == "line $CHAT_MAX_LINES" &&
            log.unread == CHAT_MAX_LINES + 1
    }
    check("chat unread counts incoming and markRead clears") {
        val log = VrChatLog.EMPTY
            .appendIncoming(chatIncoming("Pyn", chatOther, 1, "one"), chatOwn)
            .appendIncoming(chatIncoming("Pyn", chatOther, 1, "two"), chatOwn)
        val read = log.markRead()
        log.unread == 2 && read.unread == 0 && read.lines == log.lines
    }
    check("chat own echo is deduped, others saying the same words still show") {
        val send = ChatSend.parse("hello")!!
        val log = VrChatLog.EMPTY
            .appendOwn(send, "Test Resident")
            .appendIncoming(chatIncoming("Test Resident", chatOwn, 1, "hello"), chatOwn)
        val withOther = log.appendIncoming(
            chatIncoming("Pyn", chatOther, 1, "hello"), chatOwn,
        )
        log.lines.size == 1 && log.lines[0].own &&
            withOther.lines.size == 2 && !withOther.lines[1].own
    }
    check("chat parse shout whisper me") {
        val shout = ChatSend.parse("/shout hello")
        val whisper = ChatSend.parse("/whisper hi")
        val me = ChatSend.parse("/me waves")
        shout?.kind == ChatKind.SHOUT && shout?.chatType == 2 &&
            shout?.text == "hello" && shout?.sentText == "hello" &&
            whisper?.kind == ChatKind.WHISPER && whisper?.chatType == 0 &&
            whisper?.text == "hi" &&
            me?.kind == ChatKind.EMOTE && me?.chatType == 1 &&
            me?.text == "waves" && me?.sentText == "/me waves"
    }
    check("chat parse plain text is SAY verbatim") {
        val plain = ChatSend.parse("hello there")
        val padded = ChatSend.parse("  hello  ")
        plain?.kind == ChatKind.SAY && plain?.chatType == 1 &&
            plain?.text == "hello there" &&
            padded?.text == "hello"
    }
    check("chat parse blank and bare commands send nothing") {
        ChatSend.parse("") == null &&
            ChatSend.parse("   ") == null &&
            ChatSend.parse("/shout") == null &&
            ChatSend.parse("/me") == null &&
            ChatSend.parse("/whisper  ") == null
    }
    check("chat parse unknown slash goes out verbatim as SAY") {
        val tp = ChatSend.parse("/tp home")
        tp?.kind == ChatKind.SAY && tp?.text == "/tp home" && tp?.sentText == "/tp home"
    }
    check("chat send builds a reliable ChatFromViewer on channel 0") {
        val session = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val out = ChatSend("hello", ChatKind.SAY, 1).toOutgoing(chatOwn, session)
        val emote = ChatSend("waves", ChatKind.EMOTE, 1).toOutgoing(chatOwn, session)
        val r = out.let { WireReader(it.body) }
        val re = emote.let { WireReader(it.body) }
        out.id == Msg.ChatFromViewer && out.reliable &&
            r?.uuid() == chatOwn && r?.uuid() == session &&
            r?.str2() == "hello" && r?.u8() == 1 && r?.s32() == 0 &&
            re?.uuid() == chatOwn && re?.uuid() == session &&
            re?.str2() == "/me waves"
    }
    check("chat describe renders each kind") {
        val log = VrChatLog.EMPTY
            .appendIncoming(chatIncoming("Pyn", chatOther, 0, "hi"), chatOwn)
            .appendSystem("Chat cleared")
        log.lines[0].describe() == "Pyn (whisper): hi" &&
            log.lines[1].kind == ChatKind.SYSTEM &&
            log.lines[1].describe() == "— Chat cleared" &&
            log.unread == 1
    }
    check("chat system line appends without unread") {
        val log = VrChatLog.EMPTY.appendSystem("Chat cleared")
        log.lines.size == 1 && log.unread == 0 &&
            log.appendSystem("   ") == log
    }
    check("connect delivers simulator chat to onChat") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val heard = java.util.concurrent.CopyOnWriteArrayList<Incoming.ChatFromSimulator>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            onChat = { heard += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.ChatFromSimulator,
            chatFromSimulatorBody("Pyn", chatOther, 1, "hello"),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            heard.size == 1 && heard[0].fromName == "Pyn" &&
            heard[0].message == "hello" && heard[0].chatType == 1
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect without onChat drops chat silently") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.ChatFromSimulator,
            chatFromSimulatorBody("Pyn", chatOther, 1, "hello"),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.CONNECTED
        rc.disconnect(); scope.cancel()
        ok
    }
    check("sendChat sends a reliable ChatFromViewer") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.sendChat("hello", 1)
        val msg = created[0].sent.firstOrNull { it.id == Msg.ChatFromViewer }
        val r = msg?.let { WireReader(it.body) }
        val ok = result is RegionConnectResult.Connected && sent &&
            msg != null && msg.reliable &&
            r?.uuid() == chatOwn &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.str2() == "hello" && r?.u8() == 1 && r?.s32() == 0
        rc.disconnect(); scope.cancel()
        ok
    }
    check("sendChat before connect and after disconnect sends nothing") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val before = rc.sendChat("hello", 1)
        val result = runBlocking { rc.connect(connectFacts()) }
        rc.disconnect()
        val after = rc.sendChat("hello", 1)
        val ok = !before && result is RegionConnectResult.Connected && !after &&
            created[0].sent.none { it.id == Msg.ChatFromViewer }
        scope.cancel()
        ok
    }

    // --- 56. M6 chat, step 2 — the in-world chat panel view +
    // composer (docs/M6-CHAT.md, step 2): the log + composer +
    // SEND + DONE on the same quad panel, the VR keyboard typing
    // the draft, and the Y button re-summoning the panel after
    // login.
    check("chat panel layout rects are inside the panel and do not overlap") {
        val rects = listOf(
            ChatPanelLayout.logArea, ChatPanelLayout.composerBox,
            ChatPanelLayout.sendButton, ChatPanelLayout.doneButton,
        )
        val inside = rects.all { r ->
            r.x >= 0f && r.y >= 0f && r.w > 0f && r.h > 0f &&
                r.x + r.w <= 1f && r.y + r.h <= 1f
        }
        var overlap = false
        for (i in rects.indices) {
            for (j in i + 1 until rects.size) {
                val a = rects[i]
                val b = rects[j]
                if (a.x < b.x + b.w && b.x < a.x + a.w &&
                    a.y < b.y + b.h && b.y < a.y + a.h
                ) overlap = true
            }
        }
        inside && !overlap
    }
    check("chat panel itemAt hits each item centre") {
        ChatPanelItem.entries.all { item ->
            val rect = ChatPanelLayout.rect(item)
            val u = rect.x + rect.w / 2f
            val v = rect.y + rect.h / 2f
            ChatPanelLayout.itemAt(u, v) == item
        }
    }
    check("chat panel itemAt misses the gaps, the title, the status line, and the edges") {
        ChatPanelLayout.itemAt(0.5f, 0.05f) == null &&
            ChatPanelLayout.itemAt(0.5f, 0.60f) == null &&
            ChatPanelLayout.itemAt(0.5f, 0.95f) == null &&
            ChatPanelLayout.itemAt(0.5f, 0.74f) == null &&
            ChatPanelLayout.itemAt(0.01f, 0.01f) == null &&
            ChatPanelLayout.itemAt(-0.1f, 0.5f) == null &&
            ChatPanelLayout.itemAt(1.2f, 0.5f) == null &&
            ChatPanelLayout.itemAt(Float.NaN, 0.5f) == null
    }
    check("chat panel composer and SEND share the row, DONE sits below") {
        ChatPanelLayout.composerBox.y == ChatPanelLayout.sendButton.y &&
            ChatPanelLayout.sendButton.x > ChatPanelLayout.composerBox.x &&
            ChatPanelLayout.doneButton.y > ChatPanelLayout.composerBox.y
    }
    fun yTouch(buttons: Int) = TouchState(
        TouchHand(0f, 0f, buttons), TouchHand(0f, 0f, 0), 1_000_000L,
    )
    check("chat panel toggle fires on the Y press edge only") {
        val toggle = ChatPanelToggle()
        val first = toggle.step(yTouch(TOUCH_BUTTON_SECONDARY))
        val held = toggle.step(yTouch(TOUCH_BUTTON_SECONDARY))
        first && !held && toggle.presses == 1
    }
    check("chat panel toggle ignores X, A, B, and menu") {
        val toggle = ChatPanelToggle()
        val x = toggle.step(yTouch(TOUCH_BUTTON_PRIMARY))
        val menu = toggle.step(yTouch(TOUCH_BUTTON_MENU))
        val right = TouchState(
            TouchHand(0f, 0f, 0),
            TouchHand(0f, 0f, TOUCH_BUTTON_PRIMARY or TOUCH_BUTTON_SECONDARY),
            1_000_000L,
        )
        val ab = toggle.step(right)
        !x && !menu && !ab && toggle.presses == 0
    }
    check("chat panel toggle re-fires after release and press, and reset clears") {
        val toggle = ChatPanelToggle()
        toggle.step(yTouch(TOUCH_BUTTON_SECONDARY))
        toggle.step(yTouch(0))
        val second = toggle.step(yTouch(TOUCH_BUTTON_SECONDARY))
        val count = toggle.presses
        toggle.reset()
        val afterReset = toggle.step(yTouch(TOUCH_BUTTON_SECONDARY))
        second && count == 2 && toggle.presses == 1 && afterReset
    }
    check("chat panel shows the newest lines, oldest first, capped at 9") {
        var log = VrChatLog.EMPTY
        repeat(12) { i ->
            log = log.appendIncoming(chatIncoming("Pyn", chatOther, 1, "line $i"), chatOwn)
        }
        val shown = log.panelLines()
        shown.size == CHAT_PANEL_VISIBLE_LINES &&
            shown.first().text == "line 3" &&
            shown.last().text == "line 11" &&
            VrChatLog.EMPTY.panelLines().isEmpty()
    }
    check("chat draft edits insert at the cursor and delete before it") {
        val typed = applyKeyboardEdit("hel", 3, VrKeyboardEdit.Char('l'))
        val deleted = applyKeyboardEdit("hello", 2, VrKeyboardEdit.Backspace)
        val moved = applyKeyboardEdit("hi", 0, VrKeyboardEdit.CursorRight)
        typed?.text == "hell" && typed?.cursor == 4 &&
            deleted?.text == "hllo" && deleted?.cursor == 1 &&
            moved?.text == "hi" && moved?.cursor == 1
    }
    check("chat keyboard field CHAT labels CHAT and is never a form hit") {
        LoginFormLayout.label(LoginFormField.CHAT) == "CHAT" &&
            LoginFormLayout.rect(LoginFormField.CHAT).let { it.w == 0f && it.h == 0f } &&
            LoginFormLayout.fieldAt(0.5f, 0.5f) != LoginFormField.CHAT &&
            LoginFormLayout.fieldAt(0f, 0f) != LoginFormField.CHAT
    }
    check("chat panel render draws the border, the title, and the log lines") {
        val log = VrChatLog.EMPTY
            .appendIncoming(chatIncoming("Pyn", chatOther, 1, "hello"), chatOwn)
            .appendIncoming(chatIncoming("Pyn", chatOther, 2, "hey"), chatOwn)
        val pixels = renderChatPanelPixels(ChatPanelState(lines = log.panelLines()), 1024, 512)
        val (lx, ly, lw, lh) = formRectPx(ChatPanelLayout.logArea, 1024, 512)
        formIs(formPx(pixels, 1024, 0, 0), 45, 212, 191) &&
            formCount(pixels, 1024, 0, 0, 1024, 48, 235, 240, 245) > 0 &&
            formCount(pixels, 1024, lx, ly, lw, lh, 235, 240, 245) > 0
    }
    check("chat panel render shows NO CHAT YET for an empty log and not for a full one") {
        val empty = renderChatPanelPixels(ChatPanelState(), 1024, 512)
        val log = VrChatLog.EMPTY
            .appendIncoming(chatIncoming("Pyn", chatOther, 1, "hello"), chatOwn)
        val full = renderChatPanelPixels(
            ChatPanelState(lines = log.panelLines()), 1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ChatPanelLayout.logArea, 1024, 512)
        formCount(empty, 1024, lx, ly, lw, lh, 203, 213, 225) > 0 &&
            formCount(full, 1024, lx, ly, lw, lh, 203, 213, 225) == 0
    }
    check("chat panel render dims SEND while the draft is blank") {
        val blank = renderChatPanelPixels(ChatPanelState(draft = ""), 1024, 512)
        val typed = renderChatPanelPixels(ChatPanelState(draft = "hi"), 1024, 512)
        val (x, y, w, h) = formRectPx(ChatPanelLayout.sendButton, 1024, 512)
        formIs(formPx(blank, 1024, x + 3, y + 2), 24, 90, 84) &&
            formIs(formPx(typed, 1024, x + 3, y + 2), 45, 212, 191) &&
            formCount(typed, 1024, x, y, w, h, 13, 17, 23) > 0
    }
    check("chat panel render draws the draft and the caret in the composer") {
        val empty = renderChatPanelPixels(ChatPanelState(draft = ""), 1024, 512)
        val typed = renderChatPanelPixels(ChatPanelState(draft = "HELLO", cursor = 5), 1024, 512)
        val (x, y, w, h) = formRectPx(ChatPanelLayout.composerBox, 1024, 512)
        formCount(typed, 1024, x, y, w, h, 235, 240, 245) >
            formCount(empty, 1024, x, y, w, h, 235, 240, 245) &&
            formCount(empty, 1024, x, y, w, h, 203, 213, 225) > 0
    }
    check("chat frame loop delivers a Y press to onChatToggle once") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val sampler = feedPointerSampler(
            goodSampleFacts(leftButtons = TOUCH_BUTTON_SECONDARY),
            active = true,
        )
        var toggles = 0
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, sampler,
            onChatToggle = { toggles++ },
        )
        val first = loop.runOnce()
        val deliveredOnce = first == FrameLoopResult.RENDERED && toggles == 1 &&
            loop.chatTogglesDelivered == 1
        loop.runOnce()
        deliveredOnce && toggles == 1 && loop.chatTogglesDelivered == 1
    }

    // --- 57. M6 chat, step 3 — instant messages: receive + log
    // + send (docs/M6-CHAT.md, step 3): the per-correspondent
    // IM threads around the vendored trunk's
    // ImprovedInstantMessage decode + instantMessage build, the
    // region connect delivering IMs to a listener, and the send
    // path on the circuit.
    val imSen = UUID.fromString("44444444-4444-4444-4444-444444444444")
    val imRegion = UUID.fromString("55555555-5555-5555-5555-555555555555")
    fun imIncoming(
        fromName: String,
        fromAgentId: UUID,
        toAgentId: UUID,
        dialog: Int,
        message: String,
    ) = Incoming.InstantMessage(
        false, fromAgentId, toAgentId, imRegion,
        floatArrayOf(128f, 128f, 30f), 0, dialog,
        Messages.imSessionId(fromAgentId, toAgentId), 0L,
        fromName, message, ByteArray(0),
    )
    check("im dialog 0 appends to the peer thread") {
        val log = VrImLog.EMPTY.appendIncoming(
            imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "hello"), chatOwn,
        )
        val thread = log.thread(chatOther)
        log.threads.size == 1 && log.latestPeerId == chatOther &&
            thread?.peerName == "Pyn" && thread.lines.size == 1 &&
            thread.unread == 1 && log.totalUnread == 1 &&
            log.latestLine?.describe() == "Pyn: hello" &&
            log.latestLine?.own == false
    }
    check("im group session dialog is not 1:1 chat") {
        val log = VrImLog.EMPTY.appendIncoming(
            imIncoming("Pyn", chatOther, chatOwn, ImDialog.SESSION_SEND, "hello group"), chatOwn,
        )
        log == VrImLog.EMPTY
    }
    check("im inventory and friendship offer dialogs are not chat") {
        val offered = VrImLog.EMPTY.appendIncoming(
            imIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "a gift"), chatOwn,
        )
        val friended = VrImLog.EMPTY.appendIncoming(
            imIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend"), chatOwn,
        )
        offered == VrImLog.EMPTY && friended == VrImLog.EMPTY
    }
    check("im typing notices are not chat") {
        val log = VrImLog.EMPTY.appendIncoming(
            imIncoming("Pyn", chatOther, chatOwn, ImDialog.TYPING_START, ""), chatOwn,
        )
        log == VrImLog.EMPTY
    }
    check("im blank message appends no line") {
        val log = VrImLog.EMPTY.appendIncoming(
            imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "   "), chatOwn,
        )
        log == VrImLog.EMPTY
    }
    check("im blank sender reads Resident and upgrades when named") {
        val log = VrImLog.EMPTY
            .appendIncoming(
                imIncoming("", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "hello"), chatOwn,
            )
            .appendIncoming(
                imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "it is me"), chatOwn,
            )
        val thread = log.thread(chatOther)
        thread?.peerName == "Pyn" && thread.lines.size == 2 &&
            thread.lines[0].senderName == "Resident" &&
            thread.lines[0].describe() == "Resident: hello" &&
            thread.lines[1].senderName == "Pyn"
    }
    check("im own send logs at once and a relay echo is deduped") {
        val send = ImSend.parse(chatOther, "Pyn", "hello")!!
        val log = VrImLog.EMPTY
            .appendOwn(send.toId, send.toName, send.text, "Test Resident")
            .appendIncoming(
                imIncoming("Test Resident", chatOwn, chatOther, ImDialog.MESSAGE_FROM_AGENT, "hello"),
                chatOwn,
            )
        val withOther = log.appendIncoming(
            imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "hello"), chatOwn,
        )
        log.thread(chatOther)?.lines?.size == 1 &&
            log.thread(chatOther)?.lines?.get(0)?.own == true &&
            withOther.thread(chatOther)?.lines?.size == 2 &&
            withOther.thread(chatOther)?.lines?.get(1)?.own == false
    }
    check("im sent from another viewer lands in the recipient thread as own") {
        val log = VrImLog.EMPTY.appendIncoming(
            imIncoming("Test Resident", chatOwn, chatOther, ImDialog.MESSAGE_FROM_AGENT, "from my desk"),
            chatOwn,
        )
        val thread = log.thread(chatOther)
        log.threads.size == 1 && log.thread(chatOwn) == null &&
            thread?.peerName == "Resident" &&
            thread?.lines?.size == 1 && thread.lines[0].own &&
            thread.lines[0].describe() == "Test Resident: from my desk"
    }
    check("im thread caps at 50 lines, oldest dropped") {
        var log = VrImLog.EMPTY
        repeat(IM_MAX_LINES_PER_THREAD + 1) { i ->
            log = log.appendIncoming(
                imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "line $i"), chatOwn,
            )
        }
        val thread = log.thread(chatOther)
        thread?.lines?.size == IM_MAX_LINES_PER_THREAD &&
            thread?.lines?.first()?.text == "line 1" &&
            thread?.lines?.last()?.text == "line $IM_MAX_LINES_PER_THREAD" &&
            thread?.unread == IM_MAX_LINES_PER_THREAD + 1
    }
    check("im threads stay separate and totalUnread sums") {
        val log = VrImLog.EMPTY
            .appendIncoming(
                imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "one"), chatOwn,
            )
            .appendIncoming(
                imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "two"), chatOwn,
            )
            .appendIncoming(
                imIncoming("Sen", imSen, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "hey"), chatOwn,
            )
        log.threads.size == 2 && log.totalUnread == 3 &&
            log.latestPeerId == imSen &&
            log.latestLine?.describe() == "Sen: hey" &&
            log.thread(chatOther)?.lines?.size == 2
    }
    check("im markRead clears one thread only") {
        val log = VrImLog.EMPTY
            .appendIncoming(
                imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "one"), chatOwn,
            )
            .appendIncoming(
                imIncoming("Sen", imSen, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "hey"), chatOwn,
            )
            .markRead(chatOther)
        log.thread(chatOther)?.unread == 0 &&
            log.thread(imSen)?.unread == 1 && log.totalUnread == 1
    }
    check("im markAllRead clears every thread and keeps the lines") {
        val log = VrImLog.EMPTY
            .appendIncoming(
                imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "one"), chatOwn,
            )
            .appendIncoming(
                imIncoming("Sen", imSen, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "hey"), chatOwn,
            )
            .markAllRead()
        log.totalUnread == 0 &&
            log.thread(chatOther)?.lines?.size == 1 &&
            log.thread(imSen)?.lines?.size == 1 &&
            log.latestLine?.describe() == "Sen: hey"
    }
    check("im parse blank sends nothing, slash text goes out verbatim") {
        val blank = ImSend.parse(chatOther, "Pyn", "   ")
        val shout = ImSend.parse(chatOther, "Pyn", "/shout hello")
        val plain = ImSend.parse(chatOther, "Pyn", "  hello  ")
        blank == null &&
            shout?.text == "/shout hello" && shout?.toId == chatOther &&
            plain?.text == "hello"
    }
    check("im send builds a reliable ImprovedInstantMessage on the XOR session") {
        val session = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val send = ImSend(chatOther, "Pyn", "hello")
        val out = send.toOutgoing(chatOwn, session, "Test Resident")
        val r = WireReader(out.body)
        val agent = r.uuid()
        val sess = r.uuid()
        val fromGroup = r.bool()
        val to = r.uuid()
        val regionU32 = r.u32()
        val region = r.uuid()
        val pos = r.vec3()
        val offline = r.u8()
        val dialog = r.u8()
        val imSession = r.uuid()
        val timestamp = r.u32()
        val name = r.str1()
        val text = r.str2()
        val bucket = r.bin2()
        val estate = r.u32()
        out.id == Msg.ImprovedInstantMessage && out.reliable &&
            agent == chatOwn && sess == session &&
            !fromGroup && to == chatOther && regionU32 == 0L &&
            region == UUID(0, 0) && pos.all { it == 0f } &&
            offline == 0 && dialog == ImDialog.MESSAGE_FROM_AGENT &&
            imSession == Messages.imSessionId(chatOwn, chatOther) &&
            timestamp == 0L && name == "Test Resident" &&
            text == "hello" && bucket.isEmpty() && estate == 0L
    }
    check("connect delivers a 1:1 IM to onInstantMessage") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val heard = java.util.concurrent.CopyOnWriteArrayList<Incoming.InstantMessage>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            onInstantMessage = { heard += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.ImprovedInstantMessage,
            imBody("Pyn", chatOther, ImDialog.MESSAGE_FROM_AGENT, "hello"),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            heard.size == 1 && heard[0].fromName == "Pyn" &&
            heard[0].message == "hello" &&
            heard[0].dialog == ImDialog.MESSAGE_FROM_AGENT &&
            heard[0].fromAgentId == chatOther
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect delivers other IM dialogs too and the log is the filter") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val heard = java.util.concurrent.CopyOnWriteArrayList<Incoming.InstantMessage>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            onInstantMessage = { heard += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.ImprovedInstantMessage,
            imBody("Pyn", chatOther, ImDialog.SESSION_SEND, "hello group"),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            heard.size == 1 && heard[0].dialog == ImDialog.SESSION_SEND &&
            VrImLog.EMPTY.appendIncoming(heard[0], chatOwn) == VrImLog.EMPTY
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect without onInstantMessage drops IMs silently") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.ImprovedInstantMessage,
            imBody("Pyn", chatOther, ImDialog.MESSAGE_FROM_AGENT, "hello"),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.CONNECTED
        rc.disconnect(); scope.cancel()
        ok
    }
    check("sendInstantMessage sends a reliable ImprovedInstantMessage") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.sendInstantMessage(chatOther, "hello", "Test Resident")
        val msg = created[0].sent.firstOrNull { it.id == Msg.ImprovedInstantMessage }
        val ok = if (msg == null) {
            false
        } else {
            val r = WireReader(msg.body)
            val agent = r.uuid()
            val sess = r.uuid()
            val fromGroup = r.bool()
            val to = r.uuid()
            val regionU32 = r.u32()
            val region = r.uuid()
            val pos = r.vec3()
            val offline = r.u8()
            val dialog = r.u8()
            val imSession = r.uuid()
            val timestamp = r.u32()
            val name = r.str1()
            val text = r.str2()
            result is RegionConnectResult.Connected && sent && msg.reliable &&
                agent == chatOwn &&
                sess == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
                !fromGroup && to == chatOther && regionU32 == 0L &&
                region == UUID(0, 0) && pos.all { it == 0f } &&
                offline == 0 && dialog == ImDialog.MESSAGE_FROM_AGENT &&
                imSession == Messages.imSessionId(chatOwn, chatOther) &&
                timestamp == 0L && name == "Test Resident" && text == "hello"
        }
        rc.disconnect(); scope.cancel()
        ok
    }
    check("sendInstantMessage before connect and after disconnect sends nothing") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val before = rc.sendInstantMessage(chatOther, "hello", "Test Resident")
        val result = runBlocking { rc.connect(connectFacts()) }
        rc.disconnect()
        val after = rc.sendInstantMessage(chatOther, "hello", "Test Resident")
        val ok = !before && result is RegionConnectResult.Connected && !after &&
            created[0].sent.none { it.id == Msg.ImprovedInstantMessage }
        scope.cancel()
        ok
    }

    // --- 58. M6 chat, step 4 — the IM thread view + reply
    // composer (docs/M6-CHAT.md, step 4): the thread list + one
    // thread's log + composer on the same quad panel, reached
    // from the chat view's IMS button, the VR keyboard typing
    // the IM draft.
    val imJorge = UUID.fromString("66666666-6666-6666-6666-666666666666")
    check("im list layout rects are inside the panel and do not overlap") {
        val rects = listOf(ImPanelLayout.threadArea, ImPanelLayout.backButton)
        val inside = rects.all { r ->
            r.x >= 0f && r.y >= 0f && r.w > 0f && r.h > 0f &&
                r.x + r.w <= 1f && r.y + r.h <= 1f
        }
        val a = rects[0]
        val b = rects[1]
        val overlap = a.x < b.x + b.w && b.x < a.x + a.w &&
            a.y < b.y + b.h && b.y < a.y + a.h
        inside && !overlap
    }
    check("im list rowAt hits each row centre and misses the gaps, title, status line, and edges") {
        val area = ImPanelLayout.threadArea
        val rows = (0 until IM_PANEL_VISIBLE_THREADS).all { i ->
            val u = area.x + area.w / 2f
            val v = area.y + (i + 0.5f) * area.h / IM_PANEL_VISIBLE_THREADS
            ImPanelLayout.rowAt(u, v) == i
        }
        rows &&
            ImPanelLayout.rowAt(0.5f, 0.05f) == null &&
            ImPanelLayout.rowAt(0.5f, 0.60f) == null &&
            ImPanelLayout.rowAt(0.5f, 0.74f) == null &&
            ImPanelLayout.rowAt(0.5f, 0.95f) == null &&
            ImPanelLayout.rowAt(0.9f, 0.80f) == null &&
            ImPanelLayout.rowAt(0.01f, 0.01f) == null &&
            ImPanelLayout.rowAt(-0.1f, 0.5f) == null &&
            ImPanelLayout.rowAt(1.2f, 0.5f) == null &&
            ImPanelLayout.rowAt(Float.NaN, 0.5f) == null
    }
    check("im list rowAt clamps the last row at the area's bottom edge") {
        val area = ImPanelLayout.threadArea
        ImPanelLayout.rowAt(0.5f, area.y + area.h - 0.0001f) == IM_PANEL_VISIBLE_THREADS - 1 &&
            ImPanelLayout.rowAt(0.5f, area.y + area.h) == null
    }
    check("im list hitAt returns the row, BACK, and nothing for the gaps") {
        val area = ImPanelLayout.threadArea
        val back = ImPanelLayout.backButton
        val row = ImPanelLayout.hitAt(
            area.x + area.w / 2f,
            area.y + 2.5f * area.h / IM_PANEL_VISIBLE_THREADS,
        )
        val backHit = ImPanelLayout.hitAt(
            back.x + back.w / 2f, back.y + back.h / 2f,
        )
        row == ImPanelHit.ThreadRow(2) && backHit == ImPanelHit.Back &&
            ImPanelLayout.hitAt(0.5f, 0.60f) == null &&
            ImPanelLayout.hitAt(0.5f, 0.05f) == null &&
            ImPanelLayout.hitAt(Float.NaN, 0.5f) == null
    }
    check("im listedThreads puts the latest thread first, then newest-created first") {
        val log = VrImLog.EMPTY
            .appendIncoming(
                imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "one"), chatOwn,
            )
            .appendIncoming(
                imIncoming("Sen", imSen, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "hey"), chatOwn,
            )
            .appendIncoming(
                imIncoming("Jorge", imJorge, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "yo"), chatOwn,
            )
        val listed = log.listedThreads().map { it.peerId }
        val reSpoken = log.appendIncoming(
            imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "again"), chatOwn,
        ).listedThreads().map { it.peerId }
        listed == listOf(imJorge, imSen, chatOther) &&
            reSpoken == listOf(chatOther, imJorge, imSen)
    }
    check("im listedThreads is empty for an empty log and caps at 9 visible") {
        var log = VrImLog.EMPTY
        repeat(12) { i ->
            log = log.appendIncoming(
                imIncoming("Peer $i", UUID(0, i.toLong()), chatOwn, ImDialog.MESSAGE_FROM_AGENT, "hi"),
                chatOwn,
            )
        }
        VrImLog.EMPTY.listedThreads().isEmpty() &&
            log.listedThreads().size == 12 &&
            log.listedThreads().take(IM_PANEL_VISIBLE_THREADS).size == IM_PANEL_VISIBLE_THREADS &&
            log.listedThreads().first().peerId == UUID(0, 11)
    }
    check("im thread panelLines shows the newest 9, oldest first") {
        var log = VrImLog.EMPTY
        repeat(12) { i ->
            log = log.appendIncoming(
                imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "line $i"), chatOwn,
            )
        }
        val shown = log.thread(chatOther)?.panelLines() ?: emptyList()
        shown.size == IM_PANEL_VISIBLE_LINES &&
            shown.first().text == "line 3" &&
            shown.last().text == "line 11" &&
            VrImLog.EMPTY.thread(chatOther)?.panelLines() == null
    }
    check("im thread view shows only its own thread's lines") {
        val log = VrImLog.EMPTY
            .appendIncoming(
                imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "for pyn"), chatOwn,
            )
            .appendIncoming(
                imIncoming("Sen", imSen, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "for sen"), chatOwn,
            )
        val pyn = log.thread(chatOther)?.panelLines() ?: emptyList()
        val sen = log.thread(imSen)?.panelLines() ?: emptyList()
        pyn.size == 1 && pyn[0].text == "for pyn" &&
            sen.size == 1 && sen[0].text == "for sen"
    }
    check("im keyboard field IM labels IM and is never a form hit") {
        LoginFormLayout.label(LoginFormField.IM) == "IM" &&
            LoginFormLayout.rect(LoginFormField.IM).let { it.w == 0f && it.h == 0f } &&
            LoginFormLayout.fieldAt(0.5f, 0.5f) != LoginFormField.IM &&
            LoginFormLayout.fieldAt(0f, 0f) != LoginFormField.IM
    }
    check("chat panel itemAt hits the IMS button centre and the button sits clear of the other rects") {
        val button = ChatPanelLayout.imButton
        val inside = button.x >= 0f && button.y >= 0f && button.w > 0f && button.h > 0f &&
            button.x + button.w <= 1f && button.y + button.h <= 1f
        val others = listOf(
            ChatPanelLayout.logArea, ChatPanelLayout.composerBox,
            ChatPanelLayout.sendButton, ChatPanelLayout.doneButton,
        )
        val overlap = others.any { b ->
            button.x < b.x + b.w && b.x < button.x + button.w &&
                button.y < b.y + b.h && b.y < button.y + button.h
        }
        ChatPanelLayout.itemAt(button.x + button.w / 2f, button.y + button.h / 2f) == ChatPanelItem.IMS &&
            inside && !overlap
    }
    check("chat panel render draws the IMS button, teal, top-right") {
        val pixels = renderChatPanelPixels(ChatPanelState(), 1024, 512)
        val (x, y, w, h) = formRectPx(ChatPanelLayout.imButton, 1024, 512)
        formIs(formPx(pixels, 1024, x + 3, y + 2), 45, 212, 191) &&
            formCount(pixels, 1024, x, y, w, h, 13, 17, 23) > 0
    }
    check("chat panel render badges the IMS button with the unread count") {
        val plain = renderChatPanelPixels(ChatPanelState(imUnread = 0), 1024, 512)
        val badged = renderChatPanelPixels(ChatPanelState(imUnread = 2), 1024, 512)
        val (x, y, w, h) = formRectPx(ChatPanelLayout.imButton, 1024, 512)
        formCount(badged, 1024, x, y, w, h, 13, 17, 23) >
            formCount(plain, 1024, x, y, w, h, 13, 17, 23)
    }
    check("im list render draws the rows, unread bright, read dim") {
        val log = VrImLog.EMPTY
            .appendIncoming(
                imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "one"), chatOwn,
            )
            .appendIncoming(
                imIncoming("Sen", imSen, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "hey"), chatOwn,
            )
            .markRead(imSen)
        val pixels = renderImPanelPixels(
            ImPanelState(mode = ImPanelMode.LIST, threads = log.listedThreads()), 1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        formCount(pixels, 1024, lx, ly, lw, lh, 235, 240, 245) > 0 &&
            formCount(pixels, 1024, lx, ly, lw, lh, 203, 213, 225) > 0
    }
    check("im list render shows NO IMS YET for an empty log and not for a full one") {
        val empty = renderImPanelPixels(ImPanelState(mode = ImPanelMode.LIST), 1024, 512)
        val log = VrImLog.EMPTY.appendIncoming(
            imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "hello"), chatOwn,
        )
        val full = renderImPanelPixels(
            ImPanelState(mode = ImPanelMode.LIST, threads = log.listedThreads()), 1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        formCount(empty, 1024, lx, ly, lw, lh, 203, 213, 225) > 0 &&
            formCount(full, 1024, lx, ly, lw, lh, 203, 213, 225) == 0
    }
    check("im thread render draws the peer title, the lines, and BACK, and hides the IMS button") {
        val log = VrImLog.EMPTY
            .appendIncoming(
                imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "hello"), chatOwn,
            )
            .appendIncoming(
                imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "hey"), chatOwn,
            )
        val thread = log.thread(chatOther)!!
        val pixels = renderImPanelPixels(
            ImPanelState(mode = ImPanelMode.THREAD, peerName = thread.peerName, lines = thread.panelLines()),
            1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ChatPanelLayout.logArea, 1024, 512)
        val (bx, by, bw, bh) = formRectPx(ChatPanelLayout.doneButton, 1024, 512)
        val (ix, iy, iw, ih) = formRectPx(ChatPanelLayout.imButton, 1024, 512)
        formCount(pixels, 1024, 0, 0, 1024, 48, 235, 240, 245) > 0 &&
            formCount(pixels, 1024, lx, ly, lw, lh, 235, 240, 245) > 0 &&
            formIs(formPx(pixels, 1024, bx + 3, by + 2), 45, 212, 191) &&
            formCount(pixels, 1024, ix, iy, iw, ih, 45, 212, 191) == 0
    }
    check("im thread render dims SEND while the draft is blank") {
        val blank = renderImPanelPixels(
            ImPanelState(mode = ImPanelMode.THREAD, peerName = "Pyn", draft = ""), 1024, 512,
        )
        val typed = renderImPanelPixels(
            ImPanelState(mode = ImPanelMode.THREAD, peerName = "Pyn", draft = "hi"), 1024, 512,
        )
        val (x, y, w, h) = formRectPx(ChatPanelLayout.sendButton, 1024, 512)
        formIs(formPx(blank, 1024, x + 3, y + 2), 24, 90, 84) &&
            formIs(formPx(typed, 1024, x + 3, y + 2), 45, 212, 191) &&
            formCount(typed, 1024, x, y, w, h, 13, 17, 23) > 0
    }
    check("im thread render draws the draft and the caret in the composer") {
        val empty = renderImPanelPixels(
            ImPanelState(mode = ImPanelMode.THREAD, peerName = "Pyn", draft = ""), 1024, 512,
        )
        val typed = renderImPanelPixels(
            ImPanelState(mode = ImPanelMode.THREAD, peerName = "Pyn", draft = "HELLO", cursor = 5),
            1024, 512,
        )
        val (x, y, w, h) = formRectPx(ChatPanelLayout.composerBox, 1024, 512)
        formCount(typed, 1024, x, y, w, h, 235, 240, 245) >
            formCount(empty, 1024, x, y, w, h, 235, 240, 245) &&
            formCount(empty, 1024, x, y, w, h, 203, 213, 225) > 0
    }
    check("im list render draws BACK and the status line") {
        val pixels = renderImPanelPixels(
            ImPanelState(mode = ImPanelMode.LIST, status = "SENT"), 1024, 512,
        )
        val (bx, by, bw, bh) = formRectPx(ImPanelLayout.backButton, 1024, 512)
        formIs(formPx(pixels, 1024, bx + 3, by + 2), 45, 212, 191) &&
            formCount(pixels, 1024, 0, 478, 1024, 34, 203, 213, 225) > 0
    }
    check("im panel render requires a positive size") {
        runCatching {
            renderImPanelPixels(ImPanelState(mode = ImPanelMode.LIST), 0, 512)
        }.isFailure &&
            runCatching {
                renderImPanelPixels(ImPanelState(mode = ImPanelMode.LIST), 1024, 0)
            }.isFailure
    }

    // --- 59. M6 chat, step 5 — group sessions: receive + log
    // + send (docs/M6-CHAT.md, step 5): one session per group
    // conversation, keyed by the wire session id, the group
    // recorded from the toAgentId, delivered by the region
    // connect's onGroupMessage listener, sent as a reliable
    // ImprovedInstantMessage dialog 17 on the session id.
    val groupA = UUID.fromString("77777777-7777-7777-7777-777777777777")
    val groupB = UUID.fromString("88888888-8888-8888-8888-888888888888")
    val groupSessionOther = UUID.fromString("99999999-9999-9999-9999-999999999999")
    fun groupIncoming(
        fromName: String,
        fromAgentId: UUID,
        groupId: UUID,
        sessionId: UUID,
        dialog: Int,
        message: String,
    ) = Incoming.InstantMessage(
        false, fromAgentId, groupId, imRegion,
        floatArrayOf(128f, 128f, 30f), 0, dialog,
        sessionId, 0L, fromName, message, ByteArray(0),
    )
    fun groupBody(
        fromName: String,
        fromAgentId: UUID,
        groupId: UUID,
        sessionId: UUID,
        dialog: Int,
        message: String,
    ): ByteArray {
        val loginSession = UUID.fromString("22222222-2222-2222-2222-222222222222")
        return WireWriter().uuid(fromAgentId).uuid(loginSession)
            .bool(false).uuid(groupId).u32(0).uuid(UUID(0, 0))
            .vec3(0f, 0f, 0f).u8(0).u8(dialog)
            .uuid(sessionId).u32(0)
            .str1(fromName).str2(message).bin2(ByteArray(0)).u32(0).toByteArray()
    }
    check("group dialog 17 appends to the session keyed by the wire session id") {
        val log = VrGroupLog.EMPTY.appendIncoming(
            groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "hello"), chatOwn,
        )
        val session = log.session(groupA)
        log.sessions.size == 1 && log.latestSessionId == groupA &&
            session?.groupId == groupA && session.groupName == "" &&
            session.displayName() == GROUP_FALLBACK_NAME &&
            session.lines.size == 1 && session.unread == 1 &&
            log.totalUnread == 1 &&
            log.latestLine?.describe() == "Pyn: hello" &&
            log.latestLine?.own == false
    }
    check("group dialog 0 is not a group line") {
        val log = VrGroupLog.EMPTY.appendIncoming(
            groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.MESSAGE_FROM_AGENT, "hello"),
            chatOwn,
        )
        log == VrGroupLog.EMPTY
    }
    check("group notice and offer dialogs are not group lines") {
        val noticed = VrGroupLog.EMPTY.appendIncoming(
            groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.GROUP_NOTICE, "a notice"), chatOwn,
        )
        val offered = VrGroupLog.EMPTY.appendIncoming(
            groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.INVENTORY_OFFERED, "a gift"), chatOwn,
        )
        val friended = VrGroupLog.EMPTY.appendIncoming(
            groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.FRIENDSHIP_OFFERED, "be my friend"),
            chatOwn,
        )
        noticed == VrGroupLog.EMPTY && offered == VrGroupLog.EMPTY && friended == VrGroupLog.EMPTY
    }
    check("group typing notices and session start and leave are not group lines") {
        val typing = VrGroupLog.EMPTY.appendIncoming(
            groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.TYPING_START, ""), chatOwn,
        )
        val started = VrGroupLog.EMPTY.appendIncoming(
            groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_GROUP_START, ""), chatOwn,
        )
        val left = VrGroupLog.EMPTY.appendIncoming(
            groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_LEAVE, ""), chatOwn,
        )
        typing == VrGroupLog.EMPTY && started == VrGroupLog.EMPTY && left == VrGroupLog.EMPTY
    }
    check("group blank message appends no line") {
        val log = VrGroupLog.EMPTY.appendIncoming(
            groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "   "), chatOwn,
        )
        log == VrGroupLog.EMPTY
    }
    check("group blank speaker reads Resident") {
        val log = VrGroupLog.EMPTY.appendIncoming(
            groupIncoming("", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "hello"), chatOwn,
        )
        val line = log.session(groupA)?.lines?.firstOrNull()
        line?.senderName == "Resident" && line.describe() == "Resident: hello"
    }
    check("group own send logs at once and a relay echo is deduped") {
        val send = GroupSend.parse(groupA, groupA, "hello")!!
        val log = VrGroupLog.EMPTY
            .appendOwn(send.sessionId, send.groupId, send.text, "Test Resident")
            .appendIncoming(
                groupIncoming("Test Resident", chatOwn, groupA, groupA, ImDialog.SESSION_SEND, "hello"),
                chatOwn,
            )
        val withOther = log.appendIncoming(
            groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "hello"), chatOwn,
        )
        log.session(groupA)?.lines?.size == 1 &&
            log.session(groupA)?.lines?.get(0)?.own == true &&
            withOther.session(groupA)?.lines?.size == 2 &&
            withOther.session(groupA)?.lines?.get(1)?.own == false
    }
    check("group sent from another viewer lands in the session as own") {
        val log = VrGroupLog.EMPTY.appendIncoming(
            groupIncoming("Test Resident", chatOwn, groupA, groupA, ImDialog.SESSION_SEND, "from my desk"),
            chatOwn,
        )
        val session = log.session(groupA)
        log.sessions.size == 1 && log.session(chatOwn) == null &&
            session?.groupId == groupA &&
            session?.lines?.size == 1 && session.lines[0].own &&
            session.lines[0].describe() == "Test Resident: from my desk"
    }
    check("group session caps at 50 lines, oldest dropped") {
        var log = VrGroupLog.EMPTY
        repeat(GROUP_MAX_LINES_PER_SESSION + 1) { i ->
            log = log.appendIncoming(
                groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "line $i"), chatOwn,
            )
        }
        val session = log.session(groupA)
        session?.lines?.size == GROUP_MAX_LINES_PER_SESSION &&
            session?.lines?.first()?.text == "line 1" &&
            session?.lines?.last()?.text == "line $GROUP_MAX_LINES_PER_SESSION" &&
            session?.unread == GROUP_MAX_LINES_PER_SESSION + 1
    }
    check("group sessions stay separate and totalUnread sums") {
        val log = VrGroupLog.EMPTY
            .appendIncoming(
                groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "one"), chatOwn,
            )
            .appendIncoming(
                groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "two"), chatOwn,
            )
            .appendIncoming(
                groupIncoming("Sen", imSen, groupB, groupB, ImDialog.SESSION_SEND, "hey"), chatOwn,
            )
        log.sessions.size == 2 && log.totalUnread == 3 &&
            log.latestSessionId == groupB &&
            log.latestLine?.describe() == "Sen: hey" &&
            log.session(groupA)?.lines?.size == 2
    }
    check("group session is keyed by session id, not group id") {
        val log = VrGroupLog.EMPTY
            .appendIncoming(
                groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "one"), chatOwn,
            )
            .appendIncoming(
                groupIncoming("Sen", imSen, groupA, groupSessionOther, ImDialog.SESSION_SEND, "two"),
                chatOwn,
            )
        log.sessions.size == 2 &&
            log.session(groupA)?.lines?.size == 1 &&
            log.session(groupSessionOther)?.lines?.size == 1 &&
            log.session(groupSessionOther)?.groupId == groupA
    }
    check("group markRead clears one session only") {
        val log = VrGroupLog.EMPTY
            .appendIncoming(
                groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "one"), chatOwn,
            )
            .appendIncoming(
                groupIncoming("Sen", imSen, groupB, groupB, ImDialog.SESSION_SEND, "hey"), chatOwn,
            )
            .markRead(groupA)
        log.session(groupA)?.unread == 0 &&
            log.session(groupB)?.unread == 1 && log.totalUnread == 1
    }
    check("group markAllRead clears every session and keeps the lines") {
        val log = VrGroupLog.EMPTY
            .appendIncoming(
                groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "one"), chatOwn,
            )
            .appendIncoming(
                groupIncoming("Sen", imSen, groupB, groupB, ImDialog.SESSION_SEND, "hey"), chatOwn,
            )
            .markAllRead()
        log.totalUnread == 0 &&
            log.session(groupA)?.lines?.size == 1 &&
            log.session(groupB)?.lines?.size == 1 &&
            log.latestLine?.describe() == "Sen: hey"
    }
    check("group named upgrades the blank name and a blank name names nothing") {
        val named = GroupSession.forGroup(groupA, groupA).named("Titans")
        val unnamed = GroupSession.forGroup(groupA, groupA).named("")
        named.groupName == "Titans" && named.displayName() == "Titans" &&
            named.named("Titans") == named &&
            unnamed.groupName == "" && unnamed.displayName() == GROUP_FALLBACK_NAME
    }
    check("group parse blank sends nothing, slash text goes out verbatim") {
        val blank = GroupSend.parse(groupA, groupA, "   ")
        val shout = GroupSend.parse(groupA, groupA, "/shout hello")
        val plain = GroupSend.parse(groupA, groupA, "  hello  ")
        blank == null &&
            shout?.text == "/shout hello" && shout?.sessionId == groupA &&
            shout?.groupId == groupA &&
            plain?.text == "hello"
    }
    check("group send builds a reliable ImprovedInstantMessage dialog 17 on the session id") {
        val loginSession = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val send = GroupSend(groupSessionOther, groupA, "hello")
        val out = send.toOutgoing(chatOwn, loginSession, "Test Resident")
        val r = WireReader(out.body)
        val agent = r.uuid()
        val sess = r.uuid()
        val fromGroup = r.bool()
        val to = r.uuid()
        val regionU32 = r.u32()
        val region = r.uuid()
        val pos = r.vec3()
        val offline = r.u8()
        val dialog = r.u8()
        val imSession = r.uuid()
        val timestamp = r.u32()
        val name = r.str1()
        val text = r.str2()
        val bucket = r.bin2()
        val estate = r.u32()
        out.id == Msg.ImprovedInstantMessage && out.reliable &&
            agent == chatOwn && sess == loginSession &&
            !fromGroup && to == groupA && regionU32 == 0L &&
            region == UUID(0, 0) && pos.all { it == 0f } &&
            offline == 0 && dialog == ImDialog.SESSION_SEND &&
            imSession == groupSessionOther &&
            timestamp == 0L && name == "Test Resident" &&
            text == "hello" && bucket.isEmpty() && estate == 0L
    }
    check("connect delivers a group IM to onGroupMessage and onInstantMessage still hears it") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val heardGroup = java.util.concurrent.CopyOnWriteArrayList<Incoming.InstantMessage>()
        val heardIm = java.util.concurrent.CopyOnWriteArrayList<Incoming.InstantMessage>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            onInstantMessage = { heardIm += it },
            onGroupMessage = { heardGroup += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.ImprovedInstantMessage,
            groupBody("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "hello group"),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            heardGroup.size == 1 && heardGroup[0].fromName == "Pyn" &&
            heardGroup[0].message == "hello group" &&
            heardGroup[0].dialog == ImDialog.SESSION_SEND &&
            heardGroup[0].fromAgentId == chatOther &&
            heardGroup[0].sessionId == groupA &&
            heardGroup[0].toAgentId == groupA &&
            heardIm.size == 1 &&
            VrImLog.EMPTY.appendIncoming(heardIm[0], chatOwn) == VrImLog.EMPTY
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect without onGroupMessage drops group IMs silently") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val heardIm = java.util.concurrent.CopyOnWriteArrayList<Incoming.InstantMessage>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            onInstantMessage = { heardIm += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.ImprovedInstantMessage,
            groupBody("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "hello group"),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.CONNECTED && heardIm.size == 1
        rc.disconnect(); scope.cancel()
        ok
    }
    check("sendGroupMessage sends a reliable ImprovedInstantMessage dialog 17") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.sendGroupMessage(groupA, groupA, "hello", "Test Resident")
        val msg = created[0].sent.firstOrNull { it.id == Msg.ImprovedInstantMessage }
        val ok = if (msg == null) {
            false
        } else {
            val r = WireReader(msg.body)
            val agent = r.uuid()
            val sess = r.uuid()
            val fromGroup = r.bool()
            val to = r.uuid()
            val regionU32 = r.u32()
            val region = r.uuid()
            val pos = r.vec3()
            val offline = r.u8()
            val dialog = r.u8()
            val imSession = r.uuid()
            val timestamp = r.u32()
            val name = r.str1()
            val text = r.str2()
            result is RegionConnectResult.Connected && sent && msg.reliable &&
                agent == chatOwn &&
                sess == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
                !fromGroup && to == groupA && regionU32 == 0L &&
                region == UUID(0, 0) && pos.all { it == 0f } &&
                offline == 0 && dialog == ImDialog.SESSION_SEND &&
                imSession == groupA &&
                timestamp == 0L && name == "Test Resident" && text == "hello"
        }
        rc.disconnect(); scope.cancel()
        ok
    }
    check("sendGroupMessage before connect and after disconnect sends nothing") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val before = rc.sendGroupMessage(groupA, groupA, "hello", "Test Resident")
        val result = runBlocking { rc.connect(connectFacts()) }
        rc.disconnect()
        val after = rc.sendGroupMessage(groupA, groupA, "hello", "Test Resident")
        val ok = !before && result is RegionConnectResult.Connected && !after &&
            created[0].sent.none { it.id == Msg.ImprovedInstantMessage }
        scope.cancel()
        ok
    }

    // --- 60. M6 chat, step 6 — the group session view + reply
    // composer + the group-name resolution (docs/M6-CHAT.md,
    // step 6): the session list + one session's log + composer
    // on the same quad panel, reached from the chat view's
    // GROUPS button, the VR keyboard typing the group draft,
    // and the sessions named from AgentGroupDataUpdate via the
    // region connect's onAgentGroupData listener.
    fun groupDataBody(agent: UUID, groups: List<Pair<UUID, String>>): ByteArray {
        val w = WireWriter().uuid(agent).u8(groups.size)
        for ((gid, name) in groups) {
            w.uuid(gid).u64(0L).bool(true).uuid(UUID(0, 0)).s32(0).str1(name)
        }
        return w.toByteArray()
    }
    check("group listedSessions puts the latest first, then the rest newest-created first") {
        var log = VrGroupLog.EMPTY
        repeat(12) { i ->
            log = log.appendIncoming(
                groupIncoming("Pyn", chatOther, groupA, UUID(0, i.toLong()), ImDialog.SESSION_SEND, "hi"),
                chatOwn,
            )
        }
        VrGroupLog.EMPTY.listedSessions().isEmpty() &&
            log.listedSessions().size == 12 &&
            log.listedSessions().take(GROUP_PANEL_VISIBLE_SESSIONS).size == GROUP_PANEL_VISIBLE_SESSIONS &&
            log.listedSessions().first().sessionId == UUID(0, 11) &&
            log.listedSessions()[1].sessionId == UUID(0, 10)
    }
    check("group session panelLines shows the newest 9, oldest first") {
        var log = VrGroupLog.EMPTY
        repeat(12) { i ->
            log = log.appendIncoming(
                groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "line $i"), chatOwn,
            )
        }
        val shown = log.session(groupA)?.panelLines() ?: emptyList()
        shown.size == GROUP_PANEL_VISIBLE_LINES &&
            shown.first().text == "line 3" &&
            shown.last().text == "line 11" &&
            VrGroupLog.EMPTY.session(groupA)?.panelLines() == null
    }
    check("group session view shows only its own session's lines") {
        val log = VrGroupLog.EMPTY
            .appendIncoming(
                groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "for a"), chatOwn,
            )
            .appendIncoming(
                groupIncoming("Sen", imSen, groupB, groupB, ImDialog.SESSION_SEND, "for b"), chatOwn,
            )
        val a = log.session(groupA)?.panelLines() ?: emptyList()
        val b = log.session(groupB)?.panelLines() ?: emptyList()
        a.size == 1 && a[0].text == "for a" &&
            b.size == 1 && b[0].text == "for b"
    }
    check("group keyboard field GROUP labels GROUP and is never a form hit") {
        LoginFormLayout.label(LoginFormField.GROUP) == "GROUP" &&
            LoginFormLayout.rect(LoginFormField.GROUP).let { it.w == 0f && it.h == 0f } &&
            LoginFormLayout.fieldAt(0.5f, 0.5f) != LoginFormField.GROUP &&
            LoginFormLayout.fieldAt(0f, 0f) != LoginFormField.GROUP
    }
    check("chat panel itemAt hits the GROUPS button centre and the button sits clear of the other rects") {
        val button = ChatPanelLayout.groupButton
        val inside = button.x >= 0f && button.y >= 0f && button.w > 0f && button.h > 0f &&
            button.x + button.w <= 1f && button.y + button.h <= 1f
        val others = listOf(
            ChatPanelLayout.logArea, ChatPanelLayout.composerBox,
            ChatPanelLayout.sendButton, ChatPanelLayout.doneButton,
            ChatPanelLayout.imButton,
        )
        val overlap = others.any { b ->
            button.x < b.x + b.w && b.x < button.x + button.w &&
                button.y < b.y + b.h && b.y < button.y + button.h
        }
        ChatPanelLayout.itemAt(button.x + button.w / 2f, button.y + button.h / 2f) == ChatPanelItem.GROUPS &&
            inside && !overlap
    }
    check("chat panel render draws the GROUPS button, teal, top-left") {
        val pixels = renderChatPanelPixels(ChatPanelState(), 1024, 512)
        val (x, y, w, h) = formRectPx(ChatPanelLayout.groupButton, 1024, 512)
        formIs(formPx(pixels, 1024, x + 3, y + 2), 45, 212, 191) &&
            formCount(pixels, 1024, x, y, w, h, 13, 17, 23) > 0
    }
    check("chat panel render badges the GROUPS button with the unread count") {
        val plain = renderChatPanelPixels(ChatPanelState(groupUnread = 0), 1024, 512)
        val badged = renderChatPanelPixels(ChatPanelState(groupUnread = 2), 1024, 512)
        val (x, y, w, h) = formRectPx(ChatPanelLayout.groupButton, 1024, 512)
        formCount(badged, 1024, x, y, w, h, 13, 17, 23) >
            formCount(plain, 1024, x, y, w, h, 13, 17, 23)
    }
    check("group list render draws the rows, unread bright, read dim") {
        val log = VrGroupLog.EMPTY
            .appendIncoming(
                groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "one"), chatOwn,
            )
            .appendIncoming(
                groupIncoming("Sen", imSen, groupB, groupB, ImDialog.SESSION_SEND, "hey"), chatOwn,
            )
            .markRead(groupB)
        val pixels = renderGroupPanelPixels(
            GroupPanelState(mode = GroupPanelMode.LIST, sessions = log.listedSessions()), 1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        formCount(pixels, 1024, lx, ly, lw, lh, 235, 240, 245) > 0 &&
            formCount(pixels, 1024, lx, ly, lw, lh, 203, 213, 225) > 0
    }
    check("group list render shows NO GROUPS YET for an empty log and not for a full one") {
        val empty = renderGroupPanelPixels(GroupPanelState(mode = GroupPanelMode.LIST), 1024, 512)
        val log = VrGroupLog.EMPTY.appendIncoming(
            groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "hello"), chatOwn,
        )
        val full = renderGroupPanelPixels(
            GroupPanelState(mode = GroupPanelMode.LIST, sessions = log.listedSessions()), 1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        formCount(empty, 1024, lx, ly, lw, lh, 203, 213, 225) > 0 &&
            formCount(full, 1024, lx, ly, lw, lh, 203, 213, 225) == 0
    }
    check("group session render draws the group title, the lines, and BACK, and hides the IMS and GROUPS buttons") {
        val log = VrGroupLog.EMPTY
            .appendIncoming(
                groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "hello"), chatOwn,
            )
            .appendIncoming(
                groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "hey"), chatOwn,
            )
            .namedByGroup(groupA, "Titans")
        val session = log.session(groupA)!!
        val pixels = renderGroupPanelPixels(
            GroupPanelState(
                mode = GroupPanelMode.SESSION, groupName = session.displayName(),
                lines = session.panelLines(),
            ),
            1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ChatPanelLayout.logArea, 1024, 512)
        val (bx, by, bw, bh) = formRectPx(ChatPanelLayout.doneButton, 1024, 512)
        val (ix, iy, iw, ih) = formRectPx(ChatPanelLayout.imButton, 1024, 512)
        val (gx, gy, gw, gh) = formRectPx(ChatPanelLayout.groupButton, 1024, 512)
        formCount(pixels, 1024, 0, 0, 1024, 48, 235, 240, 245) > 0 &&
            formCount(pixels, 1024, lx, ly, lw, lh, 235, 240, 245) > 0 &&
            formIs(formPx(pixels, 1024, bx + 3, by + 2), 45, 212, 191) &&
            formCount(pixels, 1024, ix, iy, iw, ih, 45, 212, 191) == 0 &&
            formCount(pixels, 1024, gx, gy, gw, gh, 45, 212, 191) == 0
    }
    check("group session render dims SEND while the draft is blank") {
        val blank = renderGroupPanelPixels(
            GroupPanelState(mode = GroupPanelMode.SESSION, groupName = "Titans", draft = ""), 1024, 512,
        )
        val typed = renderGroupPanelPixels(
            GroupPanelState(mode = GroupPanelMode.SESSION, groupName = "Titans", draft = "hi"), 1024, 512,
        )
        val (x, y, w, h) = formRectPx(ChatPanelLayout.sendButton, 1024, 512)
        formIs(formPx(blank, 1024, x + 3, y + 2), 24, 90, 84) &&
            formIs(formPx(typed, 1024, x + 3, y + 2), 45, 212, 191) &&
            formCount(typed, 1024, x, y, w, h, 13, 17, 23) > 0
    }
    check("group session render draws the draft and the caret in the composer") {
        val empty = renderGroupPanelPixels(
            GroupPanelState(mode = GroupPanelMode.SESSION, groupName = "Titans", draft = ""), 1024, 512,
        )
        val typed = renderGroupPanelPixels(
            GroupPanelState(mode = GroupPanelMode.SESSION, groupName = "Titans", draft = "HELLO", cursor = 5),
            1024, 512,
        )
        val (x, y, w, h) = formRectPx(ChatPanelLayout.composerBox, 1024, 512)
        formCount(typed, 1024, x, y, w, h, 235, 240, 245) >
            formCount(empty, 1024, x, y, w, h, 235, 240, 245) &&
            formCount(empty, 1024, x, y, w, h, 203, 213, 225) > 0
    }
    check("group list hitAt maps rows and BACK, and no hit outside them") {
        val row0 = GroupPanelLayout.hitAt(0.5f, 0.1211f)
        val row8 = GroupPanelLayout.hitAt(0.5f, 0.5586f)
        val back = GroupPanelLayout.hitAt(0.5f, 0.8086f)
        row0 == GroupPanelHit.SessionRow(0) &&
            row8 == GroupPanelHit.SessionRow(8) &&
            back == GroupPanelHit.Back &&
            GroupPanelLayout.hitAt(0.5f, 0.9f) == null &&
            GroupPanelLayout.hitAt(Float.NaN, 0.5f) == null &&
            GroupPanelLayout.hitAt(0.5f, Float.NaN) == null
    }
    check("group namedByGroup names every session of the group, and a blank or unknown name names nothing") {
        val log = VrGroupLog.EMPTY
            .appendIncoming(
                groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "one"), chatOwn,
            )
            .appendIncoming(
                groupIncoming("Sen", imSen, groupA, groupSessionOther, ImDialog.SESSION_SEND, "two"), chatOwn,
            )
            .appendIncoming(
                groupIncoming("Sen", imSen, groupB, groupB, ImDialog.SESSION_SEND, "hey"), chatOwn,
            )
        val named = log.namedByGroup(groupA, "Titans")
        val blank = log.namedByGroup(groupA, "")
        val unknown = log.namedByGroup(UUID(0, 42), "Ghost")
        named.session(groupA)?.displayName() == "Titans" &&
            named.session(groupSessionOther)?.displayName() == "Titans" &&
            named.session(groupB)?.displayName() == GROUP_FALLBACK_NAME &&
            named.session(groupA)?.lines?.size == 1 &&
            named.session(groupA)?.unread == 1 &&
            blank == log && unknown == log
    }
    check("group applyGroupData names from the group list and keeps the lines and unread counts") {
        val log = VrGroupLog.EMPTY
            .appendIncoming(
                groupIncoming("Pyn", chatOther, groupA, groupA, ImDialog.SESSION_SEND, "one"), chatOwn,
            )
            .appendIncoming(
                groupIncoming("Sen", imSen, groupB, groupB, ImDialog.SESSION_SEND, "hey"), chatOwn,
            )
        val applied = log.applyGroupData(
            listOf(
                GroupInfo(groupA, "Titans", true),
                GroupInfo(groupB, "", true),
                GroupInfo(UUID(0, 42), "Ghost", true),
            ),
        )
        applied.session(groupA)?.displayName() == "Titans" &&
            applied.session(groupB)?.displayName() == GROUP_FALLBACK_NAME &&
            applied.session(UUID(0, 42)) == null &&
            applied.session(groupA)?.lines?.size == 1 &&
            applied.session(groupA)?.unread == 1 &&
            applied.session(groupB)?.unread == 1 &&
            applied.totalUnread == 2 &&
            VrGroupLog.EMPTY.applyGroupData(listOf(GroupInfo(groupA, "Titans", true))) == VrGroupLog.EMPTY
    }
    check("connect delivers AgentGroupDataUpdate to onAgentGroupData") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val heard = java.util.concurrent.CopyOnWriteArrayList<Incoming.AgentGroupData>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            onAgentGroupData = { heard += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.AgentGroupDataUpdate,
            groupDataBody(chatOwn, listOf(groupA to "Titans", groupB to "Second")),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            heard.size == 1 && heard[0].agentId == chatOwn &&
            heard[0].groups.size == 2 &&
            heard[0].groups[0] == GroupInfo(groupA, "Titans", true) &&
            heard[0].groups[1] == GroupInfo(groupB, "Second", true)
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect without onAgentGroupData drops group lists silently") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.AgentGroupDataUpdate,
            groupDataBody(chatOwn, listOf(groupA to "Titans")),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.CONNECTED
        rc.disconnect(); scope.cancel()
        ok
    }
    check("group panel render requires a positive size") {
        runCatching {
            renderGroupPanelPixels(GroupPanelState(mode = GroupPanelMode.LIST), 0, 512)
        }.isFailure &&
            runCatching {
                renderGroupPanelPixels(GroupPanelState(mode = GroupPanelMode.LIST), 1024, 0)
            }.isFailure
    }

    // --- 61. M6 chat, step 7 — typing notices as presence in
    // the IM thread view (docs/M6-CHAT.md, step 7): dialogs
    // 41/42 feed a per-peer typing presence with a 15 s expiry,
    // the region connect delivering them to an onTyping
    // listener, and the IM panel showing "(typing)" on the
    // peer's list row and "… is typing..." on their open thread.
    check("typing start records the peer and the line reads 'Pyn is typing...'") {
        val typing = VrTyping.EMPTY.note(
            imIncoming("Pyn", chatOther, chatOwn, ImDialog.TYPING_START, ""), chatOwn, 1_000L,
        )
        typing.isTyping(chatOther, 1_000L) &&
            typing.typingLine(chatOther, 1_000L) == "Pyn is typing..." &&
            !typing.isTyping(imSen, 1_000L) &&
            typing.typingLine(imSen, 1_000L) == null &&
            typing.isTyping(chatOther)
    }
    check("typing start with a blank name reads Resident") {
        val typing = VrTyping.EMPTY.note(
            imIncoming("", chatOther, chatOwn, ImDialog.TYPING_START, ""), chatOwn, 1_000L,
        )
        typing.typingLine(chatOther, 1_000L) == "Resident is typing..."
    }
    check("typing stop clears the peer at once") {
        val typing = VrTyping.EMPTY
            .note(imIncoming("Pyn", chatOther, chatOwn, ImDialog.TYPING_START, ""), chatOwn, 1_000L)
            .note(imIncoming("Pyn", chatOther, chatOwn, ImDialog.TYPING_STOP, ""), chatOwn, 2_000L)
        !typing.isTyping(chatOther, 2_000L) && typing.typingLine(chatOther, 2_000L) == null &&
            typing == VrTyping.EMPTY
    }
    check("typing ignores every dialog that is not a typing notice") {
        val start = VrTyping.EMPTY.note(
            imIncoming("Pyn", chatOther, chatOwn, ImDialog.TYPING_START, ""), chatOwn, 1_000L,
        )
        val others = listOf(
            ImDialog.MESSAGE_FROM_AGENT, ImDialog.SESSION_SEND,
            ImDialog.INVENTORY_OFFERED, ImDialog.FRIENDSHIP_OFFERED,
        )
        val after = others.fold(start) { t, dialog ->
            t.note(imIncoming("Pyn", chatOther, chatOwn, dialog, "hello"), chatOwn, 2_000L)
        }
        after == start && VrTyping.EMPTY.note(
            imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "hello"),
            chatOwn, 1_000L,
        ) == VrTyping.EMPTY
    }
    check("typing ignores our own start and stop") {
        val started = VrTyping.EMPTY.note(
            imIncoming("Test Resident", chatOwn, chatOther, ImDialog.TYPING_START, ""), chatOwn, 1_000L,
        )
        val withOther = VrTyping.EMPTY.note(
            imIncoming("Pyn", chatOther, chatOwn, ImDialog.TYPING_START, ""), chatOwn, 1_000L,
        )
        val stopped = withOther.note(
            imIncoming("Test Resident", chatOwn, chatOther, ImDialog.TYPING_STOP, ""), chatOwn, 2_000L,
        )
        started == VrTyping.EMPTY && stopped == withOther
    }
    check("typing stop for a peer who never started changes nothing") {
        VrTyping.EMPTY.note(
            imIncoming("Pyn", chatOther, chatOwn, ImDialog.TYPING_STOP, ""), chatOwn, 1_000L,
        ) == VrTyping.EMPTY
    }
    check("typing start refreshes the entry so the timeout extends") {
        val typing = VrTyping.EMPTY
            .note(imIncoming("Pyn", chatOther, chatOwn, ImDialog.TYPING_START, ""), chatOwn, 0L)
            .note(imIncoming("Pyn", chatOther, chatOwn, ImDialog.TYPING_START, ""), chatOwn, 10_000L)
        typing.isTyping(chatOther, 20_000L) &&
            typing.isTyping(chatOther, 25_000L) &&
            !typing.isTyping(chatOther, 25_001L)
    }
    check("typing expires at the timeout boundary") {
        val typing = VrTyping.EMPTY.note(
            imIncoming("Pyn", chatOther, chatOwn, ImDialog.TYPING_START, ""), chatOwn, 1_000L,
        )
        typing.isTyping(chatOther, 1_000L + TYPING_TIMEOUT_MS) &&
            typing.typingLine(chatOther, 1_000L + TYPING_TIMEOUT_MS) == "Pyn is typing..." &&
            !typing.isTyping(chatOther, 1_000L + TYPING_TIMEOUT_MS + 1) &&
            typing.typingLine(chatOther, 1_000L + TYPING_TIMEOUT_MS + 1) == null
    }
    check("typing prune drops expired entries, keeps fresh ones, and returns the same value when nothing expired") {
        val typing = VrTyping.EMPTY
            .note(imIncoming("Pyn", chatOther, chatOwn, ImDialog.TYPING_START, ""), chatOwn, 0L)
            .note(imIncoming("Sen", imSen, chatOwn, ImDialog.TYPING_START, ""), chatOwn, 10_000L)
        val pruned = typing.prune(20_000L)
        pruned.entries.size == 1 && pruned.isTyping(imSen, 20_000L) &&
            !pruned.isTyping(chatOther, 20_000L) &&
            pruned.prune(20_000L) === pruned
    }
    check("typing Resident entry upgrades to the real name on a later start, and a blank name never overwrites a real one") {
        val typing = VrTyping.EMPTY
            .note(imIncoming("", chatOther, chatOwn, ImDialog.TYPING_START, ""), chatOwn, 0L)
            .note(imIncoming("Pyn", chatOther, chatOwn, ImDialog.TYPING_START, ""), chatOwn, 100L)
            .note(imIncoming("", chatOther, chatOwn, ImDialog.TYPING_START, ""), chatOwn, 200L)
        typing.typingLine(chatOther, 200L) == "Pyn is typing..."
    }
    check("typing clearFor ends one peer's typing and leaves the other, and clear empties the presence") {
        val typing = VrTyping.EMPTY
            .note(imIncoming("Pyn", chatOther, chatOwn, ImDialog.TYPING_START, ""), chatOwn, 1_000L)
            .note(imIncoming("Sen", imSen, chatOwn, ImDialog.TYPING_START, ""), chatOwn, 1_000L)
        val cleared = typing.clearFor(chatOther)
        cleared.entries.size == 1 && cleared.isTyping(imSen, 1_000L) &&
            cleared.clearFor(chatOther) === cleared &&
            typing.clear() == VrTyping.EMPTY
    }
    check("typing line is null for an unknown peer") {
        VrTyping.EMPTY.typingLine(chatOther, 1_000L) == null
    }
    check("connect delivers typing notices to onTyping and onInstantMessage still hears them") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val heardTyping = java.util.concurrent.CopyOnWriteArrayList<Incoming.InstantMessage>()
        val heardIm = java.util.concurrent.CopyOnWriteArrayList<Incoming.InstantMessage>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            onInstantMessage = { heardIm += it },
            onTyping = { heardTyping += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.ImprovedInstantMessage,
            imBody("Pyn", chatOther, ImDialog.TYPING_START, ""),
        )
        created[0].emitReceived(
            Msg.ImprovedInstantMessage,
            imBody("Pyn", chatOther, ImDialog.TYPING_STOP, ""),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            heardTyping.size == 2 &&
            heardTyping[0].dialog == ImDialog.TYPING_START &&
            heardTyping[1].dialog == ImDialog.TYPING_STOP &&
            heardTyping[0].fromAgentId == chatOther &&
            heardIm.size == 2 &&
            VrImLog.EMPTY.appendIncoming(heardTyping[0], chatOwn) == VrImLog.EMPTY
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect without onTyping drops typing notices silently") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.ImprovedInstantMessage,
            imBody("Pyn", chatOther, ImDialog.TYPING_START, ""),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.CONNECTED
        rc.disconnect(); scope.cancel()
        ok
    }
    check("im list render marks a typing peer's row with (typing)") {
        val log = VrImLog.EMPTY.appendIncoming(
            imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "hello"), chatOwn,
        ).markRead(chatOther)
        val plain = renderImPanelPixels(
            ImPanelState(
                mode = ImPanelMode.LIST,
                threads = log.listedThreads(),
            ),
            1024, 512,
        )
        val typed = renderImPanelPixels(
            ImPanelState(
                mode = ImPanelMode.LIST,
                threads = log.listedThreads(),
                typingPeers = setOf(chatOther),
            ),
            1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        formCount(typed, 1024, lx, ly, lw, lh, 203, 213, 225) >
            formCount(plain, 1024, lx, ly, lw, lh, 203, 213, 225)
    }
    check("im thread render draws the typing line teal in the status area, and hides it when a status is showing") {
        val log = VrImLog.EMPTY.appendIncoming(
            imIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "hello"), chatOwn,
        )
        val thread = log.thread(chatOther)!!
        val typing = renderImPanelPixels(
            ImPanelState(
                mode = ImPanelMode.THREAD,
                peerName = thread.peerName,
                lines = thread.panelLines(),
                typingLine = "Pyn is typing...",
            ),
            1024, 512,
        )
        val plain = renderImPanelPixels(
            ImPanelState(
                mode = ImPanelMode.THREAD,
                peerName = thread.peerName,
                lines = thread.panelLines(),
            ),
            1024, 512,
        )
        val statused = renderImPanelPixels(
            ImPanelState(
                mode = ImPanelMode.THREAD,
                peerName = thread.peerName,
                lines = thread.panelLines(),
                status = "SENT",
                typingLine = "Pyn is typing...",
            ),
            1024, 512,
        )
        formCount(typing, 1024, 100, 465, 824, 30, 45, 212, 191) > 0 &&
            formCount(plain, 1024, 100, 465, 824, 30, 45, 212, 191) == 0 &&
            formCount(statused, 1024, 100, 465, 824, 30, 45, 212, 191) == 0
    }

    // --- 62. M6 chat, step 8 — inventory offers as their own
    // accept/decline model (docs/M6-CHAT.md, step 8): dialogs
    // 4/9 feed a per-session offer log with the item's asset
    // type + id from the bucket, the region connect delivering
    // them to an onInventoryOffer listener, and the answer
    // (dialog 5/6, or 10/11 for a task offer) echoing the
    // offer's bucket back on its session id.
    val offerItem = UUID.fromString("66666666-6666-6666-6666-666666666666")
    val offerSession = UUID.fromString("77777777-7777-7777-7777-777777777777")
    val offerSession2 = UUID.fromString("88888888-8888-8888-8888-888888888888")
    fun offerIncoming(
        fromName: String,
        fromAgentId: UUID,
        toAgentId: UUID,
        dialog: Int,
        message: String,
        assetType: Int,
        objectId: UUID?,
        sessionId: UUID,
        bucket: ByteArray? = null,
    ) = Incoming.InstantMessage(
        false, fromAgentId, toAgentId, imRegion,
        floatArrayOf(128f, 128f, 30f), 0, dialog,
        sessionId, 0L,
        fromName, message,
        bucket ?: Messages.encodeInventoryOfferBucket(assetType, objectId ?: UUID(0, 0)),
    )
    /** A minimal ImprovedInstantMessage body carrying an offer bucket on the offer's session id. */
    fun offerBody(
        fromName: String,
        fromAgentId: UUID,
        dialog: Int,
        message: String,
        bucket: ByteArray,
        sessionId: UUID,
    ): ByteArray {
        val toAgentId = UUID.fromString("11111111-1111-1111-1111-111111111111")
        return WireWriter().uuid(fromAgentId).uuid(UUID.fromString("22222222-2222-2222-2222-222222222222"))
            .bool(false).uuid(toAgentId).u32(0).uuid(UUID(0, 0))
            .vec3(0f, 0f, 0f).u8(0).u8(dialog)
            .uuid(sessionId).u32(0)
            .str1(fromName).str2(message).bin2(bucket).u32(0).toByteArray()
    }
    check("offer dialog 4 appends with the item name and asset label") {
        val log = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "a gift", 6, offerItem, offerSession),
            chatOwn,
        )
        val entry = log.entry(offerSession)
        log.entries.size == 1 && log.latestSessionId == offerSession &&
            entry?.fromId == chatOther && entry?.fromName == "Pyn" &&
            entry?.text == "a gift" && entry?.assetType == 6 &&
            entry?.objectId == offerItem && entry?.isTaskOffer == false &&
            entry?.assetTypeLabel == "Object" && entry?.describe() == "Pyn: a gift" &&
            entry?.answer == OfferAnswerState.PENDING && log.totalUnanswered == 1 &&
            log.latestEntry == entry
    }
    check("offer dialog 9 appends as a task offer from the object") {
        val log = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Giver Box", chatOther, chatOwn, ImDialog.TASK_INVENTORY_OFFERED, "a prize", 10, offerItem, offerSession),
            chatOwn,
        )
        val entry = log.entry(offerSession)
        entry?.isTaskOffer == true && entry?.fromId == chatOther &&
            entry?.assetTypeLabel == "Script" && entry?.describe() == "Giver Box: a prize" &&
            log.totalUnanswered == 1
    }
    check("offer ignores every dialog that is not an inventory offer") {
        val offered = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "a gift", 6, offerItem, offerSession),
            chatOwn,
        )
        val others = listOf(
            ImDialog.MESSAGE_FROM_AGENT, ImDialog.SESSION_SEND,
            ImDialog.FRIENDSHIP_OFFERED, ImDialog.TYPING_START,
        )
        val after = others.fold(offered) { log, dialog ->
            log.appendIncoming(
                offerIncoming("Pyn", chatOther, chatOwn, dialog, "hello", 6, offerItem, offerSession2),
                chatOwn,
            )
        }
        after == offered && VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "hello", 6, offerItem, offerSession),
            chatOwn,
        ) == VrOfferLog.EMPTY
    }
    check("offer ignores our own offer") {
        VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Test Resident", chatOwn, chatOther, ImDialog.INVENTORY_OFFERED, "a gift", 6, offerItem, offerSession),
            chatOwn,
        ) == VrOfferLog.EMPTY
    }
    check("offer blank sender reads Resident and upgrades on a re-offer, and a blank name never overwrites a real one") {
        val log = VrOfferLog.EMPTY
            .appendIncoming(
                offerIncoming("", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "a gift", 6, offerItem, offerSession),
                chatOwn,
            )
            .appendIncoming(
                offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "a gift", 6, offerItem, offerSession),
                chatOwn,
            )
            .appendIncoming(
                offerIncoming("", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "a gift", 6, offerItem, offerSession),
                chatOwn,
            )
        log.entries.size == 1 && log.entry(offerSession)?.fromName == "Pyn" &&
            log.entry(offerSession)?.describe() == "Pyn: a gift"
    }
    check("offer blank item name falls back to the asset label, and the offer still stands") {
        val log = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "   ", 0, offerItem, offerSession),
            chatOwn,
        )
        val entry = log.entry(offerSession)
        log.entries.size == 1 && entry?.displayText() == "Texture" &&
            entry?.describe() == "Pyn: Texture" && log.totalUnanswered == 1
    }
    check("offer re-offer of an unanswered session replaces it, and a re-offer of an answered session is ignored") {
        val offered = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "a gift", 6, offerItem, offerSession),
            chatOwn,
        )
        val refreshed = offered.appendIncoming(
            offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "a better gift", 6, offerItem, offerSession),
            chatOwn,
        )
        val answered = refreshed.markAnswered(offerSession, true)
        val reoffered = answered.appendIncoming(
            offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "a gift again", 6, offerItem, offerSession),
            chatOwn,
        )
        refreshed.entries.size == 1 &&
            refreshed.entry(offerSession)?.text == "a better gift" &&
            refreshed.entry(offerSession)?.answer == OfferAnswerState.PENDING &&
            reoffered == answered &&
            reoffered.entry(offerSession)?.text == "a better gift"
    }
    check("offer markAnswered accepts then a second answer is a no-op, and decline marks DECLINED") {
        val log = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "a gift", 6, offerItem, offerSession),
            chatOwn,
        )
        val accepted = log.markAnswered(offerSession, true)
        val again = accepted.markAnswered(offerSession, false)
        val other = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Sen", imSen, chatOwn, ImDialog.INVENTORY_OFFERED, "no thanks", 7, offerItem, offerSession2),
            chatOwn,
        ).markAnswered(offerSession2, false)
        accepted.entry(offerSession)?.answer == OfferAnswerState.ACCEPTED &&
            accepted.totalUnanswered == 0 &&
            again === accepted &&
            log.markAnswered(offerSession2, true) === log &&
            other.entry(offerSession2)?.answer == OfferAnswerState.DECLINED &&
            other.totalUnanswered == 0
    }
    check("offer log caps at 20 entries, oldest dropped, latest kept") {
        var log = VrOfferLog.EMPTY
        repeat(OFFER_MAX_ENTRIES + 1) { i ->
            log = log.appendIncoming(
                offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "gift $i", 6, offerItem, UUID(0, i.toLong())),
                chatOwn,
            )
        }
        log.entries.size == OFFER_MAX_ENTRIES &&
            log.entry(UUID(0, 0)) == null &&
            log.entry(UUID(0, 1)) != null &&
            log.latestSessionId == UUID(0, OFFER_MAX_ENTRIES.toLong()) &&
            log.latestEntry?.text == "gift $OFFER_MAX_ENTRIES"
    }
    check("offer clear empties the log") {
        val log = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "a gift", 6, offerItem, offerSession),
            chatOwn,
        )
        log.clear() == VrOfferLog.EMPTY && log.totalUnanswered == 1
    }
    check("offer send builds a reliable ImprovedInstantMessage dialog 5 on the offer session with the bucket echoed") {
        val loginSession = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val entry = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "a gift", 6, offerItem, offerSession),
            chatOwn,
        ).entry(offerSession)!!
        val out = OfferSend(entry, true).toOutgoing(chatOwn, loginSession, "Test Resident")
        val r = WireReader(out.body)
        val agent = r.uuid()
        val sess = r.uuid()
        val fromGroup = r.bool()
        val to = r.uuid()
        val regionU32 = r.u32()
        val region = r.uuid()
        val pos = r.vec3()
        val offline = r.u8()
        val dialog = r.u8()
        val imSession = r.uuid()
        val timestamp = r.u32()
        val name = r.str1()
        val text = r.str2()
        val bucket = r.bin2()
        val estate = r.u32()
        out.id == Msg.ImprovedInstantMessage && out.reliable &&
            agent == chatOwn && sess == loginSession &&
            !fromGroup && to == chatOther && regionU32 == 0L &&
            region == UUID(0, 0) && pos.all { it == 0f } &&
            offline == 0 && dialog == ImDialog.INVENTORY_ACCEPTED &&
            imSession == offerSession &&
            timestamp == 0L && name == "Test Resident" && text == "" &&
            bucket.contentEquals(Messages.encodeInventoryOfferBucket(6, offerItem)) && estate == 0L
    }
    check("offer send decline builds dialog 6, and a task offer builds dialog 10 on accept and 11 on decline") {
        val loginSession = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val entry = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "a gift", 6, offerItem, offerSession),
            chatOwn,
        ).entry(offerSession)!!
        val task = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Giver Box", chatOther, chatOwn, ImDialog.TASK_INVENTORY_OFFERED, "a prize", 10, offerItem, offerSession2),
            chatOwn,
        ).entry(offerSession2)!!
        fun dialogOf(out: Outgoing): Int {
            val r = WireReader(out.body)
            r.uuid(); r.uuid(); r.bool(); r.uuid(); r.u32(); r.uuid(); r.vec3(); r.u8()
            return r.u8()
        }
        dialogOf(OfferSend(entry, false).toOutgoing(chatOwn, loginSession, "Test Resident")) == ImDialog.INVENTORY_DECLINED &&
            dialogOf(OfferSend(task, true).toOutgoing(chatOwn, loginSession, "Test Resident")) == ImDialog.TASK_INVENTORY_ACCEPTED &&
            dialogOf(OfferSend(task, false).toOutgoing(chatOwn, loginSession, "Test Resident")) == ImDialog.TASK_INVENTORY_DECLINED
    }
    check("offer send with an empty bucket answers bucketless") {
        val loginSession = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val entry = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "a gift", -1, null, offerSession, bucket = ByteArray(0)),
            chatOwn,
        ).entry(offerSession)!!
        val out = OfferSend(entry, true).toOutgoing(chatOwn, loginSession, "Test Resident")
        val r = WireReader(out.body)
        r.uuid(); r.uuid(); r.bool(); r.uuid(); r.u32(); r.uuid(); r.vec3(); r.u8(); r.u8(); r.uuid(); r.u32(); r.str1(); r.str2()
        r.bin2().isEmpty() && entry.assetType == -1 && entry.objectId == null
    }
    check("connect delivers an inventory offer to onInventoryOffer and onInstantMessage still hears it") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val heardOffer = java.util.concurrent.CopyOnWriteArrayList<Incoming.InstantMessage>()
        val heardIm = java.util.concurrent.CopyOnWriteArrayList<Incoming.InstantMessage>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            onInstantMessage = { heardIm += it },
            onInventoryOffer = { heardOffer += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.ImprovedInstantMessage,
            offerBody("Pyn", chatOther, ImDialog.INVENTORY_OFFERED, "a gift", Messages.encodeInventoryOfferBucket(6, offerItem), offerSession),
        )
        created[0].emitReceived(
            Msg.ImprovedInstantMessage,
            offerBody("Giver Box", chatOther, ImDialog.TASK_INVENTORY_OFFERED, "a prize", Messages.encodeInventoryOfferBucket(10, offerItem), offerSession2),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            heardOffer.size == 2 &&
            heardOffer[0].dialog == ImDialog.INVENTORY_OFFERED &&
            heardOffer[0].sessionId == offerSession &&
            heardOffer[0].fromAgentId == chatOther &&
            Messages.parseInventoryOfferBucket(heardOffer[0].binaryBucket).assetType == 6 &&
            Messages.parseInventoryOfferBucket(heardOffer[0].binaryBucket).objectId == offerItem &&
            heardOffer[1].dialog == ImDialog.TASK_INVENTORY_OFFERED &&
            heardIm.size == 2 &&
            VrImLog.EMPTY.appendIncoming(heardOffer[0], chatOwn) == VrImLog.EMPTY
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect without onInventoryOffer drops offers silently") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.ImprovedInstantMessage,
            offerBody("Pyn", chatOther, ImDialog.INVENTORY_OFFERED, "a gift", Messages.encodeInventoryOfferBucket(6, offerItem), offerSession),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.CONNECTED
        rc.disconnect(); scope.cancel()
        ok
    }
    check("answerInventoryOffer sends a reliable ImprovedInstantMessage dialog 5, and a decline sends dialog 6") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val entry = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "a gift", 6, offerItem, offerSession),
            chatOwn,
        ).entry(offerSession)!!
        val other = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Sen", imSen, chatOwn, ImDialog.INVENTORY_OFFERED, "no thanks", 7, offerItem, offerSession2),
            chatOwn,
        ).entry(offerSession2)!!
        val accepted = rc.answerInventoryOffer(entry, true, "Test Resident")
        val declined = rc.answerInventoryOffer(other, false, "Test Resident")
        val ims = created[0].sent.filter { it.id == Msg.ImprovedInstantMessage }
        fun dialogOf(out: Outgoing): Int {
            val r = WireReader(out.body)
            r.uuid(); r.uuid(); r.bool(); r.uuid(); r.u32(); r.uuid(); r.vec3(); r.u8()
            return r.u8()
        }
        fun sessionOf(out: Outgoing): UUID {
            val r = WireReader(out.body)
            r.uuid(); r.uuid(); r.bool(); r.uuid(); r.u32(); r.uuid(); r.vec3(); r.u8(); r.u8()
            return r.uuid()
        }
        val ok = result is RegionConnectResult.Connected && accepted && declined &&
            ims.size == 2 && ims.all { it.reliable } &&
            dialogOf(ims[0]) == ImDialog.INVENTORY_ACCEPTED &&
            sessionOf(ims[0]) == offerSession &&
            dialogOf(ims[1]) == ImDialog.INVENTORY_DECLINED &&
            sessionOf(ims[1]) == offerSession2
        rc.disconnect(); scope.cancel()
        ok
    }
    check("answerInventoryOffer before connect and after disconnect sends nothing") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val entry = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "a gift", 6, offerItem, offerSession),
            chatOwn,
        ).entry(offerSession)!!
        val before = rc.answerInventoryOffer(entry, true, "Test Resident")
        val result = runBlocking { rc.connect(connectFacts()) }
        rc.disconnect()
        val after = rc.answerInventoryOffer(entry, true, "Test Resident")
        val ok = !before && result is RegionConnectResult.Connected && !after &&
            created[0].sent.none { it.id == Msg.ImprovedInstantMessage }
        scope.cancel()
        ok
    }

    // --- 63. M6 chat, step 9 — the offer view + ACCEPT /
    // DECLINE buttons (docs/M6-CHAT.md, step 9): the offer
    // list + one offer's details with ACCEPT / DECLINE on the
    // same quad panel, reached from the chat view's OFFERS
    // button, the answer riding the region connect's
    // answerInventoryOffer path step 8 built.
    check("offer listedOffers puts the latest first, then the rest newest-created first") {
        var log = VrOfferLog.EMPTY
        repeat(12) { i ->
            log = log.appendIncoming(
                offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "gift $i", 6, offerItem, UUID(0, i.toLong())),
                chatOwn,
            )
        }
        VrOfferLog.EMPTY.listedOffers().isEmpty() &&
            log.listedOffers().size == 12 &&
            log.listedOffers().take(OFFER_PANEL_VISIBLE_OFFERS).size == OFFER_PANEL_VISIBLE_OFFERS &&
            log.listedOffers().first().sessionId == UUID(0, 11) &&
            log.listedOffers()[1].sessionId == UUID(0, 10)
    }
    check("offer list hitAt maps rows and BACK, and no hit outside them") {
        val row0 = OfferPanelLayout.hitAt(0.5f, 0.1211f)
        val row8 = OfferPanelLayout.hitAt(0.5f, 0.5586f)
        val back = OfferPanelLayout.hitAt(0.5f, 0.8086f)
        row0 == OfferPanelHit.OfferRow(0) &&
            row8 == OfferPanelHit.OfferRow(8) &&
            back == OfferPanelHit.Back &&
            OfferPanelLayout.hitAt(0.5f, 0.9f) == null &&
            OfferPanelLayout.hitAt(Float.NaN, 0.5f) == null &&
            OfferPanelLayout.hitAt(0.5f, Float.NaN) == null
    }
    check("offer detail hitAt maps ACCEPT, DECLINE and BACK, and no hit outside them") {
        val accept = OfferDetailLayout.hitAt(0.2618f, 0.6758f)
        val decline = OfferDetailLayout.hitAt(0.7383f, 0.6758f)
        val back = OfferDetailLayout.hitAt(0.5f, 0.8086f)
        accept == OfferDetailHit.Accept &&
            decline == OfferDetailHit.Decline &&
            back == OfferDetailHit.Back &&
            OfferDetailLayout.hitAt(0.5f, 0.3f) == null &&
            OfferDetailLayout.hitAt(0.5f, 0.9f) == null &&
            OfferDetailLayout.hitAt(Float.NaN, 0.5f) == null &&
            OfferDetailLayout.hitAt(0.5f, Float.NaN) == null
    }
    check("chat panel itemAt hits the OFFERS button centre and the button sits clear of the other rects") {
        val button = ChatPanelLayout.offerButton
        val inside = button.x >= 0f && button.y >= 0f && button.w > 0f && button.h > 0f &&
            button.x + button.w <= 1f && button.y + button.h <= 1f
        val others = listOf(
            ChatPanelLayout.logArea, ChatPanelLayout.composerBox,
            ChatPanelLayout.sendButton, ChatPanelLayout.doneButton,
            ChatPanelLayout.imButton, ChatPanelLayout.groupButton,
        )
        val overlap = others.any { b ->
            button.x < b.x + b.w && b.x < button.x + button.w &&
                button.y < b.y + b.h && b.y < button.y + button.h
        }
        ChatPanelLayout.itemAt(button.x + button.w / 2f, button.y + button.h / 2f) == ChatPanelItem.OFFERS &&
            inside && !overlap
    }
    check("chat panel render draws the OFFERS button, teal, top row") {
        val pixels = renderChatPanelPixels(ChatPanelState(), 1024, 512)
        val (x, y, w, h) = formRectPx(ChatPanelLayout.offerButton, 1024, 512)
        formIs(formPx(pixels, 1024, x + 3, y + 2), 45, 212, 191) &&
            formCount(pixels, 1024, x, y, w, h, 13, 17, 23) > 0
    }
    check("chat panel render badges the OFFERS button with the unanswered count") {
        val plain = renderChatPanelPixels(ChatPanelState(offerUnanswered = 0), 1024, 512)
        val badged = renderChatPanelPixels(ChatPanelState(offerUnanswered = 2), 1024, 512)
        val (x, y, w, h) = formRectPx(ChatPanelLayout.offerButton, 1024, 512)
        formCount(badged, 1024, x, y, w, h, 13, 17, 23) >
            formCount(plain, 1024, x, y, w, h, 13, 17, 23)
    }
    check("offer list render draws the rows, unanswered bright, answered dim") {
        val log = VrOfferLog.EMPTY
            .appendIncoming(
                offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "one", 6, offerItem, offerSession),
                chatOwn,
            )
            .appendIncoming(
                offerIncoming("Sen", imSen, chatOwn, ImDialog.INVENTORY_OFFERED, "hey", 7, offerItem, offerSession2),
                chatOwn,
            )
            .markAnswered(offerSession2, true)
        val pixels = renderOfferPanelPixels(
            OfferPanelState(mode = OfferPanelMode.LIST, offers = log.listedOffers()), 1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        formCount(pixels, 1024, lx, ly, lw, lh, 235, 240, 245) > 0 &&
            formCount(pixels, 1024, lx, ly, lw, lh, 203, 213, 225) > 0
    }
    check("offer list render shows NO OFFERS YET for an empty log and not for a full one") {
        val empty = renderOfferPanelPixels(OfferPanelState(mode = OfferPanelMode.LIST), 1024, 512)
        val log = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "hello", 6, offerItem, offerSession),
            chatOwn,
        )
        val full = renderOfferPanelPixels(
            OfferPanelState(mode = OfferPanelMode.LIST, offers = log.listedOffers()), 1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        formCount(empty, 1024, lx, ly, lw, lh, 203, 213, 225) > 0 &&
            formCount(full, 1024, lx, ly, lw, lh, 203, 213, 225) == 0
    }
    check("offer detail render draws the details and ACCEPT / DECLINE, teal while pending") {
        val log = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Pyn", chatOther, chatOwn, ImDialog.TASK_INVENTORY_OFFERED, "a prize", 10, offerItem, offerSession),
            chatOwn,
        )
        val entry = log.entry(offerSession)!!
        val pixels = renderOfferPanelPixels(
            OfferPanelState(mode = OfferPanelMode.OFFER, offer = entry), 1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(OfferDetailLayout.detailArea, 1024, 512)
        val (ax, ay, aw, ah) = formRectPx(OfferDetailLayout.acceptButton, 1024, 512)
        val (dx, dy, dw, dh) = formRectPx(OfferDetailLayout.declineButton, 1024, 512)
        formCount(pixels, 1024, lx, ly, lw, lh, 235, 240, 245) > 0 &&
            formIs(formPx(pixels, 1024, ax + 3, ay + 2), 45, 212, 191) &&
            formIs(formPx(pixels, 1024, dx + 3, dy + 2), 45, 212, 191) &&
            formCount(pixels, 1024, ax, ay, aw, ah, 13, 17, 23) > 0 &&
            formCount(pixels, 1024, dx, dy, dw, dh, 13, 17, 23) > 0
    }
    check("offer detail render dims ACCEPT / DECLINE once answered, and draws BACK teal") {
        val log = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "a gift", 6, offerItem, offerSession),
            chatOwn,
        ).markAnswered(offerSession, true)
        val entry = log.entry(offerSession)!!
        val pixels = renderOfferPanelPixels(
            OfferPanelState(mode = OfferPanelMode.OFFER, offer = entry), 1024, 512,
        )
        val (ax, ay, aw, ah) = formRectPx(OfferDetailLayout.acceptButton, 1024, 512)
        val (dx, dy, dw, dh) = formRectPx(OfferDetailLayout.declineButton, 1024, 512)
        val (bx, by, bw, bh) = formRectPx(OfferDetailLayout.backButton, 1024, 512)
        formIs(formPx(pixels, 1024, ax + 3, ay + 2), 24, 90, 84) &&
            formIs(formPx(pixels, 1024, dx + 3, dy + 2), 24, 90, 84) &&
            formIs(formPx(pixels, 1024, bx + 3, by + 2), 45, 212, 191) &&
            formCount(pixels, 1024, ax, ay, aw, ah, 13, 17, 23) > 0
    }
    check("offer panel render requires a positive size") {
        runCatching {
            renderOfferPanelPixels(OfferPanelState(mode = OfferPanelMode.LIST), 0, 512)
        }.isFailure &&
            runCatching {
                renderOfferPanelPixels(OfferPanelState(mode = OfferPanelMode.LIST), 1024, 0)
            }.isFailure &&
            runCatching {
                renderOfferPanelPixels(OfferPanelState(mode = OfferPanelMode.OFFER), 0, 512)
            }.isFailure
    }

    // --- 64. M6 chat, step 10 — friendship offers as their own
    // accept/decline model (docs/M6-CHAT.md, step 10): dialog
    // 38 feeds a per-session friend log, and the answer rides
    // the low AcceptFriendship (297) / DeclineFriendship (298)
    // messages with the offer's session id as the transaction
    // id — never an ImprovedInstantMessage (dialogs 39/40 are
    // what the grid sends the offerer).
    val friendSession = UUID.fromString("99999999-9999-9999-9999-999999999999")
    val friendSession2 = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
    fun friendIncoming(
        fromName: String,
        fromAgentId: UUID,
        toAgentId: UUID,
        dialog: Int,
        message: String,
        sessionId: UUID,
    ) = Incoming.InstantMessage(
        false, fromAgentId, toAgentId, imRegion,
        floatArrayOf(128f, 128f, 30f), 0, dialog,
        sessionId, 0L,
        fromName, message, ByteArray(0),
    )
    /** A minimal ImprovedInstantMessage body carrying dialog 38 on the offer's session id. */
    fun friendBody(
        fromName: String,
        fromAgentId: UUID,
        dialog: Int,
        message: String,
        sessionId: UUID,
    ): ByteArray {
        val toAgentId = UUID.fromString("11111111-1111-1111-1111-111111111111")
        return WireWriter().uuid(fromAgentId).uuid(UUID.fromString("22222222-2222-2222-2222-222222222222"))
            .bool(false).uuid(toAgentId).u32(0).uuid(UUID(0, 0))
            .vec3(0f, 0f, 0f).u8(0).u8(dialog)
            .uuid(sessionId).u32(0)
            .str1(fromName).str2(message).bin2(ByteArray(0)).u32(0).toByteArray()
    }
    check("friend dialog 38 appends with the sender and the offer text") {
        val log = VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "Pyn has offered you friendship", friendSession),
            chatOwn,
        )
        val entry = log.entry(friendSession)
        log.entries.size == 1 && log.latestSessionId == friendSession &&
            entry?.fromId == chatOther && entry?.fromName == "Pyn" &&
            entry?.text == "Pyn has offered you friendship" &&
            entry?.answer == FriendAnswerState.PENDING && log.totalUnanswered == 1 &&
            log.latestEntry == entry &&
            entry?.describe() == "Pyn: Pyn has offered you friendship"
    }
    check("friend ignores every dialog that is not a friendship offer") {
        val offered = VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
            chatOwn,
        )
        val others = listOf(
            ImDialog.MESSAGE_FROM_AGENT, ImDialog.SESSION_SEND,
            ImDialog.INVENTORY_OFFERED, ImDialog.TASK_INVENTORY_OFFERED,
            ImDialog.TYPING_START, ImDialog.TYPING_STOP,
            ImDialog.FRIENDSHIP_ACCEPTED, ImDialog.FRIENDSHIP_DECLINED,
        )
        val after = others.fold(offered) { log, dialog ->
            log.appendIncoming(
                friendIncoming("Pyn", chatOther, chatOwn, dialog, "hello", friendSession2),
                chatOwn,
            )
        }
        after == offered && VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "hello", friendSession),
            chatOwn,
        ) == VrFriendLog.EMPTY
    }
    check("friend ignores our own offer") {
        VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Test Resident", chatOwn, chatOther, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
            chatOwn,
        ) == VrFriendLog.EMPTY
    }
    check("friend blank sender reads Resident and upgrades on a re-offer, and a blank name never overwrites a real one") {
        val log = VrFriendLog.EMPTY
            .appendIncoming(
                friendIncoming("", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
                chatOwn,
            )
            .appendIncoming(
                friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
                chatOwn,
            )
            .appendIncoming(
                friendIncoming("", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
                chatOwn,
            )
        log.entries.size == 1 && log.entry(friendSession)?.fromName == "Pyn" &&
            log.entry(friendSession)?.describe() == "Pyn: be my friend"
    }
    check("friend blank offer text still stands, and the display falls back to the sender alone") {
        val log = VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "   ", friendSession),
            chatOwn,
        )
        val entry = log.entry(friendSession)
        log.entries.size == 1 && entry?.text == "   " &&
            entry?.describe() == "Pyn" && log.totalUnanswered == 1
    }
    check("friend re-offer of an unanswered session replaces it, and a re-offer of an answered session is ignored") {
        val offered = VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
            chatOwn,
        )
        val refreshed = offered.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "please be my friend", friendSession),
            chatOwn,
        )
        val answered = refreshed.markAnswered(friendSession, true)
        val reoffered = answered.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend again", friendSession),
            chatOwn,
        )
        refreshed.entries.size == 1 &&
            refreshed.entry(friendSession)?.text == "please be my friend" &&
            refreshed.entry(friendSession)?.answer == FriendAnswerState.PENDING &&
            reoffered == answered &&
            reoffered.entry(friendSession)?.text == "please be my friend"
    }
    check("friend markAnswered accepts then a second answer is a no-op, and decline marks DECLINED") {
        val log = VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
            chatOwn,
        )
        val accepted = log.markAnswered(friendSession, true)
        val again = accepted.markAnswered(friendSession, false)
        val other = VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Sen", imSen, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession2),
            chatOwn,
        ).markAnswered(friendSession2, false)
        accepted.entry(friendSession)?.answer == FriendAnswerState.ACCEPTED &&
            accepted.totalUnanswered == 0 &&
            again === accepted &&
            log.markAnswered(friendSession2, true) === log &&
            other.entry(friendSession2)?.answer == FriendAnswerState.DECLINED &&
            other.totalUnanswered == 0
    }
    check("friend log caps at 20 entries, oldest dropped, latest kept") {
        var log = VrFriendLog.EMPTY
        repeat(FRIEND_MAX_ENTRIES + 1) { i ->
            log = log.appendIncoming(
                friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "friend $i", UUID(0, i.toLong())),
                chatOwn,
            )
        }
        log.entries.size == FRIEND_MAX_ENTRIES &&
            log.entry(UUID(0, 0)) == null &&
            log.entry(UUID(0, 1)) != null &&
            log.latestSessionId == UUID(0, FRIEND_MAX_ENTRIES.toLong()) &&
            log.latestEntry?.text == "friend $FRIEND_MAX_ENTRIES"
    }
    check("friend clear empties the log") {
        val log = VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
            chatOwn,
        )
        log.clear() == VrFriendLog.EMPTY && log.totalUnanswered == 1
    }
    check("friend send accept builds a reliable AcceptFriendship 297 with the transaction id, the accept flag and the calling-card folder") {
        val loginSession = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val cards = UUID.fromString("33333333-3333-3333-3333-333333333333")
        val entry = VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
            chatOwn,
        ).entry(friendSession)!!
        val out = FriendSend(entry, true, cards).toOutgoing(chatOwn, loginSession)
        val r = WireReader(out.body)
        val agent = r.uuid()
        val sess = r.uuid()
        val transaction = r.uuid()
        val flag = r.u8()
        val folder = r.uuid()
        out.id == Msg.AcceptFriendship && out.reliable &&
            agent == chatOwn && sess == loginSession &&
            transaction == friendSession && flag == 1 &&
            folder == cards
    }
    check("friend send accept defaults the calling-card folder to the zero UUID when no inventory is supplied") {
        val loginSession = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val entry = VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
            chatOwn,
        ).entry(friendSession)!!
        val out = FriendSend(entry, true).toOutgoing(chatOwn, loginSession)
        val r = WireReader(out.body)
        r.uuid(); r.uuid(); r.uuid(); r.u8()
        out.id == Msg.AcceptFriendship && r.uuid() == UUID(0, 0)
    }
    check("friend send decline builds a reliable DeclineFriendship 298 with only the transaction id, and never an ImprovedInstantMessage") {
        val loginSession = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val entry = VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
            chatOwn,
        ).entry(friendSession)!!
        val out = FriendSend(entry, false).toOutgoing(chatOwn, loginSession)
        val r = WireReader(out.body)
        val agent = r.uuid()
        val sess = r.uuid()
        val transaction = r.uuid()
        out.id == Msg.DeclineFriendship && out.reliable &&
            out.id != Msg.ImprovedInstantMessage &&
            agent == chatOwn && sess == loginSession &&
            transaction == friendSession
    }
    check("friend dialog 38 does not land in the offer log, and the offer log's own dialogs do not land in the friend log") {
        val inOffer = VrOfferLog.EMPTY.appendIncoming(
            offerIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", 6, offerItem, friendSession),
            chatOwn,
        )
        val inFriend = VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.INVENTORY_OFFERED, "a gift", friendSession),
            chatOwn,
        )
        inOffer == VrOfferLog.EMPTY && inFriend == VrFriendLog.EMPTY
    }
    check("connect delivers a friendship offer to onFriendshipOffer and onInstantMessage still hears it") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val heardFriend = java.util.concurrent.CopyOnWriteArrayList<Incoming.InstantMessage>()
        val heardIm = java.util.concurrent.CopyOnWriteArrayList<Incoming.InstantMessage>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            onInstantMessage = { heardIm += it },
            onFriendshipOffer = { heardFriend += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.ImprovedInstantMessage,
            friendBody("Pyn", chatOther, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
        )
        created[0].emitReceived(
            Msg.ImprovedInstantMessage,
            friendBody("Sen", imSen, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession2),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            heardFriend.size == 2 &&
            heardFriend[0].dialog == ImDialog.FRIENDSHIP_OFFERED &&
            heardFriend[0].sessionId == friendSession &&
            heardFriend[0].fromAgentId == chatOther &&
            heardFriend[0].message == "be my friend" &&
            heardFriend[1].sessionId == friendSession2 &&
            heardIm.size == 2 &&
            VrImLog.EMPTY.appendIncoming(heardFriend[0], chatOwn) == VrImLog.EMPTY
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect without onFriendshipOffer drops friendship offers silently") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.ImprovedInstantMessage,
            friendBody("Pyn", chatOther, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.CONNECTED
        rc.disconnect(); scope.cancel()
        ok
    }
    check("answerFriendshipOffer sends a reliable AcceptFriendship 297, and a decline sends DeclineFriendship 298") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val entry = VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
            chatOwn,
        ).entry(friendSession)!!
        val other = VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Sen", imSen, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession2),
            chatOwn,
        ).entry(friendSession2)!!
        val cards = UUID.fromString("33333333-3333-3333-3333-333333333333")
        val accepted = rc.answerFriendshipOffer(entry, true, cards)
        val declined = rc.answerFriendshipOffer(other, false)
        val sent = created[0].sent.filter { it.id == Msg.AcceptFriendship || it.id == Msg.DeclineFriendship }
        fun transactionOf(out: Outgoing): UUID {
            val r = WireReader(out.body)
            r.uuid(); r.uuid()
            return r.uuid()
        }
        fun folderOf(out: Outgoing): UUID {
            val r = WireReader(out.body)
            r.uuid(); r.uuid(); r.uuid(); r.u8()
            return r.uuid()
        }
        val ok = result is RegionConnectResult.Connected && accepted && declined &&
            sent.size == 2 && sent.all { it.reliable } &&
            sent[0].id == Msg.AcceptFriendship &&
            transactionOf(sent[0]) == friendSession &&
            folderOf(sent[0]) == cards &&
            sent[1].id == Msg.DeclineFriendship &&
            transactionOf(sent[1]) == friendSession2
        rc.disconnect(); scope.cancel()
        ok
    }
    check("answerFriendshipOffer before connect and after disconnect sends nothing") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val entry = VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
            chatOwn,
        ).entry(friendSession)!!
        val before = rc.answerFriendshipOffer(entry, true)
        val result = runBlocking { rc.connect(connectFacts()) }
        rc.disconnect()
        val after = rc.answerFriendshipOffer(entry, true)
        val ok = !before && result is RegionConnectResult.Connected && !after &&
            created[0].sent.none { it.id == Msg.AcceptFriendship || it.id == Msg.DeclineFriendship }
        scope.cancel()
        ok
    }

    // --- 65. M6 chat, step 11 — the friend view + ACCEPT /
    // DECLINE buttons (docs/M6-CHAT.md, step 11): the friend
    // list + one request's details with ACCEPT / DECLINE on
    // the same quad panel, reached from the chat view's
    // FRIENDS button, the answer riding the region connect's
    // answerFriendshipOffer path step 10 built.
    check("friend listedFriends puts the latest first, then the rest newest-created first") {
        var log = VrFriendLog.EMPTY
        repeat(12) { i ->
            log = log.appendIncoming(
                friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend $i", UUID(0, i.toLong())),
                chatOwn,
            )
        }
        VrFriendLog.EMPTY.listedFriends().isEmpty() &&
            log.listedFriends().size == 12 &&
            log.listedFriends().take(FRIEND_PANEL_VISIBLE_FRIENDS).size == FRIEND_PANEL_VISIBLE_FRIENDS &&
            log.listedFriends().first().sessionId == UUID(0, 11) &&
            log.listedFriends()[1].sessionId == UUID(0, 10)
    }
    check("friend list hitAt maps rows and BACK, and no hit outside them") {
        val row0 = FriendPanelLayout.hitAt(0.5f, 0.1211f)
        val row8 = FriendPanelLayout.hitAt(0.5f, 0.5586f)
        val back = FriendPanelLayout.hitAt(0.5f, 0.8086f)
        row0 == FriendPanelHit.FriendRow(0) &&
            row8 == FriendPanelHit.FriendRow(8) &&
            back == FriendPanelHit.Back &&
            FriendPanelLayout.hitAt(0.5f, 0.9f) == null &&
            FriendPanelLayout.hitAt(Float.NaN, 0.5f) == null &&
            FriendPanelLayout.hitAt(0.5f, Float.NaN) == null
    }
    check("friend detail hitAt maps ACCEPT, DECLINE and BACK, and no hit outside them") {
        val accept = FriendDetailLayout.hitAt(0.2618f, 0.6758f)
        val decline = FriendDetailLayout.hitAt(0.7383f, 0.6758f)
        val back = FriendDetailLayout.hitAt(0.5f, 0.8086f)
        accept == FriendDetailHit.Accept &&
            decline == FriendDetailHit.Decline &&
            back == FriendDetailHit.Back &&
            FriendDetailLayout.hitAt(0.5f, 0.3f) == null &&
            FriendDetailLayout.hitAt(0.5f, 0.9f) == null &&
            FriendDetailLayout.hitAt(Float.NaN, 0.5f) == null &&
            FriendDetailLayout.hitAt(0.5f, Float.NaN) == null
    }
    check("chat panel itemAt hits the FRIENDS button centre and the button sits clear of the other rects") {
        val button = ChatPanelLayout.friendButton
        val inside = button.x >= 0f && button.y >= 0f && button.w > 0f && button.h > 0f &&
            button.x + button.w <= 1f && button.y + button.h <= 1f
        val others = listOf(
            ChatPanelLayout.logArea, ChatPanelLayout.composerBox,
            ChatPanelLayout.sendButton, ChatPanelLayout.doneButton,
            ChatPanelLayout.imButton, ChatPanelLayout.groupButton,
            ChatPanelLayout.offerButton,
        )
        val overlap = others.any { b ->
            button.x < b.x + b.w && b.x < button.x + button.w &&
                button.y < b.y + b.h && b.y < button.y + button.h
        }
        ChatPanelLayout.itemAt(button.x + button.w / 2f, button.y + button.h / 2f) == ChatPanelItem.FRIENDS &&
            inside && !overlap
    }
    check("chat panel render draws the FRIENDS button, teal, top row") {
        val pixels = renderChatPanelPixels(ChatPanelState(), 1024, 512)
        val (x, y, w, h) = formRectPx(ChatPanelLayout.friendButton, 1024, 512)
        formIs(formPx(pixels, 1024, x + 3, y + 2), 45, 212, 191) &&
            formCount(pixels, 1024, x, y, w, h, 13, 17, 23) > 0
    }
    check("chat panel render badges the FRIENDS button with the unanswered count") {
        val plain = renderChatPanelPixels(ChatPanelState(friendUnanswered = 0), 1024, 512)
        val badged = renderChatPanelPixels(ChatPanelState(friendUnanswered = 2), 1024, 512)
        val (x, y, w, h) = formRectPx(ChatPanelLayout.friendButton, 1024, 512)
        formCount(badged, 1024, x, y, w, h, 13, 17, 23) >
            formCount(plain, 1024, x, y, w, h, 13, 17, 23)
    }
    check("friend list render draws the rows, unanswered bright, answered dim") {
        val log = VrFriendLog.EMPTY
            .appendIncoming(
                friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
                chatOwn,
            )
            .appendIncoming(
                friendIncoming("Sen", imSen, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "hey", friendSession2),
                chatOwn,
            )
            .markAnswered(friendSession2, true)
        val pixels = renderFriendPanelPixels(
            FriendPanelState(mode = FriendPanelMode.LIST, friends = log.listedFriends()), 1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        formCount(pixels, 1024, lx, ly, lw, lh, 235, 240, 245) > 0 &&
            formCount(pixels, 1024, lx, ly, lw, lh, 203, 213, 225) > 0
    }
    check("friend list render shows NO FRIEND REQUESTS YET for an empty log and not for a full one") {
        val empty = renderFriendPanelPixels(FriendPanelState(mode = FriendPanelMode.LIST), 1024, 512)
        val log = VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
            chatOwn,
        )
        val full = renderFriendPanelPixels(
            FriendPanelState(mode = FriendPanelMode.LIST, friends = log.listedFriends()), 1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        formCount(empty, 1024, lx, ly, lw, lh, 203, 213, 225) > 0 &&
            formCount(full, 1024, lx, ly, lw, lh, 203, 213, 225) == 0
    }
    check("friend detail render draws the details and ACCEPT / DECLINE, teal while pending") {
        val log = VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
            chatOwn,
        )
        val entry = log.entry(friendSession)!!
        val pixels = renderFriendPanelPixels(
            FriendPanelState(mode = FriendPanelMode.FRIEND, friend = entry), 1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(FriendDetailLayout.detailArea, 1024, 512)
        val (ax, ay, aw, ah) = formRectPx(FriendDetailLayout.acceptButton, 1024, 512)
        val (dx, dy, dw, dh) = formRectPx(FriendDetailLayout.declineButton, 1024, 512)
        formCount(pixels, 1024, lx, ly, lw, lh, 235, 240, 245) > 0 &&
            formIs(formPx(pixels, 1024, ax + 3, ay + 2), 45, 212, 191) &&
            formIs(formPx(pixels, 1024, dx + 3, dy + 2), 45, 212, 191) &&
            formCount(pixels, 1024, ax, ay, aw, ah, 13, 17, 23) > 0 &&
            formCount(pixels, 1024, dx, dy, dw, dh, 13, 17, 23) > 0
    }
    check("friend detail render dims ACCEPT / DECLINE once answered, and draws BACK teal") {
        val log = VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
            chatOwn,
        ).markAnswered(friendSession, true)
        val entry = log.entry(friendSession)!!
        val pixels = renderFriendPanelPixels(
            FriendPanelState(mode = FriendPanelMode.FRIEND, friend = entry), 1024, 512,
        )
        val (ax, ay, aw, ah) = formRectPx(FriendDetailLayout.acceptButton, 1024, 512)
        val (dx, dy, dw, dh) = formRectPx(FriendDetailLayout.declineButton, 1024, 512)
        val (bx, by, bw, bh) = formRectPx(FriendDetailLayout.backButton, 1024, 512)
        formIs(formPx(pixels, 1024, ax + 3, ay + 2), 24, 90, 84) &&
            formIs(formPx(pixels, 1024, dx + 3, dy + 2), 24, 90, 84) &&
            formIs(formPx(pixels, 1024, bx + 3, by + 2), 45, 212, 191) &&
            formCount(pixels, 1024, ax, ay, aw, ah, 13, 17, 23) > 0
    }
    check("friend panel render requires a positive size") {
        runCatching {
            renderFriendPanelPixels(FriendPanelState(mode = FriendPanelMode.LIST), 0, 512)
        }.isFailure &&
            runCatching {
                renderFriendPanelPixels(FriendPanelState(mode = FriendPanelMode.LIST), 1024, 0)
            }.isFailure &&
            runCatching {
                renderFriendPanelPixels(FriendPanelState(mode = FriendPanelMode.FRIEND), 0, 512)
            }.isFailure
    }

    // --- 66. M6, step 12 — the inventory skeleton
    // (docs/M6-INVENTORY.md): the login reply's inventory
    // root + system folders as VrInventory, and the
    // calling-card folder the friend answers file into —
    // the flat viewer's chain, never invented.
    val invRoot = UUID.fromString("44444444-4444-4444-4444-444444444444")
    val invCards = UUID.fromString("55555555-5555-5555-5555-555555555555")
    val invTrash = UUID.fromString("66666666-6666-6666-6666-666666666666")
    val invCards2 = UUID.fromString("77777777-7777-7777-7777-777777777777")
    fun invFolder(id: UUID, name: String, type: Int) = InventoryFolder(id, invRoot, name, type, 1)
    check("inventory EMPTY has no skeleton and the calling-card folder is the zero UUID") {
        VrInventory.EMPTY.callingCardFolderId == UUID(0, 0) &&
            !VrInventory.EMPTY.hasSkeleton &&
            VrInventory.EMPTY.rootId == null &&
            VrInventory.EMPTY.folders.isEmpty() &&
            VrInventory.EMPTY.folderByType(CALLING_CARD_FOLDER_TYPE) == null
    }
    check("inventory fromLogin picks the type-2 folder as the calling-card folder") {
        val inv = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(invFolder(invCards, "Calling Cards", 2), invFolder(invTrash, "Trash", 14)),
        )
        inv.hasSkeleton && inv.rootId == invRoot &&
            inv.callingCardFolderId == invCards &&
            inv.folderByType(14) == invTrash &&
            inv.folders[invCards]?.name == "Calling Cards"
    }
    check("inventory fromLogin falls back to the root when no type-2 folder exists") {
        val inv = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(invFolder(invTrash, "Trash", 14)),
        )
        inv.callingCardFolderId == invRoot && inv.folderByType(2) == null
    }
    check("inventory fromLogin falls back to the zero UUID when neither a type-2 folder nor a root exists") {
        VrInventory.fromLogin(null, emptyList()).callingCardFolderId == UUID(0, 0) &&
            VrInventory.fromLogin("not-a-uuid", emptyList()).callingCardFolderId == UUID(0, 0) &&
            VrInventory.EMPTY == VrInventory.fromLogin(null, emptyList())
    }
    check("inventory fromLogin ignores an unparseable root string and still resolves the type-2 folder") {
        val inv = VrInventory.fromLogin(
            "not-a-uuid",
            listOf(invFolder(invCards, "Calling Cards", 2)),
        )
        inv.rootId == null && inv.callingCardFolderId == invCards && inv.hasSkeleton
    }
    check("inventory folderByType finds a folder by its type and null for an absent type") {
        val inv = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(invFolder(invCards, "Calling Cards", 2), invFolder(invTrash, "Trash", 14)),
        )
        inv.folderByType(14) == invTrash && inv.folderByType(99) == null
    }
    check("inventory hasSkeleton is true with a root or folders, false empty") {
        VrInventory.fromLogin(invRoot.toString(), emptyList()).hasSkeleton &&
            VrInventory.fromLogin(null, listOf(invFolder(invCards, "Calling Cards", 2))).hasSkeleton &&
            !VrInventory.EMPTY.hasSkeleton
    }
    check("inventory first type-2 folder wins when two claim type 2") {
        val inv = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(invFolder(invCards, "Calling Cards", 2), invFolder(invCards2, "Calling Cards 2", 2)),
        )
        inv.callingCardFolderId == invCards
    }
    check("inventory first folder wins on a duplicate folder id") {
        val inv = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(invFolder(invCards, "Calling Cards", 2), invFolder(invCards, "Other Name", 3)),
        )
        inv.folders.size == 1 && inv.folders[invCards]?.name == "Calling Cards" &&
            inv.folders[invCards]?.typeDefault == 2 && inv.callingCardFolderId == invCards
    }
    check("inventory login reply carries the skeleton to the calling-card folder end to end") {
        val http = FakeHttp(HttpResponse(200, SUCCESS_XML.toByteArray(Charsets.UTF_8)))
        val binding = TrunkCoreLogin(http, "device-1", "0.1.0-M1")
        val result = binding.login(QuestLoginRequest("agni", "Test Resident", "pw-9", "last", true, true))
        val loggedIn = result as? CoreLoginResult.LoggedIn ?: return@check false
        val inv = VrInventory.fromLogin(loggedIn.inventoryRootId, loggedIn.inventorySkeleton)
        loggedIn.inventoryRootId == invRoot.toString() &&
            loggedIn.inventorySkeleton.size == 3 &&
            inv.callingCardFolderId == invCards &&
            inv.folderByType(14) == invTrash
    }
    check("inventory friend send carries the resolved calling-card folder on the wire") {
        val loginSession = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val inv = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(invFolder(invCards, "Calling Cards", 2), invFolder(invTrash, "Trash", 14)),
        )
        val entry = VrFriendLog.EMPTY.appendIncoming(
            friendIncoming("Pyn", chatOther, chatOwn, ImDialog.FRIENDSHIP_OFFERED, "be my friend", friendSession),
            chatOwn,
        ).entry(friendSession)!!
        val out = FriendSend(entry, true, inv.callingCardFolderId).toOutgoing(chatOwn, loginSession)
        val r = WireReader(out.body)
        r.uuid(); r.uuid(); r.uuid(); r.u8()
        out.id == Msg.AcceptFriendship && out.reliable && r.uuid() == invCards
    }

    // --- 67. M6, step 13 — folder contents over
    // FetchInventoryDescendents2 (docs/M6-INVENTORY.md): the
    // trunk `ViewerSession.fetchInventoryFolder` wire — one
    // LLSD POST per folder — parsed the trunk's way, merged
    // the trunk's way (wholesale), and fetched through the
    // region connect's capability URL.
    val invOwner = UUID.fromString("12121212-1212-1212-1212-121212121212")
    val invTextures = UUID.fromString("10101010-1010-1010-1010-101010101010")
    val invObjects = UUID.fromString("20202020-2020-2020-2020-202020202020")
    val invNotes = UUID.fromString("30303030-3030-3030-3030-303030303030")
    val invItemZebra = UUID.fromString("88888888-8888-8888-8888-888888888888")
    val invItemApple = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
    val invItemAsset = UUID.fromString("99999999-9999-9999-9999-999999999999")
    // A MockGrid `/inv`-shaped reply (the flat viewer's mock
    // answers exactly this): the asked folder's categories +
    // items, two items deliberately unsorted by name.
    fun invReplyXml(folderId: UUID): ByteArray {
        val body = mapOf("folders" to listOf(mapOf(
            "folder_id" to folderId, "owner_id" to invOwner, "version" to 1, "descendents" to 6,
            "categories" to listOf(
                mapOf("category_id" to invTextures, "parent_id" to folderId, "name" to "Textures", "type_default" to -1, "version" to 1),
                mapOf("category_id" to invObjects, "parent_id" to folderId, "name" to "Objects", "type_default" to -1, "version" to 1),
                mapOf("category_id" to invNotes, "parent_id" to folderId, "name" to "Notecards", "type_default" to -1, "version" to 1),
                mapOf("category_id" to invCards, "parent_id" to folderId, "name" to "Calling Cards", "type_default" to 2, "version" to 1),
            ),
            "items" to listOf(
                mapOf("item_id" to invItemZebra, "parent_id" to folderId, "name" to "Zebra", "type" to 0, "inv_type" to 0, "desc" to "Zebra (mock)", "asset_id" to invItemAsset),
                mapOf("item_id" to invItemApple, "parent_id" to folderId, "name" to "apple", "type" to 0, "inv_type" to 0, "desc" to "apple (mock)", "asset_id" to UUID(0, 0)),
            ),
        )))
        return Llsd.toXml(body).toByteArray(Charsets.UTF_8)
    }
    check("inventory fetch request body carries the trunk's shape") {
        val parsed = Llsd.parseXml(InventoryFetch.requestBody(invRoot, invOwner)).asLlsdMap()
        val entry = parsed?.get("folders").asLlsdList()?.firstOrNull().asLlsdMap()
        entry?.get("folder_id") == invRoot &&
            entry?.get("owner_id") == invOwner &&
            entry?.get("fetch_folders") == true &&
            entry?.get("fetch_items") == true &&
            (entry?.get("sort_order") as? Number)?.toInt() == 1
    }
    check("inventory fetch parses a MockGrid-shaped reply") {
        val contents = InventoryFetch.parseReply(Llsd.parseXml(invReplyXml(invRoot)))
        contents.size == 1 && contents[0].folderId == invRoot &&
            contents[0].folders.size == 4 &&
            contents[0].folders.map { it.name } == listOf("Textures", "Objects", "Notecards", "Calling Cards") &&
            contents[0].folders.first { it.id == invCards }.typeDefault == 2 &&
            contents[0].items.size == 2 &&
            contents[0].items[0].name == "apple" &&
            contents[0].items[1].name == "Zebra" &&
            contents[0].items[1].assetId == invItemAsset &&
            contents[0].items[1].description == "Zebra (mock)" &&
            contents[0].items[0].assetType == 0 && contents[0].items[0].invType == 0
    }
    check("inventory fetch sorts items by name, case-insensitively") {
        val body = mapOf("folders" to listOf(mapOf(
            "folder_id" to invRoot,
            "categories" to emptyList<Map<String, Any?>>(),
            "items" to listOf(
                mapOf("item_id" to invItemZebra, "name" to "Banana", "type" to 0, "inv_type" to 0),
                mapOf("item_id" to invItemApple, "name" to "apple", "type" to 0, "inv_type" to 0),
                mapOf("item_id" to invItemAsset, "name" to "cherry", "type" to 0, "inv_type" to 0),
            ),
        )))
        val contents = InventoryFetch.parseReply(Llsd.parseXml(Llsd.toXml(body).toByteArray(Charsets.UTF_8)))
        contents.size == 1 && contents[0].items.map { it.name } == listOf("apple", "Banana", "cherry")
    }
    check("inventory fetch reads a zero asset id as null, and a missing one too") {
        val contents = InventoryFetch.parseReply(Llsd.parseXml(invReplyXml(invRoot)))
        val apple = contents[0].items.first { it.id == invItemApple }
        val zebra = contents[0].items.first { it.id == invItemZebra }
        apple.assetId == null && zebra.assetId == invItemAsset
    }
    check("inventory fetch defaults missing fields") {
        val body = mapOf("folders" to listOf(mapOf(
            "folder_id" to invRoot,
            "categories" to listOf(mapOf("category_id" to invTextures)),
            "items" to listOf(mapOf("item_id" to invItemZebra)),
        )))
        val contents = InventoryFetch.parseReply(Llsd.parseXml(Llsd.toXml(body).toByteArray(Charsets.UTF_8)))
        contents.size == 1 &&
            contents[0].folders.size == 1 &&
            contents[0].folders[0].parentId == invRoot &&
            contents[0].folders[0].name == "" &&
            contents[0].folders[0].typeDefault == -1 &&
            contents[0].folders[0].version == 0 &&
            contents[0].items.size == 1 &&
            contents[0].items[0].parentId == invRoot &&
            contents[0].items[0].name == "" &&
            contents[0].items[0].assetType == -1 &&
            contents[0].items[0].invType == -1 &&
            contents[0].items[0].description == "" &&
            contents[0].items[0].assetId == null
    }
    check("inventory fetch skips entries without ids") {
        val body = mapOf("folders" to listOf(
            mapOf(
                "categories" to listOf(mapOf("name" to "No id")),
                "items" to listOf(mapOf("name" to "No id")),
            ),
            mapOf(
                "folder_id" to invRoot,
                "categories" to listOf(mapOf("name" to "No id"), mapOf("category_id" to invTextures, "name" to "Textures")),
                "items" to listOf(mapOf("name" to "No id"), mapOf("item_id" to invItemZebra, "name" to "Zebra")),
            ),
        ))
        val contents = InventoryFetch.parseReply(Llsd.parseXml(Llsd.toXml(body).toByteArray(Charsets.UTF_8)))
        contents.size == 1 && contents[0].folders.size == 1 && contents[0].items.size == 1
    }
    check("inventory fetch parse never throws on malformed replies") {
        InventoryFetch.parseReply(null).isEmpty() &&
            InventoryFetch.parseReply("not a map").isEmpty() &&
            InventoryFetch.parseReply(mapOf("folders" to "not a list")).isEmpty() &&
            InventoryFetch.parseReply(mapOf<String, Any?>()).isEmpty()
    }
    check("inventory fetch returns null on a garbage reply body, never throws") {
        val http = FakeHttp(HttpResponse(200, "not xml at all".toByteArray(Charsets.UTF_8)))
        val contents = runBlocking {
            InventoryFetch.fetch(http, "http://127.0.0.1:9000/inv", invRoot, invOwner)
        }
        contents == null && http.calls == 1
    }
    check("inventory fetch POSTs to the capability URL and returns the asked folder") {
        val http = FakeHttp(HttpResponse(200, invReplyXml(invRoot)))
        val contents = runBlocking {
            InventoryFetch.fetch(http, "http://127.0.0.1:9000/inv", invRoot, invOwner)
        }
        http.calls == 1 && http.lastUrl == "http://127.0.0.1:9000/inv" &&
            contents != null && contents.folderId == invRoot &&
            contents.folders.size == 4 && contents.items.size == 2 &&
            (Llsd.parseXml(http.lastBody!!.toByteArray(Charsets.UTF_8)).asLlsdMap()
                ?.get("folders").asLlsdList()?.firstOrNull().asLlsdMap()
                ?.get("folder_id") == invRoot)
    }
    check("inventory fetch throws the trunk's message on a non-2xx answer") {
        val http = FakeHttp(HttpResponse(500, "boom".toByteArray(Charsets.UTF_8)))
        val e = runBlocking {
            runCatching { InventoryFetch.fetch(http, "http://127.0.0.1:9000/inv", invRoot, invOwner) }.exceptionOrNull()
        }
        e is java.io.IOException && e.message == "Inventory service answered HTTP 500"
    }
    check("inventory fetch throws on a blank capability URL") {
        val http = FakeHttp(HttpResponse(200, invReplyXml(invRoot)))
        val e = runBlocking {
            runCatching { InventoryFetch.fetch(http, "", invRoot, invOwner) }.exceptionOrNull()
        }
        e is java.io.IOException && e.message == "This region does not offer inventory fetching" && http.calls == 0
    }
    check("inventory fetch returns null when the reply carries no entry for the asked folder") {
        val http = FakeHttp(HttpResponse(200, invReplyXml(invTextures)))
        val contents = runBlocking {
            InventoryFetch.fetch(http, "http://127.0.0.1:9000/inv", invRoot, invOwner)
        }
        contents == null
    }
    check("inventory fetch parse returns one entry per folder asked for") {
        val body = mapOf("folders" to listOf(
            mapOf("folder_id" to invRoot, "categories" to emptyList<Map<String, Any?>>(), "items" to emptyList<Map<String, Any?>>()),
            mapOf("folder_id" to invTextures, "categories" to emptyList<Map<String, Any?>>(), "items" to emptyList<Map<String, Any?>>()),
        ))
        val contents = InventoryFetch.parseReply(Llsd.parseXml(Llsd.toXml(body).toByteArray(Charsets.UTF_8)))
        contents.size == 2 && contents.map { it.folderId } == listOf(invRoot, invTextures)
    }
    check("inventory withContents merges folders and items and marks the folder loaded") {
        val skeleton = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(invFolder(invCards, "Calling Cards", 2), invFolder(invTrash, "Trash", 14)),
        )
        val contents = InventoryFetch.parseReply(Llsd.parseXml(invReplyXml(invRoot)))[0]
        val merged = skeleton.withContents(contents)
        merged.folders.size == 5 &&
            merged.folders[invTextures]?.name == "Textures" &&
            merged.folders[invCards]?.name == "Calling Cards" &&
            merged.state.items[invRoot]?.size == 2 &&
            merged.state.items[invRoot]?.first()?.name == "apple" &&
            invRoot in merged.state.loaded &&
            merged.callingCardFolderId == invCards &&
            merged.rootId == invRoot
    }
    check("inventory withContents replaces a folder's items wholesale on re-fetch") {
        val skeleton = VrInventory.fromLogin(invRoot.toString(), emptyList())
        val first = InventoryFetch.parseReply(Llsd.parseXml(invReplyXml(invRoot)))[0]
        val once = skeleton.withContents(first)
        val secondBody = mapOf("folders" to listOf(mapOf(
            "folder_id" to invRoot,
            "categories" to emptyList<Map<String, Any?>>(),
            "items" to listOf(mapOf("item_id" to invItemApple, "name" to "apple", "type" to 0, "inv_type" to 0)),
        )))
        val second = InventoryFetch.parseReply(Llsd.parseXml(Llsd.toXml(secondBody).toByteArray(Charsets.UTF_8)))[0]
        val twice = once.withContents(second)
        twice.state.items[invRoot]?.size == 1 &&
            twice.state.items[invRoot]?.first()?.id == invItemApple &&
            invRoot in twice.state.loaded &&
            twice.folders.size == once.folders.size
    }
    check("inventory skeleton plus contents browses end to end") {
        val skeleton = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(invFolder(invCards, "Calling Cards", 2), invFolder(invTrash, "Trash", 14)),
        )
        val contents = InventoryFetch.parseReply(Llsd.parseXml(invReplyXml(invRoot)))[0]
        val merged = skeleton.withContents(contents)
        merged.state.children(invRoot).map { it.name } ==
            listOf("Calling Cards", "Notecards", "Objects", "Textures", "Trash") &&
            merged.state.items[invRoot]?.map { it.name } == listOf("apple", "Zebra") &&
            merged.state.folderBreadcrumb(invTextures) == "Textures" &&
            merged.hasSkeleton
    }
    check("region connect fetchInventoryFolder throws when not connected") {
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope)
        val e = runBlocking {
            runCatching { rc.fetchInventoryFolder(invRoot) }.exceptionOrNull()
        }
        val ok = e is java.io.IOException && e.message == "Not connected to a region" &&
            rc.inventoryCapability == null && rc.capabilities.isEmpty()
        scope.cancel()
        ok
    }

    // --- 68. M6, step 14 — the inventory view in VR
    // (docs/M6-INVENTORY.md): the chat view's INVENTORY
    // button (bottom row, left of DONE — the top row is full)
    // opens one folder's entries on the same quad panel,
    // folders first then items, BACK walking back up to the
    // parent folder or the chat view from the root.
    fun invMerged(): VrInventory {
        val skeleton = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(invFolder(invCards, "Calling Cards", 2), invFolder(invTrash, "Trash", 14)),
        )
        val contents = InventoryFetch.parseReply(Llsd.parseXml(invReplyXml(invRoot)))[0]
        return skeleton.withContents(contents)
    }
    check("inventory listedEntries puts folders first then items, both sorted by name") {
        val entries = invMerged().listedEntries(invRoot)
        entries.size == 7 &&
            entries.take(5).map { (it as InventoryEntry.Folder).folder.name } ==
                listOf("Calling Cards", "Notecards", "Objects", "Textures", "Trash") &&
            entries.drop(5).map { (it as InventoryEntry.Item).item.name } == listOf("apple", "Zebra")
    }
    check("inventory listedEntries on an unloaded folder lists the skeleton children and no items") {
        val skeleton = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(invFolder(invCards, "Calling Cards", 2), invFolder(invTrash, "Trash", 14)),
        )
        val entries = skeleton.listedEntries(invRoot)
        entries.size == 2 &&
            entries.all { it is InventoryEntry.Folder } &&
            entries.map { (it as InventoryEntry.Folder).folder.name } == listOf("Calling Cards", "Trash")
    }
    check("inventory listedEntries on an unknown folder lists nothing") {
        invMerged().listedEntries(UUID.fromString("12121212-1212-1212-1212-121212121212")).isEmpty() &&
            VrInventory.EMPTY.listedEntries(invRoot).isEmpty()
    }
    check("inventory folderTitle is INVENTORY at the root and the folder name below") {
        val merged = invMerged()
        merged.folderTitle(null) == "INVENTORY" &&
            merged.folderTitle(invRoot) == "INVENTORY" &&
            merged.folderTitle(invTextures) == "Textures" &&
            merged.folderTitle(UUID.fromString("12121212-1212-1212-1212-121212121212")) == "INVENTORY" &&
            VrInventory.EMPTY.folderTitle(invRoot) == "INVENTORY"
    }
    check("inventory folderTitle reads a blank folder name as Folder") {
        val blank = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(invFolder(invTextures, "", -1)),
        )
        blank.folderTitle(invTextures) == "Folder"
    }
    check("inventory entry describe marks folders with a slash and items with their type") {
        val folder = InventoryEntry.Folder(invFolder(invTextures, "Textures", -1))
        val item = InventoryEntry.Item(InventoryItem(invItemZebra, invRoot, "Zebra", 0, 0, "", invItemAsset))
        val blankItem = InventoryEntry.Item(InventoryItem(invItemApple, invRoot, "", 6, 6, "", null))
        val blankFolder = InventoryEntry.Folder(invFolder(invObjects, "", -1))
        folder.describe() == "Textures /" &&
            item.describe() == "Zebra (Texture)" &&
            blankItem.describe() == "Object" &&
            blankFolder.describe() == "Folder /"
    }
    check("inventory panel layout hits rows and BACK, misses the gaps and non-finite UVs") {
        val area = ImPanelLayout.threadArea
        val row0 = InventoryPanelLayout.hitAt(area.x + 0.1f, area.y + area.h / 18f)
        val row8 = InventoryPanelLayout.hitAt(area.x + 0.1f, area.y + area.h * 17f / 18f)
        val back = ImPanelLayout.backButton
        row0 is InventoryPanelHit.EntryRow && row0.index == 0 &&
            row8 is InventoryPanelHit.EntryRow && row8.index == 8 &&
            InventoryPanelLayout.hitAt(back.x + back.w / 2f, back.y + back.h / 2f) == InventoryPanelHit.Back &&
            InventoryPanelLayout.hitAt(0.5f, 0.05f) == null &&
            InventoryPanelLayout.hitAt(0.5f, 0.95f) == null &&
            InventoryPanelLayout.hitAt(Float.NaN, 0.5f) == null
    }
    check("chat panel itemAt hits the INVENTORY button centre and the button sits clear of the other rects") {
        val button = ChatPanelLayout.inventoryButton
        val inside = button.x >= 0f && button.y >= 0f && button.w > 0f && button.h > 0f &&
            button.x + button.w <= 1f && button.y + button.h <= 1f
        val others = listOf(
            ChatPanelLayout.logArea, ChatPanelLayout.composerBox,
            ChatPanelLayout.sendButton, ChatPanelLayout.doneButton,
            ChatPanelLayout.imButton, ChatPanelLayout.groupButton,
            ChatPanelLayout.offerButton, ChatPanelLayout.friendButton,
        )
        val overlap = others.any { b ->
            button.x < b.x + b.w && b.x < button.x + button.w &&
                button.y < b.y + b.h && b.y < button.y + button.h
        }
        ChatPanelLayout.itemAt(button.x + button.w / 2f, button.y + button.h / 2f) == ChatPanelItem.INVENTORY &&
            inside && !overlap
    }
    check("chat panel render draws the INVENTORY button, teal, bottom row") {
        val pixels = renderChatPanelPixels(ChatPanelState(), 1024, 512)
        val (x, y, w, h) = formRectPx(ChatPanelLayout.inventoryButton, 1024, 512)
        formIs(formPx(pixels, 1024, x + 3, y + 2), 45, 212, 191) &&
            formCount(pixels, 1024, x, y, w, h, 13, 17, 23) > 0
    }
    check("inventory list render draws folder rows bright and item rows dim") {
        val pixels = renderInventoryPanelPixels(
            InventoryPanelState(
                folderTitle = "INVENTORY",
                entries = invMerged().listedEntries(invRoot),
                hasInventory = true,
            ),
            1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        formCount(pixels, 1024, lx, ly, lw, lh, 235, 240, 245) > 0 &&
            formCount(pixels, 1024, lx, ly, lw, lh, 203, 213, 225) > 0
    }
    check("inventory list render shows the empty hints, each different from the others") {
        val noInventory = renderInventoryPanelPixels(
            InventoryPanelState(hasInventory = false), 1024, 512,
        )
        val loading = renderInventoryPanelPixels(
            InventoryPanelState(hasInventory = true, loading = true), 1024, 512,
        )
        val emptyFolder = renderInventoryPanelPixels(
            InventoryPanelState(hasInventory = true), 1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        formCount(noInventory, 1024, lx, ly, lw, lh, 203, 213, 225) > 0 &&
            formCount(loading, 1024, lx, ly, lw, lh, 203, 213, 225) > 0 &&
            formCount(emptyFolder, 1024, lx, ly, lw, lh, 203, 213, 225) > 0 &&
            !noInventory.contentEquals(loading) &&
            !loading.contentEquals(emptyFolder) &&
            !noInventory.contentEquals(emptyFolder)
    }
    check("inventory list render shows no dim rows for a folders-only folder") {
        val skeleton = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(invFolder(invCards, "Calling Cards", 2), invFolder(invTrash, "Trash", 14)),
        )
        val pixels = renderInventoryPanelPixels(
            InventoryPanelState(
                folderTitle = "INVENTORY",
                entries = skeleton.listedEntries(invRoot),
                hasInventory = true,
            ),
            1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        formCount(pixels, 1024, lx, ly, lw, lh, 235, 240, 245) > 0 &&
            formCount(pixels, 1024, lx, ly, lw, lh, 203, 213, 225) == 0
    }
    check("inventory list render draws BACK teal and the status line, red on error") {
        val error = renderInventoryPanelPixels(
            InventoryPanelState(
                folderTitle = "Textures",
                entries = invMerged().listedEntries(invRoot),
                hasInventory = true,
                status = "COULD NOT LOAD",
                statusError = true,
            ),
            1024, 512,
        )
        val info = renderInventoryPanelPixels(
            InventoryPanelState(
                folderTitle = "Textures",
                entries = invMerged().listedEntries(invRoot),
                hasInventory = true,
                status = "LOADING...",
            ),
            1024, 512,
        )
        val (bx, by, bw, bh) = formRectPx(ImPanelLayout.backButton, 1024, 512)
        val y = (0.935f * 512).toInt()
        formIs(formPx(error, 1024, bx + 3, by + 2), 45, 212, 191) &&
            formCount(error, 1024, bx, by, bw, bh, 13, 17, 23) > 0 &&
            formCount(error, 1024, 0, y, 1024, 14, 248, 113, 113) > 0 &&
            formCount(error, 1024, 0, y, 1024, 14, 203, 213, 225) == 0 &&
            formCount(info, 1024, 0, y, 1024, 14, 248, 113, 113) == 0 &&
            formCount(info, 1024, 0, y, 1024, 14, 203, 213, 225) > 0
    }

    // --- 69. M6, step 15 — wearing items from the
    // inventory view (docs/M6-INVENTORY.md): a tap on an
    // attachable object rezzes it at its default point
    // (RezSingleAttachmentFromInv, Low 395) and a tap on
    // one this login rezzed detaches it (DetachAttachment-
    // IntoInv, Low 397); clothing / body parts wait for the
    // wearables flow and anything else unwearable says so.
    // The worn set is this login's record only — the grid
    // never sends the item id back — and the row reads
    // " (WORN)" while it stands.
    fun wearItem(id: UUID, name: String, assetType: Int, invType: Int) =
        InventoryItem(id, invRoot, name, assetType, invType, "", null)
    val wearObject = wearItem(invItemZebra, "Zebra", 6, 6)
    val wearMesh = wearItem(invItemApple, "apple", 49, 6)
    val wearShirt = wearItem(invItemZebra, "Shirt", 5, 20)
    val wearSkin = wearItem(invItemApple, "Skin", 13, 20)
    val wearTexture = wearItem(invItemZebra, "Zebra", 0, 0)
    check("wear kindOf calls an object attachable by inventory type, mesh included") {
        wearKindOf(wearObject) == WearKind.ATTACHMENT &&
            wearKindOf(wearMesh) == WearKind.ATTACHMENT &&
            wearKindOf(wearTexture) == WearKind.OTHER
    }
    check("wear kindOf checks the inventory type before the asset type") {
        wearKindOf(wearItem(invItemZebra, "Odd", 0, 6)) == WearKind.ATTACHMENT &&
            wearKindOf(wearItem(invItemZebra, "Odd", 6, 0)) == WearKind.OTHER
    }
    check("wear kindOf never calls a typeless item attachable") {
        wearKindOf(wearItem(invItemZebra, "Zebra", 6, -1)) == WearKind.OTHER &&
            wearKindOf(wearItem(invItemApple, "apple", 49, -1)) == WearKind.OTHER
    }
    check("wear kindOf calls clothing and body parts wearable") {
        wearKindOf(wearShirt) == WearKind.WEARABLE &&
            wearKindOf(wearSkin) == WearKind.WEARABLE
    }
    check("wear kindOf calls the rest unwearable") {
        listOf(
            wearItem(invItemZebra, "Sound", 1, 1),
            wearItem(invItemZebra, "Landmark", 3, 3),
            wearItem(invItemZebra, "Note", 7, 7),
            wearItem(invItemZebra, "Script", 10, 10),
            wearItem(invItemZebra, "Anim", 20, 20),
            wearItem(invItemZebra, "Gesture", 21, 21),
        ).all { wearKindOf(it) == WearKind.OTHER }
    }
    check("wear displayName falls back to the type label on a blank name") {
        wearDisplayName(wearObject) == "Zebra" &&
            wearDisplayName(wearItem(invItemZebra, "", 6, 6)) == "Object" &&
            wearDisplayName(wearItem(invItemApple, "", 49, 6)) == "Mesh" &&
            wearDisplayName(wearItem(invItemZebra, "", 5, 20)) == "Clothing"
    }
    check("VrWear wear records the item at its point, default 0") {
        val wear = VrWear.EMPTY.withWorn(invItemZebra)
        wear.isWorn(invItemZebra) && wear.pointFor(invItemZebra) == 0 &&
            wear.pointFor(invItemZebra) == DEFAULT_ATTACHMENT_POINT &&
            !VrWear.EMPTY.isWorn(invItemZebra) && VrWear.EMPTY.pointFor(invItemZebra) == null
    }
    check("VrWear wear at an explicit point keeps it, and a re-wear keeps one entry") {
        val wear = VrWear.EMPTY.withWorn(invItemZebra, 2).withWorn(invItemZebra, 5)
        wear.pointFor(invItemZebra) == 5 && wear.worn.size == 1 &&
            VrWear.EMPTY.withWorn(invItemZebra, 2).pointFor(invItemZebra) == 2
    }
    check("VrWear detach removes, and detaching one never worn is a no-op") {
        val wear = VrWear.EMPTY.withWorn(invItemZebra)
        !wear.withoutWorn(invItemZebra).isWorn(invItemZebra) &&
            wear.withoutWorn(invItemZebra).worn.isEmpty() &&
            wear.withoutWorn(invItemApple) == wear &&
            VrWear.EMPTY.withoutWorn(invItemZebra) == VrWear.EMPTY
    }
    check("wearAttachment sends a reliable RezSingleAttachmentFromInv at point 0") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.wearAttachment(wearObject)
        val rez = created[0].sent.filter { it.id == Msg.RezSingleAttachmentFromInv }
        fun agentOf(out: Outgoing): UUID {
            val r = WireReader(out.body)
            return r.uuid()
        }
        fun sessionOf(out: Outgoing): UUID {
            val r = WireReader(out.body)
            r.uuid()
            return r.uuid()
        }
        fun itemOf(out: Outgoing): UUID {
            val r = WireReader(out.body)
            r.uuid(); r.uuid()
            return r.uuid()
        }
        fun ownerOf(out: Outgoing): UUID {
            val r = WireReader(out.body)
            r.uuid(); r.uuid(); r.uuid()
            return r.uuid()
        }
        fun pointOf(out: Outgoing): Int {
            val r = WireReader(out.body)
            r.uuid(); r.uuid(); r.uuid(); r.uuid()
            return r.u8()
        }
        val ok = result is RegionConnectResult.Connected && sent && rez.size == 1 &&
            rez[0].reliable &&
            agentOf(rez[0]) == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            sessionOf(rez[0]) == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            itemOf(rez[0]) == invItemZebra &&
            ownerOf(rez[0]) == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            pointOf(rez[0]) == 0
        rc.disconnect(); scope.cancel()
        ok
    }
    check("wearAttachment at an explicit point carries it") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.wearAttachment(wearObject, 2)
        val rez = created[0].sent.filter { it.id == Msg.RezSingleAttachmentFromInv }
        fun pointOf(out: Outgoing): Int {
            val r = WireReader(out.body)
            r.uuid(); r.uuid(); r.uuid(); r.uuid()
            return r.u8()
        }
        val ok = result is RegionConnectResult.Connected && sent && rez.size == 1 &&
            rez[0].reliable && pointOf(rez[0]) == 2
        rc.disconnect(); scope.cancel()
        ok
    }
    check("detachAttachment sends a reliable DetachAttachmentIntoInv by item id") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.detachAttachment(invItemZebra)
        val detach = created[0].sent.filter { it.id == Msg.DetachAttachmentIntoInv }
        fun agentOf(out: Outgoing): UUID {
            val r = WireReader(out.body)
            return r.uuid()
        }
        fun itemOf(out: Outgoing): UUID {
            val r = WireReader(out.body)
            r.uuid()
            return r.uuid()
        }
        val ok = result is RegionConnectResult.Connected && sent && detach.size == 1 &&
            detach[0].reliable &&
            agentOf(detach[0]) == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            itemOf(detach[0]) == invItemZebra
        rc.disconnect(); scope.cancel()
        ok
    }
    check("wear and detach before connect and after disconnect send nothing") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val beforeWear = rc.wearAttachment(wearObject)
        val beforeDetach = rc.detachAttachment(invItemZebra)
        val result = runBlocking { rc.connect(connectFacts()) }
        rc.disconnect()
        val afterWear = rc.wearAttachment(wearObject)
        val afterDetach = rc.detachAttachment(invItemZebra)
        val ok = !beforeWear && !beforeDetach && result is RegionConnectResult.Connected &&
            !afterWear && !afterDetach &&
            created[0].sent.none { it.id == Msg.RezSingleAttachmentFromInv } &&
            created[0].sent.none { it.id == Msg.DetachAttachmentIntoInv }
        scope.cancel()
        ok
    }
    check("inventory list render marks a worn item row and draws more of it") {
        val entries = invMerged().listedEntries(invRoot)
        val unworn = renderInventoryPanelPixels(
            InventoryPanelState(
                folderTitle = "INVENTORY", entries = entries, hasInventory = true,
            ),
            1024, 512,
        )
        val worn = renderInventoryPanelPixels(
            InventoryPanelState(
                folderTitle = "INVENTORY", entries = entries, hasInventory = true,
                wornItemIds = setOf(invItemZebra),
            ),
            1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        !worn.contentEquals(unworn) &&
            formCount(worn, 1024, lx, ly, lw, lh, 203, 213, 225) >
                formCount(unworn, 1024, lx, ly, lw, lh, 203, 213, 225)
    }

    // --- 70. M6, step 16 — wearing clothing / body parts via
    // the wearables flow (docs/M6-INVENTORY.md): the inbound
    // AgentWearablesUpdate parse ported from linkpoint-base
    // into the vendored trunk (Low 382, the full worn set with
    // a serial that only increases), the pure-Kotlin
    // VrWearables model (serial-guarded wholesale replace, the
    // full set out on every AgentIsNowWearing), the region
    // connect's onWearables listener + sendWearables path, and
    // the activity's toggle tap — a clothing / body-part row
    // wears or removes from the same row, with the row's
    // " (WORN)" mark following the grid's echo.
    fun wearablesUpdateBody(agent: UUID, serial: Long, entries: List<Triple<UUID, UUID, Int>>): ByteArray {
        val w = WireWriter().uuid(agent)
            .uuid(UUID.fromString("22222222-2222-2222-2222-222222222222"))
            .u32(serial).u8(entries.size)
        for ((item, asset, type) in entries) w.uuid(item).uuid(asset).u8(type)
        return w.toByteArray()
    }
    val wearShirtItem = InventoryItem(invItemZebra, invRoot, "Shirt", 5, 20, "", null, 4)
    val wearSkinItem = InventoryItem(invItemApple, invRoot, "Skin", 13, 20, "", null, 1)
    val wearNoSlotItem = InventoryItem(invItemZebra, invRoot, "Odd", 5, 20, "", null, 99)
    check("Msg.AgentWearablesUpdate is Low 382, between the request and the wearing report") {
        Msg.AgentWearablesUpdate == (0xFFFF0000L or 382).toInt() &&
            Msg.AgentWearablesUpdate == Msg.AgentWearablesRequest + 1 &&
            Msg.AgentWearablesUpdate == Msg.AgentIsNowWearing - 1
    }
    check("parse decodes a full AgentWearablesUpdate body, agent + serial + entries") {
        val parsed = Messages.parse(
            Msg.AgentWearablesUpdate,
            wearablesUpdateBody(
                chatOwn, 7L,
                listOf(
                    Triple(invItemZebra, invItemApple, 4),
                    Triple(invItemApple, invItemZebra, 1),
                ),
            ),
        )
        parsed is Incoming.AgentWearablesUpdate &&
            parsed.agentId == chatOwn && parsed.serialNum == 7L &&
            parsed.wearables == listOf(
                WearableEntry(invItemZebra, invItemApple, 4),
                WearableEntry(invItemApple, invItemZebra, 1),
            )
    }
    check("parse decodes an AgentWearablesUpdate with no wearables worn") {
        val parsed = Messages.parse(Msg.AgentWearablesUpdate, wearablesUpdateBody(chatOwn, 0L, emptyList()))
        parsed is Incoming.AgentWearablesUpdate &&
            parsed.agentId == chatOwn && parsed.serialNum == 0L && parsed.wearables.isEmpty()
    }
    check("parse of a truncated AgentWearablesUpdate reads Unhandled, never throws") {
        val parsed = Messages.parse(Msg.AgentWearablesUpdate, byteArrayOf(1, 2, 3))
        parsed is Incoming.Unhandled && parsed.id == Msg.AgentWearablesUpdate
    }
    check("VrWearables apply replaces the set wholesale on a newer serial") {
        val first = VrWearables.EMPTY.apply(
            Incoming.AgentWearablesUpdate(chatOwn, 7L, listOf(WearableEntry(invItemZebra, invItemApple, 4))),
        )
        val second = first.apply(
            Incoming.AgentWearablesUpdate(
                chatOwn, 8L,
                listOf(WearableEntry(invItemApple, invItemZebra, 1)),
            ),
        )
        first.isWorn(invItemZebra) && first.typeFor(invItemZebra) == 4 && first.lastSerial == 7L &&
            second.isWorn(invItemApple) && !second.isWorn(invItemZebra) &&
            second.typeFor(invItemApple) == 1 && second.lastSerial == 8L
    }
    check("VrWearables apply drops a stale serial and an equal serial") {
        val applied = VrWearables.EMPTY.apply(
            Incoming.AgentWearablesUpdate(chatOwn, 7L, listOf(WearableEntry(invItemZebra, invItemApple, 4))),
        )
        val stale = applied.apply(
            Incoming.AgentWearablesUpdate(chatOwn, 6L, listOf(WearableEntry(invItemApple, invItemZebra, 1))),
        )
        val same = applied.apply(
            Incoming.AgentWearablesUpdate(chatOwn, 7L, listOf(WearableEntry(invItemApple, invItemZebra, 1))),
        )
        stale == applied && same == applied
    }
    check("VrWearables apply on EMPTY takes serial 0, and EMPTY starts unworn at serial -1") {
        val applied = VrWearables.EMPTY.apply(
            Incoming.AgentWearablesUpdate(chatOwn, 0L, listOf(WearableEntry(invItemZebra, invItemApple, 4))),
        )
        VrWearables.EMPTY.worn.isEmpty() && VrWearables.EMPTY.lastSerial == -1L &&
            applied.isWorn(invItemZebra) && applied.lastSerial == 0L
    }
    check("VrWearables toggle wears and removes, and removing one never worn is a no-op") {
        val worn = VrWearables.EMPTY.withWorn(invItemZebra, 4)
        val removed = worn.withoutWorn(invItemZebra)
        worn.isWorn(invItemZebra) && worn.typeFor(invItemZebra) == 4 &&
            !removed.isWorn(invItemZebra) && removed.worn.isEmpty() &&
            VrWearables.EMPTY.withoutWorn(invItemZebra) == VrWearables.EMPTY &&
            worn.withoutWorn(invItemApple) == worn
    }
    check("VrWearables toSendList carries the full set in a stable order, type then item") {
        val wearables = VrWearables.EMPTY
            .withWorn(invItemApple, 1)
            .withWorn(invItemZebra, 4)
            .withWorn(UUID.fromString("99999999-9999-9999-9999-999999999999"), 4)
        wearables.toSendList() == listOf(
            invItemApple to 1,
            invItemZebra to 4,
            UUID.fromString("99999999-9999-9999-9999-999999999999") to 4,
        )
    }
    check("wearableTypeCodeOf reads the slot from the item flags for clothing and body parts") {
        wearableTypeCodeOf(wearShirtItem) == 4 &&
            wearableTypeCodeOf(wearSkinItem) == 1 &&
            wearableTypeCodeOf(wearObject) == null &&
            wearableTypeCodeOf(wearNoSlotItem) == null
    }
    check("sendWearables sends a reliable AgentIsNowWearing with the full set") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val set = VrWearables.EMPTY.withWorn(invItemZebra, 4).withWorn(invItemApple, 1)
        val sent = rc.sendWearables(set.toSendList())
        val wearing = created[0].sent.filter { it.id == Msg.AgentIsNowWearing }
        fun agentOf(out: Outgoing): UUID {
            val r = WireReader(out.body)
            return r.uuid()
        }
        fun sessionOf(out: Outgoing): UUID {
            val r = WireReader(out.body)
            r.uuid()
            return r.uuid()
        }
        fun entriesOf(out: Outgoing): List<Pair<UUID, Int>> {
            val r = WireReader(out.body)
            r.uuid(); r.uuid()
            val n = r.u8()
            return List(n) { r.uuid() to r.u8() }
        }
        val ok = result is RegionConnectResult.Connected && sent && wearing.size == 1 &&
            wearing[0].reliable &&
            agentOf(wearing[0]) == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            sessionOf(wearing[0]) == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            entriesOf(wearing[0]) == listOf(invItemApple to 1, invItemZebra to 4)
        rc.disconnect(); scope.cancel()
        ok
    }
    check("sendWearables before connect and after disconnect sends nothing") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val before = rc.sendWearables(listOf(invItemZebra to 4))
        val result = runBlocking { rc.connect(connectFacts()) }
        rc.disconnect()
        val after = rc.sendWearables(listOf(invItemZebra to 4))
        val ok = !before && result is RegionConnectResult.Connected && !after &&
            created[0].sent.none { it.id == Msg.AgentIsNowWearing }
        scope.cancel()
        ok
    }
    check("connect delivers AgentWearablesUpdate to onWearables") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val heard = java.util.concurrent.CopyOnWriteArrayList<Incoming.AgentWearablesUpdate>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            onWearables = { heard += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.AgentWearablesUpdate,
            wearablesUpdateBody(
                chatOwn, 7L,
                listOf(Triple(invItemZebra, invItemApple, 4)),
            ),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            heard.size == 1 && heard[0].agentId == chatOwn && heard[0].serialNum == 7L &&
            heard[0].wearables == listOf(WearableEntry(invItemZebra, invItemApple, 4))
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect without onWearables drops wearables updates silently") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.AgentWearablesUpdate,
            wearablesUpdateBody(chatOwn, 7L, listOf(Triple(invItemZebra, invItemApple, 4))),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.CONNECTED
        rc.disconnect(); scope.cancel()
        ok
    }
    check("inventory list render marks a worn wearable row from the wearables set") {
        val entries = invMerged().listedEntries(invRoot)
        val unworn = renderInventoryPanelPixels(
            InventoryPanelState(
                folderTitle = "INVENTORY", entries = entries, hasInventory = true,
            ),
            1024, 512,
        )
        val wornIds = VrWear.EMPTY.withWorn(invItemZebra).worn.keys +
            VrWearables.EMPTY.withWorn(invItemApple, 1).worn.keys
        val worn = renderInventoryPanelPixels(
            InventoryPanelState(
                folderTitle = "INVENTORY", entries = entries, hasInventory = true,
                wornItemIds = wornIds,
            ),
            1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        wornIds.size == 2 && !worn.contentEquals(unworn) &&
            formCount(worn, 1024, lx, ly, lw, lh, 203, 213, 225) >
                formCount(unworn, 1024, lx, ly, lw, lh, 203, 213, 225)
    }

    // --- 71. M6, step 17 — the attachment-point picker
    // (docs/M6-INVENTORY.md): the pure-Kotlin picker model
    // (DEFAULT first, then every point in the trunk's
    // 55-point table by id, HUD points marked, paged at
    // nine rows), the footer hit test (PREV / BACK / NEXT
    // around the list layout's BACK), the picker renderer
    // (bright rows, dimmed PREV / NEXT past either end),
    // and the worn record the picker fills in (the point
    // each item was rezzed at — the activity's wear at the
    // picked point rides the step-15 `wearAttachment`, which
    // section 69 already checks carries an explicit point).
    check("picker rows are DEFAULT first, then all 55 table points by id") {
        val rows = attachmentPointRows()
        rows.size == 56 &&
            rows[0] == app.linkpoint.quest.xr.AttachmentPointRow(0, "DEFAULT (LAST POINT)") &&
            rows.map { it.pointId } == listOf(0) + (1..55).toList() &&
            rows[1].label == "Chest" && rows[2].label == "Skull" &&
            rows[30].label == "Right Pec" && rows[55].label == "Right Hind Foot"
    }
    check("picker rows mark the HUD points and no body point") {
        val rows = attachmentPointRows()
        val hud = rows.filter { it.pointId in 31..38 }
        val body = rows.filter { it.pointId !in 0..0 && it.pointId !in 31..38 }
        hud.size == 8 && hud.all { it.label.endsWith(" (HUD)") } &&
            hud.map { it.label } == listOf(
                "Center 2 (HUD)", "Top Right (HUD)", "Top (HUD)", "Top Left (HUD)",
                "Center (HUD)", "Bottom Left (HUD)", "Bottom (HUD)", "Bottom Right (HUD)",
            ) &&
            body.all { !it.label.endsWith(" (HUD)") }
    }
    check("picker page count is 7 at nine rows a page") {
        attachmentPointPageCount() == 7 &&
            ATTACHMENT_PICKER_VISIBLE_POINTS == 9 &&
            ATTACHMENT_PICKER_VISIBLE_POINTS == INVENTORY_PANEL_VISIBLE_ENTRIES
    }
    check("picker page 0 carries DEFAULT + the first eight body points") {
        val page = attachmentPointPageRows(0)
        page.size == 9 && page.first().pointId == 0 && page.last().pointId == 8 &&
            page.last().label == "Right Foot"
    }
    check("picker last page carries the last two points") {
        val page = attachmentPointPageRows(6)
        page.size == 2 && page[0].pointId == 54 && page[0].label == "Left Hind Foot" &&
            page[1].pointId == 55 && page[1].label == "Right Hind Foot"
    }
    check("picker page clamps a negative page to the first and a past page to the last") {
        attachmentPointPageRows(-1) == attachmentPointPageRows(0) &&
            attachmentPointPageRows(99) == attachmentPointPageRows(6) &&
            attachmentPointPageRows(7) == attachmentPointPageRows(6)
    }
    check("picker display name is DEFAULT for 0, the table name, POINT id for unknown") {
        attachmentPointDisplayName(0) == "DEFAULT" &&
            attachmentPointDisplayName(2) == "Skull" &&
            attachmentPointDisplayName(35) == "Center" &&
            attachmentPointDisplayName(55) == "Right Hind Foot" &&
            attachmentPointDisplayName(99) == "POINT 99" &&
            attachmentPointDisplayName(-1) == "POINT -1"
    }
    check("picker rows never offer a point the table does not know") {
        val rows = attachmentPointRows()
        val known = app.linkpoint.core.scene.AttachmentPoint.ALL.map { it.id }.toSet()
        rows.all { it.pointId == 0 || it.pointId in known } &&
            app.linkpoint.core.scene.AttachmentPoint.of(0) == null &&
            rows.count { it.pointId == 0 } == 1
    }
    check("picker hitAt maps a row click to its point row") {
        // Row 0's centre and row 8's centre, from the list
        // layout's thread area (nine rows at 28 px pitch).
        val area = ImPanelLayout.threadArea
        val rowH = area.h / 9f
        AttachmentPickerLayout.hitAt(0.5f, area.y + rowH / 2f) ==
            AttachmentPickerHit.PointRow(0) &&
            AttachmentPickerLayout.hitAt(0.5f, area.y + 8.5f * rowH) ==
                AttachmentPickerHit.PointRow(8)
    }
    check("picker hitAt maps the footer buttons") {
        fun centre(rect: PanelRect) = rect.x + rect.w / 2f to rect.y + rect.h / 2f
        val (pu, pv) = centre(AttachmentPickerLayout.prevButton)
        val (bu, bv) = centre(AttachmentPickerLayout.backButton)
        val (nu, nv) = centre(AttachmentPickerLayout.nextButton)
        AttachmentPickerLayout.hitAt(pu, pv) == AttachmentPickerHit.Prev &&
            AttachmentPickerLayout.hitAt(bu, bv) == AttachmentPickerHit.Back &&
            AttachmentPickerLayout.hitAt(nu, nv) == AttachmentPickerHit.Next &&
            AttachmentPickerLayout.backButton == ImPanelLayout.backButton
    }
    check("picker hitAt ignores the title and non-finite UVs") {
        AttachmentPickerLayout.hitAt(0.5f, 0.02f) == null &&
            AttachmentPickerLayout.hitAt(Float.NaN, 0.5f) == null &&
            AttachmentPickerLayout.hitAt(0.5f, Float.NaN) == null &&
            AttachmentPickerLayout.hitAt(0.5f, 0.99f) == null
    }
    check("picker render differs across pages and draws the point rows bright") {
        fun rendered(page: Int) = renderAttachmentPickerPixels(
            AttachmentPickerPanelState(
                title = "POINT FOR ZEBRA (1/7)", rows = attachmentPointPageRows(page),
                page = page, pageCount = attachmentPointPageCount(),
            ),
            1024, 512,
        )
        val first = rendered(0)
        val second = rendered(1)
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        !first.contentEquals(second) &&
            formCount(first, 1024, lx, ly, lw, lh, 235, 240, 245) > 0 &&
            formCount(second, 1024, lx, ly, lw, lh, 235, 240, 245) > 0
    }
    check("picker render dims PREV on the first page and NEXT on the last") {
        fun rendered(page: Int) = renderAttachmentPickerPixels(
            AttachmentPickerPanelState(
                title = "POINT FOR ZEBRA", rows = attachmentPointPageRows(page),
                page = page, pageCount = attachmentPointPageCount(),
            ),
            1024, 512,
        )
        val first = rendered(0)
        val last = rendered(6)
        val (px, py, pw, ph) = formRectPx(AttachmentPickerLayout.prevButton, 1024, 512)
        val (nx, ny, nw, nh) = formRectPx(AttachmentPickerLayout.nextButton, 1024, 512)
        val (bx, by, bw, bh) = formRectPx(AttachmentPickerLayout.backButton, 1024, 512)
        // Dimmed = BUTTON_FILL_BUSY (24, 90, 84); live =
        // BUTTON_FILL teal (45, 212, 191). BACK is live on
        // every page.
        formCount(first, 1024, px, py, pw, ph, 24, 90, 84) > 0 &&
            formCount(first, 1024, px, py, pw, ph, 45, 212, 191) == 0 &&
            formCount(first, 1024, nx, ny, nw, nh, 45, 212, 191) > 0 &&
            formCount(last, 1024, nx, ny, nw, nh, 24, 90, 84) > 0 &&
            formCount(last, 1024, nx, ny, nw, nh, 45, 212, 191) == 0 &&
            formCount(last, 1024, px, py, pw, ph, 45, 212, 191) > 0 &&
            formCount(first, 1024, bx, by, bw, bh, 45, 212, 191) > 0 &&
            formCount(last, 1024, bx, by, bw, bh, 45, 212, 191) > 0
    }
    check("picker render at a small size still draws rows and footer") {
        val pixels = renderAttachmentPickerPixels(
            AttachmentPickerPanelState(
                title = "POINT FOR ZEBRA (1/7)", rows = attachmentPointPageRows(0),
                page = 0, pageCount = attachmentPointPageCount(),
            ),
            256, 128,
        )
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 256, 128)
        formCount(pixels, 256, lx, ly, lw, lh, 235, 240, 245) > 0
    }
    check("picker state equality is structural for the pixel cache") {
        val a = AttachmentPickerPanelState(
            title = "POINT FOR ZEBRA (1/7)", rows = attachmentPointPageRows(0),
            page = 0, pageCount = 7,
        )
        val b = a.copy()
        val c = a.copy(page = 1, rows = attachmentPointPageRows(1))
        a == b && a != c
    }
    check("wear at a picked point records the point, and a re-wear at another keeps one entry") {
        val wear = VrWear.EMPTY.withWorn(invItemZebra, 2).withWorn(invItemZebra, 5)
        wear.pointFor(invItemZebra) == 5 && wear.worn.size == 1 &&
            VrWear.EMPTY.withWorn(invItemZebra, DEFAULT_ATTACHMENT_POINT)
                .pointFor(invItemZebra) == 0
    }

    // --- 72. M6, step 18 — detaching attachments worn
    // before this login (docs/M6-INVENTORY.md): the Current
    // Outfit Folder's links resolve the worn attachments
    // to their inventory item ids, so a tap on a worn row
    // detaches by the item id the simulator never sends.
    val invCof = UUID.fromString("13131313-1313-1313-1313-131313131313")
    val invLinkZebra = UUID.fromString("14141414-1414-1414-1414-141414141414")
    val invLinkApple = UUID.fromString("15151515-1515-1515-1515-151515151515")
    fun cofLink(linkId: UUID, targetId: UUID?, invType: Int, assetType: Int = LINK_ASSET_TYPE) =
        InventoryItem(linkId, invCof, "link", assetType, invType, "", targetId)
    check("outfit folder type is 46 and a link to an item is asset type 24") {
        COF_FOLDER_TYPE == 46 && LINK_ASSET_TYPE == 24 && ATTACHMENT_INV_TYPE == 6
    }
    check("outfit EMPTY has no worn attachments") {
        VrOutfit.EMPTY.wornAttachmentIds.isEmpty() &&
            !VrOutfit.EMPTY.isWornAttachment(invItemZebra) &&
            VrOutfit.EMPTY == VrOutfit.fromContents(emptyList())
    }
    check("outfit fromContents resolves a link to an object as a worn attachment") {
        val outfit = VrOutfit.fromContents(listOf(cofLink(invLinkZebra, invItemZebra, 6)))
        outfit.wornAttachmentIds == setOf(invItemZebra) &&
            outfit.isWornAttachment(invItemZebra) &&
            !outfit.isWornAttachment(invItemApple)
    }
    check("outfit fromContents ignores a link to a wearable") {
        VrOutfit.fromContents(listOf(cofLink(invLinkApple, invItemApple, 5)))
            .wornAttachmentIds.isEmpty()
    }
    check("outfit fromContents ignores a link with no target") {
        VrOutfit.fromContents(listOf(cofLink(invLinkZebra, null, 6)))
            .wornAttachmentIds.isEmpty()
    }
    check("outfit fromContents ignores a direct item in the COF") {
        // A direct object item's own id is not a worn id,
        // and its asset id is not a link target either.
        val direct = InventoryItem(invItemZebra, invCof, "Zebra", 6, 6, "", invItemAsset)
        VrOutfit.fromContents(listOf(direct)).wornAttachmentIds.isEmpty()
    }
    check("outfit fromContents ignores a link to a folder") {
        VrOutfit.fromContents(listOf(cofLink(invLinkApple, invItemApple, 7, 25)))
            .wornAttachmentIds.isEmpty()
    }
    check("outfit fromContents dedupes two links to the same item") {
        val outfit = VrOutfit.fromContents(listOf(
            cofLink(invLinkZebra, invItemZebra, 6),
            cofLink(invLinkApple, invItemZebra, 6),
        ))
        outfit.wornAttachmentIds == setOf(invItemZebra)
    }
    check("outfit fromContents resolves several worn attachments at once") {
        val outfit = VrOutfit.fromContents(listOf(
            cofLink(invLinkZebra, invItemZebra, 6),
            cofLink(invLinkApple, invItemApple, 6),
        ))
        outfit.wornAttachmentIds == setOf(invItemZebra, invItemApple)
    }
    check("outfit withoutWorn drops one id and leaves the rest; an unknown id is a no-op") {
        val outfit = VrOutfit.fromContents(listOf(
            cofLink(invLinkZebra, invItemZebra, 6),
            cofLink(invLinkApple, invItemApple, 6),
        ))
        outfit.withoutWorn(invItemZebra).wornAttachmentIds == setOf(invItemApple) &&
            outfit.withoutWorn(UUID(0, 0)) == outfit &&
            VrOutfit.EMPTY.withoutWorn(invItemZebra) == VrOutfit.EMPTY
    }
    check("outfit equality is structural for the volatile swap") {
        val a = VrOutfit.fromContents(listOf(cofLink(invLinkZebra, invItemZebra, 6)))
        val b = a.copy()
        val c = a.withoutWorn(invItemZebra)
        a == b && a != c && c == VrOutfit.EMPTY
    }
    check("outfit fromContents replaces wholesale on a re-fetch") {
        val before = VrOutfit.fromContents(listOf(
            cofLink(invLinkZebra, invItemZebra, 6),
            cofLink(invLinkApple, invItemApple, 6),
        ))
        val after = VrOutfit.fromContents(listOf(cofLink(invLinkApple, invItemApple, 6)))
        before.wornAttachmentIds == setOf(invItemZebra, invItemApple) &&
            after.wornAttachmentIds == setOf(invItemApple) &&
            !after.isWornAttachment(invItemZebra)
    }
    check("inventory folderByType resolves the COF folder from a skeleton carrying type 46") {
        val inv = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(
                invFolder(invCards, "Calling Cards", 2),
                invFolder(invCof, "Current Outfit", COF_FOLDER_TYPE),
                invFolder(invTrash, "Trash", 14),
            ),
        )
        inv.folderByType(COF_FOLDER_TYPE) == invCof &&
            inv.folderByType(46) == invCof &&
            VrInventory.fromLogin(
                invRoot.toString(),
                listOf(invFolder(invCards, "Calling Cards", 2), invFolder(invTrash, "Trash", 14)),
            ).folderByType(COF_FOLDER_TYPE) == null
    }
    check("inventory login reply carries the COF folder in its skeleton end to end") {
        val http = FakeHttp(HttpResponse(200, SUCCESS_XML.toByteArray(Charsets.UTF_8)))
        val binding = TrunkCoreLogin(http, "device-1", "0.1.0-M1")
        val result = binding.login(QuestLoginRequest("agni", "Test Resident", "pw-9", "last", true, true))
        val loggedIn = result as? CoreLoginResult.LoggedIn ?: return@check false
        val inv = VrInventory.fromLogin(loggedIn.inventoryRootId, loggedIn.inventorySkeleton)
        loggedIn.inventorySkeleton.size == 3 &&
            inv.folderByType(COF_FOLDER_TYPE) == invCof &&
            inv.folders[invCof]?.name == "Current Outfit"
    }
    check("inventory fetch parses a COF reply's link items with their target ids") {
        val body = mapOf("folders" to listOf(mapOf(
            "folder_id" to invCof,
            "categories" to emptyList<Map<String, Any?>>(),
            "items" to listOf(
                mapOf("item_id" to invLinkZebra, "parent_id" to invCof, "name" to "Zebra", "type" to 24, "inv_type" to 6, "desc" to "", "asset_id" to invItemZebra),
                mapOf("item_id" to invLinkApple, "parent_id" to invCof, "name" to "Shirt", "type" to 24, "inv_type" to 5, "desc" to "", "asset_id" to invItemApple),
            ),
        )))
        val contents = InventoryFetch.parseReply(Llsd.parseXml(Llsd.toXml(body).toByteArray(Charsets.UTF_8)))
        contents.size == 1 && contents[0].folderId == invCof &&
            contents[0].items.size == 2 &&
            contents[0].items.first { it.id == invLinkZebra }.let { link ->
                link.assetType == LINK_ASSET_TYPE && link.invType == 6 && link.assetId == invItemZebra
            } &&
            VrOutfit.fromContents(contents[0].items).wornAttachmentIds == setOf(invItemZebra)
    }
    check("outfit fromContents on an empty folder is EMPTY") {
        VrOutfit.fromContents(emptyList()) == VrOutfit.EMPTY &&
            VrOutfit.fromContents(emptyList()).wornAttachmentIds.isEmpty()
    }

    // --- 73. M6, step 19 — teleport (docs/M6-TELEPORT.md): the
    // region-name lookup + the teleport / teleport-home request,
    // with the simulator's start / progress / failure /
    // same-region landing reported on the status line.
    val tpBlocks = listOf(
        MapBlockInfo(1000, 1000, "Test Region", 0, 0L, 20, 0, UUID(0, 0)),
        MapBlockInfo(2000, 1500, "Elsewhere", 0, 0L, 20, 0, UUID(0, 0)),
    )
    check("teleport form defaults are the base's 128/128/30 with the region blank") {
        val form = TeleportForm()
        form.region.isEmpty() && form.x == "128" && form.y == "128" && form.z == "30" &&
            form.parse() == null && form.refusal() == "NAME A REGION"
    }
    check("teleport form parses a valid destination, trimming whitespace") {
        TeleportForm(region = "  Test Region ", x = "10", y = "20", z = "30").parse() ==
            TeleportDestination("Test Region", 10f, 20f, 30f) &&
            TeleportForm(region = "Test Region", x = "128.5", y = "0", z = "4096").parse() != null
    }
    check("teleport form refuses an unparseable coordinate") {
        val form = TeleportForm(region = "Test Region", x = "ten", y = "20", z = "30")
        form.parse() == null && form.refusal() == "X MUST BE A NUMBER" &&
            TeleportForm(region = "Test Region", x = "10", y = "20", z = "high").parse() == null &&
            TeleportForm(region = "Test Region", x = "10", y = "20", z = "high").refusal() == "Z MUST BE A NUMBER"
    }
    check("teleport form refuses a coordinate outside its range") {
        TeleportForm(region = "Test Region", x = "257", y = "20", z = "30").refusal() == "X MUST BE 0-256" &&
            TeleportForm(region = "Test Region", x = "10", y = "-1", z = "30").refusal() == "Y MUST BE 0-256" &&
            TeleportForm(region = "Test Region", x = "10", y = "20", z = "4097").refusal() == "Z MUST BE 0-4096" &&
            TeleportForm(region = "Test Region", x = "256", y = "256", z = "4096").parse() != null
    }
    check("teleport handle packs the block's grid coordinates the base's way") {
        regionHandleFor(tpBlocks, "Test Region") == ((1000L * 256L) shl 32) or (1000L * 256L) &&
            regionHandleFor(tpBlocks, "Elsewhere") == ((2000L * 256L) shl 32) or (1500L * 256L)
    }
    check("teleport lookup matches the name case-insensitively and takes the first match") {
        regionHandleFor(tpBlocks, "test region") == regionHandleFor(tpBlocks, "Test Region") &&
            regionHandleFor(
                listOf(
                    MapBlockInfo(1000, 1000, "test region", 0, 0L, 20, 0, UUID(0, 0)),
                    MapBlockInfo(2000, 1500, "Test Region", 0, 0L, 20, 0, UUID(0, 0)),
                ),
                "TEST REGION",
            ) == ((1000L * 256L) shl 32) or (1000L * 256L)
    }
    check("teleport lookup misses an unknown name") {
        regionHandleFor(tpBlocks, "Nowhere") == null &&
            regionHandleFor(emptyList(), "Test Region") == null
    }
    check("teleport cross-region test is case-insensitive and blank-current is not cross-region") {
        !isCrossRegion("Test Region", "test region") &&
            isCrossRegion("Elsewhere", "Test Region") &&
            !isCrossRegion("Elsewhere", "") &&
            !isCrossRegion("Test Region", "Test Region")
    }
    check("teleport form withRegion prefills and puts the cursor at the end") {
        val form = TeleportForm().withRegion("Test Region")
        form.region == "Test Region" && form.regionCursor == "Test Region".length &&
            form.x == "128" && form.xCursor == 3
    }
    check("teleport form withEdit replaces one field only") {
        val form = TeleportForm().withEdit(TeleportField.X, "42", 2)
        form.x == "42" && form.xCursor == 2 &&
            form.region.isEmpty() && form.y == "128" && form.z == "30" &&
            form.textOf(TeleportField.X) == "42" && form.cursorOf(TeleportField.REGION) == 0
    }
    check("teleport coordinate bounds are the region's 256 m sides and 4096 m height") {
        TELEPORT_COORD_MAX_XY == 256f && TELEPORT_COORD_MAX_Z == 4096f
    }
    check("teleport keyboard fields label REGION/X/Y/Z and are never form hits") {
        LoginFormLayout.label(LoginFormField.TELEPORT_REGION) == "REGION" &&
            LoginFormLayout.label(LoginFormField.TELEPORT_X) == "X" &&
            LoginFormLayout.label(LoginFormField.TELEPORT_Y) == "Y" &&
            LoginFormLayout.label(LoginFormField.TELEPORT_Z) == "Z" &&
            LoginFormLayout.rect(LoginFormField.TELEPORT_REGION).let { it.w == 0f && it.h == 0f } &&
            LoginFormLayout.fieldAt(0.5f, 0.5f) != LoginFormField.TELEPORT_REGION &&
            LoginFormLayout.fieldAt(0f, 0f) != LoginFormField.TELEPORT_X
    }
    check("teleport panel layout rects are inside the panel and do not overlap") {
        val rects = TeleportPanelItem.entries.map { TeleportPanelLayout.rect(it) }
        val inside = rects.all { r ->
            r.x >= 0f && r.y >= 0f && r.w > 0f && r.h > 0f &&
                r.x + r.w <= 1f && r.y + r.h <= 1f
        }
        var overlap = false
        for (i in rects.indices) {
            for (j in i + 1 until rects.size) {
                val a = rects[i]
                val b = rects[j]
                if (a.x < b.x + b.w && b.x < a.x + a.w &&
                    a.y < b.y + b.h && b.y < a.y + a.h
                ) overlap = true
            }
        }
        inside && !overlap
    }
    check("teleport panel itemAt hits each item centre") {
        TeleportPanelItem.entries.all { item ->
            val rect = TeleportPanelLayout.rect(item)
            val u = rect.x + rect.w / 2f
            val v = rect.y + rect.h / 2f
            TeleportPanelLayout.itemAt(u, v) == item
        }
    }
    check("teleport panel itemAt misses the gaps, the title, the hint, and the status line") {
        TeleportPanelLayout.itemAt(0.5f, 0.05f) == null &&
            TeleportPanelLayout.itemAt(0.5f, 0.625f) == null &&
            TeleportPanelLayout.itemAt(0.5f, 0.95f) == null &&
            TeleportPanelLayout.itemAt(0.5f, 0.74f) == null &&
            TeleportPanelLayout.itemAt(0.01f, 0.01f) == null &&
            TeleportPanelLayout.itemAt(Float.NaN, 0.5f) == null
    }
    check("teleport panel render draws the border, the title, and the fields") {
        val pixels = renderTeleportPanelPixels(
            TeleportPanelState(
                form = TeleportForm(region = "Test Region", x = "10", y = "20", z = "30"),
            ),
            1024, 512,
        )
        val (rx, ry, rw, rh) = formRectPx(TeleportPanelLayout.regionBox, 1024, 512)
        pixels.size == 1024 * 512 * 4 &&
            formIs(formPx(pixels, 1024, 0, 0), 45, 212, 191) &&
            formCount(pixels, 1024, 0, 0, 1024, 48, 235, 240, 245) > 0 &&
            formCount(pixels, 1024, rx, ry, rw, rh, 235, 240, 245) > 0
    }
    check("teleport panel render draws the value and the caret in a field") {
        val empty = renderTeleportPanelPixels(
            TeleportPanelState(form = TeleportForm(x = "", xCursor = 0)), 1024, 512,
        )
        val typed = renderTeleportPanelPixels(
            TeleportPanelState(form = TeleportForm(x = "128", xCursor = 3)), 1024, 512,
        )
        val (x, y, w, h) = formRectPx(TeleportPanelLayout.xBox, 1024, 512)
        formCount(typed, 1024, x, y, w, h, 235, 240, 245) >
            formCount(empty, 1024, x, y, w, h, 235, 240, 245) &&
            formCount(empty, 1024, x, y, w, h, 203, 213, 225) > 0
    }
    check("teleport panel render shows the status, red when an error") {
        val ok = renderTeleportPanelPixels(
            TeleportPanelState(status = "ARRIVED"), 1024, 512,
        )
        val err = renderTeleportPanelPixels(
            TeleportPanelState(status = "TELEPORT FAILED", statusError = true), 1024, 512,
        )
        formCount(ok, 1024, 0, 478, 1024, 34, 203, 213, 225) > 0 &&
            formCount(err, 1024, 0, 478, 1024, 34, 248, 113, 113) > 0 &&
            formCount(ok, 1024, 0, 478, 1024, 34, 248, 113, 113) == 0
    }
    check("chat panel TELEPORT button sits on the bottom row right of DONE and hits") {
        val rect = ChatPanelLayout.rect(ChatPanelItem.TELEPORT)
        val done = ChatPanelLayout.rect(ChatPanelItem.DONE)
        val inventory = ChatPanelLayout.rect(ChatPanelItem.INVENTORY)
        rect.x > done.x + done.w && rect.y == done.y && rect.w == done.w && rect.h == done.h &&
            rect.x + rect.w <= 1f &&
            rect.x > inventory.x + inventory.w &&
            ChatPanelLayout.itemAt(rect.x + rect.w / 2f, rect.y + rect.h / 2f) == ChatPanelItem.TELEPORT
    }
    check("chat panel render draws the TELEPORT button label") {
        val pixels = renderChatPanelPixels(ChatPanelState(), 1024, 512)
        val (x, y, w, h) = formRectPx(ChatPanelLayout.teleportButton, 1024, 512)
        formIs(formPx(pixels, 1024, x + 3, y + 2), 45, 212, 191) &&
            formCount(pixels, 1024, x, y, w, h, 13, 17, 23) > 0
    }
    check("lookupRegionHandle sends MapNameRequest and returns the handle") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].mapBlocks = tpBlocks
        val lookup = runBlocking { rc.lookupRegionHandle("test region") }
        val sent = created[0].sent.firstOrNull { it.id == Msg.MapNameRequest }
        val r = sent?.let { WireReader(it.body) }
        val ok = result is RegionConnectResult.Connected &&
            lookup == RegionLookup.Found(((1000L * 256L) shl 32) or (1000L * 256L)) &&
            sent != null && sent.reliable &&
            r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.u32() == 0L && r?.u32() == 0L && r?.bool() == false &&
            r?.str1() == "test region"
        rc.disconnect(); scope.cancel()
        ok
    }
    check("lookupRegionHandle reports NoSuchRegion for an unknown name") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].mapBlocks = tpBlocks
        val lookup = runBlocking { rc.lookupRegionHandle("Nowhere") }
        val ok = result is RegionConnectResult.Connected &&
            lookup == RegionLookup.NoSuchRegion
        rc.disconnect(); scope.cancel()
        ok
    }
    check("lookupRegionHandle times out when the grid does not answer") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created), mapLookupTimeoutMs = 200,
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        // The fake answers nothing for MapNameRequest (no blocks set).
        val lookup = runBlocking { rc.lookupRegionHandle("Test Region") }
        val ok = result is RegionConnectResult.Connected &&
            lookup == RegionLookup.TimedOut
        rc.disconnect(); scope.cancel()
        ok
    }
    check("lookupRegionHandle before connect sends nothing") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val lookup = runBlocking { rc.lookupRegionHandle("Test Region") }
        val ok = lookup == RegionLookup.NotConnected && created.isEmpty()
        scope.cancel()
        ok
    }
    check("teleportTo sends a reliable TeleportLocationRequest with the handle and coordinates") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val handle = ((1000L * 256L) shl 32) or (1000L * 256L)
        val sent = rc.teleportTo(handle, 10f, 20f, 30f)
        val msg = created[0].sent.firstOrNull { it.id == Msg.TeleportLocationRequest }
        val r = msg?.let { WireReader(it.body) }
        val ok = result is RegionConnectResult.Connected && sent &&
            msg != null && msg.reliable &&
            r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.u64() == handle &&
            r?.vec3()?.contentEquals(floatArrayOf(10f, 20f, 30f)) == true &&
            r?.vec3()?.contentEquals(floatArrayOf(0f, 1f, 0f)) == true
        rc.disconnect(); scope.cancel()
        ok
    }
    check("teleportHome sends a reliable TeleportLandmarkRequest with the null landmark") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.teleportHome()
        val msg = created[0].sent.firstOrNull { it.id == Msg.TeleportLandmarkRequest }
        val r = msg?.let { WireReader(it.body) }
        val ok = result is RegionConnectResult.Connected && sent &&
            msg != null && msg.reliable &&
            r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.uuid() == UUID(0, 0)
        rc.disconnect(); scope.cancel()
        ok
    }
    check("teleportTo and teleportHome before connect send nothing") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val ok = !rc.teleportTo(987654321L, 10f, 20f, 30f) && !rc.teleportHome() &&
            created.isEmpty()
        scope.cancel()
        ok
    }
    check("connect delivers TeleportStart, TeleportProgress, TeleportFailed and TeleportLocal to the listeners") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val starts = java.util.concurrent.CopyOnWriteArrayList<Incoming.TeleportStart>()
        val progresses = java.util.concurrent.CopyOnWriteArrayList<Incoming.TeleportProgress>()
        val failures = java.util.concurrent.CopyOnWriteArrayList<Incoming.TeleportFailed>()
        val locals = java.util.concurrent.CopyOnWriteArrayList<Incoming.TeleportLocal>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            onTeleportStart = { starts += it },
            onTeleportProgress = { progresses += it },
            onTeleportFailed = { failures += it },
            onTeleportLocal = { locals += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(Msg.TeleportStart, teleportStartBody())
        created[0].emitReceived(Msg.TeleportProgress, teleportProgressBody("Teleporting..."))
        created[0].emitReceived(Msg.TeleportFailed, teleportFailedBody("No such region"))
        created[0].emitReceived(
            Msg.TeleportLocal,
            teleportLocalBody(floatArrayOf(10f, 20f, 30f), floatArrayOf(1f, 0f, 0f)),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        // The TeleportLocal handler sends an AgentUpdate at once,
        // carrying the new position as the camera — the last one
        // after the emit proves it, not the next idle tick.
        val updates = created[0].sent.filter { it.id == Msg.AgentUpdate }
        val last = updates.lastOrNull()?.let { WireReader(it.body) }
        last?.uuid(); last?.uuid()
        last?.vec3(); last?.vec3(); last?.u8()
        val camera = last?.vec3()
        val ok = result is RegionConnectResult.Connected &&
            starts.size == 1 && progresses.size == 1 &&
            progresses[0].message == "Teleporting..." &&
            failures.size == 1 && failures[0].reason == "No such region" &&
            locals.size == 1 &&
            locals[0].position.contentEquals(floatArrayOf(10f, 20f, 30f)) &&
            camera?.contentEquals(floatArrayOf(10f, 20f, 30f)) == true
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect without teleport listeners drops the teleport messages silently") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(Msg.TeleportStart, teleportStartBody())
        created[0].emitReceived(Msg.TeleportFailed, teleportFailedBody("No such region"))
        created[0].emitReceived(
            Msg.TeleportLocal,
            teleportLocalBody(floatArrayOf(10f, 20f, 30f), floatArrayOf(1f, 0f, 0f)),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.CONNECTED
        rc.disconnect(); scope.cancel()
        ok
    }

    // --- 74. M6, step 20 — the event queue + TeleportFinish arrival
    // (docs/M6-EVENT-QUEUE.md): the long-poll starts once the caps
    // land, a TeleportFinish re-enters on the destination through
    // the crossing machinery (with the event's circuit code), and
    // the teleport view's fresh-login hint follows the queue.
    fun teleportFinishInfo(
        simIp: Any = byteArrayOf(10, 0, 0, 2),
        simPort: Int? = 9001,
        seed: String? = "http://10.0.0.2:9000/seed",
        circuitCode: Int? = 12345,
        regionHandle: Long? = 555L,
        location: List<Number>? = listOf(200, 200, 30),
        lookAt: List<Number>? = listOf(0, 1, 0),
    ): Map<String, Any?> {
        val info = mutableMapOf<String, Any?>()
        info["SimIP"] = simIp
        if (simPort != null) info["SimPort"] = simPort
        if (seed != null) info["SeedCapability"] = seed
        if (circuitCode != null) info["CircuitCode"] = circuitCode
        if (regionHandle != null) info["RegionHandle"] = regionHandle
        if (location != null) info["Location"] = location
        if (lookAt != null) info["LookAt"] = lookAt
        return info
    }
    fun teleportFinishEvent(info: Map<String, Any?> = teleportFinishInfo()): Map<String, Any?> =
        mapOf("message" to "TeleportFinish", "body" to mapOf("Info" to listOf(info)))
    fun eqResponse(event: Map<String, Any?>): HttpResponse =
        HttpResponse(
            200,
            Llsd.toXml(mapOf("id" to 1, "events" to listOf(event))).toByteArray(Charsets.UTF_8),
        )
    fun queueCapsHttp(
        eqResponses: ArrayDeque<HttpResponse>,
        seedCaps: Map<String, String> = mapOf(
            "EventQueueGet" to "http://127.0.0.1:9000/eq",
        ),
    ) = FakeQueueHttp(
        HttpResponse(200, Llsd.toXml(seedCaps).toByteArray(Charsets.UTF_8)),
        eqResponses,
    )
    check("teleportFinish parses Info as a list with the destination and the arrival spot") {
        val f = parseTeleportFinish(mapOf("Info" to listOf(teleportFinishInfo())), 99)
        f != null && f.simIp == "10.0.0.2" && f.simPort == 9001 &&
            f.seedCapability == "http://10.0.0.2:9000/seed" && f.circuitCode == 12345 &&
            f.regionHandle == 555L &&
            f.position.contentEquals(floatArrayOf(200f, 200f, 30f)) &&
            f.lookAt.contentEquals(floatArrayOf(0f, 1f, 0f))
    }
    check("teleportFinish parses Info as a bare map") {
        val f = parseTeleportFinish(mapOf("Info" to teleportFinishInfo()), 99)
        f != null && f.simIp == "10.0.0.2" && f.simPort == 9001
    }
    check("teleportFinish parses SimIP as a dotted string") {
        val f = parseTeleportFinish(mapOf("Info" to listOf(teleportFinishInfo(simIp = "10.0.0.3"))), 99)
        f != null && f.simIp == "10.0.0.3"
    }
    check("teleportFinish defaults the circuit code, seed, position and look direction when absent") {
        val f = parseTeleportFinish(
            mapOf(
                "Info" to listOf(
                    teleportFinishInfo(
                        circuitCode = null, seed = null, regionHandle = null,
                        location = null, lookAt = null,
                    ),
                ),
            ),
            99,
        )
        f != null && f.circuitCode == 99 && f.seedCapability.isEmpty() && f.regionHandle == 0L &&
            f.position.contentEquals(floatArrayOf(128f, 128f, 30f)) &&
            f.lookAt.contentEquals(floatArrayOf(0f, 1f, 0f))
    }
    check("teleportFinish refuses a missing or empty Info block") {
        parseTeleportFinish(emptyMap<String, Any?>(), 99) == null &&
            parseTeleportFinish(mapOf("Info" to emptyList<Any>()), 99) == null &&
            parseTeleportFinish(mapOf("Info" to "not a map"), 99) == null &&
            parseTeleportFinish(mapOf("Info" to listOf("not a map")), 99) == null
    }
    check("teleportFinish refuses a missing SimPort") {
        parseTeleportFinish(mapOf("Info" to listOf(teleportFinishInfo(simPort = null))), 99) == null
    }
    check("teleportFinish refuses a SimIP of the wrong size or type") {
        parseTeleportFinish(mapOf("Info" to listOf(teleportFinishInfo(simIp = byteArrayOf(10, 0, 0)))), 99) == null &&
            parseTeleportFinish(mapOf("Info" to listOf(teleportFinishInfo(simIp = 12345))), 99) == null
    }
    check("teleportFinish reads a short Location as absent, not a guessed spot") {
        val f = parseTeleportFinish(mapOf("Info" to listOf(teleportFinishInfo(location = listOf(10, 20)))), 99)
        f != null && f.position.contentEquals(floatArrayOf(128f, 128f, 30f))
    }
    check("teleportFinish facts convert to the crossing the re-enter loop follows") {
        val f = parseTeleportFinish(mapOf("Info" to listOf(teleportFinishInfo())), 99)!!
        val c = f.toCrossedRegionFacts()
        c.ip == "10.0.0.2" && c.port == 9001 && c.regionHandle == 555L &&
            c.seedCapability == "http://10.0.0.2:9000/seed" &&
            c.position.contentEquals(floatArrayOf(200f, 200f, 30f)) &&
            c.lookAt.contentEquals(floatArrayOf(0f, 1f, 0f))
    }
    check("teleportArrivedStatusText names the destination region") {
        teleportArrivedStatusText(
            "Test Resident",
            RegionInfo(
                "Elsewhere", 0, 20f, 987654322L,
                floatArrayOf(200f, 200f, 30f), floatArrayOf(0f, 1f, 0f),
            ),
        ) == "Logged in as Test Resident — arrived in Elsewhere (region 987654322)." &&
            teleportArrivedStatusText(
                "Test Resident",
                RegionInfo(
                    "", 0, 20f, 0L,
                    floatArrayOf(128f, 128f, 30f), floatArrayOf(0f, 1f, 0f),
                ),
            ).contains("arrived in the next region")
    }
    check("teleport panel hides the fresh-login hint while the arrival is handled") {
        val handled = renderTeleportPanelPixels(TeleportPanelState(arrivalHandled = true), 1024, 512)
        formCount(handled, 1024, 0, 320, 1024, 14, 203, 213, 225) == 0
    }
    check("teleport panel shows the fresh-login hint while the arrival is not handled") {
        val plain = renderTeleportPanelPixels(TeleportPanelState(), 1024, 512)
        formCount(plain, 1024, 0, 320, 1024, 14, 203, 213, 225) > 0
    }
    check("connect starts the event queue after the caps land") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val http = queueCapsHttp(ArrayDeque())
        val rc = RegionConnect(feedSession(), scope, connectFactory(created), http = http)
        val result = runBlocking { rc.connect(connectFacts()) }
        var running = false
        runBlocking {
            for (i in 0 until 100) {
                if (rc.eventQueueRunning) { running = true; break }
                kotlinx.coroutines.delay(50)
            }
        }
        val ok = result is RegionConnectResult.Connected && running && http.eqCalls >= 1 &&
            rc.eventQueueError == null
        rc.disconnect(); scope.cancel()
        ok
    }
    check("a TeleportFinish on the event queue re-enters on the destination region") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val arrived = java.util.concurrent.CopyOnWriteArrayList<RegionInfo>()
        val changes = java.util.concurrent.CopyOnWriteArrayList<RegionChange>()
        val http = queueCapsHttp(
            ArrayDeque(
                listOf(
                    eqResponse(teleportFinishEvent(teleportFinishInfo(circuitCode = 54321))),
                ),
            ),
        )
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created), http = http,
            onTeleportArrived = { arrived += it },
            onRegionChanged = { changes += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        var reentered = false
        runBlocking {
            for (i in 0 until 100) {
                if (created.size == 2 && rc.state == RegionConnectState.CONNECTED &&
                    rc.region?.regionHandle == 987654322L && arrived.size == 1
                ) { reentered = true; break }
                kotlinx.coroutines.delay(50)
            }
        }
        // The neighbour's handshake used the event's circuit code,
        // and the first idle update reports the arrival position,
        // not the region default.
        val firstUpdate = created.getOrNull(1)?.sent?.firstOrNull { it.id == Msg.AgentUpdate }
        val r = firstUpdate?.let { WireReader(it.body) }
        r?.uuid(); r?.uuid()
        repeat(3) { r?.f32() }; repeat(3) { r?.f32() }; r?.u8()
        val camera = r?.vec3()
        val secondUse = created.getOrNull(1)?.sent?.firstOrNull { it.id == Msg.UseCircuitCode }
        val u = secondUse?.let { WireReader(it.body) }
        // The new region's queue restarts on its own caps.
        var queueRestarted = false
        runBlocking {
            for (i in 0 until 100) {
                if (rc.eventQueueRunning) { queueRestarted = true; break }
                kotlinx.coroutines.delay(50)
            }
        }
        val ok = result is RegionConnectResult.Connected && reentered &&
            created.size == 2 && created[0].closed && !created[1].closed &&
            created[1].host == "10.0.0.2" && created[1].port == 9001 &&
            rc.crossingCount == 0 && rc.pendingCrossing == null && changes.isEmpty() &&
            arrived.size == 1 && arrived[0].regionHandle == 987654322L &&
            secondUse != null && u?.u32() == 54321L &&
            u?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            u?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            camera?.contentEquals(floatArrayOf(200f, 200f, 30f)) == true &&
            queueRestarted
        rc.disconnect(); scope.cancel()
        ok
    }
    check("a TeleportFinish without a usable Info block is dropped") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val arrived = java.util.concurrent.CopyOnWriteArrayList<RegionInfo>()
        val http = queueCapsHttp(
            ArrayDeque(
                listOf(
                    eqResponse(
                        mapOf(
                            "message" to "TeleportFinish",
                            "body" to mapOf("Info" to emptyList<Any>()),
                        ),
                    ),
                ),
            ),
        )
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created), http = http,
            onTeleportArrived = { arrived += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        runBlocking { kotlinx.coroutines.delay(400) }
        val ok = result is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.CONNECTED && created.size == 1 &&
            arrived.isEmpty() && rc.eventQueueRunning
        rc.disconnect(); scope.cancel()
        ok
    }
    check("disconnect stops the event queue") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val http = queueCapsHttp(ArrayDeque())
        val rc = RegionConnect(feedSession(), scope, connectFactory(created), http = http)
        val result = runBlocking { rc.connect(connectFacts()) }
        var running = false
        runBlocking {
            for (i in 0 until 100) {
                if (rc.eventQueueRunning) { running = true; break }
                kotlinx.coroutines.delay(50)
            }
        }
        rc.disconnect()
        runBlocking { kotlinx.coroutines.delay(300) }
        val callsAfterSettle = http.eqCalls
        runBlocking { kotlinx.coroutines.delay(300) }
        val ok = result is RegionConnectResult.Connected && running &&
            !rc.eventQueueRunning && http.eqCalls == callsAfterSettle
        scope.cancel()
        ok
    }
    check("connect without EventQueueGet never starts a queue") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val http = queueCapsHttp(ArrayDeque(), seedCaps = emptyMap())
        val rc = RegionConnect(feedSession(), scope, connectFactory(created), http = http)
        val result = runBlocking { rc.connect(connectFacts()) }
        runBlocking { kotlinx.coroutines.delay(400) }
        val ok = result is RegionConnectResult.Connected &&
            !rc.eventQueueRunning && http.eqCalls == 0 && rc.capabilities.isEmpty()
        rc.disconnect(); scope.cancel()
        ok
    }

    // --- 75. M6, step 21 — landmark teleport (docs/M6-TELEPORT.md):
    // the Landmarks folder's landmark items, the picker view on
    // the quad panel, and the TeleportLandmarkRequest carrying
    // the tapped row's inventory item id (the base's rule).
    check("landmarks folder type is FT_LANDMARK (3) and the landmark asset type is 3") {
        LANDMARKS_FOLDER_TYPE == 3 && LANDMARK_ASSET_TYPE == 3
    }
    val lmFolder = UUID.fromString("41414141-4141-4141-4141-414141414141")
    val lmHome = UUID.fromString("51515151-5151-5151-5151-515151515151")
    val lmElse = UUID.fromString("61616161-6161-6161-6161-616161616161")
    val lmTexture = UUID.fromString("71717171-7171-7171-7171-717171717171")
    fun lmInventory() = VrInventory.fromLogin(
        invRoot.toString(),
        listOf(invFolder(lmFolder, "Landmarks", LANDMARKS_FOLDER_TYPE)),
    ).withContents(
        FolderContents(
            lmFolder,
            items = listOf(
                InventoryItem(lmElse, lmFolder, "Elsewhere", 3, 3, "", null),
                InventoryItem(lmHome, lmFolder, "Home", 3, 3, "", null),
                InventoryItem(lmTexture, lmFolder, "A texture", 0, 0, "", null),
            ),
        ),
    )
    check("landmarks lists the Landmarks folder's landmark items, sorted by name") {
        val found = landmarks(lmInventory())
        found.size == 2 &&
            found[0].itemId == lmElse && found[0].name == "Elsewhere" &&
            found[1].itemId == lmHome && found[1].name == "Home"
    }
    check("landmarks is empty without a Landmarks folder in the skeleton") {
        val inv = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(invFolder(invCards, "Calling Cards", 2)),
        )
        landmarks(inv).isEmpty()
    }
    check("landmarks is empty until the folder's contents are fetched") {
        val inv = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(invFolder(lmFolder, "Landmarks", LANDMARKS_FOLDER_TYPE)),
        )
        landmarks(inv).isEmpty()
    }
    check("landmarks excludes non-landmark asset types in the folder") {
        landmarks(lmInventory()).none { it.itemId == lmTexture }
    }
    check("landmark entry labels a blank name UNNAMED LANDMARK and keeps a real name") {
        LandmarkEntry(lmHome, "").label == "UNNAMED LANDMARK" &&
            LandmarkEntry(lmHome, "Home").label == "Home"
    }
    check("landmark paging counts pages and clamps the page into range") {
        val ten = (0 until 10).map { LandmarkEntry(UUID(0, it.toLong()), "LM $it") }
        landmarkPageCount(ten) == 2 &&
            landmarkPageRows(ten, 0).size == 9 &&
            landmarkPageRows(ten, 1).size == 1 &&
            landmarkPageRows(ten, -1) == landmarkPageRows(ten, 0) &&
            landmarkPageRows(ten, 99) == landmarkPageRows(ten, 1) &&
            landmarkPageCount(emptyList()) == 1 &&
            landmarkPageRows(emptyList(), 0).isEmpty()
    }
    check("landmark panel hitAt hits rows and the footer, and misses the title and gaps") {
        val area = ImPanelLayout.threadArea
        val rowH = area.h / LANDMARK_PICKER_VISIBLE_ROWS
        LandmarkPanelLayout.hitAt(area.x + area.w / 2f, area.y + rowH / 2f) ==
            LandmarkHit.LandmarkRow(0) &&
            LandmarkPanelLayout.hitAt(area.x + area.w / 2f, area.y + 8.5f * rowH) ==
                LandmarkHit.LandmarkRow(8) &&
            LandmarkPanelLayout.hitAt(
                LandmarkPanelLayout.prevButton.x + LandmarkPanelLayout.prevButton.w / 2f,
                LandmarkPanelLayout.prevButton.y + LandmarkPanelLayout.prevButton.h / 2f,
            ) == LandmarkHit.Prev &&
            LandmarkPanelLayout.hitAt(
                LandmarkPanelLayout.nextButton.x + LandmarkPanelLayout.nextButton.w / 2f,
                LandmarkPanelLayout.nextButton.y + LandmarkPanelLayout.nextButton.h / 2f,
            ) == LandmarkHit.Next &&
            LandmarkPanelLayout.hitAt(
                LandmarkPanelLayout.backButton.x + LandmarkPanelLayout.backButton.w / 2f,
                LandmarkPanelLayout.backButton.y + LandmarkPanelLayout.backButton.h / 2f,
            ) == LandmarkHit.Back &&
            LandmarkPanelLayout.hitAt(0.5f, 0.02f) == null &&
            LandmarkPanelLayout.hitAt(0.5f, 0.95f) == null &&
            LandmarkPanelLayout.hitAt(Float.NaN, 0.5f) == null
    }
    check("landmark panel layout rects are inside the panel and the rows end above the footer") {
        val rects = listOf(
            LandmarkPanelLayout.prevButton,
            LandmarkPanelLayout.backButton,
            LandmarkPanelLayout.nextButton,
        )
        val inside = rects.all { r ->
            r.x >= 0f && r.y >= 0f && r.w > 0f && r.h > 0f &&
                r.x + r.w <= 1f && r.y + r.h <= 1f
        }
        var overlap = false
        for (i in rects.indices) {
            for (j in i + 1 until rects.size) {
                val a = rects[i]
                val b = rects[j]
                if (a.x < b.x + b.w && b.x < a.x + a.w &&
                    a.y < b.y + b.h && b.y < a.y + a.h
                ) overlap = true
            }
        }
        inside && !overlap &&
            ImPanelLayout.threadArea.y + ImPanelLayout.threadArea.h <=
                LandmarkPanelLayout.prevButton.y
    }
    check("landmark panel render draws the title and the rows") {
        val pixels = renderLandmarkPanelPixels(
            LandmarkPanelState(entries = landmarks(lmInventory())),
            1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        pixels.size == 1024 * 512 * 4 &&
            formCount(pixels, 1024, 0, 0, 1024, 48, 235, 240, 245) > 0 &&
            formCount(pixels, 1024, lx, ly, lw, lh, 235, 240, 245) > 0
    }
    check("landmark panel render shows LOADING... while fetching and NO LANDMARKS YET when empty") {
        val loading = renderLandmarkPanelPixels(
            LandmarkPanelState(loading = true), 1024, 512,
        )
        val empty = renderLandmarkPanelPixels(
            LandmarkPanelState(), 1024, 512,
        )
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        formCount(loading, 1024, lx, ly, lw, lh, 203, 213, 225) > 0 &&
            formCount(empty, 1024, lx, ly, lw, lh, 203, 213, 225) > 0 &&
            !loading.contentEquals(empty)
    }
    check("landmark panel render carries the page in the title past the first page") {
        val nine = (0 until 9).map { LandmarkEntry(UUID(0, it.toLong()), "LM $it") }
        val first = renderLandmarkPanelPixels(
            LandmarkPanelState(entries = nine, page = 0, pageCount = 2),
            1024, 512,
        )
        val second = renderLandmarkPanelPixels(
            LandmarkPanelState(entries = nine, page = 1, pageCount = 2),
            1024, 512,
        )
        // The rows are identical on both renders — only the title differs.
        !first.contentEquals(second)
    }
    check("landmark panel render shows the status, red when an error") {
        val ok = renderLandmarkPanelPixels(
            LandmarkPanelState(status = "ARRIVED IN ELSEWHERE"), 1024, 512,
        )
        val err = renderLandmarkPanelPixels(
            LandmarkPanelState(status = "TELEPORT FAILED", statusError = true), 1024, 512,
        )
        formCount(ok, 1024, 0, 478, 1024, 34, 203, 213, 225) > 0 &&
            formCount(err, 1024, 0, 478, 1024, 34, 248, 113, 113) > 0 &&
            formCount(ok, 1024, 0, 478, 1024, 34, 248, 113, 113) == 0
    }
    check("landmark panel render dims PREV on the first page and NEXT on the last") {
        val ten = (0 until 10).map { LandmarkEntry(UUID(0, it.toLong()), "LM $it") }
        val first = renderLandmarkPanelPixels(
            LandmarkPanelState(entries = landmarkPageRows(ten, 0), page = 0, pageCount = 2),
            1024, 512,
        )
        val last = renderLandmarkPanelPixels(
            LandmarkPanelState(entries = landmarkPageRows(ten, 1), page = 1, pageCount = 2),
            1024, 512,
        )
        val (px, py, pw, ph) = formRectPx(LandmarkPanelLayout.prevButton, 1024, 512)
        val (nx, ny, nw, nh) = formRectPx(LandmarkPanelLayout.nextButton, 1024, 512)
        formCount(first, 1024, px, py, pw, ph, 24, 90, 84) > 0 &&
            formCount(first, 1024, nx, ny, nw, nh, 45, 212, 191) > 0 &&
            formCount(last, 1024, px, py, pw, ph, 45, 212, 191) > 0 &&
            formCount(last, 1024, nx, ny, nw, nh, 24, 90, 84) > 0
    }
    check("teleport panel LANDMARKS button sits right of HOME on the action row and hits") {
        val rect = TeleportPanelLayout.rect(TeleportPanelItem.LANDMARKS)
        val home = TeleportPanelLayout.rect(TeleportPanelItem.HOME)
        val teleport = TeleportPanelLayout.rect(TeleportPanelItem.TELEPORT)
        rect.x > home.x + home.w && rect.y == home.y &&
            rect.w == home.w && rect.h == home.h &&
            rect.x + rect.w <= 1f &&
            teleport.w == home.w && home.w == rect.w &&
            TeleportPanelLayout.itemAt(rect.x + rect.w / 2f, rect.y + rect.h / 2f) ==
                TeleportPanelItem.LANDMARKS
    }
    check("teleport panel render draws the LANDMARKS button label") {
        val pixels = renderTeleportPanelPixels(TeleportPanelState(), 1024, 512)
        val (x, y, w, h) = formRectPx(TeleportPanelLayout.landmarksButton, 1024, 512)
        formIs(formPx(pixels, 1024, x + 3, y + 2), 45, 212, 191) &&
            formCount(pixels, 1024, x, y, w, h, 13, 17, 23) > 0
    }
    check("teleportLandmark sends a reliable TeleportLandmarkRequest with the landmark item id") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.teleportLandmark(lmHome)
        val msg = created[0].sent.firstOrNull { it.id == Msg.TeleportLandmarkRequest }
        val r = msg?.let { WireReader(it.body) }
        val ok = result is RegionConnectResult.Connected && sent &&
            msg != null && msg.reliable &&
            r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.uuid() == lmHome
        rc.disconnect(); scope.cancel()
        ok
    }
    check("teleportLandmark before connect sends nothing") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val ok = !rc.teleportLandmark(lmHome) && created.isEmpty()
        scope.cancel()
        ok
    }

    // --- 76. M2 follow-up — rig placement (docs/M2-RIG-PLACEMENT.md):
    // the tracked head + controllers live in LOCAL space, the world
    // in region space; the placement carries the render camera (and
    // the laser + indicator dots) into region space, while the
    // sampler, the panel quad layer, and the indicator plan's input
    // stay LOCAL. The torso yaw cancels out (region yaw − torso yaw
    // = snap-turn + calibration), so the placement needs no solved
    // pose — only the located head pose, the avatar's region feet,
    // and the frame offset.
    fun rigPlacementVec(a: Vec3, x: Float, y: Float, z: Float, eps: Float = 1e-3f): Boolean =
        kotlin.math.abs(a.x - x) <= eps &&
            kotlin.math.abs(a.y - y) <= eps &&
            kotlin.math.abs(a.z - z) <= eps
    val rigAvatar = Vec3(128f, 128f, 30f)
    fun rigHeadPose(
        position: DoubleArray = doubleArrayOf(0.0, 1.6, 0.0),
        orientation: DoubleArray = doubleArrayOf(0.0, 0.0, 0.0, 1.0),
        leftEye: StereoEyePose? = StereoEyePose(
            doubleArrayOf(-0.032, 1.6, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
        ),
        rightEye: StereoEyePose? = StereoEyePose(
            doubleArrayOf(0.032, 1.6, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
        ),
    ) = StereoHeadPose(
        position = position,
        orientation = orientation,
        leftFov = XrCameraRig.XrFov(-0.8, 0.8, 0.8, -0.8),
        rightFov = XrCameraRig.XrFov(-0.8, 0.8, 0.8, -0.8),
        leftEyePose = leftEye,
        rightEyePose = rightEye,
        predictedDisplayTimeNs = 123456789L,
    )
    check("rig placement puts a standing head over the avatar's feet at identity offset") {
        val placed = placeHeadPose(rigHeadPose(), RigPlacement(rigAvatar, 0f))
        placed != null &&
            approxVec(placed.position, doubleArrayOf(128.0, 128.0, 31.6), 1e-6) &&
            approxVec(placed.orientation, doubleArrayOf(0.0, 0.0, 0.0, 1.0), 1e-6) &&
            placed.predictedDisplayTimeNs == 123456789L
    }
    check("rig placement turns the head's facing by the frame offset, not its height") {
        val placed = placeHeadPose(
            rigHeadPose(), RigPlacement(rigAvatar, (Math.PI / 2).toFloat()),
        )
        val forward = placed?.let {
            Quat(
                it.orientation[0].toFloat(), it.orientation[1].toFloat(),
                it.orientation[2].toFloat(), it.orientation[3].toFloat(),
            ).rotate(Vec3(1f, 0f, 0f))
        }
        placed != null &&
            approxVec(placed.position, doubleArrayOf(128.0, 128.0, 31.6), 1e-6) &&
            forward != null && rigPlacementVec(forward, 0f, 1f, 0f, 1e-4f)
    }
    check("rig placement carries a forward step into region space through the frame offset") {
        val forward = rigHeadPose(position = doubleArrayOf(0.0, 1.6, -0.5))
        val plain = placeHeadPose(forward, RigPlacement(rigAvatar, 0f))
        val turned = placeHeadPose(forward, RigPlacement(rigAvatar, (Math.PI / 2).toFloat()))
        plain != null && approxVec(plain.position, doubleArrayOf(128.5, 128.0, 31.6), 1e-6) &&
            turned != null && approxVec(turned.position, doubleArrayOf(128.0, 128.5, 31.6), 1e-6)
    }
    check("rig placement places both eye poses and carries the FOVs through") {
        // The placed eyes round-trip through Float Vec3, whose
        // ulp near 128 m is ~1.5e-5 — so the tolerance is 1e-4,
        // not 1e-6: the check asserts the placement, not Float
        // exactness (a 1e-6 tolerance fails on the rounding
        // alone, as the first verify run showed).
        val placed = placeHeadPose(rigHeadPose(), RigPlacement(rigAvatar, 0f))
        val left = placed?.leftEyePose
        val right = placed?.rightEyePose
        placed != null && left != null && right != null &&
            approxVec(left.position, doubleArrayOf(128.0, 128.032, 31.6), 1e-4) &&
            approxVec(right.position, doubleArrayOf(128.0, 127.968, 31.6), 1e-4) &&
            placed.leftFov.angleLeft == -0.8 && placed.rightFov.angleRight == 0.8
    }
    check("rig placement keeps null eye poses null") {
        val placed = placeHeadPose(
            rigHeadPose(leftEye = null, rightEye = null), RigPlacement(rigAvatar, 0f),
        )
        placed != null && placed.leftEyePose == null && placed.rightEyePose == null &&
            approxVec(placed.position, doubleArrayOf(128.0, 128.0, 31.6), 1e-6)
    }
    check("rig placement refuses a malformed pose or placement instead of guessing") {
        val badPosition = rigHeadPose(position = doubleArrayOf(0.0, 1.6))
        val badOrientation = rigHeadPose(
            orientation = doubleArrayOf(0.0, 0.0, 0.0, Double.NaN),
        )
        val oneEye = rigHeadPose(rightEye = null)
        val badAvatar = RigPlacement(Vec3(Float.NaN, 128f, 30f), 0f)
        val badOffset = RigPlacement(rigAvatar, Float.NaN)
        placeHeadPose(badPosition, RigPlacement(rigAvatar, 0f)) == null &&
            placeHeadPose(badOrientation, RigPlacement(rigAvatar, 0f)) == null &&
            placeHeadPose(oneEye, RigPlacement(rigAvatar, 0f)) == null &&
            placeHeadPose(rigHeadPose(), badAvatar) == null &&
            placeHeadPose(rigHeadPose(), badOffset) == null
    }
    check("rig placement maps a LOCAL point through the avatar-local basis into the region") {
        val plain = placePointInRegion(Vec3(0.2f, 1.5f, -0.3f), RigPlacement(rigAvatar, 0f))
        val turned = placePointInRegion(
            Vec3(0.2f, 1.5f, -0.3f), RigPlacement(rigAvatar, (Math.PI / 2).toFloat()),
        )
        rigPlacementVec(plain, 128.3f, 127.8f, 31.5f) &&
            rigPlacementVec(turned, 128.2f, 128.3f, 31.5f) &&
            // A non-finite point stays where it was — never a
            // thrown frame, never an invented position.
            placePointInRegion(
                Vec3(Float.NaN, 1.5f, -0.3f), RigPlacement(rigAvatar, 0f),
            ).let { it.x.isNaN() && it.y == 1.5f && it.z == -0.3f }
    }
    check("rig placement composes a LOCAL rotation with the frame offset") {
        val plain = placeRotationInRegion(
            Quat(0f, 0f, 0f, 1f), RigPlacement(rigAvatar, 0f),
        )
        val turned = placeRotationInRegion(
            Quat(0f, 0f, 0f, 1f), RigPlacement(rigAvatar, (Math.PI / 2).toFloat()),
        )
        rigPlacementVec(plain.rotate(Vec3(1f, 0f, 0f)), 1f, 0f, 0f, 1e-4f) &&
            rigPlacementVec(plain.rotate(Vec3(0f, 0f, 1f)), 0f, 0f, 1f, 1e-4f) &&
            rigPlacementVec(turned.rotate(Vec3(1f, 0f, 0f)), 0f, 1f, 0f, 1e-4f) &&
            rigPlacementVec(turned.rotate(Vec3(0f, 0f, 1f)), 0f, 0f, 1f, 1e-4f)
    }
    check("rig placement places both laser endpoints in region space") {
        val placed = placeLaserInRegion(
            PanelLaser(Vec3(0.2f, 1.5f, -0.3f), Vec3(0.2f, 1.5f, -1.3f)),
            RigPlacement(rigAvatar, 0f),
        )
        rigPlacementVec(placed.start, 128.3f, 127.8f, 31.5f) &&
            rigPlacementVec(placed.end, 129.3f, 127.8f, 31.5f)
    }
    check("rig placement places the indicator dots and keeps their scale and kind") {
        val plan = planCaptureIndicator(
            doubleArrayOf(0.0, 1.6, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            eyeLive = true, faceLive = false,
        )
        val placed = plan?.let { placeCaptureIndicatorPlan(it, RigPlacement(rigAvatar, 0f)) }
        val dot = placed?.dots?.singleOrNull()
        plan != null && placed != null && dot != null &&
            dot.kind == CaptureIndicatorKind.EYE &&
            rigPlacementVec(dot.center, 128.9f, 127.7f, 31.38f) &&
            dot.scale == Vec3(
                CAPTURE_INDICATOR_DOT_SIZE_M,
                CAPTURE_INDICATOR_DOT_SIZE_M,
                CAPTURE_INDICATOR_DOT_SIZE_M * 0.25f,
            ) &&
            placeCaptureIndicatorPlan(
                CaptureIndicatorPlan(emptyList()), RigPlacement(rigAvatar, 0f),
            ).dots.isEmpty()
    }
    fun rigLoopViews(): XrFrameViewsFacts = goodFrameViewsFacts().copy(
        headPosition = doubleArrayOf(0.0, 1.6, 0.0),
        views = listOf(
            XrFrameView(
                doubleArrayOf(-0.032, 1.6, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
                XrCameraRig.XrFov(-0.8, 0.8, 0.8, -0.8), true, true,
            ),
            XrFrameView(
                doubleArrayOf(0.032, 1.6, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
                XrCameraRig.XrFov(-0.8, 0.8, 0.8, -0.8), true, true,
            ),
        ),
    )
    fun rigLoop(
        locateFacts: XrFrameViewsFacts = rigLoopViews(),
        panel: VrPanelController? = null,
        capture: CaptureSampler? = null,
        placement: (() -> RigPlacement?)? = null,
        snapshot: (() -> WorldSnapshot?)? = null,
        onObjectDrag: ((ObjectDragEvent) -> Unit)? = null,
    ): Triple<FrameLoop, FakeFrameBridge, MutableMap<XrCameraRig.XrEye, DoubleArray>> {
        val bridge = FakeFrameBridge(locateFacts = locateFacts)
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val eyes = mutableMapOf<XrCameraRig.XrEye, DoubleArray>()
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, eye -> eyes[eye.eye] = eye.view.eye.copyOf() },
            images, null, capture, panel = panel,
            rigPlacementProvider = placement,
            snapshotProvider = snapshot,
            onObjectDrag = onObjectDrag,
        )
        return Triple(loop, bridge, eyes)
    }
    check("frame loop renders the placed camera when a placement stands") {
        // 1e-4 on the placed eyes, as above: the placement
        // round-trips through Float Vec3.
        val (loop, _, eyes) = rigLoop(placement = { RigPlacement(rigAvatar, 0f) })
        val result = loop.runOnce()
        result == FrameLoopResult.RENDERED &&
            loop.lastRigPlacement == RigPlacement(rigAvatar, 0f) &&
            eyes[XrCameraRig.XrEye.LEFT]?.let {
                approxVec(it, doubleArrayOf(128.0, 128.032, 31.6), 1e-4)
            } == true &&
            eyes[XrCameraRig.XrEye.RIGHT]?.let {
                approxVec(it, doubleArrayOf(128.0, 127.968, 31.6), 1e-4)
            } == true
    }
    check("frame loop renders the verbatim LOCAL camera with no placement") {
        val (loop, _, eyes) = rigLoop(placement = null)
        val result = loop.runOnce()
        result == FrameLoopResult.RENDERED &&
            loop.lastRigPlacement == null &&
            eyes[XrCameraRig.XrEye.LEFT]?.let {
                approxVec(it, doubleArrayOf(-0.032, 1.6, 0.0), 1e-9)
            } == true &&
            eyes[XrCameraRig.XrEye.RIGHT]?.let {
                approxVec(it, doubleArrayOf(0.032, 1.6, 0.0), 1e-9)
            } == true
    }
    check("frame loop falls back to the LOCAL camera when the placement goes away") {
        var calls = 0
        val (loop, _, eyes) = rigLoop(
            placement = { if (calls++ == 0) RigPlacement(rigAvatar, 0f) else null },
        )
        val first = loop.runOnce()
        val firstLeft = eyes[XrCameraRig.XrEye.LEFT]?.copyOf()
        val second = loop.runOnce()
        val secondLeft = eyes[XrCameraRig.XrEye.LEFT]?.copyOf()
        first == FrameLoopResult.RENDERED && second == FrameLoopResult.RENDERED &&
            firstLeft?.let { approxVec(it, doubleArrayOf(128.0, 128.032, 31.6), 1e-4) } == true &&
            secondLeft?.let { approxVec(it, doubleArrayOf(-0.032, 1.6, 0.0), 1e-9) } == true &&
            loop.lastRigPlacement == null
    }
    check("frame loop keeps the panel quad layer in LOCAL space while the camera is placed") {
        val source = FakeQuadSource(next = 3)
        val panel = VrPanelController(VrPanelGeometry.DEFAULT, source)
        panel.show()
        val (loop, bridge, _) = rigLoop(panel = panel, placement = { RigPlacement(rigAvatar, 0f) })
        val result = loop.runOnce()
        val quad = bridge.lastEndQuad
        result == FrameLoopResult.RENDERED && quad != null &&
            approxVec(quad.position, doubleArrayOf(0.0, 1.6, -1.2), 1e-6) &&
            quad.imageIndex == 3
    }
    check("frame loop places the capture indicator dots with the camera") {
        // The sampler needs a valid gaze, or the eye dot is
        // never live and the plan is empty (the first verify
        // run wired goodSampleFacts() with gazeValid false).
        val sampler = feedSampler(goodSampleFacts(gazeValid = true))
        val (loop, _, _) = rigLoop(
            capture = sampler, placement = { RigPlacement(rigAvatar, 0f) },
        )
        val result = loop.runOnce()
        val dot = loop.lastCaptureIndicator?.dots?.singleOrNull()
        result == FrameLoopResult.RENDERED && dot != null &&
            dot.kind == CaptureIndicatorKind.EYE &&
            rigPlacementVec(dot.center, 128.9f, 127.7f, 31.38f)
    }

    // --- 77. M6 object touch in-world (docs/M6-OBJECT-TOUCH.md,
    // step 23): the controllers' aim rays, placed into region
    // space, against the snapshot's objects (ray–OBB) — the
    // pick, the face numbers, the UV / st, the laser and the
    // region ray. The trigger state machine that used to be
    // checked here moved to section 78 (step 24, grab-and-hold
    // / drag): a tap is a short hold now, not a separate
    // message. Face numbers are the SL box order
    // (wiki.secondlife.com/wiki/Face): +Z → 0, -Y → 1,
    // +X → 2, +Y → 3, -X → 4, -Z → 5.
    fun touchBox(
        localId: Long,
        x: Float, y: Float, z: Float,
        scale: Vec3 = Vec3(1f, 1f, 1f),
        rotation: Quat = Quat.IDENTITY,
        pcode: Int = PCode.PRIM,
        attachmentPoint: Int = 0,
        textures: TextureEntry? = null,
        fullId: UUID? = null,
    ) = SimObject(
        localId = localId, fullId = fullId, position = Vec3(x, y, z), rotation = rotation,
        scale = scale, pcode = pcode, attachmentPoint = attachmentPoint,
        textures = textures,
    )
    fun touchHitVec(a: Vec3, x: Float, y: Float, z: Float, eps: Float = 1e-4f): Boolean =
        kotlin.math.abs(a.x - x) <= eps &&
            kotlin.math.abs(a.y - y) <= eps &&
            kotlin.math.abs(a.z - z) <= eps
    val touchOrigin = Vec3(128.3f, 127.7f, 31.2f)
    val touchDir = Vec3(1f, 0f, 0f)
    val touchBox1 = touchBox(4242L, 130f, 127.7f, 31.2f)
    check("object touch hits the -X face of a box straight ahead") {
        val hit = rayObjectHit(touchOrigin, touchDir, touchBox1)
        hit != null && hit.localId == 4242L && hit.faceIndex == 4 &&
            kotlin.math.abs(hit.distanceM - 1.2f) < 1e-4f &&
            touchHitVec(hit.point, 129.5f, 127.7f, 31.2f) &&
            touchHitVec(hit.objectLocalPoint, -0.5f, 0f, 0f) &&
            touchHitVec(hit.uv, 0.5f, 0.5f, 0f) &&
            hit.st == hit.uv // no TextureEntry: identity TE
    }
    check("object touch hits the top face and names face 0") {
        val hit = rayObjectHit(
            Vec3(130f, 127.7f, 33f), Vec3(0f, 0f, -1f), touchBox1,
        )
        hit != null && hit.localId == 4242L && hit.faceIndex == 0 &&
            kotlin.math.abs(hit.distanceM - 1.3f) < 1e-4f &&
            touchHitVec(hit.point, 130f, 127.7f, 31.7f) &&
            touchHitVec(hit.uv, 0.5f, 0.5f, 0f)
    }
    check("object touch face numbers follow the wiki box order") {
        boxFaceIndexForAxis(2, 1) == 0 && // top (+z)
            boxFaceIndexForAxis(1, -1) == 1 && // -y
            boxFaceIndexForAxis(0, 1) == 2 && // +x
            boxFaceIndexForAxis(1, 1) == 3 && // +y
            boxFaceIndexForAxis(0, -1) == 4 && // -x
            boxFaceIndexForAxis(2, -1) == 5 // bottom (-z)
    }
    check("object touch misses past the box and past 32 m") {
        val beside = rayObjectHit(
            Vec3(128.3f, 130f, 31.2f), touchDir, touchBox1,
        )
        val far = rayObjectHit(
            touchOrigin, touchDir, touchBox(99L, 170f, 127.7f, 31.2f),
        )
        beside == null && far == null
    }
    check("object touch picks the nearer of two boxes") {
        val near = touchBox(11L, 129.5f, 127.7f, 31.2f, scale = Vec3(0.5f, 1f, 1f))
        val hit = pickObjectTouch(touchOrigin, touchDir, listOf(touchBox1, near))
        hit != null && hit.localId == 11L &&
            kotlin.math.abs(hit.distanceM - 0.95f) < 1e-4f
    }
    check("object touch skips avatars, attachments, and zero-scale prims") {
        val avatar = touchBox(1L, 129f, 127.7f, 31.2f, pcode = PCode.AVATAR)
        val hud = touchBox(2L, 129.2f, 127.7f, 31.2f, attachmentPoint = 31)
        val flat = touchBox(3L, 129.4f, 127.7f, 31.2f, scale = Vec3(0f, 1f, 1f))
        val hit = pickObjectTouch(
            touchOrigin, touchDir, listOf(avatar, hud, flat, touchBox1),
        )
        !isObjectTouchCandidate(avatar) && !isObjectTouchCandidate(hud) &&
            isObjectTouchCandidate(touchBox1) &&
            hit != null && hit.localId == 4242L
    }
    check("object touch applies the face's TE transform to st") {
        val plain = FaceAppearance(
            java.util.UUID(0, 0), floatArrayOf(1f, 1f, 1f, 1f),
            repeatU = 2f, repeatV = 0.5f, glow = 0f,
            offsetU = 0.1f, offsetV = 0.2f, rotation = 0f,
        )
        val turned = plain.copy(rotation = (Math.PI / 2).toFloat())
        val uv = Vec3(0.5f, 0.5f, 0f)
        val stPlain = applyTextureTransform(uv, plain)
        val stTurned = applyTextureTransform(uv, turned)
        touchHitVec(stPlain, 1.1f, 0.45f, 0f) &&
            touchHitVec(stTurned, -0.15f, 1.2f, 0f) &&
            applyTextureTransform(uv, null) == uv
    }
    check("object touch inside a box hits the exit face") {
        val hit = rayObjectHit(
            Vec3(130f, 127.7f, 31.2f), Vec3(1f, 0f, 0f), touchBox1,
        )
        hit != null && hit.faceIndex == 2 &&
            kotlin.math.abs(hit.distanceM - 0.5f) < 1e-4f &&
            touchHitVec(hit.point, 130.5f, 127.7f, 31.2f)
    }
    check("object touch refuses a malformed ray instead of guessing") {
        rayObjectHit(Vec3(Float.NaN, 127.7f, 31.2f), touchDir, touchBox1) == null &&
            rayObjectHit(touchOrigin, Vec3(0f, 0f, 0f), touchBox1) == null &&
            rayObjectHit(touchOrigin, Vec3(Float.NaN, 0f, 0f), touchBox1) == null
    }
    check("object touch laser ends at the hit, else at max length") {
        val hit = objectTouchLaser(
            Vec3(0.3f, 1.2f, -0.3f), Vec3(0f, 0f, -1f), 1.2f,
        )
        val free = objectTouchLaser(
            Vec3(0.3f, 1.2f, -0.3f), Vec3(0f, 0f, -1f), null,
        )
        hit != null && touchHitVec(hit.end, 0.3f, 1.2f, -1.5f) &&
            touchHitVec(hit.start, 0.3f, 1.2f, -0.3f) &&
            free != null && touchHitVec(free.end, 0.3f, 1.2f, -3.3f) &&
            objectTouchLaser(Vec3(0.3f, 1.2f, -0.3f), Vec3(0f, 0f, 0f), 1.2f) == null
    }
    check("region touch ray places a LOCAL aim into region space") {
        val ray = regionTouchRay(
            XrSamplePose(
                doubleArrayOf(0.3, 1.2, -0.3),
                doubleArrayOf(0.0, 0.0, 0.0, 1.0), true,
            ),
            RigPlacement(rigAvatar, 0f),
        )
        ray.valid && touchHitVec(ray.origin, 128.3f, 127.7f, 31.2f) &&
            touchHitVec(ray.direction, 1f, 0f, 0f) &&
            !regionTouchRay(XrSamplePose.INVALID, RigPlacement(rigAvatar, 0f)).valid
    }
    // --- 78. M6 grab-and-hold / drag in-world (docs/M6-OBJECT-DRAG.md,
    // step 24): the press edge grabs and holds, the release
    // degrabs, and the moves in between ride ObjectGrabUpdate
    // (Low 118) — a tap is a short hold, not a separate message.
    // The grab plane is fixed at grab time (through the grab
    // point, normal the aim ray's direction then); each frame
    // the held hand's ray ∩ that plane is the new grab position.
    val dragBoxId = UUID.fromString("55555555-5555-5555-5555-555555555555")
    val dragBox = touchBox(4242L, 130f, 127.7f, 31.2f, fullId = dragBoxId)
    fun touchLoopFacts() = goodSampleFacts(
        rightTrigger = 1.0f,
        rightAimPosition = doubleArrayOf(0.3, 1.2, -0.3),
        rightAimOrientation = doubleArrayOf(0.0, 0.0, 0.0, 1.0),
    )
    check("object drag grabs on the press edge while hovering and holds") {
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(touchOrigin, touchDir, true)
        val state = drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_000_000L)
        val grab = state.lastEvent as? ObjectDragEvent.Grabbed
        state.held && state.heldHit?.localId == 4242L &&
            state.hand == PanelPointerHand.RIGHT && state.grabs == 1 &&
            state.events == 1 && grab != null &&
            grab.hand == PanelPointerHand.RIGHT &&
            grab.objectId == dragBoxId &&
            touchHitVec(grab.grabOffsetInitial, -0.5f, 0f, 0f)
    }
    check("object drag sends an update when the hand moves along the plane, none without movement") {
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(touchOrigin, touchDir, true)
        // Times are nanoseconds (the frame's predicted display
        // time): the grab at 1 s, the move 32 ms later, so the
        // update's timeSinceLastMs is 32.
        drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_000_000_000L)
        val still = drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_016_000_000L)
        // The hand slides +Y by 0.1: the ray ∩ the grab plane
        // (through (129.5, 127.7, 31.2), normal +X) moves with it.
        val moved = drag.step(
            ObjectTouchRay(Vec3(128.3f, 127.8f, 31.2f), touchDir, true),
            ObjectTouchRay(Vec3(128.3f, 127.8f, 31.2f), touchDir, true),
            0f, 1.0f, listOf(dragBox), 1_032_000_000L,
        )
        val update = moved.lastEvent as? ObjectDragEvent.Moved
        // A 5 mm nudge is under the 1 cm threshold: no update.
        val nudged = drag.step(
            ObjectTouchRay(Vec3(128.3f, 127.805f, 31.2f), touchDir, true),
            ObjectTouchRay(Vec3(128.3f, 127.805f, 31.2f), touchDir, true),
            0f, 1.0f, listOf(dragBox), 1_048_000_000L,
        )
        still.events == 1 && still.updates == 0 &&
            moved.updates == 1 && moved.events == 2 && update != null &&
            touchHitVec(update.grabPosition, 129.5f, 127.8f, 31.2f) &&
            update.timeSinceLastMs == 32L &&
            touchHitVec(update.grabOffsetInitial, -0.5f, 0f, 0f) &&
            nudged.events == 2 && nudged.updates == 1
    }
    check("object drag releases on trigger fall; a hold with no updates is a tap") {
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(touchOrigin, touchDir, true)
        drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_000_000L)
        val held = drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_001_000L)
        val released = drag.step(ray, ray, 0f, 0.0f, listOf(dragBox), 1_002_000L)
        val release = released.lastEvent as? ObjectDragEvent.Released
        val repressed = drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_003_000L)
        held.held && held.events == 1 && !released.held &&
            released.releases == 1 && released.events == 2 && release != null &&
            release.updatesSent == 0 && release.hit.localId == 4242L &&
            repressed.grabs == 2
    }
    check("object drag fires nothing for a press that starts off-object") {
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(touchOrigin, touchDir, true)
        val pressedOff = drag.step(ray, ray, 0f, 1.0f, emptyList(), 1_000_000L)
        val heldOn = drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_000_001L)
        val released = drag.step(ray, ray, 0f, 0.0f, listOf(dragBox), 1_000_002L)
        val fresh = drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_000_003L)
        pressedOff.events == 0 && heldOn.events == 0 &&
            released.events == 0 && fresh.grabs == 1
    }
    check("object drag idle releases a held grab and tracks the edge across the gap") {
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(touchOrigin, touchDir, true)
        drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_000_000L)
        val release = drag.idle(0f, 1.0f, 1_001_000L)
        val held = drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_002_000L)
        drag.idle(0f, 0.0f, 1_003_000L)
        val fresh = drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_004_000L)
        release != null && release.updatesSent == 0 && drag.releases == 1 &&
            held.events == 2 && held.grabs == 1 && fresh.grabs == 2
    }
    check("object drag holds when the ray runs parallel to the plane") {
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(touchOrigin, touchDir, true)
        drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_000_000L)
        // The aim swings to +Y: parallel to the grab plane
        // (normal +X), so no intersection and no update.
        val parallel = drag.step(
            ObjectTouchRay(touchOrigin, Vec3(0f, 1f, 0f), true),
            ObjectTouchRay(touchOrigin, Vec3(0f, 1f, 0f), true),
            0f, 1.0f, listOf(dragBox), 1_001_000L,
        )
        parallel.held && parallel.events == 1 && parallel.updates == 0 &&
            parallel.dragDistanceM != null &&
            kotlin.math.abs((parallel.dragDistanceM ?: 0f) - 1.2f) < 1e-4f
    }
    check("object drag sends no update when the object has no full id") {
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(touchOrigin, touchDir, true)
        val grabbed = drag.step(ray, ray, 0f, 1.0f, listOf(touchBox1), 1_000_000L)
        val moved = drag.step(
            ObjectTouchRay(Vec3(128.3f, 127.8f, 31.2f), touchDir, true),
            ObjectTouchRay(Vec3(128.3f, 127.8f, 31.2f), touchDir, true),
            0f, 1.0f, listOf(touchBox1), 1_001_000L,
        )
        val grab = grabbed.lastEvent as? ObjectDragEvent.Grabbed
        grab?.objectId == null && moved.events == 1 && moved.updates == 0 && moved.held
    }
    check("rayPlaneHit intersects, refuses a parallel ray and a plane behind the origin") {
        val hit = rayPlaneHit(
            Vec3(128.3f, 127.7f, 31.2f), Vec3(1f, 0f, 0f),
            Vec3(129.5f, 127.7f, 31.2f), Vec3(1f, 0f, 0f),
        )
        val parallel = rayPlaneHit(
            Vec3(128.3f, 127.7f, 31.2f), Vec3(0f, 1f, 0f),
            Vec3(129.5f, 127.7f, 31.2f), Vec3(1f, 0f, 0f),
        )
        val behind = rayPlaneHit(
            Vec3(128.3f, 127.7f, 31.2f), Vec3(-1f, 0f, 0f),
            Vec3(129.5f, 127.7f, 31.2f), Vec3(1f, 0f, 0f),
        )
        hit != null && touchHitVec(hit, 129.5f, 127.7f, 31.2f) &&
            parallel == null && behind == null
    }
    check("Messages objectGrabUpdate carries the full id, offsets, time and surface") {
        val out = Messages.objectGrabUpdate(
            UUID.fromString("11111111-1111-1111-1111-111111111111"),
            UUID.fromString("22222222-2222-2222-2222-222222222222"),
            dragBoxId,
            Vec3(-0.5f, 0f, 0f), Vec3(129.5f, 127.8f, 31.2f), 42L,
            4, Vec3(-0.5f, 0f, 0f), Vec3(0.5f, 0.5f, 0f), Vec3(0.5f, 0.5f, 0f),
        )
        val r = WireReader(out.body)
        out.id == Msg.ObjectGrabUpdate && out.reliable &&
            r.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r.uuid() == dragBoxId &&
            r.vec3().contentEquals(floatArrayOf(-0.5f, 0f, 0f)) &&
            r.vec3().contentEquals(floatArrayOf(129.5f, 127.8f, 31.2f)) &&
            r.u32() == 42L && r.u8() == 1 && r.s32() == 4 &&
            r.vec3().contentEquals(floatArrayOf(-0.5f, 0f, 0f)) &&
            r.vec3().contentEquals(floatArrayOf(0.5f, 0.5f, 0f)) &&
            r.vec3().contentEquals(floatArrayOf(0.5f, 0.5f, 0f)) &&
            r.vec3().contentEquals(floatArrayOf(0f, 0f, 0f)) &&
            r.vec3().contentEquals(floatArrayOf(0f, 0f, 0f)) &&
            r.remaining == 0
    }
    check("Messages objectGrab carries the real offset for a drag grab, zero by default") {
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        val session = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val drag = Messages.objectGrab(
            agent, session, 4242L, 4, Vec3(-0.5f, 0f, 0f),
            Vec3(0.5f, 0.5f, 0f), Vec3(0.5f, 0.5f, 0f),
            grabOffset = Vec3(-0.5f, 0f, 0f),
        )
        val touch = Messages.objectGrab(
            agent, session, 4242L, 4, Vec3(-0.5f, 0f, 0f),
            Vec3(0.5f, 0.5f, 0f), Vec3(0.5f, 0.5f, 0f),
        )
        val rd = WireReader(drag.body)
        val rt = WireReader(touch.body)
        rd.uuid(); rd.uuid(); rd.u32()
        rt.uuid(); rt.uuid(); rt.u32()
        drag.id == Msg.ObjectGrab &&
            rd.vec3().contentEquals(floatArrayOf(-0.5f, 0f, 0f)) &&
            rt.vec3().contentEquals(floatArrayOf(0f, 0f, 0f))
    }
    check("region connect sends ObjectGrab with the real offset on a grab, nothing when not connected") {
        val hit = ObjectTouchHit(
            localId = 4242L, faceIndex = 4, distanceM = 1.2f,
            point = Vec3(129.5f, 127.7f, 31.2f),
            objectLocalPoint = Vec3(-0.5f, 0f, 0f),
            uv = Vec3(0.5f, 0.5f, 0f), st = Vec3(0.5f, 0.5f, 0f),
        )
        val grabEvent = ObjectDragEvent.Grabbed(
            hit, PanelPointerHand.RIGHT, dragBoxId, Vec3(-0.5f, 0f, 0f), 1_000_000L,
        )
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val before = rc.grabObject(grabEvent)
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.grabObject(grabEvent)
        val grab = created[0].sent.firstOrNull { it.id == Msg.ObjectGrab }
        val degrab = created[0].sent.firstOrNull { it.id == Msg.ObjectDeGrab }
        val r = grab?.let { WireReader(it.body) }
        // The grab body: agentData (agent, session), u32 local
        // id, vec3 grab offset, u8 count, s32 face, vec3
        // position, vec3 uv, vec3 st, vec3 normal, vec3 binormal.
        val grabOk = r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.u32() == 4242L &&
            r?.vec3()?.contentEquals(floatArrayOf(-0.5f, 0f, 0f)) == true &&
            r?.u8() == 1 && r?.s32() == 4 &&
            r?.vec3()?.contentEquals(floatArrayOf(-0.5f, 0f, 0f)) == true &&
            r?.vec3()?.contentEquals(floatArrayOf(0.5f, 0.5f, 0f)) == true &&
            r?.vec3()?.contentEquals(floatArrayOf(0.5f, 0.5f, 0f)) == true
        // The hold sends no degrab: the grab stands until the release.
        val ok = !before && result is RegionConnectResult.Connected && sent &&
            grab?.reliable == true && degrab == null && grabOk
        rc.disconnect(); scope.cancel()
        ok
    }
    check("region connect sends ObjectGrabUpdate on a move, skipped without a full id") {
        val hit = ObjectTouchHit(
            localId = 4242L, faceIndex = 4, distanceM = 1.2f,
            point = Vec3(129.5f, 127.7f, 31.2f),
            objectLocalPoint = Vec3(-0.5f, 0f, 0f),
            uv = Vec3(0.5f, 0.5f, 0f), st = Vec3(0.5f, 0.5f, 0f),
        )
        val movedEvent = ObjectDragEvent.Moved(
            hit, PanelPointerHand.RIGHT, dragBoxId, Vec3(-0.5f, 0f, 0f),
            Vec3(129.5f, 127.8f, 31.2f), 32L, false, 1_032_000L,
        )
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val before = rc.updateGrabbedObject(movedEvent)
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.updateGrabbedObject(movedEvent)
        val noId = rc.updateGrabbedObject(movedEvent.copy(objectId = null))
        val update = created[0].sent.firstOrNull { it.id == Msg.ObjectGrabUpdate }
        val r = update?.let { WireReader(it.body) }
        val updateOk = r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.uuid() == dragBoxId &&
            r?.vec3()?.contentEquals(floatArrayOf(-0.5f, 0f, 0f)) == true &&
            r?.vec3()?.contentEquals(floatArrayOf(129.5f, 127.8f, 31.2f)) == true &&
            r?.u32() == 32L && r?.u8() == 1 && r?.s32() == 4 &&
            r?.vec3()?.contentEquals(floatArrayOf(-0.5f, 0f, 0f)) == true
        val ok = !before && result is RegionConnectResult.Connected && sent && !noId &&
            update?.reliable == true && updateOk &&
            created[0].sent.count { it.id == Msg.ObjectGrabUpdate } == 1
        rc.disconnect(); scope.cancel()
        ok
    }
    check("region connect sends ObjectDeGrab on a release, nothing when not connected") {
        val hit = ObjectTouchHit(
            localId = 4242L, faceIndex = 4, distanceM = 1.2f,
            point = Vec3(129.5f, 127.7f, 31.2f),
            objectLocalPoint = Vec3(-0.5f, 0f, 0f),
            uv = Vec3(0.5f, 0.5f, 0f), st = Vec3(0.5f, 0.5f, 0f),
        )
        val releasedEvent = ObjectDragEvent.Released(hit, PanelPointerHand.RIGHT, 3, 1_100_000L)
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val before = rc.releaseGrabbedObject(releasedEvent)
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.releaseGrabbedObject(releasedEvent)
        val degrab = created[0].sent.firstOrNull { it.id == Msg.ObjectDeGrab }
        val r = degrab?.let { WireReader(it.body) }
        val degrabOk = r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.u32() == 4242L && r?.u8() == 1 && r?.s32() == 4 &&
            r?.vec3()?.contentEquals(floatArrayOf(-0.5f, 0f, 0f)) == true &&
            r?.vec3()?.contentEquals(floatArrayOf(0.5f, 0.5f, 0f)) == true &&
            r?.vec3()?.contentEquals(floatArrayOf(0.5f, 0.5f, 0f)) == true
        val ok = !before && result is RegionConnectResult.Connected && sent &&
            degrab?.reliable == true && degrabOk
        rc.disconnect(); scope.cancel()
        ok
    }
    check("frame loop steps object drag when no panel is up and delivers the grab once") {
        val delivered = mutableListOf<ObjectDragEvent>()
        val snapshot = WorldSnapshot(listOf(touchBox1), null, 1L)
        val sampler = feedSampler(touchLoopFacts())
        val (loop, _, _) = rigLoop(
            capture = sampler, placement = { RigPlacement(rigAvatar, 0f) },
            snapshot = { snapshot },
            onObjectDrag = { delivered += it },
        )
        val first = loop.runOnce()
        val state = loop.lastObjectDrag
        val laser = loop.lastObjectTouchLaser
        val second = loop.runOnce()
        first == FrameLoopResult.RENDERED && second == FrameLoopResult.RENDERED &&
            state != null && state.hovering && state.held &&
            state.hand == PanelPointerHand.RIGHT &&
            state.hit?.localId == 4242L &&
            kotlin.math.abs((state.hit?.distanceM ?: 0f) - 1.2f) < 1e-4f &&
            state.grabs == 1 && loop.objectDragEventsDelivered == 1 &&
            delivered.size == 1 && delivered[0] is ObjectDragEvent.Grabbed &&
            laser != null &&
            touchHitVec(laser.start, 0.3f, 1.2f, -0.3f) &&
            touchHitVec(laser.end, 0.3f, 1.2f, -1.5f)
    }
    check("frame loop delivers the drag release when the trigger falls") {
        val delivered = mutableListOf<ObjectDragEvent>()
        val pressed = touchLoopFacts()
        val bridge = FakeSampleBridge(sampleFacts = pressed)
        val native = NativeXrSample(bridge)
        native.create()
        val sampler = CaptureSampler(native)
        val snapshot = WorldSnapshot(listOf(touchBox1), null, 1L)
        val (loop, _, _) = rigLoop(
            capture = sampler, placement = { RigPlacement(rigAvatar, 0f) },
            snapshot = { snapshot },
            onObjectDrag = { delivered += it },
        )
        val first = loop.runOnce()
        bridge.sampleFacts = pressed.copy(
            rightController = pressed.rightController.copy(trigger = 0.0f),
        )
        val second = loop.runOnce()
        val state = loop.lastObjectDrag
        first == FrameLoopResult.RENDERED && second == FrameLoopResult.RENDERED &&
            delivered.size == 2 &&
            delivered[0] is ObjectDragEvent.Grabbed &&
            (delivered[1] as? ObjectDragEvent.Released)?.updatesSent == 0 &&
            state != null && !state.held && state.releases == 1 &&
            loop.objectDragEventsDelivered == 2
    }
    check("frame loop draws the touch laser to max length with no hit") {
        // The same aim, but the trigger released and no world.
        val facts = touchLoopFacts()
        val sampler = feedSampler(
            facts.copy(rightController = facts.rightController.copy(trigger = 0.5f)),
        )
        val (loop, _, _) = rigLoop(
            capture = sampler, placement = { RigPlacement(rigAvatar, 0f) },
            snapshot = { WorldSnapshot(emptyList(), null, 1L) },
        )
        val result = loop.runOnce()
        val state = loop.lastObjectDrag
        val laser = loop.lastObjectTouchLaser
        result == FrameLoopResult.RENDERED && state != null && !state.hovering &&
            state.grabs == 0 && laser != null &&
            touchHitVec(laser.end, 0.3f, 1.2f, -3.3f)
    }
    check("frame loop idles object drag while a panel is up") {
        val native = NativeXrSample(FakeSampleBridge(sampleFacts = touchLoopFacts()))
        native.create()
        val sampler = CaptureSampler(
            native, panelGeometry = VrPanelGeometry.DEFAULT, panelActive = { true },
        )
        val source = FakeQuadSource(next = 3)
        val panel = VrPanelController(VrPanelGeometry.DEFAULT, source)
        panel.show()
        val delivered = mutableListOf<ObjectDragEvent>()
        val (loop, _, _) = rigLoop(
            panel = panel, capture = sampler,
            placement = { RigPlacement(rigAvatar, 0f) },
            snapshot = { WorldSnapshot(listOf(touchBox1), null, 1L) },
            onObjectDrag = { delivered += it },
        )
        val result = loop.runOnce()
        result == FrameLoopResult.RENDERED &&
            loop.lastObjectDrag == null && loop.lastObjectTouchLaser == null &&
            loop.objectDragEventsDelivered == 0 && delivered.isEmpty()
    }
    check("frame loop releases a held grab when a panel opens") {
        var panelUp = false
        val bridge = FakeSampleBridge(sampleFacts = touchLoopFacts())
        val native = NativeXrSample(bridge)
        native.create()
        val sampler = CaptureSampler(
            native, panelGeometry = VrPanelGeometry.DEFAULT, panelActive = { panelUp },
        )
        val delivered = mutableListOf<ObjectDragEvent>()
        val (loop, _, _) = rigLoop(
            capture = sampler, placement = { RigPlacement(rigAvatar, 0f) },
            snapshot = { WorldSnapshot(listOf(touchBox1), null, 1L) },
            onObjectDrag = { delivered += it },
        )
        val first = loop.runOnce()
        panelUp = true
        val second = loop.runOnce()
        first == FrameLoopResult.RENDERED && second == FrameLoopResult.RENDERED &&
            delivered.size == 2 &&
            delivered[0] is ObjectDragEvent.Grabbed &&
            delivered[1] is ObjectDragEvent.Released &&
            loop.lastObjectDrag == null && loop.lastObjectTouchLaser == null &&
            loop.objectDragEventsDelivered == 2
    }

    // --- 79. M6 touch highlight on the struck object
    // (docs/M6-OBJECT-HIGHLIGHT.md, step 25): the struck
    // object's oriented bounding box — the same box the pick
    // uses — drawn as its twelve edges, thin boxes sharing the
    // unit cube in the laser's teal, expanded by a margin so
    // the edges sit just outside the faces. The plan is
    // recomputed from the snapshot each frame, so it follows a
    // dragged object as the sim moves it; a held object that
    // leaves the snapshot loses its outline.
    check("object highlight outlines a hovered box with twelve edges") {
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(touchOrigin, touchDir, true)
        val state = drag.step(ray, ray, 0f, 0f, listOf(touchBox1), 1_000_000L)
        val plan = planObjectHighlight(state, listOf(touchBox1))
        // The unit box expanded by the margin: half 0.515, so
        // each edge is 1.03 long and 10 mm thick; the four
        // X-edges sit at the four (y, z) corners, and so on.
        val xEdges = plan?.edges?.filter {
            val d = it.rotation.rotate(Vec3(1f, 0f, 0f))
            kotlin.math.abs(d.x) > 0.999f
        } ?: emptyList()
        val yEdges = plan?.edges?.filter {
            val d = it.rotation.rotate(Vec3(1f, 0f, 0f))
            kotlin.math.abs(d.y) > 0.999f
        } ?: emptyList()
        val zEdges = plan?.edges?.filter {
            val d = it.rotation.rotate(Vec3(1f, 0f, 0f))
            kotlin.math.abs(d.z) > 0.999f
        } ?: emptyList()
        val xCorner = xEdges.any {
            touchHitVec(it.center, 130f, 127.7f + 0.515f, 31.2f + 0.515f)
        }
        plan != null && plan.localId == 4242L && !plan.held &&
            plan.edges.size == 12 && xEdges.size == 4 &&
            yEdges.size == 4 && zEdges.size == 4 &&
            xEdges.all {
                kotlin.math.abs(it.scale.x - 1.03f) < 1e-4f &&
                    kotlin.math.abs(it.scale.y - OBJECT_HIGHLIGHT_THICKNESS_M) < 1e-6f &&
                    kotlin.math.abs(it.scale.z - OBJECT_HIGHLIGHT_THICKNESS_M) < 1e-6f
            } && xCorner
    }
    check("object highlight edges carry the box's own lengths on each axis") {
        val box = touchBox(
            5151L, 130f, 127.7f, 31.2f,
            scale = Vec3(2f, 1f, 0.5f),
        )
        val edges = highlightEdgesFor(box)
        val xLen = edges?.filter {
            kotlin.math.abs(it.rotation.rotate(Vec3(1f, 0f, 0f)).x) > 0.999f
        }?.map { it.scale.x } ?: emptyList()
        val yLen = edges?.filter {
            kotlin.math.abs(it.rotation.rotate(Vec3(1f, 0f, 0f)).y) > 0.999f
        }?.map { it.scale.x } ?: emptyList()
        val zLen = edges?.filter {
            kotlin.math.abs(it.rotation.rotate(Vec3(1f, 0f, 0f)).z) > 0.999f
        }?.map { it.scale.x } ?: emptyList()
        edges?.size == 12 && xLen.size == 4 && yLen.size == 4 && zLen.size == 4 &&
            xLen.all { kotlin.math.abs(it - 2.03f) < 1e-4f } &&
            yLen.all { kotlin.math.abs(it - 1.03f) < 1e-4f } &&
            zLen.all { kotlin.math.abs(it - 0.53f) < 1e-4f }
    }
    check("object highlight edges rotate with a turned box") {
        val turned = touchBox(
            4242L, 130f, 127.7f, 31.2f,
            rotation = Quat.aroundZ((Math.PI / 2).toFloat()),
        )
        val edges = highlightEdgesFor(turned)
        // The box's X axis points along region +Y now: all four
        // X-edges run along +Y, and the (+half, +half) corner
        // sits at local (0, +half, +half) carried through the
        // same rotation — (-half, 0, +half) in region space.
        val xEdges = edges?.filter {
            val d = it.rotation.rotate(Vec3(1f, 0f, 0f))
            kotlin.math.abs(d.y - 1f) < 1e-4f
        } ?: emptyList()
        edges?.size == 12 && xEdges.size == 4 &&
            xEdges.any {
                touchHitVec(it.center, 130f - 0.515f, 127.7f, 31.2f + 0.515f)
            }
    }
    check("object highlight follows a held object and reports held") {
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(touchOrigin, touchDir, true)
        val state = drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_000_000L)
        // The sim moved the box a metre along +X under the hand:
        // the plan is recomputed from the snapshot, so the
        // outline moved with it.
        val moved = touchBox(4242L, 131f, 127.7f, 31.2f, fullId = dragBoxId)
        val plan = planObjectHighlight(state, listOf(moved))
        val xEdges = plan?.edges?.filter {
            kotlin.math.abs(it.rotation.rotate(Vec3(1f, 0f, 0f)).x) > 0.999f
        } ?: emptyList()
        state.held && plan != null && plan.held && plan.localId == 4242L &&
            plan.edges.size == 12 &&
            xEdges.all { kotlin.math.abs(it.center.x - 131f) < 1e-4f }
    }
    check("object highlight is null with no hover, a missing object, or a held object gone") {
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(touchOrigin, touchDir, true)
        val idleState = drag.step(ray, ray, 0f, 0f, emptyList(), 1_000_000L)
        val hoverState = drag.step(ray, ray, 0f, 0f, listOf(touchBox1), 1_001_000L)
        val heldDrag = ObjectDrag()
        val heldState = heldDrag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_000_000L)
        planObjectHighlight(idleState, listOf(touchBox1)) == null &&
            planObjectHighlight(hoverState, emptyList()) == null &&
            planObjectHighlight(heldState, emptyList()) == null &&
            heldState.held
    }
    check("object highlight refuses a zero-scale or non-finite object") {
        val flat = touchBox(3L, 129.4f, 127.7f, 31.2f, scale = Vec3(0f, 1f, 1f))
        val nanBox = touchBox(4L, Float.NaN, 127.7f, 31.2f)
        highlightEdgesFor(flat) == null && highlightEdgesFor(nanBox) == null &&
            highlightEdgesFor(touchBox1)?.size == 12
    }
    check("frame loop mirrors the touch highlight while hovering and holding") {
        val snapshot = WorldSnapshot(listOf(touchBox1), null, 1L)
        val sampler = feedSampler(touchLoopFacts())
        val (loop, _, _) = rigLoop(
            capture = sampler, placement = { RigPlacement(rigAvatar, 0f) },
            snapshot = { snapshot },
        )
        val result = loop.runOnce()
        val plan = loop.lastObjectHighlight
        result == FrameLoopResult.RENDERED && plan != null &&
            plan.localId == 4242L && plan.held && plan.edges.size == 12
    }
    check("frame loop clears the touch highlight with no hit and while a panel is up") {
        val emptySampler = feedSampler(touchLoopFacts())
        val (emptyLoop, _, _) = rigLoop(
            capture = emptySampler, placement = { RigPlacement(rigAvatar, 0f) },
            snapshot = { WorldSnapshot(emptyList(), null, 1L) },
        )
        val emptyResult = emptyLoop.runOnce()
        val native = NativeXrSample(FakeSampleBridge(sampleFacts = touchLoopFacts()))
        native.create()
        val sampler = CaptureSampler(
            native, panelGeometry = VrPanelGeometry.DEFAULT, panelActive = { true },
        )
        val source = FakeQuadSource(next = 3)
        val panel = VrPanelController(VrPanelGeometry.DEFAULT, source)
        panel.show()
        val (panelLoop, _, _) = rigLoop(
            panel = panel, capture = sampler,
            placement = { RigPlacement(rigAvatar, 0f) },
            snapshot = { WorldSnapshot(listOf(touchBox1), null, 1L) },
        )
        val panelResult = panelLoop.runOnce()
        emptyResult == FrameLoopResult.RENDERED &&
            emptyLoop.lastObjectHighlight == null &&
            panelResult == FrameLoopResult.RENDERED &&
            panelLoop.lastObjectHighlight == null &&
            panelLoop.lastObjectDrag == null
    }

    // --- 80. M6 ground-plane modifier drag (docs/M6-GROUND-DRAG.md,
    // step 26): squeezing the held hand's grip swaps the drag
    // plane from the viewer-facing plane to the ground plane —
    // the horizontal plane through the grab point, normal region
    // +Z — so the object slides at its grab height. The switch
    // is live mid-hold and re-anchors silently, so the object
    // never teleports when the wearer squeezes; releasing the
    // grip returns to the viewer plane the same way. The grip
    // has the trigger's hysteresis (engage 0.75, release 0.25).
    // A downward ray is used for the ground-plane frames: a
    // level ray runs parallel to the ground plane and meets
    // nothing, which is itself a check.
    val downDir = Vec3(0.70710678f, 0f, -0.70710678f)
    fun downRay(y: Float) = ObjectTouchRay(Vec3(128.3f, y, 32.2f), downDir, true)
    check("object drag starts on the ground plane when the grip is squeezed at grab time, per hand") {
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(touchOrigin, touchDir, true)
        val squeezed = drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_000_000L, 0f, 1.0f)
        val otherHand = ObjectDrag()
        val other = otherHand.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_000_000L, 1.0f, 0f)
        squeezed.held && squeezed.groundPlane && squeezed.grabs == 1 &&
            other.held && !other.groundPlane
    }
    check("object drag switches to the ground plane on a squeeze and back on release, re-anchoring without an update") {
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(touchOrigin, touchDir, true)
        drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_000_000_000L)
        // Squeeze: the downward ray meets the ground plane at
        // (129.3, 127.7, 31.2) — the switch re-anchors, so no
        // update is emitted on this frame.
        val switched = drag.step(
            downRay(127.7f), downRay(127.7f), 0f, 1.0f,
            listOf(dragBox), 1_016_000_000L, 0f, 1.0f,
        )
        // Slide +Y 0.1 on the ground plane: the grab point
        // keeps z = 31.2, the grab height.
        val moved = drag.step(
            downRay(127.8f), downRay(127.8f), 0f, 1.0f,
            listOf(dragBox), 1_048_000_000L, 0f, 1.0f,
        )
        val update = moved.lastEvent as? ObjectDragEvent.Moved
        // Release the grip: back on the viewer-facing plane,
        // re-anchored at (129.5, 127.8, 31.0) — no update.
        val released = drag.step(
            downRay(127.8f), downRay(127.8f), 0f, 1.0f,
            listOf(dragBox), 1_064_000_000L, 0f, 0f,
        )
        // Slide +Y 0.1 on the viewer plane: the same hand move
        // now carries the object down to z = 31.0.
        val movedBack = drag.step(
            downRay(127.9f), downRay(127.9f), 0f, 1.0f,
            listOf(dragBox), 1_096_000_000L, 0f, 0f,
        )
        val back = movedBack.lastEvent as? ObjectDragEvent.Moved
        switched.held && switched.groundPlane && switched.events == 1 &&
            switched.updates == 0 &&
            kotlin.math.abs((switched.dragDistanceM ?: 0f) - 1.4142135f) < 1e-4f &&
            moved.updates == 1 && moved.events == 2 && update != null &&
            update.groundPlane && update.timeSinceLastMs == 32L &&
            touchHitVec(update.grabPosition, 129.3f, 127.8f, 31.2f) &&
            released.events == 2 && released.updates == 1 && !released.groundPlane &&
            movedBack.updates == 2 && movedBack.events == 3 && back != null &&
            !back.groundPlane && back.timeSinceLastMs == 32L &&
            touchHitVec(back.grabPosition, 129.5f, 127.9f, 31.0f)
    }
    check("object drag grip hysteresis: a half squeeze neither engages nor releases") {
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(touchOrigin, touchDir, true)
        val grabbed = drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_000_000L)
        val half = drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_001_000L, 0f, 0.5f)
        val squeezed = drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_002_000L, 0f, 1.0f)
        val halfHeld = drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_003_000L, 0f, 0.5f)
        val released = drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_004_000L, 0f, 0.25f)
        val open = drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_005_000L, 0f, 0f)
        !grabbed.groundPlane && !half.groundPlane && half.events == 1 &&
            squeezed.groundPlane && squeezed.updates == 0 &&
            halfHeld.groundPlane && halfHeld.updates == 0 &&
            !released.groundPlane && released.updates == 0 && !open.groundPlane
    }
    check("object drag holds with no update when the ray runs parallel to the ground plane") {
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(touchOrigin, touchDir, true)
        drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_000_000_000L, 0f, 1.0f)
        // The level ray is parallel to the ground plane: no
        // intersection, no update, the hold stands on the last
        // drag point (the hit, 1.2 m out).
        val parallel = drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_016_000_000L, 0f, 1.0f)
        // A downward ray meets the ground plane 0.2 m from the
        // grab point: the first ground update.
        val moved = drag.step(
            downRay(127.7f), downRay(127.7f), 0f, 1.0f,
            listOf(dragBox), 1_032_000_000L, 0f, 1.0f,
        )
        val update = moved.lastEvent as? ObjectDragEvent.Moved
        parallel.held && parallel.events == 1 && parallel.updates == 0 &&
            parallel.groundPlane &&
            kotlin.math.abs((parallel.dragDistanceM ?: 0f) - 1.2f) < 1e-4f &&
            moved.updates == 1 && moved.events == 2 && update != null &&
            update.groundPlane && update.timeSinceLastMs == 32L &&
            touchHitVec(update.grabPosition, 129.3f, 127.7f, 31.2f)
    }
    check("object drag re-anchors when the new plane becomes reachable after a parallel switch") {
        val drag = ObjectDrag()
        val ray = ObjectTouchRay(touchOrigin, touchDir, true)
        drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_000_000_000L)
        // Squeeze with the level ray: the switch fires but the
        // ray meets no ground plane, so the re-anchor waits.
        val switched = drag.step(ray, ray, 0f, 1.0f, listOf(dragBox), 1_016_000_000L, 0f, 1.0f)
        // The downward ray reaches the ground plane now: the
        // re-anchor lands silently, no update.
        val anchored = drag.step(
            downRay(127.7f), downRay(127.7f), 0f, 1.0f,
            listOf(dragBox), 1_032_000_000L, 0f, 1.0f,
        )
        // Slide +Y 0.1: the first real ground update.
        val moved = drag.step(
            downRay(127.8f), downRay(127.8f), 0f, 1.0f,
            listOf(dragBox), 1_048_000_000L, 0f, 1.0f,
        )
        val update = moved.lastEvent as? ObjectDragEvent.Moved
        switched.groundPlane && switched.events == 1 && switched.updates == 0 &&
            anchored.events == 1 && anchored.updates == 0 &&
            moved.updates == 1 && moved.events == 2 && update != null &&
            update.groundPlane && update.timeSinceLastMs == 16L &&
            touchHitVec(update.grabPosition, 129.3f, 127.8f, 31.2f)
    }
    check("frame loop mirrors the ground-plane drag when the grip is squeezed") {
        val snapshot = WorldSnapshot(listOf(touchBox1), null, 1L)
        val squeezed = feedSampler(
            goodSampleFacts(
                rightTrigger = 1.0f, rightGrip = 1.0f,
                rightAimPosition = doubleArrayOf(0.3, 1.2, -0.3),
                rightAimOrientation = doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            ),
        )
        val (squeezedLoop, _, _) = rigLoop(
            capture = squeezed, placement = { RigPlacement(rigAvatar, 0f) },
            snapshot = { snapshot },
        )
        val squeezedResult = squeezedLoop.runOnce()
        val open = feedSampler(
            goodSampleFacts(
                rightTrigger = 1.0f, rightGrip = 0f,
                rightAimPosition = doubleArrayOf(0.3, 1.2, -0.3),
                rightAimOrientation = doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            ),
        )
        val (openLoop, _, _) = rigLoop(
            capture = open, placement = { RigPlacement(rigAvatar, 0f) },
            snapshot = { snapshot },
        )
        val openResult = openLoop.runOnce()
        squeezedResult == FrameLoopResult.RENDERED &&
            squeezedLoop.lastObjectDrag?.held == true &&
            squeezedLoop.lastObjectDrag?.groundPlane == true &&
            openResult == FrameLoopResult.RENDERED &&
            openLoop.lastObjectDrag?.held == true &&
            openLoop.lastObjectDrag?.groundPlane == false
    }

    // --- 81. M6 radar panel, step 27 (docs/M6-RADAR.md): the
    // flat viewer's radar rebuilt for the VR panel — a
    // north-up plot of the nearby residents inside the presence
    // range, the wearer as a white dot at the centre, range
    // rings at half and full range, a tap-to-IM list beside it,
    // and the X button (left primary) toggling it open and
    // closed. Distances are horizontal: the plot is top-down,
    // so a resident's height never moves their dot.
    fun radarPresence(vararg objects: SimObject) =
        presenceFromSnapshot(presenceSnapshot(*objects), ownId, presenceHead)
    // The plot's pixel geometry at 1024×512, from the layout's
    // fractions — the same arithmetic the rasterizer uses, so
    // the checks assert the mapping, not the constants.
    fun radarPlotPx(width: Int = 1024, height: Int = 512): IntArray {
        val px = (RadarPanelLayout.plotArea.x * width).toInt()
        val py = (RadarPanelLayout.plotArea.y * height).toInt()
        val pw = (RadarPanelLayout.plotArea.w * width).toInt()
        val ph = (RadarPanelLayout.plotArea.h * height).toInt()
        val side = minOf(pw, ph)
        return intArrayOf(px, py, pw, ph, px + pw / 2, py + ph / 2, side / 2)
    }
    check("radar plot: an east resident plots right of centre, a north resident plots up") {
        val eastId = UUID.fromString("33333333-3333-3333-3333-333333333333")
        val northId = UUID.fromString("44444444-4444-4444-4444-444444444444")
        val presence = radarPresence(
            avatarObject(1L, eastId, 16f),
            avatarObject(2L, northId, 0f, 17.66f),
        )
        val plot = radarPlotFor(presence, presenceHead)
        val east = plot.dots.firstOrNull { it.agentId == eastId }
        val north = plot.dots.firstOrNull { it.agentId == northId }
        plot.totalInRange == 2 && plot.dots.size == 2 &&
            east != null && east.dxM == 16f && east.dyM == 0f &&
            kotlin.math.abs(east.distanceM - 16f) < 0.001f &&
            north != null && north.dxM == 0f &&
            kotlin.math.abs(north.dyM - 16f) < 0.001f &&
            kotlin.math.abs(north.distanceM - 16f) < 0.001f
    }
    check("radar plot: out-of-range residents drop, and height never moves a dot") {
        val nearId = UUID.fromString("33333333-3333-3333-3333-333333333333")
        val farId = UUID.fromString("44444444-4444-4444-4444-444444444444")
        val skyId = UUID.fromString("55555555-5555-5555-5555-555555555555")
        val presence = radarPresence(
            avatarObject(1L, nearId, 8f),
            avatarObject(2L, farId, 33f),
            avatarObject(3L, skyId, 8f, 1.66f, 20f),
        )
        val plot = radarPlotFor(presence, presenceHead)
        // The presence already drops the 33 m resident; the sky
        // resident (8 m east, 20 m up) plots at 8 m, not at
        // their 3D distance of ~21.5 m.
        plot.totalInRange == 2 && plot.dots.size == 2 &&
            plot.dots.all { it.distanceM <= RADAR_RANGE_M } &&
            plot.dots.firstOrNull { it.agentId == skyId }?.let {
                kotlin.math.abs(it.distanceM - 8f) < 0.001f && it.dxM == 8f && it.dyM == 0f
            } == true &&
            plot.dots.none { it.agentId == farId }
    }
    check("radar rows: nearest first, capped at nine, unresolved reads Resident") {
        val ids = (1..11).map { UUID.fromString("33333333-3333-3333-3333-33333333333$it".take(36)) }
        // Eleven residents at 2..22 m east; the second-nearest
        // is the only resolved one.
        val named = presenceFromSnapshot(
            presenceSnapshot(
                *ids.mapIndexed { i, id ->
                    avatarObject((i + 1).toLong(), id, (2 + i * 2).toFloat())
                }.toTypedArray(),
            ),
            ownId, presenceHead, mapOf(ids[1] to "Pyn"),
        )
        val rows = radarRowsFor(radarPlotFor(named, presenceHead))
        rows.size == RADAR_LIST_ROWS &&
            rows[0].agentId == ids[0] &&
            rows[1].agentId == ids[1] && rows[1].name == "Pyn" && rows[1].nameResolved &&
            rows[0].name == NAMEPLATE_FALLBACK_TEXT && !rows[0].nameResolved &&
            rows.map { it.distanceM } == rows.map { it.distanceM }.sorted() &&
            kotlin.math.abs(rows[0].distanceM - 2f) < 0.001f
    }
    check("radar layout: BACK and rows hit, a row past the list and the plot miss") {
        val back = RadarPanelLayout.itemAt(0.7266f, 0.8086f, 3)
        val row0 = RadarPanelLayout.itemAt(0.7149f, 0.1992f, 3)
        val row2 = RadarPanelLayout.itemAt(0.7149f, 0.3086f, 3)
        val pastList = RadarPanelLayout.itemAt(0.7149f, 0.3086f, 2)
        val plot = RadarPanelLayout.itemAt(0.25f, 0.5f, 3)
        val nan = RadarPanelLayout.itemAt(Float.NaN, 0.5f, 3)
        back == RadarPanelHit.Back &&
            row0 == RadarPanelHit.Row(0) && row2 == RadarPanelHit.Row(2) &&
            pastList == null && plot == null && nan == null
    }
    check("radar panel toggle fires on the X press edge only") {
        val toggle = RadarPanelToggle()
        val first = toggle.step(yTouch(TOUCH_BUTTON_PRIMARY))
        val held = toggle.step(yTouch(TOUCH_BUTTON_PRIMARY))
        first && !held && toggle.presses == 1
    }
    check("radar panel toggle ignores Y, A, B, and menu") {
        val toggle = RadarPanelToggle()
        val y = toggle.step(yTouch(TOUCH_BUTTON_SECONDARY))
        val menu = toggle.step(yTouch(TOUCH_BUTTON_MENU))
        val right = TouchState(
            TouchHand(0f, 0f, 0),
            TouchHand(0f, 0f, TOUCH_BUTTON_PRIMARY or TOUCH_BUTTON_SECONDARY),
            1_000_000L,
        )
        val ab = toggle.step(right)
        !y && !menu && !ab && toggle.presses == 0
    }
    check("radar panel toggle re-fires after release and press, and reset clears") {
        val toggle = RadarPanelToggle()
        toggle.step(yTouch(TOUCH_BUTTON_PRIMARY))
        toggle.step(yTouch(0))
        val second = toggle.step(yTouch(TOUCH_BUTTON_PRIMARY))
        val count = toggle.presses
        toggle.reset()
        val afterReset = toggle.step(yTouch(TOUCH_BUTTON_PRIMARY))
        second && count == 2 && toggle.presses == 1 && afterReset
    }
    check("radar render returns width*height*4 RGBA bytes at any size") {
        renderRadarPanelPixels(RadarPanelState(), 1024, 512).size == 1024 * 512 * 4 &&
            renderRadarPanelPixels(RadarPanelState(), 256, 128).size == 256 * 128 * 4
    }
    check("radar render draws the wearer white at the centre, an east dot teal, and both range rings") {
        val eastId = UUID.fromString("33333333-3333-3333-3333-333333333333")
        // Resolved, so the dot draws teal — an unresolved dot
        // draws dim, and that is the next check's case.
        val presence = presenceFromSnapshot(
            presenceSnapshot(avatarObject(1L, eastId, 8f)),
            ownId, presenceHead, mapOf(eastId to "Pyn"),
        )
        val plot = radarPlotFor(presence, presenceHead)
        val state = RadarPanelState(
            plot = plot, rows = radarRowsFor(plot), headKnown = true,
        )
        val pixels = renderRadarPanelPixels(state, 1024, 512)
        val plotPx = radarPlotPx()
        val cx = plotPx[4]
        val cy = plotPx[5]
        val half = plotPx[6]
        // The 8 m east dot sits a quarter-range right of
        // centre — clear of both rings.
        val dotX = cx + (8f / RADAR_RANGE_M * half).toInt()
        formIs(formPx(pixels, 1024, cx, cy), 235, 240, 245) &&
            formIs(formPx(pixels, 1024, dotX, cy), 45, 212, 191) &&
            formIs(formPx(pixels, 1024, cx, cy - half / 2), 71, 85, 105) &&
            formIs(formPx(pixels, 1024, cx, cy - half + 1), 71, 85, 105)
    }
    check("radar render shows the empty hint with no residents and no teal dots") {
        val state = RadarPanelState(
            plot = RadarPlot.EMPTY, rows = emptyList(), headKnown = true,
        )
        val pixels = renderRadarPanelPixels(state, 1024, 512)
        val plotPx = radarPlotPx()
        val cx = plotPx[4]
        val cy = plotPx[5]
        val half = plotPx[6]
        // The hint sits below the centre; count its label-grey
        // pixels in that band — and the plot holds no teal dot.
        val hint = formCount(pixels, 1024, cx - 120, cy + half / 4 - 4, 240, 24, 203, 213, 225)
        val teal = formCount(pixels, 1024, 48, 60, 400, 400, 45, 212, 191)
        hint > 20 && teal == 0 &&
            formIs(formPx(pixels, 1024, cx, cy), 235, 240, 245)
    }
    check("radar render draws an unresolved dot dim and a resolved dot teal") {
        val dimId = UUID.fromString("33333333-3333-3333-3333-333333333333")
        val litId = UUID.fromString("44444444-4444-4444-4444-444444444444")
        val presence = presenceFromSnapshot(
            presenceSnapshot(
                avatarObject(1L, dimId, 8f),
                avatarObject(2L, litId, -8f),
            ),
            ownId, presenceHead, mapOf(litId to "Pyn"),
        )
        val plot = radarPlotFor(presence, presenceHead)
        val state = RadarPanelState(
            plot = plot, rows = radarRowsFor(plot), headKnown = true,
        )
        val pixels = renderRadarPanelPixels(state, 1024, 512)
        val plotPx = radarPlotPx()
        val cx = plotPx[4]
        val cy = plotPx[5]
        val half = plotPx[6]
        val eastX = cx + (8f / RADAR_RANGE_M * half).toInt()
        val westX = cx - (8f / RADAR_RANGE_M * half).toInt()
        formIs(formPx(pixels, 1024, eastX, cy), 100, 116, 139) &&
            formIs(formPx(pixels, 1024, westX, cy), 45, 212, 191)
    }
    check("im log ensureThread opens an empty thread without touching the latest") {
        val peer = UUID.fromString("33333333-3333-3333-3333-333333333333")
        val opened = VrImLog.EMPTY.ensureThread(peer, "Pyn")
        val again = opened.ensureThread(peer, "Pyn")
        val thread = opened.thread(peer)
        opened.threads.size == 1 && again == opened &&
            thread?.peerName == "Pyn" && thread.lines.isEmpty() &&
            thread.unread == 0 && opened.latestPeerId == null &&
            opened.totalUnread == 0
    }
    check("im log ensureThread: a later message still lands in the opened thread") {
        val peer = UUID.fromString("33333333-3333-3333-3333-333333333333")
        val opened = VrImLog.EMPTY.ensureThread(peer, "Pyn")
        val logged = opened.appendIncoming(
            imIncoming("Pyn", peer, chatOwn, ImDialog.MESSAGE_FROM_AGENT, "hello"), chatOwn,
        )
        val thread = logged.thread(peer)
        logged.threads.size == 1 && logged.latestPeerId == peer &&
            thread?.lines?.size == 1 && thread.unread == 1
    }
    check("radar frame loop delivers an X press to onRadarToggle once") {
        val bridge = FakeFrameBridge()
        val native = NativeXrFrame(bridge)
        native.createSpaces()
        val driver = StereoFrameDriver(
            { XrSessionState.SESSION_RUNNING }, 2048, 1024, SwapchainLayout.PER_EYE,
        )
        val images = object : SwapchainEyeImages {
            override fun acquireEye(eye: XrCameraRig.XrEye): Int = 0
            override fun releaseEye(eye: XrCameraRig.XrEye, imageIndex: Int) {}
        }
        val sampler = feedPointerSampler(
            goodSampleFacts(leftButtons = TOUCH_BUTTON_PRIMARY),
            active = true,
        )
        var toggles = 0
        val loop = FrameLoop(
            native, driver,
            StereoEyeRenderer { _, _ -> },
            images, null, sampler,
            onRadarToggle = { toggles++ },
        )
        val first = loop.runOnce()
        val deliveredOnce = first == FrameLoopResult.RENDERED && toggles == 1 &&
            loop.radarTogglesDelivered == 1
        loop.runOnce()
        deliveredOnce && toggles == 1 && loop.radarTogglesDelivered == 1
    }

    // --- 82. M6 whole-region radar, step 28
    // (docs/M6-COARSE-NEARBY.md): the simulator's
    // CoarseLocationUpdate as the radar's second list — the
    // whole 256 m region, absolute coords like the flat
    // radar's, with the RANGE button flipping the plot
    // between NEARBY (the snapshot's 32 m, wearer-centred,
    // ringed) and REGION (the coarse feed's square, no
    // rings). Distances stay horizontal: a resident on a sky
    // platform reads by ground distance.
    fun coarseId(n: Int) =
        UUID.fromString("33333333-3333-3333-3333-3333333333%02d".format(n))
    check("coarse nearby skips our slot and our own id, and z reads in 4 m steps") {
        val own = coarseId(1)
        val a = coarseId(2)
        val b = coarseId(3)
        val coarse = Incoming.CoarseLocations(
            listOf(
                intArrayOf(100, 100, 5),
                intArrayOf(110, 100, 6),
                intArrayOf(90, 100, 2),
                intArrayOf(120, 100, 5),
            ),
            0, listOf(own, a, b, own),
        )
        val nearby = coarseNearbyFor(coarse, own)
        // Our slot is (100, 100, 20 m); the fourth location
        // carries our own id at a non-you slot and is skipped
        // too — the feed never lists us twice.
        nearby.you == CoarseYou(100, 100, 20) && nearby.entries.size == 2 &&
            nearby.entries[0].agentId == a && nearby.entries[0].xM == 110 &&
            nearby.entries[0].yM == 100 && nearby.entries[0].zM == 24 &&
            kotlin.math.abs(nearby.entries[0].distanceM - 10f) < 0.001f &&
            nearby.entries[1].agentId == b && nearby.entries[1].zM == 8 &&
            kotlin.math.abs(nearby.entries[1].distanceM - 10f) < 0.001f
    }
    check("coarse nearby sorts nearest first and drops locations without an id") {
        val near = coarseId(2)
        val far = coarseId(3)
        val coarse = Incoming.CoarseLocations(
            listOf(
                intArrayOf(128, 128, 5),
                intArrayOf(200, 128, 5),
                intArrayOf(130, 128, 5),
                intArrayOf(150, 128, 5),
            ),
            0, listOf(coarseId(1), far, near),
        )
        val nearby = coarseNearbyFor(coarse, coarseId(1))
        // The fourth location has no parallel id; the 200 m
        // resident sorts after the 2 m one despite arriving
        // first.
        nearby.entries.size == 2 &&
            nearby.entries[0].agentId == near &&
            kotlin.math.abs(nearby.entries[0].distanceM - 2f) < 0.001f &&
            nearby.entries[1].agentId == far &&
            kotlin.math.abs(nearby.entries[1].distanceM - 72f) < 0.001f
    }
    check("coarse nearby is empty with no usable you slot") {
        val id = coarseId(2)
        coarseNearbyFor(
            Incoming.CoarseLocations(listOf(intArrayOf(1, 2, 3)), 5, listOf(id)), id,
        ) == CoarseNearby.EMPTY &&
            coarseNearbyFor(
                Incoming.CoarseLocations(emptyList(), 0, emptyList()), id,
            ) == CoarseNearby.EMPTY
    }
    check("coarse radar plot keeps absolute region coords and the region mode") {
        val resident = coarseId(2)
        val coarse = Incoming.CoarseLocations(
            listOf(intArrayOf(128, 128, 5), intArrayOf(192, 128, 5)),
            0, listOf(coarseId(1), resident),
        )
        val plot = coarseRadarPlotFor(coarseNearbyFor(coarse, coarseId(1))) { null }
        plot.mode == RadarRangeMode.REGION && plot.youXM == 128 && plot.youYM == 128 &&
            plot.totalInRange == 1 && plot.dots.size == 1 &&
            plot.dots[0].agentId == resident && plot.dots[0].dxM == 64f &&
            plot.dots[0].dyM == 0f &&
            kotlin.math.abs(plot.dots[0].distanceM - 64f) < 0.001f &&
            !plot.dots[0].nameResolved
    }
    check("coarse radar plot caps dots at sixteen and rows at nine, nearest first") {
        val ids = (2..21).map { coarseId(it) }
        val coarse = Incoming.CoarseLocations(
            listOf(intArrayOf(128, 128, 5)) +
                ids.mapIndexed { i, _ -> intArrayOf(128 + (i + 1) * 2, 128, 5) },
            0, listOf(coarseId(1)) + ids,
        )
        val plot = coarseRadarPlotFor(coarseNearbyFor(coarse, coarseId(1))) { null }
        val rows = radarRowsFor(plot)
        plot.totalInRange == 20 && plot.dots.size == RADAR_MAX_DOTS &&
            rows.size == RADAR_LIST_ROWS &&
            rows.map { it.distanceM } == rows.map { it.distanceM }.sorted() &&
            kotlin.math.abs(rows[0].distanceM - 2f) < 0.001f
    }
    check("coarse radar plot names resolve through the lookup, unresolved stays Resident") {
        val dim = coarseId(2)
        val lit = coarseId(3)
        val coarse = Incoming.CoarseLocations(
            listOf(
                intArrayOf(128, 128, 5),
                intArrayOf(130, 128, 5),
                intArrayOf(134, 128, 5),
            ),
            0, listOf(coarseId(1), dim, lit),
        )
        val plot = coarseRadarPlotFor(coarseNearbyFor(coarse, coarseId(1))) { id ->
            if (id == lit) "Pyn" else null
        }
        val rows = radarRowsFor(plot)
        rows.size == 2 && rows[0].agentId == dim &&
            rows[0].name == NAMEPLATE_FALLBACK_TEXT && !rows[0].nameResolved &&
            rows[1].agentId == lit && rows[1].name == "Pyn" && rows[1].nameResolved
    }
    check("radar defaults stay in nearby mode") {
        RadarPanelState().mode == RadarRangeMode.NEARBY &&
            RadarPlot.EMPTY.mode == RadarRangeMode.NEARBY
    }
    check("radar layout: RANGE hits, the plot still misses, BACK still backs") {
        val range = RadarPanelLayout.itemAt(0.7149f, 0.7072f, 3)
        val plot = RadarPanelLayout.itemAt(0.25f, 0.5f, 3)
        val back = RadarPanelLayout.itemAt(0.7266f, 0.8086f, 3)
        range == RadarPanelHit.Range && plot == null && back == RadarPanelHit.Back
    }
    check("radar render in region mode draws the wearer at their absolute spot and no rings") {
        val coarse = Incoming.CoarseLocations(
            listOf(intArrayOf(64, 192, 5)), 0, listOf(coarseId(1)),
        )
        val plot = coarseRadarPlotFor(coarseNearbyFor(coarse, coarseId(1))) { null }
        val state = RadarPanelState(
            plot = plot, rows = emptyList(), headKnown = true, mode = RadarRangeMode.REGION,
        )
        val pixels = renderRadarPanelPixels(state, 1024, 512)
        val plotPx = radarPlotPx()
        val cx = plotPx[4]
        val cy = plotPx[5]
        val half = plotPx[6]
        // Our slot (64, 192) sits a quarter across and a
        // quarter down from the top of the square — not the
        // centre. The ring pixel (centre, half-range up)
        // holds no ring colour, and the centre holds no
        // wearer dot.
        val wx = 48 + (64f / 256f * 400f).toInt()
        val wy = 60 + ((1f - 192f / 256f) * 400f).toInt()
        formIs(formPx(pixels, 1024, wx, wy), 235, 240, 245) &&
            !formIs(formPx(pixels, 1024, cx, cy - half / 2), 71, 85, 105) &&
            !formIs(formPx(pixels, 1024, cx, cy), 235, 240, 245)
    }
    check("radar render in region mode draws an east dot teal at its absolute spot") {
        val resident = coarseId(2)
        val coarse = Incoming.CoarseLocations(
            listOf(intArrayOf(128, 128, 5), intArrayOf(192, 128, 5)),
            0, listOf(coarseId(1), resident),
        )
        val plot = coarseRadarPlotFor(coarseNearbyFor(coarse, coarseId(1))) { "Pyn" }
        val state = RadarPanelState(
            plot = plot, rows = radarRowsFor(plot), headKnown = true,
            mode = RadarRangeMode.REGION,
        )
        val pixels = renderRadarPanelPixels(state, 1024, 512)
        // The resident at region (192, 128) sits three
        // quarters across, halfway down the square; the
        // wearer at (128, 128) sits at the square's centre.
        val dotX = 48 + (192f / 256f * 400f).toInt()
        val dotY = 60 + ((1f - 128f / 256f) * 400f).toInt()
        formIs(formPx(pixels, 1024, dotX, dotY), 45, 212, 191) &&
            formIs(formPx(pixels, 1024, 248, 260), 235, 240, 245) &&
            formCount(pixels, 1024, 488, 340, 488, 43, 45, 212, 191) > 1000
    }
    check("radar render in nearby mode still draws rings and the wearer at the centre") {
        val state = RadarPanelState(
            plot = RadarPlot.EMPTY, rows = emptyList(), headKnown = true,
        )
        val pixels = renderRadarPanelPixels(state, 1024, 512)
        val plotPx = radarPlotPx()
        val cx = plotPx[4]
        val cy = plotPx[5]
        val half = plotPx[6]
        formIs(formPx(pixels, 1024, cx, cy - half / 2), 71, 85, 105) &&
            formIs(formPx(pixels, 1024, cx, cy), 235, 240, 245)
    }

    // --- 83. M6 script dialogs, step 29
    // (docs/M6-SCRIPT-DIALOG.md): an object's llDialog /
    // llTextBox prompt as a first-in-first-out queue — a button
    // dialog answered with ScriptDialogReply (the button's
    // index + label on the dialog's channel), a textbox dialog
    // (zero buttons) answered by chatting its text on the
    // channel, a blank submission sending "true" (the base's
    // Firestorm rule), dismissing sending nothing. The panel
    // shows the queue's current dialog: the message wrapped to
    // the panel's width, the buttons in a three-column grid,
    // the textbox composer + SEND on the chat view's rects,
    // IGNORE top-right in both shapes.
    fun dialogId(n: Int) =
        UUID.fromString("44444444-4444-4444-4444-4444444444%02d".format(n))
    fun dialogIncoming(
        n: Int, buttons: List<String>, message: String = "Pick one.",
        first: String = "Pyn", last: String = "Resident",
    ) = Incoming.ScriptDialog(
        dialogId(n), first, last, "Vendor $n", message, 42,
        UUID.fromString("55555555-5555-5555-5555-555555555555"), buttons, null,
    )
    check("dialog message wraps on word boundaries") {
        wrapDialogMessage("one two three four five", 9) ==
            listOf("one two", "three", "four five")
    }
    check("dialog message hard-splits a word longer than the width") {
        wrapDialogMessage("abcdefghij", 4) == listOf("abcd", "efgh", "ij")
    }
    check("dialog message keeps its line breaks and a blank message stays one line") {
        wrapDialogMessage("first line\nsecond line", 20) ==
            listOf("first line", "second line") &&
            wrapDialogMessage("", 20) == listOf("")
    }
    check("dialog textbox text sends verbatim, blank sends true") {
        dialogTextToSend("hello") == "hello" &&
            dialogTextToSend("") == "true" &&
            dialogTextToSend("   ") == "true"
    }
    check("dialog queue keeps arrival order and joins the owner name") {
        val queue = VrScriptDialogs.EMPTY
            .add(dialogIncoming(1, listOf("Yes", "No")), 1)
            .add(dialogIncoming(2, listOf("OK")), 2)
        val current = queue.current
        current != null && current.objectName == "Vendor 1" &&
            current.ownerName == "Pyn Resident" && !current.isTextBox &&
            queue.totalWaiting == 2
    }
    check("dialog queue reads zero buttons as a textbox") {
        val queue = VrScriptDialogs.EMPTY.add(dialogIncoming(1, emptyList()), 1)
        val current = queue.current
        current != null && current.isTextBox && current.channel == 42
    }
    check("dialog dismiss removes by sequence, not by object") {
        val queue = VrScriptDialogs.EMPTY
            .add(dialogIncoming(1, listOf("Yes")), 1)
            .add(dialogIncoming(1, listOf("No")), 2)
        val first = queue.current!!
        val after = queue.dismiss(first)
        after.totalWaiting == 1 && after.current?.seq == 2L &&
            after.current?.buttons == listOf("No")
    }
    check("dialog queue caps at eight, dropping the oldest") {
        var queue = VrScriptDialogs.EMPTY
        for (i in 1..9) queue = queue.add(dialogIncoming(i, listOf("OK")), i.toLong())
        queue.totalWaiting == SCRIPT_DIALOG_MAX_QUEUED &&
            queue.current?.seq == 2L
    }
    check("dialog buttons cap at twelve, the panel grid's cap") {
        val queue = VrScriptDialogs.EMPTY.add(
            dialogIncoming(1, (1..15).map { "B$it" }), 1,
        )
        queue.current?.buttons?.size == SCRIPT_DIALOG_MAX_BUTTONS
    }
    check("dialog answer resolves index to label, out of range is null") {
        val queue = VrScriptDialogs.EMPTY.add(dialogIncoming(1, listOf("Yes", "No")), 1)
        val entry = queue.current!!
        val answer = queue.answerFor(entry, 1)
        answer != null && answer.label == "No" && answer.buttonIndex == 1 &&
            answer.channel == 42 && answer.objectId == dialogId(1) &&
            queue.answerFor(entry, 2) == null &&
            queue.answerFor(entry, -1) == null
    }
    check("dialog layout: IGNORE hits, a button cell hits, an empty cell misses") {
        val entry = VrScriptDialogs.EMPTY
            .add(dialogIncoming(1, listOf("Yes", "No")), 1).current!!
        ScriptDialogPanelLayout.hitAt(0.918f, 0.0547f, entry) == ScriptDialogPanelHit.Ignore &&
            ScriptDialogPanelLayout.hitAt(0.194f, 0.5f, entry) == ScriptDialogPanelHit.Button(0) &&
            ScriptDialogPanelLayout.hitAt(0.4995f, 0.5f, entry) == ScriptDialogPanelHit.Button(1) &&
            ScriptDialogPanelLayout.hitAt(0.8052f, 0.5f, entry) == null &&
            ScriptDialogPanelLayout.hitAt(0.3467f, 0.5f, entry) == null &&
            ScriptDialogPanelLayout.hitAt(Float.NaN, 0.5f, entry) == null
    }
    check("dialog layout: a textbox hits its composer and SEND, never a button") {
        val entry = VrScriptDialogs.EMPTY
            .add(dialogIncoming(1, emptyList()), 1).current!!
        ScriptDialogPanelLayout.hitAt(0.3946f, 0.6758f, entry) == ScriptDialogPanelHit.Composer &&
            ScriptDialogPanelLayout.hitAt(0.8555f, 0.6758f, entry) == ScriptDialogPanelHit.Send &&
            ScriptDialogPanelLayout.hitAt(0.194f, 0.5f, entry) == null
    }
    check("dialog layout: the twelfth button hits its cell") {
        val entry = VrScriptDialogs.EMPTY
            .add(dialogIncoming(1, (1..12).map { "B$it" }), 1).current!!
        ScriptDialogPanelLayout.hitAt(0.8052f, 0.8282f, entry) == ScriptDialogPanelHit.Button(11)
    }
    check("dialog render draws the first button and IGNORE teal") {
        val entry = VrScriptDialogs.EMPTY
            .add(dialogIncoming(1, listOf("YES", "NO")), 1).current!!
        val pixels = renderScriptDialogPanelPixels(ScriptDialogPanelState(entry = entry), 1024, 512)
        pixels.size == 1024 * 512 * 4 &&
            formIs(formPx(pixels, 1024, 60, 256), 45, 212, 191) &&
            formIs(formPx(pixels, 1024, 885, 28), 45, 212, 191)
    }
    check("dialog render draws a textbox composer and a teal SEND on a blank draft") {
        val entry = VrScriptDialogs.EMPTY
            .add(dialogIncoming(1, emptyList(), message = "Type a word."), 1).current!!
        val pixels = renderScriptDialogPanelPixels(ScriptDialogPanelState(entry = entry), 1024, 512)
        formIs(formPx(pixels, 1024, 700, 346), 30, 41, 59) &&
            formIs(formPx(pixels, 1024, 780, 346), 45, 212, 191)
    }
    check("dialog render with no entry draws its empty hint without throwing") {
        val pixels = renderScriptDialogPanelPixels(ScriptDialogPanelState(entry = null), 1024, 512)
        pixels.size == 1024 * 512 * 4
    }

    // --- 84. M6 script permission requests, step 30
    // (docs/M6-SCRIPT-QUESTION.md): an object's
    // llRequestPermissions prompt as a first-in-first-out
    // queue — GRANT answers with the full requested
    // permission set, DENY answers with none, and both ride
    // ScriptAnswerYes (Low 189), so a denial is a reply,
    // not silence. The labels are LSL's PERMISSION_* bits,
    // corrected where the trunk's table is wrong (0x100 is
    // Change Joints, not Change Links; 0x4000 is Silent
    // Estate Management; 0x8000 is Override Animations).
    // The panel lists every requested permission before the
    // two buttons, on the offer detail's answer row.
    fun questionId(n: Int) =
        UUID.fromString("66666666-6666-6666-6666-6666666666%02d".format(n))
    fun questionIncoming(
        n: Int, questions: Int, owner: String = "Pyn Resident",
    ) = Incoming.ScriptQuestion(
        questionId(n), UUID.fromString("77777777-7777-7777-7777-777777777777"),
        "Vendor $n", owner, questions,
    )
    fun questionEntry(questions: Int) =
        VrScriptQuestions.EMPTY.add(questionIncoming(1, questions), 1).current!!
    check("question labels name every LSL permission bit") {
        questionEntry(0x0002).permissionLabels == listOf("Debit L$") &&
            questionEntry(0x0004).permissionLabels == listOf("Take Controls") &&
            questionEntry(0x0008).permissionLabels == listOf("Remap Controls") &&
            questionEntry(0x0010).permissionLabels == listOf("Animate Avatar") &&
            questionEntry(0x0020).permissionLabels == listOf("Attach to Avatar") &&
            questionEntry(0x0040).permissionLabels == listOf("Release Ownership") &&
            questionEntry(0x0080).permissionLabels == listOf("Change Links") &&
            questionEntry(0x0100).permissionLabels == listOf("Change Joints") &&
            questionEntry(0x0200).permissionLabels == listOf("Change Permissions") &&
            questionEntry(0x0400).permissionLabels == listOf("Track Camera") &&
            questionEntry(0x0800).permissionLabels == listOf("Control Camera") &&
            questionEntry(0x1000).permissionLabels == listOf("Teleport") &&
            questionEntry(0x4000).permissionLabels == listOf("Silent Estate Management") &&
            questionEntry(0x8000).permissionLabels == listOf("Override Animations") &&
            questionEntry(0x10000).permissionLabels == listOf("Return Objects")
    }
    check("question labels combine in bit order and fall back on unknown bits") {
        questionEntry(0x0006).permissionLabels == listOf("Debit L$", "Take Controls") &&
            questionEntry(0x0000).permissionLabels == listOf("Script Permission (0x0)") &&
            questionEntry(0x200000).permissionLabels == listOf("Script Permission (0x200000)")
    }
    check("question asksDebit flags the money permission only") {
        questionEntry(0x0002).asksDebit &&
            questionEntry(0x0006).asksDebit &&
            !questionEntry(0x0004).asksDebit &&
            !questionEntry(0x0000).asksDebit
    }
    check("question queue keeps arrival order and the owner name") {
        val queue = VrScriptQuestions.EMPTY
            .add(questionIncoming(1, 0x0004), 1)
            .add(questionIncoming(2, 0x0010), 2)
        val current = queue.current
        current != null && current.objectName == "Vendor 1" &&
            current.objectOwner == "Pyn Resident" &&
            current.questions == 0x0004 && queue.totalWaiting == 2
    }
    check("question dismiss removes by sequence, not by object") {
        val queue = VrScriptQuestions.EMPTY
            .add(questionIncoming(1, 0x0004), 1)
            .add(questionIncoming(1, 0x0010), 2)
        val first = queue.current!!
        val after = queue.dismiss(first)
        after.totalWaiting == 1 && after.current?.seq == 2L &&
            after.current?.questions == 0x0010
    }
    check("question queue caps at eight, dropping the oldest") {
        var queue = VrScriptQuestions.EMPTY
        for (i in 1..9) queue = queue.add(questionIncoming(i, 0x0004), i.toLong())
        queue.totalWaiting == SCRIPT_QUESTION_MAX_QUEUED &&
            queue.current?.seq == 2L
    }
    check("question grant carries the full requested set, deny carries zero") {
        val queue = VrScriptQuestions.EMPTY.add(questionIncoming(1, 0x0406), 1)
        val entry = queue.current!!
        val grant = queue.grantFor(entry)
        val deny = queue.denyFor(entry)
        grant.taskId == questionId(1) && grant.questions == 0x0406 &&
            deny.taskId == questionId(1) && deny.questions == 0
    }
    check("question layout: GRANT and DENY hit, the gap and a bad UV miss") {
        val entry = VrScriptQuestions.EMPTY
            .add(questionIncoming(1, 0x0004), 1).current!!
        ScriptQuestionPanelLayout.hitAt(0.2f, 0.675f, entry) == ScriptQuestionPanelHit.Grant &&
            ScriptQuestionPanelLayout.hitAt(0.8f, 0.675f, entry) == ScriptQuestionPanelHit.Deny &&
            ScriptQuestionPanelLayout.hitAt(0.5f, 0.675f, entry) == null &&
            ScriptQuestionPanelLayout.hitAt(0.2f, 0.5f, entry) == null &&
            ScriptQuestionPanelLayout.hitAt(Float.NaN, 0.675f, entry) == null
    }
    check("question render draws GRANT and DENY teal") {
        val entry = VrScriptQuestions.EMPTY
            .add(questionIncoming(1, 0x0406), 1).current!!
        val pixels = renderScriptQuestionPanelPixels(ScriptQuestionPanelState(entry = entry), 1024, 512)
        pixels.size == 1024 * 512 * 4 &&
            formIs(formPx(pixels, 1024, 60, 346), 45, 212, 191) &&
            formIs(formPx(pixels, 1024, 960, 346), 45, 212, 191)
    }
    // --- 85. M6 sit down / stand up, step 31
    // (docs/M6-SIT.md): the base's sit verbs (U-55) rebuilt
    // for VR — sit on the ground / stand up as one-pulse
    // AgentUpdate control flags (SIT_ON_GROUND / STAND_UP,
    // riding exactly one update each), sit on an object as a
    // reliable AgentRequestSit carrying the last grabbed
    // object's full id. The view is a sub-view of the teleport
    // view (the action row is quarters now — TELEPORT / HOME /
    // LANDMARKS / SIT), the pose records only after the send
    // succeeds, and the state is the requested one: the
    // simulator's AvatarAnimation echo is the follow-up, not
    // this step.
    val sitTargetId = UUID.fromString("88888888-8888-8888-8888-888888888888")
    check("sit starts standing with the sit label and no target") {
        val sit = VrSitState.EMPTY
        sit.pose == SitPose.STANDING && sit.sitButtonLabel == "SIT ON GROUND" &&
            sit.stateLine == "STANDING" && sit.objectButtonLabel == "SIT ON OBJECT" &&
            sit.touchedObjectId == null && sit.touchedObjectLocalId == null
    }
    check("sit on ground then stand up round-trips the pose") {
        val sit = VrSitState.EMPTY.afterSitOnGround()
        sit.pose == SitPose.SITTING_GROUND && sit.sitButtonLabel == "STAND UP" &&
            sit.stateLine == "SITTING ON THE GROUND" &&
            sit.afterStandUp().pose == SitPose.STANDING &&
            sit.afterStandUp().stateLine == "STANDING" &&
            sit.afterStandUp().sittingObjectId == null
    }
    check("sit on object records the target and standing clears it") {
        val sit = VrSitState.EMPTY.withTouchedObject(sitTargetId, 1234L)
            .afterSitOnObject(sitTargetId, 1234L)
        sit.pose == SitPose.SITTING_OBJECT && sit.sittingObjectId == sitTargetId &&
            sit.sittingObjectLocalId == 1234L &&
            sit.stateLine == "SITTING ON OBJECT 1234" &&
            sit.sitButtonLabel == "STAND UP" &&
            sit.objectButtonLabel == "SIT ON OBJECT 1234" &&
            sit.afterStandUp().pose == SitPose.STANDING &&
            sit.afterStandUp().sittingObjectId == null &&
            sit.afterStandUp().sittingObjectLocalId == null
    }
    check("sit on ground leaves the touched target standing") {
        val sit = VrSitState.EMPTY.withTouchedObject(sitTargetId, 1234L).afterSitOnGround()
        sit.pose == SitPose.SITTING_GROUND && sit.touchedObjectId == sitTargetId &&
            sit.touchedObjectLocalId == 1234L &&
            sit.objectButtonLabel == "SIT ON OBJECT 1234"
    }
    check("sit layout: toggle, object and back hit, the gap and a bad UV miss") {
        SitPanelLayout.itemAt(0.5f, 0.332f) == SitPanelHit.Toggle &&
            SitPanelLayout.itemAt(0.5f, 0.4727f) == SitPanelHit.SitObject &&
            SitPanelLayout.itemAt(0.5f, 0.8085f) == SitPanelHit.Back &&
            SitPanelLayout.itemAt(0.5f, 0.4f) == null &&
            SitPanelLayout.itemAt(0.5f, 0.2f) == null &&
            SitPanelLayout.itemAt(Float.NaN, 0.332f) == null
    }
    check("sit render draws the toggle teal and the object button dimmed with no target") {
        val pixels = renderSitPanelPixels(SitPanelState(), 1024, 512)
        pixels.size == 1024 * 512 * 4 &&
            formIs(formPx(pixels, 1024, 300, 170), 45, 212, 191) &&
            formIs(formPx(pixels, 1024, 300, 242), 24, 90, 84)
    }
    check("sit render draws the object button teal with a target") {
        val sit = VrSitState.EMPTY.withTouchedObject(sitTargetId, 1234L)
        val pixels = renderSitPanelPixels(SitPanelState(sit = sit), 1024, 512)
        pixels.size == 1024 * 512 * 4 &&
            formIs(formPx(pixels, 1024, 300, 242), 45, 212, 191)
    }
    check("teleport action row is quarters: TELEPORT, HOME, LANDMARKS and SIT all hit") {
        TeleportPanelLayout.itemAt(0.1485f, 0.4727f) == TeleportPanelItem.TELEPORT &&
            TeleportPanelLayout.itemAt(0.3829f, 0.4727f) == TeleportPanelItem.HOME &&
            TeleportPanelLayout.itemAt(0.6173f, 0.4727f) == TeleportPanelItem.LANDMARKS &&
            TeleportPanelLayout.itemAt(0.8517f, 0.4727f) == TeleportPanelItem.SIT &&
            TeleportPanelLayout.itemAt(0.2657f, 0.4727f) == null
    }
    check("sit on ground rides exactly one AgentUpdate as a one-pulse flag") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val staged = rc.sitOnGround()
        // The idle loop ticks once a second; a tick after the
        // stage carries the flag, and the tick after that must
        // not — the pulse rides exactly one update.
        runBlocking { kotlinx.coroutines.delay(1600) }
        val updates = created[0].sent.filter { it.id == Msg.AgentUpdate }
        val flagged = updates.mapNotNull { agentUpdateControlFlags(it) }
            .count { it and AgentControl.SIT_ON_GROUND != 0L }
        val ok = result is RegionConnectResult.Connected && staged &&
            flagged == 1 && rc.agentUpdatesWithSitPulse == 1
        rc.disconnect(); scope.cancel()
        ok
    }
    check("stand up rides exactly one AgentUpdate as a one-pulse flag") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val staged = rc.standUp()
        runBlocking { kotlinx.coroutines.delay(1600) }
        val updates = created[0].sent.filter { it.id == Msg.AgentUpdate }
        val flagged = updates.mapNotNull { agentUpdateControlFlags(it) }
            .count { it and AgentControl.STAND_UP != 0L }
        val ok = result is RegionConnectResult.Connected && staged &&
            flagged == 1 && rc.agentUpdatesWithSitPulse == 1
        rc.disconnect(); scope.cancel()
        ok
    }
    check("sit on object sends a reliable AgentRequestSit with the target id") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.requestSitOnObject(sitTargetId)
        val req = created[0].sent.firstOrNull { it.id == Msg.AgentRequestSit }
        // AgentRequestSit's body is agentData (agent id, session
        // id — no circuit code; that u32 belongs to
        // CompleteAgentMovement, not to agentData) + the target
        // id + the zero offset.
        val r = req?.let { WireReader(it.body) }
        val ok = result is RegionConnectResult.Connected && sent && req != null && req.reliable &&
            r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.uuid() == sitTargetId &&
            r?.vec3().contentEquals(floatArrayOf(0f, 0f, 0f)) == true
        rc.disconnect(); scope.cancel()
        ok
    }
    check("sit sends nothing while not connected") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val ok = !rc.sitOnGround() && !rc.standUp() && !rc.requestSitOnObject(sitTargetId) &&
            created.isEmpty()
        scope.cancel()
        ok
    }

    // --- 86. M6 sit, step 32 — the AvatarAnimation echo
    // (docs/M6-SIT.md): the simulator answers a sit through
    // AvatarAnimation (High 20) — the active animation set
    // for our own avatar — and the shell confirms the pose
    // from it: SIT_GROUND ids confirm sitting on the ground,
    // SIT ids confirm sitting on an object, any other set
    // confirms standing, and an empty set confirms nothing.
    // A new request clears the confirmation until the next
    // echo, and the region connect delivers the echo to a
    // listener. The UUIDs are the trunk's own
    // `AvatarAnimations` table (llcharacter /
    // llanimationstates.cpp), not invented here.
    val sitGroundAnim = UUID.fromString("1c7600d6-661f-b87b-efe2-d7421eb93c86") // ANIM_AGENT_SIT_GROUND
    val sitAnim = UUID.fromString("1a5fe8ac-a804-8a5d-7cbd-56bd83184568") // ANIM_AGENT_SIT
    val walkAnim = UUID.fromString("6ed24bd8-91aa-4b12-ccc7-c97c857ab4e0") // ANIM_AGENT_WALK
    check("sit echo with a sit-ground animation confirms sitting on the ground") {
        val sit = VrSitState.EMPTY.afterSitOnGround().withEcho(listOf(sitGroundAnim), 1000L)
        sit.confirmedPose == SitPose.SITTING_GROUND && sit.confirmedAtMs == 1000L &&
            sit.confirmationLine == "CONFIRMED BY THE GRID"
    }
    check("sit echo with a sit animation confirms sitting on an object") {
        val sit = VrSitState.EMPTY.withTouchedObject(sitTargetId, 1234L)
            .afterSitOnObject(sitTargetId, 1234L).withEcho(listOf(sitAnim), 2000L)
        sit.confirmedPose == SitPose.SITTING_OBJECT && sit.confirmedAtMs == 2000L &&
            sit.confirmationLine == "CONFIRMED BY THE GRID"
    }
    check("sit echo with a walking animation confirms standing") {
        val sit = VrSitState.EMPTY.afterStandUp().withEcho(listOf(walkAnim), 3000L)
        sit.confirmedPose == SitPose.STANDING && sit.confirmedAtMs == 3000L &&
            sit.confirmationLine == "CONFIRMED BY THE GRID"
    }
    check("sit echo with an empty set confirms nothing") {
        val sit = VrSitState.EMPTY.afterSitOnGround().withEcho(emptyList(), 4000L)
        sit.confirmedPose == null && sit.confirmedAtMs == 0L &&
            sit.confirmationLine == "WAITING FOR THE GRID"
    }
    check("sit unconfirmed reads waiting and a new request clears a confirmation") {
        val waiting = VrSitState.EMPTY.afterSitOnGround()
        val confirmed = waiting.withEcho(listOf(sitGroundAnim), 1000L)
        val reasked = confirmed.afterStandUp()
        waiting.confirmationLine == "WAITING FOR THE GRID" &&
            confirmed.confirmationLine == "CONFIRMED BY THE GRID" &&
            reasked.confirmedPose == null && reasked.confirmedAtMs == 0L &&
            reasked.confirmationLine == ""
    }
    check("sit echo disagreeing with the request names what the grid says") {
        val sit = VrSitState.EMPTY.afterSitOnGround().withEcho(listOf(walkAnim), 1000L)
        sit.pose == SitPose.SITTING_GROUND && sit.confirmedPose == SitPose.STANDING &&
            sit.confirmationLine == "GRID SAYS STANDING"
    }
    check("sit render draws the confirmation line under the state line") {
        val plain = renderSitPanelPixels(SitPanelState(), 1024, 512)
        val waiting = renderSitPanelPixels(
            SitPanelState(sit = VrSitState.EMPTY.afterSitOnGround()), 1024, 512,
        )
        // The confirmation line ("WAITING FOR THE GRID") sits at
        // y ~100, between the state line (y 64) and the toggle
        // (y 144) — the two renders must differ inside that band
        // and the band alone isolates it: the state line (y 64)
        // and the toggle label (y 144) both sit outside it.
        val bandDiffers = (95..115).any { y ->
            (0 until 1024).any { x ->
                val i = (y * 1024 + x) * 4
                plain[i] != waiting[i] || plain[i + 1] != waiting[i + 1] ||
                    plain[i + 2] != waiting[i + 2]
            }
        }
        plain.size == waiting.size && bandDiffers
    }
    check("region connect delivers AvatarAnimation to its listener") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val seen = java.util.concurrent.CopyOnWriteArrayList<Incoming.AvatarAnimation>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            onAvatarAnimation = { seen += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        // The body is the trunk's decode shape: the avatar id,
        // the count, then one uuid + sequence id per animation.
        val body = WireWriter()
            .uuid(UUID.fromString("11111111-1111-1111-1111-111111111111"))
            .u8(1).uuid(sitGroundAnim).s32(0).toByteArray()
        created[0].emitReceived(Msg.AvatarAnimation, body)
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            seen.size == 1 &&
            seen[0].avatarId == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            seen[0].animations == listOf(sitGroundAnim)
        rc.disconnect(); scope.cancel()
        ok
    }
    check("region connect without an animation listener drops the echo silently") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val body = WireWriter()
            .uuid(UUID.fromString("11111111-1111-1111-1111-111111111111"))
            .u8(1).uuid(sitAnim).s32(0).toByteArray()
        created[0].emitReceived(Msg.AvatarAnimation, body)
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.CONNECTED
        rc.disconnect(); scope.cancel()
        ok
    }

    // --- 87. M6, step 33 — play / stop our own inventory
    // animations (docs/M6-ANIMATIONS.md): the Animations
    // folder's animation items, tapped in the inventory view
    // to play (or stop, when the echo already reports the
    // animation active) through a reliable AgentAnimation
    // (High 5) carrying the item's asset id — never the item
    // id. The row's " (PLAYING)" mark follows the echo, not
    // the tap, so a refused play never reads as playing.
    check("animations folder type is FT_ANIMATION (20) and the animation asset type is 20") {
        ANIMATIONS_FOLDER_TYPE == 20 && ANIMATION_ASSET_TYPE == 20
    }
    val animFolder = UUID.fromString("81818181-8181-8181-8181-818181818181")
    val animWaveAsset = UUID.fromString("82828282-8282-8282-8282-828282828282")
    val animWaveItem = UUID.fromString("83838383-8383-8383-8383-838383838383")
    val animBowAsset = UUID.fromString("84848484-8484-8484-8484-848484848484")
    val animBowItem = UUID.fromString("85858585-8585-8585-8585-858585858585")
    val animGestureItem = UUID.fromString("86868686-8686-8686-8686-868686868686")
    val animTextureItem = UUID.fromString("87878787-8787-8787-8787-878787878787")
    val animNoAssetItem = UUID.fromString("88888888-8888-8888-8888-888888888888")
    fun animInventory() = VrInventory.fromLogin(
        invRoot.toString(),
        listOf(invFolder(animFolder, "Animations", ANIMATIONS_FOLDER_TYPE)),
    ).withContents(
        FolderContents(
            animFolder,
            items = listOf(
                InventoryItem(animWaveItem, animFolder, "Wave", 20, 20, "", animWaveAsset),
                InventoryItem(animBowItem, animFolder, "Bow", 20, 20, "", animBowAsset),
                InventoryItem(animGestureItem, animFolder, "A gesture", 21, 21, "", animWaveAsset),
                InventoryItem(animTextureItem, animFolder, "A texture", 0, 0, "", null),
                InventoryItem(animNoAssetItem, animFolder, "No asset", 20, 20, "", null),
            ),
        ),
    )
    check("animations lists the Animations folder's animation items, sorted by name") {
        val found = animations(animInventory())
        found.size == 2 &&
            found[0].itemId == animBowItem && found[0].assetId == animBowAsset &&
            found[0].name == "Bow" &&
            found[1].itemId == animWaveItem && found[1].assetId == animWaveAsset &&
            found[1].name == "Wave"
    }
    check("animations is empty without an Animations folder in the skeleton") {
        val inv = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(invFolder(invCards, "Calling Cards", 2)),
        )
        animations(inv).isEmpty()
    }
    check("animations is empty until the folder's contents are fetched") {
        val inv = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(invFolder(animFolder, "Animations", ANIMATIONS_FOLDER_TYPE)),
        )
        animations(inv).isEmpty()
    }
    check("animations excludes non-animation asset types and null asset ids in the folder") {
        val found = animations(animInventory())
        found.none { it.itemId == animGestureItem } &&
            found.none { it.itemId == animTextureItem } &&
            found.none { it.itemId == animNoAssetItem }
    }
    check("animation entry labels a blank name UNNAMED ANIMATION and keeps a real name") {
        AnimationEntry(animWaveItem, animWaveAsset, "").label == "UNNAMED ANIMATION" &&
            AnimationEntry(animWaveItem, animWaveAsset, "Wave").label == "Wave"
    }
    check("animationEntryOf returns null for a non-animation item and for a null asset id") {
        animationEntryOf(InventoryItem(animGestureItem, animFolder, "A gesture", 21, 21, "", animWaveAsset)) == null &&
            animationEntryOf(InventoryItem(animNoAssetItem, animFolder, "No asset", 20, 20, "", null)) == null &&
            animationEntryOf(InventoryItem(animWaveItem, animFolder, "Wave", 20, 20, "", animWaveAsset)) ==
                AnimationEntry(animWaveItem, animWaveAsset, "Wave")
    }
    check("playAnimation sends a reliable AgentAnimation with the animation asset id and start true") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.playAnimation(animWaveAsset)
        val msg = created[0].sent.firstOrNull { it.id == Msg.AgentAnimation }
        val r = msg?.let { WireReader(it.body) }
        // AgentData (agent, then session), one animation, the
        // asset id, start true, no physical-avatar events.
        val ok = result is RegionConnectResult.Connected && sent &&
            msg != null && msg.reliable &&
            r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.u8() == 1 && r?.uuid() == animWaveAsset && r?.bool() == true && r?.u8() == 0
        rc.disconnect(); scope.cancel()
        ok
    }
    check("playAnimation with start false sends the stop") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.playAnimation(animWaveAsset, start = false)
        val msg = created[0].sent.firstOrNull { it.id == Msg.AgentAnimation }
        val r = msg?.let { WireReader(it.body) }
        // Skip AgentData + the count + the asset id to reach
        // the start flag.
        r?.uuid(); r?.uuid(); r?.u8(); r?.uuid()
        val ok = result is RegionConnectResult.Connected && sent &&
            msg != null && msg.reliable && r?.bool() == false && r?.u8() == 0
        rc.disconnect(); scope.cancel()
        ok
    }
    check("playAnimation before connect sends nothing") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val ok = !rc.playAnimation(animWaveAsset) && created.isEmpty()
        scope.cancel()
        ok
    }
    check("inventory list render marks a playing animation row and leaves the others plain") {
        val entries = animInventory().listedEntries(animFolder)
        val plain = renderInventoryPanelPixels(
            InventoryPanelState(
                folderTitle = "ANIMATIONS",
                entries = entries,
                hasInventory = true,
            ),
            1024, 512,
        )
        val playing = renderInventoryPanelPixels(
            InventoryPanelState(
                folderTitle = "ANIMATIONS",
                entries = entries,
                hasInventory = true,
                playingAnimationIds = setOf(animWaveAsset),
            ),
            1024, 512,
        )
        // The " (PLAYING)" suffix extends one row's text, so
        // the two renders must differ inside the list area —
        // and a playing set holding an id no row carries must
        // change nothing, so the mark follows the row's own
        // asset id, never any active animation.
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        val areaDiffers = (ly until ly + lh).any { y ->
            (lx until lx + lw).any { x ->
                val i = (y * 1024 + x) * 4
                plain[i] != playing[i] || plain[i + 1] != playing[i + 1] ||
                    plain[i + 2] != playing[i + 2]
            }
        }
        val unrelated = renderInventoryPanelPixels(
            InventoryPanelState(
                folderTitle = "ANIMATIONS",
                entries = entries,
                hasInventory = true,
                playingAnimationIds = setOf(walkAnim),
            ),
            1024, 512,
        )
        plain.size == playing.size && areaDiffers && plain.contentEquals(unrelated)
    }

    // --- 88. M6, step 34 — activate / deactivate our own
    // inventory gestures (docs/M6-GESTURES.md): the Gestures
    // folder's gesture items, tapped in the inventory view
    // to activate (or deactivate, when this login already
    // activated it) through a reliable ActivateGestures
    // (Low 316) carrying the item id and the asset id — or
    // a reliable DeactivateGestures (Low 317) carrying the
    // item id. The row's " (ACTIVE)" mark follows this
    // login's own record, not a grid echo — the grid sends
    // no gesture-active echo — so a refused send never
    // marks the row.
    check("gestures folder type is FT_GESTURE (21) and the gesture asset type is 21") {
        GESTURES_FOLDER_TYPE == 21 && GESTURE_ASSET_TYPE == 21
    }
    val gestureFolder = UUID.fromString("91919191-9191-9191-9191-919191919191")
    val gestureWaveAsset = UUID.fromString("92929292-9292-9292-9292-929292929292")
    val gestureWaveItem = UUID.fromString("93939393-9393-9393-9393-939393939393")
    val gestureBowAsset = UUID.fromString("94949494-9494-9494-9494-949494949494")
    val gestureBowItem = UUID.fromString("95959595-9595-9595-9595-959595959595")
    val gestureAnimItem = UUID.fromString("96969696-9696-9696-9696-969696969696")
    val gestureTextureItem = UUID.fromString("97979797-9797-9797-9797-979797979797")
    val gestureNoAssetItem = UUID.fromString("98989898-9898-9898-9898-989898989898")
    fun gestureInventory() = VrInventory.fromLogin(
        invRoot.toString(),
        listOf(invFolder(gestureFolder, "Gestures", GESTURES_FOLDER_TYPE)),
    ).withContents(
        FolderContents(
            gestureFolder,
            items = listOf(
                InventoryItem(gestureWaveItem, gestureFolder, "Wave", 21, 21, "", gestureWaveAsset),
                InventoryItem(gestureBowItem, gestureFolder, "Bow", 21, 21, "", gestureBowAsset),
                InventoryItem(gestureAnimItem, gestureFolder, "An animation", 20, 20, "", gestureWaveAsset),
                InventoryItem(gestureTextureItem, gestureFolder, "A texture", 0, 0, "", null),
                InventoryItem(gestureNoAssetItem, gestureFolder, "No asset", 21, 21, "", null),
            ),
        ),
    )
    check("gestures lists the Gestures folder's gesture items, sorted by name") {
        val found = gestures(gestureInventory())
        found.size == 2 &&
            found[0].itemId == gestureBowItem && found[0].assetId == gestureBowAsset &&
            found[0].name == "Bow" &&
            found[1].itemId == gestureWaveItem && found[1].assetId == gestureWaveAsset &&
            found[1].name == "Wave"
    }
    check("gestures is empty without a Gestures folder in the skeleton") {
        val inv = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(invFolder(invCards, "Calling Cards", 2)),
        )
        gestures(inv).isEmpty()
    }
    check("gestures is empty until the folder's contents are fetched") {
        val inv = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(invFolder(gestureFolder, "Gestures", GESTURES_FOLDER_TYPE)),
        )
        gestures(inv).isEmpty()
    }
    check("gestures excludes non-gesture asset types and null asset ids in the folder") {
        val found = gestures(gestureInventory())
        found.none { it.itemId == gestureAnimItem } &&
            found.none { it.itemId == gestureTextureItem } &&
            found.none { it.itemId == gestureNoAssetItem }
    }
    check("gesture entry labels a blank name UNNAMED GESTURE and keeps a real name") {
        GestureEntry(gestureWaveItem, gestureWaveAsset, "").label == "UNNAMED GESTURE" &&
            GestureEntry(gestureWaveItem, gestureWaveAsset, "Wave").label == "Wave"
    }
    check("gestureEntryOf returns null for a non-gesture item and for a null asset id") {
        gestureEntryOf(InventoryItem(gestureAnimItem, gestureFolder, "An animation", 20, 20, "", gestureWaveAsset)) == null &&
            gestureEntryOf(InventoryItem(gestureNoAssetItem, gestureFolder, "No asset", 21, 21, "", null)) == null &&
            gestureEntryOf(InventoryItem(gestureWaveItem, gestureFolder, "Wave", 21, 21, "", gestureWaveAsset)) ==
                GestureEntry(gestureWaveItem, gestureWaveAsset, "Wave")
    }
    check("activateGesture sends a reliable ActivateGestures with the item id and asset id") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.activateGesture(gestureWaveItem, gestureWaveAsset)
        val msg = created[0].sent.firstOrNull { it.id == Msg.ActivateGestures }
        val r = msg?.let { WireReader(it.body) }
        // AgentData (agent, then session), a u32 0, one
        // gesture, the item id, the asset id, a u32 0.
        val ok = result is RegionConnectResult.Connected && sent &&
            msg != null && msg.reliable &&
            r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.u32() == 0L && r?.u8() == 1 &&
            r?.uuid() == gestureWaveItem && r?.uuid() == gestureWaveAsset && r?.u32() == 0L
        rc.disconnect(); scope.cancel()
        ok
    }
    check("deactivateGesture sends a reliable DeactivateGestures with the item id") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.deactivateGesture(gestureWaveItem)
        val msg = created[0].sent.firstOrNull { it.id == Msg.DeactivateGestures }
        val r = msg?.let { WireReader(it.body) }
        // AgentData (agent, then session), a u32 0, one
        // gesture, the item id, a u32 0.
        val ok = result is RegionConnectResult.Connected && sent &&
            msg != null && msg.reliable &&
            r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.u32() == 0L && r?.u8() == 1 &&
            r?.uuid() == gestureWaveItem && r?.u32() == 0L
        rc.disconnect(); scope.cancel()
        ok
    }
    check("activateGesture before connect sends nothing") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val ok = !rc.activateGesture(gestureWaveItem, gestureWaveAsset) && created.isEmpty()
        scope.cancel()
        ok
    }
    check("inventory list render marks an active gesture row and leaves the others plain") {
        val entries = gestureInventory().listedEntries(gestureFolder)
        val plain = renderInventoryPanelPixels(
            InventoryPanelState(
                folderTitle = "GESTURES",
                entries = entries,
                hasInventory = true,
            ),
            1024, 512,
        )
        val active = renderInventoryPanelPixels(
            InventoryPanelState(
                folderTitle = "GESTURES",
                entries = entries,
                hasInventory = true,
                activeGestureItemIds = setOf(gestureWaveItem),
            ),
            1024, 512,
        )
        // The " (ACTIVE)" suffix extends one row's text, so
        // the two renders must differ inside the list area —
        // and an active set holding an id no row carries must
        // change nothing, so the mark follows the row's own
        // item id, never any active gesture.
        val (lx, ly, lw, lh) = formRectPx(ImPanelLayout.threadArea, 1024, 512)
        val areaDiffers = (ly until ly + lh).any { y ->
            (lx until lx + lw).any { x ->
                val i = (y * 1024 + x) * 4
                plain[i] != active[i] || plain[i + 1] != active[i + 1] ||
                    plain[i + 2] != active[i + 2]
            }
        }
        val unrelated = renderInventoryPanelPixels(
            InventoryPanelState(
                folderTitle = "GESTURES",
                entries = entries,
                hasInventory = true,
                activeGestureItemIds = setOf(walkAnim),
            ),
            1024, 512,
        )
        plain.size == active.size && areaDiffers && plain.contentEquals(unrelated)
    }

    // --- 89. M6, step 35 — mute objects from script
    // dialogs / permission requests (docs/M6-MUTE.md): the
    // MUTE button on either view mutes the object the
    // current entry comes from — this login's mute set,
    // plus a reliable UpdateMuteListEntry (Low 263,
    // muteType 2) so the grid records it — and a muted
    // object's later dialogs and requests never enqueue.
    // Muting from the permission view denies the current
    // request first (a reply, not silence); muting from
    // the dialog view dismisses without answering (the
    // dialog ignore path). The mute is by object id,
    // never by name; the local set clears on a fresh
    // login, and the seed fetch that would re-seed it
    // from the grid's list is the named follow-up.
    check("mute type for an object is 2, the trunk builder's table") {
        MUTE_TYPE_OBJECT == 2
    }
    check("mute starts empty and muting one object mutes only it") {
        val muted = VrMute.EMPTY.mute(dialogId(1))
        VrMute.EMPTY.mutedObjectIds.isEmpty() &&
            !VrMute.EMPTY.isMuted(dialogId(1)) &&
            muted.isMuted(dialogId(1)) &&
            !muted.isMuted(dialogId(2))
    }
    check("muting twice keeps one entry and unmuting removes it") {
        val muted = VrMute.EMPTY.mute(dialogId(1)).mute(dialogId(1))
        val unmuted = muted.unmute(dialogId(1))
        muted.mutedObjectIds.size == 1 &&
            unmuted.mutedObjectIds.isEmpty() &&
            unmuted.unmute(dialogId(2)) == unmuted
    }
    check("dialog withoutObject drops every dialog from that object and keeps the rest") {
        val queue = VrScriptDialogs.EMPTY
            .add(dialogIncoming(1, listOf("Yes")), 1)
            .add(dialogIncoming(2, listOf("OK")), 2)
            .add(dialogIncoming(1, listOf("No")), 3)
        val after = queue.withoutObject(dialogId(1))
        after.totalWaiting == 1 && after.current?.objectName == "Vendor 2" &&
            after.current?.seq == 2L
    }
    check("dialog withoutObject on an absent object changes nothing") {
        val queue = VrScriptDialogs.EMPTY
            .add(dialogIncoming(1, listOf("Yes")), 1)
        queue.withoutObject(dialogId(9)) == queue
    }
    check("question withoutObject drops every request from that object and keeps the rest") {
        val queue = VrScriptQuestions.EMPTY
            .add(questionIncoming(1, 0x0004), 1)
            .add(questionIncoming(2, 0x0002), 2)
            .add(questionIncoming(1, 0x0010), 3)
        val after = queue.withoutObject(questionId(1))
        after.totalWaiting == 1 && after.current?.objectName == "Vendor 2" &&
            after.current?.seq == 2L
    }
    check("question withoutObject on an absent object changes nothing") {
        val queue = VrScriptQuestions.EMPTY
            .add(questionIncoming(1, 0x0004), 1)
        queue.withoutObject(questionId(9)) == queue
    }
    check("dialog layout: MUTE hits, IGNORE still hits, the gap between them misses") {
        val entry = VrScriptDialogs.EMPTY
            .add(dialogIncoming(1, listOf("Yes", "No")), 1).current!!
        ScriptDialogPanelLayout.hitAt(0.7930f, 0.0547f, entry) == ScriptDialogPanelHit.Mute &&
            ScriptDialogPanelLayout.hitAt(0.918f, 0.0547f, entry) == ScriptDialogPanelHit.Ignore &&
            ScriptDialogPanelLayout.hitAt(0.8555f, 0.0547f, entry) == null
    }
    check("question layout: MUTE hits and GRANT / DENY still hit") {
        val entry = VrScriptQuestions.EMPTY
            .add(questionIncoming(1, 0x0004), 1).current!!
        ScriptQuestionPanelLayout.hitAt(0.7930f, 0.0547f, entry) == ScriptQuestionPanelHit.Mute &&
            ScriptQuestionPanelLayout.hitAt(0.2f, 0.675f, entry) == ScriptQuestionPanelHit.Grant &&
            ScriptQuestionPanelLayout.hitAt(0.8f, 0.675f, entry) == ScriptQuestionPanelHit.Deny &&
            ScriptQuestionPanelLayout.hitAt(0.5f, 0.0547f, entry) == null
    }
    check("muteObject sends a reliable UpdateMuteListEntry with muteType 2 and the object id + name") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.muteObject(dialogId(1), "Vendor 1")
        val msg = created[0].sent.firstOrNull { it.id == Msg.UpdateMuteListEntry }
        val r = msg?.let { WireReader(it.body) }
        // AgentData (agent, then session), the muted id,
        // the name, s32 muteType, u32 flags.
        val ok = result is RegionConnectResult.Connected && sent &&
            msg != null && msg.reliable &&
            r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.uuid() == dialogId(1) && r?.str1() == "Vendor 1" &&
            r?.s32() == 2 && r?.u32() == 0L
        rc.disconnect(); scope.cancel()
        ok
    }
    check("muteObject before connect sends nothing") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val ok = !rc.muteObject(dialogId(1), "Vendor 1") && created.isEmpty()
        scope.cancel()
        ok
    }
    check("dialog render draws MUTE teal in the top row") {
        val entry = VrScriptDialogs.EMPTY
            .add(dialogIncoming(1, listOf("YES", "NO")), 1).current!!
        val pixels = renderScriptDialogPanelPixels(ScriptDialogPanelState(entry = entry), 1024, 512)
        pixels.size == 1024 * 512 * 4 &&
            formIs(formPx(pixels, 1024, 758, 18), 45, 212, 191)
    }
    check("question render draws MUTE teal in the top row") {
        val entry = VrScriptQuestions.EMPTY
            .add(questionIncoming(1, 0x0406), 1).current!!
        val pixels = renderScriptQuestionPanelPixels(ScriptQuestionPanelState(entry = entry), 1024, 512)
        pixels.size == 1024 * 512 * 4 &&
            formIs(formPx(pixels, 1024, 758, 18), 45, 212, 191)
    }

    // --- 90. M6, step 36 — the grid mute-list seed fetch
    // (docs/M6-MUTE-SEED.md): MuteListRequest carries the
    // cached CRC, the simulator answers UseCachedMuteList
    // (seed from the cache), MuteListUpdate (an Xfer
    // download of the pipe-delimited file), or a
    // GenericMessage "emptymutelist" (seed empty) — and
    // only the file's object-type entries suppress
    // dialogs in VR. The fetch is one request → one
    // answer → at most one download; packets confirm
    // each chunk and complete only on EOF at the
    // announced size.
    val muteAgent = UUID.fromString("11111111-1111-1111-1111-111111111111")
    val muteSession = UUID.fromString("22222222-2222-2222-2222-222222222222")
    fun muteFileText(vararg lines: String) = lines.joinToString("") { "$it\n" }
    fun xferPacket0(xferId: Long, total: Int, payload: ByteArray): Incoming.SendXferPacket {
        val data = WireWriter().s32(total).bytes(payload).toByteArray()
        return Incoming.SendXferPacket(xferId, 0L, data)
    }
    fun xferPacket(xferId: Long, num: Int, payload: ByteArray, last: Boolean): Incoming.SendXferPacket {
        val packet = (num.toLong() and 0x0FFFFFFFL) or (if (last) 0x80000000L else 0L)
        return Incoming.SendXferPacket(xferId, packet, payload)
    }
    check("seed request sends a reliable MuteListRequest with agent, session and the cached CRC") {
        val fetch = MuteListFetch()
        val result = fetch.request(muteAgent, muteSession, 12345L)
        val msg = result.sends.singleOrNull()
        val r = msg?.let { WireReader(it.body) }
        fetch.state == MuteListFetch.State.REQUESTED &&
            msg != null && msg.id == Msg.MuteListRequest && msg.reliable &&
            r?.uuid() == muteAgent && r?.uuid() == muteSession && r?.u32() == 12345L
    }
    check("a second seed request while one is in flight sends nothing") {
        val fetch = MuteListFetch()
        fetch.request(muteAgent, muteSession, 0L)
        fetch.request(muteAgent, muteSession, 0L).sends.isEmpty()
    }
    check("MuteListUpdate starts an Xfer download on LL_PATH_CACHE with the announced filename") {
        val fetch = MuteListFetch()
        fetch.request(muteAgent, muteSession, 0L)
        val result = fetch.onMuteListUpdate("mutelist-123.dat")
        val msg = result.sends.singleOrNull()
        val r = msg?.let { WireReader(it.body) }
        fetch.state == MuteListFetch.State.DOWNLOADING &&
            msg != null && msg.id == Msg.RequestXfer && msg.reliable &&
            r?.u64() == 1L && r?.str1() == "mutelist-123.dat" &&
            r?.u8() == Messages.XFER_FILE_PATH_CACHE
    }
    check("a second MuteListUpdate while downloading sends nothing") {
        val fetch = MuteListFetch()
        fetch.request(muteAgent, muteSession, 0L)
        fetch.onMuteListUpdate("mutelist-123.dat")
        fetch.onMuteListUpdate("mutelist-124.dat").sends.isEmpty()
    }
    check("packets assemble the file, confirm each chunk, and complete the seed on EOF") {
        val text = muteFileText(
            "2 ${dialogId(1)} Vendor 1|0",
            "1 ${dialogId(2)} Resident Two|0",
            "0 00000000-0000-0000-0000-000000000000 Some Name|",
        )
        val bytes = text.toByteArray(Charsets.UTF_8)
        val half = bytes.size / 2
        val fetch = MuteListFetch()
        fetch.request(muteAgent, muteSession, 0L)
        fetch.onMuteListUpdate("mutelist-123.dat")
        val first = fetch.onPacket(xferPacket0(1L, bytes.size, bytes.copyOfRange(0, half)))
        val firstConfirm = first.sends.singleOrNull()
        val fr = firstConfirm?.let { WireReader(it.body) }
        val firstOk = first.seed == null && first.failed == null &&
            firstConfirm != null && firstConfirm.id == Msg.ConfirmXferPacket &&
            !firstConfirm.reliable && fr?.u64() == 1L && fr?.u32() == 0L
        val last = fetch.onPacket(xferPacket(1L, 1, bytes.copyOfRange(half, bytes.size), true))
        val lastConfirm = last.sends.singleOrNull()
        val lr = lastConfirm?.let { WireReader(it.body) }
        val seed = last.seed
        firstOk && last.failed == null && seed != null &&
            lastConfirm != null && lastConfirm.id == Msg.ConfirmXferPacket &&
            lr?.u64() == 1L && lr?.u32() == 1L &&
            seed.objectIds == setOf(dialogId(1)) && seed.entries.size == 3 &&
            seed.crc == MuteListCodec.crc32(bytes) && seed.rawText == text
    }
    check("a duplicate packet re-confirms without appending twice") {
        val text = muteFileText("2 ${dialogId(1)} Vendor 1|0")
        val bytes = text.toByteArray(Charsets.UTF_8)
        val fetch = MuteListFetch()
        fetch.request(muteAgent, muteSession, 0L)
        fetch.onMuteListUpdate("mutelist-123.dat")
        fetch.onPacket(xferPacket0(1L, bytes.size, bytes))
        val dup = fetch.onPacket(xferPacket0(1L, bytes.size, bytes))
        val confirm = dup.sends.singleOrNull()
        val r = confirm?.let { WireReader(it.body) }
        val dupOk = dup.seed == null && dup.failed == null &&
            confirm != null && confirm.id == Msg.ConfirmXferPacket &&
            r?.u64() == 1L && r?.u32() == 0L
        val last = fetch.onPacket(xferPacket(1L, 1, byteArrayOf(), true))
        dupOk && last.seed?.rawText == text && last.seed.objectIds == setOf(dialogId(1))
    }
    check("an out-of-order packet fails the fetch and a later request starts clean") {
        val fetch = MuteListFetch()
        fetch.request(muteAgent, muteSession, 0L)
        fetch.onMuteListUpdate("mutelist-123.dat")
        val bad = fetch.onPacket(xferPacket(1L, 1, byteArrayOf(1, 2, 3), false))
        val again = fetch.request(muteAgent, muteSession, 0L)
        bad.seed == null && bad.failed != null &&
            fetch.state == MuteListFetch.State.REQUESTED &&
            again.sends.singleOrNull()?.id == Msg.MuteListRequest
    }
    check("a packet for another xfer id is ignored") {
        val text = muteFileText("2 ${dialogId(1)} Vendor 1|0")
        val bytes = text.toByteArray(Charsets.UTF_8)
        val fetch = MuteListFetch()
        fetch.request(muteAgent, muteSession, 0L)
        fetch.onMuteListUpdate("mutelist-123.dat")
        val stray = fetch.onPacket(xferPacket(99L, 0, bytes, true))
        val real = fetch.onPacket(xferPacket0(1L, bytes.size, bytes))
        stray.sends.isEmpty() && stray.seed == null && stray.failed == null &&
            real.seed == null && fetch.state == MuteListFetch.State.DOWNLOADING
    }
    check("a simulator abort fails the download and a later request starts clean") {
        val fetch = MuteListFetch()
        fetch.request(muteAgent, muteSession, 0L)
        fetch.onMuteListUpdate("mutelist-123.dat")
        val aborted = fetch.onAbort(1L)
        val again = fetch.request(muteAgent, muteSession, 0L)
        aborted.seed == null && aborted.failed != null &&
            fetch.state == MuteListFetch.State.REQUESTED &&
            again.sends.singleOrNull()?.id == Msg.MuteListRequest
    }
    check("a truncated download fails without a seed") {
        val fetch = MuteListFetch()
        fetch.request(muteAgent, muteSession, 0L)
        fetch.onMuteListUpdate("mutelist-123.dat")
        // Packet 0 announces 10 bytes, carries 5, and claims EOF.
        val data = WireWriter().s32(10).bytes("01234".toByteArray(Charsets.UTF_8)).toByteArray()
        val done = fetch.onPacket(Incoming.SendXferPacket(1L, 0x80000000L, data))
        done.seed == null && done.failed != null && fetch.state == MuteListFetch.State.IDLE
    }
    check("UseCachedMuteList seeds from the cache without any send") {
        val text = muteFileText("2 ${dialogId(1)} Vendor 1|0", "2 ${dialogId(2)} Vendor 2|0")
        val cached = CachedMuteList(text, 777L)
        val fetch = MuteListFetch()
        fetch.request(muteAgent, muteSession, 777L)
        val result = fetch.onUseCached(cached)
        result.sends.isEmpty() && result.failed == null &&
            result.seed?.objectIds == setOf(dialogId(1), dialogId(2)) &&
            result.seed?.crc == 777L && result.seed?.rawText == text
    }
    check("UseCachedMuteList with no cache seeds empty") {
        val fetch = MuteListFetch()
        fetch.request(muteAgent, muteSession, 0L)
        val result = fetch.onUseCached(null)
        result.sends.isEmpty() && result.seed?.objectIds?.isEmpty() == true &&
            result.seed?.crc == 0L && result.seed?.rawText == ""
    }
    check("emptymutelist seeds empty, only while requested") {
        val fetch = MuteListFetch()
        val stray = fetch.onEmptyList()
        fetch.request(muteAgent, muteSession, 0L)
        val result = fetch.onEmptyList()
        stray.seed == null && stray.sends.isEmpty() &&
            result.seed?.objectIds?.isEmpty() == true && result.seed?.crc == 0L
    }
    check("withSeeded merges without unmuting and seeding empty changes nothing") {
        val muted = VrMute.EMPTY.mute(dialogId(1))
        val seeded = muted.withSeeded(setOf(dialogId(1), dialogId(2)))
        val again = seeded.withSeeded(emptySet())
        seeded.isMuted(dialogId(1)) && seeded.isMuted(dialogId(2)) &&
            seeded.mutedObjectIds.size == 2 && again == seeded
    }
    check("the mute file codec parses object, resident and by-name lines and skips malformed ones") {
        val text = muteFileText(
            "2 ${dialogId(1)} Vendor 1|0",
            "1 ${dialogId(2)} Resident Two|0",
            "0 00000000-0000-0000-0000-000000000000 Some Name|",
            "garbage line with no fields",
            "9 ${dialogId(3)} Unknown Type|0",
        )
        val entries = MuteListCodec.parse(text)
        entries.size == 4 &&
            entries[0].type == app.linkpoint.core.model.MuteType.OBJECT &&
            entries[0].name == "Vendor 1" &&
            entries[1].type == app.linkpoint.core.model.MuteType.AGENT &&
            entries[2].type == app.linkpoint.core.model.MuteType.BY_NAME &&
            entries[2].id == MuteListCodec.NULL_UUID &&
            entries[3].type == app.linkpoint.core.model.MuteType.BY_NAME &&
            MuteListCodec.crc32(byteArrayOf()) == 0L
    }
    check("connect sends MuteListRequest with the stored CRC right after CONNECTED") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val store = InMemoryMuteCacheStore()
        store.save(muteAgent, muteFileText("2 ${dialogId(1)} Vendor 1|0"), 999L)
        val rc = RegionConnect(feedSession(), scope, connectFactory(created), muteCacheStore = store)
        val result = runBlocking { rc.connect(connectFacts()) }
        val msg = created[0].sent.firstOrNull { it.id == Msg.MuteListRequest }
        val r = msg?.let { WireReader(it.body) }
        val ok = result is RegionConnectResult.Connected && msg != null && msg.reliable &&
            r?.uuid() == muteAgent && r?.uuid() == muteSession && r?.u32() == 999L
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect with no cache sends MuteListRequest with CRC 0") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val msg = created[0].sent.firstOrNull { it.id == Msg.MuteListRequest }
        val r = msg?.let { WireReader(it.body) }
        // AgentData (agent, then session) precedes the CRC.
        val ok = result is RegionConnectResult.Connected && msg != null &&
            r?.uuid() == muteAgent && r?.uuid() == muteSession && r?.u32() == 0L
        rc.disconnect(); scope.cancel()
        ok
    }
    check("the full download through the connect seeds the listener and saves the cache") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val store = InMemoryMuteCacheStore()
        val seeded = mutableListOf<app.linkpoint.quest.xr.MuteListSeed>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            muteCacheStore = store, onMuteListSeeded = { seeded += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        val text = muteFileText("2 ${dialogId(1)} Vendor 1|0")
        val bytes = text.toByteArray(Charsets.UTF_8)
        val half = bytes.size / 2
        created[0].emitReceived(
            Msg.MuteListUpdate,
            Messages.muteListUpdate(muteAgent, "mutelist-123.dat").body,
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val xfer = created[0].sent.firstOrNull { it.id == Msg.RequestXfer }
        val xr = xfer?.let { WireReader(it.body) }
        val xferOk = xr?.u64() == 1L && xr?.str1() == "mutelist-123.dat"
        created[0].emitReceived(
            Msg.SendXferPacket,
            Messages.sendXferPacket(1L, 0, bytes.copyOfRange(0, half), false, bytes.size).body,
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        created[0].emitReceived(
            Msg.SendXferPacket,
            Messages.sendXferPacket(1L, 1, bytes.copyOfRange(half, bytes.size), true).body,
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val saved = store.load(muteAgent)
        val ok = result is RegionConnectResult.Connected && xferOk &&
            seeded.singleOrNull()?.objectIds == setOf(dialogId(1)) &&
            saved?.rawText == text && saved?.crc == MuteListCodec.crc32(bytes)
        rc.disconnect(); scope.cancel()
        ok
    }
    check("UseCachedMuteList through the connect seeds from the store without a download") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val store = InMemoryMuteCacheStore()
        val text = muteFileText("2 ${dialogId(1)} Vendor 1|0")
        store.save(muteAgent, text, 4242L)
        val seeded = mutableListOf<app.linkpoint.quest.xr.MuteListSeed>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            muteCacheStore = store, onMuteListSeeded = { seeded += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.UseCachedMuteList,
            Messages.useCachedMuteList(muteAgent).body,
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            created[0].sent.none { it.id == Msg.RequestXfer } &&
            seeded.singleOrNull()?.objectIds == setOf(dialogId(1)) &&
            seeded.singleOrNull()?.crc == 4242L
        rc.disconnect(); scope.cancel()
        ok
    }
    check("emptymutelist through the connect seeds empty") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val seeded = mutableListOf<app.linkpoint.quest.xr.MuteListSeed>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            onMuteListSeeded = { seeded += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.GenericMessage,
            Messages.genericMessage(muteAgent, muteSession, "emptymutelist").body,
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            seeded.singleOrNull()?.objectIds?.isEmpty() == true
        rc.disconnect(); scope.cancel()
        ok
    }

    // --- 91. M6, step 37 — the mute-list view + unmute
    // (docs/M6-MUTE-LIST.md): the inventory view gains a
    // MUTED button (bottom-left of BACK, badged with the
    // muted count) that opens the muted-object list — one
    // row per muted object, by name, with the grid's name
    // or an "Object <hex>" fallback — and a row opens the
    // detail (name, full id, synced or local-only) with
    // UNMUTE riding a reliable RemoveMuteListEntry (Low
    // 264). The unmute removes locally only when the grid
    // send succeeds: a failed send keeps the mute, because
    // the grid would re-seed it on the next login anyway.
    check("mute rows sort by name case-insensitively, then by id") {
        val ids = setOf(dialogId(2), dialogId(1), dialogId(3))
        val names = mapOf(
            dialogId(1) to "banana",
            dialogId(2) to "Apple",
            dialogId(3) to "apple",
        )
        val rows = listedMuteRows(ids, names, emptySet())
        rows.map { it.id } == listOf(dialogId(2), dialogId(3), dialogId(1)) &&
            rows.all { it.synced }
    }
    check("a muted object with no name reads Object plus its first 8 hex") {
        val rows = listedMuteRows(setOf(dialogId(1)), emptyMap(), emptySet())
        rows.singleOrNull()?.displayName == "Object 44444444" &&
            rows.singleOrNull()?.name == ""
    }
    check("names with no muted id list nothing and unsynced rides the row") {
        val rows = listedMuteRows(
            setOf(dialogId(1)),
            mapOf(dialogId(1) to "Vendor 1", dialogId(9) to "Stranger"),
            setOf(dialogId(1)),
        )
        rows.size == 1 && rows[0].id == dialogId(1) && !rows[0].synced &&
            listedMuteRows(setOf(dialogId(2)), mapOf(dialogId(2) to "Vendor 2"), emptySet())
                .singleOrNull()?.synced == true
    }
    check("an empty set lists nothing") {
        listedMuteRows(emptySet(), mapOf(dialogId(1) to "Vendor 1"), emptySet()).isEmpty()
    }
    check("mute list layout: rows hit, BACK hits, the gap misses") {
        MuteListPanelLayout.hitAt(0.5f, 0.1211f) == MuteListPanelHit.Row(0) &&
            MuteListPanelLayout.hitAt(0.5f, 0.5f) == MuteListPanelHit.Row(7) &&
            MuteListPanelLayout.hitAt(0.5f, 0.8086f) == MuteListPanelHit.Back &&
            MuteListPanelLayout.hitAt(0.5f, 0.65f) == null &&
            MuteListPanelLayout.hitAt(Float.NaN, 0.5f) == null
    }
    check("mute detail layout: UNMUTE hits, BACK hits, the gap misses") {
        MuteListDetailLayout.hitAt(0.5f, 0.6758f) == MuteListDetailHit.Unmute &&
            MuteListDetailLayout.hitAt(0.5f, 0.8086f) == MuteListDetailHit.Back &&
            MuteListDetailLayout.hitAt(0.5f, 0.6f) == null &&
            MuteListDetailLayout.hitAt(Float.NaN, 0.5f) == null
    }
    check("inventory layout: MUTED hits bottom-left, BACK and rows still hit") {
        InventoryPanelLayout.hitAt(0.1641f, 0.8086f) == InventoryPanelHit.Muted &&
            InventoryPanelLayout.hitAt(0.5f, 0.8086f) == InventoryPanelHit.Back &&
            InventoryPanelLayout.hitAt(0.5f, 0.1211f) == InventoryPanelHit.EntryRow(0) &&
            InventoryPanelLayout.hitAt(0.5f, 0.65f) == null
    }
    check("inventory render draws MUTED teal bottom-left with its count badge") {
        val pixels = renderInventoryPanelPixels(
            InventoryPanelState(hasInventory = true, mutedCount = 2), 1024, 512,
        )
        pixels.size == 1024 * 512 * 4 &&
            formIs(formPx(pixels, 1024, 70, 414), 45, 212, 191)
    }
    check("mute list render draws the empty hint and UNMUTE teal on the detail") {
        val empty = renderMuteListPanelPixels(
            MuteListPanelState(mode = MuteListPanelMode.LIST), 1024, 512,
        )
        val row = MutedObjectRow(dialogId(1), "Vendor 1")
        val detail = renderMuteListPanelPixels(
            MuteListPanelState(mode = MuteListPanelMode.DETAIL, row = row), 1024, 512,
        )
        empty.size == 1024 * 512 * 4 && detail.size == 1024 * 512 * 4 &&
            formIs(formPx(detail, 1024, 420, 346), 45, 212, 191)
    }
    check("unmuteObject sends a reliable RemoveMuteListEntry with the object id + name") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.unmuteObject(dialogId(1), "Vendor 1")
        val msg = created[0].sent.firstOrNull { it.id == Msg.RemoveMuteListEntry }
        val r = msg?.let { WireReader(it.body) }
        // AgentData (agent, then session), the muted id, the name.
        val ok = result is RegionConnectResult.Connected && sent &&
            msg != null && msg.reliable &&
            r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.uuid() == dialogId(1) && r?.str1() == "Vendor 1"
        rc.disconnect(); scope.cancel()
        ok
    }
    check("unmuteObject before connect sends nothing") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val ok = !rc.unmuteObject(dialogId(1), "Vendor 1") && created.isEmpty()
        scope.cancel()
        ok
    }

    // --- 92. M6, step 38 — delete inventory items from VR
    // (docs/M6-INVENTORY.md): DELETE on the inventory
    // view's bottom row (right of BACK, the mirror of
    // MUTED) latches the delete arm; a tap on an item row
    // marks it pending, a second tap on the same row
    // deletes it through a reliable RemoveInventoryItem
    // (Low 270 — the flat viewer's own delete route), and
    // the local record drops only when the send returns
    // true. A tap on a different row re-targets, a folder
    // tap or BACK clears the pending mark, and closing the
    // view or a fresh login disarms outright.
    check("delete arm starts disarmed with nothing pending") {
        val arm = InventoryDelete.EMPTY
        !arm.armed && arm.pendingId == null
    }
    check("DELETE toggles the arm and a re-arm clears the pending mark") {
        val armed = InventoryDelete.EMPTY.toggleArmed()
        val (marked, _) = armed.tap(invItemZebra)
        val rearmed = marked.toggleArmed()
        val disarmed = rearmed.toggleArmed()
        armed.armed && marked.pendingId == invItemZebra &&
            !rearmed.armed && rearmed.pendingId == null &&
            disarmed.armed && disarmed.pendingId == null
    }
    check("a tap while disarmed is not a delete tap") {
        val (next, tap) = InventoryDelete.EMPTY.tap(invItemZebra)
        tap is InventoryDeleteTap.NotArmed && next == InventoryDelete.EMPTY
    }
    check("first tap marks the item pending, a second tap on it confirms") {
        val armed = InventoryDelete.EMPTY.toggleArmed()
        val (marked, first) = armed.tap(invItemZebra)
        val (_, second) = marked.tap(invItemZebra)
        first is InventoryDeleteTap.FirstTap &&
            (first as InventoryDeleteTap.FirstTap).itemId == invItemZebra &&
            marked.pendingId == invItemZebra &&
            second is InventoryDeleteTap.Confirm &&
            (second as InventoryDeleteTap.Confirm).itemId == invItemZebra
    }
    check("a tap on a different item re-targets instead of confirming") {
        val armed = InventoryDelete.EMPTY.toggleArmed()
        val (marked, _) = armed.tap(invItemZebra)
        val (retargeted, second) = marked.tap(invItemApple)
        val (_, third) = retargeted.tap(invItemZebra)
        second is InventoryDeleteTap.FirstTap &&
            (second as InventoryDeleteTap.FirstTap).itemId == invItemApple &&
            retargeted.pendingId == invItemApple &&
            third is InventoryDeleteTap.FirstTap &&
            (third as InventoryDeleteTap.FirstTap).itemId == invItemZebra
    }
    check("BACK clears the pending mark but keeps the arm; disarm clears both") {
        val armed = InventoryDelete.EMPTY.toggleArmed()
        val (marked, _) = armed.tap(invItemZebra)
        val backed = marked.clearPending()
        backed.armed && backed.pendingId == null &&
            marked.disarm() == InventoryDelete.EMPTY
    }
    check("withoutItem drops only that item from its folder") {
        val merged = invMerged()
        val dropped = merged.withoutItem(invItemZebra)
        dropped.state.items[invRoot]?.map { it.id } == listOf(invItemApple) &&
            dropped.folders.size == merged.folders.size &&
            invRoot in dropped.state.loaded &&
            dropped.state.items[invRoot]?.size == 1
    }
    check("withoutItem with an unknown id changes nothing") {
        val merged = invMerged()
        merged.withoutItem(dialogId(9)) == merged
    }
    check("inventory layout: DELETE hits bottom-right, MUTED BACK and rows still hit") {
        InventoryPanelLayout.hitAt(0.8360f, 0.8086f) == InventoryPanelHit.Delete &&
            InventoryPanelLayout.hitAt(0.1641f, 0.8086f) == InventoryPanelHit.Muted &&
            InventoryPanelLayout.hitAt(0.5f, 0.8086f) == InventoryPanelHit.Back &&
            InventoryPanelLayout.hitAt(0.5f, 0.1211f) == InventoryPanelHit.EntryRow(0) &&
            InventoryPanelLayout.hitAt(0.5f, 0.65f) == null
    }
    check("inventory render draws DELETE teal bottom-right, lit while armed") {
        val plain = renderInventoryPanelPixels(
            InventoryPanelState(hasInventory = true), 1024, 512,
        )
        val armed = renderInventoryPanelPixels(
            InventoryPanelState(hasInventory = true, deleteArmed = true), 1024, 512,
        )
        plain.size == 1024 * 512 * 4 && armed.size == 1024 * 512 * 4 &&
            formIs(formPx(plain, 1024, 856, 414), 45, 212, 191) &&
            formIs(formPx(armed, 1024, 856, 414), 94, 234, 212)
    }
    check("removeInventoryItem sends a reliable RemoveInventoryItem with agent, session and item") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.removeInventoryItem(dialogId(1))
        val msg = created[0].sent.firstOrNull { it.id == Msg.RemoveInventoryItem }
        val r = msg?.let { WireReader(it.body) }
        // AgentData (agent, then session), count 1, the item id.
        val ok = result is RegionConnectResult.Connected && sent &&
            msg != null && msg.reliable &&
            r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.u8() == 1 && r?.uuid() == dialogId(1)
        rc.disconnect(); scope.cancel()
        ok
    }
    check("removeInventoryItem before connect sends nothing") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val ok = !rc.removeInventoryItem(dialogId(1)) && created.isEmpty()
        scope.cancel()
        ok
    }

    // --- 93. M6, step 39 — the friends list view
    // (docs/M6-FRIENDS-LIST.md): the login reply's buddy
    // list becomes a readable list with each friend's online
    // state from OnlineNotification / OfflineNotification,
    // names from the display-name cache, and a tap opening
    // that friend's IM thread — reached from the IM list's
    // FRIENDS button, bottom-left of BACK.
    check("friends fromLogin starts every buddy offline with the reply's rights") {
        val list = VrFriends.fromLogin(
            listOf(Buddy(chatOther.toString(), 1, 0), Buddy(chatOwn.toString(), 0, 3)),
        )
        list.entries.size == 2 &&
            list.entries[chatOther] == FriendEntry(chatOther, 1, 0, online = false) &&
            list.entries[chatOwn] == FriendEntry(chatOwn, 0, 3, online = false) &&
            list.onlineCount == 0
    }
    check("friends fromLogin of an empty list is EMPTY") {
        VrFriends.fromLogin(emptyList()) == VrFriends.EMPTY
    }
    check("friends fromLogin drops a malformed id and keeps the first of a repeat") {
        val list = VrFriends.fromLogin(
            listOf(
                Buddy("not-a-uuid", 1, 0),
                Buddy(chatOther.toString(), 1, 0),
                Buddy(chatOther.toString(), 7, 7),
            ),
        )
        list.entries.size == 1 &&
            list.entries[chatOther] == FriendEntry(chatOther, 1, 0, online = false)
    }
    check("friends online notice sets only the named buddy online") {
        val list = VrFriends.fromLogin(
            listOf(Buddy(chatOther.toString(), 1, 0), Buddy(chatOwn.toString(), 0, 0)),
        )
        val online = list.withOnlineStatus(Incoming.OnlineStatus(listOf(chatOther), true))
        online.entries[chatOther]?.online == true &&
            online.entries[chatOwn]?.online == false && online.onlineCount == 1
    }
    check("friends offline notice clears the named buddy and a stranger's notice changes nothing") {
        val list = VrFriends.fromLogin(listOf(Buddy(chatOther.toString(), 1, 0)))
        val online = list.withOnlineStatus(Incoming.OnlineStatus(listOf(chatOther), true))
        val off = online.withOnlineStatus(Incoming.OnlineStatus(listOf(chatOther), false))
        val stranger = off.withOnlineStatus(Incoming.OnlineStatus(listOf(dialogId(9)), true))
        off.entries[chatOther]?.online == false && off.onlineCount == 0 &&
            stranger === off && stranger.entries.size == 1
    }
    check("friends listedFriends sorts online first then by name, unresolved reads Resident") {
        val list = VrFriends.fromLogin(
            listOf(
                Buddy(chatOther.toString(), 0, 0),
                Buddy(chatOwn.toString(), 0, 0),
                Buddy(dialogId(5).toString(), 0, 0),
            ),
        ).withOnlineStatus(Incoming.OnlineStatus(listOf(dialogId(5)), true))
        val names = mapOf(chatOther to "Zebra", chatOwn to "Apple")
        val rows = list.listedFriends(names)
        rows.map { it.name } == listOf("Resident", "Apple", "Zebra") &&
            rows[0].online && !rows[1].online && !rows[2].online &&
            rows[0].id == dialogId(5)
    }
    check("friends list hit: row, BACK, and misses") {
        FriendListPanelLayout.hitAt(0.5f, 0.1211f) == FriendListPanelHit.Row(0) &&
            FriendListPanelLayout.hitAt(0.5f, 0.8086f) == FriendListPanelHit.Back &&
            FriendListPanelLayout.hitAt(0.5f, 0.65f) == null &&
            FriendListPanelLayout.hitAt(0.5f, 0.05f) == null
    }
    check("friends list render draws BACK teal and needs a positive size") {
        val pixels = renderFriendListPanelPixels(FriendListPanelState(), 1024, 512)
        pixels.size == 1024 * 512 * 4 &&
            formIs(formPx(pixels, 1024, 400, 396), 45, 212, 191) &&
            runCatching {
                renderFriendListPanelPixels(FriendListPanelState(), 0, 512)
            }.isFailure &&
            runCatching {
                renderFriendListPanelPixels(FriendListPanelState(), 1024, 0)
            }.isFailure
    }
    check("IM list render draws the FRIENDS button teal bottom-left of BACK") {
        val withButton = renderImPanelPixels(
            ImPanelState(mode = ImPanelMode.LIST, showFriendsButton = true, friendsOnline = 2),
            1024, 512,
        )
        val withoutButton = renderImPanelPixels(
            ImPanelState(mode = ImPanelMode.LIST),
            1024, 512,
        )
        withButton.size == 1024 * 512 * 4 &&
            formIs(formPx(withButton, 1024, 56, 396), 45, 212, 191) &&
            !formIs(formPx(withoutButton, 1024, 56, 396), 45, 212, 191)
    }
    check("IM layout friends button sits bottom-left of BACK without overlapping it") {
        ImPanelLayout.friendsButton.contains(0.1641f, 0.8086f) &&
            !ImPanelLayout.friendsButton.contains(0.5f, 0.8086f) &&
            !ImPanelLayout.backButton.contains(0.1641f, 0.8086f)
    }
    check("connect delivers OnlineNotification to onOnlineStatus") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val heard = java.util.concurrent.CopyOnWriteArrayList<Incoming.OnlineStatus>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            onOnlineStatus = { heard += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.OnlineNotification,
            WireWriter().u8(1).uuid(chatOther).toByteArray(),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            heard.size == 1 && heard[0].online && heard[0].ids == listOf(chatOther)
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect delivers OfflineNotification to onOnlineStatus as offline") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val heard = java.util.concurrent.CopyOnWriteArrayList<Incoming.OnlineStatus>()
        val rc = RegionConnect(
            feedSession(), scope, connectFactory(created),
            onOnlineStatus = { heard += it },
        )
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.OfflineNotification,
            WireWriter().u8(2).uuid(chatOther).uuid(chatOwn).toByteArray(),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            heard.size == 1 && !heard[0].online &&
            heard[0].ids == listOf(chatOther, chatOwn)
        rc.disconnect(); scope.cancel()
        ok
    }
    check("connect without onOnlineStatus drops presence silently") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        created[0].emitReceived(
            Msg.OnlineNotification,
            WireWriter().u8(1).uuid(chatOther).toByteArray(),
        )
        runBlocking { kotlinx.coroutines.delay(200) }
        val ok = result is RegionConnectResult.Connected &&
            rc.state == RegionConnectState.CONNECTED
        rc.disconnect(); scope.cancel()
        ok
    }
    check("login reply carries the buddy list to the friends model end to end") {
        val http = FakeHttp(HttpResponse(200, SUCCESS_XML.toByteArray(Charsets.UTF_8)))
        val binding = TrunkCoreLogin(http, "device-1", "0.1.0-M1")
        val result = binding.login(QuestLoginRequest("agni", "Test Resident", "pw-9", "last", true, true))
        val loggedIn = result as? CoreLoginResult.LoggedIn ?: return@check false
        val list = VrFriends.fromLogin(loggedIn.buddies)
        loggedIn.buddies.size == 1 &&
            list.entries.size == 1 &&
            list.entries[chatOther] == FriendEntry(chatOther, 1, 0, online = false)
    }

    // --- 94. M6, step 40 — move inventory items from VR
    // (docs/M6-INVENTORY.md): MOVE on the inventory view
    // (the band between the rows and the bottom row) latches
    // the move arm; a tap on an item row picks it up and
    // opens the folder picker; a tap on a folder there moves
    // it through a reliable MoveInventoryItem (Low 268 — the
    // flat viewer's own move route), and the local record
    // moves only when the send returns true. The trunk's
    // builder sent Stamp=true; the template, linkpoint-base
    // and LibreMetaverse all send false, so this step
    // corrects that one bool (docs/SEAM.md). BACK from the
    // picker returns with the pick standing, a folder tap or
    // BACK in the inventory view clears it, and a fresh login
    // disarms outright.
    check("move arm starts disarmed with nothing picked") {
        val arm = InventoryMove.EMPTY
        !arm.armed && arm.pendingId == null
    }
    check("MOVE toggles the arm and a re-arm clears the picked mark") {
        val armed = InventoryMove.EMPTY.toggleArmed()
        val (picked, _) = armed.tap(invItemZebra)
        val rearmed = picked.toggleArmed()
        val disarmed = rearmed.toggleArmed()
        armed.armed && picked.pendingId == invItemZebra &&
            !rearmed.armed && rearmed.pendingId == null &&
            disarmed.armed && disarmed.pendingId == null
    }
    check("a tap while disarmed is not a move tap") {
        val (next, tap) = InventoryMove.EMPTY.tap(invItemZebra)
        tap is InventoryMoveTap.NotArmed && next == InventoryMove.EMPTY
    }
    check("a tap picks the item and a tap on a different item re-targets the pick") {
        val armed = InventoryMove.EMPTY.toggleArmed()
        val (picked, first) = armed.tap(invItemZebra)
        val (retargeted, second) = picked.tap(invItemApple)
        val (_, third) = retargeted.tap(invItemZebra)
        first is InventoryMoveTap.Picked &&
            (first as InventoryMoveTap.Picked).itemId == invItemZebra &&
            picked.pendingId == invItemZebra &&
            second is InventoryMoveTap.Picked &&
            (second as InventoryMoveTap.Picked).itemId == invItemApple &&
            retargeted.pendingId == invItemApple &&
            third is InventoryMoveTap.Picked &&
            (third as InventoryMoveTap.Picked).itemId == invItemZebra
    }
    check("BACK clears the picked mark but keeps the arm; disarm clears both") {
        val armed = InventoryMove.EMPTY.toggleArmed()
        val (picked, _) = armed.tap(invItemZebra)
        val backed = picked.clearPending()
        backed.armed && backed.pendingId == null &&
            picked.disarm() == InventoryMove.EMPTY
    }
    check("moveFolders lists every folder sorted by name, never the item's own folder") {
        val rows = moveFolders(invMerged(), invItemZebra)
        rows.map { it.label } == listOf(
            "Calling Cards", "Notecards", "Objects", "Textures", "Trash",
        ) &&
            rows.none { it.folderId == invRoot } &&
            rows.map { it.folderId }.toSet().size == 5
    }
    check("moveFolders disambiguates two folders sharing a name with the parent") {
        val inv = VrInventory.fromLogin(
            invRoot.toString(),
            listOf(
                InventoryFolder(dialogId(11), invRoot, "Stuff", -1, 1),
                InventoryFolder(dialogId(12), invCards, "Stuff", -1, 1),
                invFolder(invCards, "Calling Cards", 2),
            ),
        )
        val rows = moveFolders(inv, dialogId(9))
        rows.map { it.label } == listOf("Calling Cards", "INVENTORY", "Stuff", "Stuff — in Calling Cards")
    }
    check("moveFolders on an unknown item lists every folder, the root as INVENTORY") {
        val rows = moveFolders(invMerged(), dialogId(9))
        rows.size == 6 && rows.firstOrNull { it.folderId == invRoot }?.label == "INVENTORY"
    }
    check("moveFolderPageCount pages at nine and moveFolderPageRows clamps") {
        val inv = VrInventory.fromLogin(
            invRoot.toString(),
            (1..10).map { InventoryFolder(dialogId(it), invRoot, "Folder $it", -1, 1) },
        )
        val rows = moveFolders(inv, dialogId(9))
        moveFolderPageCount(rows) == 2 &&
            moveFolderPageRows(rows, 0).size == 9 &&
            moveFolderPageRows(rows, 1).size == 2 &&
            moveFolderPageRows(rows, 5) == moveFolderPageRows(rows, 1) &&
            moveFolderPageRows(rows, -1) == moveFolderPageRows(rows, 0)
    }
    check("withMoved moves the item between two loaded folders, sorted by name") {
        val banana = InventoryItem(dialogId(7), invObjects, "Banana", 0, 0, "", null)
        val twoLoaded = invMerged().withContents(FolderContents(invObjects, emptyList(), listOf(banana)))
        val moved = twoLoaded.withMoved(invItemZebra, invObjects)
        moved.state.items[invRoot]?.map { it.id } == listOf(invItemApple) &&
            moved.state.items[invObjects]?.map { it.name } == listOf("Banana", "Zebra") &&
            invObjects in moved.state.loaded && invRoot in moved.state.loaded
    }
    check("withMoved to an unfetched folder drops it from the old folder only") {
        val moved = invMerged().withMoved(invItemZebra, invTextures)
        moved.state.items[invRoot]?.map { it.id } == listOf(invItemApple) &&
            moved.state.items[invTextures] == null
    }
    check("withMoved with an unknown item or into its own folder changes nothing") {
        val merged = invMerged()
        merged.withMoved(dialogId(9), invObjects) == merged &&
            merged.withMoved(invItemZebra, invRoot) == merged
    }
    check("inventory layout: MOVE hits the band between the rows and the bottom row") {
        InventoryPanelLayout.hitAt(0.5f, 0.7029f) == InventoryPanelHit.Move &&
            InventoryPanelLayout.hitAt(0.8360f, 0.8086f) == InventoryPanelHit.Delete &&
            InventoryPanelLayout.hitAt(0.1641f, 0.8086f) == InventoryPanelHit.Muted &&
            InventoryPanelLayout.hitAt(0.5f, 0.8086f) == InventoryPanelHit.Back &&
            InventoryPanelLayout.hitAt(0.5f, 0.1211f) == InventoryPanelHit.EntryRow(0) &&
            InventoryPanelLayout.hitAt(0.5f, 0.65f) == null &&
            InventoryPanelLayout.hitAt(0.5f, 0.75f) == null
    }
    check("inventory render draws MOVE teal in the band, lit while armed") {
        val plain = renderInventoryPanelPixels(
            InventoryPanelState(hasInventory = true), 1024, 512,
        )
        val armed = renderInventoryPanelPixels(
            InventoryPanelState(hasInventory = true, moveArmed = true), 1024, 512,
        )
        plain.size == 1024 * 512 * 4 && armed.size == 1024 * 512 * 4 &&
            formIs(formPx(plain, 1024, 512, 360), 45, 212, 191) &&
            formIs(formPx(armed, 1024, 512, 360), 94, 234, 212)
    }
    check("move-folder picker hit: row, footer, and misses") {
        MoveFolderPanelLayout.hitAt(0.5f, 0.1211f) == MoveFolderHit.FolderRow(0) &&
            MoveFolderPanelLayout.hitAt(0.1641f, 0.8086f) == MoveFolderHit.Prev &&
            MoveFolderPanelLayout.hitAt(0.5f, 0.8086f) == MoveFolderHit.Back &&
            MoveFolderPanelLayout.hitAt(0.8360f, 0.8086f) == MoveFolderHit.Next &&
            MoveFolderPanelLayout.hitAt(0.5f, 0.65f) == null &&
            MoveFolderPanelLayout.hitAt(0.5f, 0.05f) == null
    }
    check("move-folder picker render draws BACK teal and needs a positive size") {
        val pixels = renderMoveFolderPanelPixels(MoveFolderPanelState(), 1024, 512)
        pixels.size == 1024 * 512 * 4 &&
            formIs(formPx(pixels, 1024, 512, 414), 45, 212, 191) &&
            runCatching {
                renderMoveFolderPanelPixels(MoveFolderPanelState(), 0, 512)
            }.isFailure &&
            runCatching {
                renderMoveFolderPanelPixels(MoveFolderPanelState(), 1024, 0)
            }.isFailure
    }
    check("moveInventoryItem sends a reliable MoveInventoryItem with Stamp false") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val result = runBlocking { rc.connect(connectFacts()) }
        val sent = rc.moveInventoryItem(dialogId(1), invCards)
        val msg = created[0].sent.firstOrNull { it.id == Msg.MoveInventoryItem }
        val r = msg?.let { WireReader(it.body) }
        // AgentData (agent, then session), Stamp 0, count 1,
        // the item id, the folder id, an empty new name
        // (str1 writes the length + the NUL, so 1 byte of
        // length for the empty name).
        val ok = result is RegionConnectResult.Connected && sent &&
            msg != null && msg.reliable &&
            r?.uuid() == UUID.fromString("11111111-1111-1111-1111-111111111111") &&
            r?.uuid() == UUID.fromString("22222222-2222-2222-2222-222222222222") &&
            r?.u8() == 0 && r?.u8() == 1 && r?.uuid() == dialogId(1) &&
            r?.uuid() == invCards && r?.u8() == 1
        rc.disconnect(); scope.cancel()
        ok
    }
    check("moveInventoryItem before connect sends nothing") {
        val created = mutableListOf<FakeRegionCircuit>()
        val scope = connectScope()
        val rc = RegionConnect(feedSession(), scope, connectFactory(created))
        val ok = !rc.moveInventoryItem(dialogId(1), invCards) && created.isEmpty()
        scope.cancel()
        ok
    }
    check("Messages.moveInventoryItem writes Stamp false at the template's byte") {
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        val session = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val out = Messages.moveInventoryItem(agent, session, dialogId(1), invCards)
        // 16 + 16 agent/session, 1 Stamp, 1 count, 16 + 16
        // item/folder, 2 for the empty name (str1 length + NUL).
        out.id == Msg.MoveInventoryItem && out.reliable &&
            out.body.size == 68 && out.body[32] == 0.toByte()
    }

    println()
    println("ProbeHarness: $passed checks, $failed failures")
    if (failed > 0) {
        println("Failures:")
        failures.forEach { println("  - $it") }
        kotlin.system.exitProcess(1)
    }
}

/** [Http] fake for the login-binding checks: returns one canned response and records the request. */
private class FakeHttp(var next: HttpResponse) : Http {
    var lastUrl: String? = null
    var lastBody: String? = null
    var calls = 0

    override suspend fun get(url: String, headers: Map<String, String>, timeoutMs: Int): HttpResponse =
        throw UnsupportedOperationException("FakeHttp only speaks POST (login)")

    override suspend fun post(
        url: String,
        body: ByteArray,
        contentType: String,
        headers: Map<String, String>,
        timeoutMs: Int,
    ): HttpResponse {
        calls++
        lastUrl = url
        lastBody = body.toString(Charsets.UTF_8)
        return next
    }
}

/**
 * [Http] fake for the caps environment checks: one canned seed
 * response (the caps map) and one canned environment response,
 * with the requests recorded. [gateEnv] holds the environment
 * GET open until completed, so a test can disconnect mid-fetch.
 */
private class FakeCapsHttp(
    var seedResponse: HttpResponse,
    var envResponse: HttpResponse,
    var gateEnv: CompletableDeferred<Unit>? = null,
) : Http {
    var seedCalls = 0
    var envCalls = 0
    var lastSeedUrl: String? = null
    var lastSeedBody: String? = null
    var lastEnvUrl: String? = null
    var lastEnvHeaders: Map<String, String>? = null

    override suspend fun get(url: String, headers: Map<String, String>, timeoutMs: Int): HttpResponse {
        envCalls++
        lastEnvUrl = url
        lastEnvHeaders = headers
        gateEnv?.await()
        return envResponse
    }

    override suspend fun post(
        url: String,
        body: ByteArray,
        contentType: String,
        headers: Map<String, String>,
        timeoutMs: Int,
    ): HttpResponse {
        // A POST that is not the seed fetch is the event queue's
        // long-poll (M6 step 20): the real sim holds it 20–30 s,
        // but this fake used to answer it instantly with the seed
        // caps — the queue then spun with no suspension, each poll
        // counting as another seed call, which starved the caps /
        // environment jobs and broke the seedCalls == 1 assertion
        // in the GetMesh2 check. Answer the trunk's poll-timeout
        // (499) after a short pause instead, and do not count it
        // as a seed call — the queue paces, the caps map stays exact.
        if (!url.endsWith("/seed")) {
            kotlinx.coroutines.delay(50)
            return HttpResponse(499, ByteArray(0))
        }
        seedCalls++
        lastSeedUrl = url
        lastSeedBody = body.toString(Charsets.UTF_8)
        return seedResponse
    }
}

/**
 * [Http] fake for the event-queue checks (M6 step 20): one canned
 * seed response (the caps map) for any URL ending in "/seed", and
 * a queue of canned event-queue responses for the EventQueueGet
 * URL — each poll takes the next one, and an empty queue answers
 * 499 (the trunk's poll-timeout) after a short pause, so the
 * long-poll paces instead of spinning. The environment GET never
 * runs here (the seed caps carry no ExtEnvironment), so it
 * answers 404.
 */
private class FakeQueueHttp(
    var seedResponse: HttpResponse,
    var eqResponses: ArrayDeque<HttpResponse> = ArrayDeque(),
) : Http {
    var seedCalls = 0
    var eqCalls = 0

    override suspend fun get(url: String, headers: Map<String, String>, timeoutMs: Int): HttpResponse =
        HttpResponse(404, ByteArray(0))

    override suspend fun post(
        url: String,
        body: ByteArray,
        contentType: String,
        headers: Map<String, String>,
        timeoutMs: Int,
    ): HttpResponse {
        if (url.endsWith("/seed")) {
            seedCalls++
            return seedResponse
        }
        eqCalls++
        val next = eqResponses.removeFirstOrNull()
        if (next != null) return next
        kotlinx.coroutines.delay(50)
        return HttpResponse(499, ByteArray(0))
    }
}

/**
 * [Http] fake for the worn-mesh checks: every mesh GET returns
 * the one canned asset, with the requests recorded.
 */
private class FakeMeshHttp(var meshResponse: HttpResponse) : Http {
    var meshCalls = 0
    var lastMeshUrl: String? = null
    var lastMeshHeaders: Map<String, String>? = null

    override suspend fun get(url: String, headers: Map<String, String>, timeoutMs: Int): HttpResponse {
        meshCalls++
        lastMeshUrl = url
        lastMeshHeaders = headers
        return meshResponse
    }

    override suspend fun post(
        url: String,
        body: ByteArray,
        contentType: String,
        headers: Map<String, String>,
        timeoutMs: Int,
    ): HttpResponse = throw UnsupportedOperationException("FakeMeshHttp only speaks GET (mesh)")
}

/** [Http] fake whose GET waits for [gate] — lets a check hold a download PENDING deterministically. */
private class GatedMeshHttp(
    var meshResponse: HttpResponse,
    val gate: kotlinx.coroutines.CompletableDeferred<Unit> = kotlinx.coroutines.CompletableDeferred(),
) : Http {
    var meshCalls = 0
    var lastMeshUrl: String? = null
    var lastMeshHeaders: Map<String, String>? = null

    override suspend fun get(url: String, headers: Map<String, String>, timeoutMs: Int): HttpResponse {
        meshCalls++
        lastMeshUrl = url
        lastMeshHeaders = headers
        gate.await()
        return meshResponse
    }

    override suspend fun post(
        url: String,
        body: ByteArray,
        contentType: String,
        headers: Map<String, String>,
        timeoutMs: Int,
    ): HttpResponse = throw UnsupportedOperationException("GatedMeshHttp only speaks GET (mesh)")
}

/**
 * [Http] fake for the baked-texture checks: every texture GET returns
 * the one canned J2K codestream, with the requests recorded.
 */
private class FakeTextureHttp(var textureResponse: HttpResponse) : Http {
    var textureCalls = 0
    var lastTextureUrl: String? = null
    var lastTextureHeaders: Map<String, String>? = null

    override suspend fun get(url: String, headers: Map<String, String>, timeoutMs: Int): HttpResponse {
        textureCalls++
        lastTextureUrl = url
        lastTextureHeaders = headers
        return textureResponse
    }

    override suspend fun post(
        url: String,
        body: ByteArray,
        contentType: String,
        headers: Map<String, String>,
        timeoutMs: Int,
    ): HttpResponse = throw UnsupportedOperationException("FakeTextureHttp only speaks GET (texture)")
}

private class GatedTextureHttp(
    var textureResponse: HttpResponse,
    val gate: kotlinx.coroutines.CompletableDeferred<Unit> = kotlinx.coroutines.CompletableDeferred(),
) : Http {
    var textureCalls = 0
    var lastTextureUrl: String? = null
    var lastTextureHeaders: Map<String, String>? = null

    override suspend fun get(url: String, headers: Map<String, String>, timeoutMs: Int): HttpResponse {
        textureCalls++
        lastTextureUrl = url
        lastTextureHeaders = headers
        gate.await()
        return textureResponse
    }

    override suspend fun post(
        url: String,
        body: ByteArray,
        contentType: String,
        headers: Map<String, String>,
        timeoutMs: Int,
    ): HttpResponse = throw UnsupportedOperationException("GatedTextureHttp only speaks GET (texture)")
}

/** [XrSessionBridge] fake for the session-attach checks: canned facts + call counts. */
private class FakeSessionBridge(
    var attachFacts: XrSessionAttachFacts,
    var beginFacts: XrSessionCallFacts = XrSessionCallFacts(true, "", null, null),
    var endFacts: XrSessionCallFacts = XrSessionCallFacts(true, "", null, null),
    var detachFacts: XrSessionCallFacts = XrSessionCallFacts(true, "", null, null),
) : XrSessionBridge {
    var attachCalls = 0
    var beginCalls = 0
    var endCalls = 0
    var detachCalls = 0

    override fun attach(): XrSessionAttachFacts {
        attachCalls++
        return attachFacts
    }

    override fun begin(): XrSessionCallFacts {
        beginCalls++
        return beginFacts
    }

    override fun end(): XrSessionCallFacts {
        endCalls++
        return endFacts
    }

    override fun detach(): XrSessionCallFacts {
        detachCalls++
        return detachFacts
    }
}

/** [XrSwapchainBridge] fake for the swapchain checks: canned facts + call counts. */
private class FakeSwapchainBridge(
    var createFacts: XrSwapchainFacts,
    var destroyFacts: XrSwapchainCallFacts = XrSwapchainCallFacts(true, "", null, null),
    var acquireFacts: XrSwapchainCallFacts = XrSwapchainCallFacts(true, "", 0, null),
    var waitFacts: XrSwapchainCallFacts = XrSwapchainCallFacts(true, "", null, null),
    var releaseFacts: XrSwapchainCallFacts = XrSwapchainCallFacts(true, "", null, null),
    var imageHandleValue: Long = 0L,
    var swapchainHandleValue: Long = 0L,
) : XrSwapchainBridge {
    var createCalls = 0
    var destroyCalls = 0
    var acquireCalls = 0
    var waitCalls = 0
    var releaseCalls = 0
    var acquireViews = mutableListOf<Int>()
    var waitViews = mutableListOf<Int>()
    var releaseViews = mutableListOf<Int>()

    override fun create(): XrSwapchainFacts {
        createCalls++
        return createFacts
    }

    override fun destroy(): XrSwapchainCallFacts {
        destroyCalls++
        return destroyFacts
    }

    override fun acquire(viewIndex: Int): XrSwapchainCallFacts {
        acquireCalls++
        acquireViews += viewIndex
        return acquireFacts
    }

    override fun wait(viewIndex: Int): XrSwapchainCallFacts {
        waitCalls++
        waitViews += viewIndex
        return waitFacts
    }

    override fun release(viewIndex: Int): XrSwapchainCallFacts {
        releaseCalls++
        releaseViews += viewIndex
        return releaseFacts
    }

    override fun imageHandle(viewIndex: Int, imageIndex: Int): Long = imageHandleValue

    override fun swapchainHandle(viewIndex: Int): Long = swapchainHandleValue
}

/** [XrQuadBridge] fake for the panel checks: canned facts + call counts. */
private class FakeQuadBridge(
    var createFacts: XrQuadFacts = XrQuadFacts(
        XrQuadKind.CREATED, 1024, 512, 43, 3, "", null,
    ),
    var destroyFacts: XrQuadCallFacts = XrQuadCallFacts(true, "", null, null, null),
    var acquireFacts: XrQuadCallFacts = XrQuadCallFacts(true, "", 1, null, null),
    var swapchainHandleValue: Long = 0L,
) : XrQuadBridge {
    var createCalls = 0
    var destroyCalls = 0
    var acquireCalls = 0
    var acquireWithPixelsCalls = 0
    var lastPixelsSize: Int? = null
    var lastCreateWidth: Int? = null
    var lastCreateHeight: Int? = null

    override fun create(width: Int, height: Int): XrQuadFacts {
        createCalls++
        lastCreateWidth = width
        lastCreateHeight = height
        return createFacts
    }

    override fun destroy(): XrQuadCallFacts {
        destroyCalls++
        return destroyFacts
    }

    override fun acquireFilledImage(): XrQuadCallFacts {
        acquireCalls++
        return acquireFacts
    }

    override fun acquireFilledImageWithPixels(pixels: ByteArray): XrQuadCallFacts {
        acquireWithPixelsCalls++
        lastPixelsSize = pixels.size
        return acquireFacts
    }

    override fun swapchainHandle(): Long = swapchainHandleValue
}

/** [XrFilamentPlatformBridge] fake for the platform checks: canned facts + call counts. */
private class FakeFilamentPlatformBridge(
    var createFacts: XrFilamentPlatformFacts,
    var destroyFacts: XrFilamentPlatformCallFacts =
        XrFilamentPlatformCallFacts(true, ""),
) : XrFilamentPlatformBridge {
    var createCalls = 0
    var destroyCalls = 0

    override fun create(): XrFilamentPlatformFacts {
        createCalls++
        return createFacts
    }

    override fun destroy(): XrFilamentPlatformCallFacts {
        destroyCalls++
        return destroyFacts
    }
}

/** [XrFilamentEngineBridge] fake for the Engine checks: canned facts + call counts. */
private class FakeFilamentEngineBridge(
    var createFacts: XrFilamentEngineFacts,
    var destroyFacts: XrFilamentEngineCallFacts =
        XrFilamentEngineCallFacts(true, ""),
    var swapchainFacts: XrFilamentEngineSwapchainFacts,
    var acquiredByView: Map<Int, Int> = emptyMap(),
) : XrFilamentEngineBridge {
    var createCalls = 0
    var destroyCalls = 0
    var swapchainCalls = 0
    var destroyedPtr: Long? = null

    override fun createEngine(): XrFilamentEngineFacts {
        createCalls++
        return createFacts
    }

    override fun destroyEngine(enginePtr: Long): XrFilamentEngineCallFacts {
        destroyCalls++
        destroyedPtr = enginePtr
        return destroyFacts
    }

    override fun createSwapchain(
        enginePtr: Long,
        xrSwapchainHandle: Long,
    ): XrFilamentEngineSwapchainFacts {
        swapchainCalls++
        return swapchainFacts
    }

    override fun acquiredIndex(viewIndex: Int): Int = acquiredByView[viewIndex] ?: -1
}

/** Recording fake for the native copy bridge. */
private class FakeCopyBridge(
    var facts: XrCopyFacts = XrCopyFacts(true, XrCopyKind.COPIED, "", null),
    var failView: Int? = null,
    var failFacts: XrCopyFacts = XrCopyFacts(false, XrCopyKind.ERROR, "copy failed", null),
) : XrCopyBridge {
    data class Call(
        val viewIndex: Int,
        val imageIndex: Int,
        val pixels: ByteBuffer,
        val width: Int,
        val height: Int,
        val dstFormat: Long,
    )

    val calls = mutableListOf<Call>()

    override fun copy(
        viewIndex: Int,
        imageIndex: Int,
        pixels: ByteBuffer,
        width: Int,
        height: Int,
        dstFormat: Long,
    ): XrCopyFacts {
        calls += Call(viewIndex, imageIndex, pixels, width, height, dstFormat)
        return if (viewIndex == failView) failFacts else facts
    }
}

/** [XrFrameBridge] fake for the frame-loop checks: canned facts + call counts + event log. */
private class FakeFrameBridge(
    var waitFacts: XrFrameWaitFacts = XrFrameWaitFacts(
        XrFrameKind.OK, true, 123456789L, 13_888_889L, "", null,
    ),
    var locateFacts: XrFrameViewsFacts = goodFrameViewsFacts(),
    var beginFacts: XrFrameCallFacts = XrFrameCallFacts(true, "", null),
    var endFacts: XrFrameCallFacts = XrFrameCallFacts(true, "", null),
    var createFacts: XrFrameCallFacts = XrFrameCallFacts(true, "", null),
    var destroyFacts: XrFrameCallFacts = XrFrameCallFacts(true, "", null),
    var eventsFacts: XrFrameEventsFacts = XrFrameEventsFacts(
        XrFrameKind.OK, XrFrameSessionState.NONE, false, "", null,
    ),
    var events: MutableList<String>? = null,
    var locateOverride: ((Long) -> XrFrameViewsFacts)? = null,
    var waitOverride: (() -> XrFrameWaitFacts)? = null,
) : XrFrameBridge {
    var createCalls = 0
    var destroyCalls = 0
    var waitCalls = 0
    var beginCalls = 0
    var locateCalls = 0
    var endCalls = 0
    var pollCalls = 0
    var lastEndLeft: Int? = null
    var lastEndRight: Int? = null
    var lastEndHasLayers: Boolean? = null
    var lastEndQuad: XrFrameQuadLayer? = null
    var lastLocateTime: Long? = null

    override fun createSpaces(): XrFrameCallFacts {
        createCalls++
        events?.add("create-spaces")
        return createFacts
    }

    override fun destroySpaces(): XrFrameCallFacts {
        destroyCalls++
        events?.add("destroy-spaces")
        return destroyFacts
    }

    override fun waitFrame(): XrFrameWaitFacts {
        waitCalls++
        events?.add("wait")
        return waitOverride?.invoke() ?: waitFacts
    }

    override fun beginFrame(): XrFrameCallFacts {
        beginCalls++
        events?.add("begin")
        return beginFacts
    }

    override fun locateViews(displayTimeNs: Long): XrFrameViewsFacts {
        locateCalls++
        lastLocateTime = displayTimeNs
        events?.add("locate")
        return locateOverride?.invoke(displayTimeNs) ?: locateFacts
    }

    override fun endFrame(
        leftImageIndex: Int,
        rightImageIndex: Int,
        hasLayers: Boolean,
        quad: XrFrameQuadLayer?,
    ): XrFrameCallFacts {
        endCalls++
        lastEndLeft = leftImageIndex
        lastEndRight = rightImageIndex
        lastEndHasLayers = hasLayers
        lastEndQuad = quad
        events?.add(
            if (hasLayers) "end-layers-$leftImageIndex-$rightImageIndex" else "end-empty",
        )
        return endFacts
    }

    override fun pollEvents(): XrFrameEventsFacts {
        pollCalls++
        events?.add("poll")
        return eventsFacts
    }
}

/** [XrSampleBridge] fake for the sampling checks: canned facts + call counts. */
private class FakeSampleBridge(
    var createFacts: XrSampleCreateFacts = XrSampleCreateFacts(
        XrSampleKind.OK, "", null, true, true, true, true, "default",
    ),
    var sampleFacts: XrSampleFacts = goodSampleFacts(),
    var destroyFacts: XrFrameCallFacts = XrFrameCallFacts(true, "", null),
) : XrSampleBridge {
    var createCalls = 0
    var sampleCalls = 0
    var destroyCalls = 0
    var lastSampleTime: Long? = null
    /** The eye-capture gate the last sample call carried (docs/M5-EYE-GAZE-SKIP.md). */
    var lastSampleEye: Boolean? = null

    override fun create(): XrSampleCreateFacts {
        createCalls++
        return createFacts
    }

    override fun sample(displayTimeNs: Long, sampleEye: Boolean): XrSampleFacts {
        sampleCalls++
        lastSampleTime = displayTimeNs
        lastSampleEye = sampleEye
        return sampleFacts
    }

    override fun destroy(): XrFrameCallFacts {
        destroyCalls++
        return destroyFacts
    }
}

/** A fake face-tracker bridge for the M5 sampling checks. */
private class FakeFaceBridge(
    var createFacts: XrFaceCreateFacts = XrFaceCreateFacts(
        XrFaceKind.OK, "", null, true, true, "visual",
    ),
    var sampleFacts: XrFaceSampleFacts = goodFaceFacts(),
    var destroyFacts: XrFrameCallFacts = XrFrameCallFacts(true, "", null),
) : XrFaceBridge {
    var createCalls = 0
    var sampleCalls = 0
    var destroyCalls = 0
    var lastSampleTime: Long? = null

    override fun create(): XrFaceCreateFacts {
        createCalls++
        return createFacts
    }

    override fun sample(displayTimeNs: Long): XrFaceSampleFacts {
        sampleCalls++
        lastSampleTime = displayTimeNs
        return sampleFacts
    }

    override fun destroy(): XrFrameCallFacts {
        destroyCalls++
        return destroyFacts
    }
}

/** A well-formed face sample: valid, visual, jaw at the given weights, confidences 0.9 / 0.8. */
private fun goodFaceFacts(
    valid: Boolean = true,
    dataSource: FaceDataSource = FaceDataSource.VISUAL,
    set: Map<FaceExpression, Float> = emptyMap(),
): XrFaceSampleFacts {
    val weights = FloatArray(FaceExpression.COUNT)
    for ((expr, v) in set) weights[expr.index] = v
    return XrFaceSampleFacts(
        kind = XrFaceKind.OK,
        reason = "",
        xrResult = null,
        timestampNs = 123456789L,
        valid = valid,
        dataSource = dataSource,
        weights = weights,
        confidences = floatArrayOf(0.9f, 0.8f),
    )
}

/** A well-formed 78-field face wire (see xr_face_jni.cpp): valid, visual, confidences 0.9 / 0.8. */
private fun goodFaceWire(vararg set: Pair<FaceExpression, Float>): Array<String> {
    val fields = ArrayList<String>(FACE_WIRE_FIELD_COUNT)
    fields += "OK"
    fields += ""
    fields += ""
    fields += "123456789"
    fields += "1" // valid
    fields += "VISUAL"
    val weights = FloatArray(FaceExpression.COUNT)
    for ((expr, v) in set) weights[expr.index] = v
    for (w in weights) fields += w.toString()
    fields += "0.9" // lower-face confidence
    fields += "0.8" // upper-face confidence
    return fields.toTypedArray()
}

/** The located views the fake frame bridge returns: identity head pose, symmetric FOVs, valid flags. */
private fun goodFrameViewsFacts(): XrFrameViewsFacts = XrFrameViewsFacts(
    kind = XrFrameKind.OK,
    headPosition = doubleArrayOf(0.0, 0.0, 0.0),
    headOrientation = doubleArrayOf(0.0, 0.0, 0.0, 1.0),
    headPositionValid = true,
    headOrientationValid = true,
    views = listOf(
        XrFrameView(
            doubleArrayOf(-0.032, 0.0, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            XrCameraRig.XrFov(-0.8, 0.8, 0.8, -0.8), true, true,
        ),
        XrFrameView(
            doubleArrayOf(0.032, 0.0, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            XrCameraRig.XrFov(-0.8, 0.8, 0.8, -0.8), true, true,
        ),
    ),
    reason = "",
    xrResult = null,
)

/** A well-formed 377-field sample wire (see xr_sample_jni.cpp): gaze live, both controllers, both hands, body, touch tail. */
private fun goodSampleWire(): Array<String> {
    val fields = ArrayList<String>(SAMPLE_WIRE_FIELD_COUNT)
    fields += "OK"
    fields += ""
    fields += ""
    fields += "123456789"
    fields += "1" // gaze valid
    fields += listOf("0.0", "1.66", "0.0", "0.0", "0.0", "0.0", "1.0") // gaze pose
    for (hand in 0..1) {
        fields += "1" // grip valid
        fields += listOf("0.3", "1.2", "-0.3", "0.0", "0.0", "0.0", "1.0") // grip pose
        fields += "1" // aim valid
        fields += listOf("0.3", "1.2", "-0.3", "0.0", "0.0", "0.0", "1.0") // aim pose
        fields += "0.5" // trigger
        fields += "0.25" // grip
    }
    for (hand in 0..1) {
        fields += "1" // hand valid
        for (j in 0 until HAND_JOINT_COUNT) {
            fields += listOf("0.3", "1.2", "-0.3") // joint position
            fields += "3" // flags: position + orientation valid
        }
        fields += listOf("0.0", "0.0", "0.0", "1.0") // wrist orientation
    }
    fields += "1" // body valid
    for (i in 0 until SAMPLE_BODY_JOINTS.size) {
        fields += listOf("0.0", "0.9", "0.0", "0.0", "0.0", "0.0", "1.0") // pos + quat
        fields += "1" // valid
    }
    // M4 touch tail: left stick (0.5, -0.25) + primary + menu, right stick (-0.75, 0.25) + primary + secondary.
    fields += listOf("0.5", "-0.25", "5")
    fields += listOf("-0.75", "0.25", "3")
    return fields.toTypedArray()
}

/** A canned sample facts object for the feed checks: standing head, live controllers + hands, optional gaze / body. */
private fun goodSampleFacts(
    gazeValid: Boolean = false,
    gazeOrientation: DoubleArray = doubleArrayOf(0.0, 0.0, 0.0, 1.0),
    controllersValid: Boolean = true,
    handsValid: Boolean = true,
    bodyValid: Boolean = false,
    bodyPelvisY: Double = 0.9,
    invalidBodyJoints: Set<JointId> = emptySet(),
    leftThumbstickX: Float = 0f,
    leftThumbstickY: Float = 0f,
    leftButtons: Int = 0,
    rightThumbstickX: Float = 0f,
    rightThumbstickY: Float = 0f,
    rightButtons: Int = 0,
    leftAimPosition: DoubleArray? = null,
    leftAimOrientation: DoubleArray? = null,
    rightAimPosition: DoubleArray? = null,
    rightAimOrientation: DoubleArray? = null,
    leftTrigger: Float = 0.5f,
    rightTrigger: Float = 0.5f,
    leftGrip: Float = 0.25f,
    rightGrip: Float = 0.25f,
): XrSampleFacts {
    fun controller(
        gripX: Double,
        thumbstickX: Float,
        thumbstickY: Float,
        buttons: Int,
        aimPosition: DoubleArray? = null,
        aimOrientation: DoubleArray? = null,
        trigger: Float = 0.5f,
        grip: Float = 0.25f,
    ): XrControllerSample {
        val pose = XrSamplePose(
            doubleArrayOf(gripX, 1.2, -0.3), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            controllersValid,
        )
        val aim = XrSamplePose(
            aimPosition ?: doubleArrayOf(gripX, 1.2, -0.3),
            aimOrientation ?: doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            controllersValid,
        )
        return XrControllerSample(pose, aim, trigger, grip, thumbstickX, thumbstickY, buttons)
    }
    fun hand(wristX: Double): XrHandSample {
        // Joint 1 is the wrist, exactly at the wrist position;
        // the finger chains run forward + down from it (straight,
        // so the mapper's bends are identity — the checks here
        // are about provenance + positions, not bend values).
        val joints = (0 until HAND_JOINT_COUNT).map { j ->
            val k = j - 1
            XrHandJointSample(
                doubleArrayOf(wristX, 1.2 - 0.02 * k, -0.3 - 0.02 * k),
                handsValid, handsValid,
            )
        }
        return XrHandSample(
            handsValid, joints,
            doubleArrayOf(0.0, 0.0, 0.0, 1.0), handsValid,
        )
    }
    val bodyJoints = SAMPLE_BODY_JOINTS.associateWith { id ->
        val y = when (id) {
            JointId.PELVIS -> bodyPelvisY
            JointId.TORSO -> bodyPelvisY + 0.14
            JointId.CHEST -> bodyPelvisY + 0.28
            JointId.NECK -> bodyPelvisY + 0.52
            JointId.HEAD -> bodyPelvisY + 0.64
            else -> bodyPelvisY + 0.3
        }
        XrBodyJointSample(
            doubleArrayOf(0.0, y, 0.0), doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            bodyValid && id !in invalidBodyJoints,
        )
    }
    return XrSampleFacts(
        XrSampleKind.OK, "", null, 123456789L,
        gaze = XrSamplePose(doubleArrayOf(0.0, 1.66, 0.0), gazeOrientation, gazeValid),
        leftController = controller(-0.3, leftThumbstickX, leftThumbstickY, leftButtons, leftAimPosition, leftAimOrientation, leftTrigger, leftGrip),
        rightController = controller(0.3, rightThumbstickX, rightThumbstickY, rightButtons, rightAimPosition, rightAimOrientation, rightTrigger, rightGrip),
        leftHand = hand(-0.3),
        rightHand = hand(0.3),
        body = XrBodySample(bodyValid, bodyJoints),
    )
}

/** [RegionCircuit] fake for the region-connect checks: scripted simulator replies + call recording. */
private class FakeRegionCircuit(
    var mode: ReplyMode = ReplyMode.NORMAL,
    /** The host the connect asked for (recorded so re-enter checks can tell the neighbour apart). */
    var host: String = "",
    /** The port the connect asked for. */
    var port: Int = 0,
    /** The region handle the movement-complete answers with (one per circuit, so a re-enter lands somewhere new). */
    var movementHandle: Long = 987654321L,
    /**
     * The map blocks a MapNameRequest answers with (M6 teleport,
     * step 19), or null when the lookup goes unanswered — the
     * harness sets it for the lookup tests and leaves it null
     * for the timeout test.
     */
    var mapBlocks: List<MapBlockInfo>? = null,
) : RegionCircuit {
    enum class ReplyMode { NORMAL, SILENT, HANDSHAKE_ONLY }

    // Copy-on-write: the agent-update loop appends on its own
    // thread while the checks iterate — a synchronized list
    // throws ConcurrentModificationException there (flaky
    // failures in the full verify run, Dec 4, 2026); the
    // snapshot iterator of a copy-on-write list cannot.
    val sent = java.util.concurrent.CopyOnWriteArrayList<Outgoing>()
    private val _messages = MutableSharedFlow<Received>(extraBufferCapacity = 64)
    override val messages: SharedFlow<Received> = _messages
    private val _lost = MutableSharedFlow<Int>(extraBufferCapacity = 16)
    override val lost: SharedFlow<Int> = _lost
    @Volatile override var lastReceivedAt: Long = System.currentTimeMillis()
    var closed = false
    var startCalls = 0

    override fun start() {
        startCalls++
    }

    override fun send(msg: Outgoing) {
        sent += msg
        when (mode) {
            ReplyMode.NORMAL -> when (msg.id) {
                Msg.UseCircuitCode ->
                    emitReceived(Msg.RegionHandshake, regionHandshakeBody("Test Region", 0, 0L, 20f))
                Msg.CompleteAgentMovement ->
                    emitReceived(
                        Msg.AgentMovementComplete,
                        agentMovementCompleteBody(
                            floatArrayOf(128f, 128f, 30f), floatArrayOf(1f, 0f, 0f), movementHandle,
                        ),
                    )
                Msg.MapNameRequest ->
                    mapBlocks?.let { emitReceived(Msg.MapBlockReply, mapBlockReplyBody(it)) }
                else -> {}
            }
            ReplyMode.HANDSHAKE_ONLY -> when (msg.id) {
                Msg.UseCircuitCode ->
                    emitReceived(Msg.RegionHandshake, regionHandshakeBody("Test Region", 0, 0L, 20f))
                else -> {}
            }
            ReplyMode.SILENT -> {}
        }
    }

    /** Deliver a simulator message into the connect (also refreshes the watchdog clock). */
    fun emitReceived(id: Int, body: ByteArray) {
        lastReceivedAt = System.currentTimeMillis()
        _messages.tryEmit(Received(id, body))
    }

    override fun close() {
        closed = true
    }
}

/** A minimal RegionHandshake body (short form: no terrain block). */
private fun regionHandshakeBody(name: String, access: Int, flags: Long, water: Float): ByteArray =
    WireWriter().u32(flags).u8(access).str1(name)
        .uuid(UUID.fromString("33333333-3333-3333-3333-333333333333")).bool(false)
        .f32(water).toByteArray()

/** A minimal AgentMovementComplete body. */
private fun agentMovementCompleteBody(position: FloatArray, lookAt: FloatArray, handle: Long): ByteArray =
    WireWriter()
        .uuid(UUID.fromString("11111111-1111-1111-1111-111111111111"))
        .uuid(UUID.fromString("22222222-2222-2222-2222-222222222222"))
        .vec3(position[0], position[1], position[2])
        .vec3(lookAt[0], lookAt[1], lookAt[2])
        .u64(handle).toByteArray()

/** A minimal MapBlockReply body (agent id, flags, block count, then one block each). */
private fun mapBlockReplyBody(blocks: List<MapBlockInfo>): ByteArray {
    val w = WireWriter()
        .uuid(UUID.fromString("11111111-1111-1111-1111-111111111111"))
        .u32(0).u8(blocks.size)
    for (block in blocks) {
        w.u16(block.x).u16(block.y).str1(block.name).u8(block.access)
            .u32(block.regionFlags).u8(block.waterHeight).u8(block.agents)
            .uuid(block.mapImageId)
    }
    return w.toByteArray()
}

/** A minimal TeleportStart body (flags only). */
private fun teleportStartBody(): ByteArray =
    WireWriter().u32(0).toByteArray()

/** A minimal TeleportProgress body (agent id, flags, the simulator's status text). */
private fun teleportProgressBody(message: String): ByteArray =
    WireWriter()
        .uuid(UUID.fromString("11111111-1111-1111-1111-111111111111"))
        .u32(0).str1(message).toByteArray()

/** A minimal TeleportFailed body (agent id, the reason). */
private fun teleportFailedBody(reason: String): ByteArray =
    WireWriter()
        .uuid(UUID.fromString("11111111-1111-1111-1111-111111111111"))
        .str1(reason).toByteArray()

/** A minimal TeleportLocal body (agent id, flags, position, look direction, flags). */
private fun teleportLocalBody(position: FloatArray, lookAt: FloatArray): ByteArray =
    WireWriter()
        .uuid(UUID.fromString("11111111-1111-1111-1111-111111111111"))
        .u32(0)
        .vec3(position[0], position[1], position[2])
        .vec3(lookAt[0], lookAt[1], lookAt[2])
        .u32(0).toByteArray()

/** A minimal ChatFromSimulator body (str1 fromName, source + owner ids, sourceType, chatType, audible, position, str2 message). */
private fun chatFromSimulatorBody(
    fromName: String,
    sourceId: UUID,
    chatType: Int,
    message: String,
): ByteArray =
    WireWriter().str1(fromName).uuid(sourceId).uuid(sourceId).u8(0).u8(chatType).u8(0)
        .vec3(128f, 128f, 30f).str2(message).toByteArray()

/** A minimal ImprovedInstantMessage body (same layout `Messages.instantMessage` builds). */
private fun imBody(
    fromName: String,
    fromAgentId: UUID,
    dialog: Int,
    message: String,
): ByteArray {
    val session = UUID.fromString("22222222-2222-2222-2222-222222222222")
    val toAgentId = UUID.fromString("11111111-1111-1111-1111-111111111111")
    return WireWriter().uuid(fromAgentId).uuid(session)
        .bool(false).uuid(toAgentId).u32(0).uuid(UUID(0, 0))
        .vec3(0f, 0f, 0f).u8(0).u8(dialog)
        .uuid(Messages.imSessionId(fromAgentId, toAgentId)).u32(0)
        .str1(fromName).str2(message).bin2(ByteArray(0)).u32(0).toByteArray()
}

/** A minimal CrossedRegion body (same layout the "records a region crossing" check builds inline). */
private fun crossedRegionBody(
    ip: String,
    port: Int,
    handle: Long,
    seed: String,
    position: FloatArray,
    lookAt: FloatArray,
): ByteArray {
    val octets = ip.split(".").map { it.toInt().toByte() }.toByteArray()
    return WireWriter()
        .uuid(UUID.fromString("11111111-1111-1111-1111-111111111111"))
        .uuid(UUID.fromString("22222222-2222-2222-2222-222222222222"))
        .bytes(octets).bytes(byteArrayOf((port ushr 8).toByte(), (port and 0xFF).toByte()))
        .u64(handle).str2(seed)
        .vec3(position[0], position[1], position[2])
        .vec3(lookAt[0], lookAt[1], lookAt[2]).toByteArray()
}

/** Minimal successful login response, same shape as the trunk MockGrid's `loginResponse()`. */
private const val SUCCESS_XML = """<?xml version="1.0"?><methodResponse><params><param><value><struct>
<member><name>login</name><value><string>true</string></value></member>
<member><name>agent_id</name><value><string>11111111-1111-1111-1111-111111111111</string></value></member>
<member><name>session_id</name><value><string>22222222-2222-2222-2222-222222222222</string></value></member>
<member><name>secure_session_id</name><value><string>33333333-3333-3333-3333-333333333333</string></value></member>
<member><name>circuit_code</name><value><i4>12345</i4></value></member>
<member><name>sim_ip</name><value><string>127.0.0.1</string></value></member>
<member><name>sim_port</name><value><i4>9000</i4></value></member>
<member><name>seed_capability</name><value><string>http://127.0.0.1:9000/seed</string></value></member>
<member><name>first_name</name><value><string>Test</string></value></member>
<member><name>last_name</name><value><string>Resident</string></value></member>
<member><name>region_x</name><value><i4>256000</i4></value></member>
<member><name>region_y</name><value><i4>256256</i4></value></member>
<member><name>message</name><value><string>Welcome to the mock grid</string></value></member>
<member><name>inventory-root</name><value><array><data><value><struct>
<member><name>folder_id</name><value><string>44444444-4444-4444-4444-444444444444</string></value></member>
</struct></value></data></array></value></member>
<member><name>inventory-skeleton</name><value><array><data><value><struct>
<member><name>folder_id</name><value><string>55555555-5555-5555-5555-555555555555</string></value></member>
<member><name>parent_id</name><value><string>44444444-4444-4444-4444-444444444444</string></value></member>
<member><name>name</name><value><string>Calling Cards</string></value></member>
<member><name>type_default</name><value><i4>2</i4></value></member>
<member><name>version</name><value><i4>1</i4></value></member>
</struct></value><value><struct>
<member><name>folder_id</name><value><string>66666666-6666-6666-6666-666666666666</string></value></member>
<member><name>parent_id</name><value><string>44444444-4444-4444-4444-444444444444</string></value></member>
<member><name>name</name><value><string>Trash</string></value></member>
<member><name>type_default</name><value><i4>14</i4></value></member>
<member><name>version</name><value><i4>1</i4></value></member>
</struct></value><value><struct>
<member><name>folder_id</name><value><string>13131313-1313-1313-1313-131313131313</string></value></member>
<member><name>parent_id</name><value><string>44444444-4444-4444-4444-444444444444</string></value></member>
<member><name>name</name><value><string>Current Outfit</string></value></member>
<member><name>type_default</name><value><i4>46</i4></value></member>
<member><name>version</name><value><i4>1</i4></value></member>
</struct></value></data></array></value></member>
<member><name>buddy-list</name><value><array><data><value><struct>
<member><name>buddy_id</name><value><string>33333333-3333-3333-3333-333333333333</string></value></member>
<member><name>buddy_rights_given</name><value><i4>1</i4></value></member>
<member><name>buddy_rights_has</name><value><i4>0</i4></value></member>
</struct></value></data></array></value></member>
<member><name>mfa_hash</name><value><string>mfa-hash-abc</string></value></member>
</struct></value></param></params></methodResponse>"""

/** Grid refusal: MFA challenge. */
private const val MFA_XML = """<?xml version="1.0"?><methodResponse><params><param><value><struct>
<member><name>login</name><value><string>false</string></value></member>
<member><name>reason</name><value><string>mfa_challenge</string></value></member>
<member><name>message</name><value><string>Multi-factor authentication required</string></value></member>
</struct></value></param></params></methodResponse>"""

/** Grid refusal: bad credentials. */
private const val BAD_CREDS_XML = """<?xml version="1.0"?><methodResponse><params><param><value><struct>
<member><name>login</name><value><string>false</string></value></member>
<member><name>reason</name><value><string>key</string></value></member>
<member><name>message</name><value><string>Invalid username or password</string></value></member>
</struct></value></param></params></methodResponse>"""
