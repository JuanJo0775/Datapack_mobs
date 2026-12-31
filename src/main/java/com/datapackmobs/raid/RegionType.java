package com.datapackmobs.raid;

/**
 * Clasificación estable de la región principal de una incursión.
 *
 * <p>Esta clasificación se combina con condiciones ambientales adicionales
 * (cercanía al agua, costa, lava) que pueden coexistir con cualquier bioma
 * principal. No son mutuamente excluyentes.
 */
public enum RegionType {
    /** Biomas desérticos y cálidos. */
    DESERT,
    /** Llanuras y regiones templadas. */
    TEMPERATE,
    /** Biomas fríos y nevados. */
    COLD,
    /** Playas, costas y zonas acuáticas. */
    COASTAL;
}
