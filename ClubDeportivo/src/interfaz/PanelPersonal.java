package interfaz;

import java.util.ArrayList;
import java.util.List;
import excepciones.ClubException;
import logica.ClubDeportivo;
import modelo.personal.*;
import modelo.personas.*;
import modelo.tipos.EstadoSolicitud;

public class PanelPersonal extends VistaGestion {
    public PanelPersonal(ClubDeportivo club, Persona persona) {
        super(club, persona);
        if (!(persona instanceof Empleado)) throw new IllegalArgumentException("Acceso de empleado.");
        boton("Consultar turnos", () -> {
            List<Turno> visibles = turnos();
            mostrar("Total de turnos: " + visibles.size());
            for (Turno t : visibles) mostrar(nombre(t));
        });
        boton("Solicitar cambio de turno", this::solicitar);
        boton("Consultar solicitudes", () -> {
            for (SolicitudCambioTurno s : club.getGestorPersonal().getSolicitudes())
                if (persona instanceof Administrador || s.getSolicitante() == persona)
                    mostrar(nombre(s.getTurnoActual()) + " -> " + nombre(s.getTurnoPropuesto()) + " | " + s.getEstado() + " | motivo: " + s.getMotivo() + " | respuesta: " + s.getObservacion());
        });
        if (persona instanceof Administrador) {
            boton("Asignar turno", () -> {
                List<Empleado> empleados = new ArrayList<>();
                for (Persona p : club.getGestorUsuarios().getPersonas())
                    if (p instanceof Empleado) empleados.add((Empleado) p);
                Empleado elegido = seleccionar("Empleado", empleados, Persona::getNombre);
                club.getGestorPersonal().asignarTurno(turno(elegido));
            });
            boton("Resolver cambio", this::resolver);
        }
    }

    private String nombre(Turno t) {
        return t.getId() + " | " + t.getEmpleado().getNombre() + " | " + t.getFecha() + " " + t.getHoraInicio() + "-" + t.getHoraFin();
    }

    private List<Turno> turnos() {
        List<Turno> resultado = new ArrayList<>();
        for (Turno t : club.getGestorPersonal().getTurnos())
            if (persona instanceof Administrador || t.getEmpleado() == persona) resultado.add(t);
        return resultado;
    }

    private Turno turno(Empleado empleado) throws ClubException {
        return new Turno(texto("Código de turno"), pedirFecha("Fecha"), hora("Inicio"), hora("Fin"), empleado);
    }

    private void solicitar() throws ClubException {
        List<Turno> propios = new ArrayList<>();
        for (Turno t : turnos()) if (t.getEmpleado() == persona) propios.add(t);
        Turno actual = seleccionar("Turno actual", propios, this::nombre);
        Turno propuesto = turno((Empleado) persona);
        club.getGestorPersonal().solicitarCambio((Empleado) persona, actual, propuesto, texto("Motivo"));
    }

    private void resolver() throws ClubException {
        List<SolicitudCambioTurno> pendientes = new ArrayList<>();
        for (SolicitudCambioTurno s : club.getGestorPersonal().getSolicitudes())
            if (s.getEstado() == EstadoSolicitud.PENDIENTE) pendientes.add(s);
        SolicitudCambioTurno elegida = seleccionar("Solicitud", pendientes,
                s -> nombre(s.getTurnoActual()) + " -> " + nombre(s.getTurnoPropuesto()) + " | " + s.getMotivo());
        if (confirmar("¿Aprobar el cambio? No = rechazar."))
            club.getGestorPersonal().aprobarCambio(elegida, (Administrador) persona);
        else club.getGestorPersonal().rechazarCambio(elegida, (Administrador) persona, texto("Motivo del rechazo"));
    }
}
