package org.example.web;

import jakarta.servlet.http.HttpServletRequest;
import org.example.Alojamiento;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Datos que leen los buscadores y las redes sociales en las páginas públicas: título, descripción, dirección
 * oficial, foto para la vista previa y datos estructurados (schema.org). Los muestra components/seo.jsp.
 */
public final class Seo {

    /** Dirección del sitio si APP_BASE_URL no tiene una dirección https (en las pruebas y en las PCs). */
    private static final String DIRECCION_OFICIAL = "https://alojamientosguaviyu.uy";

    private static final String MARCA = "Alojamientos Guaviyú";
    private static final String TELEFONO = "+59899933446";
    private static final List<String> REDES = List.of(
            "https://www.instagram.com/alojamientosguaviyu/",
            "https://www.facebook.com/alojamientos.guaviyu/",
            "https://www.tiktok.com/@alojamientosguaviyu");

    private Seo() {
    }

    /** Lo que muestra el JSP en la cabecera de una página. */
    public static final class Pagina {
        private final String titulo;
        private final String descripcion;
        private final String url;
        private final String imagen;
        private final String datos;

        private Pagina(String titulo, String descripcion, String url, String imagen, String datos) {
            this.titulo = titulo;
            this.descripcion = descripcion;
            this.url = url;
            this.imagen = imagen;
            this.datos = datos;
        }

        public String getTitulo() { return titulo; }
        public String getDescripcion() { return descripcion; }
        public String getUrl() { return url; }
        public String getImagen() { return imagen; }
        /** JSON listo para ir dentro de un script (ya escapado), o null. */
        public String getDatos() { return datos; }
    }

    // ===================== Dirección del sitio =====================

    public static String direccionBase() {
        String base = System.getenv("APP_BASE_URL");
        if (base == null || !base.trim().startsWith("https://")) {
            return DIRECCION_OFICIAL;
        }
        return base.trim().replaceAll("/+$", "");
    }

    /**
     * false si se entró por una dirección IP o por localhost (el sitio de pruebas y las PCs del equipo):
     * esas copias no deben aparecer en los buscadores.
     */
    public static boolean hostPublico(String host) {
        return host != null && !host.equalsIgnoreCase("localhost") && !host.contains(":")
                && !host.matches("\\d{1,3}(\\.\\d{1,3}){3}");
    }

    // ===================== Páginas =====================

    public static void inicio(HttpServletRequest request, List<Alojamiento> alojamientos) {
        String url = direccionBase() + "/inicio";
        String imagen = portada(request, alojamientos);

        Map<String, Object> negocio = new LinkedHashMap<>();
        negocio.put("@context", "https://schema.org");
        negocio.put("@type", "LodgingBusiness");
        negocio.put("name", MARCA);
        negocio.put("url", url);
        negocio.put("logo", logo());
        negocio.put("image", imagen);
        negocio.put("telephone", TELEFONO);
        negocio.put("address", direccionPostal());
        negocio.put("sameAs", REDES);

        guardar(request, "Alojamientos en Termas de Guaviyú, Paysandú | " + MARCA,
                "Alojamientos dentro del complejo Termas de Guaviyú, en Paysandú, Uruguay. Mirá fotos, servicios "
                        + "y disponibilidad, y solicitá tu reserva.",
                url, imagen, json(negocio));
    }

    public static void alojamiento(HttpServletRequest request, Alojamiento a) {
        String url = direccionBase() + "/alojamiento-detalle?id=" + a.getId();
        String imagen = portada(request, List.of(a));

        StringBuilder descripcion = new StringBuilder(a.getNombre())
                .append(": alojamiento para hasta ").append(a.getCapacidad()).append(" personas en Termas de Guaviyú, Paysandú");
        if (a.getDistanciaApiscina() > 0) {
            descripcion.append(", a ").append(Math.round(a.getDistanciaApiscina())).append(" m de la piscina");
        }
        descripcion.append(a.getPermiteMascotas() ? ". Admite mascotas." : ".")
                .append(" Consultá disponibilidad y reservá.");

        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("@context", "https://schema.org");
        datos.put("@type", "Accommodation");
        datos.put("name", a.getNombre());
        datos.put("description", descripcion.toString());
        datos.put("url", url);
        datos.put("image", imagen);
        datos.put("occupancy", Map.of("@type", "QuantitativeValue", "maxValue", a.getCapacidad()));
        datos.put("petsAllowed", a.getPermiteMascotas());
        if (a.getLatitud() != null && a.getLongitud() != null) {
            datos.put("geo", Map.of("@type", "GeoCoordinates", "latitude", a.getLatitud(), "longitude", a.getLongitud()));
        }
        datos.put("containedInPlace", Map.of("@type", "Place", "name", "Termas de Guaviyú", "address", direccionPostal()));

        guardar(request, a.getNombre() + " en Termas de Guaviyú | " + MARCA, descripcion.toString(),
                url, imagen, json(datos));
    }

