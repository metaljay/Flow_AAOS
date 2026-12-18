package io.github.aedev.flow.ui.utils

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aedev.flow.ui.components.FeedGridLayout
import io.github.aedev.flow.ui.theme.PlayerScrimContent
import io.github.aedev.flow.utils.CarDisplay

/**
 * AAOS fork: every car-only look decision, in one place. Parent files reach these through one-line
 * hooks tagged `// AAOS Cx`, and each helper hands back the parent's own value off the car. The dp
 * values here are before the whole-app scale in [CarDisplay], so they draw 1.5 times larger.
 */
object CarLayout {
    /**
     * The car's rounded corners and bezel cover the window edge. Added to a bar's own 4 dp padding
     * this puts its first touch target 16 dp in, on the same line as the feed's thumbnails.
     */
    val EdgeInset = 12.dp

    /** The C6 rule itself: no touch target closer than this to the left or right window edge. */
    val EdgeClearance = 16.dp

    /** The most video tiles a car row takes. 3 matches Nuvio's video-shaped cards; 4 is one number away. */
    const val FEED_COLUMNS = 3

    /** The narrowest a car video tile may be: a narrower window drops a column instead. */
    val FeedCardMinWidth = 200.dp

    private const val TILE_TITLE_LINES = 2
    private val TileDetailsTopPadding = 8.dp

    /** Tile sizes matched to YouTube for cars' 3-a-row grid (2026-12-06): 18 px titles, 16 px detail line, 22 px gaps. */
    private val TileTitleSize = 12.sp
    private val TileTitleLineHeight = 16.sp
    private val TileDetailSize = 10.5.sp
    private val TileDetailLineHeight = 14.sp
    private val CardInset = 7.5.dp
    private val PlayPauseButtonSize = 103.dp
    private val PlayPauseIconSize = 103.dp
    private val SkipButtonSize = 84.dp
    private val SkipIconSize = 80.dp
    private val IconButtonSize = 56.dp
    private val IconSize = 32.dp
    private val MinTouchTarget = IconButtonSize
    private val MusicIconSize = IconSize
    private val OverlayButtonSize = IconButtonSize
    private val OverlayIconSize = IconSize
    private val CollapseIconSize = 48.dp
    private val NavIconSize = 32.dp
    private val SeekTouchStrip = 40.dp
    private val SeekTrackRest = 7.dp
    private val SeekTrackActive = 12.dp
    private const val SEEK_THUMB_REST_SCALE = 1.2f
    private const val SEEK_THUMB_ACTIVE_SCALE = 1.6f

    /** The parent's insets, plus [EdgeInset] at the left and right on the car. */
    fun edgeInsets(parent: WindowInsets): WindowInsets =
        if (CarDisplay.isCar) parent.add(WindowInsets(left = EdgeInset, right = EdgeInset)) else parent

    /** The parent's horizontal padding, plus [EdgeInset] on the car. */
    fun edgePadding(parent: Dp): Dp = if (CarDisplay.isCar) parent + EdgeInset else parent

    /**
     * The seek bar under the in-page video has no padding of its own (the parent draws it edge to
     * edge by default), so on the car it keeps at least [EdgeClearance] from each side. A larger
     * padding chosen in the player settings still wins.
     */
    fun seekbarEdgePadding(parent: Dp): Dp = if (CarDisplay.isCar) maxOf(parent, EdgeClearance) else parent

    fun feedColumns(parent: Int): Int = if (CarDisplay.isCar) FEED_COLUMNS else parent

    fun feedCardMinWidth(parent: Dp): Dp = if (CarDisplay.isCar) FeedCardMinWidth else parent

    /** Continue Watching tiles match the feed's tiles on the car, so Home reads as one grid. */
    fun stripCardWidth(
        feed: FeedGridLayout,
        parent: Dp,
    ): Dp = if (CarDisplay.isCar && !feed.isCompact) feed.cardWidth else parent

    /** The car's grids use the parent's wide-window row gap instead of its medium one. */
    val feedUsesLargeSpacing: Boolean get() = CarDisplay.isCar

    /** Screen edge to the first thumbnail: as close as the C6 rule allows (YouTube for cars sits about as close). */
    fun feedMargin(parent: Dp): Dp = if (CarDisplay.isCar) EdgeClearance else parent

