# Investigación: criaturas hostiles, jockeys y monturas — Minecraft 26.4.1 (Fabric)

**Proyecto:** `Datapack_mobs` (`C:\Users\jjnar\Projects\Datapack_mobs`)
**Entregable de:** Plan de implementación — Fase A, Tarea A3 "Catálogo de criaturas y jockeys (monturas)"
**Archivo:** `docs/research/2026-12-31-criaturas-jockeys.md`
**Versión objetivo:** Minecraft Java Edition 26.4.1 + Fabric Loader 0.20.1 + Fabric API 0.170.1+26.4.1 + Java 25
**Autor:** investigación de código (subagente)
**Fecha:** 2026-12-31

---

## 1. Limitación crítica: no se pudo obtener el código fuente de 26.4.1

Antes de cualquier contenido, es obligado declarar lo siguiente con total claridad:

| Comprobación | Resultado |
|--------------|-----------|
| `com.mojang:minecraft:26.4.1` en `https://maven.fabricmc.net/` | **404 Not Found** en todas las rutas candidatas (`minecraft-26.4.1.jar`, `-client.jar`, `-sources.jar`, `-source.jar`). |
| Caché local de Gradle (`~/.gradle/caches/modules-2/files-2.1/com.mojang`) | Solo contiene librerías transitivas (authlib, brigadier, datafixerupper, jtracy, logging, patchy, text2speech). **No hay artefacto `minecraft`.** |
| Resolución vía Gradle / Fabric Loom | En ejecución en segundo plano; dado que el artefacto no está publicado, no se espera que aporte fuentes de 26.4.1. |

**Consecuencia directa:** NINGÚN nombre de clase, `EntityType`, variante, método, tasa de aparición, bioma de spawn o probabilidad que figura a continuación ha sido verificado contra el código fuente real de Minecraft 26.4.1. Todo el catálogo se basa en **conocimiento general de mecánicas vanilla estables** (que se han mantenido coherentes a lo largo de múltiples versiones de Java Edition) y debe entenderse como **hipótesis pendiente de verificación** hasta que se disponga de la fuente de 26.4.1.

De acuerdo con las instrucciones del proyecto, no se inventan nombres de entidades ni combinaciones. Cada afirmación lleva una etiqueta de estado:

- `[VANILLA ESTABLE]` — mecánica que existe en vanilla Minecraft de forma estable y prolongada (no verificada contra 26.4.1).
- `[HIPÓTESIS]` — infomación que no se ha podido confirmar contra 26.4.1.
- `[CUSTOM]` — combinación que NO existe de forma natural en vanilla y requeriría implementación propia.
- `[NO EXISTE EN VANILLA]` — entidad/combinación inexistente en vanilla (según conocimiento general).

---

## 2. Contexto del objetivo (Tarea A3)

Sustituir las criaturas de las oleadas de Raid por monstruos hostiles, con **jockeys y monturas regionales**:

- Pollo jockey (todos los biomas)
- Oveja jockey (todos los biomas, menor probabilidad)
- Caballo zombi y caballo esqueleto con jinete
- Camello zombi con jinete (desiertos)
- Strider con jinete solo cerca de lava

El plan de implementación (Fase A) exige que esta investigación **distinga mecánicas naturales de vanilla de combinaciones que requieran implementación propia**, y que verifique cada una de esas cinco combinaciones contra el código. Como no se dispuso del código de 26.4.1, los veredictos a continuación se emiten sobre la base de conocimiento general de vanilla, etiquetados como `[HIPÓTESIS]`.

---

## 3. Catálogo de entidades hostiles disponibles (conocimiento general de vanilla)

A continuación se listan las entidades hostiles mencionadas en el objetivo. Los `EntityType`, variantes, biomas y condiciones de aparición se citan como **conocimiento general de vanilla estable** y están marcados `[HIPÓTESIS]` para 26.4.1.

### 3.1 Zombie y variantes

| Entidad | EntityType (convención vanilla) | Variantes notables | Biomas de aparición natural (general) | Condiciones de aparición |
|---------|---------------------------------|--------------------|--------------------------------------|--------------------------|
| Zombie | `zombie` | — | Casi todos los biomas del Overworld (superficie) | Oscuridad (luz <= 7 en versiones históricas; en 26.4.1 depende del sistema de spawn actual), superficie sólida |
| Husk | `husk` | — | Desiertos | Misma condición de luz; solo en desiertos |
| Zombie Villager | `zombie_villager` | Profesiones de aldeano | Misma que Zombie | Aparece naturalmente con baja probabilidad, o por conversión de aldeano ucciso por zombie |
| Zombified Piglin | `zombified_piglin` | — | Nether (Yermo Carmesí, Yerno Distorsionado, etc.) | Nether, grupo |

