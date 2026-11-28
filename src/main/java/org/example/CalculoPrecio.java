package org.example;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Precio de una estadía, la única cuenta que usan el sitio, el panel y los correos.
 * Cada noche se cobra al precio del período de temporada que la incluye; las noches sin temporada
 * usan el precio base del alojamiento. El medio día extra cuesta la mitad de la noche del día de salida
 * y el colchón extra se suma por cada noche.
 */
public final class CalculoPrecio {

    /** Costo del colchón extra, por noche. */
    public static final int COLCHON_POR_NOCHE = 200;

    /** Noches seguidas que se cobran al mismo precio, por ejemplo "3 × $ 3.000". */
    public static final class Tramo {
        private final long noches;
        private final double precio;

        private Tramo(long noches, double precio) {
            this.noches = noches;
            this.precio = precio;
        }

        public long getNoches() { return noches; }
        public double getPrecio() { return precio; }
        public double getSubtotal() { return noches * precio; }
        public String getTexto() { return noches + " × " + texto(precio); }
    }

    private final List<Tramo> tramos;
    private final double precioMedioDia;
    private final double precioColchon;

    private CalculoPrecio(List<Tramo> tramos, double precioMedioDia, double precioColchon) {
        this.tramos = tramos;
        this.precioMedioDia = precioMedioDia;
        this.precioColchon = precioColchon;
    }

    /**
     * @param precioBase precio por noche fuera de temporada (ver Alojamiento.getPrecioParaHuespedes)
     * @param periodos   los períodos de temporada cargados (pueden ser de cualquier alojamiento)
     */
    public static CalculoPrecio calcular(int alojamientoId, double precioBase, List<PeriodoTemporada> periodos,
                                         LocalDate ingreso, LocalDate salida,
                                         boolean medioDiaExtra, boolean colchonExtra) {
        List<Tramo> tramos = new ArrayList<>();
        long noches = 0;
        long iguales = 0;
        double precioDelTramo = 0;

        for (LocalDate noche = ingreso; noche.isBefore(salida); noche = noche.plusDays(1)) {
            double precio = precioDeLaNoche(alojamientoId, precioBase, periodos, noche);
            if (iguales > 0 && precio != precioDelTramo) {
                tramos.add(new Tramo(iguales, precioDelTramo));
                iguales = 0;
            }
            precioDelTramo = precio;
            iguales++;
            noches++;
        }
        if (iguales > 0) {
            tramos.add(new Tramo(iguales, precioDelTramo));
        }

        double medioDia = medioDiaExtra ? precioDeLaNoche(alojamientoId, precioBase, periodos, salida) / 2 : 0;
        double colchon = colchonExtra ? noches * COLCHON_POR_NOCHE : 0;

        return new CalculoPrecio(List.copyOf(tramos), medioDia, colchon);
    }

    private static double precioDeLaNoche(int alojamientoId, double precioBase, List<PeriodoTemporada> periodos,
                                          LocalDate noche) {
        PeriodoTemporada periodo = PeriodoTemporada.buscar(periodos, alojamientoId, noche);
        return periodo == null ? precioBase : periodo.getPrecio().doubleValue();
    }

    public List<Tramo> getTramos() { return tramos; }
    public double getPrecioMedioDia() { return precioMedioDia; }
    public double getPrecioColchon() { return precioColchon; }

    public long getNoches() {
        return tramos.stream().mapToLong(Tramo::getNoches).sum();
    }

    /** Lo que suman las noches, sin extras. */
    public double getSubtotalNoches() {
        return tramos.stream().mapToDouble(Tramo::getSubtotal).sum();
    }

    public double getTotal() {
        return getSubtotalNoches() + precioMedioDia + precioColchon;
    }

    /** true si todas las noches cuestan lo mismo. */
    public boolean isPrecioUnico() {
        return tramos.size() == 1;
    }

    /** Precio de la primera noche (el de todas si isPrecioUnico). */
    public double getPrecioPorNoche() {
        return tramos.isEmpty() ? 0 : tramos.get(0).getPrecio();
    }

    /** Las noches con su precio: "8 × $ 2.500", o "3 × $ 3.000 + 2 × $ 3.800" si cambia la temporada. */
    public String getCuentaNoches() {
        return String.join(" + ", tramos.stream().map(Tramo::getTexto).toList());
    }

    private static String texto(double precio) {
        return PlanillaDia.precioTexto(BigDecimal.valueOf(precio));
    }
}
