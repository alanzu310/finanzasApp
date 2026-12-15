package finanzas;

import finanzas.datos.AlmacenCsv;
import finanzas.datos.CopiaDatos;
import finanzas.datos.DatosFinanzas;
import finanzas.modelo.*;
import finanzas.servicio.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Pruebas de la lógica (sin interfaz gráfica ni librerías externas).
 * Ejecutar:  java -cp out finanzas.PruebasLogica   (termina con código 1 si alguna falla)
 * Si luego migras a Maven, estas comprobaciones se pasan fácilmente a JUnit.
 */
public class PruebasLogica {
    private static int total = 0, fallos = 0;

    private static void verificar(String nombre, boolean ok) {
        total++;
        if (!ok) { fallos++; System.out.println("  FALLA: " + nombre); }
    }

    private static boolean cerca(double a, double b) { return Math.abs(a - b) < 0.01; }

    private static boolean lanza(Runnable r) {
        try { r.run(); return false; } catch (IllegalArgumentException e) { return true; }
    }

    private static Movimiento mov(int anio, int mes, int dia, Tipo t, String cat, double monto) {
        return new Movimiento(LocalDate.of(anio, mes, dia), t, cat, "", monto);
    }

    public static void main(String[] args) throws Exception {
        pruebasTarjeta();
        pruebasEstimador();
        pruebasResumenes();
        pruebasDatosYCategorias();
        pruebasPagoTarjeta();
        pruebasModelo();
        pruebasAlmacen();
        pruebasCopia();
        pruebasCombinar();
        pruebasFacturas();
        pruebasBorrarTodo();
        pruebasInicio();
        System.out.println(total + " comprobaciones, " + fallos + " fallo(s)");
        System.exit(fallos == 0 ? 0 : 1);
    }

    static void pruebasTarjeta() {
        verificar("cuota fija 1000 / 1% / 12 meses = 88.85", cerca(CalculadoraTarjeta.cuotaFija(1000, 0.01, 12), 88.85));
        verificar("cuota fija con tasa 0 = saldo / meses", cerca(CalculadoraTarjeta.cuotaFija(600, 0, 6), 100));
        verificar("cuota fija con saldo 0 = 0", CalculadoraTarjeta.cuotaFija(0, 0.01, 6) == 0);

        double cuota = CalculadoraTarjeta.cuotaFija(1000, 0.01, 12);
        Escenario e = CalculadoraTarjeta.simular("x", 1000, 0.01, s -> cuota);
        verificar("simulación con cuota fija liquida en 12 meses", e.meses() == 12 && !e.truncado());
        verificar("intereses = 12 cuotas - capital", cerca(e.intereses(), 12 * cuota - 1000));

        Tarjeta t = new Tarjeta("Visa", 2000, 16.77, 800, 3, 6);
        verificar("tasa mensual = anual / 12", cerca(t.tasaMensual() * 100, 1.3975));
        verificar("pago mínimo = interés + 3% del saldo", cerca(CalculadoraTarjeta.pagoMinimo(t), 800 * (0.1677 / 12) + 24));
        verificar("uso de cupo 40%", cerca(t.usoCupoPct(), 40));
        verificar("disponible 1200", cerca(t.disponible(), 1200));

        Escenario min = CalculadoraTarjeta.escenarioMinimo(t);
        Escenario rec = CalculadoraTarjeta.escenarioRecomendado(t);
        Escenario tot = CalculadoraTarjeta.escenarioTotal(t);
        verificar("solo mínimo cuesta más intereses que la cuota recomendada", min.intereses() > rec.intereses());
        verificar("pagar el total no genera intereses", tot.intereses() == 0 && tot.totalPagado() == 800);
        verificar("recomendado liquida en el plazo", rec.meses() == 6);

        Tarjeta sinCapital = new Tarjeta("X", 500, 0, 300, 0, 3);
        verificar("con 0% de capital y 0% de tasa la deuda nunca baja (truncado)",
                CalculadoraTarjeta.escenarioMinimo(sinCapital).truncado());

        verificar("informe incluye el nombre y los consejos",
                InformeTarjeta.generar(t).contains("Visa") && InformeTarjeta.generar(t).contains("CONSEJOS"));
        verificar("informe de tarjeta sin saldo",
                InformeTarjeta.generar(new Tarjeta("Vacía", 500, 10, 0, 3, 6)).contains("no tiene saldo"));

        t.registrarCompra(LocalDate.of(2026, 10, 3), "Supermercado", 200);
        verificar("compra suma al saldo", cerca(t.getSaldo(), 1000));
        verificar("la compra queda en el detalle con su descripción",
                t.getCompras().size() == 1 && t.getCompras().get(0).descripcion().equals("Supermercado"));
        verificar("una compra inválida no se anota",
                lanza(() -> t.registrarCompra(LocalDate.now(), "x", 0)) && t.getCompras().size() == 1);
        t.registrarPago(LocalDate.now(), 5000);
        verificar("pago mayor no deja saldo negativo", t.getSaldo() == 0);
    }

