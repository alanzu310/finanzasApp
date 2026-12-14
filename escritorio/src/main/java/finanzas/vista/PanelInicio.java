package finanzas.vista;

import finanzas.datos.DatosFinanzas;
import finanzas.modelo.Factura;
import finanzas.modelo.ItemFactura;
import finanzas.modelo.Movimiento;
import finanzas.modelo.Tipo;
import finanzas.servicio.ResumenInicio;
import finanzas.util.Formato;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Map;
import java.util.Objects;

/**
 * Panel de inicio: resumen del mes elegido con totales, avance del gasto estimado,
 * gastos por categoría y los últimos movimientos (los gastos con factura se despliegan al hacer clic).
 */
public class PanelInicio extends PanelBase {
    private static final int MAX_MOVIMIENTOS = 8;
    private static final int MESES_VISIBLES = 3;
    private static final DateTimeFormatter DIA_MES = DateTimeFormatter.ofPattern("d MMM", Formato.ES);

    private final Runnable registrarGasto;
    private final Runnable verMovimientos;

    private YearMonth mes = YearMonth.now();
    /** Último mes de los botones de mes; las flechas lo mueven. */
    private YearMonth finVentana = YearMonth.now();
    /** Id del gasto cuya factura está desplegada (null si ninguno). */
    private String abierto;

    private final JLabel titulo = Estilo.etiqueta(" ", Font.BOLD, 30f, Estilo.TEXTO);
    private final JPanel botonesMes = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
    private final JLabel ingresos = valor(Estilo.INGRESO);
    private final JLabel gastos = valor(Estilo.GASTO);
    private final JLabel balance = valor(Estilo.TEXTO);
    private final JLabel usoEstimado = Estilo.etiqueta(" ", Font.BOLD, 22f, Estilo.TEXTO);
    private final JLabel notaEstimado = Estilo.etiqueta(" ", Font.PLAIN, 13f, Estilo.TEXTO_SUAVE);
    private final Estilo.Barra barraEstimado = new Estilo.Barra(Estilo.PISTA_BARRA, Estilo.AZUL);
    private final JPanel listaCategorias = columna();
    private final JPanel listaMovimientos = columna();

    // Piezas que se reacomodan cuando la ventana es angosta
    private final JPanel encabezado = new JPanel(new BorderLayout(16, 16));
    private final JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
    private final JPanel totales = new JPanel(new GridLayout(1, 4, 16, 16));
    private final JPanel secciones = new JPanel(new GridBagLayout());
    private Estilo.Caja cajaCategorias, cajaMovimientos;
    private Boolean angosto;

