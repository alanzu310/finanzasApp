package finanzas.vista;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;

/** Ventanas emergentes con el mismo estilo que el resto de la aplicación. */
public final class Dialogos {
    private Dialogos() {}

    private static final Color ROJO = new Color(0xB42318);

    /** Ícono redondo que acompaña al título. */
    public enum Tipo {
        AVISO("!", new Color(0xFDEBD9), Estilo.ALERTA),
        INFO("i", Estilo.ETIQUETA, Estilo.INGRESO),
        PREGUNTA("?", Estilo.ETIQUETA, Estilo.AZUL),
        PELIGRO("!", new Color(0xFDECEA), ROJO),
        FACTURA(null, Estilo.ETIQUETA, Estilo.AZUL);

        final String letra;
        final Color fondo, frente;

        Tipo(String letra, Color fondo, Color frente) {
            this.letra = letra;
            this.fondo = fondo;
            this.frente = frente;
        }
    }

    /** Clase de botón del pie de la ventana. */
    public enum Boton { PRIMARIO, SECUNDARIO, PELIGRO }

    // ---------- Atajos ----------

    public static void aviso(Component padre, String mensaje) {
        new Ventana(padre, "Atención").tipo(Tipo.AVISO).mensaje(mensaje)
                .boton("Entendido", Boton.PRIMARIO).mostrar();
    }

    public static void info(Component padre, String titulo, String mensaje) {
        new Ventana(padre, titulo).tipo(Tipo.INFO).mensaje(mensaje).boton("Aceptar", Boton.PRIMARIO).mostrar();
    }

    public static boolean confirmar(Component padre, String titulo, String mensaje) {
        return new Ventana(padre, titulo).tipo(Tipo.PREGUNTA).mensaje(mensaje)
                .boton("Cancelar", Boton.SECUNDARIO).boton("Sí, continuar", Boton.PRIMARIO).mostrar() == 1;
    }

    /** Confirmación para borrar algo: botón rojo con el texto indicado (por ejemplo «Eliminar»). */
    public static boolean confirmarBorrado(Component padre, String titulo, String mensaje, String accion) {
        return new Ventana(padre, titulo).tipo(Tipo.PELIGRO).mensaje(mensaje)
                .boton("Cancelar", Boton.SECUNDARIO).boton(accion, Boton.PELIGRO).mostrar() == 1;
    }

    /**
     * Confirmación fuerte para algo que no se puede deshacer fácilmente: el botón rojo solo se activa
     * cuando se escribe 'palabra' (sin importar mayúsculas).
     */
    public static boolean confirmarEscribiendo(Component padre, String titulo, String mensaje, String palabra,
                                               String accion) {
        JTextField campo = Componentes.campo(22);
        JPanel cuerpo = new JPanel(new BorderLayout(0, 14));
        cuerpo.setOpaque(false);
        cuerpo.add(texto(mensaje), BorderLayout.NORTH);
        cuerpo.add(Componentes.conEtiqueta("Escribe " + palabra + " para confirmar", campo), BorderLayout.CENTER);
        return new Ventana(padre, titulo).tipo(Tipo.PELIGRO).cuerpo(cuerpo).foco(campo).exigir(campo, palabra)
                .boton("Cancelar", Boton.SECUNDARIO).boton(accion, Boton.PELIGRO).mostrar() == 1;
    }

    /**
     * Varias opciones: la primera es la principal y se muestra a la derecha; «Cancelar» se añade al final.
     *
     * @return el índice de la opción elegida en 'opciones', o -1 si se canceló
     */
    public static int elegir(Component padre, String titulo, String mensaje, String... opciones) {
        Ventana v = new Ventana(padre, titulo).tipo(Tipo.PREGUNTA).mensaje(mensaje).boton("Cancelar", Boton.SECUNDARIO);
        for (int i = opciones.length - 1; i >= 0; i--) v.boton(opciones[i], i == 0 ? Boton.PRIMARIO : Boton.SECUNDARIO);
        int r = v.mostrar();
        return r <= 0 ? -1 : opciones.length - r;
    }

