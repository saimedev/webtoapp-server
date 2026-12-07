import { DatabaseSync } from "node:sqlite";
import fs from "node:fs";
import path from "node:path";

export type BuildStatus = "QUEUED" | "IN_PROGRESS" | "SUCCESS" | "FAILED";

export interface AppRow {
  id: string;
  owner_id: string;
  name: string;
  website_url: string;
  package_name: string;
  theme_color: string;
  splash_color: string;
  orientation: string;
  version_name: string;
  version_code: number;
  pull_to_refresh: number;
  loader: number;
  full_screen_mode: number;
  navigation_buttons: number;
  external_links_in_browser: number;
  notifications_enabled: number;
  has_icon: number;
  /** v2: JSON of extended options (see extras.ts). '{}' for apps created by v1. */
  extras_json: string;
  has_splash: number;
  has_google_services: number;
  keystore_password: string | null;
  key_alias: string | null;
  created_at: string;
  updated_at: string;
}

export interface BuildRow {
  id: string;
  app_id: string;
  owner_id: string;
  status: BuildStatus;
  error_message: string | null;
  version_name: string;
  version_code: number;
  apk_path: string | null;
  aab_path: string | null;
  apk_size: number | null;
  aab_size: number | null;
  created_at: string;
  started_at: string | null;
  finished_at: string | null;
}

export interface DeviceRow {
  id: string;
  token_hash: string;
  device_id: string;
  label: string | null;
  display_name: string | null;
  created_at: string;
}

const SCHEMA = `
PRAGMA journal_mode = WAL;
PRAGMA foreign_keys = ON;
CREATE TABLE IF NOT EXISTS devices (
  id TEXT PRIMARY KEY,
  token_hash TEXT NOT NULL UNIQUE,
  device_id TEXT NOT NULL,
  label TEXT,
  created_at TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS apps (
  id TEXT PRIMARY KEY,
  owner_id TEXT NOT NULL,
  name TEXT NOT NULL,
  website_url TEXT NOT NULL,
  package_name TEXT NOT NULL,
  theme_color TEXT NOT NULL,
  splash_color TEXT NOT NULL,
  orientation TEXT NOT NULL,
  version_name TEXT NOT NULL,
  version_code INTEGER NOT NULL,
  pull_to_refresh INTEGER NOT NULL,
  loader INTEGER NOT NULL,
  full_screen_mode INTEGER NOT NULL,
  navigation_buttons INTEGER NOT NULL,
  external_links_in_browser INTEGER NOT NULL,
  notifications_enabled INTEGER NOT NULL,
  has_icon INTEGER NOT NULL DEFAULT 0,
  keystore_password TEXT,
  key_alias TEXT,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL,
  UNIQUE (owner_id, package_name)
);
CREATE TABLE IF NOT EXISTS builds (
  id TEXT PRIMARY KEY,
  app_id TEXT NOT NULL REFERENCES apps(id) ON DELETE CASCADE,
  owner_id TEXT NOT NULL,
  status TEXT NOT NULL,
  error_message TEXT,
  version_name TEXT NOT NULL,
  version_code INTEGER NOT NULL,
  apk_path TEXT,
  aab_path TEXT,
  apk_size INTEGER,
  aab_size INTEGER,
  created_at TEXT NOT NULL,
  started_at TEXT,
  finished_at TEXT
);
CREATE INDEX IF NOT EXISTS builds_status ON builds(status, created_at);
CREATE INDEX IF NOT EXISTS builds_app ON builds(app_id, created_at);
`;

export class Db {
  readonly sql: DatabaseSync;

  constructor(file: string) {
    if (file !== ":memory:") fs.mkdirSync(path.dirname(file), { recursive: true });
    this.sql = new DatabaseSync(file);
    this.sql.exec(SCHEMA);
    this.migrate();
  }

  private columns(table: string): Set<string> {
    const rows = this.sql.prepare(`PRAGMA table_info(${table})`).all() as { name: string }[];
    return new Set(rows.map((r) => r.name));
  }

  /**
   * Additive, idempotent migrations. v1 databases (no extras) are upgraded in place;
   * existing rows get defaults, nothing is dropped or rewritten.
   */
  private migrate(): void {
    const add = (table: string, col: string, ddl: string) => {
      if (!this.columns(table).has(col)) this.sql.exec(`ALTER TABLE ${table} ADD COLUMN ${col} ${ddl}`);
    };
    add("apps", "extras_json", "TEXT NOT NULL DEFAULT '{}'");
    add("apps", "has_splash", "INTEGER NOT NULL DEFAULT 0");
    add("apps", "has_google_services", "INTEGER NOT NULL DEFAULT 0");
    add("devices", "display_name", "TEXT");
    const v = (this.sql.prepare("PRAGMA user_version").get() as { user_version: number }).user_version;
    if (v < 2) this.sql.exec("PRAGMA user_version = 2");
  }

  schemaVersion(): number {
    return (this.sql.prepare("PRAGMA user_version").get() as { user_version: number }).user_version;
  }

  now(): string {
    return new Date().toISOString();
  }

  // ---- devices ----
  insertDevice(d: DeviceRow): void {
    this.sql
      .prepare("INSERT INTO devices (id, token_hash, device_id, label, display_name, created_at) VALUES (?, ?, ?, ?, ?, ?)")
      .run(d.id, d.token_hash, d.device_id, d.label, d.display_name, d.created_at);
  }

  deviceById(id: string): DeviceRow | undefined {
    return this.sql.prepare("SELECT * FROM devices WHERE id = ?").get(id) as DeviceRow | undefined;
  }

