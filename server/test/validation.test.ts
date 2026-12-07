import { describe, expect, it } from "vitest";
import {
  createAppSchema,
  isValidPackageName,
  isValidWebsiteUrl,
  sniffImageType,
  suggestPackageName,
  updateAppSchema,
  validate,
} from "../src/validation.js";
import { androidString, propEscape, runtimeConfig } from "../src/project.js";

describe("package names", () => {
  it("accepts normal Android package names", () => {
    for (const p of ["com.example.app", "pk.saime.shop_2", "a.b", "com.Example.App1"]) expect(isValidPackageName(p)).toBe(true);
  });
  it("rejects bad package names", () => {
    for (const p of ["", "app", "com..app", "1com.app", "com.1app", "com.app-x", "com.class.app", "com.example.", ".com.app", "com.app.fun", "a".repeat(80) + "." + "b".repeat(80)])
      expect(isValidPackageName(p)).toBe(false);
  });
  it("suggests valid package names", () => {
    expect(suggestPackageName("Shop", "https://www.myshop.pk/home")).toBe("pk.myshop");
    expect(suggestPackageName("My Cool Shop!")).toBe("app.webtoapp.mycoolshop");
    expect(suggestPackageName("123")).toBe("app.webtoapp.myapp");
    expect(suggestPackageName("class")).toBe("app.webtoapp.class_");
    expect(suggestPackageName("x", "https://localhost:3000")).toBe("app.webtoapp.x");
    for (const s of [suggestPackageName("نام"), suggestPackageName("Café Ünïcode", "https://123.45.67.89")]) expect(isValidPackageName(s)).toBe(true);
  });
});

describe("website URL", () => {
  it("accepts http/https", () => {
    expect(isValidWebsiteUrl("https://example.com")).toBe(true);
    expect(isValidWebsiteUrl("http://192.168.1.10:8080/app")).toBe(true);
  });
  it("rejects other schemes and junk", () => {
    for (const u of ["javascript:alert(1)", "file:///etc/passwd", "ftp://x.com", "example.com", "", "https://user:pw@x.com", "https://" + "a".repeat(2100) + ".com"])
      expect(isValidWebsiteUrl(u)).toBe(false);
  });
});

describe("createAppSchema", () => {
  it("applies defaults", () => {
    const r = validate(createAppSchema, { name: "Test", websiteUrl: "https://example.com" });
    expect(r.ok).toBe(true);
    expect(r.data).toMatchObject({
      themeColor: "#3F51B5", orientation: "auto", versionName: "1.0.0", versionCode: 1,
      pullToRefresh: true, loader: true, fullScreenMode: false, navigationButtons: false,
      externalLinksInBrowser: true, notificationsEnabled: false,
    });
    expect(r.data!.packageName).toBeUndefined();
  });
  it("coerces multipart strings", () => {
    const r = validate(createAppSchema, {
      name: " Shop ", websiteUrl: "https://shop.com", packageName: "", themeColor: "#ff00aa", splashColor: "#00000080",
      pullToRefresh: "false", loader: "0", fullScreenMode: "on", navigationButtons: "yes", externalLinksInBrowser: "no",
      notificationsEnabled: "1", versionCode: "42", orientation: "landscape",
    });
    expect(r.ok).toBe(true);
    expect(r.data).toMatchObject({
      name: "Shop", themeColor: "#FF00AA", splashColor: "#00000080", pullToRefresh: false, loader: false,
      fullScreenMode: true, navigationButtons: true, externalLinksInBrowser: false, notificationsEnabled: true,
      versionCode: 42, orientation: "landscape",
    });
  });
  it("reports field errors", () => {
    const r = validate(createAppSchema, {
      name: "", websiteUrl: "javascript:x", packageName: "bad", themeColor: "red", orientation: "sideways",
      versionCode: "0", versionName: "!!", loader: "maybe",
    });
    expect(r.ok).toBe(false);
    expect(Object.keys(r.errors!).sort()).toEqual(
      ["loader", "name", "orientation", "packageName", "themeColor", "versionCode", "versionName", "websiteUrl"].sort(),
    );
  });
  it("rejects long names and control characters", () => {
    expect(validate(createAppSchema, { name: "x".repeat(51), websiteUrl: "https://a.com" }).ok).toBe(false);
    expect(validate(createAppSchema, { name: "a\nb", websiteUrl: "https://a.com" }).ok).toBe(false);
    expect(validate(createAppSchema, { name: "Tom & Jerry's <Shop>", websiteUrl: "https://a.com" }).ok).toBe(true);
  });
  it("update schema is strict and partial", () => {
    expect(validate(updateAppSchema, { loader: "true" }).ok).toBe(true);
    expect(validate(updateAppSchema, { evil: 1 }).ok).toBe(false);
    expect(validate(updateAppSchema, { themeColor: "#12" }).ok).toBe(false);
  });
});

describe("escaping for generated project files", () => {
  it("escapes Android string resources", () => {
    expect(androidString(`Tom & Jerry's "Shop" <1>`)).toBe(`Tom &amp; Jerry\\'s \\"Shop\\" &lt;1&gt;`);
    expect(androidString("@home")).toBe("\\@home");
    expect(androidString("?q")).toBe("\\?q");
    expect(androidString("a\\b")).toBe("a\\\\b");
  });
  it("escapes Windows paths for local.properties", () => {
    expect(propEscape("C:\\Users\\me\\AppData\\Local\\Android\\Sdk")).toBe("C\\:\\\\Users\\\\me\\\\AppData\\\\Local\\\\Android\\\\Sdk");
  });
  it("builds runtime config.json", () => {
    const cfg = runtimeConfig({
      id: "a", owner_id: "o", name: "N", website_url: "https://x.com", package_name: "com.x.y", theme_color: "#111111",
      splash_color: "#222222", orientation: "portrait", version_name: "1", version_code: 1, pull_to_refresh: 1, loader: 0,
      full_screen_mode: 1, navigation_buttons: 0, external_links_in_browser: 1, notifications_enabled: 0, has_icon: 0,
      keystore_password: "secret", key_alias: "release", created_at: "", updated_at: "",
      extras_json: "{}", has_splash: 0, has_google_services: 0,
    });
    expect(cfg).toMatchObject({
      schema: 2, name: "N", url: "https://x.com", themeColor: "#111111", splashColor: "#222222", orientation: "portrait",
      pullToRefresh: true, loader: false, fullScreenMode: true, navigationButtons: false, externalLinksInBrowser: true,
      notificationsEnabled: false,
    });
    expect(JSON.stringify(cfg)).not.toContain("secret");
  });
});

describe("image sniffing", () => {
  it("detects PNG/JPEG/WebP and rejects others", () => {
    expect(sniffImageType(Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0]))).toBe("png");
    expect(sniffImageType(Buffer.from([0xff, 0xd8, 0xff, 0xe0]))).toBe("jpeg");
    expect(sniffImageType(Buffer.from("RIFF0000WEBPVP8 "))).toBe("webp");
    expect(sniffImageType(Buffer.from("<svg></svg>"))).toBeNull();
  });
});
