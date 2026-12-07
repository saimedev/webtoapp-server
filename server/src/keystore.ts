import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import { javaBin, run } from "./tools.js";

export interface KeystoreInfo {
  file: string;
  alias: string;
  password: string;
}

/** Characters that are safe in env vars, Gradle and keytool on every OS. */
export function randomPassword(len = 24): string {
  const abc = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
  const bytes = crypto.randomBytes(len);
  return Array.from(bytes, (b) => abc[b % abc.length]).join("");
}

function dnameEscape(s: string): string {
  return s.replace(/[\\,=+<>#;"]/g, (c) => `\\${c}`).slice(0, 60) || "WebToApp";
}

/**
 * Creates a PKCS12 keystore once per app with keytool. Passwords are passed through
 * environment variables (-storepass:env) so they never show up in the process list.
 */
export async function ensureKeystore(
  javaHome: string,
  file: string,
  alias: string,
  password: string,
  appName: string,
  log: (l: string) => void,
): Promise<KeystoreInfo> {
  if (fs.existsSync(file)) return { file, alias, password };
  fs.mkdirSync(path.dirname(file), { recursive: true });
  log(`Generating a new signing keystore (${path.basename(file)}, alias ${alias}) ...`);
  const env = { ...process.env, W2A_KS_PASS: password };
  const res = await run(
    javaBin(javaHome, "keytool"),
    [
      "-genkeypair", "-noprompt",
      "-keystore", file,
      "-storetype", "PKCS12",
      "-alias", alias,
      "-keyalg", "RSA", "-keysize", "2048",
      "-validity", "10000",
      "-storepass:env", "W2A_KS_PASS",
      "-keypass:env", "W2A_KS_PASS",
      "-dname", `CN=${dnameEscape(appName)}, OU=Apps, O=WebToApp Builder, C=US`,
    ],
    { env, timeoutMs: 120_000, onLine: (l) => l.trim() && log(`[keytool] ${l}`) },
  );
  if (res.code !== 0 || !fs.existsSync(file)) {
    throw new Error(`keytool failed (exit ${res.code}). Is JAVA_HOME set to a JDK 17+?`);
  }
  return { file, alias, password };
}
