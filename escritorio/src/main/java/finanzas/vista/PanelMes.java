package finanzas.vista;

import finanzas.datos.DatosFinanzas;
import finanzas.modelo.Estimado;
import finanzas.servicio.EstimadorHistorico;
import finanzas.servicio.ResumenMensual;
import finanzas.util.Formato;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Optional;

/** Vista de un mes: estimados, avance real vs. estimado y detalle día a día. */
public class PanelMes extends PanelBase {
    private static final int COL_GASTO_DISPONIBLE = 6;
    private static final Color HOY = new Color(0xFFF5CD);

    private YearMonth mesVista = YearMonth.now();
    private final JLabel mesLbl = Estilo.etiqueta(" ", Font.BOLD, 16f, Estilo.TEXTO);
    private final JTextField estIngresos = Componentes.campo(8);
    private final JTextField estGastos = Componentes.campo(8);
    private final JComboBox<Integer> mesesPromedioCb = Componentes.estilizar(new JComboBox<>(new Integer[]{3, 6, 12}));

    private final JLabel ingresosLbl = Componentes.valorGrande(Estilo.INGRESO);
    private final JLabel gastosLbl = Componentes.valorGrande(Estilo.GASTO);
    private final JLabel balanceLbl = Componentes.valorGrande(Estilo.TEXTO);
    private final JLabel ritmoLbl = Componentes.valorGrande(Estilo.TEXTO);
    private final JLabel notaIngresos = Componentes.nota();
    private final JLabel notaGastos = Componentes.nota();
    private final JLabel notaBalance = Componentes.nota();
    private final JLabel notaRitmo = Componentes.nota();
    private final Estilo.Barra barraIngresos = new Estilo.Barra(Estilo.PISTA_BARRA, Estilo.INGRESO);
    private final Estilo.Barra barraGastos = new Estilo.Barra(Estilo.PISTA_BARRA, Estilo.AZUL);

    private final DefaultTableModel modeloDias = Tablas.soloLectura("Día", "Ingresos", "Gastos",
            "Ingresos acum.", "Gastos acum.", "Ingreso por recibir", "Gasto disponible");
    private final JTable tablaDias = new JTable(modeloDias);

    public PanelMes(DatosFinanzas datos, Runnable alCambiarDatos) {
        super(datos, alCambiarDatos);
        Componentes.estilizar(tablaDias);
        tablaDias.setDefaultRenderer(Object.class, new RenderizadorDias());

        JPanel arriba = new JPanel(new BorderLayout(0, 20));
        arriba.setOpaque(false);
        arriba.add(Componentes.encabezado("Mes y estimados",
                "Cuánto piensas ganar y gastar en el mes, y cómo vas día a día", crearNavegacion()), BorderLayout.NORTH);
        JPanel medio = new JPanel(new BorderLayout(0, 20));
        medio.setOpaque(false);
        medio.add(Componentes.filaIgual(16,
                Componentes.total("Ingresos del mes", ingresosLbl, barraIngresos, notaIngresos),
                Componentes.total("Gastos del mes", gastosLbl, barraGastos, notaGastos),
                Componentes.total("Balance del mes", balanceLbl, notaBalance),
                Componentes.total("Gasto por día", ritmoLbl, notaRitmo)), BorderLayout.NORTH);
        medio.add(Componentes.seccion("Estimado del mes", crearFormularioEstimado()), BorderLayout.CENTER);
        arriba.add(medio, BorderLayout.CENTER);
        JScrollPane scroll = Componentes.enTarjeta(tablaDias);
        scroll.setPreferredSize(new Dimension(400, 260));
        JPanel contenido = new JPanel(new BorderLayout(0, 20));
        contenido.setOpaque(false);
        contenido.add(arriba, BorderLayout.NORTH);
        contenido.add(Componentes.seccion("Día a día", scroll), BorderLayout.CENTER);
        add(Componentes.desplazable(contenido, true), BorderLayout.CENTER);
        cargarEstimadoEnCampos();
    }

    // ---------- Construcción de la interfaz ----------

