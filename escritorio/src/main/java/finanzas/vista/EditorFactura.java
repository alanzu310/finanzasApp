package finanzas.vista;

import finanzas.modelo.Factura;
import finanzas.modelo.ItemFactura;
import finanzas.servicio.InformeFactura;
import finanzas.util.Formato;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/** Ventanas para escribir la factura de un gasto (número, comercio y detalle de productos) y para verla. */
public final class EditorFactura {
    private EditorFactura() {}

    /**
     * Abre el editor con una copia de 'inicial' (o vacío si es null).
     *
     * @return la factura escrita (puede estar vacía si se borró todo), o null si se canceló
     */
    public static Factura editar(Component padre, Factura inicial) {
        Factura f = inicial == null ? new Factura("", "") : inicial.copia();
        JTextField numero = new JTextField(f.getNumero(), 14), comercio = new JTextField(f.getComercio(), 14);
        JTextField producto = new JTextField(16), monto = new JTextField(7);
        DefaultTableModel modelo = Tablas.soloLectura("Producto", "Monto");
        JTable tabla = new JTable(modelo);
        JLabel total = new JLabel();
        Runnable mostrar = () -> {
            modelo.setRowCount(0);
            for (ItemFactura i : f.getItems()) modelo.addRow(new Object[]{i.getDescripcion(), Formato.dinero(i.getMonto())});
            total.setText("Total de la factura: " + Formato.dinero(f.total()));
        };
        mostrar.run();

        JButton anadir = new JButton("Añadir"), quitar = new JButton("Quitar seleccionado");
        anadir.addActionListener(e -> {
            try {
                f.agregarItem(new ItemFactura(Formato.limpiar(producto.getText()), Formato.parsear(monto.getText())));
            } catch (Exception ex) {
                Dialogos.aviso(padre, "Escribe el producto y un monto mayor que 0.");
                return;
            }
            producto.setText("");
            monto.setText("");
            mostrar.run();
            producto.requestFocusInWindow();
        });
        monto.addActionListener(e -> anadir.doClick());   // Enter en el monto también añade
        quitar.addActionListener(e -> {
            int fila = tabla.getSelectedRow();
            if (fila >= 0) { f.quitarItem(fila); mostrar.run(); }
        });

        JPanel cabecera = new JPanel(new FlowLayout(FlowLayout.LEFT));
        cabecera.add(new JLabel("N.º de factura:")); cabecera.add(numero);
        cabecera.add(new JLabel("Comercio:")); cabecera.add(comercio);
        JPanel nuevo = new JPanel(new FlowLayout(FlowLayout.LEFT));
        nuevo.add(new JLabel("Producto:")); nuevo.add(producto);
        nuevo.add(new JLabel("Monto:")); nuevo.add(monto);
        nuevo.add(anadir);
        JPanel arriba = new JPanel(new GridLayout(2, 1));
        arriba.add(cabecera);
        arriba.add(nuevo);
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setPreferredSize(new Dimension(520, 200));
        JPanel abajo = new JPanel(new BorderLayout());
        abajo.add(quitar, BorderLayout.WEST);
        abajo.add(total, BorderLayout.EAST);
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.add(arriba, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(abajo, BorderLayout.SOUTH);

        int r = JOptionPane.showConfirmDialog(padre, panel, "Factura y detalle del gasto",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (r != JOptionPane.OK_OPTION) return null;
        if (!producto.getText().isBlank() || !monto.getText().isBlank()) {   // escrito pero sin pulsar «Añadir»
            try {
                f.agregarItem(new ItemFactura(Formato.limpiar(producto.getText()), Formato.parsear(monto.getText())));
            } catch (Exception ex) {
                Dialogos.aviso(padre, "No se añadió «" + producto.getText().trim() + "»: falta el producto o el monto.");
            }
        }
        Factura resultado = new Factura(Formato.limpiar(numero.getText()), Formato.limpiar(comercio.getText()));
        for (ItemFactura i : f.getItems()) resultado.agregarItem(i);
        return resultado;
    }

    /** Muestra la factura de un gasto, o un aviso si no tiene. */
    public static void ver(Component padre, Factura f, double montoGasto) {
        if (f == null) {
            Dialogos.info(padre, "Factura", "Este gasto no tiene factura registrada.");
            return;
        }
        Dialogos.texto(padre, "Factura", InformeFactura.generar(f, montoGasto),
                new Font(Font.MONOSPACED, Font.PLAIN, 13), new Dimension(460, 300));
    }

    /**
     * Botón «Factura y detalle…» para un formulario: abre el editor y, si la factura tiene detalle,
     * pone su total en el campo del monto y lo bloquea (el monto pasa a ser la suma de los productos).
     */
    public static final class Boton extends Estilo.BotonPlano {
        private Factura factura;

        public Boton(JTextField monto) {
            super("Factura y detalle…", null, Estilo.BLANCO, Estilo.AZUL, 20);
            setFondoHover(new Color(0xEEF2F8));
            setFont(Estilo.fuente(Font.BOLD, 14f));
            setHorizontalAlignment(CENTER);
            setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 16));
            setPreferredSize(new Dimension(170, 40));
            setBorderPainted(true);
            setToolTipText("Número de factura, comercio y detalle de lo que compraste");
            addActionListener(e -> {
                Factura nueva = editar(this, factura);
                if (nueva == null) return;   // cancelado
                factura = nueva.estaVacia() ? null : nueva;
                if (factura != null && factura.tieneDetalle()) {
                    monto.setText(Formato.dinero(factura.total()));
                    monto.setEditable(false);
                } else {
                    monto.setEditable(true);
                }
                setText(factura == null ? "Factura y detalle…" : "Factura ✓");   // texto corto: no ensancha el formulario
                setToolTipText(factura == null ? "Número de factura, comercio y detalle de lo que compraste"
                        : factura.resumen() + "  (clic para modificarla)");
            });
        }

        @Override protected void paintBorder(Graphics g) {
            new Componentes.BordeRedondeado(Componentes.BORDE_CAMPO, 20).paintBorder(this, g, 0, 0, getWidth(), getHeight());
        }

        /** La factura escrita, o null si no hay. */
        public Factura getFactura() { return factura; }

        public void limpiar(JTextField monto) {
            factura = null;
            monto.setEditable(true);
            setText("Factura y detalle…");
            setToolTipText("Número de factura, comercio y detalle de lo que compraste");
        }
    }
}
