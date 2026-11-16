package com.utn.bolsines.servicio;

import com.utn.bolsines.gestor.excepciones.ErrorDeNegocioException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Única implementación de {@link InterfazCUNotificarUbicacionBolsin} en la v1
 * (D-3, D-8, D-14).
 *
 * <p>Arma el correo con número de bolsín, precinto, CM de origen y destino,
 * última actualización del GPS, coordenadas y el detalle de la documentación
 * del bolsín por tipo y número (RF-031, RF-031b), y lo entrega a Spring Mail.
 * No persiste nada: la evidencia queda en el registro de la aplicación con
 * destinatario, bolsín, coordenadas y fecha/hora (RF-043, NRF-010, D-8).</p>
 *
 * <p>Con {@code app.mail.simulado=true} —valor por defecto en desarrollo y en
 * los tests— no intenta SMTP: registra el envío en el log. La dirección del
 * remitente sale de {@code app.mail.from}. Nunca se registran contraseñas de
 * correo ni la clave de API del GPS (NRF-006).</p>
 */
@Service
public class CorreoUbicacionBolsin implements InterfazCUNotificarUbicacionBolsin {

    private static final Logger log = LoggerFactory.getLogger(CorreoUbicacionBolsin.class);

    private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final JavaMailSender mailSender;

    private final String remitente;

    private final boolean simulado;

    public CorreoUbicacionBolsin(JavaMailSender mailSender,
                                 @Value("${app.mail.from:bolsines@example.com}") String remitente,
                                 @Value("${app.mail.simulado:true}") boolean simulado) {
        this.mailSender = mailSender;
        this.remitente = remitente;
        this.simulado = simulado;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Un fallo de {@link JavaMailSender} se traduce a
     * {@code ERROR_CORREO} para que el gestor lo informe y el EB pueda
     * reintentar sin perder la consulta (RF-034, NRF-002).</p>
     */
    @Override
    @Transactional(readOnly = true)
    public void enviarCorreo(DatosNotificacion datos) {
        if (datos == null) {
            throw new ErrorDeNegocioException(ErrorDeNegocioException.SOLICITUD_INVALIDA,
                    "No hay datos para armar el correo de notificación.");
        }
        if (simulado) {
            registrarEvidencia(datos, "simulada");
            return;
        }
        SimpleMailMessage mensaje = new SimpleMailMessage();
        if (remitente != null && !remitente.isBlank()) {
            mensaje.setFrom(remitente);
        }
        mensaje.setTo(datos.destinatario());
        mensaje.setSubject(armarAsunto(datos));
        mensaje.setText(armarCuerpo(datos));
        try {
            mailSender.send(mensaje);
        } catch (MailException e) {
            log.error("No se pudo enviar la notificación del bolsín {} al GCM de {}",
                    datos.numeroBolsin(), datos.nombreCMDestino(), e);
            throw new ErrorDeNegocioException(ErrorDeNegocioException.ERROR_CORREO,
                    "No se pudo enviar el correo de notificación al GCM. Reintente.", e);
        }
        registrarEvidencia(datos, "enviada");
    }

    /**
     * Asunto del correo, en español (RF-047).
     *
     * @param datos datos del mensaje
     * @return asunto con el número de bolsín y la CM destino
     */
    String armarAsunto(DatosNotificacion datos) {
        return "Ubicación del bolsín " + datos.numeroBolsin() + " — " + datos.nombreCMDestino();
    }

    /**
     * Cuerpo del correo, con los datos exigidos por los RF y sin datos
     * sensibles.
     *
     * @param datos datos del mensaje
     * @return texto en español con bolsín, precinto, comisiones, última
     *         actualización, coordenadas y documentación
     */
    String armarCuerpo(DatosNotificacion datos) {
        StringBuilder cuerpo = new StringBuilder();
        cuerpo.append("Estimado Gerente de la Comisión Médica ").append(datos.nombreCMDestino()).append(":\n\n");
        cuerpo.append("Se informa la ubicación del bolsín ").append(datos.numeroBolsin())
                .append(" (precinto ").append(textoONulo(datos.numeroPrecinto())).append("), ")
                .append("enviado desde ").append(datos.nombreCMOrigen())
                .append(" a ").append(datos.nombreCMDestino()).append(".\n\n");
        cuerpo.append("Última actualización del GPS: ")
                .append(formatear(datos.fechaHoraActualizacion()))
                .append(" (America/Argentina/Buenos_Aires)\n");
        cuerpo.append("Coordenadas: ").append(coordenadas(datos)).append("\n\n");
        cuerpo.append("Documentación del bolsín:\n");
        List<DocumentoResumen> documentacion = datos.documentacion();
        if (documentacion.isEmpty()) {
            cuerpo.append("- Sin documentación informada.\n");
        } else {
            for (DocumentoResumen documento : documentacion) {
                cuerpo.append("- ").append(textoONulo(documento.tipo()))
                        .append(" ").append(textoONulo(documento.numero())).append('\n');
            }
        }
        cuerpo.append("\nNotificación generada el ").append(formatear(datos.fechaHoraNotificacion()))
                .append(" por el Sistema de Bolsines.\n");
        cuerpo.append("Ingrese al Sistema de Bolsines para confirmar la recepción del bolsín.\n");
        return cuerpo.toString();
    }

    private String coordenadas(DatosNotificacion datos) {
        return String.format(Locale.ROOT, "%.6f, %.6f", datos.latitud(), datos.longitud());
    }

    private String formatear(LocalDateTime fechaHora) {
        return fechaHora == null ? "sin datos" : FORMATO_FECHA_HORA.format(fechaHora);
    }

    private String textoONulo(String texto) {
        return texto == null || texto.isBlank() ? "sin registrar" : texto;
    }

    /**
     * Evidencia de la notificación en el registro (RF-043, NRF-010): no se
     * guarda en la base de datos (D-8) y no incluye credenciales.
     */
    private void registrarEvidencia(DatosNotificacion datos, String estado) {
        log.info("Notificación {} de ubicación — destinatario={}, bolsín={}, precinto={}, "
                        + "coordenadas=({}), fechaHora={}",
                estado, datos.destinatario(), datos.numeroBolsin(),
                textoONulo(datos.numeroPrecinto()), coordenadas(datos),
                formatear(datos.fechaHoraNotificacion()));
    }
}
