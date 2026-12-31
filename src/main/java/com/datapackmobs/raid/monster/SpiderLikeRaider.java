package com.datapackmobs.raid.monster;

import com.datapackmobs.raid.BaseRaiderMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;

/**
 * Entidad personalizada que extiende {@link Raider} con apariencia, comportamiento
 * y capacidades de araña. Se utiliza como sustituto de miembros de oleada de
 * incursión sin heredar comportamiento de Illager.
 *
 * <p>Características: movimiento, ataque por salto/mordisco, escalada de paredes,
 * condiciones de agresividad (neutral con luz alta).
 */
public class SpiderLikeRaider extends BaseRaiderMob {

    public SpiderLikeRaider(EntityType<? extends Raider> pType, Level pLevel) {
        super(pType, pLevel);
    }

    @Override
    public void registerGoals() {
        // Ataque cuerpo a cuerpo (mordisco/salto).
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0D, false));
        // Selección de objetivo: monstruos hostiles válidos.
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, LivingEntity.class, true));
    }

    @Override
    public boolean canBeLeader() {
        return false;
    }
}
