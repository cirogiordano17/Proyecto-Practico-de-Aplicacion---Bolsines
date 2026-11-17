package com.utn.bolsines.patrones;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Validación compartida por los tres adaptadores (RF-015, RF-017, CL-007,
 * CL-018, CL-019).
 */
class ValidadorUbicacionTest {

    @Test
    void normalizaUnaUbicacionValidaConSegundos() {
        assertThat(ValidadorUbicacion.fila("101", "-31.4201", "-64.1888", "2026-03-07T12:32:15"))
                .hasValueSatisfying(fila -> assertThat(fila).containsExactly("101", "-31.4201", "-64.1888", "2026-03-07T12:32:15"));
    }

    @Test
    void aceptaLaFechaSinSegundos() {
        assertThat(ValidadorUbicacion.fila("101", "-31.4201", "-64.1888", "2026-03-07T12:30"))
                .hasValueSatisfying(fila -> assertThat(fila).containsExactly("101", "-31.4201", "-64.1888", "2026-03-07T12:30"));
    }

    @Test
    void recortaEspacios() {
        assertThat(ValidadorUbicacion.fila(" 101 ", " -31.4201", "-64.1888 ", " 2026-03-07T12:30 "))
                .hasValueSatisfying(fila -> assertThat(fila).containsExactly("101", "-31.4201", "-64.1888", "2026-03-07T12:30"));
    }

    @Test
    void descartaLatitudYLongitudFueraDeRango() {
        assertThat(ValidadorUbicacion.fila("101", "200", "-64.1888", "2026-03-07T12:30")).isEmpty();
        assertThat(ValidadorUbicacion.fila("101", "-90.5", "-64.1888", "2026-03-07T12:30")).isEmpty();
        assertThat(ValidadorUbicacion.fila("101", "-31.4201", "180.1", "2026-03-07T12:30")).isEmpty();
    }

    @Test
    void aceptaLosLimitesDeLosRangos() {
        assertThat(ValidadorUbicacion.fila("101", "90", "-180", "2026-03-07T12:30")).isPresent();
    }

    @Test
    void descartaDatosFaltantesOVacios() {
        assertThat(ValidadorUbicacion.fila(null, "-31.4", "-64.1", "2026-03-07T12:30")).isEmpty();
        assertThat(ValidadorUbicacion.fila("101", "", "-64.1", "2026-03-07T12:30")).isEmpty();
        assertThat(ValidadorUbicacion.fila("101", "-31.4", "null", "2026-03-07T12:30")).isEmpty();
        assertThat(ValidadorUbicacion.fila("101", "-31.4", "-64.1", null)).isEmpty();
    }

    @Test
    void descartaValoresQueNoSonNumerosOFechas() {
        assertThat(ValidadorUbicacion.fila("101.5", "-31.4", "-64.1", "2026-03-07T12:30")).isEmpty();
        assertThat(ValidadorUbicacion.fila("101", "norte", "-64.1", "2026-03-07T12:30")).isEmpty();
        assertThat(ValidadorUbicacion.fila("101", "NaN", "-64.1", "2026-03-07T12:30")).isEmpty();
        assertThat(ValidadorUbicacion.fila("101", "-31.4", "-64.1", "07/03/2026 12:30")).isEmpty();
    }

    @Test
    void agregarSumaLaFilaAlFinalSinModificarElArregloOriginal() {
        String[][] filas = {{"101", "1.0", "2.0", "2026-03-07T12:30"}};
        String[] nueva = {"102", "3.0", "4.0", "2026-03-07T12:31"};

        String[][] resultado = ValidadorUbicacion.agregar(filas, nueva);

        assertThat(resultado).hasNumberOfRows(2);
        assertThat(resultado[1]).isEqualTo(nueva);
        assertThat(filas).hasNumberOfRows(1);
    }

    @Test
    void descartaLaFilaAgregadaSiEsDeOtroBolsin() {
        String[][] filas = {{"101", "1.0", "2.0", "2026-03-07T12:30"}, {"999", "3.0", "4.0", "2026-03-07T12:31"}};

        assertThat(ValidadorUbicacion.descartarFilaAjena(filas, 1, 102)).hasNumberOfRows(1);
        assertThat(ValidadorUbicacion.descartarFilaAjena(filas, 1, 999)).hasNumberOfRows(2);
        assertThat(ValidadorUbicacion.descartarFilaAjena(filas, 2, 102)).hasNumberOfRows(2);
    }
}
