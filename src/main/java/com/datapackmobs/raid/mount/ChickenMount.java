package com.datapackmobs.raid.mount;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;

/**
 * Montura de tipo pollo para el "chicken jockey" de incursión (jinete bebé/no muerto sobre
 * pollo). Aparece en cualquier bioma (spec §14.5.5). Extiende {@link BaseRaiderMount}; su
 * Jinete se registra como raider independiente en la misma oleada.
 */
public class ChickenMount extends BaseRaiderMount {

    public ChickenMount(EntityType<? extends Raider> pType, Level pLevel) {
        super(pType, pLevel);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 8.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.30D);
    }
}