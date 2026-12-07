import { z } from "zod";
import { HEX_COLOR_RE, isValidWebsiteUrl } from "./validation.js";

/**
 * Extended per-app options ("extras"), stored as JSON in apps.extras_json.
 * Every field has a default, so rows created by older versions (extras_json = '{}') keep working.
 */

export const ICON_KEYS = [
  "home", "search", "cart", "user", "heart", "bell", "info", "settings", "phone", "mail", "star", "share",
  "chat", "map", "calendar", "video", "list", "grid", "bag", "globe", "news", "book", "music", "camera",
  "whatsapp", "reload", "back", "forward", "menu", "plus",
] as const;

export const CATEGORIES = [
  "business", "store", "blog", "news", "education", "saas", "portfolio", "restaurant", "social", "other",
] as const;

export const FAB_ACTIONS = ["whatsapp", "call", "email", "sms", "url", "share", "reload", "home", "scrollTop"] as const;

const boolish = z.preprocess((v) => {
  if (typeof v === "string") {
    const s = v.trim().toLowerCase();
    if (["true", "1", "yes", "on"].includes(s)) return true;
    if (["false", "0", "no", "off", ""].includes(s)) return false;
  }
  if (typeof v === "number") return v !== 0;
  return v;
}, z.boolean());

const intish = (min: number, max: number) =>
  z.preprocess((v) => (typeof v === "string" && v.trim() !== "" ? Number(v) : v), z.number().int().min(min).max(max));

const optColor = z
  .string()
  .trim()
  .refine((c) => c === "" || HEX_COLOR_RE.test(c), "must be empty or a hex colour like #3F51B5")
  .transform((c) => c.toUpperCase());

const optUrl = z
  .string()
  .trim()
  .max(2048)
  .refine((u) => u === "" || isValidWebsiteUrl(u), "must be empty or a valid http(s) URL");

const text = (max: number) => z.string().max(max, `at most ${max} characters`);

const HOST_RE = /^(?=.{1,253}$)(\*\.)?([a-z0-9](-?[a-z0-9])*)(\.[a-z0-9](-?[a-z0-9])*)+$/i;
const host = z.string().trim().toLowerCase().refine((h) => HOST_RE.test(h), "must be a host name like shop.example.com");

export const ADMOB_APP_RE = /^ca-app-pub-\d{16}~\d{10}$/;
export const ADMOB_UNIT_RE = /^ca-app-pub-\d{16}\/\d{10}$/;
const admobApp = z.string().trim().refine((s) => s === "" || ADMOB_APP_RE.test(s), "AdMob app ID looks like ca-app-pub-1234567890123456~1234567890");
const admobUnit = z.string().trim().refine((s) => s === "" || ADMOB_UNIT_RE.test(s), "Ad unit ID looks like ca-app-pub-1234567890123456/1234567890");

/** Relative paths ("/shop") are resolved against the website URL by the app. */
const linkTarget = z
  .string()
  .trim()
  .min(1, "url is required")
  .max(2048)
  .refine((u) => u.startsWith("/") || isValidWebsiteUrl(u) || /^(tel|mailto|sms|whatsapp|intent|geo):/i.test(u), "must be a full URL, a path like /shop, or tel:/mailto:");

export const navItemSchema = z.object({
  title: z.string().trim().min(1, "title is required").max(30),
  url: linkTarget,
  icon: z.enum(ICON_KEYS).default("globe"),
});
export type NavItem = z.infer<typeof navItemSchema>;

const navList = (max: number) =>
  z.preprocess((v) => (typeof v === "string" ? safeJson(v) : v), z.array(navItemSchema).max(max, `at most ${max} items`));

const hostList = z.preprocess(
  (v) => (typeof v === "string" ? v.split(/[\s,]+/).filter(Boolean) : v),
  z.array(host).max(20, "at most 20 hosts"),
);

function safeJson(s: string): unknown {
  try {
    return JSON.parse(s);
  } catch {
    return s;
  }
}

