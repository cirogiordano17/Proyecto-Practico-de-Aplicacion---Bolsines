# MEMORY.md — Sistema de Bolsines

## Estado actual
- Proyecto creado el 2026-11-13: documentación, harness y estructura inicial (backend Spring Boot + frontend React/Vite/MUI).
- Repositorio git inicializado. Todavía no hay funcionalidades implementadas ni spec aprobada.
- Caso de uso asignado: CU 36 — Consultar seguimiento de bolsines (grupo impar).

## Decisiones
- Backend Spring Boot 3 + JPA + H2 archivo con la estructura de RedSismica (entidades con lógica, gestor transaccional): es el modelo que el equipo ya conoce. Ver ADR-001 y ADR-002.
- Frontend React + Vite + MUI: permite mapa, filtros y wizard sin pelear con el DOM; estructura tomada de AdministracionDeCampos.
- Harness dentro del proyecto para que `DSI-PPAI-Bolsines` sea autocontenido y versionable.
- Patrón GoF propuesto: Observer para notificaciones de cambios de estado y Adapter para los tres modelos de GPS Tracker. Pendiente de aprobación del tutor (ADR-004).
- Mapas con Leaflet + OpenStreetMap (sin API key); el ERS menciona Google Maps, se valida con el tutor (ADR-003).
- Se quitó `grill-me` (skill roto) y la copia duplicada de `find-skills`; la API key de Context7 pasó a variable de entorno.

## Estructura
- `backend/src/main/java/com/utn/bolsines/`: `modelo`, `repositorio`, `gestor`, `api`, `patrones`, `servicio`, `config`.
- `frontend/src/`: `api`, `componentes`, `paginas`, `tema`.
- `docs/`: constitución, arquitectura, dominio, requisitos y ADRs.
- `docs/historial/2026-11-13-inicializacion.md`: qué se hizo y resolvió en el arranque del proyecto.

## Próximos pasos
1. Escribir la spec `001-seguimiento-bolsines` con `/sdd-spec`.
2. Confirmar con el tutor el patrón GoF y el proveedor de mapas.
3. Implementar el CU 36 y sus flujos alternativos.

## Errores a evitar
- Usar `new Date()`/`Instant.now()` sin `Clock` o fechas sin zona: desfase de horas o días.
- Serializar entidades JPA con relaciones lazy (JSON infinito o `LazyInitializationException`): usar DTOs.
- Hardcodear la API key del GPS o las credenciales SMTP: van por entorno.
- Permitir transiciones de estado sin validar la máquina de estados.
- Combinar `AUTO_SERVER=TRUE` con `DB_CLOSE_ON_EXIT=FALSE` en la URL de H2: la base no abre y Spring no arranca.
