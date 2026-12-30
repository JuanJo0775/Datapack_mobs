package com.datapackmobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias para {@link DatapackMobsMod}.
 *
 * <p>Valida que el punto de entrada del mod se inicialice correctamente
 * y exponga los identificadores esperados sin depender del entorno de Minecraft.
 */
class DatapackMobsModTest {

    @Test
    void modIdEsElEsperado() {
        assertEquals("datapack_mobs", DatapackMobsMod.MOD_ID);
    }

    @Test
    void loggerNoEsNulo() {
        assertNotNull(DatapackMobsMod.LOGGER);
    }
}