export const extrasShape = {
  // --- basic info
  category: z.enum(CATEGORIES).default("other"),
  description: text(500).default(""),
  // --- branding
  secondaryColor: optColor.default(""),
  statusBarColor: optColor.default(""),
  darkMode: z.enum(["off", "system", "always"]).default("off"),
  splashDurationMs: intish(0, 10_000).default(1000),
  loaderStyle: z.enum(["bar", "spinner", "both"]).default("bar"),
  // --- web engine
  userAgentMode: z.enum(["default", "desktop", "custom"]).default("default"),
  customUserAgent: text(400).default(""),
  enableJavaScript: boolish.default(true),
  enableDomStorage: boolish.default(true),
  enableZoom: boolish.default(true),
  acceptCookies: boolish.default(true),
  thirdPartyCookies: boolish.default(true),
  cacheMode: z.enum(["default", "cacheFirst", "noCache"]).default("default"),
  enableOfflineCache: boolish.default(true),
  showNoInternetAlert: boolish.default(false),
  offlineTitle: text(60).default(""),
  offlineMessage: text(200).default(""),
  allowFileDownloads: boolish.default(true),
  allowFileUploads: boolish.default(true),
  customCss: text(20_000).default(""),
  customJs: text(50_000).default(""),
  jsBridge: boolish.default(true),
  internalHosts: hostList.default([]),
  // --- permissions
  permissionLocation: boolish.default(true),
  permissionCamera: boolish.default(true),
  permissionMicrophone: boolish.default(true),
  permissionStorage: boolish.default(true),
  // --- screen & behaviour
  keepScreenOn: boolish.default(false),
  exitConfirmation: boolish.default(false),
  exitDialogTitle: text(60).default(""),
  exitDialogMessage: text(200).default(""),
  doubleBackToExit: boolish.default(true),
  // --- deep links
  deepLinksEnabled: boolish.default(false),
  deepLinkHosts: hostList.default([]),
  customScheme: z.string().trim().toLowerCase().refine((s) => s === "" || /^[a-z][a-z0-9+.-]{1,30}$/.test(s), "scheme must be letters/digits like myapp").default(""),
  // --- navigation UI
  toolbarEnabled: boolish.default(false),
  toolbarTitle: text(40).default(""),
  drawerEnabled: boolish.default(false),
  drawerItems: navList(20).default([]),
  drawerHeaderSubtitle: text(80).default(""),
  bottomBarEnabled: boolish.default(false),
  bottomBarItems: navList(5).default([]),
  fabEnabled: boolish.default(false),
  fabAction: z.enum(FAB_ACTIONS).default("share"),
  fabValue: text(300).default(""),
  fabIcon: z.enum(ICON_KEYS).default("share"),
  fabColor: optColor.default(""),
  // --- engagement
  ratingDialogEnabled: boolish.default(false),
  ratingAfterLaunches: intish(1, 100).default(5),
  shareAppEnabled: boolish.default(true),
  shareText: text(300).default(""),
  privacyPolicyUrl: optUrl.default(""),
  privacyConsentOnFirstLaunch: boolish.default(false),
  // --- AdMob (user's own IDs)
  adsEnabled: boolish.default(false),
  adsUseTestIds: boolish.default(false),
  admobAppId: admobApp.default(""),
  bannerAdId: admobUnit.default(""),
  interstitialAdId: admobUnit.default(""),
  interstitialEveryNPages: intish(1, 100).default(5),
  interstitialMinIntervalSec: intish(0, 3600).default(60),
  rewardedAdId: admobUnit.default(""),
  nativeAdId: admobUnit.default(""),
  appOpenAdId: admobUnit.default(""),
  // --- Firebase (user's own google-services.json)
  pushEnabled: boolish.default(false),
  pushTopic: z.string().trim().refine((s) => /^[a-zA-Z0-9-_.~%]{1,100}$/.test(s), "topic: letters, digits, - _ . ~ %").default("all"),
  analyticsEnabled: boolish.default(false),
  crashlyticsEnabled: boolish.default(false),
  // --- build
  validateUrlBeforeBuild: boolish.default(true),
};

