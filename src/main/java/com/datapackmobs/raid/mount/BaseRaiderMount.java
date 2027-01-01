package com.datapackmobs.raid.mount;

import com.datapackmobs.raid.BaseRaiderMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Base común de las monturas de jockey de incursión. Extiende {@link BaseRaiderMob}
 * (y por tanto {@link Raider}) para que montura y jinete Sean dos raiders independientes
 * en {@code groupRaiderMap} (patrón vanilla del ravager + su jinete).
 *
 * <p>Solo se desplaza: persigue al objetivo del jinete vía {@link RideAlongGoal} (prio 0)
 * y no combate por sí misma. No lleva equipamiento ({@code WaveEquipment} la omite).
 */
public abstract class BaseRaiderMount extends BaseRaiderMob {

    protected BaseRaiderMount(EntityType<? extends Raider> pType, Level pLevel) {
        super(pType, pLevel);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new RideAlongGoal(this, 1.15D));
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return this.getFirstPassenger() instanceof LivingEntity living ? living : null;
    }
}