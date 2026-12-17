import * as T from "three";
import { mergeGeometries } from "three/addons/utils/BufferGeometryUtils.js";
const geometry = new Map(),
  materials = new Map();
const cube = new T.BoxGeometry(),
  rock = new T.DodecahedronGeometry(0.5),
  diamond = new T.OctahedronGeometry(0.5);
const mat = (c) => {
  if (!materials.has(c))
    materials.set(
      c,
      new T.MeshStandardMaterial({
        color: c,
        flatShading: true,
        roughness: 0.85,
      }),
    );
  return materials.get(c);
};
const cyl = (a, b, n = 10) => {
  const k = [a, b, n].join();
  if (!geometry.has(k)) geometry.set(k, new T.CylinderGeometry(a, b, 1, n));
  return geometry.get(k);
};
function tint(color, k) {
  return "#" + new T.Color(color).multiplyScalar(k).getHexString();
}
// Batch the static parts of each prefab to keep mobile draw calls low.
function batch(g) {
  const parts = g.children.filter((o) => o.isMesh);
  if (!parts.length) return;
  const a = parts.map((o) => {
    o.updateMatrix();
    const geo = o.geometry.index
      ? o.geometry.toNonIndexed()
      : o.geometry.clone();
    geo.deleteAttribute("uv");
    geo.applyMatrix4(o.matrix);
    let c = o.material.color,
      buffer = new Float32Array(geo.attributes.position.count * 3);
    for (let i = 0; i < buffer.length; i += 3) c.toArray(buffer, i);
    geo.setAttribute("color", new T.BufferAttribute(buffer, 3));
    return geo;
  });
  const mesh = new T.Mesh(mergeGeometries(a), batchMat);
  mesh.castShadow = mesh.receiveShadow = true;
  g.remove(...parts);
  g.add(mesh);
  a.forEach((i) => i.dispose());
}
const batchMat = new T.MeshStandardMaterial({
  vertexColors: true,
  flatShading: true,
  roughness: 0.82,
});
const cache = new Map();
export function model(type, c) {
  const key = type + c;
  if (cache.has(key)) return cache.get(key).clone();
  const g = new T.Group();
  let group = g;
  const put = (geo, col, x, y, z, w, h, d, r = 0) => {
    const o = new T.Mesh(geo, mat(col));
    o.position.set(x, y, z);
    o.scale.set(w, h, d);
    o.rotation.z = r;
    o.castShadow = o.receiveShadow = true;
    group.add(o);
    return o;
  };
  const box = (...a) => put(cube, ...a),
    wood = "#694433",
    cream = "#fff1cb",
    ink = "#283346";
  const cone = (color, x, y, z, w, h, s = 0, n = 8) =>
    put(cyl(s, 0.5, n), color, x, y, z, w, h, w);
  const rnd = (i) => Math.abs(Math.sin(i * 5.721) * 381.18) % 1;
  if (type === "island") {
    // Chamfer the corners without distorting the square landing area.
    const slab = (y, h, w, col, b) => {
      const pts = [
        [-0.42, -0.5],
        [0.42, -0.5],
        [0.5, -0.42],
        [0.5, 0.42],
        [0.42, 0.5],
        [-0.42, 0.5],
        [-0.5, 0.42],
        [-0.5, -0.42],
      ];
      const arr = [];
      for (let i = 0; i < 8; i++) {
        let j = (i + 1) % 8;
        const v = (i, Y, f) => [pts[i][0] * f, Y, pts[i][1] * f],
          a = v(i, 0.5, 1),
          z = v(j, 0.5, 1),
          d = v(i, -0.5, b),
          e = v(j, -0.5, b);
        arr.push(
          0,
          0.5,
          0,
          ...z,
          ...a,
          0,
          -0.5,
          0,
          ...d,
          ...e,
          ...a,
          ...z,
          ...d,
          ...d,
          ...z,
          ...e,
        );
      }
      const geo = new T.BufferGeometry();
      geo.setAttribute("position", new T.Float32BufferAttribute(arr, 3));
      geo.computeVertexNormals();
      put(geo, col, 0, y, 0, w, h, w);
    };
    slab(0.38, 0.24, 1, c, 0.99);
    slab(0.14, 0.25, 0.985, "#92634c", 0.93);
    slab(-0.31, 0.68, 0.93, "#695365", 0.78);
    slab(-1, 0.75, 0.72, "#504962", 0.56);
    for (let i = 0; i < 19; i++) {
      const a = i * 2.4,
        r = 0.15 + 0.25 * rnd(i + 88);
      put(
        rock,
        i % 2 ? "#615069" : "#504661",
        Math.cos(a) * r,
        -0.63 - rnd(i) * 0.5,
        Math.sin(a) * r,
        0.28,
        0.5 + 1.3 * rnd(i + 7),
        0.3,
      ).rotation.y = a;
    }
    for (let i = 0; i < 58; i++) {
      let x = rnd(i + 17) - 0.5,
        z = rnd(i + 9) - 0.5;
      if (Math.abs(x) + Math.abs(z) > 0.86) continue;
      if (i % 3 === 0)
        box(tint(c, 1.18), x, 0.501, z, 0.04, 0.003, 0.023).rotation.y =
          i * 0.9;
      else {
        const h = 0.05 + rnd(i) * 0.13;
        box(
          i % 4 ? tint(c, 0.72) : "#ffdb84",
          x,
          0.5 + h / 2,
          z,
          0.009,
          h,
          0.009,
          0.24,
        );
        if (i % 7 === 0) box("#ffecac", x, 0.5 + h, z, 0.023, 0.07, 0.021);
      }
    }
  } else if (type === "fox") {
    const orange = c;
    box(orange, 0, -0.09, 0, 0.52, 0.65, 0.51);
    box(cream, 0, -0.08, 0.238, 0.35, 0.42, 0.065);
    box(orange, 0, 0.305, 0.025, 0.81, 0.58, 0.65);
    box(cream, 0, 0.16, 0.37, 0.58, 0.23, 0.21);
    box(ink, 0, 0.23, 0.487, 0.16, 0.11, 0.08);
    box("#3f716b", 0, 0.007, 0, 0.64, 0.126, 0.6);
    for (let d of [-1, 1]) {
      box(orange, d * 0.288, 0.62, 0, 0.224, 0.28, 0.215, d * -0.11);
      box(ink, d * 0.298, 0.665, 0.112, 0.117, 0.148, 0.025);
      box(ink, d * 0.215, 0.356, 0.36, 0.086, 0.122, 0.046);
      box("#ffffff", d * 0.21, 0.391, 0.386, 0.032, 0.034, 0.012);
      box(wood, d * 0.156, -0.526, 0.02, 0.21, 0.31, 0.238);
      box(ink, d * 0.156, -0.6, 0.049, 0.213, 0.162, 0.286);
      box(orange, d * 0.29, -0.2, 0.036, 0.157, 0.31, 0.23, d * 0.21);
    }
    box(orange, 0, -0.16, -0.48, 0.26, 0.26, 0.56).rotation.x = 0.54;
    box(cream, 0, 0.016, -0.76, 0.25, 0.246, 0.25).rotation.x = 0.54;
  } else if (type === "pine") {
    cone(wood, 0, 0.66, 0, 0.32, 1.32, 0.39);
    for (let i = 0; i < 3; i++)
      cone(
        tint(c, 0.72 + i * 0.34),
        0,
        1.18 + i * 0.59,
        0,
        1.64 - i * 0.31,
        1.57,
        0,
        7,
      ).rotation.y = i * 1.36;
  } else if (type === "bush" || type === "stone") {
    for (let d = -1; d <= 1; d++)
      put(
        rock,
        tint(c, 1 + d * 0.17),
        d * 0.32,
        0.22,
        d * 0.12,
        0.77,
        d === 0 ? 0.95 : 0.61,
        0.68,
      ).rotation.y = d * 0.7;
    if (type === "bush")
      for (let i = 0; i < 6; i++)
        box(
          i % 2 ? "#ffc092" : "#ffebac",
          rnd(i) * 0.9 - 0.42,
          0.47 + rnd(i + 3) * 0.16,
          rnd(i + 5) * 0.5 - 0.25,
          0.09,
          0.106,
          0.09,
        );
  } else if (type === "gate") {
    for (const d of [-1, 1]) {
      box(ink, d * 0.9, 1.05, 0, 0.32, 2.1, 0.48);
      box(c, d * 0.9, 1.15, 0.25, 0.1, 1.7, 0.04);
      box("#5a657b", d * 0.9, 0.22, 0, 0.57, 0.44, 0.64);
      box(ink, d * 0.47, 2.32, 0, 1.31, 0.32, 0.47, -d * 0.5);
      box(c, d * 0.47, 2.28, 0.245, 1.17, 0.082, 0.025, -d * 0.5);
    }
    put(diamond, c, 0, 2.66, 0, 0.69, 0.9, 0.64);
    box("#b6ffea", 0, 0.06, 0, 1.65, 0.12, 0.82);
    for (let i = 0; i < 9; i++)
      box(
        c,
        (rnd(i) - 0.5) * 1.4,
        0.26 + rnd(i + 2) * 1.6,
        0,
        0.05,
        0.075,
        0.05,
        i,
      );
  } else if (type === "windmill") {
    cone("#ffebcb", 0, 1.21, 0, 1.55, 2.42, 0.36, 12);
    cone(wood, 0, 0.095, 0, 1.61, 0.19, 0.5);
    cone(c, 0, 2.9, 0, 1.6, 1.11, 0, 12);
    box(wood, 0, 0.48, 0.72, 0.5, 0.96, 0.16);
    box(ink, 0.611, 1.25, 0.16, 0.088, 0.44, 0.28);
    for (let d of [-1, 1]) box(ink, 0.34 * d, 1.24, 0.557, 0.18, 0.27, 0.097);
    const rotor = new T.Group();
    rotor.name = "rotor";
    rotor.position.set(0, 2.39, 0.8);
    g.add(rotor);
    group = rotor;
    for (let i = 0; i < 4; i++) {
      const a = (i * Math.PI) / 2;
      box(
        wood,
        -Math.sin(a) * 0.9,
        Math.cos(a) * 0.9,
        0,
        0.087,
        1.84,
        0.079,
        a,
      );
      box(
        cream,
        -Math.sin(a) * 1.16 + 0.15 * Math.cos(a),
        Math.cos(a) * 1.16 + 0.15 * Math.sin(a),
        0,
        0.28,
        1.14,
        0.042,
        a,
      );
      box(
        c,
        -Math.sin(a) * 1.72 + 0.15 * Math.cos(a),
        Math.cos(a) * 1.72 + 0.15 * Math.sin(a),
        0,
        0.28,
        0.1,
        0.044,
        a,
      );
    }
    put(rock, wood, 0, 0, 0.05, 0.38, 0.38, 0.38);
    batch(rotor);
  } else if (type === "crystal") {
    put(diamond, c, 0, 0, 0, 0.66, 1.16, 0.66);
    put(diamond, "#fff3ad", 0.34, 0.3, 0.06, 0.135, 0.26, 0.135);
    put(diamond, "#fff3ad", -0.3, -0.18, 0.05, 0.1, 0.2, 0.1);
  } else if (type === "crate") {
    box(c, 0, 0, 0, 1, 1, 1);
    for (let d of [-1, 1]) {
      box(wood, 0, d * 0.413, 0, 1.04, 0.114, 1.04);
      box(wood, d * 0.42, 0, 0, 0.11, 1.03, 1.03);
      box(wood, 0, 0, d * 0.521, 0.107, 1.2, 0.03, 0.76);
    }
  } else if (type === "spikes") {
    box(ink, 0, -0.21, 0, 1, 0.11, 1);
    for (let i = 0; i < 9; i++)
      cone(
        c,
        ((i % 3) - 1) * 0.33,
        0.03,
        (Math.floor(i / 3) - 1) * 0.33,
        0.35,
        0.52,
        0,
        5,
      );
  } else if (type === "lamp") {
    box(wood, 0, 0.57, 0, 0.105, 1.14, 0.105);
    box(c, 0, 1.12, 0, 0.33, 0.45, 0.33);
    cone(ink, 0, 1.43, 0, 0.68, 0.27, 0, 4);
  } else
    put(
      type === "cube"
        ? cube
        : type === "sphere"
          ? new T.SphereGeometry(0.5, 24, 14)
          : cyl(0.5, 0.5, 24),
      c,
      0,
      0,
      0,
      1,
      1,
      1,
    );
  batch(g);
  if (cache.size < 200) cache.set(key, g);
  return g.clone();
}
export function skyDecor(scene) {
  const clouds = new T.Group(),
    w = "#f4f8ff";
  for (let i = 0; i < 34; i++) {
    let a = 2.4 * i,
      r = 23 + (i % 8) * 2,
      x = Math.cos(a) * r,
      z = Math.sin(a) * r,
      y = -4 - ((i * 7) % 12);
    for (let j = -2; j <= 2; j++) {
      let m = new T.Mesh(rock, mat(w));
      m.position.set(x + j * 1.9, y + Math.cos(j * 1.3), z);
      m.scale.set(6, 2.9 + Math.cos(j), 4.2);
      clouds.add(m);
    }
  }
  batch(clouds);
  clouds.children[0].castShadow = clouds.children[0].receiveShadow = false;
  scene.add(clouds);
}
