package com.datapackmobs.defense;

import com.datapackmobs.DatapackMobsMod;
import com.datapackmobs.defense.DefenseEventData.Cooldown;
import com.datapackmobs.defense.DefenseEventData.Defender;
import com.datapackmobs.defense.DefenseEventData.DefenseEvent;
import com.datapackmobs.goal.AlliedPatrolGoal;
import com.datapackmobs.goal.AlliedRetreatGoal;
import com.datapackmobs.goal.AlliedTargetGoal;
import com.datapackmobs.hostility.AlliedHostilityRules;
import com.datapackmobs.mixin.MobAccessor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BannerPatterns;

/**
 * Gestiona el evento de defensa del asentamiento (Fase 2).
 *
 * <p>Separado del sistema vanilla de raids: usa su propio estado persistente
 * ({@link DefenseEventData}), se activa al tocar una campana o usar un cuerno
 * de cabra, exige un asentamiento con aldeano vivo y cama reclamada, una
 * amenaza valida y un cooldown, y convoca una fuerza aliada temporal que
 * escala de forma limitada, vigila la zona y se retira caminando.
 */
public final class DefenseEventManager {

    private static final double ACTIVATION_SETTLEMENT_RADIUS = 64.0D;
    private static final double SETTLEMENT_RETAIN_RADIUS = 96.0D;
    private static final double PLAYER_ACTIVATION_RADIUS = 64.0D;
    private static final double DUPLICATE_EVENT_RADIUS = 96.0D;

    private static final double ACTIVATION_THREAT_RADIUS = 40.0D;
    private static final double ACTIVATION_THREAT_VERTICAL = 16.0D;
    private static final double ACTIVATION_THREAT_NEAR_VILLAGER = 32.0D;
    private static final double ACTIVATION_THREAT_NEAR_CENTER = 20.0D;

    private static final double EVENT_THREAT_RADIUS = 56.0D;
    private static final double EVENT_THREAT_VERTICAL = 24.0D;
    private static final double EVENT_THREAT_NEAR_VILLAGER = 40.0D;
    private static final double EVENT_THREAT_NEAR_CENTER = 32.0D;

    private static final long VIGILANCE_TICKS = 1200L;
    private static final long STAGE2_DELAY_TICKS = 600L;
    private static final long STAGE3_DELAY_TICKS = 900L;
    private static final long RETREAT_MAX_TICKS = 900L;
    private static final long RETREAT_HARD_TIMEOUT_TICKS = 1800L;
    private static final long MAX_EVENT_DURATION_TICKS = 7200L;
    private static final long COOLDOWN_TICKS = 3600L;

    private static final int STAGE2_SCORE = 5;
    private static final int STAGE3_SCORE = 9;
    private static final int RAVAGER_SCORE = 10;
    private static final float RAVAGER_CHANCE = 0.45F;

    private static final int MAX_TOTAL_SPAWNED = 20;
    private static final double RETREAT_DONE_DISTANCE = 32.0D;

    /** Rango (al cuadrado, 96 bloques) para considerar que hay una incursión que retiene a los defensores. */
    private static final int RAID_HOLD_RANGE_SQR = 9216;
    private static final double RESIDENT_GOLEM_CHECK_RADIUS = 40.0D;

    /** Cooldown entre rellenados manuales (campana o cuerno), en ticks. */
    private static final long REFILL_COOLDOWN_TICKS = 100L;

    /** Intervalo entre oleadas de refuerzo mientras hay amenaza (ticks). */
    private static final long REINFORCE_INTERVAL_TICKS = 600L;

    /** Bossbars activas por id de evento. No se persisten: se reconstruyen al cargar. */
    private static final Map<String, ServerBossEvent> BOSS_BARS = new HashMap<>();

    private DefenseEventManager() {
    }

    /** Devuelve o crea la bossbar de un evento activo. */
    private static ServerBossEvent getBossBar(DefenseEvent pEvent) {
        return BOSS_BARS.computeIfAbsent(pEvent.id, id -> new ServerBossEvent(
            java.util.UUID.randomUUID(),
            Component.literal("Defensa del asentamiento"),
            BossBarColor.WHITE,
            BossBarOverlay.PROGRESS));
    }

    /** Elimina y limpia la bossbar de un evento terminado. */
    private static void removeBossBar(DefenseEvent pEvent) {
        ServerBossEvent bar = BOSS_BARS.remove(pEvent.id);
        if (bar != null) {
            bar.removeAllPlayers();
        }
    }

    /** Actualiza la bossbar de un evento para los jugadores cercanos. */
    private static void updateBossBar(ServerLevel pLevel, DefenseEvent pEvent, int pLivingDefenders) {
        ServerBossEvent bar = getBossBar(pEvent);
        BlockPos center = pEvent.center();
        Vec3 centerVec = Vec3.atCenterOf(center);
        double radiusSq = 80.0D * 80.0D;
        // Eliminamos jugadores que ya no esten cerca o murieron.
        List<ServerPlayer> toRemove = new ArrayList<>();
        for (ServerPlayer player : bar.getPlayers()) {
            if (!player.isAlive() || player.position().distanceToSqr(centerVec) > radiusSq) {
                toRemove.add(player);
            }
        }
        for (ServerPlayer player : toRemove) {
            bar.removePlayer(player);
        }
        // Agregamos jugadores cercanos que no esten ya en la barra.
        List<ServerPlayer> players = pLevel.getPlayers(
            player -> player.isAlive() && player.position().distanceToSqr(centerVec) <= radiusSq);
        for (ServerPlayer player : players) {
            bar.addPlayer(player);
        }
        int expected = Math.max(1, Math.min(pEvent.stage * 3, MAX_TOTAL_SPAWNED));
        float progress = Math.clamp((float) pLivingDefenders / (float) expected, 0.0F, 1.0F);
        bar.setProgress(progress);
        bar.setName(Component.literal("Defensa del asentamiento - defensores: " + pLivingDefenders));
    }

