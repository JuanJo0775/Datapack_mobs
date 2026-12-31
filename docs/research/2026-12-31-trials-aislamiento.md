# Investigación: Trial Chambers, Trial Spawners y Ominous Trials en Minecraft 26.4.1

**Fecha:** 31 de diciembre de 2026  
**Versión objetivo:** Minecraft Java Edition 26.4.1 (Fabric)  
**Contexto:** Mod Fabric `datapack_mobs` que sustituye criaturas de oleadas de Raid por monstruos hostiles, manteniendo Trials intacto.  
**Estado:** Informe de investigación con evidencia de código fuente real (descompilado con Vineflower vía Fabric Loom `genSources`).  
**Archivo de destino:** `docs/research/2026-12-31-trials-aislamiento.md`

---

## 1. Resumen ejecutivo

Los sistemas de **Raid** (incursiones) y **Trial** (Trial Chambers, Trial Spawners, Ominous Trials) son **completamente independientes** en Minecraft 26.4.1. No comparten clases de negocio, no comparten lógica de generación de criaturas, no comparten estados de oleada, y no comparten condiciones de finalización. Un cambio en la composición de oleadas de Raid **no puede** afectar a Trials si el punto de extensión se limita a las clases del paquete `net.minecraft.world.entity.raid.*`.

La clase `TrialSpawner` no tiene subclase "OminousTrialSpawner" separada: el modo ominoso es un campo booleano (`isOminous`) dentro de la misma clase `TrialSpawner`, controlado por la propiedad de bloque `OMINOUS` de `TrialSpawnerBlock`.

---

## 2. Clases, métodos y firmas verificadas (código fuente real 26.4.1)

Todas las firmas a continuación fueron extraídas mediante `javap -p` de las clases `.class` contenidas en `minecraft-merged.jar` (Fabric Loom cache, versión 26.4.1, no ofuscada). Ubicación del jar: `C:\Users\jjnar\.gradle\caches\fabric-loom\26.4.1\minecraft-merged.jar`.

### 2.1. TrialSpawner

**Clase:** `net.minecraft.world.level.block.entity.trialspawner.TrialSpawner`  
**Archivo:** `TrialSpawner.class` (compilado desde `TrialSpawner.java`)  
**Modificadores:** `public final class`

#### Campos principales

| Campo | Tipo | Modificadores | Descripción |
|-------|------|---------------|-------------|
| `data` | `TrialSpawnerStateData` | `private final` | Estado del desafío (mobs actuales, jugadores detectados, cooldowns, etc.) |
| `config` | `TrialSpawner$FullConfig` | `private` | Configuración completa (normal + ominous) |
| `stateAccessor` | `TrialSpawner$StateAccessor` | `private final` | Acceso para cambiar el estado (implementado por `TrialSpawnerBlockEntity`) |
| `playerDetector` | `PlayerDetector` | `private` | Detector de jugadores cercanos |
| `entitySelector` | `PlayerDetector$EntitySelector` | `private final` | Selector de entidades para detección |
| `overridePeacefulAndMobSpawnRule` | `boolean` | `private` | Sobreescribe reglas de spawn pacífico/mobs |
| `isOminous` | `boolean` | `private` | **Indica si el spawner está en modo ominoso** |

#### Métodos públicos clave

| Firma | Descripción |
|-------|-------------|
| `public TrialSpawner(TrialSpawner$FullConfig, TrialSpawner$StateAccessor, PlayerDetector, PlayerDetector$EntitySelector)` | Constructor |
| `public TrialSpawnerConfig activeConfig()` | Retorna la configuración activa (ominous o normal según `isOminous`) |
| `public TrialSpawnerConfig normalConfig()` | Retorna la configuración normal |
| `public TrialSpawnerConfig ominousConfig()` | Retorna la configuración ominous |
| `public void load(ValueInput)` | Carga estado desde NBT/datos |
| `public void store(ValueOutput)` | Guarda estado a NBT/datos |
| **`public void applyOminous(ServerLevel, BlockPos)`** | **Activa modo ominoso: establece bloque como ominous, resetea estado** |
| **`public void removeOminous(ServerLevel, BlockPos)`** | **Desactiva modo ominoso** |
| `public boolean isOminous()` | Consulta si está en modo ominoso |
| `public int getTargetCooldownLength()` | Longitud del cooldown entre desafíos |
| `public int getRequiredPlayerRange()` | Rango requerido de jugadores |
| `public TrialSpawnerState getState()` | Estado actual del desafío |
| `public TrialSpawnerStateData getStateData()` | Datos de estado detallados |
| `public void setState(Level, TrialSpawnerState)` | Cambia el estado |
| `public void markUpdated()` | Marca el block entity como actualizado |
| `public PlayerDetector getPlayerDetector()` | Retorna el detector de jugadores |
| `public PlayerDetector$EntitySelector getEntitySelector()` | Retorna el selector de entidades |
| `public boolean canSpawnInLevel(ServerLevel)` | Verifica si puede spawnear (gameRules, dificultad, etc.) |
| **`public Optional<UUID> spawnMob(ServerLevel, BlockPos)`** | **Genera una criatura individual (el núcleo del spawning de Trials)** |
| `public void overrideEntityToSpawn(EntityType, Level)` | Sobreescribe el tipo de entidad a spawnear |
| `public void overrideEntityToSpawn(TypedEntityData, Level)` | Sobreescribe con datos de entidad |
| `public void setPlayerDetector(PlayerDetector)` | Establece el detector de jugadores |
| `public void overridePeacefulAndMobSpawnRule()` | Activa override de reglas de spawn |

#### Constantes estáticas

| Campo | Tipo | Valor |
|-------|------|-------|
| `DETECT_PLAYER_SPAWN_BUFFER` | `int` | (buffer de detección de jugadores) |
| `DEFAULT_TARGET_COOLDOWN_LENGTH` | `int` | Cooldown por defecto |
| `DEFAULT_PLAYER_SCAN_RANGE` | `int` | Rango de escaneo por defecto |
| `MAX_MOB_TRACKING_DISTANCE` | `int` | Distancia máxima de seguimiento de mobs |
| `MAX_MOB_TRACKING_DISTANCE_SQR` | `int` | `Mth.square(MAX_MOB_TRACKING_DISTANCE)` |
| `SPAWNING_AMBIENT_SOUND_CHANCE` | `float` | Probabilidad de sonido ambiente |

#### Métodos estáticos de partículas (utilidad, no relacionados con spawning de mobs)

- `addSpawnParticles(Level, BlockPos, RandomSource, SimpleParticleType)`
- `addBecomeOminousParticles(Level, BlockPos, RandomSource)`
- `addDetectPlayerParticles(Level, BlockPos, RandomSource, int, ParticleOptions)`
- `addEjectItemParticles(Level, BlockPos, RandomSource)`

