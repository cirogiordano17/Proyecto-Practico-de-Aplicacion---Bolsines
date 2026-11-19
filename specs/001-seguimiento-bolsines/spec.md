# Spec 001 — Consultar seguimiento de bolsines (CU 36)

Estado: aprobada — revisión 2 implementada el 2026-11-17 (T12 a T17). **Revisión 3 implementada el 2026-11-18** (consistencia perfecta con los diagramas de la 2da entrega, D-23 a D-29; T18 a T24). Pendiente la validación RF por RF (`sdd-validate`).
Revisión 3 (consistencia diagramas ↔ código): los diagramas de la 2da entrega (`DocumentosBase/Diagramas/2da entrega/PPAI 2DA ENTREGA - Copia de ESTATICA.pdf` y `- Copia de DINAMICA.pdf`, versión con `nroBolsines: Int[]`, D-32) pasan a ser la referencia literal y se aplica la convención de implementación de la cátedra (`DocumentosBase/ejemploAdministracióndeCamposImplementación.pdf`). Origen: `docs/Auditoria-UML-CU36.docx` con las correcciones del grupo. Reemplaza la desviación P-15 (constructores con `ClienteApiGps`) y la tabla A.5.1.
Revisión 2 (2da entrega): **patrón Adapter para el GPS Tracker** contra la **API de GPS provista por la cátedra** (D-18 a D-22). Reemplaza D-15 y la parte de GPS de D-4, y reemplaza D-14 en lo que respecta al Adapter. El patrón Iterator se elimina del proyecto (D-20). Revisión 1: v1 sin patrones (D-14 a D-17).
Caso de uso: **CU 36 — Consultar seguimiento de bolsines** (grupo impar), con las máquinas de estados de **Remito** y **Bolsín**.
Fuentes: `docs/requirements/casos-de-uso.md` (CU 36, CU 19, CU 28, CU 31), `docs/requirements/reglas-de-negocio.md`, `docs/requirements/requerimientos-no-funcionales.md`, `docs/domain.md`, los **tres diagramas sin patrones** de `DocumentosBase/Diagramas/1era entrega/` —`RCU36-VistaEstatica-Escencial-Base`, `RCU36-VistaDinamica-Base` y `MaquinasDeEstadoBolsinRemito-Base`—, el **diseño del Adapter del grupo** (`docs/historial/2026-11-17-cambios-adapter-gps.md` §2: `IAdaptadorGPS` y los tres adaptadores), el **contrato de la API de GPS de la cátedra** (repositorio `LiberaeMentis/dsi-api-bolsines`) y las decisiones D-1 a D-22 de esta spec.

## Contexto y objetivo

La CMC y las comisiones médicas jurisdiccionales intercambian documentación en bolsines precintados. Una vez que el correo retira un bolsín de la CM de origen, el bolsín queda `Enviado` y no hay visibilidad de dónde está hasta que llega a destino.

El objetivo de este caso de uso es que el **Encargado de Bolsines (EB)** consulte, en un mapa, la ubicación de los bolsines que su comisión médica tiene en tránsito, pueda filtrarlos y, al elegir uno, notifique por correo al **Gerente de Comisión Médica (GCM)** de la comisión de destino con el número de bolsín, las coordenadas y la fecha/hora de la última actualización.

El CU 36 se implementa completo (backend y frontend) porque la entrega exige una versión funcional del sistema. Ese requisito arrastra tres necesidades mínimas: el modelo de datos del dominio implicado, un inicio de sesión mínimo que permita saber quién consulta y cuál es su CM, y datos de prueba que permitan demostrar el CU y sus flujos alternativos.

**Objetivo medible:** partiendo de datos semilla y de una sesión iniciada con las credenciales de semilla, el EB puede ver en un mapa todos los bolsines `Enviado` de su CM, filtrarlos por precinto y por CM destino, seleccionar uno y generar el correo de notificación al GCM destino, sin modificar el estado de ningún bolsín, remito ni documentación.

## Usuarios y actores

| Actor | Tipo | Rol en el CU |
| --- | --- | --- |
| Encargado de Bolsines (EB) | Persona | Actor principal: inicia sesión, consulta el mapa, filtra, selecciona un bolsín y confirma la notificación. |
| Gerente de Comisión Médica (GCM) | Persona | Actor secundario: destinatario del correo con la ubicación del bolsín; no opera el sistema en este CU. |
| GPS Tracker | Software | Provee número de bolsín, latitud, longitud y fecha/hora de última actualización. En el PPAI es la **API de GPS de la cátedra**, un servicio externo que expone los tres modelos del ERS (D-19). |
| Servidor de mapas | Software | Provee la visualización del mapa (en el PPAI se sustituye por un servidor de mapas libre, ver D-4). |
| Servidor de correo | Software | Entrega la notificación al GCM destino (en desarrollo se simula, ver D-3). |

Todos los actores personas operan identificados: el EB debe tener una sesión activa para acceder al CU (RF-001 a RF-005). La sesión no otorga permisos a otros roles: solo el EB opera el CU.

## Historias de usuario

- **HU-1.** Como EB, quiero iniciar sesión con mi usuario, para que el sistema sepa a qué comisión médica pertenezco.
- **HU-2.** Como EB, quiero ver en un mapa la ubicación de los bolsines que mi comisión médica tiene en tránsito, para saber dónde está la documentación que envié.
- **HU-3.** Como EB, quiero filtrar los bolsines por número de precinto, para encontrar rápidamente un bolsín puntual.
- **HU-4.** Como EB, quiero filtrar los bolsines por comisión médica destino, para ver solo los envíos dirigidos a un destino.
- **HU-5.** Como EB, quiero seleccionar un bolsín del mapa y notificar su ubicación al GCM destino, para que el destino sepa cuándo llega el envío.
- **HU-6.** Como EB, quiero que el sistema me avise cuando no hay bolsines en tránsito o cuando el GPS no responde, para no confundir "sin datos" con "sin envíos".
- **HU-7.** Como GCM destino, quiero recibir un correo con número de bolsín, coordenadas y última actualización, para coordinar la recepción.

## Definiciones

| Término | Significado preciso en esta spec |
| --- | --- |
| **Bolsín en tránsito** | Bolsín cuyo cambio de estado actual (el `CambioEstadoBolsin` sin fecha/hora de fin) corresponde al estado `Enviado`. Es la única población que consulta el CU. El estado no se guarda en el bolsín: se resuelve por la cadena de sus cambios de estado (D-17). |
| **Estado actual de un bolsín** | Resultado de la cadena `buscarCambioEstadoActual() → sosActual() → sosEnviado() → esEnviado()`: el bolsín busca su cambio actual, el cambio pregunta si es el actual por `fechaHoraFin` nula, el cambio actual pregunta a su `Estado` si es `Enviado` y el estado responde. El bolsín expone el resultado en `esEnviado()` (D-17). |
| **Sesión activa** | `Sesion` registrada sin fecha/hora de fin. En esta entrega no hay expiración automática por inactividad: la sesión termina cuando el EB la cierra, y una sesión inexistente o cerrada se trata como "sin sesión" (RF-004). |
| **CM del usuario logueado** | Comisión médica a la que está asignada el empleado de la sesión activa. Es el criterio de filtrado de origen; el EB no la elige. |
| **Ubicación de un bolsín** | Conjunto de cuatro datos: número de bolsín, latitud, longitud y fecha/hora de la última actualización. Cualquier respuesta del GPS que no permita obtener los cuatro se considera "sin ubicación". |
| **Última actualización** | Instante informado por el GPS Tracker en el que el dispositivo reportó la posición. No es la hora de la consulta. |
| **Precinto vigente** | Número de precinto actual del bolsín. Si el bolsín se reabrió, es el último número registrado. |
| **GCM destino** | Empleado con rol GCM asignado a la comisión médica destino del bolsín seleccionado. |
| **Filtro** | Restricción aplicada sobre los bolsines ya cargados en pantalla. No dispara una nueva consulta al GPS. |
| **Selección** | Bolsín elegido por el EB, desde el mapa o desde el listado, sobre el que se ofrece notificar. |
| **Notificación** | Envío del correo del paso 11 del CU, delegado en el CU 31. Incluye número de bolsín, fecha/hora de última actualización, coordenadas y el detalle de la documentación del bolsín. No se persiste como dato de negocio (D-8). |
| **Documentación del bolsín** | Conjunto de las documentaciones incluidas en los remitos del bolsín, identificadas por tipo y número (por ejemplo, expediente u oficio). Es el detalle que el ERS pide incluir en la notificación (D-12). |
| **Marca de tiempo del sistema** | Instante que genera exclusivamente el servidor con el reloj del sistema en la zona `America/Argentina/Buenos_Aires`. Aplica a inicio y fin de sesión, cambios de estado y notificación; el frontend no calcula "hoy" ni corrige horas, solo formatea lo que recibe. |
| **Recorrido de bolsines y cambios de estado** | El sistema recorre directamente la colección de bolsines ya cargada y, para cada bolsín, su colección de `CambioEstadoBolsin`, sin patrón Iterator (D-14, D-20). El filtro por precinto y CM destino se evalúa durante ese recorrido. |
| **Modelo de GPS configurado** | Modelo de GPS Tracker (`XTR-4500L`, `NavTrack QX-7A` o `GeoPulse MTR-900`) que el sistema usa para **todas** las consultas de ubicación. Se elige por configuración, no por el número del bolsín (D-22). |
| **Fila de ubicación** | Resultado adaptado de un bolsín: cuatro valores en este orden —número de bolsín, latitud, longitud y fecha/hora de última actualización—. Los tres modelos producen filas con la misma forma; un bolsín sin ubicación no produce fila (D-18). |
| **Consulta de solo lectura** | El CU 36 no cambia el estado de bolsines, remitos ni documentación ni guarda registros nuevos en la base. Su único efecto externo es la notificación. |

### Convención de nombres de los diagramas (y desviaciones documentadas)

El TP se corrige contra los diagramas de Lucidchart del RCU36, por lo que **los nombres de clases, atributos, operaciones, roles y multiplicidades se conservan tal cual figuran en ellos**, incluidos los que no siguen la convención de identificadores en inglés del proyecto. Cuando el diagrama contiene un error que impide compilar o representa mal el modelo, se aplica la corrección mínima y se registra acá:

| Diagrama | Tratamiento | Motivo |
| --- | --- | --- |
| `<<Emtity>> Usuario` | Se implementa como `<<Entity>> Usuario` | Error de tipeo del estereotipo. |
| `fecharHoraFin`, `fecharHoraInicio` | `fechaHoraFin`, `fechaHoraInicio` | Error de tipeo; sin él el nombre no es legible. Se anota la desviación en el código. |
| `1...*` (Bolsin → CambioEstadoBolsin) | `1..*` | Notación inválida en UML; la intención (uno o más) no cambia. |
| `InterfazGPS` (vista esencial) | Se materializa como `IAdaptadorGPS`, el *Target* del Adapter | El diseño del grupo reemplaza la frontera única de la vista esencial por la interfaz del patrón con tres adaptadores (D-18). La operación `obtenerDatosLocalizacion()` conserva su nombre. |
| `Bolsin[]` y `String[][]` (`IAdaptadorGPS`) | Se conservan como arreglos de Java en la firma | Los tipos del diseño son representables tal cual; las filas se devuelven como `String[][]` (D-18). |
| `new()` en `Bolsin`, `Remito`, `Usuario` | Constructor de la clase | En Java la creación es el constructor; la operación se documenta como tal. En `Bolsin` y `Remito` el constructor recibe además el `EstadoRepository` para resolver el estado inicial (D-16). |
| `Bolsin` no declara `esEnviado()` | Se agrega la operación `esEnviado()` al `Bolsin` | D-17: el bolsín resuelve su estado por la cadena de cambios de estado y debe poder responder si está en tránsito sin comparar cadenas en el gestor. Se documenta también en el Anexo A.4. |
| `Bolsin → Remito` (multiplicidad `1..*`, agregación con el rombo del lado del Bolsín) | Se implementa tal cual: un bolsín agrupa **uno o más** remitos. La navegabilidad `Remito → Bolsin` (a lo sumo un bolsín) es una decisión de implementación fijada por `docs/domain.md`, no una corrección al diagrama | El diagrama modela la composición del bolsín; `docs/domain.md` fija la cardinalidad del lado del remito y no contradice la agregación. |
| Operaciones de entidad que recorren colecciones (`obtenerBolsinXCMOrigen()`, `obtenerBolsinesEnviado()`) | Se conservan en la entidad y reciben la colección de candidatos que entrega la persistencia | El diagrama las ubica en `Bolsin`; moverlas a un servicio rompería la trazabilidad. |
| Estados del Remito | Se implementan los 7 valores de `docs/domain.md` (incluye `Recibido y rechazado`) | El diagrama de máquinas transcrito muestra 6 y omite ese estado, que el ERS y `docs/domain.md` sí exigen (D-9). |
| `Recibido en CM destino` (prosa) / `RecibidoEnCMDestino` (diagrama) | Se persiste el identificador del diagrama y se muestra la etiqueta legible | Misma cosa, dos representaciones: valor y rótulo. |
| `DeBaja` (diagrama) / `De baja` (prosa y ERS) | Se persiste el identificador del diagrama y se muestra la etiqueta legible | Misma cosa, dos representaciones: valor y rótulo. |
| `Bolsin` no declara `obtenerCodigoCMOrigen()` ni `obtenerCodigoCMDestino()` (revisión 2) | Se agregan las dos operaciones de consulta | Los adaptadores las necesitan para enviar el código de CM a la API (D-18). Se documentan también en el Anexo A.4. |
| ~~Constructores de los adaptadores con un último parámetro `ClienteApiGps` (revisión 2)~~ | **Sin efecto por D-27 (revisión 3):** los constructores son exactamente los del diagrama | La infraestructura HTTP queda detrás de las clases `ServicioModelo*` del diagrama. |
| `InterfazConsultarSeguimientoBolsines` (boundary) (revisión 3) | Se materializa como el **controller REST** del CU, que conserva el nombre de la clase | Convención de la cátedra: el punto de entrada de una API REST es el boundary (D-24). |
| Mensajes del gestor a la pantalla (`mostrar…`, `habilitar…`, `informarEjecucionExitosa` hacia la pantalla) (revisión 3) | No se implementan como mensajes: la información vuelve en el retorno de las operaciones del gestor | Convención de la cátedra para APIs REST (D-24). |
| `tomarOpcionConsultarUbicacionBolsines(): void` (revisión 3) | Devuelve el resultado de la consulta | Consecuencia de la fila anterior; la cátedra conserva el nombre y agrega el retorno (D-24). Se pide quitar `: void` del diagrama. |
| `Bolsin[]` (`arrayBolsinesCMOrigen`, `arrayBolsinesEnviados`) (revisión 3) | `List<Bolsin>` en el gestor; `Bolsin[]` en `obtenerNroBolsin()`; `int[]` (`Int[]`) en las firmas de `IAdaptadorGPS` (D-32) | Equivalencia aceptada por el grupo; el ejemplo de la cátedra usa listas. |
| `Date` (`Bolsin.fecha`) e `Int` (revisión 3) | `LocalDate` e `int` | `java.util.Date` está prohibido por la constitución §4; la fecha sin hora es `LocalDate`. |
| `mapaObject` con tipo `Object` (revisión 3) | Se declara `Object` | Tal cual el diagrama; el gestor guarda ahí el mapa que arma la interfaz de mapas (D-28). |
| Línea de vida `:ServicioModeloXTR4500L` sin mensaje de creación (revisión 3) | El adaptador crea su servicio al construirse y lo conserva (agregación del diagrama) | El diagrama no muestra quién crea el servicio; se resuelve dentro del constructor del adaptador sin agregar parámetros (D-27). |
| `Sesion` solo declara `getUsuarioLogueado()` | Se agrega la creación y el cierre de la sesión | El inicio de sesión mínimo (D-7) los necesita; el diagrama no los declara porque el CU 36 asume la sesión abierta. |

