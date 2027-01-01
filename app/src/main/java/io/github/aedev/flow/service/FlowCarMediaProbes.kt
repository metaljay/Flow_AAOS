package io.github.aedev.flow.service

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.provider.Settings
import io.github.aedev.flow.player.EnhancedMusicPlayerManager
import io.github.aedev.flow.utils.CarDisplay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * AAOS fork (C8): read-only probes for the "Car media card" block in Settings, About (cars only). Nobody can read logs
 * off the car, so these record who pressed the strip's buttons, what the app sent and what happened when it left the
 * screen. Stored in the card preferences; nothing is sent anywhere.
 */
internal object FlowCarMediaProbes {
    private const val FEATURE_CAR_TEMPLATES_HOST_MEDIA = "android.software.car.templates_host.media"
    private const val KEY_COMMANDS = "probe_commands"
    private const val KEY_LEAVE = "probe_leave"
    private const val KEY_OFFSCREEN_PLAY = "probe_offscreen_play"
    private const val SEPARATOR = '|'

    fun recordCommand(
        context: Context,
        controllerPackage: String,
        command: String,
    ) {
        if (!onCar(context)) return
        val prefs = FlowCarMediaSession.prefs(context)
        val line = "$controllerPackage$SEPARATOR$command$SEPARATOR${FlowCarMediaServices.clockMs()}"
        prefs.edit().putString(KEY_COMMANDS, FlowCarMediaPolicy.appendBounded(prefs.getString(KEY_COMMANDS, null), line)).apply()
    }

    fun recordLeave(
        context: Context,
        videoActive: Boolean,
        videoKept: Boolean,
    ) {
        if (!CarDisplay.isCar) return
        val summary =
            FlowCarMediaPolicy.leaveSummary(
                videoActive = videoActive,
                videoKept = videoKept,
                musicPlaying = EnhancedMusicPlayerManager.playerState.value.isPlaying,
            )
        FlowCarMediaSession
            .prefs(context)
            .edit()
            .putString(KEY_LEAVE, "${FlowCarMediaServices.clockMs()}$SEPARATOR$summary")
            .apply()
    }

    fun recordOffScreenPlay(
        context: Context,
        controllerPackage: String,
        result: String,
    ) {
        if (!onCar(context)) return
        FlowCarMediaSession
            .prefs(context)
            .edit()
            .putString(KEY_OFFSCREEN_PLAY, "${FlowCarMediaServices.clockMs()}$SEPARATOR$controllerPackage$SEPARATOR$result")
            .apply()
    }

    /** Not CarDisplay.isCar: that is only set once an activity exists, and the card can press Play before then. */
    private fun onCar(context: Context) = context.packageManager.hasSystemFeature(PackageManager.FEATURE_AUTOMOTIVE)

