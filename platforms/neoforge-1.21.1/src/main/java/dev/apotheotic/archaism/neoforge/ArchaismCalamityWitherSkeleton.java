package dev.apotheotic.archaism.neoforge;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.level.Level;

/** Wither Skeleton runtime preserving the source Calamity damage sensor. */
final class ArchaismCalamityWitherSkeleton extends WitherSkeleton {
    ArchaismCalamityWitherSkeleton(Level level) {
        super(EntityType.WITHER_SKELETON, level);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, amount * 0.4F);
    }
}
