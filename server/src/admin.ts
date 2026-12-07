import crypto from "node:crypto";
import { execFile } from "node:child_process";
import express, { type NextFunction, type Request, type Response } from "express";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { fileURLToPath } from "node:url";
import type { ServerConfig } from "./config.js";
import type { AppRow, BuildRow, Db, DeviceRow } from "./db.js";
import { estimateProgress, iconPath, logPath, tailLog } from "./builder.js";
import { javaBin, latestBuildTools } from "./tools.js";

/**
 * Read-only operations dashboard.
 *   GET /dashboard            -> single-page UI (public/dashboard.html)
 *   GET /admin/api/...        -> JSON used by the UI
 * Access: requests from this machine or the private LAN are let in without a key
 * (set DASHBOARD_LAN_OPEN=false to allow only localhost). Everyone else needs ADMIN_API_KEY
 * (Bearer / X-API-Key). Nothing here changes data.
 */

const here = path.dirname(fileURLToPath(import.meta.url));
const DASHBOARD_HTML = path.resolve(here, "..", "public", "dashboard.html");
const STARTED_AT = new Date();

interface QueueInfo {
  readonly active: number;
}

function clientIp(req: Request): string {
  // Use the socket address, not X-Forwarded-For (trust proxy is on, headers can be spoofed).
  return (req.socket.remoteAddress ?? "").replace(/^::ffff:/, "");
}

function isLoopback(ip: string): boolean {
  return ip === "::1" || ip.startsWith("127.");
}

export function isPrivateLan(ip: string): boolean {
  if (/^10\./.test(ip) || /^192\.168\./.test(ip)) return true;
  const m = ip.match(/^172\.(\d+)\./);
  if (m && Number(m[1]) >= 16 && Number(m[1]) <= 31) return true;
  if (/^169\.254\./.test(ip)) return true;
  return /^(fe80|fc|fd)/i.test(ip);
}

function safeEqual(a: string, b: string): boolean {
  const ab = Buffer.from(a);
  const bb = Buffer.from(b);
  return ab.length === bb.length && crypto.timingSafeEqual(ab, bb);
}

function providedKey(req: Request): string {
  const m = (req.header("authorization") ?? "").match(/^Bearer\s+(.+)$/i);
  if (m) return m[1].trim();
  return (req.header("x-api-key") ?? String(req.query.key ?? "")).trim();
}

export function accessMode(req: Request, cfg: ServerConfig): "local" | "lan" | "key" | null {
  const ip = clientIp(req);
  if (isLoopback(ip)) return "local";
  const lanOpen = (process.env.DASHBOARD_LAN_OPEN ?? "true") !== "false";
  if (lanOpen && isPrivateLan(ip)) return "lan";
  const key = providedKey(req);
  if (cfg.adminApiKey && key && safeEqual(key, cfg.adminApiKey)) return "key";
  return null;
}

let javaVersionCache: { at: number; value: string | null } | null = null;
function javaVersion(cfg: ServerConfig): Promise<string | null> {
  if (javaVersionCache && Date.now() - javaVersionCache.at < 10 * 60_000) return Promise.resolve(javaVersionCache.value);
  return new Promise((resolve) => {
    execFile(javaBin(cfg.javaHome, "java"), ["-version"], { timeout: 8000 }, (err, stdout, stderr) => {
      const out = `${stderr}\n${stdout}`;
      const m = out.match(/version "([^"]+)"/) ?? out.match(/openjdk (\S+)/i);
      const value = err && !m ? null : m ? m[1] : out.trim().split("\n")[0] || null;
      javaVersionCache = { at: Date.now(), value };
      resolve(value);
    });
  });
}

function fileSize(f: string): number {
  try {
    return fs.statSync(f).size;
  } catch {
    return 0;
  }
}

function durationSec(b: BuildRow): number | null {
  if (!b.started_at) return null;
  const end = b.finished_at ? Date.parse(b.finished_at) : Date.now();
  return Math.max(0, Math.round((end - Date.parse(b.started_at)) / 1000));
}

