package ec.edu.espe.pa.reactivo;

import ec.edu.espe.pa.reactivo.modelo.EstadoIncidencia;
import ec.edu.espe.pa.reactivo.modelo.Incidencia;
import ec.edu.espe.pa.reactivo.servicio.ModoSimulacion;
import ec.edu.espe.pa.reactivo.servicio.ServicioIncidencias;
import ec.edu.espe.pa.reactivo.traza.Traza;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.fail;

class ServicioIncidenciasTest {
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(2);

    private static ServicioIncidencias servicio(ModoSimulacion modo) {
        return new ServicioIncidencias(modo, new Traza("SERVICIO", Schedulers.parallel()));
    }

    @Test
    @Disabled("Activa esta prueba cuando estén completos el servicio y la traza")
    void laDemoraIniciaAlSuscribirseYDura200Ms() {
        StepVerifier.withVirtualTime(() -> servicio(ModoSimulacion.NORMAL).consultar("INC-001"))
                .expectSubscription()
                .expectNoEvent(Duration.ofMillis(199))
                .thenAwait(Duration.ofMillis(1))
                .expectNext(new Incidencia("INC-001", EstadoIncidencia.ABIERTA))
                .expectComplete()
                .verify(TIEMPO_MAXIMO);
    }

    @Test
    @Disabled("Pendiente del paso 7.4")
    void enModoDePruebaInc002FallaDespuesDeSuDemora() {
        // TODO: sigue la prueba modelo con FALLO_INC_002 e INC-002.
        // Comprueba los 199 ms sin eventos y el error esperado al llegar a los 200 ms.
        fail("Completa las expectativas del fallo simulado");
    }

    @Test
    @Disabled("Pendiente del paso 7.4")
    void definirLaConsultaNoLaEjecuta() {
        // TODO: crea una Traza, define la consulta sin suscribirte y verifica que siga vacía.
        fail("Completa la comprobación de la consulta sin suscripción");
    }
}
