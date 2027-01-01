# Proyecto: IA aliada para Pillagers, Vindicators, Evokers, Witches y Ravagers

## Especificación de investigación, diseño e implementación para un agente de programación

**Estado:** Documento de partida sujeto a verificación local y técnica\
**Plataforma objetivo inicial:** Minecraft Java Edition 26.4.1 (mantener
compatibilidad cercana con 26.4 cuando sea viable)\
**Loader de entorno:** Fabric, dado que el entorno de mods existente
depende de Fabric\
**Entrega inicial:** Modificación de comportamiento de IA en el juego;
conservar nombres, modelos, texturas e identidad de las entidades\
**Regla central:** Este documento no reemplaza la investigación del
agente. Cada dato técnico debe comprobarse contra el código/artefactos
de la versión concreta y documentación actual.

------------------------------------------------------------------------

# 1. Propósito y visión

Cambiar el comportamiento de ciertas entidades vanilla para que
funcionen como fuerzas aliadas de protección, manteniendo sus nombres y
apariencia originales:

-   Pillager
-   Vindicator (Vindicador)
-   Evoker (Evocador)
-   Witch (Bruja)
-   Ravager (Ravager; también conocido coloquialmente como bestia de los
    illagers)

Estas entidades deben dejar de tratar al jugador y a los aldeanos como
enemigos por defecto. Deben priorizar monstruos que son naturalmente
hostiles al jugador, proteger el entorno de aldeanos y colaborar entre
sí de manera coherente.

La primera entrega es deliberadamente limitada: que la IA de estas
entidades invoque/aparezca en el mundo y **no ataque al jugador ni a los
aldeanos**, sin introducir aún un rediseño de las raids. El sistema de
combate aliado completo puede crecer por fases, pero la IA no debe ser
alterada de manera improvisada.

No renombrar las entidades a "soldados" ni aplicar cambios visuales que
las distingan de sus entidades vanilla.

## 1.1 Principios de diseño

1.  **Verificación antes de implementación.** El agente debe investigar
    cada comportamiento, API, clase, método, tag y versión antes de
    actuar.
2.  **No obediencia ciega a este MD.** Si el documento contiene un dato
    falso, incompleto o incompatible, el agente debe reportarlo,
    demostrarlo con fuentes y proponer una corrección.
3.  **Compatibilidad consciente.** Considerar los mods Fabric
    instalados, sus dependencias, sus cambios sobre entidades,
    estructuras, raids y combate.
4.  **Separación de fases.** No implementar el rediseño de raids como
    parte de la primera entrega.
5.  **Aislamiento de desarrollo.** Herramientas, dependencias, workspace
    y mundo de pruebas deben estar en ubicaciones controladas y locales
    al proyecto cuando sea posible.
6.  **No tocar el juego instalado.** Los archivos propios de Minecraft,
    sus bibliotecas y sus assets deben tratarse como solo lectura.
    Prohibido modificarlos, sobrescribirlos o eliminarlos.
7.  **Reversibilidad.** La instalación del mod debe consistir en copiar
    el JAR final a la carpeta `mods` correcta, y la desinstalación en
    retirar únicamente ese JAR.
8.  **Pruebas reproducibles.** Cada cambio de IA debe probarse en un
    mundo de pruebas separado, con backup y condiciones documentadas.
9.  **No introducir complejidad sin motivo.** SOLID, patrones, TDD y
    arquitectura modular se aplican cuando aportan claridad o
    mantenibilidad; no se fuerza una arquitectura excesiva para una
    función pequeña.
10. **Vanilla primero, extensibilidad después.** Priorizar los monstruos
    vanilla identificados por tags válidos en la versión objetivo;
    evaluar una estrategia extensible para monstruos añadidos por mods
    sin prometer compatibilidad universal.

------------------------------------------------------------------------

# 2. Alcance y fases

## Fase 0 --- Auditoría y factibilidad (obligatoria antes de codificar)

-   Identificar instalación de Minecraft y versión activa exacta.
-   Identificar el perfil Fabric utilizado y versión de Loader.
-   Enumerar mods presentes en la instancia activa, sus versiones y
    dependencias.
-   Determinar qué mods pueden alterar entidades, objetivos de IA,
    raids, pillagers, vindicators, evokers, witches, vexes o ravagers.
-   Revisar si hay mods de estructuras/outposts y registrar conflictos
    potenciales.
-   Revisar el formato vigente de datapacks, registries, tags y sistema
    de comandos.
-   Comparar opciones: datapack vanilla, datapack distribuido dentro de
    un JAR compatible con Fabric, y mod Fabric nativo.
-   Crear un workspace aislado y un mundo de prueba independiente.
-   No escribir dentro de la carpeta de instalación de Minecraft ni en
    los archivos de mods existentes durante esta fase.

**Salida de Fase 0:** informe de compatibilidad y decisión
arquitectónica motivada, no una elección por preferencia.

## Fase 1 --- Conducta mínima de no hostilidad (entrega prioritaria)

Criterio mínimo solicitado:

-   Pillagers, Vindicators, Evokers, Witches y Ravagers no deben iniciar
    ataques contra jugadores.
-   No deben iniciar ataques contra aldeanos.
-   Evokers no deben invocar Vexes que ataquen jugadores o aldeanos.
-   Ravagers no deben atacar jugadores, aldeanos ni Iron Golems.
-   No se rediseña la raid: se mantiene el sistema vanilla salvo lo
    imprescindible para que las unidades modificadas no ataquen a los
    protegidos.
-   Las entidades deben poder seguir apareciendo/invocándose mediante
    los mecanismos vanilla existentes, incluyendo contextos de raids si
    la modificación no los deshabilita.
-   No se cambian nombres, modelos ni texturas.

Esta fase no obliga a completar aún todos los roles tácticos. Sin
embargo, el agente debe confirmar que el comportamiento no-hostil se
mantiene en situaciones de provocación, daño accidental, daño de área,
adquisición de objetivo, llamadas de alerta entre unidades y spawn de
auxiliares.

## Fase 1B --- Comportamiento de combate aliado (diseño y desarrollo posterior a la mínima)

Roles deseados a evaluar e implementar con pruebas:

### Pillager

-   Mantener su ataque a distancia con ballesta.
-   Priorizar monstruos hostiles al jugador.
-   No atacar jugador, aldeanos, Iron Golems ni aliados Illager.
-   Verificar cómo seleccionar objetivos y conservar la lógica de
    recarga/tiro nativa.

### Vindicator

-   Mantener su rol de combate cuerpo a cuerpo con hacha.
-   Priorizar monstruos hostiles al jugador.
-   No atacar jugador, aldeanos, Iron Golems ni aliados.

### Evoker

-   Mantener ataques mágicos y capacidad de invocar Vexes.
-   Sus fangs deben causar daño a monstruos enemigos, no a
    aldeanos/jugadores/aliados.
-   Vexes invocados deben adquirir como objetivos únicamente monstruos
    hostiles al jugador.
-   Revisar las reglas de asociación Vex--Evoker y las reacciones de
    Vexes ante daño recibido para evitar que un ataque incidental
    convierta a los aliados en enemigos.
-   Probar que los Vexes no persigan aldeanos ni jugadores, incluidos
    casos de objetivo previo, daño indirecto y ataques accidentales.

### Witch

La Bruja debe actuar como unidad de soporte y ataque con lógica
contextual de pociones:

-   Curar o dar Regeneration a aliados dañados (Pillager, Vindicator,
    Evoker, Ravager y otros aliados que se definan).
-   Dar Regeneration/protección a aldeanos según política que se defina
    y según disponibilidad de efectos vanilla apropiados.
-   Mantener su capacidad de lanzar pociones ofensivas contra enemigos.
-   Seleccionar la poción según el tipo de entidad objetivo y el efecto
    real de la poción:
    -   No muertos (por ejemplo, Zombies y Skeletons):
        Healing/Regeneration puede dañarlos; Instant Damage/Harming
        puede curarlos. La Bruja debe evitar decisiones
        contraproducentes.
    -   Entidades no undead: escoger efectos dañinos adecuados, teniendo
        en cuenta inmunidades y utilidad real.
-   Conservar su capacidad de beber pociones de auto-curación/defensa.
-   No curar accidentalmente a los enemigos ni atacar a aliados con
    splash potions.
-   Verificar el comportamiento vanilla de Witch y sus excepciones, y no
    asumir que su lógica de raids equivale a la nueva IA aliada.

**Nota de diseño:** el agente debe elaborar una tabla de decisión de
pociones (tipo de target, condición, poción/efecto deseado, efecto real,
resultado esperado, casos excluidos) antes de implementar.

### Ravager

-   No atacar jugadores, aldeanos ni Iron Golems.
-   Tratarse como una unidad aliada con comportamiento coherente con
    Pillager/Vindicator.
-   No destruir cultivos, hojas, bloques o construcciones protegidas en
    el alcance inicial; revisar `mobGriefing` y comportamientos de
    destrucción nativos.
-   En la fase de combate, evaluar si es una unidad de carga/carro de
    guerra y cómo su roar/knockback puede perjudicar aliados.
-   No imponer que sea montado ni cambiar sus mecánicas de asiento si no
    es necesario.

## Fase 2 --- Rediseño de raids (fuera de la primera entrega)

Objetivo futuro: convertir raids de un evento que ataca aldeas en un
evento de defensa o aparición de enemigos que el jugador/aldeanos puedan
enfrentar.

Ideas todavía no decididas: - Un evento que invoque cantidades
superiores a lo normal de monstruos hostiles. - Que el jugador pueda
iniciar o invocar el evento. - Que se conserve el concepto de
waves/progresión sin la condición de ataque Illager contra aldeanos. -
Revisar el efecto asociado a iniciar raids (Raid Omen/Bad Omen según
nomenclatura de la versión) y decidir si se reinterpreta, se reemplaza o
se deja intacto.

No implementar estas ideas como requisitos cerrados. Investigar primero
arquitectura vanilla de raid, activación, waves, participantes, bossbar,
condiciones de victoria/derrota y compatibilidad.

------------------------------------------------------------------------

# 3. Política de hostilidad y provocación

El comportamiento debe aproximarse a la protección de Iron Golems, pero
**no copiar su política completa**.

## 3.1 Protegidos

-   Jugador: protegido por defecto.
-   Aldeanos: protegidos.
-   Iron Golems: aliados/protegidos.
-   Entidades del conjunto aliado: protegidas entre sí.
-   Otras entidades amistosas/no hostiles: no deben convertirse en
    objetivos sin una regla explícita.

## 3.2 Provocación por jugador

Política acordada:

-   Si el jugador golpea una de estas unidades, **solo la unidad
    golpeada** puede responder contra ese jugador.
-   No debe propagarse la provocación a un grupo, horda o unidades
    cercanas.
-   No debe activarse una lógica equivalente a "golpeaste un aldeano,
    por tanto toda la guardia te ataca".
-   No debe activarse alerta en cascada entre Evokers u otros aliados.
-   Se debe evaluar la respuesta apropiada por clase:
    -   Pillager y Vindicator: respuesta de combate razonable.
    -   Evoker y Witch: respuesta limitada, evitando que su poder de
        magia/pociones resulte desproporcionado.
    -   Ravager: respuesta limitada y segura.
-   La provocación no debe durar indefinidamente. Definir duración,
    pérdida de target y recuperación a estado aliado.
-   Debe probarse golpe directo, daño indirecto, proyectil, fuego,
    explosión y daño de área.

El diseño de agresión individual, el cooldown y el límite de retaliación
deben documentarse antes de codificar. No inventar el balance final sin
una propuesta validable.

## 3.3 Aldeanos golpeados

-   Golpear a un aldeano no debe convertir a Pillagers, Vindicators,
    Evokers, Witches o Ravagers en perseguidores del jugador.
-   Esta regla distingue explícitamente a las unidades modificadas de
    Iron Golems.

------------------------------------------------------------------------

# 4. Catálogo inicial de enemigos

Primer grupo de objetivos enemigos:

-   Zombies y variantes undead hostiles relevantes.
-   Skeletons y variantes undead hostiles relevantes.
-   Creepers.
-   Spiders y variantes hostiles relevantes.
-   Slimes hostiles.
-   En general, entidades que atacan al jugador por naturaleza, sin que
    el jugador tenga que provocarlas.

Excluir explícitamente: - Endermen: neutrales; atacan por provocación. -
Otros mobs neutrales, pasivos, domesticados o amistosos, salvo que se
documente una razón específica y se apruebe.

## 4.1 Selección de objetivos mediante tags

El agente debe investigar tags de entidades disponibles para Minecraft
26.4.1, incluyendo tags vanilla relacionados con `monster`/hostilidad, y
decidir si son suficientemente exactos.

No usar un tag general sin analizar falsos positivos: puede contener
entidades con conductas especiales, neutrales en ciertas circunstancias,
o entidades que no deberían atacarse.

Para mobs modded: - No prometer automáticamente cobertura para todas las
entidades modded. - Identificar un mecanismo de extensión basado en
tags/data packs si es válido. - Evaluar compatibilidad de datapack tags
y orden de carga. - No agregar targets desconocidos por heurística
insegura.

------------------------------------------------------------------------

# 5. Elección de implementación: evaluar, no asumir

## Opción A --- Datapack vanilla

Investigar si puede: - Ajustar targeting/AI goals de las entidades
existentes en la versión objetivo. - Evitar ataques y reacciones a
daño. - Cambiar objetivos de Vexes y Ravagers. - Manejar la selección
contextual de pociones de Witch. - Controlar retaliación individual y
evitar alertas colectivas.

No declarar factible por el mero hecho de que el datapack puede usar
funciones, tags, predicates y comandos. Demostrar qué cambios de IA
admite el formato vigente y cuáles no.

## Opción B --- Datapack empaquetado/distribuido como JAR en un entorno Fabric

Investigar el mecanismo exacto, restricciones, compatibilidad y ciclo de
carga. No asumir que cualquier JAR con estructura de datapack se
reconoce como mod ni que sirve para modificar AI goals nativos.

## Opción C --- Mod Fabric nativo

Investigar: - Template oficial y versiones para Minecraft 26.4.1. -
Fabric Loader, Fabric API y Loom recomendados en la fecha de
implementación. - APIs/eventos disponibles. - Acceso a AI goals/target
goals y límites de API pública. - Uso de Mixins solo si es necesario y
con targets verificados. - Riesgo de colisiones con otros mods que
también alteren goals. - Tests automatizados, GameTests o alternativas
verificadas en esta versión.

