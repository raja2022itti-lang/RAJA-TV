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
  }

  fetch(request) {
    return this.app.fetch(request);
  }
}

export default {
  fetch(request, env) {
    const stub = env.PANEL.get(env.PANEL.idFromName("main"));
    return stub.fetch(request);
  },
};
