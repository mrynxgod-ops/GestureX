package com.gestureX.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import com.unity3d.ads.BannerAd
import com.unity3d.ads.BannerConfiguration
import com.unity3d.ads.BannerShowListener
import com.unity3d.ads.BannerSize
import com.unity3d.ads.InitializationConfiguration
import com.unity3d.ads.InitializationListener
import com.unity3d.ads.InterstitialAd
import com.unity3d.ads.InterstitialShowListener
import com.unity3d.ads.LoadConfiguration
import com.unity3d.ads.LoadListener
import com.unity3d.ads.RewardedAd
import com.unity3d.ads.RewardedShowListener
import com.unity3d.ads.ShowConfiguration
import com.unity3d.ads.ShowFinishState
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
            .withTestMode(com.gestureX.BuildConfig.UNITY_TEST_MODE)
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
        if (!isReady()) {
            onLoaded(null)
            return
        }
        bannerAd?.view?.let {
            onLoaded(it)
            return
        }
        if (bannerLoading) return
        bannerLoading = true
        val showListener = object : BannerShowListener {
            override fun onImpression(ad: BannerAd) = Unit
            override fun onClicked(ad: BannerAd) = Unit
            override fun onFailedToShow(ad: BannerAd, error: UnityAdsError) {
                Log.w(TAG, "Banner failed to show: ${error.message}")
            }
        }
        val config = BannerConfiguration.Builder(
            BANNER_PLACEMENT, BannerSize(320, 50), showListener
        ).build()
        BannerAd.load(config, object : LoadListener<BannerAd> {
            override fun onAdLoaded(ad: BannerAd?, error: UnityAdsError?) {
                bannerLoading = false
                if (ad != null && error == null) {
                    bannerAd = ad
                    mainHandler.post { onLoaded(ad.view) }
                } else {
                    Log.w(TAG, "Banner load failed: ${error?.message}")
                    mainHandler.post { onLoaded(null) }
                }
            }
        })
    }

    private fun loadInterstitial() {
        if (!isReady() || interstitialLoading || interstitialAd != null) return
        interstitialLoading = true
        val config = LoadConfiguration.Builder(INTERSTITIAL_PLACEMENT).build()
        InterstitialAd.load(config, object : LoadListener<InterstitialAd> {
            override fun onAdLoaded(ad: InterstitialAd?, error: UnityAdsError?) {
                interstitialLoading = false
                if (ad != null && error == null) {
                    interstitialAd = ad
                    ad.onAdExpired = com.unity3d.ads.AdExpiredListener {
                        interstitialAd = null
                        loadInterstitial()
                    }
                } else {
                    Log.w(TAG, "Interstitial load failed: ${error?.message}")
                }
            }
        })
    }

    private fun loadRewarded() {
        if (!isReady() || rewardedLoading || rewardedAd != null) return
        rewardedLoading = true
        val config = LoadConfiguration.Builder(REWARDED_PLACEMENT).build()
        RewardedAd.load(config, object : LoadListener<RewardedAd> {
            override fun onAdLoaded(ad: RewardedAd?, error: UnityAdsError?) {
                rewardedLoading = false
                if (ad != null && error == null) {
                    rewardedAd = ad
                    ad.onAdExpired = com.unity3d.ads.AdExpiredListener {
                        rewardedAd = null
                        loadRewarded()
                    }
                } else {
                    Log.w(TAG, "Rewarded load failed: ${error?.message}")
                }
            }
        })
    }

    fun maybeShowInterstitial(context: Context, continueNavigation: () -> Unit) {
        if (PremiumExpiryNotifier.isPremiumActive(context)) {
            continueNavigation()
            return
        }
        val activity = context as? Activity
        if (activity == null || !isReady()) {
            continueNavigation()
            return
        }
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
            ad.show(activity, ShowConfiguration.Builder().build(), object : InterstitialShowListener {
                override fun onStarted(unityAd: InterstitialAd) = Unit
                override fun onClicked(unityAd: InterstitialAd) = Unit
                override fun onCompleted(unityAd: InterstitialAd, state: ShowFinishState) = finish()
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

    fun showRewarded(context: Context, onRewarded: () -> Unit, onUnavailable: () -> Unit) {
        // Premium suppresses every full-screen/rewarded placement; the banner remains visible.
        if (PremiumExpiryNotifier.isPremiumActive(context)) return
        val activity = context as? Activity
        val ad = rewardedAd
        if (activity == null || ad == null || !isReady()) {
            loadRewarded()
            onUnavailable()
            return
        }
        rewardedAd = null
        try {
            ad.show(activity,
                ShowConfiguration.Builder().withCustomRewardString("gesturex_daily_supporter").build(),
                object : RewardedShowListener {
                    override fun onStarted(unityAd: RewardedAd) = Unit
                    override fun onClicked(unityAd: RewardedAd) = Unit
                    override fun onCompleted(unityAd: RewardedAd, state: ShowFinishState) {
                        mainHandler.post { loadRewarded() }
                    }
                    override fun onFailed(unityAd: RewardedAd, error: UnityAdsError) {
                        Log.w(TAG, "Rewarded show failed: ${error.message}")
                        mainHandler.post { loadRewarded(); onUnavailable() }
                    }
                    override fun onRewarded(unityAd: RewardedAd) {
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
