package com.datapackmobs.raid.monster;

import com.datapackmobs.raid.BaseRaiderMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;

/**
 * Entidad personalizada que extiende {@link Raider} con apariencia, comportamiento
 * y capacidades de esqueleto. Se utiliza como sustituto de miembros de oleada de
 * incursión sin heredar comportamiento de Illager.
 *
 * <p>Características: uso de arco a distancia, ataque cuerpo a cuerpo cercano,
 * sensibilidad solar.
 */
public class SkeletonLikeRaider extends BaseRaiderMob {

    public SkeletonLikeRaider(EntityType<? extends Raider> pType, Level pLevel) {
        super(pType, pLevel);
    }

    @Override
    public void registerGoals() {
        // Ataque a distancia con arco.
        this.goalSelector.addGoal(1, new RangedBowAttackGoal(this, 1.0D, 20, 15.0F));
        // Ataque cuerpo a cuerpo cuando el objetivo está cerca.
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, false));
        // Selección de objetivo: monstruos hostiles válidos.
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, LivingEntity.class, true));
    }

    @Override
    public boolean isSunSensitive() {
        return true;
    }

    @Override
    public boolean canBeLeader() {
        return false;
    }
}
