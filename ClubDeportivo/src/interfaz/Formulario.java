package interfaz;

import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.function.Function;
import javax.swing.*;
import excepciones.ClubException;
import logica.ClubDeportivo;
import modelo.personas.Persona;

abstract class Formulario extends JPanel {
    protected final ClubDeportivo club;
    protected final Persona persona;
    protected final JTextArea detalle = new JTextArea(14, 52);
    private final JPanel acciones = new JPanel(new java.awt.GridLayout(0, 2, 6, 6));

    protected Formulario(ClubDeportivo club, Persona persona) {
        super(new BorderLayout(8, 8));
        this.club = club;
        this.persona = persona;
        detalle.setEditable(false);
        detalle.setLineWrap(true);
        detalle.setWrapStyleWord(true);
        add(new JScrollPane(acciones), BorderLayout.CENTER);
        add(new JScrollPane(detalle), BorderLayout.SOUTH);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
    }

    protected interface Accion {
        void ejecutar() throws ClubException;
    }

    protected void boton(String titulo, Accion accion) {
        JButton boton = new JButton(titulo);
        acciones.add(boton);
        boton.addActionListener(evento -> {
            detalle.setText("");
            try {
                accion.ejecutar();
                if (detalle.getText().isEmpty()) mostrar("Operación completada.");
            } catch (CancellationException e) {
                mostrar("Operación cancelada.");
            } catch (ClubException | IllegalArgumentException | java.time.DateTimeException e) {
                mostrar(e.getMessage());
            }
        });
    }

    protected void mostrar(Object valor) {
        detalle.append(String.valueOf(valor) + "\n");
    }

    protected String pedirCadena(String etiqueta) {
        String valor = JOptionPane.showInputDialog(this, etiqueta);
        if (valor == null) throw new CancellationException();
        return valor.trim();
    }

    protected int pedirEntero(String etiqueta) {
        return Integer.parseInt(pedirCadena(etiqueta));
    }

    protected LocalDate pedirFecha(String etiqueta) {
        return LocalDate.parse(pedirCadena(etiqueta + " (AAAA-MM-DD)"));
    }

    protected <T> T seleccionar(String titulo, List<T> opciones, Function<T,String> nombre) throws ClubException {
        if (opciones.isEmpty()) throw new ClubException("No hay opciones disponibles.");
        JComboBox<String> lista = new JComboBox<>();
        for (T opcion : opciones) lista.addItem(nombre.apply(opcion));
        if (JOptionPane.showConfirmDialog(this, lista, titulo, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION)
            throw new CancellationException();
        return opciones.get(lista.getSelectedIndex());
    }
}
