package com.utn.bolsines.api;

import com.utn.bolsines.api.dto.ComisionMedicaDto;
import com.utn.bolsines.api.dto.LoginRequest;
import com.utn.bolsines.api.dto.SesionResponse;
import com.utn.bolsines.config.WebConfig;
import com.utn.bolsines.gestor.GestorSesion;
import com.utn.bolsines.gestor.GestorSesion.ComisionMedicaResultado;
import com.utn.bolsines.gestor.GestorSesion.SesionAutenticada;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints del inicio de sesión mínimo (RF-001 a RF-005, D-7). */
@RestController
@RequestMapping("/sesiones")
public class SesionController {

    private final GestorSesion gestorSesion;

    public SesionController(GestorSesion gestorSesion) {
        this.gestorSesion = gestorSesion;
    }

    @PostMapping
    public SesionResponse iniciarSesion(@Valid @RequestBody LoginRequest solicitud) {
        return aRespuesta(gestorSesion.iniciarSesion(solicitud.usuario(), solicitud.password()));
    }

    @GetMapping("/actual")
    public SesionResponse obtenerSesionActual(
            @RequestHeader(name = WebConfig.HEADER_SESION, required = false) String sesionId) {
        return aRespuesta(gestorSesion.obtenerSesionActual(sesionId));
    }

    @DeleteMapping("/actual")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cerrarSesion(
            @RequestHeader(name = WebConfig.HEADER_SESION, required = false) String sesionId) {
        gestorSesion.cerrarSesion(sesionId);
    }

    private static SesionResponse aRespuesta(SesionAutenticada sesion) {
        return new SesionResponse(sesion.sesionId(), sesion.usuario(), sesion.rol(),
                aDto(sesion.comisionMedica()));
    }

    private static ComisionMedicaDto aDto(ComisionMedicaResultado comision) {
        return comision == null ? null : new ComisionMedicaDto(comision.codigo(), comision.nombre());
    }
}
