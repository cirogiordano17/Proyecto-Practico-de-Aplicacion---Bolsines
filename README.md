# Sistema de Bolsines

Proyecto Práctico de Aplicación Integrador — Diseño de Sistemas de Información (UTN FRC, 2026).

Sistema para registrar, enviar y seguir la documentación que circula entre la Comisión Médica Central (CMC) y las comisiones médicas jurisdiccionales (CMJ) mediante **bolsines** y **remitos**.

## Alcance de esta entrega

- **Caso de uso asignado: CU 36 — Consultar seguimiento de bolsines** (grupo impar).
- Máquinas de estados de **Remito** y **Bolsín**.
- Al menos **2 flujos alternativos** del CU.
- **Persistencia real** y un **patrón GoF** acordado con el tutor.
- Seguimiento sobre un mapa con las ubicaciones de la API de GPS de la cátedra.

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

### API de GPS de la cátedra

El seguimiento consume la API de GPS provista por la cátedra, que corre aparte en el puerto 8080:

```bash
git clone https://github.com/LiberaeMentis/dsi-api-bolsines.git
cd dsi-api-bolsines
./mvnw spring-boot:run
```

Prueba rápida (bolsín 101, modelo XTR-4500L):

```bash
curl -H "X-API-Key: sk_xtr_9F3a7C21bE6d4A10f2c8e5b7d913" "http://localhost:8080/api/xtr-4500l/getBolsinLocation?numeroBolsin=101&codigoComisionMedicaOrigen=CM-CBA-01"
```

### Backend

Copiar `backend/.env.example` a `backend/.env` (trae las claves públicas de la cátedra y el modelo de GPS) y levantar:

```bash
cd backend
mvn spring-boot:run
```

La API queda en `http://localhost:8081/api`. La base H2 se crea en `backend/data/bolsines.mv.db` y los datos semilla se cargan al arrancar.

**Migración a la semilla de la revisión 2 (una sola vez):** si tu base todavía tiene los datos anteriores (CMC, CMJ1 a CMJ3 y bolsines 1001 a 1006), detené el backend, borrá la carpeta `backend/data/` y volvé a levantarlo. La semilla no borra datos por su cuenta.

**Migración de la revisión 3 (una sola vez, RF-045c):** el número de precinto del bolsín pasó de texto a entero y el peso a `float`. Hibernate (`ddl-auto=update`) no cambia el tipo de una columna existente, así que si tu base se creó antes del 2026-11-17 (precinto como texto), detené el backend, borrá la carpeta `backend/data/` y volvé a levantarlo. Los precintos de la semilla (`600101` en adelante) conservan su valor.

Usuarios de demostración (contraseña = código de la CM):

| Usuario | Contraseña | Qué demuestra |
| --- | --- | --- |
| `eb.cm-cba-01` | `CM-CBA-01` | Flujo principal: 101 en el mapa; 111 y 112 sin ubicación (A3 parcial) |
| `eb.cm-juj-01` | `CM-JUJ-01` | A1: sin bolsines en tránsito |
| `ed.cm-cba-01` | `CM-CBA-01` | Sesión válida sin permiso para el CU |
| `eb.cm-ros-02`, `eb.cm-mdz-03`, … | Código de su CM | Un bolsín de la API por cada CM origen (102 a 110) |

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
