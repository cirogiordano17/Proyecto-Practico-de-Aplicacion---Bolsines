package com.utn.bolsines.gestor;

import com.utn.bolsines.gestor.excepciones.ErrorDeNegocioException;
import com.utn.bolsines.modelo.Bolsin;
import com.utn.bolsines.modelo.CambioEstadoBolsin;
import com.utn.bolsines.modelo.ComisionMedica;
import com.utn.bolsines.modelo.DetalleRemito;
import com.utn.bolsines.modelo.Documentacion;
import com.utn.bolsines.modelo.Empleado;
import com.utn.bolsines.modelo.Remito;
import com.utn.bolsines.modelo.Rol;
import com.utn.bolsines.modelo.Sesion;
import com.utn.bolsines.modelo.Usuario;
import com.utn.bolsines.config.GpsProperties;
import com.utn.bolsines.config.SesionDelPedido;
import com.utn.bolsines.patrones.AdaptadorGeoPulseMTR900;
import com.utn.bolsines.patrones.AdaptadorNavTrackQX7A;
import com.utn.bolsines.patrones.AdaptadorXTR4500L;
import com.utn.bolsines.patrones.IAdaptadorGPS;
import com.utn.bolsines.repositorio.BolsinRepository;
import com.utn.bolsines.repositorio.EmpleadoRepository;
import com.utn.bolsines.repositorio.RemitoRepository;
import com.utn.bolsines.servicio.InterfazCUNotificarUbicacionBolsin;
import com.utn.bolsines.servicio.InterfazCUNotificarUbicacionBolsin.DatosNotificacion;
import com.utn.bolsines.servicio.InterfazCUNotificarUbicacionBolsin.DocumentoResumen;
import com.utn.bolsines.servicio.InterfazGoogleMaps;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Control del CU 36 — Consultar seguimiento de bolsines (RF-006 a RF-042).
 *
 * <p>Conserva los atributos y las operaciones de la estática de la 2da
 * entrega (Anexo A.5.2) y el orden de mensajes de su dinámica (RF-014d). Como esos atributos son el estado de <em>una ejecución</em>
 * del caso de uso (usuario logueado, colecciones cargadas, bolsín seleccionado,
 * mapa), el bean es <strong>prototype</strong>: el boundary crea una instancia
 * cuando el EB elige la opción y la conserva por sesión entre los pasos del caso
 * de uso ({@link EjecucionesConsultarSeguimiento}, D-25), así que dos sesiones
 * nunca comparten estado. No se usan campos estáticos ni
 * {@code ThreadLocal}.</p>
 *
 * <p>La v1 recorre la colección de bolsines ya cargada y, para cada bolsín, sus
 * cambios de estado, sin patrón Iterator (RF-022b, D-14): el filtro por
 * precinto normalizado y por CM destino se evalúa durante ese recorrido, igual
 * que la semántica que la fase 2 llevará a {@code comprobarFiltro()}
 * (RF-023 a RF-025). El estado del bolsín se resuelve con
 * {@link Bolsin#esEnviado()} y la cadena de cambios de estado (D-17), nunca se
 * deduce con una columna.</p>
 *
 * <p>El caso de uso es de <strong>solo lectura</strong> (RF-042): no cambia el
 * estado de bolsines, remitos ni documentación y no persiste la notificación
 * (D-8). Su único efecto externo es el correo que delega en
 * {@link InterfazCUNotificarUbicacionBolsin} (D-3) y, con el GPS, en el
 * patrón Adapter: el gestor es el <i>Client</i>, crea el adaptador del modelo
 * configurado en {@link #crearAdaptadorGPS()} y le envía la colección en una
 * sola llamada a {@link IAdaptadorGPS} (D-18, D-22). Los parámetros del mapa los calcula
 * {@link InterfazGoogleMaps}; el dibujo queda en el frontend (P-9).</p>
 *
 * <p><strong>Rol EB:</strong> el diagrama solo declara {@code Rol.esGCM()}, así
 * que el gestor compara el nombre del rol con la constante {@link Rol#EB} en
 * lugar de agregar una operación {@code esEB()} a la entidad.</p>
 */
@Service
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
@Transactional(readOnly = true)
public class GestorConsultarSeguimientoBolsines {

    private static final Logger log = LoggerFactory.getLogger(GestorConsultarSeguimientoBolsines.class);

    private static final String MENSAJE_SIN_PERMISO =
            "La sesión no tiene permiso para consultar el seguimiento de bolsines.";

    private static final String MENSAJE_SIN_PERMISO_BOLSIN =
            "No tiene permiso para consultar el bolsín indicado.";

    private static final String MENSAJE_SIN_ASIGNACION_CM =
            "El usuario no tiene una comisión médica asignada.";

    private static final String MENSAJE_PRECINTO_INVALIDO =
            "El número de precinto debe contener solo dígitos.";

    private static final String MENSAJE_BOLSIN_NO_ENCONTRADO =
            "No se encontró el bolsín indicado entre los de su comisión médica.";

    private static final String MENSAJE_BOLSIN_FUERA_DE_TRANSITO =
            "El bolsín ya no está en tránsito. Actualice el listado.";

    private static final String MENSAJE_SIN_UBICACION =
            "El bolsín no tiene coordenadas disponibles; no se puede notificar su ubicación.";

    private static final String MENSAJE_A1 =
            "No hay bolsines en tránsito para su comisión médica.";

    private static final String MENSAJE_A2 =
            "No hay bolsines con el precinto indicado.";

    private static final String MENSAJE_A3_TOTAL =
            "No se pudo obtener ninguna ubicación. Reintente.";

    private static final String MENSAJE_ERROR_CONFIGURACION_GPS =
            "La ubicación no está disponible por un error de configuración del GPS.";

    private static final String MENSAJE_LISTA_VACIA =
            "Debe indicar al menos un bolsín para consultar su ubicación.";

    // ------------------------------------------------------------------
    // Los 15 atributos del diagrama de la 2da entrega (Anexo A.5.2)
    // ------------------------------------------------------------------

    private Empleado usuarioLogueado;

    private String nombreCMUsuarioLogueado;

    private String codigoCM;

    private Empleado encontradoEmpleado;

    private List<Bolsin> arrayBolsinesCMOrigen = new ArrayList<>();

    private List<Bolsin> arrayBolsinesEnviados = new ArrayList<>();

    private CambioEstadoBolsin cambioEstadoActualBolsin;

    /**
     * Clave de API del modelo de GPS configurado, que el gestor entrega al
     * adaptador al crearlo (D-22). <strong>Nunca se registra ni se
     * devuelve</strong> (NRF-006).
     */
    private String apiKey;

    /**
     * Filas {@code [numero, latitud, longitud, fechaHora]} que devolvió el
     * adaptador en la última consulta (D-18). Conserva el nombre del diagrama.
     */
    private String[][] datosLocalizacionJSON = new String[0][];

    /** Mapa que arma la interfaz de mapas; {@code Object} como en el diagrama (D-28). */
    private Object mapaObject;

    private Bolsin bolsinSeleccionado;

    private ComisionMedica destinoCMBolsinSeleccionado;

    private String emailGCM;

    /** Adaptador que crea {@link #crearAdaptadorGPS()}; nulo si el GPS no está configurado (D-26). */
    private IAdaptadorGPS adaptadorGPS;

    /** Números de los bolsines que se envían al adaptador; los arma {@link #obtenerNroBolsin(Bolsin[])} (D-32). */
    private int[] nroBolsines = new int[0];

    // ------------------------------------------------------------------
    // Apoyo de la implementación (no figura en los diagramas, D-23)
    // ------------------------------------------------------------------

    /**
     * Últimas ubicaciones obtenidas en esta ejecución, para reutilizarlas al
     * notificar sin volver a consultar el GPS (RF-031) y para el reintento
     * (RF-039).
     */
    private final Map<Integer, InterfazGoogleMaps.Ubicacion> ultimasUbicaciones = new HashMap<>();

    /**
     * Bolsines de la consulta al GPS en curso: los en tránsito, los del
     * reintento o el de la notificación. De ellos salen los números y, para
     * NavTrack, los códigos de CM destino que recibe el adaptador (D-32).
     */
    private Bolsin[] bolsinesAConsultar = new Bolsin[0];

    private final GestorSesion gestorSesion;

    private final EmpleadoRepository empleadoRepository;

    private final BolsinRepository bolsinRepository;

    private final RemitoRepository remitoRepository;

    private final InterfazCUNotificarUbicacionBolsin interfazCUNotificarUbicacionBolsin;

    private final InterfazGoogleMaps interfazGoogleMaps;

    private final Clock clock;

    private final GpsProperties gpsProperties;

    private final SesionDelPedido sesionDelPedido;

    public GestorConsultarSeguimientoBolsines(GestorSesion gestorSesion, EmpleadoRepository empleadoRepository,
                                              BolsinRepository bolsinRepository, RemitoRepository remitoRepository,
                                              InterfazCUNotificarUbicacionBolsin interfazCUNotificarUbicacionBolsin,
                                              InterfazGoogleMaps interfazGoogleMaps, Clock clock,
                                              GpsProperties gpsProperties, SesionDelPedido sesionDelPedido) {
        this.gestorSesion = gestorSesion;
        this.empleadoRepository = empleadoRepository;
        this.bolsinRepository = bolsinRepository;
        this.remitoRepository = remitoRepository;
        this.interfazCUNotificarUbicacionBolsin = interfazCUNotificarUbicacionBolsin;
        this.interfazGoogleMaps = interfazGoogleMaps;
        this.clock = clock;
        this.gpsProperties = gpsProperties;
        this.sesionDelPedido = sesionDelPedido;
    }

    // ------------------------------------------------------------------
    // Operaciones de los diagramas
    // ------------------------------------------------------------------

    /**
     * Operación de la dinámica (RF-014d, D-24, D-26): ejecuta el flujo completo
     * hasta las ubicaciones en una sola operación —los métodos del análisis,
     * {@link #solicitarDatosLocalizacion()} y el mapa— y devuelve los datos al
     * boundary, como hace la cátedra en lugar de mensajes a la pantalla.
     *
     * @return CM, bolsines en tránsito, CM destino, ubicaciones, mapa y el
     *         mensaje de A1, A3 o error de configuración
     */
    public ResultadoConsulta tomarOpcionConsultarUbicacionBolsines() {
        comprobarEBLogueadoYBuscarSuCM();
        obtenerBolsinesCMUsuarioLogueado();
        obtenerBolsinesEnviados();
        if (arrayBolsinesEnviados.isEmpty()) {
            return armarResultadoConsulta(arrayBolsinesEnviados, null, null, null);
        }
        solicitarDatosLocalizacion();
        ResultadoUbicaciones ubicaciones = armarResultadoUbicaciones(
                arrayBolsinesEnviados.stream().map(Bolsin::getNumeroBolsin).toList());
        return armarResultadoConsulta(arrayBolsinesEnviados, null, null, ubicaciones);
    }

    /**
     * Operación del diagrama (RF-006 a RF-008, CL-001), con los mensajes de la
     * dinámica del análisis (D-31): a la sesión actual le pide
     * {@code getUsuarioLogueado()}, recorre los empleados con
     * {@code esTuUsuario()} y al encontrado le pide {@code obtenerNombreCM()}.
     * Además comprueba que el rol sea Encargado de Bolsines y que tenga una CM
     * asignada. La sesión sale de {@link SesionDelPedido} (P-21).
     *
     * @throws ErrorDeNegocioException {@code SESION_INVALIDA},
     *                                 {@code SIN_PERMISO} o
     *                                 {@code SIN_ASIGNACION_CM} según corresponda
     */
    public void comprobarEBLogueadoYBuscarSuCM() {
        Sesion actual = gestorSesion.buscarSesionActual(sesionDelPedido.sesionId());
        Usuario usuario = actual.getUsuarioLogueado();
        encontradoEmpleado = null;
        for (Empleado empleado : empleadoRepository.findAll()) {
            if (empleado.esTuUsuario(usuario)) {
                encontradoEmpleado = empleado;
                break;
            }
        }
        if (encontradoEmpleado == null) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.SIN_PERMISO, MENSAJE_SIN_PERMISO);
        }
        usuarioLogueado = encontradoEmpleado;
        Rol rol = encontradoEmpleado.getRol();
        if (rol == null || !Rol.EB.equals(rol.getNombre())) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.SIN_PERMISO, MENSAJE_SIN_PERMISO);
        }
        Empleado.DatosCM comision = encontradoEmpleado.obtenerNombreCM();
        if (comision == null) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.SIN_ASIGNACION_CM,
                    MENSAJE_SIN_ASIGNACION_CM);
        }
        nombreCMUsuarioLogueado = comision.nombre();
        codigoCM = comision.codigo();
    }

    /**
     * Operación del diagrama (RF-011), con el loop "Recorrer Bolsines" del
     * análisis (D-31): recorre los bolsines y le pregunta a cada uno
     * {@code obtenerBolsinXCMOrigen()}, que a su vez le pregunta a su CM
     * origen {@code esTuNombre()}.
     */
    public void obtenerBolsinesCMUsuarioLogueado() {
        arrayBolsinesCMOrigen = new ArrayList<>();
        for (Bolsin bolsin : bolsinRepository.findAllByOrderByNumeroBolsinAsc()) {
            if (bolsin.obtenerBolsinXCMOrigen(nombreCMUsuarioLogueado)) {
                arrayBolsinesCMOrigen.add(bolsin);
            }
        }
    }

    /**
     * Operación del diagrama (RF-010, RF-022b, D-17), con el loop "Recorrer
     * Bolsines X Estado" del análisis (D-31): recorre la colección ya cargada y
     * le pregunta a cada bolsín {@code obtenerBolsinesEnviado()}, que resuelve
     * la cadena {@code buscarCambioEstadoActual() → *sosActual() →
     * sosEnviado() → esEnviado()}. Si un bolsín tiene más de un cambio vigente,
     * informa la inconsistencia y sigue con el más reciente (CL-003).
     */
    public void obtenerBolsinesEnviados() {
        arrayBolsinesEnviados = new ArrayList<>();
        for (Bolsin bolsin : arrayBolsinesCMOrigen) {
            cambioEstadoActualBolsin = bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado());
            if (contarCambiosVigentes(bolsin) > 1) {
                log.warn("El bolsín {} tiene más de un cambio de estado vigente; se toma el más reciente (CL-003).",
                        bolsin.getNumeroBolsin());
            }
            if (bolsin.obtenerBolsinesEnviado()) {
                arrayBolsinesEnviados.add(bolsin);
            }
        }
    }

    /**
     * Operación de la 2da entrega (RF-014, RF-014d, D-26, D-32): consulta al
     * GPS por todos los bolsines en tránsito ya cargados
     * ({@code arrayBolsinesEnviados}) con la secuencia de la dinámica (ver
     * {@link #consultarGPS()}). Las filas quedan en
     * {@code datosLocalizacionJSON}. Sin GPS configurado no consulta y deja las
     * filas vacías (RF-016b).
     */
    public void solicitarDatosLocalizacion() {
        bolsinesAConsultar = arrayBolsinesEnviados.toArray(new Bolsin[0]);
        consultarGPS();
    }

    /**
     * Secuencia de la dinámica de la 2da entrega (D-32) sobre
     * {@code bolsinesAConsultar}: {@code crearAdaptadorGPS()} →
     * {@code obtenerNroBolsin(bolsines)} →
     * {@code adaptadorGPS.obtenerDatosLocalizacion(nroBolsines)}. El adaptador
     * recibe solo números y no habla con la entidad {@code Bolsin}.
     */
    private void consultarGPS() {
        crearAdaptadorGPS();
        if (adaptadorGPS == null) {
            datosLocalizacionJSON = new String[0][];
            return;
        }
        nroBolsines = obtenerNroBolsin(bolsinesAConsultar);
        String[][] filas = adaptadorGPS.obtenerDatosLocalizacion(nroBolsines);
        datosLocalizacionJSON = filas == null ? new String[0][] : filas;
        // --- Versión anterior a D-32: el adaptador recibía los bolsines (commit f927f57).
        // String[][] filas = adaptadorGPS.obtenerDatosLocalizacion(bolsinesAConsultar);
    }

    /**
     * Operación de la 2da entrega (D-32): números de los bolsines, en el mismo
     * orden, que el gestor le pide a cada uno con {@code getNumeroBolsin()}.
     * El retorno se guarda en el atributo {@code nroBolsines}.
     */
    public int[] obtenerNroBolsin(Bolsin[] bolsines) {
        int[] nroBolsines = new int[bolsines.length];
        for (int i = 0; i < bolsines.length; i++) {
            nroBolsines[i] = bolsines[i].getNumeroBolsin();
        }
        return nroBolsines;
    }

    /**
     * Apoyo del NavTrack QX-7A (D-32): códigos de CM destino, en el mismo
     * orden que {@link #obtenerNroBolsin(Bolsin[])}, que el gestor le pide a
     * cada bolsín con {@code obtenerCodigoCMDestino()}.
     */
    private String[] obtenerCodigoCMDestino(Bolsin[] bolsines) {
        String[] codigos = new String[bolsines.length];
        for (int i = 0; i < bolsines.length; i++) {
            codigos[i] = bolsines[i].obtenerCodigoCMDestino();
        }
        return codigos;
    }

    /**
     * Operación de la 2da entrega (D-18, D-22, D-26): único punto donde el
     * gestor conoce los adaptadores concretos. Crea con {@code new} el del
     * modelo configurado —con la clave de ese modelo; para XTR-4500L, el
     * código de la CM del usuario logueado, y para NavTrack QX-7A, los códigos
     * de CM destino de {@code bolsinesAConsultar} (D-32)— y lo guarda en
     * {@code adaptadorGPS}. Es de uso único por consulta (RF-014c). Si falta el
     * modelo o su clave, registra el error (sin la clave) y deja
     * {@code adaptadorGPS} en {@code null} (RF-016b, CL-020).
     */
    public void crearAdaptadorGPS() {
        Optional<GpsProperties.ModeloGps> modelo = gpsProperties.modeloConfigurado();
        Optional<String> clave = gpsProperties.claveDelModeloConfigurado();
        if (modelo.isEmpty() || clave.isEmpty()) {
            log.error("El GPS no está configurado: falta un modelo válido en app.gps.modelo o la clave de ese modelo.");
            adaptadorGPS = null;
            apiKey = null;
            return;
        }
        apiKey = clave.get();
        adaptadorGPS = switch (modelo.get()) {
            case XTR_4500L -> new AdaptadorXTR4500L(apiKey, codigoCM);
            case NAVTRACK_QX_7A -> new AdaptadorNavTrackQX7A(apiKey, obtenerCodigoCMDestino(bolsinesAConsultar));
            // Versión anterior a D-32: case NAVTRACK_QX_7A -> new AdaptadorNavTrackQX7A(apiKey);
            case GEOPULSE_MTR_900 -> new AdaptadorGeoPulseMTR900(apiKey);
        };
    }

    /**
     * Reintento de A3 (RF-039, fuera de la dinámica): consulta solo los
     * bolsines indicados, que deben estar entre los bolsines en tránsito ya
     * cargados, con un adaptador nuevo (RF-014c).
     *
     * @throws ErrorDeNegocioException {@code SOLICITUD_INVALIDA} si la lista
     *                                 está vacía o tiene un número inválido, y
     *                                 {@code SIN_PERMISO} si algún bolsín no es
     *                                 de la CM del usuario o no está en tránsito
     */
    public ResultadoUbicaciones reintentarDatosLocalizacion(List<Integer> numeros) {
        List<Integer> solicitados = exigirNumeros(numeros);
        List<Bolsin> pedidos = new ArrayList<>();
        for (Integer numero : solicitados) {
            pedidos.add(bolsinEnTransito(numero));
        }
        bolsinesAConsultar = pedidos.toArray(new Bolsin[0]);
        consultarGPS();
        return armarResultadoUbicaciones(solicitados);
    }

    /**
     * Operación del diagrama (RF-019, RF-049, P-9): pide los parámetros del
     * mapa a la frontera y los guarda en {@code mapaObject}. Sin ubicaciones la
     * implementación devuelve {@code null} (RF-038).
     *
     * @param ubicaciones ubicaciones válidas obtenidas del GPS
     * @return los parámetros del mapa, o {@code null} si no hay ubicaciones
     */
    public InterfazGoogleMaps.Mapa obtenerMapa(List<InterfazGoogleMaps.Ubicacion> ubicaciones) {
        InterfazGoogleMaps.Mapa mapa = interfazGoogleMaps.obtenerMapa(ubicaciones);
        mapaObject = mapa;
        return mapa;
    }

    /**
     * Operación del diagrama (RF-021 a RF-025): aplica los filtros por precinto
     * normalizado y CM destino durante el recorrido directo de la colección ya
     * cargada, con Y lógico. No modifica {@link #arrayBolsinesEnviados}, así que
     * limpiar los filtros vuelve a mostrar todos los bolsines sin otra consulta
     * (RF-026).
     *
     * @param precinto        filtro por precinto; nulo o en blanco lo desactiva
     * @param codigoCmDestino filtro por código de CM destino; nulo o en blanco
     *                        lo desactiva
     * @return los bolsines que satisfacen ambos filtros, con el mensaje de A2
     *         si el precinto no coincide con ninguno; como en el ejemplo de la
     *         cátedra, al boundary se le devuelven datos y no entidades (D-24)
     * @throws ErrorDeNegocioException {@code PRECINTO_INVALIDO} si el precinto
     *                                 informado no es numérico (CL-006)
     */
    public ResultadoConsulta tomarSeleccionBolsinYFiltros(String precinto, String codigoCmDestino) {
        String precintoNormalizado = normalizarPrecinto(precinto);
        String cmDestino = normalizarCodigoCM(codigoCmDestino);
        List<Bolsin> filtrados = new ArrayList<>();
        for (Bolsin bolsin : arrayBolsinesEnviados) {
            cambioEstadoActualBolsin = bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado());
            if (precintoNormalizado != null && !precintoNormalizado.equals(precintoVigente(bolsin))) {
                continue;
            }
            if (cmDestino != null && (bolsin.getDestino() == null
                    || !cmDestino.equals(bolsin.getDestino().getCodigo()))) {
                continue;
            }
            filtrados.add(bolsin);
        }
        return armarResultadoConsulta(filtrados, precintoNormalizado, cmDestino, null);
    }

    /**
     * Operación del diagrama (RF-029, RF-030): toma la confirmación del EB,
     * resuelve el bolsín, su CM destino y el correo del GCM, notifica y cierra
     * el caso de uso. Un solo envío por confirmación (CL-005): el gestor no
     * reenvía sin una nueva confirmación.
     *
     * @param numeroBolsin bolsín confirmado por el EB
     * @return el resultado de la notificación
     */
    @Transactional
    public ResultadoNotificacion tomarConfirmacion(int numeroBolsin) {
        prepararNotificacion(numeroBolsin);
        ResultadoNotificacion resultado = notificarGCMDestino();
        finCU();
        return resultado;
    }

    /**
     * Operación del diagrama (RF-030, RF-031, RF-031b, RF-033, RF-034): arma los
     * datos y delega el envío en {@link InterfazCUNotificarUbicacionBolsin}.
     * Reutiliza la última ubicación obtenida en la ejecución; si no la tiene, la
     * pide al GPS (RF-037, RF-038).
     *
     * @return el resultado de la notificación
     * @throws ErrorDeNegocioException {@code SIN_UBICACION} o {@code ERROR_CORREO}
     */
    @Transactional
    public ResultadoNotificacion notificarGCMDestino() {
        if (bolsinSeleccionado == null || emailGCM == null) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.BOLSIN_NO_ENCONTRADO,
                    MENSAJE_BOLSIN_NO_ENCONTRADO);
        }
        int numero = bolsinSeleccionado.getNumeroBolsin();
        InterfazGoogleMaps.Ubicacion ubicacion = ubicacionDe(bolsinSeleccionado);
        if (ubicacion == null) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.SIN_UBICACION, MENSAJE_SIN_UBICACION);
        }
        LocalDateTime fechaHoraNotificacion = LocalDateTime.now(clock);
        DatosNotificacion datos = new DatosNotificacion(emailGCM, numero,
                Objects.toString(bolsinSeleccionado.getNumeroPrecinto(), null),
                nombreDe(bolsinSeleccionado.getOrigen()), nombreDe(destinoCMBolsinSeleccionado),
                ubicacion.latitud(), ubicacion.longitud(), ubicacion.fechaHoraActualizacion(),
                fechaHoraNotificacion, documentacionDe(numero));
        try {
            interfazCUNotificarUbicacionBolsin.enviarCorreo(datos);
        } catch (ErrorDeNegocioException e) {
            throw e;
        } catch (RuntimeException e) {
            log.error("Falló la notificación de ubicación del bolsín {} al GCM de {}", numero,
                    nombreDe(destinoCMBolsinSeleccionado), e);
            throw new ErrorDeNegocioException(ErrorDeNegocioException.ERROR_CORREO,
                    "No se pudo enviar el correo de notificación al GCM. Reintente.", e);
        }
        return new ResultadoNotificacion(emailGCM, numero, fechaHoraNotificacion, informarEjecucionExitosa());
    }

    /**
     * Operación del diagrama (RF-032): mensaje de éxito que el controller
     * devuelve al EB.
     *
     * @return mensaje en español con el bolsín notificado y la CM destino
     */
    public String informarEjecucionExitosa() {
        if (bolsinSeleccionado == null) {
            return "La notificación se completó correctamente.";
        }
        return "Se informó la ubicación del bolsín " + bolsinSeleccionado.getNumeroBolsin()
                + " al GCM de " + codigoDe(destinoCMBolsinSeleccionado) + ".";
    }

    /**
     * Operación del diagrama (RF-032, RF-040, RF-041): cierra la ejecución y
     * vacía los campos de trabajo.
     */
    public void finCU() {
        usuarioLogueado = null;
        nombreCMUsuarioLogueado = null;
        codigoCM = null;
        encontradoEmpleado = null;
        arrayBolsinesCMOrigen = new ArrayList<>();
        arrayBolsinesEnviados = new ArrayList<>();
        cambioEstadoActualBolsin = null;
        datosLocalizacionJSON = new String[0][];
        mapaObject = null;
        bolsinSeleccionado = null;
        destinoCMBolsinSeleccionado = null;
        emailGCM = null;
        apiKey = null;
        adaptadorGPS = null;
        nroBolsines = new int[0];
        bolsinesAConsultar = new Bolsin[0];
        ultimasUbicaciones.clear();
    }

    // ------------------------------------------------------------------
    // Apoyo
    // ------------------------------------------------------------------

    /** Adaptador creado por la última consulta (para los tests). */
    IAdaptadorGPS adaptadorGPS() {
        return adaptadorGPS;
    }

    /** Permite que los tests del gestor reemplacen el adaptador al redefinir {@link #crearAdaptadorGPS()}. */
    void usarAdaptadorGPS(IAdaptadorGPS adaptador) {
        this.adaptadorGPS = adaptador;
    }

    private void prepararNotificacion(int numeroBolsin) {
        Bolsin bolsin = bolsinRepository.findByNumeroBolsin(numeroBolsin)
                .orElseThrow(() -> new ErrorDeNegocioException(ErrorDeNegocioException.BOLSIN_NO_ENCONTRADO,
                        MENSAJE_BOLSIN_NO_ENCONTRADO));
        if (!bolsin.obtenerBolsinXCMOrigen(nombreCMUsuarioLogueado)) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.BOLSIN_NO_ENCONTRADO,
                    MENSAJE_BOLSIN_NO_ENCONTRADO);
        }
        if (!bolsin.obtenerBolsinesEnviado()) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.BOLSIN_FUERA_DE_TRANSITO,
                    MENSAJE_BOLSIN_FUERA_DE_TRANSITO);
        }
        bolsinSeleccionado = bolsin;
        destinoCMBolsinSeleccionado = bolsin.obtenerCMDestino();
        if (destinoCMBolsinSeleccionado == null || destinoCMBolsinSeleccionado.getCodigo() == null) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.SIN_GCM,
                    "El bolsín no tiene una comisión médica de destino a la que notificar.");
        }
        emailGCM = buscarEmailGCMDestino();
    }

    /**
     * Loop "Recorrer Empleados CM Destino" del análisis (RF-030, D-31): a cada
     * empleado le pregunta {@code esTuCM()} y {@code sosGCM()} (que delega en
     * {@code rol.esGCM()}) y al primero que cumple le pide {@code getEmail()}.
     */
    private String buscarEmailGCMDestino() {
        for (Empleado empleado : empleadoRepository.findAll()) {
            if (empleado.esTuCM(destinoCMBolsinSeleccionado) && empleado.sosGCM()) {
                String email = empleado.getEmail();
                if (email == null || email.isBlank()) {
                    throw new ErrorDeNegocioException(ErrorDeNegocioException.SIN_CORREO_GCM,
                            "El GCM de la comisión médica de destino no tiene correo electrónico registrado.");
                }
                return email;
            }
        }
        throw new ErrorDeNegocioException(ErrorDeNegocioException.SIN_GCM,
                "La comisión médica de destino no tiene un GCM asignado.");
    }

    private List<Integer> exigirNumeros(List<Integer> numeros) {
        if (numeros == null) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.SOLICITUD_INVALIDA, MENSAJE_LISTA_VACIA);
        }
        List<Integer> solicitados = numeros.stream().filter(Objects::nonNull).distinct().toList();
        if (solicitados.isEmpty()) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.SOLICITUD_INVALIDA, MENSAJE_LISTA_VACIA);
        }
        for (Integer numero : solicitados) {
            if (numero <= 0) {
                throw new ErrorDeNegocioException(ErrorDeNegocioException.SOLICITUD_INVALIDA,
                        "El número de bolsín debe ser mayor que cero.");
            }
        }
        return solicitados;
    }

    /** El bolsín pedido debe estar entre los bolsines en tránsito ya cargados de la CM del usuario. */
    private Bolsin bolsinEnTransito(int numero) {
        for (Bolsin bolsin : arrayBolsinesEnviados) {
            if (bolsin.getNumeroBolsin() == numero) {
                return bolsin;
            }
        }
        throw new ErrorDeNegocioException(ErrorDeNegocioException.SIN_PERMISO, MENSAJE_SIN_PERMISO_BOLSIN);
    }

    /**
     * Arma el resultado de ubicaciones a partir de {@code datosLocalizacionJSON}:
     * los bolsines sin fila quedan sin ubicación (RF-017), se actualiza el mapa
     * y la memoria de la ejecución.
     */
    private ResultadoUbicaciones armarResultadoUbicaciones(List<Integer> numeros) {
        if (adaptadorGPS == null) {
            numeros.forEach(ultimasUbicaciones::remove);
            mapaObject = null;
            List<SinUbicacionResumen> todos = numeros.stream().map(SinUbicacionResumen::new).toList();
            return new ResultadoUbicaciones(List.of(), todos, null, MENSAJE_ERROR_CONFIGURACION_GPS);
        }
        Map<Integer, InterfazGoogleMaps.Ubicacion> obtenidas = ubicacionesDeLasFilas(numeros);
        List<InterfazGoogleMaps.Ubicacion> ubicaciones = new ArrayList<>();
        List<SinUbicacionResumen> sinUbicacion = new ArrayList<>();
        for (Integer numero : numeros) {
            InterfazGoogleMaps.Ubicacion ubicacion = obtenidas.get(numero);
            if (ubicacion != null) {
                ubicaciones.add(ubicacion);
                ultimasUbicaciones.put(numero, ubicacion);
            } else {
                sinUbicacion.add(new SinUbicacionResumen(numero));
                ultimasUbicaciones.remove(numero);
            }
        }
        InterfazGoogleMaps.Mapa mapa = obtenerMapa(ubicaciones);
        return new ResultadoUbicaciones(List.copyOf(ubicaciones), List.copyOf(sinUbicacion), mapa,
                mensajeUbicaciones(ubicaciones.size(), sinUbicacion.size()));
    }

    /** Convierte las filas en ubicaciones y descarta las de bolsines no pedidos o mal formadas. */
    private Map<Integer, InterfazGoogleMaps.Ubicacion> ubicacionesDeLasFilas(List<Integer> pedidos) {
        Map<Integer, InterfazGoogleMaps.Ubicacion> ubicaciones = new LinkedHashMap<>();
        for (String[] fila : datosLocalizacionJSON) {
            InterfazGoogleMaps.Ubicacion ubicacion = aUbicacion(fila);
            if (ubicacion != null && pedidos.contains(ubicacion.numeroBolsin())) {
                ubicaciones.putIfAbsent(ubicacion.numeroBolsin(), ubicacion);
            }
        }
        return ubicaciones;
    }

    private InterfazGoogleMaps.Ubicacion ubicacionDe(Bolsin bolsin) {
        InterfazGoogleMaps.Ubicacion enMemoria = ultimasUbicaciones.get(bolsin.getNumeroBolsin());
        if (enMemoria != null) {
            return enMemoria;
        }
        bolsinesAConsultar = new Bolsin[] {bolsin};
        consultarGPS();
        if (adaptadorGPS == null) {
            return null;
        }
        InterfazGoogleMaps.Ubicacion ubicacion = ubicacionesDeLasFilas(List.of(bolsin.getNumeroBolsin()))
                .get(bolsin.getNumeroBolsin());
        if (ubicacion != null) {
            ultimasUbicaciones.put(bolsin.getNumeroBolsin(), ubicacion);
        }
        return ubicacion;
    }

    private static InterfazGoogleMaps.Ubicacion aUbicacion(String[] fila) {
        if (fila == null || fila.length != 4) {
            return null;
        }
        try {
            return new InterfazGoogleMaps.Ubicacion(Integer.parseInt(fila[0]), Double.parseDouble(fila[1]),
                    Double.parseDouble(fila[2]), LocalDateTime.parse(fila[3]));
        } catch (RuntimeException filaInvalida) {
            return null;
        }
    }

    private List<DocumentoResumen> documentacionDe(int numeroBolsin) {
        List<DocumentoResumen> documentos = new ArrayList<>();
        for (Remito remito : remitoRepository.findByBolsinNumeroBolsin(numeroBolsin)) {
            for (DetalleRemito detalle : remito.getDetalles()) {
                Documentacion documentacion = detalle.getDocumentacion();
                if (documentacion == null) {
                    continue;
                }
                String tipo = documentacion.getTipoDocumento() == null
                        ? null : documentacion.getTipoDocumento().getNombre();
                documentos.add(new DocumentoResumen(tipo, documentacion.getNumero()));
            }
        }
        return documentos;
    }

    private ResultadoConsulta armarResultadoConsulta(List<Bolsin> filtrados, String precintoNormalizado,
                                                     String cmDestino, ResultadoUbicaciones ubicaciones) {
        String mensaje = null;
        if (arrayBolsinesEnviados.isEmpty()) {
            mensaje = MENSAJE_A1;
        } else if (filtrados.isEmpty() && precintoNormalizado != null) {
            mensaje = MENSAJE_A2;
        } else if (ubicaciones != null) {
            mensaje = ubicaciones.mensaje();
        }
        List<BolsinResumen> bolsines = filtrados.stream().map(this::resumirBolsin).toList();
        return new ResultadoConsulta(
                new ComisionResumen(codigoCM, nombreCMUsuarioLogueado),
                arrayBolsinesEnviados.size(), filtrados.size(),
                new FiltrosAplicados(precintoNormalizado, cmDestino),
                comisionesDestino(), bolsines, ubicaciones, mensaje);
    }

    private BolsinResumen resumirBolsin(Bolsin bolsin) {
        CambioEstadoBolsin actual = bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado());
        String estado = actual == null || actual.getEstado() == null ? null : actual.getEstado().getNombre();
        LocalDateTime fechaHora = actual == null ? null : actual.getFechaHoraInicio();
        return new BolsinResumen(bolsin.getNumeroBolsin(), Objects.toString(bolsin.getNumeroPrecinto(), null),
                resumirComision(bolsin.getOrigen()), resumirComision(bolsin.getDestino()), estado, fechaHora);
    }

    private List<ComisionResumen> comisionesDestino() {
        Map<String, ComisionResumen> unicas = new LinkedHashMap<>();
        for (Bolsin bolsin : arrayBolsinesEnviados) {
            ComisionMedica destino = bolsin.getDestino();
            if (destino != null && destino.getCodigo() != null) {
                unicas.putIfAbsent(destino.getCodigo(), resumirComision(destino));
            }
        }
        return unicas.values().stream()
                .sorted(Comparator.comparing(ComisionResumen::nombre,
                        Comparator.nullsLast(String::compareTo)))
                .toList();
    }

    private ComisionResumen resumirComision(ComisionMedica comision) {
        return comision == null ? null : new ComisionResumen(comision.getCodigo(), comision.getNombre());
    }

    private String nombreDe(ComisionMedica comision) {
        return comision == null ? "sin comisión médica" : comision.getNombre();
    }

    private String codigoDe(ComisionMedica comision) {
        return comision == null || comision.getCodigo() == null ? "sin comisión médica" : comision.getCodigo();
    }

    private long contarCambiosVigentes(Bolsin bolsin) {
        if (bolsin.getCambioEstado() == null) {
            return 0;
        }
        return bolsin.getCambioEstado().stream().filter(CambioEstadoBolsin::sosActual).count();
    }

    /**
     * Normaliza el precinto del filtro (D-10, RF-023): quita espacios y ceros a
     * la izquierda y exige solo dígitos. Vacío o nulo desactiva el filtro.
     */
    private String normalizarPrecinto(String precinto) {
        if (precinto == null || precinto.isBlank()) {
            return null;
        }
        String comprimido = precinto.trim();
        if (!comprimido.matches("[0-9]+")) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.PRECINTO_INVALIDO,
                    MENSAJE_PRECINTO_INVALIDO);
        }
        return comprimido.replaceFirst("^0+(?!$)", "");
    }

    /** Precinto vigente como texto, para compararlo con el filtro normalizado (CL-009). */
    private String precintoVigente(Bolsin bolsin) {
        Integer guardado = bolsin.getNumeroPrecinto();
        if (guardado == null) {
            log.warn("El bolsín {} está en tránsito sin precinto registrado (CL-009).", bolsin.getNumeroBolsin());
            return null;
        }
        return String.valueOf(guardado);
    }

    private String normalizarCodigoCM(String codigo) {
        return codigo == null || codigo.isBlank() ? null : codigo.trim();
    }

    private String mensajeUbicaciones(int obtenidas, int sinUbicacion) {
        if (sinUbicacion == 0) {
            return null;
        }
        if (obtenidas == 0) {
            return MENSAJE_A3_TOTAL;
        }
        return sinUbicacion == 1
                ? "No se pudo obtener la ubicación de 1 bolsín."
                : "No se pudo obtener la ubicación de " + sinUbicacion + " bolsines.";
    }

    // ------------------------------------------------------------------
    // Resultados que consume el controller (T8)
    // ------------------------------------------------------------------

    /** Comisión médica resumida para las respuestas del CU. */
    public record ComisionResumen(String codigo, String nombre) {
    }

    /** Bolsín del listado con su estado actual y la fecha/hora del último cambio (RF-020, RF-027). */
    public record BolsinResumen(int numeroBolsin, String numeroPrecinto, ComisionResumen cmOrigen,
                                ComisionResumen cmDestino, String estado, LocalDateTime fechaHoraUltimoCambio) {
    }

    /** Filtros efectivamente aplicados, ya normalizados (RF-023, RF-027). */
    public record FiltrosAplicados(String precinto, String cmDestino) {
    }

    /**
     * Resultado de la consulta. {@code ubicaciones} viene solo en
     * {@code tomarOpcionConsultarUbicacionBolsines()} (D-26); es nulo en A1 y
     * al filtrar.
     */
    public record ResultadoConsulta(ComisionResumen cm, int total, int mostrados,
                                    FiltrosAplicados filtros, List<ComisionResumen> comisionesDestino,
                                    List<BolsinResumen> bolsines, ResultadoUbicaciones ubicaciones,
                                    String mensaje) {
    }

    /**
     * Bolsín que quedó sin ubicación (RF-037, RF-038). Las filas del adaptador
     * no informan la causa, que queda en el registro de la aplicación (P-19).
     */
    public record SinUbicacionResumen(int numeroBolsin) {
    }

    /** Ubicaciones de una consulta al GPS (consulta inicial o reintento). */
    public record ResultadoUbicaciones(List<InterfazGoogleMaps.Ubicacion> ubicaciones,
                                       List<SinUbicacionResumen> sinUbicacion,
                                       InterfazGoogleMaps.Mapa mapa, String mensaje) {
    }

    /** Resultado de {@code notificar()}. */
    public record ResultadoNotificacion(String destinatario, int numeroBolsin, LocalDateTime fechaHora,
                                        String mensaje) {
    }
}
