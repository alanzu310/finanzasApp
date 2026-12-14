package finanzas.vista;

import finanzas.datos.AlmacenCsv;
import finanzas.datos.CopiaDatos;
import finanzas.datos.DatosFinanzas;
import finanzas.servicio.CombinadorDatos;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Dimension;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Ventana principal: arma las pestañas y coordina el guardado y la actualización de todos los paneles.
 */
public class VentanaPrincipal extends JFrame {
    private final DatosFinanzas datos;
    private final AlmacenCsv almacen;
    private final List<PanelBase> paneles = new ArrayList<>();

    public VentanaPrincipal(DatosFinanzas datos, AlmacenCsv almacen) {
        super("Mis Finanzas");
        this.datos = datos;
        this.almacen = almacen;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1000, 680);
        setMinimumSize(new Dimension(980, 600));
        setLocationRelativeTo(null);

        Runnable alCambiarDatos = this::guardarYRefrescar;
        JTabbedPane pestanas = new JTabbedPane();
        agregarPestana(pestanas, "Movimientos", new PanelMovimientos(datos, alCambiarDatos));
        agregarPestana(pestanas, "Mes y estimados", new PanelMes(datos, alCambiarDatos));
        agregarPestana(pestanas, "Resumen", new PanelResumen(datos, alCambiarDatos));
        agregarPestana(pestanas, "Metas de ahorro", new PanelMetas(datos, alCambiarDatos));
        agregarPestana(pestanas, "Tarjetas de crédito", new PanelTarjetas(datos, alCambiarDatos));
        agregarPestana(pestanas, "Categorías", new PanelCategorias(datos, alCambiarDatos));
        add(pestanas);
        setJMenuBar(crearMenu());

        refrescarTodo();
    }

    private JMenuBar crearMenu() {
        JMenuItem exportar = new JMenuItem("Exportar copia de mis datos…");
        JMenuItem importar = new JMenuItem("Importar copia (por ejemplo, del celular)…");
        JMenuItem deshacer = new JMenuItem("Deshacer la última importación");
        exportar.addActionListener(e -> exportarCopia());
        importar.addActionListener(e -> importarCopia());
        deshacer.addActionListener(e -> deshacerImportacion());
        JMenu menu = new JMenu("Datos");
        menu.add(exportar);
        menu.add(importar);
        menu.addSeparator();
        menu.add(deshacer);
        JMenuBar barra = new JMenuBar();
        barra.add(menu);
        return barra;
    }

    private void agregarPestana(JTabbedPane pestanas, String titulo, PanelBase panel) {
        pestanas.addTab(titulo, panel);
        paneles.add(panel);
    }

    private void refrescarTodo() {
        paneles.forEach(PanelBase::refrescar);
    }

    // ---------- Copias para pasar los datos entre equipos ----------

    private Path carpetaRespaldos() { return almacen.getDirectorio().resolve("respaldos"); }

    private JFileChooser selectorZip() {
        JFileChooser selector = new JFileChooser();
        selector.setFileFilter(new FileNameExtensionFilter("Copia de Mis Finanzas (*.zip)", "zip"));
        return selector;
    }

    private void exportarCopia() {
        JFileChooser selector = selectorZip();
        selector.setSelectedFile(new File("mis-finanzas-" + LocalDate.now() + ".zip"));
        if (selector.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File archivo = selector.getSelectedFile();
        if (!archivo.getName().toLowerCase().endsWith(".zip")) archivo = new File(archivo.getPath() + ".zip");
        try (OutputStream salida = Files.newOutputStream(archivo.toPath())) {
            CopiaDatos.exportar(datos, salida);
        } catch (IOException e) {
            Dialogos.aviso(this, "No se pudo exportar: " + e.getMessage());
            return;
        }
        Dialogos.info(this, "Copia exportada", "Se guardó la copia en:\n" + archivo
                + "\n\nPásala al otro equipo (correo, Drive, cable…) y ábrela con «Datos → Importar copia».");
    }

    private void importarCopia() {
        JFileChooser selector = selectorZip();
        if (selector.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        DatosFinanzas importados;
        try (InputStream entrada = Files.newInputStream(selector.getSelectedFile().toPath())) {
            importados = CopiaDatos.importar(entrada);
        } catch (IOException e) {
            Dialogos.aviso(this, "No se pudo leer la copia: " + e.getMessage());
            return;
        }
        String[] opciones = {"Combinar con mis datos", "Reemplazar todo", "Cancelar"};
        int eleccion = JOptionPane.showOptionDialog(this,
                "¿Qué quieres hacer con los datos de la copia?\n\n"
                        + "• Combinar: agrega lo que no tengas aquí y conserva todo lo que ya tienes.\n"
                        + "• Reemplazar todo: tus datos actuales quedan iguales a los de la copia.\n\n"
                        + "En los dos casos se guarda antes un respaldo de tus datos actuales\n"
                        + "y puedes volver atrás con «Datos → Deshacer la última importación».",
                "Importar copia", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, opciones, opciones[0]);
        if (eleccion != 0 && eleccion != 1) return;
        try {
            CopiaDatos.guardarRespaldo(datos, carpetaRespaldos());
        } catch (IOException e) {
            Dialogos.aviso(this, "No se importó nada porque no se pudo guardar el respaldo: " + e.getMessage());
            return;
        }
        String mensaje;
        if (eleccion == 0) {
            mensaje = CombinadorDatos.combinar(datos, importados).descripcion();
        } else {
            datos.reemplazarCon(importados);
            mensaje = "Tus datos se reemplazaron por los de la copia.";
        }
        guardarYRefrescar();
        Dialogos.info(this, "Importación terminada", mensaje);
    }

    private void deshacerImportacion() {
        Path respaldo;
        DatosFinanzas anteriores;
        try {
            respaldo = CopiaDatos.ultimoRespaldo(carpetaRespaldos());
            if (respaldo == null) {
                Dialogos.info(this, "Deshacer importación", "No hay importaciones que deshacer.");
                return;
            }
            anteriores = CopiaDatos.leer(respaldo);
        } catch (IOException e) {
            Dialogos.aviso(this, "No se pudo leer el respaldo: " + e.getMessage());
            return;
        }
        if (!Dialogos.confirmar(this, "Deshacer importación",
                "Tus datos volverán a como estaban antes de la última importación.\n"
                        + "Lo que hayas registrado después de importar también se perderá. ¿Continuar?")) return;
        datos.reemplazarCon(anteriores);
        guardarYRefrescar();
        try {
            Files.deleteIfExists(respaldo);   // así, si se repite, se deshace la importación anterior
        } catch (IOException ignorado) {
            // si no se puede borrar, no pasa nada: solo quedará disponible otra vez
        }
        Dialogos.info(this, "Deshacer importación", "Listo: tus datos volvieron a como estaban antes de importar.");
    }

    /** Se ejecuta cada vez que un panel modifica los datos. */
    private void guardarYRefrescar() {
        try {
            almacen.guardar(datos);
        } catch (IOException e) {
            Dialogos.aviso(this, "No se pudo guardar: " + e.getMessage());
        }
        refrescarTodo();
    }
}
