package com.datapackmobs.mixin.witch;

import com.datapackmobs.goal.AlliedTargetGoal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Witch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Iterator;
import java.util.List;

/**
 * Elimina el objetivo de atacar al jugador de la Witch,
 * y lo reemplaza por {@link AlliedTargetGoal} que solo ataca monstruos hostiles.
 */
@Mixin(Witch.class)
public abstract class WitchMixin {

    @Shadow
    protected GoalSelector targetSelector;

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void registerAlliedGoals(CallbackInfo ci) {
        List<?> goals = getGoalsList(targetSelector);
        Iterator<?> it = goals.iterator();
        while (it.hasNext()) {
            Object goal = it.next();
            if (goal instanceof NearestAttackableTargetGoal) {
                it.remove();
            }
        }
        targetSelector.addGoal(2, new AlliedTargetGoal((Witch) (Object) this));
    }

    @SuppressWarnings("unchecked")
    private static List<?> getGoalsList(GoalSelector pSelector) {
        try {
            java.lang.reflect.Field field = pSelector.getClass().getDeclaredField("goals");
            field.setAccessible(true);
            return (List<?>) field.get(pSelector);
        } catch (Exception e) {
            return new java.util.ArrayList<>();
        }
    }
}
