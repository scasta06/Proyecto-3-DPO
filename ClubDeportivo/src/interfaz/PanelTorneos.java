package interfaz;
import java.time.*;
import java.util.List;
import java.util.ArrayList;
import excepciones.ClubException;
import logica.ClubDeportivo;
import modelo.personas.*;
import modelo.deportes.*;
import modelo.tipos.Categoria;
import modelo.torneos.*;
import modelo.torneos.TablaPosicionesTorneo.Fila;
import modelo.comercio.BonoTorneo;

class PanelTorneos extends Formulario {
    PanelTorneos(ClubDeportivo club, Persona persona) {
        super(club, persona);
        boton("Consultar torneo y posiciones", () -> mostrarDetalle(elegirTorneo()));
        if (persona instanceof Administrador) {
            boton("Crear torneo", this::crearTorneo);
            boton("Listar torneos", this::listarTorneos);
            boton("Liberar cupos preferenciales", () -> club.getGestorTorneos().liberarCuposPreferenciales(elegirTorneo().getCodigo()));
            boton("Iniciar torneo", () -> club.getGestorTorneos().iniciarTorneo(elegirTorneo().getCodigo()));
            boton("Finalizar torneo", () -> club.getGestorTorneos().finalizarTorneo(elegirTorneo().getCodigo()));
            boton("Programar encuentro", () -> programarEncuentro(elegirTorneo().getHistorial()));
            boton("Registrar victoria", () -> registrarVictoria(elegirTorneo().getHistorial()));
            boton("Registrar empate", () -> registrarEmpate(elegirTorneo().getHistorial()));
            boton("Entregar premios", this::premios);
            boton("Registrar participante externo", this::externo);
        } else {
            boton("Inscribirse en torneo", this::inscribir);
            boton("Retirar inscripción", () -> elegirTorneo().getHistorial().retirarInscripcion(leerTexto("Código de inscripción"), persona));
            boton("Consultar mis premios", this::misPremios);
        }
    }
    private void crearTorneo() throws ClubException
    {
        List<Deporte> deportes =
            club.getGestorDeportivo().getDeportes();

        if (deportes.isEmpty())
        {
            throw new ClubException("No hay deportes registrados");
        }

        String codigo = leerTexto("Código único: ");
        String nombre = leerTexto("Nombre del torneo: ");

        Deporte deporte = seleccionar("Deporte", deportes, Deporte::getNombre);

        Categoria categoria = null;
        String nivel = null;
        ModalidadTorneo modalidad;

        if (deporte.isEsDeConjunto())
        {
            modalidad = ModalidadTorneo.EQUIPOS;
            categoria = elegirEnum("Categoría", Categoria.values());
        }
        else
        {
            modalidad = seleccionar("Modalidad", List.of(ModalidadTorneo.INDIVIDUAL, ModalidadTorneo.DOBLES), Enum::name);
            nivel = seleccionar("Nivel", List.of("Principiante", "Intermedio", "Avanzado"), valor -> valor);
        }

        TipoTorneo tipo = elegirEnum(
            "Tipo de torneo", TipoTorneo.values());

        LocalDate inicio = LocalDate.parse(
            leerTexto("Fecha inicial (AAAA-MM-DD): "));

        LocalDate fin = LocalDate.parse(
            leerTexto("Fecha final (AAAA-MM-DD): "));

        int cupos = Integer.parseInt(
            leerTexto(
                "Cantidad de cupos (jugadores, parejas o equipos): "));

        double tarifa = 0;

        if (tipo == TipoTorneo.COMPETITIVO)
        {
            tarifa = Double.parseDouble(
                leerTexto(
                    "Tarifa de inscripción (ejemplo: 25000): "));
        }

        Torneo torneo = new Torneo(
            codigo, nombre, deporte, categoria, nivel,
            tipo, modalidad, inicio, fin, cupos, tarifa
        );

        club.getGestorTorneos().registrarTorneo(torneo);

        mostrar("\nTorneo registrado correctamente.");
        mostrarDetalle(torneo);
    }

