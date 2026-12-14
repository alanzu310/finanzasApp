package finanzas.modelo;

import java.time.LocalDate;
import java.util.UUID;

/** Un abono a una meta o un pago a una tarjeta: cuándo y por cuánto. */
public final class Operacion {
    private final String id;
    private final LocalDate fecha;
    private final double monto;

    public Operacion(LocalDate fecha, double monto) { this(UUID.randomUUID().toString(), fecha, monto); }

    public Operacion(String id, LocalDate fecha, double monto) {
        this.id = id;
        this.fecha = fecha;
        this.monto = monto;
    }

    public String id() { return id; }
    public LocalDate fecha() { return fecha; }
    public double monto() { return monto; }
}
