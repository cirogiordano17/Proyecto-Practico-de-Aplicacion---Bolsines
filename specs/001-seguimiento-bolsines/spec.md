# Spec 001 — Consultar seguimiento de bolsines (CU 36)

Estado: aprobada
Revisión: v1 sin patrones de diseño (D-14 a D-17). Las vistas con Iterator y el Adapter de GPS quedan para la fase 2; se conservan documentadas y sus requisitos exclusivos quedan marcados como diferidos.
Caso de uso: **CU 36 — Consultar seguimiento de bolsines** (grupo impar), con las máquinas de estados de **Remito** y **Bolsín**.
Fuentes: `docs/requirements/casos-de-uso.md` (CU 36, CU 19, CU 28, CU 31), `docs/requirements/reglas-de-negocio.md`, `docs/requirements/requerimientos-no-funcionales.md`, `docs/domain.md`, los **tres diagramas sin patrones** de `DocumentosBase/Diagramas/` —`RCU36-VistaEstatica-Escencial-Base`, `RCU36-VistaDinamica-Base` y `MaquinasDeEstadoBolsinRemito-Base`—, que son la referencia de la v1 (D-14), y las decisiones D-1 a D-17 de esta spec. Las vistas con Iterator de Lucidchart (páginas 5 y 6) quedan como **fase 2**.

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
| GPS Tracker | Software | Provee número de bolsín, latitud, longitud y fecha/hora de última actualización. |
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
| **Recorrido de bolsines y cambios de estado (v1)** | La v1 recorre directamente la colección de bolsines ya cargada y, para cada bolsín, su colección de `CambioEstadoBolsin`, sin patrón Iterator (D-14). La semántica del filtro por precinto y CM destino es la misma que la fase 2 resolverá en `comprobarFiltro()`. |
| **Consulta de solo lectura** | El CU 36 no cambia el estado de bolsines, remitos ni documentación ni guarda registros nuevos en la base. Su único efecto externo es la notificación. |

### Convención de nombres de los diagramas (y desviaciones documentadas)

El TP se corrige contra los diagramas de Lucidchart del RCU36, por lo que **los nombres de clases, atributos, operaciones, roles y multiplicidades se conservan tal cual figuran en ellos**, incluidos los que no siguen la convención de identificadores en inglés del proyecto. Cuando el diagrama contiene un error que impide compilar o representa mal el modelo, se aplica la corrección mínima y se registra acá:

| Diagrama | Tratamiento | Motivo |
| --- | --- | --- |
| `<<Emtity>> Usuario` | Se implementa como `<<Entity>> Usuario` | Error de tipeo del estereotipo. |
| `fecharHoraFin`, `fecharHoraInicio` | `fechaHoraFin`, `fechaHoraInicio` | Error de tipeo; sin él el nombre no es legible. Se anota la desviación en el código. |
| `1...*` (Bolsin → CambioEstadoBolsin) | `1..*` | Notación inválida en UML; la intención (uno o más) no cambia. |
| `Iterador[ ]` (`IAgregado`) — **fase 2** | Colección de `IIterador` | `[]` sobre una interfaz no es representable; se usa una colección. Solo aplica a la vista con Iterator, diferida a la fase 2 (D-14). |
| `new()` en `Bolsin`, `Remito`, `Usuario` | Constructor de la clase | En Java la creación es el constructor; la operación se documenta como tal. En `Bolsin` y `Remito` el constructor recibe además el `EstadoRepository` para resolver el estado inicial (D-16). |
| `Bolsin` no declara `esEnviado()` | Se agrega la operación `esEnviado()` al `Bolsin` | D-17: el bolsín resuelve su estado por la cadena de cambios de estado y debe poder responder si está en tránsito sin comparar cadenas en el gestor. Se documenta también en el Anexo A.4. |
| `Bolsin → Remito` (multiplicidad `1..*`, agregación con el rombo del lado del Bolsín) | Se implementa tal cual: un bolsín agrupa **uno o más** remitos. La navegabilidad `Remito → Bolsin` (a lo sumo un bolsín) es una decisión de implementación fijada por `docs/domain.md`, no una corrección al diagrama | El diagrama modela la composición del bolsín; `docs/domain.md` fija la cardinalidad del lado del remito y no contradice la agregación. |
| Operaciones de entidad que recorren colecciones (`obtenerBolsinXCMOrigen()`, `obtenerBolsinesEnviado()`) | Se conservan en la entidad y reciben la colección de candidatos que entrega la persistencia | El diagrama las ubica en `Bolsin`; moverlas a un servicio rompería la trazabilidad. |
| Estados del Remito | Se implementan los 7 valores de `docs/domain.md` (incluye `Recibido y rechazado`) | El diagrama de máquinas transcrito muestra 6 y omite ese estado, que el ERS y `docs/domain.md` sí exigen (D-9). |
| `Recibido en CM destino` (prosa) / `RecibidoEnCMDestino` (diagrama) | Se persiste el identificador del diagrama y se muestra la etiqueta legible | Misma cosa, dos representaciones: valor y rótulo. |
| `DeBaja` (diagrama) / `De baja` (prosa y ERS) | Se persiste el identificador del diagrama y se muestra la etiqueta legible | Misma cosa, dos representaciones: valor y rótulo. |
| `Sesion` solo declara `getUsuarioLogueado()` | Se agrega la creación y el cierre de la sesión | El inicio de sesión mínimo (D-7) los necesita; el diagrama no los declara porque el CU 36 asume la sesión abierta. |

## Alcance

**Incluye**

