package org.example;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Los períodos que comparten temporada, fechas y nota: en el panel se cargan y se ven juntos,
 * con un precio por casa. En la tabla "temporada" sigue habiendo una fila por alojamiento.
 */
public class GrupoTemporada {

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final List<PeriodoTemporada> periodos = new ArrayList<>();

    private GrupoTemporada() {
    }

    /** Agrupa los períodos y los ordena por fecha de comienzo. */
    public static List<GrupoTemporada> agrupar(List<PeriodoTemporada> periodos) {
        Map<List<Object>, GrupoTemporada> grupos = new LinkedHashMap<>();
        for (PeriodoTemporada p : periodos) {
            List<Object> clave = java.util.Arrays.asList(p.getTipo(), p.getDesde(), p.getHasta(), p.getNota());
            grupos.computeIfAbsent(clave, c -> new GrupoTemporada()).periodos.add(p);
        }
        List<GrupoTemporada> lista = new ArrayList<>(grupos.values());
        lista.sort(Comparator.comparing(GrupoTemporada::getDesde)
                .thenComparing(GrupoTemporada::getHasta)
                .thenComparing(GrupoTemporada::getTipo));
        return lista;
    }

    /**
     * Descripción de los períodos de "otros" que valen para alguna de esas casas y se cruzan con las fechas.
     * Vacía = se puede guardar sin superponer nada.
     */
    public static List<String> superposiciones(List<PeriodoTemporada> otros, Collection<Integer> casas,
                                               LocalDate desde, LocalDate hasta) {
        List<String> cruces = new ArrayList<>();
        for (PeriodoTemporada otro : otros) {
            boolean mismasFechas = !otro.getDesde().isAfter(hasta) && !otro.getHasta().isBefore(desde);
            if (mismasFechas && casas.stream().anyMatch(otro::aplicaA)) {
                cruces.add(otro.getAlojamientoTexto() + " (" + otro.getTipo().getNombre().toLowerCase() + ", del "
                        + otro.getDesdeTexto() + " al " + otro.getHastaTexto() + ")");
            }
        }
        return cruces;
    }

    public List<PeriodoTemporada> getPeriodos() { return periodos; }
    public TipoTemporada getTipo() { return periodos.get(0).getTipo(); }
    public LocalDate getDesde() { return periodos.get(0).getDesde(); }
    public LocalDate getHasta() { return periodos.get(0).getHasta(); }
    public String getNota() { return periodos.get(0).getNota(); }
    public String getDesdeTexto() { return getDesde().format(DIA); }
    public String getHastaTexto() { return getHasta().format(DIA); }
    public boolean isVigente() { return periodos.get(0).isVigente(); }

    /** Id del primer período: sirve para pedir la edición del grupo. */
    public int getPrimerId() { return periodos.get(0).getId(); }

    /** Los ids de todos los períodos del grupo: "4,5,6". */
    public String getIds() {
        return String.join(",", periodos.stream().map(p -> String.valueOf(p.getId())).toList());
    }

    /** true si es un período antiguo cargado para "todos" los alojamientos con un mismo precio. */
    public boolean isParaTodos() {
        return periodos.stream().anyMatch(p -> p.getAlojamientoId() == null);
    }

    /** "Todas las casas", "1 casa" u "11 casas". */
    public String getCasasTexto() {
        if (isParaTodos()) {
            return "Todas las casas";
        }
        return periodos.size() + (periodos.size() == 1 ? " casa" : " casas");
    }

    /** "$ 3.800" si todas cuestan igual; si no, "$ 3.100 a $ 5.200". */
    public String getPrecioTexto() {
        BigDecimal menor = periodos.stream().map(PeriodoTemporada::getPrecio).min(BigDecimal::compareTo).orElseThrow();
        BigDecimal mayor = periodos.stream().map(PeriodoTemporada::getPrecio).max(BigDecimal::compareTo).orElseThrow();
        return menor.compareTo(mayor) == 0
                ? PlanillaDia.precioTexto(menor)
                : PlanillaDia.precioTexto(menor) + " a " + PlanillaDia.precioTexto(mayor);
    }
}
