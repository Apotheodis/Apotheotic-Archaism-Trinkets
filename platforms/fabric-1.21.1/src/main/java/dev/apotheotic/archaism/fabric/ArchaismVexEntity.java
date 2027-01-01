package dev.apotheotic.archaism.fabric;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.VexEntity;
import net.minecraft.world.World;

/** Vex runtime preserving source-defined incoming damage scaling. */
final class ArchaismVexEntity extends VexEntity {
    private float incomingDamageMultiplier = 1.0F;

    ArchaismVexEntity(World world) {
        super(EntityType.VEX, world);
    }

    void setIncomingDamageMultiplier(double multiplier) {
        incomingDamageMultiplier = (float) Math.max(0.0D, Math.min(1.0D, multiplier));
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        return super.damage(source, amount * incomingDamageMultiplier);
    }
}
