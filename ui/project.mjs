export const library = {
  fox: ["Rubah", "#e97e36", "player"],
  island: ["Pulau", "#7cb777", "solid"],
  pine: ["Pinus", "#308b72"],
  crystal: ["Kristal", "#ffb94f", "coin", "bob"],
  gate: ["Portal", "#43ddd3", "goal"],
  windmill: ["Kincir", "#d27a47"],
  stone: ["Batu", "#798098"],
  crate: ["Peti", "#af7147", "body"],
  cube: ["Kubus", "#849fea", "solid"],
  sphere: ["Bola", "#eb8c80"],
  cylinder: ["Silinder", "#87b5c4"],
  spikes: ["Duri", "#c86158", "danger"],
  bush: ["Semak", "#97bc56"],
  lamp: ["Lentera", "#ffd394"],
};
export const roles = {
  none: "Dekorasi",
  player: "Pemain",
  solid: "Collider",
  coin: "Koleksi",
  goal: "Tujuan",
  danger: "Bahaya",
  body: "Benda jatuh",
};
export const effects = {
  none: "Diam",
  spin: "Berputar",
  bob: "Melayang",
  pulse: "Berdenyut",
};
export function object(type, pos = [0, 1, 0], size = 1, name, color) {
  const [label, tint, role = "none", fx = "none"] = library[type];
  return {
    type,
    name: name || label,
    color: color || tint,
    role,
    fx,
    pos,
    scale: Array.isArray(size) ? size : [size, size, size],
    rot: [0, 0, 0],
    show: true,
    keys: [],
  };
}
export function fresh(template = "island") {
  const p = {
    version: 1,
    name: "Pulau Awan",
    sky: "#96c9e8",
    gravity: 23,
    speed: 5.6,
    jump: 9,
    objects: [],
  };
  const add = (...a) => {
    let o = object(...a);
    p.objects.push(o);
    return o;
  };
  if (template === "empty") {
    p.name = "Proyek baru";
    return p;
  }
  if (template === "flat") {
    p.name = "Arena";
    add("cube", [0, -0.4, 0], [14, 0.8, 10], "Lantai", "#7baf91");
    add("fox", [-4, 0.71, 0]);
    add("crate", [0, 2, -2]);
    add("crystal", [0, 1, 0]);
    add("gate", [5, 0, 0]);
    return p;
  }
  add("island", [-4.7, -0.5, 1], [5.7, 1, 5.5], "Pulau awal");
  add("island", [0.8, -0.1, 0], [4.7, 1, 4.8], "Pulau angin", "#96c468");
  add("island", [5.65, 0.35, -1.6], [4, 1, 4.5], "Pulau akhir");
  add("fox", [-5.2, 0.7, 1.7], 1, "Rumi");
  add("gate", [6.1, 0.85, -2.15], 1.06, "Gerbang langit");
  add("windmill", [0.64, 0.4, -1.26], 1.02, "Kincir angin").rot[1] = 13;
  for (let [x, y, z, s] of [
    [-6.56, 0, -0.48, 1.17],
    [-5.37, 0, -0.93, 0.74],
    [-6.97, 0, 0.76, 0.72],
    [-3.9, 0, -0.86, 0.57],
    [2.26, 0.4, -1.38, 0.79],
    [4.44, 0.85, -2.95, 0.76],
    [7.09, 0.85, -2.9, 0.9],
    [7.03, 0.85, -0.58, 0.54],
  ])
    add("pine", [x, y, z], s);
  for (let [x, y, z] of [
    [-3, 0.82, 1.12],
    [0.45, 1.23, 1.14],
    [4.59, 1.7, -0.98],
  ])
    add("crystal", [x, y, z], 0.93);
  for (let [x, y, z, s] of [
    [-6, 0, 2.87, 0.62],
    [-6.63, 0, 2.62, 0.91],
    [-4.9, 0, -0.54, 0.73],
    [2.44, 0.4, 1.6, 0.68],
    [-0.92, 0.4, -1.52, 0.77],
    [6.62, 0.85, 0.08, 0.7],
    [4.3, 0.85, -2.45, 0.64],
  ])
    add("bush", [x, y, z], s);
  for (let [x, y, z, s] of [
    [-3.68, 0, 3.19, 0.72],
    [-6.44, 0, 2.88, 0.53],
    [2.61, 0.4, 1.21, 0.6],
    [-1, 0.4, 1.66, 0.53],
    [6.97, 0.85, -0.14, 0.59],
  ])
    add("stone", [x, y, z], s);
  add("lamp", [-2.55, 0, 2.42]);
  add("lamp", [-0.94, 0.4, -0.72]);
  return p;
}
export function valid(p) {
  const v = (a, min, max) =>
    Array.isArray(a) &&
    a.length === 3 &&
    a.every((x) => Number.isFinite(x) && x >= min && x <= max);
  const rgb = (x) => typeof x === "string" && /^#[0-9a-f]{6}$/i.test(x),
    name = (x) =>
      typeof x === "string" && x.trim().length > 0 && x.length <= 48;
  if (
    !p ||
    p.version !== 1 ||
    !name(p.name) ||
    !Array.isArray(p.objects) ||
    p.objects.length > 250 ||
    !rgb(p.sky) ||
    ![p.gravity, p.speed, p.jump].every(
      (x) => Number.isFinite(x) && x >= 1 && x <= 40,
    )
  )
    throw Error("Format proyek tidak valid");
  for (let o of p.objects) {
    if (
      !o ||
      !Object.hasOwn(library, o.type) ||
      !Object.hasOwn(roles, o.role) ||
      !Object.hasOwn(effects, o.fx) ||
      !name(o.name) ||
      !rgb(o.color) ||
      typeof o.show !== "boolean" ||
      !v(o.pos, -500, 500) ||
      !v(o.rot, -36000, 36000) ||
      !v(o.scale, 0.05, 100) ||
      !Array.isArray(o.keys) ||
      o.keys.length > 121 ||
      o.keys.some(
        (k, i) =>
          !Number.isInteger(k.f) ||
          k.f < 0 ||
          k.f > 120 ||
          (i && k.f <= o.keys[i - 1].f) ||
          !v(k.pos, -500, 500) ||
          !v(k.rot, -36000, 36000) ||
          !v(k.scale, 0.05, 100),
      )
    )
      throw Error("Objek tidak valid");
  }
  return p;
}
