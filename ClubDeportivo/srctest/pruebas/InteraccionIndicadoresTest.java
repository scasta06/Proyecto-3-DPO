package pruebas;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.ComponentEvent;
import java.time.YearMonth;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import interfaz.GraficaBarras;
import interfaz.PanelIndicadoresAdministrativos;
import modelo.tipos.ConceptoMensualidad;
import persistencia.DatosIniciales;

class InteraccionIndicadoresTest {
    private <T> T buscar(Container grupo, Class<T> tipo) {
        for (Component hijo : grupo.getComponents()) {
            if (tipo.isInstance(hijo)) return tipo.cast(hijo);
            if (hijo instanceof Container) {
                T resultado = buscar((Container) hijo, tipo);
                if (resultado != null) return resultado;
            }
        }
        return null;
    }

    @Test
    void regresarAIndicadoresRecargaIngresosYElFiltroActualizaLaVista() throws Exception {
        var club = DatosIniciales.crear();
        var socio = club.getGestorUsuarios().buscarSocio("S1");
        PanelIndicadoresAdministrativos[] panel = new PanelIndicadoresAdministrativos[1];
        SwingUtilities.invokeAndWait(() -> panel[0] = new PanelIndicadoresAdministrativos(club));
        club.getGestorComercio().registrarMensualidad(socio, YearMonth.now(), ConceptoMensualidad.values()[0], 150000);
        SwingUtilities.invokeAndWait(() -> {
            GraficaBarras grafica = buscar(panel[0], GraficaBarras.class);
            panel[0].dispatchEvent(new ComponentEvent(panel[0], ComponentEvent.COMPONENT_SHOWN));
            assertTrue(grafica.getAccessibleContext().getAccessibleDescription().contains("Mensualidades=150000.0"));
            buscar(panel[0], JComboBox.class).setSelectedItem("Tienda");
            String filtrado = grafica.getAccessibleContext().getAccessibleDescription();
            assertTrue(filtrado.contains("Tienda=0.0"));
            assertFalse(filtrado.contains("Mensualidades="));
            JTextField inicio = buscar(panel[0], JTextField.class);
            inicio.setText("incorrecta");
            inicio.postActionEvent();
            assertTrue(grafica.getAccessibleContext().getAccessibleDescription().contains("Consulta inválida"));
        });
    }
}
