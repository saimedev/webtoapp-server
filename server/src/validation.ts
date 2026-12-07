import { z } from "zod";

/** Java/Kotlin reserved words are not allowed as package segments. */
const RESERVED = new Set(
  ("abstract assert boolean break byte case catch char class const continue default do double else enum " +
    "extends final finally float for goto if implements import instanceof int interface long native new " +
    "package private protected public return short static strictfp super switch synchronized this throw " +
    "throws transient try void volatile while true false null fun val var object typealias when is in as")
    .split(" "),
);

export const PACKAGE_RE = /^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z][a-zA-Z0-9_]*)+$/;
export const HEX_COLOR_RE = /^#([0-9a-fA-F]{6}|[0-9a-fA-F]{8})$/;
export const VERSION_NAME_RE = /^[0-9A-Za-z][0-9A-Za-z._\-+ ]{0,49}$/;

export function isValidPackageName(pkg: string): boolean {
  if (pkg.length > 150 || !PACKAGE_RE.test(pkg)) return false;
  return pkg.split(".").every((seg) => !RESERVED.has(seg.toLowerCase()));
}

/** Accept http(s) URLs with a real host; reject javascript:, file:, localhost-less junk. */
export function isValidWebsiteUrl(raw: string): boolean {
  let u: URL;
  try {
    u = new URL(raw);
  } catch {
    return false;
  }
  if (u.protocol !== "http:" && u.protocol !== "https:") return false;
  if (!u.hostname) return false;
  if (u.username || u.password) return false;
  return raw.length <= 2048;
}

/** Turn "My Cool Shop" into "app.webtoapp.mycoolshop" (always a valid package). */
export function suggestPackageName(name: string, websiteUrl?: string, prefix = "app.webtoapp"): string {
  let base = "";
  if (websiteUrl) {
    try {
      const host = new URL(websiteUrl).hostname.replace(/^www\./, "");
      base = host.split(".").filter(Boolean).reverse().join(".");
    } catch {
      /* ignore */
    }
  }
  const slug = (s: string) =>
    s
      .normalize("NFKD")
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, "")
      .replace(/^[0-9]+/, "");
  let candidate = "";
  if (base) {
    const segs = base.split(".").map(slug).filter(Boolean).map((s) => (RESERVED.has(s) ? `${s}_` : s));
    if (segs.length >= 2) candidate = segs.join(".");
  }
  if (!candidate || !isValidPackageName(candidate)) {
    const s = slug(name) || "myapp";
    candidate = `${prefix}.${RESERVED.has(s) ? `${s}_` : s}`.slice(0, 150);
  }
  return candidate;
}

/** Multipart form fields always arrive as strings; accept real booleans too. */
const boolish = z.preprocess((v) => {
  if (typeof v === "boolean") return v;
  if (typeof v === "number") return v !== 0;
  if (typeof v === "string") {
    const s = v.trim().toLowerCase();
    if (["true", "1", "yes", "on"].includes(s)) return true;
    if (["false", "0", "no", "off", ""].includes(s)) return false;
  }
  return v;
}, z.boolean());

const intish = z.preprocess((v) => (typeof v === "string" && v.trim() !== "" ? Number(v) : v), z.number().int());

const color = z
  .string()
  .trim()
  .regex(HEX_COLOR_RE, "must be a hex colour like #3F51B5")
  .transform((c) => c.toUpperCase());

export const ORIENTATIONS = ["auto", "portrait", "landscape"] as const;

const appFields = {
  name: z.string().trim().min(1, "name is required").max(50, "name must be at most 50 characters")
    .refine((s) => !/[\u0000-\u001f\u007f]/.test(s), "name must not contain control characters"),
  websiteUrl: z.string().trim().refine(isValidWebsiteUrl, "websiteUrl must be a valid http(s) URL"),
  packageName: z.string().trim().refine(isValidPackageName, "packageName must look like com.example.app (letters, digits, _; no reserved words)"),
  themeColor: color,
  splashColor: color,
  orientation: z.enum(ORIENTATIONS),
  versionName: z.string().trim().regex(VERSION_NAME_RE, "versionName must be like 1.0.0"),
  versionCode: intish.pipe(z.number().int().min(1).max(2_100_000_000)),
  pullToRefresh: boolish,
  loader: boolish,
  fullScreenMode: boolish,
  navigationButtons: boolish,
  externalLinksInBrowser: boolish,
  notificationsEnabled: boolish,
};

export const createAppSchema = z.object({
  name: appFields.name,
  websiteUrl: appFields.websiteUrl,
  packageName: z.preprocess((v) => (typeof v === "string" && v.trim() === "" ? undefined : v), appFields.packageName.optional()),
  themeColor: appFields.themeColor.default("#3F51B5"),
  splashColor: z.preprocess((v) => (v === "" ? undefined : v), appFields.splashColor.optional()),
  orientation: appFields.orientation.default("auto"),
  versionName: appFields.versionName.default("1.0.0"),
  versionCode: appFields.versionCode.default(1),
  pullToRefresh: appFields.pullToRefresh.default(true),
  loader: appFields.loader.default(true),
  fullScreenMode: appFields.fullScreenMode.default(false),
  navigationButtons: appFields.navigationButtons.default(false),
  externalLinksInBrowser: appFields.externalLinksInBrowser.default(true),
  notificationsEnabled: appFields.notificationsEnabled.default(false),
});

export const updateAppSchema = z
  .object({
    name: appFields.name.optional(),
    websiteUrl: appFields.websiteUrl.optional(),
    themeColor: appFields.themeColor.optional(),
    splashColor: appFields.splashColor.optional(),
    orientation: appFields.orientation.optional(),
    versionName: appFields.versionName.optional(),
    versionCode: appFields.versionCode.optional(),
    pullToRefresh: appFields.pullToRefresh.optional(),
    loader: appFields.loader.optional(),
    fullScreenMode: appFields.fullScreenMode.optional(),
    navigationButtons: appFields.navigationButtons.optional(),
    externalLinksInBrowser: appFields.externalLinksInBrowser.optional(),
    notificationsEnabled: appFields.notificationsEnabled.optional(),
  })
  .strict();

export type CreateAppInput = z.infer<typeof createAppSchema>;
export type UpdateAppInput = z.infer<typeof updateAppSchema>;

export interface ValidationResult<T> {
  ok: boolean;
  data?: T;
  errors?: Record<string, string>;
}

export function validate<T>(schema: z.ZodType<T>, body: unknown): ValidationResult<T> {
  const r = schema.safeParse(body ?? {});
  if (r.success) return { ok: true, data: r.data };
  const errors: Record<string, string> = {};
  for (const issue of r.error.issues) {
    const key = issue.path.join(".") || "_";
    if (!errors[key]) errors[key] = issue.message;
  }
  return { ok: false, errors };
}

/** PNG magic bytes check (we only accept PNG/JPEG/WebP icons; sharp normalises them to PNG). */
export function sniffImageType(buf: Buffer): "png" | "jpeg" | "webp" | null {
  if (buf.length >= 8 && buf.subarray(0, 8).equals(Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]))) return "png";
  if (buf.length >= 3 && buf[0] === 0xff && buf[1] === 0xd8 && buf[2] === 0xff) return "jpeg";
  if (buf.length >= 12 && buf.toString("ascii", 0, 4) === "RIFF" && buf.toString("ascii", 8, 12) === "WEBP") return "webp";
  return null;
}
