package com.datapackmobs.mixin.vindicator;

import com.datapackmobs.AlliedIllager;
import com.datapackmobs.goal.AlliedGoals;
import com.datapackmobs.mixin.MobAccessor;
import net.minecraft.world.entity.monster.illager.Vindicator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Reemplaza los objetivos vanilla del Vindicator (jugador, aldeano, Iron Golem,
 * alerta en grupo, Johnny) por {@link AlliedGoals}: solo monstruos hostiles y
 * provocación individual.
 */
@Mixin(Vindicator.class)
public abstract class VindicatorMixin implements AlliedIllager {

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void registerAlliedGoals(CallbackInfo ci) {
        AlliedGoals.install((Vindicator) (Object) this,
            ((MobAccessor) this).getTargetSelector());
    }
}
