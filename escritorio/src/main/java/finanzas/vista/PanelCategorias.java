package finanzas.vista;

import finanzas.datos.DatosFinanzas;
import finanzas.modelo.Categoria;
import finanzas.modelo.Tipo;
import finanzas.util.Formato;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;

/** Administración de categorías de ingresos y gastos, en dos listas. */
public class PanelCategorias extends PanelBase {
    private final JPanel listaGastos = Componentes.columna();
    private final JPanel listaIngresos = Componentes.columna();
    private Tipo tipoNuevo = Tipo.GASTO;

    public PanelCategorias(DatosFinanzas datos, Runnable alCambiarDatos) {
        super(datos, alCambiarDatos);

        Componentes.Segmentado tipo = new Componentes.Segmentado(new String[]{"Gasto", "Ingreso"},
                i -> tipoNuevo = i == 0 ? Tipo.GASTO : Tipo.INGRESO);
        JTextField nombre = Componentes.campo(18);
        Estilo.BotonPlano agregar = Componentes.primario("Añadir categoría", Estilo.iconoMas());
        agregar.addActionListener(e -> agregar(tipoNuevo, nombre));
        nombre.addActionListener(e -> agregar(tipoNuevo, nombre));
        JPanel form = Componentes.filaAjustable(14, 12);
        form.add(Componentes.conEtiqueta("Tipo", tipo));
        form.add(Componentes.conEtiqueta("Nombre", nombre));
        form.add(Componentes.conEtiqueta(" ", agregar));

        JPanel listas = new JPanel(new GridLayout(1, 2, 16, 0));
        listas.setOpaque(false);
        listas.add(alinearArriba(Componentes.seccion("Gastos", listaGastos)));
        listas.add(alinearArriba(Componentes.seccion("Ingresos", listaIngresos)));

        JPanel contenido = new JPanel(new BorderLayout(0, 20));
        contenido.setOpaque(false);
        contenido.add(Componentes.seccion("Nueva categoría", form), BorderLayout.NORTH);
        contenido.add(listas, BorderLayout.CENTER);

        add(Componentes.encabezado("Categorías", "Las categorías aparecen en la lista al registrar un movimiento"),
                BorderLayout.NORTH);
        add(Componentes.desplazable(contenido), BorderLayout.CENTER);
    }

    private static JPanel alinearArriba(JComponent c) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(c, BorderLayout.NORTH);
        return p;
    }

    private void agregar(Tipo tipo, JTextField campoNombre) {
        String nombre = Formato.limpiar(campoNombre.getText());
        if (nombre.isBlank()) {
            Dialogos.aviso(this, "Escribe un nombre para la categoría.");
            return;
        }
        if (!datos.agregarCategoria(new Categoria(tipo, nombre))) {
            Dialogos.aviso(this, "Esa categoría ya existe.");
            return;
        }
        campoNombre.setText("");
        alCambiarDatos.run();
    }

    private void quitar(Categoria c) {
        long usos = datos.usosDeCategoria(c);
        String mensaje = "¿Quitar la categoría «" + c.nombre() + "»?"
                + (usos > 0 ? "\nTiene " + usos + " movimiento(s) registrado(s); se conservan con su categoría." : "");
        if (Dialogos.confirmarBorrado(this, "Quitar categoría", mensaje, "Quitar")) {
            datos.eliminarCategoria(c);
            alCambiarDatos.run();
        }
    }

    @Override
    public void refrescar() {
        listaGastos.removeAll();
        listaIngresos.removeAll();
        for (Categoria c : datos.getCategorias())
            (c.tipo() == Tipo.GASTO ? listaGastos : listaIngresos).add(fila(c));
        for (JPanel lista : new JPanel[]{listaGastos, listaIngresos})
            if (lista.getComponentCount() == 0)
                lista.add(Estilo.etiqueta("Sin categorías.", Font.PLAIN, 14f, Estilo.TEXTO_SUAVE));
        revalidate();
        repaint();
    }

    private JComponent fila(Categoria c) {
        long usos = datos.usosDeCategoria(c);
        JPanel textos = Componentes.columna();
        textos.add(Estilo.etiqueta(c.nombre(), Font.BOLD, 15f, Estilo.TEXTO));
        textos.add(Estilo.etiqueta(usos == 0 ? "Sin movimientos" : usos + (usos == 1 ? " movimiento" : " movimientos"),
                Font.PLAIN, 13f, Estilo.TEXTO_SUAVE));
        JPanel centro = new JPanel(new GridBagLayout());
        centro.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.anchor = GridBagConstraints.WEST;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        centro.add(textos, g);

        Estilo.BotonPlano quitar = Componentes.enlace("Quitar", true);
        quitar.getAccessibleContext().setAccessibleName("Quitar la categoría " + c.nombre());
        quitar.addActionListener(e -> quitar(c));
        JPanel der = new JPanel(new GridBagLayout());
        der.setOpaque(false);
        der.add(quitar);

        JPanel fila = new JPanel(new BorderLayout(12, 0));
        fila.setOpaque(false);
        fila.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 0, Estilo.LINEA), new EmptyBorder(8, 0, 8, 0)));
        JPanel ini = new JPanel(new GridBagLayout());
        ini.setOpaque(false);
        ini.add(new Estilo.Inicial(c.nombre()));
        fila.add(ini, BorderLayout.WEST);
        fila.add(centro, BorderLayout.CENTER);
        fila.add(der, BorderLayout.EAST);
        fila.setAlignmentX(LEFT_ALIGNMENT);
        fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, fila.getPreferredSize().height));
        return fila;
    }
}
