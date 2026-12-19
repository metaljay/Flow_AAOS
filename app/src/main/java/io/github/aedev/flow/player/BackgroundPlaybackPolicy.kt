package io.github.aedev.flow.player

import io.github.aedev.flow.utils.CarDisplay

object BackgroundPlaybackPolicy {
    fun shouldEnterAutoPip(
        autoPipEnabled: Boolean,
        isVideoPlaying: Boolean,
        explicitBackgroundPlaybackActive: Boolean,
        soundOnlyBackground: Boolean,
        // AAOS C12: no automatic picture-in-picture on the car; tests pass this in.
        isCar: Boolean = CarDisplay.isCar,
    ): Boolean =
        autoPipEnabled &&
            isVideoPlaying &&
            !explicitBackgroundPlaybackActive &&
            !soundOnlyBackground &&
            !isCar // AAOS C12

    /** A restored session keeps its video mini player, since nothing is playing yet (#1513). */
    fun shouldCollapseToAudioBar(
        minimizeToAudioBar: Boolean,
        isBackgroundPlaybackMode: Boolean,
        isRestoredSession: Boolean,
        hasVideo: Boolean,
    ): Boolean = minimizeToAudioBar && hasVideo && !isBackgroundPlaybackMode && !isRestoredSession

    fun shouldKeepPlaybackInBackground(
        backgroundPlaybackPreferenceEnabled: Boolean,
        explicitBackgroundPlaybackActive: Boolean,
        hasActiveVideo: Boolean,
        // AAOS C12: on the car a video never plays on once Flow leaves the screen; tests pass this in.
        isCar: Boolean = CarDisplay.isCar,
    ): Boolean =
        hasActiveVideo &&
            !isCar && // AAOS C12
            (backgroundPlaybackPreferenceEnabled || explicitBackgroundPlaybackActive)

    /** A video sent to the background on purpose stays when the activity goes, even paused, so the notification can resume it (#1699). */
    fun shouldKeepPausedVideo(
        explicitBackgroundPlaybackActive: Boolean,
        hasLoadedVideo: Boolean,
    ): Boolean = explicitBackgroundPlaybackActive && hasLoadedVideo

    fun shouldReopenCurrentVideo(
        requestedVideoId: String,
        currentVideoId: String?,
        isBackgroundPlaybackMode: Boolean,
        isMiniPlayerCollapsed: Boolean,
        hasReusablePlayback: Boolean,
    ): Boolean =
        (isBackgroundPlaybackMode || isMiniPlayerCollapsed) &&
            hasReusablePlayback &&
            requestedVideoId == currentVideoId
}
