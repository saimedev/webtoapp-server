import dns from "node:dns/promises";
import net from "node:net";
import sharp from "sharp";
import { normaliseIcon } from "./icons.js";

export interface SiteInfo {
  url: string;
  finalUrl: string;
  reachable: boolean;
  status: number | null;
  https: boolean;
  title: string | null;
  siteName: string | null;
  description: string | null;
  themeColor: string | null;
  iconCandidates: string[];
  error: string | null;
  loadMs: number;
}

/** Blocks loopback / link-local (cloud metadata) targets; LAN ranges stay allowed for intranet sites. */
export async function assertFetchable(raw: string): Promise<URL> {
  const u = new URL(raw);
  if (u.protocol !== "http:" && u.protocol !== "https:") throw new Error("Only http(s) URLs");
  const host = u.hostname.replace(/^\[|\]$/g, "");
  const addrs = net.isIP(host) ? [host] : (await dns.lookup(host, { all: true })).map((a) => a.address);
  for (const a of addrs) {
    if (/^(127\.|0\.|169\.254\.)/.test(a) || a === "::1" || a.toLowerCase().startsWith("fe80:") || a === "::") {
      throw new Error("That address is not allowed");
    }
  }
  return u;
}

async function fetchLimited(url: string, maxBytes: number, timeoutMs: number, accept: string) {
  await assertFetchable(url);
  const ctl = new AbortController();
  const t = setTimeout(() => ctl.abort(), timeoutMs);
  try {
    const res = await fetch(url, {
      redirect: "follow",
      signal: ctl.signal,
      headers: {
        "User-Agent": "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36 WebToAppBuilder/1.0",
        Accept: accept,
      },
    });
    const reader = res.body?.getReader();
    const chunks: Uint8Array[] = [];
    let total = 0;
    if (reader) {
      for (;;) {
        const { done, value } = await reader.read();
        if (done) break;
        total += value.length;
        if (total > maxBytes) { await reader.cancel(); break; }
        chunks.push(value);
      }
    }
    return { res, body: Buffer.concat(chunks) };
  } finally {
    clearTimeout(t);
  }
}

function attr(tag: string, name: string): string | null {
  const m = tag.match(new RegExp(`${name}\\s*=\\s*("([^"]*)"|'([^']*)'|([^\\s>]+))`, "i"));
  return m ? (m[2] ?? m[3] ?? m[4] ?? null) : null;
}

function decode(s: string): string {
  return s
    .replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/&quot;/g, '"')
    .replace(/&#39;|&apos;/g, "'").replace(/&#(\d{1,7});/g, (_, n) => { const c = Number(n); return c > 0 && c <= 0x10ffff ? String.fromCodePoint(c) : ""; })
    .replace(/&amp;/g, "&")
    .replace(/\s+/g, " ").trim();
}

