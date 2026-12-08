package ec.edu.espe.pa.reactivo;

import ec.edu.espe.pa.reactivo.flujo.FlujoResumenes;
import ec.edu.espe.pa.reactivo.servicio.ModoSimulacion;
import ec.edu.espe.pa.reactivo.servicio.ServicioIncidencias;
import ec.edu.espe.pa.reactivo.traza.Traza;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;
import reactor.test.publisher.PublisherProbe;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlujoResumenesTest {
    private static final Duration DEMORA_ESPERADA = Duration.ofMillis(200);
    private static final Duration ANTES_DE_ENTREGA = Duration.ofMillis(199);
    private static final Duration UN_MILISEGUNDO = Duration.ofMillis(1);
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(2);

    private static Flux<String> crearFlujo(
            ModoSimulacion modo, String escenario, AtomicReference<Traza> trazaCreada) {
        Traza traza = new Traza(escenario, Schedulers.parallel());
        trazaCreada.set(traza);
        ServicioIncidencias servicio = new ServicioIncidencias(modo, traza);
        return new FlujoResumenes(servicio, traza).resumenes();
    }

    @Test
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
    void errorEnInc002SePropagaYNoSeEmiteInc003() {
        AtomicReference<Traza> traza = new AtomicReference<>();

        StepVerifier.withVirtualTime(() ->
                        crearFlujo(ModoSimulacion.FALLO_INC_002, "ERROR", traza))
                .expectSubscription()
                .thenAwait(DEMORA_ESPERADA)
                .expectNext("INC-001 - ABIERTA")
                .expectNoEvent(ANTES_DE_ENTREGA)
                .thenAwait(UN_MILISEGUNDO)
                .expectErrorSatisfies(error -> {
                    assertInstanceOf(IllegalStateException.class, error);
                    assertEquals("Consulta fallida: INC-002", error.getMessage());
                })
                .verify(TIEMPO_MAXIMO);

        assertFalse(
                traza.get().lineas().stream().anyMatch(linea -> linea.contains("INC-003")),
                "INC-003 debe quedar sin consultar después del fallo de INC-002"
        );
    }

    @Test
    void cancelacionTrasLaPrimeraLineaLlegaALaFuente() {
        AtomicReference<Traza> traza = new AtomicReference<>();
        AtomicReference<PublisherProbe<String>> sondaCreada = new AtomicReference<>();

        StepVerifier.withVirtualTime(() -> {
                    Flux<String> flujo = crearFlujo(ModoSimulacion.NORMAL, "CANCELACION", traza);
                    PublisherProbe<String> sonda = PublisherProbe.of(flujo);
                    sondaCreada.set(sonda);
                    return sonda.flux();
                })
                .expectSubscription()
                .thenAwait(DEMORA_ESPERADA)
                .expectNext("INC-001 - ABIERTA")
                .thenCancel()
                .verify(TIEMPO_MAXIMO);

        sondaCreada.get().assertWasCancelled();

        assertTrue(
                traza.get().lineas().stream()
                        .anyMatch(linea -> linea.contains("evento=CANCELACION")),
                "La traza debe registrar el evento CANCELACION"
        );
        assertFalse(
                traza.get().lineas().stream().anyMatch(linea -> linea.contains("INC-002")),
                "INC-002 debe quedar sin consultar después de cancelar"
        );
    }
}