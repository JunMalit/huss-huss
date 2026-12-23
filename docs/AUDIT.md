# Audit, v3

## New in v3
- Art redrawn at twice the resolution in each direction, with lit sprites, rim light and new scenery.
- Flurry rush, parry, guard, air aim.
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
