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
    // Every 30 minutes: lines refreshed from the servers; libraries searched (each server every 3 hours).
    if ((await this.ctx.storage.getAlarm()) == null) await this.ctx.storage.setAlarm(Date.now() + 30 * 60_000);
    return this.app.fetch(request);
  }

  async alarm() {
    try {
      await this.app.checkLibraries();
      // Expiry dates and device counts kept fresh from the servers.
      await this.app.refreshLines(60);
      // Arabic names for the Mudarraj schedule, a batch each time.
      await this.app.learnScheduleNames();
      // The newest titles of each server, once an hour, for the WhatsApp posters.
      await this.app.freshTitles().catch(() => {});
    } finally {
      await this.ctx.storage.setAlarm(Date.now() + 30 * 60_000);
    }
  }
}

export default {
  fetch(request, env) {
    const stub = env.PANEL.get(env.PANEL.idFromName("main"));
    return stub.fetch(request);
  },
};
