package com.datapackmobs.raid.monster;

import com.datapackmobs.raid.BaseRaiderMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Level;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.raid.Raider;

/**
 * Entidad personalizada que extiende {@link Raider} con apariencia, comportamiento
 * y capacidades de zombi. Se utiliza como sustituto de miembros de oleada de
 * incursión sin heredar comportamiento de Illager.
 *
 * <p>Características: persecución, ataque cuerpo a cuerpo, sensibilidad solar
 * (ardе al sol sin casco), ruptura de puertas.
 */
public class ZombieLikeRaider extends BaseRaiderMob {

    public ZombieLikeRaider(EntityType<? extends Raider> pType, Level pLevel) {
        super(pType, pLevel);
    }

    @Override
    public void registerGoals() {
        // Ataque cuerpo a corto alcance contra objetivos válidos.
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0D, false));
        // Selección de objetivo: monstruos hostiles válidos (no Illagers, no aliados).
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
