# Handoff: Datapack Mobs - Illagers siguen atacando aldeanos

## Estado actual
- **Mod compilado**: `datapack_mobs-1.0.0.jar` (15.8 KB) en `C:\Users\jjnar\Projects\Datapack_mobs\build\libs\`
- **Instalado en**: `C:\Users\jjnar\AppData\Roaming\.minecraft\mods\` junto a Fabric API
- **Minecraft**: 26.4.1 + Fabric Loader 0.20.1 + Java 25

## Problema
**Los illagers (Pillager, Vindicator, Evoker, Witch, Ravager) siguen atacando aldeanos y jugadores** en lugar de comportarse como aliados.

## Causa raíz identificada

### 1. `AlliedTargetGoal` no filtra correctamente
```java
// En AlliedTargetGoal.java - canUse() solo verifica el target actual
@Override
public boolean canUse() {
    LivingEntity target = this.mob.getTarget();  // Solo mira target actual
    if (target == null) return false;
    return isHostileMonster(target);  // No previene selección inicial
}
```
El goal se ejecuta **después** de que el vanilla ya seleccionó un target. No previene la selección inicial de aldeanos/jugadores.

### 2. Mixins no eliminan vanilla goals correctamente
```java
// En PillagerMixin.java - Reflexión falla en 26.4.1
List<?> goals = getGoalsList(targetSelector);  // Campo 'goals' no accesible
Iterator<?> it = goals.iterator();
while (it.hasNext()) { ... }  // No elimina nada
```
El campo `goals` en `GoalSelector` es `private final` y la reflexión falla silenciosamente en 26.4.1 (cambios en Mojang mappings).

### 3. Falta sobrescribir `registerGoals` completamente
El `@Inject(at = @At("TAIL"))` se ejecuta **después** de que vanilla ya agregó sus goals. No los elimina.

## Archivos a corregir

| Archivo | Acción requerida |
|---------|------------------|
| `src/main/java/com/datapackmobs/goal/AlliedTargetGoal.java` | Sobrescribir `canUse()` + `canContinueToUse()` + agregar filtro en selector |
| `src/main/java/com/datapackmobs/mixin/pillager/PillagerMixin.java` | Cambiar a `@Overwrite registerGoals()` |
| `src/main/java/com/datapackmobs/mixin/vindicator/VindicatorMixin.java` | Igual |
| `src/main/java/com/datapackmobs/mixin/evoker/EvokerMixin.java` | Igual |
| `src/main/java/com/datapackmobs/mixin/witch/WitchMixin.java` | Igual |
| `src/main/java/com/datapackmobs/mixin/ravager/RavagerMixin.java` | Igual |

## Próximos pasos inmediatos
1. **Sobrescribir `registerGoals()`** en cada mixin con `@Overwrite` - copiar lógica vanilla y reemplazar target goals
2. **Mejorar `AlliedTargetGoal`** - sobrescribir `canUse()`, `canContinueToUse()`, y usar `TargetingConditions` con selector custom
3. **Agregar log de debug** temporal para verificar que mixins se aplican
4. **Recompilar y probar** en mundo nuevo

## Comandos útiles
```powershell
# Compilar
cd C:\Users\jjnar\Projects\Datapack_mobs
.\gradlew --no-daemon clean build

# JAR resultante
C:\Users\jjnar\Projects\Datapack_mobs\build\libs\datapack_mobs-1.0.0.jar

