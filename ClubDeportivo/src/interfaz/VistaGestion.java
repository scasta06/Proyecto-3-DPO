package interfaz;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import javax.swing.*;
import excepciones.ClubException;
import logica.ClubDeportivo;
import modelo.comercio.*;
import modelo.deportes.Deporte;
import modelo.personas.*;

abstract class VistaGestion extends Formulario {
    protected VistaGestion(ClubDeportivo club, Persona persona) {
        super(club, persona);
    }

    protected String texto(String etiqueta) {
        String valor = pedirCadena(etiqueta);
        if (valor.isEmpty()) throw new IllegalArgumentException("Complete " + etiqueta);
        return valor;
    }

    protected double dinero(String etiqueta) {
        double valor = Double.parseDouble(texto(etiqueta));
        if (!Double.isFinite(valor) || valor < 0)
            throw new IllegalArgumentException("Ingrese un valor finito mayor o igual a cero.");
        return valor;
    }

    protected LocalTime hora(String etiqueta) {
        return LocalTime.parse(texto(etiqueta + " (HH:MM)"));
    }

    protected boolean confirmar(String etiqueta) {
        int opcion = JOptionPane.showConfirmDialog(this, etiqueta, "Confirmar", JOptionPane.YES_NO_CANCEL_OPTION);
        if (opcion == JOptionPane.CANCEL_OPTION || opcion == JOptionPane.CLOSED_OPTION)
            throw new CancellationException();
        return opcion == JOptionPane.YES_OPTION;
    }

    protected <T> T elegir(String titulo, List<T> opciones) throws ClubException {
        return seleccionar(titulo, opciones, Object::toString);
    }

    protected <T extends Enum<T>> T enumeracion(String titulo, T[] valores) throws ClubException {
        return elegir(titulo, List.of(valores));
    }

    protected Deporte deporte() throws ClubException {
        return seleccionar("Deporte", club.getGestorDeportivo().getDeportes(), Deporte::getNombre);
    }

    protected Socio socio() throws ClubException {
        List<Socio> socios = new ArrayList<>();
        for (Persona p : club.getGestorUsuarios().getPersonas())
            if (p instanceof Socio && ((Socio) p).isActivo()) socios.add((Socio) p);
        return seleccionar("Socio", socios, p -> p.getDocumento() + " | " + p.getNombre());
    }

    protected Producto productoNuevo() throws ClubException {
        String tipo = elegir("Tipo", List.of("Artículo deportivo", "Bebida", "Snack"));
        String codigo = texto("Código"), nombre = texto("Nombre");
        double precio = dinero("Precio sin impuestos");
        if (tipo.equals("Artículo deportivo")) {
            ArticuloDeportivo articulo = new ArticuloDeportivo(codigo, nombre, precio, texto("Marca"), texto("Talla"));
            articulo.setCategoria(texto("Categoría"));
            return articulo;
        }
        if (tipo.equals("Bebida")) return new Bebida(codigo, nombre, precio, confirmar("¿Es caliente?"));
        int calorias = pedirEntero("Calorías");
        List<Ingrediente> ingredientes = new ArrayList<>();
        do {
            String ingrediente = texto("Ingrediente");
            List<Alergeno> alergenos = new ArrayList<>();
            while (confirmar("¿Agregar un alérgeno a " + ingrediente + "?"))
                alergenos.add(new Alergeno(texto("Alérgeno"), texto("Descripción del alérgeno")));
            ingredientes.add(new Ingrediente(ingrediente, alergenos));
        } while (confirmar("¿Agregar otro ingrediente?"));
        return new Snack(codigo, nombre, precio, calorias, ingredientes);
    }
}