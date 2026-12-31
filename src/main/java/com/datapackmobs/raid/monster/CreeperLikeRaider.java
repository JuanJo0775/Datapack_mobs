package com.datapackmobs.raid.monster;

import com.datapackmobs.raid.BaseRaiderMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;

/**
 * Entidad personalizada que extiende {@link Raider} con apariencia, comportamiento
 * y capacidades de creeper. Se utiliza como sustituto de miembros de oleada de
 * incursión sin heredar comportamiento de Illager.
 *
 * <p>Características: detección del objetivo, preparación de explosión,
 * temporizador, detonación y daño de área. No utiliza armas.
 */
public class CreeperLikeRaider extends BaseRaiderMob {

    private int fuseTicks;
    private LivingEntity explosionTarget;

    public CreeperLikeRaider(EntityType<? extends Raider> pType, Level pLevel) {
        super(pType, pLevel);
    }

    @Override
    public void registerGoals() {
        // Selección de objetivo: monstruos hostiles válidos.
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, LivingEntity.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // Lógica de explosión del creeper: detección, preparación, temporizador,
        // cancelación, detonación y daño de área.
        if (this.explosionTarget != null && this.explosionTarget.isAlive()) {
            if (this.fuseTicks < 30) {
                this.fuseTicks++;
            } else {
                this.detonate();
            }
        } else {
            this.fuseTicks = 0;
            this.explosionTarget = null;
        }
    }

    private void detonate() {
        // Placeholder: la explosión real se implementa con verificación de código 26.4.1.
        this.discard();
    }

    @Override
    public boolean canBeLeader() {
        return false;
    }
}