    /** Null unless this is a car, so phones show nothing. */
    fun statusText(
        context: Context,
        session: MediaSession?,
    ): String? {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        if (!onCar(appContext)) return null
        val time = DateTimeFormatter.ofPattern("d MMM HH:mm:ss", Locale.US).withZone(ZoneId.systemDefault())

        fun at(ms: Long) = time.format(Instant.ofEpochMilli(ms))
        val prefs = FlowCarMediaSession.prefs(appContext)
        val clients = FlowCarMediaServices.readRootClients(appContext)

        fun describe(raw: String): String {
            val rest = raw.substringAfter('|', "")
            return if (raw.substringBefore('|') == "ran") "ran at ${at(rest.toLongOrNull() ?: 0L)}" else "skipped: $rest"
        }
        val outcome = FlowCarMediaServices.relinkOutcome
        val lastOutcome = prefs.getString(FlowCarMediaServices.KEY_RELINK_OUTCOME, null)
        val switchLine =
            when {
                outcome != null -> "Twin switch this session: ${describe(outcome)}"
                lastOutcome != null -> "Twin switch: not yet this session (last: ${describe(lastOutcome)})"
                else -> "Twin switch: not yet this session"
            }
        val restored = prefs.getLong(FlowCarMediaServices.KEY_RESTORED_AT_MS, 0L)
        return buildString {
            appendLine("Car media feature: ${if (pm.hasSystemFeature(FEATURE_CAR_TEMPLATES_HOST_MEDIA)) "yes" else "no"}")
            appendLine("Media service on: ${FlowCarMediaServices.twinName(appContext)}")
            appendLine("Home app: ${FlowCarMediaServices.homePackage(appContext) ?: "unknown"}")
            appendLine("Last apps that connected (${clients.size} of ${FlowCarMediaServices.MAX_ROOT_CLIENTS}):")
            if (clients.isEmpty()) appendLine("  none yet")
            clients.asReversed().forEach { (pkg, ms) -> appendLine("  $pkg, ${at(ms)}") }
            appendLine(switchLine)
            appendLine("Saved item restored: ${if (restored > 0L) at(restored) else "not yet"}")
            appendLine("Sending now: ${sendingNow(session)}")
            val commands =
                prefs
                    .getString(KEY_COMMANDS, null)
                    .orEmpty()
                    .lines()
                    .filter(String::isNotBlank)
            appendLine("Last commands from the car (${commands.size} of ${FlowCarMediaPolicy.MAX_PROBE_LINES}):")
            if (commands.isEmpty()) appendLine("  none yet")
            commands.asReversed().forEach { line ->
                val parts = line.split(SEPARATOR)
                appendLine(
                    "  ${parts.getOrElse(0) { "?" }}: ${parts.getOrElse(1) { "?" }}, ${at(parts.getOrNull(2)?.toLongOrNull() ?: 0L)}",
                )
            }
            val leave = prefs.getString(KEY_LEAVE, null)?.split(SEPARATOR, limit = 2)
            appendLine(
                "Last time Flow left the screen: " +
                    if (leave != null && leave.size == 2) "${at(leave[0].toLongOrNull() ?: 0L)}, ${leave[1]}" else "not yet",
            )
            val allowed = if (Settings.canDrawOverlays(appContext)) "allowed" else "not allowed (needs \"Display over other apps\")"
            appendLine("Open from the card: $allowed")
            appendLine("Permission screen on this car: ${permissionScreen(appContext)}")
            val offScreen = prefs.getString(KEY_OFFSCREEN_PLAY, null)?.split(SEPARATOR, limit = 3)
            append(
                "Last play from the car while off screen: " +
                    if (offScreen != null && offScreen.size == 3) {
                        "${at(offScreen[0].toLongOrNull() ?: 0L)}, ${offScreen[1]}, ${offScreen[2]}"
                    } else {
                        "not yet"
                    },
            )
        }
    }

    /** The About row tries the app's own page first, then the general one, so this names whichever it would open. */
    private fun permissionScreen(context: Context): String {
        val action = Settings.ACTION_MANAGE_OVERLAY_PERMISSION
        val pm = context.packageManager
        val own = Intent(action, Uri.parse("package:${context.packageName}")).resolveActivity(pm)
        if (own != null) return "${own.flattenToShortString()} (this app's page)"
        val general = Intent(action).resolveActivity(pm) ?: return "none"
        return "${general.flattenToShortString()} (general page)"
    }

    private fun sendingNow(session: MediaSession?): String {
        val controller = session?.controller ?: return "session not created"
        val metadata = controller.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
        val subtitle = metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
        val picture =
            when {
                metadata == null -> "none"

                !metadata.getString(MediaMetadata.METADATA_KEY_ART_URI).isNullOrBlank() -> "file"

                metadata.getBitmap(MediaMetadata.METADATA_KEY_ART) != null ||
                    metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) != null ||
                    metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON) != null -> "bitmap"

                else -> "none"
            }
        val state =
            when (val code = controller.playbackState?.state) {
                PlaybackState.STATE_PLAYING -> "playing"
                PlaybackState.STATE_PAUSED -> "paused"
                PlaybackState.STATE_BUFFERING -> "buffering"
                PlaybackState.STATE_ERROR -> "error"
                PlaybackState.STATE_NONE, null -> "no state"
                else -> "state $code"
            }
        val queue = if (controller.queue.isNullOrEmpty()) "no" else "yes"
        val buttons =
            FlowCarMediaPolicy.buttonNames(
                actions = controller.playbackState?.actions ?: 0L,
                extra =
                    controller.playbackState
                        ?.customActions
                        .orEmpty()
                        .any { it.action == FlowCarMediaPolicy.SKIP_FORWARD_ACTION },
            )
        return "title \"${FlowCarMediaPolicy.preview(title)}\", subtitle ${if (subtitle.isNullOrBlank()) "no" else "yes"}, " +
            "picture $picture, state $state, queue $queue, buttons: $buttons"
    }
}
