package ec.edu.espe.pa.reactivo;

import ec.edu.espe.pa.reactivo.flujo.FlujoResumenes;
import ec.edu.espe.pa.reactivo.servicio.ModoSimulacion;
import ec.edu.espe.pa.reactivo.servicio.ServicioIncidencias;
import ec.edu.espe.pa.reactivo.traza.Traza;
import reactor.core.scheduler.Schedulers;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class PruebaFase5 {
    public static void main(String[] args) throws InterruptedException {
        Traza traza = new Traza("PRUEBA_FASE_5", Schedulers.parallel());
        ServicioIncidencias servicio = new ServicioIncidencias(ModoSimulacion.NORMAL, traza);
        FlujoResumenes flujo = new FlujoResumenes(servicio, traza);
        CountDownLatch fin = new CountDownLatch(1);

        flujo.resumenes()
                .doFinally(senal -> fin.countDown())
                .subscribe(
                        linea -> {},
                        error -> System.err.println(error.getMessage())
                );

        if (!fin.await(3, TimeUnit.SECONDS)) {
            throw new IllegalStateException("El flujo excedió el tiempo de prueba");
        }
    }
}