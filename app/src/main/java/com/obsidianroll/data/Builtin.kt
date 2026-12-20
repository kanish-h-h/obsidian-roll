package com.obsidianroll.data

import com.obsidianroll.core.ironsworn.Stat
import com.obsidianroll.core.ironsworn.TrackRank

/**
 * Everything shipped with the app: the IronSworn move set and the built-in themes.
 * Both are plain data — see docs/CUSTOMIZING.md and docs/THEMING.md to extend them.
 */
object Builtins {

    fun moves(): List<Move> = listOf(
        // ── Adventure ───────────────────────────────────────────────
        Move(
            id = "face-danger", name = "Face Danger", category = "Adventure", builtin = true,
            mode = MoveMode.Action(null),
            description = "When you attempt something risky or react to an imminent threat, choose your approach and roll +that stat. Speed/agility/precision: Edge. Charm/loyalty/courage: Heart. Aggression/force/strength: Iron. Deception/stealth/trickery: Shadow. Expertise/insight/observation: Wits.",
        ),
        Move(
            id = "secure-advantage", name = "Secure an Advantage", category = "Adventure", builtin = true,
            mode = MoveMode.Action(null),
            description = "When you have an opportunity to prepare, get the drop, or gain leverage, choose the stat most suited to your approach and roll +that stat.",
        ),
        Move(
            id = "gather-information", name = "Gather Information", category = "Adventure", builtin = true,
            mode = MoveMode.Action(Stat.WITS),
            description = "When you search your memory, consult your knowledge, or hunt for clues in a place, roll +wits.",
        ),
        Move(
            id = "heal", name = "Heal", category = "Adventure", builtin = true,
            mode = MoveMode.Action(Stat.WITS),
            description = "When you attempt to mend an injury of your own or another's, roll +wits.",
        ),
        Move(
            id = "resupply", name = "Resupply", category = "Adventure", builtin = true,
            mode = MoveMode.Action(Stat.WITS),
            description = "When you take time to hunt, forage, or scavenge, roll +wits.",
        ),
        Move(
            id = "undertake-journey", name = "Undertake a Journey", category = "Adventure", builtin = true,
            mode = MoveMode.Action(Stat.WITS),
            description = "When you travel across hostile or hazardous lands, roll +wits. Mark progress per your rank on your journey track.",
        ),
        Move(
            id = "reach-destination", name = "Reach Your Destination", category = "Adventure", builtin = true,
            mode = MoveMode.Progress("Journey"),
            description = "When you arrive at a waypoint or destination, roll the challenge dice and compare to your progress.",
        ),
        // ── Relationship ────────────────────────────────────────────
        Move(
            id = "compel", name = "Compel", category = "Relationship", builtin = true,
            mode = MoveMode.Action(Stat.HEART),
            description = "When you try to persuade someone to do something, envision how you'll compel them and roll +heart.",
        ),
        Move(
            id = "sojourn", name = "Sojourn", category = "Relationship", builtin = true,
            mode = MoveMode.Action(Stat.HEART),
            description = "When you spend time in a community seeking assistance, roll +heart. If you share a bond with this community, add +2.",
        ),
        Move(
            id = "forge-bond", name = "Forge a Bond", category = "Relationship", builtin = true,
            mode = MoveMode.Action(Stat.HEART),
            description = "When you spend meaningful time with someone and earn their trust, roll +heart.",
        ),
        // ── Combat ──────────────────────────────────────────────────
        Move(
            id = "enter-fray", name = "Enter the Fray", category = "Combat", builtin = true,
            mode = MoveMode.Action(null),
            description = "When you get into a melee with someone, choose who has initiative and roll. Facing off against your foe: +heart. Moving into position or striking first: +edge. Ambushed or caught off-guard: +wits.",
        ),
        Move(
            id = "strike", name = "Strike", category = "Combat", builtin = true,
            mode = MoveMode.Progress("Combat"),
            description = "When you attack an enemy who is in your reach (you have initiative), mark progress per your rank and roll vs your combat progress.",
        ),
        Move(
            id = "clash", name = "Clash", category = "Combat", builtin = true,
            mode = MoveMode.Progress("Combat"),
            description = "When you attack an enemy who is moving toward you or has initiative, mark progress per your rank and roll vs your combat progress.",
        ),
        Move(
            id = "defend", name = "Defend", category = "Combat", builtin = true,
            mode = MoveMode.Action(Stat.IRON),
            description = "When you brace yourself against an attack, roll +iron (or the stat of your approach).",
        ),
        Move(
            id = "end-fight", name = "End the Fight", category = "Combat", builtin = true,
            mode = MoveMode.Progress("Combat"),
            description = "When your foe is no longer a threat and you have the upper hand, roll the challenge dice and compare to your progress.",
        ),
        Move(
            id = "battle", name = "Battle", category = "Combat", builtin = true,
            mode = MoveMode.Progress("Combat"),
            description = "When you fight a battle and it turns your way, mark progress per your rank and roll vs your battle progress.",
        ),
        // ── Suffer ──────────────────────────────────────────────────
        Move(
            id = "endure-harm", name = "Endure Harm", category = "Suffer", builtin = true,
            mode = MoveMode.Action(Stat.IRON),
            description = "When you face physical harm, roll +iron or +heart (whichever fits) to press on.",
        ),
        Move(
            id = "endure-stress", name = "Endure Stress", category = "Suffer", builtin = true,
            mode = MoveMode.Action(Stat.HEART),
            description = "When you face mental shock or despair, roll +heart.",
        ),
        // ── Quest ───────────────────────────────────────────────────
        Move(
            id = "swear-vow", name = "Swear an Iron Vow", category = "Quest", builtin = true,
            mode = MoveMode.Action(Stat.HEART),
            description = "When you swear upon iron to complete a quest, write your vow, give it a rank, and roll +heart.",
        ),
        Move(
            id = "fulfill-vow", name = "Fulfill Your Vow", category = "Quest", builtin = true,
            mode = MoveMode.Progress("Vow"),
            description = "When you achieve what you believe to be the fulfillment of your vow, roll the challenge dice and compare to your progress.",
        ),
    )

