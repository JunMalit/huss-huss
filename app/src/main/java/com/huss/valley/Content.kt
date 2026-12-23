package com.huss.valley

enum class Style {
    BLADE, DAGGER, HEAVY, SPEAR, WHIP, BALL, BOOMERANG, SHOT, HORN, LOB, SPREAD, SHIELD;

    val ranged get() = this == BALL || this == BOOMERANG || this == SHOT || this == LOB || this == SPREAD
    val melee get() = !ranged && this != SHIELD
}

/** The three build colours. A Vibe Shard raises one; gear of that colour hits harder for it. */
enum class Vibe(val title: String, val color: Int, val desc: String) {
    RAGE("RAGE", 0xFF5060, "RED GEAR +15%. +8 HP"),
    FOCUS("FOCUS", 0xB070FF, "PURPLE GEAR AND SKILLS +15%. +8 HP"),
    CHILL("CHILL", 0x50E890, "GREEN GEAR +15%. +16 HP. MORE GUARD")
}

enum class Status { BURN, BLEED, FREEZE, SOAK, GREASE, SHOCK }
enum class Crit(val text: String) {
    THIRD("3RD COMBO HIT CRITS"), BACK("CRITS FROM BEHIND"), AFTER_ROLL("CRITS JUST AFTER A ROLL"),
    STUNNED("CRITS STUNNED FOES"), TIP("CRITS AT MAX RANGE"), MULTI("CRITS WHEN HITTING 2+"),
    LOW("CRITS FOES UNDER HALF HP"), AIRBORNE("CRITS AIRBORNE FOES"), BLEEDING("CRITS BLEEDING FOES"),
    BURNING("CRITS BURNING FOES"), BOUNCED("CRITS AFTER A BOUNCE"), FAR("CRITS FROM FAR AWAY"),
    RETURNING("CRITS ON THE WAY BACK"), CLOSE("CRITS UP CLOSE"),
    FROZEN("CRITS FROZEN FOES"), SOAKED("CRITS SOAKED FOES"), GREASED("CRITS GREASY FOES"),
    PARRIED("CRITS AFTER A PARRY")
}

class Weapon(val name: String, val style: Style, val art: WeaponArt, val dmg: Int, val speed: Float,
             val reach: Float, val crit: Crit, val color: Int, val cost: Int,
             val vibe: Vibe, val inflicts: Status? = null)

class Skill(val name: String, val desc: String, val cool: Float, val color: Int, val cost: Int)
class Perk(val name: String, val desc: String, val cost: Int, val stacks: Boolean = false)
class Upgrade(val name: String, val desc: String, val max: Int, val base: Int)
class Outfit(val name: String, val body: Int, val scarf: Int, val eyes: Int, val cost: Int)

enum class Mod(val title: String, val desc: String) {
    NONE("MAIN STREET", "NOTHING WEIRD. JUST GO."),
    RUSH("RUSH HOUR", "FAST FOMO WALL. AURA +50%"),
    ELITE("VIP SECTION", "MORE ELITES. MORE BLUEPRINTS"),
    BLACKOUT("BLACKOUT", "DARK. AURA +50%"),
    MOON("MOON BOOTS", "LOW GRAVITY"),
    HAPPY("HAPPY HOUR", "MORE CHESTS AND MORE FOES"),
    GLASS("HOT TAKES", "EVERYONE HITS 50% HARDER")
}

class Biome(val name: String, val skyTop: Int, val skyLow: Int, val far: Int, val near: Int,
            val ground: Int, val edge: Int, val detail: Int, val light: Int)

enum class Pattern { LEAP, CHARGE, VOLLEY, RING, RAIN, SUMMON, BOUNCE, WAVE }
class BossDef(val name: String, val look: Look, val weapon: WeaponArt, val hp: Int, val shot: Int,
              val patterns: List<Pattern>)

object Content {
    const val STAGES = 10
    const val MAX_HEAT = 5

