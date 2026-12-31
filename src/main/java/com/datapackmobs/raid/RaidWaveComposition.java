package com.datapackmobs.raid;

import com.datapackmobs.raid.monster.CreeperLikeRaider;
import com.datapackmobs.raid.monster.DrownedLikeRaider;
import com.datapackmobs.raid.monster.SkeletonLikeRaider;
import com.datapackmobs.raid.monster.SlimeLikeRaider;
import com.datapackmobs.raid.monster.SpiderLikeRaider;
import com.datapackmobs.raid.monster.ZombieLikeRaider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * Tablas de composición de oleadas por bioma y etapa.
 *
 * <p>Devuelve solo entidades {@link EntityType} que extienden {@link Raider}
 * (nunca Illagers vanilla: Pillager, Vindicator, Evoker, Witch, Ravager).
 *
 * <p>La composición varía según región y etapa de oleada, con progresión
 * de dificultad y equipamiento.
 */
public final class RaidWaveComposition {

    private RaidWaveComposition() {
    }

    /**
     * Selecciona las entidades para una oleada dada la etapa y región.
     *
     * @param pWaveStage  etapa actual de la oleada (1 = inicial, 2 = intermedia, 3 = avanzada, 4+ = final)
     * @param pRegion     región principal del bioma
     * @param pNearWater  true si la incursión está cerca de agua/costa
     * @param pNearLava   true si hay lava cerca (solo relevante si hay condiciones apropiadas)
     * @return lista de EntityType custom para los miembros de esta oleada
     */
    public static java.util.List<EntityType<? extends Raider>> selectWaveEntities(
        int pWaveStage,
        RegionType pRegion,
        boolean pNearWater,
        boolean pNearLava
    ) {
        java.util.List<EntityType<? extends Raider>> entities = new java.util.ArrayList<>();

        // Número base de miembros según etapa.
        int baseCount = switch (pWaveStage) {
            case 1 -> 4;
            case 2 -> 6;
            case 3 -> 8;
            default -> 10;
        };

        // Seleccionar entidades según región y etapa.
        for (int i = 0; i < baseCount; i++) {
            EntityType<? extends Raider> type = selectEntity(pWaveStage, pRegion, pNearWater, pNearLava, i);
            if (type != null) {
                entities.add(type);
            }
        }

        return entities;
    }

    private static EntityType<? extends Raider> selectEntity(
        int pWaveStage,
        RegionType pRegion,
        boolean pNearWater,
        boolean pNearLava,
        int pIndex
    ) {
        switch (pRegion) {
            case DESERT:
                return selectDesert(pWaveStage, pIndex);
            case TEMPERATE:
                return selectTemperate(pWaveStage, pIndex);
            case COLD:
                return selectCold(pWaveStage, pIndex);
            case COASTAL:
                return selectCoastal(pWaveStage, pIndex, pNearWater);
            default:
                return selectTemperate(pWaveStage, pIndex);
        }
    }

    private static EntityType<? extends Raider> selectDesert(int pWaveStage, int pIndex) {
        if (pIndex % 5 == 0 && pWaveStage >= 2) {
            // Camello husk jockey (montura especial desértica) en etapas avanzadas.
            return ModEntities.ZOMBIE_LIKE_RAIDER; // Placeholder: se usará JockeyMount para camello husk
        }
        return switch (pWaveStage) {
            case 1 -> ModEntities.ZOMBIE_LIKE_RAIDER;
            case 2 -> ModEntities.SKELETON_LIKE_RAIDER;
            case 3 -> ModEntities.ZOMBIE_LIKE_RAIDER;
            default -> ModEntities.SKELETON_LIKE_RAIDER;
        };
    }

    private static EntityType<? extends Raider> selectTemperate(int pWaveStage, int pIndex) {
        return switch (pWaveStage) {
            case 1 -> (pIndex % 3 == 0) ? ModEntities.CREEPER_LIKE_RAIDER
                : (pIndex % 3 == 1) ? ModEntities.SKELETON_LIKE_RAIDER
                : ModEntities.ZOMBIE_LIKE_RAIDER;
            case 2 -> (pIndex % 3 == 0) ? ModEntities.SKELETON_LIKE_RAIDER
                : (pIndex % 3 == 1) ? ModEntities.SPIDER_LIKE_RAIDER
                : ModEntities.ZOMBIE_LIKE_RAIDER;
            case 3 -> (pIndex % 3 == 0) ? ModEntities.SPIDER_LIKE_RAIDER
                : (pIndex % 3 == 1) ? ModEntities.SKELETON_LIKE_RAIDER
                : ModEntities.CREEPER_LIKE_RAIDER;
            default -> ModEntities.ZOMBIE_LIKE_RAIDER;
        };
    }

    private static EntityType<? extends Raider> selectCold(int pWaveStage, int pIndex) {
        return switch (pWaveStage) {
            case 1 -> ModEntities.ZOMBIE_LIKE_RAIDER;
            case 2 -> ModEntities.SKELETON_LIKE_RAIDER;
            case 3 -> ModEntities.ZOMBIE_LIKE_RAIDER;
            default -> ModEntities.SKELETON_LIKE_RAIDER;
        };
    }

    private static EntityType<? extends Raider> selectCoastal(
        int pWaveStage,
        int pIndex,
        boolean pNearWater
    ) {
        if (pNearWater && pIndex % 3 == 0) {
            return ModEntities.DROWNED_LIKE_RAIDER;
        }
        return switch (pWaveStage) {
            case 1 -> ModEntities.ZOMBIE_LIKE_RAIDER;
            case 2 -> ModEntities.SKELETON_LIKE_RAIDER;
            case 3 -> ModEntities.CREEPER_LIKE_RAIDER;
            default -> ModEntities.ZOMBIE_LIKE_RAIDER;
        };
    }
}
