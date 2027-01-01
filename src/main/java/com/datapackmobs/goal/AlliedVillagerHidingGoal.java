package com.datapackmobs.goal;

import com.datapackmobs.defense.DefenseTags;
import java.util.EnumSet;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.behavior.MoveToSkySeeingSpot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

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
    /** Rango (al cuadrado, 96 bloques) para detectar una incursión activa cercana. */
    private static final int RAID_RANGE_SQR = 9216;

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
        if (!villager.isAlive()) {
            return false;
        }
        // Raid ganada (victoria): los aldeanos salen de sus casas hacia un punto con
        // cielo abierto y se quedan parados ahi; ahi la celebracion vanilla
        // (CelebrateVillagersSurvivedRaid) lanza los fuegos artificiales.
        if (villager.level() instanceof ServerLevel serverLevel && isRaidVictory(serverLevel)) {
            return true;
        }
        if (!isHidingOrUnderRaidAttack()) {
            return false;
        }
        Optional<GlobalPos> home = villager.getBrain().getMemory(MemoryModuleType.HOME);
        if (home.isEmpty()) {
            return false;
        }
        GlobalPos globalPos = home.get();
        return globalPos.dimension().equals(villager.level().dimension());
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
        // Seguir escondido mientras esté marcado (defensa) o haya incursión activa cerca,
        // y esté vivo, incluso si ya llegó a su cama.
        if (!villager.isAlive()) {
            return false;
        }
        if (villager.level() instanceof ServerLevel serverLevel && isRaidVictory(serverLevel)) {
            return true;
        }
        return isHidingOrUnderRaidAttack();
    }

    /**
     * true si el aldeano debe esconderse: está marcado con {@link DefenseTags#HIDING}
     * (evento de defensa) O hay una incursión activa cerca (raids de monstruos). Así el
     * aldeano huye y se esconde en su casa también durante una raid, igual que en defensa.
     */
    private boolean isHidingOrUnderRaidAttack() {
        if (villager.entityTags().contains(DefenseTags.HIDING)) {
            return true;
        }
        if (!(villager.level() instanceof ServerLevel serverLevel)) {
            return false;
        }
        Raid raid = serverLevel.getRaids().getNearbyRaid(villager.blockPosition(), RAID_RANGE_SQR);
        // Solo se esconden cuando la primera oleada ya aparecio: antes (fase pre-raid)
        // los aldeanos suenan la campana vanilla (RingBell) como aviso de incursion.
        return raid != null && raid.isActive() && !raid.isOver() && raid.hasFirstWaveSpawned();
    }

    /**
     * true si hay una incursion cercana ya ganada (fase de victoria/celebracion).
     * Durante esa fase el aldeano deja de esconderse y sale de su casa.
     */
    private boolean isRaidVictory(ServerLevel pLevel) {
        Raid raid = pLevel.getRaids().getNearbyRaid(villager.blockPosition(), RAID_RANGE_SQR);
        return raid != null && raid.isVictory();
    }

    /**
     * Fase de victoria de raid: el aldeano sale de su casa hacia un punto con el
     * cielo descubierto y se queda parado. Desde ahi la celebracion vanilla
     * (CelebrateVillagersSurvivedRaid, actividad RAID) lanza los fuegos artificiales.
     */
    private void tickVictoryExit(ServerLevel pLevel) {
        // Despertar si estaba durmiendo para poder salir.
        if (villager.isSleeping()) {
            villager.stopSleeping();
        }
        // Ya esta al raso: quedarse quieto parado (ahi empieza la celebracion vanilla).
        if (pLevel.canSeeSky(villager.blockPosition())) {
            villager.getNavigation().stop();
            return;
        }
        // Todavia dentro de casa: buscar una posicion al raso cerca y correr hacia ella.
        if (--this.nextRepathTick > 0) {
            return;
        }
        this.nextRepathTick = REPATH_INTERVAL_TICKS;
        BlockPos skyPos = findSkyPos(pLevel);
        if (skyPos != null) {
            villager.getNavigation().moveTo(
                skyPos.getX() + 0.5D, skyPos.getY(), skyPos.getZ() + 0.5D, 1.4D);
        }
    }

    /**
     * Busca una posicion cercana con el cielo descubierto, igual que el vanilla
     * MoveToSkySeeingSpot: intentos aleatorios alrededor del aldeano y se queda con
     * el primero sin bloques encima. Sirve para que salga de su casa en la victoria.
     */
    @Nullable
    private BlockPos findSkyPos(ServerLevel pLevel) {
        BlockPos pos = villager.blockPosition();
        for (int i = 0; i < 20; i++) {
            BlockPos randomPos = pos.offset(
                villager.getRandom().nextInt(20) - 10,
                villager.getRandom().nextInt(6) - 3,
                villager.getRandom().nextInt(20) - 10);
            if (MoveToSkySeeingSpot.hasNoBlocksAbove(pLevel, villager, randomPos)) {
                return randomPos;
            }
        }
        return null;
    }

    @Override
    public void tick() {
        // Raid ganada: salir de casa hacia un punto con cielo y quedarse parado.
        if (villager.level() instanceof ServerLevel serverLevel && isRaidVictory(serverLevel)) {
            tickVictoryExit(serverLevel);
            return;
        }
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
        // Corren hacia su casa (huida urgente al refugio), no caminan calmados.
        villager.getNavigation().moveTo(targetX, targetY, targetZ, 1.6D);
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
        // NO se detiene la navegación aquí: se llamaría cada tick y cancelaría el camino
        // hacia su casa, dejándolo inmóvil. La parada al llegar la hace la rama atHome.
    }
}
