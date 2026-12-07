import fs from "node:fs";
import path from "node:path";
import type { ServerConfig } from "./config.js";
import type { AppRow, BuildRow, Db } from "./db.js";
import { letterIcon, writeLauncherIcons } from "./icons.js";
import { ensureKeystore, randomPassword } from "./keystore.js";
import { buildFlags, syncTemplate, writeAppAssets, writeAppFiles } from "./project.js";
import { readExtras } from "./extras.js";
import { siteInfo } from "./siteinfo.js";
import { IS_WIN, latestBuildTools, run } from "./tools.js";

export function appDir(cfg: ServerConfig, appId: string) {
  return path.join(cfg.dataDir, "apps", appId);
}
export function buildDir(cfg: ServerConfig, buildId: string) {
  return path.join(cfg.dataDir, "builds", buildId);
}
export function iconPath(cfg: ServerConfig, appId: string) {
  return path.join(appDir(cfg, appId), "icon.png");
}
export function splashPath(cfg: ServerConfig, appId: string) {
  return path.join(appDir(cfg, appId), "splash.png");
}
export function googleServicesPath(cfg: ServerConfig, appId: string) {
  return path.join(appDir(cfg, appId), "google-services.json");
}
export function keystorePath(cfg: ServerConfig, appId: string) {
  return path.join(appDir(cfg, appId), "release.p12");
}
export function logPath(cfg: ServerConfig, buildId: string) {
  return path.join(buildDir(cfg, buildId), "build.log");
}

export function fileSlug(name: string): string {
  return name.replace(/[^A-Za-z0-9]+/g, "-").replace(/^-+|-+$/g, "").slice(0, 40) || "app";
}

/** Read the last `lines` lines of a build log without loading huge files. */
export function tailLog(file: string, lines = 80): string[] {
  if (!fs.existsSync(file)) return [];
  const size = fs.statSync(file).size;
  const len = Math.min(size, 256 * 1024);
  const fd = fs.openSync(file, "r");
  try {
    const buf = Buffer.alloc(len);
    fs.readSync(fd, buf, 0, len, size - len);
    const all = buf.toString("utf8").split(/\r?\n/);
    if (all.length && all[all.length - 1] === "") all.pop();
    return all.slice(-lines);
  } finally {
    fs.closeSync(fd);
  }
}

export interface BuildProgress {
  stage: "queued" | "preparing" | "icons" | "signing" | "compiling" | "packaging" | "done" | "failed";
  percent: number;
}

/** Rough progress from the log: setup steps, then Gradle task count (a template build runs ~75 tasks). */
export function estimateProgress(status: string, file: string): BuildProgress {
  if (status === "QUEUED") return { stage: "queued", percent: 0 };
  if (status === "SUCCESS") return { stage: "done", percent: 100 };
  let log = "";
  try {
    if (fs.existsSync(file)) {
      const size = fs.statSync(file).size;
      log = size > 2_000_000 ? tailLog(file, 4000).join("\n") : fs.readFileSync(file, "utf8");
    }
  } catch { /* ignore */ }
  if (status === "FAILED") return { stage: "failed", percent: 100 };
  if (log.includes("[5/5]")) return { stage: "packaging", percent: 96 };
  if (log.includes("[4/5]")) {
    const tasks = (log.match(/^> Task /gm) ?? []).length;
    return { stage: "compiling", percent: Math.min(94, 22 + Math.round((tasks / 75) * 72)) };
  }
  if (log.includes("[3/5]")) return { stage: "signing", percent: 18 };
  if (log.includes("[2/5]")) return { stage: "icons", percent: 10 };
  return { stage: "preparing", percent: 4 };
}

/** Runs one build end to end. Throws on failure; the queue records the error. */
export async function runBuild(cfg: ServerConfig, db: Db, build: BuildRow): Promise<void> {
  const app = db.appById(build.app_id);
  if (!app) throw new Error("App was deleted");
  const outDir = buildDir(cfg, build.id);
  fs.mkdirSync(outDir, { recursive: true });
  const logFile = logPath(cfg, build.id);
  const logStream = fs.createWriteStream(logFile, { flags: "a" });
  const log = (l: string) => logStream.write(`${l}\n`);
  try {
    await doBuild(cfg, db, app, build, outDir, log);
  } catch (e) {
    log(`\nBUILD FAILED: ${(e as Error).message}`);
    throw e;
  } finally {
    await new Promise<void>((r) => logStream.end(r));
  }
}

