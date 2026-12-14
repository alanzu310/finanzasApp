package finanzas.vista;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Piezas comunes de todas las secciones (encabezado, tarjetas, campos, botones, tablas),
 * para que la aplicación entera tenga el mismo aspecto que el Inicio.
 */
public final class Componentes {
    private Componentes() {}

    public static final Color BORDE_CAMPO = new Color(0xD6DCE5);
    public static final Color SELECCION = new Color(0xDCE6F7);

    // ---------- Estructura ----------

    /** Título grande de la sección, con una línea de ayuda y acciones a la derecha. */
    public static JPanel encabezado(String titulo, String subtitulo, JComponent... acciones) {
        JPanel textos = columna();
        textos.add(Estilo.etiqueta(titulo, Font.BOLD, 28f, Estilo.TEXTO));
        if (subtitulo != null) {
            textos.add(Box.createVerticalStrut(4));
            textos.add(Estilo.etiqueta(subtitulo, Font.PLAIN, 14f, Estilo.TEXTO_SUAVE));
        }
        JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        derecha.setOpaque(false);
        for (JComponent a : acciones) derecha.add(a);
        JPanel p = new JPanel(new BorderLayout(16, 12));
        p.setOpaque(false);
        p.add(textos, BorderLayout.CENTER);
        if (acciones.length > 0) {
            JPanel alineada = new JPanel(new GridBagLayout());   // acciones centradas a lo alto
            alineada.setOpaque(false);
            alineada.add(derecha);
            p.add(alineada, BorderLayout.EAST);
            // Si el título y las acciones no caben en una fila, las acciones bajan debajo del título
            p.addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override public void componentResized(java.awt.event.ComponentEvent e) {
                    boolean caben = textos.getPreferredSize().width + derecha.getPreferredSize().width + 16 <= p.getWidth();
                    Object lugar = ((BorderLayout) p.getLayout()).getConstraints(alineada);
                    Object nuevo = caben ? BorderLayout.EAST : BorderLayout.SOUTH;
                    if (!nuevo.equals(lugar)) {
                        p.remove(alineada);
                        ((FlowLayout) derecha.getLayout()).setAlignment(caben ? FlowLayout.RIGHT : FlowLayout.LEFT);
                        
                        GridBagLayout g = (GridBagLayout) alineada.getLayout();
                        GridBagConstraints c = new GridBagConstraints();
                        c.anchor = GridBagConstraints.WEST;
                        c.weightx = caben ? 0 : 1;
                        g.setConstraints(derecha, c);
                        p.add(alineada, nuevo);
                        p.revalidate();
                    }
                }
            });
        }
        return p;
    }

    /** Tarjeta blanca con título (y acciones opcionales a la derecha del título) que envuelve un contenido. */
    public static Estilo.Caja seccion(String titulo, JComponent contenido, JComponent... acciones) {
        Estilo.Caja caja = new Estilo.Caja(new BorderLayout(0, 14), Estilo.BLANCO, Estilo.BORDE, 24, 22);
        if (titulo != null || acciones.length > 0) {
            JPanel cabecera = new JPanel(new BorderLayout(12, 0));
            cabecera.setOpaque(false);
            if (titulo != null) cabecera.add(Estilo.etiqueta(titulo, Font.BOLD, 17f, Estilo.TEXTO), BorderLayout.WEST);
            if (acciones.length > 0) {
                JPanel der = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
                der.setOpaque(false);
                for (JComponent a : acciones) der.add(a);
                cabecera.add(der, BorderLayout.EAST);
            }
            caja.add(cabecera, BorderLayout.NORTH);
        }
        caja.add(contenido, BorderLayout.CENTER);
        return caja;
    }

    /** Tarjeta de un total: nombre pequeño arriba y valor grande debajo (y, opcional, algo más abajo). */
    public static Estilo.Caja total(String nombre, JLabel valor, JComponent... extra) {
        JPanel col = columna();
        col.add(Estilo.etiqueta(nombre, Font.PLAIN, 14f, Estilo.TEXTO_SUAVE));
        col.add(Box.createVerticalStrut(8));
        col.add(valor);
        for (JComponent e : extra) {
            col.add(Box.createVerticalStrut(10));
            e.setAlignmentX(Component.LEFT_ALIGNMENT);
            if (e instanceof Estilo.Barra) e.setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
            col.add(e);
        }
        Estilo.Caja caja = Estilo.tarjeta(new BorderLayout());
        caja.add(col, BorderLayout.NORTH);
        return caja;
    }

    public static JLabel valorGrande(Color color) {
        return Estilo.etiqueta(" ", Font.BOLD, 26f, color);
    }

    public static JLabel nota() {
        return Estilo.etiqueta(" ", Font.PLAIN, 13f, Estilo.TEXTO_SUAVE);
    }

    /** Fila de tarjetas de igual ancho. */
    public static JPanel filaIgual(int gap, JComponent... hijos) {
        JPanel p = new JPanel(new GridLayout(1, hijos.length, gap, gap));
        p.setOpaque(false);
        for (JComponent h : hijos) p.add(h);
        return p;
    }

    /** Columna vertical transparente (BoxLayout). */
    public static JPanel columna() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        return p;
    }

    /** Fila que pasa sus elementos a la línea siguiente cuando no caben. */
    public static JPanel filaAjustable(int hgap, int vgap) {
        JPanel p = new JPanel(new WrapLayout(FlowLayout.LEFT, hgap, vgap));
        p.setOpaque(false);
        return p;
    }

    /** Contenido de una sección: se ajusta al ancho y se desplaza a lo alto si no cabe. */
    public static JScrollPane desplazable(JComponent contenido) {
        return desplazable(contenido, false);
    }

    /**
     * Igual, pero con {@code estirar} el contenido ocupa todo el alto cuando sobra espacio
     * (para pantallas con una tabla que debe crecer con la ventana).
     */
    public static JScrollPane desplazable(JComponent contenido, boolean estirar) {
        JPanel envoltura = new Desplazable(new BorderLayout());
        envoltura.setBackground(Estilo.FONDO);
        envoltura.add(contenido, estirar ? BorderLayout.CENTER : BorderLayout.NORTH);
        JScrollPane s = new JScrollPane(envoltura);
        s.setBorder(null);
        s.getViewport().setBackground(Estilo.FONDO);
        s.getVerticalScrollBar().setUnitIncrement(16);
        return s;
    }

    private static final class Desplazable extends JPanel implements Scrollable {
        Desplazable(LayoutManager l) { super(l); }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height - 32; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport v && v.getHeight() > getPreferredSize().height;
        }
    }

    // ---------- Campos ----------

    /** Etiqueta pequeña encima de un campo. */
    public static JPanel conEtiqueta(String etiqueta, JComponent campo) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        JLabel l = Estilo.etiqueta(etiqueta, Font.BOLD, 13f, new Color(0x374151));
        l.setLabelFor(campo);
        p.add(l, BorderLayout.NORTH);
        p.add(campo, BorderLayout.CENTER);
        return p;
    }

    public static JTextField campo(int columnas) {
        return estilizar(new JTextField(columnas));
    }

    public static JTextField estilizar(JTextField t) {
        t.setFont(Estilo.fuente(Font.PLAIN, 14f));
        t.setForeground(Estilo.TEXTO);
        t.setBackground(Estilo.BLANCO);
        t.setBorder(BorderFactory.createCompoundBorder(new BordeRedondeado(BORDE_CAMPO, 10), new EmptyBorder(9, 10, 9, 10)));
        return t;
    }

    public static <T> JComboBox<T> estilizar(JComboBox<T> c) {
        c.setFont(Estilo.fuente(Font.PLAIN, 14f));
        c.setForeground(Estilo.TEXTO);
        c.setBackground(Estilo.BLANCO);
        c.setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton b = new JButton(Estilo.icono(16, 2f, p -> { p.moveTo(6, 9); p.lineTo(12, 15); p.lineTo(18, 9); }));
                b.setBorder(new EmptyBorder(0, 6, 0, 10));
                b.setContentAreaFilled(false);
                b.setFocusPainted(false);
                b.setForeground(Estilo.TEXTO_SUAVE);
                return b;
            }
        });
        c.setBorder(BorderFactory.createCompoundBorder(new BordeRedondeado(BORDE_CAMPO, 10), new EmptyBorder(8, 6, 8, 0)));
        c.setOpaque(false);
        return c;
    }

    /** Borde fino de esquinas redondeadas (para campos y botones claros). */
    public static final class BordeRedondeado extends AbstractBorder {
        private final Color color;
        private final int radio;

        public BordeRedondeado(Color color, int radio) {
            this.color = color;
            this.radio = radio;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c.isFocusOwner() ? new Color(0x6A9BEF) : color);
            g2.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, w - 1f, h - 1f, radio, radio));
            g2.dispose();
        }

        @Override public Insets getBorderInsets(Component c) { return new Insets(1, 1, 1, 1); }
    }

    // ---------- Botones ----------

    /** Botón azul para la acción principal de una sección. */
    public static Estilo.BotonPlano primario(String texto, Icon icono) {
        Estilo.BotonPlano b = new Estilo.BotonPlano(texto, icono, Estilo.AZUL, Color.WHITE, 20);
        b.setFondoHover(new Color(0x16294A));
        return dimensionar(b, Font.BOLD);
    }

    /** Botón blanco con borde para acciones secundarias. */
    public static Estilo.BotonPlano secundario(String texto) {
        Estilo.BotonPlano b = new Estilo.BotonPlano(texto, null, Estilo.BLANCO, Estilo.AZUL, 20) {
            @Override protected void paintBorder(Graphics g) {
                new BordeRedondeado(BORDE_CAMPO, 20).paintBorder(this, g, 0, 0, getWidth(), getHeight());
            }
        };
        b.setBorderPainted(true);
        b.setFondoHover(new Color(0xEEF2F8));
        return dimensionar(b, Font.BOLD);
    }

    /** Botón de texto sin fondo (enlace); rojo si es para borrar. */
    public static Estilo.BotonPlano enlace(String texto, boolean peligro) {
        Estilo.BotonPlano b = new Estilo.BotonPlano(texto, null, null, peligro ? new Color(0xB42318) : Estilo.AZUL, 16);
        b.setFondoHover(peligro ? new Color(0xFDECEA) : Estilo.ETIQUETA);
        b.setFont(Estilo.fuente(Font.BOLD, 13f));
        b.setBorder(new EmptyBorder(6, 10, 6, 10));
        return b;
    }

    private static Estilo.BotonPlano dimensionar(Estilo.BotonPlano b, int estilo) {
        b.setFont(Estilo.fuente(estilo, 14f));
        b.setHorizontalAlignment(SwingConstants.CENTER);
        b.setIconTextGap(8);
        b.setBorder(new EmptyBorder(0, 18, 0, 18));
        b.setPreferredSize(new Dimension(b.getPreferredSize().width, 40));
        return b;
    }

    /** Grupo de botones donde solo uno está activo (por ejemplo «Gasto | Ingreso»). */
    public static final class Segmentado extends Estilo.Caja {
        private final List<Estilo.BotonPlano> botones = new ArrayList<>();
        private int activo = -1;

        public Segmentado(String[] opciones, Consumer<Integer> alElegir) {
            super(new FlowLayout(FlowLayout.LEFT, 4, 0), Estilo.BLANCO, BORDE_CAMPO, 24, 4);
            for (int i = 0; i < opciones.length; i++) {
                int indice = i;
                Estilo.BotonPlano b = new Estilo.BotonPlano(opciones[i], null, null, new Color(0x374151), 18);
                b.setFont(Estilo.fuente(Font.BOLD, 14f));
                b.setHorizontalAlignment(SwingConstants.CENTER);
                b.setBorder(new EmptyBorder(0, 16, 0, 16));
                b.setPreferredSize(new Dimension(Math.max(72, b.getPreferredSize().width), 32));
                b.addActionListener(e -> { elegir(indice); alElegir.accept(indice); });
                botones.add(b);
                add(b);
            }
            elegir(0);
        }

        /** Marca una opción como activa sin avisar (para sincronizarlo desde el código). */
        public void elegir(int indice) {
            activo = indice;
            for (int i = 0; i < botones.size(); i++) {
                Estilo.BotonPlano b = botones.get(i);
                boolean on = i == indice;
                b.setFondo(on ? Estilo.AZUL : null);
                b.setFondoHover(on ? null : Estilo.LINEA);
                b.setForeground(on ? Color.WHITE : new Color(0x374151));
                b.getModel().setSelected(on);
            }
        }

        public int getActivo() { return activo; }
    }

    // ---------- Tablas ----------

    /** Da a la tabla el aspecto del resto: filas altas, sin rejilla vertical y encabezado discreto. */
    public static JTable estilizar(JTable t) {
        t.setFont(Estilo.fuente(Font.PLAIN, 14f));
        t.setForeground(Estilo.TEXTO);
        t.setBackground(Estilo.BLANCO);
        t.setRowHeight(38);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setGridColor(Estilo.LINEA);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setSelectionBackground(SELECCION);
        t.setSelectionForeground(Estilo.TEXTO);
        t.setFillsViewportHeight(true);
        t.setDefaultRenderer(Object.class, new Celda());
        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tabla, Object v, boolean s, boolean f, int fila, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(tabla, v, false, false, fila, col);
                l.setFont(Estilo.fuente(Font.BOLD, 13f));
                l.setForeground(Estilo.TEXTO_SUAVE);
                l.setBackground(Estilo.BLANCO);
                l.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 0, Estilo.BORDE), new EmptyBorder(10, 12, 10, 12)));
                l.setHorizontalAlignment(tabla.getModel().getColumnCount() > col && esNumerica(tabla, col) ? RIGHT : LEFT);
                return l;
            }
        });
        return t;
    }

    private static boolean esNumerica(JTable t, int col) {
        return t.getColumnModel().getColumn(col).getCellRenderer() instanceof CeldaMonto;
    }

    /** Tabla dentro de un panel de desplazamiento sin borde, para ponerla en una tarjeta. */
    public static JScrollPane enTarjeta(JTable t) {
        JScrollPane s = new JScrollPane(t);
        s.setBorder(new MatteBorder(0, 0, 0, 0, Estilo.BORDE));
        s.getViewport().setBackground(Estilo.BLANCO);
        s.setBackground(Estilo.BLANCO);
        return s;
    }

    /** Celda de texto con margen. */
    public static class Celda extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int fila, int col) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, false, fila, col);
            l.setBorder(new EmptyBorder(0, 12, 0, 12));
            if (!sel) {
                l.setBackground(Estilo.BLANCO);
                l.setForeground(Estilo.TEXTO);
            }
            return l;
        }
    }

    /** Celda de dinero: a la derecha, en negrita; si el texto empieza con '+' va en azul y con '−' o '-' en naranja. */
    public static class CeldaMonto extends Celda {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int fila, int col) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, foco, fila, col);
            l.setHorizontalAlignment(RIGHT);
            l.setFont(Estilo.fuente(Font.BOLD, 14f));
            String texto = v == null ? "" : v.toString();
            if (texto.startsWith("+")) l.setForeground(Estilo.INGRESO);
            else if (texto.startsWith("−") || texto.startsWith("-")) l.setForeground(Estilo.GASTO);
            return l;
        }
    }

    // ---------- Otros ----------

    /** Píldora de color con un texto corto. */
    public static JComponent pildora(String texto, Color fondo, Color frente) {
        Estilo.Caja chip = new Estilo.Caja(new BorderLayout(), fondo, null, 24, 0);
        chip.setBorder(new EmptyBorder(4, 10, 4, 10));
        chip.add(Estilo.etiqueta(texto, Font.BOLD, 12f, frente));
        return chip;
    }

    /** Ícono de chevron (‹ o ›) para botones de navegación. */
    public static Icon chevron(boolean izquierda) {
        return Estilo.icono(16, 2.2f, (Path2D p) -> {
            if (izquierda) { p.moveTo(15, 6); p.lineTo(9, 12); p.lineTo(15, 18); }
            else { p.moveTo(9, 6); p.lineTo(15, 12); p.lineTo(9, 18); }
        });
    }

    /**
     * FlowLayout que pasa a la línea siguiente y además informa la altura real que necesita,
     * para que el contenedor crezca en vez de cortar los elementos.
     */
    public static class WrapLayout extends FlowLayout {
        public WrapLayout(int align, int hgap, int vgap) { super(align, hgap, vgap); }

        @Override public Dimension preferredLayoutSize(Container target) { return medir(target, true); }

        @Override
        public Dimension minimumLayoutSize(Container target) {
            Dimension d = medir(target, false);
            d.width -= getHgap() + 1;
            return d;
        }

        private Dimension medir(Container target, boolean preferido) {
            synchronized (target.getTreeLock()) {
                int anchoDisponible = target.getSize().width;
                Container c = target;
                while (anchoDisponible == 0 && c.getParent() != null) {
                    c = c.getParent();
                    anchoDisponible = c.getSize().width;
                }
                if (anchoDisponible == 0) anchoDisponible = Integer.MAX_VALUE;
                Insets in = target.getInsets();
                int maximo = anchoDisponible - (in.left + in.right + getHgap() * 2);
                Dimension total = new Dimension(0, 0);
                int anchoFila = 0, altoFila = 0;
                for (Component m : target.getComponents()) {
                    if (!m.isVisible()) continue;
                    Dimension d = preferido ? m.getPreferredSize() : m.getMinimumSize();
                    if (anchoFila + d.width > maximo && anchoFila > 0) {
                        total.width = Math.max(total.width, anchoFila);
                        total.height += altoFila + getVgap();
                        anchoFila = 0;
                        altoFila = 0;
                    }
                    if (anchoFila != 0) anchoFila += getHgap();
                    anchoFila += d.width;
                    altoFila = Math.max(altoFila, d.height);
                }
                total.width = Math.max(total.width, anchoFila);
                total.height += altoFila;
                total.width += in.left + in.right + getHgap() * 2;
                total.height += in.top + in.bottom + getVgap() * 2;
                Container scroll = SwingUtilities.getAncestorOfClass(JScrollPane.class, target);
                if (scroll != null && target.isValid()) total.width -= getHgap() + 1;
                return total;
            }
        }
    }
}
