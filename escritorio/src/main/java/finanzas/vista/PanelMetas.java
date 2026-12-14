package finanzas.vista;

import finanzas.datos.DatosFinanzas;
import finanzas.modelo.Meta;
import finanzas.util.Formato;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;

/** Metas de ahorro: crear, abonar y ver el progreso, cada meta en su propia tarjeta. */
public class PanelMetas extends PanelBase {
    private static final Color VERDE = new Color(0x2F7D4F);

    private final JPanel tarjetas = new JPanel(new GridLayout(0, 3, 16, 16));

    public PanelMetas(DatosFinanzas datos, Runnable alCambiarDatos) {
        super(datos, alCambiarDatos);

        JTextField nombre = Componentes.campo(16);
        JTextField objetivo = Componentes.campo(8);
        Estilo.BotonPlano crear = Componentes.primario("Crear meta", Estilo.iconoMas());
        crear.addActionListener(e -> crear(nombre, objetivo));
        objetivo.addActionListener(e -> crear(nombre, objetivo));
        JPanel form = Componentes.filaAjustable(14, 12);
        form.add(Componentes.conEtiqueta("¿Para qué ahorras?", nombre));
        form.add(Componentes.conEtiqueta("Objetivo", objetivo));
        form.add(Componentes.conEtiqueta(" ", crear));

        tarjetas.setOpaque(false);
        JPanel contenido = new JPanel(new BorderLayout(0, 20));
        contenido.setOpaque(false);
        contenido.add(Componentes.seccion("Nueva meta", form), BorderLayout.NORTH);
        contenido.add(tarjetas, BorderLayout.CENTER);

        add(Componentes.encabezado("Metas de ahorro", "Ponte un objetivo y abona cada vez que ahorres"), BorderLayout.NORTH);
        add(Componentes.desplazable(contenido), BorderLayout.CENTER);
    }

    private void crear(JTextField nombre, JTextField objetivo) {
        try {
            datos.agregarMeta(new Meta(Formato.limpiar(nombre.getText()), Formato.parsear(objetivo.getText()), 0));
        } catch (Exception ex) {
            Dialogos.aviso(this, "Revisa los datos: el nombre es obligatorio y el objetivo debe ser un número mayor que 0.");
            return;
        }
        nombre.setText("");
        objetivo.setText("");
        alCambiarDatos.run();
    }

    private void abonar(Meta meta) {
        String texto = Dialogos.pedir(this, "¿Cuánto vas a abonar a «" + meta.getNombre() + "»?");
        if (texto == null) return;
        try {
            meta.abonar(LocalDate.now(), Formato.parsear(texto));
        } catch (Exception ex) {
            Dialogos.aviso(this, "Monto inválido");
            return;
        }
        alCambiarDatos.run();
    }

    private void eliminar(Meta meta) {
        if (!Dialogos.confirmarBorrado(this, "Eliminar meta", "¿Eliminar la meta «" + meta.getNombre()
                + "»?", "Eliminar meta")) return;
        datos.eliminarMeta(meta);
        alCambiarDatos.run();
    }

    @Override
    public void refrescar() {
        tarjetas.removeAll();
        for (Meta m : datos.getMetas()) tarjetas.add(tarjetaMeta(m));
        if (datos.getMetas().isEmpty()) {
            JLabel vacio = Estilo.etiqueta("Aún no tienes metas. Crea la primera arriba.", Font.PLAIN, 14f, Estilo.TEXTO_SUAVE);
            vacio.setBorder(BorderFactory.createEmptyBorder(8, 4, 0, 0));
            tarjetas.add(vacio);
        }
        revalidate();
        repaint();
    }

    private JComponent tarjetaMeta(Meta m) {
        boolean cumplida = m.getAhorrado() >= m.getObjetivo();
        JPanel col = Componentes.columna();
        JPanel titulo = new JPanel(new BorderLayout(8, 0));
        titulo.setOpaque(false);
        titulo.add(Estilo.etiqueta(m.getNombre(), Font.BOLD, 17f, Estilo.TEXTO), BorderLayout.CENTER);
        titulo.add(Componentes.pildora(String.format("%.0f %%", m.progreso()),
                cumplida ? new Color(0xDCF0E4) : Estilo.ETIQUETA, cumplida ? VERDE : Estilo.AZUL), BorderLayout.EAST);
        titulo.setAlignmentX(LEFT_ALIGNMENT);
        col.add(titulo);
        col.add(Box.createVerticalStrut(14));
        JLabel ahorrado = Estilo.etiqueta(Formato.dinero(m.getAhorrado()), Font.BOLD, 24f, cumplida ? VERDE : Estilo.TEXTO);
        col.add(ahorrado);
        col.add(Estilo.etiqueta("de " + Formato.dinero(m.getObjetivo()), Font.PLAIN, 13f, Estilo.TEXTO_SUAVE));
        col.add(Box.createVerticalStrut(12));
        Estilo.Barra barra = new Estilo.Barra(Estilo.PISTA_BARRA, cumplida ? VERDE : Estilo.AZUL);
        barra.setValor(m.progreso() / 100, cumplida ? VERDE : Estilo.AZUL);
        barra.setAlignmentX(LEFT_ALIGNMENT);
        barra.setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
        col.add(barra);
        col.add(Box.createVerticalStrut(8));
        col.add(Estilo.etiqueta(cumplida ? "¡Meta cumplida!" : "Te faltan " + Formato.dinero(m.getObjetivo() - m.getAhorrado()),
                Font.PLAIN, 13f, cumplida ? VERDE : Estilo.TEXTO_SUAVE));
        col.add(Box.createVerticalStrut(14));

        Estilo.BotonPlano abonar = Componentes.secundario("Abonar");
        abonar.addActionListener(e -> abonar(m));
        Estilo.BotonPlano eliminar = Componentes.enlace("Eliminar", true);
        eliminar.addActionListener(e -> eliminar(m));
        JPanel acciones = new JPanel(new BorderLayout());
        acciones.setOpaque(false);
        acciones.add(abonar, BorderLayout.WEST);
        acciones.add(eliminar, BorderLayout.EAST);
        acciones.setAlignmentX(LEFT_ALIGNMENT);
        col.add(acciones);

        Estilo.Caja caja = Estilo.tarjeta(new BorderLayout());
        caja.add(col, BorderLayout.NORTH);
        return caja;
    }
}
