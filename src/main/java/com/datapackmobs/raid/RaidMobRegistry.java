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

/**
 * Mapeo de los {@link Raid.RaiderType} vanilla a entidades personalizadas
 * {@link EntityType} que extienden {@link Raider}.
 *
 * <p>Este registro permite sustituir en {@code Raid.spawnGroup} cada tipo de
 * Illager (Pillager, Vindicator, Evoker, Witch, Ravager) por un monstruo
 * hostil del Overworld sin romper el conteo, progresión ni finalización de
 * la incursión.
 */
public final class RaidMobRegistry {

    private RaidMobRegistry() {
    }

    /**
     * Obtiene la entidad personalizada que reemplaza al {@link Raid.RaiderType}
     * indicado, según la etapa de oleada y la región.
     *
     * @param pRaiderType tipo de miembro de oleada vanilla a reemplazar
     * @param pWaveIndex  índice de la oleada actual (0-based)
     * @param pRegion     región/bioma de la incursión
     * @return EntityType custom que extiende Raider, o null si no hay reemplazo definido
     */
    public static EntityType<? extends Raider> getReplacement(
        Raid.RaiderType pRaiderType,
        int pWaveIndex,
        RegionType pRegion
    ) {
        switch (pRaiderType) {
            case PILLAGER:
                return selectByStageAndRegion(pWaveIndex, pRegion,
                    ZombieLikeRaider::getType,
                    SkeletonLikeRaider::getType,
                    CreeperLikeRaider::getType,
                    SpiderLikeRaider::getType);
            case VINDICATOR:
                return selectByStageAndRegion(pWaveIndex, pRegion,
                    ZombieLikeRaider::getType,
                    SkeletonLikeRaider::getType,
                    CreeperLikeRaider::getType,
                    SpiderLikeRaider::getType);
            case EVOKER:
                return selectByStageAndRegion(pWaveIndex, pRegion,
                    SkeletonLikeRaider::getType,
                    CreeperLikeRaider::getType,
                    SpiderLikeRaider::getType,
                    SlimeLikeRaider::getType);
            case WITCH:
                return selectByStageAndRegion(pWaveIndex, pRegion,
                    ZombieLikeRaider::getType,
                    SkeletonLikeRaider::getType,
                    CreeperLikeRaider::getType,
                    DrownedLikeRaider::getType);
            case RAVAGER:
                return selectByStageAndRegion(pWaveIndex, pRegion,
                    ZombieLikeRaider::getType,
                    SkeletonLikeRaider::getType,
                    CreeperLikeRaider::getType,
                    SpiderLikeRaider::getType);
            default:
                return null;
        }
    }

    private static EntityType<? extends Raider> selectByStageAndRegion(
        int pWaveIndex,
        RegionType pRegion,
        EntitySupplier pEarly,
        EntitySupplier pMid,
        EntitySupplier pLate,
        EntitySupplier pFinal
    ) {
        if (pWaveIndex < 2) {
            return pEarly.get(pRegion);
        } else if (pWaveIndex < 4) {
            return pMid.get(pRegion);
        } else if (pWaveIndex < 6) {
            return pLate.get(pRegion);
        } else {
            return pFinal.get(pRegion);
        }
    }

    @FunctionalInterface
    private interface EntitySupplier {
        EntityType<? extends Raider> get(RegionType pRegion);
    }
}
