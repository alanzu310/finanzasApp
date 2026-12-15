package finanzas.vista;

import finanzas.datos.AlmacenCsv;
import finanzas.datos.CopiaDatos;
import finanzas.datos.DatosFinanzas;
import finanzas.servicio.CombinadorDatos;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ventana principal: arma el menú lateral con las secciones y coordina el guardado y la actualización de todos los paneles.
 */
public class VentanaPrincipal extends JFrame {
    private final DatosFinanzas datos;
    private final AlmacenCsv almacen;
    private final List<PanelBase> paneles = new ArrayList<>();
    private final CardLayout tarjetas = new CardLayout();
    private final JPanel vistas = new JPanel(tarjetas);
    private final JPanel menu = new JPanel();
    private final Map<String, Estilo.BotonPlano> botonesMenu = new LinkedHashMap<>();

    public VentanaPrincipal(DatosFinanzas datos, AlmacenCsv almacen) {
        super("Mis Finanzas");
        this.datos = datos;
        this.almacen = almacen;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1200, 760);
        setMinimumSize(new Dimension(980, 600));
        List<java.awt.Image> logos = Estilo.logos();
        if (!logos.isEmpty()) {
            setIconImages(logos);   // ícono de la ventana y de la barra de tareas
            if (java.awt.Taskbar.isTaskbarSupported()
                    && java.awt.Taskbar.getTaskbar().isSupported(java.awt.Taskbar.Feature.ICON_IMAGE)) {
                java.awt.Taskbar.getTaskbar().setIconImage(logos.get(logos.size() - 1));   // Dock de macOS
            }
        }
        setLocationRelativeTo(null);

        Runnable alCambiarDatos = this::guardarYRefrescar;
        PanelMovimientos movimientos = new PanelMovimientos(datos, alCambiarDatos);
        PanelInicio inicio = new PanelInicio(datos, alCambiarDatos,
                () -> { mostrar("Movimientos"); movimientos.prepararGasto(); },
                () -> mostrar("Movimientos"));

        crearMenuLateral();
        agregarVista("Inicio", Estilo.iconoInicio(), inicio);
        agregarVista("Movimientos", Estilo.iconoMovimientos(), movimientos);
        agregarVista("Mes y estimados", Estilo.iconoMes(), new PanelMes(datos, alCambiarDatos));
        agregarVista("Resumen", Estilo.iconoResumen(), new PanelResumen(datos, alCambiarDatos));
        agregarVista("Metas de ahorro", Estilo.iconoMetas(), new PanelMetas(datos, alCambiarDatos));
        agregarVista("Tarjetas de crédito", Estilo.iconoTarjetas(), new PanelTarjetas(datos, alCambiarDatos));
        agregarVista("Categorías", Estilo.iconoCategorias(), new PanelCategorias(datos, alCambiarDatos));
        agregarAccionesDeDatos();

