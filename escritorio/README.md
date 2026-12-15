# Mis Finanzas

Aplicación de escritorio (Java 17+, Swing, sin dependencias externas) para gestionar ingresos, gastos,
categorías, estimados mensuales, metas de ahorro y tarjetas de crédito.

Los datos se guardan en archivos CSV dentro de `~/.finanzas/` (en Windows: `C:\Users\TuUsuario\.finanzas\`).
La ventana tiene un menú lateral con las secciones. Al abrirla se ve el **Inicio**: totales del mes elegido,
cuánto llevas gastado del estimado, gastos por categoría y los últimos movimientos (haz clic en un gasto
con factura para desplegar su detalle). Los botones **Exportar copia**, **Importar copia** y
**Recuperar respaldo**, al pie del menú lateral, sirven para pasar los datos al celular y viceversa;
**Borrar todos los datos** elimina todo (pide escribir BORRAR y guarda antes un respaldo).
Todas las secciones comparten el mismo estilo (tarjetas blancas, botones planos, tablas limpias); en
**Tarjetas de crédito** cada tarjeta se dibuja como una tarjeta real y un control deslizante simula cuánto
pagar cada mes (doble clic en una tarjeta muestra el detalle de sus gastos)
(los respaldos automáticos quedan en `~/.finanzas/respaldos/`). Ver el README principal.

## Estructura del proyecto

```
src/main/java/finanzas/
├── Main.java                      Punto de entrada: carga los datos y abre la ventana
├── modelo/                        Qué datos maneja la aplicación (sin lógica de pantalla ni de archivos)
│   ├── Tipo, Movimiento, Categoria, Estimado, Escenario, CompraTarjeta, Operacion
│   ├── Factura, ItemFactura       Factura de un gasto: número, comercio y detalle de productos
│   └── Meta, Tarjeta              Clases con estado y validaciones
├── datos/                         Dónde viven y cómo se guardan los datos
│   ├── DatosFinanzas              Estado en memoria + operaciones (agregar, quitar, consultar)
│   ├── AlmacenCsv                 Lee y escribe los archivos CSV
│   └── CopiaDatos                 Copia .zip para exportar/importar y respaldos automáticos
├── servicio/                      Lógica de negocio (cálculos), sin Swing
│   ├── CalculadoraTarjeta         Pago mínimo, cuota fija, simulación de deuda
│   ├── InformeTarjeta             Texto de análisis de una tarjeta
│   ├── InformeFactura             Texto con el detalle de una factura
│   ├── ServicioTarjetas           Pago de tarjeta: baja el saldo y lo anota como gasto del mes
│   ├── CombinadorDatos            Combina una copia importada con los datos actuales sin borrar nada
│   ├── EstimadorHistorico         Estimado sugerido = promedio de meses anteriores
│   ├── ResumenMensual             Ingresos y gastos por día de un mes
│   ├── ResumenInicio              Lo que muestra el Inicio: totales, estimado, categorías, últimos movimientos
│   └── ResumenFinanciero          Totales, tasa de ahorro, gastos por categoría
├── util/
│   └── Formato                    Conversión y formato de números y textos
└── vista/                         Interfaz gráfica (Swing)
    ├── VentanaPrincipal           Menú lateral y secciones; guarda y refresca al cambiar los datos
    ├── PanelBase                  Clase base de todas las secciones
    ├── PanelInicio                Panel de inicio (resumen del mes)
    ├── PanelMovimientos / PanelMes / PanelResumen / PanelMetas / PanelTarjetas / PanelCategorias
    ├── Estilo                     Colores, letras, tarjetas, barras e íconos dibujados
    ├── Componentes                Piezas comunes: encabezado, secciones, campos, botones, tablas
    └── Dialogos, Tablas, TextosAyuda, EditorFactura
src/test/java/finanzas/
└── PruebasLogica.java             Pruebas de modelo, servicios y almacenamiento (sin librerías)
```

### Cómo fluye la información

1. Un panel (por ejemplo `PanelMovimientos`) modifica `DatosFinanzas`.
2. Ejecuta `alCambiarDatos`, que `VentanaPrincipal` define como: guardar con `AlmacenCsv` y llamar a `refrescar()` en cada panel.
3. Los paneles solo **muestran** datos y reciben acciones del usuario; los cálculos viven en `servicio/`.

Regla de dependencias: `vista` → `servicio` / `datos` → `modelo`. Las capas de abajo no conocen a las de arriba.

## Compilar y ejecutar (PowerShell, desde la carpeta del proyecto)

```powershell
# Compilar
javac -encoding UTF-8 -d out (Get-ChildItem -Recurse src\main\java -Filter *.java).FullName

# Ejecutar (src\main\resources tiene el logo de la ventana)
java -cp "out;src\main\resources" finanzas.Main

# Pruebas
javac -encoding UTF-8 -cp out -d outtest src\test\java\finanzas\PruebasLogica.java
java -cp "out;outtest" finanzas.PruebasLogica
```

En Linux/macOS: `javac -encoding UTF-8 -d out $(find src/main/java -name "*.java")` y
`java -cp out:src/main/resources finanzas.Main` (en el classpath el separador es `:`).

## Visual Studio Code

Abre la carpeta del proyecto con *Archivo → Abrir carpeta*. Con la extensión **Extension Pack for Java**
detecta el proyecto por el `pom.xml`. Abre `Main.java` y pulsa **Run** (o F5).

## Instalar en tu computador (con el logo como ícono)

Necesitas un **JDK 17 o superior** (trae `javac`, `jar` y `jpackage`). El logo está en
`src/main/resources/finanzas/icono/` (ventana y barra de tareas) y en `empaquetado/` (`icono.ico` para
Windows, `icono.png` para Linux).

- **Windows:** doble clic en `empaquetado\instalar-windows.bat`. Compila, crea la aplicación con su ícono
  (`Mis Finanzas.exe`, con Java incluido), la copia a `%LOCALAPPDATA%\Programs\Mis Finanzas` y crea accesos
  directos en el escritorio y en el menú Inicio. No necesita permisos de administrador ni WiX.
- **Linux:** `bash empaquetado/instalar-linux.sh` instala en `~/.local/opt/mis-finanzas` y agrega
  «Mis Finanzas» al menú de aplicaciones.

Para actualizar a una versión nueva, vuelve a ejecutar el mismo script. Tus datos están en `~/.finanzas/`
y no se tocan.

Con Maven instalado, `mvn package` genera `target/MisFinanzas.jar` (incluye el logo).
