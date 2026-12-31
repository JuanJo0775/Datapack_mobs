package com.datapackmobs.mixin.villager;

import com.datapackmobs.defense.DefenseTags;
import com.datapackmobs.mixin.MobAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Añade un goal de movimiento a los aldeanos para que, cuando tengan la marca
 * de escondite de defensa ({@link com.datapackmobs.defense.DefenseTags#HIDING}),
 * se dirijan a su cama reclamada y se queden en casa durante el evento.
 *
 * <p>Prioridad 0 (la más alta) para que se ejecute antes del pánico vanilla
 * y de cualquier otro goal de movimiento del aldeano.
 */
@Mixin(Mob.class)
public abstract class VillagerHidingMixin {

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void registerHidingGoal(CallbackInfo ci) {
        Mob mob = (Mob) (Object) this;
        if (mob instanceof Villager villager) {
            ((MobAccessor) this).getGoalSelector().addGoal(0, new com.datapackmobs.goal.AlliedVillagerHidingGoal(villager));
        }
    }

    /**
     * Al final de cada tick, si el aldeano tiene HIDING, fuerzo el movimiento
     * hacia su cama reclamada para sobrescribir cualquier objetivo de pánico
     * o sueño que el vanilla haya establecido en este tick.
     */
    @Inject(method = "tick", at = @At("TAIL"))
    private void datapackmobs$forceHideAtHome(CallbackInfo ci) {
        Mob mob = (Mob) (Object) this;
        if (!(mob instanceof Villager villager)) {
            return;
        }
        if (!villager.entityTags().contains(DefenseTags.HIDING)) {
            return;
        }
        if (!villager.isAlive()) {
            return;
        }
        // Borrar objetivos de pánico y sueño.
        villager.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        villager.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);
        villager.getBrain().eraseMemory(MemoryModuleType.IS_PANICKING);
        villager.getBrain().eraseMemory(MemoryModuleType.NEAREST_BED);
        // Despertar si está durmiendo.
        if (villager.isSleeping()) {
            villager.stopSleeping();
        }
        villager.setTarget(null);

        // Mover hacia la cama reclamada.
        villager.getBrain().getMemory(MemoryModuleType.HOME).ifPresent(home -> {
            if (!home.dimension().equals(villager.level().dimension())) {
                return;
            }
            BlockPos bedPos = home.pos();
            double targetX = bedPos.getX() + 0.5D;
            double targetY = bedPos.getY() + 1.0D;
            double targetZ = bedPos.getZ() + 0.5D;
            villager.getNavigation().moveTo(targetX, targetY, targetZ, 1.2D);
            villager.getLookControl().setLookAt(targetX, targetY + 1.0D, targetZ);
        });
    }
}