**Notas:** Zombie, Husk y Zombie Villager son no-muertos (quedan bajo luz solar directa si no tienen casco / no están en agua). Husk no se quema al sol y causa Hambre. Zombie puede convertir a un aldeano ucciso en Zombie Villager (dificultad >= 2).

### 3.2 Skeleton y variantes

| Entidad | EntityType (convención vanilla) | Variantes notables | Biomas de aparición natural | Condiciones de aparición |
|---------|---------------------------------|--------------------|----------------------------|--------------------------|
| Skeleton | `skeleton` | — | Overworld (superficie, oscuridad) | Luz baja, superficie sólida |
| Stray | `stray` | — | Biomas nevados (Taiga nevada, etc.) | Sobrevive al sol; lanza flecha de lentitud |
| Wither Skeleton | `wither_skeleton` | — | Fortalezas del Nether | Dentro de fortaleza del Nether |

**Notas:** Skeletons son no-muertos (queman al sol). Stray aplica efecto de lentitud con sus flechas.

### 3.3 Creeper

| Entidad | EntityType | Variantes | Biomas | Condiciones |
|---------|------------|-----------|--------|-------------|
| Creeper | `creeper` | — | Overworld (superficie, oscuridad) | Luz baja; no quema al sol |

### 3.4 Arañas

| Entidad | EntityType | Variantes | Biomas | Condiciones |
|---------|------------|-----------|--------|-------------|
| Spider | `spider` | — | Overworld (superficie, oscuridad) | Luz baja; neutral con luz alta |
| Cave Spider | `cave_spider` | — | Minas abandonadas (generador de estructura) | Spawner de estructura; venenoso |

### 3.5 Slime

| Entidad | EntityType | Variantes | Biomas | Condiciones |
|---------|------------|-----------|--------|-------------|
| Slime | `slime` | Tamaños grande/mediano/pequeño | Pantanos (nivel bajo, luna llena) y "trozos de slime" específicos por debajo de Y=40 | Pantano + altura + fase lunar, o chunk de slime bajo tierra |

### 3.6 Drowned (Ahogado)

| Entidad | EntityType | Variantes | Biomas | Condiciones |
|---------|------------|-----------|--------|-------------|
| Drowned | `drowned` | Con tridente / sin tridente | Océanos, ríos | Spawn acuático; también zombie convertido por ahogamiento |

**Notas sobre Drowned `[HIPÓTESIS]`:**
- Existen dos "variantes" de equipamiento: ahogado **con tridente** y ahogado **sin tridente** (a veces con nautilo en la mano).
- En vanilla estable, un pequeño porcentaje de drowned aparece naturalmente con tridente (la tasa exacta depende de la versión y del tipo de spawn: natural vs conversión de zombie). **[Tasa numérica NO verificada para 26.4.1 — HIPÓTESIS].**
- El ahogado con tridente lo usa a distancia (ataque a distancia) y en cuerpo a cuerpo; el sin tridente ataca solo cuerpo a cuerpo.
- El equipamiento normal (armas/armaduras) de drowned es muy limitado en vanilla; normalmente no lleva armadura.

---

## 4. Jockeys que existen de forma natural en vanilla (conocimiento general)

Los "jockeys" son monturas con un pasajero (jinete). En vanilla Minecraft, los jockeys naturales son **poco frecuentes** y cada uno tiene una lógica de spawn específica. A continuación, los jockeys reconocidos en vanilla estable, con condiciones generales.

