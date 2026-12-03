package interfaz;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import excepciones.ClubException;
import logica.ClubDeportivo;
import modelo.personas.*;
import modelo.deportes.*;
import modelo.actividades.*;
import modelo.competencias.*;
import modelo.personal.*;
import modelo.comercio.*;
import modelo.tipos.*;

class PanelOperaciones extends Formulario {
    PanelOperaciones(ClubDeportivo club, Persona persona) {
        super(club, persona);
        if (persona instanceof Socio) {
            boton("Inscribirse en academia", this::inscribirAcademia);
            boton("Programar práctica", this::practica);
            boton("Consultar ranking", this::ranking);
            boton("Mis entrenamientos", this::misEntrenamientos);
            boton("Historial de partidos", this::miHistorial);
            boton("Mis equipos", this::misEquipos);
            boton("Clasificación de competencia", this::clasificacion);
        }
        if (persona instanceof Administrador) {
            boton("Crear equipo", this::crearEquipo);
            boton("Inscribir jugador", this::agregarJugador);
            boton("Dar de baja equipo", this::bajaEquipo);
            boton("Crear competencia", this::crearCompetencia);
            boton("Inscribir equipo en competencia", this::inscribirEquipo);
            boton("Programar partido oficial", this::partidoOficial);
            boton("Retirar jugador", this::retirarJugador);
            boton("Reporte deportivo", this::reporte);
            boton("Registrar rival", this::rival);
            boton("Gestionar fases y resultados externos", this::fases);
        }
        if (persona instanceof Entrenador) {
            boton("Programar entrenamiento", () -> entrenador(6, (Entrenador) persona));
            boton("Registrar asistencia", () -> entrenador(7, (Entrenador) persona));
            boton("Programar partido interno", () -> entrenador(8, (Entrenador) persona));
            boton("Editar alineación", () -> entrenador(9, (Entrenador) persona));
            boton("Registrar resultado", () -> entrenador(10, (Entrenador) persona));
            boton("Registrar estadísticas", () -> entrenador(11, (Entrenador) persona));
            boton("Resumen de entrenamientos", () -> mostrar(club.getGestorDeportivo().getSesiones().stream().filter(s -> s.getEntrenador() == persona).count()));
        }
    }
    private String nombre(Object objeto)
    {
        if (objeto instanceof Deporte) return ((Deporte)objeto).getNombre();
        if (objeto instanceof Equipo) return ((Equipo)objeto).getNombre();
        if (objeto instanceof Persona) return ((Persona)objeto).getDocumento() + " | " + ((Persona)objeto).getNombre();
        if (objeto instanceof Academia) return ((Academia)objeto).getNombre();
        if (objeto instanceof Instalacion) return ((Instalacion)objeto).getNombre();
        if (objeto instanceof Evento) return ((Evento)objeto).getId() + " | " + ((Evento)objeto).getFecha() + " " + ((Evento)objeto).getHoraInicio();
        if (objeto instanceof Competencia) return ((Competencia)objeto).getCodigo();
        if (objeto instanceof Producto) return ((Producto)objeto).getCodigo() + " | " + ((Producto)objeto).getNombre();
        if (objeto instanceof modelo.inventario.Ubicacion) return ((modelo.inventario.Ubicacion)objeto).getNombre();
        if (objeto instanceof Turno) return ((Turno)objeto).getId() + " | " + ((Turno)objeto).getFecha() + " " + ((Turno)objeto).getHoraInicio() + "-" + ((Turno)objeto).getHoraFin();
        if (objeto instanceof SolicitudCambioTurno) return nombre(((SolicitudCambioTurno)objeto).getSolicitante()) + " | " + ((SolicitudCambioTurno)objeto).getEstado() + " | " + ((SolicitudCambioTurno)objeto).getObservacion();
        if (objeto instanceof SugerenciaProducto) return nombre(((SugerenciaProducto)objeto).getProducto()) + " | " + ((SugerenciaProducto)objeto).getEstado();
        if (objeto instanceof InscripcionCompetencia) return ((InscripcionCompetencia)objeto).getCompetencia().nombreDe((InscripcionCompetencia)objeto);
        return objeto.toString();
    }


