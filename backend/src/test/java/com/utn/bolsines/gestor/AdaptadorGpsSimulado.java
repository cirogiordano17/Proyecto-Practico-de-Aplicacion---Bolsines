package com.utn.bolsines.gestor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.utn.bolsines.modelo.Bolsin;
import com.utn.bolsines.patrones.IAdaptadorGPS;

/**
 * Doble de {@link IAdaptadorGPS} para los tests del gestor (P-16): devuelve la
 * fila configurada para cada bolsín y registra cada llamada con los números
 * recibidos, para verificar que el gestor hace una sola llamada por consulta.
 */
class AdaptadorGpsSimulado implements IAdaptadorGPS {

    private final Map<Integer, List<String[]>> respuestas = new HashMap<>();
    private final Map<Integer, Integer> consultasPorBolsin = new HashMap<>();
    private final List<List<Integer>> llamadas = new ArrayList<>();

    /** El bolsín responde siempre con esa ubicación. */
    void ubica(int numero, double latitud, double longitud, LocalDateTime fechaHora) {
        List<String[]> secuencia = new ArrayList<>();
        secuencia.add(fila(numero, latitud, longitud, fechaHora));
        respuestas.put(numero, secuencia);
    }

    /** El bolsín no tiene ubicación en la primera consulta y sí en la siguiente. */
    void ubicaRecienEnLaSegundaConsulta(int numero, double latitud, double longitud, LocalDateTime fechaHora) {
        List<String[]> secuencia = new ArrayList<>();
        secuencia.add(null);
        secuencia.add(fila(numero, latitud, longitud, fechaHora));
        respuestas.put(numero, secuencia);
    }

    /** Devuelve una fila arbitraria para el bolsín (para probar filas inválidas). */
    void responde(int numero, String... fila) {
        List<String[]> secuencia = new ArrayList<>();
        secuencia.add(fila);
        respuestas.put(numero, secuencia);
    }

    int vecesConsultado(int numero) {
        return consultasPorBolsin.getOrDefault(numero, 0);
    }

    List<List<Integer>> llamadas() {
        return llamadas;
    }

    @Override
    public String[][] obtenerDatosLocalizacion(Bolsin[] bolsines) {
        List<Integer> numeros = new ArrayList<>();
        List<String[]> filas = new ArrayList<>();
        for (Bolsin bolsin : bolsines) {
            int numero = bolsin.getNumeroBolsin();
            numeros.add(numero);
            int vez = consultasPorBolsin.merge(numero, 1, Integer::sum);
            List<String[]> secuencia = respuestas.get(numero);
            if (secuencia != null && !secuencia.isEmpty()) {
                String[] fila = secuencia.get(Math.min(vez, secuencia.size()) - 1);
                if (fila != null) {
                    filas.add(fila);
                }
            }
        }
        llamadas.add(numeros);
        return filas.toArray(new String[0][]);
    }

    @Override
    public void solicitarDatosUbicacionBolsin(Bolsin[] bolsines) {
        obtenerDatosLocalizacion(bolsines);
    }

    @Override
    public void adaptarDatosUbicacion() {
        // El doble no adapta respuestas: devuelve las filas ya armadas.
    }

    private static String[] fila(int numero, double latitud, double longitud, LocalDateTime fechaHora) {
        return new String[] {String.valueOf(numero), String.valueOf(latitud), String.valueOf(longitud),
                fechaHora.toString()};
    }
}
