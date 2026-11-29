package org.example.web;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.Alojamiento;
import org.example.AlojamientoDAO;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * robots.txt y sitemap.xml. El mapa del sitio se arma en el momento con los alojamientos de la base,
 * así los nuevos aparecen sin tocar nada.
 */
@WebServlet(urlPatterns = {"/robots.txt", "/sitemap.xml"})
public class BuscadoresServlet extends HttpServlet {

    private final AlojamientoDAO alojamientoDAO = new AlojamientoDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setCharacterEncoding("UTF-8");
        String base = Seo.direccionBase();

        if (request.getServletPath().equals("/robots.txt")) {
            response.setContentType("text/plain; charset=UTF-8");
            // No se listan las páginas privadas: publicaría la dirección del panel (ya llevan "noindex")
            response.getWriter().write("User-agent: *\nDisallow:\n\nSitemap: " + base + "/sitemap.xml\n");
            return;
        }

        List<String> paginas = new ArrayList<>(List.of("/inicio", "/alojamientos", "/mapa", "/sobre-nosotros"));
        for (Alojamiento alojamiento : alojamientoDAO.listarAlojamientos()) {
            paginas.add("/alojamiento-detalle?id=" + alojamiento.getId());
        }

        StringBuilder xml = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                + "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        for (String pagina : paginas) {
            xml.append("  <url><loc>").append(base).append(pagina).append("</loc></url>\n");
        }
        xml.append("</urlset>\n");

        response.setContentType("application/xml; charset=UTF-8");
        response.getWriter().write(xml.toString());
    }
}
