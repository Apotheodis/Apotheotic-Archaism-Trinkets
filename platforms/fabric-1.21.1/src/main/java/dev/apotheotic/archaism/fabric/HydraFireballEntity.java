package dev.apotheotic.archaism.fabric;

import dev.apotheotic.archaism.common.combat.HydraFireballCalculator;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.FireballEntity;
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
        super(world, owner, 0.0D, 0.0D, 0.0D, HydraFireballCalculator.EXPLOSION_POWER);
        setVelocity(direction.multiply(HydraFireballCalculator.PROJECTILE_SPEED));
        Vec3d origin = owner.getCameraPosVec(1.0F);
        setPosition(origin.x, origin.y, origin.z);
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
