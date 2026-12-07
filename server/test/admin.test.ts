import { beforeEach, describe, expect, it } from "vitest";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import request from "supertest";
import type { Request } from "express";
import { createServerApp } from "../src/api.js";
import { accessMode, isPrivateLan } from "../src/admin.js";
import { Db } from "../src/db.js";
import type { ServerConfig } from "../src/config.js";

function makeCfg(dir: string): ServerConfig {
  return {
    host: "127.0.0.1", port: 0, dataDir: dir, templateDir: dir, publicBaseUrl: "", adminApiKey: "admin-key",
    registrationSecret: "", workers: 1, buildTimeoutMs: 60_000, androidHome: "", javaHome: "", gradleUserHome: "",
    gradleDaemon: false, gradleExtraArgs: [], tlsCert: "", tlsKey: "", maxIconBytes: 2 * 1024 * 1024,
    defaultPackagePrefix: "app.webtoapp",
  };
}

const fakeReq = (ip: string, headers: Record<string, string> = {}, query: Record<string, string> = {}) =>
  ({ socket: { remoteAddress: ip }, header: (n: string) => headers[n.toLowerCase()], query }) as unknown as Request;

describe("dashboard", () => {
  let app: ReturnType<typeof createServerApp>;
  let db: Db;
  let cfg: ServerConfig;
  beforeEach(() => {
    const dir = fs.mkdtempSync(path.join(os.tmpdir(), "w2a-dash-"));
    cfg = makeCfg(dir);
    db = new Db(":memory:");
    app = createServerApp(db, cfg, { kick: () => {}, active: 0 });
  });

  it("serves the UI and redirects /admin", async () => {
    const r = await request(app).get("/dashboard");
    expect(r.status).toBe(200);
    expect(r.headers["content-type"]).toMatch(/html/);
    expect(r.text).toContain("WebToApp");
    const a = await request(app).get("/admin");
    expect(a.status).toBe(302);
    expect(a.headers.location).toBe("/dashboard");
  });

  it("access rules: localhost/LAN open, remote needs the admin key", () => {
    expect(accessMode(fakeReq("127.0.0.1"), cfg)).toBe("local");
    expect(accessMode(fakeReq("::ffff:127.0.0.1"), cfg)).toBe("local");
    expect(accessMode(fakeReq("::1"), cfg)).toBe("local");
    expect(accessMode(fakeReq("192.168.1.20"), cfg)).toBe("lan");
    expect(accessMode(fakeReq("8.8.8.8"), cfg)).toBeNull();
    expect(accessMode(fakeReq("8.8.8.8", { "x-api-key": "wrong" }), cfg)).toBeNull();
    expect(accessMode(fakeReq("8.8.8.8", { "x-api-key": "admin-key" }), cfg)).toBe("key");
    expect(accessMode(fakeReq("8.8.8.8", { authorization: "Bearer admin-key" }), cfg)).toBe("key");
    expect(accessMode(fakeReq("8.8.8.8", {}, { key: "admin-key" }), cfg)).toBe("key");
    // X-Forwarded-For must not grant access
    expect(accessMode(fakeReq("8.8.8.8", { "x-forwarded-for": "127.0.0.1" }), cfg)).toBeNull();
    expect(isPrivateLan("172.16.0.1")).toBe(true);
    expect(isPrivateLan("172.32.0.1")).toBe(false);
  });

  it("reports real counts, apps, builds, activity and logs", async () => {
    const token = (await request(app).post("/v1/auth/device").send({ deviceId: "phone-a", label: "Pixel" })).body.token;
    const created = await request(app).post("/v1/apps").set("Authorization", `Bearer ${token}`)
      .send({ name: "Shop <b>", websiteUrl: "https://shop.example.org" });
    expect(created.status).toBe(201);
    const appId = created.body.id as string;
    const now = Date.now();
    const iso = (ms: number) => new Date(now - ms).toISOString();
    const base = { app_id: appId, owner_id: db.appById(appId)!.owner_id, version_name: "1.0.0", version_code: 1, apk_path: null, aab_path: null, apk_size: null, aab_size: null };
    db.insertBuild({ ...base, id: "bld_ok", status: "SUCCESS", error_message: null, created_at: iso(300_000), started_at: iso(290_000), finished_at: iso(230_000) });
    db.insertBuild({ ...base, id: "bld_bad", status: "FAILED", error_message: "Gradle exited with code 1", created_at: iso(200_000), started_at: iso(190_000), finished_at: iso(180_000) });
    db.insertBuild({ ...base, id: "bld_run", status: "IN_PROGRESS", error_message: null, created_at: iso(10_000), started_at: iso(5_000), finished_at: null });
    fs.mkdirSync(path.join(cfg.dataDir, "builds", "bld_bad"), { recursive: true });
    fs.writeFileSync(path.join(cfg.dataDir, "builds", "bld_bad", "build.log"), "[1/5] Preparing\nBUILD FAILED: boom\n");

    const o = (await request(app).get("/admin/api/overview")).body;
    expect(o.stats).toMatchObject({ apps: 1, devices: 1, builds: 3, success: 1, failed: 1, building: 1, queued: 0, successRate: 50, avgBuildSec: 60 });
    expect(o.active).toHaveLength(1);
    expect(o.active[0].id).toBe("bld_run");
    expect(o.system.version).toBe("2.0.0");

    const apps = (await request(app).get("/admin/api/apps")).body.items;
    expect(apps).toHaveLength(1);
    expect(apps[0]).toMatchObject({ name: "Shop <b>", status: "IN_PROGRESS", buildCount: 3, successCount: 1, failedCount: 1, owner: "Pixel" });

    const detail = (await request(app).get(`/admin/api/apps/${appId}`)).body;
    expect(detail.builds.map((b: { id: string }) => b.id)).toEqual(["bld_run", "bld_bad", "bld_ok"]);

    const b = (await request(app).get("/admin/api/builds/bld_bad")).body;
    expect(b).toMatchObject({ status: "FAILED", stage: "failed", durationSec: 10, errorMessage: "Gradle exited with code 1" });
    expect(b.logTail).toEqual(["[1/5] Preparing", "BUILD FAILED: boom"]);
    expect((await request(app).get("/admin/api/builds/bld_bad/log")).text).toContain("BUILD FAILED");
    expect((await request(app).get("/admin/api/builds/bld_ok/apk")).status).toBe(404);

    const kinds = (await request(app).get("/admin/api/activity")).body.items.map((e: { kind: string }) => e.kind);
    expect(kinds).toEqual(expect.arrayContaining(["build_success", "build_failed", "build_started", "app_created", "device_registered", "server_started"]));
    expect((await request(app).get("/admin/api/builds")).body.items).toHaveLength(3);
    const devs = (await request(app).get("/admin/api/devices")).body.items;
    expect(devs[0]).toMatchObject({ label: "Pixel", apps: 1, builds: 3 });
    expect((await request(app).get("/admin/api/apps/nope")).status).toBe(404);
    expect((await request(app).get("/admin/api/nope")).status).toBe(404);
  });
});
