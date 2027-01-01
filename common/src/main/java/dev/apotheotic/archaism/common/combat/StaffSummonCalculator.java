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
    public static final int VEX_LIFETIME_TICKS = 1200;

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

    public record Bonuses(int summonCount, int meleeDamage, int rangedDamage, int health) {}
    public record SummonPosition(double x, double y, double z) {}
}
