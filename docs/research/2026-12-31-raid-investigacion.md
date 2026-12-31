# Investigación: sistema de incursiones (Raid) de Minecraft 26.4.1 (Fabric)

**Fecha:** 31/12/2026
**Versión investigada:** Minecraft Java Edition 26.4.1 (Fabric Loader 0.20.1, Fabric API 0.170.1+26.4.1, Java 25)
**Proyecto:** `C:\Users\jjnar\Projects\Datapack_mobs`
**Objetivo:** Determinar un punto de extensión seguro para sustituir los integrantes de las oleadas de Raid vanilla por monstruos hostiles, sin romper conteo, progresión ni finalización de la incursión, y sin tocar Trials/Trial Spawners.

---

## 1. Metodología y procedencia de la evidencia

Toda la información de esta sección está respaldada por **código real de Minecraft 26.4.1**, no por recuerdos ni por documentación de otras versiones.

- Minecraft 26.1+ **no está ofuscado** (según `gradle.properties` del proyecto: *"Minecraft 26.1+ no está ofuscado: no lleva línea mappings"*), por lo tanto los nombres de clases, métodos y campos en el bytecode son los nombres reales de Mojang.
- Se extrajo el jar combinado de Minecraft de la caché de fabric-loom:
  `C:\Users\jjnar\Projects\Datapack_mobs\.gradle\loom-cache\minecraftMaven\net\minecraft\minecraft-merged-11758013b2\26.4.1\minecraft-merged-11758013b2-26.4.1.jar`
  a `C:\Users\jjnar\AppData\Local\Temp\opencode\mc-src`.
- Se inspeccionó con `javap -p -c` (bytecode real, firmas y cuerpos de métodos). Se citan firmas exactas; cuando un valor numérico concreto de balance no se pudo leer con certeza del bytecode, se marca como *hipótesis a validar*.

**Comando usado (ejemplo):**
```bash
javap -p -classpath <mc-src> net.minecraft.world.entity.raid.Raid
javap -p -c -classpath <mc-src> net.minecraft.world.entity.raid.Raid
```

---

## 2. Clase `Raid`: definición, oleadas y almacenamiento de grupos de aparición

### 2.1 Firma de la clase
```
public class net.minecraft.world.entity.raid.Raid
```
Compilado desde `Raid.java`. Es una clase concreta (no abstracta, no interface).

### 2.2 Constructores
- `public Raid(BlockPos center, Difficulty difficulty)` — constructor público usado al iniciar una incursión.
- `private Raid(boolean started, boolean active, long ticksActive, int raidOmenLevel, int groupsSpawned, int raidCooldownTicks, int postRaidTicks, float totalHealth, int numGroups, RaidStatus status, BlockPos center, Set<UUID> heroesOfTheVillage)` — constructor privado usado por el códec de serialización (`MAP_CODEC`).

### 2.3 Campos relevantes (verificados por `javap -p`)
| Campo | Modificador | Tipo | Significado |
|---|---|---|---|
| `groupToLeaderMap` | `private final` | `Map<Integer, Raider>` | grupo → líder de ese grupo |
| `groupRaiderMap` | `private final` | `Map<Integer, Set<Raider>>` | grupo → conjunto de Raiders de ese grupo (el almacén de miembros de oleada) |
| `heroesOfTheVillage` | `private final` | `Set<UUID>` | jugadores con Héroe de la Aldea |
| `ticksActive` | `private long` | ticks transcurridos |
| `center` | `private BlockPos` | centro de la incursión |
| `started` | `private boolean` | si la incursión empezó |
| `totalHealth` | `private float` | vida total de Raiders vivos |
| `raidOmenLevel` | `private int` | nivel de omen (mal agüero) |
| `active` | `private boolean` |
| `groupsSpawned` | `private int` | grupos (oleadas) ya generados |
| `postRaidTicks` | `private int` | ticks después de la última oleada |
| `raidCooldownTicks` | `private int` | enfriamiento entre oleadas |
| `random` | `private final` | `RandomSource` |
| `raidEvent` | `private final` | `ServerBossEvent` (barra de jefe) |
| `numGroups` | `private final int` | número total de grupos/oleadas |
| `status` | `private` | `Raid$RaidStatus` (ONGOING / VICTORY / LOSS / STOPPED) |
| `celebrationTicks` | `private int` |
| `waveSpawnPos` | `private Optional<BlockPos>` | posición de aparición de la oleada actual |

