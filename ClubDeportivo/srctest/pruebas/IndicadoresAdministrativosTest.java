package pruebas;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.time.*;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import excepciones.ClubException;
import interfaz.*;
import logica.*;
import modelo.actividades.*;
import modelo.comercio.*;
import modelo.deportes.Deporte;
import modelo.personas.*;
import modelo.tipos.*;
import persistencia.*;
import reportes.IndicadoresAdministrativos;

public class IndicadoresAdministrativosTest {
    private ClubDeportivo club;
    private GestorComercio comercio;
    private IndicadoresAdministrativos indicadores;
    private Socio socio;
    private LocalDate hoy;

    @BeforeEach
    void preparar() throws Exception {
        club = DatosIniciales.crear();
        comercio = club.getGestorComercio();
        indicadores = new IndicadoresAdministrativos(club);
        socio = club.getGestorUsuarios().buscarSocio("S1");
        hoy = LocalDate.now();
    }

    private Producto producto(String codigo) {
        return comercio.getProductos().stream().filter(p -> p.getCodigo().equals(codigo)).findFirst().orElseThrow();
    }

    private Venta vender(PuntoVenta punto, String codigo, Persona comprador, double propina) throws Exception {
        Venta venta = comercio.iniciarVenta(punto, comprador);
        comercio.agregarProducto(venta, producto(codigo), 1);
        comercio.finalizarVenta(venta, propina, 0);
        return venta;
    }

    private void fechar(Object objeto, String atributo, Object valor) throws Exception {
        Field campo = objeto.getClass().getDeclaredField(atributo);
        campo.setAccessible(true);
        campo.set(objeto, valor);
    }

    @Test
    void ingresosExcluyenImpuestosYPropina() throws Exception {
        Venta tienda = vender(comercio.getTienda(), "BAL", socio, 0);
        Venta cafe = vender(comercio.getCafeteria(), "AGU", socio, 1000);
        comercio.registrarMensualidad(socio, YearMonth.now(), ConceptoMensualidad.values()[0], 150000);
        assertEquals(119000, tienda.getTotalPagado(), 0.01);
        assertEquals(3160, cafe.getTotalPagado(), 0.01);
        Map<Rubro, Double> datos = indicadores.ingresos(hoy.minusDays(4), hoy);
        assertEquals(100000, datos.get(Rubro.ARTICULOS_DEPORTIVOS), 0.01);
        assertEquals(2000, datos.get(Rubro.CAFETERIA), 0.01);
        assertEquals(150000, datos.get(Rubro.MENSUALIDADES), 0.01);
    }

    @Test
    void ingresosAplicanDescuentoDeEmpleado() throws Exception {
        vender(comercio.getTienda(), "BAL", club.iniciarSesion("entrenador", "demo123"), 0);
        assertEquals(85000, indicadores.ingresos(hoy.minusDays(4), hoy).get(Rubro.ARTICULOS_DEPORTIVOS), 0.01);
    }

    @Test
    void incluyeExtremosYExcluyeDiasExternosEnVentasYMensualidades() throws Exception {
        LocalDate inicio = hoy.minusDays(10), fin = inicio.plusDays(4);
        LocalDate[] fechas = {inicio.minusDays(1), inicio, fin, fin.plusDays(1)};
        for (int i = 0; i < fechas.length; i++) {
            Venta v = vender(comercio.getTienda(), "BAL", socio, 0);
            fechar(v, "fechaHora", fechas[i].atStartOfDay());
            Mensualidad m = comercio.registrarMensualidad(socio, YearMonth.now().plusMonths(i), ConceptoMensualidad.values()[0], 10000);
            fechar(m, "fechaPago", fechas[i]);
        }
        Map<Rubro, Double> datos = indicadores.ingresos(inicio, fin);
        assertEquals(200000, datos.get(Rubro.ARTICULOS_DEPORTIVOS), 0.01);
        assertEquals(20000, datos.get(Rubro.MENSUALIDADES), 0.01);
    }

    @Test
    void rechazaPeriodosInvalidos() {
        assertThrows(ClubException.class, () -> indicadores.ingresos(hoy, hoy.plusDays(5)));
        assertThrows(ClubException.class, () -> indicadores.ingresos(hoy, hoy.plusDays(3)));
        assertThrows(ClubException.class, () -> indicadores.reservas(hoy, hoy.minusDays(1), null));
        assertThrows(ClubException.class, () -> indicadores.ingresos(null, hoy));
    }

