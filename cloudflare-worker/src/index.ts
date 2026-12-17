/**
 * BLE Beacon Evaluator — Cloudflare Worker relay
 * Acts as an edge proxy China→Supabase, using the service-role key (not exposed to clients).
 * Routes:
 *   POST /readings  → supabase beacon_readings
 *   POST /sessions  → supabase test_sessions
 *   GET  /health    → 200 OK
 */
export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    if (request.method === "OPTIONS") {
      return cors(new Response(null, { status: 204 }));
    }

    const url = new URL(request.url);

    if (url.pathname === "/health" && request.method === "GET") {
      return cors(new Response("ok", { status: 200 }));
    }

    if (request.method !== "POST") {
      return cors(new Response("Method not allowed", { status: 405 }));
    }

    const tableMap: Record<string, string> = {
      "/readings": "beacon_readings",
      "/sessions": "test_sessions",
    };
    const table = tableMap[url.pathname];
    if (!table) {
      return cors(new Response("Not found", { status: 404 }));
    }

    let body: unknown;
    try {
      body = await request.json();
    } catch {
      return cors(new Response("Invalid JSON", { status: 400 }));
    }

    const resp = await fetch(
      `${env.SUPABASE_URL}/rest/v1/${table}`,
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "apikey": env.SUPABASE_SERVICE_KEY,
          "Authorization": `Bearer ${env.SUPABASE_SERVICE_KEY}`,
          "Prefer": "return=minimal",
        },
        body: JSON.stringify(body),
      }
    );

    if (!resp.ok) {
      const err = await resp.text();
      return cors(new Response(`Upstream error: ${err}`, { status: resp.status }));
    }

    return cors(new Response(null, { status: 201 }));
  },
};

function cors(r: Response): Response {
  const h = new Headers(r.headers);
  h.set("Access-Control-Allow-Origin", "*");
  h.set("Access-Control-Allow-Headers", "Content-Type, Authorization");
  return new Response(r.body, { status: r.status, headers: h });
}

interface Env {
  SUPABASE_URL: string;
  SUPABASE_SERVICE_KEY: string;
}
