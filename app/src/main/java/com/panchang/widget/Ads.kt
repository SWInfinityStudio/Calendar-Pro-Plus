package com.panchang.widget

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.startapp.sdk.adsbase.Ad
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.StartAppSDK
import com.startapp.sdk.adsbase.adlisteners.AdDisplayListener
import com.startapp.sdk.adsbase.adlisteners.AdEventListener
import com.startapp.sdk.adsbase.adlisteners.VideoListener

/** Start.io SDK wrapper (Banner + Rewarded Video only; return/interstitial ads disabled). */
object Ads {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var configured = false
    private var rewardedAd: StartAppAd? = null
    private var rewardedReady = false
    private var loading = false
    private var lastLoadError: String? = null

    /** Configures Start.io test mode (debug only), preloads a rewarded video, and runs [onReady] on UI thread. */
    fun init(activity: Activity, onReady: () -> Unit) {
        val appId = BuildConfig.STARTIO_APP_ID.trim()
        if (appId.isEmpty()) return

        if (!configured) {
            configured = true
            StartAppSDK.setTestAdsEnabled(BuildConfig.DEBUG)
        }
        loadRewarded(activity.applicationContext)
        mainHandler.post(onReady)
    }

    fun loadRewarded(ctx: Context) {
        if (BuildConfig.STARTIO_APP_ID.trim().isEmpty() || rewardedReady || loading) return
        loading = true
        val appCtx = ctx.applicationContext
        val ad = StartAppAd(appCtx)
        rewardedAd = ad
        ad.loadAd(
            StartAppAd.AdMode.REWARDED_VIDEO,
            object : AdEventListener {
                override fun onReceiveAd(ad: Ad) {
                    loading = false
                    rewardedReady = true
                    lastLoadError = null
                }

                override fun onFailedToReceiveAd(ad: Ad?) {
                    loading = false
                    rewardedReady = false
                    rewardedAd = null
                    lastLoadError = ad?.errorMessage ?: "No fill"
                }
            }
        )
    }

    /** Shows a rewarded video ad. [onReward] runs on the UI thread only if the user watched it to completion. */
    fun showRewarded(activity: Activity, onReward: () -> Unit, onUnavailable: (String) -> Unit) {
        val appCtx = activity.applicationContext
        if (!configured) {
            init(activity) {}
        }
        val ad = rewardedAd
        if (!rewardedReady || ad == null) {
            val reason = lastLoadError
            loadRewarded(appCtx)
            val debugInfo = if (BuildConfig.DEBUG && !reason.isNullOrBlank()) " [$reason]" else ""
            onUnavailable("The ad is still loading. Try again in a few seconds.$debugInfo")
            return
        }

        rewardedReady = false
        rewardedAd = null

        var earned = false
        var closed = false
        var finished = false

        ad.setVideoListener(VideoListener {
            mainHandler.post {
                earned = true
                if (closed && !finished) {
                    finished = true
                    onReward()
                }
            }
        })

        val started = ad.showAd(object : AdDisplayListener {
            override fun adHidden(ad: Ad) {
                mainHandler.post {
                    closed = true
                    loadRewarded(appCtx)
                    if (!finished) {
                        finished = true
                        if (earned) {
                            onReward()
                        } else {
                            onUnavailable("Watch the full ad to unlock for ${Premium.DAYS} days.")
                        }
                    }
                }
            }

            override fun adDisplayed(ad: Ad) {}

            override fun adClicked(ad: Ad) {}

            override fun adNotDisplayed(ad: Ad) {
                mainHandler.post {
                    loadRewarded(appCtx)
                    if (!finished) {
                        finished = true
                        val reason = ad.errorMessage
                        val debugInfo = if (BuildConfig.DEBUG && !reason.isNullOrBlank()) " [$reason]" else ""
                        onUnavailable("Could not show the ad. Please try again.$debugInfo")
                    }
                }
            }
        })

        if (!started && !finished) {
            finished = true
            loadRewarded(appCtx)
            onUnavailable("The ad is not ready yet. Please try again in a few seconds.")
        }
    }
}
