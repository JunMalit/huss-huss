# Huss Valley: design

## Loop
5 districts x 2 stages; the second stage of each ends in a boss. After each stage: pick 1 of 3 perks, then a route modifier.
Death banks aura. Winning unlocks the next Heat (0-5).

## Combat
- 3-hit melee combos with wind-up, active and recovery; rolling cancels them.
- Perfect dodge: roll just as a hit is about to land. Foes slow to a crawl; press HIT for a huss rush,
  then mash HIT: every press is one hit and one "huss!". 2.4s, up to 10 hits (3s and 14 with HUSS KING).
  The last hit launches; if time runs out after 4 or more hits the finisher fires on its own.
- Bullet time: hold THROW in mid air. Time slows, the movement stick aims, letting go throws.
- Parry: tap PARRY just as a hit lands. Staggers the foe, reflects shots. Three parries drop a boss.
- Guard: hold PARRY. Costs stamina; an empty bar breaks the guard.
- Red "!!" attacks cannot be parried or guarded. A white glint marks the moment to parry.
- Down+Jump in the air = slam. Orange health can be won back by hitting foes.

## Builds
- Gear: melee, ranged, shield, skill. Replacing one drops the old one, traits and all.
- Rarity is the number of rolled traits (0 to 3): white, blue, purple, gold.
- Vibe Shards raise RAGE, FOCUS or CHILL; gear of that colour gains 15% per level. One shard lies in every
  stage and bosses drop another.
- Statuses: burn, bleed, freeze, soak, grease, shock. Reactions: grease+fire (flambe, spreads), soak+zap
  (short circuit, chains), soak+ice (long freeze), frozen+heavy hit (shatter), 5 bleed stacks (burst).

## Look
Chunky pixel art: one art pixel per game unit, ink outlines, warm rim light, dithered skies and glows.
Teal-hooded hero with mint eyes and a long pink scarf; foes have big eyes that turn red on wind-up.
Each district has its own palette and skyline. Touch controls are thin rings so the street shows through.

## Freshness
35 weapons and shields, 30 traits, 7 skills, 31 perks, 9 foes plus elites, 5 bosses, 6 route modifiers,
blueprint drops, quests, permanent gym upgrades, outfits.

## Code (app/src/main/java/com/huss/valley)
Only MainActivity.kt touches Android.
- Gfx (pixel canvas at 1 pixel per game unit, fonts), Sprite (lit character drawing), Rig (hero, poses),
  Creatures (foes and bosses), Art (weapons, icons), Backdrop (districts, skies), Scenery (tiles), Render (world)
- App (menus, HUD, touch), Sfx (synth)
- Content (all data, save), Level (chunk generator), Entities (gear, traits), Game (player),
  Combat (parry, huss, statuses, drops), Foes (AI, physics)

## Adding things
- Weapon: add at the END of the list in Content.kt (the save stores positions), then draw it in Art.kt.
- Trait: add to Trait in Entities.kt and give it an effect in Combat.kt.
- Skill/perk/outfit: add to Content.kt (skills and perks also need an effect in Game.kt).
- Level chunk: add 9 strings of 16 characters in Level.kt. Legend: # solid, = platform, ^ spikes, J bounce pad,
  e foe, f flyer, c chest, b crate, L lamp.
- Animation: edit joint angles in Poses (Rig.kt).
