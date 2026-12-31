package com.datapackmobs.mixin;

import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Permite modificar la bandera {@code alertOthers} de {@link HurtByTargetGoal}
 * para evitar la provocación en cascada entre illagers aliados.
 */
@Mixin(HurtByTargetGoal.class)
public abstract class HurtByTargetGoalAccessor {

    @Shadow
    protected boolean alertOthers;

    public void setAlliedAlertOthers(boolean pAlertOthers) {
        this.alertOthers = pAlertOthers;
    }

    public boolean getAlliedAlertOthers() {
        return alertOthers;
    }
}
