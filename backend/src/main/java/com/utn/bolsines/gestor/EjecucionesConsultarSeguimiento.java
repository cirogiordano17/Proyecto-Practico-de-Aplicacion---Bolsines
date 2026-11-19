package com.utn.bolsines.gestor;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import com.utn.bolsines.config.SesionDelPedido;
import com.utn.bolsines.gestor.excepciones.ErrorDeNegocioException;

/**
 * Ejecuciones del CU 36 en curso, una por sesión (RF-006b, D-25, P-20).
 *
 * <p>El boundary crea el gestor cuando el EB elige la opción —la flecha
 * punteada de creación de la dinámica— y lo conserva acá para los pasos
 * siguientes (filtros, reintento y confirmación), de modo que el gestor guarda
 * su estado entre pedidos como el gestor del ejemplo de la cátedra, pero sin
 * que dos sesiones lo compartan. Elegir otra vez la opción reemplaza la
 * ejecución; {@code finCU()} y el cierre de sesión la terminan.</p>
 */
@Component
public class EjecucionesConsultarSeguimiento {

    private static final String MENSAJE_SIN_EJECUCION =
            "No hay una consulta de seguimiento en curso. Vuelva a ingresar a la opción.";

    private final Map<String, GestorConsultarSeguimientoBolsines> ejecuciones = new ConcurrentHashMap<>();

    private final ObjectProvider<GestorConsultarSeguimientoBolsines> gestores;

    private final GestorSesion gestorSesion;

    private final SesionDelPedido sesionDelPedido;

    public EjecucionesConsultarSeguimiento(ObjectProvider<GestorConsultarSeguimientoBolsines> gestores,
                                           GestorSesion gestorSesion, SesionDelPedido sesionDelPedido) {
        this.gestores = gestores;
        this.gestorSesion = gestorSesion;
        this.sesionDelPedido = sesionDelPedido;
    }

    /**
     * Comprueba que la sesión del pedido esté activa, sin crear la ejecución.
     * Lo usa {@code habilitarPantalla()} del boundary antes de crear el gestor.
     *
     * @throws ErrorDeNegocioException {@code SESION_INVALIDA} si la sesión no está activa
     */
    public void comprobarSesionActiva() {
        sesionActiva();
    }

    /**
     * Crea un gestor nuevo para la sesión del pedido y reemplaza el anterior.
     *
     * @throws ErrorDeNegocioException {@code SESION_INVALIDA} si la sesión no está activa
     */
    public GestorConsultarSeguimientoBolsines iniciar() {
        String sesionId = sesionActiva();
        GestorConsultarSeguimientoBolsines gestor = gestores.getObject();
        ejecuciones.put(sesionId, gestor);
        return gestor;
    }

    /**
     * Gestor de la ejecución en curso de la sesión del pedido.
     *
     * @throws ErrorDeNegocioException {@code SESION_INVALIDA} si la sesión se
     *                                 cerró (y descarta su ejecución), o
     *                                 {@code EJECUCION_NO_INICIADA} si no hay
     *                                 una consulta iniciada
     */
    public GestorConsultarSeguimientoBolsines obtener() {
        String sesionId = sesionActiva();
        GestorConsultarSeguimientoBolsines gestor = ejecuciones.get(sesionId);
        if (gestor == null) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.EJECUCION_NO_INICIADA, MENSAJE_SIN_EJECUCION);
        }
        return gestor;
    }

    /**
     * El EB cancela la consulta (A4, RF-040b): quita la ejecución de la sesión
     * y devuelve su gestor para que el boundary le envíe {@code finCU()}.
     *
     * @return el gestor en curso, o {@code null} si no había ejecución
     * @throws ErrorDeNegocioException {@code SESION_INVALIDA} si la sesión no está activa
     */
    public GestorConsultarSeguimientoBolsines terminar() {
        return ejecuciones.remove(sesionActiva());
    }

    /** Termina la ejecución de la sesión del pedido, si la hay. */
    public void finalizar() {
        String sesionId = sesionDelPedido.sesionId();
        if (sesionId != null) {
            ejecuciones.remove(sesionId);
        }
    }

    /** Cantidad de ejecuciones en curso (para los tests). */
    int enCurso() {
        return ejecuciones.size();
    }

    private String sesionActiva() {
        String sesionId = sesionDelPedido.sesionId();
        try {
            gestorSesion.obtenerSesionActual(sesionId);
        } catch (ErrorDeNegocioException sesionInvalida) {
            if (sesionId != null) {
                ejecuciones.remove(sesionId);
            }
            throw sesionInvalida;
        }
        return sesionId;
    }
}