    fun defaultTracks(): List<ProgressTrack> = listOf(
        ProgressTrack(id = "track-vow", name = "Vow", rank = TrackRank.DANGEROUS),
        ProgressTrack(id = "track-journey", name = "Journey", rank = TrackRank.DANGEROUS),
        ProgressTrack(id = "track-combat", name = "Combat", rank = TrackRank.FORMIDABLE),
    )

    fun defaultCounters(): List<Counter> = listOf(
        Counter(id = "counter-health", name = "Health", value = 5, max = 5),
        Counter(id = "counter-spirit", name = "Spirit", value = 5, max = 5),
        Counter(id = "counter-supply", name = "Supply", value = 5, max = 5),
    )
}

object BuiltinThemes {

    val IRONSWORN = ThemeDef(
        id = "ironsworn", name = "Iron & Ember",
        background = 0xFF12100E, surface = 0xFF1E1915, surfaceVariant = 0xFF2A221C,
        primary = 0xFFC8452B, secondary = 0xFFB08D57, accent = 0xFFE8A04C,
        onSurface = 0xFFEDE3D4, onSurfaceDim = 0xFFA99C88,
        backgroundStyle = BackgroundStyle.STONE,
    )

    val ASHEN_VALE = ThemeDef(
        id = "ashen-vale", name = "Ashen Vale",
        background = 0xFF0E1310, surface = 0xFF16201A, surfaceVariant = 0xFF1F2D24,
        primary = 0xFF6FA86B, secondary = 0xFF9C8B4D, accent = 0xFFC9D96E,
        onSurface = 0xFFE2E8DC, onSurfaceDim = 0xFF9BAA96,
        backgroundStyle = BackgroundStyle.FOREST,
    )

    val FROZEN_NORTH = ThemeDef(
        id = "frozen-north", name = "Frozen North",
        background = 0xFF0C1117, surface = 0xFF141C26, surfaceVariant = 0xFF1D2937,
        primary = 0xFF5C93C8, secondary = 0xFF8FA3B8, accent = 0xFF9FD1E8,
        onSurface = 0xFFE4EBF2, onSurfaceDim = 0xFF96A5B4,
        backgroundStyle = BackgroundStyle.ICE,
    )

    val EMBERFORGE = ThemeDef(
        id = "emberforge", name = "Emberforge",
        background = 0xFF150D0B, surface = 0xFF211310, surfaceVariant = 0xFF2E1A15,
        primary = 0xFFD96C3A, secondary = 0xFFB08D57, accent = 0xFFF2B04C,
        onSurface = 0xFFF3E5DA, onSurfaceDim = 0xFFB09C8E,
        backgroundStyle = BackgroundStyle.EMBER,
    )

    val all: List<ThemeDef> = listOf(IRONSWORN, ASHEN_VALE, FROZEN_NORTH, EMBERFORGE)

    fun byId(id: String): ThemeDef? = all.firstOrNull { it.id == id }
}