1. El inicio de sesión mínimo con credenciales de los datos semilla, la recuperación de la sesión y el cierre de sesión.
2. La pantalla de consulta de seguimiento de bolsines con su acceso desde el sistema.
3. La identificación del usuario logueado, su CM y su permiso para operar el CU.
4. La selección de los bolsines `Enviado` de la CM del usuario.
5. La obtención de ubicaciones desde el GPS Tracker, con los tres modelos del ERS y sus tres formatos, resueltos por una única frontera `InterfazGPS` (D-15).
6. El recorrido directo de los bolsines en tránsito y de los cambios de estado de cada bolsín, con el filtro por precinto y CM destino aplicado durante el recorrido (v1 sin Iterator, D-14).
7. La visualización de los bolsines en un mapa con un marcador por bolsín y la selección de un bolsín.
8. Los filtros por número de precinto y por CM destino.
9. La confirmación y el envío del correo de notificación al GCM destino (delegando en el CU 31).
10. Los flujos alternativos **A1** (sin bolsines en tránsito), **A2** (filtro sin resultados) y **A3** (GPS sin ubicación, parcial y total), y los cierres **A4** (cancelación) y **A5** (no notificar).
11. Los datos semilla y el modelo de datos mínimo para que el CU sea demostrable de punta a punta, incluidas las entidades mínimas de documentación (`Documentacion`, `DetalleRemito`, `TipoDocumento`) para que la notificación pueda detallar la documentación del bolsín (D-12).
12. La implementación y validación de las máquinas de estados de **Bolsín** y de **Remito** en el modelo (transiciones inválidas rechazadas, con tests de dominio). **Estas máquinas no se cubren con requisitos funcionales ni criterios de aceptación de esta spec** por decisión del usuario (D-11): el CU 36 solo lee el estado actual y no invoca ninguna de sus transiciones.
13. La creación de bolsines y remitos con su estado inicial `Creado` resuelto desde el repositorio de estados, y la resolución del estado del bolsín por la cadena de sus cambios de estado (D-16, D-17).

## Fuera de alcance

- **Patrones de diseño: Iterator y Adapter quedan fuera del alcance de esta versión.** La v1 implementa la **vista esencial** (14 clases) sin `IIterador`, `IAgregado`, `IteradorBolsines`, `IteradorCambiosEstado` ni adaptadores por modelo de GPS; se incorporan **uno por vez en una fase posterior** (fase 2, D-14/D-15). No se eliminan del documento: la vista con patrones y sus clases se conservan en los Anexos A.2, A.3 y A.5.1, y los requisitos exclusivos del patrón quedan marcados como diferidos.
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

> Convención de esta revisión: los requisitos agregados después de la auditoría llevan sufijo (`RF-031b`, `RF-010b`, `RF-010c`, `RF-010d`, `RF-022b`) para no renumerar los existentes. Los 50 RF originales conservan su número. Los requisitos exclusivos de la vista con patrones se conservan marcados `(diferido a fase 2 – D-14)` en lugar de eliminarse.

### A. Sesión y acceso al caso de uso (RF-001 a RF-009)

- **RF-001.** CUANDO un empleado ingresa su usuario y su contraseña, EL SISTEMA debe verificar las credenciales contra los datos almacenados y, si son correctas, iniciar una sesión registrada con el usuario y la fecha/hora de inicio.
- **RF-002.** SI el usuario no existe o la contraseña no corresponde, ENTONCES EL SISTEMA debe rechazar el inicio de sesión con un mensaje en español que no revele cuál de los dos datos es incorrecto, y no debe crear ninguna sesión.
- **RF-003.** CUANDO se inicia una sesión, EL SISTEMA debe entregar un identificador de sesión que el frontend conserva únicamente en memoria durante la navegación, sin almacenarlo en el navegador de forma persistente.
- **RF-004.** CUANDO el frontend envía un identificador de sesión, EL SISTEMA debe recuperar la sesión y el usuario logueado; SI el identificador no corresponde a una sesión activa, ENTONCES EL SISTEMA debe rechazar la operación e informar que debe iniciar sesión.
- **RF-005.** CUANDO el usuario cierra la sesión, EL SISTEMA debe registrar la fecha/hora de fin de la sesión y dejar el identificador inválido para operaciones posteriores.
- **RF-006.** CUANDO el EB selecciona la opción "Consultar seguimiento de bolsines", EL SISTEMA debe habilitar la pantalla de consulta de ubicación de bolsines.
- **RF-007.** CUANDO se habilita la pantalla, EL SISTEMA debe determinar el usuario logueado y la comisión médica a la que está asignado, sin pedirle esos datos al EB.
- **RF-008.** SI el usuario logueado no tiene el rol Encargado de Bolsines, o no está asignado a una comisión médica, ENTONCES EL SISTEMA debe denegar la consulta e informar la causa concreta (falta de permiso o falta de asignación).
- **RF-009.** CUANDO se identifica la CM del usuario logueado, EL SISTEMA debe mostrar su nombre y su código en la pantalla.

### B. Selección de los bolsines en tránsito (RF-010 a RF-013)

- **RF-010.** EL SISTEMA debe considerar en tránsito únicamente los bolsines cuyo estado actual sea `Enviado`.
- **RF-011.** CUANDO el EB consulta el seguimiento, EL SISTEMA debe obtener los bolsines en tránsito cuya CM origen sea igual a la CM del usuario logueado, y excluir los de cualquier otra CM.
- **RF-012.** Para cada bolsín en tránsito, EL SISTEMA debe conocer su número de bolsín, su precinto vigente y su CM destino.
- **RF-013.** SI la CM del usuario logueado no tiene bolsines en tránsito, ENTONCES EL SISTEMA debe aplicar el flujo A1 (RF-035).

### C. Ubicación desde el GPS Tracker (RF-014 a RF-018)

