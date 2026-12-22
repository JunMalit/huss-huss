# Huss Valley: design
Side-scrolling roguelike. Outrun the FOMO wall, beat the boss, pick 1 of 3 relics, repeat for 5 biomes, reach the party.

- Controls: move, JUMP, HIT (hold to repeat), HUSS (dash with brief immunity, costs half stamina).
- Meta: aura (kept on death) unlocks 5 weapons and 7 relics.
- Replay: each win unlocks a higher Heat (tougher, faster wall, more aura).
- Art: string sprites and rectangles at 320x180. No asset files or libraries.
- Code: Content.kt (data, save), Level.kt (generator), Game.kt (rules, no Android), MainActivity.kt (drawing, touch).
- Add content: append to the lists in Content.kt; new relic effects go in Game.kt.
- Ideas for later: sound, unique boss sprites, more room types, stable signing key.
