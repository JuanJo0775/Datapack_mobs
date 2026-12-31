package com.datapackmobs.mixin.evoker;

import com.datapackmobs.AlliedIllager;
import com.datapackmobs.goal.AlliedGoals;
import com.datapackmobs.mixin.MobAccessor;
import net.minecraft.world.entity.monster.illager.Evoker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Reemplaza los objetivos vanilla del Evoker (jugador, aldeano, Iron Golem,
 * alerta en grupo) por {@link AlliedGoals}: solo monstruos hostiles y
 * provocación individual.
 */
@Mixin(Evoker.class)
public abstract class EvokerMixin implements AlliedIllager {

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void registerAlliedGoals(CallbackInfo ci) {
        AlliedGoals.install((Evoker) (Object) this,
            ((MobAccessor) this).getTargetSelector());
    }
}