    static void pruebasEstimador() {
        List<Movimiento> ms = List.of(
                mov(2026, 7, 5, Tipo.INGRESO, "Sueldo", 1000), mov(2026, 7, 9, Tipo.GASTO, "Comida", 400),
                mov(2026, 8, 5, Tipo.INGRESO, "Sueldo", 1200), mov(2026, 8, 9, Tipo.GASTO, "Comida", 600),
                mov(2026, 10, 1, Tipo.GASTO, "Comida", 999));
        var anteriores = EstimadorHistorico.totalesAnteriores(ms, YearMonth.of(2026, 10));
        verificar("solo cuenta meses anteriores con datos (jul y ago)", anteriores.size() == 2);

        var s = EstimadorHistorico.sugerir(ms, YearMonth.of(2026, 10), 6).orElseThrow();
        verificar("promedio de ingresos = 1100", cerca(s.promedioIngresos(), 1100));
        verificar("promedio de gastos = 500", cerca(s.promedioGastos(), 500));

        var ultimo = EstimadorHistorico.sugerir(ms, YearMonth.of(2026, 10), 1).orElseThrow();
        verificar("con 1 mes usa solo el más reciente (agosto)", cerca(ultimo.promedioGastos(), 600));
        verificar("sin historial devuelve vacío", EstimadorHistorico.sugerir(ms, YearMonth.of(2026, 7), 3).isEmpty());
        verificar("la explicación muestra la fórmula", s.explicacion(YearMonth.of(2026, 10), 6).contains("promedio"));
    }

    static void pruebasResumenes() {
        DatosFinanzas d = new DatosFinanzas();
        d.agregarMovimiento(mov(2026, 10, 1, Tipo.INGRESO, "Sueldo", 1000));
        d.agregarMovimiento(mov(2026, 10, 2, Tipo.GASTO, "Comida", 100));
        d.agregarMovimiento(mov(2026, 10, 2, Tipo.GASTO, "Comida", 50));
        d.agregarMovimiento(mov(2026, 10, 3, Tipo.GASTO, "Ocio", 250));
        d.agregarMovimiento(mov(2026, 9, 30, Tipo.GASTO, "Ocio", 999));

        ResumenMensual r = ResumenMensual.de(d.getMovimientos(), YearMonth.of(2026, 10));
        verificar("gastos del día 2 = 150", cerca(r.gastosDia(2), 150));
        verificar("total gastos de octubre = 400 (no incluye septiembre)", cerca(r.totalGastos(), 400));
        verificar("octubre tiene 31 días", r.dias() == 31);

        ResumenFinanciero f = ResumenFinanciero.de(d);
        verificar("balance global", cerca(f.balance(), 1000 - 1399));
        verificar("categoría con más gasto va primero", f.gastosPorCategoria().keySet().iterator().next().equals("Ocio"));
        verificar("tasa de ahorro con ingresos", f.tieneTasaAhorro() && cerca(f.tasaAhorro(), -39.9));
        verificar("sin ingresos no hay tasa de ahorro", !ResumenFinanciero.de(new DatosFinanzas()).tieneTasaAhorro());
    }

    static void pruebasDatosYCategorias() {
        DatosFinanzas d = new DatosFinanzas();
        d.cargarCategoriasPorDefecto();
        verificar("hay categorías de gasto por defecto", d.categoriasDe(Tipo.GASTO).contains("Comida"));
        verificar("no se repite una categoría (sin importar mayúsculas)", !d.agregarCategoria(new Categoria(Tipo.GASTO, "comida")));
        verificar("se puede repetir el nombre en otro tipo", d.agregarCategoria(new Categoria(Tipo.INGRESO, "Comida")));
        verificar("categoría nueva se agrega", d.agregarCategoria(new Categoria(Tipo.GASTO, "Gimnasio")));
        verificar("la lista queda ordenada", d.categoriasDe(Tipo.GASTO).indexOf("Gimnasio") < d.categoriasDe(Tipo.GASTO).indexOf("Ocio"));

        d.agregarMovimiento(mov(2026, 10, 1, Tipo.GASTO, "Gimnasio", 30));
        Categoria g = new Categoria(Tipo.GASTO, "Gimnasio");
        verificar("cuenta los usos de una categoría", d.usosDeCategoria(g) == 1);
        d.eliminarCategoria(g);
        verificar("al quitar la categoría el movimiento se conserva", d.getMovimientos().size() == 1);
        verificar("la categoría ya no está", !d.categoriasDe(Tipo.GASTO).contains("Gimnasio"));

        boolean inmutable;
        try { d.getMovimientos().clear(); inmutable = false; } catch (UnsupportedOperationException e) { inmutable = true; }
        verificar("las listas expuestas no se pueden modificar desde fuera", inmutable);
    }

