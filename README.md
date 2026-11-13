# Sistema de Bolsines

Proyecto Práctico de Aplicación Integrador — Diseño de Sistemas de Información (UTN FRC, 2026).

Sistema para registrar, enviar y seguir la documentación que circula entre la Comisión Médica Central (CMC) y las comisiones médicas jurisdiccionales (CMJ) mediante **bolsines** y **remitos**.

## Alcance de esta entrega

- **Caso de uso asignado: CU 36 — Consultar seguimiento de bolsines** (grupo impar).
- Máquinas de estados de **Remito** y **Bolsín**.
- Al menos **2 flujos alternativos** del CU.
- **Persistencia real** y un **patrón GoF** acordado con el tutor.
- Seguimiento sobre un mapa con datos simulados del GPS Tracker.

La especificación funcional completa está en `docs/requirements/` y la fuente original en `DocumentosBase/`.

## Stack

| Capa | Tecnología |
| --- | --- |
| Backend | Java 17 · Spring Boot 3 · Spring Web · Spring Data JPA · Spring Mail · Lombok |
| Base de datos | H2 en archivo (`backend/data/`) |
| Frontend | React 18 · Vite 5 · MUI 5 · Axios · Leaflet |
| Tests | JUnit 5 · Spring Boot Test |

## Estructura

```
DSI-PPAI-Bolsines/
├── backend/            API REST en Spring Boot
├── frontend/           Aplicación React + Vite + MUI
├── docs/               Constitución, arquitectura, dominio, requisitos y ADRs
├── specs/              Specs de Spec-Driven Development
├── DocumentosBase/     PDFs originales de la cátedra (no se editan)
├── AGENTS.md           Reglas para los agentes
├── MEMORY.md           Estado y decisiones del proyecto
└── manifest.md         Stack, comandos y puertas de calidad
```

Detalle de capas y dependencias: `docs/architecture.md`.

## Cómo levantar el proyecto

Requisitos: JDK 17, Maven 3.9+ y Node 18+.

### Backend

```bash
cd backend
mvn spring-boot:run
```

La API queda en `http://localhost:8080/api`. La base H2 se crea en `backend/data/bolsines.mv.db` y los datos semilla se cargan al arrancar.

### Frontend

```bash
cd frontend
npm install
npm run dev
```

La aplicación queda en `http://localhost:5173` y redirige `/api` al backend.

### Tests

```bash
cd backend
mvn test
```

## Documentación

- `docs/constitution.md` — principios innegociables.
- `docs/architecture.md` — capas, dependencias y decisiones de diseño.
- `docs/domain.md` — glosario, entidades y máquinas de estados.
- `docs/requirements/` — casos de uso, reglas de negocio y requerimientos no funcionales.
- `docs/decisions/` — ADRs (stack, persistencia, integraciones y patrón GoF).
- `docs/historial/` — traspaso de las sesiones de trabajo.
- `specs/INDEX.md` — índice de specs.

## Estado

Estructura y documentación inicial. Sin funcionalidades implementadas todavía; el desarrollo sigue el flujo SDD descrito en `.opencode/skills/sdd/SKILL.md`.