**Decisión:** seleccionar la opción más adecuada para el comportamiento
requerido y la compatibilidad con la instancia Fabric existente. Es
aceptable concluir que la fase 1 puede ser datapack y las fases
avanzadas requieren Fabric, o que conviene Fabric desde el inicio; la
conclusión debe estar demostrada.

------------------------------------------------------------------------

# 6. Auditoría local de mods y protección del entorno

## 6.1 Auditoría de mods

El agente deberá generar un inventario que incluya: - Nombre/id del
mod. - Versión. - Dependencias. - Loader. - Ubicación de archivo (solo
registrar; no alterar). - Indicios de cambios en
entidades/AI/raids/structures. - Riesgo de conflicto (bajo/medio/alto)
con explicación y fuente o evidencia. - Compatibilidad confirmada,
desconocida o potencialmente conflictiva.

Priorizar inspección de: - Mods de estructuras/outposts. - Mods que
cambien Pillagers/Illagers/Ravagers. - Mods de combate, IA, raids,
aldeanos, entidades o spawn. - Mods de datapacks/overrides.

No retirar, reemplazar, actualizar o reconfigurar mods del usuario sin
aprobación explícita.

## 6.2 Regla de solo lectura para Minecraft

Archivos del juego instalado, versiones, libraries, assets, launcher y
mods existentes: - Solo lectura. - No escribir. - No eliminar. - No
mover. - No sobrescribir. - No editar archivos jar originales. - No
extraer y reempaquetar encima de originales.

Si hace falta inspección, usar herramientas de lectura, copias
temporales fuera de la instalación o análisis de metadatos. Los archivos
temporales deben ser ubicados en el workspace y limpiados únicamente
dentro de ese workspace.

## 6.3 Workspace local

-   Crear proyecto aislado, por ejemplo bajo una carpeta de desarrollo
    que el usuario confirme.
-   Preferir Gradle Wrapper del proyecto en lugar de una instalación
    global.
-   Preferir JDK local/aislado compatible con la versión objetivo,
    verificar versión requerida por Mojang/Fabric.
-   Instalar validadores y herramientas de datapack localmente al
    proyecto cuando sea viable.
-   Evitar cambios a PATH, variables globales, registro, configuraciones
    globales de IDE o instalaciones de Node/JDK sin consentimiento.
-   Mantener un README con requisitos, versiones y comandos
    reproducibles.
-   Un mundo de prueba separado, nunca el mundo principal.
-   Backups de mundo antes de pruebas relevantes.

## 6.4 Entrega e instalación

-   Construir el JAR con el sistema de build del proyecto.
-   Validar su metadata, dependencias, compatibilidad, contenido y logs
    de arranque.
-   Entregar un archivo final identificado con versión.
-   Copiar únicamente el JAR propio a la carpeta `mods` de la instancia
    indicada por el usuario, solo tras autorización.
-   No modificar Minecraft ni otros mods.
-   Desinstalación: retirar únicamente el JAR del proyecto, restaurar
    configuración del proyecto si se creó y explicar qué queda fuera de
    la limpieza.
-   No afirmar que se ha limpiado o instalado algo hasta verificar el
    resultado.

------------------------------------------------------------------------

# 7. Plan de pruebas y criterios de aceptación

## 7.1 Pruebas de Fase 1 (mínimo)

1.  Pillager invocado/spawned: no inicia ataque contra jugador.
2.  Pillager: no inicia ataque contra aldeano.
3.  Vindicator: no inicia ataque contra jugador o aldeano.
4.  Evoker: no ataca jugador/aldeano ni genera fangs dañinos contra
    ellos.
5.  Witch: no lanza pociones ofensivas a jugador/aldeano.
6.  Ravager: no embiste, muerde ni ruge dañando jugador/aldeano/Iron
    Golem.
7.  Spawn dentro de contexto de raid: las entidades siguen apareciendo
    según el comportamiento que se haya acordado preservar.
8.  Vexes invocados por Evoker: no atacan jugador ni aldeano.
9.  Jugador golpea una unidad: solo esa unidad reacciona; otras no se
    suman.
10. Jugador golpea aldeano: las unidades modificadas no lo atacan.
11. Daño incidental entre aliados: no crea hostilidad en cascada.
12. Guardado/reinicio del mundo: comportamiento persiste sin datos
    corruptos.
13. Logs de cliente y servidor: sin excepciones ni errores relevantes.
14. Compatibilidad con los mods identificados en auditoría: cada
    conflicto se documenta.

## 7.2 Pruebas de Fase 1B (combate aliado)

-   Pillager/Vindicator adquieren y atacan objetivos válidos.
-   No seleccionan Endermen neutrales ni mobs pasivos.
-   Los targets modded son seleccionados únicamente si existe una regla
    de extensión explícita y probada.
-   Witch distingue correctamente undead de no-undead.
-   Witch evita curar enemigos mediante pociones dañinas.
-   Witch cura aliados con condiciones de salud/cooldown especificadas.
-   Evoker fangs dañan enemigos, no aliados.
-   Vexes heredan la política de target aliado.
-   Ravager no destruye bloques fuera de la política acordada.
-   No se produce target loop, spam de pociones, aggro colectivo ni lag
    desproporcionado.

## 7.3 Automatización y validación

Investigar herramientas útiles para la versión vigente, sin instalar
globalmente por defecto: - Validación de JSON y metadata. - Validación
de archivos `mcfunction` si se adopta datapack. - Compilación
reproducible y verificación de dependencias si se adopta Fabric. - Tests
unitarios para reglas de target/poción cuando sean separables. -
GameTests o pruebas de integración in-game si el entorno lo soporta. -
Análisis de logs y pruebas de arranque.

Las herramientas propuestas en este documento son pistas, no mandatos:
verificar estado, compatibilidad y mantenimiento actuales.

------------------------------------------------------------------------

# 8. Gestión de riesgos

  -----------------------------------------------------------------------
  Riesgo                              Mitigación
  ----------------------------------- -----------------------------------
  Mojang cambia AI goals/registries   Verificar artefactos de la versión
  entre releases                      y crear matriz de compatibilidad
                                      por release

  Mixin apunta a método incorrecto    Confirmar mappings, descriptor y
                                      bytecode/clase de la versión;
                                      prueba de arranque

  Otro mod modifica el mismo goal     Auditoría de mods, detección de
                                      colisión y prueba con la instancia
                                      real

  Vexes atacan protegidos por target  Controlar tanto su AI target como
  propio o del Evoker                 el vínculo con Evoker y sus
                                      reacciones a daño

  Witch cura undead con pociones de   Tabla de decisión basada en undead
  daño                                flag/target class y efecto real

  Retaliación se propaga a aliados    Política individual; eliminar o
                                      controlar alertas grupales y probar
                                      daño incidental

  Ravager daña estructuras/aliados    Evaluar mobGriefing, roar,
  con roar                            knockback y objetivos

  Datapack no alcanza para modificar  No forzar solución por comandos;
  goals                               migrar a Fabric nativo con
                                      evidencia

  Entorno local se daña               Workspace aislado, mundo separado,
                                      backup, regla de instalación de
                                      solo lectura

  Versión/API se queda desactualizada Revalidar versions y docs antes de
                                      cada actualización de Minecraft
  -----------------------------------------------------------------------

------------------------------------------------------------------------

# 9. Actualización a futuras versiones

El objetivo es mantenerse en las versiones recientes de Minecraft, no
fijar el proyecto para siempre a 26.4.1.

Por cada nueva versión: 1. Confirmar release estable de Minecraft Java.
2. Confirmar versión de Fabric Loader/API/Loom compatibles. 3. Examinar
cambios técnicos de Mojang y registries/data pack format. 4. Comparar
clases, métodos y AI goals de entidades modificadas. 5. Revisar cambios
de tags y comportamientos. 6. Repetir auditoría de compatibilidad con
mods. 7. Ejecutar pruebas de regresión en mundo aislado. 8. Actualizar
metadata/build y documentación. 9. No copiar la actualización al perfil
de juego principal hasta que pruebas estén aprobadas.

------------------------------------------------------------------------

# 10. Instrucciones al agente de programación

Antes de hacer cualquier cambio:

1.  Leer este documento completo.
2.  Verificar versión de Minecraft y Fabric instalada.
3.  Investigar fuentes primarias y código de la versión concreta.
4.  Inspeccionar el entorno y mods en modo lectura.
5.  Presentar un informe de hallazgos, contradicciones y factibilidad.
6.  Proponer una arquitectura y plan por etapas.
7.  Solicitar confirmación antes de:
    -   instalar herramientas fuera del workspace;
    -   modificar configuraciones globales;
    -   escribir o copiar dentro de la instancia de Minecraft;
    -   cambiar, actualizar o eliminar mods existentes;
    -   alterar mundos de usuario;
    -   implementar cambios que excedan el alcance aprobado.

Durante implementación: - No inventar clases, métodos, tags, APIs,
versiones ni paths. - No aceptar como evidencia suficiente una respuesta
de IA, snippet antiguo o wiki sin cotejo. - Registrar fuentes y
versiones usadas. - Seguir TDD cuando sea útil y viable: prueba que
falle, implementación, prueba que pase y refactor. - Mantener cambios
pequeños, legibles y reversibles. - Respetar SOLID y patrones adecuados,
evitando sobreingeniería. - En caso de duda sobre un comportamiento
peligroso, detenerse y consultar.

Al concluir: - Entregar resumen de cambios. - Indicar archivos
modificados/creados dentro del workspace. - Indicar comandos
reproducibles de build y tests. - Reportar pruebas que pasaron y que no
se pudieron ejecutar. - Entregar JAR con ruta exacta comprobada. -
Explicar instalación y desinstalación. - No declarar éxito sin evidencia
de build/test/arranque.

------------------------------------------------------------------------

# 11. Referencias técnicas iniciales

Estas fuentes se revisaron como orientación inicial. El agente debe
volver a consultarlas durante la implementación, comprobar que siguen
vigentes y complementarlas con fuentes oficiales/código de Minecraft de
la versión objetivo.

## Minecraft Java 26.4 y 26.4.1

-   Minecraft Java Edition 26.4 --- notas oficiales:
    https://www.minecraft.net/en-us/article/minecraft-java-edition-26-4
-   Minecraft Java Edition 26.4.1 --- notas oficiales:
    https://www.minecraft.net/pt-pt/article/minecraft-java-edition-26-4-1
-   Misode Generators (versiones, datos y formatos):
    https://misode.github.io/

## Fabric

-   Fabric Develop --- versions recomendadas, documentación y template
    generator: https://fabricmc.net/develop/
-   Fabric Template Mod Generator:
    https://fabricmc.net/develop/template/
-   Fabric API version 0.170.1+26.4.1 (verificar versión latest al
    momento de build):
    https://modrinth.com/mod/fabric-api/version/0.170.1%2B26.4.1
-   Fabric API changelog/releases:
    https://github.com/FabricMC/fabric-api/releases

## Datapack tooling

-   SpyglassMC Language Server: https://spyglassmc.com/
-   Misode Generators: https://misode.github.io/

## Comportamientos vanilla para orientar la investigación

-   Witch: https://minecraft.wiki/w/Witch
-   Healing: https://minecraft.wiki/w/Healing
-   Instant Damage: https://minecraft.wiki/w/Instant_Damage
-   Evoker: https://minecraft.wiki/w/Evoker
-   Vex: https://minecraft.wiki/w/Vex
-   Vindicator: https://minecraft.wiki/w/Vindicator
-   Pillager: https://minecraft.wiki/w/Pillager
-   Ravager: https://minecraft.wiki/w/Ravager

**Advertencia:** La wiki sirve como guía de comportamiento, no como
sustituto de la inspección del código y datos de la versión exacta. Las
páginas pueden describir versiones anteriores o contener secciones no
verificadas.

------------------------------------------------------------------------

# 12. Evento de defensa del asentamiento

**Documento de diseño preliminar**\
**Versión de trabajo:** 30 de diciembre de 2026

## 12.1 Estado del documento

Este documento recoge las características y decisiones conversadas para
el sistema de defensa activado por el jugador. Es una especificación
preliminar: los detalles que no se han acordado expresamente siguen
pendientes de investigación, diseño y validación en la versión exacta de
Minecraft Java objetivo.

El sistema de aparición natural de entidades en estructuras queda
expresamente fuera de este documento. Ese sistema se desarrollará por
separado.

La implementación inicial en código y los valores concretos elegidos para
las decisiones que seguían abiertas se recogen en la sección 12.12. Esos
valores son una primera propuesta validable en juego, no decisiones
definitivas de balance.

## 12.2 Concepto y alcance del sistema

La propuesta consiste en incorporar un evento defensivo para
asentamientos. Cuando el jugador detecta una amenaza y solicita ayuda
mediante un mecanismo válido, el asentamiento convoca una fuerza aliada
temporal que combate a los mobs hostiles.

La finalidad es que el evento se sienta como una extensión natural de
Minecraft:

- No debe parecer un sistema militar artificial con menús, rangos o
  comandos innecesarios.
- Debe aprovechar elementos y comportamientos reconocibles del juego.
- La fuerza defensiva no debe acompañar permanentemente al jugador.
- El evento no debe convertirse en una raid infinita ni en una fuente
  ilimitada de entidades, experiencia u objetos.
- La respuesta debe comenzar de forma moderada y escalar si la amenaza
  persiste o empeora.

El evento defensivo será independiente del sistema vanilla de raids
ominosas. No se ha decidido sustituir ni rediseñar las raids normales.

## 12.3 Activación: campana o cuerno de cabra

Se contemplan dos mecanismos alternativos de activación:

### A. Campana

El jugador hace sonar una campana perteneciente al asentamiento para
solicitar ayuda. La campana tiene sentido como señal local de alarma y
está asociada temáticamente con las aldeas.

### B. Cuerno de cabra

El jugador hace sonar un cuerno de cabra para solicitar ayuda. El cuerno
aporta una señal sonora más amplia y ambiental, adecuada para una ciudad
o asentamiento que llama a sus defensores.

### Notas importantes

- La propuesta es **campana O cuerno**, no exigir que se utilicen ambos
  juntos.
- Todavía no se ha decidido cuál será el mecanismo definitivo.
- Preliminarmente, cualquier variante de cuerno de cabra debe poder
  activar el evento. Más adelante, el usuario escuchará los sonidos y
  decidirá si se conserva cualquier cuerno o se limita la activación a
  una variante concreta.
