package dev.apotheotic.archaism.common.combat;

import dev.apotheotic.archaism.common.state.SourceDynamicPropertyStore;

import java.util.List;
import java.util.Set;

/**
 * Source-backed mode selection and cooldown rules for the Witch Mask staff abilities.
 *
 * The Bedrock add-on exposes these modes through every staff item. The first seven
 * modes are the Witch Mask group; other staff groups are added in separate slices
 * so an unfinished ability is never displayed as if it were implemented.
 */
public final class StaffAbilityCalculator {
    public static final String WITCH_MASK_OWNER = "arena:witch_mask_face";
    public static final String BEWITCHED_PENDANT_OWNER = "arena:bewitched_pendant_necklace";
    public static final String EVOKER_MASK_OWNER = "arena:evoker_mask_face";
    public static final String SPELL_TELEPORT_OWNER = "arena:spell_teleport_book";
    public static final String SPELL_DEAD_TELEPORT_OWNER = "arena:spell_dead_teleport_book";
    public static final String SPELL_LIFESTEAL_OWNER = "arena:spell_area_lifesteal_book";
    public static final String SPELL_EVOCATION_OWNER = "arena:spell_evocation_book";
    public static final String SPELL_LIGHTNING_BOLT_OWNER = "arena:spell_lightning_bolt_book";
    public static final String SPELL_LIGHT_BOLT_OWNER = "arena:spell_light_bolt_book";
    public static final String SPELL_SUPERSONIC_OWNER = "arena:spell_supersonic_book";
    public static final String CROWN_OF_CALAMITY_OWNER = "arena:crown_of_calamity_head";
    public static final String CROWN_OF_EXPERTISE_OWNER = "arena:crown_of_expertise_head";
    public static final String ARCANE_HOOD_OWNER = "arena:arcane_hood_face";
    public static final String INFERNAL_HEART_OWNER = "arena:infernal_heart_heartycharm";
    public static final String FALLEN_MARBLE_MASK_OWNER = "arena:fallen_marble_mask_face";
    public static final String SACRED_AURA_HEAD_ITEM_SOURCE_ID = "arena:aureola_helmet";
    public static final double WIND_KNOCKBACK_RADIUS = 4.0D;
    public static final double WIND_KNOCKBACK_VERTICAL_STRENGTH = 0.6D;
    public static final String MODE_PROPERTY = "arena:witch_staff_mode";
    public static final String LAST_USE_TICK_PROPERTY = "archaism:staff_last_use_tick";
    private static final String COOLDOWN_PREFIX = "arena:staff_";

    private static final Set<String> STAFF_ITEMS = Set.of(
            "arena:witch_staff",
            "arena:marble_staff",
            "arena:hemlock_staff",
            "arena:pumpkim_staff"
    );

    private static final List<Mode> WITCH_MASK_MODES = List.of(
            new Mode(0, "self_heal", "Self Heal III", Kind.SELF_HEAL,
                    600, 7, null, 0, 1, TargetGroup.SELF),
            new Mode(1, "regen_aura", "Regeneration Aura II", Kind.POSITIVE_AURA,
                    700, 16, "minecraft:regeneration", 300, 1, TargetGroup.PLAYERS_TAMED_AND_GOLEMS),
            new Mode(2, "slowness_aura", "Slowness Aura II", Kind.NEGATIVE_AURA,
                    900, 16, "minecraft:slowness", 500, 1, TargetGroup.MONSTERS),
            new Mode(3, "weakness_aura", "Weakness Aura II", Kind.NEGATIVE_AURA,
                    900, 16, "minecraft:weakness", 500, 1, TargetGroup.MONSTERS),
            new Mode(4, "poison_aura", "Poison Aura II", Kind.NEGATIVE_AURA,
                    900, 16, "minecraft:poison", 400, 1, TargetGroup.MONSTERS),
            new Mode(5, "dash", "Dash", Kind.DASH,
                    60, 0, null, 0, 0, TargetGroup.SELF),
            new Mode(6, "wither_aura", "Wither Aura II", Kind.NEGATIVE_AURA,
                    900, 16, "minecraft:wither", 300, 1, TargetGroup.MONSTERS)
    );

