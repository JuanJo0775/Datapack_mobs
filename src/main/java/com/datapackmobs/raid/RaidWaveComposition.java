package com.datapackmobs.raid;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.raid.Raider;

/**
 * Composición regional de las oleadas de incursión.
 *
 * <p>Sustituye cada tipo vanilla de Raider ({@link EntityTypes#PILLAGER},
 * {@link EntityTypes#VINDICATOR}, {@link EntityTypes#EVOKER},
 * {@link EntityTypes#WITCH}, {@link EntityTypes#RAVAGER}) por monstruos
 * hostiles del Overworld, respetando el rol y el número de plazas que asigna
 * el sistema vanilla de oleadas.
 *
 * <p>La región principal ({@link RaidEnvironment#primary()}) define la identidad de la
 * oleada; el agua/costa ({@link RaidEnvironment#nearWater()}) es una condición ambiental
 * que se superpone a cualquier bioma (más ahogados). La proximidad a lava se registra pero
 * nunca incorpora criaturas del Nether.
 *
 * <p><b>Variedad por nivel de incursión ({@code raidOmenLevel}, botella ominosa I–V):</b>
 * con omen bajo solo aparecen los mobs nucleares de la región; al subir el omen se desbloquean
 * mobs "avanzados" (arañas/creepers, y slimes desde omen 3) y, en omen 5, hay variedad
 * cruzada entre regiones (mobs de otras regiones), para una incursión más inmersiva y variada.
 */
public final class RaidWaveComposition {

    private static final float EARLY_CREEPER_SLIME_MULTIPLIER = 0.35F;
    private static final float MID_CREEPER_SLIME_MULTIPLIER = 0.7F;

    /** Omen mínimo para que aparezcan arañas/creepers (mobs "avanzados"). */
    private static final int OMEN_FOR_SPIDER_CREEPER = 2;
    /** Omen mínimo para que aparezcan slimes. */
    private static final int OMEN_FOR_SLIME = 3;
    /** Omen a partir del cual la costa/agua trae ahogados aunque no haya agua cerca. */
    private static final int OMEN_FOR_DROWNED = 4;
    /** Probabilidad de variedad cruzada entre regiones con omen máximo. */
    private static final float CROSS_REGION_CHANCE_AT_OMEN_5 = 0.25F;

    private RaidWaveComposition() {
    }

    /**
     * Elige el monstruo custom que sustituye a un tipo vanilla de raider en una plaza de
     * oleada concreta.
     *
     * @param pVanillaType tipo vanilla creado por {@code Raid.spawnGroup}
     * @param pWave        número de oleada vanilla (1-based, {@code groupNumber})
     * @param pEnvironment entorno estable de la raid (bioma + condiciones)
     * @param pOmenLevel   nivel de incursión ({@code Raid.getRaidOmenLevel()}, 0–5)
     * @param pRandom      RNG de la raid
     * @return EntityType custom que extiende Raider (nunca un Illager vanilla)
     */
    public static EntityType<? extends Raider> pickReplacement(
        EntityType<?> pVanillaType,
        int pWave,
        RaidEnvironment pEnvironment,
        int pOmenLevel,
        RandomSource pRandom
    ) {
        if (isCustomRaiderType(pVanillaType)) {
            return (EntityType<? extends Raider>) pVanillaType;
        }

        RaidEnvironment env = pEnvironment == null ? RaidEnvironment.temperate() : pEnvironment;
        Role role = roleOf(pVanillaType);

        // Variedad cruzada: con omen máximo, a veces la oleada toma la identidad de otra región.
        RegionType region = env.primary();
        if (pOmenLevel >= 5 && pRandom.nextFloat() < CROSS_REGION_CHANCE_AT_OMEN_5) {
            region = pickOtherRegion(region, pRandom);
        }

        // Condición ambiental de agua/costa: ahogados si hay agua cerca O si el omen es alto.
        boolean waterActive = env.nearWater() || pOmenLevel >= OMEN_FOR_DROWNED;
        if (waterActive && pRandom.nextFloat() < waterChance(role, pWave, pOmenLevel)) {
            return ModEntities.DROWNED_LIKE_RAIDER;
        }

        return pickByRole(region, role, pWave, pOmenLevel, pRandom);
    }

