package io.github.aedev.flow.service

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaDescription
import android.media.MediaMetadata
import android.media.browse.MediaBrowser
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import io.github.aedev.flow.R
import io.github.aedev.flow.player.EnhancedMusicPlayerManager
import io.github.aedev.flow.player.EnhancedPlayerManager
import io.github.aedev.flow.player.GlobalPlayerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.abs

/**
 * AAOS fork: the session the car's home screen media card reads.
 *
 * AAOS only treats apps with a MediaBrowserService as media sources, the card reads the session token
 * that service hands out. Flow plays videos and music in two
 * separate Media3 sessions, so this single framework session mirrors whichever one played last and
 * forwards the car's controls to it. The last item is saved to disk so the card can be refilled,
 * without network, after the app process has been closed.
 */
object FlowCarMediaSession {
    private const val TAG = "FlowCarMediaSession"
    private const val PREFS_NAME = "flow_car_media_card"
    private const val KEY_KIND = "kind"
    private const val KEY_TITLE = "title"
    private const val KEY_SUBTITLE = "subtitle"
    private const val KEY_ARTWORK_URL = "artwork_url"
    private const val KEY_POSITION_MS = "position_ms"
    private const val KEY_DURATION_MS = "duration_ms"
    private const val ARTWORK_FILE_NAME = "car_media_card_artwork.png"
    private const val POSITION_SAVE_INTERVAL_MS = 5_000L
    private const val OPEN_APP_PROMPT_MS = 15_000L

    // Car.CAR_EXTRA_BROWSE_SERVICE_FOR_SESSION: tells CarMediaService which browse service owns this session.
    private const val CAR_EXTRA_BROWSE_SERVICE_FOR_SESSION = "android.media.session.BROWSE_SERVICE"

    // androidx.media.utils.MediaConstants: AAOS shows a button that launches this PendingIntent.
    private const val EXTRA_ERROR_RESOLUTION_ACTION_LABEL = "android.media.extras.ERROR_RESOLUTION_ACTION_LABEL"
    private const val EXTRA_ERROR_RESOLUTION_ACTION_INTENT = "android.media.extras.ERROR_RESOLUTION_ACTION_INTENT"

    const val LAST_PLAYED_MEDIA_ID = "flow_last_played"
    const val CONTINUE_ID = "flow_continue"

    internal enum class Kind { VIDEO, MUSIC }

    private const val QUEUE_ITEM_ID = 1L

    private data class Item(
        val kind: Kind,
        val title: String,
        val subtitle: String?,
        val artworkUrl: String?,
    )

    private data class Playback(
        val isPlaying: Boolean,
        val isBuffering: Boolean,
        val positionMs: Long,
        val durationMs: Long,
    )

    private val mainHandler = Handler(Looper.getMainLooper())
    private val promptToken = Any()
    private var session: MediaSession? = null
    private var appContext: Context? = null
    private var observing = false
    private var item: Item? = null
    private var playback = Playback(isPlaying = false, isBuffering = false, positionMs = 0L, durationMs = 0L)
    private var lastSavedPositionMs = Long.MIN_VALUE
    private var promptShowing = false

    /** Called from Application.onCreate: mirrors both players into the car session. */
    fun startObserving(context: Context) {
        if (observing) return
        observing = true
        val ctx = context.applicationContext
        appContext = ctx
        FlowCarMediaServices.apply(ctx)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope.launch {
            combine(GlobalPlayerState.currentVideo, EnhancedPlayerManager.getInstance().playerState) { video, state ->
                video to state
            }.collect { (video, state) ->
                if (video == null) return@collect
                val manager = EnhancedPlayerManager.getInstance()
                onPlayerUpdate(
                    ctx,
                    Item(Kind.VIDEO, video.title, video.channelName.takeIf(String::isNotBlank), video.thumbnailUrl),
                    Playback(
                        isPlaying = state.isPlaying,
                        isBuffering = state.isBuffering,
                        positionMs = manager.getCurrentPosition(),
                        durationMs = manager.getDuration().takeIf { it > 0L } ?: (video.duration * 1000L),
                    ),
                )
            }
        }
        scope.launch {
            combine(EnhancedMusicPlayerManager.currentTrack, EnhancedMusicPlayerManager.playerState) { track, state ->
                track to state
            }.collect { (track, state) ->
                if (track == null) return@collect
                onPlayerUpdate(
                    ctx,
                    Item(Kind.MUSIC, track.title, track.artist.takeIf(String::isNotBlank), track.thumbnailUrl),
                    Playback(
                        isPlaying = state.isPlaying,
                        isBuffering = state.isBuffering,
                        positionMs = state.position,
                        durationMs = state.duration.takeIf { it > 0L } ?: (track.duration * 1000L),
                    ),
                )
            }
        }
    }