## Alcance

**Incluye**

1. El inicio de sesión mínimo con credenciales de los datos semilla, la recuperación de la sesión y el cierre de sesión.
2. La pantalla de consulta de seguimiento de bolsines con su acceso desde el sistema.
3. La identificación del usuario logueado, su CM y su permiso para operar el CU.
4. La selección de los bolsines `Enviado` de la CM del usuario.
5. La obtención de ubicaciones desde la **API de GPS de la cátedra**, con los tres modelos del ERS y sus tres formatos, mediante el **patrón Adapter**: una interfaz `IAdaptadorGPS` y un adaptador por modelo, con el modelo elegido por configuración (D-18, D-19, D-22).
6. El recorrido directo de los bolsines en tránsito y de los cambios de estado de cada bolsín, con el filtro por precinto y CM destino aplicado durante el recorrido (sin Iterator, D-14, D-20).
7. La visualización de los bolsines en un mapa con un marcador por bolsín y la selección de un bolsín.
8. Los filtros por número de precinto y por CM destino.
9. La confirmación y el envío del correo de notificación al GCM destino (delegando en el CU 31).
10. Los flujos alternativos **A1** (sin bolsines en tránsito), **A2** (filtro sin resultados) y **A3** (GPS sin ubicación, parcial y total), y los cierres **A4** (cancelación) y **A5** (no notificar).
11. Los datos semilla y el modelo de datos mínimo para que el CU sea demostrable de punta a punta, incluidas las entidades mínimas de documentación (`Documentacion`, `DetalleRemito`, `TipoDocumento`) para que la notificación pueda detallar la documentación del bolsín (D-12).
12. La implementación y validación de las máquinas de estados de **Bolsín** y de **Remito** en el modelo (transiciones inválidas rechazadas, con tests de dominio). **Estas máquinas no se cubren con requisitos funcionales ni criterios de aceptación de esta spec** por decisión del usuario (D-11): el CU 36 solo lee el estado actual y no invoca ninguna de sus transiciones.
13. La creación de bolsines y remitos con su estado inicial `Creado` resuelto desde el repositorio de estados, y la resolución del estado del bolsín por la cadena de sus cambios de estado (D-16, D-17).

## Fuera de alcance

- **Patrón Iterator: eliminado del proyecto (D-20).** El diseño del grupo usa Adapter como patrón acordado; `IIterador`, `IAgregado`, `IteradorBolsines` e `IteradorCambiosEstado` no forman parte del alcance y su código sin uso se elimina. RF-022 queda sin efecto.
- **Otros patrones GoF** (Observer y la separación servicio/notificador de la notificación): fuera de alcance.
- **Simulador de GPS propio e interruptor de fallos:** se eliminan; la API de la cátedra los reemplaza (D-19). El sistema no modifica ni administra los datos de esa API.
- **Selección del modelo de GPS por bolsín** (regla de la v1 por número de bolsín) y **combinar modelos en una misma consulta**: fuera de alcance; el modelo es uno solo por configuración (D-22).
- CU 19 (Generar bolsín) y CU 28 (Registrar recepción de bolsín) como funcionalidades navegables: solo se usan como contexto y para justificar el modelo y los datos semilla.
- CU 31 (Notificar ubicación de bolsín) más allá de lo necesario para enviar el correo del paso 11: no se implementa su pantalla ni su gestión de reintentos ni su historial.
- Autenticación corporativa real (directorio, SSO, Microsoft Graph), JWT, recuperación de contraseña, alta y baja de usuarios, y expiración automática de sesión por inactividad. El mecanismo mínimo se fija en D-7.
- Roles distintos del Encargado de Bolsines como usuarios del CU: el GCM solo recibe el correo.
- ABM de usuarios, roles, comisiones médicas, tipos de documento y parámetros.
- Seguimiento histórico de bolsines ya recibidos o dados de baja; consulta de remitos o documentación suelta.
- Reportes y estadísticas (Power BI), gestión de convenios con el correo y gestión de extravío de bolsines.
- Integración con Google Maps y con un dispositivo GPS físico.
- Trazabilidad geográfica histórica (guardar el recorrido de cada bolsín).
- Persistencia de las notificaciones enviadas: la evidencia queda en el registro de la aplicación (D-8).
- Requisitos funcionales y criterios de aceptación de las máquinas de estados de Bolsín y Remito: se implementan y se prueban en el dominio, sin RF (D-11). Tampoco se implementa la creación de remitos o documentaciones desde la interfaz: las entidades de documentación son modelo y datos semilla (D-12).
- Alta, edición o baja de documentación, remitos, tipos de documento, usuarios y comisiones médicas: no hay CU de registro ni pantallas para eso en esta entrega.

## Requisitos funcionales

> Convención de esta revisión: los requisitos agregados después de la auditoría llevan sufijo (`RF-031b`, `RF-010b`, `RF-010c`, `RF-010d`, `RF-022b`) para no renumerar los existentes. Los 50 RF originales conservan su número. RF-022 (Iterator) queda sin efecto por D-20 y su número no se reutiliza. La revisión 2 agrega `RF-014b`, `RF-014c`, `RF-016b` y `RF-045b` con el mismo criterio.

### A. Sesión y acceso al caso de uso (RF-001 a RF-009)

- **RF-001.** CUANDO un empleado ingresa su usuario y su contraseña, EL SISTEMA debe verificar las credenciales contra los datos almacenados y, si son correctas, iniciar una sesión registrada con el usuario y la fecha/hora de inicio.
- **RF-002.** SI el usuario no existe o la contraseña no corresponde, ENTONCES EL SISTEMA debe rechazar el inicio de sesión con un mensaje en español que no revele cuál de los dos datos es incorrecto, y no debe crear ninguna sesión.
- **RF-003.** CUANDO se inicia una sesión, EL SISTEMA debe entregar un identificador de sesión que el frontend conserva únicamente en memoria durante la navegación, sin almacenarlo en el navegador de forma persistente.
- **RF-004.** CUANDO el frontend envía un identificador de sesión, EL SISTEMA debe recuperar la sesión y el usuario logueado; SI el identificador no corresponde a una sesión activa, ENTONCES EL SISTEMA debe rechazar la operación e informar que debe iniciar sesión.
- **RF-005.** CUANDO el usuario cierra la sesión, EL SISTEMA debe registrar la fecha/hora de fin de la sesión y dejar el identificador inválido para operaciones posteriores.
- **RF-006.** CUANDO el EB selecciona la opción "Consultar seguimiento de bolsines", EL SISTEMA debe habilitar la pantalla de consulta de ubicación de bolsines.
- **RF-006b (revisión 3).** CUANDO el EB selecciona la opción, EL SISTEMA debe iniciar una ejecución del caso de uso propia de su sesión que conserve los datos cargados (usuario, CM, bolsines en tránsito, ubicaciones y bolsín seleccionado) entre los pasos siguientes —filtros, selección, reintento y confirmación— sin volver a cargarlos; la ejecución termina con `finCU()`, con una nueva selección de la opción o al cerrar la sesión, y nunca es visible para otra sesión (D-25).
- **RF-007.** CUANDO se habilita la pantalla, EL SISTEMA debe determinar el usuario logueado y la comisión médica a la que está asignado, sin pedirle esos datos al EB.
- **RF-008.** SI el usuario logueado no tiene el rol Encargado de Bolsines, o no está asignado a una comisión médica, ENTONCES EL SISTEMA debe denegar la consulta e informar la causa concreta (falta de permiso o falta de asignación).
- **RF-009.** CUANDO se identifica la CM del usuario logueado, EL SISTEMA debe mostrar su nombre y su código en la pantalla.

### B. Selección de los bolsines en tránsito (RF-010 a RF-013)

- **RF-010.** EL SISTEMA debe considerar en tránsito únicamente los bolsines cuyo estado actual sea `Enviado`.
- **RF-011.** CUANDO el EB consulta el seguimiento, EL SISTEMA debe obtener los bolsines en tránsito cuya CM origen sea igual a la CM del usuario logueado, y excluir los de cualquier otra CM.
- **RF-012.** Para cada bolsín en tránsito, EL SISTEMA debe conocer su número de bolsín, su precinto vigente y su CM destino.
- **RF-013.** SI la CM del usuario logueado no tiene bolsines en tránsito, ENTONCES EL SISTEMA debe aplicar el flujo A1 (RF-035).

### C. Ubicación desde el GPS Tracker (RF-014 a RF-018)

> **Revisión 2.** RF-014 a RF-017 se reescriben para el patrón Adapter y la API de la cátedra (D-18, D-19); RF-014b, RF-014c y RF-016b son nuevos. RF-018 no cambia.

> **Revisión 3.** RF-014 y RF-014b se precisan según la vista dinámica de la 2da entrega (D-26, D-27) y se agrega RF-014d.

- **RF-014.** CUANDO se completa la selección de bolsines **dentro de la misma operación que inició el EB al elegir la opción** (revisión 3), EL SISTEMA debe crear un adaptador del **modelo de GPS configurado** y enviarle **en una sola llamada** —`obtenerDatosLocalizacion(nroBolsines)`, con los números que obtiene `obtenerNroBolsin()` (D-32)— la colección completa de bolsines en tránsito de la CM del usuario logueado que ya cargó la ejecución (`arrayBolsinesEnviados`), sin volver a buscarlos; el gestor no recorre los bolsines para consultar el GPS (D-18, D-26).
- **RF-014d (revisión 3).** EL SISTEMA debe seguir este orden de mensajes, que es el de la vista dinámica: `tomarOpcionConsultarUbicacionBolsines()` → los métodos del análisis (`comprobarEBLogueadoYBuscarSuCM()`, `obtenerBolsinesCMUsuarioLogueado()`, `obtenerBolsinesEnviados()`) → `solicitarDatosLocalizacion()`, que anida `crearAdaptadorGPS()` (que crea el adaptador con `new` y lo guarda en `adaptadorGPS`), `obtenerNroBolsin(bolsines)` y luego envía `obtenerDatosLocalizacion(nroBolsines)` al adaptador → en el adaptador, `solicitarDatosUbicacionBolsin(nroBolsines)` y, por cada número, la operación del servicio de su modelo y `adaptarDatosUbicacion()` (D-32). Ningún paso intermedio no modelado se interpone entre esos mensajes (D-26).
- **RF-014b.** CUANDO el adaptador recibe la colección, EL SISTEMA debe, para cada bolsín y en orden, obtener su número, invocar **mediante el servicio de su modelo** (`ServicioModeloXTR4500L.getBolsinLocation()`, `ServicioModeloNavTrackQX7A.retrieveTrackingData()` o `ServicioModeloGeoPulseMTR900.fetchCargoPositions()`, con los nombres de operación de la ERS — revisión 3, D-27) la operación del modelo con los parámetros de la tabla siguiente, autenticarse con la clave de API de ese modelo enviada en el encabezado `X-API-Key`, guardar la respuesta cruda y adaptarla a una fila de ubicación; al terminar, debe devolver todas las filas obtenidas (D-18).
- **RF-014c.** EL SISTEMA debe crear un adaptador nuevo en cada consulta de ubicaciones (incluido el reintento de A3), de modo que ninguna respuesta ni fila de una consulta quede visible en otra consulta ni para otro usuario (D-18).
- **RF-015.** EL SISTEMA debe adaptar la respuesta de cada modelo a una fila de ubicación con número de bolsín, latitud, longitud y fecha/hora de última actualización, y aceptar la fecha/hora con o sin segundos (`2026-03-07T12:30` y `2026-03-07T12:32:15`).
- **RF-016.** EL SISTEMA debe soportar los tres modelos de GPS Tracker del ERS —`XTR-4500L` (`getBolsinLocation()`), `NavTrack QX-7A` (`retrieveTrackingData()`) y `GeoPulse MTR-900` (`fetchCargoPositions()`)— con **un adaptador por modelo** que procese su formato de respuesta (JSON con una lista de ítems, texto plano con valores separados por comas y matriz de valores) y que produzca filas con la misma forma (D-18).
- **RF-016b.** EL SISTEMA debe usar el modelo de GPS indicado en la configuración para todas las consultas; SI la configuración no indica un modelo válido o falta la clave de API de ese modelo, ENTONCES EL SISTEMA no debe consultar el GPS y debe informar al EB que la ubicación no está disponible por un error de configuración, sin perder el listado de bolsines (D-22).
- **RF-017.** SI la respuesta de un bolsín no llega dentro del tiempo de espera configurado, o la API responde con error (clave rechazada, parámetros inválidos, bolsín inexistente o código de CM que no coincide), o informa una latitud fuera de [-90, 90], una longitud fuera de [-180, 180] o le falta alguno de los cuatro datos, ENTONCES EL SISTEMA debe omitir la fila de ese bolsín, seguir con el siguiente y tratarlo como sin ubicación (A3). El gestor identifica los bolsines sin ubicación comparando los números enviados con los de las filas devueltas.
- **RF-018.** MIENTRAS se esperan las respuestas del GPS Tracker, EL SISTEMA debe mostrar que la consulta está en curso y no debe bloquear la pantalla ni descartar las ubicaciones ya recibidas.

**Parámetros de invocación por modelo de GPS Tracker** (detalle verificable de RF-014b a RF-016; contrato de la API de la cátedra, D-19):

| Modelo | Operación del ERS | Parámetros (además de la clave en `X-API-Key`) | Formato de respuesta |
| --- | --- | --- | --- |
| `XTR-4500L` | `getBolsinLocation()` | número de bolsín (entero) + **código de CM origen** (el de la CM del usuario logueado, que el adaptador recibe una vez al crearse) | JSON: `{"items":[{"numeroBolsin":101,"latitud":-31.4201,"longitud":-64.1888,"fechaHoraUltimaActualizacion":"2026-03-07T12:30:00"}]}` |
| `NavTrack QX-7A` | `retrieveTrackingData()` | número de bolsín (entero) + **código de CM destino** (lo pide a cada bolsín) | Texto plano: `101,-31.4201,-64.1888,2026-03-07T12:30` (sin segundos) |
| `GeoPulse MTR-900` | `fetchCargoPositions()` | número de bolsín (entero), **sin código de CM** | Matriz: `[[101,-31.4201,-64.1888,"2026-03-07T12:30"]]` |