        add(menu, BorderLayout.WEST);
        add(vistas, BorderLayout.CENTER);
        mostrar("Inicio");
        refrescarTodo();
        // Al abrir, el foco va al contenido (no a un botón del menú, que mostraría su recuadro de foco)
        vistas.setFocusable(true);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowOpened(java.awt.event.WindowEvent e) { vistas.requestFocusInWindow(); }
        });
    }

    // ---------- Menú lateral ----------

    private void crearMenuLateral() {
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(Estilo.AZUL);
        menu.setBorder(BorderFactory.createEmptyBorder(28, 16, 20, 16));
        menu.setPreferredSize(new Dimension(220, 0));
        JLabel nombre = Estilo.etiqueta("Mis Finanzas", Font.BOLD, 20f, Color.WHITE);
        nombre.setIcon(Estilo.logo(34));
        nombre.setIconTextGap(10);
        nombre.setBorder(BorderFactory.createEmptyBorder(0, 6, 24, 0));
        menu.add(nombre);
    }

    private Estilo.BotonPlano botonMenu(String texto, Icon icono, float tamano) {
        Estilo.BotonPlano b = new Estilo.BotonPlano(texto, icono, null, Estilo.AZUL_CLARO_TEXTO, 20);
        b.setFont(Estilo.fuente(Font.PLAIN, tamano));
        b.setFondoHover(new Color(255, 255, 255, 22));
        b.setBorder(BorderFactory.createEmptyBorder(11, 12, 11, 12));
        b.setAlignmentX(LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, b.getPreferredSize().height));
        return b;
    }

    /** Agrega una sección: su botón en el menú y su panel. */
    private void agregarVista(String nombre, Icon icono, PanelBase panel) {
        Estilo.BotonPlano b = botonMenu(nombre, icono, 14f);
        b.addActionListener(e -> mostrar(nombre));
        botonesMenu.put(nombre, b);
        menu.add(b);
        menu.add(Box.createVerticalStrut(4));
        paneles.add(panel);
        vistas.add(panel, nombre);
    }

    private void agregarAccionesDeDatos() {
        menu.add(Box.createVerticalGlue());
        JSeparator linea = new JSeparator();
        linea.setForeground(new Color(255, 255, 255, 60));
        linea.setBackground(Estilo.AZUL);
        linea.setMaximumSize(new Dimension(Integer.MAX_VALUE, 2));
        linea.setAlignmentX(LEFT_ALIGNMENT);
        menu.add(linea);
        menu.add(Box.createVerticalStrut(10));
        Estilo.BotonPlano exportar = botonMenu("Exportar copia", null, 13f);
        Estilo.BotonPlano importar = botonMenu("Importar copia", null, 13f);
        Estilo.BotonPlano deshacer = botonMenu("Recuperar respaldo", null, 13f);
        Estilo.BotonPlano borrar = botonMenu("Borrar todos los datos", null, 13f);
        borrar.setForeground(new Color(0xFCA5A5));
        borrar.setFondoHover(new Color(0xB4, 0x23, 0x18, 90));
        exportar.setToolTipText("Guarda un .zip con tus datos para pasarlos al celular u otro equipo");
        importar.setToolTipText("Abre una copia (por ejemplo, del celular) para combinarla o reemplazar tus datos");
        deshacer.setToolTipText("Vuelve a como estaban tus datos antes de la última importación o borrado");
        borrar.setToolTipText("Elimina todos tus datos de este equipo (antes se guarda un respaldo)");
        exportar.addActionListener(e -> exportarCopia());
        importar.addActionListener(e -> importarCopia());
        deshacer.addActionListener(e -> deshacerImportacion());
        borrar.addActionListener(e -> borrarTodo());
        menu.add(exportar);
        menu.add(importar);
        menu.add(deshacer);
        menu.add(Box.createVerticalStrut(6));
        menu.add(borrar);
    }

    /** Muestra una sección y marca su botón como activo. */
    private void mostrar(String nombre) {
        tarjetas.show(vistas, nombre);
        botonesMenu.forEach((n, b) -> {
            boolean activo = n.equals(nombre);
            b.setFondo(activo ? new Color(255, 255, 255, 36) : null);
            b.setForeground(activo ? Color.WHITE : Estilo.AZUL_CLARO_TEXTO);
            b.setFont(Estilo.fuente(activo ? Font.BOLD : Font.PLAIN, 14f));
            b.getAccessibleContext().setAccessibleDescription(activo ? "Sección actual" : null);
        });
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
                + "\n\nPásala al otro equipo (correo, Drive, cable…) y ábrela con «Importar copia» (en el celular, menú ⋮).");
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
        int eleccion = Dialogos.elegir(this, "Importar copia",
                "¿Qué quieres hacer con los datos de la copia?\n\n"
                        + "• Combinar: agrega lo que no tengas aquí y conserva todo lo que ya tienes.\n"
                        + "• Reemplazar todo: tus datos actuales quedan iguales a los de la copia.\n\n"
                        + "En los dos casos se guarda antes un respaldo de tus datos actuales "
                        + "y puedes volver atrás con «Recuperar respaldo» (al pie del menú lateral).",
                "Combinar con mis datos", "Reemplazar todo");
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
                Dialogos.info(this, "Recuperar respaldo",
                        "No hay respaldos. Se guarda uno automáticamente antes de importar una copia o de borrar todos los datos.");
                return;
            }
            anteriores = CopiaDatos.leer(respaldo);
        } catch (IOException e) {
            Dialogos.aviso(this, "No se pudo leer el respaldo: " + e.getMessage());
            return;
        }
        if (!Dialogos.confirmar(this, "Recuperar respaldo",
                "Tus datos volverán a como estaban antes de la última importación o borrado.\n"
                        + "Lo que hayas registrado después también se perderá. ¿Continuar?")) return;
        datos.reemplazarCon(anteriores);
        guardarYRefrescar();
        try {
            Files.deleteIfExists(respaldo);   // así, si se repite, se recupera el respaldo anterior
        } catch (IOException ignorado) {
            // si no se puede borrar, no pasa nada: solo quedará disponible otra vez
        }
        Dialogos.info(this, "Recuperar respaldo", "Listo: tus datos volvieron a como estaban en el respaldo.");
    }

    private void borrarTodo() {
        if (!Dialogos.confirmarEscribiendo(this, "Borrar todos los datos",
                "Se eliminarán de este equipo todos tus movimientos, facturas, estimados, metas de ahorro y "
                        + "tarjetas de crédito. Las categorías vuelven a las de por defecto.\n\n"
                        + "Antes se guarda un respaldo, así que puedes recuperarlos con «Recuperar respaldo». "
                        + "Los datos del celular no se tocan.",
                "BORRAR", "Borrar todo")) return;
        try {
            CopiaDatos.guardarRespaldo(datos, carpetaRespaldos());
        } catch (IOException e) {
            Dialogos.aviso(this, "No se borró nada porque no se pudo guardar el respaldo: " + e.getMessage());
            return;
        }
        datos.borrarTodo();
        guardarYRefrescar();
        mostrar("Inicio");
        Dialogos.info(this, "Datos borrados",
                "Se borraron todos tus datos. Si fue un error, usa «Recuperar respaldo» al pie del menú lateral.");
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