    @Test
    void periodosVaciosMantienenCeros() throws Exception {
        assertTrue(indicadores.ingresos(hoy.minusDays(4), hoy).values().stream().allMatch(n -> n == 0));
        assertEquals(club.getGestorInstalaciones().getInstalaciones().size(), indicadores.reservas(hoy, hoy, null).size());
        assertTrue(indicadores.reservas(hoy, hoy, null).values().stream().allMatch(n -> n == 0));
    }

    @Test
    void reservasFiltranEstadoYFechaDespuesDeCancelar() throws Exception {
        Deporte tenis = club.getGestorDeportivo().getDeportes().get(3);
        Reserva r = club.getGestorInstalaciones().reservar(socio, tenis, hoy, LocalTime.NOON, 60, 2, ModalidadReserva.INDIVIDUAL);
        club.getGestorInstalaciones().reservar(socio, tenis, hoy.plusDays(2), LocalTime.NOON, 60, 2, ModalidadReserva.INDIVIDUAL);
        assertEquals(1, indicadores.reservas(hoy, hoy, EstadoReserva.CONFIRMADA).values().stream().mapToDouble(Double::doubleValue).sum());
        club.getGestorInstalaciones().cancelarReserva(r);
        assertEquals(0, indicadores.reservas(hoy, hoy, EstadoReserva.CONFIRMADA).values().stream().mapToDouble(Double::doubleValue).sum());
        assertEquals(1, indicadores.reservas(hoy, hoy, EstadoReserva.CANCELADA).values().stream().mapToDouble(Double::doubleValue).sum());
        assertEquals(1, indicadores.reservas(hoy, hoy, null).values().stream().mapToDouble(Double::doubleValue).sum());
    }

    @Test
    void cancelarCompraNoConsumeBonoStockNiPuntos() throws Exception {
        Producto balon = producto("BAL");
        int stock = comercio.getInventario().getCantidad(balon, comercio.getTienda().getUbicacion());
        Venta venta = comercio.iniciarVenta(comercio.getTienda(), socio);
        comercio.agregarProducto(venta, balon, 1);
        BonoTorneo bono = new BonoTorneo("PRUEBA", socio, 10);
        venta.aplicarBono(bono);
        comercio.cancelarVenta(venta);
        assertFalse(bono.isUsado());
        assertEquals(0, socio.getCuenta().getPuntos());
        assertEquals(stock, comercio.getInventario().getCantidad(balon, comercio.getTienda().getUbicacion()));
        assertThrows(ClubException.class, () -> comercio.finalizarVenta(venta, 0, 0));
        assertEquals(0, comercio.getVentas(hoy, hoy).size());
    }

    @Test
    void bonoCompraYGuardadoCompartenEstado(@TempDir Path temporal) throws Exception {
        Venta venta = comercio.iniciarVenta(comercio.getTienda(), socio);
        comercio.agregarProducto(venta, producto("BAL"), 1);
        BonoTorneo bono = new BonoTorneo("BONO", socio, 10);
        venta.aplicarBono(bono);
        comercio.finalizarVenta(venta, 0, 0);
        String ruta = temporal.resolve("club.json").toString();
        new PersistenciaJson().salvar(club, ruta);
        ClubDeportivo copia = new PersistenciaJson().cargar(ruta);
        Venta guardada = copia.getGestorComercio().getVentas(hoy, hoy).get(0);
        assertTrue(guardada.getBono().isUsado());
        assertSame(copia.getGestorUsuarios().buscarSocio("S1"), guardada.getComprador());
        assertEquals(107100, guardada.getTotalPagado(), 0.01);
        assertEquals(90000, new IndicadoresAdministrativos(copia).ingresos(hoy.minusDays(4), hoy).get(Rubro.ARTICULOS_DEPORTIVOS), 0.01);
        assertThrows(ClubException.class, () -> copia.getGestorComercio().cancelarVenta(guardada));
    }

