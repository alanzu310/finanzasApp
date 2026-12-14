package finanzas.modelo;

import java.time.LocalDate;
import java.util.UUID;

/** Una compra hecha con una tarjeta de crédito: cuándo, en qué y por cuánto. */
public record CompraTarjeta(String id, LocalDate fecha, String descripcion, double monto) {
    public CompraTarjeta(LocalDate fecha, String descripcion, double monto) {
        this(UUID.randomUUID().toString(), fecha, descripcion, monto);
    }
}
