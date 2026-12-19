package io.github.aedev.flow.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/** AAOS fork: the launchable twin of [FlowCarMediaBrowserService], switched on only where the car's media app can redirect to Flow. */
class FlowCarLaunchableMediaService : FlowCarMediaBrowserService()

/**
 * A second, identical launchable twin. The car only rebuilds its link to Flow's media service (a force-stop or
 * update kills it) when the service the app names changes, so [FlowCarMediaServices.relinkIfNeeded] swaps between
 * the two twins at the first play when the car has not linked since the process started.
 */
class FlowCarLaunchableMediaServiceB : FlowCarMediaBrowserService()

/**
 * Launchable opt-in refills the car's media card after a restart, but without the redirect it makes the
 * app icon open the car's media screen, so on a car with the feature exactly one launchable twin is enabled
 * and the plain service is off; elsewhere both twins are off.
 */
object FlowCarMediaServices {
    private const val FEATURE_TEMPLATES_HOST_MEDIA = "android.software.car.templates_host.media"

    private val twinA = FlowCarLaunchableMediaService::class.java
    private val twinB = FlowCarLaunchableMediaServiceB::class.java

    /** Set when a client other than Flow binds the browse service: the car's link to this process is alive. */
    @Volatile
    private var carLinked = false

    private var relinkChecked = false

    internal const val KEY_ROOT_CLIENTS = "root_clients"
    internal const val KEY_RELINK_OUTCOME = "relink_outcome"
    internal const val KEY_RESTORED_AT_MS = "restored_at_ms"
    internal const val MAX_ROOT_CLIENTS = 6

    /** Wall clock, replaceable in host tests. */
    internal var clockMs: () -> Long = { System.currentTimeMillis() }

    @Volatile
    private var carLinkedBy: String? = null

    /** This process's twin-switch outcome: "ran|ms" or "skipped|reason"; null until the switch is checked. */
    @Volatile
    internal var relinkOutcome: String? = null
        private set

    /** Start-up: keeps whichever twin is enabled (twin A on a first install) and never swaps, as the car may be binding now. */
    fun apply(context: Context) {
        if (hasRedirect(context)) {
            val current = enabledTwin(context)
            set(context, current, PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
            set(context, other(current), PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
            set(context, FlowCarMediaBrowserService::class.java, PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
        } else {
            set(context, twinA, PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
            set(context, twinB, PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
            set(context, FlowCarMediaBrowserService::class.java, PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        }
    }

    fun browseServiceClass(context: Context): String =
        (if (hasRedirect(context)) enabledTwin(context) else FlowCarMediaBrowserService::class.java).name

    internal fun markCarLinked() {
        carLinked = true
    }

    /** The package of the default home-screen app, or null when it cannot be resolved. */
    internal fun homePackage(context: Context): String? {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved =
            runCatching {
                context.packageManager
                    .resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
                    ?.activityInfo
                    ?.packageName
            }.getOrNull()
        return resolved?.takeIf { it != "android" }
    }

    /**
     * True only for the home-screen app (the default one, or any client offering a HOME screen): the card's link is the
     * launcher's. Never Flow, a phone's Bluetooth, or `com.android.car.media`, which binds when the app icon opens Flow
     * through it while the launcher's link can still be dead.
     */
    internal fun isCarClient(
        context: Context,
        clientPackage: String,
    ): Boolean {
        if (clientPackage == context.packageName) return false
        if (clientPackage == homePackage(context)) return true
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(clientPackage)
        return runCatching { context.packageManager.queryIntentActivities(homeIntent, 0).isNotEmpty() }.getOrDefault(false)
    }

    /**
     * Called by the browse service's onGetRoot (binder thread). Remembers the client (last [MAX_ROOT_CLIENTS], in the
     * card's preferences) and counts it as the car only when it is the home-screen app.
     */
    @Synchronized
    internal fun onRootClient(
        context: Context,
        clientPackage: String,
    ) {
        val appContext = context.applicationContext
        val entries = readRootClients(appContext) + (clientPackage to clockMs())
        FlowCarMediaSession
            .prefs(appContext)
            .edit()
            .putString(KEY_ROOT_CLIENTS, entries.takeLast(MAX_ROOT_CLIENTS).joinToString("\n") { "${it.first}|${it.second}" })
            .apply()
        if (isCarClient(appContext, clientPackage)) {
            carLinkedBy = clientPackage
            markCarLinked()
        }
    }

    internal fun readRootClients(context: Context): List<Pair<String, Long>> =
        FlowCarMediaSession.prefs(context).getString(KEY_ROOT_CLIENTS, null).orEmpty().lines().mapNotNull { line ->
            val at = line.lastIndexOf('|')
            val time = if (at > 0) line.substring(at + 1).toLongOrNull() else null
            if (time == null) null else line.substring(0, at) to time
        }

    internal fun twinName(context: Context): String =
        when (enabledTwinOrNull(context)) {
            twinA -> "twin A"
            twinB -> "twin B"
            else -> "plain"
        }

    private fun enabledTwinOrNull(context: Context): Class<*>? = listOf(twinA, twinB).firstOrNull { isEnabled(context, it) }

    private fun recordRelinkOutcome(
        context: Context,
        outcome: String,
    ) {
        relinkOutcome = outcome
        FlowCarMediaSession
            .prefs(context)
            .edit()
            .putString(KEY_RELINK_OUTCOME, outcome)
            .apply()
    }

    /**
     * Called once, just before this process first publishes an active (playing or buffering) state. If the car
     * has not bound the browse service since the process started, its link may be dead (force-stop, update), so
     * this switches on the other twin and then switches off the old one. Returns true when it swapped, and the
     * caller must then name [browseServiceClass] in the session's extras before publishing.
     */
    fun relinkIfNeeded(context: Context): Boolean {
        if (relinkChecked) return false
        relinkChecked = true
        if (carLinked) {
            recordRelinkOutcome(context, "skipped|car already linked by ${carLinkedBy ?: "unknown"}")
            return false
        }
        if (!hasRedirect(context)) {
            recordRelinkOutcome(context, "skipped|no car media feature")
            return false
        }
        val old = enabledTwin(context)
        set(context, other(old), PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
        set(context, old, PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
        recordRelinkOutcome(context, "ran|${clockMs()}")
        return true
    }

    /** Test hook: forget the car's link and the once-per-process check. */
    internal fun resetForTest() {
        carLinked = false
        carLinkedBy = null
        relinkOutcome = null
        relinkChecked = false
        clockMs = { System.currentTimeMillis() }
    }

    private fun other(twin: Class<*>): Class<*> = if (twin == twinA) twinB else twinA

    /** The twin that is switched on (both are off in the manifest); twin A when neither is. */
    private fun enabledTwin(context: Context): Class<*> = listOf(twinA, twinB).firstOrNull { isEnabled(context, it) } ?: twinA

    private fun isEnabled(
        context: Context,
        cls: Class<*>,
    ) = context.packageManager.getComponentEnabledSetting(ComponentName(context, cls)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED

    private fun hasRedirect(context: Context) = context.packageManager.hasSystemFeature(FEATURE_TEMPLATES_HOST_MEDIA)

    private fun set(
        context: Context,
        cls: Class<*>,
        state: Int,
    ) {
        val pm = context.packageManager
        val component = ComponentName(context, cls)
        if (pm.getComponentEnabledSetting(component) != state) {
            pm.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
        }
    }
}
