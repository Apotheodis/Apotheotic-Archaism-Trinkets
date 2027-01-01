package dev.apotheotic.archaism.fabric;

import dev.apotheotic.archaism.common.combat.HydraFireballCalculator;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.GameRules;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Source-motion adapter for hydra:fire_ball.
 *
 * It deliberately retains EntityType.FIREBALL so vanilla client rendering and
 * projectile tracking work without a new renderer or registry entry.
 */
final class HydraFireballEntity extends FireballEntity {
    HydraFireballEntity(World world, LivingEntity owner, Vec3d direction) {
        super(world, owner, Vec3d.ZERO, HydraFireballCalculator.EXPLOSION_POWER);
        Vec3d look = direction.normalize();
        setVelocity(look.multiply(HydraFireballCalculator.PROJECTILE_SPEED));
        Vec3d origin = owner.getCameraPosVec(1.0F).add(
                look.multiply(HydraFireballCalculator.FORWARD_OFFSET));
        setPosition(origin.x, origin.y, origin.z);
    }

    @Override
    public EntityDimensions getDimensions(EntityPose pose) {
        return EntityDimensions.fixed(
                (float) HydraFireballCalculator.COLLISION_WIDTH,
                (float) HydraFireballCalculator.COLLISION_HEIGHT);
    }

    @Override
    protected void onCollision(HitResult hitResult) {
        if (getWorld().isClient) return;
        if (hitResult instanceof EntityHitResult entityHitResult) {
            entityHitResult.getEntity().setOnFireFor(HydraFireballCalculator.ON_HIT_FIRE_SECONDS);
        }
        boolean mobGriefing = getWorld().getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING);
        getWorld().createExplosion(this, getX(), getY(), getZ(),
                HydraFireballCalculator.EXPLOSION_POWER,
                HydraFireballCalculator.shouldCreateFire(mobGriefing),
                HydraFireballCalculator.shouldBreakBlocks(mobGriefing)
                        ? World.ExplosionSourceType.MOB : World.ExplosionSourceType.NONE);
        discard();
    }

    @Override
    protected float getDrag() {
        return (float) HydraFireballCalculator.INERTIA;
    }

    @Override
    protected float getDragInWater() {
        return (float) HydraFireballCalculator.LIQUID_INERTIA;
    }

    @Override
    public void tick() {
        super.tick();
        if (!getWorld().isClient && !isRemoved()) {
            Vec3d velocity = getVelocity();
            setVelocity(velocity.x, velocity.y - HydraFireballCalculator.GRAVITY, velocity.z);
        }
    }
}
