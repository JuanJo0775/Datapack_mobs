package com.datapackmobs.raid;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

/**
 * Clasificación estable del entorno de una incursión.
 *
 * <p>Se consulta el bioma y el entorno de un único punto de referencia: el
 * centro de la incursión ({@code Raid.getCenter()}). Usar un punto fijo evita
 * que la composición cambie de forma inconsistente cuando la incursión está
 * en el límite entre dos biomas o cuando las oleadas aparecen en posiciones
 * distintas alrededor del centro.
 *
 * <p>El bioma principal y las condiciones ambientales (agua/costa, lava) no son
 * mutuamente excluyentes.
 */
public final class BiomeRegion {

    private static final int WATER_SCAN_RADIUS = 16;
    private static final int LAVA_SCAN_RADIUS = 12;
    private static final int WATER_HORIZONTAL_STEP = 4;
    private static final int LAVA_HORIZONTAL_STEP = 4;

    private BiomeRegion() {
    }

    /**
     * Clasifica el entorno completo de una incursión usando {@code pReference}
     * como punto estable (normalmente el centro de la raid).
     *
     * @param pLevel     nivel del mundo
     * @param pReference posición de referencia (centro de la incursión)
     * @return entorno de la incursión (bioma principal + condiciones ambientales)
     */
    public static RaidEnvironment classify(Level pLevel, BlockPos pReference) {
        Holder<Biome> holder = pLevel.getBiome(pReference);
        RegionType primary = classifyPrimary(holder);
        // Ahogados solo por costa/mar real (océano/playa/río), no por lagos o charcos menores.
        boolean nearWater = isCoastalOrRiver(pLevel, pReference);
        boolean nearLava = hasFluidNear(pLevel, pReference, FluidTags.LAVA, LAVA_SCAN_RADIUS, LAVA_HORIZONTAL_STEP);
        return new RaidEnvironment(primary, nearWater, nearLava);
    }

    /** Offsets (x,z) para muestrear biomas alrededor del centro (radio ~16-24 bloques). */
    private static final int[][] COASTAL_SAMPLE_OFFSETS = {
        {0, 0}, {24, 0}, {-24, 0}, {0, 24}, {0, -24}, {16, 16}, {-16, -16}, {16, -16}, {-16, 16}
    };

    /**
     * Costa/mar real: el bioma del centro o de los alrededores es {@code is_ocean},
     * {@code is_beach} o {@code is_river}. Excluye lagos/charcos menores (que no están en
     * esos biomas), igual que vanilla: los ahogados solo aparecen de forma natural en
     * océano y río, no en un lago pequeño del interior.
     */
    private static boolean isCoastalOrRiver(Level pLevel, BlockPos pCenter) {
        for (int[] offset : COASTAL_SAMPLE_OFFSETS) {
            Holder<Biome> biome = pLevel.getBiome(pCenter.offset(offset[0], 0, offset[1]));
            if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH) || biome.is(BiomeTags.IS_RIVER)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Clasifica solo el bioma principal del punto indicado.
     */
    public static RegionType classifyPrimary(Level pLevel, BlockPos pPos) {
        return classifyPrimary(pLevel.getBiome(pPos));
    }

    private static RegionType classifyPrimary(Holder<Biome> pHolder) {
        Optional<ResourceKey<Biome>> key = pHolder.unwrapKey();
        if (key.isPresent()) {
            RegionType byKey = classifyByKey(key.get());
            if (byKey != null) {
                return byKey;
            }
        }

        // Respaldo para biomas de mods o no listados: temperatura y precipitación.
        Biome biome = pHolder.value();
        float temperature = biome.getBaseTemperature();
        boolean hasPrecipitation = biome.hasPrecipitation();
        if (temperature >= 1.0F && !hasPrecipitation) {
            return RegionType.DESERT;
        }
        if (temperature <= 0.2F) {
            return RegionType.COLD;
        }
        return RegionType.TEMPERATE;
    }

    private static RegionType classifyByKey(ResourceKey<Biome> pKey) {
        if (isAnyOf(
            pKey,
            Biomes.DESERT,
            Biomes.BADLANDS,
            Biomes.ERODED_BADLANDS,
            Biomes.WOODED_BADLANDS,
            Biomes.SAVANNA,
            Biomes.SAVANNA_PLATEAU,
            Biomes.WINDSWEPT_SAVANNA
        )) {
            return RegionType.DESERT;
        }
        if (isAnyOf(
            pKey,
            Biomes.SNOWY_PLAINS,
            Biomes.ICE_SPIKES,
            Biomes.SNOWY_TAIGA,
            Biomes.SNOWY_SLOPES,
            Biomes.SNOWY_BEACH,
            Biomes.FROZEN_RIVER,
            Biomes.FROZEN_OCEAN,
            Biomes.DEEP_FROZEN_OCEAN,
            Biomes.COLD_OCEAN,
            Biomes.DEEP_COLD_OCEAN,
            Biomes.TAIGA,
            Biomes.OLD_GROWTH_PINE_TAIGA,
            Biomes.OLD_GROWTH_SPRUCE_TAIGA,
            Biomes.GROVE,
            Biomes.FROZEN_PEAKS,
            Biomes.JAGGED_PEAKS
        )) {
            return RegionType.COLD;
        }
        return null;
    }

    private static boolean isAnyOf(ResourceKey<Biome> pKey, ResourceKey<Biome>... pCandidates) {
        for (ResourceKey<Biome> candidate : pCandidates) {
            if (pKey.equals(candidate)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Busca fluido del tipo indicado alrededor de la referencia. Se comprueban
     * varios niveles verticales porque el centro de la raid puede estar en la
     * superficie y el agua/lava en la columna adyacente o un bloque por debajo.
     */
    private static boolean hasFluidNear(
        Level pLevel,
        BlockPos pReference,
        TagKey<Fluid> pFluidTag,
        int pHorizontalRadius,
        int pStep
    ) {
        for (int dy = -3; dy <= 2; dy++) {
            for (int dx = -pHorizontalRadius; dx <= pHorizontalRadius; dx += pStep) {
                for (int dz = -pHorizontalRadius; dz <= pHorizontalRadius; dz += pStep) {
                    BlockPos checkPos = pReference.offset(dx, dy, dz);
                    FluidState state = pLevel.getFluidState(checkPos);
                    if (!state.isEmpty() && state.is(pFluidTag)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
