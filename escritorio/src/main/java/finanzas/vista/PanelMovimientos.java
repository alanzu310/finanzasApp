package finanzas.vista;

import finanzas.datos.DatosFinanzas;
import finanzas.modelo.Factura;
import finanzas.modelo.Movimiento;
import finanzas.modelo.Tipo;
import finanzas.util.Formato;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Registro de ingresos y gastos, con búsqueda por mes y día. */
public class PanelMovimientos extends PanelBase {
    private static final String TODOS = "Todos";

    private final DefaultTableModel modelo =
            Tablas.soloLectura("Fecha", "Tipo", "Categoría", "Descripción", "Monto", "Factura");
    private final JTable tabla = new JTable(modelo);
    private final JComboBox<Tipo> tipoCb = new JComboBox<>(Tipo.values());
    private final JComboBox<String> categoriaCb = new JComboBox<>();
    private final JComboBox<String> filtroMes = new JComboBox<>();
    private final JComboBox<String> filtroDia = new JComboBox<>();
    private static final int COL_MONTO = 4;
    private final JLabel totalesLbl = new JLabel();
    /** Movimientos que se ven ahora en la tabla (fila i de la tabla = visibles.get(i)). */
    private final List<Movimiento> visibles = new ArrayList<>();
    /** true mientras se modifican los combos por código, para que sus listeners no reaccionen. */
    private boolean actualizando = false;
    /** Campo donde empieza a escribir quien llega desde «Registrar gasto» del inicio. */
    private JTextField campoDetalle;

