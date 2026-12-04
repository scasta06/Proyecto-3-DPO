package interfaz;

import java.time.LocalDate;
import java.util.List;
import excepciones.ClubException;
import logica.ClubDeportivo;
import modelo.actividades.Instalacion;
import modelo.deportes.Deporte;
import modelo.personas.*;
import modelo.tipos.TipoSancion;

public class PanelAdministracion extends VistaGestion {
    public PanelAdministracion(ClubDeportivo club, Persona persona) {
        super(club, persona);
        if (!(persona instanceof Administrador)) throw new IllegalArgumentException("Acceso de administrador.");
        boton("Consultar usuarios", this::usuarios);
        boton("Registrar usuario", this::registrar);
        boton("Dar de baja socio", () -> {
            Socio elegido = socio();
            if (confirmar("¿Dar de baja a " + elegido.getNombre() + "?"))
                club.getGestorUsuarios().darDeBajaSocio(elegido.getDocumento());
        });
        boton("Asignar nivel", this::nivel);
        boton("Sancionar socio", () -> {
            Socio elegido = socio();
            String motivo = texto("Motivo");
            TipoSancion tipo = enumeracion("Tipo", TipoSancion.values());
            LocalDate inicio = pedirFecha("Desde"), fin = pedirFecha("Hasta");
            Deporte deporte = tipo == TipoSancion.SUSPENSION_DEPORTIVA ? deporte() : null;
            club.getGestorUsuarios().sancionar(elegido, motivo, tipo, inicio, fin, deporte);
        });
        boton("Consultar instalaciones", this::instalaciones);
        boton("Registrar instalación", () -> {
            Instalacion nueva = new Instalacion(texto("Código"), texto("Nombre"), pedirEntero("Capacidad"), hora("Apertura"), hora("Cierre"), deporte());
            nueva.setTechada(confirmar("¿Es techada?"));
            club.getGestorInstalaciones().registrarInstalacion(nueva);
        });
        boton("Cambiar mantenimiento", () -> {
            Instalacion elegida = seleccionar("Instalación", club.getGestorInstalaciones().getInstalaciones(), Instalacion::getNombre);
            boolean mantener = confirmar("¿Poner en mantenimiento a " + elegida.getNombre() + "? No = habilitar.");
            elegida.setEnMantenimiento(mantener);
            mostrar(elegida.getNombre() + " | mantenimiento: " + mantener);
        });
        boton("Especialidad de entrenador", () -> {
            Entrenador elegido = seleccionar("Entrenador", club.getGestorUsuarios().getEntrenadores(), Persona::getNombre);
            elegido.agregarEspecialidad(deporte());
        });
    }

    private void usuarios() {
        for (Persona p : club.getGestorUsuarios().getPersonas())
            mostrar(p.getDocumento() + " | " + p.getNombre() + " | " + p.getTipo() + (p instanceof Socio ? " | activo: " + ((Socio) p).isActivo() : ""));
    }

    private void instalaciones() {
        for (Instalacion i : club.getGestorInstalaciones().getInstalaciones())
            mostrar(i.getCodigo() + " | " + i.getNombre() + " | " + i.getDeporte().getNombre() + " | " + i.getHoraApertura() + "-" + i.getHoraCierre() + " | mantenimiento: " + i.isEnMantenimiento());
    }

    private void nivel() throws ClubException {
        Persona elegida = seleccionar("Participante", club.getGestorUsuarios().getPersonas(), p -> p.getDocumento() + " | " + p.getNombre());
        if (!(elegida instanceof Socio) && !(elegida instanceof ParticipanteExterno))
            throw new ClubException("Seleccione un socio o participante externo.");
        Deporte disciplina = deporte();
        int nivel = pedirEntero("Nivel: 1 principiante, 2 intermedio, 3 avanzado");
        if (elegida instanceof Socio) ((Socio) elegida).asignarNivel(disciplina, nivel);
        else ((ParticipanteExterno) elegida).asignarNivel(disciplina, nivel);
    }

    private void registrar() throws ClubException {
        String tipo = elegir("Rol", List.of("Socio", "Entrenador", "Fisioterapeuta", "Administrador", "Externo"));
        String documento = texto("Documento"), nombre = texto("Nombre");
        LocalDate nacimiento = pedirFecha("Nacimiento");
        String login = texto("Usuario"), clave = texto("Contraseña");
        if (tipo.equals("Socio")) {
            club.getGestorUsuarios().registrarSocio(new Socio(documento, nombre, nacimiento, login, clave, texto("Número de socio")));
        } else if (tipo.equals("Externo")) {
            ParticipanteExterno externo = new ParticipanteExterno(documento, nombre, nacimiento, login, clave, confirmar("¿Es universitario?"));
            Deporte disciplina = deporte();
            if (!disciplina.isEsDeConjunto()) externo.asignarNivel(disciplina, pedirEntero("Nivel 1 a 3"));
            club.getGestorUsuarios().registrarExterno(externo);
        } else {
            String codigo = texto("Código de empleado");
            Empleado nuevo;
            if (tipo.equals("Entrenador")) {
                Entrenador entrenador = new Entrenador(documento, nombre, nacimiento, login, clave, codigo, texto("Licencia"));
                entrenador.agregarEspecialidad(deporte());
                nuevo = entrenador;
            } else if (tipo.equals("Fisioterapeuta")) {
                nuevo = new Fisioterapeuta(documento, nombre, nacimiento, login, clave, codigo, texto("Tarjeta profesional"));
            } else {
                nuevo = new Administrador(documento, nombre, nacimiento, login, clave, codigo, texto("Cargo"));
            }
            club.getGestorUsuarios().registrarEmpleado(nuevo);
        }
    }
}