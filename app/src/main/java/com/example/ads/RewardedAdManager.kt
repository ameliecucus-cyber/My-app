package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.example.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface RewardedAdUiState {
    data object Idle : RewardedAdUiState
    data object Loading : RewardedAdUiState
    data object Ready : RewardedAdUiState
    data object Showing : RewardedAdUiState
    data object Failed : RewardedAdUiState
}

enum class RewardedAdOutcome {
    REWARD_EARNED,
    SKIPPED,
    ERROR,
    NOT_READY
}

class RewardedAdManager(context: Context) {
    private val appContext: Context = context.applicationContext

    private val adUnitId: String = BuildConfig.ADMOB_REWARDED_AD_UNIT_ID
        .takeIf { it.isNotBlank() }
        ?: TEST_REWARDED_AD_UNIT_ID

    private val _adState = MutableStateFlow<RewardedAdUiState>(RewardedAdUiState.Idle)
    val adState: StateFlow<RewardedAdUiState> = _adState.asStateFlow()

    private var rewardedAd: RewardedAd? = null
    private var isInitialized = false
    private var isLoading = false

    fun initialize() {
        if (isInitialized) return
        isInitialized = true
        MobileAds.initialize(appContext) {
            // SDK initialized on background thread; ready to load ads.
        }
    }

    fun loadAd(onLoaded: (() -> Unit)? = null, onFailed: (() -> Unit)? = null) {
        if (rewardedAd != null) {
            _adState.value = RewardedAdUiState.Ready
            onLoaded?.invoke()
            return
        }
        if (isLoading) return

        initialize()
        isLoading = true
        _adState.value = RewardedAdUiState.Loading

        val request = AdRequest.Builder().build()
        RewardedAd.load(
            appContext,
            adUnitId,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    isLoading = false
                    _adState.value = RewardedAdUiState.Ready
                    onLoaded?.invoke()
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    rewardedAd = null
                    isLoading = false
                    _adState.value = RewardedAdUiState.Failed
                    onFailed?.invoke()
                }
            }
        )
    }

    fun showAd(
        context: Context,
        shouldPreloadAfter: () -> Boolean = { true },
        onOutcome: (RewardedAdOutcome) -> Unit
    ) {
        val activity = context.findActivity()
        if (activity == null) {
            onOutcome(RewardedAdOutcome.ERROR)
            return
        }

        val currentAd = rewardedAd
        if (currentAd == null) {
            loadAd(
                onLoaded = {
                    val loadedAd = rewardedAd
                    if (loadedAd != null && !activity.isFinishing && !activity.isDestroyed) {
                        presentAd(activity, loadedAd, shouldPreloadAfter, onOutcome)
                    } else {
                        onOutcome(RewardedAdOutcome.NOT_READY)
                    }
                },
                onFailed = {
                    onOutcome(RewardedAdOutcome.ERROR)
                }
            )
            return
        }

        presentAd(activity, currentAd, shouldPreloadAfter, onOutcome)
    }

    private fun presentAd(
        activity: Activity,
        ad: RewardedAd,
        shouldPreloadAfter: () -> Boolean,
        onOutcome: (RewardedAdOutcome) -> Unit
    ) {
        var rewardEarned = false
        var showFailed = false
        _adState.value = RewardedAdUiState.Showing

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                rewardedAd = null
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                showFailed = true
                rewardedAd = null
                _adState.value = RewardedAdUiState.Failed
                onOutcome(RewardedAdOutcome.ERROR)
                if (shouldPreloadAfter()) {
                    loadAd()
                }
            }

            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _adState.value = RewardedAdUiState.Idle
                if (!showFailed) {
                    if (rewardEarned) {
                        onOutcome(RewardedAdOutcome.REWARD_EARNED)
                    } else {
                        onOutcome(RewardedAdOutcome.SKIPPED)
                        if (shouldPreloadAfter()) {
                            loadAd()
                        }
                    }
                }
            }
        }

        ad.show(activity) {
            // Only called when the user completes the required rewarded ad view.
            rewardEarned = true
        }
    }

    fun clear() {
        rewardedAd?.fullScreenContentCallback = null
        rewardedAd = null
        _adState.value = RewardedAdUiState.Idle
    }

    companion object {
        // Official Google AdMob test rewarded ad unit ID.
        const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
