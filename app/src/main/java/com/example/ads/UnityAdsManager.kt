package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.example.BuildConfig
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsLoadOptions
import com.unity3d.ads.UnityAdsShowOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object UnityAdsManager {
    private const val TAG = "UnityAdsManager"
    private const val INTERSTITIAL_EVERY_N_LEVELS = 3

    private val gameId: String = BuildConfig.UNITY_GAME_ID.trim()
    private val interstitialPlacement: String = BuildConfig.UNITY_INTERSTITIAL_PLACEMENT.ifBlank { "BP_Interstitial_Android" }
    private val rewardedPlacement: String = BuildConfig.UNITY_REWARDED_PLACEMENT.ifBlank { "BP_Rewarded_Android" }
    private val testMode: Boolean = BuildConfig.UNITY_TEST_MODE.equals("true", ignoreCase = true)

    val isConfigured: Boolean
        get() = gameId.isNotEmpty() && !gameId.startsWith("YOUR_")

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    private val _isInterstitialReady = MutableStateFlow(false)
    val isInterstitialReady: StateFlow<Boolean> = _isInterstitialReady.asStateFlow()

    private var levelsClearedSinceInterstitial = 0

    fun initialize(context: Context) {
        if (!isConfigured) {
            Log.i(TAG, "Unity Ads Game ID not configured yet; skipping SDK init.")
            return
        }
        if (UnityAds.isInitialized) {
            _isInitialized.value = true
            preloadInterstitial()
            preloadRewarded()
            return
        }
        try {
            UnityAds.initialize(
                context.applicationContext,
                gameId,
                testMode,
                object : IUnityAdsInitializationListener {
                    override fun onInitializationComplete() {
                        Log.i(TAG, "Unity Ads initialized (testMode=$testMode)")
                        _isInitialized.value = true
                        preloadInterstitial()
                        preloadRewarded()
                    }

                    override fun onInitializationFailed(
                        error: UnityAds.UnityAdsInitializationError,
                        message: String,
                    ) {
                        Log.w(TAG, "Unity Ads init failed: $error - $message")
                        _isInitialized.value = false
                    }
                },
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Unity Ads initialize threw exception", t)
        }
    }

    fun preloadInterstitial() {
        if (!UnityAds.isInitialized) return
        UnityAds.load(
            interstitialPlacement,
            UnityAdsLoadOptions(),
            object : IUnityAdsLoadListener {
                override fun onUnityAdsAdLoaded(placementId: String) {
                    _isInterstitialReady.value = true
                }

                override fun onUnityAdsFailedToLoad(
                    placementId: String,
                    error: UnityAds.UnityAdsLoadError,
                    message: String,
                ) {
                    Log.w(TAG, "Interstitial failed to load: $error - $message")
                    _isInterstitialReady.value = false
                }
            },
        )
    }

    fun preloadRewarded() {
        if (!UnityAds.isInitialized) return
        UnityAds.load(
            rewardedPlacement,
            UnityAdsLoadOptions(),
            object : IUnityAdsLoadListener {
                override fun onUnityAdsAdLoaded(placementId: String) {
                    _isRewardedReady.value = true
                }

                override fun onUnityAdsFailedToLoad(
                    placementId: String,
                    error: UnityAds.UnityAdsLoadError,
                    message: String,
                ) {
                    Log.w(TAG, "Rewarded failed to load: $error - $message")
                    _isRewardedReady.value = false
                }
            },
        )
    }

    fun showRewarded(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onFinished: () -> Unit = {},
    ) {
        if (activity == null || !UnityAds.isInitialized || !_isRewardedReady.value) {
            onFinished()
            return
        }
        _isRewardedReady.value = false
        UnityAds.show(
            activity,
            rewardedPlacement,
            UnityAdsShowOptions(),
            object : IUnityAdsShowListener {
                override fun onUnityAdsShowFailure(
                    placementId: String,
                    error: UnityAds.UnityAdsShowError,
                    message: String,
                ) {
                    Log.w(TAG, "Rewarded show failure: $error - $message")
                    preloadRewarded()
                    onFinished()
                }

                override fun onUnityAdsShowStart(placementId: String) = Unit

                override fun onUnityAdsShowClick(placementId: String) = Unit

                override fun onUnityAdsShowComplete(
                    placementId: String,
                    state: UnityAds.UnityAdsShowCompletionState,
                ) {
                    if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) {
                        onRewardEarned()
                    }
                    preloadRewarded()
                    onFinished()
                }
            },
        )
    }

    /**
     * Tracks cleared levels and displays an Interstitial ad strictly after every 3rd level clear.
     * Always invokes [onProceed] afterwards (or immediately if no ad is ready).
     */
    fun recordLevelClearAndMaybeShowInterstitial(
        activity: Activity?,
        onProceed: () -> Unit,
    ) {
        levelsClearedSinceInterstitial++
        val shouldShow = levelsClearedSinceInterstitial >= INTERSTITIAL_EVERY_N_LEVELS
        if (!shouldShow || activity == null || !UnityAds.isInitialized || !_isInterstitialReady.value) {
            onProceed()
            return
        }

        levelsClearedSinceInterstitial = 0
        _isInterstitialReady.value = false
        UnityAds.show(
            activity,
            interstitialPlacement,
            UnityAdsShowOptions(),
            object : IUnityAdsShowListener {
                override fun onUnityAdsShowFailure(
                    placementId: String,
                    error: UnityAds.UnityAdsShowError,
                    message: String,
                ) {
                    Log.w(TAG, "Interstitial show failure: $error - $message")
                    preloadInterstitial()
                    onProceed()
                }

                override fun onUnityAdsShowStart(placementId: String) = Unit

                override fun onUnityAdsShowClick(placementId: String) = Unit

                override fun onUnityAdsShowComplete(
                    placementId: String,
                    state: UnityAds.UnityAdsShowCompletionState,
                ) {
                    preloadInterstitial()
                    onProceed()
                }
            },
        )
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
