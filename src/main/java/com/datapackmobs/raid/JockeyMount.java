package com.datapackmobs.raid;

import com.datapackmobs.raid.monster.ZombieLikeRaider;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;

/**
 * Genera las unidades jockey/montura regionales del Overworld al final de cada oleada
 * (spec §14.6). Se invoca desde el TAIL de {@code RaidSpawnGroupMixin}.
 *
 * <p>Montura y jinete se crean como <b>dos {@link Raider} independientes</b> y se registran
 * con {@link Raid#joinRaid} en la misma oleada (patrón vanilla del ravager + su jinete):
 * así cuentan por separado en {@code groupRaiderMap}/{@code getTotalRaidersAlive()}, cada uno
 * tiene su {@code removeFromRaid} al morir y el superviviente sigue_combatiendo a pie (sin
 * huérfanos). Después {@code rider.snapTo(pos)} y {@code rider.startRiding(mount, false, false)}
 * (igual que el ravager vanilla: sin {@code force} ni evento de montar).
 *
 * <p>Fuera de alcance: striders, zombified piglins y cualquier jockey del Nether; el Zombie
 * Nautilus Jockey (solo agua). El "sheep jockey" es una variante personalizada (no vanilla).
 */
public final class JockeyMount {

    /** Máximo de raiders vivos a la vez en una incursión (tope de monstruos simultáneos). */
    private static final int MAX_CONCURRENT_RAIDERS = 30;

    private JockeyMount() {
    }

    /**
     * Decide y genera una unidad montada para la oleada, según región y RNG de la raid.
     *
     * @param pLevel       nivel servidor
     * @param pRaid        incursión activa
     * @param pWave        oleada (1-based), coincide con {@code getGroupsSpawned()} en el TAIL
     * @param pPos         posición de aparición de la oleada
     * @param pEnvironment entorno estable de la incursión (bioma principal + agua/lava)
     * @param pRandom      RNG de la raid
     */
    public static void spawnWaveJockey(
        ServerLevel pLevel,
        Raid pRaid,
        int pWave,
        int pOmenLevel,
        BlockPos pPos,
        RaidEnvironment pEnvironment,
        RandomSource pRandom
    ) {
        // Más jockeys cuanto mayor oleada y mayor nivel de botella (omen).
        float chance = Math.min(0.9F, 0.22F + 0.05F * pWave + 0.06F * pOmenLevel);
        if (pRandom.nextFloat() >= chance) {
            return;
        }
        spawnOneJockey(pLevel, pRaid, pWave, pPos, pEnvironment, pRandom);

        // Segunda unidad montada en oleadas avanzadas con omen alto.
        if (pWave >= 5 && pOmenLevel >= 3 && pRandom.nextFloat() < 0.4F) {
            spawnOneJockey(pLevel, pRaid, pWave, pPos, pEnvironment, pRandom);
        }
    }

    private static void spawnOneJockey(
        ServerLevel pLevel,
        Raid pRaid,
        int pWave,
        BlockPos pPos,
        RaidEnvironment pEnvironment,
        RandomSource pRandom
    ) {
        Combo combo = pickCombo(pEnvironment, pRandom);
        if (combo == null) {
            return;
        }

        Raider mount = combo.mount().create(pLevel, EntitySpawnReason.EVENT);
        if (mount == null) {
            return;
        }
        Raider rider = combo.rider().create(pLevel, EntitySpawnReason.EVENT);
        if (rider == null) {
            return;
        }

        // Chicken/sheep jockeys llevan zombi BEBÉ (spec §14.6); el resto, adultos.
        if ((combo.mount() == ModEntities.CHICKEN_MOUNT_RAIDER || combo.mount() == ModEntities.SHEEP_MOUNT_RAIDER)
            && rider instanceof ZombieLikeRaider babyRider) {
            babyRider.setBaby(true);
        }

        // Registrar ambos como raiders independientes de la misma oleada.
        pRaid.joinRaid(pLevel, pWave, mount, pPos, false);
        pRaid.joinRaid(pLevel, pWave, rider, pPos, false);

        rider.snapTo(pPos, 0.0F, 0.0F);
        rider.startRiding(mount, false, false);
    }