### 2.4 `Raid$RaidStatus` (enum)
```
final class Raid$RaidStatus extends Enum<Raid$RaidStatus> implements StringRepresentable
  ONGOING, VICTORY, LOSS, STOPPED
```

### 2.5 `Raid$RaiderType` (enum de tipos de miembro de oleada)
```
final class Raid$RaiderType extends Enum<Raid$RaiderType> {
  VINDICATOR, EVOKER, PILLAGER, WITCH, RAVAGER
  private final EntityType<? extends Raider> entityType;   // <-- BOUNDED a Raider
  private final int[] spawnsPerWaveBeforeBonus;            // apariciones por oleada (antes de bonus)
  private RaiderType(EntityType<? extends Raider>, int[]);
}
```
Esto es fundamental: el tipo de cada miembro de oleada está tipado como `EntityType<? extends Raider>`. Solo hay 5 tipos en vanilla: Vindicator, Evoker, Pillager, Witch, Ravager.

### 2.6 Cómo se inician las oleadas / se generan los grupos: `spawnGroup`
`private void spawnGroup(ServerLevel level, BlockPos pos)` es el método único que crea a todos los miembros de una oleada. Lógica del bytecode (verificada):

1. `groupsSpawned++`; `totalHealth = 0`.
2. `DifficultyInstance difficulty = level.getCurrentDifficultyAt(pos)`.
3. `boolean bonus = shouldSpawnBonusGroup()`.
4. Itera sobre `Raid$RaiderType.VALUES[]` (los 5 tipos).
5. Para cada tipo:
   - `int count = getDefaultNumSpawns(type, groupIndex, bonus) + getPotentialBonusSpawns(type, random, groupIndex, difficulty, bonus)`.
   - Repite `count` veces:
     - `EntityType et = raiderType.entityType;`
     - `Entity e = et.create(level, EntitySpawnReason.EVENT);`   ← firma verificada
     - `checkcast Raider` → si la entidad creada **no es un `Raider`**, salta `ClassCastException`.
     - Si es el primero y `canBeLeader()`: `setPatrolLeader(true)`; `setLeader(groupIndex, entity)`.
     - `joinRaid(level, groupIndex, entity, pos, false)` (registra en la oleada).
     - **Si `entityType == EntityTypes.RAVAGER`:** también genera un jinete (Pillager en NORMAL, o Evoker/Vindicador en HARD según condiciones), lo `joinRaid`, lo `snapTo` y lo monta sobre el ravager (`mount.startRiding(ravager)`). Ambos (ravager y jinete) se registran por separado como Raiders.

Métodos privados auxiliares de `spawnGroup`:
- `private int getDefaultNumSpawns(Raid$RaiderType, int waveIndex, boolean bonus)`
- `private int getPotentialBonusSpawns(Raid$RaiderType, RandomSource, int, DifficultyInstance, boolean)` — usa un `tableswitch` sobre `raiderType.ordinal()` (0..4) para devolver bonus por tipo.
- `private boolean shouldSpawnGroup()` — verdadero solo si `raidCooldownTicks == 0` y `(groupsSpawned < numGroups || shouldSpawnBonusGroup())` y `getTotalRaidersAlive() == 0`.
- `private boolean shouldSpawnBonusGroup()` — `isFinalWave() && getTotalRaidersAlive() == 0 && hasBonusWave()`.
- `private boolean hasMoreWaves()` — `(hasBonusWave() && !hasSpawnedBonusWave()) || !isFinalWave()`.
- `private boolean isFinalWave()` — `groupsSpawned == numGroups`.
- `private boolean hasBonusWave()` — `raidOmenLevel > 1`.
- `private boolean hasSpawnedBonusWave()` — `groupsSpawned > numGroups`.

### 2.7 Registro de miembros de una oleada: `joinRaid` y `addWaveMob`
```
public void joinRaid(ServerLevel level, int group, Raider raider, BlockPos pos, boolean flag)
public boolean addWaveMob(ServerLevel level, int group, Raider raider, boolean addHealth)
private boolean addWaveMob(ServerLevel level, int group, Raider raider)
```
- `joinRaid` llama a `addWaveMob(level, group, raider, false)`, luego:
  - `raider.setCurrentRaid(this)`; `raider.setWave(group)`; `raider.setCanJoinRaid(true)`; `raider.setTicksOutsideRaid(0)`;
  - si `!flag && pos != null`: `raider.setPos(...)`;
  - `raider.finalizeSpawn(level, difficulty, EntitySpawnReason.EVENT, null)`;
  - `raider.applyRaidBuffs(level, wave, false)` (método abstracto de Raider);
  - `raider.setOnGround(true)`;
  - `level.addFreshEntityWithPassengers(raider)`.
