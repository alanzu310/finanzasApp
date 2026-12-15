# Mis Finanzas

Aplicación para gestionar finanzas personales, en Java: **escritorio** (Swing) y **móvil** (Android).

Permite registrar ingresos y gastos con categorías propias, buscar por mes y día, definir estimados mensuales
(con sugerencia a partir del historial), llevar metas de ahorro y analizar tarjetas de crédito
(pago mínimo, recomendado y simulación de intereses). Cada gasto o compra con tarjeta puede llevar su **factura**
(número, comercio y detalle de productos; el monto se calcula como la suma del detalle).

| Carpeta | Contenido | Cómo abrirlo |
|---|---|---|
| [`escritorio/`](escritorio/) | Versión de escritorio (Java 17+, Swing, sin dependencias) | VS Code, o instalarla con `escritorio\empaquetado\instalar-windows.bat` |
| [`android/`](android/) | Versión móvil (Android 8.0+) | Android Studio → *Open* |

Cada carpeta tiene su propio `README.md` con instrucciones de compilación y ejecución.

## Estructura de código

Ambas versiones comparten la misma arquitectura por capas y la misma lógica de negocio:

```
modelo/     Datos (Movimiento, Categoria, Meta, Tarjeta, CompraTarjeta, Operacion, Factura, ...)
datos/      Estado en memoria, almacenamiento en CSV y copias .zip para pasar datos entre equipos
servicio/   Cálculos (tarjetas, estimados, resúmenes) y combinación de datos, sin interfaz gráfica
util/       Formato y conversión
vista/      Interfaz (Swing en escritorio; fragmentos en Android)
```

> El núcleo (`modelo`, `datos`, `servicio`, `util`) está duplicado en ambas carpetas:
> el de Android está adaptado a Java 8. Las dos copias se prueban con las mismas pruebas.

## Pasar los datos entre el celular y el computador

Las dos versiones guardan sus datos por separado. Para pasarlos de una a otra se usa una **copia** (un archivo `.zip`):

1. En el equipo de origen: **Exportar copia de mis datos** (en el computador, al pie del menú lateral; en el celular, menú ⋮).
2. Pasa el archivo al otro equipo (correo, Google Drive, WhatsApp, cable…).
3. En el otro equipo: **Importar copia** y elige qué hacer:
   - **Combinar con mis datos** (recomendado): agrega lo que falta y **no borra nada** de lo que ya tienes.
     Cada registro tiene un id único, así que importar la misma copia dos veces no duplica nada; lo que se
     eliminó en un equipo también se elimina en el otro; las facturas viajan con su gasto; las compras, pagos
     y abonos nuevos actualizan el saldo de la tarjeta o lo ahorrado en la meta. Las tarjetas y metas con el
     mismo nombre se consideran la misma.
   - **Reemplazar todo**: los datos quedan exactamente iguales a los de la copia.

Antes de importar se guarda automáticamente un respaldo (se conservan los 10 últimos) y
**Recuperar respaldo** («Recuperar el último respaldo» en el celular) vuelve a como estaban los datos.

### Borrar todos los datos
En el computador, **Borrar todos los datos** está al pie del menú lateral; en el celular, en el menú ⋮.
Pide escribir BORRAR para confirmar, guarda antes un respaldo (se recupera con «Recuperar respaldo»)
y deja solo las categorías por defecto. Solo borra los datos del equipo donde lo usas.

Limitaciones: si una misma tarjeta o meta ya tenía saldos distintos en cada equipo antes de usar esta función,
se conserva el del equipo que importa; si un mes tiene estimado en los dos equipos, se conserva el del que importa;
y quitar una categoría no se pasa al otro equipo.

## Datos

Cada versión guarda sus datos en archivos CSV locales. Los datos del usuario nunca se incluyen en este repositorio.
