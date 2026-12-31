package com.datapackmobs.mixin;

import com.datapackmobs.AlliedUnit;
import com.datapackmobs.hostility.AlliedHostilityRules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Red de seguridad central para que las unidades aliadas no conserven ni
 * reciban objetivos que no cumplan {@link AlliedHostilityRules#isAllowedTarget}.
 * Cubre objetivos restaurados de una partida guardada o asignados por goals o
 * mods externos que esquiven los goals aliados.
 */
@Mixin(Mob.class)
public abstract class MobMixin {

    @Shadow
    private LivingEntity target;

    @Inject(method = "setTarget", at = @At("TAIL"))
    private void datapackmobs$clearInvalidAlliedTarget(LivingEntity pTarget, CallbackInfo ci) {
        Mob mob = (Mob) (Object) this;
        if (this.target == null) {
            return;
        }
        // Los defensores del evento (incluido un Iron Golem convocado, que no
        // implementa AlliedUnit) no persiguen durante la retirada ni fuera del
        // limite del asentamiento.
        if (AlliedHostilityRules.isRetreating(mob)
            || !AlliedHostilityRules.isWithinEventLeash(mob, this.target)) {
            this.target = null;
            return;
        }
        if (mob instanceof AlliedUnit
            && !mob.isAlliedTo(this.target)
            && !AlliedHostilityRules.isAllowedTarget(mob, this.target)) {
            this.target = null;
        }
    }

    @Inject(method = "getTarget", at = @At("RETURN"), cancellable = true)
    private void datapackmobs$filterInvalidAlliedTarget(CallbackInfoReturnable<LivingEntity> cir) {
        Mob mob = (Mob) (Object) this;
        LivingEntity current = cir.getReturnValue();
        if (current == null) {
            return;
        }
        if (AlliedHostilityRules.isRetreating(mob)
            || !AlliedHostilityRules.isWithinEventLeash(mob, current)) {
            this.target = null;
            cir.setReturnValue(null);
            return;
        }
        if (!(mob instanceof AlliedUnit)) {
            return;
        }
        if (mob.isAlliedTo(current)) {
            // La Witch necesita poder fijar temporalmente a un aliado herido
            // como objetivo de soporte; solo ella puede tener aliados como target.
            if (mob != current
                && mob instanceof net.minecraft.world.entity.monster.Witch
                && AlliedHostilityRules.isHealableFriendly(current)) {
                return;
            }
            this.target = null;
            cir.setReturnValue(null);
            return;
        }
        if (!AlliedHostilityRules.isAllowedTarget(mob, current)) {
            this.target = null;
            cir.setReturnValue(null);
        }
    }
}