- **RF-014.** CUANDO se completa la selección de bolsines, EL SISTEMA debe solicitar al GPS Tracker la ubicación de cada bolsín con los parámetros que exige el modelo correspondiente —clave de API siempre, número de bolsín siempre y el código de CM según el modelo (tabla siguiente)— y autenticarse con la clave de API configurada, a través de una **única frontera `InterfazGPS.obtenerDatosLocalizacion()`** que resuelve internamente el modelo del bolsín (D-15).
- **RF-015.** EL SISTEMA debe obtener de cada consulta al GPS Tracker el número de bolsín, la latitud, la longitud y la fecha/hora de última actualización, y normalizarlos a una misma forma antes de usarlos.
- **RF-016.** EL SISTEMA debe soportar los tres modelos de GPS Tracker del ERS —`XTR-4500L` (`getBolsinLocation()`), `NavTrack QX-7A` (`retrieveTrackingData()`) y `GeoPulse MTR-900` (`fetchCargoPositions()`)— y procesar sus tres formatos de respuesta (objeto JSON en texto, cadena de ítems separados por comas y matriz de valores) desde esa misma frontera, sin una clase por modelo en la v1.
- **RF-017.** SI el GPS Tracker informa una latitud fuera del intervalo [-90, 90] o una longitud fuera del intervalo [-180, 180], o no informa alguno de los cuatro datos de la ubicación, ENTONCES EL SISTEMA debe descartar esa respuesta y tratar el bolsín como sin ubicación (A3).
- **RF-018.** MIENTRAS se esperan las respuestas del GPS Tracker, EL SISTEMA debe mostrar que la consulta está en curso y no debe bloquear la pantalla ni descartar las ubicaciones ya recibidas.

**Parámetros de invocación por modelo de GPS Tracker** (detalle verificable de RF-014 a RF-016; son las tres operaciones del ERS que el simulador debe exponer y que la única `InterfazGPS` invoca según el modelo):

| Modelo | Operación del ERS (contrato del simulador) | Parámetros | Formato de respuesta |
| --- | --- | --- | --- |
| `XTR-4500L` | `getBolsinLocation()` | clave de API + número de bolsín (entero) + **código de CM origen** | JSON en texto con número, latitud, longitud y última actualización. |
| `NavTrack QX-7A` | `retrieveTrackingData()` | clave de API + número de bolsín (entero) + **código de CM destino** | Cadena única con ítems separados por comas. |
| `GeoPulse MTR-900` | `fetchCargoPositions()` | clave de API + número de bolsín (entero), **sin código de CM** | Matriz con número, latitud, longitud y última actualización. |

> La v1 no introduce un adaptador por modelo (D-15): una única implementación de `InterfazGPS` decide el modelo del bolsín y normaliza la respuesta. El desdoblamiento en un adaptador por modelo queda para la fase 2, sin cambios en este contrato.

### D. Mapa, recorrido y filtros (RF-019 a RF-027, con RF-022b)

- **RF-019.** CUANDO el SISTEMA obtiene al menos una ubicación, debe mostrar un mapa con un marcador por cada bolsín ubicado.
- **RF-020.** CUANDO el EB señala un marcador, EL SISTEMA debe mostrar los datos del bolsín: número de bolsín, precinto vigente, CM destino, fecha/hora de última actualización y coordenadas.
- **RF-021.** CUANDO se muestra el mapa, EL SISTEMA debe habilitar la selección de un bolsín y los filtros por número de precinto y por CM destino.
- **RF-022 (diferido a fase 2 – D-14).** EL SISTEMA debe recorrer los bolsines en tránsito con el iterador de bolsines y los cambios de estado de cada bolsín con el iterador de cambios de estado (`IIterador` / `IAgregado`), de modo que el recorrido termine cuando el iterador informa que finalizó y el estado actual se obtenga del recorrido de sus cambios de estado. Se conserva para la fase 2; la v1 lo satisface con RF-022b.
- **RF-022b (v1).** CUANDO el SISTEMA obtiene los bolsines en tránsito, debe recorrer directamente la colección ya cargada y, para cada bolsín, recorrer directamente sus cambios de estado hasta encontrar el actual, sin patrón Iterator (D-14); el recorrido de cada colección termina cuando se agotan sus elementos y el filtro por precinto y CM destino se evalúa durante ese recorrido. Requisito agregado en esta revisión con sufijo.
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
- **RF-039 (A3 reintento).** CUANDO el EB reintenta la obtención de ubicaciones, EL SISTEMA debe volver a consultar solo los bolsines que quedaron sin ubicación e incorporar las que se obtengan, sin duplicar marcadores.
- **RF-040 (A4).** SI el EB cancela la consulta en cualquier paso **distinto del diálogo de confirmación del correo**, ENTONCES EL SISTEMA no debe enviar ningún correo ni modificar el estado de bolsines, remitos o documentación. (Cerrar el diálogo sin enviar es A5, RF-041.)
- **RF-041 (A5).** CUANDO el EB cierra el diálogo de confirmación sin enviar, EL SISTEMA debe cerrar la consulta sin notificar, mantener los bolsines cargados y permitir volver a seleccionar y consultar. Aplica **exclusivamente** a ese diálogo; cualquier otra cancelación es A4 (RF-040).

### G. Integridad de la consulta y datos para operar el CU (RF-042 a RF-046)

- **RF-042.** EL SISTEMA no debe modificar el estado de bolsines, remitos ni documentación durante la consulta; el único efecto externo admitido es el envío del correo de notificación.
- **RF-043.** EL SISTEMA no debe persistir las notificaciones enviadas: cada notificación debe dejar evidencia en el registro de la aplicación con destinatario, número de bolsín, coordenadas y fecha/hora en que se generó.
- **RF-044.** EL SISTEMA debe disponer, sin intervención manual sobre los datos, de los datos mínimos para operar el CU según el detalle de semilla de esta sección: la CMC como CM del EB logueado, tres CMJ (dos usadas como destino y una sin bolsines en tránsito), los roles EB, ED y GCM, un GCM con correo por cada CM destino del CU, los usuarios con sus credenciales de demostración, los estados del bolsín y del remito, los tipos de documento y seis bolsines con sus precintos, remitos, detalle de documentación y documentaciones.
- **RF-045.** EL SISTEMA debe cargar esos datos mínimos de forma idempotente: reiniciar la aplicación no debe duplicar comisiones, empleados, usuarios, bolsines, remitos, documentaciones ni cambios de estado.
- **RF-046.** EL SISTEMA debe incluir datos que permitan demostrar los flujos alternativos sin editar datos a mano: A1 cambiando la sesión al segundo EB de una CMJ sin bolsines en tránsito, A2 consultando un precinto inexistente y A3 accionando el interruptor de fallos del simulador de GPS (fallo de un bolsín y fallo total), no con datos semilla que simulen el fallo.

