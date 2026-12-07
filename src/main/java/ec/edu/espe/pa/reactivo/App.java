package ec.edu.espe.pa.reactivo;

import ec.edu.espe.pa.reactivo.flujo.FlujoResumenes;
import ec.edu.espe.pa.reactivo.servicio.ModoSimulacion;
import ec.edu.espe.pa.reactivo.servicio.ServicioIncidencias;
import ec.edu.espe.pa.reactivo.traza.Traza;
import reactor.core.publisher.BaseSubscriber;
import reactor.core.publisher.SignalType;
import reactor.core.scheduler.Schedulers;

import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class App {
    public static void main(String[] args) throws InterruptedException {
        String escenario = args.length == 0 ? "" : args[0].toUpperCase(Locale.ROOT);

        switch (escenario) {
            case "EXITO" -> ejecutar("EXITO", ModoSimulacion.NORMAL, false);
            case "ERROR" -> ejecutar("ERROR", ModoSimulacion.FALLO_INC_002, false);
            case "CANCELACION" -> ejecutar("CANCELACION", ModoSimulacion.NORMAL, true);
            default -> System.out.println("Use EXITO, ERROR o CANCELACION");
        }
    }

    static void ejecutar(String escenario, ModoSimulacion modo, boolean cancelarTrasPrimera)
            throws InterruptedException {
        Traza traza = new Traza(escenario, Schedulers.parallel());
        ServicioIncidencias servicio = new ServicioIncidencias(modo, traza);
        FlujoResumenes flujo = new FlujoResumenes(servicio, traza);
        CountDownLatch fin = new CountDownLatch(1);

        flujo.resumenes().subscribe(new BaseSubscriber<String>() {
            @Override
            protected void hookOnNext(String linea) {
                String id = linea.substring(0, linea.indexOf(" - "));
                traza.registrar("CONSUMIDOR_RECIBE", id, linea);

                if (cancelarTrasPrimera) {
                    cancel();
                }
            }

            @Override
            protected void hookOnComplete() {
                traza.registrar("CONSUMIDOR_COMPLETA", null);
            }

            @Override
            protected void hookOnError(Throwable error) {
                traza.registrar("CONSUMIDOR_ERROR", null, error.getMessage());
            }

            @Override
            protected void hookOnCancel() {
                traza.registrar("CONSUMIDOR_CANCELA", null);
            }

            @Override
            protected void hookFinally(SignalType tipo) {
                fin.countDown();
            }
        });

        traza.registrar("MAIN_LIBRE", null);

        // La espera ocurre en main, fuera de la canalización.
        if (!fin.await(5, TimeUnit.SECONDS)) {
            traza.registrar("TIEMPO_MAXIMO", null);
        }

        if (cancelarTrasPrimera) {
            TimeUnit.MILLISECONDS.sleep(600);
            traza.registrar("FIN_OBSERVACION", null);
        }
    }
}