    /**
     * On the car a tile is tapped on its picture and text only, not on the inset around them, so the
     * tap area of a first-column tile starts at [feedMargin], clear of the screen edge (C6).
     */
    val tileTapInsideInset: Boolean get() = CarDisplay.isCar

    /**
     * A full-width row in a feed grid (list-view videos, playlists, the Continue Watching header) is
     * drawn in by one card [inset] before its tap area on the car, so it too stays [EdgeClearance]
     * from both screen edges with the grid's narrow [feedMargin].
     */
    fun rowTapInset(inset: Dp): Modifier = if (CarDisplay.isCar) Modifier.padding(horizontal = inset) else Modifier

    /** The start inset a list-view video row keeps inside its tap area: none on the car, where [rowTapInset] has it. */
    fun rowInnerStartInset(parent: Dp): Dp = if (CarDisplay.isCar) 0.dp else parent

    /** The car keeps every short last run as tiles; the parent turns it into wide list rows. */
    fun partialRows(parent: Set<Int>): Set<Int> = if (CarDisplay.isCar) emptySet() else parent

    /** A car tile is a thumbnail, a title and one small grey line of views and age: no channel picture, no menu button. */
    val tileShowsExtras: Boolean get() = !CarDisplay.isCar

    fun tileTitleLines(parent: Int): Int = if (CarDisplay.isCar) TILE_TITLE_LINES else parent

    /** The car's detail line is views and upload age only, on one line. */
    fun tileDetailIncludesChannel(parent: Boolean): Boolean = parent && !CarDisplay.isCar

    fun tileDetailLines(parent: Int): Int = if (CarDisplay.isCar) 1 else parent

    /** Smaller than the parent's tile title, so two lines fit under the thumbnail: 18 px on screen, like YouTube for cars. */
    @Composable
    fun tileTitleStyle(parent: TextStyle): TextStyle =
        if (CarDisplay.isCar) {
            MaterialTheme.typography.titleSmall.copy(fontSize = TileTitleSize, lineHeight = TileTitleLineHeight)
        } else {
            parent
        }

    /** The grey views and age line: 16 px on screen, like YouTube for cars. */
    fun tileDetailStyle(parent: TextStyle): TextStyle =
        if (CarDisplay.isCar) parent.copy(fontSize = TileDetailSize, lineHeight = TileDetailLineHeight) else parent

    /** The card's side inset: two of them are the gap between tiles, so the car's 15 dp gap (22 px) is 7.5 dp each. */
    fun cardInset(parent: Dp): Dp = if (CarDisplay.isCar) CardInset else parent

    fun tileDetailsTopPadding(parent: Dp): Dp = if (CarDisplay.isCar) TileDetailsTopPadding else parent

    /** Bottom tab icons, drawn to fill the car's taller bar. */
    fun navIconSize(parent: Dp): Dp = if (CarDisplay.isCar) NavIconSize else parent

    /** The tab label, a typography step larger on the car. */
    @Composable
    fun navLabelStyle(parent: TextStyle): TextStyle = if (CarDisplay.isCar) MaterialTheme.typography.labelLarge else parent

    /** Player buttons: easy to hit while parked. */
    fun playButtonSize(parent: Dp): Dp = if (CarDisplay.isCar) PlayPauseButtonSize else parent

    fun playIconSize(parent: Dp): Dp = if (CarDisplay.isCar) PlayPauseIconSize else parent

    fun skipButtonSize(parent: Dp): Dp = if (CarDisplay.isCar) SkipButtonSize else parent

    fun skipIconSize(parent: Dp): Dp = if (CarDisplay.isCar) SkipIconSize else parent

    fun overlayButtonSize(parent: Dp): Dp = if (CarDisplay.isCar) OverlayButtonSize else parent

    fun overlayIconSize(parent: Dp): Dp = if (CarDisplay.isCar) OverlayIconSize else parent

    /** The player's collapse chevron: a thin glyph that fills little of its box, so its box is drawn larger. */
    fun collapseIconSize(parent: Dp): Dp = if (CarDisplay.isCar) CollapseIconSize else parent

    /** Every icon button outside the player (top bars, back arrows): 56 dp touch with a 32 dp icon, the size Nuvio uses. */
    fun iconButtonModifier(): Modifier = if (CarDisplay.isCar) Modifier.size(IconButtonSize) else Modifier

