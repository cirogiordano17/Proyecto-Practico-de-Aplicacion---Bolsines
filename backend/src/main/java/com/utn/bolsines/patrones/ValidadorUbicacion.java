package com.utn.bolsines.patrones;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Optional;

/**
 * Validación y normalización de una fila de ubicación, compartida por los
 * tres adaptadores (RF-015, RF-017, P-17).
 *
 * <p>Una fila tiene cuatro valores en este orden: número de bolsín, latitud,
 * longitud y fecha/hora de última actualización. Se descarta si falta un dato,
 * si no es numérico, si las coordenadas están fuera de rango o si la fecha no
 * es un {@code LocalDateTime} (con o sin segundos, CL-018).</p>
 */
public final class ValidadorUbicacion {

    private ValidadorUbicacion() {
    }

    /** Fila normalizada, o vacío si los datos no forman una ubicación válida. */
    public static Optional<String[]> fila(String numero, String latitud, String longitud, String fechaHora) {
        Integer numeroBolsin = aEntero(numero);
        Double latitudInformada = aDecimal(latitud);
        Double longitudInformada = aDecimal(longitud);
        LocalDateTime fechaHoraInformada = aFechaHora(fechaHora);
        if (numeroBolsin == null || latitudInformada == null || longitudInformada == null
                || fechaHoraInformada == null) {
            return Optional.empty();
        }
        if (latitudInformada < -90 || latitudInformada > 90 || longitudInformada < -180 || longitudInformada > 180) {
            return Optional.empty();
        }
        return Optional.of(new String[] {String.valueOf(numeroBolsin), String.valueOf(latitudInformada),
                String.valueOf(longitudInformada), fechaHoraInformada.toString()});
    }

    /** Devuelve un arreglo nuevo con la fila agregada al final. */
    public static String[][] agregar(String[][] filas, String[] fila) {
        String[][] resultado = Arrays.copyOf(filas, filas.length + 1);
        resultado[filas.length] = fila;
        return resultado;
    }

    /** Devuelve un arreglo nuevo con el número de bolsín agregado al final ({@code nroBolsines}). */
    public static int[] agregar(int[] numeros, int numero) {
        int[] resultado = Arrays.copyOf(numeros, numeros.length + 1);
        resultado[numeros.length] = numero;
        return resultado;
    }

    /** Devuelve un arreglo nuevo con el código agregado al final ({@code codigoCMDestino}). */
    public static String[] agregar(String[] codigos, String codigo) {
        String[] resultado = Arrays.copyOf(codigos, codigos.length + 1);
        resultado[codigos.length] = codigo;
        return resultado;
    }

    /**
     * Si la consulta de un bolsín agregó una fila (posición {@code desde}) con
     * otro número de bolsín, la descarta (CL-019).
     */
    public static String[][] descartarFilaAjena(String[][] filas, int desde, int numeroBolsin) {
        if (filas.length <= desde || String.valueOf(numeroBolsin).equals(filas[desde][0])) {
            return filas;
        }
        return Arrays.copyOf(filas, desde);
    }

    private static Integer aEntero(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(valor.trim());
        } catch (NumberFormatException error) {
            return null;
        }
    }

    private static Double aDecimal(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            double decimal = Double.parseDouble(valor.trim());
            return Double.isFinite(decimal) ? decimal : null;
        } catch (NumberFormatException error) {
            return null;
        }
    }

    private static LocalDateTime aFechaHora(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(valor.trim());
        } catch (DateTimeParseException error) {
            return null;
        }
    }
}