- No se ha acordado que tocar varias veces el cuerno produzca más
  refuerzos ni que cambie la intensidad. Por ahora, un uso válido que
  cumpla las condiciones solicita el evento.
- La botella ominosa queda fuera de esta propuesta preliminar para evitar
  conflictos o interferencias con Bad Omen, Raid Omen y Trial Omen.

Minecraft Java cuenta con ocho variantes de cuerno de cabra:

- Ponder
- Sing
- Seek
- Feel
- Admire
- Call
- Yearn
- Dream

Las variantes Call y Seek se mencionaron inicialmente como candidatas por
su identidad sonora, pero no se ha tomado una decisión final sobre ellas.
Para la primera implementación o prueba de diseño, se propone aceptar
cualquier cuerno de cabra. La selección de un sonido concreto puede
hacerse después de escucharlos dentro del juego.

**Pendiente:**

- Verificar en la versión objetivo cómo detectar de forma fiable el uso
  de la campana y el instrumento/variante del cuerno.
- Comparar los sonidos de las ocho variantes en juego.
- Evaluar si campana y cuerno deben activar exactamente el mismo evento y
  bajo las mismas condiciones.

## 12.4 Condiciones del asentamiento y elegibilidad

La activación no debe funcionar en cualquier lugar del mundo, por
ejemplo, en una cueva alejada de una aldea.

La base principal para considerar que existe un asentamiento elegible
debe ser la relación entre aldeanos y camas reclamadas. La idea es que el
requisito mínimo pueda ser semejante al fundamento de una aldea de
granja: un aldeano vinculado a una cama, sin exigir necesariamente
muchas casas o una gran población.

Criterios preliminares:

- Debe existir al menos un aldeano vivo.
- Debe existir al menos una cama reclamada por un aldeano.
- El jugador debe encontrarse dentro de una distancia razonable del
  asentamiento.
- Debe existir una amenaza válida en el área que se defina.
- No debe haber ya otro evento defensivo activo para ese mismo
  asentamiento.
- Deben definirse límites de reutilización o cooldown para impedir
  activaciones continuas.

La campana puede ser el mecanismo de llamada, pero no se debe asumir que
una campana es el único elemento que define la existencia de la aldea.
La cama reclamada y el aldeano son el fundamento principal indicado por
el usuario.

**Puntos técnicos por investigar:**

- Cómo identificar aldeanos vivos y camas reclamadas en la versión
  objetivo.
- Cómo determinar si una cama pertenece al asentamiento asociado a la
  campana o a la posición de activación.
- Qué ocurre si el aldeano muere, pierde su cama o la cama deja de estar
  disponible.
- Si una campana debe estar vinculada a la aldea o si basta con que se
  encuentre dentro de su área reconocida.
- Cómo evitar que aldeas cercanas se mezclen o generen eventos
  duplicados.
- Qué radio o criterio espacial determina el área del asentamiento.

La definición exacta debe contrastarse con el funcionamiento real de
aldeas y POIs en la versión objetivo. No se debe asumir que una aldea
equivale simplemente a un conjunto de casas.

## 12.5 Amenazas y criterios para iniciar la defensa

El evento solo debe comenzar cuando exista una amenaza válida. No basta
con que el jugador toque la campana o use un cuerno en cualquier momento.

La lista inicial de amenazas debe priorizar mobs que son naturalmente
hostiles al jugador, sin provocación. Entre los ejemplos conversados se
encuentran:

- Zombis.
- Esqueletos.
- Creepers.
- Arañas.
- Slimes hostiles.

Se deben excluir inicialmente:

- Endermen.
- Mobs neutrales que solo atacan cuando el jugador los provoca.
- Entidades cuya hostilidad dependa de una provocación o circunstancia
  especial, salvo que se decida expresamente lo contrario.

Debe investigarse cómo tratar mobs añadidos por otros mods. No se debe
prometer compatibilidad universal: se evaluarán tags, categorías y
mecanismos de extensibilidad disponibles en la versión objetivo.

**Preguntas pendientes:**

- ¿La amenaza debe estar cerca de los aldeanos, dentro del área del
  asentamiento, cerca del jugador o cumplir una combinación de estas
  condiciones?
- ¿Se permite activar la defensa cuando el peligro se aproxima, aunque
  todavía no esté dentro del núcleo de la aldea?
- ¿Qué radio de detección se utilizará?
- ¿Cómo evitar que enemigos lejanos o encerrados generen una llamada de
  ayuda innecesaria?

## 12.6 Fuerza defensiva, entidades y comportamiento

La fuerza convocada no estará compuesta únicamente por illagers. Puede
incluir diferentes entidades aliadas que colaboran en la protección del
asentamiento.

### Entidades propuestas

#### Pillager

- Función principal: combate a distancia con ballesta.
- Puede formar parte de la respuesta inicial.

#### Vindicator

- Función principal: combate cuerpo a cuerpo.
- Puede formar parte de la respuesta inicial.

#### Evoker

- Refuerzo de mayor impacto, probablemente reservado para amenazas más
  importantes o prolongadas.
- Conserva su identidad y magia.
- Sus hechizos, fangs y Vexes deben dirigirse exclusivamente contra
  enemigos válidos.
- Los Vexes no deben atacar al jugador, aldeanos, golems ni aliados.

#### Witch

- Función de apoyo y combate mediante pociones.
- Debe utilizar pociones ofensivas contra enemigos y pociones de
  curación/regeneración cuando corresponda a aliados.
- Deben verificarse las interacciones de pociones con vivos y no muertos
  para evitar curar enemigos o dañar aliados.
- Debe conservar un comportamiento coherente y poder usar pociones sobre
  sí misma cuando corresponda.

#### Ravager

- Refuerzo pesado y excepcional.
- No debe aparecer en todas las llamadas.
- Debe comportarse como una bestia de combate aliada, sin atacar al
  jugador, aldeanos, golems ni otros aliados.

#### Iron Golem

- Puede ser convocado como refuerzo para proteger el asentamiento.
- Debe distinguirse de los golems que ya existían en la aldea.
- Los golems residentes no deben contabilizarse como entidades generadas
  por el evento.
- Debe evitarse duplicar o interferir indebidamente con el sistema
  natural de golems de la aldea.

#### Snow Golem

- Posible refuerzo de apoyo, condicionado a que el entorno sea apropiado,
  especialmente en zonas nevadas/frías.
- No debe generarse solo porque exista un bloque de nieve decorativo
  cerca.
- Deben verificarse temperatura, precipitación, agua y condiciones
  ambientales que puedan hacer que sobreviva.
- Su inclusión sigue pendiente de validación técnica y de balance.

### Reglas generales de alianza

- Las entidades convocadas no atacan al jugador, aldeanos, Iron Golems,
  Snow Golems ni otros aliados.
- La represalia por un ataque del jugador a un aliado debe ser
  individual: solo la entidad golpeada puede responder contra ese
  jugador; no debe provocar una agresión grupal ni una alerta general.
- La agresión de Evokers, Witches y Ravagers debe equilibrarse por su
  poder.
- Los aliados priorizan amenazas válidas y no persiguen enemigos a
  distancias absurdas.
- Deben proteger el área y los habitantes del asentamiento, no abandonar
  la defensa para perseguir objetivos lejanos.

### Procedencia

Las entidades creadas para este evento deben poder distinguirse de
entidades naturales o preexistentes. Conceptualmente, deben quedar
asociadas al evento y al asentamiento que las convocó. Los nombres de
campos o mecanismos internos se decidirán después de investigar la
arquitectura.

## 12.7 Escalado, vigilancia, retirada y límites

La defensa debe comenzar con una fuerza pequeña. Si la amenaza persiste o
se intensifica, el sistema puede incorporar refuerzos gradualmente.

El escalado no debe depender únicamente del número de enemigos. Debe
evaluarse una combinación de factores:

- Duración de la amenaza.
- Cantidad de enemigos válidos que siguen presentes.
- Proximidad de los enemigos al asentamiento y a sus habitantes.
- Peligro real que representan.
- Estado y cantidad de defensores que siguen activos.
- Límite máximo de entidades convocadas.

### Etapas conceptuales

#### Etapa inicial --- Respuesta pequeña

- Se convoca un grupo reducido.
- Puede incluir Pillagers y/o Vindicators.
- Puede contemplar apoyo de Iron Golem, según las reglas de composición
  que se definan.

#### Etapa de refuerzos

- Si la amenaza persiste o empeora, se amplía la fuerza.
- Puede incluir más combatientes y entidades de apoyo.
- Evokers, Witches y Ravagers deben ser más restringidos por su poder.
- Iron Golems y Snow Golems pueden incorporarse según el nivel de
  amenaza y las condiciones del entorno.

#### Límite

- El evento no debe producir refuerzos infinitos.
- Debe existir un máximo de entidades y reglas para evitar acumulación.
- No se han fijado todavía cantidades, intervalos, radios ni niveles
  numéricos.

### Vigilancia

- Cuando no queden amenazas válidas, el evento no debe terminar
  instantáneamente.
- Debe existir un periodo de vigilancia para comprobar que la zona
  continúa segura.
- Si aparece otra amenaza durante ese periodo, la defensa puede
  reanudarse.

### Retirada

- Si la zona permanece tranquila durante el periodo definido, comienza la
  retirada.
- Se prefiere una retirada natural y legible, por ejemplo, que los
  defensores dejen de buscar enemigos y regresen o se alejen del
  asentamiento.
- No se debe recurrir a desapariciones repentinas si puede implementarse
  un comportamiento de regreso estable.
- La retirada concreta y el destino de las entidades quedan pendientes de
  diseño y validación.

### Cooldown y reutilización

- Debe definirse un periodo o condición que impida activar el evento
  continuamente.
- Debe aclararse cuándo el asentamiento vuelve a ser elegible para
  solicitar ayuda.
- No se han decidido valores concretos.

## 12.8 Separación respecto del sistema de spawn natural

Este documento NO cubre el sistema de aparición natural de Pillagers,
Vindicators u otras entidades en estructuras.

Ese otro sistema se desarrollará por separado y puede incluir puntos de
aparición definidos al generar estructuras, patrullas o generación
periódica similar a la de los Pillager Outposts.

La separación debe mantenerse tanto en el diseño como en la
implementación:

- Las entidades convocadas pertenecen a un evento defensivo temporal.
- Se asocian al asentamiento y al evento que las creó.
- Se contabilizan en los límites de refuerzos de ese evento.
- No se reponen mediante puntos de spawn naturales.
- Se retiran al finalizar el evento, según las reglas definidas.
- Las entidades de spawn natural no deben contarse como refuerzos del
  evento ni ser retiradas por su finalización.

## 12.9 Compatibilidad y restricciones

- La botella ominosa no forma parte de esta propuesta preliminar.
- Deben preservarse Bad Omen, Raid Omen y Trial Omen; no se deben alterar
  accidentalmente.
- El evento defensivo debe coexistir con las raids vanilla, salvo que en
  una decisión futura se acuerde expresamente otra cosa.
- Deben evitarse daños a jugadores, aldeanos, golems y aliados por
  ataques, fangs, Vexes o pociones.
- Debe evitarse que los aliados abandonen el área protegida o persigan
  enemigos indefinidamente.
- Deben existir límites para evitar granjas de experiencia/objetos,
  duplicación de entidades y activaciones abusivas.
- Debe probarse la persistencia del evento al descargar chunks, guardar/
  salir y volver a entrar al mundo.
- La compatibilidad con mobs de otros mods debe diseñarse con
  extensibilidad razonable, sin prometer que cualquier mob modificado
  será reconocido automáticamente.

## 12.10 Trabajo de investigación y subagents

El agente principal coordina la investigación y consolida resultados. Los
subagents investigan áreas delimitadas; no deben modificar
simultáneamente la misma especificación ni asumir APIs, métodos, eventos
o tags no verificados.

### Subagent 1 --- Vanilla mechanics researcher

- Investigar aldeas, aldeanos, camas reclamadas, campanas y POIs en la
  versión objetivo.
- Verificar la detección del uso de campanas y cuernos.
- Verificar las ocho variantes de cuerno y sus identificadores/sonidos.
- Investigar raids vanilla, objetivos de mobs y comportamiento de golems.
- Citar código y documentación correspondientes a la versión exacta.

### Subagent 2 --- Gameplay & balance designer

- Comparar campana y cuerno como mecanismos de activación.
- Evaluar preliminarmente cualquier cuerno de cabra; no limitarse a Call
  y Seek.
- Diseñar condiciones de elegibilidad, radio, amenaza y escalado.
- Proponer composiciones por etapa y límites de entidades.
- Evaluar cuándo conviene convocar Iron Golems y Snow Golems.
- Diseñar vigilancia, retirada y cooldown sin convertir el evento en una
  raid interminable.

### Subagent 3 --- Architecture researcher

- Investigar cómo implementar un evento defensivo separado de las raids
  ominosas vanilla.
- Evaluar la detección de uso de campana/cuerno.
- Proponer cómo asociar entidades a un evento y asentamiento.
- Investigar persistencia y recuperación del estado del evento tras
  descarga de chunks o reinicio.
- Mantener separado este sistema de los puntos de spawn naturales de
  estructuras.
- Verificar toda API y mecanismo contra la versión objetivo.

### Subagent 4 --- Independent critic / QA

- Buscar exploits, duplicación de eventos, acumulación de entidades y
  granjas de drops/experiencia.
- Probar asentamientos mínimos con un aldeano y una cama reclamada.
- Probar muerte de aldeanos, pérdida de camas y campanas no vinculadas.
- Probar amenazas que aparecen durante la vigilancia.
- Probar descarga de chunks, desconexión y reentrada.
- Revisar daños accidentales a aliados, aldeanos y jugadores.
- Revisar coexistencia con raids vanilla y otros mods.

El agente principal debe distinguir claramente:

- Hechos verificados en la versión objetivo.
- Hipótesis técnicas pendientes.
- Propuestas de diseño.
- Decisiones acordadas.
- Decisiones que siguen abiertas.

## 12.11 Decisiones acordadas y pendientes

### Acordado como dirección de diseño

- El alcance actual es únicamente el evento defensivo activado.
- El sistema de spawn natural de estructuras queda separado y fuera de
  este documento.
- La botella ominosa queda fuera de la propuesta preliminar.
- Los mecanismos candidatos son campana O cuerno de cabra; no se exige
  usar ambos.
- Preliminarmente, cualquier variante de cuerno de cabra puede activar
  el evento.
