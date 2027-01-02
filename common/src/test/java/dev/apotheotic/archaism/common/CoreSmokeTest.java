package dev.apotheotic.archaism.common;

import java.util.UUID;
import dev.apotheotic.archaism.common.accessory.AccessoryDefinition;
import dev.apotheotic.archaism.common.combat.RetaliationCalculator;
import dev.apotheotic.archaism.common.combat.ArmorSetRetaliationCalculator;
import dev.apotheotic.archaism.common.combat.AttackerFamilyRetaliationCalculator;
import dev.apotheotic.archaism.common.combat.RandomShieldRetaliationCalculator;
import dev.apotheotic.archaism.common.combat.EvasionCalculator;
import dev.apotheotic.archaism.common.combat.EvasionTeleportCalculator;
import dev.apotheotic.archaism.common.combat.KillAbilityCalculator;
import dev.apotheotic.archaism.common.combat.KillExperienceCalculator;
import dev.apotheotic.archaism.common.combat.SacredSkullCalculator;
import dev.apotheotic.archaism.common.combat.VictimHitAbilityCalculator;
import dev.apotheotic.archaism.common.combat.ConsciousStarCalculator;
import dev.apotheotic.archaism.common.combat.StaffAbilityCalculator;
import dev.apotheotic.archaism.common.combat.StaffAuraCalculator;
import dev.apotheotic.archaism.common.combat.StaffLightningCalculator;
import dev.apotheotic.archaism.common.combat.StaffSupersonicCalculator;
import dev.apotheotic.archaism.common.combat.StaffLightningChainScheduler;
import dev.apotheotic.archaism.common.combat.StaffAbilityScheduler;
import dev.apotheotic.archaism.common.combat.StaffFangPattern;
import dev.apotheotic.archaism.common.combat.StaffSummonCalculator;
import dev.apotheotic.archaism.common.combat.HydraFireballCalculator;
import dev.apotheotic.archaism.common.combat.ArchaicArnoldCalculator;
import dev.apotheotic.archaism.common.combat.StaffPiglinSummonCalculator;
import dev.apotheotic.archaism.common.combat.StaffSkeletonSummonCalculator;
import dev.apotheotic.archaism.common.combat.StaffSelfResistanceCalculator;
import dev.apotheotic.archaism.common.combat.StaffInfernalChargeCalculator;
import dev.apotheotic.archaism.common.combat.StaffMaskChargeCalculator;
import dev.apotheotic.archaism.common.combat.StaffTeleportCalculator;
import dev.apotheotic.archaism.common.combat.StaffTeleportState;
import dev.apotheotic.archaism.common.movement.ExtraJumpCalculator;
import dev.apotheotic.archaism.common.movement.DashImpulseCalculator;
import dev.apotheotic.archaism.common.movement.ExtraJumpImpulseCalculator;
import dev.apotheotic.archaism.common.accessory.AccessoryRegistry;
import dev.apotheotic.archaism.common.accessory.AccessorySlot;
import dev.apotheotic.archaism.common.generated.GeneratedAccessoryCatalog;
import dev.apotheotic.archaism.common.generated.GeneratedActiveEffectCatalog;
import dev.apotheotic.archaism.common.generated.GeneratedRetaliatoryEffectCatalog;
import dev.apotheotic.archaism.common.generated.GeneratedItemProfiles;
import dev.apotheotic.archaism.common.generated.GeneratedSourceItemMap;
import dev.apotheotic.archaism.common.generated.GeneratedPassiveEffectCatalog;
import dev.apotheotic.archaism.common.generated.GeneratedPassiveImmunityCatalog;
import dev.apotheotic.archaism.common.effects.AccessoryEffectService;
import dev.apotheotic.archaism.common.effects.AccessoryRuntimeData;
import dev.apotheotic.archaism.common.effects.ActiveEffectCalculator;
import dev.apotheotic.archaism.common.effects.ActiveEffectRule;
import dev.apotheotic.archaism.common.effects.PassiveEffectCalculator;
import dev.apotheotic.archaism.common.effects.ManagedStatusEffectOwnership;
import dev.apotheotic.archaism.common.effects.PassiveEffectRule;
import dev.apotheotic.archaism.common.effects.PassiveEffectConditionEvaluator;
import dev.apotheotic.archaism.common.effects.SourceValueResolver;
import dev.apotheotic.archaism.common.stats.AccessoryStats;
import dev.apotheotic.archaism.common.stats.AccessoryAttributeProjection;
import dev.apotheotic.archaism.common.state.TaggedSourceDynamicPropertyStore;
import dev.apotheotic.archaism.common.state.SourceCounterService;
import java.util.HashSet;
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
        if (!"arena:smoke_test_ring".equals(AccessoryEffectService.resolveSourceIdentifier(
                registry, "archaism_trinkets:smoke_test_ring"))) {
            throw new AssertionError("Java accessory ID did not resolve to its source identifier");
        }
        if (!"minecraft:stick".equals(AccessoryEffectService.resolveSourceIdentifier(registry, "minecraft:stick"))) {
            throw new AssertionError("Non-accessory Java ID fallback changed");
        }
        Map<String, Double> stats = AccessoryStats.calculate(List.of(ring));
        if (stats.get("health") != 24.0 || stats.get("speed") != 0.11) throw new AssertionError("Static modifier aggregation failed: " + stats);
        if (AccessoryStats.calculate(List.of(), true).get("speed") != 0.2) throw new AssertionError("rush_of_fear speed state not preserved");

        AccessoryRegistry generated = GeneratedAccessoryCatalog.createRegistry();
        if (generated.size() != 857 || generated.mappedJavaItemCount() != 857) {
            throw new AssertionError("Generated catalog coverage mismatch: " + generated.size() + " source / " + generated.mappedJavaItemCount() + " Java items");
        }
        AccessoryDefinition claws = generated.find("arena:a_feral_claws").orElseThrow();
        if (generated.findByJavaIdentifier("archaism_trinkets:a_feral_claws").orElseThrow() != claws) throw new AssertionError("Generated Java mapping failed");
        if (!"arena:a_feral_claws".equals(AccessoryEffectService.resolveSourceIdentifier(generated, claws.javaIdentifier()))) {
            throw new AssertionError("Generated catalog ID resolution failed");
        }
        for (String sourceId : List.of("arena:hemlock_gauntlets", "arena:ornament_boots")) {
            String javaId = "archaism_trinkets:" + sourceId.substring("arena:".length());
            if (!sourceId.equals(AccessoryEffectService.resolveSourceIdentifier(generated, javaId))) {
                throw new AssertionError("Source-only combat item ID resolution failed for " + sourceId);
            }
        }
        if (GeneratedItemProfiles.PROFILES.size() < 621) {
            throw new AssertionError("Expected all 621 local accessory definitions plus source-defined supporting items");
        }
        Set<String> registeredItemPaths = GeneratedItemProfiles.PROFILES.stream()
                .map(profile -> profile.itemPath())
                .collect(java.util.stream.Collectors.toSet());
        for (String requiredPath : List.of(
                "zombie_soul", "skeleton_soul", "blaze_soul", "spider_soul",
                "cave_spider_soul", "magma_soul",
                "witch_staff", "marble_staff", "hemlock_staff", "pumpkim_staff")) {
            if (!registeredItemPaths.contains(requiredPath)) {
                throw new AssertionError("Source-defined gameplay item was not registered: " + requiredPath);
            }
        }
        if (GeneratedSourceItemMap.SOURCE_BY_JAVA_ID.size() != GeneratedItemProfiles.PROFILES.size()) {
            throw new AssertionError("Every generated source item profile must have a Java-to-Bedrock ID mapping");
        }
        for (String sourceId : List.of(
                "arena:zombie_soul", "arena:skeleton_soul", "arena:blaze_soul",
                "arena:spider_soul", "arena:cave_spider_soul", "arena:magma_soul",
                "arena:witch_staff", "arena:marble_staff", "arena:hemlock_staff", "arena:pumpkim_staff")) {
            String javaId = "archaism_trinkets:" + sourceId.substring("arena:".length());
            if (!sourceId.equals(AccessoryEffectService.resolveSourceIdentifier(generated, javaId))) {
                throw new AssertionError("Non-accessory source ID mapping failed for " + sourceId);
            }
        }
        if (GeneratedItemProfiles.PROFILES.stream().anyMatch(profile ->
                profile.maxStackSize() < 1 || profile.maxStackSize() > 99
                        || profile.maxDamage() < 0
                        || (profile.maxDamage() > 0 && profile.maxStackSize() != 1))) {
            throw new AssertionError("A generated source item profile violates Java item constraints");
        }
        if (GeneratedItemProfiles.PROFILES.stream().noneMatch(profile -> profile.maxDamage() > 0)) {
            throw new AssertionError("Expected source-defined durable accessory item profiles");
        }

        AccessoryDefinition optionalPet = generated.find("ip:chicken_pet").orElseThrow();
        if (!"ip:chicken_pet".equals(optionalPet.javaIdentifier())
                || generated.findByJavaIdentifier("ip:chicken_pet").orElseThrow() != optionalPet) {
            throw new AssertionError("Optional companion item ID was not retained in the runtime index");
        }
        if (!claws.slots().contains(AccessorySlot.GAUNTLET) || !claws.slots().contains(AccessorySlot.GAUNTLET_LEFT)) throw new AssertionError("Multi-slot mapping was lost");
        if (claws.statModifiers().get("attack") != 1.0 || claws.statModifiers().get("meleeD") != 0.05) throw new AssertionError("Source modifiers were not preserved");
        AccessoryAttributeProjection projected = AccessoryAttributeProjection.from(Map.of(
                "health", 24.0, "attack", 2.5, "speed", 0.15));
        if (projected.maxHealth() != 4.0 || projected.attackDamage() != 1.5
                || Math.abs(projected.movementSpeed() - 0.05) > 1.0e-9) {
            throw new AssertionError("Source stats did not project onto vanilla attributes correctly: " + projected);
        }
        RetaliationCalculator.DamageOutcome thornOutcome = RetaliationCalculator.calculate(
                10.0, Set.of(
                        "arena:iron_spikes_earring_earring",
                        "arena:thorn_pendant_necklace",
                        "arena:rune_of_thorns_rune",
                        "arena:hemlock_handshield_gauntlet"),
                "minecraft:air", "minecraft:air", false, true);
        if (Math.abs(thornOutcome.totalDamage() - 8.0) > 1.0e-9
                || Math.abs(thornOutcome.multiplier() - 0.30) > 1.0e-9
                || Math.abs(thornOutcome.flatDamage() - 5.0) > 1.0e-9) {
            throw new AssertionError("Source thorns multiplier/flat stacking changed: " + thornOutcome);
        }
        RetaliationCalculator.DamageOutcome nonCombatOutcome = RetaliationCalculator.calculate(
                10.0, Set.of("arena:thorn_pendant_necklace"), "minecraft:air", "minecraft:air", false, false);
        if (nonCombatOutcome.totalDamage() != 0.0 || nonCombatOutcome.healingAmount() != 0.0) {
            throw new AssertionError("Thorns must not trigger for non-entity damage");
        }
        RetaliationCalculator.DamageOutcome voodooOutcome = RetaliationCalculator.calculate(
                20.0, Set.of("twm:voodoo_doll"), "minecraft:air", "minecraft:air", false, true);
        if (Math.abs(voodooOutcome.multiplier() - 0.10D) > 1.0e-9
                || Math.abs(voodooOutcome.totalDamage() - 2.0D) > 1.0e-9
                || Math.abs(voodooOutcome.healingAmount() - 2.0D) > 1.0e-9) {
            throw new AssertionError("Voodoo Doll must heal and reflect 10% of incoming combat damage");
        }
        RetaliationCalculator.DamageOutcome sacredHeartOutcome = RetaliationCalculator.calculate(
                20.0, Set.of("arena:archaic_sacret_heart_archaiccharm"),
                "minecraft:air", "minecraft:air", false, true);
        if (Math.abs(sacredHeartOutcome.multiplier() - 0.50D) > 1.0e-9
                || Math.abs(sacredHeartOutcome.totalDamage() - 10.0D) > 1.0e-9
                || Math.abs(sacredHeartOutcome.healingAmount() - 5.0D) > 1.0e-9) {
            throw new AssertionError("Sacred Heart must heal 25% and reflect 50% of incoming combat damage");
        }
        RetaliationCalculator.DamageOutcome stackedHeartOutcome = RetaliationCalculator.calculate(
                20.0, Set.of("twm:voodoo_doll", "arena:archaic_sacret_heart_archaiccharm"),
                "minecraft:air", "minecraft:air", false, false);
        if (stackedHeartOutcome.totalDamage() != 0.0D
                || Math.abs(stackedHeartOutcome.healingAmount() - 7.0D) > 1.0e-9) {
            throw new AssertionError("Voodoo Doll and Sacred Heart healing must stack on non-combat damage");
        }
        RetaliationCalculator.DamageOutcome stackedCombatOutcome = RetaliationCalculator.calculate(
                20.0, Set.of("twm:voodoo_doll", "arena:archaic_sacret_heart_archaiccharm"),
                "minecraft:air", "minecraft:air", false, true);
        if (Math.abs(stackedCombatOutcome.multiplier() - 0.60D) > 1.0e-9
                || Math.abs(stackedCombatOutcome.totalDamage() - 12.0D) > 1.0e-9
                || Math.abs(stackedCombatOutcome.healingAmount() - 7.0D) > 1.0e-9) {
            throw new AssertionError("Voodoo Doll and Sacred Heart combat bonuses must stack independently");
        }
        ArmorSetRetaliationCalculator.Outcome armorSetOutcome = ArmorSetRetaliationCalculator.calculate(
                10.0D,
                List.of(
                        "arena:marble_helmet",
                        "arena:ganma_hemlock_chestplate",
                        "arena:stigma_hemlock_leggings",
                        "arena:alpha_hemlock_boots",
                        "arena:apollyon_hemlock_helmet",
                        "arena:arcane_chestplate"),
                Set.of("arena:archaic_incript_paper_archaiccharm"),
                true);
        if (Math.abs(armorSetOutcome.damageMultiplier() - 1.60D) > 1.0e-9
                || Math.abs(armorSetOutcome.flatDamage() - 5.2D) > 1.0e-9
                || armorSetOutcome.bonusExperience() != 25
                || armorSetOutcome.attackerFireSeconds() != 3) {
            throw new AssertionError("Source per-piece armor retaliation/XP/ignition stacking changed: " + armorSetOutcome);
        }
        ArmorSetRetaliationCalculator.Outcome nonMonsterMarble = ArmorSetRetaliationCalculator.calculate(
                10.0D, List.of("arena:marble_helmet"), Set.of(), false);
        if (nonMonsterMarble.damageMultiplier() != 0.0D
                || nonMonsterMarble.bonusExperience() != 0
                || nonMonsterMarble.attackerFireSeconds() != 0) {
            throw new AssertionError("Marble armor retaliation must require a Monster-family attacker");
        }
        AttackerFamilyRetaliationCalculator.Outcome undeadHandshield =
                AttackerFamilyRetaliationCalculator.calculate(
                        Set.of("arena:sighthood_body", "arena:marble_handshield_gauntlet",
                                "arena:marble_handshield_gauntletleft"),
                        true, false);
        if (Math.abs(undeadHandshield.flatDamage() - 6.0D) > 1.0e-9
                || !undeadHandshield.fireDurations().equals(List.of(4, 2, 2))) {
            throw new AssertionError("Undead attacker must receive Sighthood and both Marble Handshield source effects");
        }
        AttackerFamilyRetaliationCalculator.Outcome playerHandshield =
                AttackerFamilyRetaliationCalculator.calculate(
                        Set.of("arena:sighthood_body", "arena:fallen_handshield_gauntlet",
                                "arena:fallen_handshield_gauntletleft"),
                        false, true);
        if (Math.abs(playerHandshield.flatDamage() - 6.0D) > 1.0e-9
                || !playerHandshield.fireDurations().equals(List.of(4, 2, 2))) {
            throw new AssertionError("Player attacker must receive Sighthood and both Fallen Handshield source effects");
        }
        AttackerFamilyRetaliationCalculator.Outcome wrongFamily =
                AttackerFamilyRetaliationCalculator.calculate(
                        Set.of("arena:marble_handshield_gauntlet", "arena:fallen_handshield_gauntlet"),
                        true, false);
        if (wrongFamily.flatDamage() != 3.0D || !wrongFamily.fireDurations().equals(List.of(2))) {
            throw new AssertionError("Handshield bonuses must remain restricted to their source attacker families");
        }
        AttackerFamilyRetaliationCalculator.Outcome nonFamily =
                AttackerFamilyRetaliationCalculator.calculate(Set.of("arena:sighthood_body"), false, false);
        if (nonFamily.flatDamage() != 0.0D || !nonFamily.fireDurations().isEmpty()) {
            throw new AssertionError("Sighthood must not trigger for non-player, non-undead attackers");
        }
        RandomShieldRetaliationCalculator.Outcome blessedShield =
                RandomShieldRetaliationCalculator.calculate(
                        Set.of("arena:archaic_blessed_shield_archaiccharm"),
                        true, false, 15, 0, 0, 0);
        RandomShieldRetaliationCalculator.Outcome blessedShieldMiss =
                RandomShieldRetaliationCalculator.calculate(
                        Set.of("arena:archaic_blessed_shield_archaiccharm"),
                        true, false, 16, 0, 0, 0);
        RandomShieldRetaliationCalculator.Outcome blessedShieldNoOffhand =
                RandomShieldRetaliationCalculator.calculate(
                        Set.of("arena:archaic_blessed_shield_archaiccharm"),
                        false, false, 1, 0, 0, 0);
        if (blessedShield.flatDamage() != 10.0D || blessedShieldMiss.flatDamage() != 0.0D
                || blessedShieldNoOffhand.flatDamage() != 0.0D) {
            throw new AssertionError("Blessed Shield must use a 15% roll and require an offhand shield");
        }
        RandomShieldRetaliationCalculator.Outcome hemlockShield =
                RandomShieldRetaliationCalculator.calculate(
                        Set.of("arena:archaic_hemlock_shield_archaiccharm"),
                        true, false, 0, 15, 0, 0);
        if (hemlockShield.flatDamage() != 12.0D) {
            throw new AssertionError("Hemlock Shield must add 12 flat damage on a successful 15% roll");
        }
        RandomShieldRetaliationCalculator.Outcome bedrockAmulet =
                RandomShieldRetaliationCalculator.calculate(
                        Set.of("g:bedrock_amulet_amulet"),
                        false, false, 0, 0, 20, 0);
        RandomShieldRetaliationCalculator.Outcome bedrockAmuletMiss =
                RandomShieldRetaliationCalculator.calculate(
                        Set.of("g:bedrock_amulet_amulet"),
                        false, false, 0, 0, 21, 0);
        if (Math.abs(bedrockAmulet.damageMultiplier() - 0.8D) > 1.0e-9
                || bedrockAmuletMiss.damageMultiplier() != 0.0D) {
            throw new AssertionError("Bedrock Amulet must add 0.8 multiplier on a successful 20% roll");
        }
        RandomShieldRetaliationCalculator.Outcome cursedShield =
                RandomShieldRetaliationCalculator.calculate(
                        Set.of("arena:cursed_shield_archaiccharm"),
                        true, true, 0, 0, 0, 15);
        RandomShieldRetaliationCalculator.Outcome cursedShieldMiss =
                RandomShieldRetaliationCalculator.calculate(
                        Set.of("arena:cursed_shield_archaiccharm"),
                        true, true, 0, 0, 0, 16);
        RandomShieldRetaliationCalculator.Outcome cursedShieldWrongFamily =
                RandomShieldRetaliationCalculator.calculate(
                        Set.of("arena:cursed_shield_archaiccharm"),
                        true, false, 0, 0, 0, 1);
        if (cursedShield.flatDamage() != 15.0D || cursedShield.attackerSlownessTicks() != 100
                || cursedShield.attackerSlownessAmplifier() != 1 || !cursedShield.attackerSlownessVisible()
                || cursedShieldMiss.flatDamage() != 0.0D || cursedShieldWrongFamily.flatDamage() != 0.0D) {
            throw new AssertionError("Cursed Shield must apply its player-only 15% damage/Slowness II proc");
        }
        RandomShieldRetaliationCalculator.Outcome stackedRandomProcs =
                RandomShieldRetaliationCalculator.calculate(
                        Set.of("arena:archaic_blessed_shield_archaiccharm",
                                "arena:archaic_hemlock_shield_archaiccharm",
                                "g:bedrock_amulet_amulet",
                                "arena:cursed_shield_archaiccharm"),
                        true, true, 15, 15, 20, 15);
        if (stackedRandomProcs.flatDamage() != 37.0D
                || Math.abs(stackedRandomProcs.damageMultiplier() - 0.8D) > 1.0e-9
                || stackedRandomProcs.attackerSlownessTicks() != 100) {
            throw new AssertionError("All source random shield/amulet procs must stack independently");
        }
        EvasionCalculator.Outcome fullEvasionSet = EvasionCalculator.calculate(
                Set.of("arena:black_belt_body", "arena:deformed_cross_talisman",
                        "twm:strong_ender_ring_witherring", "twm:strong_ender_ring_witherringdown",
                        "arena:rune_of_clarity_rune", "arena:rune_of_clarity_runedown"),
                List.of(), 20.0D, EvasionCalculator.DamageCause.OTHER, 53);
        EvasionCalculator.Outcome fullEvasionSetMiss = EvasionCalculator.calculate(
                Set.of("arena:black_belt_body", "arena:deformed_cross_talisman",
                        "twm:strong_ender_ring_witherring", "twm:strong_ender_ring_witherringdown",
                        "arena:rune_of_clarity_rune", "arena:rune_of_clarity_runedown"),
                List.of(), 20.0D, EvasionCalculator.DamageCause.OTHER, 54);
        if (EvasionCalculator.evasionChancePercent(
                    Set.of("arena:black_belt_body", "arena:deformed_cross_talisman",
                            "twm:strong_ender_ring_witherring", "twm:strong_ender_ring_witherringdown",
                            "arena:rune_of_clarity_rune", "arena:rune_of_clarity_runedown"),
                    List.of()) != 53
                || fullEvasionSet.evasionChancePercent() != 53
                || !fullEvasionSet.randomTeleport()
                || !fullEvasionSet.refundIncomingDamage()
                || fullEvasionSet.normalTeleportCount() != 1
                || fullEvasionSetMiss.randomTeleport()) {
            throw new AssertionError("Six source evasion accessories must stack to 53% with exact roll boundaries");
        }
        EvasionCalculator.Outcome fallenMarbleBoundary = EvasionCalculator.calculate(
                Set.of("arena:black_belt_body"),
                List.of("arena:fallen_marble_helmet", "arena:fallen_marble_chestplate"),
                20.0D, EvasionCalculator.DamageCause.OTHER, 4);
        EvasionCalculator.Outcome fallenMarbleMiss = EvasionCalculator.calculate(
                Set.of("arena:black_belt_body"),
                List.of("arena:fallen_marble_helmet", "arena:fallen_marble_chestplate"),
                20.0D, EvasionCalculator.DamageCause.OTHER, 5);
        if (fallenMarbleBoundary.evasionChancePercent() != 4
                || !fallenMarbleBoundary.randomTeleport() || fallenMarbleMiss.randomTeleport()) {
            throw new AssertionError("Each Fallen Marble armor piece must subtract three evasion points");
        }
        EvasionCalculator.Outcome negativeEvasionChance = EvasionCalculator.calculate(
                Set.of(), List.of("arena:fallen_marble_helmet", "arena:fallen_marble_chestplate"),
                20.0D, EvasionCalculator.DamageCause.OTHER, 1);
        if (negativeEvasionChance.evasionChancePercent() != -6 || negativeEvasionChance.randomTeleport()) {
            throw new AssertionError("Negative evasion chance must not trigger a random teleport");
        }
        if (EvasionCalculator.mapDamageCause("inFire", false) != EvasionCalculator.DamageCause.FIRE
                || EvasionCalculator.mapDamageCause("onFire", false) != EvasionCalculator.DamageCause.FIRE_TICK
                || EvasionCalculator.mapDamageCause("lava", false) != EvasionCalculator.DamageCause.LAVA
                || EvasionCalculator.mapDamageCause("fall", false) != EvasionCalculator.DamageCause.FALL
                || EvasionCalculator.mapDamageCause("generic", true) != EvasionCalculator.DamageCause.PROJECTILE
                || EvasionCalculator.mapDamageCause("generic", false) != EvasionCalculator.DamageCause.OTHER) {
            throw new AssertionError("Minecraft damage-source mapping to Bedrock evasion causes changed");
        }
        EvasionCalculator.Outcome chorusProjectile = EvasionCalculator.calculate(
                Set.of("arena:chorus_totem_talisman"), List.of(), 40.0D,
                EvasionCalculator.DamageCause.PROJECTILE, 100);
        EvasionCalculator.Outcome chorusFire = EvasionCalculator.calculate(
                Set.of("arena:chorus_totem_talisman"), List.of(), 40.0D,
                EvasionCalculator.DamageCause.FIRE, 100);
        EvasionCalculator.Outcome chorusFall = EvasionCalculator.calculate(
                Set.of("arena:chorus_totem_talisman"), List.of(), 40.0D,
                EvasionCalculator.DamageCause.FALL, 100);
        if (!chorusProjectile.itemTeleport() || chorusFire.itemTeleport() || chorusFall.itemTeleport()) {
            throw new AssertionError("Chorus Totem evasion must exclude fire, lava, fireTick and fall causes");
        }
        EvasionCalculator.Outcome enderRingBoundary = EvasionCalculator.calculate(
                Set.of("eu:ender_ring_ring"), List.of(), 15.0D,
                EvasionCalculator.DamageCause.FALL, 100);
        EvasionCalculator.Outcome enderRingOver = EvasionCalculator.calculate(
                Set.of("eu:ender_ring_ring"), List.of(), 15.01D,
                EvasionCalculator.DamageCause.FALL, 100);
        if (!enderRingBoundary.enderRingTeleport() || enderRingOver.enderRingTeleport()) {
            throw new AssertionError("Ender Ring must evade damage of 15 or less and no more");
        }
        EvasionCalculator.Outcome stackedEvasion = EvasionCalculator.calculate(
                Set.of("arena:black_belt_body", "arena:chorus_totem_talisman", "eu:ender_ring_ring"),
                List.of(), 15.0D, EvasionCalculator.DamageCause.OTHER, 1);
        if (stackedEvasion.normalTeleportCount() != 3 || !stackedEvasion.refundIncomingDamage()) {
            throw new AssertionError("Percentage, accessory and Ender Ring evasion triggers must stack independently");
        }
        EvasionCalculator.Outcome etherealFire = EvasionCalculator.calculate(
                Set.of("arena:ethereal_sight_mask_face"), List.of(), 20.0D,
                EvasionCalculator.DamageCause.LAVA, 100);
        EvasionCalculator.Outcome fearedFire = EvasionCalculator.calculate(
                Set.of("arena:feared_end_hat_face"), List.of(), 20.0D,
                EvasionCalculator.DamageCause.FIRE_TICK, 100);
        EvasionCalculator.Outcome etherealProjectile = EvasionCalculator.calculate(
                Set.of("arena:ethereal_sight_mask_face"), List.of(), 20.0D,
                EvasionCalculator.DamageCause.PROJECTILE, 100);
        EvasionCalculator.Outcome fearedProjectile = EvasionCalculator.calculate(
                Set.of("arena:feared_end_hat_face"), List.of(), 20.0D,
                EvasionCalculator.DamageCause.PROJECTILE, 100);
        if (!etherealFire.evasiveFire() || !fearedFire.evasiveFire()
                || !etherealProjectile.itemTeleport() || !etherealProjectile.refundIncomingDamage()
                || !fearedProjectile.itemTeleport() || fearedProjectile.refundIncomingDamage()) {
            throw new AssertionError("Ethereal Sight and Feared End fire escape/projectile protection diverged from source");
        }
        EvasionCalculator.Outcome witherMaskAtBoundary = EvasionCalculator.calculate(
                Set.of("arena:wither_mask_face"), List.of(), 30.0D,
                EvasionCalculator.DamageCause.PROJECTILE, 100, 10.0D);
        EvasionCalculator.Outcome witherMaskAboveBoundary = EvasionCalculator.calculate(
                Set.of("arena:wither_mask_face"), List.of(), 30.0D,
                EvasionCalculator.DamageCause.PROJECTILE, 100, 10.01D);
        EvasionCalculator.Outcome witherMaskWrongCause = EvasionCalculator.calculate(
                Set.of("arena:wither_mask_face"), List.of(), 30.0D,
                EvasionCalculator.DamageCause.OTHER, 100, 1.0D);
        if (!witherMaskAtBoundary.witherMaskProjectileRefund()
                || !witherMaskAtBoundary.refundIncomingDamage()
                || witherMaskAboveBoundary.witherMaskProjectileRefund()
                || witherMaskWrongCause.witherMaskProjectileRefund()) {
            throw new AssertionError("Wither Mask must refund projectile damage only at or below ten current health");
        }
        List<EvasionTeleportCalculator.Candidate> evasionCandidates =
                EvasionTeleportCalculator.evasionCandidates(
                        0.2D, 64.9D, -0.2D,
                        List.of(new EvasionTeleportCalculator.Offset(0.0D, 0.0D),
                                new EvasionTeleportCalculator.Offset(-5.9D, 5.9D)));
        if (evasionCandidates.size() != 2
                || evasionCandidates.get(0).blockX() != 0
                || evasionCandidates.get(0).blockY() != 64
                || evasionCandidates.get(0).blockZ() != -1
                || evasionCandidates.get(0).destinationX() != 0.5D
                || evasionCandidates.get(1).blockX() != -6
                || evasionCandidates.get(1).blockZ() != 5) {
            throw new AssertionError("Evasion candidates must preserve Bedrock floor/center/attempt-order projection");
        }
        EvasionTeleportCalculator.Candidate firstEvasionAttempt =
                EvasionTeleportCalculator.evasionCandidate(
                        0.2D, 64.9D, -0.2D, new EvasionTeleportCalculator.Offset(0.0D, 0.0D));
        if (firstEvasionAttempt == null || firstEvasionAttempt.blockX() != 0
                || firstEvasionAttempt.blockY() != 64 || firstEvasionAttempt.blockZ() != -1
                || EvasionTeleportCalculator.evasionCandidate(0, 64, 0, null) != null) {
            throw new AssertionError("Single-sample evasion projection must support lazy source-ordered attempts");
        }
        List<EvasionTeleportCalculator.Candidate> fireCandidates =
                EvasionTeleportCalculator.fireEscapeCandidates(
                        0.2D, 64.9D, -0.2D,
                        List.of(new EvasionTeleportCalculator.Offset(19.9D, 0.0D),
                                new EvasionTeleportCalculator.Offset(0.1D, 0.1D)));
        if (fireCandidates.size() != 16
                || fireCandidates.get(0).blockY() != 65
                || fireCandidates.get(0).blockX() != 0
                || fireCandidates.get(0).blockZ() != -1
                || fireCandidates.get(0).distanceSquared()
                        > fireCandidates.get(fireCandidates.size() - 1).distanceSquared()) {
            throw new AssertionError("Evasive-fire candidate search must scan eight Y levels and sort by source distance");
        }
        if (!EvasionTeleportCalculator.evasionCandidates(0, 64, 0, List.of()).isEmpty()
                || !EvasionTeleportCalculator.evasionCandidates(0, 64, 0,
                        List.of(new EvasionTeleportCalculator.Offset(0, 0),
                                new EvasionTeleportCalculator.Offset(0, 0),
                                new EvasionTeleportCalculator.Offset(0, 0),
                                new EvasionTeleportCalculator.Offset(0, 0),
                                new EvasionTeleportCalculator.Offset(0, 0),
                                new EvasionTeleportCalculator.Offset(0, 0),
                                new EvasionTeleportCalculator.Offset(0, 0),
                                new EvasionTeleportCalculator.Offset(0, 0),
                                new EvasionTeleportCalculator.Offset(0, 0))).isEmpty()) {
            throw new AssertionError("Evasion search must remain bounded to the source eight attempts");
        }
        RetaliationCalculator.DamageOutcome weaponOutcome = RetaliationCalculator.calculate(
                10.0, Set.of(),
                AccessoryEffectService.resolveSourceIdentifier(generated, "archaism_trinkets:hemlock_gauntlets"),
                AccessoryEffectService.resolveSourceIdentifier(generated, "archaism_trinkets:ornament_boots"),
                true, true);
        if (weaponOutcome.totalDamage() != 7.0 || weaponOutcome.flatDamage() != 7.0) {
            throw new AssertionError("Source weapon/boot retaliation values changed: " + weaponOutcome);
        }
        SacredSkullCalculator.OffensiveOutcome skullCritical =
                SacredSkullCalculator.offensive(true, 20);
        SacredSkullCalculator.OffensiveOutcome skullCriticalMiss =
                SacredSkullCalculator.offensive(true, 21);
        SacredSkullCalculator.OffensiveOutcome noSkullCharge =
                SacredSkullCalculator.offensive(false, 1);
        if (skullCritical.criticalMultiplierBonus() != 1.0D || !skullCritical.consumeStoredCharge()
                || skullCriticalMiss.criticalMultiplierBonus() != 0.0D || skullCriticalMiss.consumeStoredCharge()
                || noSkullCharge.criticalMultiplierBonus() != 0.0D || noSkullCharge.consumeStoredCharge()) {
            throw new AssertionError("Sacred Skull offensive 20% roll/charge-consumption semantics changed");
        }
        if (!SacredSkullCalculator.defensive(true, true, 30)
                || SacredSkullCalculator.defensive(true, true, 31)
                || SacredSkullCalculator.defensive(true, false, 1)
                || SacredSkullCalculator.defensive(false, true, 1)) {
            throw new AssertionError("Sacred Skull defensive 30% direct-attacker semantics changed");
        }

        Set<String> movementOwners = Set.of(
                "arena:fallen_feather_talisman",
                "arena:fallen_angel_mask_face",
                "arena:archaic_marble_wings_archaiccharm",
                "arena:terraspark_boots_feet",
                "twm:strong_celestial_ring_witherringdown"
        );
        List<ExtraJumpCalculator.AbilityUse> movementSequence =
                ExtraJumpCalculator.buildSequence(movementOwners);
        if (ExtraJumpCalculator.configuredOwnerCount() != 25
                || ExtraJumpCalculator.totalUses(movementOwners) != 12
                || movementSequence.size() != 12
                || !movementSequence.get(0).ownerKey().equals("arena:fallen_feather_talisman")
                || movementSequence.get(1).ownerKey().equals("arena:fallen_angel_mask_face") == false
                || movementSequence.get(4).ownerKey().equals("arena:archaic_marble_wings_archaiccharm") == false
                || movementSequence.get(7).ownerKey().equals("arena:terraspark_boots_feet") == false) {
            throw new AssertionError("Bedrock movement owner order or stacked use counts changed");
        }
        ExtraJumpCalculator.Attempt firstDash = ExtraJumpCalculator.resolve(
                movementOwners, 0, true, false, 0.6D, 0.8D);
        ExtraJumpCalculator.Attempt secondDash = ExtraJumpCalculator.resolve(
                movementOwners, 1, true, false, 0.0D, 1.0D);
        if (!firstDash.allowed() || firstDash.use().type() != ExtraJumpCalculator.AbilityType.DASH
                || Math.abs(firstDash.horizontalKnockback() - 4.3D) > 1.0e-9
                || Math.abs(firstDash.verticalKnockback() - 0.35D) > 1.0e-9
                || firstDash.nextUsedCount() != 1
                || !secondDash.allowed()
                || !secondDash.use().ownerKey().equals("arena:fallen_angel_mask_face")
                || secondDash.nextUsedCount() != 2) {
            throw new AssertionError("Bedrock dash/jump-list movement force or order changed");
        }
        List<ExtraJumpCalculator.AbilityUse> dashOnlySequence =
                ExtraJumpCalculator.buildSequence(movementOwners, ExtraJumpCalculator.AbilityType.DASH);
        List<ExtraJumpCalculator.AbilityUse> jumpOnlySequence =
                ExtraJumpCalculator.buildSequence(movementOwners, ExtraJumpCalculator.AbilityType.JUMP);
        ExtraJumpCalculator.Attempt keyDash = ExtraJumpCalculator.resolveDash(
                movementOwners, 0, true, false, 0.6D, 0.8D);
        ExtraJumpCalculator.Attempt keyDashSecond = ExtraJumpCalculator.resolveDash(
                movementOwners, 1, true, false, 0.0D, 1.0D);
        ExtraJumpCalculator.Attempt ordinaryExtraJump = ExtraJumpCalculator.resolveExtraJump(
                movementOwners, 0, true, false, 0.0D, 1.0D);
        if (dashOnlySequence.size() != 7 || jumpOnlySequence.size() != 5
                || dashOnlySequence.stream().anyMatch(use -> use.type() != ExtraJumpCalculator.AbilityType.DASH)
                || jumpOnlySequence.stream().anyMatch(use -> use.type() != ExtraJumpCalculator.AbilityType.JUMP)
                || !keyDash.allowed() || !keyDash.use().ownerKey().equals("arena:fallen_feather_talisman")
                || !keyDashSecond.allowed() || !keyDashSecond.use().ownerKey().equals("arena:fallen_angel_mask_face")
                || !ordinaryExtraJump.allowed()
                || !ordinaryExtraJump.use().ownerKey().equals("arena:archaic_marble_wings_archaiccharm")) {
            throw new AssertionError("Dash key and ordinary jump must consume separate ability sequences");
        }
        ExtraJumpCalculator.Attempt cursedMovement = ExtraJumpCalculator.resolve(
                movementOwners, 0, true, true, 1.0D, 0.0D);
        ExtraJumpCalculator.Attempt groundedMovement = ExtraJumpCalculator.resolve(
                movementOwners, 0, false, false, 1.0D, 0.0D);
        ExtraJumpCalculator.Attempt exhaustedMovement = ExtraJumpCalculator.resolve(
                movementOwners, movementSequence.size(), true, false, 1.0D, 0.0D);
        if (cursedMovement.denial() != ExtraJumpCalculator.Denial.CURSED
                || groundedMovement.denial() != ExtraJumpCalculator.Denial.NOT_FALLING
                || exhaustedMovement.denial() != ExtraJumpCalculator.Denial.NO_USES_REMAINING
                || ExtraJumpCalculator.resetIfGrounded(7, false) != 7
                || ExtraJumpCalculator.resetIfGrounded(7, true) != 0) {
            throw new AssertionError("Bedrock movement cursed/falling/exhaustion/ground-reset gates changed");
        }
        Set<String> allMovementOwners = Set.of(
                "arena:fallen_feather_talisman", "arena:fallen_angel_mask_face", "arena:fox_mask_face",
                "arena:archaic_marble_wings_archaiccharm", "arena:fallen_wings_archaiccharm",
                "arena:archaic_hemlock_wings_archaiccharm", "arena:cat_mask_face", "arena:angelic_mask_face",
                "arena:alylicia_doll_doll", "arena:sweet_dreams_pendant_necklace",
                "arena:nights_devouring_mask_face", "eu:little_cloud_talisman", "ip:camel_pet_amulet",
                "arena:terraspark_boots_feet", "arena:lightning_boots_feet", "arena:frostspark_boots_feet",
                "arena:hermes_boots_t_feet", "arena:spectre_boots_feet", "arena:fairy_boots_feet",
                "arena:rocket_boots_feet", "mnra_cata:astro_jelly_in_a_bottle_amulet",
                "arena:cloud_in_a_bottle_talisman", "twm:cloud_steps_boots_feet",
                "twm:strong_celestial_ring_witherring", "twm:strong_celestial_ring_witherringdown"
        );
        if (ExtraJumpCalculator.buildSequence(allMovementOwners).size() != 40) {
            throw new AssertionError("All 25 Bedrock movement configs must provide 40 ordered uses");
        }

        DashImpulseCalculator.Result momentumDash = DashImpulseCalculator.resolve(
                Set.of("arena:fallen_feather_talisman"), 0, true, false,
                0.0D, 2.0D);
        DashImpulseCalculator.Result stationaryDash = DashImpulseCalculator.resolve(
                Set.of("arena:fallen_feather_talisman"), 0, true, false,
                0.0D, 0.0D);
        DashImpulseCalculator.Result directionlessDash = DashImpulseCalculator.resolve(
                Set.of("arena:fallen_feather_talisman"), 0, true, false,
                0.0D, 0.0D);
        if (!momentumDash.allowed() || Math.abs(momentumDash.impulseZ() - 8.6D) > 1.0e-9
                || Math.abs(momentumDash.impulseX()) > 1.0e-9
                || !stationaryDash.allowed() || Math.abs(stationaryDash.impulseZ()) > 1.0e-9
                || Math.abs(stationaryDash.impulseY() - 0.35D) > 1.0e-9
                || !directionlessDash.allowed() || directionlessDash.nextUsedCount() != 1) {
            throw new AssertionError("Dash impulse must scale existing momentum and preserve vertical impulse when horizontal speed is zero");
        }
        ExtraJumpImpulseCalculator.Result extraJump = ExtraJumpImpulseCalculator.resolve(
                movementOwners, 0, true, false, 0.5D, -0.25D);
        ExtraJumpImpulseCalculator.Result extraJumpExhausted = ExtraJumpImpulseCalculator.resolve(
                movementOwners, 5, true, false, 0.5D, -0.25D);
        if (!extraJump.allowed()
                || !"arena:archaic_marble_wings_archaiccharm".equals(extraJump.ownerKey())
                || Math.abs(extraJump.impulseX() - (0.5D * Math.sqrt(2.0D))) > 1.0e-9
                || Math.abs(extraJump.impulseY() - 1.25D) > 1.0e-9
                || Math.abs(extraJump.impulseZ() - (-0.25D * Math.sqrt(2.0D))) > 1.0e-9
                || extraJump.nextUsedCount() != 1
                || extraJumpExhausted.allowed()
                || extraJumpExhausted.denial() != ExtraJumpCalculator.Denial.NO_USES_REMAINING) {
            throw new AssertionError("Extra-jump impulse must use its own ordered charges and source force scaling");
        }

        ConsciousStarCalculator.Result consciousStar = ConsciousStarCalculator.resolve(
                Set.of("arena:conscious_star_archaiccharm"), true, true, 10, 100, 0);
        ConsciousStarCalculator.Result consciousStarInsufficientXp = ConsciousStarCalculator.resolve(
                Set.of("arena:conscious_star_archaiccharm"), true, true, 9, 100, 0);
        ConsciousStarCalculator.Result consciousStarCooldown = ConsciousStarCalculator.resolve(
                Set.of("arena:conscious_star_archaiccharm"), true, true, 30, 100, 101);
        ConsciousStarCalculator.Result consciousStarNotEquipped = ConsciousStarCalculator.resolve(
                Set.of(), true, true, 30, 100, 0);
        if (!consciousStar.allowed()
                || consciousStar.experienceLevelCost() != 10
                || consciousStar.cooldownTicks() != 400
                || consciousStar.cooldownUntilTick() != 500
                || consciousStarInsufficientXp.denial() != ConsciousStarCalculator.Denial.INSUFFICIENT_EXPERIENCE
                || consciousStarCooldown.denial() != ConsciousStarCalculator.Denial.COOLDOWN
                || consciousStarNotEquipped.denial() != ConsciousStarCalculator.Denial.NOT_EQUIPPED
                || ConsciousStarCalculator.resolve(Set.of("arena:conscious_star_archaiccharm"), false, true, 10, 0, 0).denial()
                        != ConsciousStarCalculator.Denial.NOT_SNEAKING
                || ConsciousStarCalculator.resolve(Set.of("arena:conscious_star_archaiccharm"), true, false, 10, 0, 0).denial()
                        != ConsciousStarCalculator.Denial.EMPTY_MAIN_HAND) {
            throw new AssertionError("Conscious Star active-use conditions, XP cost, or cooldown changed");
        }

        Set<String> staffTags = new HashSet<>();
        TaggedSourceDynamicPropertyStore staffState = new TaggedSourceDynamicPropertyStore(
                () -> Set.copyOf(staffTags), staffTags::add, staffTags::remove);
        Set<String> witchMaskOwners = Set.of("arena:witch_mask_face");
        if (StaffAbilityCalculator.availableModes(Set.of()).size() != 0
                || StaffAbilityCalculator.availableModes(witchMaskOwners).size() != 7
                || !StaffAbilityCalculator.isStaffItem("arena:hemlock_staff")
                || StaffAbilityCalculator.isStaffItem("arena:marble_spear")) {
            throw new AssertionError("Witch Mask staff modes must require the mask and only activate from the four registered staff items");
        }
        StaffAbilityCalculator.UseResult firstModeCycle = StaffAbilityCalculator.resolveUse(
                witchMaskOwners, "arena:witch_staff", "arena:witch_staff", true, 100L, staffState);
        StaffAbilityCalculator.UseResult secondModeCycle = StaffAbilityCalculator.resolveUse(
                witchMaskOwners, "arena:witch_staff", "arena:witch_staff", true, 101L, staffState);
        if (firstModeCycle.action() != StaffAbilityCalculator.UseAction.MODE_CHANGED
                || firstModeCycle.selectedIndex() != 1
                || !firstModeCycle.mode().abilityId().equals("regen_aura")
                || secondModeCycle.selectedIndex() != 2
                || staffState.getInt(StaffAbilityCalculator.MODE_PROPERTY, -1) != 2) {
            throw new AssertionError("Staff sneak-use must cycle through the currently available Witch Mask modes");
        }
        StaffAbilityCalculator.UseResult regenActivation = StaffAbilityCalculator.resolveUse(
                witchMaskOwners, "arena:witch_staff", "arena:witch_staff", false, 120L, staffState);
        StaffAbilityCalculator.UseResult regenCooldown = StaffAbilityCalculator.resolveUse(
                witchMaskOwners, "arena:witch_staff", "arena:witch_staff", false, 121L, staffState);
        if (regenActivation.action() != StaffAbilityCalculator.UseAction.ACTIVATED
                || !regenActivation.mode().abilityId().equals("slowness_aura")
                || regenActivation.cooldownUntilTick() != 1020L
                || regenCooldown.action() != StaffAbilityCalculator.UseAction.ON_COOLDOWN
                || regenCooldown.remainingCooldownTicks() != 899L) {
            throw new AssertionError("Witch Mask mode cooldowns must be independent, source-sized and persisted per ability");
        }
        Set<String> spellBonusOwners = Set.of(
                "arena:spell_duration_engine_amulet",
                "arena:sorcerer_emblem_amulet",
                "arena:avenger_emblem_amulet",
                "arena:spell_strength_engine_amulet",
                "arena:infused_earring_earring",
                "arena:infused_earring_earringdown"
        );
        StaffAbilityCalculator.Mode regenMode = StaffAbilityCalculator.availableModes(witchMaskOwners).get(1);
        StaffAbilityCalculator.EffectParameters regenParameters =
                StaffAbilityCalculator.calculateEffectParameters(regenMode, spellBonusOwners);
        if (!regenParameters.effectId().equals("minecraft:regeneration")
                || regenParameters.durationTicks() != 360
                || regenParameters.amplifier() != 9
                || Math.abs(StaffAbilityCalculator.calculateDashStrength(spellBonusOwners) - 4.6D) > 1.0e-9) {
            throw new AssertionError("Staff spell duration/strength bonus stacking changed");
        }
        Set<String> cooldownBonusOwners = Set.of(
                "arena:charm_of_myths_ring", "arena:arcane_flower_talisman",
                "arena:spell_engine_amulet", "arena:rotten_brain_amulet",
                "arena:mind_electric_amulet", "arena:spirit_ring_ring",
                "arena:overflowing_core_charm"
        );
        if (StaffAbilityCalculator.calculateCooldownTicks(900, cooldownBonusOwners, "arena:hemlock_staff") != 225) {
            throw new AssertionError("Staff cooldown modifiers must stack additively, including Hemlock Staff's reduction");
        }
        Set<String> evokerMaskOwners = Set.of(StaffAbilityCalculator.EVOKER_MASK_OWNER);
        List<StaffAbilityCalculator.Mode> evokerModes = StaffAbilityCalculator.availableModes(evokerMaskOwners);
        if (evokerModes.size() != 5
                || evokerModes.get(0).sourceModeId() != 8
                || evokerModes.get(0).baseCooldownTicks() != StaffSummonCalculator.VEX_BASE_COOLDOWN_TICKS
                || evokerModes.get(0).delayTicks() != StaffSummonCalculator.VEX_CAST_DELAY_TICKS
                || !evokerModes.get(0).abilityId().equals("summon_vexes")
                || evokerModes.get(1).sourceModeId() != 9
                || evokerModes.get(1).baseCooldownTicks() != 300
                || evokerModes.get(1).delayTicks() != 15
                || !evokerModes.get(1).abilityId().equals("fang_aura")
                || evokerModes.get(2).sourceModeId() != 10
                || evokerModes.get(2).baseCooldownTicks() != 340
                || evokerModes.get(2).delayTicks() != 15
                || !evokerModes.get(2).abilityId().equals("fang_line")
                || evokerModes.get(3).sourceModeId() != 11
                || evokerModes.get(3).baseCooldownTicks() != 400
                || evokerModes.get(3).delayTicks() != 16
                || !evokerModes.get(3).abilityId().equals("wind_knockback")
                || evokerModes.get(4).sourceModeId() != 12
                || evokerModes.get(4).baseCooldownTicks() != 400
                || evokerModes.get(4).delayTicks() != 10
                || !evokerModes.get(4).abilityId().equals("fireball")
                || StaffAbilityCalculator.modeBySourceId(8) == null
                || StaffAbilityCalculator.modeBySourceId(9) == null
                || StaffAbilityCalculator.modeBySourceId(10) == null
                || StaffAbilityCalculator.modeBySourceId(11) == null
                || StaffAbilityCalculator.modeBySourceId(12) == null
                || StaffAbilityCalculator.calculateWindKnockbackStrength(1.0D) != 4.0D
                || StaffAbilityCalculator.calculateWindKnockbackStrength(4.0D) != 1.0D
                || StaffAbilityCalculator.calculateWindKnockbackStrength(9.0D) != 1.0D) {
            throw new AssertionError("Evoker Mask mode gating, source IDs, cooldowns, or timings changed");
        }
        staffState.setInt(StaffAbilityCalculator.MODE_PROPERTY, 1);
        StaffAbilityCalculator.UseResult windCast = StaffAbilityCalculator.resolveUse(
                evokerMaskOwners, "arena:marble_staff", "arena:marble_staff", false, 2000L, staffState);
        if (windCast.action() != StaffAbilityCalculator.UseAction.ACTIVATED
                || windCast.mode().sourceModeId() != 9
                || windCast.cooldownUntilTick() != 2300L) {
            throw new AssertionError("Evoker Mask selected-mode activation or Circle of Fangs cooldown changed");
        }
        staffState.setInt(StaffAbilityCalculator.MODE_PROPERTY, 4);
        StaffAbilityCalculator.UseResult fireballCast = StaffAbilityCalculator.resolveUse(
                evokerMaskOwners, "arena:marble_staff", "arena:marble_staff", false, 2001L, staffState);
        if (fireballCast.action() != StaffAbilityCalculator.UseAction.ACTIVATED
                || fireballCast.mode().sourceModeId() != 12
                || !fireballCast.mode().abilityId().equals("fireball")
                || fireballCast.cooldownUntilTick() != 2401L) {
            throw new AssertionError("Evoker Fireball selection, 10-tick delay, or 400-tick cooldown changed");
        }

        Set<String> teleportBookOwners = Set.of(StaffAbilityCalculator.SPELL_TELEPORT_OWNER);
        List<StaffAbilityCalculator.Mode> teleportBookModes =
                StaffAbilityCalculator.availableModes(teleportBookOwners);
        if (StaffAbilityCalculator.availableModes(Set.of()).size() != 0
                || teleportBookModes.size() != 1
                || teleportBookModes.get(0).sourceModeId() != 13
                || !teleportBookModes.get(0).abilityId().equals("teleport")
                || teleportBookModes.get(0).baseCooldownTicks() != 300
                || teleportBookModes.get(0).delayTicks() != 10
                || StaffAbilityCalculator.modeBySourceId(13) == null) {
            throw new AssertionError("Forward Teleport must be gated by its Spell Teleport Book and retain source mode timing");
        }
        staffState.setInt(StaffAbilityCalculator.MODE_PROPERTY, 0);
        StaffAbilityCalculator.UseResult teleportActivation = StaffAbilityCalculator.resolveUse(
                teleportBookOwners, "arena:marble_staff", "arena:marble_staff", false, 2002L, staffState);
        if (teleportActivation.action() != StaffAbilityCalculator.UseAction.ACTIVATED
                || teleportActivation.mode().sourceModeId() != 13
                || teleportActivation.cooldownUntilTick() != 2302L) {
            throw new AssertionError("Forward Teleport selection or source cooldown changed");
        }

        List<StaffTeleportCalculator.Candidate> teleportCandidates =
                StaffTeleportCalculator.forwardCandidates(1.2D, 64.8D, 2.1D, 0.6D, 0.0D);
        if (teleportCandidates.size() != 25
                || teleportCandidates.get(0).distance() != 25
                || teleportCandidates.get(0).blockX() != 16
                || teleportCandidates.get(0).blockY() != 64
                || teleportCandidates.get(0).blockZ() != 2
                || teleportCandidates.get(0).destinationX() != 16.5D
                || teleportCandidates.get(24).distance() != 1
                || teleportCandidates.get(24).blockX() != 1) {
            throw new AssertionError("Forward Teleport must scan from 25 blocks to 1 and center the source block position");
        }
        List<StaffTeleportCalculator.Candidate> steppedTeleportCandidates =
                StaffTeleportCalculator.forwardCandidates(0.0D, 70.0D, 0.0D, 1.0D, 0.0D, 25, 2);
        if (steppedTeleportCandidates.size() != 12
                || steppedTeleportCandidates.get(0).distance() != 25
                || steppedTeleportCandidates.get(11).distance() != 3
                || !StaffTeleportCalculator.forwardCandidates(0.0D, 64.0D, 0.0D,
                        Double.NaN, 0.0D).isEmpty()
                || !StaffTeleportCalculator.forwardCandidates(0.0D, 64.0D, 0.0D,
                        1.0D, 0.0D, 0, 1).isEmpty()) {
            throw new AssertionError("Forward Teleport candidate stepping and invalid-input handling changed");
        }
        Set<String> deathBookOwners = Set.of(StaffAbilityCalculator.SPELL_DEAD_TELEPORT_OWNER);
        List<StaffAbilityCalculator.Mode> deathBookModes = StaffAbilityCalculator.availableModes(deathBookOwners);
        if (deathBookModes.size() != 2
                || deathBookModes.get(0).sourceModeId() != 14
                || !deathBookModes.get(0).abilityId().equals("dead_teleport")
                || deathBookModes.get(0).baseCooldownTicks() != 1200
                || deathBookModes.get(0).delayTicks() != 16
                || deathBookModes.get(1).sourceModeId() != 15
                || !deathBookModes.get(1).abilityId().equals("spawn_teleport")
                || deathBookModes.get(1).baseCooldownTicks() != 1200
                || deathBookModes.get(1).delayTicks() != 16
                || StaffAbilityCalculator.modeBySourceId(14) == null
                || StaffAbilityCalculator.modeBySourceId(15) == null) {
            throw new AssertionError("Last Death/Spawn Teleport gates, source IDs, cooldowns or delays changed");
        }

        Set<String> lifestealBookOwners = Set.of(StaffAbilityCalculator.SPELL_LIFESTEAL_OWNER);
        List<StaffAbilityCalculator.Mode> lifestealModes = StaffAbilityCalculator.availableModes(lifestealBookOwners);
        Set<String> evocationBookOwners = Set.of(StaffAbilityCalculator.SPELL_EVOCATION_OWNER);
        List<StaffAbilityCalculator.Mode> evocationModes = StaffAbilityCalculator.availableModes(evocationBookOwners);
        if (lifestealModes.size() != 1
                || lifestealModes.get(0).sourceModeId() != 16
                || !lifestealModes.get(0).abilityId().equals("lifesteal")
                || lifestealModes.get(0).baseCooldownTicks() != 1600
                || lifestealModes.get(0).delayTicks() != 16
                || evocationModes.size() != 1
                || evocationModes.get(0).sourceModeId() != 17
                || !evocationModes.get(0).abilityId().equals("evocation")
                || evocationModes.get(0).baseCooldownTicks() != 300
                || evocationModes.get(0).delayTicks() != 15
                || StaffAbilityCalculator.modeBySourceId(16) != lifestealModes.get(0)
                || StaffAbilityCalculator.modeBySourceId(17) != evocationModes.get(0)
                || !StaffAbilityCalculator.availableModes(Set.of()).isEmpty()) {
            throw new AssertionError("Lifesteal and Area Evocation gates, source IDs, cooldowns or delays changed");
        }
        if (!StaffAuraCalculator.isWithinAura(1.0D)
                || !StaffAuraCalculator.isWithinAura(49.0D)
                || StaffAuraCalculator.isWithinAura(0.999D)
                || StaffAuraCalculator.isWithinAura(49.000001D)
                || StaffAuraCalculator.isWithinAura(Double.NaN)
                || StaffAuraCalculator.LIFESTEAL_DAMAGE != 2.0F) {
            throw new AssertionError("Staff aura range or source magic-damage amount changed");
        }
        if (StaffAuraCalculator.calculateHealingAmount(16.0F, 20.0F, 3) != 3.0F
                || StaffAuraCalculator.calculateHealingAmount(19.0F, 20.0F, 3) != 1.0F
                || StaffAuraCalculator.calculateHealingAmount(20.0F, 20.0F, 3) != 0.0F
                || StaffAuraCalculator.calculateHealingAmount(10.0F, 20.0F, -1) != 0.0F
                || Math.abs(StaffAuraCalculator.fangRayStartY(64.0D) - 64.9D) > 1.0E-9D
                || !Double.isNaN(StaffAuraCalculator.fangRayStartY(Double.NaN))) {
            throw new AssertionError("Lifesteal health clamp or source Evocation Fang ray origin changed");
        }

        List<StaffAbilityCalculator.Mode> sacredAuraWithoutHelmet =
                StaffAbilityCalculator.availableModes(Set.of());
        List<StaffAbilityCalculator.Mode> sacredAuraWithHelmet =
                StaffAbilityCalculator.availableModes(Set.of(),
                        StaffAbilityCalculator.SACRED_AURA_HEAD_ITEM_SOURCE_ID);
        TaggedSourceDynamicPropertyStore sacredAuraState = new TaggedSourceDynamicPropertyStore(
                () -> Set.copyOf(staffTags), staffTags::add, staffTags::remove);
        StaffAbilityCalculator.UseResult sacredAuraActivation = StaffAbilityCalculator.resolveUse(
                Set.of(), StaffAbilityCalculator.SACRED_AURA_HEAD_ITEM_SOURCE_ID,
                "arena:witch_staff", "arena:witch_staff", false, 200L, sacredAuraState);
        if (!sacredAuraWithoutHelmet.isEmpty()
                || sacredAuraWithHelmet.size() != 1
                || sacredAuraWithHelmet.get(0).sourceModeId() != 18
                || !sacredAuraWithHelmet.get(0).abilityId().equals("instanthealth")
                || sacredAuraWithHelmet.get(0).kind() != StaffAbilityCalculator.Kind.INSTANT_HEALTH_AURA
                || sacredAuraWithHelmet.get(0).baseCooldownTicks() != 600
                || sacredAuraWithHelmet.get(0).delayTicks() != 16
                || StaffAbilityCalculator.modeBySourceId(18) != sacredAuraWithHelmet.get(0)
                || sacredAuraActivation.action() != StaffAbilityCalculator.UseAction.ACTIVATED
                || sacredAuraActivation.mode().sourceModeId() != 18
                || sacredAuraActivation.cooldownUntilTick() != 800L) {
            throw new AssertionError("Sacred Aura must require the exact native HEAD item and retain its 600-tick cooldown/16-tick cast delay");
        }

        List<StaffAbilityCalculator.Mode> lightningBoltModes =
                StaffAbilityCalculator.availableModes(Set.of(StaffAbilityCalculator.SPELL_LIGHTNING_BOLT_OWNER));
        List<StaffAbilityCalculator.Mode> lightningChainModes =
                StaffAbilityCalculator.availableModes(Set.of(StaffAbilityCalculator.SPELL_LIGHT_BOLT_OWNER));
        StaffLightningCalculator.Parameters lightningBase = StaffLightningCalculator.initial(1, 0);
        StaffLightningCalculator.Parameters lightningChainBase = StaffLightningCalculator.initial(3, 0);
        StaffLightningCalculator.Parameters lightningBoosted = StaffLightningCalculator.initial(1, 3);
        StaffLightningCalculator.Parameters lightningNext = StaffLightningCalculator.next(
                new StaffLightningCalculator.Parameters(10.0D, 15.0D, 1.0D));
        if (lightningBoltModes.size() != 1 || lightningBoltModes.get(0).sourceModeId() != 19
                || !lightningBoltModes.get(0).abilityId().equals("thunderbolt")
                || lightningBoltModes.get(0).baseCooldownTicks() != 400
                || lightningBoltModes.get(0).delayTicks() != 16
                || lightningChainModes.size() != 1 || lightningChainModes.get(0).sourceModeId() != 20
                || !lightningChainModes.get(0).abilityId().equals("thunderboltChain")
                || lightningChainModes.get(0).baseCooldownTicks() != 800
                || lightningChainModes.get(0).delayTicks() != 16
                || StaffAbilityCalculator.modeBySourceId(19) != lightningBoltModes.get(0)
                || StaffAbilityCalculator.modeBySourceId(20) != lightningChainModes.get(0)) {
            throw new AssertionError("Thunder Bolt owner gates, source IDs, cooldowns or cast delays changed");
        }
        if (lightningBase.damage() != 7.0D || lightningBase.range() != 7.0D
                || lightningChainBase.damage() != 13.0D || lightningChainBase.range() != 7.0D
                || lightningBoosted.damage() != 13.0D || lightningBoosted.range() != 8.5D
                || Math.abs(lightningNext.damage() - 8.5D) > 1.0E-9D
                || lightningNext.range() != StaffLightningCalculator.MAX_CHAIN_RANGE
                || Math.abs(lightningNext.pitch() - 0.95D) > 1.0E-9D
                || !StaffLightningCalculator.shouldContinue(1.0D)
                || StaffLightningCalculator.shouldContinue(0.999D)
                || !StaffLightningCalculator.isWithinRange(1.0D, 7.0D)
                || !StaffLightningCalculator.isWithinRange(49.0D, 7.0D)
                || StaffLightningCalculator.isWithinRange(0.999D, 7.0D)
                || StaffLightningCalculator.isWithinRange(49.00001D, 7.0D)) {
            throw new AssertionError("Thunder Bolt source damage/range/pitch progression changed");
        }

        UUID lightningCaster = UUID.randomUUID();
        UUID lightningTarget = UUID.randomUUID();
        StaffLightningChainScheduler.scheduleSegment(lightningCaster, 100L, "minecraft:overworld",
                lightningTarget, 0.0D, 0.0D, 0.0D, 3.0D, 0.0D, 0.0D,
                7.0D, 7.0D, 1.0D, List.of(lightningCaster));
        if (StaffLightningChainScheduler.pendingCount(lightningCaster) != 3
                || !StaffLightningChainScheduler.drainDue(lightningCaster, 100L, "minecraft:overworld").isEmpty()) {
            throw new AssertionError("Thunder Bolt must queue delayed trail and hit tasks");
        }
        List<StaffLightningChainScheduler.Task> lightningTrail =
                StaffLightningChainScheduler.drainDue(lightningCaster, 101L, "minecraft:overworld");
        if (lightningTrail.size() != 2
                || lightningTrail.stream().anyMatch(task -> task.type() != StaffLightningChainScheduler.TaskType.TRAIL_PARTICLE)
                || StaffLightningChainScheduler.pendingCount(lightningCaster) != 1) {
            throw new AssertionError("Thunder Bolt trail should execute before its delayed hit");
        }
        List<StaffLightningChainScheduler.Task> lightningHit =
                StaffLightningChainScheduler.drainDue(lightningCaster, 103L, "minecraft:overworld");
        if (lightningHit.size() != 1 || lightningHit.get(0).type() != StaffLightningChainScheduler.TaskType.HIT
                || !lightningHit.get(0).targetId().equals(lightningTarget)
                || !lightningHit.get(0).visited().contains(lightningCaster)
                || StaffLightningChainScheduler.pendingCount(lightningCaster) != 0) {
            throw new AssertionError("Thunder Bolt hit task must retain target and visited chain data");
        }
        StaffLightningChainScheduler.scheduleSegment(lightningCaster, 200L, "minecraft:overworld",
                lightningTarget, 0.0D, 0.0D, 0.0D, 2.0D, 0.0D, 0.0D,
                7.0D, 7.0D, 1.0D, List.of(lightningCaster));
        if (!StaffLightningChainScheduler.drainDue(lightningCaster, 201L, "minecraft:the_nether").isEmpty()
                || StaffLightningChainScheduler.pendingCount(lightningCaster) != 0) {
            throw new AssertionError("Thunder Bolt tasks must clear on dimension change");
        }

        List<StaffAbilityCalculator.Mode> supersonicModes =
                StaffAbilityCalculator.availableModes(Set.of(StaffAbilityCalculator.SPELL_SUPERSONIC_OWNER));
        StaffAbilityCalculator.Mode supersonicMode = supersonicModes.size() == 1 ? supersonicModes.get(0) : null;
        StaffAbilityCalculator.EffectParameters supersonicBase =
                StaffAbilityCalculator.calculateEffectParameters(supersonicMode, Set.of());
        StaffAbilityCalculator.EffectParameters supersonicBoosted =
                StaffAbilityCalculator.calculateEffectParameters(supersonicMode,
                        Set.of("arena:spell_duration_engine_amulet", "arena:sorcerer_emblem_amulet"));
        StaffSupersonicCalculator.Knockback supersonicNear =
                StaffSupersonicCalculator.calculateKnockback(1.0D, 0.0D, 0);
        StaffSupersonicCalculator.Knockback supersonicBoostedKnockback =
                StaffSupersonicCalculator.calculateKnockback(1.0D, 0.0D, 2);
        StaffSupersonicCalculator.Knockback supersonicZeroVector =
                StaffSupersonicCalculator.calculateKnockback(0.0D, 0.0D, 0);
        StaffSupersonicCalculator.Knockback supersonicFar =
                StaffSupersonicCalculator.calculateKnockback(10.0D, 0.0D, 0);
        if (supersonicMode == null
                || supersonicMode.sourceModeId() != 21
                || !supersonicMode.abilityId().equals("supersonic")
                || supersonicMode.kind() != StaffAbilityCalculator.Kind.SUPERSONIC
                || supersonicMode.baseCooldownTicks() != 600
                || supersonicMode.delayTicks() != 10
                || StaffAbilityCalculator.modeBySourceId(21) != supersonicMode
                || supersonicBase.durationTicks() != 60
                || supersonicBase.amplifier() != 1
                || supersonicBoosted.durationTicks() != 72
                || supersonicBoosted.amplifier() != 2
                || supersonicMode.effectId() == null
                || !supersonicMode.effectId().equals("minecraft:slowness")) {
            throw new AssertionError("Supersonic source gate, ID, delay, cooldown or spell-effect modifiers changed");
        }
        if (!StaffSupersonicCalculator.isWithinAura(1.0D)
                || !StaffSupersonicCalculator.isWithinAura(30.25D)
                || StaffSupersonicCalculator.isWithinAura(0.999D)
                || StaffSupersonicCalculator.isWithinAura(30.25001D)
                || StaffSupersonicCalculator.isWithinAura(Double.NaN)
                || StaffSupersonicCalculator.MAGIC_DAMAGE != 14.0F) {
            throw new AssertionError("Supersonic source spherical aura or magic damage changed");
        }
        if (supersonicNear.directionX() != 1.0D || supersonicNear.directionZ() != 0.0D
                || supersonicNear.strength() != 3.0D || supersonicNear.verticalStrength() != 0.45D
                || supersonicBoostedKnockback.strength() != 5.0D
                || supersonicZeroVector.directionX() != 0.0D
                || supersonicZeroVector.directionZ() != 0.0D
                || supersonicZeroVector.strength() != 3.0D
                || supersonicFar.strength() != 1.0D) {
            throw new AssertionError("Supersonic source horizontal knockback falloff changed");
        }




        List<StaffAbilityCalculator.Mode> skeletonModes =
                StaffAbilityCalculator.availableModes(Set.of(StaffAbilityCalculator.BEWITCHED_PENDANT_OWNER));
        StaffAbilityCalculator.Mode skeletonMode = skeletonModes.size() == 1 ? skeletonModes.get(0) : null;
        if (skeletonMode == null
                || skeletonMode.sourceModeId() != 7
                || !skeletonMode.abilityId().equals("summon_skeletons")
                || skeletonMode.kind() != StaffAbilityCalculator.Kind.SUMMON_SKELETONS
                || skeletonMode.baseCooldownTicks() != StaffSkeletonSummonCalculator.BASE_COOLDOWN_TICKS
                || skeletonMode.delayTicks() != StaffSkeletonSummonCalculator.CAST_DELAY_TICKS
                || StaffAbilityCalculator.modeBySourceId(7) != skeletonMode
                || StaffSkeletonSummonCalculator.BASE_COUNT != 4
                || StaffSkeletonSummonCalculator.INITIAL_SLOWNESS_TICKS != 30
                || StaffSkeletonSummonCalculator.INITIAL_SLOWNESS_AMPLIFIER != 10
                || StaffSkeletonSummonCalculator.resolveVariant("minecraft:overworld", 11999L)
                        != StaffSkeletonSummonCalculator.SourceVariant.PARCHED
                || StaffSkeletonSummonCalculator.resolveVariant("minecraft:overworld", 12000L)
                        != StaffSkeletonSummonCalculator.SourceVariant.SKELETON
                || StaffSkeletonSummonCalculator.resolveVariant("minecraft:the_end", 0L)
                        != StaffSkeletonSummonCalculator.SourceVariant.STRAY
                || StaffSkeletonSummonCalculator.resolveVariant("minecraft:the_nether", 0L)
                        != StaffSkeletonSummonCalculator.SourceVariant.SKELETON_PIGLIN
                || StaffSkeletonSummonCalculator.resolveVariant("mod:dimension", 0L)
                        != StaffSkeletonSummonCalculator.SourceVariant.SKELETON
                || !StaffSkeletonSummonCalculator.javaFallbackEntityId(
                        StaffSkeletonSummonCalculator.SourceVariant.PARCHED).equals("minecraft:skeleton")
                || !StaffSkeletonSummonCalculator.javaFallbackEntityId(
                        StaffSkeletonSummonCalculator.SourceVariant.STRAY).equals("minecraft:stray")
                || !StaffSkeletonSummonCalculator.javaFallbackEntityId(
                        StaffSkeletonSummonCalculator.SourceVariant.SKELETON_PIGLIN).equals("minecraft:piglin")) {
            throw new AssertionError("Summon Skeletons source gate, timing, context variants or fallback mapping changed");
        }
        if (StaffSkeletonSummonCalculator.PARCHED_MOVEMENT_SPEED != 0.26D) {
            throw new AssertionError("Source Parched movement speed changed");
        }
        if (!StaffSkeletonSummonCalculator.sourceEntityId(StaffSkeletonSummonCalculator.SourceVariant.SKELETON)
                        .equals("arena:skeleton")
                || !StaffSkeletonSummonCalculator.sourceEntityId(StaffSkeletonSummonCalculator.SourceVariant.PARCHED)
                        .equals("arena:parched")
                || !StaffSkeletonSummonCalculator.sourceEntityId(StaffSkeletonSummonCalculator.SourceVariant.STRAY)
                        .equals("arena:stray")
                || !StaffSkeletonSummonCalculator.sourceEntityId(StaffSkeletonSummonCalculator.SourceVariant.SKELETON_PIGLIN)
                        .equals("arena:skeleton_piglin")) {
            throw new AssertionError("Skeleton summon source entity mapping changed");
        }
        if (StaffSummonCalculator.sourceSummonMaxHealth("arena:skeleton", 0) != 24.0D
                || StaffSummonCalculator.sourceSummonMaxHealth("arena:skeleton", 2) != 28.0D
                || StaffSummonCalculator.sourceSummonMaxHealth("arena:skeleton", 4) != 32.0D
                || StaffSummonCalculator.sourceSummonMaxHealth("arena:parched", 2) != 24.0D
                || StaffSummonCalculator.sourceSummonMaxHealth("arena:stray", 2) != 28.0D
                || StaffSummonCalculator.sourceSummonMaxHealth("arena:skeleton_piglin", 2) != 30.0D
                || StaffSummonCalculator.sourceSummonMaxHealth("arena:vex", 2) != 18.0D
                || StaffSummonCalculator.sourceSummonMaxHealth("arena:arcane_vex", 2) != 18.0D
                || StaffSummonCalculator.sourceSummonMaxHealth("arena:angelic_vex", 0) != 12.0D
                || StaffSummonCalculator.sourceSummonMaxHealth("arena:angelic_vex", 2) != 18.0D
                || StaffSummonCalculator.sourceSummonMaxHealth("arena:angelic_vex", 4) != 22.0D
                || StaffSummonCalculator.sourceSummonMaxHealth("arena:angelic_vex", 1) != 12.0D
                || StaffSummonCalculator.sourceSummonMaxHealth("arena:calamity_wither_skeleton", 2) != 28.0D
                || StaffSummonCalculator.sourceSummonMaxHealth("arena:skeleton", 45) != 104.0D) {
            throw new AssertionError("Source summon base health or life-bonus scaling changed");
        }
        if (!StaffSummonCalculator.sourceEntityTag("arena:vex").equals("archaism:source_entity_arena_vex")
                || !StaffSummonCalculator.sourceEntityTag("arena:angelic_vex").equals("archaism:source_entity_arena_angelic_vex")
                || !StaffSummonCalculator.sourceEntityTag("arena:arcane_vex").equals("archaism:source_entity_arena_arcane_vex")
                || !StaffSummonCalculator.sourceEntityTag("arena:skeleton").equals("archaism:source_entity_arena_skeleton")
                || !StaffSummonCalculator.sourceEntityTag("arena:parched").equals("archaism:source_entity_arena_parched")
                || !StaffSummonCalculator.sourceEntityTag("arena:stray").equals("archaism:source_entity_arena_stray")
                || !StaffSummonCalculator.sourceEntityTag("arena:skeleton_piglin").equals("archaism:source_entity_arena_skeleton_piglin")
                || !StaffSummonCalculator.sourceEntityTag("arena:bogged").equals("archaism:source_entity_arena_bogged")
                || !StaffSummonCalculator.sourceEntityTag("arena:skeleton_illager").equals("archaism:source_entity_arena_skeleton_illager")
                || !StaffSummonCalculator.sourceEntityTag("arena:wither_skeleton").equals("archaism:source_entity_arena_wither_skeleton")
                || !StaffSummonCalculator.sourceEntityTag("arena:calamity_wither_skeleton").equals("archaism:source_entity_arena_calamity_wither_skeleton")
                || !StaffSummonCalculator.ANGELIC_VEX_SOURCE_TAG.equals(
                        StaffSummonCalculator.sourceEntityTag("arena:angelic_vex"))
                || !StaffSummonCalculator.ownerHurtByTimestampTag(17).equals("archaism:owner_hurt_by_tick_17")
                || !StaffSummonCalculator.ownerHurtTargetTimestampTag(23).equals("archaism:owner_hurt_target_tick_23")
                || !StaffSummonCalculator.isWithinOwnerTargetRange(4096.0D)
                || StaffSummonCalculator.isWithinOwnerTargetRange(4096.01D)
                || !StaffSummonCalculator.isWithinAngelicVexMonsterTargetRange(4900.0D)
                || StaffSummonCalculator.isWithinAngelicVexMonsterTargetRange(4900.01D)) {
            throw new AssertionError("Source summon identities or owner-target distance boundaries changed");
        }
        if (StaffSummonCalculator.selectOwnerTargetEvent(true, true, true, true)
                        != StaffSummonCalculator.OwnerTargetEvent.OWNER_HURT_BY
                || StaffSummonCalculator.selectOwnerTargetEvent(true, false, true, true)
                        != StaffSummonCalculator.OwnerTargetEvent.OWNER_HURT_TARGET
                || StaffSummonCalculator.selectOwnerTargetEvent(true, false, true, false)
                        != StaffSummonCalculator.OwnerTargetEvent.NONE
                || StaffSummonCalculator.selectOwnerTargetEvent(false, false, true, true)
                        != StaffSummonCalculator.OwnerTargetEvent.OWNER_HURT_TARGET
                || StaffSummonCalculator.selectOwnerTargetEvent(false, false, false, false)
                        != StaffSummonCalculator.OwnerTargetEvent.NONE) {
            throw new AssertionError("Owner target goals must preserve source priorities and retry invalid candidates");
        }
        if (!StaffSummonCalculator.OWNER_FOLLOW_TAG.equals("archaism:following_owner")
                || StaffSummonCalculator.OWNER_FOLLOW_SPEED != 1.0D
                || StaffSummonCalculator.shouldStartOwnerFollow(64.0D)
                || !StaffSummonCalculator.shouldStartOwnerFollow(64.01D)
                || !StaffSummonCalculator.shouldStartOwnerFollow(100.0D)
                || !StaffSummonCalculator.shouldStopOwnerFollow(16.0D)
                || !StaffSummonCalculator.shouldStopOwnerFollow(15.99D)
                || StaffSummonCalculator.shouldStopOwnerFollow(16.01D)) {
            throw new AssertionError("Summon owner-follow start/stop thresholds or speed changed");
        }
        if (StaffSkeletonSummonCalculator.rangedAttackIntervalTicks(
                        StaffSkeletonSummonCalculator.SourceVariant.SKELETON, 0) != 32
                || StaffSkeletonSummonCalculator.rangedAttackIntervalTicks(
                        StaffSkeletonSummonCalculator.SourceVariant.SKELETON, 1) != 33
                || StaffSkeletonSummonCalculator.rangedAttackIntervalTicks(
                        StaffSkeletonSummonCalculator.SourceVariant.SKELETON, 2) != 32
                || StaffSkeletonSummonCalculator.rangedAttackIntervalTicks(
                        StaffSkeletonSummonCalculator.SourceVariant.SKELETON, 6) != 26
                || StaffSkeletonSummonCalculator.rangedAttackIntervalTicks(
                        StaffSkeletonSummonCalculator.SourceVariant.SKELETON, 10) != 22
                || StaffSkeletonSummonCalculator.rangedAttackIntervalTicks(
                        StaffSkeletonSummonCalculator.SourceVariant.STRAY, 0) != 34
                || StaffSkeletonSummonCalculator.rangedAttackIntervalTicks(
                        StaffSkeletonSummonCalculator.SourceVariant.STRAY, 10) != 22
                || StaffSkeletonSummonCalculator.rangedAttackIntervalTicks(
                        StaffSkeletonSummonCalculator.SourceVariant.PARCHED, 0) != 52
                || StaffSkeletonSummonCalculator.rangedAttackIntervalTicks(
                        StaffSkeletonSummonCalculator.SourceVariant.PARCHED, 1) != 50
                || StaffSkeletonSummonCalculator.rangedAttackIntervalTicks(
                        StaffSkeletonSummonCalculator.SourceVariant.PARCHED, 10) != 32
                || StaffSkeletonSummonCalculator.rangedAttackRadius(
                        StaffSkeletonSummonCalculator.SourceVariant.SKELETON, 0) != 16
                || StaffSkeletonSummonCalculator.rangedAttackRadius(
                        StaffSkeletonSummonCalculator.SourceVariant.STRAY, 5) != 16
                || StaffSkeletonSummonCalculator.rangedAttackRadius(
                        StaffSkeletonSummonCalculator.SourceVariant.PARCHED, 6) != 17
                || StaffSkeletonSummonCalculator.rangedAttackRadius(
                        StaffSkeletonSummonCalculator.SourceVariant.STRAY, 9) != 17
                || StaffSkeletonSummonCalculator.rangedAttackRadius(
                        StaffSkeletonSummonCalculator.SourceVariant.SKELETON, 10) != 18) {
            throw new AssertionError("Source Skeleton, Parched and Stray ranged cadence/radius tiers changed");
        }
        if (!ArchaicArnoldCalculator.OWNER_KEY.equals("arena:archaic_arnold_archaiccharm")
                || ArchaicArnoldCalculator.INTERVAL_TICKS != 60
                || ArchaicArnoldCalculator.HEALTH_THRESHOLD != 20.0D
                || ArchaicArnoldCalculator.HIGH_HEALTH_DAMAGE != 2.0D
                || ArchaicArnoldCalculator.LOW_HEALTH_DAMAGE != 1.0D
                || ArchaicArnoldCalculator.SOUND_VOLUME != 0.3F
                || ArchaicArnoldCalculator.SOUND_PITCH != 0.4F
                || ArchaicArnoldCalculator.PARTICLE_Y_OFFSET != 0.1D
                || !ArchaicArnoldCalculator.shouldPulse(
                        Set.of("arena:archaic_arnold_archaiccharm"), 60L)
                || !ArchaicArnoldCalculator.shouldPulse(
                        Set.of("arena:archaic_arnold_archaiccharm"), 120L)
                || ArchaicArnoldCalculator.shouldPulse(
                        Set.of("arena:archaic_arnold_archaiccharm"), 61L)
                || ArchaicArnoldCalculator.shouldPulse(Set.of(), 60L)
                || ArchaicArnoldCalculator.shouldPulse(
                        Set.of("arena:archaic_arnold_archaiccharm"), 0L)
                || ArchaicArnoldCalculator.damageForCurrentHealth(20.0D) != 2.0D
                || ArchaicArnoldCalculator.damageForCurrentHealth(20.01D) != 2.0D
                || ArchaicArnoldCalculator.damageForCurrentHealth(19.99D) != 1.0D
                || ArchaicArnoldCalculator.damageForCurrentHealth(1.0D) != 1.0D) {
            throw new AssertionError("Archaic Arnold Charm 60-tick death-mark pulse changed");
        }
        if (!HydraFireballCalculator.SOURCE_ENTITY_ID.equals("hydra:fire_ball")
                || HydraFireballCalculator.STAFF_CAST_DELAY_TICKS != 10
                || HydraFireballCalculator.PROJECTILE_SPEED != 2.0D
                || HydraFireballCalculator.GRAVITY != 0.005D
                || HydraFireballCalculator.INERTIA != 1.0D
                || HydraFireballCalculator.LIQUID_INERTIA != 1.0D
                || HydraFireballCalculator.EXPLOSION_POWER != 3
                || !HydraFireballCalculator.CAUSES_FIRE
                || !HydraFireballCalculator.FIRE_AFFECTED_BY_MOB_GRIEFING
                || !HydraFireballCalculator.BLOCK_BREAK_REQUIRES_MOB_GRIEFING
                || !HydraFireballCalculator.shouldCreateFire(true)
                || HydraFireballCalculator.shouldCreateFire(false)
                || !HydraFireballCalculator.shouldBreakBlocks(true)
                || HydraFireballCalculator.shouldBreakBlocks(false)
                || HydraFireballCalculator.COLLISION_WIDTH != 0.31D
                || HydraFireballCalculator.COLLISION_HEIGHT != 0.31D
                || HydraFireballCalculator.FORWARD_OFFSET != 1.0D
                || HydraFireballCalculator.ON_HIT_FIRE_SECONDS != 5
                || HydraFireballCalculator.launchComponent(1.0D) != 2.0D
                || HydraFireballCalculator.launchComponent(-0.5D) != -1.0D) {
            throw new AssertionError("Source Hydra Fireball projectile profile changed");
        }
        if (StaffPiglinSummonCalculator.resolveSpawnStyle(true)
                        != StaffPiglinSummonCalculator.CombatStyle.RANGED
                || StaffPiglinSummonCalculator.resolveSpawnStyle(false)
                        != StaffPiglinSummonCalculator.CombatStyle.MELEE
                || StaffPiglinSummonCalculator.BASE_MOVEMENT_SPEED != 0.35D
                || StaffPiglinSummonCalculator.meleeDamage(0) != 5
                || StaffPiglinSummonCalculator.meleeDamage(5) != 10
                || StaffPiglinSummonCalculator.meleeDamage(10) != 15
                || StaffPiglinSummonCalculator.meleeDamage(20) != 15
                || StaffPiglinSummonCalculator.rangedSpeedMultiplier(0) != 1.0D
                || StaffPiglinSummonCalculator.rangedSpeedMultiplier(1) != 1.05D
                || StaffPiglinSummonCalculator.rangedSpeedMultiplier(10) != 1.5D
                || StaffPiglinSummonCalculator.rangedSpeedMultiplier(99) != 1.5D
                || StaffPiglinSummonCalculator.rangedMinimumAttackRadius(0) != 4
                || StaffPiglinSummonCalculator.rangedMinimumAttackRadius(3) != 5
                || StaffPiglinSummonCalculator.rangedMinimumAttackRadius(5) != 6
                || StaffPiglinSummonCalculator.rangedMinimumAttackRadius(6) != 6
                || StaffPiglinSummonCalculator.rangedMinimumAttackRadius(7) != 7
                || StaffPiglinSummonCalculator.rangedMinimumAttackRadius(8) != 7
                || StaffPiglinSummonCalculator.rangedMinimumAttackRadius(9) != 8
                || StaffPiglinSummonCalculator.rangedMinimumAttackRadius(10) != 8
                || !StaffPiglinSummonCalculator.rangedBonusTag(0).equals("archaism:piglin_ranged_bonus_0")
                || !StaffPiglinSummonCalculator.rangedBonusTag(7).equals("archaism:piglin_ranged_bonus_7")
                || !StaffPiglinSummonCalculator.rangedBonusTag(99).equals("archaism:piglin_ranged_bonus_10")
                || StaffPiglinSummonCalculator.canAcquireRangedTarget(15.99D, 0)
                || !StaffPiglinSummonCalculator.canAcquireRangedTarget(16.0D, 0)
                || !StaffPiglinSummonCalculator.canAcquireRangedTarget(64.0D, 0)
                || StaffPiglinSummonCalculator.canAcquireRangedTarget(64.01D, 0)
                || !StaffPiglinSummonCalculator.canAcquireRangedTarget(25.0D, 3)
                || StaffPiglinSummonCalculator.canAcquireRangedTarget(24.99D, 3)
                || !StaffPiglinSummonCalculator.canAcquireRangedTarget(36.0D, 5)
                || StaffPiglinSummonCalculator.canAcquireRangedTarget(35.99D, 5)
                || !StaffPiglinSummonCalculator.canAcquireRangedTarget(49.0D, 7)
                || StaffPiglinSummonCalculator.canAcquireRangedTarget(48.99D, 7)
                || !StaffPiglinSummonCalculator.canAcquireRangedTarget(64.0D, 9)
                || StaffPiglinSummonCalculator.canAcquireRangedTarget(63.99D, 9)
                || StaffSummonCalculator.sourceSummonMaxHealth("arena:skeleton_piglin", 2) != 30.0D
                || StaffSummonCalculator.sourceSummonAttackDamage("arena:skeleton_piglin") != 5.0D) {
            throw new AssertionError("Source Nether Piglin combat profile, ranged scaling or base stats changed");
        }
        if (!StaffSummonCalculator.STRAY_SUMMON_TAG.equals("archaism:stray_summon")
                || !StaffSummonCalculator.strayMeleeBonusTag(0).equals("archaism:stray_summon_attack_0")
                || !StaffSummonCalculator.strayMeleeBonusTag(5).equals("archaism:stray_summon_attack_5")
                || !StaffSummonCalculator.strayMeleeBonusTag(10).equals("archaism:stray_summon_attack_10")
                || !StaffSummonCalculator.strayMeleeBonusTag(99).equals("archaism:stray_summon_attack_10")
                || StaffSummonCalculator.strayMeleeSlownessDurationTicks(0) != 200
                || StaffSummonCalculator.strayMeleeSlownessDurationTicks(1) != 220
                || StaffSummonCalculator.strayMeleeSlownessDurationTicks(5) != 220
                || StaffSummonCalculator.strayMeleeSlownessDurationTicks(6) != 240
                || StaffSummonCalculator.strayMeleeSlownessDurationTicks(10) != 240) {
            throw new AssertionError("Source Stray melee Slowness tier mapping changed");
        }
        if (StaffSummonCalculator.sourceSummonAttackDamage("arena:skeleton") != 2.0D
                || StaffSummonCalculator.sourceSummonAttackDamage("arena:parched") != 2.0D
                || StaffSummonCalculator.sourceSummonAttackDamage("arena:stray") != 3.0D) {
            throw new AssertionError("Source skeleton-family melee base damage changed");
        }
        if (StaffSummonCalculator.sourceSummonMovementSpeed("arena:vex") != 1.0D
                || StaffSummonCalculator.sourceSummonMovementSpeed("arena:arcane_vex") != 0.5D
                || StaffSummonCalculator.sourceSummonMovementSpeed("arena:angelic_vex") != 1.35D
                || StaffSummonCalculator.sourceSummonMovementSpeed("arena:calamity_wither_skeleton") != 0.19D) {
            throw new AssertionError("Source Vex/Calamity movement-speed profiles changed");
        }
        if (StaffSummonCalculator.sourceSummonIncomingDamageMultiplier("arena:vex") != 1.0D
                || StaffSummonCalculator.sourceSummonIncomingDamageMultiplier("arena:angelic_vex") != 1.0D
                || StaffSummonCalculator.sourceSummonIncomingDamageMultiplier("arena:arcane_vex") != 0.7D
                || StaffSummonCalculator.sourceSummonIncomingDamageMultiplier("arena:calamity_wither_skeleton") != 0.4D) {
            throw new AssertionError("Source summon incoming-damage multipliers changed");
        }
        if (!StaffSummonCalculator.CALAMITY_KNIGHT_TAG.equals("archaism:calamity_knight")
                || StaffSummonCalculator.CALAMITY_WITHER_DURATION_TICKS != 280) {
            throw new AssertionError("Calamity source melee marker or 14-second Wither duration changed");
        }
        if (StaffSummonCalculator.sourceSummonAttackDamage("arena:vex") != 3.0D
                || StaffSummonCalculator.sourceSummonAttackDamage("arena:arcane_vex") != 2.0D
                || StaffSummonCalculator.sourceSummonAttackDamage("arena:angelic_vex") != 5.0D
                || StaffSummonCalculator.sourceSummonAttackDamage("arena:calamity_wither_skeleton") != 1.0D) {
            throw new AssertionError("Source summon melee attack profiles changed");
        }

        List<StaffAbilityCalculator.Mode> maskChargeModes =
                StaffAbilityCalculator.availableModes(Set.of(StaffAbilityCalculator.FALLEN_MARBLE_MASK_OWNER));
        StaffAbilityCalculator.Mode maskChargeMode = maskChargeModes.size() == 1 ? maskChargeModes.get(0) : null;
        Map<String, PassiveEffectCalculator.ActiveEffect> maskChargeEffects = PassiveEffectCalculator.calculate(
                AccessoryRuntimeData.PASSIVE_RULES,
                Set.of(StaffMaskChargeCalculator.ACTIVE_TAG), Set.of(), expression -> true);
        PassiveEffectCalculator.ActiveEffect maskChargeStrength = maskChargeEffects.get("strength");
        if (maskChargeMode == null
                || maskChargeMode.sourceModeId() != 26
                || !maskChargeMode.abilityId().equals("gigantism")
                || maskChargeMode.kind() != StaffAbilityCalculator.Kind.MASK_CHARGE
                || maskChargeMode.baseCooldownTicks() != StaffMaskChargeCalculator.BASE_COOLDOWN_TICKS
                || maskChargeMode.delayTicks() != StaffMaskChargeCalculator.CAST_DELAY_TICKS
                || StaffAbilityCalculator.modeBySourceId(26) != maskChargeMode
                || !AccessoryRuntimeData.collectRuntimeOwnerKeys(Set.of(StaffMaskChargeCalculator.ACTIVE_TAG))
                        .contains(StaffMaskChargeCalculator.ACTIVE_TAG)
                || maskChargeStrength == null
                || maskChargeStrength.amplifierLevel() != StaffMaskChargeCalculator.STRENGTH_AMPLIFIER_LEVEL
                || maskChargeStrength.durationTicks() != StaffMaskChargeCalculator.STRENGTH_DURATION_TICKS
                || StaffMaskChargeCalculator.expiryTick(1000L) != 2200L
                || !StaffMaskChargeCalculator.isActive(2199L, 2200.0D)
                || StaffMaskChargeCalculator.isActive(2200L, 2200.0D)
                || StaffMaskChargeCalculator.isActive(1000L, Double.NaN)
                || StaffMaskChargeCalculator.OUTGOING_DAMAGE_BONUS != 0.15D
                || StaffMaskChargeCalculator.ATTACK_KNOCKBACK_BONUS != 0.18D) {
            throw new AssertionError("Gigantism source gate, 60-second charge, Strength II, damage or knockback rules changed");
        }

        List<StaffAbilityCalculator.Mode> infernalModes =
                StaffAbilityCalculator.availableModes(Set.of(StaffAbilityCalculator.INFERNAL_HEART_OWNER));
        StaffAbilityCalculator.Mode infernalMode = infernalModes.size() == 1 ? infernalModes.get(0) : null;
        if (infernalMode == null || infernalMode.sourceModeId() != 27
                || !infernalMode.abilityId().equals("fire_aot")
                || infernalMode.kind() != StaffAbilityCalculator.Kind.INFERNAL_CHARGE
                || infernalMode.baseCooldownTicks() != StaffInfernalChargeCalculator.BASE_COOLDOWN_TICKS
                || infernalMode.delayTicks() != StaffInfernalChargeCalculator.CAST_DELAY_TICKS
                || StaffAbilityCalculator.modeBySourceId(27) != infernalMode
                || StaffInfernalChargeCalculator.ACTIVE_DURATION_TICKS != 600
                || StaffInfernalChargeCalculator.expiryTick(1000L) != 1600L
                || !StaffInfernalChargeCalculator.isTargetInRange(1.0D)
                || !StaffInfernalChargeCalculator.isTargetInRange(25.0D)
                || StaffInfernalChargeCalculator.isTargetInRange(0.99D)
                || StaffInfernalChargeCalculator.isTargetInRange(25.01D)
                || StaffInfernalChargeCalculator.calculateLifeStealHealing(10.0F) != 1.0F
                || StaffInfernalChargeCalculator.calculateLifeStealHealing(-1.0F) != 0.0F
                || StaffInfernalChargeCalculator.DAMAGE_INTERVAL_TICKS != 60
                || StaffInfernalChargeCalculator.firstDamageTick(1000L) != 1060L
                || StaffInfernalChargeCalculator.nextDamageTick(1060L) != 1120L) {
            throw new AssertionError("Infernal Charge source gate, timing, radius or life-steal rules changed");
        }

        List<StaffAbilityCalculator.Mode> arcaneModes =
                StaffAbilityCalculator.availableModes(Set.of(StaffAbilityCalculator.ARCANE_HOOD_OWNER));
        StaffAbilityCalculator.Mode arcaneSummonMode = arcaneModes.size() == 2 ? arcaneModes.get(0) : null;
        StaffAbilityCalculator.Mode selfResistMode = arcaneModes.size() == 2 ? arcaneModes.get(1) : null;
        if (arcaneSummonMode == null || arcaneSummonMode.sourceModeId() != 24
                || !arcaneSummonMode.abilityId().equals("summon_arcane")
                || arcaneSummonMode.kind() != StaffAbilityCalculator.Kind.SUMMON_ARCANE_VEXES
                || arcaneSummonMode.baseCooldownTicks() != 2400 || arcaneSummonMode.delayTicks() != 15
                || StaffAbilityCalculator.modeBySourceId(24) != arcaneSummonMode
                || selfResistMode == null || selfResistMode.sourceModeId() != 25
                || !selfResistMode.abilityId().equals("self_resist")
                || selfResistMode.kind() != StaffAbilityCalculator.Kind.SELF_RESIST
                || selfResistMode.baseCooldownTicks() != 1200 || selfResistMode.delayTicks() != 7
                || StaffAbilityCalculator.modeBySourceId(25) != selfResistMode
                || StaffSelfResistanceCalculator.durationTicks(Set.of()) != 200
                || StaffSelfResistanceCalculator.durationTicks(
                        Set.of("arena:spell_duration_engine_amulet")) != 240
                || StaffSelfResistanceCalculator.BASE_AMPLIFIER != 2
                || StaffSummonCalculator.summonCount(2, 0, 0) != 2) {
            throw new AssertionError("Arcane Hood source gates, mode metadata or self-resistance rules changed");
        }

        List<StaffAbilityCalculator.Mode> calamityModes =
                StaffAbilityCalculator.availableModes(Set.of(StaffAbilityCalculator.CROWN_OF_CALAMITY_OWNER));
        List<StaffAbilityCalculator.Mode> angelModes =
                StaffAbilityCalculator.availableModes(Set.of(StaffAbilityCalculator.CROWN_OF_EXPERTISE_OWNER));
        StaffAbilityCalculator.Mode calamityMode = calamityModes.size() == 1 ? calamityModes.get(0) : null;
        StaffAbilityCalculator.Mode angelMode = angelModes.size() == 1 ? angelModes.get(0) : null;
        if (calamityMode == null || calamityMode.sourceModeId() != 22
                || !calamityMode.abilityId().equals("summon_knight")
                || calamityMode.kind() != StaffAbilityCalculator.Kind.SUMMON_CALAMITY_SKELETONS
                || calamityMode.baseCooldownTicks() != 2400 || calamityMode.delayTicks() != 15
                || StaffAbilityCalculator.modeBySourceId(22) != calamityMode
                || angelMode == null || angelMode.sourceModeId() != 23
                || !angelMode.abilityId().equals("summon_angels")
                || angelMode.kind() != StaffAbilityCalculator.Kind.SUMMON_ANGELIC_VEXES
                || angelMode.baseCooldownTicks() != 1600 || angelMode.delayTicks() != 15
                || StaffAbilityCalculator.modeBySourceId(23) != angelMode
                || StaffSummonCalculator.summonCount(2, 0, 0) != 2
                || StaffSummonCalculator.summonCount(2, 3, 4) != 1
                || StaffSummonCalculator.summonCount(2, 3, 5) != 0) {
            throw new AssertionError("Calamity/Angelic summon gates, metadata or shared capacity changed");
        }

        StaffSummonCalculator.Bonuses summonBonuses = StaffSummonCalculator.calculateBonuses(
                Set.of("arena:celestial_emblem_amulet", "arena:haunted_ring_ring",
                        "arena:summoner_wand_amulet", "arena:overflowing_core_charm"),
                Set.of("arena:hades_chestplate", "arena:witch_hat", "arena:mage_boots"),
                "arena:marble_staff");
        if (summonBonuses.summonCount() != 3
                || summonBonuses.meleeDamage() != 2
                || summonBonuses.rangedAttackBonus() != 3
                || summonBonuses.health() != 12
                || StaffSummonCalculator.availableSlots(3, 2, 4) != 1
                || StaffSummonCalculator.summonCount(3, 2, 4) != 1
                || StaffSummonCalculator.summonCount(3, 2, 5) != 0) {
            throw new AssertionError("Vex summon cap or source-derived equipment bonuses changed");
        }
        List<StaffSummonCalculator.SummonPosition> vexRing =
                StaffSummonCalculator.ring(0.0D, 1.0D, 3);
        if (vexRing.size() != 3
                || Math.abs(vexRing.get(0).x()) > 1.0E-9D
                || Math.abs(vexRing.get(0).z() - 2.5D) > 1.0E-9D
                || Math.abs(vexRing.get(0).y() - 1.2D) > 1.0E-9D) {
            throw new AssertionError("Vex summons must use the source 2.5-block radial formation and 1.2-block vertical offset");
        }
        List<StaffFangPattern.FangPosition> circleFangs = StaffFangPattern.circle(0.0D, 1.0D);
        if (circleFangs.size() != 8
                || Math.abs(circleFangs.get(0).x()) > 1.0E-9D
                || Math.abs(circleFangs.get(0).z() - 2.0D) > 1.0E-9D
                || circleFangs.stream().anyMatch(position -> position.warmupTicks() != 0)) {
            throw new AssertionError("Circle of Fangs must produce eight simultaneous positions on a radius-2 ring");
        }
        List<StaffFangPattern.FangPosition> lineFangs = StaffFangPattern.line(0.0D, 0.0D, 1.0D);
        if (lineFangs.size() != 9
                || Math.abs(lineFangs.get(0).z() - 1.0D) > 1.0E-9D
                || Math.abs(lineFangs.get(8).z() - 9.8D) > 1.0E-9D
                || lineFangs.get(0).warmupTicks() != 0
                || lineFangs.get(8).warmupTicks() != 16) {
            throw new AssertionError("Line of Fangs must produce nine 1.1-spaced fangs with 2-tick stagger");
        }

        java.util.UUID staffTestPlayer = java.util.UUID.fromString("00000000-0000-0000-0000-000000000007");
        StaffAbilityScheduler.schedule(staffTestPlayer, 216L, 1);
        if (!StaffAbilityScheduler.drainDue(staffTestPlayer, 215L).isEmpty()
                || StaffAbilityScheduler.drainDue(staffTestPlayer, 216L).size() != 1) {
            throw new AssertionError("Delayed staff casts must not execute before their source delay expires");
        }
        StaffAbilityScheduler.scheduleTeleportArrivalFeedback(staffTestPlayer, 226L);
        if (!StaffAbilityScheduler.drainDue(staffTestPlayer, 225L).isEmpty()) {
            throw new AssertionError("Teleport arrival feedback must preserve its additional 10-tick delay");
        }
        List<StaffAbilityScheduler.PendingCast> teleportFeedback =
                StaffAbilityScheduler.drainDue(staffTestPlayer, 226L);
        if (teleportFeedback.size() != 1
                || teleportFeedback.get(0).taskType()
                        != StaffAbilityScheduler.TaskType.TELEPORT_ARRIVAL_FEEDBACK) {
            throw new AssertionError("Teleport arrival feedback must drain as a feedback task, not recast the staff mode");
        }

        StaffAbilityScheduler.schedule(staffTestPlayer, 240L, 2);
        StaffAbilityScheduler.scheduleTeleportArrivalFeedback(staffTestPlayer, 240L);
        StaffAbilityScheduler.clear(staffTestPlayer);
        if (!StaffAbilityScheduler.drainDue(staffTestPlayer, 240L).isEmpty()) {
            throw new AssertionError("Disconnect/death cleanup must discard delayed casts and arrival feedback");
        }

        VictimHitAbilityCalculator.Outcome victimAbilities = VictimHitAbilityCalculator.calculate(Set.of(
                "arena:blaze_skull_mask_face", "arena:regeneration_necklace_necklace"));
        if (!victimAbilities.igniteAttacker() || !victimAbilities.grantSpeedToVictim()) {
            throw new AssertionError("Source Blaze Skull Mask/Regeneration Necklace victim-hit abilities were not mapped");
        }
        VictimHitAbilityCalculator.Outcome ambarTotem = VictimHitAbilityCalculator.calculate(
                Set.of("new:ambar_totem_charm"), false);
        VictimHitAbilityCalculator.Outcome ambarTotemWithAttacker = VictimHitAbilityCalculator.calculate(
                Set.of("new:ambar_totem_charm"), true);
        if (!ambarTotem.grantHealthBoost() || !ambarTotemWithAttacker.grantHealthBoost()) {
            throw new AssertionError("Ambar Totem Health Boost must apply on every victim hit, independent of attacker presence");
        }
        VictimHitAbilityCalculator.Outcome noVictimAbilities = VictimHitAbilityCalculator.calculate(Set.of());
        if (noVictimAbilities.igniteAttacker() || noVictimAbilities.grantSpeedToVictim()
                || noVictimAbilities.igniteNearbyEntities()
                || noVictimAbilities.applyFrozenShieldSlow()
                || noVictimAbilities.applyEndOfTimeSlow()
                || noVictimAbilities.applySculkBeltAura()
                || noVictimAbilities.grantHealthBoost()) {
            throw new AssertionError("Unequipped victim-hit abilities were incorrectly enabled");
        }
        VictimHitAbilityCalculator.Outcome areaAuras = VictimHitAbilityCalculator.calculate(Set.of(
                "arena:skull_rose_head",
                "arena:frozen_shield_charm",
                "arena:end_of_the_time_charm"
        ), true);
        if (!areaAuras.igniteNearbyEntities()
                || !areaAuras.applyFrozenShieldSlow()
                || !areaAuras.applyEndOfTimeSlow()) {
            throw new AssertionError("Source nearby fire/frozen/time-dilation victim auras were not mapped");
        }
        VictimHitAbilityCalculator.Outcome noAttackerAuras = VictimHitAbilityCalculator.calculate(Set.of(
                "arena:skull_rose_head",
                "arena:frozen_shield_charm",
                "arena:end_of_the_time_charm"
        ), false);
        if (noAttackerAuras.igniteNearbyEntities()
                || noAttackerAuras.applyFrozenShieldSlow()
                || noAttackerAuras.applyEndOfTimeSlow()) {
            throw new AssertionError("Attacker-gated victim auras triggered without an attacker");
        }
        VictimHitAbilityCalculator.Outcome unconditionalRose = VictimHitAbilityCalculator.calculate(
                Set.of("arena:molten_skull_rose_head"), false);
        if (!unconditionalRose.igniteNearbyEntities()) {
            throw new AssertionError("Source unconditional rose-fire aura behavior was lost");
        }
        VictimHitAbilityCalculator.Outcome sculkBelt =
                VictimHitAbilityCalculator.calculate(Set.of("arena:sculk_belt_body"), true);
        if (!sculkBelt.applySculkBeltAura()) {
            throw new AssertionError("Sculk Belt aura did not require and resolve an attacker hit");
        }
        VictimHitAbilityCalculator.Outcome sculkBeltWithoutAttacker =
                VictimHitAbilityCalculator.calculate(Set.of("arena:sculk_belt_body"), false);
        if (sculkBeltWithoutAttacker.applySculkBeltAura()) {
            throw new AssertionError("Sculk Belt aura incorrectly activated without an attacker");
        }
        if (GeneratedPassiveEffectCatalog.RULES.size() != 449) throw new AssertionError("Passive source rule count changed");
        if (GeneratedActiveEffectCatalog.RULES.size() != 96
                || GeneratedActiveEffectCatalog.RULES.stream().map(ActiveEffectRule::ownerKey).distinct().count() != 85) {
            throw new AssertionError("Source active-effect catalog coverage changed");
        }
        if (GeneratedRetaliatoryEffectCatalog.RULES.size() != 7
                || GeneratedRetaliatoryEffectCatalog.RULES.stream().map(ActiveEffectRule::ownerKey).distinct().count() != 7) {
            throw new AssertionError("Source retaliatory-effect catalog coverage changed");
        }
        if (GeneratedPassiveEffectCatalog.RULES.stream().anyMatch(rule -> rule.ownerKey().contains("//"))) {
            throw new AssertionError("JavaScript comments were incorrectly parsed as passive owner keys");
        }
        if (!AccessoryRuntimeData.runtimeOwnerKeys().containsAll(Set.of(
                "arena:conscious_charge", "arena:mask_charged", "archaic_scroll", "bloodemblem_active"))) {
            throw new AssertionError("Non-equipment passive owner keys were not identified");
        }
        Set<String> externalOwners = Set.of("new:ambar_totem_charm", "twm:voodoo_doll");
        if (!AccessoryRuntimeData.runtimeOwnerKeys().containsAll(externalOwners)
                || !AccessoryRuntimeData.collectRuntimeOwnerKeys(externalOwners).containsAll(externalOwners)
                || AccessoryRuntimeData.collectRuntimeOwnerKeys(Set.of("new:unknown_owner"))
                        .contains("new:unknown_owner")) {
            throw new AssertionError("Optional Ambar Totem/Voodoo Doll owner keys must be explicitly whitelisted");
        }

        ManagedStatusEffectOwnership.Ownership previousEffect = new ManagedStatusEffectOwnership.Ownership(
                "minecraft:speed", true, 1, 240, false, true, true, 500L, 2);
        String ownershipTag = ManagedStatusEffectOwnership.encode(previousEffect);
        ManagedStatusEffectOwnership.Ownership decodedOwnership =
                ManagedStatusEffectOwnership.parse(ownershipTag).orElseThrow();
        if (!decodedOwnership.equals(previousEffect)) throw new AssertionError("Managed effect ownership did not round-trip");
        if (ManagedStatusEffectOwnership.find(Set.of(ownershipTag), "minecraft:speed").orElseThrow()
                .appliedAmplifier() != 2) throw new AssertionError("Managed effect ownership lookup failed");
        if (ManagedStatusEffectOwnership.remainingPreviousDuration(previousEffect, 540L) != 200
                || ManagedStatusEffectOwnership.remainingPreviousDuration(previousEffect, 800L) != 0) {
            throw new AssertionError("Previous effect duration did not age while the accessory was equipped");
        }
        ManagedStatusEffectOwnership.Ownership infinitePrevious = new ManagedStatusEffectOwnership.Ownership(
                "minecraft:night_vision", true, 0, -1, false, false, true, 500L, 0);
        if (ManagedStatusEffectOwnership.remainingPreviousDuration(infinitePrevious, 5000L) != -1) {
            throw new AssertionError("Previous infinite effect was not preserved");
        }
        if (ManagedStatusEffectOwnership.parse("archaism_trinkets:managed_effect|broken").isPresent()) {
            throw new AssertionError("Malformed managed effect ownership tag was accepted");
        }

        List<ActiveEffectRule> activeRules = List.of(
                new ActiveEffectRule("test:gauntlet", "slowness", 1, 120,
                        "damageSource.cause != 'projectile'", "test.js"),
                new ActiveEffectRule("test:ring", "slowness", 2, 180, "1", "test.js"),
                new ActiveEffectRule("test:ring", "poison", 2, 60, "1", "test.js"),
                new ActiveEffectRule("test:charm", "regeneration", 1, 100, "1", "test.js")
        );
        Map<String, ActiveEffectCalculator.ActiveEffect> meleeDebuffs = ActiveEffectCalculator.calculate(
                activeRules, Set.of("test:gauntlet", "test:ring", "test:charm"),
                pathName -> "damageSource.cause".equals(pathName) ? "entityAttack" : null);
        if (meleeDebuffs.get("slowness").amplifierLevel() != 3
                || meleeDebuffs.get("slowness").durationTicks() != 180) {
            throw new AssertionError("On-hit effect stacking/longest duration did not match handlePlayerAsVictim.js");
        }
        if (meleeDebuffs.get("poison").amplifierLevel() != 1 || meleeDebuffs.containsKey("regeneration")) {
            throw new AssertionError("On-hit poison/regeneration conflict resolution failed");
        }
        Map<String, ActiveEffectCalculator.ActiveEffect> projectileDebuffs = ActiveEffectCalculator.calculate(
                activeRules, Set.of("test:gauntlet"),
                pathName -> "damageSource.cause".equals(pathName) ? "projectile" : null);
        if (projectileDebuffs.containsKey("slowness")) {
            throw new AssertionError("Projectile hit incorrectly applied a melee-only active effect");
        }

        List<ActiveEffectRule> passiveOnlyPairs = List.of(
                new ActiveEffectRule("test:freezing", "freezing", 3, 100, "1", "test.js"),
                new ActiveEffectRule("test:fire", "fire_resistance", 1, 120, "1", "test.js"),
                new ActiveEffectRule("test:hunger", "hunger", 2, 100, "1", "test.js"),
                new ActiveEffectRule("test:resistance", "resistance", 6, 120, "1", "test.js"),
                new ActiveEffectRule("test:blind", "blindness", 4, 100, "1", "test.js"),
                new ActiveEffectRule("test:vision", "night_vision", 1, 120, "1", "test.js"),
                new ActiveEffectRule("test:regeneration", "regeneration", 8, 80, "1", "test.js")
        );
        Map<String, ActiveEffectCalculator.ActiveEffect> onHitEffects = ActiveEffectCalculator.calculate(
                passiveOnlyPairs,
                Set.of("test:freezing", "test:fire", "test:hunger", "test:resistance",
                        "test:blind", "test:vision", "test:regeneration"),
                pathName -> null);
        if (!onHitEffects.keySet().containsAll(Set.of(
                "freezing", "fire_resistance", "hunger", "resistance", "blindness", "night_vision", "regeneration"))
                || onHitEffects.get("resistance").amplifierLevel() != 6
                || onHitEffects.get("regeneration").amplifierLevel() != 8) {
            throw new AssertionError("On-hit effects incorrectly inherited passive-only conflicts or caps: " + onHitEffects);
        }
        for (ActiveEffectRule rule : GeneratedActiveEffectCatalog.RULES) {
            PassiveEffectConditionEvaluator.evaluate(rule.conditionExpression(), pathName -> {
                if (pathName.equals("damageSource.cause")) return "entityAttack";
                if (pathName.equals("attacker.getComponent('minecraft:health').currentValue")) return 10.0;
                if (pathName.equals("attacker.dimension.id")) return "minecraft:overworld";
                return null;
            });
        }

        List<PassiveEffectRule> testRules = List.of(
                new PassiveEffectRule("test:boots", "strength", 3, 330, "1", "test.js"),
                new PassiveEffectRule("test:ring", "weakness", 1, 60, "1", "test.js"),
                new PassiveEffectRule("test:amulet", "resistance", 6, 120, "1", "test.js")
        );
        Map<String, PassiveEffectCalculator.ActiveEffect> effects = PassiveEffectCalculator.calculate(
                testRules, Set.of("test:boots", "test:ring", "test:amulet"), Set.of(), "1"::equals);
        if (effects.get("strength").amplifierLevel() != 2 || effects.containsKey("weakness")) throw new AssertionError("Opposed passive effects were not subtracted correctly");
        if (effects.get("resistance").amplifierLevel() != 4) throw new AssertionError("Resistance cap failed");

        List<PassiveEffectRule> allPassiveConflicts = List.of(
                new PassiveEffectRule("p:poison_a", "poison", 1, 200, "1", "test.js"),
                new PassiveEffectRule("p:poison_b", "poison", 2, 60, "1", "test.js"),
                new PassiveEffectRule("p:regeneration", "regeneration", 1, 120, "1", "test.js"),
                new PassiveEffectRule("p:weakness", "weakness", 2, 100, "1", "test.js"),
                new PassiveEffectRule("p:strength", "strength", 1, 100, "1", "test.js"),
                new PassiveEffectRule("p:mining_fatigue", "mining_fatigue", 2, 100, "1", "test.js"),
                new PassiveEffectRule("p:haste", "haste", 2, 100, "1", "test.js"),
                new PassiveEffectRule("p:slowness", "slowness", 1, 100, "1", "test.js"),
                new PassiveEffectRule("p:speed", "speed", 3, 100, "1", "test.js"),
                new PassiveEffectRule("p:freezing", "freezing", 2, 100, "1", "test.js"),
                new PassiveEffectRule("p:fire_resistance", "fire_resistance", 1, 100, "1", "test.js"),
                new PassiveEffectRule("p:hunger", "hunger", 1, 100, "1", "test.js"),
                new PassiveEffectRule("p:resistance", "resistance", 6, 100, "1", "test.js"),
                new PassiveEffectRule("p:blindness", "blindness", 2, 100, "1", "test.js"),
                new PassiveEffectRule("p:night_vision", "night_vision", 3, 100, "1", "test.js")
        );
        Set<String> allPassiveOwners = Set.of(
                "p:poison_a", "p:poison_b", "p:regeneration", "p:weakness", "p:strength",
                "p:mining_fatigue", "p:haste", "p:slowness", "p:speed", "p:freezing",
                "p:fire_resistance", "p:hunger", "p:resistance", "p:blindness", "p:night_vision");
        Map<String, PassiveEffectCalculator.ActiveEffect> allConflicts = PassiveEffectCalculator.calculate(
                allPassiveConflicts, allPassiveOwners, Set.of(), "1"::equals);
        if (allConflicts.get("poison").amplifierLevel() != 2
                || allConflicts.get("poison").durationTicks() != 60
                || allConflicts.get("weakness").amplifierLevel() != 1
                || allConflicts.containsKey("strength")
                || allConflicts.containsKey("mining_fatigue")
                || allConflicts.containsKey("haste")
                || allConflicts.get("speed").amplifierLevel() != 2
                || allConflicts.containsKey("slowness")
                || allConflicts.get("freezing").amplifierLevel() != 1
                || allConflicts.containsKey("fire_resistance")
                || allConflicts.get("resistance").amplifierLevel() != 4
                || allConflicts.containsKey("hunger")
                || allConflicts.get("night_vision").amplifierLevel() != 1
                || allConflicts.containsKey("blindness")) {
            throw new AssertionError("Bedrock passive conflict/duration rules diverged: " + allConflicts);
        }
        List<PassiveEffectRule> passiveCaps = List.of(
                new PassiveEffectRule("p:regen_a", "regeneration", 3, 180, "1", "test.js"),
                new PassiveEffectRule("p:regen_b", "regeneration", 4, 120, "1", "test.js"),
                new PassiveEffectRule("p:resist_a", "resistance", 6, 180, "1", "test.js")
        );
        Map<String, PassiveEffectCalculator.ActiveEffect> cappedPassive = PassiveEffectCalculator.calculate(
                passiveCaps, Set.of("p:regen_a", "p:regen_b", "p:resist_a"), Set.of(), "1"::equals);
        if (cappedPassive.get("regeneration").amplifierLevel() != 4
                || cappedPassive.get("regeneration").durationTicks() != 120
                || cappedPassive.get("resistance").amplifierLevel() != 4) {
            throw new AssertionError("Bedrock passive Resistance/Regeneration caps or shortest duration changed");
        }
        Map<String, PassiveEffectCalculator.ActiveEffect> immune = PassiveEffectCalculator.calculate(
                testRules, Set.of("test:boots", "test:ring", "test:amulet"), Set.of("strength"), "1"::equals);
        if (immune.containsKey("strength")) throw new AssertionError("Passive effect immunity failed");
        if (GeneratedPassiveImmunityCatalog.IMMUNITIES.isEmpty()) throw new AssertionError("Source immunity catalog is empty");
        if (!AccessoryRuntimeData.collectRuntimeOwnerKeys(Set.of("arena:cursed_active")).contains("arena:cursed_active")) {
            throw new AssertionError("Immunity-only runtime owner key was not recognized");
        }
        Set<String> judgmentImmunities = AccessoryEffectService.collectImmuneEffectIds(
                Set.of("arena:heart_of_judgment_heartycharm"), GeneratedPassiveImmunityCatalog.IMMUNITIES);
        if (!judgmentImmunities.containsAll(Set.of("resistance", "strength", "speed", "absorption"))) {
            throw new AssertionError("Source immunity mappings were not preserved: " + judgmentImmunities);
        }
        List<AccessoryEffectService.EquippedAccessory> clawsLoadout = List.of(
                new AccessoryEffectService.EquippedAccessory("archaism_trinkets:a_feral_claws", "archaism/gauntletleft"));
        Set<String> clawsOwnerKeys = AccessoryEffectService.collectActiveOwnerKeys(generated, clawsLoadout, Set.of("bloodemblem_active"));
        if (!clawsOwnerKeys.contains("arena:a_feral_claws_gauntletleft") || !clawsOwnerKeys.contains("bloodemblem_active")) {
            throw new AssertionError("Native equipped slot was not mapped to the source owner key");
        }
        if (AccessorySlot.fromCuriosSlotId("archaism_ring").orElseThrow() != AccessorySlot.RING
                || AccessorySlot.fromTrinketsSlotId("archaism", "ring").orElseThrow() != AccessorySlot.RING
                || AccessorySlot.fromNativeSlotId("archaism/gauntletleft").orElseThrow() != AccessorySlot.GAUNTLET_LEFT
                || AccessorySlot.fromNativeSlotId("archaism_gauntletleft").orElseThrow() != AccessorySlot.GAUNTLET_LEFT) {
            throw new AssertionError("Native slot ID mapping failed");
        }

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
        if (PassiveEffectConditionEvaluator.evaluate(
                "player.getDynamicProperty('arena:uninitialized') >= 1", pathName -> null)) {
            throw new AssertionError("An uninitialized Bedrock dynamic property must compare false");
        }

        // JavaScript logical operators short-circuit; skipped paths must not be resolved.
        SourceValueResolver forbiddenLookup = pathName -> {
            throw new AssertionError("Short-circuited condition resolved path: " + pathName);
        };
        if (PassiveEffectConditionEvaluator.evaluate("false && player.hasTag('never')", forbiddenLookup)) {
            throw new AssertionError("false && expression must short-circuit to false");
        }
        if (!PassiveEffectConditionEvaluator.evaluate("true || player.hasTag('never')", forbiddenLookup)) {
            throw new AssertionError("true || expression must short-circuit to true");
        }
        if (!PassiveEffectConditionEvaluator.evaluate("true && (false || true)", forbiddenLookup)) {
            throw new AssertionError("Nested logical expression evaluation failed");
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

        Set<String> persistedTags = new HashSet<>();
        TaggedSourceDynamicPropertyStore dynamic = new TaggedSourceDynamicPropertyStore(
                () -> Set.copyOf(persistedTags),
                persistedTags::add,
                persistedTags::remove);
        dynamic.setNumber("arena:nights_without_sleep", 3);
        if (dynamic.getInt("arena:nights_without_sleep", 0) != 3) throw new AssertionError("Persistent dynamic counter read/write failed");
        if (persistedTags.stream().noneMatch(TaggedSourceDynamicPropertyStore::isManagedTag)) throw new AssertionError("Persistent counter tag prefix missing");

        Set<String> hitOwners = Set.of("arena:archaic_triple_edged_sword_archaiccharm", "arena:complexion_afinity_bracelet_charm");
        List<SourceCounterService.HitCounterUpdate> hitUpdates = List.of();
        for (int i = 0; i < 10; i++) hitUpdates = SourceCounterService.onPlayerHit(dynamic, hitOwners);
        if (hitUpdates.size() != 2 || !hitUpdates.stream().anyMatch(update -> update.property().equals("triple_edged_hits") && update.thresholdExceeded())) {
            throw new AssertionError("Bedrock hit counter thresholds were not reproduced");
        }

        Set<String> killOwners = Set.of(
                "arena:dream_tatters_of_the_king_body",
                "arena:cherry_blossom_charm",
                "arena:golden_blossom_ring_ring",
                "arena:netherite_blossom_ring_ring",
                "arena:iron_sculk_ring_ring"
        );
        SourceCounterService.KillCounterUpdate kill = SourceCounterService.onPlayerKill(dynamic, killOwners, true, 1000);
        if (kill.tattersKing() != 1 || kill.cherryBlossom() != 1 || kill.sculk() != 1 || kill.fallenScythe() != 1) {
            throw new AssertionError("Bedrock kill counters failed: " + kill);
        }
        if (dynamic.getInt(SourceCounterService.CHERRY_BLOSSOM_RESET_AT, 0) != 1000 + (1800 * (1 + 1 + 3))) {
            throw new AssertionError("Blossom ring reset window was not applied");
        }
        if (!SourceCounterService.expireTimedCounters(dynamic, 1000 + (1800 * 6))) {
            throw new AssertionError("Cherry blossom timed counter did not expire");
        }
        if (dynamic.getInt(SourceCounterService.CHERRY_BLOSSOM_KILLS, -1) != 0) throw new AssertionError("Cherry blossom count not reset");

        boolean beltThreshold = false;
        for (int i = 0; i < 63; i++) beltThreshold = SourceCounterService.onBlockBroken(dynamic, 5000 + i);
        if (!beltThreshold || dynamic.getInt(SourceCounterService.BELT_BREAKER, 0) != 63) throw new AssertionError("Belt-breaker source threshold failed");
        SourceCounterService.resetUnequippedCounters(dynamic, Set.of());
        if (dynamic.getInt("triple_edged_hits", -1) != 0 || dynamic.getInt(SourceCounterService.SCULK_KILLS, -1) != 0) {
            throw new AssertionError("Unequipped counters were not reset");
        }
        SourceCounterService.onPlayerDeath(dynamic);
        if (dynamic.getInt(SourceCounterService.FALLEN_SCYTHE_KILLS, -1) != 0) throw new AssertionError("Fallen scythe death reset failed");

        Set<String> defensiveOwners = Set.of("arena:flesh_fnuckles_gauntlet", "arena:hero_shield_charm");
        if (SourceCounterService.onPlayerDamaged(dynamic, defensiveOwners, false) != 0) {
            throw new AssertionError("Environmental damage must not trigger defensive hit counters");
        }
        if (SourceCounterService.onPlayerDamaged(dynamic, defensiveOwners, true) != 0
                || SourceCounterService.onPlayerDamaged(dynamic, defensiveOwners, true) != 0) {
            throw new AssertionError("Defensive spikes triggered before the third incoming hit");
        }
        int reflectedDamage = SourceCounterService.onPlayerDamaged(dynamic, defensiveOwners, true);
        if (reflectedDamage != 11
                || dynamic.getInt("knuckles_reflect", -1) != 0
                || dynamic.getInt("heroshield", -1) != 0) {
            throw new AssertionError("Flesh Knuckles/Hero Shield third-hit retaliation failed: " + reflectedDamage);
        }
        Set<String> shrinkOwners = Set.of(SourceCounterService.SHRINK_IMPRESSIONS_BRACELET);
        if (SourceCounterService.onShrinkImpressionsHit(dynamic, shrinkOwners, false)
                || dynamic.getInt(SourceCounterService.SHRINK_IMPRESSIONS_HITS, 0) != 0) {
            throw new AssertionError("Shrink Impressions must ignore damage without a living attacker");
        }
        if (SourceCounterService.onShrinkImpressionsHit(dynamic, Set.of(), true)
                || dynamic.getInt(SourceCounterService.SHRINK_IMPRESSIONS_HITS, 0) != 0) {
            throw new AssertionError("Shrink Impressions must only count while equipped");
        }
        for (int hit = 1; hit <= 5; hit++) {
            if (SourceCounterService.onShrinkImpressionsHit(dynamic, shrinkOwners, true)) {
                throw new AssertionError("Shrink Impressions triggered before the sixth living-attacker hit");
            }
        }
        if (dynamic.getInt(SourceCounterService.SHRINK_IMPRESSIONS_HITS, 0) != 5
                || !SourceCounterService.onShrinkImpressionsHit(dynamic, shrinkOwners, true)
                || dynamic.getInt(SourceCounterService.SHRINK_IMPRESSIONS_HITS, -1) != 0) {
            throw new AssertionError("Shrink Impressions must grant its sixth-hit proc and reset its counter");
        }
        for (int hit = 1; hit <= 5; hit++) {
            if (SourceCounterService.onShrinkImpressionsHit(dynamic, shrinkOwners, true)) {
                throw new AssertionError("Shrink Impressions retriggered before a new six-hit cycle");
            }
        }
        if (!SourceCounterService.onShrinkImpressionsHit(dynamic, shrinkOwners, true)) {
            throw new AssertionError("Shrink Impressions failed to trigger on the next sixth-hit cycle");
        }

        SourceCounterService.onMomentumBlockBroken(dynamic, Set.of(SourceCounterService.MOMENTUM_AMULET), 8000);
        if (dynamic.getInt(SourceCounterService.MOMENTUM_AMULET, 0) != 1) throw new AssertionError("Momentum counter did not increment");
        if (SourceCounterService.expireMomentumCounter(dynamic, 8079)) throw new AssertionError("Momentum counter expired too early");
        if (!SourceCounterService.expireMomentumCounter(dynamic, 8080)
                || dynamic.getInt(SourceCounterService.MOMENTUM_AMULET, -1) != 0) {
            throw new AssertionError("Momentum counter did not expire at 80 ticks");
        }

        SourceCounterService.onBlockBroken(dynamic, 9000);
        if (SourceCounterService.expireBeltBreakerCounter(dynamic, 9239)) throw new AssertionError("Belt counter expired before 240 ticks");
        if (!SourceCounterService.expireBeltBreakerCounter(dynamic, 9240)
                || dynamic.getInt(SourceCounterService.BELT_BREAKER, -1) != 0) {
            throw new AssertionError("Belt counter did not expire at 240 ticks");
        }

        dynamic.setInt(SourceCounterService.NIGHT_COUNTER, 0);
        Set<String> nightTags = new HashSet<>();
        SourceCounterService.ConsumerTagAccess nightTagAccess = new SourceCounterService.ConsumerTagAccess() {
            @Override public void add(String tag) { nightTags.add(tag); }
            @Override public void remove(String tag) { nightTags.remove(tag); }
        };
        int nightCount = SourceCounterService.updateNightCounter(dynamic, nightTags, true, false, true, false, nightTagAccess);
        if (nightCount != 0) throw new AssertionError("Night counter updated before the 1,200-tick cadence");
        nightCount = SourceCounterService.updateNightCounter(dynamic, nightTags, true, false, true, true, nightTagAccess);
        if (nightCount != 1 || !nightTags.contains("arena:night_counted")) throw new AssertionError("Night counter/tag update failed");
        nightCount = SourceCounterService.updateNightCounter(dynamic, nightTags, true, false, true, true, nightTagAccess);
        if (nightCount != 1) throw new AssertionError("Night counter incremented more than once per night");
        SourceCounterService.updateNightCounter(dynamic, nightTags, true, false, false, false, nightTagAccess);
        if (nightTags.contains("arena:night_counted")) throw new AssertionError("Daytime did not clear the night-counted tag");
        nightCount = SourceCounterService.updateNightCounter(dynamic, nightTags, true, false, true, true, nightTagAccess);
        if (nightCount != 2) throw new AssertionError("Night counter failed to increment on a later night");
        if (SourceCounterService.updateNightCounter(dynamic, nightTags, true, true, true, true, nightTagAccess) != 0) {
            throw new AssertionError("Sleeping did not reset the nights-without-sleep counter");
        }
        if (nightTags.contains("arena:night_counted")) throw new AssertionError("Sleeping did not clear the night-counted tag");

        Set<String> offensiveTags = new HashSet<>();
        TaggedSourceDynamicPropertyStore offensiveStore = new TaggedSourceDynamicPropertyStore(
                () -> Set.copyOf(offensiveTags), offensiveTags::add, offensiveTags::remove);
        offensiveStore.setInt(SourceCounterService.TATTERS_KING_KILLS, 3);
        Set<String> offensiveOwners = Set.of(
                "arena:nefrite_edged_sword_talisman",
                "arena:complexion_afinity_bracelet_charm",
                "arena:doble_edged_charm",
                "arena:archaic_triple_edged_sword_archaiccharm",
                "arena:cherry_sword_charm",
                "arena:conscious_star_archaiccharm",
                "arena:demon_mask_face",
                "arena:dream_tatters_of_the_king_body"
        );
        SourceCounterService.OffensiveHitOutcome[] hitOutcomes = new SourceCounterService.OffensiveHitOutcome[12];
        for (int hit = 1; hit <= 11; hit++) {
            hitOutcomes[hit] = SourceCounterService.resolvePlayerHit(
                    offensiveStore, offensiveOwners, Set.copyOf(offensiveTags),
                    new SourceCounterService.ConsumerTagAccess() {
                        @Override public void add(String tag) { offensiveTags.add(tag); }
                        @Override public void remove(String tag) { offensiveTags.remove(tag); }
                    });
        }
        if (!hitOutcomes[1].tattersKing()) throw new AssertionError("Tatters King 3-kill hit bonus did not trigger");
        if (!hitOutcomes[7].edgedSword() || !hitOutcomes[7].complexion()) {
            throw new AssertionError("Nefrite/Complexion 7th-hit bonuses did not trigger");
        }
        if (!hitOutcomes[9].doubleEdged() || !hitOutcomes[9].cherrySword()) {
            throw new AssertionError("Double-edged/Cherry Sword 9th-hit bonuses did not trigger");
        }
        if (!hitOutcomes[10].tripleEdged()) throw new AssertionError("Triple-edged 10th-hit bonus did not trigger");
        if (!hitOutcomes[11].consciousStar() || !hitOutcomes[11].demonMask()) {
            throw new AssertionError("Conscious Star/Demon Mask 11th-hit bonuses did not trigger");
        }
        Map<String, Integer> expectedPostTriggerCounters = Map.of(
                "edged_hits", 4,
                "complexion_hits", 4,
                "doble_edged_hits", 2,
                "triple_edged_hits", 1,
                "cherry_sword_hits", 2,
                "conscious_hits", 0,
                "demon_mask_hits", 0,
                SourceCounterService.TATTERS_KING_KILLS, 0
        );
        for (Map.Entry<String, Integer> expected : expectedPostTriggerCounters.entrySet()) {
            if (offensiveStore.getInt(expected.getKey(), -1) != expected.getValue()) {
                throw new AssertionError("Source hit-counter restart semantics changed for "
                        + expected.getKey() + ": " + offensiveStore.getInt(expected.getKey(), -1));
            }
        }
        if (offensiveTags.contains("mask9_ready")) throw new AssertionError("Demon Mask ready tag was not consumed on activation");

        Set<String> bloodEmblemTags = new HashSet<>();
        TaggedSourceDynamicPropertyStore bloodEmblemStore = new TaggedSourceDynamicPropertyStore(
                () -> Set.copyOf(bloodEmblemTags), bloodEmblemTags::add, bloodEmblemTags::remove);
        SourceCounterService.ConsumerTagAccess bloodEmblemTagAccess =
                new SourceCounterService.ConsumerTagAccess() {
                    @Override public void add(String tag) { bloodEmblemTags.add(tag); }
                    @Override public void remove(String tag) { bloodEmblemTags.remove(tag); }
                };
        SourceCounterService.activateBloodEmblem(bloodEmblemStore, 100L, bloodEmblemTagAccess);
        if (!bloodEmblemTags.contains(SourceCounterService.BLOOD_EMBLEM_ACTIVE_TAG)
                || SourceCounterService.expireBloodEmblem(bloodEmblemStore, 159L, bloodEmblemTagAccess)) {
            throw new AssertionError("Bloodbound Emblem activated or expired at the wrong time");
        }
        if (!SourceCounterService.expireBloodEmblem(bloodEmblemStore, 160L, bloodEmblemTagAccess)
                || bloodEmblemTags.contains(SourceCounterService.BLOOD_EMBLEM_ACTIVE_TAG)
                || bloodEmblemStore.getNumber(SourceCounterService.BLOOD_EMBLEM_RESET_AT, -1) != -1) {
            throw new AssertionError("Bloodbound Emblem did not expire and clear its timer after 60 ticks");
        }

        KillAbilityCalculator.Outcome killAbilities = KillAbilityCalculator.calculate(Set.of(
                "arena:rhetoric_skull_talisman",
                "eu:bravery_ring_ring",
                "eu:rage_stone_amulet",
                "arena:marble_skull_charm",
                "arena:archaic_sacret_skull_archaiccharm",
                "twm:bloodbound_emblem_body",
                "arena:blossom_crown_head"
        ), true);
        if (killAbilities.effects().size() != 5
                || !killAbilities.activateBloodEmblem()
                || !killAbilities.regenerateNearbyNonMonsters()
                || !KillAbilityCalculator.calculate(Set.of("arena:marble_skull_charm"), true).buryNearbyMonsters()
                || killAbilities.effects().stream().noneMatch(effect ->
                        effect.effectId().equals("minecraft:poison")
                                && effect.durationTicks() == 80 && effect.amplifier() == 1)
                || killAbilities.effects().stream().noneMatch(effect ->
                        effect.effectId().equals("minecraft:strength")
                                && effect.durationTicks() == 140 && effect.amplifier() == 0)
                || killAbilities.effects().stream().noneMatch(effect ->
                        effect.effectId().equals("minecraft:levitation")
                                && effect.durationTicks() == 100 && effect.amplifier() == 0)
                || killAbilities.effects().stream().noneMatch(effect ->
                        effect.effectId().equals("minecraft:darkness")
                                && effect.durationTicks() == 200 && effect.amplifier() == 0)) {
            throw new AssertionError("Source kill-triggered accessory effects were not translated correctly");
        }
        KillAbilityCalculator.Outcome nonMonsterKill = KillAbilityCalculator.calculate(
                Set.of("eu:bravery_ring_ring"), false);
        if (!nonMonsterKill.effects().isEmpty()) {
            throw new AssertionError("Bravery Ring must only activate for monster kills");
        }
        if (!KillAbilityCalculator.calculate(Set.of("eu:rage_stone_amulet"), false).effects().stream()
                .anyMatch(effect -> effect.effectId().equals("minecraft:strength")
                        && effect.durationTicks() == 60)) {
            throw new AssertionError("Rage Stone kill ability was not preserved");
        }
        if (!KillAbilityCalculator.calculate(Set.of(), true).effects().isEmpty()) {
            throw new AssertionError("Unequipped kill abilities were incorrectly enabled");
        }

        KillAbilityCalculator.Outcome zombieSoul = KillAbilityCalculator.calculate(
                Set.of("arena:soul_taker_head"), true, false, "minecraft:zombie");
        KillAbilityCalculator.Outcome blazeSoul = KillAbilityCalculator.calculate(
                Set.of("arena:soul_taker_head"), true, false, "minecraft:blaze");
        KillAbilityCalculator.Outcome magmaSoul = KillAbilityCalculator.calculate(
                Set.of("arena:soul_taker_head"), true, false, "minecraft:magma_cube");
        KillAbilityCalculator.Outcome spiderSoul = KillAbilityCalculator.calculate(
                Set.of("arena:soul_taker_head"), true, false, "minecraft:cave_spider");
        KillAbilityCalculator.Outcome unequippedSoul = KillAbilityCalculator.calculate(
                Set.of(), true, false, "minecraft:zombie");
        KillAbilityCalculator.Outcome unsupportedSoul = KillAbilityCalculator.calculate(
                Set.of("arena:soul_taker_head"), true, false, "minecraft:creeper");
        if (zombieSoul.drops().size() != 1
                || !zombieSoul.drops().get(0).itemId().equals("arena:zombie_soul")
                || Math.abs(zombieSoul.drops().get(0).chance() - 0.10D) > 1.0e-9
                || blazeSoul.drops().size() != 1
                || !blazeSoul.drops().get(0).itemId().equals("arena:blaze_soul")
                || Math.abs(blazeSoul.drops().get(0).chance() - 0.05D) > 1.0e-9
                || magmaSoul.drops().size() != 1
                || !magmaSoul.drops().get(0).itemId().equals("arena:magma_soul")
                || spiderSoul.drops().size() != 1
                || !spiderSoul.drops().get(0).itemId().equals("arena:cave_spider_soul")
                || !unequippedSoul.drops().isEmpty()
                || !unsupportedSoul.drops().isEmpty()) {
            throw new AssertionError("Soul Taker source mappings, probabilities, or owner gating changed");
        }

        if (!KillExperienceCalculator.isSpecialEntityType("minecraft:evoker")
                || KillExperienceCalculator.isSpecialEntityType("minecraft:evocation_illager")
                || !KillExperienceCalculator.isSpecialEntityType("minecraft:elder_guardian")
                || !KillExperienceCalculator.isBruteEntityType("minecraft:piglin_brute")
                || !KillExperienceCalculator.isBruteEntityType("minecraft:ravager")
                || !KillExperienceCalculator.isBossEntityType("minecraft:wither")
                || !KillExperienceCalculator.isBossEntityType("minecraft:ender_dragon")
                || !KillExperienceCalculator.isBossEntityType("minecraft:warden")) {
            throw new AssertionError("Kill XP source-to-Java special/brute/boss entity mapping changed");
        }
        double passiveXp = KillExperienceCalculator.calculateBonus(
                Set.of("arena:iron_emerald_earring_earring"),
                true, false, false, false, false, false, false);
        double babyPassiveXp = KillExperienceCalculator.calculateBonus(
                Set.of("g:experience_amulet_amulet"),
                true, true, false, false, false, false, false);
        double babyUndeadXp = KillExperienceCalculator.calculateBonus(
                Set.of("g:experience_amulet_amulet"),
                false, true, true, false, false, false, false);
        double adultUndeadNonMonsterXp = KillExperienceCalculator.calculateBonus(
                Set.of("g:experience_amulet_amulet"),
                false, false, true, false, false, false, false);
        double adultUndeadMonsterXp = KillExperienceCalculator.calculateBonus(
                Set.of("g:experience_amulet_amulet"),
                true, false, true, true, false, false, false);
        double normalXp = KillExperienceCalculator.calculateBonus(
                Set.of("g:experience_amulet_amulet"),
                false, false, false, true, false, false, false);
        double specialXp = KillExperienceCalculator.calculateBonus(
                Set.of("g:experience_amulet_amulet"),
                false, false, false, true, true, false, false);
        double bruteXp = KillExperienceCalculator.calculateBonus(
                Set.of("g:experience_amulet_amulet"),
                false, false, false, true, false, true, false);
        double bossXp = KillExperienceCalculator.calculateBonus(
                Set.of("arena:archaic_arnold_archaiccharm"),
                false, false, false, true, false, false, true);
        double stackedXp = KillExperienceCalculator.calculateBonus(
                Set.of("g:experience_amulet_amulet", "arena:agustin_doll_doll"),
                true, false, false, false, false, false, false);
        if (Math.abs(passiveXp - 0.4D) > 1.0e-9
                || Math.abs(babyPassiveXp - 2.0D) > 1.0e-9
                || Math.abs(babyUndeadXp - 5.0D) > 1.0e-9
                || Math.abs(adultUndeadNonMonsterXp) > 1.0e-9
                || Math.abs(adultUndeadMonsterXp - 5.0D) > 1.0e-9
                || Math.abs(normalXp - 5.0D) > 1.0e-9
                || Math.abs(specialXp - 15.0D) > 1.0e-9
                || Math.abs(bruteXp - 100.0D) > 1.0e-9
                || Math.abs(bossXp - 500.0D) > 1.0e-9
                || Math.abs(stackedXp - 4.0D) > 1.0e-9) {
            throw new AssertionError("Source kill XP baby/undead tiers, precedence or accessory stacking changed");
        }
        Set<String> xpState = new HashSet<>();
        TaggedSourceDynamicPropertyStore xpStore = new TaggedSourceDynamicPropertyStore(
                () -> xpState, xpState::add, xpState::remove);
        if (SourceCounterService.accrueExperienceBonus(xpStore, 0.4D) != 0
                || SourceCounterService.accrueExperienceBonus(xpStore, 0.4D) != 0
                || SourceCounterService.accrueExperienceBonus(xpStore, 0.4D) != 1
                || Math.abs(xpStore.getNumber("archaism:xp_bonus_remainder", 0.0D) - 0.2D) > 1.0e-9) {
            throw new AssertionError("Fractional source XP bonuses must accumulate without being discarded");
        }

        KillAbilityCalculator.Outcome heroRing = KillAbilityCalculator.calculate(
                Set.of("eu:hero_ring_ring"), false, true);
        KillAbilityCalculator.Outcome heroRingWrongTarget = KillAbilityCalculator.calculate(
                Set.of("eu:hero_ring_ring"), false, false);
        KillAbilityCalculator.Outcome sacredSkull = KillAbilityCalculator.calculate(
                Set.of("arena:archaic_sacret_skull_archaiccharm"), false, false);
        if (heroRing.effects().stream().noneMatch(effect ->
                    effect.effectId().equals("minecraft:hero_of_the_village")
                            && effect.durationTicks() == 200)
                || !heroRingWrongTarget.effects().isEmpty()
                || !sacredSkull.activateSkullKill()) {
            throw new AssertionError("Hero Ring illager trigger or Sacred Skull stored kill state was not preserved");
        }

        boolean rejected = false;
        try { AccessoryRegistry.builder().register(ring).register(ring); }
        catch (IllegalStateException expected) { rejected = true; }
        if (!rejected) throw new AssertionError("Duplicate source item ID was not rejected");
        System.out.println("Core smoke tests passed; sourceIds=" + generated.size() + ", javaItems=" + generated.mappedJavaItemCount() + ", slots=" + AccessorySlot.values().length);
    }
}
