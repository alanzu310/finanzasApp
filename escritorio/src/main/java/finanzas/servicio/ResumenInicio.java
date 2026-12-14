package finanzas.servicio;

import finanzas.datos.DatosFinanzas;
import finanzas.modelo.Estimado;
import finanzas.modelo.Movimiento;
import finanzas.modelo.Tipo;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lo que muestra el panel de inicio para un mes: totales, cuánto se gastó del estimado,
 * gastos por categoría (de mayor a menor) y los últimos movimientos (del más reciente al más antiguo).
 */
public final class ResumenInicio {
    private final YearMonth mes;
    private final double ingresos;
    private final double gastos;
    private final Double gastoEstimado;
    private final Map<String, Double> gastosPorCategoria;
    private final List<Movimiento> ultimos;

    private ResumenInicio(YearMonth mes, double ingresos, double gastos, Double gastoEstimado,
                          Map<String, Double> gastosPorCategoria, List<Movimiento> ultimos) {
        this.mes = mes;
        this.ingresos = ingresos;
        this.gastos = gastos;
        this.gastoEstimado = gastoEstimado;
        this.gastosPorCategoria = gastosPorCategoria;
        this.ultimos = ultimos;
    }

    /** Calcula el resumen de {@code mes} mostrando como máximo {@code maxUltimos} movimientos recientes. */
    public static ResumenInicio de(DatosFinanzas datos, YearMonth mes, int maxUltimos) {
        double ingresos = 0, gastos = 0;
        Map<String, Double> porCategoria = new LinkedHashMap<>();
        List<Movimiento> delMes = new ArrayList<>();
        for (Movimiento m : datos.getMovimientos()) {
            if (!YearMonth.from(m.fecha()).equals(mes)) continue;
            delMes.add(m);
            if (m.tipo() == Tipo.INGRESO) {
                ingresos += m.monto();
            } else {
                gastos += m.monto();
                porCategoria.merge(m.categoria(), m.monto(), Double::sum);
            }
        }
        List<Map.Entry<String, Double>> orden = new ArrayList<>(porCategoria.entrySet());
        orden.sort(Map.Entry.<String, Double>comparingByValue().reversed());
        Map<String, Double> ordenado = new LinkedHashMap<>();
        for (Map.Entry<String, Double> e : orden) ordenado.put(e.getKey(), e.getValue());

        // Más reciente primero; a igual fecha, el último registrado primero
        List<Movimiento> recientes = new ArrayList<>(delMes);
        Collections.reverse(recientes);
        recientes.sort(Comparator.comparing(Movimiento::fecha).reversed());
        if (recientes.size() > maxUltimos) recientes = new ArrayList<>(recientes.subList(0, maxUltimos));

        Double estimado = datos.getEstimado(mes).map(Estimado::gastos).orElse(null);
        return new ResumenInicio(mes, ingresos, gastos, estimado,
                Collections.unmodifiableMap(ordenado), Collections.unmodifiableList(recientes));
    }

    public YearMonth getMes() { return mes; }
    public double ingresos() { return ingresos; }
    public double gastos() { return gastos; }
    public double balance() { return ingresos - gastos; }

    /** true si el mes tiene un gasto estimado mayor que cero. */
    public boolean tieneEstimado() { return gastoEstimado != null && gastoEstimado > 0; }
    public double gastoEstimado() { return gastoEstimado == null ? 0 : gastoEstimado; }

    /** Porcentaje del gasto estimado ya gastado (0 si no hay estimado); puede pasar de 100. */
    public int porcentajeDelEstimado() {
        return tieneEstimado() ? (int) Math.round(gastos / gastoEstimado * 100) : 0;
    }

    public Map<String, Double> gastosPorCategoria() { return gastosPorCategoria; }

    /** El mayor gasto de una categoría, para dibujar las barras en proporción (1 si no hay gastos). */
    public double mayorCategoria() {
        double max = 0;
        for (double v : gastosPorCategoria.values()) max = Math.max(max, v);
        return max > 0 ? max : 1;
    }

    public List<Movimiento> ultimos() { return ultimos; }
}
