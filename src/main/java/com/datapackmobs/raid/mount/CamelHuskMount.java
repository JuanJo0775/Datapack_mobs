package com.datapackmobs.raid.mount;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;

/**
 * Montura de tipo camel husk con jinete (husk montado), exclusiva de regiones desérticas
 * (spec §14.5.1). Extiende {@link BaseRaiderMount}.
 */
public class CamelHuskMount extends BaseRaiderMount {

    public CamelHuskMount(EntityType<? extends Raider> pType, Level pLevel) {
        super(pType, pLevel);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 28.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.28D);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.CAMEL_HUSK_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource pSource) {
        return SoundEvents.CAMEL_HUSK_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CAMEL_HUSK_DEATH;
    }
}