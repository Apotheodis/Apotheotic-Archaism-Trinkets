package dev.apotheotic.archaism.common.accessory;

import java.util.Objects;

/** Portable subset of a Bedrock item definition used to register faithful Java item instances. */
public record ItemProfile(
        String itemPath,
        int maxStackSize,
        int maxDamage,
        int attackDamage,
        boolean fireResistant,
        String rarity,
        boolean enchantedGlint,
        boolean handEquipped,
        boolean allowOffHand,
        String wearableSlot,
        int wearableProtection
) {
    public ItemProfile {
        Objects.requireNonNull(itemPath, "itemPath");
        Objects.requireNonNull(rarity, "rarity");
        if (itemPath.isBlank()) throw new IllegalArgumentException("itemPath must be non-blank");
        if (maxStackSize < 1 || maxStackSize > 99) throw new IllegalArgumentException("Invalid stack size for " + itemPath);
        if (maxDamage < 0 || attackDamage < 0 || wearableProtection < 0) throw new IllegalArgumentException("Negative source item stat for " + itemPath);
        if (maxDamage > 0 && maxStackSize != 1) {
            throw new IllegalArgumentException("Durable Java items must be unstackable: " + itemPath);
        }
    }

    public static ItemProfile defaults(String itemPath) {
        return new ItemProfile(itemPath, 64, 0, 0, false, "common", false, false, true, null, 0);
    }
}
