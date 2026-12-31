package com.datapackmobs.mixin.pillager;

import com.datapackmobs.AlliedIllager;
import com.datapackmobs.goal.AlliedGoals;
import com.datapackmobs.mixin.MobAccessor;
import net.minecraft.world.entity.monster.illager.Pillager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Reemplaza los objetivos vanilla del Pillager (jugador, aldeano, Iron Golem,
 * alerta en grupo) por {@link AlliedGoals}: solo monstruos hostiles y
 * provocación individual.
 */
@Mixin(Pillager.class)
public abstract class PillagerMixin implements AlliedIllager {

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void registerAlliedGoals(CallbackInfo ci) {
        AlliedGoals.install((Pillager) (Object) this,
            ((MobAccessor) this).getTargetSelector());
    }
}
