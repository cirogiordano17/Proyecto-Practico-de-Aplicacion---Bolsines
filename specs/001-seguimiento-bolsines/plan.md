# Plan 001 — Consultar seguimiento de bolsines (CU 36)

Estado: aprobado — revisión 2 (Adapter + API de GPS de la cátedra) implementada el 2026-11-17 (T12 a T17)
Spec de referencia: `specs/001-seguimiento-bolsines/spec.md` (revisión 2 aprobada, D-18 a D-22)
Alcance del plan: **v1 sin patrones de diseño** (secciones 1 a 12) + **revisión 2** (sección 13, que **prevalece** sobre lo que contradiga en las secciones anteriores). Estado real: T1 a T11 implementadas; v1 cerrada (211 tests backend; build y flujos de UI verificados en escritorio y 375 px).

Este documento es de implementación. No agrega requisitos: cada artefacto declara qué RF, NRF o caso límite de la spec materializa, o a qué operación del Anexo A corresponde.

## 1. Resumen del enfoque

El CU 36 se resuelve como una **consulta de solo lectura** con un único efecto externo: el correo al GCM destino. El gestor `GestorConsultarSeguimientoBolsines` orquesta el caso de uso dentro de una transacción: identifica al empleado logueado y su CM, obtiene los bolsines de esa CM, **recorre directamente** la colección y el historial de cambios de cada bolsín aplicando el filtro por precinto y CM destino durante el recorrido (RF-022b), pide las ubicaciones a una **única** implementación de `InterfazGPS` que resuelve internamente los tres modelos del ERS (D-15), arma los parámetros del mapa por `InterfazGoogleMaps` y delega la notificación en el CU 31 (`InterfazCUNotificarUbicacionBolsin`). El estado de un bolsín **no se guarda ni se interpreta en el bolsín**: se resuelve por la cadena `buscarCambioEstadoActual() → sosActual() → sosEnviado() → esEnviado()` y se expone en `Bolsin.esEnviado()` (D-17). El estado inicial lo resuelve la propia entidad con el `EstadoRepository` (D-16). El backend expone una API REST con DTOs (nunca entidades) y el frontend React muestra una pantalla de inicio de sesión y otra de seguimiento con mapa, listado, filtros, selección y diálogo de confirmación. El GPS y el correo se simulan: un simulador REST propio reproduce los tres formatos y la implementación de correo registra el mensaje en el log. Los datos semilla se cargan por clave natural y de forma idempotente.

## 2. Arquitectura

### 2.1 Backend por capas

Paquete base `com.utn.bolsines`, tal como lo fija `docs/architecture.md`.

| Paquete | Responsabilidad en este CU | Puede depender de |
| --- | --- | --- |
| `modelo` | Entidades JPA con su lógica: máquinas de estados de `Bolsin` y `Remito` (D-11), resolución del estado por cadena —`buscarCambioEstadoActual()`, `sosActual()`, `sosEnviado()`, `esEnviado()`—, `Estado.esEnviado()`, `Empleado.esTuCM()`/`sosGCM()`/`esTuUsuario()`, `ComisionMedica.getCodigo()`, `Sesion.getUsuarioLogueado()`. Excepciones de negocio. | Solo `repositorio` para `EstadoRepository` en los constructores (D-16). |
| `repositorio` | Interfaces `JpaRepository` y consultas derivadas o JPQL. Sin reglas de negocio. | `modelo`. |
| `patrones` | **Existe pero no se usa en la v1** (D-14): conserva `IIterador`, `IAgregado`, `IteradorBolsines` e `IteradorCambiosEstado` implementados en T4, sin uso desde `modelo` ni desde el gestor. | `modelo`. |
| `servicio` | Fronteras con lo externo: `InterfazGPS` con **una sola** implementación que resuelve los tres modelos (D-15), `InterfazCUNotificarUbicacionBolsin` con una sola implementación de correo, `InterfazGoogleMaps` + servicio de mapa, `PasswordHasher`. | `modelo`, `config`. |
| `gestor` | Casos de uso: `GestorConsultarSeguimientoBolsines` (transaccional), `GestorSesion` (login/logout). Único punto transaccional y único lugar donde se aplican permisos. | `modelo`, `repositorio`, `servicio`. |
| `api` | `SesionController`, `SeguimientoController`, `SimuladorGpsController`, `ManejadorErroresRest`, DTOs de entrada/salida. | `gestor`, DTOs. |
| `config` | `BootstrapData` (semilla idempotente), `ClockConfig` (reloj con zona), `WebConfig` (CORS al frontend local). | Todo lo anterior. |

### 2.2 Reglas de dependencia

- `api` no toca repositorios ni entidades: traduce HTTP a llamadas del gestor y devuelve DTOs. La sesión viaja por el encabezado `X-Sesion-Id` y se resuelve en el gestor, no en el controller.
- `gestor` no conoce HTTP, `ResponseEntity` ni DTOs: recibe y devuelve tipos del dominio o valores simples.
- **Excepción aceptada — `modelo` → `repositorio` (D-16):** los constructores de `Bolsin` y `Remito` reciben `EstadoRepository` y resuelven el estado `Creado` desde la base, en lugar de recibir un `Estado` ya resuelto por el llamador. Consecuencia: la capa de modelo deja de ser independiente y se forma una dependencia circular de paquetes (`repositorio` ya depende de `modelo` por las entidades). Se acepta porque el estado inicial debe salir del catálogo persistido y no de una cadena en el código; se acota usándolo **solo** en los constructores.
- **Mitigación en tests (D-16):** los tests de dominio **no levantan Spring**; reciben un doble de `EstadoRepository` (`DominioFixtures.estadoRepository()`), un objeto que responde `Optional` según nombre y ámbito. NRF-007 se mantiene.
- `modelo` no conoce Spring Web ni servicios externos. Las máquinas de estados rechazan transiciones inválidas con excepción de negocio y registran `CambioEstadoBolsin` con empleado y fecha/hora.
- Las interfaces de `servicio` son las del Anexo A (`InterfazGPS`, `InterfazCUNotificarUbicacionBolsin`, `InterfazGoogleMaps`); sus implementaciones son intercambiables y el gestor solo ve la interfaz.
- Las entidades nunca se serializan: `spring.jpa.open-in-view=false` obliga a mapear a DTOs dentro de la transacción del gestor.
- Las fechas se generan **solo** en el servidor con el `Clock` inyectado (zona `America/Argentina/Buenos_Aires`); el frontend formatea lo recibido y no calcula "hoy" (RF-048, NRF-005).
- **Sin patrones GoF en la v1 (D-14):** ninguna clase de `modelo`, `gestor`, `servicio` ni `api` importa `patrones.*`.

### 2.3 Frontend

| Carpeta | Responsabilidad |
| --- | --- |
| `src/api` | Cliente Axios con `baseURL` `/api`, inyección del encabezado `X-Sesion-Id`, normalización de errores del backend y del mensaje en español. |
| `src/paginas` | `PantallaInicioSesion` y `PantallaSeguimientoBolsines` (frontera `InterfazConsultarSeguimientoBolsines`). |
| `src/componentes` | Mapa, listado, filtros, indicador de filtros, popup de detalle del marcador, diálogo de confirmación, avisos de estado y encabezado de la CM. |
| `src/tema` | Tema MUI existente. |

El identificador de sesión vive en una variable de módulo del cliente (memoria de la pestaña), nunca en `localStorage`, `sessionStorage` ni cookies (RF-003, CL-013).

### 2.4 Flujo de una consulta

1. El EB inicia sesión: `POST /api/sesiones`; el gestor verifica credenciales, persiste `Sesion` y devuelve el identificador.
2. El frontend pide `GET /api/seguimiento/bolsines` con el encabezado de sesión y los filtros opcionales. El gestor valida rol EB y CM asignada, obtiene los bolsines de la CM con `BolsinRepository` y los recorre directamente aplicando el filtro (RF-022b, RF-023, RF-024).
3. El gestor devuelve la CM, el total, los mostrados y el listado; si no hay bolsines, responde vacío con mensaje (A1).
4. El frontend pide `POST /api/seguimiento/ubicaciones` con los números visibles. El gestor llama a la única implementación de `InterfazGPS`, que elige el modelo del bolsín y normaliza; las respuestas inválidas se descartan.
5. La respuesta trae ubicaciones, bolsines sin ubicación y los parámetros del mapa. El frontend dibuja los marcadores y mantiene el listado.
6. Al seleccionar y confirmar, `POST /api/seguimiento/notificaciones` verifica con `esEnviado()` que el bolsín siga en tránsito, resuelve CM destino y GCM, arma el mensaje con el detalle de documentación (RF-031b) y lo entrega a la implementación de correo.

## 3. Inventario de artefactos

Rutas del backend relativas a `backend/src/main/java/com/utn/bolsines/`; tests relativos a `backend/src/test/java/com/utn/bolsines/`; frontend relativo a `frontend/src/`.

### 3.1 Modelo (`modelo/`)

| Archivo | Clase / clave | Cubre |
| --- | --- | --- |
| `modelo/Usuario.java` | `Usuario` (Entity) — `nombre`, `password`; `getPassword()` solo para verificar credenciales | RF-001, RF-002, NRF-006; A.5 #13 |
| `modelo/Rol.java` | `Rol` (Entity) — `nombre`, `descripcion`; `esGCM()` | RF-008, RF-030; A.5 #12 |
| `modelo/ComisionMedica.java` | `ComisionMedica` (Entity) — `codigo`, `nombre`, `direccion`, `telefono`, `correoElectronico`; `getNombre()`, `esTuNombre()`, `getCodigo()` | RF-009, RF-024, RF-033; A.5 #10 |
| `modelo/Empleado.java` | `Empleado` (Entity) — `nombre`, `apellido`, `email`; `getEmail()`, `sosGCM()`, `obtenerNombreCM()`, `esTuUsuario()`, `esTuCM()` | RF-001, RF-007, RF-008, RF-030; A.5 #11 |
| `modelo/Sesion.java` | `Sesion` (Entity) — `fechaHoraInicio`, `fechaHoraFin`; `getUsuarioLogueado()`; creación y cierre (desviación D-7) | RF-001, RF-003, RF-004, RF-005; A.5 #14 |
| `modelo/Estado.java` | `Estado` (Entity) — `nombre`, `descripcion`, `ambito`; `esEnviado()`; **constantes con los nombres de estado** de ambos ámbitos (movidas desde `Bolsin` y `Remito`, T5) | RF-010, RF-010b a RF-010d, RF-044; A.5 #9 |
| `modelo/Bolsin.java` | `Bolsin` (Entity) — `fecha`, `numeroBolsin`, `numeroPrecinto`, `peso`; 11 operaciones del Anexo A.5, con las 6 de comando de la máquina de estados; `new()` recibe `EstadoRepository` (D-16); `esEnviado()` (D-17) | RF-010, RF-010b, RF-010d, RF-011, RF-012, RF-022b, RF-042; D-11, D-16, D-17 |
| `modelo/Remito.java` | `Remito` (Entity) — `fecha`, `numero`; 7 operaciones, con la máquina de estados; `new()` recibe `EstadoRepository` (D-16) | RF-010c, RF-031b, RF-042; D-9, D-11, D-16 |
| `modelo/CambioEstadoBolsin.java` | `CambioEstadoBolsin` (Entity) — `fechaHoraInicio`, `fechaHoraFin`, `estado`, `responsableCE`; `sosActual()`, `sosEnviado()` | RF-010, RF-010d, RF-022b, NRF-005, CL-003; A.5 #8 |
| `modelo/Documentacion.java` | `Documentacion` (Entity) — `numero`, `tipoDocumento`, `cmOrigen` (D-12) | RF-031b, RF-044; D-12 |
| `modelo/DetalleRemito.java` | `DetalleRemito` (Entity) — `remito`, `documentacion` (D-12) | RF-031b, RF-044; D-12 |
| `modelo/TipoDocumento.java` | `TipoDocumento` (Entity) — `codigo`, `nombre` (D-12) | RF-031b, RF-044; D-12 |
| `modelo/excepciones/ErroresDeNegocio.java` | Base `ErrorDeNegocioException` + subclases anidadas `RecursoNoEncontrado`, `PermisoDenegado`, `TransicionInvalidaException`, `ConflictoDeEstado`, `IntegracionFallida` | RF-008, RF-010b, RF-033, RF-034; NRF-009 |

### 3.2 Repositorios (`repositorio/`)