    /**
     * Punto de entrada desde la campana o el cuerno de cabra.
     * Devuelve true si el evento se ha iniciado.
     */
    public static boolean tryActivate(
        ServerLevel pLevel,
        ServerPlayer pPlayer,
        BlockPos pOrigin,
        String pSource
    ) {
        if (pPlayer == null || !pPlayer.isAlive() || pPlayer.isSpectator()) {
            return false;
        }
        long now = pLevel.getGameTime();
        SettlementInfo settlement = findSettlement(pLevel, pOrigin, ACTIVATION_SETTLEMENT_RADIUS);
        if (settlement == null) {
            logDenied(pPlayer, pSource, "sin aldeano vivo con cama reclamada");
            return false;
        }
        BlockPos center = settlement.center;
        Vec3 centerVec = Vec3.atCenterOf(center);
        if (pPlayer.position().distanceToSqr(centerVec)
            > PLAYER_ACTIVATION_RADIUS * PLAYER_ACTIVATION_RADIUS) {
            logDenied(pPlayer, pSource, "jugador demasiado lejos del asentamiento");
            return false;
        }

        DefenseEventData data = DefenseEventData.getOrCreate(pLevel);
        boolean dirty = data.prune(now);
        double duplicateRadiusSq = DUPLICATE_EVENT_RADIUS * DUPLICATE_EVENT_RADIUS;
        for (DefenseEvent active : data.events) {
            if (horizontalDistSqr(active.center(), center) <= duplicateRadiusSq) {
                if (dirty) {
                    data.setDirty();
                }
                // Re-llenar el evento activo existente en lugar de denegar.
                // El jugador puede seguir tocando la campana/cuerno para
                // rellenar UN defensor por toque, con un cooldown entre toques.
                int livingCount = countLivingDefenders(pLevel, active);
                int space = MAX_TOTAL_SPAWNED - livingCount;
                if (space > 0
                    && now - active.lastRefillTime >= REFILL_COOLDOWN_TICKS) {
                    List<LivingEntity> threats = findThreats(pLevel, center, settlement.villagers, true);
                    if (spawnDefender(pLevel, active, pickDefenderType(active.stage, pLevel, center, active), center, threats) != null) {
                        active.lastRefillTime = now;
                        dirty = true;
                        data.setDirty();
                        DatapackMobsMod.LOGGER.info(
                            "Settlement defense refilled at {} via {} (+1 defender, living={})",
                            center, pPlayer.getScoreboardName(), livingCount + 1);
                    }
                } else if (space <= 0) {
                    logDenied(pPlayer, pSource, "asentamiento al maximo de defensores (10)");
                } else {
                    long remaining = REFILL_COOLDOWN_TICKS - (now - active.lastRefillTime);
                    logDenied(pPlayer, pSource, "espera al proximo refill (" + remaining + " ticks)");
                }
                return true;
            }
        }
        long cooldown = data.cooldownRemaining(center, DUPLICATE_EVENT_RADIUS, now);
        if (cooldown > 0L) {
            if (dirty) {
                data.setDirty();
            }
            logDenied(pPlayer, pSource, "asentamiento en cooldown (" + cooldown + " ticks)");
            return false;
        }

        List<LivingEntity> threats = findThreats(pLevel, center, settlement.villagers, false);
        if (threats.isEmpty()) {
            if (dirty) {
                data.setDirty();
            }
            logDenied(pPlayer, pSource, "sin amenazas validas cerca");
            return false;
        }

        DefenseEvent event = new DefenseEvent(UUID.randomUUID().toString(), center, now);
        data.events.add(event);
        data.setDirty();

        spawnStage1(pLevel, event, center, threats);
        if (event.defenders.isEmpty()) {
            data.events.remove(event);
            data.setDirty();
            logDenied(pPlayer, pSource, "no se pudo encontrar sitio para convocar defensores");
            return false;
        }
        // Llamado a la defensa: cuerno de raid (RAID_HORN), el sonido de cuerno icónico que sí
        // se escucha bien (el de cabra resultaba flojo). Los defensores responden al llegar con
        // su propio cuerno (ver spawnDefender).
        pLevel.playSound(
            null,
            center.getX() + 0.5D,
            center.getY() + 0.5D,
            center.getZ() + 0.5D,
            SoundEvents.RAID_HORN,
            SoundSource.PLAYERS,
            2.0F,
            1.0F);
        data.setDirty();
        DatapackMobsMod.LOGGER.info(
            "Settlement defense started at {} by {} via {} (threats={})",
            center, pPlayer.getScoreboardName(), pSource, threats.size());
        return true;
    }

    /** Tick por dimension, una vez por segundo. */
    public static void onEndLevelTick(ServerLevel pLevel) {
        if (pLevel.getGameTime() % 20L != 0L) {
            return;
        }
        DefenseEventData data = DefenseEventData.getIfPresent(pLevel);
        if (data == null) {
            return;
        }
        long now = pLevel.getGameTime();
        boolean dirty = data.prune(now);

        // Limpia entidades marcadas de eventos que ya no existen (por ejemplo,
        // defensores que estaban en chunks descargados cuando termino el evento).
        for (Entity entity : pLevel.getAllEntities()) {
            String eventId = DefenseTags.eventId(entity);
            if (eventId != null && data.findEvent(eventId) == null) {
                entity.discard();
            }
        }

        List<DefenseEvent> ended = new ArrayList<>();
        for (DefenseEvent event : data.events) {
            if (tickEvent(pLevel, event, now, ended)) {
                dirty = true;
            }
        }
        for (DefenseEvent event : ended) {
            data.events.remove(event);
            data.addCooldown(event.center(), now + COOLDOWN_TICKS);
            removeBossBar(event);
            unmarkVillagersHiding(pLevel, event);
            DatapackMobsMod.LOGGER.info(
                "Settlement defense ended at {} (event {})", event.center(), event.id);
            dirty = true;
        }
        if (dirty) {
            data.setDirty();
        }
    }