- El asentamiento debe basarse principalmente en aldeano vivo y cama
  reclamada.
- La activación requiere una amenaza válida; no debe funcionar en
  cualquier lugar.
- La fuerza comienza pequeña y puede crecer de forma limitada si la
  amenaza persiste o empeora.
- La fuerza puede incluir illagers aliados, Iron Golems y, si el ambiente
  es apropiado, Snow Golems.
- El evento debe tener vigilancia y retirada, no durar indefinidamente.

### Pendiente de definición y validación

- Elección final entre campana y cuerno.
- Si finalmente se aceptan todas las variantes de cuerno o se selecciona
  una o varias.
- Reglas exactas para identificar el asentamiento.
- Número mínimo de aldeanos y camas, si se exige algo más que uno.
- Radio de activación y zona protegida.
- Lista final de amenazas válidas y soporte de mobs de otros mods.
- Composición y cantidades de cada etapa.
- Criterios y tiempos del escalado.
- Límites máximos de refuerzos.
- Frecuencia de Iron Golems y condiciones de Snow Golems.
- Duración de vigilancia, retirada y cooldown.
- Comportamiento si mueren los aldeanos o se pierde la cama.
- Detalles técnicos de persistencia y compatibilidad.

## 12.12 Implementación inicial y valores concretos

Esta sección documenta la primera implementación en código del evento. Los
valores son parámetros iniciales de diseño, pendientes de validación en
juego; no cambian las decisiones acordadas de 12.11 ni convierten en
cerradas las preguntas pendientes.

### Estado

- Implementado en código y compilado con `javac` contra los jars de
  Minecraft 26.4.1 / Fabric API 0.170.1+26.4.1.
- Pendiente de compilación con Gradle y prueba en un mundo nuevo por parte
  de la persona (el agente no ejecuta builds en este entorno).

### Activación (12.3)

- **Campana:** se engancha el retorno verdadero de
  `BellBlock.attemptToRing(Entity, Level, BlockPos, Direction)`. Solo
  cuenta si la entidad que hace sonar la campana es un `ServerPlayer` y el
  sonido se ha producido realmente en el servidor.
- **Cuerno de cabra:** se engancha el inicio de
  `InstrumentItem.use(Level, Player, InteractionHand)` en el servidor. Se
  acepta cualquier objeto con `DataComponents.INSTRUMENT` (las ocho
  variantes actuales: Ponder, Sing, Seek, Feel, Admire, Call, Yearn,
  Dream).
- Un uso válido solo inicia el evento si se cumplen todas las condiciones
  siguientes (si falta alguna, no se inicia y se registra el motivo en
  `latest.log`).
- Tocar varias veces la campana o el cuerno mientras hay un evento activo
  o cooldown no produce refuerzos ni reinicia el evento.
- La botella ominosa no se engancha ni modifica; Bad Omen, Raid Omen y
  Trial Omen no se tocan.

### Asentamiento y elegibilidad (12.4)

- **Radio de búsqueda alrededor del punto de activación:** 64 bloques
  horizontales.
- **Aldeano válido:** aldeano vivo con memoria `HOME` cuyo `GlobalPos`
  pertenece a la misma dimensión y cuya cama sigue siendo un `BedBlock`
  dentro de esos 64 bloques.
- **Centro del asentamiento:** media de las posiciones de los aldeanos
  elegibles (coordenadas enteras). Con un solo aldeano y una cama
  reclamada ya hay asentamiento válido.
- **Distancia del jugador:** debe estar a 64 bloques o menos del centro
  (distancia euclídea).
- **Radio de retención durante el evento:** 96 bloques alrededor del
  centro para seguir encontrando aldeanos elegibles. Si dejan de existir
  aldeanos elegibles, el evento pasa a retirada.
- **Duplicados:** no se inicia un evento si existe otro evento a 96
  bloques o menos (distancia horizontal) del centro, ni si hay un
  cooldown vigente a 96 bloques o menos.
- **Cooldown:** 6000 ticks (5 minutos) desde el final del evento, medido
  con el tiempo de juego de la dimensión.
- **Muerte de aldeanos o pérdida de cama:** si ya no queda ningún aldeano
  elegible, se inicia la retirada; los defensores ya convocados no se
  eliminan de golpe.

### Amenazas válidas (12.5)

- Se usa la misma regla que la IA aliada:
  `AlliedHostilityRules.isHostileMonster`. Incluye `Enemy` (zombis,
  esqueletos, creepers, arañas, slimes, ahogados, etc.) y excluye
  `AlliedUnit`, `Raider`, `NeutralMob` (endermen, piglins, zombificados,
  hoglins, etc.) y Endermen.
- **Al activar:** amenaza a 40 bloques horizontales y 16 verticales del
  centro, que además esté a 20 bloques o menos del centro o a 32 bloques o
  menos de algún aldeano elegible. Así no basta un enemigo lejano o
  encerrado fuera del núcleo.
- **Durante el evento:** radio de 56 bloques horizontales y 24 verticales
  del centro, con la misma condición de cercanía al centro (32) o a un
  aldeano (40). Las amenazas se recalculan una vez por segundo.
- La lista es abierta a mobs de otros mods que implementen `Enemy` sin
  `NeutralMob`; no se promete compatibilidad con todos los mobs
  modificados.

### Fuerza, etapas y límites (12.6 y 12.7)

- **Puntuación de amenaza:** número de amenazas válidas + 1 por cada
  Creeper + 2 por cada amenaza con vida máxima de 60 o más.
- **Etapa 1 (inicial):** 2 Pillagers + 1 Vindicator.
- **Etapa 2:** se alcanza si persiste la amenaza 600 ticks desde el
  inicio de la etapa o si la puntuación es 5 o más. Convoca 1 Vindicator,
  1 Witch y 1 Pillager; además 1 Iron Golem si la puntuación es 4 o más y
  no hay ningún Iron Golem vivo a 40 bloques o menos del centro (los
  golems residentes no se cuentan como del evento).
- **Etapa 3:** se alcanza si persiste la amenaza 900 ticks desde el inicio
  de la etapa 2 o si la puntuación es 9 o más. Convoca 1 Evoker; además
  Ravager solo si la puntuación es 10 o más y con probabilidad 0.35, como
  máximo una vez por evento. Un Snow Golem solo si el bioma del centro
  tiene precipitación y temperatura base de 0.15 o menos (no se usa la
  nieve decorativa como criterio).
- **Límite total:** máximo 10 entidades convocadas por evento, contando
  todas las etapas. Las etapas solo avanzan hacia delante una vez por
  evento; no hay reposición continua de bajas.
- **Aparición:** anillo de 6 a 18 bloques alrededor del centro, sobre
  suelo sólido con dos bloques de aire y sin fluido, a ±16 bloques
  verticales del centro, en chunk cargado y a 6 bloques o más de cualquier
  amenaza; hasta 32 intentos por entidad. Se usa
  `EntityType.spawn(..., EntitySpawnReason.EVENT)`; los defensores tienen
  `setPersistenceRequired()`.
- **Comportamiento:** los defensores usan los goals aliados de Fase 1B
  (objetivos solo contra monstruos hostiles, retaliación individual contra
  jugador, sin cascada). El Snow Golem se ha convertido en `AlliedUnit`
  para que no ataque a aliados. La Witch aplica su tabla contextual de
  pociones y el Evoker/Ravager sus reglas de fangs, Vexes, rugido,
  destrucción de bloques y farmland.
- **Límite de persecución:** los defensores convocados por el evento no
  adquieren ni conservan objetivos a más de 64 bloques del centro del
  asentamiento.

### Fases, vigilancia y retirada

- **ACTIVE:** hay amenazas válidas; se recuerda el último tick con
  amenaza y se evalúa el escalado.
- **VIGILANCE:** al quedarse sin amenazas se pasa a vigilancia durante
  600 ticks (30 segundos). Si aparece una amenaza durante ese periodo, se
  vuelve a ACTIVE sin reiniciar las etapas ya alcanzadas.
- **RETREAT:** se inicia al agotar la vigilancia, al llegar a 7200 ticks
  (6 minutos) de evento o al perder el asentamiento elegible. Se marca a
  los defensores con la etiqueta de retirada, dejan de buscar objetivos
  y se alejan del centro con un goal de movimiento propio; se eliminan al
  superar 32 bloques del centro o al agotarse 600 ticks de retirada. Si
  quedan defensores en chunks descargados, el evento se cierra como
  máximo a los 1200 ticks de retirada y las entidades con etiqueta de un
  evento ya inexistente se descartan cuando su chunk vuelve a cargarse.
- El fin del evento inicia el cooldown de 6000 ticks.

### Persistencia y procedencia (12.6, 12.8 y 12.9)

- Estado guardado por dimensión con `SavedData` en
  `data/<namespace>/settlement_defense.dat` (identificador
  `datapackmobs:settlement_defense`). Guarda eventos (UUID, centro,
  fase, etapa, tiempos, total convocado, si se intentó Ravager y lista de
  defensores con UUID, tipo y última posición conocida por chunk) y
  cooldowns.
- Etiquetas de entidad (persisten en NBT):
  - `datapackmobs_defense_event:<uuid-del-evento>`
  - `datapackmobs_defense_center:<x>:<y>:<z>`
  - `datapackmobs_defense_retreat` (solo durante la retirada)
- Solo los UUID registrados en el evento cuentan para el límite y para la
  retirada. Las entidades naturales o preexistentes, incluidos los Iron
  Golems residentes, no llevan estas etiquetas y no se contabilizan ni se
  retiran al terminar el evento.
- La lista de defensores se resuelve por UUID en cada tick de evento. Si
  el chunk de la última posición conocida está cargado y la entidad ya no
  existe, se descarta el registro (murió o fue eliminada). Si el chunk no
  está cargado, el registro se conserva para que el evento sobreviva a la
  descarga de chunks y a guardar/recargar la partida.
- Al terminar un evento, las entidades cargadas que aún conserven su
  etiqueta de evento se eliminan como red de seguridad.
- No se modifican loot tables, experiencia ni drops de las entidades
  convocadas. El límite de 10 entidades por evento y el cooldown de 5
  minutos acotan la acumulación y el posible farmeo; si en las pruebas se
  detecta abuso, se revisará en una decisión posterior.
- No se modifican las raids vanilla ni sus condiciones de activación.

### Pendiente tras esta implementación

- Compilar con Gradle, instalar el JAR y probar en un mundo nuevo todos
  los casos de 12.9 y 12.10: campana y cada cuerno, asentamiento mínimo,
  amenaza ausente/lejana, etapas, vigilancia con reaparición de amenaza,
  retirada, cooldown, descarga de chunks, guardar/salir/entrar, muerte de
  aldeanos, pérdida de cama, coexistencia con raid vanilla, daño
  incidental entre aliados y balance de composiciones/radios/tiempos.
- Validar en juego los enganches de mixin de `BellBlock` e
  `InstrumentItem` y el `SnowGolemMixin` (el agente no puede ejecutar el
  cliente).
- Decidir si se limita el cuerno a variantes concretas, si se ajustan
  probabilidades/etapas y si las entidades convocadas deben dar o no
  drops/experiencia.

**Fin del documento de diseño preliminar del evento de defensa.**

--------------------------------------------------------------------------------

# 13. Especificación completa de comportamiento implementado

Esta sección documenta exhaustivamente todo el comportamiento del mod
`datapack_mobs` para Minecraft 26.4.1 (Fabric), incluyendo la Fase 1B
(comportamiento de combate aliado), la Fase 2 (evento de defensa del
asentamiento) y los añadidos posteriores (monstruos atacan a aliados,
conversión de zombie, aldeanos escondiéndose, respawn agresivo).

## 13.1 Entidades afectadas y su rol

| Entidad | Rol en el mod | ¿Ataca a jugador? | ¿Ataca a aldeanos? | ¿Ataca a monstruos? | ¿Ataca a aliados? |
|---------|--------------|-------------------|--------------------|---------------------|-------------------|
| Pillager | Combate a distancia (ballesta) | No | No | Sí (solo monstruos hostiles) | No |
| Vindicator | Combate cuerpo a cuerpo (hacha) | No | No | Sí (solo monstruos hostiles) | No |
| Evoker | Magia, fangs, invoca Vexes | No | No | Sí (fangs vs monstruos) | No |
| Witch | Soporte con pociones, ataque a distancia | No | No | Sí (pociones ofensivas) | No (cura aliados) |
| Ravager | Bestia de combate, carga, rugido | No | No | Sí (rugido vs monstruos) | No |
| Vex (invocado por Evoker aliado) | Apoyo aéreo | No | No | Sí (solo monstruos) | No |
| Snow Golem (aliado) | Apoyo a distancia (bolas de nieve) | No | No | Sí (solo monstruos) | No |
| Iron Golem (convocado por evento) | Tanque, combate cuerpo a cuerpo | No | No | Sí (sino que monstruos) | No |
| Iron Golem (residente de aldea) | Defensa vanilla | No | No | Sí | No (no ataca aliados) |

**Regla central:** Ninguna entidad aliada ataca al jugador, a aldeanos, a
Iron Golems residentes ni a otras unidades aliadas. Solo atacan a
monstruos hostiles naturales (Zombie, Skeleton, Creeper, Spider, Slime,
Drowned, Husk, Stray, etc.) que implementen `Enemy` sin ser `NeutralMob`,
sin ser `AlliedUnit`, `Raider` o `Enderman`.

## 13.2 Fase 1B — Comportamiento de combate aliado

### 13.2.1 Reglas de hostilidad y provocación

- **Provocación individual:** Si un jugador golpea una unidad aliada,
  solo esa unidad responde contra ese jugador. No hay cascada ni alerta
  grupal. Solo Pillager, Vindicator y Witch responden a jugadores
  (ventana de 100 ticks, cooldown de 200 ticks). Evoker y Ravager no
  persiguen a jugadores.
- **Contra monstruos:** Cualquier unidad aliada responde inmediatamente
  a un monstruo que la ataque.
- **Contra aldeanos:** Las unidades aliadas nunca atacan a aldeanos, ni
  siquiera si un jugador golpea a un aldeano cerca de ellas.
- **Vexes:** Los Vexes invocados por un Evoker aliado copian solo
  objetivos de monstruos hostiles válidos. Nunca atacan a jugadores,
  aldeanos, golems ni otros aliados.
- **Fangs de Evoker:** Solo dañan a monstruos hostiles válidos. Nunca
  dañan a jugadores, aldeanos, golems ni aliados.

