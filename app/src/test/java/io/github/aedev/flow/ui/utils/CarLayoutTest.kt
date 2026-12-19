package io.github.aedev.flow.ui.utils

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.player.BackgroundPlaybackPolicy
import io.github.aedev.flow.ui.components.feedGridLayoutFor
import io.github.aedev.flow.ui.theme.PlayerScrimContent
import io.github.aedev.flow.utils.CarDisplay
import org.junit.Test

/** AAOS fork: the car's tile sizing, one minimum width deciding how many fit a row. */
class CarLayoutTest {
    private fun carColumns(windowWidth: Int): Int =
        feedGridLayoutFor(
            maxWidth = windowWidth.dp,
            maxAutoColumns = CarLayout.FEED_COLUMNS,
            minCellWidth = CarLayout.FeedCardMinWidth,
        ).columns

    @Test
    fun `the emulator's scaled window fits the car's tile count`() {
        assertThat(carColumns(853)).isEqualTo(CarLayout.FEED_COLUMNS)
    }

    @Test
    fun `a narrow window drops a column instead of shrinking tiles`() {
        assertThat(carColumns(600)).isEqualTo(2)
    }

    @Test
    fun `a very wide window still stops at the car's tile count`() {
        assertThat(carColumns(1100)).isEqualTo(CarLayout.FEED_COLUMNS)
    }

    @Test
    fun `off the car every helper hands back the parent's value`() {
        assertThat(CarLayout.feedColumns(3)).isEqualTo(3)
        assertThat(CarLayout.feedCardMinWidth(272.dp)).isEqualTo(272.dp)
        assertThat(CarLayout.edgePadding(4.dp)).isEqualTo(4.dp)
        assertThat(CarLayout.tileTitleLines(2)).isEqualTo(2)
        assertThat(CarLayout.tileDetailsTopPadding(12.dp)).isEqualTo(12.dp)
        assertThat(CarLayout.cardInset(12.dp)).isEqualTo(12.dp)
        assertThat(CarLayout.navIconSize(24.dp)).isEqualTo(24.dp)
        assertThat(CarLayout.playButtonSize(62.dp)).isEqualTo(62.dp)
        assertThat(CarLayout.skipIconSize(36.dp)).isEqualTo(36.dp)
        assertThat(CarLayout.overlayButtonSize(40.dp)).isEqualTo(40.dp)
        assertThat(CarLayout.overlayIconSize(24.dp)).isEqualTo(24.dp)
        assertThat(CarLayout.collapseIconSize(32.dp)).isEqualTo(32.dp)
        assertThat(CarLayout.playIconSize(54.dp)).isEqualTo(54.dp)
        assertThat(CarLayout.skipButtonSize(48.dp)).isEqualTo(48.dp)
        assertThat(CarLayout.iconButtonModifier()).isSameInstanceAs(Modifier)
        assertThat(CarLayout.iconSize(24.dp)).isEqualTo(24.dp)
        assertThat(CarLayout.minTouchTarget(48.dp)).isEqualTo(48.dp)
        assertThat(CarLayout.musicIconSize(22.dp)).isEqualTo(22.dp)
        assertThat(CarLayout.listRowInset(0.dp)).isEqualTo(0.dp)
        assertThat(CarLayout.shortsPipAllowed(true)).isTrue()
        assertThat(CarLayout.shortsPipAllowed(false)).isFalse()
        assertThat(CarLayout.miniPlayerAllowed(false)).isTrue()
        assertThat(CarLayout.feedUsesLargeSpacing).isFalse()
        assertThat(CarLayout.partialRows(setOf(6, 7))).containsExactly(6, 7)
        assertThat(CarLayout.seekTouchStrip(14.dp)).isEqualTo(14.dp)
        assertThat(CarLayout.seekbarEdgePadding(0.dp)).isEqualTo(0.dp)
        assertThat(CarLayout.seekLineAtStripBottom(true, true)).isTrue()
        assertThat(CarLayout.seekStripTouchable(true)).isTrue()
        assertThat(CarLayout.seekThumbAtRest(true)).isFalse()
        assertThat(CarLayout.seekThumbRestScale(true, 0f)).isEqualTo(0f)
        assertThat(CarLayout.seekThumbActiveScale(true, 1f)).isEqualTo(1f)
        assertThat(CarLayout.seekThumbFill(true, Color.White, Color.Red)).isEqualTo(Color.White)
        assertThat(CarLayout.seekThumbHaloAlpha(0.24f, 0f)).isEqualTo(0.24f)
        assertThat(CarLayout.seekTrackOverVideo(true, Color.Gray, 0.4f)).isEqualTo(Color.Gray)
        assertThat(CarLayout.feedMargin(24.dp)).isEqualTo(24.dp)
        assertThat(CarLayout.tileTapInsideInset).isFalse()
        assertThat(CarLayout.rowTapInset(12.dp)).isSameInstanceAs(Modifier)
        assertThat(CarLayout.rowInnerStartInset(12.dp)).isEqualTo(12.dp)
        val detail = TextStyle(fontSize = 12.sp)
        assertThat(CarLayout.tileDetailStyle(detail)).isSameInstanceAs(detail)
        assertThat(CarLayout.tileShowsExtras).isTrue()
    }

