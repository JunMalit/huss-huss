# Huss Valley: design

## Loop
5 districts x 2 stages; the second stage of each ends in a boss. After each stage: pick 1 of 3 perks, then a route modifier.
Death banks aura. Winning unlocks the next Heat (0-5).

## Combat
- 3-hit melee combos with wind-up, active and recovery; rolling cancels them.
- Every weapon has its own crit condition.
- Late roll into an attack = PERFECT: slow motion, guaranteed crits, skill recharge.
- Orange health can be won back by hitting foes.
- Down+Jump in the air = slam. Heavy weapons and REFLECT bounce shots.

## Freshness
14 weapons with random affixes, 7 skills, 24 perks, 9 foes plus elites, 5 bosses, 6 route modifiers,
blueprint drops, quests, permanent gym upgrades, outfits.

## Code (app/src/main/java/com/huss/valley)
Only MainActivity.kt touches Android.
- Gfx (pixel canvas, font), Rig (skeletal sprites, poses), Render (world)
- App (menus, HUD, touch), Sfx (synth)
- Content (all data, save), Level (chunk generator), Entities, Game (player), Foes (AI, physics)

## Adding things
- Weapon/skill/perk/outfit: add to the list in Content.kt (skills and perks also need an effect in Game.kt).
- Level chunk: add 9 strings of 16 characters in Level.kt. Legend: # solid, = platform, ^ spikes, J bounce pad,
  e foe, f flyer, c chest, b crate, L lamp.
- Animation: edit joint angles in Poses (Rig.kt).
