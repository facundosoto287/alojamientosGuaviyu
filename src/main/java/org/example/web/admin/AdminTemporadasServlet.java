package org.example.web.admin;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.Alojamiento;
import org.example.AlojamientoDAO;
import org.example.GrupoTemporada;
import org.example.PeriodoTemporada;
import org.example.TemporadaDAO;
import org.example.TipoTemporada;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Temporadas: períodos de temporada alta, media y baja. La temporada y las fechas se cargan una sola vez,
 * con el precio por noche de cada casa.
 * GET  → calendario de un alojamiento (?alojamiento=), formulario (?editar=id) y lista de temporadas.
 * POST → accion = guardar (nueva o edición) | eliminar.
 */
@WebServlet(AdminSesion.BASE + "/temporadas")
public class AdminTemporadasServlet extends AdminServlet {

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final BigDecimal PRECIO_MAXIMO = new BigDecimal("10000000");
    private static final int MAX_NOTA = 100;

    private final TemporadaDAO temporadaDAO = new TemporadaDAO();
    private final AlojamientoDAO alojamientoDAO = new AlojamientoDAO();

    /** Lo que muestra el formulario: los datos comunes y el precio escrito para cada casa. */
    private record Formulario(Map<String, String> datos, Map<Integer, String> precios) {
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        pagina(request, response, null);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String accion = texto(request, "accion");
        try {
            switch (accion) {
                case "guardar" -> {
                    Formulario escrito = leerFormulario(request);
                    if (!guardar(request, escrito)) {
                        // Con un error se vuelve a mostrar la página sin perder lo que se escribió
                        pagina(request, response, escrito);
                        return;
                    }
                }
                case "eliminar" -> eliminar(request);
                default -> avisoError(request, "Acción no reconocida.");
            }
        } catch (SQLException | RuntimeException e) {
            log("Error en temporadas (" + accion + ")", e);
            avisoError(request, "No pudimos completar la operación. Intentá de nuevo en unos minutos.");
        }

        Integer calendario = entero(request, "calendario");
        redirigir(request, response, calendario == null ? "/temporadas" : "/temporadas?alojamiento=" + calendario);
    }

    /** Muestra la página; escrito = lo que se había enviado (null = vacío o la temporada a editar). */
    private void pagina(HttpServletRequest request, HttpServletResponse response, Formulario escrito)
            throws ServletException, IOException {

        LocalDate hoy = LocalDate.now();
        try {
            List<Alojamiento> alojamientos = PlanillaOcupacion.ordenar(alojamientoDAO.listarAlojamientos());
            List<PeriodoTemporada> periodos = temporadaDAO.listar();
            List<GrupoTemporada> grupos = GrupoTemporada.agrupar(periodos);

            // Alojamiento que muestra el calendario: el pedido o, si no, el primero
            Integer pedido = entero(request, escrito == null ? "alojamiento" : "calendario");
            Alojamiento elegido = alojamientos.stream()
                    .filter(a -> pedido != null && a.getId() == pedido)
                    .findFirst()
                    .orElse(alojamientos.isEmpty() ? null : alojamientos.get(0));

            Formulario formulario = escrito;
            if (formulario == null) {
                Integer editar = entero(request, "editar");
                GrupoTemporada grupo = editar == null ? null : grupos.stream()
                        .filter(g -> g.getPeriodos().stream().anyMatch(p -> p.getId() == editar))
                        .findFirst()
                        .orElse(null);
                formulario = grupo == null ? new Formulario(new HashMap<>(), new HashMap<>())
                        : formularioDe(grupo, alojamientos);
            }

            request.setAttribute("alojamientos", alojamientos);
            request.setAttribute("grupos", grupos);
            request.setAttribute("etiquetas", FormularioTemporada.etiquetas(grupos, alojamientos));
            request.setAttribute("tipos", TipoTemporada.values());
            request.setAttribute("form", formulario.datos());
            List<FormularioTemporada.Casa> casas = FormularioTemporada.casas(alojamientos, periodos,
                    formulario.precios(), new HashSet<>(ids(formulario.datos().get("originales"))));
            request.setAttribute("casas", casas);
            request.setAttribute("filasCasas", (casas.size() + 1) / 2); // para repartirlas en dos columnas

            if (elegido != null) {
                request.setAttribute("alojamientoSel", elegido.getId());
                request.setAttribute("actual", PeriodoTemporada.buscar(periodos, elegido.getId(), hoy));
                request.setAttribute("segmentos", CalendarioTemporadas.segmentos(periodos, elegido.getId(), hoy));
                request.setAttribute("marcas", CalendarioTemporadas.marcas(hoy));
            }
        } catch (SQLException e) {
            log("Error al cargar las temporadas", e);
            avisoError(request, "No pudimos cargar las temporadas. Intentá de nuevo en unos minutos.");
            request.setAttribute("form", new HashMap<String, String>());
        }

        request.setAttribute("hoyTexto", hoy.format(DIA));
        mostrar(request, response, "temporadas", "temporadas", "Temporadas");
    }

