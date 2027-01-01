package com.datapackmobs.raid;

import com.datapackmobs.raid.mount.BaseRaiderMount;
import com.datapackmobs.raid.mount.SkeletonHorseMount;
import com.datapackmobs.raid.mount.ZombieHorseMount;
import com.datapackmobs.raid.monster.CreeperLikeRaider;
import com.datapackmobs.raid.monster.DrownedLikeRaider;
import com.datapackmobs.raid.monster.HuskLikeRaider;
import com.datapackmobs.raid.monster.SkeletonLikeRaider;
import com.datapackmobs.raid.monster.SlimeLikeRaider;
import com.datapackmobs.raid.monster.SpiderLikeRaider;
import com.datapackmobs.raid.monster.ZombieLikeRaider;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.providers.VanillaEnchantmentProviders;

/**
 * Equipamiento progresivo por oleada para los monstruos custom de incursión (spec §14.7).
 *
 * <p>Se invoca desde {@link BaseRaiderMob#applyRaidBuffs} (que {@code Raid.joinRaid} llama
 * después de {@code finalizeSpawn}). La progresión va ligada a la oleada real y respeta la
 * dificultad del mundo ({@link DifficultyInstance#getSpecialMultiplier()}).
 *
 * <p>Reglas clave:
 * <ul>
 *   <li>Monturas, creepers, arañas y slimes <b>no</b> se equipan.</li>
 *   <li>No todos llevan armadura completa; el tipo de criatura determina el equipo útil.</li>
 *   <li>Los cascos dan protección solar real: {@code Mob.burnUndead()} daña el slot
 *       {@code HEAD} en vez de incendiar a la entidad. Solo se ponen a los susceptibles
 *       (zombi/esqueleto/ahogado-like), nunca al husk-like (no quema al sol).</li>
 *   <li>Los encantamientos usan el proveedor vanilla
 *       {@link VanillaEnchantmentProviders#MOB_SPAWN_EQUIPMENT} (compatibles y útiles por
 *       diseño), con probabilidad escalada por oleada y dificultad.</li>
 * </ul>
 */
public final class WaveEquipment {

    private WaveEquipment() {
    }

    /**
     * Equipa a una entidad según la oleada, su tipo y la región derivada de su posición.
     *
     * @param pMob    entidad a equipar (siempre un {@link Mob} de raid)
     * @param pLevel  nivel servidor
     * @param pWave   oleada (1-based)
     */
    public static void equipForWave(Mob pMob, ServerLevel pLevel, int pWave) {
        // Criaturas que no usan armas/armadura.
        if (pMob instanceof CreeperLikeRaider
            || pMob instanceof SpiderLikeRaider
            || pMob instanceof SlimeLikeRaider) {
            return;
        }
        // Monturas: sin armas/armadura. Los caballos no-muertos (zombi/esqueleto) llevan casco
        // (estético; no queman al sol, pero el usuario los quiere casco). El resto de monturas no.
        if (pMob instanceof BaseRaiderMount) {
            if (pMob instanceof ZombieHorseMount || pMob instanceof SkeletonHorseMount) {
                pMob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            }
            return;
        }

        RandomSource random = pLevel.getRandom();
        DifficultyInstance difficulty = pLevel.getCurrentDifficultyAt(pMob.blockPosition());
        int stage = stageOf(pWave);
        // Botella ominosa alta (IV–V): equipamiento un rango mejor -> incursión más fuerte.
        if (omenLevelOf(pMob) >= 4) {
            stage = Math.min(4, stage + 1);
        }
        RegionType region = BiomeRegion.classifyPrimary(pLevel, pMob.blockPosition());

        if (pMob instanceof ZombieLikeRaider || pMob instanceof HuskLikeRaider) {
            equipMeleeZombieLike(pMob, stage, random, pLevel, difficulty, region);
        } else if (pMob instanceof SkeletonLikeRaider) {
            equipSkeleton(pMob, stage, random, pLevel, difficulty, region);
        } else if (pMob instanceof DrownedLikeRaider) {
            equipDrowned(pMob, stage, random, pLevel, difficulty, region);
        }

        // Control de canPickUpLoot para evitar que recojan equipo mejor (spec §14.8).
        pMob.setCanPickUpLoot(random.nextFloat() < 0.25F * difficulty.getSpecialMultiplier());
    }

    /** Nivel de incursión ({@code raidOmenLevel}, 0–5) de la raid a la que pertenece el mob. */
    private static int omenLevelOf(Mob pMob) {
        if (pMob instanceof Raider raider && raider.getCurrentRaid() != null) {
            return raider.getCurrentRaid().getRaidOmenLevel();
        }
        return 0;
    }

    /** Etapa de equipamiento 1..4 según la oleada. */
    private static int stageOf(int pWave) {
        if (pWave <= 2) {
            return 1;
        }
        if (pWave <= 4) {
            return 2;
        }
        if (pWave <= 6) {
            return 3;
        }
        return 4;
    }

