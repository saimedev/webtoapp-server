import fs from "node:fs";
import http from "node:http";
import https from "node:https";
import os from "node:os";
import path from "node:path";
import { loadConfig } from "./config.js";
import { Db } from "./db.js";
import { BuildQueue } from "./queue.js";
import { createServerApp, VERSION } from "./api.js";
import { javaBin } from "./tools.js";

const cfg = loadConfig();
fs.mkdirSync(cfg.dataDir, { recursive: true });
const db = new Db(path.join(cfg.dataDir, "webtoapp.db"));
const queue = new BuildQueue(cfg, db);
const app = createServerApp(db, cfg, queue);

function warnings(): string[] {
  const w: string[] = [];
  if (!cfg.androidHome) w.push("ANDROID_HOME is not set: Gradle builds will fail unless the SDK is found another way.");
  else if (!fs.existsSync(cfg.androidHome)) w.push(`ANDROID_HOME does not exist: ${cfg.androidHome}`);
  if (cfg.javaHome && !fs.existsSync(javaBin(cfg.javaHome, "keytool"))) w.push(`keytool not found under JAVA_HOME: ${cfg.javaHome}`);
  if (!cfg.javaHome) w.push("JAVA_HOME is not set: using java/keytool from PATH.");
  if (!fs.existsSync(path.join(cfg.templateDir, "app", "build.gradle.kts"))) w.push(`Template project missing: ${cfg.templateDir}`);
  if (!cfg.adminApiKey) w.push("ADMIN_API_KEY is not set (only device tokens can call the API).");
  return w;
}

const useTls = !!(cfg.tlsCert && cfg.tlsKey);
const server = useTls
  ? https.createServer({ cert: fs.readFileSync(cfg.tlsCert), key: fs.readFileSync(cfg.tlsKey) }, app)
  : http.createServer(app);

server.listen(cfg.port, cfg.host, () => {
  const scheme = useTls ? "https" : "http";
  console.log(`WebToApp build server ${VERSION} listening on ${scheme}://${cfg.host}:${cfg.port}`);
  const lan = Object.values(os.networkInterfaces())
    .flat()
    .filter((i) => i && i.family === "IPv4" && !i.internal)
    .map((i) => `${scheme}://${i!.address}:${cfg.port}`);
  if (lan.length) console.log(`LAN address(es) for the phone app: ${lan.join("  ")}`);
  console.log(`data: ${cfg.dataDir}\ntemplate: ${cfg.templateDir}\nANDROID_HOME: ${cfg.androidHome || "(unset)"}\nJAVA_HOME: ${cfg.javaHome || "(unset)"}\nworkers: ${cfg.workers}`);
  for (const w of warnings()) console.warn(`WARNING: ${w}`);
  queue.start();
});

const shutdown = () => {
  console.log("Shutting down ...");
  queue.stop();
  server.close(() => process.exit(0));
  setTimeout(() => process.exit(0), 3000).unref();
};
process.on("SIGINT", shutdown);
process.on("SIGTERM", shutdown);