    private void listarTorneos()
    {
        List<Torneo> torneos = club.getGestorTorneos().getTorneos();

        if (torneos.isEmpty())
        {
            mostrar("No hay torneos registrados.");
            return;
        }

        mostrar("\n--- TORNEOS REGISTRADOS ---");

        for (Torneo torneo : torneos)
        {
            mostrar(
                torneo.getCodigo() + " | "
                + torneo.getNombre() + " | "
                + torneo.getTipo() + " | "
                + torneo.getEstado()
            );
        }
    }

    private void mostrarDetalle(Torneo torneo) throws ClubException
    {
        mostrar("\n--- DATOS DEL TORNEO ---");
        mostrar("Código: " + torneo.getCodigo());
        mostrar("Nombre: " + torneo.getNombre());
        mostrar(
            "Deporte: " + torneo.getDeporte().getNombre());
        mostrar("Tipo: " + torneo.getTipo());
        mostrar("Modalidad: " + torneo.getModalidad());
        mostrar("Estado: " + torneo.getEstado());

        if (torneo.getDeporte().isEsDeConjunto())
        {
            mostrar("Categoría: " + torneo.getCategoria());
        }
        else
        {
            mostrar("Nivel: " + torneo.getNivel());
        }

        mostrar("Inicio: " + torneo.getFechaInicio());
        mostrar("Fin: " + torneo.getFechaFin());
        mostrar("Tarifa: " + torneo.getTarifaInscripcion());
        mostrar(
            "Capacidad total: " + torneo.getCuposTotales());
        mostrar(
            "Capacidad reservada para preferenciales: "
            + torneo.getCuposReservadosParaPreferenciales());
        mostrar(
            "Capacidad habilitada para regulares: "
            + torneo.getCuposHabilitadosParaRegulares());
        mostrar(
            "Estas capacidades no descuentan las inscripciones.");
        historial(torneo);
    }

    private String leerTexto(String mensaje)
    {
        String texto = pedirCadena(mensaje);

        if (texto.isEmpty())
        {
            throw new IllegalArgumentException(
                "Debe ingresar un valor");
        }

        return texto;
    }

    private int leerOpcion(String mensaje, int cantidad)
    {
        int opcion = Integer.parseInt(leerTexto(mensaje));

        if (opcion < 1 || opcion > cantidad)
        {
            throw new IllegalArgumentException(
                "Seleccione una opción entre 1 y " + cantidad);
        }

        return opcion;
    }

    private <T extends Enum<T>> T elegirEnum(String titulo, T[] opciones) throws ClubException {
        return seleccionar(titulo, java.util.Arrays.asList(opciones), Enum::name);
    }

    private Torneo elegirTorneo() throws ClubException {
        return seleccionar("Torneo", club.getGestorTorneos().getTorneos(), t -> t.getCodigo() + " · " + t.getNombre());
    }

    private void inscribir() throws ClubException
    {
        Torneo torneo = elegirTorneo();
        List<Persona> participantes = new ArrayList<Persona>();
        participantes.add(persona);
        Equipo equipo = null;
        if (torneo.getModalidad() == ModalidadTorneo.EQUIPOS)
        {
            for (Equipo candidato : club.getGestorDeportivo().getEquipos())
                if (candidato.getJugadoresActivos().contains(persona)) mostrar(candidato.getNombre());
            String nombre = pedirCadena("Nombre del equipo: ");
            for (Equipo candidato : club.getGestorDeportivo().getEquipos())
                if (candidato.getNombre().equalsIgnoreCase(nombre) && candidato.getJugadoresActivos().contains(persona)) equipo = candidato;
            if (equipo == null)
            {
                if (!(persona instanceof modelo.personas.ParticipanteExterno)) throw new ClubException("Debe pertenecer al equipo");
                for (String documento : pedirCadena("Documentos de los demás integrantes separados por coma: ").split(","))
                    participantes.add(club.getGestorUsuarios().buscarPersona(documento.trim()));
            }
            else
            {
                participantes.clear();
                participantes.addAll(equipo.getJugadoresActivos());
            }
        }
        else if (torneo.getModalidad() == ModalidadTorneo.DOBLES)
            participantes.add(club.getGestorUsuarios().buscarPersona(pedirCadena("Documento de la pareja: ")));
        String codigo = pedirCadena("Código único de inscripción: ");
        String nombre = pedirCadena("Nombre de la participación: ");
        mostrar("Tarifa por inscripción: " + (persona instanceof modelo.personas.Empleado ? 0 : torneo.getTarifaInscripcion()));
        if (!pedirCadena("Confirmar inscripción y pago (SI): ").equalsIgnoreCase("SI")) return;
        club.getGestorTorneos().inscribir(club, torneo.getCodigo(), codigo, nombre, participantes, equipo);
        mostrar("Inscripción confirmada.");
    }