    private static final Mode SUMMON_SKELETONS = new Mode(7, "summon_skeletons", "Summon Skeletons",
            Kind.SUMMON_SKELETONS, 1200, 15, null, 0, 0, TargetGroup.ALL_ENTITIES);
    private static final Mode EVOKER_SUMMON_VEXES = new Mode(8, "summon_vexes", "Summon Vexes",
            Kind.SUMMON_VEXES, 2400, 15, null, 0, 0, TargetGroup.ALL_ENTITIES);
    private static final Mode EVOKER_CIRCLE_FANGS = new Mode(9, "fang_aura", "Circle of Fangs",
            Kind.CIRCLE_FANGS, 300, 15, null, 0, 0, TargetGroup.ALL_ENTITIES);
    private static final Mode EVOKER_LINE_FANGS = new Mode(10, "fang_line", "Line of Fangs",
            Kind.LINE_FANGS, 340, 15, null, 0, 0, TargetGroup.ALL_ENTITIES);
    private static final Mode EVOKER_WIND_KNOCKBACK = new Mode(11, "wind_knockback", "Wind Knockback",
            Kind.WIND_KNOCKBACK, 400, 16, null, 0, 0, TargetGroup.ALL_ENTITIES);
    private static final Mode EVOKER_FIREBALL = new Mode(12, "fireball", "Fireball",
            Kind.FIREBALL, 400, 10, null, 0, 0, TargetGroup.ALL_ENTITIES);
    private static final Mode SPELL_TELEPORT = new Mode(13, "teleport", "Forward Teleport",
            Kind.TELEPORT, 300, 10, null, 0, 0, TargetGroup.SELF);
    private static final Mode SPELL_DEAD_TELEPORT = new Mode(14, "dead_teleport", "Teleport to Last Death",
            Kind.TELEPORT_LAST_DEATH, 1200, 16, null, 0, 0, TargetGroup.SELF);
    private static final Mode SPELL_SPAWN_TELEPORT = new Mode(15, "spawn_teleport", "Teleport to Spawn Point",
            Kind.TELEPORT_SPAWN, 1200, 16, null, 0, 0, TargetGroup.SELF);
    private static final Mode SPELL_LIFESTEAL = new Mode(16, "lifesteal", "Damage & Lifesteal",
            Kind.LIFESTEAL, 1600, 16, null, 0, 0, TargetGroup.ALL_ENTITIES);
    private static final Mode SPELL_EVOCATION = new Mode(17, "evocation", "Evocation Fangs (Area)",
            Kind.AREA_FANGS, 300, 15, null, 0, 0, TargetGroup.ALL_ENTITIES);
    private static final Mode SACRED_AURA = new Mode(18, "instanthealth", "Sacred Aura",
            Kind.INSTANT_HEALTH_AURA, 600, 16, null, 0, 0, TargetGroup.ALL_ENTITIES);
    private static final Mode THUNDER_BOLT = new Mode(19, "thunderbolt", "Thunder Bolt",
            Kind.LIGHTNING_CHAIN, 400, 16, null, 0, 0, TargetGroup.ALL_ENTITIES);
    private static final Mode THUNDER_BOLT_CHAIN = new Mode(20, "thunderboltChain", "Thunder Bolt Chain",
            Kind.LIGHTNING_CHAIN, 800, 16, null, 0, 0, TargetGroup.ALL_ENTITIES);
    private static final Mode SUPERSONIC = new Mode(21, "supersonic", "Supersonic",
            Kind.SUPERSONIC, 600, 10, "minecraft:slowness", 60, 1, TargetGroup.ALL_ENTITIES);
    private static final Mode SUMMON_CALAMITY_KNIGHTS = new Mode(22, "summon_knight", "Summon Calamity Knights",
            Kind.SUMMON_CALAMITY_SKELETONS, 2400, 15, null, 0, 0, TargetGroup.ALL_ENTITIES);
    private static final Mode SUMMON_ANGELS = new Mode(23, "summon_angels", "Summon Angels",
            Kind.SUMMON_ANGELIC_VEXES, 1600, 15, null, 0, 0, TargetGroup.ALL_ENTITIES);
    private static final Mode SUMMON_ARCANE = new Mode(24, "summon_arcane", "Summon Arcane Vexes",
            Kind.SUMMON_ARCANE_VEXES, 2400, 15, null, 0, 0, TargetGroup.ALL_ENTITIES);
    private static final Mode SELF_RESIST = new Mode(25, "self_resist", "Resistance III",
            Kind.SELF_RESIST, 1200, 7, null, 0, 0, TargetGroup.SELF);
    private static final Mode MASK_CHARGE = new Mode(26, "gigantism", "Gigantism",
            Kind.MASK_CHARGE, 2400, 7, null, 0, 0, TargetGroup.SELF);
    private static final Mode INFERNAL_CHARGE = new Mode(27, "fire_aot", "Fire AoE",
            Kind.INFERNAL_CHARGE, 1600, 7, null, 0, 0, TargetGroup.ALL_ENTITIES);

