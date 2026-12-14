package finanzas.datos;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Copia de todos los datos en un único archivo .zip (los mismos CSV que usa {@link AlmacenCsv}).
 * Sirve para pasar los datos entre el celular y el computador, y para los respaldos automáticos
 * que se guardan antes de cada importación.
 */
public final class CopiaDatos {
    /** Cuántos respaldos automáticos se conservan; los más viejos se borran. */
    private static final int MAX_RESPALDOS = 10;
    private static final DateTimeFormatter FORMATO_NOMBRE = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    private CopiaDatos() {}

    /** Escribe todos los datos como .zip en 'salida' (no la cierra). */
    public static void exportar(DatosFinanzas datos, OutputStream salida) throws IOException {
        Path temporal = Files.createTempDirectory("finanzas-exportar");
        try {
            new AlmacenCsv(temporal).guardar(datos);
            ZipOutputStream zip = new ZipOutputStream(salida);
            for (String nombre : AlmacenCsv.ARCHIVOS) {
                zip.putNextEntry(new ZipEntry(nombre));
                zip.write(Files.readAllBytes(temporal.resolve(nombre)));
                zip.closeEntry();
            }
            zip.finish();
        } finally {
            borrar(temporal);
        }
    }

    /**
     * Lee una copia .zip. Solo se toman los archivos de datos conocidos; el resto del contenido se ignora.
     *
     * @throws IOException si el archivo no es una copia de Mis Finanzas
     */
    public static DatosFinanzas importar(InputStream entrada) throws IOException {
        Path temporal = Files.createTempDirectory("finanzas-importar");
        try {
            int encontrados = 0;
            ZipInputStream zip = new ZipInputStream(entrada);
            for (ZipEntry e = zip.getNextEntry(); e != null; e = zip.getNextEntry()) {
                if (e.isDirectory() || !AlmacenCsv.ARCHIVOS.contains(e.getName())) continue;
                Files.write(temporal.resolve(e.getName()), leerTodo(zip));
                encontrados++;
            }
            if (encontrados == 0) throw new IOException("El archivo no es una copia de Mis Finanzas.");
            DatosFinanzas datos = new DatosFinanzas();
            new AlmacenCsv(temporal).cargar(datos);
            return datos;
        } catch (IllegalArgumentException e) {   // zip con nombres o formato no válidos
            throw new IOException("El archivo no es una copia válida de Mis Finanzas.", e);
        } finally {
            borrar(temporal);
        }
    }

    /** Guarda un respaldo de 'datos' en la carpeta indicada y borra los más viejos. */
    public static Path guardarRespaldo(DatosFinanzas datos, Path carpeta) throws IOException {
        Files.createDirectories(carpeta);
        Path archivo = carpeta.resolve("respaldo-" + LocalDateTime.now().format(FORMATO_NOMBRE) + ".zip");
        try (OutputStream salida = Files.newOutputStream(archivo)) {
            exportar(datos, salida);
        }
        List<Path> todos = respaldos(carpeta);
        for (int i = 0; i < todos.size() - MAX_RESPALDOS; i++) Files.deleteIfExists(todos.get(i));
        return archivo;
    }

    /** El respaldo más reciente de la carpeta, o null si no hay ninguno. */
    public static Path ultimoRespaldo(Path carpeta) throws IOException {
        List<Path> todos = respaldos(carpeta);
        return todos.isEmpty() ? null : todos.get(todos.size() - 1);
    }

    public static DatosFinanzas leer(Path archivo) throws IOException {
        try (InputStream entrada = Files.newInputStream(archivo)) {
            return importar(entrada);
        }
    }

    /** Respaldos de la carpeta, del más viejo al más nuevo (el nombre lleva la fecha y la hora). */
    private static List<Path> respaldos(Path carpeta) throws IOException {
        List<Path> lista = new ArrayList<>();
        if (!Files.isDirectory(carpeta)) return lista;
        try (DirectoryStream<Path> archivos = Files.newDirectoryStream(carpeta, "respaldo-*.zip")) {
            for (Path p : archivos) lista.add(p);
        }
        Collections.sort(lista);
        return lista;
    }

    private static byte[] leerTodo(InputStream entrada) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] bufer = new byte[8192];
        for (int n = entrada.read(bufer); n != -1; n = entrada.read(bufer)) bytes.write(bufer, 0, n);
        return bytes.toByteArray();
    }

    private static void borrar(Path carpeta) throws IOException {
        try (DirectoryStream<Path> archivos = Files.newDirectoryStream(carpeta)) {
            for (Path p : archivos) Files.deleteIfExists(p);
        }
        Files.deleteIfExists(carpeta);
    }
}