    static void pruebasPagoTarjeta() {
        DatosFinanzas d = new DatosFinanzas();
        Tarjeta t = new Tarjeta("Visa", 2000, 16.77, 800, 3, 6);
        d.agregarTarjeta(t);
        LocalDate hoy = LocalDate.of(2026, 10, 26);

        Movimiento g = ServicioTarjetas.registrarPago(d, t, 150, hoy);
        verificar("el pago baja el saldo de la tarjeta", cerca(t.getSaldo(), 650));
        verificar("el pago se registra como GASTO del mes", d.getMovimientos().size() == 1
                && g.tipo() == Tipo.GASTO && g.fecha().equals(hoy) && cerca(g.monto(), 150));
        verificar("usa la categoría «Pago de tarjeta»", g.categoria().equals(ServicioTarjetas.CATEGORIA_PAGO));
        verificar("la categoría se crea si no existía", d.categoriasDe(Tipo.GASTO).contains(ServicioTarjetas.CATEGORIA_PAGO));
        verificar("el detalle menciona la tarjeta", g.descripcion().contains("Visa"));
        verificar("cuenta en los gastos del mes", cerca(ResumenMensual.de(d.getMovimientos(), YearMonth.of(2026, 10)).totalGastos(), 150));

        ServicioTarjetas.registrarPago(d, t, 50, hoy);
        verificar("un segundo pago no duplica la categoría",
                d.categoriasDe(Tipo.GASTO).stream().filter(n -> n.equals(ServicioTarjetas.CATEGORIA_PAGO)).count() == 1);

        verificar("un monto inválido se rechaza", lanza(() -> ServicioTarjetas.registrarPago(d, t, 0, hoy)));
        verificar("y no cambia saldo ni movimientos", cerca(t.getSaldo(), 600) && d.getMovimientos().size() == 2);

        ServicioTarjetas.registrarPago(d, t, 5000, hoy);
        verificar("pagar de más deja el saldo en 0 y se registra lo pagado",
                t.getSaldo() == 0 && cerca(d.getMovimientos().get(2).monto(), 5000));
    }

    static void pruebasModelo() {
        verificar("Meta valida objetivo", lanza(() -> new Meta("x", 0, 0)));
        verificar("Meta valida nombre", lanza(() -> new Meta(" ", 10, 0)));
        Meta m = new Meta("Viaje", 1500, 300);
        verificar("progreso 20%", cerca(m.progreso(), 20));
        m.abonar(LocalDate.now(), 5000);
        verificar("progreso se limita a 100%", m.progreso() == 100);
        verificar("abono negativo se rechaza", lanza(() -> m.abonar(LocalDate.now(), -1)));
        verificar("Tarjeta valida plazo", lanza(() -> new Tarjeta("x", 1, 1, 0, 3, 0)));
        verificar("Tarjeta valida capital mínimo", lanza(() -> new Tarjeta("x", 1, 1, 0, 101, 6)));
    }

