package finanzas.datos;

import finanzas.modelo.*;

import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Estado en memoria de la aplicación: movimientos, categorías, metas, tarjetas y estimados.
 * No conoce la interfaz gráfica ni cómo se guardan los datos.
 */
public class DatosFinanzas {
    private static final List<String> GASTOS_BASE =
            Arrays.asList("Comida", "Transporte", "Vivienda", "Servicios", "Salud", "Educación", "Ocio", "Otros");
    private static final List<String> INGRESOS_BASE = Arrays.asList("Sueldo", "Ventas", "Otros");
    private static final Comparator<Categoria> ORDEN_CATEGORIAS =
            Comparator.comparing(Categoria::tipo).thenComparing(c -> c.nombre().toLowerCase());

    private final List<Movimiento> movimientos = new ArrayList<>();
    private final List<Meta> metas = new ArrayList<>();
    private final List<Categoria> categorias = new ArrayList<>();
    private final List<Tarjeta> tarjetas = new ArrayList<>();
    private final Map<YearMonth, Estimado> estimados = new TreeMap<>();
    /** Facturas de gastos y compras con tarjeta, según el id del gasto o de la compra. */
    private final Map<String, Factura> facturas = new LinkedHashMap<>();
    /** Ids de movimientos, metas y tarjetas eliminados, para que al combinar con otro equipo no vuelvan a aparecer. */
    private final Set<String> eliminados = new LinkedHashSet<>();

    // ----- Movimientos -----
    public List<Movimiento> getMovimientos() { return Collections.unmodifiableList(movimientos); }
    public void agregarMovimiento(Movimiento m) { movimientos.add(m); }
    public boolean eliminarMovimiento(Movimiento m) {
        facturas.remove(m.id());
        return registrarEliminado(movimientos.remove(m), m.id());
    }

    /** Suma de todos los movimientos de un tipo. */
    public double total(Tipo tipo) {
        return movimientos.stream().filter(m -> m.tipo() == tipo).mapToDouble(Movimiento::monto).sum();
    }

    // ----- Metas -----
    public List<Meta> getMetas() { return Collections.unmodifiableList(metas); }
    public void agregarMeta(Meta m) { metas.add(m); }
    public boolean eliminarMeta(Meta m) { return registrarEliminado(metas.remove(m), m.getId()); }

    // ----- Tarjetas -----
    public List<Tarjeta> getTarjetas() { return Collections.unmodifiableList(tarjetas); }
    public void agregarTarjeta(Tarjeta t) { tarjetas.add(t); }
    public boolean eliminarTarjeta(Tarjeta t) {
        for (CompraTarjeta c : t.getCompras()) facturas.remove(c.id());
        return registrarEliminado(tarjetas.remove(t), t.getId());
    }

    // ----- Estimados -----
    public Optional<Estimado> getEstimado(YearMonth mes) { return Optional.ofNullable(estimados.get(mes)); }
    public Map<YearMonth, Estimado> getEstimados() { return Collections.unmodifiableMap(estimados); }
    public void setEstimado(YearMonth mes, Estimado e) { estimados.put(mes, e); }
    public void quitarEstimado(YearMonth mes) { estimados.remove(mes); }

    // ----- Facturas -----
    /** La factura del gasto o compra con ese id, o null si no tiene. */
    public Factura getFactura(String id) { return facturas.get(id); }
    public Map<String, Factura> getFacturas() { return Collections.unmodifiableMap(facturas); }

    /** Asigna la factura a un gasto o compra; una factura vacía (o null) la quita. */
    public void setFactura(String id, Factura f) {
        if (f == null || f.estaVacia()) facturas.remove(id);
        else facturas.put(id, f);
    }

    // ----- Eliminados -----
    public Set<String> getEliminados() { return Collections.unmodifiableSet(eliminados); }
    public void agregarEliminado(String id) { eliminados.add(id); }

    private boolean registrarEliminado(boolean quitado, String id) {
        if (quitado) eliminados.add(id);
        return quitado;
    }

    // ----- Categorías -----
    /** Todas las categorías, ordenadas por tipo y nombre. */
    public List<Categoria> getCategorias() { return Collections.unmodifiableList(categorias); }

    public List<String> categoriasDe(Tipo tipo) {
        return categorias.stream().filter(c -> c.tipo() == tipo).map(Categoria::nombre).collect(Collectors.toList());
    }

    public boolean existeCategoria(Tipo tipo, String nombre) {
        return categorias.stream().anyMatch(c -> c.tipo() == tipo && c.nombre().equalsIgnoreCase(nombre));
    }

    /** @return false si ya existía (sin distinguir mayúsculas) y no se agregó. */
    public boolean agregarCategoria(Categoria c) {
        if (existeCategoria(c.tipo(), c.nombre())) return false;
        categorias.add(c);
        categorias.sort(ORDEN_CATEGORIAS);
        return true;
    }

    public boolean eliminarCategoria(Categoria c) { return categorias.remove(c); }

    /** Cuántos movimientos usan esta categoría. */
    public long usosDeCategoria(Categoria c) {
        return movimientos.stream()
                .filter(m -> m.tipo() == c.tipo() && m.categoria().equalsIgnoreCase(c.nombre())).count();
    }

    /** Categorías iniciales para el primer arranque. */
    public void cargarCategoriasPorDefecto() {
        GASTOS_BASE.forEach(n -> agregarCategoria(new Categoria(Tipo.GASTO, n)));
        INGRESOS_BASE.forEach(n -> agregarCategoria(new Categoria(Tipo.INGRESO, n)));
    }

    /** Crea las categorías que ya aparecen en los movimientos y no existen todavía. */
    public void registrarCategoriasUsadas() {
        for (Movimiento m : movimientos) agregarCategoria(new Categoria(m.tipo(), m.categoria()));
    }

    // ----- Todo junto -----
    /** Deja estos datos iguales a 'otros' (se usa al importar con «Reemplazar todo» y al deshacer una importación). */
    public void reemplazarCon(DatosFinanzas otros) {
        movimientos.clear(); movimientos.addAll(otros.movimientos);
        metas.clear(); metas.addAll(otros.metas);
        categorias.clear(); categorias.addAll(otros.categorias);
        tarjetas.clear(); tarjetas.addAll(otros.tarjetas);
        estimados.clear(); estimados.putAll(otros.estimados);
        facturas.clear(); facturas.putAll(otros.facturas);
        eliminados.clear(); eliminados.addAll(otros.eliminados);
    }

    /**
     * Borra todos los datos y deja solo las categorías por defecto, como en una instalación nueva.
     * También olvida lo eliminado antes, para que al importar después una copia (por ejemplo, del celular)
     * sus datos entren completos.
     */
    public void borrarTodo() {
        DatosFinanzas vacio = new DatosFinanzas();
        vacio.cargarCategoriasPorDefecto();
        reemplazarCon(vacio);
    }
}
