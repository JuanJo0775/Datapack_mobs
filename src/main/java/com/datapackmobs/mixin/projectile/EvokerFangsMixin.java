package com.datapackmobs.mixin.projectile;

import com.datapackmobs.AlliedUnit;
import com.datapackmobs.hostility.AlliedHostilityRules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.EvokerFangs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Los fangs de un Evoker aliado solo dañan a monstruos hostiles válidos.
 * Nunca dañan a jugadores, aldeanos, golems ni a otros aliados, aunque estén
 * dentro del área de efecto.
 */
@Mixin(EvokerFangs.class)
public abstract class EvokerFangsMixin {

    @Inject(method = "dealDamageTo", at = @At("HEAD"), cancellable = true)
    private void datapackmobs$onlyDamageHostileMonsters(
        LivingEntity pTarget,
        CallbackInfo ci
    ) {
        EvokerFangs fangs = (EvokerFangs) (Object) this;
        LivingEntity owner = fangs.getOwner();
        if (owner instanceof AlliedUnit
            && !AlliedHostilityRules.isHostileMonster(pTarget)) {
            ci.cancel();
        }
    }
}
