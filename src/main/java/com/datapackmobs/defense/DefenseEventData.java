package com.datapackmobs.defense;

import com.datapackmobs.DatapackMobsMod;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Estado persistente de los eventos de defensa del asentamiento.
 *
 * <p>Se guarda por dimension en el almacenamiento de datos vanilla del mundo.
 * Usa {@code CompoundTag.CODEC} con una conversion propia para mantener el
 * formato estable y tolerante a campos ausentes.
 */
public final class DefenseEventData extends SavedData {

    public static final String PHASE_ACTIVE = "active";
    public static final String PHASE_VIGILANCE = "vigilance";
    public static final String PHASE_RETREAT = "retreat";

    private static final Codec<DefenseEventData> CODEC =
        CompoundTag.CODEC.xmap(DefenseEventData::load, DefenseEventData::save);

    public static final SavedDataType<DefenseEventData> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath(DatapackMobsMod.MOD_ID, "settlement_defense"),
        DefenseEventData::new,
        CODEC,
        DataFixTypes.SAVED_DATA_CUSTOM_BOSS_EVENTS);

    public static DefenseEventData getOrCreate(ServerLevel pLevel) {
        return pLevel.getDataStorage().computeIfAbsent(TYPE);
    }

    public static DefenseEventData getIfPresent(ServerLevel pLevel) {
        return pLevel.getDataStorage().get(TYPE);
    }

    public final List<DefenseEvent> events = new ArrayList<>();
    public final List<Cooldown> cooldowns = new ArrayList<>();

    public DefenseEventData() {
    }

    public DefenseEvent findEvent(String pId) {
        for (DefenseEvent event : this.events) {
            if (event.id.equals(pId)) {
                return event;
            }
        }
        return null;
    }

    /**
     * Elimina cooldowns vencidos. Devuelve true si hubo cambios.
     */
    public boolean prune(long pNow) {
        boolean changed = false;
        Iterator<Cooldown> it = this.cooldowns.iterator();
        while (it.hasNext()) {
            if (it.next().until <= pNow) {
                it.remove();
                changed = true;
            }
        }
        return changed;
    }

    /** Devuelve la espera restante (ticks) para un asentamiento cercano, o 0. */
    public long cooldownRemaining(BlockPos pCenter, double pRadius, long pNow) {
        long remaining = 0L;
        double radiusSq = pRadius * pRadius;
        for (Cooldown cooldown : this.cooldowns) {
            if (cooldown.until <= pNow) {
                continue;
            }
            double dx = cooldown.x - pCenter.getX();
            double dz = cooldown.z - pCenter.getZ();
            if (dx * dx + dz * dz <= radiusSq) {
                remaining = Math.max(remaining, cooldown.until - pNow);
            }
        }
        return remaining;
    }

    public void addCooldown(BlockPos pCenter, long pUntil) {
        this.cooldowns.add(new Cooldown(pCenter.getX(), pCenter.getY(), pCenter.getZ(), pUntil));
        this.setDirty();
    }

    /**
     * Evento defensivo activo o en retirada.
     */
    public static final class DefenseEvent {
        public final String id;
        public int centerX;
        public int centerY;
        public int centerZ;
        public String phase = PHASE_ACTIVE;
        public int stage = 1;
        public long startTime;
        public long phaseStartTime;
        public long lastThreatTime;
        public long stageChangedTime;
        public long lastReinforceTime;
        public long lastRefillTime;
        public int totalSpawned;
        public boolean ravagerAttempted;
        /** Índice del próximo defensor que debe lanzar fuegos artificiales durante la retirada. */
        public int fireworksIndex = 0;
        public final List<Defender> defenders = new ArrayList<>();

        public DefenseEvent(String pId, BlockPos pCenter, long pNow) {
            this.id = pId;
            this.centerX = pCenter.getX();
            this.centerY = pCenter.getY();
            this.centerZ = pCenter.getZ();
            this.startTime = pNow;
            this.phaseStartTime = pNow;
            this.lastThreatTime = pNow;
            this.stageChangedTime = pNow;
            this.lastReinforceTime = pNow;
            this.lastRefillTime = 0L;
        }

        public BlockPos center() {
            return new BlockPos(this.centerX, this.centerY, this.centerZ);
        }
    }

    public static final class Defender {
        public UUID uuid;
        public String typeId;
        public BlockPos lastPos;

        public Defender(UUID pUuid, String pTypeId, BlockPos pLastPos) {
            this.uuid = pUuid;
            this.typeId = pTypeId;
            this.lastPos = pLastPos;
        }
    }

    public static final class Cooldown {
        public int x;
        public int y;
        public int z;
        public long until;

        public Cooldown(int pX, int pY, int pZ, long pUntil) {
            this.x = pX;
            this.y = pY;
            this.z = pZ;
            this.until = pUntil;
        }
    }

    private static DefenseEventData load(CompoundTag pTag) {
        DefenseEventData data = new DefenseEventData();
        ListTag eventsTag = pTag.getListOrEmpty("events");
        for (int i = 0; i < eventsTag.size(); i++) {
            CompoundTag eventTag = eventsTag.getCompoundOrEmpty(i);
            String id = eventTag.getStringOr("id", "");
            if (id.isEmpty()) {
                continue;
            }
            DefenseEvent event = new DefenseEvent(
                id,
                new BlockPos(
                    eventTag.getIntOr("cx", 0),
                    eventTag.getIntOr("cy", 64),
                    eventTag.getIntOr("cz", 0)),
                0L);
            event.phase = eventTag.getStringOr("phase", PHASE_ACTIVE);
            event.stage = eventTag.getIntOr("stage", 1);
            event.startTime = eventTag.getLongOr("start_time", 0L);
            event.phaseStartTime = eventTag.getLongOr("phase_start_time", 0L);
            event.lastThreatTime = eventTag.getLongOr("last_threat_time", 0L);
            event.stageChangedTime = eventTag.getLongOr("stage_changed_time", 0L);
            event.lastReinforceTime = eventTag.getLongOr("last_reinforce_time", event.stageChangedTime);
            event.lastRefillTime = eventTag.getLongOr("last_refill_time", 0L);
            event.totalSpawned = eventTag.getIntOr("total_spawned", 0);
            event.ravagerAttempted = eventTag.getBooleanOr("ravager_attempted", false);
            event.fireworksIndex = eventTag.getIntOr("fireworks_index", 0);
            ListTag defendersTag = eventTag.getListOrEmpty("defenders");
            for (int j = 0; j < defendersTag.size(); j++) {
                CompoundTag defenderTag = defendersTag.getCompoundOrEmpty(j);
                String uuidString = defenderTag.getStringOr("uuid", "");
                if (uuidString.isEmpty()) {
                    continue;
                }
                try {
                    event.defenders.add(new Defender(
                        UUID.fromString(uuidString),
                        defenderTag.getStringOr("type", ""),
                        BlockPos.of(defenderTag.getLongOr("pos", 0L))));
                } catch (IllegalArgumentException ignored) {
                    // UUID invalido: se descarta el registro.
                }
            }
            data.events.add(event);
        }
        ListTag cooldownsTag = pTag.getListOrEmpty("cooldowns");
        for (int i = 0; i < cooldownsTag.size(); i++) {
            CompoundTag cooldownTag = cooldownsTag.getCompoundOrEmpty(i);
            long until = cooldownTag.getLongOr("until", 0L);
            if (until > 0L) {
                data.cooldowns.add(new Cooldown(
                    cooldownTag.getIntOr("x", 0),
                    cooldownTag.getIntOr("y", 64),
                    cooldownTag.getIntOr("z", 0),
                    until));
            }
        }
        return data;
    }

    private static CompoundTag save(DefenseEventData pData) {
        CompoundTag root = new CompoundTag();
        ListTag eventsTag = new ListTag();
        for (DefenseEvent event : pData.events) {
            CompoundTag eventTag = new CompoundTag();
            eventTag.putString("id", event.id);
            eventTag.putInt("cx", event.centerX);
            eventTag.putInt("cy", event.centerY);
            eventTag.putInt("cz", event.centerZ);
            eventTag.putString("phase", event.phase);
            eventTag.putInt("stage", event.stage);
            eventTag.putLong("start_time", event.startTime);
            eventTag.putLong("phase_start_time", event.phaseStartTime);
            eventTag.putLong("last_threat_time", event.lastThreatTime);
            eventTag.putLong("stage_changed_time", event.stageChangedTime);
            eventTag.putLong("last_reinforce_time", event.lastReinforceTime);
            eventTag.putLong("last_refill_time", event.lastRefillTime);
            eventTag.putInt("total_spawned", event.totalSpawned);
            eventTag.putBoolean("ravager_attempted", event.ravagerAttempted);
            eventTag.putInt("fireworks_index", event.fireworksIndex);
            ListTag defendersTag = new ListTag();
            for (Defender defender : event.defenders) {
                CompoundTag defenderTag = new CompoundTag();
                defenderTag.putString("uuid", defender.uuid.toString());
                defenderTag.putString("type", defender.typeId == null ? "" : defender.typeId);
                defenderTag.putLong("pos", defender.lastPos == null ? 0L : defender.lastPos.asLong());
                defendersTag.add(defenderTag);
            }
            eventTag.put("defenders", defendersTag);
            eventsTag.add(eventTag);
        }
        root.put("events", eventsTag);

        ListTag cooldownsTag = new ListTag();
        for (Cooldown cooldown : pData.cooldowns) {
            CompoundTag cooldownTag = new CompoundTag();
            cooldownTag.putInt("x", cooldown.x);
            cooldownTag.putInt("y", cooldown.y);
            cooldownTag.putInt("z", cooldown.z);
            cooldownTag.putLong("until", cooldown.until);
            cooldownsTag.add(cooldownTag);
        }
        root.put("cooldowns", cooldownsTag);
        return root;
    }
}