    /** @return el texto escrito, o null si se canceló */
    public static String pedir(Component padre, String mensaje) {
        JTextField campo = Componentes.campo(22);
        JPanel cuerpo = new JPanel(new BorderLayout(0, 12));
        cuerpo.setOpaque(false);
        cuerpo.add(texto(mensaje), BorderLayout.NORTH);
        cuerpo.add(campo, BorderLayout.CENTER);
        int r = new Ventana(padre, "Escribe el monto").tipo(Tipo.PREGUNTA).cuerpo(cuerpo).foco(campo)
                .boton("Cancelar", Boton.SECUNDARIO).boton("Aceptar", Boton.PRIMARIO).mostrar();
        return r == 1 ? campo.getText() : null;
    }

    /**
     * Muestra un formulario con una etiqueta encima de cada campo (en dos columnas si son muchos).
     *
     * @return true si se pulsó Aceptar
     */
    public static boolean formulario(Component padre, String titulo, String[] etiquetas, JComponent[] campos) {
        JPanel panel = new JPanel(new GridLayout(0, campos.length > 4 ? 2 : 1, 16, 14));
        panel.setOpaque(false);
        for (int i = 0; i < etiquetas.length; i++) {
            JComponent campo = campos[i];
            if (campo instanceof AbstractButton) {   // un botón no se estira a todo el ancho
                JPanel envoltura = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
                envoltura.setOpaque(false);
                envoltura.add(campo);
                campo = envoltura;
            } else if (campo instanceof JTextField t && campos.length <= 4) {
                t.setColumns(Math.max(t.getColumns(), 22));
            }
            panel.add(Componentes.conEtiqueta(etiquetas[i].replaceAll(":\\s*$", ""), campo));
        }
        return new Ventana(padre, titulo).cuerpo(panel).foco(campos.length > 0 ? campos[0] : null)
                .boton("Cancelar", Boton.SECUNDARIO).boton("Guardar", Boton.PRIMARIO).mostrar() == 1;
    }

    /** Muestra un texto largo, no editable y con barra de desplazamiento. */
    public static void texto(Component padre, String titulo, String contenido, Font fuente, Dimension tamano) {
        JTextArea area = new JTextArea(contenido);
        area.setEditable(false);
        area.setFont(fuente);
        area.setForeground(Estilo.TEXTO);
        area.setBackground(Estilo.DETALLE);
        area.setBorder(new EmptyBorder(14, 16, 14, 16));
        area.setCaretPosition(0);
        if (!fuente.getFamily().equals(Font.MONOSPACED)) {   // las tablas de texto fijo no se parten
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
        }
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(new Componentes.BordeRedondeado(Estilo.BORDE, 14));
        scroll.getViewport().setBackground(Estilo.DETALLE);
        scroll.setPreferredSize(tamano);
        new Ventana(padre, titulo).tipo(Tipo.INFO).cuerpo(scroll)
                .boton("Cerrar", Boton.PRIMARIO).mostrar();
    }

    /** Texto de varias líneas que se ajusta al ancho de la ventana. */
    static JComponent texto(String mensaje) {
        String html = mensaje.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
        JLabel l = new JLabel("<html><div style='width:380px'>" + html + "</div></html>");
        l.setFont(Estilo.fuente(Font.PLAIN, 14f));
        l.setForeground(new Color(0x374151));
        return l;
    }

    // ---------- Ventana base ----------

    /** Ventana modal: título con ícono, contenido y botones al pie. */
    public static final class Ventana {
        private final Component padre;
        private final String titulo;
        private String subtitulo;
        private Tipo tipo;
        private JComponent cuerpo, foco;
        private JTextField exigido;
        private String palabraExigida;
        private final List<String> textos = new ArrayList<>();
        private final List<Boton> clases = new ArrayList<>();
        private JDialog dialogo;
        private int resultado = -1;

        public Ventana(Component padre, String titulo) {
            this.padre = padre;
            this.titulo = titulo;
        }

        public Ventana tipo(Tipo t) { tipo = t; return this; }
        public Ventana subtitulo(String s) { subtitulo = s; return this; }
        public Ventana mensaje(String m) { cuerpo = texto(m); return this; }
        public Ventana cuerpo(JComponent c) { cuerpo = c; return this; }
        public Ventana foco(JComponent c) { foco = c; return this; }

        /** Los botones que no son secundarios quedan desactivados hasta que 'campo' contenga 'palabra'. */
        public Ventana exigir(JTextField campo, String palabra) { exigido = campo; palabraExigida = palabra; return this; }

