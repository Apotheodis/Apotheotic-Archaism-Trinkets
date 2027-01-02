package dev.apotheotic.archaism.common.combat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Source-derived summon caps, equipment bonuses and radial Vex placement. */
public final class StaffSummonCalculator {
    public static final int VEX_BASE_COUNT = 3;
    public static final int VEX_BASE_COOLDOWN_TICKS = 2400;
    public static final int VEX_CAST_DELAY_TICKS = 15;
    public static final double VEX_RING_RADIUS = 2.5D;
    public static final double VEX_VERTICAL_OFFSET = 1.2D;
    public static final String CALAMITY_KNIGHT_TAG = "archaism:calamity_knight";
    public static final String OWNER_FOLLOW_TAG = "archaism:following_owner";
    public static final String STRAY_SUMMON_TAG = "archaism:stray_summon";
    public static final double OWNER_FOLLOW_SPEED = 1.0D;
    public static final double OWNER_FOLLOW_START_DISTANCE_SQUARED = 64.0D;
    public static final double OWNER_FOLLOW_STOP_DISTANCE_SQUARED = 16.0D;
    public static final double OWNER_TARGET_MAX_DISTANCE = 64.0D;
    public static final double ANGELIC_VEX_MONSTER_TARGET_MAX_DISTANCE = 70.0D;
    public static final String OWNER_HURT_BY_TIMESTAMP_PREFIX = "archaism:owner_hurt_by_tick_";
    public static final String OWNER_HURT_TARGET_TIMESTAMP_PREFIX = "archaism:owner_hurt_target_tick_";
    public static final String ANGELIC_VEX_SOURCE_TAG = "archaism:source_entity_arena_angelic_vex";

    /** Stable scoreboard tag for the Bedrock source identity carried by a Java fallback entity. */
    public static String sourceEntityTag(String sourceEntityId) {
        if (sourceEntityId == null || !sourceEntityId.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) {
            throw new IllegalArgumentException("Invalid source entity identifier: " + sourceEntityId);
        }
        return "archaism:source_entity_" + sourceEntityId.replace(':', '_');
    }

    public static String ownerHurtByTimestampTag(int timestamp) {
        return OWNER_HURT_BY_TIMESTAMP_PREFIX + timestamp;
    }

    public static String ownerHurtTargetTimestampTag(int timestamp) {
        return OWNER_HURT_TARGET_TIMESTAMP_PREFIX + timestamp;
    }

    /** Selects the highest-priority source owner-target goal that can acquire its candidate. */
    public static OwnerTargetEvent selectOwnerTargetEvent(
            boolean attackerEventPending, boolean attackerTargetValid,
            boolean attackedTargetEventPending, boolean attackedTargetValid) {
        if (attackerEventPending && attackerTargetValid) return OwnerTargetEvent.OWNER_HURT_BY;
        if (attackedTargetEventPending && attackedTargetValid) return OwnerTargetEvent.OWNER_HURT_TARGET;
        return OwnerTargetEvent.NONE;
    }

    public enum OwnerTargetEvent {
        NONE,
        OWNER_HURT_BY,
        OWNER_HURT_TARGET
    }

    public static boolean isWithinOwnerTargetRange(double distanceSquared) {
        return isWithinTargetRange(distanceSquared, OWNER_TARGET_MAX_DISTANCE);
    }

    public static boolean isWithinAngelicVexMonsterTargetRange(double distanceSquared) {
        return isWithinTargetRange(distanceSquared, ANGELIC_VEX_MONSTER_TARGET_MAX_DISTANCE);
    }

    private static boolean isWithinTargetRange(double distanceSquared, double maxDistance) {
        return Double.isFinite(distanceSquared) && distanceSquared >= 0.0D
                && distanceSquared <= maxDistance * maxDistance;
    }

    public static boolean shouldStartOwnerFollow(double distanceSquared) {
        return distanceSquared > OWNER_FOLLOW_START_DISTANCE_SQUARED;
    }

    public static boolean shouldStopOwnerFollow(double distanceSquared) {
        return distanceSquared <= OWNER_FOLLOW_STOP_DISTANCE_SQUARED;
    }
    public static final int CALAMITY_WITHER_DURATION_TICKS = 14 * 20;

    private StaffSummonCalculator() {}

    public static Bonuses calculateBonuses(
            Set<String> owners, Set<String> equippedItems, String mainHandSourceId) {
        Set<String> tags = owners == null ? Set.of() : owners;
        Set<String> equipment = equippedItems == null ? Set.of() : equippedItems;
        int count = 0;
        int melee = 0;
        int ranged = 0;
        int life = 0;

        if (tags.contains("arena:celestial_emblem_amulet")) {
            count++; melee++; ranged++; life += 2;
        }
        if (tags.contains("arena:haunted_ring_ring")) ranged++;
        if (tags.contains("arena:hauled_ring_ring")) melee++;
        if (tags.contains("arena:divine_orb_charm")) life += 4;
        if (tags.contains("arena:malingnant_orb_charm")) { ranged++; melee++; }

        if (equipment.contains("arena:hades_chestplate")) count++;
        if (equipment.contains("arena:arena_chestplate")) ranged++;
        if (equipment.contains("arena:witch_hat")) life += 2;
        if (equipment.contains("arena:mage_chestplate")) { life += 2; count++; }
        if (equipment.contains("arena:arcane_chestplate")) count++;
        if (equipment.contains("arena:mage_leggings")) life += 2;
        if (equipment.contains("arena:mage_boots")) life += 2;

        if ("arena:marble_staff".equals(mainHandSourceId)) life += 2;
        if ("arena:pumpkim_staff".equals(mainHandSourceId)) { melee += 2; ranged++; }

        if (tags.contains("arena:summoner_wand_amulet")) count++;
        if (tags.contains("arena:marble_summoner_wand_amulet")) count += 2;
        if (tags.contains("arena:hemlock_summoner_wand_amulet")) count += 3;
        if (tags.contains("arena:overflowing_core_charm")) { ranged++; melee++; life += 4; }
        if (tags.contains("arena:sealing_talis_talisman")) count += 2;

        return new Bonuses(count, Math.min(melee, 10), Math.min(ranged, 10), Math.min(life, 40));
    }

