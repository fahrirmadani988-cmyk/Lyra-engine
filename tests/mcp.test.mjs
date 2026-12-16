import test from "node:test";
import assert from "node:assert/strict";
import { createServer } from "node:http";
import mcp from "../api/mcp.mjs";
import { fresh, valid } from "../ui/project.mjs";
import { Client } from "@modelcontextprotocol/sdk/client/index.js";
import { StreamableHTTPClientTransport } from "@modelcontextprotocol/sdk/client/streamableHttp.js";
test("Templates and validation", () => {
  for (const n of ["flat", "empty", "island"]) valid(fresh(n));
  let p = fresh();
  p.objects[0].scale = [1, -1, 1];
  assert.throws(() => valid(p));
});
test("Shared MCP and logs, isolation, approval, revocation", async (t) => {
  let url = process.env.TEST_MCP;
  if (!url) {
    let s = createServer(mcp);
    await new Promise((r) => s.listen(0, "127.0.0.1", r));
    t.after(() => s.close());
    url = "http://127.0.0.1:" + s.address().port + "/mcp";
  }
  const post = async (op, token, body) =>
    fetch(url + "?op=" + op, {
      method: op === "status" ? "GET" : "POST",
      headers: {
        Authorization: "Bearer " + token,
        "Content-Type": "application/json",
      },
      body: op === "status" ? undefined : JSON.stringify(body || {}),
    });
  const pair = async () => {
    const r = await post("pair");
    assert.equal(r.status, 200);
    return (await r.json()).token;
  };
  const k = await pair(),
    k2 = await pair();
  assert.equal((await post("status", "invalid")).status, 401);
  const client = new Client({ name: "test", version: "1" });
  await client.connect(
    new StreamableHTTPClientTransport(new URL(url), {
      requestInit: { headers: { Authorization: "Bearer " + k } },
    }),
  );
  t.after(() => client.close());
  assert.equal((await client.listTools()).tools.length, 5);
  const call = async (name, args = {}) => {
    const r = await client.callTool({ name, arguments: args });
    assert.ok(!r.isError);
    return JSON.parse(r.content[0].text);
  };
  assert.equal((await post("share", k, fresh())).status, 200);
  assert.equal((await call("get_scene")).name, "Pulau Awan");
  const id = (
    await call("propose_object", {
      object: { type: "pine", position: [1, 2, 3] },
    })
  ).id;
  const s = await (await post("status", k)).json();
  assert.equal(s.draft.id, id);
  assert.ok(s.log.some((x) => x.action === "propose_object"));
  assert.ok(!JSON.stringify(s.log).includes(k));
  assert.equal((await (await post("status", k2)).json()).draft, null);
  assert.equal((await post("resolve", k, { id })).status, 200);
  assert.equal((await call("read_log"))[0].action, "resolve");
  for (const key of [k, k2]) {
    assert.equal((await post("revoke", key)).status, 200);
    assert.equal((await post("status", key)).status, 401);
  }
});
