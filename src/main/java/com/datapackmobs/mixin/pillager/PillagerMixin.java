package com.datapackmobs.mixin.pillager;

import com.datapackmobs.goal.AlliedTargetGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.illager.Pillager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Iterator;
import java.util.List;

/**
 * Elimina los objetivos de atacar al jugador y al aldeano del Pillager,
 * y los reemplaza por {@link AlliedTargetGoal} que solo ataca monstruos hostiles.
 */
@Mixin(Pillager.class)
public abstract class PillagerMixin {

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
        targetSelector.addGoal(2, new AlliedTargetGoal((Pillager) (Object) this));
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