    static void pruebasAlmacen() throws Exception {
        Path dir = Files.createTempDirectory("finanzas-prueba");
        AlmacenCsv almacen = new AlmacenCsv(dir);

        DatosFinanzas a = new DatosFinanzas();
        a.cargarCategoriasPorDefecto();
        a.agregarMovimiento(new Movimiento(LocalDate.of(2026, 10, 5), Tipo.GASTO, "Educación", "Libros; útiles", 45.5));
        a.agregarMeta(new Meta("Viaje", 1500, 300));
        Tarjeta visa = new Tarjeta("Visa", 2000, 16.77, 800, 3, 6);
        visa.registrarCompra(LocalDate.of(2026, 10, 8), "Cena; amigos", 60);
        a.agregarTarjeta(visa);
        a.setEstimado(YearMonth.of(2026, 10), new Estimado(1300, 900));
        almacen.guardar(a);

        DatosFinanzas b = new DatosFinanzas();
        int malas = almacen.cargar(b);
        verificar("guardar y cargar no pierde datos", malas == 0 && b.getMovimientos().size() == 1
                && b.getMetas().size() == 1 && b.getTarjetas().size() == 1 && b.getEstimados().size() == 1);
        verificar("los acentos se conservan", b.getMovimientos().get(0).categoria().equals("Educación"));
        verificar("monto exacto", b.getMovimientos().get(0).monto() == 45.5);
        verificar("estimado exacto", b.getEstimado(YearMonth.of(2026, 10)).orElseThrow().gastos() == 900);
        verificar("categorías guardadas", b.categoriasDe(Tipo.GASTO).contains("Ocio"));
        Tarjeta visaCargada = b.getTarjetas().get(0);
        verificar("las compras de la tarjeta se conservan", visaCargada.getCompras().size() == 1
                && visaCargada.getCompras().get(0).monto() == 60
                && visaCargada.getCompras().get(0).descripcion().equals("Cena  amigos"));
        verificar("cargar las compras no vuelve a sumarlas al saldo", cerca(visaCargada.getSaldo(), 860));
        verificar("los ids se conservan", b.getMovimientos().get(0).id().equals(a.getMovimientos().get(0).id())
                && visaCargada.getId().equals(visa.getId())
                && visaCargada.getCompras().get(0).id().equals(visa.getCompras().get(0).id()));

        // Pagos, abonos y eliminados también se guardan
        Meta viaje = a.getMetas().get(0);
        viaje.abonar(LocalDate.of(2026, 10, 9), 100);
        visa.registrarPago(LocalDate.of(2026, 10, 10), 50);
        Movimiento borrado = new Movimiento(LocalDate.of(2026, 10, 6), Tipo.GASTO, "Ocio", "Cine", 12);
        a.agregarMovimiento(borrado);
        a.eliminarMovimiento(borrado);
        almacen.guardar(a);
        DatosFinanzas b2 = new DatosFinanzas();
        almacen.cargar(b2);
        verificar("los abonos se conservan sin volver a sumarse", b2.getMetas().get(0).getAbonos().size() == 1
                && cerca(b2.getMetas().get(0).getAhorrado(), 400));
        verificar("los pagos se conservan sin volver a restarse", b2.getTarjetas().get(0).getPagos().size() == 1
                && cerca(b2.getTarjetas().get(0).getSaldo(), 810));
        verificar("los eliminados se recuerdan", b2.getEliminados().contains(borrado.id()));

        // Línea dañada: se ignora, se informa y queda copia .bak
        Files.writeString(dir.resolve("metas.csv"), "Viaje;1500.0;300.0\nlinea rota\n");
        Files.delete(dir.resolve("abonos_metas.csv"));   // sus abonos apuntaban a la meta con el id anterior
        DatosFinanzas c = new DatosFinanzas();
        int m2 = almacen.cargar(c);
        verificar("línea dañada se cuenta", m2 == 1);
        verificar("las líneas buenas sí se cargan", c.getMetas().size() == 1);
        verificar("se crea copia .bak", Files.exists(dir.resolve("metas.csv.bak")));

        // Primer arranque con datos viejos (sin categorias.csv): se importan las categorías ya usadas
        Path dir2 = Files.createTempDirectory("finanzas-viejo");
        Files.writeString(dir2.resolve("movimientos.csv"), "2026-10-01;GASTO;Mascotas;Veterinario;45.5\n");
        DatosFinanzas viejo = new DatosFinanzas();
        new AlmacenCsv(dir2).cargar(viejo);
        verificar("migra categorías usadas en datos antiguos", viejo.categoriasDe(Tipo.GASTO).contains("Mascotas"));
        verificar("y agrega las categorías por defecto", viejo.categoriasDe(Tipo.GASTO).contains("Comida"));
        verificar("a los datos antiguos se les asigna un id", !viejo.getMovimientos().get(0).id().isEmpty());

        // Formato anterior de tarjetas y compras (sin id; la compra apunta al nombre de la tarjeta)
        Files.writeString(dir2.resolve("tarjetas.csv"), "Visa;2000.0;16.77;860.0;3.0;6\n");
        Files.writeString(dir2.resolve("compras_tarjetas.csv"), "Visa;2026-10-08;Cena;60.0\n");
        DatosFinanzas viejo2 = new DatosFinanzas();
        verificar("carga tarjetas y compras del formato anterior", new AlmacenCsv(dir2).cargar(viejo2) == 0
                && viejo2.getTarjetas().get(0).getCompras().size() == 1);

        // Carpeta vacía: arranca sin errores
        DatosFinanzas vacio = new DatosFinanzas();
        verificar("carpeta vacía no da error", new AlmacenCsv(Files.createTempDirectory("finanzas-vacio")).cargar(vacio) == 0);
    }