function normColor(c: string | null): string | null {
  if (!c) return null;
  const s = c.trim();
  if (/^#[0-9a-f]{6}$/i.test(s)) return s.toUpperCase();
  if (/^#[0-9a-f]{3}$/i.test(s)) return ("#" + s.slice(1).split("").map((x) => x + x).join("")).toUpperCase();
  const rgb = s.match(/^rgba?\((\d+),\s*(\d+),\s*(\d+)/i);
  if (rgb) return "#" + rgb.slice(1, 4).map((n) => Number(n).toString(16).padStart(2, "0")).join("").toUpperCase();
  return null;
}

/** Parses an HTML document for name, colour and icons (exported for tests). */
export function parseHtml(html: string, baseUrl: string) {
  const head = html.slice(0, 300_000);
  const metas = head.match(/<meta\b[^>]*>/gi) ?? [];
  const links = head.match(/<link\b[^>]*>/gi) ?? [];
  const meta = (key: string) => {
    for (const m of metas) {
      const n = (attr(m, "name") ?? attr(m, "property") ?? "").toLowerCase();
      if (n === key) { const c = attr(m, "content"); return c == null ? null : decode(c).trim().slice(0, 300); }
    }
    return null;
  };
  const titleM = head.match(/<title[^>]*>([\s\S]*?)<\/title>/i);
  const icons: { href: string; size: number; rank: number }[] = [];
  let manifest: string | null = null;
  for (const l of links) {
    const rel = (attr(l, "rel") ?? "").toLowerCase();
    const href = attr(l, "href");
    if (!href) continue;
    let abs: string;
    try { abs = new URL(decode(href), baseUrl).toString(); } catch { continue; }
    if (rel.includes("manifest")) manifest = abs;
    if (rel.includes("icon")) {
      const sizes = attr(l, "sizes") ?? "";
      const size = Number.parseInt(sizes.split("x")[0] ?? "0", 10) || (rel.includes("apple") ? 180 : 32);
      const rank = rel.includes("apple-touch") ? 2 : abs.endsWith(".svg") ? 1 : 0;
      icons.push({ href: abs, size, rank });
    }
  }
  icons.sort((a, b) => b.size - a.size || b.rank - a.rank);
  return {
    title: titleM ? decode(titleM[1]).slice(0, 120) : null,
    siteName: meta("og:site_name") ?? meta("application-name") ?? meta("apple-mobile-web-app-title"),
    description: meta("description") ?? meta("og:description"),
    themeColor: normColor(meta("theme-color") ?? meta("msapplication-tilecolor")),
    icons: icons.map((i) => i.href),
    manifest,
  };
}

export async function siteInfo(url: string): Promise<SiteInfo> {
  const t0 = Date.now();
  const out: SiteInfo = {
    url, finalUrl: url, reachable: false, status: null, https: url.startsWith("https://"), title: null, siteName: null,
    description: null, themeColor: null, iconCandidates: [], error: null, loadMs: 0,
  };
  try {
    const { res, body } = await fetchLimited(url, 768 * 1024, 10_000, "text/html,application/xhtml+xml,*/*;q=0.8");
    out.status = res.status;
    out.finalUrl = res.url || url;
    out.https = out.finalUrl.startsWith("https://");
    out.reachable = res.status < 500;
    const p = parseHtml(body.toString("utf8"), out.finalUrl);
    Object.assign(out, { title: p.title, siteName: p.siteName ? decode(p.siteName) : null, description: p.description ? decode(p.description).slice(0, 300) : null, themeColor: p.themeColor });
    const candidates = [...p.icons];
    if (p.manifest) {
      try {
        const m = await fetchLimited(p.manifest, 256 * 1024, 6000, "application/manifest+json,application/json");
        const mj = JSON.parse(m.body.toString("utf8")) as { name?: string; short_name?: string; theme_color?: string; icons?: { src: string; sizes?: string }[] };
        if (!out.siteName && (mj.short_name || mj.name)) out.siteName = (mj.short_name || mj.name)!.slice(0, 50);
        if (!out.themeColor) out.themeColor = normColor(mj.theme_color ?? null);
        const mIcons = (mj.icons ?? [])
          .map((i) => ({ href: new URL(i.src, p.manifest!).toString(), size: Number.parseInt((i.sizes ?? "0").split("x")[0], 10) || 0 }))
          .sort((a, b) => b.size - a.size)
          .map((i) => i.href);
        candidates.unshift(...mIcons);
      } catch { /* manifest optional */ }
    }
    candidates.push(new URL("/apple-touch-icon.png", out.finalUrl).toString());
    out.iconCandidates = [...new Set(candidates)].slice(0, 8);
  } catch (e) {
    out.error = (e as Error).name === "AbortError" ? "Timed out after 10 s" : (e as Error).message;
  }
  out.loadMs = Date.now() - t0;
  return out;
}

/** Downloads the best decodable site icon and returns it as a 512x512 PNG (or null). */
export async function siteIcon(url: string): Promise<Buffer | null> {
  const info = await siteInfo(url);
  for (const c of info.iconCandidates) {
    try {
      const { res, body } = await fetchLimited(c, 2 * 1024 * 1024, 6000, "image/*");
      if (!res.ok || body.length < 64) continue;
      const meta = await sharp(body).metadata();
      if (!meta.width || meta.width < 32) continue;
      return await normaliseIcon(body);
    } catch { /* try next */ }
  }
  return null;
}
