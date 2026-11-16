package com.utn.bolsines.servicio;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Frontera con el CU 31 — Notificar ubicación de bolsín (RF-030, RF-031,
 * RF-031b, D-3).
 *
 * <p>Materializa solo el paso de envío del CU 31: recibe los datos ya
 * resueltos por el CU 36 (destinatario, bolsín, precinto, comisiones,
 * coordenadas, última actualización y detalle de la documentación) y entrega el
 * correo. En la v1 hay una única implementación, {@link CorreoUbicacionBolsin}
 * (D-14); la separación en servicio y notificador queda para la fase 2.</p>
 *
 * <p>El envío no persiste ningún registro (D-8): la evidencia queda en el
 * registro de la aplicación con destinatario, bolsín, coordenadas y fecha/hora
 * (RF-043, NRF-010).</p>
 */
public interface InterfazCUNotificarUbicacionBolsin {

    /**
     * Operación del diagrama (RF-031): envía el correo de notificación al GCM
     * de la CM destino.
     *
     * @param datos datos completos del mensaje, armados por el gestor
     * @throws RuntimeException si la entrega falla; el gestor la traduce a
     *                          {@code ERROR_CORREO} sin alterar ningún estado
     *                          (RF-034)
     */
    void enviarCorreo(DatosNotificacion datos);

    /**
     * Datos del mensaje de notificación.
     *
     * @param destinatario            correo del GCM de la CM destino
     * @param numeroBolsin            número del bolsín notificado
     * @param numeroPrecinto          precinto vigente del bolsín
     * @param nombreCMOrigen          nombre de la comisión médica de origen
     * @param nombreCMDestino         nombre de la comisión médica de destino
     * @param latitud                 latitud de la última ubicación
     * @param longitud                longitud de la última ubicación
     * @param fechaHoraActualizacion  última actualización informada por el GPS
     * @param fechaHoraNotificacion   fecha/hora de la notificación, del reloj del servidor
     * @param documentacion           tipo y número de la documentación del bolsín
     */
    record DatosNotificacion(String destinatario, int numeroBolsin, String numeroPrecinto,
                             String nombreCMOrigen, String nombreCMDestino,
                             double latitud, double longitud,
                             LocalDateTime fechaHoraActualizacion, LocalDateTime fechaHoraNotificacion,
                             List<DocumentoResumen> documentacion) {

        public DatosNotificacion {
            documentacion = documentacion == null ? List.of() : List.copyOf(documentacion);
        }
    }

    /**
     * Detalle de una documentación del bolsín (RF-031b).
     *
     * @param tipo   nombre del tipo de documento (por ejemplo, {@code Expediente})
     * @param numero número de la documentación
     */
    record DocumentoResumen(String tipo, String numero) {
    }
}
