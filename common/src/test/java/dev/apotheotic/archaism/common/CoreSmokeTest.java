package dev.apotheotic.archaism.common;

import dev.apotheotic.archaism.common.accessory.AccessoryDefinition;
import dev.apotheotic.archaism.common.accessory.AccessoryRegistry;
import dev.apotheotic.archaism.common.accessory.AccessorySlot;
import dev.apotheotic.archaism.common.generated.GeneratedAccessoryCatalog;
import dev.apotheotic.archaism.common.generated.GeneratedPassiveEffectCatalog;
import dev.apotheotic.archaism.common.effects.PassiveEffectCalculator;
import dev.apotheotic.archaism.common.effects.PassiveEffectRule;
import dev.apotheotic.archaism.common.effects.PassiveEffectConditionEvaluator;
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
                "arena:smoke_test_ring", "archaism_trinkets:smoke_test_ring", List.of(AccessorySlot.RING),
                Map.of("health", 4.0, "speed", 0.01), Set.of("smoke-test"));
        AccessoryRegistry registry = AccessoryRegistry.builder().register(ring).build();
        if (registry.size() != 1 || registry.inSlot(AccessorySlot.RING).size() != 1) throw new AssertionError("Registry indexing failed");
        if (registry.findByJavaIdentifier("archaism_trinkets:smoke_test_ring").isEmpty()) throw new AssertionError("Java ID index failed");
        Map<String, Double> stats = AccessoryStats.calculate(List.of(ring));
        if (stats.get("health") != 24.0 || stats.get("speed") != 0.11) throw new AssertionError("Static modifier aggregation failed: " + stats);
        if (AccessoryStats.calculate(List.of(), true).get("speed") != 0.2) throw new AssertionError("rush_of_fear speed state not preserved");

        AccessoryRegistry generated = GeneratedAccessoryCatalog.createRegistry();
        if (generated.size() != 857 || generated.mappedJavaItemCount() != 621) {
            throw new AssertionError("Generated catalog coverage mismatch: " + generated.size() + " source / " + generated.mappedJavaItemCount() + " Java items");
        }
        AccessoryDefinition claws = generated.find("arena:a_feral_claws").orElseThrow();
        if (generated.findByJavaIdentifier("archaism_trinkets:a_feral_claws").orElseThrow() != claws) throw new AssertionError("Generated Java mapping failed");
        if (!claws.slots().contains(AccessorySlot.GAUNTLET) || !claws.slots().contains(AccessorySlot.GAUNTLET_LEFT)) throw new AssertionError("Multi-slot mapping was lost");
        if (claws.statModifiers().get("attack") != 1.0 || claws.statModifiers().get("meleeD") != 0.05) throw new AssertionError("Source modifiers were not preserved");
        if (GeneratedPassiveEffectCatalog.RULES.size() != 449) throw new AssertionError("Passive source rule count changed");

        List<PassiveEffectRule> testRules = List.of(
                new PassiveEffectRule("test:boots", "strength", 3, 330, "1", "test.js"),
                new PassiveEffectRule("test:ring", "weakness", 1, 60, "1", "test.js"),
                new PassiveEffectRule("test:amulet", "resistance", 6, 120, "1", "test.js")
        );
        Map<String, PassiveEffectCalculator.ActiveEffect> effects = PassiveEffectCalculator.calculate(
                testRules, Set.of("test:boots", "test:ring", "test:amulet"), Set.of(), "1"::equals);
        if (effects.get("strength").amplifierLevel() != 2 || effects.containsKey("weakness")) throw new AssertionError("Opposed passive effects were not subtracted correctly");
        if (effects.get("resistance").amplifierLevel() != 4) throw new AssertionError("Resistance cap failed");
        Map<String, PassiveEffectCalculator.ActiveEffect> immune = PassiveEffectCalculator.calculate(
                testRules, Set.of("test:boots", "test:ring", "test:amulet"), Set.of("strength"), "1"::equals);
        if (immune.containsKey("strength")) throw new AssertionError("Passive effect immunity failed");

        Map<String, Object> sourceSnapshot = Map.ofEntries(
                Map.entry("player.dimension.id", "minecraft:nether"),
                Map.entry("belowBlock?.typeId", "minecraft:ice"),
                Map.entry("headBlock.typeId", "minecraft:water"),
                Map.entry("feetBlock?.typeId", "minecraft:water"),
                Map.entry("player.getComponent('minecraft:health').currentValue", 8.0),
                Map.entry("player.getDynamicProperty('arena:cherry_blossom_charm')", 63.0),
                Map.entry("player.hasTag('mask9_ready')", true),
                Map.entry("player.isSneaking", false),
                Map.entry("player.isSleeping", false),
                Map.entry("player.isFalling", false),
                Map.entry("player.level", 30.0),
                Map.entry("world.getTimeOfDay()", 14000.0),
                Map.entry("player.getVelocity().x", 0.0),
                Map.entry("player.getVelocity().y", 0.0),
                Map.entry("player.getVelocity().z", 0.0),
                Map.entry("mainhand?.typeId", "minecraft:golden_axe"),
                Map.entry("mainhand?.amount", 1.0),
                Map.entry("headItem?.typeId", "arena:marble_helmet_h"),
                Map.entry("chestItem?.typeId", "arena:marble_chestplate"),
                Map.entry("legsItem?.typeId", "arena:marble_leggings"),
                Map.entry("feetItem?.typeId", "arena:marble_boots")
        );
        if (!PassiveEffectConditionEvaluator.evaluate("player.dimension.id == 'minecraft:nether'", sourceSnapshot::get)) {
            throw new AssertionError("Dimension source condition failed");
        }
        if (!PassiveEffectConditionEvaluator.evaluate("belowBlock?.typeId?.includes('ice')", sourceSnapshot::get)) {
            throw new AssertionError("Optional-chain includes source condition failed");
        }
        if (!PassiveEffectConditionEvaluator.evaluate(
                "player.getComponent('minecraft:health').currentValue <= 10 && !player.isSneaking",
                sourceSnapshot::get)) {
            throw new AssertionError("Composite health/sneaking source condition failed");
        }
        if (!PassiveEffectConditionEvaluator.evaluate(
                "player.getDynamicProperty('arena:cherry_blossom_charm') >= 48", sourceSnapshot::get)) {
            throw new AssertionError("Dynamic-property source condition failed");
        }
        if (!PassiveEffectConditionEvaluator.evaluate(
                "headBlock.typeId?.includes('water') && feetBlock?.typeId?.includes('water')",
                sourceSnapshot::get)) {
            throw new AssertionError("Composite block-condition evaluation failed");
        }
        for (PassiveEffectRule rule : GeneratedPassiveEffectCatalog.RULES) {
            PassiveEffectConditionEvaluator.evaluate(rule.conditionExpression(), pathName -> {
                if (sourceSnapshot.containsKey(pathName)) return sourceSnapshot.get(pathName);
                if (pathName.contains("getDynamicProperty") || pathName.endsWith("currentValue")
                        || pathName.equals("world.getTimeOfDay()") || pathName.equals("player.level")
                        || pathName.endsWith(".amount") || pathName.startsWith("player.getVelocity()")) return 0.0;
                if (pathName.startsWith("player.hasTag(") || pathName.equals("player.isSneaking")
                        || pathName.equals("player.isSleeping") || pathName.equals("player.isFalling")) return false;
                if (pathName.equals("player.dimension.id")) return "minecraft:overworld";
                if (pathName.endsWith(".typeId")) return "minecraft:air";
                return null;
            });
        }

        boolean rejected = false;
        try { AccessoryRegistry.builder().register(ring).register(ring); }
        catch (IllegalStateException expected) { rejected = true; }
        if (!rejected) throw new AssertionError("Duplicate source item ID was not rejected");
        System.out.println("Core smoke tests passed; sourceIds=" + generated.size() + ", javaItems=" + generated.mappedJavaItemCount() + ", slots=" + AccessorySlot.values().length);
    }
}