    private StaffAbilityCalculator() {}

    public static boolean isStaffItem(String sourceItemId) {
        return STAFF_ITEMS.contains(sourceItemId);
    }

    public static List<Mode> availableModes(Set<String> activeOwnerKeys) {
        return availableModes(activeOwnerKeys, null);
    }

    /** Adds source modes gated by an exact native head-slot item independently of accessory slots. */
    public static List<Mode> availableModes(Set<String> activeOwnerKeys, String equippedHeadItemSourceId) {
        Set<String> owners = activeOwnerKeys == null ? Set.of() : activeOwnerKeys;
        List<Mode> available = new java.util.ArrayList<>();
        if (owners.contains(WITCH_MASK_OWNER)) available.addAll(WITCH_MASK_MODES);
        if (owners.contains(BEWITCHED_PENDANT_OWNER)) available.add(SUMMON_SKELETONS);
        if (owners.contains(EVOKER_MASK_OWNER)) {
            available.add(EVOKER_SUMMON_VEXES);
            available.add(EVOKER_CIRCLE_FANGS);
            available.add(EVOKER_LINE_FANGS);
            available.add(EVOKER_WIND_KNOCKBACK);
            available.add(EVOKER_FIREBALL);
        }
        if (owners.contains(SPELL_TELEPORT_OWNER)) available.add(SPELL_TELEPORT);
        if (owners.contains(SPELL_DEAD_TELEPORT_OWNER)) {
            available.add(SPELL_DEAD_TELEPORT);
            available.add(SPELL_SPAWN_TELEPORT);
        }
        if (owners.contains(SPELL_LIFESTEAL_OWNER)) available.add(SPELL_LIFESTEAL);
        if (owners.contains(SPELL_EVOCATION_OWNER)) available.add(SPELL_EVOCATION);
        if (SACRED_AURA_HEAD_ITEM_SOURCE_ID.equals(equippedHeadItemSourceId)) available.add(SACRED_AURA);
        if (owners.contains(SPELL_LIGHTNING_BOLT_OWNER)) available.add(THUNDER_BOLT);
        if (owners.contains(SPELL_LIGHT_BOLT_OWNER)) available.add(THUNDER_BOLT_CHAIN);
        if (owners.contains(SPELL_SUPERSONIC_OWNER)) available.add(SUPERSONIC);
        if (owners.contains(CROWN_OF_CALAMITY_OWNER)) available.add(SUMMON_CALAMITY_KNIGHTS);
        if (owners.contains(CROWN_OF_EXPERTISE_OWNER)) available.add(SUMMON_ANGELS);
        if (owners.contains(ARCANE_HOOD_OWNER)) {
            available.add(SUMMON_ARCANE);
            available.add(SELF_RESIST);
        }
        if (owners.contains(FALLEN_MARBLE_MASK_OWNER)) available.add(MASK_CHARGE);
        if (owners.contains(INFERNAL_HEART_OWNER)) available.add(INFERNAL_CHARGE);
        return List.copyOf(available);
    }