    /**
     * Indica si el tipo ya es una entidad custom de este módulo.
     */
    public static boolean isCustomRaiderType(EntityType<?> pType) {
        return pType == ModEntities.ZOMBIE_LIKE_RAIDER
            || pType == ModEntities.HUSK_LIKE_RAIDER
            || pType == ModEntities.SKELETON_LIKE_RAIDER
            || pType == ModEntities.CREEPER_LIKE_RAIDER
            || pType == ModEntities.SPIDER_LIKE_RAIDER
            || pType == ModEntities.SLIME_LIKE_RAIDER
            || pType == ModEntities.DROWNED_LIKE_RAIDER
            || pType == ModEntities.CHICKEN_MOUNT_RAIDER
            || pType == ModEntities.SHEEP_MOUNT_RAIDER
            || pType == ModEntities.ZOMBIE_HORSE_MOUNT_RAIDER
            || pType == ModEntities.SKELETON_HORSE_MOUNT_RAIDER
            || pType == ModEntities.CAMEL_HUSK_MOUNT_RAIDER;
    }

    private enum Role {
        RANGED,
        MELEE,
        CASTER,
        SUPPORT,
        HEAVY,
        OTHER
    }

    private static Role roleOf(EntityType<?> pType) {
        if (pType == EntityTypes.PILLAGER) {
            return Role.RANGED;
        }
        if (pType == EntityTypes.VINDICATOR) {
            return Role.MELEE;
        }
        if (pType == EntityTypes.EVOKER) {
            return Role.CASTER;
        }
        if (pType == EntityTypes.WITCH) {
            return Role.SUPPORT;
        }
        if (pType == EntityTypes.RAVAGER) {
            return Role.HEAVY;
        }
        return Role.OTHER;
    }

    private static float waterChance(Role pRole, int pWave, int pOmenLevel) {
        float base = switch (pRole) {
            case RANGED -> 0.35F;
            case MELEE -> 0.28F;
            case CASTER -> 0.18F;
            case SUPPORT -> 0.18F;
            case HEAVY -> 0.12F;
            default -> 0.20F;
        };
        float waveBonus = Math.min(0.15F, Math.max(0, pWave - 1) * 0.03F);
        // Más ahogados cuanto mayor es el omen (variedad acuática).
        float omenBonus = Math.min(0.15F, Math.max(0, pOmenLevel - 1) * 0.03F);
        return base + waveBonus + omenBonus;
    }

    private static RegionType pickOtherRegion(RegionType pCurrent, RandomSource pRandom) {
        RegionType[] others = switch (pCurrent) {
            case DESERT -> new RegionType[] { RegionType.TEMPERATE, RegionType.COLD };
            case COLD -> new RegionType[] { RegionType.DESERT, RegionType.TEMPERATE };
            default -> new RegionType[] { RegionType.DESERT, RegionType.COLD };
        };
        return others[pRandom.nextInt(others.length)];
    }

    private static EntityType<? extends Raider> pickByRole(
        RegionType pRegion,
        Role pRole,
        int pWave,
        int pOmenLevel,
        RandomSource pRandom
    ) {
        Picker picker = new Picker(pRandom, pWave, pOmenLevel);
        switch (pRegion) {
            case DESERT -> fillDesert(picker, pRole);
            case COLD -> fillCold(picker, pRole);
            default -> fillTemperate(picker, pRole);
        }
        EntityType<? extends Raider> chosen = picker.pick();
        return chosen != null ? chosen : ModEntities.ZOMBIE_LIKE_RAIDER;
    }

