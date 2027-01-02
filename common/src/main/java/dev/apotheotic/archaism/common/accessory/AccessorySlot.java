package dev.apotheotic.archaism.common.accessory;

import java.util.Arrays;
import java.util.Optional;

/** The 21 logical accessory slots used by the Bedrock source pack. */
public enum AccessorySlot {
    HEAD("head"),
    BODY("body"),
    FEET("feet"),
    NECKLACE("necklace"),
    RING("ring"),
    CHARM("charm"),
    GAUNTLET("gauntlet"),
    TALISMAN("talisman"),
    HEARTY_CHARM("heartycharm"),
    DOLL("doll"),
    WITHER_RING("witherring"),
    ARCHAIC_CHARM("archaiccharm"),
    BOOK("book"),
    AMULET("amulet"),
    EARRING("earring"),
    GAUNTLET_LEFT("gauntletleft"),
    WITHER_RING_DOWN("witherringdown"),
    EARRING_DOWN("earringdown"),
    FACE("face"),
    RUNE("rune"),
    RUNE_DOWN("runedown");

    private static final String TRINKETS_GROUP = "archaism";
    private final String sourceId;

    AccessorySlot(String sourceId) {
        this.sourceId = sourceId;
    }

    public String sourceId() {
        return sourceId;
    }

    /** Curios slot identifiers are prefixed to avoid collisions with other mods. */
    public String curiosSlotId() {
        return "archaism_" + sourceId;
    }

    /** Trinkets stores custom slots as group/slot identifiers. */
    public String trinketsSlotId() {
        return TRINKETS_GROUP + "/" + sourceId;
    }

    public static Optional<AccessorySlot> fromSourceId(String sourceId) {
        return Arrays.stream(values()).filter(slot -> slot.sourceId.equals(sourceId)).findFirst();
    }

    public static Optional<AccessorySlot> fromCuriosSlotId(String curiosId) {
        if (curiosId == null || !curiosId.startsWith("archaism_")) return Optional.empty();
        return fromSourceId(curiosId.substring("archaism_".length()));
    }

    public static Optional<AccessorySlot> fromTrinketsSlotId(String group, String slotId) {
        if (!TRINKETS_GROUP.equals(group)) return Optional.empty();
        return fromSourceId(slotId);
    }

    /** Resolves any of this mod's native slot identifiers into the source slot. */
    public static Optional<AccessorySlot> fromNativeSlotId(String nativeSlotId) {
        if (nativeSlotId == null) return Optional.empty();
        if (nativeSlotId.startsWith("archaism_")) return fromCuriosSlotId(nativeSlotId);
        if (nativeSlotId.startsWith(TRINKETS_GROUP + "/")) {
            return fromTrinketsSlotId(TRINKETS_GROUP, nativeSlotId.substring(TRINKETS_GROUP.length() + 1));
        }
        return fromSourceId(nativeSlotId);
    }
}
