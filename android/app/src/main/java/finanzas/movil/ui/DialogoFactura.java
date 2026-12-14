package finanzas.movil.ui;

import android.content.Context;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.util.function.Consumer;

import finanzas.modelo.Factura;
import finanzas.modelo.ItemFactura;
import finanzas.servicio.InformeFactura;
import finanzas.util.Formato;

/** Diálogos para escribir la factura de un gasto (número, comercio y detalle de productos) y para verla. */
public final class DialogoFactura {
    private static final String TEXTO_BOTON = "Factura y detalle (opcional)";

    private DialogoFactura() {}

    /** Abre el editor con una copia de 'inicial' (o vacío si es null); al aceptar entrega la factura escrita. */
    public static void editar(final Context contexto, Factura inicial, final Consumer<Factura> alAceptar) {
        final Factura f = inicial == null ? new Factura("", "") : inicial.copia();
        Formulario form = new Formulario(contexto);
        final EditText numero = form.texto("N.º de factura (opcional)", false);
        numero.setText(f.getNumero());
        final EditText comercio = form.texto("Comercio (opcional)", false);
        comercio.setText(f.getComercio());
        final TextView detalle = form.nota("");
        final EditText producto = form.texto("Producto", false);
        final EditText monto = form.texto("Monto del producto", true);
        final Runnable mostrar = () -> detalle.setText(textoDetalle(f));
        mostrar.run();
        form.boton("Añadir producto", v -> {
            String error = anadir(f, producto, monto);
            if (error != null) Toast.makeText(contexto, error, Toast.LENGTH_LONG).show();
            mostrar.run();
        });
        form.boton("Quitar el último producto", v -> {
            if (f.tieneDetalle()) f.quitarItem(f.getItems().size() - 1);
            mostrar.run();
        });

        Dialogos.formulario(contexto, "Factura y detalle", form, "Aceptar", () -> {
            // un producto escrito pero sin pulsar «Añadir» también se agrega
            if (!producto.getText().toString().trim().isEmpty() || !monto.getText().toString().trim().isEmpty()) {
                String error = anadir(f, producto, monto);
                if (error != null) return error;
            }
            Factura resultado = new Factura(Formato.limpiar(numero.getText().toString()),
                    Formato.limpiar(comercio.getText().toString()));
            for (ItemFactura i : f.getItems()) resultado.agregarItem(i);
            alAceptar.accept(resultado);
            return null;
        });
    }

    /** Muestra la factura de un gasto, o un aviso si no tiene. */
    public static void ver(Context contexto, Factura f, double montoGasto) {
        if (f == null) {
            Toast.makeText(contexto, "Este movimiento no tiene factura registrada.", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(contexto)
                .setTitle("Factura")
                .setView(Dialogos.vistaTexto(contexto, InformeFactura.generar(f, montoGasto), true))
                .setPositiveButton("Cerrar", null)
                .show();
    }

    private static String anadir(Factura f, EditText producto, EditText monto) {
        try {
            f.agregarItem(new ItemFactura(Formato.limpiar(producto.getText().toString()),
                    Formato.parsear(monto.getText().toString())));
        } catch (Exception e) {
            return "Escribe el producto y un monto mayor que 0.";
        }
        producto.setText("");
        monto.setText("");
        producto.requestFocus();
        return null;
    }

    private static String textoDetalle(Factura f) {
        if (!f.tieneDetalle()) return "Detalle: aún no has añadido productos.";
        StringBuilder sb = new StringBuilder("Detalle:\n");
        for (ItemFactura i : f.getItems())
            sb.append(String.format("  %-20s %10s%n", i.getDescripcion(), Formato.dinero(i.getMonto())));
        sb.append(String.format("  %-20s %10s", "TOTAL", Formato.dinero(f.total())));
        return sb.toString();
    }

    /**
     * Botón «Factura y detalle» dentro de un formulario: abre el editor y, si la factura tiene detalle,
     * pone su total en el campo del monto y lo bloquea (el monto pasa a ser la suma de los productos).
     */
    public static final class Campo {
        private final Button boton;
        private final EditText monto;
        private Factura factura;

        public Campo(final Context contexto, Formulario formulario, EditText monto) {
            this.monto = monto;
            boton = formulario.boton(TEXTO_BOTON, null);
            boton.setOnClickListener(v -> editar(contexto, factura, nueva -> {
                factura = nueva.estaVacia() ? null : nueva;
                boolean conDetalle = factura != null && factura.tieneDetalle();
                if (conDetalle) monto.setText(Formato.dinero(factura.total()));
                monto.setEnabled(!conDetalle);
                boton.setText(factura == null ? TEXTO_BOTON : "Factura ✓ " + factura.resumen());
            }));
        }

        /** La factura escrita, o null si no hay. */
        public Factura getFactura() { return factura; }

        /** Muestra u oculta el botón; al ocultarlo se descarta la factura. */
        public void setVisible(boolean visible) {
            boton.setVisibility(visible ? View.VISIBLE : View.GONE);
            if (!visible) {
                factura = null;
                monto.setEnabled(true);
                boton.setText(TEXTO_BOTON);
            }
        }
    }
}
