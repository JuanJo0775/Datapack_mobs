package com.datapackmobs.mixin;

import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Expone el campo {@code targetType} de {@link NearestAttackableTargetGoal}
 * para poder identificar qué clase de entidad está buscando cada goal.
 */
@Mixin(NearestAttackableTargetGoal.class)
public abstract class NearestAttackableTargetGoalAccessor {

    @Shadow
    protected Class<?> targetType;

    public Class<?> getTargetType() {
        return targetType;
    }
}