  setDisplayName(id: string, name: string | null): void {
    this.sql.prepare("UPDATE devices SET display_name = ? WHERE id = ?").run(name, id);
  }

  countApps(ownerId: string | null): number {
    const r = ownerId === null
      ? (this.sql.prepare("SELECT COUNT(*) AS n FROM apps").get() as { n: number })
      : (this.sql.prepare("SELECT COUNT(*) AS n FROM apps WHERE owner_id = ?").get(ownerId) as { n: number });
    return Number(r.n);
  }

  deviceByTokenHash(hash: string): DeviceRow | undefined {
    return this.sql.prepare("SELECT * FROM devices WHERE token_hash = ?").get(hash) as DeviceRow | undefined;
  }

  // ---- apps ----
  insertApp(a: AppRow): void {
    const cols = Object.keys(a);
    this.sql
      .prepare(`INSERT INTO apps (${cols.join(",")}) VALUES (${cols.map(() => "?").join(",")})`)
      .run(...(Object.values(a) as (string | number | null)[]));
  }

  updateApp(id: string, patch: Partial<AppRow>): void {
    const entries = Object.entries(patch).filter(([, v]) => v !== undefined);
    if (!entries.length) return;
    const sets = entries.map(([k]) => `${k} = ?`).join(", ");
    this.sql.prepare(`UPDATE apps SET ${sets} WHERE id = ?`).run(...(entries.map(([, v]) => v) as (string | number | null)[]), id);
  }

  appById(id: string): AppRow | undefined {
    return this.sql.prepare("SELECT * FROM apps WHERE id = ?").get(id) as AppRow | undefined;
  }

  appByPackage(ownerId: string, pkg: string): AppRow | undefined {
    return this.sql.prepare("SELECT * FROM apps WHERE owner_id = ? AND package_name = ?").get(ownerId, pkg) as AppRow | undefined;
  }

  listApps(ownerId: string | null, limit: number, offset: number): AppRow[] {
    if (ownerId === null) {
      return this.sql.prepare("SELECT * FROM apps ORDER BY created_at DESC LIMIT ? OFFSET ?").all(limit, offset) as unknown as AppRow[];
    }
    return this.sql
      .prepare("SELECT * FROM apps WHERE owner_id = ? ORDER BY created_at DESC LIMIT ? OFFSET ?")
      .all(ownerId, limit, offset) as unknown as AppRow[];
  }

  deleteApp(id: string): void {
    this.sql.prepare("DELETE FROM builds WHERE app_id = ?").run(id);
    this.sql.prepare("DELETE FROM apps WHERE id = ?").run(id);
  }

  // ---- builds ----
  insertBuild(b: BuildRow): void {
    const cols = Object.keys(b);
    this.sql
      .prepare(`INSERT INTO builds (${cols.join(",")}) VALUES (${cols.map(() => "?").join(",")})`)
      .run(...(Object.values(b) as (string | number | null)[]));
  }

  updateBuild(id: string, patch: Partial<BuildRow>): void {
    const entries = Object.entries(patch).filter(([, v]) => v !== undefined);
    if (!entries.length) return;
    const sets = entries.map(([k]) => `${k} = ?`).join(", ");
    this.sql.prepare(`UPDATE builds SET ${sets} WHERE id = ?`).run(...(entries.map(([, v]) => v) as (string | number | null)[]), id);
  }

  buildById(id: string): BuildRow | undefined {
    return this.sql.prepare("SELECT * FROM builds WHERE id = ?").get(id) as BuildRow | undefined;
  }

  buildsForApp(appId: string, limit = 20, offset = 0): BuildRow[] {
    return this.sql
      .prepare("SELECT * FROM builds WHERE app_id = ? ORDER BY created_at DESC LIMIT ? OFFSET ?")
      .all(appId, limit, offset) as unknown as BuildRow[];
  }

  latestBuild(appId: string): BuildRow | undefined {
    return this.sql.prepare("SELECT * FROM builds WHERE app_id = ? ORDER BY created_at DESC LIMIT 1").get(appId) as BuildRow | undefined;
  }

  activeBuildForApp(appId: string): BuildRow | undefined {
    return this.sql
      .prepare("SELECT * FROM builds WHERE app_id = ? AND status IN ('QUEUED','IN_PROGRESS') LIMIT 1")
      .get(appId) as BuildRow | undefined;
  }

  /** Atomically claim the oldest queued build. */
  claimNextBuild(): BuildRow | undefined {
    const row = this.sql
      .prepare("SELECT * FROM builds WHERE status = 'QUEUED' ORDER BY created_at ASC LIMIT 1")
      .get() as BuildRow | undefined;
    if (!row) return undefined;
    const res = this.sql
      .prepare("UPDATE builds SET status = 'IN_PROGRESS', started_at = ? WHERE id = ? AND status = 'QUEUED'")
      .run(this.now(), row.id);
    if (Number(res.changes) !== 1) return undefined;
    return this.buildById(row.id);
  }

  queuePosition(buildId: string): number {
    const b = this.buildById(buildId);
    if (!b || b.status !== "QUEUED") return 0;
    const r = this.sql
      .prepare("SELECT COUNT(*) AS n FROM builds WHERE status = 'QUEUED' AND created_at <= ?")
      .get(b.created_at) as { n: number };
    return Number(r.n);
  }

  /** Builds left IN_PROGRESS by a crash/restart are marked FAILED. */
  failInterruptedBuilds(): number {
    const r = this.sql
      .prepare("UPDATE builds SET status = 'FAILED', error_message = 'Server restarted during build', finished_at = ? WHERE status = 'IN_PROGRESS'")
      .run(this.now());
    return Number(r.changes);
  }
}