    public static void listado(HttpServletRequest request, List<Alojamiento> alojamientos) {
        guardar(request, "Todos los alojamientos en Termas de Guaviyú | " + MARCA,
                "Conocé todos nuestros alojamientos en Termas de Guaviyú, Paysandú: capacidad, servicios y fotos.",
                direccionBase() + "/alojamientos", portada(request, alojamientos), null);
    }

    public static void mapa(HttpServletRequest request) {
        guardar(request, "Mapa de alojamientos en Termas de Guaviyú | " + MARCA,
                "Ubicá en el mapa nuestros alojamientos dentro del complejo Termas de Guaviyú, en Paysandú.",
                direccionBase() + "/mapa", logo(), null);
    }

    public static void sobreNosotros(HttpServletRequest request) {
        guardar(request, "Sobre nosotros | Alojamientos en Termas de Guaviyú",
                "Quiénes somos en Alojamientos Guaviyú, hospedaje en las Termas de Guaviyú, Paysandú, Uruguay.",
                direccionBase() + "/sobre-nosotros", logo(), null);
    }

    // ===================== Auxiliares =====================

    private static void guardar(HttpServletRequest request, String titulo, String descripcion, String url,
                                String imagen, String datos) {
        request.setAttribute("seo", new Pagina(titulo, descripcion, url, imagen, datos));
    }

    private static String logo() {
        return direccionBase() + "/img/logoAlojamientosGuaviyu.png";
    }

    /** La foto de portada del primer alojamiento que tenga una; si ninguno tiene, el logo. */
    private static String portada(HttpServletRequest request, List<Alojamiento> alojamientos) {
        Object imagenBase = request.getServletContext().getAttribute("imagenBase");
        if (imagenBase != null) {
            for (Alojamiento a : alojamientos) {
                if (a.getPortada() != null) {
                    return imagenBase + ",w_1200,h_630,c_fill/" + a.getPortada();
                }
            }
        }
        return logo();
    }

    private static Map<String, Object> direccionPostal() {
        Map<String, Object> direccion = new LinkedHashMap<>();
        direccion.put("@type", "PostalAddress");
        direccion.put("addressLocality", "Termas de Guaviyú");
        direccion.put("addressRegion", "Paysandú");
        direccion.put("addressCountry", "UY");
        return direccion;
    }

    /** JSON mínimo (mapas, listas, textos, números y booleanos), seguro para incluir dentro de un script. */
    static String json(Object valor) {
        if (valor == null) {
            return "null";
        }
        if (valor instanceof Number || valor instanceof Boolean) {
            return valor.toString();
        }
        StringBuilder salida = new StringBuilder();
        if (valor instanceof Map<?, ?> mapa) {
            salida.append('{');
            mapa.forEach((clave, dato) -> salida.append(salida.length() > 1 ? "," : "")
                    .append(json(clave.toString())).append(':').append(json(dato)));
            return salida.append('}').toString();
        }
        if (valor instanceof List<?> lista) {
            salida.append('[');
            lista.forEach(dato -> salida.append(salida.length() > 1 ? "," : "").append(json(dato)));
            return salida.append(']').toString();
        }
        salida.append('"');
        for (char letra : valor.toString().toCharArray()) {
            // < > & se escriben como código: así un nombre con "</script>" no puede cortar el bloque
            if (letra == '"' || letra == '\\') {
                salida.append('\\').append(letra);
            } else if (letra < 0x20 || letra == '<' || letra == '>' || letra == '&' || letra == 0x2028 || letra == 0x2029) {
                salida.append(String.format("\\u%04x", (int) letra));
            } else {
                salida.append(letra);
            }
        }
        return salida.append('"').toString();
    }
}
