package dev.apotheotic.archaism.fabric;

import dev.apotheotic.archaism.common.combat.EvasionCalculator;
import dev.apotheotic.archaism.common.combat.VictimHitAbilityCalculator;
import dev.apotheotic.archaism.common.state.SourceCounterService;
import dev.apotheotic.archaism.common.state.TaggedSourceDynamicPropertyStore;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.GameMode;
import net.minecraft.util.math.Vec3d;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Source-backed common gameplay checks executed by Minecraft's GameTest server. */
public final class ArchaismFabricGameTests implements FabricGameTest {
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE)
    public void sourceGameplayRules(TestContext context) {
        verifySourceGameplayRules();
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE)
    public void ambarTotemDamageEvent(TestContext context) {
        ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();
        player.changeGameMode(GameMode.SURVIVAL);
        player.addCommandTag("new:ambar_totem_charm");
        player.damage(player.getDamageSources().magic(), 1.0F);
        var healthBoost = player.getStatusEffect(StatusEffects.HEALTH_BOOST);
        require(healthBoost != null && healthBoost.getAmplifier() == 1
                && healthBoost.getDuration() > 0,
                "Ambar Totem did not apply Health Boost II through the damage event");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE)
    public void hydraFireballReflectsWhenDamaged(TestContext context) {
        ServerPlayerEntity originalOwner = context.createMockCreativeServerPlayerInWorld();
        ServerPlayerEntity attacker = context.createMockCreativeServerPlayerInWorld();
        HydraFireballEntity fireball = new HydraFireballEntity(
                context.getWorld(), originalOwner, new Vec3d(0.0D, 1.0D, 0.0D));
        require(context.getWorld().spawnEntity(fireball), "Hydra Fireball did not spawn");
        Vec3d initialVelocity = fireball.getVelocity();
        DamageSource source = attacker.getDamageSources().playerAttack(attacker);
        require(fireball.damage(source, 1.0F), "Hydra Fireball rejected player damage");
        require(fireball.getOwner() == attacker, "Hydra Fireball did not transfer ownership to its attacker");
        require(fireball.getVelocity().subtract(initialVelocity).lengthSquared() > 1.0E-6,
                "Hydra Fireball velocity did not change after being struck");
        context.complete();
    }

    private static void verifySourceGameplayRules() {
        Set<String> evasionOwners = Set.of(
                "arena:black_belt_body", "arena:deformed_cross_talisman",
                "twm:strong_ender_ring_witherring", "twm:strong_ender_ring_witherringdown",
                "arena:rune_of_clarity_rune", "arena:rune_of_clarity_runedown");
        EvasionCalculator.Outcome evasion = EvasionCalculator.calculate(
                evasionOwners, List.of(), 20.0D, EvasionCalculator.DamageCause.OTHER, 53);
        require(evasion.evasionChancePercent() == 53 && evasion.randomTeleport()
                && evasion.refundIncomingDamage(), "53% evasion boundary did not resolve");

        EvasionCalculator.Outcome witherMask = EvasionCalculator.calculate(
                Set.of("arena:wither_mask_face"), List.of(), 30.0D,
                EvasionCalculator.DamageCause.PROJECTILE, 100, 10.0D);
        require(witherMask.witherMaskProjectileRefund() && witherMask.refundIncomingDamage(),
                "Wither Mask projectile-health boundary did not resolve");

        require(VictimHitAbilityCalculator.calculate(
                Set.of("new:ambar_totem_charm"), false).grantHealthBoost(),
                "Optional Ambar Totem owner did not grant its victim-hit ability");

        Set<String> dynamicTags = new HashSet<>();
        TaggedSourceDynamicPropertyStore store = new TaggedSourceDynamicPropertyStore(
                () -> dynamicTags, dynamicTags::add, dynamicTags::remove);
        Set<String> shrinkOwner = Set.of(SourceCounterService.SHRINK_IMPRESSIONS_BRACELET);
        for (int hit = 1; hit <= 5; hit++) {
            require(!SourceCounterService.onShrinkImpressionsHit(store, shrinkOwner, true),
                    "Shrink Impressions triggered before hit six");
        }
        require(SourceCounterService.onShrinkImpressionsHit(store, shrinkOwner, true),
                "Shrink Impressions did not trigger on hit six");
        require(store.getInt(SourceCounterService.SHRINK_IMPRESSIONS_HITS, -1) == 0,
                "Shrink Impressions counter did not reset after activation");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
