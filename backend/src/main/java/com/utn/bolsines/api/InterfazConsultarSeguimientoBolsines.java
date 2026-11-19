package com.utn.bolsines.api;

import com.utn.bolsines.api.dto.BolsinEnTransitoDto;
import com.utn.bolsines.api.dto.BolsinesResponse;
import com.utn.bolsines.api.dto.ComisionMedicaDto;
import com.utn.bolsines.api.dto.FiltrosDto;
import com.utn.bolsines.api.dto.MapaDto;
import com.utn.bolsines.api.dto.MapaDto.CentroDto;
import com.utn.bolsines.api.dto.MapaDto.MarcadorDto;
import com.utn.bolsines.api.dto.NotificacionRequest;
import com.utn.bolsines.api.dto.NotificacionResponse;
import com.utn.bolsines.api.dto.SinUbicacionDto;
import com.utn.bolsines.api.dto.UbicacionDto;
import com.utn.bolsines.api.dto.UbicacionesRequest;
import com.utn.bolsines.api.dto.UbicacionesResponse;
import com.utn.bolsines.gestor.EjecucionesConsultarSeguimiento;
import com.utn.bolsines.gestor.GestorConsultarSeguimientoBolsines;
import com.utn.bolsines.gestor.GestorConsultarSeguimientoBolsines.BolsinResumen;
import com.utn.bolsines.gestor.GestorConsultarSeguimientoBolsines.ComisionResumen;
import com.utn.bolsines.gestor.GestorConsultarSeguimientoBolsines.ResultadoConsulta;
import com.utn.bolsines.gestor.GestorConsultarSeguimientoBolsines.ResultadoNotificacion;
import com.utn.bolsines.gestor.GestorConsultarSeguimientoBolsines.ResultadoUbicaciones;
import com.utn.bolsines.servicio.InterfazGoogleMaps;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Boundary del CU 36 ({@code InterfazConsultarSeguimientoBolsines} de los
 * diagramas, D-24).
 *
 * <p>Según la convención de implementación de la cátedra, el punto de entrada
 * de una API REST es el boundary: cada endpoint es una opción del actor y los
 * mensajes del gestor a la pantalla se reemplazan por el retorno de las
 * operaciones. Al elegir la opción, el boundary crea el gestor (la flecha
 * punteada de la dinámica) y lo conserva por sesión para los pasos
 * siguientes (D-25). Solo traduce HTTP a llamadas del gestor y resultados a
 * DTOs: las reglas viven en el gestor y en las entidades.</p>
 */
@RestController
@RequestMapping("/seguimiento")
public class InterfazConsultarSeguimientoBolsines {

    /**
     * Motivo que la API informa para todo bolsín sin ubicación: las filas del
     * adaptador no traen la causa (P-19); el frontend lo muestra como
     * "Sin respuesta del GPS".
     */
    private static final String MOTIVO_SIN_UBICACION = "SIN_RESPUESTA";

    private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final EjecucionesConsultarSeguimiento ejecuciones;

    public InterfazConsultarSeguimientoBolsines(EjecucionesConsultarSeguimiento ejecuciones) {
        this.ejecuciones = ejecuciones;
    }

    /**
     * El EB elige la opción "Consultar seguimiento de bolsines" (RF-006). Igual
     * que la dinámica de la 1ra entrega: {@code habilitarPantalla()} → se crea
     * el gestor de la sesión (flecha punteada) y se le envía
     * {@code tomarOpcionConsultarUbicacionBolsines()}.
     */
    @PostMapping("/consulta")
    public BolsinesResponse opcionConsultarUbicacionBolsines() {
        habilitarPantalla();
        GestorConsultarSeguimientoBolsines gestor = ejecuciones.iniciar();
        synchronized (gestor) {
            return aRespuesta(gestor.tomarOpcionConsultarUbicacionBolsines());
        }
    }

    /** El EB aplica o limpia los filtros por precinto y CM destino (RF-021 a RF-027). */
    @GetMapping("/bolsines")
    public BolsinesResponse tomarSeleccionBolsinYFiltros(
            @RequestParam(required = false) String precinto,
            @RequestParam(required = false) String cmDestino) {
        GestorConsultarSeguimientoBolsines gestor = ejecuciones.obtener();
        synchronized (gestor) {
            return aRespuesta(gestor.tomarSeleccionBolsinYFiltros(precinto, cmDestino));
        }
    }

    /** El EB reintenta la obtención de ubicaciones de los bolsines que quedaron sin ella (RF-039). */
    @PostMapping("/ubicaciones/reintento")
    public UbicacionesResponse reintentarUbicaciones(@Valid @RequestBody UbicacionesRequest solicitud) {
        GestorConsultarSeguimientoBolsines gestor = ejecuciones.obtener();
        synchronized (gestor) {
            return aRespuesta(gestor.reintentarDatosLocalizacion(solicitud.numerosBolsines()));
        }
    }

