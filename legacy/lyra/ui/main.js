import * as T from "three";
import { OrbitControls } from "three/addons/controls/OrbitControls.js";
import { TransformControls } from "three/addons/controls/TransformControls.js";
import {
  createIcons,
  Folder,
  ChevronDown,
  Play,
  Pause,
  StepForward,
  Undo2,
  Redo2,
  Save,
  Package,
  Layers,
  Plus,
  MousePointer2,
  Move,
  Rotate3d,
  Scaling,
  Scan,
  Magnet,
  Grid3x3,
  SlidersHorizontal,
  Box,
  Globe,
  Boxes,
  Clapperboard,
  Terminal,
  DiamondPlus,
  Square,
  Copy,
  Trash2,
  Eye,
  EyeOff,
  X,
  FilePlus,
  FolderOpen,
  Download,
  Sun,
  Component,
  RotateCcw,
  Info,
  Gamepad2,
  Triangle,
  TreePine,
  Gem,
  Waypoints,
  Wind,
  UserRound,
} from "lucide";
import { library, object, fresh, valid, roles, effects } from "./project.mjs";
import { model, skyDecor } from "./models.js";
import { connectPanel } from "./network.js";
const icons = {
  Folder,
  ChevronDown,
  Play,
  Pause,
  StepForward,
  Undo2,
  Redo2,
  Save,
  Package,
  Layers,
  Plus,
  MousePointer2,
  Move,
  Rotate3d,
  Scaling,
  Scan,
  Magnet,
  Grid3x3,
  SlidersHorizontal,
  Box,
  Globe,
  Boxes,
  Clapperboard,
  Terminal,
  DiamondPlus,
  Square,
  Copy,
  Trash2,
  Eye,
  EyeOff,
  X,
  FilePlus,
  FolderOpen,
  Download,
  Sun,
  Component,
  RotateCcw,
  Info,
  Gamepad2,
  Triangle,
  TreePine,
  Gem,
  Waypoints,
  Wind,
  UserRound,
};
const $ = (id) => document.getElementById(id),
  icon = (n) => '<i data-lucide="' + n + '"></i>',
  refresh = () => createIcons({ icons }),
  V = T.Vector3;
const skeleton = document.documentElement.outerHTML;
const embedded = document.body.dataset.game;
const W = new WebAssembly.Instance(
  new WebAssembly.Module(
    Uint8Array.from(atob("__KERNEL__"), (c) => c.charCodeAt(0)),
  ),
).exports;
const canvas = $("screen"),
  scene = new T.Scene(),
  camera = new T.PerspectiveCamera(38, 1, 0.05, 250);
const renderer = new T.WebGLRenderer({
  canvas,
  antialias: true,
  alpha: true,
  preserveDrawingBuffer: true,
});
renderer.setPixelRatio(Math.min(1.5, devicePixelRatio));
renderer.shadowMap.enabled = true;
renderer.shadowMap.type = T.PCFSoftShadowMap;
const controls = new OrbitControls(camera, canvas),
  gizmo = new TransformControls(camera, canvas),
  grid = new T.GridHelper(72, 72, 0x576d84, 0x8599ae);
controls.minDistance = 1.4;
controls.maxDistance = 87;
controls.maxPolarAngle = Math.PI * 0.89;
grid.material.transparent = true;
grid.material.opacity = 0.42;
grid.position.y = 0.018;
grid.visible = false;
const world = new T.Group(),
  light = new T.DirectionalLight(0xfff0cc, 2.25);
light.position.set(8, 14, 6);
light.castShadow = true;
light.shadow.mapSize.set(1024, 1024);
Object.assign(light.shadow.camera, {
  left: -13,
  right: 13,
  top: 12,
  bottom: -12,
  near: 0.2,
  far: 54,
});
light.shadow.normalBias = 0.025;
scene.add(
  world,
  light,
  new T.HemisphereLight(0xe6f4ff, 0xf8cecb, 1.65),
  grid,
  gizmo.getHelper(),
);
skyDecor(scene);
scene.fog = new T.FogExp2(0xdceeff, 0.013);
let p = fresh(),
  index = 3,
  mode = "pick",
  playing = false,
  paused = false,
  selectedBox,
  dirty = true,
  preview = false,
  frame = 0,
  history = [],
  future = [],
  snapping = false,
  tab = "assets",
  simTime = 0,
  acc = 0,
  elapsed = 0,
  toastTimer,
  saveTimer;
const items = () => world.children,
  current = () => p.objects[index],
  selected = () => items()[index],
  clone = (v) => JSON.parse(JSON.stringify(v));
