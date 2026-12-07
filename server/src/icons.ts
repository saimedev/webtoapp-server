import sharp from "sharp";
import fs from "node:fs";
import path from "node:path";

/** Launcher icon sizes in px per density (48dp legacy icon, 108dp adaptive foreground). */
export const DENSITIES: Record<string, { legacy: number; adaptive: number }> = {
  mdpi: { legacy: 48, adaptive: 108 },
  hdpi: { legacy: 72, adaptive: 162 },
  xhdpi: { legacy: 96, adaptive: 216 },
  xxhdpi: { legacy: 144, adaptive: 324 },
  xxxhdpi: { legacy: 192, adaptive: 432 },
};

function xmlEscape(s: string): string {
  return s.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
}

function contrastText(hex: string): string {
  const n = Number.parseInt(hex.slice(1, 7), 16);
  const r = (n >> 16) & 255, g = (n >> 8) & 255, b = n & 255;
  return 0.299 * r + 0.587 * g + 0.114 * b > 160 ? "#111111" : "#FFFFFF";
}

/** Normalise any uploaded PNG/JPEG/WebP into a 512x512 PNG (transparent padding keeps the aspect ratio). */
export async function normaliseIcon(input: Buffer): Promise<Buffer> {
  return sharp(input, { failOn: "error" })
    .rotate()
    .resize(512, 512, { fit: "contain", background: { r: 0, g: 0, b: 0, alpha: 0 } })
    .png()
    .toBuffer();
}

/** A simple letter icon used when no icon is uploaded: first letter on the theme colour. */
export async function letterIcon(name: string, themeColor: string): Promise<Buffer> {
  const letter = xmlEscape((name.trim()[0] ?? "W").toUpperCase());
  const fg = contrastText(themeColor);
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512">
  <rect width="512" height="512" rx="112" fill="${themeColor.slice(0, 7)}"/>
  <text x="256" y="256" dy="0.35em" text-anchor="middle" font-family="DejaVu Sans, Arial, Helvetica, sans-serif"
        font-weight="700" font-size="290" fill="${fg}">${letter}</text></svg>`;
  return sharp(Buffer.from(svg)).png().toBuffer();
}

async function circle(src: Buffer, size: number): Promise<Buffer> {
  const mask = Buffer.from(`<svg width="${size}" height="${size}"><circle cx="${size / 2}" cy="${size / 2}" r="${size / 2}" fill="#fff"/></svg>`);
  return sharp(src).resize(size, size).composite([{ input: mask, blend: "dest-in" }]).png().toBuffer();
}

/**
 * Writes mipmap-<density>/ic_launcher.png, ic_launcher_round.png and ic_launcher_foreground.png
 * into <resDir>. The adaptive XMLs (mipmap-anydpi-v26) in the template point at these.
 */
export async function writeLauncherIcons(icon512: Buffer, resDir: string): Promise<string[]> {
  const written: string[] = [];
  for (const [density, s] of Object.entries(DENSITIES)) {
    const dir = path.join(resDir, `mipmap-${density}`);
    fs.mkdirSync(dir, { recursive: true });
    const legacy = await sharp(icon512).resize(s.legacy, s.legacy).png().toBuffer();
    fs.writeFileSync(path.join(dir, "ic_launcher.png"), legacy);
    fs.writeFileSync(path.join(dir, "ic_launcher_round.png"), await circle(icon512, s.legacy));
    // Adaptive foreground: icon inside the 66dp-of-108dp safe zone, transparent around it.
    const inner = Math.round(s.adaptive * 0.66);
    const pad = Math.floor((s.adaptive - inner) / 2);
    const fgIcon = await sharp(icon512).resize(inner, inner).png().toBuffer();
    const fg = await sharp({
      create: { width: s.adaptive, height: s.adaptive, channels: 4, background: { r: 0, g: 0, b: 0, alpha: 0 } },
    })
      .composite([{ input: fgIcon, left: pad, top: pad }])
      .png()
      .toBuffer();
    fs.writeFileSync(path.join(dir, "ic_launcher_foreground.png"), fg);
    written.push(dir);
  }
  return written;
}