# Instalar en Minecraft (copiar a mods/)
cp build\libs\datapack_mobs-1.0.0.jar %appdata%\.minecraft\mods\
```

## Verificación en juego
- `/summon minecraft:pillager` → no debe atacar aldeano/jugador
- `/summon minecraft:zombie` cerca → pillager debe atacarlo
- Golpear pillager → solo ese responde (sin cascada)

## Estado tras depuración (2026-12-30)
Causas raíz confirmadas con `javap` sobre Minecraft 26.4.1 y corregidas en código:
1. `GoalSelector` no tiene campo `goals`; tiene `availableGoals` (`Set<WrappedGoal>`) y la API
   pública `removeAllGoals(Predicate<Goal>)`. La reflexión fallaba en silencio y dejaba los
   goals vanilla. Ahora los 5 mixins usan `AlliedGoals.install(...)` → `removeAllGoals(...)`.
2. `AlliedTargetGoal.canUse()` devolvía `false` si `mob.getTarget() == null`, por lo que nunca
   buscaba objetivo. Ahora usa el selector de `NearestAttackableTargetGoal` y
   `AlliedHostilityRules.isHostileMonster` en `canUse()`/`canContinueToUse()`.
3. `AlliedIllager` no lo implementaba ninguna entidad. Los 5 mixins ahora lo implementan.
4. `HurtByTargetGoal` activaba `setAlertOthers(...)` (cascada). Ahora se instancia sin
   `setAlertOthers()`; solo responde la unidad golpeada.
5. **Jockey montado (Pillager sobre Ravager)**: antes el ravager no tenía targeting aliado y el
   pillager era pasajero sin control. Ahora tanto el ravager como el pillager montado usan
   `AlliedTargetGoal` para buscar y perseguir monstruos por sí mismos (como el jockey de raid
   vanilla). Probabilidad de aparición: 25% en etapa 2, 45% en etapa 3.
6. **Aldeanos amontonados**: `AlliedVillagerHidingGoal` calcula un punto de escondite individual
   por UUID alrededor de la cama, así que aunque varios aldeanos compartan cama no se amontonan.
7. **Reparto de defensores al spawnear**: radio ajustado a 8-16 bloques (punto medio) con
   distancia mínima de 4 bloques entre defensores vivos, evitando amontonamiento inicial.
8. **Número de defensores**: escala con la amenaza real (`defendersForThreat`), no es un número
   fijo. Etapa 1: 1-3, etapa 2: 2-5, etapa 3: 3-7, más hasta 4 extra según amenazas.
9. **Auto-respawn**: solo repone si hay menos defensores vivos que amenazas, y nunca más
   defensores que amenazas vivas.
10. **Defensores quietos en esquinas**: `AlliedPatrolGoal` hace que los defensores patrullen
    por alrededores del asentamiento (16-40 bloques) cuando no tienen objetivo de combate ni
    retirada activa.
11. **Defender aldeanos en peligro**: los defensores sin objetivo detectan aldeanos amenazados
    por monstruos cercanos y los defienden (`findVillagerInDanger`).
12. **Sonido de cuerno de raid**: `SoundEvents.RAID_HORN` suena al iniciar la defensa
    (como en las raids vanilla).
13. **Fuegos artificiales al retirarse**: `FireworkRocketEntity` se lanza al retirarse los
    defensores (como al ganar una raid vanilla).
14. **Monstruos bajo tierra/cuevas**: `AlliedTargetGoal`, `AlliedUnitTargetGoal` y
    `AlliedDefendAllyGoal` solo seleccionan objetivos con línea de visión clara y distancia
    vertical <= 6 bloques, evitando atacar a través de paredes o en cuevas inaccesibles.
15. **Defensa mutua optimizada**: `DefenseAlliesSupport` busca defensores en un AABB limitado
    alrededor de la víctima, en lugar de iterar sobre todas las entidades del nivel (más liviano).
16. **Banner de capitán pillager**: `Items.BANNER.white()` con patrón SKULL en negro
    sobre fondo blanco en Pillagers/Vindicators/Evocadores etapa 2+ (25% probabilidad),
    igual que los capitanes de raid y los pillagers de puestos avanzados (outposts).
17. **Fuegos artificiales de victoria**: al retirarse, cada defensor lanza 3 cohetes con
    explosiones grandes multicolor (rojo, blanco, azul, verde, amarillo) con trail y
    twinkle, desde el centro del evento, igual que al ganar una raid vanilla.
18. **Equipamiento encantado en etapas 2+**: Vindicators con hachas encantadas y Pillagers
    con ballestas encantadas (defensores más fuertes).
19. **Máximo 15 defensores por evento** (era 10).
20. **Evento dura más**: vigilancia 1200 ticks, retirada 900-1800 ticks.
21. **Aldeanos se esconden con prioridad alta**: `AlliedVillagerHidingGoal` prioridad 0
    en `registerGoals`, para que se ejecute antes del pánico vanilla. Además, cancela
    activamente el pánico borrando `IS_PANICKING`, `WALK_TARGET` y `LOOK_TARGET`
    cada tick mientras el aldeano tiene HIDING.
22. Quitado `AlliedUnitTargetGoal` duplicado de `MobMixin` (ya lo añade `MonsterMixin`).

Archivos tocados: `AlliedHostilityRules.java`, `AlliedTargetGoal.java`, `AlliedGoals.java`
(nuevo) y los 5 mixins de entidad. Además: `AlliedPatrolGoal.java` (nuevo),
`AlliedVillagerHidingGoal.java`, `AlliedDefendAllyGoal.java`, `MobMixin.java` (quitado duplicado),
`DefenseEventManager.java` (jockey, probabilidades, reparto de spawn, escalado por amenaza,
sonido de cuerno, fuegos artificiales, defensa de aldeanos, banner, equipamiento encantado),
`DefenseAlliesSupport.java` (optimizado), `VillagerHidingMixin.java` (prioridad alta),
`AlliedPatrolGoal.java` (radio extendido).

Compilación verificada con Gradle: `./gradlew clean build` → BUILD SUCCESSFUL.
Pendiente: copiar el JAR a `mods/` y probar en juego (la persona ejecuta los builds).

Pendientes fuera del alcance de este HANDOFF: Vexes invocados por Evoker todavía tienen sus
goals vanilla; fangs de Evoker; rugido/destrucción de bloques de Ravager; IA de pociones de
Witch para aliados.

### Tercera causa raíz (crash de arranque 16:58)
Con los mixins ya registrados, el arranque fallaba en `EvokerMixin`:
`@Shadow field targetSelector was not located in the target class Evoker`.
Ese campo está declarado en `Mob`, no en `Evoker`, y Mixin exige que el
`@Shadow` esté en la propia clase destino. Solución: `MobAccessor` pasa a ser
una interfaz mixin sobre `Mob` con `@Accessor("targetSelector")` (registrada en
`mixins.datapack_mobs.json`), y los 5 mixins obtienen el selector mediante
`((MobAccessor) this).getTargetSelector()`. Compilación verificada con `javac`
(EXIT=0). Requiere recompilar e reinstalar el JAR.

### Arreglos de Witch, aldeanos e Iron Golem (2026-12-30, tras prueba en juego)
1. **Witch / pociones**: `WitchMixin` sustituye `performRangedAttack` por completo usando la tabla
   contextual documentada en `potion/AlliedWitchPotion.java` (cura aliados heridos con Healing o
   Regeneration, ataca monstruos eligiendo por no muerto/inmunidades, nunca Harming contra no
   muertos ni Poison contra inmunes, evita salpicar aliados/protegidos o curar enemigos, y
   respuesta limitada sin daño directo ante provocación de jugador). Se añade
   `goal/AlliedHealAllyGoal.java` (prioridad 2 en `targetSelector`, cooldown 100 ticks, sin
   bucles) y se conserva la auto-curación vanilla de `aiStep`.
2. **Aldeanos**: `mixin/villager/VillagerHostilesSensorMixin` hace que `isHostile` devuelva false
   para cualquier `AlliedIllager`, así que dejan de huir de Pillager/Vindicator/Evoker/Witch/
   Ravager aliados y siguen huyendo de zombis, esqueletos, etc.
3. **Iron Golem**: `mixin/golem/IronGolemMixin` hace que `canAttack` devuelva false contra
   `AlliedIllager` (bloquea `NearestAttackableTargetGoal`/`HurtByTargetGoal`) y redirige el
   `setTarget` de `doPush` para no fijar objetivo en aliados, manteniendo el ataque a monstruos.
   Ambos mixins nuevos están registrados en `mixins.datapack_mobs.json`.
- Compilación verificada con `javac` (EXIT=0). Pendiente: recompilar/instalar JAR y probar en
  juego (pociones de Witch, huida de aldeanos, Iron Golem vs aliados y vs monstruos).

### Segunda causa raíz (log del mundo `prueba mod pillager`)
El log mostraba el mod cargado, sin errores de mixin, pero aldeanos muertos por Vindicador:
`fabric.mod.json` **no declaraba** `"mixins": ["mixins.datapack_mobs.json"]`, así que los
mixins nunca se aplicaban (comportamiento vanilla). Además, las entradas de
`mixins.datapack_mobs.json` se pasaron a nombres relativos al `package`
(`pillager.PillagerMixin`, etc.). Requiere recompilar y reinstalar el JAR.

## Fase 1B completada y Fase 2 inicial implementada (2026-12-30)

### Fase 1B: piezas añadidas después del HANDOFF anterior
- `MobMixin`: red de seguridad central sobre `setTarget`/`getTarget`; impide que una unidad
  aliada conserve objetivos protegidos, neutrales o no permitidos, y aplica la excepción de
  soporte de Witch y las restricciones de retirada/leash del evento de defensa.
- `EntityMixin`: todos los `AlliedUnit` se consideran aliados entre sí vía
  `considersEntityAsAlly`.
- `goal/AlliedRetaliationGoal`: ventana de 100 ticks contra jugador, cooldown de 200 ticks y
  respuesta individual sin `setAlertOthers`; solo Pillager/Vindicator/Witch responden a
  jugadores; Evoker/Ravager no persiguen jugadores. Los golpes repetidos del mismo atacante no
  reinician el goal ni provocan cascadas.
- `mixin/ravager/RavagerMixin`: filtra el rugido (daño y empuje) a monstruos hostiles válidos y
  evita la destrucción de bloques por el Ravager en `aiStep`. `FarmlandBlockMixin` evita que
  cualquier `AlliedUnit` pise farmland.
- `mixin/vex/VexMixin` + `goal/AlliedVexCopyOwnerTargetGoal` + `mixin/projectile/EvokerFangsMixin`:
  los Vexes aliados copian solo objetivos hostiles válidos del Evoker o buscan monstruos, y los
  fangs solo dañan monstruos hostiles.
- `AlliedHostilityRules.isHostileMonster` excluye ahora `NeutralMob` además de aliados, raiders
  y Endermen.
- `mixin/golem/SnowGolemMixin`: los Snow Golems pasan a ser `AlliedUnit` y sus objetivos se
  sustituyen por `AlliedTargetGoal` (no atacan aliados ni jugadores; siguen atacando monstruos).
- `goal/AlliedHealAllyGoal` y `WitchMixin` comprueban también la retirada del evento.

### Fase 2: evento de defensa del asentamiento (`defense/`)
- `DefenseTags`: etiquetas persistentes de entidad para asociar defensores a un evento, a un
  centro y a la retirada.
- `DefenseEventData`: `SavedData` por dimensión (`datapackmobs:settlement_defense`) con eventos,
  defensores (UUID/tipo/última posición) y cooldowns; se guarda/recarga con el mundo.
- `DefenseEventManager`: activación por campana o cualquier cuerno; requisitos de aldeano vivo
  con cama reclamada (`HOME` + `BedBlock`) en 64 bloques, jugador a 64 del centro, amenaza válida
  (40/16 bloques cerca del centro o de aldeano), sin evento duplicado ni cooldown a 96 bloques;
  etapas 1/2/3 con límite total de 10 entidades; Iron Golem solo si no hay uno residente a 40
  bloques; Ravager excepcional una vez por evento; Snow Golem solo en bioma frío con
  precipitación; vigilancia de 600 ticks; retirada con `AlliedRetreatGoal` y limpieza; duración
  máxima 7200 ticks; cooldown 6000 ticks; limpieza de entidades con etiqueta de evento extinguido.
- `goal/AlliedRetreatGoal`: movimiento de alejamiento del centro durante la retirada.
- Hooks: `mixin/block/BellBlockMixin` (`attemptToRing`) y `mixin/item/InstrumentItemMixin`
  (`InstrumentItem.use`, cualquier `DataComponents.INSTRUMENT`), registrados junto con
  `SnowGolemMixin` en `mixins.datapack_mobs.json`; `DatapackMobsMod` registra
  `ServerTickEvents.END_LEVEL_TICK`.
- Documentación: secciones 12.1 y 12.12 de
  `docs/especificacion_ia_aliada_minecraft_26_4.md` con estado, valores concretos y pendientes.

### Verificación y pendientes
- Compilación de todo `src/main/java` con `javac` contra los jars de Minecraft 26.4.1 + Fabric API
  0.170.1+26.4.1: **EXIT=0** (sin ejecutar Gradle, por indicación de la persona).
- Falta que la persona ejecute `.\gradlew.bat --no-daemon clean build --console=plain`, copie el
  JAR a `mods/` y pruebe en mundo nuevo:
  - Fase 1B (Vexes, fangs, rugido, Snow Golem, neutrales, Witch, aldeanos, Iron Golem,
    retaliación individual).
  - Evento de defensa (campana/cuerno, asentamiento mínimo, amenaza ausente/lejana, etapas,
    vigilancia, retirada, cooldown, persistencia tras descarga/recarga, coexistencia con raid
    vanilla).
  - **Jockey montado**: verificar que el Ravager con Pillager persiga y ataque monstruos, no se
    quede trabado.
  - **Aldeanos**: verificar que se escondan en casas distintas y no se amontonen.
  - **Defensores**: verificar que spawneen repartidos (8-16 bloques, sin amontonamiento).
  - **No ataque bajo tierra**: verificar que los defensores no ataquen monstruos en cuevas o
    bajo el suelo (línea de visión).
  - **Patrullaje**: verificar que los defensores no se queden quietos en esquinas, sino que
    patrullen cerca del centro cuando no haya objetivo.
  - **Escalado por amenaza**: verificar que con pocas amenazas spawneen pocos defensores y no
    lleguen a 10 de la nada.
  - **Banner**: verificar que algunos Pillagers/Vindicators/Evocadores aparezcan con banner.