const clamp = T.MathUtils.clamp;
function render() {
  dirty = true;
}
function resize() {
  const w = canvas.clientWidth,
    h = canvas.clientHeight;
  if (!w || !h) return;
  camera.aspect = w / h;
  camera.updateProjectionMatrix();
  renderer.setSize(w, h, false);
  gizmo.setSize(h < 400 ? 0.7 : 1);
  render();
}
new ResizeObserver(resize).observe($("stage"));
controls.addEventListener("change", render);
gizmo.addEventListener("change", render);
function home() {
  const d = Math.max(0.68, 1.31 / camera.aspect);
  camera.position.set(6.9 * d, 10.2 * d, 18.1 * d);
  controls.target.set(0, 0.61, 0);
  controls.update();
  render();
}
function background() {
  const color = new T.Color(p.sky);
  canvas.style.background =
    "linear-gradient(" +
    p.sky +
    "," +
    "#" +
    color.clone().lerp(new T.Color(0xe8f2fb), 0.63).getHexString() +
    " 80%,#e3eef7)";
  render();
}
function toast(msg) {
  $("toast").textContent = msg;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => ($("toast").textContent = ""), 3200);
}
const lines = [];
function log(msg) {
  lines.unshift([new Date().toLocaleTimeString("id-ID"), msg]);
  if (lines.length > 80) lines.pop();
  $("logs").replaceChildren();
  const button = document.createElement("button");
  button.textContent = "Buka panel MCP dan log server";
  button.className = "on";
  button.onclick = () => $("mcp").click();
  $("logs").append(button);
  for (const [t, m] of lines) {
    const div = document.createElement("div"),
      span = document.createElement("span");
    span.textContent = t;
    div.append(span, m);
    $("logs").append(div);
  }
}
function changed() {
  render();
  $("undo").disabled = !history.length;
  $("redo").disabled = !future.length;
  $("name").textContent = p.name;
  clearTimeout(saveTimer);
  if (!embedded)
    saveTimer = setTimeout(() => {
      try {
        localStorage.setItem("lyra.last", JSON.stringify(p));
      } catch {
        toast("Simpanan lokal penuh. Gunakan Simpan.");
      }
    }, 350);
}
function before() {
  preview = false;
  history.push([clone(p), index]);
  if (history.length > 48) history.shift();
  future = [];
  changed();
}
function back(a, b) {
  if (playing || !a.length) return;
  b.push([clone(p), index]);
  [p, index] = a.pop();
  preview = false;
  frame = 0;
  rebuild();
  changed();
}
$("undo").onclick = () => back(history, future);
$("redo").onclick = () => back(future, history);
function pose(o, f) {
  if (!o.keys.length) return o;
  const b = o.keys.find((k) => k.f >= f) || o.keys.at(-1),
    a = o.keys.filter((k) => k.f <= f).at(-1) || b;
  const x = (f - a.f) / (b.f - a.f || 1),
    t = x * x * (3 - 2 * x);
  return Object.fromEntries(
    ["pos", "rot", "scale"].map((k) => [
      k,
      a[k].map((v, i) => v + (b[k][i] - v) * t),
    ]),
  );
}
function set(m, o) {
  m.position.fromArray(o.pos);
  m.rotation.set(...o.rot.map(T.MathUtils.degToRad));
  m.scale.fromArray(o.scale);
  render();
}
function rebuild() {
  gizmo.detach();
  world.clear();
  background();
  for (const o of p.objects) {
    const m = model(o.type, o.color);
    m.visible = o.show;
    set(m, pose(o, frame));
    world.add(m);
  }
  select(index);
  changed();
}
function select(i) {
  index = i;
  gizmo.detach();
  if (selectedBox) {
    selectedBox.removeFromParent();
    selectedBox.geometry.dispose();
    selectedBox.material.dispose();
    selectedBox = null;
  }
  const m = selected();
  if (m?.visible && !playing) {
    if (mode !== "pick") {
      gizmo.setMode(mode);
      gizmo.attach(m);
    }
    selectedBox = new T.BoxHelper(m, 0xffefaa);
    selectedBox.material.transparent = true;
    selectedBox.material.opacity = 0.65;
    selectedBox.material.depthTest = false;
    scene.add(selectedBox);
  }
  tree();
  inspect();
  timeline();
  render();
}
function tree() {
  const query = $("search").value.toLowerCase(),
    list = $("tree");
  list.replaceChildren();
  p.objects.forEach((o, i) => {
    if (!o.name.toLowerCase().includes(query)) return;
    const row = document.createElement("div");
    row.className = "line" + (index === i ? " selected" : "");
    const glyph =
      {
        pine: "tree-pine",
        fox: "user-round",
        gate: "waypoints",
        crystal: "gem",
        windmill: "wind",
        island: "layers",
      }[o.type] || "box";
    row.innerHTML =
      "<button>" +
      icon(glyph) +
      '<span></span></button><button title="Visibilitas">' +
      icon(o.show ? "eye" : "eye-off") +
      "</button>";
    row.querySelector("span").textContent = o.name;
    row.firstChild.onclick = () => {
      select(i);
      closeDrawers();
    };
    row.firstChild.ondblclick = () => focusObject(i);
    row.lastChild.onclick = () => {
      before();
      o.show = !o.show;
      items()[i].visible = o.show;
      select(i);
    };
    list.append(row);
  });
  refresh();
}
$("search").oninput = tree;
function focusObject(i) {
  const m = items()[i];
  if (!m) return home();
  const box = new T.Box3().setFromObject(m),
    v = camera.position.clone().sub(controls.target).normalize();
  box.getCenter(controls.target);
  camera.position
    .copy(controls.target)
    .addScaledVector(v, Math.max(3, box.getSize(new V()).length() * 1.48));
  controls.update();
}
$("home").onclick = home;
$("focus").onclick = () => focusObject(index);
function closeDrawers() {
  $("left").classList.remove("open");
  $("right").classList.remove("open");
}
for (const [id, side] of [
  ["treeToggle", "left"],
  ["detailToggle", "right"],
])
  $(id).onclick = () => {
    let b = $(side).classList.contains("open");
    closeDrawers();
    if (!b) $(side).classList.add("open");
  };
