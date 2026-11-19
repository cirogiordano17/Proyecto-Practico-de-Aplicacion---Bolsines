# Inventario de clases del backend

Generado por `scripts/inventario_clases.py` a partir de `backend/src/main/java`. No se edita a mano: se vuelve a generar después de cambiar el código.

Cada atributo y cada método tiene un link a la línea donde está declarado. Visibilidad en notación UML: `+` pública, `-` privada, `#` protegida, `~` de paquete. Los métodos marcados *(Lombok)* los genera Lombok a partir de la anotación de la clase o del atributo (el link lleva al atributo); los marcados *(record)* son los accesores implícitos de un `record`.

## Índice

**Clases de los diagramas (1ra y 2da entrega)**

- [InterfazConsultarSeguimientoBolsines](#interfazconsultarseguimientobolsines) «Boundary»
- [GestorConsultarSeguimientoBolsines](#gestorconsultarseguimientobolsines) «Control»
- [IAdaptadorGPS](#iadaptadorgps) «Interface»
- [AdaptadorXTR4500L](#adaptadorxtr4500l) «Adapter»
- [AdaptadorNavTrackQX7A](#adaptadornavtrackqx7a) «Adapter»
- [AdaptadorGeoPulseMTR900](#adaptadorgeopulsemtr900) «Adapter»
- [ServicioModeloXTR4500L](#serviciomodeloxtr4500l)
- [ServicioModeloNavTrackQX7A](#serviciomodelonavtrackqx7a)
- [ServicioModeloGeoPulseMTR900](#serviciomodelogeopulsemtr900)
- [InterfazGoogleMaps](#interfazgooglemaps) «Interface»
- [InterfazCUNotificarUbicacionBolsin](#interfazcunotificarubicacionbolsin) «Interface»
- [Sesion](#sesion) «Entity»
- [Usuario](#usuario) «Entity»
- [Empleado](#empleado) «Entity»
- [Rol](#rol) «Entity»
- [ComisionMedica](#comisionmedica) «Entity»
- [Bolsin](#bolsin) «Entity»
- [Remito](#remito) «Entity»
- [CambioEstadoBolsin](#cambioestadobolsin) «Entity»
- [Estado](#estado) «Entity»

**Tipos anidados de las clases de los diagramas**

- [GestorConsultarSeguimientoBolsines.ComisionResumen](#gestorconsultarseguimientobolsines-comisionresumen) «record»
- [GestorConsultarSeguimientoBolsines.BolsinResumen](#gestorconsultarseguimientobolsines-bolsinresumen) «record»
- [GestorConsultarSeguimientoBolsines.FiltrosAplicados](#gestorconsultarseguimientobolsines-filtrosaplicados) «record»
- [GestorConsultarSeguimientoBolsines.ResultadoConsulta](#gestorconsultarseguimientobolsines-resultadoconsulta) «record»
- [GestorConsultarSeguimientoBolsines.SinUbicacionResumen](#gestorconsultarseguimientobolsines-sinubicacionresumen) «record»
- [GestorConsultarSeguimientoBolsines.ResultadoUbicaciones](#gestorconsultarseguimientobolsines-resultadoubicaciones) «record»
- [GestorConsultarSeguimientoBolsines.ResultadoNotificacion](#gestorconsultarseguimientobolsines-resultadonotificacion) «record»
- [Empleado.DatosCM](#empleado-datoscm) «record»
- [InterfazCUNotificarUbicacionBolsin.DatosNotificacion](#interfazcunotificarubicacionbolsin-datosnotificacion) «record»
- [InterfazCUNotificarUbicacionBolsin.DocumentoResumen](#interfazcunotificarubicacionbolsin-documentoresumen) «record»
- [InterfazGoogleMaps.Ubicacion](#interfazgooglemaps-ubicacion) «record»
- [InterfazGoogleMaps.Mapa](#interfazgooglemaps-mapa) «record»
- [InterfazGoogleMaps.Centro](#interfazgooglemaps-centro) «record»
- [InterfazGoogleMaps.Marcador](#interfazgooglemaps-marcador) «record»

**Otras clases (infraestructura, D-23)**

- [BolsinesApplication](#bolsinesapplication)
- [ManejadorErroresRest](#manejadorerroresrest)
- [SesionController](#sesioncontroller) «Boundary»
- [BolsinEnTransitoDto](#bolsinentransitodto) «record»
- [BolsinesResponse](#bolsinesresponse) «record»
- [ComisionMedicaDto](#comisionmedicadto) «record»
- [ErrorResponse](#errorresponse) «record»
- [FiltrosDto](#filtrosdto) «record»
- [LoginRequest](#loginrequest) «record»
- [MapaDto](#mapadto) «record»
- [MapaDto.CentroDto](#mapadto-centrodto) «record»
- [MapaDto.MarcadorDto](#mapadto-marcadordto) «record»
- [NotificacionRequest](#notificacionrequest) «record»
- [NotificacionResponse](#notificacionresponse) «record»
- [SesionResponse](#sesionresponse) «record»
- [SinUbicacionDto](#sinubicaciondto) «record»
- [UbicacionDto](#ubicaciondto) «record»
- [UbicacionesRequest](#ubicacionesrequest) «record»
- [UbicacionesResponse](#ubicacionesresponse) «record»
- [BootstrapData](#bootstrapdata)
- [ClockConfig](#clockconfig)
- [GpsProperties](#gpsproperties)
- [GpsProperties.Clave](#gpsproperties-clave)
- [GpsProperties.ModeloGps](#gpsproperties-modelogps) «enum»
- [SesionDelPedido](#sesiondelpedido)
- [WebConfig](#webconfig)
- [EjecucionesConsultarSeguimiento](#ejecucionesconsultarseguimiento)
- [GestorSesion](#gestorsesion) «Control»
- [GestorSesion.ComisionMedicaResultado](#gestorsesion-comisionmedicaresultado) «record»
- [GestorSesion.SesionAutenticada](#gestorsesion-sesionautenticada) «record»
- [ErrorDeNegocioException](#errordenegocioexception)
- [DetalleRemito](#detalleremito) «Entity»
- [Documentacion](#documentacion) «Entity»
- [TipoDocumento](#tipodocumento) «Entity»
- [ErroresDeNegocio](#erroresdenegocio)
- [ErroresDeNegocio.ErrorDeNegocioException](#erroresdenegocio-errordenegocioexception)
- [ErroresDeNegocio.TransicionInvalidaException](#erroresdenegocio-transicioninvalidaexception)
- [ValidadorUbicacion](#validadorubicacion)
- [BolsinRepository](#bolsinrepository) «Interface»
- [CambioEstadoBolsinRepository](#cambioestadobolsinrepository) «Interface»
- [ComisionMedicaRepository](#comisionmedicarepository) «Interface»
- [DetalleRemitoRepository](#detalleremitorepository) «Interface»
- [DocumentacionRepository](#documentacionrepository) «Interface»
- [EmpleadoRepository](#empleadorepository) «Interface»
- [EstadoRepository](#estadorepository) «Interface»
- [RemitoRepository](#remitorepository) «Interface»
- [RolRepository](#rolrepository) «Interface»
- [SesionRepository](#sesionrepository) «Interface»
- [TipoDocumentoRepository](#tipodocumentorepository) «Interface»
- [UsuarioRepository](#usuariorepository) «Interface»
- [ClienteApiGps](#clienteapigps)
- [ClienteApiGps.ConsultaGpsFallidaException](#clienteapigps-consultagpsfallidaexception)
- [CorreoUbicacionBolsin](#correoubicacionbolsin)
- [OpenStreetMapService](#openstreetmapservice)
- [PasswordHasher](#passwordhasher)

## Clases de los diagramas

<a id="interfazconsultarseguimientobolsines"></a>
### InterfazConsultarSeguimientoBolsines «Boundary»

`com.utn.bolsines.api` · class · [InterfazConsultarSeguimientoBolsines.java:52](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L52)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `ejecuciones` | `EjecucionesConsultarSeguimiento` | [L63](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L63) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `InterfazConsultarSeguimientoBolsines` | `ejecuciones: EjecucionesConsultarSeguimiento` | *(constructor)* | [L65](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L65) |
| + | `opcionConsultarUbicacionBolsines` | — | `BolsinesResponse` | [L76](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L76) |
| + | `tomarSeleccionBolsinYFiltros` | `precinto: String`, `cmDestino: String` | `BolsinesResponse` | [L86](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L86) |
| + | `reintentarUbicaciones` | `solicitud: UbicacionesRequest` | `UbicacionesResponse` | [L97](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L97) |
| + | `tomarConfirmacion` | `solicitud: NotificacionRequest` | `NotificacionResponse` | [L110](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L110) |
| + | `tomarCancelacion` | — | `void` | [L127](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L127) |
| + | `habilitarPantalla` | — | `void` | [L144](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L144) |
| - | `aRespuesta` *(static)* | `resultado: ResultadoConsulta` | `BolsinesResponse` | [L148](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L148) |
| - | `aRespuesta` *(static)* | `resultado: ResultadoUbicaciones` | `UbicacionesResponse` | [L163](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L163) |
| - | `aRespuesta` *(static)* | `resultado: ResultadoNotificacion` | `NotificacionResponse` | [L168](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L168) |
| - | `ubicacionesDto` *(static)* | `resultado: ResultadoUbicaciones` | `List<UbicacionDto>` | [L173](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L173) |
| - | `sinUbicacionDto` *(static)* | `resultado: ResultadoUbicaciones` | `List<SinUbicacionDto>` | [L180](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L180) |
| - | `aDto` *(static)* | `bolsin: BolsinResumen` | `BolsinEnTransitoDto` | [L186](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L186) |
| - | `aDto` *(static)* | `comision: ComisionResumen` | `ComisionMedicaDto` | [L196](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L196) |
| - | `aDto` *(static)* | `mapa: InterfazGoogleMaps.Mapa` | `MapaDto` | [L200](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L200) |
| - | `fechaHora` *(static)* | `fechaHora: LocalDateTime` | `String` | [L213](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L213) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| - | `MOTIVO_SIN_UBICACION` | `String` | [L59](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L59) |
| - | `FORMATO_FECHA_HORA` | `DateTimeFormatter` | [L61](../backend/src/main/java/com/utn/bolsines/api/InterfazConsultarSeguimientoBolsines.java#L61) |

</details>

<a id="gestorconsultarseguimientobolsines"></a>
### GestorConsultarSeguimientoBolsines «Control»

`com.utn.bolsines.gestor` · class · [GestorConsultarSeguimientoBolsines.java:80](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L80)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `usuarioLogueado` | `Empleado` | [L124](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L124) |
| - | `nombreCMUsuarioLogueado` | `String` | [L126](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L126) |
| - | `codigoCM` | `String` | [L128](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L128) |
| - | `encontradoEmpleado` | `Empleado` | [L130](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L130) |
| - | `arrayBolsinesCMOrigen` | `List<Bolsin>` | [L132](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L132) |
| - | `arrayBolsinesEnviados` | `List<Bolsin>` | [L134](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L134) |
| - | `cambioEstadoActualBolsin` | `CambioEstadoBolsin` | [L136](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L136) |
| - | `apiKey` | `String` | [L143](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L143) |
| - | `datosLocalizacionJSON` | `String[][]` | [L149](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L149) |
| - | `mapaObject` | `Object` | [L152](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L152) |
| - | `bolsinSeleccionado` | `Bolsin` | [L154](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L154) |
| - | `destinoCMBolsinSeleccionado` | `ComisionMedica` | [L156](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L156) |
| - | `emailGCM` | `String` | [L158](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L158) |
| - | `adaptadorGPS` | `IAdaptadorGPS` | [L161](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L161) |
| - | `nroBolsines` | `int[]` | [L164](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L164) |
| - | `ultimasUbicaciones` | `Map<Integer, InterfazGoogleMaps.Ubicacion>` | [L175](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L175) |
| - | `gestorSesion` | `GestorSesion` | [L177](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L177) |
| - | `empleadoRepository` | `EmpleadoRepository` | [L179](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L179) |
| - | `bolsinRepository` | `BolsinRepository` | [L181](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L181) |
| - | `remitoRepository` | `RemitoRepository` | [L183](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L183) |
| - | `interfazCUNotificarUbicacionBolsin` | `InterfazCUNotificarUbicacionBolsin` | [L185](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L185) |
| - | `interfazGoogleMaps` | `InterfazGoogleMaps` | [L187](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L187) |
| - | `clock` | `Clock` | [L189](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L189) |
| - | `gpsProperties` | `GpsProperties` | [L191](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L191) |
| - | `sesionDelPedido` | `SesionDelPedido` | [L193](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L193) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `GestorConsultarSeguimientoBolsines` | `gestorSesion: GestorSesion`, `empleadoRepository: EmpleadoRepository`, `bolsinRepository: BolsinRepository`, `remitoRepository: RemitoRepository`, `interfazCUNotificarUbicacionBolsin: InterfazCUNotificarUbicacionBolsin`, `interfazGoogleMaps: InterfazGoogleMaps`, `clock: Clock`, `gpsProperties: GpsProperties`, `sesionDelPedido: SesionDelPedido` | *(constructor)* | [L195](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L195) |
| + | `tomarOpcionConsultarUbicacionBolsines` | — | `ResultadoConsulta` | [L224](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L224) |
| + | `comprobarEBLogueadoYBuscarSuCM` | — | `void` | [L249](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L249) |
| + | `obtenerBolsinesCMUsuarioLogueado` | — | `void` | [L282](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L282) |
| + | `obtenerBolsinesEnviados` | — | `void` | [L299](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L299) |
| + | `solicitarDatosLocalizacion` | — | `void` | [L327](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L327) |
| + | `obtenerNroBolsin` | `bolsines: Bolsin[]` | `int[]` | [L345](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L345) |
| - | `obtenerCodigoCMDestino` | `bolsines: Bolsin[]` | `String[]` | [L358](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L358) |
| + | `crearAdaptadorGPS` | — | `void` | [L376](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L376) |
| + | `reintentarDatosLocalizacion` | `numeros: List<Integer>` | `ResultadoUbicaciones` | [L405](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L405) |
| + | `obtenerMapa` | `ubicaciones: List<InterfazGoogleMaps.Ubicacion>` | `InterfazGoogleMaps.Mapa` | [L422](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L422) |
| + | `tomarSeleccionBolsinYFiltros` | `precinto: String`, `codigoCmDestino: String` | `ResultadoConsulta` | [L444](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L444) |
| + | `tomarConfirmacion` | `numeroBolsin: int` | `ResultadoNotificacion` | [L472](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L472) |
| + | `notificarGCMDestino` | — | `ResultadoNotificacion` | [L489](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L489) |
| + | `informarEjecucionExitosa` | — | `String` | [L524](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L524) |
| + | `finCU` | — | `void` | [L536](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L536) |
| ~ | `adaptadorGPS` | — | `IAdaptadorGPS` | [L560](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L560) |
| ~ | `usarAdaptadorGPS` | `adaptador: IAdaptadorGPS` | `void` | [L565](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L565) |
| - | `prepararNotificacion` | `numeroBolsin: int` | `void` | [L569](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L569) |
| - | `buscarEmailGCMDestino` | — | `String` | [L595](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L595) |
| - | `exigirNumeros` | `numeros: List<Integer>` | `List<Integer>` | [L610](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L610) |
| - | `bolsinEnTransito` | `numero: int` | `Bolsin` | [L628](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L628) |
| - | `armarResultadoUbicaciones` | `numeros: List<Integer>` | `ResultadoUbicaciones` | [L642](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L642) |
| - | `ubicacionesDeLasFilas` | `pedidos: List<Integer>` | `Map<Integer, InterfazGoogleMaps.Ubicacion>` | [L668](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L668) |
| - | `ubicacionDe` | `bolsin: Bolsin` | `InterfazGoogleMaps.Ubicacion` | [L679](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L679) |
| - | `aUbicacion` *(static)* | `fila: String[]` | `InterfazGoogleMaps.Ubicacion` | [L696](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L696) |
| - | `documentacionDe` | `numeroBolsin: int` | `List<DocumentoResumen>` | [L708](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L708) |
| - | `armarResultadoConsulta` | `filtrados: List<Bolsin>`, `precintoNormalizado: String`, `cmDestino: String`, `ubicaciones: ResultadoUbicaciones` | `ResultadoConsulta` | [L724](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L724) |
| - | `resumirBolsin` | `bolsin: Bolsin` | `BolsinResumen` | [L742](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L742) |
| - | `comisionesDestino` | — | `List<ComisionResumen>` | [L750](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L750) |
| - | `resumirComision` | `comision: ComisionMedica` | `ComisionResumen` | [L764](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L764) |
| - | `nombreDe` | `comision: ComisionMedica` | `String` | [L768](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L768) |
| - | `codigoDe` | `comision: ComisionMedica` | `String` | [L772](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L772) |
| - | `contarCambiosVigentes` | `bolsin: Bolsin` | `long` | [L776](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L776) |
| - | `normalizarPrecinto` | `precinto: String` | `String` | [L787](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L787) |
| - | `precintoVigente` | `bolsin: Bolsin` | `String` | [L800](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L800) |
| - | `normalizarCodigoCM` | `codigo: String` | `String` | [L809](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L809) |
| - | `mensajeUbicaciones` | `obtenidas: int`, `sinUbicacion: int` | `String` | [L813](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L813) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| - | `log` | `Logger` | [L82](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L82) |
| - | `MENSAJE_SIN_PERMISO` | `String` | [L84](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L84) |
| - | `MENSAJE_SIN_PERMISO_BOLSIN` | `String` | [L87](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L87) |
| - | `MENSAJE_SIN_ASIGNACION_CM` | `String` | [L90](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L90) |
| - | `MENSAJE_PRECINTO_INVALIDO` | `String` | [L93](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L93) |
| - | `MENSAJE_BOLSIN_NO_ENCONTRADO` | `String` | [L96](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L96) |
| - | `MENSAJE_BOLSIN_FUERA_DE_TRANSITO` | `String` | [L99](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L99) |
| - | `MENSAJE_SIN_UBICACION` | `String` | [L102](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L102) |
| - | `MENSAJE_A1` | `String` | [L105](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L105) |
| - | `MENSAJE_A2` | `String` | [L108](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L108) |
| - | `MENSAJE_A3_TOTAL` | `String` | [L111](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L111) |
| - | `MENSAJE_ERROR_CONFIGURACION_GPS` | `String` | [L114](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L114) |
| - | `MENSAJE_LISTA_VACIA` | `String` | [L117](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L117) |

</details>

<a id="gestorconsultarseguimientobolsines-comisionresumen"></a>
### GestorConsultarSeguimientoBolsines.ComisionResumen «record»

`com.utn.bolsines.gestor` · record · [GestorConsultarSeguimientoBolsines.java:830](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L830)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `codigo` | `String` | [L830](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L830) |
| - | `nombre` | `String` | [L830](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L830) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `codigo` | — | `String` | [L830](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L830) *(record)* |
| + | `nombre` | — | `String` | [L830](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L830) *(record)* |

<a id="gestorconsultarseguimientobolsines-bolsinresumen"></a>
### GestorConsultarSeguimientoBolsines.BolsinResumen «record»

`com.utn.bolsines.gestor` · record · [GestorConsultarSeguimientoBolsines.java:834](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L834)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `numeroBolsin` | `int` | [L834](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L834) |
| - | `numeroPrecinto` | `String` | [L834](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L834) |
| - | `cmOrigen` | `ComisionResumen` | [L834](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L834) |
| - | `cmDestino` | `ComisionResumen` | [L835](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L835) |
| - | `estado` | `String` | [L835](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L835) |
| - | `fechaHoraUltimoCambio` | `LocalDateTime` | [L835](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L835) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `numeroBolsin` | — | `int` | [L834](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L834) *(record)* |
| + | `numeroPrecinto` | — | `String` | [L834](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L834) *(record)* |
| + | `cmOrigen` | — | `ComisionResumen` | [L834](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L834) *(record)* |
| + | `cmDestino` | — | `ComisionResumen` | [L835](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L835) *(record)* |
| + | `estado` | — | `String` | [L835](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L835) *(record)* |
| + | `fechaHoraUltimoCambio` | — | `LocalDateTime` | [L835](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L835) *(record)* |

<a id="gestorconsultarseguimientobolsines-filtrosaplicados"></a>
### GestorConsultarSeguimientoBolsines.FiltrosAplicados «record»

`com.utn.bolsines.gestor` · record · [GestorConsultarSeguimientoBolsines.java:839](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L839)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `precinto` | `String` | [L839](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L839) |
| - | `cmDestino` | `String` | [L839](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L839) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `precinto` | — | `String` | [L839](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L839) *(record)* |
| + | `cmDestino` | — | `String` | [L839](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L839) *(record)* |

<a id="gestorconsultarseguimientobolsines-resultadoconsulta"></a>
### GestorConsultarSeguimientoBolsines.ResultadoConsulta «record»

`com.utn.bolsines.gestor` · record · [GestorConsultarSeguimientoBolsines.java:847](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L847)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `cm` | `ComisionResumen` | [L847](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L847) |
| - | `total` | `int` | [L847](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L847) |
| - | `mostrados` | `int` | [L847](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L847) |
| - | `filtros` | `FiltrosAplicados` | [L848](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L848) |
| - | `comisionesDestino` | `List<ComisionResumen>` | [L848](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L848) |
| - | `bolsines` | `List<BolsinResumen>` | [L849](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L849) |
| - | `ubicaciones` | `ResultadoUbicaciones` | [L849](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L849) |
| - | `mensaje` | `String` | [L850](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L850) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `cm` | — | `ComisionResumen` | [L847](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L847) *(record)* |
| + | `total` | — | `int` | [L847](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L847) *(record)* |
| + | `mostrados` | — | `int` | [L847](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L847) *(record)* |
| + | `filtros` | — | `FiltrosAplicados` | [L848](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L848) *(record)* |
| + | `comisionesDestino` | — | `List<ComisionResumen>` | [L848](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L848) *(record)* |
| + | `bolsines` | — | `List<BolsinResumen>` | [L849](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L849) *(record)* |
| + | `ubicaciones` | — | `ResultadoUbicaciones` | [L849](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L849) *(record)* |
| + | `mensaje` | — | `String` | [L850](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L850) *(record)* |

<a id="gestorconsultarseguimientobolsines-sinubicacionresumen"></a>
### GestorConsultarSeguimientoBolsines.SinUbicacionResumen «record»

`com.utn.bolsines.gestor` · record · [GestorConsultarSeguimientoBolsines.java:857](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L857)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `numeroBolsin` | `int` | [L857](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L857) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `numeroBolsin` | — | `int` | [L857](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L857) *(record)* |

<a id="gestorconsultarseguimientobolsines-resultadoubicaciones"></a>
### GestorConsultarSeguimientoBolsines.ResultadoUbicaciones «record»

`com.utn.bolsines.gestor` · record · [GestorConsultarSeguimientoBolsines.java:861](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L861)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `ubicaciones` | `List<InterfazGoogleMaps.Ubicacion>` | [L861](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L861) |
| - | `sinUbicacion` | `List<SinUbicacionResumen>` | [L862](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L862) |
| - | `mapa` | `InterfazGoogleMaps.Mapa` | [L863](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L863) |
| - | `mensaje` | `String` | [L863](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L863) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `ubicaciones` | — | `List<InterfazGoogleMaps.Ubicacion>` | [L861](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L861) *(record)* |
| + | `sinUbicacion` | — | `List<SinUbicacionResumen>` | [L862](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L862) *(record)* |
| + | `mapa` | — | `InterfazGoogleMaps.Mapa` | [L863](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L863) *(record)* |
| + | `mensaje` | — | `String` | [L863](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L863) *(record)* |

<a id="gestorconsultarseguimientobolsines-resultadonotificacion"></a>
### GestorConsultarSeguimientoBolsines.ResultadoNotificacion «record»

`com.utn.bolsines.gestor` · record · [GestorConsultarSeguimientoBolsines.java:867](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L867)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `destinatario` | `String` | [L867](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L867) |
| - | `numeroBolsin` | `int` | [L867](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L867) |
| - | `fechaHora` | `LocalDateTime` | [L867](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L867) |
| - | `mensaje` | `String` | [L868](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L868) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `destinatario` | — | `String` | [L867](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L867) *(record)* |
| + | `numeroBolsin` | — | `int` | [L867](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L867) *(record)* |
| + | `fechaHora` | — | `LocalDateTime` | [L867](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L867) *(record)* |
| + | `mensaje` | — | `String` | [L868](../backend/src/main/java/com/utn/bolsines/gestor/GestorConsultarSeguimientoBolsines.java#L868) *(record)* |

<a id="iadaptadorgps"></a>
### IAdaptadorGPS «Interface»

`com.utn.bolsines.patrones` · interface · [IAdaptadorGPS.java:12](../backend/src/main/java/com/utn/bolsines/patrones/IAdaptadorGPS.java#L12)

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `obtenerDatosLocalizacion` | `nroBolsines: int[]` | `String[][]` | [L15](../backend/src/main/java/com/utn/bolsines/patrones/IAdaptadorGPS.java#L15) |
| + | `solicitarDatosUbicacionBolsin` | `nroBolsines: int[]` | `void` | [L18](../backend/src/main/java/com/utn/bolsines/patrones/IAdaptadorGPS.java#L18) |
| + | `adaptarDatosUbicacion` | — | `void` | [L21](../backend/src/main/java/com/utn/bolsines/patrones/IAdaptadorGPS.java#L21) |

<a id="adaptadorxtr4500l"></a>
### AdaptadorXTR4500L «Adapter»

`com.utn.bolsines.patrones` · class · [AdaptadorXTR4500L.java:25](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorXTR4500L.java#L25) · `implements IAdaptadorGPS`

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `apiKey` | `String` | [L30](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorXTR4500L.java#L30) |
| - | `codigoCMOrigen` | `String` | [L31](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorXTR4500L.java#L31) |
| - | `nroBolsines` | `int[]` | [L32](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorXTR4500L.java#L32) |
| - | `respuestaServicio` | `String` | [L33](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorXTR4500L.java#L33) |
| - | `datosAdaptados` | `String[][]` | [L34](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorXTR4500L.java#L34) |
| - | `servicioModeloXTR4500L` | `ServicioModeloXTR4500L` | [L35](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorXTR4500L.java#L35) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `AdaptadorXTR4500L` | `apiKey: String`, `codigoCMOrigen: String` | *(constructor)* | [L37](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorXTR4500L.java#L37) |
| + | `obtenerDatosLocalizacion` | `nroBolsines: int[]` | `String[][]` | [L43](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorXTR4500L.java#L43) |
| + | `solicitarDatosUbicacionBolsin` | `nroBolsines: int[]` | `void` | [L57](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorXTR4500L.java#L57) |
| + | `adaptarDatosUbicacion` | — | `void` | [L109](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorXTR4500L.java#L109) |
| ~ | `nroBolsines` | — | `int[]` | [L126](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorXTR4500L.java#L126) |
| ~ | `codigoCMOrigen` | — | `String` | [L131](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorXTR4500L.java#L131) |
| - | `primerItem` *(static)* | `respuesta: String` | `JsonNode` | [L135](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorXTR4500L.java#L135) |
| - | `texto` *(static)* | `nodo: JsonNode`, `campo: String` | `String` | [L144](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorXTR4500L.java#L144) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| - | `LOG` | `Logger` | [L27](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorXTR4500L.java#L27) |
| - | `JSON` | `ObjectMapper` | [L28](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorXTR4500L.java#L28) |

</details>

<a id="adaptadornavtrackqx7a"></a>
### AdaptadorNavTrackQX7A «Adapter»

`com.utn.bolsines.patrones` · class · [AdaptadorNavTrackQX7A.java:24](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorNavTrackQX7A.java#L24) · `implements IAdaptadorGPS`

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `apiKey` | `String` | [L28](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorNavTrackQX7A.java#L28) |
| - | `codigoCMDestino` | `String[]` | [L29](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorNavTrackQX7A.java#L29) |
| - | `nroBolsines` | `int[]` | [L30](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorNavTrackQX7A.java#L30) |
| - | `respuestaServicio` | `String` | [L31](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorNavTrackQX7A.java#L31) |
| - | `datosAdaptados` | `String[][]` | [L32](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorNavTrackQX7A.java#L32) |
| - | `servicioModeloNavTrackQX7A` | `ServicioModeloNavTrackQX7A` | [L33](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorNavTrackQX7A.java#L33) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `AdaptadorNavTrackQX7A` | `apiKey: String`, `codigoCMDestino: String[]` | *(constructor)* | [L40](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorNavTrackQX7A.java#L40) |
| + | `obtenerDatosLocalizacion` | `nroBolsines: int[]` | `String[][]` | [L46](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorNavTrackQX7A.java#L46) |
| + | `solicitarDatosUbicacionBolsin` | `nroBolsines: int[]` | `void` | [L59](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorNavTrackQX7A.java#L59) |
| + | `adaptarDatosUbicacion` | — | `void` | [L126](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorNavTrackQX7A.java#L126) |
| ~ | `nroBolsines` | — | `int[]` | [L145](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorNavTrackQX7A.java#L145) |
| ~ | `codigoCMDestino` | — | `String[]` | [L150](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorNavTrackQX7A.java#L150) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| - | `LOG` | `Logger` | [L26](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorNavTrackQX7A.java#L26) |

</details>

<a id="adaptadorgeopulsemtr900"></a>
### AdaptadorGeoPulseMTR900 «Adapter»

`com.utn.bolsines.patrones` · class · [AdaptadorGeoPulseMTR900.java:20](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorGeoPulseMTR900.java#L20) · `implements IAdaptadorGPS`

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `apiKey` | `String` | [L24](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorGeoPulseMTR900.java#L24) |
| - | `nroBolsines` | `int[]` | [L25](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorGeoPulseMTR900.java#L25) |
| - | `respuestaServicio` | `String[][]` | [L26](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorGeoPulseMTR900.java#L26) |
| - | `datosAdaptados` | `String[][]` | [L27](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorGeoPulseMTR900.java#L27) |
| - | `servicioModeloGeoPulseMTR900` | `ServicioModeloGeoPulseMTR900` | [L28](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorGeoPulseMTR900.java#L28) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `AdaptadorGeoPulseMTR900` | `apiKey: String` | *(constructor)* | [L30](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorGeoPulseMTR900.java#L30) |
| + | `obtenerDatosLocalizacion` | `nroBolsines: int[]` | `String[][]` | [L35](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorGeoPulseMTR900.java#L35) |
| + | `solicitarDatosUbicacionBolsin` | `nroBolsines: int[]` | `void` | [L44](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorGeoPulseMTR900.java#L44) |
| + | `adaptarDatosUbicacion` | — | `void` | [L96](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorGeoPulseMTR900.java#L96) |
| ~ | `nroBolsines` | — | `int[]` | [L112](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorGeoPulseMTR900.java#L112) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| - | `LOG` | `Logger` | [L22](../backend/src/main/java/com/utn/bolsines/patrones/AdaptadorGeoPulseMTR900.java#L22) |

</details>

<a id="serviciomodeloxtr4500l"></a>
### ServicioModeloXTR4500L

`com.utn.bolsines.servicio` · class · [ServicioModeloXTR4500L.java:11](../backend/src/main/java/com/utn/bolsines/servicio/ServicioModeloXTR4500L.java#L11)

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `getBolsinLocation` | `apiKey: String`, `nroBolsin: int`, `codigoCMOrigen: String` | `String` | [L22](../backend/src/main/java/com/utn/bolsines/servicio/ServicioModeloXTR4500L.java#L22) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| + | `RUTA` | `String` | [L14](../backend/src/main/java/com/utn/bolsines/servicio/ServicioModeloXTR4500L.java#L14) |

</details>

<a id="serviciomodelonavtrackqx7a"></a>
### ServicioModeloNavTrackQX7A

`com.utn.bolsines.servicio` · class · [ServicioModeloNavTrackQX7A.java:11](../backend/src/main/java/com/utn/bolsines/servicio/ServicioModeloNavTrackQX7A.java#L11)

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `retrieveTrackingData` | `apiKey: String`, `nroBolsin: int`, `codigoCMDestino: String` | `String` | [L22](../backend/src/main/java/com/utn/bolsines/servicio/ServicioModeloNavTrackQX7A.java#L22) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| + | `RUTA` | `String` | [L14](../backend/src/main/java/com/utn/bolsines/servicio/ServicioModeloNavTrackQX7A.java#L14) |

</details>

<a id="serviciomodelogeopulsemtr900"></a>
### ServicioModeloGeoPulseMTR900

`com.utn.bolsines.servicio` · class · [ServicioModeloGeoPulseMTR900.java:15](../backend/src/main/java/com/utn/bolsines/servicio/ServicioModeloGeoPulseMTR900.java#L15)

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `fetchCargoPositions` | `apiKey: String`, `nroBolsin: int` | `String[][]` | [L28](../backend/src/main/java/com/utn/bolsines/servicio/ServicioModeloGeoPulseMTR900.java#L28) |
| - | `aMatriz` *(static)* | `cuerpo: String` | `String[][]` | [L32](../backend/src/main/java/com/utn/bolsines/servicio/ServicioModeloGeoPulseMTR900.java#L32) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| + | `RUTA` | `String` | [L18](../backend/src/main/java/com/utn/bolsines/servicio/ServicioModeloGeoPulseMTR900.java#L18) |
| - | `JSON` | `ObjectMapper` | [L20](../backend/src/main/java/com/utn/bolsines/servicio/ServicioModeloGeoPulseMTR900.java#L20) |

</details>

<a id="interfazgooglemaps"></a>
### InterfazGoogleMaps «Interface»

`com.utn.bolsines.servicio` · interface · [InterfazGoogleMaps.java:15](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L15)

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `obtenerMapa` | `ubicaciones: List<Ubicacion>` | `Mapa` | [L26](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L26) |

<a id="interfazgooglemaps-ubicacion"></a>
### InterfazGoogleMaps.Ubicacion «record»

`com.utn.bolsines.servicio` · record · [InterfazGoogleMaps.java:33](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L33)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `numeroBolsin` | `int` | [L33](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L33) |
| - | `latitud` | `double` | [L33](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L33) |
| - | `longitud` | `double` | [L33](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L33) |
| - | `fechaHoraActualizacion` | `LocalDateTime` | [L33](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L33) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `numeroBolsin` | — | `int` | [L33](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L33) *(record)* |
| + | `latitud` | — | `double` | [L33](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L33) *(record)* |
| + | `longitud` | — | `double` | [L33](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L33) *(record)* |
| + | `fechaHoraActualizacion` | — | `LocalDateTime` | [L33](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L33) *(record)* |

<a id="interfazgooglemaps-mapa"></a>
### InterfazGoogleMaps.Mapa «record»

`com.utn.bolsines.servicio` · record · [InterfazGoogleMaps.java:43](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L43)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `centro` | `Centro` | [L43](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L43) |
| - | `zoom` | `int` | [L43](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L43) |
| - | `marcadores` | `List<Marcador>` | [L43](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L43) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `centro` | — | `Centro` | [L43](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L43) *(record)* |
| + | `zoom` | — | `int` | [L43](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L43) *(record)* |
| + | `marcadores` | — | `List<Marcador>` | [L43](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L43) *(record)* |

<a id="interfazgooglemaps-centro"></a>
### InterfazGoogleMaps.Centro «record»

`com.utn.bolsines.servicio` · record · [InterfazGoogleMaps.java:56](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L56)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `latitud` | `double` | [L56](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L56) |
| - | `longitud` | `double` | [L56](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L56) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `latitud` | — | `double` | [L56](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L56) *(record)* |
| + | `longitud` | — | `double` | [L56](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L56) *(record)* |

<a id="interfazgooglemaps-marcador"></a>
### InterfazGoogleMaps.Marcador «record»

`com.utn.bolsines.servicio` · record · [InterfazGoogleMaps.java:66](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L66)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `numeroBolsin` | `int` | [L66](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L66) |
| - | `latitud` | `double` | [L66](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L66) |
| - | `longitud` | `double` | [L66](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L66) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `numeroBolsin` | — | `int` | [L66](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L66) *(record)* |
| + | `latitud` | — | `double` | [L66](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L66) *(record)* |
| + | `longitud` | — | `double` | [L66](../backend/src/main/java/com/utn/bolsines/servicio/InterfazGoogleMaps.java#L66) *(record)* |

<a id="interfazcunotificarubicacionbolsin"></a>
### InterfazCUNotificarUbicacionBolsin «Interface»

`com.utn.bolsines.servicio` · interface · [InterfazCUNotificarUbicacionBolsin.java:20](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L20)

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `enviarCorreo` | `datos: DatosNotificacion` | `void` | [L31](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L31) |

<a id="interfazcunotificarubicacionbolsin-datosnotificacion"></a>
### InterfazCUNotificarUbicacionBolsin.DatosNotificacion «record»

`com.utn.bolsines.servicio` · record · [InterfazCUNotificarUbicacionBolsin.java:47](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L47)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `destinatario` | `String` | [L47](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L47) |
| - | `numeroBolsin` | `int` | [L47](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L47) |
| - | `numeroPrecinto` | `String` | [L47](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L47) |
| - | `nombreCMOrigen` | `String` | [L48](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L48) |
| - | `nombreCMDestino` | `String` | [L48](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L48) |
| - | `latitud` | `double` | [L49](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L49) |
| - | `longitud` | `double` | [L49](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L49) |
| - | `fechaHoraActualizacion` | `LocalDateTime` | [L50](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L50) |
| - | `fechaHoraNotificacion` | `LocalDateTime` | [L50](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L50) |
| - | `documentacion` | `List<DocumentoResumen>` | [L51](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L51) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `destinatario` | — | `String` | [L47](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L47) *(record)* |
| + | `numeroBolsin` | — | `int` | [L47](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L47) *(record)* |
| + | `numeroPrecinto` | — | `String` | [L47](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L47) *(record)* |
| + | `nombreCMOrigen` | — | `String` | [L48](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L48) *(record)* |
| + | `nombreCMDestino` | — | `String` | [L48](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L48) *(record)* |
| + | `latitud` | — | `double` | [L49](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L49) *(record)* |
| + | `longitud` | — | `double` | [L49](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L49) *(record)* |
| + | `fechaHoraActualizacion` | — | `LocalDateTime` | [L50](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L50) *(record)* |
| + | `fechaHoraNotificacion` | — | `LocalDateTime` | [L50](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L50) *(record)* |
| + | `documentacion` | — | `List<DocumentoResumen>` | [L51](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L51) *(record)* |

<a id="interfazcunotificarubicacionbolsin-documentoresumen"></a>
### InterfazCUNotificarUbicacionBolsin.DocumentoResumen «record»

`com.utn.bolsines.servicio` · record · [InterfazCUNotificarUbicacionBolsin.java:64](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L64)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `tipo` | `String` | [L64](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L64) |
| - | `numero` | `String` | [L64](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L64) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `tipo` | — | `String` | [L64](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L64) *(record)* |
| + | `numero` | — | `String` | [L64](../backend/src/main/java/com/utn/bolsines/servicio/InterfazCUNotificarUbicacionBolsin.java#L64) *(record)* |

<a id="sesion"></a>
### Sesion «Entity»

`com.utn.bolsines.modelo` · class · [Sesion.java:28](../backend/src/main/java/com/utn/bolsines/modelo/Sesion.java#L28)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `id` | `String` | [L32](../backend/src/main/java/com/utn/bolsines/modelo/Sesion.java#L32) |
| - | `fechaHoraInicio` | `LocalDateTime` | [L35](../backend/src/main/java/com/utn/bolsines/modelo/Sesion.java#L35) |
| - | `fechaHoraFin` | `LocalDateTime` | [L37](../backend/src/main/java/com/utn/bolsines/modelo/Sesion.java#L37) |
| - | `usuario` | `Usuario` | [L41](../backend/src/main/java/com/utn/bolsines/modelo/Sesion.java#L41) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `Sesion` | `usuario: Usuario`, `fechaHoraInicio: LocalDateTime` | *(constructor)* | [L49](../backend/src/main/java/com/utn/bolsines/modelo/Sesion.java#L49) |
| + | `Sesion` | — | *(constructor)* | [L28](../backend/src/main/java/com/utn/bolsines/modelo/Sesion.java#L28) *(Lombok)* |
| + | `getUsuarioLogueado` | — | `Usuario` | [L62](../backend/src/main/java/com/utn/bolsines/modelo/Sesion.java#L62) |
| + | `cerrar` | `fechaHoraFin: LocalDateTime` | `void` | [L67](../backend/src/main/java/com/utn/bolsines/modelo/Sesion.java#L67) |
| + | `getId` | — | `String` | [L32](../backend/src/main/java/com/utn/bolsines/modelo/Sesion.java#L32) *(Lombok)* |
| + | `getFechaHoraInicio` | — | `LocalDateTime` | [L35](../backend/src/main/java/com/utn/bolsines/modelo/Sesion.java#L35) *(Lombok)* |
| + | `getFechaHoraFin` | — | `LocalDateTime` | [L37](../backend/src/main/java/com/utn/bolsines/modelo/Sesion.java#L37) *(Lombok)* |
| + | `getUsuario` | — | `Usuario` | [L41](../backend/src/main/java/com/utn/bolsines/modelo/Sesion.java#L41) *(Lombok)* |

<a id="usuario"></a>
### Usuario «Entity»

`com.utn.bolsines.modelo` · class · [Usuario.java:29](../backend/src/main/java/com/utn/bolsines/modelo/Usuario.java#L29)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `id` | `Long` | [L33](../backend/src/main/java/com/utn/bolsines/modelo/Usuario.java#L33) |
| - | `nombre` | `String` | [L36](../backend/src/main/java/com/utn/bolsines/modelo/Usuario.java#L36) |
| - | `password` | `String` | [L41](../backend/src/main/java/com/utn/bolsines/modelo/Usuario.java#L41) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `Usuario` | `nombre: String`, `password: String` | *(constructor)* | [L44](../backend/src/main/java/com/utn/bolsines/modelo/Usuario.java#L44) |
| + | `Usuario` | — | *(constructor)* | [L29](../backend/src/main/java/com/utn/bolsines/modelo/Usuario.java#L29) *(Lombok)* |
| + | `getId` | — | `Long` | [L33](../backend/src/main/java/com/utn/bolsines/modelo/Usuario.java#L33) *(Lombok)* |
| + | `setId` | `id: Long` | `void` | [L33](../backend/src/main/java/com/utn/bolsines/modelo/Usuario.java#L33) *(Lombok)* |
| + | `getNombre` | — | `String` | [L36](../backend/src/main/java/com/utn/bolsines/modelo/Usuario.java#L36) *(Lombok)* |
| + | `setNombre` | `nombre: String` | `void` | [L36](../backend/src/main/java/com/utn/bolsines/modelo/Usuario.java#L36) *(Lombok)* |
| + | `getPassword` | — | `String` | [L41](../backend/src/main/java/com/utn/bolsines/modelo/Usuario.java#L41) *(Lombok)* |
| + | `setPassword` | `password: String` | `void` | [L41](../backend/src/main/java/com/utn/bolsines/modelo/Usuario.java#L41) *(Lombok)* |

<a id="empleado"></a>
### Empleado «Entity»

`com.utn.bolsines.modelo` · class · [Empleado.java:29](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L29)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `id` | `Long` | [L33](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L33) |
| - | `apellido` | `String` | [L35](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L35) |
| - | `email` | `String` | [L37](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L37) |
| - | `nombre` | `String` | [L39](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L39) |
| - | `rol` | `Rol` | [L43](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L43) |
| - | `usuario` | `Usuario` | [L47](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L47) |
| - | `asignadoA` | `ComisionMedica` | [L51](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L51) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `Empleado` | `nombre: String`, `apellido: String`, `email: String`, `rol: Rol`, `usuario: Usuario`, `asignadoA: ComisionMedica` | *(constructor)* | [L53](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L53) |
| + | `Empleado` | — | *(constructor)* | [L29](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L29) *(Lombok)* |
| + | `getEmail` | — | `String` | [L63](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L63) |
| + | `sosGCM` | — | `boolean` | [L68](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L68) |
| + | `obtenerNombreCM` | — | `DatosCM` | [L79](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L79) |
| + | `esTuUsuario` | `usuario: Usuario` | `boolean` | [L88](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L88) |
| + | `esTuUsuario` | `nombreUsuario: String` | `boolean` | [L93](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L93) |
| + | `esTuCM` | `comisionMedica: ComisionMedica` | `boolean` | [L98](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L98) |
| + | `getId` | — | `Long` | [L33](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L33) *(Lombok)* |
| + | `setId` | `id: Long` | `void` | [L33](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L33) *(Lombok)* |
| + | `getApellido` | — | `String` | [L35](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L35) *(Lombok)* |
| + | `setApellido` | `apellido: String` | `void` | [L35](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L35) *(Lombok)* |
| + | `setEmail` | `email: String` | `void` | [L37](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L37) *(Lombok)* |
| + | `getNombre` | — | `String` | [L39](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L39) *(Lombok)* |
| + | `setNombre` | `nombre: String` | `void` | [L39](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L39) *(Lombok)* |
| + | `getRol` | — | `Rol` | [L43](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L43) *(Lombok)* |
| + | `setRol` | `rol: Rol` | `void` | [L43](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L43) *(Lombok)* |
| + | `getUsuario` | — | `Usuario` | [L47](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L47) *(Lombok)* |
| + | `setUsuario` | `usuario: Usuario` | `void` | [L47](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L47) *(Lombok)* |
| + | `getAsignadoA` | — | `ComisionMedica` | [L51](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L51) *(Lombok)* |
| + | `setAsignadoA` | `asignadoA: ComisionMedica` | `void` | [L51](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L51) *(Lombok)* |

<a id="empleado-datoscm"></a>
### Empleado.DatosCM «record»

`com.utn.bolsines.modelo` · record · [Empleado.java:84](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L84)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `nombre` | `String` | [L84](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L84) |
| - | `codigo` | `String` | [L84](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L84) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `nombre` | — | `String` | [L84](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L84) *(record)* |
| + | `codigo` | — | `String` | [L84](../backend/src/main/java/com/utn/bolsines/modelo/Empleado.java#L84) *(record)* |

<a id="rol"></a>
### Rol «Entity»

`com.utn.bolsines.modelo` · class · [Rol.java:23](../backend/src/main/java/com/utn/bolsines/modelo/Rol.java#L23)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `id` | `Long` | [L38](../backend/src/main/java/com/utn/bolsines/modelo/Rol.java#L38) |
| - | `nombre` | `String` | [L41](../backend/src/main/java/com/utn/bolsines/modelo/Rol.java#L41) |
| - | `descripcion` | `String` | [L43](../backend/src/main/java/com/utn/bolsines/modelo/Rol.java#L43) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `Rol` | `nombre: String`, `descripcion: String` | *(constructor)* | [L45](../backend/src/main/java/com/utn/bolsines/modelo/Rol.java#L45) |
| + | `Rol` | — | *(constructor)* | [L23](../backend/src/main/java/com/utn/bolsines/modelo/Rol.java#L23) *(Lombok)* |
| + | `esGCM` | — | `boolean` | [L51](../backend/src/main/java/com/utn/bolsines/modelo/Rol.java#L51) |
| + | `getId` | — | `Long` | [L38](../backend/src/main/java/com/utn/bolsines/modelo/Rol.java#L38) *(Lombok)* |
| + | `setId` | `id: Long` | `void` | [L38](../backend/src/main/java/com/utn/bolsines/modelo/Rol.java#L38) *(Lombok)* |
| + | `getNombre` | — | `String` | [L41](../backend/src/main/java/com/utn/bolsines/modelo/Rol.java#L41) *(Lombok)* |
| + | `setNombre` | `nombre: String` | `void` | [L41](../backend/src/main/java/com/utn/bolsines/modelo/Rol.java#L41) *(Lombok)* |
| + | `getDescripcion` | — | `String` | [L43](../backend/src/main/java/com/utn/bolsines/modelo/Rol.java#L43) *(Lombok)* |
| + | `setDescripcion` | `descripcion: String` | `void` | [L43](../backend/src/main/java/com/utn/bolsines/modelo/Rol.java#L43) *(Lombok)* |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| + | `EB` | `String` | [L32](../backend/src/main/java/com/utn/bolsines/modelo/Rol.java#L32) |
| + | `GCM` | `String` | [L34](../backend/src/main/java/com/utn/bolsines/modelo/Rol.java#L34) |

</details>

<a id="comisionmedica"></a>
### ComisionMedica «Entity»

`com.utn.bolsines.modelo` · class · [ComisionMedica.java:26](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L26)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `id` | `Long` | [L30](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L30) |
| - | `codigo` | `String` | [L33](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L33) |
| - | `direccion` | `String` | [L35](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L35) |
| - | `correoElectronico` | `String` | [L37](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L37) |
| - | `nombre` | `String` | [L40](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L40) |
| - | `telefono` | `String` | [L42](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L42) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `ComisionMedica` | `codigo: String`, `nombre: String`, `direccion: String`, `telefono: String`, `correoElectronico: String` | *(constructor)* | [L44](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L44) |
| + | `ComisionMedica` | — | *(constructor)* | [L26](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L26) *(Lombok)* |
| + | `getNombre` | — | `String` | [L53](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L53) |
| + | `esTuNombre` | `nombre: String` | `boolean` | [L58](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L58) |
| + | `getCodigo` | — | `String` | [L63](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L63) |
| + | `getId` | — | `Long` | [L30](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L30) *(Lombok)* |
| + | `setId` | `id: Long` | `void` | [L30](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L30) *(Lombok)* |
| + | `setCodigo` | `codigo: String` | `void` | [L33](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L33) *(Lombok)* |
| + | `getDireccion` | — | `String` | [L35](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L35) *(Lombok)* |
| + | `setDireccion` | `direccion: String` | `void` | [L35](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L35) *(Lombok)* |
| + | `getCorreoElectronico` | — | `String` | [L37](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L37) *(Lombok)* |
| + | `setCorreoElectronico` | `correoElectronico: String` | `void` | [L37](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L37) *(Lombok)* |
| + | `setNombre` | `nombre: String` | `void` | [L40](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L40) *(Lombok)* |
| + | `getTelefono` | — | `String` | [L42](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L42) *(Lombok)* |
| + | `setTelefono` | `telefono: String` | `void` | [L42](../backend/src/main/java/com/utn/bolsines/modelo/ComisionMedica.java#L42) *(Lombok)* |

<a id="bolsin"></a>
### Bolsin «Entity»

`com.utn.bolsines.modelo` · class · [Bolsin.java:51](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L51)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `id` | `Long` | [L55](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L55) |
| - | `fecha` | `LocalDate` | [L57](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L57) |
| - | `numeroBolsin` | `int` | [L60](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L60) |
| - | `numeroPrecinto` | `Integer` | [L62](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L62) |
| - | `peso` | `float` | [L64](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L64) |
| - | `origen` | `ComisionMedica` | [L68](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L68) |
| - | `destino` | `ComisionMedica` | [L72](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L72) |
| - | `cambioEstado` | `List<CambioEstadoBolsin>` | [L81](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L81) |
| - | `remitos` | `List<Remito>` | [L84](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L84) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `Bolsin` | `numeroBolsin: int`, `fecha: LocalDate`, `peso: float`, `origen: ComisionMedica`, `destino: ComisionMedica`, `estadoRepository: EstadoRepository`, `responsableCE: Empleado`, `fechaHoraInicio: LocalDateTime` | *(constructor)* | [L94](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L94) |
| + | `Bolsin` | — | *(constructor)* | [L51](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L51) *(Lombok)* |
| - | `resolverEstadoCreado` *(static)* | `estadoRepository: EstadoRepository` | `Estado` | [L121](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L121) |
| + | `obtenerBolsinXCMOrigen` | `nombreCM: String` | `boolean` | [L135](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L135) |
| + | `buscarCambioEstadoActual` | `cambios: List<CambioEstadoBolsin>` | `CambioEstadoBolsin` | [L144](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L144) |
| + | `obtenerBolsinesEnviado` | — | `boolean` | [L161](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L161) |
| + | `obtenerCMDestino` | — | `ComisionMedica` | [L167](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L167) |
| + | `obtenerCodigoCMDestino` | — | `String` | [L175](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L175) |
| + | `cerrar` | `numeroPrecinto: Integer`, `estadoCerrado: Estado`, `responsableCE: Empleado`, `fechaHora: LocalDateTime` | `void` | [L180](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L180) |
| + | `reabrir` | `numeroPrecinto: Integer`, `estadoCreado: Estado`, `responsableCE: Empleado`, `fechaHora: LocalDateTime` | `void` | [L190](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L190) |
| + | `enviar` | `estadoEnviado: Estado`, `responsableCE: Empleado`, `fechaHora: LocalDateTime` | `void` | [L204](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L204) |
| + | `recibir` | `estadoRecibido: Estado`, `responsableCE: Empleado`, `fechaHora: LocalDateTime` | `void` | [L214](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L214) |
| + | `darDeBaja` | `estadoDeBaja: Estado`, `responsableCE: Empleado`, `fechaHora: LocalDateTime` | `void` | [L221](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L221) |
| + | `modificarBolsin` | `numeroPrecinto: Integer`, `peso: Float` | `void` | [L237](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L237) |
| - | `registrarCambio` | `destino: Estado`, `responsableCE: Empleado`, `fechaHora: LocalDateTime` | `void` | [L255](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L255) |
| - | `exigirEstadoActual` | `esperado: String`, `accion: String` | `void` | [L275](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L275) |
| - | `nombreEstadoActual` | — | `String` | [L283](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L283) |
| - | `estadoActual` | — | `Estado` | [L291](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L291) |
| - | `exigirPrecinto` | `numeroPrecinto: Integer`, `accion: String` | `void` | [L296](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L296) |
| - | `validarEstadoDestino` | `destino: Estado`, `nombreEsperado: String` | `void` | [L302](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L302) |
| - | `exigirEstadoDestino` | `destino: Estado`, `nombreEsperado: String` | `void` | [L313](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L313) |
| + | `getId` | — | `Long` | [L55](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L55) *(Lombok)* |
| + | `setId` | `id: Long` | `void` | [L55](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L55) *(Lombok)* |
| + | `getFecha` | — | `LocalDate` | [L57](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L57) *(Lombok)* |
| + | `setFecha` | `fecha: LocalDate` | `void` | [L57](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L57) *(Lombok)* |
| + | `getNumeroBolsin` | — | `int` | [L60](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L60) *(Lombok)* |
| + | `setNumeroBolsin` | `numeroBolsin: int` | `void` | [L60](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L60) *(Lombok)* |
| + | `getNumeroPrecinto` | — | `Integer` | [L62](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L62) *(Lombok)* |
| + | `setNumeroPrecinto` | `numeroPrecinto: Integer` | `void` | [L62](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L62) *(Lombok)* |
| + | `getPeso` | — | `float` | [L64](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L64) *(Lombok)* |
| + | `setPeso` | `peso: float` | `void` | [L64](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L64) *(Lombok)* |
| + | `getOrigen` | — | `ComisionMedica` | [L68](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L68) *(Lombok)* |
| + | `setOrigen` | `origen: ComisionMedica` | `void` | [L68](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L68) *(Lombok)* |
| + | `getDestino` | — | `ComisionMedica` | [L72](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L72) *(Lombok)* |
| + | `setDestino` | `destino: ComisionMedica` | `void` | [L72](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L72) *(Lombok)* |
| + | `getCambioEstado` | — | `List<CambioEstadoBolsin>` | [L81](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L81) *(Lombok)* |
| + | `setCambioEstado` | `cambioEstado: List<CambioEstadoBolsin>` | `void` | [L81](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L81) *(Lombok)* |
| + | `getRemitos` | — | `List<Remito>` | [L84](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L84) *(Lombok)* |
| + | `setRemitos` | `remitos: List<Remito>` | `void` | [L84](../backend/src/main/java/com/utn/bolsines/modelo/Bolsin.java#L84) *(Lombok)* |

<a id="remito"></a>
### Remito «Entity»

`com.utn.bolsines.modelo` · class · [Remito.java:41](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L41)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `id` | `Long` | [L45](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L45) |
| - | `fecha` | `LocalDate` | [L47](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L47) |
| - | `numero` | `String` | [L50](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L50) |
| - | `estado` | `Estado` | [L54](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L54) |
| - | `bolsin` | `Bolsin` | [L58](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L58) |
| - | `detalles` | `List<DetalleRemito>` | [L61](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L61) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `Remito` | `numero: String`, `fecha: LocalDate`, `estadoRepository: EstadoRepository` | *(constructor)* | [L70](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L70) |
| + | `Remito` | — | *(constructor)* | [L41](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L41) *(Lombok)* |
| - | `resolverEstadoCreado` *(static)* | `estadoRepository: EstadoRepository` | `Estado` | [L83](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L83) |
| + | `agregarABolsin` | `bolsin: Bolsin`, `estadoEnBolsinSaliente: Estado` | `void` | [L93](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L93) |
| + | `quitarDeBolsin` | `estadoCreado: Estado` | `void` | [L105](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L105) |
| + | `enviarBolsin` | `estadoEnBolsinEnviado: Estado` | `void` | [L117](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L117) |
| + | `recibirYAceptar` | `estadoRecibidoYAceptado: Estado` | `void` | [L127](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L127) |
| + | `recibirYAceptarParcialmente` | `estadoRecibidoYAceptadoParcial: Estado` | `void` | [L134](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L134) |
| + | `recibirYRechazar` | `estadoRecibidoYRechazado: Estado` | `void` | [L149](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L149) |
| + | `cancelar` | `estadoCancelado: Estado` | `void` | [L156](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L156) |
| - | `exigirEstadoActual` | `esperado: String`, `accion: String` | `void` | [L165](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L165) |
| - | `validarEstadoDestino` | `destino: Estado`, `nombreEsperado: String` | `void` | [L173](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L173) |
| + | `getId` | — | `Long` | [L45](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L45) *(Lombok)* |
| + | `setId` | `id: Long` | `void` | [L45](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L45) *(Lombok)* |
| + | `getFecha` | — | `LocalDate` | [L47](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L47) *(Lombok)* |
| + | `setFecha` | `fecha: LocalDate` | `void` | [L47](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L47) *(Lombok)* |
| + | `getNumero` | — | `String` | [L50](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L50) *(Lombok)* |
| + | `setNumero` | `numero: String` | `void` | [L50](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L50) *(Lombok)* |
| + | `getEstado` | — | `Estado` | [L54](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L54) *(Lombok)* |
| + | `setEstado` | `estado: Estado` | `void` | [L54](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L54) *(Lombok)* |
| + | `getBolsin` | — | `Bolsin` | [L58](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L58) *(Lombok)* |
| + | `setBolsin` | `bolsin: Bolsin` | `void` | [L58](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L58) *(Lombok)* |
| + | `getDetalles` | — | `List<DetalleRemito>` | [L61](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L61) *(Lombok)* |
| + | `setDetalles` | `detalles: List<DetalleRemito>` | `void` | [L61](../backend/src/main/java/com/utn/bolsines/modelo/Remito.java#L61) *(Lombok)* |

<a id="cambioestadobolsin"></a>
### CambioEstadoBolsin «Entity»

`com.utn.bolsines.modelo` · class · [CambioEstadoBolsin.java:34](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L34)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `id` | `Long` | [L38](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L38) |
| - | `fechaHoraInicio` | `LocalDateTime` | [L41](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L41) |
| - | `fechaHoraFin` | `LocalDateTime` | [L43](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L43) |
| - | `estado` | `Estado` | [L47](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L47) |
| - | `responsableCE` | `Empleado` | [L51](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L51) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `CambioEstadoBolsin` | `estado: Estado`, `responsableCE: Empleado`, `fechaHoraInicio: LocalDateTime` | *(constructor)* | [L53](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L53) |
| + | `CambioEstadoBolsin` | — | *(constructor)* | [L34](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L34) *(Lombok)* |
| + | `sosActual` | — | `boolean` | [L60](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L60) |
| + | `sosEnviado` | — | `boolean` | [L65](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L65) |
| + | `getId` | — | `Long` | [L38](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L38) *(Lombok)* |
| + | `setId` | `id: Long` | `void` | [L38](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L38) *(Lombok)* |
| + | `getFechaHoraInicio` | — | `LocalDateTime` | [L41](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L41) *(Lombok)* |
| + | `setFechaHoraInicio` | `fechaHoraInicio: LocalDateTime` | `void` | [L41](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L41) *(Lombok)* |
| + | `getFechaHoraFin` | — | `LocalDateTime` | [L43](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L43) *(Lombok)* |
| + | `setFechaHoraFin` | `fechaHoraFin: LocalDateTime` | `void` | [L43](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L43) *(Lombok)* |
| + | `getEstado` | — | `Estado` | [L47](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L47) *(Lombok)* |
| + | `setEstado` | `estado: Estado` | `void` | [L47](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L47) *(Lombok)* |
| + | `getResponsableCE` | — | `Empleado` | [L51](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L51) *(Lombok)* |
| + | `setResponsableCE` | `responsableCE: Empleado` | `void` | [L51](../backend/src/main/java/com/utn/bolsines/modelo/CambioEstadoBolsin.java#L51) *(Lombok)* |

<a id="estado"></a>
### Estado «Entity»

`com.utn.bolsines.modelo` · class · [Estado.java:27](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L27)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `id` | `Long` | [L50](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L50) |
| - | `ambito` | `String` | [L53](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L53) |
| - | `descripcion` | `String` | [L55](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L55) |
| - | `nombre` | `String` | [L58](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L58) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `Estado` | `nombre: String`, `ambito: String`, `descripcion: String` | *(constructor)* | [L60](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L60) |
| + | `Estado` | — | *(constructor)* | [L27](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L27) *(Lombok)* |
| + | `esEnviado` | — | `boolean` | [L67](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L67) |
| + | `getId` | — | `Long` | [L50](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L50) *(Lombok)* |
| + | `setId` | `id: Long` | `void` | [L50](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L50) *(Lombok)* |
| + | `getAmbito` | — | `String` | [L53](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L53) *(Lombok)* |
| + | `setAmbito` | `ambito: String` | `void` | [L53](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L53) *(Lombok)* |
| + | `getDescripcion` | — | `String` | [L55](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L55) *(Lombok)* |
| + | `setDescripcion` | `descripcion: String` | `void` | [L55](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L55) *(Lombok)* |
| + | `getNombre` | — | `String` | [L58](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L58) *(Lombok)* |
| + | `setNombre` | `nombre: String` | `void` | [L58](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L58) *(Lombok)* |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| + | `AMBITO_BOLSIN` | `String` | [L29](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L29) |
| + | `AMBITO_REMITO` | `String` | [L30](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L30) |
| + | `BOLSON_CREADO` | `String` | [L33](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L33) |
| + | `BOLSON_CERRADO` | `String` | [L34](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L34) |
| + | `BOLSON_ENVIADO` | `String` | [L35](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L35) |
| + | `BOLSON_RECIBIDO_EN_CM_DESTINO` | `String` | [L36](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L36) |
| + | `BOLSON_DE_BAJA` | `String` | [L37](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L37) |
| + | `REMITO_CREADO` | `String` | [L40](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L40) |
| + | `REMITO_EN_BOLSON_SALIENTE` | `String` | [L41](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L41) |
| + | `REMITO_EN_BOLSON_ENVIADO` | `String` | [L42](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L42) |
| + | `REMITO_RECIBIDO_ACEPTADO` | `String` | [L43](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L43) |
| + | `REMITO_RECIBIDO_ACEPTADO_PARCIAL` | `String` | [L44](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L44) |
| + | `REMITO_RECIBIDO_RECHAZADO` | `String` | [L45](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L45) |
| + | `REMITO_CANCELADO` | `String` | [L46](../backend/src/main/java/com/utn/bolsines/modelo/Estado.java#L46) |

</details>

## Otras clases (infraestructura)

#### Paquete `com.utn.bolsines`

<a id="bolsinesapplication"></a>
### BolsinesApplication

`com.utn.bolsines` · class · [BolsinesApplication.java:9](../backend/src/main/java/com/utn/bolsines/BolsinesApplication.java#L9)

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `main` *(static)* | `args: String[]` | `void` | [L11](../backend/src/main/java/com/utn/bolsines/BolsinesApplication.java#L11) |

#### Paquete `com.utn.bolsines.api`

<a id="manejadorerroresrest"></a>
### ManejadorErroresRest

`com.utn.bolsines.api` · class · [ManejadorErroresRest.java:23](../backend/src/main/java/com/utn/bolsines/api/ManejadorErroresRest.java#L23)

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `errorDeNegocio` | `error: ErrorDeNegocioException` | `ResponseEntity<ErrorResponse>` | [L30](../backend/src/main/java/com/utn/bolsines/api/ManejadorErroresRest.java#L30) |
| + | `solicitudInvalida` | `error: MethodArgumentNotValidException` | `ResponseEntity<ErrorResponse>` | [L36](../backend/src/main/java/com/utn/bolsines/api/ManejadorErroresRest.java#L36) |
| + | `cuerpoIlegible` | `error: HttpMessageNotReadableException` | `ResponseEntity<ErrorResponse>` | [L46](../backend/src/main/java/com/utn/bolsines/api/ManejadorErroresRest.java#L46) |
| + | `rutaInexistente` | `error: NoResourceFoundException` | `ResponseEntity<ErrorResponse>` | [L54](../backend/src/main/java/com/utn/bolsines/api/ManejadorErroresRest.java#L54) |
| + | `metodoNoPermitido` | `error: HttpRequestMethodNotSupportedException` | `ResponseEntity<ErrorResponse>` | [L61](../backend/src/main/java/com/utn/bolsines/api/ManejadorErroresRest.java#L61) |
| + | `errorInterno` | `error: Exception` | `ResponseEntity<ErrorResponse>` | [L68](../backend/src/main/java/com/utn/bolsines/api/ManejadorErroresRest.java#L68) |
| ~ | `estadoDe` *(static)* | `codigo: String` | `HttpStatus` | [L74](../backend/src/main/java/com/utn/bolsines/api/ManejadorErroresRest.java#L74) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| - | `log` | `Logger` | [L25](../backend/src/main/java/com/utn/bolsines/api/ManejadorErroresRest.java#L25) |
| - | `MENSAJE_INTERNO` | `String` | [L27](../backend/src/main/java/com/utn/bolsines/api/ManejadorErroresRest.java#L27) |

</details>

<a id="sesioncontroller"></a>
### SesionController «Boundary»

`com.utn.bolsines.api` · class · [SesionController.java:24](../backend/src/main/java/com/utn/bolsines/api/SesionController.java#L24)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `gestorSesion` | `GestorSesion` | [L26](../backend/src/main/java/com/utn/bolsines/api/SesionController.java#L26) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `SesionController` | `gestorSesion: GestorSesion` | *(constructor)* | [L28](../backend/src/main/java/com/utn/bolsines/api/SesionController.java#L28) |
| + | `iniciarSesion` | `solicitud: LoginRequest` | `SesionResponse` | [L33](../backend/src/main/java/com/utn/bolsines/api/SesionController.java#L33) |
| + | `obtenerSesionActual` | `sesionId: String` | `SesionResponse` | [L38](../backend/src/main/java/com/utn/bolsines/api/SesionController.java#L38) |
| + | `cerrarSesion` | `sesionId: String` | `void` | [L45](../backend/src/main/java/com/utn/bolsines/api/SesionController.java#L45) |
| - | `aRespuesta` *(static)* | `sesion: SesionAutenticada` | `SesionResponse` | [L50](../backend/src/main/java/com/utn/bolsines/api/SesionController.java#L50) |
| - | `aDto` *(static)* | `comision: ComisionMedicaResultado` | `ComisionMedicaDto` | [L55](../backend/src/main/java/com/utn/bolsines/api/SesionController.java#L55) |

#### Paquete `com.utn.bolsines.api.dto`

<a id="bolsinentransitodto"></a>
### BolsinEnTransitoDto «record»

`com.utn.bolsines.api.dto` · record · [BolsinEnTransitoDto.java:4](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinEnTransitoDto.java#L4)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `numeroBolsin` | `int` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinEnTransitoDto.java#L4) |
| - | `numeroPrecinto` | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinEnTransitoDto.java#L4) |
| - | `cmOrigen` | `ComisionMedicaDto` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinEnTransitoDto.java#L4) |
| - | `cmDestino` | `ComisionMedicaDto` | [L5](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinEnTransitoDto.java#L5) |
| - | `estado` | `String` | [L5](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinEnTransitoDto.java#L5) |
| - | `fechaHoraUltimoCambio` | `String` | [L5](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinEnTransitoDto.java#L5) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `numeroBolsin` | — | `int` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinEnTransitoDto.java#L4) *(record)* |
| + | `numeroPrecinto` | — | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinEnTransitoDto.java#L4) *(record)* |
| + | `cmOrigen` | — | `ComisionMedicaDto` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinEnTransitoDto.java#L4) *(record)* |
| + | `cmDestino` | — | `ComisionMedicaDto` | [L5](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinEnTransitoDto.java#L5) *(record)* |
| + | `estado` | — | `String` | [L5](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinEnTransitoDto.java#L5) *(record)* |
| + | `fechaHoraUltimoCambio` | — | `String` | [L5](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinEnTransitoDto.java#L5) *(record)* |

<a id="bolsinesresponse"></a>
### BolsinesResponse «record»

`com.utn.bolsines.api.dto` · record · [BolsinesResponse.java:11](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L11)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `cm` | `ComisionMedicaDto` | [L11](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L11) |
| - | `total` | `int` | [L11](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L11) |
| - | `mostrados` | `int` | [L11](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L11) |
| - | `filtros` | `FiltrosDto` | [L11](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L11) |
| - | `comisionesDestino` | `List<ComisionMedicaDto>` | [L12](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L12) |
| - | `bolsines` | `List<BolsinEnTransitoDto>` | [L12](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L12) |
| - | `ubicaciones` | `List<UbicacionDto>` | [L13](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L13) |
| - | `sinUbicacion` | `List<SinUbicacionDto>` | [L13](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L13) |
| - | `mapa` | `MapaDto` | [L14](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L14) |
| - | `mensaje` | `String` | [L14](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L14) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `cm` | — | `ComisionMedicaDto` | [L11](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L11) *(record)* |
| + | `total` | — | `int` | [L11](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L11) *(record)* |
| + | `mostrados` | — | `int` | [L11](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L11) *(record)* |
| + | `filtros` | — | `FiltrosDto` | [L11](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L11) *(record)* |
| + | `comisionesDestino` | — | `List<ComisionMedicaDto>` | [L12](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L12) *(record)* |
| + | `bolsines` | — | `List<BolsinEnTransitoDto>` | [L12](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L12) *(record)* |
| + | `ubicaciones` | — | `List<UbicacionDto>` | [L13](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L13) *(record)* |
| + | `sinUbicacion` | — | `List<SinUbicacionDto>` | [L13](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L13) *(record)* |
| + | `mapa` | — | `MapaDto` | [L14](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L14) *(record)* |
| + | `mensaje` | — | `String` | [L14](../backend/src/main/java/com/utn/bolsines/api/dto/BolsinesResponse.java#L14) *(record)* |

<a id="comisionmedicadto"></a>
### ComisionMedicaDto «record»

`com.utn.bolsines.api.dto` · record · [ComisionMedicaDto.java:4](../backend/src/main/java/com/utn/bolsines/api/dto/ComisionMedicaDto.java#L4)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `codigo` | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/ComisionMedicaDto.java#L4) |
| - | `nombre` | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/ComisionMedicaDto.java#L4) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `codigo` | — | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/ComisionMedicaDto.java#L4) *(record)* |
| + | `nombre` | — | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/ComisionMedicaDto.java#L4) *(record)* |

<a id="errorresponse"></a>
### ErrorResponse «record»

`com.utn.bolsines.api.dto` · record · [ErrorResponse.java:6](../backend/src/main/java/com/utn/bolsines/api/dto/ErrorResponse.java#L6)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `codigo` | `String` | [L6](../backend/src/main/java/com/utn/bolsines/api/dto/ErrorResponse.java#L6) |
| - | `mensaje` | `String` | [L6](../backend/src/main/java/com/utn/bolsines/api/dto/ErrorResponse.java#L6) |
| - | `detalles` | `List<String>` | [L6](../backend/src/main/java/com/utn/bolsines/api/dto/ErrorResponse.java#L6) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `codigo` | — | `String` | [L6](../backend/src/main/java/com/utn/bolsines/api/dto/ErrorResponse.java#L6) *(record)* |
| + | `mensaje` | — | `String` | [L6](../backend/src/main/java/com/utn/bolsines/api/dto/ErrorResponse.java#L6) *(record)* |
| + | `detalles` | — | `List<String>` | [L6](../backend/src/main/java/com/utn/bolsines/api/dto/ErrorResponse.java#L6) *(record)* |

<a id="filtrosdto"></a>
### FiltrosDto «record»

`com.utn.bolsines.api.dto` · record · [FiltrosDto.java:4](../backend/src/main/java/com/utn/bolsines/api/dto/FiltrosDto.java#L4)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `precinto` | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/FiltrosDto.java#L4) |
| - | `cmDestino` | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/FiltrosDto.java#L4) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `precinto` | — | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/FiltrosDto.java#L4) *(record)* |
| + | `cmDestino` | — | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/FiltrosDto.java#L4) *(record)* |

<a id="loginrequest"></a>
### LoginRequest «record»

`com.utn.bolsines.api.dto` · record · [LoginRequest.java:6](../backend/src/main/java/com/utn/bolsines/api/dto/LoginRequest.java#L6)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `usuario` | `String` | [L6](../backend/src/main/java/com/utn/bolsines/api/dto/LoginRequest.java#L6) |
| - | `password` | `String` | [L7](../backend/src/main/java/com/utn/bolsines/api/dto/LoginRequest.java#L7) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `usuario` | — | `String` | [L6](../backend/src/main/java/com/utn/bolsines/api/dto/LoginRequest.java#L6) *(record)* |
| + | `password` | — | `String` | [L7](../backend/src/main/java/com/utn/bolsines/api/dto/LoginRequest.java#L7) *(record)* |

<a id="mapadto"></a>
### MapaDto «record»

`com.utn.bolsines.api.dto` · record · [MapaDto.java:6](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L6)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `centro` | `CentroDto` | [L6](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L6) |
| - | `zoom` | `int` | [L6](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L6) |
| - | `marcadores` | `List<MarcadorDto>` | [L6](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L6) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `centro` | — | `CentroDto` | [L6](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L6) *(record)* |
| + | `zoom` | — | `int` | [L6](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L6) *(record)* |
| + | `marcadores` | — | `List<MarcadorDto>` | [L6](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L6) *(record)* |

<a id="mapadto-centrodto"></a>
### MapaDto.CentroDto «record»

`com.utn.bolsines.api.dto` · record · [MapaDto.java:9](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L9)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `latitud` | `double` | [L9](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L9) |
| - | `longitud` | `double` | [L9](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L9) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `latitud` | — | `double` | [L9](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L9) *(record)* |
| + | `longitud` | — | `double` | [L9](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L9) *(record)* |

<a id="mapadto-marcadordto"></a>
### MapaDto.MarcadorDto «record»

`com.utn.bolsines.api.dto` · record · [MapaDto.java:13](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L13)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `numeroBolsin` | `int` | [L13](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L13) |
| - | `latitud` | `double` | [L13](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L13) |
| - | `longitud` | `double` | [L13](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L13) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `numeroBolsin` | — | `int` | [L13](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L13) *(record)* |
| + | `latitud` | — | `double` | [L13](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L13) *(record)* |
| + | `longitud` | — | `double` | [L13](../backend/src/main/java/com/utn/bolsines/api/dto/MapaDto.java#L13) *(record)* |

<a id="notificacionrequest"></a>
### NotificacionRequest «record»

`com.utn.bolsines.api.dto` · record · [NotificacionRequest.java:7](../backend/src/main/java/com/utn/bolsines/api/dto/NotificacionRequest.java#L7)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `numeroBolsin` | `Integer` | [L9](../backend/src/main/java/com/utn/bolsines/api/dto/NotificacionRequest.java#L9) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `numeroBolsin` | — | `Integer` | [L9](../backend/src/main/java/com/utn/bolsines/api/dto/NotificacionRequest.java#L9) *(record)* |

<a id="notificacionresponse"></a>
### NotificacionResponse «record»

`com.utn.bolsines.api.dto` · record · [NotificacionResponse.java:4](../backend/src/main/java/com/utn/bolsines/api/dto/NotificacionResponse.java#L4)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `destinatario` | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/NotificacionResponse.java#L4) |
| - | `numeroBolsin` | `int` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/NotificacionResponse.java#L4) |
| - | `fechaHora` | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/NotificacionResponse.java#L4) |
| - | `mensaje` | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/NotificacionResponse.java#L4) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `destinatario` | — | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/NotificacionResponse.java#L4) *(record)* |
| + | `numeroBolsin` | — | `int` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/NotificacionResponse.java#L4) *(record)* |
| + | `fechaHora` | — | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/NotificacionResponse.java#L4) *(record)* |
| + | `mensaje` | — | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/NotificacionResponse.java#L4) *(record)* |

<a id="sesionresponse"></a>
### SesionResponse «record»

`com.utn.bolsines.api.dto` · record · [SesionResponse.java:4](../backend/src/main/java/com/utn/bolsines/api/dto/SesionResponse.java#L4)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `sesionId` | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/SesionResponse.java#L4) |
| - | `usuario` | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/SesionResponse.java#L4) |
| - | `rol` | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/SesionResponse.java#L4) |
| - | `comisionMedica` | `ComisionMedicaDto` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/SesionResponse.java#L4) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `sesionId` | — | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/SesionResponse.java#L4) *(record)* |
| + | `usuario` | — | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/SesionResponse.java#L4) *(record)* |
| + | `rol` | — | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/SesionResponse.java#L4) *(record)* |
| + | `comisionMedica` | — | `ComisionMedicaDto` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/SesionResponse.java#L4) *(record)* |

<a id="sinubicaciondto"></a>
### SinUbicacionDto «record»

`com.utn.bolsines.api.dto` · record · [SinUbicacionDto.java:4](../backend/src/main/java/com/utn/bolsines/api/dto/SinUbicacionDto.java#L4)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `numeroBolsin` | `int` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/SinUbicacionDto.java#L4) |
| - | `motivo` | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/SinUbicacionDto.java#L4) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `numeroBolsin` | — | `int` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/SinUbicacionDto.java#L4) *(record)* |
| + | `motivo` | — | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/SinUbicacionDto.java#L4) *(record)* |

<a id="ubicaciondto"></a>
### UbicacionDto «record»

`com.utn.bolsines.api.dto` · record · [UbicacionDto.java:4](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionDto.java#L4)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `numeroBolsin` | `int` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionDto.java#L4) |
| - | `latitud` | `double` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionDto.java#L4) |
| - | `longitud` | `double` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionDto.java#L4) |
| - | `fechaHoraActualizacion` | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionDto.java#L4) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `numeroBolsin` | — | `int` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionDto.java#L4) *(record)* |
| + | `latitud` | — | `double` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionDto.java#L4) *(record)* |
| + | `longitud` | — | `double` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionDto.java#L4) *(record)* |
| + | `fechaHoraActualizacion` | — | `String` | [L4](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionDto.java#L4) *(record)* |

<a id="ubicacionesrequest"></a>
### UbicacionesRequest «record»

`com.utn.bolsines.api.dto` · record · [UbicacionesRequest.java:9](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionesRequest.java#L9)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `numerosBolsines` | `List<Integer>` | [L12](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionesRequest.java#L12) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `numerosBolsines` | — | `List<Integer>` | [L12](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionesRequest.java#L12) *(record)* |

<a id="ubicacionesresponse"></a>
### UbicacionesResponse «record»

`com.utn.bolsines.api.dto` · record · [UbicacionesResponse.java:6](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionesResponse.java#L6)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `ubicaciones` | `List<UbicacionDto>` | [L6](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionesResponse.java#L6) |
| - | `sinUbicacion` | `List<SinUbicacionDto>` | [L6](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionesResponse.java#L6) |
| - | `mapa` | `MapaDto` | [L7](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionesResponse.java#L7) |
| - | `mensaje` | `String` | [L7](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionesResponse.java#L7) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `ubicaciones` | — | `List<UbicacionDto>` | [L6](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionesResponse.java#L6) *(record)* |
| + | `sinUbicacion` | — | `List<SinUbicacionDto>` | [L6](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionesResponse.java#L6) *(record)* |
| + | `mapa` | — | `MapaDto` | [L7](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionesResponse.java#L7) *(record)* |
| + | `mensaje` | — | `String` | [L7](../backend/src/main/java/com/utn/bolsines/api/dto/UbicacionesResponse.java#L7) *(record)* |

#### Paquete `com.utn.bolsines.config`

<a id="bootstrapdata"></a>
### BootstrapData

`com.utn.bolsines.config` · class · [BootstrapData.java:52](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L52) · `implements ApplicationRunner`

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `comisionMedicaRepository` | `ComisionMedicaRepository` | [L56](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L56) |
| - | `rolRepository` | `RolRepository` | [L57](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L57) |
| - | `usuarioRepository` | `UsuarioRepository` | [L58](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L58) |
| - | `empleadoRepository` | `EmpleadoRepository` | [L59](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L59) |
| - | `estadoRepository` | `EstadoRepository` | [L60](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L60) |
| - | `tipoDocumentoRepository` | `TipoDocumentoRepository` | [L61](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L61) |
| - | `documentacionRepository` | `DocumentacionRepository` | [L62](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L62) |
| - | `bolsinRepository` | `BolsinRepository` | [L63](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L63) |
| - | `remitoRepository` | `RemitoRepository` | [L64](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L64) |
| - | `detalleRemitoRepository` | `DetalleRemitoRepository` | [L65](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L65) |
| - | `passwordHasher` | `PasswordHasher` | [L66](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L66) |
| - | `clock` | `Clock` | [L67](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L67) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `BootstrapData` | `comisionMedicaRepository: ComisionMedicaRepository`, `rolRepository: RolRepository`, `usuarioRepository: UsuarioRepository`, `empleadoRepository: EmpleadoRepository`, `estadoRepository: EstadoRepository`, `tipoDocumentoRepository: TipoDocumentoRepository`, `documentacionRepository: DocumentacionRepository`, `bolsinRepository: BolsinRepository`, `remitoRepository: RemitoRepository`, `detalleRemitoRepository: DetalleRemitoRepository`, `passwordHasher: PasswordHasher`, `clock: Clock` | *(constructor)* | [L69](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L69) |
| + | `run` | `args: ApplicationArguments` | `void` | [L91](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L91) |
| + | `cargar` | — | `void` | [L139](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L139) |
| - | `empleadoDeDemostracion` | `prefijo: String`, `nombre: String`, `rol: Rol`, `comision: ComisionMedica` | `Empleado` | [L196](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L196) |
| - | `comision` | `codigo: String`, `nombre: String`, `direccion: String`, `telefono: String`, `correo: String` | `ComisionMedica` | [L204](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L204) |
| - | `rol` | `nombre: String`, `descripcion: String` | `Rol` | [L211](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L211) |
| - | `usuario` | `nombre: String`, `clave: String` | `Usuario` | [L216](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L216) |
| - | `empleado` | `nombre: String`, `apellido: String`, `email: String`, `rol: Rol`, `usuario: Usuario`, `comision: ComisionMedica` | `Empleado` | [L221](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L221) |
| - | `estadosBolson` | — | `Map<String, Estado>` | [L228](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L228) |
| - | `estadosRemito` | — | `Map<String, Estado>` | [L242](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L242) |
| - | `tipoDocumento` | `codigo: String`, `nombre: String` | `TipoDocumento` | [L260](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L260) |
| - | `documentacion` | `numero: String`, `tipo: TipoDocumento`, `origen: ComisionMedica` | `Documentacion` | [L265](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L265) |
| - | `bolsin` | `numero: int`, `precinto: Integer`, `origen: ComisionMedica`, `destino: ComisionMedica`, `responsable: Empleado`, `enviado: boolean`, `base: LocalDateTime`, `estados: Map<String, Estado>`, `fecha: LocalDate` | `Bolsin` | [L270](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L270) |
| - | `remito` | `numero: String`, `bolsin: Bolsin`, `documentaciones: List<Documentacion>`, `estados: Map<String, Estado>`, `fecha: LocalDate` | `Remito` | [L284](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L284) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| - | `PESO` | `float` | [L54](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L54) |
| - | `COMISIONES` | `String[][]` | [L99](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L99) |
| - | `BOLSINES` | `Object[][]` | [L119](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L119) |
| - | `CON_OFICIO` | `List<Integer>` | [L129](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L129) |
| - | `CM_A1` | `String` | [L132](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L132) |
| - | `CM_ED` | `String` | [L135](../backend/src/main/java/com/utn/bolsines/config/BootstrapData.java#L135) |

</details>

<a id="clockconfig"></a>
### ClockConfig

`com.utn.bolsines.config` · class · [ClockConfig.java:18](../backend/src/main/java/com/utn/bolsines/config/ClockConfig.java#L18)

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `clock` | `zonaHoraria: String` | `Clock` | [L21](../backend/src/main/java/com/utn/bolsines/config/ClockConfig.java#L21) |

<a id="gpsproperties"></a>
### GpsProperties

`com.utn.bolsines.config` · class · [GpsProperties.java:17](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L17)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `modelo` | `String` | [L39](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L39) |
| - | `urlBase` | `String` | [L40](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L40) |
| - | `timeoutMs` | `int` | [L41](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L41) |
| - | `xtr` | `Clave` | [L42](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L42) |
| - | `navtrack` | `Clave` | [L43](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L43) |
| - | `geopulse` | `Clave` | [L44](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L44) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `modeloConfigurado` | — | `Optional<ModeloGps>` | [L47](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L47) |
| + | `apiKeyDe` | `modeloGps: ModeloGps` | `Optional<String>` | [L59](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L59) |
| + | `claveDelModeloConfigurado` | — | `Optional<String>` | [L69](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L69) |
| + | `getModelo` | — | `String` | [L73](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L73) |
| + | `setModelo` | `modelo: String` | `void` | [L77](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L77) |
| + | `getUrlBase` | — | `String` | [L81](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L81) |
| + | `setUrlBase` | `urlBase: String` | `void` | [L85](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L85) |
| + | `getTimeoutMs` | — | `int` | [L89](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L89) |
| + | `setTimeoutMs` | `timeoutMs: int` | `void` | [L93](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L93) |
| + | `getXtr` | — | `Clave` | [L97](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L97) |
| + | `getNavtrack` | — | `Clave` | [L101](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L101) |
| + | `getGeopulse` | — | `Clave` | [L105](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L105) |
| + | `toString` | — | `String` | [L110](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L110) |

<a id="gpsproperties-clave"></a>
### GpsProperties.Clave

`com.utn.bolsines.config` · class · [GpsProperties.java:27](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L27)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `apiKey` | `String` | [L28](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L28) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `getApiKey` | — | `String` | [L30](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L30) |
| + | `setApiKey` | `apiKey: String` | `void` | [L34](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L34) |

<a id="gpsproperties-modelogps"></a>
### GpsProperties.ModeloGps «enum»

`com.utn.bolsines.config` · enum · [GpsProperties.java:20](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L20)

**Valores:** [`XTR_4500L`](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L21), [`NAVTRACK_QX_7A`](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L22), [`GEOPULSE_MTR_900`](../backend/src/main/java/com/utn/bolsines/config/GpsProperties.java#L23)

<a id="sesiondelpedido"></a>
### SesionDelPedido

`com.utn.bolsines.config` · class · [SesionDelPedido.java:19](../backend/src/main/java/com/utn/bolsines/config/SesionDelPedido.java#L19)

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `sesionId` | — | `String` | [L22](../backend/src/main/java/com/utn/bolsines/config/SesionDelPedido.java#L22) |

<a id="webconfig"></a>
### WebConfig

`com.utn.bolsines.config` · class · [WebConfig.java:18](../backend/src/main/java/com/utn/bolsines/config/WebConfig.java#L18) · `implements WebMvcConfigurer`

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `origenesPermitidos` | `String[]` | [L23](../backend/src/main/java/com/utn/bolsines/config/WebConfig.java#L23) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `WebConfig` | `origenes: String` | *(constructor)* | [L25](../backend/src/main/java/com/utn/bolsines/config/WebConfig.java#L25) |
| + | `addCorsMappings` | `registry: CorsRegistry` | `void` | [L33](../backend/src/main/java/com/utn/bolsines/config/WebConfig.java#L33) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| + | `HEADER_SESION` | `String` | [L21](../backend/src/main/java/com/utn/bolsines/config/WebConfig.java#L21) |

</details>

#### Paquete `com.utn.bolsines.gestor`

<a id="ejecucionesconsultarseguimiento"></a>
### EjecucionesConsultarSeguimiento

`com.utn.bolsines.gestor` · class · [EjecucionesConsultarSeguimiento.java:23](../backend/src/main/java/com/utn/bolsines/gestor/EjecucionesConsultarSeguimiento.java#L23)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `ejecuciones` | `Map<String, GestorConsultarSeguimientoBolsines>` | [L28](../backend/src/main/java/com/utn/bolsines/gestor/EjecucionesConsultarSeguimiento.java#L28) |
| - | `gestores` | `ObjectProvider<GestorConsultarSeguimientoBolsines>` | [L30](../backend/src/main/java/com/utn/bolsines/gestor/EjecucionesConsultarSeguimiento.java#L30) |
| - | `gestorSesion` | `GestorSesion` | [L32](../backend/src/main/java/com/utn/bolsines/gestor/EjecucionesConsultarSeguimiento.java#L32) |
| - | `sesionDelPedido` | `SesionDelPedido` | [L34](../backend/src/main/java/com/utn/bolsines/gestor/EjecucionesConsultarSeguimiento.java#L34) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `EjecucionesConsultarSeguimiento` | `gestores: ObjectProvider<GestorConsultarSeguimientoBolsines>`, `gestorSesion: GestorSesion`, `sesionDelPedido: SesionDelPedido` | *(constructor)* | [L36](../backend/src/main/java/com/utn/bolsines/gestor/EjecucionesConsultarSeguimiento.java#L36) |
| + | `comprobarSesionActiva` | — | `void` | [L49](../backend/src/main/java/com/utn/bolsines/gestor/EjecucionesConsultarSeguimiento.java#L49) |
| + | `iniciar` | — | `GestorConsultarSeguimientoBolsines` | [L58](../backend/src/main/java/com/utn/bolsines/gestor/EjecucionesConsultarSeguimiento.java#L58) |
| + | `obtener` | — | `GestorConsultarSeguimientoBolsines` | [L73](../backend/src/main/java/com/utn/bolsines/gestor/EjecucionesConsultarSeguimiento.java#L73) |
| + | `terminar` | — | `GestorConsultarSeguimientoBolsines` | [L89](../backend/src/main/java/com/utn/bolsines/gestor/EjecucionesConsultarSeguimiento.java#L89) |
| + | `finalizar` | — | `void` | [L94](../backend/src/main/java/com/utn/bolsines/gestor/EjecucionesConsultarSeguimiento.java#L94) |
| ~ | `enCurso` | — | `int` | [L102](../backend/src/main/java/com/utn/bolsines/gestor/EjecucionesConsultarSeguimiento.java#L102) |
| - | `sesionActiva` | — | `String` | [L106](../backend/src/main/java/com/utn/bolsines/gestor/EjecucionesConsultarSeguimiento.java#L106) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| - | `MENSAJE_SIN_EJECUCION` | `String` | [L25](../backend/src/main/java/com/utn/bolsines/gestor/EjecucionesConsultarSeguimiento.java#L25) |

</details>

<a id="gestorsesion"></a>
### GestorSesion «Control»

`com.utn.bolsines.gestor` · class · [GestorSesion.java:35](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L35)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `usuarioRepository` | `UsuarioRepository` | [L43](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L43) |
| - | `empleadoRepository` | `EmpleadoRepository` | [L45](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L45) |
| - | `sesionRepository` | `SesionRepository` | [L47](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L47) |
| - | `passwordHasher` | `PasswordHasher` | [L49](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L49) |
| - | `clock` | `Clock` | [L51](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L51) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `GestorSesion` | `usuarioRepository: UsuarioRepository`, `empleadoRepository: EmpleadoRepository`, `sesionRepository: SesionRepository`, `passwordHasher: PasswordHasher`, `clock: Clock` | *(constructor)* | [L53](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L53) |
| + | `iniciarSesion` | `usuario: String`, `password: String` | `SesionAutenticada` | [L72](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L72) |
| + | `obtenerSesionActual` | `sesionId: String` | `SesionAutenticada` | [L98](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L98) |
| + | `buscarSesionActual` | `sesionId: String` | `Sesion` | [L116](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L116) |
| + | `cerrarSesion` | `sesionId: String` | `void` | [L128](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L128) |
| - | `buscarSesionActiva` | `sesionId: String` | `Sesion` | [L134](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L134) |
| - | `armarSesion` | `sesion: Sesion`, `empleado: Empleado` | `SesionAutenticada` | [L142](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L142) |
| - | `credencialesInvalidas` *(static)* | — | `ErrorDeNegocioException` | [L150](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L150) |
| - | `sesionInvalida` *(static)* | — | `ErrorDeNegocioException` | [L155](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L155) |
| - | `sinEmpleadoAsociado` *(static)* | — | `ErrorDeNegocioException` | [L160](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L160) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| - | `MENSAJE_CREDENCIALES` | `String` | [L37](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L37) |
| - | `MENSAJE_SESION_INVALIDA` | `String` | [L40](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L40) |

</details>

<a id="gestorsesion-comisionmedicaresultado"></a>
### GestorSesion.ComisionMedicaResultado «record»

`com.utn.bolsines.gestor` · record · [GestorSesion.java:183](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L183)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `codigo` | `String` | [L183](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L183) |
| - | `nombre` | `String` | [L183](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L183) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `codigo` | — | `String` | [L183](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L183) *(record)* |
| + | `nombre` | — | `String` | [L183](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L183) *(record)* |

<a id="gestorsesion-sesionautenticada"></a>
### GestorSesion.SesionAutenticada «record»

`com.utn.bolsines.gestor` · record · [GestorSesion.java:173](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L173)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `sesionId` | `String` | [L173](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L173) |
| - | `usuario` | `String` | [L173](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L173) |
| - | `rol` | `String` | [L173](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L173) |
| - | `comisionMedica` | `ComisionMedicaResultado` | [L174](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L174) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `sesionId` | — | `String` | [L173](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L173) *(record)* |
| + | `usuario` | — | `String` | [L173](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L173) *(record)* |
| + | `rol` | — | `String` | [L173](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L173) *(record)* |
| + | `comisionMedica` | — | `ComisionMedicaResultado` | [L174](../backend/src/main/java/com/utn/bolsines/gestor/GestorSesion.java#L174) *(record)* |

#### Paquete `com.utn.bolsines.gestor.excepciones`

<a id="errordenegocioexception"></a>
### ErrorDeNegocioException

`com.utn.bolsines.gestor.excepciones` · class · [ErrorDeNegocioException.java:15](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L15) · `extends RuntimeException`

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `codigo` | `String` | [L56](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L56) |
| - | `mensaje` | `String` | [L58](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L58) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `ErrorDeNegocioException` | `codigo: String`, `mensaje: String` | *(constructor)* | [L60](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L60) |
| + | `ErrorDeNegocioException` | `codigo: String`, `mensaje: String`, `causa: Throwable` | *(constructor)* | [L66](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L66) |
| + | `getCodigo` | — | `String` | [L72](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L72) |
| + | `getMensaje` | — | `String` | [L76](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L76) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| + | `CREDENCIALES_INVALIDAS` | `String` | [L18](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L18) |
| + | `SESION_INVALIDA` | `String` | [L21](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L21) |
| + | `SIN_PERMISO` | `String` | [L24](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L24) |
| + | `SIN_ASIGNACION_CM` | `String` | [L27](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L27) |
| + | `PRECINTO_INVALIDO` | `String` | [L30](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L30) |
| + | `BOLSIN_NO_ENCONTRADO` | `String` | [L33](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L33) |
| + | `BOLSIN_FUERA_DE_TRANSITO` | `String` | [L36](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L36) |
| + | `SIN_GCM` | `String` | [L39](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L39) |
| + | `SIN_CORREO_GCM` | `String` | [L42](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L42) |
| + | `SIN_UBICACION` | `String` | [L45](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L45) |
| + | `ERROR_CORREO` | `String` | [L48](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L48) |
| + | `SOLICITUD_INVALIDA` | `String` | [L51](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L51) |
| + | `EJECUCION_NO_INICIADA` | `String` | [L54](../backend/src/main/java/com/utn/bolsines/gestor/excepciones/ErrorDeNegocioException.java#L54) |

</details>

#### Paquete `com.utn.bolsines.modelo`

<a id="detalleremito"></a>
### DetalleRemito «Entity»

`com.utn.bolsines.modelo` · class · [DetalleRemito.java:26](../backend/src/main/java/com/utn/bolsines/modelo/DetalleRemito.java#L26)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `id` | `Long` | [L30](../backend/src/main/java/com/utn/bolsines/modelo/DetalleRemito.java#L30) |
| - | `remito` | `Remito` | [L34](../backend/src/main/java/com/utn/bolsines/modelo/DetalleRemito.java#L34) |
| - | `documentacion` | `Documentacion` | [L38](../backend/src/main/java/com/utn/bolsines/modelo/DetalleRemito.java#L38) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `DetalleRemito` | `remito: Remito`, `documentacion: Documentacion` | *(constructor)* | [L40](../backend/src/main/java/com/utn/bolsines/modelo/DetalleRemito.java#L40) |
| + | `DetalleRemito` | — | *(constructor)* | [L26](../backend/src/main/java/com/utn/bolsines/modelo/DetalleRemito.java#L26) *(Lombok)* |
| + | `getId` | — | `Long` | [L30](../backend/src/main/java/com/utn/bolsines/modelo/DetalleRemito.java#L30) *(Lombok)* |
| + | `setId` | `id: Long` | `void` | [L30](../backend/src/main/java/com/utn/bolsines/modelo/DetalleRemito.java#L30) *(Lombok)* |
| + | `getRemito` | — | `Remito` | [L34](../backend/src/main/java/com/utn/bolsines/modelo/DetalleRemito.java#L34) *(Lombok)* |
| + | `setRemito` | `remito: Remito` | `void` | [L34](../backend/src/main/java/com/utn/bolsines/modelo/DetalleRemito.java#L34) *(Lombok)* |
| + | `getDocumentacion` | — | `Documentacion` | [L38](../backend/src/main/java/com/utn/bolsines/modelo/DetalleRemito.java#L38) *(Lombok)* |
| + | `setDocumentacion` | `documentacion: Documentacion` | `void` | [L38](../backend/src/main/java/com/utn/bolsines/modelo/DetalleRemito.java#L38) *(Lombok)* |

<a id="documentacion"></a>
### Documentacion «Entity»

`com.utn.bolsines.modelo` · class · [Documentacion.java:29](../backend/src/main/java/com/utn/bolsines/modelo/Documentacion.java#L29)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `id` | `Long` | [L33](../backend/src/main/java/com/utn/bolsines/modelo/Documentacion.java#L33) |
| - | `numero` | `String` | [L36](../backend/src/main/java/com/utn/bolsines/modelo/Documentacion.java#L36) |
| - | `tipoDocumento` | `TipoDocumento` | [L40](../backend/src/main/java/com/utn/bolsines/modelo/Documentacion.java#L40) |
| - | `cmOrigen` | `ComisionMedica` | [L44](../backend/src/main/java/com/utn/bolsines/modelo/Documentacion.java#L44) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `Documentacion` | `numero: String`, `tipoDocumento: TipoDocumento`, `cmOrigen: ComisionMedica` | *(constructor)* | [L46](../backend/src/main/java/com/utn/bolsines/modelo/Documentacion.java#L46) |
| + | `Documentacion` | — | *(constructor)* | [L29](../backend/src/main/java/com/utn/bolsines/modelo/Documentacion.java#L29) *(Lombok)* |
| + | `getId` | — | `Long` | [L33](../backend/src/main/java/com/utn/bolsines/modelo/Documentacion.java#L33) *(Lombok)* |
| + | `setId` | `id: Long` | `void` | [L33](../backend/src/main/java/com/utn/bolsines/modelo/Documentacion.java#L33) *(Lombok)* |
| + | `getNumero` | — | `String` | [L36](../backend/src/main/java/com/utn/bolsines/modelo/Documentacion.java#L36) *(Lombok)* |
| + | `setNumero` | `numero: String` | `void` | [L36](../backend/src/main/java/com/utn/bolsines/modelo/Documentacion.java#L36) *(Lombok)* |
| + | `getTipoDocumento` | — | `TipoDocumento` | [L40](../backend/src/main/java/com/utn/bolsines/modelo/Documentacion.java#L40) *(Lombok)* |
| + | `setTipoDocumento` | `tipoDocumento: TipoDocumento` | `void` | [L40](../backend/src/main/java/com/utn/bolsines/modelo/Documentacion.java#L40) *(Lombok)* |
| + | `getCmOrigen` | — | `ComisionMedica` | [L44](../backend/src/main/java/com/utn/bolsines/modelo/Documentacion.java#L44) *(Lombok)* |
| + | `setCmOrigen` | `cmOrigen: ComisionMedica` | `void` | [L44](../backend/src/main/java/com/utn/bolsines/modelo/Documentacion.java#L44) *(Lombok)* |

<a id="tipodocumento"></a>
### TipoDocumento «Entity»

`com.utn.bolsines.modelo` · class · [TipoDocumento.java:27](../backend/src/main/java/com/utn/bolsines/modelo/TipoDocumento.java#L27)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `id` | `Long` | [L31](../backend/src/main/java/com/utn/bolsines/modelo/TipoDocumento.java#L31) |
| - | `codigo` | `String` | [L34](../backend/src/main/java/com/utn/bolsines/modelo/TipoDocumento.java#L34) |
| - | `nombre` | `String` | [L37](../backend/src/main/java/com/utn/bolsines/modelo/TipoDocumento.java#L37) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `TipoDocumento` | `codigo: String`, `nombre: String` | *(constructor)* | [L39](../backend/src/main/java/com/utn/bolsines/modelo/TipoDocumento.java#L39) |
| + | `TipoDocumento` | — | *(constructor)* | [L27](../backend/src/main/java/com/utn/bolsines/modelo/TipoDocumento.java#L27) *(Lombok)* |
| + | `getId` | — | `Long` | [L31](../backend/src/main/java/com/utn/bolsines/modelo/TipoDocumento.java#L31) *(Lombok)* |
| + | `setId` | `id: Long` | `void` | [L31](../backend/src/main/java/com/utn/bolsines/modelo/TipoDocumento.java#L31) *(Lombok)* |
| + | `getCodigo` | — | `String` | [L34](../backend/src/main/java/com/utn/bolsines/modelo/TipoDocumento.java#L34) *(Lombok)* |
| + | `setCodigo` | `codigo: String` | `void` | [L34](../backend/src/main/java/com/utn/bolsines/modelo/TipoDocumento.java#L34) *(Lombok)* |
| + | `getNombre` | — | `String` | [L37](../backend/src/main/java/com/utn/bolsines/modelo/TipoDocumento.java#L37) *(Lombok)* |
| + | `setNombre` | `nombre: String` | `void` | [L37](../backend/src/main/java/com/utn/bolsines/modelo/TipoDocumento.java#L37) *(Lombok)* |

#### Paquete `com.utn.bolsines.modelo.excepciones`

<a id="erroresdenegocio"></a>
### ErroresDeNegocio

`com.utn.bolsines.modelo.excepciones` · class · [ErroresDeNegocio.java:10](../backend/src/main/java/com/utn/bolsines/modelo/excepciones/ErroresDeNegocio.java#L10)

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| - | `ErroresDeNegocio` | — | *(constructor)* | [L12](../backend/src/main/java/com/utn/bolsines/modelo/excepciones/ErroresDeNegocio.java#L12) |

<a id="erroresdenegocio-errordenegocioexception"></a>
### ErroresDeNegocio.ErrorDeNegocioException

`com.utn.bolsines.modelo.excepciones` · class · [ErroresDeNegocio.java:16](../backend/src/main/java/com/utn/bolsines/modelo/excepciones/ErroresDeNegocio.java#L16) · `extends RuntimeException`

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `ErrorDeNegocioException` | `mensaje: String` | *(constructor)* | [L18](../backend/src/main/java/com/utn/bolsines/modelo/excepciones/ErroresDeNegocio.java#L18) |

<a id="erroresdenegocio-transicioninvalidaexception"></a>
### ErroresDeNegocio.TransicionInvalidaException

`com.utn.bolsines.modelo.excepciones` · class · [ErroresDeNegocio.java:24](../backend/src/main/java/com/utn/bolsines/modelo/excepciones/ErroresDeNegocio.java#L24) · `extends ErrorDeNegocioException`

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `TransicionInvalidaException` | `mensaje: String` | *(constructor)* | [L26](../backend/src/main/java/com/utn/bolsines/modelo/excepciones/ErroresDeNegocio.java#L26) |

#### Paquete `com.utn.bolsines.patrones`

<a id="validadorubicacion"></a>
### ValidadorUbicacion

`com.utn.bolsines.patrones` · class · [ValidadorUbicacion.java:17](../backend/src/main/java/com/utn/bolsines/patrones/ValidadorUbicacion.java#L17)

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| - | `ValidadorUbicacion` | — | *(constructor)* | [L19](../backend/src/main/java/com/utn/bolsines/patrones/ValidadorUbicacion.java#L19) |
| + | `fila` *(static)* | `numero: String`, `latitud: String`, `longitud: String`, `fechaHora: String` | `Optional<String[]>` | [L23](../backend/src/main/java/com/utn/bolsines/patrones/ValidadorUbicacion.java#L23) |
| + | `agregar` *(static)* | `filas: String[][]`, `fila: String[]` | `String[][]` | [L40](../backend/src/main/java/com/utn/bolsines/patrones/ValidadorUbicacion.java#L40) |
| - | `aEntero` *(static)* | `valor: String` | `Integer` | [L46](../backend/src/main/java/com/utn/bolsines/patrones/ValidadorUbicacion.java#L46) |
| - | `aDecimal` *(static)* | `valor: String` | `Double` | [L57](../backend/src/main/java/com/utn/bolsines/patrones/ValidadorUbicacion.java#L57) |
| - | `aFechaHora` *(static)* | `valor: String` | `LocalDateTime` | [L69](../backend/src/main/java/com/utn/bolsines/patrones/ValidadorUbicacion.java#L69) |

#### Paquete `com.utn.bolsines.repositorio`

<a id="bolsinrepository"></a>
### BolsinRepository «Interface»

`com.utn.bolsines.repositorio` · interface · [BolsinRepository.java:17](../backend/src/main/java/com/utn/bolsines/repositorio/BolsinRepository.java#L17) · `extends JpaRepository<Bolsin, Long>`

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `findByOrigenCodigo` | `codigo: String` | `List<Bolsin>` | [L31](../backend/src/main/java/com/utn/bolsines/repositorio/BolsinRepository.java#L31) |
| + | `findAllByOrderByNumeroBolsinAsc` | — | `List<Bolsin>` | [L40](../backend/src/main/java/com/utn/bolsines/repositorio/BolsinRepository.java#L40) |
| + | `findByNumeroBolsin` | `numeroBolsin: int` | `Optional<Bolsin>` | [L44](../backend/src/main/java/com/utn/bolsines/repositorio/BolsinRepository.java#L44) |

<a id="cambioestadobolsinrepository"></a>
### CambioEstadoBolsinRepository «Interface»

`com.utn.bolsines.repositorio` · interface · [CambioEstadoBolsinRepository.java:22](../backend/src/main/java/com/utn/bolsines/repositorio/CambioEstadoBolsinRepository.java#L22) · `extends JpaRepository<CambioEstadoBolsin, Long>`

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `findByBolsinIdOrderByFechaHoraInicioDesc` | `bolsinId: Long` | `List<CambioEstadoBolsin>` | [L26](../backend/src/main/java/com/utn/bolsines/repositorio/CambioEstadoBolsinRepository.java#L26) |
| + | `findVigentesPorBolsin` | `bolsinId: Long` | `List<CambioEstadoBolsin>` | [L31](../backend/src/main/java/com/utn/bolsines/repositorio/CambioEstadoBolsinRepository.java#L31) |
| + | `findFirstByBolsinIdAndFechaHoraFinIsNullOrderByFechaHoraInicioDesc` | `bolsinId: Long` | `Optional<CambioEstadoBolsin>` | [L38](../backend/src/main/java/com/utn/bolsines/repositorio/CambioEstadoBolsinRepository.java#L38) |

<a id="comisionmedicarepository"></a>
### ComisionMedicaRepository «Interface»

`com.utn.bolsines.repositorio` · interface · [ComisionMedicaRepository.java:9](../backend/src/main/java/com/utn/bolsines/repositorio/ComisionMedicaRepository.java#L9) · `extends JpaRepository<ComisionMedica, Long>`

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `findByCodigo` | `codigo: String` | `Optional<ComisionMedica>` | [L12](../backend/src/main/java/com/utn/bolsines/repositorio/ComisionMedicaRepository.java#L12) |
| + | `findAllByOrderByNombreAsc` | — | `List<ComisionMedica>` | [L15](../backend/src/main/java/com/utn/bolsines/repositorio/ComisionMedicaRepository.java#L15) |

<a id="detalleremitorepository"></a>
### DetalleRemitoRepository «Interface»

`com.utn.bolsines.repositorio` · interface · [DetalleRemitoRepository.java:9](../backend/src/main/java/com/utn/bolsines/repositorio/DetalleRemitoRepository.java#L9) · `extends JpaRepository<DetalleRemito, Long>`

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `findByRemitoNumero` | `numero: String` | `List<DetalleRemito>` | [L12](../backend/src/main/java/com/utn/bolsines/repositorio/DetalleRemitoRepository.java#L12) |
| + | `findByRemitoNumeroAndDocumentacionNumero` | `numeroRemito: String`, `numeroDocumentacion: String` | `Optional<DetalleRemito>` | [L15](../backend/src/main/java/com/utn/bolsines/repositorio/DetalleRemitoRepository.java#L15) |

<a id="documentacionrepository"></a>
### DocumentacionRepository «Interface»

`com.utn.bolsines.repositorio` · interface · [DocumentacionRepository.java:8](../backend/src/main/java/com/utn/bolsines/repositorio/DocumentacionRepository.java#L8) · `extends JpaRepository<Documentacion, Long>`

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `findByNumero` | `numero: String` | `Optional<Documentacion>` | [L11](../backend/src/main/java/com/utn/bolsines/repositorio/DocumentacionRepository.java#L11) |

<a id="empleadorepository"></a>
### EmpleadoRepository «Interface»

`com.utn.bolsines.repositorio` · interface · [EmpleadoRepository.java:9](../backend/src/main/java/com/utn/bolsines/repositorio/EmpleadoRepository.java#L9) · `extends JpaRepository<Empleado, Long>`

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `findByUsuarioNombre` | `nombreUsuario: String` | `Optional<Empleado>` | [L12](../backend/src/main/java/com/utn/bolsines/repositorio/EmpleadoRepository.java#L12) |
| + | `findByAsignadoACodigo` | `codigo: String` | `List<Empleado>` | [L15](../backend/src/main/java/com/utn/bolsines/repositorio/EmpleadoRepository.java#L15) |
| + | `findFirstByAsignadoACodigoAndRolNombre` | `codigo: String`, `rolNombre: String` | `Optional<Empleado>` | [L23](../backend/src/main/java/com/utn/bolsines/repositorio/EmpleadoRepository.java#L23) |

<a id="estadorepository"></a>
### EstadoRepository «Interface»

`com.utn.bolsines.repositorio` · interface · [EstadoRepository.java:8](../backend/src/main/java/com/utn/bolsines/repositorio/EstadoRepository.java#L8) · `extends JpaRepository<Estado, Long>`

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `findByNombreAndAmbito` | `nombre: String`, `ambito: String` | `Optional<Estado>` | [L11](../backend/src/main/java/com/utn/bolsines/repositorio/EstadoRepository.java#L11) |

<a id="remitorepository"></a>
### RemitoRepository «Interface»

`com.utn.bolsines.repositorio` · interface · [RemitoRepository.java:10](../backend/src/main/java/com/utn/bolsines/repositorio/RemitoRepository.java#L10) · `extends JpaRepository<Remito, Long>`

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `findByNumero` | `numero: String` | `Optional<Remito>` | [L13](../backend/src/main/java/com/utn/bolsines/repositorio/RemitoRepository.java#L13) |
| + | `findByBolsinNumeroBolsin` | `numeroBolsin: int` | `List<Remito>` | [L21](../backend/src/main/java/com/utn/bolsines/repositorio/RemitoRepository.java#L21) |

<a id="rolrepository"></a>
### RolRepository «Interface»

`com.utn.bolsines.repositorio` · interface · [RolRepository.java:8](../backend/src/main/java/com/utn/bolsines/repositorio/RolRepository.java#L8) · `extends JpaRepository<Rol, Long>`

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `findByNombre` | `nombre: String` | `Optional<Rol>` | [L11](../backend/src/main/java/com/utn/bolsines/repositorio/RolRepository.java#L11) |

<a id="sesionrepository"></a>
### SesionRepository «Interface»

`com.utn.bolsines.repositorio` · interface · [SesionRepository.java:11](../backend/src/main/java/com/utn/bolsines/repositorio/SesionRepository.java#L11) · `extends JpaRepository<Sesion, String>`

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `findByIdAndFechaHoraFinIsNull` | `id: String` | `Optional<Sesion>` | [L14](../backend/src/main/java/com/utn/bolsines/repositorio/SesionRepository.java#L14) |
| + | `findByUsuarioNombreAndFechaHoraFinIsNull` | `nombreUsuario: String` | `Optional<Sesion>` | [L17](../backend/src/main/java/com/utn/bolsines/repositorio/SesionRepository.java#L17) |

<a id="tipodocumentorepository"></a>
### TipoDocumentoRepository «Interface»

`com.utn.bolsines.repositorio` · interface · [TipoDocumentoRepository.java:8](../backend/src/main/java/com/utn/bolsines/repositorio/TipoDocumentoRepository.java#L8) · `extends JpaRepository<TipoDocumento, Long>`

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `findByCodigo` | `codigo: String` | `Optional<TipoDocumento>` | [L11](../backend/src/main/java/com/utn/bolsines/repositorio/TipoDocumentoRepository.java#L11) |

<a id="usuariorepository"></a>
### UsuarioRepository «Interface»

`com.utn.bolsines.repositorio` · interface · [UsuarioRepository.java:8](../backend/src/main/java/com/utn/bolsines/repositorio/UsuarioRepository.java#L8) · `extends JpaRepository<Usuario, Long>`

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `findByNombre` | `nombre: String` | `Optional<Usuario>` | [L11](../backend/src/main/java/com/utn/bolsines/repositorio/UsuarioRepository.java#L11) |

#### Paquete `com.utn.bolsines.servicio`

<a id="clienteapigps"></a>
### ClienteApiGps

`com.utn.bolsines.servicio` · class · [ClienteApiGps.java:40](../backend/src/main/java/com/utn/bolsines/servicio/ClienteApiGps.java#L40)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `restTemplate` | `RestTemplate` | [L47](../backend/src/main/java/com/utn/bolsines/servicio/ClienteApiGps.java#L47) |
| - | `urlBase` | `String` | [L48](../backend/src/main/java/com/utn/bolsines/servicio/ClienteApiGps.java#L48) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `ClienteApiGps` | `restTemplateBuilder: RestTemplateBuilder`, `gpsProperties: GpsProperties` | *(constructor)* | [L51](../backend/src/main/java/com/utn/bolsines/servicio/ClienteApiGps.java#L51) |
| ~ | `ClienteApiGps` | `restTemplate: RestTemplate`, `urlBase: String` | *(constructor)* | [L80](../backend/src/main/java/com/utn/bolsines/servicio/ClienteApiGps.java#L80) |
| + | `actual` *(static)* | — | `ClienteApiGps` | [L61](../backend/src/main/java/com/utn/bolsines/servicio/ClienteApiGps.java#L61) |
| + | `actualONulo` *(static)* | — | `ClienteApiGps` | [L70](../backend/src/main/java/com/utn/bolsines/servicio/ClienteApiGps.java#L70) |
| + | `usar` *(static)* | `cliente: ClienteApiGps` | `void` | [L75](../backend/src/main/java/com/utn/bolsines/servicio/ClienteApiGps.java#L75) |
| + | `consultar` | `ruta: String`, `parametros: Map<String, Object>`, `apiKey: String` | `String` | [L91](../backend/src/main/java/com/utn/bolsines/servicio/ClienteApiGps.java#L91) |
| - | `uri` | `ruta: String`, `parametros: Map<String, Object>` | `URI` | [L114](../backend/src/main/java/com/utn/bolsines/servicio/ClienteApiGps.java#L114) |
| - | `esTiempoAgotado` *(static)* | `error: Throwable` | `boolean` | [L120](../backend/src/main/java/com/utn/bolsines/servicio/ClienteApiGps.java#L120) |
| - | `restTemplateConTiempos` *(static)* | `builder: RestTemplateBuilder`, `tiempoEsperaMs: long` | `RestTemplate` | [L133](../backend/src/main/java/com/utn/bolsines/servicio/ClienteApiGps.java#L133) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| + | `ENCABEZADO_CLAVE` | `String` | [L43](../backend/src/main/java/com/utn/bolsines/servicio/ClienteApiGps.java#L43) |
| - | `actual` | `ClienteApiGps` | [L45](../backend/src/main/java/com/utn/bolsines/servicio/ClienteApiGps.java#L45) |

</details>

<a id="clienteapigps-consultagpsfallidaexception"></a>
### ClienteApiGps.ConsultaGpsFallidaException

`com.utn.bolsines.servicio` · class · [ClienteApiGps.java:139](../backend/src/main/java/com/utn/bolsines/servicio/ClienteApiGps.java#L139) · `extends RuntimeException`

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `ConsultaGpsFallidaException` | `mensaje: String` | *(constructor)* | [L143](../backend/src/main/java/com/utn/bolsines/servicio/ClienteApiGps.java#L143) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| - | `serialVersionUID` | `long` | [L141](../backend/src/main/java/com/utn/bolsines/servicio/ClienteApiGps.java#L141) |

</details>

<a id="correoubicacionbolsin"></a>
### CorreoUbicacionBolsin

`com.utn.bolsines.servicio` · class · [CorreoUbicacionBolsin.java:33](../backend/src/main/java/com/utn/bolsines/servicio/CorreoUbicacionBolsin.java#L33) · `implements InterfazCUNotificarUbicacionBolsin`

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `mailSender` | `JavaMailSender` | [L39](../backend/src/main/java/com/utn/bolsines/servicio/CorreoUbicacionBolsin.java#L39) |
| - | `remitente` | `String` | [L41](../backend/src/main/java/com/utn/bolsines/servicio/CorreoUbicacionBolsin.java#L41) |
| - | `simulado` | `boolean` | [L43](../backend/src/main/java/com/utn/bolsines/servicio/CorreoUbicacionBolsin.java#L43) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `CorreoUbicacionBolsin` | `mailSender: JavaMailSender`, `remitente: String`, `simulado: boolean` | *(constructor)* | [L45](../backend/src/main/java/com/utn/bolsines/servicio/CorreoUbicacionBolsin.java#L45) |
| + | `enviarCorreo` | `datos: DatosNotificacion` | `void` | [L62](../backend/src/main/java/com/utn/bolsines/servicio/CorreoUbicacionBolsin.java#L62) |
| ~ | `armarAsunto` | `datos: DatosNotificacion` | `String` | [L95](../backend/src/main/java/com/utn/bolsines/servicio/CorreoUbicacionBolsin.java#L95) |
| ~ | `armarCuerpo` | `datos: DatosNotificacion` | `String` | [L107](../backend/src/main/java/com/utn/bolsines/servicio/CorreoUbicacionBolsin.java#L107) |
| - | `coordenadas` | `datos: DatosNotificacion` | `String` | [L134](../backend/src/main/java/com/utn/bolsines/servicio/CorreoUbicacionBolsin.java#L134) |
| - | `formatear` | `fechaHora: LocalDateTime` | `String` | [L138](../backend/src/main/java/com/utn/bolsines/servicio/CorreoUbicacionBolsin.java#L138) |
| - | `textoONulo` | `texto: String` | `String` | [L142](../backend/src/main/java/com/utn/bolsines/servicio/CorreoUbicacionBolsin.java#L142) |
| - | `registrarEvidencia` | `datos: DatosNotificacion`, `estado: String` | `void` | [L150](../backend/src/main/java/com/utn/bolsines/servicio/CorreoUbicacionBolsin.java#L150) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| - | `log` | `Logger` | [L35](../backend/src/main/java/com/utn/bolsines/servicio/CorreoUbicacionBolsin.java#L35) |
| - | `FORMATO_FECHA_HORA` | `DateTimeFormatter` | [L37](../backend/src/main/java/com/utn/bolsines/servicio/CorreoUbicacionBolsin.java#L37) |

</details>

<a id="openstreetmapservice"></a>
### OpenStreetMapService

`com.utn.bolsines.servicio` · class · [OpenStreetMapService.java:27](../backend/src/main/java/com/utn/bolsines/servicio/OpenStreetMapService.java#L27) · `implements InterfazGoogleMaps`

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `obtenerMapa` | `ubicaciones: List<InterfazGoogleMaps.Ubicacion>` | `Mapa` | [L39](../backend/src/main/java/com/utn/bolsines/servicio/OpenStreetMapService.java#L39) |
| ~ | `calcularZoom` *(static)* | `cantidad: int`, `amplitudLatitud: double`, `amplitudLongitud: double` | `int` | [L79](../backend/src/main/java/com/utn/bolsines/servicio/OpenStreetMapService.java#L79) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| + | `ZOOM_MAXIMO` | `int` | [L30](../backend/src/main/java/com/utn/bolsines/servicio/OpenStreetMapService.java#L30) |
| + | `ZOOM_MINIMO` | `int` | [L33](../backend/src/main/java/com/utn/bolsines/servicio/OpenStreetMapService.java#L33) |
| + | `ZOOM_UNA_UBICACION` | `int` | [L36](../backend/src/main/java/com/utn/bolsines/servicio/OpenStreetMapService.java#L36) |

</details>

<a id="passwordhasher"></a>
### PasswordHasher

`com.utn.bolsines.servicio` · class · [PasswordHasher.java:38](../backend/src/main/java/com/utn/bolsines/servicio/PasswordHasher.java#L38)

**Atributos**

| Vis. | Atributo | Tipo | Código |
| :-: | --- | --- | --- |
| - | `aleatorio` | `SecureRandom` | [L53](../backend/src/main/java/com/utn/bolsines/servicio/PasswordHasher.java#L53) |

**Métodos**

| Vis. | Método | Parámetros | Retorno | Código |
| :-: | --- | --- | --- | --- |
| + | `hash` | `password: String` | `String` | [L62](../backend/src/main/java/com/utn/bolsines/servicio/PasswordHasher.java#L62) |
| + | `matches` | `password: String`, `hashGuardado: String` | `boolean` | [L82](../backend/src/main/java/com/utn/bolsines/servicio/PasswordHasher.java#L82) |
| - | `derivar` | `password: String`, `sal: byte[]`, `iteraciones: int`, `bits: int` | `byte[]` | [L107](../backend/src/main/java/com/utn/bolsines/servicio/PasswordHasher.java#L107) |
| + | `toString` | — | `String` | [L121](../backend/src/main/java/com/utn/bolsines/servicio/PasswordHasher.java#L121) |

<details><summary>Constantes (static)</summary>

| Vis. | Constante | Tipo | Código |
| :-: | --- | --- | --- |
| + | `ITERACIONES` | `int` | [L41](../backend/src/main/java/com/utn/bolsines/servicio/PasswordHasher.java#L41) |
| + | `BITS_CLAVE` | `int` | [L44](../backend/src/main/java/com/utn/bolsines/servicio/PasswordHasher.java#L44) |
| - | `BYTES_SAL` | `int` | [L47](../backend/src/main/java/com/utn/bolsines/servicio/PasswordHasher.java#L47) |
| - | `PREFIJO` | `String` | [L49](../backend/src/main/java/com/utn/bolsines/servicio/PasswordHasher.java#L49) |
| - | `SEPARADOR` | `String` | [L50](../backend/src/main/java/com/utn/bolsines/servicio/PasswordHasher.java#L50) |
| - | `ALGORITMO` | `String` | [L51](../backend/src/main/java/com/utn/bolsines/servicio/PasswordHasher.java#L51) |

</details>
