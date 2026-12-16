import { fresh, roles } from "../ui/project.mjs";
import fs from "node:fs";
import test from "node:test";
import assert from "node:assert/strict";
test("The sample level can be completed with two jumps", () => {
  let result = 0;
  let { exports: w } = new WebAssembly.Instance(
    new WebAssembly.Module(fs.readFileSync("web/kernel.wasm")),
  );
  let p = fresh();
  w.lyra_reset(p.gravity, p.speed, p.jump);
  for (let o of p.objects) {
    let h = {
      fox: [0.4, 0.7, 0.35],
      gate: [1.08, 1.4, 0.455],
      crystal: [0.415, 0.5, 0.415],
    }[o.type] || [0.5, 0.5, 0.5];
    const pos = [...o.pos];
    if (o.type === "gate") pos[1] += 1.4 * o.scale[1];
    w.lyra_spawn(
      Object.keys(roles).indexOf(o.role),
      ...pos,
      ...h.map((v, i) => v * o.scale[i]),
    );
  }
  for (let [n, x, z, j] of [
    [5, 0, 0, 0],
    [5, 1, -1, 0],
    [27, 1, 0, 0],
    [36, 1, 0, 1],
    [10, 1, -1, 0],
    [9, 1, 0, 0],
    [26, 1, -0.43, 1],
    [16, 1, 0, 0],
    [20, 0, -1, 0],
    [6, 0, 0, 0],
  ]) {
    let e = 0;
    for (let i = 0; i < n; i++) e |= w.lyra_tick(x, z, i === 0 ? j : 0);
    result |= e;
  }

  assert.equal(w.lyra_read(3, 4), 3);
  assert.equal(result, 11);
});