### 13.2.2 Witch — tabla de decisiones de pociones

La Witch actúa como unidad de soporte y ataque con lógica contextual:

| Situación | Poción | Efecto |
|-----------|--------|--------|
| Aliado herido ≤ 4 vida | Healing (Instant Health) | Cura inmediata al aliado |
| Aliado herido > 4 vida, sin Regeneration | Regeneration | Cura sostenida al aliado |
| Enemigo no muerto (Zombie, Skeleton, etc.) | Healing | Daña al no muerto (inverso) |
| Enemigo vivo a distancia (≥ 8 bloques) | Slowness | Frena al enemigo |
| Enemigo vivo sano (≥ 8 vida) | Poison | Daño sobre tiempo (hasta 1 vida) |
| Enemigo vivo cuerpo a cuerpo (≤ 3 bloques) | Weakness (25% probabilidad) | Reduce daño del enemigo |
| Enemigo vivo restante | Harming (Instant Damage) | Daño directo al enemigo |
| Jugador que provoca (respuesta limitada) | Slowness o Weakness | Debuff sin daño directo |

**Seguridad:** La Witch nunca cura a enemigos con pociones de daño ni daña
a aliados con pociones de curación. Comprueba entidades dentro del rango
de salpicado (4.0 bloques + margen 0.5) antes de lanzar cualquier poción
ofensiva. La auto-curación vanilla de `aiStep` se conserva.

### 13.2.3 Ravager — comportamiento seguro

- El rugido (roar) solo daña y empuja a monstruos hostiles válidos, nunca
  a jugadores, aldeanos, golems ni aliados.
- No destruye hojas ni bloques al colisionar (se desactiva la destrucción
  de farmland y estructuras en el alcance inicial).
- No ataca a jugadores, aldeanos ni Iron Golems.

### 13.2.4 Protección de entidades aliadas

- **Villagers:** Dejan de detectar a unidades aliadas como hostiles
  (`VillagerHostilesSensor`). Siguen huyendo de zombis, esqueletos y
  otros monstruos reales.
- **Iron Golems:** No atacan a unidades aliadas (`canAttack` y `doPush`
  filtrados). Siguen atacando a monstruos hostiles.
- **Snow Golems:** Se convierten en `AlliedUnit`. Usan `AlliedTargetGoal`
  (solo atacan monstruos hostiles válidos). No atacan a jugadores ni
  aliados.
- **Farmland:** Las unidades aliadas (incluido Ravager) no convierten
  farmland en tierra al pisarla.

## 13.3 Fase 2 — Evento de defensa del asentamiento

### 13.3.1 Activación

- **Mecanismos:** Campana (`BellBlock.attemptToRing`) o cualquier cuerno
  de cabra (`InstrumentItem.use` con `DataComponents.INSTRUMENT` — las 8
  variantes: Ponder, Sing, Seek, Feel, Admire, Call, Yearn, Dream).
- **Requisitos:**
  1. Al menos un aldeano vivo con memoria `HOME` cuya cama sea un
     `BedBlock` dentro de 64 bloques del punto de activación.
  2. El jugador debe estar a ≤ 64 bloques del centro del asentamiento.
  3. Debe existir al menos una amenaza válida (monstruo hostil) a 40
     bloques horizontales / 16 verticales del centro, y a ≤ 20 bloques
     del centro o ≤ 32 bloques de algún aldeano elegible.
  4. No debe haber otro evento activo a ≤ 96 bloques del centro.
  5. No debe haber cooldown vigente (6000 ticks = 5 minutos).
- **Botella ominosa:** No se toca. Bad Omen, Raid Omen y Trial Omen
  permanecen intactos. El evento es independiente de las raids vanilla.

### 13.3.2 Composición por etapas

| Etapa | Composición | Condición de avance |
|-------|-------------|---------------------|
| Etapa | Nombre | Composición | Límites de Evokers | Condición de avance |
|-------|--------|-------------|-------------------|---------------------|
| 1 | Oleada pequeña | 2× Pillager + 1× Vindicator | **0 Evokers** (sin invocadores, sin Ravagers) | Inicio del evento |
| 2 | Oleada media | 1× Vindicator + 1× Witch + 1× Pillager + 1× Iron Golem (si score ≥ 4 y no hay golem residente a 40 bloques) + Ravager montado 15% (si score ≥ 4) | **Máximo 1 Evoker** por oleada | 600 ticks en etapa 1, o score de amenaza ≥ 5 |
| 3 | Oleada grande | 1× Evoker inicial + más por auto-respawn + Ravager montado 35% (score ≥ 10, 1 vez por evento) + 1× Snow Golem (bioma frío con precipitación) | **Máximo 3 Evokers** por oleada | 900 ticks en etapa 2, o score de amenaza ≥ 9 |

- **Puntuación de amenaza:** Nº de amenazas + 1 por Creeper + 2 por cada
  amenaza con vida máxima ≥ 60.
- **Límite total:** Máximo 10 entidades spawnadas por evento (todas las
  etapas combinadas). No hay reposición infinita más allá de este tope
  basado en entidades **vivas concurrentes**.
- **Aparición:** Anillo de 6–18 bloques alrededor del centro, suelo
  sólido con 2 bloques de aire, sin fluidos, ±16 bloques verticales,
  chunk cargado, a ≥ 6 bloques de cualquier amenaza. Hasta 32 intentos
  por entidad. `EntitySpawnReason.EVENT`, `setPersistenceRequired()`.

### 13.3.3 Fases del evento

| Fase | Descripción | Transición |
|------|-------------|------------|
| ACTIVE | Hay amenazas válidas; se evalúa escalado y respawn. | → VIGILANCE si no hay amenazas |
| VIGILANCE | 600 ticks sin amenazas. Si reaparece una amenaza, vuelve a ACTIVE. | → RETREAT tras 600 ticks |
| RETREAT | Defensores se alejan del centro (goal de retirada). Se eliminan a 32 bloques o tras 600 ticks. | → Evento terminado tras 1200 ticks o sin defensores |

- **Duración máxima:** 7200 ticks (6 minutos). Luego pasa a RETREAT.
- **Cooldown:** 6000 ticks (5 minutos) desde el final, por centro de
  asentamiento (radio 96 bloques).

### 13.3.4 Sistema de recarga (dos formas)

El evento se rellena de dos formas distintas:

1. **Auto-respawn automático:** Cuando el sistema detecta que quedan **2 o menos defensores vivos** y aún hay amenazas presentes, genera una oleada de refuerzo (2 defensores en etapa 1, 3 en etapas 2 y 3). Esto no ocurre uno a uno para igualar amenazas, sino por oleadas completas.

2. **Refill manual:** Cuando el jugador toca la campana o el cuerno de cabra mientras hay un evento activo, se rellena **un solo defensor por toque**, con un **cooldown de 100 ticks** entre toques (se aplica igual a campana y cuerno). No se reinicia el evento ni las etapas. Si el asentamiento ya tiene 10 defensores vivos, no se puede refill. Si está en cooldown, se deniega con el tiempo restante.

Si mueren todos los defensores pero aún hay amenazas y queda cupo (< 10 vivos), el evento **no termina**; se regenera automáticamente.

### 13.3.5 Bossbar

- Se muestra una bossbar "Defensa del asentamiento - defensores: X" a
  jugadores cercanos (≤ 80 bloques del centro).
- El progreso refleja la proporción de defensores vivos respecto al
  esperado por etapa.
- Se elimina al terminar el evento.

### 13.3.6 Montado de Pillagers sobre Ravagers (jockey)

Desde la **etapa 2** en adelante, cuando se genera un Ravager, **siempre** (100% de probabilidad) va montado por un Pillager con ballesta (comportamiento de "jockey" similar a las raids vanilla). El Pillager montado:

- Es una entidad aliada (implementa `AlliedIllager`).
- No ataca al Ravager que lo monta ni a otros aliados.
- Ataca a monstruos hostiles con su ballesta mientras está montado.
- Si el Ravager muere, el Pillager continúa luchando por su cuenta.

Esta combinación hace que las oleadas sean significativamente más peligrosas y variadas. El Ravager excepcional aparece solo cuando el score es ≥ 10 (una sola vez por evento en etapa 3, o con 15% de probabilidad en etapa 2 si score ≥ 4).

### 13.3.7 Persistencia

- `SavedData` por dimensión con id `datapackmobs:settlement_defense`.
- Guarda eventos (UUID, centro, fase, etapa, tiempos, total spawnado,
  Ravager intentado, lista de defensores con UUID/tipo/última posición)
  y cooldowns.
- Etiquetas de entidad (persisten en NBT):
  - `datapackmobs_defense_event:<uuid>`
  - `datapackmobs_defense_center:<x>:<y>:<z>`
  - `datapackmobs_defense_retreat` (durante retirada)
  - `datapackmobs_defense_hiding` (aldeanos escondidos)
- Sobrevive a descarga de chunks y guardar/salir/entrar.
- Entidades con etiqueta de evento extinguido se descartan cuando su
  chunk vuelve a cargarse.

## 13.4 Añadidos: Monstruos atacan a unidades aliadas

- **Zombies, esqueletos, creepers, arañas, slimes** (y en general todos
  los `Monster` que no sean `AlliedUnit`) ahora tienen un objetivo de
  targeting (`AlliedUnitTargetGoal`) que busca y ataca a unidades
  aliadas (Pillager, Vindicator, Evoker, Witch, Ravager, SnowGolem, Vex),
  igual que atacan a aldeanos.
- Las unidades aliadas se defienden entre sí: si un monstruo ataca a un
  aliado, los aliados y Iron Golems cercanos (máximo 4, radio 16 bloques)
  adquieren al atacante como objetivo (`DefenseAlliesSupport` vía
  `ServerLivingEntityEvents.AFTER_DAMAGE`).
- Esta respuesta es solo contra monstruos, nunca contra jugadores, y no
  se propaga en cascada.

## 13.5 Añadidos: Conversión de zombie

- Cuando un **Zombie normal** (no aliado) mata a un aldeano o a una
  unidad aliada (Pillager, Vindicator, Evoker, Witch, etc.), la víctima
  se convierte en un **Zombie Villager** en la misma posición.
- **Equipamiento del Zombie Villager según el tipo de víctima:**
  - Pillager → Zombie Villager con **ballesta** (mano principal)
  - Vindicator → Zombie Villager con **hacha de hierro** (mano principal)
  - Evoker, Witch y otros → Zombie Villager sin equipamiento adicional
- Los zombies aliados del evento de defensa **no** convierten a sus
  víctimas.
- Implementado vía `ServerLivingEntityEvents.AFTER_DEATH`.

## 13.6 Añadidos: Aldeanos escondiéndose

- Cuando el evento de defensa entra en fase **ACTIVE** (hay amenazas
  válidas), todos los aldeanos elegibles del asentamiento reciben la
  etiqueta `datapackmobs_defense_hiding`.
- Los aldeanos escondidos:
  1. Se mueven hacia su cama reclamada (memoria `HOME`) y se quedan
     cerca de ella (dentro de 3 bloques).
  2. **No huyen** de monstruos mientras están escondidos
     (`VillagerHostilesSensor.isMatchingEntity` retorna false para el
     owner con tag HIDING).
  3. No se acuestan a dormir; simplemente permanecen en su casa.
- Cuando el evento termina (pasa a VIGILANCE, RETREAT, o se elimina),
  se quita la etiqueta y los aldeanos vuelven a su comportamiento normal.
- Esto evita que los aldeanos mueran durante el ataque al mantenerse
  dentro de sus casas.

## 13.7 Mixins registrados

| Mixin | Clase objetivo | Propósito |
|-------|---------------|-----------|
| `MobAccessor` | `Mob` | Expone `targetSelector` y `goalSelector` vía `@Accessor` |
| `MobMixin` | `Mob` | Filtra `setTarget`/`getTarget`; evita objetivos protegidos/neutrales; aplica restricciones de retirada y leash |
| `EntityMixin` | `Entity` | `AlliedUnit` considera a otros `AlliedUnit` como aliados (`considersEntityAsAlly`) |
| `PillagerMixin` | `Pillager` | Reemplaza goals vanilla por `AlliedGoals` |
| `VindicatorMixin` | `Vindicator` | Idem |
| `EvokerMixin` | `Evoker` | Idem |
| `WitchMixin` | `Witch` | Reemplaza `performRangedAttack` con tabla contextual; añade `AlliedHealAllyGoal` |
| `RavagerMixin` | `Ravager` | Reemplaza goals; filtra rugido a monstruos; evita destrucción de bloques |
| `VexMixin` | `Vex` | `AlliedUnit`; `AlliedVexCopyOwnerTargetGoal` + `AlliedTargetGoal` |
| `EvokerFangsMixin` | `EvokerFangs` | Fangs solo dañan monstruos hostiles válidos |
| `IronGolemMixin` | `IronGolem` | No ataca a `AlliedUnit` (`canAttack`/`doPush`) |
| `SnowGolemMixin` | `SnowGolem` | Se convierte en `AlliedUnit`; solo `AlliedTargetGoal` |
| `VillagerHostilesSensorMixin` | `VillagerHostilesSensor` | Aldeanos no detectan aliados ni se esconden como hostiles |
| `VillagerHidingMixin` | `Mob` | Añade `AlliedVillagerHidingGoal` a aldeanos |
| `FarmlandBlockMixin` | `FarmlandBlock` | Unidades aliadas no pisotean farmland |
| `BellBlockMixin` | `BellBlock` | Hook de activación del evento de defensa |
| `InstrumentItemMixin` | `InstrumentItem` | Hook de activación por cuerno de cabra |

## 13.8 Goals de IA

| Goal | Prioridad | Propósito |
|------|-----------|-----------|
| `AlliedDefendAllyGoal` | 0 (target) | Unidad se une a la pelea cuando un aliado cercano es atacado por un monstruo |
| `AlliedRetaliationGoal` | 1 (target) | Respuesta individual al jugador que golpeó (100 ticks ventana, 200 cooldown) |
| `AlliedHealAllyGoal` | 2 (target, solo Witch) | Busca aliados heridos para curar con pociones |
| `AlliedTargetGoal` | 3 (target) | Busca y mantiene solo monstruos hostiles válidos como objetivo |
| `AlliedUnitTargetGoal` | 4 (target, monstruos) | Monstruos hostiles atacan a unidades aliadas |
| `AlliedVillagerHidingGoal` | 5 (move, aldeanos) | Aldeano se mueve a su cama y se esconde durante la defensa |
| `AlliedRetreatGoal` | 0 (move, defensores) | Defensores se alejan del centro durante la retirada del evento |