**Respuestas de error de la API de la cátedra** (todas llevan a "sin ubicación" para ese bolsín, RF-017): clave incorrecta o de otro modelo → 401; parámetros faltantes o inválidos → 400; bolsín inexistente → 404; código de CM que no coincide con el bolsín (origen en `XTR-4500L`, destino en `NavTrack QX-7A`) → 404.

### D. Mapa, recorrido y filtros (RF-019 a RF-027, con RF-022b)

- **RF-019.** CUANDO el SISTEMA obtiene al menos una ubicación, debe mostrar un mapa con un marcador por cada bolsín ubicado.
- **RF-020.** CUANDO el EB señala un marcador, EL SISTEMA debe mostrar los datos del bolsín: número de bolsín, precinto vigente, CM destino, fecha/hora de última actualización y coordenadas.
- **RF-021.** CUANDO se muestra el mapa, EL SISTEMA debe habilitar la selección de un bolsín y los filtros por número de precinto y por CM destino.
- **RF-022 — sin efecto (D-20).** Requería recorrer bolsines y cambios de estado con `IIterador` / `IAgregado`. El patrón Iterator se eliminó del proyecto; el número no se reutiliza.
- **RF-022b.** CUANDO el SISTEMA obtiene los bolsines en tránsito, debe recorrer directamente la colección ya cargada y, para cada bolsín, recorrer directamente sus cambios de estado hasta encontrar el actual, sin patrón Iterator (D-14, D-20); el recorrido de cada colección termina cuando se agotan sus elementos y el filtro por precinto y CM destino se evalúa durante ese recorrido.
- **RF-023.** CUANDO el EB completa el filtro por número de precinto, EL SISTEMA debe normalizar el valor ingresado (sin espacios ni ceros a la izquierda), validar que sea numérico y aplicar el filtro durante el recorrido de la colección, mostrando únicamente los bolsines cuyo precinto vigente coincida exactamente con ese valor, sin volver a consultar al GPS (D-10).
- **RF-024.** CUANDO el EB elige una CM destino en el filtro, EL SISTEMA debe aplicar el filtro durante el recorrido de la colección y mostrar únicamente los bolsines cuya CM destino sea esa.
- **RF-025.** CUANDO se aplican los dos filtros a la vez, EL SISTEMA debe combinarlos con Y lógico, de modo que se muestren solo los bolsines que satisfacen ambos.
- **RF-026.** CUANDO el EB limpia los filtros, EL SISTEMA debe volver a mostrar todos los bolsines cargados, sin repetir la consulta al GPS.
- **RF-027.** MIENTRAS hay un filtro aplicado, EL SISTEMA debe indicar en pantalla qué filtros están activos y cuántos bolsines se están mostrando sobre el total.

### E. Selección del bolsín y notificación al GCM destino (RF-028 a RF-034, con RF-031b)

- **RF-028.** CUANDO el EB selecciona un bolsín, EL SISTEMA debe registrar ese bolsín como seleccionado y mostrar su resumen: número de bolsín, precinto, CM destino, fecha/hora de última actualización y coordenadas.
- **RF-029.** CUANDO hay un bolsín seleccionado, EL SISTEMA debe preguntar si se desea enviar un correo al GCM de la CM destino informando la ubicación.
- **RF-030.** CUANDO el EB confirma el envío, EL SISTEMA debe obtener la CM destino del bolsín seleccionado y el correo electrónico del GCM asignado a esa CM.
- **RF-031.** CUANDO se identifica el GCM destino, EL SISTEMA debe delegar en el CU 31 la notificación, informándole número de bolsín, fecha y hora de la última actualización y coordenadas.
- **RF-031b.** CUANDO se delega la notificación, EL SISTEMA debe incluir además en el mensaje el detalle de la documentación del bolsín —tipo y número de cada documentación de sus remitos—, que es lo que el ERS pide detallar en la notificación de ubicación (D-12). Requisito agregado en esta revisión con sufijo.
- **RF-032.** CUANDO la notificación se completa, EL SISTEMA debe informar la ejecución exitosa al EB y cerrar el caso de uso.
- **RF-033.** SI la CM destino no tiene un GCM asignado, o el GCM no tiene correo electrónico, ENTONCES EL SISTEMA debe informar que no es posible notificar e indicar el motivo, manteniendo intacta la consulta.
- **RF-034.** SI el envío del correo falla, ENTONCES EL SISTEMA debe informar el error, mantener en pantalla los datos ya cargados y permitir reintentar, sin alterar el estado del bolsín.

### F. Flujos alternativos y cierres (RF-035 a RF-041)

- **RF-035 (A1).** SI la CM del usuario logueado no tiene bolsines en tránsito, ENTONCES EL SISTEMA debe informar que no hay bolsines en tránsito para esa comisión médica, no mostrar un mapa vacío ni marcadores, y ofrecer volver a consultar.
- **RF-036 (A2).** SI el filtro por precinto no arroja resultados, ENTONCES EL SISTEMA debe informar que no hay bolsines con ese precinto, mantener cargados los datos obtenidos y ofrecer limpiar el filtro.
- **RF-037 (A3 parcial).** SI el GPS Tracker no informa la ubicación de uno o más bolsines, ENTONCES EL SISTEMA debe informar cuáles bolsines quedaron sin ubicación, mantener en el mapa los que sí la tienen y ofrecer reintentar la obtención. El bolsín sin ubicación sigue figurando en el listado y se puede seleccionar para ver sus datos, pero la notificación al GCM queda deshabilitada mientras no tenga coordenadas (RF-028 exige coordenadas y RF-031 las informa).
- **RF-038 (A3 total).** SI el GPS Tracker no informa la ubicación de ningún bolsín, ENTONCES EL SISTEMA debe informar que no se pudo obtener ninguna ubicación, no mostrar el mapa con datos, mantener visible el listado de bolsines y ofrecer reintentar. Los bolsines del listado se pueden seleccionar, pero la notificación queda deshabilitada mientras no tengan coordenadas.
- **RF-039 (A3 reintento).** CUANDO el EB reintenta la obtención de ubicaciones de los bolsines que quedaron sin ubicación, EL SISTEMA debe volver a ejecutar `solicitarDatosLocalizacion()` sobre todos los bolsines en tránsito (`arrayBolsinesEnviados`) con un adaptador nuevo e incorporar las ubicaciones obtenidas de los bolsines indicados, sin duplicar marcadores (enmendado por D-33).
- **RF-040 (A4).** SI el EB cancela la consulta en cualquier paso **distinto del diálogo de confirmación del correo**, ENTONCES EL SISTEMA no debe enviar ningún correo ni modificar el estado de bolsines, remitos o documentación. (Cerrar el diálogo sin enviar es A5, RF-041.)
- **RF-040b (A4, revisión 3).** CUANDO el EB elige la opción "Cancelar consulta" en cualquier paso distinto del diálogo de confirmación del correo, EL SISTEMA debe ejecutar `finCU()` sobre el gestor de la consulta, terminar la ejecución de la sesión (RF-006b), no enviar ningún correo ni modificar estados, e informar que la consulta se canceló ofreciendo volver a consultar (D-30).
- **RF-041 (A5).** CUANDO el EB cierra el diálogo de confirmación sin enviar, EL SISTEMA debe cerrar la consulta sin notificar, mantener los bolsines cargados y permitir volver a seleccionar y consultar. Aplica **exclusivamente** a ese diálogo; cualquier otra cancelación es A4 (RF-040).

### G. Integridad de la consulta y datos para operar el CU (RF-042 a RF-046)

- **RF-042.** EL SISTEMA no debe modificar el estado de bolsines, remitos ni documentación durante la consulta; el único efecto externo admitido es el envío del correo de notificación.
- **RF-043.** EL SISTEMA no debe persistir las notificaciones enviadas: cada notificación debe dejar evidencia en el registro de la aplicación con destinatario, número de bolsín, coordenadas y fecha/hora en que se generó.
- **RF-044 (revisión 2).** EL SISTEMA debe disponer, sin intervención manual sobre los datos, de los datos mínimos para operar el CU según el detalle de semilla de esta sección, **alineados con la API de GPS de la cátedra** (D-21): las once comisiones médicas que conoce la API, con su código; los roles EB, ED y GCM; un EB por cada CM origen de la API; un GCM con correo por cada CM destino; un EB de una CM sin bolsines en tránsito; un ED; los estados del bolsín y del remito; los tipos de documento; los diez bolsines de la API (101 a 110) en estado `Enviado` con la misma CM origen y destino que la API; y los bolsines propios 111, 112 y 113 descritos en la tabla, cada uno con su precinto, remito, detalle de documentación y documentaciones.
- **RF-045.** EL SISTEMA debe cargar esos datos mínimos de forma idempotente: reiniciar la aplicación no debe duplicar comisiones, empleados, usuarios, bolsines, remitos, documentaciones ni cambios de estado.
- **RF-045b.** CUANDO se pasa de la semilla de la revisión 1 (CMC, CMJ1 a CMJ3 y bolsines 1001 a 1006) a la de la revisión 2, la base de desarrollo se recrea desde cero borrando la base local una única vez; esa migración queda documentada y la semilla de la revisión 2 no borra datos por su cuenta (D-21, constitución §5).
- **RF-045c (revisión 3).** CUANDO el número de precinto del bolsín pasa de texto a entero y el peso a `float` (D-28), la base de desarrollo se recrea desde cero borrando la base local una única vez; los precintos de la semilla (`600101` en adelante) se conservan con el mismo valor y la migración queda documentada (constitución §5).
- **RF-046 (revisión 2).** EL SISTEMA debe incluir datos que permitan demostrar los flujos alternativos sin editar datos a mano: A1 iniciando sesión con el EB de una CM sin bolsines en tránsito, A2 consultando un precinto inexistente, A3 parcial con los bolsines propios que la API no conoce (111 y 112) y A3 total con la API de la cátedra detenida (D-19, D-21).

#### Semilla de demostración (detalle verificable de RF-044 a RF-046)

Las credenciales de esta tabla son de demostración y **no son secretos reales**: viajan en los datos semilla del repositorio y la contraseña se almacena hasheada, nunca en texto plano (NRF-006). Regla de composición (decisión del usuario, se mantiene): **usuario = rol + código de CM en minúsculas separados por punto** y **contraseña = código de la CM en mayúsculas**. Ejemplo: `eb.cm-cba-01` / `CM-CBA-01`.

> **Revisión 2 (D-21).** Esta semilla reemplaza a la de la revisión 1 (CMC, CMJ1 a CMJ3 y bolsines 1001 a 1006), que la API de la cátedra no conoce. Los códigos de CM, los números de bolsín y los pares origen–destino de 101 a 110 son **los de la API**: si no coinciden, la API responde 404.

**Comisiones médicas y usuarios**

| CM (código) | Nombre | EB (origen) | GCM (destino) con correo | Qué demuestra |
| --- | --- | --- | --- | --- |
| `CM-CBA-01` | Comisión Médica Córdoba 1 | `eb.cm-cba-01` | `gcm.cm-cba-01` | **CM principal de la demo:** bolsines 101, 111, 112 y 113. Destino de 104 y 109. |
| `CM-ROS-02` | Comisión Médica Rosario 2 | `eb.cm-ros-02` | `gcm.cm-ros-02` | Origen de 102; destino de 101, 110 y 112. |
| `CM-MDZ-03` | Comisión Médica Mendoza 3 | `eb.cm-mdz-03` | `gcm.cm-mdz-03` | Origen de 103; destino de 102 y 111. |
| `CM-BA-01` | Comisión Médica Buenos Aires 1 | `eb.cm-ba-01` | `gcm.cm-ba-01` | Origen de 104; destino de 103 y 108. |
| `CM-TUC-01` | Comisión Médica Tucumán 1 | `eb.cm-tuc-01` | — | Origen de 105. |
| `CM-SLA-01` | Comisión Médica Salta 1 | `eb.cm-sla-01` | `gcm.cm-sla-01` | Origen de 106; destino de 105. |
| `CM-JUJ-01` | Comisión Médica Jujuy 1 | `eb.cm-juj-01` | `gcm.cm-juj-01` | **A1:** su EB no tiene bolsines en tránsito (la CM solo es destino, de 106). |
| `CM-NQN-01` | Comisión Médica Neuquén 1 | `eb.cm-nqn-01` | — | Origen de 107. |
| `CM-MDQ-01` | Comisión Médica Mar del Plata 1 | `eb.cm-mdq-01` | `gcm.cm-mdq-01` | Origen de 108; destino de 107. |
| `CM-LPL-01` | Comisión Médica La Plata 1 | `eb.cm-lpl-01` | — | Origen de 109. |
| `CM-CBA-02` | Comisión Médica Córdoba 2 | `eb.cm-cba-02` | — | Origen de 110. |

Además: `ed.cm-cba-01` / `CM-CBA-01` con rol ED en `CM-CBA-01` (CL-001: sesión válida sin permiso para el CU). El correo de cada GCM es `<usuario>@<código de CM en minúsculas>.gob.ar` (por ejemplo, `gcm.cm-ros-02@cm-ros-02.gob.ar`). Las CM que solo son origen no necesitan GCM.

**Bolsines** (precinto = `600` + número; remito = `R-7` + número; documentación `EXP-2026-0` + número de tipo Expediente)

| Número | Estado | CM origen | CM destino | En la API de la cátedra | Documentación extra | Qué demuestra |
| --- | --- | --- | --- | --- | --- | --- |
| 101 | Enviado | `CM-CBA-01` | `CM-ROS-02` | Sí | OFI-2026-0101 (Oficio) | Flujo principal con `eb.cm-cba-01`: mapa, selección y correo con detalle de documentación. |
| 102 a 110 | Enviado | Los de la API | Los de la API | Sí | — | Los tres formatos con cada EB de origen y la exclusión por CM origen (no aparecen para `eb.cm-cba-01`). |
| 111 | Enviado | `CM-CBA-01` | `CM-MDZ-03` | **No** | — | **A3 parcial:** la API responde 404 y queda sin ubicación. Filtro por CM destino. |
| 112 | Enviado | `CM-CBA-01` | `CM-ROS-02` | **No** | OFI-2026-0112 (Oficio) | A3 parcial (segundo bolsín) y **filtros combinados**: precinto `600101` + destino `CM-ROS-02` deja solo 101. |
| 113 | Cerrado | `CM-CBA-01` | `CM-ROS-02` | No corresponde | — | Exclusión por estado: no está en tránsito. |

### H. Presentación (RF-047 a RF-050)

