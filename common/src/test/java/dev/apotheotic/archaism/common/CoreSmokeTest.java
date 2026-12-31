package dev.apotheotic.archaism.common;

import dev.apotheotic.archaism.common.accessory.AccessoryDefinition;
import dev.apotheotic.archaism.common.accessory.AccessoryRegistry;
import dev.apotheotic.archaism.common.accessory.AccessorySlot;
import dev.apotheotic.archaism.common.stats.AccessoryStats;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Dependency-free smoke test invoked by the Gradle smokeTest task. */
public final class CoreSmokeTest {
    public static void main(String[] args) {
        if (AccessorySlot.values().length != 21) throw new AssertionError("Expected 21 source slots");
        if (!AccessorySlot.RING.curiosSlotId().equals("archaism_ring")) throw new AssertionError("Curios slot mapping");
        if (!AccessorySlot.RING.trinketsSlotId().equals("archaism/ring")) throw new AssertionError("Trinkets slot mapping");

        AccessoryDefinition ring = new AccessoryDefinition(
                "arena:smoke_test_ring", List.of(AccessorySlot.RING),
                Map.of("health", 4.0, "speed", 0.01), Set.of("smoke-test"));
        AccessoryRegistry registry = AccessoryRegistry.builder().register(ring).build();
        if (registry.size() != 1 || registry.inSlot(AccessorySlot.RING).size() != 1) {
            throw new AssertionError("Registry indexing failed");
        }
        Map<String, Double> stats = AccessoryStats.calculate(List.of(ring));
        if (stats.get("health") != 24.0 || stats.get("speed") != 0.11) {
            throw new AssertionError("Static modifier aggregation failed: " + stats);
        }
        if (AccessoryStats.calculate(List.of(), true).get("speed") != 0.2) {
            throw new AssertionError("rush_of_fear speed state not preserved");
        }
        boolean rejected = false;
        try { AccessoryRegistry.builder().register(ring).register(ring); }
        catch (IllegalStateException expected) { rejected = true; }
        if (!rejected) throw new AssertionError("Duplicate item ID was not rejected");
        System.out.println("Core smoke tests passed; slots=" + AccessorySlot.values().length);
    }
}
