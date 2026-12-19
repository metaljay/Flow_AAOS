package io.github.aedev.flow.service

internal enum class CarPlayAction { PLAY, OPEN_APP_PROMPT, RESUME_MUSIC }

internal data class CarCardText(
    val title: String,
    val subtitle: String,
    val album: String,
)

/** AAOS fork (C8): the pure decisions behind the car's media card, kept free of Android so they are unit-tested. */
internal object FlowCarMediaPolicy {
    const val MAX_PROBE_LINES = 6
    const val TITLE_PREVIEW_CHARS = 40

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
