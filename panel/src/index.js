// Cloudflare entry (raja-tv worker): every request goes to the one Durable Object that holds the panel database.
import { DurableObject } from "cloudflare:workers";
import { PanelApp } from "./app.js";

export class Panel extends DurableObject {
  constructor(ctx, env) {
    super(ctx, env);
    const sql = ctx.storage.sql;
    const db = {
      all: (q, ...args) => sql.exec(q, ...args).toArray(),
      one: (q, ...args) => sql.exec(q, ...args).toArray()[0] ?? null,
    };
    this.app = new PanelApp(db, env);
    this.ctx = ctx;
  }

  async fetch(request) {
    // Every 3 hours the servers' libraries are searched for what the customers asked for.
    if ((await this.ctx.storage.getAlarm()) == null) await this.ctx.storage.setAlarm(Date.now() + 3 * 3600_000);
    return this.app.fetch(request);
  }

  async alarm() {
    try {
      await this.app.checkLibraries();
    } finally {
      await this.ctx.storage.setAlarm(Date.now() + 3 * 3600_000);
    }
  }
}

export default {
  fetch(request, env) {
    const stub = env.PANEL.get(env.PANEL.idFromName("main"));
    return stub.fetch(request);
  },
};