    val weapons = listOf(
        Weapon("BARE HANDS", Style.DAGGER, WeaponArt.NONE, 8, .9f, 16f, Crit.THIRD, 0xF0D0B0, 0, Vibe.RAGE),
        Weapon("FOIL KATANA", Style.BLADE, WeaponArt.SWORD, 14, 1f, 30f, Crit.BACK, 0x90D8FF, 0, Vibe.RAGE),
        Weapon("BASKETBALL", Style.BALL, WeaponArt.BALL, 14, 1f, 0f, Crit.BOUNCED, 0xFF9040, 0, Vibe.FOCUS),
        Weapon("FRYING PAN", Style.HEAVY, WeaponArt.PAN, 24, 1f, 28f, Crit.STUNNED, 0xFFC070, 120, Vibe.CHILL),
        Weapon("TWIN SPORKS", Style.DAGGER, WeaponArt.DAGGER, 9, .8f, 20f, Crit.AFTER_ROLL, 0xC0FFF0, 150, Vibe.RAGE),
        Weapon("JUMP ROPE", Style.WHIP, WeaponArt.ROPE, 12, 1f, 52f, Crit.TIP, 0xFF6090, 220, Vibe.FOCUS),
        Weapon("MOP SPEAR", Style.SPEAR, WeaponArt.SPEAR, 15, 1.05f, 44f, Crit.MULTI, 0xC0B0FF, 250, Vibe.CHILL),
        Weapon("SLINGSHOT", Style.SHOT, WeaponArt.SLING, 13, 1f, 0f, Crit.FAR, 0xE0E0E0, 250, Vibe.FOCUS),
        Weapon("NEON BAT", Style.BLADE, WeaponArt.BAT, 16, 1.1f, 28f, Crit.AIRBORNE, 0x50FFC0, 320, Vibe.RAGE),
        Weapon("FRISBEE", Style.BOOMERANG, WeaponArt.DISC, 13, 1f, 0f, Crit.RETURNING, 0xFF60A0, 350, Vibe.FOCUS),
        Weapon("CLEAVER", Style.BLADE, WeaponArt.CLEAVER, 15, 1.05f, 26f, Crit.BLEEDING, 0xFF5060, 420, Vibe.RAGE, Status.BLEED),
        Weapon("SPARKLER", Style.DAGGER, WeaponArt.SPARK, 8, .85f, 24f, Crit.BURNING, 0xFFD040, 450, Vibe.FOCUS, Status.BURN),
        Weapon("GYM PLATE", Style.HEAVY, WeaponArt.PLATE, 34, 1.3f, 26f, Crit.LOW, 0xB0B0E0, 550, Vibe.CHILL),
        Weapon("AIRHORN", Style.HORN, WeaponArt.HORN, 18, 1.2f, 66f, Crit.CLOSE, 0xFFF0A0, 700, Vibe.CHILL),

        // Anything new goes on the end: the save stores these by position.
        Weapon("PIZZA CUTTER", Style.DAGGER, WeaponArt.CUTTER, 9, .78f, 22f, Crit.BLEEDING, 0xFF8070, 260, Vibe.RAGE, Status.BLEED),
        Weapon("HOCKEY STICK", Style.BLADE, WeaponArt.HOCKEY, 16, 1.05f, 34f, Crit.LOW, 0xC8E8FF, 300, Vibe.CHILL),
        Weapon("SELFIE STICK", Style.SPEAR, WeaponArt.SELFIE, 14, .95f, 52f, Crit.TIP, 0x90E0FF, 340, Vibe.FOCUS),
        Weapon("KEYTAR", Style.HEAVY, WeaponArt.KEYTAR, 26, 1.1f, 32f, Crit.MULTI, 0xFF60E0, 600, Vibe.FOCUS, Status.SHOCK),
        Weapon("SNOW SHOVEL", Style.HEAVY, WeaponArt.SHOVEL, 25, 1.05f, 36f, Crit.FROZEN, 0xA0E8FF, 380, Vibe.CHILL),
        Weapon("FROZEN TUNA", Style.BLADE, WeaponArt.TUNA, 15, 1.1f, 30f, Crit.SOAKED, 0x80D0FF, 420, Vibe.CHILL, Status.FREEZE),
        Weapon("GLOWSTICKS", Style.DAGGER, WeaponArt.GLOW, 9, .75f, 23f, Crit.AFTER_ROLL, 0x70FF70, 320, Vibe.FOCUS),
        Weapon("SKATEBOARD", Style.HEAVY, WeaponArt.BOARD, 29, 1.2f, 30f, Crit.AIRBORNE, 0xFFB040, 460, Vibe.RAGE),
        Weapon("UMBRELLA", Style.SPEAR, WeaponArt.BROLLY, 15, 1f, 40f, Crit.PARRIED, 0xFF6080, 0, Vibe.CHILL),
        Weapon("EXTINGUISHER", Style.HORN, WeaponArt.EXTING, 15, 1.15f, 60f, Crit.BURNING, 0xE8F8FF, 650, Vibe.CHILL, Status.SOAK),
        Weapon("TRAFFIC CONE", Style.BLADE, WeaponArt.CONE, 17, 1.15f, 28f, Crit.STUNNED, 0xFF8030, 0, Vibe.CHILL),
        Weapon("FAIRY LIGHTS", Style.WHIP, WeaponArt.LIGHTS, 11, .95f, 56f, Crit.GREASED, 0xFFE070, 500, Vibe.FOCUS, Status.SHOCK),
        Weapon("PAINTBALL", Style.SHOT, WeaponArt.PAINT, 7, .5f, 0f, Crit.FAR, 0x60FF90, 450, Vibe.FOCUS),
        Weapon("WATER BALLOON", Style.LOB, WeaponArt.BALLOON, 14, 1.2f, 0f, Crit.BURNING, 0x50A0FF, 0, Vibe.CHILL, Status.SOAK),
        Weapon("DART SET", Style.SPREAD, WeaponArt.DART, 7, 1.1f, 0f, Crit.BLEEDING, 0xE0E8F0, 360, Vibe.RAGE),
        Weapon("ROMAN CANDLE", Style.SHOT, WeaponArt.CANDLE, 11, 1.15f, 0f, Crit.GREASED, 0xFF7030, 480, Vibe.FOCUS, Status.BURN),
        Weapon("VINYL RECORD", Style.BOOMERANG, WeaponArt.VINYL, 15, 1.1f, 0f, Crit.RETURNING, 0xC070FF, 520, Vibe.RAGE),
        Weapon("FRY OIL", Style.LOB, WeaponArt.OIL, 10, 1.3f, 0f, Crit.FAR, 0xE8C040, 300, Vibe.RAGE, Status.GREASE),

        // Shields: tap PARRY just as a hit lands, or hold it to guard.
        Weapon("BIN LID", Style.SHIELD, WeaponArt.LID, 14, 1f, 0f, Crit.PARRIED, 0xB0C0D0, 0, Vibe.CHILL),
        Weapon("STOP SIGN", Style.SHIELD, WeaponArt.STOP, 30, 1f, 0f, Crit.PARRIED, 0xFF4050, 400, Vibe.RAGE),
        Weapon("DISCO MIRROR", Style.SHIELD, WeaponArt.MIRROR, 18, 1f, 0f, Crit.PARRIED, 0xE0F0FF, 500, Vibe.FOCUS),
        Weapon("POOL FLOAT", Style.SHIELD, WeaponArt.FLOAT, 10, 1f, 0f, Crit.PARRIED, 0xFF80B0, 250, Vibe.CHILL, Status.SOAK))

