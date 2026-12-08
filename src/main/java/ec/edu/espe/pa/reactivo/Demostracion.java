package ec.edu.espe.pa.reactivo;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class Demostracion {
    public static void main(String[] args) throws InterruptedException {
        Mono<String> saludo = Mono.delay(Duration.ofMillis(200))
                .map(tick -> "hola desde " + Thread.currentThread().getName())
                .doOnSubscribe(suscripcion -> System.out.println(
                        "onSubscribe en " + Thread.currentThread().getName()));

        System.out.println("Mono definido; todavía no hay suscripción");

        Flux<Integer> numeros = Flux.just(1, 2, 3)
                .map(numero -> {
                    if (numero == 3) {
                        throw new IllegalStateException("falla en " + numero);
                    }
                    return numero * 10;
                })
                .doOnNext(numero -> System.out.println("onNext " + numero))
                .doOnComplete(() -> System.out.println("onComplete"))
                .doOnError(error -> System.out.println("onError " + error.getMessage()));

        CountDownLatch fin = new CountDownLatch(1);
        saludo.doFinally(senal -> fin.countDown())
                .subscribe(texto -> System.out.println("Recibido: " + texto));
        System.out.println("main sigue libre mientras corre la demora");
        numeros.subscribe(numero -> { }, error -> { });
        if (!fin.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("La demostración superó el tiempo de espera");
        }

        compararCancelacion(1);
        compararCancelacion(3);
    }

    private static void compararCancelacion(int limite) {
        Flux<String> fuente = Flux.just("A", "B", "C");

        System.out.printf("== doOnCancel antes de take(%d) ==%n", limite);
        fuente.doOnCancel(() -> System.out.println("Cancelacion observada en la fuente"))
                .take(limite)
                .subscribe(System.out::println, System.err::println,
                        () -> System.out.println("onComplete del consumidor"));

        System.out.printf("== doOnCancel después de take(%d) ==%n", limite);
        fuente.take(limite)
                .doOnCancel(() -> System.out.println("Cancelacion observada después de take"))
                .subscribe(System.out::println, System.err::println,
                        () -> System.out.println("onComplete del consumidor"));
    }
}