/** Full schema with defaults (used for reading stored JSON and for create). */
export const extrasSchema = z.object(extrasShape).strip().superRefine((e, ctx) => {
  if (e.adsEnabled && !e.adsUseTestIds) {
    if (!e.admobAppId) ctx.addIssue({ code: "custom", path: ["admobAppId"], message: "AdMob app ID is required when ads are on" });
    if (!e.bannerAdId && !e.interstitialAdId && !e.rewardedAdId && !e.nativeAdId && !e.appOpenAdId) {
      ctx.addIssue({ code: "custom", path: ["bannerAdId"], message: "Add at least one ad unit ID" });
    }
  }
  if (e.userAgentMode === "custom" && !e.customUserAgent.trim()) {
    ctx.addIssue({ code: "custom", path: ["customUserAgent"], message: "Enter a user agent or pick another mode" });
  }
  if (["whatsapp", "call", "sms", "email", "url"].includes(e.fabAction) && e.fabEnabled && !e.fabValue.trim()) {
    ctx.addIssue({ code: "custom", path: ["fabValue"], message: "This button action needs a value (number, e-mail or URL)" });
  }
  if (e.bottomBarEnabled && e.bottomBarItems.length < 2) {
    ctx.addIssue({ code: "custom", path: ["bottomBarItems"], message: "Bottom bar needs 2 to 5 items" });
  }
  if (e.drawerEnabled && e.drawerItems.length < 1) {
    ctx.addIssue({ code: "custom", path: ["drawerItems"], message: "Add at least one menu item" });
  }
});

export type Extras = z.infer<typeof extrasSchema>;

/** Partial patch: only keys present are validated; merged over stored extras then re-validated. */
export const extrasPatchSchema = z.object(extrasShape).partial().strict();

/** Google's public sample IDs (always serve test ads). */
export const TEST_ADS = {
  admobAppId: "ca-app-pub-3940256099942544~3347511713",
  bannerAdId: "ca-app-pub-3940256099942544/9214589741",
  interstitialAdId: "ca-app-pub-3940256099942544/1033173712",
  rewardedAdId: "ca-app-pub-3940256099942544/5224354917",
  nativeAdId: "ca-app-pub-3940256099942544/2247696110",
  appOpenAdId: "ca-app-pub-3940256099942544/9257395921",
};

export function defaultExtras(): Extras {
  return extrasSchema.parse({});
}

/** Parse stored JSON leniently: invalid/unknown values fall back to defaults instead of breaking old rows. */
export function readExtras(json: string | null | undefined): Extras {
  let raw: Record<string, unknown> = {};
  try {
    raw = json ? (JSON.parse(json) as Record<string, unknown>) : {};
  } catch {
    raw = {};
  }
  const r = extrasSchema.safeParse(raw);
  if (r.success) return r.data;
  // Drop offending keys one by one.
  const clean: Record<string, unknown> = { ...raw };
  for (const issue of r.error.issues) delete clean[String(issue.path[0])];
  const r2 = z.object(extrasShape).strip().safeParse(clean);
  return r2.success ? r2.data : defaultExtras();
}

/** Ads IDs actually compiled into the app (test IDs if requested). */
export function effectiveAds(e: Extras) {
  if (!e.adsEnabled) return null;
  if (e.adsUseTestIds) return { ...TEST_ADS };
  return {
    admobAppId: e.admobAppId,
    bannerAdId: e.bannerAdId,
    interstitialAdId: e.interstitialAdId,
    rewardedAdId: e.rewardedAdId,
    nativeAdId: e.nativeAdId,
    appOpenAdId: e.appOpenAdId,
  };
}

/** Validate a google-services.json upload and check it contains the app's package name. */
export function checkGoogleServices(buf: Buffer, packageName: string): { ok: true } | { ok: false; error: string } {
  let j: unknown;
  try {
    j = JSON.parse(buf.toString("utf8"));
  } catch {
    return { ok: false, error: "google-services.json is not valid JSON" };
  }
  const o = j as { project_info?: { project_id?: string }; client?: { client_info?: { android_client_info?: { package_name?: string } } }[] };
  if (!o.project_info?.project_id || !Array.isArray(o.client)) {
    return { ok: false, error: "This doesn't look like a google-services.json from the Firebase console" };
  }
  const pkgs = o.client.map((c) => c.client_info?.android_client_info?.package_name).filter(Boolean);
  if (!pkgs.includes(packageName)) {
    return { ok: false, error: `google-services.json has no Android app with package ${packageName} (found: ${pkgs.join(", ") || "none"}). Add this package in Firebase first.` };
  }
  return { ok: true };
}