- **RF-047.** EL SISTEMA debe presentar en español todos los textos, etiquetas, mensajes de error y mensajes de confirmación de la pantalla, incluida la pantalla de inicio de sesión.
- **RF-048.** CUANDO el SISTEMA informa una fecha u hora (última actualización del GPS, fecha de la notificación), debe mostrarla en la zona `America/Argentina/Buenos_Aires` con formato `dd/MM/yyyy HH:mm`; todas las marcas de tiempo las genera el servidor con su reloj, y el frontend solo formatea lo recibido sin calcular "hoy".
- **RF-049.** SI el mapa no puede cargar sus imágenes de fondo, ENTONCES EL SISTEMA debe mantener operativos el listado, los filtros y la selección de bolsines.
- **RF-050.** EL SISTEMA debe mostrar un estado explícito de carga, de error y de vacío en cada paso de la consulta, sin dejar la pantalla en blanco ni rellenar con datos de ejemplo.

### I. Estado inicial y resolución del estado del bolsín (RF-010b a RF-010d)

> Requisitos agregados en esta revisión con sufijo (D-16, D-17). No agregan transiciones: las máquinas de estados siguen sin RF por D-11; solo fijan de dónde sale el estado y cómo se resuelve el estado actual.

- **RF-010b.** CUANDO se crea un bolsín, EL SISTEMA debe crear su primer `CambioEstadoBolsin` con el estado `Creado` del ámbito `BOLSON`, obtenido del repositorio de estados por nombre y ámbito, y asignarlo a ese cambio; SI el estado no existe en la base, ENTONCES EL SISTEMA debe rechazar la creación con un error de negocio (D-16).
- **RF-010c.** CUANDO se crea un remito, EL SISTEMA debe asignarle el estado `Creado` del ámbito `REMITO`, obtenido del repositorio de estados por nombre y ámbito; SI el estado no existe en la base, ENTONCES EL SISTEMA debe rechazar la creación con un error de negocio (D-16).
- **RF-010d.** EL SISTEMA debe resolver el estado de un bolsín por la cadena de sus cambios de estado —`buscarCambioEstadoActual()` ubica el cambio actual, `sosActual()` responde si es el actual por `fechaHoraFin` nula, `sosEnviado()` pregunta a su estado y `esEnviado()` responde— y exponer esa resolución en `Bolsin.esEnviado()`, sin que el bolsín ni el gestor guarden o comparen el nombre del estado (D-17).

## Requisitos no funcionales

| Nro. | Requisito | Criterio medible |
| --- | --- | --- |
| NRF-001 | Rendimiento de la consulta | Con 100 bolsines en tránsito, la consulta completa (selección, ubicaciones y mapa dibujado) debe resolverse con mediana menor a 2 segundos en el entorno local. Se verifica con un test de rendimiento del backend que **genera los 100 bolsines en el propio test**: la semilla de desarrollo no se agranda para medir. El GPS se reemplaza en ese test por un adaptador simulado: no depende de la API de la cátedra. |
| NRF-002 | Tolerancia a fallos de integración | Detener la API de GPS de la cátedra, que responda con error a un bolsín o forzar un error de correo no pierde los datos ya cargados ni inutiliza la pantalla; un error de un bolsín no interrumpe la consulta de los demás. Se verifica con A3 y con el reintento. |
| NRF-003 | Diseño responsive | La pantalla es usable desde 375 px de ancho, sin desplazamiento horizontal; el mapa conserva una altura útil y los filtros se apilan en móvil. |
| NRF-004 | Compatibilidad | Funciona en las versiones actuales de Chrome, Edge y Firefox, con la consola del navegador sin errores. |
| NRF-005 | Trazabilidad del estado mostrado | El estado de cada bolsín se deriva del último cambio de estado registrado, con empleado responsable y fecha/hora generada por el reloj del servidor; no se deduce ni se recalcula en la interfaz. |
| NRF-006 | Seguridad y privacidad | La consulta solo devuelve bolsines de la CM del usuario logueado; las contraseñas se almacenan hasheadas —incluidas las credenciales de semilla, que no son secretos reales— y nunca se devuelven en una respuesta ni se escriben en el registro de la aplicación; las claves de API del GPS (una por modelo) y las credenciales de correo van por configuración, nunca escritas en el código ni en el registro de la aplicación; los errores inesperados no exponen detalles internos. |
| NRF-007 | Mantenibilidad | Tests de dominio sin levantar el framework, tests de la capa HTTP del CU y build del frontend sin errores ni advertencias nuevas. |
| NRF-008 | Persistencia y durabilidad de datos | Los datos sobreviven al reinicio de la aplicación; la recarga de datos semilla no duplica registros. |
| NRF-009 | Usabilidad del error | Todo error se informa con un mensaje en español que dice qué pasó y qué puede hacer el EB. |
| NRF-010 | Evidencia de la notificación | Cada notificación enviada deja en el registro de la aplicación el destinatario, el bolsín, las coordenadas y la fecha/hora en que se generó; no se crea ningún registro en la base de datos (D-8). |

## Casos límite

| Código | Situación | Comportamiento esperado |
| --- | --- | --- |
| CL-001 | Un empleado con rol Encargado de Documentación inicia sesión y quiere abrir la pantalla. | La sesión se inicia, pero se deniega el acceso al CU (RF-008); no se consulta el GPS. |
| CL-002 | Credenciales con usuario inexistente o contraseña incorrecta. | Se rechaza el inicio de sesión con mensaje genérico y no se crea sesión (RF-002). |
| CL-003 | Un bolsín tiene más de un cambio de estado sin fecha de fin (dato inconsistente). | Se toma el más reciente por fecha/hora de inicio, se informa el dato en el registro de la aplicación y la consulta no falla. |
| CL-004 | El bolsín deja de estar `Enviado` entre la carga y la confirmación del correo. | No se notifica; se informa que el bolsín ya no está en tránsito y se actualiza el listado. |
| CL-005 | El EB hace doble clic en confirmar el envío. | Se envía un solo correo por confirmación: el control se deshabilita mientras la notificación está en curso. |
| CL-006 | El EB escribe caracteres no numéricos en el filtro de precinto. | Se informa el formato inválido y no se aplica el filtro; los bolsines cargados no se pierden. |
| CL-007 | El GPS devuelve coordenadas nulas, vacías o fuera de rango (por ejemplo, latitud 200). | Ese bolsín se trata como sin ubicación (A3), sin afectar al resto. |
| CL-008 | El GPS no responde dentro del tiempo de espera configurado. | Se trata como sin ubicación de ese bolsín (A3); el bolsín sigue en el listado, se puede seleccionar y la notificación queda deshabilitada mientras no tenga coordenadas. Se habilita el reintento. |
| CL-009 | Un bolsín `Enviado` no tiene precinto registrado (dato inconsistente). | Se muestra sin precinto, se excluye del filtro por precinto y se informa la inconsistencia. |
| CL-010 | La CM destino no tiene GCM, o el GCM no tiene correo. | No se envía nada y se informa el motivo (RF-033). |
| CL-011 | El servidor de mapas no entrega las imágenes de fondo. | Se mantienen listado, filtros y selección (RF-049). |
| CL-012 | La sesión se cerró en otra pestaña o el identificador dejó de ser válido durante la consulta. | Se informa y se pide iniciar sesión; no se muestran datos parciales (RF-004). |
| CL-013 | El EB recarga la página en mitad de la consulta. | La consulta se reinicia desde cero; el identificador de sesión se pierde porque solo vivía en memoria y se debe iniciar sesión de nuevo. |
| CL-014 | Dos bolsines están exactamente en las mismas coordenadas. | Se ven los dos marcadores (desplazamiento mínimo o agrupación visual) y ambos se pueden seleccionar. |
| CL-015 | El EB confirma sin haber seleccionado bolsín. | La acción de confirmar está deshabilitada mientras no haya selección. |
| CL-016 | La API de la cátedra rechaza la clave de API (401), por ejemplo porque se configuró la clave de otro modelo. | Todos los bolsines quedan sin ubicación (A3 total); el detalle del error queda en el registro de la aplicación sin la clave, y la pantalla no muestra detalles internos. |
| CL-017 | El código de CM enviado no coincide con el del bolsín en la API (404 en `XTR-4500L` o `NavTrack QX-7A`). | Ese bolsín queda sin ubicación (A3) y el resto continúa. |
| CL-018 | La fecha/hora llega con o sin segundos en cualquiera de los tres modelos (verificado en T12: `XTR-4500L` la envía con segundos y `NavTrack QX-7A` y `GeoPulse MTR-900` sin segundos para el bolsín 101). | Se acepta en ambos casos y se muestra con el formato de RF-048. |
| CL-019 | La API devuelve una respuesta con formato inesperado (JSON sin `items`, texto con menos de cuatro valores, matriz vacía o número de bolsín distinto del pedido). | Ese bolsín queda sin ubicación (A3); no se lanza el error hacia el gestor. |
| CL-020 | El modelo de GPS configurado no es uno de los tres valores admitidos o falta su clave. | No se consulta el GPS; se informa el error de configuración (RF-016b) y el listado sigue visible. |
| CL-021 | La API de la cátedra está detenida o no acepta conexiones. | Cada bolsín agota la espera o falla al conectar y queda sin ubicación: A3 total con reintento. |

## Criterios de finalización

Se considera terminado cuando, sobre datos semilla y con `mvn test` y `npm run build` en verde:

1. Con las credenciales de semilla se inicia la sesión; con credenciales inválidas se rechaza; al cerrar sesión el identificador deja de operar y la fecha/hora de fin queda registrada.
2. El EB ingresa, ve su CM (nombre y código) y el mapa con un marcador por cada bolsín `Enviado` **con ubicación obtenida** de su CM (con `eb.cm-cba-01` y la API de la cátedra levantada, el bolsín 101 en el mapa y 111 y 112 en el listado sin ubicación); los bolsines de otra CM (102 a 110) y los que no están en tránsito (113) no aparecen.
3. Los filtros por precinto y por CM destino —aplicados durante el recorrido de la colección en el backend, sin patrón Iterator— reducen los marcadores y el listado, se combinan y se pueden limpiar.
4. La selección de un bolsín muestra su resumen y habilita la confirmación del correo; la confirmación produce el correo al GCM destino con número de bolsín, última actualización, coordenadas y detalle de la documentación del bolsín, y la evidencia queda en el registro de la aplicación.
5. Se demuestran A1 con `eb.cm-juj-01`, A2 con un precinto inexistente, A3 parcial con 111 y 112 (sin datos en la API) y A3 total con la API de la cátedra detenida, y el reintento recupera las ubicaciones al volver a levantarla, sin perder los datos ya cargados.
6. A4 y A5 se comportan como se especifica: ni correo ni cambios de estado (A5 al cerrar el diálogo de confirmación sin enviar).
7. Después de operar el CU, el estado de todos los bolsines, remitos y documentación es el mismo que antes, el historial de cambios no tiene registros nuevos y no hay notificaciones guardadas en la base.
8. Los datos sobreviven al reinicio y una segunda carga del sistema no duplica registros.
9. La pantalla se verifica en móvil (375 px) y la consola del navegador no muestra errores.
10. **Base de la 1ra entrega (D-23):** las clases de la vista estática esencial conservan sus nombres en el código (o su desviación está registrada en la sección de convención de nombres) y cada una tiene su artefacto y su nota de trazabilidad en los Anexos A.1 y A.4; sus firmas sin tipos no se exigen literalmente, porque la consistencia literal se verifica contra la 2da entrega (criterio 15). `InterfazGPS` no existe como clase: se materializa como `IAdaptadorGPS` (D-18), y no queda en el proyecto ninguna clase del patrón Iterator (D-20).
11. El bolsín resuelve su estado por la cadena de cambios de estado (`buscarCambioEstadoActual() → sosActual() → sosEnviado() → esEnviado()`) y su creación persiste el estado `Creado` resuelto desde el repositorio de estados; un estado inexistente produce error de negocio (D-16, D-17).
12. El test de rendimiento pasa: con 100 bolsines en tránsito generados por el propio test, la consulta completa se resuelve con mediana menor a 2 s (NRF-001); la semilla de desarrollo no se agranda.
13. **Adapter:** el gestor crea el adaptador del modelo configurado, le envía la colección en una sola llamada y no conoce ningún adaptador concreto fuera del punto de creación; cambiar la configuración a cada uno de los tres modelos devuelve filas con la misma forma; cada adaptador tiene tests de formato correcto, dato inválido, tiempo de espera y 404, y el gestor tiene un test con un adaptador simulado (D-18, D-22).
14. No existen en el proyecto el simulador de GPS propio, su interruptor de fallos, la frontera única de GPS de la v1 ni la regla que elegía el modelo por número de bolsín (D-19, D-20, D-22).
15. **Consistencia perfecta (revisión 3):** cada clase, atributo, operación y firma de la estática de la 2da entrega coincide con el código según la tabla A.5.2 y las equivalencias de la convención de nombres; cada mensaje de la dinámica de la 2da entrega ocurre en el código en el mismo orden, con el mismo emisor, receptor y firma (RF-014d); una nueva corrida de la auditoría (`docs/Auditoria-UML-CU36.docx`) no informa diferencias en lo modelado.
16. La ejecución del CU se conserva por sesión entre los pasos (RF-006b): filtrar, seleccionar, reintentar y confirmar no vuelven a cargar los bolsines, y dos sesiones simultáneas no comparten datos.

## Dudas abiertas

Pendientes de confirmar con el tutor; **no bloquean** este cambio (se trabaja con la resolución indicada):

- [RESUELTO 2026-11-18] Adapter es el patrón acordado (D-18), confirmado por el grupo.
- [CONFIRMAR CON TUTOR] Que `solicitarDatosUbicacionBolsin()` y `adaptarDatosUbicacion()` formen parte de la interfaz y que `adaptarDatosUbicacion()` no reciba parámetros (estado en atributos del adaptador). Resolución adoptada: sí, tal como el diseño del grupo.
- [RESUELTO 2026-11-18] El flujo descripto del CU usa el modelo **XTR-4500L**, que es el valor por defecto de la configuración; NavTrack QX-7A y GeoPulse MTR-900 quedan implementados aunque no se usen en el flujo (D-22).
- [CONFIRMAR CON TUTOR] Si el correo del CU 31 puede quedar simulado en el registro de la aplicación y si el mapa puede ser Leaflet en lugar de Google Maps. Resolución adoptada: sí (D-3, D-4).

- [RESUELTO 2026-11-18] (revisión 3) La pantalla crea el gestor mientras el caso de uso está vivo y su vida termina en `finCU()` (D-25), confirmado por el grupo.
- [RESUELTO EN DIAGRAMA] (revisión 3) La estática ya tiene `AdaptadorNavTrackQX7A` con `new(apiKey: String)` (D-27) y `mapaObject: Object` (D-28). Resuelto sin cambio de diagrama: `tomarOpcionConsultarUbicacionBolsines()` conserva `: void` en la dinámica (el grupo lo considera parte del análisis) y en el código devuelve los datos (D-24); las relaciones del gestor hacia `IAdaptadorGPS` y `Bolsin` son dependencias, según la convención de la cátedra; y no se dibujan dependencias de los adaptadores hacia `Bolsin`, porque el bolsín solo les llega por parámetro durante el recorrido (relación transitoria, criterio de la cátedra).

## Anexo A — Trazabilidad diagramas → implementación

