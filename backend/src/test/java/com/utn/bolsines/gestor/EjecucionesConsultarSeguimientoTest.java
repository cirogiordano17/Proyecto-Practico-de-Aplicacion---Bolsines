package com.utn.bolsines.gestor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import com.utn.bolsines.config.SesionDelPedido;
import com.utn.bolsines.gestor.excepciones.ErrorDeNegocioException;

/** Una ejecución del CU 36 por sesión (RF-006b, D-25, P-20). */
@ExtendWith(MockitoExtension.class)
class EjecucionesConsultarSeguimientoTest {

    @Mock
    private ObjectProvider<GestorConsultarSeguimientoBolsines> gestores;

    @Mock
    private GestorSesion gestorSesion;

    @Mock
    private SesionDelPedido sesionDelPedido;

    private EjecucionesConsultarSeguimiento ejecuciones;

    @BeforeEach
    void preparar() {
        ejecuciones = new EjecucionesConsultarSeguimiento(gestores, gestorSesion, sesionDelPedido);
    }

    @Test
    void iniciarCreaUnGestorQueLosPasosSiguientesReutilizan() {
        enSesion("a");
        GestorConsultarSeguimientoBolsines gestor = nuevoGestor();

        assertSame(gestor, ejecuciones.iniciar());
        assertSame(gestor, ejecuciones.obtener());
    }

    @Test
    void elegirOtraVezLaOpcionReemplazaLaEjecucion() {
        enSesion("a");
        GestorConsultarSeguimientoBolsines primero = nuevoGestor();
        ejecuciones.iniciar();
        GestorConsultarSeguimientoBolsines segundo = nuevoGestor();

        ejecuciones.iniciar();

        assertNotSame(primero, ejecuciones.obtener());
        assertSame(segundo, ejecuciones.obtener());
        assertEquals(1, ejecuciones.enCurso());
    }

    @Test
    void sinEjecucionIniciadaLosPasosSiguientesSonRechazados() {
        enSesion("a");

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class, ejecuciones::obtener);

        assertEquals(ErrorDeNegocioException.EJECUCION_NO_INICIADA, error.getCodigo());
    }

    @Test
    void dosSesionesNoCompartenLaEjecucion() {
        enSesion("a");
        nuevoGestor();
        ejecuciones.iniciar();

        enSesion("b");

        assertThrows(ErrorDeNegocioException.class, ejecuciones::obtener);
    }

    @Test
    void unaSesionCerradaDescartaSuEjecucion() {
        enSesion("a");
        nuevoGestor();
        ejecuciones.iniciar();
        when(gestorSesion.obtenerSesionActual("a")).thenThrow(
                new ErrorDeNegocioException(ErrorDeNegocioException.SESION_INVALIDA, "Debe iniciar sesión."));

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class, ejecuciones::obtener);

        assertEquals(ErrorDeNegocioException.SESION_INVALIDA, error.getCodigo());
        assertEquals(0, ejecuciones.enCurso());
    }

    @Test
    void comprobarSesionActivaRechazaUnaSesionCerradaSinCrearEjecucion() {
        enSesion("a");
        when(gestorSesion.obtenerSesionActual("a")).thenThrow(
                new ErrorDeNegocioException(ErrorDeNegocioException.SESION_INVALIDA, "Debe iniciar sesión."));

        ErrorDeNegocioException error = assertThrows(ErrorDeNegocioException.class,
                ejecuciones::comprobarSesionActiva);

        assertEquals(ErrorDeNegocioException.SESION_INVALIDA, error.getCodigo());
        assertEquals(0, ejecuciones.enCurso());
    }

    @Test
    void finalizarTerminaLaEjecucion() {
        enSesion("a");
        nuevoGestor();
        ejecuciones.iniciar();

        ejecuciones.finalizar();

        assertEquals(0, ejecuciones.enCurso());
        assertThrows(ErrorDeNegocioException.class, ejecuciones::obtener);
    }

    @Test
    void terminarDevuelveElGestorEnCursoYLoQuita() {
        enSesion("a");
        GestorConsultarSeguimientoBolsines gestor = nuevoGestor();
        ejecuciones.iniciar();

        assertSame(gestor, ejecuciones.terminar());
        assertEquals(0, ejecuciones.enCurso());
        assertNull(ejecuciones.terminar(), "sin ejecución en curso no hay gestor que terminar");
    }

    private void enSesion(String sesionId) {
        when(sesionDelPedido.sesionId()).thenReturn(sesionId);
    }

    private GestorConsultarSeguimientoBolsines nuevoGestor() {
        GestorConsultarSeguimientoBolsines gestor = mock(GestorConsultarSeguimientoBolsines.class);
        when(gestores.getObject()).thenReturn(gestor);
        return gestor;
    }
}