function options(entries, val) {
  return Object.entries(entries)
    .map(
      ([k, v]) =>
        '<option value="' +
        k +
        '" ' +
        (val === k ? "selected" : "") +
        ">" +
        v +
        "</option>",
    )
    .join("");
}
function duplicate() {
  if (!current() || p.objects.length >= 250) return;
  before();
  let o = clone(current());
  o.name = (o.name + " salinan").slice(0, 48);
  for (const a of [o, ...o.keys]) a.pos[0] = Math.min(500, a.pos[0] + 1.2);
  p.objects.push(o);
  index = p.objects.length - 1;
  rebuild();
}
function del() {
  if (!current()) return;
  before();
  p.objects.splice(index, 1);
  index = -1;
  rebuild();
}
function inspect() {
  let o = current(),
    el = $("inspector");
  if (!o) {
    el.innerHTML =
      '<div class="group"><h4>' +
      icon("globe") +
      ' Dunia</h4><label>Nama proyek<input id="rename" maxlength="48"></label><label class="row">Langit<input type="color" id="sky"></label>' +
      [
        ["gravity", "Gravitasi"],
        ["speed", "Kecepatan"],
        ["jump", "Lompatan"],
      ]
        .map(
          ([k, v]) =>
            '<label class="row">' +
            v +
            '<input type="number" min="1" max="40" step=".1" id="val' +
            k +
            '" value="' +
            p[k] +
            '"></label>',
        )
        .join("") +
      "<small>Gerakkan pemain dengan WASD atau joystick. Gunakan spasi untuk melompat.</small></div>";
    $("rename").value = p.name;
    $("rename").onchange = (e) => {
      before();
      p.name = e.target.value.trim() || p.name;
      changed();
    };
    $("sky").value = p.sky;
    $("sky").onchange = (e) => {
      before();
      p.sky = e.target.value;
      background();
    };
    for (const k of ["gravity", "speed", "jump"])
      $("val" + k).onchange = (e) => {
        before();
        p[k] = clamp(+e.target.value, 1, 40);
        inspect();
      };
    refresh();
    return;
  }
  el.innerHTML =
    '<div class="group"><div class="row"><input id="objName" maxlength="48"><button id="dup" title="Duplikat">' +
    icon("copy") +
    '</button><button id="del" title="Hapus">' +
    icon("trash-2") +
    '</button></div><small id="typeName"></small></div><div class="group" id="transform"><h4>' +
    icon("move") +
    ' Transform</h4></div><div class="group"><h4>' +
    icon("component") +
    ' Komponen</h4><label class="row">Peran<select id="role">' +
    options(roles, o.role) +
    '</select></label><label class="row">Gerak<select id="effect">' +
    options(effects, o.fx) +
    '</select></label><label class="row">Warna<input type="color" id="tint"></label><small id="info"></small></div>';
  $("objName").value = o.name;
  $("typeName").textContent = library[o.type][0] + "  /  #" + (index + 1);
  $("objName").onchange = (e) => {
    before();
    o.name = e.target.value.trim() || o.name;
    tree();
    inspect();
  };
  $("dup").onclick = duplicate;
  $("del").onclick = del;
  $("info").textContent =
    {
      solid: "Kotak tabrakan mengikuti sumbu dunia.",
      player: "Satu pemain per level. Atur kecepatan di Dunia.",
      coin: "Ambil semua koleksi untuk membuka portal.",
      goal: "Sentuh setelah semua koleksi diambil.",
      danger: "Sentuhan memicu respawn.",
      body: "Benda dipengaruhi gravitasi.",
    }[o.role] || "Tanpa tabrakan.";
  $("tint").value = o.color;
  for (const [id, k] of [
    ["role", "role"],
    ["effect", "fx"],
    ["tint", "color"],
  ])
    $(id).onchange = (e) => {
      before();
      o[k] = e.target.value;
      rebuild();
    };
  for (const [k, title] of [
    ["pos", "Posisi"],
    ["rot", "Rotasi (°)"],
    ["scale", "Skala"],
  ]) {
    const d = document.createElement("div");
    d.innerHTML = "<small>" + title + "</small><div class='fields'></div>";
    for (let a = 0; a < 3; a++) {
      const l = document.createElement("label");
      l.innerHTML =
        '<b style="color:' +
        ["#f49089", "#89dab2", "#90b8fa"][a] +
        '">' +
        "XYZ"[a] +
        '</b><input type="number" step="' +
        (k === "rot" ? 5 : 0.1) +
        '">';
      d.lastChild.append(l);
      const input = l.lastChild;
      input.value = +readPose(selected())[k][a].toFixed(3);
      input.onchange = () => {
        if (!Number.isFinite(input.valueAsNumber)) return inspect();
        before();
        const v = readPose(selected());
        v[k][a] = input.valueAsNumber;
        applyPose(v);
        inspect();
      };
    }
    $("transform").append(d);
  }
  refresh();
}
function readPose(m) {
  return {
    pos: m.position.toArray(),
    rot: m.rotation.toArray().slice(0, 3).map(T.MathUtils.radToDeg),
    scale: m.scale.toArray(),
  };
}
function applyPose(v) {
  for (const [k, min, max] of [
    ["pos", -500, 500],
    ["rot", -36000, 36000],
    ["scale", 0.05, 100],
  ])
    v[k] = v[k].map((x) => clamp(x, min, max));
  const o = current();
  set(selected(), v);
  if (o.keys.length) keyAt(v);
  else Object.assign(o, v);
  changed();
}
$("world").onclick = () => select(-1);
function setMode(next) {
  mode = next;
  for (const k of ["pick", "translate", "rotate", "scale"])
    $(k).classList.toggle("on", mode === k);
  select(index);
}
for (const k of ["pick", "translate", "rotate", "scale"])
  $(k).onclick = () => setMode(k);