    /**
     * Mobs extra de tierra por encima de los de la oleada vanilla, según nivel de omen y
     * oleada (spec: "más monstruos" cuanto más fuerte la incursión). Reusa la composición
     * regional ({@link RaidMobRegistry}) para que sean apropiados al bioma.
     *
     * @return cuántos se intentaron generar
     */
    public static int spawnBonusGroundMobs(
        ServerLevel pLevel,
        Raid pRaid,
        int pWave,
        int pOmenLevel,
        BlockPos pPos,
        RaidEnvironment pEnvironment,
        RandomSource pRandom
    ) {
        // Más monstruos cuanto mayor omen (botella) y mayor oleada. Las oleadas son
        // secuenciales (la siguiente spawnea solo con 0 raiders vivos), así que el tope se
        // aplica a los VIVOS a la vez: se rellena hasta MAX_CONCURRENT_RAIDERS.
        int currentAlive = pRaid.getTotalRaidersAlive();
        int room = Math.max(0, MAX_CONCURRENT_RAIDERS - currentAlive);
        int desired = pOmenLevel * 2 + pWave;
        int extra = Math.min(room, desired);

        int spawned = 0;
        for (int i = 0; i < extra; i++) {
            EntityType<? extends Raider> type =
                RaidMobRegistry.getReplacement(EntityTypes.ZOMBIE, pWave, pEnvironment, pOmenLevel, pRandom);
            Raider mob = type.create(pLevel, EntitySpawnReason.EVENT);
            if (mob == null) {
                continue;
            }
            pRaid.joinRaid(pLevel, pWave, mob, pPos, false);
            spawned++;
        }
        return spawned;
    }

    /** Par montura+jinete. */
    private record Combo(EntityType<? extends Raider> mount, EntityType<? extends Raider> rider) {
    }

    /**
     * Elige la combinación según la región principal:
     * <ul>
     *   <li>Desierto: camel husk jockey (husk montado), chicken y sheep jockey.</li>
     *   <li>Frío: caballo esqueleto jockey, chicken y sheep jockey.</li>
     *   <li>Templado: caballo zombi, caballo esqueleto, chicken y sheep jockey.</li>
     * </ul>
     * El chicken jockey aparece en cualquier bioma; el sheep jockey (personalizado) con menor
     * probabilidad relativa.
     */
    private static Combo pickCombo(RaidEnvironment pEnvironment, RandomSource pRandom) {
        RegionType region = pEnvironment.primary();
        float roll = pRandom.nextFloat();

        switch (region) {
            case DESERT -> {
                if (roll < 0.5F) {
                    return new Combo(ModEntities.CAMEL_HUSK_MOUNT_RAIDER, ModEntities.HUSK_LIKE_RAIDER);
                }
                if (roll < 0.8F) {
                    return new Combo(ModEntities.CHICKEN_MOUNT_RAIDER, ModEntities.ZOMBIE_LIKE_RAIDER);
                }
                return new Combo(ModEntities.SHEEP_MOUNT_RAIDER, ModEntities.ZOMBIE_LIKE_RAIDER);
            }
            case COLD -> {
                if (roll < 0.5F) {
                    return new Combo(ModEntities.SKELETON_HORSE_MOUNT_RAIDER, ModEntities.SKELETON_LIKE_RAIDER);
                }
                if (roll < 0.85F) {
                    return new Combo(ModEntities.CHICKEN_MOUNT_RAIDER, ModEntities.ZOMBIE_LIKE_RAIDER);
                }
                return new Combo(ModEntities.SHEEP_MOUNT_RAIDER, ModEntities.SKELETON_LIKE_RAIDER);
            }
            default -> {
                if (roll < 0.25F) {
                    return new Combo(ModEntities.ZOMBIE_HORSE_MOUNT_RAIDER, ModEntities.ZOMBIE_LIKE_RAIDER);
                }
                if (roll < 0.45F) {
                    return new Combo(ModEntities.SKELETON_HORSE_MOUNT_RAIDER, ModEntities.SKELETON_LIKE_RAIDER);
                }
                if (roll < 0.6F) {
                    // Spider jockey: esqueleto (adulto) sobre araña.
                    return new Combo(ModEntities.SPIDER_MOUNT_RAIDER, ModEntities.SKELETON_LIKE_RAIDER);
                }
                if (roll < 0.8F) {
                    return new Combo(ModEntities.CHICKEN_MOUNT_RAIDER, ModEntities.ZOMBIE_LIKE_RAIDER);
                }
                return new Combo(ModEntities.SHEEP_MOUNT_RAIDER, ModEntities.ZOMBIE_LIKE_RAIDER);
            }
        }
    }
}