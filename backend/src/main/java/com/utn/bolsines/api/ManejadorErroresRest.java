package com.utn.bolsines.api;

import com.utn.bolsines.api.dto.ErrorResponse;
import com.utn.bolsines.gestor.excepciones.ErrorDeNegocioException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduce los errores del CU a un cuerpo uniforme (NRF-009). */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ManejadorErroresRest {

    private static final Logger log = LoggerFactory.getLogger(ManejadorErroresRest.class);

    private static final String MENSAJE_INTERNO = "Ocurrió un error interno. Reintente.";

    @ExceptionHandler(ErrorDeNegocioException.class)
    public ResponseEntity<ErrorResponse> errorDeNegocio(ErrorDeNegocioException error) {
        return ResponseEntity.status(estadoDe(error.getCodigo()))
                .body(new ErrorResponse(error.getCodigo(), error.getMensaje(), List.of()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> solicitudInvalida(MethodArgumentNotValidException error) {
        List<String> detalles = error.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .toList();
        return ResponseEntity.badRequest()
                .body(new ErrorResponse(ErrorDeNegocioException.SOLICITUD_INVALIDA,
                        "La solicitud no es válida.", detalles));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> cuerpoIlegible(HttpMessageNotReadableException error) {
        return ResponseEntity.badRequest()
                .body(new ErrorResponse(ErrorDeNegocioException.SOLICITUD_INVALIDA,
                        "La solicitud no es válida.", List.of()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> errorInterno(Exception error) {
        log.error("Error interno no controlado en la API.", error);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("ERROR_INTERNO", MENSAJE_INTERNO, List.of()));
    }

    static HttpStatus estadoDe(String codigo) {
        return switch (codigo) {
            case ErrorDeNegocioException.CREDENCIALES_INVALIDAS,
                 ErrorDeNegocioException.SESION_INVALIDA -> HttpStatus.UNAUTHORIZED;
            case ErrorDeNegocioException.SIN_PERMISO,
                 ErrorDeNegocioException.SIN_ASIGNACION_CM -> HttpStatus.FORBIDDEN;
            case ErrorDeNegocioException.PRECINTO_INVALIDO,
                 ErrorDeNegocioException.SOLICITUD_INVALIDA -> HttpStatus.BAD_REQUEST;
            case ErrorDeNegocioException.BOLSIN_NO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case ErrorDeNegocioException.BOLSIN_FUERA_DE_TRANSITO,
                 ErrorDeNegocioException.SIN_GCM,
                 ErrorDeNegocioException.SIN_CORREO_GCM,
                 ErrorDeNegocioException.SIN_UBICACION -> HttpStatus.CONFLICT;
            case ErrorDeNegocioException.ERROR_CORREO -> HttpStatus.BAD_GATEWAY;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}
