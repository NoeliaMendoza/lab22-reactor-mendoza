package ec.edu.espe.pa.reactivo.traza;

import reactor.core.scheduler.Scheduler;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

public final class Traza {
    private final String escenario;
    private final Scheduler reloj;
    private final long inicio;
    private final List<String> lineas = new CopyOnWriteArrayList<>();

    public Traza(String escenario, Scheduler reloj) {
        this.escenario = escenario;
        this.reloj = reloj;
        this.inicio = reloj.now(TimeUnit.MILLISECONDS);
    }

    public void registrar(String evento, String id) {
        registrar(evento, id, null);
    }

    public void registrar(String evento, String id, String detalle) {
        long tiempoTranscurrido = reloj.now(TimeUnit.MILLISECONDS) - inicio;
        String hilo = Thread.currentThread().getName();
        String linea = "escenario=%s | evento=%s | id=%s | t=%5d ms | hilo=%s".formatted(
                escenario, evento, id == null ? "-" : id, tiempoTranscurrido, hilo);
        if (detalle != null) {
            linea += " | detalle=" + detalle;
        }
        lineas.add(linea);
        System.out.println(linea);
    }

    public List<String> lineas() {
        return List.copyOf(lineas);
    }
}
