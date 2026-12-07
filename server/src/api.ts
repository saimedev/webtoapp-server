import express, { type NextFunction, type Request, type Response } from "express";
import multer from "multer";
import fs from "node:fs";
import path from "node:path";
import archiver from "archiver";
import type { ServerConfig } from "./config.js";
import type { AppRow, BuildRow, Db } from "./db.js";
import { authMiddleware, newId, newToken, registrationAllowed, sha256 } from "./auth.js";
import { adminRouter } from "./admin.js";
import { appDir, buildDir, estimateProgress, fileSlug, googleServicesPath, iconPath, keystorePath, logPath, splashPath, tailLog } from "./builder.js";
import { normaliseIcon } from "./icons.js";
import sharp from "sharp";
import { CATEGORIES, FAB_ACTIONS, ICON_KEYS, checkGoogleServices, extrasPatchSchema, extrasSchema, readExtras, type Extras } from "./extras.js";
import { siteIcon, siteInfo } from "./siteinfo.js";
import { TEMPLATES } from "./templates.js";
import {
  createAppSchema,
  isValidPackageName,
  isValidWebsiteUrl,
  sniffImageType,
  suggestPackageName,
  updateAppSchema,
  validate,
} from "./validation.js";

export const VERSION = "2.0.0";

interface Kicker {
  kick(): void;
  readonly active: number;
}

function baseUrl(cfg: ServerConfig, req: Request): string {
  return cfg.publicBaseUrl.replace(/\/+$/, "") || `${req.protocol}://${req.get("host")}`;
}

function appJson(app: AppRow, db: Db, base: string) {
  const latest = db.latestBuild(app.id);
  return {
    id: app.id,
    name: app.name,
    websiteUrl: app.website_url,
    packageName: app.package_name,
    themeColor: app.theme_color,
    splashColor: app.splash_color,
    orientation: app.orientation,
    versionName: app.version_name,
    versionCode: app.version_code,
    pullToRefresh: !!app.pull_to_refresh,
    loader: !!app.loader,
    fullScreenMode: !!app.full_screen_mode,
    navigationButtons: !!app.navigation_buttons,
    externalLinksInBrowser: !!app.external_links_in_browser,
    notificationsEnabled: !!app.notifications_enabled,
    iconUrl: `${base}/v1/apps/${app.id}/icon`,
    hasCustomIcon: !!app.has_icon,
    hasSplashImage: !!app.has_splash,
    splashImageUrl: app.has_splash ? `${base}/v1/apps/${app.id}/splash-image` : null,
    hasGoogleServices: !!app.has_google_services,
    extras: readExtras(app.extras_json),
    hasKeystore: !!app.keystore_password,
    keystoreUrl: app.keystore_password ? `${base}/v1/apps/${app.id}/keystore` : null,
    status: latest ? latest.status : "DRAFT",
    latestBuild: latest ? buildJson(latest, db, base) : null,
    createdAt: app.created_at,
    updatedAt: app.updated_at,
  };
}

function buildJson(b: BuildRow, db: Db, base: string, logTail?: string[]) {
  const ok = b.status === "SUCCESS";
  return {
    id: b.id,
    appId: b.app_id,
    status: b.status,
    versionName: b.version_name,
    versionCode: b.version_code,
    queuePosition: db.queuePosition(b.id),
    ...(() => { const p = estimateProgress(b.status, logPath(cfgRef.current!, b.id)); return { stage: p.stage, progress: p.percent }; })(),
    errorMessage: b.error_message,
    apkDownloadUrl: ok && b.apk_path ? `${base}/v1/builds/${b.id}/apk` : null,
    aabDownloadUrl: ok && b.aab_path ? `${base}/v1/builds/${b.id}/aab` : null,
    apkSize: b.apk_size,
    aabSize: b.aab_size,
    createdAt: b.created_at,
    startedAt: b.started_at,
    finishedAt: b.finished_at,
    ...(logTail ? { logTail } : {}),
  };
}

const cfgRef: { current: ServerConfig | null } = { current: null };

class HttpError extends Error {
  constructor(readonly status: number, readonly code: string, message: string, readonly details?: unknown) {
    super(message);
  }
}