    val firstShield get() = weapons.indexOfFirst { it.style == Style.SHIELD }


    val skills = listOf(
        Skill("SODA BOMB", "THROWN EXPLOSION", 6f, 0xFF8040, 0),
        Skill("ICE BAG", "FREEZE NEARBY FOES", 9f, 0x80E0FF, 150),
        Skill("BOOMBOX", "DEPLOY A DAMAGE TURRET", 11f, 0xC070FF, 250),
        Skill("HUSS SHOUT", "BLAST FOES AND ERASE SHOTS", 7f, 0x40F0D0, 300),
        Skill("GROUP CHAT", "CHAIN LIGHTNING", 8f, 0xF0F060, 400),
        Skill("WET FLOOR", "TRAP THAT STUNS AND CUTS", 6f, 0xF0C030, 350),
        Skill("HYPE MODE", "DOUBLE ATTACK SPEED, 4S", 14f, 0xFF50A0, 600))

    val perks = listOf(
        Perk("PROTEIN", "+25 MAX HP", 0, true),
        Perk("CREATINE", "+15% DAMAGE", 0, true),
        Perk("WATER JUG", "FULL HEAL, +1 FLASK", 0, true),
        Perk("FRESH KICKS", "RUN FASTER", 0),
        Perk("BIG LUNGS", "SKILLS RECHARGE 30% FASTER", 0),
        Perk("HEADBAND", "LONGER SAFETY AFTER HITS", 0),
        Perk("CRIT DIARY", "CRITS DEAL 40% MORE", 0),
        Perk("LEECH BAND", "KOS RESTORE 3 HP", 0),
        Perk("THICK HOODIE", "TAKE 20% LESS DAMAGE", 0),
        Perk("MAGNET", "PULL AURA FROM FAR AWAY", 0),
        Perk("TRIPLE JUMP", "ONE MORE AIR JUMP", 100),
        Perk("SPIKY ROLL", "ROLLING THROUGH FOES HURTS", 140),
        Perk("HOT SAUCE", "HITS MAY IGNITE", 160),
        Perk("PAPER CUTS", "HITS MAY BLEED", 160),
        Perk("BRAIN FREEZE", "HITS MAY FREEZE", 220),
        Perk("METEOR KNEES", "SLAMS MAKE SHOCKWAVES", 200),
        Perk("REFLECT", "YOUR SWINGS BOUNCE SHOTS", 260),
        Perk("AURA FARM", "+50% AURA", 280),
        Perk("COMEBACK ARC", "+40% DAMAGE UNDER HALF HP", 300),
        Perk("DOMINO", "KOS MAKE FOES EXPLODE", 360),
        Perk("ADRENALINE", "KOS SPEED UP ATTACKS", 320),
        Perk("SPARE FLASK", "+2 FLASKS NOW", 200),
        Perk("MAIN CHARACTER", "+30% DAMAGE AT FULL HP", 340),
        Perk("SECOND WIND", "SURVIVE ONE KO", 600),
        Perk("FLURRY KING", "FLURRY RUSH: 4 MORE HITS", 0),
        Perk("PARRY PARTY", "PARRIES REFILL YOUR SKILL", 0),
        Perk("KINDLING", "+35% VS BURNING FOES", 0),
        Perk("BAD MIX", "+15% PER STATUS ON A FOE", 250),
        Perk("IRON GRIP", "GUARDING COSTS HALF", 180),
        Perk("LONG FUSE", "STATUSES LAST 60% LONGER", 220),
        Perk("ROLL MODEL", "PERFECT DODGE WINDOW IS WIDER", 320))