    /**
     * Avanza un evento. Devuelve true si hubo cambios que guardar. Los eventos
     * terminados se anaden a {@code pEnded}.
     */
    private static boolean tickEvent(
        ServerLevel pLevel,
        DefenseEvent pEvent,
        long pNow,
        List<DefenseEvent> pEnded
    ) {
        boolean dirty = false;
        BlockPos center = pEvent.center();

        // Resolver defensores cargados y descartar registros de muertos.
        List<Mob> livingDefenders = new ArrayList<>();
        Iterator<Defender> defenderIt = pEvent.defenders.iterator();
        while (defenderIt.hasNext()) {
            Defender defender = defenderIt.next();
            Entity entity = pLevel.getEntity(defender.uuid);
            if (entity == null) {
                // Si el chunk de su ultima posicion conocida esta cargado y la
                // entidad ya no existe, ha muerto o sido eliminada.
                if (defender.lastPos != null && pLevel.isLoaded(defender.lastPos)) {
                    defenderIt.remove();
                    dirty = true;
                }
                continue;
            }
            if (!(entity instanceof Mob mob) || !entity.isAlive() || entity.isRemoved()) {
                defenderIt.remove();
                dirty = true;
                continue;
            }
            if (defender.lastPos == null
                || defender.lastPos.getX() >> 4 != mob.blockPosition().getX() >> 4
                || defender.lastPos.getZ() >> 4 != mob.blockPosition().getZ() >> 4) {
                defender.lastPos = mob.blockPosition();
                dirty = true;
            }
            livingDefenders.add(mob);
        }

        SettlementInfo settlement = findSettlement(pLevel, center, SETTLEMENT_RETAIN_RADIUS);
        List<LivingEntity> settlementVillagers = settlement == null ? List.of() : settlement.villagers;

        // Si murieron todos los defensores pero hay amenazas y cupo, el evento
        // sigue vivo: se reponen defensores dentro del tope de 10. Solo termina
        // si no se pueden convocar más (tope alcanzado) o no hay amenaza.
        if (pEvent.defenders.isEmpty()) {
            boolean threatsPresent = hasThreats(pLevel, center, settlementVillagers);
            if (pEvent.totalSpawned >= MAX_TOTAL_SPAWNED || !threatsPresent) {
                pEnded.add(pEvent);
                removeBossBar(pEvent);
                unmarkVillagersHiding(pLevel, pEvent);
                return true;
            }
            // Hay amenazas y cupo: no terminar, intentar re-generar la horda.
        }

        if (DefenseEventData.PHASE_RETREAT.equals(pEvent.phase)) {
            boolean ret = tickRetreat(pLevel, pEvent, center, pNow, livingDefenders, pEnded) || dirty;
            updateBossBar(pLevel, pEvent, livingDefenders.size());
            return ret;
        }

        // La duración máxima NO retira mientras haya una incursión activa cerca (los defensores
        // se quedan hasta acabar la raid). Si no hay aldea, el evento sí termina.
        if (settlement == null
            || (pNow - pEvent.startTime >= MAX_EVENT_DURATION_TICKS && !isRaidActiveNear(pLevel, center))) {
            unmarkVillagersHiding(pLevel, pEvent);
            beginRetreat(pEvent, pNow, livingDefenders);
            updateBossBar(pLevel, pEvent, livingDefenders.size());
            return true;
        }

        List<LivingEntity> threats = findThreats(pLevel, center, settlementVillagers, true);
        if (!threats.isEmpty()) {
            if (!DefenseEventData.PHASE_ACTIVE.equals(pEvent.phase)) {
                pEvent.phase = DefenseEventData.PHASE_ACTIVE;
                pEvent.phaseStartTime = pNow;
                dirty = true;
                // Los aldeanos se esconden en sus casas cuando comienza la defensa.
                markVillagersHiding(pLevel, pEvent, settlementVillagers);
            }
            pEvent.lastThreatTime = pNow;
            dirty = true;

            int score = threatScore(threats);
            if (pEvent.stage == 1
                && (pNow - pEvent.stageChangedTime >= STAGE2_DELAY_TICKS
                    || score >= STAGE2_SCORE)) {
                pEvent.stage = 2;
                pEvent.stageChangedTime = pNow;
                spawnStage2(pLevel, pEvent, center, threats, score);
                dirty = true;
            } else if (pEvent.stage == 2
                && (pNow - pEvent.stageChangedTime >= STAGE3_DELAY_TICKS
                    || score >= STAGE3_SCORE)) {
                pEvent.stage = 3;
                pEvent.stageChangedTime = pNow;
                spawnStage3(pLevel, pEvent, center, threats, score);
                dirty = true;
            }

            // Reponer defensores proporcional a la amenaza real (no un número fijo).
            // Solo se repone si hay menos defensores vivos que amenazas, y nunca más
            // defensores de los que pide la amenaza.
            int livingCount = countLivingDefenders(pLevel, pEvent);
            int space = MAX_TOTAL_SPAWNED - livingCount;
            if (space > 0 && livingCount < threats.size()) {
                int toSpawn = Math.min(space, threats.size() - livingCount);
                for (int i = 0; i < toSpawn; i++) {
                    if (spawnDefender(pLevel, pEvent, pickDefenderType(pEvent.stage, pLevel, center, pEvent), center, threats) != null) {
                        dirty = true;
                    }
                }
            }

            // Los defensores sin objetivo defienden a aldeanos cercanos amenazados
            // por monstruos (patrulla activa de protección).
            for (Mob mob : livingDefenders) {
                if (mob.getTarget() != null) {
                    continue;
                }
                LivingEntity villagerInDanger = findVillagerInDanger(pLevel, mob, settlementVillagers, threats);
                if (villagerInDanger != null
                    && mob.canAttack(villagerInDanger)
                    && AlliedHostilityRules.isAllowedTarget(mob, villagerInDanger)) {
                    mob.setTarget(villagerInDanger);
                }
            }
        } else if (DefenseEventData.PHASE_ACTIVE.equals(pEvent.phase)) {
            pEvent.phase = DefenseEventData.PHASE_VIGILANCE;
            pEvent.phaseStartTime = pNow;
            dirty = true;
            // Los aldeanos se quedan escondidos hasta que termine el evento completo
            // (después de los fuegos artificiales y la retirada), no salen aún.
        } else if (DefenseEventData.PHASE_VIGILANCE.equals(pEvent.phase)
            && pNow - pEvent.phaseStartTime >= VIGILANCE_TICKS
            && !isRaidActiveNear(pLevel, center)) {
            // Los aldeanos siguen escondidos: comienza la retirada solo si no hay raid activa.
            beginRetreat(pEvent, pNow, livingDefenders);
            updateBossBar(pLevel, pEvent, livingDefenders.size());
            return true;
        }

        updateBossBar(pLevel, pEvent, livingDefenders.size());
        return dirty;
    }

    /** Devuelve true si hay amenazas válidas cerca del centro. */
    private static boolean hasThreats(ServerLevel pLevel, BlockPos pCenter, List<LivingEntity> pVillagers) {
        return !findThreats(pLevel, pCenter, pVillagers, true).isEmpty();
    }

