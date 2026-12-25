package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.FriendAnswerState
import app.linkpoint.quest.xr.FriendPanelMode
import app.linkpoint.quest.xr.FriendPanelState
import app.linkpoint.quest.xr.FriendshipOfferEntry
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderFriendPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 341 (M6 step 287) lives in its
 * own file, like sections 332-340: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun friendRequestRowFitChecks() {
    fun countPx(
        pixels: ByteArray, width: Int, x0: Int, y0: Int,
        w: Int, h: Int, r: Int, g: Int, b: Int,
    ): Int {
        var n = 0
        for (y in y0 until y0 + h) {
            for (x in x0 until x0 + w) {
                val o = (y * width + x) * 4
                if ((pixels[o].toInt() and 0xFF) == r &&
                    (pixels[o + 1].toInt() and 0xFF) == g &&
                    (pixels[o + 2].toInt() and 0xFF) == b
                ) {
                    n++
                }
            }
        }
        return n
    }
    // --- 341. M6, friend-request rows fit whole,
    // step 287 (docs/M6-FRIEND-REQUEST-ROW-FIT.md).
    // Survey: steps 263-286 fitted titles, statuses,
    // the notice ATTACHED label and the inventory /
    // friend-list / transactions / group-notices /
    // objects / group-members / area-search /
    // task-contents / offer rows; the friend-request
    // rows still clipped at 77 chars (927 px list at
    // line type 2), while a 20-char sender + ": " +
    // a 50-char message + " (ACCEPTED)" runs to 83,
    // so the message tail and the ACCEPTED /
    // DECLINED mark clipped. The message is the
    // grid's own uncapped text.
    // Group powers / script-question pick passed
    // over, Asset Blacklist waits on Joe. No new
    // state, no wire/trunk/SEAM. Row 0 x 48 y 48
    // pitch 28, VALUE 235,240,245, LABEL
    // 203,213,225.
    val longRequest = FriendshipOfferEntry(
        UUID(0, 1), UUID(0, 2), "Pyn", "A".repeat(80),
    )
    fun requestRender(
        state: FriendPanelState, w: Int = 1024, h: Int = 512,
    ) = renderFriendPanelPixels(state, w, h)
    fun requestState(friends: List<FriendshipOfferEntry>) =
        FriendPanelState(mode = FriendPanelMode.LIST, friends = friends)
    check("friend-request list draws a long pending row's message tail whole") {
        val pixels = requestRender(requestState(listOf(longRequest)))
        longRequest.describe().length == 85 &&
            countPx(pixels, 1024, 522, 58, 36, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down friend-request row stays left-aligned inside the list") {
        val pixels = requestRender(requestState(listOf(longRequest)))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("the short friend-request row is unchanged at line type") {
        val pixels = requestRender(
            requestState(listOf(longRequest.copy(text = "hi there"))),
        )
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0
    }
    check("the ACCEPTED tail draws whole, not as a pending twin") {
        val accepted = longRequest.copy(
            text = "A".repeat(70), answer = FriendAnswerState.ACCEPTED,
        )
        val marked = requestRender(requestState(listOf(accepted)))
        val pending = requestRender(
            requestState(listOf(accepted.copy(answer = FriendAnswerState.PENDING))),
        )
        !marked.contentEquals(pending) &&
            countPx(marked, 1024, 510, 58, 54, 7, 203, 213, 225) > 0
    }
    check("a short friend-request row under a long row keeps line type") {
        val pixels = requestRender(
            requestState(
                listOf(
                    longRequest,
                    longRequest.copy(sessionId = UUID(0, 3), text = "hi there"),
                ),
            ),
        )
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) > 0
    }
    check("friend-request list draws a dim row's ACCEPTED tail whole, dim") {
        val accepted = longRequest.copy(
            text = "A".repeat(70), answer = FriendAnswerState.ACCEPTED,
        )
        val pixels = requestRender(requestState(listOf(accepted)))
        (accepted.describe() + " (ACCEPTED)").length == 86 &&
            countPx(pixels, 1024, 510, 58, 54, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 48, 927, 28, 235, 240, 245) == 0
    }
    check("friend-request list draws a dim row's DECLINED tail whole, dim") {
        val declined = longRequest.copy(
            text = "A".repeat(70), answer = FriendAnswerState.DECLINED,
        )
        val pixels = requestRender(requestState(listOf(declined)))
        (declined.describe() + " (DECLINED)").length == 86 &&
            countPx(pixels, 1024, 510, 58, 54, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 203, 213, 225) == 0
    }
    check("friend-request row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray {
            val request = longRequest.copy(text = "A".repeat(n))
            return requestRender(requestState(listOf(request)), w = 512, h = 256)
        }
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char friend-request row fits whole at scale 1") {
        val accepted = longRequest.copy(
            text = "A".repeat(123), answer = FriendAnswerState.ACCEPTED,
        )
        val text = accepted.describe() + " (ACCEPTED)"
        text.length == 139 && centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char friend-request row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}

/**
 * Sections 333-341 dispatched as one call (step 287):
 * ProbeHarness.kt's file class hit the JVM class-size
 * limit again when section 341's call landed in main,
 * so the sibling row-fit sections ride this single
 * call instead of nine. Order unchanged.
 * UNVERIFIED-ON-DEVICE.
 */
internal fun rowFitSectionChecks(seed: java.io.File) {
    friendRowFitChecks()
    transactionsRowFitChecks()
    groupNoticesRowFitChecks()
    objectsRowFitChecks()
    groupMembersRowFitChecks()
    areaSearchRowFitChecks()
    taskContentsRowFitChecks()
    offerRowFitChecks()
    friendRequestRowFitChecks()
    imRowFitChecks()
    groupRowFitChecks()
    lureRowFitChecks()
    groupInviteRowFitChecks()
    eventSearchRowFitChecks()
    groupSearchRowFitChecks()
    placeSearchRowFitChecks()
    peopleSearchRowFitChecks()
    landmarkRowFitChecks()
    muteListRowFitChecks()
    teleportHistoryRowFitChecks()
    moveFolderRowFitChecks()
    giveRecipientRowFitChecks()
    groupTitleRowFitChecks()
    friendRightsRowFitChecks()
    teleportRequestRowFitChecks()
    savedAccountsRowFitChecks()
    groupRolesRowFitChecks()
    groupRoleDetailRowFitChecks()
    inviteDetailRowFitChecks()
    teleportDetailRowFitChecks()
    scriptProfileDetailRowFitChecks()
    profileNameRowFitChecks()
    chatStatusRowFitChecks()
    listStatusRowFitChecks()
    offerFriendStatusRowFitChecks()
    teleportStatusRowFitChecks()
    muteFriendStatusRowFitChecks()
    groupInviteMembersStatusRowFitChecks()
    keyboardPickerStatusRowFitChecks()
    radarScriptDialogStatusRowFitChecks()
    questionMoveStatusRowFitChecks()
    areaObjectsHeaderRowFitChecks()
    transactionsSummaryStatusRowFitChecks()
    inspectObjectsStatusRowFitChecks()
    giveNotecardStatusRowFitChecks()
    scriptTaskStatusRowFitChecks()
    groupSearchNoticeSendStatusRowFitChecks()
    savedAccountsTeleportHistoryStatusRowFitChecks()
    membershipNoticeDetailRowFitChecks()
    objectInspectDetailRowFitChecks()
    radarRowFitChecks()
    membershipRowFitChecks()
    createRolePreviewRowFitChecks()
    nameplateFitChecks()
    radarNameFitChecks()
    lastStatusFitChecks()
    countLabelFitChecks()
    listTitleFitChecks()
    detailTitleFitChecks()
    uncappedListTitleFitChecks()
    buttonLabelFitChecks()
    groupPayLabelFitChecks()
    buyLabelFitChecks()
    scrollbackLabelFitChecks()
    emptyHintGateChecks()
    kickUserChecks()
    logoutChecks()
    folderMoveChecks()
    folderDeleteChecks()
    inventoryLinkChecks()
    avatarNotesChecks()
    linkFolderFilterChecks()
    sitHandshakeChecks()
    alwaysRunChecks()
    sitCameraChecks()
    estateCovenantChecks()
    parcelAccessChecks()
    parcelAccessEditChecks()
    objectSelectChecks()
    classifiedSearchChecks()
    classifiedDetailChecks()
    classifiedTeleportChecks()
    classifiedSnapshotChecks()
    parcelAccessAddChecks()
    parcelReturnChecks()
    classifiedDeleteChecks()
    trashPurgeChecks()
    objectDuplicateChecks()
    objectRenameChecks()
    objectDescriptionEditChecks()
    walkToSitChecks()
    objectDelinkChecks()
    legacyNamesChecks()
    classifiedEditChecks()
    xferAbortChecks()
    groupChatOpenChecks()
    groupChatLeaveChecks()
    chatSessionInviteChecks()
    chatSessionInviteListChecks()
    chatSessionStartReplyChecks()
    chatSessionEventReplyChecks()
    profileListsChecks()
    pickDetailChecks()
    profileClassifiedDetailChecks()
    pickTeleportSnapshotChecks()
    profileClassifiedTeleportSnapshotChecks()
    avatarStateDispatchChecks()
    genericStreamingDispatchChecks()
    viewerTimeChecks()
    materialOverrideRenderChecks()
    materialFetchChecks()
    primTextureFeedChecks()
    textureAlphaBlendChecks()
    terrainLayerChecks()
    avatarFaceBlendChecks()
    terrainDecoderChecks(seed)
    terrainRenderChecks(seed)
    terrainHandshakeChecks()
    waterPlaneChecks(seed)
    skyDomeChecks(seed)
    environmentResampleChecks()
    pbrLitChecks(seed)
    pbrSlotFeedChecks(seed)
    legacyLitChecks(seed)
    reflectionsCubemapChecks(seed)
    mediaPlaybackChecks(seed)
    mediaHeadProbeChecks(seed)
    mediaNavigateChecks(seed)
    mediaControlsChecks(seed)
    mediaGroupPermsChecks(seed)
    mediaDecoderChecks(seed)
    mediaDecoderPlatformChecks(seed)
    mediaClickDeliveryChecks(seed)
    parcelVideoChecks(seed)
    parcelMediaClickChecks(seed)
    mediaDragScrollChecks(seed)
    mediaKeyboardChecks(seed)
    enterKeyChecks(seed)
    mediaControlsPanelChecks(seed)
    mediaPageNavigateChecks(seed)
    mediaSeekChecks(seed)
    mediaDownloadChecks(seed)
    mediaNewWindowChecks(seed)
    mediaHistoryChecks(seed)
    mediaLinkProbeChecks(seed)
    mediaWindowCloseChecks(seed)
    mediaJsDialogChecks(seed)
    mediaPermissionChecks(seed)
    mediaFileChooserChecks(seed)
    mediaBeforeUnloadChecks(seed)
    mediaRendererGoneChecks(seed)
    mediaSslAuthChecks(seed)
    mediaClientCertChecks(seed)
    mediaFormSafeBrowsingChecks(seed)
    mediaFullscreenChecks(seed)
    mediaRedirectLoopChecks(seed)
    mediaHttpErrorChecks(seed)
    mediaConsoleChecks(seed)
    mediaLoginRequestChecks(seed)
    mediaTitleChecks(seed)
    mediaProgressChecks(seed)
    mediaIconChecks(seed)
    mediaTouchIconChecks(seed)
    mediaFocusRequestChecks(seed)
    mediaPageVisibleChecks(seed)
    mediaScaleChecks(seed)
    mediaResourceLoadChecks(seed)
    mediaUnhandledKeyChecks(seed)
    mediaPermissionCanceledChecks(seed)
    mediaKeyOverrideChecks(seed)
    mediaQuotaExceededChecks(seed)
    mediaVideoPosterChecks(seed)
    mediaVideoProgressChecks(seed)
    mediaVisitedHistoryChecks(seed)
    mediaJsTimeoutChecks(seed)
    mediaInterceptRequestChecks(seed)
    mediaRenderUnresponsiveChecks(seed)
    mediaPlayerInfoChecks(seed)
    mediaBufferingChecks(seed)
    mediaVideoSizeChecks(seed)
    mediaTimedTextChecks(seed)
    mediaTimedMetadataChecks(seed)
    mediaSubtitleDataChecks(seed)
    mediaTimeDiscontinuityChecks(seed)
    mediaRoutingChangeChecks(seed)
    mediaDrmInfoChecks(seed)
    mediaEndedChecks(seed)
    audioStreamEndedChecks(seed)
    audioStreamBufferingChecks(seed)
    audioStreamSeekingChecks(seed)
    audioStreamErrorRetryChecks(seed)
    audioStreamUnexpectedStopChecks(seed)
    audioStreamSeekPendingChecks(seed)
    audioStreamBufferingPendingChecks(seed)
    audioStreamSeekUnderStallChecks(seed)
    audioStreamBufferingUnpreparedChecks(seed)
    audioStreamStaleCallbackChecks(seed)
    audioStreamOpenFailureReleaseChecks(seed)
    audioStreamErroredConfigureChecks(seed)
    audioStreamSeekBeforePreparedChecks(seed)
    audioStreamSeekWhileSilencedChecks(seed)
    audioStreamSeekReopenedChecks(seed)
    audioStreamSeekToZeroChecks(seed)
    parcelVideoSeekToZeroChecks(seed)
    parcelVideoSeekReopenedChecks(seed)
    parcelMediaStopRewindChecks(seed)
    audioStreamSeekFromEndedChecks(seed)
    parcelVideoSeekFromEndedChecks(seed)
    audioStreamAddressLogChecks(seed)
    eventQueueFailureWordChecks(seed)
    httpAddressFailureChecks(seed)
    loginSecretToStringChecks(seed)
    coreLoginSecretToStringChecks(seed)
    crossingSecretToStringChecks(seed)
    regionSecretToStringChecks(seed)
    loginFormSecretToStringChecks(seed)
    gazeFaceSecretToStringChecks(seed)
    poseSecretToStringChecks(seed)
    faceWeightsSecretToStringChecks(seed)
    keyboardSecretToStringChecks(seed)
    imSecretToStringChecks(seed)
    groupSecretToStringChecks(seed)
    chatSecretToStringChecks(seed)
    storedLogSecretToStringChecks(seed)
    scriptDialogSecretToStringChecks(seed)
    friendshipSecretToStringChecks(seed)
    teleportSecretToStringChecks(seed)
    offerSecretToStringChecks(seed)
    groupNoticeInviteSecretToStringChecks(seed)
    groupClassifiedSecretToStringChecks(seed)
    membershipTitleSearchProfileSecretToStringChecks(seed)
    searchNotesNotecardSecretToStringChecks(seed)
    inventoryLandmarkHistoryAccountsSecretToStringChecks(seed)
    radarMuteInspectPayTransactionsSecretToStringChecks(seed)
    objectsParcelEstateSecretToStringChecks(seed)
    mediaSecretToStringChecks(seed)
    wearOutfitAnimationGestureSecretToStringChecks(seed)
    wornMeshAttachmentTextureSecretToStringChecks(seed)
    renderPlanSecretToStringChecks(seed)
    xrSceneSecretToStringChecks(seed)
    nativeSessionSecretToStringChecks(seed)
    buildFriendsSecretToStringChecks(seed)
    groupInventoryPanelSecretToStringChecks(seed)
    chatImPanelSecretToStringChecks(seed)
    settingsCapturePanelSecretToStringChecks(seed)
    objectInteractionCoarseSecretToStringChecks(seed)
    searchEventPanelSecretToStringChecks(seed)
    teleportDestinationSecretToStringChecks(seed)
    pictureSoundSecretToStringChecks(seed)
    objectHighlightHeldChecks(seed)
    objectLaserHeldChecks(seed)
    groundDragColourChecks(seed)
    regionInfoSecretToStringChecks(seed)
    leafPoseSecretToStringChecks(seed)
    trackingPoseSecretToStringChecks(seed)
    containerLogSecretToStringChecks(seed)
    laserNoHitColourChecks(seed)
    laserHitMarkerChecks(seed)
    laserHitMarkerScaleChecks(seed)
    laserThicknessScaleChecks(seed)
    highlightThicknessScaleChecks(seed)
    nameplateScaleChecks(seed)
    highlightMarginScaleChecks(seed)
    captureIndicatorQuatChecks(seed)
    panelPointerQuatChecks(seed)
    panelPlacementQuatChecks(seed)
    rigPlacementQuatChecks(seed)
    touchRayQuatChecks(seed)
    localDriveQuatChecks(seed)
    captureSamplerQuatChecks(seed)
    captureSamplerPositionChecks(seed)
    stereoFrustumPlanesChecks(seed)
    stereoFramePoseChecks(seed)
    nativeFrameParserChecks(seed)
    nativeSampleParserChecks(seed)
    nativeFaceParserChecks(seed)
    nativeEnginePointerChecks(seed)
    nativeTimeIndexChecks(seed)
    nativeFlagMaskChecks(seed)
    nativeSwapchainCountChecks(seed)
    mediaFramePackSizeChecks(seed)
    blitTextureSizeChecks(seed)
    nativePixelCountChecks(seed)
    panelPixelAllocationChecks(seed)
    eyeReadbackBufferChecks(seed)
    teleportFinishPortChecks(seed)
    wireIntParsersChecks(seed)
    wireLongParsersChecks(seed)
    handlePackingChecks(seed)
    doubleFloatNarrowingChecks(seed)
    floatIntSaturationChecks(seed)
    objectDistanceChecks(seed)
    tenthsSaturationChecks(seed)
    ledgerAmountOverflowChecks(seed)
    positionRoundSaturationChecks(seed)
    ledgerTotalOverflowChecks(seed)
    viewerTimeOverflowChecks(seed)
    exportTimestampRangeChecks(seed)
    storedUuidCanonicalChecks(seed)
    storedBase64CanonicalChecks(seed)
    storedNumberCanonicalChecks(seed)
    nativeNumberCanonicalChecks(seed)
    nativeFloatCanonicalChecks(seed)
    nativeFlagCanonicalChecks(seed)
    nativeTriStateFlagCanonicalChecks(seed)
    loginUuidCanonicalChecks(seed)
    sessionCapsUuidCanonicalChecks(seed)
    simIpCanonicalChecks(seed)
    seedCapabilityCanonicalChecks(seed)
    capsUrlCanonicalChecks(seed)
    parcelStreamUrlChecks(seed)
    objectMediaEntryUrlChecks(seed)
    mediaWebViewLocalAccessChecks(seed)
    mediaWebViewNetworkPrivacyChecks(seed)
    mediaWebViewFormSavingChecks(seed)
    mediaWebViewLocationDatabaseChecks(seed)
    mediaWebViewCacheChecks(seed)
    mediaWebViewSafeBrowsingChecks(seed)
    mediaWebViewZoomChecks(seed)
    mediaWebViewLongPressChecks(seed)
    mediaWebViewScrollChromeChecks(seed)
    mediaWebViewAutofillChecks(seed)
    mediaWebViewContentCaptureChecks(seed)
    mediaWebViewActionModeChecks(seed)
    mediaWebViewTextClassifierChecks(seed)
    mediaWebViewFeedbackChecks(seed)
    mediaWebViewContextClickChecks(seed)
    mediaWebViewDragDropChecks(seed)
    mediaWebViewDarkeningChecks(seed)
    mediaWebViewServiceWorkerChecks(seed)
    mediaWebViewDebuggingChecks(seed)
    mediaWebViewFadingEdgesChecks(seed)
    mediaWebViewFocusHighlightChecks(seed)
    mediaWebViewStateSavingChecks(seed)
    mediaWebViewObscuredTouchesChecks(seed)
    mediaWebViewForceDarkChecks(seed)
    mediaWebViewHandwritingChecks(seed)
    mediaWebViewNestedScrollingChecks(seed)
    mediaWebViewScrollContainerChecks(seed)
    mediaWebViewHoverChecks(seed)
    mediaWebViewGenericMotionChecks(seed)
    mediaWebViewCapturedPointerChecks(seed)
    mediaWebViewWindowInsetsChecks(seed)
    mediaWebViewPaddingChecks(seed)
    mediaWebViewForegroundChecks(seed)
    mediaWebViewAlphaChecks(seed)
    mediaWebViewElevationChecks(seed)
    mediaWebViewTransformChecks(seed)
    mediaWebViewBackgroundChecks(seed)
    mediaWebViewOutlineClipChecks(seed)
    mediaWebViewKeepScreenOnChecks(seed)
    mediaWebViewDuplicateParentStateChecks(seed)
    mediaWebViewClipChildrenChecks(seed)
    mediaWebViewAddStatesFromChildrenChecks(seed)
    mediaWebViewClipToPaddingChecks(seed)
    mediaWebViewLayoutTransitionChecks(seed)
    mediaWebViewMotionEventSplittingChecks(seed)
    mediaWebViewTouchscreenBlocksFocusChecks(seed)
    mediaWebViewDescendantFocusabilityChecks(seed)
    mediaWebViewEnabledChecks(seed)
    mediaWebViewVisibilityChecks(seed)
    mediaWebViewStateListAnimatorChecks(seed)
    mediaWebViewClickableChecks(seed)
    mediaWebViewFocusableChecks(seed)
    mediaWebViewTooltipTextChecks(seed)
    mediaWebViewContentDescriptionChecks(seed)
    mediaWebViewImportantForAccessibilityChecks(seed)
    mediaWebViewScreenReaderFocusableChecks(seed)
    mediaWebViewAccessibilityHeadingChecks(seed)
    mediaWebViewAccessibilityPaneTitleChecks(seed)
    mediaWebViewAccessibilityLiveRegionChecks(seed)
    mediaWebViewAccessibilityTraversalBeforeChecks(seed)
    mediaWebViewAccessibilityTraversalAfterChecks(seed)
    mediaWebViewLabelForChecks(seed)
    mediaWebViewNextFocusForwardChecks(seed)
    mediaWebViewNextFocusLeftChecks(seed)
    mediaWebViewNextFocusRightChecks(seed)
    mediaWebViewNextFocusUpChecks(seed)
    mediaWebViewNextFocusDownChecks(seed)
    mediaWebViewKeyboardNavigationClusterChecks(seed)
    mediaWebViewFocusedByDefaultChecks(seed)
    mediaWebViewNextClusterForwardChecks(seed)
    mediaWebViewViewIdChecks(seed)
    mediaWebViewTransitionNameChecks(seed)
    mediaWebViewTagChecks(seed)
    mediaWebViewLayoutDirectionChecks(seed)
    mediaWebViewTextDirectionChecks(seed)
    mediaWebViewTextAlignmentChecks(seed)
    mediaWebViewStateDescriptionChecks(seed)
    mediaWebViewLayerTypeChecks(seed)
    mediaWebViewScrollBarStyleChecks(seed)
    mediaWebViewScrollIndicatorsChecks(seed)
    mediaWebViewVerticalScrollbarPositionChecks(seed)
    mediaWebViewFadingEdgeLengthChecks(seed)
    mediaWebViewScrollBarSizeChecks(seed)
    mediaWebViewScrollbarFadingChecks(seed)
    mediaWebViewScrollBarFadeDurationChecks(seed)
    mediaWebViewScrollBarDefaultDelayBeforeFadeChecks(seed)
    mediaWebViewVerticalScrollbarThumbDrawableChecks(seed)
    mediaWebViewHorizontalScrollbarThumbDrawableChecks(seed)
    mediaWebViewVerticalScrollbarTrackDrawableChecks(seed)
    mediaWebViewHorizontalScrollbarTrackDrawableChecks(seed)
    mediaWebViewBackgroundTintListChecks(seed)
    mediaWebViewForegroundTintListChecks(seed)
    mediaWebViewBackgroundTintModeChecks(seed)
    mediaWebViewForegroundTintModeChecks(seed)
    mediaWebViewOutlineAmbientShadowColorChecks(seed)
    mediaWebViewOutlineSpotShadowColorChecks(seed)
    mediaWebViewOutlineProviderChecks(seed)
    mediaWebViewPointerIconChecks(seed)
    mediaWebViewMinimumWidthChecks(seed)
    mediaWebViewMinimumHeightChecks(seed)
    mediaWebViewBackgroundTintBlendModeChecks(seed)
    mediaWebViewForegroundTintBlendModeChecks(seed)
    mediaWebViewAutofillHintsChecks(seed)
    mediaWebViewPreferKeepClearChecks(seed)
    mediaWebViewScrollXChecks(seed)
    mediaWebViewScrollYChecks(seed)
    mediaWebViewPivotXChecks(seed)
    mediaWebViewPivotYChecks(seed)
    mediaWebViewRevealOnFocusHintChecks(seed)
    mediaWebViewTransitionGroupChecks(seed)
    mediaWebViewLayoutAnimationChecks(seed)
    mediaWebViewLayoutModeChecks(seed)
    mediaWebViewPersistentDrawingCacheChecks(seed)
    mediaWebViewAnimationCacheChecks(seed)
    mediaWebViewDrawingCacheQualityChecks(seed)
    mediaWebViewDrawingCacheBackgroundColorChecks(seed)
    mediaWebViewDrawingCacheEnabledChecks(seed)
    mediaWebViewAlwaysDrawnWithCacheChecks(seed)
    mediaWebViewCameraDistanceChecks(seed)
    mediaWebViewForegroundGravityChecks(seed)
    mediaWebViewIsCredentialChecks(seed)
    mediaWebViewAccessibilityDataSensitiveChecks(seed)
    mediaWebViewScrollCaptureHintChecks(seed)
    mediaWebViewAllowClickWhenDisabledChecks(seed)
    mediaWebViewOverlappingRenderingChecks(seed)
    mediaWebViewHandwritingBoundsChecks(seed)
    mediaWebViewAllowedHandwritingDelegatePackageChecks(seed)
    mediaWebViewIsHandwritingDelegateChecks(seed)
    mediaWebViewAllowedHandwritingDelegatorPackageChecks(seed)
    mediaWebViewHandwritingDelegatorCallbackChecks(seed)
    mediaWebViewScrollCaptureCallbackChecks(seed)
    mediaWebViewContentCaptureSessionChecks(seed)
    mediaWebViewViewTranslationCallbackChecks(seed)
    mediaWebViewWindowInsetsAnimationCallbackChecks(seed)
    mediaWebViewOnScrollChangeListenerChecks(seed)
    mediaWebViewOnTouchListenerChecks(seed)
    mediaWebViewOnClickListenerChecks(seed)
    mediaWebViewOnKeyListenerChecks(seed)
    mediaWebViewOnFocusChangeListenerChecks(seed)
    mediaWebViewOnCreateContextMenuListenerChecks(seed)
    mediaWebViewTouchDelegateChecks(seed)
    mediaWebViewAccessibilityDelegateChecks(seed)
    mediaWebViewOnSystemUiVisibilityChangeListenerChecks(seed)
    mediaWebViewFindListenerChecks(seed)
    mediaWebViewPictureListenerChecks(seed)
    mediaWebViewOnReceiveContentListenerChecks(seed)
    mediaWebViewClipBoundsChecks(seed)
    mediaWebViewSystemGestureExclusionRectsChecks(seed)
    mediaWebViewWillNotDrawChecks(seed)
    mediaWebViewWillNotCacheDrawingChecks(seed)
    mediaWebViewSelectedChecks(seed)
    mediaWebViewPressedChecks(seed)
    mediaWebViewHoveredChecks(seed)
    mediaWebViewActivatedChecks(seed)
    mediaWebViewHasTransientStateChecks(seed)
    mediaWebViewMapTrackballToArrowKeysChecks(seed)
    mediaWebViewRenderEffectChecks(seed)
    mediaWebViewTransitionAlphaChecks(seed)
    mediaWebViewOnHierarchyChangeListenerChecks(seed)
    mediaWebViewAnimationMatrixChecks(seed)
    mediaWebViewPreferKeepClearRectsChecks(seed)
    mediaWebViewLayoutAnimationListenerChecks(seed)
    mediaWebViewInitialScaleChecks(seed)
    mediaWebViewCertificateChecks(seed)
    mediaWebViewAnimationChecks(seed)
    mediaWebViewLayerPaintChecks(seed)
    mediaWebViewNetworkAvailableChecks(seed)
    mediaWebViewRendererPriorityPolicyChecks(seed)
    mediaWebViewHorizontalScrollbarOverlayChecks(seed)
    mediaWebViewVerticalScrollbarOverlayChecks(seed)
    mediaWebViewTransitionVisibilityChecks(seed)
    mediaWebViewSystemUiVisibilityChecks(seed)
    mediaWebViewFitsSystemWindowsChecks(seed)
    mediaWebViewAutofillIdChecks(seed)
    mediaWebViewNeedInitialFocusChecks(seed)
    mediaWebViewLoadsImagesAutomaticallyChecks(seed)
    mediaWebViewBlockNetworkImageChecks(seed)
    mediaWebViewOffscreenPreRasterChecks(seed)
    mediaWebViewAllowUniversalAccessFromFileURLsChecks(seed)
    mediaWebViewUserAgentStringChecks(seed)
    mediaWebViewRenderPriorityChecks(seed)
    mediaWebViewEnableSmoothTransitionChecks(seed)
    mediaWebViewDefaultTextEncodingNameChecks(seed)
    mediaWebViewPluginStateChecks(seed)
    mediaWebViewTextZoomChecks(seed)
    mediaWebViewDefaultZoomChecks(seed)
    mediaWebViewLayoutAlgorithmChecks(seed)
    mediaWebViewTextSizeChecks(seed)
    mediaWebViewLightTouchChecks(seed)
    mediaWebViewFileSchemeCookiesChecks(seed)
    mediaWebViewAcceptCookieChecks(seed)
    mediaWebViewPaddingRelativeChecks(seed)
    mediaWebViewBackgroundColorChecks(seed)
    mediaWebViewSafeBrowsingWhitelistChecks(seed)
    mediaWebViewTracingChecks(seed)
    mediaWebViewDatabaseChecks(seed)
    mediaWebViewClientCertPreferencesChecks(seed)
    mediaWebViewGeolocationPermissionsChecks(seed)
    mediaWebViewSslPreferencesChecks(seed)
    mediaWebViewStoredCacheChecks(seed)
    mediaWebViewHistoryChecks(seed)
    mediaWebViewClearViewChecks(seed)
    mediaWebViewClearFocusChecks(seed)
    mediaWebViewClearMatchesChecks(seed)
    mediaWebViewCancelLongPressChecks(seed)
    mediaWebViewCancelDragAndDropChecks(seed)
    mediaWebViewCancelPendingInputEventsChecks(seed)
    mediaWebViewClearDisappearingChildrenChecks(seed)
    mediaWebViewReleasePointerCaptureChecks(seed)
    mediaWebViewDestroyDrawingCacheChecks(seed)
    mediaWebViewInvalidateOutlineChecks(seed)
    mediaWebViewJumpDrawablesChecks(seed)
    mediaWebViewStopNestedScrollChecks(seed)
    mediaWebViewRemoveAllViewsChecks(seed)
    mediaWebViewRefreshDrawableStateChecks(seed)
    mediaWebViewForceLayoutChecks(seed)
    mediaWebViewRequestLayoutChecks(seed)
    mediaWebViewPostInvalidateChecks(seed)
    mediaWebViewInvalidateChecks(seed)
    mediaWebViewRequestApplyInsetsChecks(seed)
    mediaWebViewBringToFrontChecks(seed)
    mediaWebViewPostInvalidateOnAnimationChecks(seed)
    mediaWebViewPostOnAnimationChecks(seed)
    mediaWebViewPostInvalidateDelayedChecks(seed)
    mediaWebViewComputeScrollChecks(seed)
    mediaWebViewDispatchDisplayHintChecks(seed)
    mediaWebViewDispatchWindowVisibilityChecks(seed)
    mediaWebViewDispatchSystemUiVisibilityChecks(seed)
    mediaWebViewDispatchWindowSystemUiVisibilityChecks(seed)
    mediaWebViewRequestFitSystemWindowsChecks(seed)
    mediaWebViewDispatchPointerCaptureChangedChecks(seed)
    mediaWebViewDispatchDrawableHotspotChangedChecks(seed)
}