- `addWaveMob(...)`: `groupRaiderMap.computeIfAbsent(group, k -> new HashSet<>())` → `Set<Raider>`; re-add por UUID; `set.add(raider)`; si `addHealth`: `totalHealth += raider.getHealth()`; `updateBossbar()`; `setDirty(level)`; devuelve `true`.

> **Conclusión verificada:** el único contenedor de miembros de oleada es `Map<Integer, Set<Raider>> groupRaiderMap`. Solo se admiten instancias de `Raider`.

---

## 3. Conteo de enemigos restantes y detección de fin de oleada

### 3.1 `getTotalRaidersAlive()` (EL conteo)
```
public int getTotalRaidersAlive()
```
Bytecode: hace `stream()` sobre `groupRaiderMap.values()` (una `Collection<Set<Raider>>`), `mapToInt(Set::size)` y `.sum()`. Es decir, **suma el tamaño de todos los conjuntos de Raiders de todas las oleadas**. Es la fuente de verdad del conteo.

### 3.2 `updateRaiders()` — limpieza de miembros muertos/desaparecidos/descargados
`private void updateRaiders(ServerLevel level)` se ejecuta cada 20 ticks desde `tick()`. Itera `groupRaiderMap` y marca para eliminación al Raider que cumpla cualquiera de:
- `raider.isRemoved()` (muerto/eliminado);
- cambió de dimensión (`level.dimension != raid level dimension`);
- `blockPosition().distSqr(center) >= 12544.0` (más de 112 bloques del centro);
- `tickCount > 600` y `level.getEntity(uuid) == null` (desapareció / chunk descargado y no se recargó la entidad);
- no está en una aldea, `noActionTime > 2400` y `ticksOutsideRaid >= 30` (demasiado tiempo fuera de la incursión sin acción).

Para cada uno marcado: `removeFromRaid(level, raider, true)`; si era líder de patrulla: `removeLeader(wave)`.

### 3.3 `removeFromRaid`
```
public void removeFromRaid(ServerLevel level, Raider raider, boolean flag)
```
- Obtiene `groupRaiderMap.get(raider.getWave())` → `Set<Raider>`; `set.remove(raider)`.
- Si se eliminó: `totalHealth -= raider.getHealth()`; `raider.setCurrentRaid(null)`; `updateBossbar()`; `setDirty(level)`.

### 3.4 `Raider.die()` — qué pasa cuando muere un integrante
`Raider` extiende `PatrollingMonster`. Su `die(DamageSource)` (verificado):
- si `level` es `ServerLevel` y hay `raid = getCurrentRaid()` distinto de null:
  - si es líder de patrulla: `raid.removeLeader(getWave())`;
  - si el causante del daño es un jugador: `raid.addHeroOfTheVillage(causante)`;
  - `raid.removeFromRaid(level, this, false)`.

### 3.5 Detección de fin de oleada y victoria/derrota (`tick()`)
`public void tick(ServerLevel level)` es el bucle principal. Lógica clave verificada:

- `ticksActive++`; si `>= 48000` → `stop()` (timeout de incursión).
- `int raidersAlive = getTotalRaidersAlive()`.
- Si `raidersAlive == 0 && hasMoreWaves()`: gestiona `raidCooldownTicks` (300 ticks) y, al llegar a 0 con `groupsSpawned > 0`, reinicia cooldown a 300 y genera el siguiente grupo vía `spawnGroup`. **Es decir: una nueva oleada solo aparece cuando no queda ningún Raider vivo.**
- Cada 20 ticks: `updatePlayers(level)` y `updateRaiders(level)`.
- Barra de jefe: si `raidersAlive` entre 1 y 2, muestra `event.minecraft.raid.raiders_remaining` con el conteo.
- `shouldSpawnGroup()`: si verdadero, busca `waveSpawnPos`, `started = true`, `spawnGroup(level, pos)`, sonido. Reintenta hasta 5 veces; si no encuentra posición, `stop()`.
- **Victoria:** si `isStarted() && !hasMoreWaves() && getTotalRaidersAlive() == 0`:
  - `postRaidTicks++`; al alcanzar 40 → `status = VICTORY`, otorga `HERO_OF_THE_VILLAGE` (48000 ticks, nivel `raidOmenLevel - 1`) a los héroes, otorga stat `RAID_WIN` y dispara criterio de avance `CriteriaTriggers.RAID_WIN`.
