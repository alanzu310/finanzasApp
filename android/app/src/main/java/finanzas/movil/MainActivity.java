package finanzas.movil;

import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Path;
import java.time.LocalDate;

import finanzas.datos.CopiaDatos;
import finanzas.datos.DatosFinanzas;
import finanzas.movil.ui.Dialogos;
import finanzas.movil.ui.PaginasAdapter;

/**
 * Única pantalla: pestañas deslizables (Movimientos, Mes, Resumen, Metas, Tarjetas, Categorías).
 * El menú permite exportar e importar una copia de los datos para pasarlos al computador y viceversa.
 */
public class MainActivity extends AppCompatActivity {
    private static final String[] TITULOS = {
            "Movimientos", "Mes y estimados", "Resumen", "Metas", "Tarjetas", "Categorías"};
    private static final int MENU_EXPORTAR = 1, MENU_IMPORTAR = 2, MENU_DESHACER = 3, MENU_BORRAR = 4;

    private FinanzasViewModel vm;

    /** Abre el selector del sistema para elegir dónde guardar la copia (Descargas, Google Drive…). */
    private final ActivityResultLauncher<String> elegirDestino = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/zip"), this::exportarA);

    /** Abre el selector del sistema para elegir la copia a importar. */
    private final ActivityResultLauncher<String[]> elegirCopia = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), this::importarDe);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        vm = new ViewModelProvider(this).get(FinanzasViewModel.class);

        ViewPager2 pager = findViewById(R.id.pager);
        TabLayout tabs = findViewById(R.id.tabs);
        pager.setAdapter(new PaginasAdapter(this));
        new TabLayoutMediator(tabs, pager, (tab, posicion) -> tab.setText(TITULOS[posicion])).attach();

        String aviso = vm.tomarAviso();
        if (aviso != null) {
            Runnable alCerrar = vm.esErrorGrave() ? this::finish : null;
            Dialogos.aviso(this, aviso, alCerrar);
        }
    }

    // ---------- Menú: copias para pasar los datos entre equipos ----------

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(Menu.NONE, MENU_EXPORTAR, Menu.NONE, "Exportar copia de mis datos");
        menu.add(Menu.NONE, MENU_IMPORTAR, Menu.NONE, "Importar copia (por ejemplo, del computador)");
        menu.add(Menu.NONE, MENU_DESHACER, Menu.NONE, "Recuperar el último respaldo");
        menu.add(Menu.NONE, MENU_BORRAR, Menu.NONE, "Borrar todos los datos");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        switch (item.getItemId()) {
            case MENU_EXPORTAR:
                elegirDestino.launch("mis-finanzas-" + LocalDate.now() + ".zip");
                return true;
            case MENU_IMPORTAR:
                elegirCopia.launch(new String[]{"*/*"});   // algunas apps no marcan los .zip como tales
                return true;
            case MENU_DESHACER:
                deshacerImportacion();
                return true;
            case MENU_BORRAR:
                borrarTodo();
                return true;
            default:
                return super.onOptionsItemSelected(item);
        }
    }

    private void exportarA(Uri destino) {
        if (destino == null) return;   // el usuario canceló
        try (OutputStream salida = getContentResolver().openOutputStream(destino)) {
            if (salida == null) throw new IOException("No se pudo abrir el archivo de destino.");
            vm.exportar(salida);
        } catch (IOException e) {
            Dialogos.aviso(this, "No se pudo exportar: " + e.getMessage(), null);
            return;
        }
        Toast.makeText(this, "Copia exportada. Ábrela en el computador con «Datos → Importar copia».",
                Toast.LENGTH_LONG).show();
    }

    private void importarDe(Uri origen) {
        if (origen == null) return;   // el usuario canceló
        final DatosFinanzas importados;
        try (InputStream entrada = getContentResolver().openInputStream(origen)) {
            if (entrada == null) throw new IOException("No se pudo abrir el archivo.");
            importados = CopiaDatos.importar(entrada);
        } catch (IOException e) {
            Dialogos.aviso(this, "No se pudo leer la copia: " + e.getMessage(), null);
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Importar copia")
                .setMessage("¿Qué quieres hacer con los datos de la copia?\n\n"
                        + "• Combinar: agrega lo que no tengas aquí y conserva todo lo que ya tienes.\n"
                        + "• Reemplazar todo: tus datos actuales quedan iguales a los de la copia.\n\n"
                        + "En los dos casos se guarda antes un respaldo de tus datos actuales y puedes volver "
                        + "atrás con «Recuperar el último respaldo».")
                .setPositiveButton("Combinar", (d, w) -> importar(importados, true))
                .setNeutralButton("Reemplazar todo", (d, w) -> importar(importados, false))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void importar(DatosFinanzas importados, boolean combinar) {
        String mensaje;
        try {
            mensaje = vm.importar(importados, combinar);
        } catch (IOException e) {
            Dialogos.aviso(this, "No se importó nada: " + e.getMessage(), null);
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Importación terminada")
                .setMessage(mensaje)
                .setPositiveButton("Aceptar", null)
                .show();
    }

    private void deshacerImportacion() {
        final Path respaldo;
        try {
            respaldo = vm.ultimoRespaldo();
        } catch (IOException e) {
            Dialogos.aviso(this, "No se pudo leer el respaldo: " + e.getMessage(), null);
            return;
        }
        if (respaldo == null) {
            Toast.makeText(this, "No hay respaldos. Se guarda uno antes de importar o de borrar todos los datos.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Recuperar respaldo")
                .setMessage("Tus datos volverán a como estaban antes de la última importación o borrado. "
                        + "Lo que hayas registrado después también se perderá. ¿Continuar?")
                .setPositiveButton("Recuperar", (d, w) -> {
                    try {
                        vm.deshacerImportacion(respaldo);
                        Toast.makeText(this, "Listo: tus datos volvieron a como estaban en el respaldo.",
                                Toast.LENGTH_LONG).show();
                    } catch (IOException e) {
                        Dialogos.aviso(this, "No se pudo deshacer: " + e.getMessage(), null);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** Borra todos los datos del celular; el botón solo se activa al escribir BORRAR. */
    private void borrarTodo() {
        final EditText campo = new EditText(this);
        campo.setSingleLine(true);
        campo.setHint("Escribe BORRAR para confirmar");
        campo.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        FrameLayout marco = new FrameLayout(this);
        int margen = Math.round(20 * getResources().getDisplayMetrics().density);
        marco.setPadding(margen, 0, margen, 0);
        marco.addView(campo);
        final AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle("Borrar todos los datos")
                .setMessage("Se eliminarán de este celular todos tus movimientos, facturas, estimados, metas y "
                        + "tarjetas. Las categorías vuelven a las de por defecto.\n\n"
                        + "Antes se guarda un respaldo: puedes recuperarlo con «Recuperar el último respaldo». "
                        + "Los datos del computador no se tocan.")
                .setView(marco)
                .setPositiveButton("Borrar todo", (d, w) -> {
                    try {
                        vm.borrarTodo();
                        Toast.makeText(this, "Se borraron todos tus datos.", Toast.LENGTH_LONG).show();
                    } catch (IOException e) {
                        Dialogos.aviso(this, "No se borró nada: " + e.getMessage(), null);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .create();
        dialogo.setOnShowListener(d -> {
            dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            campo.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
                @Override public void afterTextChanged(Editable s) {
                    dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                            .setEnabled(s.toString().trim().equalsIgnoreCase("BORRAR"));
                }
            });
        });
        dialogo.show();
    }
}
