# ADR 0001 — Stack de desarrollo: Java + Gradle + Fabric Loom

## Estado
Aceptado (pendiente de OK de la persona)

## Contexto
El proyecto es un mod de Minecraft Java Edition 26.4.1 que altera el comportamiento de IA de entidades vanilla. El entorno de mods existente depende de Fabric. La especificación (docs) exige Fabric Loader y una versión compatible con 26.4.1.

## Opciones consideradas
| Opción | Descripción | Por qué se descarta / elige |
| --- | --- | --- |
| Datapack vanilla | Funciones, tags, predicates y comandos de Minecraft. | No alcanza para modificar AI goals nativos de entidades (saltar a Fabric es necesario para Fase 1B completa). |
| Datapack empaquetado como JAR en Fabric | Estructura de datapack dentro de un JAR. | No se garantiza reconocimiento como mod ni modificación de AI goals nativos. |
| Mod Fabric nativo (Java + Gradle + Loom) | Acceso directo a AI goals, Mixins, eventos de Fabric API. | **Elegido.** Soporta modificar targeting, AI goals, pociones de Witch, Vexes, Ravager, etc. |

## Decisión
Usar **Java + Gradle (Fabric Loom)** como stack de desarrollo. Fabric Loader y Fabric API en versiones compatibles con Minecraft 26.4.1. Mixins solo si es necesario y con targets verificados.

## Consecuencias
- Requiere JDK compatible con la versión objetivo de Mojang/Fabric.
- El build genera un JAR que se copia a `mods` (reversible).
- Pruebas: GameTests o pruebas de integración in-game si el entorno lo soporta.
- Riesgo de colisiones con otros mods que alteren los mismos AI goals; se auditará en Fase 0.

## Alternativas revisadas
Ninguna adicional.