        /** Añade un botón al pie (de izquierda a derecha). El primero PRIMARIO o PELIGRO responde a Enter. */
        public Ventana boton(String texto, Boton clase) {
            textos.add(texto);
            clases.add(clase);
            return this;
        }

        /** Cierra la ventana como si se hubiera pulsado el botón 'indice'. */
        public void cerrar(int indice) {
            resultado = indice;
            if (dialogo != null) dialogo.dispose();
        }

        /** @return el índice del botón pulsado, o -1 si se cerró con Esc o con la ✕ */
        public int mostrar() {
            Window duena = padre == null ? null
                    : padre instanceof Window w ? w : SwingUtilities.getWindowAncestor(padre);
            dialogo = new JDialog(duena, titulo, Dialog.ModalityType.APPLICATION_MODAL);
            dialogo.setUndecorated(true);
            dialogo.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

            JPanel raiz = new JPanel(new BorderLayout(0, 18));
            raiz.setBackground(Estilo.BLANCO);
            raiz.setBorder(new CompoundBorder(new LineBorder(new Color(0xCBD3DF)), new EmptyBorder(22, 24, 20, 24)));
            JComponent cabecera = cabecera();
            raiz.add(cabecera, BorderLayout.NORTH);
            if (cuerpo != null) raiz.add(cuerpo, BorderLayout.CENTER);

            JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            pie.setOpaque(false);
            JButton porDefecto = null;
            for (int i = 0; i < textos.size(); i++) {
                int indice = i;
                Estilo.BotonPlano b = switch (clases.get(i)) {
                    case PRIMARIO -> Componentes.primario(textos.get(i), null);
                    case SECUNDARIO -> Componentes.secundario(textos.get(i));
                    case PELIGRO -> {
                        Estilo.BotonPlano p = Componentes.primario(textos.get(i), null);
                        p.setFondo(ROJO);
                        p.setFondoHover(new Color(0x912018));
                        yield p;
                    }
                };
                b.setPreferredSize(new Dimension(Math.max(110, b.getPreferredSize().width), 40));
                b.addActionListener(e -> cerrar(indice));
                if (porDefecto == null && clases.get(i) != Boton.SECUNDARIO) porDefecto = b;
                pie.add(b);
            }
            raiz.add(pie, BorderLayout.SOUTH);
            if (exigido != null) {
                List<Estilo.BotonPlano> bloqueados = new ArrayList<>();
                for (int i = 0; i < clases.size(); i++)
                    if (clases.get(i) != Boton.SECUNDARIO) bloqueados.add((Estilo.BotonPlano) pie.getComponent(i));
                Runnable revisar = () -> {
                    boolean ok = exigido.getText().trim().equalsIgnoreCase(palabraExigida);
                    for (Estilo.BotonPlano b : bloqueados) {
                        b.setEnabled(ok);
                        b.setFondo(ok ? ROJO : new Color(0xF2B8B2));
                        b.setCursor(Cursor.getPredefinedCursor(ok ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                    }
                };
                exigido.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                    @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { revisar.run(); }
                    @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { revisar.run(); }
                    @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { revisar.run(); }
                });
                revisar.run();
            }
            dialogo.setContentPane(raiz);
            if (porDefecto != null) dialogo.getRootPane().setDefaultButton(porDefecto);

            dialogo.getRootPane().registerKeyboardAction(e -> cerrar(-1),
                    KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
            JComponent primero = foco != null ? foco : porDefecto;
            if (primero != null) dialogo.addWindowListener(new WindowAdapter() {
                @Override public void windowOpened(WindowEvent e) { primero.requestFocusInWindow(); }
            });

            dialogo.pack();
            if (duena != null) {   // que no sea más grande que la ventana principal
                Dimension d = dialogo.getSize();
                dialogo.setSize(Math.min(d.width, Math.max(420, duena.getWidth() - 40)),
                        Math.min(d.height, Math.max(300, duena.getHeight() - 40)));
            }
            dialogo.setLocationRelativeTo(duena);
            dialogo.setVisible(true);   // espera aquí hasta que se cierre
            return resultado;
        }

        private JComponent cabecera() {
            JPanel fila = new JPanel(new BorderLayout(14, 0));
            fila.setOpaque(false);
            if (tipo != null) {
                JPanel arriba = new JPanel(new BorderLayout());
                arriba.setOpaque(false);
                arriba.add(new Circulo(tipo), BorderLayout.NORTH);
                fila.add(arriba, BorderLayout.WEST);
            }
            JPanel textos = new JPanel(new GridLayout(subtitulo == null ? 1 : 2, 1, 0, 2));
            textos.setOpaque(false);
            textos.add(Estilo.etiqueta(titulo, Font.BOLD, 18f, Estilo.TEXTO));
            if (subtitulo != null) textos.add(Estilo.etiqueta(subtitulo, Font.PLAIN, 13f, Estilo.TEXTO_SUAVE));
            JPanel centro = new JPanel(new GridBagLayout());   // centrado vertical respecto al ícono
            centro.setOpaque(false);
            centro.add(textos, new GridBagConstraints(0, 0, 1, 1, 1, 1, GridBagConstraints.WEST,
                    GridBagConstraints.HORIZONTAL, new Insets(0, 0, 0, 0), 0, 0));
            fila.add(centro, BorderLayout.CENTER);

            Estilo.BotonPlano cerrarX = new Estilo.BotonPlano(null,
                    Estilo.icono(16, 2f, p -> { p.moveTo(6, 6); p.lineTo(18, 18); p.moveTo(18, 6); p.lineTo(6, 18); }),
                    null, Estilo.TEXTO_SUAVE, 16);
            cerrarX.setFondoHover(Estilo.FILA_HOVER);
            cerrarX.setHorizontalAlignment(SwingConstants.CENTER);
            cerrarX.setPreferredSize(new Dimension(32, 32));
            cerrarX.setToolTipText("Cerrar (Esc)");
            cerrarX.setFocusable(false);
            cerrarX.addActionListener(e -> cerrar(-1));
            JPanel esquina = new JPanel(new BorderLayout());
            esquina.setOpaque(false);
            esquina.add(cerrarX, BorderLayout.NORTH);
            fila.add(esquina, BorderLayout.EAST);
            arrastrable(fila);
            return fila;
        }

        /** Mueve la ventana al arrastrar desde 'zona' (no tiene barra de título del sistema). */
        private void arrastrable(JComponent zona) {
            MouseAdapter m = new MouseAdapter() {
                private Point inicio;
                @Override public void mousePressed(MouseEvent e) { inicio = e.getPoint(); }
                @Override public void mouseDragged(MouseEvent e) {
                    if (inicio == null) return;
                    Point p = dialogo.getLocation();
                    dialogo.setLocation(p.x + e.getX() - inicio.x, p.y + e.getY() - inicio.y);
                }
            };
            zona.addMouseListener(m);
            zona.addMouseMotionListener(m);
        }
    }

