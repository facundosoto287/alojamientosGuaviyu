package org.example.web.admin;

import org.example.Alojamiento;
import org.example.GrupoTemporada;
import org.example.PeriodoTemporada;
import org.example.PlanillaDia;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Los datos que necesita temporadas.jsp para el formulario con un precio por casa y para la lista
 * agrupada. La usa AdminTemporadasServlet.
 */
public final class FormularioTemporada {

    private FormularioTemporada() {
    }

    /** Una casa en el formulario, con su casillero de precio. */
    public static class Casa {
        private final int id;
        private final String nombre;
        private final String color;
        private final String base;
        private final String precio;
        private final String rangos;

        private Casa(int id, String nombre, String color, String base, String precio, String rangos) {
            this.id = id;
            this.nombre = nombre;
            this.color = color;
            this.base = base;
            this.precio = precio;
            this.rangos = rangos;
        }

        public int getId() { return id; }
        public String getNombre() { return nombre; }
        public String getColor() { return color; }
        /** Precio base para mostrar: "$ 3.000". */
        public String getBase() { return base; }
        /** Lo que va en el casillero ("" = sin precio). */
        public String getPrecio() { return precio; }
        /** Fechas en las que ya tiene otro período: "2026-12-15:2027-02-28,…". */
        public String getRangos() { return rangos; }
    }

    /** El precio de una casa dentro de una fila de la lista. */
    public static class Etiqueta {
        private final String texto;
        private final String color;

        private Etiqueta(String texto, String color) {
            this.texto = texto;
            this.color = color;
        }

        public String getTexto() { return texto; }
        public String getColor() { return color; }
    }

    /**
     * @param alojamientos las casas en el orden en que se muestran
     * @param precios      lo escrito o guardado en cada casillero (id del alojamiento → texto)
     * @param enEdicion    ids de los períodos que se están editando: no cuentan como fechas ocupadas
     */
    static List<Casa> casas(List<Alojamiento> alojamientos, List<PeriodoTemporada> periodos,
                            Map<Integer, String> precios, Set<Integer> enEdicion) {
        List<Casa> casas = new ArrayList<>();
        for (int i = 0; i < alojamientos.size(); i++) {
            Alojamiento a = alojamientos.get(i);
            String rangos = String.join(",", periodos.stream()
                    .filter(p -> !enEdicion.contains(p.getId()) && p.aplicaA(a.getId()))
                    .map(p -> p.getDesde() + ":" + p.getHasta())
                    .toList());
            casas.add(new Casa(a.getId(), a.getNombre(), PlanillaOcupacion.color(a.getNombre(), i),
                    PlanillaDia.precioTexto(BigDecimal.valueOf(a.getPrecio())),
                    precios.getOrDefault(a.getId(), ""), rangos));
        }
        return casas;
    }

    /** Los casilleros que corresponden a un grupo ya guardado. */
    static Map<Integer, String> precios(GrupoTemporada grupo, List<Alojamiento> alojamientos) {
        Map<Integer, String> precios = new HashMap<>();
        for (Alojamiento a : alojamientos) {
            PeriodoTemporada periodo = PeriodoTemporada.buscar(grupo.getPeriodos(), a.getId(), grupo.getDesde());
            if (periodo != null) {
                precios.put(a.getId(), periodo.getPrecio().stripTrailingZeros().toPlainString());
            }
        }
        return precios;
    }

    /** Por cada grupo (según su primer id), el precio de cada casa en el orden de las casas. */
    static Map<Integer, List<Etiqueta>> etiquetas(List<GrupoTemporada> grupos, List<Alojamiento> alojamientos) {
        Map<Integer, List<Etiqueta>> porGrupo = new HashMap<>();
        for (GrupoTemporada grupo : grupos) {
            List<Etiqueta> etiquetas = new ArrayList<>();
            for (int i = 0; i < alojamientos.size(); i++) {
                Alojamiento a = alojamientos.get(i);
                PeriodoTemporada periodo = PeriodoTemporada.buscar(grupo.getPeriodos(), a.getId(), grupo.getDesde());
                if (periodo != null) {
                    etiquetas.add(new Etiqueta(a.getNombre() + " · " + periodo.getPrecioTexto(),
                            PlanillaOcupacion.color(a.getNombre(), i)));
                }
            }
            porGrupo.put(grupo.getPrimerId(), etiquetas);
        }
        return porGrupo;
    }
}
