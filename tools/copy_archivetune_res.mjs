import fs from "node:fs";
import path from "node:path";

const SRC = process.env.ARCHIVETUNE_RES;
const DST = "base/app/src/main/res";

const drawables =
  "account stats palette music_note extension motion_photos_on lyrics language notifications swipe auto_awesome directions_car ai wifi_proxy storage backup experiment link update info navigate_next close security arrow_forward arrow_back".split(
    /\s+/,
  );

let copied = 0;
for (const d of drawables) {
  const src = path.join(SRC, "drawable", `${d}.xml`);
  if (!fs.existsSync(src)) {
    console.log("MISSING DRAWABLE", d);
    continue;
  }
  const dst = path.join(DST, "drawable", `at_${d}.xml`);
  fs.mkdirSync(path.dirname(dst), { recursive: true });
  fs.copyFileSync(src, dst);
  copied++;
}
console.log("drawables copied:", copied);

const keys =
  "loading settings_profile_manage new_version_available dismiss permissions_title permissions_subtitle allow account settings_account_subtitle settings_stats_title settings_stats_subtitle appearance settings_appearance_subtitle settings_playback_title settings_playback_subtitle modules_title modules_subtitle archivetune_canvas canvas_settings_subtitle lyrics settings_lyrics_subtitle content settings_content_subtitle settings_media_notification_title settings_media_notification_subtitle settings_behavior_title settings_behavior_subtitle integration settings_integration_subtitle android_auto android_auto_settings_subtitle ai_integration ai_integration_desc internet settings_internet_subtitle storage settings_storage_subtitle backup_restore settings_backup_restore_subtitle settings_developer_options_title settings_developer_options_subtitle default_links open_supported_links open_app_settings_error updates settings_updates_subtitle about settings_about_subtitle settings_section_essentials settings_section_player_content back_button_desc settings".split(
    /\s+/,
  );

const xml = ["strings.xml", "archivetune_strings.xml"]
  .map((f) => fs.readFileSync(path.join(SRC, "values", f), "utf8"))
  .join("\n");
const entries = new Map();
const re = /<string name="([^"]+)"[^>]*>([\s\S]*?)<\/string>/g;
let m;
while ((m = re.exec(xml))) entries.set(m[1], m[2]);

const out = [
  '<?xml version="1.0" encoding="utf-8"?>',
  "<!--",
  "  ArchiveTune (2026) / (c) Rukamori - github.com/rukamori",
  "  GPL-3.0 License | Contributors: see git history",
  "  Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5",
  "",
  "  Strings of the transplanted Immersive Settings screens, copied from ArchiveTune commit",
  "  2973fbb with an at_ prefix so they cannot clash with SUNAA's own keys.",
  "-->",
  "<resources>",
];
const missing = [];
for (const k of keys) {
  if (entries.has(k)) out.push(`    <string name="at_${k}">${entries.get(k)}</string>`);
  else missing.push(k);
}
out.push("</resources>");
fs.mkdirSync(path.join(DST, "values"), { recursive: true });
fs.writeFileSync(path.join(DST, "values", "strings_archivetune.xml"), out.join("\n") + "\n");
console.log("strings written:", keys.length - missing.length, "missing:", missing.join(","));
