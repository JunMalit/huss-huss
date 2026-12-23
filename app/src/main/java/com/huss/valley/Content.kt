package com.huss.valley

enum class Style { BLADE, DAGGER, HEAVY, SPEAR, WHIP, BALL, BOOMERANG, SHOT, HORN }
enum class Crit(val text: String) {
    THIRD("3RD COMBO HIT CRITS"), BACK("CRITS FROM BEHIND"), AFTER_ROLL("CRITS JUST AFTER A ROLL"),
    STUNNED("CRITS STUNNED FOES"), TIP("CRITS AT MAX RANGE"), MULTI("CRITS WHEN HITTING 2+"),
    LOW("CRITS FOES UNDER HALF HP"), AIRBORNE("CRITS AIRBORNE FOES"), BLEEDING("CRITS BLEEDING FOES"),
    BURNING("CRITS BURNING FOES"), BOUNCED("CRITS AFTER A BOUNCE"), FAR("CRITS FROM FAR AWAY"),
    RETURNING("CRITS ON THE WAY BACK"), CLOSE("CRITS UP CLOSE")
}

class Weapon(val name: String, val style: Style, val art: WeaponArt, val dmg: Int, val speed: Float,
             val reach: Float, val crit: Crit, val color: Int, val cost: Int)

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
        Weapon("BARE HANDS", Style.DAGGER, WeaponArt.NONE, 8, .9f, 16f, Crit.THIRD, 0xF0D0B0, 0),
        Weapon("FOIL KATANA", Style.BLADE, WeaponArt.SWORD, 14, 1f, 30f, Crit.BACK, 0x90D8FF, 0),
        Weapon("BASKETBALL", Style.BALL, WeaponArt.BALL, 14, 1f, 0f, Crit.BOUNCED, 0xFF9040, 0),
        Weapon("FRYING PAN", Style.HEAVY, WeaponArt.PAN, 24, 1f, 28f, Crit.STUNNED, 0xFFC070, 120),
        Weapon("TWIN SPORKS", Style.DAGGER, WeaponArt.DAGGER, 9, .8f, 20f, Crit.AFTER_ROLL, 0xC0FFF0, 150),
        Weapon("JUMP ROPE", Style.WHIP, WeaponArt.ROPE, 12, 1f, 52f, Crit.TIP, 0xFF6090, 220),
        Weapon("MOP SPEAR", Style.SPEAR, WeaponArt.SPEAR, 15, 1.05f, 44f, Crit.MULTI, 0xC0B0FF, 250),
        Weapon("SLINGSHOT", Style.SHOT, WeaponArt.SLING, 13, 1f, 0f, Crit.FAR, 0xE0E0E0, 250),
        Weapon("NEON BAT", Style.BLADE, WeaponArt.BAT, 16, 1.1f, 28f, Crit.AIRBORNE, 0x50FFC0, 320),
        Weapon("FRISBEE", Style.BOOMERANG, WeaponArt.DISC, 13, 1f, 0f, Crit.RETURNING, 0xFF60A0, 350),
        Weapon("CLEAVER", Style.BLADE, WeaponArt.CLEAVER, 15, 1.05f, 26f, Crit.BLEEDING, 0xFF5060, 420),
        Weapon("SPARKLER", Style.DAGGER, WeaponArt.SPARK, 8, .85f, 24f, Crit.BURNING, 0xFFD040, 450),
        Weapon("GYM PLATE", Style.HEAVY, WeaponArt.PLATE, 34, 1.3f, 26f, Crit.LOW, 0xB0B0E0, 550),
        Weapon("AIRHORN", Style.HORN, WeaponArt.HORN, 18, 1.2f, 66f, Crit.CLOSE, 0xFFF0A0, 700))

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
        Perk("SECOND WIND", "SURVIVE ONE KO", 600))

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
        val nums = listOf(aura, weapon, skill, outfit, heat, maxHeat, best, runs, wins, kos, bosses, perfects, music, ranged)
        return listOf("v2", nums.joinToString(","), owned.joinToString(","), levels.joinToString(","),
            claimed.joinToString(",")).joinToString(";")
    }

    companion object {
        fun decode(s: String?): Save {
            val p = s?.split(";") ?: return Save()
            if (p.size != 5 || p[0] != "v2") return Save()
            val n = p[1].split(",").map { it.toIntOrNull() ?: 0 }
            if (n.size != 14) return Save()
            val save = Save(n[0], n[1].coerceIn(0, Content.weapons.lastIndex), n[2].coerceIn(0, Content.skills.lastIndex),
                n[3].coerceIn(0, Content.outfits.lastIndex), n[4], n[5], n[6], n[7], n[8], n[9], n[10], n[11], n[12],
                n[13].coerceIn(0, Content.weapons.lastIndex))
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
        Quest("GHOST MODE", "150 PERFECT DODGES", 150, 600) { it.perfects },
        Quest("COMMITTED", "PLAY 20 RUNS", 20, 300) { it.runs },
        Quest("YOU MADE IT", "REACH THE PARTY", 1, 500) { it.wins },
        Quest("HEATED", "UNLOCK HEAT 3", 3, 800) { it.maxHeat },
        Quest("INFERNO", "UNLOCK HEAT 5", 5, 1500) { it.maxHeat })
}
