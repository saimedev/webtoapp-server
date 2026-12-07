import crypto from "node:crypto";
import type { NextFunction, Request, Response } from "express";
import type { Db } from "./db.js";
import type { ServerConfig } from "./config.js";

export interface Principal {
  ownerId: string;
  isAdmin: boolean;
}

declare module "express-serve-static-core" {
  interface Request {
    principal?: Principal;
  }
}

export function sha256(s: string): string {
  return crypto.createHash("sha256").update(s).digest("hex");
}

export function newId(prefix: string): string {
  return `${prefix}_${crypto.randomBytes(9).toString("base64url")}`;
}

export function newToken(): string {
  return `w2a_${crypto.randomBytes(32).toString("base64url")}`;
}

function safeEqual(a: string, b: string): boolean {
  const ab = Buffer.from(a);
  const bb = Buffer.from(b);
  return ab.length === bb.length && crypto.timingSafeEqual(ab, bb);
}

function bearer(req: Request): string {
  const h = req.header("authorization") ?? "";
  const m = h.match(/^Bearer\s+(.+)$/i);
  if (m) return m[1].trim();
  return (req.header("x-api-key") ?? "").trim();
}

/**
 * Two ways in (no passwords anywhere):
 *  - ADMIN_API_KEY from the server env (sees every app), sent as Bearer or X-API-Key.
 *  - Device token issued by POST /v1/auth/device (only its own apps). Only the SHA-256 of the token is stored.
 */
export function authMiddleware(db: Db, cfg: ServerConfig) {
  return (req: Request, res: Response, next: NextFunction) => {
    const token = bearer(req);
    if (!token) {
      res.status(401).json({ error: "unauthorized", message: "Missing Authorization: Bearer <token>" });
      return;
    }
    if (cfg.adminApiKey && safeEqual(token, cfg.adminApiKey)) {
      req.principal = { ownerId: "admin", isAdmin: true };
      return next();
    }
    const dev = db.deviceByTokenHash(sha256(token));
    if (!dev) {
      res.status(401).json({ error: "unauthorized", message: "Invalid token" });
      return;
    }
    req.principal = { ownerId: dev.id, isAdmin: false };
    next();
  };
}

export function registrationAllowed(cfg: ServerConfig, provided: string | undefined): boolean {
  if (!cfg.registrationSecret) return true;
  return !!provided && safeEqual(provided, cfg.registrationSecret);
}
