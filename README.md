# Sistema de Bolsines

Proyecto Práctico de Aplicación Integrador — Diseño de Sistemas de Información (UTN FRC, 2026).

Sistema para registrar, enviar y seguir la documentación que circula entre la Comisión Médica Central (CMC) y las comisiones médicas jurisdiccionales (CMJ) mediante **bolsines** y **remitos**.

Proyecto grupal, **orientado a objetos** y construido a partir del **análisis y el diseño** del caso de uso: la implementación en Java sigue la vista estática y la vista dinámica de los diagramas (`DocumentosBase/Diagramas/`), con los mismos objetos y mensajes (boundary, gestor y entidades con su comportamiento), y las máquinas de estados de Bolsín y Remito validadas en el modelo. Para integrar los tres modelos de GPS Tracker, cada uno con una API distinta, se aplicó el **patrón Adapter (GoF)**: el gestor trabaja contra la interfaz `IAdaptadorGPS` y cada adaptador (`AdaptadorXTR4500L`, `AdaptadorNavTrackQX7A`, `AdaptadorGeoPulseMTR900`) traduce la respuesta de su modelo a un formato común (ADR-007).

## Alcance de esta entrega

- **Caso de uso asignado: CU 36 — Consultar seguimiento de bolsines** (grupo impar).
- Máquinas de estados de **Remito** y **Bolsín**.
- Al menos **2 flujos alternativos** del CU.
- **Persistencia real** y un **patrón GoF** acordado con el tutor.
- Seguimiento sobre un mapa con las ubicaciones de la API de GPS de la cátedra.

La especificación funcional completa está en `docs/requirements/` y la fuente original en `DocumentosBase/`.

### Enfoque: backend y diseño, frontend mínimo

El foco del proyecto está en el **backend** y en su correspondencia con los **diagramas UML** (vista estática, vista dinámica y máquinas de estados): ahí viven el modelo de objetos, el gestor del caso de uso, el patrón Adapter y los tests. El **frontend es deliberadamente simple**: una pantalla de login y una pantalla del CU (mapa, lista, filtros y confirmación del correo) que solo consumen la API REST, sin lógica de negocio propia. Su función es poder recorrer el caso de uso de punta a punta, no ser una interfaz terminada.

## Diagramas

El código se escribió a partir de estos diagramas: las clases, los métodos y el orden de los mensajes del gestor son los mismos que en las vistas. El recorrido mensaje por mensaje, con links al código, está en [`docs/flujo-cu36-paso-a-paso.md`](docs/flujo-cu36-paso-a-paso.md).

### Diseño con el patrón Adapter (2da entrega)

**Vista estática.** El gestor (*Client*) depende de la interfaz `IAdaptadorGPS` (*Target*). Cada adaptador implementa esa interfaz y envuelve el servicio de su modelo de GPS (*Adaptee*), que tiene su propia firma (`getBolsinLocation`, `retrieveTrackingData` y `fetchCargoPositions`).

![Vista estática con el patrón Adapter](docs/diagramas/vista-estatica-adapter.png)

**Vista dinámica.** El gestor crea el adaptador según el modelo configurado, le pasa los números de bolsín y recibe las ubicaciones ya traducidas a un formato común (`String[][]`).

![Vista dinámica con el patrón Adapter](docs/diagramas/vista-dinamica-adapter.png)

Originales en PDF: [`DocumentosBase/Diagramas/2da entrega/`](DocumentosBase/Diagramas/2da%20entrega/).

### Análisis (1ra entrega)

- [Vista estática esencial del CU 36](DocumentosBase/Diagramas/1era%20entrega/Copia%20de%20PPAI%20-%20Bolsines%20-%20RCU36-VistaEstatica-Escencial-Base.png)
- [Vista dinámica del CU 36](DocumentosBase/Diagramas/1era%20entrega/Copia%20de%20PPAI%20-%20Bolsines%20-%20RCU36-VistaDinamica-Base.png)
- [Máquinas de estados de Bolsín y Remito](DocumentosBase/Diagramas/1era%20entrega/Copia%20de%20PPAI%20-%20Bolsines%20-%20MaquinasDeEstadoBolsinRemito-Base.png)

<details>
<summary>Ver las máquinas de estados</summary>

![Máquinas de estados de Bolsín y Remito](DocumentosBase/Diagramas/1era%20entrega/Copia%20de%20PPAI%20-%20Bolsines%20-%20MaquinasDeEstadoBolsinRemito-Base.png)

</details>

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

## Cómo ejecutarlo paso a paso

Se necesitan **tres procesos corriendo a la vez**, cada uno en su propia terminal: la API de GPS de la cátedra (puerto 8080), el backend (8081) y el frontend (5173).

### 0. Requisitos

| Herramienta | Versión | Para verificar |
| --- | --- | --- |
| JDK | 17 o superior | `java -version` |
| Maven | 3.9 o superior | `mvn -v` |
| Node.js | 18 o superior | `node -v` |
| Git | cualquiera | `git --version` |

### 1. Clonar el repositorio

```bash
git clone https://github.com/cirogiordano17/Proyecto-Practico-de-Aplicacion---Bolsines.git
cd Proyecto-Practico-de-Aplicacion---Bolsines
```