    private void programarEncuentro(HistorialTorneo historial)
            throws ClubException
    {
        if (historial.getInscripciones().size() < 2)
        {
            throw new ClubException(
                "Se requieren al menos dos inscripciones registradas");
        }

        mostrar("\nInscripciones registradas:");

        for (InscripcionTorneo inscripcion : historial.getInscripciones())
        {
            mostrar(
                inscripcion.getCodigo() + " | "
                + inscripcion.getNombreParticipacion());
        }

        String codigo = leerTexto("Código único del encuentro: ");
        String codigoA = leerTexto("Código de la primera inscripción: ");
        String codigoB = leerTexto("Código de la segunda inscripción: ");

        LocalDate fecha = LocalDate.parse(
            leerTexto("Fecha (AAAA-MM-DD): "));

        LocalTime hora = LocalTime.parse(
            leerTexto("Hora (HH:mm, ejemplo 14:30): "));

        EncuentroTorneo encuentro = new EncuentroTorneo(
            codigo,
            codigoA,
            codigoB,
            LocalDateTime.of(fecha, hora)
        );

        historial.agregarEncuentro(encuentro);

        mostrar("Encuentro programado correctamente.");
    }

    private void registrarVictoria(HistorialTorneo historial)
            throws ClubException
    {
        String codigo = leerTexto("Código del encuentro: ");

        EncuentroTorneo encuentro = historial.buscarEncuentro(codigo);

        mostrarParticipantes(historial, encuentro);

        String ganador = leerTexto("Código de la inscripción ganadora: ");
        String resultado = leerTexto(
            "Resultado (ejemplo: 6-4, 6-3 o 2-1): ");

        historial.registrarVictoria(codigo, ganador, resultado);

        mostrar("Victoria registrada correctamente.");
    }

    private void registrarEmpate(HistorialTorneo historial)
            throws ClubException
    {
        String codigo = leerTexto("Código del encuentro: ");

        EncuentroTorneo encuentro = historial.buscarEncuentro(codigo);

        mostrarParticipantes(historial, encuentro);

        String resultado = leerTexto("Resultado del empate: ");

        historial.registrarEmpate(codigo, resultado);

        mostrar("Empate registrado correctamente.");
    }

    private void mostrarParticipantes(
            HistorialTorneo historial,
            EncuentroTorneo encuentro) throws ClubException
    {
        InscripcionTorneo a = historial.buscarInscripcion(
            encuentro.getCodigoInscripcionA());

        InscripcionTorneo b = historial.buscarInscripcion(
            encuentro.getCodigoInscripcionB());

        mostrar(
            a.getCodigo() + ": " + a.getNombreParticipacion());

        mostrar(
            b.getCodigo() + ": " + b.getNombreParticipacion());
    }

