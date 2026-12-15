package finanzas.vista;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

/** Colores, letras y piezas dibujadas (tarjetas, barras, íconos) del panel de inicio y el menú lateral. */
public final class Estilo {
    private Estilo() {}

    public static final Color AZUL = new Color(0x1F3864);
    public static final Color AZUL_CLARO_TEXTO = new Color(0xDCE3F0);
    public static final Color FONDO = new Color(0xF4F6FA);
    public static final Color BLANCO = Color.WHITE;
    public static final Color BORDE = new Color(0xE5E9F0);
    public static final Color TEXTO = new Color(0x111827);
    public static final Color TEXTO_SUAVE = new Color(0x5B6472);
    public static final Color INGRESO = new Color(0x1D4FB8);
    public static final Color GASTO = new Color(0xA84A0C);
    public static final Color NARANJA = new Color(0xE07B2C);
    public static final Color ALERTA = new Color(0xC2410C);
    public static final Color PISTA_BARRA = new Color(0xE9EDF3);
    public static final Color PISTA_CATEGORIA = new Color(0xF1EDE8);
    public static final Color FILA_HOVER = new Color(0xF4F6FA);
    public static final Color DETALLE = new Color(0xF7F9FC);
    public static final Color ETIQUETA = new Color(0xE8EEF8);
    public static final Color LINEA = new Color(0xEEF1F5);

    /** Colores pastel para el ícono de cada categoría (se elige uno fijo según el nombre). */
    private static final Color[] PASTELES = {
            new Color(0xFCE7D6), new Color(0xE6E1F7), new Color(0xDDEBF7), new Color(0xDCF0E4),
            new Color(0xF7E1E6), new Color(0xFFF1C9), new Color(0xE0F2F1)};

    public static Color pastel(String nombre) {
        return PASTELES[Math.floorMod(nombre.hashCode(), PASTELES.length)];
    }

    /** Fuente de la interfaz en el tamaño y grosor pedidos. */
    public static Font fuente(int estilo, float tamano) {
        Font base = UIManager.getFont("Label.font");
        if (base == null) base = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
        return base.deriveFont(estilo, tamano);
    }

    public static JLabel etiqueta(String texto, int estilo, float tamano, Color color) {
        JLabel l = new JLabel(texto);
        l.setFont(fuente(estilo, tamano));
        l.setForeground(color);
        return l;
    }

    private static Graphics2D suave(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    /** Panel con fondo de color, esquinas redondeadas y (opcional) un borde fino. */
    public static class Caja extends JPanel {
        private final int radio;
        private final Color borde;

        public Caja(LayoutManager layout, Color fondo, Color borde, int radio, int relleno) {
            super(layout);
            this.radio = radio;
            this.borde = borde;
            setOpaque(false);
            setBackground(fondo);
            setBorder(new EmptyBorder(relleno, relleno, relleno, relleno));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = suave(g);
            RoundRectangle2D forma = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, radio, radio);
            g2.setColor(getBackground());
            g2.fill(forma);
            if (borde != null) {
                g2.setColor(borde);
                g2.draw(forma);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Tarjeta blanca con borde, como las del diseño. */
    public static Caja tarjeta(LayoutManager layout) {
        return new Caja(layout, BLANCO, BORDE, 24, 20);
    }

    /** Barra de progreso redondeada (fracción de 0 a 1). */
    public static class Barra extends JComponent {
        private final Color pista;
        private Color relleno;
        private double fraccion;

        public Barra(Color pista, Color relleno) {
            this.pista = pista;
            this.relleno = relleno;
            setPreferredSize(new Dimension(100, 10));
            setMinimumSize(new Dimension(20, 10));
        }

        public void setValor(double fraccion, Color relleno) {
            this.fraccion = Math.max(0, Math.min(1, fraccion));
            this.relleno = relleno;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = suave(g);
            int h = getHeight();
            g2.setColor(pista);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), h, h, h));
            int ancho = (int) Math.round(getWidth() * fraccion);
            if (ancho > 0) {
                g2.setColor(relleno);
                g2.fill(new RoundRectangle2D.Float(0, 0, Math.max(ancho, h), h, h, h));
            }
            g2.dispose();
        }
    }

    /** Cuadro redondeado de color con la inicial de la categoría. */
    public static class Inicial extends JComponent {
        private final String letra;

        public Inicial(String categoria) {
            letra = categoria.isEmpty() ? "?" : categoria.substring(0, 1).toUpperCase();
            setBackground(pastel(categoria));
            Dimension d = new Dimension(40, 40);
            setPreferredSize(d);
            setMinimumSize(d);
            setMaximumSize(d);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = suave(g);
            g2.setColor(getBackground());
            g2.fill(new RoundRectangle2D.Float(0, 0, 40, 40, 24, 24));
            g2.setColor(new Color(0x1F2937));
            g2.setFont(fuente(Font.BOLD, 15f));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(letra, (40 - fm.stringWidth(letra)) / 2f, (40 - fm.getHeight()) / 2f + fm.getAscent());
            g2.dispose();
        }
    }

    // ---------- Logo de la aplicación ----------

    private static final int[] TAMANOS_LOGO = {16, 24, 32, 48, 64, 128, 256};