    val upgrades = listOf(
        Upgrade("GYM CARD", "+10 MAX HP", 5, 80),
        Upgrade("BIG BOTTLE", "+1 HEAL FLASK", 2, 250),
        Upgrade("COACHING", "+6% DAMAGE", 5, 120),
        Upgrade("CLOUT", "+10% AURA", 4, 150),
        Upgrade("PREGAME", "START WITH A RANDOM PERK", 1, 600))

    val outfits = listOf(
        Outfit("OG", 0x2EA0AA, 0xFF5070, 0x78FFF0, 0),
        Outfit("CRIMSON", 0xB83048, 0xF0D040, 0xFFF0A0, 100),
        Outfit("MIDNIGHT", 0x34407C, 0x60E0FF, 0x60E0FF, 200),
        Outfit("SLIME", 0x58A840, 0xB060FF, 0xE0FF60, 300),
        Outfit("GHOST", 0xC8C8E0, 0x8080B0, 0xFF4060, 450),
        Outfit("GOLD", 0xD8A020, 0xFFFFFF, 0xFFFFFF, 900))

    val biomes = listOf(
        Biome("HUSS VALLEY", 0x141030, 0x6A3C78, 0x3A2858, 0x281C40, 0x3A2A30, 0x70B860, 0x5A4448, 0xFFD080),
        Biome("BURGER ALLEY", 0x240E1C, 0xB05038, 0x5A2A38, 0x38182A, 0x3C3040, 0xE0A040, 0x584858, 0xFF9050),
        Biome("NIGHT COURT", 0x040818, 0x23507A, 0x183458, 0x0E2040, 0x54342C, 0xE87830, 0x704838, 0x90C0FF),
        Biome("IRON GYM", 0x0C0C12, 0x503040, 0x2C2C3A, 0x1C1C28, 0x34343E, 0xC04860, 0x50505E, 0xFF6070),
        Biome("THE PARTY", 0x10041C, 0x701878, 0x3C1458, 0x240C3C, 0x241A38, 0x40E8D0, 0x3C2C58, 0xFF60E0))