    private JComponent crearNavegacion() {
        Estilo.BotonPlano anterior = Componentes.secundario("");
        anterior.setIcon(Componentes.chevron(true));
        anterior.getAccessibleContext().setAccessibleName("Mes anterior");
        anterior.setPreferredSize(new Dimension(40, 40));
        anterior.setBorder(BorderFactory.createEmptyBorder());
        Estilo.BotonPlano siguiente = Componentes.secundario("");
        siguiente.setIcon(Componentes.chevron(false));
        siguiente.getAccessibleContext().setAccessibleName("Mes siguiente");
        siguiente.setPreferredSize(new Dimension(40, 40));
        siguiente.setBorder(BorderFactory.createEmptyBorder());
        Estilo.BotonPlano actual = Componentes.secundario("Mes actual");
        anterior.addActionListener(e -> cambiarMes(mesVista.minusMonths(1)));
        siguiente.addActionListener(e -> cambiarMes(mesVista.plusMonths(1)));
        actual.addActionListener(e -> cambiarMes(YearMonth.now()));

        mesLbl.setHorizontalAlignment(SwingConstants.CENTER);
        mesLbl.setPreferredSize(new Dimension(150, 40));
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        p.setOpaque(false);
        p.add(anterior);
        p.add(mesLbl);
        p.add(siguiente);
        p.add(actual);
        return p;
    }

    private JPanel crearFormularioEstimado() {
        Estilo.BotonPlano guardar = Componentes.primario("Guardar estimado", null);
        guardar.addActionListener(e -> guardarEstimado());
        estGastos.addActionListener(e -> guardarEstimado());

        mesesPromedioCb.setSelectedItem(6);
        mesesPromedioCb.setPrototypeDisplayValue(12);
        Estilo.BotonPlano sugerir = Componentes.secundario("Sugerir según mi historial");
        sugerir.addActionListener(e -> sugerirEstimado());

        JPanel fila = Componentes.filaAjustable(14, 12);
        fila.add(Componentes.conEtiqueta("Ingresos estimados", estIngresos));
        fila.add(Componentes.conEtiqueta("Gastos estimados", estGastos));
        fila.add(Componentes.conEtiqueta(" ", guardar));
        fila.add(Componentes.conEtiqueta("Meses a promediar", mesesPromedioCb));
        fila.add(Componentes.conEtiqueta(" ", sugerir));
        return fila;
    }

    // ---------- Acciones ----------

    private void cambiarMes(YearMonth nuevo) {
        mesVista = nuevo;
        cargarEstimadoEnCampos();
        refrescar();
    }

    private void cargarEstimadoEnCampos() {
        Optional<Estimado> e = datos.getEstimado(mesVista);
        estIngresos.setText(e.map(x -> String.format("%.2f", x.ingresos())).orElse(""));
        estGastos.setText(e.map(x -> String.format("%.2f", x.gastos())).orElse(""));
    }

    private void guardarEstimado() {
        double ingresos, gastos;
        try {
            ingresos = estIngresos.getText().isBlank() ? 0 : Formato.parsear(estIngresos.getText());
            gastos = estGastos.getText().isBlank() ? 0 : Formato.parsear(estGastos.getText());
            if (ingresos < 0 || gastos < 0) throw new IllegalArgumentException();
        } catch (Exception ex) {
            Dialogos.aviso(this, "Escribe valores numéricos válidos (0 o mayores).");
            return;
        }
        if (ingresos == 0 && gastos == 0) datos.quitarEstimado(mesVista);
        else datos.setEstimado(mesVista, new Estimado(ingresos, gastos));
        alCambiarDatos.run();
    }

    private void sugerirEstimado() {
        int n = (Integer) mesesPromedioCb.getSelectedItem();
        Optional<EstimadorHistorico.Sugerencia> resultado =
                EstimadorHistorico.sugerir(datos.getMovimientos(), mesVista, n);
        if (resultado.isEmpty()) {
            Dialogos.info(this, "Sin historial", "Aún no hay meses anteriores a " + mesVista
                    + " con movimientos registrados.\nRegistra al menos un mes para poder calcular un promedio.");
            return;
        }
        EstimadorHistorico.Sugerencia s = resultado.get();
        estIngresos.setText(String.format("%.2f", s.promedioIngresos()));
        estGastos.setText(String.format("%.2f", s.promedioGastos()));
        Dialogos.texto(this, "Estimado sugerido para " + mesVista, s.explicacion(mesVista, n),
                new Font(Font.MONOSPACED, Font.PLAIN, 13), new Dimension(620, 300));
    }

