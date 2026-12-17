import { McpServer } from "@modelcontextprotocol/sdk/server/mcp.js";
import { StreamableHTTPServerTransport } from "@modelcontextprotocol/sdk/server/streamableHttp.js";
import { z } from "zod";
import { getCache } from "@vercel/functions";
import { randomBytes, createHash } from "node:crypto";
import {
  object,
  library,
  roles,
  effects,
  valid,
  fresh,
} from "../ui/project.mjs";
const mem = new Map();
function cache() {
  if (process.env.VERCEL) {
    const backend = getCache({ namespace: "lyra-v1" });
    // A successful write can precede visibility in the next function invocation.
    // Confirm the value before acknowledging a tool call or a revocation.
    return {
      get: (k) => backend.get(k),
      delete: (k) => backend.delete(k),
      async set(k, value, options) {
        await backend.set(k, value, options);
        const encoded = JSON.stringify(value);
        // The store is replicated. Give other workers time to see updates too.
        const grace = k.endsWith(":revoked") ? 1000 : k.endsWith(":log") ? 420 : 280;
        for (const delay of [grace, 150, 300, 450]) {
          await new Promise((resolve) => setTimeout(resolve, delay));
          const actual = await backend.get(k);
          if (JSON.stringify(actual) === encoded) return;
          if (k.endsWith(":log") && Array.isArray(actual) &&
              actual.some((row) => row.at === value[0].at && row.action === value[0].action)) return;
        }
        throw Error("Penyimpanan belum dikonfirmasi");
      },
    };
  }
  return {
    get: (k) => mem.get(k),
    set: (k, v) => {
      if (mem.size > 500) mem.delete(mem.keys().next().value);
      mem.set(k, v);
    },
    delete: (k) => mem.delete(k),
  };
}
const hash = (s) => createHash("sha256").update(s).digest("hex");
const json = (res, status, value) => {
  res.setHeader("Content-Type", "application/json");
  res.writeHead(status);
  res.end(JSON.stringify(value));
};
const names = [
  "list_prefabs",
  "get_scene",
  "propose_scene",
  "propose_object",
  "read_log",
];
const vector = (a, b) => z.array(z.number().min(a).max(b)).length(3);
const entity = z.object({
  type: z.enum(Object.keys(library)),
  name: z.string().trim().min(1).max(48).optional(),
  position: vector(-500, 500),
  rotation: vector(-36000, 36000).optional(),
  scale: vector(0.05, 100).optional(),
  color: z
    .string()
    .regex(/^#[0-9a-fA-F]{6}$/)
    .optional(),
  role: z.enum(Object.keys(roles)).optional(),
  effect: z.enum(Object.keys(effects)).optional(),
});
function make(x) {
  let o = object(x.type, x.position, x.scale, x.name, x.color);
  o.role = x.role ?? o.role;
  o.fx = x.effect ?? o.fx;
  o.rot = x.rotation ?? o.rot;
  return o;
}
const answer = (value) => ({
  content: [{ type: "text", text: JSON.stringify(value) }],
});
function build(get, put) {
  const server = new McpServer({ name: "lyra-engine", version: "0.1.0" });
  function tool(name, description, inputSchema, fn, readOnlyHint = true) {
    server.registerTool(
      name,
      {
        description,
        inputSchema,
        annotations: {
          readOnlyHint,
          destructiveHint: false,
          openWorldHint: false,
        },
      },
      async (args) => answer(await fn(args)),
    );
  }
  tool(
    "list_prefabs",
    "Daftar jenis objek, komponen dan efek Lyra.",
    {},
    () => ({ library, roles, effects }),
  );
  tool(
    "get_scene",
    "Baca salinan terakhir yang dibagikan pemilik melalui editor.",
    {},
    async () =>
      (await get("scene")) || { message: "Belum ada salinan yang dibagikan." },
  );
  tool(
    "read_log",
    "Baca 30 aktivitas terakhir untuk kode ini.",
    {},
    async () => (await get("log")) || [],
  );
  async function stage(mode, project) {
    valid(project);
    if (await get("draft"))
      throw Error("Tinjau usulan sebelumnya di editor dahulu.");
    const id = randomBytes(8).toString("hex");
    await put("draft", { id, mode, project });
    return {
      id,
      count: project.objects.length,
      review: "Buka MCP di Lyra untuk meninjau dan menerapkan.",
    };
  }
  tool(
    "propose_scene",
    "Usulkan penggantian level untuk ditinjau editor. Sumbu Y atas. Balok dan pulau memakai ukuran penuh. Posisi pemain adalah pusat tubuh.",
    {
      name: z.string().trim().min(1).max(48),
      objects: z.array(entity).min(1).max(80),
    },
    (x) =>
      stage("replace", {
        ...fresh("empty"),
        name: x.name,
        objects: x.objects.map(make),
      }),
    false,
  );
  tool(
    "propose_object",
    "Usulkan satu objek baru. Pemilik harus menyetujui sebelum objek masuk ke proyek.",
    { object: entity },
    (x) => stage("add", { ...fresh("empty"), objects: [make(x.object)] }),
    false,
  );
  return server;
}
export default async function mcp(req, res) {
  const site = req.headers.origin,
    start = Date.now();
  res.setHeader("Cache-Control", "no-store");
  if (
    site &&
    ![
      "https://lyra-engine.vercel.app",
      "https://lyra-engine-studio.vercel.app",
      "https://lyra.invalid",
      "null",
    ].includes(site) &&
    !(process.env.VERCEL !== "1" && /^http:\/\/127\.0\.0\.1:\d+$/.test(site))
  )
    return json(res, 403, { error: "Origin" });
  if (site) res.setHeader("Access-Control-Allow-Origin", site);
  res.setHeader(
    "Access-Control-Allow-Headers",
    "Content-Type,Authorization,Accept,MCP-Protocol-Version",
  );
  res.setHeader("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
  if (req.method === "OPTIONS") return res.writeHead(204).end();
  if (+req.headers["content-length"] > 131072)
    return json(res, 413, { error: "Terlalu besar" });
  const op = new URL(
    req.url,
    "https://lyra-engine.vercel.app",
  ).searchParams.get("op");
  try {
    const c = cache();
    if (op === "pair" && req.method === "POST") {
      const token = randomBytes(24).toString("hex");
      const expires = start + 86400000;
      await c.set(hash(token) + ":valid", expires, { ttl: 86400 });
      return json(res, 200, { token, expires });
    }
    const token = /^Bearer ([0-9a-f]{48})$/.exec(
      req.headers.authorization || "",
    )?.[1];
    const key = token ? hash(token) + ":" : "";
    const get = (k) => c.get(key + k),
      put = (k, v) => c.set(key + k, v, { ttl: 3600 });
    const [validUntil, revoked] = key
      ? await Promise.all([get("valid"),get("revoked")]) : [0,true];
    if (!key || revoked || !(validUntil > start)) {
      res.setHeader("WWW-Authenticate", "Bearer");
      return json(res, 401, { error: "Kode tidak aktif" });
    }
    if (op === "status" && req.method === "GET") {
      const [log, draft] = await Promise.all([get("log"), get("draft")]);
      return json(res, 200, { log: log || [], draft: draft || null });
    }
    if (req.method !== "POST")
      return res.writeHead(405, { Allow: "POST" }).end();
    let body = req.body;
    if (body === undefined) {
      let buf = [],
        size = 0;
      for await (const chunk of req) {
        size += chunk.length;
        if (size > 131072) return json(res, 413, {});
        buf.push(chunk);
      }
      try {
        body = JSON.parse(Buffer.concat(buf).toString() || "{}");
      } catch {
        return json(res, 400, { error: "JSON" });
      }
    }
    if (op === "revoke") {
      await Promise.all([
        c.set(key+"revoked",true,{ttl:86400}),
        c.set(key+"valid",-1,{ttl:86400})
      ]);
      await Promise.all(
        ["log", "draft", "scene"].map((k) => c.delete(key + k)),
      );
      return json(res, 200, { ok: true });
    }
    let logged = false;
    async function record(ok) {
      if (logged) return;
      logged = true;
      const action =
        op === "share"
          ? "share"
          : op === "resolve"
            ? "resolve"
            : body?.method === "tools/call" && names.includes(body.params?.name)
              ? body.params.name
              : [
                    "tools/list",
                    "initialize",
                    "notifications/initialized",
                    "ping",
                  ].includes(body?.method)
                ? body.method
                : "other";
      const row = { action, ok, at: start, ms: Date.now() - start };
      await put("log", [row, ...((await get("log")) || [])].slice(0, 30));
    }
    if (op === "share") {
      try {
        valid(body);
      } catch {
        return json(res, 400, { error: "Scene tidak valid" });
      }
      await put("scene", body);
      await record(true);
      return json(res, 200, { ok: true });
    }
    if (op === "resolve") {
      const draft = await get("draft");
      if (!draft || draft.id !== body?.id)
        return json(res, 409, { error: "Usulan sudah berubah" });
      await put("draft", false);
      await record(true);
      return json(res, 200, { ok: true });
    }
    if (op) return json(res, 400, { error: "Operasi tidak ada" });
    const server = build(get, put);
    const transport = new StreamableHTTPServerTransport({
      sessionIdGenerator: undefined,
      enableJsonResponse: true,
    });
    const send = transport.send.bind(transport);
    transport.send = async (msg, ...args) => {
      if ("id" in msg) await record(!msg.error && !msg.result?.isError);
      return send(msg, ...args);
    };
    if (body?.method === "notifications/initialized") await record(true);
    res.once("close", () => server.close().catch(() => {}));
    await server.connect(transport);
    await transport.handleRequest(req, res, body);
    await record(res.statusCode < 400);
  } catch {
    if (!res.headersSent)
      return json(res, 503, { error: "Layanan sementara tidak tersedia" });
    res.end();
  }
}