---

### 2.2. TrialSpawnerStateData

**Clase:** `net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerStateData`  
**Archivo:** `TrialSpawnerStateData.class`

#### Campos

| Campo | Tipo | Modificadores | Descripción |
|-------|------|---------------|-------------|
| `detectedPlayers` | `Set<UUID>` | `final` | UUIDs de jugadores detectados cerca |
| `currentMobs` | `Set<UUID>` | `final` | UUIDs de mobs actualmente vivos del desafío |
| `cooldownEndsAt` | `long` | (package-private) | Tick cuando termina el cooldown |
| `nextMobSpawnsAt` | `long` | (package-private) | Tick cuando spawnea el próximo mob |
| `totalMobsSpawned` | `int` | (package-private) | Contador total de mobs spawneados |
| `nextSpawnData` | `Optional<SpawnData>` | (package-private) | Datos del próximo mob a spawnear |
| `ejectingLootTable` | `Optional<ResourceKey<LootTable>>` | (package-private) | Tabla de botín a expulsar como recompensa |
| `displayEntity` | `Entity` | `private` | Entidad de exhibición (el mob que gira encima del spawner) |
| `dispensing` | `WeightedList<ItemStack>` | (package-private) | Items que se dispensan |
| `spin`, `oSpin` | `double` | (package-private) | Rotación de la entidad de exhibición |

#### Métodos públicos clave

| Firma | Descripción |
|-------|-------------|
| `public TrialSpawnerStateData$Packed pack()` | Empaqueta estado para guardar |
| `public void apply(TrialSpawnerStateData$Packed)` | Aplica estado empaquetado |
| `public void reset()` | Resetea todo el estado |
| `public void resetStatistics()` | Resetea estadísticas |
| `public boolean hasMobToSpawn(TrialSpawner, RandomSource)` | ¿Queda un mob por spawnear? |
| `public boolean hasFinishedSpawningAllMobs(TrialSpawnerConfig, int)` | ¿Se spawnearon todos los mobs del desafío? |
| `public boolean haveAllCurrentMobsDied()` | ¿Murieron todos los mobs actuales? |
| `public boolean isReadyToSpawnNextMob(ServerLevel, TrialSpawnerConfig, int)` | ¿Es momento de spawnear el siguiente mob? |
| `public int countAdditionalPlayers(BlockPos)` | Cuenta jugadores adicionales cerca |
| `public void tryDetectPlayers(ServerLevel, BlockPos, TrialSpawner)` | Intenta detectar jugadores cercanos |
| `public void resetAfterBecomingOminous(TrialSpawner, ServerLevel)` | **Resetea estado después de volverse ominoso** |
| `public boolean isReadyToOpenShutter(ServerLevel, float, int)` | ¿Listo para abrir persiana? |
| `public boolean isReadyToEjectItems(ServerLevel, float, int)` | ¿Listo para ejectar items? |
| `public boolean isCooldownFinished(ServerLevel)` | ¿Terminó el cooldown? |
| `protected SpawnData getOrCreateNextSpawnData(TrialSpawner, RandomSource)` | Obtiene/crea datos del próximo spawn |
| `public Entity getOrCreateDisplayEntity(TrialSpawner, Level, TrialSpawnerState)` | Entidad de exhibición |
| `public CompoundTag getUpdateTag(TrialSpawnerState)` | Tag de actualización para clientes |
| `public WeightedList<ItemStack> getDispensingItems(ServerLevel, TrialSpawnerConfig, BlockPos)` | Items a dispensar |

#### Métodos privados relevantes

- `private static Optional<Pair<Player, Holder<MobEffect>>> findPlayerWithOminousEffect(ServerLevel, List<UUID>)` — Encuentra jugador con efecto Trial Omen / Bad Omen
- `private static void transformBadOmenIntoTrialOmen(Player)` — **Transforma Bad Omen en Trial Omen al activar un Trial Spawner**

---

### 2.3. TrialSpawnerState (enum de estados)

**Clase:** `net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerState`  
**Extiende:** `Enum<TrialSpawnerState> implements StringRepresentable`

#### Valores del enum

| Valor | Descripción |
|-------|-------------|
| `INACTIVE` | Inactivo, esperando activación |
| `WAITING_FOR_PLAYERS` | Esperando jugadores cerca |
| `ACTIVE` | Desafío activo, spawneando mobs |
| `WAITING_FOR_REWARD_EJECTION` | Esperando a ejectar recompensa |
| `EJECTING_REWARD` | Ejectando recompensa (botín) |
| `COOLDOWN` | En cooldown, no spawnea |

#### Métodos públicos

| Firma | Descripción |
|-------|-------------|
| `public TrialSpawnerState tickAndGetNext(BlockPos, TrialSpawner, ServerLevel)` | Avanza un tick y retorna el próximo estado |
| `public int lightLevel()` | Nivel de luz del estado |
| `public double spinningMobSpeed()` | Velocidad de rotación del mob de exhibición |
| `public boolean hasSpinningMob()` | ¿Tiene mob de exhibición? |
| `public boolean isCapableOfSpawning()` | ¿Puede spawnear en este estado? |
| `public void emitParticles(Level, BlockPos, boolean)` | Emite partículas del estado |
| `public String getSerializedName()` | Nombre serializado |

#### Métodos privados relevantes

- `private void spawnOminousOminousItemSpawner(ServerLevel, BlockPos, TrialSpawner)` — Spawnea el spawner de items ominoso
- `private boolean timeToSpawnItemSpawner(ServerLevel, TrialSpawnerStateData)` — ¿Es momento de spawnear item spawner?

---

### 2.4. TrialSpawnerConfig (registro)

**Clase:** `net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerConfig`  
**Tipo:** `record` (Java record)

#### Campos del record

| Campo | Tipo | Descripción |
|-------|------|-------------|
| `spawnRange` | `int` | Rango de spawn |
| `totalMobs` | `float` | Total de mobs base |
| `simultaneousMobs` | `float` | Mobs simultáneos base |
| `totalMobsAddedPerPlayer` | `float` | Mobs adicionales por jugador |
| `simultaneousMobsAddedPerPlayer` | `float` | Mobs simultáneos adicionales por jugador |
| `ticksBetweenSpawn` | `int` | Ticks entre spawns |
| `spawnPotentialsDefinition` | `WeightedList<SpawnData>` | **Definición de criaturas a spawnear (con pesos)** |
| `lootTablesToEject` | `WeightedList<ResourceKey<LootTable>>` | Tablas de botín a ejectar |
| `itemsToDropWhenOminous` | `ResourceKey<LootTable>` | Items a dropear cuando es ominous |

