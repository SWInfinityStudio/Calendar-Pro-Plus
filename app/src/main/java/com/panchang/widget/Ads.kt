package com.panchang.widget

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsShowOptions

/** Standalone Unity Ads wrapper (Banner + Rewarded only; no interstitials). */
object Ads {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val pendingReady = ArrayList<() -> Unit>()
    private var initializing = false
    private var rewardedReady = false
    private var loading = false
    private var lastInitError: String? = null
    private var lastLoadError: String? = null

    /** [onReady] runs on the UI thread once Unity Ads is initialised (immediately if already ready). */
    fun init(activity: Activity, onReady: () -> Unit) {
        val gameId = BuildConfig.UNITY_GAME_ID.trim()
        if (gameId.isEmpty()) {
            lastInitError = "UNITY_GAME_ID is EMPTY (check ads.properties)"
            if (BuildConfig.DEBUG) {
                mainHandler.post {
                    Toast.makeText(activity.applicationContext, "Unity Init Error: $lastInitError", Toast.LENGTH_LONG).show()
                }
            }
            return
        }

        if (UnityAds.isInitialized) {
            loadRewarded()
            mainHandler.post(onReady)
            return
        }

        synchronized(pendingReady) { pendingReady.add(onReady) }
        if (initializing) return
        initializing = true

        val appCtx = activity.applicationContext
        UnityAds.initialize(
            appCtx,
            gameId,
            BuildConfig.DEBUG,
            object : IUnityAdsInitializationListener {
                override fun onInitializationComplete() {
                    initializing = false
                    lastInitError = null
                    loadRewarded()
                    val callbacks = synchronized(pendingReady) {
                        val copy = pendingReady.toList()
                        pendingReady.clear()
                        copy
                    }
                    mainHandler.post { callbacks.forEach { it() } }
                }

                override fun onInitializationFailed(
                    error: UnityAds.UnityAdsInitializationError?,
                    message: String?
                ) {
                    initializing = false
                    lastInitError = "${error?.name ?: "INIT_ERR"}: ${message ?: ""}".trim()
                    synchronized(pendingReady) { pendingReady.clear() }
                    if (BuildConfig.DEBUG) {
                        mainHandler.post {
                            Toast.makeText(appCtx, "Unity Init Failed [$gameId]: $lastInitError", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        )
    }

    fun loadRewarded() {
        val placementId = BuildConfig.UNITY_REWARDED_PLACEMENT_ID.trim()
        if (placementId.isEmpty() || !UnityAds.isInitialized || rewardedReady || loading) return
        loading = true
        UnityAds.load(
            placementId,
            object : IUnityAdsLoadListener {
                override fun onUnityAdsAdLoaded(placementId: String?) {
                    loading = false
                    rewardedReady = true
                    lastLoadError = null
                }

                override fun onUnityAdsFailedToLoad(
                    placementId: String?,
                    error: UnityAds.UnityAdsLoadError?,
                    message: String?
                ) {
                    loading = false
                    rewardedReady = false
                    lastLoadError = "${error?.name ?: "LOAD_ERR"}: ${message ?: ""}".trim()
                }
            }
        )
    }

    /** Shows a rewarded ad. [onReward] runs on the UI thread only if the user watched it to the end. */
    fun showRewarded(activity: Activity, onReward: () -> Unit, onUnavailable: (String) -> Unit) {
        val gameId = BuildConfig.UNITY_GAME_ID.trim()
        val placementId = BuildConfig.UNITY_REWARDED_PLACEMENT_ID.trim()
        if (!UnityAds.isInitialized) {
            init(activity) {}
            val debugInfo = if (BuildConfig.DEBUG) {
                "\n[gameId='$gameId' | ${lastInitError ?: "initializing..."}]"
            } else ""
            onUnavailable("Ads are not ready yet. Check your internet connection and try again.$debugInfo")
            return
        }
        if (!rewardedReady || placementId.isEmpty()) {
            val prevError = lastLoadError
            val wasLoading = loading
            loadRewarded()
            val debugInfo = if (BuildConfig.DEBUG) {
                val reason = prevError ?: if (wasLoading) "still loading..." else "retrying..."
                "\n[gameId='$gameId' | '$placementId' | $reason]"
            } else ""
            onUnavailable("The ad is still loading. Try again in a few seconds.$debugInfo")
            return
        }

        rewardedReady = false
        UnityAds.show(
            activity,
            placementId,
            UnityAdsShowOptions(),
            object : IUnityAdsShowListener {
                override fun onUnityAdsShowFailure(
                    placementId: String?,
                    error: UnityAds.UnityAdsShowError?,
                    message: String?
                ) {
                    loadRewarded()
                    val debugInfo = if (BuildConfig.DEBUG) "\n[${error?.name}: ${message ?: ""}]" else ""
                    mainHandler.post { onUnavailable("Could not show the ad. Please try again.$debugInfo") }
                }

                override fun onUnityAdsShowStart(placementId: String?) {}

                override fun onUnityAdsShowClick(placementId: String?) {}

                override fun onUnityAdsShowComplete(
                    placementId: String?,
                    state: UnityAds.UnityAdsShowCompletionState?
                ) {
                    loadRewarded()
                    mainHandler.post {
                        if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) {
                            onReward()
                        } else {
                            onUnavailable("Watch the full ad to unlock for ${Premium.DAYS} days.")
                        }
                    }
                }
            }
        )
    }
}