    public static Mode modeBySourceId(int sourceModeId) {
        if (SUMMON_SKELETONS.sourceModeId() == sourceModeId) return SUMMON_SKELETONS;
        if (EVOKER_SUMMON_VEXES.sourceModeId() == sourceModeId) return EVOKER_SUMMON_VEXES;
        if (EVOKER_CIRCLE_FANGS.sourceModeId() == sourceModeId) return EVOKER_CIRCLE_FANGS;
        if (EVOKER_LINE_FANGS.sourceModeId() == sourceModeId) return EVOKER_LINE_FANGS;
        if (EVOKER_WIND_KNOCKBACK.sourceModeId() == sourceModeId) return EVOKER_WIND_KNOCKBACK;
        if (EVOKER_FIREBALL.sourceModeId() == sourceModeId) return EVOKER_FIREBALL;
        if (SPELL_TELEPORT.sourceModeId() == sourceModeId) return SPELL_TELEPORT;
        if (SPELL_DEAD_TELEPORT.sourceModeId() == sourceModeId) return SPELL_DEAD_TELEPORT;
        if (SPELL_SPAWN_TELEPORT.sourceModeId() == sourceModeId) return SPELL_SPAWN_TELEPORT;
        if (SPELL_LIFESTEAL.sourceModeId() == sourceModeId) return SPELL_LIFESTEAL;
        if (SPELL_EVOCATION.sourceModeId() == sourceModeId) return SPELL_EVOCATION;
        if (SACRED_AURA.sourceModeId() == sourceModeId) return SACRED_AURA;
        if (THUNDER_BOLT.sourceModeId() == sourceModeId) return THUNDER_BOLT;
        if (THUNDER_BOLT_CHAIN.sourceModeId() == sourceModeId) return THUNDER_BOLT_CHAIN;
        if (SUPERSONIC.sourceModeId() == sourceModeId) return SUPERSONIC;
        if (SUMMON_CALAMITY_KNIGHTS.sourceModeId() == sourceModeId) return SUMMON_CALAMITY_KNIGHTS;
        if (SUMMON_ANGELS.sourceModeId() == sourceModeId) return SUMMON_ANGELS;
        if (SUMMON_ARCANE.sourceModeId() == sourceModeId) return SUMMON_ARCANE;
        if (SELF_RESIST.sourceModeId() == sourceModeId) return SELF_RESIST;
        if (MASK_CHARGE.sourceModeId() == sourceModeId) return MASK_CHARGE;
        if (INFERNAL_CHARGE.sourceModeId() == sourceModeId) return INFERNAL_CHARGE;
        return WITCH_MASK_MODES.stream()
                .filter(mode -> mode.sourceModeId() == sourceModeId)
                .findFirst()
                .orElse(null);
    }

    /**
     * Resolves a staff item-use event. Sneaking cycles the currently implemented
     * modes; ordinary use activates the selected mode. Cooldowns are stored under
     * the exact dynamic-property key shape used by the Bedrock script.
     */
    public static UseResult resolveUse(
            Set<String> activeOwnerKeys,
            String usedItemSourceId,
            String mainHandSourceId,
            boolean sneaking,
            long currentTick,
            SourceDynamicPropertyStore state
    ) {
        return resolveUse(activeOwnerKeys, null, usedItemSourceId, mainHandSourceId,
                sneaking, currentTick, state);
    }

    public static UseResult resolveUse(
            Set<String> activeOwnerKeys,
            String equippedHeadItemSourceId,
            String usedItemSourceId,
            String mainHandSourceId,
            boolean sneaking,
            long currentTick,
            SourceDynamicPropertyStore state
    ) {
        if (!isStaffItem(usedItemSourceId)) {
            return new UseResult(UseAction.IGNORED, null, -1, 0L, 0L);
        }

        List<Mode> modes = availableModes(activeOwnerKeys, equippedHeadItemSourceId);
        if (modes.isEmpty()) {
            return new UseResult(UseAction.NO_AVAILABLE_MODE, null, -1, 0L, 0L);
        }
        if (state.getNumber(LAST_USE_TICK_PROPERTY, -1.0D) == currentTick) {
            return new UseResult(UseAction.IGNORED, null, -1, 0L, 0L);
        }
        state.setNumber(LAST_USE_TICK_PROPERTY, currentTick);

        if (sneaking) {
            int current = Math.max(0, state.getInt(MODE_PROPERTY, 0));
            int next = (current + 1) % modes.size();
            state.setInt(MODE_PROPERTY, next);
            return new UseResult(UseAction.MODE_CHANGED, modes.get(next), next, 0L, 0L);
        }

        int index = state.getInt(MODE_PROPERTY, 0);
        if (index < 0 || index >= modes.size()) index = 0;
        Mode selected = modes.get(index);
        String cooldownKey = cooldownKey(selected.abilityId());
        double cooldownUntil = state.getNumber(cooldownKey, 0.0D);
        if (Double.isFinite(cooldownUntil) && cooldownUntil > currentTick) {
            long remaining = (long) Math.ceil(cooldownUntil - currentTick);
            return new UseResult(UseAction.ON_COOLDOWN, selected, index, cooldownUntil, remaining);
        }

        int cooldownTicks = calculateCooldownTicks(
                selected.baseCooldownTicks(), activeOwnerKeys, mainHandSourceId);
        long cooldownEnd = currentTick + cooldownTicks;
        state.setNumber(cooldownKey, cooldownEnd);
        return new UseResult(UseAction.ACTIVATED, selected, index, cooldownEnd, 0L);
    }

    public static String cooldownKey(String abilityId) {
        return COOLDOWN_PREFIX + abilityId;
    }

