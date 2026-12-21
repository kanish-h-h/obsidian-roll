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
            id = "reach-milestone", name = "Reach a Milestone", category = "Quest", builtin = true,
            mode = MoveMode.Reference,
            description = "When you make significant progress toward fulfilling a vow by overcoming a milestone obstacle, mark progress (per the vow's rank).",
        ),
        Move(
            id = "fulfill-vow", name = "Fulfill Your Vow", category = "Quest", builtin = true,
            mode = MoveMode.Progress("Vow"),
            description = "When you achieve what you believe to be the fulfillment of your vow, roll the challenge dice and compare to your progress.",
        ),
        Move(
            id = "forsake-vow", name = "Forsake Your Vow", category = "Quest", builtin = true,
            mode = MoveMode.Reference,
            description = "When you renounce your quest, betray your promise, or the goal is lost to you, clear the vow and Endure Stress. You suffer -spirit equal to the rank of your quest.",
        ),
        Move(
            id = "advance", name = "Advance", category = "Quest", builtin = true,
            mode = MoveMode.Reference,
            description = "When you fill all experience boxes on an asset (or earn enough experience), spend 3 experience to take a new asset, or 2 to upgrade one.",
        ),
        // ── Fate ────────────────────────────────────────────────────
        Move(
            id = "pay-the-price", name = "Pay the Price", category = "Fate", builtin = true,
            mode = MoveMode.Reference,
            description = "When your actions or circumstance inflict an unexpected cost, envision the damage and its severity (Ask the Oracle if unsure): minor (misfortune), serious (delay, harm, expense), or terrible (peril, loss, new danger).",
        ),
        // ── Suffer (remaining) ─────────────────────────────────────
        Move(
            id = "face-death", name = "Face Death", category = "Suffer", builtin = true,
            mode = MoveMode.Reference,
            description = "When you are brought to the brink of death and stare into the darkness, envision your death (Ask the Oracle if unsure). If you die, Write Your Epilogue. Otherwise, choose one: deflect your demise through a dramatic turn, or accept your fate and roll +heart to endure.",
        ),
        Move(
            id = "companion-endure-harm", name = "Companion Endure Harm", category = "Suffer", builtin = true,
            mode = MoveMode.Reference,
            description = "When your companion faces physical harm, they suffer -health equal to harm. If health is 0, roll +companion health to see whether they are wounded or killed.",
        ),
        Move(
            id = "face-desolation", name = "Face Desolation", category = "Suffer", builtin = true,
            mode = MoveMode.Reference,
            description = "When your spirit is 0 and you face emotional collapse, envision the darkness (Ask the Oracle if unsure). If you are overwhelmed, Write Your Epilogue. Otherwise roll +heart to hold on.",
        ),
        Move(
            id = "out-of-supply", name = "Out of Supply", category = "Suffer", builtin = true,
            mode = MoveMode.Reference,
            description = "When your supply is exhausted, mark the 'out of supply' debility. While affected: take -1 on rolls to Resupply or Sojourn; Enure moves give -1 momentum on weak hits; you cannot take benefits requiring supply.",
        ),
        Move(
            id = "face-setback", name = "Face a Setback", category = "Suffer", builtin = true,
            mode = MoveMode.Reference,
            description = "When a mishap occurs, or you fail or make a weak hit on a move and your circumstances are dire, choose one: lose all momentum, or face a new trouble (Pay the Price).",
        ),
        // ── Relationship (remaining) ───────────────────────────────
        Move(
            id = "test-bond", name = "Test Your Bond", category = "Relationship", builtin = true,
            mode = MoveMode.Reference,
            description = "When you next meet someone with whom you share a bond (after a dramatic event or prolonged absence), envision how they react and Test Your Bond per the rules: on a strong hit the bond deepens; on a miss it may be lost.",
        ),
        Move(
            id = "aid-ally", name = "Aid Your Ally", category = "Relationship", builtin = true,
            mode = MoveMode.Reference,
            description = "When you act in direct support of an ally, Secure an Advantage; on a hit they (instead of you) take the benefits. In combat on a strong hit, you and your ally have initiative.",
        ),
        Move(
            id = "write-epilogue", name = "Write Your Epilogue", category = "Relationship", builtin = true,
            mode = MoveMode.Reference,
            description = "When you retire from your life as Ironsworn, envision two things: what you hope for, and what you fear. Then roll the challenge dice and compare to your bonds progress to see how your story ends.",
        ),
        // ── Combat (remaining) ─────────────────────────────────────
        Move(
            id = "turn-tide", name = "Turn the Tide", category = "Combat", builtin = true,
            mode = MoveMode.Reference,
            description = "Once per fight, when you are at a disadvantage, declare your intent to make a sudden surge or reversal. Take +2 momentum and add +1 (not momentum) to your next action roll. On a strong hit, you also have initiative.",
        ),
    )

    fun defaultTracks(): List<ProgressTrack> = listOf(
        ProgressTrack(id = "track-vow", name = "Vow", rank = TrackRank.DANGEROUS, kind = TrackKind.VOW),
        ProgressTrack(id = "track-journey", name = "Journey", rank = TrackRank.DANGEROUS),
        ProgressTrack(id = "track-combat", name = "Combat", rank = TrackRank.FORMIDABLE),
    )

    fun defaultCounters(): List<Counter> = listOf(
        Counter(id = "counter-health", name = "Health", value = 5, max = 5),
        Counter(id = "counter-supply", name = "Supply", value = 5, max = 5),
        Counter(id = "counter-spirit", name = "Spirit", value = 5, max = 5),
    )
}

