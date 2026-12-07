import type { ServerConfig } from "./config.js";
import type { Db } from "./db.js";
import { runBuild } from "./builder.js";

/** SQLite-backed job queue: builds are rows with status QUEUED; N workers claim them in order. */
export class BuildQueue {
  private running = 0;
  private timer: NodeJS.Timeout | null = null;
  private stopped = false;

  constructor(
    private readonly cfg: ServerConfig,
    private readonly db: Db,
    private readonly runner: typeof runBuild = runBuild,
  ) {}

  start(): void {
    const n = this.db.failInterruptedBuilds();
    if (n) console.log(`[queue] marked ${n} interrupted build(s) as FAILED`);
    this.timer = setInterval(() => this.kick(), 3000);
    this.kick();
  }

  stop(): void {
    this.stopped = true;
    if (this.timer) clearInterval(this.timer);
  }

  get active(): number {
    return this.running;
  }

  kick(): void {
    while (!this.stopped && this.running < this.cfg.workers) {
      const build = this.db.claimNextBuild();
      if (!build) return;
      this.running++;
      console.log(`[queue] build ${build.id} started (app ${build.app_id})`);
      this.runner(this.cfg, this.db, build)
        .then(() => {
          this.db.updateBuild(build.id, { status: "SUCCESS", finished_at: this.db.now() });
          console.log(`[queue] build ${build.id} SUCCESS`);
        })
        .catch((e: Error) => {
          this.db.updateBuild(build.id, { status: "FAILED", error_message: e.message.slice(0, 500), finished_at: this.db.now() });
          console.log(`[queue] build ${build.id} FAILED: ${e.message}`);
        })
        .finally(() => {
          this.running--;
          setImmediate(() => this.kick());
        });
    }
  }
}
