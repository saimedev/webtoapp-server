import { describe, expect, it } from "vitest";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { DatabaseSync } from "node:sqlite";
import {
  checkGoogleServices,
  defaultExtras,
  effectiveAds,
  extrasPatchSchema,
  extrasSchema,
  readExtras,
  TEST_ADS,
} from "../src/extras.js";
import { validate } from "../src/validation.js";
import { buildFlags, patchManifest, runtimeConfig } from "../src/project.js";
import { parseHtml } from "../src/siteinfo.js";
import { estimateProgress } from "../src/builder.js";
import { TEMPLATES } from "../src/templates.js";
import { Db, type AppRow } from "../src/db.js";

const baseRow = (over: Partial<AppRow> = {}): AppRow => ({
  id: "a", owner_id: "o", name: "Shop", website_url: "https://shop.example.com", package_name: "com.example.shop",
  theme_color: "#112233", splash_color: "#FFFFFF", orientation: "portrait", version_name: "1.0", version_code: 1,
  pull_to_refresh: 1, loader: 1, full_screen_mode: 0, navigation_buttons: 0, external_links_in_browser: 1,
  notifications_enabled: 1, has_icon: 0, keystore_password: "secret", key_alias: "release", created_at: "", updated_at: "",
  extras_json: "{}", has_splash: 0, has_google_services: 0, ...over,
});

const MANIFEST = `<manifest>
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" /> <!-- w2a:location -->
    <uses-permission android:name="android.permission.CAMERA" /> <!-- w2a:camera -->
    <uses-permission android:name="android.permission.RECORD_AUDIO" /> <!-- w2a:microphone -->
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" /> <!-- w2a:notifications -->
    <application>
        <activity android:name=".MainActivity">
            <!-- W2A_DEEPLINKS -->
        </activity>
        <!-- W2A_APPLICATION_EXTRAS -->
    </application>
</manifest>`;

describe("extras schema", () => {
  it("has sensible defaults", () => {
    const d = defaultExtras();
    expect(d.darkMode).toBe("off");
    expect(d.enableJavaScript).toBe(true);
    expect(d.adsEnabled).toBe(false);
    expect(d.pushTopic).toBe("all");
    expect(d.bottomBarItems).toEqual([]);
  });

  it("accepts a full configuration, including multipart-style strings", () => {
    const r = validate(extrasSchema, {
      category: "store", secondaryColor: "#ff00aa", darkMode: "system", loaderStyle: "both", splashDurationMs: "1500",
      userAgentMode: "desktop", enableZoom: "false", cacheMode: "cacheFirst", customCss: "body{margin:0}",
      internalHosts: "pay.example.com, *.cdn.example.com", deepLinksEnabled: "true", customScheme: "MyShop",
      drawerEnabled: true, drawerItems: JSON.stringify([{ title: "Home", url: "/", icon: "home" }]),
      bottomBarEnabled: true, bottomBarItems: [{ title: "Home", url: "/", icon: "home" }, { title: "Call", url: "tel:+923001234567", icon: "phone" }],
      fabEnabled: true, fabAction: "whatsapp", fabValue: "+923001234567",
      adsEnabled: true, adsUseTestIds: true, pushEnabled: true, pushTopic: "news",
    });
    expect(r.ok).toBe(true);
    expect(r.data!.secondaryColor).toBe("#FF00AA");
    expect(r.data!.splashDurationMs).toBe(1500);
    expect(r.data!.enableZoom).toBe(false);
    expect(r.data!.internalHosts).toEqual(["pay.example.com", "*.cdn.example.com"]);
    expect(r.data!.customScheme).toBe("myshop");
    expect(r.data!.drawerItems[0]).toEqual({ title: "Home", url: "/", icon: "home" });
  });

  it("rejects inconsistent or invalid options", () => {
    const bad = (x: Record<string, unknown>) => validate(extrasSchema, x);
    expect(bad({ adsEnabled: true }).errors).toHaveProperty("admobAppId");
    expect(bad({ adsEnabled: true, admobAppId: "ca-app-pub-1234567890123456~1234567890" }).errors).toHaveProperty("bannerAdId");
    expect(bad({ admobAppId: "nope" }).ok).toBe(false);
    expect(bad({ userAgentMode: "custom" }).errors).toHaveProperty("customUserAgent");
    expect(bad({ fabEnabled: true, fabAction: "call" }).errors).toHaveProperty("fabValue");
    expect(bad({ bottomBarEnabled: true, bottomBarItems: [{ title: "A", url: "/" }] }).errors).toHaveProperty("bottomBarItems");
    expect(bad({ bottomBarItems: Array.from({ length: 6 }, () => ({ title: "A", url: "/" })) }).ok).toBe(false);
    expect(bad({ drawerEnabled: true }).errors).toHaveProperty("drawerItems");
    expect(bad({ drawerItems: [{ title: "x", url: "javascript:alert(1)" }] }).ok).toBe(false);
    expect(bad({ secondaryColor: "red" }).ok).toBe(false);
    expect(bad({ darkMode: "sometimes" }).ok).toBe(false);
    expect(bad({ internalHosts: "not a host!" }).ok).toBe(false);
    expect(bad({ customScheme: "1x" }).ok).toBe(false);
    expect(bad({ privacyPolicyUrl: "ftp://x" }).ok).toBe(false);
    expect(bad({ pushTopic: "has space" }).ok).toBe(false);
    expect(bad({ customCss: "x".repeat(20_001) }).ok).toBe(false);
  });

  it("patch schema rejects unknown keys, full schema drops them", () => {
    expect(validate(extrasPatchSchema, { nope: 1 }).ok).toBe(false);
    expect(validate(extrasPatchSchema, { darkMode: "always" }).ok).toBe(true);
    expect(extrasSchema.parse({ nope: 1 })).not.toHaveProperty("nope");
  });

  it("readExtras is lenient with stored JSON", () => {
    expect(readExtras(null)).toEqual(defaultExtras());
    expect(readExtras("not json")).toEqual(defaultExtras());
    const e = readExtras(JSON.stringify({ darkMode: "bogus", enableZoom: false, future: 1 }));
    expect(e.darkMode).toBe("off");
    expect(e.enableZoom).toBe(false);
  });

  it("effective ads use Google's test IDs when asked", () => {
    expect(effectiveAds(defaultExtras())).toBeNull();
    expect(effectiveAds({ ...defaultExtras(), adsEnabled: true, adsUseTestIds: true })).toEqual(TEST_ADS);
  });

  it("every template preset validates (contact presets only miss the user's number)", () => {
    for (const t of TEMPLATES) {
      expect(validate(extrasPatchSchema, t.extras).ok, t.id).toBe(true);
      const r = validate(extrasSchema, { ...t.extras, fabValue: (t.extras as { fabValue?: string }).fabValue || "+923001234567" });
      expect(r.ok, `${t.id}: ${JSON.stringify(r.errors)}`).toBe(true);
    }
  });
});

