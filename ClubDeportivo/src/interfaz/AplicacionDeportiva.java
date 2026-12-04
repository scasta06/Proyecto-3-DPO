package interfaz;

import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.*;
import excepciones.ClubException;
import logica.ClubDeportivo;
import modelo.personas.*;
import persistencia.*;

public class AplicacionDeportiva {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(AplicacionDeportiva::iniciar);
    }

    private static void iniciar() {
        String ruta = "datos/club-ejemplo.json";
        IPersistenciaClub archivo = new PersistenciaJson();
        try {
            ClubDeportivo club = Files.exists(Path.of(ruta)) ? archivo.cargar(ruta) : DatosIniciales.crear();
            Persona persona = ingresar(club);
            if (persona == null) return;
            JFrame ventana = new JFrame("Club Deportivo Séneca · " + persona.getNombre());
            ventana.setContentPane(crearPanel(club, persona));
            ventana.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            ventana.addWindowListener(new WindowAdapter() {
                public void windowClosing(WindowEvent evento) {
                    try {
                        archivo.salvar(club, ruta);
                        ventana.dispose();
                    } catch (ClubException e) {
                        JOptionPane.showMessageDialog(ventana, e.getMessage());
                    }
                }
            });
            ventana.setSize(1100, 800);
            ventana.setLocationRelativeTo(null);
            ventana.setVisible(true);
        } catch (ClubException e) {
            JOptionPane.showMessageDialog(null, e.getMessage());
        }
    }

    public static JTabbedPane crearPanel(ClubDeportivo club, Persona persona) {
        JTabbedPane panel = new JTabbedPane();
        if (persona instanceof Socio || persona instanceof Administrador || persona instanceof Entrenador)
            panel.addTab("Actividad deportiva", new PanelOperaciones(club, persona));
        panel.addTab("Torneos", new PanelTorneos(club, persona));
        if (persona instanceof Administrador)
            panel.addTab("Indicadores deportivos", new PanelIndicadores(club));
        panel.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
        if (persona instanceof Administrador) {
            panel.addTab("Administración", new PanelAdministracion(club, persona));
            panel.addTab("Indicadores administrativos", new PanelIndicadoresAdministrativos(club));
        }
        if (persona instanceof Socio || persona instanceof Administrador)
            panel.addTab("Reservas", new PanelReservas(club, persona));
        if (persona instanceof Empleado)
            panel.addTab("Personal", new PanelPersonal(club, persona));
        panel.addTab("Comercio", new PanelComercio(club, persona));
        return panel;
    }

    private static Persona ingresar(ClubDeportivo club) {
        JPanel panel = new JPanel(new GridLayout(0, 1));
        JTextField usuario = new JTextField(18);
        JPasswordField clave = new JPasswordField();
        panel.add(new JLabel("Usuario"));
        panel.add(usuario);
        panel.add(new JLabel("Contraseña"));
        panel.add(clave);
        while (JOptionPane.showConfirmDialog(null, panel, "Ingresar al club", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                return club.iniciarSesion(usuario.getText().trim(), new String(clave.getPassword()));
            } catch (ClubException e) {
                JOptionPane.showMessageDialog(panel, "Usuario o contraseña incorrectos.");
                clave.setText("");
            }
        }
        return null;
    }
}