/** `extras` may arrive as an object (JSON body) or a JSON string (multipart field). */
function extrasInput(body: Record<string, unknown>): unknown {
  const v = body.extras;
  if (v === undefined || v === null || v === "") return {};
  if (typeof v === "string") {
    try { return JSON.parse(v); } catch { throw new HttpError(400, "validation_error", "extras must be JSON", { extras: "invalid JSON" }); }
  }
  return v;
}

function prefixed(errors: Record<string, string> | undefined, prefix: string): Record<string, string> {
  const out: Record<string, string> = {};
  for (const [k, v] of Object.entries(errors ?? {})) out[`${prefix}.${k}`] = v;
  return out;
}

export function createServerApp(db: Db, cfg: ServerConfig, queue: Kicker) {
  cfgRef.current = cfg;
  const app = express();
  app.set("trust proxy", true);
  app.disable("x-powered-by");
  app.use(express.json({ limit: "256kb" }));

  const upload = multer({
    storage: multer.memoryStorage(),
    limits: { fileSize: Math.max(cfg.maxIconBytes, 5 * 1024 * 1024), files: 3, fields: 60, fieldSize: 256 * 1024 },
  });
  const maybeIcon = (req: Request, res: Response, next: NextFunction) => {
    if (req.is("multipart/form-data")) {
      return upload.fields([{ name: "icon", maxCount: 1 }, { name: "splashImage", maxCount: 1 }, { name: "googleServicesJson", maxCount: 1 }])(req, res, next);
    }
    next();
  };
  const file = (req: Request, name: string): Express.Multer.File | undefined => {
    const f = req.files as Record<string, Express.Multer.File[]> | undefined;
    return f?.[name]?.[0];
  };

  // --- public ---
  app.get("/health", (_req, res) => {
    res.json({
      ok: true,
      name: "webtoapp-build-server",
      version: VERSION,
      workers: cfg.workers,
      activeBuilds: queue.active,
      androidHomeConfigured: !!cfg.androidHome,
      javaHomeConfigured: !!cfg.javaHome,
      registrationOpen: !cfg.registrationSecret,
    });
  });
  app.get("/v1/health", (req, res) => res.redirect(307, "/health"));

  /** Exchange a device id for a long-lived random token (only its hash is stored). */
  app.post("/v1/auth/device", (req, res) => {
    const body = (req.body ?? {}) as { deviceId?: unknown; label?: unknown; registrationSecret?: unknown };
    const deviceId = typeof body.deviceId === "string" ? body.deviceId.trim().slice(0, 128) : "";
    if (!deviceId) throw new HttpError(400, "validation_error", "deviceId is required", { deviceId: "required" });
    const secret = typeof body.registrationSecret === "string" ? body.registrationSecret : req.header("x-registration-secret");
    if (!registrationAllowed(cfg, secret)) throw new HttpError(403, "forbidden", "Registration secret is wrong or missing");
    const token = newToken();
    const id = newId("dev");
    db.insertDevice({
      id,
      token_hash: sha256(token),
      device_id: deviceId,
      label: typeof body.label === "string" ? body.label.slice(0, 80) : null,
      display_name: null,
      created_at: db.now(),
    });
    res.status(201).json({ token, ownerId: id });
  });

  // --- authenticated ---
  const v1 = express.Router();
  v1.use(authMiddleware(db, cfg));

  const ownApp = (req: Request): AppRow => {
    const a = db.appById(String(req.params.id));
    if (!a || (!req.principal!.isAdmin && a.owner_id !== req.principal!.ownerId)) {
      throw new HttpError(404, "not_found", "App not found");
    }
    return a;
  };
  const ownBuild = (req: Request): BuildRow => {
    const b = db.buildById(String(req.params.id));
    if (!b || (!req.principal!.isAdmin && b.owner_id !== req.principal!.ownerId)) {
      throw new HttpError(404, "not_found", "Build not found");
    }
    return b;
  };

  const saveSplash = async (appId: string, f: Express.Multer.File | undefined): Promise<boolean> => {
    if (!f) return false;
    if (!sniffImageType(f.buffer)) throw new HttpError(400, "validation_error", "splash image must be PNG, JPEG or WebP", { splashImage: "unsupported image type" });
    let png: Buffer;
    try {
      png = await sharp(f.buffer, { failOn: "error" }).rotate().resize(1080, 1920, { fit: "inside", withoutEnlargement: true }).png().toBuffer();
    } catch {
      throw new HttpError(400, "validation_error", "splash image could not be decoded", { splashImage: "corrupt image" });
    }
    fs.mkdirSync(appDir(cfg, appId), { recursive: true });
    fs.writeFileSync(splashPath(cfg, appId), png);
    return true;
  };
  const saveGoogleServices = (appId: string, pkg: string, f: Express.Multer.File | undefined): boolean => {
    if (!f) return false;
    const chk = checkGoogleServices(f.buffer, pkg);
    if (!chk.ok) throw new HttpError(400, "validation_error", chk.error, { googleServicesJson: chk.error });
    fs.mkdirSync(appDir(cfg, appId), { recursive: true });
    fs.writeFileSync(googleServicesPath(cfg, appId), f.buffer);
    return true;
  };
  const checkPushReady = (e: Extras, hasGs: boolean) => {
    if ((e.pushEnabled || e.analyticsEnabled || e.crashlyticsEnabled) && !hasGs) {
      throw new HttpError(400, "validation_error", "Firebase features need your google-services.json", { googleServicesJson: "upload google-services.json or turn off push/analytics/crashlytics" });
    }
  };

  const saveIcon = async (appId: string, file: Express.Multer.File | undefined): Promise<boolean> => {
    if (!file) return false;
    if (file.size > cfg.maxIconBytes) throw new HttpError(400, "validation_error", `icon must be at most ${Math.round(cfg.maxIconBytes / 1048576)} MB`, { icon: "too large" });
    if (!sniffImageType(file.buffer)) throw new HttpError(400, "validation_error", "icon must be a PNG, JPEG or WebP image", { icon: "unsupported image type" });
    let png: Buffer;
    try {
      png = await normaliseIcon(file.buffer);
    } catch {
      throw new HttpError(400, "validation_error", "icon could not be decoded", { icon: "corrupt image" });
    }
    fs.mkdirSync(appDir(cfg, appId), { recursive: true });
    fs.writeFileSync(iconPath(cfg, appId), png);
    return true;
  };

  const meJson = (req: Request) => {
    const p = req.principal!;
    const dev = p.isAdmin ? undefined : db.deviceById(p.ownerId);
    return {
      ...p,
      displayName: p.isAdmin ? "Admin" : dev?.display_name ?? null,
      deviceLabel: dev?.label ?? null,
      createdAt: dev?.created_at ?? null,
      appCount: db.countApps(p.isAdmin ? null : p.ownerId),
    };
  };
  v1.get("/auth/me", (req, res) => res.json(meJson(req)));
  v1.patch("/auth/me", (req, res) => {
    if (req.principal!.isAdmin) throw new HttpError(400, "validation_error", "The admin key has no profile");
    const raw = (req.body ?? {}).displayName;
    const name = typeof raw === "string" ? raw.trim() : "";
    if (name.length > 40 || /[\u0000-\u001f]/.test(name)) throw new HttpError(400, "validation_error", "displayName: at most 40 characters", { displayName: "invalid" });
    db.setDisplayName(req.principal!.ownerId, name || null);
    res.json(meJson(req));
  });

  /** Enum values the client needs to render pickers. */
  v1.get("/meta", (_req, res) => {
    res.json({ version: VERSION, iconKeys: ICON_KEYS, categories: CATEGORIES, fabActions: FAB_ACTIONS, defaults: extrasSchema.parse({}) });
  });
  v1.get("/templates", (_req, res) => res.json({ items: TEMPLATES }));

  /** Website preview data: reachability, title, theme colour, icon candidates. */
  v1.get("/site-info", async (req, res) => {
    const url = String(req.query.url ?? "");
    if (!isValidWebsiteUrl(url)) throw new HttpError(400, "validation_error", "url must be a valid http(s) URL", { url: "invalid" });
    res.json(await siteInfo(url));
  });
  v1.get("/site-icon", async (req, res) => {
    const url = String(req.query.url ?? "");
    if (!isValidWebsiteUrl(url)) throw new HttpError(400, "validation_error", "url must be a valid http(s) URL", { url: "invalid" });
    const png = await siteIcon(url);
    if (!png) throw new HttpError(404, "not_found", "No usable icon found on that website");
    res.type("png").send(png);
  });

  v1.get("/suggest-package", (req, res) => {
    const name = String(req.query.name ?? "");
    const url = String(req.query.url ?? "");
    res.json({ packageName: suggestPackageName(name, isValidWebsiteUrl(url) ? url : undefined, cfg.defaultPackagePrefix) });
  });

  v1.post("/apps", maybeIcon, async (req, res) => {
    const v = validate(createAppSchema, req.body);
    if (!v.ok) throw new HttpError(400, "validation_error", "Invalid app configuration", v.errors);
    const d = v.data!;
    const owner = req.principal!.ownerId;
    const pkg = d.packageName ?? suggestPackageName(d.name, d.websiteUrl, cfg.defaultPackagePrefix);
    if (db.appByPackage(owner, pkg)) {
      throw new HttpError(409, "conflict", `You already have an app with package ${pkg}`, { packageName: "already used" });
    }
    const ev = validate(extrasSchema, extrasInput(req.body ?? {}));
    if (!ev.ok) throw new HttpError(400, "validation_error", "Invalid app configuration", prefixed(ev.errors, "extras"));
    const extras = ev.data!;
    const id = newId("app");
    const hasIcon = await saveIcon(id, file(req, "icon"));
    const hasSplash = await saveSplash(id, file(req, "splashImage"));
    const hasGs = saveGoogleServices(id, pkg, file(req, "googleServicesJson"));
    try {
      checkPushReady(extras, hasGs);
    } catch (e) {
      fs.rmSync(appDir(cfg, id), { recursive: true, force: true });
      throw e;
    }
    const now = db.now();
    db.insertApp({
      id,
      owner_id: owner,
      name: d.name,
      website_url: d.websiteUrl,
      package_name: pkg,
      theme_color: d.themeColor,
      splash_color: d.splashColor ?? d.themeColor,
      orientation: d.orientation,
      version_name: d.versionName,
      version_code: d.versionCode,
      pull_to_refresh: +d.pullToRefresh,
      loader: +d.loader,
      full_screen_mode: +d.fullScreenMode,
      navigation_buttons: +d.navigationButtons,
      external_links_in_browser: +d.externalLinksInBrowser,
      notifications_enabled: +d.notificationsEnabled,
      has_icon: hasIcon ? 1 : 0,
      extras_json: JSON.stringify(extras),
      has_splash: hasSplash ? 1 : 0,
      has_google_services: hasGs ? 1 : 0,
      keystore_password: null,
      key_alias: null,
      created_at: now,
      updated_at: now,
    });
    res.status(201).json(appJson(db.appById(id)!, db, baseUrl(cfg, req)));
  });

  v1.get("/apps", (req, res) => {
    const limit = Math.min(100, Math.max(1, Number(req.query.limit) || 20));
    const page = Math.max(1, Number(req.query.page) || 1);
    const owner = req.principal!.isAdmin ? null : req.principal!.ownerId;
    const q = String(req.query.q ?? "").trim().toLowerCase();
    let rows = db.listApps(owner, q ? 10_000 : limit, q ? 0 : (page - 1) * limit);
    if (q) {
      rows = rows
        .filter((a) => [a.name, a.website_url, a.package_name].some((f) => f.toLowerCase().includes(q)))
        .slice((page - 1) * limit, page * limit);
    }
    const base = baseUrl(cfg, req);
    res.json({ page, limit, total: db.countApps(owner), items: rows.map((a) => appJson(a, db, base)) });
  });

  v1.get("/apps/:id", (req, res) => res.json(appJson(ownApp(req), db, baseUrl(cfg, req))));

  v1.patch("/apps/:id", maybeIcon, async (req, res) => {
    const a = ownApp(req);
    if (db.activeBuildForApp(a.id)) throw new HttpError(409, "build_running", "You can't edit an app while a build is running");
    const body = { ...(req.body ?? {}) } as Record<string, unknown>;
    if ("packageName" in body) {
      if (body.packageName !== a.package_name) {
        throw new HttpError(400, "validation_error", "packageName can't change after creation (create a new app instead)", { packageName: "immutable" });
      }
      delete body.packageName;
    }
    const extrasRaw = "extras" in body ? extrasInput(body) : undefined;
    delete body.extras;
    const v = validate(updateAppSchema, body);
    if (!v.ok) throw new HttpError(400, "validation_error", "Invalid app configuration", v.errors);
    const d = v.data!;
    let extrasJson: string | undefined;
    let merged = readExtras(a.extras_json);
    if (extrasRaw !== undefined) {
      if (typeof extrasRaw !== "object" || extrasRaw === null || Array.isArray(extrasRaw)) {
        throw new HttpError(400, "validation_error", "extras must be an object", { extras: "must be an object" });
      }
      const pv = validate(extrasPatchSchema, extrasRaw);
      if (!pv.ok) throw new HttpError(400, "validation_error", "Invalid app configuration", prefixed(pv.errors, "extras"));
      // zod fills defaults even for absent optional keys; keep only the keys the client sent.
      const sent = Object.keys(extrasRaw as object);
      const delta = Object.fromEntries(Object.entries(pv.data ?? {}).filter(([k]) => sent.includes(k)));
      const fv = validate(extrasSchema, { ...merged, ...delta });
      if (!fv.ok) throw new HttpError(400, "validation_error", "Invalid app configuration", prefixed(fv.errors, "extras"));
      merged = fv.data!;
      extrasJson = JSON.stringify(merged);
    }
    const gsUploaded = saveGoogleServices(a.id, a.package_name, file(req, "googleServicesJson"));
    checkPushReady(merged, gsUploaded || !!a.has_google_services);
    const hasIcon = await saveIcon(a.id, file(req, "icon"));
    const hasSplash = await saveSplash(a.id, file(req, "splashImage"));
    const b = (x: boolean | undefined) => (x === undefined ? undefined : +x);
    db.updateApp(a.id, {
      name: d.name,
      website_url: d.websiteUrl,
      theme_color: d.themeColor,
      splash_color: d.splashColor,
      orientation: d.orientation,
      version_name: d.versionName,
      version_code: d.versionCode,
      pull_to_refresh: b(d.pullToRefresh),
      loader: b(d.loader),
      full_screen_mode: b(d.fullScreenMode),
      navigation_buttons: b(d.navigationButtons),
      external_links_in_browser: b(d.externalLinksInBrowser),
      notifications_enabled: b(d.notificationsEnabled),
      has_icon: hasIcon ? 1 : undefined,
      has_splash: hasSplash ? 1 : undefined,
      has_google_services: gsUploaded ? 1 : undefined,
      extras_json: extrasJson,
      updated_at: db.now(),
    });
    res.json(appJson(db.appById(a.id)!, db, baseUrl(cfg, req)));
  });

  v1.delete("/apps/:id", (req, res) => {
    const a = ownApp(req);
    if (db.activeBuildForApp(a.id)) throw new HttpError(409, "build_running", "You can't delete an app while a build is running");
    for (const b of db.buildsForApp(a.id, 10_000)) fs.rmSync(buildDir(cfg, b.id), { recursive: true, force: true });
    fs.rmSync(path.join(cfg.dataDir, "workspaces", a.id), { recursive: true, force: true });
    fs.rmSync(appDir(cfg, a.id), { recursive: true, force: true });
    db.deleteApp(a.id);
    res.status(204).end();
  });

  v1.get("/apps/:id/icon", async (req, res) => {
    const a = ownApp(req);
    res.setHeader("Cache-Control", "private, max-age=60");
    if (a.has_icon && fs.existsSync(iconPath(cfg, a.id))) {
      res.type("png").sendFile(iconPath(cfg, a.id));
      return;
    }
    const { letterIcon } = await import("./icons.js");
    res.type("png").send(await letterIcon(a.name, a.theme_color));
  });

  v1.get("/apps/:id/splash-image", (req, res) => {
    const a = ownApp(req);
    if (!a.has_splash || !fs.existsSync(splashPath(cfg, a.id))) throw new HttpError(404, "not_found", "No splash image");
    res.type("png").sendFile(splashPath(cfg, a.id));
  });
  v1.delete("/apps/:id/splash-image", (req, res) => {
    const a = ownApp(req);
    fs.rmSync(splashPath(cfg, a.id), { force: true });
    db.updateApp(a.id, { has_splash: 0, updated_at: db.now() });
    res.json(appJson(db.appById(a.id)!, db, baseUrl(cfg, req)));
  });
  v1.delete("/apps/:id/icon", (req, res) => {
    const a = ownApp(req);
    fs.rmSync(iconPath(cfg, a.id), { force: true });
    db.updateApp(a.id, { has_icon: 0, updated_at: db.now() });
    res.json(appJson(db.appById(a.id)!, db, baseUrl(cfg, req)));
  });
  v1.delete("/apps/:id/google-services", (req, res) => {
    const a = ownApp(req);
    const e = readExtras(a.extras_json);
    if (e.pushEnabled || e.analyticsEnabled || e.crashlyticsEnabled) {
      throw new HttpError(409, "conflict", "Turn off push, analytics and crashlytics first");
    }
    fs.rmSync(googleServicesPath(cfg, a.id), { force: true });
    db.updateApp(a.id, { has_google_services: 0, updated_at: db.now() });
    res.json(appJson(db.appById(a.id)!, db, baseUrl(cfg, req)));
  });

  /** Copy an app's settings, icon and splash into a new app (new package, new signing key). */
  v1.post("/apps/:id/duplicate", (req, res) => {
    const a = ownApp(req);
    const body = (req.body ?? {}) as { name?: unknown; packageName?: unknown };
    const name = typeof body.name === "string" && body.name.trim() ? body.name.trim().slice(0, 50) : `${a.name} copy`.slice(0, 50);
    let pkg = typeof body.packageName === "string" && body.packageName.trim() ? body.packageName.trim() : "";
    if (pkg && !isValidPackageName(pkg)) throw new HttpError(400, "validation_error", "Invalid package name", { packageName: "invalid" });
    if (!pkg) {
      for (let i = 1; i < 100 && !pkg; i++) {
        const c = `${a.package_name}.copy${i === 1 ? "" : i}`.slice(0, 150);
        if (!db.appByPackage(a.owner_id, c)) pkg = c;
      }
    }
    if (!pkg || db.appByPackage(a.owner_id, pkg)) throw new HttpError(409, "conflict", `Package ${pkg} is already used`, { packageName: "already used" });
    const id = newId("app");
    fs.mkdirSync(appDir(cfg, id), { recursive: true });
    if (a.has_icon && fs.existsSync(iconPath(cfg, a.id))) fs.copyFileSync(iconPath(cfg, a.id), iconPath(cfg, id));
    if (a.has_splash && fs.existsSync(splashPath(cfg, a.id))) fs.copyFileSync(splashPath(cfg, a.id), splashPath(cfg, id));
    // Firebase config is tied to a package name, so it isn't copied; Firebase features are switched off.
    const e = { ...readExtras(a.extras_json), pushEnabled: false, analyticsEnabled: false, crashlyticsEnabled: false };
    const now = db.now();
    db.insertApp({
      ...a,
      id,
      name,
      package_name: pkg,
      version_name: "1.0.0",
      version_code: 1,
      extras_json: JSON.stringify(e),
      has_google_services: 0,
      keystore_password: null,
      key_alias: null,
      created_at: now,
      updated_at: now,
    });
    res.status(201).json(appJson(db.appById(id)!, db, baseUrl(cfg, req)));
  });

  v1.post("/apps/:id/build", (req, res) => {
    const a = ownApp(req);
    const active = db.activeBuildForApp(a.id);
    if (active) {
      res.status(409).json({ error: "build_running", message: "A build is already queued or running", build: buildJson(active, db, baseUrl(cfg, req)) });
      return;
    }
    const id = newId("bld");
    db.insertBuild({
      id,
      app_id: a.id,
      owner_id: a.owner_id,
      status: "QUEUED",
      error_message: null,
      version_name: a.version_name,
      version_code: a.version_code,
      apk_path: null,
      aab_path: null,
      apk_size: null,
      aab_size: null,
      created_at: db.now(),
      started_at: null,
      finished_at: null,
    });
    queue.kick();
    res.status(202).json(buildJson(db.buildById(id)!, db, baseUrl(cfg, req)));
  });

  v1.get("/apps/:id/builds", (req, res) => {
    const a = ownApp(req);
    const limit = Math.min(100, Math.max(1, Number(req.query.limit) || 20));
    const page = Math.max(1, Number(req.query.page) || 1);
    const base = baseUrl(cfg, req);
    res.json({ page, limit, items: db.buildsForApp(a.id, limit, (page - 1) * limit).map((b) => buildJson(b, db, base)) });
  });

  v1.get("/builds/:id", (req, res) => {
    const b = ownBuild(req);
    const tail = Math.min(500, Math.max(0, Number(req.query.tail ?? 80) || 0));
    res.json(buildJson(b, db, baseUrl(cfg, req), tailLog(logPath(cfg, b.id), tail)));
  });

  v1.get("/builds/:id/log", (req, res) => {
    const b = ownBuild(req);
    const f = logPath(cfg, b.id);
    if (!fs.existsSync(f)) {
      res.type("text/plain").send("");
      return;
    }
    res.type("text/plain").sendFile(f);
  });

  const sendArtifact = (kind: "apk" | "aab") => (req: Request, res: Response) => {
    const b = ownBuild(req);
    const file = kind === "apk" ? b.apk_path : b.aab_path;
    if (b.status !== "SUCCESS" || !file || !fs.existsSync(file)) throw new HttpError(404, "not_ready", `${kind.toUpperCase()} is not available for this build`);
    res.setHeader("Content-Type", kind === "apk" ? "application/vnd.android.package-archive" : "application/octet-stream");
    res.download(file, path.basename(file));
  };
  v1.get("/builds/:id/apk", sendArtifact("apk"));
  v1.get("/builds/:id/aab", sendArtifact("aab"));

  /** ZIP with the PKCS12 keystore + a text file holding alias and password (needed for Play updates). */
  v1.get("/apps/:id/keystore", (req, res) => {
    const a = ownApp(req);
    const ks = keystorePath(cfg, a.id);
    if (!a.keystore_password || !fs.existsSync(ks)) throw new HttpError(404, "not_ready", "Keystore is created on the first build");
    const name = `${fileSlug(a.name)}-keystore.zip`;
    res.setHeader("Content-Type", "application/zip");
    res.setHeader("Content-Disposition", `attachment; filename="${name}"`);
    res.setHeader("Cache-Control", "no-store");
    const zip = archiver("zip", { zlib: { level: 9 } });
    zip.on("error", () => res.destroy());
    zip.pipe(res);
    zip.file(ks, { name: "release.p12" });
    zip.append(
      [
        `App: ${a.name}`,
        `Package: ${a.package_name}`,
        "Keystore file: release.p12 (PKCS12)",
        `Key alias: ${a.key_alias}`,
        `Store password: ${a.keystore_password}`,
        `Key password: ${a.keystore_password}`,
        "",
        "Keep this safe. You need the same key for every update of this app on Google Play.",
        "",
      ].join("\r\n"),
      { name: "keystore-info.txt" },
    );
    void zip.finalize();
  });

  app.use("/v1", v1);

  // Read-only operations dashboard: /dashboard (UI) + /admin/api/* (JSON).
  app.use(adminRouter(db, cfg, queue, VERSION));

  app.use((_req, res) => res.status(404).json({ error: "not_found", message: "No such endpoint" }));

  app.use((err: unknown, _req: Request, res: Response, _next: NextFunction) => {
    if (err instanceof HttpError) {
      res.status(err.status).json({ error: err.code, message: err.message, ...(err.details ? { details: err.details } : {}) });
      return;
    }
    if (err instanceof multer.MulterError) {
      const msg = err.code === "LIMIT_FILE_SIZE" ? `icon must be at most ${Math.round(cfg.maxIconBytes / 1048576)} MB` : err.message;
      res.status(400).json({ error: "validation_error", message: msg, details: { icon: msg } });
      return;
    }
    if (err && typeof err === "object" && "type" in err && (err as { type: string }).type === "entity.parse.failed") {
      res.status(400).json({ error: "bad_json", message: "Request body is not valid JSON" });
      return;
    }
    console.error(err);
    res.status(500).json({ error: "internal", message: "Internal server error" });
  });

  return app;
}