> Anexo de control para la corrección del TP. No agrega requisitos: fija los nombres que deben respetarse. La organización por capas y los contratos de la API se detallan en `plan.md`.

Los nombres de clases, atributos y operaciones se conservan **literalmente** como figuran en los diagramas; los paquetes son los del proyecto (`modelo`, `repositorio`, `gestor`, `api`, `patrones`, `servicio`, `config`; en el frontend `api`, `componentes`, `paginas`, `tema`). Modelo de referencia: **vista estática esencial y vista dinámica esencial** (D-14), con el **Adapter del GPS** de la revisión 2 (Anexos A.2 y A.5.1, D-18). El patrón Iterator se eliminó (D-20).

### A.1 Vista estática esencial (14 clases)

| # | Clase del diagrama | Estereotipo | Artefacto previsto | Nombre conservado | Notas |
| --- | --- | --- | --- | --- | --- |
| 1 | `InterfazConsultarSeguimientoBolsines` | Boundary | Página de la pantalla en `frontend/src/paginas` + controlador REST en `api` como puerta de entrada | Sí, en la página y en los manejadores de eventos | Los atributos `lblCMUsuarioLogueado`, `componenteMapa`, `btnConfirmar`, `datosBolsinesEnviados`, `lblMensajeExitoso` se materializan como estado o referencias del componente con el mismo nombre. Las 10 operaciones se implementan como manejadores de la pantalla (RF-006 a RF-032). |
| 2 | `GestorConsultarSeguimientoBolsines` | Control | `gestor/GestorConsultarSeguimientoBolsines` | Sí, clase y las 11 operaciones | Sus **13 atributos** son campos privados del gestor: `usuarioLogueado`, `nombreCMUsuarioLogueado`, `codigoCM`, `encontradoEmpleado`, `arrayBolsinesCMOrigen`, `arrayBolsinesEnviados`, `cambioEstadoActualBolsin`, `apiKey`, `datosLocalizacionJSON`, `mapaObject`, `bolsinSeleccionado`, `destinoCMBolsinSeleccionado`, `emailGCM`. Orquesta el caso de uso y es el único punto transaccional. `finCU()` cierra la consulta (RF-032, RF-041). **Revisión 2:** es el *Client* del Adapter: `solicitarDatosLocalizacion()` crea el adaptador del modelo configurado con `new` y le envía la colección en una sola llamada (RF-014); `apiKey` guarda la clave del modelo configurado y `datosLocalizacionJSON` guarda las filas devueltas (`String[][]`). |
| 3 | `InterfazCUNotificarUbicacionBolsin` | Boundary | `servicio/InterfazCUNotificarUbicacionBolsin` (interfaz) + una única implementación de correo de la v1 (sin la separación servicio/notificador) | Sí, con `enviarCorreo()` | Materializa la delegación en el CU 31 (RF-031). Las clases `ServicioNotificadorUbicacionBolsinMail` y `NotificadorUbicacionBolsinMail` quedan fuera de alcance (Anexo A.3). Ver D-2 y D-3. |
| 4 | `InterfazGPS` | Boundary | **Revisión 2:** se materializa como `IAdaptadorGPS` (*Target* del Adapter) con sus tres adaptadores (Anexo A.2) | `obtenerDatosLocalizacion()` sí; la clase pasa a llamarse `IAdaptadorGPS` según el diseño del grupo | Los tres formatos se adaptan a filas de ubicación de cuatro datos (RF-014 a RF-016). Reemplaza la frontera única de la v1 (D-15 → D-18). |
| 5 | `InterfazGoogleMaps` | Boundary | `servicio/InterfazGoogleMaps` con `obtenerMapa()` + componente de mapa en `frontend/src/componentes` | Sí | `obtenerMapa()` devuelve los parámetros de visualización (centro, zoom, marcadores), no un objeto de Google. El proveedor real es libre y sin clave (RF-019). Ver D-4. |
| 6 | `Bolsin` | Entity | `modelo/Bolsin` | Sí, atributos y las 11 operaciones | `new()` es el constructor: recibe el `EstadoRepository` y crea el primer `CambioEstadoBolsin` con el estado `Creado` (RF-010b, D-16). `cerrar()`, `reabrir()`, `enviar()`, `recibir()`, `darDeBaja()` y `modificarBolsin()` implementan la máquina de estados del Bolsín; `obtenerBolsinXCMOrigen()`, `obtenerBolsinesEnviado()`, `buscarCambioEstadoActual()` y `obtenerCMDestino()` son de consulta (RF-010, RF-011, RF-012). `esEnviado()` (agregada, ver convención y A.4) resuelve el estado por la cadena de cambios (RF-010d, D-17). El CU 36 no invoca las de comando (RF-042). |
| 7 | `Remito` | Entity | `modelo/Remito` | Sí, atributos y las 7 operaciones | `new()` es el constructor; el resto implementa la máquina de estados del Remito (no las invoca el CU 36). |
| 8 | `CambioEstadoBolsin` | Entity | `modelo/CambioEstadoBolsin` | Sí, con `fechaHoraFin`/`fechaHoraInicio` (desviación de tipeo documentada) | `sosActual()` y `sosEnviado()` son el corazón de RF-010, RF-010d y NRF-005; la v1 los recorre directamente (RF-022b). |
| 9 | `Estado` | Entity | `modelo/Estado` | Sí | `esEnviado()` evita comparar cadenas en el gestor (RF-010, RF-010d). |
| 10 | `ComisionMedica` | Entity | `modelo/ComisionMedica` | Sí | `getNombre()`, `esTuNombre()`, `getCodigo()` alimentan RF-009 y RF-024. |
| 11 | `Empleado` | Entity | `modelo/Empleado` | Sí | `getEmail()`, `sosGCM()`, `obtenerNombreCM()`, `esTuUsuario()`, `esTuCM()` cubren RF-001, RF-007, RF-008 y RF-030. |
| 12 | `Rol` | Entity | `modelo/Rol` | Sí | `esGCM()` participa de la búsqueda del destinatario (RF-030). |
| 13 | `Usuario` | Entity | `modelo/Usuario` | Sí | Se corrige el estereotipo `<<Emtity>>` a `<<Entity>>`. `getPassword()` se usa solo para verificar credenciales (RF-001) y nunca se devuelve (NRF-006). |
| 14 | `Sesion` | Entity | `modelo/Sesion` | Sí, con `getUsuarioLogueado()` | Resuelve el usuario de RF-004 y RF-007. La creación y el cierre son la desviación documentada de D-7 (RF-001, RF-005). |

**Relaciones**: se implementan con los roles y multiplicidades del diagrama — `Remito → Estado` (`estado`, 1), `Empleado → Rol` (`rol`, 1), `Empleado → Usuario` (`usuario`), `Sesion → Usuario` (`usuario`, 1), `Empleado → ComisionMedica` (`asignadoA`, 1), `CambioEstadoBolsin → Estado` (`estado`, 1), `CambioEstadoBolsin → Empleado` (`responsableCE`, 1), `Bolsin → ComisionMedica` (`origen` y `destino`, 1), `Bolsin → Remito` (agregación, `1..*`), `Bolsin → CambioEstadoBolsin` (`cambioEstado`, 1..*), con la navegabilidad `Remito → Bolsin` a lo sumo uno. La relación **`Empleado → Usuario`** (rol `usuario`) es el sustento del login (RF-001 a RF-004) y del mensaje `esTuUsuario()` de la secuencia; `Sesion → Usuario` resuelve el usuario logueado (RF-007). Las dependencias del gestor con las interfaces (`InterfazConsultarSeguimientoBolsines`, `InterfazCUNotificarUbicacionBolsin`, `IAdaptadorGPS`, `InterfazGoogleMaps`), con `Sesion`, `Empleado` y `Bolsin` se respetan como dependencias de uso, no como composición.

**Máquinas de estados (D-11)**: `Bolsin.cerrar()`, `reabrir()`, `enviar()`, `recibir()`, `darDeBaja()`, `modificarBolsin()` y `Remito.agregarABolsin()`, `quitarDeBolsin()`, `enviarBolsin()`, `recibirYAceptar()`, `recibirYAceptarParcialmente()`, `cancelar()` se implementan y se validan **en el modelo**, con tests de dominio que rechazan las transiciones inválidas. Quedan **fuera de los RF y de los criterios de aceptación de esta spec** por decisión del usuario, y el CU 36 no las invoca: solo lee el estado actual (RF-010, RF-042).

### A.2 Vista con Adapter del GPS Tracker (revisión 2)

> **Revisión 2 (D-18).** Origen: diseño del grupo (`docs/historial/2026-11-17-cambios-adapter-gps.md` §2). Roles del patrón: `GestorConsultarSeguimientoBolsines` = *Client*, `IAdaptadorGPS` = *Target*, los tres adaptadores = *Adapter* y las operaciones de la API de GPS de la cátedra = *Adaptee*.

| # | Clase del diseño | Estereotipo / rol | Artefacto previsto | Nombre conservado | Notas |
| --- | --- | --- | --- | --- | --- |
| 15 | `IAdaptadorGPS` | Interface / *Target* | Interfaz en `servicio` (o paquete a definir en `plan.md`) | Sí, con sus tres operaciones | El gestor solo depende de esta interfaz, salvo en el punto donde crea el adaptador concreto (RF-014). |
| 16 | `AdaptadorXTR4500L` | *Adapter* | Implementación de `IAdaptadorGPS` | Sí | Se crea con la clave de API y el **código de la CM origen del usuario logueado** (`codigoCMOrigen`, revisión 3), que usa en todas las invocaciones de la consulta. |
| 17 | `AdaptadorNavTrackQX7A` | *Adapter* | Implementación de `IAdaptadorGPS` | Sí | Se crea solo con la clave; el código de CM destino se lo pide a cada `Bolsin`, porque cambia por bolsín. |
| 18 | `AdaptadorGeoPulseMTR900` | *Adapter* | Implementación de `IAdaptadorGPS` | Sí | Se crea solo con la clave; su respuesta cruda es una matriz (`String[][]`). |

Los adaptadores son **de uso único por consulta** (RF-014c): se crean con `new` en cada consulta y no son componentes compartidos con estado. NavTrack pide el código de CM destino con `Bolsin.obtenerCodigoCMDestino()`, que figura en la estática de la 2da entrega. **Revisión 3:** cada adaptador crea y conserva su `ServicioModelo*` (agregación del diagrama) y guarda en `nroBolsines` los números recorridos; la tabla vigente es la A.5.2.

### A.3 Clases eliminadas o fuera de alcance

