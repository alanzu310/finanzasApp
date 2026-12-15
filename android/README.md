# Mis Finanzas — versión Android

Misma lógica que la versión de escritorio (paquetes `modelo`, `datos`, `servicio`, `util`), con una interfaz nueva
hecha con Android (fragmentos + RecyclerView) en el paquete `finanzas.movil`.

## Abrir en Android Studio
1. *File → Open* y elige esta carpeta (`MisFinanzasAndroid`).
2. Espera a que Gradle sincronice (descarga las dependencias la primera vez; necesita internet).
3. Elige un emulador o conecta tu teléfono (depuración USB) y pulsa **Run ▶**.

Requiere Android 8.0 (API 26) o superior, por el uso de `java.time`.

## Estructura
```
app/src/main/java/finanzas/
├── modelo/ datos/ servicio/ util/   Núcleo (igual que en escritorio, adaptado a Java 8)
└── movil/
    ├── MainActivity                 Pestañas deslizables
    ├── FinanzasViewModel            Mantiene los datos y los guarda en CSV
    └── ui/                          Una pantalla (Fragment) por pestaña + utilidades
app/src/main/res/                    Diseños XML, tema y textos
pruebas/PruebasLogica.java           Pruebas del núcleo (se ejecutan en el PC, sin Android)
```

## Cómo se usa en el teléfono
- Botón **+**: agrega un movimiento, meta, tarjeta o categoría. En un gasto (y en una compra con tarjeta),
  **Factura y detalle** permite anotar el número de factura, el comercio y los productos; el monto es la suma.
- **Tocar** un gasto: ver su factura.
- **Mantener pulsado** un elemento: eliminarlo.
- **Tocar** una meta: abonar. **Tocar** una tarjeta: ver análisis y registrar pagos o compras
  (un pago se anota también como gasto del mes).
- **Tocar** una tarjeta → **Ver gastos**: detalle de las compras (cada compra lleva descripción y monto).
- En «Mes y estimados», el botón «Estimado del mes» permite escribir o sugerir el estimado.
- Menú ⋮: **Exportar copia**, **Importar copia** (combinar o reemplazar), **Recuperar el último respaldo** y **Borrar todos los datos**
  (pide escribir BORRAR), para pasar los datos al computador y viceversa. Ver el README principal.

## Ícono
El logo de la app está en `app/src/main/res/mipmap-*`: un ícono adaptable (`mipmap-anydpi-v26`, logo sobre
fondo negro `ic_launcher_background`) que el teléfono recorta en círculo, cuadrado o gota según su estilo, y
las versiones PNG `ic_launcher` / `ic_launcher_round` para lanzadores que no usan íconos adaptables.

## Datos
Se guardan en el almacenamiento interno privado de la app (`files/finanzas/*.csv`).
Para pasarlos a la versión de escritorio (o traerlos de ella) se usa el menú ⋮ → Exportar / Importar copia.

## Crear el APK
*Build → Build Bundle(s) / APK(s) → Build APK(s)*.