    private void historial(Torneo torneo) throws ClubException
    {
        HistorialTorneo historial = torneo.getHistorial();

        mostrar("\n--- HISTORIAL DEL TORNEO ---");
        mostrar(
            torneo.getCodigo() + " - " + torneo.getNombre());
        mostrar("Estado: " + torneo.getEstado());

        mostrar("\nParticipaciones registradas:");

        if (historial.getInscripciones().isEmpty())
        {
            mostrar("No hay inscripciones registradas.");
        }

        for (InscripcionTorneo inscripcion : historial.getInscripciones())
        {
            mostrar(
                inscripcion.getCodigo() + " | "
                + inscripcion.getNombreParticipacion() + " | "
                + inscripcion.getModalidad());

            for (Persona persona : inscripcion.getParticipantes())
            {
                mostrar(
                    "  Participante: " + persona.getNombre());
            }
        }

        mostrar("\nEncuentros en orden cronológico:");

        if (historial.getEncuentros().isEmpty())
        {
            mostrar("No hay encuentros registrados.");
        }

        for (EncuentroTorneo encuentro : historial.getEncuentros())
        {
            String nombreA = historial.buscarInscripcion(
                encuentro.getCodigoInscripcionA())
                .getNombreParticipacion();

            String nombreB = historial.buscarInscripcion(
                encuentro.getCodigoInscripcionB())
                .getNombreParticipacion();

            mostrar(
                encuentro.getCodigo() + " | "
                + encuentro.getFechaHora() + " | "
                + nombreA + " vs. " + nombreB);

            mostrar("  Estado: " + encuentro.getEstado());

            if (encuentro.getEstado() == EstadoEncuentro.FINALIZADO)
            {
                mostrar(
                    "  Resultado: " + encuentro.getResultado());

                if (encuentro.isEmpate())
                {
                    mostrar("  Empate.");
                }
                else
                {
                    String ganador = historial.buscarInscripcion(
                        encuentro.getCodigoInscripcionGanadora())
                        .getNombreParticipacion();

                    mostrar("  Ganador: " + ganador);
                }
            }
        }

        for (InscripcionTorneo retirada : historial.getInscripcionesRetiradas())
            mostrar("Retirada: " + retirada.getCodigo() + " | " + retirada.getNombreParticipacion() + " | importe liberado: " + retirada.getValorPagado());
        mostrarPosiciones(torneo);
    }

    private void mostrarPosiciones(Torneo torneo)
            throws ClubException
    {
        List<Fila> tabla = TablaPosicionesTorneo.calcular(torneo);

        mostrar("\n--- POSICIONES POR PUNTOS ---");

        if (tabla.isEmpty())
        {
            mostrar("No hay participantes para clasificar.");
            return;
        }

        mostrar(
            "Pos. | Participación | PJ | PG | PE | PP | Puntos");

        for (Fila fila : tabla)
        {
            mostrar(
                fila.getPosicion() + " | "
                + fila.getNombre() + " | "
                + fila.getJugados() + " | "
                + fila.getGanados() + " | "
                + fila.getEmpatados() + " | "
                + fila.getPerdidos() + " | "
                + fila.getPuntos());
        }

        mostrar(
            "Igualdad de puntos: posición compartida. "
            + "Esta tabla no asigna premios.");
    }
    private void premios() throws ClubException {
        Torneo torneo = club.getGestorTorneos().buscarTorneo(leerTexto("Código del torneo: "));
        if (torneo.getTipo() == TipoTorneo.RECREATIVO)
            club.getGestorTorneos().entregarBonos(torneo.getCodigo(), Double.parseDouble(leerTexto("Porcentaje del bono: ")));
        else mostrar(club.getGestorTorneos().entregarPremiosDinero(torneo.getCodigo()));
        mostrar("Premios registrados.");
    }
    private void externo() throws ClubException {
        modelo.personas.ParticipanteExterno externo = new modelo.personas.ParticipanteExterno(
            leerTexto("Documento: "), leerTexto("Nombre: "), LocalDate.parse(leerTexto("Nacimiento (AAAA-MM-DD): ")),
            leerTexto("Login: "), leerTexto("Contraseña: "), leerTexto("Universitario (SI/NO): ").equalsIgnoreCase("SI"));
        List<Deporte> deportes = club.getGestorDeportivo().getDeportes();
        for (int i = 0; i < deportes.size(); i++) mostrar((i + 1) + ". " + deportes.get(i).getNombre());
        Deporte elegido = deportes.get(leerOpcion("Deporte o disciplina: ", deportes.size()) - 1);
        if (!elegido.isEsDeConjunto()) externo.asignarNivel(elegido, leerOpcion("Nivel (1 a 3): ", 3));
        club.getGestorUsuarios().registrarExterno(externo);
        mostrar("Participante registrado; puede entrar por la aplicación de socios.");
    }
    private void misPremios() throws ClubException {
                    for (BonoTorneo bono : club.getGestorTorneos().consultarBonos(persona))
                        mostrar(bono.getCodigo() + " | " + bono.getPorcentaje() + "% | usado: " + bono.isUsado());
                    for (Torneo torneo : club.getGestorTorneos().getTorneos())
                    {
                        Double premio = club.getGestorTorneos().consultarPremiosDinero(torneo.getCodigo()).get(persona.getDocumento());
                        if (premio != null) mostrar(torneo.getNombre() + " | premio: " + premio);
                    }
                    }
}