#### Semilla de demostración (detalle verificable de RF-044 a RF-046)

Las credenciales de esta tabla son de demostración y **no son secretos reales**: viajan en los datos semilla del repositorio y la contraseña se almacena hasheada, nunca en texto plano (NRF-006). Regla de composición (decisión del usuario): **usuario = rol + código de CM en minúsculas separados por punto** —el EB de la CMC usa solo `eb`— y **contraseña = código de la CM en mayúsculas**.

**Comisiones médicas y usuarios**

| CM | Tipo | Usuario | Rol | Credenciales | Correo | Qué demuestra |
| --- | --- | --- | --- | --- | --- | --- |
| CMC | Central | `eb` | EB | `eb` / `CMC` | — | CM del EB logueado; bolsines 1001 a 1004 y 1006. |
| CMJ1 | Jurisdiccional | `gcm.cmj1` | GCM | `gcm.cmj1` / `CMJ1` | `gcm.cmj1@cmj1.gob.ar` | Destinatario del correo de 1001 y 1003. |
| CMJ2 | Jurisdiccional | `gcm.cmj2` | GCM | `gcm.cmj2` / `CMJ2` | `gcm.cmj2@cmj2.gob.ar` | Destinatario del correo de 1002 y 1004. |
| CMJ3 | Jurisdiccional | `eb.cmj3` | EB | `eb.cmj3` / `CMJ3` | — | A1: CMJ sin bolsines en tránsito. |
| CMC | Central | `ed.cmc` | ED | `ed.cmc` / `CMC` | — | CL-001: sesión válida sin permiso para el CU. |

**Bolsines**

| Número | Estado | Precinto | CM origen | CM destino | GPS | Remito y documentación | Qué demuestra |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1001 | Enviado | 500101 | CMC | CMJ1 | Responde (`XTR-4500L`) | R-7001: EXP-2026-0001 (Expediente), OFI-2026-0007 (Oficio) | Flujo principal: mapa, selección y correo con detalle de documentación. |
| 1002 | Enviado | 500102 | CMC | CMJ2 | Responde (`NavTrack QX-7A`) | R-7002: EXP-2026-0002 (Expediente) | Filtro por CM destino y segundo formato de GPS. |
| 1003 | Enviado | 500103 | CMC | CMJ1 | Responde (`GeoPulse MTR-900`) | R-7003: EXP-2026-0003 (Expediente), OFI-2026-0008 (Oficio) | Filtros combinados (precinto + CM destino) y tercer formato de GPS. |
| 1004 | Enviado | 500104 | CMC | CMJ2 | Responde (`XTR-4500L`) | R-7004: EXP-2026-0004 (Expediente) | A3: el interruptor del simulador lo deja sin respuesta sin tocar los datos. |
| 1005 | Enviado | 500201 | CMJ1 | CMJ3 | Responde (`XTR-4500L`) | R-7005: EXP-2026-0005 (Expediente) | Exclusión por CM origen: no debe aparecer en la consulta del EB de la CMC. |
| 1006 | Cerrado | 500301 | CMC | CMJ1 | No corresponde (no está en tránsito) | R-7006: EXP-2026-0006 (Expediente) | Exclusión por estado: no está en tránsito. |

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
| NRF-001 | Rendimiento de la consulta | Con 100 bolsines en tránsito, la consulta completa (selección, ubicaciones y mapa dibujado) debe resolverse con mediana menor a 2 segundos en el entorno local. Se verifica con un test de rendimiento del backend que **genera los 100 bolsines en el propio test**: la semilla de desarrollo se mantiene en cuatro bolsines y no se agranda para medir. |
| NRF-002 | Tolerancia a fallos de integración | Apagar el simulador de GPS o forzar un error de correo no pierde los datos ya cargados ni inutiliza la pantalla; se verifica con A3 y con el reintento. |
| NRF-003 | Diseño responsive | La pantalla es usable desde 375 px de ancho, sin desplazamiento horizontal; el mapa conserva una altura útil y los filtros se apilan en móvil. |
| NRF-004 | Compatibilidad | Funciona en las versiones actuales de Chrome, Edge y Firefox, con la consola del navegador sin errores. |
| NRF-005 | Trazabilidad del estado mostrado | El estado de cada bolsín se deriva del último cambio de estado registrado, con empleado responsable y fecha/hora generada por el reloj del servidor; no se deduce ni se recalcula en la interfaz. |
| NRF-006 | Seguridad y privacidad | La consulta solo devuelve bolsines de la CM del usuario logueado; las contraseñas se almacenan hasheadas —incluidas las credenciales de semilla, que no son secretos reales— y nunca se devuelven en una respuesta ni se escriben en el registro de la aplicación; la clave de API del GPS y las credenciales de correo van por configuración de entorno; los errores inesperados no exponen detalles internos. |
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

## Criterios de finalización

Se considera terminado cuando, sobre datos semilla y con `mvn test` y `npm run build` en verde:

1. Con las credenciales de semilla se inicia la sesión; con credenciales inválidas se rechaza; al cerrar sesión el identificador deja de operar y la fecha/hora de fin queda registrada.
2. El EB ingresa, ve su CM (nombre y código) y el mapa con un marcador por cada bolsín `Enviado` **con ubicación obtenida** de su CM (en la semilla, los bolsines 1001 a 1004); los bolsines de otra CM (1005) y los que no están en tránsito (1006) no aparecen.
3. Los filtros por precinto y por CM destino —aplicados durante el recorrido de la colección en el backend, con la misma semántica que exigirá la fase 2— reducen los marcadores y el listado, se combinan y se pueden limpiar.
4. La selección de un bolsín muestra su resumen y habilita la confirmación del correo; la confirmación produce el correo al GCM destino con número de bolsín, última actualización, coordenadas y detalle de la documentación del bolsín, y la evidencia queda en el registro de la aplicación.
5. Se demuestran A1 cambiando la sesión al EB de la CMJ sin bolsines en tránsito, A2 con un precinto inexistente y A3 accionando el interruptor del simulador (fallo de un bolsín y fallo total) y su reintento, sin perder los datos ya cargados.
6. A4 y A5 se comportan como se especifica: ni correo ni cambios de estado (A5 al cerrar el diálogo de confirmación sin enviar).
7. Después de operar el CU, el estado de todos los bolsines, remitos y documentación es el mismo que antes, el historial de cambios no tiene registros nuevos y no hay notificaciones guardadas en la base.
8. Los datos sobreviven al reinicio y una segunda carga del sistema no duplica registros.
9. La pantalla se verifica en móvil (375 px) y la consola del navegador no muestra errores.
10. Cada clase, atributo y operación de la **vista estática esencial** (14 clases) coincide con la tabla literal del **Anexo A.5** (nombres y conteos) y cada clase tiene su artefacto y su nota de trazabilidad en los Anexos A.1 y A.4, o su desviación registrada en la sección de convención de nombres; las clases de la vista con patrones (Anexos A.2, A.3 y A.5.1) no se implementan en esta versión y quedan para la fase 2 (D-14).
11. El bolsín resuelve su estado por la cadena de cambios de estado (`buscarCambioEstadoActual() → sosActual() → sosEnviado() → esEnviado()`) y su creación persiste el estado `Creado` resuelto desde el repositorio de estados; un estado inexistente produce error de negocio (D-16, D-17).
12. El test de rendimiento pasa: con 100 bolsines en tránsito generados por el propio test, la consulta completa se resuelve con mediana menor a 2 s (NRF-001); la semilla de desarrollo no se agranda.

## Dudas abiertas

Ninguna pendiente (ver Decisiones).

## Anexo A — Trazabilidad diagramas → implementación

> Anexo de control para la corrección del TP. No agrega requisitos: fija los nombres que deben respetarse. La organización por capas y los contratos de la API se detallan en `plan.md`.

Los nombres de clases, atributos y operaciones se conservan **literalmente** como figuran en los diagramas; los paquetes son los del proyecto (`modelo`, `repositorio`, `gestor`, `api`, `patrones`, `servicio`, `config`; en el frontend `api`, `componentes`, `paginas`, `tema`). Modelo de referencia de la v1: **vista estática esencial y vista dinámica esencial**, sin patrones (D-14). Las vistas con Iterator (páginas 5 y 6) se conservan como **fase 2**.

### A.1 Vista estática esencial (14 clases)

| # | Clase del diagrama | Estereotipo | Artefacto previsto | Nombre conservado | Notas |
| --- | --- | --- | --- | --- | --- |
| 1 | `InterfazConsultarSeguimientoBolsines` | Boundary | Página de la pantalla en `frontend/src/paginas` + controlador REST en `api` como puerta de entrada | Sí, en la página y en los manejadores de eventos | Los atributos `lblCMUsuarioLogueado`, `componenteMapa`, `btnConfirmar`, `datosBolsinesEnviados`, `lblMensajeExitoso` se materializan como estado o referencias del componente con el mismo nombre. Las 10 operaciones se implementan como manejadores de la pantalla (RF-006 a RF-032). |
| 2 | `GestorConsultarSeguimientoBolsines` | Control | `gestor/GestorConsultarSeguimientoBolsines` | Sí, clase y las 11 operaciones | Sus **13 atributos** son campos privados del gestor: `usuarioLogueado`, `nombreCMUsuarioLogueado`, `codigoCM`, `encontradoEmpleado`, `arrayBolsinesCMOrigen`, `arrayBolsinesEnviados`, `cambioEstadoActualBolsin`, `apiKey`, `datosLocalizacionJSON`, `mapaObject`, `bolsinSeleccionado`, `destinoCMBolsinSeleccionado`, `emailGCM`. Orquesta el caso de uso y es el único punto transaccional. `finCU()` cierra la consulta (RF-032, RF-041). |
| 3 | `InterfazCUNotificarUbicacionBolsin` | Boundary | `servicio/InterfazCUNotificarUbicacionBolsin` (interfaz) + una única implementación de correo de la v1 (sin la separación servicio/notificador de la fase 2) | Sí, con `enviarCorreo()` | Materializa la delegación en el CU 31 (RF-031). Las clases `ServicioNotificadorUbicacionBolsinMail` y `NotificadorUbicacionBolsinMail` quedan para la fase 2 (Anexo A.3). Ver D-2 y D-14. |
| 4 | `InterfazGPS` | Boundary | `servicio/InterfazGPS` con `obtenerDatosLocalizacion()`, implementada por **una sola clase** que resuelve internamente el modelo (`XTR-4500L`, `NavTrack QX-7A`, `GeoPulse MTR-900`) y normaliza la respuesta | Sí | Los tres formatos se normalizan a la ubicación de cuatro datos (RF-014 a RF-016). Sin patrón Adapter en la v1 (D-15). |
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

**Relaciones**: se implementan con los roles y multiplicidades del diagrama — `Remito → Estado` (`estado`, 1), `Empleado → Rol` (`rol`, 1), `Empleado → Usuario` (`usuario`), `Sesion → Usuario` (`usuario`, 1), `Empleado → ComisionMedica` (`asignadoA`, 1), `CambioEstadoBolsin → Estado` (`estado`, 1), `CambioEstadoBolsin → Empleado` (`responsableCE`, 1), `Bolsin → ComisionMedica` (`origen` y `destino`, 1), `Bolsin → Remito` (agregación, `1..*`), `Bolsin → CambioEstadoBolsin` (`cambioEstado`, 1..*), con la navegabilidad `Remito → Bolsin` a lo sumo uno. La relación **`Empleado → Usuario`** (rol `usuario`) es el sustento del login (RF-001 a RF-004) y del mensaje `esTuUsuario()` de la secuencia; `Sesion → Usuario` resuelve el usuario logueado (RF-007). Las dependencias del gestor con las interfaces (`InterfazConsultarSeguimientoBolsines`, `InterfazCUNotificarUbicacionBolsin`, `InterfazGPS`, `InterfazGoogleMaps`), con `Sesion`, `Empleado` y `Bolsin` se respetan como dependencias de uso, no como composición.

