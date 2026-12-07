package ec.edu.espe.pa.reactivo;

import ec.edu.espe.pa.reactivo.modelo.Incidencia;
import ec.edu.espe.pa.reactivo.servicio.ModoSimulacion;
import ec.edu.espe.pa.reactivo.servicio.ServicioIncidencias;
import ec.edu.espe.pa.reactivo.traza.Traza;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class PruebaFase4 {
    public static void main(String[] args) throws InterruptedException {
        probar(ModoSimulacion.NORMAL, "INC-001");
        probar(ModoSimulacion.FALLO_INC_002, "INC-002");
    }

    private static void probar(ModoSimulacion modo, String id)
            throws InterruptedException {
        Traza traza = new Traza(modo.name(), Schedulers.parallel());
        ServicioIncidencias servicio = new ServicioIncidencias(modo, traza);
        Mono<Incidencia> consulta = servicio.consultar(id);

        System.out.println("Antes de suscribirse (" + modo + "): " + traza.lineas());

        CountDownLatch fin = new CountDownLatch(1);
        consulta.doFinally(senal -> fin.countDown())
                .subscribe(
                        incidencia -> traza.registrar("RESULTADO", id, incidencia.resumen()),
                        error -> traza.registrar("ERROR", id, error.getMessage())
                );

        if (!fin.await(2, TimeUnit.SECONDS)) {
            throw new IllegalStateException("La consulta excedió el tiempo de prueba");
        }
    }
}