describe("google-services.json check", () => {
  const gs = (pkg: string) => Buffer.from(JSON.stringify({
    project_info: { project_id: "demo-proj" },
    client: [{ client_info: { android_client_info: { package_name: pkg } } }],
  }));
  it("accepts a matching file", () => expect(checkGoogleServices(gs("com.example.shop"), "com.example.shop").ok).toBe(true));
  it("rejects wrong package, junk and non-Firebase JSON", () => {
    expect(checkGoogleServices(gs("com.other"), "com.example.shop").ok).toBe(false);
    expect(checkGoogleServices(Buffer.from("{"), "com.example.shop").ok).toBe(false);
    expect(checkGoogleServices(Buffer.from("{}"), "com.example.shop").ok).toBe(false);
  });
});

describe("generated project", () => {
  it("config.json carries extras and never secrets", () => {
    const row = baseRow({ extras_json: JSON.stringify({ darkMode: "always", adsEnabled: true, adsUseTestIds: true, bottomBarEnabled: true,
      bottomBarItems: [{ title: "A", url: "/", icon: "home" }, { title: "B", url: "/b", icon: "cart" }] }) });
    const c = runtimeConfig(row);
    expect(c.schema).toBe(2);
    expect(c.darkMode).toBe("always");
    expect(c.ads).toMatchObject({ enabled: true, bannerAdId: TEST_ADS.bannerAdId });
    expect(c.bottomBarItems).toHaveLength(2);
    expect(c.secondaryColor).toBe("#112233");
    expect(c.push.enabled).toBe(false);
    expect(JSON.stringify(c)).not.toContain("secret");
  });

  it("Firebase flags need an uploaded google-services.json", () => {
    const e = JSON.stringify({ pushEnabled: true, analyticsEnabled: true });
    expect(buildFlags(baseRow({ extras_json: e }))).toEqual({ ads: false, push: false, analytics: false, crashlytics: false });
    expect(buildFlags(baseRow({ extras_json: e, has_google_services: 1 }))).toEqual({ ads: false, push: true, analytics: true, crashlytics: false });
  });

  it("patches the manifest: permissions, deep links, AdMob, FCM", () => {
    const row = baseRow({
      has_google_services: 1, notifications_enabled: 0,
      extras_json: JSON.stringify({ permissionLocation: false, permissionMicrophone: false, deepLinksEnabled: true,
        deepLinkHosts: ["m.example.com"], customScheme: "shop", adsEnabled: true, adsUseTestIds: true, pushEnabled: true }),
    });
    const x = patchManifest(MANIFEST, row);
    expect(x).not.toContain("ACCESS_FINE_LOCATION");
    expect(x).not.toContain("RECORD_AUDIO");
    expect(x).toContain("android.permission.CAMERA");
    expect(x).toContain("POST_NOTIFICATIONS"); // kept because push is on
    expect(x).toContain('android:host="shop.example.com"');
    expect(x).toContain('android:host="m.example.com"');
    expect(x).toContain('android:scheme="shop"');
    expect(x).toContain(TEST_ADS.admobAppId);
    expect(x).toContain(".push.W2AMessagingService");
    expect(x).not.toContain("W2A_DEEPLINKS");

    const plain = patchManifest(MANIFEST, baseRow({ notifications_enabled: 0 }));
    expect(plain).not.toContain("intent-filter");
    expect(plain).not.toContain("APPLICATION_ID");
    expect(plain).not.toContain("POST_NOTIFICATIONS");
    expect(plain).toContain("firebase_analytics_collection_deactivated");
  });
});

