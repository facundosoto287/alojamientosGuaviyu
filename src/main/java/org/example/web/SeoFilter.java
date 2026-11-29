package org.example.web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Set;

/**
 * Pide a los buscadores que no muestren las páginas privadas (panel, cuenta del cliente, formularios)
 * ni las copias del sitio que se abren por dirección IP o localhost.
 */
@WebFilter("/*")
public class SeoFilter implements Filter {

    private static final Set<String> PRIVADAS = Set.of(
            "/login", "/logout", "/registro", "/perfil", "/mis-reservas", "/solicitar-reserva", "/resena",
            "/olvide-contrasena", "/restablecer-contrasena", "/cambiar-contrasena");

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) servletRequest;
        String ruta = request.getRequestURI().substring(request.getContextPath().length());

        if (!Seo.hostPublico(request.getServerName()) || ruta.startsWith("/gestion-posadasguaviyu")
                || PRIVADAS.contains(ruta)) {
            ((HttpServletResponse) servletResponse).setHeader("X-Robots-Tag", "noindex, nofollow");
        }

        chain.doFilter(servletRequest, servletResponse);
    }
}