/** The "Your Truths" categories from the Ironsworn rulebook — fill each with your world. */
fun worldTruths(): List<WorldTruth> = listOf(
    "The Old World", "Iron", "Legacies", "Communities", "Leaders", "Defense",
    "Mysticism", "Religion", "Firstborn", "Beasts", "Horrors",
).map { WorldTruth(id = "truth-" + it.lowercase().replace(" ", "-"), title = it) }

object BuiltinThemes {

    // Themes are the regions of the Ironlands (rulebook p.112) plus the classic look.
    // All themes are dark; every text color is chosen for contrast on its surfaces.

    val IRONSWORN = ThemeDef(
        id = "ironsworn", name = "Iron & Ember",
        background = 0xFF12100E, surface = 0xFF241E18, surfaceVariant = 0xFF332A21,
        primary = 0xFFE06A4A, secondary = 0xFFD2B183, accent = 0xFFF2AC5C,
        onSurface = 0xFFF5EDE0, onSurfaceDim = 0xFFCDBEA6,
        backgroundStyle = BackgroundStyle.STONE,
    )

    val HINTERLANDS = ThemeDef(
        id = "hinterlands", wallpaper = "wallpaper_hinterlands", name = "The Hinterlands",
        background = 0xFF101611, surface = 0xFF1A241C, surfaceVariant = 0xFF26352A,
        primary = 0xFF8CC487, secondary = 0xFFC2B177, accent = 0xFFD8E88A,
        onSurface = 0xFFEDF3EA, onSurfaceDim = 0xFFBCCDB4,
        backgroundStyle = BackgroundStyle.FOREST,
    )

    val DEEP_WILDS = ThemeDef(
        id = "deep-wilds", wallpaper = "wallpaper_deep_wilds", name = "The Deep Wilds",
        background = 0xFF0A100C, surface = 0xFF14201A, surfaceVariant = 0xFF1E2F26,
        primary = 0xFF6FAF7E, secondary = 0xFFA8B896, accent = 0xFFA8E8A0,
        onSurface = 0xFFE8F2E8, onSurfaceDim = 0xFFAEC5B2,
        backgroundStyle = BackgroundStyle.FOREST,
    )

    val FLOODED_LANDS = ThemeDef(
        id = "flooded-lands", wallpaper = "wallpaper_flooded_lands", name = "The Flooded Lands",
        background = 0xFF0B1210, surface = 0xFF15201D, surfaceVariant = 0xFF1F2F2A,
        primary = 0xFF6FBFA8, secondary = 0xFFA3BFB2, accent = 0xFF8AE8C8,
        onSurface = 0xFFE8F2EE, onSurfaceDim = 0xFFAEC8BD,
        backgroundStyle = BackgroundStyle.SWAMP,
    )

    val HAVENS = ThemeDef(
        id = "havens", wallpaper = "wallpaper_havens", name = "The Havens",
        background = 0xFF140F0A, surface = 0xFF241A12, surfaceVariant = 0xFF332519,
        primary = 0xFFE8A050, secondary = 0xFFD2B285, accent = 0xFFF8C86E,
        onSurface = 0xFFF6EDDF, onSurfaceDim = 0xFFD6C3A4,
        backgroundStyle = BackgroundStyle.EMBER,
    )

