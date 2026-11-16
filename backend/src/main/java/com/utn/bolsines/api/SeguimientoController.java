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
import com.utn.bolsines.config.WebConfig;
import com.utn.bolsines.gestor.GestorConsultarSeguimientoBolsines;
import com.utn.bolsines.gestor.GestorConsultarSeguimientoBolsines.BolsinResumen;
import com.utn.bolsines.gestor.GestorConsultarSeguimientoBolsines.ComisionResumen;
import com.utn.bolsines.gestor.GestorConsultarSeguimientoBolsines.ResultadoConsulta;
import com.utn.bolsines.gestor.GestorConsultarSeguimientoBolsines.ResultadoNotificacion;
import com.utn.bolsines.gestor.GestorConsultarSeguimientoBolsines.ResultadoUbicaciones;
import com.utn.bolsines.servicio.InterfazGPS.Motivo;
import com.utn.bolsines.servicio.InterfazGoogleMaps;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints del CU 36 (RF-006 a RF-043). */
@RestController
@RequestMapping("/seguimiento")
public class SeguimientoController {

    private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ObjectProvider<GestorConsultarSeguimientoBolsines> gestores;

    public SeguimientoController(ObjectProvider<GestorConsultarSeguimientoBolsines> gestores) {
        this.gestores = gestores;
    }

    @GetMapping("/comisiones-destino")
    public List<ComisionMedicaDto> obtenerComisionesDestino(
            @RequestHeader(name = WebConfig.HEADER_SESION, required = false) String sesionId) {
        return gestor().obtenerComisionesDestino(sesionId).stream()
                .map(SeguimientoController::aDto)
                .toList();
    }

    @GetMapping("/bolsines")
    public BolsinesResponse consultarBolsines(
            @RequestHeader(name = WebConfig.HEADER_SESION, required = false) String sesionId,
            @RequestParam(required = false) String precinto,
            @RequestParam(required = false) String cmDestino) {
        return aRespuesta(gestor().consultarBolsines(sesionId, precinto, cmDestino));
    }

    @PostMapping("/ubicaciones")
    public UbicacionesResponse obtenerUbicaciones(
            @RequestHeader(name = WebConfig.HEADER_SESION, required = false) String sesionId,
            @Valid @RequestBody UbicacionesRequest solicitud) {
        return aRespuesta(gestor().obtenerUbicaciones(sesionId, solicitud.numerosBolsines()));
    }

    @PostMapping("/notificaciones")
    public NotificacionResponse notificar(
            @RequestHeader(name = WebConfig.HEADER_SESION, required = false) String sesionId,
            @Valid @RequestBody NotificacionRequest solicitud) {
        return aRespuesta(gestor().notificar(sesionId, solicitud.numeroBolsin()));
    }

    private GestorConsultarSeguimientoBolsines gestor() {
        return gestores.getObject();
    }

    private static BolsinesResponse aRespuesta(ResultadoConsulta resultado) {
        return new BolsinesResponse(
                aDto(resultado.cm()),
                resultado.total(),
                resultado.mostrados(),
                new FiltrosDto(resultado.filtros().precinto(), resultado.filtros().cmDestino()),
                resultado.comisionesDestino().stream().map(SeguimientoController::aDto).toList(),
                resultado.bolsines().stream().map(SeguimientoController::aDto).toList(),
                resultado.mensaje());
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

    private static UbicacionesResponse aRespuesta(ResultadoUbicaciones resultado) {
        return new UbicacionesResponse(
                resultado.ubicaciones().stream()
                        .map(ubicacion -> new UbicacionDto(ubicacion.numeroBolsin(), ubicacion.latitud(),
                                ubicacion.longitud(), fechaHora(ubicacion.fechaHoraActualizacion())))
                        .toList(),
                resultado.sinUbicacion().stream()
                        .map(sin -> new SinUbicacionDto(sin.numeroBolsin(), motivo(sin.motivo())))
                        .toList(),
                aDto(resultado.mapa()),
                resultado.mensaje());
    }

    private static NotificacionResponse aRespuesta(ResultadoNotificacion resultado) {
        return new NotificacionResponse(resultado.destinatario(), resultado.numeroBolsin(),
                fechaHora(resultado.fechaHora()), resultado.mensaje());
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

    private static String motivo(Motivo motivo) {
        if (motivo == null) {
            return "SIN_RESPUESTA";
        }
        return switch (motivo) {
            case DATOS_INVALIDOS -> "DATOS_INCOMPLETOS";
            case TIEMPO_AGOTADO -> "TIEMPO_AGOTADO";
            case SIN_DATOS, MODELO_DESCONOCIDO -> "SIN_RESPUESTA";
        };
    }
}
