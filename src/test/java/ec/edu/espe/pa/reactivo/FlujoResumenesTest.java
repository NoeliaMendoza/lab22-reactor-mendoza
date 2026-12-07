package ec.edu.espe.pa.reactivo;

import ec.edu.espe.pa.reactivo.flujo.FlujoResumenes;
import ec.edu.espe.pa.reactivo.servicio.ModoSimulacion;
import ec.edu.espe.pa.reactivo.servicio.ServicioIncidencias;
import ec.edu.espe.pa.reactivo.traza.Traza;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.fail;

class FlujoResumenesTest {
    private static final Duration ANTES_DE_ENTREGA = Duration.ofMillis(199);
    private static final Duration UN_MILISEGUNDO = Duration.ofMillis(1);
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(2);

    private static Flux<String> crearFlujo(ModoSimulacion modo, String escenario,
                                           AtomicReference<Traza> trazaCreada) {
        Traza traza = new Traza(escenario, Schedulers.parallel());
        trazaCreada.set(traza);
        return new FlujoResumenes(new ServicioIncidencias(modo, traza), traza).resumenes();
    }

    @Test
    @Disabled("Activa esta prueba cuando esté completo FlujoResumenes")
    void exitoEmiteLasTresLineasEnOrdenYCompleta() {
        AtomicReference<Traza> traza = new AtomicReference<>();
        StepVerifier.withVirtualTime(() -> crearFlujo(ModoSimulacion.NORMAL, "EXITO", traza))
                .expectSubscription()
                .expectNoEvent(ANTES_DE_ENTREGA)
                .thenAwait(UN_MILISEGUNDO)
                .expectNext("INC-001 - ABIERTA")
                .expectNoEvent(ANTES_DE_ENTREGA)
                .thenAwait(UN_MILISEGUNDO)
                .expectNext("INC-002 - EN_PROCESO")
                .expectNoEvent(ANTES_DE_ENTREGA)
                .thenAwait(UN_MILISEGUNDO)
                .expectNext("INC-003 - CERRADA")
                .expectComplete()
                .verify(TIEMPO_MAXIMO);
    }

    @Test
    @Disabled("Pendiente del paso 7.2")
    void errorEnInc002SePropagaYNoSeEmiteInc003() {
        // TODO: usa crearFlujo con FALLO_INC_002 dentro del proveedor de withVirtualTime.
        // Comprueba el primer resumen, el tipo y mensaje del error y que INC-003 no figure en la traza.
        fail("Completa el escenario de error");
    }

    @Test
    @Disabled("Pendiente del paso 7.3")
    void cancelacionTrasLaPrimeraLineaLlegaALaFuente() {
        // TODO: envuelve el flujo con PublisherProbe y usa thenCancel tras el primer resumen.
        // Comprueba la cancelación en la sonda y que no se inició la segunda consulta.
        fail("Completa el escenario de cancelación");
    }
}