- **Derrota:** `isLoss()` devuelve `status == LOSS` (el status LOSS se asigna en otras rutas del código, p. ej. `stop()` cuando no hay jugadores).

Métodos de estado (firmas verificadas, todos delegan al campo `status` salvo los indicados):
```
public boolean isOver()              // isVictory() || isLoss()
public boolean isVictory()           // status == VICTORY
public boolean isLoss()              // status == LOSS
public boolean isStopped()           // status == STOPPED
public boolean isActive()            // campo active
public boolean isStarted()           // campo started
public boolean isBetweenWaves()      // hasFirstWaveSpawned() && getTotalRaidersAlive() == 0 && raidCooldownTicks > 0
public boolean hasFirstWaveSpawned() // groupsSpawned > 0
public Set<Raider> getAllRaiders()   // unión de todos los Set<Raider> de groupRaiderMap
public int getTotalRaidersAlive()    // suma de tamaños de groupRaiderMap
public Raider getLeader(int); public void setLeader(int, Raider); public void removeLeader(int)
```

---

## 4. Clase `Raider`: qué requiere el sistema vanilla

`Raider` es una **clase abstracta** (no es interface):
```
public abstract class net.minecraft.world.entity.raid.Raider extends PatrollingMonster
  protected Raider(EntityType<? extends Raider>, Level);
  protected static final EntityDataAccessor<Boolean> IS_CELEBRATING;
  protected Raid raid;                 // la incursión a la que pertenece
  private int wave;
  private boolean canJoinRaid;
  private int ticksOutsideRaid;
```
Métodos relevantes (verificados):
- `public abstract void applyRaidBuffs(ServerLevel, int wave, boolean)` — se invoca al unirse a la oleada.
- `public boolean canJoinRaid()` / `setCanJoinRaid(boolean)`.
- `public void aiStep()` — **auto-registro:** si está en `ServerLevel`, vive, `canJoinRaid` y no tiene `currentRaid`, busca `level.getRaidAt(pos)` y, si `Raids.canJoinRaid(this)`, llama `raid.joinRaid(level, groupsSpawned, this, null, true)`. Es el camino por el que un Raider cargado desde chunk se vuelve a unir a la incursión.
- `public void die(DamageSource)` — llama a `raid.removeFromRaid(level, this, false)` (ver sección 3.4).
- `public boolean removeWhenFarAway(double)` — **devuelve `false` si está en una incursión** (no se despieza por distancia).
- `public boolean requiresCustomPersistence()` — devuelve `true` si está en una incursión (se guarda con el chunk).
- `public int getTicksOutsideRaid()` / `setTicksOutsideRaid(int)`.
- `public boolean hurtServer(ServerLevel, DamageSource, float)` — si está en incursión activa, `raid.updateBossbar()`.
- `public SpawnGroupData finalizeSpawn(...)` — para `EntityTypes.WITCH` con `EntitySpawnReason.NATURAL` pone `canJoinRaid = false`; en cualquier otro caso `true`.

---

## 5. ¿Qué pasa si se genera un NO-Raider (Zombie, Creeper, etc.) como integrante de oleada?

Esta es la sección más importante para la decisión de diseño.

### Evidencia verificable del bloqueo
1. **`RaiderType.entityType` es `EntityType<? extends Raider>`** (bounded). Los únicos tipos válidos son los 5 del enum (Vindicator, Evoker, Pillager, Witch, Ravager).
2. **`spawnGroup` hace `checkcast Raider`** sobre el resultado de `EntityType.create(level, EntitySpawnReason.EVENT)`. Si se intenta crear una entidad que no es `Raider` (p. ej. `EntityType.ZOMBIE`), el `checkcast` lanza `ClassCastException`.
3. **`groupRaiderMap` es `Map<Integer, Set<Raider>>`** y `addWaveMob`/`joinRaid` reciben `Raider`. Un `Zombie` no puede añadirse (incompatibilidad de tipo).
4. **`getTotalRaidersAlive()` cuenta solo `groupRaiderMap`.** Un no-Raider no entra en el conteo.
5. **Un no-Raider no hereda las protecciones de `Raider`:**
   - `removeWhenFarAway` devuelve `false` solo para Raiders en incursión; un Zombie **sí se despieza por distancia**.
   - `requiresCustomPersistence` devuelve `true` solo si está en incursión; un Zombie **no se guarda** al descargar el chunk.
   - `Raider.die()` es quien llama a `removeFromRaid`; la muerte de un Zombie no notifica a la incursión.