    private <T> T elegir(List<T> opciones) throws ClubException {
        return seleccionar("Seleccione una opción", opciones, this::nombre);
    }
    private Deporte deporte() throws ClubException { return elegir(club.getGestorDeportivo().getDeportes()); }
    private Equipo equipo() throws ClubException { return elegir(club.getGestorDeportivo().getEquipos()); }
    private Socio buscarSocio() throws ClubException { return club.getGestorUsuarios().buscarSocio(pedirCadena("Documento del socio: ")); }
    private LocalTime hora() { return LocalTime.parse(pedirCadena("Hora (HH:MM): ")); }

    private List<Socio> socios() throws ClubException
    {
        List<Socio> lista = new ArrayList<Socio>();
        for (String documento : pedirCadena("Documentos separados por coma: ").split(","))
            lista.add(club.getGestorUsuarios().buscarSocio(documento.trim()));
        return lista;
    }

    private List<Partido> partidos()
    {
        List<Partido> lista = new ArrayList<Partido>();
        lista.addAll(club.getGestorDeportivo().getPartidosPractica());
        lista.addAll(club.getGestorDeportivo().getPartidosInternos());
        for (Competencia competencia : club.getGestorCompetencias().getCompetencias()) lista.addAll(competencia.getPartidos());
        return lista;
    }

    private void entrenador(int opcion, Entrenador entrenador) throws ClubException
    {
        if (opcion == 6)
            club.getGestorDeportivo().programarEntrenamiento(entrenador, pedirFecha("Fecha: "), hora(), pedirEntero("Duración: "),
                elegir(club.getGestorInstalaciones().getInstalaciones()), socios());
        else if (opcion == 7)
        {
            List<SesionEntrenamiento> propias = new ArrayList<SesionEntrenamiento>();
            for (SesionEntrenamiento sesion : club.getGestorDeportivo().getSesiones()) if (sesion.getEntrenador() == entrenador) propias.add(sesion);
            SesionEntrenamiento sesion = elegir(propias);
            if (sesion.getFecha().atTime(sesion.getHoraFin()).isAfter(java.time.LocalDateTime.now())) throw new ClubException("La sesión todavía no ha terminado");
            Socio socio = elegir(sesion.getConvocados());
            EstadoAsistencia estado = EstadoAsistencia.valueOf(pedirCadena("ASISTIO/FALTO/LLEGO_TARDE: ").toUpperCase());
            int nota = pedirEntero("Nota 1 a 5 (0 sin nota): ");
            club.getGestorDeportivo().registrarAsistencia(entrenador, sesion, socio, estado, nota == 0 ? null : nota, pedirCadena("Comentario: "));
        }
        else if (opcion == 8)
        {
            Equipo local = equipo(), visitante = equipo();
            if (local.getEntrenador() != entrenador && visitante.getEntrenador() != entrenador) throw new ClubException("Debe dirigir uno de los equipos");
            club.getGestorDeportivo().programarPartidoInterno(local, visitante, pedirFecha("Fecha: "), hora());
        }
        else if (opcion >= 9 && opcion <= 11)
        {
            Partido partido = elegir(partidos());
            if (!entrenador.puedeEntrenar(partido.getDeporte())) throw new ClubException("No dirige esta disciplina");
            if (partido instanceof PartidoInterno && ((PartidoInterno)partido).getLocal().getEntrenador() != entrenador
                    && ((PartidoInterno)partido).getVisitante().getEntrenador() != entrenador)
                throw new ClubException("No es responsable de estos equipos");
            if (partido instanceof PartidoOficial && ((PartidoOficial)partido).getInscripcion().getEquipo() != null
                    && ((PartidoOficial)partido).getInscripcion().getEquipo().getEntrenador() != entrenador)
                throw new ClubException("No es responsable del equipo");
            if (opcion == 9)
            {
                boolean retirar = pedirCadena("Retirar de alineación (SI/NO): ").equalsIgnoreCase("SI");
                Socio jugador = buscarSocio();
                if (retirar) partido.quitarParticipante(jugador);
                else partido.agregarParticipante(jugador);
            }
            else if (opcion == 10)
            {
                if (partido.getFecha().atTime(partido.getHoraFin()).isAfter(java.time.LocalDateTime.now())) throw new ClubException("El partido todavía no ha terminado");
                int propio = pedirEntero("Marcador propio: "), rival = pedirEntero("Marcador rival: ");
                if (partido instanceof PartidoOficial) club.getGestorCompetencias().registrarResultado((PartidoOficial)partido, propio, rival);
                else partido.registrarResultado(propio, rival);
            }
            else
            {
                Socio jugador = elegir(partido.getParticipantes());
                java.util.Map<String, Integer> valores = new java.util.LinkedHashMap<String, Integer>();
                for (String dato : pedirCadena("Estadísticas clave=valor separadas por coma: ").split(","))
                {
                    String[] partes = dato.trim().split("=");
                    if (partes.length != 2) throw new ClubException("Formato de estadística inválido");
                    valores.put(partes[0].trim(), Integer.parseInt(partes[1].trim()));
                }
                club.getGestorDeportivo().registrarEstadistica(entrenador, partido, jugador, valores);
            }
        }
        else throw new ClubException("Opción inválida");
    }


