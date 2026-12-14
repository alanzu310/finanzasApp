package finanzas.servicio;

import finanzas.modelo.Factura;
import finanzas.modelo.ItemFactura;
import finanzas.util.Formato;

/** Texto con el detalle de una factura, para mostrarlo en pantalla. */
public final class InformeFactura {
    private InformeFactura() {}

    /** @param montoGasto monto registrado en el gasto o compra al que pertenece la factura */
    public static String generar(Factura f, double montoGasto) {
        StringBuilder sb = new StringBuilder();
        sb.append("Factura N.º: ").append(f.getNumero().isEmpty() ? "(sin número)" : f.getNumero()).append('\n');
        sb.append("Comercio:    ").append(f.getComercio().isEmpty() ? "(sin indicar)" : f.getComercio()).append("\n\n");
        if (!f.tieneDetalle()) {
            sb.append("Sin detalle de productos.\nMonto del gasto: ").append(Formato.dinero(montoGasto));
            return sb.toString();
        }
        sb.append(String.format("%-28s %12s%n", "Producto", "Monto"));
        sb.append(repetir('-', 41)).append('\n');
        for (ItemFactura i : f.getItems())
            sb.append(String.format("%-28s %12s%n", recortar(i.getDescripcion(), 28), Formato.dinero(i.getMonto())));
        sb.append(repetir('-', 41)).append('\n');
        sb.append(String.format("%-28s %12s", "TOTAL", Formato.dinero(f.total())));
        return sb.toString();
    }

    private static String recortar(String texto, int maximo) {
        return texto.length() <= maximo ? texto : texto.substring(0, maximo - 1) + "…";
    }

    private static String repetir(char c, int veces) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < veces; i++) sb.append(c);
        return sb.toString();
    }
}