| Jockey (jinete → montura) | Existe en vanilla | Condición de aparición aproximada | Bioma / dimensión | Probabilidad (general) |
|---------------------------|-------------------|-----------------------------------|-------------------|------------------------|
| Skeleton → Spider | Sí `[VANILLA ESTABLE]` | Spawn de esqueleto intentando montar una araña cercana (o generación emparejada) | Overworld | ~1 % (esqueleto sobre araña) |
| Stray → Spider | Sí `[VANILLA ESTABLE]` | Idem, en biomas nevados | Nevados | Bajo |
| Wither Skeleton → Spider | Sí `[VANILLA ESTABLE]` | Nether | Nether | Muy bajo |
| Baby Zombie (y variantes: Husk, Zombie Villager, Drowned, Zombified Piglin) → Chicken | Sí `[VANILLA ESTABLE]` ("Chicken Jockey") | Bebé zombie intenta montar un pollo cercano al spawnear | Overworld (y Nether para piglin) | ~5 % para bebés zombie |
| Skeleton → Skeleton Horse | Sí `[VANILLA ESTABLE]` ("Skeleton Trap" / caballo trampa) | Rayo cae cerca de un caballo; aparece un grupo de 4 esqueletos montando caballos esqueleto | Cualquier bioma con tormenta | Durante tormenta eléctrica, muy raro |
| Zombified Piglin → Strider | Sí `[VANILLA ESTABLE]` ("Strider Jockey") | Piglin (a menudo bebé) montando strider, portando caña de hongos distorsionada | Nether, sobre lava | Común en Nether sobre lagos de lava |
| Pillager → Ravager | Sí `[VANILLA ESTABLE]` ("Ravager Jockey") | Oleadas de Raid (etapas avanzadas) | Raid (cualquier bioma de aldea) | Etapa 3+ de Raid |

**Jockeys que NO existen de forma natural en vanilla:**

| Combinación propuesta | Estado en vanilla | Comentario |
|-----------------------|-------------------|------------|
| Pollo → (cualquier monstruo), "todos los biomas" | `[CUSTOM]` | No existe "pollo jockey" como montura de monstruo en vanilla. El pollo es la MONTURA del chicken jockey, no el jinete. |
| Oveja → monstruo, "todos los biomas" | `[NO EXISTE EN VANILLA]` / `[CUSTOM]` | No existe oveja jockey en vanilla. Requeriría implementación propia. |
| Zombie Horse con jinete (natural) | `[NO EXISTE EN VANILLA como spawn natural]` | El caballo zombi no aparece de forma natural en vanilla; solo por comandos/huevo de spawn. No tiene jockey natural. |
| Skeleton Horse con jinete | `[VANILLA ESTABLE]` solo vía Skeleton Trap (rayo) | No hay spawn natural de skeleton horse con jinete fuera de la trampa de rayos. |
| Camello Zombi con jinete (desierto) | `[NO EXISTE EN VANILLA]` / `[CUSTOM]` | No existe "camello zombi" en vanilla, ni camello con jinete natural. Requeriría implementación propia. |
| Strider con jinete solo cerca de lava | `[VANILLA ESTABLE]` (Zombified Piglin → Strider, Nether, sobre lava) | Existe, pero limitado al Nether y al jinete zombified piglin. Limitarlo a "cerca de lava" en Overworld es comportamiento propio. |

---

## 5. Matriz de combinaciones válidas: jinete → montura (veredicto)

En vanilla Minecraft, casi cualquier entidad puede montar a casi otra **vía comandos** (`/ride`, `startRiding`), pero las **combinaciones naturales de spawn** están restringidas por la lógica de generación de cada entidad. La matriz siguiente refleja conocimiento general de vanilla; para 26.4.1 es `[HIPÓTESIS]`.

| Jinete \ Montura | Spider | Chicken | Skeleton Horse | Strider | Ravager | Oveja | Camello | Zombie Horse |
|------------------|--------|---------|----------------|---------|---------|-------|---------|--------------|
| Skeleton | Sí (Spider Jockey) | No | Sí (Skeleton Trap) | No | No | No | No | No |
| Stray | Sí | No | No | No | No | No | No | No |
| Wither Skeleton | Sí | No | No | No | No | No | No | No |
| Baby Zombie / variantes | No | Sí (Chicken Jockey) | No | No | No | No | No | No |
| Zombified Piglin | No | No | No | Sí (Strider Jockey) | No | No | No | No |
| Pillager | No | No | No | No | Sí (Ravager Jockey, Raid) | No | No | No |
| Pollo (como jinete) | No | — | No | No | No | No | No | No |
| Oveja (como jinete) | No | No | No | No | No | — | No | No |

**Regla general de vanilla `[HIPÓTESIS]`:** una entidad puede ser montada por otra si ambas son `LivingEntity` y la montura acepta pasajeros (no hay un "canRide" restrictivo por tipo en la mayoría de casos vía comandos), pero la **aparición natural emparejada** solo ocurre para los jockeys listados arriba.

---

## 6. Equipamiento que pueden llevar monturas y jinetes `[HIPÓTESIS]`