| Archivo | Clave | Cubre |
| --- | --- | --- |
| `repositorio/BolsinRepository.java` | `findByOrigenCodigo` (con `@EntityGraph` de `cambioEstado`, `cambioEstado.estado`, `origen`, `destino`), `findByNumeroBolsin` | RF-010, RF-011, RF-028, RF-042 |
| `repositorio/CambioEstadoBolsinRepository.java` | Tras T5: consultas **JPQL sobre `Bolsin.cambioEstado`** (`findByBolsinId` ya no puede derivarse porque la asociación es unidireccional). Historial ordenado y cambio vigente | RF-010, RF-010d, RF-022b, CL-003 |
| `repositorio/RemitoRepository.java` | `findByBolsinNumeroBolsin` | RF-031b |
| `repositorio/EstadoRepository.java` | `findByNombreAndAmbito` — **usado por los constructores de `Bolsin` y `Remito` (D-16)** y por la semilla | RF-010b, RF-010c, RF-010, RF-044 |
| `repositorio/ComisionMedicaRepository.java` | `findByCodigo` | RF-009, RF-024 |
| `repositorio/EmpleadoRepository.java` | `findByUsuarioNombre`, `findByAsignadoACodigoAndRolNombre` | RF-001, RF-007, RF-030 |
| `repositorio/RolRepository.java` | `findByNombre` | RF-008, RF-044 |
| `repositorio/UsuarioRepository.java` | `findByNombre` | RF-001, RF-002 |
| `repositorio/SesionRepository.java` | `findByIdAndFechaHoraFinIsNull` | RF-004, RF-005 |
| `repositorio/DocumentacionRepository.java` | `findByNumero` | RF-044 (semilla) |
| `repositorio/DetalleRemitoRepository.java` | `findByRemitoNumero` | RF-031b |
| `repositorio/TipoDocumentoRepository.java` | `findByCodigo` | RF-044 (semilla) |

### 3.3 Patrones (`patrones/`) — existentes, **sin uso en la v1** (fase 2)

> **Revisión 2:** el Iterator se elimina (D-20) y `patrones/` pasa a contener el Adapter. Ver §13.2.

Código de T4 conservado en el repositorio por decisión del usuario. **No se borra y no se usa**: ninguna entidad lo implementa ni el gestor lo invoca (D-14). Se retoma en la fase 2.

