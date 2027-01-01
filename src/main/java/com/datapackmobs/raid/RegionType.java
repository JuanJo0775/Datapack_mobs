package com.datapackmobs.raid;

/**
 * Región principal (bioma) de una incursión.
 *
 * <p>La costa/agua y la proximidad a lava no forman parte de esta clasificación:
 * son condiciones ambientales que se registran aparte en {@link RaidEnvironment}
 * y pueden coexistir con cualquier bioma principal.
 */
public enum RegionType {
    /** Desiertos, badlands y sabanas/regiones cálidas. */
    DESERT,
    /** Llanuras, bosques y demás biomas templados. */
    TEMPERATE,
    /** Taigas, biomas nevados y helados. */
    COLD
}
