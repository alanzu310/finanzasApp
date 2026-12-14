package finanzas.modelo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Factura de un gasto o de una compra con tarjeta: número, comercio y el detalle de lo que se compró.
 * Si tiene detalle, el monto del gasto es la suma de sus productos ({@link #total()}).
 */
public class Factura {
    private final String numero;
    private final String comercio;
    private final List<ItemFactura> items = new ArrayList<>();

    public Factura(String numero, String comercio) {
        this.numero = numero == null ? "" : numero.trim();
        this.comercio = comercio == null ? "" : comercio.trim();
    }

    public String getNumero() { return numero; }
    public String getComercio() { return comercio; }
    public List<ItemFactura> getItems() { return Collections.unmodifiableList(items); }

    public void agregarItem(ItemFactura item) { items.add(item); }

    public void quitarItem(int indice) { items.remove(indice); }

    /** Suma del detalle, redondeada a centavos. */
    public double total() {
        double suma = 0;
        for (ItemFactura i : items) suma += i.getMonto();
        return Math.round(suma * 100) / 100.0;
    }

    /** Copia independiente (para editarla sin cambiar la original hasta confirmar). */
    public Factura copia() {
        Factura c = new Factura(numero, comercio);
        c.items.addAll(items);
        return c;
    }

    public boolean tieneDetalle() { return !items.isEmpty(); }

    /** true si no tiene ningún dato (en ese caso no se guarda). */
    public boolean estaVacia() { return numero.isEmpty() && comercio.isEmpty() && items.isEmpty(); }

    /** Texto corto para listas y tablas, por ejemplo «N.º 001-123 · Supermaxi · 3 productos». */
    public String resumen() {
        List<String> partes = new ArrayList<>();
        if (!numero.isEmpty()) partes.add("N.º " + numero);
        if (!comercio.isEmpty()) partes.add(comercio);
        if (!items.isEmpty()) partes.add(items.size() + (items.size() == 1 ? " producto" : " productos"));
        StringBuilder sb = new StringBuilder();
        for (String p : partes) sb.append(sb.length() == 0 ? "" : " · ").append(p);
        return sb.toString();
    }
}
