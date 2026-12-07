import fs from "node:fs";
import path from "node:path";
import type { AppRow } from "./db.js";
import { effectiveAds, readExtras, type Extras } from "./extras.js";

/** Escape text for an Android <string> resource. */
export function androidString(s: string): string {
  let out = s
    .replace(/\\/g, "\\\\")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/'/g, "\\'")
    .replace(/"/g, '\\"');
  if (/^[@?]/.test(out)) out = `\\${out}`;
  return out;
}

/** Escape a value for a Java .properties file (local.properties on Windows needs C\:\\...). */
export function propEscape(s: string): string {
  return s.replace(/\\/g, "\\\\").replace(/:/g, "\\:").replace(/=/g, "\\=");
}

/** Runtime configuration read by the template app from assets/config.json (schema 2). */
export function runtimeConfig(app: AppRow) {
  const e = readExtras(app.extras_json);
  const ads = effectiveAds(e);
  return {
    schema: 2,
    name: app.name,
    url: app.website_url,
    packageName: app.package_name,
    versionName: app.version_name,
    themeColor: app.theme_color,
    splashColor: app.splash_color,
    orientation: app.orientation,
    pullToRefresh: !!app.pull_to_refresh,
    loader: !!app.loader,
    fullScreenMode: !!app.full_screen_mode,
    navigationButtons: !!app.navigation_buttons,
    externalLinksInBrowser: !!app.external_links_in_browser,
    notificationsEnabled: !!app.notifications_enabled,
    hasSplashImage: !!app.has_splash,
    category: e.category,
    description: e.description,
    secondaryColor: e.secondaryColor || app.theme_color,
    statusBarColor: e.statusBarColor || app.theme_color,
    darkMode: e.darkMode,
    splashDurationMs: e.splashDurationMs,
    loaderStyle: e.loaderStyle,
    userAgentMode: e.userAgentMode,
    customUserAgent: e.customUserAgent,
    enableJavaScript: e.enableJavaScript,
    enableDomStorage: e.enableDomStorage,
    enableZoom: e.enableZoom,
    acceptCookies: e.acceptCookies,
    thirdPartyCookies: e.thirdPartyCookies,
    cacheMode: e.cacheMode,
    enableOfflineCache: e.enableOfflineCache,
    showNoInternetAlert: e.showNoInternetAlert,
    offlineTitle: e.offlineTitle,
    offlineMessage: e.offlineMessage,
    allowFileDownloads: e.allowFileDownloads,
    allowFileUploads: e.allowFileUploads,
    customCss: e.customCss,
    customJs: e.customJs,
    jsBridge: e.jsBridge,
    internalHosts: e.internalHosts,
    permissionLocation: e.permissionLocation,
    permissionCamera: e.permissionCamera,
    permissionMicrophone: e.permissionMicrophone,
    permissionStorage: e.permissionStorage,
    keepScreenOn: e.keepScreenOn,
    exitConfirmation: e.exitConfirmation,
    exitDialogTitle: e.exitDialogTitle,
    exitDialogMessage: e.exitDialogMessage,
    doubleBackToExit: e.doubleBackToExit,
    deepLinksEnabled: e.deepLinksEnabled,
    toolbarEnabled: e.toolbarEnabled,
    toolbarTitle: e.toolbarTitle || app.name,
    drawerEnabled: e.drawerEnabled,
    drawerItems: e.drawerItems,
    drawerHeaderSubtitle: e.drawerHeaderSubtitle,
    bottomBarEnabled: e.bottomBarEnabled,
    bottomBarItems: e.bottomBarItems,
    fabEnabled: e.fabEnabled,
    fabAction: e.fabAction,
    fabValue: e.fabValue,
    fabIcon: e.fabIcon,
    fabColor: e.fabColor || e.secondaryColor || app.theme_color,
    ratingDialogEnabled: e.ratingDialogEnabled,
    ratingAfterLaunches: e.ratingAfterLaunches,
    shareAppEnabled: e.shareAppEnabled,
    shareText: e.shareText,
    privacyPolicyUrl: e.privacyPolicyUrl,
    privacyConsentOnFirstLaunch: e.privacyConsentOnFirstLaunch,
    ads: ads
      ? {
          enabled: true,
          testMode: e.adsUseTestIds,
          bannerAdId: ads.bannerAdId,
          interstitialAdId: ads.interstitialAdId,
          interstitialEveryNPages: e.interstitialEveryNPages,
          interstitialMinIntervalSec: e.interstitialMinIntervalSec,
          rewardedAdId: ads.rewardedAdId,
          nativeAdId: ads.nativeAdId,
          appOpenAdId: ads.appOpenAdId,
        }
      : { enabled: false },
    push: { enabled: e.pushEnabled && !!app.has_google_services, topic: e.pushTopic },
  };
}

/** Build-time switches for the template's Gradle script (decide which SDKs get compiled in). */
export function buildFlags(app: AppRow, e: Extras = readExtras(app.extras_json)) {
  const firebase = !!app.has_google_services;
  return {
    ads: !!effectiveAds(e),
    push: firebase && e.pushEnabled,
    analytics: firebase && e.analyticsEnabled,
    crashlytics: firebase && e.crashlyticsEnabled,
  };
}

function xmlAttr(s: string): string {
  return s.replace(/&/g, "&amp;").replace(/"/g, "&quot;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
}

/**
 * Applies per-app manifest changes to the template's AndroidManifest.xml text:
 * drops permissions the app doesn't use, adds deep-link filters, the AdMob app ID and the FCM service.
 */
export function patchManifest(xml: string, app: AppRow): string {
  const e = readExtras(app.extras_json);
  const flags = buildFlags(app, e);
  const drop = (tag: string, on: boolean) => {
    if (!on) xml = xml.split("\n").filter((l) => !l.includes(`w2a:${tag}`)).join("\n");
  };
  drop("location", e.permissionLocation);
  drop("camera", e.permissionCamera);
  drop("microphone", e.permissionMicrophone);
  drop("storage", e.permissionStorage && e.allowFileDownloads);
  drop("notifications", !!app.notifications_enabled || flags.push);

  const appExtras: string[] = [];
  const ads = effectiveAds(e);
  if (ads) {
    appExtras.push(`<meta-data android:name="com.google.android.gms.ads.APPLICATION_ID" android:value="${xmlAttr(ads.admobAppId)}" />`);
  }
  if (flags.push) {
    appExtras.push(
      `<service android:name=".push.W2AMessagingService" android:exported="false">`,
      `    <intent-filter><action android:name="com.google.firebase.MESSAGING_EVENT" /></intent-filter>`,
      `</service>`,
      `<meta-data android:name="com.google.firebase.messaging.default_notification_channel_id" android:value="push" />`,
      `<meta-data android:name="com.google.firebase.messaging.default_notification_color" android:resource="@color/w2a_theme" />`,
    );
  }
  if (ads && flags.analytics) {
    // play-services-ads and firebase-analytics both declare this property; keep the ads one.
    appExtras.push(`<property android:name="android.adservices.AD_SERVICES_CONFIG" android:resource="@xml/gma_ad_services_config" tools:replace="android:resource" />`);
  }
  if (!flags.analytics) {
    appExtras.push(`<meta-data android:name="firebase_analytics_collection_deactivated" android:value="true" />`);
  }
  xml = xml.replace("<!-- W2A_APPLICATION_EXTRAS -->", appExtras.map((l) => `        ${l}`).join("\n"));

  const filters: string[] = [];
  if (e.deepLinksEnabled) {
    const hosts = new Set<string>();
    try { hosts.add(new URL(app.website_url).hostname.toLowerCase()); } catch { /* validated already */ }
    for (const h of e.deepLinkHosts) hosts.add(h);
    if (hosts.size) {
      filters.push(`<intent-filter android:autoVerify="true">`,
        `    <action android:name="android.intent.action.VIEW" />`,
        `    <category android:name="android.intent.category.DEFAULT" />`,
        `    <category android:name="android.intent.category.BROWSABLE" />`,
        `    <data android:scheme="https" />`,
        `    <data android:scheme="http" />`,
        ...[...hosts].map((h) => `    <data android:host="${xmlAttr(h)}" />`),
        `</intent-filter>`);
    }
  }
  if (e.customScheme) {
    filters.push(`<intent-filter>`,
      `    <action android:name="android.intent.action.VIEW" />`,
      `    <category android:name="android.intent.category.DEFAULT" />`,
      `    <category android:name="android.intent.category.BROWSABLE" />`,
      `    <data android:scheme="${xmlAttr(e.customScheme)}" />`,
      `</intent-filter>`);
  }
  xml = xml.replace("<!-- W2A_DEEPLINKS -->", filters.map((l) => `            ${l}`).join("\n"));
  return xml;
}

/** Digital Asset Links JSON the site owner hosts at /.well-known/assetlinks.json to verify app links. */
export function assetLinks(packageName: string, sha256: string) {
  return [{
    relation: ["delegate_permission/common.handle_all_urls"],
    target: { namespace: "android_app", package_name: packageName, sha256_cert_fingerprints: [sha256] },
  }];
}

const SKIP = new Set(["build", ".gradle", ".idea", ".kotlin", "local.properties", "webtoapp.properties"]);

/** Copy the template into the per-app workspace (kept between builds so Gradle can be incremental). */
export function syncTemplate(templateDir: string, workDir: string): void {
  if (!fs.existsSync(path.join(templateDir, "app", "build.gradle.kts"))) {
    throw new Error(`Template project not found at ${templateDir} (set TEMPLATE_DIR)`);
  }
  fs.mkdirSync(workDir, { recursive: true });
  fs.cpSync(templateDir, workDir, {
    recursive: true,
    force: true,
    filter: (src) => !SKIP.has(path.basename(src)),
  });
  if (process.platform !== "win32") {
    const gw = path.join(workDir, "gradlew");
    if (fs.existsSync(gw)) fs.chmodSync(gw, 0o755);
  }
}

/** Write everything that makes this build "this app". */
export function writeAppFiles(workDir: string, app: AppRow, androidHome: string): void {
  const main = path.join(workDir, "app", "src", "main");
  fs.mkdirSync(path.join(main, "assets"), { recursive: true });
  fs.writeFileSync(path.join(main, "assets", "config.json"), JSON.stringify(runtimeConfig(app), null, 2));

  const values = path.join(main, "res", "values");
  fs.mkdirSync(values, { recursive: true });
  const theme = app.theme_color.length === 9 ? `#${app.theme_color.slice(7)}${app.theme_color.slice(1, 7)}` : app.theme_color;
  const splash = app.splash_color.length === 9 ? `#${app.splash_color.slice(7)}${app.splash_color.slice(1, 7)}` : app.splash_color;
  fs.writeFileSync(
    path.join(values, "w2a_generated.xml"),
    `<?xml version="1.0" encoding="utf-8"?>
<!-- Generated by the WebToApp build server. Do not edit. -->
<resources>
    <string name="app_name">${androidString(app.name)}</string>
    <color name="w2a_theme">${theme}</color>
    <color name="w2a_splash">${splash}</color>
    <color name="ic_launcher_background">${app.has_icon ? "#FFFFFF" : theme}</color>
</resources>
`,
  );

  fs.writeFileSync(
    path.join(workDir, "app", "webtoapp.properties"),
    [
      "# Generated by the WebToApp build server",
      `applicationId=${app.package_name}`,
      `versionCode=${app.version_code}`,
      `versionName=${propEscape(app.version_name)}`,
      ...Object.entries(buildFlags(app)).map(([k, v]) => `${k}=${v}`),
      "",
    ].join("\n"),
  );

  if (androidHome) {
    fs.writeFileSync(path.join(workDir, "local.properties"), `sdk.dir=${propEscape(androidHome)}\n`);
  }

  const manifest = path.join(main, "AndroidManifest.xml");
  fs.writeFileSync(manifest, patchManifest(fs.readFileSync(manifest, "utf8"), app));
}

/** Splash image + google-services.json (or remove stale copies from an earlier build). */
export function writeAppAssets(workDir: string, app: AppRow, files: { splash?: string; googleServices?: string }): void {
  const nodpi = path.join(workDir, "app", "src", "main", "res", "drawable-nodpi");
  fs.mkdirSync(nodpi, { recursive: true });
  const splashDst = path.join(nodpi, "w2a_splash_image.png");
  if (app.has_splash && files.splash && fs.existsSync(files.splash)) fs.copyFileSync(files.splash, splashDst);
  const gsDst = path.join(workDir, "app", "google-services.json");
  if (app.has_google_services && files.googleServices && fs.existsSync(files.googleServices)) fs.copyFileSync(files.googleServices, gsDst);
  else fs.rmSync(gsDst, { force: true });
}
