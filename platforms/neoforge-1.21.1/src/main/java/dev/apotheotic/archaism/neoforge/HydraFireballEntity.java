package dev.apotheotic.archaism.neoforge;

import dev.apotheotic.archaism.common.combat.HydraFireballCalculator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Source-motion adapter for hydra:fire_ball.
 *
 * It deliberately retains EntityType.FIREBALL so vanilla client rendering and
 * projectile tracking work without a new renderer or registry entry.
 */
final class HydraFireballEntity extends LargeFireball {
    HydraFireballEntity(ServerLevel level, LivingEntity owner, Vec3 direction) {
        super(level, owner, Vec3.ZERO, HydraFireballCalculator.EXPLOSION_POWER);
        Vec3 look = direction.normalize();
        setDeltaMovement(look.scale(HydraFireballCalculator.PROJECTILE_SPEED));
        Vec3 origin = owner.getEyePosition().add(look.scale(HydraFireballCalculator.FORWARD_OFFSET));
        setPos(origin.x, origin.y, origin.z);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.fixed(
                (float) HydraFireballCalculator.COLLISION_WIDTH,
                (float) HydraFireballCalculator.COLLISION_HEIGHT);
    }

    @Override
    protected void onHit(HitResult hitResult) {
        if (level().isClientSide) return;
        if (hitResult instanceof EntityHitResult entityHitResult) {
            entityHitResult.getEntity().igniteForSeconds(
                    (float) HydraFireballCalculator.ON_HIT_FIRE_SECONDS);
        }
        boolean mobGriefing = level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        level().explode(this, getX(), getY(), getZ(),
                HydraFireballCalculator.EXPLOSION_POWER,
                HydraFireballCalculator.shouldCreateFire(mobGriefing),
                HydraFireballCalculator.shouldBreakBlocks(mobGriefing)
                        ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
        discard();
    }

    @Override
    protected float getInertia() {
        return (float) HydraFireballCalculator.INERTIA;
    }

    @Override
    protected float getLiquidInertia() {
        return (float) HydraFireballCalculator.LIQUID_INERTIA;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && !isRemoved()) {
            Vec3 velocity = getDeltaMovement();
            setDeltaMovement(velocity.x, velocity.y - HydraFireballCalculator.GRAVITY, velocity.z);
        }
    }
}
