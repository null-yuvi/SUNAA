#!/usr/bin/env bash
# Renames the app everywhere: SUNAA -> SUNAA (text, comments, resources, file names).
# Persisted identifiers (prefs keys, the backup schema, the built-in source id and the old
# download folder) are put back after the run, so an installed app keeps its data.
set -euo pipefail
cd "$(dirname "$0")/.."

files=$(grep -rIl -i "sunaa" . \
  --exclude-dir=.git --exclude-dir=build --exclude-dir=.gradle --exclude-dir=node_modules \
  --exclude-dir=third_party --exclude-dir=.cloud-attachments --exclude="*.log" || true)

echo "$files" | while read -r f; do
  [ -z "$f" ] && continue
  perl -pi -e 's/SUNAA/SUNAA/g; s/SUNAA/SUNAA/g; s/sunaa/sunaa/g; s/SUNAA/SUNAA/g' "$f"
done

# File names too.
find . -iname "*sunaa*" -not -path "./.git/*" -not -path "*/build/*" -not -path "./third_party/*" | while read -r f; do
  dir=$(dirname "$f"); base=$(basename "$f")
  new=$(echo "$base" | sed 's/SUNAA/SUNAA/g; s/SUNAA/SUNAA/g; s/sunaa/sunaa/g; s/SUNAA/SUNAA/g')
  [ "$base" = "$new" ] || mv "$f" "$dir/$new"
done

echo done
