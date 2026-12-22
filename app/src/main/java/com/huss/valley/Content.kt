package com.huss.valley

data class Weapon(val name: String, val dmg: Int, val reach: Float, val cool: Float, val ranged: Boolean, val cost: Int)
data class Relic(val name: String, val desc: String, val cost: Int)
data class Biome(val name: String, val sky: Long, val far: Long, val ground: Long, val top: Long, val boss: String)

object Content {
    val weapons = listOf(
        Weapon("Fists", 2, 16f, .28f, false, 0),
        Weapon("Foil Wrap", 3, 20f, .35f, false, 60),
        Weapon("Basketball", 2, 0f, .45f, true, 150),
        Weapon("Jump Rope", 2, 34f, .22f, false, 300),
        Weapon("Gym Plate", 7, 22f, .65f, false, 500),
        Weapon("Airhorn", 4, 56f, .7f, false, 900))
    val relics = listOf(
        Relic("Protein", "+2 max HP, heal 2", 0),
        Relic("Creatine", "+1 damage", 0),
        Relic("Fresh Kicks", "run faster", 0),
        Relic("Big Lungs", "huss recharges faster", 0),
        Relic("Water Jug", "full heal", 0),
        Relic("Double Jump", "jump again mid-air", 80),
        Relic("Huss Strike", "huss hurts enemies", 120),
        Relic("Leech Band", "every 6th KO heals 1", 200),
        Relic("Aura Farm", "+50% aura", 250),
        Relic("Headband", "longer safety after hits", 350),
        Relic("Quick Hands", "attack faster", 450),
        Relic("Second Wind", "survive one KO", 700))
    val biomes = listOf(
        Biome("Huss Valley", 0xFF2B2350, 0xFF45356B, 0xFF4A3426, 0xFF5FA85A, "The Mailman"),
        Biome("Burger Alley", 0xFF3A1F2B, 0xFF6B3040, 0xFF3B3B46, 0xFFD9A441, "Unwrapped"),
        Biome("Night Court", 0xFF101C3A, 0xFF1F3560, 0xFF5A3A2A, 0xFFE0773A, "Ball Hog"),
        Biome("Iron Gym", 0xFF1C1C22, 0xFF33333F, 0xFF40404A, 0xFFB0455A, "Rep Counter"),
        Biome("The Party", 0xFF2A0D3D, 0xFF55207A, 0xFF241A33, 0xFF3CE0D0, "DJ Everyone"))
}

class Save(var aura: Int = 0, var weapon: Int = 0, var heat: Int = 0, var maxHeat: Int = 0, var best: Int = 0,
           val owned: MutableSet<String> = mutableSetOf()) {
    fun has(name: String, cost: Int) = cost == 0 || name in owned
    fun buy(name: String, cost: Int): Boolean {
        if (has(name, cost) || aura < cost) return false
        aura -= cost; owned.add(name); return true
    }
    fun encode() = listOf(aura, weapon, heat, maxHeat, best, owned.joinToString(",")).joinToString(";")
    companion object {
        fun decode(s: String?): Save {
            val p = s?.split(";") ?: return Save()
            if (p.size != 6) return Save()
            val n = p.take(5).map { it.toIntOrNull() ?: 0 }
            return Save(n[0], n[1].coerceIn(0, Content.weapons.lastIndex), n[2], n[3], n[4],
                p[5].split(",").filter { it.isNotEmpty() }.toMutableSet())
        }
    }
}
