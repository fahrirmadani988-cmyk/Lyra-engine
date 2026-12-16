import fs from "node:fs";
import { build } from "esbuild";
const read = (f) => fs.readFileSync(f, "utf8"),
  b64 = (f) => fs.readFileSync(f).toString("base64");
const js = (
  await build({
    entryPoints: ["ui/main.js"],
    bundle: true,
    minify: true,
    write: false,
    target: "es2020",
    legalComments: "inline",
  })
).outputFiles[0].text;
const font = [400, 600]
  .map(
    (w) =>
      "@font-face{font-family:Inter;font-weight:" +
      w +
      ";src:url(data:font/woff2;base64," +
      b64(
        "node_modules/@fontsource/inter/files/inter-latin-" +
          w +
          "-normal.woff2",
      ) +
      ")}",
  )
  .join("");
const code = js
  .replace(
    "__KERNEL__",
    b64(
      process.argv.includes("--web")
        ? "web/kernel.wasm"
        : "target/wasm32-unknown-unknown/release/lyra_core.wasm",
    ),
  )
  .replace(/<\/script/gi, "<\\/script");
fs.mkdirSync("dist", { recursive: true });
let licenses = ["three/LICENSE", "lucide/LICENSE", "@fontsource/inter/LICENSE"]
  .map((n) => read("node_modules/" + n))
  .join("\n");
fs.writeFileSync(
  "dist/index.html",
  read("ui/index.html")
    .replace("/*STYLE*/", () => font + read("ui/style.css"))
    .replace("/*CODE*/", () => code) +
    "\n<!--" +
    licenses.replaceAll("--", "—") +
    "-->",
);
