package com.datapackmobs.raid.mixin;

import com.datapackmobs.AlliedUnit;
import net.minecraft.world.entity.raid.Raider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Desliga a los defensores aliados de las incursiones.
 *
 * <p>Los illagers aliados del mod (Pillager/Vindicator/Evoker/Witch/Ravager marcados como
 * {@link AlliedUnit}) extienden {@link Raider} y, por defecto, {@code Raider.aiStep} los une
 * automáticamente a cualquier incursión cercana (y {@code PathfindToRaidGoal.recruitNearby}
 * también los recluta). Eso los contaba como miembros de la oleada: la barra roja sumaba a los
 * defensores y, como siguen vivos peleando, {@code getTotalRaidersAlive()} nunca llegaba a 0 y
 * bloqueaba la siguiente oleada.
 *
 * <p>Este mixin hace que {@code canJoinRaid()} devuelva {@code false} para todo {@link AlliedUnit},
 * de modo que los defensores NO entran en la incursión (ni por auto-une ni por reclutamiento).
 * Los monstruos custom de raid ({@code BaseRaiderMob}) no son {@link AlliedUnit}, así que siguen
 * uniéndose normalmente vía {@code Raid.spawnGroup}/{@code joinRaid}.
 */
@Mixin(Raider.class)
public abstract class RaiderAlliedJoinMixin {

    @Inject(method = "canJoinRaid", at = @At("HEAD"), cancellable = true)
    private void datapackmobs$preventAlliedFromJoiningRaid(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof AlliedUnit) {
            cir.setReturnValue(false);
        }
    }
}