**Máquinas de estados (D-11)**: `Bolsin.cerrar()`, `reabrir()`, `enviar()`, `recibir()`, `darDeBaja()`, `modificarBolsin()` y `Remito.agregarABolsin()`, `quitarDeBolsin()`, `enviarBolsin()`, `recibirYAceptar()`, `recibirYAceptarParcialmente()`, `cancelar()` se implementan y se validan **en el modelo**, con tests de dominio que rechazan las transiciones inválidas. Quedan **fuera de los RF y de los criterios de aceptación de esta spec** por decisión del usuario, y el CU 36 no las invoca: solo lee el estado actual (RF-010, RF-042).

### A.2 Vista estática con Iterator — fase 2, no aplica a la v1

> **Fase 2 (D-14).** Esta vista y sus clases **no se implementan funcionalmente en la v1**: `IIterador` e `IAgregado` quedan como transcripción del diagrama y no se crean en `patrones`. Se retoman cuando se incorpore el patrón, después de la versión funcional. Origen: páginas 5 y 6 del documento de Lucidchart ("Copia de PPAI - Bolsines", 6 páginas); en `DocumentosBase/Diagramas/` solo están las versiones `-Base`, por eso se transcribe de la sesión de Lucidchart.

| # | Clase del diagrama | Estereotipo | Artefacto previsto (fase 2) | Nombre conservado | Notas |
| --- | --- | --- | --- | --- | --- |
| 15 | `IIterador` | Interface | `patrones` — interfaz del iterador. **No implementada en la v1 (fase 2)** | Sí: `posicion`, `primero()`, `siguiente()`, `haFinalizado()`, `comprobarFiltro()`, `elementoActual()` | En la fase 2, `comprobarFiltro()` será el punto del filtro por precinto y CM destino (RF-023, RF-024) y `haFinalizado()` cortará el recorrido. En la v1 el filtro se aplica durante el recorrido directo (RF-022b). |
| 16 | `IAgregado` | Interface | `patrones` — interfaz del agregado. **No implementada en la v1 (fase 2)** | Sí: `crearIterador(elementos)` | En la fase 2 se implementarán las realizaciones `GestorConsultarSeguimientoBolsines ⇢ IAgregado`, `Bolsin ⇢ IAgregado`, `Bolsin ⇢ IIterador`, `CambioEstadoBolsin ⇢ IIterador` y la dependencia `IAgregado ⤳ IIterador`. |

### A.3 Clases que aparecen en los diagramas de secuencia y no en el de clases — fase 2, no aplica a la v1

