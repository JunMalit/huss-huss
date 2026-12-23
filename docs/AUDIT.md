# Audit, v2

## Found in v1
- Art: static string sprites and flat rectangles. Now: posable skeleton rig with outline and rim light, scarf, parallax, lighting.
- Combat: one instant hitbox, no anticipation, no hit feedback. Now: combos, hit-stop, shake, numbers, telegraphs, crits.
- Controls: four fixed buttons. Now: floating stick, multi-touch buttons, keyboard and gamepad.
- Every CI build had a new debug key, so updates could not install over each other. Now: fixed key in app/debug.keystore.
  It is public, so use it only for sideloading your own builds.
- No sound, no pause.

## Workflow notes
- extract.yml does replace files (`unzip -o`, `git add -A`).
- It cannot delete files: remove stale ones by hand.
- A zip containing `.github/workflows/*` will fail to push with the default token; edit workflows on GitHub instead.
- Uploading a zip identical to the repo makes `git commit` fail (harmless).
- `.github/workflows/test.txt` is a stray file and can be deleted.

## Not verified
This version was written without compiling or running it. If Build APK fails, the first `e:` lines of the log are what matter.
Balance is untuned: numbers live in Content.kt and Entities.kt.

## Next
Tune difficulty after playing, hand-tune boss tells, more chunks per district, mid-run save.
