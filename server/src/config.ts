import path from "node:path";
import fs from "node:fs";
import { fileURLToPath } from "node:url";

const here = path.dirname(fileURLToPath(import.meta.url));
const serverRoot = path.resolve(here, "..");

function env(name: string, fallback = ""): string {
  const v = process.env[name];
  return v === undefined || v === "" ? fallback : v;
}

function int(name: string, fallback: number): number {
  const n = Number.parseInt(env(name, String(fallback)), 10);
  return Number.isFinite(n) ? n : fallback;
}

/** Load KEY=VALUE lines from server/.env (if present) without overriding real env vars. */
export function loadDotEnv(file = path.join(serverRoot, ".env")): void {
  if (!fs.existsSync(file)) return;
  for (const line of fs.readFileSync(file, "utf8").split(/\r?\n/)) {
    const m = line.match(/^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*)\s*$/);
    if (!m) continue;
    let value = m[2];
    if ((value.startsWith('"') && value.endsWith('"')) || (value.startsWith("'") && value.endsWith("'"))) {
      value = value.slice(1, -1);
    }
    if (process.env[m[1]] === undefined) process.env[m[1]] = value;
  }
}

export interface ServerConfig {
  host: string;
  port: number;
  dataDir: string;
  templateDir: string;
  publicBaseUrl: string;
  adminApiKey: string;
  registrationSecret: string;
  workers: number;
  buildTimeoutMs: number;
  androidHome: string;
  javaHome: string;
  gradleUserHome: string;
  gradleDaemon: boolean;
  gradleExtraArgs: string[];
  tlsCert: string;
  tlsKey: string;
  maxIconBytes: number;
  defaultPackagePrefix: string;
}

export function loadConfig(): ServerConfig {
  loadDotEnv();
  const dataDir = path.resolve(env("DATA_DIR", path.join(serverRoot, "data")));
  return {
    host: env("HOST", "0.0.0.0"),
    port: int("PORT", 3000),
    dataDir,
    templateDir: path.resolve(env("TEMPLATE_DIR", path.join(serverRoot, "..", "template"))),
    publicBaseUrl: env("PUBLIC_BASE_URL", ""),
    adminApiKey: env("ADMIN_API_KEY", ""),
    registrationSecret: env("REGISTRATION_SECRET", ""),
    workers: Math.max(1, int("WORKERS", 1)),
    buildTimeoutMs: Math.max(1, int("BUILD_TIMEOUT_MIN", 30)) * 60_000,
    androidHome: env("ANDROID_HOME", env("ANDROID_SDK_ROOT", "")),
    javaHome: env("JAVA_HOME", ""),
    // Empty = inherit (~/.gradle), so an existing Android Studio cache is reused.
    gradleUserHome: env("W2A_GRADLE_USER_HOME", env("GRADLE_USER_HOME", "")),
    gradleDaemon: env("GRADLE_DAEMON", "true") !== "false",
    gradleExtraArgs: env("GRADLE_EXTRA_ARGS", "").split(/\s+/).filter(Boolean),
    tlsCert: env("TLS_CERT", ""),
    tlsKey: env("TLS_KEY", ""),
    maxIconBytes: int("MAX_ICON_MB", 2) * 1024 * 1024,
    defaultPackagePrefix: env("DEFAULT_PACKAGE_PREFIX", "app.webtoapp"),
  };
}
