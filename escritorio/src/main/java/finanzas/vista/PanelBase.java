package finanzas.vista;

import finanzas.datos.DatosFinanzas;

import javax.swing.*;
import java.awt.BorderLayout;

/**
 * Base de todas las secciones.
 * Cada panel recibe los datos y una acción 'alCambiarDatos' que debe ejecutar cuando modifica algo:
 * esa acción guarda en disco y le pide a todos los paneles que se redibujen.
 */
public abstract class PanelBase extends JPanel {
    protected final DatosFinanzas datos;
    protected final Runnable alCambiarDatos;

    protected PanelBase(DatosFinanzas datos, Runnable alCambiarDatos) {
        super(new BorderLayout(0, 20));
        this.datos = datos;
        this.alCambiarDatos = alCambiarDatos;
        setBackground(Estilo.FONDO);
        setBorder(BorderFactory.createEmptyBorder(28, 36, 24, 36));
    }

    /** Vuelve a mostrar los datos actuales. */
    public abstract void refrescar();
}