    private static void fillDesert(Picker pPicker, Role pRole) {
        switch (pRole) {
            case RANGED -> {
                pPicker.add(ModEntities.SKELETON_LIKE_RAIDER, 45.0F);
                pPicker.add(ModEntities.ZOMBIE_LIKE_RAIDER, 30.0F);
                pPicker.add(ModEntities.HUSK_LIKE_RAIDER, 15.0F);
                pPicker.add(ModEntities.SPIDER_LIKE_RAIDER, 10.0F);
            }
            case MELEE -> {
                pPicker.add(ModEntities.ZOMBIE_LIKE_RAIDER, 35.0F);
                pPicker.add(ModEntities.HUSK_LIKE_RAIDER, 25.0F);
                pPicker.add(ModEntities.SPIDER_LIKE_RAIDER, 25.0F);
                pPicker.add(ModEntities.SKELETON_LIKE_RAIDER, 15.0F);
            }
            case CASTER -> {
                pPicker.add(ModEntities.SKELETON_LIKE_RAIDER, 30.0F);
                pPicker.add(ModEntities.SPIDER_LIKE_RAIDER, 30.0F);
                pPicker.add(ModEntities.CREEPER_LIKE_RAIDER, 25.0F);
                pPicker.add(ModEntities.HUSK_LIKE_RAIDER, 15.0F);
            }
            case SUPPORT -> {
                pPicker.add(ModEntities.SPIDER_LIKE_RAIDER, 35.0F);
                pPicker.add(ModEntities.HUSK_LIKE_RAIDER, 25.0F);
                pPicker.add(ModEntities.SKELETON_LIKE_RAIDER, 25.0F);
                pPicker.add(ModEntities.CREEPER_LIKE_RAIDER, 15.0F);
            }
            case HEAVY -> {
                pPicker.add(ModEntities.SPIDER_LIKE_RAIDER, 45.0F);
                pPicker.add(ModEntities.HUSK_LIKE_RAIDER, 25.0F);
                pPicker.add(ModEntities.SKELETON_LIKE_RAIDER, 15.0F);
                pPicker.add(ModEntities.ZOMBIE_LIKE_RAIDER, 15.0F);
            }
            default -> {
                pPicker.add(ModEntities.ZOMBIE_LIKE_RAIDER, 40.0F);
                pPicker.add(ModEntities.SKELETON_LIKE_RAIDER, 30.0F);
                pPicker.add(ModEntities.HUSK_LIKE_RAIDER, 15.0F);
                pPicker.add(ModEntities.SPIDER_LIKE_RAIDER, 15.0F);
            }
        }
    }

    private static void fillTemperate(Picker pPicker, Role pRole) {
        switch (pRole) {
            case RANGED -> {
                pPicker.add(ModEntities.SKELETON_LIKE_RAIDER, 38.0F);
                pPicker.add(ModEntities.ZOMBIE_LIKE_RAIDER, 22.0F);
                pPicker.add(ModEntities.SPIDER_LIKE_RAIDER, 15.0F);
                pPicker.add(ModEntities.CREEPER_LIKE_RAIDER, 15.0F);
                pPicker.add(ModEntities.SLIME_LIKE_RAIDER, 5.0F);
                pPicker.add(ModEntities.DROWNED_LIKE_RAIDER, 5.0F);
            }
            case MELEE -> {
                pPicker.add(ModEntities.ZOMBIE_LIKE_RAIDER, 30.0F);
                pPicker.add(ModEntities.SPIDER_LIKE_RAIDER, 25.0F);
                pPicker.add(ModEntities.SKELETON_LIKE_RAIDER, 15.0F);
                pPicker.add(ModEntities.CREEPER_LIKE_RAIDER, 15.0F);
                pPicker.add(ModEntities.HUSK_LIKE_RAIDER, 15.0F);
            }
            case CASTER -> {
                pPicker.add(ModEntities.CREEPER_LIKE_RAIDER, 35.0F);
                pPicker.add(ModEntities.SPIDER_LIKE_RAIDER, 25.0F);
                pPicker.add(ModEntities.SLIME_LIKE_RAIDER, 25.0F);
                pPicker.add(ModEntities.SKELETON_LIKE_RAIDER, 15.0F);
            }
            case SUPPORT -> {
                pPicker.add(ModEntities.SLIME_LIKE_RAIDER, 35.0F);
                pPicker.add(ModEntities.SPIDER_LIKE_RAIDER, 25.0F);
                pPicker.add(ModEntities.CREEPER_LIKE_RAIDER, 25.0F);
                pPicker.add(ModEntities.ZOMBIE_LIKE_RAIDER, 15.0F);
            }
            case HEAVY -> {
                pPicker.add(ModEntities.SPIDER_LIKE_RAIDER, 45.0F);
                pPicker.add(ModEntities.SLIME_LIKE_RAIDER, 30.0F);
                pPicker.add(ModEntities.CREEPER_LIKE_RAIDER, 15.0F);
                pPicker.add(ModEntities.SKELETON_LIKE_RAIDER, 10.0F);
            }
            default -> {
                pPicker.add(ModEntities.ZOMBIE_LIKE_RAIDER, 30.0F);
                pPicker.add(ModEntities.SKELETON_LIKE_RAIDER, 25.0F);
                pPicker.add(ModEntities.CREEPER_LIKE_RAIDER, 15.0F);
                pPicker.add(ModEntities.SPIDER_LIKE_RAIDER, 15.0F);
                pPicker.add(ModEntities.SLIME_LIKE_RAIDER, 15.0F);
            }
        }
    }