    val bosses = listOf(
        BossDef("THE MAILMAN", Look(0x3858A8, 0x283050, 0xD8A078, Hat.MAILCAP, 0x3050A0, 0xFFF080, 1.25f),
            WeaponArt.NONE, 420, 0xE0C090, listOf(Pattern.LEAP, Pattern.VOLLEY, Pattern.CHARGE)),
        BossDef("BIG UNWRAPPED", Look(0xE0D0A0, 0x604030, 0xD08858, Hat.CROWN, 0xF0C030, 0xFF3030, 1.6f),
            WeaponArt.PAN, 650, 0xC88840, listOf(Pattern.LEAP, Pattern.RAIN, Pattern.SUMMON)),
        BossDef("BALL HOG", Look(0xE87028, 0xF0F0F0, 0x8A5A40, Hat.CAP, 0x202040, 0x80FFFF, 1.2f),
            WeaponArt.BALL, 850, 0xFF9040, listOf(Pattern.BOUNCE, Pattern.LEAP, Pattern.VOLLEY)),
        BossDef("REP COUNTER", Look(0xC03050, 0x202028, 0xC89070, Hat.BALD, 0x403030, 0xFFFFFF, 1.75f),
            WeaponArt.PLATE, 1100, 0xC0C0D0, listOf(Pattern.CHARGE, Pattern.WAVE, Pattern.RAIN)),
        BossDef("DJ EVERYONE", Look(0x7030C0, 0x202040, 0xE0B090, Hat.HEADPHONES, 0x40F0D0, 0xFF40E0, 1.3f),
            WeaponArt.PHONE, 1500, 0xFF60E0, listOf(Pattern.RING, Pattern.RAIN, Pattern.WAVE, Pattern.SUMMON, Pattern.CHARGE)))
}