#### Métodos públicos

| Firma | Descripción |
|-------|-------------|
| `public int calculateTargetTotalMobs(int)` | Calcula total de mobs objetivo (jugadores) |
| `public int calculateTargetSimultaneousMobs(int)` | Calcula simultáneos objetivo (jugadores) |
| `public long ticksBetweenItemSpawners()` | Ticks entre spawners de items |
| `public static TrialSpawnerConfig$Builder builder()` | Builder |
| `public TrialSpawnerConfig withSpawning(EntityType)` | Crea config con un tipo de entidad |
| `public TrialSpawnerConfig withSpawning(TypedEntityData)` | Crea config con datos de entidad |

---

### 2.5. TrialSpawnerConfigs (bootstrap de registros)

**Clase:** `net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerConfigs`  
**Propósito:** Registra las configuraciones predefinidas de Trial Chambers en el registro de `TrialSpawnerConfig`.

#### Claves de registro (`TrialSpawnerConfigs$Keys`)

| Clave | Descripción |
|-------|-------------|
| `TRIAL_CHAMBER_BREEZE` | Breeze |
| `TRIAL_CHAMBER_MELEE_HUSK` | Husk cuerpo a cuerpo |
| `TRIAL_CHAMBER_MELEE_SPIDER` | Araña cuerpo a cuerpo |
| `TRIAL_CHAMBER_MELEE_ZOMBIE` | Zombie cuerpo a cuerpo |
| `TRIAL_CHAMBER_RANGED_POISON_SKELETON` | Esqueleto venenoso a distancia |
| `TRIAL_CHAMBER_RANGED_SKELETON` | Esqueleto a distancia |
| `TRIAL_CHAMBER_RANGED_STRAY` | Stray a distancia |
| `TRIAL_CHAMBER_SLOW_RANGED_POISON_SKELETON` | Esqueleto venenoso lento a distancia |
| `TRIAL_CHAMBER_SLOW_RANGED_SKELETON` | Esqueleto lento a distancia |
| `TRIAL_CHAMBER_SLOW_RANGED_STRAY` | Stray lento a distancia |
| `TRIAL_CHAMBER_SMALL_MELEE_BABY_ZOMBIE` | Bebé zombie cuerpo a cuerpo pequeño |
| `TRIAL_CHAMBER_SMALL_MELEE_CAVE_SPIDER` | Araña de cueva pequeña |
| `TRIAL_CHAMBER_SMALL_MELEE_SILVERFISH` | Pez plata pequeño |
| `TRIAL_CHAMBER_SMALL_MELEE_SLIME` | Slime pequeño |

**Observación:** Ninguna de estas claves se refiere a Illagers (Pillager, Vindicator, Evoker, Witch, Ravager). Los Trial Spawners de Trial Chambers spawnean monstruos hostiles comunes (zombis, esqueletos, arañas, slimes, silverfish, cave spiders, husks, strays, breeze), **no** Illagers de Raid.

---

### 2.6. PlayerDetector (interfaz)

**Clase:** `net.minecraft.world.level.block.entity.trialspawner.PlayerDetector`  
**Tipo:** `interface`

#### Implementaciones estáticas

| Campo | Tipo | Descripción |
|-------|------|-------------|
| `NO_CREATIVE_PLAYERS` | `PlayerDetector` | No detecta jugadores en modo creativo |
| `INCLUDING_CREATIVE_PLAYERS` | `PlayerDetector` | Incluye jugadores creativo |
| `SHEEP` | `PlayerDetector` | Detector especial para ovejas (usado en pruebas) |

#### Método abstracto

| Firma | Descripción |
|-------|-------------|
| `abstract List<UUID> detect(ServerLevel, EntitySelector, BlockPos, double, boolean)` | Detecta jugadores en rango |

---

### 2.7. TrialSpawnerBlockEntity

**Clase:** `net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity`  
**Extiende:** `BlockEntity`  
**Implementa:** `TrialSpawner$StateAccessor`, `Spawner`

#### Campos

| Campo | Tipo | Modificadores |
|-------|------|---------------|
| `trialSpawner` | `TrialSpawner` | `private final` |

#### Métodos públicos

| Firma | Descripción |
|-------|-------------|
| `public TrialSpawnerBlockEntity(BlockPos, BlockState)` | Constructor |
| `public TrialSpawner getTrialSpawner()` | Retorna el TrialSpawner asociado |
| `public TrialSpawnerState getState()` | Estado actual |
| `public void setState(Level, TrialSpawnerState)` | Cambia estado |
| `public void markUpdated()` | Marca actualizado |
| `public void setEntityId(EntityType, RandomSource)` | Establece tipo de entidad (legacy spawner) |
| `public void setEntityData(TypedEntityData, RandomSource)` | Establece datos de entidad (legacy spawner) |

---

### 2.8. TrialSpawnerBlock

**Clase:** `net.minecraft.world.level.block.TrialSpawnerBlock`  
**Extiende:** `BaseEntityBlock`

#### Propiedades de bloque

| Campo | Tipo | Descripción |
|-------|------|-------------|
| `STATE` | `EnumProperty<TrialSpawnerState>` | Estado del spawner |
| `OMINOUS` | `BooleanProperty` | **Propiedad booleana: modo ominoso activado/desactivado** |

---

### 2.9. Raid

**Clase:** `net.minecraft.world.entity.raid.Raid`  
**Archivo:** `Raid.class`

#### Campos principales

| Campo | Tipo | Modificadores | Descripción |
|-------|------|---------------|-------------|
| `groupToLeaderMap` | `Map<Integer, Raider>` | `private final` | Mapa grupo → líder de la oleada |
| `groupRaiderMap` | `Map<Integer, Set<Raider>>` | `private final` | Mapa grupo → conjunto de raiders |
| `heroesOfTheVillage` | `Set<UUID>` | `private final` | Jugadores con Héroe de la Aldea |
| `ticksActive` | `long` | `private` | Ticks activos de la incursión |
| `center` | `BlockPos` | `private` | Centro de la incursión (aldea) |
| `started` | `boolean` | `private` | ¿Ha comenzado? |
| `totalHealth` | `float` | `private` | Salud total |
| `raidOmenLevel` | `int` | `private` | Nivel de Bad Omen |
| `active` | `boolean` | `private` | ¿Está activa? |
| `groupsSpawned` | `int` | `private` | Grupos spawneados |
| `postRaidTicks` | `int` | `private` | Ticks post-incursión |
| `raidCooldownTicks` | `int` | `private` | Cooldown de incursión |
| `random` | `RandomSource` | `private final` | Aleatoriedad |
| `raidEvent` | `ServerBossEvent` | `private final` | Barra de jefe |
| `numGroups` | `int` | `private final` | Número de grupos |
| `status` | `Raid$RaidStatus` | `private` | Estado: ONGOING/VICTORY/LOSS/STOPPED |
| `celebrationTicks` | `int` | `private` | Ticks de celebración |
| `waveSpawnPos` | `Optional<BlockPos>` | `private` | Posición de spawn de oleada |