    @Test
    void ganadorPuedeCanjearElPremioUnaSolaVezTrasReabrir(@TempDir Path temporal) throws Exception {
        Deporte tenis = club.getGestorDeportivo().getDeportes().stream()
                .filter(d -> d.getNombre().equals("Tenis")).findFirst().orElseThrow();
        var torneo = new modelo.torneos.Torneo("COPA", "Copa de tenis", tenis, null, "Intermedio",
                modelo.torneos.TipoTorneo.RECREATIVO, modelo.torneos.ModalidadTorneo.INDIVIDUAL,
                hoy.plusDays(10), hoy.plusDays(11), 8, 0);
        GestorTorneos torneos = club.getGestorTorneos();
        torneos.registrarTorneo(torneo);
        torneos.inscribir(club, "COPA", "A", "Primero", List.of(socio), null);
        torneos.inscribir(club, "COPA", "B", "Segundo", List.of(club.getGestorUsuarios().buscarSocio("S2")), null);
        torneo.getHistorial().agregarEncuentro(new modelo.torneos.EncuentroTorneo("E", "A", "B",
                torneo.getFechaInicio().atTime(10, 0)));
        torneo.iniciar();
        torneo.getHistorial().registrarVictoria("E", "A", "2-0");
        torneo.finalizar();
        torneos.entregarBonos("COPA", 10);
        BonoTorneo premio = torneos.consultarBonos(socio).get(0);
        Venta compra = comercio.iniciarVenta(comercio.getTienda(), socio);
        comercio.agregarProducto(compra, producto("BAL"), 1);
        compra.aplicarBono(premio);
        comercio.finalizarVenta(compra, 0, 0);
        String ruta = temporal.resolve("club.json").toString();
        new PersistenciaJson().salvar(club, ruta);
        ClubDeportivo reabierto = new PersistenciaJson().cargar(ruta);
        Socio ganador = reabierto.getGestorUsuarios().buscarSocio("S1");
        BonoTorneo guardado = reabierto.getGestorTorneos().consultarBonos(ganador).get(0);
        Venta registrada = reabierto.getGestorComercio().getVentas(hoy, hoy).get(0);
        assertSame(guardado, registrada.getBono());
        assertEquals(107100, registrada.getTotalPagado(), 0.01);
        assertTrue(guardado.isUsado());
        Venta segunda = reabierto.getGestorComercio().iniciarVenta(reabierto.getGestorComercio().getTienda(), ganador);
        assertThrows(ClubException.class, () -> segunda.aplicarBono(guardado));
    }

    @Test
    void puntosSonMedioDePagoEnLaGrafica() throws Exception {
        socio.getCuenta().acumular(5000);
        Venta venta = comercio.iniciarVenta(comercio.getTienda(), socio);
        comercio.agregarProducto(venta, producto("BAL"), 1);
        comercio.finalizarVenta(venta, 0, 10);
        assertTrue(venta.getValorRedimido() > 0);
        assertEquals(100000, indicadores.ingresos(hoy.minusDays(4), hoy).get(Rubro.ARTICULOS_DEPORTIVOS), 0.01);
    }

    @Test
    void navegacionRespetaRoles() throws Exception {
        ParticipanteExterno externo = new ParticipanteExterno("EXT", "Externo", LocalDate.of(2000, 1, 1), "externo", "clave", true);
        club.getGestorUsuarios().registrarExterno(externo);
        Persona admin = club.iniciarSesion("admin", "demo123"), entrenador = club.iniciarSesion("entrenador", "demo123");
        Persona fisio = club.iniciarSesion("fisio", "demo123");
        SwingUtilities.invokeAndWait(() -> {
            for (Persona p : List.of(admin, entrenador, fisio, socio, externo)) {
                JTabbedPane panel = AplicacionDeportiva.crearPanel(club, p);
                assertTrue(panel.indexOfTab("Comercio") >= 0);
                assertEquals(p instanceof Administrador, panel.indexOfTab("Administración") >= 0);
                assertEquals(p instanceof Administrador, panel.indexOfTab("Indicadores administrativos") >= 0);
                assertEquals(p instanceof Empleado, panel.indexOfTab("Personal") >= 0);
                assertEquals(p instanceof Socio || p instanceof Administrador, panel.indexOfTab("Reservas") >= 0);
            }
        });
    }

    @Test
    void graficaSePuedeDibujarConDatosYVacia() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GraficaBarras grafica = new GraficaBarras();
            grafica.setSize(800, 350);
            BufferedImage imagen = new BufferedImage(800, 350, BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = imagen.createGraphics();
            try {
                grafica.actualizar("Ingresos", "COP", Map.of("Tienda", 100000.0, "Cafetería", 0.0));
                grafica.paint(g);
                grafica.actualizar("Sin datos", "COP", Map.of());
                grafica.paint(g);
            } finally {
                g.dispose();
            }
        });
    }
}