    /**
     * Source-defined maximum health for the supported summoned entity profiles.
     * Bedrock's arena:health+N component groups add 2 HP per life-bonus level;
     * Angelic Vex groups additionally add 2 HP beyond that shared increment.
     *
     * The caller supplies the source identifier rather than relying on the
     * vanilla fallback entity's attributes, which intentionally differ.
     */
    public static double sourceSummonMaxHealth(String sourceEntityId, int lifeBonus) {
        double baseHealth = switch (sourceEntityId) {
            case "arena:skeleton" -> 24.0D;
            case "arena:parched" -> 20.0D;
            case "arena:stray" -> 24.0D;
            case "arena:skeleton_piglin" -> 26.0D;
            case "arena:vex", "arena:arcane_vex" -> 14.0D;
            case "arena:angelic_vex" -> 12.0D;
            case "arena:calamity_wither_skeleton" -> 24.0D;
            default -> throw new IllegalArgumentException("Unknown Archaism summon source ID: " + sourceEntityId);
        };
        int eventLevel = Math.min(40, Math.max(0, lifeBonus));
        // The source only defines even-numbered health+ events from +2 through +40.
        if (eventLevel < 2 || (eventLevel & 1) != 0) return baseHealth;
        double angelicOffset = "arena:angelic_vex".equals(sourceEntityId) ? 2.0D : 0.0D;
        return baseHealth + (eventLevel * 2.0D) + angelicOffset;
    }

    /** Base movement speed declared by the Bedrock summon entity definition. */
    public static double sourceSummonMovementSpeed(String sourceEntityId) {
        return switch (sourceEntityId) {
            case "arena:vex" -> 1.0D;
            case "arena:arcane_vex" -> 0.5D;
            case "arena:angelic_vex" -> 1.35D;
            case "arena:calamity_wither_skeleton" -> 0.19D;
            default -> throw new IllegalArgumentException(
                    "No source movement-speed profile for: " + sourceEntityId);
        };
    }

    /** Incoming damage multipliers from the source damage_sensor component. */
    public static double sourceSummonIncomingDamageMultiplier(String sourceEntityId) {
        return switch (sourceEntityId) {
            case "arena:arcane_vex" -> 0.7D;
            case "arena:calamity_wither_skeleton" -> 0.4D;
            case "arena:vex", "arena:angelic_vex" -> 1.0D;
            default -> throw new IllegalArgumentException(
                    "No source incoming-damage profile for: " + sourceEntityId);
        };
    }

    /** Base melee damage declared by the Bedrock entity definition. */
    public static double sourceSummonAttackDamage(String sourceEntityId) {
        return switch (sourceEntityId) {
            case "arena:skeleton", "arena:parched" -> 2.0D;
            case "arena:skeleton_piglin" -> StaffPiglinSummonCalculator.BASE_MELEE_DAMAGE;
            case "arena:stray" -> 3.0D;
            case "arena:vex" -> 3.0D;
            case "arena:arcane_vex" -> 2.0D;
            case "arena:angelic_vex" -> 5.0D;
            case "arena:calamity_wither_skeleton" -> 1.0D;
            default -> throw new IllegalArgumentException("No source melee attack profile for: " + sourceEntityId);
        };
    }

    /**
     * Source Stray melee attack effect duration. Attack+1 through +5 use
     * eleven seconds; attack+6 through +10 use twelve seconds.
     */
    public static String strayMeleeBonusTag(int meleeBonus) {
        return STRAY_SUMMON_TAG + "_attack_" + Math.max(0, Math.min(10, meleeBonus));
    }

    public static int strayMeleeSlownessDurationTicks(int meleeBonus) {
        int bonus = Math.max(0, Math.min(10, meleeBonus));
        if (bonus >= 6) return 12 * 20;
        if (bonus >= 1) return 11 * 20;
        return 10 * 20;
    }

    public static int availableSlots(int baseMaximum, int summonBonus, int currentSummons) {
        int maximum = Math.max(0, baseMaximum + summonBonus);
        return Math.max(0, maximum - Math.max(0, currentSummons));
    }

    public static int summonCount(int baseCount, int summonBonus, int currentSummons) {
        int available = availableSlots(baseCount, summonBonus, currentSummons);
        return Math.min(Math.max(0, baseCount + summonBonus), available);
    }

    /** Matches the Bedrock rotate(dir, angle) ring: direction is not renormalized. */
    public static List<SummonPosition> ring(double directionX, double directionZ, int count) {
        if (count <= 0) return List.of();
        List<SummonPosition> positions = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            double angle = Math.PI * 2.0D / count * index;
            double cosine = Math.cos(angle);
            double sine = Math.sin(angle);
            double rotatedX = directionX * cosine - directionZ * sine;
            double rotatedZ = directionX * sine + directionZ * cosine;
            positions.add(new SummonPosition(
                    rotatedX * VEX_RING_RADIUS, VEX_VERTICAL_OFFSET, rotatedZ * VEX_RING_RADIUS));
        }
        return List.copyOf(positions);
    }

    public record Bonuses(int summonCount, int meleeDamage, int rangedAttackBonus, int health) {}
    public record SummonPosition(double x, double y, double z) {}
}