    private static void fillCold(Picker pPicker, Role pRole) {
        switch (pRole) {
            case RANGED -> {
                pPicker.add(ModEntities.SKELETON_LIKE_RAIDER, 42.0F);
                pPicker.add(ModEntities.HUSK_LIKE_RAIDER, 30.0F);
                pPicker.add(ModEntities.ZOMBIE_LIKE_RAIDER, 10.0F);
                pPicker.add(ModEntities.SPIDER_LIKE_RAIDER, 10.0F);
                pPicker.add(ModEntities.CREEPER_LIKE_RAIDER, 8.0F);
            }
            case MELEE -> {
                pPicker.add(ModEntities.HUSK_LIKE_RAIDER, 45.0F);
                pPicker.add(ModEntities.SKELETON_LIKE_RAIDER, 20.0F);
                pPicker.add(ModEntities.SPIDER_LIKE_RAIDER, 15.0F);
                pPicker.add(ModEntities.ZOMBIE_LIKE_RAIDER, 10.0F);
                pPicker.add(ModEntities.CREEPER_LIKE_RAIDER, 10.0F);
            }
            case CASTER -> {
                pPicker.add(ModEntities.SKELETON_LIKE_RAIDER, 30.0F);
                pPicker.add(ModEntities.HUSK_LIKE_RAIDER, 30.0F);
                pPicker.add(ModEntities.SPIDER_LIKE_RAIDER, 25.0F);
                pPicker.add(ModEntities.CREEPER_LIKE_RAIDER, 20.0F);
            }
            case SUPPORT -> {
                pPicker.add(ModEntities.HUSK_LIKE_RAIDER, 30.0F);
                pPicker.add(ModEntities.SPIDER_LIKE_RAIDER, 25.0F);
                pPicker.add(ModEntities.SKELETON_LIKE_RAIDER, 25.0F);
                pPicker.add(ModEntities.CREEPER_LIKE_RAIDER, 20.0F);
            }
            case HEAVY -> {
                pPicker.add(ModEntities.SPIDER_LIKE_RAIDER, 45.0F);
                pPicker.add(ModEntities.HUSK_LIKE_RAIDER, 30.0F);
                pPicker.add(ModEntities.SKELETON_LIKE_RAIDER, 25.0F);
            }
            default -> {
                pPicker.add(ModEntities.HUSK_LIKE_RAIDER, 40.0F);
                pPicker.add(ModEntities.SKELETON_LIKE_RAIDER, 35.0F);
                pPicker.add(ModEntities.SPIDER_LIKE_RAIDER, 15.0F);
                pPicker.add(ModEntities.ZOMBIE_LIKE_RAIDER, 10.0F);
            }
        }
    }

