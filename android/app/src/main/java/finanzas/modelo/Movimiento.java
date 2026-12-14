package finanzas.modelo;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Un ingreso o un gasto. Es inmutable: si te equivocas, se elimina y se crea otro.
 * El id único sirve para reconocerlo al combinar datos de otro equipo.
 */
public final class Movimiento {
    private final LocalDate fecha;
    private final Tipo tipo;
    private final String categoria;
    private final String descripcion;
    private final double monto;
    private final String id;

    public Movimiento(LocalDate fecha, Tipo tipo, String categoria, String descripcion, double monto) {
        this(fecha, tipo, categoria, descripcion, monto, UUID.randomUUID().toString());
    }

    public Movimiento(LocalDate fecha, Tipo tipo, String categoria, String descripcion, double monto, String id) {
        this.fecha = fecha;
        this.tipo = tipo;
        this.categoria = categoria;
        this.descripcion = descripcion;
        this.monto = monto;
        this.id = id;
    }

    public LocalDate fecha() { return fecha; }
    public Tipo tipo() { return tipo; }
    public String categoria() { return categoria; }
    public String descripcion() { return descripcion; }
    public double monto() { return monto; }
    public String id() { return id; }

    /** true si registra lo mismo que 'otro' (fecha, tipo, categoría, descripción y monto), aunque su id sea distinto. */
    public boolean mismoContenido(Movimiento otro) {
        return fecha.equals(otro.fecha) && tipo == otro.tipo && categoria.equals(otro.categoria)
                && descripcion.equals(otro.descripcion) && monto == otro.monto;
    }

    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Movimiento)) return false;
        Movimiento m = (Movimiento) o;
        return mismoContenido(m) && Objects.equals(id, m.id);
    }

    @Override public int hashCode() { return Objects.hash(fecha, tipo, categoria, descripcion, monto, id); }
}
