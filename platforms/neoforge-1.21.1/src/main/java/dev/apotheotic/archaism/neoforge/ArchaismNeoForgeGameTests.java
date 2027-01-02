package dev.apotheotic.archaism.neoforge;

import dev.apotheotic.archaism.common.combat.EvasionCalculator;
import dev.apotheotic.archaism.common.combat.VictimHitAbilityCalculator;
import dev.apotheotic.archaism.common.state.SourceCounterService;
import dev.apotheotic.archaism.common.state.TaggedSourceDynamicPropertyStore;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Source-backed common gameplay checks executed by Minecraft's GameTest server. */
@GameTestHolder("archaism_trinkets")
@PrefixGameTestTemplate(false)
public final class ArchaismNeoForgeGameTests {
    @GameTest(template = "empty", templateNamespace = "archaism_trinkets")
    public static void sourceGameplayRules(GameTestHelper helper) {
        verifySourceGameplayRules();
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = "archaism_trinkets")
    public static void ambarTotemDamageEvent(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.addTag("new:ambar_totem_charm");
        player.hurt(player.damageSources().magic(), 1.0F);
        var healthBoost = player.getEffect(MobEffects.HEALTH_BOOST);
        require(healthBoost != null && healthBoost.getAmplifier() == 1
                && healthBoost.getDuration() > 0,
                "Ambar Totem did not apply Health Boost II through the damage event");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = "archaism_trinkets")
    public static void hydraFireballReflectsWhenDamaged(GameTestHelper helper) {
        var level = helper.getLevel();
        ServerPlayer originalOwner = helper.makeMockServerPlayerInLevel();
        ServerPlayer attacker = helper.makeMockServerPlayerInLevel();
        HydraFireballEntity fireball = new HydraFireballEntity(
                level, originalOwner, new Vec3(0.0D, 1.0D, 0.0D));
        require(level.addFreshEntity(fireball), "Hydra Fireball did not spawn");
        Vec3 initialVelocity = fireball.getDeltaMovement();
        DamageSource source = level.damageSources().playerAttack(attacker);
        require(fireball.hurt(source, 1.0F), "Hydra Fireball rejected player damage");
        require(fireball.getOwner() == attacker, "Hydra Fireball did not transfer ownership to its attacker");
        require(fireball.getDeltaMovement().subtract(initialVelocity).lengthSqr() > 1.0E-6,
                "Hydra Fireball velocity did not change after being struck");
        helper.succeed();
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