    /** [CarDisplay.isCar] has a private setter (a real car sets it from the system), so a test flips its field. */
    private fun setCar(value: Boolean) {
        CarDisplay::class.java
            .getDeclaredField("isCar")
            .apply { isAccessible = true }
            .setBoolean(CarDisplay, value)
    }

    @Test
    fun `on the car the button sizes follow the shared standard`() {
        val wasCar = CarDisplay.isCar
        setCar(true)
        try {
            assertThat(CarLayout.playButtonSize(62.dp)).isEqualTo(103.dp)
            assertThat(CarLayout.playIconSize(54.dp)).isEqualTo(103.dp)
            assertThat(CarLayout.skipButtonSize(48.dp)).isEqualTo(84.dp)
            assertThat(CarLayout.skipIconSize(36.dp)).isEqualTo(80.dp)
            assertThat(CarLayout.overlayButtonSize(40.dp)).isEqualTo(56.dp)
            assertThat(CarLayout.overlayIconSize(24.dp)).isEqualTo(32.dp)
            assertThat(CarLayout.collapseIconSize(32.dp)).isEqualTo(48.dp)
            assertThat(CarLayout.iconButtonModifier()).isNotSameInstanceAs(Modifier)
            assertThat(CarLayout.iconSize(24.dp)).isEqualTo(32.dp)
            assertThat(CarLayout.minTouchTarget(48.dp)).isEqualTo(56.dp)
            assertThat(CarLayout.musicIconSize(22.dp)).isEqualTo(32.dp)
            assertThat(CarLayout.listRowInset(0.dp)).isEqualTo(4.dp)
            assertThat(CarLayout.shortsPipAllowed(true)).isFalse()
            assertThat(CarLayout.miniPlayerAllowed(false)).isFalse()
            assertThat(CarLayout.miniPlayerAllowed(true)).isTrue()
        } finally {
            setCar(wasCar)
        }
    }

    @Test
    fun `on the car the seek bar is easy to grab and clear of the screen edge`() {
        val wasCar = CarDisplay.isCar
        setCar(true)
        try {
            assertThat(CarLayout.seekTouchStrip(14.dp)).isEqualTo(40.dp)
            assertThat(CarLayout.seekbarEdgePadding(0.dp)).isEqualTo(CarLayout.EdgeClearance)
            assertThat(CarLayout.seekbarEdgePadding(24.dp)).isEqualTo(24.dp)
        } finally {
            setCar(wasCar)
        }
    }

