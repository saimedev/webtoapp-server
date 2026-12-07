import { beforeEach, describe, expect, it } from "vitest";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import request from "supertest";
import sharp from "sharp";
import { createServerApp } from "../src/api.js";
import { Db } from "../src/db.js";
import type { ServerConfig } from "../src/config.js";

function makeCfg(dir: string, over: Partial<ServerConfig> = {}): ServerConfig {
  return {
    host: "127.0.0.1", port: 0, dataDir: dir, templateDir: dir, publicBaseUrl: "", adminApiKey: "admin-key",
    registrationSecret: "", workers: 1, buildTimeoutMs: 60_000, androidHome: "", javaHome: "", gradleUserHome: "",
    gradleDaemon: false, gradleExtraArgs: [], tlsCert: "", tlsKey: "", maxIconBytes: 2 * 1024 * 1024,
    defaultPackagePrefix: "app.webtoapp", ...over,
  };
}

let kicks = 0;
const queue = { kick: () => { kicks++; }, active: 0 };

describe("REST API", () => {
  let app: ReturnType<typeof createServerApp>;
  let cfg: ServerConfig;
  let db: Db;
  beforeEach(() => {
    const dir = fs.mkdtempSync(path.join(os.tmpdir(), "w2a-test-"));
    cfg = makeCfg(dir);
    db = new Db(":memory:");
    app = createServerApp(db, cfg, queue);
    kicks = 0;
  });

  it("health is public, /v1 needs auth", async () => {
    expect((await request(app).get("/health")).body.ok).toBe(true);
    expect((await request(app).get("/v1/apps")).status).toBe(401);
    expect((await request(app).get("/v1/apps").set("Authorization", "Bearer wrong")).status).toBe(401);
    expect((await request(app).get("/v1/apps").set("X-API-Key", "admin-key")).status).toBe(200);
  });

  it("device tokens are scoped to their own apps", async () => {
    const a = (await request(app).post("/v1/auth/device").send({ deviceId: "phone-a" })).body.token;
    const b = (await request(app).post("/v1/auth/device").send({ deviceId: "phone-b" })).body.token;
    expect(a).toMatch(/^w2a_/);
    const created = await request(app).post("/v1/apps").set("Authorization", `Bearer ${a}`)
      .send({ name: "Mine", websiteUrl: "https://mine.example.org" });
    expect(created.status).toBe(201);
    expect(created.body.packageName).toBe("org.example.mine");
    expect(created.body.status).toBe("DRAFT");
    const id = created.body.id;
    expect((await request(app).get(`/v1/apps/${id}`).set("Authorization", `Bearer ${b}`)).status).toBe(404);
    expect((await request(app).get("/v1/apps").set("Authorization", `Bearer ${b}`)).body.items).toHaveLength(0);
    expect((await request(app).get("/v1/apps").set("Authorization", `Bearer ${a}`)).body.items).toHaveLength(1);
    // token is never stored in clear text
    const row = db.sql.prepare("SELECT token_hash FROM devices").all() as { token_hash: string }[];
    expect(row.every((r) => r.token_hash !== a && r.token_hash.length === 64)).toBe(true);
  });

  it("registration secret is enforced when configured", async () => {
    const app2 = createServerApp(new Db(":memory:"), makeCfg(cfg.dataDir, { registrationSecret: "s3cret" }), queue);
    expect((await request(app2).post("/v1/auth/device").send({ deviceId: "x" })).status).toBe(403);
    expect((await request(app2).post("/v1/auth/device").send({ deviceId: "x", registrationSecret: "s3cret" })).status).toBe(201);
  });

  it("validates input and returns field errors", async () => {
    const r = await request(app).post("/v1/apps").set("X-API-Key", "admin-key")
      .send({ name: "", websiteUrl: "ftp://x", themeColor: "blue" });
    expect(r.status).toBe(400);
    expect(r.body.error).toBe("validation_error");
    expect(Object.keys(r.body.details)).toEqual(expect.arrayContaining(["name", "websiteUrl", "themeColor"]));
  });

  it("accepts multipart with a PNG icon, rejects non-images and duplicates", async () => {
    const png = await sharp({ create: { width: 300, height: 200, channels: 4, background: "#ff0000" } }).png().toBuffer();
    const ok = await request(app).post("/v1/apps").set("X-API-Key", "admin-key")
      .field("name", "Icon App").field("websiteUrl", "https://icon.app").field("packageName", "com.icon.app")
      .field("pullToRefresh", "false").attach("icon", png, "icon.png");
    expect(ok.status).toBe(201);
    expect(ok.body.hasCustomIcon).toBe(true);
    expect(ok.body.pullToRefresh).toBe(false);
    const meta = await sharp(fs.readFileSync(path.join(cfg.dataDir, "apps", ok.body.id, "icon.png"))).metadata();
    expect([meta.width, meta.height]).toEqual([512, 512]);
    const icon = await request(app).get(`/v1/apps/${ok.body.id}/icon`).set("X-API-Key", "admin-key");
    expect(icon.headers["content-type"]).toContain("image/png");

    const bad = await request(app).post("/v1/apps").set("X-API-Key", "admin-key")
      .field("name", "Bad").field("websiteUrl", "https://bad.app").attach("icon", Buffer.from("<svg/>"), "x.png");
    expect(bad.status).toBe(400);
    const dup = await request(app).post("/v1/apps").set("X-API-Key", "admin-key")
      .send({ name: "Again", websiteUrl: "https://icon.app", packageName: "com.icon.app" });
    expect(dup.status).toBe(409);
  });

  it("queues one build per app and exposes status", async () => {
    const id = (await request(app).post("/v1/apps").set("X-API-Key", "admin-key")
      .send({ name: "B", websiteUrl: "https://b.app" })).body.id;
    const b1 = await request(app).post(`/v1/apps/${id}/build`).set("X-API-Key", "admin-key");
    expect(b1.status).toBe(202);
    expect(b1.body.status).toBe("QUEUED");
    expect(b1.body.queuePosition).toBe(1);
    expect(kicks).toBe(1);
    expect((await request(app).post(`/v1/apps/${id}/build`).set("X-API-Key", "admin-key")).status).toBe(409);
    const st = await request(app).get(`/v1/builds/${b1.body.id}`).set("X-API-Key", "admin-key");
    expect(st.body).toMatchObject({ status: "QUEUED", apkDownloadUrl: null, logTail: [] });
    expect((await request(app).get(`/v1/builds/${b1.body.id}/apk`).set("X-API-Key", "admin-key")).status).toBe(404);
    expect((await request(app).get(`/v1/apps/${id}/keystore`).set("X-API-Key", "admin-key")).status).toBe(404);
    expect((await request(app).patch(`/v1/apps/${id}`).set("X-API-Key", "admin-key").send({ loader: false })).status).toBe(409);
    expect((await request(app).delete(`/v1/apps/${id}`).set("X-API-Key", "admin-key")).status).toBe(409);
  });

  it("patch keeps packageName immutable", async () => {
    const created = (await request(app).post("/v1/apps").set("X-API-Key", "admin-key")
      .send({ name: "P", websiteUrl: "https://p.app", packageName: "com.p.app" })).body;
    expect((await request(app).patch(`/v1/apps/${created.id}`).set("X-API-Key", "admin-key").send({ packageName: "com.other" })).status).toBe(400);
    const ok = await request(app).patch(`/v1/apps/${created.id}`).set("X-API-Key", "admin-key")
      .send({ packageName: "com.p.app", versionCode: 2, versionName: "1.1.0" });
    expect(ok.status).toBe(200);
    expect(ok.body).toMatchObject({ versionCode: 2, versionName: "1.1.0" });
    expect((await request(app).delete(`/v1/apps/${created.id}`).set("X-API-Key", "admin-key")).status).toBe(204);
  });
});

