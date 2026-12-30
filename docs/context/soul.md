# Soul — Datapack_mobs

## Propósito
Mod/datapack de Fabric para Minecraft Java Edition 26.4.1 que convierte a Pillager, Vindicator, Evoker, Witch y Ravager en fuerzas aliadas de protección, manteniendo sus nombres, modelos y texturas originales.

## Usuarios
- JuanJo (dueño de la instancia de Minecraft y del proyecto).

## Reglas de negocio no negociables
1. Las entidades modificadas no atacan por defecto al jugador, a los aldeanos ni a los Iron Golems.
2. Priorizan monstruos que son naturalmente hostiles al jugador.
3. Protegen el entorno de aldeanos y colaboran entre sí de forma coherente.
4. La provocación es individual: si el jugador golpea una unidad, solo esa unidad responde; no hay alerta en cascada.
5. No se rediseña la raid en esta entrega; se mantiene el sistema vanilla salvo lo imprescindible.
6. No se cambian nombres, modelos ni texturas de las entidades.
7. Minecraft y sus archivos instalados: solo lectura. No se escriben, eliminan ni sobrescriben.
8. La instalación del mod consiste en copiar el JAR final a la carpeta `mods`; la desinstalación es retirar ese JAR.
9. Cada cambio de IA se prueba en un mundo de prueba separado, con backup y condiciones documentadas.
10. No introducir complejidad sin motivo; SOLID, patrones y TDD solo cuando aporten claridad.

## Ámbito de la primera entrega (jugable)
- Fase 1: conducta mínima de no hostilidad.
- Fase 1B: combate aliado (ballesta, hacha, fangs/Vexes, pociones de Witch distinguiendo undead/no-undead, Ravager sin destrucción de bloques, provocación individual).

## Fuera de la primera entrega
- Rediseño de raids (Fase 2).
- Cobertura universal para monstruos añadidos por mods.