    /** Círculo de color con un signo (!, i, ?) o el dibujo de un recibo. */
    private static final class Circulo extends JComponent {
        private final Tipo tipo;
        private final Icon recibo = Estilo.icono(22, 1.8f, p -> {
            p.moveTo(6, 3); p.lineTo(18, 3); p.lineTo(18, 21); p.lineTo(16, 19.5); p.lineTo(14, 21); p.lineTo(12, 19.5);
            p.lineTo(10, 21); p.lineTo(8, 19.5); p.lineTo(6, 21); p.closePath();
            p.moveTo(9, 8); p.lineTo(15, 8); p.moveTo(9, 12); p.lineTo(15, 12); p.moveTo(9, 16); p.lineTo(13, 16);
        });

        Circulo(Tipo tipo) {
            this.tipo = tipo;
            setForeground(tipo.frente);
            Dimension d = new Dimension(44, 44);
            setPreferredSize(d);
            setMinimumSize(d);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(tipo.fondo);
            g2.fill(new Ellipse2D.Float(0, 0, 44, 44));
            if (tipo.letra == null) {
                recibo.paintIcon(this, g2, 11, 11);
            } else {
                g2.setColor(tipo.frente);
                g2.setFont(Estilo.fuente(Font.BOLD, 21f));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(tipo.letra, (44 - fm.stringWidth(tipo.letra)) / 2f, (44 - fm.getHeight()) / 2f + fm.getAscent());
            }
            g2.dispose();
        }
    }
}