    /**
     * Devuelve la lista de tipos para una oleada completa (utilidad de consulta/documentación).
     */
    public static List<EntityType<? extends Raider>> previewWave(
        int pWave,
        RaidEnvironment pEnvironment,
        int pOmenLevel,
        RandomSource pRandom
    ) {
        List<EntityType<? extends Raider>> result = new ArrayList<>();
        EntityType<?>[] vanillaRoles = {
            EntityTypes.VINDICATOR, EntityTypes.EVOKER, EntityTypes.PILLAGER,
            EntityTypes.WITCH, EntityTypes.RAVAGER
        };
        for (EntityType<?> vanilla : vanillaRoles) {
            result.add(pickReplacement(vanilla, pWave, pEnvironment, pOmenLevel, pRandom));
        }
        return result;
    }

    /**
     * Selector ponderado con ajuste por etapa de oleada Y por nivel de incursión (omen):
     * - Etapa: reduce creepers/slimes en las primeras oleadas y favorece zombis/esqueletos.
     * - Omen: los mobs "avanzados" (araña/creeper, y slime) exigen omen mínimo; con omen bajo
     *   solo salen los nucleares de la región.
     */
    private static final class Picker {
        private final RandomSource random;
        private final int wave;
        private final int omenLevel;
        private final List<EntityType<? extends Raider>> types = new ArrayList<>();
        private final List<Float> weights = new ArrayList<>();
        private float total;

        private Picker(RandomSource pRandom, int pWave, int pOmenLevel) {
            this.random = pRandom;
            this.wave = pWave;
            this.omenLevel = pOmenLevel;
        }

        private void add(EntityType<? extends Raider> pType, float pBaseWeight) {
            float weight = pBaseWeight * factor(pType);
            if (weight <= 0.0F) {
                return;
            }
            this.types.add(pType);
            this.weights.add(weight);
            this.total += weight;
        }

        private float factor(EntityType<? extends Raider> pType) {
            float factor = 1.0F;

            // Slimes: solo desde omen 3 (y no en la oleada 1).
            if (pType == ModEntities.SLIME_LIKE_RAIDER) {
                if (this.omenLevel < OMEN_FOR_SLIME || this.wave < 2) {
                    return 0.0F;
                }
                if (this.wave <= 2) {
                    factor *= MID_CREEPER_SLIME_MULTIPLIER;
                }
                return factor;
            }

            // Arañas y creepers: "avanzados", exigen omen >= 2; con omen 1 se reducen mucho.
            if (pType == ModEntities.CREEPER_LIKE_RAIDER || pType == ModEntities.SPIDER_LIKE_RAIDER) {
                if (this.omenLevel < OMEN_FOR_SPIDER_CREEPER) {
                    factor *= 0.25F;
                } else if (this.wave <= 1) {
                    factor *= EARLY_CREEPER_SLIME_MULTIPLIER;
                } else if (this.wave <= 2) {
                    factor *= MID_CREEPER_SLIME_MULTIPLIER;
                }
                return factor;
            }

            // Núcleo (zombi/husk/esqueleto/ahogado): ligeramente favorecidos en oleadas tempranas.
            if (this.wave <= 2
                && (pType == ModEntities.ZOMBIE_LIKE_RAIDER || pType == ModEntities.HUSK_LIKE_RAIDER || pType == ModEntities.SKELETON_LIKE_RAIDER)) {
                factor *= 1.2F;
            }
            return factor;
        }

        private EntityType<? extends Raider> pick() {
            if (this.total <= 0.0F) {
                return null;
            }
            float roll = this.random.nextFloat() * this.total;
            for (int i = 0; i < this.types.size(); i++) {
                roll -= this.weights.get(i);
                if (roll < 0.0F) {
                    return this.types.get(i);
                }
            }
            return this.types.get(this.types.size() - 1);
        }
    }
}