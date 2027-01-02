package dev.apotheotic.archaism.common.combat;

import java.util.List;
import java.util.Set;

/**
 * Pure source-rule evaluation for Archaism Trinkets V1.4.2 player evasion.
 * Platform code supplies the random roll and executes each returned teleport.
 */
public final class EvasionCalculator {
    public enum DamageCause {
        OTHER,
        FIRE,
        LAVA,
        FIRE_TICK,
        FALL,
        PROJECTILE
    }

    private EvasionCalculator() {}

    public static Outcome calculate(
            Set<String> activeOwnerKeys,
            List<String> armorSourceIds,
            double incomingDamage,
            DamageCause damageCause,
            int oneBasedRoll
    ) {
        return calculate(activeOwnerKeys, armorSourceIds, incomingDamage, damageCause,
                oneBasedRoll, Double.POSITIVE_INFINITY);
    }

    public static Outcome calculate(
            Set<String> activeOwnerKeys,
            List<String> armorSourceIds,
            double incomingDamage,
            DamageCause damageCause,
            int oneBasedRoll,
            double healthAfterDamage
    ) {
        Set<String> owners = activeOwnerKeys == null ? Set.of() : activeOwnerKeys;
        DamageCause cause = damageCause == null ? DamageCause.OTHER : damageCause;

        int chance = evasionChancePercent(owners, armorSourceIds);
        boolean randomTeleport = chance > 0 && oneBasedRoll >= 1 && oneBasedRoll <= 100
                && oneBasedRoll <= chance;
        boolean fireCause = cause == DamageCause.FIRE
                || cause == DamageCause.LAVA
                || cause == DamageCause.FIRE_TICK;
        boolean genericItemTeleport = (owners.contains("arena:chorus_totem_talisman")
                || owners.contains("arena:ethereal_sight_mask_face")
                || owners.contains("arena:feared_end_hat_face"))
                && !fireCause && cause != DamageCause.FALL;
        boolean enderRingTeleport = owners.contains("eu:ender_ring_ring")
                && Double.isFinite(incomingDamage) && incomingDamage <= 15.0D;
        boolean evasiveFire = fireCause && (owners.contains("arena:ethereal_sight_mask_face")
                || owners.contains("arena:feared_end_hat_face"));
        boolean etherealProjectileRefund = cause == DamageCause.PROJECTILE
                && owners.contains("arena:ethereal_sight_mask_face");
        boolean witherMaskProjectileRefund = cause == DamageCause.PROJECTILE
                && owners.contains("arena:wither_mask_face")
                && Double.isFinite(healthAfterDamage) && healthAfterDamage <= 10.0D;

        return new Outcome(chance, randomTeleport, genericItemTeleport,
                enderRingTeleport, evasiveFire,
                randomTeleport || etherealProjectileRefund || witherMaskProjectileRefund,
                witherMaskProjectileRefund);
    }

    /**
     * Calculates the source chance map plus the per-piece Fallen Marble deduction.
     * This is exposed separately so loaders can avoid consuming a random value when
     * no positive percentage chance is active.
     */
    /**
     * Maps common Minecraft damage-source message IDs into the five Bedrock victim-hit
     * damage causes relevant to evasion. Projectile entity type is supplied by the loader.
     */
    public static DamageCause mapDamageCause(String messageId, boolean projectileSource) {
        if (messageId != null) {
            switch (messageId) {
                case "inFire", "fire" -> { return DamageCause.FIRE; }
                case "onFire", "fireTick" -> { return DamageCause.FIRE_TICK; }
                case "lava" -> { return DamageCause.LAVA; }
                case "fall" -> { return DamageCause.FALL; }
                case "projectile" -> { return DamageCause.PROJECTILE; }
                default -> { }
            }
        }
        return projectileSource ? DamageCause.PROJECTILE : DamageCause.OTHER;
    }

    public static int evasionChancePercent(Set<String> activeOwnerKeys, List<String> armorSourceIds) {
        Set<String> owners = activeOwnerKeys == null ? Set.of() : activeOwnerKeys;
        int chance = 0;
        if (owners.contains("arena:black_belt_body")) chance += 10;
        if (owners.contains("arena:deformed_cross_talisman")) chance += 15;
        if (owners.contains("twm:strong_ender_ring_witherring")) chance += 10;
        if (owners.contains("twm:strong_ender_ring_witherringdown")) chance += 10;
        if (owners.contains("arena:rune_of_clarity_rune")) chance += 4;
        if (owners.contains("arena:rune_of_clarity_runedown")) chance += 4;
        if (armorSourceIds != null) {
            for (String sourceId : armorSourceIds) {
                if (sourceId != null && sourceId.startsWith("arena:fallen_marble_")) chance -= 3;
            }
        }
        return chance;
    }

    public record Outcome(
            int evasionChancePercent,
            boolean randomTeleport,
            boolean itemTeleport,
            boolean enderRingTeleport,
            boolean evasiveFire,
            boolean refundIncomingDamage,
            boolean witherMaskProjectileRefund
    ) {
        public int normalTeleportCount() {
            return (randomTeleport ? 1 : 0)
                    + (itemTeleport ? 1 : 0)
                    + (enderRingTeleport ? 1 : 0);
        }
    }
}
