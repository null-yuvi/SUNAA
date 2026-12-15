// Build the SUNAA logo drawables from assets/headphones_logo.svg (512x512, one black mark).
// The SVG paths use only M, c, C, Z, so they copy into Android vectors as-is.
// Run: bun tools/sunaa_logo_from_svg.mjs
import { readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";

const root = join(import.meta.dir, "..");
const svg = readFileSync(join(root, "assets/headphones_logo.svg"), "utf8");
const ds = [...svg.matchAll(/ d="([^"]+)"/g)].map(m => m[1]);
if (ds.length === 0) throw new Error("no paths in headphones_logo.svg");

// Logo bounds inside the 512 canvas (measured from the path numbers).
const minX = 36.6, minY = 26.9, maxX = 475.3, maxY = 476.6;
const bw = Math.ceil(maxX - minX), bh = Math.ceil(maxY - minY);

const vecFile = (wDp, hDp, vw, vh, inner, comment) =>
`<?xml version="1.0" encoding="utf-8"?>
<!-- ${comment} -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="${wDp}dp" android:height="${hDp}dp"
    android:viewportWidth="${vw}" android:viewportHeight="${vh}">
${inner}
</vector>
`;

// Fit the 512 logo into a vw x vh viewport at `fill` of the smaller side, centred.
function fit(fill, vw, vh, fillColor, comment) {
  const s = Math.min((vw * fill) / 512, (vh * fill) / 512);
  const tx = (vw - 512 * s) / 2, ty = (vh - 512 * s) / 2;
  const paths = ds.map(d =>
    `    <path android:fillColor="${fillColor}" android:fillType="evenOdd" android:pathData="${d}" />`).join("\n");
  return vecFile(vw, vh, vw, vh,
    `  <group android:scaleX="${s.toFixed(4)}" android:scaleY="${s.toFixed(4)}"\n      android:translateX="${tx.toFixed(2)}" android:translateY="${ty.toFixed(2)}">\n${paths}\n  </group>`,
    comment);
}

function box(wDp, hDp, vw, vh, fillColor, comment) {
  const paths = ds.map(d =>
    `    <path android:fillColor="${fillColor}" android:fillType="evenOdd" android:pathData="${d}" />`).join("\n");
  return vecFile(wDp, hDp, vw, vh,
    `  <group android:translateX="${-minX}" android:translateY="${-minY}">\n${paths}\n  </group>`,
    comment);
}

const appRes = join(root, "base/app/src/main/res/drawable");
const hostRes = join(root, "base/host-android/src/main/res/drawable");
const wearRes = join(root, "base/wear/src/main/res/drawable");
const write = (dir, name, content) => { writeFileSync(join(dir, name), content); console.error("wrote " + join(dir, name)); };

const BLACK = "#FF000000", WHITE = "#FFFFFFFF";
const FORE = "#FF1ED760"; // app accent green, as before

// Adaptive launcher foregrounds (logo at 66% of 108): solid black mark.
const ACCENTS = {
  "ic_launcher_foreground": BLACK,
  "ic_launcher_foreground_blue": BLACK,
  "ic_launcher_foreground_purple": BLACK,
  "ic_launcher_foreground_pink": BLACK,
  "ic_launcher_foreground_orange": BLACK,
};
for (const [name, fill] of Object.entries(ACCENTS)) {
  write(appRes, name + ".xml",
    fit(0.66, 108, 108, fill, "SUNAA launcher mark (foreground): the headphones logo."));
}
write(appRes, "ic_launcher_sunaa.xml",
  fit(0.66, 108, 108, WHITE, "SUNAA logo inside the adaptive-icon safe zone (white silhouette)."));
write(appRes, "ic_launcher_monochrome.xml",
  fit(0.66, 108, 108, WHITE, "SUNAA launcher mark (monochrome): the logo silhouette for themed icons."));
// Glyphs tinted by Compose
write(appRes, "ic_sunaa.xml", box(bw, bh, bw, bh, BLACK, "SUNAA logo silhouette (tintable glyph)."));
write(appRes, "at_about_splash.xml", box(bw, bh, bw, bh, WHITE, "SUNAA logo, white: drawn over the About page's emblem shape."));
// Notification marks (Android tints the alpha shape)
const notif = fit(0.92, 24, 24, WHITE, "SUNAA notification mark.");
write(appRes, "msp_ic_notification.xml", notif);
write(hostRes, "msp_ic_notification.xml", notif);
// Wear launcher
write(wearRes, "ic_launcher_foreground.xml",
  fit(0.66, 108, 108, BLACK, "SUNAA launcher mark (foreground)."));
write(wearRes, "ic_launcher_monochrome.xml",
  fit(0.66, 108, 108, WHITE, "SUNAA launcher mark (monochrome)."));
console.error("done, logo box", bw, "x", bh);