    /**
     * El EB confirma el envío del correo al GCM destino (RF-029 a RF-032): la
     * ejecución termina con {@code finCU()}. Si la notificación falla, la
     * ejecución sigue en curso para poder reintentar (RF-034).
     */
    @PostMapping("/notificaciones")
    public NotificacionResponse tomarConfirmacion(@Valid @RequestBody NotificacionRequest solicitud) {
        GestorConsultarSeguimientoBolsines gestor = ejecuciones.obtener();
        NotificacionResponse respuesta;
        synchronized (gestor) {
            respuesta = aRespuesta(gestor.tomarConfirmacion(solicitud.numeroBolsin()));
        }
        ejecuciones.finalizar();
        return respuesta;
    }

    /**
     * El EB cancela la consulta (A4, RF-040b, D-30): el gestor recibe
     * {@code finCU()} y la ejecución termina, sin correo ni cambios de estado.
     * Sin consulta en curso no hay nada que cancelar y también responde 204.
     */
    @DeleteMapping("/consulta")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void tomarCancelacion() {
        GestorConsultarSeguimientoBolsines gestor = ejecuciones.terminar();
        if (gestor != null) {
            synchronized (gestor) {
                gestor.finCU();
            }
        }
    }

    /**
     * Operación del diagrama de la 1ra entrega (mensaje del boundary a sí mismo
     * antes de crear el gestor; plan §8.3): habilita la pantalla solo si el
     * pedido trae una sesión activa. No es un endpoint.
     *
     * @throws com.utn.bolsines.gestor.excepciones.ErrorDeNegocioException
     *         {@code SESION_INVALIDA} si la sesión no está activa
     */
    public void habilitarPantalla() {
        ejecuciones.comprobarSesionActiva();
    }

    private static BolsinesResponse aRespuesta(ResultadoConsulta resultado) {
        ResultadoUbicaciones ubicaciones = resultado.ubicaciones();
        return new BolsinesResponse(
                aDto(resultado.cm()),
                resultado.total(),
                resultado.mostrados(),
                new FiltrosDto(resultado.filtros().precinto(), resultado.filtros().cmDestino()),
                resultado.comisionesDestino().stream().map(InterfazConsultarSeguimientoBolsines::aDto).toList(),
                resultado.bolsines().stream().map(InterfazConsultarSeguimientoBolsines::aDto).toList(),
                ubicaciones == null ? null : ubicacionesDto(ubicaciones),
                ubicaciones == null ? null : sinUbicacionDto(ubicaciones),
                ubicaciones == null ? null : aDto(ubicaciones.mapa()),
                resultado.mensaje());
    }

    private static UbicacionesResponse aRespuesta(ResultadoUbicaciones resultado) {
        return new UbicacionesResponse(ubicacionesDto(resultado), sinUbicacionDto(resultado),
                aDto(resultado.mapa()), resultado.mensaje());
    }

    private static NotificacionResponse aRespuesta(ResultadoNotificacion resultado) {
        return new NotificacionResponse(resultado.destinatario(), resultado.numeroBolsin(),
                fechaHora(resultado.fechaHora()), resultado.mensaje());
    }

    private static List<UbicacionDto> ubicacionesDto(ResultadoUbicaciones resultado) {
        return resultado.ubicaciones().stream()
                .map(ubicacion -> new UbicacionDto(ubicacion.numeroBolsin(), ubicacion.latitud(),
                        ubicacion.longitud(), fechaHora(ubicacion.fechaHoraActualizacion())))
                .toList();
    }

    private static List<SinUbicacionDto> sinUbicacionDto(ResultadoUbicaciones resultado) {
        return resultado.sinUbicacion().stream()
                .map(sin -> new SinUbicacionDto(sin.numeroBolsin(), MOTIVO_SIN_UBICACION))
                .toList();
    }

    private static BolsinEnTransitoDto aDto(BolsinResumen bolsin) {
        return new BolsinEnTransitoDto(
                bolsin.numeroBolsin(),
                bolsin.numeroPrecinto(),
                aDto(bolsin.cmOrigen()),
                aDto(bolsin.cmDestino()),
                bolsin.estado(),
                fechaHora(bolsin.fechaHoraUltimoCambio()));
    }

    private static ComisionMedicaDto aDto(ComisionResumen comision) {
        return comision == null ? null : new ComisionMedicaDto(comision.codigo(), comision.nombre());
    }

    private static MapaDto aDto(InterfazGoogleMaps.Mapa mapa) {
        if (mapa == null) {
            return null;
        }
        return new MapaDto(
                new CentroDto(mapa.centro().latitud(), mapa.centro().longitud()),
                mapa.zoom(),
                mapa.marcadores().stream()
                        .map(marcador -> new MarcadorDto(marcador.numeroBolsin(), marcador.latitud(),
                                marcador.longitud()))
                        .toList());
    }

    private static String fechaHora(LocalDateTime fechaHora) {
        return fechaHora == null ? null : FORMATO_FECHA_HORA.format(fechaHora);
    }
}