$("grid").onclick = () => {
  $("grid").classList.toggle("on", (grid.visible = !grid.visible));
  render();
};
$("snap").onclick = () => {
  snapping = !snapping;
  $("snap").classList.toggle("on", snapping);
  gizmo.setTranslationSnap(snapping ? 0.5 : null);
  gizmo.setRotationSnap(snapping ? Math.PI / 12 : null);
  gizmo.setScaleSnap(snapping ? 0.25 : null);
};
gizmo.addEventListener("dragging-changed", (e) => {
  controls.enabled = !e.value;
  if (e.value) before();
  else if (selected()) {
    applyPose(readPose(selected()));
    inspect();
  }
});
const ray = new T.Raycaster();
function hit(x, y) {
  const r = canvas.getBoundingClientRect();
  ray.setFromCamera(
    new T.Vector2(
      ((x - r.left) * 2) / r.width - 1,
      1 - ((y - r.top) * 2) / r.height,
    ),
    camera,
  );
  return ray.intersectObjects(
    items().filter((o) => o.visible),
    true,
  )[0];
}
let start;
canvas.addEventListener(
  "pointerdown",
  (e) => {
    closeDrawers();
    start =
      playing || !e.isPrimary || gizmo.axis ? null : [e.clientX, e.clientY];
  },
  true,
);
canvas.addEventListener("pointerup", (e) => {
  if (
    !start ||
    playing ||
    Math.hypot(e.clientX - start[0], e.clientY - start[1]) > 4
  )
    return;
  let target = hit(e.clientX, e.clientY)?.object;
  while (target && target.parent !== world) target = target.parent;
  select(items().indexOf(target));
  start = null;
});
function add(type, x, y) {
  if (!library[type] || playing) return;
  if (p.objects.length >= 250) return toast("Batas 250 objek");
  const pt = controls.target.clone();
  pt.y = 0;
  if (x !== undefined) {
    const h = hit(x, y);
    if (h) pt.copy(h.point);
    else ray.ray.intersectPlane(new T.Plane(new V(0, 1, 0), 0), pt);
  }
  if (snapping)
    pt.toArray().forEach((v, i) => pt.setComponent(i, Math.round(v * 2) / 2));
  pt.y +=
    {
      cube: 0.5,
      fox: 0.7,
      crystal: 0.85,
      crate: 0.5,
      cylinder: 0.5,
      sphere: 0.5,
      spikes: 0.26,
      island: -0.5,
    }[type] || 0;
  if (pt.length() > 300) return toast("Letakkan lebih dekat ke pusat");
  before();
  p.objects.push(object(type, pt.toArray(), type === "island" ? [4, 1, 4] : 1));
  index = p.objects.length - 1;
  mode = "translate";
  rebuild();
  setMode(mode);
  log("Ditambahkan · " + current().name);
}
canvas.ondragover = (e) => e.preventDefault();
canvas.ondrop = (e) => {
  e.preventDefault();
  const key = e.dataTransfer.getData("text/plain");
  if (Object.hasOwn(library, key)) add(key, e.clientX, e.clientY);
};
function assets() {
  const s = new T.Scene(),
    c = new T.OrthographicCamera(-1, 1, 1, -1, 0.05, 100);
  s.add(new T.HemisphereLight(0xf8ffff, 0xeecefa, 1.5), light.clone());
  renderer.setSize(128, 128, false);
  for (const [k, [label, color]] of Object.entries(library)) {
    const b = document.createElement("button"),
      im = new Image();
    b.append(im, label);
    $("assets").append(b);
    b.onclick = () => add(k);
    b.draggable = true;
    im.draggable = false;
    b.ondragstart = (e) => e.dataTransfer.setData("text/plain", k);
    const m = model(k, color);
    s.add(m);
    if (k === "island") m.scale.set(4, 1, 4);
    const box = new T.Box3().setFromObject(m),
      center = box.getCenter(new V());
    c.position.copy(center).add(new V(4, 3, 8));
    c.lookAt(center);
    c.zoom = 1.67 / Math.max(...box.getSize(new V()).toArray());
    c.updateProjectionMatrix();
    renderer.render(s, c);
    im.src = canvas.toDataURL();
    s.remove(m);
  }
  resize();
}
function openTab(next) {
  document.body.classList.remove("fold");
  tab = next;
  for (const k of ["assets", "timeline", "logs"]) {
    $(k).hidden = next !== k;
    $(k === "logs" ? "logTab" : k + "Tab").classList.toggle(
      "active",
      next === k,
    );
  }
  if (next === "logs") $("logs").scrollTop = 0;
}
$("assetsTab").onclick = () => openTab("assets");
$("timelineTab").onclick = () => openTab("timeline");
$("logTab").onclick = () => openTab("logs");
$("collapse").onclick = () => document.body.classList.toggle("fold");
$("add").onclick = () => {
  closeDrawers();
  openTab("assets");
  toast("Ketuk aset atau seret ke tampilan 3D");
};
function timeline() {
  $("frame").textContent = frame;
  $("time").value = frame;
  $("marks").replaceChildren();
  for (const k of current()?.keys || []) {
    const m = document.createElement("b");
    m.style.left = k.f / 1.2 + "%";
    $("marks").append(m);
  }
  $("key").classList.toggle("on", !!current()?.keys.some((k) => k.f === frame));
  $("preview").innerHTML = icon(preview ? "pause" : "play");
  refresh();
}
function keyAt(t) {
  const o = current();
  o.keys = o.keys.filter((k) => k.f !== frame);
  o.keys.push({ f: frame, ...t });
  o.keys.sort((a, b) => a.f - b.f);
  timeline();
}
$("key").onclick = () => {
  if (!selected()) return toast("Pilih objek");
  before();
  keyAt(readPose(selected()));
  toast("Pose tersimpan di frame " + frame);
};
$("clearKeys").onclick = () => {
  if (!current()) return;
  before();
  current().keys = current().keys.filter((k) => k.f !== frame);
  if (!current().keys.length) Object.assign(current(), readPose(selected()));
  seek(frame);
};
function seek(f) {
  frame = f;
  items().forEach((m, i) => {
    if (p.objects[i].keys.length) set(m, pose(p.objects[i], f));
  });
  $("frame").textContent = f;
  $("time").value = f;
  if (!preview) {
    timeline();
    inspect();
  }
  render();
}
$("time").oninput = (e) => {
  preview = false;
  seek(+e.target.value);
};
let since = 0;
$("preview").onclick = () => {
  preview = !preview;
  since = performance.now() - (frame * 1000) / 24;
  timeline();
  if (!preview) inspect();
};
// Play mode keeps runtime state out of the project and restores the editor camera on Stop.
let hero = -1,
  won = false,
  count = 0,
  jump = false,
  dx = 0,
  dz = 0,
  oldCamera,
  keys = new Set(),
  ctx;
