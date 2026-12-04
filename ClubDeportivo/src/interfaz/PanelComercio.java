package interfaz;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import excepciones.ClubException;
import logica.ClubDeportivo;
import modelo.comercio.*;
import modelo.inventario.Ubicacion;
import modelo.personas.*;
import modelo.tipos.*;

public class PanelComercio extends VistaGestion {
    public PanelComercio(ClubDeportivo club, Persona persona) {
        super(club, persona);
        boton("Consultar catálogo e inventario", this::catalogo);
        boton("Consultar ingredientes y alérgenos", this::ingredientes);
        boton("Comprar", this::comprar);
        boton("Mis compras y puntos", this::compras);
        boton("Mis bonos", () -> {
            for (BonoTorneo b : club.getGestorTorneos().consultarBonos(persona))
                mostrar(b.getCodigo() + " | " + b.getPorcentaje() + "% | usado: " + b.isUsado());
        });
        if (persona instanceof Empleado) {
            boton("Mi código de descuento", () -> mostrar(((Empleado) persona).getCodigoDescuento()));
            boton("Sugerir producto", () -> club.getGestorComercio().sugerirProducto((Empleado) persona, productoNuevo()));
            boton("Consultar sugerencias", this::sugerencias);
        }
        if (persona instanceof Socio) boton("Mis mensualidades", () -> {
            LocalDate inicio = pedirFecha("Desde"), fin = pedirFecha("Hasta");
            for (Mensualidad m : club.getGestorComercio().getMensualidades(inicio, fin))
                if (m.getSocio() == persona) mostrar(m.getPeriodo() + " | " + m.getConcepto() + " | " + m.getValor());
        });
        if (persona instanceof Administrador) {
            boton("Registrar producto", () -> club.getGestorComercio().registrarProducto(productoNuevo()));
            boton("Reabastecer", () -> {
                Producto p = producto();
                Ubicacion destino = ubicacion();
                club.getGestorComercio().getInventario().reabastecer(p, destino, pedirEntero("Cantidad"), (Administrador) persona);
            });
            boton("Trasladar inventario", () -> {
                Producto p = producto();
                Ubicacion origen = ubicacion(), destino = ubicacion();
                club.getGestorComercio().getInventario().trasladar(p, origen, destino, pedirEntero("Cantidad"), (Administrador) persona);
            });
            boton("Resolver sugerencia", this::resolverSugerencia);
            boton("Registrar mensualidad", () -> club.getGestorComercio().registrarMensualidad(socio(), YearMonth.parse(texto("Periodo AAAA-MM")), enumeracion("Concepto", ConceptoMensualidad.values()), dinero("Valor")));
            boton("Consultar ventas y mensualidades", this::reporte);
        }
    }

    private Producto producto() throws ClubException {
        return seleccionar("Producto", club.getGestorComercio().getProductos(), p -> p.getCodigo() + " | " + p.getNombre());
    }

    private Ubicacion ubicacion() throws ClubException {
        return seleccionar("Ubicación", List.of(club.getGestorComercio().getTienda().getUbicacion(), club.getGestorComercio().getCafeteria().getUbicacion()), Ubicacion::getNombre);
    }

    private void catalogo() {
        for (Producto p : club.getGestorComercio().getProductos())
            mostrar(p.getCodigo() + " | " + p.getNombre() + " | precio sin impuestos: " + p.getPrecio()
                    + " | tienda: " + club.getGestorComercio().getInventario().getCantidad(p, club.getGestorComercio().getTienda().getUbicacion())
                    + " | cafetería: " + club.getGestorComercio().getInventario().getCantidad(p, club.getGestorComercio().getCafeteria().getUbicacion()));
    }

    private String informacion(Snack snack) {
        StringBuilder texto = new StringBuilder(snack.getNombre());
        for (Ingrediente i : club.getGestorComercio().consultarIngredientes(snack)) {
            texto.append("\nIngrediente: ").append(i.getNombre());
            if (i.getAlergenos().isEmpty()) texto.append(" | sin alérgenos registrados");
            for (Alergeno a : i.getAlergenos()) texto.append("\nAlérgeno: ").append(a.getNombre()).append(" | ").append(a.getDescripcion());
        }
        return texto.toString();
    }

    private void ingredientes() throws ClubException {
        Producto p = producto();
        mostrar(p instanceof Snack ? informacion((Snack) p) : "El producto no tiene una ficha de ingredientes registrada.");
    }

    private CuentaFidelizacion cuenta() {
        if (persona instanceof Socio) return ((Socio) persona).getCuenta();
        if (persona instanceof Empleado) return ((Empleado) persona).getCuenta();
        return ((ParticipanteExterno) persona).getCuenta();
    }

    private void compras() throws ClubException {
        mostrar("Puntos disponibles: " + cuenta().getPuntos());
        LocalDate inicio = pedirFecha("Desde"), fin = pedirFecha("Hasta");
        for (Venta v : club.getGestorComercio().getVentas(inicio, fin))
            if (v.getComprador() == persona) mostrar(v.getNumero() + " | " + v.getFechaHora() + " | total: " + v.getTotalPagado());
    }