| Archivo | Clase / clave | Estado |
| --- | --- | --- |
| `patrones/IIterador.java` | `IIterador` — `primero()`, `siguiente()`, `haFinalizado()`, `comprobarFiltro()`, `elementoActual()`, `posicion` | Existente, fase 2 (A.5.1 #15) |
| `patrones/IAgregado.java` | `IAgregado` — `crearIterador(elementos)` | Existente, fase 2 (A.5.1 #16) |
| `patrones/IteradorBolsines.java` | Iterador concreto sobre bolsines, con el filtro por precinto exacto y CM destino (Y lógico) | Existente, fase 2; su lógica es la referencia de la semántica de RF-023 a RF-025 |
| `patrones/IteradorCambiosEstado.java` | Iterador concreto sobre `CambioEstadoBolsin` | Existente, fase 2 |

Sin adaptadores por modelo de GPS en la v1: `SelectorAdaptadorGps` y las tres clases de adaptador no existen como artefactos (D-15).

### 3.4 Servicios, integraciones y simulador (`servicio/`)

> **Revisión 2:** `InterfazGPS` y `GpsTrackerClient` se eliminan; los reemplazan `IAdaptadorGPS` y sus tres adaptadores (§13.2).

| Archivo | Clase / clave | Cubre |
| --- | --- | --- |
| `servicio/InterfazGPS.java` | `InterfazGPS` — `obtenerDatosLocalizacion(...)` devuelve una ubicación normalizada de cuatro datos o un "sin ubicación" con motivo | RF-014, RF-015, RF-017; A.5 #4 |
| `servicio/GpsTrackerClient.java` | **Única** implementación de `InterfazGPS` (D-15): decide el modelo del bolsín con la regla determinista P-1 y, con `if/else`, invoca `getBolsinLocation()`, `retrieveTrackingData()` o `fetchCargoPositions()` con los parámetros de la tabla de RF-014, autentica con la clave de API y normaliza los tres formatos | RF-014, RF-015, RF-016, RF-017; D-4, D-15 |
| `servicio/InterfazCUNotificarUbicacionBolsin.java` | `InterfazCUNotificarUbicacionBolsin` — `enviarCorreo(...)` | RF-031, RF-031b; A.5 #3 |
| `servicio/CorreoUbicacionBolsin.java` | Única implementación de la frontera en la v1 (D-14): resuelve destinatario, arma el mensaje con bolsín, última actualización, coordenadas y documentación, y lo entrega a Spring Mail; con `app.mail.simulado=true` lo registra en el log | RF-030, RF-031, RF-031b, RF-033, RF-034, RF-043, NRF-010; D-3, D-8 |
| `servicio/InterfazGoogleMaps.java` | `InterfazGoogleMaps` — `obtenerMapa(...)`; devuelve centro, zoom y marcadores, no un objeto de Google | RF-019, RF-049; A.5 #5; D-4 |
| `servicio/OpenStreetMapService.java` | Implementación de `InterfazGoogleMaps`: calcula centro y zoom a partir de las ubicaciones | RF-019, RF-020, RF-049 |
| `servicio/PasswordHasher.java` | Contrato `hash(...)` / `matches(...)`; implementación PBKDF2 del JDK con sal por usuario (D-P1 resuelta) | RF-001, NRF-006 |

### 3.5 Gestores (`gestor/`)

| Archivo | Clase / clave | Cubre |
| --- | --- | --- |
| `gestor/GestorSesion.java` | `iniciarSesion`, `obtenerSesionActual`, `cerrarSesion`; valida credenciales y persiste `Sesion` | RF-001 a RF-005; D-7 |
| `gestor/GestorConsultarSeguimientoBolsines.java` | Los 13 atributos y las 11 operaciones del Anexo A.5: `comprobarEBLogueadoYBuscarSuCM()`, `obtenerBolsinesCMUsuarioLogueado()`, `obtenerBolsinesEnviados()`, `solicitarDatosLocalizacion()`, `obtenerMapa()`, `tomarSeleccionBolsinYFiltros()`, `tomarConfirmacion()`, `notificarGCMDestino()`, `informarEjecucionExitosa()`, `finCU()`; recorre y filtra directamente (RF-022b); `@Transactional(readOnly = true)` salvo la notificación | RF-006 a RF-035, RF-037 a RF-042 |

### 3.6 API (`api/`)

| Archivo | Clase / clave | Cubre |
| --- | --- | --- |
| `api/SesionController.java` | `POST /sesiones`, `GET /sesiones/actual`, `DELETE /sesiones/actual` | RF-001 a RF-005 |
| `api/SeguimientoController.java` | `GET /seguimiento/bolsines`, `GET /seguimiento/comisiones-destino`, `POST /seguimiento/ubicaciones`, `POST /seguimiento/notificaciones` | RF-006 a RF-035, RF-037 a RF-039 |
| `api/SimuladorGpsController.java` | Los tres endpoints del ERS + interruptor de fallos | RF-014 a RF-017, RF-046; D-4 |
| `api/ManejadorErroresRest.java` | `@RestControllerAdvice`: traduce excepciones de negocio a 400/401/403/404/409/502 con mensaje en español y cuerpo uniforme | RF-008, RF-033, RF-034, NRF-009, NRF-006 |
| `api/dto/LoginRequest.java` | `usuario`, `password` | RF-001 |
| `api/dto/SesionResponse.java` | `sesionId`, `usuario`, `rol`, `comisionMedica` | RF-003, RF-007, RF-009 |
| `api/dto/ComisionMedicaDto.java` | `codigo`, `nombre`, `correoElectronico` (sin datos internos) | RF-009, RF-024 |
| `api/dto/BolsinEnTransitoDto.java` | `numeroBolsin`, `numeroPrecinto`, `cmOrigen`, `cmDestino`, `estado`, `fechaHoraUltimoCambio` | RF-012, RF-020, RF-028, NRF-005 |
| `api/dto/BolsinesResponse.java` | `cm`, `total`, `mostrados`, `filtros`, `comisionesDestino`, `bolsines`, `mensaje` | RF-009, RF-013, RF-021 a RF-027, RF-035, RF-036 |
| `api/dto/FiltrosDto.java` | `precinto`, `cmDestino` aplicados | RF-023, RF-024, RF-027 |
| `api/dto/UbicacionesRequest.java` | `numerosBolsines` (reintento = solo los que fallaron) | RF-014, RF-039 |
| `api/dto/UbicacionDto.java` | `numeroBolsin`, `latitud`, `longitud`, `fechaHoraActualizacion` | RF-015, RF-019, RF-020, RF-048 |
| `api/dto/SinUbicacionDto.java` | `numeroBolsin`, `motivo` (`SIN_RESPUESTA`, `FUERA_DE_RANGO`, `DATOS_INCOMPLETOS`, `TIEMPO_AGOTADO`) | RF-017, RF-037, RF-038, CL-007, CL-008 |
| `api/dto/MapaDto.java` | `centro`, `zoom`, `marcadores` (parámetros de dibujo) | RF-019, RF-020, RF-049 |
| `api/dto/UbicacionesResponse.java` | `ubicaciones`, `sinUbicacion`, `mapa`, `mensaje` | RF-018, RF-019, RF-037, RF-038, RF-039 |
| `api/dto/NotificacionRequest.java` | `numeroBolsin` | RF-028, RF-029, CL-015 |
| `api/dto/NotificacionResponse.java` | `destinatario`, `numeroBolsin`, `fechaHora`, `mensaje` | RF-031, RF-031b, RF-032, RF-048 |
| `api/dto/FalloGpsRequest.java` | `modo` (`NINGUNO`, `UN_BOLSIN`, `TODOS`), `numeroBolsin` | RF-046; D-4 |
| `api/dto/ErrorResponse.java` | `codigo`, `mensaje`, `detalles` | NRF-009 |

### 3.7 Configuración (`config/`)

| Archivo | Clave | Cubre |
| --- | --- | --- |
| `config/ClockConfig.java` | Bean `Clock` con zona `America/Argentina/Buenos_Aires` | RF-048, NRF-005 |
| `config/WebConfig.java` | CORS restringido a `http://localhost:5173` | NRF-006 |
| `config/BootstrapData.java` | Semilla idempotente por clave natural (sección 9); crea los bolsines con el constructor de D-16 y aplica `cerrar()`/`enviar()` con los `Estado` del catálogo | RF-044, RF-045, RF-046, RF-010b; NRF-008 |

### 3.8 Frontend

| Archivo | Clave | Cubre |
| --- | --- | --- |
| `api/cliente.js` | Instancia Axios, encabezado `X-Sesion-Id` en memoria, normalización de errores | RF-003, RF-004, NRF-009 |
| `api/sesion.js` | `iniciarSesion`, `obtenerSesionActual`, `cerrarSesion` | RF-001 a RF-005 |
| `api/seguimiento.js` | `obtenerBolsines`, `obtenerComisionesDestino`, `obtenerUbicaciones`, `notificar` | RF-011 a RF-039 |
| `paginas/PantallaInicioSesion.jsx` | Formulario de login, error de credenciales, estado de carga | RF-001, RF-002, RF-047 |
| `paginas/PantallaSeguimientoBolsines.jsx` | Frontera `InterfazConsultarSeguimientoBolsines` y sus 10 operaciones | RF-006 a RF-042, RF-047, RF-050 |
| `componentes/EncabezadoCM.jsx` | `lblCMUsuarioLogueado` + usuario + cerrar sesión | RF-007, RF-009, RF-047 |
| `componentes/FiltrosBolsines.jsx` | Filtro por precinto y por CM destino, validación numérica, limpiar | RF-021, RF-023 a RF-026, CL-006 |
| `componentes/IndicadorFiltros.jsx` | Filtros activos y contador mostrados/total | RF-027 |
| `componentes/MapaBolsines.jsx` | `componenteMapa`: marcadores, popup con resumen del bolsín y botón de notificación, tolerancia a fallo de tiles | RF-018 a RF-020, RF-028, RF-029, RF-037, RF-038, RF-049, CL-011, CL-014, CL-015 |
| `componentes/ListaBolsines.jsx` | `datosBolsinesEnviados`: listado sincronizado con el mapa; al seleccionar, abre el popup del bolsín | RF-021, RF-028, RF-036, RF-037, RF-038 |
| `componentes/DialogoConfirmacionCorreo.jsx` | Pregunta de envío, confirmar/cancelar, bloqueo durante el envío | RF-029, RF-032, RF-034, RF-041, CL-005 |
| `componentes/AvisoEstado.jsx` | `lblMensajeExitoso`, carga, vacío, error con reintento | RF-032, RF-035 a RF-039, RF-050, NRF-002 |
| `App.jsx` | Estado de sesión y alternancia login/seguimiento (sin router nuevo) | RF-003, RF-004, CL-012, CL-013 |

### 3.9 Tests

| Archivo | Tipo | Cubre |
| --- | --- | --- |
| `modelo/DominioFixtures.java` | Apoyo sin Spring — agrega el doble `estadoRepository()` (D-16) | RF-010b a RF-010d |
| `modelo/BolsinTest.java` | Dominio sin Spring (con doble de `EstadoRepository`) | RF-010, RF-010b, RF-010d, RF-011, RF-012; D-11, D-16, D-17 |
| `modelo/RemitoTest.java` | Dominio sin Spring (con doble de `EstadoRepository`) | RF-010c; D-11, D-16 |
| `modelo/CambioEstadoBolsinTest.java` | Dominio sin Spring | RF-010, RF-010d, NRF-005, CL-003 |
| `modelo/IdentidadTest.java` | Dominio sin Spring | RF-001, RF-007, RF-008, RF-030, NRF-006 |
| `patrones/IteradorBolsinesTest.java` | Dominio sin Spring — **respaldo de fase 2**, no cubre la v1 | Semántica de referencia de RF-023 a RF-027, CL-006, CL-009 |
| `patrones/IteradorCambiosEstadoTest.java` | Dominio sin Spring — **respaldo de fase 2**; T5 quita las aserciones de realización en las entidades | Semántica de referencia de RF-010, CL-003 |
| `servicio/GpsTrackerClientTest.java` | Dominio sin Spring (cliente HTTP simulado) | RF-014 a RF-017, CL-007 |
| `servicio/CorreoUbicacionBolsinTest.java` | Dominio sin Spring | RF-031, RF-031b, RF-034, RF-043 |
| `gestor/GestorSesionTest.java` | Spring con repositorios simulados | RF-001 a RF-005, RF-008, CL-001, CL-002, CL-012 |
| `gestor/GestorConsultarSeguimientoBolsinesTest.java` | Spring con repositorios y servicios simulados | RF-006 a RF-042, RF-022b |
| `api/SesionControllerTest.java` | MockMvc | RF-001 a RF-005, CL-001, CL-002 |
| `api/SeguimientoControllerTest.java` | MockMvc | RF-006 a RF-042, A1 a A5, CL-004 a CL-015 |
| `api/SimuladorGpsControllerTest.java` | MockMvc | RF-014 a RF-017, RF-039, RF-046 |
| `config/BootstrapDataTest.java` | Spring | RF-044 a RF-046, NRF-008 |
| `aceptacion/RendimientoConsultaTest.java` | Spring | NRF-001 (100 bolsines generados, mediana < 2 s) |

## 4. Contratos de la API

Prefijo `/api` (contexto del servidor). Todas las respuestas son JSON salvo el endpoint de cadena del simulador. El identificador de sesión va en el encabezado `X-Sesion-Id` y no en la URL.

**Sin cambios de rutas por D-14 a D-17.** Lo único afectado: el backend resuelve internamente el modelo de GPS (el cliente HTTP de la API no cambia) y la verificación de "sigue en tránsito" antes de notificar usa `Bolsin.esEnviado()`.

Cuerpo uniforme de error:

```
{ "codigo": "SESION_INVALIDA", "mensaje": "La sesión no es válida. Inicie sesión nuevamente.", "detalles": [] }
```

Códigos de error usados: `CREDENCIALES_INVALIDAS`, `SESION_INVALIDA`, `SIN_PERMISO`, `SIN_ASIGNACION_CM`, `PRECINTO_INVALIDO`, `BOLSIN_NO_ENCONTRADO`, `BOLSIN_FUERA_DE_TRANSITO`, `SIN_GCM`, `SIN_CORREO_GCM`, `SIN_UBICACION`, `ERROR_GPS`, `ERROR_CORREO`, `ERROR_INTERNO`.

### 4.1 Sesión

| Método | Ruta | Request | Response | Errores |
| --- | --- | --- | --- | --- |
| POST | `/sesiones` | `{ "usuario": "eb", "password": "CMC" }` | 200 `{ "sesionId": "uuid", "usuario": "eb", "rol": "EB", "comisionMedica": { "codigo": "CMC", "nombre": "Comisión Médica Central" } }` | 400 campos vacíos; 401 `CREDENCIALES_INVALIDAS` (mensaje genérico, RF-002, CL-002) |
| GET | `/sesiones/actual` | — | 200 igual a login | 401 `SESION_INVALIDA` (RF-004, CL-012) |
| DELETE | `/sesiones/actual` | — | 204 | 401 `SESION_INVALIDA` |

### 4.2 Comisiones destino

| Método | Ruta | Response | Errores |
| --- | --- | --- | --- |
| GET | `/seguimiento/comisiones-destino` | 200 `[ { "codigo": "CMJ1", "nombre": "Comisión Médica Jurisdiccional 1" } ]` — derivadas de los bolsines en tránsito de la CM del usuario | 401; 403 `SIN_PERMISO`; 403 `SIN_ASIGNACION_CM` |

### 4.3 Bolsines en tránsito y filtros

| Método | Ruta | Request | Response |
| --- | --- | --- | --- |
| GET | `/seguimiento/bolsines?precinto=500101&cmDestino=CMJ1` | query opcional, ambos filtros combinables | 200 con el cuerpo de abajo |

```
{
  "cm": { "codigo": "CMC", "nombre": "Comisión Médica Central" },
  "total": 4,
  "mostrados": 2,
  "filtros": { "precinto": "500101", "cmDestino": "CMJ1" },
  "comisionesDestino": [ { "codigo": "CMJ1", "nombre": "..." } ],
  "bolsines": [
    { "numeroBolsin": 1001, "numeroPrecinto": "500101",
      "cmOrigen": { "codigo": "CMC", "nombre": "..." },
      "cmDestino": { "codigo": "CMJ1", "nombre": "..." },
      "estado": "Enviado", "fechaHoraUltimoCambio": "15/11/2026 09:30" }
  ],
  "mensaje": null
}
```

Errores y variantes: 400 `PRECINTO_INVALIDO` (CL-006); 401 `SESION_INVALIDA`; 403 `SIN_PERMISO` (RF-008, CL-001); 403 `SIN_ASIGNACION_CM`; A1 → 200 con `bolsines: []` y `mensaje: "No hay bolsines en tránsito para su comisión médica."` (RF-013, RF-035); A2 → 200 con `bolsines: []` y `mensaje: "No hay bolsines con el precinto indicado."` (RF-036). La consulta **no** llama al GPS.

### 4.4 Ubicaciones

| Método | Ruta | Request | Response |
| --- | --- | --- | --- |
| POST | `/seguimiento/ubicaciones` | `{ "numerosBolsines": [1001, 1004] }` | 200 con el cuerpo de abajo |

```
{
  "ubicaciones": [
    { "numeroBolsin": 1001, "latitud": -34.6037, "longitud": -58.3816, "fechaHoraActualizacion": "15/11/2026 10:05" }
  ],
  "sinUbicacion": [ { "numeroBolsin": 1004, "motivo": "TIEMPO_AGOTADO" } ],
  "mapa": { "centro": { "latitud": -34.61, "longitud": -58.40 }, "zoom": 12,
            "marcadores": [ { "numeroBolsin": 1001, "latitud": -34.6037, "longitud": -58.3816 } ] },
  "mensaje": "No se pudo obtener la ubicación de 1 bolsín."
}
```

Manejo de errores del GPS:

- **Parcial (A3, RF-037)**: 200 con `ubicaciones` y `sinUbicacion`; el frontend mantiene el mapa con lo obtenido.
- **Total (A3, RF-038)**: 200 con `ubicaciones: []`, `sinUbicacion` con todos los pedidos, `mapa: null` y mensaje "No se pudo obtener ninguna ubicación. Reintente.".
- **Tiempo agotado (CL-008)**: `GpsTrackerClient` corta por `app.gps.timeout-ms` y el bolsín pasa a `sinUbicacion` con `TIEMPO_AGOTADO`.
- **Reintento (RF-039)**: mismo endpoint con solo los números fallidos; el frontend acumula y no duplica marcadores.
- 400 si la lista viene vacía; 403 `SIN_PERMISO` si algún número no pertenece a la CM del usuario (NRF-006) o no está `Enviado` (verificado con `esEnviado()`, D-17).

### 4.5 Confirmación de la notificación

| Método | Ruta | Request | Response |
| --- | --- | --- | --- |
| POST | `/seguimiento/notificaciones` | `{ "numeroBolsin": 1001 }` | 200 `{ "destinatario": "gcm.cmj1@cmj1.gob.ar", "numeroBolsin": 1001, "fechaHora": "15/11/2026 10:07", "mensaje": "Se informó la ubicación del bolsín 1001 al GCM de CMJ1." }` |

Errores: 404 `BOLSIN_NO_ENCONTRADO` (inexistente o de otra CM); 409 `BOLSIN_FUERA_DE_TRANSITO` (CL-004, resuelto con `esEnviado()`); 409 `SIN_UBICACION` (el bolsín no tiene coordenadas, RF-037/038); 409 `SIN_GCM` / 409 `SIN_CORREO_GCM` (RF-033, CL-010); 502 `ERROR_CORREO` con la consulta intacta y reintento (RF-034); 401/403. Un solo correo por confirmación (CL-005: el botón se deshabilita en el frontend y el gestor no reenvía si no hay nueva confirmación).

### 4.6 Simulador de GPS

> **Revisión 2:** el simulador y su interruptor se eliminan (D-19); el contrato del GPS es el de la API de la cátedra (spec, sección C). Ver §13.4.

| Método | Ruta | Formato de respuesta |
| --- | --- | --- |
| GET | `/simulador/gps/xtr-4500l/bolsin-location?apiKey=...&numeroBolsin=1001&codigoCmOrigen=CMC` | Texto JSON: `{"numeroBolsin":1001,"latitud":-34.60,"longitud":-58.38,"fechaHoraActualizacion":"2026-11-15T10:05:00"}` |
| GET | `/simulador/gps/navtrack-qx-7a/tracking-data?apiKey=...&numeroBolsin=1002&codigoCmDestino=CMJ2` | `text/plain` con ítems separados por comas: `1002,-34.61,-58.39,2026-11-15T10:05:00` |
| GET | `/simulador/gps/geopulse-mtr-900/cargo-positions?apiKey=...&numeroBolsin=1003` | Matriz JSON: `[[1003,-34.62,-58.37,"2026-11-15T10:05:00"]]` |
| PUT | `/simulador/gps/fallos` | `{ "modo": "UN_BOLSIN", "numeroBolsin": 1004 }` → 200 con el estado vigente |
| GET | `/simulador/gps/fallos` | 200 `{ "modo": "NINGUNO", "numeroBolsin": null }` |

Errores del simulador: 401 `API_KEY_INVALIDA` si la clave no coincide con `app.gps.api-key`; 404 `SIN_DATOS` si el bolsín no existe; 500 simulado cuando el interruptor fuerza el fallo (`GpsTrackerClient` lo traduce a `sinUbicacion`). Coordenadas deterministas derivadas del número de bolsín (P-2), sin persistir latitud ni longitud en las comisiones médicas. El simulador **no cambia** por D-15: sigue exponiendo los tres formatos del ERS como contrato verificable de RF-016.

## 5. Modelo de datos

Tipos Java; todas las fechas con `java.time`.

| Entidad (tabla) | Campos | Relaciones y multiplicidad |
| --- | --- | --- |
| `Usuario` (`usuario`) | `id Long`, `nombre String` único, `password String` (hash) | — |
| `Rol` (`rol`) | `id Long`, `nombre String` único, `descripcion String` | — |
| `ComisionMedica` (`comision_medica`) | `id Long`, `codigo String` único, `nombre String`, `direccion String`, `telefono String`, `correoElectronico String` | — |
| `Empleado` (`empleado`) | `id Long`, `nombre String`, `apellido String`, `email String` | `rol` 1, `usuario` 1, `asignadoA` (CM) 1 |
| `Sesion` (`sesion`) | `id String` (UUID generado por el servidor), `fechaHoraInicio LocalDateTime`, `fechaHoraFin LocalDateTime` (nulo si activa) | `usuario` 1 |
| `Estado` (`estado`) | `id Long`, `nombre String`, `descripcion String`, `ambito String` (`BOLSON`/`REMITO`) | — |
| `TipoDocumento` (`tipo_documento`) | `id Long`, `codigo String` único, `nombre String` | — |
| `Bolsin` (`bolsin`) | `id Long`, `numeroBolsin int` único, `numeroPrecinto String`, `peso BigDecimal`, `fecha LocalDate` | `origen` 1, `destino` 1, `remitos` 1..*, `cambioEstado` 1..* (unidireccional, `@JoinColumn(name = "bolsin_id")`) |
| `Remito` (`remito`) | `id Long`, `numero String` único, `fecha LocalDate` | `estado` 1, `bolsin` 0..1, `detalles` 1..* |
| `CambioEstadoBolsin` (`cambio_estado_bolsin`) | `id Long`, `fechaHoraInicio LocalDateTime`, `fechaHoraFin LocalDateTime` (nulo si es el actual) | `estado` 1, `responsableCE` (Empleado) 1; el FK `bolsin_id` lo administra `Bolsin.cambioEstado` |
| `Documentacion` (`documentacion`) | `id Long`, `numero String` único | `tipoDocumento` 1, `cmOrigen` 1 |
| `DetalleRemito` (`detalle_remito`) | `id Long` | `remito` 1, `documentacion` 1 |

Reglas de modelado:

- **Estado inicial resuelto por la entidad (D-16).** `new Bolsin(..., EstadoRepository)` busca `findByNombreAndAmbito(Estado.CREADO, Estado.AMBITO_BOLSIN)` y crea el primer `CambioEstadoBolsin` con ese estado; `new Remito(..., EstadoRepository)` busca el `Creado` de `REMITO` y lo asigna a su atributo `estado`. Si el `Optional` viene vacío, se lanza `ErrorDeNegocioException` (RF-010b, RF-010c). El constructor sin argumentos sigue siendo el que exige JPA; el constructor con repositorio es la única vía de creación de dominio.
- **El bolsín no guarda estado (D-17).** `buscarCambioEstadoActual()` recorre `cambioEstado`, `sosActual()` responde `fechaHoraFin == null`, `sosEnviado()` le pregunta a su `Estado` con `esEnviado()` y `Bolsin.esEnviado()` compone la cadena. `obtenerBolsinesEnviado(candidatos)` filtra con `esEnviado()`. El estado mostrado se deriva del cambio vigente; si hubiera más de uno, se toma el más reciente por `fechaHoraInicio` y se registra la inconsistencia (CL-003, NRF-005).
- **Los nombres de estado viven en `Estado`.** Las constantes (`CREADO`, `CERRADO`, `ENVIADO`, `RECIBIDO_EN_CM_DESTINO`, `DE_BAJA` y los siete del remito) se declaran solo en `Estado`; `Bolsin` y `Remito` ya no las exponen (se quitan en T5). Las máquinas de estados comparan **por nombre** (`estado.getNombre()`), nunca por identidad ni por id, porque cada transición recibe el `Estado` del catálogo.
- **`cambioEstado` es unidireccional.** `@OneToMany(cascade = ALL, orphanRemoval = true) @JoinColumn(name = "bolsin_id", nullable = false)`: no hay campo `bolsin` en `CambioEstadoBolsin`, así que las consultas derivadas `findByBolsinId...` se reemplazan por JPQL sobre el agregado (`select c from Bolsin b join b.cambioEstado c where b.id = :id`).
- **`remitos` sigue siendo `mappedBy = "bolsin"`**: `Remito.bolsin` existe y es el lado propietario.
- La navegabilidad `Remito → Bolsin` es a lo sumo uno y `Bolsin → Remito` es `1..*` (agregación), tal como fija el Anexo A.1.
- No hay columna de latitud/longitud en `ComisionMedica` (A.5 fija 5 atributos): las coordenadas existen solo en la respuesta del GPS.
- **Reloj y zona:** `ClockConfig` publica un `Clock` con `ZoneId.of("America/Argentina/Buenos_Aires")`. El llamador lo usa para calcular la fecha/hora y la pasa a las entidades (`Sesion`, `CambioEstadoBolsin`, notificación); la serialización usa `dd/MM/yyyy HH:mm`. Ninguna entidad lee el reloj y nunca se usa `Instant.now()` ni la hora del navegador.

## 6. Patrones

### 6.1 v1 sin patrones de diseño (D-14)

La versión implementada corresponde a la **vista estática esencial** (14 clases), la **vista dinámica esencial** y las **máquinas de estados**, sin patrones GoF:

- **Recorrido:** el gestor recorre la colección que devuelve `BolsinRepository` y, por cada bolsín, su `cambioEstado`, con `for`/streams directos. El filtro por precinto normalizado (D-10) y CM destino se evalúa durante el recorrido y se combina con Y lógico (RF-022b a RF-025), con la misma semántica observable que tenía `comprobarFiltro()`.
- **GPS:** una sola implementación de `InterfazGPS` (`GpsTrackerClient`) resuelve el modelo del bolsín con la regla P-1 y normaliza los tres formatos (D-15). No hay una clase por modelo ni `SelectorAdaptadorGps`.
- **Notificación:** una sola implementación de `InterfazCUNotificarUbicacionBolsin` (`CorreoUbicacionBolsin`) arma el mensaje y lo entrega a Spring Mail (D-14, D-3).
- **Estado:** lo resuelve la cadena de cambios de estado (D-17) y el estado inicial lo resuelve el `EstadoRepository` en el constructor (D-16).
- **`patrones/`:** el código de T4 queda en el repositorio **sin uso**; ninguna clase de la v1 lo importa. Los tests de `patrones/` se conservan como respaldo de la fase 2 (las aserciones de realización en las entidades se retiran en T5).
- **Observer (ADR-004):** fuera de alcance, sin implementación.

### 6.2 Hoja de ruta de patrones (fase 2)

> **Revisión 2:** hoja de ruta cerrada. Adapter se implementa en la revisión 2 (§13) e Iterator se elimina (D-20). P-1, P-2 y P-12 quedan sin efecto.

Se incorporan **uno por vez**, después de tener la v1 funcionando; no se diseñan en este plan:

1. **Iterator** (ADR-005):`IIterador`/`IAgregado` ya existen; el paso pendiente es que el gestor y `Bolsin` los usen para recorrer y filtrar, y que el filtro viva en `comprobarFiltro()`. La semántica ya está fijada por RF-023 a RF-025.
2. **Adapter** para los tres modelos de GPS: desdoblar `GpsTrackerClient` en un adaptador por modelo detrás de la misma frontera, sin cambiar el contrato del simulador.
3. Cualquier otro patrón que el tutor acuerde; cada uno se registra en un ADR antes de implementarse.

### 6.3 Decisiones del plan (con alternativa descartada)

| # | Decisión | Alternativa descartada y por qué |
| --- | --- | --- |
| P-1 | El modelo de GPS de cada bolsín se deriva de su número con una regla determinista y documentada en `GpsTrackerClient` (1001 XTR, 1002 NavTrack, 1003 GeoPulse, 1004 XTR, 1005 XTR), que reproduce exactamente la tabla de semilla. | Persistir un atributo "modelo de GPS" en `Bolsin`: el Anexo A.5 fija 4 atributos para la entidad y un campo nuevo rompe la trazabilidad del diagrama. |
| P-2 | El simulador genera coordenadas deterministas a partir del número de bolsín sobre una base fija (CABA) con un desplazamiento acotado. | Guardar latitud y longitud en `ComisionMedica`: agregaría atributos que el diagrama no tiene. |
| P-3 | Los filtros viajan como query params y se aplican en el gestor durante el recorrido directo; el frontend nunca filtra datos de negocio y no repite la consulta al GPS (RF-026). | Filtrar en el frontend sobre el listado ya recibido: contradice RF-023/RF-024, que exigen el filtro en el backend. |
| P-4 | El identificador de sesión es el `id` UUID de `Sesion`, viaja en `X-Sesion-Id` y el cliente lo guarda en una variable de módulo. | JWT o cookie de sesión: D-7 los excluye; además la cookie persistiría estado en el navegador (RF-003). |
| P-5 | `Estado` es un catálogo persistido con `ambito` y con las constantes de nombre; `esEnviado()` compara el nombre del diagrama; las entidades comparan por nombre. | Un `enum` de estados: el diagrama modela `Estado` como entidad y el ámbito permite compartirlo entre bolsín y remito. Constantes en `Bolsin`/`Remito`: duplicaban los nombres y ataban la entidad al vocabulario (se retiran en T5). |
| P-6 | Las ubicaciones se piden en un solo `POST` por lote; los fallos parciales vuelven en `sinUbicacion` y el reintento pide solo esos números. | Un pedido por bolsín desde el frontend: multiplicaría llamadas, rompería el aislamiento del GPS en el backend y complicaría NRF-001. |
| P-7 | El correo usa Spring Mail con `app.mail.simulado=true` (registro en el log) y una única implementación de la frontera que arma el mensaje con la documentación del bolsín. | Implementar el CU 31 completo, persistir notificaciones o separar servicio/notificador: D-3, D-8 y D-14 lo excluyen de la v1. |
| P-8 | La semilla usa claves naturales (código de CM, nombre de rol/usuario, número de bolsín/remito, código de tipo de documento) y `save` idempotente por búsqueda previa; los bolsines se crean con el constructor de D-16 y llegan a `Enviado` con `cerrar()`/`enviar()`. | Insertar los cambios de estado a mano: saltearía la máquina de estados y el estado inicial resuelto por repositorio (RF-010b). |
| P-9 | `InterfazGoogleMaps.obtenerMapa()` devuelve centro, zoom y marcadores; el dibujo lo hace Leaflet en el frontend. | Devolver un objeto de Google Maps o un HTML de mapa: acoplaría el dominio a un proveedor y rompería la frontera D-4. |
| P-10 | Los tests de gestor usan repositorios y servicios simulados con Mockito (incluido en `spring-boot-starter-test`). | Levantar H2 para cada test de gestor: más lento y sin necesidad, porque el gestor se prueba por comportamiento. |
| P-11 | Los tests de dominio construyen las entidades con un **doble de `EstadoRepository`** implementado a mano en `DominioFixtures` (responde por nombre y ámbito), sin Spring ni Mockito. | Levantar el contexto de Spring en los tests de dominio: rompe NRF-007 y la puerta `mvn test` se vuelve lenta. Mockito en dominio: agrega ruido a un doble de dos líneas. |
| P-12 | `patrones/` queda en el repositorio sin uso y sin borrarse; sus tests se conservan retirando solo las aserciones que dependen de que las entidades implementen las interfaces. | Borrar el código de T4: el usuario lo conserva para la fase 2 y el TP evalúa patrones. Dejar las aserciones: los tests fallarían al quitar `implements`. |
| P-13 | `Bolsin.cambioEstado` se mapea unidireccional con `@JoinColumn(name = "bolsin_id")` y el historial se consulta por JPQL sobre el agregado. | Mantener el campo `bolsin` en `CambioEstadoBolsin` para conservar `mappedBy`: agrega una navegación que el diagrama no pide y mantiene el mapeo roto actual. |

## 7. Estrategia de tests

Puertas: `mvn test` en `backend/` y `npm run build` en `frontend/`; verificación manual con Chrome DevTools (consola y 375 px). Los tests de dominio no levantan Spring.

**Impacto del cambio de alcance:**

- **D-16 (estado inicial):** `DominioFixtures` incorpora `estadoRepository()`, un doble que devuelve `Optional.of(estado)` cuando coincide nombre y ámbito y `Optional.empty()` en caso contrario. Todos los tests de dominio que construyen `Bolsin` o `Remito` lo reciben; ningún test de dominio levanta Spring (NRF-007 intacto).
- **D-17 (cadena de estados):** se agregan tests de `Bolsin.esEnviado()` con `Creado`, `Enviado`, `RecibidoEnCMDestino`, sin cambios de estado y con dos cambios vigentes (CL-003); `sosEnviado()` se prueba con un cambio vigente en `Enviado` y con uno cerrado.
- **Cobertura nueva:** RF-010b (bolsín creado con `Creado` del repositorio y error de negocio si falta), RF-010c (remito igual), RF-010d (cadena completa y `esEnviado()` como única vía de decisión).
- **T4 conservado:** `IteradorBolsinesTest` (22 tests entre ambos archivos) queda como respaldo de la fase 2 sin cambios; `IteradorCambiosEstadoTest` pierde solo las aserciones `instanceof IAgregado`/`IIterador` sobre las entidades y conserva el resto.

| Nivel | Qué se prueba | Archivos | RF / NRF / CL |
| --- | --- | --- | --- |
| Dominio sin Spring | Máquinas de estados de `Bolsin` y `Remito` (transiciones válidas e inválidas), estado inicial resuelto por `EstadoRepository` y su error de negocio, `sosActual()`/`sosEnviado()`, `esEnviado()`, `esTuCM()`, `sosGCM()`, `esTuUsuario()`, igualdad de contraseña hasheada | `BolsinTest`, `RemitoTest`, `CambioEstadoBolsinTest`, `IdentidadTest` | RF-001, RF-007, RF-008, RF-010, RF-010b, RF-010c, RF-010d, RF-030; D-11, D-16, D-17; NRF-006 |
| Dominio sin Spring (fase 2) | Iteradores: recorrido completo, corte por `haFinalizado()`, filtro por precinto exacto, por CM destino, combinado con Y lógico, precinto inválido y bolsín sin precinto. **No cubre la v1**: fija la semántica que la v1 replica en el recorrido directo | `IteradorBolsinesTest`, `IteradorCambiosEstadoTest` | Semántica de RF-023 a RF-027; CL-003, CL-006, CL-009; D-10 |
| Dominio sin Spring | `GpsTrackerClient`: los tres modelos y formatos, rangos inválidos, datos incompletos, tiempo agotado; `CorreoUbicacionBolsin`: mensaje con destinatario, bolsín, coordenadas y documentación | `GpsTrackerClientTest`, `CorreoUbicacionBolsinTest` | RF-014 a RF-017, RF-031, RF-031b, RF-034, RF-043; CL-007, CL-008 |
| Gestor con repositorios simulados | Login válido/inválido, sesión inexistente, cierre, rol ED, EB sin CM, exclusión por CM, recorrido directo con y sin filtros (RF-022b), A1, A2, A3 parcial y total, reintento, GCM inexistente, fallo de correo, no modificación de estados | `GestorSesionTest`, `GestorConsultarSeguimientoBolsinesTest` | RF-001 a RF-042; CL-001, CL-002, CL-004, CL-010, CL-012 |
| HTTP con MockMvc | Códigos y mensajes de cada endpoint, contrato de DTOs, sesión por encabezado, simulador con los tres formatos y el interruptor | `SesionControllerTest`, `SeguimientoControllerTest`, `SimuladorGpsControllerTest` | RF-001 a RF-042; A1 a A5 |
| Integración de aceptación | Recorrido completo del CU sobre la semilla: login, listado de 1001 a 1004, exclusión de 1005 y 1006, ubicaciones de los tres GPS, filtros, notificación con documentación, A5 sin correo, integridad de estados | `SeguimientoControllerTest` (métodos de aceptación) + `BootstrapDataTest` | Criterios 1 a 8 y 10 |
| Rendimiento | Genera 100 bolsines en el test (no en la semilla), mide 10 ejecuciones y exige mediana < 2 s del backend (listado + ubicaciones con GPS simulado + parámetros de mapa) | `RendimientoConsultaTest` | NRF-001; criterio 12 |
| Semilla | Idempotencia: dos ejecuciones de `BootstrapData` no duplican; contenido mínimo (5 usuarios, 4 CM, 6 bolsines, 6 remitos, documentaciones y cambios de estado) | `BootstrapDataTest` | RF-044 a RF-046, RF-010b; NRF-008 |
| Manual (Chrome DevTools) | 375 px sin scroll horizontal, consola sin errores, fallo de tiles mantiene listado y filtros, A3 por el interruptor, A1 cambiando de usuario, A5 cerrando el diálogo | — | NRF-003, NRF-004; RF-047 a RF-050; CL-011, CL-013 |

Criterio de cobertura: cada RF tiene al menos un test automatizado o una verificación manual asignada en la tabla anterior. Los RF que dependen solo de la interfaz (RF-027, RF-047, RF-049, RF-050, NRF-003, NRF-004) se validan en la verificación manual de la última tarea de frontend.

## 8. Frontend

### 8.1 Árbol de componentes

```
App
├── PantallaInicioSesion
└── PantallaSeguimientoBolsines        ← InterfazConsultarSeguimientoBolsines
    ├── EncabezadoCM                   (lblCMUsuarioLogueado + usuario + cerrar sesión)
    ├── FiltrosBolsines                (precinto, CM destino, limpiar)
    ├── IndicadorFiltros               (filtros activos y mostrados/total)
    ├── MapaBolsines                   (componenteMapa + popup con resumen y notificación)
    ├── ListaBolsines                  (datosBolsinesEnviados)
    ├── DialogoConfirmacionCorreo      (confirmar / cancelar)
    └── AvisoEstado                    (lblMensajeExitoso, carga, vacío, error, reintento)
```

El frontend **no cambia por D-14 a D-17**: recibe el mismo contrato y no conoce si el backend usa patrones. Los filtros siguen siendo del backend (P-3) y el estado mostrado viene resuelto del servidor (NRF-005).

### 8.2 Estados de la pantalla

| Estado | Qué se ve | RF |
| --- | --- | --- |
| Sin sesión | Formulario de login; error genérico con credenciales inválidas | RF-001, RF-002, RF-047 |
| Sesión inválida | Aviso y vuelta al login, sin datos parciales | RF-004, CL-012 |
| Sin permiso | Mensaje "Su rol no permite consultar el seguimiento."; sin mapa ni GPS | RF-008, CL-001 |
| Sin asignación | Mensaje "No está asignado a una comisión médica." | RF-008 |
| Cargando bolsines | Esqueleto de la pantalla + "Consultando bolsines…" | RF-018, RF-050 |
| Vacío (A1) | Aviso sin mapa ni marcadores + "Volver a consultar" | RF-013, RF-035 |
| Cargando ubicaciones | Listado visible y usable; mapa con aviso de carga; no se descartan ubicaciones ya recibidas | RF-018, NRF-002 |
| Mapa con marcadores | Un marcador por bolsín con ubicación; popup con los datos | RF-019, RF-020 |
| Sin ubicación parcial/total | Aviso de cuáles quedaron sin ubicación + "Reintentar" | RF-037, RF-038, RF-039 |
| Filtro activo | Indicador de filtros y contador; listado y mapa reducidos | RF-023 a RF-027 |
| Filtro sin resultados (A2) | "No hay bolsines con ese precinto" + limpiar filtro, datos cargados intactos | RF-036 |
| Bolsín seleccionado | Popup del marcador con resumen y confirmación habilitada solo si tiene coordenadas | RF-028, RF-029, RF-037, RF-038, CL-015 |
| Diálogo abierto | Pregunta de envío; botón deshabilitado mientras se envía | RF-029, CL-005 |
| Éxito | `lblMensajeExitoso` con el destinatario y cierre de la consulta | RF-032, RF-041 |
| Error de correo | Mensaje + reintento sin perder datos | RF-034, NRF-009 |
| Error de red o mapa | Aviso; listado, filtros y selección siguen operativos | RF-049, RF-050, CL-011 |

### 8.3 Operaciones del diagrama en la pantalla

| Operación (Anexo A.5 #1) | Handler / efecto |
| --- | --- |
| `opcionConsultarUbicacionBolsines()` | Al montar la pantalla se dispara la consulta inicial |
| `habilitarPantalla()` | Implementada en el boundary REST (`InterfazConsultarSeguimientoBolsines`, 2026-11-19): self antes de crear el gestor, comprueba que la sesión esté activa (`EjecucionesConsultarSeguimiento.comprobarSesionActiva()`) |
| `crearPantallaUbicacionBolsines()` | Estado inicial de la pantalla |
| `mostrarCMUsuarioLogueado()` | Completa `EncabezadoCM` |
| `mostrarBolsinesEnMapa()` | Pasa marcadores a `MapaBolsines` |
| `habilitarSeleccionBolsinYFiltros()` | Habilita filtros y selección cuando hay datos |
| `tomarSeleccionBolsin()` | Setea `bolsinSeleccionado` |
| `confirmarInformeGCM()` | Abre el diálogo |
| `tomarConfirmacion()` | Envía la notificación y bloquea el botón |
| `informarEjecucionExitosa()` | Muestra `lblMensajeExitoso` |

### 8.4 Responsive

- Escritorio: encabezado, filtros en fila, mapa a la izquierda y listado a la derecha.
- Menos de 900 px: una sola columna; filtros apilados y mapa con altura mínima de 240 px.
- Desde 375 px: sin desplazamiento horizontal, textos truncados con `Tooltip` y botones de tamaño táctil (NRF-003).

## 9. Datos semilla

> **Revisión 2:** esta semilla se reemplaza por la de la spec (D-21). Ver §13.5.

`config/BootstrapData` corre al arrancar dentro de una transacción y busca por clave natural antes de crear. Nunca borra ni recrea.

| Dato | Clave natural | Contenido (spec, sección de semilla) |
| --- | --- | --- |
| Comisiones médicas | `codigo` | CMC, CMJ1, CMJ2, CMJ3 (CMJ3 sin bolsines en tránsito) |
| Roles | `nombre` | EB, ED, GCM |
| Usuarios | `nombre` | `eb`, `gcm.cmj1`, `gcm.cmj2`, `eb.cmj3`, `ed.cmc`, con contraseña hasheada (`CMC`, `CMJ1`, `CMJ2`, `CMJ3`, `CMC`) |
| Empleados | `usuario.nombre` | Uno por usuario, asignado a su CM y con su rol; los GCM con correo |
| Estados | `nombre` + `ambito` | Bolsín: `Creado`, `Cerrado`, `Enviado`, `RecibidoEnCMDestino`, `DeBaja`. Remito: los siete de `docs/domain.md`. Se cargan **antes** que bolsines y remitos porque los constructores los resuelven por repositorio (D-16) |
| Tipos de documento | `codigo` | `EXP` (Expediente), `OFI` (Oficio) |
| Bolsines | `numeroBolsin` | 1001 a 1006 con estado, precinto, CM origen/destino según la tabla de semilla; se crean con el constructor (estado `Creado`) y se llevan a su estado con `cerrar()`/`enviar()` |
| Remitos | `numero` | R-7001 a R-7006, con la CM destino del bolsín y su estado inicial resuelto por repositorio |
| Documentaciones | `numero` | EXP-2026-0001 a 0006 y OFI-2026-0007/0008, con su tipo y CM origen |
| Detalles de remito | `remito` + `documentacion` | Vinculan cada remito con sus documentaciones |
| Cambios de estado | `bolsin` + `estado` + `fechaHoraInicio` | Resultado de las transiciones: un cambio cerrado por paso y uno abierto con el estado vigente; `fechaHoraFin` nulo en el vigente |

- Si falta el estado `Creado` de un ámbito, el arranque falla con error de negocio (RF-010b/RF-010c): la semilla lo detecta en el primer bolsín, antes de dejar datos a medias.
- Las fechas de la semilla se calculan con el `Clock` inyectado y quedan fijas una vez creadas (segunda ejecución no las toca).
- El interruptor de fallos del simulador **no** se siembra: arranca en `NINGUNO` y se acciona por endpoint (D-4).
- Si el esquema cambia, `ddl-auto=update` mantiene los datos; la semilla no borra registros (NRF-008). Tras el cambio de mapeo de `cambioEstado`, si la base de desarrollo quedó inconsistente, se borra `backend/data/` y se reinicia.

## 10. Riesgos y mitigaciones

| Riesgo | Mitigación |
| --- | --- |
| **Dependencia circular `modelo` ⇄ `repositorio`** por D-16 | Uso acotado: `EstadoRepository` aparece solo en los constructores de `Bolsin` y `Remito`. No se inyectan repositorios en métodos ni en servicios del dominio. Se documenta en `docs/architecture.md`. |
| Tests de dominio acoplados a Spring por la inyección del repositorio | Doble manual en `DominioFixtures` (P-11); los tests de dominio siguen sin `@SpringBootTest` (NRF-007). |
| `LazyInitializationException` al mapear relaciones en los DTOs (`open-in-view=false`) | Todo el armado de DTOs ocurre dentro del método `@Transactional` del gestor; las colecciones que se recorren se cargan con `@EntityGraph`. |
| Recorrido directo sobre colecciones vacías o inconsistentes | El recorrido valida `null`/vacío y el cambio vigente se resuelve con `buscarCambioEstadoActual()`; tests con colección vacía, un elemento, varios y dos cambios vigentes (CL-003). |
| `@OneToMany` unidireccional con `@JoinColumn(nullable = false)` | `cascade = ALL` + `orphanRemoval = true` y el alta del bolsín agrega el primer cambio antes de persistir; test de contexto que verifica el esquema y `RepositoriosTest` que guarda y relee un bolsín con su historial. |
| Código de `patrones/` sin uso que se "cuele" en la v1 | Revisión en la puerta de T5: `grep` de `patrones` en `modelo`, `gestor`, `servicio` y `api` debe dar cero resultados. |
| Semilla duplicada al reiniciar | Búsqueda por clave natural + `save` solo si no existe; test de idempotencia que ejecuta dos veces el cargador. |
| Contraseñas en texto plano | `PasswordHasher` obligatorio en semilla y login; NRF-006 prohíbe devolverlas o registrarlas. |
| El simulador de GPS queda en fallo total y "rompe" la demo | El estado del interruptor es volátil, arranca en `NINGUNO` y `GET /simulador/gps/fallos` permite verlo; la pantalla nunca se bloquea (RF-037/038). |
| Tiles del mapa sin conexión | El mapa muestra un aviso y el listado, los filtros y la selección siguen operativos (RF-049). |
| NRF-001 no medible con 4 bolsines | Test que genera 100 bolsines y mide la mediana del backend; el dibujo del mapa se verifica a mano (D-P4). |
| Bloqueo del archivo H2 al correr tests y la app a la vez | Los tests de integración usan la base de test en memoria; la app usa `backend/data/`. No se combina `AUTO_SERVER=TRUE` con `DB_CLOSE_ON_EXIT=FALSE`. |
| `Clock` mal usado y fechas del navegador | El frontend solo formatea; los tests de dominio fijan `Clock.fixed` y la fecha/hora la calcula el llamador y la pasa a la entidad. |

## 11. Impacto documental (fuera del alcance de este plan)

| # | Documento | Cambio necesario | Motivo |
| --- | --- | --- | --- |
| 1 | `docs/decisions/005-patron-gof-iterator.md` | Pasar a **"Accepted — implementación diferida a la fase 2"** y explicar que la v1 no lo usa | D-14; el código sigue en el repositorio pero sin uso |
| 2 | `docs/decisions/003-integraciones-externas.md` | Si describe un adaptador por modelo de GPS, anotar que la v1 usa una única implementación de `InterfazGPS` | D-15 |
| 3 | `docs/architecture.md` | Registrar D-16 (dependencia `modelo` → `repositorio`, con su mitigación) y D-17 (estado resuelto por la cadena de cambios), y que `patrones/` no se usa en la v1 | Coherencia con la spec y el plan |
| 4 | `MEMORY.md` | Estado de T5 a T11, decisiones D-14 a D-17 y próximos pasos | Regla de `AGENTS.md` al cerrar cada fase |
| 5 | `docs/decisions/004-patron-gof-observer.md` | Se mantiene reemplazado; Observer sigue fuera de alcance | D-14 |
| 6 | Diagrama de máquinas de estados (Lucidchart) | Incorporar `Recibido y rechazado` en Remito | D-9 |
| 7 | `specs/INDEX.md` | Sin cambios: `001` sigue en `aprobada` | La spec no cambia de estado por este plan |

Estos cambios se ejecutan en la tarea documental de cierre (T11). Este plan no los edita.

## 12. Decisiones abiertas del plan

| # | Duda | Estado |
| --- | --- | --- |
| D-P1 | Hashing de contraseñas | **Resuelta:** PBKDF2WithHmacSHA256 del JDK con sal por usuario, sin dependencias nuevas (ADR-006). |
| D-P2 | Realizaciones `Bolsin ⇢ IIterador` / `CambioEstadoBolsin ⇢ IIterador` del Anexo A.2 | **Sin efecto por D-14:** las entidades dejan de implementar las interfaces en T5; la vista con patrones queda para la fase 2. |
| D-P3 | Interruptor del simulador: ¿endpoints o control en pantalla? | **Propuesta pendiente:** solo endpoints `PUT/GET /simulador/gps/fallos`, documentados en el README del backend, para no inventar funcionalidad de interfaz. Afecta a T6 y T10. |
| D-P4 | NRF-001 mide "selección, ubicaciones y mapa dibujado", pero el dibujo ocurre en el navegador | **Propuesta pendiente:** mediana < 2 s automatizada en el backend y verificación manual del dibujo en DevTools. Afecta a T8 y T10. |

## 13. Revisión 2 — Adapter del GPS Tracker y API de la cátedra

> Cubre la revisión 2 de la spec (RF-014 a RF-017 reescritos, RF-014b, RF-014c, RF-016b, RF-022 sin efecto, RF-044 a RF-046 con RF-045b, NRF-002, NRF-006, CL-016 a CL-021, criterios 2, 5, 10, 13 y 14; D-18 a D-22). Prevalece sobre las secciones 1 a 12 donde las contradiga. El frontend no cambia salvo el proxy.

### 13.1 Resumen

El gestor (*Client*) deja de pedir la ubicación bolsín por bolsín. En `solicitarDatosLocalizacion()` crea con `new` el adaptador del **modelo configurado** (`app.gps.modelo`) y le envía la colección completa en una sola llamada: `obtenerDatosLocalizacion(bolsines)`. El adaptador recorre los bolsines, llama a la API de la cátedra (*Adaptee*), guarda la respuesta cruda, la adapta a una fila `[numero, latitud, longitud, fechaHora]` y devuelve `String[][]`. Un bolsín que falla no produce fila; el gestor deduce los "sin ubicación" comparando números. El simulador propio, `InterfazGPS`, `GpsTrackerClient`, la regla P-1 y el Iterator se eliminan. El backend pasa al puerto 8081 porque la API de la cátedra usa el 8080.

### 13.2 Artefactos

Rutas como en la sección 3. **C** = crear, **M** = modificar, **E** = eliminar.

| Acción | Archivo | Responsabilidad | Cubre |
| --- | --- | --- | --- |
| C | `patrones/IAdaptadorGPS.java` | *Target*: `obtenerDatosLocalizacion(Bolsin[] bolsines): String[][]`, `solicitarDatosUbicacionBolsin(Bolsin[] bolsines): void`, `adaptarDatosUbicacion(): void` | RF-014, RF-014b, RF-016; A.5.1 #15 |
| C | `patrones/AdaptadorXTR4500L.java` | Atributos `apiKey`, `codigoCM`, `respuestaServicio: String`, `datosAdaptados: String[][]`. Llama a `GET /api/xtr-4500l/getBolsinLocation?numeroBolsin&codigoComisionMedicaOrigen` y toma `items[0]` del JSON | RF-014b, RF-015, RF-016, RF-017; A.5.1 #16 |
| C | `patrones/AdaptadorNavTrackQX7A.java` | Atributos `apiKey`, `respuestaServicio: String`, `datosAdaptados`. Pide `obtenerCodigoCMDestino()` a cada bolsín, llama a `GET /api/navtrack-qx-7a/retrieveTrackingData?numeroBolsin&codigoComisionMedicaDestino` y parte el texto por comas | RF-014b, RF-015, RF-016, RF-017, CL-018; A.5.1 #17 |
| C | `patrones/AdaptadorGeoPulseMTR900.java` | Atributos `apiKey`, `respuestaServicio: String[][]`, `datosAdaptados`. Llama a `GET /api/geopulse-mtr-900/fetchCargoPositions?numeroBolsin` y toma la primera fila de la matriz | RF-014b, RF-015, RF-016, RF-017; A.5.1 #18 |
| C | `patrones/ValidadorUbicacion.java` | Utilidad sin estado compartida por los tres adaptadores: valida número igual al pedido, latitud en [-90, 90], longitud en [-180, 180] y fecha con `LocalDateTime.parse` (con o sin segundos); devuelve la fila normalizada o vacío | RF-015, RF-017; CL-007, CL-018, CL-019 |
| C | `servicio/ClienteApiGps.java` | Bean con el `RestTemplate` (tiempo de espera `app.gps.timeout-ms`) y la URL base `app.gps.url-base`; `String consultar(ruta, parámetros, apiKey)` envía `X-API-Key` y devuelve el cuerpo o lanza una excepción que el adaptador atrapa. Nunca registra la clave | RF-014b, RF-017, NRF-006; CL-008, CL-016, CL-021 |
| C | `config/GpsProperties.java` | `@ConfigurationProperties("app.gps")`: `modelo` (enum `ModeloGps`: `XTR_4500L`, `NAVTRACK_QX_7A`, `GEOPULSE_MTR_900`), `url-base`, `timeout-ms` y las claves `xtr.api-key`, `navtrack.api-key`, `geopulse.api-key` | RF-016b; D-22; CL-020 |
| M | `modelo/Bolsin.java` | Agrega `obtenerCodigoCMOrigen()` y `obtenerCodigoCMDestino()`, que delegan en `ComisionMedica.getCodigo()` | D-18; A.4 |
| M | `gestor/GestorConsultarSeguimientoBolsines.java` | Quita la dependencia de `InterfazGPS`. `solicitarDatosLocalizacion(bolsines)` crea el adaptador con `crearAdaptadorGPS()` (único punto con `new` de adaptadores concretos), hace una sola llamada y arma ubicaciones y "sin ubicación" a partir de las filas. `apiKey` guarda la clave del modelo; `datosLocalizacionJSON` guarda las filas. La notificación y el reintento usan un adaptador nuevo con los bolsines pedidos | RF-014, RF-014c, RF-016b, RF-017, RF-037 a RF-039; D-18, D-22 |
| M | `resources/application.properties` | `server.port=${PORT:8081}`; `app.gps.url-base=${GPS_URL_BASE:http://localhost:8080}`; `app.gps.modelo=${GPS_MODELO:XTR_4500L}`; claves `${GPS_XTR_API_KEY:}`, `${GPS_NAVTRACK_API_KEY:}` y `${GPS_GEOPULSE_API_KEY:}` sin valor por defecto; se quita `app.gps.api-key` | RF-016b, NRF-006; D-19, D-22 |
| M | `config/BootstrapData.java` | Semilla de la revisión 2 (§13.5) | RF-044, RF-045, RF-046; D-21 |
| M | `.env.example`, `frontend/vite.config.js`, `manifest.md`, `README.md`, `backend/README.md` | Puerto 8081, proxy `/api` → `http://localhost:8081`, variables `GPS_*`, cómo levantar la API de la cátedra y la migración de RF-045b. CORS no cambia (sigue aceptando `http://localhost:5173`) | D-19; RF-045b |
| E | `servicio/InterfazGPS.java`, `servicio/GpsTrackerClient.java`, `api/SimuladorGpsController.java`, `api/dto/FalloGpsRequest.java` | Reemplazados por el Adapter y la API de la cátedra | D-19; criterio 14 |
| E | `patrones/IIterador.java`, `IAgregado.java`, `IteradorBolsines.java`, `IteradorCambiosEstado.java` | Iterator eliminado | D-20; criterio 10 |

**Desviación de firma** (se registra en la convención de nombres de la spec al implementar): los constructores del diseño son `new(apiKey)` y `new(apiKey, codigoCM)`; la implementación agrega como **último** parámetro el `ClienteApiGps` (infraestructura HTTP), porque un adaptador creado con `new` no recibe inyección de Spring. Ver P-15.

### 13.3 Algoritmo

```
Gestor.solicitarDatosLocalizacion(bolsines):            // RF-014
  si la configuración es inválida (modelo o clave):      // RF-016b, CL-020
      registrar el error (sin la clave); devolver todos sin ubicación + mensaje de configuración
  adaptador ← crearAdaptadorGPS()                         // único "new" de adaptadores concretos
      XTR_4500L        → new AdaptadorXTR4500L(apiKey, codigoCM, cliente)   // codigoCM = CM del usuario logueado
      NAVTRACK_QX_7A   → new AdaptadorNavTrackQX7A(apiKey, cliente)
      GEOPULSE_MTR_900 → new AdaptadorGeoPulseMTR900(apiKey, cliente)
  datosLocalizacionJSON ← adaptador.obtenerDatosLocalizacion(bolsines como Bolsin[])  // una sola llamada
  ubicaciones ← cada fila convertida a (numero, latitud, longitud, fechaHora)
  sinUbicacion ← números enviados − números de las filas (motivo SIN_DATOS)          // RF-017
  mapaObject ← obtenerMapa(ubicaciones); devolver el resultado (parcial o total, RF-037, RF-038)

Adaptador.obtenerDatosLocalizacion(bolsines):
  datosAdaptados ← vacío
  solicitarDatosUbicacionBolsin(bolsines)
  devolver datosAdaptados

Adaptador.solicitarDatosUbicacionBolsin(bolsines):      // RF-014b
  por cada bolsin en bolsines:
      numero ← bolsin.getNumeroBolsin()
      intentar:
          respuestaServicio ← cliente.consultar(ruta del modelo, parámetros del modelo, apiKey)
          adaptarDatosUbicacion()
      ante error HTTP, tiempo agotado o formato inválido: registrar (sin la clave) y seguir   // RF-017, CL-016 a CL-021

Adaptador.adaptarDatosUbicacion():                       // RF-015
  fila ← extraer (numero, latitud, longitud, fechaHora) de respuestaServicio según el formato
  si ValidadorUbicacion acepta la fila: agregarla a datosAdaptados
```

Reintento (RF-039): el endpoint de ubicaciones recibe solo los números fallidos; el gestor los carga, verifica que sean de su CM y estén `Enviado`, y llama a `solicitarDatosLocalizacion` con un **adaptador nuevo** (RF-014c). Notificación: si el bolsín no tiene ubicación en memoria, se consulta con un adaptador nuevo y una colección de un solo bolsín.

### 13.4 Contratos

- **API REST propia: sin cambios de rutas ni de DTOs.** `SinUbicacionDto.motivo` pasa a ser siempre `SIN_RESPUESTA` (el gestor usa `SIN_DATOS` y el controller ya lo traduce así), porque las filas no informan la causa (la causa queda en el registro). El frontend ya lo muestra como "Sin respuesta del GPS". Un error de configuración (RF-016b) responde 200 con todos en `sinUbicacion`, `mapa: null` y el mensaje "La ubicación no está disponible por un error de configuración del GPS.".
- **Se eliminan** `PUT/GET /simulador/gps/fallos` y los tres endpoints del simulador.
- **API de la cátedra** (consumida, no expuesta): rutas, parámetros, encabezado `X-API-Key`, formatos y errores de la tabla de la sección C de la spec. URL base por defecto `http://localhost:8080`.
- **Puertos:** backend `http://localhost:8081/api`; API de la cátedra `http://localhost:8080`; frontend `http://localhost:5173` con proxy `/api` → 8081.

### 13.5 Semilla (D-21)

Mismo mecanismo que la sección 9 (clave natural, idempotente, estados antes que bolsines, transiciones con `cerrar()`/`enviar()`), con el contenido de la tabla de la spec:

| Dato | Contenido |
| --- | --- |
| Comisiones médicas | Las 11 de la API (`CM-CBA-01` a `CM-CBA-02`) con nombre, dirección, teléfono y correo de demostración |
| Usuarios y empleados | Un EB por CM origen (10), un GCM por CM destino (7), `eb.cm-juj-01` (A1) y `ed.cm-cba-01` (CL-001). Usuario `rol.código-en-minúsculas`, contraseña = código en mayúsculas, hasheada |
| Bolsines | 101 a 110 `Enviado` con origen y destino de la API; 111 y 112 `Enviado` desde `CM-CBA-01` (destinos `CM-MDZ-03` y `CM-ROS-02`); 113 `Cerrado`. Precinto `600` + número |
| Remitos y documentación | `R-7` + número; `EXP-2026-0` + número (Expediente); además `OFI-2026-0101` y `OFI-2026-0112` (Oficio) |

Migración (RF-045b): la semilla no borra datos. Para pasar de la revisión 1 se borra `backend/data/` **una vez** con el backend detenido; queda escrito en `README.md` y en `MEMORY.md`.

### 13.6 Decisiones del plan (revisión 2)

| # | Decisión | Alternativa descartada y por qué |
| --- | --- | --- |
| P-14 | El Adapter vive en `patrones/`, que ya existe en la arquitectura y queda vacío al quitar el Iterator. | `servicio/`: mezclaría el patrón con las demás fronteras y lo haría menos visible en la defensa. |
| P-15 | Los adaptadores reciben `ClienteApiGps` como último parámetro del constructor; el `RestTemplate`, la URL base y el tiempo de espera viven en ese bean. | Que cada adaptador cree su propio `RestTemplate` y lea la configuración: repite infraestructura en tres clases y no se puede simular en los tests. Un adaptador singleton de Spring: contradice RF-014c. |
| P-16 | El gestor crea el adaptador en un método propio `crearAdaptadorGPS()` con un `switch` sobre `ModeloGps`. Los tests de gestor lo reemplazan (subclase de prueba) para devolver un adaptador simulado; los de Spring simulan `ClienteApiGps` y ejercitan los adaptadores reales (ajuste de T14: el gestor es prototype y un espía de Spring no lo intercepta de forma fiable). | Una fábrica separada inyectable: agrega una clase que el diseño no tiene y saca el `new` del gestor. |
| P-17 | `ValidadorUbicacion` concentra la validación de rangos, fecha y número para los tres adaptadores. | Repetirla en cada adaptador: tres copias de la misma regla de RF-017. |
| P-18 | Las claves de la API no tienen valor por defecto en `application.properties`: van en `backend/.env` (ignorado) y `.env.example` documenta las claves públicas de la cátedra. | Escribirlas por defecto en `application.properties`: AGENTS.md exige que las claves vayan por entorno. |
| P-19 | `SinUbicacionDto.motivo` se mantiene con el valor fijo `SIN_RESPUESTA` (traducción existente de `SIN_DATOS`). | Quitar el campo: rompería el contrato del frontend sin necesidad. Devolver la causa: el diseño devuelve solo filas y no tiene canal para la causa. |

### 13.7 Tests

| Nivel | Qué se prueba | Archivos | Cubre |
| --- | --- | --- | --- |
| Sin Spring | Por adaptador, con `ClienteApiGps` simulado: formato correcto (incluida la fecha sin segundos de NavTrack), dato inválido (latitud 200, faltante, número distinto), tiempo agotado, 404 y 401; un bolsín que falla no corta a los demás; un adaptador nuevo no trae filas previas | `patrones/AdaptadorXTR4500LTest`, `AdaptadorNavTrackQX7ATest`, `AdaptadorGeoPulseMTR900Test` | RF-014b, RF-014c, RF-015, RF-016, RF-017; CL-007, CL-008, CL-016 a CL-019, CL-021 |
| Sin Spring | `ValidadorUbicacion` y `Bolsin.obtenerCodigoCMOrigen()`/`obtenerCodigoCMDestino()` | `patrones/ValidadorUbicacionTest`, `modelo/BolsinTest` | RF-015, RF-017 |
| Sin Spring | `ClienteApiGps` envía `X-API-Key` y arma la URL, con `MockRestServiceServer` | `servicio/ClienteApiGpsTest` | RF-014b, NRF-006 |
| Gestor | Con adaptador simulado: una sola llamada con todos los bolsines, ubicaciones y "sin ubicación" por diferencia, parcial y total, reintento con adaptador nuevo, configuración inválida, cada modelo crea su adaptador | `gestor/GestorConsultarSeguimientoBolsinesTest` | RF-014, RF-014c, RF-016b, RF-017, RF-037 a RF-039; criterio 13 |
| MockMvc y aceptación | Mismos contratos que la v1 con el adaptador simulado; semilla nueva (101, 111 y 112 para `eb.cm-cba-01`; A1 con `eb.cm-juj-01`) | `api/SeguimientoControllerTest`, `api/SesionControllerTest` | Criterios 1 a 8 y 10 |
| Semilla | Idempotencia y contenido de la tabla de la spec | `config/BootstrapDataTest` | RF-044 a RF-046 |
| Rendimiento | Igual que la v1, con adaptador simulado | `aceptacion/RendimientoConsultaTest` | NRF-001 |
| Manual con la API de la cátedra | Flujo principal (101 en el mapa), A1, A3 parcial (111 y 112), A3 total con la API detenida y reintento, y los tres valores de `app.gps.modelo` | — | Criterios 2, 5 y 13 |

Se eliminan `GpsTrackerClientTest`, `SimuladorGpsControllerTest`, `IteradorBolsinesTest` e `IteradorCambiosEstadoTest`. Los tests automatizados **no** dependen de que la API de la cátedra esté levantada.

### 13.8 Riesgos

| Riesgo | Mitigación |
| --- | --- |
| La API de la cátedra cambia sus datos o claves | Los tests usan dobles; la semilla y `.env.example` citan el repositorio de la cátedra como fuente y se verifican a mano antes de la defensa. |
| El espía de Mockito no intercepta `crearAdaptadorGPS()` en un gestor `@Transactional` | El método delega en un proveedor que solo los tests reemplazan, sin cambiar el `new` del código productivo. |
| Base de desarrollo con la semilla vieja | RF-045b: se borra `backend/data/` una vez; `BootstrapDataTest` corre sobre una base en memoria. |
| Conflicto de puertos | Backend en 8081 por defecto, configurable con `PORT`. |

### 13.9 Impacto documental (tarea T17)

ADR-007 nuevo (Adapter y API de la cátedra), ADR-003 y ADR-005 marcados como reemplazados, índice `docs/decisions/README.md`, `docs/architecture.md`, `manifest.md`, `MEMORY.md`, `specs/INDEX.md` y el estado de la spec al cerrar.

## 14. Revisión 3 — Consistencia perfecta con la 2da entrega

> Cubre la revisión 3 de la spec (RF-006b, RF-014, RF-014b, RF-014d, RF-045c, criterios 15 y 16; D-23 a D-29; tabla A.5.2). Prevalece sobre las secciones 1 a 13 donde las contradiga. Referencia: `DocumentosBase/Diagramas/2da entrega/` y el ejemplo de la cátedra (`DocumentosBase/ejemploAdministracióndeCamposImplementación.pdf`).

### 14.1 Resumen

El controller pasa a ser el boundary `InterfazConsultarSeguimientoBolsines`. Al elegir la opción crea un gestor para la sesión y lo conserva hasta `finCU()`; filtros, reintento y confirmación usan ese mismo gestor sin recargar. `tomarOpcionConsultarUbicacionBolsines()` hace el flujo completo de la dinámica en una sola operación: los métodos del análisis, `solicitarDatosLocalizacion()` (que anida `crearAdaptadorGPS()` y el `new`) y luego `obtenerDatosLocalizacion(bolsines)` al adaptador. Cada adaptador conversa con su `ServicioModelo*`, cuyas operaciones se llaman como los endpoints de la ERS. `Bolsin` toma los tipos del diagrama (precinto entero, peso `float`).

### 14.2 Artefactos

**C** = crear, **M** = modificar, **E** = eliminar. Rutas bajo `backend/src/main/java/com/utn/bolsines/` salvo indicación.

| Acción | Archivo | Responsabilidad | Cubre |
| --- | --- | --- | --- |
| C | `servicio/ServicioModeloXTR4500L.java` | `getBolsinLocation(String apiKey, int nroBolsin, String codigoCMOrigen): String`; por dentro `ClienteApiGps.actual().consultar("/api/xtr-4500l/getBolsinLocation", …)` | RF-014b; D-27; A.5.2 |
| C | `servicio/ServicioModeloNavTrackQX7A.java` | `retrieveTrackingData(String apiKey, int nroBolsin, String codigoCMDestino): String` | RF-014b; D-27; A.5.2 |
| C | `servicio/ServicioModeloGeoPulseMTR900.java` | `fetchCargoPositions(String apiKey, int nroBolsin): String[][]`; convierte la matriz JSON a `String[][]` (antes lo hacía el adaptador) | RF-014b; D-27; A.5.2 |
| M | `servicio/ClienteApiGps.java` | Sigue siendo el bean HTTP. Agrega `static ClienteApiGps actual()`, registrado al construirse el bean, y `static void usar(ClienteApiGps)` solo para tests. Así los servicios se crean con `new` sin parámetros | D-27 |
| M | `patrones/AdaptadorXTR4500L.java` | Constructor `(apiKey, codigoCMOrigen)`; atributos `apiKey`, `codigoCMOrigen` (antes `codigoCM`), `nroBolsines: int[]`, `respuestaServicio`, `datosAdaptados` y el servicio `new ServicioModeloXTR4500L()` (agregación). Sin `ClienteApiGps` | RF-014b; D-27; A.5.2 |
| M | `patrones/AdaptadorNavTrackQX7A.java` | Constructor `(apiKey)`; atributos `apiKey`, `codigoCMDestino: String[]`, `nroBolsines: int[]`, `respuestaServicio`, `datosAdaptados` y su servicio. En cada vuelta guarda `getNumeroBolsin()` y `obtenerCodigoCMDestino()` | RF-014b; D-27; A.5.2 |
| M | `patrones/AdaptadorGeoPulseMTR900.java` | Constructor `(apiKey)`; atributos `apiKey`, `nroBolsines: int[]`, `respuestaServicio: String[][]`, `datosAdaptados` y su servicio | RF-014b; D-27; A.5.2 |
| M | `modelo/Bolsin.java` | `numeroPrecinto: Integer` (nulo mientras no tiene precinto), `peso: float`; `cerrar`, `reabrir` y `modificarBolsin` reciben `Integer`. Se eliminan `obtenerCodigoCMOrigen()` y `esTuCMOrigen()` | D-28, D-29; RF-045c |
| M | `repositorio/BolsinRepository.java`, `config/BootstrapData.java`, `servicio/InterfazCUNotificarUbicacionBolsin.java` | Precinto entero (`600` + número), peso `float`; el correo sigue mostrando el precinto como texto | RF-045c |
| C | `config/SesionDelPedido.java` | Componente que lee `X-Sesion-Id` del pedido HTTP en curso con `RequestContextHolder` (fuera de un pedido devuelve `null` → sesión inválida). Sin interceptor ni bean de alcance de pedido (ajuste de T21) | D-25; RF-006b |
| C | `gestor/EjecucionesConsultarSeguimiento.java` | Registro en memoria (`ConcurrentHashMap<sesionId, gestor>`): `iniciar()` crea un gestor nuevo con `ObjectProvider` y reemplaza el anterior; `obtener()` valida que la sesión siga activa (si no, la descarta y responde `SESION_INVALIDA`) y responde `EJECUCION_NO_INICIADA` si no hay ejecución; `finalizar()` la quita | RF-006b; D-25 |
| M | `gestor/GestorConsultarSeguimientoBolsines.java` | Atributos del diagrama: agrega `adaptadorGPS: IAdaptadorGPS`; `mapaObject: Object`. `tomarOpcionConsultarUbicacionBolsines()` y `comprobarEBLogueadoYBuscarSuCM()` sin parámetros (la sesión sale de `SesionDelPedido`). `solicitarDatosLocalizacion(): void` y `crearAdaptadorGPS(): void` públicas. Se agrega `reintentarDatosLocalizacion(List<Integer>)`. Se eliminan `consultarBolsines`, `obtenerComisionesDestino`, `obtenerUbicaciones`, `notificar`, `gpsConfigurado`, `consultarAdaptador` y `bolsinDeLaCM` | RF-006b, RF-014, RF-014d, RF-016b, RF-039; D-24 a D-26 |
| C | `api/InterfazConsultarSeguimientoBolsines.java` | Boundary (reemplaza a `SeguimientoController`): `private final EjecucionesConsultarSeguimiento ejecuciones`; endpoints de §14.4; traduce a DTOs | D-24; RF-006 |
| E | `api/SeguimientoController.java` | Reemplazado por el boundary | D-24 |
| M | `api/dto/*` | `BolsinesResponse` suma `ubicaciones`, `sinUbicacion` y `mapa` en la respuesta inicial; `numeroPrecinto` se sigue enviando como texto | D-26 |
| M | `gestor/excepciones/ErrorDeNegocioException.java`, `api/ManejadorErroresRest.java` | Código nuevo `EJECUCION_NO_INICIADA` → 409 | RF-006b |
| M | `frontend/src/api/*`, `frontend/src/paginas/PantallaSeguimientoBolsines.jsx` | `iniciarConsulta()`, `filtrarBolsines()`, `reintentarUbicaciones()` y `notificar()`. La carga inicial hace un solo pedido; ante 409 inicia de nuevo; después de notificar inicia una nueva ejecución para seguir operando | D-26; RF-018, RF-032 |

### 14.3 Algoritmo

```
Boundary POST /seguimiento/consulta  (opcionConsultarUbicacionBolsines)
  gestor <- ejecuciones.iniciar(sesión del pedido)        // flecha punteada: el boundary crea el gestor
  devolver DTO(gestor.tomarOpcionConsultarUbicacionBolsines())

Gestor.tomarOpcionConsultarUbicacionBolsines(): ResultadoConsulta     // RF-014d
  comprobarEBLogueadoYBuscarSuCM()
  obtenerBolsinesCMUsuarioLogueado()
  obtenerBolsinesEnviados()
  si arrayBolsinesEnviados está vacío: devolver A1 (sin GPS)          // RF-035
  solicitarDatosLocalizacion()
  ubicaciones, sinUbicacion <- filas de datosLocalizacionJSON comparadas con arrayBolsinesEnviados
  mapaObject <- obtenerMapa(ubicaciones)
  devolver resultado (CM, bolsines, CM destino, ubicaciones, sinUbicacion, mapa, mensaje)

Gestor.solicitarDatosLocalizacion(): void
  crearAdaptadorGPS()
  si adaptadorGPS es nulo (configuración inválida, RF-016b): datosLocalizacionJSON <- vacío; marcar error; terminar
  datosLocalizacionJSON <- adaptadorGPS.obtenerDatosLocalizacion(arrayBolsinesEnviados como Bolsin[])

Gestor.crearAdaptadorGPS(): void
  si falta el modelo o su clave: registrar el error (sin la clave); adaptadorGPS <- nulo; terminar
  apiKey <- clave del modelo
  adaptadorGPS <- new AdaptadorXTR4500L(apiKey, codigoCM) | new AdaptadorNavTrackQX7A(apiKey) | new AdaptadorGeoPulseMTR900(apiKey)

AdaptadorXTR4500L.solicitarDatosUbicacionBolsin(bolsines)
  por cada bolsin:
     numero <- bolsin.getNumeroBolsin(); agregarlo a nroBolsines
     respuestaServicio <- servicio.getBolsinLocation(apiKey, numero, codigoCMOrigen)   // error: sigue con el siguiente
     adaptarDatosUbicacion()
  (NavTrack además: codigo <- bolsin.obtenerCodigoCMDestino(), agregado a codigoCMDestino[] y enviado a retrieveTrackingData;
   GeoPulse: servicio.fetchCargoPositions(apiKey, numero))

Boundary GET  /seguimiento/bolsines?precinto&cmDestino      -> gestor.tomarSeleccionBolsinYFiltros(...) sobre la colección cargada
Boundary POST /seguimiento/ubicaciones/reintento {numeros}  -> gestor.reintentarDatosLocalizacion(numeros)
     solo números de arrayBolsinesEnviados; crearAdaptadorGPS(); adaptadorGPS.obtenerDatosLocalizacion(faltantes)   // RF-039, RF-014c
Boundary POST /seguimiento/notificaciones {numeroBolsin}    -> gestor.tomarConfirmacion(numero); ejecuciones.finalizar(sesión)
     el bolsín sale de arrayBolsinesEnviados y se vuelve a leer del repositorio para verificar que siga Enviado
```

### 14.4 Contratos

| Método y ruta | Antes | Respuesta |
| --- | --- | --- |
| `POST /api/seguimiento/consulta` | `GET /bolsines` + `GET /comisiones-destino` + `POST /ubicaciones` | `BolsinesResponse` con CM, totales, filtros vacíos, CM destino, bolsines, `ubicaciones`, `sinUbicacion`, `mapa` y mensaje (A1, A3 o error de configuración) |
| `GET /api/seguimiento/bolsines?precinto&cmDestino` | misma ruta, pero recargaba | Mismo DTO sin ubicaciones nuevas: el frontend conserva las que tiene. 409 `EJECUCION_NO_INICIADA` si no hay ejecución |
| `POST /api/seguimiento/ubicaciones/reintento` | `POST /ubicaciones` | `UbicacionesResponse` (misma forma) |
| `POST /api/seguimiento/notificaciones` | igual | `NotificacionResponse`; la ejecución termina con `finCU()` |

Se eliminan `GET /seguimiento/comisiones-destino` y `POST /seguimiento/ubicaciones`. Los errores siguen el formato `{codigo, mensaje, detalles}`.

### 14.5 Decisiones del plan (revisión 3)

| # | Decisión | Alternativa descartada y por qué |
| --- | --- | --- |
| P-20 | Las ejecuciones por sesión viven en `EjecucionesConsultarSeguimiento`, que el boundary tiene como atributo final, y validan la sesión en cada uso. | Guardar el mapa dentro del controller: el cierre de sesión y los tests no tendrían un punto único. `@SessionScope` de Spring: la sesión del sistema viaja en un encabezado, no en una cookie. |
| P-21 | La sesión del pedido se lee del pedido HTTP en curso (`SesionDelPedido`) y no por parámetro, para que `tomarOpcion…()` y `comprobarEBLogueadoYBuscarSuCM()` no tengan parámetros. | Pasar el `sesionId` al gestor después de crearlo: agrega un mensaje entre la creación y `tomarOpcion…()` que la dinámica no tiene. |
| P-22 | `ClienteApiGps` expone una instancia estática para que los servicios se creen con `new` sin parámetros (la infraestructura no está modelada). | Inyectar el servicio en el adaptador: cambia el constructor del diagrama. Métodos estáticos en los servicios: el diagrama dibuja `:ServicioModeloXTR4500L` como objeto. |
| P-23 | El precinto es `Integer` (nulo hasta cerrar el bolsín) y se expone como texto en la API. | `int` con 0 como "sin precinto": un valor mágico. Exponerlo como número: cambia el frontend sin necesidad. |
| P-24 | Al notificar termina la ejecución (`finCU()`) y el frontend inicia una nueva para seguir operando. | Mantenerla después de `finCU()`: contradice el cierre del CU (RF-032). |

### 14.6 Tests

| Nivel | Qué se prueba | Archivos |
| --- | --- | --- |
| Sin Spring | Servicios: ruta, parámetros y conversión de GeoPulse con un `ClienteApiGps` simulado | `servicio/ServicioModelo*Test` (nuevos) |
| Sin Spring | Adaptadores con los constructores del diagrama; `nroBolsines` y `codigoCMDestino` se llenan en el recorrido; los casos de error de T13 siguen pasando | `patrones/Adaptador*Test` |
| Sin Spring | `Bolsin` con precinto entero y peso `float`; sin `obtenerCodigoCMOrigen()` | `modelo/BolsinTest` |
| Gestor | Orden de mensajes de RF-014d con un adaptador simulado que registra las llamadas: una sola `obtenerDatosLocalizacion()` con `arrayBolsinesEnviados`; `crearAdaptadorGPS()` guarda en `adaptadorGPS`; configuración inválida; reintento solo con faltantes; filtros sin recargar | `gestor/GestorConsultarSeguimientoBolsinesTest` |
| Gestor | Ejecuciones: una por sesión, reemplazo al iniciar, sesión cerrada descarta, 409 sin ejecución, dos sesiones aisladas | `gestor/EjecucionesConsultarSeguimientoTest` (nuevo) |
| MockMvc | Los cuatro endpoints, A1, A2, A3 y la notificación de punta a punta en pedidos separados | `api/InterfazConsultarSeguimientoBolsinesTest` (reemplaza `SeguimientoControllerTest`) |
| Semilla y rendimiento | Precinto entero; rendimiento con la consulta única | `config/BootstrapDataTest`, `aceptacion/RendimientoConsultaTest` |
| Manual | Flujo completo contra la API de la cátedra con los tres modelos, en escritorio y a 375 px | — |

### 14.7 Riesgos

| Riesgo | Mitigación |
| --- | --- |
| Bolsines guardados entre pedidos quedan fuera de la sesión de JPA (`LazyInitializationException`) | Se cargan con el grafo de cambios de estado y con origen y destino; los remitos se leen por repositorio. Test MockMvc que filtra y notifica en pedidos separados. |
| Un bolsín cambia de estado entre la consulta y la confirmación | La confirmación lo vuelve a leer del repositorio y verifica que siga `Enviado` (ya existe). |
| Memoria por ejecuciones abandonadas | Se reemplazan al reiniciar y se descartan con la sesión cerrada; es un sistema de demostración con pocas sesiones. |
| La respuesta inicial tarda lo que tarda el GPS | La pantalla muestra el esqueleto de carga (RF-018); el tiempo de espera por bolsín ya está acotado. |
| Estado estático de `ClienteApiGps` en los tests | Cada test que lo usa lo fija y lo restaura en `@AfterEach`. |

### 14.8 Impacto documental (tarea T24)

Convención de nombres y anexos A.1, A.2 y A.4 de la spec, `docs/architecture.md`, ADR-007 (servicios por modelo y boundary), `docs/domain.md` (precinto entero), `MEMORY.md`, `specs/INDEX.md` y nueva corrida de la auditoría (`docs/Auditoria-UML-CU36.docx`).

### 14.9 A4: cancelar la consulta (D-30, RF-040b)

| Acción | Archivo | Responsabilidad |
| --- | --- | --- |
| M | `gestor/EjecucionesConsultarSeguimiento.java` | `terminar()`: valida la sesión del pedido y quita y devuelve el gestor en curso, o `null` si no hay. |
| M | `api/InterfazConsultarSeguimientoBolsines.java` | `DELETE /seguimiento/consulta` → `tomarCancelacion()`: si hay gestor, le envía `finCU()`; responde 204 también sin ejecución. |
| M | `frontend/src/api/seguimiento.js`, `paginas/PantallaSeguimientoBolsines.jsx` | `cancelarConsulta()`; botón "Cancelar consulta" junto a "Actualizar"; al cancelar se muestra "Se canceló la consulta." con la acción "Volver a consultar". |

Tests: MockMvc (cancelar → 204, sin correo, sin cambios de estado y los pasos siguientes dan 409; cancelar sin ejecución → 204) y unitario de `terminar()`. Verificación en Chrome del botón, del aviso y de volver a consultar, también a 375 px.