function sound(n) {
  try {
    ctx ??= new AudioContext();
    if (ctx.state === "suspended") ctx.resume();
    const osc = ctx.createOscillator(),
      gain = ctx.createGain(),
      t = ctx.currentTime;
    osc.type = "sine";
    osc.frequency.setValueAtTime(n, t);
    osc.frequency.exponentialRampToValueAtTime(n * 1.6, t + 0.16);
    gain.gain.setValueAtTime(0.07, t);
    gain.gain.exponentialRampToValueAtTime(0.0001, t + 0.27);
    osc.connect(gain).connect(ctx.destination);
    osc.start();
    osc.stop(t + 0.28);
  } catch {}
}
function extents(o) {
  let dims = {
    fox: [0.8, 1.4, 0.7],
    crystal: [0.83, 1, 0.83],
    gate: [2.16, 2.8, 0.91],
    spikes: [1, 0.5, 1],
    pine: [1.45, 3, 1.45],
    windmill: [1.6, 3.4, 1.6],
  }[o.type] || [1, 1, 1];
  return dims.map((v, i) => Math.max(0.06, (v * o.scale[i]) / 2));
}
function reset() {
  W.lyra_reset(p.gravity, p.speed, p.jump);
  hero = -1;
  simTime = 0;
  acc = 0;
  won = false;
  count = 0;
  $("won").hidden = true;
  items().forEach((m, i) => {
    const o = p.objects[i],
      role = o.show ? Object.keys(roles).indexOf(o.role) : 0;
    if (role === 1) hero = i;
    if (role === 3) count++;
    const half = extents(o),
      pos = [...o.pos];
    if (["gate", "pine", "windmill"].includes(o.type)) pos[1] += half[1];
    W.lyra_spawn(role, ...pos, ...half);
    m.visible = o.show;
    set(m, o);
  });
  $("score").textContent = "◆  0 / " + count;
  follow(true);
}
function follow(instant) {
  if (hero < 0) return;
  const m = items()[hero],
    aim = m.position.clone().add(new V(0, 0.5, 0)),
    dest = aim.clone().add(new V(0, 4.65, 8.5));
  camera.position.lerp(dest, instant ? 1 : 0.14);
  camera.lookAt(aim);
}
function run() {
  if (p.objects.filter((o) => o.show && o.role === "player").length > 1)
    return toast("Hanya satu pemain aktif per level");
  playing = true;
  paused = false;
  preview = false;
  keys.clear();
  jump = false;
  oldCamera = [camera.position.clone(), controls.target.clone()];
  controls.enabled = false;
  gizmo.detach();
  if (selectedBox) selectedBox.visible = false;
  grid.visible = false;
  closeDrawers();
  document.body.classList.add("play");
  $("hud").hidden = false;
  $("play").innerHTML = icon("square") + "<span>Stop</span>";
  $("pause").disabled = false;
  $("step").disabled = false;
  refresh();
  reset();
  resize();
  log("Simulasi dimulai · 60 Hz");
  render();
}
function stop() {
  if (embedded) {
    reset();
    return;
  }
  playing = false;
  paused = false;
  document.body.classList.remove("play");
  $("hud").hidden = true;
  $("pause").disabled = $("step").disabled = true;
  $("pause").classList.remove("on");
  $("play").innerHTML = icon("play") + "<span>Play</span>";
  controls.enabled = true;
  camera.position.copy(oldCamera[0]);
  controls.target.copy(oldCamera[1]);
  controls.update();
  grid.visible = $("grid").classList.contains("on");
  dx = dz = 0;
  keys.clear();
  rebuild();
  resize();
  log("Simulasi selesai");
}
function tick() {
  if (won) return;
  simTime += 1 / 60;
  const x =
      dx +
      Number(keys.has("d") || keys.has("arrowright")) -
      Number(keys.has("a") || keys.has("arrowleft")),
    z =
      dz +
      Number(keys.has("s") || keys.has("arrowdown")) -
      Number(keys.has("w") || keys.has("arrowup"));
  const events = W.lyra_tick(x, z, Number(jump));
  jump = false;
  if (events & 1) sound(280);
  if (events & 2) {
    sound(780);
    $("score").textContent = "◆  " + W.lyra_read(hero, 4) + " / " + count;
  }
  if (events & 4) {
    sound(128);
    log("Pemain kembali ke titik awal");
  }
  if (events & 8) {
    won = true;
    sound(1060);
    $("won").hidden = false;
    log("Level selesai");
  }
  items().forEach((m, i) => {
    const o = p.objects[i];
    if (!o.show) return;
    m.visible = !!W.lyra_read(i, 3);
    if (o.role === "player" || o.role === "body") {
      m.position.set(
        W.lyra_read(i, 0),
        W.lyra_read(i, 1),
        W.lyra_read(i, 2),
      );
      if (o.role === "player" && Math.hypot(x, z) > 0.08)
        m.rotation.y = Math.atan2(x, z);
    } else {
      const v = pose(o, (simTime * 24) % 120);
      set(m, v);
      if (o.fx === "bob") {
        m.position.y += Math.sin(3 * simTime + i) * 0.13;
        m.rotation.y += simTime * 1.8;
      }
      if (o.fx === "spin") m.rotation.y += simTime * 1.7;
      if (o.fx === "pulse")
        m.scale.multiplyScalar(1 + 0.12 * Math.sin(simTime * 4));
    }
    if (o.type === "windmill")
      m.getObjectByName("rotor").rotation.z = simTime * 1.25;
  });
  follow(!!(events & 4));
  render();
}
$("play").onclick = () => (playing ? stop() : run());
$("restart").onclick = () => {
  reset();
  render();
};
$("pause").onclick = () => {
  $("pause").classList.toggle("on", (paused = !paused));
};
$("step").onclick = () => {
  paused = true;
  $("pause").classList.add("on");
  tick();
};
$("jump").onpointerdown = (e) => {
  e.preventDefault();
  jump = true;
};
let pointer = null;
const stick = $("stick");
function steer(e) {
  if (pointer !== e.pointerId) return;
  const r = stick.getBoundingClientRect(),
    x = e.clientX - r.left - r.width / 2,
    y = e.clientY - r.top - r.height / 2,
    m = Math.max(34, Math.hypot(x, y));
  dx = x / m;
  dz = y / m;
  stick.firstChild.style.transform =
    "translate(" + dx * 31 + "px," + dz * 31 + "px)";
}
stick.onpointerdown = (e) => {
  pointer = e.pointerId;
  stick.setPointerCapture(pointer);
  steer(e);
};
stick.onpointermove = steer;
stick.onlostpointercapture =
  stick.onpointerup =
  stick.onpointercancel =
    (e) => {
      if (pointer === e.pointerId) {
        pointer = null;
        dx = dz = 0;
        stick.firstChild.style.transform = "";
      }
    };