    private void comprar() throws ClubException {
        PuntoVenta punto = seleccionar("Punto de venta", List.<PuntoVenta>of(club.getGestorComercio().getTienda(), club.getGestorComercio().getCafeteria()), PuntoVenta::getNombre);
        Venta venta = club.getGestorComercio().iniciarVenta(punto, persona);
        try {
            List<Producto> disponibles = new ArrayList<>();
            for (Producto p : club.getGestorComercio().getProductos())
                if (punto.admiteProducto(p)) disponibles.add(p);
            do {
                Producto elegido = seleccionar("Producto", disponibles, p -> p.getNombre() + " | " + p.getPrecio() + " | stock: " + club.getGestorComercio().getInventario().getCantidad(p, punto.getUbicacion()));
                if (elegido instanceof Snack && !confirmar(informacion((Snack) elegido) + "\n¿Confirma que leyó esta información?")) {
                    mostrar("Compra cancelada.");
                    return;
                }
                club.getGestorComercio().agregarProducto(venta, elegido, pedirEntero("Cantidad"));
            } while (confirmar("¿Agregar otro producto?"));
            if (venta.requiereInfoAlergenos()) venta.marcarAlergenosInformados();
            String descuento = elegir("Descuento", List.of("Automático", "Código de empleado", "Bono de torneo"));
            if (descuento.equals("Código de empleado")) club.getGestorComercio().aplicarCodigoDescuento(venta, texto("Código"));
            if (descuento.equals("Bono de torneo")) {
                List<BonoTorneo> bonos = new ArrayList<>();
                for (BonoTorneo b : club.getGestorTorneos().consultarBonos(persona)) if (!b.isUsado()) bonos.add(b);
                venta.aplicarBono(seleccionar("Bono", bonos, b -> b.getCodigo() + " | " + b.getPorcentaje() + "%"));
            }
            venta.calcularTotales(punto);
            double propina = punto.admitePropina() ? dinero("Propina voluntaria en pesos; 0 para ninguna") : 0;
            int puntos = venta.getBono() == null ? pedirEntero("Puntos a redimir; disponibles: " + cuenta().getPuntos()) : 0;
            if (puntos < 0 || !cuenta().puedeRedimir(puntos)) throw new ClubException("Puntos inválidos o insuficientes.");
            venta.aplicarPropina(propina);
            venta.redimirPuntos(puntos, (double) puntos * CuentaFidelizacion.VALOR_PUNTO);
            venta.calcularTotales(punto);
            if (!confirmar("Subtotal: " + venta.getSubtotal() + "\nDescuento: " + venta.getDescuento()
                    + "\nImpuesto: " + venta.getImpuesto() + "\nPropina: " + propina
                    + "\nRedención: " + venta.getValorRedimido() + "\nTotal: " + venta.getTotalPagado() + "\n¿Confirmar compra?")) {
                mostrar("Compra cancelada.");
                return;
            }
            club.getGestorComercio().finalizarVenta(venta, propina, puntos);
            mostrar("Compra " + venta.getNumero() + " | total: " + venta.getTotalPagado() + " | puntos ganados: " + venta.getPuntosGanados());
        } finally {
            if (!venta.isCerrada()) club.getGestorComercio().cancelarVenta(venta);
        }
    }

    private void sugerencias() {
        for (SugerenciaProducto s : club.getGestorComercio().getSugerencias())
            if (persona instanceof Administrador || s.getAutor() == persona)
                mostrar(s.getProducto().getNombre() + " | " + s.getAutor().getNombre() + " | " + s.getEstado() + " | " + s.getObservacion());
    }

    private void resolverSugerencia() throws ClubException {
        List<SugerenciaProducto> pendientes = new ArrayList<>();
        for (SugerenciaProducto s : club.getGestorComercio().getSugerencias())
            if (s.getEstado() == EstadoSolicitud.PENDIENTE) pendientes.add(s);
        SugerenciaProducto elegida = seleccionar("Sugerencia", pendientes, s -> s.getProducto().getNombre() + " | " + s.getAutor().getNombre());
        boolean aprobar = confirmar("¿Aprobar? No = rechazar.");
        club.getGestorComercio().resolverSugerencia(elegida, (Administrador) persona, aprobar, aprobar ? "Aprobado" : texto("Motivo"));
    }

    private void reporte() throws ClubException {
        LocalDate inicio = pedirFecha("Desde"), fin = pedirFecha("Hasta");
        for (Venta v : club.getGestorComercio().getVentas(inicio, fin))
            mostrar(v.getNumero() + " | " + v.getPuntoVenta().getNombre() + " | " + v.getFechaHora() + " | total: " + v.getTotalPagado() + " | impuesto: " + v.getImpuesto());
        for (Mensualidad m : club.getGestorComercio().getMensualidades(inicio, fin))
            mostrar(m.getSocio().getNombre() + " | pago: " + m.getFechaPago() + " | periodo: " + m.getPeriodo() + " | " + m.getConcepto() + " | valor: " + m.getValor());
        logica.ReporteVentas reporte = club.getGestorReportes().generarReporteVentas(inicio, fin);
        mostrar("Reporte de recaudo: " + reporte.getTotal() + " | transacciones: " + reporte.getTransacciones());
        mostrar("Por rubro: " + reporte.getTotalesPorRubro());
        mostrar("Por mes: " + reporte.getTotalesPorMes());
    }
}