package finanzas.modelo;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Meta de ahorro: un objetivo, lo que se lleva ahorrado y el detalle de los abonos. */
public class Meta {
    private final String id;   // identificador único, para reconocerla al combinar datos de otro equipo
    private final String nombre;
    private final double objetivo;
    private double ahorrado;
    private final List<Operacion> abonos = new ArrayList<>();

    public Meta(String nombre, double objetivo, double ahorrado) {
        this(UUID.randomUUID().toString(), nombre, objetivo, ahorrado);
    }

    public Meta(String id, String nombre, double objetivo, double ahorrado) {
        if (nombre == null || nombre.trim().isEmpty()) throw new IllegalArgumentException("El nombre es obligatorio");
        if (objetivo <= 0) throw new IllegalArgumentException("El objetivo debe ser mayor que 0");
        if (ahorrado < 0) throw new IllegalArgumentException("Lo ahorrado no puede ser negativo");
        this.id = id;
        this.nombre = nombre;
        this.objetivo = objetivo;
        this.ahorrado = ahorrado;
    }

    public String getId() { return id; }
    public String getNombre() { return nombre; }
    public double getObjetivo() { return objetivo; }
    public double getAhorrado() { return ahorrado; }
    public List<Operacion> getAbonos() { return Collections.unmodifiableList(abonos); }

    public Operacion abonar(LocalDate fecha, double monto) {
        Operacion abono = new Operacion(fecha, monto);
        aplicarAbono(abono);
        return abono;
    }

    /** Suma un abono ya creado (por ejemplo, uno que viene de otro equipo) y lo guarda en el detalle. */
    public void aplicarAbono(Operacion abono) {
        if (abono.monto() <= 0) throw new IllegalArgumentException("El abono debe ser mayor que 0");
        ahorrado += abono.monto();
        abonos.add(abono);
    }

    /** Agrega al detalle un abono ya guardado, sin tocar lo ahorrado (se usa al cargar los datos). */
    public void cargarAbono(Operacion abono) { abonos.add(abono); }

    /** Porcentaje alcanzado, limitado a 100. */
    public double progreso() {
        return Math.min(100, ahorrado / objetivo * 100);
    }
}