window.onblur = () => {
  keys.clear();
  dx = dz = 0;
  jump = false;
};
window.onkeyup = (e) => keys.delete(e.key.toLowerCase());
window.onkeydown = (e) => {
  if ($("modal").open || ["INPUT", "SELECT"].includes(e.target.tagName)) return;
  const k = e.key.toLowerCase();
  if (playing) {
    keys.add(k);
    if (k === " ") {
      e.preventDefault();
      if (!e.repeat) jump = true;
    }
    if (k === "escape") stop();
    return;
  }
  const action = (
    e.ctrlKey || e.metaKey
      ? { s: "save", d: "dup", z: e.shiftKey ? "redo" : "undo", y: "redo" }
      : {
          q: "pick",
          w: "translate",
          e: "rotate",
          r: "scale",
          f: "focus",
          i: "key",
          delete: "del",
          " ": "play",
        }
  )[k];
  if (action) {
    e.preventDefault();
    $(action)?.click();
  }
};
function dialog(title, html) {
  $("content").innerHTML =
    '<div class="row"><h3></h3><button id="close">' +
    icon("x") +
    "</button></div>" +
    html;
  $("content").querySelector("h3").textContent = title;
  $("close").onclick = () => $("modal").close();
  refresh();
  $("modal").showModal();
  $("modal").scrollTop = 0;
}
function menu(title, entries, description = "") {
  dialog(
    title,
    description +
      entries
        .map(
          ([text, ic], i) =>
            '<button id="option' + i + '">' + icon(ic) + text + "</button>",
        )
        .join(""),
  );
  entries.forEach(
    ([, , fn], i) =>
      ($("option" + i).onclick = () => {
        $("modal").close();
        fn();
      }),
  );
}
function replace(project) {
  valid(project);
  before();
  p = project;
  index = p.objects.findIndex((o) => o.role === "player");
  frame = 0;
  $("search").value = "";
  rebuild();
  home();
  log("Proyek dibuka · " + p.name);
}
$("file").onclick = () =>
  menu("Proyek", [
    ["Proyek kosong", "plus", () => replace(fresh("empty"))],
    ["Arena dasar", "box", () => replace(fresh("flat"))],
    ["Pulau Awan", "layers", () => replace(fresh())],
    [
      "Buka file .lyra",
      "folder-open",
      () => {
        $("input").value = "";
        $("input").click();
      },
    ],
    [
      "Buka simpanan lokal",
      "rotate-ccw",
      () => {
        try {
          const data = localStorage.getItem("lyra.saved");
          if (!data) throw Error();
          replace(JSON.parse(data));
        } catch {
          toast("Belum ada simpanan lokal");
        }
      },
    ],
    [
      "Pengaturan dunia",
      "globe",
      () => {
        select(-1);
        $("right").classList.add("open");
      },
    ],
    [
      "Panduan",
      "info",
      () =>
        dialog(
          "Panduan Lyra",
          "<p>Klik aset atau seret ke level. Seret latar untuk orbit dan cubit untuk zoom. W menggeser, E memutar, R mengubah skala, F fokus. Buka Inspector untuk mengatur objek, komponen, dan warna.</p><p>Di Animasi, simpan Pose awal lalu geser waktu dan ubah transformasi untuk merekam pose berikutnya. Animasi berdurasi 5 detik. Gunakan dekorasi untuk objek bergerak tanpa fisika.</p><p>Play menjalankan level. Gerakkan pemain dengan WASD atau joystick dan gunakan spasi untuk melompat. Ambil semua kristal lalu masuk portal. Stop mengembalikan keadaan editor.</p><p>Build membuat game HTML offline. Simpan file .lyra untuk menyunting kembali.</p>",
        ),
    ],
  ]);