    private void inscribirAcademia() throws ClubException {
        Socio socio = (Socio) persona;
        club.getGestorDeportivo().inscribirEnAcademia(socio, elegir(club.getGestorDeportivo().getAcademias()));
    }

    private void practica() throws ClubException {
        Socio socio = (Socio) persona;
        Deporte disciplina = deporte();
        if (pedirCadena("¿Dobles? (SI/NO): ").equalsIgnoreCase("SI"))
        {
            List<Socio> propios = new ArrayList<Socio>(); propios.add(socio); propios.add(buscarSocio());
            List<Socio> rivales = socios();
            club.getGestorDeportivo().programarDobles(propios, rivales, disciplina, pedirFecha("Fecha: "), hora());
        }
        else club.getGestorDeportivo().programarPartidoPractica(socio,
            club.getGestorUsuarios().buscarPersona(pedirCadena("Documento rival: ")), disciplina, pedirFecha("Fecha: "), hora());
    }

    private void ranking() throws ClubException {
        int posicion = 0;
        for (EntradaRanking entrada : club.getGestorDeportivo().consultarRanking(deporte()))
            mostrar(++posicion + ". " + entrada.getJugador().getNombre() + " | ELO: " + entrada.getPuntosRanking() + " | " + entrada.getAcumulados());
    }

    private void misEntrenamientos() throws ClubException {
        Socio socio = (Socio) persona;
        for (SesionEntrenamiento sesion : club.getGestorDeportivo().getSesiones())
            if (sesion.estaConvocado(socio))
            {
                mostrar(nombre(sesion));
                for (RegistroAsistencia registro : sesion.getRegistros())
                    if (registro.getJugador() == socio) mostrar(registro.getEstado() + " | nota: " + registro.getNotaDesempeno() + " | " + registro.getComentario());
            }
    }

    private void miHistorial() throws ClubException {
        Socio socio = (Socio) persona;
        LocalDate inicio = pedirFecha("Desde: "), fin = pedirFecha("Hasta: ");
        if (fin.isBefore(inicio)) throw new ClubException("Rango inválido");
        for (PartidoPractica partido : club.getGestorDeportivo().getPartidosPractica())
            if (partido.participo(socio) && !partido.getFecha().isBefore(inicio) && !partido.getFecha().isAfter(fin))
                mostrar(nombre(partido) + " | " + partido.getEstado() + " | " + partido.getMarcadorPropio() + "-" + partido.getMarcadorRival());
    }

    private void misEquipos() throws ClubException {
        Socio socio = (Socio) persona;
        for (Equipo equipo : club.getGestorDeportivo().getEquipos())
            if (equipo.esIntegrante(socio)) mostrar(equipo.getNombre() + " | " + equipo.getCategoria() + " | entrenador: " + equipo.getEntrenador().getNombre());
    }

    private void clasificacion() throws ClubException {
        Competencia competencia = elegir(club.getGestorCompetencias().getCompetencias());
        String grupo = pedirCadena("Grupo (vacío para todos): ");
        for (PosicionCompetencia posicionCompetencia : competencia.getClasificacionCompleta())
            if (grupo.isEmpty() || grupo.equalsIgnoreCase(posicionCompetencia.getGrupo()))
                mostrar(posicionCompetencia.getNombre() + " | grupo: " + posicionCompetencia.getGrupo() + " | puntos: " + posicionCompetencia.getPuntos() + " | partidos: " + posicionCompetencia.getJugados());
    }