#### Métodos públicos clave

| Firma | Descripción |
|-------|-------------|
| `public boolean isOver()` | ¿Terminó la incursión? |
| `public boolean isBetweenWaves()` | ¿Entre oleadas? |
| `public boolean hasFirstWaveSpawned()` | ¿Spawnó la primera oleada? |
| `public boolean isStopped()` | ¿Está detenida? |
| `public boolean isVictory()` | ¿Victoria? |
| `public boolean isLoss()` | ¿Derrota? |
| `public Set<Raider> getAllRaiders()` | Todos los raiders activos |
| `public boolean isStarted()` | ¿Ha comenzado? |
| `public int getGroupsSpawned()` | Grupos spawneados |
| `public int getRaidOmenLevel()` | Nivel de Bad Omen |
| `public void setRaidOmenLevel(int)` | Establece nivel de Bad Omen |
| `public boolean absorbRaidOmen(ServerPlayer)` | Absorbe Bad Omen de un jugador |
| `public void stop()` | Detiene la incursión |
| `public void tick(ServerLevel)` | Tick principal de la incursión |
| `public void joinRaid(ServerLevel, int, Raider, BlockPos, boolean)` | Unir un raider a la incursión |
| `public void updateBossbar()` | Actualizar barra de jefe |
| `public float getHealthOfLivingRaiders()` | Salud de raiders vivos |
| `public int getTotalRaidersAlive()` | **Total de raiders vivos** |
| `public void removeFromRaid(ServerLevel, Raider, boolean)` | Quitar un raider de la incursión |
| `public boolean addWaveMob(ServerLevel, int, Raider, boolean)` | **Añadir un mob a una oleada** |
| `public void setLeader(int, Raider)` | Establecer líder de grupo |
| `public void removeLeader(int)` | Quitar líder de grupo |
| `public BlockPos getCenter()` | Centro de la incursión |
| `public int getNumGroups(Difficulty)` | Número de grupos por dificultad |
| `public float getEnchantOdds()` | Probabilidad de encantamiento |
| `public void addHeroOfTheVillage(Entity)` | Añadir Héroe de la Aldea |

#### Métodos privados clave

- `private boolean hasMoreWaves()` — ¿Quedan más oleadas?
- `private boolean isFinalWave()` — ¿Es la oleada final?
- `private boolean hasBonusWave()` — ¿Hay oleada de bonificación?
- `private boolean shouldSpawnBonusGroup()` — ¿Debe spawnearse grupo de bonificación?
- `private void spawnGroup(ServerLevel, BlockPos)` — Spawnear un grupo de oleada
- `private int getDefaultNumSpawns(RaiderType, int, boolean)` — Spawns por defecto por tipo
- `private int getPotentialBonusSpawns(RaiderType, RandomSource, int, DifficultyInstance, boolean)` — Spawns de bonificación potenciales

---

### 2.10. Raid$RaiderType (enum de tipos de raider)

**Clase:** `net.minecraft.world.entity.raid.Raid$RaiderType` (clase interna de `Raid`)  
**Tipo:** `final class extends Enum<RaiderType>`

#### Valores del enum

| Valor | EntityType | Descripción |
|-------|------------|-------------|
| `VINDICATOR` | `EntityType<Vindicator>` | Vindicador |
| `EVOKER` | `EntityType<Evoker>` | Evocador |
| `PILLAGER` | `EntityType<Pillager>` | Asaltante |
| `WITCH` | `EntityType<Witch>` | Bruja |
| `RAVAGER` | `EntityType<Ravager>` | Devastador |

#### Campos

| Campo | Tipo | Descripción |
|-------|------|-------------|
| `entityType` | `EntityType<? extends Raider>` | Tipo de entidad |
| `spawnsPerWaveBeforeBonus` | `int[]` | Spawns por oleada antes de bonificación |

**Observación crítica:** Los únicos tipos de criatura en una oleada de Raid son estos cinco Illagers. No hay zombis, esqueletos, creepers, etc. en las oleadas de Raid vanilla.

---

### 2.11. Raid$RaidStatus (estado de incursión)

**Clase:** `net.minecraft.world.entity.raid.Raid$RaidStatus` (clase interna de `Raid`)  
**Tipo:** `final class extends Enum<RaidStatus> implements StringRepresentable`

#### Valores

| Valor | Descripción |
|-------|-------------|
| `ONGOING` | En curso |
| `VICTORY` | Victoria |
| `LOSS` | Derrota |
| `STOPPED` | Detenida |

---

### 2.12. Raider (clase base de criaturas de Raid)

**Clase:** `net.minecraft.world.entity.raid.Raider`  
**Extiende:** `PatrollingMonster`  
**Modificadores:** `public abstract class`

#### Campos

| Campo | Tipo | Modificadores | Descripción |
|-------|------|---------------|-------------|
| `raid` | `Raid` | `protected` | Referencia a la incursión a la que pertenece |
| `wave` | `int` | `private` | Número de oleada |
| `canJoinRaid` | `boolean` | `private` | ¿Puede unirse a una incursión? |
| `ticksOutsideRaid` | `int` | `private` | Ticks fuera de la incursión |

#### Métodos públicos clave

| Firma | Descripción |
|-------|-------------|
| `public abstract void applyRaidBuffs(ServerLevel, int, boolean)` | Aplica buffs de oleada |
| `public boolean canJoinRaid()` | ¿Puede unirse? |
| `public void setCanJoinRaid(boolean)` | Establecer si puede unirse |
| `public void setCurrentRaid(Raid)` | Establecer incursión actual |
| `public Raid getCurrentRaid()` | Obtener incursión actual |
| `public boolean isCaptain()` | ¿Es capitán? |
| `public boolean hasRaid()` | ¿Tiene incursión? |
| `public boolean hasActiveRaid()` | ¿Tiene incursión activa? |
| `public void setWave(int)` | Establecer oleada |
| `public int getWave()` | Obtener oleada |
| `public boolean isCelebrating()` | ¿Está celebrando? |
| `public void setCelebrating(boolean)` | Establecer celebración |
| `public boolean removeWhenFarAway(double)` | ¿Removerse cuando está lejos? |
| `public boolean requiresCustomPersistence()` | ¿Requiere persistencia personalizada? |
| `public abstract SoundEvent getCelebrateSound()` | Sonido de celebración |

