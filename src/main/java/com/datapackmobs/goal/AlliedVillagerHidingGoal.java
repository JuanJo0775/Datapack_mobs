package com.datapackmobs.goal;

import com.datapackmobs.defense.DefenseTags;
import java.util.EnumSet;
import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.Vec3;

/**
 * Objetivo de movimiento para que un aldeano se esconda en su casa (cerca de su
 * cama reclamada) durante un evento de defensa del asentamiento.
 *
 * <p>Mientras el villager tenga la etiqueta {@link DefenseTags#HIDING} y tenga
 * memoria {@link MemoryModuleType#HOME} con una cama, se mueve hacia ella y se
 * queda cerca, evitando salir a la calle durante el ataque. No se duerme:
 * simplemente permanece en su casa. Cada aldeano calcula un punto de escondite
 * individual segÃºn su UUID asÃ­ que, aunque varios compartan cama, no se
 * amontonan todos en el mismo sitio.
 *
 * <p>Este goal cancela activamente el pánico y el sueño vanilla del aldeano
 * cada tick para que no huya ni se acuestec en otra cama durante el evento de
 * defensa. Se comporta como en la noche, pero corriendo hacia su casa y
 * quedÃ©ndose ahÃ­ parado.
 */
public class AlliedVillagerHidingGoal extends Goal {

    private static final double HIDE_DISTANCE_SQR = 9.0D; // 3 bloques
    private static final int REPATH_INTERVAL_TICKS = 5;

    private final Villager villager;
    private final Vec3 hideOffset;
    private int nextRepathTick;
    private boolean atHome;

    public AlliedVillagerHidingGoal(Villager pVillager) {
        this.villager = pVillager;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        // Offset determinístico según UUID: cada aldeano se para en un punto
        // distinto alrededor de su cama (1.5 a 4.5 bloques).
        long seed = pVillager.getUUID().getLeastSignificantBits();
        double angle = (seed % 360L) * Math.PI / 180.0D;
        double dist = 1.5D + (Math.abs(seed % 30L)) / 10.0D;
        this.hideOffset = new Vec3(Math.cos(angle) * dist, 0.0D, Math.sin(angle) * dist);
    }

    @Override
    public boolean canUse() {
        if (!villager.entityTags().contains(DefenseTags.HIDING)) {
            return false;
        }
        if (!villager.isAlive()) {
            return false;
        }
        Optional<GlobalPos> home = villager.getBrain().getMemory(MemoryModuleType.HOME);
        if (home.isEmpty()) {
            return false;
        }
        GlobalPos globalPos = home.get();
        if (!globalPos.dimension().equals(villager.level().dimension())) {
            return false;
        }
        return true;
    }

    @Override
    public void start() {
        this.nextRepathTick = 0;
        this.atHome = false;
        // Cancelar pánico y sueño vanilla al iniciar el escondite.
        cancelVanillaBehavior();
    }

    @Override
    public boolean canContinueToUse() {
        // Seguir escondido mientras tenga el tag HIDING y esté vivo,
        // incluso si ya llegó a su cama.
        return villager.entityTags().contains(DefenseTags.HIDING) && villager.isAlive();
    }

    @Override
    public void tick() {
        // Cancela el pánico y sueño vanilla CADA tick para que el aldeano no
        // vuelva a buscar otra cama ni se acuestec durante el evento.
        cancelVanillaBehavior();

        if (--this.nextRepathTick > 0) {
            return;
        }
        this.nextRepathTick = REPATH_INTERVAL_TICKS;

        Optional<GlobalPos> home = villager.getBrain().getMemory(MemoryModuleType.HOME);
        if (home.isEmpty()) {
            return;
        }
        GlobalPos globalPos = home.get();
        double targetX = globalPos.pos().getX() + 0.5D + this.hideOffset.x;
        double targetY = globalPos.pos().getY() + 0.5D;
        double targetZ = globalPos.pos().getZ() + 0.5D + this.hideOffset.z;

        double distSqr = villager.distanceToSqr(targetX, targetY, targetZ);
        if (distSqr <= HIDE_DISTANCE_SQR) {
            // Ya llegó a su casa: quedarse quieto parado.
            this.atHome = true;
            villager.getNavigation().stop();
            villager.getLookControl().setLookAt(targetX, targetY + 1.0D, targetZ);
            return;
        }
        this.atHome = false;
        villager.getNavigation().moveTo(targetX, targetY, targetZ, 1.2D);
        villager.getLookControl().setLookAt(targetX, targetY + 1.0D, targetZ);
    }

    @Override
    public void stop() {
        villager.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /**
     * Cancela el comportamiento vanilla de sueño y pánico del aldeano para
     * que se quede en su casa sin buscar otra cama ni acostarse.
     */
    private void cancelVanillaBehavior() {
        // Borrar objetivos de movimiento y mirada del pánico vanilla.
        villager.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        villager.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);
        villager.getBrain().eraseMemory(MemoryModuleType.IS_PANICKING);
        // Borrar la cama objetivo para que no busque otra cama vacía.
        villager.getBrain().eraseMemory(MemoryModuleType.NEAREST_BED);
        // Despertar al aldeano si está durmiendo.
        if (villager.isSleeping()) {
            villager.stopSleeping();
        }
        villager.setTarget(null);
        villager.getNavigation().stop();
    }
}
