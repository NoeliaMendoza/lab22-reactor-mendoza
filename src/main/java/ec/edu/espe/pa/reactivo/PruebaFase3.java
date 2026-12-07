package ec.edu.espe.pa.reactivo;

import ec.edu.espe.pa.reactivo.modelo.EstadoIncidencia;
import ec.edu.espe.pa.reactivo.modelo.Incidencia;
import ec.edu.espe.pa.reactivo.traza.Traza;
import reactor.core.scheduler.Schedulers;

public class PruebaFase3 {
    public static void main(String[] args) {
        Incidencia incidencia = new Incidencia("INC-002", EstadoIncidencia.EN_PROCESO);
        System.out.println("Resumen: " + incidencia.resumen());

        try {
            new Incidencia("INC-002", null);
        } catch (NullPointerException error) {
            System.out.println("Validación: " + error.getMessage());
        }

        Traza traza = new Traza("PRUEBA", Schedulers.parallel());
        traza.registrar("SUSCRIPCION", null);
        traza.registrar("DATO_EMITIDO", incidencia.id(), incidencia.resumen());
    }
}