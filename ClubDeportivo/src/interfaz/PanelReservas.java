package interfaz;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import excepciones.ClubException;
import logica.ClubDeportivo;
import modelo.actividades.*;
import modelo.deportes.Deporte;
import modelo.personas.*;
import modelo.tipos.*;

public class PanelReservas extends VistaGestion {
    public PanelReservas(ClubDeportivo club, Persona persona) {
        super(club, persona);
        if (!(persona instanceof Socio) && !(persona instanceof Administrador))
            throw new IllegalArgumentException("Acceso de socio o administrador.");
        boton("Consultar disponibilidad", this::disponibilidad);
        boton("Consultar reservas", this::listar);
        boton("Crear reserva", this::reservar);
        boton("Cancelar reserva", () -> {
            List<Reserva> confirmadas = new ArrayList<>();
            for (Reserva r : visibles()) if (r.getEstado() == EstadoReserva.CONFIRMADA) confirmadas.add(r);
            Reserva elegida = seleccionar("Reserva", confirmadas, this::nombre);
            if (confirmar("¿Cancelar " + nombre(elegida) + "?")) club.getGestorInstalaciones().cancelarReserva(elegida);
        });
        if (persona instanceof Socio) {
            Socio socio = (Socio) persona;
            boton("Entrar a instalación", () -> club.getGestorInstalaciones().ingresar(socio, seleccionar("Instalación", club.getGestorInstalaciones().getInstalaciones(), Instalacion::getNombre)));
            boton("Salir de instalación", () -> club.getGestorInstalaciones().salir(socio));
            boton("Terminar bebida caliente", socio::terminarBebida);
        }
    }

    private String nombre(Reserva r) {
        return r.getId() + " | " + r.getSocio().getNombre() + " | " + r.getInstalacion().getNombre() + " | " + r.getFecha() + " " + r.getHoraInicio() + "-" + r.getHoraFin() + " | " + r.getEstado();
    }

    private List<Reserva> visibles() {
        List<Reserva> resultado = new ArrayList<>();
        for (Reserva r : club.getGestorInstalaciones().getReservas())
            if (persona instanceof Administrador || r.getSocio() == persona) resultado.add(r);
        return resultado;
    }

    private void listar() {
        List<Reserva> reservas = visibles();
        mostrar("Total de reservas: " + reservas.size());
        if (persona instanceof Socio) mostrar("Puntos: " + ((Socio) persona).getCuenta().getPuntos());
        for (Reserva r : reservas) mostrar(nombre(r));
    }

    private void disponibilidad() throws ClubException {
        Deporte deporte = deporte();
        LocalDate fecha = pedirFecha("Fecha");
        Map<Instalacion, List<LocalTime>> datos = club.getGestorInstalaciones().consultarDisponibilidad(deporte, fecha);
        mostrar("Franjas para duración estándar del deporte.");
        for (Instalacion i : datos.keySet()) mostrar(i.getNombre() + " | " + datos.get(i));
    }

    private void reservar() throws ClubException {
        Socio titular = persona instanceof Socio ? (Socio) persona : socio();
        Reserva nueva = club.getGestorInstalaciones().reservar(titular, deporte(), pedirFecha("Fecha"), hora("Inicio"), pedirEntero("Duración en minutos"), pedirEntero("Cantidad de jugadores"), enumeracion("Modalidad", ModalidadReserva.values()));
        mostrar(nombre(nueva));
    }
}
