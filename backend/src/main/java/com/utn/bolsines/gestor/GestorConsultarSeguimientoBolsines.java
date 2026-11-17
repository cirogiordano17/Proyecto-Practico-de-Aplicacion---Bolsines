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
import com.utn.bolsines.config.GpsProperties;
import com.utn.bolsines.patrones.AdaptadorGeoPulseMTR900;
import com.utn.bolsines.patrones.AdaptadorNavTrackQX7A;
import com.utn.bolsines.patrones.AdaptadorXTR4500L;
import com.utn.bolsines.patrones.IAdaptadorGPS;
import com.utn.bolsines.repositorio.BolsinRepository;
import com.utn.bolsines.repositorio.EmpleadoRepository;
import com.utn.bolsines.repositorio.RemitoRepository;
import com.utn.bolsines.servicio.ClienteApiGps;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Control del CU 36 — Consultar seguimiento de bolsines (RF-006 a RF-042).
 *
 * <p>Conserva los <strong>13 atributos y las 11 operaciones</strong> del Anexo
 * A.5 del diagrama. Como esos atributos son el estado de <em>una ejecución</em>
 * del caso de uso (usuario logueado, colecciones cargadas, bolsín seleccionado,
 * mapa), el bean es <strong>prototype</strong>: el controller de la API pide una
 * instancia nueva por petición con {@code ObjectProvider} y dos consultas
 * simultáneas nunca comparten estado. No se usan campos estáticos ni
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
    // Los 13 atributos del diagrama (Anexo A.5)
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
    private String[][] datosLocalizacionJSON;

    private InterfazGoogleMaps.Mapa mapaObject;

    private Bolsin bolsinSeleccionado;

    private ComisionMedica destinoCMBolsinSeleccionado;

    private String emailGCM;

    /**
     * Últimas ubicaciones obtenidas en esta ejecución, para reutilizarlas al
     * notificar sin volver a consultar el GPS (RF-031) y para el reintento
     * (RF-039). Es un atributo de apoyo: no figura en el diagrama.
     */
    private final Map<Integer, InterfazGoogleMaps.Ubicacion> ultimasUbicaciones = new HashMap<>();

    private final GestorSesion gestorSesion;

    private final EmpleadoRepository empleadoRepository;

    private final BolsinRepository bolsinRepository;

    private final RemitoRepository remitoRepository;

    private final InterfazCUNotificarUbicacionBolsin interfazCUNotificarUbicacionBolsin;

    private final InterfazGoogleMaps interfazGoogleMaps;

    private final Clock clock;

    private final GpsProperties gpsProperties;

    /** Infraestructura HTTP que se entrega a cada adaptador (P-15). */
    private final ClienteApiGps clienteApiGps;

    public GestorConsultarSeguimientoBolsines(GestorSesion gestorSesion, EmpleadoRepository empleadoRepository,
                                              BolsinRepository bolsinRepository, RemitoRepository remitoRepository,
                                              InterfazCUNotificarUbicacionBolsin interfazCUNotificarUbicacionBolsin,
                                              InterfazGoogleMaps interfazGoogleMaps, Clock clock,
                                              GpsProperties gpsProperties, ClienteApiGps clienteApiGps) {
        this.gestorSesion = gestorSesion;
        this.empleadoRepository = empleadoRepository;
        this.bolsinRepository = bolsinRepository;
        this.remitoRepository = remitoRepository;
        this.interfazCUNotificarUbicacionBolsin = interfazCUNotificarUbicacionBolsin;
        this.interfazGoogleMaps = interfazGoogleMaps;
        this.clock = clock;
        this.gpsProperties = gpsProperties;
        this.clienteApiGps = clienteApiGps;
    }

    // ------------------------------------------------------------------
    // Puntos de entrada del controller (T8)
    // ------------------------------------------------------------------

    /**
     * Comisiones médicas destino de los bolsines en tránsito de la CM del
     * usuario, ordenadas por nombre (RF-009, RF-021, RF-024).
     *
     * @param sesionId identificador de la sesión activa
     * @return las CM destino distintas; vacía si no hay bolsines en tránsito
     */
    public List<ComisionResumen> obtenerComisionesDestino(String sesionId) {
        comprobarEBLogueadoYBuscarSuCM(sesionId);
        obtenerBolsinesCMUsuarioLogueado();
        obtenerBolsinesEnviados();
        return comisionesDestino();
    }

    /**
     * Consulta los bolsines en tránsito de la CM del usuario aplicando los
     * filtros durante el recorrido (RF-010 a RF-013, RF-022b a RF-027).
     *
     * @param sesionId         identificador de la sesión activa
     * @param precinto         filtro por precinto; nulo o en blanco lo desactiva
     * @param codigoCmDestino  filtro por código de CM destino; nulo o en blanco
     *                         lo desactiva
     * @return CM, totales, filtros aplicados, CM destino, bolsines y mensaje de
     *         A1 o A2 cuando corresponde
     */
    public ResultadoConsulta consultarBolsines(String sesionId, String precinto, String codigoCmDestino) {
        comprobarEBLogueadoYBuscarSuCM(sesionId);
        obtenerBolsinesCMUsuarioLogueado();
        obtenerBolsinesEnviados();
        String precintoNormalizado = normalizarPrecinto(precinto);
        String cmDestino = normalizarCodigoCM(codigoCmDestino);
        List<Bolsin> filtrados = tomarSeleccionBolsinYFiltros(precinto, cmDestino);
        return armarResultadoConsulta(filtrados, precintoNormalizado, cmDestino);
    }

    /**
     * Consulta de ubicaciones de los bolsines indicados (RF-014 a RF-019,
     * RF-037 a RF-039).
     *
     * @param sesionId identificador de la sesión activa
     * @param numeros  números de bolsín a consultar; no puede ser vacía
     * @return ubicaciones obtenidas, bolsines sin ubicación y parámetros del mapa
     * @throws ErrorDeNegocioException {@code SOLICITUD_INVALIDA} si la lista
     *                                 está vacía y {@code SIN_PERMISO} si algún
     *                                 bolsín no es de la CM del usuario o no
     *                                 está {@code Enviado}
     */
    public ResultadoUbicaciones obtenerUbicaciones(String sesionId, List<Integer> numeros) {
        comprobarEBLogueadoYBuscarSuCM(sesionId);
        if (numeros == null) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.SOLICITUD_INVALIDA,
                    MENSAJE_LISTA_VACIA);
        }
        List<Integer> solicitados = numeros.stream().filter(Objects::nonNull).distinct().toList();
        if (solicitados.isEmpty()) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.SOLICITUD_INVALIDA,
                    MENSAJE_LISTA_VACIA);
        }
        return solicitarDatosLocalizacion(solicitados);
    }

    /**
     * Notifica al GCM de la CM destino la ubicación del bolsín seleccionado
     * (RF-028 a RF-034, RF-040, RF-041).
     *
     * @param sesionId     identificador de la sesión activa
     * @param numeroBolsin bolsín que el EB seleccionó y confirmó
     * @return destinatario, bolsín, fecha/hora de la notificación y mensaje de éxito
     */
    public ResultadoNotificacion notificar(String sesionId, int numeroBolsin) {
        comprobarEBLogueadoYBuscarSuCM(sesionId);
        return tomarConfirmacion(numeroBolsin);
    }

    // ------------------------------------------------------------------
    // Las 11 operaciones del diagrama (Anexo A.5)
    // ------------------------------------------------------------------

    /**
     * Operación del diagrama: inicia la consulta sin filtros. Es el atajo de
     * {@link #consultarBolsines(String, String, String)} con ambos filtros
     * desactivados.
     *
     * @param sesionId identificador de la sesión activa
     * @return el resultado de la consulta sin filtros
     */
    public ResultadoConsulta tomarOpcionConsultarUbicacionBolsines(String sesionId) {
        return consultarBolsines(sesionId, null, null);
    }

    /**
     * Operación del diagrama (RF-006 a RF-008, CL-001): comprueba que la sesión
     * sea válida, que el empleado exista, que su rol sea Encargado de Bolsines y
     * que tenga una comisión médica asignada, y deja cargada la CM del usuario.
     *
     * @param sesionId identificador de la sesión activa
     * @throws ErrorDeNegocioException {@code SESION_INVALIDA},
     *                                 {@code SIN_PERMISO} o
     *                                 {@code SIN_ASIGNACION_CM} según corresponda
     */
    public void comprobarEBLogueadoYBuscarSuCM(String sesionId) {
        GestorSesion.SesionAutenticada sesion = gestorSesion.obtenerSesionActual(sesionId);
        encontradoEmpleado = empleadoRepository.findByUsuarioNombre(sesion.usuario())
                .orElseThrow(() -> new ErrorDeNegocioException(ErrorDeNegocioException.SIN_PERMISO,
                        MENSAJE_SIN_PERMISO));
        usuarioLogueado = encontradoEmpleado;
        Rol rol = encontradoEmpleado.getRol();
        if (rol == null || !Rol.EB.equals(rol.getNombre())) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.SIN_PERMISO, MENSAJE_SIN_PERMISO);
        }
        ComisionMedica comision = encontradoEmpleado.getAsignadoA();
        if (comision == null) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.SIN_ASIGNACION_CM,
                    MENSAJE_SIN_ASIGNACION_CM);
        }
        codigoCM = comision.getCodigo();
        nombreCMUsuarioLogueado = comision.getNombre();
    }

    /**
     * Operación del diagrama (RF-011): carga los bolsines cuyo origen es la CM
     * del usuario. La consulta del repositorio ya filtra por origen; el filtro
     * defensivo por código garantiza que nunca se exponga un bolsín de otra CM
     * aunque la consulta cambie (NRF-006).
     */
    public void obtenerBolsinesCMUsuarioLogueado() {
        List<Bolsin> candidatos = bolsinRepository.findByOrigenCodigo(codigoCM);
        arrayBolsinesCMOrigen = new ArrayList<>();
        for (Bolsin bolsin : candidatos) {
            if (bolsin != null && bolsin.getOrigen() != null
                    && Objects.equals(bolsin.getOrigen().getCodigo(), codigoCM)) {
                arrayBolsinesCMOrigen.add(bolsin);
            }
        }
    }

    /**
     * Operación del diagrama (RF-010, RF-022b, D-17): recorre la colección ya
     * cargada y deja solo los bolsines en tránsito. Para cada bolsín recorre sus
     * cambios de estado hasta el vigente con
     * {@link Bolsin#buscarCambioEstadoActual(List)} y decide con
     * {@link Bolsin#esEnviado()}. Si un bolsín tiene más de un cambio vigente,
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
            if (bolsin.esEnviado()) {
                arrayBolsinesEnviados.add(bolsin);
            }
        }
    }

    /**
     * Operación del diagrama (RF-014 a RF-017, D-18): crea el adaptador del
     * modelo configurado y le envía <strong>todos</strong> los bolsines en una
     * sola llamada; el recorrido por bolsín vive en el adaptador. Los bolsines
     * sin fila quedan sin ubicación sin interrumpir a los demás (NRF-002,
     * RF-037). Cada llamada usa un adaptador nuevo, también el reintento
     * (RF-014c, RF-039).
     *
     * @param numeros números de bolsín pedidos; se validan como de la CM del
     *                usuario y en tránsito
     * @return ubicaciones, bolsines sin ubicación, mapa y mensaje de A3
     */
    public ResultadoUbicaciones solicitarDatosLocalizacion(List<Integer> numeros) {
        List<Bolsin> bolsines = new ArrayList<>();
        for (Integer numero : numeros) {
            bolsines.add(bolsinDeLaCM(numero));
        }
        if (!gpsConfigurado()) {
            List<SinUbicacionResumen> todos = numeros.stream()
                    .map(numero -> new SinUbicacionResumen(numero)).toList();
            numeros.forEach(ultimasUbicaciones::remove);
            datosLocalizacionJSON = new String[0][];
            mapaObject = null;
            return new ResultadoUbicaciones(List.of(), todos, null, MENSAJE_ERROR_CONFIGURACION_GPS);
        }
        Map<Integer, InterfazGoogleMaps.Ubicacion> obtenidas = consultarAdaptador(bolsines);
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
        mapaObject = obtenerMapa(ubicaciones);
        return new ResultadoUbicaciones(List.copyOf(ubicaciones), List.copyOf(sinUbicacion), mapaObject,
                mensajeUbicaciones(ubicaciones.size(), sinUbicacion.size()));
    }

    /**
     * Único punto donde el gestor conoce los adaptadores concretos (D-18, D-22):
     * crea con {@code new} el del modelo configurado, con la clave de ese modelo
     * y, para XTR-4500L, el código de la CM del usuario logueado. Es de uso
     * único por consulta (RF-014c).
     *
     * @return el adaptador del modelo configurado
     * @throws IllegalStateException si el modelo no está configurado
     */
    protected IAdaptadorGPS crearAdaptadorGPS() {
        GpsProperties.ModeloGps modelo = gpsProperties.modeloConfigurado()
                .orElseThrow(() -> new IllegalStateException("El modelo de GPS no está configurado."));
        apiKey = gpsProperties.apiKeyDe(modelo).orElse(null);
        return switch (modelo) {
            case XTR_4500L -> new AdaptadorXTR4500L(apiKey, codigoCM, clienteApiGps);
            case NAVTRACK_QX_7A -> new AdaptadorNavTrackQX7A(apiKey, clienteApiGps);
            case GEOPULSE_MTR_900 -> new AdaptadorGeoPulseMTR900(apiKey, clienteApiGps);
        };
    }

    /**
     * Operación del diagrama (RF-019, RF-049, P-9): pide los parámetros del
     * mapa a la frontera. Sin ubicaciones la implementación devuelve
     * {@code null} y el resultado queda con {@code mapa: null} (RF-038).
     *
     * @param ubicaciones ubicaciones válidas obtenidas del GPS
     * @return los parámetros del mapa, o {@code null} si no hay ubicaciones
     */
    public InterfazGoogleMaps.Mapa obtenerMapa(List<InterfazGoogleMaps.Ubicacion> ubicaciones) {
        mapaObject = interfazGoogleMaps.obtenerMapa(ubicaciones);
        return mapaObject;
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
     * @return los bolsines que satisfacen ambos filtros
     * @throws ErrorDeNegocioException {@code PRECINTO_INVALIDO} si el precinto
     *                                 informado no es numérico (CL-006)
     */
    public List<Bolsin> tomarSeleccionBolsinYFiltros(String precinto, String codigoCmDestino) {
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
        return filtrados;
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
                bolsinSeleccionado.getNumeroPrecinto(),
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
     * vacía los campos de trabajo para que una nueva petición reutilice el bean
     * prototype sin arrastrar estado.
     */
    public void finCU() {
        usuarioLogueado = null;
        nombreCMUsuarioLogueado = null;
        codigoCM = null;
        encontradoEmpleado = null;
        arrayBolsinesCMOrigen = new ArrayList<>();
        arrayBolsinesEnviados = new ArrayList<>();
        cambioEstadoActualBolsin = null;
        datosLocalizacionJSON = null;
        mapaObject = null;
        bolsinSeleccionado = null;
        destinoCMBolsinSeleccionado = null;
        emailGCM = null;
        apiKey = null;
        ultimasUbicaciones.clear();
    }

    // ------------------------------------------------------------------
    // Apoyo
    // ------------------------------------------------------------------

    private void prepararNotificacion(int numeroBolsin) {
        Bolsin bolsin = bolsinRepository.findByNumeroBolsin(numeroBolsin)
                .orElseThrow(() -> new ErrorDeNegocioException(ErrorDeNegocioException.BOLSIN_NO_ENCONTRADO,
                        MENSAJE_BOLSIN_NO_ENCONTRADO));
        if (bolsin.getOrigen() == null || !Objects.equals(bolsin.getOrigen().getCodigo(), codigoCM)) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.BOLSIN_NO_ENCONTRADO,
                    MENSAJE_BOLSIN_NO_ENCONTRADO);
        }
        if (!bolsin.esEnviado()) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.BOLSIN_FUERA_DE_TRANSITO,
                    MENSAJE_BOLSIN_FUERA_DE_TRANSITO);
        }
        bolsinSeleccionado = bolsin;
        destinoCMBolsinSeleccionado = bolsin.obtenerCMDestino();
        if (destinoCMBolsinSeleccionado == null || destinoCMBolsinSeleccionado.getCodigo() == null) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.SIN_GCM,
                    "El bolsín no tiene una comisión médica de destino a la que notificar.");
        }
        Empleado gcm = empleadoRepository.findFirstByAsignadoACodigoAndRolNombre(
                        destinoCMBolsinSeleccionado.getCodigo(), Rol.GCM)
                .orElseThrow(() -> new ErrorDeNegocioException(ErrorDeNegocioException.SIN_GCM,
                        "La comisión médica de destino no tiene un GCM asignado."));
        if (gcm.getEmail() == null || gcm.getEmail().isBlank()) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.SIN_CORREO_GCM,
                    "El GCM de la comisión médica de destino no tiene correo electrónico registrado.");
        }
        emailGCM = gcm.getEmail();
    }

    private Bolsin bolsinDeLaCM(Integer numero) {
        if (numero == null || numero <= 0) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.SOLICITUD_INVALIDA,
                    "El número de bolsín debe ser mayor que cero.");
        }
        Bolsin bolsin = bolsinRepository.findByNumeroBolsin(numero)
                .orElseThrow(() -> new ErrorDeNegocioException(ErrorDeNegocioException.SIN_PERMISO,
                        MENSAJE_SIN_PERMISO_BOLSIN));
        if (bolsin.getOrigen() == null || !Objects.equals(bolsin.getOrigen().getCodigo(), codigoCM)
                || !bolsin.esEnviado()) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.SIN_PERMISO, MENSAJE_SIN_PERMISO_BOLSIN);
        }
        return bolsin;
    }

    private InterfazGoogleMaps.Ubicacion ubicacionDe(Bolsin bolsin) {
        InterfazGoogleMaps.Ubicacion enMemoria = ultimasUbicaciones.get(bolsin.getNumeroBolsin());
        if (enMemoria != null) {
            return enMemoria;
        }
        if (!gpsConfigurado()) {
            return null;
        }
        InterfazGoogleMaps.Ubicacion ubicacion = consultarAdaptador(List.of(bolsin)).get(bolsin.getNumeroBolsin());
        if (ubicacion != null) {
            ultimasUbicaciones.put(bolsin.getNumeroBolsin(), ubicacion);
        }
        return ubicacion;
    }

    /** Verdadero si hay un modelo válido y su clave (RF-016b, CL-020). */
    private boolean gpsConfigurado() {
        if (gpsProperties.claveDelModeloConfigurado().isEmpty()) {
            log.error("El GPS no está configurado: falta un modelo válido en app.gps.modelo o la clave de ese modelo.");
            return false;
        }
        return true;
    }

    /**
     * Una sola llamada al adaptador con toda la colección (RF-014). Convierte
     * las filas en ubicaciones y descarta las que no pertenecen a los bolsines
     * pedidos o no se pueden interpretar.
     */
    private Map<Integer, InterfazGoogleMaps.Ubicacion> consultarAdaptador(List<Bolsin> bolsines) {
        IAdaptadorGPS adaptador = crearAdaptadorGPS();
        String[][] filas = adaptador.obtenerDatosLocalizacion(bolsines.toArray(new Bolsin[0]));
        datosLocalizacionJSON = filas == null ? new String[0][] : filas;
        List<Integer> pedidos = bolsines.stream().map(Bolsin::getNumeroBolsin).toList();
        Map<Integer, InterfazGoogleMaps.Ubicacion> ubicaciones = new LinkedHashMap<>();
        for (String[] fila : datosLocalizacionJSON) {
            InterfazGoogleMaps.Ubicacion ubicacion = aUbicacion(fila);
            if (ubicacion != null && pedidos.contains(ubicacion.numeroBolsin())) {
                ubicaciones.putIfAbsent(ubicacion.numeroBolsin(), ubicacion);
            }
        }
        return ubicaciones;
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
                                                     String cmDestino) {
        String mensaje = null;
        if (arrayBolsinesEnviados.isEmpty()) {
            mensaje = MENSAJE_A1;
        } else if (filtrados.isEmpty() && precintoNormalizado != null) {
            mensaje = MENSAJE_A2;
        }
        List<BolsinResumen> bolsines = filtrados.stream().map(this::resumirBolsin).toList();
        return new ResultadoConsulta(
                new ComisionResumen(codigoCM, nombreCMUsuarioLogueado),
                arrayBolsinesEnviados.size(), filtrados.size(),
                new FiltrosAplicados(precintoNormalizado, cmDestino),
                comisionesDestino(), bolsines, mensaje);
    }

    private BolsinResumen resumirBolsin(Bolsin bolsin) {
        CambioEstadoBolsin actual = bolsin.buscarCambioEstadoActual(bolsin.getCambioEstado());
        String estado = actual == null || actual.getEstado() == null ? null : actual.getEstado().getNombre();
        LocalDateTime fechaHora = actual == null ? null : actual.getFechaHoraInicio();
        return new BolsinResumen(bolsin.getNumeroBolsin(), bolsin.getNumeroPrecinto(),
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

    /** Normaliza el precinto almacenado sin rechazar datos inconsistentes (CL-009). */
    private String precintoVigente(Bolsin bolsin) {
        String guardado = bolsin.getNumeroPrecinto();
        if (guardado == null || guardado.isBlank()) {
            log.warn("El bolsín {} está en tránsito sin precinto registrado (CL-009).", bolsin.getNumeroBolsin());
            return null;
        }
        String comprimido = guardado.trim();
        if (!comprimido.matches("[0-9]+")) {
            log.warn("El bolsín {} tiene un precinto no numérico: {} (CL-009).",
                    bolsin.getNumeroBolsin(), guardado);
            return comprimido;
        }
        return comprimido.replaceFirst("^0+(?!$)", "");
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

    /** Resultado de {@code consultarBolsines()}. */
    public record ResultadoConsulta(ComisionResumen cm, int total, int mostrados,
                                    FiltrosAplicados filtros, List<ComisionResumen> comisionesDestino,
                                    List<BolsinResumen> bolsines, String mensaje) {
    }

    /**
     * Bolsín que quedó sin ubicación (RF-037, RF-038). Las filas del adaptador
     * no informan la causa, que queda en el registro de la aplicación (P-19).
     */
    public record SinUbicacionResumen(int numeroBolsin) {
    }

    /** Resultado de {@code obtenerUbicaciones()}. */
    public record ResultadoUbicaciones(List<InterfazGoogleMaps.Ubicacion> ubicaciones,
                                       List<SinUbicacionResumen> sinUbicacion,
                                       InterfazGoogleMaps.Mapa mapa, String mensaje) {
    }

    /** Resultado de {@code notificar()}. */
    public record ResultadoNotificacion(String destinatario, int numeroBolsin, LocalDateTime fechaHora,
                                        String mensaje) {
    }
}