    static void pruebasCopia() throws Exception {
        DatosFinanzas a = new DatosFinanzas();
        a.cargarCategoriasPorDefecto();
        a.agregarMovimiento(new Movimiento(LocalDate.of(2026, 11, 2), Tipo.GASTO, "Comida", "Pan", 3));
        Tarjeta visa = new Tarjeta("Visa", 2000, 16.77, 0, 3, 6);
        visa.registrarCompra(LocalDate.of(2026, 11, 3), "Zapatos", 80);
        a.agregarTarjeta(visa);

        java.io.ByteArrayOutputStream zip = new java.io.ByteArrayOutputStream();
        CopiaDatos.exportar(a, zip);
        DatosFinanzas b = CopiaDatos.importar(new java.io.ByteArrayInputStream(zip.toByteArray()));
        verificar("exportar e importar una copia no pierde datos", b.getMovimientos().size() == 1
                && b.getTarjetas().get(0).getCompras().size() == 1 && cerca(b.getTarjetas().get(0).getSaldo(), 80));
        verificar("un archivo que no es copia se rechaza",
                lanzaIO(() -> CopiaDatos.importar(new java.io.ByteArrayInputStream("hola".getBytes()))));

        Path carpeta = Files.createTempDirectory("finanzas-respaldos");
        verificar("sin respaldos no hay último", CopiaDatos.ultimoRespaldo(carpeta) == null);
        for (int i = 0; i < 12; i++) { CopiaDatos.guardarRespaldo(a, carpeta); Thread.sleep(2); }
        a.agregarMovimiento(new Movimiento(LocalDate.of(2026, 11, 4), Tipo.GASTO, "Comida", "Leche", 2));
        Path ultimo = CopiaDatos.guardarRespaldo(a, carpeta);
        verificar("el último respaldo es el más reciente", CopiaDatos.ultimoRespaldo(carpeta).equals(ultimo)
                && CopiaDatos.leer(ultimo).getMovimientos().size() == 2);
        long cantidad;
        try (java.util.stream.Stream<Path> archivos = Files.list(carpeta)) { cantidad = archivos.count(); }
        verificar("se conservan solo 10 respaldos", cantidad == 10);
    }