### Riesgos si se fuerza un no-Raider como integrante
| Riesgo | Consecuencia |
|---|---|
| `ClassCastException` en `spawnGroup` | Carga/crash del servidor al generar la oleada si se sustituye el `EntityType` en `RaiderType`. |
| No contado en `getTotalRaidersAlive()` | Si no se registra, el conteo puede quedar en 0 mientras hay mobs vivos → la oleada "termina" prematuramente o se declara victoria antes de tiempo. |
| No registrado en `groupRaiderMap` | `removeFromRaid` nunca se llama por su muerte; no se reduce `totalHealth`; la barra de jefe no se actualiza correctamente. |
| Despawn por distancia | `removeWhenFarAway` no protege al no-Raider; puede desaparecer mientras la oleada está activa. |
| No se guarda al descargar chunk | `requiresCustomPersistence` falso; al recargar el chunk el mob no está, rompiendo progresión. |
| Sin `applyRaidBuffs` | No recibe mejoras por oleada. |

**Conclusión verificada:** **no es posible sustituir un integrante de oleada por un `Zombie`, `Creeper`, `Skeleton`, `Spider`, `Slime`, `Drowned` literal y que el sistema vanilla lo cuente, siga y progrese normalmente.** El sistema de Raid está acoplado a la clase `Raider`, no a una interfaz genérica de "entidad hostil".

---

## 6. Monturas y jinetes (jockeys) dentro del conteo y seguimiento

En `spawnGroup`, cuando el tipo es `RAVAGER`, se genera además un jinete (Pillager/Evoker/Vindicator según dificultad y condiciones):
- El jinete se crea con `EntityType.create(level, EntitySpawnReason.EVENT)` + `checkcast Raider`.
- Se llama `joinRaid(level, group, rider, pos, false)` → el jinete entra en `groupRaiderMap` como un `Raider` independiente.
- `rider.snapTo(pos, 0, 0)` y `rider.startRiding(ravager, false, false)`.

**Consecuencia verificada:** ravager y su jinete son **dos entradas separadas** en `groupRaiderMap` y cuentan como **dos enemigos restantes** en `getTotalRaidersAlive()`. Cada uno tiene su propia entrada en el `Set<Raider>` de su oleada, su propio `removeFromRaid` al morir, y su propio `updateRaiders`. No hay entidades huérfanas desde el punto de vista del conteo: ambos son trackeados individualmente.

Esto significa que un punto de extensión que quiera manejar monturas debe tratar a jinete y montura como Raiders independientes (ambos `EntityType<? extends Raider>`).

---

## 7. Gestión de entidades al morir, desaparecer o descargar chunks

- **Muerte:** `Raider.die()` → `raid.removeFromRaid(level, this, false)`. El conteo baja en el siguiente `getTotalRaidersAlive()` y `updateRaiders` también limpia entradas `isRemoved()`.
- **Desaparición / chunk descargado:** `updateRaiders()` detecta `level.getEntity(uuid) == null` (con `tickCount > 600`) y lo elimina de `groupRaiderMap` vía `removeFromRaid`. Como `requiresCustomPersistence()` es `true` para Raiders en incursión, la entidad se guarda con el chunk y, al recargar, `Raider.aiStep()` la vuelve a unir mediante `raid.joinRaid(...)` (auto-registro).
- **Fuera de bounds:** si `distSqr(center) >= 12544` (112 bloques) se marca para remoción.
- **Inactividad:** `ticksOutsideRaid >= 30` (solo se incrementa si no está en aldea y `noActionTime > 2400`) → remoción.

Un no-Raider **no participa** en ninguno de estos flujos de `Raid`/`updateRaiders` (no está en `groupRaiderMap`).

---

## 8. Candidatos a punto de extensión para modificar SOLO la composición de oleades

Se evalúan candidatos que modifiquen únicamente qué entidades se generan en cada oleada, sin duplicar ni reemplazar la lógica de activación/progreso/finalización.