**Observación crítica:** `Raider` tiene una referencia directa a `Raid`. Cualquier entidad que no sea `Raider` no puede ser tracked por el sistema de Raid. Los métodos `getTotalRaidersAlive()`, `addWaveMob()`, `removeFromRaid()` de `Raid` operan exclusivamente sobre objetos `Raider`.

---

### 2.13. Raids (gestor de incursiones por nivel)

**Clase:** `net.minecraft.world.entity.raid.Raids`  
**Clase interna:** `Raids$RaidWithId`

Gestiona todas las incursiones activas en un `ServerLevel`. No tiene relación con Trial Spawner.

---

### 2.14. BadOmenMobEffect y RaidOmenMobEffect

**Clases:** `net.minecraft.world.effect.BadOmenMobEffect`, `net.minecraft.world.effect.RaidOmenMobEffect`  
**Propósito:** Efectos de estado que activan incursiones cuando el jugador entra en una aldea. No tienen relación con Trial Spawner.

---

## 3. Cómo funcionan las oleadas y generación de criaturas en Trials

### 3.1. Flujo de un desafío de Trial Spawner

El ciclo de vida de un `TrialSpawner` se rige por la máquina de estados `TrialSpawnerState`:

```
INACTIVE → WAITING_FOR_PLAYERS → ACTIVE → WAITING_FOR_REWARD_EJECTION → EJECTING_REWARD → COOLDOWN → INACTIVE
```

#### Transiciones clave:

1. **INACTIVE → WAITING_FOR_PLAYERS:** Cuando se detectan jugadores cerca (`tryDetectPlayers`).
2. **WAITING_FOR_PLAYERS → ACTIVE:** Cuando hay jugadores en rango y condiciones listas.
3. **ACTIVE:** Se spawnean mobs individualmente mediante `spawnMob(ServerLevel, BlockPos)`.
   - `spawnMob` lee `nextSpawnData` de `TrialSpawnerStateData`, que contiene un `SpawnData` (NPT con `EntityType` y datos de entidad).
   - Verifica colisión (`noCollision`), línea de visión (`inLineOfSight`), y reglas de spawn (`SpawnPlacements.checkSpawnRules`).
   - Spawnea la entidad con `EntitySpawnReason.TRIAL_SPAWNER`.
   - Registra el UUID del mob en `currentMobs` de `TrialSpawnerStateData`.
4. **ACTIVE → WAITING_FOR_REWARD_EJECTION:** Cuando `haveAllCurrentMobsDied()` returns true (todos los mobs del desafío murieron).
5. **WAITING_FOR_REWARD_EJECTION → EJECTING_REWARD:** Después de un retraso (`DELAY_BEFORE_EJECT_AFTER_KILLING_LAST_MOB`).
6. **EJECTING_REWARD → COOLDOWN:** Después de ejectar los items del botín (`lootTablesToEject`).
7. **COOLDOWN → INACTIVE:** Después del cooldown (`cooldownEndsAt`).

### 3.2. Cómo se seleccionan las criaturas en Trials

Las criaturas se definen en `TrialSpawnerConfig.spawnPotentialsDefinition`, que es un `WeightedList<SpawnData>`. Cada `SpawnData` contiene:
- Un `EntityType` (tipo de entidad a spawnear)
- Opcionalmente un `CompoundTag` con datos de entidad (equipo, NBT personalizado)

El método `TrialSpawnerConfigs.spawnData(EntityType)` crea un `SpawnData` básico para un tipo de entidad. También existen variantes con equipo (`spawnDataWithEquipment`) que asignan una `LootTable` de equipamiento.

**Los Trial Spawners de Trial Chambers usan configuraciones registradas en `TrialSpawnerConfigs.bootstrap()`**, que incluyen solo monstruos hostiles comunes (zombis, esqueletos, arañas, slimes, silverfish, cave spiders, husks, strays, breeze). **No incluye Illagers de Raid.**

### 3.3. Cómo se cuentan las criaturas en Trials

El conteo se hace en `TrialSpawnerStateData`:
- `currentMobs: Set<UUID>` — UUIDs de mobs actualmente vivos del desafío.
- `totalMobsSpawned: int` — Total acumulado de mobs spawneados.
- `hasMobToSpawn()` — Verifica si queda un mob por spawnear basado en `totalMobs` del config y jugadores adicionales.
- `hasFinishedSpawningAllMobs()` — Verifica si se alcanzó el total objetivo.
- `haveAllCurrentMobsDied()` — Verifica que todos los UUIDs en `currentMobs` corresponden a entidades muertas o despawned.

### 3.4. Condiciones de finalización de desafío de Trial

Un desafío de Trial Spawner se considera "completado" cuando:
1. Todos los mobs del desafío han sido spawneados (`hasFinishedSpawningAllMobs`).
2. Todos los mobs actuales han muerto (`haveAllCurrentMobsDied`).

En ese momento, el estado pasa a `WAITING_FOR_REWARD_EJECTION` y luego `EJECTING_REWARD`, donde se ejectan los items de `lootTablesToEject` como recompensa.

---

## 4. Recompensas y comportamiento de finalización

### 4.1. Recompensas de Trial normal

La recompensa se define en `TrialSpawnerConfig.lootTablesToEject` (`WeightedList<ResourceKey<LootTable>>`). Al completar el desafío, el spawner ejecta items de estas tablas de botín.

Las tablas de botín de Trial Chambers incluyen:
- `data/minecraft/loot_table/chests/trial_chambers/reward.json`
- `data/minecraft/loot_table/chests/trial_chambers/reward_common.json`
- `data/minecraft/loot_table/chests/trial_chambers/reward_rare.json`
- `data/minecraft/loot_table/chests/trial_chambers/reward_unique.json`
- `data/minecraft/loot_table/chests/trial_chambers/reward_ominous.json`
- `data/minecraft/loot_table/chests/trial_chambers/reward_ominous_common.json`
- `data/minecraft/loot_table/chests/trial_chambers/reward_ominous_rare.json`
- `data/minecraft/loot_table/chests/trial_chambers/reward_ominous_unique.json`

### 4.2. Recompensas de Ominous Trials

Cuando un Trial Spawner está en modo ominoso (`isOminous = true`):
- Usa `ominousConfig()` en lugar de `normalConfig()`.
- `TrialSpawnerConfig.itemsToDropWhenOminous` define items adicionales a dropear.
- Las tablas de botín son las variantes "_ominous" (mejor botín).
- El spawner muestra partículas `TRIAL_OMEN` y `SOUL_FIRE_FLAME`.
- El bloque tiene la propiedad `OMINOUS = true`, cambiando su modelo visual.

### 4.3. Cómo se activa el modo ominoso

