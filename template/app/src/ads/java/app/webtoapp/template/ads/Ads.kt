package app.webtoapp.template.ads

import android.app.Activity
import android.os.SystemClock
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import app.webtoapp.template.AdsConfig
import app.webtoapp.template.R
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import java.util.concurrent.atomic.AtomicBoolean

/** AdMob with the app owner's own IDs (or Google's test IDs). Consent via Google's UMP SDK first. */
object Ads {
    const val AVAILABLE = true
    private const val TAG = "W2A-Ads"
    private lateinit var cfg: AdsConfig
    private val started = AtomicBoolean(false)
    private var ready = false
    private var banner: AdView? = null
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    private var pages = 0
    private var lastInterstitialAt = 0L
    private var nativeAd: NativeAd? = null

    private fun request() = AdRequest.Builder().build()

    fun init(activity: Activity, cfg: AdsConfig, onReady: () -> Unit) {
        this.cfg = cfg
        if (!cfg.enabled || !started.compareAndSet(false, true)) return
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        val startSdk = {
            if (!ready && consent.canRequestAds()) {
                ready = true
                MobileAds.initialize(activity.applicationContext) {
                    activity.runOnUiThread {
                        preloadInterstitial(activity)
                        preloadRewarded(activity)
                        onReady()
                    }
                }
            }
        }
        consent.requestConsentInfoUpdate(activity, ConsentRequestParameters.Builder().build(), {
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { err ->
                if (err != null) Log.w(TAG, "consent form: ${err.message}")
                startSdk()
            }
        }, { err ->
            Log.w(TAG, "consent info: ${err.message}")
            startSdk()
        })
        // Consent from an earlier session lets us start right away.
        startSdk()
    }

    fun attachBanner(activity: Activity, container: FrameLayout) {
        if (!ready || cfg.bannerAdId.isBlank()) { container.visibility = View.GONE; return }
        if (banner != null) return
        val dm = activity.resources.displayMetrics
        val widthDp = (dm.widthPixels / dm.density).toInt()
        val view = AdView(activity).apply {
            adUnitId = cfg.bannerAdId
            setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, widthDp))
            adListener = object : AdListener() {
                override fun onAdLoaded() { container.visibility = View.VISIBLE }
                override fun onAdFailedToLoad(e: LoadAdError) { Log.w(TAG, "banner: ${e.message}"); container.visibility = View.GONE }
            }
        }
        banner = view
        container.removeAllViews()
        container.addView(view)
        view.loadAd(request())
    }

    private fun preloadInterstitial(activity: Activity) {
        if (cfg.interstitialAdId.isBlank() || interstitial != null) return
        InterstitialAd.load(activity, cfg.interstitialAdId, request(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad }
            override fun onAdFailedToLoad(e: LoadAdError) { Log.w(TAG, "interstitial: ${e.message}") }
        })
    }

    /** Called for every new page; shows an interstitial every N pages, at most once per interval. */
    fun onPageShown(activity: Activity) {
        if (!ready || cfg.interstitialAdId.isBlank()) return
        pages++
        val now = SystemClock.elapsedRealtime()
        val intervalOk = now - lastInterstitialAt >= cfg.interstitialMinIntervalSec * 1000L
        if (pages % cfg.interstitialEveryNPages != 0 || !intervalOk) return
        val ad = interstitial ?: run { preloadInterstitial(activity); return }
        interstitial = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = preloadInterstitial(activity)
            override fun onAdFailedToShowFullScreenContent(e: com.google.android.gms.ads.AdError) = preloadInterstitial(activity)
        }
        lastInterstitialAt = now
        ad.show(activity)
    }

    private fun preloadRewarded(activity: Activity) {
        if (cfg.rewardedAdId.isBlank() || rewarded != null) return
        RewardedAd.load(activity, cfg.rewardedAdId, request(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) { rewarded = ad }
            override fun onAdFailedToLoad(e: LoadAdError) { Log.w(TAG, "rewarded: ${e.message}") }
        })
    }

    fun showRewarded(activity: Activity, onReward: (Int, String) -> Unit, onFail: (String) -> Unit) {
        if (!ready || cfg.rewardedAdId.isBlank()) return onFail("not_configured")
        val ad = rewarded ?: run { preloadRewarded(activity); return onFail("not_loaded_yet") }
        rewarded = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = preloadRewarded(activity)
        }
        ad.show(activity) { item -> onReward(item.amount, item.type) }
    }

    /** Native ad view for the exit dialog (null when not configured / not loaded). */
    fun loadNative(activity: Activity, onLoaded: (View?) -> Unit) {
        if (!ready || cfg.nativeAdId.isBlank()) return onLoaded(null)
        nativeAd?.let { return onLoaded(bindNative(activity, it)) }
        var done = false
        AdLoader.Builder(activity, cfg.nativeAdId)
            .forNativeAd { ad ->
                nativeAd?.destroy(); nativeAd = ad
                if (!done) { done = true; onLoaded(bindNative(activity, ad)) }
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(e: LoadAdError) { if (!done) { done = true; onLoaded(null) } }
            })
            .build()
            .loadAd(request())
    }

    private fun bindNative(activity: Activity, ad: NativeAd): View {
        val v = LayoutInflater.from(activity).inflate(R.layout.w2a_native_ad, null) as NativeAdView
        val headline = v.findViewById<TextView>(R.id.ad_headline)
        val body = v.findViewById<TextView>(R.id.ad_body)
        val icon = v.findViewById<ImageView>(R.id.ad_icon)
        val cta = v.findViewById<Button>(R.id.ad_cta)
        val media = v.findViewById<MediaView>(R.id.ad_media)
        headline.text = ad.headline
        body.text = ad.body ?: ""
        body.visibility = if (ad.body.isNullOrBlank()) View.GONE else View.VISIBLE
        ad.icon?.drawable?.let { icon.setImageDrawable(it); icon.visibility = View.VISIBLE } ?: run { icon.visibility = View.GONE }
        cta.text = ad.callToAction ?: ""
        cta.visibility = if (ad.callToAction.isNullOrBlank()) View.GONE else View.VISIBLE
        v.headlineView = headline; v.bodyView = body; v.iconView = icon; v.callToActionView = cta; v.mediaView = media
        v.setNativeAd(ad)
        return v
    }

    fun showAppOpen(activity: Activity) {
        if (!ready || cfg.appOpenAdId.isBlank()) return
        AppOpenAd.load(activity, cfg.appOpenAdId, request(), object : AppOpenAd.AppOpenAdLoadCallback() {
            override fun onAdLoaded(ad: AppOpenAd) { if (!activity.isFinishing) ad.show(activity) }
            override fun onAdFailedToLoad(e: LoadAdError) { Log.w(TAG, "app open: ${e.message}") }
        })
    }

    fun destroy() {
        banner?.destroy(); banner = null
        nativeAd?.destroy(); nativeAd = null
    }
}
