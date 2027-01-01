package com.datapackmobs.raid.mount;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;

/**
 * Montura de tipo oveja para el "sheep jockey" <b>personalizado</b> (no existe como jockey
 * natural en Java Edition; es una mecánica propia, spec §14.6). Puede aparecer en cualquier
 * bioma con menor probabilidad que el chicken jockey.
 */
public class SheepMount extends BaseRaiderMount {

    public SheepMount(EntityType<? extends Raider> pType, Level pLevel) {
        super(pType, pLevel);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 10.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.25D);
    }
}