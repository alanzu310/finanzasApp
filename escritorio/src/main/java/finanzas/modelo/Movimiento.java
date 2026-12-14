package finanzas.modelo;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Un ingreso o un gasto. Es inmutable: si te equivocas, se elimina y se crea otro.
 * El id único sirve para reconocerlo al combinar datos de otro equipo.
 */
public record Movimiento(LocalDate fecha, Tipo tipo, String categoria, String descripcion, double monto, String id) {
    public Movimiento(LocalDate fecha, Tipo tipo, String categoria, String descripcion, double monto) {
        this(fecha, tipo, categoria, descripcion, monto, UUID.randomUUID().toString());
    }

    /** true si registra lo mismo que 'otro' (fecha, tipo, categoría, descripción y monto), aunque su id sea distinto. */
    public boolean mismoContenido(Movimiento otro) {
        return fecha.equals(otro.fecha) && tipo == otro.tipo && categoria.equals(otro.categoria)
                && descripcion.equals(otro.descripcion) && monto == otro.monto;
    }
}
