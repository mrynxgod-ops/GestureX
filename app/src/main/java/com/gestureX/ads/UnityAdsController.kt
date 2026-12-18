package com.gestureX.ads

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import com.unity3d.ads.BannerAd
import com.unity3d.ads.BannerLoadConfiguration
import com.unity3d.ads.BannerLoadListener
import com.unity3d.ads.BannerShowListener
import com.unity3d.ads.BannerSize
import com.unity3d.ads.InitializationConfiguration
import com.unity3d.ads.InitializationListener
import com.unity3d.ads.InterstitialAd
import com.unity3d.ads.InterstitialLoadListener
import com.unity3d.ads.InterstitialShowListener
import com.unity3d.ads.LoadConfiguration
import com.unity3d.ads.RewardedAd
import com.unity3d.ads.RewardedLoadListener
import com.unity3d.ads.RewardedShowListener
import com.unity3d.ads.ShowConfiguration
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsError
import com.unity3d.ads.UnityAdsExperimental

@OptIn(UnityAdsExperimental::class)
object UnityAdsController {
    private const val TAG = "GestureXUnityAds"
    private const val GAME_ID = "800541665"
    private const val BANNER_PLACEMENT = "BP_Banner_Android"
    private const val INTERSTITIAL_PLACEMENT = "BP_Interstitial_Android"
    private const val REWARDED_PLACEMENT = "BP_Rewarded_Android"
    private const val PREFS = "gesturex_unity_ads"
    private const val MIN_INTERSTITIAL_GAP_MS = 180_000L
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile private var initialized = false
    @Volatile private var interstitialAd: InterstitialAd? = null
    @Volatile private var rewardedAd: RewardedAd? = null
    @Volatile private var bannerAd: BannerAd? = null
    @Volatile private var interstitialLoading = false
    @Volatile private var rewardedLoading = false
    @Volatile private var bannerLoading = false

    fun isReady(): Boolean = initialized || UnityAds.isInitialized

