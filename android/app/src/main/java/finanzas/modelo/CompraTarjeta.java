package finanzas.modelo;

import java.time.LocalDate;
import java.util.UUID;

/** Una compra hecha con una tarjeta de crédito: cuándo, en qué y por cuánto. */
public final class CompraTarjeta {
    private final String id;
    private final LocalDate fecha;
    private final String descripcion;
    private final double monto;

    public CompraTarjeta(LocalDate fecha, String descripcion, double monto) {
        this(UUID.randomUUID().toString(), fecha, descripcion, monto);
    }

    public CompraTarjeta(String id, LocalDate fecha, String descripcion, double monto) {
        this.id = id;
        this.fecha = fecha;
        this.descripcion = descripcion;
        this.monto = monto;
    }

    public String id() { return id; }
    public LocalDate fecha() { return fecha; }
    public String descripcion() { return descripcion; }
    public double monto() { return monto; }
}
