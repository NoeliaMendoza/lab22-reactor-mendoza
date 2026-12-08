package ec.edu.espe.pa.reactivo;

import ec.edu.espe.pa.reactivo.modelo.EstadoIncidencia;
import ec.edu.espe.pa.reactivo.modelo.Incidencia;
import ec.edu.espe.pa.reactivo.servicio.ModoSimulacion;
import ec.edu.espe.pa.reactivo.servicio.ServicioIncidencias;
import ec.edu.espe.pa.reactivo.traza.Traza;
import org.junit.jupiter.api.Test;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServicioIncidenciasTest {
    private static final Duration ANTES_DE_ENTREGA = Duration.ofMillis(199);
    private static final Duration UN_MILISEGUNDO = Duration.ofMillis(1);
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(2);

    @Test
    void consultaNormalEntregaIncidenciaTras200Milisegundos() {
        StepVerifier.withVirtualTime(() -> {
                    Traza traza = new Traza("NORMAL", Schedulers.parallel());
                    ServicioIncidencias servicio =
                            new ServicioIncidencias(ModoSimulacion.NORMAL, traza);
                    return servicio.consultar("INC-001");
                })
                .expectSubscription()
                .expectNoEvent(ANTES_DE_ENTREGA)
                .thenAwait(UN_MILISEGUNDO)
                .expectNext(new Incidencia("INC-001", EstadoIncidencia.ABIERTA))
                .expectComplete()
                .verify(TIEMPO_MAXIMO);
    }

    @Test
    void consultaEnModoFalloEmiteElErrorTras200Milisegundos() {
        StepVerifier.withVirtualTime(() -> {
                    Traza traza = new Traza("ERROR", Schedulers.parallel());
                    ServicioIncidencias servicio =
                            new ServicioIncidencias(ModoSimulacion.FALLO_INC_002, traza);
                    return servicio.consultar("INC-002");
                })
                .expectSubscription()
                .expectNoEvent(ANTES_DE_ENTREGA)
                .thenAwait(UN_MILISEGUNDO)
                .expectErrorSatisfies(error -> {
                    assertInstanceOf(IllegalStateException.class, error);
                    assertEquals("Consulta fallida: INC-002", error.getMessage());
                })
                .verify(TIEMPO_MAXIMO);
    }

    @Test
    void crearLaConsultaSinSuscribirseDejaLaTrazaVacia() {
        Traza traza = new Traza("SIN_SUSCRIPCION", Schedulers.parallel());
        ServicioIncidencias servicio =
                new ServicioIncidencias(ModoSimulacion.NORMAL, traza);

        servicio.consultar("INC-001");

        assertTrue(traza.lineas().isEmpty(),
                "La consulta debe empezar al suscribirse");
    }
}