package com.datapackmobs.raid;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.raid.Raider;

/**
 * Fachada de sustitución de tipos vanilla de raider por monstruos custom.
 * Mantiene el punto de entrada consultado por el mixin de {@code Raid}.
 */
public final class RaidMobRegistry {

    private RaidMobRegistry() {
    }

    /**
     * Obtiene el EntityType custom que reemplaza al tipo vanilla indicado según el bioma,
     * las condiciones ambientales, la oleada actual, el nivel de incursión (omen) y el RNG
     * de la raid.
     */
    public static EntityType<? extends Raider> getReplacement(
        EntityType<?> pVanillaType,
        int pWave,
        RaidEnvironment pEnvironment,
        int pOmenLevel,
        RandomSource pRandom
    ) {
        return RaidWaveComposition.pickReplacement(pVanillaType, pWave, pEnvironment, pOmenLevel, pRandom);
    }

    /**
     * Descripción del papel del tipo vanilla dentro de la oleada.
     */
    public static String describeVanillaRole(EntityType<?> pType) {
        return EntityType.getKey(pType).toString();
    }
}