async function doBuild(
  cfg: ServerConfig,
  db: Db,
  app: AppRow,
  build: BuildRow,
  outDir: string,
  log: (l: string) => void,
): Promise<void> {
  const t0 = Date.now();
  log(`== WebToApp build ${build.id} for "${app.name}" (${app.package_name}) v${app.version_name} (${app.version_code})`);
  log(`== Website: ${app.website_url}`);
  log(`== Started ${new Date().toISOString()} on ${process.platform}`);
  const extras = readExtras(app.extras_json);
  const flags = buildFlags(app, extras);
  log(`== SDKs: ads=${flags.ads} push=${flags.push} analytics=${flags.analytics} crashlytics=${flags.crashlytics}`);
  if (extras.validateUrlBeforeBuild) {
    try {
      const info = await siteInfo(app.website_url);
      if (info.reachable) log(`== Website check: HTTP ${info.status} in ${info.loadMs} ms${info.https ? "" : " (not HTTPS)"}`);
      else log(`WARNING: website check failed (${info.error ?? `HTTP ${info.status}`}); building anyway`);
    } catch (e) {
      log(`WARNING: website check failed (${(e as Error).message}); building anyway`);
    }
  }

  // 1. Workspace from template
  const workDir = path.join(cfg.dataDir, "workspaces", app.id);
  log("[1/5] Preparing project from template ...");
  syncTemplate(cfg.templateDir, workDir);
  writeAppFiles(workDir, app, cfg.androidHome);
  writeAppAssets(workDir, app, { splash: splashPath(cfg, app.id), googleServices: googleServicesPath(cfg, app.id) });

  // 2. Icons
  log("[2/5] Generating launcher icons ...");
  const icon = fs.existsSync(iconPath(cfg, app.id)) && app.has_icon
    ? fs.readFileSync(iconPath(cfg, app.id))
    : await letterIcon(app.name, app.theme_color);
  await writeLauncherIcons(icon, path.join(workDir, "app", "src", "main", "res"));

  // 3. Keystore (once per app)
  log("[3/5] Preparing signing key ...");
  let password = app.keystore_password;
  let alias = app.key_alias;
  if (!password || !alias) {
    password = randomPassword();
    alias = "release";
    db.updateApp(app.id, { keystore_password: password, key_alias: alias });
  }
  const ks = await ensureKeystore(cfg.javaHome, keystorePath(cfg, app.id), alias, password, app.name, log);

  // 4. Gradle
  log("[4/5] Running Gradle: assembleRelease bundleRelease ...");
  const gradlew = path.join(workDir, IS_WIN ? "gradlew.bat" : "gradlew");
  const env: NodeJS.ProcessEnv = {
    ...process.env,
    W2A_STORE_FILE: ks.file,
    W2A_STORE_PASSWORD: ks.password,
    W2A_KEY_ALIAS: ks.alias,
    W2A_KEY_PASSWORD: ks.password,
  };
  if (cfg.javaHome) env.JAVA_HOME = cfg.javaHome;
  if (cfg.androidHome) {
    env.ANDROID_HOME = cfg.androidHome;
    env.ANDROID_SDK_ROOT = cfg.androidHome;
  }
  if (cfg.gradleUserHome) env.GRADLE_USER_HOME = cfg.gradleUserHome;
  const args = [
    "assembleRelease",
    "bundleRelease",
    "--console=plain",
    cfg.gradleDaemon ? "--daemon" : "--no-daemon",
    ...cfg.gradleExtraArgs,
  ];
  const res = await run(gradlew, args, {
    cwd: workDir,
    env,
    timeoutMs: cfg.buildTimeoutMs,
    onLine: (l) => log(l),
  });
  if (res.timedOut) throw new Error(`Gradle timed out after ${Math.round(cfg.buildTimeoutMs / 60000)} min`);
  if (res.code !== 0) throw new Error(`Gradle exited with code ${res.code}. See the log for details.`);

  // 5. Collect outputs
  log("[5/5] Collecting outputs ...");
  const apkSrc = path.join(workDir, "app", "build", "outputs", "apk", "release", "app-release.apk");
  const aabSrc = path.join(workDir, "app", "build", "outputs", "bundle", "release", "app-release.aab");
  if (!fs.existsSync(apkSrc)) throw new Error("Gradle finished but app-release.apk was not found");
  if (!fs.existsSync(aabSrc)) throw new Error("Gradle finished but app-release.aab was not found");
  const base = `${fileSlug(app.name)}-${app.version_name.replace(/[^\w.-]/g, "_")}`;
  const apkOut = path.join(outDir, `${base}.apk`);
  const aabOut = path.join(outDir, `${base}.aab`);
  fs.copyFileSync(apkSrc, apkOut);
  fs.copyFileSync(aabSrc, aabOut);

  // Optional: verify the APK signature with apksigner if build-tools are installed.
  const bt = latestBuildTools(cfg.androidHome);
  if (bt) {
    const apksigner = path.join(bt, IS_WIN ? "apksigner.bat" : "apksigner");
    if (fs.existsSync(apksigner)) {
      const v = await run(apksigner, ["verify", "--print-certs", apkOut], {
        env,
        timeoutMs: 120_000,
        onLine: (l) => log(`[apksigner] ${l}`),
      });
      if (v.code !== 0) throw new Error("apksigner could not verify the generated APK");
      log("APK signature verified.");
    }
  }

  db.updateBuild(build.id, {
    apk_path: apkOut,
    aab_path: aabOut,
    apk_size: fs.statSync(apkOut).size,
    aab_size: fs.statSync(aabOut).size,
  });
  log(`== BUILD SUCCESSFUL in ${Math.round((Date.now() - t0) / 1000)}s`);
}
