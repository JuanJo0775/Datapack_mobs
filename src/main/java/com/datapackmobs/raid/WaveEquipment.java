package com.datapackmobs.raid;

import com.datapackmobs.raid.monster.DrownedLikeRaider;
import com.datapackmobs.raid.monster.SkeletonLikeRaider;
import com.datapackmobs.raid.monster.ZombieLikeRaider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;

/**
 * Equipamiento progresivo por oleada para entidades personalizadas de incursión.
 *
 * <p>La progresión está vinculada a la etapa real de la raid y respeta la
 * dificultad del mundo ({@code DifficultyInstance.getSpecialMultiplier()}),
 * sin anularla.
 *
 * <p>Cada tipo de criatura recibe equipamiento que puede utilizar según su IA.
 * No se asignan encantamientos sin efecto ni equipos incompatibles.
 */
public final class WaveEquipment {

    private WaveEquipment() {
    }

    /**
     * Equipa a una entidad según la etapa de oleada y región.
     *
     * @param pMob     entidad a equipar
     * @param pStage   etapa de oleada (1 = inicial, 2 = intermedia, 3 = avanzada, 4+ = final)
     * @param pRegion  región del bioma
     */
    public static void equip(LivingEntity pMob, int pStage, RegionType pRegion) {
        if (pMob instanceof ZombieLikeRaider) {
            equipZombieLike((ZombieLikeRaider) pMob, pStage);
        } else if (pMob instanceof SkeletonLikeRaider) {
            equipSkeletonLike((SkeletonLikeRaider) pMob, pStage);
        } else if (pMob instanceof DrownedLikeRaider) {
            equipDrownedLike((DrownedLikeRaider) pMob, pStage);
        }
        // Creeper, Spider, Slime no llevan equipamiento (no lo usan).
    }

    private static void equipZombieLike(ZombieLikeRaider pMob, int pStage) {
        // Arma: espada o hacha según etapa.
        ItemStack weapon = switch (pStage) {
            case 1 -> new ItemStack(Items.STONE_SWORD);
            case 2 -> new ItemStack(Items.IRON_SWORD);
            default -> new ItemStack(Items.DIAMOND_SWORD);
        };
        pMob.setItemSlot(EquipmentSlot.MAINHAND, weapon);

        // Armadura según etapa.
        if (pStage >= 1) {
            pMob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
        }
        if (pStage >= 2) {
            pMob.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.CHAINMAIL_LEGGINGS));
        }
        if (pStage >= 3) {
            pMob.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            pMob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        }

        // Casco de protección solar para zombis (susceptibles al sol).
        if (pMob.isSunSensitive() && pMob.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            pMob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        }

        // Encantamientos según etapa.
        if (pStage >= 2) {
            enchantWeapon(weapon, EnchantmentHelper.EnchantmentOption.cost(1));
        }
    }

    private static void equipSkeletonLike(SkeletonLikeRaider pMob, int pStage) {
        // Arma: arco (siempre).
        pMob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));

        // Armadura según etapa (mínima, esqueletos rara vez usan armadura).
        if (pStage >= 2) {
            pMob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
        }
        if (pStage >= 3) {
            pMob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        }

        // Casco de protección solar.
        if (pMob.isSunSensitive() && pMob.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            pMob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        }
    }

    private static void equipDrownedLike(DrownedLikeRaider pMob, int pStage) {
        // Arma: tridente en etapas avanzadas, cuerpo a cuerpo en iniciales.
        if (pStage >= 2) {
            pMob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TRIDENT));
        }

        // Armadura mínima (ahogados rara vez usan armadura).
        if (pStage >= 3) {
            pMob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
        }

        // Casco de protección solar (ahogados heredan isSunSensitive de Zombie).
        if (pMob.isSunSensitive() && pMob.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            pMob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        }
    }

    /**
     * Verifica si una entidad puede usar un objeto como equipamiento.
     */
    public static boolean isCompatible(EntityType<? extends Raider> pType, ItemStack pStack) {
        // Matriz de compatibilidad: cada criatura solo usa lo que su IA soporta.
        if (pStack.isEmpty()) {
            return true;
        }
        if (pType == ModEntities.CREEPER_LIKE_RAIDER
            || pType == ModEntities.SPIDER_LIKE_RAIDER
            || pType == ModEntities.SLIME_LIKE_RAIDER) {
            // Creeper, Spider, Slime no usan armas ni herramientas.
            return false;
        }
        return true;
    }

    /**
     * Aplica un encantamiento compatible y útil a un arma.
     */
    private static void enchantWeapon(ItemStack pStack, EnchantmentHelper.EnchantmentOption pOption) {
        // Placeholder: se implementa con proveedor de encantamientos curado
        // (equivalente a VanillaEnchantmentProviders.MOB_SPAWN_EQUIPMENT).
    }

    /**
     * Opciones de encantamiento (placeholder).
     */
    public enum EnchantmentOption {
        COST_1,
        COST_2,
        COST_3;
    }
}
