package com.datapackmobs.raid;

/**
 * Contexto ambiental estable de una incursión.
 *
 * <p>El bioma principal ({@link #primary()}) coexiste con condiciones
 * ambientales detectadas en el entorno del centro de la incursión:
 * agua/costa ({@link #nearWater()}) y lava ({@link #nearLava()}). Ninguna de
 * las condiciones ambientales sustituye al bioma principal.
 *
 * @param primary   región/bioma principal de la incursión
 * @param nearWater hay agua/costa/río cerca del centro de la incursión
 * @param nearLava  hay lava cerca del centro de la incursión (nunca añade mobs del Nether)
 */
public record RaidEnvironment(RegionType primary, boolean nearWater, boolean nearLava) {

    public RaidEnvironment {
        if (primary == null) {
            primary = RegionType.TEMPERATE;
        }
    }

    /** Atajo: incursión en bioma templado sin costa. */
    public static RaidEnvironment temperate() {
        return new RaidEnvironment(RegionType.TEMPERATE, false, false);
    }
}
