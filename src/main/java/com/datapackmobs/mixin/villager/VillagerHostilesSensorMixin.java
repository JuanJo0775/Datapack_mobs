package com.datapackmobs.mixin.villager;

import com.datapackmobs.AlliedUnit;
import com.datapackmobs.defense.DefenseTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.ai.sensing.VillagerHostilesSensor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Los aldeanos dejan de detectar a los aliados del mod (illagers aliados y
 * Vexes aliados) como "hostiles" para su sensor de panico/huida.
 *
 * <p>Además, mientras un aldeano tiene la marca de escondite de defensa
 * ({@link DefenseTags#HIDING}), no detecta a ninguna entidad como hostil:
 * se queda en su casa y no huye durante el evento de defensa.
 */
@Mixin(VillagerHostilesSensor.class)
public abstract class VillagerHostilesSensorMixin {

    @Inject(method = "isHostile", at = @At("HEAD"), cancellable = true)
    private void datapackmobs$ignoreAlliedUnits(
        LivingEntity pCandidate,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if (pCandidate instanceof AlliedUnit) {
            cir.setReturnValue(false);
        }
    }

    /**
     * Mientras el aldeano esté escondido (tag HIDING), no reacciona a ninguna
     * amenaza: se queda en su casa cerca de su cama.
     */
    @Inject(method = "isMatchingEntity", at = @At("HEAD"), cancellable = true)
    private void datapackmobs$ignoreWhileHiding(
        ServerLevel pLevel,
        LivingEntity pOwner,
        LivingEntity pTarget,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if (pOwner instanceof Villager villager
            && villager.entityTags().contains(DefenseTags.HIDING)) {
            cir.setReturnValue(false);
        }
    }
}
