package finanzas.modelo;

import java.time.LocalDate;
import java.util.UUID;

/** Un abono a una meta o un pago a una tarjeta: cuándo y por cuánto. */
public record Operacion(String id, LocalDate fecha, double monto) {
    public Operacion(LocalDate fecha, double monto) { this(UUID.randomUUID().toString(), fecha, monto); }
}
