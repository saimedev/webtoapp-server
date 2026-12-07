package com.saime.devs.webtoapp.data

/** Built-in guides (written for this builder; shown in the Tutorials tab). */
data class Tutorial(
    val id: String,
    val tag: String,
    val title: String,
    val summary: String,
    val minutes: Int,
    val steps: List<Pair<String, String>>,
    val faq: List<Pair<String, String>>,
)

object Tutorials {
    val TAGS = listOf("All", "Getting started", "Features", "Monetization", "Publishing", "Advanced")

    val ALL = listOf(
        Tutorial(
            "first-app", "Getting started", "Create your first app", "From a website link to an installable APK in five steps.", 4,
            listOf(
                "Paste your link" to "On Home, paste the full address of your site (https://…) and tap Convert. The builder checks the site and fills the name, colour and icon for you.",
                "Basic info" to "Check the app name and the package name. The package name (like com.mysite.app) is permanent – Google Play identifies your app by it.",
                "Branding" to "Pick or fetch an icon, choose your colours and optionally a splash image shown while the app starts.",
                "Features" to "Switch on what you need: pull to refresh, a side menu, a bottom bar, a WhatsApp button, offline page, dark mode and more.",
                "Build" to "Review the summary and tap Build. When it's ready, download the APK to install it, or the AAB to upload to Google Play.",
            ),
            listOf(
                "How long does a build take?" to "The first build on a new PC downloads Android tools and can take several minutes. Later builds usually finish in about a minute.",
                "Can I change things later?" to "Yes. Open the project, tap Edit, change anything except the package name, and rebuild. Bump the version code for Play Store updates.",
                "Why can't I install the APK?" to "Allow \"Install unknown apps\" for this builder when Android asks. Uninstall an older copy first if it was signed with a different key.",
            ),
        ),
        Tutorial(
            "navigation", "Features", "Menus, bottom bar and quick button", "Give your web app native navigation.", 3,
            listOf(
                "Toolbar" to "Turn on the toolbar to show the app name with a menu for reload, share, open in browser, about and exit.",
                "Side menu (drawer)" to "Add items with a title, an icon and a link. Links can be full URLs, paths like /contact, or tel:/mailto: links.",
                "Bottom bar" to "Add 2–5 items. The highlighted tab follows the page you are on.",
                "Floating button" to "Pick an action: WhatsApp chat, call, e-mail, SMS, a link, share, reload, home or scroll to top.",
            ),
            listOf(
                "Can I use my own icons?" to "Choose from the built-in icon set; it keeps the APK small and looks consistent on all phones.",
                "Do links outside my site open in the app?" to "Only if you turn off \"Open external links in browser\" or add the domain to Internal domains.",
            ),
        ),
        Tutorial(
            "admob", "Monetization", "Show AdMob ads in your app", "Earn from banner, interstitial, rewarded, native and app-open ads.", 5,
            listOf(
                "Create an AdMob app" to "Sign in to admob.google.com, add an Android app and copy its App ID (ca-app-pub-…~…).",
                "Create ad units" to "Create the formats you want and copy each Ad unit ID (ca-app-pub-…/…).",
                "Enter the IDs" to "In Features → Ads, switch on AdMob and paste the IDs. Use \"Google test ads\" while testing so you never click your own live ads.",
                "Tune frequency" to "Interstitials show every N page views with a minimum gap in seconds. Rewarded ads are started from your site with WebToApp.showRewardedAd().",
                "Consent" to "The app asks for consent with Google's consent form where the law requires it (EEA/UK).",
            ),
            listOf(
                "Why don't I see ads?" to "New ad units can take hours to serve. Test IDs always show sample ads.",
                "Does the builder take a share?" to "No. The ads are yours; revenue goes to your AdMob account.",
            ),
        ),
        Tutorial(
            "push", "Features", "Enable push notifications", "Send notifications with your own Firebase project.", 5,
            listOf(
                "Create a Firebase project" to "Go to console.firebase.google.com and create a project (Analytics optional).",
                "Add an Android app" to "Use exactly the same package name as your app here. Download google-services.json.",
                "Upload the file" to "In Features → Firebase, upload google-services.json and switch on Push notifications. Choose a topic (default: all).",
                "Rebuild & send" to "After rebuilding, send a message from Firebase → Messaging to the topic. Add a data field \"url\" to open a page when tapped.",
            ),
            listOf(
                "Android 13 asks for permission?" to "Yes, the app asks the user to allow notifications on first start.",
                "Can my website get the token?" to "Yes, call WebToApp.getPushToken() from your site's JavaScript.",
            ),
        ),
        Tutorial(
            "publish", "Publishing", "Upload to Google Play", "Publish the AAB and keep your signing key safe.", 6,
            listOf(
                "Developer account" to "Create a Google Play Console account (one-time fee charged by Google).",
                "Download the AAB" to "After a successful build, download the .aab file. Google Play needs AAB, not APK.",
                "Back up the key" to "Download the keystore zip from the project. You need the same key for every future update.",
                "Create the listing" to "In Play Console create an app, fill in the store listing, content rating and data safety form, then upload the AAB to a release.",
                "Updates" to "For each update increase the version code, rebuild, and upload the new AAB.",
            ),
            listOf(
                "What is Play App Signing?" to "Google re-signs your app for users; your downloaded key becomes the upload key.",
                "I lost my key!" to "With Play App Signing you can request an upload-key reset in Play Console. Without it, updates are impossible – keep backups.",
            ),
        ),
        Tutorial(
            "deeplinks", "Advanced", "Open your links in the app (App Links)", "Make https links to your site open the app.", 4,
            listOf(
                "Turn on deep links" to "In Features → Deep links, switch on App links. Add extra domains if your site uses more than one.",
                "Custom scheme" to "Optionally set a scheme like myshop so myshop://product/42 opens /product/42 in the app.",
                "Verify the domain" to "Host /.well-known/assetlinks.json on your site with your package name and the SHA-256 fingerprint of the signing key (shown in the build log).",
            ),
            listOf("Links still open the browser?" to "Android verifies App Links at install time; check that assetlinks.json is reachable over https."),
        ),
        Tutorial(
            "custom-code", "Advanced", "Custom CSS, JavaScript and the JS bridge", "Tweak pages and talk to the phone from your site.", 5,
            listOf(
                "Custom CSS" to "Hide web headers or footers inside the app, e.g. .site-header{display:none}.",
                "Custom JavaScript" to "Runs after each page load on your own domain.",
                "JS bridge" to "From your site call WebToApp.share(text,url), WebToApp.toast(msg), WebToApp.vibrate(ms), WebToApp.getAppInfo(), WebToApp.notify(title,body) or WebToApp.showRewardedAd().",
                "Detect the app" to "The user agent contains \"WebToApp/2.0\" in default mode, and window.WebToApp exists.",
            ),
            listOf("Is the bridge safe?" to "It only answers pages on your own domain and the internal domains you list."),
        ),
        Tutorial(
            "server", "Getting started", "Connect to your build server", "Point the builder at the PC that runs the build server.", 3,
            listOf(
                "Start the server" to "On the PC run start-windows.cmd (or Docker). It prints the address to use, e.g. http://192.168.1.20:3000.",
                "Same network" to "Connect the phone to the same Wi-Fi as the PC, or use your public address with port forwarding / a tunnel.",
                "Enter the address" to "Profile → Build server → Server address, then Test connection.",
            ),
            listOf("Do I need an API key?" to "No. Each phone registers itself automatically. The admin key is only for managing all apps."),
        ),
    )

    fun byId(id: String) = ALL.firstOrNull { it.id == id }
}
