package org.example;

/** Tipo de temporada de un período, de la más barata a la más cara. */
public enum TipoTemporada {
    BAJA("Baja"),
    MEDIA("Media"),
    ALTA("Alta");

    private final String nombre;

    TipoTemporada(String nombre) {
        this.nombre = nombre;
    }

    /** "Alta", "Media" o "Baja", para mostrar. */
    public String getNombre() {
        return nombre;
    }
}
