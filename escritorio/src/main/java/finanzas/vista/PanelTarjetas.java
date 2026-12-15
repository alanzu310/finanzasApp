package finanzas.vista;

import finanzas.datos.DatosFinanzas;
import finanzas.modelo.CompraTarjeta;
import finanzas.modelo.Escenario;
import finanzas.modelo.Factura;
import finanzas.modelo.Tarjeta;
import finanzas.servicio.CalculadoraTarjeta;
import finanzas.servicio.InformeTarjeta;
import finanzas.servicio.ServicioTarjetas;
import finanzas.util.Formato;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.plaf.basic.BasicSliderUI;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Tarjetas de crédito: cada tarjeta se dibuja como una tarjeta de verdad; al elegir una se ve un simulador
 * de pago (cuánto pagar cada mes, en cuántos meses terminas y cuánto pagas de intereses) y sus compras.
 * Doble clic en una tarjeta abre la ventana con el detalle de sus gastos.
 */
public class PanelTarjetas extends PanelBase {
    private static final Color[] COLORES = {new Color(0x1F3864), new Color(0x7A3A0E), new Color(0x24543B),
            new Color(0x4B3A78), new Color(0x7A2240)};
    private static final DateTimeFormatter DIA_MES = DateTimeFormatter.ofPattern("d MMM", Formato.ES);
    private static final DateTimeFormatter MES_ANIO = DateTimeFormatter.ofPattern("MMM yyyy", Formato.ES);

    /** Id de la tarjeta elegida (null si no hay tarjetas). */
    private String elegida;
    private final JPanel fichas = Componentes.filaAjustable(16, 16);
    private final JPanel detalle = new JPanel(new GridBagLayout());

    // Simulador
    private final JSlider deslizador = new JSlider(0, 100, 0);
    private final JLabel pagoLbl = Estilo.etiqueta(" ", Font.BOLD, 28f, Estilo.TEXTO);
    private final JLabel mesesLbl = Estilo.etiqueta(" ", Font.BOLD, 20f, Estilo.TEXTO);
    private final JLabel interesesLbl = Estilo.etiqueta(" ", Font.BOLD, 20f, Estilo.GASTO);
    private final JLabel finLbl = Estilo.etiqueta(" ", Font.BOLD, 20f, Estilo.TEXTO);
    private final JLabel avisoLbl = Estilo.etiqueta(" ", Font.PLAIN, 13f, Estilo.TEXTO_SUAVE);
    private final JLabel minimoLbl = Componentes.nota();
    private final JLabel maximoLbl = Componentes.nota();
    private final Estilo.BotonPlano atajoRecomendado = Componentes.secundario("6 meses");
    private final Estilo.BotonPlano pagarBtn = Componentes.primario("Registrar pago", null);
    private final JLabel tituloSimulador = Estilo.etiqueta("¿Cuánto vas a pagar cada mes?", Font.BOLD, 17f, Estilo.TEXTO);

    // Compras
    private final JLabel tituloCompras = Estilo.etiqueta(" ", Font.BOLD, 17f, Estilo.TEXTO);
    private final JPanel listaCompras = Componentes.columna();
    private final JLabel totalCompras = Componentes.nota();

