package finanzas.servicio;

import finanzas.datos.DatosFinanzas;
import finanzas.modelo.*;

import java.time.YearMonth;
import java.util.*;

/**
 * Combina los datos importados de otro equipo (por ejemplo, del celular) con los datos actuales sin borrar nada:
 * <ul>
 *   <li>Cada movimiento, meta, tarjeta, compra, pago y abono tiene un id único; lo que ya existe no se duplica.</li>
 *   <li>Un movimiento sin id en común pero idéntico (fecha, tipo, categoría, descripción y monto) a uno actual que
 *       no tenga pareja se considera el mismo (pasa con datos anotados a mano en los dos equipos).</li>
 *   <li>Una meta o tarjeta con el mismo nombre se considera la misma, aunque se haya creado en cada equipo.</li>
 *   <li>Las compras, pagos y abonos nuevos actualizan el saldo de la tarjeta o lo ahorrado en la meta.</li>
 *   <li>Lo que se eliminó en cualquiera de los dos equipos queda eliminado.</li>
 *   <li>Las facturas de los gastos y compras se pasan si aquí no tienen una.</li>
 *   <li>Si un mes tiene estimado en los dos equipos, se conserva el actual.</li>
 * </ul>
 */
public final class CombinadorDatos {
    private CombinadorDatos() {}

    /** Cuánto cambió al combinar, para informarlo. */
    public static final class Resultado {
        public int movimientos, compras, pagos, abonos, tarjetas, metas, facturas, eliminados;

        public boolean huboCambios() {
            return movimientos + compras + pagos + abonos + tarjetas + metas + facturas + eliminados > 0;
        }

        public String descripcion() {
            if (!huboCambios()) return "No había nada nuevo: tus datos ya estaban al día.";
            StringBuilder sb = new StringBuilder("Se agregaron:\n");
            linea(sb, movimientos, "movimiento(s)");
            linea(sb, tarjetas, "tarjeta(s)");
            linea(sb, compras, "compra(s) de tarjeta");
            linea(sb, pagos, "pago(s) de tarjeta");
            linea(sb, metas, "meta(s) de ahorro");
            linea(sb, abonos, "abono(s) a metas");
            linea(sb, facturas, "factura(s) con su detalle");
            if (eliminados > 0) sb.append("\nSe quitaron ").append(eliminados)
                    .append(" elemento(s) que se habían eliminado en el otro equipo.");
            return sb.toString().trim();
        }

        private static void linea(StringBuilder sb, int cantidad, String texto) {
            if (cantidad > 0) sb.append("  • ").append(cantidad).append(' ').append(texto).append('\n');
        }
    }