    public PanelMovimientos(DatosFinanzas datos, Runnable alCambiarDatos) {
        super(datos, alCambiarDatos);
        Componentes.estilizar(tabla);
        tabla.getColumnModel().getColumn(COL_MONTO).setCellRenderer(new Componentes.CeldaMonto());
        tabla.getColumnModel().getColumn(0).setPreferredWidth(90);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(70);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(200);
        tabla.getColumnModel().getColumn(5).setPreferredWidth(200);
        tabla.setToolTipText("Doble clic en un gasto para ver su factura y el detalle de lo que compraste");
        tabla.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int fila = tabla.rowAtPoint(e.getPoint());
                if (e.getClickCount() == 2 && fila >= 0 && fila < visibles.size()) {
                    Movimiento m = visibles.get(fila);
                    EditorFactura.ver(PanelMovimientos.this, datos.getFactura(m.id()), m.monto());
                }
            }
        });

        JPanel arriba = new JPanel(new BorderLayout(0, 20));
        arriba.setOpaque(false);
        arriba.add(Componentes.encabezado("Movimientos", "Registra tus ingresos y gastos y búscalos por mes o por día"),
                BorderLayout.NORTH);
        arriba.add(Componentes.seccion("Nuevo movimiento", crearFormulario()), BorderLayout.CENTER);
        // Si la ventana es baja, todo se desplaza y la tabla conserva una altura mínima
        JPanel contenido = new JPanel(new BorderLayout(0, 20));
        contenido.setOpaque(false);
        contenido.add(arriba, BorderLayout.NORTH);
        contenido.add(crearHistorial(), BorderLayout.CENTER);
        add(Componentes.desplazable(contenido, true), BorderLayout.CENTER);
    }

    /** Deja el formulario listo para escribir un gasto (lo usa el botón «Registrar gasto» del inicio). */
    public void prepararGasto() {
        tipoCb.setSelectedItem(Tipo.GASTO);
        campoDetalle.requestFocusInWindow();
    }

    // ---------- Construcción de la interfaz ----------

    /** Formulario en una fila que pasa a la siguiente línea si la ventana es angosta. */
    private JPanel crearFormulario() {
        JTextField fecha = Componentes.campo(8);
        fecha.setText(LocalDate.now().toString());
        fecha.setToolTipText("Formato AAAA-MM-DD");
        JTextField detalle = Componentes.campo(14);
        campoDetalle = detalle;
        JTextField monto = Componentes.campo(7);
        EditorFactura.Boton factura = new EditorFactura.Boton(monto);
        Estilo.BotonPlano agregar = Componentes.primario("Agregar", Estilo.iconoMas());
        Componentes.estilizar(categoriaCb);
        categoriaCb.setPrototypeDisplayValue("Pago de tarjeta  ");

        // El tipo se elige con dos botones; tipoCb guarda la elección y avisa a quien la necesite
        tipoCb.setSelectedItem(Tipo.GASTO);
        Componentes.Segmentado tipo = new Componentes.Segmentado(new String[]{"Gasto", "Ingreso"},
                i -> tipoCb.setSelectedItem(i == 0 ? Tipo.GASTO : Tipo.INGRESO));

        JPanel form = Componentes.filaAjustable(14, 12);
        form.add(Componentes.conEtiqueta("Tipo", tipo));
        form.add(Componentes.conEtiqueta("Fecha", fecha));
        form.add(Componentes.conEtiqueta("Categoría", categoriaCb));
        form.add(Componentes.conEtiqueta("Detalle", detalle));
        form.add(Componentes.conEtiqueta("Monto", monto));
        form.add(Componentes.conEtiqueta(" ", factura));
        form.add(Componentes.conEtiqueta(" ", agregar));
        ((FlowLayout) form.getLayout()).setAlignOnBaseline(false);

        tipoCb.addActionListener(e -> {
            recargarCategorias();
            boolean esGasto = tipoCb.getSelectedItem() == Tipo.GASTO;   // la factura es solo para gastos
            tipo.elegir(esGasto ? 0 : 1);
            if (!esGasto) factura.limpiar(monto);
            factura.setEnabled(esGasto);
        });
        factura.setEnabled(tipoCb.getSelectedItem() == Tipo.GASTO);
        agregar.addActionListener(e -> agregarMovimiento(fecha, detalle, monto, factura));
        monto.addActionListener(e -> agregarMovimiento(fecha, detalle, monto, factura));   // Enter en el monto
        return form;
    }

    private JComponent crearHistorial() {
        Componentes.estilizar(filtroMes);
        Componentes.estilizar(filtroDia);
        filtroMes.setPrototypeDisplayValue("2026-12   ");
        filtroDia.setPrototypeDisplayValue("Todos ");
        filtroMes.addItem(TODOS);
        filtroDia.addItem(TODOS);
        for (int d = 1; d <= 31; d++) filtroDia.addItem(String.valueOf(d));
        filtroMes.addActionListener(e -> { if (!actualizando) refrescarTabla(); });
        filtroDia.addActionListener(e -> { if (!actualizando) refrescarTabla(); });

        Estilo.BotonPlano quitar = Componentes.enlace("Quitar filtros", false);
        quitar.addActionListener(e -> {
            actualizando = true;
            filtroMes.setSelectedItem(TODOS);
            filtroDia.setSelectedItem(TODOS);
            actualizando = false;
            refrescarTabla();
        });

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtros.setOpaque(false);
        filtros.add(Estilo.etiqueta("Mes", Font.BOLD, 13f, new Color(0x374151)));
        filtros.add(filtroMes);
        filtros.add(Box.createHorizontalStrut(6));
        filtros.add(Estilo.etiqueta("Día", Font.BOLD, 13f, new Color(0x374151)));
        filtros.add(filtroDia);
        filtros.add(quitar);

        Estilo.BotonPlano eliminar = Componentes.enlace("Eliminar seleccionado", true);
        eliminar.addActionListener(e -> eliminarSeleccionado());
        JPanel abajo = new JPanel(new BorderLayout(12, 0));
        abajo.setOpaque(false);
        abajo.add(eliminar, BorderLayout.WEST);
        abajo.add(totalesLbl, BorderLayout.EAST);

        JPanel cuerpo = new JPanel(new BorderLayout(0, 10));
        cuerpo.setOpaque(false);
        cuerpo.add(filtros, BorderLayout.NORTH);
        JScrollPane scroll = Componentes.enTarjeta(tabla);
        scroll.setPreferredSize(new Dimension(400, 260));
        cuerpo.add(scroll, BorderLayout.CENTER);
        cuerpo.add(abajo, BorderLayout.SOUTH);
        Estilo.Caja caja = Componentes.seccion("Historial", cuerpo);
        caja.setBorder(BorderFactory.createEmptyBorder(22, 22, 14, 22));
        return caja;
    }

    // ---------- Acciones ----------

    private void agregarMovimiento(JTextField fecha, JTextField detalle, JTextField monto, EditorFactura.Boton factura) {
        String categoria = (String) categoriaCb.getSelectedItem();
        if (categoria == null) {
            Dialogos.aviso(this, "Primero añade una categoría de este tipo en la sección «Categorías».");
            return;
        }
        Movimiento nuevo;
        try {
            double valor = Formato.parsear(monto.getText());
            if (valor <= 0) throw new IllegalArgumentException("El monto debe ser mayor que 0");
            nuevo = new Movimiento(LocalDate.parse(fecha.getText().trim()), (Tipo) tipoCb.getSelectedItem(),
                    categoria, Formato.limpiar(detalle.getText()), valor);
        } catch (Exception ex) {
            Dialogos.aviso(this, "Datos inválidos: " + ex.getMessage() + "\n(Fecha en formato AAAA-MM-DD)");
            return;
        }
        datos.agregarMovimiento(nuevo);
        if (nuevo.tipo() == Tipo.GASTO) datos.setFactura(nuevo.id(), factura.getFactura());
        detalle.setText("");
        monto.setText("");
        factura.limpiar(monto);
        alCambiarDatos.run();
    }

    private void eliminarSeleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila >= 0 && fila < visibles.size()) {
            datos.eliminarMovimiento(visibles.get(fila));
            alCambiarDatos.run();
        }
    }

    // ---------- Actualización de la vista ----------

    @Override
    public void refrescar() {
        recargarCategorias();
        actualizarFiltroMeses();
        refrescarTabla();
    }

    private void recargarCategorias() {
        Object seleccion = categoriaCb.getSelectedItem();
        categoriaCb.removeAllItems();
        for (String nombre : datos.categoriasDe((Tipo) tipoCb.getSelectedItem())) categoriaCb.addItem(nombre);
        if (seleccion != null) categoriaCb.setSelectedItem(seleccion);
    }

    private void actualizarFiltroMeses() {
        actualizando = true;
        Object seleccion = filtroMes.getSelectedItem();
        filtroMes.removeAllItems();
        filtroMes.addItem(TODOS);
        datos.getMovimientos().stream().map(m -> YearMonth.from(m.fecha())).distinct()
                .sorted(Comparator.reverseOrder()).forEach(ym -> filtroMes.addItem(ym.toString()));
        if (seleccion != null) filtroMes.setSelectedItem(seleccion);
        actualizando = false;
    }

    private void refrescarTabla() {
        String mesSel = (String) filtroMes.getSelectedItem();
        String diaSel = (String) filtroDia.getSelectedItem();
        boolean porMes = mesSel != null && !mesSel.equals(TODOS);
        boolean porDia = diaSel != null && !diaSel.equals(TODOS);

        visibles.clear();
        for (Movimiento m : datos.getMovimientos()) {
            if (porMes && !YearMonth.from(m.fecha()).toString().equals(mesSel)) continue;
            if (porDia && m.fecha().getDayOfMonth() != Integer.parseInt(diaSel)) continue;
            visibles.add(m);
        }
        visibles.sort(Comparator.comparing(Movimiento::fecha).reversed());

        modelo.setRowCount(0);
        double ingresos = 0, gastos = 0;
        for (Movimiento m : visibles) {
            Factura f = datos.getFactura(m.id());
            boolean ingreso = m.tipo() == Tipo.INGRESO;
            modelo.addRow(new Object[]{m.fecha(), ingreso ? "Ingreso" : "Gasto", m.categoria(), m.descripcion(),
                    (ingreso ? "+" : "−") + Formato.dinero(m.monto()), f == null ? "" : f.resumen()});
            if (m.tipo() == Tipo.INGRESO) ingresos += m.monto(); else gastos += m.monto();
        }
        double balance = ingresos - gastos;
        totalesLbl.setFont(Estilo.fuente(Font.PLAIN, 14f));
        totalesLbl.setForeground(Estilo.TEXTO_SUAVE);
        totalesLbl.setText(String.format("<html>%s<b style='color:#1D4FB8'>Ingresos %s</b> &nbsp;·&nbsp; "
                        + "<b style='color:#A84A0C'>Gastos %s</b> &nbsp;·&nbsp; <b style='color:%s'>Balance %s</b></html>",
                (porMes || porDia) ? "Con el filtro: &nbsp;" : "", Formato.dinero(ingresos), Formato.dinero(gastos),
                balance >= 0 ? "#111827" : "#B42318", Formato.dinero(balance)));
    }
}
