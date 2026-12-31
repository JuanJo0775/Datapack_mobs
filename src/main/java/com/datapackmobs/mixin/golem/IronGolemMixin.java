package com.datapackmobs.mixin.golem;

import com.datapackmobs.AlliedUnit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Impide que los Iron Golems adquieran o conserven como objetivo a los
 * aliados del mod (Pillager, Vindicator, Evoker, Witch, Ravager y Vexes
 * aliados), manteniendo intacto su ataque contra monstruos hostiles.
 *
 * <p>Cubre las tres vias vanilla de adquisicion:
 * <ul>
 *   <li>{@code canAttack}: la comprueban {@code TargetingConditions} y
 *       {@code HurtByTargetGoal}/{@code NearestAttackableTargetGoal}.</li>
 *   <li>{@code doPush}: asigna objetivo directamente a entidades
 *       {@code Enemy} con probabilidad 1/20.</li>
 * </ul>
 * {@code DefendVillageTargetGoal} solo apunta a jugadores, por lo que no
 * afecta a los aliados.
 */
@Mixin(IronGolem.class)
public abstract class IronGolemMixin {

    @Inject(method = "canAttack", at = @At("HEAD"), cancellable = true)
    private void datapackmobs$doNotAttackAlliedUnits(
        LivingEntity pTarget,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if (pTarget instanceof AlliedUnit) {
            cir.setReturnValue(false);
        }
    }

    @Redirect(
        method = "doPush",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/animal/golem/IronGolem;setTarget(Lnet/minecraft/world/entity/LivingEntity;)V"
        )
    )
    private void datapackmobs$doNotPushTargetAlliedUnits(
        IronGolem pGolem,
        LivingEntity pTarget
    ) {
        if (!(pTarget instanceof AlliedUnit)) {
            pGolem.setTarget(pTarget);
        }
    }
}