    private static void equipMeleeZombieLike(
        Mob pMob, int pStage, RandomSource pRandom, ServerLevel pLevel, DifficultyInstance pDifficulty, RegionType pRegion
    ) {
        ItemStack weapon = pStage >= 2 ? new ItemStack(Items.IRON_SWORD) : new ItemStack(Items.STONE_SWORD);
        if (pStage >= 3) {
            maybeEnchant(weapon, pLevel, pDifficulty, pRandom, 0.35F);
        }
        pMob.setItemSlot(EquipmentSlot.MAINHAND, weapon);
        equipArmor(pMob, pStage, pRandom);
        // El husk-like no quema al sol: no necesita casco.
        if (!(pMob instanceof HuskLikeRaider)) {
            equipSunHelmet(pMob, pStage, pRandom, pRegion);
        }
    }

    private static void equipSkeleton(
        Mob pMob, int pStage, RandomSource pRandom, ServerLevel pLevel, DifficultyInstance pDifficulty, RegionType pRegion
    ) {
        ItemStack bow = new ItemStack(Items.BOW);
        if (pStage >= 3) {
            maybeEnchant(bow, pLevel, pDifficulty, pRandom, 0.4F);
        }
        pMob.setItemSlot(EquipmentSlot.MAINHAND, bow);
        equipArmor(pMob, pStage, pRandom);
        equipSunHelmet(pMob, pStage, pRandom, pRegion);
    }

    private static void equipDrowned(
        Mob pMob, int pStage, RandomSource pRandom, ServerLevel pLevel, DifficultyInstance pDifficulty, RegionType pRegion
    ) {
        if (pStage >= 2) {
            ItemStack trident = new ItemStack(Items.TRIDENT);
            if (pStage >= 3) {
                maybeEnchant(trident, pLevel, pDifficulty, pRandom, 0.3F);
            }
            pMob.setItemSlot(EquipmentSlot.MAINHAND, trident);
        }
        equipArmor(pMob, pStage, pRandom);
        equipSunHelmet(pMob, pStage, pRandom, pRegion);
    }

    /** Armadura progresiva (cuero → cota de malla → hierro); no todos llevan piezas completas. */
    private static void equipArmor(Mob pMob, int pStage, RandomSource pRandom) {
        Item chest = switch (pStage) {
            case 1 -> Items.LEATHER_CHESTPLATE;
            case 2 -> Items.CHAINMAIL_CHESTPLATE;
            default -> Items.IRON_CHESTPLATE;
        };
        Item legs = switch (pStage) {
            case 1 -> Items.LEATHER_LEGGINGS;
            case 2 -> Items.CHAINMAIL_LEGGINGS;
            default -> Items.IRON_LEGGINGS;
        };
        Item boots = switch (pStage) {
            case 1 -> Items.LEATHER_BOOTS;
            case 2 -> Items.CHAINMAIL_BOOTS;
            default -> Items.IRON_BOOTS;
        };

        if (pRandom.nextFloat() < 0.6F) {
            pMob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(chest));
        }
        if (pRandom.nextFloat() < 0.5F) {
            pMob.setItemSlot(EquipmentSlot.LEGS, new ItemStack(legs));
        }
        if (pRandom.nextFloat() < 0.4F) {
            pMob.setItemSlot(EquipmentSlot.FEET, new ItemStack(boots));
        }
    }

    /**
     * Casco con protección solar real: {@code Mob.burnUndead()} daña el slot {@code HEAD} en
     * vez de incendiar a la entidad, así que con casco el mob <b>no</b> quema al sol.
     *
     * <p>La probabilidad es alta para que los sensibles al sol (zombi/esqueleto/ahogado-like)
     * casi siempre luguen casco y puedan pelear de día; el husk-like no se equipa (no arde).
     * El desierto es algo más laxo (spec §14.5.1: no exigir casco a todos) y el frío lo
     * favorece (spec §14.5.3). En oleadas avanzadas ({@code stage} alto) tiende a ser seguro.
     */
    private static void equipSunHelmet(Mob pMob, int pStage, RandomSource pRandom, RegionType pRegion) {
        // SIEMPRE casco: cualquier zombi/esqueleto/ahogado sin casco quema al sol y moriría solo.
        // La única excepción es el husk-like (variación del desierto que no quema), a quien no se
        // llama a este método. El material progresa con la etapa (cuero -> hierro). Los jinetes
        // (bebé en pollo/oveja, esqueleto en caballo/araña) también pasan por aquí y thus casco.
        Item helmet = pStage >= 3 ? Items.IRON_HELMET : Items.LEATHER_HELMET;
        pMob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(helmet));
    }

    /**
     * Encanta el objeto con el proveedor vanilla {@code MOB_SPAWN_EQUIPMENT} (solo
     * encantamientos compatibles y útiles) con probabilidad {@code chance * special}.
     */
    private static void maybeEnchant(
        ItemStack pStack, ServerLevel pLevel, DifficultyInstance pDifficulty, RandomSource pRandom, float pChance
    ) {
        if (pStack.isEmpty()) {
            return;
        }
        if (pRandom.nextFloat() < pChance * pDifficulty.getSpecialMultiplier()) {
            EnchantmentHelper.enchantItemFromProvider(
                pStack,
                pLevel.registryAccess(),
                VanillaEnchantmentProviders.MOB_SPAWN_EQUIPMENT,
                pDifficulty,
                pRandom
            );
        }
    }
}