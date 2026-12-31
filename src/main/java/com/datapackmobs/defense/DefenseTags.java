package com.datapackmobs.defense;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;

/**
 * Etiquetas de entidad usadas por el evento de defensa del asentamiento.
 * Las etiquetas de {@link Entity#entityTags()} se guardan con la entidad, lo
 * que permite reconocer a los defensores convocados tras descargar chunks o
 * recargar la partida. La lista de UUID del evento en {@link DefenseEventData}
 * sigue siendo la fuente principal de contabilidad; las etiquetas sirven para
 * adoptar, limitar y retirar entidades.
 */
public final class DefenseTags {

    public static final String EVENT_PREFIX = "datapackmobs_defense_event:";
    public static final String CENTER_PREFIX = "datapackmobs_defense_center:";
    public static final String RETREAT = "datapackmobs_defense_retreat";
    /** Marca a los aldeanos que se esconden en sus casas durante un evento de defensa. */
    public static final String HIDING = "datapackmobs_defense_hiding";

    private DefenseTags() {
    }

    public static String eventTag(java.util.UUID pEventId) {
        return EVENT_PREFIX + pEventId;
    }

    public static String centerTag(BlockPos pCenter) {
        return CENTER_PREFIX + pCenter.getX() + ":" + pCenter.getY() + ":" + pCenter.getZ();
    }

    /** Devuelve el id del evento si la entidad pertenece a alguno. */
    public static String eventId(Entity pEntity) {
        for (String tag : pEntity.entityTags()) {
            if (tag.startsWith(EVENT_PREFIX)) {
                return tag.substring(EVENT_PREFIX.length());
            }
        }
        return null;
    }

    /** Lee el centro del asentamiento grabado en las etiquetas de la entidad. */
    public static Optional<BlockPos> findCenter(Entity pEntity) {
        for (String tag : pEntity.entityTags()) {
            if (!tag.startsWith(CENTER_PREFIX)) {
                continue;
            }
            String[] parts = tag.substring(CENTER_PREFIX.length()).split(":");
            if (parts.length != 3) {
                continue;
            }
            try {
                return Optional.of(new BlockPos(
                    Integer.parseInt(parts[0]),
                    Integer.parseInt(parts[1]),
                    Integer.parseInt(parts[2])));
            } catch (NumberFormatException ignored) {
                // Etiqueta malformada: se ignora.
            }
        }
        return Optional.empty();
    }
}
