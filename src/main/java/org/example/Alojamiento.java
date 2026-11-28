package org.example;

import java.util.ArrayList;
import java.util.List;

public class Alojamiento {

    private int id;
    private String nombre;
    private String descripcion;
    private int capacidad;
    private double precio;
    private float distanciaApiscina;
    private boolean permiteMascotas;
    private boolean permiteColchonExtra;

    // Coordenadas para el mapa (null si todavía no se cargaron)
    private Double latitud;
    private Double longitud;
    private Double precioHasta2;
    private Double precioHasta4;
    private Double precioHasta6;

    // Fotos en Cloudinary: identificadores (public_id) separados por "|". La primera es la portada.
    private String imagenes;

    public Alojamiento(int id, String nombre, String descripcion, int capacidad, double precio, float distanciaApiscina) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.capacidad = capacidad;
        this.precio = precio;
        this.distanciaApiscina = distanciaApiscina;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public int getCapacidad() {
        return capacidad;
    }

    public void setCapacidad(int capacidad) {
        this.capacidad = capacidad;
    }

    public double getPrecio() {
        return precio;
    }

    public void setPrecio(double precio) {
        this.precio = precio;
    }

    public float getDistanciaApiscina() {
        return distanciaApiscina;
    }

    public void setDistanciaApiscina(float distanciaApiscina) {
        this.distanciaApiscina = distanciaApiscina;
    }

    public Double getLatitud() {
        return latitud;
    }

    public void setLatitud(Double latitud) {
        this.latitud = latitud;
    }

    public Double getLongitud() {
        return longitud;
    }

    public void setLongitud(Double longitud) {
        this.longitud = longitud;
    }

    public boolean getPermiteMascotas() {return permiteMascotas;}

    public void setPermiteMascotas(boolean permiteMascotas) {this.permiteMascotas = permiteMascotas;}

    public Double getPrecioHasta2() { return precioHasta2;}

    public void setPrecioHasta2(Double precioHasta2) { this.precioHasta2 = precioHasta2;}

    public Double getPrecioHasta4() { return precioHasta4;}

    public void setPrecioHasta4(Double precioHasta4) { this.precioHasta4 = precioHasta4;}

    public Double getPrecioHasta6() { return precioHasta6;}

    public void setPrecioHasta6(Double precioHasta6) { this.precioHasta6 = precioHasta6;}

    /** Texto tal como se guarda en la columna "imagenes" (null si no hay fotos). */
    public String getImagenes() {
        return imagenes;
    }

    public void setImagenes(String imagenes) {
        this.imagenes = imagenes;
    }

    /** Identificadores de las fotos, en orden (la primera es la portada). Nunca es null. */
    public List<String> getListaImagenes() {
        return separarImagenes(imagenes);
    }

    /** Identificador de la foto de portada, o null si no hay fotos. */
    public String getPortada() {
        List<String> lista = getListaImagenes();
        return lista.isEmpty() ? null : lista.get(0);
    }

    /** "a|b|c" a [a, b, c]. Ignora vacíos y espacios. */
    public static List<String> separarImagenes(String texto) {
        List<String> lista = new ArrayList<>();
        if (texto != null) {
            for (String parte : texto.split("\\|")) {
                if (!parte.isBlank()) {
                    lista.add(parte.trim());
                }
            }
        }
        return lista;
    }

    /** [a, b, c] a "a|b|c", o null si la lista está vacía (así la columna queda NULL). */
    public static String unirImagenes(List<String> lista) {
        return lista == null || lista.isEmpty() ? null : String.join("|", lista);
    }

    // true si el alojamiento tiene coordenadas cargadas para mostrarse en el mapa
    public boolean tieneCoordenadas() {
        return latitud != null && longitud != null;
    }

    /** Uruguay está entre las latitudes -35 y -30 y las longitudes -59 y -53. */
    public static boolean coordenadasEnUruguay(double latitud, double longitud) {
        return latitud >= -35 && latitud <= -30 && longitud >= -59 && longitud <= -53;
    }

    /** "-31.83812, -57.89034", o "sin cargar" si todavía no tiene coordenadas. */
    public String getCoordenadasTexto() {
        return tieneCoordenadas() ? latitud + ", " + longitud : "sin cargar";
    }

    @Override
    public String toString() {
        return "Alojamiento{id=" + id + ", nombre='" + nombre + "', descripcion='" + descripcion +
                "', capacidad=" + capacidad + ", precio=" + precio + ", latitud=" + latitud +
                ", longitud=" + longitud + ", distanciaApiscina=" + distanciaApiscina + "}";
    }

    /** Precio base por noche (fuera de temporada) para esa cantidad de huéspedes. */
    public double getPrecioParaHuespedes(int huespedes) {
        return precioParaHuespedes(huespedes, precio, precioHasta2, precioHasta4, precioHasta6);
    }

    /** Igual que getPrecioParaHuespedes, a partir de los precios sueltos (los que trae una consulta). */
    static double precioParaHuespedes(int huespedes, double precio, Double precioHasta2, Double precioHasta4,
                                      Double precioHasta6) {
        if (precioHasta2 == null || precioHasta4 == null || precioHasta6 == null) {
            return precio;
        }
        if (huespedes <= 2) {
            return precioHasta2;
        }
        if (huespedes <= 4) {
            return precioHasta4;
        }
        return precioHasta6;
    }

    /** true si la última plaza del alojamiento es con un colchón extra. */
    public boolean isPermiteColchonExtra() {
        return permiteColchonExtra;
    }

    public void setPermiteColchonExtra(boolean permiteColchonExtra) {
        this.permiteColchonExtra = permiteColchonExtra;
    }

    /** true si una estadía con esa cantidad de huéspedes lleva el colchón extra. */
    public boolean usaColchonExtra(int huespedes) {
        return usaColchonExtra(permiteColchonExtra, capacidad, huespedes);
    }

    /**
     * La regla del colchón extra: no lo elige nadie. Se agrega solo cuando el alojamiento lo ofrece
     * y se ocupa su última plaza (la capacidad ya cuenta a la persona del colchón).
     */
    static boolean usaColchonExtra(boolean permiteColchonExtra, int capacidad, int huespedes) {
        return permiteColchonExtra && capacidad > 1 && huespedes >= capacidad;
    }
}