### Candidato A — Mixin sobre `Raid.spawnGroup(ServerLevel, BlockPos)` sustituyendo `RaiderType.entityType`
**Descripción:** Inyectar en el método privado `spawnGroup` para usar, en lugar del `entityType` del `RaiderType` vanilla, un `EntityType<? extends Raider>` personalizado (un monstruo hostil que sea subclase de `Raider`).

| Pros | Contras / Riesgos |
|---|---|
| Único punto de generación de todos los miembros de oleada (choke point). | `spawnGroup` es **privado**: requiere mixin con access widener o re-target. |
| El reemplazo sigue siendo `Raider` → fluye por `joinRaid` → `groupRaiderMap` → `getTotalRaidersAlive()` → conteo, fin de oleada, victoria/derrota **conservados al 100 %**. | El `EntityType` de reemplazo **debe ser `<? extends Raider>`** (bounded + `checkcast`). No se puede usar `EntityType.ZOMBIE`, `CREEPER`, etc. literales. |
| No toca `tick()`, `updateRaiders()`, `removeFromRaid()`, `isOver/isVictory/isLoss`, `RaidStatus`. | Requiere crear una entidad custom que extienda `Raider` (con IA/aspecto de zombi/esqueleto/etc.) y registrarla como `EntityType<? extends Raider>`. |
| No duplica lógica vanilla. | Los 5 `RaiderType` son `final enum`; no se pueden agregar tipos al enum sin mixin estático. |
| No toca Trials (ver §9). | Balance de cantidades por oleada (`spawnsPerWaveBeforeBonus`) se hereda del tipo sustituido; hay que ajustar a mano. |

### Candidato B — Mixin sobre `Raid.addWaveMob` / `joinRaid`
**Descripción:** Interceptar el registro de cada miembro para sustituirlo.

| Pros | Contras / Riesgos |
|---|---|
| Punto de registro central. | Mismo techo de `Raider`: solo acepta `Raider`. |
| Permite envolver el `addWaveMob` público. | Más superficie que `spawnGroup` (se entremezcla con registro y bossbar); mayor riesgo de efectos secundarios en el conteo y `totalHealth`. |

### Candidato C — Mixin sobre el enum `Raid$RaiderType` (constructor / `entityType` / `spawnsPerWaveBeforeBonus`)
**Descripción:** Reemplazar el `entityType` y/o el array de apariciones de los `RaiderType` existentes.

| Pros | Contras / Riesgos |
|---|---|
| Cambio declarativo de composición por tipo. | `RaiderType` es `final enum` con `VALUES` privado y estático; modificar sus campos requiere manipulación de bytecode estático (frágil). |
| | Sigue sujeto al bound `EntityType<? extends Raider>` y al `checkcast`. |

### Candidato D — `ServerLivingEntityEvents.AfterDeath` (Fabric API)
**Descripción:** Usar el evento de muerte de Fabric para manejar muertes de mobs de oleada.

| Pros | Contras / Riesgos |
|---|---|
| API pública de Fabric, sin mixin. | Solo maneja la muerte; **no controla qué entidad se genera**. `Raider.die()` ya llama a `removeFromRaid`; el evento es redundante para el conteo y no sirve para sustituir la generación. |

### Candidato E — Cancelar spawn vanilla + generar no-Raiders propios + conteo paralelo
**Descripción:** Dejar que `spawnGroup` genere, cancelar los illagers, generar Zombies/Creeper propios y llevar un conteo aparte.

| Pros | Contras / Riesgos |
|---|---|
| Permite usar entidades `Zombie`, `Creeper`, etc. literales. | **Rompe el conteo vanilla:** `getTotalRaidersAlive()` sería 0 (sin Raiders) → `tick()` considera oleada terminada y declara victoria prematuramente (`!hasMoreWaves() && getTotalRaidersAlive()==0`). |
| | Obliga a **reemplazar lógica de progreso/finalización** (`tick`, `shouldSpawnGroup`, victoria), violando la restricción de no reemplazar lógica vanilla. |
| | Los no-Raiders se despierzan, no se guardan, no se trackean por `updateRaiders`. |

**Veredicto de Candidato E:** no cumple el requisito de "no romper conteo/progresión/finalización sin reemplazar lógica vanilla". Descartado como punto seguro.

### Candidato F — Hacer que `Zombie` extienda `Raider`
**Descripción:** Cambiar la jerarquía de `Zombie` para que sea un `Raider`.

