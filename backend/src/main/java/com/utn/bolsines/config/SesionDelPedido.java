package com.utn.bolsines.config;

import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Identificador de sesión del pedido HTTP en curso (encabezado
 * {@link WebConfig#HEADER_SESION}).
 *
 * <p>Permite que {@code tomarOpcionConsultarUbicacionBolsines()} y
 * {@code comprobarEBLogueadoYBuscarSuCM()} no tengan parámetros, como en los
 * diagramas (P-21): el gestor le pregunta la sesión a este componente en lugar
 * de recibirla por parámetro. Fuera de un pedido HTTP devuelve {@code null}, y
 * el gestor lo trata como sesión inválida.</p>
 */
@Component
public class SesionDelPedido {

    /** @return el identificador de sesión del pedido en curso, o {@code null} si no hay. */
    public String sesionId() {
        RequestAttributes atributos = RequestContextHolder.getRequestAttributes();
        if (!(atributos instanceof ServletRequestAttributes servlet)) {
            return null;
        }
        return servlet.getRequest().getHeader(WebConfig.HEADER_SESION);
    }
}