export function adminRouter(db: Db, cfg: ServerConfig, queue: QueueInfo, version = "") {
  const r = express.Router();
  const sql = db.sql;

  const all = <T>(q: string, ...p: (string | number | null)[]) => sql.prepare(q).all(...p) as unknown as T[];
  const one = <T>(q: string, ...p: (string | number | null)[]) => sql.prepare(q).get(...p) as unknown as T;

  const deviceName = (ownerId: string, devices?: Map<string, DeviceRow>): string => {
    if (ownerId === "admin") return "Admin key";
    const d = devices?.get(ownerId) ?? db.deviceById(ownerId);
    if (!d) return ownerId;
    return d.display_name || d.label || d.device_id.slice(0, 12);
  };
  const deviceMap = () => new Map(all<DeviceRow>("SELECT * FROM devices").map((d) => [d.id, d]));

  const buildOut = (b: BuildRow & { app_name?: string; package_name?: string }) => {
    const p = estimateProgress(b.status, logPath(cfg, b.id));
    return {
      id: b.id,
      appId: b.app_id,
      appName: b.app_name ?? null,
      packageName: b.package_name ?? null,
      ownerId: b.owner_id,
      status: b.status,
      stage: p.stage,
      progress: p.percent,
      versionName: b.version_name,
      versionCode: b.version_code,
      errorMessage: b.error_message,
      apkSize: b.apk_size,
      aabSize: b.aab_size,
      hasApk: b.status === "SUCCESS" && !!b.apk_path && fs.existsSync(b.apk_path),
      hasAab: b.status === "SUCCESS" && !!b.aab_path && fs.existsSync(b.aab_path),
      createdAt: b.created_at,
      startedAt: b.started_at,
      finishedAt: b.finished_at,
      durationSec: durationSec(b),
      queuePosition: db.queuePosition(b.id),
    };
  };

  const appOut = (a: AppRow, devices: Map<string, DeviceRow>) => {
    const latest = db.latestBuild(a.id);
    const counts = one<{ n: number; ok: number; bad: number }>(
      "SELECT COUNT(*) n, SUM(status='SUCCESS') ok, SUM(status='FAILED') bad FROM builds WHERE app_id = ?",
      a.id,
    );
    let extras: unknown = {};
    try {
      extras = JSON.parse(a.extras_json || "{}");
    } catch {
      /* ignore */
    }
    return {
      id: a.id,
      name: a.name,
      packageName: a.package_name,
      websiteUrl: a.website_url,
      ownerId: a.owner_id,
      owner: deviceName(a.owner_id, devices),
      themeColor: a.theme_color,
      splashColor: a.splash_color,
      orientation: a.orientation,
      versionName: a.version_name,
      versionCode: a.version_code,
      hasIcon: !!a.has_icon && fs.existsSync(iconPath(cfg, a.id)),
      hasSplash: !!a.has_splash,
      hasGoogleServices: !!a.has_google_services,
      hasKeystore: !!a.keystore_password,
      features: {
        pullToRefresh: !!a.pull_to_refresh,
        loader: !!a.loader,
        fullScreen: !!a.full_screen_mode,
        navigationButtons: !!a.navigation_buttons,
        externalLinksInBrowser: !!a.external_links_in_browser,
        notifications: !!a.notifications_enabled,
      },
      extras,
      status: latest ? latest.status : "DRAFT",
      latestBuild: latest ? buildOut(latest) : null,
      buildCount: Number(counts.n || 0),
      successCount: Number(counts.ok || 0),
      failedCount: Number(counts.bad || 0),
      createdAt: a.created_at,
      updatedAt: a.updated_at,
    };
  };

  // ---- UI ----
  r.get(["/admin", "/admin/"], (_req, res) => res.redirect(302, "/dashboard"));
  r.get(["/dashboard", "/dashboard/"], (_req, res) => {
    res.setHeader("Cache-Control", "no-store");
    res.type("html").sendFile(DASHBOARD_HTML);
  });

  // ---- API ----
  const api = express.Router();
  api.use((req: Request, res: Response, next: NextFunction) => {
    const mode = accessMode(req, cfg);
    if (!mode) {
      res.status(401).json({ error: "unauthorized", message: "Dashboard needs the ADMIN_API_KEY from server/.env", keyConfigured: !!cfg.adminApiKey });
      return;
    }
    res.setHeader("Cache-Control", "no-store");
    res.setHeader("X-Dashboard-Access", mode);
    next();
  });

  api.get("/overview", async (_req, res) => {
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const since = today.toISOString();
    const s = one<Record<string, number>>(
      `SELECT COUNT(*) total,
        SUM(status='SUCCESS') success, SUM(status='FAILED') failed,
        SUM(status='QUEUED') queued, SUM(status='IN_PROGRESS') building,
        SUM(created_at >= ?) today,
        AVG(CASE WHEN status='SUCCESS' AND started_at IS NOT NULL AND finished_at IS NOT NULL
             THEN (julianday(finished_at) - julianday(started_at)) * 86400 END) avgSec,
        SUM(COALESCE(apk_size,0)) apkBytes, SUM(COALESCE(aab_size,0)) aabBytes
       FROM builds`,
      since,
    );
    const appsTotal = Number(one<{ n: number }>("SELECT COUNT(*) n FROM apps").n);
    const appsToday = Number(one<{ n: number }>("SELECT COUNT(*) n FROM apps WHERE created_at >= ?", since).n);
    const devicesTotal = Number(one<{ n: number }>("SELECT COUNT(*) n FROM devices").n);
    const activeDay = new Date(Date.now() - 24 * 3600_000).toISOString();
    const activeOwners = Number(
      one<{ n: number }>(
        `SELECT COUNT(DISTINCT owner_id) n FROM (
           SELECT owner_id FROM apps WHERE updated_at >= ?1
           UNION SELECT owner_id FROM builds WHERE created_at >= ?1
           UNION SELECT id AS owner_id FROM devices WHERE created_at >= ?1)`,
        activeDay,
      ).n,
    );

    const finished = Number(s.success || 0) + Number(s.failed || 0);
    const active = all<BuildRow & { app_name: string; package_name: string }>(
      `SELECT b.*, a.name app_name, a.package_name FROM builds b LEFT JOIN apps a ON a.id = b.app_id
       WHERE b.status IN ('IN_PROGRESS','QUEUED') ORDER BY b.status = 'IN_PROGRESS' DESC, b.created_at ASC`,
    ).map((b) => ({ ...buildOut(b), logTail: b.status === "IN_PROGRESS" ? tailLog(logPath(cfg, b.id), 6) : [] }));

    const daily = all<{ day: string; total: number; success: number; failed: number }>(
      `SELECT substr(created_at,1,10) day, COUNT(*) total, SUM(status='SUCCESS') success, SUM(status='FAILED') failed
       FROM builds WHERE created_at >= ? GROUP BY day ORDER BY day`,
      new Date(Date.now() - 13 * 86400_000).toISOString().slice(0, 10),
    );

    // System
    const sdkOk = !!cfg.androidHome && fs.existsSync(cfg.androidHome);
    const bt = sdkOk ? latestBuildTools(cfg.androidHome) : null;
    let platforms: string[] = [];
    try {
      if (sdkOk) platforms = fs.readdirSync(path.join(cfg.androidHome, "platforms")).sort((a, b) => a.localeCompare(b, undefined, { numeric: true }));
    } catch {
      /* none */
    }
    let disk: { freeBytes: number; totalBytes: number } | null = null;
    try {
      const st = fs.statfsSync(cfg.dataDir);
      disk = { freeBytes: st.bavail * st.bsize, totalBytes: st.blocks * st.bsize };
    } catch {
      /* unsupported */
    }
    const jv = await javaVersion(cfg);
    const lan = Object.values(os.networkInterfaces())
      .flat()
      .filter((i) => i && i.family === "IPv4" && !i.internal)
      .map((i) => i!.address);

    res.json({
      generatedAt: new Date().toISOString(),
      access: res.getHeader("X-Dashboard-Access"),
      stats: {
        apps: appsTotal,
        appsToday,
        devices: devicesTotal,
        activeOwners24h: activeOwners,
        builds: Number(s.total || 0),
        buildsToday: Number(s.today || 0),
        success: Number(s.success || 0),
        failed: Number(s.failed || 0),
        queued: Number(s.queued || 0),
        building: Number(s.building || 0),
        successRate: finished ? Math.round((Number(s.success || 0) / finished) * 1000) / 10 : null,
        avgBuildSec: s.avgSec ? Math.round(Number(s.avgSec)) : null,
        apkBytes: Number(s.apkBytes || 0),
        aabBytes: Number(s.aabBytes || 0),
      },
      active,
      daily,
      system: {
        version: version || null,
        startedAt: STARTED_AT.toISOString(),
        uptimeSec: Math.round(process.uptime()),
        node: process.version,
        pid: process.pid,
        platform: `${os.type()} ${os.release()} (${process.arch})`,
        hostname: os.hostname(),
        cpus: os.cpus().length,
        loadAvg: os.loadavg().map((n) => Math.round(n * 100) / 100),
        memory: { rssBytes: process.memoryUsage().rss, freeBytes: os.freemem(), totalBytes: os.totalmem() },
        disk,
        lanAddresses: lan,
        port: cfg.port,
        workers: cfg.workers,
        activeWorkers: queue.active,
        buildTimeoutMin: Math.round(cfg.buildTimeoutMs / 60_000),
        dataDir: cfg.dataDir,
        dbBytes: fileSize(path.join(cfg.dataDir, "webtoapp.db")) + fileSize(path.join(cfg.dataDir, "webtoapp.db-wal")),
        schemaVersion: db.schemaVersion(),
        androidHome: cfg.androidHome || null,
        androidSdkOk: sdkOk,
        buildTools: bt ? path.basename(bt) : null,
        platforms,
        javaHome: cfg.javaHome || null,
        javaOk: !!jv,
        javaVersion: jv,
        keytoolOk: fs.existsSync(javaBin(cfg.javaHome, "keytool")) || !cfg.javaHome,
        templateDir: cfg.templateDir,
        templateOk: fs.existsSync(path.join(cfg.templateDir, "app", "build.gradle.kts")),
        adminKeyConfigured: !!cfg.adminApiKey,
        registrationOpen: !cfg.registrationSecret,
        gradleDaemon: cfg.gradleDaemon,
        tls: !!(cfg.tlsCert && cfg.tlsKey),
      },
    });
  });

  /** Event feed derived from row timestamps (apps, builds, devices). */
  api.get("/activity", (req, res) => {
    const limit = Math.min(300, Math.max(1, Number(req.query.limit) || 60));
    const devices = deviceMap();
    type Ev = { at: string; kind: string; level: "info" | "ok" | "warn" | "error"; text: string; appId?: string; buildId?: string };
    const ev: Ev[] = [];
    const builds = all<BuildRow & { app_name: string }>(
      `SELECT b.*, a.name app_name FROM builds b LEFT JOIN apps a ON a.id = b.app_id ORDER BY b.created_at DESC LIMIT ?`,
      limit,
    );
    for (const b of builds) {
      const name = b.app_name ?? b.app_id;
      ev.push({ at: b.created_at, kind: "build_queued", level: "info", text: `Build queued for ${name} v${b.version_name} by ${deviceName(b.owner_id, devices)}`, appId: b.app_id, buildId: b.id });
      if (b.started_at) ev.push({ at: b.started_at, kind: "build_started", level: "info", text: `Build started: ${name}`, appId: b.app_id, buildId: b.id });
      if (b.finished_at) {
        const d = durationSec(b);
        if (b.status === "SUCCESS") ev.push({ at: b.finished_at, kind: "build_success", level: "ok", text: `Build succeeded: ${name}${d !== null ? ` in ${d}s` : ""}`, appId: b.app_id, buildId: b.id });
        else ev.push({ at: b.finished_at, kind: "build_failed", level: "error", text: `Build failed: ${name}${b.error_message ? ` (${b.error_message.slice(0, 140)})` : ""}`, appId: b.app_id, buildId: b.id });
      }
    }
    for (const a of all<AppRow>("SELECT * FROM apps ORDER BY created_at DESC LIMIT ?", limit)) {
      ev.push({ at: a.created_at, kind: "app_created", level: "info", text: `App created: ${a.name} (${a.package_name}) by ${deviceName(a.owner_id, devices)}`, appId: a.id });
      if (a.updated_at && a.updated_at !== a.created_at) ev.push({ at: a.updated_at, kind: "app_updated", level: "info", text: `App edited: ${a.name}`, appId: a.id });
    }
    for (const d of all<DeviceRow>("SELECT * FROM devices ORDER BY created_at DESC LIMIT ?", limit)) {
      ev.push({ at: d.created_at, kind: "device_registered", level: "info", text: `Device registered: ${d.display_name || d.label || d.device_id.slice(0, 12)}` });
    }
    ev.push({ at: STARTED_AT.toISOString(), kind: "server_started", level: "warn", text: `Server started (pid ${process.pid})` });
    ev.sort((x, y) => (x.at < y.at ? 1 : x.at > y.at ? -1 : 0));
    res.json({ items: ev.slice(0, limit) });
  });

  api.get("/apps", (_req, res) => {
    const devices = deviceMap();
    res.json({ items: all<AppRow>("SELECT * FROM apps ORDER BY updated_at DESC").map((a) => appOut(a, devices)) });
  });

  api.get("/apps/:id", (req, res) => {
    const a = db.appById(String(req.params.id));
    if (!a) {
      res.status(404).json({ error: "not_found", message: "App not found" });
      return;
    }
    res.json({ ...appOut(a, deviceMap()), builds: db.buildsForApp(a.id, 100, 0).map((b) => buildOut(b)) });
  });

  api.get("/apps/:id/icon", (req, res) => {
    const f = iconPath(cfg, String(req.params.id));
    if (!fs.existsSync(f)) {
      res.status(404).end();
      return;
    }
    res.type("png").sendFile(f);
  });

  api.get("/builds", (req, res) => {
    const limit = Math.min(1000, Math.max(1, Number(req.query.limit) || 300));
    const rows = all<BuildRow & { app_name: string; package_name: string }>(
      `SELECT b.*, a.name app_name, a.package_name FROM builds b LEFT JOIN apps a ON a.id = b.app_id ORDER BY b.created_at DESC LIMIT ?`,
      limit,
    );
    const devices = deviceMap();
    res.json({ items: rows.map((b) => ({ ...buildOut(b), owner: deviceName(b.owner_id, devices) })) });
  });

  api.get("/builds/:id", (req, res) => {
    const b = db.buildById(String(req.params.id));
    if (!b) {
      res.status(404).json({ error: "not_found", message: "Build not found" });
      return;
    }
    const a = db.appById(b.app_id);
    const tail = Math.min(3000, Math.max(0, Number(req.query.tail ?? 400) || 0));
    const f = logPath(cfg, b.id);
    res.json({ ...buildOut({ ...b, app_name: a?.name, package_name: a?.package_name }), logBytes: fileSize(f), logTail: tailLog(f, tail) });
  });

  api.get("/builds/:id/log", (req, res) => {
    const b = db.buildById(String(req.params.id));
    const f = b ? logPath(cfg, b.id) : "";
    if (!b || !fs.existsSync(f)) {
      res.type("text/plain").send("");
      return;
    }
    res.type("text/plain").sendFile(f);
  });

  const artifact = (kind: "apk" | "aab") => (req: Request, res: Response) => {
    const b = db.buildById(String(req.params.id));
    const file = b ? (kind === "apk" ? b.apk_path : b.aab_path) : null;
    if (!b || b.status !== "SUCCESS" || !file || !fs.existsSync(file)) {
      res.status(404).json({ error: "not_ready", message: `${kind.toUpperCase()} is not available for this build` });
      return;
    }
    res.setHeader("Content-Type", kind === "apk" ? "application/vnd.android.package-archive" : "application/octet-stream");
    res.download(file, path.basename(file));
  };
  api.get("/builds/:id/apk", artifact("apk"));
  api.get("/builds/:id/aab", artifact("aab"));

  api.get("/devices", (_req, res) => {
    const items = all<DeviceRow & { apps: number; builds: number; last_at: string | null }>(
      `SELECT d.*,
         (SELECT COUNT(*) FROM apps a WHERE a.owner_id = d.id) apps,
         (SELECT COUNT(*) FROM builds b WHERE b.owner_id = d.id) builds,
         MAX(d.created_at,
             COALESCE((SELECT MAX(updated_at) FROM apps a WHERE a.owner_id = d.id), ''),
             COALESCE((SELECT MAX(created_at) FROM builds b WHERE b.owner_id = d.id), '')) last_at
       FROM devices d ORDER BY last_at DESC`,
    ).map((d) => ({
      id: d.id,
      deviceId: d.device_id,
      label: d.label,
      displayName: d.display_name,
      apps: Number(d.apps),
      builds: Number(d.builds),
      createdAt: d.created_at,
      lastActiveAt: d.last_at,
    }));
    res.json({ items });
  });

  /** Tail of the server's stdout log if it is written into DATA_DIR/server.log (or SERVER_LOG_FILE). */
  api.get("/server-log", (req, res) => {
    const f = process.env.SERVER_LOG_FILE || path.join(cfg.dataDir, "server.log");
    const lines = Math.min(2000, Math.max(1, Number(req.query.lines) || 300));
    res.json({ file: f, exists: fs.existsSync(f), lines: tailLog(f, lines) });
  });

  api.use((_req, res) => res.status(404).json({ error: "not_found", message: "No such dashboard endpoint" }));

  r.use("/admin/api", api);
  return r;
}