| Pros | Contras / Riesgos |
|---|---|
| Permitiría usar Zombie literal como integrante de oleada. | **Extremadamente invasivo:** `Zombie` extiende `Monster`; `Raider` extiende `PatrollingMonster`. Rompe la jerarquía de `Zombie` en todo el juego (spawn natural, mazmorras, huevos, etc.). No es un cambio localizado a oleadas. | Descartado.

---

## 9. Evidencia de aislamiento respecto a Trials / Trial Spawner / Ominous Trials

- Las clases de Trial Spawner residen en paquetes separados:
  - `net.minecraft.world.level.block.TrialSpawnerBlock`
  - `net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity`
  - `net.minecraft.world.level.block.entity.trialspawner.*` (`PlayerDetector`, etc.)
  - `net.minecraft.client.particle.TrialSpawnerDetectionParticle`, `TrialSpawnerRenderer`
  - `net.minecraft.util.datafix.fixes.TrialSpawnerConfigFix`, `TrialSpawnerConfigInRegistryFix`
- Las clases de Raid residen en `net.minecraft.world.entity.raid.*` (`Raid`, `Raider`, `Raids`, `RaiderType`, `RaidStatus`).
- **Revisión del bytecode de `Raid`, `Raider` y `Raids`:** no hay referencias a `TrialSpawner`, `OminousTrialSpawner`, `TrialSpawnerBlockEntity` ni a clases de Trial Chambers. Los métodos de spawn de Raid usan `EntityType.create(level, EntitySpawnReason.EVENT)`, genérico y ajeno a Trials.
- `Raids` extiende `SavedData` (datos guardados de incursión) con su propio `RAID_FILE_ID` y códec; no comparte almacenamiento con Trial Spawners.

**Conclusión verificada:** un mixin sobre `Raid.spawnGroup` (o `addWaveMob`/`joinRaid`) **no toca ni afecta a TrialSpawner, OminousTrialSpawner ni Trial Chambers**. Se cumple el requisito #9.

---

## 10. Recomendación del punto de extensión más seguro y menos invasivo

**Punto de extensión recomendado: Mixin sobre `Raid.spawnGroup(ServerLevel, BlockPos)` que sustituya `RaiderType.entityType` por un `EntityType<? extends Raider>` personalizado.**

### Por qué es el más seguro
1. Es el **único lugar** donde se crean y registran los miembros de oleada (`EntityType.create` + `checkcast Raider` + `joinRaid`). Modificarlo afecta a todas las oleadas de una sola vez, sin duplicar lógica.
2. Al mantener el reemplazo dentro del tipo `Raider`, se conserva íntegro:
   - `groupRaiderMap` (seguimiento de miembros),
   - `getTotalRaidersAlive()` (conteo),
   - `shouldSpawnGroup()` / `hasMoreWaves()` (progresión entre oleadas),
   - `tick()` → victoria (`status = VICTORY`) tras 40 ticks sin raiders y sin más oleadas,
   - `isLoss()` / `isOver()`,
   - `removeFromRaid` / `updateRaiders` (muerte, despawn, descarga de chunk),
   - `Raider.die()` (Héroe de la Aldea, removal de líder).
3. No se toca `tick()`, `updateRaiders()`, `removeFromRaid()`, `RaidStatus`, ni el sistema de activación (Bad Omen / botella ominosa / `Raids.createOrExtendRaid`).
4. No hay interacción con Trials (ver §9).
5. Fabric API **no ofrece** evento de incursión ni evento de spawn de entidad (se inspeccionó `fabric-entity-events-v1`, que solo tiene `ServerLivingEntityEvents` — daño/muerte, no spawn — y no hay evento de Raid). Por tanto, el mixin es el mecanismo adecuado y no hay una API de Fabric que se esté ignorando.

### Limitación obligatoria (honestidad técnica)
El reemplazo **debe ser una entidad que extienda `Raider`** (`EntityType<? extends Raider>`), debido al `checkcast Raider` en `spawnGroup` y al tipo de `groupRaiderMap`. Por lo tanto:

- **No se puede** usar `EntityType.ZOMBIE`, `CREEPER`, `SKELETON`, `SPIDER`, `SLIME`, `DROWNED` como miembros de oleada trackeados por el sistema vanilla sin romper el conteo.
- **Opción viable dentro de este punto:** crear una entidad custom que extienda `Raider` (con IA y apariencia de zombi/esqueleto/creeper/etc.), registrarla como `EntityType<? extends Raider>`, y usarla en `spawnGroup` en sustitución de los `RaiderType` vanilla. Así se conserva conteo, progresión y finalización.