class Save(
    var aura: Int = 0, var weapon: Int = 1, var skill: Int = 0, var outfit: Int = 0,
    var heat: Int = 0, var maxHeat: Int = 0, var best: Int = 0, var runs: Int = 0, var wins: Int = 0,
    var kos: Int = 0, var bosses: Int = 0, var perfects: Int = 0, var music: Int = 1, var ranged: Int = 2,
    var shield: Int = Content.firstShield, var parries: Int = 0,
    val owned: MutableSet<String> = mutableSetOf(),
    val levels: IntArray = IntArray(8),
    val claimed: MutableSet<String> = mutableSetOf()
) {
    fun has(name: String, cost: Int) = cost == 0 || name in owned
    fun buy(name: String, cost: Int): Boolean {
        if (has(name, cost) || aura < cost) return false
        aura -= cost
        owned.add(name)
        return true
    }
    fun upgradeCost(i: Int) = Content.upgrades[i].base * (levels[i] + 1)
    fun upgrade(i: Int): Boolean {
        if (levels[i] >= Content.upgrades[i].max || aura < upgradeCost(i)) return false
        aura -= upgradeCost(i)
        levels[i]++
        return true
    }

    fun encode(): String {
        val nums = listOf(aura, weapon, skill, outfit, heat, maxHeat, best, runs, wins, kos, bosses, perfects, music, ranged, shield, parries)
        return listOf("v3", nums.joinToString(","), owned.joinToString(","), levels.joinToString(","),
            claimed.joinToString(",")).joinToString(";")
    }

    companion object {
        fun decode(s: String?): Save {
            val p = s?.split(";") ?: return Save()
            // v2 saves (the last release) have two numbers fewer and must keep working.
            if (p.size != 5 || (p[0] != "v2" && p[0] != "v3")) return Save()
            val n = p[1].split(",").map { it.toIntOrNull() ?: 0 }
            if (n.size != if (p[0] == "v2") 14 else 16) return Save()
            fun pick(i: Int, fallback: Int, ok: (Style) -> Boolean) =
                if (i in Content.weapons.indices && ok(Content.weapons[i].style)) i else fallback
            val save = Save(n[0], pick(n[1], 1) { it.melee }, n[2].coerceIn(0, Content.skills.lastIndex),
                n[3].coerceIn(0, Content.outfits.lastIndex), n[4], n[5], n[6], n[7], n[8], n[9], n[10], n[11], n[12],
                pick(n[13], 2) { it.ranged })
            if (n.size == 16) {
                save.shield = pick(n[14], Content.firstShield) { it == Style.SHIELD }
                save.parries = n[15]
            }
            save.owned.addAll(p[2].split(",").filter { it.isNotEmpty() })
            p[3].split(",").forEachIndexed { i, v -> if (i < save.levels.size) save.levels[i] = v.toIntOrNull() ?: 0 }
            save.claimed.addAll(p[4].split(",").filter { it.isNotEmpty() })
            return save
        }
    }
}

/** Long-term goals. Each pays aura once. */
class Quest(val name: String, val desc: String, val goal: Int, val reward: Int, val progress: (Save) -> Int)

object Quests {
    val all = listOf(
        Quest("WARM UP", "KNOCK OUT 50 FOES", 50, 80) { it.kos },
        Quest("REGULAR", "KNOCK OUT 500 FOES", 500, 300) { it.kos },
        Quest("LOCAL LEGEND", "KNOCK OUT 2000 FOES", 2000, 900) { it.kos },
        Quest("RETURN TO SENDER", "BEAT 1 BOSS", 1, 100) { it.bosses },
        Quest("BOSSY", "BEAT 15 BOSSES", 15, 500) { it.bosses },
        Quest("SLIPPERY", "20 PERFECT DODGES", 20, 200) { it.perfects },
        Quest("NOT TODAY", "25 PERFECT PARRIES", 25, 250) { it.parries },
        Quest("UNTOUCHABLE", "200 PERFECT PARRIES", 200, 900) { it.parries },
        Quest("GHOST MODE", "150 PERFECT DODGES", 150, 600) { it.perfects },
        Quest("COMMITTED", "PLAY 20 RUNS", 20, 300) { it.runs },
        Quest("YOU MADE IT", "REACH THE PARTY", 1, 500) { it.wins },
        Quest("HEATED", "UNLOCK HEAT 3", 3, 800) { it.maxHeat },
        Quest("INFERNO", "UNLOCK HEAT 5", 5, 1500) { it.maxHeat })
}