    // ---------- Actualización de la vista ----------

    @Override
    public void refrescar() {
        String nombreMes = mesVista.getMonth().getDisplayName(TextStyle.FULL_STANDALONE, Formato.ES);
        mesLbl.setText(Character.toUpperCase(nombreMes.charAt(0)) + nombreMes.substring(1) + " " + mesVista.getYear());

        Optional<Estimado> estimado = datos.getEstimado(mesVista);
        double estIng = estimado.map(Estimado::ingresos).orElse(0.0);
        double estGas = estimado.map(Estimado::gastos).orElse(0.0);
        ResumenMensual resumen = ResumenMensual.de(datos.getMovimientos(), mesVista);

        modeloDias.setRowCount(0);
        double acIng = 0, acGas = 0;
        for (int d = 1; d <= resumen.dias(); d++) {
            double ing = resumen.ingresosDia(d), gas = resumen.gastosDia(d);
            acIng += ing;
            acGas += gas;
            String dia = String.format("%02d %s", d, mesVista.atDay(d).getDayOfWeek().getDisplayName(TextStyle.SHORT, Formato.ES));
            modeloDias.addRow(new Object[]{dia,
                    ing == 0 ? "" : Formato.dinero(ing),
                    gas == 0 ? "" : Formato.dinero(gas),
                    Formato.dinero(acIng), Formato.dinero(acGas),
                    estimado.isEmpty() ? "—" : Formato.dinero(estIng - acIng),
                    estimado.isEmpty() ? "—" : Formato.dinero(estGas - acGas)});
        }

        ingresosLbl.setText(Formato.dinero(acIng));
        gastosLbl.setText(Formato.dinero(acGas));
        avance(barraIngresos, notaIngresos, acIng, estIng, Estilo.INGRESO, false);
        avance(barraGastos, notaGastos, acGas, estGas, Estilo.AZUL, true);

        balanceLbl.setText(Formato.dinero(acIng - acGas));
        balanceLbl.setForeground(acIng - acGas >= 0 ? Estilo.TEXTO : new Color(0xB42318));
        notaBalance.setText(estimado.isPresent() ? "Estimado: " + Formato.dinero(estIng - estGas) : "Sin estimado guardado");

        if (mesVista.equals(YearMonth.now())) {
            double ritmo = acGas / LocalDate.now().getDayOfMonth();
            ritmoLbl.setText(Formato.dinero(ritmo));
            notaRitmo.setText("<html>A este ritmo cierras el mes<br>con " + Formato.dinero(ritmo * resumen.dias())
                    + " en gastos</html>");
        } else {
            ritmoLbl.setText(Formato.dinero(acGas / resumen.dias()));
            notaRitmo.setText("Promedio del mes");
        }
    }

    /** Barra de real vs. estimado; en gastos se pone naranja desde el 90 %. */
    private static void avance(Estilo.Barra barra, JLabel nota, double real, double estimado, Color color, boolean esGasto) {
        if (estimado > 0) {
            int pct = (int) Math.round(real / estimado * 100);
            barra.setValor(real / estimado, esGasto && pct >= 90 ? Estilo.ALERTA : color);
            barra.setVisible(true);
            nota.setText(pct + " % de " + Formato.dinero(estimado));
        } else {
            barra.setVisible(false);
            nota.setText("Sin estimado para este mes");
        }
    }

    /** Alinea números a la derecha, pinta en rojo el gasto disponible negativo y resalta el día de hoy. */
    private class RenderizadorDias extends Componentes.Celda {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object valor, boolean seleccionada,
                                                       boolean foco, int fila, int columna) {
            Component c = super.getTableCellRendererComponent(t, valor, seleccionada, foco, fila, columna);
            setHorizontalAlignment(columna == 0 ? LEFT : RIGHT);
            if (!seleccionada) {
                String texto = valor == null ? "" : valor.toString();
                c.setForeground(columna == COL_GASTO_DISPONIBLE && texto.startsWith("-") ? new Color(0xB42318) : Estilo.TEXTO);
                boolean esHoy = mesVista.equals(YearMonth.now()) && fila + 1 == LocalDate.now().getDayOfMonth();
                c.setBackground(esHoy ? HOY : Estilo.BLANCO);
            }
            return c;
        }
    }
}