## 13.8 Eventos registrados

| Evento | Origen | Propósito |
|--------|--------|-----------|
| `ServerTickEvents.END_LEVEL_TICK` | `DatapackMobsMod` | Tick del evento de defensa (una vez por segundo) |
| `ServerLivingEntityEvents.AFTER_DAMAGE` | `DefenseAlliesSupport` | Aliados defienden a aliados/aldeanos atacados por monstruos |
| `ServerLivingEntityEvents.AFTER_DEATH` | `ZombieConversionHandler` | Zombie convierte víctima en Zombie Villager |

## 13.9 Valores de balance (pendiente de ajuste tras pruebas)

- `MAX_TOTAL_SPAWNED = 10` (máximo defensores concurrentes por evento)
- `COOLDOWN_TICKS = 6000` (5 minutos)
- `VIGILANCE_TICKS = 600` (30 segundos)
- `MAX_EVENT_DURATION_TICKS = 7200` (6 minutos)
- `RETREAT_MAX_TICKS = 600` (10 segundos de retirada)
- `RETREAT_HARD_TIMEOUT_TICKS = 1200` (20 segundos límite de retirada)
- `STAGE2_DELAY_TICKS = 600`, `STAGE3_DELAY_TICKS = 900`
- `REINFORCE_INTERVAL_TICKS = 600` (refuerzo cada 30 segundos en ACTIVE)
- `DEFENSE_CHASE_RADIUS = 64` (límite de persecución de defensores)
- `PLAYER_RETALIATION_WINDOW_TICKS = 100`, `PLAYER_RETALIATION_COOLDOWN_TICKS = 200`
- Radios de amenaza: 40/16 (activación), 56/24 (durante evento)

--------------------------------------------------------------------------------

# 14. Sustitución de incursiones por monstruos (Raid)

## 14.1 Objetivo y alcance

Modificar las incursiones (Raids) de Minecraft Java Edition 26.4.1 para que conserven su funcionamiento normal, pero sustituyan las criaturas que aparecen en sus oleadas. En lugar de Pillagers, Vindicators, Evokers, Witches y Ravagers (los Illagers que forman parte de las incursiones vanilla), las oleadas estarán compuestas por monstruos hostiles de Minecraft del Overworld.

La intención **NO es crear un sistema de incursiones paralelo ni reemplazar el sistema vanilla de activación, progreso o finalización**. Se quiere reutilizar la mecánica de incursiones existente y modificar únicamente, hasta donde sea técnicamente viable y seguro, la composición de criaturas que se genera en cada oleada.

La composición de cada oleada debe considerar:

- El número y la progresión de las oleadas vanilla.
- La dificultad del juego y los parámetros vanilla que correspondan.
- El bioma y la región donde ocurre la incursión.
- Las condiciones del entorno, como cercanía al agua, costa o lava.
- El equipamiento y los encantamientos de los monstruos.
- La aparición de jockeys y otras combinaciones de montura y jinete.

### Principio rector

**CONSERVAR LA INCURSIÓN VANILLA Y SUSTITUIR SUS CRIATURAS, NO REHACER EL SISTEMA DE INCURSIONES.**

## 14.2 Alcance: exclusivamente Overworld y aldeas

Esta mecánica se aplica **únicamente a las incursiones de aldeas del Overworld**. Quedan expresamente fuera de alcance:

- Incursiones en el Nether.
- Criaturas cuya única justificación sea el Nether (striders, zombified piglins, hoglins, etc.).
- Jockeys propios del Nether (strider jockey con zombified piglin).
- Zombie Nautilus Jockey (drowned sobre zombie nautilus), que solo funciona en el agua y no tiene sentido en aldeas en tierra.

La composición debe tener sentido para las aldeas y sus entornos del Overworld.

## 14.3 Conservación del sistema vanilla de incursiones

Se deben conservar, sin alteraciones funcionales innecesarias:

- El uso y consumo de la botella ominosa.
- Los efectos y transiciones vanilla relacionados con Bad Omen y Raid Omen.
- Las condiciones vanilla para iniciar una incursión.
- La selección y seguimiento del lugar de la incursión.
- La cantidad y progresión de oleadas según las reglas vanilla.
- La gestión de las oleadas y de las criaturas que pertenecen a ellas.
- El seguimiento de enemigos restantes.
- Las condiciones de victoria y derrota.
- Los efectos y recompensas de finalización, en la medida en que sigan siendo apropiados tras sustituir las criaturas.
- El comportamiento al guardar, cargar, descargar y volver a cargar chunks.
- La interacción con aldeanos, camas, campanas y demás elementos vanilla que intervienen en la incursión.

No se debe introducir un activador nuevo. No se debe exigir otro objeto, una estructura especial ni una interacción adicional para iniciar esta incursión.

La botella ominosa sigue siendo el único activador de la incursión. Nunca invoca defensores del sistema de defensa del asentamiento (campana o cuerno de cabra). Ambas mecánicas coexisten de forma independiente.

## 14.4 Sustitución de criaturas de las oleadas

Las criaturas de las oleadas de incursión se sustituyen por monstruos hostiles del Overworld. La sustitución debe abarcar **todos los tipos de Illagers que efectivamente puedan formar parte de las oleadas de incursión en la versión objetivo**, incluidos Pillagers, Vindicators, Evokers, Witches y Ravagers cuando correspondan. No basta con sustituir únicamente dos tipos si el código vanilla genera otros integrantes de la incursión.

### Criaturas terrestres principales

- Zombis.
- Esqueletos.
- Creepers.
- Arañas.
- Slimes, cuando las condiciones y la versión permitan una aparición apropiada.
- Otras criaturas hostiles vanilla, únicamente si se justifica su comportamiento dentro de una oleada y se verifica su compatibilidad.

### Criaturas acuáticas y costeras

- Ahogados, con mayor probabilidad cuando la incursión ocurre cerca de playas, costas, ríos, océanos u otros entornos acuáticos apropiados.
- Variantes con tridente y equipamiento de los ahogados, según la investigación.

### Criaturas y variantes especiales del Overworld

- Caballos zombis.
- Caballos esqueletos.
- Camellos husk (camel husk), en regiones desérticas.
- Otras variantes montadas o jockeys compatibles del Overworld, según la investigación.

### Qué NO se sustituye

No se deben alterar las apariciones naturales de estos monstruos fuera de las incursiones. La modificación debe actuar sobre la composición de las oleadas de raid y no sobre las reglas generales de spawn del mundo.

## 14.5 Composición regional y por bioma

La selección de criaturas debe adaptarse al bioma y al entorno de la incursión. No se pretende que cada bioma tenga una lista absolutamente cerrada; debe existir una base común de monstruos y una selección contextual de variantes.

### Bioma principal vs. condiciones ambientales (no mutuamente excluyentes)

La detección de región debe investigarse para la versión exacta. Se debe definir si se consulta el bioma del punto de aparición, el centro de la incursión o una zona representativa de esta. Se debe evitar que una incursión situada en el límite de dos biomas cambie de composición de forma inconsistente.

Las condiciones ambientales (cercanía al agua, costa, lava) pueden coexistir con cualquier bioma principal. Por ejemplo, una aldea puede encontrarse en un bioma frío y cerca de una costa al mismo tiempo. La composición no debe ser mutuamente excluyente.

### 14.5.1 Desiertos y regiones cálidas

- Zombis y esqueletos como unidades comunes.
- Camellos husk (camel husk) como monturas especiales.
- Investigar las combinaciones válidas de camello husk y jinete.
- Pueden aparecer criaturas comunes de otros grupos, pero la composición debe tener identidad desértica.
- No se debe exigir casco a todas las criaturas de esta región. Pueden aparecer sin protección solar, aunque también se permiten variantes equipadas.

### 14.5.2 Llanuras y regiones templadas

- Zombis, esqueletos, creepers y arañas.
- Caballos zombis con jinetes, cuando la combinación sea válida.
- Caballos esqueletos con jinetes, cuando la combinación sea válida.
- Jockeys de pollo y de oveja, con probabilidades configurables.
- El equipamiento debe escalar con la fase de la incursión.

### 14.5.3 Regiones frías y nevadas

- Zombis y esqueletos adaptados a la composición regional.
- Caballos esqueletos y variantes montadas apropiadas.
- Jockeys compatibles con el bioma.
- Cascos para las criaturas susceptibles a quemarse durante el día.

### 14.5.4 Playas, costas y zonas acuáticas

- Incorporar ahogados a la composición.
- Aumentar su probabilidad cuando la ubicación de la incursión esté cerca de una costa o de un entorno acuático apropiado.
- Investigar variantes con tridente y equipamiento de los ahogados.
- Combinar unidades acuáticas y terrestres sin generar grupos incapaces de alcanzar o combatir al jugador.

### 14.5.5 Biomas generales y excepciones

- Los jockeys de pollo pueden aparecer en cualquier bioma.
- Los jockeys de oveja también pueden aparecer en cualquier bioma, pero con menor probabilidad.
- La variante, color o tipo de animal asociado debe poder depender de la región cuando corresponda y sea técnicamente posible.
- La selección de monturas debe considerar el bioma, la temperatura y el entorno real, no solo el nombre del bioma.
- No se debe forzar una montura que no pueda sobrevivir, desplazarse o participar correctamente en el combate.

## 14.6 Jockeys, monturas y combinaciones del Overworld

Los jockeys son una parte importante de la mecánica. Se deben investigar a fondo las reglas vanilla de aparición, creación, equipamiento, comportamiento y compatibilidad de cada combinación.

### Jockeys con antecedentes en Java Edition (vanilla)

Los siguientes jockeys existen de forma natural en Java Edition del Overworld:

| Jockey | Montura | Jinete | Origen | Comentario |
|--------|---------|--------|--------|------------|
| Chicken Jockey | Chicken | Baby zombie, baby husk, baby drowned, baby zombie villager, baby zombified piglin | Vanilla Java | Jinete no muerto bebé sobre pollo. Aparece en todos los biomas de Overworld donde spawnen bebés zombi. |
| Spider Jockey | Spider | Skeleton, stray, bogged, parched, wither skeleton | Vanilla Java | Esqueleto sobre araña. |
| Skeleton Horseman | Skeleton horse | Skeleton | Vanilla Java | Mecanismo de aparición mediante skeleton trap (rayo sobre caballo durante tormenta). |
| Zombie Horseman | Zombie horse | Zombie con lanza | Vanilla Java | Caballo zombi montado por zombi, con condiciones regionales. |
| Camel Husk Jockey | Camel Husk | Husk (armado con lanza de hierro), a veces con parched pasajero | Vanilla Java | Regiones desérticas. |

### Variante personalizada que se conserva

| Jockey | Montura | Jinete | Origen | Comentario |
|--------|---------|--------|--------|------------|
| Sheep Jockey | Sheep | Monstruo hostil (por definir) | **Personalizado (Bedrock)** | No existe como jockey natural en Java Edition. Es una mecánica de Bedrock. Se implementa de forma personalizada en Java para que pueda aparecer en distintos biomas con probabilidad menor que los jockeys de pollo. |

### Eliminados del alcance (fuera de las incursiones de aldeas del Overworld)

- **Zombie Nautilus Jockey:** drowned sobre zombie nautilus. Solo funciona en el agua. Fuera de alcance para aldeas en tierra.
- **Strider Jockey:** zombified piglin sobre strider. Solo Nether. Fuera de alcance.

### Reglas de jockeys

- Generar la montura y el jinete como una unidad coherente.
- Verificar que la entidad montada sea compatible con la montura.
- Evitar monturas vacías si la variante está definida como jockey.
- Evitar jinetes que no puedan montar, controlar o utilizar correctamente la montura.
- Comprobar cómo se cuentan las entidades montadas dentro de la oleada y cómo se registra su eliminación.
- Evitar que la muerte de la montura o del jinete provoque errores en el seguimiento de la raid.
- No asumir que todas las combinaciones visualmente posibles están soportadas por vanilla.
- Respetar las reglas y comportamientos naturales de cada montura.

Debe investigarse expresamente:

- Qué jockeys aparecen de forma natural en cada versión.
- Qué condiciones, biomas, alturas, iluminación o eventos condicionan su aparición.
- Qué entidades pueden montar a cuáles.
- Qué equipamiento pueden llevar monturas y jinetes.
- Qué encantamientos o atributos se aplican normalmente.
- Cómo se comportan al recibir daño, perseguir objetivos y desplazarse.
- Qué pasa con ellos al guardar o descargar chunks.

## 14.7 Equipamiento progresivo por oleada

El equipamiento de los monstruos debe mejorar progresivamente conforme avanza la incursión. Las primeras oleadas deben ser relativamente suaves y las últimas deben representar una amenaza considerable.

### 14.7.1 Oleadas iniciales

- Principalmente criaturas sin armadura o con protección ligera.
- Armadura de cuero.
- Armadura de cota de malla.
- Cascos sencillos para zombis y esqueletos susceptibles a quemarse.
- Armas y herramientas básicas, cuando sean compatibles con la criatura.
- Pocos o ningún encantamiento potente.

### 14.7.2 Oleadas intermedias

- Mayor presencia de armadura de cota de malla.
- Equipamiento de cobre, si la versión objetivo dispone de las piezas necesarias y su uso por las criaturas es técnicamente compatible.
- Armadura de hierro en una proporción moderada.
- Armas y herramientas de mayor calidad.
- Posibilidad de encantamientos de nivel bajo o moderado.

### 14.7.3 Oleadas avanzadas

- Mayor proporción de armadura de hierro.
- Equipamiento de cobre y otros materiales disponibles que encajen con la progresión real de Minecraft.
- Armas y herramientas mejoradas.
- Encantamientos más relevantes, sin convertir a todos los enemigos en unidades excesivamente poderosas.
- Variantes especiales y jockeys con mayor presencia, de acuerdo con el bioma y el balance.

### 14.7.4 Oleada final

- La mejor calidad de equipamiento prevista para esta incursión.
- Posibilidad de armaduras y armas encantadas.
- Mayor probabilidad de variantes especiales y combinaciones montadas.
- La dificultad debe ser elevada, pero no injusta ni desproporcionada.

### 14.7.5 Reglas de equipamiento

