package com.datapackmobs.mixin.vex;

import com.datapackmobs.AlliedUnit;
import com.datapackmobs.goal.AlliedTargetGoal;
import com.datapackmobs.goal.AlliedVexCopyOwnerTargetGoal;
import com.datapackmobs.mixin.MobAccessor;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.monster.Vex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Convierte a los Vexes invocados por Evokers aliados en unidades aliadas:
 * eliminan los objetivos vanilla contra jugadores y solo atacan monstruos
 * hostiles válidos, copiando el objetivo del Evoker cuando corresponde.
 */
@Mixin(Vex.class)
public abstract class VexMixin implements AlliedUnit {

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void registerAlliedGoals(CallbackInfo ci) {
        Vex vex = (Vex) (Object) this;
        GoalSelector targetSelector = ((MobAccessor) this).getTargetSelector();
        targetSelector.removeAllGoals(goal -> true);
        targetSelector.addGoal(2, new AlliedVexCopyOwnerTargetGoal(vex));
        targetSelector.addGoal(3, new AlliedTargetGoal(vex));
    }
}
