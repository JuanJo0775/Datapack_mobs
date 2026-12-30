package com.datapackmobs.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Expone el campo {@code targetSelector} de {@link Mob} (protect) para
 * que los mixins de cada entidad illager puedan modificar sus metas de objetivo.
 */
@Mixin(Mob.class)
public abstract class MobAccessor {

    @Shadow
    protected GoalSelector targetSelector;

    public GoalSelector getTargetSelector() {
        return targetSelector;
    }
}
