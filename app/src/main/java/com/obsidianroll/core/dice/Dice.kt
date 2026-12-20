package com.obsidianroll.core.dice

import kotlin.random.Random

/**
 * The dice the app supports. Add a new die here and every screen picks it up
 * automatically (see docs/CUSTOMIZING.md).
 */
enum class DieType(val sides: Int, val label: String) {
    D4(4, "d4"),
    D6(6, "d6"),
    D8(8, "d8"),
    D10(10, "d10"),
    D20(20, "d20"),
    D100(100, "d100");

    companion object {
        fun fromSides(sides: Int): DieType? = entries.firstOrNull { it.sides == sides }
    }
}

/** One line of a dice recipe, e.g. `2d10 + 1` is DiceGroup(D10, 2, modifier = 1). */
@kotlinx.serialization.Serializable
data class DiceGroup(
    val die: DieType,
    val count: Int,
    val modifier: Int = 0,
) {
    fun label(): String = buildString {
        append(count).append(die.label)
        if (modifier != 0) {
            append(if (modifier > 0) '+' else '-')
            append(kotlin.math.abs(modifier))
        }
    }
}

data class RolledDie(val die: DieType, val value: Int)

/**
 * The outcome of one group. [typeSum] is the sum of that group's dice only —
 * the app never merges different die types into one total.
 */
data class GroupRoll(
    val group: DiceGroup,
    val rolls: List<RolledDie>,
    val typeSum: Int,
) {
    val typeTotal: Int get() = typeSum + group.modifier
}

data class RollResult(
    val groups: List<GroupRoll>,
    val formulaLabel: String,
)

object DiceEngine {

    fun rollGroup(group: DiceGroup, random: Random = Random.Default): GroupRoll {
        val rolls = (1..group.count).map { RolledDie(group.die, random.nextInt(group.die.sides) + 1) }
        return GroupRoll(group, rolls, rolls.sumOf { it.value })
    }

    fun roll(groups: List<DiceGroup>, random: Random = Random.Default): RollResult =
        RollResult(groups.map { rollGroup(it, random) }, format(groups))

    fun format(groups: List<DiceGroup>): String =
        groups.joinToString(" + ") { it.label() }.ifEmpty { "nothing" }

    /**
     * Parses formulas like `2d10`, `1d6+2`, `2d10+1d6-1`, `d100`, `3d6`.
     * Different die types are kept separate; a bare number is a modifier on the
     * group of the preceding die type (or a global modifier if it comes first).
     * Returns null when the text is not a valid formula.
     */
    fun parseFormula(text: String): List<DiceGroup>? {
        val s = text.lowercase().replace(" ", "")
        if (s.isEmpty()) return null

        val groups = mutableListOf<DiceGroup>()
        var pendingModifier = 0

        var i = 0
        var sign = 1
        while (i < s.length) {
            when (s[i]) {
                '+' -> { sign = 1; i++ }
                '-' -> { sign = -1; i++ }
                else -> {
                    val start = i
                    while (i < s.length && s[i] != '+' && s[i] != '-') i++
                    val term = s.substring(start, i)
                    val dice = Regex("^(\\d*)d(\\d+)$").find(term)
                    when {
                        dice != null -> {
                            val count = (dice.groupValues[1].ifEmpty { "1" }).toIntOrNull() ?: return null
                            val die = DieType.fromSides(dice.groupValues[2].toIntOrNull() ?: 0) ?: return null
                            groups += DiceGroup(die, count.coerceIn(1, 50), sign * pendingModifier)
                            pendingModifier = 0
                        }
                        term.matches(Regex("\\d+")) -> {
                            pendingModifier += sign * (term.toIntOrNull() ?: return null)
                        }
                        else -> return null
                    }
                }
            }
        }
        if (groups.isEmpty()) return null
        if (pendingModifier != 0) groups[groups.size - 1] = groups.last().copy(modifier = groups.last().modifier + pendingModifier)
        return groups
    }
}
