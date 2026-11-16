package com.utn.bolsines.api;

import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.utn.bolsines.gestor.GestorSesion;
import com.utn.bolsines.gestor.GestorSesion.ComisionMedicaResultado;
import com.utn.bolsines.gestor.GestorSesion.SesionAutenticada;
import com.utn.bolsines.gestor.excepciones.ErrorDeNegocioException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Contrato HTTP del inicio de sesión (RF-001 a RF-005, CL-001, CL-002). */
@WebMvcTest(SesionController.class)
class SesionControllerTest {

    private static final String SESION = "sesion-1";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private GestorSesion gestorSesion;

    @Test
    void elLoginValidoDevuelveLaSesionSinExponerLaContrasena() throws Exception {
        when(gestorSesion.iniciarSesion("eb", "CMC")).thenReturn(sesion());

        mockMvc.perform(post("/sesiones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"eb\",\"password\":\"CMC\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sesionId").value(SESION))
                .andExpect(jsonPath("$.usuario").value("eb"))
                .andExpect(jsonPath("$.rol").value("EB"))
                .andExpect(jsonPath("$.comisionMedica.codigo").value("CMC"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void lasCredencialesInvalidasDevuelvenUnMensajeGenerico() throws Exception {
        when(gestorSesion.iniciarSesion("eb", "mal"))
                .thenThrow(new ErrorDeNegocioException(ErrorDeNegocioException.CREDENCIALES_INVALIDAS,
                        "El usuario o la contraseña no son correctos."));

        mockMvc.perform(post("/sesiones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"eb\",\"password\":\"mal\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("CREDENCIALES_INVALIDAS"))
                .andExpect(jsonPath("$.mensaje").value("El usuario o la contraseña no son correctos."));
    }

    @Test
    void losCamposVaciosSeRechazanAntesDeLlamarAlGestor() throws Exception {
        mockMvc.perform(post("/sesiones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("SOLICITUD_INVALIDA"));

        verifyNoInteractions(gestorSesion);
    }

    @Test
    void laSesionActualSeRecuperaConElEncabezado() throws Exception {
        when(gestorSesion.obtenerSesionActual(SESION)).thenReturn(sesion());

        mockMvc.perform(get("/sesiones/actual").header("X-Sesion-Id", SESION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario").value("eb"));
    }

    @Test
    void unaSesionAusenteOInvalidaDevuelve401() throws Exception {
        when(gestorSesion.obtenerSesionActual(isNull()))
                .thenThrow(new ErrorDeNegocioException(ErrorDeNegocioException.SESION_INVALIDA,
                        "La sesión no es válida. Inicie sesión nuevamente."));

        mockMvc.perform(get("/sesiones/actual"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("SESION_INVALIDA"));
    }

    @Test
    void cerrarLaSesionDevuelve204() throws Exception {
        mockMvc.perform(delete("/sesiones/actual").header("X-Sesion-Id", SESION))
                .andExpect(status().isNoContent());

        verify(gestorSesion).cerrarSesion(SESION);
    }

    private static SesionAutenticada sesion() {
        return new SesionAutenticada(SESION, "eb", "EB",
                new ComisionMedicaResultado("CMC", "Comisión Médica Central"));
    }
}
