package com.datapackmobs.raid.monster;

import com.datapackmobs.raid.BaseRaiderMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;

/**
 * Entidad personalizada que extiende {@link Raider} con apariencia, comportamiento
 * y capacidades de slime. Se utiliza como sustituto de miembros de oleada de
 * incursión sin heredar comportamiento de Illager.
 *
 * <p>Características: tamaño, salto, contacto directo, daño, división al morir.
 * No utiliza armas.
 */
public class SlimeLikeRaider extends BaseRaiderMob {

    public SlimeLikeRaider(EntityType<? extends Raider> pType, Level pLevel) {
        super(pType, pLevel);
    }

    @Override
    public void registerGoals() {
        // Selección de objetivo: monstruos hostiles válidos.
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, LivingEntity.class, true));
    }

    @Override
    public boolean canBeLeader() {
        return false;
    }
}
