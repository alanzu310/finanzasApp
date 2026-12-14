package finanzas.modelo;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Tarjeta de crédito: sus condiciones (cupo, tasa), su saldo pendiente y el detalle de compras y pagos. */
public class Tarjeta {
    private final String id;              // identificador único, para reconocerla al combinar datos de otro equipo
    private final String nombre;
    private final double cupo;
    private final double tasaAnual;       // porcentaje, por ejemplo 16.77
    private double saldo;
    private final double capitalMinPct;   // % del saldo que se amortiza como mínimo cada mes
    private final int plazo;              // meses en los que se quiere liquidar la deuda
    private final List<CompraTarjeta> compras = new ArrayList<>();
    private final List<Operacion> pagos = new ArrayList<>();

    public Tarjeta(String nombre, double cupo, double tasaAnual, double saldo, double capitalMinPct, int plazo) {
        this(UUID.randomUUID().toString(), nombre, cupo, tasaAnual, saldo, capitalMinPct, plazo);
    }

    public Tarjeta(String id, String nombre, double cupo, double tasaAnual, double saldo, double capitalMinPct, int plazo) {
        if (nombre == null || nombre.trim().isEmpty()) throw new IllegalArgumentException("El nombre es obligatorio");
        if (cupo < 0 || tasaAnual < 0 || saldo < 0) throw new IllegalArgumentException("Cupo, tasa y saldo no pueden ser negativos");
        if (capitalMinPct < 0 || capitalMinPct > 100) throw new IllegalArgumentException("El capital mínimo debe estar entre 0 y 100");
        if (plazo < 1) throw new IllegalArgumentException("El plazo debe ser de al menos 1 mes");
        this.id = id;
        this.nombre = nombre;
        this.cupo = cupo;
        this.tasaAnual = tasaAnual;
        this.saldo = saldo;
        this.capitalMinPct = capitalMinPct;
        this.plazo = plazo;
    }

    public String getId() { return id; }
    public String getNombre() { return nombre; }
    public double getCupo() { return cupo; }
    public double getTasaAnual() { return tasaAnual; }
    public double getSaldo() { return saldo; }
    public double getCapitalMinPct() { return capitalMinPct; }
    public int getPlazo() { return plazo; }
    public List<CompraTarjeta> getCompras() { return Collections.unmodifiableList(compras); }
    public List<Operacion> getPagos() { return Collections.unmodifiableList(pagos); }

    /** Tasa mensual como fracción (tasa anual / 12). */
    public double tasaMensual() { return tasaAnual / 100.0 / 12.0; }

    public double disponible() { return Math.max(0, cupo - saldo); }

    /** Porcentaje del cupo que está en uso. */
    public double usoCupoPct() { return cupo > 0 ? saldo / cupo * 100 : 0; }

    /** Suma la compra al saldo y la guarda en el detalle de gastos de la tarjeta. */
    public CompraTarjeta registrarCompra(LocalDate fecha, String descripcion, double monto) {
        CompraTarjeta compra = new CompraTarjeta(fecha, descripcion == null ? "" : descripcion.trim(), monto);
        aplicarCompra(compra);
        return compra;
    }

    /** Suma al saldo una compra ya creada (por ejemplo, una que viene de otro equipo) y la guarda en el detalle. */
    public void aplicarCompra(CompraTarjeta compra) {
        if (compra.monto() <= 0) throw new IllegalArgumentException("El monto debe ser mayor que 0");
        saldo += compra.monto();
        compras.add(compra);
    }

    /** Baja el saldo (nunca por debajo de 0) y guarda el pago en el detalle de la tarjeta. */
    public Operacion registrarPago(LocalDate fecha, double monto) {
        Operacion pago = new Operacion(fecha, monto);
        aplicarPago(pago);
        return pago;
    }

    /** Resta del saldo un pago ya creado (por ejemplo, uno que viene de otro equipo) y lo guarda en el detalle. */
    public void aplicarPago(Operacion pago) {
        if (pago.monto() <= 0) throw new IllegalArgumentException("El monto debe ser mayor que 0");
        saldo = Math.max(0, saldo - pago.monto());
        pagos.add(pago);
    }

    /** Agregan al detalle una compra o un pago ya guardados, sin tocar el saldo (se usan al cargar los datos). */
    public void cargarCompra(CompraTarjeta compra) { compras.add(compra); }
    public void cargarPago(Operacion pago) { pagos.add(pago); }
}
