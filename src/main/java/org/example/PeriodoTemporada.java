package org.example;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Un período de temporada: entre dos fechas (las dos incluidas), un alojamiento (o todos)
 * se cobra a un precio por noche. Tabla: temporada.
 */
public class PeriodoTemporada {

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final int id;                    // 0 = todavía no guardado
    private final TipoTemporada tipo;
    private final Integer alojamientoId;     // null = todos los alojamientos
    private final String alojamientoNombre;  // null si es para todos
    private final LocalDate desde;
    private final LocalDate hasta;
    private final BigDecimal precio;
    private final String nota;               // null = sin nota

    public PeriodoTemporada(int id, TipoTemporada tipo, Integer alojamientoId, String alojamientoNombre,
                            LocalDate desde, LocalDate hasta, BigDecimal precio, String nota) {
        this.id = id;
        this.tipo = tipo;
        this.alojamientoId = alojamientoId;
        this.alojamientoNombre = alojamientoNombre;
        this.desde = desde;
        this.hasta = hasta;
        this.precio = precio;
        this.nota = nota;
    }

    public int getId() { return id; }
    public TipoTemporada getTipo() { return tipo; }
    public Integer getAlojamientoId() { return alojamientoId; }
    public LocalDate getDesde() { return desde; }
    public LocalDate getHasta() { return hasta; }
    public BigDecimal getPrecio() { return precio; }
    public String getNota() { return nota; }

    /** "Todos" o el nombre del alojamiento. */
    public String getAlojamientoTexto() {
        if (alojamientoId == null) {
            return "Todos";
        }
        return alojamientoNombre == null ? "Alojamiento eliminado" : alojamientoNombre;
    }

    public String getDesdeTexto() { return desde.format(DIA); }
    public String getHastaTexto() { return hasta.format(DIA); }
    public String getPrecioTexto() { return PlanillaDia.precioTexto(precio); }

    /** true si hoy cae dentro del período. */
    public boolean isVigente() {
        return incluye(LocalDate.now());
    }

    public boolean incluye(LocalDate dia) {
        return !dia.isBefore(desde) && !dia.isAfter(hasta);
    }

    /** true si el período vale para ese alojamiento (es suyo o es para todos). */
    public boolean aplicaA(int idAlojamiento) {
        return alojamientoId == null || alojamientoId == idAlojamiento;
    }

    /**
     * El período que fija el precio de ese alojamiento en ese día, o null si no hay ninguno
     * (se usa el precio base). Los períodos no se superponen; si aun así hubiera dos,
     * gana el propio del alojamiento sobre el de "todos".
     */
    public static PeriodoTemporada buscar(List<PeriodoTemporada> periodos, int idAlojamiento, LocalDate dia) {
        PeriodoTemporada paraTodos = null;
        for (PeriodoTemporada periodo : periodos) {
            if (periodo.aplicaA(idAlojamiento) && periodo.incluye(dia)) {
                if (periodo.alojamientoId != null) {
                    return periodo;
                }
                paraTodos = periodo;
            }
        }
        return paraTodos;
    }
}
