package ec.edu.espe.pa.reactivo.modelo;

import java.util.Objects;

public record Incidencia(String id, EstadoIncidencia estado) {
    public Incidencia {
        Objects.requireNonNull(id, "El id es obligatorio");
        Objects.requireNonNull(estado, "El estado es obligatorio");
    }

    public String resumen() {
        return id + " - " + estado;
    }
}