package app.webtoapp.template.ads

import android.app.Activity
import android.view.View
import android.widget.FrameLayout
import app.webtoapp.template.AdsConfig

/** Build without AdMob: same API as the ads variant, does nothing. */
object Ads {
    const val AVAILABLE = false
    fun init(activity: Activity, cfg: AdsConfig, onReady: () -> Unit) = Unit
    fun attachBanner(activity: Activity, container: FrameLayout) { container.visibility = View.GONE }
    fun onPageShown(activity: Activity) = Unit
    fun showRewarded(activity: Activity, onReward: (Int, String) -> Unit, onFail: (String) -> Unit) = onFail("ads_not_included")
    fun loadNative(activity: Activity, onLoaded: (View?) -> Unit) = onLoaded(null)
    fun showAppOpen(activity: Activity) = Unit
    fun destroy() = Unit
}