    val TEMPEST_HILLS = ThemeDef(
        id = "tempest-hills", wallpaper = "wallpaper_tempest_hills", name = "The Tempest Hills",
        background = 0xFF0F1216, surface = 0xFF1A2028, surfaceVariant = 0xFF262F3B,
        primary = 0xFF8FA8C8, secondary = 0xFFB2C0D2, accent = 0xFFB8D2EE,
        onSurface = 0xFFEDF1F6, onSurfaceDim = 0xFFBCC9D8,
        backgroundStyle = BackgroundStyle.STONE,
    )

    val BARRIER_ISLANDS = ThemeDef(
        id = "barrier-islands", wallpaper = "wallpaper_barrier_islands", name = "The Barrier Islands",
        background = 0xFF0A1214, surface = 0xFF152225, surfaceVariant = 0xFF1F3236,
        primary = 0xFF6FBFC8, secondary = 0xFFA3C4C8, accent = 0xFF8AE8E8,
        onSurface = 0xFFE8F2F2, onSurfaceDim = 0xFFAEC9CC,
        backgroundStyle = BackgroundStyle.ICE,
    )

    val RAGGED_COAST = ThemeDef(
        id = "ragged-coast", wallpaper = "wallpaper_ragged_coast", name = "The Ragged Coast",
        background = 0xFF0D1013, surface = 0xFF182026, surfaceVariant = 0xFF232E38,
        primary = 0xFF7C9CB8, secondary = 0xFFAFBFCC, accent = 0xFFA8CEE8,
        onSurface = 0xFFEBF0F5, onSurfaceDim = 0xFFB8C6D2,
        backgroundStyle = BackgroundStyle.ICE,
    )

    val VEILED_MOUNTAINS = ThemeDef(
        id = "veiled-mountains", wallpaper = "wallpaper_veiled_mountains", name = "The Veiled Mountains",
        background = 0xFF0E0D12, surface = 0xFF191723, surfaceVariant = 0xFF252331,
        primary = 0xFF9A94C8, secondary = 0xFFB8B2CC, accent = 0xFFC8C2EE,
        onSurface = 0xFFEEEAF5, onSurfaceDim = 0xFFC0BAD0,
        backgroundStyle = BackgroundStyle.STONE,
    )

    val SHATTERED_WASTES = ThemeDef(
        id = "shattered-wastes", wallpaper = "wallpaper_shattered_wastes", name = "The Shattered Wastes",
        background = 0xFF101112, surface = 0xFF1B1D1F, surfaceVariant = 0xFF27292C,
        primary = 0xFFA8B0B8, secondary = 0xFFC4C9CE, accent = 0xFFD8DEE4,
        onSurface = 0xFFF2F4F6, onSurfaceDim = 0xFFC6CCD2,
        backgroundStyle = BackgroundStyle.ICE,
    )

    val all: List<ThemeDef> = listOf(
        IRONSWORN, HINTERLANDS, DEEP_WILDS, FLOODED_LANDS, HAVENS,
        TEMPEST_HILLS, BARRIER_ISLANDS, RAGGED_COAST, VEILED_MOUNTAINS, SHATTERED_WASTES,
    )

    fun byId(id: String): ThemeDef? = all.firstOrNull { it.id == id }
}

/** The nine bundled Ironlands wallpapers (one per region theme). */
val WALLPAPERS = listOf(
    Wallpaper("hinterlands", "The Hinterlands", "wallpaper_hinterlands"),
    Wallpaper("deep-wilds", "The Deep Wilds", "wallpaper_deep_wilds"),
    Wallpaper("flooded-lands", "The Flooded Lands", "wallpaper_flooded_lands"),
    Wallpaper("havens", "The Havens", "wallpaper_havens"),
    Wallpaper("tempest-hills", "The Tempest Hills", "wallpaper_tempest_hills"),
    Wallpaper("barrier-islands", "The Barrier Islands", "wallpaper_barrier_islands"),
    Wallpaper("ragged-coast", "The Ragged Coast", "wallpaper_ragged_coast"),
    Wallpaper("veiled-mountains", "The Veiled Mountains", "wallpaper_veiled_mountains"),
    Wallpaper("shattered-wastes", "The Shattered Wastes", "wallpaper_shattered_wastes"),
)

fun wallpaperById(id: String?): Wallpaper? = WALLPAPERS.firstOrNull { it.id == id }