describe("REST API v2 options", () => {
  let app: ReturnType<typeof createServerApp>;
  let cfg: ServerConfig;
  let db: Db;
  const K = "admin-key";
  const gs = (pkg: string) => Buffer.from(JSON.stringify({
    project_info: { project_id: "demo" }, client: [{ client_info: { android_client_info: { package_name: pkg } } }],
  }));
  beforeEach(() => {
    cfg = makeCfg(fs.mkdtempSync(path.join(os.tmpdir(), "w2a-v2-")));
    db = new Db(":memory:");
    app = createServerApp(db, cfg, queue);
  });

  it("creates with extras (JSON) and returns full extras with defaults", async () => {
    const r = await request(app).post("/v1/apps").set("X-API-Key", K).send({
      name: "Shop", websiteUrl: "https://shop.example.com", packageName: "com.example.shop",
      extras: { darkMode: "system", fabEnabled: true, fabAction: "call", fabValue: "+923001234567" },
    });
    expect(r.status).toBe(201);
    expect(r.body.extras.darkMode).toBe("system");
    expect(r.body.extras.fabValue).toBe("+923001234567");
    expect(r.body.extras.enableJavaScript).toBe(true);
    expect(r.body.hasSplashImage).toBe(false);
    expect(r.body.hasGoogleServices).toBe(false);
  });

  it("old clients without extras still work", async () => {
    const r = await request(app).post("/v1/apps").set("X-API-Key", K).send({ name: "Old", websiteUrl: "https://old.example.com" });
    expect(r.status).toBe(201);
    expect(r.body.extras.darkMode).toBe("off");
    const p = await request(app).patch(`/v1/apps/${r.body.id}`).set("X-API-Key", K).send({ loader: false });
    expect(p.status).toBe(200);
    expect(p.body.loader).toBe(false);
  });

  it("validates extras with prefixed field errors", async () => {
    const r = await request(app).post("/v1/apps").set("X-API-Key", K).send({
      name: "Shop", websiteUrl: "https://shop.example.com", extras: { adsEnabled: true },
    });
    expect(r.status).toBe(400);
    expect(r.body.details).toHaveProperty("extras.admobAppId");
    const bad = await request(app).post("/v1/apps").set("X-API-Key", K).field("name", "Shop")
      .field("websiteUrl", "https://shop.example.com").field("extras", "{nope");
    expect(bad.status).toBe(400);
  });

  it("patches extras by merging", async () => {
    const id = (await request(app).post("/v1/apps").set("X-API-Key", K).send({
      name: "Shop", websiteUrl: "https://shop.example.com", extras: { darkMode: "always", enableZoom: false },
    })).body.id;
    const p = await request(app).patch(`/v1/apps/${id}`).set("X-API-Key", K).send({ extras: { customCss: "body{}" } });
    expect(p.status).toBe(200);
    expect(p.body.extras).toMatchObject({ darkMode: "always", enableZoom: false, customCss: "body{}" });
    const u = await request(app).patch(`/v1/apps/${id}`).set("X-API-Key", K).send({ extras: { unknownThing: 1 } });
    expect(u.status).toBe(400);
  });

  it("multipart: splash image and google-services.json, Firebase needs the file", async () => {
    const noFile = await request(app).post("/v1/apps").set("X-API-Key", K).field("name", "Shop")
      .field("websiteUrl", "https://shop.example.com").field("packageName", "com.example.shop")
      .field("extras", JSON.stringify({ pushEnabled: true }));
    expect(noFile.status).toBe(400);
    expect(noFile.body.details).toHaveProperty("googleServicesJson");

    const wrong = await request(app).post("/v1/apps").set("X-API-Key", K).field("name", "Shop")
      .field("websiteUrl", "https://shop.example.com").field("packageName", "com.example.shop")
      .attach("googleServicesJson", gs("com.other.app"), "google-services.json");
    expect(wrong.status).toBe(400);

    const splash = await sharp({ create: { width: 2000, height: 3000, channels: 3, background: "#00ff00" } }).jpeg().toBuffer();
    const ok = await request(app).post("/v1/apps").set("X-API-Key", K).field("name", "Shop")
      .field("websiteUrl", "https://shop.example.com").field("packageName", "com.example.shop")
      .field("extras", JSON.stringify({ pushEnabled: true, pushTopic: "news" }))
      .attach("googleServicesJson", gs("com.example.shop"), "google-services.json")
      .attach("splashImage", splash, "splash.jpg");
    expect(ok.status).toBe(201);
    expect(ok.body.hasGoogleServices).toBe(true);
    expect(ok.body.hasSplashImage).toBe(true);
    const meta = await sharp(fs.readFileSync(path.join(cfg.dataDir, "apps", ok.body.id, "splash.png"))).metadata();
    expect(meta.format).toBe("png");
    expect(meta.width).toBeLessThanOrEqual(1080);
    expect(meta.height).toBeLessThanOrEqual(1920);
    expect((await request(app).get(`/v1/apps/${ok.body.id}/splash-image`).set("X-API-Key", K)).status).toBe(200);

    // can't remove Firebase config while push is on
    expect((await request(app).delete(`/v1/apps/${ok.body.id}/google-services`).set("X-API-Key", K)).status).toBe(409);
    await request(app).patch(`/v1/apps/${ok.body.id}`).set("X-API-Key", K).send({ extras: { pushEnabled: false } });
    const rm = await request(app).delete(`/v1/apps/${ok.body.id}/google-services`).set("X-API-Key", K);
    expect(rm.body.hasGoogleServices).toBe(false);
    const rs = await request(app).delete(`/v1/apps/${ok.body.id}/splash-image`).set("X-API-Key", K);
    expect(rs.body.hasSplashImage).toBe(false);
  });

  it("duplicates an app with a fresh package and no Firebase", async () => {
    const src = (await request(app).post("/v1/apps").set("X-API-Key", K).send({
      name: "Shop", websiteUrl: "https://shop.example.com", packageName: "com.example.shop", extras: { darkMode: "always" },
    })).body;
    const d1 = await request(app).post(`/v1/apps/${src.id}/duplicate`).set("X-API-Key", K).send({});
    expect(d1.status).toBe(201);
    expect(d1.body.packageName).toBe("com.example.shop.copy");
    expect(d1.body.name).toBe("Shop copy");
    expect(d1.body.extras.darkMode).toBe("always");
    const d2 = await request(app).post(`/v1/apps/${src.id}/duplicate`).set("X-API-Key", K).send({ name: "Shop 2" });
    expect(d2.body.packageName).toBe("com.example.shop.copy2");
    const clash = await request(app).post(`/v1/apps/${src.id}/duplicate`).set("X-API-Key", K).send({ packageName: "com.example.shop" });
    expect(clash.status).toBe(409);
  });

  it("search, meta, templates and profile", async () => {
    await request(app).post("/v1/apps").set("X-API-Key", K).send({ name: "Alpha", websiteUrl: "https://alpha.example.com" });
    await request(app).post("/v1/apps").set("X-API-Key", K).send({ name: "Beta", websiteUrl: "https://beta.example.com" });
    const s = await request(app).get("/v1/apps?q=alp").set("X-API-Key", K);
    expect(s.body.items.map((a: { name: string }) => a.name)).toEqual(["Alpha"]);
    expect(s.body.total).toBe(2);

    const meta = await request(app).get("/v1/meta").set("X-API-Key", K);
    expect(meta.body.iconKeys).toContain("home");
    expect(meta.body.defaults.darkMode).toBe("off");
    const t = await request(app).get("/v1/templates").set("X-API-Key", K);
    expect(t.body.items.length).toBeGreaterThanOrEqual(8);

    const tok = (await request(app).post("/v1/auth/device").send({ deviceId: "me-phone" })).body.token;
    const me = await request(app).patch("/v1/auth/me").set("Authorization", `Bearer ${tok}`).send({ displayName: "Saleem" });
    expect(me.status).toBe(200);
    expect(me.body.displayName).toBe("Saleem");
    expect(me.body.appCount).toBe(0);
    expect((await request(app).get("/v1/auth/me").set("Authorization", `Bearer ${tok}`)).body.displayName).toBe("Saleem");
    expect((await request(app).patch("/v1/auth/me").set("Authorization", `Bearer ${tok}`).send({ displayName: "x".repeat(41) })).status).toBe(400);
  });

  it("site-info rejects bad and loopback URLs", async () => {
    expect((await request(app).get("/v1/site-info?url=nope").set("X-API-Key", K)).status).toBe(400);
    const r = await request(app).get("/v1/site-info?url=" + encodeURIComponent("http://127.0.0.1:1/")).set("X-API-Key", K);
    expect(r.status).toBe(200);
    expect(r.body.reachable).toBe(false);
  });

  it("build JSON reports progress and stage", async () => {
    const id = (await request(app).post("/v1/apps").set("X-API-Key", K).send({ name: "Prog", websiteUrl: "https://p.example.com" })).body.id;
    const b = await request(app).post(`/v1/apps/${id}/build`).set("X-API-Key", K);
    expect(b.body.stage).toBe("queued");
    expect(b.body.progress).toBe(0);
  });
});