    /** Reproduces the Bedrock cooldown modifiers, including additive stacking. */
    public static int calculateCooldownTicks(
            int baseTicks,
            Set<String> activeOwnerKeys,
            String mainHandSourceId
    ) {
        Set<String> owners = activeOwnerKeys == null ? Set.of() : activeOwnerKeys;
        double multiplier = 1.0D;
        if (owners.contains("arena:charm_of_myths_ring")) multiplier -= 0.1D;
        if (owners.contains("arena:arcane_flower_talisman")) multiplier -= 0.2D;
        if (owners.contains("arena:spell_engine_amulet")) multiplier -= 0.1D;
        if ("arena:hemlock_staff".equals(mainHandSourceId)) multiplier -= 0.1D;
        if (owners.contains("arena:rotten_brain_amulet")) multiplier -= 0.2D;
        if (owners.contains("arena:mind_electric_amulet")) multiplier -= 0.25D;
        if (owners.contains("arena:spirit_ring_ring")) multiplier -= 0.1D;
        if (owners.contains("arena:overflowing_core_charm")) multiplier += 0.3D;
        return (int) Math.floor((baseTicks * multiplier) + 1.0e-9D);
    }

    /** Resolves the source spell-duration and spell-strength accessory bonuses. */
    public static EffectParameters calculateEffectParameters(Mode mode, Set<String> activeOwnerKeys) {
        if (mode.effectId() == null) {
            return new EffectParameters(null, 0, 0);
        }
        Set<String> owners = activeOwnerKeys == null ? Set.of() : activeOwnerKeys;
        double durationMultiplier = owners.contains("arena:spell_duration_engine_amulet") ? 1.2D : 1.0D;
        int amplifierBonus = calculateAmplifierBonus(owners);

        return new EffectParameters(
                mode.effectId(),
                (int) Math.floor(mode.baseEffectDurationTicks() * durationMultiplier),
                mode.baseAmplifier() + amplifierBonus
        );
    }

    public static int calculateAmplifierBonus(Set<String> activeOwnerKeys) {
        Set<String> owners = activeOwnerKeys == null ? Set.of() : activeOwnerKeys;
        int bonus = 0;
        if (owners.contains("arena:sorcerer_emblem_amulet")) bonus++;
        if (owners.contains("arena:avenger_emblem_amulet")) bonus++;
        if (owners.contains("arena:spell_strength_engine_amulet")) bonus += 2;
        if (owners.contains("arena:infused_earring_earring")) bonus += 2;
        if (owners.contains("arena:infused_earring_earringdown")) bonus += 2;
        return bonus;
    }

    public static double calculateDashStrength(Set<String> activeOwnerKeys) {
        return 2.6D + (calculateAmplifierBonus(activeOwnerKeys) * 0.25D);
    }

    public enum UseAction {
        IGNORED,
        NO_AVAILABLE_MODE,
        MODE_CHANGED,
        ON_COOLDOWN,
        ACTIVATED
    }

    public static double calculateWindKnockbackStrength(double distance) {
        if (!Double.isFinite(distance) || distance < 0.0D) return 1.0D;
        return Math.max(1.0D, 5.0D - distance);
    }

    public enum Kind {
        SELF_HEAL,
        SUMMON_SKELETONS,
        POSITIVE_AURA,
        NEGATIVE_AURA,
        DASH,
        WIND_KNOCKBACK,
        FIREBALL,
        TELEPORT,
        TELEPORT_LAST_DEATH,
        TELEPORT_SPAWN,
        LIFESTEAL,
        AREA_FANGS,
        INSTANT_HEALTH_AURA,
        LIGHTNING_CHAIN,
        SUPERSONIC,
        SUMMON_CALAMITY_SKELETONS,
        SUMMON_ANGELIC_VEXES,
        SUMMON_ARCANE_VEXES,
        SELF_RESIST,
        MASK_CHARGE,
        INFERNAL_CHARGE,
        CIRCLE_FANGS,
        LINE_FANGS,
        SUMMON_VEXES
    }

    public enum TargetGroup {
        SELF,
        PLAYERS_TAMED_AND_GOLEMS,
        MONSTERS,
        ALL_ENTITIES
    }

    public record Mode(
            int sourceModeId,
            String abilityId,
            String displayName,
            Kind kind,
            int baseCooldownTicks,
            int delayTicks,
            String effectId,
            int baseEffectDurationTicks,
            int baseAmplifier,
            TargetGroup targetGroup
    ) {}

    public record UseResult(
            UseAction action,
            Mode mode,
            int selectedIndex,
            double cooldownUntilTick,
            long remainingCooldownTicks
    ) {}

    public record EffectParameters(String effectId, int durationTicks, int amplifier) {}
}
