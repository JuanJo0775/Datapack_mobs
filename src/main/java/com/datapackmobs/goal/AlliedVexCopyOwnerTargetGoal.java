package com.datapackmobs.goal;

import com.datapackmobs.hostility.AlliedHostilityRules;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Targeting;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.monster.Vex;

/**
 * Hace que un Vex aliado copie el objetivo de su Evoker solo cuando ese
 * objetivo es un monstruo hostil válido. Sustituye a
 * {@code Vex$VexCopyOwnerTargetGoal}, que en vanilla puede copiar jugadores,
 * aldeanos o golems.
 */
public class AlliedVexCopyOwnerTargetGoal extends TargetGoal {

    private final Vex vex;

    public AlliedVexCopyOwnerTargetGoal(Vex pVex) {
        super(pVex, false);
        this.vex = pVex;
        this.setFlags(EnumSet.of(Goal.Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.getOwnerHostileTarget();
        return target != null
            && this.vex.canAttack(target)
            && !this.vex.isAlliedTo(target);
    }

    @Override
    public void start() {
        LivingEntity target = this.getOwnerHostileTarget();
        if (target != null) {
            this.vex.setTarget(target);
            this.targetMob = target;
        }
        super.start();
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = this.vex.getTarget();
        return target != null
            && target == this.targetMob
            && AlliedHostilityRules.isHostileMonster(target)
            && super.canContinueToUse();
    }

    private LivingEntity getOwnerHostileTarget() {
        LivingEntity owner = this.vex.getOwner();
        if (!(owner instanceof Targeting targeting)) {
            return null;
        }
        LivingEntity target = targeting.getTarget();
        if (target == null
            || !target.isAlive()
            || !AlliedHostilityRules.isHostileMonster(target)) {
            return null;
        }
        return target;
    }
}
