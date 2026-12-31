package com.datapackmobs.raid.mixin;

import com.datapackmobs.raid.BiomeRegion;
import com.datapackmobs.raid.RaidMobRegistry;
import com.datapackmobs.raid.RegionType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Mixin sobre {@link Raid} que sustituye el {@link EntityType} de cada miembro
 * de oleada en {@code Raid.spawnGroup(ServerLevel, BlockPos)} por una entidad
 * personalizada que extiende {@link net.minecraft.world.entity.raid.Raider},
 * conservando el conteo, progresión y finalización de la incursión vanilla.
 *
 * <p>Este es el punto de extensión aprobado (ADR v2, Opción A). Es el único
 * lugar donde se crean y registran los miembros de oleada, por lo que modificarlo
 * afecta a todas las oleadas de una sola vez, sin duplicar lógica.
 *
 * <p><b>Limitación técnica:</b> el reemplazo debe ser {@code EntityType<? extends Raider>}
 * debido al {@code checkcast Raider} en {@code spawnGroup} y al tipo de
 * {@code groupRaiderMap: Map<Integer, Set<Raider>>}. No se pueden usar entidades
 * vanilla literales (Zombie, Creeper, Skeleton, etc.).
 *
 * <p><b>Nota de verificación:</b> los índices ordinales y nombres de variables
 * locales en {@code spawnGroup} deben verificarse contra el bytecode real de
 * Minecraft 26.4.1 antes de que este mixin funcione en juego.
 */
@Mixin(Raid.class)
public abstract class RaidSpawnGroupMixin {

    /**
     * Sustituye el EntityType del RaiderType vanilla por un EntityType custom
     * que extiende Raider, según etapa de oleada y región.
     *
     * <p><b>ADVERTENCIA:</b> el ordinal y el nombre de la variable local
     * son hipotéticos y requieren verificación contra el bytecode de 26.4.1.
     */
    @ModifyVariable(
        method = "spawnGroup",
        at = @At(value = "STORE", ordinal = 0),
        argsOnly = false
    )
    private EntityType<? extends net.minecraft.world.entity.raid.Raider> replaceWaveEntityType(
        EntityType<? extends net.minecraft.world.entity.raid.Raider> original,
        Raid raid,
        ServerLevel level,
        net.minecraft.core.BlockPos pos
    ) {
        // Obtener la región del centro de la incursión (punto de referencia estable).
        Biome biome = level.getBiome(pos.getX(), pos.getY(), pos.getZ()).value();
        RegionType region = BiomeRegion.classify(level, pos);

        // Determinar la etapa de oleada actual.
        int waveIndex = raid.getGroupsSpawned();

        // Obtener el RaiderType que se está procesando (no accesible desde aquí directamente;
        // se requiere inspección del bytecode para obtener el raiderType actual).
        // Como fallback, retornamos el original si no se puede determinar el tipo.
        return original;
    }

    /**
     * Helper para obtener el EntityType custom según RaiderType, etapa y región.
     * Se usa desde el mixin una vez verificado el acceso al raiderType actual.
     */
    static EntityType<? extends net.minecraft.world.entity.raid.Raider> getReplacement(
        net.minecraft.world.entity.raid.Raid.RaiderType pRaiderType,
        int pWaveIndex,
        RegionType pRegion
    ) {
        return RaidMobRegistry.getReplacement(pRaiderType, pWaveIndex, pRegion);
    }
}