- La progresión debe estar vinculada a la fase/oleada real de la raid.
- No todos los monstruos deben recibir armadura completa.
- El tipo de criatura debe determinar qué equipo puede utilizar.
- Los cascos deben tener una función real de protección solar cuando correspondan.
- Las herramientas y armas deben ser apropiadas para la criatura.
- Los encantamientos deben ser compatibles con el objeto y su función.
- Evitar encantamientos que no tengan efecto útil en la entidad.
- Evitar combinaciones imposibles o que contradigan las reglas del juego.
- La calidad del equipo puede variar dentro de una misma oleada.
- La progresión debe respetar la dificultad del mundo y no depender exclusivamente del número de oleada.

## 14.8 Herramientas, armas y encantamientos

Además de armaduras, se deben investigar armas y herramientas que puedan aparecer equipadas en las criaturas.

### Ejemplos a evaluar

- Zombis con armas cuerpo a cuerpo apropiadas.
- Esqueletos con sus armas a distancia normales.
- Variantes con armas o herramientas de mayor calidad en oleadas avanzadas, si la IA de la criatura las utiliza correctamente.
- Ahogados con tridentes cuando corresponda.
- Jinetes con armas compatibles con su comportamiento.
- Encantamientos adecuados para el arma, armadura o herramienta.

### Investigación requerida

- Qué equipo puede llevar cada criatura.
- Qué equipo puede utilizar efectivamente su IA.
- Qué encantamientos son compatibles con cada objeto.
- Qué encantamientos se generan de forma natural en mobs vanilla.
- Qué niveles y probabilidades son razonables.
- Si el equipo se conserva, se pierde o se recoge al morir la criatura.
- Cómo evitar drops excesivos, granjas de objetos o experiencia y exploits derivados de equipamiento repetible.

No asignar encantamientos al azar sin comprobar su compatibilidad ni añadir encantamientos puramente decorativos que no tengan efecto.

## 14.9 Integración con la mecánica de defensa del jugador

Existe otra mecánica independiente: el jugador puede convocar defensores aliados mediante una campana o un cuerno de cabra, de acuerdo con las condiciones definidas para ese sistema.

Ambas mecánicas pueden coexistir durante el mismo enfrentamiento.

### Reglas obligatorias

- Beber una botella ominosa inicia la incursión, no la defensa.
- La botella ominosa nunca invoca defensores.
- La señal de defensa la activa el jugador de forma explícita.
- La campana o el cuerno de cabra no inicia una incursión.
- Los defensores convocados deben reconocer como enemigos válidos a los monstruos de la incursión.
- Los monstruos de la incursión deben seguir siendo hostiles y no deben convertirse en aliados por pertenecer a otra mecánica.
- La vida útil, seguimiento, límites y finalización de los defensores deben permanecer separados del ciclo de la incursión.
- Terminar una incursión no debe finalizar automáticamente el evento de defensa, ni viceversa.

## 14.10 Investigación obligatoria antes de implementar

NO comenzar a programar la sustitución sin investigar primero el funcionamiento interno de las mecánicas vanilla relevantes en la versión exacta de Minecraft Java objetivo.

### 14.10.1 Investigación del sistema de incursiones

- Analizar el código fuente y comportamiento de `Raid`.
- Identificar cómo se definen las oleadas y sus grupos de aparición.
- Identificar cómo se seleccionan y crean los integrantes de cada oleada.
- Verificar cómo se cuentan las criaturas vivas y cómo se detecta que una oleada ha terminado.
- Investigar cómo se manejan jinetes y monturas en ese conteo.
- Verificar los efectos de victoria, derrota y finalización.
- Determinar el punto de extensión o modificación menos invasivo.
- No reemplazar ni duplicar la lógica vanilla si existe una forma segura de modificar solamente las listas o grupos de criaturas.

### 14.10.2 Investigación de Trials y Trial Chambers: PROTECCIÓN OBLIGATORIA

Es especialmente importante investigar cómo funcionan las Trial Chambers, los Trial Spawners y las Ominous Trials antes de tocar el sistema de incursiones.

La modificación **NO debe dañar, alterar ni interferir con**:

- Trial Chambers.
- Trial Spawners.
- Ominous Trial Spawners.
- Las oleadas propias de los Trial Spawners.
- Las reglas de selección y aparición de criaturas de los Trial Spawners.
- Los estados, temporizadores, recompensas y condiciones de finalización de los desafíos de Trial.
- Los efectos ominosos asociados a las Trial Chambers.
- Las diferencias entre una Raid y una Trial.

No asumir que Raid y Trial son el mismo sistema por compartir términos como ominoso, oleadas o criaturas hostiles. Investigar sus implementaciones por separado y documentar sus diferencias.

La sustitución debe afectar únicamente a las criaturas que genera el sistema de incursiones (Raids). No debe modificar las tablas, listas, reglas, entidades ni lógica de los Trial Spawners u Ominous Trial Spawners.

Si el punto de modificación elegido puede afectar a Trials, Trial Spawners u Ominous Trials, debe descartarse o aislarse mediante una solución más específica. La compatibilidad con Trials es un requisito, no una mejora opcional.

### 14.10.3 Investigación de mobs y jockeys

Investigar en la versión exacta:

- Identificadores y tipos de entidad.
- Reglas naturales de aparición.
- Biomas y condiciones de aparición.
- Variantes de mobs.
- Combinaciones de jockeys.
- Monturas y jinetes válidos.
- Equipamiento y encantamientos.
- IA, navegación, objetivos y comportamiento de combate.
- Interacción con agua, lava, luz solar y temperatura.
- Persistencia y carga de entidades.

### 14.10.4 Investigación de Fabric y compatibilidad

- Confirmar versión exacta de Minecraft, Fabric Loader y Fabric API.
- Verificar las APIs y puntos de modificación disponibles en esa versión.
- Comprobar los mods instalados que puedan intervenir en mobs, raids, spawn, biomas, IA o entidades.
- No inventar nombres de métodos, eventos, tags, mixins ni APIs.
- Cada método o punto de extensión propuesto debe estar respaldado por documentación o código fuente verificable de la versión objetivo.

## 14.11 Arquitectura, aislamiento y seguridad

La modificación debe limitarse al sistema de incursiones.

- No modificar los spawns naturales generales del mundo.
- No modificar las Trial Chambers ni sus Trial Spawners.
- No modificar el sistema de defensa de asentamientos.
- No modificar los garrisones naturales de estructuras.
- No alterar innecesariamente la lógica de aldeanos, camas o golems.
- Mantener separado el seguimiento de entidades de cada sistema.
- Evitar que las criaturas de una raid queden registradas en otra raid.
- Evitar duplicación de oleadas, entidades o eventos tras cargar chunks.
- Evitar entidades huérfanas cuando muere una montura o su jinete.
- Evitar que las criaturas queden atrapadas o incapaces de alcanzar al jugador.
- Evitar acumulación de entidades, drops o experiencia explotables.

### Decisión arquitectónica aprobada: Opción A

Las entidades personalizadas **extienden `Raider`** para integrarse con el seguimiento de incursiones, pero **no deben comportarse como Illagers**. Cada entidad debe comportarse como el monstruo que representa.

El punto de extensión es un **mixin sobre `Raid.spawnGroup(ServerLevel, BlockPos)`** que sustituye `raiderType.entityType` por un `EntityType<? extends Raider>` custom según bioma, etapa y región.

### Limitaciones conocidas de la arquitectura

- El reemplazo **debe ser** `EntityType<? extends Raider>`; no se pueden usar entidades vanilla literales (`Zombie`, `Creeper`, `Skeleton`, `Spider`, `Slime`, `Drowned`) como miembros trackeados de oleada, ya que `spawnGroup` hace `checkcast Raider` y `groupRaiderMap` es `Map<Integer, Set<Raider>>`.
- Balance de cantidades por oleada se hereda del `RaiderType` sustituido; requiere ajuste manual.
- `RaiderType` es `final enum`; no se pueden agregar tipos al enum sin mixin estático. Se usa mixin sobre `spawnGroup` en tiempo de ejecución.
- Cada entidad custom debe reimplementar goals que dependen de clases concretas (`Zombie`, `Creeper`, `Skeleton`, etc.); no se asume compatibilidad sin verificación.
- Jockeys del Nether (strider, zombified piglin) quedan fuera de alcance.

## 14.12 Plan de pruebas y criterios de aceptación

La mecánica no se considera terminada hasta superar pruebas funcionales en la versión exacta objetivo.

### Pruebas de incursión

- Consumir una botella ominosa en condiciones válidas.
- Comprobar que se activa la incursión vanilla.
- Verificar que ninguna oleada genera Illagers que debían ser sustituidos.
- Verificar que las oleadas progresan y terminan correctamente.
- Comprobar victoria, derrota y recompensas.
- Comprobar guardado, reinicio, descarga y recarga de chunks.

### Pruebas regionales

- Incursión en desierto.
- Incursión en llanuras o bioma templado.
- Incursión en bioma frío o nevado.
- Incursión cerca de playa o costa.
- Incursión cerca de lava.
- Incursión en el límite entre dos biomas.

### Pruebas de jockeys

- Pollo jockey en distintos biomas.
- Oveja jockey con menor frecuencia.
- Caballos zombis y esqueletos con jinetes.
- Camellos husk con jinetes.
- Muerte de montura y jinete por separado.
- Conteo correcto de unidades montadas dentro de la oleada.

### Pruebas de equipamiento

- Equipamiento ligero en oleadas iniciales.
- Progresión a cobre, hierro y otros materiales disponibles.
- Armas y herramientas compatibles.
- Encantamientos válidos y funcionales.
- Protección solar efectiva.
- Balance de dificultad y drops.

### Pruebas de aislamiento

- Trial Chambers normales.
- Trial Spawners.
- Ominous Trial Spawners.
- Ominous Trials completas.
- Incursiones y Trials en el mismo mundo.
- Compatibilidad con el sistema de defensa convocado por el jugador.

### Criterio de aceptación fundamental

Una incursión debe comportarse como una incursión vanilla en su activación, progresión y finalización, pero sus oleadas deben estar compuestas por los monstruos definidos en esta especificación. Las Trial Chambers, Trial Spawners y Ominous Trials deben seguir funcionando exactamente como antes.

## 14.13 Principios de trabajo para los agentes de investigación

Antes de implementar, dividir la investigación en áreas:

A. Investigador de mecánicas vanilla:
   - Raid, Bad Omen, Raid Omen y botella ominosa.
   - Diferencias entre Raid, Trial y Ominous Trial.
   - Trial Spawners y sus reglas.

B. Investigador de mobs y jockeys:
   - Mobs, biomas, variantes, monturas y jinetes.
   - Equipamiento, armas, herramientas y encantamientos.
   - Condiciones naturales de aparición.

C. Diseñador de oleadas y balance:
   - Composición por bioma.
   - Progresión de equipamiento.
   - Probabilidades y distribución de jockeys.
   - Dificultad por oleada.

D. Investigador de arquitectura Fabric:
   - Puntos de modificación verificables.
   - Aislamiento de Raid respecto de Trials.
   - Persistencia y seguimiento de mobs montados.
   - Compatibilidad con mods.

E. Revisor independiente / QA:
   - Buscar regresiones en raids y Trials.
   - Detectar exploits, duplicaciones y entidades huérfanas.
   - Verificar que las pruebas cubran casos límite.

Cada agente debe distinguir claramente:

- Hechos comprobados en código o documentación de la versión objetivo.
- Hipótesis que aún necesitan validación.
- Propuestas de diseño.
- Limitaciones técnicas y riesgos.

No se deben inventar APIs, métodos, identificadores, tags ni comportamientos. No se debe comenzar la implementación hasta que la investigación haya identificado una vía segura que modifique la composición de las raids sin afectar Trials ni otros sistemas.

## 14.14 Resumen de decisiones confirmadas

1. Es una sustitución completa de los mobs de las incursiones vanilla por monstruos hostiles del Overworld.
2. La botella ominosa sigue siendo el activador; el jugador la consume para iniciar la incursión.
3. Se conserva el funcionamiento general vanilla de las incursiones.
4. Las oleadas invocan monstruos hostiles en lugar de Illagers.
5. La composición varía según bioma y entorno.
6. Se incorporan jockeys y monturas regionales del Overworld.
7. Los jockeys de pollo pueden aparecer en cualquier bioma.
8. Los jockeys de oveja pueden aparecer en cualquier bioma, con menor probabilidad (implementación personalizada, no vanilla).
9. El equipamiento progresa con las oleadas: cuero/cota de malla al principio; cobre, hierro, armas, herramientas y encantamientos en fases posteriores, según compatibilidad y balance.
10. Los cascos deben proteger del sol a las criaturas susceptibles.
11. Los defensores aliados se convocan exclusivamente mediante la acción explícita del jugador con la señal definida en la mecánica de defensa.
12. La botella ominosa nunca invoca defensores.
13. La mecánica de defensa y la incursión son independientes, aunque pueden coexistir durante un enfrentamiento.
14. Es obligatorio investigar Trial Chambers, Trial Spawners y Ominous Trials para garantizar que no sufran ninguna modificación.
15. La modificación debe afectar únicamente a la composición de las oleadas de Raid.
16. Las entidades personalizadas extienden `Raider` para integración técnica, pero no heredan comportamiento de Illager.
17. El punto de extensión es un mixin sobre `Raid.spawnGroup`.
18. Striders, Zombie Nautilus Jockey y cualquier contenido del Nether quedan fuera de alcance.

--------------------------------------------------------------------------------

# 15. Implementación: sustitución de oleadas de Raid por monstruos (Fase B)

> Documenta **cómo está implementado** el mod para la Fase B (sustitución de las oleadas de
> incursión). Los requisitos están en §14; aquí el detalle de arquitectura, clases, mixin,
> composición, equipamiento, jockeys y movimiento. El comportamiento aliado/defensa ya está en §13.
> Estado: implementado y compilando (`BUILD SUCCESSFUL`, 2027-01-01); refinando tras prueba en juego.

## 15.1 Arquitectura general (Opción A, aprobada)

Las criaturas de las oleadas NO son entidades vanilla (un `Zombie` o `Creeper` literal no puede
entrar en `groupRaiderMap`, que es `Map<Integer, Set<Raider>>`, y `Raid.spawnGroup` hace
`checkcast Raider`). Se usan **entidades custom que extienden `Raider`**, registradas como
`EntityType<? extends Raider>`, instaladas con un **mixin sobre `Raid.spawnGroup`** que sustituye el
`EntityType` que vanilla crea para cada `RaiderType`. El resto del sistema de incursión (activación,
oleadas, conteo, bossbar, victoria/derrota, persistencia) es vanilla y no se toca.