Si el requisito es estrictamente "entidades `Zombie`/`Creeper` literales contadas por la incursión", **no hay un punto de extensión seguro sin tocar la lógica de conteo/progreso** (se descartan los Candidatos E y F). Esa decisión requiere validación con el autor del proyecto.

### Implementación sugerida (convenios del proyecto)
El proyecto ya usa mixins (paquete `com.datapackmobs.mixin`) y un access widener (`src/main/resources/datapack_mobs.accesswidener`). El mixin debería:
- Apuntar a `net.minecraft.world.entity.raid.Raid` y a su método privado `spawnGroup` (requiere que el access widener exponga el método o usar un mixin que re-targete).
- Sustituir `raiderType.entityType` por el `EntityType<? extends Raider>` custom según bioma/oleada.
- Registrar el mixin en `mixins.datapack_mobs.json` y el access widener según corresponda.

---

## 11. Resumen: verificado vs. hipotésis

### Verificado con código real de 26.4.1 (bytecode `javap -p -c`)
- `Raid`, `Raider`, `RaiderType`, `RaidStatus`, `Raids`: firmas, campos y cuerpos de métodos clave (`spawnGroup`, `joinRaid`, `addWaveMob`, `removeFromRaid`, `getTotalRaidersAlive`, `updateRaiders`, `tick`, `isOver/isVictory/isLoss/isStopped/isStarted/isBetweenWaves`, `Raider.die`, `Raider.aiStep`, `Raider.removeWhenFarAway`, `Raider.requiresCustomPersistence`).
- `groupRaiderMap: Map<Integer, Set<Raider>>` es el único almacén de miembros de oleada; `getTotalRaidersAlive()` suma sus tamaños.
- `checkcast Raider` en `spawnGroup`; `EntityType<? extends Raider>` bound en `RaiderType.entityType`.
- `RaidStatus`: ONGOING, VICTORY, LOSS, STOPPED; victoria tras `postRaidTicks >= 40` con `!hasMoreWaves() && getTotalRaidersAlive() == 0`.
- Los jinetes de Ravager se registran como Raiders independientes (cuentan por separado).
- `TrialSpawner` / `OminousTrialSpawner` / Trial Chambers están en paquetes separados y no son referenciados por `Raid`/`Raider`/`Raids`.
- Fabric API 0.170.1+26.4.1 no expone evento de Raid ni de spawn de entidad (`fabric-entity-events-v1` solo tiene daño/muerte).

### Hipótesis que requieren validación en el código real / en juego
- Los valores exactos de `spawnsPerWaveBeforeBonus` y `getPotentialBonusSpawns` por tipo y dificultad (se vio la estructura `tableswitch` por `ordinal()`, no se confirmaron todos los literales numéricos).
- El mapeo exacto de `getNumGroups(Difficulty)` por dificultad (se vio un switch sintético `$SwitchMap`; los valores por dificultad dependen de su inicialización estática).
- Comportamiento fino de `Raids.createOrExtendRaid` / activación por Bad Omen y botella ominosa (se confirmó la firma, no se leyó el cuerpo completo).
- Balance y probabilidades de composición por bioma (zombis, skeletons, creepers, jockeys, monturas) — son decisiones de diseño, no del sistema vanilla.
- Que un `EntityType<? extends Raider>` custom con IA de zombi funcione correctamente en `spawnGroup` (debe validarse compilando y probando en juego).

---

## Archivos de referencia (extraídos para esta investigación)
- `C:\Users\jjnar\AppData\Local\Temp\opencode\mc-src\net\minecraft\world\entity\raid\Raid.class` (+ `Raid$RaiderType`, `Raid$RaidStatus`)
- `C:\Users\jjnar\AppData\Local\Temp\opencode\mc-src\net\minecraft\world\entity\raid\Raider.class`
- `C:\Users\jjnar\AppData\Local\Temp\opencode\mc-src\net\minecraft\world\entity\raid\Raids.class`
- Bytecode volcado en: `C:\Users\jjnar\AppData\Local\Temp\opencode\Raid.txt` y `Raider.txt`
- Origen del jar: `...\.gradle\loom-cache\minecraftMaven\net\minecraft\minecraft-merged-11758013b2\26.4.1\minecraft-merged-11758013b2-26.4.1.jar`
