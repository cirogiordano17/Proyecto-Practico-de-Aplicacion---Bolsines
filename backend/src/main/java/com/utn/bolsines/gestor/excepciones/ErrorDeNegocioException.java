package com.utn.bolsines.gestor.excepciones;

/**
 * Error de negocio de los casos de uso del CU 36 (RF-008, RF-033, RF-034,
 * NRF-009).
 *
 * <p>Lleva un {@code codigo} estable —el que el controller de la API traduce a
 * un estado HTTP— y un {@code mensaje} en español pensado para mostrarse al
 * usuario. La traducción a HTTP no se hace acá: el gestor solo la lanza.</p>
 *
 * <p>No se reutiliza la excepción de {@code modelo/excepciones/ErroresDeNegocio}:
 * aquella pertenece a la máquina de estados de bolsines y remitos, que este
 * caso de uso no invoca porque es una consulta de solo lectura (RF-042).</p>
 */
public class ErrorDeNegocioException extends RuntimeException {

    /** Usuario inexistente o contraseña incorrecta (RF-002, CL-002). */
    public static final String CREDENCIALES_INVALIDAS = "CREDENCIALES_INVALIDAS";

    /** Identificador de sesión inexistente, cerrado o vacío (RF-004, CL-012). */
    public static final String SESION_INVALIDA = "SESION_INVALIDA";

    /** La sesión es válida pero su rol no opera el caso de uso (RF-008, CL-001). */
    public static final String SIN_PERMISO = "SIN_PERMISO";

    /** El empleado logueado no tiene una comisión médica asignada (RF-008). */
    public static final String SIN_ASIGNACION_CM = "SIN_ASIGNACION_CM";

    /** Filtro de precinto con caracteres no numéricos (RF-023, CL-006). */
    public static final String PRECINTO_INVALIDO = "PRECINTO_INVALIDO";

    /** El bolsín no existe o pertenece a otra comisión médica (RF-028, NRF-006). */
    public static final String BOLSIN_NO_ENCONTRADO = "BOLSIN_NO_ENCONTRADO";

    /** El bolsín dejó de estar {@code Enviado} antes de notificar (CL-004). */
    public static final String BOLSIN_FUERA_DE_TRANSITO = "BOLSIN_FUERA_DE_TRANSITO";

    /** La CM destino no tiene un GCM asignado (RF-033, CL-010). */
    public static final String SIN_GCM = "SIN_GCM";

    /** El GCM asignado no tiene correo electrónico (RF-033, CL-010). */
    public static final String SIN_CORREO_GCM = "SIN_CORREO_GCM";

    /** El bolsín no tiene coordenadas obtenidas y la notificación queda deshabilitada (RF-037, RF-038). */
    public static final String SIN_UBICACION = "SIN_UBICACION";

    /** Falló la entrega del correo de notificación (RF-034). */
    public static final String ERROR_CORREO = "ERROR_CORREO";

    /** La solicitud no tiene los datos mínimos para ejecutar la operación (400). */
    public static final String SOLICITUD_INVALIDA = "SOLICITUD_INVALIDA";

    /** La sesión no tiene una consulta iniciada: hay que elegir la opción otra vez (RF-006b, 409). */
    public static final String EJECUCION_NO_INICIADA = "EJECUCION_NO_INICIADA";

    private final String codigo;

    private final String mensaje;

    public ErrorDeNegocioException(String codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
        this.mensaje = mensaje;
    }

    public ErrorDeNegocioException(String codigo, String mensaje, Throwable causa) {
        super(mensaje, causa);
        this.codigo = codigo;
        this.mensaje = mensaje;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getMensaje() {
        return mensaje;
    }
}
