const url = "https://lyra-engine.vercel.app/mcp",
  $ = (id) => document.getElementById(id);
let token = "",
  timer,
  logs = new Set();
try {
  token = localStorage.getItem("lyra.mcp") || "";
} catch {}
function save(k) {
  token = k;
  try {
    localStorage.setItem("lyra.mcp", k);
  } catch {}
}
async function send(op, body, key = token) {
  const r = await fetch(url + (op ? "?op=" + op : ""), {
    method: op === "status" ? "GET" : "POST",
    headers: {
      Accept: "application/json, text/event-stream",
      "Content-Type": "application/json",
      ...(key ? { Authorization: "Bearer " + key } : {}),
    },
    body: op === "status" ? undefined : JSON.stringify(body || {}),
    signal: AbortSignal.timeout(13000),
  });
  if (!r.ok)
    throw Error(
      r.status === 401
        ? "Kode sudah tidak aktif. Buat kode baru."
        : "Gagal mengakses server (" + r.status + ").",
    );
  const data = await r.json();
  if (data.error || data.result?.isError) throw Error("Operasi MCP gagal");
  return data;
}
export function connectPanel({ dialog, log, project, apply }) {
  clearInterval(timer);
  dialog(
    "MCP & log",
    `<div id="status">Belum terhubung</div>
 <p>Server Vercel · Streamable HTTP</p><div class="pair"><input id="host" readonly value="${url}"><button id="copyURL">Salin URL</button></div>
 <p>Satu kode untuk MCP dan log. Gunakan header Authorization dengan nilai Bearer diikuti spasi dan kode. Simpan kode secara pribadi.</p>
 <div class="pair"><input type="password" id="code" autocomplete="off" placeholder="Tempel kode perangkat"><button id="copyCode">Salin kode</button></div>
 <div class="row"><button id="newCode" class="mint">Buat kode</button><button id="attach">Hubungkan</button><button id="revoke">Cabut</button></div>
 <div class="row"><button id="test">Uji MCP</button><button id="share">Bagikan scene</button><button id="reload">Segarkan</button></div>
 <small>Kode berlaku hingga 24 jam. Scene hanya dikirim saat dibagikan. Pemegang kode dapat membaca salinan, log, dan mengirim usulan. Cache sementara bisa hilang lebih awal.</small>
 <div id="draft" hidden><span></span><div class="row"><button id="accept" class="mint">Terapkan</button><button id="reject">Tolak</button></div></div>
 <h4>Aktivitas server</h4><pre id="activity">Belum ada aktivitas.</pre>`,
  );
  const el = $("code");
  el.value = token;
  let draft = null,
    busy = false;
  function note(msg, ok = false) {
    if (el.isConnected) {
      $("status").textContent = msg;
      $("mcp").classList.toggle("connected", ok);
    }
  }
  function bind(id, fn) {
    $(id).onclick = async () => {
      if (busy) return;
      busy = true;
      try {
        await fn();
      } catch (e) {
        note(e.message);
      } finally {
        busy = false;
      }
    };
  }
  async function refresh(k = token) {
    if (!k) return note("Buat kode baru atau tempel kode yang ada.");
    const data = await send("status", null, k);
    if (!el.isConnected) return;
    if (k !== token) {
      save(k);
      logs.clear();
    }
    el.value = token;
    note("Terhubung · " + data.log.length + " aktivitas", true);
    const lines = data.log.map(
      (x) =>
        new Date(x.at).toLocaleTimeString("id-ID") +
        "  " +
        x.action +
        "  " +
        (x.ok ? "OK" : "Gagal") +
        "  " +
        x.ms +
        " ms",
    );
    $("activity").textContent = lines.join("\n") || "Terhubung. Tekan Uji MCP.";
    for (let i = data.log.length - 1; i >= 0; i--) {
      const id = data.log[i].at + data.log[i].action;
      if (!logs.has(id)) {
        logs.add(id);
        log("MCP · " + lines[i]);
      }
    }
    draft = data.draft;
    $("draft").hidden = !draft;
    if (draft)
      $("draft").firstChild.textContent =
        (draft.mode === "add" ? "Tambah objek" : "Ganti level") +
        " · " +
        draft.project.name +
        " · " +
        draft.project.objects
          .map((o) => o.name + " (" + o.type + ")")
          .join(", ");
  }
  bind("newCode", async () => {
    if (token && $("newCode").textContent !== "Ganti kode?") {
      $("newCode").textContent = "Ganti kode?";
      return note("Tekan lagi untuk mencabut kode lama dan membuat yang baru.");
    }
    if (token)
      try {
        await send("revoke");
      } catch (e) {
        if (!e.message.startsWith("Kode")) throw e;
      }
    const r = await send("pair", {}, null);
    save(r.token);
    el.value = token;
    logs.clear();
    $("newCode").textContent = "Buat kode";
    await refresh();
  });
  bind("attach", () => refresh(el.value.trim()));
  bind("reload", () => refresh());
  bind("revoke", async () => {
    await send("revoke");
    save("");
    el.value = "";
    $("activity").textContent = "Kode dicabut.";
    $("draft").hidden = true;
    note("Koneksi ditutup");
  });
  bind("share", async () => {
    await send("share", project());
    await refresh();
    note("Salinan scene dibagikan ke sesi ini.", true);
  });
  bind("test", async () => {
    const r = await send("", {
      jsonrpc: "2.0",
      method: "tools/list",
      params: {},
      id: 1,
    });
    await refresh();
    note("Terhubung · " + r.result.tools.length + " alat tersedia", true);
  });
  for (const [id, field] of [
    ["copyURL", "host"],
    ["copyCode", "code"],
  ])
    bind(id, async () => {
      if (!$(field).value) return note("Buat kode dahulu.");
      try {
        await navigator.clipboard.writeText($(field).value);
        $(id).textContent = "Tersalin";
      } catch {
        $(field).type = "text";
        $(field).select();
        note("Salin teks yang dipilih.");
      }
    });
  for (const id of ["accept", "reject"])
    bind(id, async () => {
      const d = draft;
      if (!d) return;
      if (
        id === "accept" &&
        d.mode === "add" &&
        project().objects.length >= 250
      )
        return note("Proyek penuh.");
      await send("resolve", { id: d.id });
      if (id === "accept") {
        apply(d);
        $("modal").close();
      } else await refresh();
    });
  const poll = () => {
    if (!el.isConnected || !$("modal").open) return clearInterval(timer);
    if (
      !busy &&
      !document.hidden &&
      token &&
      el.value === token &&
      !el.matches(":focus")
    )
      refresh().catch((e) => note(e.message));
  };
  timer = setInterval(poll, 9000);
  poll();
}