    /** Cuenta los defensores de un evento que siguen vivos y cargados. */
    private static int countLivingDefenders(ServerLevel pLevel, DefenseEvent pEvent) {
        int count = 0;
        for (Defender defender : pEvent.defenders) {
            Entity entity = pLevel.getEntity(defender.uuid);
            if (entity instanceof Mob mob && mob.isAlive() && !mob.isRemoved()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Tablas de oleadas organizadas por etapa y nivel de amenaza.
     *
     * <p>Oleadas pequeñas (etapa 1): solo Pillagers y Vindicators.
     * Oleadas medianas (etapa 2): Vindicators, Witches y Pillagers, máximo 1 Evoker.
     * Oleadas grandes (etapa 3): Evokers limitados a 3 por oleada, Ravagers excepcionales.
     */
    private static EntityType<? extends Mob> pickDefenderType(int pStage, ServerLevel pLevel, BlockPos pCenter, DefenseEvent pEvent) {
        RandomSource random = pLevel.getRandom();
        switch (pStage) {
            case 1:
                // Oleada pequeña: solo Pillagers y Vindicators (sin Evokers ni Witches poderosos)
                return random.nextBoolean() ? EntityTypes.PILLAGER : EntityTypes.VINDICATOR;
            case 2:
                // Oleada media: Vindicators, Witches y Pillagers. Máximo 1 Evoker por oleada.
                if (countEvokersAlive(pLevel, pEvent) >= maxEvokersForStage(2)) {
                    // Ya hay el máximo de Evokers: elegir entre Vindicator, Witch, Pillager
                    int r2 = random.nextInt(3);
                    if (r2 == 0) {
                        return EntityTypes.VINDICATOR;
                    }
                    if (r2 == 1) {
                        return EntityTypes.WITCH;
                    }
                    return EntityTypes.PILLAGER;
                }
                int r2 = random.nextInt(10);
                if (r2 < 4) {
                    return EntityTypes.VINDICATOR; // 40%
                }
                if (r2 < 7) {
                    return EntityTypes.WITCH; // 30%
                }
                if (r2 < 9) {
                    return EntityTypes.PILLAGER; // 20%
                }
                return EntityTypes.EVOKER; // 10% (limitado)
            case 3:
            default:
                // Oleada grande: Evokers limitados a máximo 3 por oleada.
                if (countEvokersAlive(pLevel, pEvent) >= maxEvokersForStage(3)) {
                    // Ya hay el máximo de Evokers: elegir entre Vindicator, Witch, Pillager
                    int r3 = random.nextInt(3);
                    if (r3 == 0) {
                        return EntityTypes.VINDICATOR;
                    }
                    if (r3 == 1) {
                        return EntityTypes.WITCH;
                    }
                    return EntityTypes.PILLAGER;
                }
                int r3 = random.nextInt(10);
                if (r3 < 3) {
                    return EntityTypes.EVOKER; // 30%
                }
                if (r3 < 6) {
                    return EntityTypes.VINDICATOR; // 30%
                }
                if (r3 < 8) {
                    return EntityTypes.WITCH; // 20%
                }
                return EntityTypes.PILLAGER; // 20%
        }
    }

    /** Devuelve el número máximo de Evokers permitidos por etapa. */
    private static int maxEvokersForStage(int pStage) {
        return switch (pStage) {
            case 1 -> 0;   // Oleada pequeña: sin Evokers
            case 2 -> 1;   // Oleada media: máximo 1 Evoker
            case 3 -> 3;   // Oleada grande: máximo 3 Evokers
            default -> 0;
        };
    }

    /** Cuenta cuántos Evokers de un evento siguen vivos. */
    private static int countEvokersAlive(ServerLevel pLevel, DefenseEvent pEvent) {
        int count = 0;
        for (Defender defender : pEvent.defenders) {
            Entity entity = pLevel.getEntity(defender.uuid);
            if (entity != null && entity.isAlive() && !entity.isRemoved()
                && entity.getType() == EntityTypes.EVOKER) {
                count++;
            }
        }
        return count;
    }

    /** Número de defensores a spawnear en un refill automático según la etapa. */
    private static int pStageDefendersForRefill(int pStage) {
        return switch (pStage) {
            case 1 -> 2;   // Oleada pequeña: 2 defensores
            case 2 -> 3;   // Oleada media: 3 defensores
            case 3 -> 3;   // Oleada grande: 3 defensores
            default -> 2;
        };
    }

    /** Marca a los aldeanos del asentamiento para que se escondan en sus casas. */
    private static void markVillagersHiding(
        ServerLevel pLevel,
        DefenseEvent pEvent,
        List<LivingEntity> pVillagers
    ) {
        for (LivingEntity villager : pVillagers) {
            if (villager instanceof Villager v
                && !v.entityTags().contains(DefenseTags.HIDING)) {
                v.addTag(DefenseTags.HIDING);
            }
        }
    }

    /** Quita la marca de escondite a los aldeanos cerca del centro del evento. */
    private static void unmarkVillagersHiding(ServerLevel pLevel, DefenseEvent pEvent) {
        BlockPos center = pEvent.center();
        double radiusSq = SETTLEMENT_RETAIN_RADIUS * SETTLEMENT_RETAIN_RADIUS;
        AABB box = new AABB(center).inflate(SETTLEMENT_RETAIN_RADIUS, 48.0D, SETTLEMENT_RETAIN_RADIUS);
        for (Villager villager : pLevel.getEntitiesOfClass(Villager.class, box)) {
            if (villager.entityTags().contains(DefenseTags.HIDING)
                && villager.distanceToSqr(Vec3.atCenterOf(center)) <= radiusSq) {
                villager.removeTag(DefenseTags.HIDING);
            }
        }
    }

    private static boolean tickRetreat(
        ServerLevel pLevel,
        DefenseEvent pEvent,
        BlockPos pCenter,
        long pNow,
        List<Mob> pLivingDefenders,
        List<DefenseEvent> pEnded
    ) {
        boolean dirty = false;
        for (Mob mob : pLivingDefenders) {
            if (!mob.entityTags().contains(DefenseTags.RETREAT)) {
                mob.addTag(DefenseTags.RETREAT);
                dirty = true;
            }
        }

        long retreatElapsed = pNow - pEvent.phaseStartTime;

        // Lanzar fuegos artificiales de forma escalonada: un defensor por tick de procesamiento
        // lanza sus 3 cohetes y luego se retira (desaparece). Así se van turnando uno por uno
        // en lugar de estallar todos al mismo tiempo.
        if (!pEvent.defenders.isEmpty()) {
            Defender defender = pEvent.defenders.get(0);
            Entity entity = pLevel.getEntity(defender.uuid);
            if (entity instanceof Mob mob && mob.isAlive() && !mob.isRemoved()) {
                ServerLevel level = (ServerLevel) mob.level();
                Vec3 pos = mob.position();
                for (int i = 0; i < 3; i++) {
                    spawnFirework(level, pos.add(
                        (level.getRandom().nextDouble() - 0.5D) * 4.0D,
                        1.0D + level.getRandom().nextDouble() * 3.0D,
                        (level.getRandom().nextDouble() - 0.5D) * 4.0D));
                }
                // El defensor se retira después de lanzar sus fuegos.
                mob.discard();
            }
            pEvent.defenders.remove(0);
            dirty = true;
            // El siguiente defensor lanzará sus fuegos en el próximo tick.
            return dirty;
        }

        // Si ya no quedan defensores en la lista, el evento terminó.
        if (retreatElapsed >= RETREAT_HARD_TIMEOUT_TICKS || pEvent.defenders.isEmpty()) {
            // El evento terminó completamente: los aldeanos salen de sus casas calmados.
            unmarkVillagersHiding(pLevel, pEvent);
            pEnded.add(pEvent);
            return true;
        }
        return dirty;
    }

    /**
     * ¿Hay una incursión activa cerca del centro? Mientras exista, los defensores del
     * asentamiento NO comienzan la retirada: se quedan hasta que la raid termine (la defensa
     * y la incursión coexisten; los defensores no abandonan con raid activa).
     */
    private static boolean isRaidActiveNear(ServerLevel pLevel, BlockPos pCenter) {
        Raid raid = pLevel.getRaids().getNearbyRaid(pCenter, RAID_HOLD_RANGE_SQR);
        return raid != null && raid.isActive() && !raid.isOver();
    }

    private static void beginRetreat(DefenseEvent pEvent, long pNow, List<Mob> pLivingDefenders) {
        pEvent.phase = DefenseEventData.PHASE_RETREAT;
        pEvent.phaseStartTime = pNow;
        for (Mob mob : pLivingDefenders) {
            if (!mob.entityTags().contains(DefenseTags.RETREAT)) {
                mob.addTag(DefenseTags.RETREAT);
            }
        }
        // Los fuegos artificiales se lanzan de forma escalonada en tickRetreat,
        // uno por defensor por tick, para que no estallen todos al mismo tiempo.
        pEvent.fireworksIndex = 0;
    }

    private static void spawnStage1(
        ServerLevel pLevel,
        DefenseEvent pEvent,
        BlockPos pCenter,
        List<LivingEntity> pThreats
    ) {
        int target = targetDefenderCount(1, pThreats.size());
        int living = countLivingDefenders(pLevel, pEvent);
        int toSpawn = Math.max(0, target - living);
        for (int i = 0; i < toSpawn; i++) {
            EntityType<? extends Mob> type = i % 2 == 0 ? EntityTypes.PILLAGER : EntityTypes.VINDICATOR;
            spawnDefender(pLevel, pEvent, type, pCenter, pThreats);
        }
    }

    private static void spawnStage2(
        ServerLevel pLevel,
        DefenseEvent pEvent,
        BlockPos pCenter,
        List<LivingEntity> pThreats,
        int pScore
    ) {
        int target = targetDefenderCount(2, pThreats.size());
        int living = countLivingDefenders(pLevel, pEvent);
        int toSpawn = Math.max(0, target - living);
        for (int i = 0; i < toSpawn; i++) {
            int r = pLevel.getRandom().nextInt(10);
            EntityType<? extends Mob> type;
            if (r < 4) {
                type = EntityTypes.VINDICATOR;
            } else if (r < 7) {
                type = EntityTypes.WITCH;
            } else if (r < 9) {
                type = EntityTypes.PILLAGER;
            } else {
                type = EntityTypes.EVOKER;
            }
            spawnDefender(pLevel, pEvent, type, pCenter, pThreats);
        }
        if (pScore >= 4
            && !hasIronGolemNear(pLevel, pCenter, RESIDENT_GOLEM_CHECK_RADIUS)) {
            spawnDefender(pLevel, pEvent, EntityTypes.IRON_GOLEM, pCenter, pThreats);
        }
        // Desde la etapa 2, un Ravager montado puede aparecer con probabilidad del 25%.
        if (!pEvent.ravagerAttempted && pLevel.getRandom().nextFloat() < 0.25F) {
            pEvent.ravagerAttempted = true;
            spawnRavagerMounted(pLevel, pEvent, pCenter, pThreats);
        }
    }

    private static void spawnStage3(
        ServerLevel pLevel,
        DefenseEvent pEvent,
        BlockPos pCenter,
        List<LivingEntity> pThreats,
        int pScore
    ) {
        int target = targetDefenderCount(3, pThreats.size());
        int living = countLivingDefenders(pLevel, pEvent);
        int toSpawn = Math.max(0, target - living);
        for (int i = 0; i < toSpawn; i++) {
            int r = pLevel.getRandom().nextInt(10);
            EntityType<? extends Mob> type;
            if (r < 3) {
                type = EntityTypes.EVOKER;
            } else if (r < 6) {
                type = EntityTypes.VINDICATOR;
            } else if (r < 8) {
                type = EntityTypes.WITCH;
            } else {
                type = EntityTypes.PILLAGER;
            }
            spawnDefender(pLevel, pEvent, type, pCenter, pThreats);
        }
        if (!pEvent.ravagerAttempted) {
            pEvent.ravagerAttempted = true;
            if (pScore >= RAVAGER_SCORE
                && pLevel.getRandom().nextFloat() < RAVAGER_CHANCE) {
                spawnRavagerMounted(pLevel, pEvent, pCenter, pThreats);
            }
        }
        if (isColdEnvironment(pLevel, pCenter)) {
            spawnDefender(pLevel, pEvent, EntityTypes.SNOW_GOLEM, pCenter, pThreats);
        }
    }

    /**
     * Calcula el TOTAL de defensores que deberían haber en una etapa según la amenaza real.
     * Nunca supera el tope global de 20 ni genera más defensores del necesario.
     *
     * Tabla procedural por amenazas activas:
     *   1 amenaza:  1-2 defensores
     *   2-3:        2-4 defensores
     *   4-5:        3-6 defensores
     *   6+:         4-8 defensores (etapa 1), 6-10 (etapa 2), 8-12 (etapa 3)
     */
    private static int targetDefenderCount(int pStage, int pThreatCount) {
        int base = switch (pStage) {
            case 1 -> 1;
            case 2 -> 2;
            case 3 -> 3;
            default -> 1;
        };
        int extra = Math.min(pThreatCount, 6);   // Hasta 6 extra por amenazas
        int max = switch (pStage) {
            case 1 -> 4;
            case 2 -> 7;
            case 3 -> 10;
            default -> 4;
        };
        return Math.clamp(base + extra, base, max);
    }

    /**
     * Spawnea un Ravager siempre montado por un Pillager con ballesta (jockey),
     * desde la etapa 2 en adelante. El montado es obligatorio (100% de probabilidad)
     * cuando aparece un Ravager.
     */
    private static void spawnRavagerMounted(
        ServerLevel pLevel,
        DefenseEvent pEvent,
        BlockPos pCenter,
        List<LivingEntity> pThreats
    ) {
        Ravager ravager = spawnDefender(pLevel, pEvent, EntityTypes.RAVAGER, pCenter, pThreats);
        if (ravager == null) {
            return;
        }
        // El ravager montado busca monstruos por sí mismo (como el jockey de raid vanilla).
        ((MobAccessor) ravager).getGoalSelector().addGoal(1, new AlliedTargetGoal(ravager));
        Pillager pillager = EntityTypes.PILLAGER.spawn(pLevel, pCenter, EntitySpawnReason.EVENT);
        if (pillager != null) {
            pillager.setPersistenceRequired();
            pillager.addTag(DefenseTags.eventTag(UUID.fromString(pEvent.id)));
            pillager.addTag(DefenseTags.centerTag(pCenter));
            // El pillager montado también busca monstruos para disparar con ballesta desde arriba.
            ((MobAccessor) pillager).getGoalSelector().addGoal(0, new AlliedTargetGoal(pillager));
            pEvent.defenders.add(new Defender(
                pillager.getUUID(),
                String.valueOf(EntityType.getKey(pillager.getType())),
                pillager.blockPosition()));
            pEvent.totalSpawned++;
            pillager.startRiding(ravager);
        }
    }

    private static <T extends Mob> T spawnDefender(
        ServerLevel pLevel,
        DefenseEvent pEvent,
        EntityType<T> pType,
        BlockPos pCenter,
        List<LivingEntity> pThreats
    ) {
        BlockPos spawnPos = findSpawnPos(pLevel, pEvent, pCenter, pThreats);
        if (spawnPos == null) {
            return null;
        }
        T mob = pType.spawn(pLevel, spawnPos, EntitySpawnReason.EVENT);
        if (mob == null) {
            return null;
        }
        // El defensor responde al llamado con el cuerno de raid al llegar (spec de sonido).
        pLevel.playSound(
            null, mob.getX(), mob.getY(), mob.getZ(),
            SoundEvents.RAID_HORN, SoundSource.PLAYERS, 1.4F, 1.0F);
        mob.setPersistenceRequired();
        // Banner de capitán pillager (8 capas exactas) en etapa 2+:
        // 25% en etapa 2, 50% en etapa 3.
        float bannerChance = pEvent.stage >= 3 ? 0.50F : 0.25F;
        if (pEvent.stage >= 2 && pLevel.getRandom().nextFloat() < bannerChance
            && (mob instanceof Pillager
                || mob instanceof net.minecraft.world.entity.monster.illager.Vindicator
                || mob instanceof net.minecraft.world.entity.monster.illager.Evoker)) {
            mob.setItemSlot(EquipmentSlot.HEAD, createPillagerCaptainBanner(pLevel));
        }
        // Equipamiento encantado en etapas superiores (defensores más fuertes).
        if (pEvent.stage >= 2) {
            equipEnchantedGear(pLevel, mob);
        }
        mob.addTag(DefenseTags.eventTag(UUID.fromString(pEvent.id)));
        mob.addTag(DefenseTags.centerTag(pCenter));
        mob.getGoalSelector().addGoal(0, new AlliedRetreatGoal(mob, Vec3.atCenterOf(pCenter)));
        // Patrulla cuando no hay objetivo de combate ni retirada activa.
        mob.getGoalSelector().addGoal(5, new AlliedPatrolGoal(mob, Vec3.atCenterOf(pCenter)));
        pEvent.defenders.add(new Defender(
            mob.getUUID(),
            String.valueOf(EntityType.getKey(mob.getType())),
            mob.blockPosition()));
        pEvent.totalSpawned++;
        return mob;
    }

    private static BlockPos findSpawnPos(
        ServerLevel pLevel,
        DefenseEvent pEvent,
        BlockPos pCenter,
        List<LivingEntity> pThreats
    ) {
        RandomSource random = pLevel.getRandom();
        for (int attempt = 0; attempt < 32; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            // Radio punto medio: 8 a 16 bloques (ni tan pegados ni tan dispersos).
            double radius = 8.0D + random.nextDouble() * 8.0D;
            int x = pCenter.getX() + Mth.floor(Math.cos(angle) * radius);
            int z = pCenter.getZ() + Mth.floor(Math.sin(angle) * radius);
            int y = pLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(y - pCenter.getY()) > 16) {
                continue;
            }
            BlockPos pos = new BlockPos(x, y, z);
            if (!pLevel.isLoaded(pos)) {
                continue;
            }
            BlockState feet = pLevel.getBlockState(pos);
            BlockState head = pLevel.getBlockState(pos.above());
            BlockState below = pLevel.getBlockState(pos.below());
            if (!feet.isAir() || !head.isAir()) {
                continue;
            }
            if (!feet.getFluidState().isEmpty() || !head.getFluidState().isEmpty()) {
                continue;
            }
            if (below.isAir() || !below.getFluidState().isEmpty()) {
                continue;
            }
            boolean tooCloseToThreat = false;
            for (LivingEntity threat : pThreats) {
                if (threat.distanceToSqr(x + 0.5D, y + 0.5D, z + 0.5D) < 36.0D) {
                    tooCloseToThreat = true;
                    break;
                }
            }
            if (tooCloseToThreat) {
                continue;
            }
            // No spawnear demasiado cerca de defensores ya vivos (evita amontonamiento).
            boolean tooCloseToDefender = false;
            for (Defender defender : pEvent.defenders) {
                Entity existing = pLevel.getEntity(defender.uuid);
                if (existing != null && existing.isAlive()
                    && existing.distanceToSqr(x + 0.5D, y + 0.5D, z + 0.5D) < 16.0D) {
                    tooCloseToDefender = true;
                    break;
                }
            }
            if (!tooCloseToDefender) {
                return pos;
            }
        }
        return null;
    }

    private static boolean hasIronGolemNear(ServerLevel pLevel, BlockPos pCenter, double pRadius) {
        return !pLevel.getEntitiesOfClass(
            IronGolem.class,
            new AABB(pCenter).inflate(pRadius, 16.0D, pRadius),
            golem -> golem.isAlive()).isEmpty();
    }

    private static boolean isColdEnvironment(ServerLevel pLevel, BlockPos pCenter) {
        Biome biome = pLevel.getBiome(pCenter.getX(), pCenter.getY(), pCenter.getZ()).value();
        return biome.hasPrecipitation() && biome.getBaseTemperature() <= 0.15F;
    }

    private static int threatScore(List<LivingEntity> pThreats) {
        int score = pThreats.size();
        for (LivingEntity threat : pThreats) {
            if (threat.getType() == EntityTypes.CREEPER) {
                score += 1;
            }
            if (threat.getMaxHealth() >= 60.0F) {
                score += 2;
            }
        }
        return score;
    }

    private static SettlementInfo findSettlement(
        ServerLevel pLevel,
        BlockPos pAround,
        double pRadius
    ) {
        double radiusSq = pRadius * pRadius;
        AABB box = new AABB(pAround).inflate(pRadius, 48.0D, pRadius);
        List<Villager> candidates = pLevel.getEntitiesOfClass(
            Villager.class,
            box,
            villager -> villager.isAlive() && horizontalDistSqr(villager, pAround) <= radiusSq);
        List<LivingEntity> eligible = new ArrayList<>();
        double sumX = 0.0D;
        double sumY = 0.0D;
        double sumZ = 0.0D;
        for (Villager villager : candidates) {
            Optional<GlobalPos> home = villager.getBrain().getMemory(MemoryModuleType.HOME);
            if (home.isEmpty()) {
                continue;
            }
            GlobalPos globalPos = home.get();
            if (!globalPos.dimension().equals(pLevel.dimension())) {
                continue;
            }
            BlockPos bedPos = globalPos.pos();
            if (distSqr(bedPos, pAround) > radiusSq) {
                continue;
            }
            if (!(pLevel.getBlockState(bedPos).getBlock() instanceof BedBlock)) {
                continue;
            }
            eligible.add(villager);
            sumX += villager.getX();
            sumY += villager.getY();
            sumZ += villager.getZ();
        }
        if (eligible.isEmpty()) {
            return null;
        }
        int count = eligible.size();
        BlockPos center = new BlockPos(
            Mth.floor(sumX / count),
            Mth.floor(sumY / count),
            Mth.floor(sumZ / count));
        return new SettlementInfo(center, eligible);
    }

    private static List<LivingEntity> findThreats(
        ServerLevel pLevel,
        BlockPos pCenter,
        List<LivingEntity> pVillagers,
        boolean pDuringEvent
    ) {
        double radius = pDuringEvent ? EVENT_THREAT_RADIUS : ACTIVATION_THREAT_RADIUS;
        double vertical = pDuringEvent ? EVENT_THREAT_VERTICAL : ACTIVATION_THREAT_VERTICAL;
        double nearVillager = pDuringEvent
            ? EVENT_THREAT_NEAR_VILLAGER : ACTIVATION_THREAT_NEAR_VILLAGER;
        double nearCenter = pDuringEvent
            ? EVENT_THREAT_NEAR_CENTER : ACTIVATION_THREAT_NEAR_CENTER;

        AABB box = new AABB(pCenter).inflate(radius, vertical, radius);
        List<LivingEntity> threats = new ArrayList<>();
        List<LivingEntity> found = pLevel.getEntitiesOfClass(
            LivingEntity.class,
            box,
            entity -> entity.isAlive() && AlliedHostilityRules.isHostileMonster(entity));
        for (LivingEntity entity : found) {
            double dx = entity.getX() - (pCenter.getX() + 0.5D);
            double dz = entity.getZ() - (pCenter.getZ() + 0.5D);
            double dy = Math.abs(entity.getY() - pCenter.getY());
            if (dy > vertical || dx * dx + dz * dz > radius * radius) {
                continue;
            }
            boolean near = dx * dx + dz * dz <= nearCenter * nearCenter;
            if (!near) {
                for (LivingEntity villager : pVillagers) {
                    if (entity.distanceToSqr(villager) <= nearVillager * nearVillager) {
                        near = true;
                        break;
                    }
                }
            }
            if (near) {
                threats.add(entity);
            }
        }
        return threats;
    }

    private static void logDenied(ServerPlayer pPlayer, String pSource, String pReason) {
        DatapackMobsMod.LOGGER.info(
            "Settlement defense not activated for {} via {}: {}",
            pPlayer.getScoreboardName(), pSource, pReason);
    }

    private static double horizontalDistSqr(BlockPos pA, BlockPos pB) {
        double dx = pA.getX() - pB.getX();
        double dz = pA.getZ() - pB.getZ();
        return dx * dx + dz * dz;
    }

    private static double horizontalDistSqr(LivingEntity pEntity, BlockPos pPos) {
        double dx = pEntity.getX() - (pPos.getX() + 0.5D);
        double dz = pEntity.getZ() - (pPos.getZ() + 0.5D);
        return dx * dx + dz * dz;
    }

    private static double distSqr(BlockPos pA, BlockPos pB) {
        double dx = pA.getX() - pB.getX();
        double dy = pA.getY() - pB.getY();
        double dz = pA.getZ() - pB.getZ();
        return dx * dx + dy * dy + dz * dz;
    }

    /**
     * Busca un aldeano amenazado por un monstruo cercano y devuelve ese monstruo
     * como objetivo para defender al aldeano.
     */
    private static LivingEntity findVillagerInDanger(
        ServerLevel pLevel,
        Mob pDefender,
        List<LivingEntity> pVillagers,
        List<LivingEntity> pThreats
    ) {
        double bestDistanceSq = Double.MAX_VALUE;
        LivingEntity bestThreat = null;
        for (LivingEntity villager : pVillagers) {
            if (!villager.isAlive()) {
                continue;
            }
            for (LivingEntity threat : pThreats) {
                if (!threat.isAlive()) {
                    continue;
                }
                double distToVillager = threat.distanceToSqr(villager);
                // Solo considera amenazas cerca del aldeano (16 bloques).
                if (distToVillager > 256.0D) {
                    continue;
                }
                // Solo considera amenazas que el defensor pueda alcanzar (32 bloques).
                double distToDefender = pDefender.distanceToSqr(threat);
                if (distToDefender > 1024.0D) {
                    continue;
                }
                if (distToDefender < bestDistanceSq) {
                    bestDistanceSq = distToDefender;
                    bestThreat = threat;
                }
            }
        }
        return bestThreat;
    }

    private static void spawnFirework(ServerLevel pLevel, net.minecraft.world.phys.Vec3 pPos) {
        // Fuegos artificiales de victoria de raid: explosiones grandes con colores,
        // como cuando se gana una raid vanilla.
        ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET);
        stack.set(net.minecraft.core.component.DataComponents.FIREWORKS, createVictoryFireworks(pLevel.getRandom()));
        FireworkRocketEntity firework = new FireworkRocketEntity(
            pLevel, pPos.x, pPos.y, pPos.z, stack);
        pLevel.addFreshEntity(firework);
    }

    /**
     * Crea los fuegos artificiales de la retirada de los defensores: a veces un
     * solo color (como los aldeanos vanilla al ganar una raid) y a veces una
     * paleta curada de 2-3 colores que combinan bien entre si.
     */
    private static Fireworks createVictoryFireworks(net.minecraft.util.RandomSource pRandom) {
        // Mezcla de estilos de victoria: a veces un SOLO color, igual que los aldeanos
        // vanilla al ganar una raid (CelebrateVillagersSurvivedRaid: forma BURST, vuelo
        // 0-2, sin trail/twinkle); a veces una paleta curada de colores que combinan bien.
        if (pRandom.nextBoolean()) {
            DyeColor soloColor = net.minecraft.util.Util.getRandom(DyeColor.values(), pRandom);
            IntList soloTint = IntList.of(FireworkExplosion.defaultFireworkTint(soloColor));
            return new Fireworks(
                (byte) pRandom.nextInt(3),
                java.util.List.of(new FireworkExplosion(
                    FireworkExplosion.Shape.BURST, soloTint, IntList.of(), false, false)));
        }
        // Paletas curadas: combinaciones de 2-3 colores que quedan bien juntos. Cada
        // cohete suelta una explosion por color de la paleta (forma y efecto al azar).
        DyeColor[][] palettes = {
            {DyeColor.RED, DyeColor.ORANGE, DyeColor.YELLOW},      // amanecer
            {DyeColor.BLUE, DyeColor.LIGHT_BLUE, DyeColor.CYAN},   // oceano
            {DyeColor.LIME, DyeColor.GREEN, DyeColor.YELLOW},      // pradera
            {DyeColor.MAGENTA, DyeColor.PINK, DyeColor.PURPLE},    // floral
            {DyeColor.WHITE, DyeColor.LIGHT_GRAY, DyeColor.CYAN},  // hielo
            {DyeColor.ORANGE, DyeColor.MAGENTA, DyeColor.CYAN},    // contraste vivo
            {DyeColor.PINK, DyeColor.WHITE, DyeColor.LIGHT_BLUE},  // pastel
        };
        DyeColor[] palette = palettes[pRandom.nextInt(palettes.length)];
        java.util.List<FireworkExplosion> explosions = new java.util.ArrayList<>();
        for (DyeColor color : palette) {
            IntList tint = IntList.of(FireworkExplosion.defaultFireworkTint(color));
            FireworkExplosion.Shape shape = pRandom.nextBoolean()
                ? FireworkExplosion.Shape.BURST
                : FireworkExplosion.Shape.LARGE_BALL;
            explosions.add(new FireworkExplosion(shape, tint, IntList.of(),
                pRandom.nextBoolean(), pRandom.nextBoolean()));
        }
        return new Fireworks((byte) pRandom.nextInt(3), explosions);
    }

    /**
     * Crea un banner de capitán pillager: 8 capas de patrones exactos,
     * igual que llevan los capitanes de raid y los pillagers de puestos avanzados.
     *
     * <p>Capas (de abajo hacia arriba):
     * 1. minecraft:rhombus - cyan (los ojos)
     * 2. minecraft:stripe_bottom - light_gray (franja inferior)
     * 3. minecraft:stripe_center - gray (nariz)
     * 4. minecraft:border - light_gray (borde gris claro)
     * 5. minecraft:stripe_middle - black (cejas)
     * 6. minecraft:half_horizontal - light_gray (frente)
     * 7. minecraft:circle - light_gray (círculo central)
     * 8. minecraft:border - black (borde exterior)
     */
    private static ItemStack createPillagerCaptainBanner(ServerLevel pLevel) {
        HolderGetter<BannerPattern> patternGetter = pLevel.registryAccess()
            .lookupOrThrow(net.minecraft.core.registries.Registries.BANNER_PATTERN);
        Holder<BannerPattern> rhombus = patternGetter.getOrThrow(BannerPatterns.RHOMBUS_MIDDLE);
        Holder<BannerPattern> stripeBottom = patternGetter.getOrThrow(BannerPatterns.STRIPE_BOTTOM);
        Holder<BannerPattern> stripeCenter = patternGetter.getOrThrow(BannerPatterns.STRIPE_CENTER);
        Holder<BannerPattern> border = patternGetter.getOrThrow(BannerPatterns.BORDER);
        Holder<BannerPattern> stripeMiddle = patternGetter.getOrThrow(BannerPatterns.STRIPE_MIDDLE);
        Holder<BannerPattern> halfHorizontal = patternGetter.getOrThrow(BannerPatterns.HALF_HORIZONTAL);
        Holder<BannerPattern> circle = patternGetter.getOrThrow(BannerPatterns.CIRCLE_MIDDLE);
        Holder<BannerPattern> skull = patternGetter.getOrThrow(BannerPatterns.SKULL);

        BannerPatternLayers layers = new BannerPatternLayers.Builder()
            .add(rhombus, DyeColor.CYAN)
            .add(stripeBottom, DyeColor.LIGHT_GRAY)
            .add(stripeCenter, DyeColor.GRAY)
            .add(border, DyeColor.LIGHT_GRAY)
            .add(stripeMiddle, DyeColor.BLACK)
            .add(halfHorizontal, DyeColor.LIGHT_GRAY)
            .add(circle, DyeColor.LIGHT_GRAY)
            .add(border, DyeColor.BLACK)
            .build();

        ItemStack banner = new ItemStack(Items.BANNER.white());
        banner.set(net.minecraft.core.component.DataComponents.BANNER_PATTERNS, layers);
        return banner;
    }

    /**
     * Equipa a los defensores de etapas superiores con armas encantadas
     * (Vindicators con hachas encantadas, Pillagers con ballestas encantadas).
     */
    private static void equipEnchantedGear(ServerLevel pLevel, Mob pMob) {
        net.minecraft.core.HolderLookup.Provider provider = pLevel.registryAccess();
        if (pMob instanceof net.minecraft.world.entity.monster.illager.Vindicator) {
            ItemStack axe = new ItemStack(Items.IRON_AXE);
            axe = EnchantmentHelper.enchantItem(
                pLevel.getRandom(), axe, 5, provider, java.util.Optional.empty());
            pMob.setItemSlot(EquipmentSlot.MAINHAND, axe);
        } else if (pMob instanceof Pillager) {
            ItemStack crossbow = new ItemStack(Items.CROSSBOW);
            crossbow = EnchantmentHelper.enchantItem(
                pLevel.getRandom(), crossbow, 5, provider, java.util.Optional.empty());
            pMob.setItemSlot(EquipmentSlot.MAINHAND, crossbow);
        } else if (pMob instanceof net.minecraft.world.entity.monster.illager.Evoker) {
            // Evokers no usan armas, pero pueden tener equipamiento secundario
        } else if (pMob instanceof SnowGolem) {
            // Snow Golems no usan armas
        } else if (pMob instanceof IronGolem) {
            // Iron Golems no usan armas
        } else if (pMob instanceof Ravager) {
            // Ravagers no usan armas
        }
    }

    private record SettlementInfo(BlockPos center, List<LivingEntity> villagers) {
    }
}
