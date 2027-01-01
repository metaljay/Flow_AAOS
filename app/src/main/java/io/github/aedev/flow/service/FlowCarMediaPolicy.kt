package io.github.aedev.flow.service

import android.media.session.PlaybackState

internal enum class CarPlayAction { PLAY, OPEN_APP_PROMPT, RESUME_MUSIC }

internal enum class CarSkipAction { IGNORE, MOVE, PROMPT }

internal enum class CarPromptStyle { ERROR_AND_TITLE, TITLE_ONLY }

internal data class CarCardText(
    val title: String,
    val subtitle: String,
    val album: String,
)

/** AAOS fork (C8): the pure decisions behind the car's media card, kept free of Android so they are unit-tested. */
internal object FlowCarMediaPolicy {
    const val MAX_PROBE_LINES = 6
    const val TITLE_PREVIEW_CHARS = 40
    const val SKIP_FORWARD_ACTION = "io.github.aedev.flow.car.SKIP_FORWARD_30"
    const val SKIP_FORWARD_MS = 30_000L
    const val END_MARGIN_MS = 1_000L

    private const val GOOGLE_CAR_LAUNCHER = "com.android.car.carlauncher"

    /** A video never starts from the card while Flow is off screen (it would play sound only); music always may. */
    fun playAction(
        kind: FlowCarMediaSession.Kind?,
        appOnScreen: Boolean,
        playerHasItem: Boolean,
    ): CarPlayAction =
        when (kind) {
            FlowCarMediaSession.Kind.VIDEO -> if (appOnScreen && playerHasItem) CarPlayAction.PLAY else CarPlayAction.OPEN_APP_PROMPT
            FlowCarMediaSession.Kind.MUSIC -> if (playerHasItem) CarPlayAction.PLAY else CarPlayAction.RESUME_MUSIC
            null -> CarPlayAction.OPEN_APP_PROMPT
        }

    /** The car's strip may show nothing for a blank field, so every text field always has a value. */
    fun cardText(
        title: String?,
        subtitle: String?,
        savedTitle: String?,
        appName: String,
    ): CarCardText {
        val shownSubtitle = subtitle?.takeIf(String::isNotBlank) ?: appName
        return CarCardText(
            title = title?.takeIf(String::isNotBlank) ?: savedTitle?.takeIf(String::isNotBlank) ?: appName,
            subtitle = shownSubtitle,
            album = shownSubtitle,
        )
    }

    /**
     * The car's bottom strip shows play/pause and one more listed button. Stop is left off the list so a song gets
     * Next there, like the car's radio; the car still sends Stop when it switches apps, and the session still obeys it.
     */
    fun carActions(kind: FlowCarMediaSession.Kind?): Long {
        val base =
            PlaybackState.ACTION_PLAY or
                PlaybackState.ACTION_PAUSE or
                PlaybackState.ACTION_PLAY_PAUSE or
                PlaybackState.ACTION_PLAY_FROM_MEDIA_ID or
                PlaybackState.ACTION_SEEK_TO
        return if (kind == FlowCarMediaSession.Kind.MUSIC) {
            base or PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS
        } else {
            base
        }
    }

    /** A video gets one button of the app's own, forward 30 s; a song already has next and previous. */
    fun offersSkipForward(kind: FlowCarMediaSession.Kind?): Boolean = kind == FlowCarMediaSession.Kind.VIDEO

    /** A late or cached press can arrive while a song is current: only a video ever reacts. */
    fun skipAction(
        kind: FlowCarMediaSession.Kind?,
        playerHasItem: Boolean,
    ): CarSkipAction =
        when {
            !offersSkipForward(kind) -> CarSkipAction.IGNORE
            playerHasItem -> CarSkipAction.MOVE
            else -> CarSkipAction.PROMPT
        }

    /**
     * Stops just short of a known end, because reaching it makes the player start the next video.
     * An unknown duration (0 or less) sets no upper limit.
     */
    fun skipTarget(
        positionMs: Long,
        durationMs: Long,
    ): Long {
        val target = (positionMs + SKIP_FORWARD_MS).coerceAtLeast(0L)
        return if (durationMs > 0L) target.coerceAtMost((durationMs - END_MARGIN_MS).coerceAtLeast(0L)) else target
    }

    fun promptText(
        promptTitle: String,
        appName: String,
        itemTitle: String?,
    ): CarCardText {
        val subtitle = itemTitle?.takeIf(String::isNotBlank) ?: appName
        return CarCardText(title = promptTitle, subtitle = subtitle, album = subtitle)
    }

    /** Google's launcher also gets the media error (message and button action); any other home app gets the title alone. */
    fun promptStyle(homePackage: String?): CarPromptStyle =
        if (homePackage == GOOGLE_CAR_LAUNCHER) CarPromptStyle.ERROR_AND_TITLE else CarPromptStyle.TITLE_ONLY

    fun buttonNames(
        actions: Long,
        extra: Boolean = false,
    ): String =
        listOf(
            PlaybackState.ACTION_PLAY_PAUSE to "play/pause",
            PlaybackState.ACTION_SKIP_TO_PREVIOUS to "previous",
            PlaybackState.ACTION_SKIP_TO_NEXT to "next",
            PlaybackState.ACTION_STOP to "stop",
        ).filter { (flag, _) -> actions and flag != 0L }
            .map { it.second }
            .let { if (extra) it + "extra: forward 30 s" else it }
            .joinToString(", ")
            .ifEmpty { "none" }

    fun appendBounded(
        existing: String?,
        line: String,
        max: Int = MAX_PROBE_LINES,
    ): String = (existing.orEmpty().lines().filter(String::isNotBlank) + line).takeLast(max).joinToString("\n")

    fun leaveSummary(
        videoActive: Boolean,
        videoKept: Boolean,
        musicPlaying: Boolean,
    ): String =
        when {
            videoActive && videoKept -> "video kept playing (background play)"
            videoActive -> "video paused" + if (musicPlaying) ", music kept playing" else ""
            musicPlaying -> "music kept playing"
            else -> "nothing was playing"
        }

    fun preview(
        text: String?,
        max: Int = TITLE_PREVIEW_CHARS,
    ): String = text.orEmpty().replace('\n', ' ').take(max)
}