> **Fase 2 (D-14).** `IteradorBolsines`, `IteradorCambiosEstado`, `ServicioNotificadorUbicacionBolsinMail` y `NotificadorUbicacionBolsinMail` **no se implementan funcionalmente en la v1**. La notificación de la v1 se resuelve con una única implementación de `InterfazCUNotificarUbicacionBolsin` (Anexo A.1 #3). Origen: la secuencia con patrones (páginas 4 y 6 del documento de Lucidchart); en `DocumentosBase/Diagramas/` solo está la secuencia `-Base` (página 3).

| # | Clase de la secuencia | Artefacto previsto (fase 2) | Justificación |
| --- | --- | --- | --- |
| 17 | `IteradorBolsines` | `patrones` — implementación concreta de `IIterador` sobre bolsines. **No implementada en la v1 (fase 2)** | Es la realización concreta del iterador; en el diagrama de clases solo figuran la interfaz y las realizaciones. En la fase 2 recorrerá los bolsines con `[mientras haFinalizado() = false]`. |
| 18 | `IteradorCambiosEstado` | `patrones` — implementación concreta de `IIterador` sobre cambios de estado. **No implementada en la v1 (fase 2)** | Idem; en la fase 2 recorrerá los `CambioEstadoBolsin` de un bolsín para encontrar el actual. |
| 19 | `ServicioNotificadorUbicacionBolsinMail` | `servicio` — implementación de `InterfazCUNotificarUbicacionBolsin`. **No implementada en la v1 (fase 2)** | La interfaz de frontera es parte de la vista esencial (Anexo A.1 #3) y en la v1 tiene una única implementación de correo; la separación servicio/notificador llega con la fase 2. |
| 20 | `NotificadorUbicacionBolsinMail` | `servicio` — componente que arma el mensaje y lo entrega al servidor de correo. **No implementado en la v1 (fase 2)** | Corresponde al detalle del paso de `enviarCorreo()` en la secuencia con patrones; en la v1 el mensaje se arma en la única implementación de la frontera y deja la evidencia en el registro de la aplicación (RF-043). |

### A.4 Artefactos añadidos que no están en los diagramas

| Artefacto | Motivo | Tratamiento |
| --- | --- | --- |
| Repositorios de persistencia (`Bolsin`, `Remito`, `Estado`, `CambioEstadoBolsin`, `ComisionMedica`, `Empleado`, `Rol`, `Usuario`, `Sesion` y, por D-12, `Documentacion`, `DetalleRemito`, `TipoDocumento`) | No existe capa de persistencia en los diagramas, pero la entrega exige persistencia real. | Se agregan en `repositorio` como acceso a datos; no contienen reglas de negocio. Se listan en `plan.md`. |
| `EstadoRepository` en los constructores de `Bolsin` y `Remito` | D-16: el estado inicial `Creado` se resuelve desde la base al crear la entidad, no con una cadena escrita en el código. | Consecuencia aceptada y explícita: el paquete `modelo` **depende de `repositorio`** y los tests de dominio necesitan un doble de `EstadoRepository`. Si el estado `Creado` del ámbito no existe, la creación falla con error de negocio (RF-010b, RF-010c). |
| `Bolsin.esEnviado()` | No figura en el diagrama, que solo declara `buscarCambioEstadoActual()`; el gestor necesita preguntar si el bolsín está en tránsito sin comparar nombres de estado. | Se agrega a `modelo/Bolsin` y resuelve la cadena `buscarCambioEstadoActual() → sosActual() → sosEnviado() → esEnviado()` (RF-010d, D-17). Registrada también en la convención de nombres. |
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
| 4 | `InterfazGPS` | Boundary | — (0) | `obtenerDatosLocalizacion()` (1) |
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

#### A.5.1 Interfaces del iterador (páginas 5 y 6) — fase 2

> Transcripción literal de las interfaces de la vista con Iterator. **No se implementan en la v1** (D-14); se listan para conservar la trazabilidad del diagrama y se retoman en la fase 2.

| # | Clase | Estereotipo | Atributos (cantidad) | Operaciones (cantidad) |
| --- | --- | --- | --- | --- |
| 15 | `IIterador` | Interface | `posicion: int` (1) | `primero(): void`, `siguiente(): void`, `haFinalizado(): boolean`, `comprobarFiltro(): boolean`, `elementoActual(): Object` (5) |
| 16 | `IAgregado` | Interface | `iterador: Iterador[ ]` (1) | `crearIterador(elementos: Object[ ]): IIterador` (1) |

## Anexo B — Operaciones de los diagramas: consulta o comando

Clasificación: **C** = consulta (no modifica estado), **M** = comando (modifica estado o produce un efecto externo), **UI** = operación de pantalla, **F** = fábrica/creación.

| Clase | Operaciones de consulta (C) | Operaciones de comando (M) | Otras |
| --- | --- | --- | --- |
| `InterfazConsultarSeguimientoBolsines` | — | — | UI: las 10 operaciones son de pantalla; `informarEjecucionExitosa()` y `mostrarBolsinesEnMapa()` solo presentan. |
| `GestorConsultarSeguimientoBolsines` | `comprobarEBLogueadoYBuscarSuCM()`, `obtenerBolsinesCMUsuarioLogueado()`, `obtenerBolsinesEnviados()`, `solicitarDatosLocalizacion()` (consulta externa), `obtenerMapa()` (consulta externa) | `notificarGCMDestino()` (efecto externo: correo) | UI/control: `tomarOpcionConsultarUbicacionBolsines()`, `tomarSeleccionBolsinYFiltros()`, `tomarConfirmacion()`, `informarEjecucionExitosa()`, `finCU()` |
| `InterfazCUNotificarUbicacionBolsin` | — | `enviarCorreo()` (efecto externo; incluye el detalle de documentación de RF-031b) | — |
| `InterfazGPS` | `obtenerDatosLocalizacion()` | — | — |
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
| `IIterador` — **fase 2, no implementada en la v1** | `haFinalizado()`, `comprobarFiltro()`, `elementoActual()` | `primero()`, `siguiente()` (avanzan la posición del iterador) | — |
| `IAgregado` — **fase 2, no implementada en la v1** | — | — | F: `crearIterador(elementos)` |

> `Bolsin.esEnviado()` es una operación de consulta agregada por D-17 (ver Anexo A.4); las filas `IIterador` e `IAgregado` corresponden a la fase 2 (D-14) y no se implementan en la v1.

**Conclusión de trazabilidad:** todas las operaciones que el CU 36 necesita sobre el dominio son de consulta, más una sola de comando externo (`notificarGCMDestino()` → `enviarCorreo()`) que no toca datos de negocio ni deja registros en la base. Eso es exactamente lo que exigen RF-042 y RF-043, y lo que permite implementar el caso de uso sin inventar transiciones de estado. Las únicas escrituras del sistema son las de la sesión (RF-001, RF-005) y la carga inicial de datos (RF-044, RF-045).

## Decisiones

Cada decisión quedó aprobada; se registra la resolución adoptada y su motivo. Cualquier cambio futuro se hace primero en esta sección.

- **D-1. Versión del modelo de referencia. — REEMPLAZADA POR D-14.**
  *Resolución original (sin efecto desde D-14):* se adoptaba la vista con Iterator (páginas 5 y 6) como referencia, con `IIterador`, `IAgregado`, `IteradorBolsines` e `IteradorCambiosEstado` en el alcance y el filtro en `comprobarFiltro()`; Adapter se mantenía para los tres GPS y Observer (ADR-004) quedaba fuera.
  *Motivo del reemplazo:* el usuario quiere primero una versión funcional sin patrones de diseño y agregarlos uno por vez en iteraciones posteriores. La referencia vigente es la vista estática y dinámica esencial (D-14).

- **D-2. Clases de la secuencia que no están en el diagrama de clases.**
  *Resolución:* `IteradorBolsines` e `IteradorCambiosEstado` son las implementaciones concretas de `IIterador`; `ServicioNotificadorUbicacionBolsinMail` es la implementación de `InterfazCUNotificarUbicacionBolsin` y `NotificadorUbicacionBolsinMail` es el componente que arma y entrega el mensaje. Las cuatro se documentan en el Anexo A.3.
  *Motivo:* el diagrama de clases muestra interfaces y realizaciones, no las clases concretas; así queda explicada la diferencia sin tocar los diagramas.
  *Actualización por D-14 (v1):* las clases de esta decisión pertenecen a la vista con patrones y **no se implementan en la v1**; quedan para la fase 2. La notificación de la v1 se resuelve con una única implementación de `InterfazCUNotificarUbicacionBolsin`.

- **D-3. Alcance del CU 31 en la notificación.**
  *Resolución:* `InterfazCUNotificarUbicacionBolsin` materializa del CU 31 **solo el paso de envío**: buscar el GCM destino, armar el mensaje con número de bolsín, última actualización, coordenadas y detalle de documentación, y entregarlo. No se implementa la pantalla del CU 31; el envío real se sustituye por una implementación de correo configurable que en desarrollo registra el mensaje. En la v1 esa implementación es una sola clase (D-14).
  *Motivo:* el CU 36 delega en el CU 31 y la entrega exige una versión funcional, sin credenciales de correo corporativas.

- **D-4. Simulación del GPS Tracker y de los mapas.**
  *Resolución:* **GPS:** simulador REST propio en el backend con los tres endpoints del ERS (`getBolsinLocation`, `retrieveTrackingData`, `fetchCargoPositions`), clave de API por entorno, coordenadas deterministas por bolsín (interpoladas entre CM origen y CM destino) y un interruptor para forzar fallos parciales o totales. **Mapas:** servidor de mapas libre con marcadores, sin clave de API, consumido desde el frontend, manteniendo `InterfazGoogleMaps` como frontera.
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

- **D-14. v1 sin patrones de diseño.**
  *Resolución:* la versión de referencia pasa a ser la **vista estática esencial** (14 clases), la **vista dinámica esencial** y las **máquinas de estado**: los tres diagramas sin patrones (`RCU36-VistaEstatica-Escencial-Base`, `RCU36-VistaDinamica-Base`, `MaquinasDeEstadoBolsinRemito-Base`). Iterator, Adapter y cualquier otro patrón GoF quedan **fuera del alcance de la v1** y se incorporan después, uno por vez, en iteraciones posteriores. Esta decisión reemplaza a D-1.
  *Motivo:* el usuario quiere primero una versión funcional y verificable, y solo tres de los diagramas de Lucidchart corresponden a las vistas sin patrones; sumar patrones antes de tener el CU funcionando agrega complejidad sin valor demostrable.

- **D-15. GPS sin Adapter.**
  *Resolución:* se mantiene la frontera `InterfazGPS` con `obtenerDatosLocalizacion()`, pero como **una sola clase** que internamente resuelve a cuál de los tres modelos del ERS llamar (decisión por modelo) y normaliza la respuesta. No hay una clase por modelo ni una interfaz común de adaptadores. `InterfazGoogleMaps` sigue igual.
  *Motivo:* conserva el aislamiento del GPS y los tres formatos exigibles sin introducir el patrón antes de la fase 2.

- **D-16. El estado inicial lo resuelve la entidad con `EstadoRepository`.**
  *Resolución:* el constructor de `Bolsin` y el de `Remito` reciben `EstadoRepository`, buscan el estado `Creado` de su ámbito (`BOLSON` / `REMITO`) y se lo asignan al primer `CambioEstadoBolsin` (en `Bolsin`) o a su atributo `estado` (en `Remito`). Si el estado no existe en la base, es error de negocio. **Consecuencia aceptada y explícita:** el paquete `modelo` pasa a depender de `repositorio` y los tests de dominio necesitan un doble de `EstadoRepository`.
  *Motivo:* el diagrama crea el cambio de estado al construir el bolsín; el estado inicial debe salir del catálogo persistido y no de una cadena escrita en el código.

- **D-17. El estado del bolsín se resuelve por la cadena de cambios de estado.**
  *Resolución:* `Bolsin` no guarda ni interpreta un estado: recorre sus `CambioEstadoBolsin`, pide a cada uno `sosActual()` (verdadero cuando `fechaHoraFin` es nula) y, sobre el actual, `sosEnviado()`; `CambioEstadoBolsin.sosEnviado()` le pregunta a su `Estado` con `esEnviado()`. `Bolsin` expone la resolución en una operación `esEnviado()` (no figura en el diagrama: desviación documentada en la convención de nombres y en el Anexo A.4) y `obtenerBolsinesEnviado(candidatos)` filtra usándola.
  *Motivo:* es exactamente la cadena `buscarCambioEstadoActual() → sosActual() → sosEnviado() → esEnviado()` de la vista dinámica esencial; una sola fuente de verdad y ninguna comparación de cadenas fuera del modelo.

### Consecuencias documentales pendientes (fuera de esta fase)

> Estado al 2026-11-16: resueltos 2, 4, 6 y 7; quedan 1, 3 y 5 para T11.

1. **ADR-004** (Observer) queda fuera de alcance por D-14, y el ADR del **patrón Iterator** que lo reemplaza pasa a **"Accepted — implementación diferida a la fase 2"**. Si existe un ADR del **Adapter** de GPS, se difiere con la misma nota. Este documento no los edita.
2. **ADR nuevo para el inicio de sesión mínimo** (D-7), porque la autenticación afecta a más de una funcionalidad y la constitución pide un ADR en ese caso. Este documento no lo crea.
3. El diagrama de máquinas de estados del Remito debería incorporar `Recibido y rechazado` (D-9) cuando se actualice la documentación de Lucidchart; la desviación ya está anotada en la convención de nombres.
4. Actualizar `specs/INDEX.md`: el estado `Pendiente` no existe en su convención (`borrador` → `aprobada` → `implementada`), y la spec ya está en borrador avanzado.
5. Actualizar `docs/architecture.md`: declara Observer como patrón principal, menciona "decisiones abiertas" que esta spec ya resolvió (autenticación, proveedor de mapas, alcance del seguimiento, patrón definitivo), no incluye las entidades mínimas de documentación y debe registrar D-16/D-17: la dependencia **`modelo` → `repositorio`** y la resolución del estado del bolsín por la cadena de cambios de estado. También debe indicar que Iterator y Adapter se implementan en la fase 2.
6. **Reescribir `plan.md` y `tasks.md`** de esta spec para la v1 sin patrones (recién después de que el usuario apruebe este cambio de alcance).
7. Actualizar `MEMORY.md` al cerrar la fase.
