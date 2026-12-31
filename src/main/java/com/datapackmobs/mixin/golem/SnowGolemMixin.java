package com.datapackmobs.mixin.golem;

import com.datapackmobs.AlliedUnit;
import com.datapackmobs.goal.AlliedTargetGoal;
import com.datapackmobs.mixin.MobAccessor;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Convierte a los Snow Golems en unidades aliadas: dejan de atacar a mobs
 * cualesquiera y solo apuntan a monstruos hostiles validos, igual que el
 * resto de aliados. Asi los Snow Golems convocados por el evento de defensa
 * no atacan a jugadores, aldeanos, golems ni illagers aliados.
 */
@Mixin(SnowGolem.class)
public abstract class SnowGolemMixin implements AlliedUnit {

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void registerAlliedGoals(CallbackInfo ci) {
        SnowGolem golem = (SnowGolem) (Object) this;
        GoalSelector targetSelector = ((MobAccessor) this).getTargetSelector();
        targetSelector.removeAllGoals(goal -> true);
        targetSelector.addGoal(1, new AlliedTargetGoal(golem));
    }
}