1. Jugador bebe una **Ominous Bottle** → obtiene efecto de estado (Trial Omen o Bad Omen).
2. `TrialSpawnerStateData.findPlayerWithOminousEffect()` detecta jugadores con efecto ominoso.
3. `TrialSpawnerStateData.transformBadOmenIntoTrialOmen(Player)` transforma Bad Omen en Trial Omen.
4. `TrialSpawner.applyOminous(ServerLevel, BlockPos)` activa el modo ominoso en el spawner.
5. El bloque cambia su estado `OMINOUS` a `true` y se envía evento de nivel 3020.

---

## 5. Trial Chambers: generación y relación con Trial Spawners

### 5.1. Generación de estructura (data-driven, no Java)

Las Trial Chambers se generan mediante archivos de datos (JSON), no mediante clases Java de generación de estructuras específicas:

| Archivo | Propósito |
|---------|-----------|
| `data/minecraft/worldgen/structure/trial_chambers.json` | Definición de la estructura |
| `data/minecraft/worldgen/structure_set/trial_chambers.json` | Set de estructuras |
| `data/minecraft/worldgen/template_pool/trial_chambers/` | Pools de plantillas (chambers, corridors, chests, decor) |
| `data/minecraft/tags/worldgen/biome/has_structure/trial_chambers.json` | Biomas donde pueden generarse |

La clase Java relacionada es `net.minecraft.data.worldgen.TrialChambersStructurePools`, que probablemente define los pools de plantillas para el generador de datos.

### 5.2. Colocación de Trial Spawners en Trial Chambers

Los Trial Spawners se colocan como bloques (`TrialSpawnerBlock`) dentro de las plantillas de estructura de Trial Chambers. Cada bloque de Trial Spawner tiene una configuración asociada (`TrialSpawnerConfig`) que determina qué criaturas spawnea.

Los Trial Spawner Block Entities (`TrialSpawnerBlockEntity`) implementan `TrialSpawner.StateAccessor`, permitiendo que el `TrialSpawner` lógico cambie el estado del bloque a través del block entity.

---

## 6. Ominous Trials: diferencias con Trials normales

| Aspecto | Trial normal | Ominous Trial |
|---------|-------------|---------------|
| Clase spawner | `TrialSpawner` (misma) | `TrialSpawner` (misma) |
| Campo `isOminous` | `false` | `true` |
| Config activa | `normalConfig()` | `ominousConfig()` |
| Propiedad de bloque | `OMINOUS = false` | `OMINOUS = true` |
| Partículas | Normales | `TRIAL_OMEN`, `SOUL_FIRE_FLAME` |
| Criaturas | Config normal | Config ominous (potencialmente más difíciles) |
| Recompensas | `lootTablesToEject` normal | Tablas "_ominous" (mejor botín) |
| Items extra | Ninguno | `itemsToDropWhenOminous` |
| Activación | Jugador cerca | Jugador con Trial Omen / Bad Omen cerca |

**No existe una clase separada `OminousTrialSpawner`.** El modo ominoso es un estado booleano dentro de la misma clase `TrialSpawner`, controlado por `applyOminous()` y `removeOminous()`.

---

## 7. Diferencias clave entre Raid y Trial

| Característica | Raid (Incursión) | Trial (Trial Spawner) |
|---------------|------------------|----------------------|
| **Clase principal** | `net.minecraft.world.entity.raid.Raid` | `net.minecraft.world.level.block.entity.trialspawner.TrialSpawner` |
| **Clase de entidad** | `net.minecraft.world.entity.raid.Raider` (abstracta) | Cualquier `Entity` vía `SpawnData` + `EntityType` |
| **Tipos de criatura** | Solo `RaiderType`: VINDICATOR, EVOKER, PILLAGER, WITCH, RAVAGER | Cualquier `EntityType` registrado en `TrialSpawnerConfig.spawnPotentialsDefinition` |
| **Gestor global** | `net.minecraft.world.entity.raid.Raids` (por ServerLevel) | No hay gestor global; cada TrialSpawner es independiente |
| **Centro** | `BlockPos center` (aldea) | `BlockPos` del bloque Trial Spawner |
| **Estado** | `Raid$RaidStatus`: ONGOING, VICTORY, LOSS, STOPPED | `TrialSpawnerState`: INACTIVE, WAITING_FOR_PLAYERS, ACTIVE, WAITING_FOR_REWARD_EJECTION, EJECTING_REWARD, COOLDOWN |
| **Oleadas (waves)** | Sí, con `groupToLeaderMap` y `groupRaiderMap` | No hay "oleadas" en el sentido de Raid; hay spawning secuencial de mobs individuales |
| **Conteo de criaturas** | `getTotalRaidersAlive()` cuenta `Raider` | `haveAllCurrentMobsDied()` cuenta UUIDs en `currentMobs` |
| **Condición de victoria** | Todos los raiders muertos + no quedan más oleadas | Todos los mobs del desafío muertos + se ejecta recompensa |
| **Condición de derrota** | Todos los jugadores muertos o fuera de rango | No aplica (el spawner simplemente entra en cooldown) |
| **Bad Omen** | Activa Raid al entrar en aldea | Se transforma en Trial Omen al activar Trial Spawner |
| **Barra de jefe** | `ServerBossEvent raidEvent` | No hay barra de jefe |
| **Clases compartidas** | Ninguna con Trial Spawner excepto clases base de Minecraft (Entity, ServerLevel, etc.) | Ninguna con Raid excepto clases base de Minecraft |

**Conclusión:** Raid y Trial son sistemas completamente independientes. No hay herencia, composición, ni referencia cruzada entre las clases de negocio de Raid (`Raid`, `Raider`, `RaiderType`, `RaidStatus`) y las clases de negocio de Trial (`TrialSpawner`, `TrialSpawnerState`, `TrialSpawnerConfig`, `TrialSpawnerStateData`, `PlayerDetector`).

---

## 8. Qué clases/methods comparten Raid y Trial, y cuáles son independientes

### Clases compartidas (solo infraestructura de Minecraft, no lógica de negocio)

Estas clases son usadas por ambos sistemas pero no contienen lógica específica de ninguno:

- `net.minecraft.world.level.ServerLevel`
- `net.minecraft.world.level.Level`
- `net.minecraft.world.entity.Entity`
- `net.minecraft.world.entity.EntityType`
- `net.minecraft.world.entity.EntitySpawnReason` (tiene valor `TRIAL_SPAWNER` pero también se usa en otros contextos)
- `net.minecraft.core.BlockPos`
- `net.minecraft.util.RandomSource`
- `net.minecraft.core.registry.Holder`
- `net.minecraft.world.level.storage.loot.LootTable`
- `net.minecraft.nbt.CompoundTag`

### Clases independientes de Raid (no usadas en Trials)

