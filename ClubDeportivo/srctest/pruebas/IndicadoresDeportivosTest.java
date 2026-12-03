package pruebas;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import javax.swing.*;
import logica.ClubDeportivo;
import modelo.actividades.*;
import modelo.deportes.Equipo;
import modelo.personas.*;
import modelo.tipos.EstadoAsistencia;
import reportes.IndicadoresDeportivos;
import reportes.IndicadoresDeportivos.Resultado;
import reportes.IndicadoresDeportivos.Tipo;
import interfaz.AplicacionDeportiva;

class IndicadoresDeportivosTest {
    private ClubDeportivo club;
    private Equipo local;
    private IndicadoresDeportivos indicadores;
    private LocalDate lunes;

    @BeforeEach void preparar() throws Exception {
        club = DatosPrueba.crear();
        local = club.getGestorDeportivo().getEquipos().get(0);
        indicadores = new IndicadoresDeportivos(club);
        lunes = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    }

    @Test void registraAsistenciaSinPerderElHistorialAlRetirarJugador() throws Exception {
        Socio jugador = local.getJugadoresActivos().get(0);
        Instalacion cancha = club.getGestorInstalaciones().getInstalaciones().get(0);
        for (int semana = 0; semana < 2; semana++) {
            SesionEntrenamiento sesion = club.getGestorDeportivo().programarEntrenamiento(local.getEntrenador(),
                    lunes.plusWeeks(semana), LocalTime.NOON, 60, cancha, List.of(jugador));
            sesion.registrarAsistencia(jugador, semana == 0 ? EstadoAsistencia.LLEGO_TARDE : EstadoAsistencia.FALTO, null, "");
        }
        local.retirarJugador(jugador);
        var serie = indicadores.asistencia(local, lunes, lunes.plusWeeks(2));
        assertEquals(1, serie.get(lunes));
        assertEquals(0, serie.get(lunes.plusWeeks(1)));
        assertNull(serie.get(lunes.plusWeeks(2)));
    }

    @Test void cuentaVisitanteEmpateYPendiente() throws Exception {
        Equipo rival = new Equipo("Visitantes", local.getCategoria(), 22, local.getDeporte(), local.getEntrenador());
        club.getGestorDeportivo().crearEquipo(rival);
        List<Socio> plantilla = local.getJugadoresActivos();
        for (int i = 0; i < 7; i++) {
            Socio jugador = plantilla.get(i);
            local.retirarJugador(jugador);
            club.getGestorDeportivo().inscribirEnEquipo(jugador, rival, "Defensa", i + 1);
        }
        for (int i = 0; i < 3; i++) {
            PartidoInterno partido = club.getGestorDeportivo().programarPartidoInterno(local, rival, lunes.plusDays(i), LocalTime.NOON);
            if (i < 2) partido.registrarResultado(1, i == 0 ? 2 : 1);
        }
        var datos = indicadores.resultados(rival, lunes, lunes.plusDays(2), Tipo.INTERNOS);
        assertEquals(1, datos.get(Resultado.VICTORIAS));
        assertEquals(1, datos.get(Resultado.EMPATES));
        assertEquals(0, datos.get(Resultado.DERROTAS));
        assertEquals(1, indicadores.resultados(local, lunes, lunes, Tipo.TODOS).get(Resultado.DERROTAS));
        assertEquals(0, indicadores.resultados(rival, lunes, lunes.plusDays(2), Tipo.OFICIALES).get(Resultado.VICTORIAS));
    }

    @Test void pestanasDependenDelUsuario() throws Exception {
        Persona admin = club.iniciarSesion("admin", "demo123");
        Persona socio = club.iniciarSesion("socio1", "demo123");
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(2, AplicacionDeportiva.crearPanel(club, admin).indexOfTab("Indicadores deportivos"));
            assertEquals(-1, AplicacionDeportiva.crearPanel(club, socio).indexOfTab("Indicadores deportivos"));
        });
    }
}
