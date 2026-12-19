package com.panchang.widget

import android.app.Activity
import android.os.Handler
import android.os.Looper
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

    /** [onReady] runs on the UI thread once Unity Ads is initialised (immediately if already ready). */
    fun init(activity: Activity, onReady: () -> Unit) {
        val gameId = BuildConfig.UNITY_GAME_ID.trim()
        if (gameId.isEmpty()) return

        if (UnityAds.isInitialized()) {
            loadRewarded()
            mainHandler.post(onReady)
            return
        }

        synchronized(pendingReady) { pendingReady.add(onReady) }
        if (initializing) return
        initializing = true

        UnityAds.initialize(
            activity.applicationContext,
            gameId,
            BuildConfig.DEBUG,
            object : IUnityAdsInitializationListener {
                override fun onInitializationComplete() {
                    initializing = false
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
                    synchronized(pendingReady) { pendingReady.clear() }
                }
            }
        )
    }

    fun loadRewarded() {
        val placementId = BuildConfig.UNITY_REWARDED_PLACEMENT_ID.trim()
        if (placementId.isEmpty() || !UnityAds.isInitialized() || rewardedReady || loading) return
        loading = true
        UnityAds.load(
            placementId,
            object : IUnityAdsLoadListener {
                override fun onUnityAdsAdLoaded(placementId: String?) {
                    loading = false
                    rewardedReady = true
                }

                override fun onUnityAdsFailedToLoad(
                    placementId: String?,
                    error: UnityAds.UnityAdsLoadError?,
                    message: String?
                ) {
                    loading = false
                    rewardedReady = false
                }
            }
        )
    }

    /** Shows a rewarded ad. [onReward] runs on the UI thread only if the user watched it to the end. */
    fun showRewarded(activity: Activity, onReward: () -> Unit, onUnavailable: (String) -> Unit) {
        val placementId = BuildConfig.UNITY_REWARDED_PLACEMENT_ID.trim()
        if (!UnityAds.isInitialized()) {
            init(activity) {}
            onUnavailable("Ads are not ready yet. Check your internet connection and try again.")
            return
        }
        if (!rewardedReady || placementId.isEmpty()) {
            loadRewarded()
            onUnavailable("The ad is still loading. Try again in a few seconds.")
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
                    mainHandler.post { onUnavailable("Could not show the ad. Please try again.") }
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
