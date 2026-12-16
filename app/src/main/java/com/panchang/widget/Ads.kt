package com.panchang.widget

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

/** AdMob + Google's consent form (UMP). Ads start only after consent rules allow it. */
object Ads {
    private var initialized = false
    private var consentInfo: ConsentInformation? = null
    private var rewarded: RewardedAd? = null
    private var loading = false

    /** [onReady] runs on the UI thread once ads may be requested (immediately if already initialised). */
    fun init(activity: Activity, onReady: () -> Unit) {
        if (initialized) { onReady(); return }
        val ci = UserMessagingPlatform.getConsentInformation(activity)
        consentInfo = ci
        val params = ConsentRequestParameters.Builder().setTagForUnderAgeOfConsent(false).build()
        ci.requestConsentInfoUpdate(
            activity, params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ -> startSdk(activity, onReady) }
            },
            { _ -> startSdk(activity, onReady) }
        )
        startSdk(activity, onReady)   // consent may already be on file from an earlier run
    }

    private fun startSdk(activity: Activity, onReady: () -> Unit) {
        val ci = consentInfo ?: return
        if (initialized || !ci.canRequestAds()) return
        initialized = true
        MobileAds.setRequestConfiguration(
            RequestConfiguration.Builder()
                .setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE)
                .setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_FALSE)
                .build()
        )
        val app = activity.applicationContext
        Thread {
            MobileAds.initialize(app) { _ ->
                activity.runOnUiThread { onReady(); loadRewarded(app) }
            }
        }.start()
    }

    fun loadRewarded(ctx: Context) {
        if (!initialized || rewarded != null || loading) return
        loading = true
        RewardedAd.load(ctx, BuildConfig.REWARDED_UNIT_ID, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) { rewarded = ad; loading = false }
            override fun onAdFailedToLoad(error: LoadAdError) { rewarded = null; loading = false }
        })
    }

    /** Shows a rewarded ad. [onReward] runs only if the user watched it to the end. */
    fun showRewarded(activity: Activity, onReward: () -> Unit, onUnavailable: (String) -> Unit) {
        val ad = rewarded
        if (ad == null) {
            loadRewarded(activity.applicationContext)
            onUnavailable(
                if (!initialized) "Ads are not ready. Check your internet connection and try again."
                else "The ad is still loading. Try again in a few seconds."
            )
            return
        }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewarded = null
                loadRewarded(activity.applicationContext)
                if (earned) onReward()
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewarded = null
                loadRewarded(activity.applicationContext)
                onUnavailable("Could not show the ad. Please try again.")
            }
        }
        ad.show(activity) { _ -> earned = true }
    }

    fun privacyOptionsRequired(): Boolean =
        consentInfo?.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { _ -> }
    }
}