    fun iconSize(parent: Dp): Dp = if (CarDisplay.isCar) IconSize else parent

    private val ListRowInset = 4.dp

    /** Full-width list rows (recent searches) end [EdgeClearance] from the edge: their own 12 dp plus this. */
    fun listRowInset(parent: Dp): Dp = if (CarDisplay.isCar) parent + ListRowInset else parent

    /** The floating video mini player rests only where the bottom tab bar shows, so it never covers settings, the keyboard or downloads. */
    fun miniPlayerAllowed(barOnScreen: Boolean): Boolean = !CarDisplay.isCar || barOnScreen

    /** The smallest tap area of any Material button, chip, switch or checkbox: the same 56 dp as the top bars' buttons. */
    fun minTouchTarget(parent: Dp): Dp = if (CarDisplay.isCar) MinTouchTarget else parent

    /** Music player icons (mini bar, second row, lyrics, queue): the same 32 dp as the other car icons. */
    fun musicIconSize(parent: Dp): Dp = if (CarDisplay.isCar) MusicIconSize else parent

    /** The Shorts floating window never opens on the car, whatever the setting says (OI-11). */
    fun shortsPipAllowed(parent: Boolean): Boolean = parent && !CarDisplay.isCar

    /** The strip under the video that grabs the seek bar. */
    fun seekTouchStrip(parent: Dp): Dp = if (CarDisplay.isCar) SeekTouchStrip else parent

    fun seekTrackRest(parent: Dp): Dp = if (CarDisplay.isCar) SeekTrackRest else parent

    fun seekTrackActive(parent: Dp): Dp = if (CarDisplay.isCar) SeekTrackActive else parent

    /**
     * The parent draws the line under the video on the strip's bottom edge, which is the video's
     * bottom edge, so the whole strip sits above it and a finger landing a little low hits the page
     * instead (OI-09). On the car a bar that can be dragged runs its line through the middle of the
     * strip, as in YouTube for cars; a display-only line stays on the video's bottom edge, as in YouTube.
     */
    fun seekLineAtStripBottom(
        parent: Boolean,
        enabled: Boolean,
    ): Boolean = if (CarDisplay.isCar) parent && !enabled else parent

    /**
     * The line under the video while the controls are hidden. On the car it only shows progress, as in
     * YouTube: a tap there brings up the controls like a tap anywhere on the video, and the bar shown
     * with the controls is the one to drag.
     */
    fun seekStripTouchable(parent: Boolean): Boolean = parent && !CarDisplay.isCar

    /** The bar under the video with the controls up keeps its dot at rest on the car; the always-visible line does not. */
    fun seekThumbAtRest(parent: Boolean): Boolean = parent && CarDisplay.isCar

    /** On the car the resting dot is a large red one (about 17 dp across); the parent shows it only while touched. */
    fun seekThumbRestScale(
        thumbAtRest: Boolean,
        parent: Float,
    ): Float = if (CarDisplay.isCar && thumbAtRest) SEEK_THUMB_REST_SCALE else parent

    /** The dot under a finger on the line under the video: larger still on the car (about 22 dp across). */
    fun seekThumbActiveScale(
        edgeAligned: Boolean,
        parent: Float,
    ): Float = if (CarDisplay.isCar && edgeAligned) SEEK_THUMB_ACTIVE_SCALE else parent

    /** The dot on the line under the video is solid red on the car, as in YouTube; the parent fills it with the surface colour. */
    fun seekThumbFill(
        edgeAligned: Boolean,
        parent: Color,
        accent: Color,
    ): Color = if (CarDisplay.isCar && edgeAligned) accent else parent

    /** The soft ring round the dot: on the car only while it is touched, fading in as the line thickens. */
    fun seekThumbHaloAlpha(
        parent: Float,
        expansion: Float,
    ): Float = if (CarDisplay.isCar) parent * expansion else parent

    /**
     * The unplayed part of the line under the video. The parent uses the theme's grey, which in the
     * car's day theme is dark and vanishes over dark video; on the car it is the player's see-through white.
     */
    fun seekTrackOverVideo(
        edgeAligned: Boolean,
        parent: Color,
        alpha: Float,
    ): Color = if (CarDisplay.isCar && edgeAligned) PlayerScrimContent.copy(alpha = alpha) else parent
}