    private void crearEquipo() throws ClubException {
        club.getGestorDeportivo().crearEquipo(new Equipo(pedirCadena("Nombre: "), Categoria.valueOf(pedirCadena("Categoría " + java.util.Arrays.toString(Categoria.values()) + ": ").toUpperCase()),
            pedirEntero("Capacidad: "), deporte(), elegir(club.getGestorUsuarios().getEntrenadores())));
    }

    private void agregarJugador() throws ClubException {
        club.getGestorDeportivo().inscribirEnEquipo(buscarSocio(), equipo(), pedirCadena("Posición: "), pedirEntero("Camiseta: "));
    }

    private void bajaEquipo() throws ClubException {
        club.getGestorDeportivo().darDeBajaEquipo(equipo());
    }

    private void crearCompetencia() throws ClubException {
        club.getGestorCompetencias().registrarCompetencia(new Competencia(pedirCadena("Código: "), pedirCadena("Nombre: "), pedirCadena("Organizador: "), deporte(),
            Categoria.valueOf(pedirCadena("Categoría " + java.util.Arrays.toString(Categoria.values()) + ": ").toUpperCase()),
            FormatoCompetencia.valueOf(pedirCadena("Formato " + java.util.Arrays.toString(FormatoCompetencia.values()) + ": ").toUpperCase()),
            pedirFecha("Inicio: "), pedirFecha("Fin: "), pedirFecha("Cierre inscripción: ")));
    }

    private void inscribirEquipo() throws ClubException {
        club.getGestorCompetencias().inscribirEquipo(elegir(club.getGestorCompetencias().getCompetencias()), equipo(), socios());
    }

    private void partidoOficial() throws ClubException {
        Competencia competencia = elegir(club.getGestorCompetencias().getCompetencias());
        club.getGestorCompetencias().programarPartido(competencia, elegir(competencia.getInscripciones()), pedirCadena("Rival: "), pedirFecha("Fecha: "), hora(), pedirCadena("Local (SI/NO): ").equalsIgnoreCase("SI"));
    }

    private void retirarJugador() throws ClubException {
        club.getGestorDeportivo().retirarJugador(equipo(), buscarSocio());
    }

    private void reporte() throws ClubException {
        Socio consultado = buscarSocio();
        LocalDate inicio = pedirFecha("Desde: "), fin = pedirFecha("Hasta: ");
        for (RegistroAsistencia registro : club.getGestorReportes().consultarAsistencia(consultado, inicio, fin))
            mostrar(registro.getEstado() + " | " + registro.getNotaDesempeno() + " | " + registro.getComentario());
        for (Partido partido : club.getGestorReportes().consultarResultados(inicio, fin))
            if (partido.participo(consultado)) mostrar(nombre(partido) + " | " + partido.getMarcadorPropio() + "-" + partido.getMarcadorRival());
        for (EntradaRanking entrada : club.getGestorDeportivo().consultarRanking(deporte()))
            if (entrada.getJugador() == consultado) mostrar("Evolución ELO: " + entrada.getHistorialPuntos());
    }

    private void rival() throws ClubException {
        club.getGestorCompetencias().registrarRival(elegir(club.getGestorCompetencias().getCompetencias()), pedirCadena("Institución: "), pedirCadena("Grupo: "));
    }

    private void fases() throws ClubException {
        Competencia seleccionada = elegir(club.getGestorCompetencias().getCompetencias());
        String accionCompetencia = pedirCadena("1. Resultado externo / 2. Asignar grupo / 3. Iniciar eliminación / 4. Finalizar: ");
        if (accionCompetencia.equals("1")) club.getGestorCompetencias().registrarResultadoExterno(seleccionada,
            pedirCadena("Código partido: "), pedirCadena("Local: "), pedirCadena("Visitante: "), pedirEntero("Marcador local: "), pedirEntero("Marcador visitante: "));
        else if (accionCompetencia.equals("2")) seleccionada.asignarGrupo(pedirCadena("Participante: "), pedirCadena("Grupo: "));
        else if (accionCompetencia.equals("3")) seleccionada.iniciarEliminacion(pedirEntero("Clasificados por grupo: "));
        else if (accionCompetencia.equals("4")) seleccionada.finalizar();
        else throw new ClubException("Opción inválida");
    }
}
