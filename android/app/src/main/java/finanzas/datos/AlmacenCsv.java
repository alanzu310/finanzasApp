package finanzas.datos;

import finanzas.modelo.*;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Guarda y lee los datos en archivos CSV (separador ';') dentro de una carpeta.
 * Por defecto usa  ~/.finanzas/
 * La última columna de movimientos, metas, tarjetas, compras, pagos y abonos es un id único; los archivos de
 * versiones anteriores no la tienen y se les asigna un id nuevo al cargarlos.
 */
public class AlmacenCsv {
    /** Archivos que forman los datos (también son las entradas de una copia exportada). */
    public static final List<String> ARCHIVOS = Arrays.asList("movimientos.csv", "metas.csv",
            "abonos_metas.csv", "categorias.csv", "estimados.csv", "tarjetas.csv", "compras_tarjetas.csv",
            "pagos_tarjetas.csv", "facturas.csv", "items_facturas.csv", "eliminados.csv");

    private static final String SEP = ";";

    private final Path dir;

    public AlmacenCsv() {
        this(Paths.get(System.getProperty("user.home"), ".finanzas"));
    }

    public AlmacenCsv(Path dir) { this.dir = dir; }

    public Path getDirectorio() { return dir; }

    /**
     * Carga los archivos en 'datos'. Las líneas dañadas se ignoran y se deja una copia .bak del archivo.
     *
     * @return cantidad de líneas dañadas ignoradas
     */
    public int cargar(DatosFinanzas datos) throws IOException {
        int malas = 0;
        Map<String, Factura> facturasLeidas = new LinkedHashMap<>();
        malas += Math.max(0, leer("movimientos.csv", c -> datos.agregarMovimiento(new Movimiento(
                LocalDate.parse(c[0]), Tipo.valueOf(c[1]), c[2], c[3], Double.parseDouble(c[4]), id(c, 5)))));
        malas += Math.max(0, leer("metas.csv", c -> datos.agregarMeta(
                new Meta(id(c, 3), c[0], Double.parseDouble(c[1]), Double.parseDouble(c[2])))));
        malas += Math.max(0, leer("abonos_metas.csv", c -> buscarMeta(datos, c[0]).cargarAbono(
                new Operacion(id(c, 3), LocalDate.parse(c[1]), Double.parseDouble(c[2])))));
        malas += Math.max(0, leer("estimados.csv", c -> datos.setEstimado(YearMonth.parse(c[0]),
                new Estimado(Double.parseDouble(c[1]), Double.parseDouble(c[2])))));
        malas += Math.max(0, leer("tarjetas.csv", c -> datos.agregarTarjeta(new Tarjeta(id(c, 6), c[0],
                Double.parseDouble(c[1]), Double.parseDouble(c[2]), Double.parseDouble(c[3]),
                Double.parseDouble(c[4]), Integer.parseInt(c[5])))));
        malas += Math.max(0, leer("compras_tarjetas.csv", c -> buscarTarjeta(datos, c[0]).cargarCompra(
                new CompraTarjeta(id(c, 4), LocalDate.parse(c[1]), c[2], Double.parseDouble(c[3])))));
        malas += Math.max(0, leer("pagos_tarjetas.csv", c -> buscarTarjeta(datos, c[0]).cargarPago(
                new Operacion(id(c, 3), LocalDate.parse(c[1]), Double.parseDouble(c[2])))));
        malas += Math.max(0, leer("facturas.csv", c -> facturasLeidas.put(c[0], new Factura(c[1], c[2]))));
        malas += Math.max(0, leer("items_facturas.csv", c -> facturasLeidas.get(c[0]).agregarItem(
                new ItemFactura(c[1], Double.parseDouble(c[2])))));
        for (Map.Entry<String, Factura> e : facturasLeidas.entrySet()) datos.setFactura(e.getKey(), e.getValue());
        malas += Math.max(0, leer("eliminados.csv", c -> datos.agregarEliminado(c[0])));

        int r = leer("categorias.csv", c -> datos.agregarCategoria(new Categoria(Tipo.valueOf(c[0]), c[1])));
        if (r < 0) {   // primer arranque con categorías
            datos.cargarCategoriasPorDefecto();
            datos.registrarCategoriasUsadas();
        } else {
            malas += r;
        }
        return malas;
    }