    static void pruebasCombinar() {
        // El computador y el celular parten de la misma copia
        DatosFinanzas pc = new DatosFinanzas();
        pc.cargarCategoriasPorDefecto();
        Movimiento comun = new Movimiento(LocalDate.of(2026, 11, 1), Tipo.INGRESO, "Sueldo", "", 1000);
        pc.agregarMovimiento(comun);
        Tarjeta visaPc = new Tarjeta("Visa", 2000, 16.77, 100, 3, 6);
        pc.agregarTarjeta(visaPc);
        Meta viajePc = new Meta("Viaje", 1500, 0);
        pc.agregarMeta(viajePc);
        DatosFinanzas cel = copia(pc);

        // Cada uno registra cosas por su lado
        pc.agregarMovimiento(new Movimiento(LocalDate.of(2026, 11, 2), Tipo.GASTO, "Comida", "Almuerzo", 10));
        visaPc.registrarCompra(LocalDate.of(2026, 11, 2), "Libro", 30);
        Tarjeta visaCel = cel.getTarjetas().get(0);
        visaCel.registrarCompra(LocalDate.of(2026, 11, 3), "Gasolina", 50);
        ServicioTarjetas.registrarPago(cel, visaCel, 20, LocalDate.of(2026, 11, 4));
        cel.getMetas().get(0).abonar(LocalDate.of(2026, 11, 5), 200);
        cel.agregarMovimiento(new Movimiento(LocalDate.of(2026, 11, 6), Tipo.GASTO, "Mascotas", "Croquetas", 15));
        cel.agregarMovimiento(new Movimiento(LocalDate.of(2026, 11, 7), Tipo.GASTO, "Comida", "Café", 2.5));
        cel.agregarMovimiento(new Movimiento(LocalDate.of(2026, 11, 7), Tipo.GASTO, "Comida", "Café", 2.5));
        cel.eliminarMovimiento(cel.getMovimientos().get(0));   // borra el sueldo en el celular
        cel.agregarTarjeta(new Tarjeta("Master", 1000, 20, 0, 3, 6));
        cel.setEstimado(YearMonth.of(2026, 12), new Estimado(1000, 800));

        CombinadorDatos.Resultado r = CombinadorDatos.combinar(pc, copia(cel));
        verificar("conserva lo del computador", pc.getMovimientos().stream().anyMatch(m -> m.descripcion().equals("Almuerzo")));
        verificar("agrega los movimientos nuevos del celular (pago, croquetas y los dos cafés)", r.movimientos == 4);
        verificar("dos gastos iguales del mismo equipo no se fusionan",
                pc.getMovimientos().stream().filter(m -> m.descripcion().equals("Café")).count() == 2);
        verificar("lo eliminado en el celular se elimina", r.eliminados == 1
                && pc.getMovimientos().stream().noneMatch(m -> m.id().equals(comun.id())));
        verificar("crea las categorías nuevas", pc.categoriasDe(Tipo.GASTO).contains("Mascotas"));
        verificar("suma compras y pagos al saldo de la tarjeta: 100 + 30 + 50 - 20",
                cerca(visaPc.getSaldo(), 160) && visaPc.getCompras().size() == 2 && visaPc.getPagos().size() == 1);
        verificar("suma los abonos a la meta", cerca(viajePc.getAhorrado(), 200));
        verificar("agrega la tarjeta nueva", r.tarjetas == 1 && pc.getTarjetas().size() == 2);
        verificar("agrega estimados de meses que no tenía", pc.getEstimado(YearMonth.of(2026, 12)).isPresent());
        verificar("el resumen menciona lo agregado", r.descripcion().contains("4 movimiento(s)"));

        // Importar otra vez la misma copia no duplica nada
        CombinadorDatos.Resultado r2 = CombinadorDatos.combinar(pc, copia(cel));
        verificar("importar dos veces no duplica", !r2.huboCambios() && cerca(visaPc.getSaldo(), 160)
                && pc.getMovimientos().size() == 5);

        // Lo que se eliminó aquí no vuelve con la copia
        Movimiento almuerzo = pc.getMovimientos().stream().filter(m -> m.descripcion().equals("Almuerzo")).findFirst().get();
        DatosFinanzas celConAlmuerzo = copia(pc);
        pc.eliminarMovimiento(almuerzo);
        CombinadorDatos.combinar(pc, celConAlmuerzo);
        verificar("lo eliminado aquí no reaparece", pc.getMovimientos().stream().noneMatch(m -> m.id().equals(almuerzo.id())));

        // Datos anotados a mano en los dos equipos (ids distintos, mismo contenido): no se duplican
        DatosFinanzas x = new DatosFinanzas(), y = new DatosFinanzas();
        x.agregarMovimiento(new Movimiento(LocalDate.of(2026, 9, 1), Tipo.GASTO, "Comida", "Pan", 3));
        y.agregarMovimiento(new Movimiento(LocalDate.of(2026, 9, 1), Tipo.GASTO, "Comida", "Pan", 3));
        y.agregarMovimiento(new Movimiento(LocalDate.of(2026, 9, 1), Tipo.GASTO, "Comida", "Pan", 3));
        x.agregarMeta(new Meta("Viaje", 100, 0));
        y.agregarMeta(new Meta("viaje", 100, 0));
        CombinadorDatos.combinar(x, y);
        verificar("mismo contenido con otro id cuenta como el mismo, uno a uno", x.getMovimientos().size() == 2);
        verificar("una meta con el mismo nombre es la misma", x.getMetas().size() == 1);

        // Reemplazar todo
        DatosFinanzas z = new DatosFinanzas();
        z.reemplazarCon(cel);
        verificar("reemplazar deja los mismos datos", z.getMovimientos().size() == cel.getMovimientos().size()
                && z.getTarjetas().size() == 2 && z.getEliminados().equals(cel.getEliminados()));
    }