    /** Must be called on the main thread. */
    fun get(context: Context): MediaSession {
        session?.let { return it }
        val ctx = context.applicationContext
        appContext = ctx
        return MediaSession(ctx, TAG).apply {
            setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS)
            setExtras(browseExtras(ctx))
            launchPendingIntent(ctx, 0)?.let(::setSessionActivity)
            setCallback(callback, mainHandler)
            session = this
        }
    }

    internal fun browseExtras(context: Context) =
        Bundle().apply { putString(CAR_EXTRA_BROWSE_SERVICE_FOR_SESSION, FlowCarMediaServices.browseServiceClass(context)) }

    /**
     * Before this process first publishes an active state: if the car never linked to this process, swap to
     * the other launchable twin and name it in the session, so the car sees a new media source and rebuilds the card.
     */
    internal fun relinkBeforeFirstActive(context: Context) {
        val existing = session
        if (!FlowCarMediaServices.relinkIfNeeded(context)) return
        val mediaSession = get(context)
        if (existing != null) {
            // The car reads the extras when a session becomes active, so an already active one is toggled.
            mediaSession.isActive = false
            mediaSession.setExtras(browseExtras(context))
            mediaSession.isActive = true
        }
    }

    /**
     * Called when the car binds the browse service. If nothing has played in this process yet, refills
     * the session from disk as paused so the card shows the last item.
     */
    fun restoreIfEmpty(context: Context) {
        if (item != null) return
        val prefs = prefs(context)
        val title = prefs.getString(KEY_TITLE, null)?.takeIf(String::isNotBlank) ?: return
        val kind = runCatching { Kind.valueOf(prefs.getString(KEY_KIND, null).orEmpty()) }.getOrDefault(Kind.VIDEO)
        item = Item(kind, title, prefs.getString(KEY_SUBTITLE, null), prefs.getString(KEY_ARTWORK_URL, null))
        playback =
            Playback(
                isPlaying = false,
                isBuffering = false,
                positionMs = prefs.getLong(KEY_POSITION_MS, 0L),
                durationMs = prefs.getLong(KEY_DURATION_MS, 0L),
            )
        publishMetadata(context)
        publishPlaybackState(context)
        prefs.edit().putLong(FlowCarMediaServices.KEY_RESTORED_AT_MS, FlowCarMediaServices.clockMs()).apply()
    }

    /** Read-only text for the "Car media card" block in Settings, About; null unless this is a car. See [FlowCarMediaProbes]. */
    fun statusText(context: Context): String? = FlowCarMediaProbes.statusText(context, session)

    /** Root folder so the car's media screen shows a "Continue" tab instead of an empty list. */
    fun continueFolder(context: Context): MediaBrowser.MediaItem =
        MediaBrowser.MediaItem(
            MediaDescription
                .Builder()
                .setMediaId(CONTINUE_ID)
                .setTitle(context.getString(R.string.aaos_car_media_continue))
                .build(),
            MediaBrowser.MediaItem.FLAG_BROWSABLE,
        )

    /** Browse item for the car's media browser and the system's "recent" query. */
    fun lastPlayedBrowseItem(context: Context): MediaBrowser.MediaItem? {
        val prefs = prefs(context)
        val title = item?.title ?: prefs.getString(KEY_TITLE, null)?.takeIf(String::isNotBlank) ?: return null
        val subtitle = item?.subtitle ?: prefs.getString(KEY_SUBTITLE, null)
        val description =
            MediaDescription
                .Builder()
                .setMediaId(LAST_PLAYED_MEDIA_ID)
                .setTitle(title)
                .setSubtitle(subtitle)
                .setIconUri(carArtworkUri(context, artworkFile(context)))
                .build()
        return MediaBrowser.MediaItem(description, MediaBrowser.MediaItem.FLAG_PLAYABLE)
    }

    private fun onPlayerUpdate(
        context: Context,
        nextItem: Item,
        nextPlayback: Playback,
    ) {
        val current = item
        // The car follows whichever player is playing; a paused player only takes over an empty card.
        val takeOver = nextPlayback.isPlaying || current == null || current.kind == nextItem.kind
        if (!takeOver) return

        if (nextPlayback.isPlaying || nextPlayback.isBuffering) relinkBeforeFirstActive(context)

        val itemChanged = current != nextItem
        item = nextItem
        val stateChanged =
            playback.isPlaying != nextPlayback.isPlaying ||
                playback.isBuffering != nextPlayback.isBuffering ||
                playback.durationMs != nextPlayback.durationMs ||
                (!nextPlayback.isPlaying && abs(playback.positionMs - nextPlayback.positionMs) >= 2_000L)
        playback = nextPlayback

        if (itemChanged) {
            saveItem(context, nextItem)
            if (current?.artworkUrl != nextItem.artworkUrl) loadArtwork(context, nextItem.artworkUrl)
            publishMetadata(context)
        }
        savePlayback(context, force = itemChanged || stateChanged)
        if (itemChanged || stateChanged) {
            if (stateChanged && !itemChanged && playback.durationMs > 0L) publishMetadata(context)
            publishPlaybackState(context)
        }
    }

    private val callback =
        object : MediaSession.Callback() {
            override fun onPlay() = handlePlay("play")

            override fun onPlayFromMediaId(
                mediaId: String?,
                extras: Bundle?,
            ) = handlePlay("play from id")

            override fun onPause() {
                recordCommand("pause")
                pauseCurrent()
            }

            override fun onStop() {
                recordCommand("stop")
                pauseCurrent()
            }

            override fun onSeekTo(pos: Long) {
                recordCommand("seek")
                when (item?.kind) {
                    Kind.VIDEO -> EnhancedPlayerManager.getInstance().getPlayer()?.seekTo(pos.coerceAtLeast(0L))
                    Kind.MUSIC -> EnhancedMusicPlayerManager.seekTo(pos.coerceAtLeast(0L))
                    null -> Unit
                }
            }

            override fun onSkipToNext() {
                recordCommand("next")
                if (item?.kind == Kind.MUSIC) EnhancedMusicPlayerManager.player?.seekToNext()
            }

            override fun onSkipToPrevious() {
                recordCommand("previous")
                if (item?.kind == Kind.MUSIC) EnhancedMusicPlayerManager.player?.seekToPrevious()
            }

            override fun onCustomAction(
                action: String,
                extras: Bundle?,
            ) {
                if (action == FlowCarMediaPolicy.SKIP_FORWARD_ACTION) handleSkipForward()
            }
        }

    /** Moves a loaded video's position only: it never starts playback. */
    private fun handleSkipForward() {
        val ctx = appContext ?: return
        recordCommand("forward 30 s")
        val player = EnhancedPlayerManager.getInstance().getPlayer()
        val action = FlowCarMediaPolicy.skipAction(item?.kind, playerHasItem = player != null && player.mediaItemCount > 0)
        if (action == CarSkipAction.PROMPT) showOpenAppPrompt(ctx)
        if (action != CarSkipAction.MOVE || player == null) return
        // A finished video can still be set to play, and a seek would resume it with the app off screen.
        if (!appOnScreen()) player.pause()
        val durationMs = player.duration.takeIf { it > 0L } ?: playback.durationMs
        player.seekTo(FlowCarMediaPolicy.skipTarget(player.currentPosition, durationMs))
    }

    private fun pauseCurrent() {
        when (item?.kind) {
            Kind.VIDEO -> EnhancedPlayerManager.getInstance().getPlayer()?.pause()
            Kind.MUSIC -> EnhancedMusicPlayerManager.pause()
            null -> Unit
        }
    }

    /** The package of the app that sent the command being handled; only valid inside a session callback. */
    private fun controllerPackage(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) session?.currentControllerInfo?.packageName ?: "unknown" else "unknown"

    private fun recordCommand(command: String) {
        appContext?.let { FlowCarMediaProbes.recordCommand(it, controllerPackage(), command) }
    }

    private fun appOnScreen() =
        ProcessLifecycleOwner
            .get()
            .lifecycle.currentState
            .isAtLeast(Lifecycle.State.STARTED)

    private fun handlePlay(command: String) {
        val ctx = appContext ?: return
        recordCommand(command)
        val kind = item?.kind
        val onScreen = appOnScreen()
        val hasItem =
            when (kind) {
                Kind.VIDEO -> (EnhancedPlayerManager.getInstance().getPlayer()?.mediaItemCount ?: 0) > 0
                Kind.MUSIC -> (EnhancedMusicPlayerManager.player?.mediaItemCount ?: 0) > 0
                null -> false
            }
        val action = FlowCarMediaPolicy.playAction(kind, onScreen, hasItem)
        when (action) {
            CarPlayAction.PLAY -> if (kind == Kind.VIDEO) EnhancedPlayerManager.getInstance().play() else EnhancedMusicPlayerManager.play()
            CarPlayAction.OPEN_APP_PROMPT -> showOpenAppPrompt(ctx)
            CarPlayAction.RESUME_MUSIC -> resumeMusic(ctx)
        }
        if (!onScreen) {
            val result =
                when (action) {
                    CarPlayAction.OPEN_APP_PROMPT -> "open-app prompt shown in title"
                    CarPlayAction.RESUME_MUSIC -> "music resumed from saved queue"
                    CarPlayAction.PLAY -> "${kind?.name?.lowercase(Locale.US) ?: "item"} played"
                }
            FlowCarMediaProbes.recordOffScreenPlay(ctx, controllerPackage(), result)
        }
    }

    /** Music can play without the app open: ask the music service to resume its saved queue. */
    private fun resumeMusic(context: Context) {
        val token = SessionToken(context, ComponentName(context, Media3MusicService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            {
                val controller = runCatching { future.get() }.getOrNull()
                if (controller == null) {
                    showOpenAppPrompt(context)
                    return@addListener
                }
                // An empty player makes Media3 call Media3MusicService.onPlaybackResumption.
                controller.play()
                mainHandler.postDelayed({ controller.release() }, 10_000L)
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    /**
     * Video can only play inside the app, and Android blocks a background app from opening its own
     * activity, so the title says to open Flow for a moment. Google's launcher also gets a media error
     * with an "Open Flow" button whose PendingIntent it launches; other home apps keep the paused card.
     */
    private fun showOpenAppPrompt(context: Context) {
        val mediaSession = get(context)
        val appName = context.applicationInfo.loadLabel(context.packageManager).toString()
        // The flag is raised afterwards, or publishing the paused state would put the real title straight back.
        promptShowing = false
        publishCard(
            context,
            FlowCarMediaPolicy.promptText(context.getString(R.string.aaos_car_media_open_app_title, appName), appName, item?.title),
        )
        when (FlowCarMediaPolicy.promptStyle(FlowCarMediaServices.homePackage(context))) {
            CarPromptStyle.ERROR_AND_TITLE -> publishOpenAppError(context, mediaSession, appName)
            CarPromptStyle.TITLE_ONLY -> publishPlaybackState(context)
        }
        promptShowing = true
        // Set last: publishPlaybackState cancels the timer.
        mainHandler.removeCallbacksAndMessages(promptToken)
        mainHandler.postAtTime(
            {
                if (promptShowing || mediaSession.controller.playbackState?.state == PlaybackState.STATE_ERROR) {
                    publishPlaybackState(context)
                }
            },
            promptToken,
            SystemClock.uptimeMillis() + OPEN_APP_PROMPT_MS,
        )
    }

    private fun publishOpenAppError(
        context: Context,
        mediaSession: MediaSession,
        appName: String,
    ) {
        val pendingIntent = launchPendingIntent(context, 1) ?: return
        mediaSession.setPlaybackState(
            PlaybackState
                .Builder()
                .setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PLAY_FROM_MEDIA_ID)
                .setState(PlaybackState.STATE_ERROR, playback.positionMs, 0f, SystemClock.elapsedRealtime())
                .setErrorMessage(context.getString(R.string.aaos_car_media_open_app_message, appName))
                .setExtras(
                    Bundle().apply {
                        putString(EXTRA_ERROR_RESOLUTION_ACTION_LABEL, context.getString(R.string.aaos_car_media_open_app_action, appName))
                        putParcelable(EXTRA_ERROR_RESOLUTION_ACTION_INTENT, pendingIntent)
                    },
                ).build(),
        )
    }

    private fun publishMetadata(context: Context) {
        promptShowing = false
        val current = item ?: return
        publishCard(
            context,
            FlowCarMediaPolicy.cardText(
                title = current.title,
                subtitle = current.subtitle,
                savedTitle = prefs(context).getString(KEY_TITLE, null),
                appName = context.applicationInfo.loadLabel(context.packageManager).toString(),
            ),
        )
    }

    private fun publishCard(
        context: Context,
        text: CarCardText,
    ) {
        val builder =
            MediaMetadata
                .Builder()
                .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, LAST_PLAYED_MEDIA_ID)
                .putString(MediaMetadata.METADATA_KEY_TITLE, text.title)
                .putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE, text.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, text.subtitle)
                .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, text.subtitle)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, text.album)
        // AAOS only shows artwork from a local content:// URI, so the saved image is served by FlowCarMediaArtworkProvider.
        val artwork = carArtworkUri(context, artworkFile(context))
        artwork?.toString()?.let { uri ->
            builder.putString(MediaMetadata.METADATA_KEY_ART_URI, uri)
            builder.putString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI, uri)
            builder.putString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI, uri)
        }
        if (playback.durationMs > 0L) builder.putLong(MediaMetadata.METADATA_KEY_DURATION, playback.durationMs)
        val mediaSession = get(context)
        // Some car strips read the queue instead of the metadata, so it holds the same single item.
        val queueDescription =
            MediaDescription
                .Builder()
                .setMediaId(LAST_PLAYED_MEDIA_ID)
                .setTitle(text.title)
                .setSubtitle(text.subtitle)
                .setIconUri(artwork)
                .build()
        runCatching {
            mediaSession.setMetadata(builder.build())
            mediaSession.setQueue(listOf(MediaSession.QueueItem(queueDescription, QUEUE_ITEM_ID)))
        }.onFailure { error -> Log.w(TAG, "Failed to publish metadata", error) }
        mediaSession.isActive = true
    }

    private fun publishPlaybackState(context: Context) {
        if (promptShowing) publishMetadata(context)
        val current = playback
        val state =
            when {
                current.isBuffering -> PlaybackState.STATE_BUFFERING
                current.isPlaying -> PlaybackState.STATE_PLAYING
                else -> PlaybackState.STATE_PAUSED
            }
        val actions = FlowCarMediaPolicy.carActions(item?.kind)
        mainHandler.removeCallbacksAndMessages(promptToken)
        val builder =
            PlaybackState
                .Builder()
                .setActions(actions)
                .setActiveQueueItemId(QUEUE_ITEM_ID)
                .setState(state, current.positionMs.coerceAtLeast(0L), if (current.isPlaying) 1f else 0f, SystemClock.elapsedRealtime())
        if (FlowCarMediaPolicy.offersSkipForward(item?.kind)) {
            builder.addCustomAction(
                PlaybackState.CustomAction
                    .Builder(
                        FlowCarMediaPolicy.SKIP_FORWARD_ACTION,
                        context.getString(R.string.aaos_car_media_skip_forward),
                        R.drawable.ic_car_forward_30,
                    ).build(),
            )
        }
        get(context).setPlaybackState(builder.build())
    }

    private fun saveItem(
        context: Context,
        next: Item,
    ) {
        val prefs = prefs(context)
        if (prefs.getString(KEY_ARTWORK_URL, null) != next.artworkUrl) {
            runCatching { artworkFile(context).delete() }
        }
        // A blank title never replaces the last good one, which the card falls back to.
        if (next.title.isNotBlank()) prefs.edit().putString(KEY_TITLE, next.title).apply()
        prefs
            .edit()
            .putString(KEY_KIND, next.kind.name)
            .putString(KEY_SUBTITLE, next.subtitle)
            .putString(KEY_ARTWORK_URL, next.artworkUrl)
            .apply()
        lastSavedPositionMs = Long.MIN_VALUE
    }

    private fun savePlayback(
        context: Context,
        force: Boolean,
    ) {
        val positionMs = playback.positionMs
        if (!force && lastSavedPositionMs != Long.MIN_VALUE && abs(positionMs - lastSavedPositionMs) < POSITION_SAVE_INTERVAL_MS) {
            return
        }
        lastSavedPositionMs = positionMs
        prefs(context)
            .edit()
            .putLong(KEY_POSITION_MS, positionMs.coerceAtLeast(0L))
            .putLong(KEY_DURATION_MS, playback.durationMs.coerceAtLeast(0L))
            .apply()
    }

    private fun loadArtwork(
        context: Context,
        url: String?,
    ) {
        if (url.isNullOrBlank()) return
        CoroutineScope(Dispatchers.IO).launch {
            val bitmap = runCatching { downloadCarArtwork(url) }.getOrNull() ?: return@launch
            runCatching { FileOutputStream(artworkFile(context)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } }
            withContext(Dispatchers.Main) {
                if (item?.artworkUrl == url) publishMetadata(context)
            }
        }
    }

    internal fun artworkFileForProvider(context: Context): File = artworkFile(context)

    private fun launchPendingIntent(
        context: Context,
        requestCode: Int,
    ): PendingIntent? {
        val intent =
            context.packageManager
                .getLaunchIntentForPackage(context.packageName)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                ?: return null
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    internal fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun artworkFile(context: Context) = File(context.applicationContext.filesDir, ARTWORK_FILE_NAME)
}
