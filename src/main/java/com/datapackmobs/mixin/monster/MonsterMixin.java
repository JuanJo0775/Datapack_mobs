package com.datapackmobs.mixin.monster;

import com.datapackmobs.goal.AlliedUnitTargetGoal;
import com.datapackmobs.mixin.MobAccessor;
import net.minecraft.world.entity.monster.Monster;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Añade un objetivo de targeting a los monstruos hostiles (Zombie, Skeleton,
 * Creeper, Spider, Slime, etc.) para que ataquen a unidades aliadas
 * (Pillager, Vindicator, Evoker, Witch, Ravager, SnowGolem, Vex), igual que
 * atacan a aldeanos.
 */
@Mixin(Monster.class)
public abstract class MonsterMixin {

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void registerAlliedUnitTarget(CallbackInfo ci) {
        Monster mob = (Monster) (Object) this;
        ((MobAccessor) this).getTargetSelector().addGoal(4, new AlliedUnitTargetGoal(mob));
    }
}
