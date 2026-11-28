package org.example.web.admin;

import org.example.PeriodoTemporada;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * La barra "Calendario de temporadas" del panel: doce meses de un alojamiento, desde el mes actual,
 * divididos en tramos según el período que rige cada día. La usa AdminTemporadasServlet.
 */
public final class CalendarioTemporadas {

    private static final String[] MESES = {"ene", "feb", "mar", "abr", "may", "jun",
            "jul", "ago", "sep", "oct", "nov", "dic"};
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Ancho (en %) que ocupa cada letra: un tramo más angosto que su nombre queda sin texto. */
    private static final double ANCHO_POR_LETRA = 0.75;

    private CalendarioTemporadas() {
    }

    /** Un tramo de la barra. clase: "alta", "media", "baja" o "sin" (precio base). */
    public static class Segmento {
        private final String clase;
        private final String etiqueta;
        private final String titulo;
        private final double ancho;
        private final boolean vigente;

        private Segmento(String clase, String etiqueta, String titulo, double ancho, boolean vigente) {
            this.clase = clase;
            this.etiqueta = etiqueta;
            this.titulo = titulo;
            this.ancho = ancho;
            this.vigente = vigente;
        }

        public String getClase() { return clase; }
        public String getEtiqueta() { return etiqueta; }
        public String getTitulo() { return titulo; }
        /** Ancho en porcentaje, con punto decimal (se usa en el CSS). */
        public String getAncho() { return String.format(Locale.ROOT, "%.4f", ancho); }
        public boolean isVigente() { return vigente; }
    }

    /** El nombre de un mes debajo de la barra. */
    public static class Marca {
        private final String texto;
        private final double posicion;
        private final boolean ultima;

        private Marca(String texto, double posicion, boolean ultima) {
            this.texto = texto;
            this.posicion = posicion;
            this.ultima = ultima;
        }

        public String getTexto() { return texto; }
        public String getPosicion() { return String.format(Locale.ROOT, "%.4f", posicion); }
        /** La última marca se alinea al borde derecho. */
        public boolean isUltima() { return ultima; }
    }

    /** Primer día que muestra la barra: el 1 del mes actual. */
    static LocalDate inicio(LocalDate hoy) {
        return hoy.withDayOfMonth(1);
    }

    static List<Segmento> segmentos(List<PeriodoTemporada> periodos, int alojamientoId, LocalDate hoy) {
        LocalDate desde = inicio(hoy);
        LocalDate hasta = desde.plusMonths(12); // excluido
        double totalDias = ChronoUnit.DAYS.between(desde, hasta);

        List<Segmento> segmentos = new ArrayList<>();
        LocalDate comienzo = desde;
        while (comienzo.isBefore(hasta)) {
            PeriodoTemporada periodo = PeriodoTemporada.buscar(periodos, alojamientoId, comienzo);
            LocalDate fin = comienzo.plusDays(1); // primer día fuera del tramo
            while (fin.isBefore(hasta) && PeriodoTemporada.buscar(periodos, alojamientoId, fin) == periodo) {
                fin = fin.plusDays(1);
            }

            double ancho = ChronoUnit.DAYS.between(comienzo, fin) * 100 / totalDias;
            boolean vigente = !hoy.isBefore(comienzo) && hoy.isBefore(fin);
            segmentos.add(segmento(periodo, comienzo, fin.minusDays(1), ancho, vigente));
            comienzo = fin;
        }
        return segmentos;
    }

    private static Segmento segmento(PeriodoTemporada periodo, LocalDate primero, LocalDate ultimo,
                                     double ancho, boolean vigente) {
        String clase = periodo == null ? "sin" : periodo.getTipo().name().toLowerCase(Locale.ROOT);
        String nombre = periodo == null ? "Sin definir · precio base"
                : periodo.getTipo().getNombre() + (vigente ? " · ahora" : "");
        String titulo = (periodo == null ? "Sin temporada: precio base"
                : "Temporada " + periodo.getTipo().getNombre().toLowerCase(Locale.ROOT) + ": " + periodo.getPrecioTexto())
                + " (del " + primero.format(DIA) + " al " + ultimo.format(DIA) + ")";
        boolean entra = ancho >= nombre.length() * ANCHO_POR_LETRA;
        return new Segmento(clase, entra ? nombre : "", titulo, ancho, vigente);
    }

    /** Un mes de por medio y el último, como "nov 2026", "ene 2027", "mar", …, "sep", "oct 2027". */
    static List<Marca> marcas(LocalDate hoy) {
        LocalDate desde = inicio(hoy);
        double totalDias = ChronoUnit.DAYS.between(desde, desde.plusMonths(12));

        List<Marca> marcas = new ArrayList<>();
        for (int i : new int[]{0, 2, 4, 6, 8, 10, 11}) {
            LocalDate mes = desde.plusMonths(i);
            boolean ultima = i == 11;
            // El año se aclara en la primera, en la última y cuando empieza un año nuevo
            boolean conAnio = i == 0 || ultima || mes.getMonthValue() <= 2;
            String texto = MESES[mes.getMonthValue() - 1] + (conAnio ? " " + mes.getYear() : "");
            marcas.add(new Marca(texto, ChronoUnit.DAYS.between(desde, mes) * 100 / totalDias, ultima));
        }
        return marcas;
    }
}
