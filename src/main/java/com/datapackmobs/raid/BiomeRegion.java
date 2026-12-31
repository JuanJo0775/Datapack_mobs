package com.datapackmobs.raid;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/**
 * Clasificación estable de la región de una incursión.
 *
 * <p>Separa la clasificación del bioma principal de las condiciones ambientales
 * adicionales. No son mutuamente excluyentes: una aldea puede estar en un
 * bioma frío y cerca de una costa al mismo tiempo.
 *
 * <p>La detección usa el bioma del centro de la incursión o una zona
 * representativa para evitar que la composición cambie de forma inconsistente
 * cuando la incursión está en el límite entre dos biomas.
 */
public final class BiomeRegion {

    private BiomeRegion() {
    }

    /**
     * Clasifica la región de una posición en el mundo.
     *
     * @param pLevel nivel del mundo
     * @param pPos   posición de referencia (centro de la incursión o zona representativa)
     * @return RegionType estable para la zona
     */
    public static RegionType classify(Level pLevel, BlockPos pPos) {
        Biome biome = pLevel.getBiome(pPos.getX(), pPos.getY(), pPos.getZ()).value();
        float temperature = biome.getBaseTemperature();
        boolean hasPrecipitation = biome.hasPrecipitation();

        // Desierto: temperatura alta, sin precipitación.
        if (temperature > 1.0F && !hasPrecipitation) {
            return RegionType.DESERT;
        }

        // Frío: temperatura baja.
        if (temperature <= 0.2F) {
            return RegionType.COLD;
        }

        // Costero: detectar agua cercana.
        if (isNearWater(pLevel, pPos)) {
            return RegionType.COASTAL;
        }

        // Templado por defecto.
        return RegionType.TEMPERATE;
    }

    /**
     * Detecta si hay agua cerca de la posición (costa, río, océano).
     */
    private static boolean isNearWater(Level pLevel, BlockPos pPos) {
        // Búsqueda limitada en un radio de 16 bloques horizontales.
        for (int dx = -16; dx <= 16; dx += 4) {
            for (int dz = -16; dz <= 16; dz += 4) {
                BlockPos checkPos = pPos.offset(dx, 0, dz);
                if (pLevel.getFluidState(checkPos).isSource()
                    || pLevel.getFluidState(checkPos.below()).isSource()) {
                    return true;
                }
            }
        }
        return false;
    }
}
