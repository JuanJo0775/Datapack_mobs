package com.datapackmobs.hostility;

import com.datapackmobs.AlliedUnit;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.monster.illager.Vindicator;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;

/**
 * Cuando un Zombie mata a un aldeano o a una unidad aliada (Pillager,
 * Vindicator, Evoker, Witch, etc.), la víctima se convierte en un Zombie
 * Villager en la misma posición, conservando su equipamiento característico:
 * <ul>
 *   <li>Pillager -> ballesta</li>
 *   <li>Vindicator -> hacha de hierro</li>
 *   <li>Otros -> sin equipamiento adicional</li>
 * </ul>
 * Los zombies aliados (del evento de defensa) no convierten a sus víctimas.
 */
public final class ZombieConversionHandler {

    private ZombieConversionHandler() {
    }

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register(
            (victim, source) -> {
                if (!(victim.level() instanceof ServerLevel serverLevel)) {
                    return;
                }
                Entity killer = source.getDirectEntity();
                if (!(killer instanceof Zombie zombie)) {
                    return;
                }
                // Los zombies aliados no convierten a sus víctimas.
                if (zombie instanceof AlliedUnit) {
                    return;
                }
                if (!(victim instanceof Villager || victim instanceof AlliedUnit)) {
                    return;
                }
                convertToZombieVillager(serverLevel, victim);
            });
    }

    private static void convertToZombieVillager(ServerLevel pLevel, LivingEntity pVictim) {
        ZombieVillager zombieVillager = EntityTypes.ZOMBIE_VILLAGER.create(pLevel, EntitySpawnReason.NATURAL);
        if (zombieVillager == null) {
            return;
        }
        zombieVillager.setPos(pVictim.getX(), pVictim.getY(), pVictim.getZ());

        // Equipamiento según el tipo de víctima.
        if (pVictim instanceof Pillager) {
            zombieVillager.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
        } else if (pVictim instanceof Vindicator) {
            zombieVillager.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
        }

        pLevel.addFreshEntityWithPassengers(zombieVillager);
    }
}
