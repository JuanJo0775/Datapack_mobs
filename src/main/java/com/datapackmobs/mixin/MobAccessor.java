package com.datapackmobs.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Expone el campo {@code targetSelector} de {@link Mob} para que los mixins
 * de cada entidad illager puedan modificar sus metas de objetivo.
 */
@Mixin(Mob.class)
public interface MobAccessor {

    @Accessor("targetSelector")
    GoalSelector getTargetSelector();

    @Accessor("goalSelector")
    GoalSelector getGoalSelector();
}