| Clase | Situación | Motivo |
| --- | --- | --- |
| `IIterador`, `IAgregado`, `IteradorBolsines`, `IteradorCambiosEstado` | **Eliminadas** (D-20) | El diseño del grupo usa Adapter; el código sin uso se elimina para no confundir en la defensa. |
| `ServicioNotificadorUbicacionBolsinMail`, `NotificadorUbicacionBolsinMail` | Fuera de alcance | La notificación se resuelve con una única implementación de `InterfazCUNotificarUbicacionBolsin` (Anexo A.1 #3, D-3). |
| Frontera única de GPS de la v1 y simulador de GPS propio | **Eliminados** (D-19) | La API de la cátedra y los adaptadores los reemplazan. |

### A.4 Artefactos añadidos que no están en los diagramas

| Artefacto | Motivo | Tratamiento |
| --- | --- | --- |
| Repositorios de persistencia (`Bolsin`, `Remito`, `Estado`, `CambioEstadoBolsin`, `ComisionMedica`, `Empleado`, `Rol`, `Usuario`, `Sesion` y, por D-12, `Documentacion`, `DetalleRemito`, `TipoDocumento`) | No existe capa de persistencia en los diagramas, pero la entrega exige persistencia real. | Se agregan en `repositorio` como acceso a datos; no contienen reglas de negocio. Se listan en `plan.md`. |
| `EstadoRepository` en los constructores de `Bolsin` y `Remito` | D-16: el estado inicial `Creado` se resuelve desde la base al crear la entidad, no con una cadena escrita en el código. | Consecuencia aceptada y explícita: el paquete `modelo` **depende de `repositorio`** y los tests de dominio necesitan un doble de `EstadoRepository`. Si el estado `Creado` del ámbito no existe, la creación falla con error de negocio (RF-010b, RF-010c). |
| `Bolsin.esEnviado()` | No figura en el diagrama, que solo declara `buscarCambioEstadoActual()`; el gestor necesita preguntar si el bolsín está en tránsito sin comparar nombres de estado. | Se agrega a `modelo/Bolsin` y resuelve la cadena `buscarCambioEstadoActual() → sosActual() → sosEnviado() → esEnviado()` (RF-010d, D-17). Registrada también en la convención de nombres. |
| ~~`Bolsin.obtenerCodigoCMOrigen()`~~ y `Bolsin.obtenerCodigoCMDestino()` (revisión 2) | NavTrack necesita el código de CM destino de cada bolsín. | **Revisión 3:** `obtenerCodigoCMDestino()` ya figura en la estática de la 2da entrega; `obtenerCodigoCMOrigen()` se eliminó por no usarse (D-29). |
| `ClienteApiGps` y `ClienteApiGps.actual()` (revisión 3) | Los `ServicioModelo*` hacen la llamada HTTP a la API de la cátedra; la infraestructura no está modelada. | Bean en `servicio` con la URL base, el tiempo de espera y la clave en `X-API-Key`; los servicios lo obtienen con `actual()` para crearse con `new` sin parámetros (D-27, P-22). |
| `ValidadorUbicacion` (revisión 2) | Validación de rangos, fecha y número compartida por los tres adaptadores. | Utilidad sin estado en `patrones`, usada dentro de `adaptarDatosUbicacion()` y del recorrido (RF-015, RF-017). |
| `SesionDelPedido` y `EjecucionesConsultarSeguimiento` (revisión 3) | La sesión y la ejecución del CU entre pedidos no están modeladas. | `SesionDelPedido` lee la sesión del pedido para que las operaciones del gestor no la reciban por parámetro (P-21); `EjecucionesConsultarSeguimiento` conserva un gestor por sesión (D-25, P-20). |
| Configuración del GPS (revisión 2) | La API de la cátedra exige una clave por modelo y el modelo se elige por configuración. | URL base, modelo configurado, una clave de API por modelo y tiempo de espera, todo por configuración (D-19, D-22). |
| DTOs de la API | Las entidades no se serializan. | Clases de transferencia en `api`; no alteran los nombres del dominio. |
| Datos semilla | Requisito de la entrega (RF-044 a RF-046). | Se cargan desde la configuración de arranque, de forma idempotente, incluidas las credenciales de demostración. |
| Pantalla y operaciones de inicio y cierre de sesión | Los diagramas del RCU36 no tienen clase de frontera de login: asumen la sesión abierta. | Se implementan en `frontend/src/paginas` + `api` + `gestor` como consecuencia de D-7 (RF-001 a RF-005); la desviación queda anotada acá y no altera ninguna clase del diagrama. |
| `Documentacion`, `DetalleRemito` y `TipoDocumento` | El diagrama del RCU36 no las incluye porque el CU 36 no las opera, pero el ERS exige detallar la documentación del bolsín en la notificación y el modelo de dominio las define. | Entidades mínimas en `modelo` (D-12), solo para el modelo y la semilla: `Documentacion → TipoDocumento`, `Documentacion → ComisionMedica` (origen) y `DetalleRemito → Remito` y `→ Documentacion`. Sin CU de registro, sin pantalla y sin RF propios; alimentan RF-031b y RF-044. |

### A.5 Tabla literal de clases, atributos y operaciones

Transcripción literal de la vista estática (páginas 2 y 3). Es la referencia de nombres y conteos para la corrección: **nada se renombra ni se agrega**. Las diferencias conocidas son solo las registradas en la convención de nombres (`<<Emtity>>`, `fecharHora*`, `1...*`, `new()`).

| # | Clase | Estereotipo | Atributos (cantidad) | Operaciones (cantidad) |
| --- | --- | --- | --- | --- |
| 1 | `InterfazConsultarSeguimientoBolsines` | Boundary | `lblCMUsuarioLogueado`, `componenteMapa`, `btnConfirmar`, `datosBolsinesEnviados`, `lblMensajeExitoso` (5) | `opcionConsultarUbicacionBolsines()`, `habilitarPantalla()`, `crearPantallaUbicacionBolsines()`, `mostrarCMUsuarioLogueado()`, `mostrarBolsinesEnMapa()`, `habilitarSeleccionBolsinYFiltros()`, `tomarSeleccionBolsin()`, `confirmarInformeGCM()`, `tomarConfirmacion()`, `informarEjecucionExitosa()` (10) |
| 2 | `GestorConsultarSeguimientoBolsines` | Control | `usuarioLogueado`, `nombreCMUsuarioLogueado`, `codigoCM`, `encontradoEmpleado`, `arrayBolsinesCMOrigen`, `arrayBolsinesEnviados`, `cambioEstadoActualBolsin`, `apiKey`, `datosLocalizacionJSON`, `mapaObject`, `bolsinSeleccionado`, `destinoCMBolsinSeleccionado`, `emailGCM` (13) | `tomarOpcionConsultarUbicacionBolsines()`, `comprobarEBLogueadoYBuscarSuCM()`, `obtenerBolsinesCMUsuarioLogueado()`, `obtenerBolsinesEnviados()`, `solicitarDatosLocalizacion()`, `obtenerMapa()`, `tomarSeleccionBolsinYFiltros()`, `tomarConfirmacion()`, `notificarGCMDestino()`, `informarEjecucionExitosa()`, `finCU()` (11) |
| 3 | `InterfazCUNotificarUbicacionBolsin` | Boundary | — (0 en el diagrama) | `enviarCorreo()` (1) |
| 4 | `InterfazGPS` → `IAdaptadorGPS` (revisión 2) | Boundary | — (0) | `obtenerDatosLocalizacion()` (1); el detalle del Adapter está en A.5.1 |
| 5 | `InterfazGoogleMaps` | Boundary | — (0) | `obtenerMapa()` (1) |
| 6 | `Bolsin` | Entity | `fecha`, `numeroBolsin`, `numeroPrecinto`, `peso` (4) | `obtenerBolsinXCMOrigen()`, `obtenerBolsinesEnviado()`, `buscarCambioEstadoActual()`, `obtenerCMDestino()`, `new()`, `modificarBolsin()`, `cerrar()`, `reabrir()`, `enviar()`, `recibir()`, `darDeBaja()` (11) |
| 7 | `Remito` | Entity | `fecha`, `numero` (2) | `new()`, `agregarABolsin()`, `quitarDeBolsin()`, `enviarBolsin()`, `recibirYAceptar()`, `recibirYAceptarParcialmente()`, `cancelar()` (7) |
| 8 | `CambioEstadoBolsin` | Entity | `fecharHoraFin`, `fecharHoraInicio` (2) | `sosActual()`, `sosEnviado()` (2) |
| 9 | `Estado` | Entity | `ambito`, `descripcion`, `nombre` (3) | `esEnviado()` (1) |
| 10 | `ComisionMedica` | Entity | `codigo`, `direccion`, `correoElectronico`, `nombre`, `telefono` (5) | `getNombre()`, `esTuNombre()`, `getCodigo()` (3) |
| 11 | `Empleado` | Entity | `apellido`, `email`, `nombre` (3) | `getEmail()`, `sosGCM()`, `obtenerNombreCM()`, `esTuUsuario()`, `esTuCM()` (5) |
| 12 | `Rol` | Entity | `nombre`, `descripcion` (2) | `esGCM()` (1) |
| 13 | `Usuario` | Entity | `password`, `nombre` (2) | `new()`, `getNombre()`, `getPassword()`, `setNombre()`, `setPassword()` (5) |
| 14 | `Sesion` | Entity | `fechaHoraInicio`, `fechaHoraFin` (2) | `getUsuarioLogueado()` (1) |

**Dato verificado contra el diagrama:** el usuario confirmó que las tres interfaces de frontera —`InterfazCUNotificarUbicacionBolsin`, `InterfazGPS` e `InterfazGoogleMaps`— van **sin atributos**, igual que en el diagrama `-Base`. Los conteos de esta tabla (0) quedan cerrados y no hay diferencia pendiente con la auditoría.

#### A.5.1 Clases del Adapter (revisión 2) — REEMPLAZADA POR A.5.2 (revisión 3)

> Transcripción literal del diseño del grupo (`docs/historial/2026-11-17-cambios-adapter-gps.md` §2). Referencia de nombres y conteos para la corrección.

| # | Clase | Estereotipo | Atributos (cantidad) | Operaciones (cantidad) |
| --- | --- | --- | --- | --- |
| 15 | `IAdaptadorGPS` | Interface | — (0) | `obtenerDatosLocalizacion(bolsines: Bolsin[]): String[][]`, `solicitarDatosUbicacionBolsin(bolsines: Bolsin[]): void`, `adaptarDatosUbicacion(): void` (3) |
| 16 | `AdaptadorXTR4500L` | Class | `apiKey: String`, `codigoCM: String`, `respuestaServicio: String`, `datosAdaptados: String[][]` (4) | `new(apiKey: String, codigoCM: String)` + las 3 de la interfaz |
| 17 | `AdaptadorNavTrackQX7A` | Class | `apiKey: String`, `respuestaServicio: String`, `datosAdaptados: String[][]` (3) | `new(apiKey: String)` + las 3 de la interfaz |
| 18 | `AdaptadorGeoPulseMTR900` | Class | `apiKey: String`, `respuestaServicio: String[][]`, `datosAdaptados: String[][]` (3) | `new(apiKey: String)` + las 3 de la interfaz |

Comportamiento: `obtenerDatosLocalizacion(bolsines)` llama a `solicitarDatosUbicacionBolsin(bolsines)`, que recorre los bolsines; por cada uno obtiene el número con `getNumeroBolsin()`, invoca la operación de su modelo, guarda la respuesta en `respuestaServicio` y llama a `adaptarDatosUbicacion()`, que agrega la fila `[numero, latitud, longitud, fechaHora]` a `datosAdaptados`. Al final devuelve `datosAdaptados` (RF-014b, RF-015).

#### A.5.2 Clases de la 2da entrega (revisión 3) — reemplaza a A.5.1

> Transcripción literal de `DocumentosBase/Diagramas/2da entrega/PPAI 2DA ENTREGA - Copia de ESTATICA.pdf` (versión de D-32, 2026-11-18), actualizada por el grupo con el constructor del NavTrack (D-32). Referencia de nombres, tipos y conteos para la consistencia perfecta (criterio 15). Las equivalencias de tipos están en la convención de nombres.

| Clase | Estereotipo | Atributos | Operaciones |
| --- | --- | --- | --- |
| `GestorConsultarSeguimientoBolsines` | Control | `usuarioLogueado: Empleado`, `nombreCMUsuarioLogueado: String`, `codigoCM: String`, `encontradoEmpleado: Empleado`, `arrayBolsinesCMOrigen: Bolsin[]`, `arrayBolsinesEnviados: Bolsin[]`, `cambioEstadoActualBolsin: CambioEstadoBolsin`, `apiKey: String`, `datosLocalizacionJSON: String[][]`, `mapaObject: Object`, `bolsinSeleccionado: Bolsin`, `destinoCMBolsinSeleccionado: ComisionMedica`, `emailGCM: String`, `adaptadorGPS: IAdaptadorGPS`, `nroBolsines: Int[]` (15) | `+ solicitarDatosLocalizacion(): void`, `+ crearAdaptadorGPS(): void`, `+ obtenerNroBolsin(bolsines: Bolsin[]): Int[]` (3) + las de la 1ra entrega. El código agrega la privada `obtenerCodigoCMDestino(bolsines: Bolsin[]): String[]` para el NavTrack, sin diagrama porque el flujo descripto usa el XTR-4500L (D-32) |
| `Bolsin` | Entity | `fecha: Date`, `numeroBolsin: Int`, `numeroPrecinto: Int`, `peso: float` (4) | `+ getNumeroBolsin(): Int`, `+ obtenerCodigoCMDestino(): String` (2) + las de la 1ra entrega |
| `IAdaptadorGPS` | Interface | — | `+ obtenerDatosLocalizacion(nroBolsines: Int[]): String[][]`, `+ solicitarDatosUbicacionBolsin(nroBolsines: Int[]): void`, `+ adaptarDatosUbicacion(): void` (3) |
| `AdaptadorXTR4500L` | Adapter | `apiKey: String`, `codigoCMOrigen: String`, `nroBolsines: Int[]`, `respuestaServicio: String`, `datosAdaptados: String[][]` (5) | `+ new(apiKey: String, codigoCMOrigen: String): AdaptadorXTR4500L` + las 3 de la interfaz |
| `AdaptadorNavTrackQX7A` | Adapter | `apiKey: String`, `codigoCMDestino: String[]`, `nroBolsines: Int[]`, `respuestaServicio: String`, `datosAdaptados: String[][]` (5) | `+ new(apiKey: String, codigoCMDestino: String[]): AdaptadorNavTrackQX7A` (D-32) + las 3 de la interfaz |
| `AdaptadorGeoPulseMTR900` | Adapter | `apiKey: String`, `nroBolsines: Int[]`, `respuestaServicio: String[][]`, `datosAdaptados: String[][]` (4) | `+ new(apiKey: String): AdaptadorGeoPulseMTR900` + las 3 de la interfaz |
| `ServicioModeloXTR4500L` | — | — | `+ getBolsinLocation(apiKey: String, nroBolsin: Int, codigoCMOrigen: String): String` (1) |
| `ServicioModeloNavTrackQX7A` | — | — | `+ retrieveTrackingData(apiKey: String, nroBolsin: Int, codigoCMDestino: String): String` (1) |
| `ServicioModeloGeoPulseMTR900` | — | — | `+ fetchCargoPositions(apiKey: String, nroBolsin: Int): String[][]` (1) |

Relaciones: los tres adaptadores realizan `IAdaptadorGPS`; cada adaptador agrega a su servicio. Comportamiento de los atributos (D-32, reemplaza D-27): el gestor obtiene los números con `obtenerNroBolsin()` (que pide `getNumeroBolsin()` a cada bolsín) y los envía al adaptador, que no habla con `Bolsin`; en cada vuelta el adaptador guarda el número recorrido en `nroBolsines`. En NavTrack, `codigoCMDestino` llega por constructor, alineado por posición con los números.

## Anexo B — Operaciones de los diagramas: consulta o comando

Clasificación: **C** = consulta (no modifica estado), **M** = comando (modifica estado o produce un efecto externo), **UI** = operación de pantalla, **F** = fábrica/creación.

| Clase | Operaciones de consulta (C) | Operaciones de comando (M) | Otras |
| --- | --- | --- | --- |
| `InterfazConsultarSeguimientoBolsines` | — | — | UI: las 10 operaciones son de pantalla; `informarEjecucionExitosa()` y `mostrarBolsinesEnMapa()` solo presentan. |
| `GestorConsultarSeguimientoBolsines` | `comprobarEBLogueadoYBuscarSuCM()`, `obtenerBolsinesCMUsuarioLogueado()`, `obtenerBolsinesEnviados()`, `solicitarDatosLocalizacion()` (consulta externa), `obtenerMapa()` (consulta externa) | `notificarGCMDestino()` (efecto externo: correo) | UI/control: `tomarOpcionConsultarUbicacionBolsines()`, `tomarSeleccionBolsinYFiltros()`, `tomarConfirmacion()`, `informarEjecucionExitosa()`, `finCU()` |
| `InterfazCUNotificarUbicacionBolsin` | — | `enviarCorreo()` (efecto externo; incluye el detalle de documentación de RF-031b) | — |
| `IAdaptadorGPS` y sus tres adaptadores | `obtenerDatosLocalizacion(bolsines)` (consulta externa) | `solicitarDatosUbicacionBolsin(bolsines)` y `adaptarDatosUbicacion()` modifican solo el estado interno del adaptador (`respuestaServicio`, `datosAdaptados`), no datos de negocio | F: `new(apiKey[, codigoCM])` |
| `InterfazGoogleMaps` | `obtenerMapa()` | — | — |
| `Bolsin` | `obtenerBolsinXCMOrigen()`, `obtenerBolsinesEnviado()`, `buscarCambioEstadoActual()`, `obtenerCMDestino()`, `esEnviado()` (agregada, D-17) | `modificarBolsin()`, `cerrar()`, `reabrir()`, `enviar()`, `recibir()`, `darDeBaja()` (máquina de estados; el CU 36 no las invoca, RF-042 y D-11) | F: `new()` (recibe `EstadoRepository`, D-16) |
| `Remito` | — | `agregarABolsin()`, `quitarDeBolsin()`, `enviarBolsin()`, `recibirYAceptar()`, `recibirYAceptarParcialmente()`, `cancelar()` (máquina de estados del Remito; sin RF por D-11) | F: `new()` |
| `CambioEstadoBolsin` | `sosActual()`, `sosEnviado()` | — | — |
| `Estado` | `esEnviado()` | — | — |
| `ComisionMedica` | `getNombre()`, `esTuNombre()`, `getCodigo()` | — | — |
| `Empleado` | `getEmail()`, `sosGCM()`, `obtenerNombreCM()`, `esTuUsuario()`, `esTuCM()` | — | — |
| `Rol` | `esGCM()` | — | — |
| `Usuario` | `getNombre()`, `getPassword()` (solo verificación de credenciales, NRF-006) | `setNombre()`, `setPassword()` | F: `new()` |
| `Sesion` | `getUsuarioLogueado()` | — | La creación y el cierre de sesión no figuran en el diagrama: los incorpora D-7 y se registran como desviación documentada (RF-001, RF-005). |

> `Bolsin.esEnviado()` es una operación de consulta agregada por D-17 (ver Anexo A.4); `obtenerCodigoCMDestino()` figura en la estática de la 2da entrega (revisión 3).

**Conclusión de trazabilidad:** todas las operaciones que el CU 36 necesita sobre el dominio son de consulta, más una sola de comando externo (`notificarGCMDestino()` → `enviarCorreo()`) que no toca datos de negocio ni deja registros en la base. Eso es exactamente lo que exigen RF-042 y RF-043, y lo que permite implementar el caso de uso sin inventar transiciones de estado. Las únicas escrituras del sistema son las de la sesión (RF-001, RF-005) y la carga inicial de datos (RF-044, RF-045).

## Decisiones

Cada decisión quedó aprobada; se registra la resolución adoptada y su motivo. Cualquier cambio futuro se hace primero en esta sección.

- **D-1. Versión del modelo de referencia. — REEMPLAZADA POR D-14.**
  *Resolución original (sin efecto desde D-14):* se adoptaba la vista con Iterator (páginas 5 y 6) como referencia, con `IIterador`, `IAgregado`, `IteradorBolsines` e `IteradorCambiosEstado` en el alcance y el filtro en `comprobarFiltro()`; Adapter se mantenía para los tres GPS y Observer (ADR-004) quedaba fuera.
  *Motivo del reemplazo:* el usuario quiere primero una versión funcional sin patrones de diseño y agregarlos uno por vez en iteraciones posteriores. La referencia vigente es la vista estática y dinámica esencial (D-14).

- **D-2. Clases de la secuencia que no están en el diagrama de clases.**
  *Resolución:* `IteradorBolsines` e `IteradorCambiosEstado` son las implementaciones concretas de `IIterador`; `ServicioNotificadorUbicacionBolsinMail` es la implementación de `InterfazCUNotificarUbicacionBolsin` y `NotificadorUbicacionBolsinMail` es el componente que arma y entrega el mensaje. Las cuatro se documentan en el Anexo A.3.
  *Motivo:* el diagrama de clases muestra interfaces y realizaciones, no las clases concretas; así queda explicada la diferencia sin tocar los diagramas.
  *Actualización por D-14 y D-20:* las clases de esta decisión **no se implementan**: los iteradores se eliminan (D-20) y la separación servicio/notificador queda fuera de alcance. La notificación de la v1 se resuelve con una única implementación de `InterfazCUNotificarUbicacionBolsin`.

- **D-3. Alcance del CU 31 en la notificación.**
  *Resolución:* `InterfazCUNotificarUbicacionBolsin` materializa del CU 31 **solo el paso de envío**: buscar el GCM destino, armar el mensaje con número de bolsín, última actualización, coordenadas y detalle de documentación, y entregarlo. No se implementa la pantalla del CU 31; el envío real se sustituye por una implementación de correo configurable que en desarrollo registra el mensaje. En la v1 esa implementación es una sola clase (D-14).
  *Motivo:* el CU 36 delega en el CU 31 y la entrega exige una versión funcional, sin credenciales de correo corporativas.

- **D-4. Simulación del GPS Tracker y de los mapas. — PARTE DE GPS REEMPLAZADA POR D-19** (la parte de mapas sigue vigente).
  *Resolución original:* **GPS:** simulador REST propio en el backend con los tres endpoints del ERS (`getBolsinLocation`, `retrieveTrackingData`, `fetchCargoPositions`), clave de API por entorno, coordenadas deterministas por bolsín (interpoladas entre CM origen y CM destino) y un interruptor para forzar fallos parciales o totales. **Mapas:** servidor de mapas libre con marcadores, sin clave de API, consumido desde el frontend, manteniendo `InterfazGoogleMaps` como frontera.
  *Motivo:* permite demostrar los tres formatos y el flujo A3 sin hardware ni credenciales, y sostiene la trazabilidad del diagrama.

- **D-5. Alcance del frontend.**
  *Resolución:* una pantalla de inicio de sesión y una pantalla de seguimiento con encabezado de la CM del usuario, mapa con un marcador por bolsín, listado sincronizado, filtros por precinto y CM destino con indicador de filtros activos y contador, panel de detalle del bolsín seleccionado, diálogo de confirmación del correo, aviso de éxito y estados de carga, vacío (A1/A2/A3) y error con reintento; responsive desde 375 px.
  *Motivo:* cubre todos los pasos del CU y los alternativos con una sola pantalla, sin inventar navegación que el CU no pide.

- **D-6. Datos semilla.**
  *Resolución:* la CMC como CM del EB logueado y tres CMJ (dos usadas como destino y una sin bolsines en tránsito, con su propio EB); roles EB, ED y GCM; un GCM con correo por cada CM destino del CU; los estados del bolsín y del remito y los tipos de documento; **seis** bolsines: cuatro `Enviado` de la CMC con precintos distintos y dos CM destino, uno `Enviado` de otra CM y uno `Cerrado`; cada uno con su remito y su documentación. El detalle exacto —números, precintos, usuarios, credenciales y qué demuestra cada bolsín— está en la tabla de semilla de la sección de requisitos funcionales. A3 no se siembra: se fuerza con el interruptor del simulador de GPS (D-4).
  *Motivo:* es el mínimo que permite demostrar el flujo principal y los tres alternativos (A1 cambiando de usuario, A2 con un precinto inexistente, A3 con el simulador) y comprobar la exclusión por CM origen y por estado.

- **D-7. Usuario logueado y sesión.**
  *Resolución:* sesión mínima con login usando la entidad `Sesion` del diagrama: inicio de sesión con usuario y contraseña de los datos semilla, `Sesion` persistida con fecha/hora de inicio y de fin, identificador de sesión guardado **solo en memoria del navegador**, y resolución de la CM en el gestor (`Sesion.getUsuarioLogueado()` → `Empleado.esTuCM()`). Sin JWT, sin directorio corporativo y sin expiración automática por inactividad.
  *Motivo:* el CU necesita saber quién consulta y cuál es su CM, y el ERS exige autenticación y permisos sin imponer un mecanismo; persistir la sesión deja evidencia y evita guardar estado de negocio en el navegador.

- **D-8. Persistencia de la notificación.**
  *Resolución:* **no** se persiste la notificación ni se crea una entidad nueva; la evidencia queda en el registro de la aplicación con destinatario, bolsín, coordenadas y fecha/hora.
  *Motivo:* el CU 36 es de consulta y la entrega no exige historial de notificaciones; la persistencia real ya se demuestra con bolsines, remitos y el historial de estados.

- **D-9. Estados del Remito.**
  *Resolución:* se implementan los **siete** estados de `docs/domain.md`, incluido `Recibido y rechazado`, y se anota la desviación respecto del diagrama transcrito, que muestra seis.
  *Motivo:* el estado lo exigen el ERS y el CU 28; omitirlo contradiría la máquina de estados que el grupo debe entregar.

- **D-10. Criterio del filtro por precinto.**
  *Resolución:* **coincidencia exacta** sobre el número de precinto vigente, sin distinguir espacios ni ceros a la izquierda, y validación de que el valor sea numérico.
  *Motivo:* el precinto es un número único; un filtro parcial impediría aislar un bolsín cuando varios precintos comparten prefijo.

- **D-11. Máquinas de estados de Bolsín y Remito fuera de los RF.**
  *Resolución:* las máquinas se implementan y se validan **en el modelo** (transiciones inválidas rechazadas, con tests de dominio), pero **no se agregan requisitos funcionales ni criterios de aceptación** del CU 36 por ellas: el CU solo lee el estado actual y no invoca ninguna transición. Queda declarado en el alcance y en el Anexo A.1.
  *Motivo:* el TP exige entregar las máquinas y la entrega se evalúa con tests de dominio; agregarlas como RF del CU 36 le atribuiría al caso de uso operaciones que no ejecuta.

- **D-12. Entidades mínimas de documentación.**
  *Resolución:* se incluyen `Documentacion`, `DetalleRemito` y `TipoDocumento` como entidades mínimas del modelo y de la semilla, sin CU de registro ni pantalla de alta, con las relaciones `Documentacion → TipoDocumento`, `Documentacion → ComisionMedica` (origen), `DetalleRemito → Remito` y `DetalleRemito → Documentacion`. La notificación al GCM detalla la documentación del bolsín por tipo y número (RF-031b).
  *Motivo:* el ERS pide que la notificación de ubicación detalle la documentación del envío; sin esas entidades el correo no se puede componer ni el bolsín tener contenido coherente con el modelo de dominio.

- **D-13. Comisiones médicas de la semilla.**
  *Resolución:* la CM del EB logueado es la **CMC**; las CMJ son los destinos. El bolsín excluido por CM origen (1005) pertenece a otra CM distinta de la CMC (sale de CMJ1 hacia CMJ3) y el segundo EB para A1 pertenece a la CMJ3, que no tiene bolsines en tránsito.
  *Motivo:* refleja el escenario real del negocio (la CMC centraliza los envíos a las delegaciones) y hace verificable la exclusión por CM origen y el vacío de A1 sin datos artificiales.

- **D-14. v1 sin patrones de diseño. — REEMPLAZADA EN PARTE POR D-18 Y D-20** (Adapter se incorpora; Iterator se elimina; la vista esencial sigue siendo la referencia del resto).
  *Resolución:* la versión de referencia pasa a ser la **vista estática esencial** (14 clases), la **vista dinámica esencial** y las **máquinas de estado**: los tres diagramas sin patrones (`RCU36-VistaEstatica-Escencial-Base`, `RCU36-VistaDinamica-Base`, `MaquinasDeEstadoBolsinRemito-Base`). Iterator, Adapter y cualquier otro patrón GoF quedan **fuera del alcance de la v1** y se incorporan después, uno por vez, en iteraciones posteriores. Esta decisión reemplaza a D-1.
  *Motivo:* el usuario quiere primero una versión funcional y verificable, y solo tres de los diagramas de Lucidchart corresponden a las vistas sin patrones; sumar patrones antes de tener el CU funcionando agrega complejidad sin valor demostrable.

- **D-15. GPS sin Adapter. — REEMPLAZADA POR D-18.**
  *Resolución original (sin efecto):* se mantiene la frontera `InterfazGPS` con `obtenerDatosLocalizacion()`, pero como **una sola clase** que internamente resuelve a cuál de los tres modelos del ERS llamar (decisión por modelo) y normaliza la respuesta. No hay una clase por modelo ni una interfaz común de adaptadores. `InterfazGoogleMaps` sigue igual.
  *Motivo:* conserva el aislamiento del GPS y los tres formatos exigibles sin introducir el patrón antes de la fase 2.
  *Motivo del reemplazo:* la 2da entrega exige implementar el patrón acordado con el tutor (Adapter).

- **D-16. El estado inicial lo resuelve la entidad con `EstadoRepository`.**
  *Resolución:* el constructor de `Bolsin` y el de `Remito` reciben `EstadoRepository`, buscan el estado `Creado` de su ámbito (`BOLSON` / `REMITO`) y se lo asignan al primer `CambioEstadoBolsin` (en `Bolsin`) o a su atributo `estado` (en `Remito`). Si el estado no existe en la base, es error de negocio. **Consecuencia aceptada y explícita:** el paquete `modelo` pasa a depender de `repositorio` y los tests de dominio necesitan un doble de `EstadoRepository`.
  *Motivo:* el diagrama crea el cambio de estado al construir el bolsín; el estado inicial debe salir del catálogo persistido y no de una cadena escrita en el código.

- **D-17. El estado del bolsín se resuelve por la cadena de cambios de estado.**
  *Resolución:* `Bolsin` no guarda ni interpreta un estado: recorre sus `CambioEstadoBolsin`, pide a cada uno `sosActual()` (verdadero cuando `fechaHoraFin` es nula) y, sobre el actual, `sosEnviado()`; `CambioEstadoBolsin.sosEnviado()` le pregunta a su `Estado` con `esEnviado()`. `Bolsin` expone la resolución en una operación `esEnviado()` (no figura en el diagrama: desviación documentada en la convención de nombres y en el Anexo A.4) y `obtenerBolsinesEnviado(candidatos)` filtra usándola.
  *Motivo:* es exactamente la cadena `buscarCambioEstadoActual() → sosActual() → sosEnviado() → esEnviado()` de la vista dinámica esencial; una sola fuente de verdad y ninguna comparación de cadenas fuera del modelo.

- **D-18. Patrón Adapter para el GPS Tracker.** *(revisión 2)*
  *Resolución:* el gestor (*Client*) depende de `IAdaptadorGPS` (*Target*) con `obtenerDatosLocalizacion(bolsines)`, `solicitarDatosUbicacionBolsin(bolsines)` y `adaptarDatosUbicacion()`. Hay tres adaptadores —`AdaptadorXTR4500L`, `AdaptadorNavTrackQX7A`, `AdaptadorGeoPulseMTR900`—, uno por modelo, que invocan la API de la cátedra (*Adaptee*). El gestor crea el adaptador con `new` en cada consulta y le envía la colección completa en una sola llamada; el recorrido por bolsín vive en el adaptador. Cada adaptador conserva la validación defensiva de la v1 (rangos, datos incompletos, tiempo de espera), omite la fila del bolsín que falla y sigue con el siguiente. El gestor deja de usar el resultado tipado de la v1 y arma, a partir de las filas, lo que necesitan el mapa y la notificación.
  *Motivo:* es el patrón acordado con el tutor y el diseño de los diagramas del grupo; aísla los tres formatos de la API detrás de una sola interfaz. *Alternativa descartada:* mantener la frontera única de D-15, que no demuestra el patrón.

- **D-19. GPS contra la API de la cátedra.** *(revisión 2)*
  *Resolución:* se consume la API de GPS provista por la cátedra (`LiberaeMentis/dsi-api-bolsines`) con sus tres operaciones, la clave en el encabezado `X-API-Key` y una clave por modelo. Se eliminan el simulador propio y su interruptor de fallos. A3 parcial se demuestra con bolsines que la API no conoce y A3 total deteniendo la API. Como la API ocupa el puerto 8080, **el backend del sistema pasa a otro puerto (8081)** y se actualizan los orígenes permitidos, el frontend y la documentación.
  *Motivo:* la consigna exige usar la API de la cátedra y la defensa se hace contra su versión. *Alternativa descartada:* conservar el simulador propio para forzar fallos, que duplica una integración que la consigna reemplaza.

- **D-20. Eliminar el patrón Iterator.** *(revisión 2)*
  *Resolución:* se eliminan `IIterador`, `IAgregado`, `IteradorBolsines`, `IteradorCambiosEstado` y sus tests; RF-022 queda sin efecto y el recorrido sigue siendo directo (RF-022b).
  *Motivo:* el diseño del grupo usa Adapter; conservar código de otro patrón sin uso confunde en la defensa. *Alternativa descartada:* conservarlo sin uso.

- **D-21. Semilla alineada con la API de la cátedra.** *(revisión 2)*
  *Resolución:* la semilla se reemplaza por las once CM y los diez bolsines (101 a 110) de la API, con la misma CM origen y destino, un EB por CM origen, un GCM por CM destino, un EB sin bolsines en tránsito (`CM-JUJ-01`, A1), un ED y tres bolsines propios de `CM-CBA-01`: 111 y 112 `Enviado` que la API no conoce (A3 parcial y filtros) y 113 `Cerrado` (exclusión por estado). La regla de credenciales se mantiene. La base de desarrollo se recrea una vez borrando la base local (RF-045b).
  *Motivo:* con números o códigos distintos la API responde 404 y no se puede demostrar el flujo principal. Los bolsines 111 y 112 compensan que la API tenga un solo bolsín por CM origen, lo que impediría mostrar filtros y A3 parcial. *Alternativa descartada:* convivir con la semilla de la revisión 1, que dejaría a sus usuarios siempre en A3.

- **D-22. Modelo de GPS por configuración.** *(revisión 2)*
  *Resolución:* el modelo se fija con una propiedad de configuración con tres valores (`XTR_4500L`, `NAVTRACK_QX_7A`, `GEOPULSE_MTR_900`) y vale para todas las consultas. Se elimina la regla de la v1 que elegía el modelo por número de bolsín. Un valor inválido o una clave faltante es un error de configuración informado al EB (RF-016b).
  *Motivo:* los bolsines de la API responden en los tres modelos; elegir por configuración permite demostrar cada formato sin cambiar datos. *Alternativa descartada:* modelo por bolsín, que no figura en el diseño del grupo. Pendiente de confirmar con el tutor (Dudas abiertas).

- **D-23. Los diagramas de la 2da entrega son la referencia literal.** *(revisión 3)*
  *Resolución:* lo que se entrega es la 2da entrega y es lo que debe ser consistente. Los diagramas de la 1ra entrega (análisis, `DocumentosBase/Diagramas/1era entrega/`) son la **base** del resto de la implementación: se conservan sus nombres, pero sus firmas sin tipos no se exigen literalmente. Todo lo que figura en la estática y la dinámica de la 2da entrega (clases, atributos, tipos, operaciones, firmas, relaciones y orden de mensajes) se implementa tal cual, con las equivalencias de la convención de nombres. Lo que no figura en ellos (repositorios, registro, mensajes, DTOs, métodos privados, validaciones, configuración, pantalla del frontend) se implementa libremente para cumplir el CU completo y no cuenta como inconsistencia.
  *Motivo:* criterio del grupo en la auditoría; el TP se corrige por consistencia entre diagramas y código. *Alternativa descartada:* modelar en el diagrama toda la infraestructura técnica (unos 50 miembros), que no aporta al diseño.

- **D-24. El boundary es el controller y la información vuelve por retorno.** *(revisión 3)*
  *Resolución:* según el ejemplo de implementación de la cátedra, el controller REST es la `InterfazConsultarSeguimientoBolsines` (conserva el nombre de la clase y tiene al gestor como atributo); los endpoints son las opciones del actor. Los mensajes del gestor a la pantalla se eliminan y los datos vuelven en el retorno, por lo que `tomarOpcionConsultarUbicacionBolsines()` devuelve el resultado de la consulta (en el ejemplo, `nuevoLaboreo()` no tiene retorno en el diagrama y devuelve `List<CampoResponse>` en el código). Al boundary se le devuelven datos, nunca entidades.
  *Motivo:* es la convención explícita de la cátedra para APIs REST. *Alternativa descartada:* dejar `void` y que el controller lea el gestor con getters, lo que agrega mensajes que la dinámica no tiene.

- **D-25. Una ejecución del gestor por sesión.** *(revisión 3)*
  *Resolución:* el boundary crea el gestor cuando el EB elige la opción (flecha punteada de creación de la dinámica) y lo conserva asociado a la sesión para los pasos siguientes; `finCU()`, una nueva elección de la opción o el cierre de sesión lo liberan. El gestor guarda su estado en sus atributos entre pedidos, como el `GestorLaboreos` del ejemplo (`this.campoSeleccionado = campo`). La sesión del pedido se resuelve fuera de las firmas del diagrama.
  *Motivo:* sin conservar la ejecución, cada pedido recarga los bolsines y rompe el flujo de la dinámica (auditoría D3). *Alternativas descartadas:* un único gestor compartido como en el ejemplo (dos usuarios se pisarían) y recargar en cada pedido (lo actual).

- **D-26. Flujo único hasta las ubicaciones.** *(revisión 3)*
  *Resolución:* `tomarOpcionConsultarUbicacionBolsines()` ejecuta en una sola operación los métodos del análisis, `solicitarDatosLocalizacion()` y el mapa (RF-014d). `crearAdaptadorGPS(): void` es pública, se anida dentro de `solicitarDatosLocalizacion()` y guarda el adaptador en `adaptadorGPS`; la comprobación de configuración (RF-016b) vive dentro de esas operaciones, sin pasos intermedios. El reintento de A3 (fuera de la dinámica) usa la misma ejecución y un adaptador nuevo solo con los bolsines sin ubicación (RF-039 sin cambios). La pantalla recibe el listado, las ubicaciones y el mapa en una sola respuesta inicial.
  *Motivo:* es el orden de mensajes de la vista dinámica (auditoría D1 a D5). *Alternativa descartada:* mantener dos pedidos (listado y ubicaciones), que separa `solicitarDatosLocalizacion()` de la operación que la origina.

- **D-27. Servicios por modelo con los nombres de la ERS.** *(revisión 3)*
  *Resolución:* se crean `ServicioModeloXTR4500L`, `ServicioModeloNavTrackQX7A` y `ServicioModeloGeoPulseMTR900` con una operación cada uno, llamada como el endpoint de la ERS y con la firma del diagrama; por dentro hacen la llamada HTTP a la API de la cátedra (infraestructura no modelada). Cada adaptador crea su servicio al construirse y lo conserva (agregación del diagrama), por lo que los constructores son los del diagrama: XTR `(apiKey, codigoCMOrigen)`, NavTrack `(apiKey)` y GeoPulse `(apiKey)`. NavTrack obtiene el código de CM destino de cada bolsín con `obtenerCodigoCMDestino()`, porque los destinos son distintos. Reemplaza la desviación P-15.
  *Motivo:* el adaptador le manda un mensaje al servicio externo, como dibuja la dinámica; la API key solo autentica, el modelo lo fija el adaptador. *Alternativas descartadas:* operaciones estáticas (el diagrama dibuja el servicio como objeto `:ServicioModeloXTR4500L`) y pasar el servicio por constructor (cambia la firma del diagrama).

- **D-28. Tipos del diagrama.** *(revisión 3)*
  *Resolución:* `Bolsin.numeroPrecinto` pasa a entero y `Bolsin.peso` a `float` (con recreación única de la base, RF-045c); `Bolsin.fecha` sigue como `LocalDate` (`Date`); los arreglos del gestor siguen como listas; `mapaObject` se declara `Object`; los adaptadores agregan `nroBolsines` y `codigoCMDestino` (NavTrack) y `codigoCM` pasa a llamarse `codigoCMOrigen` (XTR).
  *Motivo:* coincidir con los tipos de la estática. *Alternativa descartada:* cambiar el diagrama a los tipos actuales del código.

- **D-29. Limpieza de operaciones sin uso.** *(revisión 3)*
  *Resolución:* se eliminan `Bolsin.obtenerCodigoCMOrigen()` y `Bolsin.esTuCMOrigen()`, que no se usan; `obtenerCodigoCMDestino()` queda porque ahora figura en el diagrama.
  *Motivo:* el código sin uso confunde en la defensa. *Alternativa descartada:* conservarlas.

- **D-30. A4 con opción de cancelar y `finCU()`.** *(revisión 3, 2026-11-18)*
  *Resolución:* la pantalla ofrece "Cancelar consulta"; el boundary le envía `finCU()` al gestor de la sesión y descarta la ejecución, igual que al terminar con la notificación. Si no hay ejecución en curso, cancelar no falla.
  *Motivo:* el grupo confirmó que el gestor vive mientras el caso de uso está vivo y termina en `finCU()`; sin la opción, A4 no tenía ejecución propia y el gestor seguía vivo hasta otra consulta o el cierre de sesión. *Alternativa descartada:* tratar el cierre de sesión como cancelación, que mezcla dos acciones distintas del EB.

- **D-31. Los tramos de antes y después del Adapter siguen los mensajes de la dinámica de la 1ra entrega.** *(2026-11-18)*
  *Resolución:* la nota de la dinámica de la 2da entrega ("los métodos entre medio siguen igual que el análisis") se cumple con los mensajes del análisis, no con consultas filtradas del repositorio. Lo modelado en la 2da entrega no cambia. Como el análisis no tiene firmas, los parámetros y retornos se eligen en la implementación:
  - `comprobarEBLogueadoYBuscarSuCM()`: a la sesión actual (`GestorSesion.buscarSesionActual()`) le pide `getUsuarioLogueado()`, recorre los empleados con `esTuUsuario()` y al encontrado le pide `obtenerNombreCM()`, que devuelve nombre y código de la CM (`Empleado.DatosCM`).
  - `obtenerBolsinesCMUsuarioLogueado()`: recorre los bolsines y pregunta `obtenerBolsinXCMOrigen(nombreCM): boolean`, que delega en `ComisionMedica.esTuNombre()`.
  - `obtenerBolsinesEnviados()`: pregunta a cada bolsín `obtenerBolsinesEnviado(): boolean`, con la cadena `buscarCambioEstadoActual() → *sosActual() → sosEnviado() → esEnviado()`. `Bolsin.esEnviado()` se elimina: en el diagrama `esEnviado()` es solo de `Estado`.
  - `notificarGCMDestino()`: después de `obtenerCMDestino()`, recorre los empleados con `esTuCM()` y `sosGCM()` (que delega en `Rol.esGCM()`) y al primero que cumple le pide `getEmail()`.
  - Los recorridos leen todos los empleados y bolsines; `BolsinRepository.findAllByOrderByNumeroBolsinAsc()` conserva el `@EntityGraph` para no hacer una consulta por bolsín (N+1).
  *Diferencia justificada (selección del bolsín):* la dinámica del análisis tiene `tomarSeleccionBolsin()` → `confirmarInformeGCM()` → `tomarConfirmacion()`, pero la estática del análisis no le da `tomarSeleccionBolsin()` al gestor (solo `tomarSeleccionBolsinYFiltros()` y `tomarConfirmacion()`). La selección y el pedido de confirmación quedan en la pantalla y llegan al gestor con `tomarConfirmacion(numeroBolsin)`, que guarda `bolsinSeleccionado`; `confirmarInformeGCM()` es un mensaje del gestor a la pantalla, reemplazado por el comportamiento de la pantalla como los demás (D-24).
  *Motivo:* el TP se corrige por consistencia entre diagramas y código, y las consultas filtradas reemplazaban mensajes dibujados. *Alternativa descartada:* dejar las consultas del repositorio y justificarlas, porque el corrector las vería como mensajes faltantes.

- **D-32. Los adaptadores reciben los números de bolsín (`nroBolsines: Int[]`) y no hablan con `Bolsin`.** *(2026-11-18, diagramas "Copia de" de la 2da entrega)*
  *Resolución:* el gestor obtiene los números con la operación `obtenerNroBolsin(bolsines: Bolsin[]): Int[]` después de `crearAdaptadorGPS()`, guarda el retorno en su atributo `nroBolsines: Int[]` y envía `obtenerDatosLocalizacion(nroBolsines)`; `IAdaptadorGPS` y los tres adaptadores reciben `int[]`. El NavTrack QX-7A, que necesita la CM destino de cada bolsín, la recibe por constructor: `new(apiKey: String, codigoCMDestino: String[])`, alineada por posición con los números, igual que el XTR-4500L recibe la CM origen por constructor; el gestor la arma con `obtenerCodigoCMDestino(bolsines: Bolsin[]): String[]`, que le pide `obtenerCodigoCMDestino()` a cada bolsín. Las versiones con `Bolsin[]` quedan comentadas en el código para volver atrás (y en el commit `f927f57`). Reemplaza la parte de D-27 sobre cómo se llenan `nroBolsines` y `codigoCMDestino`.
  *Motivo:* en ECB, el adaptador es una frontera hacia el GPS y no debe interactuar con entidades; el diagrama del grupo lo modela así. *Alternativas descartadas:* pasar los destinos por un setter (el adaptador queda incompleto hasta llamarlo) o un segundo parámetro en `IAdaptadorGPS` (mete una necesidad del NavTrack en la interfaz común).
  *Diagrama:* el grupo actualizó la estática con el constructor del NavTrack. `obtenerCodigoCMDestino()` del gestor y `Bolsin.obtenerCodigoCMDestino()` no tienen dinámica porque el flujo descripto usa el XTR-4500L; se implementan igual para que los tres modelos funcionen.

- **D-33. `solicitarDatosLocalizacion()` siempre consulta `arrayBolsinesEnviados`.** *(2026-11-19, día de la entrega)*
  *Resolución:* se eliminan el método privado `consultarGPS()` y el atributo `bolsinesAConsultar`, que no estaban en los diagramas. `solicitarDatosLocalizacion()` anida directamente `crearAdaptadorGPS()` → `obtenerNroBolsin(arrayBolsinesEnviados)` → `adaptadorGPS.obtenerDatosLocalizacion(nroBolsines)`, y el NavTrack recibe los destinos de `arrayBolsinesEnviados`. El reintento de A3 y la notificación sin ubicación en memoria invocan esa misma operación: consultan todos los bolsines en tránsito y toman solo los que necesitan. Enmienda RF-039, que pedía consultar solo los bolsines sin ubicación.
  *Motivo:* en el flujo los únicos filtros son la CM origen y el estado Enviado, así que la colección a consultar es siempre `arrayBolsinesEnviados`; el gestor queda igual que la estática y la dinámica. *Costo:* el reintento repite la consulta de los bolsines que ya tenían ubicación (más llamadas al GPS, sin cambios visibles para el EB).

### Consecuencias documentales de la revisión 3 (se resuelven en el plan y las tareas)

1. Plan §14 con artefactos, algoritmo, contratos de la API (endpoints nuevos o fusionados) y tests; tareas T18 en adelante.
2. Actualizar `docs/architecture.md`, el ADR-007 (o uno nuevo) por el cambio de los servicios y del boundary, y `MEMORY.md`.
3. Repetir la auditoría al cerrar y actualizar `docs/Auditoria-UML-CU36.docx`.

### Consecuencias documentales de la revisión 2 (se resuelven en el plan y las tareas)

1. **ADR nuevo** del Adapter y de la API de la cátedra, que reemplaza a ADR-005 en lo que respecta a patrones y a ADR-003 en lo que respecta al simulador; marcar ambos como reemplazados y sumarlo a `docs/decisions/README.md`.
2. Actualizar `docs/architecture.md`, `manifest.md` (puerto 8081, variables de GPS), `.env.example`, el proxy del frontend y `MEMORY.md`.
3. Reescribir las secciones de GPS, semilla y pruebas de `plan.md` y agregar las tareas T12 en adelante en `tasks.md`.

> Las consecuencias documentales de la revisión 1 quedaron resueltas en T11; el diagrama de máquinas del Remito sigue sin `Recibido y rechazado` (D-9), desviación ya anotada.
