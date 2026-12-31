# Plan de correcciones v2

## Nuevos requisitos del usuario

### 1. Monstruos atacan a unidades aliadas (illagers, etc.)
**Causa raíz:** Los monstruos vanilla (Zombie, Skeleton, Creeper, Spider, Slime) solo tienen NearestAttackableTargetGoal para Player (y Villager en el caso de Zombie). No hay goal que los haga atacar AlliedUnits.

**Fix:** Nuevo `AlliedUnitTargetGoal` + `MonsterMixin` que lo añade a `Monster.registerGoals()` para que todos los monstruos hostiles ataquen a AlliedUnits (Pillager, Vindicator, Evoker, Witch, Ravager, SnowGolem, Vex).

### 2. Zombie convierte a víctima en Zombie Villager con equipamiento
**Causa raíz:** No hay handler de muerte que convierta víctimas de zombies en zombie villager.

**Fix:** Nuevo `ZombieConversionHandler` registrado en `ServerLivingEntityEvents.AFTER_DEATH`. Cuando un Zombie (no aliado) mata a un Villager o AlliedUnit, spawnea un ZombieVillager en la misma posición con equipamiento según el tipo (Pillager→Crossbow, Vindicator→IronAxe).

### 3. Defense event: auto-respawn agresivo + refill manual + re-horde cuando mueren todos
**Causa raíz:** `tryActivate` deniega si ya hay evento activo. `tickEvent` termina evento cuando `defenders.isEmpty()` y tope alcanzado. No hay lógica de "pocos defensores + muchos enemigos → generar más".

**Fix:**
- `tryActivate`: si ya hay evento activo en el asentamiento, en lugar de denegar, añade defensores (refill hasta 10).
- `tickEvent`: cuando `livingDefenders < threats.size()` y `totalSpawned < 10`, spawnea más defensores (escala automática).
- Cuando `defenders.isEmpty()` pero hay amenazas y `totalSpawned < 10`: no terminar, seguir intentando spawnear.
- Snow Golem en biomas fríos ya implementado (etapa 3).

### 4. Bossbar muestra cuántos quedan
Ya implementado, pero seguirá funcionando con los nuevos respawns.

## Archivos

Nuevos:
- `src/main/java/com/datapackmobs/goal/AlliedUnitTargetGoal.java`
- `src/main/java/com/datapackmobs/hostility/ZombieConversionHandler.java`
- `src/main/java/com/datapackmobs/mixin/monster/MonsterMixin.java`

Modificados:
- `src/main/java/com/datapackmobs/defense/DefenseEventManager.java` (refill manual + auto-respawn agresivo)
- `src/main/java/com/datapackmobs/DatapackMobsMod.java` (registrar ZombieConversionHandler)
- `src/main/resources/mixins.datapack_mobs.json` (registrar MonsterMixin)
