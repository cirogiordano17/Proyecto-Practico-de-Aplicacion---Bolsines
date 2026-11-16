package com.utn.bolsines.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.utn.bolsines.gestor.excepciones.ErrorDeNegocioException;
import com.utn.bolsines.servicio.InterfazCUNotificarUbicacionBolsin.DatosNotificacion;
import com.utn.bolsines.servicio.InterfazCUNotificarUbicacionBolsin.DocumentoResumen;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

/**
 * Armado y entrega de la notificación al GCM (RF-031, RF-031b, RF-034, RF-043,
 * NRF-010, D-8).
 *
 * <p>Sin Spring: el {@link JavaMailSender} se simula con Mockito. Con
 * {@code app.mail.simulado=true} no debe tocarse y con {@code false} se verifica
 * el mensaje completo.</p>
 */
@ExtendWith(MockitoExtension.class)
class CorreoUbicacionBolsinTest {

    private static final String DESTINATARIO = "gcm.cmj1@cmj1.gob.ar";

    private static final LocalDateTime ACTUALIZACION = LocalDateTime.of(2026, 11, 15, 10, 5);

    private static final LocalDateTime NOTIFICACION = LocalDateTime.of(2026, 11, 15, 10, 7);

    @Mock
    private JavaMailSender mailSender;

    private final DatosNotificacion datos = new DatosNotificacion(DESTINATARIO, 1001, "500101",
            "Comisión Médica Central", "Comisión Médica Jurisdiccional 1",
            -34.6037, -58.3816, ACTUALIZACION, NOTIFICACION,
            List.of(new DocumentoResumen("Expediente", "EXP-0001"),
                    new DocumentoResumen("Oficio", "OFI-0001")));

    @Test
    void conMailSimuladoNoIntentaSmtpYNoLanza() {
        CorreoUbicacionBolsin correo = new CorreoUbicacionBolsin(mailSender, "bolsines@example.com", true);

        correo.enviarCorreo(datos);

        verifyNoInteractions(mailSender);
    }

    @Test
    void elMensajeIncluyeDestinatarioBolsínPrecintoCoordenadasYDocumentación() {
        CorreoUbicacionBolsin correo = new CorreoUbicacionBolsin(mailSender, "bolsines@example.com", false);

        correo.enviarCorreo(datos);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage mensaje = captor.getValue();

        assertEquals(DESTINATARIO, mensaje.getTo()[0]);
        assertEquals("bolsines@example.com", mensaje.getFrom());
        assertTrue(mensaje.getSubject().contains("1001"));
        assertTrue(mensaje.getSubject().contains("Comisión Médica Jurisdiccional 1"));

        String cuerpo = mensaje.getText();
        assertTrue(cuerpo.contains("1001"), "número de bolsín");
        assertTrue(cuerpo.contains("500101"), "precinto");
        assertTrue(cuerpo.contains("Comisión Médica Central"), "CM origen");
        assertTrue(cuerpo.contains("Comisión Médica Jurisdiccional 1"), "CM destino");
        assertTrue(cuerpo.contains("15/11/2026 10:05"), "última actualización del GPS");
        assertTrue(cuerpo.contains("15/11/2026 10:07"), "fecha/hora de la notificación");
        assertTrue(cuerpo.contains("-34,603700") || cuerpo.contains("-34.603700"), "coordenadas");
        assertTrue(cuerpo.contains("-58,381600") || cuerpo.contains("-58.381600"), "coordenadas");
        assertTrue(cuerpo.contains("Expediente EXP-0001"), "documentación por tipo y número");
        assertTrue(cuerpo.contains("Oficio OFI-0001"), "documentación por tipo y número");
        assertTrue(cuerpo.contains("confirmar la recepción"), "instrucción al GCM");
    }

    @Test
    void unFalloDelEnvioSeInformaComoErrorCorreo() {
        CorreoUbicacionBolsin correo = new CorreoUbicacionBolsin(mailSender, "bolsines@example.com", false);
        doThrow(new MailSendException("SMTP caído")).when(mailSender).send(any(SimpleMailMessage.class));

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                () -> correo.enviarCorreo(datos));

        assertEquals(ErrorDeNegocioException.ERROR_CORREO, error.getCodigo());
        assertTrue(error.getMensaje().contains("Reintente"));
    }

    @Test
    void elMensajeNoIncluyeDatosSensibles() {
        CorreoUbicacionBolsin correo = new CorreoUbicacionBolsin(mailSender, "bolsines@example.com", true);

        String cuerpo = correo.armarCuerpo(datos) + correo.armarAsunto(datos);

        assertFalse(cuerpo.contains("password"));
        assertFalse(cuerpo.contains("apiKey"));
        assertFalse(cuerpo.contains("demo"));
    }
}
