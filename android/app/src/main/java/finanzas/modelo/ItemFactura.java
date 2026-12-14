package finanzas.modelo;

/** Un producto o servicio del detalle de una factura y lo que costó. */
public final class ItemFactura {
    private final String descripcion;
    private final double monto;

    public ItemFactura(String descripcion, double monto) {
        if (descripcion == null || descripcion.trim().isEmpty()) throw new IllegalArgumentException("Escribe qué compraste");
        if (monto <= 0) throw new IllegalArgumentException("El monto debe ser mayor que 0");
        this.descripcion = descripcion.trim();
        this.monto = monto;
    }

    public String getDescripcion() { return descripcion; }
    public double getMonto() { return monto; }
}