describe("site info parsing", () => {
  it("reads title, colour, icons and manifest", () => {
    const p = parseHtml(`<html><head><title> My  Shop </title>
      <meta property="og:site_name" content="Shop &amp; Co">
      <meta name="description" content="Best shop">
      <meta name="theme-color" content="#ff5500">
      <link rel="apple-touch-icon" sizes="180x180" href="/apple.png">
      <link rel="icon" href="favicon.ico">
      <link rel="manifest" href="/site.webmanifest"></head></html>`, "https://shop.example.com/a/");
    expect(p.title).toBe("My Shop");
    expect(p.siteName).toBe("Shop & Co");
    expect(p.description).toBe("Best shop");
    expect(p.themeColor?.toUpperCase()).toBe("#FF5500");
    expect(p.icons).toContain("https://shop.example.com/apple.png");
    expect(p.icons).toContain("https://shop.example.com/a/favicon.ico");
    expect(p.manifest).toBe("https://shop.example.com/site.webmanifest");
  });
});

describe("build progress", () => {
  it("is estimated from the log", () => {
    const dir = fs.mkdtempSync(path.join(os.tmpdir(), "w2a-prog-"));
    const f = path.join(dir, "build.log");
    expect(estimateProgress("QUEUED", f)).toEqual({ stage: "queued", percent: 0 });
    fs.writeFileSync(f, "[1/5] x\n[2/5] y\n[3/5] z\n[4/5] g\n" + "> Task :app:x\n".repeat(30));
    const p = estimateProgress("IN_PROGRESS", f);
    expect(p.stage).toBe("compiling");
    expect(p.percent).toBeGreaterThan(30);
    expect(p.percent).toBeLessThan(95);
    expect(estimateProgress("SUCCESS", f).percent).toBe(100);
  });
});

describe("database migration", () => {
  it("upgrades a v1 database in place without losing rows", () => {
    const dir = fs.mkdtempSync(path.join(os.tmpdir(), "w2a-mig-"));
    const file = path.join(dir, "w2a.db");
    fs.copyFileSync(path.join(__dirname, "fixtures", "v1.db"), file);
    const before = new DatabaseSync(file);
    const n = (before.prepare("SELECT COUNT(*) AS n FROM apps").get() as { n: number }).n;
    const cols0 = (before.prepare("PRAGMA table_info(apps)").all() as { name: string }[]).map((c) => c.name);
    before.close();
    expect(n).toBeGreaterThan(0);
    expect(cols0).not.toContain("extras_json");

    const db = new Db(file);
    expect(db.schemaVersion()).toBe(2);
    const apps = db.sql.prepare("SELECT * FROM apps").all() as unknown as AppRow[];
    expect(apps).toHaveLength(n);
    for (const a of apps) {
      expect(a.extras_json).toBe("{}");
      expect(a.has_splash).toBe(0);
      expect(readExtras(a.extras_json)).toEqual(defaultExtras());
      expect(runtimeConfig(a).schema).toBe(2);
    }
    db.sql.close();
    // Opening again is a no-op.
    const again = new Db(file);
    expect(again.schemaVersion()).toBe(2);
    expect((again.sql.prepare("SELECT COUNT(*) AS n FROM apps").get() as { n: number }).n).toBe(n);
  });
});
