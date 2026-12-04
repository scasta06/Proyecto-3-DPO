package interfaz;

import java.awt.*;
import java.time.LocalDate;
import java.util.Map;
import java.util.List;
import javax.swing.*;
import logica.ClubDeportivo;
import modelo.deportes.Equipo;
import reportes.IndicadoresDeportivos;
import reportes.IndicadoresDeportivos.*;

class PanelIndicadores extends JPanel {
    private final ClubDeportivo club;
    private final IndicadoresDeportivos indicadores;
    private final JComboBox<Equipo> equipos = new JComboBox<>();
    private final JComboBox<Tipo> tipo = new JComboBox<>(Tipo.values());
    private final JTextField desde = new JTextField(LocalDate.now().minusWeeks(8).toString(), 10);
    private final JTextField hasta = new JTextField(LocalDate.now().toString(), 10);
    private final Lienzo lienzo = new Lienzo();

    PanelIndicadores(ClubDeportivo club) {
        super(new BorderLayout());
        this.club = club;
        indicadores = new IndicadoresDeportivos(club);
        JPanel filtros = new JPanel(new GridLayout(0, 2, 6, 4));
        equipos.setRenderer(new DefaultListCellRenderer() {
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int i, boolean elegido, boolean foco) {
                return super.getListCellRendererComponent(lista, valor instanceof Equipo ? ((Equipo) valor).getNombre() : "", i, elegido, foco);
            }
        });
        filtros.add(new JLabel("Equipo"));
        filtros.add(equipos);
        filtros.add(new JLabel("Tipo de partido (resultados)"));
        filtros.add(tipo);
        filtros.add(new JLabel("Desde (AAAA-MM-DD)"));
        filtros.add(desde);
        filtros.add(new JLabel("Hasta (AAAA-MM-DD)"));
        filtros.add(hasta);
        JButton aplicar = new JButton("Actualizar gráficas");
        filtros.add(aplicar);
        aplicar.addActionListener(e -> actualizar());
        add(filtros, BorderLayout.NORTH);
        add(lienzo, BorderLayout.CENTER);
        tipo.addActionListener(evento -> actualizar());
        equipos.addActionListener(evento -> actualizar());
        desde.addActionListener(evento -> actualizar());
        hasta.addActionListener(evento -> actualizar());
        addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentShown(java.awt.event.ComponentEvent evento) { cargarEquipos(); }
        });
        cargarEquipos();
    }

    private void cargarEquipos() {
        Equipo anterior = (Equipo) equipos.getSelectedItem();
        List<Equipo> disponibles = club.getGestorDeportivo().getEquipos();
        DefaultComboBoxModel<Equipo> modelo = new DefaultComboBoxModel<>(disponibles.toArray(new Equipo[0]));
        if (disponibles.contains(anterior)) modelo.setSelectedItem(anterior);
        equipos.setModel(modelo);
        actualizar();
    }

    private void actualizar() {
        try {
            LocalDate inicio = LocalDate.parse(desde.getText().trim());
            LocalDate fin = LocalDate.parse(hasta.getText().trim());
            Equipo equipo = (Equipo) equipos.getSelectedItem();
            lienzo.resultados = indicadores.resultados(equipo, inicio, fin, (Tipo) tipo.getSelectedItem());
            lienzo.asistencia = indicadores.asistencia(equipo, inicio, fin);
            lienzo.mensaje = null;
        } catch (Exception e) {
            lienzo.mensaje = e.getMessage();
        }
        lienzo.repaint();
    }

    private static class Lienzo extends JPanel {
        private Map<Resultado,Integer> resultados;
        private Map<LocalDate,Integer> asistencia;
        private String mensaje;
        private final Color[] colores = {new Color(30,125,95), new Color(174,65,65), new Color(169,126,32)};

        protected void paintComponent(Graphics dibujo) {
            super.paintComponent(dibujo);
            Graphics2D g = (Graphics2D) dibujo.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Color.DARK_GRAY);
                if (mensaje != null || resultados == null) {
                    g.drawString(mensaje == null ? "Sin datos" : mensaje, 16, 28);
                    return;
                }
                int mitad = getWidth() / 2;
                g.drawString("Resultados del equipo", 16, 28);
                int total = resultados.values().stream().mapToInt(Integer::intValue).sum();
                int tam = Math.max(20, Math.min(mitad - 32, getHeight() - 135));
                int suma = 0;
                for (Resultado r : Resultado.values()) {
                    int n = resultados.get(r);
                    g.setColor(colores[r.ordinal()]);
                    if (total > 0) {
                        int inicio = (int) Math.round(360.0 * suma / total);
                        suma += n;
                        int fin = (int) Math.round(360.0 * suma / total);
                        g.fillArc(16, 44, tam, tam, inicio, fin - inicio);
                    }
                    g.drawString(r + "  " + n, 16, 67 + tam + 19 * r.ordinal());
                }
                g.setColor(Color.DARK_GRAY);
                if (total == 0) g.drawString("Sin partidos finalizados", 16, 68);
                g.drawString("Asistencias semanales del equipo", mitad, 28);
                g.drawString("Sin punto = sin registros", mitad, 48);
                int max = asistencia.values().stream().filter(java.util.Objects::nonNull).mapToInt(Integer::intValue).max().orElse(0);
                int izquierda = mitad + 32, ancho = Math.max(1, mitad - 62);
                int base = Math.max(100, getHeight() - 50), alto = base - 84;
                g.drawLine(izquierda, base, izquierda + ancho, base);
                g.drawLine(izquierda, base, izquierda, base - alto);
                g.drawString("0", mitad + 9, base);
                if (max > 0) g.drawString(String.valueOf(max), mitad + 6, base - alto);
                int i = 0;
                Point previo = null;
                for (Map.Entry<LocalDate,Integer> semana : asistencia.entrySet()) {
                    int x = izquierda + (int) (ancho * (double) i / Math.max(1, asistencia.size() - 1));
                    if (i == 0 || i == asistencia.size() - 1) {
                        String etiqueta = semana.getKey().toString();
                        int anchoTexto = g.getFontMetrics().stringWidth(etiqueta);
                        int textoX = Math.min(x - anchoTexto / 2, getWidth() - anchoTexto - 4);
                        g.drawString(etiqueta, Math.max(0, textoX), base + 22);
                    }
                    i++;
                    if (semana.getValue() == null) { previo = null; continue; }
                    int y = base - (int) (alto * (double) semana.getValue() / Math.max(1, max));
                    if (previo != null) g.drawLine(previo.x, previo.y, x, y);
                    g.fillOval(x - 3, y - 3, 7, 7);
                    previo = new Point(x, y);
                }
            } finally {
                g.dispose();
            }
        }
    }
}