    /** El logo en todos sus tamaños, para la ventana y la barra de tareas (vacío si no se encuentra). */
    public static java.util.List<Image> logos() {
        java.util.List<Image> imagenes = new java.util.ArrayList<>();
        for (int t : TAMANOS_LOGO) {
            java.net.URL url = Estilo.class.getResource("/finanzas/icono/icono-" + t + ".png");
            if (url != null) imagenes.add(new ImageIcon(url).getImage());
        }
        return imagenes;
    }

    /** El logo a 'tamano' píxeles, o null si no se encuentra. */
    public static Icon logo(int tamano) {
        java.net.URL url = Estilo.class.getResource("/finanzas/icono/icono-" + (tamano <= 64 ? 64 : 256) + ".png");
        if (url == null) return null;
        return new ImageIcon(new ImageIcon(url).getImage().getScaledInstance(tamano, tamano, Image.SCALE_SMOOTH));
    }

    /** Ícono de trazo dibujado en una cuadrícula de 24×24 y mostrado al tamaño pedido. */
    public static Icon icono(int tamano, float grosor, Consumer<Path2D> trazos) {
        Path2D camino = new Path2D.Float();
        trazos.accept(camino);
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = suave(g);
                g2.translate(x, y);
                g2.scale(tamano / 24.0, tamano / 24.0);
                g2.setColor(c.getForeground());
                g2.setStroke(new BasicStroke(grosor, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(camino);
                g2.dispose();
            }

            @Override public int getIconWidth() { return tamano; }
            @Override public int getIconHeight() { return tamano; }
        };
    }

    private static void rect(Path2D p, float x, float y, float w, float h, float r) {
        p.append(new RoundRectangle2D.Float(x, y, w, h, r * 2, r * 2), false);
    }

    private static void linea(Path2D p, float x1, float y1, float x2, float y2) {
        p.moveTo(x1, y1);
        p.lineTo(x2, y2);
    }

    public static Icon iconoInicio() {
        return icono(20, 2f, p -> {
            p.moveTo(3, 11); p.lineTo(12, 4); p.lineTo(21, 11); p.lineTo(21, 20); p.lineTo(15, 21);
            p.lineTo(15, 15); p.lineTo(9, 15); p.lineTo(9, 21); p.lineTo(3, 20); p.closePath();
        });
    }

    public static Icon iconoMovimientos() {
        return icono(20, 2f, p -> { linea(p, 4, 6, 20, 6); linea(p, 4, 12, 20, 12); linea(p, 4, 18, 14, 18); });
    }

    public static Icon iconoMes() {
        return icono(20, 2f, p -> { rect(p, 3, 5, 18, 16, 2); linea(p, 3, 10, 21, 10); linea(p, 8, 3, 8, 7); linea(p, 16, 3, 16, 7); });
    }

    public static Icon iconoResumen() {
        return icono(20, 2f, p -> { linea(p, 6, 20, 6, 12); linea(p, 12, 20, 12, 4); linea(p, 18, 20, 18, 9); });
    }

    public static Icon iconoMetas() {
        return icono(20, 2f, p -> {
            p.append(new Ellipse2D.Float(4, 4, 16, 16), false);
            p.append(new Ellipse2D.Float(9, 9, 6, 6), false);
        });
    }

    public static Icon iconoTarjetas() {
        return icono(20, 2f, p -> { rect(p, 2, 5, 20, 14, 2); linea(p, 2, 10, 22, 10); });
    }

    public static Icon iconoCategorias() {
        return icono(20, 2f, p -> { rect(p, 4, 4, 7, 7, 0); rect(p, 13, 4, 7, 7, 0); rect(p, 4, 13, 7, 7, 0); rect(p, 13, 13, 7, 7, 0); });
    }

    public static Icon iconoMas() {
        return icono(18, 2.5f, p -> { linea(p, 12, 5, 12, 19); linea(p, 5, 12, 19, 12); });
    }

    /** Botón plano con fondo redondeado (sin el aspecto de botón del sistema). */
    public static class BotonPlano extends JButton {
        private final int radio;
        private Color fondo;
        private Color fondoHover;

        public BotonPlano(String texto, Icon icono, Color fondo, Color frente, int radio) {
            super(texto, icono);
            this.radio = radio;
            this.fondo = fondo;
            setForeground(frente);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setHorizontalAlignment(LEFT);
            setIconTextGap(12);
            getModel().addChangeListener(e -> repaint());
        }

        public void setFondoHover(Color c) { fondoHover = c; }

        /** Fondo propio del botón (null = transparente). */
        public void setFondo(Color c) { fondo = c; repaint(); }

        @Override
        protected void paintComponent(Graphics g) {
            Color color = getModel().isRollover() && fondoHover != null ? fondoHover : fondo;
            if (color != null && color.getAlpha() > 0) {
                Graphics2D g2 = suave(g);
                g2.setColor(color);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), radio, radio));
                g2.dispose();
            }
            super.paintComponent(g);
            if (isFocusOwner()) {   // indicador de foco visible para quien usa el teclado
                Graphics2D g2 = suave(g);
                g2.setColor(new Color(0x6A9BEF));
                g2.setStroke(new BasicStroke(2f));
                g2.draw(new RoundRectangle2D.Float(1, 1, getWidth() - 2f, getHeight() - 2f, radio, radio));
                g2.dispose();
            }
        }
    }
}
