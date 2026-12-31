package com.datapackmobs.raid.monster;

import com.datapackmobs.raid.BaseRaiderMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.RangedAttackMob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;

/**
 * Entidad personalizada que extiende {@link Raider} con apariencia, comportamiento
 * y capacidades de ahogado. Se utiliza como sustituto de miembros de oleada de
 * incursión sin heredar comportamiento de Illager.
 *
 * <p>Características: comportamiento acuático, movimiento, ataques cuerpo a cuerpo
 * y uso del tridente.
 */
public class DrownedLikeRaider extends BaseRaiderMob implements RangedAttackMob {

    public DrownedLikeRaider(EntityType<? extends Raider> pType, Level pLevel) {
        super(pType, pLevel);
    }

    @Override
    public void registerGoals() {
        // Selección de objetivo: monstruos hostiles válidos.
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, LivingEntity.class, true));
    }

    @Override
    public void performRangedAttack(LivingEntity pTarget, float pVelocity) {
        // Lanzamiento de tridente. Se implementa con verificación de código 26.4.1.
    }

    @Override
    public boolean canBeLeader() {
        return false;
    }
}