    fun hasConsentChoice(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean("consent_set", false)

    fun personalizedAdsAllowed(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean("personalized_ads", false)

    fun saveConsentAndInitialize(context: Context, personalized: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean("consent_set", true).putBoolean("personalized_ads", personalized).apply()
        initialize(personalized)
    }

    fun initializeIfConsentSaved(context: Context) {
        if (hasConsentChoice(context)) initialize(personalizedAdsAllowed(context))
    }

    private fun initialize(personalized: Boolean) {
        if (initialized || UnityAds.isInitialized) {
            UnityAds.userConsent = personalized
            initialized = true
            return
        }
        UnityAds.userConsent = personalized
        val config = InitializationConfiguration.Builder(GAME_ID)
            .withTestMode(com.gestureX.BuildConfig.DEBUG)
            .build()
        UnityAds.initialize(config, InitializationListener { error ->
            if (error == null) {
                initialized = true
                Log.d(TAG, "Unity Ads initialized. Test mode=${com.gestureX.BuildConfig.DEBUG}")
                loadInterstitial()
                loadRewarded()
            } else {
                Log.e(TAG, "Unity Ads initialization failed: ${error.message}")
            }
        })
    }

    fun loadBanner(context: Context, onLoaded: (View?) -> Unit) {
        if (!initialized && !UnityAds.isInitialized) {
            onLoaded(null)
            return
        }
        bannerAd?.view?.let {
            onLoaded(it)
            return
        }
        if (bannerLoading) {
            onLoaded(null)
            return
        }
        bannerLoading = true
        val showListener = object : BannerShowListener {
            override fun onBannerShown(ad: BannerAd) = Unit
            override fun onBannerClicked(ad: BannerAd) = Unit
            override fun onBannerFailedToShow(ad: BannerAd, error: UnityAdsError) {
                Log.w(TAG, "Banner failed to show: ${error.message}")
            }
        }
        val config = BannerLoadConfiguration.Builder(BANNER_PLACEMENT, BannerSize(320, 50))
            .withListener(showListener)
            .build()
        BannerAd.load(config, BannerLoadListener { ad, error ->
            bannerLoading = false
            if (ad != null) {
                bannerAd = ad
                mainHandler.post { onLoaded(ad.view) }
            } else {
                Log.w(TAG, "Banner load failed: ${error?.message}")
                mainHandler.post { onLoaded(null) }
            }
        })
    }

    private fun loadInterstitial() {
        if (!initialized || interstitialLoading || interstitialAd != null) return
        interstitialLoading = true
        val config = LoadConfiguration.Builder(INTERSTITIAL_PLACEMENT).build()
        InterstitialAd.load(config, InterstitialLoadListener { ad, error ->
            interstitialLoading = false
            if (ad != null) interstitialAd = ad
            else Log.w(TAG, "Interstitial load failed: ${error?.message}")
        })
    }

    private fun loadRewarded() {
        if (!initialized || rewardedLoading || rewardedAd != null) return
        rewardedLoading = true
        val config = LoadConfiguration.Builder(REWARDED_PLACEMENT).build()
        RewardedAd.load(config, RewardedLoadListener { ad, error ->
            rewardedLoading = false
            if (ad != null) rewardedAd = ad
            else Log.w(TAG, "Rewarded load failed: ${error?.message}")
        })
    }

    fun maybeShowInterstitial(context: Context, continueNavigation: () -> Unit) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val count = prefs.getInt("eligible_navigation_count", 0) + 1
        prefs.edit().putInt("eligible_navigation_count", count).apply()
        val lastShown = prefs.getLong("last_interstitial_at", 0L)
        val now = System.currentTimeMillis()
        if (count % 3 != 0 || now - lastShown < MIN_INTERSTITIAL_GAP_MS) {
            continueNavigation()
            return
        }
        val ad = interstitialAd
        if (ad == null) {
            loadInterstitial()
            continueNavigation()
            return
        }
        interstitialAd = null
        prefs.edit().putLong("last_interstitial_at", now).apply()
        var continued = false
        fun finish() {
            if (continued) return
            continued = true
            mainHandler.post {
                loadInterstitial()
                continueNavigation()
            }
        }
        try {
            ad.show(ShowConfiguration.Builder().build(), object : InterstitialShowListener {
                override fun onStarted(unityAd: InterstitialAd) = Unit
                override fun onClicked(unityAd: InterstitialAd) = Unit
                override fun onCompleted(unityAd: InterstitialAd, state: com.unity3d.ads.ShowFinishState) = finish()
                override fun onFailed(unityAd: InterstitialAd, error: UnityAdsError) {
                    Log.w(TAG, "Interstitial show failed: ${error.message}")
                    finish()
                }
            })
        } catch (exception: Exception) {
            Log.e(TAG, "Interstitial show exception", exception)
            finish()
        }
    }

    fun showRewarded(onRewarded: () -> Unit, onUnavailable: () -> Unit) {
        val ad = rewardedAd
        if (ad == null) {
            loadRewarded()
            onUnavailable()
            return
        }
        rewardedAd = null
        var rewardGranted = false
        try {
            ad.show(ShowConfiguration.Builder().withCustomRewardString("gesturex_daily_supporter").build(),
                object : RewardedShowListener {
                    override fun onStarted(unityAd: RewardedAd) = Unit
                    override fun onClicked(unityAd: RewardedAd) = Unit
                    override fun onCompleted(unityAd: RewardedAd, state: com.unity3d.ads.ShowFinishState) {
                        mainHandler.post { loadRewarded() }
                    }
                    override fun onFailed(unityAd: RewardedAd, error: UnityAdsError) {
                        Log.w(TAG, "Rewarded show failed: ${error.message}")
                        mainHandler.post { loadRewarded(); if (!rewardGranted) onUnavailable() }
                    }
                    override fun onRewarded(unityAd: RewardedAd) {
                        rewardGranted = true
                        mainHandler.post(onRewarded)
                    }
                })
        } catch (exception: Exception) {
            Log.e(TAG, "Rewarded show exception", exception)
            loadRewarded()
            onUnavailable()
        }
    }
}
