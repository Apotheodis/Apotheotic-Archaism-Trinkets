package dev.apotheotic.archaism.fabric;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.world.World;

/** Wither Skeleton runtime preserving the source Calamity damage sensor. */
final class ArchaismCalamityWitherSkeleton extends WitherSkeletonEntity {
    ArchaismCalamityWitherSkeleton(World world) {
        super(EntityType.WITHER_SKELETON, world);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        return super.damage(source, amount * 0.4F);
    }
}
