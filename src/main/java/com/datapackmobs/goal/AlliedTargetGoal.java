package com.datapackmobs.goal;

import com.datapackmobs.AlliedIllager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;

/**
 * Objetivo de IA que hace que una entidad illager aliada ataque únicamente
 * monstruos hostiles naturales (Zombie, Skeleton, Creeper, Spider, Slime, etc.),
 * sin atacar a jugadores, aldeanos, Iron Golems ni a otros aliados del mod.
 */
public class AlliedTargetGoal extends NearestAttackableTargetGoal<LivingEntity> {

    public AlliedTargetGoal(Mob pMob) {
        super(pMob, LivingEntity.class, true);
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.mob.getTarget();
        if (target == null) {
            return false;
        }
        return isHostileMonster(target);
    }

    private static boolean isHostileMonster(LivingEntity pEntity) {
        return pEntity instanceof Monster
            && !(pEntity instanceof AlliedIllager);
    }
}