| Entidad | Armadura natural | Arma / herramienta natural | Comentario |
|---------|------------------|----------------------------|------------|
| Zombie / Husk / Zombie Villager | Puede aparecer con armadura (cuero, hierro, etc.) y espada | Espada, o a mano vacía; puede recoger equipamiento | Tasa de armadura baja y aleatoria |
| Skeleton / Stray | Rara vez armadura | Arco (siempre) | — |
| Creeper | Ninguna | Ninguna (explosión) | — |
| Spider / Cave Spider | Ninguna | Ninguna (mordisco/veneno) | — |
| Slime | Ninguna | Ninguna | — |
| Drowned | Rara vez nautilo | Tridente (pequeño %) o a mano vacía | Con/sin tridente son las dos "variantes" de equipamiento |
| Ravager | Ninguna (montura de Raid) | Ataque de aplaustro/rugido | Llevado por Pillager |
| Strider | Ninguna | Ninguna | El jinete zombified piglin puede llevar caña de hongos distorsionada |

**Nota:** No se pudo verificar qué materiales de armadura existen realmente en 26.4.1 (¿cobre? ¿cota de malla?) ni si los mobs pueden usarlos todos. Eso corresponde a la Tarea A4 (matriz de equipamiento).

---

## 7. Comportamiento al recibir daño, perseguir objetivos y desplazarse `[HIPÓTESIS]`

- **Montura y jinete comparten movimiento:** cuando la montura se mueve, el jinete se mueve con ella. El jinete conserva su propio objetivo de ataque y su propia IA de combate (por ejemplo, un skeleton montado en una spider sigue disparando flechas).
- **Daño:** el daño recibido por la montura no se transfiere automáticamente al jinete (y viceversa), salvo efectos de área o explosiones que afecten a ambas. Cada entidad tiene su propia salud.
- **Persecución:** cada entidad persigue su propio objetivo usando sus `Goal` (target/attack). Un jockey no tiene por perseguir el mismo objetivo que su montura, aunque en la práctica se muevan juntos.
- **Strider (montura acuática/lava):** los striders caminan sobre lava en el Nether y se mueven muy lento sobre tierra. No se deshidratan. Para controlarlos como jinete (jugador) se usa una caña de hongos distorsionada. Un zombified piglin montando un strider se desplaza sobre la lava del Nether. Limitar un strider a "solo cerca de lava" en el Overworld requeriría lógica propia (no es el comportamiento natural de spawn, que es Nether).
- **Monturas no acuáticas en agua/lava:** la mayoría de monstruos no están adaptados a desplazarse sobre lava; un pollo u oveja montados sobre una montura no adquieren resistencia al fuego ni capacidad de caminar sobre lava por sí solos.

---

## 8. Qué pasa al guardar/descargar chunks y al morir montura o jinete por separado `[HIPÓTESIS]`

Comportamiento general de vanilla (no verificado para 26.4.1):

1. **Muere la montura, sobrevive el jinete:** el jinete es desmontado (cae al suelo) y puede sufrir daño de caída. El jinete sigue vivo como entidad independiente y conserva su IA/objetivo. La montura deja de existir y se elimina del mundo (su botín se genera, si procede).
2. **Muere el jinete, sobrevive la montura:** la montura se queda sin jinete ("huérfana") y continúa existiendo como entidad independiente con su IA normal. No se desmonta a sí misma porque ya no tiene pasajero; simplemente sigue su comportamiento de entidad suelta.
3. **Ambos mueren:** ambas entidades se eliminan y generan su respectivo botín/experiencia.
4. **Descarga de chunk (unload):** si ninguna de las dos tiene `PersistenceRequired` (etiqueta `PersistenceRequired: 1`), ambas pueden despawnar al descargar el chunk. Si una tiene persistencia y la otra no, puede quedar una huérfana persistente tras recarga. No hay mecanismo vanilla que "reuna" automáticamente a un jinete con su montura tras una descarga de chunk si se separaron.
5. **No se cuenta como una sola entidad:** montura y jinete son dos entidades distintas con UUIDs propios, contabilizadas por separado en la mayoría de sistemas (contadores de oleada, bossbars, límites de entidades, etc.). Esto es relevante para el sistema de Raid (véase Tarea A1).

---

## 9. Verificación de las cinco combinaciones propuestas para el proyecto

Cada veredicto está etiquetado `[HIPÓTESIS]` porque no se pudo consultar el código de 26.4.1.

### 9.1 Pollo jockey en todos los biomas — ¿existe en vanilla o es personalizado?

**Veredicto: `[CUSTOM]` / `[NO EXISTE EN VANILLA como tal]`.**