### 2. Levantar la API de GPS de la cátedra (terminal 1)

El CU consulta la ubicación de los bolsines a la API de GPS que provee la cátedra. Se clona **fuera** de este proyecto y se deja corriendo en el puerto 8080:

```bash
git clone https://github.com/LiberaeMentis/dsi-api-bolsines.git
cd dsi-api-bolsines
./mvnw spring-boot:run        # en Windows (cmd/PowerShell): mvnw.cmd spring-boot:run
```

Para comprobar que responde (bolsín 101, modelo XTR-4500L):

```bash
curl -H "X-API-Key: sk_xtr_9F3a7C21bE6d4A10f2c8e5b7d913" "http://localhost:8080/api/xtr-4500l/getBolsinLocation?numeroBolsin=101&codigoComisionMedicaOrigen=CM-CBA-01"
```

### 3. Configurar y levantar el backend (terminal 2)

Copiar el archivo de ejemplo de variables de entorno. Trae las claves públicas de demostración de la cátedra y deja el correo en modo simulado, así que **no hace falta completar nada**:

```bash
cd backend
cp .env.example .env          # en Windows (cmd): copy .env.example .env
mvn spring-boot:run
```

Cuando el log muestre `Started BolsinesApplication`, la API queda en `http://localhost:8081/api`. En el primer arranque se crea la base H2 en `backend/data/` y se cargan los datos semilla (comisiones médicas, empleados, bolsines 101 a 113 y sus remitos).

Opcional, en `backend/.env`:
- `GPS_MODELO`: modelo de GPS que usa el Adapter (`XTR_4500L`, `NAVTRACK_QX_7A` o `GEOPULSE_MTR_900`). Hay que reiniciar el backend para que tome el cambio.
- `MAIL_SIMULADO=true` (por defecto): el correo al GCM se escribe en el log en lugar de enviarse. Para enviarlo de verdad, poner `false` y completar las variables `MAIL_*`.

### 4. Levantar el frontend (terminal 3)

```bash
cd frontend
npm install                   # solo la primera vez
npm run dev
```

Abrir **`http://localhost:5173`**. Usar `localhost` y no `127.0.0.1`: el backend solo acepta pedidos (CORS) desde `localhost`.

### 5. Recorrer el caso de uso

Iniciar sesión con alguno de los usuarios de demostración (contraseña = código de la CM):

| Usuario | Contraseña | Qué demuestra |
| --- | --- | --- |
| `eb.cm-cba-01` | `CM-CBA-01` | Flujo principal: el bolsín 101 en el mapa; 111 y 112 sin ubicación (A3 parcial) |
| `eb.cm-juj-01` | `CM-JUJ-01` | A1: la CM no tiene bolsines en tránsito |
| `ed.cm-cba-01` | `CM-CBA-01` | Sesión válida sin permiso para el CU |
| `eb.cm-ros-02`, `eb.cm-mdz-03`, … | Código de su CM | Un bolsín de la API por cada CM origen (102 a 110) |

Con `eb.cm-cba-01`: se ven los bolsines enviados en el mapa y en la lista, se puede filtrar por número de precinto o CM destino (con un precinto inexistente se ve A2) y, al seleccionar un bolsín, notificar su ubicación al GCM de la CM destino. El recorrido completo, paso a paso y con links al código, está en `docs/flujo-cu36-paso-a-paso.md`.

### 6. Correr los tests

```bash
cd backend
mvn test
```

Los tests de dominio (máquinas de estados, Adapter) no levantan Spring; los de gestor y API usan Spring Boot Test con el cliente de GPS simulado, así que **no necesitan la API de la cátedra corriendo**.

### Problemas frecuentes

- **El puerto 8080 u 8081 está ocupado:** quedó corriendo un proceso anterior; cerrarlo o cambiar el puerto del backend con `PORT` en `backend/.env`.
- **El login falla con 403:** se abrió el frontend por `127.0.0.1`; usar `http://localhost:5173`.
- **Ningún bolsín tiene ubicación:** la API de la cátedra no está levantada en el puerto 8080.
- **Volver a los datos iniciales:** detener el backend, borrar la carpeta `backend/data/` y volver a levantarlo; la semilla se recarga sola.

## Documentación

- `docs/constitution.md` — principios innegociables.
- `docs/architecture.md` — capas, dependencias y decisiones de diseño.
- `docs/domain.md` — glosario, entidades y máquinas de estados.
- `docs/requirements/` — casos de uso, reglas de negocio y requerimientos no funcionales.
- `docs/decisions/` — ADRs (stack, persistencia, integraciones y patrón GoF).
- `docs/historial/` — traspaso de las sesiones de trabajo.
- `specs/INDEX.md` — índice de specs.

## Estado

CU 36 implementado y entregado (2da entrega): flujo principal, flujos alternativos A1 a A5, patrón Adapter con los tres modelos de GPS y notificación por correo al GCM, con tests JUnit del dominio, los gestores y la API. Recorrido del flujo sobre el código: `docs/flujo-cu36-paso-a-paso.md`. El desarrollo siguió el flujo SDD descrito en `.opencode/skills/sdd/SKILL.md`.
