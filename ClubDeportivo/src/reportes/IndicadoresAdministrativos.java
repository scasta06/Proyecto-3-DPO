package reportes;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import excepciones.ClubException;
import logica.ClubDeportivo;
import modelo.actividades.*;
import modelo.comercio.*;
import modelo.tipos.*;

public class IndicadoresAdministrativos {
    private final ClubDeportivo club;

    public IndicadoresAdministrativos(ClubDeportivo club) {
        this.club = club;
    }

    public Map<Rubro, Double> ingresos(LocalDate inicio, LocalDate fin) throws ClubException {
        validarPeriodo(inicio, fin);
        if (!fin.equals(inicio.plusDays(4))) throw new ClubException("Seleccione cinco días consecutivos, incluyendo ambos extremos.");
        Map<Rubro, Double> resultado = new EnumMap<>(Rubro.class);
        for (Rubro rubro : Rubro.values()) resultado.put(rubro, 0.0);
        for (Venta v : club.getGestorComercio().getVentas(inicio, fin)) {
            Rubro rubro = v.getPuntoVenta() == club.getGestorComercio().getTienda() ? Rubro.ARTICULOS_DEPORTIVOS : Rubro.CAFETERIA;
            resultado.put(rubro, resultado.get(rubro) + v.getSubtotal() - v.getDescuento());
        }
        for (Mensualidad m : club.getGestorComercio().getMensualidades(inicio, fin))
            resultado.put(Rubro.MENSUALIDADES, resultado.get(Rubro.MENSUALIDADES) + m.getValor());
        for (Rubro rubro : Rubro.values()) resultado.put(rubro, Math.round(resultado.get(rubro) * 100.0) / 100.0);
        return resultado;
    }

    public Map<String, Double> reservas(LocalDate inicio, LocalDate fin, EstadoReserva estado) throws ClubException {
        validarPeriodo(inicio, fin);
        Map<String, Double> resultado = new LinkedHashMap<>();
        for (Instalacion i : club.getGestorInstalaciones().getInstalaciones()) resultado.put(etiqueta(i), 0.0);
        for (Reserva r : club.getGestorInstalaciones().getReservas())
            if (!r.getFecha().isBefore(inicio) && !r.getFecha().isAfter(fin) && (estado == null || r.getEstado() == estado)) {
                String clave = etiqueta(r.getInstalacion());
                resultado.put(clave, resultado.getOrDefault(clave, 0.0) + 1);
            }
        return resultado;
    }

    private String etiqueta(Instalacion instalacion) {
        return instalacion.getCodigo() + " | " + instalacion.getNombre();
    }

    private void validarPeriodo(LocalDate inicio, LocalDate fin) throws ClubException {
        if (inicio == null || fin == null || fin.isBefore(inicio)) throw new ClubException("Periodo inválido.");
    }
}