En vanilla el pollo es la **montura** del Chicken Jockey (baby zombie → chicken), no el jinete. No existe un "pollo jockey" que cabalgue sobre un monstruo en todos los biomas. Implementar un pollo que monte sobre otras criaturas y aparezca en todos los biomas requeriría **implementación propia** (spawn custom, lógica de montaje, control de bioma).

### 9.2 Oveja jockey en todos los biomas con menor probabilidad — ¿existe en vanilla?

**Veredicto: `[NO EXISTE EN VANILLA]` / `[CUSTOM]`.**

No existe oveja jockey en vanilla Minecraft (ni oveja como jinete ni oveja como montura de monstruo de forma natural). Requeriría **implementación propia** completa.

### 9.3 Caballo zombi y caballo esqueleto con jinete — ¿combinaciones válidas en vanilla?

**Veredicto mixto:**

- **Skeleton Horse con jinete:** existe en vanilla, pero **solo vía "Skeleton Trap"** (rayo cae sobre un caballo durante tormenta → 4 esqueletos montando caballos esqueleto). No hay spawn natural de skeleton horse con jinete fuera de ese evento. `[VANILLA ESTABLE, condicionado al rayo]`.
- **Zombie Horse con jinete:** el caballo zombi **no aparece de forma natural** en vanilla (solo comandos/huevo de spawn), y no tiene jockey natural. `[NO EXISTE EN VANILLA como spawn natural]` / `[CUSTOM]`.

Conclusión: reutilizar la lógica de Skeleton Trap es posible solo si se quiere un evento basado en rayos; para una oleada de Raid con caballo esqueleto/zombi con jinete en desierto/bioma específico se necesita **implementación propia**.

### 9.4 Camello zombi con jinete en desiertos — ¿existe en vanilla?

**Veredicto: `[NO EXISTE EN VANILLA]` / `[CUSTOM]`.**

No existe el camello como entidad zombificada en vanilla, ni un camello con jinete natural. Aparece en versiones recientes de vanilla como entidad pasiva en desiertos (camello), pero no como "camello zombi" ni con jinete. Implementar un camello zombi con jinete que aparezca en desiertos requeriría **implementación propia** (entidad, variante no-muerta, lógica de spawn por bioma, montaje).

### 9.5 Strider con jinete solo cerca de lava — ¿existe en vanilla?

**Veredicto: `[VANILLA ESTABLE, pero con acotaciones]` / `[CUSTOM para Overworld "cerca de lava"]`.**

Existe el Strider Jockey en vanilla: **Zombified Piglin montando Strider**, en el **Nether**, sobre **lagos de lava**. El strider camina sobre lava y el piglin lleva una caña de hongos distorsionada.

Sin embargo:
- Es propio del **Nether**, no de todos los biomas "cerca de lava" del Overworld.
- El jinete natural es **zombified piglin**, no un monstruo arbitrario.
- Limitarlo a "solo cerca de lava" en el contexto de oleadas de Raid (Overworld) requeriría **implementación propia** (spawn condicionado a bloque de lava cercano, montaje controlado, restricción de bioma/dimensión).

---

## 10. Decisión: qué se reutiliza de vanilla y qué requiere implementación propia

| Combinación propuesta | ¿Reutilizable de vanilla? | Acción requerida |
|-----------------------|---------------------------|------------------|
| Pollo jockey (todos los biomas) | No | **Implementación propia** (spawn custom, montaje pollo-sobre-monstruo, todos los biomas) |
| Oveja jockey (menor probabilidad) | No | **Implementación propia** completa |
| Caballo esqueleto con jinete | Parcial (solo Skeleton Trap/rayo) | **Implementación propia** para spawn en oleada/bioma sin rayo |
| Caballo zombi con jinete | No (no existe natural) | **Implementación propia** |
| Camello zombi con jinete (desierto) | No | **Implementación propia** (entidad + variante + spawn por bioma) |
| Strider con jinete cerca de lava | Parcial (solo Nether + piglin) | **Implementación propia** para Overworld/liga de Raid y restricción "cerca de lava" |
| Spider Jockey (skeleton → spider) | Sí `[VANILLA ESTABLE]` | Reutilizable como referencia de montaje natural |
| Chicken Jockey (baby zombie → chicken) | Sí `[VANILLA ESTABLE]` | Reutilizable como referencia (pollo es montura, no jinete) |
| Ravager Jockey (pillager → ravager) | Sí `[VANILLA ESTABLE]` en Raid | Reutilizable como referencia (ya se usa en el proyecto para el jockey de raid) |
| Strider Jockey (piglin → strider) | Sí `[VANILLA ESTABLE]` en Nether | Reutilizable como referencia de montura sobre lava |