    /** Copia independiente (como si viniera de otro equipo), pasando por un .zip. */
    private static DatosFinanzas copia(DatosFinanzas d) {
        try {
            java.io.ByteArrayOutputStream zip = new java.io.ByteArrayOutputStream();
            CopiaDatos.exportar(d, zip);
            return CopiaDatos.importar(new java.io.ByteArrayInputStream(zip.toByteArray()));
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    interface AccionIO { void ejecutar() throws java.io.IOException; }

    private static boolean lanzaIO(AccionIO accion) {
        try { accion.ejecutar(); return false; } catch (java.io.IOException e) { return true; }
    }

    static void pruebasInicio() {
        DatosFinanzas d = new DatosFinanzas();
        d.agregarMovimiento(mov(2026, 11, 28, Tipo.INGRESO, "Sueldo", 480));
        d.agregarMovimiento(mov(2026, 12, 1, Tipo.INGRESO, "Sueldo", 480));
        d.agregarMovimiento(mov(2026, 12, 5, Tipo.GASTO, "Transporte", 25));
        d.agregarMovimiento(mov(2026, 12, 14, Tipo.GASTO, "Comida", 86.4));
        d.agregarMovimiento(mov(2026, 12, 12, Tipo.GASTO, "Ocio", 12));
        d.agregarMovimiento(mov(2026, 12, 3, Tipo.GASTO, "Comida", 20));
        d.agregarMovimiento(mov(2026, 12, 14, Tipo.GASTO, "Ocio", 5));
        YearMonth dic = YearMonth.of(2026, 12);

        ResumenInicio r = ResumenInicio.de(d, dic, 4);
        verificar("inicio: ingresos solo del mes", cerca(r.ingresos(), 480));
        verificar("inicio: gastos del mes", cerca(r.gastos(), 148.4));
        verificar("inicio: balance", cerca(r.balance(), 331.6));
        verificar("inicio: categorías de mayor a menor",
                List.copyOf(r.gastosPorCategoria().keySet()).equals(List.of("Comida", "Transporte", "Ocio")));
        verificar("inicio: suma por categoría", cerca(r.gastosPorCategoria().get("Comida"), 106.4));
        verificar("inicio: mayor categoría", cerca(r.mayorCategoria(), 106.4));
        verificar("inicio: máximo de movimientos", r.ultimos().size() == 4);
        verificar("inicio: más reciente primero (último registrado a igual fecha)",
                r.ultimos().get(0).monto() == 5 && r.ultimos().get(1).monto() == 86.4);
        verificar("inicio: luego por fecha", r.ultimos().get(2).monto() == 12 && r.ultimos().get(3).monto() == 25);
        verificar("inicio: sin estimado", !r.tieneEstimado() && r.porcentajeDelEstimado() == 0);

        d.setEstimado(dic, new Estimado(1000, 200));
        ResumenInicio conEstimado = ResumenInicio.de(d, dic, 10);
        verificar("inicio: con estimado", conEstimado.tieneEstimado() && cerca(conEstimado.gastoEstimado(), 200));
        verificar("inicio: porcentaje del estimado", conEstimado.porcentajeDelEstimado() == 74);
        verificar("inicio: todos los del mes", conEstimado.ultimos().size() == 6);

        ResumenInicio vacio = ResumenInicio.de(d, YearMonth.of(2027, 1), 8);
        verificar("inicio: mes vacío", vacio.gastos() == 0 && vacio.ultimos().isEmpty()
                && vacio.gastosPorCategoria().isEmpty() && vacio.mayorCategoria() == 1);
    }

    static void pruebasBorrarTodo() throws Exception {
        DatosFinanzas d = new DatosFinanzas();
        d.cargarCategoriasPorDefecto();
        int categoriasBase = d.getCategorias().size();
        d.agregarCategoria(new Categoria(Tipo.GASTO, "Mascotas"));
        Movimiento m = new Movimiento(LocalDate.of(2026, 3, 2), Tipo.GASTO, "Comida", "Pan", 2);
        d.agregarMovimiento(m);
        Movimiento borrado = new Movimiento(LocalDate.of(2026, 3, 3), Tipo.GASTO, "Comida", "Leche", 1);
        d.agregarMovimiento(borrado);
        d.eliminarMovimiento(borrado);
        d.setFactura(m.id(), new Factura("1", "Tienda"));
        d.agregarMeta(new Meta("Viaje", 100, 0));
        d.agregarTarjeta(new Tarjeta("Visa", 1000, 12, 50, 3, 6));
        d.setEstimado(YearMonth.of(2026, 3), new Estimado(100, 50));

        DatosFinanzas copia = new DatosFinanzas();
        copia.reemplazarCon(d);
        d.borrarTodo();
        verificar("borrar todo deja sin movimientos, metas ni tarjetas", d.getMovimientos().isEmpty()
                && d.getMetas().isEmpty() && d.getTarjetas().isEmpty());
        verificar("borrar todo quita facturas y estimados",
                d.getFactura(m.id()) == null && d.getEstimado(YearMonth.of(2026, 3)).isEmpty());
        verificar("borrar todo vuelve a las categorías por defecto", d.getCategorias().size() == categoriasBase);
        verificar("borrar todo olvida lo eliminado antes", d.getEliminados().isEmpty());
        CombinadorDatos.combinar(d, copia);
        verificar("después de borrar todo, importar una copia trae sus datos completos",
                d.getMovimientos().size() == 1 && d.getMetas().size() == 1 && d.getTarjetas().size() == 1);
    }

    static void pruebasFacturas() throws Exception {
        Factura f = new Factura(" 001-123 ", "Supermaxi");
        f.agregarItem(new ItemFactura("Arroz", 2.35));
        f.agregarItem(new ItemFactura("Leche", 1.10));
        f.agregarItem(new ItemFactura("Pan", 0.7));
        verificar("el total es la suma del detalle", f.total() == 4.15);
        verificar("el número se guarda sin espacios", f.getNumero().equals("001-123"));
        verificar("resumen de la factura", f.resumen().equals("N.º 001-123 · Supermaxi · 3 productos"));
        verificar("un producto sin nombre se rechaza", lanza(() -> new ItemFactura(" ", 1)));
        verificar("un producto sin monto se rechaza", lanza(() -> new ItemFactura("Pan", 0)));
        verificar("el informe muestra productos y total", InformeFactura.generar(f, 4.15).contains("Leche")
                && InformeFactura.generar(f, 4.15).contains("4.15"));
        Factura c = f.copia();
        c.quitarItem(0);
        verificar("editar una copia no cambia la original", f.getItems().size() == 3 && c.getItems().size() == 2);
        verificar("una factura vacía no se guarda", new Factura("", " ").estaVacia());

        // Guardar y cargar, en un gasto y en una compra con tarjeta
        DatosFinanzas a = new DatosFinanzas();
        Movimiento gasto = new Movimiento(LocalDate.of(2026, 12, 1), Tipo.GASTO, "Comida", "Compras", f.total());
        a.agregarMovimiento(gasto);
        a.setFactura(gasto.id(), f);
        Tarjeta visa = new Tarjeta("Visa", 2000, 16.77, 0, 3, 6);
        CompraTarjeta zapatos = visa.registrarCompra(LocalDate.of(2026, 12, 2), "Zapatos", 60);
        Factura soloDetalle = new Factura("", "");
        soloDetalle.agregarItem(new ItemFactura("Zapatos; talla 40", 60));
        a.setFactura(zapatos.id(), soloDetalle);
        a.agregarTarjeta(visa);
        a.setFactura("no-existe", new Factura("9", "Huérfana"));
        a.setFactura(gasto.id(), f);
        Path dir = Files.createTempDirectory("finanzas-facturas");
        new AlmacenCsv(dir).guardar(a);
        DatosFinanzas b = new DatosFinanzas();
        verificar("las facturas se cargan sin líneas dañadas", new AlmacenCsv(dir).cargar(b) == 0);
        Factura fb = b.getFactura(gasto.id());
        verificar("la factura del gasto se conserva", fb != null && fb.getComercio().equals("Supermaxi")
                && fb.getItems().size() == 3 && fb.total() == 4.15);
        Factura zb = b.getFactura(zapatos.id());
        verificar("la factura de la compra se conserva aunque solo tenga detalle", zb != null
                && zb.getItems().get(0).getDescripcion().equals("Zapatos  talla 40"));
        verificar("las facturas sin gasto no se guardan", b.getFactura("no-existe") == null);

        // Eliminar el gasto o la tarjeta elimina sus facturas
        b.eliminarMovimiento(b.getMovimientos().get(0));
        b.eliminarTarjeta(b.getTarjetas().get(0));
        verificar("eliminar quita la factura", b.getFacturas().isEmpty());

        // Combinar: la factura viaja con el gasto, y llega a un gasto que ya existía sin factura
        DatosFinanzas pc = new DatosFinanzas();
        Movimiento sinFactura = new Movimiento(gasto.fecha(), gasto.tipo(), gasto.categoria(), gasto.descripcion(),
                gasto.monto(), gasto.id());
        pc.agregarMovimiento(sinFactura);
        CombinadorDatos.Resultado r = CombinadorDatos.combinar(pc, copia(a));
        verificar("combinar pasa las facturas", r.facturas == 2 && pc.getFactura(gasto.id()) != null
                && pc.getFactura(zapatos.id()) != null);
        verificar("combinar otra vez no las cuenta de nuevo", !CombinadorDatos.combinar(pc, copia(a)).huboCambios());
        DatosFinanzas manual = new DatosFinanzas();   // mismo gasto anotado a mano (otro id)
        manual.agregarMovimiento(new Movimiento(gasto.fecha(), gasto.tipo(), gasto.categoria(), gasto.descripcion(),
                gasto.monto()));
        CombinadorDatos.combinar(manual, copia(a));
        verificar("la factura pasa al gasto equivalente anotado a mano",
                manual.getFactura(manual.getMovimientos().get(0).id()) != null && manual.getMovimientos().size() == 1);
    }
}
