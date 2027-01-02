package dev.apotheotic.archaism.neoforge;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.level.Level;

/** Runtime fallback for Bedrock arena:parched on Java 1.21.1. */
final class ArchaismParchedSkeleton extends Skeleton {
    ArchaismParchedSkeleton(Level level) {
        super(EntityType.SKELETON, level);
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }
}
