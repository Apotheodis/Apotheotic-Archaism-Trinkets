package dev.apotheotic.archaism.fabric;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.goal.BowAttackGoal;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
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

    void configureRangedGoal(int intervalTicks, double radius) {
        equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        updateAttackType();
        goalSelector.clear(goal -> goal instanceof BowAttackGoal<?>);
        goalSelector.add(4, new BowAttackGoal<>(this, 1.0D, intervalTicks, (float) radius));
    }
}