    public void guardar(DatosFinanzas d) throws IOException {
        Files.createDirectories(dir);
        escribir("movimientos.csv", d.getMovimientos().stream().map(m -> String.join(SEP,
                m.fecha().toString(), m.tipo().name(), campo(m.categoria()), campo(m.descripcion()),
                String.valueOf(m.monto()), m.id())).collect(Collectors.toList()));
        escribir("metas.csv", d.getMetas().stream().map(m -> String.join(SEP,
                campo(m.getNombre()), String.valueOf(m.getObjetivo()), String.valueOf(m.getAhorrado()),
                m.getId())).collect(Collectors.toList()));
        List<String> abonos = new ArrayList<>();
        for (Meta m : d.getMetas())
            for (Operacion a : m.getAbonos())
                abonos.add(String.join(SEP, m.getId(), a.fecha().toString(), String.valueOf(a.monto()), a.id()));
        escribir("abonos_metas.csv", abonos);
        escribir("categorias.csv", d.getCategorias().stream()
                .map(c -> c.tipo().name() + SEP + campo(c.nombre())).collect(Collectors.toList()));
        escribir("estimados.csv", d.getEstimados().entrySet().stream().map(e -> String.join(SEP,
                e.getKey().toString(), String.valueOf(e.getValue().ingresos()),
                String.valueOf(e.getValue().gastos()))).collect(Collectors.toList()));
        escribir("tarjetas.csv", d.getTarjetas().stream().map(t -> String.join(SEP,
                campo(t.getNombre()), String.valueOf(t.getCupo()), String.valueOf(t.getTasaAnual()),
                String.valueOf(t.getSaldo()), String.valueOf(t.getCapitalMinPct()),
                String.valueOf(t.getPlazo()), t.getId())).collect(Collectors.toList()));
        List<String> compras = new ArrayList<>(), pagos = new ArrayList<>();
        for (Tarjeta t : d.getTarjetas()) {
            for (CompraTarjeta c : t.getCompras())
                compras.add(String.join(SEP, t.getId(), c.fecha().toString(), campo(c.descripcion()),
                        String.valueOf(c.monto()), c.id()));
            for (Operacion p : t.getPagos())
                pagos.add(String.join(SEP, t.getId(), p.fecha().toString(), String.valueOf(p.monto()), p.id()));
        }
        escribir("compras_tarjetas.csv", compras);
        escribir("pagos_tarjetas.csv", pagos);
        // Solo las facturas de gastos y compras que siguen existiendo
        Set<String> conFactura = new HashSet<>();
        for (Movimiento m : d.getMovimientos()) conFactura.add(m.id());
        for (Tarjeta t : d.getTarjetas()) for (CompraTarjeta c : t.getCompras()) conFactura.add(c.id());
        List<String> facturas = new ArrayList<>(), items = new ArrayList<>();
        for (Map.Entry<String, Factura> e : d.getFacturas().entrySet()) {
            if (!conFactura.contains(e.getKey())) continue;
            Factura f = e.getValue();
            facturas.add(String.join(SEP, e.getKey(), campo(f.getNumero()), campo(f.getComercio())));
            for (ItemFactura i : f.getItems())
                items.add(String.join(SEP, e.getKey(), campo(i.getDescripcion()), String.valueOf(i.getMonto())));
        }
        escribir("facturas.csv", facturas);
        escribir("items_facturas.csv", items);
        escribir("eliminados.csv", new ArrayList<>(d.getEliminados()));
    }

    /** El id de la columna indicada; si la línea es de una versión anterior y no lo tiene, uno nuevo. */
    private static String id(String[] columnas, int indice) {
        return columnas.length > indice && !columnas[indice].trim().isEmpty()
                ? columnas[indice].trim() : UUID.randomUUID().toString();
    }

    /** La tarjeta con ese id (o, en archivos anteriores, con ese nombre); si no existe, la línea se considera dañada. */
    private static Tarjeta buscarTarjeta(DatosFinanzas datos, String idONombre) {
        for (Tarjeta t : datos.getTarjetas()) if (t.getId().equals(idONombre)) return t;
        for (Tarjeta t : datos.getTarjetas()) if (t.getNombre().equals(idONombre)) return t;
        throw new IllegalArgumentException("Tarjeta desconocida: " + idONombre);
    }

    private static Meta buscarMeta(DatosFinanzas datos, String id) {
        for (Meta m : datos.getMetas()) if (m.getId().equals(id)) return m;
        throw new IllegalArgumentException("Meta desconocida: " + id);
    }

    /** Evita que un texto con ';' rompa el formato del archivo. */
    private static String campo(String texto) {
        return texto.replace(SEP, " ");
    }

    private void escribir(String nombre, List<String> lineas) throws IOException {
        Files.write(dir.resolve(nombre), lineas);
    }

    /** @return -1 si el archivo no existe; si no, la cantidad de líneas dañadas. */
    private int leer(String nombre, Consumer<String[]> alLeer) throws IOException {
        Path p = dir.resolve(nombre);
        if (!Files.exists(p)) return -1;
        int malas = 0;
        for (String linea : Files.readAllLines(p)) {
            if (linea.trim().isEmpty()) continue;
            try {
                alLeer.accept(linea.split(SEP, -1));
            } catch (Exception e) {
                malas++;
            }
        }
        if (malas > 0) Files.copy(p, dir.resolve(nombre + ".bak"), StandardCopyOption.REPLACE_EXISTING);
        return malas;
    }
}
