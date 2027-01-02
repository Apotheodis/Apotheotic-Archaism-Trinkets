package dev.apotheotic.archaism.fabric;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.goal.BowAttackGoal;
import net.minecraft.entity.mob.StrayEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.world.World;

/** Native-entity fallback with source-configurable ranged combat for STRAY. */
final class ArchaismStray extends StrayEntity {
    ArchaismStray(World world) {
        super(EntityType.STRAY, world);
    }

    void configureRangedGoal(int intervalTicks, double radius) {
        equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        updateAttackType();
        goalSelector.clear(goal -> goal instanceof BowAttackGoal<?>);
        goalSelector.add(4, new BowAttackGoal<>(this, 1.0D, intervalTicks, (float) radius));
    }
}
