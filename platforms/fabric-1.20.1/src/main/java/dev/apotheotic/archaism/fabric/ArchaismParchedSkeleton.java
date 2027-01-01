package dev.apotheotic.archaism.fabric;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.world.World;

/** Runtime fallback for Bedrock arena:parched on Java 1.20.1. */
final class ArchaismParchedSkeleton extends SkeletonEntity {
    ArchaismParchedSkeleton(World world) {
        super(EntityType.SKELETON, world);
    }

    @Override
    protected boolean isAffectedByDaylight() {
        return false;
    }
}