    public PanelInicio(DatosFinanzas datos, Runnable alCambiarDatos, Runnable registrarGasto, Runnable verMovimientos) {
        super(datos, alCambiarDatos);
        this.registrarGasto = registrarGasto;
        this.verMovimientos = verMovimientos;
        setBorder(null);
        setBackground(Estilo.FONDO);

        JPanel contenido = new ContenidoDesplazable();
        contenido.setBackground(Estilo.FONDO);
        contenido.setBorder(new EmptyBorder(28, 36, 28, 36));
        contenido.setLayout(new BorderLayout(0, 24));
        contenido.add(crearEncabezado(), BorderLayout.NORTH);

        JPanel cuerpo = new JPanel(new BorderLayout(0, 24));
        cuerpo.setOpaque(false);
        cuerpo.add(crearTotales(), BorderLayout.NORTH);
        cuerpo.add(crearSecciones(), BorderLayout.CENTER);
        contenido.add(cuerpo, BorderLayout.CENTER);

        contenido.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) { acomodar(contenido.getWidth()); }
        });

        JScrollPane scroll = new JScrollPane(contenido);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Estilo.FONDO);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
    }

    // ---------- Construcción ----------

    private JPanel crearEncabezado() {
        JPanel textos = columna();
        textos.add(Estilo.etiqueta("Hola, este es tu resumen", Font.PLAIN, 14f, Estilo.TEXTO_SUAVE));
        textos.add(Box.createVerticalStrut(4));
        textos.add(titulo);

        botonesMes.setOpaque(false);
        Estilo.Caja selector = new Estilo.Caja(new BorderLayout(), Estilo.BLANCO, new Color(0xDDE2EA), 24, 4);
        selector.add(botonesMes);

        Estilo.BotonPlano registrar = new Estilo.BotonPlano("Registrar gasto", Estilo.iconoMas(), Estilo.AZUL, Color.WHITE, 24);
        registrar.setFont(Estilo.fuente(Font.BOLD, 14f));
        registrar.setFondoHover(new Color(0x16294A));
        registrar.setHorizontalAlignment(SwingConstants.CENTER);
        registrar.setIconTextGap(8);
        registrar.setBorder(new EmptyBorder(0, 18, 0, 20));
        registrar.setPreferredSize(new Dimension(registrar.getPreferredSize().width, 44));
        registrar.addActionListener(e -> registrarGasto.run());

        acciones.setOpaque(false);
        acciones.add(selector);
        acciones.add(registrar);

        encabezado.setOpaque(false);
        encabezado.add(textos, BorderLayout.WEST);
        encabezado.add(acciones, BorderLayout.EAST);
        return encabezado;
    }

    private JPanel crearTotales() {
        JPanel fila = totales;
        fila.setOpaque(false);
        fila.add(tarjetaTotal("Ingresos", ingresos));
        fila.add(tarjetaTotal("Gastos", gastos));
        fila.add(tarjetaTotal("Balance", balance));

        JPanel estimado = columna();
        estimado.add(Estilo.etiqueta("Del estimado", Font.PLAIN, 14f, Estilo.TEXTO_SUAVE));
        estimado.add(Box.createVerticalStrut(8));
        estimado.add(usoEstimado);
        estimado.add(Box.createVerticalStrut(10));
        barraEstimado.setAlignmentX(LEFT_ALIGNMENT);
        barraEstimado.setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
        estimado.add(barraEstimado);
        estimado.add(notaEstimado);
        Estilo.Caja caja = Estilo.tarjeta(new BorderLayout());
        caja.add(estimado);
        fila.add(caja);
        return fila;
    }

    private static Estilo.Caja tarjetaTotal(String nombre, JLabel valor) {
        JPanel col = columna();
        col.add(Estilo.etiqueta(nombre, Font.PLAIN, 14f, Estilo.TEXTO_SUAVE));
        col.add(Box.createVerticalStrut(8));
        col.add(valor);
        Estilo.Caja caja = Estilo.tarjeta(new BorderLayout());
        caja.add(col, BorderLayout.NORTH);
        return caja;
    }

    private JPanel crearSecciones() {
        Estilo.Caja categorias = new Estilo.Caja(new BorderLayout(0, 18), Estilo.BLANCO, Estilo.BORDE, 24, 24) {
            @Override public Dimension getPreferredSize() { return new Dimension(1, super.getPreferredSize().height); }
        };
        categorias.add(Estilo.etiqueta("Gastos por categoría", Font.BOLD, 17f, Estilo.TEXTO), BorderLayout.NORTH);
        categorias.add(listaCategorias, BorderLayout.CENTER);

        Estilo.Caja movimientos = new Estilo.Caja(new BorderLayout(0, 8), Estilo.BLANCO, Estilo.BORDE, 24, 24) {
            @Override public Dimension getPreferredSize() { return new Dimension(2, super.getPreferredSize().height); }
        };
        movimientos.setBorder(new EmptyBorder(24, 24, 12, 24));
        JPanel cabecera = new JPanel(new BorderLayout(12, 0));
        cabecera.setOpaque(false);
        cabecera.add(Estilo.etiqueta("Últimos movimientos", Font.BOLD, 17f, Estilo.TEXTO), BorderLayout.WEST);
        Estilo.BotonPlano verTodos = new Estilo.BotonPlano("Ver todos", null, null, Estilo.AZUL, 16);
        verTodos.setFont(Estilo.fuente(Font.BOLD, 13f));
        verTodos.setFondoHover(Estilo.ETIQUETA);
        verTodos.setBorder(new EmptyBorder(6, 10, 6, 10));
        verTodos.addActionListener(e -> verMovimientos.run());
        cabecera.add(verTodos, BorderLayout.EAST);
        JPanel arriba = columna();
        cabecera.setAlignmentX(LEFT_ALIGNMENT);
        arriba.add(cabecera);
        JLabel pista = Estilo.etiqueta("Haz clic en un gasto con factura para ver el detalle", Font.PLAIN, 13f, Estilo.TEXTO_SUAVE);
        arriba.add(pista);
        movimientos.add(arriba, BorderLayout.NORTH);
        movimientos.add(listaMovimientos, BorderLayout.CENTER);

        cajaCategorias = categorias;
        cajaMovimientos = movimientos;
        secciones.setOpaque(false);
        return secciones;
    }

    /**
     * Acomoda el panel al ancho disponible: en ventanas angostas los botones de mes bajan
     * bajo el título, los totales van en dos filas y las secciones una debajo de la otra.
     */
    private void acomodar(int ancho) {
        boolean esAngosto = ancho < 880;
        if (Objects.equals(angosto, esAngosto)) return;
        angosto = esAngosto;

        encabezado.remove(acciones);
        ((FlowLayout) acciones.getLayout()).setAlignment(esAngosto ? FlowLayout.LEFT : FlowLayout.RIGHT);
        ((FlowLayout) acciones.getLayout()).setHgap(esAngosto ? 0 : 12);
        encabezado.add(acciones, esAngosto ? BorderLayout.SOUTH : BorderLayout.EAST);
        if (esAngosto) acciones.add(Box.createHorizontalStrut(12), 1);
        else if (acciones.getComponentCount() > 2) acciones.remove(1);

        GridLayout grilla = (GridLayout) totales.getLayout();
        grilla.setRows(esAngosto ? 2 : 1);
        grilla.setColumns(esAngosto ? 2 : 4);

        // Las dos secciones reparten el ancho 1 : 2 y se alinean arriba; en angosto, una debajo de la otra
        secciones.removeAll();
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.NORTH;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.weighty = esAngosto ? 0 : 1;
        c.insets = esAngosto ? new Insets(0, 0, 24, 0) : new Insets(0, 0, 0, 12);
        secciones.add(cajaCategorias, c);
        if (esAngosto) {
            c.gridy = 1;
            c.weighty = 1;
            c.insets = new Insets(0, 0, 0, 0);
        } else {
            c.gridx = 1;
            c.weightx = 2;
            c.insets = new Insets(0, 12, 0, 0);
        }
        secciones.add(cajaMovimientos, c);
        revalidate();
        repaint();
    }

    // ---------- Datos ----------

    @Override
    public void refrescar() {
        ResumenInicio r = ResumenInicio.de(datos, mes, MAX_MOVIMIENTOS);
        String nombreMes = mes.getMonth().getDisplayName(TextStyle.FULL_STANDALONE, Formato.ES);
        titulo.setText(Character.toUpperCase(nombreMes.charAt(0)) + nombreMes.substring(1) + " " + mes.getYear());
        refrescarBotonesMes();

        ingresos.setText(Formato.dinero(r.ingresos()));
        gastos.setText(Formato.dinero(r.gastos()));
        balance.setText(Formato.dinero(r.balance()));
        if (r.tieneEstimado()) {
            int pct = r.porcentajeDelEstimado();
            usoEstimado.setText(pct + " %");
            usoEstimado.setForeground(pct >= 90 ? Estilo.ALERTA : Estilo.TEXTO);
            barraEstimado.setValor(r.gastos() / r.gastoEstimado(), pct >= 90 ? Estilo.ALERTA : Estilo.AZUL);
            barraEstimado.setVisible(true);
            notaEstimado.setText(Formato.dinero(r.gastos()) + " de " + Formato.dinero(r.gastoEstimado())
                    + (pct > 100 ? " (te pasaste)" : ""));
            notaEstimado.setBorder(new EmptyBorder(6, 0, 0, 0));
        } else {
            usoEstimado.setText("Sin estimado");
            usoEstimado.setForeground(Estilo.TEXTO);
            barraEstimado.setVisible(false);
            notaEstimado.setText("<html>Defínelo en<br>«Mes y estimados»</html>");
            notaEstimado.setBorder(null);
        }

        listaCategorias.removeAll();
        for (Map.Entry<String, Double> e : r.gastosPorCategoria().entrySet()) {
            listaCategorias.add(filaCategoria(e.getKey(), e.getValue(), e.getValue() / r.mayorCategoria()));
            listaCategorias.add(Box.createVerticalStrut(16));
        }
        if (r.gastosPorCategoria().isEmpty())
            listaCategorias.add(Estilo.etiqueta("Sin gastos este mes.", Font.PLAIN, 14f, Estilo.TEXTO_SUAVE));

        listaMovimientos.removeAll();
        for (Movimiento m : r.ultimos()) listaMovimientos.add(filaMovimiento(m));
        if (r.ultimos().isEmpty()) {
            JLabel vacio = Estilo.etiqueta("No hay movimientos en este mes.", Font.PLAIN, 14f, Estilo.TEXTO_SUAVE);
            vacio.setBorder(new EmptyBorder(12, 0, 12, 0));
            listaMovimientos.add(vacio);
        }
        revalidate();
        repaint();
    }

    private void refrescarBotonesMes() {
        botonesMes.removeAll();
        Estilo.BotonPlano anterior = botonMes("‹", false);
        anterior.getAccessibleContext().setAccessibleName("Meses anteriores");
        anterior.addActionListener(e -> moverVentana(-1));
        botonesMes.add(anterior);
        for (int i = MESES_VISIBLES - 1; i >= 0; i--) {
            YearMonth m = finVentana.minusMonths(i);
            String corto = m.getMonth().getDisplayName(TextStyle.SHORT_STANDALONE, Formato.ES).replace(".", "");
            Estilo.BotonPlano b = botonMes(Character.toUpperCase(corto.charAt(0)) + corto.substring(1), m.equals(mes));
            b.setToolTipText(m.getMonth().getDisplayName(TextStyle.FULL_STANDALONE, Formato.ES) + " " + m.getYear());
            b.addActionListener(e -> elegirMes(m));
            botonesMes.add(b);
        }
        Estilo.BotonPlano siguiente = botonMes("›", false);
        siguiente.getAccessibleContext().setAccessibleName("Meses siguientes");
        siguiente.addActionListener(e -> moverVentana(1));
        botonesMes.add(siguiente);
    }

    private static Estilo.BotonPlano botonMes(String texto, boolean activo) {
        Estilo.BotonPlano b = new Estilo.BotonPlano(texto, null,
                activo ? Estilo.AZUL : null, activo ? Color.WHITE : new Color(0x374151), 18);
        b.setFont(Estilo.fuente(Font.BOLD, 14f));
        b.setHorizontalAlignment(SwingConstants.CENTER);
        b.setBorder(new EmptyBorder(0, 12, 0, 12));
        if (!activo) b.setFondoHover(Estilo.LINEA);
        b.setPreferredSize(new Dimension(Math.max(52, b.getPreferredSize().width), 36));
        b.getModel().setSelected(activo);
        return b;
    }

    private void elegirMes(YearMonth m) {
        mes = m;
        abierto = null;
        refrescar();
    }

    private void moverVentana(int meses) {
        finVentana = finVentana.plusMonths(meses);
        YearMonth inicio = finVentana.minusMonths(MESES_VISIBLES - 1);
        if (mes.isAfter(finVentana)) elegirMes(finVentana);
        else if (mes.isBefore(inicio)) elegirMes(inicio);
        else refrescar();
    }

    private static JPanel filaCategoria(String nombre, double monto, double fraccion) {
        JPanel textos = new JPanel(new BorderLayout(8, 0));
        textos.setOpaque(false);
        textos.add(Estilo.etiqueta(nombre, Font.PLAIN, 14f, Estilo.TEXTO), BorderLayout.CENTER);
        textos.add(Estilo.etiqueta(Formato.dinero(monto), Font.BOLD, 14f, Estilo.TEXTO), BorderLayout.EAST);
        Estilo.Barra barra = new Estilo.Barra(Estilo.PISTA_CATEGORIA, Estilo.NARANJA);
        barra.setValor(fraccion, Estilo.NARANJA);

        JPanel fila = new JPanel(new BorderLayout(0, 6));
        fila.setOpaque(false);
        fila.add(textos, BorderLayout.NORTH);
        fila.add(barra, BorderLayout.CENTER);
        fila.setAlignmentX(LEFT_ALIGNMENT);
        fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, fila.getPreferredSize().height));
        return fila;
    }

    private JPanel filaMovimiento(Movimiento m) {
        boolean ingreso = m.tipo() == Tipo.INGRESO;
        Factura factura = ingreso ? null : datos.getFactura(m.id());
        boolean desplegado = factura != null && Objects.equals(abierto, m.id());

        JPanel textos = columna();
        String titulo = m.descripcion().isBlank() ? m.categoria() : m.descripcion();
        textos.add(Estilo.etiqueta(titulo, Font.BOLD, 15f, Estilo.TEXTO));
        textos.add(Box.createVerticalStrut(2));
        textos.add(Estilo.etiqueta(m.categoria() + " · " + m.fecha().format(DIA_MES).replace(".", ""),
                Font.PLAIN, 13f, Estilo.TEXTO_SUAVE));

        JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        derecha.setOpaque(false);
        if (factura != null) derecha.add(etiquetaFactura(factura));
        derecha.add(Estilo.etiqueta((ingreso ? "+" : "−") + Formato.dinero(m.monto()), Font.BOLD, 15f,
                ingreso ? Estilo.INGRESO : Estilo.GASTO));

        JComponent fila;
        if (factura != null) {
            Estilo.BotonPlano boton = new Estilo.BotonPlano(null, null, desplegado ? Estilo.FILA_HOVER : null, Estilo.TEXTO, 20);
            boton.setFondoHover(Estilo.FILA_HOVER);
            boton.getAccessibleContext().setAccessibleName(titulo + ", " + Formato.dinero(m.monto())
                    + (desplegado ? ", ocultar factura" : ", ver factura"));
            boton.addActionListener(e -> {
                abierto = desplegado ? null : m.id();
                refrescar();
            });
            fila = boton;
        } else {
            fila = new JPanel();
            fila.setOpaque(false);
        }
        fila.setLayout(new BorderLayout(14, 0));
        fila.setBorder(new EmptyBorder(10, 8, 10, 8));
        JPanel icono = new JPanel(new GridBagLayout());   // centra el ícono a lo alto
        icono.setOpaque(false);
        icono.add(new Estilo.Inicial(m.categoria()));
        fila.add(icono, BorderLayout.WEST);
        fila.add(textos, BorderLayout.CENTER);
        JPanel centroDerecha = new JPanel(new GridBagLayout());
        centroDerecha.setOpaque(false);
        centroDerecha.add(derecha);
        fila.add(centroDerecha, BorderLayout.EAST);

        JPanel contenedor = new JPanel(new BorderLayout());
        contenedor.setOpaque(false);
        contenedor.setBorder(new MatteBorder(0, 0, 1, 0, Estilo.LINEA));
        contenedor.add(fila, BorderLayout.NORTH);
        if (desplegado) contenedor.add(detalleFactura(factura, m.monto()), BorderLayout.CENTER);
        contenedor.setAlignmentX(LEFT_ALIGNMENT);
        contenedor.setMaximumSize(new Dimension(Integer.MAX_VALUE, contenedor.getPreferredSize().height));
        return contenedor;
    }

    private static JComponent etiquetaFactura(Factura f) {
        int n = f.getItems().size();
        String texto = n == 0 ? "Factura" : "Factura · " + n + (n == 1 ? " producto" : " productos");
        Estilo.Caja chip = new Estilo.Caja(new BorderLayout(), Estilo.ETIQUETA, null, 24, 0);
        chip.setBorder(new EmptyBorder(4, 10, 4, 10));
        chip.add(Estilo.etiqueta(texto, Font.BOLD, 12f, Estilo.AZUL));
        return chip;
    }

    private static JComponent detalleFactura(Factura f, double total) {
        JPanel col = columna();
        StringBuilder cabecera = new StringBuilder("Factura");
        if (!f.getNumero().isEmpty()) cabecera.append(" N.º ").append(f.getNumero());
        if (!f.getComercio().isEmpty()) cabecera.append(" · ").append(f.getComercio());
        col.add(Estilo.etiqueta(cabecera.toString(), Font.PLAIN, 14f, Estilo.TEXTO_SUAVE));
        for (ItemFactura it : f.getItems()) {
            col.add(Box.createVerticalStrut(8));
            col.add(dosColumnas(it.getDescripcion(), Formato.dinero(it.getMonto()), Font.PLAIN, null));
        }
        col.add(Box.createVerticalStrut(8));
        col.add(dosColumnas("Total", Formato.dinero(total), Font.BOLD, new Color(0xDDE2EA)));

        Estilo.Caja caja = new Estilo.Caja(new BorderLayout(), Estilo.DETALLE, null, 24, 0);
        caja.setBorder(new EmptyBorder(14, 16, 14, 16));
        caja.add(col);
        JPanel margen = new JPanel(new BorderLayout());
        margen.setOpaque(false);
        margen.setBorder(new EmptyBorder(0, 62, 14, 8));
        margen.add(caja);
        return margen;
    }

    private static JPanel dosColumnas(String izquierda, String derecha, int estilo, Color lineaArriba) {
        JPanel fila = new JPanel(new BorderLayout(12, 0));
        fila.setOpaque(false);
        fila.add(Estilo.etiqueta(izquierda, estilo, 14f, Estilo.TEXTO), BorderLayout.CENTER);
        fila.add(Estilo.etiqueta(derecha, estilo, 14f, Estilo.TEXTO), BorderLayout.EAST);
        if (lineaArriba != null)
            fila.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(1, 0, 0, 0, lineaArriba), new EmptyBorder(8, 0, 0, 0)));
        fila.setAlignmentX(LEFT_ALIGNMENT);
        fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, fila.getPreferredSize().height));
        return fila;
    }

    // ---------- Utilidades ----------

    private static JLabel valor(Color color) {
        return Estilo.etiqueta(" ", Font.BOLD, 26f, color);
    }

    private static JPanel columna() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        return p;
    }

    /** Contenido que se ajusta al ancho de la ventana y solo se desplaza a lo alto. */
    private static final class ContenidoDesplazable extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height - 32; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport v && v.getHeight() > getPreferredSize().height;
        }
    }
}