    /** Valida y guarda. Devuelve false (con el aviso ya puesto) si no se pudo. */
    private boolean guardar(HttpServletRequest request, Formulario formulario) throws SQLException {
        Map<String, String> datos = formulario.datos();
        TipoTemporada tipo = tipo(datos.get("tipo"));
        LocalDate desde = fecha(datos.get("desde"));
        LocalDate hasta = fecha(datos.get("hasta"));
        String nota = datos.get("nota");

        String error = null;
        if (tipo == null) {
            error = "Elegí la temporada: baja, media o alta.";
        } else if (desde == null || hasta == null) {
            error = "Ingresá las fechas desde y hasta.";
        } else if (hasta.isBefore(desde)) {
            error = "La fecha \"hasta\" no puede ser anterior a la fecha \"desde\".";
        } else if (nota.length() > MAX_NOTA) {
            error = "La nota puede tener hasta " + MAX_NOTA + " caracteres.";
        }

        // Solo se guardan las casas con precio
        Map<Integer, BigDecimal> precios = new LinkedHashMap<>();
        if (error == null) {
            for (Alojamiento a : PlanillaOcupacion.ordenar(alojamientoDAO.listarAlojamientos())) {
                String escrito = formulario.precios().getOrDefault(a.getId(), "");
                if (escrito.isEmpty()) {
                    continue;
                }
                BigDecimal precio = importe(escrito);
                if (precio == null || precio.signum() <= 0 || precio.compareTo(PRECIO_MAXIMO) >= 0) {
                    error = "El precio de " + a.getNombre() + " no es válido (solo números, por ejemplo 3800).";
                    break;
                }
                precios.put(a.getId(), precio);
            }
            if (error == null && precios.isEmpty()) {
                error = "Poné el precio de al menos una casa.";
            }
        }

        if (error != null) {
            avisoError(request, error);
            return false;
        }

        List<Integer> originales = ids(datos.get("originales"));
        try {
            temporadaDAO.guardarGrupo(originales, tipo, desde, hasta, nota.isEmpty() ? null : nota, precios);
        } catch (IllegalArgumentException e) {
            avisoError(request, e.getMessage()); // se superpone con otro período, o ya no existe
            return false;
        }

        avisoOk(request, (originales.isEmpty() ? "Temporada guardada" : "Temporada actualizada") + " para "
                + precios.size() + (precios.size() == 1 ? " casa." : " casas."));
        return true;
    }

    private void eliminar(HttpServletRequest request) throws SQLException {
        List<Integer> ids = ids(texto(request, "ids"));
        if (!ids.isEmpty() && temporadaDAO.eliminar(ids) > 0) {
            avisoOk(request, "Temporada eliminada.");
        } else {
            avisoError(request, "Esa temporada ya no existe.");
        }
    }

    private static Formulario leerFormulario(HttpServletRequest request) {
        Map<String, String> datos = new HashMap<>();
        for (String campo : new String[]{"originales", "tipo", "desde", "hasta", "nota"}) {
            datos.put(campo, texto(request, campo));
        }
        // Cada casillero se llama precio_{id del alojamiento}
        Map<Integer, String> precios = new HashMap<>();
        for (String nombre : request.getParameterMap().keySet()) {
            if (nombre.matches("precio_\\d{1,9}")) {
                precios.put(Integer.valueOf(nombre.substring("precio_".length())), texto(request, nombre));
            }
        }
        return new Formulario(datos, precios);
    }

    private static Formulario formularioDe(GrupoTemporada grupo, List<Alojamiento> alojamientos) {
        Map<String, String> datos = new HashMap<>();
        datos.put("originales", grupo.getIds());
        datos.put("tipo", grupo.getTipo().name());
        datos.put("desde", grupo.getDesde().toString());
        datos.put("hasta", grupo.getHasta().toString());
        datos.put("nota", grupo.getNota() == null ? "" : grupo.getNota());
        return new Formulario(datos, FormularioTemporada.precios(grupo, alojamientos));
    }

    /** "4,5,6" → [4, 5, 6]. Ignora lo que no sea un número. */
    private static List<Integer> ids(String texto) {
        List<Integer> ids = new ArrayList<>();
        if (texto != null) {
            for (String parte : texto.split(",")) {
                if (parte.trim().matches("\\d{1,9}")) {
                    ids.add(Integer.valueOf(parte.trim()));
                }
            }
        }
        return ids;
    }

    private static TipoTemporada tipo(String texto) {
        try {
            return TipoTemporada.valueOf(texto.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static LocalDate fecha(String texto) {
        try {
            return LocalDate.parse(texto);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Acepta "3800", "3800.50" o "3800,50". */
    private static BigDecimal importe(String texto) {
        try {
            return new BigDecimal(texto.replace(" ", "").replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
