package interfaz;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;
import excepciones.ClubException;
import logica.ClubDeportivo;
import modelo.tipos.*;
import reportes.IndicadoresAdministrativos;

public class PanelIndicadoresAdministrativos extends JPanel {
    private final IndicadoresAdministrativos indicadores;
    private final JTextField inicioIngresos = new JTextField(LocalDate.now().minusDays(4).toString(), 10);
    private final JTextField finIngresos = new JTextField(LocalDate.now().toString(), 10);
    private final JTextField inicioReservas = new JTextField(LocalDate.now().minusDays(30).toString(), 10);
    private final JTextField finReservas = new JTextField(LocalDate.now().toString(), 10);
    private final JComboBox<String> rubros = new JComboBox<>(new String[] {"Todos", "Tienda", "Cafetería", "Mensualidades"});
    private final JComboBox<String> estados = new JComboBox<>(new String[] {"Todos", "CONFIRMADA", "CANCELADA", "FINALIZADA"});
    private final GraficaBarras ingresos = new GraficaBarras();
    private final GraficaBarras reservas = new GraficaBarras();

    public PanelIndicadoresAdministrativos(ClubDeportivo club) {
        super(new GridLayout(2, 1, 8, 8));
        indicadores = new IndicadoresAdministrativos(club);
        add(seccion("Ingresos sin impuestos", inicioIngresos, finIngresos, rubros, ingresos, true));
        add(seccion("Reservas por instalación", inicioReservas, finReservas, estados, reservas, false));
        addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentShown(java.awt.event.ComponentEvent evento) {
                actualizar(true);
                actualizar(false);
            }
        });
        actualizar(true);
        actualizar(false);
    }

    private JPanel seccion(String titulo, JTextField inicio, JTextField fin, JComboBox<String> filtro,
            GraficaBarras grafica, boolean financiera) {
        JPanel panel = new JPanel(new BorderLayout());
        JPanel controles = new JPanel();
        controles.add(new JLabel("Desde AAAA-MM-DD"));
        controles.add(inicio);
        controles.add(new JLabel("Hasta"));
        controles.add(fin);
        controles.add(filtro);
        JButton actualizar = new JButton("Actualizar");
        actualizar.addActionListener(evento -> actualizar(financiera));
        filtro.addActionListener(evento -> actualizar(financiera));
        inicio.addActionListener(evento -> actualizar(financiera));
        fin.addActionListener(evento -> actualizar(financiera));
        controles.add(actualizar);
        panel.setBorder(BorderFactory.createTitledBorder(titulo));
        panel.add(controles, BorderLayout.NORTH);
        panel.add(new JScrollPane(grafica), BorderLayout.CENTER);
        return panel;
    }

    private void actualizar(boolean financiera) {
        try {
            if (financiera) {
                LocalDate inicio = LocalDate.parse(inicioIngresos.getText().trim()), fin = LocalDate.parse(finIngresos.getText().trim());
                Map<Rubro, Double> valores = indicadores.ingresos(inicio, fin);
                Map<String, Double> datos = new LinkedHashMap<>();
                Rubro[] orden = {Rubro.ARTICULOS_DEPORTIVOS, Rubro.CAFETERIA, Rubro.MENSUALIDADES};
                String[] nombres = {"Tienda", "Cafetería", "Mensualidades"};
                for (int i = 0; i < orden.length; i++)
                    if (rubros.getSelectedIndex() == 0 || rubros.getSelectedIndex() == i + 1) datos.put(nombres[i], valores.get(orden[i]));
                ingresos.actualizar("Ingresos: " + inicio + " a " + fin, "COP; sin impuestos ni propinas. Puntos: medio de pago.", datos);
            } else {
                LocalDate inicio = LocalDate.parse(inicioReservas.getText().trim()), fin = LocalDate.parse(finReservas.getText().trim());
                EstadoReserva estado = estados.getSelectedIndex() == 0 ? null : EstadoReserva.valueOf((String) estados.getSelectedItem());
                reservas.actualizar("Reservas: " + inicio + " a " + fin + " | " + estados.getSelectedItem(), "Cantidad; fecha de uso de la instalación.",
                        indicadores.reservas(inicio, fin, estado));
            }
        } catch (ClubException | java.time.DateTimeException e) {
            String motivo = e instanceof java.time.DateTimeException ? "Escriba las fechas como AAAA-MM-DD." : e.getMessage();
            (financiera ? ingresos : reservas).actualizar("Consulta inválida", motivo, Map.of());
        }
    }
}
