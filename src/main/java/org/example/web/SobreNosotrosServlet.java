package org.example.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

// Página "Sobre nosotros".
@WebServlet("/sobre-nosotros")
public class SobreNosotrosServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");

        response.setCharacterEncoding("UTF-8");
        response.setContentType("text/html; charset=UTF-8");

        request.setAttribute("paginaActiva", "sobre-nosotros");

        Seo.sobreNosotros(request);

        request.getRequestDispatcher("/WEB-INF/views/sobreNosotros.jsp")
                .forward(request, response);
    }
}