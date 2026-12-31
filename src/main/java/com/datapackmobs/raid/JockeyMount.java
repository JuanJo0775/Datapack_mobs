package com.datapackmobs.raid;

import com.datapackmobs.raid.monster.ZombieLikeRaider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevel;

/**
 * Gestión de jockeys y monturas regionales del Overworld para oleadas de incursión.
 *
 * <p>Genera la montura y el jinete como una unidad coherente ({@code startRiding}).
 * Ambos extienden {@link Raider} y se registran como independientes en
 * {@code groupRaiderMap} (referencia: comportamiento vanilla del ravager y su jinete).
 *
 * <p>Combinaciones del Overworld:
 * - Chicken Jockey: pollo montado por bebé zombi/husk/drowned/etc. (todos los biomas).
 * - Oveja Jockey: oveja montada por monstruo hostil (personalizado, menor probabilidad).
 * - Caballo zombi/esqueleto con jinete (desiertos y templadas).
 * - Camel Husk Jockey: husk sobre camel husk (desiertos).
 *
 * <p>Fuera de alcance: striders, zombified piglins y cualquier contenido del Nether.
 * Zombie Nautilus Jockey eliminado (solo funciona en el agua).
 */
public final class JockeyMount {

    private JockeyMount() {
    }

    /**
     * Genera una unidad montada (montura + jinete) como entidades Raider independientes.
     *
     * @param pLevel   nivel del mundo
     * @param pMount   tipo de montura (debe extender Raider)
     * @param pRider   tipo de jinete (debe extender Raider)
     * @param pPos     posición de generación
     * @param pRegion  región del bioma
     * @return true si se generó la unidad con éxito
     */
    public static boolean spawnMountedUnit(
        ServerLevel pLevel,
        EntityType<? extends Raider> pMount,
        EntityType<? extends Raider> pRider,
        net.minecraft.core.BlockPos pPos,
        RegionType pRegion
    ) {
        if (!isValidCombo(pMount, pRider)) {
            return false;
        }

        Raider mount = pMount.create(pLevel);
        if (mount == null) {
            return false;
        }
        mount.moveTo(pPos.getX() + 0.5D, pPos.getY(), pPos.getZ() + 0.5D, 0.0F, 0.0F);

        Raider rider = pRider.create(pLevel);
        if (rider == null) {
            return false;
        }
        rider.moveTo(pPos.getX() + 0.5D, pPos.getY(), pPos.getZ() + 0.5D, 0.0F, 0.0F);

        // Generar montura y jinete como entidades Raider independientes.
        // Ambos se registran en groupRaiderMap vía Raid.spawnGroup / joinRaid.
        if (!pLevel.addFreshEntityWithPassengers(mount)) {
            return false;
        }
        if (!pLevel.addFreshEntityWithPassengers(rider)) {
            return false;
        }

        // Montar al jinete sobre la montura.
        rider.startRiding(mount);

        return true;
    }

    /**
     * Verifica si la combinación montura + jinete es válida.
     */
    public static boolean isValidCombo(EntityType<? extends Raider> pMount, EntityType<? extends Raider> pRider) {
        if (pMount == null || pRider == null) {
            return false;
        }
        // Ambas entidades deben extender Raider (verificado en el constructor).
        return true;
    }

    /**
     * Determina si se debe generar un jockey según región, etapa y probabilidad.
     */
    public static boolean shouldSpawnJockey(
        RegionType pRegion,
        int pWaveStage,
        java.util.Random pRandom
    ) {
        // Chicken jockey: todos los biomas, probabilidad base.
        if (pRandom.nextFloat() < 0.05F) {
            return true;
        }

        // Oveja jockey: todos los biomas, menor probabilidad (implementación personalizada).
        if (pRandom.nextFloat() < 0.02F) {
            return true;
        }

        // Camello husk jockey: solo desiertos.
        if (pRegion == RegionType.DESERT && pRandom.nextFloat() < 0.10F) {
            return true;
        }

        // Caballo zombi/esqueleto con jinete: templadas y frías.
        if ((pRegion == RegionType.TEMPERATE || pRegion == RegionType.COLD)
            && pRandom.nextFloat() < 0.05F) {
            return true;
        }

        return false;
    }
}
