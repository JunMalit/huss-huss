# Huss Valley: design

## Loop
5 districts x 2 stages; the second stage of each ends in a boss. After each stage: pick 1 of 3 perks, then a route modifier.
Death banks aura. Winning unlocks the next Heat (0-5).

## Combat
- 3-hit melee combos with wind-up, active and recovery; rolling cancels them.
- Perfect dodge: roll just as a hit is about to land. Foes slow to a crawl; press HIT for a flurry rush
  (8 hits, 12 with FLURRY KING, finisher launches). Mashing speeds it up.
- Parry: tap PARRY just as a hit lands. Staggers the foe, reflects shots. Three parries drop a boss.
- Guard: hold PARRY. Costs stamina; an empty bar breaks the guard.
- Red "!!" attacks cannot be parried or guarded. A white glint marks the moment to parry.
- Hold THROW in mid air to slow time and aim.
- Down+Jump in the air = slam. Orange health can be won back by hitting foes.

## Builds
- Gear: melee, ranged, shield, skill. Replacing one drops the old one, traits and all.
- Rarity is the number of rolled traits (0 to 3): white, blue, purple, gold.
- Vibe Shards raise RAGE, FOCUS or CHILL; gear of that colour gains 15% per level. One shard lies in every
  stage and bosses drop another.
- Statuses: burn, bleed, freeze, soak, grease, shock. Reactions: grease+fire (flambe, spreads), soak+zap
  (short circuit, chains), soak+ice (long freeze), frozen+heavy hit (shatter), 5 bleed stacks (burst).

## Freshness
35 weapons and shields, 30 traits, 7 skills, 31 perks, 9 foes plus elites, 5 bosses, 6 route modifiers,
blueprint drops, quests, permanent gym upgrades, outfits.

## Code (app/src/main/java/com/huss/valley)
Only MainActivity.kt touches Android.
- Gfx (pixel canvas at 2 pixels per game unit, font), Sprite (lit character drawing), Rig (skeletons, poses),
  Art (weapons, icons), Scenery (tiles), Render (world)
- App (menus, HUD, touch), Sfx (synth)
- Content (all data, save), Level (chunk generator), Entities (gear, traits), Game (player),
  Combat (parry, flurry, statuses, drops), Foes (AI, physics)

## Adding things
- Weapon: add at the END of the list in Content.kt (the save stores positions), then draw it in Art.kt.
- Trait: add to Trait in Entities.kt and give it an effect in Combat.kt.
- Skill/perk/outfit: add to Content.kt (skills and perks also need an effect in Game.kt).
- Level chunk: add 9 strings of 16 characters in Level.kt. Legend: # solid, = platform, ^ spikes, J bounce pad,
  e foe, f flyer, c chest, b crate, L lamp.
- Animation: edit joint angles in Poses (Rig.kt).
