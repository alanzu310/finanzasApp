package finanzas.vista;

import finanzas.datos.DatosFinanzas;
import finanzas.servicio.ResumenFinanciero;
import finanzas.util.Formato;

import javax.swing.*;
import java.awt.*;
import java.util.Map;

/** Totales generales, tasa de ahorro y gastos por categoría. */
public class PanelResumen extends PanelBase {
    private final JLabel ingresos = Componentes.valorGrande(Estilo.INGRESO);
    private final JLabel gastos = Componentes.valorGrande(Estilo.GASTO);
    private final JLabel balance = Componentes.valorGrande(Estilo.TEXTO);
    private final JLabel tasa = Componentes.valorGrande(Estilo.TEXTO);
    private final JLabel notaTasa = Componentes.nota();
    private final Estilo.Barra barraTasa = new Estilo.Barra(Estilo.PISTA_BARRA, Estilo.AZUL);
    private final JPanel categorias = Componentes.columna();

    public PanelResumen(DatosFinanzas datos, Runnable alCambiarDatos) {
        super(datos, alCambiarDatos);
        JPanel contenido = new JPanel(new BorderLayout(0, 20));
        contenido.setOpaque(false);
        contenido.add(Componentes.filaIgual(16,
                Componentes.total("Ingresos totales", ingresos),
                Componentes.total("Gastos totales", gastos),
                Componentes.total("Balance", balance),
                Componentes.total("Tasa de ahorro", tasa, barraTasa, notaTasa)), BorderLayout.NORTH);
        contenido.add(Componentes.seccion("Gastos por categoría", categorias), BorderLayout.CENTER);

        add(Componentes.encabezado("Resumen", "Totales de todos tus movimientos registrados"), BorderLayout.NORTH);
        add(Componentes.desplazable(contenido), BorderLayout.CENTER);
    }

    @Override
    public void refrescar() {
        ResumenFinanciero r = ResumenFinanciero.de(datos);
        ingresos.setText(Formato.dinero(r.ingresos()));
        gastos.setText(Formato.dinero(r.gastos()));
        balance.setText(Formato.dinero(r.balance()));
        balance.setForeground(r.balance() >= 0 ? Estilo.TEXTO : new Color(0xB42318));
        if (r.tieneTasaAhorro()) {
            tasa.setText(String.format("%.1f %%", r.tasaAhorro()));
            barraTasa.setValor(r.tasaAhorro() / 100, r.tasaAhorro() < 10 ? Estilo.ALERTA : Estilo.AZUL);
            barraTasa.setVisible(true);
            notaTasa.setText("de tus ingresos no se gastó");
        } else {
            tasa.setText("—");
            barraTasa.setVisible(false);
            notaTasa.setText("Se calcula cuando hay ingresos");
        }

        categorias.removeAll();
        double mayor = r.gastosPorCategoria().values().stream().mapToDouble(Double::doubleValue).max().orElse(1);
        for (Map.Entry<String, Double> e : r.gastosPorCategoria().entrySet()) {
            double pct = r.gastos() > 0 ? e.getValue() / r.gastos() * 100 : 0;
            categorias.add(filaCategoria(e.getKey(), e.getValue(), pct, e.getValue() / mayor));
            categorias.add(Box.createVerticalStrut(16));
        }
        if (r.gastosPorCategoria().isEmpty())
            categorias.add(Estilo.etiqueta("Aún no hay gastos registrados.", Font.PLAIN, 14f, Estilo.TEXTO_SUAVE));
        revalidate();
        repaint();
    }

    private static JPanel filaCategoria(String nombre, double monto, double porcentaje, double fraccion) {
        JPanel textos = new JPanel(new BorderLayout(12, 0));
        textos.setOpaque(false);
        JPanel izquierda = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        izquierda.setOpaque(false);
        izquierda.add(new Estilo.Inicial(nombre));
        izquierda.add(Estilo.etiqueta(nombre, Font.BOLD, 15f, Estilo.TEXTO));
        textos.add(izquierda, BorderLayout.CENTER);
        JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 10));
        derecha.setOpaque(false);
        derecha.add(Estilo.etiqueta(String.format("%.1f %%", porcentaje), Font.PLAIN, 14f, Estilo.TEXTO_SUAVE));
        derecha.add(Estilo.etiqueta(Formato.dinero(monto), Font.BOLD, 15f, Estilo.TEXTO));
        textos.add(derecha, BorderLayout.EAST);

        Estilo.Barra barra = new Estilo.Barra(Estilo.PISTA_CATEGORIA, Estilo.NARANJA);
        barra.setValor(fraccion, Estilo.NARANJA);
        JPanel conMargen = new JPanel(new BorderLayout());
        conMargen.setOpaque(false);
        conMargen.setBorder(BorderFactory.createEmptyBorder(0, 60, 0, 0));
        conMargen.add(barra);

        JPanel fila = new JPanel(new BorderLayout(0, 4));
        fila.setOpaque(false);
        fila.add(textos, BorderLayout.NORTH);
        fila.add(conMargen, BorderLayout.CENTER);
        fila.setAlignmentX(LEFT_ALIGNMENT);
        fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, fila.getPreferredSize().height));
        return fila;
    }
}