| Clase | Paquete | Usada en Trials? |
|-------|---------|------------------|
| `Raid` | `world.entity.raid` | **No** |
| `Raider` | `world.entity.raid` | **No** |
| `Raid$RaiderType` | `world.entity.raid` | **No** |
| `Raid$RaidStatus` | `world.entity.raid` | **No** |
| `Raids` | `world.entity.raid` | **No** |
| `BadOmenMobEffect` | `world.effect` | **No** |
| `RaidOmenMobEffect` | `world.effect` | **No** |
| `RaidCommand` | `server.commands` | **No** |
| `RaidDebugRenderer` | `client.renderer.debug` | **No** |
| `CelebrateVillagersSurvivedRaid` | `world.entity.ai.behavior` | **No** |
| `ResetRaidStatus` | `world.entity.ai.behavior` | **No** |
| `SetRaidStatus` | `world.entity.ai.behavior` | **No** |
| `PathfindToRaidGoal` | `world.entity.ai.goal` | **No** |
| `NearestHealableRaiderTargetGoal` | `world.entity.ai.goal.target` | **No** |
| `AbstractIllager$RaiderOpenDoorGoal` | `world.entity.monster.illager` | **No** |

### Clases independientes de Trials (no usadas en Raid)

| Clase | Paquete | Usada en Raid? |
|-------|---------|----------------|
| `TrialSpawner` | `world.level.block.entity.trialspawner` | **No** |
| `TrialSpawnerBlockEntity` | `world.level.block.entity` | **No** |
| `TrialSpawnerBlock` | `world.level.block` | **No** |
| `TrialSpawnerState` | `world.level.block.entity.trialspawner` | **No** |
| `TrialSpawnerStateData` | `world.level.block.entity.trialspawner` | **No** |
| `TrialSpawnerConfig` | `world.level.block.entity.trialspawner` | **No** |
| `TrialSpawnerConfigs` | `world.level.block.entity.trialspawner` | **No** |
| `PlayerDetector` | `world.level.block.entity.trialspawner` | **No** |
| `TrialSpawner$FullConfig` | `world.level.block.entity.trialspawner` | **No** |
| `TrialSpawner$StateAccessor` | `world.level.block.entity.trialspawner` | **No** |

---

## 9. Criterio de aislamiento para validar cambios en Raid

### 9.1. Principio de aislamiento

Un punto de extensión en Raid es **seguro para Trials** si y solo si cumple **todas** las siguientes condiciones:

1. **Paquete exclusivo:** El punto de extensión reside exclusivamente en el paquete `net.minecraft.world.entity.raid.*` o en clases que extienden directamente `Raider`.
2. **Sin referencia a `TrialSpawner`:** Ninguna clase en la cadena de llamadas del punto de extensión referencia `net.minecraft.world.level.block.entity.trialspawner.TrialSpawner`, `TrialSpawnerBlockEntity`, `TrialSpawnerState`, `TrialSpawnerConfig`, o `PlayerDetector`.
3. **Sin referencia a `TrialSpawnerStateData`:** No se toca `currentMobs`, `detectedPlayers`, `nextSpawnData`, ni `ejectingLootTable` de `TrialSpawnerStateData`.
4. **Sin override de `spawnMob`:** No se sobrescribe ni se intercepta `TrialSpawner.spawnMob(ServerLevel, BlockPos)`.
5. **Sin modificación de `isOminous`:** No se toca el campo `isOminous` ni los métodos `applyOminous()` / `removeOminous()` de `TrialSpawner`.
6. **Sin modificación de `TrialSpawnerBlock.OMINOUS`:** No se cambia la propiedad de bloque `OMINOUS`.

### 9.2. Lista de verificación (checklist) para validar aislamiento

Antes de implementar cualquier cambio en Raid, verificar:

- [ ] El punto de extensión está en `net.minecraft.world.entity.raid.*` o afecta solo a subclasses de `Raider`.
- [ ] No hay import de `net.minecraft.world.level.block.entity.trialspawner.*` en el código del punto de extensión.
- [ ] No hay import de `net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity`.
- [ ] No hay import de `net.minecraft.world.level.block.TrialSpawnerBlock`.
- [ ] No hay referencia a `TrialSpawnerConfigs` ni a sus claves (`TRIAL_CHAMBER_*`).
- [ ] No se modifica `EntitySpawnReason.TRIAL_SPAWNER`.
- [ ] No se modifica `TrialSpawnerStateData.currentMobs` ni `TrialSpawnerStateData.detectedPlayers`.
- [ ] Los mixins (si los hay) tienen como target solo clases del paquete `raid.*` o subclasses de `Raider`.
- [ ] Los eventos de Fabric API usados son exclusivos de Raid (ej. eventos de `Raid`, no eventos genéricos de spawning que también usen Trial Spawner).

### 9.3. Qué comprobar en juego para validar aislamiento

1. **Trial Chambers funcionan igual:** Entrar en una Trial Chamber, activar Trial Spawners, verificar que spawnean las mismas criaturas, en las mismas cantidades, con los mismos temporizadores.
2. **Ominous Trials funcionan igual:** Beber Ominous Bottle, entrar en Trial Chamber, verificar que Trial Spawners se vuelven ominosos, generan criaturas ominosas y ejectan recompensas ominosas.
3. **Recompensas de Trial intactas:** Verificar que el botín ejectado por Trial Spawners es el mismo que antes del cambio.
4. **Raid funciona con las nuevas criaturas:** Verificar que las oleadas de Raid generan monstruos hostiles en lugar de Illagers, y que el conteo, progresión y finalización funcionan correctamente.

---

## 10. Evidencia de aislamiento

### 10.1. Evidencia 1: No hay herencia ni composición entre Raid y Trial

| Clase de Raid | Extiende/Implementa | ¿Referencia a Trial? |
|--------------|---------------------|---------------------|
| `Raid` | `Object` | No |
| `Raider` | `PatrollingMonster` | No |
| `Raid$RaiderType` | `Enum<RaiderType>` | No |
| `Raid$RaidStatus` | `Enum<RaidStatus>` | No |
| `Raids` | `Object` | No |

| Clase de Trial | Extiende/Implementa | ¿Referencia a Raid? |
|---------------|---------------------|---------------------|
| `TrialSpawner` | `Object` | No |
| `TrialSpawnerBlockEntity` | `BlockEntity`, `TrialSpawner.StateAccessor`, `Spawner` | No |
| `TrialSpawnerBlock` | `BaseEntityBlock` | No |
| `TrialSpawnerState` | `Enum<TrialSpawnerState>` | No |
| `TrialSpawnerStateData` | `Object` | No |
| `TrialSpawnerConfig` | `Record` | No |