    @Test
    fun `on the car the bar to drag sits mid-strip with a big red dot`() {
        val wasCar = CarDisplay.isCar
        setCar(true)
        try {
            assertThat(CarLayout.seekLineAtStripBottom(true, true)).isFalse()
            assertThat(CarLayout.seekThumbAtRest(true)).isTrue()
            assertThat(CarLayout.seekThumbAtRest(false)).isFalse()
            assertThat(CarLayout.seekThumbRestScale(true, 0f)).isEqualTo(1.2f)
            assertThat(CarLayout.seekThumbActiveScale(true, 1f)).isGreaterThan(CarLayout.seekThumbRestScale(true, 0f))
            assertThat(CarLayout.seekThumbActiveScale(false, 1f)).isEqualTo(1f)
            assertThat(CarLayout.seekThumbFill(true, Color.White, Color.Red)).isEqualTo(Color.Red)
            assertThat(CarLayout.seekThumbFill(false, Color.White, Color.Red)).isEqualTo(Color.White)
            assertThat(CarLayout.seekThumbHaloAlpha(0.24f, 0f)).isEqualTo(0f)
            assertThat(CarLayout.seekThumbHaloAlpha(0.24f, 1f)).isEqualTo(0.24f)
            assertThat(CarLayout.seekTrackOverVideo(true, Color.Gray, 0.4f)).isEqualTo(PlayerScrimContent.copy(alpha = 0.4f))
            assertThat(CarLayout.seekTrackOverVideo(false, Color.Gray, 0.4f)).isEqualTo(Color.Gray)
        } finally {
            setCar(wasCar)
        }
    }

    @Test
    fun `on the car the line under the video with the controls hidden is a plain line, like YouTube`() {
        val wasCar = CarDisplay.isCar
        setCar(true)
        try {
            assertThat(CarLayout.seekStripTouchable(true)).isFalse()
            assertThat(CarLayout.seekLineAtStripBottom(true, false)).isTrue()
            assertThat(CarLayout.seekThumbRestScale(false, 0f)).isEqualTo(0f)
        } finally {
            setCar(wasCar)
        }
    }

    @Test
    fun `on the car the grid matches YouTube's spacing and keeps taps clear of the edge`() {
        val wasCar = CarDisplay.isCar
        setCar(true)
        try {
            assertThat(CarLayout.feedMargin(24.dp)).isEqualTo(CarLayout.EdgeClearance)
            assertThat(CarLayout.cardInset(12.dp)).isEqualTo(7.5.dp)
            assertThat(CarLayout.tileTapInsideInset).isTrue()
            assertThat(CarLayout.rowTapInset(7.5.dp)).isNotSameInstanceAs(Modifier)
            assertThat(CarLayout.rowInnerStartInset(7.5.dp)).isEqualTo(0.dp)
            assertThat(CarLayout.tileDetailStyle(TextStyle(fontSize = 12.sp)).fontSize).isEqualTo(10.5.sp)
        } finally {
            setCar(wasCar)
        }
    }

    private fun keepsPlaying(
        setting: Boolean,
        explicit: Boolean,
        isCar: Boolean,
    ) = BackgroundPlaybackPolicy.shouldKeepPlaybackInBackground(
        backgroundPlaybackPreferenceEnabled = setting,
        explicitBackgroundPlaybackActive = explicit,
        hasActiveVideo = true,
        isCar = isCar,
    )

    @Test
    fun `on the car the background play setting is ignored`() {
        assertThat(keepsPlaying(setting = true, explicit = false, isCar = true)).isFalse()
    }

    @Test
    fun `on the car an explicit play in background request does not keep playing either`() {
        assertThat(keepsPlaying(setting = true, explicit = true, isCar = true)).isFalse()
        assertThat(keepsPlaying(setting = false, explicit = true, isCar = true)).isFalse()
    }

    @Test
    fun `off the car an explicit play in background request still keeps playing`() {
        assertThat(keepsPlaying(setting = false, explicit = true, isCar = false)).isTrue()
    }

    @Test
    fun `off the car the background play setting still keeps playing`() {
        assertThat(keepsPlaying(setting = true, explicit = false, isCar = false)).isTrue()
    }

    private fun entersAutoPip(isCar: Boolean) =
        BackgroundPlaybackPolicy.shouldEnterAutoPip(
            autoPipEnabled = true,
            isVideoPlaying = true,
            explicitBackgroundPlaybackActive = false,
            soundOnlyBackground = false,
            isCar = isCar,
        )

    @Test
    fun `on the car a video never starts picture in picture by itself`() {
        assertThat(entersAutoPip(isCar = true)).isFalse()
    }

    @Test
    fun `off the car the automatic picture in picture setting still works`() {
        assertThat(entersAutoPip(isCar = false)).isTrue()
    }
}
