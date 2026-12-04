package interfaz;

import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JPanel;

public class GraficaBarras extends JPanel {
    private Map<String, Double> datos = new LinkedHashMap<>();
    private String titulo = "Sin consulta";
    private String unidad = "";

    public GraficaBarras() {
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(800, 320));
    }

    public void actualizar(String titulo, String unidad, Map<String, Double> datos) {
        this.titulo = titulo;
        this.unidad = unidad;
        this.datos = new LinkedHashMap<>(datos);
        getAccessibleContext().setAccessibleDescription(titulo + ". " + unidad + " " + datos);
        setPreferredSize(new Dimension(800, Math.max(250, 95 + datos.size() * 52)));
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D dibujo = (Graphics2D) g.create();
        dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        dibujo.setColor(Color.DARK_GRAY);
        dibujo.setFont(getFont().deriveFont(Font.BOLD, 16f));
        dibujo.drawString(titulo, 18, 26);
        dibujo.setFont(getFont().deriveFont(13f));
        dibujo.drawString(unidad, 18, 47);
        double maximo = 0;
        for (double valor : datos.values()) maximo = Math.max(maximo, valor);
        if (datos.isEmpty()) {
            dibujo.dispose();
            return;
        }
        if (maximo == 0) {
            dibujo.drawString("Sin movimientos en el periodo y filtro seleccionados.", 18, 78);
            dibujo.dispose();
            return;
        }
        int origen = 265, ancho = Math.max(30, getWidth() - origen - 135), y = 75, indice = 0;
        for (Map.Entry<String, Double> dato : datos.entrySet()) {
            String etiqueta = dato.getKey();
            FontMetrics medida = dibujo.getFontMetrics();
            while (medida.stringWidth(etiqueta) > origen - 35 && etiqueta.length() > 1)
                etiqueta = etiqueta.substring(0, etiqueta.length() - 1);
            dibujo.setColor(Color.DARK_GRAY);
            dibujo.drawString(etiqueta, 18, y + 19);
            dibujo.setColor(new Color[] {new Color(39, 102, 150), new Color(39, 139, 115), new Color(185, 116, 39)}[indice++ % 3]);
            int longitud = (int) Math.round(dato.getValue() / maximo * ancho);
            dibujo.fillRect(origen, y, longitud, 28);
            dibujo.setColor(Color.DARK_GRAY);
            dibujo.drawString(String.format(java.util.Locale.US, "%,.2f", dato.getValue()), origen + longitud + 8, y + 19);
            y += 52;
        }
        dibujo.drawLine(origen, 65, origen, y - 15);
        dibujo.drawString("0", origen - 5, y + 5);
        dibujo.drawString(String.format(java.util.Locale.US, "%,.2f", maximo), origen + ancho - 35, y + 5);
        dibujo.dispose();
    }
}