    public PanelTarjetas(DatosFinanzas datos, Runnable alCambiarDatos) {
        super(datos, alCambiarDatos);

        Estilo.BotonPlano ayuda = Componentes.secundario("¿Cómo funciona una tarjeta?");
        ayuda.addActionListener(e -> Dialogos.texto(this, "¿Cómo funciona una tarjeta de crédito?",
                TextosAyuda.TARJETAS, new Font(Font.SANS_SERIF, Font.PLAIN, 13), new Dimension(640, 420)));
        Estilo.BotonPlano nueva = Componentes.primario("Nueva tarjeta", Estilo.iconoMas());
        nueva.addActionListener(e -> agregarTarjeta());

        detalle.setOpaque(false);
        JComponent simulador = conAnchoProporcional(crearSimulador(), 3);
        JComponent compras = conAnchoProporcional(crearCompras(), 2);
        acomodarDetalle(simulador, compras, false);
        // En ventanas angostas el simulador y las compras van uno debajo del otro
        detalle.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                acomodarDetalle(simulador, compras, detalle.getWidth() < 720);
            }
        });

        JPanel contenido = new JPanel(new BorderLayout(0, 20));
        contenido.setOpaque(false);
        contenido.add(fichas, BorderLayout.NORTH);
        contenido.add(detalle, BorderLayout.CENTER);

        add(Componentes.encabezado("Tarjetas de crédito",
                "Elige una tarjeta y mueve el control para ver cuánto tardas en pagarla", ayuda, nueva), BorderLayout.NORTH);
        add(Componentes.desplazable(contenido), BorderLayout.CENTER);
    }

    // ---------- Construcción ----------

    private Boolean detalleApilado;

    private void acomodarDetalle(JComponent simulador, JComponent compras, boolean apilado) {
        if (Objects.equals(detalleApilado, apilado)) return;
        detalleApilado = apilado;
        detalle.removeAll();
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.NORTH;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 3;
        c.weighty = apilado ? 0 : 1;
        c.insets = apilado ? new Insets(0, 0, 20, 0) : new Insets(0, 0, 0, 10);
        detalle.add(simulador, c);
        if (apilado) {
            c.gridy = 1;
            c.weighty = 1;
            c.insets = new Insets(0, 0, 0, 0);
        } else {
            c.gridx = 1;
            c.weightx = 2;
            c.insets = new Insets(0, 10, 0, 0);
        }
        detalle.add(compras, c);
        detalle.revalidate();
    }

    /**
     * Envuelve una sección para que la rejilla reparta el ancho solo según los pesos: sin esto, si el contenido
     * pide más ancho del que hay, GridBagLayout usa los tamaños mínimos y aplasta los botones.
     */
    private static JComponent conAnchoProporcional(JComponent c, int peso) {
        JPanel p = new JPanel(new BorderLayout()) {
            @Override public Dimension getPreferredSize() { return new Dimension(peso, super.getPreferredSize().height); }
            @Override public Dimension getMinimumSize() { return new Dimension(peso, super.getPreferredSize().height); }
        };
        p.setOpaque(false);
        p.add(c);
        return p;
    }

    private JComponent crearSimulador() {
        Estilo.BotonPlano minimo = Componentes.secundario("Pago mínimo");
        Estilo.BotonPlano todo = Componentes.secundario("Pagar todo");
        minimo.addActionListener(e -> deslizador.setValue(deslizador.getMinimum()));
        atajoRecomendado.addActionListener(e -> {
            Tarjeta t = tarjetaElegida();
            if (t != null) deslizador.setValue(centavosArriba(CalculadoraTarjeta.cuotaRecomendada(t)));
        });
        todo.addActionListener(e -> deslizador.setValue(deslizador.getMaximum()));
        atajoRecomendado.setToolTipText("Cuota fija que termina la deuda en el plazo que elegiste para la tarjeta");
        JPanel atajos = Componentes.filaIgual(8, minimo, atajoRecomendado, todo);

        JPanel lineaPago = new JPanel(new BorderLayout());
        lineaPago.setOpaque(false);
        lineaPago.add(Estilo.etiqueta("Pago mensual", Font.PLAIN, 14f, Estilo.TEXTO_SUAVE), BorderLayout.WEST);
        lineaPago.add(pagoLbl, BorderLayout.EAST);

        deslizador.setOpaque(false);
        deslizador.setUI(new DeslizadorUI(deslizador));
        deslizador.setFocusable(true);
        deslizador.getAccessibleContext().setAccessibleName("Pago mensual");
        deslizador.addChangeListener(e -> actualizarSimulacion());
        JPanel extremos = new JPanel(new BorderLayout());
        extremos.setOpaque(false);
        extremos.add(minimoLbl, BorderLayout.WEST);
        extremos.add(maximoLbl, BorderLayout.EAST);

        JPanel resultados = Componentes.filaIgual(12, resultado("Terminas en", mesesLbl),
                resultado("Intereses", interesesLbl), resultado("Libre en", finLbl));

        pagarBtn.addActionListener(e -> pagarLoSimulado());
        Estilo.BotonPlano otroMonto = Componentes.enlace("Pagar otro monto…", false);
        otroMonto.addActionListener(e -> registrarPago());
        JPanel pagar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pagar.setOpaque(false);
        pagar.add(pagarBtn);
        pagar.add(Box.createHorizontalStrut(8));
        pagar.add(otroMonto);

        JPanel col = Componentes.columna();
        for (JComponent j : new JComponent[]{atajos, lineaPago, deslizador, extremos, resultados, avisoLbl, pagar}) {
            j.setAlignmentX(LEFT_ALIGNMENT);
            col.add(j);
            col.add(Box.createVerticalStrut(j == deslizador ? 2 : 14));
        }

        Estilo.Caja caja = Componentes.seccion(null, col);
        caja.add(tituloSimulador, BorderLayout.NORTH);
        return caja;
    }

    private static JComponent resultado(String nombre, JLabel valor) {
        JPanel col = Componentes.columna();
        col.add(Estilo.etiqueta(nombre, Font.PLAIN, 13f, Estilo.TEXTO_SUAVE));
        col.add(Box.createVerticalStrut(6));
        col.add(valor);
        Estilo.Caja caja = new Estilo.Caja(new BorderLayout(), Estilo.DETALLE, null, 20, 14);
        caja.add(col, BorderLayout.NORTH);
        return caja;
    }

    private JComponent crearCompras() {
        Estilo.BotonPlano compra = Componentes.enlace("+ Compra", false);
        compra.addActionListener(e -> registrarCompra());
        Estilo.BotonPlano verTodo = Componentes.enlace("Ver detalle", false);
        verTodo.addActionListener(e -> mostrarGastos());
        Estilo.BotonPlano analisis = Componentes.enlace("Análisis", false);
        analisis.addActionListener(e -> mostrarAnalisis());
        Estilo.BotonPlano eliminar = Componentes.enlace("Eliminar tarjeta", true);
        eliminar.addActionListener(e -> eliminarElegida());
        JPanel enlaces = new JPanel(new GridLayout(2, 1, 0, 2));
        enlaces.setOpaque(false);
        JPanel fila1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        fila1.setOpaque(false);
        fila1.add(verTodo);
        fila1.add(analisis);
        JPanel fila2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        fila2.setOpaque(false);
        fila2.add(eliminar);
        enlaces.add(fila1);
        enlaces.add(fila2);
        JPanel pie = new JPanel(new BorderLayout(0, 10));
        pie.setOpaque(false);
        pie.add(totalCompras, BorderLayout.NORTH);
        pie.add(enlaces, BorderLayout.SOUTH);
        JPanel cuerpo = new JPanel(new BorderLayout(0, 10));
        cuerpo.setOpaque(false);
        cuerpo.add(listaCompras, BorderLayout.CENTER);
        cuerpo.add(pie, BorderLayout.SOUTH);
        Estilo.Caja caja = Componentes.seccion(null, cuerpo, compra);
        JPanel cabecera = (JPanel) ((BorderLayout) caja.getLayout()).getLayoutComponent(BorderLayout.NORTH);
        cabecera.add(tituloCompras, BorderLayout.WEST);
        return caja;
    }

    // ---------- Acciones ----------

    private void agregarTarjeta() {
        JTextField nombre = Componentes.campo(14), cupo = Componentes.campo(8), tasa = Componentes.campo(6),
                saldo = Componentes.campo(8), capMin = Componentes.campo(4), plazo = Componentes.campo(4);
        capMin.setText("3");
        plazo.setText("6");
        JComboBox<String> tipoTasa = Componentes.estilizar(new JComboBox<>(new String[]{"anual", "mensual"}));
        if (!Dialogos.formulario(this, "Nueva tarjeta",
                new String[]{"Nombre:", "Cupo:", "Tasa de interés (%):", "La tasa es:", "Saldo actual:",
                        "Capital mínimo mensual (% del saldo):", "Plazo recomendado (meses):"},
                new JComponent[]{nombre, cupo, tasa, tipoTasa, saldo, capMin, plazo})) return;
        Tarjeta nueva;
        try {
            double tasaAnual = Formato.parsear(tasa.getText());
            if ("mensual".equals(tipoTasa.getSelectedItem())) tasaAnual *= 12;   // se guarda siempre como anual
            nueva = new Tarjeta(Formato.limpiar(nombre.getText()), Formato.parsear(cupo.getText()), tasaAnual,
                    saldo.getText().isBlank() ? 0 : Formato.parsear(saldo.getText()),
                    Formato.parsear(capMin.getText()), Integer.parseInt(plazo.getText().trim()));
        } catch (Exception ex) {
            Dialogos.aviso(this, "Revisa los datos de la tarjeta: nombre, cupo, tasa y plazo (en meses) deben ser válidos.");
            return;
        }
        datos.agregarTarjeta(nueva);
        elegida = nueva.getId();
        alCambiarDatos.run();
    }

    private void registrarCompra() {
        Tarjeta t = tarjetaElegida();
        if (t == null) { Dialogos.aviso(this, "Primero crea una tarjeta."); return; }
        JTextField descripcion = Componentes.campo(20), monto = Componentes.campo(10);
        EditorFactura.Boton factura = new EditorFactura.Boton(monto);
        if (!Dialogos.formulario(this, "Registrar compra en " + t.getNombre(),
                new String[]{"Descripción del gasto:", "Monto:", "Factura (opcional):"},
                new JComponent[]{descripcion, monto, factura})) return;
        try {
            CompraTarjeta compra = t.registrarCompra(LocalDate.now(), Formato.limpiar(descripcion.getText()),
                    Formato.parsear(monto.getText()));
            datos.setFactura(compra.id(), factura.getFactura());
        } catch (Exception ex) {
            Dialogos.aviso(this, "Monto inválido: debe ser un número mayor que 0.");
            return;
        }
        alCambiarDatos.run();
    }

    /** Registra como pago el monto elegido en el simulador. */
    private void pagarLoSimulado() {
        Tarjeta t = tarjetaElegida();
        if (t == null || t.getSaldo() <= 0) return;
        double monto = deslizador.getValue() / 100.0;
        if (!Dialogos.confirmar(this, "Registrar pago", "¿Registrar un pago de " + Formato.dinero(monto) + " a "
                + t.getNombre() + "?\nBaja el saldo y se anota como gasto de este mes (categoría «Pago de tarjeta»).")) return;
        pagar(t, monto);
    }

    private void registrarPago() {
        Tarjeta t = tarjetaElegida();
        if (t == null) { Dialogos.aviso(this, "Primero crea una tarjeta."); return; }
        String texto = Dialogos.pedir(this, "Monto del pago:");
        if (texto == null) return;
        try {
            pagar(t, Formato.parsear(texto));
        } catch (NumberFormatException ex) {
            Dialogos.aviso(this, "Monto inválido");
        }
    }

    private void pagar(Tarjeta t, double monto) {
        try {
            ServicioTarjetas.registrarPago(datos, t, monto, LocalDate.now());   // también se anota como gasto del mes
        } catch (Exception ex) {
            Dialogos.aviso(this, "Monto inválido");
            return;
        }
        alCambiarDatos.run();
    }

    /** Ventana con el detalle de las compras registradas en la tarjeta elegida. */
    private void mostrarGastos() {
        Tarjeta t = tarjetaElegida();
        if (t == null) return;
        List<CompraTarjeta> compras = t.getCompras();
        if (compras.isEmpty()) {
            Dialogos.info(this, "Gastos de " + t.getNombre(),
                    "Aún no hay compras registradas en esta tarjeta.\nUsa «+ Compra» para añadir una.");
            return;
        }
        DefaultTableModel modelo = Tablas.soloLectura("Fecha", "Descripción", "Monto", "Factura");
        double total = 0;
        for (CompraTarjeta c : compras) {
            Factura f = datos.getFactura(c.id());
            modelo.addRow(new Object[]{c.fecha(), c.descripcion().isBlank() ? "(sin descripción)" : c.descripcion(),
                    Formato.dinero(c.monto()), f == null ? "" : f.resumen()});
            total += c.monto();
        }
        JTable tabla = Componentes.estilizar(new JTable(modelo));
        tabla.getColumnModel().getColumn(2).setCellRenderer(new Componentes.CeldaMonto());
        tabla.getColumnModel().getColumn(0).setPreferredWidth(110);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(200);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(100);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(300);
        tabla.setToolTipText("Doble clic en una compra para ver su factura");
        tabla.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int fila = tabla.rowAtPoint(e.getPoint());
                if (e.getClickCount() == 2 && fila >= 0) {
                    CompraTarjeta c = compras.get(fila);
                    EditorFactura.ver(tabla, datos.getFactura(c.id()), c.monto());
                }
            }
        });
        JScrollPane scroll = Componentes.enTarjeta(tabla);
        scroll.setPreferredSize(new Dimension(760, Math.min(60 + 38 * compras.size(), 320)));
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);
        panel.add(scroll, BorderLayout.CENTER);
        Estilo.Caja resumen = new Estilo.Caja(new BorderLayout(), Estilo.DETALLE, null, 16, 14);
        resumen.add(Estilo.etiqueta(compras.size() + (compras.size() == 1 ? " compra" : " compras")
                + "  ·  doble clic en una compra para ver su factura", Font.PLAIN, 13f, Estilo.TEXTO_SUAVE), BorderLayout.WEST);
        resumen.add(Estilo.etiqueta("Total " + Formato.dinero(total), Font.BOLD, 18f, Estilo.GASTO), BorderLayout.EAST);
        panel.add(resumen, BorderLayout.SOUTH);
        new Dialogos.Ventana(this, "Gastos de " + t.getNombre()).tipo(Dialogos.Tipo.FACTURA)
                .subtitulo("Saldo actual " + Formato.dinero(t.getSaldo()))
                .cuerpo(panel).boton("Cerrar", Dialogos.Boton.PRIMARIO).mostrar();
    }

    private void mostrarAnalisis() {
        Tarjeta t = tarjetaElegida();
        if (t == null) return;
        Dialogos.texto(this, "Análisis de " + t.getNombre(), InformeTarjeta.generar(t),
                new Font(Font.MONOSPACED, Font.PLAIN, 13), new Dimension(640, 420));
    }

    private void eliminarElegida() {
        Tarjeta t = tarjetaElegida();
        if (t == null) return;
        if (!Dialogos.confirmarBorrado(this, "Eliminar tarjeta", "¿Eliminar la tarjeta «" + t.getNombre()
                + "» con sus compras y pagos registrados?", "Eliminar tarjeta")) return;
        datos.eliminarTarjeta(t);
        elegida = null;
        alCambiarDatos.run();
    }

    private Tarjeta tarjetaElegida() {
        for (Tarjeta t : datos.getTarjetas()) if (t.getId().equals(elegida)) return t;
        return null;
    }

    private void elegir(Tarjeta t) {
        elegida = t.getId();
        refrescar();
    }

    // ---------- Actualización de la vista ----------

    @Override
    public void refrescar() {
        List<Tarjeta> tarjetas = datos.getTarjetas();
        if (tarjetaElegida() == null) elegida = tarjetas.isEmpty() ? null : tarjetas.get(0).getId();

        fichas.removeAll();
        for (int i = 0; i < tarjetas.size(); i++) fichas.add(new Ficha(tarjetas.get(i), COLORES[i % COLORES.length]));
        if (tarjetas.isEmpty()) {
            Estilo.Caja vacio = Estilo.tarjeta(new BorderLayout());
            vacio.add(Estilo.etiqueta("Aún no tienes tarjetas. Pulsa «Nueva tarjeta» para agregar la primera.",
                    Font.PLAIN, 14f, Estilo.TEXTO_SUAVE));
            fichas.add(vacio);
        }
        detalle.setVisible(!tarjetas.isEmpty());

        Tarjeta t = tarjetaElegida();
        if (t != null) {
            prepararSimulador(t);
            mostrarCompras(t);
        }
        revalidate();
        repaint();
    }

    private void prepararSimulador(Tarjeta t) {
        double saldo = t.getSaldo();
        boolean conDeuda = saldo > 0.005;
        int min = conDeuda ? Math.max(1, centavos(Math.min(CalculadoraTarjeta.pagoMinimo(t), saldo))) : 0;
        int max = conDeuda ? centavos(saldo) : 0;
        String clave = t.getId() + "|" + max + "|" + min;
        boolean otraTarjeta = !Objects.equals(clave, deslizador.getClientProperty("clave"));
        deslizador.putClientProperty("clave", clave);
        deslizador.setMinimum(min);
        deslizador.setMaximum(Math.max(min, max));
        if (otraTarjeta) deslizador.setValue(conDeuda ? centavosArriba(CalculadoraTarjeta.cuotaRecomendada(t)) : 0);
        deslizador.setEnabled(conDeuda && max > min);
        minimoLbl.setText("Mínimo " + Formato.dinero(min / 100.0));
        maximoLbl.setText("Todo " + Formato.dinero(max / 100.0));
        atajoRecomendado.setText(t.getPlazo() + " meses");
        actualizarSimulacion();
    }

    private void actualizarSimulacion() {
        Tarjeta t = tarjetaElegida();
        if (t == null) return;
        if (t.getSaldo() <= 0.005) {
            pagoLbl.setText(Formato.dinero(0));
            mesesLbl.setText("—");
            interesesLbl.setText(Formato.dinero(0));
            finLbl.setText("Ya");
            avisoLbl.setText("Esta tarjeta no tiene deuda.");
            pagarBtn.setEnabled(false);
            return;
        }
        double pago = deslizador.getValue() / 100.0;
        pagoLbl.setText(Formato.dinero(pago));
        pagarBtn.setEnabled(true);
        pagarBtn.setText("Registrar pago de " + Formato.dinero(pago));
        pagarBtn.setPreferredSize(null);
        pagarBtn.setPreferredSize(new Dimension(pagarBtn.getPreferredSize().width, 40));

        boolean esMinimo = deslizador.getValue() <= deslizador.getMinimum();
        Escenario e = esMinimo ? CalculadoraTarjeta.escenarioMinimo(t)
                : CalculadoraTarjeta.simular("", t.getSaldo(), t.tasaMensual(), s -> pago);
        if (e.truncado()) {
            mesesLbl.setText("Nunca");
            interesesLbl.setText("—");
            finLbl.setText("—");
            avisoLbl.setText("Con este pago la deuda casi no baja: sube el pago mensual.");
            avisoLbl.setForeground(Estilo.ALERTA);
            return;
        }
        mesesLbl.setText(e.meses() + (e.meses() == 1 ? " mes" : " meses"));
        interesesLbl.setText(Formato.dinero(e.intereses()));
        finLbl.setText(LocalDate.now().plusMonths(e.meses()).format(MES_ANIO).replace(".", ""));
        avisoLbl.setForeground(Estilo.TEXTO_SUAVE);
        avisoLbl.setText(esMinimo
                ? "Pagando solo el mínimo pagas " + Formato.dinero(e.totalPagado()) + " en total."
                : "En total pagas " + Formato.dinero(e.totalPagado()) + ". Pagar todo antes del vencimiento no genera intereses.");
    }

    private void mostrarCompras(Tarjeta t) {
        tituloCompras.setText("Compras de " + t.getNombre());
        listaCompras.removeAll();
        List<CompraTarjeta> compras = new ArrayList<>(t.getCompras());
        compras.sort((a, b) -> b.fecha().compareTo(a.fecha()));
        double total = 0;
        for (CompraTarjeta c : compras) {
            listaCompras.add(filaCompra(c));
            total += c.monto();
        }
        if (compras.isEmpty()) {
            listaCompras.add(Estilo.etiqueta("Sin compras registradas.", Font.PLAIN, 14f, Estilo.TEXTO_SUAVE));
            totalCompras.setText(" ");
        } else {
            totalCompras.setText(compras.size() + (compras.size() == 1 ? " compra" : " compras") + " · Total "
                    + Formato.dinero(total));
        }
    }

    private JComponent filaCompra(CompraTarjeta c) {
        Factura f = datos.getFactura(c.id());
        JPanel textos = Componentes.columna();
        textos.add(Estilo.etiqueta(c.descripcion().isBlank() ? "(sin descripción)" : c.descripcion(), Font.BOLD, 15f, Estilo.TEXTO));
        textos.add(Estilo.etiqueta(c.fecha().format(DIA_MES).replace(".", "") + (f != null ? " · con factura" : ""),
                Font.PLAIN, 13f, Estilo.TEXTO_SUAVE));
        JComponent fila;
        if (f != null) {   // con factura: un clic la muestra
            Estilo.BotonPlano b = new Estilo.BotonPlano(null, null, null, Estilo.TEXTO, 16);
            b.setFondoHover(Estilo.FILA_HOVER);
            b.setToolTipText(f.resumen());
            b.getAccessibleContext().setAccessibleName(c.descripcion() + ", ver factura");
            b.addActionListener(e -> EditorFactura.ver(this, f, c.monto()));
            fila = b;
        } else {
            fila = new JPanel();
            fila.setOpaque(false);
        }
        fila.setLayout(new BorderLayout(10, 0));
        fila.setBorder(new EmptyBorder(8, 6, 8, 6));
        fila.add(textos, BorderLayout.CENTER);
        JPanel monto = new JPanel(new GridBagLayout());
        monto.setOpaque(false);
        monto.add(Estilo.etiqueta(Formato.dinero(c.monto()), Font.BOLD, 15f, Estilo.TEXTO));
        fila.add(monto, BorderLayout.EAST);
        JPanel contenedor = new JPanel(new BorderLayout());
        contenedor.setOpaque(false);
        contenedor.setBorder(new MatteBorder(0, 0, 1, 0, Estilo.LINEA));
        contenedor.add(fila);
        contenedor.setAlignmentX(LEFT_ALIGNMENT);
        contenedor.setMaximumSize(new Dimension(Integer.MAX_VALUE, contenedor.getPreferredSize().height));
        return contenedor;
    }

    private static int centavos(double v) {
        return (int) Math.round(v * 100);
    }

    /** Redondea hacia arriba al centavo: la cuota recomendada redondeada hacia abajo dejaría un mes más por centavos. */
    private static int centavosArriba(double v) {
        return (int) Math.ceil(v * 100 - 1e-6);
    }

    // ---------- Piezas dibujadas ----------

    /** Una tarjeta de crédito dibujada: nombre, saldo y cuánto del cupo está usado. Clic la elige; doble clic muestra sus gastos. */
    private final class Ficha extends JButton {
        private final Tarjeta tarjeta;
        private final Color color;

        Ficha(Tarjeta tarjeta, Color color) {
            this.tarjeta = tarjeta;
            this.color = color;
            setPreferredSize(new Dimension(300, 172));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Doble clic para ver el detalle de sus gastos");
            getAccessibleContext().setAccessibleName(tarjeta.getNombre() + ", saldo " + Formato.dinero(tarjeta.getSaldo())
                    + (tarjeta.getId().equals(elegida) ? ", elegida" : ""));
            addActionListener(e -> elegir(tarjeta));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 2) mostrarGastos();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            boolean activa = tarjeta.getId().equals(elegida);
            if (activa || isFocusOwner()) {
                g2.setColor(activa ? Estilo.NARANJA : new Color(0x6A9BEF));
                g2.setStroke(new BasicStroke(3f));
                g2.draw(new RoundRectangle2D.Float(1.5f, 1.5f, w - 3f, h - 3f, 28, 28));
            }
            Color fondo = getModel().isRollover() ? color.brighter() : color;
            g2.setColor(fondo);
            g2.fill(new RoundRectangle2D.Float(6, 6, w - 12, h - 12, 20, 20));

            int x = 24;
            g2.setColor(Color.WHITE);
            g2.setFont(Estilo.fuente(Font.BOLD, 17f));
            g2.drawString(tarjeta.getNombre(), x, 42);
            // ícono de tarjeta arriba a la derecha
            g2.setStroke(new BasicStroke(1.6f));
            g2.draw(new RoundRectangle2D.Float(w - 58, 26, 32, 22, 6, 6));
            g2.drawLine(w - 58, 34, w - 26, 34);

            g2.setColor(new Color(255, 255, 255, 200));
            g2.setFont(Estilo.fuente(Font.PLAIN, 13f));
            g2.drawString("Saldo", x, 72);
            g2.setColor(Color.WHITE);
            g2.setFont(Estilo.fuente(Font.BOLD, 28f));
            g2.drawString(Formato.dinero(tarjeta.getSaldo()), x, 104);

            int barraY = 120, barraW = w - 48;
            g2.setColor(new Color(255, 255, 255, 70));
            g2.fill(new RoundRectangle2D.Float(x, barraY, barraW, 8, 8, 8));
            double uso = Math.min(1, tarjeta.usoCupoPct() / 100);
            g2.setColor(Color.WHITE);
            if (uso > 0) g2.fill(new RoundRectangle2D.Float(x, barraY, (float) Math.max(8, barraW * uso), 8, 8, 8));

            g2.setFont(Estilo.fuente(Font.PLAIN, 12f));
            g2.setColor(new Color(255, 255, 255, 220));
            String izq = String.format("%.0f %% del cupo usado", tarjeta.usoCupoPct());
            String der = "Cupo " + Formato.dinero(tarjeta.getCupo());
            g2.drawString(izq, x, 146);
            g2.drawString(der, w - 24 - g2.getFontMetrics().stringWidth(der), 146);
            g2.dispose();
        }
    }

    /** Control deslizante plano: pista gris, parte recorrida en azul y botón redondo. */
    private static final class DeslizadorUI extends BasicSliderUI {
        DeslizadorUI(JSlider s) { super(s); }

        @Override protected Dimension getThumbSize() { return new Dimension(22, 22); }

        @Override
        public void paintTrack(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int y = trackRect.y + trackRect.height / 2 - 4;
            g2.setColor(Estilo.PISTA_BARRA);
            g2.fill(new RoundRectangle2D.Float(trackRect.x, y, trackRect.width, 8, 8, 8));
            g2.setColor(slider.isEnabled() ? Estilo.AZUL : Estilo.TEXTO_SUAVE);
            int hasta = thumbRect.x + thumbRect.width / 2 - trackRect.x;
            g2.fill(new RoundRectangle2D.Float(trackRect.x, y, Math.max(8, hasta), 8, 8, 8));
            g2.dispose();
        }

        @Override
        public void paintThumb(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Ellipse2D c = new Ellipse2D.Float(thumbRect.x + 1, thumbRect.y + 1, thumbRect.width - 2, thumbRect.height - 2);
            g2.setColor(Color.WHITE);
            g2.fill(c);
            g2.setColor(slider.isEnabled() ? Estilo.AZUL : Estilo.TEXTO_SUAVE);
            g2.setStroke(new BasicStroke(4f));
            g2.draw(c);
            g2.dispose();
        }

        @Override
        public void paintFocus(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0x6A9BEF));
            g2.setStroke(new BasicStroke(2f));
            g2.draw(new Ellipse2D.Float(thumbRect.x - 3, thumbRect.y - 3, thumbRect.width + 6, thumbRect.height + 6));
            g2.dispose();
        }
    }
}
