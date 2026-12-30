---
level: grande          # trivial | normal | grande | riesgoso
reason: Proyecto nuevo tras `init --new` (greenfield): hay que definir stack, soul, contexto, ADR de stack y primer commit; nada de eso existe aún.
mode: normal           # normal | rapido
started: 2026-12-30
---

## Objetivo
Primer resultado jugable: mod Fabric para Minecraft 26.4.1 donde Pillager, Vindicator, Evoker, Witch y Ravager se comportan como fuerzas aliadas de protección hasta la **Fase 1B** (combate aliado), en un mundo de prueba separado. Incluye: Fase 1 (no hostilidad vs jugador/aldeanos/Iron Golems, sin rediseño de raid, nombres/modelos/texturas sin cambio) + Fase 1B (Pillager ballesta vs monstruos hostiles, Vindicator hacha cuerpo a cuerpo, Evoker fangs/Vexes vs enemigos, Witch pociones de soporte distinguiendo undead/no-undead, Ravager sin destrucción de bloques, provocación individual sin cascada).

## Criterios de finalización
- [x] Inventory completado y registrado en este archivo
- [x] Entrevista de arranque respondida por la persona (todas las preguntas, de una vez)
- [x] docs/context/ (soul, glosario, mapa) borrador aceptado por la persona
- [x] ADR 0001 de stack aceptado por la persona
- .harness/overrides.json con comandos detectados (si la persona acepta)
- [x] Repo git local creado (`git init`, rama `dev` por defecto + rama `main`)
- [x] Persona crea repo remoto público y sube ramas `dev` y `main` con protección de ramas (yo no puedo crear repos remotos directamente)
- [x] Decisión SonarQube documentada (recomendación: no al inicio)
- [x] `node .harness/bin/harness.mjs verify` pasa (o la brecha queda en el reporte)
- [x] Primer commit con OK de la persona (o se declina)
- [ ] Propuesta de `init --without greenfield` en el reporte

## Decisiones
- **Primer resultado jugable:** Fase 1B completa (IA aliada protectora + combate aliado contra monstruos hostiles), mundo de prueba Fabric 26.4.1, sin tocar instalación de Minecraft.
- **Repo público:** lo crea la persona en GitHub/GitLab; yo preparo el repo local y le doy los comandos. Rama default `dev`; rama `main` también; protección de ramas en ambas (PR requerido, revisiones, branches actualizadas).
- **SonarQube:** **no al inicio** (overkill para un mod Fabric personal; requiere servidor y scanner, sin CI aún). Se revisa si el proyecto crece. Decisión documentada en ADR 0002 si se aplica después.

## Supuestos
- Stack: Java + Gradle (Fabric Loom) por dependencia de Fabric existente en el specs.
- La persona es dueño de la instancia de Minecraft y autoriza crear mundo de prueba con backup.
- Minecraft y mods existentes: solo lectura.

## Archivos tocados
- `.harness/task.md` (este archivo)

## Evidencia de verificación
## Pendientes

---

### Inventory (greenfield paso 1)

| Pieza | Estado | Nota |
| --- | --- | --- |
| git y remote | completo | Repositorio git con ramas dev, main, scaffold-wt, fabric-scaffold; remote en GitHub |
| README | completo | Existe en worktree scaffold-wt y docs/ |
| Código fuente | completo | Worktree scaffold-wt con src/main/java/com/datapackmobs/ (DatapackMobsMod, IA aliada con Mixins) |
| Manifiesto del stack | completo | build.gradle, gradle.properties, settings.gradle con Fabric Loom 1.20.2, Gradle 9.9.0, MC 26.4.1 |
| Pruebas | completo | JUnit 5 en src/test/java/com/datapackmobs/DatapackMobsModTest.java |
| CI | pendiente | Ninguna configurada todavía |
| `.env.example` | completo | Existe en worktree scaffold-wt |
| Reglas del proyecto en `AGENTS.md` | completo | Worktree scaffold-wt con reglas propias |
| `docs/context/` | completo | soul.md, glossary.md, map.md en docs/ |
| `docs/adr/` | completo | 0001-stack.md, 0002-sonarqube.md en docs/ |

### Entrevista (greenfield paso 2) — preguntas, de una vez

Responde todo junto, cada una con tu aceptación o ajuste:

1. **Goal y usuarios:** ¿Qué se quiere lograr en esta primera entrega y para quién?
   - *Recomendado:* Fase 0 — informe de compatibilidad y decisión arquitectónica motivada del mod de IA aliada (Pillager, Vindicator, Evoker, Witch, Ravager) sobre Minecraft 26.4.1 + Fabric. Usuario: JuanJo, dueño de la instancia.
2. **Stack:** ¿Lenguaje, framework y gestor de paquetes, y por qué?
   - *Recomendado:* Java + Gradle (Fabric Loom) para mod Fabric, porque el entorno existente depende de Fabric y el specs lo indica.
3. **Restricciones:** hosting, presupuesto, plazos, cumplimiento.
   - *Recomendado:* Workspace aislado local, mundo de prueba separado, Minecraft solo lectura (no tocar instala­ción ni mods existentes), reversibilidad (solo copiar JAR a `mods`).
4. **Nivel de riesgo del cambio:**
   - *Recomendado:* `grande` (este arranque).
5. **Plataforma de CI:**
   - *Recomendado:* ninguna por ahora (aún no hay git); se decide si procede.
6. **Reglas de negocio:**
   - *Recomendado:* las del specs (no atacar jugador ni aldeanos, provocación individual, nombres/modelos/texturas sin cambio, JAR reversible, mundo de prueba con backup).

Espera tu respuesta antes de seguir con el contexto, el ADR y el mínimo.
- verify 2026-12-30T17:10:48.824Z (normal): pass — no commands
- verify 2026-12-30T19:31:00.494Z (full): pass — no commands