Flujo en ejecución:
1. El jugador bebe una **botella ominosa** → efecto `BAD_OMEN` (100 min). Niveles I–V vía el
   componente `ominous_bottle_amplifier` (0–4).
2. Entrando en el radio de una **aldea** (POI) con dificultad ≠ Paz, `BAD_OMEN` se convierte en
   `RAID_OMEN` (30 s).
3. Al expirar `RAID_OMEN`, `Raids.createOrExtendRaid` crea/extiende la `Raid` y `Raid.absorbRaidOmen`
   fija `raidOmenLevel += amplifier + 1` (clamp 0–5). Beber→primer mob ≈ 45 s.
4. `Raid.tick` → `shouldSpawnGroup` → `Raid.spawnGroup(level, pos)` genera la oleada. El mixin
   intercepta cada `EntityType.create(...)` y devuelve el monstruo custom correspondiente.
5. Montura + jinete (si aplica) se añaden al final de la oleada (TAIL del mixin).

## 15.2 Registro de entidades — `raid/ModEntities.java`

Registra **12 `EntityType`** en `BuiltInRegistries.ENTITY_TYPE` (vía
`Registry.register(BuiltInRegistries.ENTITY_TYPE, ResourceKey.create(Registries.ENTITY_TYPE, id), type)`)
y sus atributos con `FabricDefaultAttributeRegistry.register(type, X.createAttributes())`. Todo en
`ModInitializer.onInitialize` (antes de que `fabric-registry-sync-v0` congele los registros). IDs
`datapack_mobs:<nombre>`:

- Monstruos (categoría `MONSTER`): `zombie_like_raider`, `husk_like_raider`, `skeleton_like_raider`,
  `creeper_like_raider`, `spider_like_raider`, `slime_like_raider`, `drowned_like_raider`.
- Monturas: `chicken_mount_raider`, `sheep_mount_raider`, `zombie_horse_mount_raider`,
  `skeleton_horse_mount_raider`, `camel_husk_mount_raider`.

Dimensiones/`eyeHeight` replican a la entidad vanilla equivalente. Los IDs de `zombie_like_raider`,
`skeleton_like_raider` y `drowned_like_raider` coinciden con el tag `minecraft:burn_in_daylight` (§15.6).

## 15.3 Jerarquía de entidades

```
Raider (vanilla, abstracta)
  └── BaseRaiderMob (abstracta, com.datapackmobs.raid)
        ├── ZombieLikeRaider, HuskLikeRaider, SkeletonLikeRaider, CreeperLikeRaider,
        │   SpiderLikeRaider, SlimeLikeRaider, DrownedLikeRaider        (raid/monster/)
        └── BaseRaiderMount (abstracta, raid/mount/)
              ├── ChickenMount, SheepMount, ZombieHorseMount,
              └── SkeletonHorseMount, CamelHuskMount
```

`BaseRaiderMob` (extiende `Raider`):
- `registerGoals()` **no** llama a `super.registerGoals()` (no hereda goals de Illager: estandarte de
  líder, celebración, patrulla). Sí añade `PathfindToRaidGoal` (prio 3) y `AdvanceToRaidCenterGoal`
  (prio 4) para que los mobs vayan hacia la incursión (§15.8).
- `canBeLeader() = false` (no portan estandarte; conserva el flujo de raid).
- `applyRaidBuffs(level, wave, isCaptain)` → `WaveEquipment.equipForWave(...)` (§15.6). Vanilla lo
  llama desde `Raid.joinRaid` tras `finalizeSpawn`.
- `getCelebrateSound()` → `SoundEvents.RAVAGER_CELEBRATE`.
- Cada subclase aporta `createAttributes()` y sus goals/sonidos propios. `Raider` solo exige
  `applyRaidBuffs` y `getCelebrateSound` (resueltos en `BaseRaiderMob`).

Cada monstruo implementa la IA de su vanilla equivalente (cuerpo a cuerpo, arco, explosión, escalada,
salto/contacto, tridente) sin heredar comportamiento de Illager.

## 15.4 Mixin — `raid/mixin/RaidSpawnGroupMixin.java`

`@Mixin(Raid.class)`, config propia `mixins.datapack_mobs.raid.json` (package
`com.datapackmobs.raid.mixin`). No requiere AccessWidener (ASM resuelve miembros privados).

`Raid.spawnGroup` contiene exactamente 4 invocaciones a `EntityType.create(Level, EntitySpawnReason)`
(verificadas con `javap`), distinguibles por **ordinal**:
- **ordinal 0**: creación principal de cada `RaiderType`. El mixin la redirige y devuelve el monstruo
  custom de `RaidMobRegistry.getReplacement(...)`.
- **ordinales 1–3**: jinetes del Ravager (Pillager/Evoker/Vindicator). El mixin los redirige a `null`
  para **suprimir al jinete Illager vanilla** (los jockeys de la incursión son los regionales, §15.7).

Además:
- `@Inject HEAD`: captura `dm$wave = groupsSpawned + 1`, `dm$omenLevel = getRaidOmenLevel()` y
  `dm$environment = BiomeRegion.classify(level, getCenter())` (punto estable, §15.5).
- `@Inject TAIL`: llama a `JockeyMount.spawnWaveJockey(...)` (§15.7). En el TAIL `groupsSpawned` ya
  está incrementado, así que `dm$wave == getGroupsSpawned()`.
- Estado por instancia (`@Unique`), nunca estático (soporta varias raids simultáneas).
- El handler del redirect usa `Level` (no `ServerLevel`) y retorno `Entity`, igual que la llamada
  original (Mixin 0.8.7 valida la firma exacta).

## 15.5 Composición por bioma y nivel de incursión

- `RaidEnvironment` (record): `primary` (región), `nearWater`, `nearLava`. Agua/costa y lava son
  **condiciones ambientales** que coexisten con el bioma principal (no son regiones).
- `RegionType`: `DESERT`, `TEMPERATE`, `COLD` (la costa NO es región).
- `BiomeRegion.classify(level, ref)`: clasifica el bioma por clave (`Biomes.DESERT`, etc.) con
  respaldo por temperatura/precipitación; escanea agua (radio 16) y lava (radio 12) alrededor de una
  referencia estable (el centro de la raid). Evita cambios inconsistentes en límites de bioma.
- `RaidWaveComposition.pickReplacement(tipoVanilla, oleada, entorno, omenLevel, rng)`: mapea cada
  `RaiderType` vanilla a un rol (RANGED/MELEE/CASTER/SUPPORT/HEAVY) y elige el monstruo custom por
  región + rol + oleada + **nivel de omen** + RNG.
  - **Variedad por omen (botella I–V)**: omen bajo → solo mobs nucleares de la región (zombi/husk/
    esqueleto); araña/creeper exigen omen ≥ 2; slime exige omen ≥ 3; ahogados si hay agua cerca **o**
    omen ≥ 4; con omen 5 hay probabilidad de **variedad cruzada** (la oleada toma la identidad de otra
    región). Más inmersivo: a mayor nivel, más variaciones.
  - Ajuste por etapa: creepers/slimes reducidos en oleadas 1–2; zombi/husk/esqueleto favorecidos.
- `RaidMobRegistry.getReplacement(...)` es la fachada que usa el mixin.

## 15.6 Equipamiento progresivo y protección solar — `WaveEquipment`

`equipForWave(mob, level, wave)` (lo llama `applyRaidBuffs`):
- Monturas, creepers, arañas y slimes **no** se equipan.
- Progresión por etapa (oleada 1–2→1, 3–4→2, 5–6→3, 7+→4): armas (espada piedra→hierro; arco en
  esqueletos; tridente en ahogados desde etapa 2) y armadura (cuero→cota de malla→hierro), sin
  equipar a todos (probabilidades).
- Encantamientos con el proveedor vanilla `VanillaEnchantmentProviders.MOB_SPAWN_EQUIPMENT` vía
  `EnchantmentHelper.enchantItemFromProvider(...)` (solo encantamientos compatibles/útiles), con
  probabilidad escalada por etapa × `DifficultyInstance.getSpecialMultiplier()`.
- **Protección solar real**: los sensibles al sol (zombi/esqueleto/ahogado-like) llevan casco con alta
  probabilidad (desierto 0.75, templado 0.9, frío 0.95, +0.05 por etapa). `Mob.burnUndead()` daña el
  slot `HEAD` en vez de incendiar a la entidad. El **husk-like no** se equipa (no arde).
- `canPickUpLoot` moderado (evita que recojan equipo mejor).
- La quemadura la activa el tag `data/minecraft/tags/entity_type/burn_in_daylight.json` con
  `zombie_like_raider`, `skeleton_like_raider`, `drowned_like_raider` (`Mob.aiStep` comprueba
  `EntityTypeTags.BURN_IN_DAYLIGHT`; el tag se carga tras `onInitialize`, por eso resuelve los IDs).

## 15.7 Jockeys y monturas — `JockeyMount`, `RideAlongGoal`, `BaseRaiderMount`

`JockeyMount.spawnWaveJockey(level, raid, wave, pos, entorno, rng)` (TAIL del mixin):
- Probabilidad de jockey por oleada (`0.18 + 0.04·oleada`, máx 0.5).
- Combos por región: desierto → camel husk jockey (husk montado) / chicken / sheep; frío → caballo
  esqueleto jockey / chicken / sheep; templado → caballo zombi / caballo esqueleto / chicken / sheep.
  El chicken jockey sale en cualquier bioma; el sheep jockey (personalizado, no vanilla) con menor
  probabilidad relativa.
- Montura y jinete se crean como **dos `Raider` independientes** y se registran con
  `raid.joinRaid(level, wave, ..., pos, false)` en la misma oleada (patrón vanilla del ravager). Luego
  `rider.snapTo(pos)` y `rider.startRiding(mount, false, false)`.
- Cuentan por separado en `groupRaiderMap`/`getTotalRaidersAlive()`; al morir uno, el otro sigue como
  raider independiente (sin huérfanos). No se sobreescribe `die`/`remove`.

`BaseRaiderMount` (extiende `BaseRaiderMob`): solo se desplaza, con `RideAlongGoal` (prio 0).
`RideAlongGoal`: la montura persigue el objetivo del jinete; si el jinete no tiene objetivo y hay raid
activa, conduce a la pareja hacia el centro de la incursión; si no, sigue la mirada del jinete.
`getControllingPassenger()` devuelve al pasajero.

## 15.8 Movimiento hacia la aldea

La oleada spawnea a ~98 bloques del centro (`Raid.findRandomSpawnPos`). Para que los mobs lleguen:
- `PathfindToRaidGoal` (vanilla, prio 3): los lleva hacia el centro mientras no tengan objetivo ni
  estén en una aldea.
- `AdvanceToRaidCenterGoal` (propio, prio 4): `PathfindToRaidGoal` se detiene al detectar `isVillage`
  (borde de la aldea); este goal empuja al mob hasta el **centro** (a ≤ 8 bloques) o hasta que tenga
  objetivo, para que persiga a aldeanos/defensores.
- Al tener objetivo, mandan los goals de ataque/targeting de cada monstruo.

## 15.9 Conteo, oleadas, victoria/derrota y persistencia

- Ciclo vanilla íntegro: `spawnGroup` crea y registra; `joinRaid`/`addWaveMob` suman al
  `groupRaiderMap` y a `totalHealth`; `Raid.tick` gestiona el cooldown entre oleadas,
  `shouldSpawnGroup` (`raidCooldownTicks == 0 && (groupsSpawned < numGroups || bonus) &&
  getTotalRaidersAlive() == 0`), `updateRaiders` (limpieza cada 20 ticks) y `updateBossbar`
  (progreso = vida actual / `totalHealth`; muestra "raiders_remaining" si quedan ≤ 2).
- El número de oleadas lo fija la dificultad (EASY 3 / NORMAL 5 / HARD 7) y `raidOmenLevel > 1` añade
  una oleada bonus. Como nuestros monstruos sustituyen a los Illagers en **todas** las oleadas
  (incluida la bonus), el escalado por nivel de botella se aplica solo.
- `Raider.removeWhenFarAway`/`requiresCustomPersistence` (vanilla) conservan los mobs y su
  persistencia al descargar/recargar chunks. La muerte notifica vía `Raider.die` → `removeFromRaid`.

## 15.10 Aislamiento de Trials y coexistencia con la defensa

- El mixin solo apunta a `Raid.spawnGroup`; sin referencias a TrialSpawner/OminousTrialSpawner/Trial
  Chambers (verificado en bytecode). Trials intactos.
- `AlliedHostilityRules.isHostileMonster` reconoce `BaseRaiderMob` como hostil válido (objetivo de los
  defensores) sin volver hostiles a los Illagers aliados. La botella ominosa nunca invoca defensores;
  defensa e incursión son independientes.

## 15.11 Renderers (cliente)

`com.datapackmobs.client.DatapackMobsClient` (ClientModInitializer) registra 12 renderers en
`BuiltInClientRegistries.ENTITY_RENDERER`. Reutilizan modelos/render states/texturas vanilla (sin
assets propios); las entidades custom no extienden las clases vanilla, por eso no se reutilizan los
renderers vanilla (tipados a `Zombie`/`Chicken`/etc.).

## 15.12 Archivos, compilación y prueba

- Código: `src/main/java/com/datapackmobs/raid/**` (+ `client/**`). Recursos:
  `mixins.datapack_mobs.raid.json`, `fabric.mod.json`, tag `burn_in_daylight.json`.
- Compilar (lo hace JuanJo): `.\gradlew.bat --no-daemon clean build --console=plain`; JAR en
  `build/libs/`. El agente NO lanza Gradle.
- Probar: ver `HANDOFF-raid-fase-b.md` §10 (timing de la botella, biomas, jockeys, equipamiento,
  aislamiento de Trials, coexistencia con defensa, persistencia).

## 15.13 Estado y pendientes

- Implementado y compilando; en refinamiento tras prueba en juego.
- Ajustes recientes: movimiento hacia el centro (ya no se quedan en el borde), cascos solares con más
  probabilidad, variedad por nivel de botella (I–V).
- Pendiente: validación en juego de oleadas múltiple (progresión 1→2→…), bossbar (progreso y contador)
  y balance de probabilidades.

--------------------------------------------------------------------------------

FIN DE LA ESPECIFICACIÓN