**Recomendación arquitectónica (pendiente de A5):** dado que ninguna de las cinco combinaciones objetivo existe de forma natural y reutilizable para oleadas de Raid en Overworld, el proyecto deberá implementar un sistema propio de **jockeys y monturas regionales** (spawn condicionado por bioma, etapa de oleada y condición ambiental como "cerca de lava"), en lugar de intentar reutilizar lógica de spawn natural de vanilla.

---

## 11. Qué pasa al morir montura o jinete (resumen para la implementación)

- **Montura muere → jinete huérfano no; jinete se desmonta y cae.** Sobrevive como entidad independiente.
- **Jinete muere → montura huérfana (suelta).** Sobrevive con su IA normal, sin jinete.
- **Ambas son entidades separadas** (UUIDs propios, contadas por separado). Ningún mecanismo vanilla las vuelve a emparejar automáticamente tras una muerte o una descarga de chunk.
- **Implicación para Raid:** si una oleada spawnea un jockey (montura + jinete) y el sistema de Raid cuenta entidades por `Raider` vivo, montura y jinete pueden contarse como dos, o solo la montura si es la que implementa `Raider`. Esto debe decidirse en A1/A5 y no asumirse.

---

## 12. Evidencia de código de 26.4.1

**No se obtuvo evidencia de código de 26.4.1.** Motivos:

1. El artefacto `com.mojang:minecraft:26.4.1` no está publicado en `https://maven.fabricmc.net/` (404 en todas las rutas probadas).
2. No existe en la caché local de Gradle.
3. La resolución vía Fabric Loom/Gradle no pudo completarse con fuentes de 26.4.1.

Por ello, **no se citan clases, métodos, firmas, `EntityType`, variantes, biomas ni tasas de 26.4.1** como verificados. Todo el contenido de este informe es conocimiento general de vanilla etiquetado `[HIPÓTESIS]` para la versión objetivo, salvo las decisiones de diseño del proyecto, que son propias.

---

## 13. Resumen: qué está verificado y qué sigue siendo hipótesis

| Área | ¿Verificado contra código 26.4.1? | Estado |
|------|-----------------------------------|--------|
| Existencia del artefacto / fuente de 26.4.1 | No | 404 en maven; no en caché Gradle |
| Nombres de clase, `EntityType`, métodos | No | Ninguno citado como verificado |
| Catálogo de entidades hostiles (Zombie, Skeleton, Creeper, Spider, Slime, Drowned y variantes) | No | `[HIPÓTESIS]` — conocimiento general de vanilla |
| Drowned con/sin tridente y tasas | No | `[HIPÓTESIS]` |
| Jockeys naturales (Spider, Chicken, Skeleton Trap, Strider, Ravager) | No | `[HIPÓTESIS]` — conocimiento general de vanilla |
| Matriz jinete → montura | No | `[HIPÓTESIS]` |
| Equipamiento de monturas y jinetes | No | `[HIPÓTESIS]` |
| Comportamiento daño/persecución/strider | No | `[HIPÓTESIS]` |
| Muerte de montura/jinete, huérfanos, descarga de chunk | No | `[HIPÓTESIS]` |
| Veredicto de las 5 combinaciones propuestas | No | `[HIPÓTESIS]` basado en vanilla general |
| Decisión reutilizar vs implementación propia | Sí (decisión de proyecto) | Basada en el análisis anterior |

**Conclusión operativa:** antes de escribir cualquier clase de jockeys/monturas para el proyecto, se debe obtener el código fuente de Minecraft 26.4.1 (publicar la versión en el repo de Fabric o usar una versión publicada) y verificar empíricamente: (a) las clases de spawn de jockeys y monturas, (b) el mecanismo de `startRiding`/`canRide`, (c) cómo cuenta Raid a monturas y jinetes, y (d) el comportamiento al morir/descargar chunks. Hasta entonces, todo lo anterior debe tratarse como hipótesis.

---

### Referencias del proyecto
- Plan de implementación: `docs/superpowers/plans/2026-12-31-sustitucion-incursiones-monstruos.md` (Tarea A3, Steps 1-4)
- Especificación IA aliada: `docs/especificacion_ia_aliada_minecraft_26_4.md`
- Glosario: `docs/context/glossary.md`
- build.gradle: `minecraft 'com.mojang:minecraft:26.4.1'`, `fabric-api:0.170.1+26.4.1`
