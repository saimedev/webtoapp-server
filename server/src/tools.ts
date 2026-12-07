import { spawn } from "node:child_process";
import fs from "node:fs";
import path from "node:path";

export const IS_WIN = process.platform === "win32";

export function javaBin(javaHome: string, tool: string): string {
  const exe = IS_WIN ? `${tool}.exe` : tool;
  return javaHome ? path.join(javaHome, "bin", exe) : exe;
}

/** Latest installed build-tools dir (for apksigner), or null. */
export function latestBuildTools(androidHome: string): string | null {
  if (!androidHome) return null;
  const dir = path.join(androidHome, "build-tools");
  if (!fs.existsSync(dir)) return null;
  const versions = fs
    .readdirSync(dir)
    .filter((v) => /^\d+\.\d+\.\d+/.test(v))
    .sort((a, b) => a.localeCompare(b, undefined, { numeric: true }));
  return versions.length ? path.join(dir, versions[versions.length - 1]) : null;
}

export interface RunResult {
  code: number | null;
  timedOut: boolean;
}

/**
 * Spawn a process, stream stdout/stderr to onLine, kill the whole tree on timeout.
 * `.bat`/`.cmd` files on Windows are started through cmd.exe (Node refuses to spawn them directly).
 */
export function run(
  cmd: string,
  args: string[],
  opts: { cwd?: string; env?: NodeJS.ProcessEnv; timeoutMs?: number; onLine?: (line: string) => void },
): Promise<RunResult> {
  return new Promise((resolve) => {
    let file = cmd;
    let argv = args;
    if (IS_WIN && /\.(bat|cmd)$/i.test(cmd)) {
      file = process.env.ComSpec || "cmd.exe";
      // Same convention Node uses for shell:true: /s strips exactly one pair of outer quotes.
      const line = [cmd, ...args].map((a) => (/[\s"&|<>^()]/.test(a) ? `"${a.replace(/"/g, '""')}"` : a)).join(" ");
      argv = ["/d", "/s", "/c", `"${line}"`];
    }
    const child = spawn(file, argv, {
      cwd: opts.cwd,
      env: opts.env ?? process.env,
      detached: !IS_WIN,
      windowsHide: true,
      windowsVerbatimArguments: IS_WIN && file !== cmd,
    });
    let timedOut = false;
    let buf = "";
    const emit = (chunk: Buffer) => {
      buf += chunk.toString("utf8");
      const lines = buf.split(/\r?\n/);
      buf = lines.pop() ?? "";
      for (const l of lines) opts.onLine?.(l);
    };
    child.stdout?.on("data", emit);
    child.stderr?.on("data", emit);
    const timer = opts.timeoutMs
      ? setTimeout(() => {
          timedOut = true;
          killTree(child.pid);
        }, opts.timeoutMs)
      : null;
    child.on("error", (err) => {
      opts.onLine?.(`[spawn error] ${err.message}`);
    });
    child.on("close", (code) => {
      if (timer) clearTimeout(timer);
      if (buf) opts.onLine?.(buf);
      resolve({ code, timedOut });
    });
  });
}

export function killTree(pid: number | undefined): void {
  if (!pid) return;
  try {
    if (IS_WIN) spawn("taskkill", ["/pid", String(pid), "/T", "/F"], { windowsHide: true });
    else process.kill(-pid, "SIGKILL");
  } catch {
    /* already gone */
  }
}