$("input").onchange = async (e) => {
  const f = e.target.files[0];
  if (!f) return;
  try {
    if (f.size > 5000000) throw Error();
    replace(JSON.parse(await f.text()));
  } catch {
    toast("File proyek tidak valid");
  }
};
function b64(str) {
  const d = new TextEncoder().encode(str);
  let s = "";
  for (let i = 0; i < d.length; i += 16384)
    s += String.fromCharCode(...d.subarray(i, i + 16384));
  return btoa(s);
}
function download(ext, content, mime) {
  const name = p.name.replace(/[^A-Za-z0-9_ -]/g, "_") + "." + ext;
  if (window.Lyra) return window.Lyra.save(name, b64(content));
  const a = document.createElement("a");
  a.href = URL.createObjectURL(new Blob([content], { type: mime }));
  a.download = name;
  a.click();
  setTimeout(() => URL.revokeObjectURL(a.href), 15000);
}
$("save").onclick = () => {
  const data = JSON.stringify(p);
  try {
    localStorage.setItem("lyra.saved", data);
  } catch {}
  download("lyra", data, "application/json");
  log("Proyek disimpan");
};
$("build").onclick = () =>
  menu(
    "Build game",
    [
      [
        "Unduh game HTML",
        "download",
        () => {
          if (p.objects.filter((o) => o.show && o.role === "player").length > 1)
            return toast("Sisakan satu pemain aktif.");
          const game =
            "<!doctype html>" +
            skeleton.replace(
              "<body>",
              '<body data-game="' + b64(JSON.stringify(p)) + '">',
            );
          download("html", game, "text/html");
          log("Game HTML berhasil dibuat");
        },
      ],
      ["Simpan proyek .lyra", "save", () => $("save").click()],
    ],
    "<p>Game HTML berisi level dan runtime yang bisa dimainkan offline di browser WebGL 2. Kode MCP dan log tidak disertakan.</p>",
  );
