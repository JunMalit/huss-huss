# Audit, v5

## New in v5
- Town maps with crossroads, dead ends, minimap, one or two exits. Route menu replaced by the gates.
- No more gaps too low to walk under; huss rush no longer drops the hero into a wall.
- Huss rush: shorter window, less damage, rationed effects. Stronger parry. Longer boomerang throws.

Unit tests pass on the JVM. The Android build and feel on a phone are untested.

## New in v3
- Art redrawn as chunky pixel art: new hero, foes, bosses, tiles, district backdrops, HUD and menus.
- Huss rush, parry, guard, air aim.
- New weapons and shields, rolled traits, status reactions, Vibe Shards, droppable gear.
- v2 saves load unchanged.

## Verified for v3
Game code compiled with Kotlin 2.0.21 and ran headless. MainActivity.kt and the Android build were not
compiled here: Build APK is the first real check. Speed on a phone and balance are untested.

## Workflow notes
- extract.yml does replace files (`unzip -o`, `git add -A`).
- It cannot delete files: remove stale ones by hand.
- A zip containing `.github/workflows/*` will fail to push with the default token; edit workflows on GitHub instead.
- Uploading a zip identical to the repo makes `git commit` fail (harmless).
- `.github/workflows/test.txt` is a stray file and can be deleted.

## Next
Tune timing windows and difficulty after playing.
