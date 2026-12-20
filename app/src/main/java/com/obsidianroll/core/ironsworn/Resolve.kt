package com.obsidianroll.core.ironsworn

import com.obsidianroll.core.dice.DiceEngine
import com.obsidianroll.core.dice.DieType
import kotlin.random.Random

/** The five Ironsworn stats. */
enum class Stat(val label: String) {
    EDGE("Edge"), HEART("Heart"), IRON("Iron"), WITS("Wits"), SHADOW("Shadow")
}

/** Verdict of an action or progress roll. */
enum class Verdict(val label: String) {
    STRONG_HIT("Strong Hit"),
    WEAK_HIT("Weak Hit"),
    MISS("Miss");

    companion object {
        fun of(actionScore: Int, c1: Int, c2: Int): Verdict = when {
            actionScore > c1 && actionScore > c2 -> STRONG_HIT
            actionScore > c1 || actionScore > c2 -> WEAK_HIT
            else -> MISS
        }
    }
}

data class ChallengeRoll(
    val die1: Int,
    val die2: Int,
    val actionScore: Int,
    val actionDie: Int?,
    val statBonus: Int,
    val momentumAdd: Int,
    val burned: Boolean,
) {
    val verdict: Verdict get() = Verdict.of(actionScore, die1, die2)
    val isMatch: Boolean get() = die1 == die2

    fun verdictDetail(): String = when {
        verdict == Verdict.STRONG_HIT && isMatch -> "Strong hit with a match — an extraordinary success or twist in your favor."
        verdict == Verdict.STRONG_HIT -> "You achieve your goal, and something good follows."
        verdict == Verdict.WEAK_HIT && isMatch -> "Weak hit with a match — success, but success and trouble arrive together."
        verdict == Verdict.WEAK_HIT -> "You succeed, but with a cost or complication."
        isMatch -> "Miss with a match — a compounded failure; the trouble runs deep."
        else -> "You fail, and things get worse. Pay the price."
    }
}

object IronSworn {

    /** Rolls `1d6 + stat (+ momentum)` against 2d10 challenge dice. */
    fun actionRoll(
        statBonus: Int,
        momentum: Int = 0,
        addMomentum: Boolean = false,
        random: Random = Random.Default,
    ): ChallengeRoll {
        val actionDie = random.nextInt(6) + 1
        val momentumAdd = if (addMomentum) momentum else 0
        val score = actionDie + statBonus + momentumAdd
        return challengeRoll(actionScore = score, actionDie = actionDie, statBonus = statBonus, momentumAdd = momentumAdd, random = random)
    }

    /** Progress moves roll no action die: the track score faces 2d10. */
    fun progressRoll(progressScore: Int, random: Random = Random.Default): ChallengeRoll =
        challengeRoll(actionScore = progressScore, actionDie = null, statBonus = 0, momentumAdd = 0, random = random)

    /** Re-scores an existing roll with a burned momentum value (action score replaced). */
    fun burnMomentum(previous: ChallengeRoll, momentum: Int): ChallengeRoll =
        previous.copy(actionScore = momentum, burned = true)

    private fun challengeRoll(
        actionScore: Int,
        actionDie: Int?,
        statBonus: Int,
        momentumAdd: Int,
        random: Random,
    ): ChallengeRoll {
        val d1 = random.nextInt(10) + 1
        val d2 = random.nextInt(10) + 1
        return ChallengeRoll(die1 = d1, die2 = d2, actionScore = actionScore, actionDie = actionDie, statBonus = statBonus, momentumAdd = momentumAdd, burned = false)
    }
}

/** Odds for Ask the Oracle (classic Ironsworn table: d100, 'yes' on threshold or above). */
enum class OracleOdds(val label: String, val yesFrom: Int) {
    ALMOST_CERTAIN("Almost Certain", 11),
    LIKELY("Likely", 26),
    FIFTY_FIFTY("50 / 50", 51),
    UNLIKELY("Unlikely", 76),
    SMALL_CHANCE("Small Chance", 91);

    fun answer(roll: Int): Boolean = roll >= yesFrom
}

data class OracleResult(val odds: OracleOdds, val tens: Int, val units: Int) {
    /** The two dice read as a percentile number (00 counts as 100). */
    val value: Int get() = if (tens == 0 && units == 0) 100 else tens * 10 + units
    val isMatch: Boolean get() = tens == units
    val isYes: Boolean get() = odds.answer(value)

    fun detail(): String = buildString {
        append(if (isYes) "YES" else "NO")
        if (isMatch) append(" — and yet… a match signals an extreme result or twist")
    }
}

object Oracle {
    fun roll(odds: OracleOdds, random: Random = Random.Default): OracleResult =
        OracleResult(odds, random.nextInt(10), random.nextInt(10))
}

/** Rolls 2d10 against a progress score; returns a ChallengeRoll without an action die. */
fun rollVsProgress(progressScore: Int, random: Random = Random.Default): ChallengeRoll =
    IronSworn.progressRoll(progressScore, random)

/** Rank of a quest/progress track and its tick-per-roll pace (extreme/epic mark manually). */
enum class TrackRank(val label: String, val markTicks: Int) {
    TROUBLESOME("Troublesome", 12),
    DANGEROUS("Dangerous", 8),
    FORMIDABLE("Formidable", 4),
    EXTREME("Extreme", 2),
    EPIC("Epic", 1);

    /** Human-friendly mark amount, e.g. "+3 boxes" or "+2 ticks". */
    val markLabel: String
        get() = when (this) {
            TROUBLESOME -> "+3 boxes"
            DANGEROUS -> "+2 boxes"
            FORMIDABLE -> "+1 box"
            EXTREME -> "+2 ticks"
            EPIC -> "+1 tick"
        }
}

/** Challenge dice type used everywhere. */
val CHALLENGE_DIE: DieType = DieType.D10
val ACTION_DIE: DieType = DieType.D6

fun freeRollLabel(groups: List<com.obsidianroll.core.dice.DiceGroup>): String = DiceEngine.format(groups)