$("mcp").onclick = () =>
  connectPanel({
    dialog,
    log,
    project: () => p,
    apply: (d) => {
      if (d.mode === "replace") replace(d.project);
      else {
        const next = clone(p);
        next.objects.push(...d.project.objects);
        replace(next);
        select(p.objects.length - 1);
      }
    },
  });
function loop(now) {
  const dt = Math.min(0.1, (now - elapsed) / 1000);
  elapsed = now;
  if (playing && !paused) {
    acc += dt;
    while (acc >= 1 / 60) {
      tick();
      acc -= 1 / 60;
    }
  }
  if (!playing && preview) seek(Math.floor((now - since) * 0.024) % 121);
  if (dirty) {
    selectedBox?.update();
    renderer.render(scene, camera);
    dirty = false;
  }
  requestAnimationFrame(loop);
}
if (embedded) {
  p = valid(
    JSON.parse(
      new TextDecoder().decode(
        Uint8Array.from(atob(embedded), (c) => c.charCodeAt(0)),
      ),
    ),
  );
  document.body.classList.add("standalone");
  index = -1;
}
$("pause").disabled = $("step").disabled = true;
if (!embedded) {
  try {
    let local = localStorage.getItem("lyra.last");
    if (local) {
      p = valid(JSON.parse(local));
      index = p.objects.findIndex((o) => o.role === "player");
    }
  } catch {}
  assets();
}
resize();
home();
rebuild();
setMode("pick");
log("Lyra Engine · Runtime Rust aktif");
if (embedded) run();
requestAnimationFrame(loop);
