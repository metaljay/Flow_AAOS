package io.github.aedev.flow.service

import android.media.session.PlaybackState
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FlowCarMediaPolicyTest {
    private val video = FlowCarMediaSession.Kind.VIDEO
    private val music = FlowCarMediaSession.Kind.MUSIC

    private fun play(
        kind: FlowCarMediaSession.Kind?,
        appOnScreen: Boolean,
        playerHasItem: Boolean,
        canOpenApp: Boolean,
    ) = FlowCarMediaPolicy.playAction(kind, appOnScreen, playerHasItem, canOpenApp)

    private fun skip(
        kind: FlowCarMediaSession.Kind?,
        playerHasItem: Boolean,
        canOpenApp: Boolean,
    ) = FlowCarMediaPolicy.skipAction(kind, playerHasItem, canOpenApp)

    @Test
    fun `a video plays from the card only while Flow is on screen`() {
        assertThat(play(video, appOnScreen = true, playerHasItem = true, canOpenApp = false)).isEqualTo(CarPlayAction.PLAY)
    }

    @Test
    fun `a video off screen opens the app when allowed`() {
        assertThat(play(video, appOnScreen = false, playerHasItem = true, canOpenApp = true)).isEqualTo(CarPlayAction.OPEN_APP)
        assertThat(play(video, appOnScreen = false, playerHasItem = false, canOpenApp = true)).isEqualTo(CarPlayAction.OPEN_APP)
    }

    @Test
    fun `a video off screen changes nothing when not allowed`() {
        assertThat(play(video, appOnScreen = false, playerHasItem = true, canOpenApp = false)).isEqualTo(CarPlayAction.NOTHING)
        assertThat(play(video, appOnScreen = false, playerHasItem = false, canOpenApp = false)).isEqualTo(CarPlayAction.NOTHING)
    }

    @Test
    fun `a video on screen with nothing loaded opens it in the app`() {
        assertThat(play(video, appOnScreen = true, playerHasItem = false, canOpenApp = false)).isEqualTo(CarPlayAction.OPEN_APP)
    }

    @Test
    fun `music plays off screen, or resumes its saved queue when the player is empty`() {
        listOf(true, false).forEach { canOpen ->
            assertThat(play(music, appOnScreen = false, playerHasItem = true, canOpenApp = canOpen)).isEqualTo(CarPlayAction.PLAY)
            assertThat(play(music, appOnScreen = false, playerHasItem = false, canOpenApp = canOpen))
                .isEqualTo(CarPlayAction.RESUME_MUSIC)
            assertThat(play(music, appOnScreen = true, playerHasItem = false, canOpenApp = canOpen))
                .isEqualTo(CarPlayAction.RESUME_MUSIC)
        }
    }

    @Test
    fun `with nothing saved Play opens the app only when it can`() {
        assertThat(play(null, appOnScreen = true, playerHasItem = false, canOpenApp = false)).isEqualTo(CarPlayAction.OPEN_APP)
        assertThat(play(null, appOnScreen = false, playerHasItem = false, canOpenApp = true)).isEqualTo(CarPlayAction.OPEN_APP)
        assertThat(play(null, appOnScreen = false, playerHasItem = false, canOpenApp = false)).isEqualTo(CarPlayAction.NOTHING)
    }

    @Test
    fun `a blank title falls back to the saved title, then the app name`() {
        assertThat(FlowCarMediaPolicy.cardText("", "Chan", "Saved", "Flow").title).isEqualTo("Saved")
        assertThat(FlowCarMediaPolicy.cardText("  ", "Chan", null, "Flow").title).isEqualTo("Flow")
        assertThat(FlowCarMediaPolicy.cardText("Live", "Chan", "Saved", "Flow").title).isEqualTo("Live")
    }

    @Test
    fun `subtitle and album are never blank`() {
        val withChannel = FlowCarMediaPolicy.cardText("T", "Chan", null, "Flow")
        assertThat(withChannel.subtitle).isEqualTo("Chan")
        assertThat(withChannel.album).isEqualTo("Chan")
        val without = FlowCarMediaPolicy.cardText("T", null, null, "Flow")
        assertThat(without.subtitle).isEqualTo("Flow")
        assertThat(without.album).isEqualTo("Flow")
        assertThat(FlowCarMediaPolicy.cardText("T", " ", null, "Flow").subtitle).isEqualTo("Flow")
    }

    @Test
    fun `probe lists keep only the newest lines`() {
        var raw: String? = null
        (1..9).forEach { raw = FlowCarMediaPolicy.appendBounded(raw, "line $it", max = 6) }
        assertThat(raw!!.lines()).containsExactly("line 4", "line 5", "line 6", "line 7", "line 8", "line 9").inOrder()
    }

    @Test
    fun `leaving the screen is summarised`() {
        assertThat(FlowCarMediaPolicy.leaveSummary(videoActive = true, videoKept = false, musicPlaying = false)).isEqualTo("video paused")
        assertThat(FlowCarMediaPolicy.leaveSummary(videoActive = true, videoKept = false, musicPlaying = true))
            .isEqualTo("video paused, music kept playing")
        assertThat(
            FlowCarMediaPolicy.leaveSummary(videoActive = false, videoKept = false, musicPlaying = true),
        ).isEqualTo("music kept playing")
        assertThat(
            FlowCarMediaPolicy.leaveSummary(videoActive = false, videoKept = false, musicPlaying = false),
        ).isEqualTo("nothing was playing")
    }

    @Test
    fun `title preview is cut at 40 characters on one line`() {
        assertThat(FlowCarMediaPolicy.preview("a".repeat(60))).hasLength(40)
        assertThat(FlowCarMediaPolicy.preview("one\ntwo")).isEqualTo("one two")
        assertThat(FlowCarMediaPolicy.preview(null)).isEmpty()
    }

    @Test
    fun `the car is never offered a stop button, so a song gets next on the strip`() {
        assertThat(FlowCarMediaPolicy.buttonNames(FlowCarMediaPolicy.carActions(music))).isEqualTo("play/pause, previous, next")
        assertThat(FlowCarMediaPolicy.buttonNames(FlowCarMediaPolicy.carActions(video))).isEqualTo("play/pause")
        assertThat(FlowCarMediaPolicy.buttonNames(FlowCarMediaPolicy.carActions(null))).isEqualTo("play/pause")
        assertThat(FlowCarMediaPolicy.carActions(music) and PlaybackState.ACTION_STOP).isEqualTo(0L)
    }

    @Test
    fun `button names list stop when it is offered`() {
        assertThat(FlowCarMediaPolicy.buttonNames(PlaybackState.ACTION_STOP)).isEqualTo("stop")
        assertThat(FlowCarMediaPolicy.buttonNames(0L)).isEqualTo("none")
    }

    @Test
    fun `a video offers the extra skip forward button and still no standard next`() {
        assertThat(FlowCarMediaPolicy.offersSkipForward(video)).isTrue()
        assertThat(FlowCarMediaPolicy.carActions(video) and PlaybackState.ACTION_SKIP_TO_NEXT).isEqualTo(0L)
    }

    @Test
    fun `a song keeps next and previous and has no extra button`() {
        assertThat(FlowCarMediaPolicy.offersSkipForward(music)).isFalse()
        assertThat(FlowCarMediaPolicy.carActions(music) and PlaybackState.ACTION_SKIP_TO_NEXT).isNotEqualTo(0L)
        assertThat(FlowCarMediaPolicy.carActions(music) and PlaybackState.ACTION_SKIP_TO_PREVIOUS).isNotEqualTo(0L)
    }

    @Test
    fun `with nothing saved there is no extra button`() {
        assertThat(FlowCarMediaPolicy.offersSkipForward(null)).isFalse()
    }

    @Test
    fun `forward 30 is ignored unless a video is the current item`() {
        listOf(music, null).forEach { kind ->
            assertThat(skip(kind, playerHasItem = true, canOpenApp = true)).isEqualTo(CarSkipAction.IGNORE)
            assertThat(skip(kind, playerHasItem = false, canOpenApp = true)).isEqualTo(CarSkipAction.IGNORE)
        }
    }

    @Test
    fun `forward 30 moves a loaded video`() {
        assertThat(skip(video, playerHasItem = true, canOpenApp = false)).isEqualTo(CarSkipAction.MOVE)
    }

    @Test
    fun `forward 30 on a video the player has not loaded opens the app only when allowed`() {
        assertThat(skip(video, playerHasItem = false, canOpenApp = true)).isEqualTo(CarSkipAction.OPEN_APP)
        assertThat(skip(video, playerHasItem = false, canOpenApp = false)).isEqualTo(CarSkipAction.IGNORE)
    }

    @Test
    fun `skip forward adds 30 seconds and stops just short of the end`() {
        assertThat(FlowCarMediaPolicy.skipTarget(positionMs = 10_000L, durationMs = 600_000L)).isEqualTo(40_000L)
        assertThat(FlowCarMediaPolicy.skipTarget(positionMs = 590_000L, durationMs = 600_000L)).isEqualTo(599_000L)
        assertThat(FlowCarMediaPolicy.skipTarget(positionMs = 600_000L, durationMs = 600_000L)).isEqualTo(599_000L)
        assertThat(FlowCarMediaPolicy.skipTarget(positionMs = 0L, durationMs = 500L)).isEqualTo(0L)
        assertThat(FlowCarMediaPolicy.skipTarget(positionMs = 590_000L, durationMs = 0L)).isEqualTo(620_000L)
        assertThat(FlowCarMediaPolicy.skipTarget(positionMs = -60_000L, durationMs = 0L)).isEqualTo(0L)
    }

    @Test
    fun `button names include the extra button only when it is sent`() {
        val actions = FlowCarMediaPolicy.carActions(video)
        assertThat(FlowCarMediaPolicy.buttonNames(actions, extra = true)).isEqualTo("play/pause, extra: forward 30 s")
        assertThat(FlowCarMediaPolicy.buttonNames(actions, extra = false)).isEqualTo("play/pause")
        assertThat(FlowCarMediaPolicy.buttonNames(0L, extra = true)).isEqualTo("extra: forward 30 s")
    }
}
