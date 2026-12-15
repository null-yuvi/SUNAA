// Rasterize assets/headphones_logo.svg to assets/headphones_mark.png (512, black on transparent).
// Even-odd fill by scanline ray casting over flattened cubic paths. Run: bun tools/render_headphones_mark.mjs
import { readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";

const root = join(import.meta.dir, "..");
const svg = readFileSync(join(root, "assets/headphones_logo.svg"), "utf8");
const ds = [...svg.matchAll(/ d="([^"]+)"/g)].map(m => m[1]);

function tokenize(d) { return d.match(/[McCZ]|-?\d*\.?\d+(?:e[-+]?\d+)?/gi); }
function flatten(d, n = 32) {
  const t = tokenize(d); const pts = [];
  let i = 0, cmd = null, x = 0, y = 0, sx = 0, sy = 0;
  const cubic = (p0, p1, p2, p3) => {
    for (let k = 1; k <= n; k++) {
      const u = 1 - k / n, tt = k / n;
      pts.push([
        u*u*u*p0[0] + 3*u*u*tt*p1[0] + 3*u*tt*tt*p2[0] + tt*tt*tt*p3[0],
        u*u*u*p0[1] + 3*u*u*tt*p1[1] + 3*u*tt*tt*p2[1] + tt*tt*tt*p3[1],
      ]);
    }
  };
  while (i < t.length) {
    if (/^[McCZ]$/.test(t[i])) { cmd = t[i++]; if (cmd === "Z") { x = sx; y = sy; pts.push([x, y]); continue; } }
    if (cmd === "M") { x = +t[i++]; y = +t[i++]; sx = x; sy = y; pts.push([x, y]); cmd = "c"; continue; }
    if (cmd === "c" || cmd === "C") {
      const a = +t[i++], b = +t[i++], c = +t[i++], dd = +t[i++], e = +t[i++], f = +t[i++];
      const p1 = cmd === "c" ? [x + a, y + b] : [a, b];
      const p2 = cmd === "c" ? [x + c, y + dd] : [c, dd];
      const p3 = cmd === "c" ? [x + e, y + f] : [e, f];
      cubic([x, y], p1, p2, p3);
      x = p3[0]; y = p3[1];
      continue;
    }
    throw new Error("cmd " + cmd);
  }
  return pts;
}

const W = 512, H = 512;
const alpha = new Uint8Array(W * H);
const polys = ds.map(d => flatten(d));
for (const poly of polys) {
  let yMin = Infinity, yMax = -Infinity;
  for (const p of poly) { if (p[1] < yMin) yMin = p[1]; if (p[1] > yMax) yMax = p[1]; }
  const y0 = Math.max(0, Math.floor(yMin)), y1 = Math.min(H - 1, Math.ceil(yMax));
  for (let y = y0; y <= y1; y++) {
    const yc = y + 0.5;
    const xs = [];
    for (let k = 0; k < poly.length - 1; k++) {
      const [xa, ya] = poly[k], [xb, yb] = poly[k + 1];
      if ((ya <= yc && yb > yc) || (yb <= yc && ya > yc)) {
        xs.push(xa + ((yc - ya) / (yb - ya)) * (xb - xa));
      }
    }
    xs.sort((a, b) => a - b);
    for (let k = 0; k + 1 < xs.length; k += 2) {
      const xa = Math.max(0, Math.ceil(xs[k] - 0.5)), xb = Math.min(W - 1, Math.floor(xs[k + 1] - 0.5));
      for (let x = xa; x <= xb; x++) alpha[y * W + x] ^= 255;
    }
  }
}
let black = 0;
for (let i = 0; i < alpha.length; i++) if (alpha[i]) black++;
console.error("mark pixels:", black);

// ---- minimal PNG encode (RGBA8) ----
function crc32(buf) {
  let table = crc32.table;
  if (!table) {
    table = crc32.table = new Int32Array(256);
    for (let n = 0; n < 256; n++) { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1; table[n] = c; }
  }
  let c = 0xffffffff;
  for (let i = 0; i < buf.length; i++) c = table[(c ^ buf[i]) & 255] ^ (c >>> 8);
  return (c ^ 0xffffffff) >>> 0;
}
function chunk(type, data) {
  const len = Buffer.alloc(4); len.writeUInt32BE(data.length);
  const td = Buffer.concat([Buffer.from(type, "ascii"), data]);
  const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(td));
  return Buffer.concat([len, td, crc]);
}
import { deflateSync } from "node:zlib";
const raw = Buffer.alloc(H * (1 + W * 4));
for (let y = 0; y < H; y++) {
  raw[y * (1 + W * 4)] = 0;
  for (let x = 0; x < W; x++) {
    const o = y * (1 + W * 4) + 1 + x * 4, a = alpha[y * W + x];
    raw[o] = 0; raw[o + 1] = 0; raw[o + 2] = 0; raw[o + 3] = a;
  }
}
const ihdr = Buffer.alloc(13);
ihdr.writeUInt32BE(W, 0); ihdr.writeUInt32BE(H, 4);
ihdr[8] = 8; ihdr[9] = 6; ihdr[10] = 0; ihdr[11] = 0; ihdr[12] = 0;
const png = Buffer.concat([
  Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]),
  chunk("IHDR", ihdr),
  chunk("IDAT", deflateSync(raw)),
  chunk("IEND", Buffer.alloc(0)),
]);
const out = join(root, "assets/headphones_mark.png");
writeFileSync(out, png);
console.error("wrote", out, png.length, "bytes");