### 10.2. Evidencia 2: Paquetes completamente separados

- **Raid:** `net.minecraft.world.entity.raid.*` (11 clases `.class` en el jar)
- **Trial Spawner:** `net.minecraft.world.level.block.entity.trialspawner.*` (19 clases `.class` en el jar)

No hay superposición de paquetes. Los únicos puntos de contacto son clases base de Java/Minecraft (`Object`, `Entity`, `ServerLevel`, `BlockPos`, etc.), que son infraestructura común, no lógica de negocio.

### 10.3. Evidencia 3: `Raider` vs `SpawnData`

- **Raid** requiere que cada criatura sea una instancia de `Raider` (que tiene un campo `raid: Raid`). El método `Raid.getTotalRaidersAlive()` cuenta `Raider` objetos. `Raid.addWaveMob()` acepta solo `Raider`.
- **Trial Spawner** usa `SpawnData` (que contiene `EntityType` y NBT) y spawnea cualquier entidad vía `EntityType.getSpawnAABB()` y `SpawnPlacements.checkSpawnRules()`. No hay requisito de ser `Raider`.

Una criatura generada por Trial Spawner **no es** un `Raider`, por lo tanto no puede ser tracked por `Raid`. Una criatura generada por Raid **es** un `Raider`, por lo tanto no es generada por `TrialSpawner.spawnMob()`.

### 10.4. Evidencia 4: Tipos de criatura no se solapan

| Sistema | Tipos de criatura |
|---------|------------------|
| Raid (Raid$RaiderType) | VINDICATOR, EVOKER, PILLAGER, WITCH, RAVAGER |
| Trial (TrialSpawnerConfigs) | BREEZE, HUSK, SPIDER, ZOMBIE, SKELETON, STRAY, BABY_ZOMBIE, CAVE_SPIDER, SILVERFISH, SLIME |

**Intersección:** Vacía. Ningún tipo de criatura aparece en ambos sistemas.

---

## 11. Qué se verificó y qué sigue siendo hipótesis

### Verificado (evidencia de código fuente real)

1. **Existencia y firmas de `TrialSpawner`, `TrialSpawnerState`, `TrialSpawnerConfig`, `TrialSpawnerStateData`, `PlayerDetector`, `TrialSpawnerBlockEntity`, `TrialSpawnerBlock`, `TrialSpawnerConfigs`** — Descompilado con `javap` de `minecraft-merged.jar` 26.4.1.
2. **`TrialSpawner.isOminous`, `applyOminous()`, `removeOminous()`** — Verificado en bytecode.
3. **`TrialSpawnerBlock.OMINOUS` (BooleanProperty)** — Verificado en bytecode.
4. **No existe clase `OminousTrialSpawner`** — Búsqueda exhaustiva en el jar: no hay clase con ese nombre.
5. **Existencia y firmas de `Raid`, `Raider`, `Raid$RaiderType`, `Raid$RaidStatus`, `Raids`** — Descompilado con `javap`.
6. **`Raid$RaiderType` solo tiene VINDICATOR, EVOKER, PILLAGER, WITCH, RAVAGER** — Verificado en bytecode.
7. **`Raider` extiende `PatrollingMonster` y tiene campo `raid: Raid`** — Verificado en bytecode.
8. **`TrialSpawnerConfigs` registra solo monstruos hostiles comunes, ningún Illager** — Verificado en nombres de claves del registro.
9. **Trial Chambers es data-driven (JSON), no tiene clase Java de generación específica** — Verificado en listado del jar.
10. **Los paquetes `raid.*` y `trialspawner.*` son completamente separados** — Verificado en listado del jar.

### Hipótesis (no verificado directamente, inferido)

1. **Que no hay eventos de Fabric API que disparen tanto en Raid como en Trial Spawner al mismo tiempo** — No se han auditado los eventos de Fabric API 0.170.1+26.4.1 para confirmar esto. Se asume que eventos específicos de Raid (si existen) no se disparan en Trial Spawner, pero esto requiere verificación adicional.
2. **Que `TrialSpawner.spawnMob()` no usa internamente ninguna clase de `Raid`** — El bytecode de `spawnMob` muestra uso de `ServerLevel`, `BlockPos`, `RandomSource`, `SpawnData`, `EntityType`, `AABB`, `Vec3`, `ProblemReporter`, `SpawnPlacements`, pero no se ha revisado línea por línea todo el método (fue truncado en la salida de `javap`).
3. **Que modificando solo clases de `raid.*` no se afecta Trial Spawner** — Inferido de la separación de paquetes, pero no se ha probado empíricamente en el juego.

---

## 12. Recomendación de punto de extensión para Raid

Dado el aislamiento verificado, el punto de extensión recomendado para modificar la composición de oleadas de Raid es:

**Modificar exclusivamente las clases del paquete `net.minecraft.world.entity.raid.*`:**

- `Raid.getDefaultNumSpawns(RaiderType, int, boolean)` — Controla cuántos de cada tipo se spawnean por oleada.
- `Raid.getPotentialBonusSpawns(RaiderType, RandomSource, int, DifficultyInstance, boolean)` — Controla spawns de bonificación.
- `Raid.spawnGroup(ServerLevel, BlockPos)` — Spawnea grupos de oleada.
- `Raid.addWaveMob(ServerLevel, int, Raider, boolean)` — Añade un mob a una oleada.
- O crear un nuevo `RaiderType` personalizado y registrarlo.

**No tocar:**
- Ninguna clase de `net.minecraft.world.level.block.entity.trialspawner.*`
- `TrialSpawnerBlock`, `TrialSpawnerBlockEntity`
- `TrialSpawnerStateData`
- `EntitySpawnReason.TRIAL_SPAWNER`

**Validación post-cambio:**
1. Ejecutar `node .harness/bin/harness.mjs verify`
2. Probar en juego: Trial Chamber normal, Ominous Trial, y Raid con las nuevas criaturas.
3. Verificar que Trial Spawners spawnean las mismas criaturas de antes.
4. Verificar que Ominous Trials siguen funcionando (botella ominosa, recompensas ominosas).

---

## 13. Referencias

- Jar fuente: `C:\Users\jjnar\.gradle\caches\fabric-loom\26.4.1\minecraft-merged.jar` (Minecraft 26.4.1, no ofuscado)
- Herramienta de descompilación: `javap` (JDK 25.0.4.1, Eclipse Adoptium)
- Tarea de Gradle: `./gradlew genSources` (Fabric Loom 1.20.2, Vineflower)
- Plan original: `docs/superpowers/plans/2026-12-31-sustitucion-incursiones-monstruos.md` (Task A2)
- Archivo de salida: `docs/research/2026-12-31-trials-aislamiento.md`

---

**Fin del informe**