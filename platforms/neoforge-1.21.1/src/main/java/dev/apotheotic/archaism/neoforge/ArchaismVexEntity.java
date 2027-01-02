package dev.apotheotic.archaism.neoforge;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.level.Level;

/** Vex runtime preserving source-defined incoming damage scaling. */
final class ArchaismVexEntity extends Vex {
    private float incomingDamageMultiplier = 1.0F;

    ArchaismVexEntity(Level level) {
        super(EntityType.VEX, level);
    }

    void setIncomingDamageMultiplier(double multiplier) {
        incomingDamageMultiplier = (float) Math.max(0.0D, Math.min(1.0D, multiplier));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, amount * incomingDamageMultiplier);
    }
}
