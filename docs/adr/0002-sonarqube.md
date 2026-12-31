# ADR 0002 — SonarQube

## Estado
Decidido: no usar SonarQube al inicio.

## Contexto
El proyecto es un mod Fabric personal para Minecraft 26.4.1. No tiene servidor de CI,
ni escáner configurado, ni pipeline automatizado. SonarQube requiere servidor y scanner,
y su configuración inicial es overkill para un proyecto de una persona en Fase 0/1.

## Opciones consideradas
| Opción | Descripción | Por qué se descarta / elige |
|--------|-------------|-----------------------------|
| SonarQube ahora | Servidor + scanner + análisis estático en el build | Overkill sin CI; requiere infraestructura que no existe aún |
| No usar SonarQube (por ahora) | Posponer hasta que el proyecto crezca o tenga CI | **Elegido.** Se revisa si el proyecto crece. |

## Decisión
No integrar SonarQube en esta entrega. Se revisa la decisión si el proyecto crece o si se añade CI en el futuro. Si se aplica después, documentarse en un ADR sucesivo.

## Consecuencias
- No hay análisis estático automático de calidad de código en el build.
- La calidad se asegura con pruebas unitarias (JUnit 5) y revisión manual (CTO review).
- Se puede agregar SonarQube posteriormente sin cambios estructurales al proyecto.

## Alternativas revisadas
Ninguna adicional.
