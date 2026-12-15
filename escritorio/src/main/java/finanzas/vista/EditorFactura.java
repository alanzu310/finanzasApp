package finanzas.vista;

import finanzas.modelo.Factura;
import finanzas.modelo.ItemFactura;
import finanzas.util.Formato;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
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
        JTextField numero = Componentes.campo(14), comercio = Componentes.campo(14);
        numero.setText(f.getNumero());
        comercio.setText(f.getComercio());
        JTextField producto = Componentes.campo(18), monto = Componentes.campo(7);
        JPanel lista = Componentes.columna();
        JLabel total = Estilo.etiqueta("", Font.BOLD, 18f, Estilo.TEXTO);
        JLabel cuenta = Componentes.nota();

        Runnable[] mostrar = new Runnable[1];
        mostrar[0] = () -> {
            lista.removeAll();
            if (f.getItems().isEmpty()) {
                JLabel vacio = Estilo.etiqueta("Aún no hay productos. Escribe uno arriba y pulsa «Añadir».",
                        Font.PLAIN, 13f, Estilo.TEXTO_SUAVE);
                vacio.setBorder(new EmptyBorder(28, 16, 28, 16));
                vacio.setHorizontalAlignment(SwingConstants.CENTER);
                vacio.setMaximumSize(new Dimension(Integer.MAX_VALUE, vacio.getPreferredSize().height));
                lista.add(vacio);
            }
            for (int i = 0; i < f.getItems().size(); i++) {
                int indice = i;
                ItemFactura item = f.getItems().get(i);
                Estilo.BotonPlano quitar = Componentes.enlace("Quitar", true);
                quitar.setToolTipText("Quitar «" + item.getDescripcion() + "»");
                quitar.addActionListener(e -> { f.quitarItem(indice); mostrar[0].run(); });
                lista.add(filaProducto(i + 1, item, quitar));
            }
            int n = f.getItems().size();
            cuenta.setText(n == 0 ? "Sin productos" : n + (n == 1 ? " producto" : " productos"));
            total.setText(Formato.dinero(f.total()));
            lista.revalidate();
            lista.repaint();
        };
        mostrar[0].run();

        Estilo.BotonPlano anadir = Componentes.primario("Añadir", Estilo.iconoMas());
        anadir.addActionListener(e -> {
            try {
                f.agregarItem(new ItemFactura(Formato.limpiar(producto.getText()), Formato.parsear(monto.getText())));
            } catch (Exception ex) {
                Dialogos.aviso(producto, "Escribe el producto y un monto mayor que 0.");
                return;
            }
            producto.setText("");
            monto.setText("");
            mostrar[0].run();
            producto.requestFocusInWindow();
        });
        producto.addActionListener(e -> monto.requestFocusInWindow());   // Enter pasa al monto
        monto.addActionListener(e -> anadir.doClick());                   // Enter en el monto añade

        JPanel datos = Componentes.filaIgual(14,
                Componentes.conEtiqueta("N.º de factura", numero), Componentes.conEtiqueta("Comercio", comercio));

        JPanel nuevo = new JPanel(new GridBagLayout());
        nuevo.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints(0, 0, 1, 1, 1, 0, GridBagConstraints.SOUTHWEST,
                GridBagConstraints.HORIZONTAL, new Insets(0, 0, 0, 12), 0, 0);
        nuevo.add(Componentes.conEtiqueta("Producto", producto), c);
        c.gridx = 1; c.weightx = 0; c.ipadx = 40;
        nuevo.add(Componentes.conEtiqueta("Monto", monto), c);
        c.gridx = 2; c.ipadx = 0; c.fill = GridBagConstraints.NONE; c.insets = new Insets(0, 0, 0, 0);
        nuevo.add(anadir, c);

        JScrollPane desplazar = Componentes.desplazable(lista);
        desplazar.setPreferredSize(new Dimension(540, 190));
        enBlanco(desplazar);
        Estilo.Caja caja = new Estilo.Caja(new BorderLayout(), Estilo.BLANCO, Estilo.BORDE, 16, 6);
        caja.add(desplazar);

        JPanel pieLista = new JPanel(new BorderLayout());
        pieLista.setOpaque(false);
        pieLista.setBorder(new EmptyBorder(0, 6, 0, 6));
        pieLista.add(cuenta, BorderLayout.WEST);
        JPanel suma = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        suma.setOpaque(false);
        suma.add(Estilo.etiqueta("Total de la factura", Font.PLAIN, 14f, Estilo.TEXTO_SUAVE));
        suma.add(total);
        pieLista.add(suma, BorderLayout.EAST);

        JPanel productos = new JPanel(new BorderLayout(0, 10));
        productos.setOpaque(false);
        productos.add(Estilo.etiqueta("Detalle de productos", Font.BOLD, 15f, Estilo.TEXTO), BorderLayout.NORTH);
        JPanel medio = new JPanel(new BorderLayout(0, 12));
        medio.setOpaque(false);
        medio.add(nuevo, BorderLayout.NORTH);
        medio.add(caja, BorderLayout.CENTER);
        medio.add(pieLista, BorderLayout.SOUTH);
        productos.add(medio, BorderLayout.CENTER);

        JPanel cuerpo = new JPanel(new BorderLayout(0, 22));
        cuerpo.setOpaque(false);
        cuerpo.add(datos, BorderLayout.NORTH);
        cuerpo.add(productos, BorderLayout.CENTER);

        int r = new Dialogos.Ventana(padre, "Factura y detalle del gasto").tipo(Dialogos.Tipo.FACTURA)
                .subtitulo("Todo es opcional. Si añades productos, el monto del gasto es su suma.")
                .cuerpo(cuerpo).foco(numero)
                .boton("Cancelar", Dialogos.Boton.SECUNDARIO).boton("Guardar factura", Dialogos.Boton.PRIMARIO)
                .mostrar();
        if (r != 1) return null;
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

    private static void enBlanco(JScrollPane s) {
        s.setBorder(null);
        s.getViewport().setBackground(Estilo.BLANCO);
        s.getViewport().getView().setBackground(Estilo.BLANCO);
    }

    /** Fila de la lista de productos: número, nombre, monto y (opcional) un botón al final. */
    private static JComponent filaProducto(int n, ItemFactura item, JComponent accion) {
        JPanel fila = new JPanel(new BorderLayout(12, 0)) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(Estilo.LINEA);
                g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            }
        };
        fila.setOpaque(false);
        fila.setBorder(new EmptyBorder(8, 10, 8, accion == null ? 10 : 2));
        JLabel numero = Estilo.etiqueta(String.valueOf(n), Font.BOLD, 12f, Estilo.TEXTO_SUAVE);
        numero.setPreferredSize(new Dimension(22, 20));
        fila.add(numero, BorderLayout.WEST);
        fila.add(Estilo.etiqueta(item.getDescripcion(), Font.PLAIN, 14f, Estilo.TEXTO), BorderLayout.CENTER);
        JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        derecha.setOpaque(false);
        derecha.add(Estilo.etiqueta(Formato.dinero(item.getMonto()), Font.BOLD, 14f, Estilo.TEXTO));
        if (accion != null) derecha.add(accion);
        fila.add(derecha, BorderLayout.EAST);
        fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, fila.getPreferredSize().height));
        return fila;
    }

    /** Muestra la factura de un gasto, o un aviso si no tiene. */
    public static void ver(Component padre, Factura f, double montoGasto) {
        if (f == null) {
            Dialogos.info(padre, "Factura", "Este gasto no tiene factura registrada.");
            return;
        }
        String numero = f.getNumero().isEmpty() ? "Sin número" : "N.º " + f.getNumero();
        String comercio = f.getComercio().isEmpty() ? "Comercio sin indicar" : f.getComercio();

        JPanel cuerpo = new JPanel(new BorderLayout(0, 14));
        cuerpo.setOpaque(false);
        JPanel lista = Componentes.columna();
        double total = f.tieneDetalle() ? f.total() : montoGasto;
        if (f.tieneDetalle()) {
            for (int i = 0; i < f.getItems().size(); i++) lista.add(filaProducto(i + 1, f.getItems().get(i), null));
        } else {
            JLabel vacio = Estilo.etiqueta("Esta factura no tiene detalle de productos.", Font.PLAIN, 13f, Estilo.TEXTO_SUAVE);
            vacio.setBorder(new EmptyBorder(20, 14, 20, 14));
            lista.add(vacio);
        }
        JScrollPane desplazar = Componentes.desplazable(lista);
        enBlanco(desplazar);
        int alto = Math.min(lista.getPreferredSize().height + 4, 300);
        desplazar.setPreferredSize(new Dimension(440, alto));
        Estilo.Caja caja = new Estilo.Caja(new BorderLayout(), Estilo.BLANCO, Estilo.BORDE, 16, 6);
        caja.add(desplazar);
        cuerpo.add(caja, BorderLayout.CENTER);

        Estilo.Caja resumen = new Estilo.Caja(new BorderLayout(), Estilo.DETALLE, null, 16, 14);
        int n = f.getItems().size();
        resumen.add(Estilo.etiqueta(f.tieneDetalle() ? "Total · " + n + (n == 1 ? " producto" : " productos")
                : "Monto del gasto", Font.BOLD, 14f, Estilo.TEXTO_SUAVE), BorderLayout.WEST);
        resumen.add(Estilo.etiqueta(Formato.dinero(total), Font.BOLD, 20f, Estilo.GASTO), BorderLayout.EAST);
        if (f.tieneDetalle() && Math.abs(f.total() - montoGasto) >= 0.005) {
            JLabel nota = Componentes.nota();
            nota.setText("El gasto se registró por " + Formato.dinero(montoGasto) + ".");
            nota.setBorder(new EmptyBorder(6, 0, 0, 0));
            resumen.add(nota, BorderLayout.SOUTH);
        }
        cuerpo.add(resumen, BorderLayout.SOUTH);

        new Dialogos.Ventana(padre, comercio).tipo(Dialogos.Tipo.FACTURA).subtitulo("Factura · " + numero)
                .cuerpo(cuerpo).boton("Cerrar", Dialogos.Boton.PRIMARIO).mostrar();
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