    /** Agrega a 'actuales' lo que solo está en 'importados'. 'importados' no debe usarse después. */
    public static Resultado combinar(DatosFinanzas actuales, DatosFinanzas importados) {
        Resultado r = new Resultado();
        Set<String> eliminadosAqui = new HashSet<>(actuales.getEliminados());
        Set<String> eliminadosAlla = importados.getEliminados();

        // 1. Lo eliminado en el otro equipo se elimina aquí
        for (Movimiento m : new ArrayList<>(actuales.getMovimientos()))
            if (eliminadosAlla.contains(m.id()) && actuales.eliminarMovimiento(m)) r.eliminados++;
        for (Meta m : new ArrayList<>(actuales.getMetas()))
            if (eliminadosAlla.contains(m.getId()) && actuales.eliminarMeta(m)) r.eliminados++;
        for (Tarjeta t : new ArrayList<>(actuales.getTarjetas()))
            if (eliminadosAlla.contains(t.getId()) && actuales.eliminarTarjeta(t)) r.eliminados++;
        for (String id : eliminadosAlla) actuales.agregarEliminado(id);

        // 2. Categorías (antes que los movimientos, para que existan)
        for (Categoria c : importados.getCategorias()) actuales.agregarCategoria(c);

        // 3. Movimientos
        Set<String> idsActuales = new HashSet<>();
        for (Movimiento m : actuales.getMovimientos()) idsActuales.add(m.id());
        Set<String> idsImportados = new HashSet<>();
        for (Movimiento m : importados.getMovimientos()) idsImportados.add(m.id());
        // movimientos actuales que no tienen pareja por id: pueden emparejarse por contenido (uno a uno)
        List<Movimiento> sinPareja = new ArrayList<>();
        // id importado → id del movimiento actual con el mismo contenido (para pasarle su factura)
        Map<String, String> equivalentes = new HashMap<>();
        for (Movimiento m : actuales.getMovimientos()) if (!idsImportados.contains(m.id())) sinPareja.add(m);
        for (Movimiento m : importados.getMovimientos()) {
            if (idsActuales.contains(m.id()) || eliminadosAqui.contains(m.id())) continue;
            Movimiento igual = buscarIgual(sinPareja, m);
            if (igual != null) { sinPareja.remove(igual); equivalentes.put(m.id(), igual.id()); continue; }
            actuales.agregarMovimiento(m);
            r.movimientos++;
        }
        actuales.registrarCategoriasUsadas();

        // 4. Metas y sus abonos
        for (Meta otra : importados.getMetas()) {
            if (eliminadosAqui.contains(otra.getId())) continue;
            Meta mia = buscarMeta(actuales, otra);
            if (mia == null) {
                actuales.agregarMeta(otra);
                r.metas++;
                continue;
            }
            Set<String> ids = new HashSet<>();
            for (Operacion a : mia.getAbonos()) ids.add(a.id());
            for (Operacion a : otra.getAbonos())
                if (ids.add(a.id())) { mia.aplicarAbono(a); r.abonos++; }
        }

        // 5. Tarjetas, sus compras y sus pagos
        for (Tarjeta otra : importados.getTarjetas()) {
            if (eliminadosAqui.contains(otra.getId())) continue;
            Tarjeta mia = buscarTarjeta(actuales, otra);
            if (mia == null) {
                actuales.agregarTarjeta(otra);
                r.tarjetas++;
                continue;
            }
            Set<String> ids = new HashSet<>();
            for (CompraTarjeta c : mia.getCompras()) ids.add(c.id());
            for (Operacion p : mia.getPagos()) ids.add(p.id());
            for (CompraTarjeta c : otra.getCompras())
                if (ids.add(c.id())) { mia.aplicarCompra(c); r.compras++; }
            for (Operacion p : otra.getPagos())
                if (ids.add(p.id())) { mia.aplicarPago(p); r.pagos++; }
        }

        // 6. Facturas: solo para gastos y compras que existen aquí y aún no tienen una
        Set<String> existentes = new HashSet<>();
        for (Movimiento m : actuales.getMovimientos()) existentes.add(m.id());
        for (Tarjeta t : actuales.getTarjetas()) for (CompraTarjeta c : t.getCompras()) existentes.add(c.id());
        for (Map.Entry<String, Factura> e : importados.getFacturas().entrySet()) {
            String id = equivalentes.containsKey(e.getKey()) ? equivalentes.get(e.getKey()) : e.getKey();
            if (existentes.contains(id) && actuales.getFactura(id) == null) {
                actuales.setFactura(id, e.getValue());
                r.facturas++;
            }
        }

        // 7. Estimados: solo los meses que aquí no tienen
        for (Map.Entry<YearMonth, Estimado> e : importados.getEstimados().entrySet())
            if (!actuales.getEstimado(e.getKey()).isPresent()) actuales.setEstimado(e.getKey(), e.getValue());

        return r;
    }

    private static Movimiento buscarIgual(List<Movimiento> lista, Movimiento m) {
        for (Movimiento x : lista) if (x.mismoContenido(m)) return x;
        return null;
    }

    private static Meta buscarMeta(DatosFinanzas datos, Meta otra) {
        for (Meta m : datos.getMetas()) if (m.getId().equals(otra.getId())) return m;
        for (Meta m : datos.getMetas()) if (m.getNombre().equalsIgnoreCase(otra.getNombre())) return m;
        return null;
    }

    private static Tarjeta buscarTarjeta(DatosFinanzas datos, Tarjeta otra) {
        for (Tarjeta t : datos.getTarjetas()) if (t.getId().equals(otra.getId())) return t;
        for (Tarjeta t : datos.getTarjetas()) if (t.getNombre().equalsIgnoreCase(otra.getNombre())) return t;
        return null;
    }
}
