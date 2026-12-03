package reportes;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import excepciones.ClubException;
import logica.ClubDeportivo;
import modelo.actividades.*;
import modelo.deportes.Equipo;
import modelo.personas.Socio;
import modelo.tipos.EstadoAsistencia;
import modelo.torneos.*;

public class IndicadoresDeportivos {
    public enum Tipo { TODOS, INTERNOS, OFICIALES, TORNEOS }
    public enum Resultado { VICTORIAS, DERROTAS, EMPATES }
    private final ClubDeportivo club;

    public IndicadoresDeportivos(ClubDeportivo club) {
        this.club = club;
    }

    private void validar(Equipo equipo, LocalDate desde, LocalDate hasta) throws ClubException {
        if (equipo == null || desde == null || hasta == null || hasta.isBefore(desde))
            throw new ClubException("Seleccione un equipo y un periodo válido.");
    }

    public Map<Resultado,Integer> resultados(Equipo equipo, LocalDate desde, LocalDate hasta, Tipo tipo) throws ClubException {
        validar(equipo, desde, hasta);
        Map<Resultado,Integer> totales = new EnumMap<>(Resultado.class);
        for (Resultado resultado : Resultado.values()) totales.put(resultado, 0);
        for (Partido partido : club.getGestorReportes().consultarResultados(desde, hasta)) {
            int signo = Integer.compare(partido.getMarcadorPropio(), partido.getMarcadorRival());
            if (partido instanceof PartidoInterno && (tipo == Tipo.TODOS || tipo == Tipo.INTERNOS)) {
                PartidoInterno interno = (PartidoInterno) partido;
                if (interno.getVisitante() == equipo) signo = -signo;
                else if (interno.getLocal() != equipo) continue;
            } else if (partido instanceof PartidoOficial && (tipo == Tipo.TODOS || tipo == Tipo.OFICIALES)) {
                if (((PartidoOficial) partido).getInscripcion().getEquipo() != equipo) continue;
            } else continue;
            sumar(totales, signo);
        }
        if (tipo == Tipo.TODOS || tipo == Tipo.TORNEOS) {
            for (Torneo torneo : club.getGestorTorneos().getTorneos()) {
                HistorialTorneo historial = torneo.getHistorial();
                List<InscripcionTorneo> inscritos = new ArrayList<>(historial.getInscripciones());
                inscritos.addAll(historial.getInscripcionesRetiradas());
                Set<String> codigos = new HashSet<>();
                for (InscripcionTorneo inscrito : inscritos)
                    if (inscrito.getEquipo() == equipo) codigos.add(inscrito.getCodigo());
                for (EncuentroTorneo encuentro : historial.getEncuentros()) {
                    LocalDate fecha = encuentro.getFechaHora().toLocalDate();
                    if (fecha.isBefore(desde) || fecha.isAfter(hasta) || encuentro.getEstado() != EstadoEncuentro.FINALIZADO) continue;
                    if (codigos.contains(encuentro.getCodigoInscripcionA()) || codigos.contains(encuentro.getCodigoInscripcionB())) {
                        int signo = encuentro.isEmpate() ? 0 : codigos.contains(encuentro.getCodigoInscripcionGanadora()) ? 1 : -1;
                        sumar(totales, signo);
                    }
                }
            }
        }
        return totales;
    }

    private void sumar(Map<Resultado,Integer> totales, int signo) {
        Resultado resultado = signo == 0 ? Resultado.EMPATES : signo > 0 ? Resultado.VICTORIAS : Resultado.DERROTAS;
        totales.merge(resultado, 1, Integer::sum);
    }

    public Map<LocalDate,Integer> asistencia(Equipo equipo, LocalDate desde, LocalDate hasta) throws ClubException {
        validar(equipo, desde, hasta);
        if (java.time.temporal.ChronoUnit.DAYS.between(desde, hasta) > 3660) throw new ClubException("Seleccione un periodo de hasta diez años.");
        Map<LocalDate,Integer> semanas = new LinkedHashMap<>();
        LocalDate lunes = desde.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        for (LocalDate semana = lunes; !semana.isAfter(hasta); semana = semana.plusWeeks(1))
            semanas.put(semana, null);
        for (SesionEntrenamiento sesion : club.getGestorDeportivo().getSesiones()) {
            LocalDate fecha = sesion.getFecha();
            if (fecha.isBefore(desde) || fecha.isAfter(hasta) || !sesion.bloqueaInstalacion()) continue;
            LocalDate semana = fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            for (RegistroAsistencia registro : sesion.getRegistros()) {
                if (sesion.perteneceAlEquipo(registro.getJugador(), equipo)) {
                    int presentes = registro.getEstado() == EstadoAsistencia.FALTO ? 0 : 1;
                    semanas.merge(semana, presentes, Integer::sum);
                }
            }
        }
        return semanas;
    }
}
